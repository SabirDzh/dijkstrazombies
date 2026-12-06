package dev.dijkstrazombies.core.world;

/**
 * Compact byte codes corresponding to the 26 path-type states in 1.21.1,
 * plus the high-order hazard flag bit.
 */
public final class PathTypeCode {
    public static final byte BLOCKED = 0;
    public static final byte OPEN = 1;
    public static final byte WALKABLE = 2;
    public static final byte WALKABLE_DOOR = 3;
    public static final byte TRAPDOOR = 4;
    public static final byte POWDER_SNOW = 5;
    public static final byte DANGER_POWDER_SNOW = 6;
    public static final byte FENCE = 7;
    public static final byte LAVA = 8;
    public static final byte WATER = 9;
    public static final byte WATER_BORDER = 10;
    public static final byte RAIL = 11;
    public static final byte UNPASSABLE_RAIL = 12;
    public static final byte DANGER_FIRE = 13;
    public static final byte DAMAGE_FIRE = 14;
    public static final byte DANGER_OTHER = 15;
    public static final byte DAMAGE_OTHER = 16;
    public static final byte DOOR_OPEN = 17;
    public static final byte DOOR_WOOD_CLOSED = 18;
    public static final byte DOOR_IRON_CLOSED = 19;
    public static final byte BREACH = 20;
    public static final byte LEAVES = 21;
    public static final byte STICKY_HONEY = 22;
    public static final byte COCOA = 23;
    public static final byte DAMAGE_CAUTIOUS = 24;
    public static final byte DANGER_TRAPDOOR = 25;

    public static final int COUNT = 26;
    public static final byte HAZARD_MASK = (byte) 0x80;
    private static final int CODE_MASK = 0x7F;

    private static final float[] DEFAULT_MALUS = {
            -1.0f, // BLOCKED
            0.0f,  // OPEN
            0.0f,  // WALKABLE
            0.0f,  // WALKABLE_DOOR
            0.0f,  // TRAPDOOR
            -1.0f, // POWDER_SNOW
            0.0f,  // DANGER_POWDER_SNOW
            -1.0f, // FENCE
            -1.0f, // LAVA
            8.0f,  // WATER
            8.0f,  // WATER_BORDER
            0.0f,  // RAIL
            -1.0f, // UNPASSABLE_RAIL
            8.0f,  // DANGER_FIRE
            16.0f, // DAMAGE_FIRE
            8.0f,  // DANGER_OTHER
            -1.0f, // DAMAGE_OTHER
            0.0f,  // DOOR_OPEN
            -1.0f, // DOOR_WOOD_CLOSED
            -1.0f, // DOOR_IRON_CLOSED
            4.0f,  // BREACH
            -1.0f, // LEAVES
            8.0f,  // STICKY_HONEY
            0.0f,  // COCOA
            0.0f,  // DAMAGE_CAUTIOUS
            0.0f   // DANGER_TRAPDOOR
    };

    private PathTypeCode() {
    }

    /** Strips the hazard flag and returns the 7-bit path-type code. */
    public static byte code(byte raw) {
        return (byte) (raw & CODE_MASK);
    }

    /** Sets the hazard bit on a path-type byte. */
    public static byte withHazard(byte raw) {
        return (byte) (raw | HAZARD_MASK);
    }

    /** Returns true when the hazard bit is set. */
    public static boolean isHazard(byte raw) {
        return (raw & HAZARD_MASK) != 0;
    }

    /** Returns a fresh copy of the default 1.21.1 malus table indexed by path-type code. */
    public static float[] defaultMalusTable() {
        return DEFAULT_MALUS.clone();
    }
}
