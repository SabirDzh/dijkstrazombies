package dev.dijkstrazombies.core.gaze;

/**
 * Immutable snapshot of one observer's eye position, normalized look vector, and gaze cone parameters.
 */
public record GazeSource(
        double eyeX,
        double eyeY,
        double eyeZ,
        double dirX,
        double dirY,
        double dirZ,
        double weight,
        double halfAngleRadians,
        double maxRange,
        double meleeDeadzone,
        double distanceFalloff,
        boolean occlusion) {

    public GazeSource {
        double lenSq = dirX * dirX + dirY * dirY + dirZ * dirZ;
        if (lenSq > 1e-18 && Math.abs(lenSq - 1.0) > 1e-9) {
            double invLen = 1.0 / Math.sqrt(lenSq);
            dirX *= invLen;
            dirY *= invLen;
            dirZ *= invLen;
        }
    }
}
