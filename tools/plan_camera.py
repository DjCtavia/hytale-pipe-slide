"""Finds a path for the camera of the videos, where nothing ever hides the player, and writes it with the circuit.

    ./gradlew circuitPath
    python tools/plan_camera.py

It takes about a minute. A picture every 9 blocks goes in build/tools/land/camera.png.
"""
import argparse
from concurrent.futures import ThreadPoolExecutor

import numpy as np

from hytale_files import PROJECT
from land import FOLDER, Land, sheet
from plan_circuit import START

CIRCUIT = PROJECT / "tools/screenshots/resources/circuit.txt"
HEADER = """# The circuit as the player's feet follow it, one line every half block, in the world of the photos.
# x y z, then the camera of the videos, chosen so that no tree hides the player: yaw and pitch down in degrees, blocks away.
"""
LINE_SPACING_BLOCKS = 0.5
STOP_SPACING_BLOCKS = 2  # The camera is chosen at each stop, and goes smoothly from one to the next.
SLIDE_BLOCKS_PER_SECOND = 18
EYE_HEIGHT = np.array((0, 1.6, 0))
HEADING_REACH_BLOCKS = 6

YAWS = np.radians(np.arange(0, 360, 7.5))
DOWNS = np.radians([6, 12, 20, 30])
DISTANCES = np.array([5, 6.5])
LIMITS = ((-np.inf, np.inf), (0.05, 0.75), (4.2, 7.5))  # Yaw, down, distance.
TRIES = 40_000


class Circuit:

    def __init__(self, points):
        self.points = points
        self.along = np.r_[0, np.cumsum(np.linalg.norm(np.diff(points, axis=0), axis=1))]
        self.length = self.along[-1]

    @staticmethod
    def read():
        points = np.loadtxt(FOLDER / "path.txt") + START
        # The last point is a little past the first one, a lap later.
        return Circuit(np.vstack([points[:-1], points[:1]]))

    def at(self, along):
        along = np.mod(along, self.length)
        return np.stack([np.interp(along, self.along, self.points[:, axis]) for axis in range(3)], -1)

    def evenly(self, spacing):
        count = round(self.length / spacing)
        return np.arange(count) * self.length / count


class Views:
    """How good a camera is at each stop: 0 is perfect."""

    def __init__(self, land, circuit):
        self.land = land
        self.stops = circuit.evenly(STOP_SPACING_BLOCKS)
        self.eyes = circuit.at(self.stops) + EYE_HEIGHT
        ahead = circuit.at(self.stops + HEADING_REACH_BLOCKS) - circuit.at(self.stops - HEADING_REACH_BLOCKS)
        self.headings = np.arctan2(-ahead[:, 0], -ahead[:, 2])
        self.crowded = land.is_solid.copy()
        for axis in range(3):
            self.crowded |= np.roll(land.is_solid, 1, axis) | np.roll(land.is_solid, -1, axis)

    def cost(self, yaw, down, distance, eyes, headings):
        forward = direction(yaw, down)
        right = np.stack([np.cos(yaw), 0 * yaw, -np.sin(yaw)], -1)
        camera = eyes - forward * distance[..., None]
        return (self.hidden(eyes, camera) + self.close_up(camera, forward, right) + self.no_view(eyes, forward)
                + dull_side(yaw - headings))

    def hidden(self, eyes, camera):
        solid, water = self.land.solid_at, self.land.is_water
        to_eyes = line(eyes, camera, np.linspace(0, 1, 14))
        to_feet = line(eyes - (0, 1.2, 0), camera, np.linspace(0, 1, 14)[1:])
        under_water = solid(camera - (0, 0.6, 0), water)
        return (6 * solid(to_eyes).sum(-1) + 2 * solid(to_feet).sum(-1)
                + 1.2 * solid(to_eyes[..., 5:, :], self.crowded).sum(-1) + 8 * under_water)

    def close_up(self, camera, forward, right):
        """Leaves or rock right in front of the lens, on each side."""
        cost = 0
        for side, weight in ((-0.55, 0.5), (-0.3, 1), (0.3, 1), (0.55, 0.5)):
            in_front = line(camera, camera + forward + right * side, np.arange(1, 6))
            cost = cost + weight * self.land.solid_at(in_front).sum(-1)
        return cost

    def no_view(self, eyes, forward):
        """The sooner something blocks the view behind the player, the worse."""
        far = line(eyes, eyes + forward * (1, 0.3, 1), np.arange(3, 40, 2.5))
        blocked = self.land.solid_at(far)
        steps = blocked.shape[-1]
        return 2.5 * (1 - np.where(blocked.any(-1), blocked.argmax(-1), steps) / steps)


def dull_side(turned):
    """Right behind the player or right in front of them is dull. Their chest faces the right of the way."""
    side = np.angle(np.exp(1j * turned))
    return 1.5 * np.exp(-(side / 0.3) ** 2) + (np.abs(side) > 2.6) + 0.7 * (side < -0.2)


def direction(yaw, down):
    return np.stack([-np.sin(yaw) * np.cos(down), -np.sin(down), -np.cos(yaw) * np.cos(down)], -1)


def line(start, end, shares):
    """Points from a start to an end, and past it for a share above 1."""
    return start[..., None, :] + (end - start)[..., None, :] * shares[:, None]


def first_path(views):
    """The best camera of a grid at each stop, with little change from one stop to the next."""
    yaw, down, distance = (grid.ravel() for grid in np.meshgrid(YAWS, DOWNS, DISTANCES, indexing="ij"))
    costs = np.stack([views.cost(yaw, down, distance, np.broadcast_to(eye, (len(yaw), 3)), np.full(len(yaw), heading))
                      for eye, heading in zip(views.eyes, views.headings)])
    turned = np.abs(np.angle(np.exp(1j * (yaw[:, None] - yaw[None]))))
    change = (90 * turned ** 2 + 60 * (down[:, None] - down[None]) ** 2
              + 0.6 * (distance[:, None] - distance[None]) ** 2)
    # Three laps, to keep the middle one: it ends the way it begins.
    stops = len(costs)
    total, came_from = costs[0], []
    for stop in range(1, 3 * stops):
        through = total[:, None] + change
        came_from.append(through.argmin(0))
        total = through.min(0) + costs[stop % stops]
    chosen = [total.argmin()]
    for previous in reversed(came_from):
        chosen.append(previous[chosen[-1]])
    chosen = np.array(chosen[::-1])[stops:2 * stops]
    return np.stack([np.unwrap(yaw[chosen]), down[chosen], distance[chosen]])


def path_cost(path, views):
    view = views.cost(*path, views.eyes, views.headings)
    speed = np.diff(path[:2], axis=1, append=path[:2, :1]) * SLIDE_BLOCKS_PER_SECOND / STOP_SPACING_BLOCKS
    speed = np.degrees(speed)
    jerk = np.diff(speed, axis=1, append=speed[:, :1])
    return ((view + 0.06 * view ** 2).mean() + (speed ** 2).sum(0).mean() / 700 + (jerk ** 2).sum(0).mean() / 60)


def smoothed(path, views):
    """Tries small smooth changes, and keeps those that make the path better."""
    random = np.random.default_rng(1)
    stops = np.arange(path.shape[1])
    cost = path_cost(path, views)
    for _ in range(TRIES):
        middle, reach, which = random.integers(len(stops)), random.uniform(4, 20), random.integers(3)
        away = np.minimum((stops - middle) % len(stops), (middle - stops) % len(stops))
        changed = path.copy()
        changed[which] += np.exp(-0.5 * (away / reach) ** 2) * random.normal() * (0.25, 0.12, 0.8)[which]
        changed[which] = changed[which].clip(*LIMITS[which])
        changed_cost = path_cost(changed, views)
        if changed_cost < cost:
            path, cost = changed, changed_cost
    return path


def write(file, circuit, stops, path):
    along = circuit.evenly(LINE_SPACING_BLOCKS)
    # The first stop again at the end, a lap later.
    yaw, down, distance = (np.interp(along, np.r_[stops, circuit.length], np.r_[values, values[:1]]) for values in path)
    rows = zip(circuit.at(along), np.degrees(yaw), np.degrees(down), distance)
    text = "".join(f"{x:.2f} {y:.2f} {z:.2f} {yaw:.1f} {down:.1f} {blocks:.2f}\n"
                   for (x, y, z), yaw, down, blocks in rows)
    file.write_text(HEADER + text, newline="\n")


def preview(land, circuit, views, path):
    pipes = np.unique(np.floor(circuit.points), axis=0)

    def picture(stop):
        feet = views.eyes[stop] - EYE_HEIGHT
        blocks = land.with_blocks(pipes, land.pipe)
        x, y, z = np.floor(feet).astype(int) - land.corner
        blocks[y + 1:y + 3, z, x] = land.player
        yaw, down, distance = path[:, stop]
        forward = direction(yaw, down)
        return land.picture(blocks, views.eyes[stop] - forward * distance, forward, 320, 180, reach=110)

    stops = np.arange(0, circuit.length - 1, 9) / STOP_SPACING_BLOCKS
    with ThreadPoolExecutor() as pool:
        return sheet(list(pool.map(picture, stops.astype(int))), 6)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--output", type=type(CIRCUIT), default=CIRCUIT)
    output = parser.parse_args().output
    land, circuit = Land(), Circuit.read()
    views = Views(land, circuit)
    path = smoothed(first_path(views), views)
    write(output, circuit, views.stops, path)
    preview(land, circuit, views, path).save(FOLDER / "camera.png")
    yaw, down, distance = path
    seen_from = views.eyes - direction(yaw, down) * distance[:, None]
    hidden = land.solid_at(line(views.eyes, seen_from, np.linspace(0, 1, 40))).any(-1)
    print(f"One lap is {circuit.length:.0f} blocks. The player is hidden at {hidden.sum()} of {len(hidden)} stops")


if __name__ == "__main__":
    main()
