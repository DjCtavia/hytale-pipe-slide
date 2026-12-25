package dev.pipeslide;

import java.util.ArrayList;
import java.util.List;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.joml.Vector3ic;

/** Turns a row of connected pipes into the points a player's feet go through. */
final class PathPoints {

    /** A pipe of the row, with the sides the path enters and leaves it by. */
    record Step(Vector3ic pipe, Vector3ic entrySide, Vector3ic exitSide, boolean isSmoothCorner) {

        private boolean goesUp() {
            return exitSide.y() > 0;
        }

        private boolean goesDown() {
            return entrySide.y() > 0;
        }
    }

    // Top of the bar inside its block, from Server/Item/Block/Hitboxes/PipeSlide_Bar.json.
    private static final double BAR_TOP = 0.64;
    // Measured at 0.325 blocks against the side of a bar, plus a little room.
    private static final double HALF_PLAYER_WIDTH = 0.35;
    // A smooth corner leaves the straight line this far from the middle of its block, as its model does.
    private static final double SMOOTH_CUT = 0.25;
    private static final double SAME_POINT = 1e-9;
    private static final double SAME_DIRECTION = 1 - 1e-9;

    private PathPoints() {
    }

    /**
     * The hitbox of a slope is a staircase, and the player's body meets each stair before the middle of
     * their feet does. So the path goes up early and comes down late, which keeps it above the stairs.
     */
    static List<Vector3d> along(List<Step> steps) {
        List<Vector3d> points = new ArrayList<>();
        // The first and last points stay on the edges, so that a closed ring ends where it starts.
        points.add(edge(steps.getFirst().pipe, steps.getFirst().entrySide));
        for (int i = 0; i < steps.size(); i++) {
            Step step = steps.get(i);
            if (step.goesUp()) {
                addClimb(points, step, i == 0 ? null : steps.get(i - 1));
            } else if (step.goesDown()) {
                add(points, besideEdge(step.pipe, step.entrySide, step.exitSide));
                if (i < steps.size() - 1) {
                    add(points, besideEdge(step.pipe, step.exitSide, step.exitSide));
                }
            } else if (step.isSmoothCorner) {
                add(points, beforeCentre(step.pipe, step.entrySide));
                add(points, beforeCentre(step.pipe, step.exitSide));
            } else {
                add(points, centre(step.pipe));
            }
        }
        add(points, edge(steps.getLast().pipe, steps.getLast().exitSide));
        return points;
    }

    private static void addClimb(List<Vector3d> points, Step step, Step previous) {
        if (previous != null && previous.goesDown()) {
            // At the bottom of a valley the player touches both slopes, so their feet stay above it.
            points.removeLast();
            add(points, edge(step.pipe, step.entrySide).add(0, HALF_PLAYER_WIDTH, 0));
        } else if (previous != null) {
            add(points, besideEdge(step.pipe, step.entrySide, step.entrySide));
        }
        add(points, besideEdge(step.pipe, step.exitSide, step.entrySide));
    }

    /** Where the top of the bar meets a side of its block. */
    static Vector3d edge(Vector3ic pipe, Vector3ic side) {
        // Whole numbers first: two pipes that join then give exactly the same height.
        return new Vector3d(pipe.x() + 0.5 + side.x() * 0.5, pipe.y() + side.y() + BAR_TOP,
                pipe.z() + 0.5 + side.z() * 0.5);
    }

    /** Half a player away from an edge on both axes, as their body is a square, towards the low side of the slope. */
    private static Vector3d besideEdge(Vector3ic pipe, Vector3ic side, Vector3ic lowSide) {
        return edge(pipe, side).add(lowSide.x() * HALF_PLAYER_WIDTH, 0, lowSide.z() * HALF_PLAYER_WIDTH);
    }

    /** Where a smooth corner bends, on the way from a side to the middle of the block. */
    private static Vector3d beforeCentre(Vector3ic pipe, Vector3ic side) {
        return centre(pipe).add(side.x() * SMOOTH_CUT, 0, side.z() * SMOOTH_CUT);
    }

    private static Vector3d centre(Vector3ic pipe) {
        return new Vector3d(pipe.x() + 0.5, pipe.y() + BAR_TOP, pipe.z() + 0.5);
    }

    // Points in the middle of a straight line are dropped, so a long pipe stays quick to search.
    private static void add(List<Vector3d> points, Vector3d point) {
        // Two slopes in a row share a point.
        if (points.getLast().distance(point) < SAME_POINT) {
            return;
        }
        if (points.size() >= 2 && isStraightOn(points.get(points.size() - 2), points.getLast(), point)) {
            points.removeLast();
        }
        points.add(point);
    }

    private static boolean isStraightOn(Vector3dc from, Vector3dc middle, Vector3dc to) {
        Vector3d incoming = middle.sub(from, new Vector3d()).normalize();
        Vector3d outgoing = to.sub(middle, new Vector3d()).normalize();
        return incoming.dot(outgoing) > SAME_DIRECTION;
    }
}
