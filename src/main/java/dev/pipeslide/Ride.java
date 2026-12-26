package dev.pipeslide;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/** The part of a slide where lag would have thrown the player off, so that a {@link Carrier} takes them along. */
final class Ride {

    private final Ref<EntityStore> carrier;
    private final Vector3d position;
    private boolean isSeated;
    private boolean hasLetGo;
    private boolean isLaunched;
    private boolean isJump;

    /** @param position on the pipe, where the carrier is; changed as it moves */
    Ride(Ref<EntityStore> carrier, Vector3d position) {
        this.carrier = carrier;
        this.position = position;
    }

    Ref<EntityStore> carrier() {
        return carrier;
    }

    /** Where the carrier is. The ride's own vector, moved by the caller. */
    Vector3d position() {
        return position;
    }

    /** Whether the player is on the carrier. Until then they are still pushed. */
    boolean isSeated() {
        return isSeated;
    }

    void seat() {
        isSeated = true;
    }

    /** The player is off the carrier, and only their momentum is left to give. */
    void letGo(boolean isJumping) {
        hasLetGo = true;
        isJump = isJumping;
    }

    boolean hasLetGo() {
        return hasLetGo;
    }

    boolean isJump() {
        return isJump;
    }

    boolean isLaunched() {
        return isLaunched;
    }

    /** Notes that the first push of a jump was sent. */
    void rememberLaunch() {
        isLaunched = true;
    }
}
