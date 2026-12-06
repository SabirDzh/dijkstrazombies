package dev.dijkstrazombies.core.field;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import dev.dijkstrazombies.core.config.ConfigSnapshot;
import dev.dijkstrazombies.core.cost.TargetZone;
import dev.dijkstrazombies.core.path.CostModel;
import dev.dijkstrazombies.core.path.SearchWorkspace;
import dev.dijkstrazombies.core.testutil.ReferenceDijkstra;
import dev.dijkstrazombies.core.testutil.TestWorlds;
import org.junit.jupiter.api.Test;

class ReverseDijkstraTest {
    @Test
    void reverseFieldEqualsForwardDijkstraOnSameMap() {
        var s = TestWorlds.random3d(42, 11, 5, 11);
        var costs = new CostModel(ConfigSnapshot.defaults(), true);
        int goal = s.grid().index(10, 0, 10);
        var field = new ReverseDijkstra(new SearchWorkspace(s.grid())).compute(
                s,
                new int[]{goal},
                1,
                costs,
                i -> 0f,
                i -> 0,
                i -> 0,
                TargetZone.none(),
                20_000,
                1L,
                7,
                1L,
                0,
                0L);

        assertThat(field.truncated()).isFalse();
        assertThat(field.distanceAt(goal)).isZero();
        for (int i = 0; i < s.grid().voxelCount(); i++) {
            var forward = ReferenceDijkstra.search(s, i, goal, costs, TargetZone.none());
            if (forward.found()) {
                assertThat(field.distanceAt(i)).isCloseTo(forward.cost(), within(1e-3f));
            } else {
                assertThat(field.distanceAt(i)).isEqualTo(Float.POSITIVE_INFINITY);
            }
        }
    }

    @Test
    void balconyDescentIsAsymmetric() {
        var s = TestWorlds.balcony(9, 8, 9);
        int top = s.grid().index(4, 5, 4);
        int bottom = s.grid().index(5, 3, 4);
        var costs = new CostModel(ConfigSnapshot.defaults(), true);
        var workspace = new SearchWorkspace(s.grid());
        var solver = new ReverseDijkstra(workspace);

        // Goal at bottom: top can drop down to bottom (finite).
        var toBottom = solver.compute(
                s, new int[]{bottom}, 1, costs, i -> 0f, i -> 0, i -> 0,
                TargetZone.none(), 20_000, 1L, 1, 1L, 0, 0L);
        // Goal at top: bottom cannot climb 2 blocks up to top (+INF).
        var toTop = solver.compute(
                s, new int[]{top}, 1, costs, i -> 0f, i -> 0, i -> 0,
                TargetZone.none(), 20_000, 2L, 1, 1L, 0, 0L);

        assertThat(toBottom.distanceAt(top)).isFinite();
        assertThat(toTop.distanceAt(bottom)).isEqualTo(Float.POSITIVE_INFINITY);
    }

    @Test
    void distinguishesInvalidArgsFromAirborneInBoundsPlayerSource() {
        var s = TestWorlds.flat(9, 4, 9);
        var costs = new CostModel(ConfigSnapshot.defaults(), true);
        var solver = new ReverseDijkstra(new SearchWorkspace(s.grid()));

        assertThatThrownBy(() -> solver.compute(
                s, new int[]{0}, 0, costs, i -> 0f, i -> 0, i -> 0,
                TargetZone.none(), 1000, 1L, 1, 1L, 0, 0L))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> solver.compute(
                s, new int[]{s.grid().voxelCount()}, 1, costs, i -> 0f, i -> 0, i -> 0,
                TargetZone.none(), 1000, 1L, 1, 1L, 0, 0L))
                .isInstanceOf(IllegalArgumentException.class);

        // Player jumping in OPEN air (y=2) -> in bounds, 0 valid sources, not truncated, not usable.
        int airborne = s.grid().index(4, 2, 4);
        var unusable = solver.compute(
                s, new int[]{airborne}, 1, costs, i -> 0f, i -> 0, i -> 0,
                TargetZone.none(), 1000, 3L, 1, 1L, 0, 0L);
        assertThat(unusable.validSourceCount()).isZero();
        assertThat(unusable.truncated()).isFalse();
        assertThat(unusable.isUsable()).isFalse();
        assertThat(unusable.isFresh(0L, 0, 1L, 16)).isFalse();
        assertThat(unusable.distanceAt(s.grid().index(4, 0, 4))).isEqualTo(Float.POSITIVE_INFINITY);
    }

    @Test
    void completedFieldValidatesGridAndIsolatesDistanceBuffer() {
        var g = new dev.dijkstrazombies.core.world.VoxelGrid(0, 0, 0, 2, 1);
        float[] buf = new float[g.voxelCount()];
        buf[0] = 0.0f;
        var field = new CompletedField(1L, 1, 1L, 0, g, buf, 0L, 1, false, 1);
        buf[0] = 999.0f;
        assertThat(field.distanceAt(0)).isZero();

        assertThatThrownBy(() -> new CompletedField(1L, 1, 1L, 0, null, new float[1], 0L, 0, false, 0))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new CompletedField(1L, 1, 1L, 0, g, new float[1], 0L, 0, false, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void supportsMultipleSourcesAndChecksFreshnessAndTruncation() {
        var s = TestWorlds.flat(9, 3, 9);
        var costs = new CostModel(ConfigSnapshot.defaults(), true);
        var solver = new ReverseDijkstra(new SearchWorkspace(s.grid()));
        int srcA = s.grid().index(1, 0, 1);
        int srcB = s.grid().index(7, 0, 7);

        var multi = solver.compute(
                s, new int[]{srcA, srcB}, 2, costs, i -> 0f, i -> 0, i -> 0,
                TargetZone.none(), 20_000, 10L, 1, 5L, 3, 100L);
        assertThat(multi.distanceAt(srcA)).isZero();
        assertThat(multi.distanceAt(srcB)).isZero();
        assertThat(multi.distanceAt(s.grid().index(2, 0, 1))).isEqualTo(1.0f);
        assertThat(multi.distanceAt(s.grid().index(6, 0, 7))).isEqualTo(1.0f);

        assertThat(multi.isFresh(110L, 3, 5L, 16)).isTrue();
        assertThat(multi.isFresh(117L, 3, 5L, 16)).isFalse(); // too old
        assertThat(multi.isFresh(110L, 4, 5L, 16)).isFalse(); // wrong dimension
        assertThat(multi.isFresh(110L, 3, 6L, 16)).isFalse(); // wrong epoch
        assertThat(multi.isFresh(99L, 3, 5L, 16)).isFalse();  // before builtAtTick

        var truncated = solver.compute(
                s, new int[]{srcA}, 1, costs, i -> 0f, i -> 0, i -> 0,
                TargetZone.none(), 3, 11L, 1, 5L, 3, 100L);
        assertThat(truncated.truncated()).isTrue();
        assertThat(truncated.visitedNodes()).isEqualTo(3);
        assertThat(truncated.isFresh(100L, 3, 5L, 16)).isFalse();
    }
}
