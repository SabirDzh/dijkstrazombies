package dev.dijkstrazombies.neoforge.config;

import static org.assertj.core.api.Assertions.assertThat;

import dev.dijkstrazombies.bridge.config.ConfigSnapshotFactory;
import dev.dijkstrazombies.core.config.ConfigSnapshot;
import dev.dijkstrazombies.core.config.ConfigSource;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.junit.jupiter.api.Test;

class ModConfigSpecsTest {
    @Test
    void serverSpecDefinesAllFortySevenKeysMatchingDefaults() {
        var spec = ModConfigSpecs.SERVER_SPEC;
        assertThat(spec.isLoaded()).isFalse();
        assertThat(ModConfigSpecs.asConfigSource().isLoaded()).isFalse();

        // Verify all 47 default values directly from the ModConfigSpec tree map cleanly to defaults.
        var defaultValuesSource = new ConfigSource() {
            @Override
            public boolean getBoolean(String path, boolean defaultValue) {
                ModConfigSpec.ConfigValue<?> value = spec.getValues().get(path);
                assertThat(value).as("missing spec key %s", path).isNotNull();
                return (Boolean) value.getDefault();
            }

            @Override
            public int getInt(String path, int defaultValue) {
                ModConfigSpec.ConfigValue<?> value = spec.getValues().get(path);
                assertThat(value).as("missing spec key %s", path).isNotNull();
                return (Integer) value.getDefault();
            }

            @Override
            public double getDouble(String path, double defaultValue) {
                ModConfigSpec.ConfigValue<?> value = spec.getValues().get(path);
                assertThat(value).as("missing spec key %s", path).isNotNull();
                return (Double) value.getDefault();
            }

            @Override
            public String getString(String path, String defaultValue) {
                ModConfigSpec.ConfigValue<?> value = spec.getValues().get(path);
                assertThat(value).as("missing spec key %s", path).isNotNull();
                return value.getDefault().toString();
            }

            @Override
            public boolean isLoaded() {
                return true;
            }
        };

        assertThat(ConfigSnapshotFactory.create(defaultValuesSource)).isEqualTo(ConfigSnapshot.defaults());
        assertThat(ModConfigSpecs.CLIENT_SPEC.isEmpty()).isFalse();
    }
}
