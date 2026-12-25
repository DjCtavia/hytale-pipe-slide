package dev.pipeslide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("Pose")
class HeadTurnTest {

    private static final double TICK_SECONDS = 1.0 / 30;
    private static final double TOLERANCE = 0.01;

    @Test
    void theHeadFollowsALookWithinReach() {
        assertEquals(Math.toRadians(60), after(1, 0, 60), TOLERANCE);
    }

    @Test
    void theHeadStopsWhereANeckWould() {
        assertEquals(Math.toRadians(90), after(1, 0, 130), TOLERANCE);
        assertEquals(Math.toRadians(-90), after(1, 0, -130), TOLERANCE);
    }

    @Test
    void lookingAcrossTheBackTurnsTheHeadThroughTheFront() {
        double offset = Math.toRadians(90);
        boolean passedTheFront = false;

        for (int tick = 0; tick < 60; tick++) {
            double next = HeadTurn.next(offset, Math.toRadians(-130), TICK_SECONDS);
            assertTrue(next <= offset, "never goes back");
            assertTrue(offset - next <= Math.toRadians(360) * TICK_SECONDS + TOLERANCE, "never snaps");
            passedTheFront |= Math.abs(next) < Math.toRadians(10);
            offset = next;
        }

        assertTrue(passedTheFront);
        assertEquals(Math.toRadians(-90), offset, TOLERANCE);
    }

    // Straight behind, both sides are as close: a tiny movement must not swing the head around.
    @Test
    void theHeadKeepsItsSideWhenLookingStraightBehind() {
        assertEquals(Math.toRadians(90), after(1, 90, -175), TOLERANCE);
        assertEquals(Math.toRadians(-90), after(1, -90, 175), TOLERANCE);
    }

    @Test
    void theShortestWayBetweenTwoAnglesIsUsed() {
        assertEquals(Math.toRadians(-20), HeadTurn.wrap(Math.toRadians(340)), 1e-9);
        assertEquals(Math.toRadians(170), HeadTurn.wrap(Math.toRadians(-190)), 1e-9);
    }

    @Test
    void theBodyTurnsSmoothlyIntoACorner() {
        double oneTick = HeadTurn.towards(0, Math.toRadians(90), TICK_SECONDS);

        assertTrue(oneTick > 0 && oneTick <= Math.toRadians(360) * TICK_SECONDS + 1e-9);
    }

    private static double after(double seconds, double fromDegrees, double lookDegrees) {
        double offset = Math.toRadians(fromDegrees);
        for (double time = 0; time < seconds; time += TICK_SECONDS) {
            offset = HeadTurn.next(offset, Math.toRadians(lookDegrees), TICK_SECONDS);
        }
        return offset;
    }
}
