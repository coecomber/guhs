"""Het Piep Paradijs: the overlay volume the builders draw in (world coordinates, 1 cell = 1 block).

V holds only what is built ON the ground plan (pp_plan): 0 = leave the plan's block, 1 = air (carved). get() looks through to the plan.
The same small drawing vocabulary as the concept-render kit (cylinder, ball, tube, disc), so the approved shapes carry over.
"""
import math

import numpy as np

import pp_plan as PP

Y0, Y1 = 48, 240
LUCHT = 1


class Vol:
    def __init__(self):
        self.D = PP.plan()
        self.V = np.zeros((PP.NX, Y1 - Y0, PP.NZ), np.uint16)
        self.pal = ["<plan>", "minecraft:air"]
        self.idx = {"minecraft:air": LUCHT}
        self.be = {}
        self.stammen = []                                 # (x, z, y, trunk height) of the trees (pp_licht: strings of lights)
        self.vrij = np.zeros((PP.NX, PP.NZ), bool)        # columns without plants
        self.geenblad = {}                                # (x, z) -> lowest leaf y allowed
        XX, ZZ = np.meshgrid(np.arange(PP.X0, PP.X1), np.arange(PP.Z0, PP.Z1), indexing="ij")
        self.XX, self.ZZ = XX, ZZ
        # over paths: leaves only from 3.5 above the walk surface (and one column around them)
        from scipy import ndimage
        pad = self.D["pad2"].astype(np.int32)
        lo = np.where(pad >= 0, (pad + 1) // 2 + 3, -1)
        self.bladmin = ndimage.maximum_filter(lo, 3)

    # ---- palette / cells
    def id(self, s):
        i = self.idx.get(s)
        if i is None:
            i = len(self.pal)
            self.pal.append(s)
            self.idx[s] = i
        return i

    def binnen(self, x, y, z):
        return PP.X0 <= x < PP.X1 and Y0 <= y < Y1 and PP.Z0 <= z < PP.Z1

    def get(self, x, y, z):
        """Block name at a cell ('terrein' for the plan's solid ground, 'water', 'minecraft:air')."""
        x, y, z = math.floor(x), math.floor(y), math.floor(z)
        if not self.binnen(x, y, z):
            return "terrein"
        v = self.V[x - PP.X0, y - Y0, z - PP.Z0]
        if v:
            return self.pal[v]
        i, k = x - PP.X0, z - PP.Z0
        if y <= self.D["top"][i, k]:
            return "terrein"
        if y <= self.D["wl"][i, k]:
            return "water"
        return "minecraft:air"

    def leeg(self, x, y, z):
        return self.get(x, y, z) == "minecraft:air"

    def zet(self, x, y, z, s, keep=False):
        x, y, z = math.floor(x), math.floor(y), math.floor(z)
        if not self.binnen(x, y, z):
            return
        if keep and not self.leeg(x, y, z):
            return
        if "leaves" in s and y < self.bladmin[x - PP.X0, z - PP.Z0]:
            return
        self.V[x - PP.X0, y - Y0, z - PP.Z0] = self.id(s)

    def fill(self, x0, y0, z0, x1, y1, z1, s, keep=False):
        for x in range(math.floor(min(x0, x1)), math.floor(max(x0, x1)) + 1):
            for z in range(math.floor(min(z0, z1)), math.floor(max(z0, z1)) + 1):
                for y in range(math.floor(min(y0, y1)), math.floor(max(y0, y1)) + 1):
                    self.zet(x, y, z, s, keep)

    # ---- shapes (cx, cz = the middle of the middle block, i.e. x + 0.0 = block x)
    def cil(self, cx, cz, r, y0, y1, s, hol=None, keep=False):
        """Upright cylinder round block (cx, cz); hol = wall thickness."""
        n = int(r) + 2
        for dx in range(-n, n + 1):
            for dz in range(-n, n + 1):
                d = math.hypot(dx - (cx - math.floor(cx)), dz - (cz - math.floor(cz)))
                if d <= r and (hol is None or d > r - hol):
                    for y in range(math.floor(y0), math.floor(y1) + 1):
                        st = s(dx, y, dz) if callable(s) else s
                        self.zet(math.floor(cx) + dx, y, math.floor(cz) + dz, st, keep)

    def bol(self, c, r, s, ry=None, hol=None, ymin=None, ymax=None, keep=False):
        """Ball / ellipsoid; s = state or f(dx, dy, dz) -> state; hol = shell thickness."""
        ry = r if ry is None else ry
        cx, cy, cz = c
        n, m = int(math.ceil(r)) + 1, int(math.ceil(ry)) + 1
        for x in range(math.floor(cx) - n, math.floor(cx) + n + 1):
            for z in range(math.floor(cz) - n, math.floor(cz) + n + 1):
                q = ((x - cx) ** 2 + (z - cz) ** 2) / (r * r)
                if q > 1:
                    continue
                for y in range(math.floor(cy) - m, math.floor(cy) + m + 1):
                    if (ymin is not None and y < ymin) or (ymax is not None and y > ymax):
                        continue
                    d = q + ((y - cy) / ry) ** 2
                    if d > 1:
                        continue
                    if hol is not None:
                        ri, rj = max(r - hol, 0.1), max(ry - hol, 0.1)
                        if ((x - cx) ** 2 + (z - cz) ** 2) / (ri * ri) + ((y - cy) / rj) ** 2 < 1:
                            continue
                    self.zet(x, y, z, s(x - cx, y - cy, z - cz) if callable(s) else s, keep)

    def buis(self, pts, rs, s, keep=False):
        """Tube along a polyline with a radius per point."""
        for (a, b), (ra, rb) in zip(zip(pts[:-1], pts[1:]), zip(rs[:-1], rs[1:])):
            L = math.dist(a, b)
            n = max(1, int(L * 2.5))
            for j in range(n + 1):
                t = j / n
                p = [a[q] + (b[q] - a[q]) * t for q in range(3)]
                r = ra + (rb - ra) * t
                m = int(math.ceil(r))
                for dx in range(-m, m + 1):
                    for dy in range(-m, m + 1):
                        for dz in range(-m, m + 1):
                            if dx * dx + dy * dy + dz * dz <= r * r + 0.15:
                                self.zet(round(p[0]) + dx, round(p[1]) + dy, round(p[2]) + dz, s, keep)

    def grondy(self, x, z):
        """First free y on the built ground (walks down from the sky through leaves to the first solid thing)."""
        return PP.grond(x, z)

    def vrijmaak(self, x, z, r):
        self.vrij |= np.hypot(self.XX - x, self.ZZ - z) <= r


_H = {}


def rng(*a):
    h = 2166136261
    for v in a:
        h = ((h ^ (int(v * 7919) & 0xFFFFFFFF)) * 16777619) & 0xFFFFFFFF
    return np.random.RandomState(h % (2 ** 31))
