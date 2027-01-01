/*
The MIT License

Copyright (c) 2016-2027 kong <congcoi123@gmail.com>

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in
all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
THE SOFTWARE.
*/

package com.tenio.engine.world;

import com.tenio.engine.ecs.system.ExecuteSystem;
import com.tenio.engine.ecs.system.implement.Systems;
import com.tenio.engine.fsm.MessageDispatcher;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Authoritative fixed-step simulation. Only one caller can advance a zone at a time.
 * Gameplay reads and writes are confined to its commands and callbacks. Producers can safely
 * submit commands from network or application threads. A zone does not own threads or I/O.
 */
public final class WorldZone implements AutoCloseable {

    /** Nanoseconds per simulation second. */
    private static final long NANOS_PER_SECOND = TimeUnit.SECONDS.toNanos(1);
    /** Polling divisor for the scheduled driver relative to the configured tick period. */
    private static final int POLLS_PER_TICK = 4;

    private final String id;
    private final ZoneConfig config;
    private final SpatialHash entities;
    private final ArrayDeque<Consumer<WorldZone>> commands;
    private final Map<UUID, ObserverStream> observers;
    private final Object submissionGate;
    private final ReentrantLock stepLock;
    private final AtomicBoolean advancing;
    private final Simulation simulation;
    private final Consumer<WorldZone> afterStep;
    private final float deltaSeconds;
    private boolean closed;
    private boolean active;
    private boolean publishing;
    private long accumulator;
    private long tick;
    private long discardedNanos;

    /**
     * Builds a zone with hooks owned by its simulation.
     *
     * @param id         unique zone name
     * @param config     timing and capacity limits
     * @param simulation existing ECS or application simulation to execute per tick
     * @param afterStep  read-only gameplay callback for replication and nonblocking handoff
     */
    public WorldZone(String id, ZoneConfig config, ExecuteSystem simulation,
                     Consumer<WorldZone> afterStep) {
        this(id, config, adapt(simulation), afterStep);
    }

    /**
     * Builds a zone whose simulation receives the currently owned zone and the fixed delta.
     *
     * @param id         unique zone name
     * @param config     timing and capacity limits
     * @param simulation application gameplay hook invoked on the zone writer
     * @param afterStep  read-only gameplay callback for replication and nonblocking handoff
     */
    public WorldZone(String id, ZoneConfig config, Simulation simulation,
                     Consumer<WorldZone> afterStep) {
        this.commands = new ArrayDeque<>();
        this.observers = new HashMap<>();
        this.submissionGate = new Object();
        this.stepLock = new ReentrantLock();
        this.advancing = new AtomicBoolean();
        this.id = Objects.requireNonNull(id, "id");
        if (id.isBlank()) {
            throw new IllegalArgumentException("Expected a nonblank zone ID");
        }
        this.config = Objects.requireNonNull(config, "config");
        this.simulation = Objects.requireNonNull(simulation, "simulation");
        this.afterStep = Objects.requireNonNull(afterStep, "afterStep");
        entities = new SpatialHash(config.cellSize());
        deltaSeconds = (float) (config.tickNanos() / (double) NANOS_PER_SECOND);
    }

    private static Simulation adapt(ExecuteSystem system) {
        Objects.requireNonNull(system, "simulation");
        return (zone, delta) -> system.execute(delta);
    }

    /**
     * Composes existing TenIO ECS and FSM execution for use as a zone simulation hook.
     * The application owns ECS initialization, teardown, entity registration and the dispatcher.
     * Legacy delayed FSM telegrams retain their existing wall-clock semantics.
     *
     * @param systems    initialized ECS systems
     * @param dispatcher zone-confined FSM dispatcher
     * @return fixed-step hook
     */
    public static ExecuteSystem useEngineSystems(Systems systems, MessageDispatcher dispatcher) {
        Objects.requireNonNull(systems, "systems");
        Objects.requireNonNull(dispatcher, "dispatcher");
        return delta -> {
            dispatcher.update(delta);
            systems.execute(delta);
        };
    }

    /**
     * Returns this zone's routing ID.
     *
     * @return zone ID
     */
    public String id() {
        return id;
    }

    /**
     * Offers a command in FIFO order without waiting for space. Queued work is discarded on close
     * or a fatal callback failure. Capture immutable command data and validate application input.
     *
     * @param command gameplay work for the owning simulation
     * @return false when the queue is full or the zone is closed
     */
    public boolean submit(Consumer<WorldZone> command) {
        Objects.requireNonNull(command, "command");
        synchronized (submissionGate) {
            if (closed || commands.size() >= config.commandCapacity()) {
                return false;
            }
            commands.addLast(command);
            return true;
        }
    }

    /**
     * Advances by elapsed monotonic time and returns the completed tick count for this call.
     * Excess elapsed time is discarded after the catch-up budget. Unexpected callback exceptions
     * stop the zone and propagate to the caller. A tick's partial work is not rolled back.
     *
     * @param elapsedNanos elapsed time since the previous drive call
     * @return number of completed steps
     * @throws IllegalStateException    if concurrent or reentrant advancement is attempted
     * @throws IllegalArgumentException if elapsed time is negative
     */
    public int advance(long elapsedNanos) {
        if (elapsedNanos < 0) {
            throw new IllegalArgumentException("elapsedNanos must be nonnegative");
        }
        if (!advancing.compareAndSet(false, true)) {
            throw new IllegalStateException("Zone already has a writer");
        }
        stepLock.lock();
        try {
            if (closed) {
                return 0;
            }
            long maxElapsed = config.tickNanos() * config.maxCatchUpSteps();
            long allowed = Math.min(elapsedNanos, maxElapsed);
            long dropped = elapsedNanos - allowed;
            discardedNanos += Math.min(Long.MAX_VALUE - discardedNanos, dropped);
            // Separate whole steps from their remainder so even a very large period cannot overflow.
            int steps = (int) (allowed / config.tickNanos());
            long remainder = allowed % config.tickNanos();
            if (remainder >= config.tickNanos() - accumulator) {
                steps++;
                accumulator = remainder - (config.tickNanos() - accumulator);
            } else {
                accumulator += remainder;
            }
            active = true;
            for (int i = 0; i < steps; i++) {
                step();
            }
            return steps;
        } catch (RuntimeException | Error failure) {
            stop();
            throw failure;
        } finally {
            active = false;
            publishing = false;
            stepLock.unlock();
            advancing.set(false);
        }
    }

    /**
     * Adapts the zone clock to the fixed seconds supplied by TenIO ECS and heartbeat hooks.
     * Use a single drive source for the lifetime of a zone.
     *
     * @return execution hook
     */
    public ExecuteSystem asExecuteSystem() {
        return delta -> advance(Math.round((double) delta * NANOS_PER_SECOND));
    }

    /**
     * Schedules a monotonic clock on an application-owned executor. Each zone needs a single driver.
     * Cancel the task before closing the zone. Clock failures surface on the returned future.
     * The executor needs enough workers for the desired parallelism across zones.
     *
     * @param executor application scheduler
     * @return scheduled task for cancellation or failure inspection
     */
    public ScheduledFuture<?> schedule(ScheduledExecutorService executor) {
        long pollNanos = Math.max(1, config.tickNanos() / POLLS_PER_TICK);
        return executor.scheduleWithFixedDelay(new Runnable() {
            private long previous = System.nanoTime();

            @Override
            public void run() {
                long now = System.nanoTime();
                advance(now - previous);
                previous = now;
            }
        }, pollNanos, pollNanos, TimeUnit.NANOSECONDS);
    }

    private void step() {
        int budget = Math.min(config.commandsPerTick(), queuedCommands());
        for (int i = 0; i < budget; i++) {
            Consumer<WorldZone> command;
            synchronized (submissionGate) {
                command = commands.removeFirst();
            }
            command.accept(this);
        }
        simulation.step(this, deltaSeconds);
        tick = Math.incrementExact(tick);
        publishing = true;
        try {
            afterStep.accept(this);
        } finally {
            publishing = false;
        }
    }

    /**
     * Registers a new entity during command processing or simulation.
     *
     * @param entity initial immutable state
     * @return false when the ID is occupied or the zone is full
     */
    public boolean spawn(WorldEntity entity) {
        requireMutation();
        return insert(entity);
    }

    /**
     * Updates a registered entity's authoritative state and spatial membership.
     *
     * @param entity replacement state with the same ID
     * @return false when the entity is absent
     */
    public boolean update(WorldEntity entity) {
        requireMutation();
        if (entities.get(entity.id()) == null) {
            return false;
        }
        entities.put(entity);
        return true;
    }

    /**
     * Removes an entity. Observer handles remain valid until explicitly detached.
     *
     * @param entityId entity ID
     * @return removed immutable state, or null if absent
     */
    public WorldEntity despawn(long entityId) {
        requireMutation();
        return entities.remove(entityId);
    }

    /**
     * Retrieves immutable state on the writer thread.
     *
     * @param entityId entity ID
     * @return the state, or null if absent
     */
    public WorldEntity get(long entityId) {
        requireWriter();
        return entities.get(entityId);
    }

    /**
     * Queries a circular area on the writer thread.
     *
     * @param x      horizontal center
     * @param y      vertical center
     * @param radius nonnegative finite radius
     * @return immutable matches in unspecified order
     */
    public List<WorldEntity> query(float x, float y, float radius) {
        requireWriter();
        return entities.query(x, y, radius);
    }

    /**
     * Attaches an observer to an existing entity. A new stream starts with a snapshot.
     *
     * @param anchor entity whose position determines interest
     * @param radius visibility radius in world units
     * @return stream ID, or null if the anchor is absent or capacity is exhausted
     */
    public UUID observe(long anchor, float radius) {
        return observe(anchor, radius, state -> true);
    }

    /**
     * Attaches an observer with a game-specific filter evaluated on the zone writer thread.
     * The anchor remains visible. The filter should be cheap and free of side effects.
     *
     * @param anchor entity whose position determines interest
     * @param radius visibility radius in world units
     * @param filter filter for other entities inside the interest radius
     * @return stream ID, or null if the anchor is absent or capacity is exhausted
     */
    public UUID observe(long anchor, float radius, Predicate<WorldEntity> filter) {
        requireMutation();
        Objects.requireNonNull(filter, "filter");
        if (!Float.isFinite(radius) || radius < 0 || radius > config.maxViewRadius()) {
            throw new IllegalArgumentException("Invalid visibility radius");
        }
        var incarnation = entities.incarnation(anchor);
        if (incarnation == null || observers.size() >= config.observerCapacity()) {
            return null;
        }
        var observer = new ObserverStream(anchor, incarnation, radius, filter);
        observers.put(observer.id, observer);
        return observer.id;
    }

    /**
     * Releases an observer's pending frame and baseline on disconnect.
     *
     * @param stream stream ID
     * @return true if an observer was detached
     */
    public boolean detach(UUID stream) {
        requireMutation();
        return observers.remove(stream) != null;
    }

    /**
     * Produces a frame for the just-completed tick, or returns the pending frame for retransmission.
     * Call only from the post-step callback. The application controls cadence and outbound pressure.
     *
     * @param stream stream ID
     * @return immutable frame, or null if the observer has detached
     */
    public WorldFrame frame(UUID stream) {
        requireWriter();
        if (!publishing) {
            throw new IllegalStateException("Frames are available after simulation");
        }
        var observer = observers.get(stream);
        return observer == null ? null : observer.frame(entities, tick);
    }

    /**
     * Acknowledges exactly the outstanding frame.
     *
     * @param stream   stream ID
     * @param revision revision applied by the client
     * @return false for an unknown stream or stale, duplicate or unissued revision
     */
    public boolean acknowledge(UUID stream, long revision) {
        requireMutation();
        var observer = observers.get(stream);
        return observer != null && observer.acknowledge(revision);
    }

    /**
     * Schedules a fresh snapshot after a client requests resynchronization.
     *
     * @param stream stream ID
     * @return false if the stream is unknown
     */
    public boolean resynchronize(UUID stream) {
        requireMutation();
        var observer = observers.get(stream);
        if (observer == null) {
            return false;
        }
        observer.reset();
        return true;
    }

    /**
     * Records an input sequence after processing all inputs it supersedes.
     *
     * @param stream   stream ID
     * @param sequence positive, increasing application input sequence
     * @return false if the stream is missing or the input is stale
     */
    public boolean recordInput(UUID stream, long sequence) {
        requireMutation();
        var observer = observers.get(stream);
        if (observer == null || !observer.isAnchored(entities) || sequence <= observer.inputSequence) {
            return false;
        }
        observer.inputSequence = sequence;
        return true;
    }

    /**
     * Reads the highest incorporated input sequence before validating or applying a command.
     *
     * @param stream stream ID
     * @return sequence, zero for an untouched observer, or -1 if the observer is absent
     */
    public long inputSequence(UUID stream) {
        requireWriter();
        var observer = observers.get(stream);
        return observer == null || !observer.isAnchored(entities) ? -1 : observer.inputSequence;
    }

    /**
     * Builds a portal request for the entity's current ownership in this zone. Call after applying
     * application portal rules and pass the result to the routing thread outside the zone callback.
     * A successful transfer or despawn invalidates requests from the previous ownership.
     *
     * @param entityId    entity to move
     * @param destination destination zone ID
     * @param x           horizontal arrival coordinate
     * @param y           vertical arrival coordinate
     * @return request for the current ownership, or null if the entity is absent
     */
    public ZoneTransfer.Request prepareTransfer(long entityId, String destination, float x, float y) {
        requireMutation();
        var token = entities.authorizeTransfer(entityId);
        return token == null ? null : new ZoneTransfer.Request(entityId, id, destination, x, y, token);
    }

    /**
     * Returns the number of completed simulation ticks on the writer thread.
     *
     * @return completed ticks
     */
    public long tick() {
        requireWriter();
        return tick;
    }

    /**
     * Captures timing and queue statistics from a zone callback.
     *
     * @return immutable zone statistics
     */
    public Statistics statistics() {
        requireWriter();
        return new Statistics(tick, discardedNanos, queuedCommands(), entities.size(),
                observers.size());
    }

    private int queuedCommands() {
        synchronized (submissionGate) {
            return commands.size();
        }
    }

    /**
     * Closes the zone after any current advancement finishes and releases queued work and state.
     * Call from outside zone callbacks.
     */
    @Override
    public void close() {
        if (stepLock.isHeldByCurrentThread()) {
            throw new IllegalStateException("Cannot close a zone from its callbacks");
        }
        stepLock.lock();
        try {
            stop();
        } finally {
            stepLock.unlock();
        }
    }

    private void stop() {
        synchronized (submissionGate) {
            closed = true;
            commands.clear();
        }
        observers.clear();
        entities.clear();
    }

    private void requireWriter() {
        if (!stepLock.isHeldByCurrentThread() || !active) {
            throw new IllegalStateException("Operation requires the zone simulation thread");
        }
    }

    private void requireMutation() {
        requireWriter();
        if (publishing) {
            throw new IllegalStateException("Cannot mutate during publication");
        }
    }

    boolean tryTransferLock() {
        return !stepLock.isHeldByCurrentThread() && stepLock.tryLock();
    }

    void unlockTransfer() {
        stepLock.unlock();
    }

    boolean isClosed() {
        return closed;
    }

    WorldEntity findForTransfer(long entityId) {
        return entities.get(entityId);
    }

    boolean matchesTransfer(ZoneTransfer.Request request) {
        return request.ownership().equals(entities.transferToken(request.entityId()));
    }

    boolean insert(WorldEntity entity) {
        if (entities.size() >= config.entityCapacity() || entities.get(entity.id()) != null) {
            return false;
        }
        entities.put(entity);
        return true;
    }

    void removeForTransfer(long entityId) {
        entities.remove(entityId);
        observers.values().removeIf(observer -> observer.anchor == entityId);
    }

    /**
     * Game logic executed by the zone writer after command processing.
     */
    @FunctionalInterface
    public interface Simulation {

        /**
         * Advances gameplay by one fixed step.
         *
         * @param zone         currently owned zone
         * @param deltaSeconds configured duration of one step in seconds
         */
        void step(WorldZone zone, float deltaSeconds);
    }

    /**
     * A reading from the owning simulation thread.
     *
     * @param tick           completed ticks
     * @param discardedNanos elapsed time discarded by catch-up limits
     * @param queuedCommands currently queued commands
     * @param entities       live entities
     * @param observers      active observers
     */
    public record Statistics(long tick, long discardedNanos, int queuedCommands, int entities,
                             int observers) {
    }
}
