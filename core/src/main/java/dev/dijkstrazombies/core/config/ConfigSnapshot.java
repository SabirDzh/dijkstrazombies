package dev.dijkstrazombies.core.config;

import dev.dijkstrazombies.core.path.NavigationTuning;
import java.util.Objects;

/**
 * Immutable primitive configuration snapshot published atomically to pathfinding hot paths.
 */
public record ConfigSnapshot(
        General general,
        Threshold threshold,
        Gaze gaze,
        Occupancy occupancy,
        Terrain terrain,
        Field field,
        Async async,
        Multiplayer multiplayer,
        Compat compat,
        Debug debug) {

    public ConfigSnapshot {
        Objects.requireNonNull(general, "general");
        Objects.requireNonNull(threshold, "threshold");
        Objects.requireNonNull(gaze, "gaze");
        Objects.requireNonNull(occupancy, "occupancy");
        Objects.requireNonNull(terrain, "terrain");
        Objects.requireNonNull(field, "field");
        Objects.requireNonNull(async, "async");
        Objects.requireNonNull(multiplayer, "multiplayer");
        Objects.requireNonNull(compat, "compat");
        Objects.requireNonNull(debug, "debug");
    }

    /** Returns a new snapshot populated with the specification default values. */
    public static ConfigSnapshot defaults() {
        return new ConfigSnapshot(
                new General(true, true, true),
                new Threshold(5, 3, 60, 36, FallbackAlgorithm.ADMISSIBLE_A_STAR),
                new Gaze(true, 9.0, 35.0, 26.0, 1.8, 0.40, true, 4, 4.0),
                new Occupancy(true, 4.0, 4, 1.5, 12, 0.35, 0.25),
                new Terrain(0.20, 0.15, 2.0),
                new Field(
                        NavigationTuning.DEFAULT_FIELD_RADIUS,
                        18,
                        NavigationTuning.DEFAULT_REBUILD_INTERVAL_TICKS,
                        12000),
                new Async(true, 0, 250, 56, 17.5),
                new Multiplayer(16, GazeCombineMode.MAX, 18.0, 10),
                new Compat(true, 2, HostileTacticsMode.AUTO, false, true),
                new Debug(true, false));
    }

    /** Returns a copy with all numeric bounds clamped, non-finite doubles defaulted, and null enums resolved. */
    public ConfigSnapshot sanitized() {
        int activation = clampInt(threshold.dijkstraActivationThreshold(), 0, 200);
        int deactivation = Math.min(clampInt(threshold.dijkstraDeactivationThreshold(), 0, 200), activation);
        var cleanThreshold = new Threshold(
                activation,
                deactivation,
                clampInt(threshold.hysteresisCooldownTicks(), 0, 600),
                clampInt(threshold.mobCountRadius(), 12, 96),
                orDefault(threshold.fallbackAlgorithm(), FallbackAlgorithm.ADMISSIBLE_A_STAR));

        var cleanGaze = new Gaze(
                gaze.enabled(),
                sanitizeDouble(gaze.weight(), 9.0, 0.0, 100.0),
                sanitizeDouble(gaze.fovHalfAngleDegrees(), 35.0, 10.0, 85.0),
                sanitizeDouble(gaze.maxRange(), 26.0, 4.0, 64.0),
                sanitizeDouble(gaze.meleeDeadzone(), 1.8, 0.0, 5.0),
                sanitizeDouble(gaze.distanceFalloff(), 0.40, 0.0, 0.95),
                gaze.useOcclusion3dDda(),
                clampInt(gaze.updateIntervalTicks(), 1, 40),
                sanitizeDouble(gaze.yawPitchDeltaThreshold(), 4.0, 0.5, 30.0));

        var cleanOccupancy = new Occupancy(
                occupancy.enabled(),
                sanitizeDouble(occupancy.cellPenalty(), 4.0, 0.0, 50.0),
                clampInt(occupancy.maxStackCount(), 1, 16),
                sanitizeDouble(occupancy.reservationPenalty(), 1.5, 0.0, 20.0),
                clampInt(occupancy.reservationHorizon(), 0, 32),
                sanitizeDouble(occupancy.macroDampingFactor(), 0.35, 0.0, 1.0),
                sanitizeDouble(occupancy.siegeDecayWhenBlocked(), 0.25, 0.0, 1.0));

        var cleanTerrain = new Terrain(
                sanitizeDouble(terrain.jumpUpExtraCost(), 0.20, 0.0, 5.0),
                sanitizeDouble(terrain.repathStickinessMargin(), 0.15, 0.0, 0.5),
                sanitizeDouble(terrain.hazardExtraCost(), 2.0, 0.0, 20.0));

        var cleanField = new Field(
                clampInt(field.radiusHorizontal(), NavigationTuning.MIN_FIELD_RADIUS, NavigationTuning.MAX_FIELD_RADIUS),
                clampInt(field.radiusVertical(), 8, 32),
                clampInt(
                        field.rebuildIntervalTicks(),
                        NavigationTuning.MIN_REBUILD_INTERVAL_TICKS,
                        NavigationTuning.MAX_REBUILD_INTERVAL_TICKS),
                clampInt(field.maxVisitedNodesCap(), 1000, 65000));

        var cleanAsync = new Async(
                async.enabled(),
                clampInt(async.workerThreads(), 0, 16),
                clampInt(async.snapshotBudgetMicros(), 50, 2000),
                clampInt(async.lodDistanceBlocks(), 24, 128),
                sanitizeDouble(async.emergencyFallbackTps(), 17.5, 10.0, 19.5));

        var cleanMultiplayer = new Multiplayer(
                clampInt(multiplayer.clusterMergeDistance(), 0, 48),
                orDefault(multiplayer.gazeCombineMode(), GazeCombineMode.MAX),
                sanitizeDouble(multiplayer.maxCombinedGazePenalty(), 18.0, 1.0, 150.0),
                clampInt(multiplayer.maxActiveFieldsPerDim(), 1, 32));

        var cleanCompat = new Compat(
                compat.createIgnoreContraptions(),
                clampInt(compat.strictTargetMatchBlocks(), 0, 8),
                orDefault(compat.hostileTacticsMode(), HostileTacticsMode.AUTO),
                compat.guardVillagersGazeAvoidance(),
                compat.speedAdaptiveWaypoints());

        return new ConfigSnapshot(
                general,
                cleanThreshold,
                cleanGaze,
                cleanOccupancy,
                cleanTerrain,
                cleanField,
                cleanAsync,
                cleanMultiplayer,
                cleanCompat,
                debug);
    }

    private static int clampInt(int value, int min, int max) {
        return Math.min(max, Math.max(min, value));
    }

    private static double sanitizeDouble(double value, double defaultValue, double min, double max) {
        if (!Double.isFinite(value)) {
            return defaultValue;
        }
        return Math.min(max, Math.max(min, value));
    }

    private static <T> T orDefault(T value, T defaultValue) {
        return value != null ? value : defaultValue;
    }

    public record General(
            boolean enabled,
            boolean useEntityTags,
            boolean includeNonPlayerTargets) {
    }

    public record Threshold(
            int dijkstraActivationThreshold,
            int dijkstraDeactivationThreshold,
            int hysteresisCooldownTicks,
            int mobCountRadius,
            FallbackAlgorithm fallbackAlgorithm) {
    }

    public record Gaze(
            boolean enabled,
            double weight,
            double fovHalfAngleDegrees,
            double maxRange,
            double meleeDeadzone,
            double distanceFalloff,
            boolean useOcclusion3dDda,
            int updateIntervalTicks,
            double yawPitchDeltaThreshold) {
    }

    public record Occupancy(
            boolean enabled,
            double cellPenalty,
            int maxStackCount,
            double reservationPenalty,
            int reservationHorizon,
            double macroDampingFactor,
            double siegeDecayWhenBlocked) {
    }

    public record Terrain(
            double jumpUpExtraCost,
            double repathStickinessMargin,
            double hazardExtraCost) {
    }

    public record Field(
            int radiusHorizontal,
            int radiusVertical,
            int rebuildIntervalTicks,
            int maxVisitedNodesCap) {
    }

    public record Async(
            boolean enabled,
            int workerThreads,
            int snapshotBudgetMicros,
            int lodDistanceBlocks,
            double emergencyFallbackTps) {
    }

    public record Multiplayer(
            int clusterMergeDistance,
            GazeCombineMode gazeCombineMode,
            double maxCombinedGazePenalty,
            int maxActiveFieldsPerDim) {
    }

    public record Compat(
            boolean createIgnoreContraptions,
            int strictTargetMatchBlocks,
            HostileTacticsMode hostileTacticsMode,
            boolean guardVillagersGazeAvoidance,
            boolean speedAdaptiveWaypoints) {
    }

    public record Debug(
            boolean enableCommands,
            boolean enableOptionalDebugPackets) {
    }
}
