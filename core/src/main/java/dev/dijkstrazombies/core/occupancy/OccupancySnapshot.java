package dev.dijkstrazombies.core.occupancy;

import dev.dijkstrazombies.core.cost.OccupancyView;
import dev.dijkstrazombies.core.world.VoxelGrid;
import java.util.Objects;

/**
 * Immutable sparse snapshot of per-voxel entity occupancy counts for worker-thread evaluation.
 */
public final class OccupancySnapshot implements OccupancyView {
    private final VoxelGrid grid;
    private final SparseVoxelCounts sparse;

    public OccupancySnapshot(VoxelGrid grid, int[] counts) {
        this.grid = Objects.requireNonNull(grid, "grid");
        this.sparse = SparseVoxelCounts.fromDense(grid.voxelCount(), counts);
    }

    private OccupancySnapshot(VoxelGrid grid, SparseVoxelCounts sparse) {
        this.grid = Objects.requireNonNull(grid, "grid");
        this.sparse = Objects.requireNonNull(sparse, "sparse");
    }

    public static OccupancySnapshot empty(VoxelGrid grid) {
        Objects.requireNonNull(grid, "grid");
        return new OccupancySnapshot(grid, SparseVoxelCounts.EMPTY);
    }

    public static OccupancySnapshot fromSparse(
            VoxelGrid grid, int[] voxelIndices, int[] counts, int entryCount) {
        Objects.requireNonNull(grid, "grid");
        return new OccupancySnapshot(
                grid, SparseVoxelCounts.fromEntries(grid.voxelCount(), voxelIndices, counts, entryCount));
    }

    public VoxelGrid grid() {
        return grid;
    }

    public int nonZeroCellCount() {
        return sparse.nonZeroCellCount();
    }

    public long estimatedBytes() {
        return sparse.estimatedBytes();
    }

    @Override
    public int countAt(int index) {
        return sparse.countAt(index);
    }
}
