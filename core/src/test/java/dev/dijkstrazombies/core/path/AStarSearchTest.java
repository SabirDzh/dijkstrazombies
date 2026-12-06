package dev.dijkstrazombies.core.path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import dev.dijkstrazombies.core.config.ConfigSnapshot;
import dev.dijkstrazombies.core.cost.TargetZone;
import dev.dijkstrazombies.core.testutil.ReferenceDijkstra;
import dev.dijkstrazombies.core.testutil.TestWorlds;
import org.junit.jupiter.api.Test;

class AStarSearchTest {
    @Test
    void findsOptimalPathInStraightCorridor() {
        var s = TestWorlds.flat(7, 3, 3);
        var workspace = new SearchWorkspace(s.grid());
        var search = new AStarSearch(workspace);
        var out = new PathBuffer(64);
        var result = search.find(
                s,
                s.grid().index(0, 0, 1),
                new int[]{s.grid().index(6, 0, 1)},
                1,
                new CostModel(ConfigSnapshot.defaults(), false),
                i -> 0f,
                i -> 0,
                i -> 0,
                TargetZone.none(),
                10_000,
                1.0f,
                out);
        assertThat(result.found()).isTrue();
        assertThat(result.cost()).isEqualTo(6.0f);
        assertThat(result.truncated()).isFalse();
        assertThat(out.length).isEqualTo(7);
        assertThat(out.nodes[0]).isEqualTo(s.grid().index(0, 0, 1));
        assertThat(out.nodes[out.length - 1]).isEqualTo(s.grid().index(6, 0, 1));
    }

    @Test
    void matchesReferenceDijkstraOnRandom3dMaps() {
        var costs = new CostModel(ConfigSnapshot.defaults(), false);
        for (int seed = 0; seed < 100; seed++) {
            var s = TestWorlds.random3d(seed, 9, 5, 9);
            int start = s.grid().index(0, 0, 0);
            int goal = s.grid().index(8, 0, 8);
            var ref = ReferenceDijkstra.search(s, start, goal, costs, TargetZone.none());
            var out = new PathBuffer(4096);
            var result = new AStarSearch(new SearchWorkspace(s.grid())).find(
                    s,
                    start,
                    new int[]{goal},
                    1,
                    costs,
                    i -> 0f,
                    i -> 0,
                    i -> 0,
                    TargetZone.none(),
                    20_000,
                    1.0f,
                    out);
            assertThat(result.found()).isEqualTo(ref.found());
            if (ref.found()) {
                assertThat(result.cost()).isCloseTo(ref.cost(), within(1e-3f));
                assertThat(out.nodes[0]).isEqualTo(start);
                assertThat(out.nodes[out.length - 1]).isEqualTo(goal);
            }
        }
    }

    @Test
    void admissibleAStarDetoursAroundGazeAndRespectsTruncationCap() {
        var s = TestWorlds.flat(9, 3, 5);
        var workspace = new SearchWorkspace(s.grid());
        var search = new AStarSearch(workspace);
        var costs = new CostModel(ConfigSnapshot.defaults(), false);
        int start = s.grid().index(0, 0, 2);
        int goal = s.grid().index(8, 0, 2);

        // High gaze penalty along center row z=2 makes flanking through z=0/4 strictly cheaper.
        var ref = ReferenceDijkstra.search(
                s,
                start,
                goal,
                costs,
                idx -> s.grid().worldZ(idx) == 2 ? 9.0f : 0.0f,
                i -> 0,
                i -> 0,
                TargetZone.none());

        var out = new PathBuffer(128);
        var optimal = search.find(
                s,
                start,
                new int[]{goal},
                1,
                costs,
                idx -> s.grid().worldZ(idx) == 2 ? 9.0f : 0.0f,
                i -> 0,
                i -> 0,
                TargetZone.none(),
                10_000,
                1.0f,
                out);
        assertThat(optimal.found()).isTrue();
        assertThat(optimal.cost()).isCloseTo(ref.cost(), within(1e-3f));

        // Reuse same workspace with a tight node budget -> truncated.
        var truncated = search.find(
                s,
                start,
                new int[]{goal},
                1,
                costs,
                i -> 0f,
                i -> 0,
                i -> 0,
                TargetZone.none(),
                2,
                1.0f,
                out);
        assertThat(truncated.found()).isFalse();
        assertThat(truncated.truncated()).isTrue();
        assertThat(truncated.visitedNodes()).isEqualTo(2);
    }

    @Test
    void weightedAStarFindsValidPathOnOpenGridAndReusesWorkspace() {
        var s = TestWorlds.flat(11, 3, 11);
        var workspace = new SearchWorkspace(s.grid());
        var search = new AStarSearch(workspace);
        var costs = new CostModel(ConfigSnapshot.defaults(), false);
        int start = s.grid().index(0, 0, 0);
        int goal = s.grid().index(10, 0, 10);
        var out = new PathBuffer(64);

        var weighted = search.find(
                s, start, new int[]{goal}, 1, costs, i -> 0f, i -> 0, i -> 0,
                TargetZone.none(), 10_000, 1.5f, out);
        assertThat(weighted.found()).isTrue();
        assertThat(out.nodes[0]).isEqualTo(start);
        assertThat(out.nodes[out.length - 1]).isEqualTo(goal);
    }
}
