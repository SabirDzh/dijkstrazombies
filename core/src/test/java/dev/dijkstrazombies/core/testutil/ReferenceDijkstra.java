package dev.dijkstrazombies.core.testutil;

import dev.dijkstrazombies.core.cost.GazeView;
import dev.dijkstrazombies.core.cost.OccupancyView;
import dev.dijkstrazombies.core.cost.ReservationView;
import dev.dijkstrazombies.core.cost.TargetZone;
import dev.dijkstrazombies.core.path.CostModel;
import dev.dijkstrazombies.core.path.MovementRules;
import dev.dijkstrazombies.core.path.SearchResult;
import dev.dijkstrazombies.core.world.VoxelGrid;
import dev.dijkstrazombies.core.world.VoxelSnapshot;
import java.util.Arrays;
import java.util.Comparator;
import java.util.PriorityQueue;

/**
 * Unoptimized JDK {@link PriorityQueue} reference Dijkstra used solely to verify
 * optimality of {@code AStarSearch} and {@code ReverseDijkstra}.
 */
public final class ReferenceDijkstra {
    private ReferenceDijkstra() {
    }

    public static SearchResult search(
            VoxelSnapshot snapshot, int start, int goal, CostModel costs, TargetZone targetZone) {
        return search(snapshot, start, goal, costs, i -> 0.0f, i -> 0, i -> 0, targetZone);
    }

    public static SearchResult search(
            VoxelSnapshot snapshot,
            int start,
            int goal,
            CostModel costs,
            GazeView gaze,
            OccupancyView occupancy,
            ReservationView reservations,
            TargetZone targetZone) {
        VoxelGrid grid = snapshot.grid();
        int count = grid.voxelCount();
        if (!MovementRules.canOccupy(snapshot, start, false)
                || !MovementRules.canOccupy(snapshot, goal, false)) {
            return new SearchResult(false, Float.POSITIVE_INFINITY, 0, false);
        }

        float[] dist = new float[count];
        Arrays.fill(dist, Float.POSITIVE_INFINITY);
        boolean[] settled = new boolean[count];
        var pq = new PriorityQueue<NodeDist>(Comparator.comparingDouble(n -> n.dist));

        dist[start] = 0.0f;
        pq.add(new NodeDist(start, 0.0f));
        int visited = 0;

        while (!pq.isEmpty()) {
            NodeDist cur = pq.poll();
            int u = cur.node;
            if (settled[u]) {
                continue;
            }
            settled[u] = true;
            visited++;
            if (u == goal) {
                return new SearchResult(true, dist[u], visited, false);
            }
            for (int dir = 0; dir < MovementRules.DIR_COUNT; dir++) {
                for (int dy = MovementRules.MIN_STEP_DY; dy <= MovementRules.MAX_STEP_DY; dy++) {
                    int v = MovementRules.neighbor(grid, u, dir, dy);
                    if (v < 0 || settled[v] || !MovementRules.canStep(snapshot, u, v, dir, dy, false)) {
                        continue;
                    }
                    float stepCost = costs.cost(snapshot, u, v, dir, dy, gaze, occupancy, reservations, targetZone);
                    float nextDist = dist[u] + stepCost;
                    if (nextDist < dist[v]) {
                        dist[v] = nextDist;
                        pq.add(new NodeDist(v, nextDist));
                    }
                }
            }
        }
        return new SearchResult(false, Float.POSITIVE_INFINITY, visited, false);
    }

    public static float[] distances(
            VoxelSnapshot snapshot,
            int start,
            CostModel costs,
            GazeView gaze,
            OccupancyView occupancy,
            ReservationView reservations,
            TargetZone targetZone) {
        VoxelGrid grid = snapshot.grid();
        int count = grid.voxelCount();
        float[] dist = new float[count];
        Arrays.fill(dist, Float.POSITIVE_INFINITY);
        if (!MovementRules.canOccupy(snapshot, start, false)) {
            return dist;
        }
        boolean[] settled = new boolean[count];
        var pq = new PriorityQueue<NodeDist>(Comparator.comparingDouble(n -> n.dist));
        dist[start] = 0.0f;
        pq.add(new NodeDist(start, 0.0f));

        while (!pq.isEmpty()) {
            NodeDist cur = pq.poll();
            int u = cur.node;
            if (settled[u]) {
                continue;
            }
            settled[u] = true;
            for (int dir = 0; dir < MovementRules.DIR_COUNT; dir++) {
                for (int dy = MovementRules.MIN_STEP_DY; dy <= MovementRules.MAX_STEP_DY; dy++) {
                    int v = MovementRules.neighbor(grid, u, dir, dy);
                    if (v < 0 || settled[v] || !MovementRules.canStep(snapshot, u, v, dir, dy, false)) {
                        continue;
                    }
                    float stepCost = costs.cost(snapshot, u, v, dir, dy, gaze, occupancy, reservations, targetZone);
                    float nextDist = dist[u] + stepCost;
                    if (nextDist < dist[v]) {
                        dist[v] = nextDist;
                        pq.add(new NodeDist(v, nextDist));
                    }
                }
            }
        }
        return dist;
    }

    private record NodeDist(int node, float dist) {
    }
}
