package dev.dijkstrazombies.bridge.async;

import dev.dijkstrazombies.core.config.ConfigSnapshot;
import dev.dijkstrazombies.core.cost.GazeView;
import dev.dijkstrazombies.core.cost.OccupancyView;
import dev.dijkstrazombies.core.cost.ReservationView;
import dev.dijkstrazombies.core.cost.TargetZone;
import dev.dijkstrazombies.core.world.VoxelSnapshot;
import java.util.Objects;

/**
 * Immutable worker input for an asynchronous A* path query.
 */
public record PlanningRequest(
        long requestId,
        int entityId,
        long snapshotEpoch,
        VoxelSnapshot snapshot,
        int startIndex,
        int[] goalIndices,
        ConfigSnapshot config,
        GazeView gaze,
        OccupancyView occupancy,
        ReservationView reservations,
        TargetZone exemption,
        int maxVisitedNodes,
        float heuristicWeight) {

    public PlanningRequest {
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(goalIndices, "goalIndices");
        Objects.requireNonNull(config, "config");
        Objects.requireNonNull(gaze, "gaze");
        Objects.requireNonNull(occupancy, "occupancy");
        Objects.requireNonNull(reservations, "reservations");
        Objects.requireNonNull(exemption, "exemption");
        goalIndices = goalIndices.clone();
    }
}
