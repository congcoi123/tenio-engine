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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tenio.engine.ecs.basis.Component;
import com.tenio.engine.ecs.basis.implement.ContextImpl;
import com.tenio.engine.ecs.basis.implement.ContextInfo;
import com.tenio.engine.ecs.basis.implement.EntityImpl;
import com.tenio.engine.fsm.entity.Telegram;
import com.tenio.engine.physic2d.common.BaseGameEntity;
import com.tenio.engine.physic2d.math.Vector2;
import com.tenio.engine.physic2d.utility.CellSpacePartition;
import java.util.ArrayList;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

/**
 * Synthetic headless workloads covering logical entity lifecycle, physics queries and bounded
 * fixed-step scheduling. Timing is reported, not used as a machine-specific assertion.
 */
public class EnginePressureTest {

    /** Active entity capacity for the ECS workload. */
    private static final int ECS_CAPACITY = 512;
    /** Number of complete ECS population cycles. */
    private static final int ECS_CYCLES = 20;
    /** Number of physics entities. */
    private static final int PHYSICS_ENTITIES = 2048;
    /** Number of spatial queries. */
    private static final int PHYSICS_QUERIES = 4096;
    /** Width and height of the physics grid in world units. */
    private static final int WORLD_SIZE = 512;
    /** Number of cells on each axis. */
    private static final int GRID_CELLS = 32;
    /** Circular neighbor radius, in world units. */
    private static final float QUERY_RADIUS = 12f;
    /** Maximum admitted commands per tick in the scheduler workload. */
    private static final int COMMAND_CAPACITY = 256;
    /** Number of scheduler cycles. */
    private static final int TICKS = 1000;
    /** Fixed simulation tick size, in milliseconds. */
    private static final long STEP_MILLIS = 50;

    /** Exercises repeated component attachment, replacement, repayment and exact retirement. */
    @Test
    void ecsOwnershipPressure() {
        var info = new ContextInfo("bench", new String[]{"value"}, new Class<?>[]{Value.class}, 1);
        var context = new ContextImpl<>(info, ValueEntity.class, ECS_CAPACITY);
        var entities = new ArrayList<ValueEntity>(ECS_CAPACITY);
        long operationCount = 0;
        long started = System.nanoTime();
        ValueEntity previous = null;
        for (int cycle = 0; cycle < ECS_CYCLES; cycle++) {
            for (int i = 0; i < ECS_CAPACITY; i++) {
                var entity = context.createEntity();
                if (previous != null) {
                    assertNotSame(previous, entity);
                    context.destroyEntity(previous);
                }
                var pool = entity.getComponentPool(0);
                entity.setComponent(0, pool.get());
                var replacement = (Value) pool.get();
                replacement.number = i;
                entity.replaceComponent(0, replacement);
                assertEquals(i, ((Value) entity.getComponent(0)).number);
                entities.add(entity);
                operationCount++;
            }
            previous = entities.getFirst();
            for (var entity : entities) {
                context.destroyEntity(entity);
            }
            entities.clear();
            assertEquals(0, context.getEntitiesCount());
            var pool = previous.getComponentPool(0);
            assertEquals(pool.getPoolSize(), pool.getAvailableSlot());
        }
        report("ecs-ownership", operationCount, System.nanoTime() - started, context.getEntitiesCount());
    }

    /** Runs indexed circular queries and overflow-safe normalization without graphics. */
    @Test
    void physicsQueryPressure() {
        var partition = new CellSpacePartition<Body>(WORLD_SIZE, WORLD_SIZE, GRID_CELLS, GRID_CELLS,
                PHYSICS_ENTITIES);
        var bodies = new ArrayList<Body>(PHYSICS_ENTITIES);
        for (int i = 0; i < PHYSICS_ENTITIES; i++) {
            var body = new Body(i % WORLD_SIZE, i / WORLD_SIZE * GRID_CELLS);
            partition.addEntity(body);
            partition.addEntity(body);
            bodies.add(body);
        }
        long accepted = 0;
        var vector = Vector2.newInstance();
        long started = System.nanoTime();
        for (int i = 0; i < PHYSICS_QUERIES; i++) {
            var origin = bodies.get(i % PHYSICS_ENTITIES);
            vector.set(origin.getPosition()).normalize();
            assertTrue(Float.isFinite(vector.x) && Float.isFinite(vector.y));
            partition.calculateNeighbors(origin.getPosition(), QUERY_RADIUS);
            int hits = 0;
            for (var entity = partition.getFrontOfNeighbor(); entity != null;
                    entity = partition.getNextOfNeighbor()) {
                hits++;
            }
            assertTrue(hits > 0 && hits <= PHYSICS_ENTITIES);
            accepted += hits;
        }
        assertTrue(partition.removeEntity(bodies.getFirst()));
        assertFalse(partition.removeEntity(bodies.getFirst()));
        report("physics-queries", PHYSICS_QUERIES, System.nanoTime() - started, accepted);
    }

    /** Proves the queue rejects overflow and every admitted command executes once in a fixed step. */
    @Test
    void boundedZoneSchedulerPressure() {
        long step = TimeUnit.MILLISECONDS.toNanos(STEP_MILLIS);
        var count = new AtomicLong();
        var config = new ZoneConfig(step, 1, COMMAND_CAPACITY, COMMAND_CAPACITY, 1, 1, 1, 1);
        try (var zone = new WorldZone("scheduler-bench", config, (world, delta) -> { }, world -> { })) {
            long started = System.nanoTime();
            for (int i = 0; i < TICKS; i++) {
                for (int j = 0; j < COMMAND_CAPACITY; j++) {
                    assertTrue(zone.submit(world -> count.incrementAndGet()));
                }
                assertFalse(zone.submit(world -> count.incrementAndGet()));
                assertEquals(1, zone.advance(step));
            }
            long commands = (long) TICKS * COMMAND_CAPACITY;
            assertEquals(commands, count.get());
            report("bounded-scheduler", commands, System.nanoTime() - started, TICKS);
        }
    }

    private static void report(String name, long operations, long nanos, long observed) {
        System.out.printf(Locale.ROOT, "TENIO_BENCHMARK %s operations=%d nanos=%d nsPerOp=%.3f observed=%d%n",
                name, operations, nanos, (double) nanos / operations, observed);
    }

    /** Mutable pooled component used to exercise lifecycle replacement. */
    public static final class Value implements Component {
        private int number;
    }

    /** ECS test entity with an accessible construction entry point. */
    public static final class ValueEntity extends EntityImpl {
    }

    /** Minimal physics body without a drawing or networking dependency. */
    private static final class Body extends BaseGameEntity {

        private Body(float x, float y) {
            setPosition(x, y);
        }

        @Override
        public void update(float deltaTime) {
        }

        @Override
        public boolean handleMessage(Telegram telegram) {
            return false;
        }
    }
}
