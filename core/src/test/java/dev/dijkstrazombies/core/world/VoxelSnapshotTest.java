package dev.dijkstrazombies.core.world;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import dev.dijkstrazombies.core.testutil.TestWorlds;
import org.junit.jupiter.api.Test;

class VoxelSnapshotTest {
    @Test
    void packedPayloadMatchesSpecMemoryModel() {
        var grid = new VoxelGrid(0, 0, 0, 32, 24);
        assertThat(grid.voxelCount()).isEqualTo(65 * 49 * 65);
        assertThat(VoxelSnapshot.estimatedSnapshotBytes(grid)).isEqualTo(2L * 207_025L + 25_880L);
        assertThat(VoxelSnapshot.estimatedPerPlayerBytes(grid)).isEqualTo(10L * 207_025L + 25_880L);
        assertThat(VoxelSnapshot.estimatedPerWorkerBytes(grid)).isEqualTo(21L * 207_025L);
        assertThat(VoxelSnapshot.estimatedWorkingSetBytes(grid)).isEqualTo(23L * 207_025L + 25_880L);
    }

    @Test
    void pathTypeCodePreservesHazardMaskAndTwentySixTypes() {
        assertThat(PathTypeCode.COUNT).isEqualTo(26);
        assertThat(PathTypeCode.BLOCKED).isZero();
        assertThat(PathTypeCode.OPEN).isEqualTo((byte) 1);
        assertThat(PathTypeCode.HAZARD_MASK).isEqualTo((byte) 0x80);

        byte flagged = PathTypeCode.withHazard(PathTypeCode.WALKABLE);
        assertThat(PathTypeCode.isHazard(flagged)).isTrue();
        assertThat(PathTypeCode.code(flagged)).isEqualTo(PathTypeCode.WALKABLE);
        assertThat(PathTypeCode.isHazard(PathTypeCode.WALKABLE)).isFalse();
    }

    @Test
    void snapshotExposesFloorHeightOpacityMalusAndDefensiveCopy() {
        var grid = new VoxelGrid(10, 64, 10, 1, 1);
        int count = grid.voxelCount();
        byte[] pathTypes = new byte[count];
        byte[] floorQ = new byte[count];
        long[] opacity = new long[(count + 63) >>> 6];
        float[] malus = PathTypeCode.defaultMalusTable();

        int idx = grid.index(10, 64, 10);
        pathTypes[idx] = PathTypeCode.withHazard(PathTypeCode.WATER);
        floorQ[idx] = 8;
        opacity[idx >>> 6] |= 1L << (idx & 63);

        int blockedIdx = grid.index(11, 64, 10);
        pathTypes[blockedIdx] = PathTypeCode.BLOCKED;
        int negativeIdx = grid.index(9, 64, 10);
        pathTypes[negativeIdx] = PathTypeCode.WALKABLE;
        floorQ[negativeIdx] = -8; // -0.5 blocks (e.g. standing on bottom slab below)

        var snapshot = new VoxelSnapshot(grid, pathTypes, floorQ, opacity, malus, 42L);
        pathTypes[idx] = PathTypeCode.BLOCKED; // caller mutation must not leak

        assertThat(snapshot.epoch()).isEqualTo(42L);
        assertThat(snapshot.pathTypeAt(idx)).isEqualTo(PathTypeCode.withHazard(PathTypeCode.WATER));
        assertThat(snapshot.pathTypeAt(10, 64, 10)).isEqualTo(PathTypeCode.withHazard(PathTypeCode.WATER));
        assertThat(snapshot.isOpaque(idx)).isTrue();
        assertThat(snapshot.isOpaque(blockedIdx)).isFalse();
        assertThat(snapshot.floorHeight(idx)).isCloseTo(64.5, within(1e-9));
        assertThat(snapshot.floorHeight(negativeIdx)).isCloseTo(63.5, within(1e-9));
        assertThat(snapshot.malus(idx)).isEqualTo(8.0f);
        assertThat(snapshot.isPassable(idx)).isTrue();
        assertThat(snapshot.isPassable(blockedIdx)).isFalse();

        var copy = snapshot.copy();
        assertThat(copy).isNotSameAs(snapshot);
        assertThat(copy.epoch()).isEqualTo(42L);
        assertThat(copy.pathTypeAt(idx)).isEqualTo(snapshot.pathTypeAt(idx));
        assertThat(copy.isOpaque(idx)).isTrue();
    }

    @Test
    void testWorldsProvideExpectedFixtures() {
        var flat = TestWorlds.flat(5, 4, 5);
        assertThat(flat.isPassable(flat.grid().index(0, 0, 0))).isTrue();
        assertThat(flat.malus(flat.grid().index(4, 3, 4))).isZero();

        var wall = TestWorlds.flatWithWall(5, 4, 5, 1, 0, 0);
        assertThat(wall.isPassable(wall.grid().index(1, 0, 0))).isFalse();

        var opaqueWall = TestWorlds.flatWithOpaqueWall(9, 3, 9, 4, 0, 4);
        for (int y = 0; y < 3; y++) {
            assertThat(opaqueWall.isOpaque(opaqueWall.grid().index(4, y, 4))).isTrue();
        }

        var glassWall = TestWorlds.flatWithTransparentWall(9, 3, 9, 4, 0, 4);
        for (int y = 0; y < 3; y++) {
            assertThat(glassWall.isOpaque(glassWall.grid().index(4, y, 4))).isFalse();
            assertThat(glassWall.isPassable(glassWall.grid().index(4, y, 4))).isFalse();
        }

        var hazard = TestWorlds.flatWithHazard(5, 3, 5, 2, 0, 2);
        assertThat(PathTypeCode.isHazard(hazard.pathTypeAt(hazard.grid().index(2, 0, 2)))).isTrue();
    }
}
