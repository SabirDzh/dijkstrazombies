package dev.dijkstrazombies.bridge.field;

import static org.assertj.core.api.Assertions.assertThat;

import dev.dijkstrazombies.core.field.CompletedField;
import dev.dijkstrazombies.core.path.NavigationTuning;
import dev.dijkstrazombies.core.world.VoxelGrid;
import org.junit.jupiter.api.Test;

class FieldSlotTest {
    @Test
    void rejectsWrongDimensionWrongEpochExpiredOrTruncatedFields() {
        VoxelGrid grid = new VoxelGrid(0, 64, 0, 4, 2);
        FieldSlot slot = new FieldSlot();

        assertThat(slot.getIfFresh(100L, 0, 7L, NavigationTuning.FIELD_MAX_AGE_TICKS)).isNull();

        CompletedField valid = new CompletedField(
                1L, 1, 7L, 0, grid, new float[grid.voxelCount()], 100L, 10, false);
        slot.publish(valid);

        assertThat(slot.getIfFresh(110L, 0, 7L, NavigationTuning.FIELD_MAX_AGE_TICKS)).isSameAs(valid);
        assertThat(slot.getIfFresh(116L, 0, 7L, NavigationTuning.FIELD_MAX_AGE_TICKS)).isSameAs(valid);
        assertThat(slot.getIfFresh(117L, 0, 7L, NavigationTuning.FIELD_MAX_AGE_TICKS)).isNull();
        assertThat(slot.getIfFresh(110L, 1, 7L, NavigationTuning.FIELD_MAX_AGE_TICKS)).isNull();
        assertThat(slot.getIfFresh(110L, 0, 8L, NavigationTuning.FIELD_MAX_AGE_TICKS)).isNull();

        CompletedField truncated = new CompletedField(
                2L, 1, 7L, 0, grid, new float[grid.voxelCount()], 105L, 5, true);
        slot.publish(truncated);
        assertThat(slot.getIfFresh(105L, 0, 7L, NavigationTuning.FIELD_MAX_AGE_TICKS)).isNull();
    }
}
