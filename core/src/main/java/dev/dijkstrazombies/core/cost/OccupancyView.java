package dev.dijkstrazombies.core.cost;

/**
 * Read-only view of live entity occupancy counts indexed by voxel id.
 */
@FunctionalInterface
public interface OccupancyView {
    int countAt(int index);
}
