package dev.dijkstrazombies.bridge.async;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import dev.dijkstrazombies.core.config.ConfigSnapshot;
import dev.dijkstrazombies.core.cost.TargetZone;
import dev.dijkstrazombies.core.field.ReverseDijkstra;
import dev.dijkstrazombies.core.path.CostModel;
import dev.dijkstrazombies.core.path.SearchWorkspace;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class FieldPlannerTest {
    @Test
    void asyncFieldMatchesSynchronousReverseDijkstra() throws Exception {
        var snapshot = TestRequests.flatSnapshot(5, 2);
        var grid = snapshot.grid();
        int source = grid.index(5, 0, 5);
        var req = TestRequests.fieldRequest(11L, snapshot, source);

        var expected = new ReverseDijkstra(new SearchWorkspace(grid)).compute(
                snapshot,
                new int[]{source},
                1,
                new CostModel(ConfigSnapshot.defaults(), true),
                i -> 0.0f,
                i -> 0,
                i -> 0,
                TargetZone.none(),
                12_000,
                11L,
                7,
                1L,
                0,
                10L);

        var planner = new FieldPlanner(4, 16);
        assertThat(planner.isAsync()).isTrue();
        var field = planner.submit(req).get(5, TimeUnit.SECONDS);
        assertThat(field).isNotNull();
        var taken = planner.tryTake(11L);
        assertThat(taken).isSameAs(field);
        for (int i = 0; i < grid.voxelCount(); i++) {
            assertThat(taken.distField()[i]).isCloseTo(expected.distField()[i], within(1e-4f));
        }
        planner.shutdown();
    }
}
