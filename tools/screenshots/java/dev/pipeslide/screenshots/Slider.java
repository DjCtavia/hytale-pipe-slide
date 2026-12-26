package dev.pipeslide.screenshots;

import com.hypixel.hytale.component.AddReason;
import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Holder;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.RemoveReason;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.protocol.AnimationSlot;
import com.hypixel.hytale.server.core.entity.AnimationUtils;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.modules.entity.component.HeadRotation;
import com.hypixel.hytale.server.core.modules.entity.component.ModelComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.player.PlayerSkinComponent;
import com.hypixel.hytale.server.core.modules.entity.tracker.NetworkId;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

/**
 * A double of the player that slides for the camera, as the other players see someone slide. A player's own
 * game turns their body where they look, so on their own screen it does not stay along the pipe. The double
 * also never falls, and can stand still for a picture.
 */
final class Slider {

    /** The one of the mod: see SlideAnimation. */
    private static final String ANIMATION = "PipeSlide_Balance";

    private final Ref<EntityStore> entity;

    private Slider(Ref<EntityStore> entity) {
        this.entity = entity;
    }

    /** A double of the player, added to their world. That part of the world must be awake: see PhotoWorld.isAwake. */
    static Slider like(Ref<EntityStore> player, Circuit circuit, double along) {
        Store<EntityStore> store = player.getStore();

        Holder<EntityStore> holder = EntityStore.REGISTRY.newHolder();
        holder.addComponent(TransformComponent.getComponentType(),
                new TransformComponent(circuit.feet(along), body(circuit, along)));
        holder.addComponent(HeadRotation.getComponentType(), new HeadRotation(body(circuit, along)));
        holder.addComponent(NetworkId.getComponentType(),
                new NetworkId(store.getExternalData().takeNextNetworkId()));
        copy(ModelComponent.getComponentType(), player, holder);
        copy(PlayerSkinComponent.getComponentType(), player, holder);
        copy(InventoryComponent.Armor.getComponentType(), player, holder);

        return new Slider(store.addEntity(holder, AddReason.SPAWN));
    }

    private static <T extends Component<EntityStore>> void copy(ComponentType<EntityStore, T> type,
            Ref<EntityStore> from, Holder<EntityStore> to) {
        T component = from.getStore().getComponent(from, type);
        if (component == null) {
            return;
        }

        @SuppressWarnings("unchecked")
        T copy = (T) component.clone();
        to.addComponent(type, copy);
    }

    void moveTo(Circuit circuit, double along) {
        TransformComponent transform = component(TransformComponent.getComponentType());
        transform.setPosition(circuit.feet(along));
        transform.setRotation(body(circuit, along));
        component(HeadRotation.getComponentType()).setRotation(body(circuit, along));
    }

    /** Shows the animation of a slide, to the players who already see the double. */
    void balance() {
        AnimationUtils.playAnimation(entity, AnimationSlot.ServerAction, ANIMATION, entity.getStore());
    }

    int networkId() {
        return component(NetworkId.getComponentType()).getId();
    }

    void remove() {
        entity.getStore().removeEntity(entity, RemoveReason.REMOVE);
    }

    /** Upright, even on a slope. */
    private static Rotation3f body(Circuit circuit, double along) {
        return new Rotation3f(0, circuit.pipe(along).yaw(), 0);
    }

    private <T extends Component<EntityStore>> T component(ComponentType<EntityStore, T> type) {
        return entity.getStore().getComponent(entity, type);
    }
}
