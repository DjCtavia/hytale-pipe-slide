package dev.pipeslide;

/** How far a head turns to follow a look, the way a real neck would. Angles are in radians. */
final class HeadTurn {

    /** To each side of the chest: with it, the head reaches both ends of the pipe. */
    private static final double REACH = Math.toRadians(90);
    // Near straight behind, the head keeps its side: this far from it, it changes over.
    private static final double BEHIND = Math.toRadians(20);
    private static final double SPEED_PER_SECOND = Math.toRadians(360);
    // The share of the way left covered each second, so that the movement slows down as it ends.
    private static final double EASING_PER_SECOND = 12;

    private HeadTurn() {
    }

    /**
     * The head one step later. It never turns past its reach, so to look from one side of the back to the
     * other it goes all the way round by the front.
     *
     * @param offset where the head is, from the middle of the chest
     * @param look   where the player looks, from the middle of the chest
     */
    static double next(double offset, double look, double dtSeconds) {
        double wrapped = wrap(look);
        boolean isStraightBehind = Math.abs(wrapped) > Math.PI - BEHIND;
        double wanted = isStraightBehind
                ? Math.copySign(REACH, offset)
                : Math.clamp(wrapped, -REACH, REACH);
        return towards(offset, wanted, dtSeconds);
    }

    /** One step from an angle to another, without taking a shorter way round. */
    static double towards(double from, double to, double dtSeconds) {
        double left = to - from;
        double step = Math.min(SPEED_PER_SECOND * dtSeconds,
                Math.abs(left) * Math.min(1, EASING_PER_SECOND * dtSeconds));
        return from + Math.copySign(step, left);
    }

    /** The same angle between -180 and 180 degrees. */
    static double wrap(double angle) {
        return Math.IEEEremainder(angle, 2 * Math.PI);
    }
}
