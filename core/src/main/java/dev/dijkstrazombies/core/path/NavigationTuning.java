package dev.dijkstrazombies.core.path;

/**
 * Single source of truth for operational navigation tuning constants and field geometry bounds.
 */
public final class NavigationTuning {
    public static final double REPATH_TOLERANCE_BLOCKS = 1.0;
    public static final int REPATH_INTERVAL_TICKS = 10;
    public static final int LOD_REPATH_INTERVAL_TICKS = 40;

    public static final int MIN_FIELD_RADIUS = 12;
    public static final int MAX_FIELD_RADIUS = 32;
    public static final int DEFAULT_FIELD_RADIUS = 28;

    public static final int MIN_REBUILD_INTERVAL_TICKS = 2;
    public static final int MAX_REBUILD_INTERVAL_TICKS = 40;
    public static final int DEFAULT_REBUILD_INTERVAL_TICKS = 8;

    public static final int FIELD_MAX_AGE_TICKS = maxFieldAgeTicks(DEFAULT_REBUILD_INTERVAL_TICKS);
    public static final int CLUSTER_REFRESH_TICKS = 10;

    private NavigationTuning() {
    }

    /**
     * Computes dynamic field expiry age so fields remain fresh for at least a full rebuild interval
     * plus scheduling margin (e.g. default 8 ticks -> 16 ticks; 20 ticks -> 40 ticks).
     */
    public static int maxFieldAgeTicks(int rebuildIntervalTicks) {
        int clamped = Math.max(MIN_REBUILD_INTERVAL_TICKS, rebuildIntervalTicks);
        return Math.max(clamped * 2, clamped + 8);
    }
}
