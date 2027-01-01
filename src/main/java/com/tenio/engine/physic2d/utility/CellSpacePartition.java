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

import com.tenio.engine.physic2d.common.BaseGameEntity;
import com.tenio.engine.physic2d.graphic.Paint;
import com.tenio.engine.physic2d.graphic.Renderable;
import com.tenio.engine.physic2d.math.Vector2;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.RejectedExecutionException;

/**
 * Bounded dense-grid spatial index for mutable physics entities. Membership and query cursors
 * belong to one simulation thread. Adds and updates use exact identity, independent of stale
 * caller-provided positions; queries reuse their result storage.
 *
 * @param <T> physics entity type
 */
public class CellSpacePartition<T extends BaseGameEntity> implements Renderable {

    /** Limit on grid cells to reject impractical or overflowing dimensions before allocating. */
    private static final int MAX_GRID_CELLS = 1_000_000;
    private final List<Cell<T>> cells;
    private final List<T> neighbors;
    private final Map<T, Integer> membership;
    private final float spaceWidth;
    private final float spaceHeight;
    private final int numCellsX;
    private final int numCellsY;
    private final int maxEntities;
    private int neighborIndex;

    /**
     * Constructs a bounded grid. Positions outside the rectangular grid are assigned edge cells.
     *
     * @param width world width
     * @param height world height
     * @param cellsX number of cells horizontally
     * @param cellsY number of cells vertically
     * @param maxEntities maximum registered entities
     */
    public CellSpacePartition(float width, float height, int cellsX, int cellsY, int maxEntities) {
        this.membership = new IdentityHashMap<>();
        this.neighborIndex = -1;
        if (!Float.isFinite(width) || !Float.isFinite(height) || width <= 0 || height <= 0
                || cellsX <= 0 || cellsY <= 0 || maxEntities < 0
                || (long) cellsX * cellsY > MAX_GRID_CELLS) {
            throw new IllegalArgumentException("Invalid cell-space dimensions or capacity");
        }
        spaceWidth = width;
        spaceHeight = height;
        numCellsX = cellsX;
        numCellsY = cellsY;
        this.maxEntities = maxEntities;
        cells = new ArrayList<>(cellsX * cellsY);
        neighbors = new ArrayList<>();
        float cellSizeX = width / cellsX;
        float cellSizeY = height / cellsY;
        for (int y = 0; y < numCellsY; y++) {
            for (int x = 0; x < numCellsX; x++) {
                float left = x * cellSizeX;
                float top = y * cellSizeY;
                cells.add(new Cell<>(left, top, left + cellSizeX, top + cellSizeY));
            }
        }
    }

    private int getIndexByPosition(Vector2 position) {
        if (!Float.isFinite(position.x) || !Float.isFinite(position.y)) {
            throw new IllegalArgumentException("Position must be finite");
        }
        return cellCoordinate(position.y, spaceHeight, numCellsY) * numCellsX
                + cellCoordinate(position.x, spaceWidth, numCellsX);
    }

    private static int cellCoordinate(double position, float size, int cells) {
        return Math.clamp((int) (position * cells / size), 0, cells - 1);
    }

    /**
     * Registers or relocates this exact entity without creating duplicate memberships.
     *
     * @param entity entity at its current position
     * @throws RejectedExecutionException when a new entity exceeds capacity
     */
    public void addEntity(T entity) {
        int destination = getIndexByPosition(Objects.requireNonNull(entity, "entity").getPosition());
        Integer previous = membership.get(entity);
        if (previous != null && previous == destination) {
            return;
        }
        if (previous == null && membership.size() >= maxEntities) {
            throw new RejectedExecutionException("Cell space is full");
        }
        if (previous != null) {
            unlink(entity, previous);
        }
        cells.get(destination).members.add(entity);
        membership.put(entity, destination);
        neighbors.clear();
        neighborIndex = -1;
    }

    /**
     * Updates membership from the currently indexed position. The supplied old position is kept
     * for source compatibility but is not trusted as the registry's source of truth.
     *
     * @param entity moving entity
     * @param oldPosition prior application position
     */
    public void updateEntity(T entity, Vector2 oldPosition) {
        addEntity(entity);
    }

    /**
     * Removes this exact entity from its indexed cell.
     *
     * @param entity entity to remove
     * @return true if the entity was indexed
     * @since 1.1.0
     */
    public boolean removeEntity(T entity) {
        Integer previous = membership.remove(entity);
        if (previous == null) {
            return false;
        }
        unlink(entity, previous);
        neighbors.clear();
        neighborIndex = -1;
        return true;
    }

    private void unlink(T entity, int index) {
        var members = cells.get(index).members;
        for (int i = 0; i < members.size(); i++) {
            if (members.get(i) == entity) {
                members.remove(i);
                return;
            }
        }
        throw new IllegalStateException("Spatial membership is inconsistent");
    }

    /**
     * Computes neighboring entities strictly within the circular query radius.
     *
     * @param targetPos query center
     * @param queryRadius nonnegative radius
     */
    public void calculateNeighbors(Vector2 targetPos, float queryRadius) {
        if (!Float.isFinite(queryRadius) || queryRadius < 0
                || !Float.isFinite(targetPos.x) || !Float.isFinite(targetPos.y)) {
            throw new IllegalArgumentException("Query center and radius must be finite");
        }
        neighbors.clear();
        neighborIndex = -1;
        double targetX = targetPos.x;
        double targetY = targetPos.y;
        int minX = cellCoordinate(targetX - queryRadius, spaceWidth, numCellsX);
        int maxX = cellCoordinate(targetX + queryRadius, spaceWidth, numCellsX);
        int minY = cellCoordinate(targetY - queryRadius, spaceHeight, numCellsY);
        int maxY = cellCoordinate(targetY + queryRadius, spaceHeight, numCellsY);
        double radiusSquared = (double) queryRadius * queryRadius;
        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                for (var entity : cells.get(y * numCellsX + x).members) {
                    var position = entity.getPosition();
                    double dx = position.x - targetX;
                    double dy = position.y - targetY;
                    if (dx * dx + dy * dy < radiusSquared) {
                        neighbors.add(entity);
                    }
                }
            }
        }
    }

    /**
     * Starts traversal of the most recently calculated neighbors.
     *
     * @return first neighbor or null
     */
    public T getFrontOfNeighbor() {
        neighborIndex = neighbors.isEmpty() ? -1 : 0;
        return neighborIndex < 0 ? null : neighbors.get(neighborIndex);
    }

    /**
     * Advances the current neighbor traversal.
     *
     * @return next neighbor or null
     */
    public T getNextOfNeighbor() {
        if (isEndOfNeighbors()) {
            return null;
        }
        return neighbors.get(++neighborIndex);
    }

    /**
     * Checks whether the neighbor traversal has reached its end, or has not been started.
     *
     * @return true if there is no next neighbor
     */
    public boolean isEndOfNeighbors() {
        return neighborIndex < 0 || neighborIndex + 1 >= neighbors.size();
    }

    /** Clears entity membership and invalidates the last query. */
    public void clearCells() {
        membership.clear();
        neighbors.clear();
        neighborIndex = -1;
        for (var cell : cells) {
            cell.members.clear();
        }
    }

    @Override
    public void render(Paint paint) {
        for (var cell : cells) {
            cell.bbox.render(paint);
        }
    }
}
