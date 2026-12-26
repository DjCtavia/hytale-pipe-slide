package dev.pipeslide;

import org.joml.Vector3d;
import org.joml.Vector3dc;

public record PipeSpot(
        Vector3dc direction, Vector3dc toPipe, double distance, double distanceAlong, boolean isPastEnd) {

    // The product of two directions of length 1 is 1 when they are equal; rounding needs some room.
    private static final double SAME_DIRECTION = 0.999;
    private static final double FLAT = 0.001;

    /** Whether a player here is close enough to the pipe, and not above it in the air or past its end. */
    public boolean canStartSlide() {
        boolean isTooHigh = -toPipe.y() > SlideConfig.START_HEIGHT;
        return distance <= SlideConfig.START_DISTANCE && !isTooHigh && !isPastEnd;
    }

    /** Whether lag has taken the player so far that pushes would not bring them back in time. */
    public boolean needsCarrier() {
        return distance > SlideConfig.CATCH_DISTANCE;
    }

    /** Whether something other than lag took the player away, or the pipe is over. */
    public boolean endsSlide() {
        return distance > SlideConfig.AWAY_DISTANCE || isPastEnd;
    }

    /** Whether the player stands on the bar. */
    public boolean isCarriedByPipe() {
        return distance <= SlideConfig.CARRIED_DISTANCE;
    }

    /** Whether the pipe goes up or down here. */
    public boolean isSloped() {
        return Math.abs(direction.y()) > FLAT;
    }

    /** Whether the pipe has the same direction at both spots, so no corner lies between them. */
    public boolean runsLike(PipeSpot other) {
        return direction.dot(other.direction) > SAME_DIRECTION;
    }

    /**
     * Writes into {@code velocity} the speed along the pipe plus the pull back to it, and returns it. Past the end, the
     * pull is only sideways.
     */
    public Vector3d slideVelocity(double speedBlocksPerSecond, Vector3d velocity) {
        velocity.set(direction).mul(speedBlocksPerSecond).fma(SlideConfig.CENTRE_PULL, toPipe);
        if (isPastEnd) {
            // Only a predicted position is there: pulled back, the real player would stop just before the end.
            velocity.fma(-SlideConfig.CENTRE_PULL * toPipe.dot(direction), direction);
        }
        return velocity;
    }
}
