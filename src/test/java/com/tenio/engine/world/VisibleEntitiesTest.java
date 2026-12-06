package com.tenio.engine.world;

import static com.tenio.engine.world.SpatialHashTest.state;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

class VisibleEntitiesTest {

  @Test
  void growsWithCollidingKeysAndReleasesReferencesOnReuse() {
    var table = new VisibleEntities();
    for (int i = 0; i < 500; i++) {
      table.add(state(1L + (i * 1024L), i, -i));
    }
    for (int i = 0; i < 500; i++) {
      assertSame(table.at(i), table.get(1L + (i * 1024L)));
    }
    table.add(state(1, -3, 5));
    assertEquals(500, table.size());
    assertEquals(-3, table.get(1).x());
    assertNull(table.get(2));
    table.clear();
    assertNull(table.get(1));
    assertNull(table.at(499));
    assertEquals(0, table.size());
    table.add(state(2, 0, 0));
    assertEquals(2, table.at(0).id());
  }
}
