package dev.pipeslide;

import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

/** Marks a player who has just jumped off a pipe: no slide starts until it is over. */
public final class SlideCooldown implements Component<EntityStore> {

    /** Set by the plugin's setup. */
    public static ComponentType<EntityStore, SlideCooldown> TYPE;

    private double secondsLeft;

    private SlideCooldown(double secondsLeft) {
        this.secondsLeft = secondsLeft;
    }

    /** Lasts a round trip more than the jump: until then, the server still sees the player on the pipe. */
    public static SlideCooldown afterJump(double roundTripSeconds) {
        return new SlideCooldown(roundTripSeconds + SlideConfig.JUMP_COOLDOWN_SECONDS);
    }

    /** Lets time pass, and returns whether the cooldown is over. To call once per tick. */
    public boolean isOverAfter(double dtSeconds) {
        secondsLeft -= dtSeconds;
        return secondsLeft <= 0;
    }

    @Override
    public Component<EntityStore> clone() {
        return new SlideCooldown(secondsLeft);
    }
}
