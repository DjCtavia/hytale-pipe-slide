package dev.pipeslide;

import dev.pipeslide.PathPoints.Step;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import org.joml.Vector3dc;
import org.joml.Vector3i;
import org.joml.Vector3ic;

/** Follows pipes from block to block. */
final class ConnectedPipes {

    private ConnectedPipes() {
    }

    /**
     * The open side a player heads for as they touch a pipe: the one they look at. When they look across the pipe,
     * they look at neither, so a side that leads to another pipe comes before one that leads nowhere.
     */
    static Vector3ic startSide(Vector3ic pipe, Vector3dc look, Function<Vector3ic, PipeSides> sidesAt) {
        PipeSides sides = sidesAt.apply(pipe);
        Vector3ic lookedAt = sides.towards(look);
        if (!sides.isLookedAcross(look)) {
            return lookedAt;
        }

        Vector3ic other = sides.other(lookedAt);
        boolean lookedAtGoesOn = stepAfter(new Step(pipe, other, lookedAt, sides), sidesAt) != null;
        boolean otherGoesOn = stepAfter(new Step(pipe, lookedAt, other, sides), sidesAt) != null;

        return !lookedAtGoesOn && otherGoesOn ? other : lookedAt;
    }

    /**
     * The pipes from one of them, through one of its open sides, to the last one connected that way. A closed
     * ring is followed once.
     *
     * @param sidesAt the sides of the block at a position
     * @throws IllegalArgumentException if the pipe is not open on this side
     */
    static List<Step> stepsFrom(Vector3ic startPipe, Vector3ic startSide, Function<Vector3ic, PipeSides> sidesAt) {
        PipeSides startSides = sidesAt.apply(startPipe);
        Step start = new Step(startPipe, startSides.other(startSide), startSide, startSides);
        return stepsAfter(List.of(start), sidesAt);
    }

    /** The given steps and the ones that follow, up to the longest path. */
    static List<Step> stepsAfter(List<Step> known, Function<Vector3ic, PipeSides> sidesAt) {
        List<Step> steps = new ArrayList<>(known);
        Set<Vector3ic> visited = new HashSet<>();
        for (Step step : known) {
            visited.add(step.pipe());
        }

        Step next = stepAfter(steps.getLast(), sidesAt);
        while (next != null && steps.size() < SlideConfig.MAX_PATH_PIPES && visited.add(next.pipe())) {
            steps.add(next);
            next = stepAfter(next, sidesAt);
        }

        return steps;
    }

    /**
     * The pipe that joins the side a step leaves by, on the same floor or the one below, or null.
     */
    static Step stepAfter(Step step, Function<Vector3ic, PipeSides> sidesAt) {
        Vector3ic sameFloor = step.pipe().add(step.exitSide(), new Vector3i());
        Step next = stepTo(sameFloor, step, sidesAt);
        if (next != null) {
            return next;
        }

        // The high end of a slope leads to the block above it, so a slope going down is one floor lower.
        Vector3ic floorBelow = sameFloor.sub(0, 1, 0, new Vector3i());
        return stepTo(floorBelow, step, sidesAt);
    }

    private static Step stepTo(Vector3ic candidate, Step from, Function<Vector3ic, PipeSides> sidesAt) {
        PipeSides candidateSides = sidesAt.apply(candidate);
        Vector3ic joint = PathPoints.joint(from.pipe(), from.exitSide());
        for (Vector3ic entrySide : candidateSides.open()) {
            if (PathPoints.joint(candidate, entrySide).equals(joint)) {
                return new Step(candidate, entrySide, candidateSides.other(entrySide), candidateSides);
            }
        }
        return null;
    }
}
