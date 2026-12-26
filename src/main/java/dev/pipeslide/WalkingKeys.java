package dev.pipeslide;

import com.hypixel.hytale.server.core.entity.entities.player.movement.MovementManager;
import com.hypixel.hytale.server.core.universe.PlayerRef;

/** Turns a player's walking keys off and on. Looking around and jumping always work. */
final class WalkingKeys {

    private WalkingKeys() {
    }

    /**
     * Lasts until {@link #enable}, or until the player joins again: the game then sets its own settings, so leaving
     * during a slide is safe.
     */
    static void disable(PlayerRef player, MovementManager movement) {
        setWalkingSpeed(player, movement, 0);
    }

    /** Gives back the walking speed of the game, whatever it was before. */
    static void enable(PlayerRef player, MovementManager movement) {
        setWalkingSpeed(player, movement, movement.getDefaultSettings().baseSpeed);
    }

    private static void setWalkingSpeed(PlayerRef player, MovementManager movement, float blocksPerSecond) {
        movement.getSettings().baseSpeed = blocksPerSecond;
        movement.update(player.getPacketHandler());
    }
}
