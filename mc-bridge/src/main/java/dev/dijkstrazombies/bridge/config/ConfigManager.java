package dev.dijkstrazombies.bridge.config;

import dev.dijkstrazombies.core.config.ConfigSnapshot;
import dev.dijkstrazombies.core.config.ConfigSource;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

/**
 * Publishes immutable {@link ConfigSnapshot} updates atomically and notifies subscribers on load/reload.
 */
public final class ConfigManager {
    public static final ConfigManager INSTANCE = new ConfigManager();

    private volatile ConfigSnapshot snapshot = ConfigSnapshot.defaults();
    private final AtomicLong epoch = new AtomicLong(0L);
    private final CopyOnWriteArrayList<Consumer<ConfigSnapshot>> listeners = new CopyOnWriteArrayList<>();

    public ConfigSnapshot snapshot() {
        return snapshot;
    }

    public long epoch() {
        return epoch.get();
    }

    public void onLoading(ConfigSource source) {
        publish(source);
    }

    public void onReloading(ConfigSource source) {
        publish(source);
    }

    public void onUnloading() {
        // Keep the last valid snapshot active while unloading; hot cycles remain consistent.
    }

    public void addListener(Consumer<ConfigSnapshot> listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
    }

    private void publish(ConfigSource source) {
        Objects.requireNonNull(source, "source");
        if (!source.isLoaded()) {
            return;
        }
        ConfigSnapshot next = ConfigSnapshotFactory.create(source).sanitized();
        this.snapshot = next;
        this.epoch.incrementAndGet();
        for (Consumer<ConfigSnapshot> listener : listeners) {
            listener.accept(next);
        }
    }
}
