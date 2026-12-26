package dev.pipeslide;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.event.events.player.PlayerInputActionEvent;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

/**
 * Lets sliding players jump off as soon as they press the key. A game only makes its player jump from the ground,
 * but a fast slide mostly holds them in the air beside the bar: they would have to wait for a straight line.
 */
final class JumpKey {

    /** The action of Server/InputActions/PipeSlide_Jump.json, which has the key. */
    static final String ACTION = "PipeSlide_Jump";

    private JumpKey() {
    }

    /** Notes the jump of a player who is sliding. Does nothing for the others. */
    static void onPressed(PlayerInputActionEvent.Started event) {
        Ref<EntityStore> player = event.getPlayerRef();
        PipeSlide slide = player.getStore().getComponent(player, PipeSlide.TYPE);
        if (slide != null) {
            slide.rememberJump();
        }
    }
}
