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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Sparse spatial hash for circular two-dimensional interest queries.
 * Instances are single-writer and must be confined to their owning simulation or externally locked.
 * Query visitors must not mutate the index.
 */
public final class SpatialHash {

    /** Multiplicative mixing factor for sparse column keys. */
    private static final int COLUMN_HASH_MULTIPLIER = 0x9e3779b9;
    /** Bit rotation for dispersing neighboring column keys. */
    private static final int COLUMN_HASH_ROTATION = 13;

    private final double cellSize;
    private final Map<Long, Slot> entities;
    private final Map<Long, ArrayList<Slot>> cells;

    /**
     * Creates an empty index.
     *
     * @param cellSize positive finite width and height of a grid cell
     */
    public SpatialHash(float cellSize) {
        this.entities = new HashMap<>();
        this.cells = new HashMap<>();
        if (!Float.isFinite(cellSize) || cellSize <= 0) {
            throw new IllegalArgumentException("cellSize must be positive and finite");
        }
        this.cellSize = cellSize;
    }

    private static void visitCell(List<Slot> bucket, float centerX, float centerY,
                                  double radiusSquared, Consumer<WorldEntity> visitor) {
        for (int i = 0; i < bucket.size(); i++) {
            var state = bucket.get(i).state;
            double dx = (double) state.x() - centerX;
            double dy = (double) state.y() - centerY;
            if (dx * dx + dy * dy <= radiusSquared) {
                visitor.accept(state);
            }
        }
    }

    private static long key(int column, int row) {
        // Mix the two axes before boxing to avoid Long.hashCode collisions on grid diagonals.
        int mixedRow = row ^ mixColumn(column);
        return ((long) column << Integer.SIZE) | Integer.toUnsignedLong(mixedRow);
    }

    private static int mixColumn(int column) {
        return Integer.rotateLeft(column * COLUMN_HASH_MULTIPLIER, COLUMN_HASH_ROTATION);
    }

    /**
     * Inserts or replaces an entity. Movement within a cell changes only its state reference.
     *
     * @param state authoritative immutable state
     */
    public void put(WorldEntity state) {
        long key = key(cell(state.x()), cell(state.y()));
        var slot = entities.get(state.id());
        if (slot == null) {
            slot = new Slot(state);
            entities.put(state.id(), slot);
        } else if (slot.key == key) {
            slot.state = state;
            return;
        } else {
            unlink(slot);
            slot.state = state;
        }
        var bucket = cells.computeIfAbsent(key, ignored -> new ArrayList<>());
        slot.key = key;
        slot.index = bucket.size();
        bucket.add(slot);
    }

    /**
     * Removes an entity and releases its cell if that cell becomes empty.
     *
     * @param id entity ID
     * @return previous state, or null if absent
     */
    public WorldEntity remove(long id) {
        var slot = entities.remove(id);
        if (slot == null) {
            return null;
        }
        unlink(slot);
        return slot.state;
    }

    /**
     * Looks up an entity by ID.
     *
     * @param id entity ID
     * @return immutable state, or null if absent
     */
    public WorldEntity get(long id) {
        var slot = entities.get(id);
        return slot == null ? null : slot.state;
    }

    /**
     * Counts indexed entities.
     *
     * @return entity count
     */
    public int size() {
        return entities.size();
    }

    void clear() {
        cells.clear();
        entities.clear();
    }

    Object incarnation(long id) {
        return entities.get(id);
    }

    UUID authorizeTransfer(long id) {
        var slot = entities.get(id);
        if (slot == null) {
            return null;
        }
        if (slot.transferToken == null) {
            slot.transferToken = UUID.randomUUID();
        }
        return slot.transferToken;
    }

    UUID transferToken(long id) {
        var slot = entities.get(id);
        return slot == null ? null : slot.transferToken;
    }

    /**
     * Returns matching entity states in unspecified order, including points on the boundary.
     *
     * @param centerX horizontal query center
     * @param centerY vertical query center
     * @param radius  nonnegative finite radius
     * @return immutable result
     */
    public List<WorldEntity> query(float centerX, float centerY, float radius) {
        var result = new ArrayList<WorldEntity>();
        visit(centerX, centerY, radius, result::add);
        return List.copyOf(result);
    }

    /**
     * Visits matching entity states without allocating a result list.
     *
     * @param centerX horizontal query center
     * @param centerY vertical query center
     * @param radius  nonnegative finite radius
     * @param visitor consumer called once per matching entity
     */
    public void visit(float centerX, float centerY, float radius, Consumer<WorldEntity> visitor) {
        Objects.requireNonNull(visitor, "visitor");
        if (!Float.isFinite(centerX) || !Float.isFinite(centerY)
                || !Float.isFinite(radius) || radius < 0) {
            throw new IllegalArgumentException("Expected finite center and finite nonnegative radius");
        }
        int startX = cell((double) centerX - radius);
        int endX = cell((double) centerX + radius);
        int startY = cell((double) centerY - radius);
        int endY = cell((double) centerY + radius);
        double radiusSquared = (double) radius * radius;
        long width = (long) endX - startX + 1;
        long height = (long) endY - startY + 1;
        if (width > cells.size() / height) {
            for (var entry : cells.entrySet()) {
                long packed = entry.getKey();
                int column = (int) (packed >> Integer.SIZE);
                int row = (int) packed ^ mixColumn(column);
                if (column >= startX && column <= endX && row >= startY && row <= endY) {
                    visitCell(entry.getValue(), centerX, centerY, radiusSquared, visitor);
                }
            }
        } else {
            for (long column = startX; column <= endX; column++) {
                for (long row = startY; row <= endY; row++) {
                    var bucket = cells.get(key((int) column, (int) row));
                    if (bucket != null) {
                        visitCell(bucket, centerX, centerY, radiusSquared, visitor);
                    }
                }
            }
        }
    }

    private void unlink(Slot slot) {
        var bucket = cells.get(slot.key);
        int lastIndex = bucket.size() - 1;
        var last = bucket.remove(lastIndex);
        if (slot.index != lastIndex) {
            bucket.set(slot.index, last);
            last.index = slot.index;
        }
        if (bucket.isEmpty()) {
            cells.remove(slot.key);
        }
    }

    private int cell(double coordinate) {
        return (int) Math.floor(coordinate / cellSize);
    }

    /** Spatial membership slot retaining the entity incarnation, bucket key and index for constant-time removal. */
    private static final class Slot {
        private WorldEntity state;
        private long key;
        private int index;
        private UUID transferToken;

        private Slot(WorldEntity state) {
            this.state = state;
        }
    }
}
