"""Zone 9, slice decor: what opens per player, as vox files of their own (never blocks of the map).

  python tools/vadsrijk/zone9/decor_vox.py            writes src/main/resources/assets/guhs/vadsrijk/z9/{decor_01..13,ezelsoor,spiegel}.vox
  python tools/vadsrijk/zone9/decor_vox.py beeld DIR  the same + pictures (shut from the front and the back, open, all thirteen)

VAST[nr] = the FIXED plates of a tale (block scenery, drawn by the world: list of (Plaat, R, pan), bottom row one block under the walking height,
see decor9.py/boog), WITHOUT the loose parts below. teken_vast(W, nr) draws them in a window whose origin is the middle of the circle at walking
height (01, 08, 10 draw their own already; 09 has reeds of its own).

A vox file (gzip, big endian): int 'Z9V1', int n_palette, n x utf (block state), int n_parts, per part: utf name, byte group, byte drawn_shut,
floats px py pz (hinge, from the block corner of the middle of the circle at walking height), yaw, shut, open (degrees), scale, thickness,
spilX spilY spilZ, int wait (ticks), int n, n x (short x, y, z, palette). A part turns about its own x axis (group 3: its z axis); yaw 0 = its
front looks south. Groups: 0 = closing line, 1 = all thirteen, 2 = there until the fourth house is done, 3 = hand of the clock.
"""
import gzip
import math
import os
import struct
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

HIER = os.path.dirname(os.path.abspath(__file__))
WORTEL = os.path.normpath(os.path.join(HIER, "..", "..", ".."))
UIT = os.path.join(WORTEL, "src", "main", "resources", "assets", "guhs", "vadsrijk", "z9")
WIT, GOUD = "white_concrete", "gold_block"
GEEL, ORANJE = "yellow_concrete", "orange_concrete"
NAAM = {1: "toren", 2: "doorn", 3: "bigguhs", 4: "guhbin", 5: "balzaal", 6: "oma", 7: "blubs", 8: "kikker", 9: "lelijk", 10: "guheizer", 11: "alice", 12: "laars",
        13: "repel"}


class Plaat:
    """Cut-out drawing of blocks: x to the right, y UP from 0 (as renders-sprookjes/_bron/z9kit.Plaat)."""

    def __init__(self, b, h):
        self.b, self.h = b, h
        self.im = Image.new("L", (b, h), 0)
        self.d = ImageDraw.Draw(self.im)
        self.mat = [None]

    def k(self, m):
        if m not in self.mat:
            self.mat.append(m)
        return self.mat.index(m)

    def veel(self, pts, m):
        self.d.polygon([(p[0], self.h - 1 - p[1]) for p in pts], fill=self.k(m) if m else 0)
        return self

    def rond(self, cx, cy, rx, m, ry=None):
        ry = ry or rx
        self.d.ellipse((cx - rx, self.h - 1 - cy - ry, cx + rx, self.h - 1 - cy + ry), fill=self.k(m) if m else 0)
        return self

    def vak(self, x0, y0, x1, y1, m):
        self.d.rectangle((x0, self.h - 1 - y1, x1, self.h - 1 - y0), fill=self.k(m) if m else 0)
        return self

    def lijn(self, pts, m, dik=1):
        self.d.line([(p[0], self.h - 1 - p[1]) for p in pts], fill=self.k(m), width=dik)
        return self

    def boom(self, x, h, r, m, st="spruce_planks"):
        self.vak(x - max(1, r // 4), 0, x + max(0, r // 4 - 1), h, st)
        return self.rond(x, h, r, m, int(r * 1.05))

    def spar(self, x, h, r, m, n=3):
        for k in range(n):
            a = h * (.12 + k * .26)
            self.veel([(x - r * (1 - k * .22), a), (x + r * (1 - k * .22), a), (x, min(h, a + h * .48))], m)
        return self

    def wolk(self, x, y, r, m="white_wool"):
        for (dx, dy, q) in ((-1.3, 0, .7), (0, .25, 1), (1.2, .05, .8), (.6, -.2, .7), (-.6, -.2, .7)):
            self.rond(x + dx * r, y + dy * r, r * q, m, r * q * .7)
        return self

    def heuvels(self, m, hs, stap):
        return self.veel([(0, 0)] + [(k * stap, h) for k, h in enumerate(hs)] + [(self.b - 1, hs[-1]), (self.b - 1, 0)], m)

    def ster(self, a, b, m=GEEL):
        return self.veel([(a, b + 3), (a + 1, b + 1), (a + 3, b), (a + 1, b - 1), (a, b - 3), (a - 1, b - 1), (a - 3, b), (a - 1, b + 1)], m)

    def zon(self, x, y, r):
        for k in range(14):
            a = k / 14 * 2 * math.pi
            self.veel([(x + math.cos(a + q) * r * f, y + math.sin(a + q) * r * f) for (q, f) in ((-.12, 1.15), (.12, 1.15), (0, 1.7))], ORANJE)
        return self.rond(x, y, r, GEEL)

    def raster(self):
        """[x, y] palette numbers, y up."""
        return np.flipud(np.asarray(self.im)).T.copy()


def rand(a):
    """The cells round the drawing (8 neighbours): the white paper edge. a is padded by one on every side first."""
    q = np.pad(a > 0, 1)
    dil = q.copy()
    for i in (-1, 0, 1):
        for j in (-1, 0, 1):
            dil |= np.roll(np.roll(q, i, 0), j, 1)
    return dil & ~q


# ==================================================================================================== the fixed plates (decor9.py without its loose parts)
def _vast():
    V = {}
    a = Plaat(44, 46).heuvels("light_blue_concrete", (20, 26, 18, 30, 22, 24), 8.6)
    b = Plaat(44, 28).heuvels("lime_terracotta", (9, 13, 8, 12, 9, 10), 8.6)
    for (x, h, q) in ((5, 14, 5), (14, 20, 6), (31, 19, 5), (39, 14, 5)):
        b.boom(x, h, q, "green_concrete" if x % 2 else "lime_concrete")
    V[1] = [(a, 28, 8), (b, 22, 8)]
    V[2] = [(Plaat(54, 56).heuvels("purple_terracotta", (24, 36, 28, 44, 30, 26), 10.6), 35, 8)]
    a = Plaat(76, 46).heuvels("lime_concrete", (15, 23, 14, 25, 16, 22, 15), 12.6)
    for x in range(2, 76, 7):
        a.veel([(x, 0), (x + 3, 0), (x + 1, 11 + x % 5)], "green_terracotta")
    b = Plaat(60, 12)
    for x in range(0, 60, 5):
        b.vak(x, 0, x + 2, 6 + x % 3, "brown_concrete")
    b.vak(0, 3, 59, 4, "brown_concrete")
    V[3] = [(a, 45, 8), (b, 30, 8)]
    a = Plaat(56, 52)
    for (x, h, q) in ((6, 30, 7), (49, 32, 8)):
        a.boom(x, h, q, "green_concrete" if x % 4 else "green_terracotta")
    V[4] = [(a.heuvels("lime_terracotta", (10, 14, 9, 15, 10, 12), 11), 37, 8)]
    a = Plaat(54, 66).veel([(0, 0), (0, 26), (8, 42), (20, 54), (27, 58), (34, 54), (46, 42), (53, 26), (53, 0)], "guhs:pastelbaksteen_korenbloem")
    for (x, q, h) in ((10, 3, 24), (19, 3, 34), (27, 4, 42), (36, 3, 34), (45, 3, 24)):
        a.vak(x - q, 0, x + q, h, "guhs:pastelbaksteen_lavendel").veel([(x - q - 2, h), (x + q + 2, h), (x, h + 9)], "purple_concrete")
        a.vak(x, h - 8, x, h - 4, GEEL)
    V[5] = [(a, 35, 8)]
    V[6] = []
    for (R, kl, h, q, n) in ((29, "green_terracotta", 33, 7, 6), (24, "green_concrete", 25, 6, 5)):
        a = Plaat(44, 38)
        for x in range(n):
            a.spar(5 + x * 34 / (n - 1), h + (x * 5) % 4, q, kl)
        V[6].append((a.vak(0, 0, 43, 3, kl), R, 8))
    a = Plaat(48, 40)
    for x in range(7):
        c, h = 4 + x * 6.6, (20, 27, 33, 37, 32, 26, 19)[x]
        a.veel([(c - 9, 0), (c + 9, 0), (c, h)], ("gray_concrete", "light_gray_concrete")[x % 2]).veel([(c - 3, h * .68), (c + 3, h * .68), (c, h)], "white_wool")
    V[7] = [(a, 30, 8)]
    a = Plaat(52, 34).heuvels("guhs:pastelbaksteen_aqua", (16, 22, 14, 20, 15), 12)
    b = Plaat(46, 26)
    for x in range(2, 46, 4):
        h = 9 + (x * 7) % 8
        b.vak(x, 0, x, h, "lime_concrete").vak(x - 1, h, x + 1, h + 5, "brown_concrete")
    V[8] = [(a, 33, 8), (b.vak(0, 0, 45, 5, "green_terracotta"), 29, 8)]
    V[9] = []
    a = Plaat(50, 60).vak(0, 0, 49, 44, "guhs:pastelbaksteen_lavendel")
    for x in range(0, 50, 6):
        a.vak(x, 0, x + 2, 44, "guhs:pastelbaksteen_orchidee")
    for f in ((lambda q: q), (lambda q: 49 - q)):
        a.veel([(f(0), 44), (f(18), 44), (f(8), 20), (f(10), 0), (f(0), 0)], "red_concrete").vak(min(f(0), f(9)), 19, max(f(0), f(9)), 21, GEEL)
    V[10] = [(a.vak(0, 45, 49, 48, GEEL), 32, 8)]
    V[11] = [(Plaat(70, 46).heuvels("green_concrete", (8, 11, 7, 12, 8, 10), 14), 45, 14)]
    a = Plaat(52, 54).heuvels("lime_concrete", (14, 20, 13, 22, 14, 18), 10.4)
    for x in range(0, 52, 7):
        a.veel([(x, 0), (x + 2, 0), (x + 3, 10 + x % 4), (x + 1, 10 + x % 4)], GEEL)
    V[12] = [(a, 33, 8)]
    a = Plaat(44, 46).veel([(0, 0), (0, 24), (10, 36), (22, 42), (34, 36), (43, 24), (43, 0)], "guhs:pastelbaksteen_korenbloem")
    for x in range(6):
        a.spar(3 + x * 7.6, 22 + (x * 5) % 6, 6, "green_terracotta")
    V[13] = [(a, 29, 8)]
    return V


VAST = _vast()


def boog(W, p, R, pan=8, dik=2, steun=99):
    """Plate in straight panels on a circle of radius R round (0, 0), north side; bottom row one under the walking height; only into air."""
    a = p.raster()
    br = rand(a)
    ox, vorig = -(p.b // 2), None

    def paneel(xc):
        return int(round(-math.sqrt(max(1.0, R * R - min(R * .97, abs(xc)) ** 2))))
    for i in range(-1, p.b + 1):
        zz = paneel((math.floor((i - p.b / 2) / pan) + .5) * pan)
        z0, z1 = zz - dik + 1, zz
        if vorig is not None and vorig != zz:
            z0, z1 = min(z0, vorig), max(z1, min(vorig, zz + 6)) if vorig > zz else z1
        for j in range(p.h + 1):
            c = a[i, j] if 0 <= i < p.b and j < p.h else 0
            m = p.mat[c] if c else (WIT if br[i + 1, j + 1] else None)
            if m:
                for z in range(z0, z1 + 1):
                    W.zet(ox + i, j - 1, z, m, keep=j > 0)
        vorig = zz
    for f_ in (.2, .5, .8):                               # cardboard props
        i = int(p.b * f_)
        k = np.nonzero(a[i])[0]
        if len(k):
            zz, hh = paneel((math.floor((i - p.b / 2) / pan) + .5) * pan), int(min(k.max() * .5, 12))
            for d_ in range(1, min(steun, hh // 2) + 1):
                for j in range(0, hh - 2 * d_ + 1):
                    W.zet(ox + i, j - 1, zz - dik + 1 - d_, WIT, keep=True)


def teken_vast(W, nr):
    for (p, R, pan) in VAST[nr]:
        boog(W, p, R, pan)


def omtrek(nr):
    """Height of the back plate per column (what hides a part that is shut)."""
    if not VAST[nr]:
        return None
    a = VAST[nr][0][0].raster() > 0
    return np.where(a.any(1), a.shape[1] - np.argmax(a[:, ::-1], 1), 0)


# ==================================================================================================== the parts that open
class Deel:
    def __init__(self, naam, groep, plek, yaw, dicht, vox, spil, schaal=1.0, dikte=.7, open_=0.0, wacht=0, toon=True):
        self.naam, self.groep, self.plek, self.yaw, self.dicht, self.open = naam, groep, plek, yaw, dicht, open_
        self.vox, self.spil, self.schaal, self.dikte, self.wacht, self.toon = vox, spil, schaal, dikte, wacht, toon

    def vlakken(self):
        s = set(v[:3] for v in self.vox)
        return sum((x + a, y + b, z + c) not in s for (x, y, z) in s for (a, b, c) in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)))


def uitknip(p, yh, kant=True):
    """Cells of a plate from row yh up -> (i0, i1, [(i - i0, j - yh, 0, mat)]) with the white edge."""
    a = p.raster()
    a[:, :max(0, yh)] = 0
    if kant:
        br = rand(a)
        a = np.pad(a, 1)
        a[br] = p.k(WIT)
        o = 1
    else:
        o = 0
    ii, jj = np.nonzero(a)
    ok = jj - o >= yh
    ii, jj = ii[ok], jj[ok]
    i0, i1 = ii.min(), ii.max()
    return i0 - o, i1 - o, [(int(i - i0), int(j - o - yh), 0, p.mat[a[i, j]]) for i, j in zip(ii, jj)]


def vleugel(nr, naam, p, R, yh=None, wacht=0, groep=0, extra=0.0):
    """A part drawn on a plate (pixel columns of the tale's back plate), standing tangent to the arc behind it, facing the middle."""
    a = p.raster() > 0
    kol = np.nonzero(a.any(1))[0]
    om = omtrek(nr)
    if yh is None:
        yh = max(2, int(om[kol.min():kol.max() + 1].min()) - 2) if om is not None else 2
        yh = min(yh, int(np.nonzero(a.any(0))[0].max()) - 4)
    i0, i1, vox = uitknip(p, yh)
    xc = (i0 + i1 + 1) / 2 - p.b / 2
    fi = math.asin(max(-.97, min(.97, xc / (R + 3))))
    Rw = R + 2.4 + 3.2 * abs(math.sin(fi)) + extra
    hoog = max(v[1] for v in vox) + 1
    toon = yh >= 8
    return Deel(naam, groep, (Rw * math.sin(fi), yh - 1.0, -Rw * math.cos(fi)), -math.degrees(fi), -178.0, vox, ((i1 - i0 + 1) / 2, 0, 1), wacht=wacht, toon=toon)


def waaier(R, L, yaw=0.0, plek=None, n=7):
    """The last layer (all thirteen): golden stars on white stalks behind the whole decor, opening like a fan from the ground."""
    b = 2 * int(L * .72) + 13
    p = Plaat(b, int(L) + 6)
    m = b // 2
    tops = []
    for k in range(n):
        a = math.radians(50 + 80 * k / (n - 1))
        l = L * (1 if k % 2 == 0 else .86)
        tops.append((int(round(m + math.cos(a) * l)), int(round(math.sin(a) * l))))
        p.lijn([(m + math.cos(a) * l * .2, math.sin(a) * l * .2), tops[-1]], WIT)
    for (x, y) in tops:
        p.ster(x, y, GOUD)
    a = p.raster()
    ii, jj = np.nonzero(a)
    vox = [(int(i), int(j), 0, p.mat[a[i, j]]) for i, j in zip(ii, jj)]
    return Deel("waaier", 1, plek or (0.0, -1.0, -(R + 6.5)), yaw, -90.0, vox, (m + .5, 0, 1), wacht=0, toon=False)


def _kaart(c, h, t):
    p = Plaat(70, 46).vak(c - 6, 0, c + 6, h, "white_wool")
    m = "red_concrete" if t == "h" else "black_concrete"
    b = h - 9
    if t == "h":
        p.rond(c - 2, b + 2, 2, m).rond(c + 2, b + 2, 2, m).veel([(c - 4, b + 2), (c + 4, b + 2), (c, b - 4)], m)
    elif t == "s":
        p.rond(c - 2, b - 1, 2, m).rond(c + 2, b - 1, 2, m).veel([(c - 4, b), (c + 4, b), (c, b + 5)], m).vak(c, b - 4, c, b, m)
    else:
        p.rond(c, b + 2, 2, m).rond(c - 3, b - 1, 2, m).rond(c + 3, b - 1, 2, m).vak(c, b - 5, c, b, m)
    return p.vak(c - 5, h - 3, c - 4, h - 1, m).vak(c - 6, 0, c + 6, 2, "red_concrete")


def delen(nr):
    v = lambda naam, p, R, **q: vleugel(nr, naam, p, R, **q)
    P = lambda h=90: Plaat(VAST[nr][0][0].b, h)
    steel = lambda x, y0, y, m: P().vak(x - 2, y0, x + 2, y, m)
    if nr == 1:
        return [v("zon", P().zon(36, 34, 5), 28), v("wolk", steel(10, 18, 36, "light_blue_concrete").wolk(11, 38, 5), 28, wacht=8), waaier(28, 54)]
    if nr == 2:
        uit = [v("maan", P().rond(12, 46, 7, GEEL).rond(15, 48, 6, None), 35)]
        for a in range(5):
            x, y = 22 + a * 7, (52, 55, 51, 46, 50)[a]
            uit.append(v("ster %d" % (a + 1), P().vak(x, 30, x, y, "purple_terracotta").ster(x, y), 35, wacht=5 + 4 * a))
        return uit + [waaier(35, 58)]
    if nr == 3:
        stapel = []
        for (ox, oz, n, r) in ((0, 0, 7, 2.6), (6, 2, 5, 2.4), (2, 7, 4, 2.6)):
            for k in range(n * 2):
                rr = r if k % 2 == 0 else r - .7
                for x in range(-4, 5):
                    for z in range(-4, 5):
                        if x * x + z * z <= rr * rr + .6:
                            stapel.append((ox + x, k, oz + z, "stripped_birch_wood[axis=y]" if k % 2 == 0 else "smooth_sandstone"))
        return [v("zon", steel(24, 13, 26, "lime_concrete").zon(24, 36, 6), 45), v("wolk", steel(55, 14, 36, "lime_concrete").wolk(55, 39, 6), 45, wacht=8),
                Deel("beschuit", 2, (25.0, 0.0, 10.0), 0, 0, stapel, (3, 0, 3), schaal=.5, dikte=1), waaier(45, 60)]
    if nr == 4:
        g = ["green_concrete", "green_terracotta"]
        return [v("boomkruin links", P().boom(18, 42, 9, g[0]), 37, yh=7), v("boomkruin rechts", P().boom(34, 45, 10, g[1]), 37, yh=7, wacht=8), waaier(37, 62)]
    if nr == 5:
        uit = []
        for k, (x, q, y0, h) in enumerate(((7, 3, 22, 46), (46, 3, 22, 46), (27, 4, 48, 66))):
            p = P().vak(x - q, y0, x + q, h, "guhs:pastelbaksteen_lavendel").veel([(x - q - 2, h), (x + q + 2, h), (x, h + 10)], "purple_concrete")
            uit.append(v("toren %d" % (k + 1), p.vak(x, h - 8, x, h - 4, GEEL), 35, yh=(20, 20, 46)[k], wacht=4 * k))
        for k, (x, y) in enumerate(((3, 47), (16, 63), (37, 64), (42, 57), (51, 45))):
            uit.append(v("ster %d" % (k + 1), P().vak(x, 24, x, y, "light_blue_concrete").ster(x, y), 35, yh=(30, 46, 50, 44, 28)[k], wacht=12 + 3 * k, extra=1.6))
        uit.append(v("maan", P().vak(20, 48, 21, 66, "light_blue_concrete").rond(21, 70, 6, GEEL).rond(24, 72, 5, None), 35, yh=52, wacht=28, extra=1.6))
        uit.append(Deel("wijzer", 3, (-3.5, 33.5, 9.1), 0, 30.0, [(x, y, 0, "black_concrete") for x in (0, 1) for y in range(-2, 6)] + [(x, y, 0, "black_concrete") for x in (-1, 2) for y in (4, 5)]
                        + [(0, 6, 0, GOUD), (1, 6, 0, GOUD)], (1, 0, 0), schaal=.6, dikte=.5))
        return uit + [waaier(35, 74)]
    if nr == 6:
        return [v("zon", P().zon(22, 42, 5), 29, yh=22), v("wolk", steel(8, 16, 40, "green_terracotta").wolk(9, 43, 5), 29, yh=20, wacht=6),
                v("den links", P().spar(13, 47, 8, "green_concrete", 3), 29, yh=10, wacht=12), v("den rechts", P().spar(33, 45, 8, "green_terracotta", 3), 29, yh=10, wacht=16), waaier(29, 56)]
    if nr == 7:
        uit = [v("zon", P().zon(24, 47, 6), 30, yh=26, extra=1.6)]
        for k, x in enumerate((10, 38)):
            uit.append(v("wolk %d" % (k + 1), steel(x, 14, 38, "light_gray_concrete").wolk(x, 44, 5), 30, yh=24, wacht=6 + 6 * k, extra=1.6))
        for k in range(6):
            c, h = 7.3 + k * 6.6, (28, 38, 46, 45, 37, 27)[k]
            p = P().veel([(c - 6, 0), (c + 6, 0), (c, h)], ("light_gray_concrete", "gray_concrete")[k % 2]).veel([(c - 2.2, h * .7), (c + 2.2, h * .7), (c, h)], "white_wool")
            uit.append(v("top %d" % (k + 1), p, 30, yh=(11, 17, 23, 23, 17, 11)[k], wacht=2 * k))
        return uit + [waaier(30, 50)]
    if nr == 8:
        return [v("zon", steel(40, 10, 24, "guhs:pastelbaksteen_aqua").zon(40, 30, 5), 33), v("wolk", steel(10, 10, 26, "guhs:pastelbaksteen_aqua").wolk(10, 29, 5), 33, wacht=8),
                waaier(33, 48)]
    if nr == 9:
        p = Plaat(22, 20).rond(13, 5, 8, "white_wool", 4).veel([(14, 5), (21, 13), (21, 5)], "white_wool").vak(4, 5, 6, 15, "white_wool").rond(4, 15, 3, "white_wool", 2)
        p.vak(0, 14, 1, 14, ORANJE).vak(3, 16, 3, 16, "black_concrete").vak(3, 18, 5, 18, GEEL).vak(3, 19, 3, 19, GEEL).vak(5, 19, 5, 19, GEEL)
        _, _, zw = uitknip(p, 0)
        _, _, zo = uitknip(Plaat(24, 24).zon(12, 10, 5), 0)
        return [Deel("zwanenwolk", 0, (-25.8, 4.0, 18.5), 90, -178.0, zw, (12, 0, 1), toon=False),
                Deel("zon", 0, (-25.8, 4.0, -21.0), 90, -178.0, zo, (10, 0, 1), wacht=8, toon=False), waaier(0, 34, yaw=90, plek=(-28.0, 2.0, 0.0))]
    if nr == 10:
        return [v("kroon", P().veel([(14, 49), (36, 49), (39, 60), (32, 54), (25, 62), (18, 54), (11, 60)], GEEL).rond(25, 52, 1, "red_concrete").rond(19, 52, 1, "blue_concrete")
                  .rond(31, 52, 1, "blue_concrete").vak(12, 45, 38, 49, GEEL), 32, yh=46), waaier(32, 68)]
    if nr == 11:
        uit = [v("kaart %d" % (k + 1), _kaart(c, h, t), 45, yh=6, wacht=6 * k) for k, (c, h, t) in enumerate(((8, 24, "h"), (21, 31, "s"), (35, 36, "h"), (49, 31, "k"), (62, 24, "s")))]
        return uit + [waaier(45, 56)]
    if nr == 12:
        muur = []
        for i in range(20):
            for j in range(17):
                kl = None
                if j <= 8:
                    kl = WIT
                    if j in (2, 5) and (i + j * 2) % 5 < 2:
                        kl = "light_gray_concrete"
                    if j == 8:
                        kl = "light_gray_concrete" if i % 4 < 2 else WIT
                for (cx, h, r, dak) in ((4, 11, 2, "blue_concrete"), (10, 13, 3, "red_concrete"), (16, 10, 2, "purple_concrete")):
                    if abs(i - cx) <= r and j <= h:
                        kl = WIT if j < h else "light_gray_concrete"
                        if j in (4, 5, 9) and abs(i - cx) <= (1 if r == 3 else 0):
                            kl = "black_concrete" if i != cx or j == 4 else GEEL
                    if h < j and abs(i - cx) <= (r + 1 - (j - h - 1)) and j - h - 1 <= r + 1:
                        kl = dak
                if kl:
                    muur.append((i, j, 0, kl))
        return [v("wolk links", steel(11, 12, 36, "lime_concrete").wolk(11, 40, 5), 33), v("wolk rechts", steel(41, 12, 42, "lime_concrete").wolk(41, 46, 5), 33, wacht=8),
                Deel("kasteelmuur", 0, (-14.0, 0.0, 14.0), 0, 89.0, muur, (10, 0, 1), wacht=10, toon=False), waaier(33, 62)]
    if nr == 13:
        uit = [v("maan", P().vak(33, 20, 34, 44, "light_blue_concrete").rond(33, 48, 5, GEEL).rond(36, 49, 4, None), 29, yh=26)]
        for k, (x, y, yh) in enumerate(((6, 44, 22), (15, 50, 32), (25, 47, 34))):
            uit.append(v("ster %d" % (k + 1), P().vak(x, 20, x, y, "light_blue_concrete").ster(x, y), 29, yh=yh, wacht=6 + 4 * k))
        return uit + [waaier(29, 58)]
    raise KeyError(nr)


# ==================================================================================================== the dog-ear: one word and a page number, flat and golden
EZEL = 58                                                 # the square; (0, 0) = its north-west corner
WOORD = (2, 30)                                           # where the word's box starts in it (x, z); slanted bold, as the closing line of the page
DERTIEN = (42, 46)


def _letters(t, maat, cursief):
    fo = ImageFont.truetype("C:/Windows/Fonts/" + ("georgiaz.ttf" if cursief else "timesbd.ttf"), maat)
    l, o, r, u = fo.getbbox(t)
    im = Image.new("L", (r - l + 2, u - o + 2), 0)
    ImageDraw.Draw(im).text((1 - l, 1 - o), t, font=fo, fill=255)
    return np.asarray(im).T > 112


def ezelsoor():
    """Two parts of flat cells (y 0): gold with an ink shadow. Drawn only for who has all thirteen (Z9EzelsoorRenderer); the file is in no tile."""
    uit = []
    for naam, t, maat, cur, (x0, z0) in (("woord", "".join(map(chr, (118, 97, 100, 115, 105, 103, 46))), 14, True, WOORD), ("nummer", "13", 13, False, DERTIEN)):
        m = _letters(t, maat, cur)
        vox = []
        for x, z in np.argwhere(m):
            vox.append((int(x + x0), 0, int(z + z0), GOUD))
        g = set((v[0], v[2]) for v in vox)
        for (x, z) in sorted(g):
            if (x + 1, z + 1) not in g:
                vox.append((x + 1, 0, z + 1, "guhs:vr_z9_inktletter[licht=false]"))
                g.add((x + 1, z + 1))
        uit.append(Deel(naam, 0, (0, 0, 0), 0, 0, vox, (0, 0, 0), dikte=1))
    return uit


def zwaan():
    """The swan under the Spiegelwater (right way up here; the renderer turns it over), voxels of a quarter block."""
    s = set()
    vox = []

    def zet(x, y, z, m):
        if (x, y, z) not in s:
            s.add((x, y, z))
            vox.append((x, y, z, m))
    for (x, y, m) in ((0, 12, GOUD), (-1, 13, GOUD), (1, 13, GOUD), (0, 13, GOUD)):
        zet(x, y, 7, m)
        zet(x, y, 6, GOUD)
    for z in (9, 10):
        zet(0, 10, z, ORANJE)
    zet(0, 10, 8, "black_concrete")
    for x in (-1, 1):
        zet(x, 10, 8, "black_concrete")
    for x in range(-5, 6):
        for y in range(0, 6):
            for z in range(-8, 7):
                if (x / 4.2) ** 2 + ((y - 2) / 2.8) ** 2 + ((z + 1) / 6.4) ** 2 <= 1:
                    zet(x, y, z, "white_wool")
                if abs(x) >= 3 and (y - 4) ** 2 / 4 + (z + 2) ** 2 / 25 <= 1 and abs(x) <= 4:
                    zet(x, y, z, WIT)
    for (y, z) in ((4, 5), (5, 6), (6, 6), (7, 6), (8, 6), (9, 6), (10, 6), (11, 7), (10, 7), (11, 6)):
        for x in (-1, 0, 1):
            for q in (0, 1):
                zet(x, y, z + q - (1 if y < 9 else 0), "white_wool")
    for z in (-8, -9, -10):
        for x in (-1, 0, 1):
            zet(x, 4 + (-8 - z) // 2, z, WIT)
    return [Deel("zwaan", 0, (0, 0, 0), 0, 0, vox, (.5, 0, 0), schaal=.16, dikte=1)]


# ==================================================================================================== writing
def _utf(s):
    b = s.encode("utf-8")
    return struct.pack(">H", len(b)) + b


def schrijf(naam, lijst):
    pal = []
    for d in lijst:
        for v in d.vox:
            s = v[3] if ":" in v[3] else "minecraft:" + v[3]
            if s not in pal:
                pal.append(s)
    uit = [b"Z9V1", struct.pack(">i", len(pal))] + [_utf(s) for s in pal] + [struct.pack(">i", len(lijst))]
    for d in lijst:
        uit.append(_utf(d.naam) + struct.pack(">bb", d.groep, 1 if d.toon else 0) + struct.pack(">11f", *d.plek, d.yaw, d.dicht, d.open, d.schaal, d.dikte, *d.spil)
                   + struct.pack(">ii", d.wacht, len(d.vox)))
        for (x, y, z, m) in d.vox:
            uit.append(struct.pack(">4h", x, y, z, pal.index(m if ":" in m else "minecraft:" + m)))
    os.makedirs(UIT, exist_ok=True)
    with open(os.path.join(UIT, naam + ".vox"), "wb") as f:
        f.write(gzip.compress(b"".join(uit), 9, mtime=0))


def alles():
    tot = 0
    for nr in NAAM:
        D = delen(nr)
        n = sum(d.vlakken() for d in D)
        tot += n
        schrijf("decor_%02d" % nr, D)
        print("%02d %-9s %2d delen, %5d vlakken, dicht %5d" % (nr, NAAM[nr], len(D), n, sum(d.vlakken() for d in D if d.toon)))
        assert n <= 6000, nr
    E, Z = ezelsoor(), zwaan()
    schrijf("ezelsoor", E)
    schrijf("spiegel", Z)
    print("ezelsoor", [(d.naam, len(d.vox), max(v[0] for v in d.vox), max(v[2] for v in d.vox)) for d in E], "zwaan", Z[0].vlakken(), "totaal decor", tot)


if __name__ == "__main__":
    alles()
    if len(sys.argv) > 2 and sys.argv[1] == "beeld":
        sys.path.insert(0, HIER)
        import decor_beeld
        decor_beeld.alles(sys.argv[2])
