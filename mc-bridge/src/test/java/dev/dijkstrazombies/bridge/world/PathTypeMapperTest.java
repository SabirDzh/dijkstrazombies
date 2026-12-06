package dev.dijkstrazombies.bridge.world;

import static org.assertj.core.api.Assertions.assertThat;

import dev.dijkstrazombies.core.world.PathTypeCode;
import net.minecraft.world.level.pathfinder.PathType;
import org.junit.jupiter.api.Test;

class PathTypeMapperTest {
    @Test
    void mapsAllTwentySixPathTypesAndPreservesNegativeMalusAsBlocked() {
        assertThat(PathType.values()).hasSize(PathTypeCode.COUNT);
        for (PathType type : PathType.values()) {
            byte mapped = PathTypeMapper.toCore(type, Math.max(0.0f, type.getMalus()));
            assertThat(PathTypeCode.code(mapped)).isEqualTo((byte) type.ordinal());
            assertThat(PathTypeMapper.fromCore(mapped)).isEqualTo(type);

            byte blocked = PathTypeMapper.toCore(type, -1.0f);
            assertThat(blocked).isEqualTo(PathTypeCode.BLOCKED);
        }
    }

    @Test
    void setsHazardMaskWithoutAlteringBaseCodeAndHandlesNull() {
        byte hazardWalkable = PathTypeMapper.toCore(PathType.WALKABLE, 0.0f, true);
        assertThat(PathTypeCode.isHazard(hazardWalkable)).isTrue();
        assertThat(PathTypeCode.code(hazardWalkable)).isEqualTo(PathTypeCode.WALKABLE);

        assertThat(PathTypeMapper.toCore(null, 0.0f)).isEqualTo(PathTypeCode.DANGER_OTHER);
        assertThat(PathTypeMapper.toCore(null, -1.0f)).isEqualTo(PathTypeCode.BLOCKED);
    }
}
