package com.tenio.engine.world;

import java.util.Objects;
import java.util.UUID;

/** Interface for an application-authorized portal between two distinct zones. */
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
   * Carries the destination selected by server-side portal rules.
   *
   * @param entityId positive entity ID
   * @param source source zone ID
   * @param destination destination zone ID
   * @param x horizontal arrival coordinate
   * @param y vertical arrival coordinate
   * @param ownership token of the source entity's current ownership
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

  /** Transfer attempt results. */
  enum Result {
    /** The destination received the entity and the source released it. */
    TRANSFERRED,
    /** Another simulation or transfer holds an affected zone. */
    BUSY,
    /** An affected zone is missing or closed. */
    ZONE_UNAVAILABLE,
    /** The source does not own this entity. */
    ENTITY_ABSENT,
    /** The entity ID is live but the request belongs to a previous ownership. */
    STALE_REQUEST,
    /** The destination is full or already owns this ID. */
    DESTINATION_REJECTED
  }
}
