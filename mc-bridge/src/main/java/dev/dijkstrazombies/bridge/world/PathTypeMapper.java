package dev.dijkstrazombies.bridge.world;

import dev.dijkstrazombies.core.world.PathTypeCode;
import net.minecraft.world.level.pathfinder.PathType;

/**
 * Bidirectional mapping between Minecraft 1.21.1 {@link PathType} and core byte codes.
 */
public final class PathTypeMapper {
    private static final PathType[] BY_CODE = PathType.values();

    private PathTypeMapper() {
    }

    public static byte toCore(PathType type, float malus) {
        return toCore(type, malus, false);
    }

    public static byte toCore(PathType type, float malus, boolean hazard) {
        if (malus < 0.0f) {
            return PathTypeCode.BLOCKED;
        }
        byte code = switch (type) {
            case null -> PathTypeCode.DANGER_OTHER;
            case BLOCKED -> PathTypeCode.BLOCKED;
            case OPEN -> PathTypeCode.OPEN;
            case WALKABLE -> PathTypeCode.WALKABLE;
            case WALKABLE_DOOR -> PathTypeCode.WALKABLE_DOOR;
            case TRAPDOOR -> PathTypeCode.TRAPDOOR;
            case POWDER_SNOW -> PathTypeCode.POWDER_SNOW;
            case DANGER_POWDER_SNOW -> PathTypeCode.DANGER_POWDER_SNOW;
            case FENCE -> PathTypeCode.FENCE;
            case LAVA -> PathTypeCode.LAVA;
            case WATER -> PathTypeCode.WATER;
            case WATER_BORDER -> PathTypeCode.WATER_BORDER;
            case RAIL -> PathTypeCode.RAIL;
            case UNPASSABLE_RAIL -> PathTypeCode.UNPASSABLE_RAIL;
            case DANGER_FIRE -> PathTypeCode.DANGER_FIRE;
            case DAMAGE_FIRE -> PathTypeCode.DAMAGE_FIRE;
            case DANGER_OTHER -> PathTypeCode.DANGER_OTHER;
            case DAMAGE_OTHER -> PathTypeCode.DAMAGE_OTHER;
            case DOOR_OPEN -> PathTypeCode.DOOR_OPEN;
            case DOOR_WOOD_CLOSED -> PathTypeCode.DOOR_WOOD_CLOSED;
            case DOOR_IRON_CLOSED -> PathTypeCode.DOOR_IRON_CLOSED;
            case BREACH -> PathTypeCode.BREACH;
            case LEAVES -> PathTypeCode.LEAVES;
            case STICKY_HONEY -> PathTypeCode.STICKY_HONEY;
            case COCOA -> PathTypeCode.COCOA;
            case DAMAGE_CAUTIOUS -> PathTypeCode.DAMAGE_CAUTIOUS;
            case DANGER_TRAPDOOR -> PathTypeCode.DANGER_TRAPDOOR;
        };
        if (hazard && code != PathTypeCode.BLOCKED) {
            return PathTypeCode.withHazard(code);
        }
        return code;
    }

    public static PathType fromCore(byte raw) {
        int code = PathTypeCode.code(raw) & 0xFF;
        if (code >= BY_CODE.length) {
            return PathType.DANGER_OTHER;
        }
        return BY_CODE[code];
    }
}
