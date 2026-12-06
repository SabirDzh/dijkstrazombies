package dev.dijkstrazombies.core.config;

/**
 * Aggregation rule for combining gaze cone penalties across multiple players in a cluster.
 */
public enum GazeCombineMode {
    MAX,
    SUM_CAPPED
}
