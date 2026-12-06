package dev.dijkstrazombies.bridge.config;

import static org.assertj.core.api.Assertions.assertThat;

import dev.dijkstrazombies.core.config.ConfigSnapshot;
import dev.dijkstrazombies.core.config.FallbackAlgorithm;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ConfigSnapshotFactoryTest {
    @Test
    void everySpecKeyMapsToDefaultSnapshot() {
        var source = FakeConfigSource.fromDefaults(ConfigSnapshot.defaults());
        assertThat(ConfigSnapshotFactory.create(source)).isEqualTo(ConfigSnapshot.defaults());
    }

    @Test
    void sanitizesInvalidEnumsAndOutOfRangeValues() {
        var source = FakeConfigSource.of(Map.of(
                "threshold.dijkstraActivationThreshold", 10,
                "threshold.dijkstraDeactivationThreshold", 50,
                "threshold.fallbackAlgorithm", "UNKNOWN_MODE",
                "penalties.terrain.hazardExtraCost", 99.0));
        var snapshot = ConfigSnapshotFactory.create(source);
        assertThat(snapshot.threshold().dijkstraActivationThreshold()).isEqualTo(10);
        assertThat(snapshot.threshold().dijkstraDeactivationThreshold()).isEqualTo(10);
        assertThat(snapshot.threshold().fallbackAlgorithm()).isEqualTo(FallbackAlgorithm.ADMISSIBLE_A_STAR);
        assertThat(snapshot.terrain().hazardExtraCost()).isEqualTo(20.0);
    }
}
