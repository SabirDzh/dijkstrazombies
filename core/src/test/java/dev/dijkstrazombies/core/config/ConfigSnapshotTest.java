package dev.dijkstrazombies.core.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.RecordComponent;
import org.junit.jupiter.api.Test;

class ConfigSnapshotTest {
    @Test
    void defaultsMatchSpecTable() {
        var c = ConfigSnapshot.defaults();
        assertThat(c.general().enabled()).isTrue();
        assertThat(c.general().useEntityTags()).isTrue();
        assertThat(c.general().includeNonPlayerTargets()).isTrue();
        assertThat(c.threshold().dijkstraActivationThreshold()).isEqualTo(5);
        assertThat(c.threshold().dijkstraDeactivationThreshold()).isEqualTo(3);
        assertThat(c.threshold().hysteresisCooldownTicks()).isEqualTo(60);
        assertThat(c.threshold().mobCountRadius()).isEqualTo(36);
        assertThat(c.threshold().fallbackAlgorithm()).isEqualTo(FallbackAlgorithm.ADMISSIBLE_A_STAR);
        assertThat(c.gaze().enabled()).isTrue();
        assertThat(c.gaze().weight()).isEqualTo(9.0);
        assertThat(c.gaze().fovHalfAngleDegrees()).isEqualTo(35.0);
        assertThat(c.gaze().maxRange()).isEqualTo(26.0);
        assertThat(c.gaze().meleeDeadzone()).isEqualTo(1.8);
        assertThat(c.gaze().distanceFalloff()).isEqualTo(0.40);
        assertThat(c.gaze().useOcclusion3dDda()).isTrue();
        assertThat(c.gaze().updateIntervalTicks()).isEqualTo(4);
        assertThat(c.gaze().yawPitchDeltaThreshold()).isEqualTo(4.0);
        assertThat(c.occupancy().enabled()).isTrue();
        assertThat(c.occupancy().cellPenalty()).isEqualTo(4.0);
        assertThat(c.occupancy().maxStackCount()).isEqualTo(4);
        assertThat(c.occupancy().reservationPenalty()).isEqualTo(1.5);
        assertThat(c.occupancy().reservationHorizon()).isEqualTo(12);
        assertThat(c.occupancy().macroDampingFactor()).isEqualTo(0.35);
        assertThat(c.occupancy().siegeDecayWhenBlocked()).isEqualTo(0.25);
        assertThat(c.terrain().jumpUpExtraCost()).isEqualTo(0.20);
        assertThat(c.terrain().repathStickinessMargin()).isEqualTo(0.15);
        assertThat(c.terrain().hazardExtraCost()).isEqualTo(2.0);
        assertThat(c.field().radiusHorizontal()).isEqualTo(28);
        assertThat(c.field().radiusVertical()).isEqualTo(18);
        assertThat(c.field().rebuildIntervalTicks()).isEqualTo(8);
        assertThat(c.field().maxVisitedNodesCap()).isEqualTo(12000);
        assertThat(c.async().enabled()).isTrue();
        assertThat(c.async().workerThreads()).isZero();
        assertThat(c.async().snapshotBudgetMicros()).isEqualTo(250);
        assertThat(c.async().lodDistanceBlocks()).isEqualTo(56);
        assertThat(c.async().emergencyFallbackTps()).isEqualTo(17.5);
        assertThat(c.multiplayer().clusterMergeDistance()).isEqualTo(16);
        assertThat(c.multiplayer().gazeCombineMode()).isEqualTo(GazeCombineMode.MAX);
        assertThat(c.multiplayer().maxCombinedGazePenalty()).isEqualTo(18.0);
        assertThat(c.multiplayer().maxActiveFieldsPerDim()).isEqualTo(10);
        assertThat(c.compat().createIgnoreContraptions()).isTrue();
        assertThat(c.compat().strictTargetMatchBlocks()).isEqualTo(2);
        assertThat(c.compat().hostileTacticsMode()).isEqualTo(HostileTacticsMode.AUTO);
        assertThat(c.compat().guardVillagersGazeAvoidance()).isFalse();
        assertThat(c.compat().speedAdaptiveWaypoints()).isTrue();
        assertThat(c.debug().enableCommands()).isTrue();
        assertThat(c.debug().enableOptionalDebugPackets()).isFalse();
    }

    @Test
    void sanitizedClampsRangesAndEnforcesHysteresisOrder() {
        var raw = TestConfigs.withThreshold(200, 250, 999, 999);
        var c = raw.sanitized();
        assertThat(c.threshold().dijkstraActivationThreshold()).isEqualTo(200);
        assertThat(c.threshold().dijkstraDeactivationThreshold()).isEqualTo(200);
        assertThat(c.threshold().hysteresisCooldownTicks()).isEqualTo(600);
        assertThat(c.threshold().mobCountRadius()).isEqualTo(96);
        assertThat(TestConfigs.withGazeWeight(raw, Double.NaN).sanitized().gaze().weight()).isEqualTo(9.0);
        assertThat(TestConfigs.withGazeWeight(raw, Double.POSITIVE_INFINITY).sanitized().gaze().weight())
                .isEqualTo(9.0);
        assertThat(TestConfigs.withGazeWeight(raw, -5.0).sanitized().gaze().weight()).isZero();
        assertThat(TestConfigs.withGazeWeight(raw, 200.0).sanitized().gaze().weight()).isEqualTo(100.0);
    }

    @Test
    void sanitizedClampsAllSectionsAndReplacesNullEnums() {
        var extreme = new ConfigSnapshot(
                new ConfigSnapshot.General(false, false, false),
                new ConfigSnapshot.Threshold(-5, -1, -10, 1, null),
                new ConfigSnapshot.Gaze(false, Double.NEGATIVE_INFINITY, 1.0, 999.0, -1.0, 0.99, false, 99, 0.1),
                new ConfigSnapshot.Occupancy(false, -1.0, 99, 99.0, -1, Double.NaN, 2.5),
                new ConfigSnapshot.Terrain(9.0, -0.5, 50.0),
                new ConfigSnapshot.Field(2, 99, 1, 999_999),
                new ConfigSnapshot.Async(false, 99, 1, 500, Double.NaN),
                new ConfigSnapshot.Multiplayer(-10, null, 0.0, 99),
                new ConfigSnapshot.Compat(false, 99, null, true, false),
                new ConfigSnapshot.Debug(false, true));
        var c = extreme.sanitized();
        assertThat(c.general()).isEqualTo(new ConfigSnapshot.General(false, false, false));
        assertThat(c.threshold().dijkstraActivationThreshold()).isZero();
        assertThat(c.threshold().dijkstraDeactivationThreshold()).isZero();
        assertThat(c.threshold().hysteresisCooldownTicks()).isZero();
        assertThat(c.threshold().mobCountRadius()).isEqualTo(12);
        assertThat(c.threshold().fallbackAlgorithm()).isEqualTo(FallbackAlgorithm.ADMISSIBLE_A_STAR);
        assertThat(c.gaze().weight()).isEqualTo(9.0);
        assertThat(c.gaze().fovHalfAngleDegrees()).isEqualTo(10.0);
        assertThat(c.gaze().maxRange()).isEqualTo(64.0);
        assertThat(c.gaze().meleeDeadzone()).isZero();
        assertThat(c.gaze().distanceFalloff()).isEqualTo(0.95);
        assertThat(c.gaze().updateIntervalTicks()).isEqualTo(40);
        assertThat(c.gaze().yawPitchDeltaThreshold()).isEqualTo(0.5);
        assertThat(c.occupancy().cellPenalty()).isZero();
        assertThat(c.occupancy().maxStackCount()).isEqualTo(16);
        assertThat(c.occupancy().reservationPenalty()).isEqualTo(20.0);
        assertThat(c.occupancy().reservationHorizon()).isZero();
        assertThat(c.occupancy().macroDampingFactor()).isEqualTo(0.35);
        assertThat(c.occupancy().siegeDecayWhenBlocked()).isEqualTo(1.0);
        assertThat(c.terrain().jumpUpExtraCost()).isEqualTo(5.0);
        assertThat(c.terrain().repathStickinessMargin()).isZero();
        assertThat(c.terrain().hazardExtraCost()).isEqualTo(20.0);
        assertThat(c.field().radiusHorizontal()).isEqualTo(12);
        assertThat(c.field().radiusVertical()).isEqualTo(32);
        assertThat(c.field().rebuildIntervalTicks()).isEqualTo(2);
        assertThat(c.field().maxVisitedNodesCap()).isEqualTo(65000);
        assertThat(TestConfigs.withThreshold(5, 3, 60, 36).sanitized().field().radiusHorizontal())
                .isLessThanOrEqualTo(dev.dijkstrazombies.core.path.NavigationTuning.MAX_FIELD_RADIUS);
        var oversized = new ConfigSnapshot(
                c.general(), c.threshold(), c.gaze(), c.occupancy(), c.terrain(),
                new ConfigSnapshot.Field(64, 18, 8, 12000),
                c.async(), c.multiplayer(), c.compat(), c.debug()).sanitized();
        assertThat(oversized.field().radiusHorizontal())
                .isEqualTo(dev.dijkstrazombies.core.path.NavigationTuning.MAX_FIELD_RADIUS);
        assertThat(c.async().workerThreads()).isEqualTo(16);
        assertThat(c.async().snapshotBudgetMicros()).isEqualTo(50);
        assertThat(c.async().lodDistanceBlocks()).isEqualTo(128);
        assertThat(c.async().emergencyFallbackTps()).isEqualTo(17.5);
        assertThat(c.multiplayer().clusterMergeDistance()).isZero();
        assertThat(c.multiplayer().gazeCombineMode()).isEqualTo(GazeCombineMode.MAX);
        assertThat(c.multiplayer().maxCombinedGazePenalty()).isEqualTo(1.0);
        assertThat(c.multiplayer().maxActiveFieldsPerDim()).isEqualTo(32);
        assertThat(c.compat().strictTargetMatchBlocks()).isEqualTo(8);
        assertThat(c.compat().hostileTacticsMode()).isEqualTo(HostileTacticsMode.AUTO);
        assertThat(c.debug()).isEqualTo(new ConfigSnapshot.Debug(false, true));
    }

    @Test
    void nestedRecordsExposeAllFortySevenKeysAndDefaultsCreatesFreshInstances() {
        int totalKeys = 0;
        for (RecordComponent section : ConfigSnapshot.class.getRecordComponents()) {
            totalKeys += section.getType().getRecordComponents().length;
        }
        assertThat(totalKeys).isEqualTo(47);
        assertThat(ConfigSnapshot.defaults()).isNotSameAs(ConfigSnapshot.defaults());
    }
}
