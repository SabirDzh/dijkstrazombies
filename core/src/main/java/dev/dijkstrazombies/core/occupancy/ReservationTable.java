package dev.dijkstrazombies.core.occupancy;

import dev.dijkstrazombies.core.world.VoxelGrid;
import java.util.Arrays;
import java.util.Objects;

/**
 * Mutable short-horizon cell reservation counter used to disperse mobs across routes.
 */
public final class ReservationTable {
    private final VoxelGrid grid;
    private final int[] counts;

    public ReservationTable(VoxelGrid grid) {
        this.grid = Objects.requireNonNull(grid, "grid");
        this.counts = new int[grid.voxelCount()];
    }

    public VoxelGrid grid() {
        return grid;
    }

    public void reserve(int[] cells, int count) {
        validateSpan(cells, count);
        for (int i = 0; i < count; i++) {
            int idx = cells[i];
            if (idx >= 0 && idx < counts.length) {
                counts[idx]++;
            }
        }
    }

    public void release(int[] cells, int count) {
        validateSpan(cells, count);
        for (int i = 0; i < count; i++) {
            int idx = cells[i];
            if (idx >= 0 && idx < counts.length && counts[idx] > 0) {
                counts[idx]--;
            }
        }
    }

    public int countAt(int index) {
        return counts[index];
    }

    public void clear() {
        Arrays.fill(counts, 0);
    }

    public ReservationSnapshot snapshot() {
        return new ReservationSnapshot(grid, counts);
    }

    private static void validateSpan(int[] cells, int count) {
        Objects.requireNonNull(cells, "cells");
        if (count < 0 || count > cells.length) {
            throw new IllegalArgumentException("count " + count + " out of bounds [0, " + cells.length + "]");
        }
    }
}
