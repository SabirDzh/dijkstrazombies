package dev.dijkstrazombies.core.path;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PathStickinessTest {
    @Test
    void stickinessRequiresAtLeastFifteenPercentImprovement() {
        assertThat(PathStickiness.shouldReplace(100f, 86f, 0.15f)).isFalse();
        assertThat(PathStickiness.shouldReplace(100f, 85f, 0.15f)).isTrue();
        assertThat(PathStickiness.shouldReplace(100f, 84.9f, 0.15f)).isTrue();
    }

    @Test
    void handlesInfiniteCostsAndClampsMarginToHalf() {
        assertThat(PathStickiness.shouldReplace(Float.POSITIVE_INFINITY, 40f, 0.15f)).isTrue();
        assertThat(PathStickiness.shouldReplace(20f, Float.POSITIVE_INFINITY, 0.15f)).isFalse();
        assertThat(PathStickiness.shouldReplace(100f, 50f, 0.9f)).isTrue();
        assertThat(PathStickiness.shouldReplace(100f, 51f, 0.9f)).isFalse();
        assertThat(PathStickiness.shouldReplace(100f, 100f, -0.5f)).isTrue();
        assertThat(NavigationTuning.REPATH_TOLERANCE_BLOCKS).isEqualTo(1.0);
        assertThat(NavigationTuning.REPATH_INTERVAL_TICKS).isEqualTo(10);
        assertThat(NavigationTuning.LOD_REPATH_INTERVAL_TICKS).isEqualTo(40);
        assertThat(NavigationTuning.MAX_FIELD_RADIUS).isEqualTo(32);
        assertThat(NavigationTuning.FIELD_MAX_AGE_TICKS).isEqualTo(16);
        assertThat(NavigationTuning.maxFieldAgeTicks(2)).isEqualTo(10);
        assertThat(NavigationTuning.maxFieldAgeTicks(8)).isEqualTo(16);
        assertThat(NavigationTuning.maxFieldAgeTicks(20)).isEqualTo(40);
        assertThat(NavigationTuning.maxFieldAgeTicks(40)).isEqualTo(80);
        assertThat(NavigationTuning.CLUSTER_REFRESH_TICKS).isEqualTo(10);
    }
}
