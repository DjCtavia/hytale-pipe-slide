package dev.pipeslide;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.dependency.Dependency;
import com.hypixel.hytale.component.dependency.Order;
import com.hypixel.hytale.component.dependency.SystemDependency;
import com.hypixel.hytale.component.dependency.SystemGroupDependency;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.modules.entity.component.HeadRotation;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.player.PlayerSystems;
import com.hypixel.hytale.server.core.modules.entity.tracker.EntityTrackerSystems;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import java.util.Set;
import javax.annotation.Nonnull;

/**
 * Shows the other players a body that stays along the pipe and a head that follows the look. The sliding
 * player's own game turns their own body, and the server cannot change that.
 */
public final class SlidePoseSystem extends EntityTickingSystem<EntityStore> {

    private final Query<EntityStore> query = Query.and(
            PipeSlide.TYPE, TransformComponent.getComponentType(), HeadRotation.getComponentType());

    // Between the look arriving from the player and the rotations leaving for the others.
    private final Set<Dependency<EntityStore>> dependencies = Set.of(
            new SystemDependency<>(Order.AFTER, PlayerSystems.ProcessPlayerInput.class),
            new SystemGroupDependency<>(Order.BEFORE, EntityTrackerSystems.QUEUE_UPDATE_GROUP));

    @Nonnull
    @Override
    public Query<EntityStore> getQuery() {
        return query;
    }

    @Nonnull
    @Override
    public Set<Dependency<EntityStore>> getDependencies() {
        return dependencies;
    }

    @Override
    public void tick(float dtSeconds, int index, @Nonnull ArchetypeChunk<EntityStore> chunk,
            @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> commandBuffer) {
        PipeSlide slide = chunk.getComponent(index, PipeSlide.TYPE);
        TransformComponent transform = chunk.getComponent(index, TransformComponent.getComponentType());
        HeadRotation head = chunk.getComponent(index, HeadRotation.getComponentType());
        slide.pose().update(transform.getRotation(), head.getRotation(), slide.pipeDirection(), dtSeconds);
    }
}
