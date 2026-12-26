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
import com.hypixel.hytale.server.core.entity.movement.MovementStatesComponent;
import com.hypixel.hytale.server.core.modules.entity.component.HeadRotation;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.teleport.PendingTeleport;
import com.hypixel.hytale.server.core.modules.physics.component.Velocity;
import com.hypixel.hytale.server.core.modules.splitvelocity.VelocityConfig;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import javax.annotation.Nonnull;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Pushes a sliding player along the pipe, faster each tick up to the limit, until the slide ends. When lag takes
 * them too far from it, a {@link Carrier} catches them and {@link RideSystem} moves them from then on.
 */
public final class PipeSlideSystem extends EntityTickingSystem<EntityStore> {

    // Never modified after creation.
    static final VelocityConfig PUSH_CONFIG =
            resistance(SlideConfig.SLIDE_RESISTANCE, SlideConfig.SLIDE_RESISTANCE);
    static final VelocityConfig EXIT_CONFIG =
            resistance(SlideConfig.EXIT_GROUND_RESISTANCE, SlideConfig.EXIT_AIR_RESISTANCE);

    private final Query<EntityStore> query = Query.and(PlayerRef.getComponentType(),
            TransformComponent.getComponentType(), Velocity.getComponentType(),
            HeadRotation.getComponentType(), MovementStatesComponent.getComponentType(),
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
        if (slide.isCarried()) {
            return;
        }

        ChunkStore chunks = store.getExternalData().getWorld().getChunkStore();
        if (slide.isNearTheEnd()) {
            slide.lookFurther(block -> PlacedPipes.sidesAt(block, chunks));
        }

        Vector3d position = chunk.getComponent(index, TransformComponent.getComponentType()).getPosition();
        PipeSpot spot = slide.follow(position);
        stopAgainstABlock(slide, slide.onPipe(position, spot), spot.direction(), chunks);

        boolean isJumping = slide.takeJump() || chunk.getComponent(index, MovementStatesComponent.getComponentType())
                .getMovementStates().jumping;
        double roundTripSeconds = PlayerPing.roundTripSeconds(
                chunk.getComponent(index, PlayerRef.getComponentType()));
        if (isJumping || slide.isStopped() || spot.endsSlide() || isTakenElsewhere(chunk.getArchetype())) {
            end(isJumping, spot, roundTripSeconds, index, chunk, commandBuffer);
            return;
        }

        slide.pipeDirection().set(spot.direction());
        slide.speedUp(dtSeconds);
        PipeSpot aimSpot = slide.aim(position);

        boolean isCaught = slide.ride() != null
                || spot.needsCarrier() || PlayerPing.isTooSlowToPush(roundTripSeconds);
        if (isCaught && board(slide, aimSpot, index, chunk, store, commandBuffer)) {
            return;
        }

        push(slide, spot, aimSpot, dtSeconds, chunk.getComponent(index, Velocity.getComponentType()));
        slide.recentPushes().dropOlderThan(roundTripSeconds);
    }

    private static void stopAgainstABlock(PipeSlide slide, Vector3dc feet, Vector3dc direction, ChunkStore chunks) {
        if (PlacedPipes.isWayBlocked(feet, direction, chunks)) {
            // The player's game stores the speed of the pushes, and would throw them once they jump over the block.
            slide.stop();
        }
    }

    /** Whether the game moves the player itself: they teleport, or sat on something they slid past. */
    private static boolean isTakenElsewhere(Archetype<EntityStore> archetype) {
        return archetype.contains(PendingTeleport.getComponentType())
                || archetype.contains(MountedComponent.getComponentType());
    }

    /** Calls a carrier, then seats the player once their game has received it. Returns whether they are on it. */
    private static boolean board(PipeSlide slide, PipeSpot aimSpot, int index, ArchetypeChunk<EntityStore> chunk,
            Store<EntityStore> store, CommandBuffer<EntityStore> commandBuffer) {
        Ref<EntityStore> player = chunk.getReferenceTo(index);
        Ride ride = slide.ride();
        if (ride == null || !ride.carrier().isValid()) {
            HeadRotation head = chunk.getComponent(index, HeadRotation.getComponentType());
            callCarrier(slide, aimSpot, player, head, commandBuffer);
            return false;
        }

        ride.position().set(slide.aimedPosition(aimSpot));
        Carrier.move(ride.carrier(), ride.position(), store);
        if (!Carrier.isSeenBy(player, ride.carrier(), store)) {
            return false;
        }

        commandBuffer.addComponent(player, MountedComponent.getComponentType(), Carrier.seat(ride.carrier()));
        ride.seat();
        slide.continueFrom(aimSpot);
        PipeSlidePlugin.DEBUG_LOG.atFine().log("Slide of %s caught, %.1f blocks along the pipe",
                chunk.getComponent(index, PlayerRef.getComponentType()).getUsername(), aimSpot.distanceAlong());

        return true;
    }

    private static void callCarrier(PipeSlide slide, PipeSpot aimSpot, Ref<EntityStore> player, HeadRotation head,
            CommandBuffer<EntityStore> commandBuffer) {
        Vector3d position = slide.aimedPosition(aimSpot);
        float lookYaw = slide.pose().lookYaw(head.getRotation());
        slide.setRide(new Ride(Carrier.spawn(position, lookYaw, player, commandBuffer), position));
    }

    private static void push(PipeSlide slide, PipeSpot spot, PipeSpot aimSpot, double dtSeconds, Velocity velocity) {
        Vector3d push = aimSpot.slideVelocity(slide.speedBlocksPerSecond(), slide.pushVelocity());

        boolean needsHold = needsHold(spot, aimSpot);
        slide.countHold(needsHold, dtSeconds);
        if (needsHold) {
            velocity.addInstruction(slide.holdVelocity(), null, ChangeVelocityType.Set);
        }

        slide.recentPushes().add(push, dtSeconds);
        // The hold already moves the player up and down: a slope would be climbed twice as fast.
        push.y = 0;
        velocity.addInstruction(push, PUSH_CONFIG, ChangeVelocityType.Set);
    }

    /** Whether the player must be held at the height of the pipe, where the bar does not carry them. */
    private static boolean needsHold(PipeSpot spot, PipeSpot aimSpot) {
        // A push with a config leaves the falling speed alone: the player would drop beside the narrow bar in a corner,
        // or bump into every stair of a slope. A hold replaces it, but on the bar it would cancel a jump.
        return !spot.isCarriedByPipe() || !spot.runsLike(aimSpot) || spot.isSloped();
    }

    private static void end(boolean isJumping, PipeSpot spot, double roundTripSeconds, int index,
            ArchetypeChunk<EntityStore> chunk, CommandBuffer<EntityStore> commandBuffer) {
        PipeSlide slide = chunk.getComponent(index, PipeSlide.TYPE);
        Ref<EntityStore> entity = chunk.getReferenceTo(index);
        MovementManager movement = chunk.getComponent(index, MovementManager.getComponentType());
        Velocity velocity = chunk.getComponent(index, Velocity.getComponentType());

        if (isJumping) {
            commandBuffer.addComponent(entity, SlideCooldown.TYPE, SlideCooldown.afterJump(roundTripSeconds));
        }
        if (isJumping && slide.isJumpUndone(roundTripSeconds)) {
            velocity.addInstruction(slide.jumpVelocity(movement.getSettings().jumpForce),
                    null, ChangeVelocityType.Set);
        }
        Vector3d momentum = slide.isStopped()
                ? slide.slideMomentum() : slide.exitVelocity(velocity.getClientVelocity(), isJumping);
        velocity.addInstruction(momentum, EXIT_CONFIG, ChangeVelocityType.Set);

        PlayerRef player = chunk.getComponent(index, PlayerRef.getComponentType());
        WalkingKeys.enable(player, movement);
        commandBuffer.removeComponent(entity, PipeSlide.TYPE);
        SlideAnimation.stop(entity, commandBuffer);
        PipeSlidePlugin.DEBUG_LOG.atFine().log("Slide of %s ended %s, %.1f blocks along the pipe, "
                + "%.1f blocks from it, round trip %.3f s",
                player.getUsername(), endReason(slide, isJumping),
                spot.distanceAlong(), spot.distance(), roundTripSeconds);
    }

    private static String endReason(PipeSlide slide, boolean isJumping) {
        if (slide.isStopped()) {
            return "against a block";
        }
        return isJumping ? "by a jump" : "without a jump";
    }

    private static VelocityConfig resistance(float onGround, float inAir) {
        VelocityConfig config = new VelocityConfig();
        config.setGroundResistance(onGround);
        config.setAirResistance(inAir);
        return config;
    }
}
