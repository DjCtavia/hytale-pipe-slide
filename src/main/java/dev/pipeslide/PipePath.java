package dev.pipeslide;

import org.joml.Vector3d;
import org.joml.Vector3dc;

import java.util.List;

/** The line a player follows along the top of a pipe. */
public final class PipePath {

    private static final int MINIMUM_POINTS = 2;

    private final List<Vector3d> points;
    private final double length;

    public PipePath(List<Vector3d> points) {
        if (points.size() < MINIMUM_POINTS) {
            throw new IllegalArgumentException(
                    "A pipe path needs at least " + MINIMUM_POINTS + " points, got " + points.size());
        }
        // JOML vectors are mutable: the list and each point are copied.
        this.points = points.stream().map(Vector3d::new).toList();
        rejectRepeatedPoints(this.points);
        this.length = lengthOf(this.points);
    }

    public PipeSpot nearest(Vector3dc position) {
        int nearestSection = 0;
        double nearestFraction = 0;
        double nearestDistanceSquared = Double.MAX_VALUE;
        double nearestDistanceAlong = 0;
        double sectionStartAlong = 0;

        for (int section = 0; section < points.size() - 1; section++) {
            Vector3d start = points.get(section);
            Vector3d end = points.get(section + 1);
            double sectionLength = start.distance(end);
            double fraction = fractionAlong(start, end, position);
            double x = start.x + (end.x - start.x) * fraction;
            double y = start.y + (end.y - start.y) * fraction;
            double z = start.z + (end.z - start.z) * fraction;
            double distanceSquared = position.distanceSquared(x, y, z);

            // "<=": outside a corner both sections are equally near. Taking the later one turns the
            // player; taking the earlier one would keep pushing them straight on.
            if (distanceSquared <= nearestDistanceSquared) {
                nearestSection = section;
                nearestFraction = fraction;
                nearestDistanceSquared = distanceSquared;
                nearestDistanceAlong = sectionStartAlong + sectionLength * fraction;
            }
            sectionStartAlong += sectionLength;
        }

        Vector3d start = points.get(nearestSection);
        Vector3d end = points.get(nearestSection + 1);
        Vector3d toPipe = start.lerp(end, nearestFraction, new Vector3d()).sub(position);
        Vector3d direction = end.sub(start, new Vector3d()).normalize();
        boolean isPastEnd = nearestSection == points.size() - 2 && nearestFraction >= 1;

        return new PipeSpot(direction, toPipe, toPipe.length(), nearestDistanceAlong, isPastEnd);
    }

    public Vector3d startDirection() {
        return points.get(1).sub(points.get(0), new Vector3d()).normalize();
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

    private static double lengthOf(List<Vector3d> points) {
        double total = 0;
        for (int i = 1; i < points.size(); i++) {
            total += points.get(i - 1).distance(points.get(i));
        }
        return total;
    }
}
