package dev.dijkstrazombies.core.mode;

/**
 * Active navigation solver mode selected by the threshold hysteresis controller.
 */
public enum NavigationMode {
    ADMISSIBLE_A_STAR,
    REVERSE_DIJKSTRA,
    VANILLA
}
