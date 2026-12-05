package com.tenio.engine.world;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Immutable replication frame for one observer. An upsert replaces the whole replicated entity.
 *
 * @param stream unique observer session, including after reconnects and zone changes
 * @param revision positive frame revision
 * @param baseRevision required predecessor, or zero for a full snapshot
 * @param tick authoritative simulation tick used to build the frame
 * @param inputSequence highest input sequence incorporated by this observer's simulation
 * @param upserts newly visible or changed entities
 * @param removals IDs no longer visible
 */
public record WorldFrame(UUID stream, long revision, long baseRevision, long tick,
                         long inputSequence, List<WorldEntity> upserts, List<Long> removals) {

  /**
   * Validates metadata and defensively copies frame contents.
   *
   * @param stream unique observer session
   * @param revision positive frame revision
   * @param baseRevision required predecessor, or zero for a full snapshot
   * @param tick authoritative simulation tick
   * @param inputSequence highest input sequence incorporated by simulation
   * @param upserts newly visible or changed entities
   * @param removals IDs no longer visible
   * @throws IllegalArgumentException if metadata or snapshot shape is invalid
   */
  public WorldFrame {
    Objects.requireNonNull(stream, "stream");
    if (revision <= 0 || baseRevision < 0
        || (baseRevision != 0 && baseRevision != revision - 1) || tick < 0
        || inputSequence < 0 || (baseRevision == 0 && !removals.isEmpty())) {
      throw new IllegalArgumentException("Invalid frame metadata");
    }
    upserts = List.copyOf(upserts);
    removals = List.copyOf(removals);
  }

  /**
   * Checks whether a frame can initialize a replica without an earlier frame.
   *
   * @return true for a full snapshot
   */
  public boolean isSnapshot() {
    return baseRevision == 0;
  }
}
