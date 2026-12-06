package dev.dijkstrazombies.bridge.async;

import dev.dijkstrazombies.core.path.AStarSearch;
import dev.dijkstrazombies.core.path.CostModel;
import dev.dijkstrazombies.core.path.PathBuffer;
import dev.dijkstrazombies.core.path.SearchResult;
import dev.dijkstrazombies.core.path.SearchWorkspace;
import dev.dijkstrazombies.core.world.VoxelSnapshot;
import java.util.concurrent.CompletableFuture;

/**
 * Bounded async/sync A* path planner with per-worker thread-local workspaces and epoch-based
 * cancellation.
 */
public final class PathPlanner {
    private static final int INITIAL_PATH_CAPACITY = 128;
    private static final int MAX_INITIAL_PATH_CAPACITY = 1024;

    private final AsyncRequestExecutor<PlanningRequest, CompletedPlan> executor;

    public PathPlanner(int cores, int queueCapacity) {
        this(new WorkerPool(cores, queueCapacity), isAsync(cores), true);
    }

    public PathPlanner(WorkerPool pool, boolean asyncEnabled) {
        this(pool, asyncEnabled, false);
    }

    private PathPlanner(WorkerPool pool, boolean asyncEnabled, boolean ownsPool) {
        this.executor = new AsyncRequestExecutor<>(
                pool,
                asyncEnabled,
                ownsPool,
                PlanningRequest::requestId,
                req -> req.snapshot().grid().voxelCount(),
                PathPlanner::computePlan);
    }

    public static int workerCount(int cores) {
        return Math.max(2, cores / 4);
    }

    public static boolean isAsync(int cores) {
        return cores > 2;
    }

    public CompletableFuture<CompletedPlan> submit(PlanningRequest request) {
        return executor.submit(request);
    }

    public CompletedPlan tryTake(long requestId) {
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

    private static CompletedPlan computePlan(PlanningRequest request, SearchWorkspace workspace) {
        VoxelSnapshot snapshot = request.snapshot();
        int neededCapacity = snapshot.grid().voxelCount();
        int pathCapacity = Math.max(INITIAL_PATH_CAPACITY, Math.min(neededCapacity, MAX_INITIAL_PATH_CAPACITY));
        PathBuffer pathBuffer = new PathBuffer(pathCapacity);
        CostModel costModel = new CostModel(request.config(), false);
        SearchResult result = new AStarSearch(workspace).find(
                snapshot,
                request.startIndex(),
                request.goalIndices(),
                request.goalIndices().length,
                costModel,
                request.gaze(),
                request.occupancy(),
                request.reservations(),
                request.exemption(),
                request.maxVisitedNodes(),
                request.heuristicWeight(),
                pathBuffer);

        return new CompletedPlan(
                request.requestId(),
                request.entityId(),
                request.snapshotEpoch(),
                result,
                pathBuffer);
    }
}
