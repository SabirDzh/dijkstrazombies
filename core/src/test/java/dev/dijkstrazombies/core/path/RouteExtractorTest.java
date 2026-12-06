package dev.dijkstrazombies.core.path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import dev.dijkstrazombies.core.config.ConfigSnapshot;
import dev.dijkstrazombies.core.cost.GazeView;
import dev.dijkstrazombies.core.cost.TargetZone;
import dev.dijkstrazombies.core.field.ReverseDijkstra;
import dev.dijkstrazombies.core.occupancy.OccupancySnapshot;
import dev.dijkstrazombies.core.occupancy.ReservationSnapshot;
import dev.dijkstrazombies.core.testutil.TestFields;
import dev.dijkstrazombies.core.testutil.TestWorlds;
import dev.dijkstrazombies.core.world.PathTypeCode;
import dev.dijkstrazombies.core.world.VoxelGrid;
import dev.dijkstrazombies.core.world.VoxelSnapshot;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class RouteExtractorTest {
    @Test
    void reservationBreaksTiesWithoutOscillation() {
        var field = TestFields.linear(10, 3, 3);
        var reservations = new ReservationSnapshot(field.grid(), TestFields.countsAt(field.grid(), 4, 2));
        var out = new PathBuffer(32);
        var result = RouteExtractor.extract(
                field,
                TestWorlds.flat(10, 3, 3),
                9,
                0,
                i -> 0,
                reservations,
                TargetZone.none(),
                1.5f,
                32,
                out);
        assertThat(result.found()).isTrue();
        assertThat(out.nodes[0]).isEqualTo(9);
        assertThat(out.nodes[out.length - 1]).isZero();
        assertThat(out.nodes[1]).isNotEqualTo(4);
        assertThat(Arrays.copyOf(out.nodes, out.length)).doesNotContain(4);
        assertThat(RouteExtractor.cost(field, 9)).isEqualTo(field.distanceAt(9));
        // Detour adds 2 diagonal steps (1 + 2*sqrt(2) - 3) compared to straight 9.0f line.
        assertThat(result.cost()).isGreaterThan(9.0f);
    }

    @Test
    void occupancyDispersesAndTargetExemptionAllowsFinalStep() {
        var snapshot = TestWorlds.flat(10, 3, 3);
        var field = TestFields.linear(10, 3, 3);
        var grid = field.grid();
        int occupiedStep = grid.index(1, 0, 0);
        int goal = grid.index(0, 0, 0);

        // High occupancy on the goal neighbor still allows direct approach inside TargetZone.
        var occ = new OccupancySnapshot(grid, TestFields.countsAt(grid, occupiedStep, 4));
        var out = new PathBuffer(32);
        var zone = new TargetZone(0.5, 0.0, 0.5, 1.8);
        var result = RouteExtractor.extract(
                field,
                snapshot,
                grid.index(2, 0, 0),
                goal,
                occ,
                i -> 0,
                zone,
                1.5f,
                32,
                out);
        assertThat(result.found()).isTrue();
        assertThat(Arrays.copyOf(out.nodes, out.length)).containsExactly(
                grid.index(2, 0, 0), occupiedStep, goal);
        assertThat(result.cost()).isCloseTo(2.0f, within(1e-4f));
    }

    @Test
    void avoidsDangerFireAndGazeEvenWhenNextDistFieldIsLower() {
        // Repro: at cur=(1,0,1), neighbor n2=(2,0,1) sits inside gaze cone (+9.0) or DANGER_FIRE (+16)
        // with dist[n2]=1.0 (total cur->n2->goal = 11.0). Neighbor n1=(1,0,2) detours safely with
        // edge=1.0 and dist[n1]=4.0 (total cur->n1->goal = 5.0). Greedy dist-only pick would walk into gaze!
        var grid = TestWorlds.gridFor(9, 3, 5);
        int count = grid.voxelCount();
        byte[] types = new byte[count];
        Arrays.fill(types, PathTypeCode.OPEN);
        for (int z = 0; z < 5; z++) {
            for (int x = 0; x < 9; x++) {
                types[grid.index(x, 0, z)] = PathTypeCode.WALKABLE;
            }
        }
        // Block shortcuts so (1,0,1)->(2,0,1)->(3,0,1) is direct, while safe detour runs via z=2..3.
        int hazardCell = grid.index(2, 0, 1);
        types[hazardCell] = PathTypeCode.DANGER_FIRE; // malus = 8.0f -> direct step cur->hazard->goal costs 10.0f
        var snapshot = new VoxelSnapshot(
                grid, types, new byte[count], new long[(count + 63) >>> 6], PathTypeCode.defaultMalusTable(), 1L);

        int start = grid.index(1, 0, 1);
        int goal = grid.index(3, 0, 1);
        GazeView gaze = idx -> idx == hazardCell ? 9.0f : 0.0f;
        var fieldCosts = new CostModel(ConfigSnapshot.defaults(), true);
        var field = new ReverseDijkstra(new SearchWorkspace(grid)).compute(
                snapshot, new int[]{goal}, 1, fieldCosts, gaze, i -> 0, i -> 0,
                TargetZone.none(), 10_000, 1L, 1, 1L, 0, 0L);

        assertThat(field.distanceAt(hazardCell)).isEqualTo(1.0f);

        var out = new PathBuffer(32);
        var extractCosts = new CostModel(ConfigSnapshot.defaults(), false);
        var result = RouteExtractor.extract(
                field, snapshot, start, goal, extractCosts, gaze, i -> 0, i -> 0,
                TargetZone.none(), 32, false, out);

        assertThat(result.found()).isTrue();
        assertThat(Arrays.copyOf(out.nodes, out.length)).doesNotContain(hazardCell);
        assertThat(result.cost()).isCloseTo(field.distanceAt(start), within(1e-4f));
    }

    @Test
    void stopsAtNearestReachedSourceOnMultiSourceField() {
        var snapshot = TestWorlds.flat(11, 3, 3);
        var grid = snapshot.grid();
        int srcA = grid.index(1, 0, 1);
        int srcB = grid.index(9, 0, 1);
        var field = new ReverseDijkstra(new SearchWorkspace(grid)).compute(
                snapshot,
                new int[]{srcA, srcB},
                2,
                new CostModel(ConfigSnapshot.defaults(), true),
                i -> 0f,
                i -> 0,
                i -> 0,
                TargetZone.none(),
                10_000,
                5L,
                1,
                1L,
                0,
                0L);

        int startNearB = grid.index(7, 0, 1);
        var out = new PathBuffer(32);
        var result = RouteExtractor.extract(
                field,
                snapshot,
                startNearB,
                srcA, // explicit caller target differs from nearest cluster source srcB
                new CostModel(ConfigSnapshot.defaults(), false),
                i -> 0f,
                i -> 0,
                i -> 0,
                TargetZone.none(),
                32,
                false,
                out);

        assertThat(result.found()).isTrue();
        assertThat(RouteExtractor.reachedTarget(out)).isEqualTo(srcB);
        assertThat(result.cost()).isCloseTo(2.0f, within(1e-4f));
    }

    @Test
    void returnsPartialPathWhenBlockedOrTruncated() {
        var grid = TestWorlds.gridFor(6, 3, 3);
        var field = TestFields.linear(6, 3, 3);
        var walled = TestWorlds.flatWithOpaqueWall(6, 3, 3, 1, 0, 0);
        var out = new PathBuffer(32);
        var start = grid.index(4, 0, 0);
        var goal = grid.index(0, 0, 0);

        var partial = RouteExtractor.extract(
                field, walled, start, goal, i -> 0, i -> 0, TargetZone.none(), 1.5f, 32, out);
        assertThat(partial.found()).isFalse();
        assertThat(out.length).isGreaterThan(0);
        assertThat(out.nodes[0]).isEqualTo(start);
    }

    @Test
    void rejectsShiftedSnapshotGridWithSameVoxelCount() {
        var field = TestFields.linear(6, 3, 3);
        var g = field.grid();
        var shifted = new VoxelGrid(g.originX() + 1, g.originY(), g.originZ(), g.radiusXZ(), g.radiusY());
        int n = shifted.voxelCount();
        var mismatchedSnap = new VoxelSnapshot(
                shifted, new byte[n], new byte[n], new long[(n + 63) >>> 6], PathTypeCode.defaultMalusTable(), 1L);
        assertThatThrownBy(() -> RouteExtractor.extract(
                field, mismatchedSnap, 0, 0, i -> 0, i -> 0, TargetZone.none(), 1.5f, 32, new PathBuffer(8)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
