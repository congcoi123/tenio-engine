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

import com.tenio.engine.physic2d.math.Vector2;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Polygon;
import java.util.List;

/**
 * This class provides some methods for painting objects to a screen.
 */
public final class Paint {

    /** Difference from font height for the text baseline, in pixels. */
    private static final int BASELINE_OFFSET = 2;
    /** Minimum number of points for a drawable line. */
    private static final int MIN_LINE_POINTS = 2;
    /** Arrowhead half-width as a fraction of its size. */
    private static final float ARROWHEAD_WIDTH_FRACTION = 0.4f;
    /** Factor converting a circle radius to its diameter. */
    private static final int DIAMETER_FACTOR = 2;

    /** Per-thread drawing context; isolates mutable brushes across heartbeat loops. */
    private static final ThreadLocal<Paint> INSTANCES = ThreadLocal.withInitial(Paint::new);

    // These objects for temporary calculations
    private final Vector2 temp1;
    private final Vector2 temp2;
    private final Vector2 temp3;
    private final Vector2 temp4;
    /**
     * It is used for rendering an object in shape.
     */
    private final Polygon polygon;
    private final Color bgTextColor;
    private Graphics brush;
    private Color penColor;
    private Color bgColor;
    /**
     * The drawing text has a background color or not.
     */
    private boolean bgTextOpaque;
    private Color textColor;

    private Paint() {
        this.temp1 = Vector2.newInstance();
        this.temp2 = Vector2.newInstance();
        this.temp3 = Vector2.newInstance();
        this.temp4 = Vector2.newInstance();
        this.polygon = new Polygon();
        brush = null;
        penColor = Color.BLACK;
        bgColor = null;

        bgTextOpaque = false;
        textColor = Color.BLACK;
        bgTextColor = Color.WHITE;
    } // prevent creation manually

    /**
     * Returns the drawing context owned by the current thread.
     *
     * @return the thread-owned paint instance
     */
    public static Paint getInstance() {
        return INSTANCES.get();
    }

    /**
     * Call this before drawing.
     *
     * @param graphic see {@link Graphics}
     */
    public void startDrawing(Graphics graphic) {
        brush = graphic;
    }

    /** Releases the caller's graphics reference after completing the frame. */
    public void endDrawing() {
        brush = null;
    }

    // ------------------ Draw Text ------------------
    // -----------------------------------------------

    /**
     * Draw a text at a position.
     *
     * @param x    position in x
     * @param y    position in y
     * @param text the text content
     */
    public void drawTextAtPosition(int x, int y, String text) {
        final var back = brush.getColor();
        y += getFontHeight() - BASELINE_OFFSET;
        if (bgTextOpaque) {
            FontMetrics fm = brush.getFontMetrics();
            brush.setColor(bgTextColor);
            brush.fillRect(x, y - fm.getAscent() + fm.getDescent(), fm.stringWidth(text), fm.getAscent());
        }
        brush.setColor(textColor);
        brush.drawString(text, x, y);
        brush.setColor(back);
    }

    /**
     * Draws text at the supplied pixel position using the current text color.
     *
     * @param x the horizontal coordinate
     * @param y the vertical baseline
     * @param text the label to draw
     */
    public void drawTextAtPosition(float x, float y, String text) {
        drawTextAtPosition((int) x, (int) y, text);
    }

    /**
     * Draws text at the supplied position.
     *
     * @param position the text baseline origin
     * @param text the label to draw
     */
    public void drawTextAtPosition(Vector2 position, String text) {
        drawTextAtPosition((int) position.x, (int) position.y, text);
    }

    /**
     * Controls whether text uses an opaque background.
     *
     * @param enabled whether to paint the text background
     */
    public void enableOpaqueText(boolean enabled) {
        bgTextOpaque = enabled;
    }

    /**
     * Sets the color used for subsequent text drawing.
     *
     * @param color the text color
     */
    public void setTextColor(Color color) {
        textColor = color;
    }

    /**
     * Sets the text drawing color from RGB channels.
     *
     * @param r the red channel
     * @param g the green channel
     * @param b the blue channel
     */
    public void setTextColor(int r, int g, int b) {
        textColor = new Color(r, g, b);
    }

    /**
     * Retrieves the height of font.
     *
     * @return the font's height
     */
    public int getFontHeight() {
        if (brush == null) {
            return 0;
        }
        return brush.getFontMetrics().getHeight();
    }

    // ------------------ Draw Pixels ----------------
    // -----------------------------------------------

    /**
     * Draws a colored dot at the supplied position.
     *
     * @param position the dot position
     * @param color the dot color
     */
    public void drawDot(Vector2 position, Color color) {
        drawDot((int) position.x, (int) position.y, color);
    }

    /**
     * Draws a colored dot at integer pixel coordinates.
     *
     * @param x the horizontal coordinate
     * @param y the vertical coordinate
     * @param color the dot color
     */
    public void drawDot(int x, int y, Color color) {
        var old = brush.getColor();
        brush.setColor(color);
        brush.fillRect(x, y, 1, 1);
        brush.setColor(old);
    }

    // ------------------ Draw Line ------------------
    // -----------------------------------------------

    /**
     * Draws a line between the supplied vector positions.
     *
     * @param from the starting point
     * @param to the ending point
     */
    public void drawLine(Vector2 from, Vector2 to) {
        drawLine(from.x, from.y, to.x, to.y);
    }

    /**
     * Draws a line between two integer pixel positions.
     *
     * @param a the starting horizontal coordinate
     * @param b the starting vertical coordinate
     * @param x the ending horizontal coordinate
     * @param y the ending vertical coordinate
     */
    public void drawLine(int a, int b, int x, int y) {
        brush.setColor(penColor);
        brush.drawLine(a, b, x, y);
    }

    /**
     * Draws a line between two points, converting coordinates to pixels.
     *
     * @param a the starting horizontal coordinate
     * @param b the starting vertical coordinate
     * @param x the ending horizontal coordinate
     * @param y the ending vertical coordinate
     */
    public void drawLine(float a, float b, float x, float y) {
        drawLine((int) a, (int) b, (int) x, (int) y);
    }

    /**
     * Draw a polygon line.
     *
     * @param points the list of points
     */
    public void drawPolyLine(List<Vector2> points) {
        // make sure we have at least 2 points
        if (points.size() < MIN_LINE_POINTS) {
            return;
        }

        polygon.reset();

        for (var v : points) {
            polygon.addPoint((int) v.x, (int) v.y);
        }
        brush.setColor(penColor);
        brush.drawPolygon(polygon);
    }

    /**
     * Draw a line with an arrow on its head.
     *
     * @param from the start point
     * @param to   the target point
     * @param size the size
     */
    public void drawLineWithArrow(Vector2 from, Vector2 to, float size) {
        temp1.set(to).sub(from).normalize();
        var norm = temp1;

        // calculate where the arrow is attached
        temp2.set(norm).mul(size);
        temp3.set(to).sub(temp2);
        var crossingPoint = temp3;

        // calculate the two extra points required to make the arrowhead
        var perpendicular = norm.clone().perpendicular().mul(ARROWHEAD_WIDTH_FRACTION * size);
        final var arrowPoint1 = temp4.set(crossingPoint).add(perpendicular);
        final var arrowPoint2 = temp2.set(crossingPoint).sub(perpendicular);

        // draw the line
        brush.setColor(penColor);
        brush.drawLine((int) from.x, (int) from.y, (int) crossingPoint.x, (int) crossingPoint.y);

        // draw the arrowhead (filled with the currently selected brush)
        polygon.reset();

        polygon.addPoint((int) arrowPoint1.x, (int) arrowPoint1.y);
        polygon.addPoint((int) arrowPoint2.x, (int) arrowPoint2.y);
        polygon.addPoint((int) to.x, (int) to.y);

        if (bgColor != null) {
            brush.setColor(bgColor);
            brush.fillPolygon(polygon);
        }
    }

    /**
     * Draw a cross.
     *
     * @param position the position
     * @param diameter the diameter
     */
    public void drawCross(Vector2 position, int diameter) {
        drawLine((int) position.x - diameter, (int) position.y - diameter, (int) position.x + diameter,
                (int) position.y + diameter);
        drawLine((int) position.x - diameter, (int) position.y + diameter, (int) position.x + diameter,
                (int) position.y - diameter);
    }

    // ------------------ Draw Geometry ------------------
    // ---------------------------------------------------

    /**
     * Fill the rectangle with color.
     *
     * @param color  the color
     * @param left   left point
     * @param top    top point
     * @param width  width value
     * @param height height value
     */
    public void fillRect(Color color, int left, int top, int width, int height) {
        var old = brush.getColor();
        brush.setColor(color);
        brush.fillRect(left, top, width, height);
        brush.setColor(old);
    }

    /**
     * Draw a rectangle.
     *
     * @param left   the left point
     * @param top    the top point
     * @param right  the right point
     * @param bottom the bottom point
     */
    public void drawRect(int left, int top, int right, int bottom) {
        if (left > right) {
            int tmp = right;
            right = left;
            left = tmp;
        }
        if (top > bottom) {
            int tmp = bottom;
            bottom = top;
            top = tmp;
        }
        brush.setColor(penColor);
        brush.drawRect(left, top, right - left, bottom - top);
        if (bgColor != null) {
            brush.setColor(bgColor);
            brush.fillRect(left, top, right - left, bottom - top);
        }
    }

    /**
     * Draws a rectangle from opposite edges.
     *
     * @param left the left edge
     * @param top the top edge
     * @param right the right edge
     * @param bot the bottom edge
     */
    public void drawRect(float left, float top, float right, float bot) {
        drawRect((int) left, (int) top, (int) right, (int) bot);
    }

    /**
     * Draw a closed shape.
     *
     * @param points the list of points
     */
    public void drawClosedShape(List<Vector2> points) {

        polygon.reset();

        for (Vector2 p : points) {
            polygon.addPoint((int) p.x, (int) p.y);
        }
        brush.setColor(penColor);
        brush.drawPolygon(polygon);
        if (bgColor != null) {
            brush.setColor(bgColor);
            brush.fillPolygon(polygon);
        }
    }

    /**
     * Draws a circle centered at the supplied position.
     *
     * @param position the circle center
     * @param radius the circle radius
     */
    public void drawCircle(Vector2 position, float radius) {
        drawCircle(position.x, position.y, radius);
    }

    /**
     * Draw a circle.
     *
     * @param x      the x point
     * @param y      the y point
     * @param radius the radius
     */
    public void drawCircle(float x, float y, float radius) {
        brush.setColor(penColor);
        brush.drawOval((int) (x - radius), (int) (y - radius),
                (int) (radius * DIAMETER_FACTOR), (int) (radius * DIAMETER_FACTOR));
        if (bgColor != null) {
            brush.setColor(bgColor);
            brush.fillOval((int) (x - radius + 1), (int) (y - radius + 1),
                        (int) (radius * DIAMETER_FACTOR - 1), (int) (radius * DIAMETER_FACTOR - 1));
        }
    }

    /**
     * Draws a circle around an integer pixel center.
     *
     * @param x the center's horizontal coordinate
     * @param y the center's vertical coordinate
     * @param radius the circle radius
     */
    public void drawCircle(int x, int y, float radius) {
        drawCircle((float) x, (float) y, radius);
    }

    /**
     * Changes the pen color for subsequent shapes.
     *
     * @param color the pen color
     */
    public void setPenColor(Color color) {
        penColor = color;
    }

    /**
     * Changes the configured background color for subsequent drawing.
     *
     * @param color the background color
     */
    public void setBgColor(Color color) {
        bgColor = color;
    }
}
