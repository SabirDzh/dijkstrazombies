package dev.dijkstrazombies.core.config;

/**
 * Pathfinding strategy used when active zombie count is at or below the Dijkstra threshold.
 */
public enum FallbackAlgorithm {
    ADMISSIBLE_A_STAR,
    WEIGHTED_A_STAR,
    VANILLA
}
