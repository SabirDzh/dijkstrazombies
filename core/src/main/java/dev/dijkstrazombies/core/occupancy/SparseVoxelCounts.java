package dev.dijkstrazombies.core.occupancy;

import java.util.Arrays;
import java.util.Objects;

/**
 * Compact open-addressed primitive lookup table storing only non-zero voxel counts,
 * avoiding dense {@code int[voxelCount]} snapshot allocations in hot paths.
 */
final class SparseVoxelCounts {
    private static final int EMPTY_KEY = -1;
    static final SparseVoxelCounts EMPTY =
            new SparseVoxelCounts(new int[]{EMPTY_KEY}, new int[]{0}, 0, 0);

    private final int[] keys;
    private final int[] values;
    private final int mask;
    private final int entryCount;

    private SparseVoxelCounts(int[] keys, int[] values, int mask, int entryCount) {
        this.keys = keys;
        this.values = values;
        this.mask = mask;
        this.entryCount = entryCount;
    }

    static SparseVoxelCounts fromDense(int voxelCount, int[] counts) {
        Objects.requireNonNull(counts, "counts");
        if (counts.length != voxelCount) {
            throw new IllegalArgumentException(
                    "counts length " + counts.length + " != voxelCount " + voxelCount);
        }
        int nonZero = 0;
        for (int count : counts) {
            if (count > 0) {
                nonZero++;
            }
        }
        if (nonZero == 0) {
            return EMPTY;
        }
        int capacity = tableCapacity(nonZero);
        int mask = capacity - 1;
        int[] keys = new int[capacity];
        int[] values = new int[capacity];
        Arrays.fill(keys, EMPTY_KEY);

        for (int idx = 0; idx < counts.length; idx++) {
            int count = counts[idx];
            if (count > 0) {
                insertOrAdd(keys, values, mask, idx, count);
            }
        }
        return new SparseVoxelCounts(keys, values, mask, nonZero);
    }

    static SparseVoxelCounts fromEntries(int voxelCount, int[] indices, int[] valuesIn, int count) {
        Objects.requireNonNull(indices, "indices");
        Objects.requireNonNull(valuesIn, "values");
        if (count < 0 || count > indices.length || count > valuesIn.length) {
            throw new IllegalArgumentException("Invalid entry count: " + count);
        }
        int nonZero = 0;
        for (int i = 0; i < count; i++) {
            int idx = indices[i];
            if (idx < 0 || idx >= voxelCount) {
                throw new IllegalArgumentException("Voxel index " + idx + " out of bounds [0, " + voxelCount + ")");
            }
            if (valuesIn[i] > 0) {
                nonZero++;
            }
        }
        if (nonZero == 0) {
            return EMPTY;
        }
        int capacity = tableCapacity(nonZero);
        int mask = capacity - 1;
        int[] keys = new int[capacity];
        int[] values = new int[capacity];
        Arrays.fill(keys, EMPTY_KEY);

        int unique = 0;
        for (int i = 0; i < count; i++) {
            int val = valuesIn[i];
            if (val > 0 && insertOrAdd(keys, values, mask, indices[i], val)) {
                unique++;
            }
        }
        return new SparseVoxelCounts(keys, values, mask, unique);
    }

    int countAt(int index) {
        if (entryCount == 0 || index < 0) {
            return 0;
        }
        int slot = mix(index) & mask;
        while (true) {
            int k = keys[slot];
            if (k == index) {
                return values[slot];
            }
            if (k == EMPTY_KEY) {
                return 0;
            }
            slot = (slot + 1) & mask;
        }
    }

    int nonZeroCellCount() {
        return entryCount;
    }

    long estimatedBytes() {
        return entryCount == 0 ? 0L : (long) keys.length * (Integer.BYTES * 2L);
    }

    private static boolean insertOrAdd(int[] keys, int[] values, int mask, int key, int delta) {
        int slot = mix(key) & mask;
        while (true) {
            int existing = keys[slot];
            if (existing == EMPTY_KEY) {
                keys[slot] = key;
                values[slot] = delta;
                return true;
            }
            if (existing == key) {
                values[slot] += delta;
                return false;
            }
            slot = (slot + 1) & mask;
        }
    }

    private static int tableCapacity(int nonZero) {
        int needed = Math.max(4, nonZero * 2);
        return Integer.highestOneBit(needed - 1) << 1;
    }

    private static int mix(int x) {
        int h = x * 0x9E3779B9;
        return h ^ (h >>> 16);
    }
}
