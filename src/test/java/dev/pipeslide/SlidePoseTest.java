package dev.pipeslide;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.hypixel.hytale.math.vector.Rotation3f;
import org.joml.Vector3d;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("Pose")
class SlidePoseTest {

    private static final double TICK_SECONDS = 1.0 / 30;
    // Hytale: a yaw of 0 looks north, and it grows towards the west.
    private static final Vector3d NORTH = new Vector3d(0, 0, -1);
    private static final Vector3d WEST = new Vector3d(-1, 0, 0);

    private final SlidePose pose = new SlidePose();
    private final Rotation3f body = new Rotation3f();
    private final Rotation3f head = new Rotation3f();

    @Test
    void theBodyStaysAlongThePipeWhereverThePlayerLooks() {
        look(-70, 0);

        slide(NORTH, 60);

        assertDegrees(0, body.yaw());
        assertDegrees(-70, head.yaw());
    }

    // Left of a slide to the north, behind the chest: the nearest the head can get is straight ahead.
    @Test
    void theHeadStopsStraightAheadWhenThePlayerLooksBehindTheirChest() {
        look(60, 0);

        slide(NORTH, 60);

        assertDegrees(0, head.yaw());
    }

    @Test
    void theBodyFollowsACorner() {
        slide(NORTH, 5);
        slide(WEST, 60);

        assertDegrees(90, body.yaw());
    }

    @Test
    void theHeadDoesNotTipOverBackwards() {
        look(0, 89);

        slide(NORTH, 60);

        assertDegrees(45, head.pitch());
    }

    @Test
    void theRealLookComesBackAtTheEnd() {
        look(60, 80);
        slide(NORTH, 60);

        pose.restoreLook(head);

        assertDegrees(60, head.yaw());
        assertDegrees(80, head.pitch());
    }

    @Test
    void theRealLookIsStillKnownWhileTheHeadIsTurned() {
        assertDegrees(0, pose.lookYaw(head));
        look(170, 0);
        slide(new Vector3d(0, 0, -1), 30);

        assertDegrees(170, pose.lookYaw(head));
    }

    private void look(double yawDegrees, double pitchDegrees) {
        head.setYaw((float) Math.toRadians(yawDegrees));
        head.setPitch((float) Math.toRadians(pitchDegrees));
    }

    private void slide(Vector3d direction, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            pose.update(body, head, direction, TICK_SECONDS);
        }
    }

    private static void assertDegrees(double expected, float radians) {
        assertEquals(expected, Math.toDegrees(radians), 0.5);
    }
}
