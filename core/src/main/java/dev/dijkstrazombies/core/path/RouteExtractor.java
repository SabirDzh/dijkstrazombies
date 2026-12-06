package dev.dijkstrazombies.core.path;

import dev.dijkstrazombies.core.config.ConfigSnapshot;
import dev.dijkstrazombies.core.cost.GazeView;
import dev.dijkstrazombies.core.cost.OccupancyView;
import dev.dijkstrazombies.core.cost.ReservationView;
import dev.dijkstrazombies.core.cost.TargetZone;
import dev.dijkstrazombies.core.field.CompletedField;
import dev.dijkstrazombies.core.world.VoxelGrid;
import dev.dijkstrazombies.core.world.VoxelSnapshot;
import java.util.Objects;

/**
 * Extracts a linear-time gradient path from a {@link CompletedField} using exact
 * {@code edgeCost(cur -> next) + distField[next]} lookahead with stride-indexed neighbor checks,
 * live gaze, occupancy, short-horizon reservations, and melee target exemption.
 */
public final class RouteExtractor {
    private static final GazeView ZERO_GAZE = i -> 0.0f;
    private static final OccupancyView ZERO_OCC = i -> 0;
    private static final ReservationView ZERO_RES = i -> 0;
    private static final float DEFAULT_CELL_PENALTY = 4.0f;
    private static final int DEFAULT_MAX_STACK_COUNT = 4;

    private RouteExtractor() {
    }

    public static float cost(CompletedField field, int start) {
        Objects.requireNonNull(field, "field");
        return field.distanceAt(start);
    }

    public static int reachedTarget(PathBuffer out) {
        Objects.requireNonNull(out, "out");
        return out.length > 0 ? out.nodes[out.length - 1] : -1;
    }

    public static SearchResult extract(
            CompletedField field,
            VoxelSnapshot snapshot,
            int start,
            int goal,
            OccupancyView occupancy,
            ReservationView reservations,
            TargetZone targetZone,
            float reservationWeight,
            int maxSteps,
            PathBuffer out) {
        return extract(
                field,
                snapshot,
                start,
                goal,
                occupancy,
                reservations,
                targetZone,
                DEFAULT_CELL_PENALTY,
                DEFAULT_MAX_STACK_COUNT,
                reservationWeight,
                maxSteps,
                false,
                out);
    }

    public static SearchResult extract(
            CompletedField field,
            VoxelSnapshot snapshot,
            int start,
            int goal,
            OccupancyView occupancy,
            ReservationView reservations,
            TargetZone targetZone,
            float cellPenalty,
            int maxStackCount,
            float reservationWeight,
            int maxSteps,
            boolean canFloat,
            PathBuffer out) {
        var defaults = ConfigSnapshot.defaults();
        var costs = new CostModel(
                false,
                true,
                Math.max(0.0f, cellPenalty),
                Math.max(0, maxStackCount),
                Math.max(0.0f, reservationWeight),
                1.0f,
                (float) defaults.terrain().jumpUpExtraCost(),
                (float) defaults.terrain().hazardExtraCost(),
                false);
        return extract(
                field,
                snapshot,
                start,
                goal,
                costs,
                ZERO_GAZE,
                occupancy,
                reservations,
                targetZone,
                maxSteps,
                canFloat,
                out);
    }

    /** Extracts a route to the nearest zero-distance source of a (single- or multi-source) field. */
    public static SearchResult extractToNearestSource(
            CompletedField field,
            VoxelSnapshot snapshot,
            int start,
            CostModel costModel,
            GazeView gaze,
            OccupancyView occupancy,
            ReservationView reservations,
            TargetZone targetZone,
            int maxSteps,
            boolean canFloat,
            PathBuffer out) {
        return extract(
                field,
                snapshot,
                start,
                -1,
                costModel,
                gaze,
                occupancy,
                reservations,
                targetZone,
                maxSteps,
                canFloat,
                out);
    }

    public static SearchResult extract(
            CompletedField field,
            VoxelSnapshot snapshot,
            int start,
            int goal,
            CostModel costModel,
            GazeView gaze,
            OccupancyView occupancy,
            ReservationView reservations,
            TargetZone targetZone,
            int maxSteps,
            boolean canFloat,
            PathBuffer out) {
        Objects.requireNonNull(field, "field");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(costModel, "costModel");
        Objects.requireNonNull(out, "out");
        out.clear();

        VoxelGrid grid = field.grid();
        int voxelCount = grid.voxelCount();
        if (!snapshot.grid().equals(grid)) {
            throw new IllegalArgumentException("Field, snapshot, and grid geometries do not match");
        }
        if (maxSteps <= 0 || start < 0 || start >= voxelCount || !field.isUsable()) {
            return new SearchResult(false, Float.POSITIVE_INFINITY, 0, false);
        }
        if (!MovementRules.canOccupy(snapshot, start, canFloat) || !Float.isFinite(field.distanceAt(start))) {
            return new SearchResult(false, Float.POSITIVE_INFINITY, 0, false);
        }

        GazeView effGaze = gaze != null ? gaze : ZERO_GAZE;
        OccupancyView effOcc = occupancy != null ? occupancy : ZERO_OCC;
        ReservationView effRes = reservations != null ? reservations : ZERO_RES;
        TargetZone activeZone = (targetZone != null && !targetZone.isEmpty()) ? targetZone : null;
        boolean allowAnySource = goal < 0 || field.validSourceCount() > 1;

        out.add(start, (byte) -1);
        float totalCost = 0.0f;
        if (isGoalReached(start, goal, field, allowAnySource)) {
            return new SearchResult(true, 0.0f, 1, false);
        }

        int sideXZ = grid.sideXZ();
        int sideY = grid.sideY();
        int sliceStride = grid.sliceStride();
        int minX = grid.minWorldX();
        int minY = grid.minWorldY();
        int minZ = grid.minWorldZ();

        int cur = start;
        int curSlice = cur / sliceStride;
        int curRem = cur - curSlice * sliceStride;
        int curZRel = curRem / sideXZ;
        int curXRel = curRem - curZRel * sideXZ;

        for (int step = 0; step < maxSteps; step++) {
            int cx = minX + curXRel;
            int cy = minY + curSlice;
            int cz = minZ + curZRel;
            float curDist = field.distanceAt(cur);

            int bestNext = -1;
            int bestNextXRel = 0;
            int bestNextYRel = 0;
            int bestNextZRel = 0;
            int bestDir = Integer.MAX_VALUE;
            int bestDy = Integer.MAX_VALUE;
            float bestScore = Float.POSITIVE_INFINITY;
            float bestDist = Float.POSITIVE_INFINITY;
            float bestEdgeCost = 0.0f;

            for (int dir = 0; dir < MovementRules.DIR_COUNT; dir++) {
                int dx = MovementRules.dirOffsetX(dir);
                int dz = MovementRules.dirOffsetZ(dir);
                int nxRel = curXRel + dx;
                int nzRel = curZRel + dz;
                if (nxRel < 0 || nxRel >= sideXZ || nzRel < 0 || nzRel >= sideXZ) {
                    continue;
                }
                int nx = cx + dx;
                int nz = cz + dz;
                int horizBase = cur + dx + dz * sideXZ;

                for (int dy = MovementRules.MIN_STEP_DY; dy <= MovementRules.MAX_STEP_DY; dy++) {
                    int nyRel = curSlice + dy;
                    if (nyRel < 0 || nyRel >= sideY) {
                        continue;
                    }
                    int ny = cy + dy;
                    int next = horizBase + dy * sliceStride;
                    if (!MovementRules.canStepFromChecked(
                            snapshot, grid, cur, cx, cy, cz, next, nx, ny, nz, dir, dy, canFloat)) {
                        continue;
                    }
                    float nextDist = field.distanceAt(next);
                    if (!Float.isFinite(nextDist) || nextDist >= curDist) {
                        continue;
                    }

                    float edgeCost = costModel.costValidatedUnpacked(
                            snapshot, next, nx, ny, nz, dir, dy, effGaze, effOcc, effRes, activeZone);
                    if (!Float.isFinite(edgeCost)) {
                        continue;
                    }

                    float score = edgeCost + nextDist;
                    if (isBetterCandidate(
                            score, nextDist, dir, dy,
                            bestScore, bestDist, bestDir, bestDy)) {
                        bestScore = score;
                        bestDist = nextDist;
                        bestEdgeCost = edgeCost;
                        bestDir = dir;
                        bestDy = dy;
                        bestNext = next;
                        bestNextXRel = nxRel;
                        bestNextYRel = nyRel;
                        bestNextZRel = nzRel;
                    }
                }
            }

            if (bestNext < 0) {
                return new SearchResult(false, totalCost, out.length, false);
            }
            totalCost += bestEdgeCost;
            out.add(bestNext, (byte) bestDir);
            cur = bestNext;
            curXRel = bestNextXRel;
            curSlice = bestNextYRel;
            curZRel = bestNextZRel;
            if (isGoalReached(cur, goal, field, allowAnySource)) {
                return new SearchResult(true, totalCost, out.length, false);
            }
        }
        return new SearchResult(false, totalCost, out.length, true);
    }

    private static boolean isGoalReached(
            int node, int explicitGoal, CompletedField field, boolean allowAnySource) {
        if (node == explicitGoal) {
            return true;
        }
        return allowAnySource && field.distanceAt(node) == 0.0f;
    }

    private static boolean isBetterCandidate(
            float score, float dist, int dir, int dy,
            float bestScore, float bestDist, int bestDir, int bestDy) {
        if (score != bestScore) {
            return score < bestScore;
        }
        if (dist != bestDist) {
            return dist < bestDist;
        }
        if (dir != bestDir) {
            return dir < bestDir;
        }
        return dy < bestDy;
    }
}
