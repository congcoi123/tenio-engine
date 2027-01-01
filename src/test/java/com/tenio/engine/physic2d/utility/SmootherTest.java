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
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** Checks numeric moving-average history, arithmetic and wraparound behavior. */
class SmootherTest {

  @Test
  void testAdd() {
    var smoother = new Smoother<>(3, 0);
    assertEquals(2, smoother.add(1, 1));
  }

  @Test
  void testAdd2() {
    var smoother = new Smoother<>(3, 0);
    assertEquals(1, smoother.add(0, 1));
  }

  @Test
  void testAdd3() {
    var smoother = new Smoother<>(3, 0);
    assertEquals(4, smoother.add(3, 1));
  }

  @Test
  void testAdd4() {
    var smoother = new Smoother<>(3, 0);
    assertEquals(0, smoother.add(-1, 1));
  }

  @Test
  void testDiv() {
    var smoother = new Smoother<>(3, 0);
    assertEquals(0, smoother.div(1, 10f));
  }

  @Test
  void testDiv2() {
    var smoother = new Smoother<>(3, 0);
    assertThrows(ArithmeticException.class, () -> smoother.div(1, 0f));
  }

  @Test
  void testDiv3() {
    var smoother = new Smoother<>(3, 0f);
    assertEquals(0.3f, smoother.div(3f, 10f), 0.000001f);
  }

  @Test
  void testDiv4() {
    var smoother = new Smoother<>(3, 0.0);
    assertEquals(-1.5, smoother.div(-3.0, 2f), 0.000001);
  }

  @Test
  void testConstructor() {
    var smoother = new Smoother<>(3, 0.0);
    assertEquals(2.0, smoother.update(6.0));
    assertEquals(5.0, smoother.update(9.0));
    assertEquals(9.0, smoother.update(12.0));
    assertEquals(12.0, smoother.update(15.0));
  }

  @Test
  void testUpdateReturnsSingleSampleAverage() {
    Smoother<Float> smoother = new Smoother<>(1, 0.0f);
    Float result = smoother.update(5.0f);
    assertEquals(5.0f, result, 0.001f);
  }

  @Test
  void testUpdateAveragesHistoryAfterWrapAround() {
    Smoother<Float> smoother = new Smoother<>(2, 0.0f);
    smoother.update(4.0f);
    smoother.update(8.0f);
    Float result = smoother.update(12.0f);
    assertEquals(10.0f, result, 0.001f);
  }
}
