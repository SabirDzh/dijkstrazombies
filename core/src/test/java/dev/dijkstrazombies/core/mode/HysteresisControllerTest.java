package dev.dijkstrazombies.core.mode;

import static org.assertj.core.api.Assertions.assertThat;

import dev.dijkstrazombies.core.config.ConfigSnapshot;
import dev.dijkstrazombies.core.config.FallbackAlgorithm;
import org.junit.jupiter.api.Test;

class HysteresisControllerTest {
    @Test
    void entersAtSixAndExitsAtThreeAfterSixtyTicks() {
        var c = new HysteresisController();
        var cfg = ConfigSnapshot.defaults().threshold();
        assertThat(c.mode()).isEqualTo(NavigationMode.ADMISSIBLE_A_STAR);
        assertThat(c.update(5, 0, cfg)).isEqualTo(NavigationMode.ADMISSIBLE_A_STAR);
        assertThat(c.update(6, 1, cfg)).isEqualTo(NavigationMode.REVERSE_DIJKSTRA);
        assertThat(c.lastTransitionTick()).isEqualTo(1L);
        assertThat(c.update(3, 2, cfg)).isEqualTo(NavigationMode.REVERSE_DIJKSTRA);
        assertThat(c.update(3, 60, cfg)).isEqualTo(NavigationMode.REVERSE_DIJKSTRA);
        assertThat(c.update(3, 61, cfg)).isEqualTo(NavigationMode.ADMISSIBLE_A_STAR);
        assertThat(c.lastTransitionTick()).isEqualTo(61L);
    }

    @Test
    void zeroActivationAlwaysUsesField() {
        var c = new HysteresisController();
        var cfg = new ConfigSnapshot.Threshold(0, 0, 60, 36, FallbackAlgorithm.ADMISSIBLE_A_STAR);
        assertThat(c.update(0, 0, cfg)).isEqualTo(NavigationMode.REVERSE_DIJKSTRA);
        assertThat(c.update(0, 120, cfg)).isEqualTo(NavigationMode.REVERSE_DIJKSTRA);
    }

    @Test
    void doesNotExitAtFourMobsAndResetRestoresAStar() {
        var c = new HysteresisController();
        var cfg = ConfigSnapshot.defaults().threshold();
        assertThat(c.update(6, 10, cfg)).isEqualTo(NavigationMode.REVERSE_DIJKSTRA);
        assertThat(c.update(4, 200, cfg)).isEqualTo(NavigationMode.REVERSE_DIJKSTRA);

        c.reset();
        assertThat(c.mode()).isEqualTo(NavigationMode.ADMISSIBLE_A_STAR);
        assertThat(c.lastTransitionTick()).isEqualTo(-1L);
    }
}
