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

package com.tenio.engine.fsm.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import com.tenio.engine.message.ExtraMessage;
import org.junit.jupiter.api.Test;

/** Checks message envelope identity, delivery time, ordering and diagnostic formatting. */
class TelegramTest {

    @Test
    void testConstructor() {
        Telegram actualTelegram = new Telegram();
        assertEquals(-1.0, actualTelegram.getDelayTime());
        assertNull(actualTelegram.getInfo());
        assertNull(actualTelegram.getReceiver());
        assertNull(actualTelegram.getSender());
        assertEquals(-1, actualTelegram.getType());
    }

    @Test
    void testConstructor2() {
        Telegram actualTelegram = new Telegram();
        assertTrue(actualTelegram.getCreatedTime() > 0);
        assertEquals(-1, actualTelegram.getType());
        assertNull(actualTelegram.getSender());
        assertNull(actualTelegram.getReceiver());
        assertEquals(-1.0, actualTelegram.getDelayTime());
    }

    @Test
    void testConstructor3() {
        Telegram actualTelegram = new Telegram(10.0, "Sender", "Receiver", 1);

        assertEquals(1, actualTelegram.getType());
        assertEquals("Sender", actualTelegram.getSender());
        assertEquals("Receiver", actualTelegram.getReceiver());
        assertNull(actualTelegram.getInfo());
        assertEquals(10.0, actualTelegram.getDelayTime());
    }

    @Test
    void testConstructor4() {
        Telegram actualTelegram = new Telegram(10.0, "Sender", "Receiver", 1, mock(ExtraMessage.class));

        assertEquals(1, actualTelegram.getType());
        assertEquals("Sender", actualTelegram.getSender());
        assertEquals("Receiver", actualTelegram.getReceiver());
        assertEquals(10.0, actualTelegram.getDelayTime());
    }

    @Test
    void testSetDelayTime() {
        Telegram telegram = new Telegram();
        telegram.setDelayTime(10.0);
        assertTrue(telegram.getDelayTime() > 0);
    }

    @Test
    void testEquals() {
        assertNotEquals(null, (new Telegram()));
        assertNotEquals("Different type to Telegram", (new Telegram()));
        assertNotEquals((new Telegram()), new Telegram());
    }

    @Test
    void testEquals2() {
        Telegram telegram = new Telegram();
        assertNotEquals(telegram, new Telegram());
    }

    @Test
    void testEquals3() {
        Telegram telegram = new Telegram(10.0, "Sender", "Receiver", 1);
        assertNotEquals(telegram, new Telegram());
    }

    @Test
    void testEquals4() {
        Telegram telegram = new Telegram(-1.0, "Sender", "Receiver", 1);
        assertNotEquals(telegram, new Telegram());
    }

    @Test
    void testCompareTo() {
        Telegram telegram = new Telegram();
        assertNotEquals(0, telegram.compareTo(new Telegram()));
    }

    @Test
    void testCompareTo2() {
        Telegram telegram = new Telegram(10.0, "Sender", "Receiver", 1);
        assertEquals(-1, telegram.compareTo(new Telegram()));
    }

    @Test
    void testHashCode() {
        Telegram telegram = new Telegram(0, "A", "B", 1);
        assertNotEquals(0, telegram.hashCode());
    }

    @Test
    void testToString() {
        Telegram telegram = new Telegram(0, "A", "B", 1, mock(ExtraMessage.class));
        String result = telegram.toString();
        assertNotNull(result);
        assertTrue(result.contains("Sender"));
        assertTrue(result.contains("Receiver"));
    }

    @Test
    void testCompareToSameInstance() {
        Telegram telegram = new Telegram(0, "A", "B", 1);
        assertEquals(0, telegram.compareTo(telegram));
    }
}
