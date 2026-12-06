package dev.dijkstrazombies.bridge.nav;

import static dev.dijkstrazombies.bridge.nav.TestProfiles.profile;
import static org.assertj.core.api.Assertions.assertThat;

import dev.dijkstrazombies.bridge.compat.CompatFlags;
import dev.dijkstrazombies.bridge.config.ConfigSnapshotFactory;
import dev.dijkstrazombies.bridge.config.FakeConfigSource;
import dev.dijkstrazombies.core.config.ConfigSnapshot;
import java.util.Map;
import org.junit.jupiter.api.Test;

class NavigationBridgeTest {
    @Test
    void bypassesGuardsVillagersIronGolemsAndContraptions() {
        var cfg = ConfigSnapshot.defaults();
        var flags = CompatFlags.none();
        assertThat(NavigationBridge.decide(profile().isGuard(true).build(), cfg, flags))
                .isEqualTo(NavigationBridge.Decision.VANILLA);
        assertThat(NavigationBridge.decide(profile().isVillager(true).build(), cfg, flags))
                .isEqualTo(NavigationBridge.Decision.VANILLA);
        assertThat(NavigationBridge.decide(profile().isIronGolem(true).build(), cfg, flags))
                .isEqualTo(NavigationBridge.Decision.VANILLA);
        assertThat(NavigationBridge.decide(profile().isPassenger(true).build(), cfg, flags))
                .isEqualTo(NavigationBridge.Decision.VANILLA);
        assertThat(NavigationBridge.decide(profile().isWrappedLevel(true).build(), cfg, flags))
                .isEqualTo(NavigationBridge.Decision.VANILLA);
        assertThat(NavigationBridge.decide(profile().insideContraption(true).build(), cfg, flags))
                .isEqualTo(NavigationBridge.Decision.VANILLA);
        assertThat(NavigationBridge.decide(profile().hasCustomNodeEvaluator(true).build(), cfg, flags))
                .isEqualTo(NavigationBridge.Decision.VANILLA);
    }

    @Test
    void staleHostileTacticsTargetUsesAStarToLastSeen() {
        var cfg = ConfigSnapshot.defaults();
        var p = profile().targetIsPlayer(true).targetX(20.5).playerX(30.5).build();
        assertThat(NavigationBridge.decide(p, cfg, CompatFlags.none()))
                .isEqualTo(NavigationBridge.Decision.HANDLE_A_STAR);
    }

    @Test
    void disabledConfigReturnsVanilla() {
        var cfg = ConfigSnapshotFactory.create(FakeConfigSource.of(Map.of("general.enabled", false)));
        assertThat(NavigationBridge.decide(profile().isZombie(true).build(), cfg, CompatFlags.none()))
                .isEqualTo(NavigationBridge.Decision.VANILLA);
    }

    @Test
    void matchedPlayerTargetAllowsReverseFieldAndNoTargetUsesAStar() {
        var cfg = ConfigSnapshot.defaults();
        var playerTarget = profile().targetIsPlayer(true).targetX(10.0).playerX(11.0).build();
        assertThat(NavigationBridge.decide(playerTarget, cfg, CompatFlags.none()))
                .isEqualTo(NavigationBridge.Decision.HANDLE_REVERSE_FIELD);

        var investigating = profile().hasAttackTarget(false).targetIsPlayer(false).build();
        assertThat(NavigationBridge.decide(investigating, cfg, CompatFlags.none()))
                .isEqualTo(NavigationBridge.Decision.HANDLE_A_STAR);

        var tagOnly = profile().isZombie(false).tagEligible(true).build();
        assertThat(NavigationBridge.decide(tagOnly, cfg, CompatFlags.none()))
                .isEqualTo(NavigationBridge.Decision.HANDLE_A_STAR);

        var excluded = profile().isZombie(true).tagExcluded(true).build();
        assertThat(NavigationBridge.decide(excluded, cfg, CompatFlags.none()))
                .isEqualTo(NavigationBridge.Decision.VANILLA);
    }
}
