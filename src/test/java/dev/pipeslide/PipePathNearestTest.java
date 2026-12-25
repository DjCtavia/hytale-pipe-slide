package dev.pipeslide;

import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("Path")
class PipePathNearestTest {

    private static final double TOLERANCE = 1e-9;

    /** 3 blocks towards +X, then 4 blocks towards +Z. */
    private final PipePath path = new PipePath(List.of(
            new Vector3d(0, 0, 0), new Vector3d(3, 0, 0), new Vector3d(3, 0, 4)));

    @Test
    void spotInTheMiddleOfASection() {
        PipeSpot spot = path.nearest(new Vector3d(1.5, 0, 0));

        assertVector(1, 0, 0, spot.direction());
        assertVector(0, 0, 0, spot.toPipe());
        assertEquals(0, spot.distance(), TOLERANCE);
        assertEquals(1.5, spot.distanceAlong(), TOLERANCE);
        assertFalse(spot.isPastEnd());
    }

    @Test
    void spotBesideThePipe() {
        PipeSpot spot = path.nearest(new Vector3d(3.5, 0, 2));

        assertVector(0, 0, 1, spot.direction());
        assertVector(-0.5, 0, 0, spot.toPipe());
        assertEquals(0.5, spot.distance(), TOLERANCE);
        assertEquals(5, spot.distanceAlong(), TOLERANCE);
    }

    @Test
    void outsideACornerFollowsTheNextSection() {
        PipeSpot spot = path.nearest(new Vector3d(3.5, 0, -0.5));

        assertVector(0, 0, 1, spot.direction());
        assertVector(-0.5, 0, 0.5, spot.toPipe());
        assertEquals(3, spot.distanceAlong(), TOLERANCE);
    }

    @Test
    void beforeTheStartStaysOnTheFirstPoint() {
        PipeSpot spot = path.nearest(new Vector3d(-2, 0, 0));

        assertVector(2, 0, 0, spot.toPipe());
        assertEquals(0, spot.distanceAlong(), TOLERANCE);
        assertFalse(spot.isPastEnd());
    }

    @Test
    void pastTheEndIsReported() {
        PipeSpot spot = path.nearest(new Vector3d(3, 0, 6));

        assertEquals(2, spot.distance(), TOLERANCE);
        assertEquals(7, spot.distanceAlong(), TOLERANCE);
        assertTrue(spot.isPastEnd());
    }

    @Test
    void reachingTheEndCountsAsPastIt() {
        assertTrue(path.nearest(new Vector3d(3, 0, 4)).isPastEnd());
    }

    @Test
    void thePositionIsNotChanged() {
        Vector3d position = new Vector3d(1, 2, 3);

        path.nearest(position);

        assertEquals(new Vector3d(1, 2, 3), position);
    }

    private static void assertVector(double x, double y, double z, Vector3dc actual) {
        assertTrue(actual.equals(new Vector3d(x, y, z), TOLERANCE), () -> "unexpected vector " + actual);
    }
}
