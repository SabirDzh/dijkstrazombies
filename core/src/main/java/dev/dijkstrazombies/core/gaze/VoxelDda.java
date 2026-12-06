package dev.dijkstrazombies.core.gaze;

import dev.dijkstrazombies.core.world.VoxelGrid;
import dev.dijkstrazombies.core.world.VoxelSnapshot;

/**
 * Allocation-free 3D Amanatides-Woo voxel traversal over {@link VoxelSnapshot#isOpaque(int)}.
 */
public final class VoxelDda {
    private VoxelDda() {
    }

    /**
     * Traces a ray from {@code (ox, oy, oz)} to {@code (tx, ty, tz)}, returning {@code true}
     * if any intermediate voxel (excluding the target voxel itself) is opaque.
     */
    public static boolean isOccluded(
            VoxelSnapshot snapshot,
            double ox,
            double oy,
            double oz,
            double tx,
            double ty,
            double tz) {
        VoxelGrid grid = snapshot.grid();
        int vx = floorToInt(ox);
        int vy = floorToInt(oy);
        int vz = floorToInt(oz);
        int endX = floorToInt(tx);
        int endY = floorToInt(ty);
        int endZ = floorToInt(tz);

        if (vx == endX && vy == endY && vz == endZ) {
            return false;
        }

        double dx = tx - ox;
        double dy = ty - oy;
        double dz = tz - oz;

        int stepX;
        double tMaxX;
        double tDeltaX;
        if (dx > 0.0) {
            stepX = 1;
            tMaxX = ((vx + 1) - ox) / dx;
            tDeltaX = 1.0 / dx;
        } else if (dx < 0.0) {
            stepX = -1;
            tMaxX = (ox - vx) / -dx;
            tDeltaX = 1.0 / -dx;
        } else {
            stepX = 0;
            tMaxX = Double.POSITIVE_INFINITY;
            tDeltaX = Double.POSITIVE_INFINITY;
        }

        int stepY;
        double tMaxY;
        double tDeltaY;
        if (dy > 0.0) {
            stepY = 1;
            tMaxY = ((vy + 1) - oy) / dy;
            tDeltaY = 1.0 / dy;
        } else if (dy < 0.0) {
            stepY = -1;
            tMaxY = (oy - vy) / -dy;
            tDeltaY = 1.0 / -dy;
        } else {
            stepY = 0;
            tMaxY = Double.POSITIVE_INFINITY;
            tDeltaY = Double.POSITIVE_INFINITY;
        }

        int stepZ;
        double tMaxZ;
        double tDeltaZ;
        if (dz > 0.0) {
            stepZ = 1;
            tMaxZ = ((vz + 1) - oz) / dz;
            tDeltaZ = 1.0 / dz;
        } else if (dz < 0.0) {
            stepZ = -1;
            tMaxZ = (oz - vz) / -dz;
            tDeltaZ = 1.0 / -dz;
        } else {
            stepZ = 0;
            tMaxZ = Double.POSITIVE_INFINITY;
            tDeltaZ = Double.POSITIVE_INFINITY;
        }

        int maxSteps = Math.abs(endX - vx) + Math.abs(endY - vy) + Math.abs(endZ - vz) + 1;
        for (int step = 0; step < maxSteps; step++) {
            if (tMaxX < tMaxY) {
                if (tMaxX < tMaxZ) {
                    vx += stepX;
                    tMaxX += tDeltaX;
                } else {
                    vz += stepZ;
                    tMaxZ += tDeltaZ;
                }
            } else {
                if (tMaxY < tMaxZ) {
                    vy += stepY;
                    tMaxY += tDeltaY;
                } else {
                    vz += stepZ;
                    tMaxZ += tDeltaZ;
                }
            }

            if (vx == endX && vy == endY && vz == endZ) {
                return false;
            }
            if (grid.contains(vx, vy, vz) && snapshot.isOpaque(grid.index(vx, vy, vz))) {
                return true;
            }
        }
        return false;
    }

    private static int floorToInt(double v) {
        int i = (int) v;
        return v < i ? i - 1 : i;
    }
}
