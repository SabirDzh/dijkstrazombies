package dev.dijkstrazombies.bridge.field;

import dev.dijkstrazombies.core.config.ConfigSnapshot;
import dev.dijkstrazombies.core.config.FallbackAlgorithm;
import dev.dijkstrazombies.core.config.GazeCombineMode;
import dev.dijkstrazombies.core.config.HostileTacticsMode;
import dev.dijkstrazombies.core.world.PathTypeCode;
import dev.dijkstrazombies.core.world.VoxelGrid;
import dev.dijkstrazombies.core.world.VoxelSnapshot;
import java.util.Arrays;

/**
 * Shared test builders for {@link FieldSlotTest} and {@link FieldServiceTest}.
 */
final class TestFields {
    private TestFields() {
    }

    static ConfigSnapshot configWith(
            int radiusHorizontal,
            int radiusVertical,
            int rebuildIntervalTicks,
            int clusterMergeDistance,
            int maxActiveFieldsPerDim) {
        ConfigSnapshot base = ConfigSnapshot.defaults();
        return new ConfigSnapshot(
                base.general(),
                new ConfigSnapshot.Threshold(5, 3, 60, 36, FallbackAlgorithm.ADMISSIBLE_A_STAR),
                base.gaze(),
                base.occupancy(),
                base.terrain(),
                new ConfigSnapshot.Field(radiusHorizontal, radiusVertical, rebuildIntervalTicks, 65000),
                base.async(),
                new ConfigSnapshot.Multiplayer(
                        clusterMergeDistance,
                        GazeCombineMode.MAX,
                        18.0,
                        maxActiveFieldsPerDim),
                new ConfigSnapshot.Compat(true, 2, HostileTacticsMode.AUTO, false, true),
                base.debug());
    }

    static VoxelSnapshot openSnapshot(VoxelGrid grid, long epoch) {
        int count = grid.voxelCount();
        byte[] pathType = new byte[count];
        Arrays.fill(pathType, PathTypeCode.OPEN);
        int groundY = grid.originY();
        int minY = grid.originY() - grid.radiusY();
        int minX = grid.originX() - grid.radiusXZ();
        int maxX = grid.originX() + grid.radiusXZ();
        int minZ = grid.originZ() - grid.radiusXZ();
        int maxZ = grid.originZ() + grid.radiusXZ();
        for (int z = minZ; z <= maxZ; z++) {
            for (int x = minX; x <= maxX; x++) {
                for (int y = minY; y < groundY; y++) {
                    pathType[grid.index(x, y, z)] = PathTypeCode.BLOCKED;
                }
                pathType[grid.index(x, groundY, z)] = PathTypeCode.WALKABLE;
            }
        }
        byte[] floorQ = new byte[count];
        long[] opacity = new long[(count + 63) >>> 6];
        return new VoxelSnapshot(grid, pathType, floorQ, opacity, PathTypeCode.defaultMalusTable(), epoch);
    }
}
