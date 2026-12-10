"""Knabbelstede generator: the voxel volume (the Scene of the concept renders, without the renderer).

Local coordinates: x east, y up, z south. Block ids without a namespace are guhs blocks. Same API as
guhscape/renders/_bron/vibekit.Scene (set/get/fill/walls/is_air), so the render scene code runs unchanged.
"""
import numpy as np


class Scene:
    def __init__(self, X=64, Y=48, Z=64):
        self.pal = ["minecraft:air"]
        self.idx = {"minecraft:air": 0}
        self.v = np.zeros((X, Y, Z), np.uint16)
        self.roof = set()
        self.fig = []
        self.oren = []
        self.bomen = []

    def id(self, s):
        if ":" not in s:
            s = "guhs:" + s
        if s not in self.idx:
            self.idx[s] = len(self.pal)
            self.pal.append(s)
        return self.idx[s]

    def inb(self, x, y, z):
        X, Y, Z = self.v.shape
        return 0 <= x < X and 0 <= y < Y and 0 <= z < Z

    def set(self, x, y, z, s, roof=False, keep=False):
        x, y, z = int(x), int(y), int(z)
        if not self.inb(x, y, z) or (keep and self.v[x, y, z] != 0):
            return
        self.v[x, y, z] = self.id(s)
        if roof:
            self.roof.add((x, y, z))
        else:
            self.roof.discard((x, y, z))

    def get(self, x, y, z):
        return self.pal[self.v[x, y, z]] if self.inb(x, y, z) else "minecraft:air"

    def is_air(self, x, y, z):
        return self.get(x, y, z) == "minecraft:air"

    def fill(self, x1, y1, z1, x2, y2, z2, s, roof=False, keep=False):
        for x in range(min(x1, x2), max(x1, x2) + 1):
            for y in range(min(y1, y2), max(y1, y2) + 1):
                for z in range(min(z1, z2), max(z1, z2) + 1):
                    self.set(x, y, z, s, roof, keep)

    def walls(self, x1, y1, z1, x2, y2, z2, s, roof=False):
        for x in range(min(x1, x2), max(x1, x2) + 1):
            for z in range(min(z1, z2), max(z1, z2) + 1):
                if x in (x1, x2) or z in (z1, z2):
                    for y in range(min(y1, y2), max(y1, y2) + 1):
                        self.set(x, y, z, s, roof)

    def air(self, x1, y1, z1, x2, y2, z2):
        self.fill(x1, y1, z1, x2, y2, z2, "minecraft:air")


def stairs(name, facing, half="bottom", shape="straight"):
    return f"{name}[facing={facing},half={half},shape={shape},waterlogged=false]"


def slab(name, t="bottom"):
    return f"{name}[type={t},waterlogged=false]"
