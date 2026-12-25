package dev.pipeslide;

import org.joml.Vector3d;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Tag("Path")
class PipePathTest {

    @Test
    void lengthAddsBothSidesOfACorner() {
        PipePath path = new PipePath(List.of(
                new Vector3d(0, 0, 0), new Vector3d(3, 0, 0), new Vector3d(3, 0, 4)));

        assertEquals(7, path.length(), 1e-9);
    }

    @Test
    void fewerThanTwoPointsIsRejected() {
        List<Vector3d> onePoint = List.of(new Vector3d());

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> new PipePath(onePoint));

        assertEquals("A pipe path needs at least 2 points, got 1", error.getMessage());
    }

    @Test
    void theSamePointTwiceInARowIsRejected() {
        List<Vector3d> points = List.of(new Vector3d(), new Vector3d());

        assertThrows(IllegalArgumentException.class, () -> new PipePath(points));
    }

    @Test
    void changingTheOriginalListAndPointsDoesNotChangeThePath() {
        Vector3d end = new Vector3d(2, 0, 0);
        List<Vector3d> points = new ArrayList<>(List.of(new Vector3d(), end));
        PipePath path = new PipePath(points);

        end.x = 10;
        points.add(new Vector3d(20, 0, 0));

        assertEquals(2, path.length(), 1e-9);
    }
}
