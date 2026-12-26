package dev.pipeslide.screenshots;

import com.google.gson.Gson;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractAsyncCommand;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.chunk.section.BlockSection;
import com.hypixel.hytale.server.core.universe.world.chunk.section.FluidSection;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import org.joml.Vector3ic;

/**
 * /recordland: writes every block of the land of the photos, without the circuit, for the tools that plan the
 * circuit and the camera. land.vox holds one short per block, by y, then z, then x; land.json says what they mean.
 */
final class RecordLandCommand extends AbstractAsyncCommand {

    private static final Path FOLDER = Path.of("land");
    private static final int AIR = 0;
    private static final int WATER = 1;
    private static final int FIRST_BLOCK = 2;

    private record About(List<Integer> corner, List<Integer> size, Map<Integer, String> names) {
    }

    RecordLandCommand() {
        super("recordland", "Writes the land of the photos in the folder land");
    }

    @Override
    protected CompletableFuture<Void> executeAsync(CommandContext context) {
        return PhotoWorld.openLand().thenCompose(land -> CompletableFuture.runAsync(() -> record(land.world()),
                land.world())).whenComplete((recorded, problem) -> PhotoWorld.close());
    }

    /** To call on the thread of this world, the only one that may read its blocks. */
    private static void record(World world) {
        try {
            write(world);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void write(World world) throws IOException {
        Files.createDirectories(FOLDER);
        Map<String, Integer> numbers = writeBlocks(world.getChunkStore());
        // Last: the tools wait for this one, and read both.
        writeAbout(numbers);
    }

    /** Returns the number given to each kind of block. */
    private static Map<String, Integer> writeBlocks(ChunkStore chunks) throws IOException {
        Vector3ic from = PhotoWorld.LAND_FROM;
        Vector3ic to = PhotoWorld.LAND_TO;
        Map<String, Integer> numbers = new HashMap<>();

        try (DataOutputStream file = new DataOutputStream(new BufferedOutputStream(
                Files.newOutputStream(FOLDER.resolve("land.vox"))))) {
            for (int y = from.y(); y <= to.y(); y++) {
                for (int z = from.z(); z <= to.z(); z++) {
                    for (int x = from.x(); x <= to.x(); x++) {
                        file.writeShort(numberOf(chunks, x, y, z, numbers));
                    }
                }
            }
        }

        return numbers;
    }

    private static void writeAbout(Map<String, Integer> numbers) throws IOException {
        Map<Integer, String> names = new HashMap<>();
        numbers.forEach((name, number) -> names.put(number, name));

        Vector3ic from = PhotoWorld.LAND_FROM;
        Vector3ic to = PhotoWorld.LAND_TO;
        About about = new About(List.of(from.x(), from.y(), from.z()),
                List.of(to.x() - from.x() + 1, to.y() - from.y() + 1, to.z() - from.z() + 1), names);

        // Whoever waits for this file must find it whole: it only gets its name once it is written.
        Path partial = FOLDER.resolve("land.json.part");
        Files.writeString(partial, new Gson().toJson(about));
        Files.move(partial, FOLDER.resolve("land.json"));
    }

    private static int numberOf(ChunkStore chunks, int x, int y, int z, Map<String, Integer> numbers) {
        var section = chunks.getChunkSectionReferenceAtBlock(x, y, z);
        int block = chunks.getStore().getComponent(section, BlockSection.getComponentType()).get(x, y, z);
        if (block != BlockType.EMPTY_ID) {
            String name = BlockType.getAssetMap().getAsset(block).getId();
            return numbers.computeIfAbsent(name, unknown -> numbers.size() + FIRST_BLOCK);
        }

        FluidSection fluids = chunks.getStore().getComponent(section, FluidSection.getComponentType());
        return fluids != null && fluids.getFluidId(x, y, z) != 0 ? WATER : AIR;
    }
}
