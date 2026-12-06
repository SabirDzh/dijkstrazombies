package dev.dijkstrazombies.neoforge.tag;

import static org.assertj.core.api.Assertions.assertThat;

import dev.dijkstrazombies.bridge.state.AttachmentTypes;
import dev.dijkstrazombies.bridge.tag.ModTags;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class TagJsonTest {
    @Test
    void eligibleTagListsVanillaZombieFamilies() throws Exception {
        String json = readResource("/data/dijkstrazombies/tags/entity_type/eligible.json");
        assertThat(json).contains("minecraft:zombie", "minecraft:husk", "minecraft:drowned", "minecraft:zombie_villager");
    }

    @Test
    void excludedAndHazardTagsContainExpectedOptionalEntries() throws Exception {
        String excluded = readResource("/data/dijkstrazombies/tags/entity_type/excluded.json");
        assertThat(excluded).contains("minecraft:villager", "minecraft:iron_golem", "guardvillagers:guard");

        String hazard = readResource("/data/dijkstrazombies/tags/block/hazard_extra_cost.json");
        assertThat(hazard).contains("create:belt", "create:encased_fan", "create:sliding_door");
    }

    @Test
    void modTagsAndAttachmentKeysAreDefined() {
        assertThat(ModTags.ELIGIBLE.location().toString()).isEqualTo("dijkstrazombies:eligible");
        assertThat(ModTags.EXCLUDED.location().toString()).isEqualTo("dijkstrazombies:excluded");
        assertThat(ModTags.HAZARD_EXTRA_COST.location().toString()).isEqualTo("dijkstrazombies:hazard_extra_cost");
        assertThat(AttachmentTypes.MOB_NAVIGATION).isNotNull();
    }

    private static String readResource(String path) throws IOException {
        try (InputStream in = TagJsonTest.class.getResourceAsStream(path)) {
            assertThat(in).as("missing classpath resource %s", path).isNotNull();
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
