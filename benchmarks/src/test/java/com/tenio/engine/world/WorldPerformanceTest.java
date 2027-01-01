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
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.management.ThreadMXBean;
import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.Locale;
import java.util.Random;
import java.util.UUID;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * Repeatable synthetic tick workload. Timings are observations, with no machine-specific pass gate.
 */
class WorldPerformanceTest {

    /** Fixed simulation duration per test tick, in nanoseconds. */
    private static final long STEP = 50_000_000;
    /** Number of unmeasured simulation ticks in each benchmark. */
    private static final int WARMUP = 200;
    /** Number of measured simulation ticks in each benchmark. */
    private static final int SAMPLES = 300;

    private static void measure(String scenario, int players, int count, int width) {
        var config = new ZoneConfig(STEP, 2, 16, 16, count, players, 24, 32);
        var streams = new UUID[players];
        var frames = new long[players];
        var work = new long[2];
        var states = new WorldEntity[count];
        var random = new Random(455);
        try (var zone = new WorldZone(scenario, config, (world, delta) -> {
            for (int i = 0; i < players; i++) {
                var old = states[i];
                var next = old.at((old.x() + 1) % width, old.y());
                states[i] = next;
                if (!world.update(next)) {
                    throw new AssertionError("Missing simulated entity");
                }
            }
        }, world -> {
            for (int i = 0; i < players; i++) {
                var frame = world.frame(streams[i]);
                frames[i] = frame.revision();
                work[0] += frame.upserts().size();
                work[1] += frame.removals().size();
            }
        })) {
            assertTrue(zone.submit(world -> {
                for (int i = 0; i < count; i++) {
                    var state = SpatialHashTest.state(i + 1L, random.nextFloat(width),
                            random.nextFloat(width));
                    states[i] = state;
                    assertTrue(world.spawn(state));
                    if (i < players) {
                        streams[i] = world.observe(state.id(), 32);
                    }
                }
            }));
            zone.advance(STEP);
            Consumer<WorldZone> acknowledge = world -> {
                for (int i = 0; i < players; i++) {
                    if (!world.acknowledge(streams[i], frames[i])) {
                        throw new AssertionError("Unexpected baseline");
                    }
                }
            };
            for (int i = 0; i < WARMUP; i++) {
                zone.submit(acknowledge);
                zone.advance(STEP);
            }
            work[0] = 0;
            work[1] = 0;
            var times = new long[SAMPLES];
            final long initialAllocation = allocatedBytes();
            long initialGc = gcMillis();
            for (int i = 0; i < SAMPLES; i++) {
                long start = System.nanoTime();
                zone.submit(acknowledge);
                if (zone.advance(STEP) != 1) {
                    throw new AssertionError("Benchmark must advance one tick");
                }
                times[i] = System.nanoTime() - start;
            }
            final long allocation = allocatedBytes();
            final long gc = gcMillis() - initialGc;
            Arrays.sort(times);
            long overBudget = Arrays.stream(times).filter(nanos -> nanos > STEP).count();
            assertEquals(501, frames[0]);
            assertTrue(work[0] >= (long) SAMPLES * players);
            double allocationMib = initialAllocation < 0 || allocation < 0 ? -1
                    : (allocation - initialAllocation) / (1024.0 * 1024 * SAMPLES);
            System.out.printf(Locale.ROOT,
                    "%s players=%d entities=%d p50=%.3fms p95=%.3fms p99=%.3fms max=%.3fms "
                            + "over50ms=%d allocatedMiB/tick=%.3f gcMs=%d upserts/tick=%.0f removals/tick=%.0f%n",
                    scenario, players, count, percentile(times, .50), percentile(times, .95),
                    percentile(times, .99), percentile(times, 1), overBudget, allocationMib, gc,
                    work[0] / (double) SAMPLES, work[1] / (double) SAMPLES);
        }
    }

    private static double percentile(long[] times, double quantile) {
        return times[(int) Math.ceil(times.length * quantile) - 1] / 1_000_000.0;
    }

    private static long spatialCount(SpatialHash index, WorldEntity[] queries) {
        var count = new long[1];
        Consumer<WorldEntity> collect = ignored -> count[0]++;
        for (var center : queries) {
            index.visit(center.x(), center.y(), 32, collect);
        }
        return count[0];
    }

    private static long bruteForce(WorldEntity[] entities, WorldEntity[] queries) {
        long count = 0;
        for (var center : queries) {
            for (var entity : entities) {
                double dx = (double) entity.x() - center.x();
                double dy = (double) entity.y() - center.y();
                if (dx * dx + dy * dy <= 1024) {
                    count++;
                }
            }
        }
        return count;
    }

    private static long allocatedBytes() {
        if (ManagementFactory.getThreadMXBean() instanceof ThreadMXBean bean
                && bean.isThreadAllocatedMemorySupported() && bean.isThreadAllocatedMemoryEnabled()) {
            return bean.getCurrentThreadAllocatedBytes();
        }
        return -1;
    }

    private static long gcMillis() {
        return ManagementFactory.getGarbageCollectorMXBeans().stream()
                .mapToLong(bean -> Math.max(0, bean.getCollectionTime())).sum();
    }

    @Test
    @Timeout(30)
    void measuresSpatialQueriesAgainstBruteForce() {
        var index = new SpatialHash(24);
        var entities = new WorldEntity[10_000];
        var random = new Random(455);
        for (int i = 0; i < entities.length; i++) {
            entities[i] = SpatialHashTest.state(i + 1L, random.nextFloat(1600), random.nextFloat(1600));
            index.put(entities[i]);
        }
        var queries = Arrays.copyOf(entities, 2000);
        for (int i = 0; i < 3; i++) {
            assertEquals(bruteForce(entities, queries), spatialCount(index, queries));
        }
        var spatialTimes = new long[7];
        var bruteTimes = new long[7];
        long matches = 0;
        for (int i = 0; i < spatialTimes.length; i++) {
            long start = System.nanoTime();
            matches = spatialCount(index, queries);
            spatialTimes[i] = System.nanoTime() - start;
            start = System.nanoTime();
            long expected = bruteForce(entities, queries);
            bruteTimes[i] = System.nanoTime() - start;
            assertEquals(expected, matches);
        }
        Arrays.sort(spatialTimes);
        Arrays.sort(bruteTimes);
        System.out.printf(Locale.ROOT,
                "spatial entities=%d queries=%d hits=%d indexP50=%.3fms bruteP50=%.3fms%n",
                entities.length, queries.length, matches, percentile(spatialTimes, .50),
                percentile(bruteTimes, .50));
    }

    @Test
    @Timeout(60)
    void measuresDistributedAndHotspotVisibility() {
        measure("distributed-100", 100, 1000, 512);
        measure("distributed-500", 500, 5000, 1152);
        measure("distributed-1000", 1000, 10000, 1600);
        measure("hotspot-500", 500, 5000, 96);
    }
}
