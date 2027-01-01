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

package com.tenio.engine.fsm;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import com.tenio.engine.fsm.entity.AbstractEntity;
import com.tenio.engine.fsm.entity.Telegram;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Checks immediate and delayed FSM delivery, callback reentrancy, bounds and registration fencing. */
class MessageDispatcherTest {

    private EntityManager entityManager;
    private MessageDispatcher dispatcher;

    @BeforeEach
    void setUp() {
        entityManager = new EntityManager();
        dispatcher = new MessageDispatcher(entityManager);
    }

    @Test
    void testConstructor() {
        var results = new ArrayList<Boolean>();
        var freshDispatcher = new MessageDispatcher(entityManager);
        freshDispatcher.listen((telegram, handled) -> results.add(handled));
        freshDispatcher.update(0f);
        assertTrue(results.isEmpty());
    }

    @Test
    void testDispatchMessageWithUnknownReceiverDoesNotThrow() {
        assertDoesNotThrow(() -> dispatcher.dispatchMessage(10.0, "Sender", "Receiver", 1, null));
    }

    @Test
    void testDispatchMessageImmediateHandledNotifiesListener() {
        List<Boolean> results = new ArrayList<>();
        entityManager.register(new TestEntity("receiver", true));
        dispatcher.listen((msg, handled) -> results.add(handled));
        dispatcher.dispatchMessage(0, "sender", "receiver", 1, null);
        assertFalse(results.isEmpty());
        assertTrue(results.get(0));
    }

    @Test
    void testDispatchMessageImmediateUnhandledNotifiesListener() {
        List<Boolean> results = new ArrayList<>();
        entityManager.register(new TestEntity("receiver", false));
        dispatcher.listen((msg, handled) -> results.add(handled));
        dispatcher.dispatchMessage(0, "sender", "receiver", 1, null);
        assertFalse(results.isEmpty());
        assertFalse(results.get(0));
    }

    @Test
    void testDispatchMessageWithDelayDoesNotThrow() {
        entityManager.register(new TestEntity("receiver", true));
        assertDoesNotThrow(() -> dispatcher.dispatchMessage(10.0, "sender", "receiver", 1, null));
    }

    @Test
    void testUpdateDoesNotThrow() {
        assertDoesNotThrow(() -> dispatcher.update(0.5f));
    }

    @Test
    void testListenDoesNotThrow() {
        assertDoesNotThrow(() -> dispatcher.listen(mock(MessageListener.class)));
    }

    @Test
    void testClearDoesNotThrow() {
        assertDoesNotThrow(() -> dispatcher.clear());
    }

    /** Verifies subsecond monotonic timing, FIFO equal deadlines, capacity and per-update bounds. */
    @Test
    void deliversOnlyDueMessagesInFifoOrder() {
        var now = new AtomicLong();
        var messages = new ArrayList<Integer>();
        var bounded = new MessageDispatcher(entityManager, 2, 1, now::get);
        entityManager.register(new TestEntity("target", true));
        bounded.listen((telegram, handled) -> messages.add(telegram.getType()));
        bounded.dispatchMessage(0.1, "sender", "target", 1, null);
        bounded.dispatchMessage(0.1, "sender", "target", 2, null);
        assertThrows(RejectedExecutionException.class,
                () -> bounded.dispatchMessage(0.1, "sender", "target", 3, null));
        now.set(TimeUnit.MILLISECONDS.toNanos(99));
        bounded.update(0);
        assertTrue(messages.isEmpty());
        now.set(TimeUnit.MILLISECONDS.toNanos(100));
        bounded.update(0);
        assertEquals(List.of(1), messages);
        bounded.update(0);
        assertEquals(List.of(1, 2), messages);
    }

    /** Validates reentrant callback clearing, and exact registration fencing after re-registration. */
    @Test
    void callbackCanClearAndOldLifetimeCannotReceive() {
        var now = new AtomicLong();
        var bounded = new MessageDispatcher(entityManager, 4, 4, now::get);
        var entity = new TestEntity("target", true);
        entityManager.register(entity);
        var received = new ArrayList<Integer>();
        bounded.listen((telegram, handled) -> {
            received.add(telegram.getType());
            bounded.update(0);
            bounded.clear();
        });
        bounded.dispatchMessage(0.1, "sender", "target", 1, null);
        entityManager.remove("target");
        entityManager.register(entity);
        bounded.dispatchMessage(0.1, "sender", "target", 2, null);
        bounded.dispatchMessage(0.1, "sender", "target", 3, null);
        now.set(TimeUnit.MILLISECONDS.toNanos(100));
        bounded.update(0);
        assertEquals(List.of(2), received);
    }

    /** FSM receiver fixture with a configurable handling result. */
    private static class TestEntity extends AbstractEntity {

        private final boolean handleResult;

        TestEntity(String id, boolean handleResult) {
            super(id);
            this.handleResult = handleResult;
        }

        @Override
        public void update(float deltaTime) {}

        @Override
        public boolean handleMessage(Telegram msg) {
            return handleResult;
        }
    }
}
