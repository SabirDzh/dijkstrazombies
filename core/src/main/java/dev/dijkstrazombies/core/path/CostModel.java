package dev.dijkstrazombies.core.path;

import dev.dijkstrazombies.core.config.ConfigSnapshot;
import dev.dijkstrazombies.core.cost.GazeView;
import dev.dijkstrazombies.core.cost.OccupancyView;
import dev.dijkstrazombies.core.cost.ReservationView;
import dev.dijkstrazombies.core.cost.TargetZone;
import dev.dijkstrazombies.core.world.PathTypeCode;
import dev.dijkstrazombies.core.world.VoxelGrid;
import dev.dijkstrazombies.core.world.VoxelSnapshot;
import java.util.Objects;

/**
 * Unified non-negative edge cost evaluator shared between A* and Reverse Dijkstra.
 */
public final class CostModel {
    private final boolean gazeEnabled;
    private final boolean occupancyEnabled;
    private final float cellPenalty;
    private final int maxStackCount;
    private final float reservationPenalty;
    private final float macroDampingFactor;
    private final float jumpUpExtraCost;
    private final float hazardExtraCost;
    private final boolean fieldBuild;

    public CostModel(ConfigSnapshot config, boolean fieldBuild) {
        Objects.requireNonNull(config, "config");
        this.gazeEnabled = config.gaze().enabled();
        this.occupancyEnabled = config.occupancy().enabled();
        this.cellPenalty = (float) config.occupancy().cellPenalty();
        this.maxStackCount = config.occupancy().maxStackCount();
        this.reservationPenalty = (float) config.occupancy().reservationPenalty();
        this.macroDampingFactor = (float) config.occupancy().macroDampingFactor();
        this.jumpUpExtraCost = (float) config.terrain().jumpUpExtraCost();
        this.hazardExtraCost = (float) config.terrain().hazardExtraCost();
        this.fieldBuild = fieldBuild;
    }

    public float cost(
            VoxelSnapshot snapshot,
            int from,
            int to,
            int dir,
            int dy,
            GazeView gaze,
            OccupancyView occupancy,
            ReservationView reservations,
            TargetZone targetZone) {
        if (!snapshot.isPassable(to)) {
            return Float.POSITIVE_INFINITY;
        }
        float base = MovementRules.baseCost(dir, dy, jumpUpExtraCost);
        float malus = snapshot.malus(to);

        float gazePenalty = 0.0f;
        float occPenalty = 0.0f;
        float resPenalty = 0.0f;

        VoxelGrid grid = snapshot.grid();
        boolean exempt = targetZone != null
                && targetZone.contains(grid.worldX(to), grid.worldY(to), grid.worldZ(to));
        if (!exempt) {
            if (gazeEnabled) {
                gazePenalty = Math.max(0.0f, gaze.penaltyAt(to));
            }
            if (occupancyEnabled) {
                int clampedCount = Math.min(Math.max(0, occupancy.countAt(to)), maxStackCount);
                occPenalty = clampedCount * cellPenalty;
                if (fieldBuild) {
                    occPenalty *= macroDampingFactor;
                }
                resPenalty = Math.max(0, reservations.countAt(to)) * reservationPenalty;
            }
        }

        float hazard = PathTypeCode.isHazard(snapshot.pathTypeAt(to)) ? hazardExtraCost : 0.0f;
        return base + malus + gazePenalty + occPenalty + resPenalty + hazard;
    }

    public float heuristic(VoxelGrid grid, int from, int to) {
        return AdmissibleHeuristic.estimate(grid, from, to);
    }
}
