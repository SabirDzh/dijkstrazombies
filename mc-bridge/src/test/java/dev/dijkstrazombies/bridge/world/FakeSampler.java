package dev.dijkstrazombies.bridge.world;

import dev.dijkstrazombies.core.world.PathTypeCode;

/**
 * Deterministic {@link BlockSampler} recording sample invocations to verify incremental overlap reuse.
 */
public final class FakeSampler implements BlockSampler {
    private final int sx;
    private final int sy;
    private final int sz;
    private int sampleCount;

    public FakeSampler(int sx, int sy, int sz) {
        this.sx = sx;
        this.sy = sy;
        this.sz = sz;
    }

    public int sampleCount() {
        return sampleCount;
    }

    public void resetSampleCount() {
        this.sampleCount = 0;
    }

    @Override
    public byte pathType(int x, int y, int z) {
        sampleCount++;
        if (x < -sx || x >= sx || y < -sy || y >= sy || z < -sz || z >= sz) {
            return PathTypeCode.BLOCKED;
        }
        return (byte) ((Math.abs(x) * 31 + Math.abs(z) + 1) & 0x7F);
    }

    @Override
    public byte floorHeightQ(int x, int y, int z) {
        return (byte) ((x + z) & 0x0F);
    }

    @Override
    public boolean opaque(int x, int y, int z) {
        return ((x + y + z) & 1) == 0;
    }

    @Override
    public float malus(byte pathTypeCode) {
        return pathTypeCode == PathTypeCode.BLOCKED ? -1.0f : 0.0f;
    }
}
