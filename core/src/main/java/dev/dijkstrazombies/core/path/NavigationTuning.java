package dev.dijkstrazombies.core.path;

/**
 * Fixed operational tuning constants not exposed as server config keys.
 */
public final class NavigationTuning {
    public static final double REPATH_TOLERANCE_BLOCKS = 1.0;
    public static final int REPATH_INTERVAL_TICKS = 10;
    public static final int LOD_REPATH_INTERVAL_TICKS = 40;
    public static final int MAX_FIELD_RADIUS = 32;
    public static final int FIELD_MAX_AGE_TICKS = 16;
    public static final int CLUSTER_REFRESH_TICKS = 10;

    private NavigationTuning() {
    }
}
