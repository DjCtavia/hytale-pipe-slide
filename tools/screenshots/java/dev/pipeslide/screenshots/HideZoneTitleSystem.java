package dev.pipeslide.screenshots;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.server.core.event.events.ecs.DiscoverZoneEvent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import javax.annotation.Nonnull;

/** Keeps the name of the land off the pictures: the game shows it to a player who discovers it. */
final class HideZoneTitleSystem extends EntityEventSystem<EntityStore, DiscoverZoneEvent.Display> {

    HideZoneTitleSystem() {
        super(DiscoverZoneEvent.Display.class);
    }

    @Nonnull
    @Override
    public Query<EntityStore> getQuery() {
        return PlayerRef.getComponentType();
    }

    @Override
    public void handle(int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store,
            @Nonnull CommandBuffer<EntityStore> commandBuffer, @Nonnull DiscoverZoneEvent.Display event) {
        if (PhotoWorld.is(store.getExternalData().getWorld())) {
            event.setCancelled(true);
        }
    }
}
