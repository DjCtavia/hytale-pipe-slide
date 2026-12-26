"""The land of the photos, as recorded by throwaway_server.py, and rough pictures of it from any camera."""
import json
import math
import re
import zipfile

import numpy as np
from PIL import Image

from hytale_files import WORK, assets_zip

FOLDER = WORK / "land"
AIR, WATER = 0, 1
# Low plants: the camera and the pipes may go through them.
SOFT = ("Plant_Grass", "Plant_Flower", "Plant_Bush", "Plant_Fern", "Plant_Moss", "Plant_Reeds", "Plant_Vine",
        "Plant_Crop", "Plant_Lily", "Soil_Pebbles", "Rubble")
TREE = ("Plant_Leaves", "Wood")
GRASS, WATER_COLOUR, PLAIN = (96, 150, 60), (60, 120, 200), (130, 130, 130)
PIPE_COLOUR, PLAYER_COLOUR = (120, 235, 255), (230, 140, 60)
SKY = (150, 195, 235)
FOG_FROM, FOG_LENGTH, MOST_FOG = 60, 110, 0.75
# How much light a face gets when it looks along x, y or z.
SHADE = np.array([0.8, 1, 0.65])


class Land:
    """Blocks are in an array of y, z, x, as numbers: AIR, WATER, or an index in the names."""

    def __init__(self):
        about = json.loads((FOLDER / "land.json").read_text())
        self.corner = np.array(about["corner"])
        width, height, depth = about["size"]
        self.blocks = np.fromfile(FOLDER / "land.vox", ">u2").reshape(height, depth, width)
        names = {int(number): name for number, name in about["names"].items()}
        # Two more, for what the tools add to a picture.
        self.pipe, self.player = max(names) + 1, max(names) + 2
        self.colours = np.zeros((self.player + 1, 3))
        soft = np.zeros(self.player + 1, bool)
        tree = np.zeros(self.player + 1, bool)
        known = known_colours()
        for number, name in names.items():
            self.colours[number] = colour_of(name, known)
            soft[number] = name.startswith(SOFT)
            tree[number] = name.startswith(TREE)
        self.colours[WATER], self.colours[self.pipe], self.colours[self.player] = (
            WATER_COLOUR, PIPE_COLOUR, PLAYER_COLOUR)
        self.is_water = self.blocks == WATER
        self.is_solid = (self.blocks > WATER) & ~soft[self.blocks]
        ground = (self.is_solid | self.is_water) & ~tree[self.blocks]
        # For each column, the height of its highest block of ground or water, from the corner.
        self.ground = np.where(ground, np.arange(height)[:, None, None], 0).max(0)

    def solid_at(self, positions, mask=None):
        """Whether each position, given as x, y, z in the world, is in a block of the mask (the solid ones)."""
        mask = self.is_solid if mask is None else mask
        height, depth, width = mask.shape
        cells = np.floor(np.asarray(positions) - self.corner).astype(int)
        inside = ((cells >= 0) & (cells < (width, height, depth))).all(-1)
        x, y, z = np.moveaxis(np.clip(cells, 0, (width - 1, height - 1, depth - 1)), -1, 0)
        return mask[y, z, x] & inside

    def with_blocks(self, cells, number):
        """A copy of the blocks without the low plants, and with some more, given as x, y, z in the world."""
        blocks = np.where(self.is_solid | self.is_water, self.blocks, AIR)
        x, y, z = (np.floor(np.asarray(cells)).astype(int) - self.corner).T
        blocks[y, z, x] = number
        return blocks

    def picture(self, blocks, eye, direction, width=640, height=360, field_of_view=65, reach=170):
        """Follows one ray per pixel, block by block, until it meets something."""
        eye = np.asarray(eye, float) - self.corner
        rays = rays_of(np.asarray(direction, float), width, height, field_of_view)
        cell = np.repeat(np.floor(eye).astype(int)[None], len(rays), 0)
        step = np.sign(rays).astype(int)
        per_block = 1 / np.abs(rays)
        next_side = np.where(step > 0, cell + 1 - eye, eye - cell) * per_block
        colours = np.repeat(np.array(SKY, float)[None], len(rays), 0)
        is_wet = np.zeros(len(rays), bool)
        going = np.arange(len(rays))
        limits = np.array(blocks.shape)[[2, 0, 1]]
        while len(going):
            axis = next_side[going].argmin(1)
            distance = next_side[going, axis]
            next_side[going, axis] += per_block[going, axis]
            cell[going, axis] += step[going, axis]
            x, y, z = cell[going].T
            inside = ((cell[going] >= 0) & (cell[going] < limits)).all(1)
            met = np.zeros(len(going), int)
            met[inside] = blocks[y[inside], z[inside], x[inside]]
            is_wet[going[met == WATER]] = True
            hit = met > WATER
            fog = np.clip((distance[hit] - FOG_FROM) / FOG_LENGTH, 0, MOST_FOG)[:, None]
            shade = np.where(met[hit] == self.pipe, 1, SHADE[axis[hit]])[:, None]
            colours[going[hit]] = self.colours[met[hit]] * shade * (1 - fog) + np.array(SKY) * fog
            going = going[~hit & (distance < reach)]
        colours = np.where(is_wet[:, None], colours * 0.45 + np.array(WATER_COLOUR) * 0.55, colours)
        return Image.fromarray(colours.reshape(height, width, 3).clip(0, 255).astype("uint8"))


def rays_of(forward, width, height, field_of_view):
    forward = forward / np.linalg.norm(forward)
    right = np.cross(forward, (0, 1, 0))
    right /= np.linalg.norm(right)
    up = np.cross(right, forward)
    half = math.tan(math.radians(field_of_view) / 2)
    column, row = np.meshgrid(np.arange(width), np.arange(height))
    across = (column + 0.5 - width / 2) / (height / 2) * half
    above = (height / 2 - row - 0.5) / (height / 2) * half
    rays = (forward + across[..., None] * right + above[..., None] * up).reshape(-1, 3)
    rays /= np.linalg.norm(rays, axis=1, keepdims=True)
    # Not exactly 0, which has no inverse.
    return np.where(np.abs(rays) < 1e-9, 1e-9, rays)


def known_colours():
    """The colour the game itself computed for each block, from its assets."""
    colours = {}
    with zipfile.ZipFile(assets_zip()) as assets:
        for file in assets.namelist():
            if not file.startswith("Server/Item/Items/") or not file.endswith(".json"):
                continue
            found = re.search(rb'"(?:TextureComputedColor|ParticleColor)"\s*:\s*"#([0-9a-fA-F]{6})"', assets.read(file))
            if found:
                colours[file.split("/")[-1][:-len(".json")]] = tuple(bytes.fromhex(found.group(1).decode()))
    return colours


def colour_of(name, known):
    if name.startswith("Soil_Grass"):
        return GRASS
    return known.get(name.lstrip("*").split("_State_")[0], PLAIN)


def sheet(pictures, columns):
    """All the pictures in one, row by row."""
    width, height = pictures[0].size
    rows = -(-len(pictures) // columns)
    whole = Image.new("RGB", (width * columns, height * rows))
    for index, picture in enumerate(pictures):
        whole.paste(picture, (index % columns * width, index // columns * height))
    return whole
