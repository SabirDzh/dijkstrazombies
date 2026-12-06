package dev.dijkstrazombies.bridge.nav;

import static dev.dijkstrazombies.bridge.nav.TestProfiles.profile;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class ActiveMobCounterTest {
    @Test
    void countsOnlyEligibleZombiesWithinRadius() {
        var mobs = List.of(
                profile().entityId(1).isZombie(true).targetIsPlayer(true).targetPlayerId(1).playerX(0).playerZ(0).build(),
                profile().entityId(2).isZombie(true).targetIsPlayer(true).targetPlayerId(1).playerX(40).playerZ(0).build(),
                profile().entityId(3).isGuard(true).targetIsPlayer(true).targetPlayerId(1).playerX(1).playerZ(0).build(),
                profile().entityId(4).isZombie(true).targetIsPlayer(true).targetPlayerId(2).playerX(2).playerZ(0).build(),
                profile().entityId(5).isZombie(true).hasCollision(false).targetIsPlayer(true).targetPlayerId(1).playerX(1).playerZ(0).build());
        assertThat(ActiveMobCounter.count(mobs, 1, 0, 0, 0, 36)).isEqualTo(1);
    }
}
