package dev.dijkstrazombies.core.field;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class PlayerClusterServiceTest {
    private final PlayerClusterService service = new PlayerClusterService();

    @Test
    void mergesNearbyPlayersTransitivelyPerDimensionUsingUnionFind() {
        List<PlayerSnapshot> players = List.of(
                new PlayerSnapshot(1, 0, 0.5, 64.0, 0.5),
                new PlayerSnapshot(2, 0, 10.5, 64.0, 0.5),
                new PlayerSnapshot(3, 0, 22.5, 64.0, 0.5),
                new PlayerSnapshot(4, 0, 100.5, 64.0, 0.5),
                new PlayerSnapshot(5, 1, 0.5, 64.0, 0.5));

        List<Cluster> clusters = service.cluster(players, 16.0);

        assertThat(clusters).hasSize(3);
        Cluster merged = clusters.stream()
                .filter(c -> c.dimensionId() == 0 && c.members().size() == 3)
                .findFirst()
                .orElseThrow();
        assertThat(merged.members()).extracting(PlayerSnapshot::playerId).containsExactly(1, 2, 3);
        assertThat(merged.centroidX()).isEqualTo(11);
        assertThat(merged.centroidY()).isEqualTo(64);
        assertThat(merged.centroidZ()).isEqualTo(0);

        assertThat(clusters)
                .filteredOn(c -> c.dimensionId() == 0 && c.members().size() == 1)
                .singleElement()
                .satisfies(c -> assertThat(c.members().get(0).playerId()).isEqualTo(4));

        assertThat(clusters)
                .filteredOn(c -> c.dimensionId() == 1)
                .singleElement()
                .satisfies(c -> assertThat(c.members().get(0).playerId()).isEqualTo(5));
    }

    @Test
    void splitsWhenPlayersSeparateOrMergeDistanceIsZero() {
        List<PlayerSnapshot> separated = List.of(
                new PlayerSnapshot(1, 0, 0.5, 64.0, 0.5),
                new PlayerSnapshot(2, 0, 10.5, 64.0, 0.5),
                new PlayerSnapshot(3, 0, 50.5, 64.0, 0.5));

        List<Cluster> split = service.cluster(separated, 16.0);
        assertThat(split).hasSize(2);
        assertThat(split.get(0).members()).extracting(PlayerSnapshot::playerId).containsExactly(1, 2);
        assertThat(split.get(1).members()).extracting(PlayerSnapshot::playerId).containsExactly(3);

        List<Cluster> disabledMerge = service.cluster(List.of(
                new PlayerSnapshot(1, 0, 0.5, 64.0, 0.5),
                new PlayerSnapshot(2, 0, 1.5, 64.0, 0.5)), 0.0);
        assertThat(disabledMerge).hasSize(2);
    }
}
