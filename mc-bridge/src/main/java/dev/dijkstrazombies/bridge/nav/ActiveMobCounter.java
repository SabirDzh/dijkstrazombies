package dev.dijkstrazombies.bridge.nav;

import java.util.List;
import java.util.Objects;

/**
 * Counts eligible attacking zombies within {@code radius} of a player in O(K) without allocations.
 */
public final class ActiveMobCounter {
    private ActiveMobCounter() {
    }

    public static int count(
            List<MobProfile> mobs,
            int playerId,
            double centerX,
            double centerY,
            double centerZ,
            double radius) {
        Objects.requireNonNull(mobs, "mobs");
        if (radius < 0.0) {
            return 0;
        }
        double radiusSq = radius * radius;
        int count = 0;
        for (int i = 0, n = mobs.size(); i < n; i++) {
            MobProfile mob = mobs.get(i);
            if ((!mob.isZombie() && !mob.tagEligible())
                    || mob.tagExcluded()
                    || mob.isGuard()
                    || mob.isVillager()
                    || mob.isIronGolem()
                    || !mob.hasCollision()
                    || mob.isWrappedLevel()
                    || mob.insideContraption()) {
                continue;
            }
            if (!mob.hasAttackTarget() || !mob.targetIsPlayer() || mob.targetPlayerId() != playerId) {
                continue;
            }
            double x = mob.hasMobPos() ? mob.mobX() : mob.playerX();
            double y = mob.hasMobPos() ? mob.mobY() : mob.playerY();
            double z = mob.hasMobPos() ? mob.mobZ() : mob.playerZ();
            double dx = x - centerX;
            double dy = y - centerY;
            double dz = z - centerZ;
            if (dx * dx + dy * dy + dz * dz <= radiusSq) {
                count++;
            }
        }
        return count;
    }
}
