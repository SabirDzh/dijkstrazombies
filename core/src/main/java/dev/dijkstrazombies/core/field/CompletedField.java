package dev.dijkstrazombies.core.field;

import dev.dijkstrazombies.core.world.VoxelGrid;
import java.util.Objects;

/**
 * Immutable shared potential field produced by {@link ReverseDijkstra}.
 * Encapsulates the distance buffer so consumers can read distances in O(1) without mutating it.
 */
public final class CompletedField {
    private final long fieldId;
    private final int sourcePlayerId;
    private final long worldEpoch;
    private final int dimensionId;
    private final VoxelGrid grid;
    private final float[] distField;
    private final long builtAtTick;
    private final int visitedNodes;
    private final boolean truncated;
    private final int validSourceCount;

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

    public CompletedField(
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
        this(
                fieldId,
                sourcePlayerId,
                worldEpoch,
                dimensionId,
                grid,
                Objects.requireNonNull(distField, "distField").clone(),
                builtAtTick,
                visitedNodes,
                truncated,
                validSourceCount,
                true);
    }

    private CompletedField(
            long fieldId,
            int sourcePlayerId,
            long worldEpoch,
            int dimensionId,
            VoxelGrid grid,
            float[] distField,
            long builtAtTick,
            int visitedNodes,
            boolean truncated,
            int validSourceCount,
            boolean ownershipMarker) {
        this.fieldId = fieldId;
        this.sourcePlayerId = sourcePlayerId;
        this.worldEpoch = worldEpoch;
        this.dimensionId = dimensionId;
        this.grid = Objects.requireNonNull(grid, "grid");
        Objects.requireNonNull(distField, "distField");
        if (distField.length != grid.voxelCount()) {
            throw new IllegalArgumentException(
                    "distField length " + distField.length + " != voxelCount " + grid.voxelCount());
        }
        if (validSourceCount < 0) {
            throw new IllegalArgumentException("validSourceCount must be >= 0: " + validSourceCount);
        }
        this.distField = distField;
        this.builtAtTick = builtAtTick;
        this.visitedNodes = visitedNodes;
        this.truncated = truncated;
        this.validSourceCount = validSourceCount;
    }

    /** Zero-clone internal factory used by {@link ReverseDijkstra} on freshly allocated buffers. */
    static CompletedField createOwned(
            long fieldId,
            int sourcePlayerId,
            long worldEpoch,
            int dimensionId,
            VoxelGrid grid,
            float[] ownedDistField,
            long builtAtTick,
            int visitedNodes,
            boolean truncated,
            int validSourceCount) {
        return new CompletedField(
                fieldId,
                sourcePlayerId,
                worldEpoch,
                dimensionId,
                grid,
                ownedDistField,
                builtAtTick,
                visitedNodes,
                truncated,
                validSourceCount,
                true);
    }

    public long fieldId() {
        return fieldId;
    }

    public int sourcePlayerId() {
        return sourcePlayerId;
    }

    public long worldEpoch() {
        return worldEpoch;
    }

    public int dimensionId() {
        return dimensionId;
    }

    public VoxelGrid grid() {
        return grid;
    }

    public long builtAtTick() {
        return builtAtTick;
    }

    public int visitedNodes() {
        return visitedNodes;
    }

    public boolean truncated() {
        return truncated;
    }

    public int validSourceCount() {
        return validSourceCount;
    }

    public float distanceAt(int index) {
        return distField[index];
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

    @Override
    public String toString() {
        return "CompletedField[fieldId=" + fieldId
                + ", player=" + sourcePlayerId
                + ", dim=" + dimensionId
                + ", builtAt=" + builtAtTick
                + ", visited=" + visitedNodes
                + ", truncated=" + truncated
                + ", validSources=" + validSourceCount
                + ']';
    }
}
