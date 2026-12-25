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
import org.junit.jupiter.api.Test;

class ConnectedPipesTest {

    private static final Vector3i NORTH = new Vector3i(0, 0, -1);
    private static final Vector3i EAST = new Vector3i(1, 0, 0);
    private static final Vector3i SOUTH = new Vector3i(0, 0, 1);

    private final Map<Vector3ic, List<Vector3ic>> openSides = new HashMap<>();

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
            openSides.clear();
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
    void aSideThePipeDoesNotHaveIsRejected() {
        place(0, 0, 0, PipeSides.STRAIGHT, Rotation.None);

        assertThrows(IllegalArgumentException.class, () -> pointsFrom(0, 0, 0, EAST));
    }

    private void placeSlopeBetweenTwoFloors() {
        place(0, 0, 2, PipeSides.STRAIGHT, Rotation.None);
        place(0, 0, 1, PipeSides.SLOPE, Rotation.None);
        place(0, 1, 0, PipeSides.STRAIGHT, Rotation.None);
    }

    private void place(int x, int y, int z, String blockTypeId, Rotation yaw) {
        openSides.put(new Vector3i(x, y, z),
                PipeSides.openSides(blockTypeId, RotationTuple.of(yaw, Rotation.None)));
    }

    private List<Vector3d> pointsFrom(int x, int y, int z, Vector3ic side) {
        return ConnectedPipes.pointsFrom(new Vector3i(x, y, z), side,
                block -> openSides.getOrDefault(block, List.of()));
    }

    private static void assertPoints(List<Vector3d> points, Vector3d... expected) {
        assertEquals(expected.length, points.size(), points::toString);
        for (int i = 0; i < expected.length; i++) {
            assertEquals(0, expected[i].distance(points.get(i)), 1e-9, points.toString());
        }
    }
}
