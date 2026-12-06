package dev.dijkstrazombies.bridge.nav;

/**
 * Test profile builders with sensible zombie defaults.
 */
public final class TestProfiles {
    private TestProfiles() {
    }

    public static MobProfile.Builder profile() {
        return MobProfile.builder()
                .entityTypeId("minecraft:zombie")
                .isZombie(true)
                .hasCollision(true)
                .movementSpeed(0.23f)
                .followRange(35.0f)
                .hasAttackTarget(true);
    }

    public static MobProfile zombie() {
        return profile().build();
    }
}
