package dev.dijkstrazombies.bridge.world;

import dev.dijkstrazombies.core.world.VoxelSnapshot;
import net.minecraft.world.entity.Mob;

/**
 * Main-thread adapter providing immutable {@link VoxelSnapshot} instances around players/clusters.
 */
public interface VoxelWorldView {
    VoxelSnapshot snapshotFor(Mob representative, int playerId, int centerX, int centerY, int centerZ);

    void invalidateBlock(int x, int y, int z);

    void tick(long gameTime);

    void invalidateAll();
}
