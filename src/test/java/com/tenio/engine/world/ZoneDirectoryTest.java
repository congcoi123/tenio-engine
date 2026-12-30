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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/** Tests exact source ownership, portal transfer rejection and concurrent zone contention. */
@Timeout(15)
class ZoneDirectoryTest {

    /** Fixed simulation duration per test tick, in nanoseconds. */
    private static final long STEP = 50_000_000;

    /** Maximum simultaneous fixture operation wait, in seconds. */
    private static final long WAIT_SECONDS = 5;

    private static ZoneConfig config(int entities) {
        return new ZoneConfig(STEP, 2, 8, 8, entities, 4, 8, 20);
    }

    private static ZoneTransfer.Request request(WorldZone source, WorldZone destination,
                                                float x, float y) {
        var result = new AtomicReference<ZoneTransfer.Request>();
        assertTrue(source.submit(world ->
                result.set(world.prepareTransfer(1, destination.id(), x, y))));
        source.advance(STEP);
        return result.get();
    }

    private static WorldZone zone(String name, int capacity) {
        return new WorldZone(name, config(capacity), delta -> {
        }, world -> {
        });
    }

    @Test
    void commitsPortalOwnershipAndReleasesSourceObserver() {
        var directory = new ZoneDirectory();
        var observer = new AtomicReference<UUID>();
        var sourceFrame = new AtomicReference<WorldFrame>();
        var original = new WorldEntity(1, 2, 0, 0, 5, 6, 8);
        try (var source = new WorldZone("source", config(2), delta -> {
        },
                world -> sourceFrame.set(world.frame(observer.get())));
             var destination = zone("destination", 2)) {
            assertTrue(directory.register(source));
            assertTrue(directory.register(destination));
            assertFalse(directory.register(source));
            source.submit(world -> {
                world.spawn(original);
                observer.set(world.observe(1, 10));
            });
            source.advance(STEP);
            assertNotNull(sourceFrame.get());
            var portal = request(source, destination, -2, 4);
            assertEquals(ZoneTransfer.Result.TRANSFERRED, directory.tryTransfer(portal));
            assertEquals(ZoneTransfer.Result.ENTITY_ABSENT, directory.tryTransfer(portal));
            source.submit(world -> assertNull(world.get(1)));
            destination.submit(world -> assertEquals(original.at(-2, 4), world.get(1)));
            source.advance(STEP);
            destination.advance(STEP);
            assertNull(sourceFrame.get());
            assertEquals(ZoneTransfer.Result.TRANSFERRED,
                    directory.tryTransfer(request(destination, source, 0, 0)));
            assertEquals(ZoneTransfer.Result.STALE_REQUEST, directory.tryTransfer(portal));
            assertTrue(directory.unregister(destination));
            assertFalse(directory.unregister(destination));
            assertEquals(ZoneTransfer.Result.ZONE_UNAVAILABLE, directory.tryTransfer(portal));
        }
    }

    @Test
    void rejectedDestinationLeavesSourceIntactAndClosedZoneRejectsTransfer() {
        var directory = new ZoneDirectory();
        try (var source = zone("source", 2); var destination = zone("destination", 1)) {
            directory.register(source);
            directory.register(destination);
            source.submit(world -> world.spawn(state(1, 0, 0)));
            destination.submit(world -> world.spawn(state(2, 0, 0)));
            source.advance(STEP);
            destination.advance(STEP);
            var portal = request(source, destination, 3, 4);
            assertEquals(ZoneTransfer.Result.DESTINATION_REJECTED, directory.tryTransfer(portal));
            source.submit(world -> assertEquals(state(1, 0, 0), world.get(1)));
            source.advance(STEP);
            destination.close();
            assertFalse(destination.submit(world -> {
            }));
            assertEquals(ZoneTransfer.Result.ZONE_UNAVAILABLE, directory.tryTransfer(portal));
            assertThrows(IllegalArgumentException.class,
                    () -> new ZoneTransfer.Request(1, "same", "same", 1, 2, UUID.randomUUID()));
        }
    }

    @Test
    void returnsBusyWhileSimulationOwnsEitherZone() throws Exception {
        var directory = new ZoneDirectory();
        var inside = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        try (var source = zone("source", 2);
             var destination = new WorldZone("destination", config(2), delta -> {
                 inside.countDown();
                 try {
                     assertTrue(release.await(WAIT_SECONDS, TimeUnit.SECONDS));
                 } catch (InterruptedException exception) {
                     Thread.currentThread().interrupt();
                     throw new AssertionError(exception);
                 }
             }, world -> {
             });
             var executor = Executors.newSingleThreadExecutor()) {
            directory.register(source);
            directory.register(destination);
            source.submit(world -> world.spawn(state(1, 0, 0)));
            source.advance(STEP);
            var advance = executor.submit(() -> destination.advance(STEP));
            var portal = request(source, destination, 3, 4);
            try {
                assertTrue(inside.await(WAIT_SECONDS, TimeUnit.SECONDS));
                assertEquals(ZoneTransfer.Result.BUSY, directory.tryTransfer(portal));
            } finally {
                release.countDown();
            }
            assertEquals(1, advance.get(WAIT_SECONDS, TimeUnit.SECONDS));
            assertEquals(ZoneTransfer.Result.TRANSFERRED, directory.tryTransfer(portal));
        }
    }

    @Test
    void racingTransfersCommitExactlyOneDestination() throws Exception {
        var directory = new ZoneDirectory();
        try (var source = zone("source", 1);
             var west = zone("west", 1);
             var east = zone("east", 1);
             var executor = Executors.newFixedThreadPool(2)) {
            directory.register(source);
            directory.register(west);
            directory.register(east);
            source.submit(world -> world.spawn(state(1, 0, 0)));
            var westRequest = request(source, west, 4, 0);
            var eastRequest = request(source, east, 5, 0);
            var start = new CountDownLatch(1);
            var first = executor.submit(() -> {
                start.await();
                return directory.tryTransfer(westRequest);
            });
            var second = executor.submit(() -> {
                start.await();
                return directory.tryTransfer(eastRequest);
            });
            start.countDown();
            var westResult = first.get(WAIT_SECONDS, TimeUnit.SECONDS);
            var eastResult = second.get(WAIT_SECONDS, TimeUnit.SECONDS);
            assertTrue((westResult == ZoneTransfer.Result.TRANSFERRED)
                    ^ (eastResult == ZoneTransfer.Result.TRANSFERRED));
            assertEquals(ZoneTransfer.Result.ENTITY_ABSENT, directory.tryTransfer(westRequest));
            assertEquals(ZoneTransfer.Result.ENTITY_ABSENT, directory.tryTransfer(eastRequest));
            west.submit(world -> assertEquals(westResult == ZoneTransfer.Result.TRANSFERRED,
                    world.get(1) != null));
            east.submit(world -> assertEquals(eastResult == ZoneTransfer.Result.TRANSFERRED,
                    world.get(1) != null));
            west.advance(STEP);
            east.advance(STEP);
        }
    }
}
