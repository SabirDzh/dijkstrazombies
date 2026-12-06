package dev.dijkstrazombies.bridge.world;

/**
 * Main-thread sampler abstraction feeding {@link IncrementalVoxelCache}.
 */
public interface BlockSampler {
    byte pathType(int x, int y, int z);

    byte floorHeightQ(int x, int y, int z);

    boolean opaque(int x, int y, int z);

    float malus(byte pathTypeCode);
}
