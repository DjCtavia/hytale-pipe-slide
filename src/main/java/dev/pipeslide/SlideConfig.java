package dev.pipeslide;

/** Tuning numbers of a slide, the same in every world. Those a world can change are in {@link SlideSettings}. */
public final class SlideConfig {

    /** Per second: multiplied by the distance to the pipe, in blocks, it gives the speed back towards it. */
    public static final double CENTRE_PULL = 6;

    /**
     * Upward speed that makes up for gravity between two ticks, in blocks per second. Players were
     * measured falling about 32 blocks per second faster each second, so about 1 per tick.
     */
    public static final double GRAVITY_LIFT = 1;

    /** Further than this from the middle of the bar, in blocks, a player may no longer stand on it. */
    public static final double CARRIED_DISTANCE = 0.3;

    /** Upward speed from which a player counts as jumping up past the pipe, in blocks per second. */
    public static final double RISING_SPEED = 1;

    /** Furthest from the pipe a slide can start, in blocks. */
    public static final double START_DISTANCE = 0.6;

    /** Highest above the pipe a slide can start, in blocks. A player on the stairs of a slope is up to 0.33 above. */
    public static final double START_HEIGHT = 0.4;

    /** After jumping off, a player cannot slide for a round trip and this long, in seconds. */
    public static final double JUMP_COOLDOWN_SECONDS = 0.2;

    /**
     * Distance from the pipe at which a player is caught by a carrier, in blocks. Leaves room to come back after
     * going wide in a corner: when the round trip jumped from 0.21 to 0.35 s there, the player went 1.5 blocks wide.
     */
    public static final double CATCH_DISTANCE = 2.5;

    /**
     * Distance from the pipe at which a slide ends, in blocks: something other than lag took the player away. At
     * the highest speed, a player goes straight on for more than a second before they are this far.
     */
    public static final double AWAY_DISTANCE = 32;

    /**
     * How far around the expected spot a sliding player is looked for, in blocks along the pipe. They move
     * less than 1 block per tick.
     */
    public static final double SEARCH_REACH = 4;

    /**
     * Longest round trip with which a player is pushed, in seconds. Beyond it, late pushes keep moving
     * the player long after they have left the pipe, so they are carried.
     */
    public static final double MAX_ROUND_TRIP_SECONDS = 0.5;

    /**
     * How close to the end of the known pipes a slide looks for the ones that follow, in blocks. More than a
     * player covers in the longest round trip, which the push is aimed ahead for.
     */
    public static final double LOOK_FURTHER_DISTANCE = 32;

    /**
     * Pipes kept when a slide looks further. A pipe is at least 0.7 blocks long, so these reach well behind a
     * player who is {@link #LOOK_FURTHER_DISTANCE} from the end.
     */
    public static final int KEPT_PIPES = 64;

    /** Pipes read at once at most, so that starting a slide on a huge pipe stays quick. It reads on later. */
    public static final int MAX_PATH_PIPES = 256;

    /** Pushes remembered at most: 2 seconds at 30 ticks per second. */
    public static final int MAX_RECENT_PUSHES = 60;

    /** From the middle of a player to just past the front of their body, in blocks. */
    public static final double BODY_REACH = 0.5;

    /**
     * Where a block across the pipe is looked for, in blocks above the feet: each half block a player fills. Lower,
     * they step over it.
     */
    static final double[] BODY_HEIGHTS = {0.6, 1.1, 1.6};

    // Resistances of a push: the closer to 1, the longer the client keeps the pushed velocity.

    /** While sliding, so the push holds between ticks. */
    public static final float SLIDE_RESISTANCE = 0.99f;

    /** After a slide, in the air: the player keeps their momentum. */
    public static final float EXIT_AIR_RESISTANCE = 0.99f;

    /** After a slide, on the ground: the momentum dies out on landing. */
    public static final float EXIT_GROUND_RESISTANCE = 0.5f;

    private SlideConfig() {
    }
}
