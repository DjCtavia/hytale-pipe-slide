package dev.pipeslide;

import com.hypixel.hytale.server.core.entity.entities.player.movement.MovementManager;
import com.hypixel.hytale.server.core.universe.PlayerRef;

/** Turns a player's walking keys off and on. Looking around and jumping always work. */
final class WalkingKeys {

    private WalkingKeys() {
    }

    // The game sets these settings again when a player joins, so leaving during a slide is safe.
    static void disable(PlayerRef player, MovementManager movement) {
        setWalkingSpeed(player, movement, 0);
    }

    static void enable(PlayerRef player, MovementManager movement) {
        setWalkingSpeed(player, movement, movement.getDefaultSettings().baseSpeed);
    }

    private static void setWalkingSpeed(PlayerRef player, MovementManager movement, float blocksPerSecond) {
        movement.getSettings().baseSpeed = blocksPerSecond;
        movement.update(player.getPacketHandler());
    }
}
