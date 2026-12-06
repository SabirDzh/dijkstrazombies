package dev.dijkstrazombies.bridge.state;

import static org.assertj.core.api.Assertions.assertThat;

import dev.dijkstrazombies.core.world.VoxelGrid;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

class GlobalOccupancyMapTest {
    @Test
    void globalOccupancyUsesBlockPosLongKeysAndSnapshotsToGrid() {
        var grid = new VoxelGrid(0, 0, 0, 4, 2);
        var map = new GlobalOccupancyMap();
        long key = BlockPos.asLong(2, 0, 2);
        map.update(10, key);
        map.update(11, key);
        assertThat(map.size()).isEqualTo(2);
        assertThat(map.count(key)).isEqualTo(2);
        var snap = map.snapshot(grid);
        assertThat(snap.countAt(grid.index(2, 0, 2))).isEqualTo(2);
        assertThat(snap.nonZeroCellCount()).isEqualTo(1);
        assertThat(snap.estimatedBytes()).isLessThan(1024L);

        long nextKey = BlockPos.asLong(3, 0, 2);
        map.update(10, nextKey);
        assertThat(map.count(key)).isEqualTo(1);
        assertThat(map.count(nextKey)).isEqualTo(1);

        map.removeEntity(11);
        assertThat(map.count(key)).isZero();
        assertThat(map.size()).isEqualTo(1);
        map.removeEntity(10);
        assertThat(map.snapshot(grid).estimatedBytes()).isZero();
    }
}
