package dev.dijkstrazombies.bridge.async;

import dev.dijkstrazombies.core.cost.GazeView;
import dev.dijkstrazombies.core.cost.OccupancyView;
import dev.dijkstrazombies.core.cost.ReservationView;
import dev.dijkstrazombies.core.cost.TargetZone;
import dev.dijkstrazombies.core.path.CostModel;
import dev.dijkstrazombies.core.world.VoxelSnapshot;
import java.util.Objects;

/**
 * Immutable worker input for an asynchronous Reverse Dijkstra distance-field build.
 */
public record FieldRequest(
        long requestId,
        int playerId,
        long snapshotEpoch,
        VoxelSnapshot snapshot,
        int[] sources,
        int sourceCount,
        CostModel costs,
        GazeView gaze,
        OccupancyView occupancy,
        ReservationView reservations,
        TargetZone exemption,
        int maxVisitedNodes,
        long fieldId,
        long worldEpoch,
        int dimensionId,
        long builtAtTick) {

    public FieldRequest {
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(sources, "sources");
        Objects.requireNonNull(costs, "costs");
        Objects.requireNonNull(gaze, "gaze");
        Objects.requireNonNull(occupancy, "occupancy");
        Objects.requireNonNull(reservations, "reservations");
        Objects.requireNonNull(exemption, "exemption");
        sources = sources.clone();
        if (sourceCount < 0 || sourceCount > sources.length) {
            throw new IllegalArgumentException(
                    "sourceCount out of bounds: " + sourceCount + " for length " + sources.length);
        }
    }
}
