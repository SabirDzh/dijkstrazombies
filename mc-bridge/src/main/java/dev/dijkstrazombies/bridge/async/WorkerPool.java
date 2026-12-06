package dev.dijkstrazombies.bridge.async;

import java.util.Objects;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Bounded daemon worker pool for off-thread pathfinding and distance-field computation.
 */
public final class WorkerPool {
    private final int workerCount;
    private final boolean async;
    private final int queueCapacity;
    private final ArrayBlockingQueue<Runnable> queue;
    private final ThreadPoolExecutor executor;

    public WorkerPool(int cores, int queueCapacity) {
        if (cores <= 0) {
            throw new IllegalArgumentException("cores must be positive: " + cores);
        }
        if (queueCapacity <= 0) {
            throw new IllegalArgumentException("queueCapacity must be positive: " + queueCapacity);
        }
        this.workerCount = Math.max(2, cores / 4);
        this.async = cores > 2;
        this.queueCapacity = queueCapacity;
        this.queue = new ArrayBlockingQueue<>(queueCapacity);

        AtomicInteger threadId = new AtomicInteger(0);
        ThreadFactory factory = runnable -> {
            Thread thread = new Thread(runnable, "dijkstrazombies-worker-" + threadId.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        };

        this.executor = new ThreadPoolExecutor(
                workerCount,
                workerCount,
                60L,
                TimeUnit.SECONDS,
                queue,
                factory,
                new ThreadPoolExecutor.AbortPolicy());
    }

    public int workerCount() {
        return workerCount;
    }

    public boolean isAsync() {
        return async;
    }

    public int queueDepth() {
        return queue.size();
    }

    public int queueCapacity() {
        return queueCapacity;
    }

    public boolean isShutdown() {
        return executor.isShutdown();
    }

    /**
     * Enqueues a task without blocking the calling thread. Returns {@code false} if the bounded
     * queue is full or the pool has been shut down.
     */
    public boolean submit(Runnable task) {
        Objects.requireNonNull(task, "task");
        if (executor.isShutdown()) {
            return false;
        }
        try {
            executor.execute(task);
            return true;
        } catch (RejectedExecutionException rejected) {
            return false;
        }
    }

    public void shutdown() {
        executor.shutdownNow();
    }
}
