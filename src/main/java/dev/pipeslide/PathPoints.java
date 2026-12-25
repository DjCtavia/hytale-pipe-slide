package dev.pipeslide;

import java.util.ArrayList;
import java.util.List;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.joml.Vector3i;
import org.joml.Vector3ic;

/** Turns a row of connected pipes into the points a player's feet go through. */
final class PathPoints {

    /** A pipe of the row, with the sides the path enters and leaves it by. */
    record Step(Vector3ic pipe, Vector3ic entrySide, Vector3ic exitSide, PipeSides sides) {

        private boolean goesUp() {
            return exitSide.y() > 0;
        }

        private boolean goesDown() {
            return entrySide.y() > 0;
        }
    }

    // Measured at 0.325 blocks against the side of a bar, plus a little room.
    private static final double HALF_PLAYER_WIDTH = 0.35;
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
        Step first = steps.getFirst();
        Step last = steps.getLast();
        points.add(edge(first, first.entrySide));
        for (int i = 0; i < steps.size(); i++) {
            Step step = steps.get(i);
            if (step.goesUp()) {
                addClimb(points, step, i == 0 ? null : steps.get(i - 1));
            } else if (step.goesDown()) {
                add(points, besideEdge(step, step.entrySide, step.exitSide));
                if (i < steps.size() - 1) {
                    add(points, besideEdge(step, step.exitSide, step.exitSide));
                }
            } else {
                boolean comesFromSlope = i > 0 && steps.get(i - 1).goesDown();
                boolean leadsToSlope = i < steps.size() - 1 && steps.get(i + 1).goesUp();
                // Without a cut, both are the middle of the block.
                add(points, whereItTurns(step, step.entrySide, comesFromSlope));
                add(points, whereItTurns(step, step.exitSide, leadsToSlope));
            }
        }
        // A closed ring ends exactly where it starts, even if its first and last bars have two heights.
        boolean isRing = joint(last.pipe, last.exitSide).equals(joint(first.pipe, first.entrySide));
        add(points, isRing ? new Vector3d(points.getFirst()) : edge(last, last.exitSide));
        return points;
    }

    private static void addClimb(List<Vector3d> points, Step step, Step previous) {
        if (previous != null && previous.goesDown()) {
            // At the bottom of a valley the player touches both slopes, so their feet stay above it.
            points.removeLast();
            add(points, edge(step, step.entrySide).add(0, HALF_PLAYER_WIDTH, 0));
        } else if (previous != null) {
            add(points, besideEdge(step, step.entrySide, step.entrySide));
        }
        add(points, besideEdge(step, step.exitSide, step.entrySide));
    }

    /**
     * Where a pipe meets the next one on a side. Two pipes join if this is the same for both, so it is made of
     * whole numbers: half blocks across, and the floor.
     */
    static Vector3ic joint(Vector3ic pipe, Vector3ic side) {
        return new Vector3i(2 * pipe.x() + side.x(), pipe.y() + side.y(), 2 * pipe.z() + side.z());
    }

    /** Where the top of the bar meets a side of its block. */
    private static Vector3d edge(Step step, Vector3ic side) {
        // Whole numbers first: two bars as high as each other then give exactly the same height.
        return new Vector3d(step.pipe.x() + 0.5 + side.x() * 0.5, step.pipe.y() + side.y() + step.sides.barTop(),
                step.pipe.z() + 0.5 + side.z() * 0.5);
    }

    /** Half a player away from an edge on both axes, as their body is a square, towards the low side of the slope. */
    private static Vector3d besideEdge(Step step, Vector3ic side, Vector3ic lowSide) {
        return edge(step, side).add(lowSide.x() * HALF_PLAYER_WIDTH, 0, lowSide.z() * HALF_PLAYER_WIDTH);
    }

    /** Where the bar turns, on the way from a side to the middle of the block. */
    private static Vector3d whereItTurns(Step step, Vector3ic side, boolean isBesideSlope) {
        // The way up or down a slope takes the last half player of this block: turning in it would lead back.
        double longestCut = isBesideSlope ? 0.5 - HALF_PLAYER_WIDTH : 0.5;
        double cut = Math.min(step.sides.cornerCut(), longestCut);
        return new Vector3d(step.pipe.x() + 0.5 + side.x() * cut, step.pipe.y() + step.sides.barTop(),
                step.pipe.z() + 0.5 + side.z() * cut);
    }

    // Points in the middle of a straight line are dropped, so a long pipe stays quick to search.
    private static void add(List<Vector3d> points, Vector3d point) {
        // Two slopes in a row share a point. If their bars have two heights, the player goes over the higher one.
        Vector3d last = points.getLast();
        if (Math.hypot(last.x - point.x, last.z - point.z) < SAME_POINT) {
            last.y = Math.max(last.y, point.y);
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
