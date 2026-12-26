package dev.pipeslide.screenshots;

import com.hypixel.hytale.math.vector.Rotation3f;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/** The way round the circuit, a closed ring, and where the camera of the videos is along it. */
final class Circuit {

    private static final String FILE = "/circuit.txt";
    private static final double POINT_SPACING_BLOCKS = 0.5;
    /** The camera ignores the turns shorter than this, before and after the player. */
    private static final double HEADING_REACH_BLOCKS = 6;
    private static final double BODY_REACH_BLOCKS = 1;
    private static final double LOOK_AHEAD_BLOCKS = 9;

    /**
     * @param yaw    of the camera, in radians
     * @param down   how much the camera looks down, in radians
     * @param blocks how far the camera is
     */
    record Camera(double yaw, double down, double blocks) {
    }

    private record Point(Vector3dc feet, Camera camera) {
    }

    private final List<Point> points;

    private Circuit(List<Point> points) {
        this.points = points;
    }

    /** The one in the resources of this plugin. */
    static Circuit read() {
        try (BufferedReader file = new BufferedReader(new InputStreamReader(
                Circuit.class.getResourceAsStream(FILE), StandardCharsets.UTF_8))) {
            return new Circuit(file.lines().filter(line -> !line.startsWith("#")).map(Circuit::parse).toList());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Point parse(String line) {
        String[] numbers = line.split(" ");
        return new Point(
                new Vector3d(Double.parseDouble(numbers[0]), Double.parseDouble(numbers[1]),
                        Double.parseDouble(numbers[2])),
                new Camera(Math.toRadians(Double.parseDouble(numbers[3])),
                        Math.toRadians(Double.parseDouble(numbers[4])), Double.parseDouble(numbers[5])));
    }

    /** @param along how far round the circuit, in blocks; past a lap, the next one begins */
    Vector3d feet(double along) {
        return point(along).feet.lerp(point(along + POINT_SPACING_BLOCKS).feet, betweenPoints(along), new Vector3d());
    }

    Camera camera(double along) {
        Camera from = point(along).camera;
        Camera to = point(along + POINT_SPACING_BLOCKS).camera;
        double share = betweenPoints(along);
        return new Camera(from.yaw + (to.yaw - from.yaw) * share, from.down + (to.down - from.down) * share,
                from.blocks + (to.blocks - from.blocks) * share);
    }

    /** Where the circuit is going, without its small turns. */
    Rotation3f heading(double along) {
        return direction(along - HEADING_REACH_BLOCKS, along + HEADING_REACH_BLOCKS);
    }

    /** The way the pipe runs right under the player. */
    Rotation3f pipe(double along) {
        return direction(along - BODY_REACH_BLOCKS, along + BODY_REACH_BLOCKS);
    }

    /** From the player to the pipes they are about to reach. */
    Rotation3f ahead(double along) {
        return direction(along, along + LOOK_AHEAD_BLOCKS);
    }

    /** How far round the circuit the point nearest to a position is, in blocks. */
    double nearest(Vector3dc position) {
        int nearest = 0;
        for (int index = 1; index < points.size(); index++) {
            if (points.get(index).feet.distanceSquared(position)
                    < points.get(nearest).feet.distanceSquared(position)) {
                nearest = index;
            }
        }
        return nearest * POINT_SPACING_BLOCKS;
    }

    private Rotation3f direction(double from, double to) {
        return Rotation3f.lookAt(feet(to).sub(feet(from)));
    }

    private Point point(double along) {
        return points.get(Math.floorMod((int) Math.floor(along / POINT_SPACING_BLOCKS), points.size()));
    }

    /** From 0, at the point before, to 1, at the next one. */
    private static double betweenPoints(double along) {
        double index = along / POINT_SPACING_BLOCKS;
        return index - Math.floor(index);
    }
}
