package dev.dijkstrazombies.core.gaze;

/**
 * Shared {@link GazeSource} factories for gaze service tests.
 */
final class GazeTestSources {
    private GazeTestSources() {
    }

    static GazeSource lookingAlongZ(double eyeX, double eyeY, double eyeZ) {
        return lookingAtYaw(eyeX, eyeY, eyeZ, 0.0);
    }

    static GazeSource lookingAtYaw(double eyeX, double eyeY, double eyeZ, double yawDegrees) {
        double rad = Math.toRadians(yawDegrees);
        double dirX = Math.sin(rad);
        double dirZ = Math.cos(rad);
        return new GazeSource(
                eyeX,
                eyeY,
                eyeZ,
                dirX,
                0.0,
                dirZ,
                9.0,
                Math.toRadians(35.0),
                26.0,
                1.8,
                0.40,
                false);
    }

    static GazeSource occludedAlongZ(double eyeX, double eyeY, double eyeZ) {
        return new GazeSource(
                eyeX,
                eyeY,
                eyeZ,
                0.0,
                0.0,
                1.0,
                9.0,
                Math.toRadians(35.0),
                26.0,
                1.8,
                0.40,
                true);
    }
}
