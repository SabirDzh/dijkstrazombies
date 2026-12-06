package dev.dijkstrazombies.core.world;

/**
 * Dense 3D voxel bounding box centered at an integer world origin with O(1) flat indexing.
 */
public final class VoxelGrid {
    private final int originX;
    private final int originY;
    private final int originZ;
    private final int radiusXZ;
    private final int radiusY;
    private final int sideXZ;
    private final int sideY;
    private final int sliceStride;
    private final int voxelCount;

    public VoxelGrid(int originX, int originY, int originZ, int radiusXZ, int radiusY) {
        if (radiusXZ < 0 || radiusY < 0) {
            throw new IllegalArgumentException(
                    "Radii must be non-negative: radiusXZ=" + radiusXZ + ", radiusY=" + radiusY);
        }
        long sXZ = 2L * radiusXZ + 1L;
        long sY = 2L * radiusY + 1L;
        long total = sXZ * sXZ * sY;
        if (total > Integer.MAX_VALUE) {
            throw new IllegalArgumentException(
                    "Voxel count exceeds int capacity: " + total);
        }
        this.originX = originX;
        this.originY = originY;
        this.originZ = originZ;
        this.radiusXZ = radiusXZ;
        this.radiusY = radiusY;
        this.sideXZ = (int) sXZ;
        this.sideY = (int) sY;
        this.sliceStride = this.sideXZ * this.sideXZ;
        this.voxelCount = (int) total;
    }

    public int originX() {
        return originX;
    }

    public int originY() {
        return originY;
    }

    public int originZ() {
        return originZ;
    }

    public int radiusXZ() {
        return radiusXZ;
    }

    public int radiusY() {
        return radiusY;
    }

    public int sideXZ() {
        return sideXZ;
    }

    public int sideY() {
        return sideY;
    }

    public int sliceStride() {
        return sliceStride;
    }

    public int minWorldX() {
        return originX - radiusXZ;
    }

    public int minWorldY() {
        return originY - radiusY;
    }

    public int minWorldZ() {
        return originZ - radiusXZ;
    }

    public int voxelCount() {
        return voxelCount;
    }

    /** Returns true when world coordinates lie within this grid. */
    public boolean contains(int worldX, int worldY, int worldZ) {
        return containsRelative(worldX - originX, worldY - originY, worldZ - originZ);
    }

    /** Returns true when offsets relative to the grid origin lie within this grid. */
    public boolean containsRelative(int dx, int dy, int dz) {
        return dx >= -radiusXZ && dx <= radiusXZ
                && dy >= -radiusY && dy <= radiusY
                && dz >= -radiusXZ && dz <= radiusXZ;
    }

    /** Maps world coordinates to a flat voxel index, throwing if out of bounds. */
    public int index(int worldX, int worldY, int worldZ) {
        int dx = worldX - originX;
        int dy = worldY - originY;
        int dz = worldZ - originZ;
        if (!containsRelative(dx, dy, dz)) {
            throw new IndexOutOfBoundsException(
                    "World coordinates (" + worldX + ", " + worldY + ", " + worldZ
                            + ") outside grid centered at (" + originX + ", " + originY + ", " + originZ
                            + ") with radii (" + radiusXZ + ", " + radiusY + ")");
        }
        return ((dy + radiusY) * sideXZ + (dz + radiusXZ)) * sideXZ + (dx + radiusXZ);
    }

    /** Maps signed offsets relative to the origin to a flat voxel index. */
    public int indexRelative(int dx, int dy, int dz) {
        if (!containsRelative(dx, dy, dz)) {
            throw new IndexOutOfBoundsException(
                    "Relative coordinates (" + dx + ", " + dy + ", " + dz
                            + ") outside radii (" + radiusXZ + ", " + radiusY + ")");
        }
        return ((dy + radiusY) * sideXZ + (dz + radiusXZ)) * sideXZ + (dx + radiusXZ);
    }

    /** Returns the world X coordinate for a flat voxel index. */
    public int worldX(int index) {
        validateIndex(index);
        return originX + (index % sideXZ) - radiusXZ;
    }

    /** Returns the world Y coordinate for a flat voxel index. */
    public int worldY(int index) {
        validateIndex(index);
        return originY + (index / sliceStride) - radiusY;
    }

    /** Returns the world Z coordinate for a flat voxel index. */
    public int worldZ(int index) {
        validateIndex(index);
        return originZ + ((index / sideXZ) % sideXZ) - radiusXZ;
    }

    private void validateIndex(int index) {
        if (index < 0 || index >= voxelCount) {
            throw new IndexOutOfBoundsException(
                    "Voxel index " + index + " out of bounds [0, " + voxelCount + ")");
        }
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof VoxelGrid other)) {
            return false;
        }
        return originX == other.originX
                && originY == other.originY
                && originZ == other.originZ
                && radiusXZ == other.radiusXZ
                && radiusY == other.radiusY;
    }

    @Override
    public int hashCode() {
        int h = originX;
        h = 31 * h + originY;
        h = 31 * h + originZ;
        h = 31 * h + radiusXZ;
        h = 31 * h + radiusY;
        return h;
    }
}
