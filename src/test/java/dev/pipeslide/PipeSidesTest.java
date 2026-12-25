package dev.pipeslide;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
    void anyOtherBlockHasNoOpenSides() {
        assertEquals(List.of(), PipeSides.openSides("Rock_Stone", RotationTuple.NONE));
    }

    @Test
    void thePlayerLeavesByTheSideTheyLookTowards() {
        List<Vector3ic> corner = PipeSides.openSides(PipeSides.CORNER, RotationTuple.NONE);

        assertEquals(SOUTH, PipeSides.sideTowards(corner, new Vector3d(0.2, -0.9, 0.5)));
        assertEquals(EAST, PipeSides.sideTowards(corner, new Vector3d(0.2, 0, -0.9)));
    }

    // Looking down must not favour the low end of a slope.
    @Test
    void lookingUpOrDownDoesNotChooseTheSide() {
        List<Vector3ic> slope = PipeSides.openSides(PipeSides.SLOPE, RotationTuple.NONE);

        assertEquals(above(NORTH), PipeSides.sideTowards(slope, new Vector3d(0, -0.9, -0.1)));
        assertEquals(SOUTH, PipeSides.sideTowards(slope, new Vector3d(0, 0.9, 0.1)));
    }

    private static void assertSides(String blockTypeId, Rotation yaw, Vector3ic... expected) {
        List<Vector3ic> sides = PipeSides.openSides(blockTypeId, RotationTuple.of(yaw, Rotation.None));

        assertEquals(2, sides.size());
        assertEquals(Set.of(expected), Set.copyOf(sides));
    }

    private static Vector3i above(Vector3ic side) {
        return new Vector3i(side).add(0, 1, 0);
    }
}
