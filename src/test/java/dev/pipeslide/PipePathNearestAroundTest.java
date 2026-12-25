package dev.pipeslide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.joml.Vector3d;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("Path")
class PipePathNearestAroundTest {

    private static final double TOLERANCE = 1e-9;

    /** 40 blocks towards +Z, one across, and 40 back: the two long parts are one block apart. */
    private final PipePath uTurn = new PipePath(List.of(
            new Vector3d(0, 0, 0), new Vector3d(0, 0, 40), new Vector3d(1, 0, 40), new Vector3d(1, 0, 0)));

    /** A square ring of 10 blocks a side, which starts in the middle of one. */
    private final PipePath ring = new PipePath(List.of(
            new Vector3d(5, 0, 0), new Vector3d(10, 0, 0), new Vector3d(10, 0, 10),
            new Vector3d(0, 0, 10), new Vector3d(0, 0, 0), new Vector3d(5, 0, 0)));

    @Test
    void aPlayerGoingWideStaysOnTheirSideOfAUTurn() {
        PipeSpot spot = uTurn.nearestAround(new Vector3d(0.6, 0, 20), 19.5);

        assertEquals(20, spot.distanceAlong(), TOLERANCE);
        assertEquals(new Vector3d(0, 0, 1), spot.direction());
    }

    @Test
    void theUTurnIsNotCutShortNearItsEnd() {
        PipeSpot spot = uTurn.nearestAround(new Vector3d(0.6, 0, 37.5), 37);

        assertEquals(37.5, spot.distanceAlong(), TOLERANCE);
    }

    @Test
    void theUTurnIsTaken() {
        PipeSpot spot = uTurn.nearestAround(new Vector3d(1, 0, 39), 41);

        assertEquals(42, spot.distanceAlong(), TOLERANCE);
        assertEquals(new Vector3d(0, 0, -1), spot.direction());
    }

    // The positions that a lag spike held back can all arrive at once.
    @Test
    void aPlayerWhoJumpedFarAheadIsFoundAgain() {
        PipeSpot spot = uTurn.nearestAround(new Vector3d(0, 0, 30), 10);

        assertEquals(30, spot.distanceAlong(), TOLERANCE);
    }

    @Test
    void aRingGoesOnPastItsJoint() {
        PipeSpot before = ring.nearestAround(new Vector3d(4.8, 0, 0.3), 39.5);
        PipeSpot onTheJoint = ring.nearestAround(new Vector3d(5, 0, 0), 39.8);
        PipeSpot after = ring.nearestAround(new Vector3d(5.4, 0, 0.3), 39.8);

        assertEquals(39.8, before.distanceAlong(), TOLERANCE);
        assertFalse(onTheJoint.isPastEnd());
        assertEquals(0.4, after.distanceAlong(), TOLERANCE);
        assertFalse(after.isPastEnd());
    }

    // The aim runs ahead of the player: past the joint, it is still counted in the lap before.
    @Test
    void aRingIsFollowedAcrossItsJointInBothDirections() {
        assertEquals(1, ring.nearestAround(new Vector3d(6, 0, 0), 41).distanceAlong(), TOLERANCE);
        assertEquals(39, ring.nearestAround(new Vector3d(4, 0, 0), 0.5).distanceAlong(), TOLERANCE);
    }

    @Test
    void theEndOfAnOpenPathIsStillReported() {
        assertTrue(uTurn.nearestAround(new Vector3d(1, 0, -0.5), 80.5).isPastEnd());
        assertFalse(uTurn.nearestAround(new Vector3d(1, 0, 0.5), 80).isPastEnd());
    }
}
