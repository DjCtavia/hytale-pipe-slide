package dev.pipeslide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.hypixel.hytale.server.core.asset.type.blocktype.config.Rotation;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.RotationTuple;
import java.util.List;
import java.util.Set;
import org.joml.Vector3d;
import org.joml.Vector3i;
import org.joml.Vector3ic;
import org.junit.jupiter.api.Test;

class PipeSidesTest {

    private static final Vector3i NORTH = new Vector3i(0, 0, -1);
    private static final Vector3i EAST = new Vector3i(1, 0, 0);
    private static final Vector3i SOUTH = new Vector3i(0, 0, 1);
    private static final Vector3i WEST = new Vector3i(-1, 0, 0);
    private static final Vector3i NORTH_EAST = new Vector3i(1, 0, -1);
    private static final Vector3i NORTH_WEST = new Vector3i(-1, 0, -1);
    private static final Vector3i SOUTH_EAST = new Vector3i(1, 0, 1);
    private static final Vector3i SOUTH_WEST = new Vector3i(-1, 0, 1);

    @Test
    void aStraightPipeIsOpenAtBothEnds() {
        assertSides(PipeSides.STRAIGHT, Rotation.None, NORTH, SOUTH);
        assertSides(PipeSides.STRAIGHT, Rotation.Ninety, WEST, EAST);
        assertSides(PipeSides.STRAIGHT, Rotation.OneEighty, NORTH, SOUTH);
        assertSides(PipeSides.STRAIGHT, Rotation.TwoSeventy, WEST, EAST);
    }

    // The corner of the test track has a rotation of 90 degrees and joins north and east in game.
    @Test
    void aCornerIsOpenOnTwoSidesNextToEachOther() {
        assertSides(PipeSides.CORNER, Rotation.None, SOUTH, EAST);
        assertSides(PipeSides.CORNER, Rotation.Ninety, EAST, NORTH);
        assertSides(PipeSides.CORNER, Rotation.OneEighty, NORTH, WEST);
        assertSides(PipeSides.CORNER, Rotation.TwoSeventy, WEST, SOUTH);
    }

    @Test
    void theHighEndOfASlopeLeadsToTheBlockAbove() {
        assertSides(PipeSides.SLOPE, Rotation.None, above(NORTH), SOUTH);
        assertSides(PipeSides.SLOPE, Rotation.Ninety, above(WEST), EAST);
        assertSides(PipeSides.SLOPE, Rotation.OneEighty, above(SOUTH), NORTH);
        assertSides(PipeSides.SLOPE, Rotation.TwoSeventy, above(EAST), WEST);
    }

    @Test
    void theSmoothPipeIsOpenOnTheSameSides() {
        assertSides(PipeSides.SMOOTH_STRAIGHT, Rotation.Ninety, WEST, EAST);
        assertSides(PipeSides.SMOOTH_CORNER, Rotation.Ninety, EAST, NORTH);
        assertSides(PipeSides.SMOOTH_SLOPE, Rotation.None, above(NORTH), SOUTH);
        assertSides(PipeSides.SMOOTH_DIAGONAL, Rotation.Ninety, NORTH_WEST, SOUTH_EAST);
        assertSides(PipeSides.SMOOTH_HALF_TURN_LEFT, Rotation.None, SOUTH, NORTH_WEST);
        assertSides(PipeSides.SMOOTH_HALF_TURN_RIGHT, Rotation.None, SOUTH, NORTH_EAST);
    }

    @Test
    void aDiagonalLeadsToTheBlocksThatTouchItsCorners() {
        assertSides(PipeSides.DIAGONAL, Rotation.None, NORTH_EAST, SOUTH_WEST);
        assertSides(PipeSides.DIAGONAL, Rotation.Ninety, NORTH_WEST, SOUTH_EAST);
    }

    @Test
    void theHighEndOfADiagonalSlopeLeadsToTheBlockAbove() {
        assertSides(PipeSides.DIAGONAL_SLOPE, Rotation.None, above(NORTH_EAST), SOUTH_WEST);
        assertSides(PipeSides.DIAGONAL_SLOPE, Rotation.Ninety, above(NORTH_WEST), SOUTH_EAST);
        assertSides(PipeSides.SMOOTH_DIAGONAL_SLOPE, Rotation.OneEighty, above(SOUTH_WEST), NORTH_EAST);
    }

    @Test
    void aHalfTurnJoinsASideAndACorner() {
        assertSides(PipeSides.HALF_TURN_RIGHT, Rotation.None, SOUTH, NORTH_EAST);
        assertSides(PipeSides.HALF_TURN_LEFT, Rotation.None, SOUTH, NORTH_WEST);
        assertSides(PipeSides.HALF_TURN_RIGHT, Rotation.OneEighty, NORTH, SOUTH_WEST);
        assertSides(PipeSides.HALF_TURN_LEFT, Rotation.Ninety, EAST, SOUTH_WEST);
    }

    // The south and the north-east are 135 degrees apart: halfway is 22.5 degrees south of east.
    @Test
    void theDistanceOfACornerDoesNotChooseTheSide() {
        PipeSides halfTurn = PipeSides.of(PipeSides.HALF_TURN_RIGHT, RotationTuple.NONE);

        assertEquals(SOUTH, halfTurn.towards(new Vector3d(0.917, 0, 0.4)));
        assertEquals(NORTH_EAST, halfTurn.towards(new Vector3d(0.94, 0, 0.34)));
    }

    @Test
    void onlyTheCornerOfTheSmoothPipeIsSmooth() {
        assertTrue(PipeSides.of(PipeSides.SMOOTH_CORNER, RotationTuple.NONE).isSmoothCorner());
        assertFalse(PipeSides.of(PipeSides.SMOOTH_STRAIGHT, RotationTuple.NONE).isSmoothCorner());
        assertFalse(PipeSides.of(PipeSides.CORNER, RotationTuple.NONE).isSmoothCorner());
    }

    @Test
    void anyOtherBlockHasNoOpenSides() {
        assertTrue(PipeSides.of("Rock_Stone", RotationTuple.NONE).isNone());
    }

    @Test
    void thePlayerLeavesByTheSideTheyLookTowards() {
        PipeSides corner = PipeSides.of(PipeSides.CORNER, RotationTuple.NONE);

        assertEquals(SOUTH, corner.towards(new Vector3d(0.2, -0.9, 0.5)));
        assertEquals(EAST, corner.towards(new Vector3d(0.2, 0, -0.9)));
    }

    // Looking down must not favour the low end of a slope.
    @Test
    void lookingUpOrDownDoesNotChooseTheSide() {
        PipeSides slope = PipeSides.of(PipeSides.SLOPE, RotationTuple.NONE);

        assertEquals(above(NORTH), slope.towards(new Vector3d(0, -0.9, -0.1)));
        assertEquals(SOUTH, slope.towards(new Vector3d(0, 0.9, 0.1)));
    }

    private static void assertSides(String blockTypeId, Rotation yaw, Vector3ic... expected) {
        List<Vector3ic> sides = PipeSides.of(blockTypeId, RotationTuple.of(yaw, Rotation.None)).open();

        assertEquals(2, sides.size());
        assertEquals(Set.of(expected), Set.copyOf(sides));
    }

    private static Vector3i above(Vector3ic side) {
        return new Vector3i(side).add(0, 1, 0);
    }
}
