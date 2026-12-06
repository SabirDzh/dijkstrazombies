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
    private int activeCellCount;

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
                if (counts[idx]++ == 0) {
                    activeCellCount++;
                }
            }
        }
    }

    public void release(int[] cells, int count) {
        validateSpan(cells, count);
        for (int i = 0; i < count; i++) {
            int idx = cells[i];
            if (idx >= 0 && idx < counts.length && counts[idx] > 0) {
                if (--counts[idx] == 0) {
                    activeCellCount--;
                }
            }
        }
    }

    public int countAt(int index) {
        return counts[index];
    }

    public void clear() {
        if (activeCellCount > 0) {
            Arrays.fill(counts, 0);
            activeCellCount = 0;
        }
    }

    public ReservationSnapshot snapshot() {
        if (activeCellCount == 0) {
            return ReservationSnapshot.empty(grid);
        }
        return new ReservationSnapshot(grid, counts);
    }

    private static void validateSpan(int[] cells, int count) {
        Objects.requireNonNull(cells, "cells");
        if (count < 0 || count > cells.length) {
            throw new IllegalArgumentException("count " + count + " out of bounds [0, " + cells.length + "]");
        }
    }
}
