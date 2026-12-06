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
 * and weighted (w > 1.0) heuristic modes.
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

        int gen = workspace.nextGeneration();
        float[] dist = workspace.dist;
        int[] parent = workspace.parent;
        byte[] parentDir = workspace.parentDir;
        int[] visitStamp = workspace.visitStamp;
        Int4aryHeap heap = workspace.heap;

        visitStamp[start] = gen;
        dist[start] = 0.0f;
        parent[start] = -1;
        parentDir[start] = -1;
        float startF = heuristicWeight == 0.0f
                ? 0.0f
                : heuristicWeight * minHeuristic(grid, start, goals, goalCount, costModel);
        heap.insert(start, startF, gen);

        int visited = 0;
        while (!heap.isEmpty()) {
            int u = heap.poll();
            visited++;
            if (isGoal(u, goals, goalCount)) {
                reconstructPath(u, parent, parentDir, out);
                return new SearchResult(true, dist[u], visited, false);
            }
            if (visited >= maxVisitedNodes) {
                return new SearchResult(false, Float.POSITIVE_INFINITY, visited, true);
            }

            float gU = dist[u];
            for (int dir = 0; dir < MovementRules.DIR_COUNT; dir++) {
                for (int dy = MovementRules.MIN_STEP_DY; dy <= MovementRules.MAX_STEP_DY; dy++) {
                    int v = MovementRules.neighbor(grid, u, dir, dy);
                    if (v < 0 || !MovementRules.canStep(snapshot, u, v, dir, dy, canFloat)) {
                        continue;
                    }
                    float edgeCost = costModel.cost(
                            snapshot, u, v, dir, dy, gaze, occupancy, reservations, targetZone);
                    if (!Float.isFinite(edgeCost)) {
                        continue;
                    }
                    float tentative = gU + edgeCost;
                    if (visitStamp[v] != gen) {
                        visitStamp[v] = gen;
                        dist[v] = tentative;
                        parent[v] = u;
                        parentDir[v] = (byte) dir;
                        float f = tentative + (heuristicWeight == 0.0f
                                ? 0.0f
                                : heuristicWeight * minHeuristic(grid, v, goals, goalCount, costModel));
                        heap.insert(v, f, gen);
                    } else if (tentative < dist[v]) {
                        dist[v] = tentative;
                        parent[v] = u;
                        parentDir[v] = (byte) dir;
                        float f = tentative + (heuristicWeight == 0.0f
                                ? 0.0f
                                : heuristicWeight * minHeuristic(grid, v, goals, goalCount, costModel));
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
            VoxelGrid grid, int from, int[] goals, int goalCount, CostModel costModel) {
        float best = Float.POSITIVE_INFINITY;
        for (int i = 0; i < goalCount; i++) {
            float h = costModel.heuristic(grid, from, goals[i]);
            if (h < best) {
                best = h;
            }
        }
        return best;
    }

    private static void reconstructPath(int goal, int[] parent, byte[] parentDir, PathBuffer out) {
        int cur = goal;
        while (cur != -1) {
            out.add(cur, parentDir[cur]);
            cur = parent[cur];
        }
        out.reverse();
    }
}
