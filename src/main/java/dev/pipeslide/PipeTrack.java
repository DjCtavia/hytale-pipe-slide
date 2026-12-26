package dev.pipeslide;

import dev.pipeslide.PathPoints.Step;
import java.util.List;
import java.util.function.Function;
import org.joml.Vector3ic;

/** The pipes a slide follows, and the path along them. Never changes: going further makes a new one. */
record PipeTrack(PipePath path, List<Step> steps) {

    /**
     * The track from a pipe, through one of its open sides.
     *
     * @param sidesAt the sides of the block at a position
     * @throws IllegalArgumentException if the pipe is not open on this side
     */
    static PipeTrack from(Vector3ic startPipe, Vector3ic startSide, Function<Vector3ic, PipeSides> sidesAt) {
        return of(ConnectedPipes.stepsFrom(startPipe, startSide, sidesAt));
    }

    private static PipeTrack of(List<Step> steps) {
        return new PipeTrack(new PipePath(PathPoints.along(steps)), steps);
    }

    /** Whether a pipe follows the last one. */
    boolean goesOn(Function<Vector3ic, PipeSides> sidesAt) {
        return ConnectedPipes.stepAfter(steps.getLast(), sidesAt) != null;
    }

    /** The last pipes only, enough to hold a player who is near the end. */
    PipeTrack lastPart() {
        return of(steps.subList(Math.max(0, steps.size() - SlideConfig.KEPT_PIPES), steps.size()));
    }

    /** This track and the pipes that follow. The pipes already known are not read again: they may be broken. */
    PipeTrack continued(Function<Vector3ic, PipeSides> sidesAt) {
        return of(ConnectedPipes.stepsAfter(steps, sidesAt));
    }
}
