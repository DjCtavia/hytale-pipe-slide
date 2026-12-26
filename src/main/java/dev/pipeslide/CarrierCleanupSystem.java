package dev.pipeslide;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.RemoveReason;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import javax.annotation.Nonnull;

/** Removes the carriers whose player is done, whatever ended the slide: a jump, a death, leaving the world. */
final class CarrierCleanupSystem extends EntityTickingSystem<EntityStore> {

    @Nonnull
    @Override
    public Query<EntityStore> getQuery() {
        return Carrier.TYPE;
    }

    @Override
    public void tick(float dtSeconds, int index, @Nonnull ArchetypeChunk<EntityStore> chunk,
            @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> commandBuffer) {
        Ref<EntityStore> carrier = chunk.getReferenceTo(index);
        if (!chunk.getComponent(index, Carrier.TYPE).isUsed(carrier, store)) {
            commandBuffer.tryRemoveEntity(carrier, RemoveReason.REMOVE);
        }
    }
}
