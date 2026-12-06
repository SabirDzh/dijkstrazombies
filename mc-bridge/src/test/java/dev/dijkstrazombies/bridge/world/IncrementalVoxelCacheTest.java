package dev.dijkstrazombies.bridge.world;

import static org.assertj.core.api.Assertions.assertThat;

import dev.dijkstrazombies.core.world.VoxelGrid;
import org.junit.jupiter.api.Test;

class IncrementalVoxelCacheTest {
    @Test
    void shiftPreservesOverlapAndFillsNewBorder() {
        var sampler = new FakeSampler(64, 32, 64);
        var grid = new VoxelGrid(0, 0, 0, 4, 2);
        var cache = new IncrementalVoxelCache(sampler, grid);
        cache.setBudgetNanosForTest(1_000_000_000L);

        cache.shiftTo(0, 0, 0);
        assertThat(cache.isComplete()).isTrue();
        int fullSamples = sampler.sampleCount();
        assertThat(fullSamples).isEqualTo(grid.voxelCount());

        sampler.resetSampleCount();
        cache.shiftTo(1, 0, 0);
        assertThat(cache.isComplete()).isTrue();
        // Only the new east border slice (1 * 5 * 9 = 45 voxels) should be sampled.
        assertThat(sampler.sampleCount()).isEqualTo(grid.sideY() * grid.sideXZ());

        var snap = cache.snapshot();
        assertThat(snap).isNotNull();
        assertThat(snap.grid().originX()).isEqualTo(1);
        assertThat(snap.pathTypeAt(0, 0, 0)).isEqualTo(sampler.pathType(0, 0, 0));
        assertThat(snap.pathTypeAt(1, 0, 0)).isEqualTo(sampler.pathType(1, 0, 0));
        assertThat(snap.pathTypeAt(5, 0, 0)).isEqualTo(sampler.pathType(5, 0, 0));
        assertThat(snap.isOpaque(snap.grid().index(2, 1, 2))).isEqualTo(sampler.opaque(2, 1, 2));
        assertThat(cache.estimatedBytes()).isGreaterThan(0L);
    }

    @Test
    void budgetDefersRemainderButNeverPublishesPartialSnapshot() {
        var sampler = new SlowSampler();
        var cache = new IncrementalVoxelCache(sampler, new VoxelGrid(0, 0, 0, 8, 3));
        cache.setBudgetNanosForTest(1_000L);
        cache.shiftTo(8, 0, 8);
        assertThat(cache.isComplete()).isFalse();
        assertThat(cache.snapshot()).isNull();

        cache.setBudgetNanosForTest(10_000_000_000L);
        cache.shiftTo(8, 0, 8);
        assertThat(cache.isComplete()).isTrue();
        assertThat(cache.snapshot()).isNotNull();
    }

    @Test
    void invalidationResamplesTargetVoxelOnNextTickAndBumpsEpoch() {
        var grid = new VoxelGrid(0, 0, 0, 2, 1);
        final byte[] dynamicType = {1};
        BlockSampler dynamicSampler = new BlockSampler() {
            @Override
            public byte pathType(int x, int y, int z) {
                return (x == 1 && y == 0 && z == 1) ? dynamicType[0] : (byte) 1;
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
                return pathTypeCode == 0 ? -1.0f : 0.0f;
            }
        };

        var cache = new IncrementalVoxelCache(dynamicSampler, grid);
        cache.setBudgetNanosForTest(1_000_000_000L);
        cache.shiftTo(0, 0, 0);
        long firstEpoch = cache.snapshot().epoch();
        assertThat(cache.snapshot().pathTypeAt(1, 0, 1)).isEqualTo((byte) 1);

        dynamicType[0] = 0; // becomes BLOCKED
        cache.invalidate(1, 0, 1);
        cache.tick();
        assertThat(cache.isComplete()).isTrue();
        assertThat(cache.snapshot().epoch()).isGreaterThan(firstEpoch);
        assertThat(cache.snapshot().pathTypeAt(1, 0, 1)).isEqualTo((byte) 0);
    }

    @Test
    void partialInitializationResumesAndPreservesOverlapAcrossShift() {
        var sampler = new SlowSampler();
        var grid = new VoxelGrid(0, 0, 0, 3, 1); // sideXZ=7, sideY=3, 21 rows, 147 voxels
        var cache = new IncrementalVoxelCache(sampler, grid);
        cache.setBudgetNanosForTest(1L); // forces 1 row per call

        for (int t = 0; t < 4; t++) {
            cache.shiftTo(0, 0, 0);
            assertThat(cache.isComplete()).isFalse();
        }
        int partialSamples = sampler.sampleCount();
        assertThat(partialSamples).isEqualTo(4 * grid.sideXZ());

        // Shift East by 1 before initialization completed; finish with generous budget.
        cache.setBudgetNanosForTest(10_000_000_000L);
        cache.shiftTo(1, 0, 0);
        assertThat(cache.isComplete()).isTrue();
        assertThat(cache.snapshot()).isNotNull();
        // Overlap rows already sampled at (0,0,0) were preserved instead of restarting from scratch.
        assertThat(sampler.sampleCount()).isLessThan(partialSamples + grid.voxelCount());
    }

    @Test
    void shiftPreservesPendingDirtyInvalidationsWithinOverlap() {
        var grid = new VoxelGrid(0, 0, 0, 3, 1);
        final byte[] dynamicType = {1};
        BlockSampler dynamicSampler = new BlockSampler() {
            @Override
            public byte pathType(int x, int y, int z) {
                return (x == 1 && y == 0 && z == 1) ? dynamicType[0] : (byte) 1;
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
                return pathTypeCode == 0 ? -1.0f : 0.0f;
            }
        };

        var cache = new IncrementalVoxelCache(dynamicSampler, grid);
        cache.setBudgetNanosForTest(1_000_000_000L);
        cache.shiftTo(0, 0, 0);
        assertThat(cache.snapshot().pathTypeAt(1, 0, 1)).isEqualTo((byte) 1);

        // Mutate and invalidate (1,0,1), then immediately shift East before tick() drains dirtyIndices.
        dynamicType[0] = 0;
        cache.invalidate(1, 0, 1);
        cache.shiftTo(1, 0, 0);
        assertThat(cache.isComplete()).isTrue();
        assertThat(cache.snapshot().pathTypeAt(1, 0, 1)).isZero();
    }
}
