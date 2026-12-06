package dev.dijkstrazombies.bridge.async;

import dev.dijkstrazombies.core.path.SearchWorkspace;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BiFunction;
import java.util.function.ToIntFunction;
import java.util.function.ToLongFunction;

/**
 * Shared bounded async/sync request execution engine with per-worker thread-local search
 * workspaces and epoch-based cancellation.
 */
final class AsyncRequestExecutor<Req, Res> {
    private final WorkerPool pool;
    private final boolean asyncEnabled;
    private final boolean ownsPool;
    private final ToLongFunction<Req> idExtractor;
    private final ToIntFunction<Req> capacityExtractor;
    private final BiFunction<Req, SearchWorkspace, Res> runner;

    private final ThreadLocal<SearchWorkspace> localWorkspace = new ThreadLocal<>();
    private final AtomicLong epoch = new AtomicLong(0L);
    private final Object publishLock = new Object();
    private final ConcurrentHashMap<Long, Res> completed = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, CompletableFuture<Res>> pendingFutures =
            new ConcurrentHashMap<>();

    AsyncRequestExecutor(
            WorkerPool pool,
            boolean asyncEnabled,
            boolean ownsPool,
            ToLongFunction<Req> idExtractor,
            ToIntFunction<Req> capacityExtractor,
            BiFunction<Req, SearchWorkspace, Res> runner) {
        this.pool = Objects.requireNonNull(pool, "pool");
        this.asyncEnabled = asyncEnabled;
        this.ownsPool = ownsPool;
        this.idExtractor = Objects.requireNonNull(idExtractor, "idExtractor");
        this.capacityExtractor = Objects.requireNonNull(capacityExtractor, "capacityExtractor");
        this.runner = Objects.requireNonNull(runner, "runner");
    }

    CompletableFuture<Res> submit(Req request) {
        Objects.requireNonNull(request, "request");
        long requestId = idExtractor.applyAsLong(request);
        long submitEpoch = epoch.get();
        CompletableFuture<Res> future = new CompletableFuture<>();
        pendingFutures.put(requestId, future);

        Runnable task = () -> execute(request, requestId, submitEpoch, future);
        if (!asyncEnabled) {
            task.run();
            return future;
        }

        if (!pool.submit(task)) {
            pendingFutures.remove(requestId, future);
            future.cancel(false);
        }
        return future;
    }

    Res tryTake(long requestId) {
        return completed.remove(requestId);
    }

    void cancelAll() {
        synchronized (publishLock) {
            epoch.incrementAndGet();
            completed.clear();
            for (Long id : pendingFutures.keySet()) {
                CompletableFuture<Res> future = pendingFutures.remove(id);
                if (future != null) {
                    future.cancel(false);
                }
            }
        }
    }

    int queueDepth() {
        return asyncEnabled ? pool.queueDepth() : 0;
    }

    boolean isAsync() {
        return asyncEnabled;
    }

    void shutdown() {
        cancelAll();
        if (ownsPool) {
            pool.shutdown();
        }
    }

    private void execute(
            Req request,
            long requestId,
            long submitEpoch,
            CompletableFuture<Res> future) {
        if (epoch.get() != submitEpoch) {
            pendingFutures.remove(requestId, future);
            future.cancel(false);
            return;
        }

        int neededCapacity = capacityExtractor.applyAsInt(request);
        SearchWorkspace workspace = localWorkspace.get();
        if (workspace == null || workspace.capacity() < neededCapacity) {
            workspace = new SearchWorkspace(neededCapacity);
            localWorkspace.set(workspace);
        }

        Res result = runner.apply(request, workspace);
        synchronized (publishLock) {
            pendingFutures.remove(requestId, future);
            if (epoch.get() != submitEpoch) {
                future.cancel(false);
                return;
            }
            completed.put(requestId, result);
            future.complete(result);
        }
    }
}
