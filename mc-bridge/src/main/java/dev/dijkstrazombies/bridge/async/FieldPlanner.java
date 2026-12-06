package dev.dijkstrazombies.bridge.async;

import dev.dijkstrazombies.core.field.CompletedField;
import dev.dijkstrazombies.core.field.ReverseDijkstra;
import dev.dijkstrazombies.core.path.SearchWorkspace;
import java.util.concurrent.CompletableFuture;

/**
 * Bounded async/sync Reverse Dijkstra field planner with per-worker thread-local workspaces
 * and epoch-based cancellation.
 */
public final class FieldPlanner {
    private final AsyncRequestExecutor<FieldRequest, CompletedField> executor;

    public FieldPlanner(int cores, int queueCapacity) {
        this(new WorkerPool(cores, queueCapacity), isAsync(cores), true);
    }

    public FieldPlanner(WorkerPool pool, boolean asyncEnabled) {
        this(pool, asyncEnabled, false);
    }

    private FieldPlanner(WorkerPool pool, boolean asyncEnabled, boolean ownsPool) {
        this.executor = new AsyncRequestExecutor<>(
                pool,
                asyncEnabled,
                ownsPool,
                FieldRequest::requestId,
                req -> req.snapshot().grid().voxelCount(),
                FieldPlanner::computeField);
    }

    public static int workerCount(int cores) {
        return Math.max(2, cores / 4);
    }

    public static boolean isAsync(int cores) {
        return cores > 2;
    }

    public CompletableFuture<CompletedField> submit(FieldRequest request) {
        return executor.submit(request);
    }

    public CompletedField tryTake(long requestId) {
        return executor.tryTake(requestId);
    }

    public void cancelAll() {
        executor.cancelAll();
    }

    public int queueDepth() {
        return executor.queueDepth();
    }

    public boolean isAsync() {
        return executor.isAsync();
    }

    public void shutdown() {
        executor.shutdown();
    }

    private static CompletedField computeField(FieldRequest request, SearchWorkspace workspace) {
        return new ReverseDijkstra(workspace).compute(
                request.snapshot(),
                request.sources(),
                request.sourceCount(),
                request.costs(),
                request.gaze(),
                request.occupancy(),
                request.reservations(),
                request.exemption(),
                request.maxVisitedNodes(),
                request.fieldId(),
                request.playerId(),
                request.worldEpoch(),
                request.dimensionId(),
                request.builtAtTick());
    }
}
