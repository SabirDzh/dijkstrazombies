package dev.dijkstrazombies.core.path;

import static org.assertj.core.api.Assertions.assertThat;

import dev.dijkstrazombies.core.testutil.TestWorlds;
import dev.dijkstrazombies.core.world.PathTypeCode;
import dev.dijkstrazombies.core.world.VoxelGrid;
import dev.dijkstrazombies.core.world.VoxelSnapshot;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class MovementRulesTest {
    @Test
    void diagonalCannotCutThroughWallCorner() {
        var s = TestWorlds.flatWithWall(5, 4, 5, 1, 0, 0);
        assertThat(MovementRules.canStep(s, s.grid().index(0, 0, 0), s.grid().index(1, 0, 1), 1, 0, false))
                .isFalse();
        assertThat(MovementRules.canStep(s, s.grid().index(0, 0, 0), s.grid().index(0, 0, 1), 2, 0, false))
                .isTrue();
    }

    @Test
    void jumpUpRequiresFreeHeadroomTwoBlocksAboveOrigin() {
        var grid = new VoxelGrid(2, 2, 2, 2, 2);
        int count = grid.voxelCount();
        byte[] types = new byte[count];
        byte[] floorQ = new byte[count];
        long[] opacity = new long[(count + 63) >>> 6];
        Arrays.fill(types, PathTypeCode.OPEN);
        types[grid.index(2, 2, 2)] = PathTypeCode.BLOCKED; // ceiling at y+2 over (2, 0, 2)
        var snapshot = new VoxelSnapshot(grid, types, floorQ, opacity, PathTypeCode.defaultMalusTable(), 1L);

        int from = grid.index(2, 0, 2);
        int to = grid.index(3, 1, 2);
        assertThat(MovementRules.canStep(snapshot, from, to, 0, 1, false)).isFalse();

        int clearFrom = grid.index(1, 0, 2);
        int clearTo = grid.index(1, 1, 3);
        assertThat(MovementRules.canStep(snapshot, clearFrom, clearTo, 2, 1, false)).isTrue();
    }

    @Test
    void waterRequiresCanFloatAndFloorHeightToleranceIsEnforced() {
        var grid = new VoxelGrid(2, 2, 2, 2, 2);
        int count = grid.voxelCount();
        byte[] types = new byte[count];
        byte[] floorQ = new byte[count];
        long[] opacity = new long[(count + 63) >>> 6];
        Arrays.fill(types, PathTypeCode.OPEN);
        int waterIdx = grid.index(3, 2, 2);
        types[waterIdx] = PathTypeCode.WATER;

        // Quantized step > 0.6 at dy=0 (12/16 = 0.75 blocks) should be rejected on flat step.
        int highSlabIdx = grid.index(2, 2, 3);
        floorQ[highSlabIdx] = 12;
        int okSlabIdx = grid.index(1, 2, 2);
        floorQ[okSlabIdx] = 8; // 0.5 <= 0.6

        var snapshot = new VoxelSnapshot(grid, types, floorQ, opacity, PathTypeCode.defaultMalusTable(), 1L);
        int origin = grid.index(2, 2, 2);

        assertThat(MovementRules.canStep(snapshot, origin, waterIdx, 0, 0, false)).isFalse();
        assertThat(MovementRules.canStep(snapshot, origin, waterIdx, 0, 0, true)).isTrue();
        assertThat(MovementRules.canStep(snapshot, origin, highSlabIdx, 2, 0, false)).isFalse();
        assertThat(MovementRules.canStep(snapshot, origin, okSlabIdx, 4, 0, false)).isTrue();
        assertThat(MovementRules.neighbor(grid, origin, 0, 0)).isEqualTo(waterIdx);
        assertThat(MovementRules.neighbor(grid, grid.index(4, 2, 2), 0, 0)).isEqualTo(-1);
    }
}
