package com.tenio.engine.world;

/**
 * Per-zone timing and capacity limits.
 *
 * @param tickNanos duration of one simulation tick in nanoseconds
 * @param maxCatchUpSteps maximum steps in one advance call
 * @param commandCapacity maximum queued commands
 * @param commandsPerTick maximum commands executed in one tick
 * @param entityCapacity maximum registered entities
 * @param observerCapacity maximum concurrent replication streams
 * @param cellSize positive finite width and height of a grid cell
 * @param maxViewRadius maximum configured radius for an observer
 */
public record ZoneConfig(long tickNanos, int maxCatchUpSteps, int commandCapacity,
                         int commandsPerTick, int entityCapacity, int observerCapacity,
                         float cellSize, float maxViewRadius) {

  /**
   * Validates timing, spatial dimensions and capacity bounds.
   *
   * @param tickNanos duration of one simulation tick in nanoseconds
   * @param maxCatchUpSteps maximum steps in one advance call
   * @param commandCapacity maximum queued commands
   * @param commandsPerTick maximum commands executed in one tick
   * @param entityCapacity maximum registered entities
   * @param observerCapacity maximum concurrent replication streams
   * @param cellSize positive finite grid size
   * @param maxViewRadius maximum configured radius for an observer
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
