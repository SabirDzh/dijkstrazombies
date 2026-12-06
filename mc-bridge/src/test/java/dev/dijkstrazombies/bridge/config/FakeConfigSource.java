package dev.dijkstrazombies.bridge.config;

import dev.dijkstrazombies.core.config.ConfigSnapshot;
import dev.dijkstrazombies.core.config.ConfigSource;
import java.util.HashMap;
import java.util.Map;

/**
 * In-memory {@link ConfigSource} implementation for unit tests.
 */
public final class FakeConfigSource implements ConfigSource {
    private final Map<String, Object> values;
    private final boolean loaded;

    private FakeConfigSource(Map<String, Object> values, boolean loaded) {
        this.values = Map.copyOf(values);
        this.loaded = loaded;
    }

    public static FakeConfigSource of(Map<String, Object> values) {
        return new FakeConfigSource(values, true);
    }

    public static FakeConfigSource unloaded() {
        return new FakeConfigSource(Map.of(), false);
    }

    public static FakeConfigSource fromDefaults(ConfigSnapshot snapshot) {
        Map<String, Object> map = new HashMap<>();
        map.put("general.enabled", snapshot.general().enabled());
        map.put("general.useEntityTags", snapshot.general().useEntityTags());
        map.put("general.includeNonPlayerTargets", snapshot.general().includeNonPlayerTargets());

        map.put("threshold.dijkstraActivationThreshold", snapshot.threshold().dijkstraActivationThreshold());
        map.put("threshold.dijkstraDeactivationThreshold", snapshot.threshold().dijkstraDeactivationThreshold());
        map.put("threshold.hysteresisCooldownTicks", snapshot.threshold().hysteresisCooldownTicks());
        map.put("threshold.mobCountRadius", snapshot.threshold().mobCountRadius());
        map.put("threshold.fallbackAlgorithm", snapshot.threshold().fallbackAlgorithm().name());

        map.put("penalties.gaze.enabled", snapshot.gaze().enabled());
        map.put("penalties.gaze.weight", snapshot.gaze().weight());
        map.put("penalties.gaze.fovHalfAngleDegrees", snapshot.gaze().fovHalfAngleDegrees());
        map.put("penalties.gaze.maxRange", snapshot.gaze().maxRange());
        map.put("penalties.gaze.meleeDeadzone", snapshot.gaze().meleeDeadzone());
        map.put("penalties.gaze.distanceFalloff", snapshot.gaze().distanceFalloff());
        map.put("penalties.gaze.useOcclusion3dDda", snapshot.gaze().useOcclusion3dDda());
        map.put("penalties.gaze.updateIntervalTicks", snapshot.gaze().updateIntervalTicks());
        map.put("penalties.gaze.yawPitchDeltaThreshold", snapshot.gaze().yawPitchDeltaThreshold());

        map.put("penalties.occupancy.enabled", snapshot.occupancy().enabled());
        map.put("penalties.occupancy.cellPenalty", snapshot.occupancy().cellPenalty());
        map.put("penalties.occupancy.maxStackCount", snapshot.occupancy().maxStackCount());
        map.put("penalties.occupancy.reservationPenalty", snapshot.occupancy().reservationPenalty());
        map.put("penalties.occupancy.reservationHorizon", snapshot.occupancy().reservationHorizon());
        map.put("penalties.occupancy.macroDampingFactor", snapshot.occupancy().macroDampingFactor());
        map.put("penalties.occupancy.siegeDecayWhenBlocked", snapshot.occupancy().siegeDecayWhenBlocked());

        map.put("penalties.terrain.jumpUpExtraCost", snapshot.terrain().jumpUpExtraCost());
        map.put("penalties.terrain.repathStickinessMargin", snapshot.terrain().repathStickinessMargin());
        map.put("penalties.terrain.hazardExtraCost", snapshot.terrain().hazardExtraCost());

        map.put("performance.field.radiusHorizontal", snapshot.field().radiusHorizontal());
        map.put("performance.field.radiusVertical", snapshot.field().radiusVertical());
        map.put("performance.field.rebuildIntervalTicks", snapshot.field().rebuildIntervalTicks());
        map.put("performance.field.maxVisitedNodesCap", snapshot.field().maxVisitedNodesCap());

        map.put("performance.async.enabled", snapshot.async().enabled());
        map.put("performance.async.workerThreads", snapshot.async().workerThreads());
        map.put("performance.async.snapshotBudgetMicros", snapshot.async().snapshotBudgetMicros());
        map.put("performance.async.lodDistanceBlocks", snapshot.async().lodDistanceBlocks());
        map.put("performance.async.emergencyFallbackTps", snapshot.async().emergencyFallbackTps());

        map.put("multiplayer.clusterMergeDistance", snapshot.multiplayer().clusterMergeDistance());
        map.put("multiplayer.gazeCombineMode", snapshot.multiplayer().gazeCombineMode().name());
        map.put("multiplayer.maxCombinedGazePenalty", snapshot.multiplayer().maxCombinedGazePenalty());
        map.put("multiplayer.maxActiveFieldsPerDim", snapshot.multiplayer().maxActiveFieldsPerDim());

        map.put("compat.createIgnoreContraptions", snapshot.compat().createIgnoreContraptions());
        map.put("compat.strictTargetMatchBlocks", snapshot.compat().strictTargetMatchBlocks());
        map.put("compat.hostileTacticsMode", snapshot.compat().hostileTacticsMode().name());
        map.put("compat.guardVillagersGazeAvoidance", snapshot.compat().guardVillagersGazeAvoidance());
        map.put("compat.speedAdaptiveWaypoints", snapshot.compat().speedAdaptiveWaypoints());

        map.put("debug.enableCommands", snapshot.debug().enableCommands());
        map.put("debug.enableOptionalDebugPackets", snapshot.debug().enableOptionalDebugPackets());
        return new FakeConfigSource(map, true);
    }

    @Override
    public boolean getBoolean(String path, boolean defaultValue) {
        Object val = values.get(path);
        return val instanceof Boolean b ? b : defaultValue;
    }

    @Override
    public int getInt(String path, int defaultValue) {
        Object val = values.get(path);
        return val instanceof Number n ? n.intValue() : defaultValue;
    }

    @Override
    public double getDouble(String path, double defaultValue) {
        Object val = values.get(path);
        return val instanceof Number n ? n.doubleValue() : defaultValue;
    }

    @Override
    public String getString(String path, String defaultValue) {
        Object val = values.get(path);
        return val != null ? val.toString() : defaultValue;
    }

    @Override
    public boolean isLoaded() {
        return loaded;
    }
}
