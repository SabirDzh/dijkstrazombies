package dev.dijkstrazombies.core.gaze;

import dev.dijkstrazombies.core.world.VoxelGrid;
import java.util.Objects;

/**
 * Per-player cached gaze cone state supporting lazy interval- and delta-gated recomputation.
 */
public final class PlayerGazeState {
    private static final double MIN_HORIZ_LEN = 1e-6;

    private double lastEyeX;
    private double lastEyeY;
    private double lastEyeZ;
    private double lastYawDeg;
    private double lastPitchDeg;
    private double lastWeight;
    private double lastHalfAngleRadians;
    private double lastMaxRange;
    private double lastMeleeDeadzone;
    private double lastDistanceFalloff;
    private boolean lastOcclusion;
    private long lastUpdateTick = Long.MIN_VALUE;
    private boolean blockDirty;
    private GazeMap cachedMap;

    public GazeMap cachedMap() {
        return cachedMap;
    }

    public long lastUpdateTick() {
        return lastUpdateTick;
    }

    public boolean isBlockDirty() {
        return blockDirty;
    }

    boolean needsRecompute(
            VoxelGrid grid,
            GazeSource source,
            long gameTime,
            boolean blockChanged,
            int updateIntervalTicks,
            double moveThresholdSq,
            double angleThresholdDegrees) {
        if (cachedMap == null || !sameGridGeometry(cachedMap.grid(), grid)) {
            return true;
        }
        long elapsed = gameTime - lastUpdateTick;
        if (elapsed >= 0L && elapsed < updateIntervalTicks) {
            return false;
        }
        if (blockChanged || blockDirty) {
            return true;
        }
        if (movedBeyond(source, moveThresholdSq)) {
            return true;
        }
        if (turnedBeyond(source, angleThresholdDegrees)) {
            return true;
        }
        return parametersChanged(source);
    }

    void recordUpdate(GazeSource source, long gameTime, GazeMap map) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(map, "map");
        this.lastEyeX = source.eyeX();
        this.lastEyeY = source.eyeY();
        this.lastEyeZ = source.eyeZ();
        this.lastYawDeg = yawDegrees(source);
        this.lastPitchDeg = pitchDegrees(source);
        this.lastWeight = source.weight();
        this.lastHalfAngleRadians = source.halfAngleRadians();
        this.lastMaxRange = source.maxRange();
        this.lastMeleeDeadzone = source.meleeDeadzone();
        this.lastDistanceFalloff = source.distanceFalloff();
        this.lastOcclusion = source.occlusion();
        this.lastUpdateTick = gameTime;
        this.blockDirty = false;
        this.cachedMap = map;
    }

    void markBlockChanged(int x, int y, int z) {
        if (cachedMap == null) {
            return;
        }
        VoxelGrid grid = cachedMap.grid();
        if (!grid.contains(x, y, z)) {
            return;
        }
        double dx = (x + 0.5) - lastEyeX;
        double dy = (y + 0.5) - lastEyeY;
        double dz = (z + 0.5) - lastEyeZ;
        double maxDist = lastMaxRange + 1.5;
        if (dx * dx + dy * dy + dz * dz <= maxDist * maxDist) {
            this.blockDirty = true;
        }
    }

    private boolean movedBeyond(GazeSource source, double moveThresholdSq) {
        double dx = source.eyeX() - lastEyeX;
        double dy = source.eyeY() - lastEyeY;
        double dz = source.eyeZ() - lastEyeZ;
        return dx * dx + dy * dy + dz * dz > moveThresholdSq;
    }

    private boolean turnedBeyond(GazeSource source, double angleThresholdDegrees) {
        double newPitchDeg = pitchDegrees(source);
        if (Math.abs(newPitchDeg - lastPitchDeg) > angleThresholdDegrees) {
            return true;
        }
        double horizLenSq = source.dirX() * source.dirX() + source.dirZ() * source.dirZ();
        if (horizLenSq < MIN_HORIZ_LEN * MIN_HORIZ_LEN) {
            return false;
        }
        double newYawDeg = yawDegrees(source);
        return angleDeltaDegrees(newYawDeg, lastYawDeg) > angleThresholdDegrees;
    }

    private boolean parametersChanged(GazeSource source) {
        return Double.compare(source.weight(), lastWeight) != 0
                || Double.compare(source.halfAngleRadians(), lastHalfAngleRadians) != 0
                || Double.compare(source.maxRange(), lastMaxRange) != 0
                || Double.compare(source.meleeDeadzone(), lastMeleeDeadzone) != 0
                || Double.compare(source.distanceFalloff(), lastDistanceFalloff) != 0
                || source.occlusion() != lastOcclusion;
    }

    static boolean sameGridGeometry(VoxelGrid a, VoxelGrid b) {
        if (a == b) {
            return true;
        }
        return a.originX() == b.originX()
                && a.originY() == b.originY()
                && a.originZ() == b.originZ()
                && a.radiusXZ() == b.radiusXZ()
                && a.radiusY() == b.radiusY();
    }

    private static double yawDegrees(GazeSource source) {
        return Math.toDegrees(Math.atan2(source.dirX(), source.dirZ()));
    }

    private static double pitchDegrees(GazeSource source) {
        double clamped = Math.max(-1.0, Math.min(1.0, source.dirY()));
        return Math.toDegrees(Math.asin(clamped));
    }

    private static double angleDeltaDegrees(double a, double b) {
        double diff = ((a - b) % 360.0 + 540.0) % 360.0 - 180.0;
        return Math.abs(diff);
    }
}
