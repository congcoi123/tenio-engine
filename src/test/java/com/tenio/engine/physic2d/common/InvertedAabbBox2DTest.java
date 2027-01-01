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

package com.tenio.engine.physic2d.common;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tenio.engine.physic2d.graphic.Paint;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import org.junit.jupiter.api.Test;

/** Exercises inverted-coordinate axis-aligned bounds, overlap and debug drawing. */
class InvertedAabbBox2DTest {

    @Test
    void testNewInstance() {
        InvertedAabbBox2D actualNewInstanceResult = InvertedAabbBox2D.newInstance();
        assertEquals(0.0f, actualNewInstanceResult.getBottom());
        assertEquals(0.0f, actualNewInstanceResult.getTop());
        assertEquals(0.0f, actualNewInstanceResult.getRight());
        assertEquals(0.0f, actualNewInstanceResult.getLeft());
    }

    @Test
    void testValueOf() {
        InvertedAabbBox2D actualValueOfResult = InvertedAabbBox2D.valueOf(10.0f, 10.0f, 10.0f, 10.0f);
        actualValueOfResult.setBottom(10.0f);
        actualValueOfResult.setLeft(10.0f);
        actualValueOfResult.setRight(10.0f);
        actualValueOfResult.setTop(10.0f);
        assertEquals(10.0f, actualValueOfResult.getBottom());
        assertEquals(10.0f, actualValueOfResult.getLeft());
        assertEquals(10.0f, actualValueOfResult.getRight());
        assertEquals(10.0f, actualValueOfResult.getTop());
    }

    @Test
    void testValueOf2() {
        InvertedAabbBox2D actualValueOfResult = InvertedAabbBox2D.valueOf(10.0f, 10.0f, 10.0f, 10.0f);
        assertEquals(10.0f, actualValueOfResult.getBottom());
        assertEquals(10.0f, actualValueOfResult.getTop());
        assertEquals(10.0f, actualValueOfResult.getRight());
        assertEquals(10.0f, actualValueOfResult.getLeft());
    }

    @Test
    void testIsOverlappedWith() {
        InvertedAabbBox2D valueOfResult = InvertedAabbBox2D.valueOf(10.0f, 10.0f, 10.0f, 10.0f);
        assertTrue(
                valueOfResult.isOverlappedWith(InvertedAabbBox2D.valueOf(10.0f, 10.0f, 10.0f, 10.0f)));
    }

    @Test
    void testIsOverlappedWith2() {
        InvertedAabbBox2D valueOfResult = InvertedAabbBox2D.valueOf(10.0f, 10.0f, 0.5f, 10.0f);
        assertFalse(
                valueOfResult.isOverlappedWith(InvertedAabbBox2D.valueOf(10.0f, 10.0f, 10.0f, 10.0f)));
    }

    @Test
    void testIsOverlappedWith3() {
        InvertedAabbBox2D valueOfResult = InvertedAabbBox2D.valueOf(10.0f, 10.0f, 10.0f, 0.5f);
        assertFalse(
                valueOfResult.isOverlappedWith(InvertedAabbBox2D.valueOf(10.0f, 10.0f, 10.0f, 10.0f)));
    }

    @Test
    void testIsOverlappedWith4() {
        InvertedAabbBox2D valueOfResult = InvertedAabbBox2D.valueOf(10.0f, 10.0f, 10.0f, 10.0f);
        assertFalse(
                valueOfResult.isOverlappedWith(InvertedAabbBox2D.valueOf(10.0f, 10.0f, 0.5f, 10.0f)));
    }

    @Test
    void testIsOverlappedWith5() {
        InvertedAabbBox2D valueOfResult = InvertedAabbBox2D.valueOf(10.0f, 10.0f, 10.0f, 10.0f);
        assertFalse(
                valueOfResult.isOverlappedWith(InvertedAabbBox2D.valueOf(10.0f, 10.0f, 10.0f, 0.5f)));
    }

    @Test
    void testRenderWithPaint() {
        InvertedAabbBox2D box = InvertedAabbBox2D.valueOf(0.0f, 0.0f, 100.0f, 100.0f);
        Paint paint = Paint.getInstance();
        Graphics2D g = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB).createGraphics();
        paint.startDrawing(g);
        assertDoesNotThrow(() -> box.render(paint));
    }
}
