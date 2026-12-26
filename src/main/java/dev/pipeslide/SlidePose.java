package dev.pipeslide;

import com.hypixel.hytale.math.vector.Rotation3f;
import org.joml.Vector3dc;

/**
 * Where the body and head of a sliding player point: the body along the pipe, the head where they look.
 * The server only has one look per player, so the real one is kept here while a turned head is shown.
 */
final class SlidePose {

    // In the balance animation (Balance.blockyanim) the chest faces the right of the way ahead.
    private static final double CHEST_FROM_BODY = Math.toRadians(-90);
    private static final double PITCH_REACH = Math.toRadians(45);

    private boolean isStarted;
    private double bodyYaw;
    private double headOffset;
    private double headPitch;
    private float lookYaw;
    private float lookPitch;
    private float shownYaw;
    private float shownPitch;

    /** Turns the body and the head one step further. Both rotations are changed. */
    void update(Rotation3f body, Rotation3f head, Vector3dc pipeDirection, double dtSeconds) {
        // The client only sends its look when it changes: otherwise this is still the one shown last.
        if (!isShown(head)) {
            lookYaw = head.yaw();
            lookPitch = head.pitch();
        }

        double pipeYaw = Math.atan2(-pipeDirection.x(), -pipeDirection.z());
        if (!isStarted) {
            isStarted = true;
            bodyYaw = pipeYaw;
        }

        bodyYaw = HeadTurn.towards(bodyYaw, bodyYaw + HeadTurn.wrap(pipeYaw - bodyYaw), dtSeconds);

        double chestYaw = bodyYaw + CHEST_FROM_BODY;
        headOffset = HeadTurn.next(headOffset, lookYaw - chestYaw, dtSeconds);
        headPitch = HeadTurn.towards(headPitch, Math.clamp(lookPitch, -PITCH_REACH, PITCH_REACH), dtSeconds);

        shownYaw = (float) HeadTurn.wrap(chestYaw + headOffset);
        shownPitch = (float) headPitch;

        body.setYaw((float) HeadTurn.wrap(bodyYaw));
        head.setYaw(shownYaw);
        head.setPitch(shownPitch);
    }

    /** Where the player really looks, and not the head the others see. */
    float lookYaw(Rotation3f head) {
        return isShown(head) ? lookYaw : head.yaw();
    }

    private boolean isShown(Rotation3f head) {
        return isStarted && head.yaw() == shownYaw && head.pitch() == shownPitch;
    }

    /** Gives the player's real look back, so that the next slide starts the way they look. */
    void restoreLook(Rotation3f head) {
        if (!isShown(head)) {
            return;
        }
        head.setYaw(lookYaw);
        head.setPitch(lookPitch);
    }
}
