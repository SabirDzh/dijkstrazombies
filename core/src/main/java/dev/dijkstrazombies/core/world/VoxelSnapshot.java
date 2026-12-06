package dev.dijkstrazombies.core.world;

import dev.dijkstrazombies.core.path.SearchWorkspace;
import java.util.Objects;

/**
 * Immutable primitive snapshot of voxel passability, quantized floor height,
 * bit-packed opacity, and per-type malus weights for worker-thread pathfinding.
 */
public final class VoxelSnapshot {
    private static final int SNAPSHOT_BYTES_PER_VOXEL = Byte.BYTES + Byte.BYTES;
    private static final int PER_PLAYER_FIELD_BYTES_PER_VOXEL = Float.BYTES + Float.BYTES;

    private final VoxelGrid grid;
    private final byte[] pathType;
    private final byte[] floorHeightQ;
    private final long[] opacityBits;
    private final float[] malusByPathType;
    private final long epoch;

    public VoxelSnapshot(
            VoxelGrid grid,
            byte[] pathType,
            byte[] floorHeightQ,
            long[] opacityBits,
            float[] malusByPathType,
            long epoch) {
        this.grid = Objects.requireNonNull(grid, "grid");
        Objects.requireNonNull(pathType, "pathType");
        Objects.requireNonNull(floorHeightQ, "floorHeightQ");
        Objects.requireNonNull(opacityBits, "opacityBits");
        Objects.requireNonNull(malusByPathType, "malusByPathType");

        int voxelCount = grid.voxelCount();
        int expectedOpacityWords = (voxelCount + 63) >>> 6;
        if (pathType.length != voxelCount) {
            throw new IllegalArgumentException(
                    "pathType length " + pathType.length + " != voxelCount " + voxelCount);
        }
        if (floorHeightQ.length != voxelCount) {
            throw new IllegalArgumentException(
                    "floorHeightQ length " + floorHeightQ.length + " != voxelCount " + voxelCount);
        }
        if (opacityBits.length != expectedOpacityWords) {
            throw new IllegalArgumentException(
                    "opacityBits length " + opacityBits.length + " != expected " + expectedOpacityWords);
        }
        if (malusByPathType.length != PathTypeCode.COUNT) {
            throw new IllegalArgumentException(
                    "malusByPathType length " + malusByPathType.length + " != " + PathTypeCode.COUNT);
        }

        this.pathType = pathType.clone();
        this.floorHeightQ = floorHeightQ.clone();
        this.opacityBits = opacityBits.clone();
        this.malusByPathType = malusByPathType.clone();
        this.epoch = epoch;
    }

    private VoxelSnapshot(VoxelSnapshot source) {
        this.grid = source.grid;
        this.pathType = new byte[source.pathType.length];
        this.floorHeightQ = new byte[source.floorHeightQ.length];
        this.opacityBits = new long[source.opacityBits.length];
        this.malusByPathType = new float[source.malusByPathType.length];
        System.arraycopy(source.pathType, 0, this.pathType, 0, source.pathType.length);
        System.arraycopy(source.floorHeightQ, 0, this.floorHeightQ, 0, source.floorHeightQ.length);
        System.arraycopy(source.opacityBits, 0, this.opacityBits, 0, source.opacityBits.length);
        System.arraycopy(source.malusByPathType, 0, this.malusByPathType, 0, source.malusByPathType.length);
        this.epoch = source.epoch;
    }

    public VoxelGrid grid() {
        return grid;
    }

    public long epoch() {
        return epoch;
    }

    public byte pathTypeAt(int index) {
        return pathType[index];
    }

    public byte pathTypeAt(int worldX, int worldY, int worldZ) {
        return pathType[grid.index(worldX, worldY, worldZ)];
    }

    public boolean isOpaque(int index) {
        if (index < 0 || index >= pathType.length) {
            throw new IndexOutOfBoundsException(
                    "Voxel index " + index + " out of bounds [0, " + pathType.length + ")");
        }
        return (opacityBits[index >>> 6] & (1L << (index & 63))) != 0L;
    }

    /** Returns the absolute floor Y height quantized in signed 1/16-block steps. */
    public double floorHeight(int index) {
        return grid.worldY(index) + floorHeightQ[index] / 16.0;
    }

    /** Division-free floor height lookup when {@code worldY} is already unpacked. */
    public double floorHeightAtY(int index, int worldY) {
        return worldY + floorHeightQ[index] / 16.0;
    }

    public float malus(int index) {
        int code = PathTypeCode.code(pathType[index]) & 0xFF;
        if (code >= malusByPathType.length) {
            return -1.0f;
        }
        return malusByPathType[code];
    }

    public boolean isPassable(int index) {
        return malus(index) >= 0.0f;
    }

    /** Returns an independent copy preserving the snapshot epoch. */
    public VoxelSnapshot copy() {
        return new VoxelSnapshot(this);
    }

    /** Estimates per-player retained memory (snapshot + shared distance field + gaze map). */
    public static long estimatedPerPlayerBytes(VoxelGrid grid) {
        Objects.requireNonNull(grid, "grid");
        long voxels = grid.voxelCount();
        return estimatedSnapshotBytes(grid) + (long) PER_PLAYER_FIELD_BYTES_PER_VOXEL * voxels;
    }

    /** Estimates per-worker search workspace and 4-ary heap memory for {@code grid}. */
    public static long estimatedPerWorkerBytes(VoxelGrid grid) {
        return SearchWorkspace.estimatedBytes(grid);
    }

    /** Estimates total working-set memory combining snapshot buffers and one worker workspace. */
    public static long estimatedWorkingSetBytes(VoxelGrid grid) {
        return estimatedSnapshotBytes(grid) + estimatedPerWorkerBytes(grid);
    }

    /** Estimates memory held by the snapshot itself (pathType + floorHeightQ + opacityBits). */
    public static long estimatedSnapshotBytes(VoxelGrid grid) {
        Objects.requireNonNull(grid, "grid");
        long voxels = grid.voxelCount();
        return (long) SNAPSHOT_BYTES_PER_VOXEL * voxels + opacityWordBytes(voxels);
    }

    private static long opacityWordBytes(long voxels) {
        return ((voxels + 63L) >>> 6) * Long.BYTES;
    }
}
