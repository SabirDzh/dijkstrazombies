package dev.dijkstrazombies.core.cost;

/**
 * Read-only view of player gaze cone penalties indexed by voxel id.
 */
@FunctionalInterface
public interface GazeView {
    float penaltyAt(int index);
}
