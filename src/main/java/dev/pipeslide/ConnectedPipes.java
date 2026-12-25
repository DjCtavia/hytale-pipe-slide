package dev.pipeslide;

import dev.pipeslide.PathPoints.Step;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.joml.Vector3i;
import org.joml.Vector3ic;

/** Follows pipes from block to block to find the path along their top. */
public final class ConnectedPipes {

    private ConnectedPipes() {
    }

    /**
     * The path from a pipe, through one of its open sides, to the last pipe connected that way. It runs
     * from edge to edge, so a closed ring ends exactly where it starts and can be followed for ever.
     *
     * @param openSidesAt the open sides of the block at a position, as {@link PipeSides} gives them
     */
    public static PipePath pathFrom(Vector3ic startPipe, Vector3ic startSide,
            Function<Vector3ic, List<Vector3ic>> openSidesAt) {
        return new PipePath(pointsFrom(startPipe, startSide, openSidesAt));
    }

    static List<Vector3d> pointsFrom(Vector3ic startPipe, Vector3ic startSide,
            Function<Vector3ic, List<Vector3ic>> openSidesAt) {
        Vector3ic entrySide = otherSide(openSidesAt.apply(startPipe), startSide);
        List<Step> steps = new ArrayList<>();
        Set<Vector3ic> visited = new HashSet<>();

        Step step = new Step(startPipe, entrySide, startSide);
        while (step != null && steps.size() < SlideConfig.MAX_PATH_PIPES && visited.add(step.pipe())) {
            steps.add(step);
            step = nextStep(step.pipe(), step.exitSide(), openSidesAt);
        }
        return PathPoints.along(steps);
    }

    /** The pipe that joins this side, or null. */
    private static Step nextStep(Vector3ic pipe, Vector3ic side, Function<Vector3ic, List<Vector3ic>> openSidesAt) {
        Vector3ic sameFloor = pipe.add(side, new Vector3i());
        Step step = stepTo(sameFloor, pipe, side, openSidesAt);
        // The high end of a slope is one block above it, so a slope going down is one floor lower.
        return step != null ? step : stepTo(sameFloor.sub(0, 1, 0, new Vector3i()), pipe, side, openSidesAt);
    }

    private static Step stepTo(Vector3ic candidate, Vector3ic pipe, Vector3ic side,
            Function<Vector3ic, List<Vector3ic>> openSidesAt) {
        List<Vector3ic> candidateSides = openSidesAt.apply(candidate);
        Vector3dc joint = PathPoints.edge(pipe, side);
        for (Vector3ic entrySide : candidateSides) {
            if (PathPoints.edge(candidate, entrySide).equals(joint)) {
                return new Step(candidate, entrySide, otherSide(candidateSides, entrySide));
            }
        }
        return null;
    }

    private static Vector3ic otherSide(List<Vector3ic> sides, Vector3ic side) {
        if (!sides.contains(side)) {
            throw new IllegalArgumentException("The pipe is not open on side " + side + ", only on " + sides);
        }
        return sides.get(0).equals(side) ? sides.get(1) : sides.get(0);
    }
}
