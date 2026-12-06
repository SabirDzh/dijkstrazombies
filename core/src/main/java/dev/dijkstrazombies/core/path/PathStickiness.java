package dev.dijkstrazombies.core.path;

/**
 * Route hysteresis preventing mobs from oscillating between nearly equivalent routes.
 */
public final class PathStickiness {
    private PathStickiness() {
    }

    /**
     * Returns {@code true} when {@code newCost} improves on {@code oldCost} by at least {@code margin}
     * (clamped to {@code [0, 0.5]}), or when replacing a non-finite old cost with a finite one.
     */
    public static boolean shouldReplace(float oldCost, float newCost, float margin) {
        if (!Float.isFinite(newCost)) {
            return false;
        }
        if (!Float.isFinite(oldCost)) {
            return true;
        }
        float clampedMargin = Math.max(0.0f, Math.min(0.5f, margin));
        return newCost <= oldCost * (1.0f - clampedMargin);
    }
}
