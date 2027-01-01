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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tenio.engine.physic2d.math.Vector2;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Exercises coordinate-space transformations, whisker geometry and world wrapping. */
class TransformationTest {

  @Test
  void testPointsToWorldSpace() {
    ArrayList<Vector2> points = new ArrayList<Vector2>();
    Vector2 position = Vector2.newInstance();
    Vector2 forward = Vector2.newInstance();
    assertTrue(
        Transformation.pointsToWorldSpace(points, position, forward, Vector2.newInstance())
            .isEmpty());
  }

  @Test
  void testPointsToWorldSpace2() {
    ArrayList<Vector2> vector2List = new ArrayList<Vector2>();
    vector2List.add(Vector2.newInstance());
    Vector2 position = Vector2.newInstance();
    Vector2 forward = Vector2.newInstance();
    List<Vector2> actualPointsToWorldSpaceResult =
        Transformation.pointsToWorldSpace(vector2List, position, forward, Vector2.newInstance());
    assertEquals(1, actualPointsToWorldSpaceResult.size());
    Vector2 getResult = actualPointsToWorldSpaceResult.get(0);
    assertEquals(0.0f, getResult.y);
    assertEquals(0.0f, getResult.x);
  }

  @Test
  void testPointsToWorldSpace3() {
    ArrayList<Vector2> vector2List = new ArrayList<Vector2>();
    vector2List.add(Vector2.newInstance());
    vector2List.add(Vector2.newInstance());
    Vector2 position = Vector2.newInstance();
    Vector2 forward = Vector2.newInstance();
    List<Vector2> actualPointsToWorldSpaceResult =
        Transformation.pointsToWorldSpace(vector2List, position, forward, Vector2.newInstance());
    assertEquals(2, actualPointsToWorldSpaceResult.size());
    Vector2 getResult = actualPointsToWorldSpaceResult.get(0);
    assertEquals(0.0f, getResult.y);
    Vector2 getResult1 = actualPointsToWorldSpaceResult.get(1);
    assertEquals(0.0f, getResult1.y);
    assertEquals(0.0f, getResult1.x);
    assertEquals(0.0f, getResult.x);
  }

  @Test
  void testPointsToWorldSpace4() {
    ArrayList<Vector2> points = new ArrayList<Vector2>();
    Vector2 position = Vector2.newInstance();
    Vector2 forward = Vector2.newInstance();
    Vector2 side = Vector2.newInstance();
    assertTrue(
        Transformation.pointsToWorldSpace(points, position, forward, side, Vector2.newInstance())
            .isEmpty());
  }

  @Test
  void testPointsToWorldSpace5() {
    ArrayList<Vector2> vector2List = new ArrayList<Vector2>();
    vector2List.add(Vector2.newInstance());
    Vector2 position = Vector2.newInstance();
    Vector2 forward = Vector2.newInstance();
    Vector2 side = Vector2.newInstance();
    List<Vector2> actualPointsToWorldSpaceResult =
        Transformation.pointsToWorldSpace(
            vector2List, position, forward, side, Vector2.newInstance());
    assertEquals(1, actualPointsToWorldSpaceResult.size());
    Vector2 getResult = actualPointsToWorldSpaceResult.get(0);
    assertEquals(0.0f, getResult.y);
    assertEquals(0.0f, getResult.x);
  }

  @Test
  void testPointsToWorldSpace6() {
    ArrayList<Vector2> vector2List = new ArrayList<Vector2>();
    vector2List.add(Vector2.newInstance());
    vector2List.add(Vector2.newInstance());
    Vector2 position = Vector2.newInstance();
    Vector2 forward = Vector2.newInstance();
    Vector2 side = Vector2.newInstance();
    List<Vector2> actualPointsToWorldSpaceResult =
        Transformation.pointsToWorldSpace(
            vector2List, position, forward, side, Vector2.newInstance());
    assertEquals(2, actualPointsToWorldSpaceResult.size());
    Vector2 getResult = actualPointsToWorldSpaceResult.get(0);
    assertEquals(0.0f, getResult.y);
    Vector2 getResult1 = actualPointsToWorldSpaceResult.get(1);
    assertEquals(0.0f, getResult1.y);
    assertEquals(0.0f, getResult1.x);
    assertEquals(0.0f, getResult.x);
  }

  @Test
  void testPointToWorldSpace() {
    Vector2 point = Vector2.newInstance();
    Vector2 agentHeading = Vector2.newInstance();
    Vector2 agentSide = Vector2.newInstance();
    Vector2 actualPointToWorldSpaceResult =
        Transformation.pointToWorldSpace(point, agentHeading, agentSide, Vector2.newInstance());
    assertEquals(0.0f, actualPointToWorldSpaceResult.y);
    assertEquals(0.0f, actualPointToWorldSpaceResult.x);
  }

  @Test
  void testVectorToWorldSpace() {
    Vector2 vector = Vector2.newInstance();
    Vector2 agentHeading = Vector2.newInstance();
    Vector2 actualVectorToWorldSpaceResult =
        Transformation.vectorToWorldSpace(vector, agentHeading, Vector2.newInstance());
    assertEquals(0.0f, actualVectorToWorldSpaceResult.y);
    assertEquals(0.0f, actualVectorToWorldSpaceResult.x);
  }

  @Test
  void testPointToLocalSpace() {
    Vector2 point = Vector2.newInstance();
    Vector2 agentHeading = Vector2.newInstance();
    Vector2 agentSide = Vector2.newInstance();
    Vector2 actualPointToLocalSpaceResult =
        Transformation.pointToLocalSpace(point, agentHeading, agentSide, Vector2.newInstance());
    assertEquals(0.0f, actualPointToLocalSpaceResult.y);
    assertEquals(0.0f, actualPointToLocalSpaceResult.x);
  }

  @Test
  void testVectorToLocalSpace() {
    Vector2 vector = Vector2.newInstance();
    Vector2 agentHeading = Vector2.newInstance();
    Vector2 actualVectorToLocalSpaceResult =
        Transformation.vectorToLocalSpace(vector, agentHeading, Vector2.newInstance());
    assertEquals(0.0f, actualVectorToLocalSpaceResult.y);
    assertEquals(0.0f, actualVectorToLocalSpaceResult.x);
  }

  @Test
  void testVec2dRotateAroundOrigin() {
    Vector2 actualVec2dRotateAroundOriginResult =
        Transformation.vec2dRotateAroundOrigin(10.0f, 10.0f, 10.0f);
    assertEquals(-13.830926f, actualVec2dRotateAroundOriginResult.y);
    assertEquals(-2.9505033f, actualVec2dRotateAroundOriginResult.x);
  }

  @Test
  void testVec2dRotateAroundOrigin2() {
    Vector2 actualVec2dRotateAroundOriginResult =
        Transformation.vec2dRotateAroundOrigin(Vector2.newInstance(), 10.0f);
    assertEquals(0.0f, actualVec2dRotateAroundOriginResult.y);
    assertEquals(0.0f, actualVec2dRotateAroundOriginResult.x);
  }

  @Test
  void testCreateWhiskers() {
    Vector2 facing = Vector2.newInstance();
    List<Vector2> actualCreateWhiskersResult =
        Transformation.createWhiskers(10, 10.0f, 10.0f, facing, Vector2.newInstance());
    assertEquals(10, actualCreateWhiskersResult.size());
    Vector2 getResult = actualCreateWhiskersResult.get(5);
    assertEquals(0.0f, getResult.y);
    Vector2 getResult1 = actualCreateWhiskersResult.get(6);
    assertEquals(0.0f, getResult1.y);
    assertEquals(0.0f, getResult1.x);
    assertEquals(0.0f, getResult.x);
    Vector2 getResult2 = actualCreateWhiskersResult.get(2);
    assertEquals(0.0f, getResult2.x);
    Vector2 getResult3 = actualCreateWhiskersResult.get(4);
    assertEquals(0.0f, getResult3.x);
    Vector2 getResult4 = actualCreateWhiskersResult.get(8);
    assertEquals(0.0f, getResult4.x);
    Vector2 getResult5 = actualCreateWhiskersResult.get(7);
    assertEquals(0.0f, getResult5.x);
    Vector2 getResult6 = actualCreateWhiskersResult.get(3);
    assertEquals(0.0f, getResult6.x);
    Vector2 getResult7 = actualCreateWhiskersResult.get(1);
    assertEquals(0.0f, getResult7.x);
    Vector2 getResult8 = actualCreateWhiskersResult.get(9);
    assertEquals(0.0f, getResult8.x);
    Vector2 getResult9 = actualCreateWhiskersResult.get(0);
    assertEquals(0.0f, getResult9.x);
    assertEquals(0.0f, getResult8.y);
    assertEquals(0.0f, getResult9.y);
    assertEquals(0.0f, getResult3.y);
    assertEquals(0.0f, getResult4.y);
    assertEquals(0.0f, getResult6.y);
    assertEquals(0.0f, getResult7.y);
    assertEquals(0.0f, getResult2.y);
    assertEquals(0.0f, getResult5.y);
  }

  @Test
  void testConstructorInstantiation() {
    assertDoesNotThrow(() -> new Transformation());
  }

  @Test
  void testPointsToWorldSpaceWithNonUnitScaleCoversScaleBranch() {
    ArrayList<Vector2> points = new ArrayList<>();
    var point = Vector2.newInstance();
    point.set(1.0f, 0.0f);
    points.add(point);
    Vector2 position = Vector2.newInstance();
    Vector2 forward = Vector2.newInstance();
    forward.set(1.0f, 0.0f);
    Vector2 side = Vector2.newInstance();
    side.set(0.0f, 1.0f);
    Vector2 scale = Vector2.newInstance();
    scale.set(2.0f, 2.0f);
    List<Vector2> result =
        Transformation.pointsToWorldSpace(points, position, forward, side, scale);
    assertEquals(1, result.size());
  }

  @Test
  void testPointsToWorldSpaceWithUnitScale() {
    ArrayList<Vector2> points = new ArrayList<>();
    points.add(Vector2.newInstance());
    Vector2 position = Vector2.newInstance();
    Vector2 forward = Vector2.newInstance();
    Vector2 side = Vector2.newInstance();
    Vector2 scale = Vector2.newInstance();
    scale.set(1.0f, 1.0f);
    List<Vector2> result =
        Transformation.pointsToWorldSpace(points, position, forward, side, scale);
    assertEquals(1, result.size());
    assertEquals(0.0f, result.get(0).x);
    assertEquals(0.0f, result.get(0).y);
  }

  @Test
  void testWrapAround() {
    var position = Vector2.valueOf(-11f, 27f);
    var wrapped = Transformation.wrapAround(position, 10, 12);
    assertEquals(9f, wrapped.x);
    assertEquals(3f, wrapped.y);
    assertEquals(-11f, position.x);
    assertEquals(27f, position.y);
    var boundary = Transformation.wrapAround(Vector2.valueOf(10f, 12f), 10, 12);
    assertEquals(0f, boundary.x);
    assertEquals(0f, boundary.y);
  }

  @Test
  void testWrapAround2() {
    Vector2 newInstanceResult = Vector2.newInstance();
    newInstanceResult.add(10.0f, 3.0f);
    Vector2 actualWrapAroundResult = Transformation.wrapAround(newInstanceResult, 3, 3);
    assertEquals(0.0f, actualWrapAroundResult.y);
    assertEquals(1.0f, actualWrapAroundResult.x);
    assertEquals(10.0f, newInstanceResult.x);
  }

  @Test
  void testWrapAround3() {
    Vector2 newInstanceResult = Vector2.newInstance();
    newInstanceResult.add(-1.0f, 3.0f);
    Vector2 actualWrapAroundResult = Transformation.wrapAround(newInstanceResult, 3, 3);
    assertEquals(0.0f, actualWrapAroundResult.y);
    assertEquals(2.0f, actualWrapAroundResult.x);
    assertEquals(-1.0f, newInstanceResult.x);
  }

  @Test
  void testWrapAround4() {
    Vector2 newInstanceResult = Vector2.newInstance();
    newInstanceResult.add(3.0f, 10.0f);
    Vector2 actualWrapAroundResult = Transformation.wrapAround(newInstanceResult, 3, 3);
    assertEquals(1.0f, actualWrapAroundResult.y);
    assertEquals(0.0f, actualWrapAroundResult.x);
    assertEquals(10.0f, newInstanceResult.y);
  }

  @Test
  void testWrapAround5() {
    Vector2 newInstanceResult = Vector2.newInstance();
    newInstanceResult.add(3.0f, -1.0f);
    Vector2 actualWrapAroundResult = Transformation.wrapAround(newInstanceResult, 3, 3);
    assertEquals(2.0f, actualWrapAroundResult.y);
    assertEquals(0.0f, actualWrapAroundResult.x);
    assertEquals(-1.0f, newInstanceResult.y);
  }
}
