package dev.dijkstrazombies.bridge.async;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TickBudgetTest {
    @Test
    void acquiresWithinBudgetAndResetsBetweenTicks() {
        var budget = new TickBudget(250_000L);
        assertThat(budget.tryAcquire(100_000L)).isTrue();
        assertThat(budget.tryAcquire(150_000L)).isTrue();
        assertThat(budget.tryAcquire(1L)).isFalse();
        assertThat(budget.remainingNanos()).isZero();

        budget.reset();
        assertThat(budget.remainingNanos()).isEqualTo(250_000L);
        assertThat(budget.tryAcquire(200_000L)).isTrue();
    }
}
