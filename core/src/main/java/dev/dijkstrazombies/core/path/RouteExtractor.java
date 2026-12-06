package dev.dijkstrazombies.core.path;

import dev.dijkstrazombies.core.cost.OccupancyView;
import dev.dijkstrazombies.core.cost.ReservationView;
import dev.dijkstrazombies.core.cost.TargetZone;
import dev.dijkstrazombies.core.field.CompletedField;
import dev.dijkstrazombies.core.world.VoxelGrid;
import dev.dijkstrazombies.core.world.VoxelSnapshot;
import java.util.Objects;

/**
 * Extracts a linear-time gradient path from a {@link CompletedField} while accounting
 * for live occupancy, short-horizon reservations, and melee target exemption.
 */
public final class RouteExtractor {
    private static final float DEFAULT_CELL_PENALTY = 4.0f;
    private static final int DEFAULT_MAX_STACK_COUNT = 4;

    private RouteExtractor() {
    }

    public static float cost(CompletedField field, int start) {
        Objects.requireNonNull(field, "field");
        return field.distField()[start];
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
        Objects.requireNonNull(field, "field");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(out, "out");
        out.clear();

        VoxelGrid grid = field.grid();
        float[] distField = field.distField();
        int voxelCount = grid.voxelCount();
        if (snapshot.grid().voxelCount() != voxelCount || distField.length != voxelCount) {
            throw new IllegalArgumentException("Field, snapshot, and grid sizes do not match");
        }
        if (maxSteps <= 0 || start < 0 || start >= voxelCount) {
            return new SearchResult(false, Float.POSITIVE_INFINITY, 0, false);
        }
        if (!snapshot.isPassable(start) || !Float.isFinite(distField[start])) {
            return new SearchResult(false, Float.POSITIVE_INFINITY, 0, false);
        }

        out.add(start, (byte) -1);
        if (start == goal) {
            return new SearchResult(true, distField[start], 1, false);
        }

        float effCellPenalty = Math.max(0.0f, cellPenalty);
        int effMaxStack = Math.max(0, maxStackCount);
        float effResWeight = Math.max(0.0f, reservationWeight);

        int cur = start;
        for (int step = 0; step < maxSteps; step++) {
            float curDist = distField[cur];
            int bestNext = -1;
            int bestDir = Integer.MAX_VALUE;
            int bestDy = Integer.MAX_VALUE;
            float bestScore = Float.POSITIVE_INFINITY;
            float bestDist = Float.POSITIVE_INFINITY;
            int bestOcc = Integer.MAX_VALUE;

            for (int dir = 0; dir < MovementRules.DIR_COUNT; dir++) {
                for (int dy = MovementRules.MIN_STEP_DY; dy <= MovementRules.MAX_STEP_DY; dy++) {
                    int next = MovementRules.neighbor(grid, cur, dir, dy);
                    if (next < 0 || !MovementRules.canStep(snapshot, cur, next, dir, dy, canFloat)) {
                        continue;
                    }
                    float nextDist = distField[next];
                    if (!Float.isFinite(nextDist) || nextDist >= curDist) {
                        continue;
                    }

                    int occCount = 0;
                    float occPenalty = 0.0f;
                    float resPenalty = 0.0f;
                    boolean exempt = targetZone != null
                            && targetZone.contains(grid.worldX(next), grid.worldY(next), grid.worldZ(next));
                    if (!exempt) {
                        if (occupancy != null && effCellPenalty > 0.0f && effMaxStack > 0) {
                            occCount = Math.min(Math.max(0, occupancy.countAt(next)), effMaxStack);
                            occPenalty = occCount * effCellPenalty;
                        }
                        if (reservations != null && effResWeight > 0.0f) {
                            resPenalty = Math.max(0, reservations.countAt(next)) * effResWeight;
                        }
                    }

                    float score = nextDist + occPenalty + resPenalty;
                    if (isBetterCandidate(
                            score, nextDist, occCount, dir, dy,
                            bestScore, bestDist, bestOcc, bestDir, bestDy)) {
                        bestScore = score;
                        bestDist = nextDist;
                        bestOcc = occCount;
                        bestDir = dir;
                        bestDy = dy;
                        bestNext = next;
                    }
                }
            }

            if (bestNext < 0) {
                return new SearchResult(false, distField[start], out.length, false);
            }
            out.add(bestNext, (byte) bestDir);
            cur = bestNext;
            if (cur == goal) {
                return new SearchResult(true, distField[start], out.length, false);
            }
        }
        return new SearchResult(false, distField[start], out.length, true);
    }

    private static boolean isBetterCandidate(
            float score, float dist, int occ, int dir, int dy,
            float bestScore, float bestDist, int bestOcc, int bestDir, int bestDy) {
        if (score != bestScore) {
            return score < bestScore;
        }
        if (dist != bestDist) {
            return dist < bestDist;
        }
        if (occ != bestOcc) {
            return occ < bestOcc;
        }
        if (dir != bestDir) {
            return dir < bestDir;
        }
        return dy < bestDy;
    }
}
