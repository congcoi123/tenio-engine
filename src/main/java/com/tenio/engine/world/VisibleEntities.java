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

import java.util.Arrays;

/**
 * Reusable state table for a single observer. Entity IDs are positive and immutable.
 * The table is filled and cleared in batches, so deletion markers are unnecessary.
 */
final class VisibleEntities {

    /** Initial number of retained entities per observer table. */
    private static final int INITIAL_ENTRY_CAPACITY = 8;
    /** Growth factor for a full dense table. */
    private static final int ENTRY_GROWTH_FACTOR = 2;
    /** Buckets per entity slot; keeps load at or below one half. */
    private static final int BUCKETS_PER_ENTRY = 2;
    /** Hash avalanche shift used for positive entity IDs. */
    private static final int ID_HASH_SHIFT = 33;
    /** Hash avalanche multiplication constant. */
    private static final long ID_HASH_MULTIPLIER = 0xff51afd7ed558ccdL;

    private WorldEntity[] entries;
    private int[] buckets;
    private int size;

    /** Creates an empty dense membership table and its index. */
    VisibleEntities() {
        this.entries = new WorldEntity[INITIAL_ENTRY_CAPACITY];
        this.buckets = new int[INITIAL_ENTRY_CAPACITY * BUCKETS_PER_ENTRY];
    }

    void add(WorldEntity state) {
        if (size == entries.length) {
            entries = Arrays.copyOf(entries, Math.multiplyExact(size, ENTRY_GROWTH_FACTOR));
            buckets = new int[Math.multiplyExact(entries.length, BUCKETS_PER_ENTRY)];
            for (int i = 0; i < size; i++) {
                buckets[slot(entries[i].id())] = i + 1;
            }
        }
        int bucket = slot(state.id());
        if (buckets[bucket] == 0) {
            buckets[bucket] = ++size;
        }
        entries[buckets[bucket] - 1] = state;
    }

    WorldEntity get(long id) {
        int entry = buckets[slot(id)];
        return entry == 0 ? null : entries[entry - 1];
    }

    WorldEntity at(int index) {
        return entries[index];
    }

    int size() {
        return size;
    }

    void clear() {
        Arrays.fill(entries, 0, size, null);
        Arrays.fill(buckets, 0);
        size = 0;
    }

    private int slot(long id) {
        long hash = (id ^ (id >>> ID_HASH_SHIFT)) * ID_HASH_MULTIPLIER;
        int mask = buckets.length - 1;
        int index = (int) (hash ^ (hash >>> ID_HASH_SHIFT)) & mask;
        while (buckets[index] != 0 && entries[buckets[index] - 1].id() != id) {
            index = (index + 1) & mask;
        }
        return index;
    }
}
