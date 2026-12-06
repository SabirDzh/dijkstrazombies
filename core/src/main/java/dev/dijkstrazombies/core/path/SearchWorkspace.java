package dev.dijkstrazombies.core.path;

import dev.dijkstrazombies.core.queue.Int4aryHeap;
import dev.dijkstrazombies.core.world.VoxelGrid;
import java.util.Arrays;
import java.util.Objects;

/**
 * Pre-allocated primitive search state reused across A* and Reverse Dijkstra runs
 * with O(1) generation-stamped resets.
 */
public final class SearchWorkspace {
    public static final int BYTES_PER_VOXEL =
            Float.BYTES + Integer.BYTES + Byte.BYTES + Integer.BYTES + Int4aryHeap.BYTES_PER_CAPACITY;

    public final float[] dist;
    public final int[] parent;
    public final byte[] parentDir;
    public final int[] visitStamp;
    public final Int4aryHeap heap;

    private final int capacity;
    private int generation;

    public SearchWorkspace(VoxelGrid grid) {
        this(Objects.requireNonNull(grid, "grid").voxelCount());
    }

    public SearchWorkspace(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be positive: " + capacity);
        }
        this.capacity = capacity;
        this.dist = new float[capacity];
        this.parent = new int[capacity];
        this.parentDir = new byte[capacity];
        this.visitStamp = new int[capacity];
        this.heap = new Int4aryHeap(capacity);
        this.generation = 0;
    }

    public int capacity() {
        return capacity;
    }

    /** Estimated heap memory in bytes held by a worker's search workspace and 4-ary heap. */
    public static long estimatedBytes(VoxelGrid grid) {
        Objects.requireNonNull(grid, "grid");
        return (long) BYTES_PER_VOXEL * grid.voxelCount();
    }

    public int currentGeneration() {
        return generation;
    }

    /** Advances the generation stamp in O(1) (resetting stamps only on int overflow) and clears the heap. */
    public int nextGeneration() {
        if (generation == Integer.MAX_VALUE) {
            Arrays.fill(visitStamp, 0);
            generation = 1;
        } else {
            generation++;
        }
        heap.clear(generation);
        return generation;
    }
}
