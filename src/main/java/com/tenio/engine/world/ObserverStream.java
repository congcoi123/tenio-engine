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

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Simulation-confined replication baseline and at most one outstanding frame.
 */
final class ObserverStream implements Consumer<WorldEntity> {

    final UUID id;
    final long anchor;
    final Object incarnation;
    final float radius;
    private final Predicate<WorldEntity> filter;
    long inputSequence;
    private long revision;
    private long acknowledged;
    private WorldFrame pending;
    private VisibleEntities known;
    private VisibleEntities visible;

    ObserverStream(long anchor, Object incarnation, float radius, Predicate<WorldEntity> filter) {
        this.id = UUID.randomUUID();
        this.known = new VisibleEntities();
        this.visible = new VisibleEntities();
        this.anchor = anchor;
        this.incarnation = incarnation;
        this.radius = radius;
        this.filter = filter;
    }

    WorldFrame frame(SpatialHash entities, long tick) {
        if (pending != null) {
            return pending;
        }
        if (isAnchored(entities)) {
            var center = entities.get(anchor);
            entities.visit(center.x(), center.y(), radius, this);
        }
        List<WorldEntity> upserts = null;
        List<Long> removals = null;
        for (int i = 0; i < visible.size(); i++) {
            var entry = visible.at(i);
            var previous = known.get(entry.id());
            if (entry != previous && !entry.equals(previous)) {
                if (upserts == null) {
                    upserts = new ArrayList<>();
                }
                upserts.add(entry);
            }
        }
        for (int i = 0; i < known.size(); i++) {
            var entry = known.at(i);
            if (visible.get(entry.id()) == null) {
                if (removals == null) {
                    removals = new ArrayList<>();
                }
                removals.add(entry.id());
            }
        }
        pending = new WorldFrame(id, Math.incrementExact(revision), acknowledged, tick, inputSequence,
                upserts == null ? List.of() : upserts, removals == null ? List.of() : removals);
        revision = pending.revision();
        return pending;
    }

    boolean isAnchored(SpatialHash entities) {
        return incarnation == entities.incarnation(anchor);
    }

    @Override
    public void accept(WorldEntity state) {
        if (state.id() == anchor || filter.test(state)) {
            visible.add(state);
        }
    }

    boolean acknowledge(long received) {
        if (pending == null || pending.revision() != received) {
            return false;
        }
        var previous = known;
        known = visible;
        visible = previous;
        visible.clear();
        acknowledged = received;
        pending = null;
        return true;
    }

    void reset() {
        known = new VisibleEntities();
        visible = new VisibleEntities();
        acknowledged = 0;
        pending = null;
    }
}
