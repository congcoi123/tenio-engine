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
import static com.tenio.engine.world.SpatialHashTest.state;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tenio.engine.ecs.system.ExecuteSystem;
import com.tenio.engine.ecs.system.implement.Systems;
import com.tenio.engine.fsm.EntityManager;
import com.tenio.engine.fsm.MessageDispatcher;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/** Exercises fixed-step timing, command admission, ownership and acknowledged observer replication. */
@Timeout(15)
class WorldZoneTest {

    /** Fixed simulation duration per test tick, in nanoseconds. */
    private static final long STEP = 50_000_000;

    /** Maximum simultaneous fixture operation wait, in seconds. */
    private static final long WAIT_SECONDS = 5;

    private static ZoneConfig config(int capacity, int perTick) {
        return new ZoneConfig(STEP, 2, capacity, perTick, 32, 16, 4, 25);
    }

    @Test
    void boundsElapsedTimeAndCommandsAndRunsEcsWithFixedDelta() {
        var events = new ArrayList<String>();
        var stats = new AtomicReference<WorldZone.Statistics>();
        var systems = new Systems();
        systems.add((ExecuteSystem) delta -> {
            assertEquals(.05f, delta);
            events.add("simulation");
        });
        var dispatcher = new MessageDispatcher(new EntityManager());
        try (var zone = new WorldZone("one", config(2, 1),
                WorldZone.useEngineSystems(systems, dispatcher), world -> {
            events.add("publish");
            stats.set(world.statistics());
            assertThrows(IllegalStateException.class, () -> world.spawn(state(5, 0, 0)));
        })) {
            assertThrows(IllegalStateException.class, () -> zone.get(1));
            assertTrue(zone.submit(world -> events.add("first")));
            assertTrue(zone.submit(world -> events.add("second")));
            assertFalse(zone.submit(world -> events.add("overflow")));
            assertEquals(0, zone.advance(STEP / 2));
            assertEquals(1, zone.advance(STEP / 2));
            assertEquals(2, zone.advance(5 * STEP));
            assertEquals(List.of("first", "simulation", "publish", "second", "simulation", "publish",
                    "simulation", "publish"), events);
            assertEquals(3L * STEP, stats.get().discardedNanos());
            assertEquals(3, stats.get().tick());
        }
    }

    @Test
    void replicatesVisibilityEntryExitMovementAndResynchronization() {
        var stream = new AtomicReference<UUID>();
        var frame = new AtomicReference<WorldFrame>();
        try (var zone = new WorldZone("one", config(16, 16), delta -> {
        },
                world -> frame.set(world.frame(stream.get())))) {
            zone.submit(world -> {
                assertTrue(world.spawn(state(1, 0, 0)));
                assertTrue(world.spawn(state(2, 4, 0)));
                assertTrue(world.spawn(state(3, 5, 0)));
                assertFalse(world.spawn(state(1, 1, 0)));
                stream.set(world.observe(1, 5, entity -> entity.id() != 3));
            });
            zone.advance(STEP);
            var snapshot = frame.get();
            var replica = new WorldReplica(stream.get());
            assertTrue(snapshot.isSnapshot());
            assertEquals(WorldReplica.ApplyResult.APPLIED, replica.apply(snapshot));
            assertEquals(2, replica.snapshot().size());

            zone.submit(world -> {
                world.update(state(2, 20, 0));
                world.update(state(1, -2, 0));
                world.spawn(state(4, -5, 0));
                assertTrue(world.recordInput(stream.get(), 7));
                assertFalse(world.recordInput(stream.get(), 6));
                assertFalse(world.acknowledge(stream.get(), 100));
            });
            zone.advance(STEP);
            assertSame(snapshot, frame.get());
            zone.submit(world -> assertTrue(world.acknowledge(stream.get(), snapshot.revision())));
            zone.advance(STEP);
            var delta = frame.get();
            assertEquals(snapshot.revision(), delta.baseRevision());
            assertEquals(List.of(2L), delta.removals());
            assertEquals(WorldReplica.ApplyResult.NEEDS_SNAPSHOT,
                    new WorldReplica(stream.get()).apply(delta));
            assertEquals(WorldReplica.ApplyResult.APPLIED, replica.apply(delta));
            assertEquals(WorldReplica.ApplyResult.STALE, replica.apply(snapshot));
            assertEquals(7, replica.inputSequence());
            assertEquals(3, replica.tick());
            assertEquals(-2, replica.get(1).x());
            assertEquals(-5, replica.get(4).x());
            assertNull(replica.get(2));
            assertEquals(WorldReplica.ApplyResult.WRONG_STREAM,
                    new WorldReplica(UUID.randomUUID()).apply(snapshot));

            zone.submit(world -> {
                assertTrue(world.resynchronize(stream.get()));
                assertFalse(world.acknowledge(stream.get(), delta.revision()));
                world.despawn(1);
                assertTrue(world.spawn(state(1, 0, 0)));
                assertEquals(-1, world.inputSequence(stream.get()));
                assertFalse(world.recordInput(stream.get(), 8));
            });
            zone.advance(STEP);
            assertTrue(frame.get().isSnapshot());
            assertTrue(frame.get().revision() > delta.revision());
            assertEquals(WorldReplica.ApplyResult.APPLIED, replica.apply(frame.get()));
            assertTrue(replica.snapshot().isEmpty());
            zone.submit(world -> assertTrue(world.detach(stream.get())));
            zone.advance(STEP);
            assertNull(frame.get());
        }
    }

    @Test
    void manyProducersExecuteAcceptedCommandsOnceOnTheWriter() throws Exception {
        int total = 1200;
        var count = new AtomicInteger();
        var duplicates = new boolean[total];
        Thread writer = Thread.currentThread();
        try (var zone = new WorldZone("one", config(total, 80), delta -> {
        }, world -> {
        });
             var producers = Executors.newFixedThreadPool(6)) {
            var start = new CountDownLatch(1);
            var futures = new ArrayList<Future<?>>();
            for (int producer = 0; producer < 6; producer++) {
                int first = producer * 200;
                futures.add(producers.submit(() -> {
                    start.await();
                    for (int i = first; i < first + 200; i++) {
                        int id = i;
                        assertTrue(zone.submit(world -> {
                            assertSame(writer, Thread.currentThread());
                            assertFalse(duplicates[id]);
                            duplicates[id] = true;
                            count.incrementAndGet();
                        }));
                    }
                    return null;
                }));
            }
            start.countDown();
            for (var future : futures) {
                future.get(WAIT_SECONDS, TimeUnit.SECONDS);
            }
            for (int i = 0; i < 15; i++) {
                zone.advance(STEP);
            }
            assertEquals(total, count.get());
        }
    }

    @Test
    void drainsWhileProducersAreStillActive() throws Exception {
        var executed = new AtomicInteger();
        var start = new CountDownLatch(1);
        try (var zone = new WorldZone("one", config(32, 8), delta -> {
        }, world -> {
        });
             var pool = Executors.newFixedThreadPool(5)) {
            var writer = pool.submit(() -> {
                start.countDown();
                while (executed.get() < 400 && !Thread.currentThread().isInterrupted()) {
                    if (zone.advance(STEP) == 1) {
                        Thread.yield();
                    }
                }
            });
            var futures = new ArrayList<Future<?>>();
            try {
                for (int i = 0; i < 4; i++) {
                    futures.add(pool.submit(() -> {
                        start.await();
                        for (int j = 0; j < 100; j++) {
                            while (!zone.submit(world -> executed.incrementAndGet())) {
                                if (Thread.currentThread().isInterrupted()) {
                                    return null;
                                }
                                Thread.yield();
                            }
                        }
                        return null;
                    }));
                }
                for (var future : futures) {
                    future.get(WAIT_SECONDS, TimeUnit.SECONDS);
                }
                writer.get(WAIT_SECONDS, TimeUnit.SECONDS);
                assertEquals(400, executed.get());
            } finally {
                writer.cancel(true);
                for (var future : futures) {
                    future.cancel(true);
                }
            }
        }
    }

    @Test
    void zoneClosesAndClearsQueuedWorkOnFailure() {
        try (var zone = new WorldZone("one", config(4, 2), delta -> {
        }, world -> {
        })) {
            zone.submit(world -> world.advance(STEP));
            zone.submit(world -> {
                throw new AssertionError("Should have been discarded");
            });
            assertThrows(IllegalStateException.class, () -> zone.advance(STEP));
            assertEquals(0, zone.advance(STEP));
            assertFalse(zone.submit(world -> {
            }));
        }
    }

    @Test
    void schedulerTicksWithoutInputAndZonesCanRunConcurrently() throws Exception {
        var entered = new CountDownLatch(2);
        var release = new CountDownLatch(1);
        ExecuteSystem simulation = delta -> {
            entered.countDown();
            try {
                assertTrue(release.await(WAIT_SECONDS, TimeUnit.SECONDS));
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new AssertionError(exception);
            }
        };
        try (var scheduler = Executors.newScheduledThreadPool(2);
             var one = new WorldZone("one", config(4, 2), simulation, world -> {
             });
             var two = new WorldZone("two", config(4, 2), simulation, world -> {
             })) {
            var first = one.schedule(scheduler);
            var second = two.schedule(scheduler);
            try {
                assertTrue(entered.await(WAIT_SECONDS, TimeUnit.SECONDS));
                assertThrows(IllegalStateException.class, () -> one.advance(STEP));
            } finally {
                release.countDown();
                first.cancel(false);
                second.cancel(false);
            }
        }
    }

    @Test
    void predictionReplaysRemainingInputAndHandlesCapacityAndInterpolation() {
        var initial = state(1, 0, 0);
        var prediction = new InputPrediction<Float>(initial, 2,
                (entity, movement) -> entity.at(entity.x() + movement, entity.y()));
        assertTrue(prediction.predict(1, 5f));
        assertTrue(prediction.predict(2, 2f));
        assertFalse(prediction.predict(3, 2f));
        assertEquals(6, prediction.reconcile(initial.at(4, 0), 1).x());
        assertTrue(prediction.predict(3, 2f));
        assertEquals(8, prediction.state().x());
        assertThrows(IllegalArgumentException.class, () -> prediction.reconcile(initial, 0));
        assertNotEquals(initial, prediction.state());
        assertEquals(2, initial.interpolatePosition(initial.at(8, 0), .25f).x());
    }
}
