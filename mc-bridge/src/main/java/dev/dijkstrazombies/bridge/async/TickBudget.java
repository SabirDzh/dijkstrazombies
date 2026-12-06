package dev.dijkstrazombies.bridge.async;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Per-tick nanosecond budget guard using lock-free CAS acquisitions.
 */
public final class TickBudget {
    private final long budgetNanos;
    private final AtomicLong remaining;

    public TickBudget(long budgetNanos) {
        if (budgetNanos < 0L) {
            throw new IllegalArgumentException("budgetNanos must be >= 0: " + budgetNanos);
        }
        this.budgetNanos = budgetNanos;
        this.remaining = new AtomicLong(budgetNanos);
    }

    public boolean tryAcquire(long nanos) {
        if (nanos < 0L) {
            throw new IllegalArgumentException("nanos must be >= 0: " + nanos);
        }
        if (nanos == 0L) {
            return true;
        }
        while (true) {
            long current = remaining.get();
            if (current < nanos) {
                return false;
            }
            if (remaining.compareAndSet(current, current - nanos)) {
                return true;
            }
        }
    }

    public void reset() {
        remaining.set(budgetNanos);
    }

    public long remainingNanos() {
        return remaining.get();
    }

    public long budgetNanos() {
        return budgetNanos;
    }
}
