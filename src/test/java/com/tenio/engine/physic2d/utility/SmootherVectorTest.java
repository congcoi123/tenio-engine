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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;

import com.tenio.engine.physic2d.math.Vector2;
import org.junit.jupiter.api.Test;

/** Checks vector averaging and input-copy isolation over a rolling sample history. */
class SmootherVectorTest {

  @Test
  void testConstructor() {
    var smoother = new SmootherVector<>(2, Vector2.newInstance());
    var first = Vector2.valueOf(4f, -6f);
    var average = smoother.update(first);
    assertEquals(2f, average.x);
    assertEquals(-3f, average.y);
    first.set(100f, 100f);
    average = smoother.update(Vector2.valueOf(2f, 4f));
    assertEquals(3f, average.x);
    assertEquals(-1f, average.y);
    average = smoother.update(Vector2.valueOf(6f, 0f));
    assertEquals(4f, average.x);
    assertEquals(2f, average.y);
  }

  @Test
  void testUpdate() {
    Vector2 newInstanceResult = Vector2.newInstance();
    SmootherVector<Vector2> smootherVector = new SmootherVector<Vector2>(3, newInstanceResult);
    Vector2 actualUpdateResult = smootherVector.update(Vector2.newInstance());
    assertNotSame(newInstanceResult, actualUpdateResult);
    assertEquals(0.0f, actualUpdateResult.y);
    assertEquals(0.0f, actualUpdateResult.x);
  }

  @Test
  void testUpdate2() {
    Vector2 newInstanceResult = Vector2.newInstance();
    SmootherVector<Vector2> smootherVector = new SmootherVector<Vector2>(1, newInstanceResult);
    Vector2 actualUpdateResult = smootherVector.update(Vector2.newInstance());
    assertNotSame(newInstanceResult, actualUpdateResult);
    assertEquals(0.0f, actualUpdateResult.y);
    assertEquals(0.0f, actualUpdateResult.x);
  }
}
