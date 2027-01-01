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

import com.tenio.engine.physic2d.math.Vector2;

/**
 * A base class defining an entity that moves. The entity has a local coordinate
 * system <b>root(0, 0)</b> and members for defining its mass and velocity.
 */
public abstract class MoveableEntity extends BaseGameEntity {

    /** Angular tolerance, in radians, for facing a destination. */
    private static final double FACING_TOLERANCE = 0.00001;
    /** Full rotation in degrees. */
    private static final int COMPLETE_ROTATION = 360;

    private final Vector2 velocity;
    private final Vector2 heading;
    private final Vector2 side;
    // for entity's mass
    private final float mass;
    // vector for velocity
    private float velocityX;
    private float velocityY;
    // a normalized vector pointing in the direction the entity is heading
    private float headingX;
    private float headingY;
    // a vector perpendicular to the heading vector
    private float sideX;
    private float sideY;
    // the maximum speed this entity may travel at
    private float maxSpeed;
    // the maximum force this entity can produce to power itself
    // (think rockets and thrust)
    private float maxForce;
    // the maximum rate (radians per second) this vehicle can rotate
    private float maxTurnRate;
    // current rotation
    private float rotation;

    /**
     * Constructor.
     *
     * @param position    the current position
     * @param radius      the radius
     * @param velocity    the velocity
     * @param maxSpeed    the max speed
     * @param heading     the heading vector
     * @param mass        the mass
     * @param scale       the scale value
     * @param maxTurnRate the max turn rate
     * @param maxForce    the max force
     */
    public MoveableEntity(Vector2 position, float radius, Vector2 velocity, float maxSpeed,
                        Vector2 heading, float mass,
                        Vector2 scale, float maxTurnRate, float maxForce) {
        super(0, position.x, position.y, radius);
        this.velocity = Vector2.newInstance();
        this.heading = Vector2.newInstance();
        this.side = Vector2.newInstance();

        setVelocity(velocity);
        setScale(scale);
        setHeading(heading);
        if (!Float.isFinite(mass) || mass <= 0) {
            throw new IllegalArgumentException("Mass must be finite and positive");
        }
        this.mass = mass;
        setMaxSpeed(maxSpeed);
        setMaxTurnRate(maxTurnRate);
        setMaxForce(maxForce);
    }

    /**
     * Returns horizontal velocity in coordinates per simulation second.
     *
     * @return the horizontal velocity
     */
    public float getVelocityX() {
        return velocityX;
    }

    /**
     * Returns vertical velocity in coordinates per simulation second.
     *
     * @return the vertical velocity
     */
    public float getVelocityY() {
        return velocityY;
    }

    /**
     * Provides a reused copy of the velocity components, overwritten on the next call.
     *
     * @return the borrowed velocity vector
     */
    public Vector2 getVelocity() {
        return velocity.set(velocityX, velocityY);
    }

    /**
     * Copies finite velocity components without retaining the caller's vector.
     *
     * @param velocity the velocity to copy
     */
    public void setVelocity(Vector2 velocity) {
        setVelocity(velocity.x, velocity.y);
    }

    /**
     * Sets both finite velocity components; does not automatically cap speed.
     *
     * @param x the horizontal velocity
     * @param y the vertical velocity
     */
    public void setVelocity(float x, float y) {
        if (!Float.isFinite(x) || !Float.isFinite(y)) {
            throw new IllegalArgumentException("Velocity must be finite");
        }
        velocityX = x;
        velocityY = y;
    }

    /**
     * Returns the horizontal component of the unit heading.
     *
     * @return the horizontal direction
     */
    public float getHeadingX() {
        return headingX;
    }

    /**
     * Returns the vertical component of the unit heading.
     *
     * @return the vertical direction
     */
    public float getHeadingY() {
        return headingY;
    }

    /**
     * Provides a reused copy of the unit heading, overwritten on the next call.
     *
     * @return the borrowed heading vector
     */
    public Vector2 getHeading() {
        return heading.set(headingX, headingY);
    }

    /**
     * Normalizes the finite nonzero heading and updates the perpendicular direction and rotation.
     *
     * @param heading the desired direction
     */
    public void setHeading(Vector2 heading) {
        setHeading(heading.x, heading.y);
    }

    /**
     * First checks that the given heading is not a vector of zero length. If the
     * new heading is valid this function sets the entity's heading and side vectors
     * accordingly
     *
     * @param x the new heading in X
     * @param y the new heading in Y
     */
    public void setHeading(float x, float y) {
        double magnitude = Math.hypot(x, y);
        if (!(magnitude > 0) || !Double.isFinite(magnitude)) {
            throw new IllegalArgumentException("Heading must be finite and nonzero");
        }
        headingX = (float) (x / magnitude);
        headingY = (float) (y / magnitude);
        sideX = -headingY;
        sideY = headingX;
        long degrees = Math.round(Math.toDegrees(Math.atan2(headingY, headingX)));
        rotation = Math.floorMod(degrees, COMPLETE_ROTATION);
    }

    /**
     * Returns the horizontal component of the perpendicular unit direction.
     *
     * @return the horizontal side component
     */
    public float getSideX() {
        return sideX;
    }

    /**
     * Returns the vertical component of the perpendicular unit direction.
     *
     * @return the vertical side component
     */
    public float getSideY() {
        return sideY;
    }

    /**
     * Provides a reused copy of the perpendicular unit direction, overwritten on the next call.
     *
     * @return the borrowed side vector
     */
    public Vector2 getSide() {
        return side.set(sideX, sideY);
    }

    /**
     * Returns the heading angle rounded to whole degrees in [0, 360).
     *
     * @return the rotation in degrees
     */
    public float getRotation() {
        return rotation;
    }

    /**
     * Returns the positive entity mass used by steering calculations.
     *
     * @return the mass
     */
    public float getMass() {
        return mass;
    }

    /**
     * Returns the configured speed limit used by steering calculations.
     *
     * @return the nonnegative speed limit
     */
    public float getMaxSpeed() {
        return maxSpeed;
    }

    /**
     * Configures a finite nonnegative speed limit without modifying current velocity.
     *
     * @param maxSpeed the speed limit
     */
    public void setMaxSpeed(float maxSpeed) {
        requireNonnegativeFinite(maxSpeed, "maxSpeed");
        this.maxSpeed = maxSpeed;
    }

    /**
     * Returns the configured maximum steering force.
     *
     * @return the nonnegative force limit
     */
    public float getMaxForce() {
        return maxForce;
    }

    /**
     * Configures a finite nonnegative steering force limit.
     *
     * @param maxForce the force limit
     */
    public void setMaxForce(float maxForce) {
        requireNonnegativeFinite(maxForce, "maxForce");
        this.maxForce = maxForce;
    }

    /**
     * Checks whether the current velocity magnitude reaches or exceeds the configured speed limit.
     *
     * @return whether the current speed reaches the limit
     */
    public boolean isSpeedMaxedOut() {
        return Math.hypot(velocityX, velocityY) >= maxSpeed;
    }

    /**
     * Computes velocity magnitude using overflow-resistant intermediate arithmetic.
     *
     * @return the current speed
     */
    public float getSpeed() {
        return (float) Math.hypot(velocityX, velocityY);
    }

    /**
     * Computes squared velocity magnitude for distance-style comparisons without a square root.
     *
     * @return the squared speed, which may exceed the finite float range
     */
    public float getSpeedSqr() {
        return (float) ((double) velocityX * velocityX + (double) velocityY * velocityY);
    }

    /**
     * Returns the upper bound on heading rotation per simulation second.
     *
     * @return the maximum turn rate in radians per second
     */
    public float getMaxTurnRate() {
        return maxTurnRate;
    }

    /**
     * Configures the finite nonnegative angular rate for heading changes.
     *
     * @param maxTurnRate the maximum radians per simulation second
     */
    public void setMaxTurnRate(float maxTurnRate) {
        requireNonnegativeFinite(maxTurnRate, "maxTurnRate");
        this.maxTurnRate = maxTurnRate;
    }

    /**
     * Given a target position, this method rotates the entity's heading and side
     * vectors by an amount not greater than m_dMaxTurnRate until it directly faces
     * the target.
     *
     * @param target the new target vector
     * @return <b>true</b> when the heading is facing in the desired direction
     */
    public boolean isRotatedHeadingToFacePosition(Vector2 target) {
        return isRotatedHeadingToFacePosition(target, 1);
    }

    /**
     * Rotates toward a target using a bounded angular speed and explicit simulation delta.
     *
     * @param target desired position
     * @param deltaSeconds elapsed simulation time, in seconds
     * @return whether the entity is facing the target after this operation
     * @since 1.1.0
     */
    public boolean isRotatedHeadingToFacePosition(Vector2 target, float deltaSeconds) {
        requireNonnegativeFinite(deltaSeconds, "deltaSeconds");
        double dx = (double) target.x - getPositionX();
        double dy = (double) target.y - getPositionY();
        double length = Math.hypot(dx, dy);
        if (!Double.isFinite(length)) {
            throw new IllegalArgumentException("Target must be finite");
        }
        if (length == 0) {
            return true;
        }
        double signedAngle = Math.atan2(headingX * (dy / length) - headingY * (dx / length),
                headingX * (dx / length) + headingY * (dy / length));
        if (Math.abs(signedAngle) <= FACING_TOLERANCE) {
            return true;
        }
        double radians = Math.copySign(Math.min(Math.abs(signedAngle),
                (double) maxTurnRate * deltaSeconds), signedAngle);
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        float newVelocityX = (float) (velocityX * cos - velocityY * sin);
        float newVelocityY = (float) (velocityX * sin + velocityY * cos);
        if (!Float.isFinite(newVelocityX) || !Float.isFinite(newVelocityY)) {
            throw new IllegalArgumentException("Rotated velocity exceeds float range");
        }
        setHeading((float) (headingX * cos - headingY * sin),
                (float) (headingX * sin + headingY * cos));
        setVelocity(newVelocityX, newVelocityY);
        return Math.abs(signedAngle - radians) <= FACING_TOLERANCE;
    }

    private static void requireNonnegativeFinite(float value, String name) {
        if (!Float.isFinite(value) || value < 0) {
            throw new IllegalArgumentException(name + " must be finite and nonnegative");
        }
    }
}
