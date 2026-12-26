"""Writes the rules by which pipes connect: which shape a pipe takes, from what is around it.

    python tools/connection_rules.py

Diagonal pipes meet by the corner of their blocks, where the game has no face to put a tag on. So their rules look
at the shape and the rotation of the pipe on the other side of the corner. The first pattern that fits wins.
"""
import json

from hytale_files import RESOURCES

FILE = RESOURCES / "Server/Item/ConnectedBlockRuleSets/PipeSlide_Pipe.json"
TAG = ["PipeSlideConnection"]
DIAGONALS = ["Diagonal", "HalfTurnLeft", "HalfTurnRight", "DiagonalSlope"]
PIPES = ["Straight", "Corner", "Slope", *DIAGONALS]
EVERY_TURN = [{"Yaw": "All"}]
# A shape that is the same from both ends.
HALF_THE_TURNS = [{}, {"Yaw": "Ninety"}]


def both(*rules):
    return {"Type": "And", "Rules": list(rules)}


def any_of(*rules):
    return {"Type": "Or", "Rules": list(rules)}


def shape(name, at=None, yaw=None):
    rule = {"Type": "Shape", "ShapeId": name}
    if at:
        rule["PositionOffset"] = dict(zip("XYZ", at))
    if yaw:
        rule["AllowedRotations"] = {"Yaw": yaw}
    return rule


def tagged(*faces, above=False):
    """A block that touches this one, or the one above, has the tag of the pipes on that face."""
    rule = {"Type": "FaceTag"}
    if above:
        rule["PositionOffset"] = {"X": 0, "Y": 1, "Z": 0}
    return rule | {"FaceTags": {face: TAG for face in faces}, "MatchType": "All"}


def any_pipe(*at):
    return any_of(*[shape(name, at) for name in PIPES])


def no_pipe(*at):
    return {"Type": "Not", "Rule": any_pipe(*at)}


def corner(x, z, *joining, y=0):
    """
    A pipe past this corner can join: no pipe is on the two blocks that share the corner, and that one does not
    already lead elsewhere.

    :param joining: its shapes and rotations that lead here, with a third value of -1 when it is one floor down
    """
    beside = [no_pipe(0, y, z), no_pipe(x, y, 0)]
    shapes = [shape(name, (x, y + (floor[0] if floor else 0), z), yaw) for name, yaw, *floor in joining]
    # A straight pipe may have any rotation: it can still become a diagonal.
    return [*beside, any_of(shape("Straight", (x, y, z)), *shapes)]


NORTH_EAST_FLAT = [("Diagonal", "None"), ("Diagonal", "OneEighty"), ("HalfTurnRight", "OneEighty"),
                   ("HalfTurnLeft", "Ninety"), ("DiagonalSlope", "None")]
NORTH_EAST = corner(1, -1, *NORTH_EAST_FLAT, ("DiagonalSlope", "OneEighty", -1))
NORTH_EAST_ABOVE = corner(1, -1, *NORTH_EAST_FLAT, y=1)
NORTH_WEST = corner(-1, -1, ("Diagonal", "Ninety"), ("Diagonal", "TwoSeventy"), ("HalfTurnLeft", "OneEighty"),
                    ("HalfTurnRight", "TwoSeventy"), ("DiagonalSlope", "Ninety"), ("DiagonalSlope", "TwoSeventy", -1))
SOUTH_WEST = corner(-1, 1, ("Diagonal", "None"), ("Diagonal", "OneEighty"), ("HalfTurnRight", "None"),
                    ("HalfTurnLeft", "TwoSeventy"), ("DiagonalSlope", "OneEighty"), ("DiagonalSlope", "None", -1))
# A pipe one floor down to the south is a slope that leads here, or the end of a line that can become one.
SLOPE_FROM_BELOW = [no_pipe(0, 0, 1), no_pipe(0, -1, 0),
                    any_of(shape("Slope", (0, -1, 1), "None"), shape("Straight", (0, -1, 1), "None"),
                           shape("Straight", (0, -1, 1), "OneEighty"))]


def pattern(rules, turns, result):
    return {"Rule": rules[0] if len(rules) == 1 else both(*rules), "RotationTransforms": turns,
            "Output": {"ShapeId": result}}


PATTERNS = [
    pattern([tagged("North", above=True)], EVERY_TURN, "Slope"),
    pattern([tagged("North", "South")], HALF_THE_TURNS, "Straight"),
    pattern([tagged("South", "East")], EVERY_TURN, "Corner"),
    pattern(NORTH_EAST + SOUTH_WEST, HALF_THE_TURNS, "Diagonal"),
    pattern(NORTH_EAST_ABOVE + SOUTH_WEST, EVERY_TURN, "DiagonalSlope"),
    pattern([tagged("South"), *NORTH_EAST], EVERY_TURN, "HalfTurnRight"),
    pattern([tagged("South"), *NORTH_WEST], EVERY_TURN, "HalfTurnLeft"),
    pattern(SLOPE_FROM_BELOW + NORTH_EAST, EVERY_TURN, "HalfTurnRight"),
    pattern(SLOPE_FROM_BELOW + NORTH_WEST, EVERY_TURN, "HalfTurnLeft"),
    pattern([tagged("North")], EVERY_TURN, "Straight"),
    pattern(NORTH_EAST, EVERY_TURN, "Diagonal"),
    pattern(NORTH_EAST_ABOVE, EVERY_TURN, "DiagonalSlope"),
    # A diagonal whose neighbour is gone turns to a pipe beside it, so that the two can join.
    pattern([any_of(*[shape(name) for name in DIAGONALS]), any_pipe(0, 0, -1)], EVERY_TURN, "Straight"),
]
# The faces of each shape that carry the tag.
FACES = {"Slope": ["North", "South"], "Straight": ["North", "South"], "Corner": ["South", "East"], "Diagonal": [],
         "DiagonalSlope": [], "HalfTurnLeft": ["South"], "HalfTurnRight": ["South"]}

if __name__ == "__main__":
    shapes = {name: {"Type": "Templated", "TemplateId": name, "FaceTags": {face: TAG for face in faces}}
              for name, faces in FACES.items()}
    rules = {"Shapes": shapes, "Patterns": PATTERNS, "UpdateMode": "UpdatePlaceUpdate"}
    FILE.write_text(json.dumps(rules, indent=2), newline="\n")
    print(len(PATTERNS), "patterns written in", FILE.name)
