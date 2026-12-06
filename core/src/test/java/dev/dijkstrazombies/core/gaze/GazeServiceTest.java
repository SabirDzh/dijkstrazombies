package dev.dijkstrazombies.core.gaze;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import dev.dijkstrazombies.core.config.GazeCombineMode;
import dev.dijkstrazombies.core.testutil.TestWorlds;
import dev.dijkstrazombies.core.world.VoxelGrid;
import dev.dijkstrazombies.core.world.VoxelSnapshot;
import java.util.List;
import org.junit.jupiter.api.Test;

class GazeServiceTest {
    @Test
    void doesNotRecomputeBeforeIntervalOrWithoutSignificantChange() {
        VoxelGrid grid = TestWorlds.gridFor(21, 6, 21);
        GazeService service = new GazeService(4);

        GazeMap first = service.mapFor(grid, 1, GazeTestSources.lookingAlongZ(10.5, 2.0, 10.5), 0L, false);
        assertThat(first.penaltyAt(grid.index(10, 1, 13))).isGreaterThan(5.0f);

        GazeMap beforeInterval = service.mapFor(
                grid, 1, GazeTestSources.lookingAlongZ(12.5, 2.0, 10.5), 2L, false);
        assertThat(beforeInterval).isSameAs(first);

        GazeMap unchangedAfterInterval = service.mapFor(
                grid, 1, GazeTestSources.lookingAlongZ(10.5, 2.0, 10.5), 10L, false);
        assertThat(unchangedAfterInterval).isSameAs(first);

        GazeMap minorDrift = service.mapFor(
                grid, 1, GazeTestSources.lookingAtYaw(10.7, 2.0, 10.5, 2.0), 10L, false);
        assertThat(minorDrift).isSameAs(first);

        GazeMap moved = service.mapFor(
                grid, 1, GazeTestSources.lookingAlongZ(11.3, 2.0, 10.5), 10L, false);
        assertThat(moved).isNotSameAs(first);

        GazeMap turned = service.mapFor(
                grid, 1, GazeTestSources.lookingAtYaw(11.3, 2.0, 10.5, 12.0), 15L, false);
        assertThat(turned).isNotSameAs(moved);
    }

    @Test
    void markBlockChangedAndInvalidateTriggerRecomputeAfterInterval() {
        VoxelSnapshot snapshot = TestWorlds.flatWithOpaqueWall(15, 4, 15, 7, 0, 7);
        VoxelGrid grid = snapshot.grid();
        GazeService service = new GazeService(4);

        GazeSource source = GazeTestSources.occludedAlongZ(7.5, 2.0, 2.5);
        GazeMap first = service.mapFor(snapshot, 1, source, 0L, false);
        assertThat(first.penaltyAt(grid.index(7, 1, 11))).isZero();
        assertThat(first.penaltyAt(grid.index(7, 1, 5))).isBetween(6.0f, 9.0f);

        service.markBlockChanged(7, 1, 7);

        GazeMap tooSoon = service.mapFor(snapshot, 1, source, 2L, false);
        assertThat(tooSoon).isSameAs(first);

        GazeMap recomputed = service.mapFor(snapshot, 1, source, 4L, false);
        assertThat(recomputed).isNotSameAs(first);

        GazeMap cachedAgain = service.mapFor(snapshot, 1, source, 10L, false);
        assertThat(cachedAgain).isSameAs(recomputed);

        service.invalidateAll();
        assertThat(service.cachedPlayerCount()).isZero();
        GazeMap afterInvalidate = service.mapFor(snapshot, 1, source, 10L, false);
        assertThat(afterInvalidate).isNotSameAs(recomputed);

        service.removePlayer(1);
        assertThat(service.cachedPlayerCount()).isZero();
    }

    @Test
    void sumCappedAndMaxModesCombineMultiplePlayers() {
        VoxelGrid grid = TestWorlds.gridFor(15, 4, 15);
        GazeService service = new GazeService(4);

        GazeSource src1 = GazeTestSources.lookingAlongZ(7.5, 2.0, 2.5);
        GazeSource src2 = GazeTestSources.lookingAlongZ(7.5, 2.0, 3.5);

        GazeMap sumCapped = service.combine(
                grid,
                List.of(1, 2),
                List.of(src1, src2),
                GazeCombineMode.SUM_CAPPED,
                12.0,
                0L,
                false);
        assertThat(sumCapped.penaltyAt(grid.index(7, 1, 6))).isCloseTo(12.0f, within(1e-4f));

        GazeMap maxCombined = service.combine(
                grid,
                List.of(1, 2),
                List.of(src1, src2),
                GazeCombineMode.MAX,
                18.0,
                0L,
                false);
        assertThat(maxCombined.penaltyAt(grid.index(7, 1, 6))).isLessThanOrEqualTo(9.0f);
        assertThat(maxCombined.penaltyAt(grid.index(7, 1, 6))).isGreaterThan(6.0f);
    }
}
