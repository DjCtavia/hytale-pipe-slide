package dev.pipeslide;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.RefChangeSystem;
import com.hypixel.hytale.server.core.modules.entity.component.HeadRotation;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import javax.annotation.Nonnull;

/** Gives a player's real look back when their slide ends, whatever ended it. */
public final class SlidePoseEndSystem extends RefChangeSystem<EntityStore, PipeSlide> {

    @Nonnull
    @Override
    public Query<EntityStore> getQuery() {
        return HeadRotation.getComponentType();
    }

    @Nonnull
    @Override
    public ComponentType<EntityStore, PipeSlide> componentType() {
        return PipeSlide.TYPE;
    }

    @Override
    public void onComponentAdded(@Nonnull Ref<EntityStore> player, @Nonnull PipeSlide slide,
            @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> commandBuffer) {
    }

    @Override
    public void onComponentSet(@Nonnull Ref<EntityStore> player, PipeSlide before, @Nonnull PipeSlide after,
            @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> commandBuffer) {
    }

    @Override
    public void onComponentRemoved(@Nonnull Ref<EntityStore> player, @Nonnull PipeSlide slide,
            @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> commandBuffer) {
        slide.pose().restoreLook(store.getComponent(player, HeadRotation.getComponentType()).getRotation());
    }
}
