package dev.dijkstrazombies.core.cost;

/**
 * Read-only view of short-horizon trajectory reservation counts indexed by voxel id.
 */
@FunctionalInterface
public interface ReservationView {
    int countAt(int index);
}
