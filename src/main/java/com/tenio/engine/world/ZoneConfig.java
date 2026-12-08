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

/**
 * Per-zone timing and capacity limits.
 *
 * @param tickNanos        duration of one simulation tick in nanoseconds
 * @param maxCatchUpSteps  maximum steps in one advance call
 * @param commandCapacity  maximum queued commands
 * @param commandsPerTick  maximum commands executed in one tick
 * @param entityCapacity   maximum registered entities
 * @param observerCapacity maximum concurrent replication streams
 * @param cellSize         positive finite width and height of a grid cell
 * @param maxViewRadius    maximum configured radius for an observer
 */
public record ZoneConfig(long tickNanos, int maxCatchUpSteps, int commandCapacity,
                         int commandsPerTick, int entityCapacity, int observerCapacity,
                         float cellSize, float maxViewRadius) {

    /**
     * Validates timing, spatial dimensions and capacity bounds.
     *
     * @param tickNanos        duration of one simulation tick in nanoseconds
     * @param maxCatchUpSteps  maximum steps in one advance call
     * @param commandCapacity  maximum queued commands
     * @param commandsPerTick  maximum commands executed in one tick
     * @param entityCapacity   maximum registered entities
     * @param observerCapacity maximum concurrent replication streams
     * @param cellSize         positive finite grid size
     * @param maxViewRadius    maximum configured radius for an observer
     * @throws IllegalArgumentException if the configuration is invalid
     */
    public ZoneConfig {
        if (tickNanos <= 0 || maxCatchUpSteps <= 0 || tickNanos > Long.MAX_VALUE / maxCatchUpSteps
                || commandCapacity <= 0 || commandsPerTick <= 0 || commandsPerTick > commandCapacity
                || entityCapacity <= 0 || observerCapacity <= 0
                || !Float.isFinite(cellSize) || cellSize <= 0
                || !Float.isFinite(maxViewRadius) || maxViewRadius < 0) {
            throw new IllegalArgumentException("Invalid zone configuration");
        }
    }
}
