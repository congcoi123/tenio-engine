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
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Checks immutable frame payloads, ordering metadata and snapshot shape validation. */
class WorldFrameTest {

    @Test
    void copiesFrameCollectionsAndRejectsImpossibleRevisionChains() {
        var stream = UUID.randomUUID();
        var source = new ArrayList<>(List.of(state(1, 0, 0)));
        var snapshot = new WorldFrame(stream, 1, 0, 1, 0, source, List.of());
        source.clear();
        assertEquals(1, snapshot.upserts().size());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.upserts().clear());
        assertThrows(IllegalArgumentException.class,
                () -> new WorldFrame(stream, 4, 2, 1, 0, source, List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new WorldFrame(stream, 1, 0, 1, 0, source, List.of(1L)));
    }

    @Test
    void rejectsRegressingMetadataAndAllowsNewSnapshotToReplaceState() {
        var stream = UUID.randomUUID();
        var replica = new WorldReplica(stream);
        var first = new WorldFrame(stream, 1, 0, 5, 2, List.of(state(1, 0, 0)), List.of());
        assertEquals(WorldReplica.ApplyResult.APPLIED, replica.apply(first));
        var badTick = new WorldFrame(stream, 2, 1, 4, 2, List.of(state(2, 0, 0)), List.of(1L));
        assertEquals(WorldReplica.ApplyResult.NEEDS_SNAPSHOT, replica.apply(badTick));
        var badSequence = new WorldFrame(stream, 2, 1, 6, 1, List.of(), List.of(1L));
        assertEquals(WorldReplica.ApplyResult.NEEDS_SNAPSHOT, replica.apply(badSequence));
        assertEquals(1, replica.revision());
        assertEquals(List.of(state(1, 0, 0)), List.copyOf(replica.snapshot().values()));
        var replacement = new WorldFrame(stream, 5, 0, 7, 3,
                List.of(state(2, 0, 0)), List.of());
        assertEquals(WorldReplica.ApplyResult.APPLIED, replica.apply(replacement));
        assertEquals(List.of(state(2, 0, 0)), List.copyOf(replica.snapshot().values()));
    }
}
