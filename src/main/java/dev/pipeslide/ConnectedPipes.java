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
     * @param sidesAt the sides of the block at a position
     */
    public static PipePath pathFrom(Vector3ic startPipe, Vector3ic startSide,
            Function<Vector3ic, PipeSides> sidesAt) {
        return new PipePath(pointsFrom(startPipe, startSide, sidesAt));
    }

    static List<Vector3d> pointsFrom(Vector3ic startPipe, Vector3ic startSide,
            Function<Vector3ic, PipeSides> sidesAt) {
        PipeSides startSides = sidesAt.apply(startPipe);
        List<Step> steps = new ArrayList<>();
        Set<Vector3ic> visited = new HashSet<>();

        Step step = new Step(startPipe, startSides.other(startSide), startSide, startSides.isSmoothCorner());
        while (step != null && steps.size() < SlideConfig.MAX_PATH_PIPES && visited.add(step.pipe())) {
            steps.add(step);
            step = nextStep(step.pipe(), step.exitSide(), sidesAt);
        }
        return PathPoints.along(steps);
    }

    /** The pipe that joins this side, or null. */
    private static Step nextStep(Vector3ic pipe, Vector3ic side, Function<Vector3ic, PipeSides> sidesAt) {
        Vector3ic sameFloor = pipe.add(side, new Vector3i());
        Step step = stepTo(sameFloor, pipe, side, sidesAt);
        // The high end of a slope is one block above it, so a slope going down is one floor lower.
        return step != null ? step : stepTo(sameFloor.sub(0, 1, 0, new Vector3i()), pipe, side, sidesAt);
    }

    private static Step stepTo(Vector3ic candidate, Vector3ic pipe, Vector3ic side,
            Function<Vector3ic, PipeSides> sidesAt) {
        PipeSides candidateSides = sidesAt.apply(candidate);
        Vector3dc joint = PathPoints.edge(pipe, side);
        for (Vector3ic entrySide : candidateSides.open()) {
            if (PathPoints.edge(candidate, entrySide).equals(joint)) {
                return new Step(candidate, entrySide, candidateSides.other(entrySide), candidateSides.isSmoothCorner());
            }
        }
        return null;
    }
}
