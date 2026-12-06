package com.tenio.engine.world;

import static com.tenio.engine.world.SpatialHashTest.state;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class WorldFrameTest {

  @Test
  void copiesFrameCollectionsAndRejectsImpossibleRevisionChains() {
    var stream = UUID.randomUUID();
    var source = new ArrayList<>(List.of(state(1, 0, 0)));
    var snapshot = new WorldFrame(stream, 1, 0, 1, 0, source, List.of());
    source.clear();
    assertEquals(1, snapshot.upserts().size());
    assertThrows(UnsupportedOperationException.class, () -> snapshot.upserts().clear());
    assertThrows(IllegalArgumentException.class,
        () -> new WorldFrame(stream, 4, 2, 1, 0, source, List.of()));
    assertThrows(IllegalArgumentException.class,
        () -> new WorldFrame(stream, 1, 0, 1, 0, source, List.of(1L)));
  }

  @Test
  void rejectsRegressingMetadataAndAllowsNewSnapshotToReplaceState() {
    var stream = UUID.randomUUID();
    var replica = new WorldReplica(stream);
    var first = new WorldFrame(stream, 1, 0, 5, 2, List.of(state(1, 0, 0)), List.of());
    assertEquals(WorldReplica.ApplyResult.APPLIED, replica.apply(first));
    var badTick = new WorldFrame(stream, 2, 1, 4, 2, List.of(state(2, 0, 0)), List.of(1L));
    assertEquals(WorldReplica.ApplyResult.NEEDS_SNAPSHOT, replica.apply(badTick));
    var badSequence = new WorldFrame(stream, 2, 1, 6, 1, List.of(), List.of(1L));
    assertEquals(WorldReplica.ApplyResult.NEEDS_SNAPSHOT, replica.apply(badSequence));
    assertEquals(1, replica.revision());
    assertEquals(List.of(state(1, 0, 0)), List.copyOf(replica.snapshot().values()));
    var replacement = new WorldFrame(stream, 5, 0, 7, 3,
        List.of(state(2, 0, 0)), List.of());
    assertEquals(WorldReplica.ApplyResult.APPLIED, replica.apply(replacement));
    assertEquals(List.of(state(2, 0, 0)), List.copyOf(replica.snapshot().values()));
  }
}
