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

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Client-side reconstruction of one accepted stream. Confine use to the client simulation thread.
 * The transport must communicate the expected stream ID through an authoritative control message.
 */
public final class WorldReplica {

    private final Map<Long, WorldEntity> entities;
    private final UUID stream;
    private long revision;
    private long tick;
    private long inputSequence;

    /**
     * Creates an empty replica for an agreed stream.
     *
     * @param stream expected stream
     */
    public WorldReplica(UUID stream) {
        this.entities = new HashMap<>();
        this.stream = Objects.requireNonNull(stream, "stream");
    }

    /**
     * Applies an ordered frame, or a fresh snapshot after a gap.
     *
     * @param frame decoded and application-validated frame
     * @return outcome used to decide whether to acknowledge or request a snapshot
     */
    public ApplyResult apply(WorldFrame frame) {
        if (!stream.equals(frame.stream())) {
            return ApplyResult.WRONG_STREAM;
        }
        if (frame.revision() <= revision) {
            return ApplyResult.STALE;
        }
        if (!frame.isSnapshot() && frame.baseRevision() != revision) {
            return ApplyResult.NEEDS_SNAPSHOT;
        }
        if (frame.tick() < tick || frame.inputSequence() < inputSequence) {
            return ApplyResult.NEEDS_SNAPSHOT;
        }
        if (frame.isSnapshot()) {
            entities.clear();
        }
        for (long id : frame.removals()) {
            entities.remove(id);
        }
        for (var state : frame.upserts()) {
            entities.put(state.id(), state);
        }
        revision = frame.revision();
        tick = frame.tick();
        inputSequence = frame.inputSequence();
        return ApplyResult.APPLIED;
    }

    /**
     * Retrieves replicated state.
     *
     * @param id entity ID
     * @return the visible entity, or null if absent
     */
    public WorldEntity get(long id) {
        return entities.get(id);
    }

    /**
     * Makes an immutable copy of all currently visible entities.
     *
     * @return visible entities keyed by ID
     */
    public Map<Long, WorldEntity> snapshot() {
        return Map.copyOf(entities);
    }

    /**
     * Returns the revision to acknowledge to the server.
     *
     * @return last applied revision, or zero before the first snapshot
     */
    public long revision() {
        return revision;
    }

    /**
     * Returns the server tick to use for client-side interpolation.
     *
     * @return last applied server tick
     */
    public long tick() {
        return tick;
    }

    /**
     * Returns the input sequence through which local inputs may be retired before replay.
     *
     * @return last authoritative input sequence
     */
    public long inputSequence() {
        return inputSequence;
    }

    /**
     * Result of attempting to apply a frame.
     */
    public enum ApplyResult {
        /**
         * A frame advanced replica state.
         */
        APPLIED,
        /**
         * This stream already advanced to the same or a newer revision.
         */
        STALE,
        /**
         * The receiver needs a fresh full snapshot.
         */
        NEEDS_SNAPSHOT,
        /**
         * The frame belongs to a different stream.
         */
        WRONG_STREAM
    }
}
