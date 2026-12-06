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
    void diagonalCannotCutThroughWallCornerAtFeetOrHead() {
        var s = TestWorlds.flatWithWall(5, 4, 5, 1, 0, 0);
        assertThat(MovementRules.canStep(s, s.grid().index(0, 0, 0), s.grid().index(1, 0, 1), 1, 0, false))
                .isFalse();
        assertThat(MovementRules.canStep(s, s.grid().index(0, 0, 0), s.grid().index(0, 0, 1), 2, 0, false))
                .isTrue();

        var headCorner = TestWorlds.flatWithWall(5, 4, 5, 1, 1, 0);
        assertThat(MovementRules.canStep(
                headCorner,
                headCorner.grid().index(0, 0, 0),
                headCorner.grid().index(1, 0, 1),
                1,
                0,
                false))
                .isFalse();
    }

    @Test
    void rejectsOneBlockHighGapOnFlatStep() {
        var grid = new VoxelGrid(2, 2, 2, 2, 2);
        byte[] types = new byte[grid.voxelCount()];
        Arrays.fill(types, PathTypeCode.OPEN);
        types[grid.index(2, 1, 2)] = PathTypeCode.WALKABLE;
        types[grid.index(3, 1, 2)] = PathTypeCode.WALKABLE;
        types[grid.index(3, 2, 2)] = PathTypeCode.BLOCKED; // 1-block-tall opening at (3,1,2)
        var snapshot = snapshotOf(grid, types, new byte[grid.voxelCount()]);

        assertThat(MovementRules.canStep(
                snapshot, grid.index(2, 1, 2), grid.index(3, 1, 2), 0, 0, false)).isFalse();
    }

    @Test
    void jumpUpRequiresFreeHeadroomAboveOriginAndDestination() {
        var grid = new VoxelGrid(2, 2, 2, 2, 2);
        byte[] types = new byte[grid.voxelCount()];
        Arrays.fill(types, PathTypeCode.OPEN);
        types[grid.index(2, 0, 2)] = PathTypeCode.WALKABLE;
        types[grid.index(3, 1, 2)] = PathTypeCode.WALKABLE;
        types[grid.index(2, 2, 2)] = PathTypeCode.BLOCKED; // ceiling at fy+2 above origin

        types[grid.index(1, 0, 2)] = PathTypeCode.WALKABLE;
        types[grid.index(1, 1, 3)] = PathTypeCode.WALKABLE;

        types[grid.index(0, 0, 2)] = PathTypeCode.WALKABLE;
        types[grid.index(0, 1, 3)] = PathTypeCode.WALKABLE;
        types[grid.index(0, 2, 3)] = PathTypeCode.BLOCKED; // ceiling at ty+1 above destination

        var snapshot = snapshotOf(grid, types, new byte[grid.voxelCount()]);

        assertThat(MovementRules.canStep(snapshot, grid.index(2, 0, 2), grid.index(3, 1, 2), 0, 1, false))
                .isFalse();
        assertThat(MovementRules.canStep(snapshot, grid.index(1, 0, 2), grid.index(1, 1, 3), 2, 1, false))
                .isTrue();
        assertThat(MovementRules.canStep(snapshot, grid.index(0, 0, 2), grid.index(0, 1, 3), 2, 1, false))
                .isFalse();
    }

    @Test
    void openMidAirCannotSubstituteForGroundAcrossChasm() {
        var grid = new VoxelGrid(3, 2, 3, 3, 2);
        byte[] types = new byte[grid.voxelCount()];
        Arrays.fill(types, PathTypeCode.OPEN);
        types[grid.index(0, 1, 1)] = PathTypeCode.WALKABLE;
        types[grid.index(4, 1, 1)] = PathTypeCode.WALKABLE;
        // (1,1,1), (2,1,1), (3,1,1) are OPEN air over a 3-block pit.
        var snapshot = snapshotOf(grid, types, new byte[grid.voxelCount()]);

        assertThat(MovementRules.isStandable(snapshot, grid.index(1, 1, 1), false)).isFalse();
        assertThat(MovementRules.isHeadClear(snapshot, grid.index(1, 1, 1))).isTrue();
        assertThat(MovementRules.canStep(
                snapshot, grid.index(0, 1, 1), grid.index(1, 1, 1), 0, 0, false)).isFalse();
    }

    @Test
    void dropRequiresClearShaftUntilFirstStandableLanding() {
        var grid = new VoxelGrid(2, 3, 2, 2, 3);
        byte[] types = new byte[grid.voxelCount()];
        Arrays.fill(types, PathTypeCode.OPEN);
        types[grid.index(1, 4, 2)] = PathTypeCode.WALKABLE;
        types[grid.index(2, 1, 2)] = PathTypeCode.WALKABLE; // -3 drop landing

        var clear = snapshotOf(grid, types, new byte[grid.voxelCount()]);
        assertThat(MovementRules.canStep(
                clear, grid.index(1, 4, 2), grid.index(2, 1, 2), 0, -3, false)).isTrue();
        assertThat(MovementRules.canStep(
                clear, grid.index(1, 4, 2), grid.index(2, 0, 2), 0, -4, false)).isFalse();

        // Intermediate blocked overhang or standable shelf stops the -3 fall.
        byte[] midShelf = types.clone();
        midShelf[grid.index(2, 3, 2)] = PathTypeCode.WALKABLE;
        var blockedDrop = snapshotOf(grid, midShelf, new byte[grid.voxelCount()]);
        assertThat(MovementRules.canStep(
                blockedDrop, grid.index(1, 4, 2), grid.index(2, 1, 2), 0, -3, false)).isFalse();
        assertThat(MovementRules.canStep(
                blockedDrop, grid.index(1, 4, 2), grid.index(2, 3, 2), 0, -1, false)).isTrue();
    }

    @Test
    void waterRequiresCanFloatAndFloorHeightToleranceIsEnforced() {
        var grid = new VoxelGrid(2, 2, 2, 2, 2);
        byte[] types = new byte[grid.voxelCount()];
        byte[] floorQ = new byte[grid.voxelCount()];
        Arrays.fill(types, PathTypeCode.OPEN);

        int origin = grid.index(2, 2, 2);
        int waterIdx = grid.index(3, 2, 2);
        int highSlabIdx = grid.index(2, 2, 3);
        int okSlabIdx = grid.index(1, 2, 2);

        types[origin] = PathTypeCode.WALKABLE;
        types[waterIdx] = PathTypeCode.WATER;
        types[highSlabIdx] = PathTypeCode.WALKABLE;
        floorQ[highSlabIdx] = 12; // 0.75 > 0.6
        types[okSlabIdx] = PathTypeCode.WALKABLE;
        floorQ[okSlabIdx] = 8; // 0.5 <= 0.6

        var snapshot = snapshotOf(grid, types, floorQ);

        assertThat(MovementRules.canStep(snapshot, origin, waterIdx, 0, 0, false)).isFalse();
        assertThat(MovementRules.canStep(snapshot, origin, waterIdx, 0, 0, true)).isTrue();
        assertThat(MovementRules.canStep(snapshot, origin, highSlabIdx, 2, 0, false)).isFalse();
        assertThat(MovementRules.canStep(snapshot, origin, okSlabIdx, 4, 0, false)).isTrue();
        assertThat(MovementRules.neighbor(grid, origin, 0, 0)).isEqualTo(waterIdx);
        assertThat(MovementRules.neighbor(grid, grid.index(4, 2, 2), 0, 0)).isEqualTo(-1);
    }

    private static VoxelSnapshot snapshotOf(VoxelGrid grid, byte[] types, byte[] floorQ) {
        long[] opacity = new long[(grid.voxelCount() + 63) >>> 6];
        return new VoxelSnapshot(grid, types, floorQ, opacity, PathTypeCode.defaultMalusTable(), 1L);
    }
}
