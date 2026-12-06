package dev.dijkstrazombies.bridge.async;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class AsyncRequestExecutorTest {
    @Test
    void validatesCapacityBeforeEnqueueingAndCleansUpPendingOnRunnerFailure() {
        var pool = new WorkerPool(4, 4);
        var executor = new AsyncRequestExecutor<Integer, String>(
                pool,
                true,
                false,
                Integer::longValue,
                cap -> cap,
                (req, ws) -> {
                    throw new IllegalStateException("worker boom");
                });

        assertThatThrownBy(() -> executor.submit(0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(executor.pendingCount()).isZero();

        var future = executor.submit(16);
        assertThatThrownBy(() -> future.get(2, TimeUnit.SECONDS))
                .isInstanceOf(ExecutionException.class)
                .hasCauseInstanceOf(IllegalStateException.class);
        assertThat(executor.pendingCount()).isZero();
        assertThat(executor.tryTake(16)).isNull();
        pool.shutdown();
    }
}
