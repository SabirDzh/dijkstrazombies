package dev.dijkstrazombies.core.occupancy;

import dev.dijkstrazombies.core.world.VoxelGrid;
import java.util.Arrays;
import java.util.Objects;

/**
 * Mutable grid-aligned counter tracking live entities per voxel with non-negative clamping.
 */
public final class OccupancyField {
    private final VoxelGrid grid;
    private final int[] counts;

    public OccupancyField(VoxelGrid grid) {
        this.grid = Objects.requireNonNull(grid, "grid");
        this.counts = new int[grid.voxelCount()];
    }

    public VoxelGrid grid() {
        return grid;
    }

    public void add(int index) {
        counts[index]++;
    }

    public void remove(int index) {
        if (counts[index] > 0) {
            counts[index]--;
        }
    }

    public int countAt(int index) {
        return counts[index];
    }

    public void clear() {
        Arrays.fill(counts, 0);
    }

    public OccupancySnapshot snapshot() {
        return new OccupancySnapshot(grid, counts);
    }
}
