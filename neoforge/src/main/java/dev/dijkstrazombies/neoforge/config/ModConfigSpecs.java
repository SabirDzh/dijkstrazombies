package dev.dijkstrazombies.neoforge.config;

import dev.dijkstrazombies.core.config.ConfigSnapshot;
import dev.dijkstrazombies.core.config.ConfigSource;
import dev.dijkstrazombies.core.config.FallbackAlgorithm;
import dev.dijkstrazombies.core.config.GazeCombineMode;
import dev.dijkstrazombies.core.config.HostileTacticsMode;
import dev.dijkstrazombies.core.path.NavigationTuning;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * NeoForge server and optional client debug configuration specifications.
 */
public final class ModConfigSpecs {
    public static final ModConfigSpec SERVER_SPEC;
    public static final ModConfigSpec CLIENT_SPEC;

    static {
        ConfigSnapshot defaults = ConfigSnapshot.defaults();
        var serverBuilder = new ModConfigSpec.Builder();

        serverBuilder.push("general");
        serverBuilder.define("enabled", defaults.general().enabled());
        serverBuilder.define("useEntityTags", defaults.general().useEntityTags());
        serverBuilder.define("includeNonPlayerTargets", defaults.general().includeNonPlayerTargets());
        serverBuilder.pop();

        serverBuilder.push("threshold");
        serverBuilder.defineInRange(
                "dijkstraActivationThreshold", defaults.threshold().dijkstraActivationThreshold(), 0, 200);
        serverBuilder.defineInRange(
                "dijkstraDeactivationThreshold", defaults.threshold().dijkstraDeactivationThreshold(), 0, 200);
        serverBuilder.defineInRange(
                "hysteresisCooldownTicks", defaults.threshold().hysteresisCooldownTicks(), 0, 600);
        serverBuilder.defineInRange("mobCountRadius", defaults.threshold().mobCountRadius(), 12, 96);
        serverBuilder.defineEnum("fallbackAlgorithm", FallbackAlgorithm.ADMISSIBLE_A_STAR);
        serverBuilder.pop();

        serverBuilder.push("penalties");
        serverBuilder.push("gaze");
        serverBuilder.define("enabled", defaults.gaze().enabled());
        serverBuilder.defineInRange("weight", defaults.gaze().weight(), 0.0, 100.0);
        serverBuilder.defineInRange("fovHalfAngleDegrees", defaults.gaze().fovHalfAngleDegrees(), 10.0, 85.0);
        serverBuilder.defineInRange("maxRange", defaults.gaze().maxRange(), 4.0, 64.0);
        serverBuilder.defineInRange("meleeDeadzone", defaults.gaze().meleeDeadzone(), 0.0, 5.0);
        serverBuilder.defineInRange("distanceFalloff", defaults.gaze().distanceFalloff(), 0.0, 0.95);
        serverBuilder.define("useOcclusion3dDda", defaults.gaze().useOcclusion3dDda());
        serverBuilder.defineInRange("updateIntervalTicks", defaults.gaze().updateIntervalTicks(), 1, 40);
        serverBuilder.defineInRange("yawPitchDeltaThreshold", defaults.gaze().yawPitchDeltaThreshold(), 0.5, 30.0);
        serverBuilder.pop();

        serverBuilder.push("occupancy");
        serverBuilder.define("enabled", defaults.occupancy().enabled());
        serverBuilder.defineInRange("cellPenalty", defaults.occupancy().cellPenalty(), 0.0, 50.0);
        serverBuilder.defineInRange("maxStackCount", defaults.occupancy().maxStackCount(), 1, 16);
        serverBuilder.defineInRange("reservationPenalty", defaults.occupancy().reservationPenalty(), 0.0, 20.0);
        serverBuilder.defineInRange("reservationHorizon", defaults.occupancy().reservationHorizon(), 0, 32);
        serverBuilder.defineInRange("macroDampingFactor", defaults.occupancy().macroDampingFactor(), 0.0, 1.0);
        serverBuilder.defineInRange("siegeDecayWhenBlocked", defaults.occupancy().siegeDecayWhenBlocked(), 0.0, 1.0);
        serverBuilder.pop();

        serverBuilder.push("terrain");
        serverBuilder.defineInRange("jumpUpExtraCost", defaults.terrain().jumpUpExtraCost(), 0.0, 5.0);
        serverBuilder.defineInRange("repathStickinessMargin", defaults.terrain().repathStickinessMargin(), 0.0, 0.5);
        serverBuilder.defineInRange("hazardExtraCost", defaults.terrain().hazardExtraCost(), 0.0, 20.0);
        serverBuilder.pop();
        serverBuilder.pop();

        serverBuilder.push("performance");
        serverBuilder.push("field");
        serverBuilder.defineInRange(
                "radiusHorizontal",
                defaults.field().radiusHorizontal(),
                NavigationTuning.MIN_FIELD_RADIUS,
                NavigationTuning.MAX_FIELD_RADIUS);
        serverBuilder.defineInRange("radiusVertical", defaults.field().radiusVertical(), 8, 32);
        serverBuilder.defineInRange(
                "rebuildIntervalTicks",
                defaults.field().rebuildIntervalTicks(),
                NavigationTuning.MIN_REBUILD_INTERVAL_TICKS,
                NavigationTuning.MAX_REBUILD_INTERVAL_TICKS);
        serverBuilder.defineInRange("maxVisitedNodesCap", defaults.field().maxVisitedNodesCap(), 1000, 65000);
        serverBuilder.pop();

        serverBuilder.push("async");
        serverBuilder.define("enabled", defaults.async().enabled());
        serverBuilder.defineInRange("workerThreads", defaults.async().workerThreads(), 0, 16);
        serverBuilder.defineInRange("snapshotBudgetMicros", defaults.async().snapshotBudgetMicros(), 50, 2000);
        serverBuilder.defineInRange("lodDistanceBlocks", defaults.async().lodDistanceBlocks(), 24, 128);
        serverBuilder.defineInRange("emergencyFallbackTps", defaults.async().emergencyFallbackTps(), 10.0, 19.5);
        serverBuilder.pop();
        serverBuilder.pop();

        serverBuilder.push("multiplayer");
        serverBuilder.defineInRange("clusterMergeDistance", defaults.multiplayer().clusterMergeDistance(), 0, 48);
        serverBuilder.defineEnum("gazeCombineMode", GazeCombineMode.MAX);
        serverBuilder.defineInRange(
                "maxCombinedGazePenalty", defaults.multiplayer().maxCombinedGazePenalty(), 1.0, 150.0);
        serverBuilder.defineInRange("maxActiveFieldsPerDim", defaults.multiplayer().maxActiveFieldsPerDim(), 1, 32);
        serverBuilder.pop();

        serverBuilder.push("compat");
        serverBuilder.define("createIgnoreContraptions", defaults.compat().createIgnoreContraptions());
        serverBuilder.defineInRange("strictTargetMatchBlocks", defaults.compat().strictTargetMatchBlocks(), 0, 8);
        serverBuilder.defineEnum("hostileTacticsMode", HostileTacticsMode.AUTO);
        serverBuilder.define("guardVillagersGazeAvoidance", defaults.compat().guardVillagersGazeAvoidance());
        serverBuilder.define("speedAdaptiveWaypoints", defaults.compat().speedAdaptiveWaypoints());
        serverBuilder.pop();

        serverBuilder.push("debug");
        serverBuilder.define("enableCommands", defaults.debug().enableCommands());
        serverBuilder.define("enableOptionalDebugPackets", defaults.debug().enableOptionalDebugPackets());
        serverBuilder.pop();

        SERVER_SPEC = serverBuilder.build();

        var clientBuilder = new ModConfigSpec.Builder();
        clientBuilder.push("debug");
        clientBuilder.push("client");
        clientBuilder.defineInRange("gazeColor", 0x66FF4444, Integer.MIN_VALUE, Integer.MAX_VALUE);
        clientBuilder.defineInRange("pathColor", 0xAA33CCFF, Integer.MIN_VALUE, Integer.MAX_VALUE);
        clientBuilder.defineInRange("fieldColor", 0x6644FF88, Integer.MIN_VALUE, Integer.MAX_VALUE);
        clientBuilder.pop();
        clientBuilder.pop();
        CLIENT_SPEC = clientBuilder.build();
    }

    private ModConfigSpecs() {
    }

    public static ConfigSource asConfigSource() {
        return ServerSpecSource.INSTANCE;
    }

    private enum ServerSpecSource implements ConfigSource {
        INSTANCE;

        @Override
        public boolean getBoolean(String path, boolean defaultValue) {
            if (!SERVER_SPEC.isLoaded()) {
                return defaultValue;
            }
            ModConfigSpec.ConfigValue<?> value = SERVER_SPEC.getValues().get(path);
            if (value == null) {
                return defaultValue;
            }
            Object raw = value.get();
            return raw instanceof Boolean b ? b : defaultValue;
        }

        @Override
        public int getInt(String path, int defaultValue) {
            if (!SERVER_SPEC.isLoaded()) {
                return defaultValue;
            }
            ModConfigSpec.ConfigValue<?> value = SERVER_SPEC.getValues().get(path);
            if (value == null) {
                return defaultValue;
            }
            Object raw = value.get();
            return raw instanceof Number n ? n.intValue() : defaultValue;
        }

        @Override
        public double getDouble(String path, double defaultValue) {
            if (!SERVER_SPEC.isLoaded()) {
                return defaultValue;
            }
            ModConfigSpec.ConfigValue<?> value = SERVER_SPEC.getValues().get(path);
            if (value == null) {
                return defaultValue;
            }
            Object raw = value.get();
            return raw instanceof Number n ? n.doubleValue() : defaultValue;
        }

        @Override
        public String getString(String path, String defaultValue) {
            if (!SERVER_SPEC.isLoaded()) {
                return defaultValue;
            }
            ModConfigSpec.ConfigValue<?> value = SERVER_SPEC.getValues().get(path);
            if (value == null) {
                return defaultValue;
            }
            Object raw = value.get();
            return raw != null ? raw.toString() : defaultValue;
        }

        @Override
        public boolean isLoaded() {
            return SERVER_SPEC.isLoaded();
        }
    }
}
