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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Exercises affine matrix rotation, translation, scale and vector transformation. */
class Matrix3Test {

    @Test
    void testNewInstance() {
        assertTransform(Matrix3.newInstance(), 2f, -3f, 2f, -3f);
    }

    @Test
    void testNewInstance2() {
        var changed = Matrix3.newInstance();
        changed.translate(5f, 7f);
        assertTransform(Matrix3.newInstance(), 2f, -3f, 2f, -3f);
        assertTransform(changed, 2f, -3f, 7f, 4f);
    }

    @Test
    void testInitialize() {
        var matrix = Matrix3.newInstance();
        matrix.scale(2f, 4f);
        matrix.translate(5f, -7f);
        matrix.initialize();
        assertTransform(matrix, 3f, 4f, 3f, 4f);
    }

    @Test
    void testTransformVector2Ds() {
        var matrix = Matrix3.newInstance();
        matrix.translate(3f, -2f);
        var first = Vector2.valueOf(1f, 5f);
        var second = Vector2.valueOf(-4f, 0f);
        matrix.transformVector2Ds(List.of(first, second));
        assertEquals(4f, first.x);
        assertEquals(3f, first.y);
        assertEquals(-1f, second.x);
        assertEquals(-2f, second.y);
    }

    @Test
    void testTransformVector2Ds2() {
        Matrix3 newInstanceResult = Matrix3.newInstance();

        ArrayList<Vector2> vector2List = new ArrayList<Vector2>();
        vector2List.add(Vector2.newInstance());
        newInstanceResult.transformVector2Ds(vector2List);
        Vector2 getResult = vector2List.get(0);
        assertEquals(0.0f, getResult.y);
        assertEquals(0.0f, getResult.x);
    }

    @Test
    void testTransformVector2Ds3() {
        Matrix3 newInstanceResult = Matrix3.newInstance();

        ArrayList<Vector2> vector2List = new ArrayList<Vector2>();
        vector2List.add(Vector2.newInstance());
        vector2List.add(Vector2.newInstance());
        newInstanceResult.transformVector2Ds(vector2List);
        Vector2 getResult = vector2List.get(0);
        assertEquals(0.0f, getResult.y);
        Vector2 getResult1 = vector2List.get(1);
        assertEquals(0.0f, getResult1.y);
        assertEquals(0.0f, getResult1.x);
        assertEquals(0.0f, getResult.x);
    }

    @Test
    void testTransformVector2D() {
        Matrix3 newInstanceResult = Matrix3.newInstance();
        Vector2 newInstanceResult1 = Vector2.newInstance();
        newInstanceResult.transformVector2D(newInstanceResult1);
        assertEquals(0.0f, newInstanceResult1.y);
        assertEquals(0.0f, newInstanceResult1.x);
    }

    @Test
    void testTranslate() {
        var matrix = Matrix3.newInstance();
        matrix.translate(10f, -4f);
        assertTransform(matrix, 2f, 3f, 12f, -1f);
    }

    @Test
    void testScale() {
        var matrix = Matrix3.newInstance();
        matrix.scale(3f, -2f);
        assertTransform(matrix, 2f, 5f, 6f, -10f);
    }

    @Test
    void testRotate() {
        var matrix = Matrix3.newInstance();
        matrix.rotate((float) (Math.PI / 2));
        assertTransform(matrix, 2f, 3f, -3f, 2f);
    }

    @Test
    void testRotate2() {
        var matrix = Matrix3.newInstance();
        matrix.rotate(Vector2.valueOf(0f, -1f), Vector2.valueOf(1f, 0f));
        assertTransform(matrix, 2f, 3f, 3f, -2f);
    }

    @Test
    void testSetMatrixElements() {
        Matrix3 m = Matrix3.newInstance();
        m.p11(1.0f);
        m.p12(2.0f);
        m.p13(3.0f);
        m.p21(4.0f);
        m.p22(5.0f);
        m.p23(6.0f);
        m.p31(7.0f);
        m.p32(8.0f);
        m.p33(9.0f);
        Vector2 v = Vector2.newInstance();
        assertDoesNotThrow(() -> m.transformVector2D(v));
    }

    private static void assertTransform(
            Matrix3 matrix, float x, float y, float resultX, float resultY) {
        var vector = Vector2.valueOf(x, y);
        matrix.transformVector2D(vector);
        assertEquals(resultX, vector.x, 0.000001f);
        assertEquals(resultY, vector.y, 0.000001f);
    }
}
