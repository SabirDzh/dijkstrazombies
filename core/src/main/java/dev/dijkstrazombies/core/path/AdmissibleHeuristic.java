package dev.dijkstrazombies.core.path;

import dev.dijkstrazombies.core.world.VoxelGrid;

/**
 * Provably admissible and consistent 3D lower-bound heuristic combining 2D octile distance
 * with asymmetric vertical step bounds (+1 climb, -3 drop per step).
 */
public final class AdmissibleHeuristic {
    // Exact dyadic rational (11585 / 8192 = 1.4141845703125) strictly below sqrt(2),
    // preventing IEEE-754 float rounding from ever violating h(u) <= edgeCost + h(v).
    private static final double OCTILE_DIAGONAL = 11585.0 / 8192.0;

    private AdmissibleHeuristic() {
    }

    public static float estimate(VoxelGrid grid, int fromIndex, int toIndex) {
        if (fromIndex == toIndex) {
            return 0.0f;
        }
        return estimateCoords(
                grid.worldX(fromIndex),
                grid.worldY(fromIndex),
                grid.worldZ(fromIndex),
                grid.worldX(toIndex),
                grid.worldY(toIndex),
                grid.worldZ(toIndex));
    }

    /** Division-free octile+vertical lower bound for pre-unpacked coordinates. */
    public static float estimateCoords(int fx, int fy, int fz, int tx, int ty, int tz) {
        int adx = Math.abs(tx - fx);
        int adz = Math.abs(tz - fz);
        int dy = ty - fy;

        int maxXZ = Math.max(adx, adz);
        int minXZ = Math.min(adx, adz);
        double horizontal = (maxXZ - minXZ) + OCTILE_DIAGONAL * minXZ;

        int upSteps = Math.max(0, dy);
        int downDelta = Math.max(0, -dy);
        int downSteps = (downDelta + 2) / 3;

        return (float) Math.max(horizontal, Math.max(upSteps, downSteps));
    }
}
