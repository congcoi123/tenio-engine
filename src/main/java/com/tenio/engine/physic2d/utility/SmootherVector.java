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

import com.tenio.engine.physic2d.math.Vector2;
import java.util.Objects;

/**
 * Template class to help calculate the average value of a history of values.
 * This can only be used with types that have a 'zero' value and that have the
 * += and / operators overloaded.
 * <br>
 * Example: Used to smooth frame rate calculations.
 *
 * @param <T> the vector sample type
 */
public class SmootherVector<T extends Vector2> {

    /**
     * This holds the history.
     */
    private final Vector2[] histories;
    /**
     * An example of the 'zero' value of the type to be smoothed. This would be
     * something like Vector2D(0,0).
     */
    private int nextUpdateSlot;
    private double sumX;
    private double sumY;

    /**
     * To instantiate a Smoother, pass it the number of samples you want to use in the smoothing,
     * and an example of a 'zero' type.
     *
     * @param sampleSize the sample size
     * @param zeroValue  the zero value
     */
    public SmootherVector(int sampleSize, T zeroValue) {
        if (sampleSize <= 0) {
            throw new IllegalArgumentException("sampleSize must be positive");
        }
        if (!Objects.requireNonNull(zeroValue, "zeroValue").isZero()) {
            throw new IllegalArgumentException("Expected a zero vector");
        }
        histories = new Vector2[sampleSize];
        for (int i = 0; i < sampleSize; i++) {
            histories[i] = Vector2.newInstance();
        }
        nextUpdateSlot = 0;
    }

    /**
     * Each time you want to get a new average, feed it the most recent value and
     * this method will return an average over the last SampleSize updates.
     *
     * @param mostRecentValue the most recent value
     * @return an average over the last SampleSize updates
     */
    @SuppressWarnings("unchecked")
    public synchronized T update(T mostRecentValue) {
        Objects.requireNonNull(mostRecentValue, "mostRecentValue");
        var oldest = histories[nextUpdateSlot];
        if (!Float.isFinite(mostRecentValue.x) || !Float.isFinite(mostRecentValue.y)) {
            throw new IllegalArgumentException("Sample must be finite");
        }
        sumX += (double) mostRecentValue.x - oldest.x;
        sumY += (double) mostRecentValue.y - oldest.y;
        oldest.set(mostRecentValue);
        nextUpdateSlot = (nextUpdateSlot + 1) % histories.length;
        return (T) Vector2.valueOf((float) (sumX / histories.length), (float) (sumY / histories.length));
    }
}
