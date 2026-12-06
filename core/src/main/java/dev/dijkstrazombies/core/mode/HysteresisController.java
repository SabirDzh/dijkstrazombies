package dev.dijkstrazombies.core.mode;

import dev.dijkstrazombies.core.config.ConfigSnapshot;
import java.util.Objects;

/**
 * Schmitt-trigger state machine switching between individual A* and shared Reverse Dijkstra
 * with cooldown hysteresis to avoid oscillation near the threshold.
 */
public final class HysteresisController {
    private NavigationMode mode = NavigationMode.ADMISSIBLE_A_STAR;
    private long enteredFieldAtTick = -1L;
    private long lastTransitionTick = -1L;

    public NavigationMode update(int activeMobs, long gameTime, ConfigSnapshot.Threshold threshold) {
        Objects.requireNonNull(threshold, "threshold");
        int activation = threshold.dijkstraActivationThreshold();
        int deactivation = Math.min(threshold.dijkstraDeactivationThreshold(), activation);
        int cooldown = Math.max(0, threshold.hysteresisCooldownTicks());

        if (mode == NavigationMode.ADMISSIBLE_A_STAR) {
            boolean shouldEnter = (activation == 0 && activeMobs >= 0) || activeMobs > activation;
            if (shouldEnter) {
                mode = NavigationMode.REVERSE_DIJKSTRA;
                enteredFieldAtTick = gameTime;
                lastTransitionTick = gameTime;
            }
        } else if (mode == NavigationMode.REVERSE_DIJKSTRA) {
            boolean shouldExit = activation > 0
                    && activeMobs <= deactivation
                    && (gameTime - enteredFieldAtTick) >= cooldown;
            if (shouldExit) {
                mode = NavigationMode.ADMISSIBLE_A_STAR;
                lastTransitionTick = gameTime;
            }
        }
        return mode;
    }

    public NavigationMode mode() {
        return mode;
    }

    public long lastTransitionTick() {
        return lastTransitionTick;
    }

    public void reset() {
        this.mode = NavigationMode.ADMISSIBLE_A_STAR;
        this.enteredFieldAtTick = -1L;
        this.lastTransitionTick = -1L;
    }
}
