package dev.dijkstrazombies.core.gaze;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import dev.dijkstrazombies.core.config.GazeCombineMode;
import dev.dijkstrazombies.core.testutil.TestWorlds;
import dev.dijkstrazombies.core.world.VoxelGrid;
import org.junit.jupiter.api.Test;

class GazeEvaluatorTest {
    @Test
    void gazeFallsOffWithDistanceAndConeAngle() {
        var s = TestWorlds.flat(21, 6, 21);
        var map = new GazeMap(s.grid());
        var source = new GazeSource(10.5, 2.5, 10.5, 0, 0, 1,
                9.0, Math.toRadians(35), 26.0, 1.8, 0.40, false);
        GazeEvaluator.compute(s, new GazeSource[]{source}, GazeCombineMode.MAX, 18.0, map);

        assertThat(GazeEvaluator.penaltyFor(source, 10.5, 2.5, 23.5))
                .isCloseTo(6.8207f, within(0.01f)); // d = 13, angle = 0
        assertThat(GazeEvaluator.penaltyFor(source, 10.5, 2.5, 12.4))
                .isBetween(8.5f, 9.0f);
        assertThat(GazeEvaluator.penaltyFor(source, 10.5, 2.5, 11.5))
                .isZero(); // inside meleeDeadzone (1.0 < 1.8)
        assertThat(map.penaltyAt(s.grid().index(10, 1, 12))).isCloseTo(6.9615f, within(0.01f));
        assertThat(map.penaltyAt(s.grid().index(10, 1, 4))).isZero(); // behind player

        var levelSource = new GazeSource(10.5, 2.0, 10.5, 0, 0, 1,
                9.0, Math.toRadians(35), 26.0, 1.8, 0.40, false);
        GazeEvaluator.compute(s, new GazeSource[]{levelSource}, GazeCombineMode.MAX, 18.0, map);
        assertThat(map.penaltyAt(s.grid().index(10, 1, 12))).isBetween(8.0f, 9.0f);
    }

    @Test
    void occlusionCreatesShadowBehindOpaqueWallAndCombinesModes() {
        var s = TestWorlds.flatWithOpaqueWall(15, 4, 15, 7, 0, 7);
        var map = new GazeMap(s.grid());
        var src1 = new GazeSource(7.5, 2.0, 2.5, 0, 0, 1,
                9.0, Math.toRadians(35), 26.0, 1.8, 0.40, true);
        var src2 = new GazeSource(7.5, 2.0, 3.5, 0, 0, 1,
                9.0, Math.toRadians(35), 26.0, 1.8, 0.40, true);

        GazeEvaluator.compute(s, new GazeSource[]{src1, src2}, GazeCombineMode.MAX, 18.0, map);
        assertThat(map.penaltyAt(s.grid().index(7, 1, 11))).isZero(); // in wall shadow
        assertThat(map.penaltyAt(s.grid().index(7, 1, 5))).isBetween(6.0f, 9.0f); // in front of wall

        var sumMap = new GazeMap(s.grid());
        GazeEvaluator.compute(s, new GazeSource[]{src1, src2}, GazeCombineMode.SUM_CAPPED, 12.0, sumMap);
        assertThat(sumMap.penaltyAt(s.grid().index(7, 1, 5))).isEqualTo(12.0f);
    }

    @Test
    void rejectsShiftedGridWithMatchingVoxelCount() {
        var s = TestWorlds.flat(9, 4, 9);
        var g = s.grid();
        var shifted = new VoxelGrid(
                g.originX() + 1, g.originY(), g.originZ(), g.radiusXZ(), g.radiusY());
        var mismatchedMap = new GazeMap(shifted);
        assertThat(mismatchedMap.grid().voxelCount()).isEqualTo(g.voxelCount());
        assertThatThrownBy(() -> GazeEvaluator.compute(
                s, new GazeSource[0], GazeCombineMode.MAX, 18.0, mismatchedMap))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
