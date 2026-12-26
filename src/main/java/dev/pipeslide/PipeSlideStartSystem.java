package dev.pipeslide;

import com.hypixel.hytale.builtin.mounts.MountedComponent;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.entity.entities.player.movement.MovementManager;
import com.hypixel.hytale.server.core.entity.movement.MovementStatesComponent;
import com.hypixel.hytale.server.core.modules.entity.component.HeadRotation;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.physics.component.Velocity;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import javax.annotation.Nonnull;
import org.joml.Vector3d;
import org.joml.Vector3ic;

/**
 * Starts a slide when a player who is not sliding reaches a pipe. The direction is chosen here once: the slide keeps
 * its path whatever the player looks at next.
 */
public final class PipeSlideStartSystem extends EntityTickingSystem<EntityStore> {

    private final Query<EntityStore> query = Query.and(PlayerRef.getComponentType(),
            TransformComponent.getComponentType(), HeadRotation.getComponentType(),
            Velocity.getComponentType(), MovementStatesComponent.getComponentType(),
            MovementManager.getComponentType(), Query.not(PipeSlide.TYPE), Query.not(SlideCooldown.TYPE),
            Query.not(MountedComponent.getComponentType()));

    @Nonnull
    @Override
    public Query<EntityStore> getQuery() {
        return query;
    }

    @Override
    public void tick(float dtSeconds, int index, @Nonnull ArchetypeChunk<EntityStore> chunk,
            @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> commandBuffer) {
        Vector3d playerVelocity = chunk.getComponent(index, Velocity.getComponentType()).getClientVelocity();
        boolean isStillJumping = playerVelocity.y > SlideConfig.RISING_SPEED
                || chunk.getComponent(index, MovementStatesComponent.getComponentType()).getMovementStates().jumping;
        if (isStillJumping) {
            return;
        }

        Vector3d position = chunk.getComponent(index, TransformComponent.getComponentType()).getPosition();
        ChunkStore chunks = store.getExternalData().getWorld().getChunkStore();
        Vector3ic pipe = PlacedPipes.pipeUnder(position, chunks);
        if (pipe == null) {
            return;
        }

        HeadRotation head = chunk.getComponent(index, HeadRotation.getComponentType());
        Vector3ic side = ConnectedPipes.startSide(pipe, head.getDirection(),
                block -> PlacedPipes.sidesAt(block, chunks));
        // This pipe alone: the others are only read when a slide does start, as this runs on every tick near a pipe.
        PipeSpot startSpot = pathOfOnePipe(pipe, side, PlacedPipes.sidesAt(pipe, chunks)).nearest(position);
        if (!startSpot.canStartSlide()
                || PlacedPipes.isWayBlocked(position, startSpot.direction(), chunks)) {
            return;
        }

        PipeTrack track = PipeTrack.from(pipe, side, block -> PlacedPipes.sidesAt(block, chunks));
        SlideSettings settings = SlideSettings.of(store.getExternalData().getWorld());
        double speed = SlideSpeed.startSpeed(playerVelocity.dot(startSpot.direction()), settings);
        start(new PipeSlide(track, speed, settings), index, chunk, commandBuffer);
    }

    private static PipePath pathOfOnePipe(Vector3ic pipe, Vector3ic side, PipeSides sides) {
        return PipeTrack.from(pipe, side, block -> block.equals(pipe) ? sides : PipeSides.NONE).path();
    }

    private static void start(PipeSlide slide, int index, ArchetypeChunk<EntityStore> chunk,
            CommandBuffer<EntityStore> commandBuffer) {
        Ref<EntityStore> entity = chunk.getReferenceTo(index);
        PlayerRef player = chunk.getComponent(index, PlayerRef.getComponentType());
        commandBuffer.addComponent(entity, PipeSlide.TYPE, slide);
        SlideAnimation.start(entity, commandBuffer);
        WalkingKeys.disable(player, chunk.getComponent(index, MovementManager.getComponentType()));

        PipeSlidePlugin.DEBUG_LOG.atFine().log("Slide of %s started on a pipe of %.1f blocks "
                + "at %.0f blocks per second, round trip %.3f s",
                player.getUsername(), slide.track().path().length(), slide.speedBlocksPerSecond(),
                PlayerPing.roundTripSeconds(player));
    }
}
