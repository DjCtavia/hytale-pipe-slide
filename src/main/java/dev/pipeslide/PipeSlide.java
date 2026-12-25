package dev.pipeslide;

import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/** Marks a player as sliding and holds the state of the slide. */
public final class PipeSlide implements Component<EntityStore> {

    /** Set by the plugin's setup. */
    public static ComponentType<EntityStore, PipeSlide> TYPE;

    private final PipePath path;
    private double speedBlocksPerSecond;
    // Reused every tick for the push, to avoid creating a vector each time.
    private final Vector3d pushVelocity = new Vector3d();
    // Reused every tick, like the push.
    private final Vector3d holdVelocity = new Vector3d();
    private final RecentPushes recentPushes;
    // Reused every tick, so that predicting never touches the player's real position.
    private final Vector3d predictedPosition = new Vector3d();

    private final Vector3d pipeDirection;
    private final SlidePose pose = new SlidePose();

    public PipeSlide(PipePath path, double speedBlocksPerSecond) {
        this(path, speedBlocksPerSecond, new RecentPushes(SlideConfig.MAX_RECENT_PUSHES));
    }

    private PipeSlide(PipePath path, double speedBlocksPerSecond, RecentPushes recentPushes) {
        this.path = path;
        this.speedBlocksPerSecond = speedBlocksPerSecond;
        this.recentPushes = recentPushes;
        this.pipeDirection = path.startDirection();
    }

    public RecentPushes recentPushes() {
        return recentPushes;
    }

    /** The way the pipe runs where the player is. Changed as they move along. */
    public Vector3d pipeDirection() {
        return pipeDirection;
    }

    SlidePose pose() {
        return pose;
    }

    public PipePath path() {
        return path;
    }

    public double speedBlocksPerSecond() {
        return speedBlocksPerSecond;
    }

    public void setSpeedBlocksPerSecond(double speedBlocksPerSecond) {
        this.speedBlocksPerSecond = speedBlocksPerSecond;
    }

    public Vector3d pushVelocity() {
        return pushVelocity;
    }

    /** The vertical speed that keeps the player at the height of the pipe, taken from the current push. */
    public Vector3d holdVelocity() {
        return holdVelocity.set(0, pushVelocity.y + SlideConfig.GRAVITY_LIFT, 0);
    }

    /** The last push: the player's own velocity, so that they keep their momentum. Reuses the push. */
    public Vector3d exitVelocity(Vector3dc playerVelocity, boolean isJumping) {
        pushVelocity.set(playerVelocity);
        if (isJumping) {
            // This push arrives a round trip after the jump began: its upward speed would be a second jump.
            pushVelocity.y = 0;
        }
        return pushVelocity;
    }

    /** Where the player will be once they have felt the recent pushes. */
    public Vector3d predictPosition(Vector3dc realPosition) {
        return recentPushes.addMovementTo(predictedPosition.set(realPosition));
    }

    @Override
    public Component<EntityStore> clone() {
        // The path never changes once built, so both copies can share it.
        return new PipeSlide(path, speedBlocksPerSecond, recentPushes.copy());
    }
}
