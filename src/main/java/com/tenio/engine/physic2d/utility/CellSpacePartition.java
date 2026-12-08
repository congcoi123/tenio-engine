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

package com.tenio.engine.physic2d.utility;

import com.tenio.engine.physic2d.common.BaseGameEntity;
import com.tenio.engine.physic2d.graphic.Paint;
import com.tenio.engine.physic2d.graphic.Renderable;
import com.tenio.engine.physic2d.math.Vector2;

import java.util.ArrayList;
import java.util.List;
import java.util.ListIterator;

/**
 * Divides a 2D space into a grid for proximity queries.
 *
 * <p>Call {@link #updateEntity(BaseGameEntity, Vector2)} when an entity moves.
 * Positions outside the grid use the nearest edge cell. Instances have mutable query
 * state and must be confined to one thread or externally synchronized.
 *
 * @param <T> the game entity template
 * @author sallyx (<a href="https://www.sallyx.org/sally/en/game-ai/">https://www.sallyx.org/sally/en/game-ai/</a>)
 */
public class CellSpacePartition<T extends BaseGameEntity> implements Renderable {

    /**
     * The required amount of cells in the space.
     */
    private final List<Cell<T>> cells = new ArrayList<>();
    /**
     * This is used to store any valid neighbors when an agent searches its
     * neighboring space.
     */
    private final List<T> neighbors;
    // The width and height of the world space the entities inhabit
    private final float spaceWidth;
    private final float spaceHeight;
    // The number of cells the space is going to be divided up into
    private final int numCellsX;
    private final int numCellsY;
    /**
     * This iterator will be used by the methods next and begin to traverse through
     * the above vector of neighbors.
     */
    private ListIterator<T> currNeighbor;

    /**
     * Create a new instance.
     *
     * @param width       width of 2D space
     * @param height      height of 2D space
     * @param cellsX      number of divisions horizontally
     * @param cellsY      number of divisions vertically
     * @param maxEntities maximum number of entities to partition
     */
    public CellSpacePartition(float width, float height, int cellsX, int cellsY, int maxEntities) {
        if (!Float.isFinite(width) || !Float.isFinite(height) || width <= 0 || height <= 0
                || cellsX <= 0 || cellsY <= 0 || maxEntities < 0) {
            throw new IllegalArgumentException("Invalid cell-space dimensions or capacity");
        }
        spaceWidth = width;
        spaceHeight = height;
        numCellsX = cellsX;
        numCellsY = cellsY;
        neighbors = new ArrayList<>(maxEntities);
        // calculate bounds of each cell
        float cellSizeX = width / cellsX;
        float cellSizeY = height / cellsY;

        // create the cells
        for (int y = 0; y < numCellsY; ++y) {
            for (int x = 0; x < numCellsX; ++x) {
                float left = x * cellSizeX;
                float right = left + cellSizeX;
                float top = y * cellSizeY;
                float bot = top + cellSizeY;

                cells.add(new Cell<>(left, top, right, bot));
            }
        }
    }

    /**
     * Given a 2D vector representing a position within the game world, this method
     * calculates an index into its appropriate cell.
     *
     * @param position the desired position
     * @return the index
     */
    private int getIndexByPosition(Vector2 position) {
        int x = cellCoordinate(position.x, spaceWidth, numCellsX);
        int y = cellCoordinate(position.y, spaceHeight, numCellsY);
        return y * numCellsX + x;
    }

    private static int cellCoordinate(double position, float size, int cells) {
        return Math.clamp((int) (position * cells / size), 0, cells - 1);
    }

    /**
     * Used to add the entities to the data structure adds entities to the class by
     * allocating them to the appropriate cell.
     *
     * @param entity an entity
     */
    public void addEntity(T entity) {
        int idx = getIndexByPosition(entity.getPosition());
        cells.get(idx).members.add(entity);
    }

    /**
     * Update an entity's cell by calling this from your entity's Update method
     * Checks to see if an entity has moved cells. If so the data structure is
     * updated accordingly.
     *
     * @param entity      an entity
     * @param oldPosition see {@link Vector2}
     */
    public void updateEntity(T entity, Vector2 oldPosition) {
        // if the index for the old position and the new position are not equal then
        // the entity has moved to another cell.
        int oldIdx = getIndexByPosition(oldPosition);
        int newIdx = getIndexByPosition(entity.getPosition());

        if (newIdx == oldIdx) {
            return;
        }

        // the entity has moved into another cell so delete from current cell
        // and add to new one
        cells.get(oldIdx).members.remove(entity);
        cells.get(newIdx).members.add(entity);
    }

    /**
     * This must be called to create the vector of neighbors.This method examines
     * each cell within range of the target, If the cells contain entities then they
     * are tested to see if they are situated within the target's neighborhood
     * region. If they are added to neighbor list
     * <br>
     * this method stores a target's neighbors in the neighbor vector. After you
     * have called this method use the beginning, next and end methods to iterate
     * through the vector.
     *
     * @param targetPos   see {@link Vector2}
     * @param queryRadius radius value
     */
    public void calculateNeighbors(Vector2 targetPos, float queryRadius) {
        if (!Float.isFinite(queryRadius) || queryRadius < 0) {
            throw new IllegalArgumentException("queryRadius must be finite and non-negative");
        }
        neighbors.clear();
        currNeighbor = null;

        double targetX = targetPos.x;
        double targetY = targetPos.y;
        int minX = cellCoordinate(targetX - queryRadius, spaceWidth, numCellsX);
        int maxX = cellCoordinate(targetX + queryRadius, spaceWidth, numCellsX);
        int minY = cellCoordinate(targetY - queryRadius, spaceHeight, numCellsY);
        int maxY = cellCoordinate(targetY + queryRadius, spaceHeight, numCellsY);
        double radiusSquared = (double) queryRadius * queryRadius;
        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                for (T entity : cells.get(y * numCellsX + x).members) {
                    var position = entity.getPosition();
                    double dx = (double) position.x - targetX;
                    double dy = (double) position.y - targetY;
                    if (dx * dx + dy * dy < radiusSquared) {
                        neighbors.add(entity);
                    }
                }
            }
        }
    }

    /**
     * Retrieves a reference to the entity at the front of the neighbor vector.
     *
     * @return a reference to the entity at the front of the neighbor vector
     */
    public T getFrontOfNeighbor() {
        currNeighbor = neighbors.listIterator();
        if (!currNeighbor.hasNext()) {
            return null;
        }
        return currNeighbor.next();
    }

    /**
     * Retrieves the next entity in the neighbor vector.
     *
     * @return the next entity in the neighbor vector
     */
    public T getNextOfNeighbor() {
        if (currNeighbor == null || !currNeighbor.hasNext()) {
            return null;
        }
        return currNeighbor.next();
    }

    /**
     * Check if the end of vector is found.
     *
     * @return <b>true</b> if the end of the vector is found (a zero value marks the end)
     */
    public boolean isEndOfNeighbors() {
        return (currNeighbor == null || (!currNeighbor.hasNext()));
    }

    /**
     * Clears the cells of all entities.
     */
    public void clearCells() {
        neighbors.clear();
        currNeighbor = null;
        var it = cells.listIterator();
        while (it.hasNext()) {
            it.next().members.clear();
        }
    }

    @Override
    public void render(Paint paint) {
        var curCell = cells.listIterator();
        while (curCell.hasNext()) {
            curCell.next().bbox.render(paint);
        }
    }
}
