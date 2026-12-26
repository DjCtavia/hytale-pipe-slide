"""Makes the animation of a sliding player: both feet stay on the bar, and the rest of the body keeps its balance.

    python tools/balance_animation.py

The feet are placed first, and the legs are bent to reach them (inverse kinematics). So the feet never slip, whatever
the hips do. A drawing of a few moments goes in build/tools/balance.png.

Directions of the player's model: Y is up, Z is where the player looks, along the bar. A block is 64 wide.
"""
import json
import math
import zipfile

import numpy as np
from PIL import Image, ImageDraw

from hytale_files import RESOURCES, WORK, assets_zip

FILE = RESOURCES / "Common/Characters/Animations/PipeSlide/Balance.blockyanim"
MODEL = "Common/Characters/Player.blockymodel"

FRAMES = 150  # 2.5 seconds, at 60 per second.
FRAMES_BETWEEN_KEYS = 10
FOOT_FROM_MIDDLE = 17  # Along the bar.
ANKLE_HEIGHT = 4
FACING = -90  # Degrees. The chest looks to the side, and the left shoulder points forward.

X, Y, Z = (1, 0, 0), (0, 1, 0), (0, 0, 1)
STILL = np.array([0, 0, 0, 1.0])


# --- Rotations, as quaternions: x, y, z, w ---

def turn(axis, degrees):
    half = math.radians(degrees) / 2
    return np.array([*(np.array(axis, float) * math.sin(half)), math.cos(half)])


def product(a, b):
    x1, y1, z1, w1 = a
    x2, y2, z2, w2 = b
    return np.array([w1 * x2 + x1 * w2 + y1 * z2 - z1 * y2, w1 * y2 - x1 * z2 + y1 * w2 + z1 * x2,
                     w1 * z2 + x1 * y2 - y1 * x2 + z1 * w2, w1 * w2 - x1 * x2 - y1 * y2 - z1 * z2])


def chain(*rotations):
    result = STILL
    for rotation in rotations:
        result = product(result, rotation)
    return result


def inverse(rotation):
    return rotation * (-1, -1, -1, 1)


def rotated(rotation, point):
    return product(product(rotation, np.array([*point, 0.0])), inverse(rotation))[:3]


def from_matrix(m):
    w = math.sqrt(max(0, 1 + m[0, 0] + m[1, 1] + m[2, 2])) / 2
    return np.array([(m[2, 1] - m[1, 2]) / (4 * w), (m[0, 2] - m[2, 0]) / (4 * w), (m[1, 0] - m[0, 1]) / (4 * w), w])


# --- The skeleton of the game ---

class Bone:

    def __init__(self, node, parent):
        shape = node.get("shape", {})
        self.name = node["name"]
        self.parent = parent
        self.position = np.array([node["position"][axis] for axis in "xyz"], float)
        self.rest = np.array([node["orientation"][key] for key in "xyzw"], float)
        self.offset = np.array([shape.get("offset", {}).get(axis, 0) for axis in "xyz"], float)
        size = shape.get("settings", {}).get("size") if shape.get("type") == "box" else None
        self.size = np.array([size[axis] for axis in "xyz"], float) if size else None


def read_bones():
    """Every bone by its name, parents first."""
    bones = {}

    def add(node, parent):
        bone = bones[node["name"]] = Bone(node, parent)
        for child in node.get("children", []):
            add(child, bone)

    with zipfile.ZipFile(assets_zip()) as assets:
        for root in json.loads(assets.read(MODEL))["nodes"]:
            add(root, None)
    return bones


class Pose:
    """How far each bone is from its rest: a move and a rotation."""

    def __init__(self, bones):
        self.bones = bones
        self.changes = {}

    def set(self, name, rotation, move=(0, 0, 0)):
        """Gives a bone a rotation, from the one of its parent."""
        self.changes[name] = np.array(move, float), product(inverse(self.bones[name].rest), rotation)

    def placed(self):
        """Where each bone is, and its rotation, from the feet of the player."""
        places = {}
        for bone in self.bones.values():
            move, rotation = self.changes.get(bone.name, (np.zeros(3), STILL))
            rotation = product(bone.rest, rotation)
            if bone.parent is None:
                places[bone.name] = bone.position + move, rotation
            else:
                start, turned = places[bone.parent.name]
                places[bone.name] = (start + rotated(turned, bone.parent.offset + bone.position + move),
                                     product(turned, rotation))
        return places


# --- The balance ---

def pose_at(bones, frame):
    time = 2 * math.pi * frame / FRAMES
    sway = math.sin(time)
    late = math.sin(time - 0.9)  # The top of the body follows the hips.
    wobble = math.sin(2 * time + 0.6)
    pose = Pose(bones)
    pose.set("Pelvis", chain(turn(Y, FACING), turn(X, 4 + 3 * sway), turn(Z, 3 * wobble)),
             (3.5 + 3 * sway, -12 + 1.5 * wobble, 0.8 * late))
    pose.set("Belly", chain(turn(Y, 4), turn(X, 5 + 5 * late), turn(Z, -3 * wobble)))
    pose.set("Chest", chain(turn(Y, 4 + 3 * late), turn(X, 5 + 6 * late), turn(Z, 5 * late)))
    # The arms go up and down in turn.
    for side, sign in (("L", 1), ("R", -1)):
        lift = 82 + sign * 13 * late + 5 * wobble
        pose.set(f"{side}-Arm", chain(turn(Z, sign * lift), turn(X, -6 + 7 * wobble * sign)))
        pose.set(f"{side}-Forearm", chain(turn(Z, sign * (9 - 6 * wobble)), turn(X, -8)))
        pose.set(f"{side}-Hand", turn(Z, sign * (8 + 8 * late * sign)))
    bend_leg(pose, "L", FOOT_FROM_MIDDLE, toes=22, knee_side=0.55)
    bend_leg(pose, "R", -FOOT_FROM_MIDDLE, toes=-8, knee_side=-0.55)
    # The eyes stay on the way ahead, whatever the body does.
    _, chest = pose.placed()["Chest"]
    pose.set("Head", product(inverse(chest), chain(turn(Y, -12), turn(X, 4), turn(Z, 2 * sway))))
    return pose


def bend_leg(pose, side, along, toes, knee_side):
    thigh, calf, foot = (pose.bones[f"{side}-{part}"] for part in ("Thigh", "Calf", "Foot"))
    foot_turn = turn(Y, FACING + toes)
    ankle = np.array([0, ANKLE_HEIGHT, along]) - rotated(foot_turn, foot.offset)
    pelvis_place, pelvis = pose.placed()["Pelvis"]
    hip = pelvis_place + rotated(pelvis, pose.bones["Pelvis"].offset + thigh.position)
    knee_way = rotated(turn(Y, FACING), (knee_side, 0, 1))
    thigh_turn, bend = reach(ankle - hip, knee_way, thigh.offset + calf.position, calf.offset + foot.position)
    pose.set(thigh.name, product(inverse(pelvis), thigh_turn))
    pose.set(calf.name, turn(X, bend))
    pose.set(foot.name, product(inverse(product(thigh_turn, turn(X, bend))), foot_turn))


def reach(target, knee_way, upper, lower):
    """The rotation of the thigh and the bend of the knee, in degrees, that bring the ankle to a target."""
    wanted = np.linalg.norm(target)
    straighter, bent = 1.0, 150.0
    for _ in range(60):
        middle = (straighter + bent) / 2
        if np.linalg.norm(upper + rotated(turn(X, middle), lower)) > wanted:
            straighter = middle
        else:
            bent = middle
    bend = (straighter + bent) / 2
    before = frame_of(upper + rotated(turn(X, bend), lower), np.array(Z, float))
    after = frame_of(target, knee_way)
    return from_matrix(after @ before.T), bend


def frame_of(along, side):
    """Three directions at right angles: along the leg, towards the knee, and across."""
    along = along / np.linalg.norm(along)
    side = side - along * np.dot(side, along)
    side /= np.linalg.norm(side)
    return np.column_stack([along, side, np.cross(along, side)])


def animation(bones):
    tracks = {}
    for frame in range(0, FRAMES, FRAMES_BETWEEN_KEYS):
        for name, (move, rotation) in pose_at(bones, frame).changes.items():
            track = tracks.setdefault(name, {"position": [], "orientation": [], "shapeStretch": [],
                                             "shapeVisible": [], "shapeUvOffset": []})
            if name == "Pelvis":
                track["position"].append(key(frame, "xyz", move))
            # A rotation and its opposite look the same, but the game would go the long way from one to the other.
            if track["orientation"]:
                last = track["orientation"][-1]["delta"]
                if np.dot(rotation, [last[part] for part in "xyzw"]) < 0:
                    rotation = -rotation
            track["orientation"].append(key(frame, "xyzw", rotation))
    return {"formatVersion": 1, "duration": FRAMES, "holdLastKeyframe": False, "nodeAnimations": tracks}


def key(frame, names, values):
    return {"time": frame, "delta": {name: round(float(value), 6) for name, value in zip(names, values)},
            "interpolationType": "smooth"}


# --- The drawing ---

VIEWS = {"side": turn(Y, 90), "front": turn(Y, 0), "3/4": chain(turn(X, 20), turn(Y, 50)), "above": turn(X, 90)}
PIXELS = 300
SHOWN = 170  # What a drawing shows, in units of the model.
SKIN, SHIRT, SLEEVE, TROUSERS, SHOE, BAR = (
    (240, 200, 165), (205, 80, 70), (228, 135, 95), (68, 88, 150), (90, 60, 45), (150, 155, 165))
COLOURS = {"Head": SKIN, "Neck": SKIN, "Hand": SKIN, "Chest": SHIRT, "Belly": SHIRT, "Arm": SLEEVE,
           "Forearm": SLEEVE, "Pelvis": TROUSERS, "Thigh": TROUSERS, "Calf": TROUSERS, "Foot": SHOE}
CORNERS = np.array([(x, y, z) for x in (-1, 1) for y in (-1, 1) for z in (-1, 1)]) / 2
FACES = [(0, 1, 3, 2), (4, 6, 7, 5), (0, 4, 5, 1), (2, 3, 7, 6), (0, 2, 6, 4), (1, 5, 7, 3)]


def draw(pose, view):
    """Boxes only, from the furthest face to the nearest."""
    boxes = [(np.array([0, -6, z + 4.0]), STILL, np.array([12, 12, 8.0]), BAR) for z in range(-80, 80, 8)]
    places = pose.placed()
    for bone in pose.bones.values():
        if bone.size is not None:
            place, rotation = places[bone.name]
            colour = COLOURS.get(bone.name.split("-")[-1], (200, 200, 200))
            boxes.append((place + rotated(rotation, bone.offset), rotation, bone.size, colour))
    faces = []
    for centre, rotation, size, colour in boxes:
        corners = [rotated(view, centre + rotated(rotation, corner * size) - (0, 55, 0)) for corner in CORNERS]
        for face in FACES:
            points = np.array([corners[index] for index in face])
            across = np.cross(points[1] - points[0], points[2] - points[0])
            light = 0.65 + 0.35 * abs(across[1]) / (np.linalg.norm(across) + 1e-9)
            faces.append((points[:, 2].mean(), points, tuple(int(part * light) for part in colour)))
    picture = Image.new("RGB", (PIXELS, PIXELS), (235, 238, 242))
    pen = ImageDraw.Draw(picture)
    for _, points, colour in sorted(faces, key=lambda face: face[0]):
        flat = [(PIXELS / 2 + x * PIXELS / SHOWN, PIXELS / 2 - y * PIXELS / SHOWN) for x, y, _ in points]
        pen.polygon(flat, fill=colour, outline=(40, 40, 40))
    return picture


def preview(bones, frames=(0, 40, 80, 120)):
    whole = Image.new("RGB", (PIXELS * len(VIEWS), PIXELS * len(frames)))
    for row, frame in enumerate(frames):
        pose = pose_at(bones, frame)
        for column, (name, view) in enumerate(VIEWS.items()):
            picture = draw(pose, view)
            ImageDraw.Draw(picture).text((4, 2), f"frame {frame}, {name}", fill=(0, 0, 0))
            whole.paste(picture, (column * PIXELS, row * PIXELS))
    return whole


if __name__ == "__main__":
    skeleton = read_bones()
    FILE.write_text(json.dumps(animation(skeleton), indent=2), newline="\n")
    WORK.mkdir(parents=True, exist_ok=True)
    preview(skeleton).save(WORK / "balance.png")
    print("Written in", FILE.name)
