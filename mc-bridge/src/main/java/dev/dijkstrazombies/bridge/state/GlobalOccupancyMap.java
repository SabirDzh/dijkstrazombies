package dev.dijkstrazombies.bridge.state;

import dev.dijkstrazombies.core.occupancy.OccupancySnapshot;
import dev.dijkstrazombies.core.world.VoxelGrid;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntMaps;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.Objects;
import net.minecraft.core.BlockPos;

/**
 * Per-dimension main-thread occupancy tracker keyed by packed {@link BlockPos#asLong}.
 * Produces immutable grid-aligned {@link OccupancySnapshot} copies for worker threads.
 */
public final class GlobalOccupancyMap {
    private static final long ABSENT_CELL = Long.MIN_VALUE;

    private final Long2IntOpenHashMap cellCounts = new Long2IntOpenHashMap();
    private final Int2LongOpenHashMap entityToCell = new Int2LongOpenHashMap();

    public GlobalOccupancyMap() {
        this.cellCounts.defaultReturnValue(0);
        this.entityToCell.defaultReturnValue(ABSENT_CELL);
    }

    public void update(int entityId, long cellKey) {
        long previous = entityToCell.put(entityId, cellKey);
        if (previous == cellKey) {
            return;
        }
        if (previous != ABSENT_CELL) {
            decrementCell(previous);
        }
        cellCounts.addTo(cellKey, 1);
    }

    public void removeEntity(int entityId) {
        long previous = entityToCell.remove(entityId);
        if (previous != ABSENT_CELL) {
            decrementCell(previous);
        }
    }

    public int count(long cellKey) {
        return cellCounts.get(cellKey);
    }

    public OccupancySnapshot snapshot(VoxelGrid grid) {
        Objects.requireNonNull(grid, "grid");
        int n = cellCounts.size();
        if (n == 0) {
            return OccupancySnapshot.empty(grid);
        }
        int[] indices = new int[n];
        int[] counts = new int[n];
        int out = 0;
        ObjectIterator<Long2IntMap.Entry> it = Long2IntMaps.fastIterator(cellCounts);
        while (it.hasNext()) {
            Long2IntMap.Entry entry = it.next();
            int count = entry.getIntValue();
            if (count <= 0) {
                continue;
            }
            long key = entry.getLongKey();
            int x = BlockPos.getX(key);
            int y = BlockPos.getY(key);
            int z = BlockPos.getZ(key);
            if (grid.contains(x, y, z)) {
                indices[out] = grid.index(x, y, z);
                counts[out] = count;
                out++;
            }
        }
        return OccupancySnapshot.fromSparse(grid, indices, counts, out);
    }

    public void clear() {
        cellCounts.clear();
        entityToCell.clear();
    }

    public int size() {
        return entityToCell.size();
    }

    private void decrementCell(long cellKey) {
        int remaining = cellCounts.addTo(cellKey, -1) - 1;
        if (remaining <= 0) {
            cellCounts.remove(cellKey);
        }
    }
}
