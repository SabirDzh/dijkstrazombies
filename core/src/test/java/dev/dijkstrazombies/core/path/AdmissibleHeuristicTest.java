package dev.dijkstrazombies.core.path;

import static dev.dijkstrazombies.core.path.TestViews.zero;
import static dev.dijkstrazombies.core.path.TestViews.zeroOcc;
import static dev.dijkstrazombies.core.path.TestViews.zeroRes;
import static org.assertj.core.api.Assertions.assertThat;

import dev.dijkstrazombies.core.config.ConfigSnapshot;
import dev.dijkstrazombies.core.cost.TargetZone;
import dev.dijkstrazombies.core.testutil.TestWorlds;
import org.junit.jupiter.api.Test;

class AdmissibleHeuristicTest {
    @Test
    void heuristicNeverExceedsAnyLegalEdgeCost() {
        var s = TestWorlds.flat(6, 6, 6);
        var grid = s.grid();
        var model = new CostModel(ConfigSnapshot.defaults(), false);
        int[] goals = {
                grid.index(0, 0, 0),
                grid.index(5, 5, 5),
                grid.index(3, 2, 4),
                grid.index(0, 5, 2)
        };
        for (int goal : goals) {
            assertThat(AdmissibleHeuristic.estimate(grid, goal, goal)).isZero();
            for (int from = 0; from < grid.voxelCount(); from++) {
                float hFrom = AdmissibleHeuristic.estimate(grid, from, goal);
                assertThat(hFrom).isGreaterThanOrEqualTo(0.0f);
                for (int dir = 0; dir < MovementRules.DIR_COUNT; dir++) {
                    for (int dy = -3; dy <= 1; dy++) {
                        int to = MovementRules.neighbor(grid, from, dir, dy);
                        if (to < 0 || !MovementRules.canStep(s, from, to, dir, dy, false)) {
                            continue;
                        }
                        float edgeCost = model.cost(s, from, to, dir, dy,
                                zero(), zeroOcc(), zeroRes(), TargetZone.none());
                        float hTo = AdmissibleHeuristic.estimate(grid, to, goal);
                        assertThat(hFrom)
                                .as("from=%d to=%d goal=%d dir=%d dy=%d", from, to, goal, dir, dy)
                                .isLessThanOrEqualTo(edgeCost + hTo);
                    }
                }
            }
        }
    }

    @Test
    void singleVerticalOrHorizontalStepsStayStrictlyAdmissible() {
        var grid = TestWorlds.flat(5, 6, 5).grid();
        int from = grid.index(2, 1, 2);
        assertThat(AdmissibleHeuristic.estimate(grid, from, grid.index(3, 1, 2))).isEqualTo(1.0f);
        assertThat(AdmissibleHeuristic.estimate(grid, from, grid.index(3, 2, 2))).isLessThanOrEqualTo(1.2f);
        assertThat(AdmissibleHeuristic.estimate(grid, from, grid.index(2, 4, 2))).isEqualTo(3.0f);
        assertThat(AdmissibleHeuristic.estimate(grid, grid.index(2, 4, 2), grid.index(2, 0, 2))).isEqualTo(2.0f);
    }
}
