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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tenio.engine.physic2d.common.BaseGameEntity;
import com.tenio.engine.physic2d.graphic.Paint;
import com.tenio.engine.physic2d.math.Vector2;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import org.junit.jupiter.api.Test;

/** Verifies grid membership, neighbor queries, relocation and debug bounds rendering. */
class CellSpacePartitionTest {

  @Test
  void testAddEntity() {
    CellSpacePartition<BaseGameEntity> cellSpacePartition =
        new CellSpacePartition<BaseGameEntity>(10.0f, 10.0f, 1, 1, 3);
    BaseGameEntity baseGameEntity = mock(BaseGameEntity.class);
    when(baseGameEntity.getPosition()).thenReturn(Vector2.newInstance());
    cellSpacePartition.addEntity(baseGameEntity);
    verify(baseGameEntity).getPosition();
  }

  @Test
  void testUpdateEntity() {
    CellSpacePartition<BaseGameEntity> cellSpacePartition =
        new CellSpacePartition<BaseGameEntity>(10.0f, 10.0f, 1, 1, 3);
    BaseGameEntity baseGameEntity = mock(BaseGameEntity.class);
    when(baseGameEntity.getPosition()).thenReturn(Vector2.newInstance());
    cellSpacePartition.updateEntity(baseGameEntity, Vector2.newInstance());
    verify(baseGameEntity).getPosition();
  }

  @Test
  void testUpdateEntity2() {
    assertThrows(
        IllegalArgumentException.class,
        () -> new CellSpacePartition<BaseGameEntity>(10.0f, 10.0f, 0, 1, 3));
  }

  @Test
  void testUpdateEntity3() {
    CellSpacePartition<BaseGameEntity> cellSpacePartition =
        new CellSpacePartition<BaseGameEntity>(10.0f, 10.0f, 4, 1, 3);
    Vector2 newInstanceResult = Vector2.newInstance();
    newInstanceResult.add(10.0f, 10.0f);
    BaseGameEntity baseGameEntity = mock(BaseGameEntity.class);
    when(baseGameEntity.getPosition()).thenReturn(newInstanceResult);
    cellSpacePartition.updateEntity(baseGameEntity, Vector2.newInstance());
    verify(baseGameEntity).getPosition();
  }

  @Test
  void testCalculateNeighbors() {
    CellSpacePartition<BaseGameEntity> cellSpacePartition =
        new CellSpacePartition<BaseGameEntity>(10.0f, 10.0f, 1, 1, 3);
    cellSpacePartition.calculateNeighbors(Vector2.newInstance(), 10.0f);
    assertNull(cellSpacePartition.getFrontOfNeighbor());
  }

  @Test
  void testCalculateNeighbors2() {
    CellSpacePartition<BaseGameEntity> cellSpacePartition =
        new CellSpacePartition<BaseGameEntity>(10.0f, 10.0f, 1, 1, 3);
    assertThrows(
        IllegalArgumentException.class,
        () -> cellSpacePartition.calculateNeighbors(Vector2.newInstance(), -10.0f));
  }

  @Test
  void testCalculateNeighbors3() {
    assertThrows(
        IllegalArgumentException.class,
        () -> new CellSpacePartition<BaseGameEntity>(10.0f, 0.0f, 1, 1, 3));
  }

  @Test
  void testCalculateNeighbors4() {
    assertThrows(
        IllegalArgumentException.class,
        () -> new CellSpacePartition<BaseGameEntity>(10.0f, Float.NaN, 1, 1, 3));
  }

  @Test
  void testCalculateNeighbors5() {
    assertThrows(
        IllegalArgumentException.class,
        () -> new CellSpacePartition<BaseGameEntity>(0.0f, Float.NaN, 1, 1, 3));
  }

  @Test
  void testGetFrontOfNeighbor() {
    CellSpacePartition<BaseGameEntity> cellSpacePartition =
        new CellSpacePartition<BaseGameEntity>(10.0f, 10.0f, 1, 1, 3);
    assertNull(cellSpacePartition.getFrontOfNeighbor());
    assertNull(cellSpacePartition.getNextOfNeighbor());
  }

  @Test
  void testGetNextOfNeighbor() {
    assertNull((new CellSpacePartition<BaseGameEntity>(10.0f, 10.0f, 1, 1, 3)).getNextOfNeighbor());
  }

  @Test
  void testIsEndOfNeighbors() {
    assertTrue((new CellSpacePartition<BaseGameEntity>(10.0f, 10.0f, 1, 1, 3)).isEndOfNeighbors());
  }

  @Test
  void testClearCells() {
    var partition = new CellSpacePartition<BaseGameEntity>(10f, 10f, 2, 2, 3);
    var first = mock(BaseGameEntity.class);
    var second = mock(BaseGameEntity.class);
    var origin = Vector2.valueOf(1f, 1f);
    var opposite = Vector2.valueOf(9f, 9f);
    when(first.getPosition()).thenReturn(origin);
    when(second.getPosition()).thenReturn(opposite);
    partition.addEntity(first);
    partition.addEntity(second);
    partition.calculateNeighbors(origin, 2f);
    assertSame(first, partition.getFrontOfNeighbor());
    partition.calculateNeighbors(opposite, 2f);
    assertSame(second, partition.getFrontOfNeighbor());
    partition.clearCells();
    partition.calculateNeighbors(origin, 20f);
    assertNull(partition.getFrontOfNeighbor());
    assertTrue(partition.isEndOfNeighbors());
    partition.addEntity(second);
    partition.calculateNeighbors(opposite, 2f);
    assertSame(second, partition.getFrontOfNeighbor());
  }

  @Test
  void testRender() {
    assertThrows(
        IllegalArgumentException.class,
        () -> new CellSpacePartition<BaseGameEntity>(10.0f, 10.0f, 0, 1, 3));
  }

  @Test
  void testConstructor() {
    assertNull(
        (new CellSpacePartition<BaseGameEntity>(10.0f, 10.0f, 1, 1, 3)).getFrontOfNeighbor());
  }

  @Test
  void testCalculateNeighborsWithEntityInRange() {
    CellSpacePartition<BaseGameEntity> csp = new CellSpacePartition<>(100.0f, 100.0f, 1, 1, 3);
    BaseGameEntity entity = mock(BaseGameEntity.class);
    var pos = Vector2.newInstance();
    pos.set(5.0f, 5.0f);
    when(entity.getPosition()).thenReturn(pos);
    csp.addEntity(entity);
    csp.calculateNeighbors(pos, 50.0f);
    assertNotNull(csp.getFrontOfNeighbor());
    assertNull(csp.getNextOfNeighbor());
    assertTrue(csp.isEndOfNeighbors());
  }

  @Test
  void testGetNextOfNeighborWithTwoInRangeAndOneOut() {
    CellSpacePartition<BaseGameEntity> csp = new CellSpacePartition<>(100.0f, 100.0f, 1, 1, 3);

    BaseGameEntity e1 = mock(BaseGameEntity.class);
    var p1 = Vector2.newInstance();
    p1.set(5.0f, 5.0f);
    when(e1.getPosition()).thenReturn(p1);

    BaseGameEntity e2 = mock(BaseGameEntity.class);
    var p2 = Vector2.newInstance();
    p2.set(3.0f, 3.0f);
    when(e2.getPosition()).thenReturn(p2);

    BaseGameEntity e3 = mock(BaseGameEntity.class);
    var p3 = Vector2.newInstance();
    p3.set(80.0f, 80.0f);
    when(e3.getPosition()).thenReturn(p3);

    csp.addEntity(e1);
    csp.addEntity(e2);
    csp.addEntity(e3);

    var target = Vector2.newInstance();
    target.set(5.0f, 5.0f);
    csp.calculateNeighbors(target, 10.0f);

    assertNotNull(csp.getFrontOfNeighbor());
    assertFalse(csp.isEndOfNeighbors());
    assertNotNull(csp.getNextOfNeighbor());
    assertTrue(csp.isEndOfNeighbors());
  }

  @Test
  void testRenderWithRealPaint() {
    CellSpacePartition<BaseGameEntity> csp = new CellSpacePartition<>(100.0f, 100.0f, 1, 1, 3);
    Paint paint = Paint.getInstance();
    Graphics2D g = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB).createGraphics();
    paint.startDrawing(g);
    assertDoesNotThrow(() -> csp.render(paint));
  }

  @Test
  void findsOutsideEntitiesInEdgeCellsAndInvalidatesPreviouslyReadNeighbors() {
    var partition = new CellSpacePartition<BaseGameEntity>(10, 10, 2, 2, 2);
    var first = mock(BaseGameEntity.class);
    var second = mock(BaseGameEntity.class);
    when(first.getPosition()).thenReturn(Vector2.valueOf(-4, 5));
    when(second.getPosition()).thenReturn(Vector2.valueOf(-4.5f, 5));
    partition.addEntity(first);
    partition.addEntity(second);

    var query = Vector2.valueOf(-4, 5);
    partition.calculateNeighbors(query, 1);
    assertSame(first, partition.getFrontOfNeighbor());
    partition.calculateNeighbors(query, 1);
    assertNull(partition.getNextOfNeighbor());

    assertSame(first, partition.getFrontOfNeighbor());
    partition.clearCells();
    assertNull(partition.getNextOfNeighbor());
    assertNull(partition.getFrontOfNeighbor());
  }

}
