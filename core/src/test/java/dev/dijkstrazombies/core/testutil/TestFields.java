package dev.dijkstrazombies.core.testutil;

import dev.dijkstrazombies.core.config.ConfigSnapshot;
import dev.dijkstrazombies.core.cost.TargetZone;
import dev.dijkstrazombies.core.field.CompletedField;
import dev.dijkstrazombies.core.field.ReverseDijkstra;
import dev.dijkstrazombies.core.path.CostModel;
import dev.dijkstrazombies.core.path.SearchWorkspace;
import dev.dijkstrazombies.core.world.VoxelGrid;

/**
 * Deterministic {@link CompletedField} and count-array helpers for core route extraction tests.
 */
public final class TestFields {
    private TestFields() {
    }

    public static CompletedField linear(int sx, int sy, int sz) {
        var snapshot = TestWorlds.flat(sx, sy, sz);
        var grid = snapshot.grid();
        int goal = grid.index(0, 0, 0);
        var costs = new CostModel(ConfigSnapshot.defaults(), true);
        return new ReverseDijkstra(new SearchWorkspace(grid)).compute(
                snapshot,
                new int[]{goal},
                1,
                costs,
                i -> 0.0f,
                i -> 0,
                i -> 0,
                TargetZone.none(),
                grid.voxelCount(),
                1L,
                1,
                1L,
                0,
                0L);
    }

    public static int[] countsAt(VoxelGrid grid, int index, int count) {
        int[] counts = new int[grid.voxelCount()];
        counts[index] = count;
        return counts;
    }
}
