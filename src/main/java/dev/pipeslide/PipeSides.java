package dev.pipeslide;

import com.hypixel.hytale.server.core.asset.type.blocktype.config.RotationTuple;
import java.util.List;
import org.joml.Vector3dc;
import org.joml.Vector3i;
import org.joml.Vector3ic;

/**
 * Which sides of a pipe block lead to another pipe.
 *
 * @param open           the two open sides, each as the step from the pipe to the block it leads to
 * @param isSmoothCorner whether the pipe cuts its corner at 45 degrees
 */
public record PipeSides(List<Vector3ic> open, boolean isSmoothCorner) {

    /** The sides of any block that is not a pipe. */
    public static final PipeSides NONE = new PipeSides(List.of(), false);

    // The game names the states of a block "*<block>_State_Definitions_<state>".
    static final String STRAIGHT = "PipeSlide_Pipe";
    static final String CORNER = "*PipeSlide_Pipe_State_Definitions_Corner";
    static final String SLOPE = "*PipeSlide_Pipe_State_Definitions_Slope";
    static final String DIAGONAL = "*PipeSlide_Pipe_State_Definitions_Diagonal";
    static final String DIAGONAL_SLOPE = "*PipeSlide_Pipe_State_Definitions_DiagonalSlope";
    static final String HALF_TURN_LEFT = "*PipeSlide_Pipe_State_Definitions_HalfTurnLeft";
    static final String HALF_TURN_RIGHT = "*PipeSlide_Pipe_State_Definitions_HalfTurnRight";
    static final String SMOOTH_STRAIGHT = "PipeSlide_Pipe_Smooth";
    static final String SMOOTH_CORNER = "*PipeSlide_Pipe_Smooth_State_Definitions_Corner";
    static final String SMOOTH_SLOPE = "*PipeSlide_Pipe_Smooth_State_Definitions_Slope";
    static final String SMOOTH_DIAGONAL = "*PipeSlide_Pipe_Smooth_State_Definitions_Diagonal";
    static final String SMOOTH_DIAGONAL_SLOPE = "*PipeSlide_Pipe_Smooth_State_Definitions_DiagonalSlope";
    static final String SMOOTH_HALF_TURN_LEFT = "*PipeSlide_Pipe_Smooth_State_Definitions_HalfTurnLeft";
    static final String SMOOTH_HALF_TURN_RIGHT = "*PipeSlide_Pipe_Smooth_State_Definitions_HalfTurnRight";

    // Hytale's axes: north is -Z, east is +X, south is +Z.
    private static final Vector3ic NORTH = new Vector3i(0, 0, -1);
    private static final Vector3ic EAST = new Vector3i(1, 0, 0);
    private static final Vector3ic SOUTH = new Vector3i(0, 0, 1);
    private static final Vector3ic NORTH_AND_UP = new Vector3i(0, 1, -1);
    private static final Vector3ic NORTH_EAST = new Vector3i(1, 0, -1);
    private static final Vector3ic NORTH_EAST_AND_UP = new Vector3i(1, 1, -1);
    private static final Vector3ic NORTH_WEST = new Vector3i(-1, 0, -1);
    private static final Vector3ic SOUTH_WEST = new Vector3i(-1, 0, 1);

    /** The sides of a block, or {@link #NONE}. */
    public static PipeSides of(String blockTypeId, RotationTuple rotation) {
        // The same sides as in Server/Item/ConnectedBlockRuleSets/PipeSlide_Pipe.json.
        return switch (blockTypeId) {
            case STRAIGHT, SMOOTH_STRAIGHT -> rotated(NORTH, SOUTH, false, rotation);
            case CORNER -> rotated(SOUTH, EAST, false, rotation);
            case SMOOTH_CORNER -> rotated(SOUTH, EAST, true, rotation);
            case SLOPE, SMOOTH_SLOPE -> rotated(NORTH_AND_UP, SOUTH, false, rotation);
            case DIAGONAL, SMOOTH_DIAGONAL -> rotated(NORTH_EAST, SOUTH_WEST, false, rotation);
            case DIAGONAL_SLOPE, SMOOTH_DIAGONAL_SLOPE -> rotated(NORTH_EAST_AND_UP, SOUTH_WEST, false, rotation);
            case HALF_TURN_LEFT, SMOOTH_HALF_TURN_LEFT -> rotated(SOUTH, NORTH_WEST, false, rotation);
            case HALF_TURN_RIGHT, SMOOTH_HALF_TURN_RIGHT -> rotated(SOUTH, NORTH_EAST, false, rotation);
            default -> NONE;
        };
    }

    public boolean isNone() {
        return open.isEmpty();
    }

    /** The side closest to where the player looks, whether they look up or down. */
    public Vector3ic towards(Vector3dc lookDirection) {
        Vector3ic first = open.get(0);
        Vector3ic second = open.get(1);
        return alignment(first, lookDirection) >= alignment(second, lookDirection) ? first : second;
    }

    /** The open side other than this one. */
    public Vector3ic other(Vector3ic side) {
        if (!open.contains(side)) {
            throw new IllegalArgumentException("The pipe is not open on side " + side + ", only on " + open);
        }
        return open.get(0).equals(side) ? open.get(1) : open.get(0);
    }

    private static double alignment(Vector3ic side, Vector3dc lookDirection) {
        // Divided by the length, because the block at a corner is further away than the one at a side.
        double length = Math.sqrt(side.x() * side.x() + side.z() * side.z());
        return (side.x() * lookDirection.x() + side.z() * lookDirection.z()) / length;
    }

    private static PipeSides rotated(Vector3ic oneSide, Vector3ic otherSide, boolean isSmoothCorner,
            RotationTuple rotation) {
        return new PipeSides(List.of(rotated(oneSide, rotation), rotated(otherSide, rotation)), isSmoothCorner);
    }

    private static Vector3ic rotated(Vector3ic side, RotationTuple rotation) {
        Vector3i result = new Vector3i(side);
        rotation.applyRotationTo(result);
        return result;
    }
}
