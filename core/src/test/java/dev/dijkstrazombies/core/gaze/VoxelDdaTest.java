package dev.dijkstrazombies.core.gaze;

import static org.assertj.core.api.Assertions.assertThat;

import dev.dijkstrazombies.core.testutil.TestWorlds;
import org.junit.jupiter.api.Test;

class VoxelDdaTest {
    @Test
    void wallOccludesButGlassAndFenceDoNot() {
        var wall = TestWorlds.flatWithOpaqueWall(9, 3, 9, 4, 0, 4);
        assertThat(VoxelDda.isOccluded(wall, 4.5, 1.5, 0.5, 4.5, 1.5, 8.5)).isTrue();

        var glass = TestWorlds.flatWithTransparentWall(9, 3, 9, 4, 0, 4);
        assertThat(VoxelDda.isOccluded(glass, 4.5, 1.5, 0.5, 4.5, 1.5, 8.5)).isFalse();
    }

    @Test
    void targetVoxelItselfIsNotTreatedAsOccluderAndSameVoxelIsClear() {
        var wall = TestWorlds.flatWithOpaqueWall(9, 3, 9, 4, 0, 4);
        // Ending inside the wall voxel itself must not self-occlude before entering it.
        assertThat(VoxelDda.isOccluded(wall, 4.5, 1.5, 0.5, 4.5, 1.5, 4.5)).isFalse();
        assertThat(VoxelDda.isOccluded(wall, 1.2, 1.2, 1.2, 1.8, 1.8, 1.8)).isFalse();
    }

    @Test
    void diagonalRayDetectsOpaquePillarAndHandlesNegativeDirections() {
        var pillar = TestWorlds.flatWithOpaqueWall(9, 3, 9, 4, 0, 4);
        assertThat(VoxelDda.isOccluded(pillar, 8.5, 1.5, 8.5, 0.5, 1.5, 0.5)).isTrue();
        assertThat(VoxelDda.isOccluded(pillar, 8.5, 1.5, 0.5, 0.5, 1.5, 0.5)).isFalse();
    }
}
