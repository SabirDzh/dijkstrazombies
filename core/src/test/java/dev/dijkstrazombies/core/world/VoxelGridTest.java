package dev.dijkstrazombies.core.world;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class VoxelGridTest {
    @Test
    void indexRoundTripsEveryVoxel() {
        var grid = new VoxelGrid(100, 64, -20, 2, 1);
        for (int dy = -1; dy <= 1; dy++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dx = -2; dx <= 2; dx++) {
                    int idx = grid.index(100 + dx, 64 + dy, -20 + dz);
                    assertThat(idx).isEqualTo(grid.indexRelative(dx, dy, dz));
                    assertThat(grid.worldX(idx)).isEqualTo(100 + dx);
                    assertThat(grid.worldY(idx)).isEqualTo(64 + dy);
                    assertThat(grid.worldZ(idx)).isEqualTo(-20 + dz);
                }
            }
        }
    }

    @Test
    void dimensionsAndFlatStrideMatchSpec() {
        var grid = new VoxelGrid(0, 0, 0, 2, 1);
        assertThat(grid.sideXZ()).isEqualTo(5);
        assertThat(grid.sideY()).isEqualTo(3);
        assertThat(grid.voxelCount()).isEqualTo(5 * 3 * 5);
        assertThat(grid.indexRelative(-2, -1, -2)).isZero();
        assertThat(grid.indexRelative(-1, -1, -2)).isEqualTo(1);
        assertThat(grid.indexRelative(-2, -1, -1)).isEqualTo(5);
        assertThat(grid.indexRelative(-2, 0, -2)).isEqualTo(25);
        assertThat(grid.indexRelative(2, 1, 2)).isEqualTo(grid.voxelCount() - 1);
    }

    @Test
    void throwsIndexOutOfBoundsWithCoordinatesWhenOutsideGrid() {
        var grid = new VoxelGrid(10, 20, 30, 2, 1);
        assertThat(grid.contains(12, 21, 32)).isTrue();
        assertThat(grid.contains(13, 20, 30)).isFalse();
        assertThatThrownBy(() -> grid.index(13, 20, 30))
                .isInstanceOf(IndexOutOfBoundsException.class)
                .hasMessageContaining("13");
        assertThatThrownBy(() -> grid.index(10, 22, 30))
                .isInstanceOf(IndexOutOfBoundsException.class)
                .hasMessageContaining("22");
        assertThatThrownBy(() -> grid.worldX(-1))
                .isInstanceOf(IndexOutOfBoundsException.class);
        assertThatThrownBy(() -> grid.worldY(grid.voxelCount()))
                .isInstanceOf(IndexOutOfBoundsException.class);
    }
}
