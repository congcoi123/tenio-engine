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

import com.tenio.engine.message.ExtraMessage;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * This object is used for communication between entities.
 */
public class Telegram implements Comparable<Telegram> {

    /** Informational wall-clock timestamp conversion. */
    private static final double MILLIS_PER_SECOND = TimeUnit.SECONDS.toMillis(1);
    /** FIFO tie breaker for equal display timestamps. */
    private static final AtomicLong SEQUENCE = new AtomicLong();
    private final long sequence;

    /**
     * These telegrams will be stored in a priority queue. Therefore, the operator
     * needs to be overloaded so that the PQ can sort the telegrams by time
     * priority. Note how the times must be smaller than SmallestDelay apart before
     * two Telegrams are considered unique.
     */
    public static final double SMALLEST_DELAY = 0.25f;

    /**
     * The id of the sender.
     */
    private final String sender;
    /**
     * The id of the receiver.
     */
    private final String receiver;
    /**
     * The type of this message.
     */
    private final int type;
    /**
     * The creation time.
     */
    private double createdTime;
    /**
     * The message will be sent after an interval time.
     */
    private double delayTime;
    /**
     * The extra information.
     */
    private ExtraMessage info;

    /**
     * Initialization.
     */
    public Telegram() {
        this.sequence = SEQUENCE.incrementAndGet();
        createdTime = System.currentTimeMillis() / MILLIS_PER_SECOND;
        delayTime = -1;
        sender = null;
        receiver = null;
        type = -1;
    }

    /**
     * Creates a telegram without application payload.
     *
     * @param delayTime the supplied display-time value in seconds
     * @param sender the sender identity
     * @param receiver the receiver identity
     * @param type the application message type
     */
    public Telegram(double delayTime, String sender, String receiver, int type) {
        this(delayTime, sender, receiver, type, null);
    }

    /**
     * Initialization.
     *
     * @param delayTime the delay time
     * @param sender    the sender
     * @param receiver  the receiver
     * @param type      the type
     * @param info      the information
     */
    public Telegram(double delayTime, String sender, String receiver, int type, ExtraMessage info) {
        this.sequence = SEQUENCE.incrementAndGet();
        createdTime = System.currentTimeMillis() / MILLIS_PER_SECOND;
        this.delayTime = delayTime;
        this.sender = sender;
        this.receiver = receiver;
        this.type = type;
        this.info = info;
    }

    /**
     * Returns the sender identity.
     *
     * @return the sender ID
     */
    public String getSender() {
        return sender;
    }

    /**
     * Returns the destination identity.
     *
     * @return the receiver ID
     */
    public String getReceiver() {
        return receiver;
    }

    /**
     * Returns the application message type.
     *
     * @return the type code
     */
    public int getType() {
        return type;
    }

    /**
     * Returns the display-time value, independent of the dispatcher's monotonic scheduling deadline.
     *
     * @return the telegram time in seconds
     */
    public double getDelayTime() {
        return delayTime;
    }

    /**
     * Sets display-time to current wall-clock seconds plus the supplied delay.
     *
     * @param delay the relative delay in seconds
     */
    public void setDelayTime(double delay) {
        delayTime = System.currentTimeMillis() / MILLIS_PER_SECOND + delay;
    }

    /**
     * Returns the wall-clock creation time for diagnostics.
     *
     * @return creation time in epoch seconds
     */
    public double getCreatedTime() {
        return createdTime;
    }

    /**
     * Returns the optional application payload.
     *
     * @return message content, or null if absent
     */
    public ExtraMessage getInfo() {
        return info;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Telegram other && sequence == other.sequence;
    }

    /**
     * It is generally necessary to override the <b>hashCode</b> method whenever
     * equals method is overridden, to maintain the general contract for the
     * hashCode method, which states that equal objects must have equal hash codes.
     */
    @Override
    public int hashCode() {
        return Long.hashCode(sequence);
    }

    @Override
    public int compareTo(Telegram other) {
        int byTime = Double.compare(other.delayTime, delayTime);
        return byTime != 0 ? byTime : Long.compare(other.sequence, sequence);
    }

    @Override
    public String toString() {
        return "Time: "
                + delayTime
                + ", Sender: "
                + sender
                + ", Receiver: "
                + receiver
                + ", MsgType: "
                + type
                + ", Info: "
                + Objects.toString(info);
    }
}
