package dev.pipeslide;

import com.hypixel.hytale.server.core.asset.type.blocktype.config.RotationTuple;
import java.util.List;
import org.joml.Vector3dc;
import org.joml.Vector3i;
import org.joml.Vector3ic;

/** Which sides of a pipe block lead to another pipe. */
public final class PipeSides {

    // The game names the states of a block "*<block>_State_Definitions_<state>".
    static final String STRAIGHT = "PipeSlide_Pipe";
    static final String CORNER = "*PipeSlide_Pipe_State_Definitions_Corner";
    static final String SLOPE = "*PipeSlide_Pipe_State_Definitions_Slope";

    // Hytale's axes: north is -Z, east is +X, south is +Z.
    private static final Vector3ic NORTH = new Vector3i(0, 0, -1);
    private static final Vector3ic EAST = new Vector3i(1, 0, 0);
    private static final Vector3ic SOUTH = new Vector3i(0, 0, 1);
    private static final Vector3ic NORTH_AND_UP = new Vector3i(0, 1, -1);

    private PipeSides() {
    }

    /**
     * The two open sides of a pipe, each as the step from the pipe to the block it leads to. Empty for
     * any other block.
     */
    public static List<Vector3ic> openSides(String blockTypeId, RotationTuple rotation) {
        List<Vector3ic> sides = openSidesBeforeRotation(blockTypeId);
        // Most blocks are not pipes, and this is asked on every tick for every player.
        return sides.isEmpty() ? sides : sides.stream().map(side -> rotated(side, rotation)).toList();
    }

    /** The side closest to where the player looks, whether they look up or down. */
    public static Vector3ic sideTowards(List<Vector3ic> sides, Vector3dc lookDirection) {
        Vector3ic first = sides.get(0);
        Vector3ic second = sides.get(1);
        return alignment(first, lookDirection) >= alignment(second, lookDirection) ? first : second;
    }

    private static double alignment(Vector3ic side, Vector3dc lookDirection) {
        return side.x() * lookDirection.x() + side.z() * lookDirection.z();
    }

    // The same sides as in Server/Item/ConnectedBlockRuleSets/PipeSlide_Pipe.json.
    private static List<Vector3ic> openSidesBeforeRotation(String blockTypeId) {
        return switch (blockTypeId) {
            case STRAIGHT -> List.of(NORTH, SOUTH);
            case CORNER -> List.of(SOUTH, EAST);
            case SLOPE -> List.of(NORTH_AND_UP, SOUTH);
            default -> List.of();
        };
    }

    private static Vector3ic rotated(Vector3ic side, RotationTuple rotation) {
        Vector3i result = new Vector3i(side);
        rotation.applyRotationTo(result);
        return result;
    }
}
