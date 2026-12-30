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

package com.tenio.engine.time;

import java.util.concurrent.TimeUnit;

/**
 * Monotonic deadline arithmetic for engine timers. Deadline differences remain valid across
 * nanoTime rollover because the maximum supported interval is less than half the long range.
 *
 * @since 1.1.0
 */
public final class MonotonicDeadline {

    /** Maximum supported delayed delivery interval, in days. */
    private static final long MAX_DELAY_DAYS = 365;
    /** Maximum supported delayed delivery interval, in nanoseconds. */
    private static final long MAX_DELAY_NANOS = TimeUnit.DAYS.toNanos(MAX_DELAY_DAYS);
    /** Nanoseconds per second. */
    private static final double NANOS_PER_SECOND = TimeUnit.SECONDS.toNanos(1);

    private MonotonicDeadline() {
    }

    /**
     * Converts a finite nonnegative delay to a deadline relative to the supplied monotonic reading.
     *
     * @param now current monotonic time, in nanoseconds
     * @param seconds requested delay
     * @return deadline, in the same time domain
     * @throws IllegalArgumentException if the delay is invalid or exceeds the supported interval
     */
    public static long afterSeconds(long now, double seconds) {
        double nanos = seconds * NANOS_PER_SECOND;
        if (!Double.isFinite(nanos) || nanos < 0 || nanos > MAX_DELAY_NANOS) {
            throw new IllegalArgumentException("Invalid delayed delivery interval");
        }
        return now + (long) Math.ceil(nanos);
    }

    /**
     * Tests a deadline against a reading from the same monotonic clock.
     *
     * @param now current time, in nanoseconds
     * @param deadline deadline, in nanoseconds
     * @return whether the deadline is due
     */
    public static boolean isDue(long now, long deadline) {
        return now - deadline >= 0;
    }

    /**
     * Orders two live deadlines relative to each other.
     *
     * @param first first deadline
     * @param second second deadline
     * @return negative, zero or positive in chronological order
     */
    public static int compare(long first, long second) {
        return Long.compare(first - second, 0);
    }
}
