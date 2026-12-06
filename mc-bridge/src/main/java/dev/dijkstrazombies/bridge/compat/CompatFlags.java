package dev.dijkstrazombies.bridge.compat;

/**
 * Runtime detection flags for optional target compatibility mods.
 */
public record CompatFlags(
        boolean createLoaded,
        boolean zombieAwarenessLoaded,
        boolean theHordesLoaded,
        boolean undeadNightsLoaded,
        boolean hostileTacticsLoaded,
        boolean guardVillagersLoaded,
        boolean lithiumLoaded,
        boolean powerScaleLoaded) {

    private static final CompatFlags NONE = new CompatFlags(
            false, false, false, false, false, false, false, false);

    public static CompatFlags of(
            boolean createLoaded,
            boolean zombieAwarenessLoaded,
            boolean theHordesLoaded,
            boolean undeadNightsLoaded,
            boolean hostileTacticsLoaded,
            boolean guardVillagersLoaded,
            boolean lithiumLoaded,
            boolean powerScaleLoaded) {
        return new CompatFlags(
                createLoaded,
                zombieAwarenessLoaded,
                theHordesLoaded,
                undeadNightsLoaded,
                hostileTacticsLoaded,
                guardVillagersLoaded,
                lithiumLoaded,
                powerScaleLoaded);
    }

    public static CompatFlags none() {
        return NONE;
    }
}
