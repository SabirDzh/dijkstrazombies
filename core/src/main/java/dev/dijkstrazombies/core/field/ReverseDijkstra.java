package dev.dijkstrazombies.core.field;

import dev.dijkstrazombies.core.cost.GazeView;
import dev.dijkstrazombies.core.cost.OccupancyView;
import dev.dijkstrazombies.core.cost.ReservationView;
import dev.dijkstrazombies.core.cost.TargetZone;
import dev.dijkstrazombies.core.path.CostModel;
import dev.dijkstrazombies.core.path.MovementRules;
import dev.dijkstrazombies.core.path.SearchWorkspace;
import dev.dijkstrazombies.core.queue.Int4aryHeap;
import dev.dijkstrazombies.core.world.VoxelGrid;
import dev.dijkstrazombies.core.world.VoxelSnapshot;
import java.util.Arrays;
import java.util.Objects;

/**
 * Computes a shared transposed reverse-Dijkstra potential field from one or more target voxels
 * while preserving directional asymmetry for climbs (+1) and drops (-3).
 */
public final class ReverseDijkstra {
    private final SearchWorkspace workspace;

    public ReverseDijkstra(SearchWorkspace workspace) {
        this.workspace = Objects.requireNonNull(workspace, "workspace");
    }

    public CompletedField compute(
            VoxelSnapshot snapshot,
            int[] sources,
            int sourceCount,
            CostModel costs,
            GazeView gaze,
            OccupancyView occupancy,
            ReservationView reservations,
            TargetZone targetZone,
            int maxVisitedNodes,
            long fieldId,
            int sourcePlayerId,
            long worldEpoch,
            int dimensionId,
            long builtAtTick) {
        return compute(
                snapshot,
                sources,
                sourceCount,
                costs,
                gaze,
                occupancy,
                reservations,
                targetZone,
                maxVisitedNodes,
                fieldId,
                sourcePlayerId,
                worldEpoch,
                dimensionId,
                builtAtTick,
                false);
    }

    public CompletedField compute(
            VoxelSnapshot snapshot,
            int[] sources,
            int sourceCount,
            CostModel costs,
            GazeView gaze,
            OccupancyView occupancy,
            ReservationView reservations,
            TargetZone targetZone,
            int maxVisitedNodes,
            long fieldId,
            int sourcePlayerId,
            long worldEpoch,
            int dimensionId,
            long builtAtTick,
            boolean canFloat) {
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(sources, "sources");
        Objects.requireNonNull(costs, "costs");

        VoxelGrid grid = snapshot.grid();
        int voxelCount = grid.voxelCount();
        if (workspace.capacity() < voxelCount) {
            throw new IllegalArgumentException(
                    "Workspace capacity " + workspace.capacity() + " < voxelCount " + voxelCount);
        }
        if (sourceCount <= 0 || sourceCount > sources.length) {
            throw new IllegalArgumentException("Invalid sourceCount " + sourceCount);
        }
        if (maxVisitedNodes <= 0) {
            throw new IllegalArgumentException("maxVisitedNodes must be positive: " + maxVisitedNodes);
        }

        for (int i = 0; i < sourceCount; i++) {
            int src = sources[i];
            if (src < 0 || src >= voxelCount) {
                throw new IllegalArgumentException(
                        "Source index " + src + " out of grid bounds [0, " + voxelCount + ")");
            }
        }

        int gen = workspace.nextGeneration();
        float[] dist = workspace.dist;
        int[] visitStamp = workspace.visitStamp;
        Int4aryHeap heap = workspace.heap;

        int validSourceCount = 0;
        for (int i = 0; i < sourceCount; i++) {
            int src = sources[i];
            if (MovementRules.canOccupy(snapshot, src, canFloat) && visitStamp[src] != gen) {
                visitStamp[src] = gen;
                dist[src] = 0.0f;
                heap.insert(src, 0.0f, gen);
                validSourceCount++;
            }
        }

        if (validSourceCount == 0) {
            float[] distField = new float[voxelCount];
            Arrays.fill(distField, Float.POSITIVE_INFINITY);
            return CompletedField.createOwned(
                    fieldId,
                    sourcePlayerId,
                    worldEpoch,
                    dimensionId,
                    grid,
                    distField,
                    builtAtTick,
                    0,
                    false,
                    0);
        }

        int visited = 0;
        boolean truncated = false;
        while (!heap.isEmpty()) {
            if (visited >= maxVisitedNodes) {
                truncated = true;
                break;
            }
            int v = heap.poll();
            visited++;
            float distV = dist[v];

            for (int dir = 0; dir < MovementRules.DIR_COUNT; dir++) {
                int reverseDir = (dir + 4) & 7;
                for (int dy = MovementRules.MIN_STEP_DY; dy <= MovementRules.MAX_STEP_DY; dy++) {
                    int u = MovementRules.neighbor(grid, v, reverseDir, -dy);
                    if (u < 0 || !MovementRules.canStep(snapshot, u, v, dir, dy, canFloat)) {
                        continue;
                    }
                    float stepCost = costs.cost(
                            snapshot, u, v, dir, dy, gaze, occupancy, reservations, targetZone);
                    if (!Float.isFinite(stepCost)) {
                        continue;
                    }
                    float tentative = distV + stepCost;
                    if (visitStamp[u] != gen) {
                        visitStamp[u] = gen;
                        dist[u] = tentative;
                        heap.insert(u, tentative, gen);
                    } else if (tentative < dist[u]) {
                        dist[u] = tentative;
                        float existingKey = heap.keyOf(u, gen);
                        if (Float.isNaN(existingKey)) {
                            heap.insert(u, tentative, gen);
                        } else if (tentative < existingKey) {
                            heap.decreaseKey(u, tentative, gen);
                        }
                    }
                }
            }
        }

        float[] distField = new float[voxelCount];
        for (int i = 0; i < voxelCount; i++) {
            distField[i] = visitStamp[i] == gen ? dist[i] : Float.POSITIVE_INFINITY;
        }
        return CompletedField.createOwned(
                fieldId,
                sourcePlayerId,
                worldEpoch,
                dimensionId,
                grid,
                distField,
                builtAtTick,
                visited,
                truncated,
                validSourceCount);
    }
}
