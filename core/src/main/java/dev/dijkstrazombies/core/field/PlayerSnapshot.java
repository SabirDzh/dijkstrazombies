package dev.dijkstrazombies.core.field;

import dev.dijkstrazombies.core.gaze.GazeSource;

/**
 * Immutable snapshot of an active player's dimension, world position, and optional gaze vector.
 */
public record PlayerSnapshot(
        int playerId,
        int dimensionId,
        double x,
        double y,
        double z,
        GazeSource gaze) {

    public PlayerSnapshot(int playerId, int dimensionId, double x, double y, double z) {
        this(playerId, dimensionId, x, y, z, null);
    }
}
