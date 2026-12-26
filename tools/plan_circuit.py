"""Finds a closed track through some points of the land, and writes it as a prefab.

    python tools/plan_circuit.py

It only uses the shapes pipes can make, and keeps clear of the trees, the ground and itself. Record the land first:
see throwaway_server.py. A picture of the result goes in build/tools/land/circuit.png.
"""
import heapq
import json
import math
from collections import namedtuple

import numpy as np

from hytale_files import PROJECT
from land import FOLDER, Land, sheet

PREFAB = PROJECT / "tools/screenshots/resources/Server/Prefabs/PipeSlideScreenshots/Circuit.prefab.json"
START = (1140, 119, 70)  # The same as in PhotoWorld.java.
START_WAY = 2  # East, as an index in WAYS.

# x, height (None: as low as the land allows), z, and how high above the ground to stay until there.
Goal = namedtuple("Goal", "x y z above", defaults=[2])
GOALS = [Goal(1160, 120, 74), Goal(1184, 131, 84), Goal(1200, None, 85), Goal(1203, 125, 64, 6), Goal(1199, 118, 50),
         Goal(1192, 119, 42), Goal(1188, 121, 33), Goal(1187, 122, 12), Goal(1183, 123, -6), Goal(1166, 123, -7),
         Goal(1161, 121, 6), Goal(1164, 119, 24), Goal(1156, 117, 34), Goal(1157, 118, 45), Goal(1146, 117, 51),
         Goal(1130, 117, 54), Goal(1128, 119, 64)]
VIEWS = [((1118, 137, 84), (1172, 116, 44)), ((1206, 140, 92), (1192, 118, 40)),
         ((1186, 127, -16), (1172, 122, 12)), ((1176, 165, 40), (1176, 110, 39))]

# A pipe of the track: its place from the corner of the land, the way it leaves by, and whether it is flat or a slope.
Pipe = namedtuple("Pipe", "x y z way slope")
FLAT, UP, DOWN = "flat", "up", "down"
# Clockwise from the north. The odd ones go to a corner of the block.
WAYS = [(0, -1), (1, -1), (1, 0), (1, 1), (0, 1), (-1, 1), (-1, 0), (-1, -1)]
HEAD_ROOM = 4
SPACING, SPACING_ABOVE = 2, 4  # Between two parts of the track, in blocks.
NEAR_THE_END = 6
JUST_PLACED = 8
MOST_TRIES = 900_000


class Router:

    def __init__(self, land):
        self.land = land
        height, self.depth, self.width = land.is_solid.shape
        self.height = height
        self.blocked = room_missing(land.is_solid)

    def is_free(self, x, y, z):
        inside = 1 < x < self.width - 2 and 1 < z < self.depth - 2 and 1 < y < self.height - HEAD_ROOM - 1
        return inside and not self.blocked[y, z, x] and y > self.land.ground[z, x]

    def lowest(self, x, z):
        return next(y for y in range(self.land.ground[z, x] + 1, self.height) if self.is_free(x, y, z)) + 1

    def track(self):
        corner = self.land.corner
        first = Pipe(*(np.array(START) - corner).tolist(), START_WAY, FLAT)
        track = [first]
        for goal in [*GOALS, None]:
            if goal is None:
                part = self.route(track, first[:3], 2, first)
            else:
                x, z = goal.x - corner[0], goal.z - corner[2]
                lowest = self.lowest(x, z)
                y = lowest if goal.y is None else max(goal.y - corner[1], lowest)
                part = self.route(track, (x, y, z), goal.above)
            if part is None:
                raise SystemExit(f"No way to {goal or 'the start'}: move it, or the one before")
            track += part[1:]
        return [tuple(int(v) for v in np.array(pipe[:3]) + corner) for pipe in track[:-1]]

    def route(self, track, goal, above, last=None):
        """The cheapest pipes from the end of the track to a goal (A*), or exactly to a last pipe if one is given."""
        start = track[-1]
        placed = {pipe[:3] for pipe in track}
        far = {pipe[:3] for pipe in track[:-JUST_PLACED]}
        waiting = [(0, 0, start, None)]
        came_from, best = {}, {start: 0}
        while waiting and len(came_from) < MOST_TRIES:
            _, cost, pipe, previous = heapq.heappop(waiting)
            if pipe in came_from:
                continue
            came_from[pipe] = previous
            if pipe == last or (last is None and pipe != start and has_reached(pipe, goal)):
                return way_back(pipe, came_from)
            for following, extra in self.following(pipe):
                if following in came_from or not self.has_room(following):
                    continue
                if following[:3] in placed and following != last:
                    continue
                is_ending = last is not None and flat_distance(following, goal) < NEAR_THE_END
                if not is_ending and is_close(following, far):
                    continue
                total = cost + math.hypot(*WAYS[following.way]) + extra + self.height_cost(following, above)
                if total < best.get(following, math.inf):
                    best[following] = total
                    heapq.heappush(waiting, (total + cost_left(following, goal), total, following, pipe))
        return None

    def following(self, pipe):
        """The pipes that can come after one, with what they cost on top of their length."""
        for way in turns_from(pipe):
            dx, dz = WAYS[way]
            x, y, z = pipe.x + dx, pipe.y, pipe.z + dz
            turn = {0: 0, 1: 0.8, 7: 0.8}.get((way - pipe.way) % 8, 1.6)
            if pipe.slope == UP:
                yield Pipe(x, y + 1, z, way, FLAT), 0
                yield Pipe(x, y + 1, z, way, UP), 0
            elif pipe.slope == DOWN:
                yield Pipe(x, y, z, way, FLAT), 0
                yield Pipe(x, y - 1, z, way, DOWN), 0.2
            else:
                yield Pipe(x, y, z, way, FLAT), turn
                yield Pipe(x, y, z, way, UP), turn + 0.5
                yield Pipe(x, y - 1, z, way, DOWN), turn + 0.5

    def has_room(self, pipe):
        x, y, z = pipe[:3]
        return self.is_free(x, y, z) and (pipe.slope != UP or self.is_free(x, y + 1, z))

    def height_cost(self, pipe, wanted):
        above = pipe.y - 1 - self.land.ground[pipe.z, pipe.x]
        return 0.05 * abs(above - wanted) ** 1.5


def room_missing(solid):
    """Where a player who slides would bump into something: beside them, or above."""
    height, depth, width = solid.shape
    padded = np.pad(solid, ((0, HEAD_ROOM), (1, 1), (1, 1)))
    blocked = np.zeros_like(solid)
    for y in range(HEAD_ROOM):
        for z in range(3):
            for x in range(3):
                blocked |= padded[y:y + height, z:z + depth, x:x + width]
    return blocked


def turns_from(pipe):
    """A slope goes straight on. A flat pipe turns by 45 degrees, and by 90 if it comes from a side of its block."""
    if pipe.slope != FLAT:
        return [pipe.way]
    turns = (0, 1, -1) if pipe.way % 2 else (0, 1, -1, 2, -2)
    return [(pipe.way + turn) % 8 for turn in turns]


def flat_distance(pipe, goal):
    return max(abs(pipe.x - goal[0]), abs(pipe.z - goal[2]))


def has_reached(pipe, goal):
    return pipe.slope == FLAT and flat_distance(pipe, goal) <= 1 and pipe.y == goal[1]


def is_close(pipe, others):
    beside = range(-SPACING, SPACING + 1)
    return any((pipe.x + x, pipe.y + y, pipe.z + z) in others
               for x in beside for z in beside for y in range(-SPACING_ABOVE, SPACING_ABOVE + 1))


def cost_left(pipe, goal):
    dx, dz = abs(pipe.x - goal[0]), abs(pipe.z - goal[2])
    return max(dx, dz) + 0.41 * min(dx, dz) + 0.6 * abs(pipe.y - goal[1])


def way_back(pipe, came_from):
    track = []
    while pipe:
        track.append(pipe)
        pipe = came_from[pipe]
    return track[::-1]


# The sides each shape is open on, before it is turned: see PipeSides.java.
SHAPES = {"Straight": ((0, 0, -1), (0, 0, 1)), "Corner": ((0, 0, 1), (1, 0, 0)), "Slope": ((0, 1, -1), (0, 0, 1)),
          "Diagonal": ((1, 0, -1), (-1, 0, 1)), "DiagonalSlope": ((1, 1, -1), (-1, 0, 1)),
          "HalfTurnLeft": ((0, 0, 1), (-1, 0, -1)), "HalfTurnRight": ((0, 0, 1), (1, 0, -1))}
SMOOTH_PIPE = "PipeSlide_Pipe_Smooth"
# How the game writes, in one number, that a block belongs to the one below it.
FILLER_ABOVE = 1024


def quarter_turned(side, turns):
    x, y, z = side
    for _ in range(turns):
        x, z = z, -x
    return x, y, z


def shape_of(before, pipe, after):
    """The shape that joins both neighbours, and by how many quarters it is turned."""
    sides = {(other[0] - pipe[0], int(other[1] > pipe[1]), other[2] - pipe[2]) for other in (before, after)}
    return next((shape, turns) for shape, open_sides in SHAPES.items() for turns in range(4)
                if {quarter_turned(side, turns) for side in open_sides} == sides)


def prefab(track):
    blocks = []
    for index, pipe in enumerate(track):
        shape, turns = shape_of(track[index - 1], pipe, track[(index + 1) % len(track)])
        x, y, z = (value - start for value, start in zip(pipe, START))
        name = SMOOTH_PIPE if shape == "Straight" else f"*{SMOOTH_PIPE}_State_Definitions_{shape}"
        block = {"x": x, "y": y, "z": z, "name": name} | ({"rotation": turns} if turns else {})
        blocks.append(block)
        if "Slope" in shape:
            blocks.append(block | {"y": y + 1, "filler": FILLER_ABOVE})
    return {"version": 8, "blockIdVersion": 11, "anchorX": 0, "anchorY": 0, "anchorZ": 0, "blocks": blocks}


def main():
    land = Land()
    track = Router(land).track()
    PREFAB.write_text(json.dumps(prefab(track), indent=1), newline="\n")
    blocks = land.with_blocks(track, land.pipe)
    pictures = [land.picture(blocks, eye, np.subtract(target, eye)) for eye, target in VIEWS]
    sheet(pictures, 2).save(FOLDER / "circuit.png")
    print(f"{len(track)} pipes, from height {min(y for _, y, _ in track)} to {max(y for _, y, _ in track)}")


if __name__ == "__main__":
    main()
