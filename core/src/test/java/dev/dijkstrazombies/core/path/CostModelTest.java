package dev.dijkstrazombies.core.path;

import static dev.dijkstrazombies.core.path.TestViews.zero;
import static dev.dijkstrazombies.core.path.TestViews.zeroOcc;
import static dev.dijkstrazombies.core.path.TestViews.zeroRes;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.offset;

import dev.dijkstrazombies.core.config.ConfigSnapshot;
import dev.dijkstrazombies.core.cost.TargetZone;
import dev.dijkstrazombies.core.testutil.TestWorlds;
import org.junit.jupiter.api.Test;

class CostModelTest {
    @Test
    void orthogonalDiagonalAndJumpCosts() {
        var s = TestWorlds.flat(5, 4, 5);
        var c = new CostModel(ConfigSnapshot.defaults(), false);
        assertThat(c.cost(s, s.grid().index(0, 0, 0), s.grid().index(1, 0, 0), 0, 0,
                zero(), zeroOcc(), zeroRes(), TargetZone.none()))
                .isEqualTo(1.0f);
        assertThat(c.cost(s, s.grid().index(0, 0, 0), s.grid().index(1, 0, 1), 1, 0,
                zero(), zeroOcc(), zeroRes(), TargetZone.none()))
                .isCloseTo(1.4142f, offset(1e-4f));
        assertThat(c.cost(s, s.grid().index(0, 0, 0), s.grid().index(0, 1, 0), 0, 1,
                zero(), zeroOcc(), zeroRes(), TargetZone.none()))
                .isCloseTo(1.2f, offset(1e-4f));
    }

    @Test
    void targetExemptionZerosAllDynamicPenalties() {
        var s = TestWorlds.flat(5, 4, 5);
        var c = new CostModel(ConfigSnapshot.defaults(), false);
        int target = s.grid().index(2, 0, 2);
        var zone = new TargetZone(2.5, 0.0, 2.5, 1.8);
        assertThat(c.cost(s, s.grid().index(2, 0, 2), target, 0, 0,
                i -> 9f, i -> 4, i -> 2, zone)).isEqualTo(1.0f);

        int ringNeighbor = s.grid().index(3, 0, 3);
        assertThat(c.cost(s, target, ringNeighbor, 1, 0,
                i -> 9f, i -> 4, i -> 2, zone)).isCloseTo(1.4142f, offset(1e-4f));
    }

    @Test
    void fieldBuildAppliesMacroDampingCapsOccupancyAndOmitsReservations() {
        var s = TestWorlds.flat(5, 4, 5);
        var cfg = ConfigSnapshot.defaults();
        var astarCost = new CostModel(cfg, false);
        var fieldCost = new CostModel(cfg, true);
        int from = s.grid().index(0, 0, 0);
        int to = s.grid().index(1, 0, 0);

        // maxStackCount = 4, cellPenalty = 4.0 -> capped at 16.0; macroDamping = 0.35 -> 5.6
        // Reservations only apply when fieldBuild == false (individual A* / RouteExtractor).
        float direct = astarCost.cost(s, from, to, 0, 0, i -> 2.0f, i -> 10, i -> 2, TargetZone.none());
        float macro = fieldCost.cost(s, from, to, 0, 0, i -> 2.0f, i -> 10, i -> 2, TargetZone.none());
        float macroZeroRes = fieldCost.cost(s, from, to, 0, 0, i -> 2.0f, i -> 10, i -> 0, TargetZone.none());
        assertThat(direct).isCloseTo(1.0f + 2.0f + 16.0f + 3.0f, offset(1e-4f));
        assertThat(macro).isCloseTo(1.0f + 2.0f + 5.6f, offset(1e-4f));
        assertThat(macro).isEqualTo(macroZeroRes);
    }

    @Test
    void hazardBitAddsConfiguredExtraCost() {
        var s = TestWorlds.flatWithHazard(5, 3, 5, 2, 0, 2);
        var c = new CostModel(ConfigSnapshot.defaults(), false);
        int from = s.grid().index(1, 0, 2);
        int to = s.grid().index(2, 0, 2);
        assertThat(c.cost(s, from, to, 0, 0, zero(), zeroOcc(), zeroRes(), TargetZone.none()))
                .isCloseTo(1.0f + 2.0f, offset(1e-4f));
    }
}
