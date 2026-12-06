package dev.dijkstrazombies.bridge.async;

import static dev.dijkstrazombies.bridge.async.TestRequests.request;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class PathPlannerTest {
    @Test
    void workerCountIsMaxOfTwoAndQuarterCores() {
        assertThat(PathPlanner.workerCount(4)).isEqualTo(2);
        assertThat(PathPlanner.workerCount(16)).isEqualTo(4);
        assertThat(PathPlanner.workerCount(2)).isEqualTo(2);
        assertThat(PathPlanner.isAsync(2)).isFalse();
        assertThat(PathPlanner.isAsync(4)).isTrue();
    }

    @Test
    void rejectedTaskFallsBackWithoutBlockingMainThread() throws Exception {
        var pool = new WorkerPool(4, 1);
        int workers = pool.workerCount();
        var started = new CountDownLatch(workers);
        var release = new CountDownLatch(1);
        for (int i = 0; i < workers; i++) {
            assertThat(pool.submit(() -> {
                started.countDown();
                try {
                    release.await();
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
            })).isTrue();
        }
        assertThat(started.await(2, TimeUnit.SECONDS)).isTrue();
        assertThat(pool.submit(() -> {})).isTrue();  // queued in capacity-1 queue
        assertThat(pool.submit(() -> {})).isFalse(); // rejected immediately without blocking
        release.countDown();
        pool.shutdown();
    }

    @Test
    void staleEpochIsNotPublished() throws Exception {
        var pool = new WorkerPool(4, 1);
        var gate = new CountDownLatch(1);
        var started = new CountDownLatch(pool.workerCount());
        for (int i = 0; i < pool.workerCount(); i++) {
            pool.submit(() -> {
                started.countDown();
                try {
                    gate.await();
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
            });
        }
        started.await(2, TimeUnit.SECONDS);

        var planner = new PathPlanner(pool, true);
        var future = planner.submit(request(1));
        planner.cancelAll();
        gate.countDown();

        future.handle((res, err) -> null).get(2, TimeUnit.SECONDS);
        assertThat(planner.tryTake(1)).isNull();
        pool.shutdown();
    }

    @Test
    void synchronousModeOnTwoCoresComputesPlanImmediately() {
        var planner = new PathPlanner(2, 16);
        assertThat(planner.isAsync()).isFalse();
        planner.submit(request(7L)).join();
        var plan = planner.tryTake(7L);
        assertThat(plan).isNotNull();
        assertThat(plan.result().found()).isTrue();
        assertThat(planner.tryTake(7L)).isNull();
        planner.shutdown();
    }
}
