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

import com.tenio.engine.fsm.entity.AbstractEntity;
import com.tenio.engine.physic2d.math.Vector2;

/**
 * The base game entity class, it aims for creating movable objects.
 */
public abstract class BaseGameEntity extends AbstractEntity {

    /** Entity type used before the application assigns a game-specific type. */
    public static final int DEFAULT_ENTITY_TYPE = -1;
    /**
     * Using this vector for temporary calculation, so the change of this vector
     * does not affect to current instance.
     */
    private final Vector2 position;
    /**
     * Using this vector for temporary calculation, so the change of this vector
     * does not affect to current instance.
     */
    private final Vector2 scale;
    /**
     * Every entity has a type associated with it (health, troll, ammo, etc.).
     */
    private int type;
    /**
     * This is a generic flag.
     */
    private boolean tag;
    // It's position in the environment
    private float positionX;
    private float positionY;
    // It's current scale rate
    private float scaleX;
    private float scaleY;
    /**
     * This object's bounding radius.
     */
    private float boundingRadius;
    private double unscaledBoundingRadius;

    /**
     * Creates an entity at the origin with unit scale and no bounding radius.
     */
    protected BaseGameEntity() {
        this.position = Vector2.newInstance();
        this.scale = Vector2.newInstance();
        boundingRadius = 0;
        positionX = 0;
        positionY = 0;
        scaleX = 1;
        scaleY = 1;
        type = DEFAULT_ENTITY_TYPE;
        tag = false;
    }

    /**
     * Creates an entity at the origin with unit scale and the given application type.
     *
     * @param type the application-specific classification
     */
    protected BaseGameEntity(int type) {
        this();
        this.type = type;
    }

    /**
     * Creates a positioned entity with unit scale and a finite nonnegative collision radius.
     *
     * @param type the application-specific classification
     * @param positionX the horizontal coordinate
     * @param positionY the vertical coordinate
     * @param radius the initial bounding radius
     */
    protected BaseGameEntity(int type, float positionX, float positionY, float radius) {
        this();
        this.type = type;
        setPosition(positionX, positionY);
        setBoundingRadius(radius);
    }

    /**
     * Returns the authoritative horizontal position.
     *
     * @return the horizontal coordinate
     */
    public float getPositionX() {
        return positionX;
    }

    /**
     * Returns the authoritative vertical position.
     *
     * @return the vertical coordinate
     */
    public float getPositionY() {
        return positionY;
    }

    /**
     * Provides a reused scratch copy of both position coordinates. The next call overwrites
     * the same vector; mutating it does not move the entity.
     *
     * @return the borrowed position vector
     */
    public Vector2 getPosition() {
        return position.set(positionX, positionY);
    }

    /**
     * Copies the supplied position coordinates into the entity; the vector itself is not retained.
     *
     * @param position the finite source coordinates
     */
    public void setPosition(Vector2 position) {
        setPosition(position.x, position.y);
    }

    /**
     * Moves the entity to finite coordinates on the simulation owner.
     *
     * @param x the horizontal coordinate
     * @param y the vertical coordinate
     */
    public void setPosition(float x, float y) {
        if (!Float.isFinite(x) || !Float.isFinite(y)) {
            throw new IllegalArgumentException("Position must be finite");
        }
        positionX = x;
        positionY = y;
    }

    /**
     * Returns the signed horizontal scale factor.
     *
     * @return the horizontal factor
     */
    public float getScaleX() {
        return scaleX;
    }

    /**
     * Returns the signed vertical scale factor.
     *
     * @return the vertical factor
     */
    public float getScaleY() {
        return scaleY;
    }

    /**
     * Provides a reused scratch copy of the signed scale factors, overwritten on the next call.
     *
     * @return the borrowed scale vector
     */
    public Vector2 getScale() {
        return scale.set(scaleX, scaleY);
    }

    /**
     * Copies finite scale factors and updates the enclosing circle using their largest magnitude.
     *
     * @param scale the scale factors
     */
    public void setScale(Vector2 scale) {
        setScale(scale.x, scale.y);
    }

    /**
     * Set the new scale value.
     *
     * @param value the new value
     */
    public void setScale(float value) {
        setScale(value, value);
    }

    /**
     * Set the new scale value.
     *
     * @param x in width
     * @param y in height
     */
    public void setScale(float x, float y) {
        if (!Float.isFinite(x) || !Float.isFinite(y)) {
            throw new IllegalArgumentException("Scale must be finite");
        }
        double scaled = unscaledBoundingRadius * Math.max(Math.abs(x), Math.abs(y));
        if (scaled > Float.MAX_VALUE) {
            throw new IllegalArgumentException("Scaled bounding radius exceeds float range");
        }
        boundingRadius = (float) scaled;
        scaleX = x;
        scaleY = y;
    }

    /**
     * Returns the current radius after applying scale magnitude.
     *
     * @return the enclosing circle radius
     */
    public float getBoundingRadius() {
        return boundingRadius;
    }

    /**
     * Sets the current bounding radius and uses it as the unscaled radius if the scale is zero.
     *
     * @param radius the bounding radius
     */
    public void setBoundingRadius(float radius) {
        if (!Float.isFinite(radius) || radius < 0) {
            throw new IllegalArgumentException("Radius must be finite and nonnegative");
        }
        boundingRadius = radius;
        float scaleFactor = Math.max(Math.abs(scaleX), Math.abs(scaleY));
        unscaledBoundingRadius = scaleFactor == 0 ? radius : (double) radius / scaleFactor;
    }

    /**
     * Reports whether a caller marked this entity during a neighborhood search.
     *
     * @return whether the flag is enabled
     */
    public boolean isTagged() {
        return tag;
    }

    /**
     * Sets the temporary neighborhood tag without changing identity or registry membership.
     *
     * @param enabled whether to mark the entity
     */
    public void enableTag(boolean enabled) {
        tag = enabled;
    }

    /**
     * Returns the application-specific classification.
     *
     * @return the entity type code
     */
    public int getType() {
        return type;
    }

    /**
     * Updates the application classification independently of identity.
     *
     * @param type the new type code
     */
    public void setType(int type) {
        this.type = type;
    }
}
