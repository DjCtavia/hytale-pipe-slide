package dev.pipeslide;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.server.core.asset.type.gameplay.GameplayConfig;
import com.hypixel.hytale.server.core.universe.world.World;

/**
 * How fast slides are in a world. Asset packs change it in the GameplayConfig of the world, in the section
 * "PipeSlide" of "Plugin".
 */
public final class SlideSettings {

    /** The name of the section. */
    static final String SECTION = "PipeSlide";

    /** Blocks per second. Any slower and a slide would hardly move. */
    static final double LOWEST_SPEED = 1;

    /**
     * Blocks per second. In a simulation of two corners 3 blocks apart, players stayed on at this speed with a
     * round trip of 0.15 s. At 30, they already fell at 0.1 s.
     */
    static final double HIGHEST_SPEED = 24;

    /** Those of a world that changes nothing. */
    public static final SlideSettings DEFAULT = new SlideSettings();

    static final BuilderCodec<SlideSettings> CODEC = BuilderCodec.builder(SlideSettings.class, SlideSettings::new)
            .append(new KeyedCodec<>("StartSpeed", Codec.DOUBLE),
                    (settings, speed) -> settings.startSpeed = speed, settings -> settings.startSpeed)
            .addValidator(new AdvisedRange(LOWEST_SPEED, HIGHEST_SPEED))
            .documentation("Slowest speed at the start of a slide, in blocks per second.")
            .add()
            .append(new KeyedCodec<>("Acceleration", Codec.DOUBLE),
                    (settings, speed) -> settings.acceleration = speed, settings -> settings.acceleration)
            .addValidator(new AdvisedRange(0, Double.MAX_VALUE))
            .documentation("Speed gained each second, in blocks per second.")
            .add()
            .append(new KeyedCodec<>("MaxSpeed", Codec.DOUBLE),
                    (settings, speed) -> settings.maxSpeed = speed, settings -> settings.maxSpeed)
            .addValidator(new AdvisedRange(LOWEST_SPEED, HIGHEST_SPEED))
            .documentation("Fastest speed of a slide, in blocks per second.")
            .add()
            .afterDecode(SlideSettings::keepWithinLimits)
            .build();

    private double startSpeed = 6;
    private double acceleration = 4;
    private double maxSpeed = 18;

    private SlideSettings() {
    }

    /** Those of a world, or {@link #DEFAULT} if its config has no section for the slides. */
    static SlideSettings of(World world) {
        GameplayConfig config = world.getGameplayConfig();
        SlideSettings settings = config.getPluginConfig().get(SlideSettings.class);
        return settings == null ? DEFAULT : settings;
    }

    /** Slowest speed at the start, in blocks per second. */
    double startSpeed() {
        return startSpeed;
    }

    /** Blocks per second, gained each second. */
    double acceleration() {
        return acceleration;
    }

    /** Blocks per second. */
    public double maxSpeed() {
        return maxSpeed;
    }

    private void keepWithinLimits() {
        maxSpeed = Math.clamp(maxSpeed, LOWEST_SPEED, HIGHEST_SPEED);
        startSpeed = Math.clamp(startSpeed, LOWEST_SPEED, maxSpeed);
        acceleration = Math.max(acceleration, 0);
    }
}
