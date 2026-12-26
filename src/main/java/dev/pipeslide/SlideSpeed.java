package dev.pipeslide;

/** Speed of a slide. */
final class SlideSpeed {

    private SlideSpeed() {
    }

    /** A slide takes over the speed the player already has along the pipe, in blocks per second. */
    static double startSpeed(double speedAlongPipe, SlideSettings settings) {
        return Math.clamp(speedAlongPipe, settings.startSpeed(), settings.maxSpeed());
    }

    /** Speed one step later, in blocks per second. A speed already above the fastest drops to it at once. */
    static double nextSpeed(double speedBlocksPerSecond, double dtSeconds, SlideSettings settings) {
        return Math.min(speedBlocksPerSecond + settings.acceleration() * dtSeconds, settings.maxSpeed());
    }
}
