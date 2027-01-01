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

import com.tenio.engine.message.ExtraMessage;
import com.tenio.engine.time.MonotonicDeadline;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * A delayed heartbeat message. Immutable monotonic deadlines drive delivery; the wall-clock
 * reading is informational only. Equal deadlines retain admission order.
 */
final class HeartbeatMessage implements Comparable<HeartbeatMessage> {

    /** Timestamp conversion for informational wall-clock values. */
    private static final double MILLIS_PER_SECOND = TimeUnit.SECONDS.toMillis(1);
    /** Unique creation sequence for identity and deterministic equal-deadline ordering. */
    private static final AtomicLong SEQUENCE = new AtomicLong();

    private final long sequence;
    private final String id;
    private final ExtraMessage message;
    private final long deadline;
    private final double delayTime;

    private HeartbeatMessage(ExtraMessage message, double delayTime, long now) {
        deadline = MonotonicDeadline.afterSeconds(now, delayTime);
        sequence = SEQUENCE.incrementAndGet();
        id = Long.toUnsignedString(sequence);
        this.message = message;
        this.delayTime = System.currentTimeMillis() / MILLIS_PER_SECOND + delayTime;
    }

    /** Creates a message scheduled against the monotonic JVM clock. */
    static HeartbeatMessage newInstance(ExtraMessage message, double delayTime) {
        return newInstance(message, delayTime, System.nanoTime());
    }

    /** Creates a message relative to a supplied monotonic clock reading for deterministic tests. */
    static HeartbeatMessage newInstance(ExtraMessage message, double delayTime, long now) {
        return new HeartbeatMessage(message, delayTime, now);
    }

    /** Tests whether the message is due for delivery at the specified time. */
    boolean isDue(long now) {
        return MonotonicDeadline.isDue(now, deadline);
    }

    /** Returns the informational wall-clock delivery time, in seconds. */
    double getDelayTime() {
        return delayTime;
    }

    /** Returns the unique message identifier. */
    String getId() {
        return id;
    }

    /** Returns the application message carried by this envelope. */
    ExtraMessage getMessage() {
        return message;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof HeartbeatMessage message && sequence == message.sequence;
    }

    @Override
    public int hashCode() {
        return Long.hashCode(sequence);
    }

    @Override
    public int compareTo(HeartbeatMessage other) {
        int byTime = MonotonicDeadline.compare(other.deadline, deadline);
        return byTime != 0 ? byTime : Long.compare(other.sequence, sequence);
    }

    @Override
    public String toString() {
        return "Id: " + id + ", Time: " + delayTime + ", Message: " + message;
    }
}
