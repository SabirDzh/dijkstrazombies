package dev.dijkstrazombies.core.path;

/**
 * Outcome metadata for a voxel path search or route extraction.
 */
public record SearchResult(boolean found, float cost, int visitedNodes, boolean truncated) {
}
