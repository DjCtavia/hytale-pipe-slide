"""Draws a block model of the mod the way the game shows it, without starting the game.

    python tools/render_model.py PipeSlide_Bar_Corner PipeSlide_Bar_Corner_Texture corner.png
    python tools/render_model.py PipeSlide_Bar_Slope PipeSlide_Bar_Slope_Texture slope.png --eye -60 70 90 --night

It handles models made of boxes, with any rotation and any stretch.
"""
import argparse
import json
from collections import namedtuple

import numpy as np
from PIL import Image

from hytale_files import RESOURCES

BLOCKS = RESOURCES / "Common" / "Blocks" / "PipeSlide"
MIDDLE = np.array((0, 14, 0))  # A block is 32 wide, and 0 is the middle of its floor.
SHADE = {"top": 1, "bottom": 0.5, "front": 0.85, "back": 0.85, "left": 0.7, "right": 0.7}
NIGHT_SHADE = 0.15  # For what does not glow.
FAR = 1e9
JUST_INSIDE = 1e-5  # Off the edge between two pixels of the texture.

Box = namedtuple("Box", "centre turned size stretch faces glows")


def load(model, texture):
    root = json.loads((BLOCKS / f"{model}.blockymodel").read_text(encoding="utf-8-sig"))["nodes"][0]
    boxes = [box_of(node, vector(root["position"])) for node in root["children"]]
    return boxes, np.array(Image.open(BLOCKS / f"{texture}.png").convert("RGBA"))


def box_of(node, origin):
    shape = node["shape"]
    turned = matrix(node["orientation"])
    return Box(origin + vector(node["position"]) + turned @ vector(shape["offset"]), turned,
               vector(shape["settings"]["size"]), vector(shape["stretch"]), shape["textureLayout"],
               shape["shadingMode"] == "fullbright")


def vector(values):
    return np.array([values[axis] for axis in "xyz"], float)


def matrix(quaternion):
    x, y, z, w = (quaternion[key] for key in "xyzw")
    return np.array([[1 - 2 * (y * y + z * z), 2 * (x * y - z * w), 2 * (x * z + y * w)],
                     [2 * (x * y + z * w), 1 - 2 * (x * x + z * z), 2 * (y * z - x * w)],
                     [2 * (x * z - y * w), 2 * (y * z + x * w), 1 - 2 * (x * x + y * y)]])


def render(model, eye, pixels=640, width=64, night=False, target=MIDDLE):
    """A square picture without perspective, on a clear background. `width` is what it shows, 32 for a block."""
    boxes, texture = model
    eye, target = np.array(eye, float), np.array(target, float)
    forward = (target - eye) / np.linalg.norm(target - eye)
    right = np.cross(forward, (0, 1, 0))
    right /= np.linalg.norm(right)
    column, row = np.meshgrid(np.arange(pixels), np.arange(pixels))
    starts = (eye + ((column + 0.5 - pixels / 2) * width / pixels)[..., None] * right
              + ((pixels / 2 - row - 0.5) * width / pixels)[..., None] * np.cross(right, forward))
    nearest = np.full((pixels, pixels), FAR)
    picture = np.zeros((pixels, pixels, 4))
    for box in boxes:
        draw(box, texture, starts, forward, nearest, picture, NIGHT_SHADE if night else 1)
    return Image.fromarray(picture.astype("uint8"), "RGBA")


def draw(box, texture, starts, forward, nearest, picture, light):
    """Adds to the picture, and to the distances of what is nearest, the pixels where this box is in front."""
    start, ray = (starts - box.centre) @ box.turned, forward @ box.turned
    ray = np.where(np.abs(ray) < 1e-12, 1e-12, ray)
    half = np.abs(box.size * box.stretch) / 2
    one_side, other_side = (-half - start) / ray, (half - start) / ray
    enters = np.minimum(one_side, other_side)
    distance, axis = enters.max(-1), enters.argmax(-1)
    is_seen = (distance < np.maximum(one_side, other_side).min(-1)) & (distance < nearest)
    # Where the box is touched, in pixels of its texture, from the corner at the top.
    x, y, z = np.moveaxis((start + distance[..., None] * ray) / box.stretch + box.size / 2, -1, 0)
    y = box.size[1] - y
    width, _, depth = box.size
    faces = (("left", z, y), ("right", depth - z, y)), (("bottom", x, depth - z), ("top", x, z)), (
        ("back", width - x, y), ("front", x, y))
    for number, both in enumerate(faces):
        name, across, down = both[int(ray[number] < 0)]
        if name not in box.faces:
            continue
        colours = pixels_of(texture, box.faces[name], across, down)
        # One looks through a clear pixel.
        hit = is_seen & (axis == number) & (colours[..., 3] > 0)
        shade = 1 if box.glows else SHADE[name] * light
        picture[hit] = colours[hit] * (shade, shade, shade, 1)
        nearest[hit] = distance[hit]


def pixels_of(texture, face, across, down):
    if face["angle"] == 270:
        across, down = down, -across
    elif face["angle"]:
        raise ValueError(f"Not handled yet: a face turned by {face['angle']} degrees")
    places = []
    for value, key, limit in ((down, "y", texture.shape[0]), (across, "x", texture.shape[1])):
        way = -1 if face["mirror"][key] else 1
        place = face["offset"][key] + way * (value + JUST_INSIDE)
        places.append(np.nan_to_num(place).clip(0, limit - 1).astype(int))
    return texture[places[0], places[1]].astype(float)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("model")
    parser.add_argument("texture")
    parser.add_argument("output")
    parser.add_argument("--eye", type=float, nargs=3, default=(70, 82, 100), metavar=("X", "Y", "Z"))
    parser.add_argument("--night", action="store_true", help="only what glows stays bright")
    options = parser.parse_args()
    render(load(options.model, options.texture), options.eye, night=options.night).save(options.output)


if __name__ == "__main__":
    main()
