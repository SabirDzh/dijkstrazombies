package dev.dijkstrazombies.bridge.nav;

import dev.dijkstrazombies.bridge.tag.ModTags;
import java.util.Objects;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

/**
 * Captures a {@link Mob}'s profile strictly on the main server thread.
 */
public final class MobProfileAdapter {
    private static final ClassValue<Boolean> WRAPPED_LEVEL_CLASS = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            for (Class<?> cur = type; cur != null; cur = cur.getSuperclass()) {
                String name = cur.getName();
                if ("net.createmod.catnip.levelWrappers.WrappedLevel".equals(name)
                        || "net.createmod.catnip.levelWrappers.WrappedServerLevel".equals(name)
                        || "com.simibubi.create.content.contraptions.ContraptionWorld".equals(name)) {
                    return true;
                }
            }
            return false;
        }
    };

    private static final ClassValue<Boolean> CONTRAPTION_ENTITY_CLASS = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            for (Class<?> cur = type; cur != null; cur = cur.getSuperclass()) {
                if ("com.simibubi.create.content.contraptions.AbstractContraptionEntity".equals(cur.getName())) {
                    return true;
                }
            }
            return false;
        }
    };

    private MobProfileAdapter() {
    }

    public static MobProfile of(Mob mob) {
        Objects.requireNonNull(mob, "mob");
        LivingEntity target = mob.getTarget();
        double tx = target != null ? target.getX() : mob.getX();
        double ty = target != null ? target.getY() : mob.getY();
        double tz = target != null ? target.getZ() : mob.getZ();
        return of(mob, tx, ty, tz);
    }

    public static MobProfile of(Mob mob, double requestedTargetX, double requestedTargetY, double requestedTargetZ) {
        Objects.requireNonNull(mob, "mob");
        String entityTypeId = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
        boolean isZombie = mob instanceof Zombie;
        boolean isGuard = "guardvillagers:guard".equals(entityTypeId);
        boolean isVillager = mob instanceof AbstractVillager;
        boolean isIronGolem = mob instanceof IronGolem;

        NodeEvaluator evaluator = mob.getNavigation().getNodeEvaluator();
        boolean hasCustomEvaluator = !(evaluator instanceof WalkNodeEvaluator);

        Level level = mob.level();
        boolean isWrapped = WRAPPED_LEVEL_CLASS.get(level.getClass());
        boolean isPassenger = mob.isPassenger();
        boolean insideContraption = isWrapped || isContraptionVehicleOrOverlap(mob, level);

        boolean hasCollision = mob.isAlive() && !mob.isSpectator() && !mob.noPhysics;
        float speed = mob.getAttribute(Attributes.MOVEMENT_SPEED) != null
                ? (float) mob.getAttributeValue(Attributes.MOVEMENT_SPEED)
                : 0.23f;
        float followRange = mob.getAttribute(Attributes.FOLLOW_RANGE) != null
                ? (float) mob.getAttributeValue(Attributes.FOLLOW_RANGE)
                : 35.0f;

        LivingEntity target = mob.getTarget();
        boolean hasAttackTarget = target != null && target.isAlive();
        boolean targetIsPlayer = target instanceof Player;
        int targetPlayerId = targetIsPlayer ? target.getId() : -1;
        double playerX = targetIsPlayer ? target.getX() : requestedTargetX;
        double playerY = targetIsPlayer ? target.getY() : requestedTargetY;
        double playerZ = targetIsPlayer ? target.getZ() : requestedTargetZ;

        return MobProfile.builder()
                .entityId(mob.getId())
                .entityTypeId(entityTypeId)
                .isZombie(isZombie)
                .isGuard(isGuard)
                .isVillager(isVillager)
                .isIronGolem(isIronGolem)
                .hasCustomNodeEvaluator(hasCustomEvaluator)
                .isPassenger(isPassenger)
                .insideContraption(insideContraption)
                .isWrappedLevel(isWrapped)
                .hasCollision(hasCollision)
                .movementSpeed(speed)
                .followRange(followRange)
                .canFloat(mob.getNavigation().canFloat())
                .hasAttackTarget(hasAttackTarget)
                .targetPlayerId(targetPlayerId)
                .targetX(requestedTargetX)
                .targetY(requestedTargetY)
                .targetZ(requestedTargetZ)
                .playerX(playerX)
                .playerY(playerY)
                .playerZ(playerZ)
                .targetIsPlayer(targetIsPlayer)
                .gameTime(level.getGameTime())
                .tagEligible(ModTags.isEligible(mob.getType()))
                .tagExcluded(ModTags.isExcluded(mob.getType()))
                .mobPosition(mob.getX(), mob.getY(), mob.getZ())
                .build();
    }

    private static boolean isContraptionVehicleOrOverlap(Mob mob, Level level) {
        Entity vehicle = mob.getVehicle();
        if (vehicle != null && CONTRAPTION_ENTITY_CLASS.get(vehicle.getClass())) {
            return true;
        }
        return !level.getEntities(mob, mob.getBoundingBox(), e -> CONTRAPTION_ENTITY_CLASS.get(e.getClass()))
                .isEmpty();
    }
}
