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

package com.tenio.engine.fsm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tenio.engine.fsm.entity.AbstractEntity;
import org.junit.jupiter.api.Test;

/** Checks FSM registry registration, duplicate IDs, updates and removal. */
class EntityManagerTest {

  @Test
  void testRegister() {
    EntityManager entityManager = new EntityManager();
    AbstractEntity abstractEntity = mock(AbstractEntity.class);
    when(abstractEntity.getId()).thenReturn("42");
    entityManager.register(abstractEntity);
    verify(abstractEntity, atLeast(1)).getId();
  }

  @Test
  void testContain() {
    assertFalse((new EntityManager()).contain("42"));
  }

  @Test
  void testCount() {
    assertEquals(0L, (new EntityManager()).count());
  }

  @Test
  void testGet() {
    assertNull((new EntityManager()).get("42"));
  }

  @Test
  void testUpdate() {
    var manager = new EntityManager();
    var first = mock(AbstractEntity.class);
    when(first.getId()).thenReturn("first");
    manager.register(first);
    var second = mock(AbstractEntity.class);
    when(second.getId()).thenReturn("second");
    manager.register(second);
    manager.update(0.5f);
    verify(first).update(0.5f);
    verify(second).update(0.5f);
  }

  @Test
  void testGets() {
    assertTrue((new EntityManager()).gets().isEmpty());
  }

  @Test
  void testRemove() {
    var manager = new EntityManager();
    var first = mock(AbstractEntity.class);
    when(first.getId()).thenReturn("first");
    manager.register(first);
    var second = mock(AbstractEntity.class);
    when(second.getId()).thenReturn("second");
    manager.register(second);
    manager.remove("first");
    assertNull(manager.get("first"));
    assertSame(second, manager.get("second"));
    assertEquals(1L, manager.count());
  }

  @Test
  void testClear() {
    var manager = new EntityManager();
    var first = mock(AbstractEntity.class);
    when(first.getId()).thenReturn("first");
    manager.register(first);
    manager.clear();
    assertTrue(manager.gets().isEmpty());
    assertFalse(manager.contain("first"));
    assertEquals(0L, manager.count());
  }

  @Test
  void testContainReturnsTrueAfterRegister() {
    EntityManager entityManager = new EntityManager();
    AbstractEntity abstractEntity = mock(AbstractEntity.class);
    when(abstractEntity.getId()).thenReturn("42");
    entityManager.register(abstractEntity);
    assertTrue(entityManager.contain("42"));
  }

  @Test
  void testRegisterDuplicateEntityShouldNotIncrementCount() {
    EntityManager entityManager = new EntityManager();
    AbstractEntity abstractEntity = mock(AbstractEntity.class);
    when(abstractEntity.getId()).thenReturn("42");
    entityManager.register(abstractEntity);
    entityManager.register(abstractEntity);
    assertEquals(1L, entityManager.count());
  }

  @Test
  void testUpdateCallsEntityUpdate() {
    EntityManager entityManager = new EntityManager();
    AbstractEntity abstractEntity = mock(AbstractEntity.class);
    when(abstractEntity.getId()).thenReturn("42");
    doNothing().when(abstractEntity).update(0.5f);
    entityManager.register(abstractEntity);
    entityManager.update(0.5f);
    verify(abstractEntity).update(0.5f);
  }
}
