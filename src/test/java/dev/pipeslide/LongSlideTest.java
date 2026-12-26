package dev.pipeslide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.hypixel.hytale.server.core.asset.type.blocktype.config.Rotation;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.RotationTuple;
import java.util.HashMap;
import java.util.Map;
import org.joml.Vector3d;
import org.joml.Vector3i;
import org.joml.Vector3ic;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Slides on tracks longer than the pipes a path can hold. */
@Tag("Slide")
class LongSlideTest {

    // At 18 blocks per second and 30 ticks per second.
    private static final double BLOCKS_PER_TICK = 0.6;
    private static final Vector3i SOUTH = new Vector3i(0, 0, 1);

    private final Map<Vector3ic, PipeSides> pipes = new HashMap<>();
    private final Vector3d position = new Vector3d();

    @Test
    void aLineIsFollowedToItsEnd() {
        placeLine(0, 1000);
        PipeSlide slide = startAtOrigin();

        assertEquals(1000, slideFor(slide, 2000), 1);
        assertEquals(1000, position.z, 1);
    }

    @Test
    void aRingLongerThanAPathHasNoEnd() {
        placeRing(150);
        PipeSlide slide = startAtOrigin();

        assertEquals(5000, slideFor(slide, 5000), 1);
    }

    // Rows side by side: the player must stay on theirs when the path changes.
    @Test
    void rowsSideBySideAreNotMixedUp() {
        int rows = 40;
        int rowLength = 30;
        placeRowsSideBySide(rows, rowLength);
        PipeSlide slide = startAtOrigin();

        slideFor(slide, 5000);

        assertEquals(rows - 0.5, position.x, 1e-6);
    }

    @Test
    void breakingThePipesBehindDoesNotEndTheSlide() {
        placeLine(0, 600);
        PipeSlide slide = startAtOrigin();
        slideFor(slide, 200);
        pipes.keySet().removeIf(pipe -> pipe.z() < 200);

        slideFor(slide, 2000);

        assertEquals(600, position.z, 1);
    }

    @Test
    void pipesPlacedAheadDuringTheSlideAreFollowed() {
        placeLine(0, 100);
        PipeSlide slide = startAtOrigin();
        slideFor(slide, 60);
        placeLine(100, 300);

        slideFor(slide, 2000);

        assertEquals(300, position.z, 1);
    }

    private void placeLine(int fromZ, int toZ) {
        for (int z = fromZ; z < toZ; z++) {
            place(0, z, PipeSides.STRAIGHT, Rotation.None);
        }
    }

    /** A square that starts at the origin, going south. */
    private void placeRing(int side) {
        for (int i = 0; i < side; i++) {
            place(0, i, PipeSides.STRAIGHT, Rotation.None);
            place(side + 1, i, PipeSides.STRAIGHT, Rotation.None);
            place(i + 1, side, PipeSides.STRAIGHT, Rotation.Ninety);
            place(i + 1, -1, PipeSides.STRAIGHT, Rotation.Ninety);
        }
        place(0, side, PipeSides.CORNER, Rotation.Ninety);
        place(side + 1, side, PipeSides.CORNER, Rotation.OneEighty);
        place(side + 1, -1, PipeSides.CORNER, Rotation.TwoSeventy);
        place(0, -1, PipeSides.CORNER, Rotation.None);
    }

    /** Rows one block apart, joined by turns at alternate ends. */
    private void placeRowsSideBySide(int rows, int rowLength) {
        for (int row = 0; row < rows; row++) {
            for (int z = 0; z < rowLength; z++) {
                place(row, z, PipeSides.STRAIGHT, Rotation.None);
            }
            boolean goesSouth = row % 2 == 0;
            if (row < rows - 1) {
                int turnZ = goesSouth ? rowLength : -1;
                place(row, turnZ, PipeSides.CORNER, goesSouth ? Rotation.Ninety : Rotation.None);
                place(row + 1, turnZ, PipeSides.CORNER, goesSouth ? Rotation.OneEighty : Rotation.TwoSeventy);
            }
        }
    }

    private void place(int x, int z, String shape, Rotation yaw) {
        pipes.put(new Vector3i(x, 0, z), PipeSides.of(shape, RotationTuple.of(yaw, Rotation.None), 0.64, 0));
    }

    private PipeSides sidesAt(Vector3ic block) {
        return pipes.getOrDefault(block, PipeSides.NONE);
    }

    private PipeSlide startAtOrigin() {
        position.set(0.5, 0.64, 0);
        return new PipeSlide(PipeTrack.from(new Vector3i(), SOUTH, this::sidesAt),
                SlideSettings.DEFAULT.maxSpeed(), SlideSettings.DEFAULT);
    }

    /** Slides until the end or for a distance, and returns the distance covered. */
    private double slideFor(PipeSlide slide, double blocks) {
        double covered = 0;
        while (covered < blocks) {
            if (slide.isNearTheEnd()) {
                slide.lookFurther(this::sidesAt);
            }
            PipeSpot spot = slide.follow(position);
            if (spot.endsSlide()) {
                return covered;
            }
            assertTrue(spot.distance() < 1, "the player is thrown to another spot at " + position);
            position.add(spot.toPipe()).add(new Vector3d(spot.direction()).mul(BLOCKS_PER_TICK));
            covered += BLOCKS_PER_TICK;
        }
        PipeSpot last = slide.follow(position);
        assertFalse(last.endsSlide());
        assertFalse(last.needsCarrier());
        return covered;
    }
}
