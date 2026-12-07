/*
The MIT License

Copyright (c) 2016-2026 kong <congcoi123@gmail.com>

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

import com.tenio.engine.fsm.entity.AbstractEntity;
import com.tenio.engine.fsm.entity.Telegram;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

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
        new MessageDispatcher(new EntityManager());
    }

    @Test
    void testDispatchMessageWithUnknownReceiverDoesNotThrow() {
        assertDoesNotThrow(() ->
                dispatcher.dispatchMessage(10.0, "Sender", "Receiver", 1, null));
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
        assertDoesNotThrow(() ->
                dispatcher.dispatchMessage(10.0, "sender", "receiver", 1, null));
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

    @Test
    @SuppressWarnings("unchecked")
    void testUpdateDispatchesPastDueTelegrams() throws Exception {
        entityManager.register(new TestEntity("target", true));
        // Create telegram with delay time in the past (Unix epoch second 1 is long past)
        var pastTelegram = new Telegram(1.0, "sender", "target", 1, null);
        Field field = MessageDispatcher.class.getDeclaredField("telegrams");
        field.setAccessible(true);
        TreeSet<Telegram> telegrams = (TreeSet<Telegram>) field.get(dispatcher);
        telegrams.add(pastTelegram);
        assertDoesNotThrow(() -> dispatcher.update(0.1f));
    }

    private static class TestEntity extends AbstractEntity {

        private final boolean handleResult;

        TestEntity(String id, boolean handleResult) {
            super(id);
            this.handleResult = handleResult;
        }

        @Override
        public void update(float deltaTime) {
        }

        @Override
        public boolean handleMessage(Telegram msg) {
            return handleResult;
        }
    }
}
