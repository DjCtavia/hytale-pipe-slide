package dev.pipeslide;

import com.hypixel.hytale.server.core.asset.type.blocktype.config.RotationTuple;
import java.util.List;
import org.joml.Vector3dc;
import org.joml.Vector3i;
import org.joml.Vector3ic;

/**
 * Which sides of a pipe block lead to another pipe, and how the bar goes from one to the other.
 *
 * @param open      the two open sides, each as the step from the pipe to the block it leads to
 * @param barTop    height of the top of the bar inside its block, in blocks
 * @param cornerCut how far from the middle of the block the bar starts to turn, in blocks; 0 if it does not cut
 */
public record PipeSides(List<Vector3ic> open, double barTop, double cornerCut) {

    /** The sides of any block that is not a pipe. */
    public static final PipeSides NONE = new PipeSides(List.of(), 0, 0);

    // The shapes of Server/Item/ConnectedBlockRuleSets/PipeSlide_Pipe.json.
    static final String STRAIGHT = "Straight";
    static final String CORNER = "Corner";
    static final String SLOPE = "Slope";
    static final String DIAGONAL = "Diagonal";
    static final String DIAGONAL_SLOPE = "DiagonalSlope";
    static final String HALF_TURN_LEFT = "HalfTurnLeft";
    static final String HALF_TURN_RIGHT = "HalfTurnRight";

    private static final double COS_45 = Math.sqrt(0.5);

    // Hytale's axes: north is -Z, east is +X, south is +Z.
    private static final Vector3ic NORTH = new Vector3i(0, 0, -1);
    private static final Vector3ic EAST = new Vector3i(1, 0, 0);
    private static final Vector3ic SOUTH = new Vector3i(0, 0, 1);
    private static final Vector3ic NORTH_AND_UP = new Vector3i(0, 1, -1);
    private static final Vector3ic NORTH_EAST = new Vector3i(1, 0, -1);
    private static final Vector3ic NORTH_EAST_AND_UP = new Vector3i(1, 1, -1);
    private static final Vector3ic NORTH_WEST = new Vector3i(-1, 0, -1);
    private static final Vector3ic SOUTH_WEST = new Vector3i(-1, 0, 1);

    /** The sides of a block that plays a shape, or {@link #NONE} for a shape that is not one of a pipe. */
    static PipeSides of(String shape, RotationTuple rotation, double barTop, double cornerCut) {
        return switch (shape) {
            case STRAIGHT -> new PipeSides(rotated(NORTH, SOUTH, rotation), barTop, 0);
            case CORNER -> new PipeSides(rotated(SOUTH, EAST, rotation), barTop, cornerCut);
            case SLOPE -> new PipeSides(rotated(NORTH_AND_UP, SOUTH, rotation), barTop, 0);
            case DIAGONAL -> new PipeSides(rotated(NORTH_EAST, SOUTH_WEST, rotation), barTop, 0);
            case DIAGONAL_SLOPE -> new PipeSides(rotated(NORTH_EAST_AND_UP, SOUTH_WEST, rotation), barTop, 0);
            case HALF_TURN_LEFT -> new PipeSides(rotated(SOUTH, NORTH_WEST, rotation), barTop, 0);
            case HALF_TURN_RIGHT -> new PipeSides(rotated(SOUTH, NORTH_EAST, rotation), barTop, 0);
            default -> NONE;
        };
    }

    /** Whether this is not a pipe. */
    public boolean isNone() {
        return open.isEmpty();
    }

    /** The side closest to where the player looks, whether they look up or down. */
    public Vector3ic towards(Vector3dc lookDirection) {
        Vector3ic first = open.get(0);
        Vector3ic second = open.get(1);
        return alignment(first, lookDirection) >= alignment(second, lookDirection) ? first : second;
    }

    /** Whether the player looks at neither side: both are further than 45 degrees from where they look. */
    boolean isLookedAcross(Vector3dc lookDirection) {
        double reach = Math.hypot(lookDirection.x(), lookDirection.z()) * COS_45;
        return Math.abs(alignment(open.get(0), lookDirection)) < reach
                && Math.abs(alignment(open.get(1), lookDirection)) < reach;
    }

    /**
     * The open side other than this one.
     *
     * @throws IllegalArgumentException if the pipe is not open on this side
     */
    public Vector3ic other(Vector3ic side) {
        if (!open.contains(side)) {
            throw new IllegalArgumentException("The pipe is not open on side " + side + ", only on " + open);
        }
        return open.get(0).equals(side) ? open.get(1) : open.get(0);
    }

    /** How well a side matches the look: the higher, the closer. */
    private static double alignment(Vector3ic side, Vector3dc lookDirection) {
        // The block at a corner is further away than the one at a side, and would win by that alone.
        double sideLength = Math.sqrt(side.x() * side.x() + side.z() * side.z());
        return (side.x() * lookDirection.x() + side.z() * lookDirection.z()) / sideLength;
    }

    private static List<Vector3ic> rotated(Vector3ic oneSide, Vector3ic otherSide, RotationTuple rotation) {
        return List.of(rotated(oneSide, rotation), rotated(otherSide, rotation));
    }

    private static Vector3ic rotated(Vector3ic side, RotationTuple rotation) {
        Vector3i result = new Vector3i(side);
        rotation.applyRotationTo(result);
        return result;
    }
}
