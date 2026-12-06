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

    /** Returns the stride offset delta between {@code from} and {@code to} for a valid step. */
    public static int stepOffset(int dir, int dy, int sideXZ, int sliceStride) {
        return DX[dir] + DZ[dir] * sideXZ + dy * sliceStride;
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
        if (index < 0 || index >= grid.voxelCount()) {
            return false;
        }
        return canOccupyUnpacked(snapshot, grid, index, grid.worldX(index), grid.worldY(index), grid.worldZ(index), canFloat);
    }

    /** Division-free occupancy check when world coordinates are already unpacked. */
    public static boolean canOccupyUnpacked(
            VoxelSnapshot snapshot, VoxelGrid grid, int index, int x, int y, int z, boolean canFloat) {
        if (!isStandable(snapshot, index, canFloat)) {
            return false;
        }
        int sliceStride = grid.sliceStride();
        return y + 1 <= grid.originY() + grid.radiusY()
                && snapshot.isPassable(index + sliceStride);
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
        int fx = grid.worldX(from);
        int fy = grid.worldY(from);
        int fz = grid.worldZ(from);
        int tx = grid.worldX(to);
        int ty = grid.worldY(to);
        int tz = grid.worldZ(to);
        if (tx != fx + DX[dir] || ty != fy + dy || tz != fz + DZ[dir]) {
            return false;
        }
        if (!canOccupyUnpacked(snapshot, grid, from, fx, fy, fz, canFloat)) {
            return false;
        }
        return canStepFromChecked(snapshot, grid, from, fx, fy, fz, to, tx, ty, tz, dir, dy, canFloat);
    }

    /**
     * Fast stride-based validation when {@code from} has already passed {@link #canOccupyUnpacked}
     * and {@code to} equals {@code from + DX[dir] + DZ[dir] * sideXZ + dy * sliceStride} within grid bounds.
     */
    public static boolean canStepFromChecked(
            VoxelSnapshot snapshot,
            VoxelGrid grid,
            int from,
            int fx,
            int fy,
            int fz,
            int to,
            int tx,
            int ty,
            int tz,
            int dir,
            int dy,
            boolean canFloat) {
        if (!canOccupyUnpacked(snapshot, grid, to, tx, ty, tz, canFloat)) {
            return false;
        }
        return checkShaftCornersAndFloor(snapshot, grid, from, fx, fy, to, ty, dir, dy, canFloat);
    }

    /**
     * Fast stride-based validation for Reverse Dijkstra where {@code to} is the settled/popped node
     * (already {@link #canOccupyUnpacked}) and candidate predecessor {@code from} must be verified.
     */
    public static boolean canStepToChecked(
            VoxelSnapshot snapshot,
            VoxelGrid grid,
            int from,
            int fx,
            int fy,
            int fz,
            int to,
            int tx,
            int ty,
            int tz,
            int dir,
            int dy,
            boolean canFloat) {
        if (!canOccupyUnpacked(snapshot, grid, from, fx, fy, fz, canFloat)) {
            return false;
        }
        return checkShaftCornersAndFloor(snapshot, grid, from, fx, fy, to, ty, dir, dy, canFloat);
    }

    private static boolean checkShaftCornersAndFloor(
            VoxelSnapshot snapshot,
            VoxelGrid grid,
            int from,
            int fx,
            int fy,
            int to,
            int ty,
            int dir,
            int dy,
            boolean canFloat) {
        int sideXZ = grid.sideXZ();
        int sliceStride = grid.sliceStride();
        int maxY = grid.originY() + grid.radiusY();
        int dx = DX[dir];
        int dz = DZ[dir];

        if (dy > 0) {
            if (fy + 2 > maxY || !snapshot.isPassable(from + (sliceStride << 1))) {
                return false;
            }
        } else if (dy < 0) {
            // Lateral entry into the destination column at origin (fy, fy + 1).
            if (fy + 1 > maxY) {
                return false;
            }
            int horizDest = from + dx + dz * sideXZ;
            if (!snapshot.isPassable(horizDest) || !snapshot.isPassable(horizDest + sliceStride)) {
                return false;
            }
            int shaftIdx = horizDest - sliceStride;
            for (int y = fy - 1; y >= ty + 1; y--) {
                if (!snapshot.isPassable(shaftIdx) || isStandable(snapshot, shaftIdx, canFloat)) {
                    return false;
                }
                shaftIdx -= sliceStride;
            }
        }

        if ((dir & 1) != 0) {
            int cornerBaseY = Math.max(fy, ty);
            if (cornerBaseY + 1 > maxY) {
                return false;
            }
            int cornerFromBase = from + Math.max(0, dy) * sliceStride;
            int cornerXIdx = cornerFromBase + dx;
            int cornerZIdx = cornerFromBase + dz * sideXZ;
            if (!isCornerClearIdx(snapshot, cornerXIdx, sliceStride, canFloat)
                    || !isCornerClearIdx(snapshot, cornerZIdx, sliceStride, canFloat)) {
                return false;
            }
        }

        double dh = snapshot.floorHeightAtY(to, ty) - snapshot.floorHeightAtY(from, fy);
        if (dy > 0) {
            return dh <= 1.0 + FLOOR_TOLERANCE_EPS && dh >= -0.6 - FLOOR_TOLERANCE_EPS;
        }
        if (dy == 0) {
            return Math.abs(dh) <= 0.6 + FLOOR_TOLERANCE_EPS;
        }
        return dh >= -3.0 - FLOOR_TOLERANCE_EPS && dh <= 0.6 + FLOOR_TOLERANCE_EPS;
    }

    private static boolean isCornerClearIdx(
            VoxelSnapshot snapshot, int feetIdx, int sliceStride, boolean canFloat) {
        if (!snapshot.isPassable(feetIdx)) {
            return false;
        }
        if (!canFloat && PathTypeCode.code(snapshot.pathTypeAt(feetIdx)) == PathTypeCode.WATER) {
            return false;
        }
        return snapshot.isPassable(feetIdx + sliceStride);
    }
}
