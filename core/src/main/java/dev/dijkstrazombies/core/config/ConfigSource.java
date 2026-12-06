package dev.dijkstrazombies.core.config;

/**
 * Read-only configuration abstraction bridging platform config specs into {@link ConfigSnapshot}.
 */
public interface ConfigSource {
    boolean getBoolean(String path, boolean defaultValue);

    int getInt(String path, int defaultValue);

    double getDouble(String path, double defaultValue);

    String getString(String path, String defaultValue);

    boolean isLoaded();
}
