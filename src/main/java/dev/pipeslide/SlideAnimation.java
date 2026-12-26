package dev.pipeslide;

import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.protocol.AnimationSlot;
import com.hypixel.hytale.server.core.entity.AnimationUtils;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

/** Shows a player keeping their balance on the pipe, to themselves and to everyone who sees them. */
final class SlideAnimation {

    // Added to the player's model by Server/Models/Human/Player.json. It loops until it is stopped.
    // Not an emote: the game stops those as soon as the player moves.
    private static final String ANIMATION = "PipeSlide_Balance";
    private static final AnimationSlot SLOT = AnimationSlot.ServerAction;
    private static final boolean SHOW_TO_THE_PLAYER = true;

    private SlideAnimation() {
    }

    /** Shows the animation until {@link #stop}. */
    static void start(Ref<EntityStore> player, ComponentAccessor<EntityStore> entities) {
        AnimationUtils.playAnimation(player, SLOT, ANIMATION, SHOW_TO_THE_PLAYER, entities);
    }

    /** Ends the animation of a slide. */
    static void stop(Ref<EntityStore> player, ComponentAccessor<EntityStore> entities) {
        AnimationUtils.stopAnimation(player, SLOT, SHOW_TO_THE_PLAYER, entities);
    }
}
