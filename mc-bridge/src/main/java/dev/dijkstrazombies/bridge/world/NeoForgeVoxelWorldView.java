package dev.dijkstrazombies.bridge.world;

import dev.dijkstrazombies.bridge.config.ConfigManager;
import dev.dijkstrazombies.bridge.tag.ModTags;
import dev.dijkstrazombies.core.config.ConfigSnapshot;
import dev.dijkstrazombies.core.path.NavigationTuning;
import dev.dijkstrazombies.core.world.VoxelGrid;
import dev.dijkstrazombies.core.world.VoxelSnapshot;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathTypeCache;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

/**
 * Main-thread NeoForge {@link VoxelWorldView} evaluating blocks through {@link WalkNodeEvaluator},
 * {@link PathTypeCache}, {@code IBlockExtension}, and {@code FluidType}.
 */
public final class NeoForgeVoxelWorldView implements VoxelWorldView {
    private final ServerLevel level;
    private final ConfigManager configManager;
    private final Map<Integer, PlayerCache> cachesByPlayer = new HashMap<>();
    private final BlockPos.MutableBlockPos mutablePos = new BlockPos.MutableBlockPos();

    public NeoForgeVoxelWorldView(ServerLevel level, ConfigManager configManager) {
        this.level = Objects.requireNonNull(level, "level");
        this.configManager = Objects.requireNonNull(configManager, "configManager");
    }

    @Override
    public VoxelSnapshot snapshotFor(Mob representative, int playerId, int centerX, int centerY, int centerZ) {
        Objects.requireNonNull(representative, "representative");
        ConfigSnapshot cfg = configManager.snapshot();
        int radiusXZ = Math.min(cfg.field().radiusHorizontal(), NavigationTuning.MAX_FIELD_RADIUS);
        int radiusY = cfg.field().radiusVertical();
        long budgetNanos = Math.max(1L, cfg.async().snapshotBudgetMicros() * 1_000L);

        PlayerCache entry = cachesByPlayer.get(playerId);
        if (entry == null
                || entry.cache.grid().radiusXZ() != radiusXZ
                || entry.cache.grid().radiusY() != radiusY) {
            var sampler = new MainThreadSampler(level);
            var grid = new VoxelGrid(centerX, centerY, centerZ, radiusXZ, radiusY);
            entry = new PlayerCache(new IncrementalVoxelCache(sampler, grid), sampler);
            cachesByPlayer.put(playerId, entry);
        }

        entry.sampler.bind(representative);
        entry.cache.setBudgetNanos(budgetNanos);
        entry.cache.shiftTo(centerX, centerY, centerZ);
        return entry.cache.snapshot();
    }

    @Override
    public void invalidateBlock(int x, int y, int z) {
        PathTypeCache pathTypeCache = level.getPathTypeCache();
        for (int dy = -1; dy <= 1; dy++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dx = -1; dx <= 1; dx++) {
                    int bx = x + dx;
                    int by = y + dy;
                    int bz = z + dz;
                    pathTypeCache.invalidate(mutablePos.set(bx, by, bz));
                    for (PlayerCache entry : cachesByPlayer.values()) {
                        entry.cache.invalidate(bx, by, bz);
                    }
                }
            }
        }
    }

    @Override
    public void tick(long gameTime) {
        long budgetNanos = Math.max(1L, configManager.snapshot().async().snapshotBudgetMicros() * 1_000L);
        for (PlayerCache entry : cachesByPlayer.values()) {
            if (entry.sampler.hasAliveMob()) {
                entry.cache.setBudgetNanos(budgetNanos);
                entry.cache.tick();
            }
        }
    }

    @Override
    public void invalidateAll() {
        cachesByPlayer.clear();
    }

    static byte quantizeFloorOffset(double floorY, int y) {
        if (!Double.isFinite(floorY)) {
            return 0;
        }
        long quantized = Math.round((floorY - y) * 16.0);
        if (quantized < Byte.MIN_VALUE) {
            return Byte.MIN_VALUE;
        }
        if (quantized > Byte.MAX_VALUE) {
            return Byte.MAX_VALUE;
        }
        return (byte) quantized;
    }

    private record PlayerCache(IncrementalVoxelCache cache, MainThreadSampler sampler) {
    }

    private static final class MainThreadSampler implements BlockSampler {
        private final ServerLevel level;
        private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        private final BlockPos.MutableBlockPos evalPos = new BlockPos.MutableBlockPos();
        private Mob mob;
        private PathfindingContext context;
        private WalkNodeEvaluator walkEvaluator;

        private MainThreadSampler(ServerLevel level) {
            this.level = level;
        }

        private void bind(Mob representative) {
            this.mob = representative;
            this.context = new PathfindingContext(level, representative);
            NodeEvaluator evaluator = representative.getNavigation().getNodeEvaluator();
            this.walkEvaluator = evaluator instanceof WalkNodeEvaluator w ? w : null;
        }

        private boolean hasAliveMob() {
            return mob != null && mob.isAlive();
        }

        @Override
        public byte pathType(int x, int y, int z) {
            PathType type;
            if (walkEvaluator != null) {
                type = walkEvaluator.getPathType(context, x, y, z);
            } else {
                type = WalkNodeEvaluator.getPathTypeStatic(context, evalPos.set(x, y, z));
            }
            float malus = mob.getPathfindingMalus(type);
            BlockState state = level.getBlockState(pos.set(x, y, z));
            boolean hazard = ModTags.isHazard(state);
            return PathTypeMapper.toCore(type, malus, hazard);
        }

        @Override
        public byte floorHeightQ(int x, int y, int z) {
            pos.set(x, y, z);
            double floorY;
            if (mob.getNavigation().canFloat() && level.getFluidState(pos).is(FluidTags.WATER)) {
                floorY = y + 0.5;
            } else {
                floorY = WalkNodeEvaluator.getFloorLevel(level, pos);
            }
            return quantizeFloorOffset(floorY, y);
        }

        @Override
        public boolean opaque(int x, int y, int z) {
            BlockState state = level.getBlockState(pos.set(x, y, z));
            return state.isSolidRender(level, pos);
        }

        @Override
        public float malus(byte pathTypeCode) {
            return mob.getPathfindingMalus(PathTypeMapper.fromCore(pathTypeCode));
        }
    }
}
