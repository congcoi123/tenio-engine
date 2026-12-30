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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tenio.engine.physic2d.graphic.Paint;
import com.tenio.engine.physic2d.math.Vector2;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Verifies waypoint creation, defensive path copying, traversal, looping and debug drawing. */
class PathTest {

  @Test
  void testConstructor() {
    Path actualPath = new Path();
    actualPath.enableLoop(true);
    assertNull(actualPath.getCurrentWayPoint());
  }

  @Test
  void testConstructor2() {
    Path actualPath = new Path(10, 10.0f, 10.0f, 10.0f, 10.0f, true);

    assertFalse(actualPath.isEndOfWayPoints());
    List<Vector2> wayPoints = actualPath.getWayPoints();
    assertEquals(10, wayPoints.size());
    Vector2 currentWayPoint = actualPath.getCurrentWayPoint();
    assertEquals(10.0f, currentWayPoint.y);
    assertFalse(currentWayPoint.isZero());
    assertFalse(wayPoints.get(7).isZero());
    assertFalse(wayPoints.get(2).isZero());
    assertFalse(wayPoints.get(1).isZero());
    assertFalse(wayPoints.get(8).isZero());
    assertFalse(wayPoints.get(9).isZero());
  }

  @Test
  void testConstructor3() {
    Path actualPath = new Path(0, 10.0f, 10.0f, 10.0f, 10.0f, true);

    assertTrue(actualPath.isEndOfWayPoints());
    assertTrue(actualPath.getWayPoints().isEmpty());
  }

  @Test
  void testConstructor4() {
    Path actualPath = new Path(10, 2.0f, 10.0f, 10.0f, 10.0f, true);

    assertFalse(actualPath.isEndOfWayPoints());
    List<Vector2> wayPoints = actualPath.getWayPoints();
    assertEquals(10, wayPoints.size());
    Vector2 currentWayPoint = actualPath.getCurrentWayPoint();
    assertEquals(10.0f, currentWayPoint.y);
    assertFalse(currentWayPoint.isZero());
    assertFalse(wayPoints.get(7).isZero());
    assertFalse(wayPoints.get(2).isZero());
    assertFalse(wayPoints.get(1).isZero());
    assertFalse(wayPoints.get(8).isZero());
    assertFalse(wayPoints.get(9).isZero());
  }

  @Test
  void testIsEndOfWayPoints() {
    assertFalse((new Path(10, 10.0f, 10.0f, 10.0f, 10.0f, true)).isEndOfWayPoints());
    assertTrue((new Path(0, 10.0f, 10.0f, 10.0f, 10.0f, true)).isEndOfWayPoints());
  }

  @Test
  void testSetToNextWayPoint() {
    var path = new Path();
    path.setWayPoints(List.of(Vector2.valueOf(2f, 3f), Vector2.valueOf(7f, 9f)));
    assertEquals(2f, path.getCurrentWayPoint().x);
    path.setToNextWayPoint();
    assertEquals(7f, path.getCurrentWayPoint().x);
    assertEquals(9f, path.getCurrentWayPoint().y);
    assertTrue(path.isEndOfWayPoints());
    path.setToNextWayPoint();
    assertEquals(7f, path.getCurrentWayPoint().x);
    path.enableLoop(true);
    path.setToNextWayPoint();
    assertEquals(2f, path.getCurrentWayPoint().x);
    assertEquals(3f, path.getCurrentWayPoint().y);
  }

  @Test
  void testSetToNextWayPoint2() {
    Path path = new Path(0, 10.0f, 10.0f, 10.0f, 10.0f, true);
    path.setToNextWayPoint();
    assertTrue(path.isEndOfWayPoints());
    assertTrue(path.getWayPoints().isEmpty());
  }

  @Test
  void testSetToNextWayPoint3() {
    Path path = new Path(1, 10.0f, 10.0f, 10.0f, 10.0f, true);
    path.setToNextWayPoint();
    assertTrue(path.isEndOfWayPoints());
    assertEquals(10.0f, path.getCurrentWayPoint().y);
  }

  @Test
  void testSetToNextWayPoint4() {
    Path path = new Path(1, 10.0f, 10.0f, 10.0f, 10.0f, false);
    path.setToNextWayPoint();
    assertTrue(path.isEndOfWayPoints());
    assertEquals(1, path.getWayPoints().size());
    assertEquals(10.0f, path.getCurrentWayPoint().y);
  }

  @Test
  void testCreateRandomPath() {
    Path path = new Path(10, 10.0f, 10.0f, 10.0f, 10.0f, true);
    List<Vector2> actualCreateRandomPathResult =
        path.createRandomPath(10, 10.0f, 10.0f, 10.0f, 10.0f);
    assertEquals(10, actualCreateRandomPathResult.size());
    Vector2 getResult = actualCreateRandomPathResult.get(0);
    Vector2 getResult1 = actualCreateRandomPathResult.get(1);
    Vector2 getResult2 = actualCreateRandomPathResult.get(2);
    Vector2 getResult3 = actualCreateRandomPathResult.get(3);
    Vector2 getResult4 = actualCreateRandomPathResult.get(4);
    Vector2 getResult5 = actualCreateRandomPathResult.get(5);
    Vector2 getResult6 = actualCreateRandomPathResult.get(7);
    Vector2 getResult7 = actualCreateRandomPathResult.get(8);
    Vector2 getResult8 = actualCreateRandomPathResult.get(9);
    float actualResultFloat = getResult5.y;
    // At angle pi, single-precision sine can produce a small offset from the centerline.
    assertEquals(10.0f, actualResultFloat, 0.00001f);
    assertFalse(actualCreateRandomPathResult.get(6).isZero());
    assertFalse(getResult5.isZero());
    assertFalse(getResult2.isZero());
    assertFalse(getResult4.isZero());
    assertFalse(getResult7.isZero());
    assertFalse(getResult6.isZero());
    assertFalse(getResult3.isZero());
    assertFalse(getResult1.isZero());
    assertFalse(getResult8.isZero());
    assertFalse(getResult.isZero());
    assertEquals(10.0f, getResult.y);
    assertNotSame(getResult, path.getCurrentWayPoint());
    assertTrue(getResult.isEqual(path.getCurrentWayPoint()));
    assertFalse(path.isEndOfWayPoints());
  }

  @Test
  void testCreateRandomPath2() {
    Path path = new Path(10, 10.0f, 10.0f, 10.0f, 10.0f, true);
    assertTrue(path.createRandomPath(0, 10.0f, 10.0f, 10.0f, 10.0f).isEmpty());
    assertTrue(path.isEndOfWayPoints());
  }

  @Test
  void testCreateRandomPath3() {
    Path path = new Path(10, 10.0f, 10.0f, 10.0f, 10.0f, true);
    List<Vector2> actualCreateRandomPathResult =
        path.createRandomPath(10, 2.0f, 10.0f, 10.0f, 10.0f);
    assertEquals(10, actualCreateRandomPathResult.size());
    assertFalse(actualCreateRandomPathResult.get(6).isZero());
    assertFalse(actualCreateRandomPathResult.get(5).isZero());
    assertFalse(actualCreateRandomPathResult.get(2).isZero());
    assertFalse(actualCreateRandomPathResult.get(4).isZero());
    assertFalse(actualCreateRandomPathResult.get(8).isZero());
    assertFalse(actualCreateRandomPathResult.get(7).isZero());
    assertFalse(actualCreateRandomPathResult.get(3).isZero());
    assertFalse(actualCreateRandomPathResult.get(1).isZero());
    assertFalse(actualCreateRandomPathResult.get(9).isZero());
    Vector2 getResult = actualCreateRandomPathResult.get(0);
    assertFalse(getResult.isZero());
    assertEquals(10.0f, getResult.y);
    assertNotSame(getResult, path.getCurrentWayPoint());
    assertTrue(getResult.isEqual(path.getCurrentWayPoint()));
    assertFalse(path.isEndOfWayPoints());
  }

  @Test
  void testSetPath() {
    Path path = new Path(10, 10.0f, 10.0f, 10.0f, 10.0f, true);
    Path path1 = new Path(10, 10.0f, 10.0f, 10.0f, 10.0f, true);

    path.setPath(path1);
    Vector2 expectedCurrentWayPoint = path1.getCurrentWayPoint();
    assertTrue(expectedCurrentWayPoint.isEqual(path.getCurrentWayPoint()));
    assertFalse(path.isEndOfWayPoints());
    List<Vector2> expectedWayPoints = path1.getWayPoints();
    assertEquals(expectedWayPoints.size(), path.getWayPoints().size());
    assertNotSame(expectedWayPoints, path.getWayPoints());
  }

  @Test
  void testClear() {
    Path path = new Path(10, 10.0f, 10.0f, 10.0f, 10.0f, true);
    path.clear();
    assertTrue(path.getWayPoints().isEmpty());
  }

  @Test
  void testRenderWithMultipleWaypointsDoesNotThrow() {
    Path path = new Path(3, 0.0f, 0.0f, 10.0f, 10.0f, false);
    Paint paint = Paint.getInstance();
    Graphics2D g = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB).createGraphics();
    paint.startDrawing(g);
    assertDoesNotThrow(() -> path.render(paint));
  }

  @Test
  void testRenderWithLoopedPathDoesNotThrow() {
    Path path = new Path(3, 0.0f, 0.0f, 10.0f, 10.0f, true);
    Paint paint = Paint.getInstance();
    Graphics2D g = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB).createGraphics();
    paint.startDrawing(g);
    assertDoesNotThrow(() -> path.render(paint));
  }

  @Test
  void testSetWayPoints() {
    Path path = new Path(10, 10.0f, 10.0f, 10.0f, 10.0f, true);

    ArrayList<Vector2> vector2List = new ArrayList<Vector2>();
    vector2List.add(Vector2.newInstance());
    path.setWayPoints(vector2List);
    Vector2 expectedCurrentWayPoint = vector2List.getFirst();
    assertTrue(expectedCurrentWayPoint.isEqual(path.getCurrentWayPoint()));
    assertTrue(path.isEndOfWayPoints());
    assertNotSame(vector2List, path.getWayPoints());
  }

  @Test
  void randomPathStaysInsideTranslatedAndDegenerateBounds() {
    var path = new Path();
    for (Vector2 point : path.createRandomPath(64, -120, 40, -110, 75)) {
      assertTrue(point.x >= -120 && point.x <= -110);
      assertTrue(point.y >= 40 && point.y <= 75);
    }
    for (Vector2 point : path.createRandomPath(8, -5, 20, -5, 20)) {
      assertEquals(-5f, point.x);
      assertEquals(20f, point.y);
    }
  }

}
