package dev.pipeslide;

/** Speed of a slide, kept free of Hytale code so it can be unit tested. */
public final class SlideSpeed {

    private SlideSpeed() {
    }

    /** A slide takes over the speed the player already has along the pipe, in blocks per second. */
    public static double startSpeed(double speedAlongPipe) {
        return Math.clamp(speedAlongPipe, SlideConfig.START_SPEED, SlideConfig.MAX_SPEED);
    }

    /**
     * Speed one step later, in blocks per second. A speed already above the limit drops to it at once.
     */
    public static double nextSpeed(double speedBlocksPerSecond, double dtSeconds, double limitBlocksPerSecond) {
        double faster = speedBlocksPerSecond + SlideConfig.ACCELERATION * dtSeconds;
        return Math.min(faster, limitBlocksPerSecond);
    }
}
