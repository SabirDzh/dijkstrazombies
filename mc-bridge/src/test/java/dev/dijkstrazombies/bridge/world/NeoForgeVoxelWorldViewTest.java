package dev.dijkstrazombies.bridge.world;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import dev.dijkstrazombies.core.world.PathTypeCode;
import dev.dijkstrazombies.core.world.VoxelGrid;
import dev.dijkstrazombies.core.world.VoxelSnapshot;
import org.junit.jupiter.api.Test;

class NeoForgeVoxelWorldViewTest {
    @Test
    void quantizeFloorOffsetPreservesNegativeAndPositiveFractions() {
        byte halfSlabBelow = NeoForgeVoxelWorldView.quantizeFloorOffset(63.5, 64);
        byte farmlandBelow = NeoForgeVoxelWorldView.quantizeFloorOffset(63.9375, 64);
        byte slabAtFoot = NeoForgeVoxelWorldView.quantizeFloorOffset(64.5, 64);

        assertThat(halfSlabBelow).isEqualTo((byte) -8);
        assertThat(farmlandBelow).isEqualTo((byte) -1);
        assertThat(slabAtFoot).isEqualTo((byte) 8);
        assertThat(NeoForgeVoxelWorldView.quantizeFloorOffset(Double.NaN, 64)).isZero();
        assertThat(NeoForgeVoxelWorldView.quantizeFloorOffset(0.0, 64)).isEqualTo(Byte.MIN_VALUE);
        assertThat(NeoForgeVoxelWorldView.quantizeFloorOffset(100.0, 64)).isEqualTo(Byte.MAX_VALUE);

        var grid = new VoxelGrid(0, 64, 0, 0, 0);
        var snap = new VoxelSnapshot(
                grid,
                new byte[]{PathTypeCode.WALKABLE},
                new byte[]{halfSlabBelow},
                new long[]{0L},
                PathTypeCode.defaultMalusTable(),
                1L);
        assertThat(snap.floorHeight(0)).isCloseTo(63.5, within(1e-9));
    }
}
