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

package com.tenio.engine.physic2d.graphic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tenio.engine.physic2d.math.Vector2;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Checks drawing operations, pen/text state and offscreen rendering behavior. */
class PaintTest {

    private Paint paint;
    private Graphics2D graphics;
    private BufferedImage image;

    @BeforeEach
    void setUp() {
        paint = Paint.getInstance();
        paint.setBgColor(null);
        paint.setPenColor(Color.BLACK);
        paint.setTextColor(Color.BLACK);
        paint.enableOpaqueText(false);
        image = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB);
        graphics = image.createGraphics();
        graphics.setBackground(Color.WHITE);
        graphics.clearRect(0, 0, image.getWidth(), image.getHeight());
    }

    @AfterEach
    void tearDown() {
        paint.startDrawing(null);
        graphics.dispose();
    }

    @Test
    void testGetInstance() {
        assertNotNull(paint);
        assertSame(paint, Paint.getInstance());
    }

    @Test
    void testGetFontHeightNullBrush() {
        paint.startDrawing(null);
        assertEquals(0, paint.getFontHeight());
    }

    @Test
    void testStartDrawingAndGetFontHeight() {
        paint.startDrawing(graphics);
        assertEquals(graphics.getFontMetrics().getHeight(), paint.getFontHeight());
    }

    @Test
    void testSetTextColorColor() {
        paint.startDrawing(graphics);
        paint.setTextColor(Color.RED);
        paint.drawTextAtPosition(10, 10, "hello");
        assertTrue(containsColor(Color.RED, 10, 10, 80, 40));
    }

    @Test
    void testSetTextColorRgb() {
        paint.startDrawing(graphics);
        paint.setTextColor(100, 150, 200);
        paint.drawTextAtPosition(10, 10, "hello");
        assertTrue(containsColor(new Color(100, 150, 200), 10, 10, 80, 40));
    }

    @Test
    void testEnableOpaqueTextFalse() {
        graphics.setBackground(Color.LIGHT_GRAY);
        graphics.clearRect(0, 0, image.getWidth(), image.getHeight());
        paint.startDrawing(graphics);
        paint.enableOpaqueText(false);
        paint.drawTextAtPosition(10, 10, "hello");
        assertTrue(containsColor(Color.BLACK, 10, 10, 80, 40));
        assertFalse(containsColor(Color.WHITE, 10, 10, 80, 40));
    }

    @Test
    void testDrawTextAtPositionOpaqueTrue() {
        graphics.setBackground(Color.LIGHT_GRAY);
        graphics.clearRect(0, 0, image.getWidth(), image.getHeight());
        paint.startDrawing(graphics);
        paint.enableOpaqueText(true);
        paint.drawTextAtPosition(10, 10, "hello");
        assertTrue(containsColor(Color.BLACK, 10, 10, 80, 40));
        assertTrue(containsColor(Color.WHITE, 10, 10, 80, 40));
    }

    @Test
    void testDrawTextAtPositionFloat() {
        paint.startDrawing(graphics);
        paint.drawTextAtPosition(10.5f, 20.5f, "world");
        assertTrue(containsColor(Color.BLACK, 10, 20, 80, 50));
    }

    @Test
    void testDrawTextAtPositionVector2() {
        paint.startDrawing(graphics);
        var pos = Vector2.newInstance();
        pos.set(15, 25);
        paint.drawTextAtPosition(pos, "test");
        assertTrue(containsColor(Color.BLACK, 15, 25, 80, 55));
    }

    @Test
    void testSetPenColor() {
        paint.startDrawing(graphics);
        paint.setPenColor(Color.BLUE);
        paint.drawLine(0, 0, 10, 10);
        assertEquals(Color.BLUE.getRGB(), image.getRGB(5, 5));
    }

    @Test
    void testSetBgColor() {
        paint.startDrawing(graphics);
        paint.setBgColor(Color.GREEN);
        paint.drawCircle(100.0f, 100.0f, 20.0f);
        paint.setBgColor(null);
        assertEquals(Color.GREEN.getRGB(), image.getRGB(100, 100));
    }

    @Test
    void testDrawDotInt() {
        paint.startDrawing(graphics);
        paint.setBgColor(Color.RED);
        paint.drawDot(50, 50, Color.RED);
        paint.setBgColor(null);
        assertEquals(Color.RED.getRGB(), image.getRGB(50, 50));
    }

    @Test
    void testDrawDotVector2() {
        paint.startDrawing(graphics);
        paint.setBgColor(Color.BLUE);
        var pos = Vector2.newInstance();
        pos.set(30, 30);
        paint.drawDot(pos, Color.BLUE);
        paint.setBgColor(null);
        assertEquals(Color.BLUE.getRGB(), image.getRGB(30, 30));
    }

    @Test
    void testDrawLineInt() {
        paint.startDrawing(graphics);
        paint.drawLine(0, 0, 100, 100);
        assertEquals(Color.BLACK.getRGB(), image.getRGB(50, 50));
    }

    @Test
    void testDrawLineFloat() {
        paint.startDrawing(graphics);
        paint.drawLine(0.0f, 0.0f, 50.0f, 50.0f);
        assertEquals(Color.BLACK.getRGB(), image.getRGB(25, 25));
    }

    @Test
    void testDrawLineVector2() {
        paint.startDrawing(graphics);
        var from = Vector2.newInstance();
        from.set(0, 0);
        var to = Vector2.newInstance();
        to.set(100, 100);
        paint.drawLine(from, to);
        assertEquals(Color.BLACK.getRGB(), image.getRGB(50, 50));
    }

    @Test
    void testDrawPolyLineTooSmall() {
        paint.startDrawing(graphics);
        List<Vector2> points = new ArrayList<>();
        var v = Vector2.newInstance();
        v.set(10, 10);
        points.add(v);
        // size < 2 — should be a no-op
        paint.drawPolyLine(points);
        assertFalse(containsColor(Color.BLACK, 0, 0, image.getWidth(), image.getHeight()));
    }

    @Test
    void testDrawPolyLineEnoughPoints() {
        paint.startDrawing(graphics);
        List<Vector2> points = new ArrayList<>();
        var v1 = Vector2.newInstance();
        v1.set(10, 10);
        var v2 = Vector2.newInstance();
        v2.set(50, 50);
        var v3 = Vector2.newInstance();
        v3.set(90, 10);
        points.add(v1);
        points.add(v2);
        points.add(v3);
        paint.drawPolyLine(points);
        assertEquals(Color.BLACK.getRGB(), image.getRGB(30, 30));
    }

    @Test
    void testDrawLineWithArrowNullBgColor() {
        paint.startDrawing(graphics);
        paint.setBgColor(null);
        var from = Vector2.newInstance();
        from.set(10, 10);
        var to = Vector2.newInstance();
        to.set(80, 80);
        paint.drawLineWithArrow(from, to, 10.0f);
        assertEquals(Color.BLACK.getRGB(), image.getRGB(40, 40));
        assertEquals(Color.WHITE.getRGB(), image.getRGB(76, 76));
    }

    @Test
    void testDrawLineWithArrowNonNullBgColor() {
        paint.startDrawing(graphics);
        paint.setBgColor(Color.CYAN);
        var from = Vector2.newInstance();
        from.set(10, 10);
        var to = Vector2.newInstance();
        to.set(80, 80);
        paint.drawLineWithArrow(from, to, 10.0f);
        paint.setBgColor(null);
        assertEquals(Color.BLACK.getRGB(), image.getRGB(40, 40));
        assertTrue(containsColor(Color.CYAN, 72, 72, 80, 80));
    }

    @Test
    void testDrawCross() {
        paint.startDrawing(graphics);
        var pos = Vector2.newInstance();
        pos.set(100, 100);
        paint.drawCross(pos, 5);
        assertEquals(Color.BLACK.getRGB(), image.getRGB(100, 100));
        assertEquals(Color.WHITE.getRGB(), image.getRGB(100, 97));
    }

    @Test
    void testFillRect() {
        paint.startDrawing(graphics);
        paint.fillRect(Color.YELLOW, 10, 10, 50, 50);
        assertEquals(Color.YELLOW.getRGB(), image.getRGB(20, 20));
        assertEquals(Color.WHITE.getRGB(), image.getRGB(9, 20));
    }

    @Test
    void testDrawRectSwapBranch() {
        paint.startDrawing(graphics);
        paint.setBgColor(null);
        // left > right triggers swap
        paint.drawRect(100, 10, 10, 80);
        assertEquals(Color.BLACK.getRGB(), image.getRGB(10, 45));
        assertEquals(Color.BLACK.getRGB(), image.getRGB(100, 45));
    }

    @Test
    void testDrawRectWithBgColor() {
        paint.startDrawing(graphics);
        paint.setBgColor(Color.MAGENTA);
        paint.drawRect(10, 10, 100, 80);
        paint.setBgColor(null);
        assertEquals(Color.MAGENTA.getRGB(), image.getRGB(50, 45));
    }

    @Test
    void testDrawRectFloat() {
        paint.startDrawing(graphics);
        paint.drawRect(10.0f, 10.0f, 100.0f, 80.0f);
        assertEquals(Color.BLACK.getRGB(), image.getRGB(10, 45));
    }

    @Test
    void testDrawClosedShapeNullBgColor() {
        paint.startDrawing(graphics);
        paint.setBgColor(null);
        List<Vector2> points = new ArrayList<>();
        var v1 = Vector2.newInstance();
        v1.set(10, 10);
        var v2 = Vector2.newInstance();
        v2.set(50, 10);
        var v3 = Vector2.newInstance();
        v3.set(30, 50);
        points.add(v1);
        points.add(v2);
        points.add(v3);
        paint.drawClosedShape(points);
        assertEquals(Color.BLACK.getRGB(), image.getRGB(30, 10));
        assertEquals(Color.WHITE.getRGB(), image.getRGB(30, 20));
    }

    @Test
    void testDrawClosedShapeNonNullBgColor() {
        paint.startDrawing(graphics);
        paint.setBgColor(Color.ORANGE);
        List<Vector2> points = new ArrayList<>();
        var v1 = Vector2.newInstance();
        v1.set(10, 10);
        var v2 = Vector2.newInstance();
        v2.set(50, 10);
        var v3 = Vector2.newInstance();
        v3.set(30, 50);
        points.add(v1);
        points.add(v2);
        points.add(v3);
        paint.drawClosedShape(points);
        paint.setBgColor(null);
        assertEquals(Color.ORANGE.getRGB(), image.getRGB(30, 20));
    }

    @Test
    void testDrawCircleFloatNullBgColor() {
        paint.startDrawing(graphics);
        paint.setBgColor(null);
        paint.drawCircle(100.0f, 100.0f, 30.0f);
        assertEquals(Color.BLACK.getRGB(), image.getRGB(70, 100));
        assertEquals(Color.WHITE.getRGB(), image.getRGB(100, 100));
    }

    @Test
    void testDrawCircleFloatNonNullBgColor() {
        paint.startDrawing(graphics);
        paint.setBgColor(Color.PINK);
        paint.drawCircle(100.0f, 100.0f, 30.0f);
        paint.setBgColor(null);
        assertEquals(Color.PINK.getRGB(), image.getRGB(100, 100));
    }

    @Test
    void testDrawCircleInt() {
        paint.startDrawing(graphics);
        paint.drawCircle(100, 100, 20.0f);
        assertEquals(Color.BLACK.getRGB(), image.getRGB(80, 100));
    }

    @Test
    void testDrawCircleVector2() {
        paint.startDrawing(graphics);
        var pos = Vector2.newInstance();
        pos.set(80, 80);
        paint.drawCircle(pos, 25.0f);
        assertEquals(Color.BLACK.getRGB(), image.getRGB(55, 80));
    }

    private boolean containsColor(Color color, int left, int top, int right, int bottom) {
        for (int y = top; y < bottom; y++) {
            for (int x = left; x < right; x++) {
                if (image.getRGB(x, y) == color.getRGB()) {
                    return true;
                }
            }
        }
        return false;
    }
}
