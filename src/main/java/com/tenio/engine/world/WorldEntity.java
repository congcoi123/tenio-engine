/*
The MIT License

Copyright (c) 2016-2026 kong <congcoi123@gmail.com>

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

package com.tenio.engine.world;

import com.tenio.engine.physic2d.common.BaseGameEntity;

/**
 * Immutable replicated state of an entity. Keep the ID stable for its lifetime.
 *
 * @param id          positive application-assigned ID
 * @param type        application-defined entity type
 * @param x           horizontal position
 * @param y           vertical position
 * @param velocityX   horizontal units per second
 * @param velocityY   vertical units per second
 * @param dataVersion application revision for separately encoded game properties
 */
public record WorldEntity(long id, int type, float x, float y, float velocityX,
                          float velocityY, long dataVersion) {

    /**
     * Constructs entity state with finite position and velocity.
     *
     * @param id          positive application-assigned ID
     * @param type        application-defined entity type
     * @param x           horizontal position
     * @param y           vertical position
     * @param velocityX   horizontal units per second
     * @param velocityY   vertical units per second
     * @param dataVersion application revision for separately encoded game properties
     * @throws IllegalArgumentException if the ID or fields are invalid
     */
    public WorldEntity {
        if (id <= 0 || dataVersion < 0 || !Float.isFinite(x) || !Float.isFinite(y)
                || !Float.isFinite(velocityX) || !Float.isFinite(velocityY)) {
            throw new IllegalArgumentException("Invalid world entity state");
        }
    }

    /**
     * Returns this state relocated without changing its velocity or game properties.
     *
     * @param newX horizontal destination
     * @param newY vertical destination
     * @return relocated state
     */
    public WorldEntity at(float newX, float newY) {
        return new WorldEntity(id, type, newX, newY, velocityX, velocityY, dataVersion);
    }

    /**
     * Copies the position from a TenIO physics entity on the simulation thread.
     *
     * @param entity authoritative physics entity
     * @return relocated state
     */
    public WorldEntity at(BaseGameEntity entity) {
        return at(entity.getPositionX(), entity.getPositionY());
    }

    /**
     * Interpolates position toward a later sample for remote rendering.
     * The returned state retains the first sample's non-position fields.
     *
     * @param later    next sample of the same entity
     * @param fraction interpolation factor in [0, 1]
     * @return immutable state at the interpolated position
     */
    public WorldEntity interpolatePosition(WorldEntity later, float fraction) {
        if (id != later.id || !(fraction >= 0 && fraction <= 1)) {
            throw new IllegalArgumentException("Invalid interpolation sample or fraction");
        }
        return at((float) (x + ((double) later.x - x) * fraction),
                (float) (y + ((double) later.y - y) * fraction));
    }
}
