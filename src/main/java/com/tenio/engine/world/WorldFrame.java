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

package com.tenio.engine.world;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Immutable replication frame for one observer. An upsert replaces the whole replicated entity.
 *
 * @param stream        unique observer session, including after reconnects and zone changes
 * @param revision      positive frame revision
 * @param baseRevision  required predecessor, or zero for a full snapshot
 * @param tick          authoritative simulation tick used to build the frame
 * @param inputSequence highest input sequence incorporated by this observer's simulation
 * @param upserts       newly visible or changed entities
 * @param removals      IDs no longer visible
 */
public record WorldFrame(UUID stream, long revision, long baseRevision, long tick,
                         long inputSequence, List<WorldEntity> upserts, List<Long> removals) {

    /**
     * Validates metadata and defensively copies frame contents.
     *
     * @param stream        unique observer session
     * @param revision      positive frame revision
     * @param baseRevision  required predecessor, or zero for a full snapshot
     * @param tick          authoritative simulation tick
     * @param inputSequence highest input sequence incorporated by simulation
     * @param upserts       newly visible or changed entities
     * @param removals      IDs no longer visible
     * @throws IllegalArgumentException if metadata or snapshot shape is invalid
     */
    public WorldFrame {
        Objects.requireNonNull(stream, "stream");
        if (revision <= 0 || baseRevision < 0
                || (baseRevision != 0 && baseRevision != revision - 1) || tick < 0
                || inputSequence < 0 || (baseRevision == 0 && !removals.isEmpty())) {
            throw new IllegalArgumentException("Invalid frame metadata");
        }
        upserts = List.copyOf(upserts);
        removals = List.copyOf(removals);
    }

    /**
     * Checks whether a frame can initialize a replica without an earlier frame.
     *
     * @return true for a full snapshot
     */
    public boolean isSnapshot() {
        return baseRevision == 0;
    }
}
