package dev.dijkstrazombies.core.occupancy;

import static org.assertj.core.api.Assertions.assertThat;

import dev.dijkstrazombies.core.world.VoxelGrid;
import org.junit.jupiter.api.Test;

class ReservationTest {
    @Test
    void reservationReleaseNeverGoesNegative() {
        var grid = new VoxelGrid(0, 0, 0, 2, 1);
        var table = new ReservationTable(grid);
        int idx = grid.index(0, 0, 0);
        table.reserve(new int[]{idx}, 1);
        assertThat(table.countAt(idx)).isEqualTo(1);
        table.release(new int[]{idx}, 1);
        table.release(new int[]{idx}, 1);
        assertThat(table.countAt(idx)).isZero();
    }

    @Test
    void reservationHorizonTracksMultipleCellsAndIsolatesSnapshots() {
        var grid = new VoxelGrid(0, 0, 0, 2, 1);
        var table = new ReservationTable(grid);
        int a = grid.index(0, 0, 0);
        int b = grid.index(1, 0, 0);
        int c = grid.index(2, 0, 0);
        table.reserve(new int[]{a, b, c}, 2); // only first 2 reserved
        assertThat(table.countAt(a)).isEqualTo(1);
        assertThat(table.countAt(b)).isEqualTo(1);
        assertThat(table.countAt(c)).isZero();

        var snap = table.snapshot();
        table.clear();
        assertThat(snap.countAt(a)).isEqualTo(1);
        assertThat(table.countAt(a)).isZero();
    }
}
