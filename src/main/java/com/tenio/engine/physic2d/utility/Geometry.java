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

import com.tenio.common.utility.MathUtility;
import com.tenio.engine.physic2d.math.Vector2;
import java.util.List;

/**
 * Some useful 2D geometry functions.
 */
public final class Geometry {

    /** Creates a stateless geometry utility. */
    public Geometry() {
    }


    /** Parallel ray/plane tolerance in dot-product units. */
    private static final double PARALLEL_TOLERANCE = 0.000001;
    /** Plane-side classification tolerance in dot-product units. */
    private static final double PLANE_TOLERANCE = 0.000001;
    /** Coordinates in the returned pair of intersection points (x1, y1, x2, y2). */
    private static final int INTERSECTION_COORDINATES = 4;
    /** Second intersection point horizontal coordinate index. */
    private static final int SECOND_POINT_X = 2;
    /** Second intersection point vertical coordinate index. */
    private static final int SECOND_POINT_Y = 3;
    /** Factor converting chord half-angle or projection denominator. */
    private static final int CHORD_FACTOR = 2;
    /** Coefficient for circular segment area. */
    private static final float SEGMENT_AREA_FACTOR = 0.5f;
    /** Divisor from full field-of-view angle to its half angle. */
    private static final int HALF_FOV_DIVISOR = 2;

    /**
     * Given a plane and a ray. This function determine how far along the ray an
     * interaction occurs. Returns negative if the ray is parallel.
     *
     * @param rayOrigin   the ray origin
     * @param rayHeading  the ray heading
     * @param planePoint  the plane point
     * @param planeNormal the plane normal
     * @return the distance ray plane intersection
     */
    public static float getDistanceRayPlaneIntersection(Vector2 rayOrigin, Vector2 rayHeading,
                                                        Vector2 planePoint,
                                                        Vector2 planeNormal) {

        float d = -planeNormal.getDotProductValue(planePoint);
        float numer = planeNormal.getDotProductValue(rayOrigin) + d;
        float denom = planeNormal.getDotProductValue(rayHeading);

        // normal is parallel to vector
        if ((denom < PARALLEL_TOLERANCE) && (denom > -PARALLEL_TOLERANCE)) {
            return (-1);
        }

        return -(numer / denom);
    }

    /**
     * Retrieves the span type.
     *
     * @param point        the point
     * @param pointOnPlane the point on plane
     * @param planeNormal  the plan normal
     * @return the span type
     */
    public static SpanType getWhereIsPoint(Vector2 point, Vector2 pointOnPlane, Vector2 planeNormal) {
        var temp = Vector2.newInstance().set(pointOnPlane).sub(point);

        float d = temp.getDotProductValue(planeNormal);

        if (d < -PLANE_TOLERANCE) {
            return SpanType.PLANE_FRONT;
        } else if (d > PLANE_TOLERANCE) {
            return SpanType.PLANE_BACKSIDE;
        }

        return SpanType.ON_PLANE;
    }

    /**
     * Returns the distance to the first circle boundary hit along a forward ray.
     *
     * @param rayOrigin    the ray origin
     * @param rayHeading   the ray direction, which may be non-unit
     * @param circleOrigin the circle origin
     * @param radius       the radius
     * @return the distance in world units, or -1 if there is no hit or direction
     */
    public static float getDistanceRayCircleIntersect(Vector2 rayOrigin, Vector2 rayHeading,
                                                      Vector2 circleOrigin,
                                                      float radius) {
        validateRadii(radius, radius);
        double length = Math.hypot(rayHeading.x, rayHeading.y);
        if (!(length > 0) || !Double.isFinite(length)) {
            return -1;
        }
        double distance = firstCircleHit(rayOrigin, rayHeading.x / length, rayHeading.y / length,
                circleOrigin, radius);
        return (float) distance;
    }

    /**
     * Check if the ray intersect with the circle.
     *
     * @param rayOrigin    the ray origin
     * @param rayHeading   the ray direction, which may be non-unit
     * @param circleOrigin the circle origin
     * @param radius       the circle's radius
     * @return <b>true</b> if intersected, <b>false</b> otherwise
     */
    public static boolean isRayCircleIntersect(Vector2 rayOrigin, Vector2 rayHeading,
                                               Vector2 circleOrigin,
                                               float radius) {
        return getDistanceRayCircleIntersect(rayOrigin, rayHeading, circleOrigin, radius) >= 0;
    }

    /**
     * Check if the vector is within the circle.
     *
     * @param center the circle origin
     * @param radius the circle radius
     * @param vector the vector
     * @return <b>false</b> if vector is within the circle, <b>true</b> otherwise
     */
    public static float[] getTangentPoints(Vector2 center, float radius, Vector2 vector) {
        var temp = Vector2.newInstance().set(vector).sub(center);

        float sqrLen = temp.getLengthSqr();
        float rsqr = radius * radius;
        if (sqrLen <= rsqr) {
            // vector is inside or on the circle
            return null;
        }

        float invSqrLen = 1 / sqrLen;
        float root = (float) Math.sqrt(Math.abs(sqrLen - rsqr));
        float[] points = new float[INTERSECTION_COORDINATES];

        points[0] = center.x + radius * (radius * temp.x - temp.y * root) * invSqrLen;
        points[1] = center.y + radius * (radius * temp.y + temp.x * root) * invSqrLen;
        points[SECOND_POINT_X] = center.x + radius * (radius * temp.x + temp.y * root) * invSqrLen;
        points[SECOND_POINT_Y] = center.y + radius * (radius * temp.y - temp.x * root) * invSqrLen;

        return points;
    }

    /**
     * Given a point vectorP and a circle of radius R centered at C This function
     * determines the two points on the circle that intersect with the tangents from
     * vectorP to the circle.
     *
     * @param vectorA vector A
     * @param vectorB vector B
     * @param vectorP vector P
     * @return the distance point segment
     */
    public static float getDistancePointSegment(Vector2 vectorA, Vector2 vectorB, Vector2 vectorP) {
        // if the angle is obtuse between PA and AB is obtuse then the closest
        // vertex must be vectorA
        float dotA = (vectorP.x - vectorA.x) * (vectorB.x - vectorA.x)
                + (vectorP.y - vectorA.y) * (vectorB.y - vectorA.y);

        if (dotA <= 0) {
            return Vector2.newInstance().set(vectorA).getDistanceValue(vectorP);
        }

        // if the angle is obtuse between PB and AB is obtuse then the closest
        // vertex must be vectorB
        float dotB = (vectorP.x - vectorB.x) * (vectorA.x - vectorB.x)
                + (vectorP.y - vectorB.y) * (vectorA.y - vectorB.y);

        if (dotB <= 0) {
            return Vector2.newInstance().set(vectorB).getDistanceValue(vectorP);
        }

        // calculate the point along AB that is the closest to vectorP
        // Vector2D Point = vectorA + ((vectorB - vectorA) * dotA)/(dotA + dotB);
        var temp =
                Vector2.newInstance().set(vectorB).sub(vectorA).mul(dotA).div(dotA + dotB).add(vectorA);

        // calculate the distance vectorP-Point
        return temp.getDistanceValue(vectorP);
    }

    /**
     * Given a line segment AB and a point P This function calculates the
     * perpendicular distance between them.
     *
     * @param vectorA vector A
     * @param vectorB vector B
     * @param vectorP vector P
     * @return the distance point segment sqr
     */
    public static float getDistancePointSegmentSqr(Vector2 vectorA, Vector2 vectorB,
                                                   Vector2 vectorP) {
        // if the angle is obtuse between PA and AB is obtuse then the closest
        // vertex must be vectorA
        float dotA = (vectorP.x - vectorA.x) * (vectorB.x - vectorA.x)
                + (vectorP.y - vectorA.y) * (vectorB.y - vectorA.y);

        if (dotA <= 0) {
            return Vector2.newInstance().set(vectorA).getDistanceSqrValue(vectorP);
        }

        // if the angle is obtuse between PB and AB is obtuse then the closest
        // vertex must be vectorB
        float dotB = (vectorP.x - vectorB.x) * (vectorA.x - vectorB.x)
                + (vectorP.y - vectorB.y) * (vectorA.y - vectorB.y);

        if (dotB <= 0) {
            return Vector2.newInstance().set(vectorB).getDistanceSqrValue(vectorP);
        }

        // calculate the point along AB that is the closest to vectorP
        // Vector2D Point = vectorA + ((vectorB - vectorA) * dotA)/(dotA + dotB);
        var temp =
                Vector2.newInstance().set(vectorB).sub(vectorA).mul(dotA).div(dotA + dotB).add(vectorA);

        // calculate the distance vectorP-Point
        return temp.getDistanceSqrValue(vectorP);
    }

    /**
     * Determine if two segments are intersected.
     *
     * @param vectorA the vector A
     * @param vectorB the vector B
     * @param vectorC the vector C
     * @param vectorD the vector D
     * @return <b>true</b> if they are intersected, <b>false</b> otherwise
     */
    public static boolean isTwoSegmentIntersect(Vector2 vectorA, Vector2 vectorB, Vector2 vectorC,
                                                Vector2 vectorD) {
        float rtop = (vectorA.y - vectorC.y) * (vectorD.x - vectorC.x)
                - (vectorA.x - vectorC.x) * (vectorD.y - vectorC.y);
        float stop = (vectorA.y - vectorC.y) * (vectorB.x - vectorA.x)
                - (vectorA.x - vectorC.x) * (vectorB.y - vectorA.y);

        float bot = (vectorB.x - vectorA.x) * (vectorD.y - vectorC.y)
                - (vectorB.y - vectorA.y) * (vectorD.x - vectorC.x);

        // parallel
        if (bot == 0) {
            return false;
        }

        float invBot = 1.0f / bot;
        float r = rtop * invBot;
        float s = stop * invBot;

        // lines intersect
        return (r > 0) && (r < 1) && (s > 0) && (s < 1);

        // lines do not intersect
    }

    /**
     * Given 2 lines segment in 2D space AB, CD this returns true if an intersection
     * occurs and sets dist as parameter to the distance the intersection occurs
     * along AB. Also sets the 2d vector point to the point of intersection.
     *
     * @param vectorA the vector A
     * @param vectorB the vector B
     * @param vectorC the vector C
     * @param vectorD the vector D
     * @return the point where two segments are intersected
     */
    public static Vector2 getPointTwoSegmentIntersect(Vector2 vectorA, Vector2 vectorB,
                                                      Vector2 vectorC, Vector2 vectorD) {

        float rtop = (vectorA.y - vectorC.y) * (vectorD.x - vectorC.x)
                - (vectorA.x - vectorC.x) * (vectorD.y - vectorC.y);
        float rbot = (vectorB.x - vectorA.x) * (vectorD.y - vectorC.y)
                - (vectorB.y - vectorA.y) * (vectorD.x - vectorC.x);

        float stop = (vectorA.y - vectorC.y) * (vectorB.x - vectorA.x)
                - (vectorA.x - vectorC.x) * (vectorB.y - vectorA.y);
        float sbot = (vectorB.x - vectorA.x) * (vectorD.y - vectorC.y)
                - (vectorB.y - vectorA.y) * (vectorD.x - vectorC.x);

        if ((rbot == 0) || (sbot == 0)) {
            // lines are parallel
            return null;
        }

        float r = rtop / rbot;
        float s = stop / sbot;

        if ((r > 0) && (r < 1) && (s > 0) && (s < 1)) {
            // Point = vectorA + (r * (vectorB - vectorA))
            return Vector2.valueOf(vectorB).sub(vectorA).mul(r).add(vectorA);
        }

        return null;
    }

    /**
     * Given 2 lines segment in 2D space AB, CD this returns true if an intersection
     * occurs and sets dist as parameter to the distance the intersection occurs
     * along AB.
     *
     * @param vectorA the vector A
     * @param vectorB the vector B
     * @param vectorC the vector C
     * @param vectorD the vector D
     * @return the distance the intersection occurs along AB
     */
    public static float getDistanceTwoSegmentIntersect(Vector2 vectorA, Vector2 vectorB,
                                                       Vector2 vectorC, Vector2 vectorD) {

        float rtop = (vectorA.y - vectorC.y) * (vectorD.x - vectorC.x)
                - (vectorA.x - vectorC.x) * (vectorD.y - vectorC.y);
        float rbot = (vectorB.x - vectorA.x) * (vectorD.y - vectorC.y)
                - (vectorB.y - vectorA.y) * (vectorD.x - vectorC.x);

        float stop = (vectorA.y - vectorC.y) * (vectorB.x - vectorA.x)
                - (vectorA.x - vectorC.x) * (vectorB.y - vectorA.y);
        float sbot = (vectorB.x - vectorA.x) * (vectorD.y - vectorC.y)
                - (vectorB.y - vectorA.y) * (vectorD.x - vectorC.x);

        if ((rbot == 0) || (sbot == 0)) {
            // lines are parallel
            return -1;
        }

        float r = rtop / rbot;
        float s = stop / sbot;

        if ((r > 0) && (r < 1) && (s > 0) && (s < 1)) {
            return Vector2.newInstance().set(vectorA).getDistanceValue(vectorB) * r;
        }

        return -1;
    }

    /**
     * Tests two polygons for intersection. Does not check for enclosure!
     *
     * @param object1 object 1
     * @param object2 object 2
     * @return <b>true</b> if two polygons are intersected, <b>false</b> otherwise
     */
    public static boolean isTwoObjectsIntersect(List<Vector2> object1, List<Vector2> object2) {
        // test each line segment of object1 against each segment of object2
        for (int r = 0; r < object1.size() - 1; ++r) {
            for (int t = 0; t < object2.size() - 1; ++t) {
                if (isTwoSegmentIntersect(object2.get(t), object2.get(t + 1), object1.get(r),
                        object1.get(r + 1))) {
                    return true;
                }
            }
        }

        return false;
    }

    /**
     * Tests a line segment against a polygon for intersection Does not check for
     * enclosure.
     *
     * @param vectorA the vector A
     * @param vectorB the vector B
     * @param object  the object
     * @return <b>true</b> if there is intersection between a line and a polygon
     */
    public static boolean isSegmentObjectIntersect(final Vector2 vectorA, final Vector2 vectorB,
                                                   final List<Vector2> object) {
        // test AB against each segment of object
        for (int r = 0; r < object.size() - 1; ++r) {
            if (isTwoSegmentIntersect(vectorA, vectorB, object.get(r), object.get(r + 1))) {
                return true;
            }
        }

        return false;
    }

    /**
     * Returns true if the two circles overlap {center (x,y) round r} Include
     * enclosed case.
     *
     * @param x1 circle 1 center x
     * @param y1 circle 1 center y
     * @param r1 circle 1 radius
     * @param x2 circle 2 center x
     * @param y2 circle 2 center y
     * @param r2 circle 2 radius
     * @return <b>true</b> if two circles are overlapped, <b>false</b> otherwise
     */
    public static boolean isTwoCirclesOverlapped(float x1, float y1, float r1, float x2, float y2,
                                                 float r2) {
        validateRadii(r1, r2);
        double distBetweenCenters = Math.hypot((double) x1 - x2, (double) y1 - y2);

        return distBetweenCenters <= (double) r1 + r2;
    }

    /**
     * Returns true if the two circles overlap {center (x,y) round r} Include
     * enclosed case.
     *
     * @param circle1 circle 1 origin
     * @param radius1 circle 1 radius
     * @param circle2 circle 2 origin
     * @param radius2 circle 2 radius
     * @return <b>true</b> if two circles are overlapped, <b>false</b> otherwise
     */
    public static boolean isTwoCirclesOverlapped(Vector2 circle1, float radius1, Vector2 circle2,
                                                 float radius2) {
        return isTwoCirclesOverlapped(circle1.x, circle1.y, radius1, circle2.x, circle2.y, radius2);
    }

    /**
     * Determines if one circle encloses the other.
     *
     * @param x1 circle 1 center x
     * @param y1 circle 1 center y
     * @param r1 circle 1 radius
     * @param x2 circle 2 center x
     * @param y2 circle 2 center y
     * @param r2 circle 2 radius
     * @return <b>true</b> if one circle encloses the other, <b>false</b> otherwise
     */
    public static boolean isTwoCirclesEnclosed(float x1, float y1, float r1, float x2, float y2,
                                               float r2) {
        validateRadii(r1, r2);
        double distBetweenCenters = Math.hypot((double) x1 - x2, (double) y1 - y2);

        return distBetweenCenters + Math.min(r1, r2) <= Math.max(r1, r2);
    }

    /**
     * Given two circles, this function calculates the intersection points of any overlap.
     * see http://astronomy.swin.edu.au/~pbourke/geometry/2circle/
     *
     * @param x1 circle 1 center x
     * @param y1 circle 1 center y
     * @param r1 circle 1 radius
     * @param x2 circle 2 center x
     * @param y2 circle 2 center y
     * @param r2 circle 2 radius
     * @return a list of intersection points
     */
    public static float[] getTwoCirclesIntersectionPoints(float x1, float y1, float r1, float x2,
                                                          float y2, float r2) {
        validateRadii(r1, r2);

        // calculate the distance between the circle centers
        double d = Math.hypot((double) x1 - x2, (double) y1 - y2);
        if (d == 0 || d > (double) r1 + r2 || d < Math.abs(r1 - r2)) {
            return null;
        }

        // Now calculate the distance from the center of each circle to the center
        // of the line which connects the intersection points.
        double a = ((double) r1 * r1 - (double) r2 * r2 + d * d) / (CHORD_FACTOR * d);

        // MAYBE A TEST FOR EXACT OVERLAP?

        // calculate the point P2 which is the center of the line which
        // connects the intersection points
        double p2X;
        double p2Y;

        p2X = x1 + a * ((double) x2 - x1) / d;
        p2Y = y1 + a * ((double) y2 - y1) / d;

        // calculate first point
        double h = Math.sqrt(Math.max(0, (double) r1 * r1 - a * a));
        float[] points = new float[INTERSECTION_COORDINATES];

        points[0] = (float) (p2X - h * ((double) y2 - y1) / d);
        points[1] = (float) (p2Y + h * ((double) x2 - x1) / d);

        // calculate second point
        points[SECOND_POINT_X] = (float) (p2X + h * ((double) y2 - y1) / d);
        points[SECOND_POINT_Y] = (float) (p2Y - h * ((double) x2 - x1) / d);

        return points;
    }

    // Tests to see if two circles overlap and if so calculates the area defined by
    // the union
    // see http://mathforum.org/library/drmath/view/54785.html

    /**
     * Tests to see if two circles overlap and if so calculates the area defined by the union.
     * see http://mathforum.org/library/drmath/view/54785.html
     *
     * @param x1 circle 1 center x
     * @param y1 circle 1 center y
     * @param r1 circle 1 radius
     * @param x2 circle 2 center x
     * @param y2 circle 2 center y
     * @param r2 circle 2 radius
     * @return the union if two circles are overlap
     */
    public static float getTwoCirclesIntersectionArea(float x1, float y1, float r1, float x2,
                                                      float y2, float r2) {
        validateRadii(r1, r2);

        // calculate the distance between the circle centers
        double d = Math.hypot((double) x1 - x2, (double) y1 - y2);
        if (d >= (double) r1 + r2) {
            return 0;
        }
        if (d <= Math.abs(r1 - r2)) {
            float contained = Math.min(r1, r2);
            return (float) (Math.PI * contained * contained);
        }

        // find the angles given that A and B are the two circle centers
        // and C and D are the intersection points
        double cbd = (CHORD_FACTOR * Math.acos(clampCosine(
                ((double) r2 * r2 + d * d - (double) r1 * r1) / (r2 * d * CHORD_FACTOR))));

        double cad = (CHORD_FACTOR * Math.acos(clampCosine(
                ((double) r1 * r1 + d * d - (double) r2 * r2) / (r1 * d * CHORD_FACTOR))));

        // Then we find the segment of each of the circles cut off by the
        // chord CD, by taking the area of the sector of the circle BCD and
        // subtracting the area of triangle BCD. Similarly, we find the area
        // of the sector ACD and subtract the area of triangle ACD.
        return (float) (SEGMENT_AREA_FACTOR * cbd * r2 * r2 - SEGMENT_AREA_FACTOR * r2 * r2 * Math.sin(cbd)
                + SEGMENT_AREA_FACTOR * cad * r1 * r1
                - SEGMENT_AREA_FACTOR * r1 * r1 * Math.sin(cad));
    }

    // Given the radius, calculates the area of a circle
    /**
     * Computes the area of a circle from its radius.
     *
     * @param radius the circle radius
     * @return the area
     */
    public static float getCircleArea(float radius) {
        return MathUtility.PI * radius * radius;
    }

    /**
     * Check if the point p is within the radius of the given circle.
     *
     * @param center the circle origin
     * @param radius the circle radius
     * @param point  the point
     * @return <b>true</b> if the point is within the radius of the circle, <b>false</b> otherwise
     */
    public static boolean isPointInCircle(Vector2 center, float radius, Vector2 point) {
        var temp = Vector2.newInstance().set(point).sub(center);
        float distFromCenterSquared = temp.getLengthSqr();

        return distFromCenterSquared < (radius * radius);
    }

    /**
     * Determines if the line segment AB intersects with a circle at position vectorC with radius.
     *
     * @param vectorA vector A
     * @param vectorB vector B
     * @param vectorC circle origin
     * @param radius  circle radius
     * @return <b>true</b> or <b>false</b>
     */
    public static boolean isSegmentCircleIntersectAtPoint(Vector2 vectorA, Vector2 vectorB,
                                                          Vector2 vectorC,
                                                          float radius) {
        // first determine the distance from the center of the circle to
        // the line segment (working in distance squared space)
        float distToLineSqr = getDistancePointSegmentSqr(vectorA, vectorB, vectorC);

        return distToLineSqr < radius * radius;
    }

    /**
     * Finds the first circle boundary hit along AB, including tangency and endpoints.
     * A zero-length segment hits only if its point lies on the boundary. The output is
     * unchanged when the segment does not hit.
     *
     * @param vectorA           vector A
     * @param vectorB           vector B
     * @param vectorC           circle origin
     * @param radius            circle radius
     * @param intersectionPoint destination for the first intersection point
     * @return whether the segment hits the circle boundary
     */
    public static boolean isSegmentCircleClosestIntersectPoint(Vector2 vectorA, Vector2 vectorB,
                                                               Vector2 vectorC,
                                                               float radius,
                                                               Vector2 intersectionPoint) {
        validateRadii(radius, radius);
        double dx = (double) vectorB.x - vectorA.x;
        double dy = (double) vectorB.y - vectorA.y;
        double length = Math.hypot(dx, dy);
        if (length == 0) {
            double offsetX = (double) vectorA.x - vectorC.x;
            double offsetY = (double) vectorA.y - vectorC.y;
            if (offsetX * offsetX + offsetY * offsetY != (double) radius * radius) {
                return false;
            }
            intersectionPoint.set(vectorA);
            return true;
        }

        double distance = firstCircleHit(vectorA, dx / length, dy / length, vectorC, radius);
        if (!(distance >= 0 && distance <= length)) {
            return false;
        }
        intersectionPoint.set((float) (vectorA.x + dx * (distance / length)),
                (float) (vectorA.y + dy * (distance / length)));
        return true;
    }

    private static double firstCircleHit(Vector2 origin, double directionX, double directionY,
                                         Vector2 center, float radius) {
        double offsetX = (double) center.x - origin.x;
        double offsetY = (double) center.y - origin.y;
        double perpendicular = offsetX * directionY - offsetY * directionX;
        double discriminant = (double) radius * radius - perpendicular * perpendicular;
        if (!(discriminant >= 0)) {
            return -1;
        }

        double projection = offsetX * directionX + offsetY * directionY;
        double halfChord = Math.sqrt(discriminant);
        double near = projection - halfChord;
        double far = projection + halfChord;
        if (near >= 0) {
            return near;
        }
        return far >= 0 ? far : -1;
    }

    // Returns true if the point p is not inside the region defined by top left and
    // bottom right
    /**
     * Tests whether a point is strictly outside the given rectangle.
     *
     * @param point the test position
     * @param topLeft the minimum corner
     * @param botRight the maximum corner
     * @return whether the point is outside
     */
    public static boolean notInsideRegion(Vector2 point, Vector2 topLeft, Vector2 botRight) {
        return !insideRegion(point, topLeft, botRight);
    }

    /**
     * Tests inclusive rectangle containment.
     *
     * @param point the test position
     * @param topLeft the minimum corner
     * @param botRight the maximum corner
     * @return whether the point is inside or on the boundary
     */
    public static boolean insideRegion(Vector2 point, Vector2 topLeft, Vector2 botRight) {
        return !((point.x < topLeft.x) || (point.x > botRight.x) || (point.y < topLeft.y)
                || (point.y > botRight.y));
    }

    /**
     * Tests inclusive containment within integer screen-coordinate boundaries.
     *
     * @param point the test position
     * @param left the left boundary
     * @param top the top boundary
     * @param right the right boundary
     * @param bottom the bottom boundary
     * @return whether the point is inside or on the boundary
     */
    public static boolean insideRegion(Vector2 point, int left, int top, int right, int bottom) {
        return !((point.x < left) || (point.x > right) || (point.y < top) || (point.y > bottom));
    }

    // Returns true if the target position is in the field of view of the entity
    // positioned at posFirst facing in facingFirst
    /**
     * Tests whether the target lies within the first entity's angular field of view.
     *
     * @param posFirst the observer position
     * @param facingFirst the observer's normalized heading
     * @param posSecond the target position
     * @param fov the total field-of-view angle in radians
     * @return whether the target is inside the angular field of view
     */
    public static boolean isSecondInFovoFirst(Vector2 posFirst, Vector2 facingFirst,
                                              Vector2 posSecond, float fov) {
        var temp = Vector2.newInstance().set(posSecond).sub(posFirst).normalize();
        return facingFirst.getDotProductValue(temp) >= Math.cos(fov / HALF_FOV_DIVISOR);
    }

    private static void validateRadii(float first, float second) {
        if (!Float.isFinite(first) || !Float.isFinite(second) || first < 0 || second < 0) {
            throw new IllegalArgumentException("Circle radii must be finite and non-negative");
        }
    }

    private static double clampCosine(double value) {
        return Math.max(-1, Math.min(1, value));
    }

    // ------------------------- WhereIsPoint ------------------------
    // ---------------------------------------------------------------

    /**
     * Span Type.
     */
    public enum SpanType {
        /** The point is behind the plane. */
        PLANE_BACKSIDE,
        /** The point is in front of the plane. */
        PLANE_FRONT,
        /** The point lies on the plane. */
        ON_PLANE
    }
}
