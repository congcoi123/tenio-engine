/*
The MIT License

Copyright (c) 2016-2026 kong <congcoi123@gmail.com>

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

import com.tenio.engine.fsm.entity.AbstractEntity;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
        // TODO: This test is incomplete.
        //   Reason: R004 No meaningful assertions found.
        //   Diffblue Cover was unable to create an assertion.
        //   Make sure that fields modified by update(float)
        //   have package-private, protected, or public getters.
        //   See https://diff.blue/R004 to resolve this issue.

        (new EntityManager()).update(0.5f);
    }

    @Test
    void testGets() {
        assertTrue((new EntityManager()).gets().isEmpty());
    }

    @Test
    void testRemove() {
        // TODO: This test is incomplete.
        //   Reason: R004 No meaningful assertions found.
        //   Diffblue Cover was unable to create an assertion.
        //   Make sure that fields modified by remove(String)
        //   have package-private, protected, or public getters.
        //   See https://diff.blue/R004 to resolve this issue.

        (new EntityManager()).remove("42");
    }

    @Test
    void testClear() {
        // TODO: This test is incomplete.
        //   Reason: R002 Missing observers.
        //   Diffblue Cover was unable to create an assertion.
        //   Add getters for the following fields or make them package-private:
        //     AbstractLogger.logger
        //     EntityManager.entities

        (new EntityManager()).clear();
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

