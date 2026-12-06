package dev.dijkstrazombies.core.path;

import dev.dijkstrazombies.core.cost.GazeView;
import dev.dijkstrazombies.core.cost.OccupancyView;
import dev.dijkstrazombies.core.cost.ReservationView;

/**
 * Zero-penalty functional view stubs for unit tests.
 */
public final class TestViews {
    private static final GazeView ZERO_GAZE = index -> 0.0f;
    private static final OccupancyView ZERO_OCCUPANCY = index -> 0;
    private static final ReservationView ZERO_RESERVATION = index -> 0;

    private TestViews() {
    }

    public static GazeView zero() {
        return ZERO_GAZE;
    }

    public static OccupancyView zeroOcc() {
        return ZERO_OCCUPANCY;
    }

    public static ReservationView zeroRes() {
        return ZERO_RESERVATION;
    }
}
