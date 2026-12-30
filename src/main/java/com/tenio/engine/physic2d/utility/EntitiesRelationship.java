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
import com.tenio.engine.physic2d.common.BaseGameEntity;
import com.tenio.engine.physic2d.math.Vector2;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;

/**
 * Some useful entities functions.
 * <br>
 * <a
 * href=https://medium.com/swlh/understanding-3d-matrix-transforms-with-pixijs-c76da3f8bd8>3D
 * Matrix Transforms</a>
 */
public final class EntitiesRelationship {

    /** Creates a stateless entity relationship utility. */
    public EntitiesRelationship() {
    }


    /** Default clearance between obstacle circles, in world units. */
    private static final float DEFAULT_OBSTACLE_CLEARANCE = 40;

    // Tests to see if an entity is overlapping any of a number of entities stored
    // in a list container
    /**
     * Checks circle overlap using the default obstacle clearance.
     *
     * @param <T> the entity type
     * @param <CT> the collection type
     * @param ob the test entity
     * @param conOb the candidate obstacles
     * @return whether a circle overlaps
     */
    public static <T extends BaseGameEntity, CT extends List<? extends T>> boolean isOverlapped(
            T ob, CT conOb) {
        return isOverlapped(ob, conOb, DEFAULT_OBSTACLE_CLEARANCE);
    }

    /**
     * Check if there is overlap between entities.
     *
     * @param ob                      the ob
     * @param conOb                   the conOb
     * @param minDistBetweenObstacles the min distance between obstacles
     * @param <T>                     the T class
     * @param <CT>                    the CT class
     * @return return <b>true</b> if there is overlap, <b>false</b> otherwise
     */
    public static <T extends BaseGameEntity, CT extends List<? extends T>> boolean isOverlapped(
            T ob, CT conOb,
            float minDistBetweenObstacles) {
        var it = conOb.listIterator();
        while (it.hasNext()) {
            var tmp = it.next();
            if (Geometry.isTwoCirclesOverlapped(ob.getPosition(),
                    ob.getBoundingRadius() + minDistBetweenObstacles,
                    tmp.getPosition(), tmp.getBoundingRadius())) {
                return true;
            }
        }

        return false;
    }

    /**
     * Tags any entities contained in a list container that are within the radius of
     * the single entity parameter.
     *
     * @param entity              the entity
     * @param containerOfEntities the container of entities
     * @param radius              the radius
     * @param <T>                 the T class
     * @param <CT>                the CT class
     */
    public static <T extends BaseGameEntity, CT extends List<? extends T>> void tagNeighbors(
            final T entity, CT containerOfEntities, float radius) {
        // iterate through all entities checking for range
        containerOfEntities.forEach(neighborEntity -> {
            if (neighborEntity != entity) { // compare pointers
                // first clear any current tag
                neighborEntity.enableTag(false);

                var temp =
                        Vector2.newInstance().set(neighborEntity.getPosition()).sub(entity.getPosition());

                // the bounding radius of the other is taken into account by adding it
                // to the range
                float range = radius + neighborEntity.getBoundingRadius();

                // if entity within range, tag for further consideration. (working in
                // distance-squared space to avoid sqrts)
                if ((temp.getLengthSqr() < range * range)) {
                    neighborEntity.enableTag(true);
                }
            }
        });
    }

    /**
     * Given a pointer to an entity and a list container of pointers to nearby
     * entities, this function checks to see if there is an overlap between
     * entities. If there is, then the entities are moved away from each other.
     *
     * @param entity              the entity
     * @param containerOfEntities the container of entities
     * @param <T>                 the T class
     * @param <CT>                the CT class
     */
    public static <T extends BaseGameEntity,
            CT extends List<T>> void enforceNonPenetrationConstraint(
            final T entity, final CT containerOfEntities) {
        // iterate through all entities checking for any overlap of bounding radius
        var it = containerOfEntities.listIterator();
        while (it.hasNext()) {
            var curEntity = it.next();
            // make sure we don't check against the individual
            if (curEntity == entity) {
                continue;
            }

            // calculate the distance between the positions of the entities
            var temp = Vector2.newInstance().set(entity.getPosition()).sub(curEntity.getPosition());

            float distFromEachOther = temp.getLength();

            // if this distance is smaller than the sum of their radius then this
            // entity must be moved away in the direction parallel to the
            // ToEntity vector
            float amountOfOverLap =
                    curEntity.getBoundingRadius() + entity.getBoundingRadius() - distFromEachOther;

            if (amountOfOverLap >= 0) {
                // move the entity a distance away equivalent to the amount of overlap.
                /*
                 * Temp = (EntityPosition - CurrentEntityPosition); Distance = Temp->getLength;
                 * NewPosition = EntityPosition + ((Temp / Distance) * Amount)
                 */
                if (distFromEachOther == 0) {
                    temp.set(Objects.toString(entity.getId(), "")
                            .compareTo(Objects.toString(curEntity.getId(), "")) <= 0 ? -1 : 1, 0);
                } else {
                    temp.div(distFromEachOther);
                }
                temp.mul(amountOfOverLap).add(entity.getPosition());
                entity.setPosition(temp);
            }
        } // next entity
    }

    // Tests a line segment AB against a container of entities. First, a test
    // is made to confirm that the entity is within a specified range of the
    // one_to_ignore (positioned at vectorA). If within range the intersection test is
    // made.
    //
    // returns a list of all the entities that tested positive for intersection
    /**
     * Returns all entities whose circles intersect the segment, excluding the ignored identity.
     *
     * @param <T> the entity type
     * @param <CT> the collection type
     * @param entities the candidate entities
     * @param theOneToIgnore the identity to exclude
     * @param vectorA the segment start
     * @param vectorB the segment end
     * @return the list of intersecting entities
     */
    public static <T extends BaseGameEntity,
            CT extends List<T>> List<T> getEntityLineSegmentIntersections(
            final CT entities, String theOneToIgnore, Vector2 vectorA, Vector2 vectorB) {
        return getGetEntityLineSegmentIntersections(entities, theOneToIgnore, vectorA, vectorB,
                MathUtility.MAX_FLOAT);
    }

    /**
     * Retrieves the entity line segment intersections.
     *
     * @param entities       the list of entities
     * @param theOneToIgnore the one to ignore
     * @param vectorA        the vector A
     * @param vectorB        the vector B
     * @param range          the range
     * @param <T>            the T class
     * @param <CT>           the CT class
     * @return the list of hit entities
     */
    public static <T extends BaseGameEntity, CT extends
            List<T>> List<T> getGetEntityLineSegmentIntersections(
            final CT entities, String theOneToIgnore, Vector2 vectorA, Vector2 vectorB, float range) {
        var it = entities.listIterator();
        var hits = new LinkedList<T>();

        // iterate through all entities checking against the line segment AB
        while (it.hasNext()) {
            var curEntity = it.next();
            // if not within range or the entity being checked is the_one_to_ignore
            // just continue with the next entity
            float distance = Vector2.newInstance().set(curEntity.getPosition())
                    .getDistanceSqrValue(vectorA);
            if ((curEntity.getId().equals(theOneToIgnore)) || distance > range * range) {
                continue;
            }

            // if the distance to AB is less than the entities bounding radius then
            // there is an intersection so add it to hits
            if (Geometry.getDistancePointSegment(vectorA, vectorB, curEntity.getPosition())
                    < curEntity.getBoundingRadius()) {
                hits.add(curEntity);
            }
        }

        return hits;
    }

    // Tests a line segment AB against a container of entities. First, a test
    // is made to confirm that the entity is within a specified range of the
    // one_to_ignore (positioned at vectorA). If within range the intersection test is
    // made.
    // returns the closest entity that tested positive for intersection or NULL if
    // none found
    /**
     * Returns the first entity whose circle interior the segment enters, excluding the ignored identity.
     *
     * @param <T> the entity type
     * @param <CT> the collection type
     * @param entities the candidate entities
     * @param theOneToIgnore the identity to exclude
     * @param vectorA the segment start
     * @param vectorB the segment end
     * @return the closest hit or null
     */
    public static <T extends BaseGameEntity, CT extends
            List<T>> T getClosestEntityLineSegmentIntersection(
            final CT entities, String theOneToIgnore, Vector2 vectorA, Vector2 vectorB) {
        return getClosestEntityLineSegmentIntersection(entities, theOneToIgnore, vectorA, vectorB,
                MathUtility.MAX_FLOAT);
    }

    /**
     * Returns the first interior hit among entities whose centers are within the supplied range.
     *
     * @param entities       the list of entities
     * @param theOneToIgnore the one to ignore
     * @param vectorA        the vector A
     * @param vectorB        the vector B
     * @param range          the range
     * @param <T>            the T class
     * @param <CT>           the CT class
     * @return the closest intersected entity, or null
     * @throws IllegalArgumentException if the range is negative or nonfinite
     */
    public static <T extends BaseGameEntity, CT extends List<T>> T getClosestEntityLineSegmentIntersection(
            final CT entities, String theOneToIgnore, Vector2 vectorA, Vector2 vectorB, float range) {
        if (!Float.isFinite(range) || range < 0) {
            throw new IllegalArgumentException("Invalid range");
        }
        double rangeSquared = (double) range * range;
        T closestEntity = null;
        double closestDistance = Double.POSITIVE_INFINITY;
        for (var entity : entities) {
            var position = entity.getPosition();
            double dx = (double) position.x - vectorA.x;
            double dy = (double) position.y - vectorA.y;
            if (Objects.equals(entity.getId(), theOneToIgnore) || dx * dx + dy * dy > rangeSquared) {
                continue;
            }
            double distance = firstInteriorHit(vectorA, vectorB, position, entity.getBoundingRadius());
            if (distance >= 0 && distance < closestDistance) {
                closestDistance = distance;
                closestEntity = entity;
            }
        }
        return closestEntity;
    }

    private static double firstInteriorHit(Vector2 origin, Vector2 end, Vector2 center, float radius) {
        if (!(radius > 0) || !Float.isFinite(radius)) {
            return -1;
        }
        double offsetX = (double) center.x - origin.x;
        double offsetY = (double) center.y - origin.y;
        double radiusSquared = (double) radius * radius;
        if (offsetX * offsetX + offsetY * offsetY < radiusSquared) {
            return 0;
        }
        double dx = (double) end.x - origin.x;
        double dy = (double) end.y - origin.y;
        double length = Math.hypot(dx, dy);
        if (!(length > 0) || !Double.isFinite(length)) {
            return -1;
        }
        double directionX = dx / length;
        double directionY = dy / length;
        double perpendicular = offsetX * directionY - offsetY * directionX;
        double discriminant = radiusSquared - perpendicular * perpendicular;
        if (!(discriminant > 0)) {
            return -1;
        }
        double projection = offsetX * directionX + offsetY * directionY;
        double halfChord = Math.sqrt(discriminant);
        double near = projection - halfChord;
        double far = projection + halfChord;
        return far > 0 && near < length ? Math.max(0, near) : -1;
    }
}
