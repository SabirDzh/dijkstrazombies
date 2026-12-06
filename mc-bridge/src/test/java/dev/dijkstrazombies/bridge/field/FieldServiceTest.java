package dev.dijkstrazombies.bridge.field;

import static org.assertj.core.api.Assertions.assertThat;

import dev.dijkstrazombies.bridge.async.FieldPlanner;
import dev.dijkstrazombies.bridge.state.GlobalOccupancyMap;
import dev.dijkstrazombies.core.config.ConfigSnapshot;
import dev.dijkstrazombies.core.field.CompletedField;
import dev.dijkstrazombies.core.field.PlayerClusterService;
import dev.dijkstrazombies.core.field.PlayerSnapshot;
import dev.dijkstrazombies.core.gaze.GazeService;
import dev.dijkstrazombies.core.gaze.GazeSource;
import dev.dijkstrazombies.core.path.NavigationTuning;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class FieldServiceTest {
    private FieldPlanner planner;

    @AfterEach
    void tearDown() {
        if (planner != null) {
            planner.shutdown();
        }
    }

    @Test
    void capsHorizontalRadiusAtThirtyTwoBlocks() {
        ConfigSnapshot cfg = TestFields.configWith(48, 4, 8, 16, 8);
        planner = new FieldPlanner(2, 16);
        AtomicReference<ConfigSnapshot> configRef = new AtomicReference<>(cfg);
        FieldService service = new FieldService(
                configRef::get,
                new GazeService(),
                new PlayerClusterService(),
                planner,
                new GlobalOccupancyMap(),
                (cluster, grid, c) -> TestFields.openSnapshot(grid, 1L));

        service.tickPlayers(0, List.of(player(1, 0, 0.5, 64.0, 0.5)), 0L);

        CompletedField field = service.fieldFor(1);
        assertThat(field).isNotNull();
        assertThat(field.grid().radiusXZ()).isEqualTo(NavigationTuning.MAX_FIELD_RADIUS);
        assertThat(field.grid().radiusY()).isEqualTo(4);
    }

    @Test
    void enforcesMaxActiveFieldsPerDimensionIndependently() {
        ConfigSnapshot cfg = TestFields.configWith(12, 4, 8, 0, 2);
        planner = new FieldPlanner(2, 16);
        AtomicReference<ConfigSnapshot> configRef = new AtomicReference<>(cfg);
        FieldService service = new FieldService(
                configRef::get,
                new GazeService(),
                new PlayerClusterService(),
                planner,
                new GlobalOccupancyMap(),
                (cluster, grid, c) -> TestFields.openSnapshot(grid, 1L));

        service.tickPlayers(0, List.of(
                player(1, 0, 0.5, 64.0, 0.5),
                player(2, 0, 100.5, 64.0, 0.5),
                player(3, 0, 200.5, 64.0, 0.5)), 0L);

        assertThat(service.activeFieldCount(0)).isEqualTo(2);
        assertThat(service.fieldFor(1)).isNotNull();
        assertThat(service.fieldFor(2)).isNotNull();
        assertThat(service.fieldFor(3)).isNull();

        service.tickPlayers(1, List.of(player(4, 1, 0.5, 64.0, 0.5)), 0L);
        assertThat(service.activeFieldCount(1)).isEqualTo(1);
        assertThat(service.fieldFor(4)).isNotNull();
    }

    @Test
    void respectsRebuildIntervalInvalidationsAndMaxAgeExpiry() {
        ConfigSnapshot cfg = TestFields.configWith(12, 4, 8, 16, 4);
        planner = new FieldPlanner(2, 16);
        AtomicReference<ConfigSnapshot> configRef = new AtomicReference<>(cfg);
        FieldService service = new FieldService(
                configRef::get,
                new GazeService(),
                new PlayerClusterService(),
                planner,
                new GlobalOccupancyMap(),
                (cluster, grid, c) -> TestFields.openSnapshot(grid, 1L));

        List<PlayerSnapshot> players = List.of(player(1, 0, 0.5, 64.0, 0.5));
        service.tickPlayers(0, players, 0L);
        CompletedField initial = service.fieldFor(1);
        assertThat(initial).isNotNull();
        assertThat(initial.builtAtTick()).isEqualTo(0L);

        service.tickPlayers(0, players, 4L);
        assertThat(service.fieldFor(1)).isSameAs(initial);

        service.tickPlayers(0, players, 8L);
        CompletedField rebuilt = service.fieldFor(1);
        assertThat(rebuilt).isNotNull();
        assertThat(rebuilt).isNotSameAs(initial);
        assertThat(rebuilt.builtAtTick()).isEqualTo(8L);

        assertThat(service.fieldFor(1, 8L + NavigationTuning.FIELD_MAX_AGE_TICKS + 1L)).isNull();

        service.onBlockChanged(2, 64, 2);
        assertThat(service.fieldFor(1)).isNull();

        service.tickPlayers(0, players, 10L);
        assertThat(service.fieldFor(1)).isNotNull();
        assertThat(service.fieldFor(1).builtAtTick()).isEqualTo(10L);

        service.invalidateAll();
        assertThat(service.fieldFor(1)).isNull();
        assertThat(service.activeFieldCount(0)).isZero();
    }

    @Test
    void fieldExpiryScalesDynamicallyWithRebuildInterval() {
        ConfigSnapshot slowRebuild = TestFields.configWith(12, 4, 20, 16, 4);
        planner = new FieldPlanner(2, 16);
        FieldService service = new FieldService(
                () -> slowRebuild,
                new GazeService(),
                new PlayerClusterService(),
                planner,
                new GlobalOccupancyMap(),
                (cluster, grid, c) -> TestFields.openSnapshot(grid, 1L));

        service.tickPlayers(0, List.of(player(1, 0, 0.5, 64.0, 0.5)), 0L);
        assertThat(service.fieldFor(1, 25L)).isNotNull(); // still fresh (< maxFieldAgeTicks(20) == 40)
        assertThat(service.fieldFor(1, 41L)).isNull();
    }

    @Test
    void incorporatesGlobalOccupancyMapIntoBuiltField() {
        ConfigSnapshot cfg = TestFields.configWith(12, 4, 8, 16, 4);
        planner = new FieldPlanner(2, 16);
        GlobalOccupancyMap occupancy = new GlobalOccupancyMap();

        FieldService emptyService = new FieldService(
                () -> cfg,
                new GazeService(),
                new PlayerClusterService(),
                planner,
                new GlobalOccupancyMap(),
                (cluster, grid, c) -> TestFields.openSnapshot(grid, 1L));
        emptyService.tickPlayers(0, List.of(player(1, 0, 0.5, 64.0, 0.5)), 0L);
        CompletedField baseline = emptyService.fieldFor(1);

        for (int entityId = 100; entityId < 104; entityId++) {
            occupancy.update(entityId, BlockPos.asLong(0, 64, -1));
        }

        FieldService crowdedService = new FieldService(
                () -> cfg,
                new GazeService(),
                new PlayerClusterService(),
                planner,
                occupancy,
                (cluster, grid, c) -> TestFields.openSnapshot(grid, 1L));
        crowdedService.tickPlayers(0, List.of(player(1, 0, 0.5, 64.0, 0.5)), 0L);
        CompletedField crowded = crowdedService.fieldFor(1);

        int idxBehindPlayer = baseline.grid().index(0, 64, -2);
        assertThat(crowded.distanceAt(idxBehindPlayer))
                .isGreaterThan(baseline.distanceAt(idxBehindPlayer));
    }

    private static PlayerSnapshot player(int id, int dim, double x, double y, double z) {
        return new PlayerSnapshot(
                id,
                dim,
                x,
                y,
                z,
                new GazeSource(x, y + 1.5, z, 0, 0, 1, 9.0, Math.toRadians(35), 26.0, 1.8, 0.40, false));
    }
}
