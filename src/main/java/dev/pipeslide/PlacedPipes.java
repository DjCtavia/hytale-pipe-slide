package dev.pipeslide;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.math.util.MathUtil;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.universe.world.chunk.section.BlockSection;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import org.joml.Vector3dc;
import org.joml.Vector3i;
import org.joml.Vector3ic;

/** Finds the pipes placed in a world. Only looks at loaded chunks, so it never waits for one. */
final class PlacedPipes {

    private PlacedPipes() {
    }

    /** The pipe at the player's feet or in the block below, or null. */
    static Vector3ic pipeUnder(Vector3dc feet, ChunkStore chunks) {
        int x = MathUtil.floor(feet.x());
        int y = MathUtil.floor(feet.y());
        int z = MathUtil.floor(feet.z());
        if (!sidesAt(x, y, z, chunks).isNone()) {
            return new Vector3i(x, y, z);
        }
        // The high half of a slope, or a player just above the bar.
        return sidesAt(x, y - 1, z, chunks).isNone() ? null : new Vector3i(x, y - 1, z);
    }

    static PipeSides sidesAt(Vector3ic block, ChunkStore chunks) {
        return sidesAt(block.x(), block.y(), block.z(), chunks);
    }

    private static PipeSides sidesAt(int x, int y, int z, ChunkStore chunks) {
        Ref<ChunkStore> section = chunks.getChunkSectionReferenceAtBlock(x, y, z);
        if (section == null || !section.isValid()) {
            return PipeSides.NONE;
        }
        BlockSection blocks = chunks.getStore().getComponent(section, BlockSection.getComponentType());
        // A block whose hitbox reaches into the next one, like the slope, fills it with copies of itself.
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
}
