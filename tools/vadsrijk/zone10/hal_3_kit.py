"""Zone 10, hall 3 Dieptal: small building helpers on top of hal_3_wereld.Vol (frame of the hall, terrace floors, ramps in half steps,
rails with real shapes, lantern posts, timber frames, carving into the rock).

Frame: vorm10.FR["dieptal"]: a along the hall (a > 0 = north end, gallery 3-5; a < 0 = south end, gallery 2-3), b across (b > 0 = WEST wall,
b < 0 = EAST wall). Terraces (stand y) by |b|: De Put < 26 (34), 26..36 (46), 36..46 (58), 46..56 (70), 56..66 (82), 66.. (94);
south shelf a < -96 (82), north shelf a > 90 (58).
"""
import math

import numpy as np

import vorm10 as V
import hal_3_wereld as HW

F = V.FR["dieptal"]
RANDEN = (26, 36, 46, 56, 66)            # |b| of the risers
NIVEAU = (34, 46, 58, 70, 82, 94)
RICHT = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}
OMG = {"north": "south", "south": "north", "east": "west", "west": "east"}


def xz(a, b):
    x, z = F.w(a, b)
    return int(math.floor(x + .5)), int(math.floor(z + .5))


def ab(x, z):
    return F.l(x + .5, z + .5)


def niveau(b):
    b = abs(b)
    for r, n in zip(RANDEN, NIVEAU):
        if b < r:
            return n
    return 94


def cellen(a0, a1, b0, b1, extra=None):
    """world cells (x, z) whose middle lies in a0 <= a <= a1, b0 <= b <= b1 (frame)."""
    a0, a1 = sorted((a0, a1))
    b0, b1 = sorted((b0, b1))
    pts = [F.w(a, b) for a in (a0, a1) for b in (b0, b1)]
    xs = [p[0] for p in pts]
    zs = [p[1] for p in pts]
    uit = []
    for x in range(int(min(xs)) - 1, int(max(xs)) + 2):
        for z in range(int(min(zs)) - 1, int(max(zs)) + 2):
            a, b = ab(x, z)
            if a0 <= a <= a1 and b0 <= b <= b1 and (extra is None or extra(a, b)):
                uit.append((x, z))
    return uit


def kijk_naar(dx, dz):
    """compass name of a direction vector (largest component)."""
    if abs(dx) >= abs(dz):
        return "east" if dx > 0 else "west"
    return "south" if dz > 0 else "north"


def naar_hal(b):
    """the compass side a building on wall b looks toward (into the hall): along +b for the west wall... sign(b) * -v."""
    s = -1 if b > 0 else 1
    return kijk_naar(s * F.vx, s * F.vz)


def naar_wand(b):
    return OMG[naar_hal(b)]


class Bouw:
    """the hall's builder: the volume + the base floor map + reservations (walking routes the rails must not block)."""

    def __init__(self, W):
        self.W = W
        self.route = set()          # (x, y, z) stand cells of built routes (ramps, landings, bridges, stairs)
        self.vrij = set()           # cells that must stay free (head room of routes, door boxes)
        self.plekken = {}           # anchor id -> (x, y, z)
        self.notities = []
        op = W.open
        # the hall floor per column: the lowest open cell above y 25 that has a solid (non-open) block under it
        y0 = 25 - HW.Y1
        sub = op[:, y0:140, :]
        heeft = sub.any(axis=1)
        eerste = np.argmax(sub, axis=1) + y0 + HW.Y1
        self.vloer0 = np.where(heeft, eerste, -1).astype(np.int32)

    # ---- floors
    def vloer(self, x, z):
        i, k = x - HW.X1, z - HW.Z1
        if 0 <= i < self.vloer0.shape[0] and 0 <= k < self.vloer0.shape[1]:
            return int(self.vloer0[i, k])
        return -1

    def vloer_onder(self, x, z, y):
        """stand y of the base ground under height y (the first non-open cell going down from y)."""
        i, k = x - HW.X1, z - HW.Z1
        if not (0 <= i < self.vloer0.shape[0] and 0 <= k < self.vloer0.shape[1]):
            return -1
        kol = self.W.open[i, :, k]
        for yy in range(int(y) - HW.Y1, 0, -1):
            if not kol[yy]:
                return yy + 1 + HW.Y1
        return -1

    def hoogte_nu(self, x, z, y_van=140, y_tot=20):
        """stand y now: the first cell from above that is free with a solid under it."""
        W = self.W
        for y in range(y_van, y_tot, -1):
            if not W.lucht(x, y - 1, z) and W.lucht(x, y, z):
                return y
        return None

    def zet(self, x, y, z, s, be=None):
        self.W.zet(x, y, z, s, be)

    def vul(self, *a):
        self.W.vul(*a)

    def leeg(self, x1, y1, z1, x2, y2, z2):
        self.W.vul(x1, y1, z1, x2, y2, z2, "air")

    def plek(self, id_, x, y, z):
        self.plekken[id_] = (int(x), int(y), int(z))

    def is_route(self, x, z, y=None, marge=0):
        for dy in (range(-1, 4) if y is not None else [None]):
            for dx in range(-marge, marge + 1):
                for dz in range(-marge, marge + 1):
                    if y is None:
                        if any((x + dx, yy, z + dz) in self.route for yy in range(20, 140)):
                            return True
                    elif (x + dx, y + dy, z + dz) in self.route:
                        return True
        return False


# ------------------------------------------------------------------ materials
def trap(mat, facing, half="bottom", shape="straight"):
    return f"{mat}_stairs[facing={facing},half={half},shape={shape},waterlogged=false]"


def plaat(mat, type_="bottom"):
    return f"{mat}_slab[type={type_},waterlogged=false]"


STEEN = "stone_bricks"
STEEN_T = "stone_brick"
HOUT = "spruce"
DONKER = "dark_oak"


def lantaarn(hangend=False):
    return f"lantern[hanging={'true' if hangend else 'false'},waterlogged=false]"


# ------------------------------------------------------------------ ramps in half steps
def helling(B, cel_lijst, h_van_a, mat=STEEN, mat_t=STEEN_T, onder=None):
    """build a ramp over the given cells: h_van_a(a) = continuous stand height; rounded to half blocks (bottom slab on top of full blocks).
    Fills down to `onder` (default: the base floor of the column - 1). Records the stand cells as route. Returns the cells (x, y_stand2)."""
    W = B.W
    uit = []
    for (x, z) in cel_lijst:
        a, b = ab(x, z)
        h = round(h_van_a(a) * 2) / 2
        bodem = B.vloer(x, z) if onder is None else onder
        if bodem < 0:
            continue
        top = math.floor(h)
        if top > bodem:
            W.vul(x, bodem, z, x, top - 1, z, mat)
        if h - top > .25:
            W.zet(x, top, z, plaat(mat_t))
            stand = top + 1
        else:
            stand = top
        for dy in range(3):
            if not W.lucht(x, stand + dy, z) and (dy > 0 or h - top <= .25):
                W.zet(x, stand + dy, z, "air")
        B.route.add((x, stand, z))
        uit.append((x, h, z))
    return uit


# ------------------------------------------------------------------ rails with real shapes
def rails_vorm(cellen_set):
    """cells {(x, y, z)} of one connected rail line -> {(x, y, z): shape}. Straight, curved and ascending shapes from the neighbours."""
    uit = {}
    for (x, y, z) in cellen_set:
        buren = []
        for naam, (dx, dz) in RICHT.items():
            for dy in (0, 1, -1):
                if (x + dx, y + dy, z + dz) in cellen_set:
                    buren.append((naam, dy))
                    break
        op = [n for n, dy in buren if dy == 1]
        if op:
            uit[(x, y, z)] = "ascending_" + op[0]
            continue
        namen = sorted(n for n, _ in buren)
        if len(namen) >= 2:
            s = set(namen[:2]) if len(namen) == 2 else None
            if s is None:
                ns = [n for n in namen if n in ("north", "south")]
                ew = [n for n in namen if n in ("east", "west")]
                s = set(ns[:1] + ew[:1]) if ns and ew else set(namen[:2])
            if s == {"north", "south"}:
                uit[(x, y, z)] = "north_south"
            elif s == {"east", "west"}:
                uit[(x, y, z)] = "east_west"
            else:
                ns = "north" if "north" in s else "south"
                ew = "east" if "east" in s else "west"
                uit[(x, y, z)] = f"{ns}_{ew}"
        elif len(namen) == 1:
            uit[(x, y, z)] = "north_south" if namen[0] in ("north", "south") else "east_west"
        else:
            uit[(x, y, z)] = "north_south"
    return uit


def rasterlijn(punten, stap=.2, gat=None):
    """a polyline of (x, y, z) floats -> an ordered list of 4-connected cells (x, y, z) (y changes only with a horizontal step).
    gat = (s0, s1): leave out the cells whose arc length lies in it."""
    cel = []
    weg = 0.0
    vorige = None
    for (p, q) in zip(punten[:-1], punten[1:]):
        L = math.dist(p, q)
        n = max(1, int(L / stap))
        for i in range(n + 1):
            t = i / n
            s = weg + L * t
            x = p[0] + (q[0] - p[0]) * t
            y = p[1] + (q[1] - p[1]) * t
            z = p[2] + (q[2] - p[2]) * t
            c = (math.floor(x), math.floor(y + .25), math.floor(z))
            if vorige is None:
                cel.append((c, s))
                vorige = c
                continue
            if (c[0], c[2]) == (vorige[0], vorige[2]):
                continue
            if c[0] != vorige[0] and c[2] != vorige[2]:
                tussen = (c[0], vorige[1], vorige[2])
                cel.append((tussen, s))
                vorige = tussen
            ny = c[1]
            if abs(ny - vorige[1]) > 1:
                ny = vorige[1] + (1 if ny > vorige[1] else -1)
            c = (c[0], ny, c[2])
            cel.append((c, s))
            vorige = c
        weg += L
    if gat:
        cel = [(c, s) for (c, s) in cel if not (gat[0] <= s <= gat[1])]
    return [c for c, _ in cel]
