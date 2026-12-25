package dev.pipeslide;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.math.util.MathUtil;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.universe.world.chunk.section.BlockSection;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import java.util.List;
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
        if (!openSidesAt(x, y, z, chunks).isEmpty()) {
            return new Vector3i(x, y, z);
        }
        // The high half of a slope, or a player just above the bar.
        return openSidesAt(x, y - 1, z, chunks).isEmpty() ? null : new Vector3i(x, y - 1, z);
    }

    /** Empty where there is no pipe. */
    static List<Vector3ic> openSidesAt(Vector3ic block, ChunkStore chunks) {
        return openSidesAt(block.x(), block.y(), block.z(), chunks);
    }

    private static List<Vector3ic> openSidesAt(int x, int y, int z, ChunkStore chunks) {
        Ref<ChunkStore> section = chunks.getChunkSectionReferenceAtBlock(x, y, z);
        if (section == null || !section.isValid()) {
            return List.of();
        }
        BlockSection blocks = chunks.getStore().getComponent(section, BlockSection.getComponentType());
        // A block whose hitbox reaches into the next one, like the slope, fills it with copies of itself.
        if (blocks == null || blocks.getFiller(x, y, z) != 0) {
            return List.of();
        }
        BlockType type = BlockType.getAssetMap().getAsset(blocks.get(x, y, z));
        return type == null ? List.of() : PipeSides.openSides(type.getId(), blocks.getRotation(x, y, z));
    }
}
