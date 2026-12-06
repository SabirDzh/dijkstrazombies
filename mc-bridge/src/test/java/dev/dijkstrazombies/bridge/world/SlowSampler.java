package dev.dijkstrazombies.bridge.world;

import dev.dijkstrazombies.core.world.PathTypeCode;

/**
 * Intentionally slow {@link BlockSampler} used to verify per-tick budget deferral.
 */
public final class SlowSampler implements BlockSampler {
    private int sampleCount;

    public int sampleCount() {
        return sampleCount;
    }

    @Override
    public byte pathType(int x, int y, int z) {
        sampleCount++;
        try {
            Thread.sleep(1L);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
        return PathTypeCode.OPEN;
    }

    @Override
    public byte floorHeightQ(int x, int y, int z) {
        return 0;
    }

    @Override
    public boolean opaque(int x, int y, int z) {
        return false;
    }

    @Override
    public float malus(byte pathTypeCode) {
        return pathTypeCode == PathTypeCode.BLOCKED ? -1.0f : 0.0f;
    }
}
