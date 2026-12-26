package dev.pipeslide;

import com.hypixel.hytale.builtin.mounts.MountedComponent;
import com.hypixel.hytale.component.Archetype;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.protocol.ChangeVelocityType;
import com.hypixel.hytale.server.core.entity.entities.player.movement.MovementManager;
import com.hypixel.hytale.server.core.modules.entity.teleport.PendingTeleport;
import com.hypixel.hytale.server.core.modules.physics.component.Velocity;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import javax.annotation.Nonnull;
import org.joml.Vector3d;

/**
 * Moves the {@link Carrier} of each player that lag threw off, to the end of their slide. It never goes back to the
 * pushes: a connection that failed once will fail again, and each change would be felt.
 */
final class RideSystem extends EntityTickingSystem<EntityStore> {

    private final Query<EntityStore> query = Query.and(PlayerRef.getComponentType(), Velocity.getComponentType(),
            MovementManager.getComponentType(), PipeSlide.TYPE);

    @Nonnull
    @Override
    public Query<EntityStore> getQuery() {
        return query;
    }

    @Override
    public void tick(float dtSeconds, int index, @Nonnull ArchetypeChunk<EntityStore> chunk,
            @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> commandBuffer) {
        PipeSlide slide = chunk.getComponent(index, PipeSlide.TYPE);
        if (!slide.isCarried()) {
            return;
        }
        Ride ride = slide.ride();
        Archetype<EntityStore> archetype = chunk.getArchetype();
        if (archetype.contains(PendingTeleport.getComponentType())) {
            // The game has already taken the player off the carrier, and they must stay where it sends them.
            end(index, chunk, commandBuffer);
            return;
        }
        if (ride.hasLetGo()) {
            launch(slide, index, chunk, commandBuffer);
            return;
        }
        boolean isJumping = slide.takeJump();
        boolean isOff = !ride.carrier().isValid() || !archetype.contains(MountedComponent.getComponentType());
        if (isJumping || isOff) {
            letGo(ride, isJumping, index, chunk, commandBuffer);
            return;
        }
        ChunkStore chunks = store.getExternalData().getWorld().getChunkStore();
        if (slide.isNearTheEnd()) {
            slide.lookFurther(block -> PlacedPipes.sidesAt(block, chunks));
        }
        slide.speedUp(dtSeconds);
        boolean isPastEnd = slide.moveAlong(ride.position(), dtSeconds).isPastEnd();
        // A passenger goes through walls: their game does not check what they bump into.
        boolean isBlocked = PlacedPipes.isWayBlocked(ride.position(), slide.pipeDirection(), chunks);
        if (isBlocked) {
            slide.stop();
        }
        if (isPastEnd || isBlocked) {
            letGo(ride, false, index, chunk, commandBuffer);
            return;
        }
        Carrier.move(ride.carrier(), ride.position(), store);
    }

    /** Takes the player off. Their game only feels a push once they are, so the launch waits for the next tick. */
    private static void letGo(Ride ride, boolean isJumping, int index, ArchetypeChunk<EntityStore> chunk,
            CommandBuffer<EntityStore> commandBuffer) {
        Ref<EntityStore> player = chunk.getReferenceTo(index);
        ride.letGo(isJumping);
        commandBuffer.tryRemoveComponent(player, MountedComponent.getComponentType());
        // Until their game answers, the server still sees the player on the pipe.
        commandBuffer.putComponent(player, SlideCooldown.TYPE, SlideCooldown.afterJump(
                PlayerPing.roundTripSeconds(chunk.getComponent(index, PlayerRef.getComponentType()))));
    }

    /** Gives the player the speed of the slide, and that of a jump if they asked for one. */
    private static void launch(PipeSlide slide, int index, ArchetypeChunk<EntityStore> chunk,
            CommandBuffer<EntityStore> commandBuffer) {
        Ride ride = slide.ride();
        Velocity velocity = chunk.getComponent(index, Velocity.getComponentType());
        Vector3d momentum = slide.slideMomentum();
        if (ride.isJump() && !ride.isLaunched()) {
            ride.rememberLaunch();
            MovementManager movement = chunk.getComponent(index, MovementManager.getComponentType());
            velocity.addInstruction(slide.jumpVelocity(movement.getSettings().jumpForce), null,
                    ChangeVelocityType.Set);
            // Still on the bar for a moment, where the push of an exit would lose half of the speed.
            velocity.addInstruction(momentum, PipeSlideSystem.PUSH_CONFIG, ChangeVelocityType.Set);
            return;
        }
        velocity.addInstruction(momentum, PipeSlideSystem.EXIT_CONFIG, ChangeVelocityType.Set);
        end(index, chunk, commandBuffer);
    }

    private static void end(int index, ArchetypeChunk<EntityStore> chunk, CommandBuffer<EntityStore> commandBuffer) {
        Ref<EntityStore> player = chunk.getReferenceTo(index);
        WalkingKeys.enable(chunk.getComponent(index, PlayerRef.getComponentType()),
                chunk.getComponent(index, MovementManager.getComponentType()));
        commandBuffer.removeComponent(player, PipeSlide.TYPE);
        SlideAnimation.stop(player, commandBuffer);
    }
}
