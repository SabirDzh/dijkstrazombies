package dev.dijkstrazombies.bridge.config;

import static org.assertj.core.api.Assertions.assertThat;

import dev.dijkstrazombies.core.config.ConfigSnapshot;
import java.util.ArrayList;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ConfigManagerTest {
    @Test
    void reloadPublishesNewSnapshotAndIncrementsEpoch() {
        var manager = new ConfigManager();
        var observed = new ArrayList<ConfigSnapshot>();
        manager.addListener(observed::add);

        long first = manager.epoch();
        manager.onLoading(FakeConfigSource.of(Map.of("penalties.gaze.weight", 12.5)));
        long second = manager.epoch();
        assertThat(second).isGreaterThan(first);
        assertThat(manager.snapshot().gaze().weight()).isEqualTo(12.5);

        manager.onReloading(FakeConfigSource.fromDefaults(ConfigSnapshot.defaults()));
        assertThat(manager.epoch()).isGreaterThan(second);
        assertThat(manager.snapshot()).isEqualTo(ConfigSnapshot.defaults());
        assertThat(observed).hasSize(2);
    }

    @Test
    void unloadingOrUnloadedSourceDoesNotReplaceSnapshot() {
        var manager = new ConfigManager();
        var before = manager.snapshot();
        long beforeEpoch = manager.epoch();
        manager.onUnloading();
        manager.onReloading(FakeConfigSource.unloaded());
        assertThat(manager.snapshot()).isSameAs(before);
        assertThat(manager.epoch()).isEqualTo(beforeEpoch);
    }
}
