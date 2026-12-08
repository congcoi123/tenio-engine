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

import java.util.Objects;
import java.util.UUID;

/**
 * Interface for an application-authorized portal between two distinct zones.
 */
@FunctionalInterface
public interface ZoneTransfer {

    /**
     * Attempts to move authoritative ownership. Transient contention must be safe to retry.
     *
     * @param request authorized transfer request
     * @return result of this attempt
     */
    Result tryTransfer(Request request);

    /**
     * Transfer attempt results.
     */
    enum Result {
        /**
         * The destination received the entity and the source released it.
         */
        TRANSFERRED,
        /**
         * Another simulation or transfer holds an affected zone.
         */
        BUSY,
        /**
         * An affected zone is missing or closed.
         */
        ZONE_UNAVAILABLE,
        /**
         * The source does not own this entity.
         */
        ENTITY_ABSENT,
        /**
         * The entity ID is live but the request belongs to a previous ownership.
         */
        STALE_REQUEST,
        /**
         * The destination is full or already owns this ID.
         */
        DESTINATION_REJECTED
    }

    /**
     * Carries the destination selected by server-side portal rules.
     *
     * @param entityId    positive entity ID
     * @param source      source zone ID
     * @param destination destination zone ID
     * @param x           horizontal arrival coordinate
     * @param y           vertical arrival coordinate
     * @param ownership   token of the source entity's current ownership
     */
    record Request(long entityId, String source, String destination, float x, float y,
                   UUID ownership) {

        /**
         * Validates distinct zones and finite arrival coordinates.
         *
         * @throws IllegalArgumentException if the request has invalid fields
         */
        public Request {
            Objects.requireNonNull(source, "source");
            Objects.requireNonNull(destination, "destination");
            Objects.requireNonNull(ownership, "ownership");
            if (entityId <= 0 || !Float.isFinite(x) || !Float.isFinite(y)
                    || source.isBlank() || destination.isBlank() || source.equals(destination)) {
                throw new IllegalArgumentException("Invalid portal request");
            }
        }
    }
}
