package dev.dijkstrazombies.bridge.async;

import dev.dijkstrazombies.core.path.PathBuffer;
import dev.dijkstrazombies.core.path.SearchResult;
import java.util.Objects;

/**
 * Completed pathfinding result produced for a {@link PlanningRequest}.
 */
public record CompletedPlan(
        long requestId,
        int entityId,
        long snapshotEpoch,
        SearchResult result,
        PathBuffer path) {

    public CompletedPlan {
        Objects.requireNonNull(result, "result");
        Objects.requireNonNull(path, "path");
    }
}
