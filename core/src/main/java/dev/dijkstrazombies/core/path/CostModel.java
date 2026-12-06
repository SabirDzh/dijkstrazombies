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
 * Unified non-negative edge cost evaluator shared between A*, Reverse Dijkstra,
 * and route extraction. When {@code fieldBuild} is {@code true}, short-horizon
 * trajectory reservations are omitted so ephemeral per-mob reservations are never
 * baked into multi-tick shared fields.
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
        this(
                Objects.requireNonNull(config, "config").gaze().enabled(),
                config.occupancy().enabled(),
                (float) config.occupancy().cellPenalty(),
                config.occupancy().maxStackCount(),
                (float) config.occupancy().reservationPenalty(),
                (float) config.occupancy().macroDampingFactor(),
                (float) config.terrain().jumpUpExtraCost(),
                (float) config.terrain().hazardExtraCost(),
                fieldBuild);
    }

    public CostModel(
            boolean gazeEnabled,
            boolean occupancyEnabled,
            float cellPenalty,
            int maxStackCount,
            float reservationPenalty,
            float macroDampingFactor,
            float jumpUpExtraCost,
            float hazardExtraCost,
            boolean fieldBuild) {
        this.gazeEnabled = gazeEnabled;
        this.occupancyEnabled = occupancyEnabled;
        this.cellPenalty = Math.max(0.0f, cellPenalty);
        this.maxStackCount = Math.max(0, maxStackCount);
        this.reservationPenalty = Math.max(0.0f, reservationPenalty);
        this.macroDampingFactor = Math.max(0.0f, Math.min(1.0f, macroDampingFactor));
        this.jumpUpExtraCost = Math.max(0.0f, jumpUpExtraCost);
        this.hazardExtraCost = Math.max(0.0f, hazardExtraCost);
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
            if (gazeEnabled && gaze != null) {
                gazePenalty = Math.max(0.0f, gaze.penaltyAt(to));
            }
            if (occupancyEnabled) {
                if (occupancy != null && maxStackCount > 0 && cellPenalty > 0.0f) {
                    int clampedCount = Math.min(Math.max(0, occupancy.countAt(to)), maxStackCount);
                    occPenalty = clampedCount * cellPenalty;
                    if (fieldBuild) {
                        // Shared fields outlive short-horizon reservations; apply reservations only per route.
                        occPenalty *= macroDampingFactor;
                    }
                }
                if (!fieldBuild && reservations != null && reservationPenalty > 0.0f) {
                    resPenalty = Math.max(0, reservations.countAt(to)) * reservationPenalty;
                }
            }
        }

        float hazard = PathTypeCode.isHazard(snapshot.pathTypeAt(to)) ? hazardExtraCost : 0.0f;
        return base + malus + gazePenalty + occPenalty + resPenalty + hazard;
    }

    public float heuristic(VoxelGrid grid, int from, int to) {
        return AdmissibleHeuristic.estimate(grid, from, to);
    }
}
