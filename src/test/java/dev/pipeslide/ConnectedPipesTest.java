package dev.pipeslide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.hypixel.hytale.server.core.asset.type.blocktype.config.Rotation;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.RotationTuple;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.joml.Vector3d;
import org.joml.Vector3i;
import org.joml.Vector3ic;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("Connections")
class ConnectedPipesTest {

    private static final Vector3i NORTH = new Vector3i(0, 0, -1);
    private static final Vector3i EAST = new Vector3i(1, 0, 0);
    private static final Vector3i SOUTH = new Vector3i(0, 0, 1);

    private final Map<Vector3ic, PipeSides> pipes = new HashMap<>();

    @Test
    void theTestTrackIsFollowedAroundItsCorner() {
        for (int z = 237; z < 277; z++) {
            place(120, 155, z, PipeSides.STRAIGHT, Rotation.None);
        }
        place(120, 155, 277, PipeSides.CORNER, Rotation.Ninety);
        for (int x = 121; x <= 160; x++) {
            place(x, 155, 277, PipeSides.STRAIGHT, Rotation.Ninety);
        }

        assertPoints(pointsFrom(120, 155, 237, SOUTH), new Vector3d(120.5, 155.64, 237),
                new Vector3d(120.5, 155.64, 277.5), new Vector3d(161, 155.64, 277.5));
    }

    // Straight for a quarter of a block, then at 45 degrees.
    @Test
    void aSmoothCornerIsCut() {
        place(0, 0, 1, PipeSides.STRAIGHT, Rotation.None);
        placeCutCorner(0, 0, 0, Rotation.None);
        place(1, 0, 0, PipeSides.STRAIGHT, Rotation.Ninety);

        assertPoints(pointsFrom(0, 0, 1, NORTH), new Vector3d(0.5, 0.64, 2), new Vector3d(0.5, 0.64, 0.75),
                new Vector3d(0.75, 0.64, 0.5), new Vector3d(2, 0.64, 0.5));
    }

    // The climb starts half a player before the slope, which is before the end of the cut.
    @Test
    void aCutCornerBesideASlopeNeverLeadsBack() {
        place(0, 0, 1, PipeSides.STRAIGHT, Rotation.None);
        placeCutCorner(0, 0, 0, Rotation.None);
        place(1, 0, 0, PipeSides.SLOPE, Rotation.TwoSeventy);
        List<Vector3d> goingUp = List.of(new Vector3d(0.5, 0.64, 2), new Vector3d(0.5, 0.64, 0.75),
                new Vector3d(0.65, 0.64, 0.5), new Vector3d(1.65, 1.64, 0.5), new Vector3d(2, 1.64, 0.5));

        assertPoints(pointsFrom(0, 0, 1, NORTH), goingUp.toArray(Vector3d[]::new));
        assertPoints(pointsFrom(1, 0, 0, new Vector3i(-1, 0, 0)), goingUp.reversed().toArray(Vector3d[]::new));
    }

    // A track that ends against the side of a slope whose low end leads nowhere: only the way up goes on.
    @Test
    void aPlayerWhoLooksAcrossAPipeTakesTheWayThatGoesOn() {
        place(0, 0, 0, PipeSides.SLOPE, Rotation.None);
        place(0, 1, -1, PipeSides.STRAIGHT, Rotation.None);
        Vector3i northAndUp = new Vector3i(0, 1, -1);

        assertEquals(northAndUp, startSide(new Vector3d(1, 0, 0.3)));
        assertEquals(northAndUp, startSide(new Vector3d(1, 0, -0.3)));
        assertEquals(northAndUp, startSide(new Vector3d(0.3, -0.9, 0.1)));
    }

    @Test
    void aPlayerWhoLooksAtTheEndOfATrackHeadsForIt() {
        place(0, 0, 0, PipeSides.STRAIGHT, Rotation.None);
        place(0, 0, -1, PipeSides.STRAIGHT, Rotation.None);

        assertEquals(SOUTH, startSide(new Vector3d(0.5, 0, 0.8)));
        assertEquals(SOUTH, startSide(new Vector3d(0, -0.95, 0.2)));
    }

    @Test
    void whereBothWaysGoOnTheLookDecides() {
        place(0, 0, 1, PipeSides.STRAIGHT, Rotation.None);
        place(0, 0, 0, PipeSides.STRAIGHT, Rotation.None);
        place(0, 0, -1, PipeSides.STRAIGHT, Rotation.None);

        assertEquals(SOUTH, startSide(new Vector3d(1, 0, 0.1)));
        assertEquals(NORTH, startSide(new Vector3d(1, 0, -0.1)));
    }

    // Two blocks of a diagonal only touch by a corner.
    @Test
    void aDiagonalIsOneStraightLineBetweenTwoHalfTurns() {
        place(0, 0, 4, PipeSides.STRAIGHT, Rotation.None);
        place(0, 0, 3, PipeSides.HALF_TURN_RIGHT, Rotation.None);
        place(1, 0, 2, PipeSides.DIAGONAL, Rotation.None);
        place(2, 0, 1, PipeSides.DIAGONAL, Rotation.OneEighty);
        place(3, 0, 0, PipeSides.HALF_TURN_LEFT, Rotation.Ninety);
        place(4, 0, 0, PipeSides.STRAIGHT, Rotation.Ninety);

        assertPoints(pointsFrom(0, 0, 4, NORTH), new Vector3d(0.5, 0.64, 5), new Vector3d(0.5, 0.64, 3.5),
                new Vector3d(3.5, 0.64, 0.5), new Vector3d(5, 0.64, 0.5));
        assertPoints(pointsFrom(4, 0, 0, new Vector3i(-1, 0, 0)), new Vector3d(5, 0.64, 0.5),
                new Vector3d(3.5, 0.64, 0.5), new Vector3d(0.5, 0.64, 3.5), new Vector3d(0.5, 0.64, 5));
    }

    @Test
    void aDiagonalSlopeJoinsTheTwoFloorsBothWays() {
        place(0, 0, 3, PipeSides.STRAIGHT, Rotation.None);
        place(0, 0, 2, PipeSides.HALF_TURN_RIGHT, Rotation.None);
        place(1, 0, 1, PipeSides.DIAGONAL_SLOPE, Rotation.None);
        place(2, 1, 0, PipeSides.HALF_TURN_RIGHT, Rotation.OneEighty);
        place(2, 1, -1, PipeSides.STRAIGHT, Rotation.None);
        List<Vector3d> goingUp = List.of(new Vector3d(0.5, 0.64, 4), new Vector3d(0.5, 0.64, 2.5),
                new Vector3d(0.65, 0.64, 2.35), new Vector3d(1.65, 1.64, 1.35),
                new Vector3d(2.5, 1.64, 0.5), new Vector3d(2.5, 1.64, -1));

        assertPoints(pointsFrom(0, 0, 3, NORTH), goingUp.toArray(Vector3d[]::new));
        assertPoints(pointsFrom(2, 1, -1, SOUTH), goingUp.reversed().toArray(Vector3d[]::new));
    }

    @Test
    void aHalfTurnAtTheTopOfASlopeLeadsToADiagonal() {
        place(-1, 1, -1, PipeSides.DIAGONAL, Rotation.Ninety);
        place(0, 1, 0, PipeSides.HALF_TURN_LEFT, Rotation.None);
        place(0, 0, 1, PipeSides.SLOPE, Rotation.None);

        assertPoints(pointsFrom(0, 0, 1, new Vector3i(0, 1, -1)), new Vector3d(0.5, 0.64, 2),
                new Vector3d(0.5, 1.64, 1.35), new Vector3d(0.5, 1.64, 0.5), new Vector3d(-1, 1.64, -1));
    }

    @Test
    void bothKindsOfCornersJoinInOneRing() {
        place(0, 0, 0, PipeSides.CORNER, Rotation.None);
        placeCutCorner(1, 0, 0, Rotation.TwoSeventy);
        place(1, 0, 1, PipeSides.CORNER, Rotation.OneEighty);
        placeCutCorner(0, 0, 1, Rotation.Ninety);

        assertPoints(pointsFrom(0, 0, 0, EAST), new Vector3d(0.5, 0.64, 1), new Vector3d(0.5, 0.64, 0.5),
                new Vector3d(1.25, 0.64, 0.5), new Vector3d(1.5, 0.64, 0.75), new Vector3d(1.5, 0.64, 1.5),
                new Vector3d(0.75, 0.64, 1.5), new Vector3d(0.5, 0.64, 1.25), new Vector3d(0.5, 0.64, 1));
    }

    @Test
    void aSinglePipeGoesFromOneOfItsEndsToTheOther() {
        place(0, 0, 0, PipeSides.STRAIGHT, Rotation.None);

        assertPoints(pointsFrom(0, 0, 0, NORTH), new Vector3d(0.5, 0.64, 1), new Vector3d(0.5, 0.64, 0));
    }

    // The slope goes from z = 2 up to z = 1. The front of the player, 0.35 blocks ahead of their
    // middle, meets it first.
    @Test
    void theClimbStartsAndEndsEarlyByHalfThePlayersWidth() {
        placeSlopeBetweenTwoFloors();

        assertPoints(pointsFrom(0, 0, 2, NORTH), new Vector3d(0.5, 0.64, 3), new Vector3d(0.5, 0.64, 2.35),
                new Vector3d(0.5, 1.64, 1.35), new Vector3d(0.5, 1.64, 0));
    }

    @Test
    void theWayDownIsTheSameAsTheWayUp() {
        placeSlopeBetweenTwoFloors();

        assertPoints(pointsFrom(0, 1, 0, SOUTH), new Vector3d(0.5, 1.64, 0), new Vector3d(0.5, 1.64, 1.35),
                new Vector3d(0.5, 0.64, 2.35), new Vector3d(0.5, 0.64, 3));
    }

    @Test
    void twoSlopesInARowMakeOneStraightClimb() {
        place(0, 0, 3, PipeSides.STRAIGHT, Rotation.None);
        place(0, 0, 2, PipeSides.SLOPE, Rotation.None);
        place(0, 1, 1, PipeSides.SLOPE, Rotation.None);
        place(0, 2, 0, PipeSides.STRAIGHT, Rotation.None);

        assertPoints(pointsFrom(0, 0, 3, NORTH), new Vector3d(0.5, 0.64, 4), new Vector3d(0.5, 0.64, 3.35),
                new Vector3d(0.5, 2.64, 1.35), new Vector3d(0.5, 2.64, 0));
    }

    @Test
    void aPeakIsAsWideAsThePlayer() {
        place(0, 0, 3, PipeSides.STRAIGHT, Rotation.None);
        place(0, 0, 2, PipeSides.SLOPE, Rotation.None);
        place(0, 0, 1, PipeSides.SLOPE, Rotation.OneEighty);
        place(0, 0, 0, PipeSides.STRAIGHT, Rotation.None);

        assertPoints(pointsFrom(0, 0, 3, NORTH), new Vector3d(0.5, 0.64, 4), new Vector3d(0.5, 0.64, 3.35),
                new Vector3d(0.5, 1.64, 2.35), new Vector3d(0.5, 1.64, 1.65),
                new Vector3d(0.5, 0.64, 0.65), new Vector3d(0.5, 0.64, 0));
    }

    // The player touches both slopes at once, before their feet reach the bottom.
    @Test
    void theBottomOfAValleyIsTooNarrowToReach() {
        place(0, 1, 3, PipeSides.STRAIGHT, Rotation.None);
        place(0, 0, 2, PipeSides.SLOPE, Rotation.OneEighty);
        place(0, 0, 1, PipeSides.SLOPE, Rotation.None);
        place(0, 1, 0, PipeSides.STRAIGHT, Rotation.None);

        assertPoints(pointsFrom(0, 1, 3, NORTH), new Vector3d(0.5, 1.64, 4), new Vector3d(0.5, 1.64, 2.65),
                new Vector3d(0.5, 0.99, 2), new Vector3d(0.5, 1.64, 1.35), new Vector3d(0.5, 1.64, 0));
    }

    // Decimal rounding depends on the height, and must not separate two pipes that join.
    @Test
    void aSlopeJoinsTheFloorAboveAtAnyHeight() {
        for (int y = 0; y < 320; y++) {
            pipes.clear();
            place(0, y, 1, PipeSides.SLOPE, Rotation.None);
            place(0, y + 1, 0, PipeSides.STRAIGHT, Rotation.None);

            assertEquals(0, pointsFrom(0, y, 1, new Vector3i(0, 1, -1)).getLast().z, 1e-9, "height " + y);
        }
    }

    @Test
    void aPipeAlongsideIsNotFollowed() {
        place(0, 0, 0, PipeSides.STRAIGHT, Rotation.None);
        place(0, 0, 1, PipeSides.STRAIGHT, Rotation.None);
        // Across the end of the pipe: the two do not join.
        place(0, 0, 2, PipeSides.STRAIGHT, Rotation.Ninety);

        assertPoints(pointsFrom(0, 0, 0, SOUTH), new Vector3d(0.5, 0.64, 0), new Vector3d(0.5, 0.64, 2));
    }

    @Test
    void aClosedRingIsFollowedOnceBackToItsStart() {
        place(0, 0, 0, PipeSides.CORNER, Rotation.None);
        place(1, 0, 0, PipeSides.CORNER, Rotation.TwoSeventy);
        place(1, 0, 1, PipeSides.CORNER, Rotation.OneEighty);
        place(0, 0, 1, PipeSides.CORNER, Rotation.Ninety);

        assertPoints(pointsFrom(0, 0, 0, EAST), new Vector3d(0.5, 0.64, 1), new Vector3d(0.5, 0.64, 0.5),
                new Vector3d(1.5, 0.64, 0.5), new Vector3d(1.5, 0.64, 1.5), new Vector3d(0.5, 0.64, 1.5),
                new Vector3d(0.5, 0.64, 1));
    }

    @Test
    void theLongestPathHas256Pipes() {
        for (int z = 0; z < 300; z++) {
            place(0, 0, z, PipeSides.STRAIGHT, Rotation.None);
        }

        assertPoints(pointsFrom(0, 0, 0, SOUTH), new Vector3d(0.5, 0.64, 0), new Vector3d(0.5, 0.64, 256));
    }

    @Test
    void thePathRunsAlongTheTopOfTheBar() {
        place(0, 0, 1, PipeSides.STRAIGHT, Rotation.None, 0.9);
        place(0, 0, 0, PipeSides.SLOPE, Rotation.None, 0.9);

        assertPoints(pointsFrom(0, 0, 1, NORTH), new Vector3d(0.5, 0.9, 2), new Vector3d(0.5, 0.9, 1.35),
                new Vector3d(0.5, 1.9, 0.35), new Vector3d(0.5, 1.9, 0));
    }

    @Test
    void barsOfTwoHeightsJoin() {
        place(0, 0, 1, PipeSides.STRAIGHT, Rotation.None, 0.64);
        place(0, 0, 0, PipeSides.STRAIGHT, Rotation.None, 0.9);

        assertPoints(pointsFrom(0, 0, 1, NORTH), new Vector3d(0.5, 0.64, 2), new Vector3d(0.5, 0.64, 1.5),
                new Vector3d(0.5, 0.9, 0.5), new Vector3d(0.5, 0.9, 0));
    }

    // Both slopes end on the same edge, so the higher one decides.
    @Test
    void slopesOfTwoHeightsMakeOneClimb() {
        place(0, 0, 1, PipeSides.SLOPE, Rotation.None, 0.64);
        place(0, 1, 0, PipeSides.SLOPE, Rotation.None, 0.9);

        assertPoints(pointsFrom(0, 0, 1, new Vector3i(0, 1, -1)), new Vector3d(0.5, 0.64, 2),
                new Vector3d(0.5, 1.9, 1.35), new Vector3d(0.5, 2.9, 0.35), new Vector3d(0.5, 2.9, 0));
    }

    @Test
    void aRingWithBarsOfTwoHeightsIsStillClosed() {
        place(0, 0, 0, PipeSides.CORNER, Rotation.None, 0.9);
        place(1, 0, 0, PipeSides.CORNER, Rotation.TwoSeventy);
        place(1, 0, 1, PipeSides.CORNER, Rotation.OneEighty);
        place(0, 0, 1, PipeSides.CORNER, Rotation.Ninety);

        List<Vector3d> points = pointsFrom(0, 0, 0, EAST);

        assertEquals(points.getFirst(), points.getLast());
    }

    @Test
    void aSideThePipeDoesNotHaveIsRejected() {
        place(0, 0, 0, PipeSides.STRAIGHT, Rotation.None);

        assertThrows(IllegalArgumentException.class, () -> pointsFrom(0, 0, 0, EAST));
    }

    private void placeSlopeBetweenTwoFloors() {
        place(0, 0, 2, PipeSides.STRAIGHT, Rotation.None);
        place(0, 0, 1, PipeSides.SLOPE, Rotation.None);
        place(0, 1, 0, PipeSides.STRAIGHT, Rotation.None);
    }

    private void place(int x, int y, int z, String shape, Rotation yaw) {
        place(x, y, z, shape, yaw, 0.64);
    }

    private void place(int x, int y, int z, String shape, Rotation yaw, double barTop) {
        pipes.put(new Vector3i(x, y, z),
                PipeSides.of(shape, RotationTuple.of(yaw, Rotation.None), barTop, 0));
    }

    private Vector3ic startSide(Vector3d look) {
        return ConnectedPipes.startSide(new Vector3i(), look, block -> pipes.getOrDefault(block, PipeSides.NONE));
    }

    private void placeCutCorner(int x, int y, int z, Rotation yaw) {
        pipes.put(new Vector3i(x, y, z),
                PipeSides.of(PipeSides.CORNER, RotationTuple.of(yaw, Rotation.None), 0.64, 0.25));
    }

    private List<Vector3d> pointsFrom(int x, int y, int z, Vector3ic side) {
        return PathPoints.along(ConnectedPipes.stepsFrom(new Vector3i(x, y, z), side,
                block -> pipes.getOrDefault(block, PipeSides.NONE)));
    }

    private static void assertPoints(List<Vector3d> points, Vector3d... expected) {
        assertEquals(expected.length, points.size(), points::toString);
        for (int i = 0; i < expected.length; i++) {
            assertEquals(0, expected[i].distance(points.get(i)), 1e-9, points.toString());
        }
    }
}
