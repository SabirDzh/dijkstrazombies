package dev.dijkstrazombies.core.testutil;

import dev.dijkstrazombies.core.world.PathTypeCode;
import dev.dijkstrazombies.core.world.VoxelGrid;
import dev.dijkstrazombies.core.world.VoxelSnapshot;
import java.util.Arrays;
import java.util.Random;

/**
 * Deterministic voxel snapshot builders for core algorithm tests.
 */
public final class TestWorlds {
    private TestWorlds() {
    }

    public static VoxelGrid gridFor(int sx, int sy, int sz) {
        int radiusXZ = Math.max(1, Math.max(sx, sz) / 2);
        int radiusY = Math.max(1, sy / 2);
        return new VoxelGrid(radiusXZ, radiusY, radiusXZ, radiusXZ, radiusY);
    }

    public static VoxelSnapshot flat(int sx, int sy, int sz) {
        return createBuilder(sx, sy, sz).build(1L);
    }

    public static VoxelSnapshot flatWithWall(int sx, int sy, int sz, int wx, int wy, int wz) {
        var builder = createBuilder(sx, sy, sz);
        builder.setBlocked(wx, wy, wz, true);
        if (wy + 1 < sy) {
            builder.setPathType(wx, wy + 1, wz, PathTypeCode.WALKABLE);
        }
        return builder.build(1L);
    }

    public static VoxelSnapshot flatWithOpaqueWall(int sx, int sy, int sz, int wx, int wy, int wz) {
        var builder = createBuilder(sx, sy, sz);
        for (int y = 0; y < sy; y++) {
            builder.setBlocked(wx, y, wz, true);
        }
        return builder.build(1L);
    }

    public static VoxelSnapshot flatWithTransparentWall(int sx, int sy, int sz, int wx, int wy, int wz) {
        var builder = createBuilder(sx, sy, sz);
        for (int y = 0; y < sy; y++) {
            builder.setBlocked(wx, y, wz, false);
        }
        return builder.build(1L);
    }

    public static VoxelSnapshot flatWithHazard(int sx, int sy, int sz, int hx, int hy, int hz) {
        var builder = createBuilder(sx, sy, sz);
        builder.setPathType(hx, hy, hz, PathTypeCode.withHazard(PathTypeCode.WALKABLE));
        return builder.build(1L);
    }

    public static VoxelSnapshot random3d(long seed, int sx, int sy, int sz) {
        var builder = createBuilder(sx, sy, sz);
        var rng = new Random(seed);
        boolean[] blocked = new boolean[sx * sy * sz];
        for (int y = 0; y < sy; y++) {
            for (int z = 0; z < sz; z++) {
                for (int x = 0; x < sx; x++) {
                    if ((x == 0 && y == 0 && z == 0) || (x == sx - 1 && y == 0 && z == sz - 1)) {
                        continue;
                    }
                    double roll = rng.nextDouble();
                    if (roll < 0.22) {
                        builder.setBlocked(x, y, z, true);
                        blocked[(y * sz + z) * sx + x] = true;
                    }
                }
            }
        }
        for (int y = 0; y < sy; y++) {
            for (int z = 0; z < sz; z++) {
                for (int x = 0; x < sx; x++) {
                    int key = (y * sz + z) * sx + x;
                    if (blocked[key]) {
                        continue;
                    }
                    boolean hasFloor = y == 0 || blocked[((y - 1) * sz + z) * sx + x];
                    if (hasFloor) {
                        if (rng.nextDouble() < 0.08 && !(x == 0 && y == 0 && z == 0)
                                && !(x == sx - 1 && y == 0 && z == sz - 1)) {
                            builder.setPathType(x, y, z, PathTypeCode.DANGER_OTHER);
                        } else {
                            builder.setPathType(x, y, z, PathTypeCode.WALKABLE);
                        }
                    } else {
                        builder.setPathType(x, y, z, PathTypeCode.OPEN);
                    }
                }
            }
        }
        return builder.build(seed);
    }

    public static VoxelSnapshot balcony(int sx, int sy, int sz) {
        var builder = createBuilder(sx, sy, sz);
        int edgeX = sx / 2;
        for (int z = 0; z < sz; z++) {
            for (int x = 0; x < sx; x++) {
                for (int y = 0; y < 3 && y < sy; y++) {
                    builder.setBlocked(x, y, z, true);
                }
                if (x <= edgeX) {
                    if (3 < sy) {
                        builder.setBlocked(x, 3, z, true);
                    }
                    if (4 < sy) {
                        builder.setBlocked(x, 4, z, true);
                    }
                    if (5 < sy) {
                        builder.setPathType(x, 5, z, PathTypeCode.WALKABLE);
                    }
                } else if (3 < sy) {
                    builder.setPathType(x, 3, z, PathTypeCode.WALKABLE);
                }
            }
        }
        return builder.build(1L);
    }

    private static Builder createBuilder(int sx, int sy, int sz) {
        return new Builder(gridFor(sx, sy, sz), sx, sy, sz);
    }

    private static final class Builder {
        private final VoxelGrid grid;
        private final byte[] pathTypes;
        private final byte[] floorQ;
        private final long[] opacity;

        private Builder(VoxelGrid grid, int sx, int sy, int sz) {
            this.grid = grid;
            int count = grid.voxelCount();
            this.pathTypes = new byte[count];
            this.floorQ = new byte[count];
            this.opacity = new long[(count + 63) >>> 6];
            Arrays.fill(this.pathTypes, PathTypeCode.BLOCKED);
            for (int y = 0; y < sy; y++) {
                byte defaultType = y == 0 ? PathTypeCode.WALKABLE : PathTypeCode.OPEN;
                for (int z = 0; z < sz; z++) {
                    for (int x = 0; x < sx; x++) {
                        pathTypes[grid.index(x, y, z)] = defaultType;
                    }
                }
            }
        }

        private void setPathType(int x, int y, int z, byte type) {
            pathTypes[grid.index(x, y, z)] = type;
        }

        private Builder setBlocked(int x, int y, int z, boolean opaque) {
            int idx = grid.index(x, y, z);
            pathTypes[idx] = PathTypeCode.BLOCKED;
            if (opaque) {
                opacity[idx >>> 6] |= 1L << (idx & 63);
            }
            return this;
        }

        private VoxelSnapshot build(long epoch) {
            return new VoxelSnapshot(grid, pathTypes, floorQ, opacity, PathTypeCode.defaultMalusTable(), epoch);
        }
    }
}
