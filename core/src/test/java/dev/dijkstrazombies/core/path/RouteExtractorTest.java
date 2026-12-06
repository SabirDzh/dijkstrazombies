package dev.dijkstrazombies.core.path;

import static org.assertj.core.api.Assertions.assertThat;

import dev.dijkstrazombies.core.cost.TargetZone;
import dev.dijkstrazombies.core.occupancy.OccupancySnapshot;
import dev.dijkstrazombies.core.occupancy.ReservationSnapshot;
import dev.dijkstrazombies.core.testutil.TestFields;
import dev.dijkstrazombies.core.testutil.TestWorlds;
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
        assertThat(RouteExtractor.cost(field, 9)).isEqualTo(field.distField()[9]);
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
    }

    @Test
    void returnsPartialPathWhenBlockedOrTruncated() {
        var grid = TestWorlds.gridFor(6, 3, 3);
        // Build field on open flat world, then pass a snapshot blocked at x=1 (siege wall).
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
}
