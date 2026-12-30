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

import com.tenio.engine.physic2d.graphic.Paint;
import com.tenio.engine.physic2d.graphic.Renderable;
import com.tenio.engine.physic2d.math.Vector2;
import java.awt.Color;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;
import java.util.Objects;
import java.util.random.RandomGenerator;

/**
 * This class is used to define, manage, and traverse a path (defined by a
 * series of 2D vectors).
 */
public final class Path implements Renderable {

    /** Minimum radial fraction for generated waypoints. */
    private static final float MIN_RADIAL_FRACTION = 0.2f;
    /** Divisor for converting bounding dimensions to radii. */
    private static final int HALF_EXTENT_DIVISOR = 2;
    private final RandomGenerator random;
    /** Ordered waypoint values owned by this path. */
    private List<Vector2> wayPoints;
    // points to the current way-points
    private ListIterator<Vector2> currWayPoints;
    private Vector2 currWayPoint;
    /**
     * This flag is used to indicate if the path should be looped (the last
     * way-points connected to the first).
     */
    private boolean looped;

    /**
     * Creates an empty path with its own default random generator.
     */
    public Path() {
        this(RandomGenerator.getDefault());
    }

    /**
     * Creates an empty path with an application-supplied random generator.
     *
     * @param random simulation-owned random source
     * @since 1.1.0
     */
    public Path(RandomGenerator random) {
        this.random = Objects.requireNonNull(random, "random");
        wayPoints = new LinkedList<>();
    }

    /**
     * This constructor for creating a path with initial random way-points.
     *
     * @param numWaypoints the number of waypoints
     * @param minX         min x
     * @param minY         min y
     * @param maxX         max x
     * @param maxY         max y
     * @param looped       is accepted loop or not?
     */
    public Path(int numWaypoints, float minX, float minY, float maxX, float maxY, boolean looped) {
        this();
        this.looped = looped;
        createRandomPath(numWaypoints, minX, minY, maxX, maxY);
    }

    /**
     * Returns an independent copy of the active waypoint.
     *
     * @return the current waypoint, or null if none is active
     */
    public Vector2 getCurrentWayPoint() {
        return currWayPoint == null ? null : currWayPoint.clone();
    }

    /**
     * Copies the current waypoint into caller-owned scratch storage without allocating.
     *
     * @param destination output vector
     * @return true when a waypoint was available
     * @since 1.1.0
     */
    public boolean copyCurrentWayPoint(Vector2 destination) {
        Objects.requireNonNull(destination, "destination");
        if (currWayPoint == null) {
            return false;
        }
        destination.set(currWayPoint);
        return true;
    }

    /**
     * Checks whether the current iterator has no next waypoint; looping restarts on explicit advance.
     *
     * @return whether the iterator is exhausted
     */
    public boolean isEndOfWayPoints() {
        return currWayPoints == null || !currWayPoints.hasNext();
    }

    /**
     * Moves the iterator on to the next way-point in the list.
     */
    public void setToNextWayPoint() {
        if (wayPoints.isEmpty()) {
            return;
        }

        if (currWayPoints == null) {
            currWayPoints = wayPoints.listIterator();
        }
        if (!currWayPoints.hasNext()) {
            if (looped) {
                currWayPoints = wayPoints.listIterator();
            }
        }
        if (currWayPoints.hasNext()) {
            currWayPoint = currWayPoints.next();
        }
    }

    /**
     * Creates a random radial path inside the supplied bounds.
     *
     * @param numWaypoints the number of waypoints
     * @param minX         min x
     * @param minY         min y
     * @param maxX         max x
     * @param maxY         max y
     * @return a list of vector2
     */
    public List<Vector2> createRandomPath(int numWaypoints, float minX, float minY, float maxX,
                                        float maxY) {
        if (numWaypoints < 0) {
            throw new IllegalArgumentException("numWaypoints must be non-negative");
        }
        if (!Float.isFinite(minX) || !Float.isFinite(minY)
                || !Float.isFinite(maxX) || !Float.isFinite(maxY) || maxX < minX || maxY < minY) {
            throw new IllegalArgumentException("Invalid path bounds");
        }
        wayPoints.clear();

        if (numWaypoints == 0) {
            currWayPoints = wayPoints.listIterator();
            currWayPoint = null;
            return List.of();
        }

        double halfWidth = ((double) maxX - minX) / HALF_EXTENT_DIVISOR;
        double halfHeight = ((double) maxY - minY) / HALF_EXTENT_DIVISOR;
        double midX = minX + halfWidth;
        double midY = minY + halfHeight;
        double spacing = Math.TAU / numWaypoints;

        for (int i = 0; i < numWaypoints; ++i) {
            float radialFraction = random.nextFloat(MIN_RADIAL_FRACTION, 1);
            double angle = i * (double) spacing;
            float x = (float) (midX + halfWidth * radialFraction * Math.cos(angle));
            float y = (float) (midY + halfHeight * radialFraction * Math.sin(angle));
            wayPoints.add(Vector2.valueOf(x, y));
        }

        currWayPoints = wayPoints.listIterator();
        if (currWayPoints.hasNext()) {
            currWayPoint = currWayPoints.next();
        }

        return getWayPoints();
    }

    /**
     * Controls whether advancing past the last waypoint restarts at the first.
     *
     * @param enabled whether to loop
     */
    public void enableLoop(boolean enabled) {
        looped = enabled;
    }

    /**
     * Replaces the waypoint sequence with independent copies from another path.
     *
     * @param path the source path
     */
    public void setPath(Path path) {
        setWayPoints(path.getWayPoints());
    }

    /**
     * Removes all points and resets the active waypoint and iterator.
     */
    public void clear() {
        wayPoints.clear();
        currWayPoints = null;
        currWayPoint = null;
    }

    /**
     * Creates an unmodifiable list of independent waypoint copies.
     *
     * @return the waypoint snapshot
     */
    public List<Vector2> getWayPoints() {
        return wayPoints.stream().map(Vector2::clone).toList();
    }

    /**
     * Adds a way-point to the end of the path methods for setting the path with
     * either another path or a list of vectors.
     *
     * @param wayPoints list of way-points
     */
    public void setWayPoints(List<Vector2> wayPoints) {
        Objects.requireNonNull(wayPoints, "wayPoints");
        this.wayPoints = new LinkedList<>();
        wayPoints.forEach(point -> this.wayPoints.add(Objects.requireNonNull(point).clone()));
        currWayPoints = this.wayPoints.listIterator();
        currWayPoint = currWayPoints.hasNext() ? currWayPoints.next() : null;
    }

    @Override
    public void render(Paint paint) {
        if (wayPoints.isEmpty()) {
            return;
        }
        paint.setPenColor(Color.ORANGE);

        var it = wayPoints.listIterator();

        var wp = it.next();

        while (it.hasNext()) {
            var n = it.next();
            paint.drawLine(wp, n);

            wp = n;
        }

        if (looped) {
            paint.drawLine(wp, wayPoints.get(0));
        }
    }
}
