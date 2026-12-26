package dev.pipeslide;

import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * The last pushes sent to a player, oldest first: those they may not have felt yet.
 * A ring of vectors created once, so that adding a push every tick creates nothing.
 */
public final class RecentPushes {

    private final Vector3d[] velocities;
    private final double[] dtSeconds;
    private int oldest;
    private int size;
    private double durationSeconds;

    /** @param capacity pushes kept at most */
    public RecentPushes(int capacity) {
        velocities = new Vector3d[capacity];
        dtSeconds = new double[capacity];
        for (int slot = 0; slot < capacity; slot++) {
            velocities[slot] = new Vector3d();
        }
    }

    /** Copies the velocity. When full, the oldest push is forgotten. */
    public void add(Vector3dc velocity, double pushDtSeconds) {
        if (size == velocities.length) {
            removeOldest();
        }
        int slot = slotOf(size);
        velocities[slot].set(velocity);
        dtSeconds[slot] = pushDtSeconds;
        durationSeconds += pushDtSeconds;
        size++;
    }

    /** Keeps the newest pushes that together last at least the round trip, and no more. */
    public void dropOlderThan(double roundTripSeconds) {
        while (size > 0 && durationSeconds - dtSeconds[oldest] >= roundTripSeconds) {
            removeOldest();
        }
    }

    /** Adds to {@code position} the movement these pushes will cause, and returns it. */
    public Vector3d addMovementTo(Vector3d position) {
        for (int index = 0; index < size; index++) {
            int slot = slotOf(index);
            position.fma(dtSeconds[slot], velocities[slot]);
        }
        return position;
    }

    public int size() {
        return size;
    }

    /** How long the remembered pushes last together. */
    public double durationSeconds() {
        return durationSeconds;
    }

    /** Index 0 is the oldest push. */
    public Vector3dc velocity(int index) {
        return velocities[slotOf(index)];
    }

    /** The same pushes, which no longer change with these. */
    public RecentPushes copy() {
        RecentPushes copy = new RecentPushes(velocities.length);
        for (int index = 0; index < size; index++) {
            copy.add(velocity(index), dtSeconds[slotOf(index)]);
        }
        return copy;
    }

    private int slotOf(int index) {
        return (oldest + index) % velocities.length;
    }

    private void removeOldest() {
        durationSeconds -= dtSeconds[oldest];
        oldest = slotOf(1);
        size--;
        if (size == 0) {
            // Without pushes nothing must remain, not even what rounding left behind.
            durationSeconds = 0;
        }
    }
}
