package dev.pipeslide;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.math.util.MathUtil;
import com.hypixel.hytale.protocol.BlockMaterial;
import com.hypixel.hytale.server.core.asset.type.blockhitbox.BlockBoundingBoxes;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.universe.world.chunk.section.BlockSection;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.util.FillerBlockUtil;
import org.joml.Vector3dc;
import org.joml.Vector3i;
import org.joml.Vector3ic;

/** Finds the pipes placed in a world. Only looks at loaded chunks, so it never waits for one. */
final class PlacedPipes {

    private PlacedPipes() {
    }

    /**
     * The pipe at the player's feet, or in the block below for the high half of a slope and a player just above the
     * bar, or null.
     */
    static Vector3ic pipeUnder(Vector3dc feet, ChunkStore chunks) {
        int x = MathUtil.floor(feet.x());
        int y = MathUtil.floor(feet.y());
        int z = MathUtil.floor(feet.z());
        if (!sidesAt(x, y, z, chunks).isNone()) {
            return new Vector3i(x, y, z);
        }

        return sidesAt(x, y - 1, z, chunks).isNone() ? null : new Vector3i(x, y - 1, z);
    }

    /** The sides of the pipe there, or {@link PipeSides#NONE} without one or where the world is not loaded. */
    static PipeSides sidesAt(Vector3ic block, ChunkStore chunks) {
        return sidesAt(block.x(), block.y(), block.z(), chunks);
    }

    /**
     * Whether a block stands across the pipe, just ahead of a player.
     *
     * @param feet on the bar, where the player is along the pipe
     */
    static boolean isWayBlocked(Vector3dc feet, Vector3dc direction, ChunkStore chunks) {
        double x = feet.x() + direction.x() * SlideConfig.BODY_REACH;
        double z = feet.z() + direction.z() * SlideConfig.BODY_REACH;
        for (double height : SlideConfig.BODY_HEIGHTS) {
            if (isInsideABlock(x, feet.y() + height, z, chunks)) {
                return true;
            }
        }
        return false;
    }

    /** Whether a block that is not a pipe stops a player at this point. */
    private static boolean isInsideABlock(double x, double y, double z, ChunkStore chunks) {
        int blockX = MathUtil.floor(x);
        int blockY = MathUtil.floor(y);
        int blockZ = MathUtil.floor(z);
        BlockSection blocks = blocksAround(blockX, blockY, blockZ, chunks);
        if (blocks == null) {
            return false;
        }

        BlockType type = BlockType.getAssetMap().getAsset(blocks.get(blockX, blockY, blockZ));
        if (type == null || !isObstacle(type)) {
            return false;
        }

        // Every cell of a big block has the shape of the whole: the filler tells which cell this one is.
        int filler = blocks.getFiller(blockX, blockY, blockZ);
        return BlockBoundingBoxes.getAssetMap().getAsset(type.getHitboxTypeIndex())
                .get(blocks.getRotationIndex(blockX, blockY, blockZ))
                .containsPosition(x - blockX + FillerBlockUtil.unpackX(filler),
                        y - blockY + FillerBlockUtil.unpackY(filler), z - blockZ + FillerBlockUtil.unpackZ(filler));
    }

    private static boolean isObstacle(BlockType type) {
        boolean isPipe = type.getConnectedBlockRuleSet() instanceof PipeRuleSet;
        return type.getMaterial() == BlockMaterial.Solid && !isPipe;
    }

    private static PipeSides sidesAt(int x, int y, int z, ChunkStore chunks) {
        BlockSection blocks = blocksAround(x, y, z, chunks);
        // The hitbox of a slope reaches into the block above, where the game puts a copy: it is not a second pipe.
        if (blocks == null || blocks.getFiller(x, y, z) != 0) {
            return PipeSides.NONE;
        }

        int typeIndex = blocks.get(x, y, z);
        BlockType type = BlockType.getAssetMap().getAsset(typeIndex);
        if (type == null || !(type.getConnectedBlockRuleSet() instanceof PipeRuleSet rules)) {
            return PipeSides.NONE;
        }

        return rules.sidesOf(typeIndex, blocks.getRotation(x, y, z));
    }

    /** The blocks of the part of the world this one is in, or null when it is not loaded. */
    private static BlockSection blocksAround(int x, int y, int z, ChunkStore chunks) {
        Ref<ChunkStore> section = chunks.getChunkSectionReferenceAtBlock(x, y, z);
        if (section == null || !section.isValid()) {
            return null;
        }
        return chunks.getStore().getComponent(section, BlockSection.getComponentType());
    }
}
