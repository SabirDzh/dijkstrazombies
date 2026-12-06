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
        boolean truncated,
        int validSourceCount) {

    public CompletedField(
            long fieldId,
            int sourcePlayerId,
            long worldEpoch,
            int dimensionId,
            VoxelGrid grid,
            float[] distField,
            long builtAtTick,
            int visitedNodes,
            boolean truncated) {
        this(
                fieldId,
                sourcePlayerId,
                worldEpoch,
                dimensionId,
                grid,
                distField,
                builtAtTick,
                visitedNodes,
                truncated,
                inferValidSourceCount(distField));
    }

    public boolean isUsable() {
        return !truncated && validSourceCount > 0;
    }

    public boolean isFresh(long gameTime, int expectedDimensionId, long expectedWorldEpoch, int maxAgeTicks) {
        return isUsable()
                && dimensionId == expectedDimensionId
                && worldEpoch == expectedWorldEpoch
                && gameTime >= builtAtTick
                && (gameTime - builtAtTick) <= maxAgeTicks;
    }

    private static int inferValidSourceCount(float[] distField) {
        if (distField == null) {
            return 0;
        }
        for (float d : distField) {
            if (d == 0.0f) {
                return 1;
            }
        }
        return 0;
    }
}
