package dev.dijkstrazombies.core.occupancy;

import static org.assertj.core.api.Assertions.assertThat;

import dev.dijkstrazombies.core.world.VoxelGrid;
import org.junit.jupiter.api.Test;

class OccupancyTest {
    @Test
    void occupancyAddRemoveAndSnapshotAreConsistent() {
        var grid = new VoxelGrid(0, 0, 0, 2, 1);
        var field = new OccupancyField(grid);
        int idx = grid.index(1, 0, 1);
        field.add(idx);
        field.add(idx);
        assertThat(field.countAt(idx)).isEqualTo(2);

        field.remove(idx);
        var snapshot = field.snapshot();
        field.remove(idx);
        field.remove(idx); // must not underflow below zero

        assertThat(snapshot.countAt(idx)).isEqualTo(1);
        assertThat(field.countAt(idx)).isZero();
    }

    @Test
    void occupancySnapshotDefensivelyCopiesInputArray() {
        var grid = new VoxelGrid(0, 0, 0, 1, 1);
        int[] raw = new int[grid.voxelCount()];
        raw[0] = 3;
        var snapshot = new OccupancySnapshot(grid, raw);
        raw[0] = 99;
        assertThat(snapshot.countAt(0)).isEqualTo(3);
        assertThat(snapshot.nonZeroCellCount()).isEqualTo(1);
        assertThat(snapshot.estimatedBytes()).isLessThan(grid.voxelCount() * (long) Integer.BYTES);
        assertThat(OccupancySnapshot.empty(grid).estimatedBytes()).isZero();
    }
}
