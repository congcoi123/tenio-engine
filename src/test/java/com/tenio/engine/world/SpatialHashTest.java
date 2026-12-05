package com.tenio.engine.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Random;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class SpatialHashTest {

  @Test
  void findsBoundariesAndNegativeCellsAfterSwapRemovalAndMovement() {
    var index = new SpatialHash(10);
    var first = state(1, -5, -5);
    var second = state(2, -6, -6);
    var third = state(3, -9, -9);
    index.put(first);
    index.put(second);
    index.put(third);
    assertEquals(second, index.remove(2));
    index.put(third.at(3, 1));
    assertEquals(2, index.size());
    assertNull(index.remove(2));
    assertEquals(1, index.query(-2, -1, 5).size());
    assertEquals(first, index.query(-2, -1, 5).getFirst());
    assertEquals(third.at(3, 1), index.query(3, 1, 0).getFirst());
    assertThrows(IllegalArgumentException.class, () -> index.query(0, 0, Float.NaN));
  }

  @Test
  void matchesBruteForceAcrossSeededMovesAndBothQueryPaths() {
    var index = new SpatialHash(16);
    var expected = new HashMap<Long, WorldEntity>();
    var random = new Random(217);
    for (int i = 0; i < 2500; i++) {
      long id = 1 + random.nextInt(300);
      if (random.nextInt(5) == 0) {
        assertEquals(expected.remove(id), index.remove(id));
      } else {
        var entity = state(id, coordinate(random), coordinate(random));
        expected.put(id, entity);
        index.put(entity);
      }
      float x = coordinate(random);
      float y = coordinate(random);
      float radius = i % 2 == 0 ? 20 : 1000;
      var matches = expected.values().stream().filter(entity -> {
        double dx = (double) entity.x() - x;
        double dy = (double) entity.y() - y;
        return dx * dx + dy * dy <= (double) radius * radius;
      }).collect(Collectors.toSet());
      var found = index.query(x, y, radius);
      assertEquals(matches.size(), found.size());
      assertEquals(matches, new HashSet<>(found));
    }
    assertEquals(expected.size(), index.query(0, 0, Float.MAX_VALUE).size());
  }

  private static float coordinate(Random random) {
    return random.nextFloat(-600, 600);
  }

  static WorldEntity state(long id, float x, float y) {
    return new WorldEntity(id, 1, x, y, 0, 0, 0);
  }
}
