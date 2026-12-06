package dev.dijkstrazombies.bridge.field;

import dev.dijkstrazombies.core.field.CompletedField;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Lock-free atomic publication slot for a cluster's latest {@link CompletedField} with strict
 * freshness validation.
 */
public final class FieldSlot {
    private final AtomicReference<CompletedField> current = new AtomicReference<>();

    public void publish(CompletedField field) {
        current.set(Objects.requireNonNull(field, "field"));
    }

    public CompletedField getIfFresh(
            long gameTime,
            int expectedDimensionId,
            long expectedWorldEpoch,
            int maxAgeTicks) {
        CompletedField field = current.get();
        if (field == null) {
            return null;
        }
        return field.isFresh(gameTime, expectedDimensionId, expectedWorldEpoch, maxAgeTicks) ? field : null;
    }

    public CompletedField peekRaw() {
        return current.get();
    }

    public void clear() {
        current.set(null);
    }
}
