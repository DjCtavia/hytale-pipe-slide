package dev.pipeslide;

import com.hypixel.hytale.builtin.mounts.MountedComponent;
import com.hypixel.hytale.component.AddReason;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Holder;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.protocol.MovementControllerType;
import com.hypixel.hytale.server.core.asset.type.model.config.Model;
import com.hypixel.hytale.server.core.asset.type.model.config.ModelAsset;
import com.hypixel.hytale.server.core.modules.entity.component.HeadRotation;
import com.hypixel.hytale.server.core.modules.entity.component.ModelComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.tracker.EntityTrackerSystems;
import com.hypixel.hytale.server.core.modules.entity.tracker.NetworkId;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3dc;
import org.joml.Vector3f;

/**
 * The invisible entity that takes a sliding player along the pipe when lag would throw them off. The player is its
 * passenger: their game keeps them on it by itself, so lag can make them late, but cannot take them off the pipe.
 */
final class Carrier implements Component<EntityStore> {

    /** Set by the plugin's setup. */
    static ComponentType<EntityStore, Carrier> TYPE;

    // A model of the game that has no shape.
    private static final String INVISIBLE_MODEL = "Invisible_Projectile";
    // The first seat, 0, is the one of a driver, whose game would move the carrier.
    private static final int PASSENGER_SEAT = 1;

    private final Ref<EntityStore> rider;

    Carrier(Ref<EntityStore> rider) {
        this.rider = rider;
    }

    /** @param yaw where the rider looks. It never changes: when a carrier turns, the camera of its rider does too. */
    static Ref<EntityStore> spawn(Vector3dc position, float yaw, Ref<EntityStore> rider,
            CommandBuffer<EntityStore> commandBuffer) {
        EntityStore entities = commandBuffer.getExternalData();
        Rotation3f rotation = new Rotation3f(0, yaw, 0);

        Holder<EntityStore> holder = EntityStore.REGISTRY.newHolder();
        holder.addComponent(TYPE, new Carrier(rider));
        holder.addComponent(TransformComponent.getComponentType(), new TransformComponent(position, rotation));
        holder.addComponent(HeadRotation.getComponentType(), new HeadRotation(rotation));
        holder.addComponent(NetworkId.getComponentType(), new NetworkId(entities.takeNextNetworkId()));
        holder.addComponent(ModelComponent.getComponentType(), new ModelComponent(
                Model.createUnitScaleModel(ModelAsset.getAssetMap().getAsset(INVISIBLE_MODEL))));
        holder.ensureComponent(EntityStore.REGISTRY.getNonSerializedComponentType());

        return commandBuffer.addEntity(holder, AddReason.SPAWN);
    }

    /** Puts a carrier, which must still be in the world, at a position. It keeps its rotation. */
    static void move(Ref<EntityStore> carrier, Vector3dc position, Store<EntityStore> store) {
        store.getComponent(carrier, TransformComponent.getComponentType()).setPosition(position);
    }

    /** Whether the game of a player has received the carrier: before that, it could not hold on to it. */
    static boolean isSeenBy(Ref<EntityStore> player, Ref<EntityStore> carrier, Store<EntityStore> store) {
        EntityTrackerSystems.Visible visible =
                store.getComponent(carrier, EntityTrackerSystems.Visible.getComponentType());
        return visible != null && visible.visibleTo.containsKey(player);
    }

    /** What to add to a player so that they become the passenger of a carrier. */
    static MountedComponent seat(Ref<EntityStore> carrier) {
        return MountedComponent.forEntity(carrier, PASSENGER_SEAT, null, new Vector3f(),
                MovementControllerType.Passenger);
    }

    /** Whether this carrier still has someone to carry. */
    boolean isUsed(Ref<EntityStore> self, Store<EntityStore> store) {
        if (!rider.isValid() || rider.getStore() != store) {
            return false;
        }
        PipeSlide slide = store.getComponent(rider, PipeSlide.TYPE);
        return slide != null && slide.ride() != null && self.equals(slide.ride().carrier());
    }

    @Override
    public Component<EntityStore> clone() {
        return new Carrier(rider);
    }
}
