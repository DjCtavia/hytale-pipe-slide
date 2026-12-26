package dev.pipeslide;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.Rotation;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.RotationTuple;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import org.joml.Vector3d;
import org.joml.Vector3i;
import org.joml.Vector3ic;

/**
 * Writes the points a player's feet go through on the circuit of the photos, found by the mod itself, from the
 * first pipe and towards the east. In the package of the mod to use its classes, but never shipped with it.
 */
public final class CircuitPath {

    // Those of the smooth pipe: see Server/Item/Items/PipeSlide_Pipe_Smooth.json.
    private static final double BAR_TOP = 0.64;
    private static final double CORNER_CUT = 0.25;
    private static final Vector3ic FIRST_PIPE = new Vector3i(0, 0, 0);
    private static final Vector3ic EAST = new Vector3i(1, 0, 0);
    private static final double STEP_BLOCKS = 0.05;
    private static final double SHORTEST_LAP = 100;
    private static final double LONGEST_LAP = 2000;

    private CircuitPath() {
    }

    /** @param args the prefab to read, then the file to write */
    public static void main(String[] args) throws IOException {
        Map<Vector3ic, PipeSides> pipes = read(Path.of(args[0]));
        Path output = Path.of(args[1]);
        Files.createDirectories(output.getParent());
        Files.writeString(output, lap(pipes));
    }

    private static Map<Vector3ic, PipeSides> read(Path prefab) throws IOException {
        Map<Vector3ic, PipeSides> pipes = new HashMap<>();
        JsonObject content = JsonParser.parseString(Files.readString(prefab)).getAsJsonObject();
        for (JsonElement element : content.getAsJsonArray("blocks")) {
            JsonObject block = element.getAsJsonObject();
            if (block.has("filler")) {
                continue;
            }
            pipes.put(new Vector3i(block.get("x").getAsInt(), block.get("y").getAsInt(), block.get("z").getAsInt()),
                    sidesOf(block));
        }
        return pipes;
    }

    private static PipeSides sidesOf(JsonObject block) {
        String name = block.get("name").getAsString();
        String shape = name.contains("_Definitions_") ? name.substring(name.lastIndexOf('_') + 1)
                : PipeSides.STRAIGHT;
        int quarterTurns = block.has("rotation") ? block.get("rotation").getAsInt() : 0;
        RotationTuple rotation = RotationTuple.of(Rotation.VALUES[quarterTurns], Rotation.None);

        return PipeSides.of(shape, rotation, BAR_TOP, CORNER_CUT);
    }

    /** One point per line, as x y z, until the player is back where they started. */
    private static String lap(Map<Vector3ic, PipeSides> pipes) {
        PipeSlide slide = new PipeSlide(
                PipeTrack.from(FIRST_PIPE, EAST, block -> pipes.getOrDefault(block, PipeSides.NONE)),
                SlideSettings.DEFAULT.maxSpeed(), SlideSettings.DEFAULT);
        Vector3d start = new Vector3d(0.5, BAR_TOP, 0.5);
        Vector3d position = new Vector3d(start);
        StringBuilder points = new StringBuilder();

        for (double along = 0; along < SHORTEST_LAP || position.distance(start) > STEP_BLOCKS * 1.2;
                along += STEP_BLOCKS) {
            if (along > LONGEST_LAP) {
                throw new IllegalStateException("The circuit does not come back to its start");
            }

            if (slide.isNearTheEnd()) {
                slide.lookFurther(block -> pipes.getOrDefault(block, PipeSides.NONE));
            }

            PipeSpot spot = slide.follow(position);
            position.add(spot.toPipe());
            points.append(position.x).append(' ').append(position.y).append(' ').append(position.z).append('\n');
            position.fma(STEP_BLOCKS, spot.direction());
        }

        return points.toString();
    }
}
