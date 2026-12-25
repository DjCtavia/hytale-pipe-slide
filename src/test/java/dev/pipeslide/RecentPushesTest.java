package dev.pipeslide;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.joml.Vector3d;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("Lag")
class RecentPushesTest {

    // Multiples of 1/32 are exact in binary, so the durations add up without rounding.
    private static final double TICK_SECONDS = 1.0 / 32;
    private static final double ROUND_TRIP_SECONDS = 5.0 / 32;

    private final RecentPushes pushes = new RecentPushes(10);

    @Test
    void keepsOnlyThePushesOfTheLastRoundTrip() {
        for (int tick = 1; tick <= 100; tick++) {
            pushes.add(new Vector3d(tick, 0, 0), TICK_SECONDS);
            pushes.dropOlderThan(ROUND_TRIP_SECONDS);
        }

        assertEquals(5, pushes.size());
        assertEquals(ROUND_TRIP_SECONDS, pushes.durationSeconds());
        assertEquals(new Vector3d(96, 0, 0), pushes.velocity(0));
        assertEquals(new Vector3d(100, 0, 0), pushes.velocity(4));
    }

    @Test
    void neverHoldsMoreThanItsCapacity() {
        for (int tick = 1; tick <= 25; tick++) {
            pushes.add(new Vector3d(tick, 0, 0), TICK_SECONDS);
        }

        assertEquals(10, pushes.size());
        assertEquals(new Vector3d(16, 0, 0), pushes.velocity(0));
    }

    @Test
    void keepsItsOwnCopyOfAVelocity() {
        Vector3d velocity = new Vector3d(1, 2, 3);
        pushes.add(velocity, TICK_SECONDS);

        velocity.set(9, 9, 9);

        assertEquals(new Vector3d(1, 2, 3), pushes.velocity(0));
    }

    @Test
    void movesAPositionByWhatThePlayerHasNotFeltYet() {
        pushes.add(new Vector3d(16, 0, 0), TICK_SECONDS);
        pushes.add(new Vector3d(0, 0, 32), TICK_SECONDS);

        Vector3d position = pushes.addMovementTo(new Vector3d(1, 2, 3));

        assertEquals(new Vector3d(1.5, 2, 4), position);
    }

    @Test
    void aCopyDoesNotChangeWithTheOriginal() {
        pushes.add(new Vector3d(1, 0, 0), TICK_SECONDS);
        RecentPushes copy = pushes.copy();

        pushes.add(new Vector3d(2, 0, 0), TICK_SECONDS);

        assertEquals(1, copy.size());
        assertEquals(TICK_SECONDS, copy.durationSeconds());
        assertEquals(new Vector3d(1, 0, 0), copy.velocity(0));
    }
}
