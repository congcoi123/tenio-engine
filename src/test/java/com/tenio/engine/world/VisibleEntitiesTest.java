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

package com.tenio.engine.world;

import static com.tenio.engine.world.SpatialHashTest.state;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

/** Exercises observer table replacement, lookup, capacity growth and clearing. */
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
