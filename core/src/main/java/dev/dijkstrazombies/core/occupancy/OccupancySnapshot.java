package dev.dijkstrazombies.core.occupancy;

import dev.dijkstrazombies.core.cost.OccupancyView;
import dev.dijkstrazombies.core.world.VoxelGrid;
import java.util.Objects;

/**
 * Immutable snapshot of per-voxel entity occupancy counts for worker-thread evaluation.
 */
public final class OccupancySnapshot implements OccupancyView {
    private final VoxelGrid grid;
    private final int[] counts;

    public OccupancySnapshot(VoxelGrid grid, int[] counts) {
        this.grid = Objects.requireNonNull(grid, "grid");
        Objects.requireNonNull(counts, "counts");
        if (counts.length != grid.voxelCount()) {
            throw new IllegalArgumentException(
                    "counts length " + counts.length + " != voxelCount " + grid.voxelCount());
        }
        this.counts = counts.clone();
    }

    public VoxelGrid grid() {
        return grid;
    }

    @Override
    public int countAt(int index) {
        return counts[index];
    }
}
