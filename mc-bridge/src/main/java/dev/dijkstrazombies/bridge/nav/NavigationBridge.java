package dev.dijkstrazombies.bridge.nav;

import dev.dijkstrazombies.bridge.compat.CompatFlags;
import dev.dijkstrazombies.core.config.ConfigSnapshot;
import java.util.Objects;
import net.minecraft.world.entity.Mob;

/**
 * Central eligibility and path-mode filter protecting incompatible entities, wrappers,
 * and stale third-party memory targets from incorrect field capture.
 */
public final class NavigationBridge {
    public enum Decision {
        HANDLE_A_STAR,
        HANDLE_REVERSE_FIELD,
        VANILLA
    }

    private NavigationBridge() {
    }

    public static boolean canNavigateGround(Mob mob) {
        return mob != null;
    }

    public static Decision decide(MobProfile profile, ConfigSnapshot config, CompatFlags compatFlags) {
        Objects.requireNonNull(profile, "profile");
        Objects.requireNonNull(config, "config");

        if (!config.general().enabled()) {
            return Decision.VANILLA;
        }
        if (profile.isWrappedLevel()
                || profile.insideContraption()
                || (profile.isPassenger() && config.compat().createIgnoreContraptions())) {
            return Decision.VANILLA;
        }
        if (profile.isGuard() || profile.isVillager() || profile.isIronGolem()) {
            return Decision.VANILLA;
        }
        if (profile.hasCustomNodeEvaluator()) {
            return Decision.VANILLA;
        }

        if (config.general().useEntityTags()) {
            if (profile.tagExcluded()) {
                return Decision.VANILLA;
            }
            if (!profile.isZombie() && !profile.tagEligible()) {
                return Decision.VANILLA;
            }
        } else if (!profile.isZombie()) {
            return Decision.VANILLA;
        }

        if (!profile.hasAttackTarget()) {
            return Decision.HANDLE_A_STAR;
        }
        if (!profile.targetIsPlayer()) {
            return config.general().includeNonPlayerTargets()
                    ? Decision.HANDLE_A_STAR
                    : Decision.VANILLA;
        }

        double dx = profile.targetX() - profile.playerX();
        double dy = profile.targetY() - profile.playerY();
        double dz = profile.targetZ() - profile.playerZ();
        double maxMatch = config.compat().strictTargetMatchBlocks();
        if (dx * dx + dy * dy + dz * dz > maxMatch * maxMatch) {
            return Decision.HANDLE_A_STAR;
        }
        return Decision.HANDLE_REVERSE_FIELD;
    }
}
