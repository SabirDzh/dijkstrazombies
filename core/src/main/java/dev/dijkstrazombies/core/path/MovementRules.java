package dev.dijkstrazombies.core.path;

import dev.dijkstrazombies.core.world.PathTypeCode;
import dev.dijkstrazombies.core.world.VoxelGrid;
import dev.dijkstrazombies.core.world.VoxelSnapshot;

/**
 * 3D voxel step geometry matching ground zombie movement (2-block adult height):
 * 8 horizontal directions, no diagonal corner cutting at feet or head level,
 * +1 climb with headroom checks at origin y+2 and target y+1, and up to -3 safe drop
 * through a clear fall shaft onto the first standable landing cell.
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

    /** Returns {@code true} if a zombie can stand on {@code index} (WALKABLE/hazards, or WATER with {@code canFloat}). */
    public static boolean isStandable(VoxelSnapshot snapshot, int index, boolean canFloat) {
        if (!snapshot.isPassable(index)) {
            return false;
        }
        byte code = PathTypeCode.code(snapshot.pathTypeAt(index));
        if (code == PathTypeCode.OPEN) {
            return false;
        }
        return canFloat || code != PathTypeCode.WATER;
    }

    /** Returns {@code true} if {@code index} is non-blocking for head/body clearance (including OPEN air). */
    public static boolean isHeadClear(VoxelSnapshot snapshot, int index) {
        return snapshot.isPassable(index);
    }

    /** Bounds-checked head clearance check for world coordinates {@code (x, y, z)}. */
    public static boolean isHeadClear(VoxelSnapshot snapshot, VoxelGrid grid, int x, int y, int z) {
        if (!grid.contains(x, y, z)) {
            return false;
        }
        return snapshot.isPassable(grid.index(x, y, z));
    }

    /** Returns {@code true} if an adult zombie (height 2) can legally stand at {@code index}. */
    public static boolean canOccupy(VoxelSnapshot snapshot, int index, boolean canFloat) {
        VoxelGrid grid = snapshot.grid();
        if (index < 0 || index >= grid.voxelCount() || !isStandable(snapshot, index, canFloat)) {
            return false;
        }
        int x = grid.worldX(index);
        int y = grid.worldY(index);
        int z = grid.worldZ(index);
        return isHeadClear(snapshot, grid, x, y + 1, z);
    }

    /** Validates whether a step {@code from -> to} in direction {@code (dir, dy)} is legal for a 2-block-tall mob. */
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
        if (!isStandable(snapshot, from, canFloat) || !isStandable(snapshot, to, canFloat)) {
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

        if (!isHeadClear(snapshot, grid, fx, fy + 1, fz)
                || !isHeadClear(snapshot, grid, tx, ty + 1, tz)) {
            return false;
        }

        if (dy > 0) {
            if (!isHeadClear(snapshot, grid, fx, fy + 2, fz)) {
                return false;
            }
        } else if (dy < 0) {
            if (!isHeadClear(snapshot, grid, tx, fy, tz)
                    || !isHeadClear(snapshot, grid, tx, fy + 1, tz)) {
                return false;
            }
            for (int y = fy - 1; y >= ty + 1; y--) {
                if (!grid.contains(tx, y, tz)) {
                    return false;
                }
                int shaftIdx = grid.index(tx, y, tz);
                if (!isHeadClear(snapshot, shaftIdx) || isStandable(snapshot, shaftIdx, canFloat)) {
                    return false;
                }
            }
        }

        if ((dir & 1) != 0) {
            int cornerBaseY = Math.max(fy, ty);
            if (!isCornerClear(snapshot, grid, fx + DX[dir], cornerBaseY, fz, canFloat)
                    || !isCornerClear(snapshot, grid, fx, cornerBaseY, fz + DZ[dir], canFloat)) {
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

    private static boolean isCornerClear(
            VoxelSnapshot snapshot, VoxelGrid grid, int x, int baseY, int z, boolean canFloat) {
        if (!grid.contains(x, baseY, z) || !grid.contains(x, baseY + 1, z)) {
            return false;
        }
        int feetIdx = grid.index(x, baseY, z);
        if (!isHeadClear(snapshot, feetIdx)) {
            return false;
        }
        if (!canFloat && PathTypeCode.code(snapshot.pathTypeAt(feetIdx)) == PathTypeCode.WATER) {
            return false;
        }
        return isHeadClear(snapshot, grid.index(x, baseY + 1, z));
    }
}
