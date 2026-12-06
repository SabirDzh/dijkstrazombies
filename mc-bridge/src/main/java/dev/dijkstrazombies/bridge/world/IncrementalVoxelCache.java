package dev.dijkstrazombies.bridge.world;

import dev.dijkstrazombies.core.world.PathTypeCode;
import dev.dijkstrazombies.core.world.VoxelGrid;
import dev.dijkstrazombies.core.world.VoxelSnapshot;
import java.util.Arrays;
import java.util.Objects;

/**
 * Sliding-window incremental voxel cache that shifts overlapping rows via {@code System.arraycopy},
 * bounds main-thread sampling by a nanosecond budget, preserves partial initialization overlaps
 * and dirty block invalidations across {@link #shiftTo(int, int, int)}, and publishes only
 * complete snapshots.
 */
public final class IncrementalVoxelCache {
    private static final long DEFAULT_BUDGET_NANOS = 250_000L;

    private final BlockSampler sampler;
    private final int radiusXZ;
    private final int radiusY;
    private final int sideXZ;
    private final int sideY;
    private final int totalRows;

    private VoxelGrid targetGrid;
    private byte[] workPathType;
    private byte[] workFloorQ;
    private long[] workOpacity;
    private long[] workSampledBits;
    private byte[] scratchPathType;
    private byte[] scratchFloorQ;
    private long[] scratchOpacity;
    private long[] scratchSampledBits;
    private final float[] malusTable = new float[PathTypeCode.COUNT];

    private int nextRowIndex;

    private int[] dirtyIndices = new int[64];
    private int[] dirtyScratchX = new int[64];
    private int[] dirtyScratchY = new int[64];
    private int[] dirtyScratchZ = new int[64];
    private int dirtyCount;
    private int dirtyHead;

    private long budgetNanos = DEFAULT_BUDGET_NANOS;
    private long epoch;
    private boolean initialized;
    private boolean complete;
    private VoxelSnapshot published;

    public IncrementalVoxelCache(BlockSampler sampler, VoxelGrid initialGrid) {
        this.sampler = Objects.requireNonNull(sampler, "sampler");
        this.targetGrid = Objects.requireNonNull(initialGrid, "initialGrid");
        this.radiusXZ = initialGrid.radiusXZ();
        this.radiusY = initialGrid.radiusY();
        this.sideXZ = initialGrid.sideXZ();
        this.sideY = initialGrid.sideY();
        this.totalRows = sideY * sideXZ;

        int voxelCount = initialGrid.voxelCount();
        int bitWords = (voxelCount + 63) >>> 6;
        this.workPathType = new byte[voxelCount];
        this.workFloorQ = new byte[voxelCount];
        this.workOpacity = new long[bitWords];
        this.workSampledBits = new long[bitWords];
        this.scratchPathType = new byte[voxelCount];
        this.scratchFloorQ = new byte[voxelCount];
        this.scratchOpacity = new long[bitWords];
        this.scratchSampledBits = new long[bitWords];
    }

    public VoxelGrid grid() {
        return targetGrid;
    }

    public boolean isComplete() {
        return complete && dirtyHead >= dirtyCount;
    }

    public long estimatedBytes() {
        return 2L * VoxelSnapshot.estimatedSnapshotBytes(targetGrid);
    }

    public void setBudgetNanos(long budgetNanos) {
        this.budgetNanos = Math.max(1L, budgetNanos);
    }

    public void setBudgetNanosForTest(long budgetNanos) {
        setBudgetNanos(budgetNanos);
    }

    /** Returns an immutable snapshot copy when complete, or {@code null} while incomplete. */
    public VoxelSnapshot snapshot() {
        if (!isComplete() || published == null) {
            return null;
        }
        return published.copy();
    }

    public void shiftTo(int centerX, int centerY, int centerZ) {
        if (!initialized) {
            startFullRebuild(centerX, centerY, centerZ);
            advanceWork();
            return;
        }
        if (centerX == targetGrid.originX()
                && centerY == targetGrid.originY()
                && centerZ == targetGrid.originZ()) {
            if (!isComplete()) {
                advanceWork();
            }
            return;
        }

        int dx = centerX - targetGrid.originX();
        int dy = centerY - targetGrid.originY();
        int dz = centerZ - targetGrid.originZ();
        if (Math.abs(dx) >= sideXZ || Math.abs(dy) >= sideY || Math.abs(dz) >= sideXZ) {
            startFullRebuild(centerX, centerY, centerZ);
            advanceWork();
            return;
        }

        applyIncrementalShift(centerX, centerY, centerZ, dx, dy, dz);
        advanceWork();
    }

    public void invalidate(int x, int y, int z) {
        if (!initialized || !targetGrid.contains(x, y, z)) {
            return;
        }
        int idx = targetGrid.index(x, y, z);
        clearSampledBit(idx);
        queueDirtyIndex(idx);
    }

    public void tick() {
        if (dirtyHead < dirtyCount || (initialized && !complete)) {
            advanceWork();
        }
    }

    public void invalidateAll() {
        this.initialized = false;
        this.complete = false;
        this.published = null;
        this.dirtyCount = 0;
        this.dirtyHead = 0;
        this.nextRowIndex = 0;
        Arrays.fill(this.workSampledBits, 0L);
    }

    private void startFullRebuild(int centerX, int centerY, int centerZ) {
        this.targetGrid = new VoxelGrid(centerX, centerY, centerZ, radiusXZ, radiusY);
        Arrays.fill(workOpacity, 0L);
        Arrays.fill(workSampledBits, 0L);
        this.initialized = true;
        this.nextRowIndex = 0;
        this.dirtyCount = 0;
        this.dirtyHead = 0;
        this.complete = false;
        this.published = null;
    }

    private void applyIncrementalShift(int centerX, int centerY, int centerZ, int dx, int dy, int dz) {
        VoxelGrid previousGrid = this.targetGrid;
        int pendingCount = Math.max(0, dirtyCount - dirtyHead);
        if (pendingCount > 0 && dirtyScratchX.length < pendingCount) {
            int nextLen = Math.max(dirtyScratchX.length << 1, pendingCount);
            dirtyScratchX = new int[nextLen];
            dirtyScratchY = new int[nextLen];
            dirtyScratchZ = new int[nextLen];
        }
        for (int i = 0; i < pendingCount; i++) {
            int oldIdx = dirtyIndices[dirtyHead + i];
            dirtyScratchX[i] = previousGrid.worldX(oldIdx);
            dirtyScratchY[i] = previousGrid.worldY(oldIdx);
            dirtyScratchZ[i] = previousGrid.worldZ(oldIdx);
        }

        this.targetGrid = new VoxelGrid(centerX, centerY, centerZ, radiusXZ, radiusY);
        Arrays.fill(scratchOpacity, 0L);
        Arrays.fill(scratchSampledBits, 0L);

        int minLx = Math.max(0, -dx);
        int maxLx = Math.min(sideXZ, sideXZ - dx);
        int minLy = Math.max(0, -dy);
        int maxLy = Math.min(sideY, sideY - dy);
        int minLz = Math.max(0, -dz);
        int maxLz = Math.min(sideXZ, sideXZ - dz);
        int copyLen = maxLx - minLx;

        if (copyLen > 0) {
            for (int newLy = minLy; newLy < maxLy; newLy++) {
                int oldLy = newLy + dy;
                for (int newLz = minLz; newLz < maxLz; newLz++) {
                    int oldLz = newLz + dz;
                    int oldRowBase = ((oldLy * sideXZ) + oldLz) * sideXZ + (minLx + dx);
                    int newRowBase = ((newLy * sideXZ) + newLz) * sideXZ + minLx;
                    System.arraycopy(workPathType, oldRowBase, scratchPathType, newRowBase, copyLen);
                    System.arraycopy(workFloorQ, oldRowBase, scratchFloorQ, newRowBase, copyLen);
                    for (int k = 0; k < copyLen; k++) {
                        int oldIdx = oldRowBase + k;
                        int oldWord = oldIdx >>> 6;
                        long oldMask = 1L << (oldIdx & 63);
                        int newIdx = newRowBase + k;
                        int newWord = newIdx >>> 6;
                        long newMask = 1L << (newIdx & 63);
                        if ((workSampledBits[oldWord] & oldMask) != 0L) {
                            scratchSampledBits[newWord] |= newMask;
                            if ((workOpacity[oldWord] & oldMask) != 0L) {
                                scratchOpacity[newWord] |= newMask;
                            }
                        }
                    }
                }
            }
        }

        byte[] tmpPt = workPathType;
        workPathType = scratchPathType;
        scratchPathType = tmpPt;

        byte[] tmpFq = workFloorQ;
        workFloorQ = scratchFloorQ;
        scratchFloorQ = tmpFq;

        long[] tmpOp = workOpacity;
        workOpacity = scratchOpacity;
        scratchOpacity = tmpOp;

        long[] tmpSb = workSampledBits;
        workSampledBits = scratchSampledBits;
        scratchSampledBits = tmpSb;

        this.nextRowIndex = 0;
        this.dirtyCount = 0;
        this.dirtyHead = 0;
        this.complete = false;
        this.published = null;

        for (int i = 0; i < pendingCount; i++) {
            int wx = dirtyScratchX[i];
            int wy = dirtyScratchY[i];
            int wz = dirtyScratchZ[i];
            if (targetGrid.contains(wx, wy, wz)) {
                int newIdx = targetGrid.index(wx, wy, wz);
                clearSampledBit(newIdx);
                queueDirtyIndex(newIdx);
            }
        }
    }

    private void queueDirtyIndex(int idx) {
        for (int i = dirtyHead; i < dirtyCount; i++) {
            if (dirtyIndices[i] == idx) {
                return;
            }
        }
        if (dirtyCount == dirtyIndices.length) {
            dirtyIndices = Arrays.copyOf(dirtyIndices, dirtyIndices.length << 1);
        }
        dirtyIndices[dirtyCount++] = idx;
    }

    private void clearSampledBit(int index) {
        workSampledBits[index >>> 6] &= ~(1L << (index & 63));
    }

    private boolean isSampled(int index) {
        return (workSampledBits[index >>> 6] & (1L << (index & 63))) != 0L;
    }

    private void advanceWork() {
        long deadline = System.nanoTime() + budgetNanos;
        int minWorldX = targetGrid.originX() - radiusXZ;
        int minWorldY = targetGrid.originY() - radiusY;
        int minWorldZ = targetGrid.originZ() - radiusXZ;

        while (nextRowIndex < totalRows) {
            int ly = nextRowIndex / sideXZ;
            int lz = nextRowIndex % sideXZ;
            int wy = minWorldY + ly;
            int wz = minWorldZ + lz;
            int rowOffset = nextRowIndex * sideXZ;

            for (int lx = 0; lx < sideXZ; lx++) {
                int idx = rowOffset + lx;
                if (!isSampled(idx)) {
                    sampleVoxel(idx, minWorldX + lx, wy, wz);
                }
            }

            nextRowIndex++;
            if (nextRowIndex < totalRows && System.nanoTime() >= deadline) {
                return;
            }
        }

        while (dirtyHead < dirtyCount) {
            int idx = dirtyIndices[dirtyHead++];
            if (!isSampled(idx)) {
                sampleVoxel(idx, targetGrid.worldX(idx), targetGrid.worldY(idx), targetGrid.worldZ(idx));
            }
            if (dirtyHead < dirtyCount && System.nanoTime() >= deadline) {
                complete = false;
                published = null;
                return;
            }
        }

        dirtyHead = 0;
        dirtyCount = 0;
        for (int code = 0; code < PathTypeCode.COUNT; code++) {
            malusTable[code] = sampler.malus((byte) code);
        }
        complete = true;
        epoch++;
        published = new VoxelSnapshot(targetGrid, workPathType, workFloorQ, workOpacity, malusTable, epoch);
    }

    private void sampleVoxel(int index, int wx, int wy, int wz) {
        workPathType[index] = sampler.pathType(wx, wy, wz);
        workFloorQ[index] = sampler.floorHeightQ(wx, wy, wz);
        int word = index >>> 6;
        long bit = 1L << (index & 63);
        if (sampler.opaque(wx, wy, wz)) {
            workOpacity[word] |= bit;
        } else {
            workOpacity[word] &= ~bit;
        }
        workSampledBits[word] |= bit;
    }
}
