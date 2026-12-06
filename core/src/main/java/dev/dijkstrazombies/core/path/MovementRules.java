package dev.dijkstrazombies.core.path;

import dev.dijkstrazombies.core.world.PathTypeCode;
import dev.dijkstrazombies.core.world.VoxelGrid;
import dev.dijkstrazombies.core.world.VoxelSnapshot;

/**
 * 3D voxel step geometry matching ground zombie movement: 8 horizontal directions,
 * no diagonal corner cutting, +1 climb with headroom at y+2, and up to -3 safe drop.
 */
public final class MovementRules {
    public static final int DIR_COUNT = 8;
    public static final int MIN_STEP_DY = -3;
    public static final int MAX_STEP_DY = 1;
    public static final float DIAGONAL_STEP_COST = (float) Math.sqrt(2.0);

    private static final int[] DX = {1, 1, 0, -1, -1, -1, 0, 1};
    private static final int[] DZ = {0, 1, 1, 1, 0, -1, -1, -1};
    private static final double FLOOR_TOLERANCE_EPS = 1e-6;

    private MovementRules() {
    }

    public static int dirOffsetX(int dir) {
        return DX[dir];
    }

    public static int dirOffsetZ(int dir) {
        return DZ[dir];
    }

    public static boolean isDiagonal(int dir) {
        return (dir & 1) != 0;
    }

    /** Returns the flat index of the stepped neighbor, or {@code -1} when outside the grid. */
    public static int neighbor(VoxelGrid grid, int index, int dir, int dy) {
        if (dir < 0 || dir >= DIR_COUNT) {
            throw new IllegalArgumentException("Invalid direction: " + dir);
        }
        int tx = grid.worldX(index) + DX[dir];
        int ty = grid.worldY(index) + dy;
        int tz = grid.worldZ(index) + DZ[dir];
        if (!grid.contains(tx, ty, tz)) {
            return -1;
        }
        return grid.index(tx, ty, tz);
    }

    /** Returns the strictly positive geometric cost for stepping in {@code dir} and {@code dy}. */
    public static float baseCost(int dir, int dy, float jumpUpExtraCost) {
        if (dir < 0 || dir >= DIR_COUNT) {
            throw new IllegalArgumentException("Invalid direction: " + dir);
        }
        float horizontal = (dir & 1) == 0 ? 1.0f : DIAGONAL_STEP_COST;
        return dy > 0 ? horizontal + Math.max(0.0f, jumpUpExtraCost) : horizontal;
    }

    /** Validates whether a step {@code from -> to} in direction {@code (dir, dy)} is legal. */
    public static boolean canStep(
            VoxelSnapshot snapshot, int from, int to, int dir, int dy, boolean canFloat) {
        if (dir < 0 || dir >= DIR_COUNT || dy < MIN_STEP_DY || dy > MAX_STEP_DY) {
            return false;
        }
        VoxelGrid grid = snapshot.grid();
        int count = grid.voxelCount();
        if (from < 0 || from >= count || to < 0 || to >= count) {
            return false;
        }
        if (!snapshot.isPassable(from) || !snapshot.isPassable(to)) {
            return false;
        }
        if (!canFloat && PathTypeCode.code(snapshot.pathTypeAt(to)) == PathTypeCode.WATER) {
            return false;
        }

        int fx = grid.worldX(from);
        int fy = grid.worldY(from);
        int fz = grid.worldZ(from);
        int tx = grid.worldX(to);
        int ty = grid.worldY(to);
        int tz = grid.worldZ(to);
        if (tx != fx + DX[dir] || ty != fy + dy || tz != fz + DZ[dir]) {
            return false;
        }

        if (dy > 0) {
            if (!grid.contains(fx, fy + 2, fz)) {
                return false;
            }
            if (!snapshot.isPassable(grid.index(fx, fy + 2, fz))) {
                return false;
            }
        }

        if ((dir & 1) != 0) {
            int checkY = Math.max(fy, ty);
            if (!isCornerNeighborPassable(snapshot, grid, fx + DX[dir], checkY, fz, canFloat)
                    || !isCornerNeighborPassable(snapshot, grid, fx, checkY, fz + DZ[dir], canFloat)) {
                return false;
            }
        }

        double dh = snapshot.floorHeight(to) - snapshot.floorHeight(from);
        if (dy > 0) {
            return dh <= 1.0 + FLOOR_TOLERANCE_EPS && dh >= -0.6 - FLOOR_TOLERANCE_EPS;
        }
        if (dy == 0) {
            return Math.abs(dh) <= 0.6 + FLOOR_TOLERANCE_EPS;
        }
        return dh >= -3.0 - FLOOR_TOLERANCE_EPS && dh <= 0.6 + FLOOR_TOLERANCE_EPS;
    }

    private static boolean isCornerNeighborPassable(
            VoxelSnapshot snapshot, VoxelGrid grid, int x, int y, int z, boolean canFloat) {
        if (!grid.contains(x, y, z)) {
            return false;
        }
        int idx = grid.index(x, y, z);
        if (!snapshot.isPassable(idx)) {
            return false;
        }
        return canFloat || PathTypeCode.code(snapshot.pathTypeAt(idx)) != PathTypeCode.WATER;
    }
}
