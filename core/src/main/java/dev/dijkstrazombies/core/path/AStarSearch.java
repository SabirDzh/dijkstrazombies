package dev.dijkstrazombies.core.path;

import dev.dijkstrazombies.core.cost.GazeView;
import dev.dijkstrazombies.core.cost.OccupancyView;
import dev.dijkstrazombies.core.cost.ReservationView;
import dev.dijkstrazombies.core.cost.TargetZone;
import dev.dijkstrazombies.core.queue.Int4aryHeap;
import dev.dijkstrazombies.core.world.VoxelGrid;
import dev.dijkstrazombies.core.world.VoxelSnapshot;
import java.util.Objects;

/**
 * Allocation-free A* search over {@link VoxelSnapshot} supporting admissible (w = 1.0)
 * and weighted (w > 1.0) heuristic modes with stride-indexed neighbor traversal and
 * single-byte step-code path reconstruction.
 */
public final class AStarSearch {
    private final SearchWorkspace workspace;

    public AStarSearch(SearchWorkspace workspace) {
        this.workspace = Objects.requireNonNull(workspace, "workspace");
    }

    public SearchResult find(
            VoxelSnapshot snapshot,
            int start,
            int[] goals,
            int goalCount,
            CostModel costModel,
            GazeView gaze,
            OccupancyView occupancy,
            ReservationView reservations,
            TargetZone targetZone,
            int maxVisitedNodes,
            float heuristicWeight,
            PathBuffer out) {
        return find(
                snapshot,
                start,
                goals,
                goalCount,
                costModel,
                gaze,
                occupancy,
                reservations,
                targetZone,
                maxVisitedNodes,
                heuristicWeight,
                false,
                out);
    }

    public SearchResult find(
            VoxelSnapshot snapshot,
            int start,
            int[] goals,
            int goalCount,
            CostModel costModel,
            GazeView gaze,
            OccupancyView occupancy,
            ReservationView reservations,
            TargetZone targetZone,
            int maxVisitedNodes,
            float heuristicWeight,
            boolean canFloat,
            PathBuffer out) {
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(goals, "goals");
        Objects.requireNonNull(costModel, "costModel");
        Objects.requireNonNull(out, "out");
        out.clear();

        VoxelGrid grid = snapshot.grid();
        int voxelCount = grid.voxelCount();
        if (workspace.capacity() < voxelCount) {
            throw new IllegalArgumentException(
                    "Workspace capacity " + workspace.capacity() + " < voxelCount " + voxelCount);
        }
        if (goalCount <= 0 || goalCount > goals.length) {
            throw new IllegalArgumentException("Invalid goalCount " + goalCount);
        }
        if (start < 0 || start >= voxelCount || maxVisitedNodes <= 0 || heuristicWeight < 0.0f) {
            return new SearchResult(false, Float.POSITIVE_INFINITY, 0, false);
        }
        if (!MovementRules.canOccupy(snapshot, start, canFloat)) {
            return new SearchResult(false, Float.POSITIVE_INFINITY, 0, false);
        }
        if (isGoal(start, goals, goalCount)) {
            out.add(start, (byte) -1);
            return new SearchResult(true, 0.0f, 1, false);
        }

        int sideXZ = grid.sideXZ();
        int sideY = grid.sideY();
        int sliceStride = grid.sliceStride();
        int minX = grid.minWorldX();
        int minY = grid.minWorldY();
        int minZ = grid.minWorldZ();

        workspace.ensureGoalCapacity(goalCount);
        int[] gx = workspace.goalX();
        int[] gy = workspace.goalY();
        int[] gz = workspace.goalZ();
        for (int i = 0; i < goalCount; i++) {
            int g = goals[i];
            gx[i] = grid.worldX(g);
            gy[i] = grid.worldY(g);
            gz[i] = grid.worldZ(g);
        }

        TargetZone activeZone = (targetZone != null && !targetZone.isEmpty()) ? targetZone : null;

        int gen = workspace.nextGeneration();
        float[] dist = workspace.dist;
        byte[] parentDir = workspace.parentDir;
        int[] visitStamp = workspace.visitStamp;
        Int4aryHeap heap = workspace.heap;

        visitStamp[start] = gen;
        dist[start] = 0.0f;
        parentDir[start] = -1;

        int startSlice = start / sliceStride;
        int startRem = start - startSlice * sliceStride;
        int startZRel = startRem / sideXZ;
        int startXRel = startRem - startZRel * sideXZ;
        float startF = heuristicWeight == 0.0f
                ? 0.0f
                : heuristicWeight * minHeuristic(
                        minX + startXRel, minY + startSlice, minZ + startZRel,
                        gx, gy, gz, goalCount);
        heap.insert(start, startF, gen);

        int visited = 0;
        while (!heap.isEmpty()) {
            int u = heap.poll();
            visited++;
            if (isGoal(u, goals, goalCount)) {
                reconstructPath(u, parentDir, sideXZ, sliceStride, out);
                return new SearchResult(true, dist[u], visited, false);
            }
            if (visited >= maxVisitedNodes) {
                return new SearchResult(false, Float.POSITIVE_INFINITY, visited, true);
            }

            int uSlice = u / sliceStride;
            int uRem = u - uSlice * sliceStride;
            int uzRel = uRem / sideXZ;
            int uxRel = uRem - uzRel * sideXZ;
            int ux = minX + uxRel;
            int uy = minY + uSlice;
            int uz = minZ + uzRel;
            float gU = dist[u];

            for (int dir = 0; dir < MovementRules.DIR_COUNT; dir++) {
                int dx = MovementRules.dirOffsetX(dir);
                int dz = MovementRules.dirOffsetZ(dir);
                int vxRel = uxRel + dx;
                int vzRel = uzRel + dz;
                if (vxRel < 0 || vxRel >= sideXZ || vzRel < 0 || vzRel >= sideXZ) {
                    continue;
                }
                int vx = ux + dx;
                int vz = uz + dz;
                int horizBase = u + dx + dz * sideXZ;

                for (int dy = MovementRules.MIN_STEP_DY; dy <= MovementRules.MAX_STEP_DY; dy++) {
                    int vyRel = uSlice + dy;
                    if (vyRel < 0 || vyRel >= sideY) {
                        continue;
                    }
                    int vy = uy + dy;
                    int v = horizBase + dy * sliceStride;
                    if (!MovementRules.canStepFromChecked(
                            snapshot, grid, u, ux, uy, uz, v, vx, vy, vz, dir, dy, canFloat)) {
                        continue;
                    }
                    float edgeCost = costModel.costValidatedUnpacked(
                            snapshot, v, vx, vy, vz, dir, dy, gaze, occupancy, reservations, activeZone);
                    if (!Float.isFinite(edgeCost)) {
                        continue;
                    }
                    float tentative = gU + edgeCost;
                    if (visitStamp[v] != gen) {
                        visitStamp[v] = gen;
                        dist[v] = tentative;
                        parentDir[v] = SearchWorkspace.encodeStep(dir, dy);
                        float f = tentative + (heuristicWeight == 0.0f
                                ? 0.0f
                                : heuristicWeight * minHeuristic(vx, vy, vz, gx, gy, gz, goalCount));
                        heap.insert(v, f, gen);
                    } else if (tentative < dist[v]) {
                        dist[v] = tentative;
                        parentDir[v] = SearchWorkspace.encodeStep(dir, dy);
                        float f = tentative + (heuristicWeight == 0.0f
                                ? 0.0f
                                : heuristicWeight * minHeuristic(vx, vy, vz, gx, gy, gz, goalCount));
                        float existingKey = heap.keyOf(v, gen);
                        if (Float.isNaN(existingKey)) {
                            heap.insert(v, f, gen);
                        } else if (f < existingKey) {
                            heap.decreaseKey(v, f, gen);
                        }
                    }
                }
            }
        }
        return new SearchResult(false, Float.POSITIVE_INFINITY, visited, false);
    }

    private static boolean isGoal(int node, int[] goals, int goalCount) {
        for (int i = 0; i < goalCount; i++) {
            if (goals[i] == node) {
                return true;
            }
        }
        return false;
    }

    private static float minHeuristic(
            int fx, int fy, int fz, int[] gx, int[] gy, int[] gz, int goalCount) {
        if (goalCount == 1) {
            return AdmissibleHeuristic.estimateCoords(fx, fy, fz, gx[0], gy[0], gz[0]);
        }
        float best = Float.POSITIVE_INFINITY;
        for (int i = 0; i < goalCount; i++) {
            float h = AdmissibleHeuristic.estimateCoords(fx, fy, fz, gx[i], gy[i], gz[i]);
            if (h < best) {
                best = h;
            }
        }
        return best;
    }

    private static void reconstructPath(
            int goal, byte[] parentDir, int sideXZ, int sliceStride, PathBuffer out) {
        int cur = goal;
        while (true) {
            byte code = parentDir[cur];
            if (code == -1) {
                out.add(cur, (byte) -1);
                break;
            }
            int dir = SearchWorkspace.decodeDir(code);
            int dy = SearchWorkspace.decodeDy(code);
            out.add(cur, (byte) dir);
            cur -= MovementRules.stepOffset(dir, dy, sideXZ, sliceStride);
        }
        out.reverse();
    }
}
