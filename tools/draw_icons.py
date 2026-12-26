"""Draws the inventory icons of both pipes from their models. Run it again after a change to a model or a texture.

    python tools/draw_icons.py
"""
from collections import namedtuple

import numpy as np
from PIL import Image

from hytale_files import RESOURCES
from render_model import load, render

ICONS = RESOURCES / "Common" / "Icons" / "ItemsGenerated"
ICON_PIXELS = 64

# box: the room of the drawing in the icon, as left, top, right, bottom.
Icon = namedtuple("Icon", "name model texture eye box")
ALL = [Icon("PipeSlide_Pipe", "PipeSlide_Bar", "PipeSlide_Bar_Texture", (-82, 80, 80), (7, 14, 58, 56)),
       Icon("PipeSlide_Pipe_Smooth", "PipeSlide_Bar_SmoothCorner", "PipeSlide_Bar_SmoothCorner_Texture",
            (70, 82, 100), (4, 13, 60, 51))]


def shrunk(picture, size):
    """Colours weigh as much as they are opaque, or the clear background would darken the rim."""
    pixels = np.array(picture).astype("float32")
    pixels[..., :3] *= pixels[..., 3:] / 255
    small = np.stack([np.array(Image.fromarray(pixels[..., channel]).resize(size, Image.BOX))
                      for channel in range(4)], -1)
    small[..., :3] *= 255 / np.maximum(small[..., 3:], 1e-6)
    return Image.fromarray(small.round().clip(0, 255).astype("uint8"), "RGBA")


def draw(icon):
    picture = render(load(icon.model, icon.texture), icon.eye)
    picture = picture.crop(picture.getbbox())
    left, top, right, bottom = icon.box
    scale = min((right - left) / picture.width, (bottom - top) / picture.height)
    width, height = round(picture.width * scale), round(picture.height * scale)
    drawn = Image.new("RGBA", (ICON_PIXELS, ICON_PIXELS))
    drawn.paste(shrunk(picture, (width, height)), ((left + right - width) // 2, (top + bottom - height) // 2))
    return drawn


if __name__ == "__main__":
    for each in ALL:
        draw(each).save(ICONS / f"{each.name}.png", optimize=True)
        print(each.name, "drawn")
