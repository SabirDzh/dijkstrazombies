package dev.dijkstrazombies.core.gaze;

import dev.dijkstrazombies.core.cost.GazeView;
import dev.dijkstrazombies.core.world.VoxelGrid;
import java.util.Arrays;
import java.util.Objects;

/**
 * Flat float buffer of computed gaze penalties aligned with a {@link VoxelGrid}.
 */
public final class GazeMap implements GazeView {
    private final VoxelGrid grid;
    private final float[] penalties;

    public GazeMap(VoxelGrid grid) {
        this.grid = Objects.requireNonNull(grid, "grid");
        this.penalties = new float[grid.voxelCount()];
    }

    public VoxelGrid grid() {
        return grid;
    }

    @Override
    public float penaltyAt(int index) {
        return penalties[index];
    }

    public void clear() {
        Arrays.fill(penalties, 0.0f);
    }

    void setMax(int index, float penalty) {
        if (penalty > penalties[index]) {
            penalties[index] = penalty;
        }
    }

    void addCapped(int index, float penalty, float maxCombinedPenalty) {
        float updated = penalties[index] + penalty;
        penalties[index] = Math.min(updated, maxCombinedPenalty);
    }
}
