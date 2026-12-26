package dev.pipeslide.screenshots;

import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.system.tick.TickingSystem;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import javax.annotation.Nonnull;

/** Runs the session with the ticks of its world, so that the double moves as evenly as any other entity. */
final class PhotoSessionSystem extends TickingSystem<EntityStore> {

    @Override
    public void tick(float dtSeconds, int systemIndex, @Nonnull Store<EntityStore> store) {
        PhotoWorld.sessionIn(store.getExternalData().getWorld()).ifPresent(session -> session.step(dtSeconds));
    }
}
