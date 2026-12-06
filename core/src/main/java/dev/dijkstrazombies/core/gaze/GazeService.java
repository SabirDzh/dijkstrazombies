package dev.dijkstrazombies.core.gaze;

import dev.dijkstrazombies.core.config.GazeCombineMode;
import dev.dijkstrazombies.core.world.PathTypeCode;
import dev.dijkstrazombies.core.world.VoxelGrid;
import dev.dijkstrazombies.core.world.VoxelSnapshot;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Lazy per-player gaze map cache and cluster combiner gated by update interval, movement,
 * rotation deltas, and block-change invalidations.
 */
public final class GazeService {
    public static final int DEFAULT_UPDATE_INTERVAL_TICKS = 4;
    public static final double DEFAULT_MOVE_THRESHOLD_BLOCKS = 0.5;
    public static final double DEFAULT_ANGLE_THRESHOLD_DEGREES = 4.0;

    private final int updateIntervalTicks;
    private final double moveThresholdSq;
    private final double angleThresholdDegrees;
    private final Map<Integer, PlayerGazeState> states = new HashMap<>();

    private VoxelSnapshot cachedUniformSnapshot;

    public GazeService() {
        this(DEFAULT_UPDATE_INTERVAL_TICKS, DEFAULT_MOVE_THRESHOLD_BLOCKS, DEFAULT_ANGLE_THRESHOLD_DEGREES);
    }

    public GazeService(int updateIntervalTicks) {
        this(updateIntervalTicks, DEFAULT_MOVE_THRESHOLD_BLOCKS, DEFAULT_ANGLE_THRESHOLD_DEGREES);
    }

    public GazeService(
            int updateIntervalTicks,
            double moveThresholdBlocks,
            double angleThresholdDegrees) {
        if (updateIntervalTicks < 0) {
            throw new IllegalArgumentException("updateIntervalTicks must be >= 0: " + updateIntervalTicks);
        }
        if (moveThresholdBlocks < 0.0) {
            throw new IllegalArgumentException("moveThresholdBlocks must be >= 0: " + moveThresholdBlocks);
        }
        if (angleThresholdDegrees < 0.0) {
            throw new IllegalArgumentException("angleThresholdDegrees must be >= 0: " + angleThresholdDegrees);
        }
        this.updateIntervalTicks = updateIntervalTicks;
        this.moveThresholdSq = moveThresholdBlocks * moveThresholdBlocks;
        this.angleThresholdDegrees = angleThresholdDegrees;
    }

    /** Returns a cached or freshly computed unoccluded gaze map for {@code playerId} over {@code grid}. */
    public synchronized GazeMap mapFor(
            VoxelGrid grid,
            int playerId,
            GazeSource source,
            long gameTime,
            boolean blockChanged) {
        Objects.requireNonNull(grid, "grid");
        return mapFor(uniformPassableSnapshot(grid), playerId, source, gameTime, blockChanged);
    }

    /** Returns a cached or freshly computed gaze map for {@code playerId} over {@code snapshot}. */
    public synchronized GazeMap mapFor(
            VoxelSnapshot snapshot,
            int playerId,
            GazeSource source,
            long gameTime,
            boolean blockChanged) {
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(source, "source");

        VoxelGrid grid = snapshot.grid();
        PlayerGazeState state = states.computeIfAbsent(playerId, id -> new PlayerGazeState());
        if (!state.needsRecompute(
                grid, source, gameTime, blockChanged,
                updateIntervalTicks, moveThresholdSq, angleThresholdDegrees)) {
            return state.cachedMap();
        }

        GazeMap fresh = new GazeMap(grid);
        GazeEvaluator.compute(snapshot, new GazeSource[]{source}, GazeCombineMode.MAX, Double.MAX_VALUE, fresh);
        state.recordUpdate(source, gameTime, fresh);
        return fresh;
    }

    /** Combines per-player lazy gaze maps over {@code grid}. */
    public synchronized GazeMap combine(
            VoxelGrid grid,
            List<Integer> playerIds,
            List<GazeSource> sources,
            GazeCombineMode mode,
            double maxCombinedPenalty,
            long gameTime,
            boolean blockChanged) {
        Objects.requireNonNull(grid, "grid");
        return combine(
                uniformPassableSnapshot(grid),
                playerIds,
                sources,
                mode,
                maxCombinedPenalty,
                gameTime,
                blockChanged);
    }

    /** Combines per-player lazy gaze maps over {@code snapshot}. */
    public synchronized GazeMap combine(
            VoxelSnapshot snapshot,
            List<Integer> playerIds,
            List<GazeSource> sources,
            GazeCombineMode mode,
            double maxCombinedPenalty,
            long gameTime,
            boolean blockChanged) {
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(playerIds, "playerIds");
        Objects.requireNonNull(sources, "sources");
        if (playerIds.size() != sources.size()) {
            throw new IllegalArgumentException(
                    "playerIds size " + playerIds.size() + " != sources size " + sources.size());
        }

        VoxelGrid grid = snapshot.grid();
        GazeMap combined = new GazeMap(grid);
        if (playerIds.isEmpty()) {
            return combined;
        }

        GazeCombineMode effectiveMode = mode != null ? mode : GazeCombineMode.MAX;
        float cap = (float) Math.max(0.0, maxCombinedPenalty);
        int voxelCount = grid.voxelCount();

        for (int p = 0; p < playerIds.size(); p++) {
            GazeMap playerMap = mapFor(snapshot, playerIds.get(p), sources.get(p), gameTime, blockChanged);
            for (int idx = 0; idx < voxelCount; idx++) {
                float penalty = playerMap.penaltyAt(idx);
                if (penalty <= 0.0f) {
                    continue;
                }
                if (effectiveMode == GazeCombineMode.SUM_CAPPED) {
                    combined.addCapped(idx, penalty, cap);
                } else {
                    combined.setMax(idx, Math.min(penalty, cap));
                }
            }
        }
        return combined;
    }

    public synchronized void markBlockChanged(int x, int y, int z) {
        for (PlayerGazeState state : states.values()) {
            state.markBlockChanged(x, y, z);
        }
    }

    public synchronized void removePlayer(int playerId) {
        states.remove(playerId);
    }

    public synchronized void invalidateAll() {
        states.clear();
        cachedUniformSnapshot = null;
    }

    public synchronized int cachedPlayerCount() {
        return states.size();
    }

    private VoxelSnapshot uniformPassableSnapshot(VoxelGrid grid) {
        if (cachedUniformSnapshot != null
                && PlayerGazeState.sameGridGeometry(cachedUniformSnapshot.grid(), grid)) {
            return cachedUniformSnapshot;
        }
        int voxelCount = grid.voxelCount();
        byte[] pathTypes = new byte[voxelCount];
        Arrays.fill(pathTypes, PathTypeCode.OPEN);
        byte[] floorHeightQ = new byte[voxelCount];
        long[] opacityBits = new long[(voxelCount + 63) >>> 6];
        VoxelSnapshot uniform = new VoxelSnapshot(
                grid, pathTypes, floorHeightQ, opacityBits, PathTypeCode.defaultMalusTable(), 0L);
        cachedUniformSnapshot = uniform;
        return uniform;
    }
}
