package dev.dijkstrazombies.core.occupancy;

import dev.dijkstrazombies.core.cost.ReservationView;
import dev.dijkstrazombies.core.world.VoxelGrid;
import java.util.Objects;

/**
 * Immutable sparse snapshot of per-voxel short-horizon trajectory reservation counts.
 */
public final class ReservationSnapshot implements ReservationView {
    private final VoxelGrid grid;
    private final SparseVoxelCounts sparse;

    public ReservationSnapshot(VoxelGrid grid, int[] counts) {
        this.grid = Objects.requireNonNull(grid, "grid");
        this.sparse = SparseVoxelCounts.fromDense(grid.voxelCount(), counts);
    }

    private ReservationSnapshot(VoxelGrid grid, SparseVoxelCounts sparse) {
        this.grid = Objects.requireNonNull(grid, "grid");
        this.sparse = Objects.requireNonNull(sparse, "sparse");
    }

    public static ReservationSnapshot empty(VoxelGrid grid) {
        Objects.requireNonNull(grid, "grid");
        return new ReservationSnapshot(grid, SparseVoxelCounts.EMPTY);
    }

    public static ReservationSnapshot fromSparse(
            VoxelGrid grid, int[] voxelIndices, int[] counts, int entryCount) {
        Objects.requireNonNull(grid, "grid");
        return new ReservationSnapshot(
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
