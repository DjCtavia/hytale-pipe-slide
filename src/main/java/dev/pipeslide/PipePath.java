package dev.pipeslide;

import org.joml.Vector3d;
import org.joml.Vector3dc;

import java.util.Arrays;
import java.util.List;

/** The line a player follows along the top of a pipe. */
public final class PipePath {

    private static final int MINIMUM_POINTS = 2;
    private static final double SAME_POINT = 1e-9;
    private static final double SAME_DISTANCE_SQUARED = 1e-9;

    private final List<Vector3d> points;
    private final double[] startsAlong;
    private final double length;
    private final boolean isRing;

    /**
     * @param points copied: changing the list or its vectors later has no effect. A last one equal to the first makes
     *               a ring
     * @throws IllegalArgumentException with fewer than two points, or the same one twice in a row
     */
    public PipePath(List<Vector3d> points) {
        if (points.size() < MINIMUM_POINTS) {
            throw new IllegalArgumentException(
                    "A pipe path needs at least " + MINIMUM_POINTS + " points, got " + points.size());
        }
        this.points = points.stream().map(Vector3d::new).toList();
        rejectRepeatedPoints(this.points);
        this.startsAlong = startsAlongOf(this.points);
        this.length = startsAlong[startsAlong.length - 1];
        this.isRing = this.points.getFirst().distance(this.points.getLast()) < SAME_POINT;
    }

    /** The nearest spot of the whole path. */
    public PipeSpot nearest(Vector3dc position) {
        Nearest nearest = new Nearest();
        search(position, 0, length, nearest);
        return spotAt(nearest, position);
    }

    /**
     * The nearest spot close to where the player is expected, so that another part of the path passing
     * right beside them is not mistaken for theirs. A player who is not there is looked for on the whole path: after
     * a lag spike, many positions can arrive at once.
     *
     * @param expectedAlong how far along the path the player should be, in blocks; on a ring it may be past
     *                      the end, which is the start of the next lap
     */
    public PipeSpot nearestAround(Vector3dc position, double expectedAlong) {
        double from = expectedAlong - SlideConfig.SEARCH_REACH;
        double to = expectedAlong + SlideConfig.SEARCH_REACH;

        Nearest nearest = new Nearest();
        if (isRing) {
            search(position, from + length, to + length, nearest);
        }
        search(position, from, to, nearest);
        if (isRing) {
            search(position, from - length, to - length, nearest);
        }

        boolean isLost = nearest.distanceSquared > SlideConfig.CATCH_DISTANCE * SlideConfig.CATCH_DISTANCE;
        return isLost ? nearest(position) : spotAt(nearest, position);
    }

    /** The best spot found so far. */
    private static final class Nearest {
        private int section;
        private double fraction;
        private double distanceSquared = Double.MAX_VALUE;

        private void keepIfNearer(int newSection, double newFraction, double newDistanceSquared) {
            // Outside a corner two sections are equally near, give or take the rounding. The later one must win: the
            // earlier one would keep pushing the player straight on.
            boolean isNearer = newDistanceSquared <= distanceSquared + SAME_DISTANCE_SQUARED;
            if (!isNearer) {
                return;
            }

            section = newSection;
            fraction = newFraction;
            distanceSquared = newDistanceSquared;
        }
    }

    /** Looks for a nearer spot between two distances along the path. */
    private void search(Vector3dc position, double from, double to, Nearest nearest) {
        for (int section = sectionAt(from); section < points.size() - 1 && startsAlong[section] <= to; section++) {
            Vector3d start = points.get(section);
            Vector3d end = points.get(section + 1);

            double sectionLength = startsAlong[section + 1] - startsAlong[section];
            double lowest = Math.clamp((from - startsAlong[section]) / sectionLength, 0.0, 1.0);
            double highest = Math.clamp((to - startsAlong[section]) / sectionLength, 0.0, 1.0);
            double fraction = Math.clamp(fractionAlong(start, end, position), lowest, highest);

            double x = start.x + (end.x - start.x) * fraction;
            double y = start.y + (end.y - start.y) * fraction;
            double z = start.z + (end.z - start.z) * fraction;
            nearest.keepIfNearer(section, fraction, position.distanceSquared(x, y, z));
        }
    }

    /** The section at a distance along the path; the first one before the path starts. */
    private int sectionAt(double distanceAlong) {
        int found = Arrays.binarySearch(startsAlong, distanceAlong);
        int nextStart = found >= 0 ? found : -(found + 1);
        return Math.max(0, nextStart - 1);
    }

    private PipeSpot spotAt(Nearest nearest, Vector3dc position) {
        Vector3d start = points.get(nearest.section);
        Vector3d end = points.get(nearest.section + 1);
        Vector3d toPipe = start.lerp(end, nearest.fraction, new Vector3d()).sub(position);
        Vector3d direction = end.sub(start, new Vector3d()).normalize();

        double sectionLength = startsAlong[nearest.section + 1] - startsAlong[nearest.section];
        double distanceAlong = startsAlong[nearest.section] + sectionLength * nearest.fraction;
        boolean isPastEnd = !isRing && nearest.section == points.size() - 2 && nearest.fraction >= 1;

        return new PipeSpot(direction, toPipe, toPipe.length(), distanceAlong, isPastEnd);
    }

    /** The way the path sets off, of length 1. A new vector each time. */
    public Vector3d startDirection() {
        return points.get(1).sub(points.get(0), new Vector3d()).normalize();
    }

    /** Whether the path ends where it starts, so that it can be followed for ever. */
    boolean isRing() {
        return isRing;
    }

    /** In blocks. */
    public double length() {
        return length;
    }

    /** How far along the section the spot nearest to the position is, from 0 (start) to 1 (end). */
    private static double fractionAlong(Vector3dc start, Vector3dc end, Vector3dc position) {
        double x = end.x() - start.x();
        double y = end.y() - start.y();
        double z = end.z() - start.z();
        double projection = (position.x() - start.x()) * x
                + (position.y() - start.y()) * y
                + (position.z() - start.z()) * z;
        return Math.clamp(projection / start.distanceSquared(end), 0.0, 1.0);
    }

    // A section of length 0 has no direction.
    private static void rejectRepeatedPoints(List<Vector3d> points) {
        for (int i = 1; i < points.size(); i++) {
            if (points.get(i).equals(points.get(i - 1))) {
                throw new IllegalArgumentException("A pipe path has the same point twice in a row, at index " + i);
            }
        }
    }

    /** How far along the path each point is, in blocks. */
    private static double[] startsAlongOf(List<Vector3d> points) {
        double[] startsAlong = new double[points.size()];
        for (int i = 1; i < startsAlong.length; i++) {
            startsAlong[i] = startsAlong[i - 1] + points.get(i - 1).distance(points.get(i));
        }
        return startsAlong;
    }
}
