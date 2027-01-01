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

package com.tenio.engine.physic2d.utility;

import java.util.Objects;

/**
 * Template class to help calculate the average value of a history of values.
 * This can only be used with types that have a 'zero' value and that have the
 * += and / operators overloaded.
 * <br>
 * Example: Used to smooth frame rate calculations.
 *
 * @param <T> the numeric sample type
 */
public class Smoother<T extends Number> {

    /**
     * This holds the history.
     */
    private final double[] histories;
    /**
     * an example of the 'zero' value of the type to be smoothed. This would be
     * a numeric zero such as Integer.valueOf(0).
     */
    private final T zeroValue;
    private int nextUpdateSlot;
    private double sum;

    /**
     * To instantiate a Smoother, pass it the number of samples you want to use in the smoothing,
     * and an example of a 'zero' type.
     *
     * @param sampleSize the sample size
     * @param zeroValue  the zero value
     */
    public Smoother(int sampleSize, T zeroValue) {
        if (sampleSize <= 0) {
            throw new IllegalArgumentException("sampleSize must be positive");
        }
        this.zeroValue = Objects.requireNonNull(zeroValue, "zeroValue");
        if (zeroValue.doubleValue() != 0) {
            throw new IllegalArgumentException("Expected numeric zero");
        }
        convert(0, zeroValue);
        histories = new double[sampleSize];
        nextUpdateSlot = 0;
    }

    @SuppressWarnings("unchecked")
    private static <X extends Number> X convert(double value, X template) {
        Number result;
        if (template instanceof Byte) {
            result = (byte) value;
        } else if (template instanceof Short) {
            result = (short) value;
        } else if (template instanceof Integer) {
            result = (int) value;
        } else if (template instanceof Long) {
            result = (long) value;
        } else if (template instanceof Float) {
            result = (float) value;
        } else if (template instanceof Double) {
            result = value;
        } else {
            throw new IllegalArgumentException("Unsupported number type: " + template.getClass());
        }
        return (X) result;
    }

    /**
     * Each time you want to get a new average, feed it the most recent value and
     * this method will return an average over the last SampleSize updates.
     *
     * @param mostRecentValue the most recent value
     * @return an average over the last SampleSize updates
     */
    //
    public synchronized T update(T mostRecentValue) {
        Objects.requireNonNull(mostRecentValue, "mostRecentValue");
        double value = mostRecentValue.doubleValue();
        double next = sum - histories[nextUpdateSlot] + value;
        if (!Double.isFinite(value) || !Double.isFinite(next)) {
            throw new IllegalArgumentException("Sample or rolling sum is nonfinite");
        }
        histories[nextUpdateSlot] = value;
        sum = next;
        nextUpdateSlot = (nextUpdateSlot + 1) % histories.length;
        return convert(sum / histories.length, zeroValue);
    }

    /**
     * Adds numeric samples using the configured numeric result type.
     *
     * @param <X> the number representation
     * @param a the left sample
     * @param b the right sample
     * @return the computed sum
     */
    @SuppressWarnings("unchecked")
    public <X extends Number> X add(X a, X b) {
        return convert(a.doubleValue() + b.doubleValue(), a);
    }

    /**
     * Divides a numeric value by the supplied denominator.
     *
     * @param <X> the number representation
     * @param a the numerator
     * @param b the denominator
     * @return the result in the numeric representation
     * @throws ArithmeticException if the denominator is zero
     */
    @SuppressWarnings("unchecked")
    public <X extends Number> X div(X a, float b) {
        if (b == 0) {
            throw new ArithmeticException("division by zero");
        }
        return convert(a.doubleValue() / b, a);
    }
}
