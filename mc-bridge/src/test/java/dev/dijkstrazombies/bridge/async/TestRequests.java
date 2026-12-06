package dev.dijkstrazombies.bridge.async;

import dev.dijkstrazombies.core.config.ConfigSnapshot;
import dev.dijkstrazombies.core.cost.TargetZone;
import dev.dijkstrazombies.core.path.CostModel;
import dev.dijkstrazombies.core.world.PathTypeCode;
import dev.dijkstrazombies.core.world.VoxelGrid;
import dev.dijkstrazombies.core.world.VoxelSnapshot;
import java.util.Arrays;

/**
 * Minimal deterministic request builders for async planner unit tests.
 */
public final class TestRequests {
    private TestRequests() {
    }

    public static VoxelSnapshot flatSnapshot(int radiusXZ, int radiusY) {
        var grid = new VoxelGrid(radiusXZ, radiusY, radiusXZ, radiusXZ, radiusY);
        int count = grid.voxelCount();
        byte[] pathTypes = new byte[count];
        Arrays.fill(pathTypes, PathTypeCode.OPEN);
        byte[] floorQ = new byte[count];
        long[] opacity = new long[(count + 63) >>> 6];
        return new VoxelSnapshot(grid, pathTypes, floorQ, opacity, PathTypeCode.defaultMalusTable(), 1L);
    }

    public static PlanningRequest request(long requestId) {
        var snapshot = flatSnapshot(3, 1);
        var grid = snapshot.grid();
        return new PlanningRequest(
                requestId,
                1,
                snapshot.epoch(),
                snapshot,
                grid.index(0, 0, 0),
                new int[]{grid.index(6, 0, 6)},
                ConfigSnapshot.defaults(),
                i -> 0.0f,
                i -> 0,
                i -> 0,
                TargetZone.none(),
                4_000,
                1.0f);
    }

    public static FieldRequest fieldRequest(long requestId, VoxelSnapshot snapshot, int sourceIndex) {
        return new FieldRequest(
                requestId,
                7,
                snapshot.epoch(),
                snapshot,
                new int[]{sourceIndex},
                1,
                new CostModel(ConfigSnapshot.defaults(), true),
                i -> 0.0f,
                i -> 0,
                i -> 0,
                TargetZone.none(),
                12_000,
                requestId,
                1L,
                0,
                10L);
    }
}
