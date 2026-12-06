package dev.dijkstrazombies.bridge.state;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class MobNavigationStateTest {
    @Test
    void reservationsExpireAndReset() {
        var state = new MobNavigationState();
        state.setLastFieldId(42L);
        state.setReservations(new int[]{1, 2, 3}, 3, 100L);
        assertThat(state.reservedCount()).isEqualTo(3);
        assertThat(state.reservedCells()).hasSize(MobNavigationState.MAX_RESERVATIONS);
        assertThat(state.isReservationExpired(99L)).isFalse();
        assertThat(state.isReservationExpired(100L)).isTrue();

        state.clearReservations();
        assertThat(state.reservedCount()).isZero();
        assertThat(state.reservationExpiryTick()).isZero();

        state.setReservations(new int[]{4}, 1, 50L);
        state.reset();
        assertThat(state.reservedCount()).isZero();
        assertThat(state.lastFieldId()).isZero();
        assertThat(state.activePathCost()).isEqualTo(Float.POSITIVE_INFINITY);
    }

    @Test
    void setReservationsCapsAtTwelveEntries() {
        var state = new MobNavigationState();
        int[] sixteen = new int[16];
        for (int i = 0; i < sixteen.length; i++) {
            sixteen[i] = i + 10;
        }
        state.setReservations(sixteen, 16, 200L);
        assertThat(state.reservedCount()).isEqualTo(12);
        assertThat(state.reservedCells()[11]).isEqualTo(21);
    }
}
