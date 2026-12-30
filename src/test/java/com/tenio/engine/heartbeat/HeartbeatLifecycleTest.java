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

package com.tenio.engine.heartbeat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tenio.engine.message.ExtraMessage;
import com.tenio.engine.physic2d.graphic.Paint;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

/** Exercises bounded admission, exact shutdown, FIFO scheduling and callback lock isolation. */
class HeartbeatLifecycleTest {

    /** Maximum fixture wait in seconds. */
    private static final long WAIT_SECONDS = 5;
    /** Maximum fixture wait as a duration. */
    private static final Duration WAIT = Duration.ofSeconds(WAIT_SECONDS);

    /** A stopping callback retains admission until the owning thread actually terminates. */
    @Test
    void stoppingLoopHoldsAdmissionSlot() throws InterruptedException {
        var manager = new HeartBeatManagerImpl(2);
        manager.initialize(1);
        var entered = new CountDownLatch(1);
        var allowExit = new CountDownLatch(1);
        var loop = new TestLoop(() -> {
            entered.countDown();
            waitForReleaseIgnoringInterrupt(allowExit);
        }, ignored -> { });
        try {
            manager.create("first", loop);
            assertTrue(entered.await(WAIT_SECONDS, TimeUnit.SECONDS));
            manager.sendMessage("first", null, 10);
            manager.sendMessage("first", null, 10);
            assertThrows(RejectedExecutionException.class, () -> manager.sendMessage("first", null, 10));
            manager.dispose("first");
            assertFalse(manager.contains("first"));
            assertThrows(RejectedExecutionException.class,
                    () -> manager.create("next", new TestLoop(() -> { }, ignored -> { })));
            allowExit.countDown();
            assertTrue(manager.awaitQuiescence(WAIT));
            var replacement = new TestLoop(() -> { }, ignored -> { });
            manager.create("first", replacement);
            assertTrue(manager.contains("first"));
        } finally {
            allowExit.countDown();
            manager.clear();
            assertTrue(manager.awaitQuiescence(WAIT));
        }
    }

    /** A blocked message callback must not block other producers from entering the mailbox. */
    @Test
    void callbackDoesNotHoldMailboxMonitor() throws InterruptedException {
        var manager = new HeartBeatManagerImpl(4);
        manager.initialize(1);
        var entered = new CountDownLatch(1);
        var allowExit = new CountDownLatch(1);
        var producerFinished = new CountDownLatch(1);
        var delivered = new CountDownLatch(3);
        var invocations = new AtomicInteger();
        var loop = new TestLoop(() -> { }, ignored -> {
            if (invocations.incrementAndGet() == 1) {
                entered.countDown();
                waitForReleaseIgnoringInterrupt(allowExit);
                manager.sendMessage("game", null);
            }
            delivered.countDown();
        });
        try {
            manager.create("game", loop);
            manager.sendMessage("game", null);
            assertTrue(entered.await(WAIT_SECONDS, TimeUnit.SECONDS));
            var sender = Thread.ofVirtual().start(() -> {
                manager.sendMessage("game", null);
                producerFinished.countDown();
            });
            assertTrue(producerFinished.await(WAIT_SECONDS, TimeUnit.SECONDS));
            allowExit.countDown();
            assertTrue(delivered.await(WAIT_SECONDS, TimeUnit.SECONDS));
            sender.join();
            assertEquals(3, invocations.get());
        } finally {
            allowExit.countDown();
            manager.clear();
            assertTrue(manager.awaitQuiescence(WAIT));
        }
    }

    /** Deadline arithmetic and ordering continue to work across nanoTime's signed rollover. */
    @Test
    void monotonicDeadlineUsesSubsecondFifo() {
        long initial = Long.MAX_VALUE - TimeUnit.MILLISECONDS.toNanos(20);
        var first = HeartbeatMessage.newInstance(null, 0.1, initial);
        var second = HeartbeatMessage.newInstance(null, 0.1, initial);
        assertFalse(first.isDue(initial + TimeUnit.MILLISECONDS.toNanos(99)));
        assertTrue(first.isDue(initial + TimeUnit.MILLISECONDS.toNanos(100)));
        assertTrue(first.compareTo(second) > 0);
    }

    private static void waitForReleaseIgnoringInterrupt(CountDownLatch latch) {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(WAIT_SECONDS);
        while (latch.getCount() > 0) {
            long remaining = deadline - System.nanoTime();
            if (remaining <= 0) {
                throw new AssertionError("Fixture release timed out");
            }
            try {
                assertTrue(latch.await(remaining, TimeUnit.NANOSECONDS));
            } catch (InterruptedException ignored) {
                // Deliberately keep this fixture alive until the test releases it.
            }
        }
    }

    /** Headless simulation fixture with explicit creation and message callbacks. */
    private static final class TestLoop extends AbstractHeartBeat {

        private final Runnable create;
        private final Consumer<ExtraMessage> message;

        private TestLoop(Runnable create, Consumer<ExtraMessage> message) {
            this.create = create;
            this.message = message;
        }

        @Override
        protected void onCreate() {
            create.run();
        }

        @Override
        protected void onMessage(ExtraMessage payload) {
            message.accept(payload);
        }

        @Override
        protected void onUpdate(float deltaTime) {
        }

        @Override
        protected void onRender(Paint paint) {
        }

        @Override
        protected void onPause() {
        }

        @Override
        protected void onResume() {
        }

        @Override
        protected void onDispose() {
        }

        @Override
        protected void onAction1() {
        }

        @Override
        protected void onAction2() {
        }

        @Override
        protected void onAction3() {
        }
    }
}
