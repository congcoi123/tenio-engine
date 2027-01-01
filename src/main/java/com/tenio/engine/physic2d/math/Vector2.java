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

package com.tenio.engine.physic2d.math;

import com.tenio.common.utility.MathUtility;

/**
 * A 2D Vector. Allows chaining methods by returning a reference to itself.
 */
public class Vector2 {

    /** Sign returned for clockwise direction in the engine's inverted screen-coordinate convention. */
    public static final int CLOCK_WISE = 1;
    /** Sign returned for counter-clockwise direction in the engine's inverted screen-coordinate convention. */
    public static final int ANTI_CLOCK_WISE = -1;

    /**
     * Horizontal component of this mutable vector.
     */
    public float x;
    /**
     * Vertical component of this mutable vector.
     */
    public float y;

    private Vector2() {
        zero();
    }

    /**
     * Creates a zero-length mutable vector.
     *
     * @return the new vector
     */
    public static Vector2 newInstance() {
        return new Vector2();
    }

    /**
     * Creates an independent vector from two coordinates.
     *
     * @param a the horizontal component
     * @param b the vertical component
     * @return the new vector
     */
    public static Vector2 valueOf(float a, float b) {
        return newInstance().set(a, b);
    }

    /**
     * Copies the supplied vector into a new mutable value.
     *
     * @param vector the source vector
     * @return the new independent vector
     */
    public static Vector2 valueOf(Vector2 vector) {
        return newInstance().set(vector);
    }

    /**
     * Copies another vector's coordinates into this instance.
     *
     * @param vector the source vector
     * @return this vector
     */
    public Vector2 set(Vector2 vector) {
        return set(vector.x, vector.y);
    }

    /**
     * Replaces both coordinates in place.
     *
     * @param a the horizontal component
     * @param b the vertical component
     * @return this vector
     */
    public Vector2 set(float a, float b) {
        x = a;
        y = b;

        return this;
    }

    @Override
    public Vector2 clone() {
        return valueOf(this);
    }

    /**
     * Resets both components to zero in place.
     *
     * @return this vector
     */
    public Vector2 zero() {
        return set(0, 0);
    }

    // returns true if both x and y are zero
    /**
     * Checks whether both components are exactly zero.
     *
     * @return whether this is the zero vector
     */
    public boolean isZero() {
        return x == 0 && y == 0;
    }

    /**
     * Computes the Euclidean vector length.
     *
     * @return the length of a 2D vector
     */
    public float getLength() {
        return (float) Math.hypot(x, y);
    }

    /**
     * Computes squared vector length without a square root.
     *
     * @return the squared length of the vector (thereby avoiding the sqrt)
     */
    public float getLengthSqr() {
        return (float) ((double) x * x + (double) y * y);
    }

    /**
     * <b>Normalize a 2D Vector</b> <br>
     * Detail <a href=
     * "https://www.khanacademy.org/computing/computer-programming/programming-natural-simulations/programming-vectors/a/vector-magnitude-normalization#targetText=To%20normalize%20a%20vector%2C%20therefore,is%20called%20a%20unit%20vector">normalize</a>.
     * Vector and how to use <a href=
     * "https://www.stdio.vn/articles/vector-va-ung-dung-cua-chung-45">vector</a>
     * <br>
     * <p>
     * Normalizing refers to the process of making something “standard” or, well,
     * “normal.” In the case of vectors, let’s assume for the moment that a standard
     * vector has a length of 1. To normalize a vector, therefore, is to take a
     * vector of any length and, keeping it pointing in the same direction, change
     * its length to 1, turning it into what is called a unit vector.
     * </p>
     *
     * @return a new normalized vector, see {@link Vector2}
     */
    public Vector2 normalize() {
        double length = Math.hypot(x, y);
        if (!Double.isFinite(length)) {
            throw new IllegalArgumentException("Vector must be finite");
        }
        if (length != 0) {
            x = (float) (x / length);
            y = (float) (y / length);
        }

        return this;
    }

    /**
     * Computes the dot product of this vector and another vector.
     * The product is negative for obtuse angles, zero for perpendicular directions,
     * and equals one for identical unit directions.
     *
     * @param vector the other vector
     * @return the dot product
     */
    public float getDotProductValue(Vector2 vector) {
        return x * vector.x + y * vector.y;
    }

    /**
     * Determines the relative orientation of another vector in screen coordinates.
     * A downward-positive vertical axis makes clockwise turns positive.
     *
     * @param vector the other direction
     * @return the clockwise or counter-clockwise sign
     */
    public int getSignValue(Vector2 vector) {
        if (y * vector.x > x * vector.y) {
            return ANTI_CLOCK_WISE;
        } else {
            return CLOCK_WISE;
        }
    }

    /**
     * Rotates this vector by a quarter turn in place.
     *
     * @return this perpendicular vector
     */
    public Vector2 perpendicular() {
        // swap
        float temp = x;
        x = -y;
        y = temp;

        return this;
    }

    /**
     * Limits the magnitude of this vector without changing its direction.
     *
     * @param max the finite, nonnegative maximum magnitude
     * @return this truncated vector
     * @throws IllegalArgumentException if the limit or vector is invalid
     */
    public Vector2 truncate(float max) {
        if (!Float.isFinite(max) || max < 0) {
            throw new IllegalArgumentException("max must be finite and non-negative");
        }
        double length = Math.hypot(x, y);
        if (!Double.isFinite(length)) {
            throw new IllegalArgumentException("Vector must be finite");
        }
        if (length > max) {
            x = (float) (x / length * max);
            y = (float) (y / length * max);
        }

        return this;
    }

    /**
     * Computes the Euclidean distance between this vector and another position.
     *
     * @param vector the other position
     * @return the distance
     */
    public float getDistanceValue(Vector2 vector) {
        return (float) Math.hypot((double) vector.x - x, (double) vector.y - y);
    }

    /**
     * Computes the squared Euclidean distance without taking a square root.
     *
     * @param vector the other position
     * @return the squared distance, which may exceed the finite float range
     */
    public float getDistanceSqrValue(Vector2 vector) {
        double verticalSeparation = (double) vector.y - y;
        double horizontalSeparation = (double) vector.x - x;
        return (float) (verticalSeparation * verticalSeparation + horizontalSeparation * horizontalSeparation);
    }

    /**
     * Negates both components of this vector in place.
     *
     * @return this reversed vector
     */
    public Vector2 reverse() {
        x *= -1;
        y *= -1;

        return this;
    }

    // ----------------------- Overloaded Operators -----------------------
    // --------------------------------------------------------------------
    /**
     * Adds coordinates in place.
     *
     * @param a the horizontal increment
     * @param b the vertical increment
     * @return this vector
     */
    public Vector2 add(float a, float b) {
        x += a;
        y += b;

        return this;
    }

    /**
     * Adds another vector's components in place.
     *
     * @param rhs the vector to add
     * @return this vector
     */
    public Vector2 add(Vector2 rhs) {
        x += rhs.x;
        y += rhs.y;

        return this;
    }

    /**
     * Subtracts coordinates in place.
     *
     * @param a the horizontal decrement
     * @param b the vertical decrement
     * @return this vector
     */
    public Vector2 sub(float a, float b) {
        x -= a;
        y -= b;

        return this;
    }

    /**
     * Subtracts another vector's components in place.
     *
     * @param rhs the vector to subtract
     * @return this vector
     */
    public Vector2 sub(Vector2 rhs) {
        x -= rhs.x;
        y -= rhs.y;

        return this;
    }

    /**
     * Scales both coordinates by the supplied factor in place.
     *
     * @param rhs the scale factor
     * @return this vector
     */
    public Vector2 mul(float rhs) {
        x *= rhs;
        y *= rhs;

        return this;
    }

    /**
     * Divides both coordinates by a nonzero scalar in place.
     *
     * @param rhs the divisor
     * @return this vector
     * @throws ArithmeticException if the divisor is zero
     */
    public Vector2 div(float rhs) {
        if (rhs == 0) {
            throw new ArithmeticException("Cannot divide a vector by " + rhs);
        }
        x /= rhs;
        y /= rhs;

        return this;
    }

    /**
     * Compares components using the shared numeric equality tolerance.
     *
     * @param vector the vector to compare
     * @return whether both components match
     */
    public boolean isEqual(Vector2 vector) {
        return (MathUtility.isEqual(x, vector.x) && MathUtility.isEqual(y, vector.y));
    }

    @Override
    public String toString() {
        return "(" + x + ", " + y + ")";
    }
}
