package dev.dijkstrazombies.bridge.config;

import dev.dijkstrazombies.core.config.ConfigSnapshot;
import dev.dijkstrazombies.core.config.ConfigSource;
import dev.dijkstrazombies.core.config.FallbackAlgorithm;
import dev.dijkstrazombies.core.config.GazeCombineMode;
import dev.dijkstrazombies.core.config.HostileTacticsMode;
import java.util.Locale;
import java.util.Objects;

/**
 * Translates a platform {@link ConfigSource} into a validated {@link ConfigSnapshot}.
 */
public final class ConfigSnapshotFactory {
    private ConfigSnapshotFactory() {
    }

    public static ConfigSnapshot create(ConfigSource source) {
        Objects.requireNonNull(source, "source");
        ConfigSnapshot defaults = ConfigSnapshot.defaults();
        if (!source.isLoaded()) {
            return defaults;
        }

        var dGeneral = defaults.general();
        var general = new ConfigSnapshot.General(
                source.getBoolean("general.enabled", dGeneral.enabled()),
                source.getBoolean("general.useEntityTags", dGeneral.useEntityTags()),
                source.getBoolean("general.includeNonPlayerTargets", dGeneral.includeNonPlayerTargets()));

        var dThreshold = defaults.threshold();
        var threshold = new ConfigSnapshot.Threshold(
                source.getInt("threshold.dijkstraActivationThreshold", dThreshold.dijkstraActivationThreshold()),
                source.getInt("threshold.dijkstraDeactivationThreshold", dThreshold.dijkstraDeactivationThreshold()),
                source.getInt("threshold.hysteresisCooldownTicks", dThreshold.hysteresisCooldownTicks()),
                source.getInt("threshold.mobCountRadius", dThreshold.mobCountRadius()),
                parseEnum(
                        source.getString("threshold.fallbackAlgorithm", dThreshold.fallbackAlgorithm().name()),
                        FallbackAlgorithm.class,
                        dThreshold.fallbackAlgorithm()));

        var dGaze = defaults.gaze();
        var gaze = new ConfigSnapshot.Gaze(
                source.getBoolean("penalties.gaze.enabled", dGaze.enabled()),
                source.getDouble("penalties.gaze.weight", dGaze.weight()),
                source.getDouble("penalties.gaze.fovHalfAngleDegrees", dGaze.fovHalfAngleDegrees()),
                source.getDouble("penalties.gaze.maxRange", dGaze.maxRange()),
                source.getDouble("penalties.gaze.meleeDeadzone", dGaze.meleeDeadzone()),
                source.getDouble("penalties.gaze.distanceFalloff", dGaze.distanceFalloff()),
                source.getBoolean("penalties.gaze.useOcclusion3dDda", dGaze.useOcclusion3dDda()),
                source.getInt("penalties.gaze.updateIntervalTicks", dGaze.updateIntervalTicks()),
                source.getDouble("penalties.gaze.yawPitchDeltaThreshold", dGaze.yawPitchDeltaThreshold()));

        var dOcc = defaults.occupancy();
        var occupancy = new ConfigSnapshot.Occupancy(
                source.getBoolean("penalties.occupancy.enabled", dOcc.enabled()),
                source.getDouble("penalties.occupancy.cellPenalty", dOcc.cellPenalty()),
                source.getInt("penalties.occupancy.maxStackCount", dOcc.maxStackCount()),
                source.getDouble("penalties.occupancy.reservationPenalty", dOcc.reservationPenalty()),
                source.getInt("penalties.occupancy.reservationHorizon", dOcc.reservationHorizon()),
                source.getDouble("penalties.occupancy.macroDampingFactor", dOcc.macroDampingFactor()),
                source.getDouble("penalties.occupancy.siegeDecayWhenBlocked", dOcc.siegeDecayWhenBlocked()));

        var dTerrain = defaults.terrain();
        var terrain = new ConfigSnapshot.Terrain(
                source.getDouble("penalties.terrain.jumpUpExtraCost", dTerrain.jumpUpExtraCost()),
                source.getDouble("penalties.terrain.repathStickinessMargin", dTerrain.repathStickinessMargin()),
                source.getDouble("penalties.terrain.hazardExtraCost", dTerrain.hazardExtraCost()));

        var dField = defaults.field();
        var field = new ConfigSnapshot.Field(
                source.getInt("performance.field.radiusHorizontal", dField.radiusHorizontal()),
                source.getInt("performance.field.radiusVertical", dField.radiusVertical()),
                source.getInt("performance.field.rebuildIntervalTicks", dField.rebuildIntervalTicks()),
                source.getInt("performance.field.maxVisitedNodesCap", dField.maxVisitedNodesCap()));

        var dAsync = defaults.async();
        var async = new ConfigSnapshot.Async(
                source.getBoolean("performance.async.enabled", dAsync.enabled()),
                source.getInt("performance.async.workerThreads", dAsync.workerThreads()),
                source.getInt("performance.async.snapshotBudgetMicros", dAsync.snapshotBudgetMicros()),
                source.getInt("performance.async.lodDistanceBlocks", dAsync.lodDistanceBlocks()),
                source.getDouble("performance.async.emergencyFallbackTps", dAsync.emergencyFallbackTps()));

        var dMulti = defaults.multiplayer();
        var multiplayer = new ConfigSnapshot.Multiplayer(
                source.getInt("multiplayer.clusterMergeDistance", dMulti.clusterMergeDistance()),
                parseEnum(
                        source.getString("multiplayer.gazeCombineMode", dMulti.gazeCombineMode().name()),
                        GazeCombineMode.class,
                        dMulti.gazeCombineMode()),
                source.getDouble("multiplayer.maxCombinedGazePenalty", dMulti.maxCombinedGazePenalty()),
                source.getInt("multiplayer.maxActiveFieldsPerDim", dMulti.maxActiveFieldsPerDim()));

        var dCompat = defaults.compat();
        var compat = new ConfigSnapshot.Compat(
                source.getBoolean("compat.createIgnoreContraptions", dCompat.createIgnoreContraptions()),
                source.getInt("compat.strictTargetMatchBlocks", dCompat.strictTargetMatchBlocks()),
                parseEnum(
                        source.getString("compat.hostileTacticsMode", dCompat.hostileTacticsMode().name()),
                        HostileTacticsMode.class,
                        dCompat.hostileTacticsMode()),
                source.getBoolean("compat.guardVillagersGazeAvoidance", dCompat.guardVillagersGazeAvoidance()),
                source.getBoolean("compat.speedAdaptiveWaypoints", dCompat.speedAdaptiveWaypoints()));

        var dDebug = defaults.debug();
        var debug = new ConfigSnapshot.Debug(
                source.getBoolean("debug.enableCommands", dDebug.enableCommands()),
                source.getBoolean("debug.enableOptionalDebugPackets", dDebug.enableOptionalDebugPackets()));

        return new ConfigSnapshot(
                general, threshold, gaze, occupancy, terrain, field, async, multiplayer, compat, debug)
                .sanitized();
    }

    private static <E extends Enum<E>> E parseEnum(String raw, Class<E> enumType, E fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return Enum.valueOf(enumType, raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return fallback;
        }
    }
}
