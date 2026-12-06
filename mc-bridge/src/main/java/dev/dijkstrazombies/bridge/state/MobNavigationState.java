package dev.dijkstrazombies.bridge.state;

import java.util.Objects;

/**
 * Ephemeral per-mob navigation state attached in memory without NBT serialization.
 */
public final class MobNavigationState {
    public static final int MAX_RESERVATIONS = 12;

    private final int[] reservedCells = new int[MAX_RESERVATIONS];
    private long lastFieldId;
    private int reservedCount;
    private long reservationExpiryTick;
    private long lastRepathTick;
    private float activePathCost = Float.POSITIVE_INFINITY;
    private int stuckTicks;
    private long externalShiftTick;
    private int hysteresisCounter;

    public long lastFieldId() {
        return lastFieldId;
    }

    public void setLastFieldId(long lastFieldId) {
        this.lastFieldId = lastFieldId;
    }

    public int[] reservedCells() {
        return reservedCells;
    }

    public int reservedCount() {
        return reservedCount;
    }

    public long reservationExpiryTick() {
        return reservationExpiryTick;
    }

    public boolean isReservationExpired(long gameTime) {
        return reservedCount > 0 && gameTime >= reservationExpiryTick;
    }

    public long lastRepathTick() {
        return lastRepathTick;
    }

    public void setLastRepathTick(long lastRepathTick) {
        this.lastRepathTick = lastRepathTick;
    }

    public float activePathCost() {
        return activePathCost;
    }

    public void setActivePathCost(float activePathCost) {
        this.activePathCost = activePathCost;
    }

    public int stuckTicks() {
        return stuckTicks;
    }

    public void setStuckTicks(int stuckTicks) {
        this.stuckTicks = stuckTicks;
    }

    public void incrementStuckTicks() {
        this.stuckTicks++;
    }

    public long externalShiftTick() {
        return externalShiftTick;
    }

    public void setExternalShiftTick(long externalShiftTick) {
        this.externalShiftTick = externalShiftTick;
    }

    public int hysteresisCounter() {
        return hysteresisCounter;
    }

    public void setHysteresisCounter(int hysteresisCounter) {
        this.hysteresisCounter = hysteresisCounter;
    }

    public void setReservations(int[] cells, int count, long expiryTick) {
        Objects.requireNonNull(cells, "cells");
        int capped = Math.min(Math.max(0, count), Math.min(cells.length, MAX_RESERVATIONS));
        if (capped > 0) {
            System.arraycopy(cells, 0, reservedCells, 0, capped);
        }
        this.reservedCount = capped;
        this.reservationExpiryTick = expiryTick;
    }

    public void clearReservations() {
        this.reservedCount = 0;
        this.reservationExpiryTick = 0L;
    }

    public void reset() {
        this.lastFieldId = 0L;
        this.reservedCount = 0;
        this.reservationExpiryTick = 0L;
        this.lastRepathTick = 0L;
        this.activePathCost = Float.POSITIVE_INFINITY;
        this.stuckTicks = 0;
        this.externalShiftTick = 0L;
        this.hysteresisCounter = 0;
    }
}
