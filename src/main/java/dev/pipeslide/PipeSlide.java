package dev.pipeslide;

import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import java.util.function.Function;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.joml.Vector3ic;

/** Marks a player as sliding and holds the state of the slide. */
public final class PipeSlide implements Component<EntityStore> {

    /** Set by the plugin's setup. */
    public static ComponentType<EntityStore, PipeSlide> TYPE;

    private final SlideSettings settings;
    private final RecentPushes recentPushes;
    private final Vector3d pipeDirection;
    private final SlidePose pose = new SlidePose();

    private PipeTrack track;
    private double speedBlocksPerSecond;
    private double distanceAlong;
    private double secondsSinceHold = Double.MAX_VALUE;
    private boolean hasJumped;
    private Ride ride;

    // Reused every tick, to avoid creating vectors each time and to never touch the player's real position.
    private final Vector3d pushVelocity = new Vector3d();
    private final Vector3d holdVelocity = new Vector3d();
    private final Vector3d predictedPosition = new Vector3d();
    private final Vector3d positionOnPipe = new Vector3d();

    /** @param settings those of the world as the slide starts: it keeps them to its end */
    PipeSlide(PipeTrack track, double speedBlocksPerSecond, SlideSettings settings) {
        this(track, speedBlocksPerSecond, settings, new RecentPushes(SlideConfig.MAX_RECENT_PUSHES));
    }

    private PipeSlide(PipeTrack track, double speedBlocksPerSecond, SlideSettings settings,
            RecentPushes recentPushes) {
        this.settings = settings;
        this.track = track;
        this.speedBlocksPerSecond = speedBlocksPerSecond;
        this.recentPushes = recentPushes;
        this.pipeDirection = track.path().startDirection();
    }

    /** Those the player may not have felt yet. The slide's own list, not a copy. */
    public RecentPushes recentPushes() {
        return recentPushes;
    }

    /** The way the pipe runs where the player is. Changed as they move along. */
    public Vector3d pipeDirection() {
        return pipeDirection;
    }

    /** How the player is carried, or null as long as the pushes are enough. */
    Ride ride() {
        return ride;
    }

    void setRide(Ride newRide) {
        ride = newRide;
    }

    /** Whether the player sits on a carrier, so that nothing must push them any more. */
    boolean isCarried() {
        return ride != null && ride.isSeated();
    }

    SlidePose pose() {
        return pose;
    }

    PipeTrack track() {
        return track;
    }

    public double speedBlocksPerSecond() {
        return speedBlocksPerSecond;
    }

    /** Gains the speed of one step, up to the fastest of the settings. */
    void speedUp(double dtSeconds) {
        speedBlocksPerSecond = SlideSpeed.nextSpeed(speedBlocksPerSecond, dtSeconds, settings);
    }

    /** Against a block: the player has no momentum left to give back. */
    void stop() {
        speedBlocksPerSecond = 0;
    }

    /** Whether {@link #stop} was called: the slide must end. */
    boolean isStopped() {
        return speedBlocksPerSecond == 0;
    }

    /** Whether the known pipes end soon. A closed ring never ends. */
    boolean isNearTheEnd() {
        return !track.path().isRing() && blocksLeft() < SlideConfig.LOOK_FURTHER_DISTANCE;
    }

    /**
     * Adds the pipes that follow, if there are any, always onwards: where the player looks does not matter.
     * The first pipes are forgotten, so that an endless track does not grow for ever.
     */
    void lookFurther(Function<Vector3ic, PipeSides> sidesAt) {
        if (!track.goesOn(sidesAt)) {
            return;
        }
        PipeTrack lastPart = track.lastPart();
        distanceAlong = lastPart.path().length() - blocksLeft();
        track = lastPart.continued(sidesAt);
    }

    private double blocksLeft() {
        return track.path().length() - distanceAlong;
    }

    /** The spot of the pipe nearest to the player. Remembered, to look around it the next time. */
    public PipeSpot follow(Vector3dc realPosition) {
        PipeSpot spot = track.path().nearestAround(realPosition, distanceAlong);
        distanceAlong = spot.distanceAlong();
        return spot;
    }

    /** The spot of the pipe nearest to where the player will be once they have felt the recent pushes. */
    public PipeSpot aim(Vector3dc realPosition) {
        double blocksToCome = speedBlocksPerSecond * recentPushes.durationSeconds();
        return track.path().nearestAround(predictPosition(realPosition), distanceAlong + blocksToCome);
    }

    /** The player's position, moved onto the pipe. The same vector each time. */
    Vector3dc onPipe(Vector3dc realPosition, PipeSpot spot) {
        return positionOnPipe.set(realPosition).add(spot.toPipe());
    }

    /** On the pipe, where the last {@link #aim} found that the player should be. */
    Vector3d aimedPosition(PipeSpot aimSpot) {
        return new Vector3d(predictedPosition).add(aimSpot.toPipe());
    }

    /** From now on the slide is where its carrier is, and no longer where the player was last seen. */
    void continueFrom(PipeSpot spot) {
        distanceAlong = spot.distanceAlong();
        pipeDirection.set(spot.direction());
    }

    /** Moves a position on the pipe one step further, and returns the spot it reaches. */
    PipeSpot moveAlong(Vector3d position, double dtSeconds) {
        double stepBlocks = speedBlocksPerSecond * dtSeconds;
        distanceAlong += stepBlocks;
        PipeSpot spot = follow(position.fma(stepBlocks, pipeDirection));
        position.add(spot.toPipe());
        pipeDirection.set(spot.direction());
        return spot;
    }

    /** The current push, in blocks per second. The same vector each time, to write the next one into. */
    public Vector3d pushVelocity() {
        return pushVelocity;
    }

    /** The vertical speed that keeps the player at the height of the pipe, taken from the current push. */
    public Vector3d holdVelocity() {
        return holdVelocity.set(0, pushVelocity.y + SlideConfig.GRAVITY_LIFT, 0);
    }

    /** Notes that the player jumped, for the next {@link #takeJump}. */
    public void rememberJump() {
        hasJumped = true;
    }

    /** Whether the player jumped since the last call. */
    public boolean takeJump() {
        boolean result = hasJumped;
        hasJumped = false;
        return result;
    }

    /** To call on every tick, with whether the hold was sent. */
    public void countHold(boolean isSent, double dtSeconds) {
        secondsSinceHold = isSent ? 0 : secondsSinceHold + dtSeconds;
    }

    /** Whether a hold may have reached the player after they jumped, and taken their upward speed. */
    public boolean isJumpUndone(double roundTripSeconds) {
        return secondsSinceHold <= roundTripSeconds;
    }

    /** Gives a jump its upward speed back. Reuses the hold. */
    public Vector3d jumpVelocity(double jumpBlocksPerSecond) {
        return holdVelocity.set(0, jumpBlocksPerSecond, 0);
    }

    /** The last push: the player's own velocity, without the upward speed of a jump. Reuses the push. */
    public Vector3d exitVelocity(Vector3dc playerVelocity, boolean isJumping) {
        pushVelocity.set(playerVelocity);
        if (isJumping) {
            // This push arrives a round trip after the jump began, and would be a second one.
            pushVelocity.y = 0;
        }
        return pushVelocity;
    }

    /** The speed of the slide itself, for a player who has none of their own or must lose it. Reuses the push. */
    Vector3d slideMomentum() {
        pushVelocity.set(pipeDirection).mul(speedBlocksPerSecond);
        pushVelocity.y = 0;
        return pushVelocity;
    }

    /** Where the player will be once they have felt the recent pushes. */
    private Vector3d predictPosition(Vector3dc realPosition) {
        return recentPushes.addMovementTo(predictedPosition.set(realPosition));
    }

    @Override
    public Component<EntityStore> clone() {
        PipeSlide copy = new PipeSlide(track, speedBlocksPerSecond, settings, recentPushes.copy());
        copy.distanceAlong = distanceAlong;
        copy.ride = ride;
        return copy;
    }
}
