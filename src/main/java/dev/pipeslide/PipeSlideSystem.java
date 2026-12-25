package dev.pipeslide;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.protocol.ChangeVelocityType;
import com.hypixel.hytale.server.core.entity.entities.player.movement.MovementManager;
import com.hypixel.hytale.server.core.entity.movement.MovementStatesComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.physics.component.Velocity;
import com.hypixel.hytale.server.core.modules.splitvelocity.VelocityConfig;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import javax.annotation.Nonnull;
import org.joml.Vector3d;

/** Pushes a sliding player along the pipe, faster each tick up to the limit, until the slide ends. */
public final class PipeSlideSystem extends EntityTickingSystem<EntityStore> {

    // Never modified after creation.
    private static final VelocityConfig PUSH_CONFIG =
            resistance(SlideConfig.SLIDE_RESISTANCE, SlideConfig.SLIDE_RESISTANCE);
    private static final VelocityConfig EXIT_CONFIG =
            resistance(SlideConfig.EXIT_GROUND_RESISTANCE, SlideConfig.EXIT_AIR_RESISTANCE);

    private final Query<EntityStore> query = Query.and(PlayerRef.getComponentType(),
            TransformComponent.getComponentType(), Velocity.getComponentType(),
            MovementStatesComponent.getComponentType(), MovementManager.getComponentType(), PipeSlide.TYPE);

    @Nonnull
    @Override
    public Query<EntityStore> getQuery() {
        return query;
    }

    @Override
    public void tick(float dtSeconds, int index, @Nonnull ArchetypeChunk<EntityStore> chunk,
            @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> commandBuffer) {
        PipeSlide slide = chunk.getComponent(index, PipeSlide.TYPE);
        TransformComponent transform = chunk.getComponent(index, TransformComponent.getComponentType());
        if (slide.isNearTheEnd()) {
            ChunkStore chunks = store.getExternalData().getWorld().getChunkStore();
            slide.lookFurther(block -> PlacedPipes.sidesAt(block, chunks));
        }
        PipeSpot spot = slide.follow(transform.getPosition());
        Velocity velocity = chunk.getComponent(index, Velocity.getComponentType());
        PlayerRef player = chunk.getComponent(index, PlayerRef.getComponentType());
        boolean isJumping = slide.takeJump() || chunk.getComponent(index, MovementStatesComponent.getComponentType())
                .getMovementStates().jumping;
        double roundTripSeconds = PlayerPing.roundTripSeconds(player);
        if (isJumping || spot.endsSlide() || PlayerPing.isTooSlowToSlide(roundTripSeconds)) {
            end(isJumping, spot, roundTripSeconds, index, chunk, commandBuffer);
            return;
        }

        slide.pipeDirection().set(spot.direction());
        slide.setSpeedBlocksPerSecond(
                SlideSpeed.nextSpeed(slide.speedBlocksPerSecond(), dtSeconds, SlideConfig.MAX_SPEED));
        // The push arrives late, so it is aimed from where the player will be by then.
        PipeSpot aimSpot = slide.aim(transform.getPosition());
        Vector3d push = aimSpot.slideVelocity(slide.speedBlocksPerSecond(), slide.pushVelocity());
        // A push with a config leaves the falling speed alone, so a player going wide in a corner would
        // drop beside the narrow bar, or bump into every stair of a slope. One without a config replaces it.
        // Only sent where the bar does not carry the player: on the bar it makes them hop, and it would
        // cancel a jump.
        boolean needsHold = !spot.isCarriedByPipe() || !spot.runsLike(aimSpot) || spot.isSloped();
        slide.countHold(needsHold, dtSeconds);
        if (needsHold) {
            velocity.addInstruction(slide.holdVelocity(), null, ChangeVelocityType.Set);
        }
        slide.recentPushes().add(push, dtSeconds);
        slide.recentPushes().dropOlderThan(roundTripSeconds);

        // The hold alone moves the player up and down, or a slope would be climbed twice as fast.
        push.y = 0;
        velocity.addInstruction(push, PUSH_CONFIG, ChangeVelocityType.Set);
    }

    private static void end(boolean isJumping, PipeSpot spot, double roundTripSeconds, int index,
            ArchetypeChunk<EntityStore> chunk, CommandBuffer<EntityStore> commandBuffer) {
        PipeSlide slide = chunk.getComponent(index, PipeSlide.TYPE);
        Velocity velocity = chunk.getComponent(index, Velocity.getComponentType());
        PlayerRef player = chunk.getComponent(index, PlayerRef.getComponentType());
        Ref<EntityStore> entity = chunk.getReferenceTo(index);
        MovementManager movement = chunk.getComponent(index, MovementManager.getComponentType());
        if (isJumping) {
            commandBuffer.addComponent(entity, SlideCooldown.TYPE, SlideCooldown.afterJump(roundTripSeconds));
            if (slide.isJumpUndone(roundTripSeconds)) {
                velocity.addInstruction(slide.jumpVelocity(movement.getSettings().jumpForce),
                        null, ChangeVelocityType.Set);
            }
        }
        velocity.addInstruction(slide.exitVelocity(velocity.getClientVelocity(), isJumping),
                EXIT_CONFIG, ChangeVelocityType.Set);
        WalkingKeys.enable(player, movement);
        commandBuffer.removeComponent(entity, PipeSlide.TYPE);
        SlideAnimation.stop(entity, commandBuffer);
        PipeSlidePlugin.DEBUG_LOG.atFine().log("Slide of %s ended %s, %.1f blocks along the pipe, "
                + "%.1f blocks from it, round trip %.3f s",
                player.getUsername(), isJumping ? "by a jump" : "without a jump",
                spot.distanceAlong(), spot.distance(), roundTripSeconds);
    }

    private static VelocityConfig resistance(float onGround, float inAir) {
        VelocityConfig config = new VelocityConfig();
        config.setGroundResistance(onGround);
        config.setAirResistance(inAir);
        return config;
    }
}
