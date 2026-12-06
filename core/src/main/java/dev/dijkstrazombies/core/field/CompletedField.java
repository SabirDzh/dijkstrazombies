package dev.dijkstrazombies.core.field;

import dev.dijkstrazombies.core.world.VoxelGrid;

/**
 * Immutable shared potential field produced by {@link ReverseDijkstra}.
 */
public record CompletedField(
        long fieldId,
        int sourcePlayerId,
        long worldEpoch,
        int dimensionId,
        VoxelGrid grid,
        float[] distField,
        long builtAtTick,
        int visitedNodes,
        boolean truncated) {

    public boolean isFresh(long gameTime, int expectedDimensionId, long expectedWorldEpoch, int maxAgeTicks) {
        return !truncated
                && dimensionId == expectedDimensionId
                && worldEpoch == expectedWorldEpoch
                && gameTime >= builtAtTick
                && (gameTime - builtAtTick) <= maxAgeTicks;
    }
}
