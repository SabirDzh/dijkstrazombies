package dev.dijkstrazombies.core.cost;

/**
 * Melee target exemption sphere within which gaze, occupancy, and reservation penalties are zeroed.
 */
public record TargetZone(double x, double y, double z, double radius) {
    private static final TargetZone NONE = new TargetZone(0.0, 0.0, 0.0, -1.0);

    public static TargetZone none() {
        return NONE;
    }

    public boolean isEmpty() {
        return radius < 0.0;
    }

    /**
     * Checks whether the cell center {@code (worldX + 0.5, worldY + 1.0, worldZ + 0.5)}
     * lies within the exemption radius.
     */
    public boolean contains(int worldX, int worldY, int worldZ) {
        if (radius < 0.0) {
            return false;
        }
        double dx = (worldX + 0.5) - x;
        double dy = (worldY + 1.0) - y;
        double dz = (worldZ + 0.5) - z;
        return dx * dx + dy * dy + dz * dz <= radius * radius;
    }
}
