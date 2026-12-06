package dev.dijkstrazombies.bridge.field;

import dev.dijkstrazombies.bridge.async.FieldPlanner;
import dev.dijkstrazombies.bridge.async.FieldRequest;
import dev.dijkstrazombies.bridge.config.ConfigManager;
import dev.dijkstrazombies.bridge.state.GlobalOccupancyMap;
import dev.dijkstrazombies.core.config.ConfigSnapshot;
import dev.dijkstrazombies.core.cost.GazeView;
import dev.dijkstrazombies.core.cost.OccupancyView;
import dev.dijkstrazombies.core.cost.TargetZone;
import dev.dijkstrazombies.core.field.Cluster;
import dev.dijkstrazombies.core.field.CompletedField;
import dev.dijkstrazombies.core.field.PlayerClusterService;
import dev.dijkstrazombies.core.field.PlayerSnapshot;
import dev.dijkstrazombies.core.gaze.GazeService;
import dev.dijkstrazombies.core.gaze.GazeSource;
import dev.dijkstrazombies.core.path.CostModel;
import dev.dijkstrazombies.core.path.NavigationTuning;
import dev.dijkstrazombies.core.world.VoxelGrid;
import dev.dijkstrazombies.core.world.VoxelSnapshot;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

/**
 * Coordinates per-dimension player clustering, lazy gaze cone evaluation, occupancy snapshots,
 * and shared Reverse Dijkstra field publication via {@link FieldSlot}s.
 */
public final class FieldService {
    @FunctionalInterface
    public interface SnapshotProvider {
        VoxelSnapshot snapshotFor(Cluster cluster, VoxelGrid grid, ConfigSnapshot config);
    }

    private static final long NO_REQUEST = -1L;

    private final Supplier<ConfigSnapshot> configSupplier;
    private final GazeService gazeService;
    private final PlayerClusterService clusterService;
    private final FieldPlanner fieldPlanner;
    private final GlobalOccupancyMap occupancyMap;
    private final SnapshotProvider snapshotProvider;
    private final AtomicLong nextRequestId = new AtomicLong(0L);
    private final AtomicLong nextFieldId = new AtomicLong(0L);
    private final Map<Integer, DimensionState> dimensions = new HashMap<>();

    private ConfigSnapshot lastConfig;

    public FieldService(
            ConfigManager configManager,
            GazeService gazeService,
            PlayerClusterService clusterService,
            FieldPlanner fieldPlanner,
            GlobalOccupancyMap occupancyMap,
            SnapshotProvider snapshotProvider) {
        this(
                Objects.requireNonNull(configManager, "configManager")::snapshot,
                gazeService,
                clusterService,
                fieldPlanner,
                occupancyMap,
                snapshotProvider);
        configManager.addListener(ignored -> invalidateAll());
    }

    public FieldService(
            Supplier<ConfigSnapshot> configSupplier,
            GazeService gazeService,
            PlayerClusterService clusterService,
            FieldPlanner fieldPlanner,
            GlobalOccupancyMap occupancyMap,
            SnapshotProvider snapshotProvider) {
        this.configSupplier = Objects.requireNonNull(configSupplier, "configSupplier");
        this.gazeService = Objects.requireNonNull(gazeService, "gazeService");
        this.clusterService = Objects.requireNonNull(clusterService, "clusterService");
        this.fieldPlanner = Objects.requireNonNull(fieldPlanner, "fieldPlanner");
        this.occupancyMap = occupancyMap;
        this.snapshotProvider = Objects.requireNonNull(snapshotProvider, "snapshotProvider");
    }

    public static int effectiveHorizontalRadius(ConfigSnapshot config) {
        Objects.requireNonNull(config, "config");
        return Math.min(config.field().radiusHorizontal(), NavigationTuning.MAX_FIELD_RADIUS);
    }

    public synchronized void tickPlayers(int dimensionId, List<PlayerSnapshot> players, long gameTime) {
        Objects.requireNonNull(players, "players");
        ConfigSnapshot config = configSupplier.get();
        if (lastConfig != null && !lastConfig.equals(config)) {
            invalidateAll();
        }
        lastConfig = config;

        DimensionState dim = dimensions.computeIfAbsent(dimensionId, id -> new DimensionState());
        dim.lastGameTime = gameTime;
        dim.maxFieldAgeTicks = NavigationTuning.maxFieldAgeTicks(config.field().rebuildIntervalTicks());

        if (!config.general().enabled()) {
            dim.entriesByCluster.clear();
            dim.entriesByPlayer.clear();
            return;
        }

        drainPending(dimensionId, dim);

        List<PlayerSnapshot> dimPlayers = new ArrayList<>(players.size());
        for (PlayerSnapshot player : players) {
            if (player.dimensionId() == dimensionId) {
                dimPlayers.add(player);
            }
        }
        if (dimPlayers.isEmpty()) {
            dim.entriesByCluster.clear();
            dim.entriesByPlayer.clear();
            return;
        }

        List<Cluster> clusters = clusterService.cluster(
                dimPlayers, config.multiplayer().clusterMergeDistance());
        clusters = selectActiveClusters(clusters, config.multiplayer().maxActiveFieldsPerDim());

        Map<Long, ClusterEntry> nextByCluster = new HashMap<>();
        Map<Integer, ClusterEntry> nextByPlayer = new HashMap<>();

        for (Cluster cluster : clusters) {
            ClusterEntry entry = dim.entriesByCluster.get(cluster.clusterId());
            if (entry == null) {
                entry = new ClusterEntry();
            }
            nextByCluster.put(cluster.clusterId(), entry);
            for (PlayerSnapshot member : cluster.members()) {
                nextByPlayer.put(member.playerId(), entry);
            }
        }

        dim.entriesByCluster = nextByCluster;
        dim.entriesByPlayer = nextByPlayer;

        int radiusXZ = effectiveHorizontalRadius(config);
        int radiusY = config.field().radiusVertical();
        int rebuildInterval = config.field().rebuildIntervalTicks();

        for (Cluster cluster : clusters) {
            ClusterEntry entry = nextByCluster.get(cluster.clusterId());
            boolean epochMismatch = entry.lastSubmittedWorldEpoch != dim.worldEpoch;
            boolean noFieldYet = entry.slot.peekRaw() == null && entry.pendingRequestId == NO_REQUEST;
            boolean intervalElapsed = (gameTime - entry.lastSubmittedTick) >= rebuildInterval
                    || gameTime < entry.lastSubmittedTick;
            boolean membershipChanged = entry.lastMemberCount != cluster.members().size();
            boolean movedSignificantly = entry.lastGrid != null
                    && centroidShiftSq(entry.lastGrid, cluster) > Math.max(4, radiusXZ * radiusXZ / 16);

            if (!noFieldYet && !epochMismatch && !intervalElapsed && !membershipChanged && !movedSignificantly) {
                continue;
            }

            VoxelGrid targetGrid = new VoxelGrid(
                    cluster.centroidX(), cluster.centroidY(), cluster.centroidZ(), radiusXZ, radiusY);
            VoxelSnapshot snapshot = snapshotProvider.snapshotFor(cluster, targetGrid, config);
            if (snapshot == null) {
                continue;
            }
            VoxelGrid actualGrid = snapshot.grid();
            int[] sources = collectSources(snapshot, cluster.members());
            if (sources.length == 0) {
                continue;
            }

            GazeView gaze = buildGazeView(config, snapshot, cluster, gameTime, epochMismatch);
            OccupancyView occupancy = (config.occupancy().enabled() && occupancyMap != null)
                    ? occupancyMap.snapshot(actualGrid)
                    : idx -> 0;

            long reqId = nextRequestId.incrementAndGet();
            long fieldId = nextFieldId.incrementAndGet();
            entry.pendingRequestId = reqId;
            entry.lastSubmittedTick = gameTime;
            entry.lastSubmittedWorldEpoch = dim.worldEpoch;
            entry.lastMemberCount = cluster.members().size();
            entry.lastGrid = actualGrid;

            FieldRequest request = new FieldRequest(
                    reqId,
                    cluster.representativePlayerId(),
                    snapshot.epoch(),
                    snapshot,
                    sources,
                    sources.length,
                    new CostModel(config, true),
                    gaze,
                    occupancy,
                    idx -> 0,
                    TargetZone.none(),
                    config.field().maxVisitedNodesCap(),
                    fieldId,
                    dim.worldEpoch,
                    dimensionId,
                    gameTime);
            fieldPlanner.submit(request);
            drainEntry(dimensionId, dim, entry);
        }
    }

    public synchronized CompletedField fieldFor(int playerId) {
        PlayerMatch match = findPlayerMatch(playerId);
        if (match == null) {
            return null;
        }
        return match.entry.slot.getIfFresh(
                match.dim.lastGameTime,
                match.dimensionId,
                match.dim.worldEpoch,
                match.dim.maxFieldAgeTicks);
    }

    public synchronized CompletedField fieldFor(int playerId, long gameTime) {
        PlayerMatch match = findPlayerMatch(playerId);
        if (match == null) {
            return null;
        }
        return match.entry.slot.getIfFresh(
                gameTime,
                match.dimensionId,
                match.dim.worldEpoch,
                match.dim.maxFieldAgeTicks);
    }

    public synchronized int activeFieldCount(int dimensionId) {
        DimensionState dim = dimensions.get(dimensionId);
        if (dim == null) {
            return 0;
        }
        drainPending(dimensionId, dim);
        int active = 0;
        for (ClusterEntry entry : dim.entriesByCluster.values()) {
            CompletedField fresh = entry.slot.getIfFresh(
                    dim.lastGameTime,
                    dimensionId,
                    dim.worldEpoch,
                    dim.maxFieldAgeTicks);
            if (fresh != null || entry.pendingRequestId != NO_REQUEST) {
                active++;
            }
        }
        return active;
    }

    public synchronized void onBlockChanged(int x, int y, int z) {
        gazeService.markBlockChanged(x, y, z);
        for (DimensionState dim : dimensions.values()) {
            invalidateOverlapping(dim, x, y, z);
        }
    }

    public synchronized void onBlockChanged(int dimensionId, int x, int y, int z) {
        gazeService.markBlockChanged(x, y, z);
        DimensionState dim = dimensions.get(dimensionId);
        if (dim != null) {
            invalidateOverlapping(dim, x, y, z);
        }
    }

    public synchronized void invalidateAll() {
        fieldPlanner.cancelAll();
        gazeService.invalidateAll();
        for (DimensionState dim : dimensions.values()) {
            dim.worldEpoch++;
            dim.entriesByCluster.clear();
            dim.entriesByPlayer.clear();
        }
    }

    private void invalidateOverlapping(DimensionState dim, int x, int y, int z) {
        for (ClusterEntry entry : dim.entriesByCluster.values()) {
            VoxelGrid grid = entry.lastGrid;
            if (grid != null && overlapsWithPadding(grid, x, y, z)) {
                dim.worldEpoch++;
                return;
            }
        }
    }

    private static boolean overlapsWithPadding(VoxelGrid grid, int x, int y, int z) {
        for (int dy = -1; dy <= 1; dy++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dx = -1; dx <= 1; dx++) {
                    if (grid.contains(x + dx, y + dy, z + dz)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private GazeView buildGazeView(
            ConfigSnapshot config,
            VoxelSnapshot snapshot,
            Cluster cluster,
            long gameTime,
            boolean blockChanged) {
        if (!config.gaze().enabled()) {
            return idx -> 0.0f;
        }
        List<Integer> playerIds = new ArrayList<>();
        List<GazeSource> sources = new ArrayList<>();
        for (PlayerSnapshot member : cluster.members()) {
            if (member.gaze() != null) {
                playerIds.add(member.playerId());
                sources.add(member.gaze());
            }
        }
        if (playerIds.isEmpty()) {
            return idx -> 0.0f;
        }
        return gazeService.combine(
                snapshot,
                playerIds,
                sources,
                config.multiplayer().gazeCombineMode(),
                config.multiplayer().maxCombinedGazePenalty(),
                gameTime,
                blockChanged);
    }

    private static int[] collectSources(VoxelSnapshot snapshot, List<PlayerSnapshot> members) {
        VoxelGrid grid = snapshot.grid();
        int[] buffer = new int[members.size()];
        int count = 0;
        for (PlayerSnapshot member : members) {
            int sx = (int) Math.floor(member.x());
            int sy = (int) Math.floor(member.y());
            int sz = (int) Math.floor(member.z());
            int resolved = resolvePassableSource(snapshot, grid, sx, sy, sz);
            if (resolved >= 0) {
                buffer[count++] = resolved;
            }
        }
        if (count == buffer.length) {
            return buffer;
        }
        int[] trimmed = new int[count];
        System.arraycopy(buffer, 0, trimmed, 0, count);
        return trimmed;
    }

    private static int resolvePassableSource(
            VoxelSnapshot snapshot, VoxelGrid grid, int x, int y, int z) {
        for (int dy = 0; dy >= -2; dy--) {
            int sy = y + dy;
            if (grid.contains(x, sy, z)) {
                int idx = grid.index(x, sy, z);
                if (dev.dijkstrazombies.core.path.MovementRules.canOccupy(snapshot, idx, false)) {
                    return idx;
                }
            }
        }
        return -1;
    }

    private static List<Cluster> selectActiveClusters(List<Cluster> clusters, int maxActiveFieldsPerDim) {
        if (clusters.size() <= maxActiveFieldsPerDim) {
            return clusters;
        }
        List<Cluster> ranked = new ArrayList<>(clusters);
        ranked.sort(Comparator.comparingInt((Cluster c) -> c.members().size())
                .reversed()
                .thenComparingInt(Cluster::representativePlayerId));
        return ranked.subList(0, maxActiveFieldsPerDim);
    }

    private static int centroidShiftSq(VoxelGrid grid, Cluster cluster) {
        int dx = grid.originX() - cluster.centroidX();
        int dy = grid.originY() - cluster.centroidY();
        int dz = grid.originZ() - cluster.centroidZ();
        return dx * dx + dy * dy + dz * dz;
    }

    private void drainPending(int dimensionId, DimensionState dim) {
        for (ClusterEntry entry : dim.entriesByCluster.values()) {
            drainEntry(dimensionId, dim, entry);
        }
    }

    private void drainEntry(int dimensionId, DimensionState dim, ClusterEntry entry) {
        if (entry.pendingRequestId == NO_REQUEST) {
            return;
        }
        CompletedField done = fieldPlanner.tryTake(entry.pendingRequestId);
        if (done != null) {
            entry.pendingRequestId = NO_REQUEST;
            if (done.dimensionId() == dimensionId && done.worldEpoch() == dim.worldEpoch) {
                entry.slot.publish(done);
            }
        }
    }

    private PlayerMatch findPlayerMatch(int playerId) {
        for (Map.Entry<Integer, DimensionState> entry : dimensions.entrySet()) {
            DimensionState dim = entry.getValue();
            ClusterEntry clusterEntry = dim.entriesByPlayer.get(playerId);
            if (clusterEntry != null) {
                drainEntry(entry.getKey(), dim, clusterEntry);
                return new PlayerMatch(entry.getKey(), dim, clusterEntry);
            }
        }
        return null;
    }

    private record PlayerMatch(int dimensionId, DimensionState dim, ClusterEntry entry) {
    }

    private static final class DimensionState {
        private long worldEpoch = 1L;
        private long lastGameTime = 0L;
        private int maxFieldAgeTicks = NavigationTuning.FIELD_MAX_AGE_TICKS;
        private Map<Long, ClusterEntry> entriesByCluster = new HashMap<>();
        private Map<Integer, ClusterEntry> entriesByPlayer = new HashMap<>();
    }

    private static final class ClusterEntry {
        private final FieldSlot slot = new FieldSlot();
        private long pendingRequestId = NO_REQUEST;
        private long lastSubmittedTick = Long.MIN_VALUE;
        private long lastSubmittedWorldEpoch = Long.MIN_VALUE;
        private int lastMemberCount = 0;
        private VoxelGrid lastGrid;
    }
}
