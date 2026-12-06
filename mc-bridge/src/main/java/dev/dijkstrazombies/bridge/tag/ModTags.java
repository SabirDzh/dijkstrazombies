package dev.dijkstrazombies.bridge.tag;

import dev.dijkstrazombies.core.ModConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Data-pack tag keys controlling mob eligibility and terrain hazard costs.
 */
public final class ModTags {
    public static final TagKey<EntityType<?>> ELIGIBLE = TagKey.create(
            Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, "eligible"));

    public static final TagKey<EntityType<?>> EXCLUDED = TagKey.create(
            Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, "excluded"));

    public static final TagKey<Block> HAZARD_EXTRA_COST = TagKey.create(
            Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, "hazard_extra_cost"));

    private ModTags() {
    }

    public static boolean isEligible(EntityType<?> entityType) {
        return entityType != null && entityType.is(ELIGIBLE);
    }

    public static boolean isExcluded(EntityType<?> entityType) {
        return entityType != null && entityType.is(EXCLUDED);
    }

    public static boolean isHazard(BlockState state) {
        return state != null && state.is(HAZARD_EXTRA_COST);
    }
}
