package dev.pipeslide;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.dependency.Dependency;
import com.hypixel.hytale.component.dependency.Order;
import com.hypixel.hytale.component.dependency.SystemDependency;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.modules.entity.player.PlayerInput;
import com.hypixel.hytale.server.core.modules.entity.player.PlayerInput.InputUpdate;
import com.hypixel.hytale.server.core.modules.entity.player.PlayerInput.SetMovementStates;
import com.hypixel.hytale.server.core.modules.entity.player.PlayerSystems;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import java.util.List;
import java.util.Set;
import javax.annotation.Nonnull;

/**
 * Notices the short jumps of sliding players. A client sends several updates per tick and Hytale only keeps
 * the last one, so a jump that begins and ends between two ticks is lost once they are processed.
 */
public final class JumpWatchSystem extends EntityTickingSystem<EntityStore> {

    private final Query<EntityStore> query = Query.and(PipeSlide.TYPE, PlayerInput.getComponentType());

    private final Set<Dependency<EntityStore>> dependencies =
            Set.of(new SystemDependency<>(Order.BEFORE, PlayerSystems.ProcessPlayerInput.class));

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
        List<InputUpdate> updates = chunk.getComponent(index, PlayerInput.getComponentType()).getMovementUpdateQueue();
        if (hasJump(updates)) {
            chunk.getComponent(index, PipeSlide.TYPE).rememberJump();
        }
    }

    /** Whether the player jumps in any of these updates, and not only in the last one. */
    static boolean hasJump(List<InputUpdate> updates) {
        for (int i = 0; i < updates.size(); i++) {
            if (updates.get(i) instanceof SetMovementStates states && states.movementStates().jumping) {
                return true;
            }
        }
        return false;
    }
}
