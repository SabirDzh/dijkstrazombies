package dev.dijkstrazombies.core.gaze;

import dev.dijkstrazombies.core.config.GazeCombineMode;
import dev.dijkstrazombies.core.world.VoxelGrid;
import dev.dijkstrazombies.core.world.VoxelSnapshot;
import java.util.Objects;

/**
 * Evaluates smooth distance- and angle-attenuated gaze cone penalties with optional 3D-DDA occlusion.
 */
public final class GazeEvaluator {
    private GazeEvaluator() {
    }

    /** Computes the unoccluded gaze penalty for {@code source} at torso point {@code (tx, ty, tz)}. */
    public static float penaltyFor(GazeSource source, double tx, double ty, double tz) {
        Objects.requireNonNull(source, "source");
        if (source.weight() <= 0.0 || source.halfAngleRadians() <= 0.0 || source.maxRange() <= 0.0) {
            return 0.0f;
        }
        return evaluatePenalty(source, Math.cos(source.halfAngleRadians()), tx, ty, tz);
    }

    /** Populates {@code out} with combined gaze penalties from all {@code sources}. */
    public static void compute(
            VoxelSnapshot snapshot,
            GazeSource[] sources,
            GazeCombineMode combineMode,
            double maxCombinedPenalty,
            GazeMap out) {
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(out, "out");
        VoxelGrid grid = snapshot.grid();
        if (out.grid() != grid && out.grid().voxelCount() != grid.voxelCount()) {
            throw new IllegalArgumentException("GazeMap grid does not match snapshot grid");
        }
        out.clear();
        if (sources == null || sources.length == 0) {
            return;
        }

        GazeCombineMode mode = combineMode != null ? combineMode : GazeCombineMode.MAX;
        float cap = (float) Math.max(0.0, maxCombinedPenalty);

        int gridMinX = grid.originX() - grid.radiusXZ();
        int gridMaxX = grid.originX() + grid.radiusXZ();
        int gridMinY = grid.originY() - grid.radiusY();
        int gridMaxY = grid.originY() + grid.radiusY();
        int gridMinZ = grid.originZ() - grid.radiusXZ();
        int gridMaxZ = grid.originZ() + grid.radiusXZ();

        for (GazeSource source : sources) {
            if (source == null || source.weight() <= 0.0
                    || source.halfAngleRadians() <= 0.0 || source.maxRange() <= 0.0) {
                continue;
            }
            double cosHalfAngle = Math.cos(source.halfAngleRadians());
            double range = source.maxRange();

            int minX = Math.max(gridMinX, (int) Math.floor(source.eyeX() - range));
            int maxX = Math.min(gridMaxX, (int) Math.ceil(source.eyeX() + range));
            int minY = Math.max(gridMinY, (int) Math.floor(source.eyeY() - range - 1.0));
            int maxY = Math.min(gridMaxY, (int) Math.ceil(source.eyeY() + range - 1.0));
            int minZ = Math.max(gridMinZ, (int) Math.floor(source.eyeZ() - range));
            int maxZ = Math.min(gridMaxZ, (int) Math.ceil(source.eyeZ() + range));

            for (int y = minY; y <= maxY; y++) {
                double ty = y + 1.0;
                for (int z = minZ; z <= maxZ; z++) {
                    double tz = z + 0.5;
                    for (int x = minX; x <= maxX; x++) {
                        int idx = grid.index(x, y, z);
                        if (!snapshot.isPassable(idx)) {
                            continue;
                        }
                        double tx = x + 0.5;
                        float penalty = evaluatePenalty(source, cosHalfAngle, tx, ty, tz);
                        if (penalty <= 0.0f) {
                            continue;
                        }
                        if (source.occlusion() && VoxelDda.isOccluded(
                                snapshot, source.eyeX(), source.eyeY(), source.eyeZ(), tx, ty, tz)) {
                            continue;
                        }
                        if (mode == GazeCombineMode.SUM_CAPPED) {
                            out.addCapped(idx, penalty, cap);
                        } else {
                            out.setMax(idx, penalty);
                        }
                    }
                }
            }
        }
    }

    private static float evaluatePenalty(
            GazeSource source, double cosHalfAngle, double tx, double ty, double tz) {
        double ux = tx - source.eyeX();
        double uy = ty - source.eyeY();
        double uz = tz - source.eyeZ();
        double distSq = ux * ux + uy * uy + uz * uz;
        double maxRange = source.maxRange();
        if (distSq > maxRange * maxRange || distSq < 1e-18) {
            return 0.0f;
        }
        double dist = Math.sqrt(distSq);
        if (dist < source.meleeDeadzone()) {
            return 0.0f;
        }
        double dot = (ux * source.dirX() + uy * source.dirY() + uz * source.dirZ()) / dist;
        if (dot < cosHalfAngle) {
            return 0.0f;
        }
        double clampedDot = Math.max(-1.0, Math.min(1.0, dot));
        double angle = Math.acos(clampedDot);
        double distFactor = Math.pow(Math.max(0.0, 1.0 - dist / maxRange), source.distanceFalloff());
        double angleFactor = Math.max(0.0, 1.0 - 0.5 * (angle / source.halfAngleRadians()));
        return (float) (source.weight() * distFactor * angleFactor);
    }
}
