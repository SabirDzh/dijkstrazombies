package dev.dijkstrazombies.core.config;

/**
 * Test builders for producing modified immutable {@link ConfigSnapshot} instances.
 */
public final class TestConfigs {
    private TestConfigs() {
    }

    public static ConfigSnapshot withThreshold(
            int activation, int deactivation, int cooldownTicks, int mobCountRadius) {
        return withThreshold(ConfigSnapshot.defaults(), activation, deactivation, cooldownTicks, mobCountRadius);
    }

    public static ConfigSnapshot withThreshold(
            ConfigSnapshot base, int activation, int deactivation, int cooldownTicks, int mobCountRadius) {
        var threshold = new ConfigSnapshot.Threshold(
                activation,
                deactivation,
                cooldownTicks,
                mobCountRadius,
                base.threshold().fallbackAlgorithm());
        return new ConfigSnapshot(
                base.general(),
                threshold,
                base.gaze(),
                base.occupancy(),
                base.terrain(),
                base.field(),
                base.async(),
                base.multiplayer(),
                base.compat(),
                base.debug());
    }

    public static ConfigSnapshot withGazeWeight(double weight) {
        return withGazeWeight(ConfigSnapshot.defaults(), weight);
    }

    public static ConfigSnapshot withGazeWeight(ConfigSnapshot base, double weight) {
        var old = base.gaze();
        var gaze = new ConfigSnapshot.Gaze(
                old.enabled(),
                weight,
                old.fovHalfAngleDegrees(),
                old.maxRange(),
                old.meleeDeadzone(),
                old.distanceFalloff(),
                old.useOcclusion3dDda(),
                old.updateIntervalTicks(),
                old.yawPitchDeltaThreshold());
        return new ConfigSnapshot(
                base.general(),
                base.threshold(),
                gaze,
                base.occupancy(),
                base.terrain(),
                base.field(),
                base.async(),
                base.multiplayer(),
                base.compat(),
                base.debug());
    }

    public static ConfigSnapshot withGeneralEnabled(boolean enabled) {
        return withGeneralEnabled(ConfigSnapshot.defaults(), enabled);
    }

    public static ConfigSnapshot withGeneralEnabled(ConfigSnapshot base, boolean enabled) {
        var old = base.general();
        var general = new ConfigSnapshot.General(enabled, old.useEntityTags(), old.includeNonPlayerTargets());
        return new ConfigSnapshot(
                general,
                base.threshold(),
                base.gaze(),
                base.occupancy(),
                base.terrain(),
                base.field(),
                base.async(),
                base.multiplayer(),
                base.compat(),
                base.debug());
    }
}
