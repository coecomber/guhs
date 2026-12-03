"""Zone 10 hall 4 Het Vergeten Rijk (slice hal4): the finished hall on top of the land (De Koningslaan, variant A + the statue of B).

    python tools/vadsrijk/zone10/hal_4.py [--droog] [--geen-pass] [--foto]      (~3-5 min, one process, ~2 GB)

Builds from the LAND's tiles (commit LAND = ae8d73721, copied once to _cache/hal4_basis), so it is rerunnable and idempotent:
  - De Koningslaan (y 14): a lane of blue light (glowing inlays under glass, edge lines), statietrappen to the side floors (y 20);
  - six seated Mika kings (Koning Ikwil VI .. I, ~100 above their plinths, empty bowls on their laps that grow toward the entrance),
    each with an inscription stele (relief + sign) and a blue fire at his feet; hal_4_beeld.py is the statue generator;
  - the heel door of Ikwil III: the secret stair from Schacht 13 runs on through his throne (gang door de troon) to the per-player
    door in his heel (free air, the box of Z10Barrieres), out onto his plinth and down to the side floor;
  - the First King, Koning Wiewil (~165 high, white stone), lifting an empty bowl to the ceiling; the mantelpad (half steps, rest
    landings every ~20) winds up his robe to the right shoulder, a spiral stair in his right sleeve ends in the bowl (uitkijkpunt
    zone10_schaal, WIE WIL ER NOG on the inner rim, a half-chiselled IK in front); De Koninklijke Voorraadkamer in his plinth behind the
    third old gate; Het Koningsvuur (soul campfire) at his feet;
  - Het Keukentje behind him (the charcoal drawing at knee height), de lege zevende sokkel with the stone cushion and the crown dent
    at the start of the lane, het wachthuisje, Juffrouw Stoffer's dig, the two other old gates (riddle heads) on the side floors,
    colossal columns, ruins of the old town, the echo stage, ceiling stars and cold crystals, hidden light on every route.
Then: only cells inside the hall's own cavity (+2 into floors and walls) change; the window is hollowed and written (only changed
tiles), verbind + vrijpad run on them; checks (walking without jumps from the stair, anchors, light >= 7 on the routes, tile list);
plekken/hal4.json gets the real anchors and areas.
"""
import argparse
import json
import math
import os
import subprocess
import sys
import time

import numpy as np
from scipy import ndimage

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
ROOT = os.path.abspath(os.path.join(VR, "..", ".."))
for _p in (HIER, VR, os.path.join(VR, "zone8", "kit"), os.path.join(VR, "wereld"), os.path.join(VR, "audit")):
    if _p not in sys.path:
        sys.path.insert(0, _p)
import adapter as A  # noqa: E402
import vorm10 as V  # noqa: E402
import hal_4_beeld as HB  # noqa: E402

LAND = "ae8d73721"
TEGELS = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "structure", "vadsrijk", "tegels")
BASIS = os.path.join(VR, "_cache", "hal4_basis")
PLEKKEN = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "vadsrijk", "zone10", "plekken", "hal4.json")
LOG = os.path.join(ROOT, "..", "guhs_vw_tools", "z10hal4")
TX0, TX1, TZ0, TZ1 = 74, 78, -48, -43
X0, Z0, X1, Z1 = TX0 * 64, TZ0 * 64, (TX1 + 1) * 64, (TZ1 + 1) * 64
F = V.FR["vergeten"]
KOP = F.kop
LAAN, ZIJ = 14, 20             # stand heights: the lane and the side floors

M = A.Mix
STEEN4 = M(("deepslate_bricks", 4), ("cracked_deepslate_bricks", 2), ("polished_deepslate", 2), ("deepslate_tiles", 1), seed=12)
ZITTING = M(("polished_deepslate", 3), ("deepslate_tiles", 2), ("deepslate_bricks", 2), ("cracked_deepslate_tiles", 1), seed=13)
MANTEL = M(("polished_tuff", 3), ("tuff_bricks", 2), ("tuff", 1), seed=14)
MANTEL_D = M(("deepslate_tiles", 2), ("cracked_deepslate_tiles", 1), seed=15)
GOUD = M(("gold_block", 4), ("raw_gold_block", 1), seed=16)
LAANSTEEN = M(("polished_deepslate", 3), ("deepslate_tiles", 3), ("cracked_deepslate_tiles", 2), ("deepslate_bricks", 1), seed=17)
ZIJSTEEN = M(("cobbled_deepslate", 3), ("deepslate_tiles", 2), ("cracked_deepslate_tiles", 2), ("tuff", 2), ("polished_deepslate", 1), seed=18)
PAD = M(("polished_deepslate", 3), ("deepslate_bricks", 2), ("cracked_deepslate_bricks", 1), seed=19)
PLINT = M(("polished_deepslate", 4), ("deepslate_tiles", 2), ("cracked_deepslate_tiles", 1), seed=20)
RUINE = M(("deepslate_bricks", 4), ("cracked_deepslate_bricks", 3), ("cobbled_deepslate", 2), ("tuff_bricks", 1), seed=21)
WIT = M(("calcite", 4), ("polished_diorite", 2), seed=22)
WIT_D = M(("diorite", 1), ("polished_andesite", 1), ("calcite", 1), seed=23)
ZUIL = M(("deepslate_bricks", 3), ("polished_deepslate", 2), ("cracked_deepslate_bricks", 1), seed=24)
GLOEI = "minecraft:sea_lantern"
GLAS = "minecraft:light_blue_stained_glass"
VACHT = M(("stone_bricks", 3), ("polished_andesite", 3), ("cracked_stone_bricks", 1), ("andesite", 1), seed=27)
KONINGEN = dict(steen=VACHT, zitting=ZITTING, mantel=M(("deepslate_tiles", 2), ("polished_deepslate", 2), seed=28),
                mantel_d=M(("cracked_deepslate_tiles", 1), ("deepslate_bricks", 1), seed=29), goud=GOUD, zoom="polished_deepslate", snuit="calcite",
                cape=M(("polished_tuff", 3), ("tuff_bricks", 2), seed=30),
                oog="gold_block", pupil="black_concrete", neus="polished_blackstone", oor="polished_blackstone_bricks", snor="calcite",
                juweel=GLOEI)
WIEWIL = dict(steen=M(("calcite", 4), ("polished_diorite", 2), ("smooth_quartz", 1), seed=25), mantel=WIT, mantel_d=WIT_D,
              zoom=M(("polished_tuff", 1), ("tuff_bricks", 1), seed=26), riem=GOUD, goud=GOUD, snuit="smooth_quartz", oog="calcite",
              pupil="polished_blackstone", neus="polished_blackstone", oor="polished_andesite", snor="polished_blackstone")


def log(*a):
    print(time.strftime("%H:%M:%S"), "hal4", *a, flush=True)


def lw(a, b):
    """hall local -> world (x, z) floats."""
    return F.w(a, b)


def cel(a, b):
    x, z = F.w(a, b)
    return math.floor(x), math.floor(z)


def stair(mat, facing, half="bottom"):
    return "%s[facing=%s,half=%s,shape=straight,waterlogged=false]" % (mat, facing, half)


def slab(mat, t="bottom"):
    return "%s[type=%s,waterlogged=false]" % (mat, t)


def wereld_richting(dx, dz):
    """nearest world facing of a direction vector."""
    if abs(dx) >= abs(dz):
        return "east" if dx > 0 else "west"
    return "south" if dz > 0 else "north"


# ===================================================================================================== the window
class Hal:
    def __init__(self):
        self.W = A.Venster(X0, Z0, X1, Z1, 0, 320)
        self.be_oud = {}
        self.laad()
        self.orig = self.W.v.copy()
        W = self.W
        lucht = W.v == 0
        lab, n = ndimage.label(lucht, structure=ndimage.generate_binary_structure(3, 1))
        sx, sz = cel(0, 0)
        self.holte = lab == lab[sx - X0, 40, sz - Z0]
        log("holte %d cellen" % self.holte.sum())
        hy = np.arange(320)[None, :, None]
        any_ = self.holte.any(axis=1)
        self.vl = np.where(any_, np.argmax(self.holte, axis=1), -1)               # stand y of the lowest cavity cell
        self.cl = np.where(any_, 319 - np.argmax(self.holte[:, ::-1, :], axis=1) + 1, -1)   # first solid above the cavity
        xs = np.arange(X0, X1) + .5
        zs = np.arange(Z0, Z1) + .5
        XX, ZZ = np.meshgrid(xs, zs, indexing="ij")
        self.A, self.B = F.l(XX, ZZ)
        self.route = np.zeros(W.s, bool)        # stand cells that must be lit (>= 7) and walkable
        self.ankers = {}
        self.gebieden = []
        self.verboden = np.zeros((W.s[0], W.s[2]), bool)     # columns kept free (ruins, columns stay out)
        del hy

    def laad(self):
        import tegellezer as TL
        import verbind as VB
        os.makedirs(BASIS, exist_ok=True)
        for tx in range(TX0, TX1 + 1):
            for tz in range(TZ0, TZ1 + 1):
                naam = "t_%d_%d.nbt" % (tx, tz)
                p = os.path.join(BASIS, naam)
                if not os.path.exists(p):
                    rel = "src/main/resources/data/guhs/structure/vadsrijk/tegels/" + naam
                    data = subprocess.run(["git", "show", "%s:%s" % (LAND, rel)], cwd=ROOT, capture_output=True, check=True).stdout
                    open(p, "wb").write(data)
                pal, (xs, ys, zs, st) = TL.lees(p)
                ids = np.array([self.W.id(s) for s in pal], np.uint16)
                self.W.v[xs + tx * 64 - X0, ys, zs + tz * 64 - Z0] = ids[st]
                TG = VB._Tegels(BASIS)
                for k, raw in TG.nbt((tx, tz)).items():
                    self.be_oud[(k[0] + tx * 64, k[1], k[2] + tz * 64)] = raw

    # ---- helpers on columns
    def ij(self, x, z):
        return math.floor(x) - X0, math.floor(z) - Z0

    def vloer(self, x, z):
        i, k = self.ij(x, z)
        return int(self.vl[i, k]) if 0 <= i < self.W.s[0] and 0 <= k < self.W.s[2] else -1

    def anker(self, id_, x, y, z, wat=""):
        self.ankers[id_] = (math.floor(x), int(y), math.floor(z), wat)

    def anker_lok(self, id_, a, b, y=None, wat=""):
        x, z = lw(a, b)
        if y is None:
            y = self.vloer(x, z)
        self.anker(id_, x, y, z, wat)

    def kolommen(self, fn):
        """columns (i, k) where fn(A, B) holds."""
        return fn(self.A, self.B)

    def route_kol(self, mask2d, y=None):
        """mark stand cells of these columns as route (at the cavity floor, or at y)."""
        ii, kk = np.nonzero(mask2d)
        if y is None:
            yy = self.vl[ii, kk]
            ok = yy > 0
            self.route[ii[ok], yy[ok], kk[ok]] = True
        else:
            self.route[ii, y, kk] = True

    def vrij(self, mask2d):
        self.verboden |= mask2d


# ===================================================================================================== generic ramps and stairs
def helling(H, mask2d, h2d, mat, vulmat=None, route=True, lucht=3):
    """a walkable surface of half steps: h2d = stand height (float) per column of mask2d. Full block or bottom slab, filled down to
    the cavity floor; `lucht` free cells above."""
    W = H.W
    vulmat = vulmat or mat
    plaat = slab(mat + "_slab")
    ii, kk = np.nonzero(mask2d)
    for i, k in zip(ii, kk):
        h = math.floor(h2d[i, k] * 2 + .5) / 2
        y0 = int(H.vl[i, k]) if H.vl[i, k] > 0 else int(h)
        yt = math.floor(h)
        for y in range(min(y0, yt) - 1, yt):
            W.zet(i + X0, y, k + Z0, vulmat)
        st = yt
        if h - yt > .25:
            W.v[i, yt, k] = W.id(plaat)
            st = yt + 1
        for y in range(st, st + lucht):
            if H.holte[i, y, k] or W.v[i, y, k] == 0:
                W.v[i, y, k] = 0
        if route:
            H.route[i, yt, k] = True


def trap(H, mask2d, stap2d, y_onder, mat, facing, vulmat=None, route=True):
    """stair blocks: stap2d = integer step index per column (0 = lowest); the stair of step i sits at y_onder + i, filled below."""
    W = H.W
    vulmat = vulmat or mat.replace("_stairs", "")
    ii, kk = np.nonzero(mask2d)
    for i, k in zip(ii, kk):
        s = int(stap2d[i, k])
        y = y_onder + s
        y0 = int(H.vl[i, k]) if H.vl[i, k] > 0 else y
        for q in range(min(y0, y) - 1, y):
            W.zet(i + X0, q, k + Z0, vulmat)
        W.zet(i + X0, y, k + Z0, stair(mat, facing))
        for q in range(y + 1, y + 4):
            if H.holte[i, q, k] or W.v[i, q, k] == 0:
                W.v[i, q, k] = 0
        if route:
            H.route[i, y + 1, k] = True


# ===================================================================================================== 1. the lane and the side floors
def laan(H):
    W = H.W
    Aa, Bb = H.A, H.B
    lane = (H.vl == LAAN) & (np.abs(Bb) < 26.5)
    zij = (H.vl >= ZIJ) & (H.vl <= ZIJ + 1) & (np.abs(Bb) >= 25.5) & (np.abs(Bb) < 84)
    ii, kk = np.nonzero(lane)
    xs, zs = ii + X0, kk + Z0
    y = np.full(len(ii), LAAN - 1)
    W.v[ii, y, kk] = LAANSTEEN.ids(W, xs, y, zs)
    a, b = Aa[ii, kk], Bb[ii, kk]
    ab = np.abs(b)
    # the runner in the middle and its borders, a gold thread at |b| 4
    W.v[ii[ab < 3.6], LAAN - 1, kk[ab < 3.6]] = W.id("polished_deepslate")
    rand = (ab >= 3.6) & (ab < 4.6)
    W.v[ii[rand], LAAN - 1, kk[rand]] = W.id("chiseled_deepslate")
    # glowing inlays: a lattice (hex-ish, spacing 6) of glass over sea lanterns, and the two edge lines (|b| 22..23)
    ra, rb = np.round(a / 2.5), np.round(b / 2.5)
    roost = ((ra + rb) % 2 == 0) & (np.abs(a - ra * 2.5) < .55) & (np.abs(b - rb * 2.5) < .55) & (ab > 5) & (ab < 21)
    lijn = (ab >= 21.6) & (ab < 23.4)
    mid = (ab < 1.0) & (np.abs(a - np.round(a / 8) * 8) < .55)
    g = roost | lijn | mid
    W.v[ii[g], LAAN - 1, kk[g]] = W.id(GLAS)
    W.v[ii[g], LAAN - 2, kk[g]] = W.id(GLOEI)
    H.route_kol(lane)
    # the side floors: rough old paving
    ii, kk = np.nonzero(zij)
    yy = H.vl[ii, kk] - 1
    W.v[ii, yy, kk] = ZIJSTEEN.ids(W, ii + X0, yy, kk + Z0)
    # a curb on the lane edge (the 6-high step from lane to side floor gets a cornice)
    ii, kk = np.nonzero((H.vl == ZIJ) & (np.abs(Bb) >= 25.5) & (np.abs(Bb) < 27))
    W.v[ii, ZIJ - 1, kk] = W.id("polished_deepslate")


STAPPEN = (-70.0, -2.0, 125.0)       # statietrappen (side floor 20 <-> lane 14) at these a, both sides (125: behind the First King)


def statietrappen(H):
    for a0 in STAPPEN:
        for s in (-1, 1):
            m = (np.abs(H.A - a0) <= 4.5) & (s * H.B > 13.5) & (s * H.B < 26.5) & (H.vl == LAAN)
            h = np.clip(LAAN + (s * H.B - 13.5) * .5, LAAN, ZIJ)
            helling(H, m, h, "polished_deepslate")
            H.vrij((np.abs(H.A - a0) <= 7) & (s * H.B > 10) & (s * H.B < 40))
            # the landing on the side floor in front of the steps
            H.route_kol((np.abs(H.A - a0) <= 4.5) & (s * H.B >= 26.5) & (s * H.B < 34))


# ===================================================================================================== 2. the six kings
# (a of the king's middle, side, number of the Ikwil, bowl radius); from the entrance (south-east, a < 0) inward: VI, V, IV, III, II, I
PAREN = (-104.0, -38.5, 32.0)
KONING = [(PAREN[0], 1, 6, 21.0), (PAREN[0], -1, 5, 18.0), (PAREN[1], 1, 4, 15.5), (PAREN[1], -1, 3, 13.0),
          (PAREN[2], 1, 2, 11.0), (PAREN[2], -1, 1, 9.0)]
B_KONING = 50.0                  # |b| of the king's frame origin (the seat front); the plinth reaches the lane edge
ROMEINS = {1: "EERSTE", 2: "TWEEDE", 3: "DERDE", 4: "VIERDE", 5: "VIJFDE", 6: "ZESDE"}
OPSCHRIFT = {6: ["KONING IKWIL", "DE ZESDE", "IK WIL ER NOG.", "ER IS NIKS MEER."],
             5: ["KONING IKWIL", "DE VIJFDE", "DE GUHS ZIJN WEG.", "NU HAKKEN WIJ."],
             4: ["KONING IKWIL", "DE VIERDE", "WIJ GROEVEN ONDER", "HET HART."],
             3: ["KONING IKWIL", "DE DERDE", "NOG DIEPER.", ""],
             2: ["KONING IKWIL", "DE TWEEDE", "DE SCHAAL VAN MIJN", "VADER WAS TE KLEIN."],
             1: ["KONING IKWIL", "DE EERSTE", "WIE WIL ER NOG?", "IK DUS."]}
# reliefs on the steles (9 x 6, top row first): what each king did
RELIEF = {
    6: ["#########", "#.......#", ".#.....#.", "..#####..", ".........", "...ooo..."],
    5: ["..x......", ".xxx...x.", "..x...xxx", "..x....x.", ".>>>..>>>", "........."],
    4: [".##...##.", "#..#.#..#", "#...#...#", ".#..|..#.", "..#.|.#..", "....v...."],
    3: ["....|....", "....|....", "....|....", "..\\.|./..", "...\\|/...", "....v...."],
    2: [".........", "#.#..#...#", ".#....###.", ".........", "..o.....o", "........."],
    1: [".........", "..#...#..", "..#####..", "....|....", "...#.#...", "..#...#.."],
}


def koningen(H):
    W = H.W
    uit = []
    for (ac, s, nr, Rb) in KONING:
        bc = s * B_KONING
        kop = KOP - 90 if s > 0 else KOP + 90           # look at the lane
        # ---- the plinth: on the side floor, its front on the lane edge, top at 28 (stand 29)
        B0 = HB.Beeld(W, *lw(ac, bc), kop, 0)
        B0.zet(B0.doos((-38, LAAN, -27), (23.4, 28.9, 27)), PLINT)
        B0.zet(B0.doos((-39, LAAN, -28), (24.4, LAAN + 1.9, 28)), "polished_deepslate")            # base course
        B0.zet(B0.doos((-38.6, 27.6, -27.6), (24.0, 28.9, 27.6)), "polished_deepslate")             # cornice
        for sw in (-1, 1):
            B0.zet(B0.doos((19.5, LAAN, sw * 27 - 2.5), (24.0, 28.9, sw * 27 + 2.5)), "deepslate_tiles")   # corner pilasters
        # the front panel: a band of bowls (one for every king so far, his own in gold)
        for q in range(7):
            w = -21 + q * 7
            mat = GOUD if q == 6 - (nr - 1) else "calcite"
            if q > 6 - (nr - 1) - 1 and q != 6 - (nr - 1):
                continue
            B0.zet(B0.bol((23.6, 22, w), (1.2, 2.4, 2.6), ymax=22.5), mat)
        info = HB.zittende_koning(W, *lw(ac, bc), kop, 29, Rb, KONINGEN, nr, hiel=("r" if nr == 3 else None))
        info.update(ac=ac, s=s, nr=nr, bc=bc, kop=kop, B0=B0)
        uit.append(info)
        # keep the plinth free of ruins etc.
        H.vrij((np.abs(H.A - ac) < 33) & (s * H.B > 20) & (s * H.B < 95))
        # ---- the inscription stele + blue fire in front of the plinth (on the lane)
        stele(H, ac, s, nr, info)
    return uit


def stele(H, ac, s, nr, info):
    """a world-aligned stele on the lane in front of the king: relief (gold/calcite on polished deepslate), the inscription sign,
    and a brazier with soul fire on each side; the koningsvoet anchor stands in front of it."""
    W = H.W
    b_st = s * 23.0
    x, z = lw(ac, b_st)
    face = wereld_richting(-s * F.vx, -s * F.vz)          # the face looks at the lane axis
    dx, dz = {"east": (1, 0), "west": (-1, 0), "south": (0, 1), "north": (0, -1)}[face]
    px, pz = -dz, dx                                     # along the face
    x0, z0 = math.floor(x), math.floor(z)
    # body: 11 wide, 2 thick, 9 high on a base
    for t in range(-5, 6):
        for d in (0, -1):
            cx, cz = x0 + px * t + dx * d, z0 + pz * t + dz * d
            for y in range(LAAN, LAAN + 10):
                W.zet(cx, y, cz, "polished_deepslate" if y < LAAN + 9 else "deepslate_tile_slab[type=bottom,waterlogged=false]")
            if abs(t) == 5:
                for y in range(LAAN, LAAN + 9):
                    W.zet(cx, y, cz, "deepslate_tiles")
    # relief: 9 x 6 at y LAAN+2..+7, 1 proud of the face
    for r, rij in enumerate(RELIEF[nr]):
        for c, ch in enumerate(rij[:9]):
            if ch == ".":
                continue
            t = c - 4
            mat = {"#": "gold_block", "o": "gold_block", "x": "calcite", ">": "calcite", "|": "calcite", "v": "calcite", "\\": "calcite",
                   "/": "calcite"}.get(ch, "calcite")
            W.zet(x0 + px * t, LAAN + 7 - r, z0 + pz * t, mat)
    # the inscription sign (front, at eye height under the relief)
    W.bord(x0 + dx, LAAN + 1, z0 + dz, OPSCHRIFT[nr], hout="dark_oak", muur=face, kleur="white")
    # braziers: soul fire on soul soil in a little bowl of polished blackstone
    for t in (-8, 8):
        bx, bz = x0 + px * t + dx, z0 + pz * t + dz
        for ex in (-1, 0, 1):
            for ez in (-1, 0, 1):
                W.zet(bx + ex, LAAN, bz + ez, "polished_blackstone_slab[type=bottom,waterlogged=false]" if ex or ez else "soul_soil")
        W.zet(bx, LAAN + 1, bz, "soul_fire")
        for ex, ez in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
            W.zet(bx + ex, LAAN + 1, bz + ez, "polished_blackstone_wall")
    H.anker("zone10_koningsvoet_%d" % ({6: 1, 5: 2, 4: 3, 3: 4, 2: 5, 1: 6}[nr]), x0 + dx * 3, LAAN, z0 + dz * 3,
            "voor de sokkel van Koning Ikwil %s" % ROMEINS[nr])
    info["stele"] = (x0, z0, face)


# ===================================================================================================== 3. the heel door: the stair through the throne
def hieldeur(H, kIII):
    """the land's stair reaches the wall at TRAPMUUR (y 31); from there a corridor (3 wide, 3 high, half steps) runs through Ikwil III's
    throne to the cell behind the door box (zone10_hiel +-1, y 29..31), the box itself is free air (Z10Barrieres shuts it per player),
    out through the outer side of his right paw onto the plinth; a stair goes down to the side floor (20)."""
    W = H.W
    hx, hy, hz = V.VOET["x"], V.VOET["y"], V.VOET["z"]
    tx, ty, tz = V.TRAPMUUR["x"], V.TRAPMUUR["y"], V.TRAPMUUR["z"]
    # which z-side of the box is outside (toward +a = the king's outer side)?
    uit_z = -1 if F.uz < 0 else 1
    P1 = (hx + .5, hz + .5 - uit_z * 3.5)          # just inside, behind the box
    pts = [(tx + .5, tz + .5, ty), (P1[0], P1[1], hy)]
    # a sleeve of throne stone round the corridor (so it is closed even where the throne is thin), then carve
    L = math.hypot(pts[1][0] - pts[0][0], pts[1][1] - pts[0][1])
    n = int(L * 2) + 1
    for q in range(n + 1):
        t = q / n
        if t * L < 6:                     # (the land's stair tunnel stays as it is up to the wall)
            continue
        x = pts[0][0] + (pts[1][0] - pts[0][0]) * t
        z = pts[0][1] + (pts[1][1] - pts[0][1]) * t
        for ex in range(-4, 5):
            for ez in range(-4, 5):
                if ex * ex + ez * ez <= 16:
                    for y in range(hy - 2, hy + 6):
                        W.zet(math.floor(x + ex), y, math.floor(z + ez), ZITTING, keep=True)
    corr = []
    for q in range(n + 1):
        t = q / n
        x = pts[0][0] + (pts[1][0] - pts[0][0]) * t
        z = pts[0][1] + (pts[1][1] - pts[0][1]) * t
        yf = ty + (hy - ty) * t
        for ex in (-1, 0, 1):
            for ez in (-1, 0, 1):
                corr.append((math.floor(x + ex * .75), math.floor(z + ez * .75), yf))
    seen = {}
    for (cx, cz, yf) in corr:
        h = math.floor(yf * 2 + .5) / 2
        if (cx, cz) not in seen or h < seen[(cx, cz)]:
            seen[(cx, cz)] = h
    for (cx, cz), h in seen.items():
        yt = math.floor(h)
        W.zet(cx, yt - 1, cz, "deepslate_tiles")
        if h - yt > .25:
            W.zet(cx, yt, cz, "deepslate_tile_slab[type=bottom,waterlogged=false]")
            for y in range(yt + 1, yt + 4):
                W.zet(cx, y, cz, None)
        else:
            for y in range(yt, yt + 3):
                W.zet(cx, y, cz, None)
        W.zet(cx, yt + 3 + (1 if h - yt > .25 else 0), cz, "deepslate_tiles")
        H.route[cx - X0, yt, cz - Z0] = True
    # the door box and the way out through the paw: 3 wide, 3 high, floor 28
    for ex in (-1, 0, 1):
        for ez in range(-5, 6):
            z = hz + ez
            dzz = ez * uit_z
            if dzz < -4:
                continue
            for y in range(hy, hy + 3):
                W.zet(hx + ex, y, z, None)
            W.zet(hx + ex, hy - 1, z, "polished_deepslate")
            H.route[hx + ex - X0, hy, z - Z0] = True
    # a door frame: gold lintel and jambs (the door itself is drawn per player)
    zo = hz + uit_z * 2
    for ex in (-2, 2):
        for y in range(hy, hy + 4):
            W.zet(hx + ex, y, zo, "chiseled_deepslate")
    for ex in range(-2, 3):
        W.zet(hx + ex, hy + 3, zo, "gold_block")
    # light in the corridor (hidden) and at the door
    for q in range(0, n + 1, 14):
        t = q / n
        x = pts[0][0] + (pts[1][0] - pts[0][0]) * t
        z = pts[0][1] + (pts[1][1] - pts[0][1]) * t
        yf = math.floor(ty + (hy - ty) * t + .5)
        W.zet(math.floor(x), yf + 2, math.floor(z), "light[level=11,waterlogged=false]")
    H.anker("zone10_trap_onder", P1[0], hy, P1[1], "onderaan de trap, voor het deurtje in de hiel (binnenkant)")
    H.anker("zone10_hiel", hx, hy, hz, "het deurtje in de hiel van Koning Ikwil III (de doos van Z10Barrieres)")
    H.hiel_uit = (hx, hy, hz + uit_z * 4)
    # the stair down from the plinth top (stand 29) to the side floor (stand 20), along +a from the plinth's outer edge
    ac, s = kIII["ac"], kIII["s"]
    a_rand = ac + 27.6
    m = (H.A > a_rand - .5) & (H.A < a_rand + 9.5) & (s * H.B > 36) & (s * H.B < 44)
    stap = np.clip(np.floor(a_rand + 9.5 - H.A), 0, 8).astype(int)     # 0 at the far end (low), 8 at the plinth
    trap(H, m, stap, ZIJ, "polished_deepslate_stairs", wereld_richting(-F.ux, -F.uz))
    H.vrij((H.A > a_rand - 2) & (H.A < a_rand + 14) & (s * H.B > 30) & (s * H.B < 50))
    # route on the plinth top from the door to the stair: kept free (3 high) beside the paw
    m = (H.A > -19.5) & (H.A < a_rand + .5) & (s * H.B > 35) & (s * H.B < 48)
    ii, kk = np.nonzero(m)
    for i, k in zip(ii, kk):
        W.zet(i + X0, 28, k + Z0, "polished_deepslate")
        for y in range(29, 32):
            W.v[i, y, k] = 0
    H.route_kol(m, 29)


# ===================================================================================================== 4. the First King
A_EK = 90.0          # the First King's middle (a); his plinth r 28, top at 21 (stand 22)
R_PLINT = 31.0


def eerste_koning(H):
    W = H.W
    x, z = lw(A_EK, 0)
    kop = KOP + 180                                     # he looks down the lane (toward the entrance)
    # ---- the bowl's rim: 4 under the lowest ceiling over the bowl
    bu = 2.5
    bx, bz = HB.Beeld(W, x, z, kop, 0).w(bu, 0)
    d = np.hypot(np.arange(X0, X1)[:, None] + .5 - bx, np.arange(Z0, Z1)[None, :] + .5 - bz)
    under = d < 27
    rand_y = int(np.min(H.cl[under])) - 4
    log("Eerste Koning: rand van de schaal op y", rand_y)
    # ---- plinth: round, base course, a grand stair to the lane, the store room inside, gate 3 behind
    P = HB.Beeld(W, x, z, kop, 0)
    P.zet(P.kolom(0, 0, LAAN, 21.9, lambda Y: R_PLINT, plooi=None), PLINT)
    P.zet(P.kolom(0, 0, LAAN, LAAN + 1.9, lambda Y: R_PLINT + 1.2), "polished_deepslate")
    P.zet(P.kolom(0, 0, 20.6, 21.9, lambda Y: R_PLINT + .8), "polished_deepslate")
    P.zet(P.kolom(0, 0, 21.6, 22.9, lambda Y: R_PLINT + .2, hol=1.0), "deepslate_brick_wall")         # a low balustrade
    for i in range(16):                                                                                 # gold bowls in the frieze
        th = i / 16 * 2 * math.pi
        P.zet(P.bol((R_PLINT * math.cos(th), 18, R_PLINT * math.sin(th)), (1.6, 1.4, 1.6), ymax=18.5), GOUD)
    # the stair to the lane (front = +u), 8 stairs, 9 wide; the balustrade opens there
    st = (H.A > A_EK - R_PLINT - 9.5) & (H.A < A_EK - R_PLINT + 3) & (np.abs(H.B) < 5.5)
    stap = np.clip(np.floor(H.A - (A_EK - R_PLINT - 9.5)), 0, 7).astype(int)
    P.zet(P.doos((R_PLINT - 3, 21.6, -5.5), (R_PLINT + 2, 23, 5.5)), None)
    trap(H, st, stap, LAAN, "polished_deepslate_stairs", wereld_richting(F.ux, F.uz))
    H.vrij((np.hypot(H.A - A_EK, H.B) < R_PLINT + 14))
    # ---- the statue
    info = HB.staande_koning(W, x, z, kop, 22, rand_y, WIEWIL)
    B = info["B"]
    # the letters on the inner rim: (half-chiselled IK) WIE WIL ER NOG
    letters_schaal(H, B, info)
    # ---- the mantelpad (outside, half steps) and the spiral stair in the right sleeve
    mantelpad(H, B, info)
    # ---- the store room in the plinth and the third old gate (behind him, +a)
    voorraadkamer(H, B)
    # ---- Het Koningsvuur in front of the stair, the wachter's spot
    vx, vz = lw(A_EK - R_PLINT - 20, 0)
    W.zet(vx, LAAN, vz, "soul_campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]")
    for th in range(0, 360, 45):
        if th in (0, 180):
            continue
        r = 4.2
        cx, cz = math.floor(vx + r * math.cos(math.radians(th))), math.floor(vz + r * math.sin(math.radians(th)))
        W.zet(cx, LAAN, cz, "polished_deepslate_slab[type=bottom,waterlogged=false]")
    H.anker("zone10_kampvuur_koningsvuur", vx, LAAN, vz, "het Koningsvuur (blauw kampvuur aan de voet van de Eerste Koning)")
    H.anker_lok("zone10_eerste_koning", A_EK - R_PLINT - 12, 0, LAAN, "aan de voet van de Eerste Koning, op de laan")
    H.anker_lok("zone10_nogsteeds", A_EK - R_PLINT - 13, 8, LAAN, "Wachter Nogsteeds, voor de Eerste Koning")
    H.anker_lok("zone10_wachtpost", A_EK - R_PLINT - 14, 9, LAAN, "de wachtpost van Nogsteeds")
    H.anker_lok("zone10_vaandel", A_EK - R_PLINT - 4, -9, LAAN, "het oude vaandel naast de trap")
    return info


def letters_schaal(H, B, info):
    W = H.W
    bu, vloer, Rb = info["schaal"]
    top = info["top"]
    tekst = "IK WIE WIL ER NOG"
    pix, breed = HB.tekst_pixels(tekst)
    r = Rb - 2.3
    omtrek = 2 * math.pi * r
    hoek0 = math.pi            # the letters start at the back of the bowl (seen from the front edge where you climb in)
    for (c, rij) in pix:
        if c < 11 and (c >= 6 and (rij + c) % 2):       # the K is only half chiselled
            continue
        ang = hoek0 + (c - breed / 2) / omtrek * 2 * math.pi
        u, w = bu + r * math.cos(ang), r * math.sin(ang)
        for dr in (0, .7):
            uu, ww = bu + (r + dr) * math.cos(ang), (r + dr) * math.sin(ang)
            x, y, z = B.wy(uu, top - 1.5 - rij, ww)
            W.zet(x, y, z, "polished_blackstone" if c >= 11 else "cracked_deepslate_tiles")


def mantelpad(H, B, info):
    """outside: a 3-wide path of half steps winding up the robe from the plinth top (front) to the right shoulder, rest landings
    every ~20 up, a low balustrade; then a door into the right sleeve and a spiral stair inside it up to the bowl."""
    W = H.W
    robe_r, Y = info["robe_r"], info["Y"]
    su, sw = info["sleeve"][-1]                   # the right sleeve axis (local u, w)
    bu, bodem, Rb = info["schaal"]
    y_eind = math.floor(B.y0 + Y(104)) - B.y0      # the door into the sleeve (local; a whole stand height)
    # the body's radius per (angle, height): robe (with its folds), belt, torso; the arms are left out (the path stays under them)
    def lijf(th, yy):
        r = 0.0
        if yy <= Y(72):
            r = float(robe_r(yy)) * 1.09 + (1.2 if yy < Y(5) else 0)
        f = 1 - ((yy - Y(86)) / Y(30)) ** 2
        if f > 0:
            r = max(r, math.sqrt(f) / math.sqrt((math.cos(th) / 14) ** 2 + (math.sin(th) / 18.5) ** 2))
        if Y(64) <= yy <= Y(72):
            r = max(r, 17.6 / math.sqrt((math.cos(th) / .82) ** 2 + math.sin(th) ** 2))
        return r
    # the path ends at the back of the right sleeve (its door), 9.5 from the sleeve's axis
    eind_u, eind_w = su - 9.5, sw
    th_eind = math.atan2(eind_w, eind_u) % (2 * math.pi)
    r_eind = math.hypot(eind_u, eind_w)

    def rad(th, yy):
        r = lijf(th, yy) + 2.6
        t = (th - (th1 - 1.0)) / 1.0
        if t > 0:
            t = min(1.0, t)
            t = t * t * (3 - 2 * t)
            r = r * (1 - t) + r_eind * t
        return r
    # the path's centre line: angle th (0 = front, + = toward the king's left), radius = surface + 2.6
    th0 = math.radians(18)
    th1 = th_eind + 4 * math.pi
    pts = []
    n = 3000
    rust = []
    L = 0.0
    for q in range(n):
        th = th0 + (th1 - th0) * q / n
        L += (th1 - th0) / n * rad(th, y_eind * q / n)
    n_rust = int(y_eind // 20)
    helling_ = y_eind / max(1.0, L - 7 * n_rust)
    log("mantelpad: lengte %.0f, helling %.2f, %d rustplaatsen" % (L, helling_, n_rust))
    if helling_ > .45:
        log("  LET OP: mantelpad te steil")
    yy, volgende, rustend = 0.0, 20.0, 0.0
    for q in range(n + 1):
        th = th0 + (th1 - th0) * q / n
        r = rad(th, yy)
        ds = (th1 - th0) / n * r
        pts.append((r * math.cos(th), yy, r * math.sin(th), th))
        if rustend > 0:
            rustend -= ds
        elif yy >= volgende and volgende < y_eind - 6:
            rustend = 7.0
            rust.append((r * math.cos(th), yy, r * math.sin(th)))
            volgende += 20
        else:
            yy = min(y_eind, yy + ds * helling_)
    # stamp the path: per world column the nearest centre-line point decides the height
    best = {}
    for (u, yy, w, th) in pts:
        for du in np.arange(-2.0, 2.1, .5):
            for dw in np.arange(-2.0, 2.1, .5):
                if du * du + dw * dw > 2.2 ** 2:
                    continue
                x, z = B.w(u + du, w + dw)
                c = (math.floor(x), math.floor(z))
                d = du * du + dw * dw
                if c not in best or d < best[c][0]:
                    best[c] = (d, yy, th)
    y0 = B.y0
    for (cx, cz), (d, yy, th) in best.items():
        h = math.floor((y0 + yy) * 2 + .5) / 2
        yt = math.floor(h)
        for y in range(yt - 2, yt):
            W.zet(cx, y, cz, "polished_diorite" if y < yt - 1 else "calcite")
        if h - yt > .25:
            W.zet(cx, yt, cz, "polished_diorite_slab[type=bottom,waterlogged=false]")
        for y in range(yt + (1 if h - yt > .25 else 0), yt + 4):
            W.zet(cx, y, cz, None)
        H.route[cx - X0, yt, cz - Z0] = True
        # a corbel: inward to the body at the two layers under the path
        u, w = B.l(cx + .5, cz + .5)
        r = math.hypot(u, w)
        for q in range(1, 9):
            uu, ww = u / r * (r - q), w / r * (r - q)
            x, z = B.w(uu, ww)
            klaar = True
            for y in (yt - 1, yt - 2, yt - 3):
                if W.leeg(x, y, z):
                    W.zet(x, y, z, "polished_diorite")
                    klaar = False
            if klaar:
                break
    # balustrade on the outer edge (a wall ring just outside the path), lanterns on it now and then
    k = 0
    for (u, yy, w, th) in pts[::3]:
        r = math.hypot(u, w)
        uu, ww = u / r * (r + 2.6), w / r * (r + 2.6)
        x, z = B.w(uu, ww)
        c = (math.floor(x), math.floor(z))
        if c in best:
            continue
        yt = math.floor(y0 + yy + .25)
        W.zet(c[0], yt - 1, c[1], "calcite")
        W.zet(c[0], yt, c[1], "diorite_wall")
        k += 1
        if k % 34 == 0:
            W.zet(c[0], yt + 1, c[1], "soul_lantern[hanging=false,waterlogged=false]")
    # the door into the right sleeve and the spiral stair inside (axis su, sw; annulus r 2..6)
    sx, sz = B.w(su, sw)
    ye = math.floor(y0 + y_eind)
    eu, _, ew, _ = pts[-1]
    y_top = math.floor(y0 + bodem)             # stand height on the bowl's floor
    stijg = y_top - ye
    per_toer = 14.0
    toeren = stijg / per_toer
    hk0 = math.atan2(ew - sw, eu - su)          # start where the walk comes in
    xs_ = np.arange(math.floor(sx) - 9, math.floor(sx) + 10)
    zs_ = np.arange(math.floor(sz) - 9, math.floor(sz) + 10)
    for cx in xs_:
        for cz in zs_:
            u, w = B.l(cx + .5, cz + .5)
            r = math.hypot(u - su, w - sw)
            if r > 7.6:
                continue
            ang = (math.atan2(w - sw, u - su) - hk0) % (2 * math.pi)
            # the sleeve wall stays, inside it is hollow from the door up to the bowl floor
            for y in range(ye, y_top + 3):
                if r <= 6.8:
                    W.zet(cx, y, cz, None)
            if r < 2.0:
                for y in range(ye - 1, y_top):
                    W.zet(cx, y, cz, "polished_diorite")
                continue
            if r > 6.8:
                for y in range(ye - 1, y_top):
                    if W.leeg(cx, y, cz):
                        W.zet(cx, y, cz, "calcite")
                continue
            for t in range(int(toeren) + 2):
                hh = ye + (ang / (2 * math.pi) + t) * per_toer
                if hh > y_top + .01:
                    hh = None if (ang / (2 * math.pi) + t) * per_toer > stijg + per_toer * .5 else y_top
                if hh is None:
                    continue
                h = math.floor(hh * 2 + .5) / 2
                yt = math.floor(h)
                W.zet(cx, yt - 1, cz, "polished_diorite")
                if h - yt > .25:
                    W.zet(cx, yt, cz, "polished_diorite_slab[type=bottom,waterlogged=false]")
                H.route[cx - X0, yt, cz - Z0] = True
    # a short level walk from the path's end into the sleeve (the door through the sleeve's wall)
    for q in range(0, 21):
        t = q / 20
        u, w = eu + (su - eu) * t, ew + (sw - ew) * t
        if math.hypot(u - su, w - sw) < 6.3:
            break
        for du in (-1.2, 0, 1.2):
            for dw in (-1.2, 0, 1.2):
                x, z = B.w(u + du, w + dw)
                W.zet(x, ye - 1, z, "calcite")
                for y in range(ye, ye + 3):
                    W.zet(x, y, z, None)
                H.route[math.floor(x) - X0, ye, math.floor(z) - Z0] = True
    # light inside the sleeve
    for q in range(int(stijg // 7) + 1):
        y = ye + 2 + q * 7
        ang = hk0 + q * 1.3
        W.zet(math.floor(sx + 4.6 * math.cos(ang)), y + 2, math.floor(sz + 4.6 * math.sin(ang)), "light[level=12,waterlogged=false]")
    # the opening from the sleeve's top into the bowl: carve through the bowl's wall above the sleeve, 3 x 3
    ru, rw_ = bu - su, 0 - sw
    rl = math.hypot(ru, rw_)
    ru, rw_ = ru / rl, rw_ / rl
    for d in np.arange(0, 13.5, .5):
        for q in (-1.3, -.6, 0, .6, 1.3):
            u, w = su + ru * d - rw_ * q, sw + rw_ * d + ru * q
            x, z = B.w(u, w)
            for y in range(y_top, y_top + 3):
                W.zet(x, y, z, None)
            if W.leeg(x, y_top - 1, z):
                W.zet(x, y_top - 1, z, "gold_block")
            H.route[math.floor(x) - X0, y_top, math.floor(z) - Z0] = True
    # the bowl floor is a route; the uitkijk and steentje 12 in it
    bx, bz = B.w(bu, 0)
    sx2, sz2 = B.w(bu - 8, 5)
    H.anker("zone10_steentje_12", sx2, y_top, sz2, "steentje 12: in de schaal van Koning Wiewil")
    d = np.hypot(np.arange(X0, X1)[:, None] + .5 - bx, np.arange(Z0, Z1)[None, :] + .5 - bz) < Rb - 3
    H.route_kol(d, y_top)
    # the lookout: a ledge inside the front of the bowl, one below the rim (you look over it down the lane), half steps up to it
    rand = math.floor(y0 + info["top"])                 # the rim's top block
    y_rand = rand                                       # stand on the ledge = the rim's height - 0 (rim wall 1 above the floor)
    for cx in range(math.floor(bx) - 26, math.floor(bx) + 27):
        for cz in range(math.floor(bz) - 26, math.floor(bz) + 27):
            u, w = B.l(cx + .5, cz + .5)
            ur, r = u - bu, math.hypot(u - bu, w)
            if r < Rb - 1.9 and ur > 15.5:
                for y in range(y_top - 1, y_rand):
                    W.zet(cx, y, cz, "gold_block")
                for y in range(y_rand, y_rand + 3):
                    W.zet(cx, y, cz, None)
                H.route[cx - X0, y_rand, cz - Z0] = True
            elif abs(w) < 2.6 and -1.5 < ur <= 15.5:
                h = y_top + (ur + 1.5) * (y_rand - y_top) / 17.0
                h = math.floor(h * 2 + .5) / 2
                yt = math.floor(h)
                for y in range(y_top - 1, yt):
                    W.zet(cx, y, cz, "gold_block")
                if h - yt > .25:
                    W.zet(cx, yt, cz, "smooth_quartz_slab[type=bottom,waterlogged=false]")
                H.route[cx - X0, yt, cz - Z0] = True
    # a little pulpit through the front of the rim (iron bars, you see through them): from there you look down the lane
    for cx in range(math.floor(bx) - 34, math.floor(bx) + 35):
        for cz in range(math.floor(bz) - 34, math.floor(bz) + 35):
            u, w = B.l(cx + .5, cz + .5)
            ur, r = u - bu, math.hypot(u - bu, w)
            if ur < 20 or abs(w) > 5.6 or r > 30.6:
                continue
            binnen = abs(w) <= 4.4 and r <= 29.4
            if binnen:
                W.zet(cx, y_rand - 1, cz, "gold_block")
                W.zet(cx, y_rand - 2, cz, "gold_block")
                for y in range(y_rand, y_rand + 4):
                    W.zet(cx, y, cz, None)
                H.route[cx - X0, y_rand, cz - Z0] = True
            elif r > 23.0:
                W.zet(cx, y_rand - 1, cz, "gold_block")
                W.zet(cx, y_rand, cz, "iron_bars")
                for y in range(y_rand + 1, y_rand + 3):
                    W.zet(cx, y, cz, None)
    lx, lz = B.w(bu + 26, 0)
    H.anker("zone10_schaal", lx, y_rand, lz, "op de rand in de schaal van de Eerste Koning (uitkijkpunt over de laan)")
    for (u, w) in ((bu + 10, 10), (bu - 10, -10), (bu + 10, -10), (bu - 10, 10)):
        x, z = B.w(u, w)
        W.zet(x, y_top + 2, z, "light[level=10,waterlogged=false]")
    for i, (u, yy, w) in enumerate(rust):
        x, z = B.w(u, w)
        W.zet(x, math.floor(y0 + yy) + 2, z, "light[level=12,waterlogged=false]")


def voorraadkamer(H, B):
    """De Koninklijke Voorraadkamer: a room in the plinth (y 14..18), reached through the third old gate at the back (+a)."""
    W = H.W
    cx, cz = lw(A_EK + 12, 0)
    cx, cz = math.floor(cx), math.floor(cz)
    # a world-aligned room 13 x 11 inside the round plinth
    x1, x2, z1, z2 = cx - 6, cx + 6, cz - 5, cz + 5
    for x in range(x1 - 1, x2 + 2):
        for z in range(z1 - 1, z2 + 2):
            W.zet(x, LAAN - 1, z, "polished_deepslate" if (x + z) % 2 else "deepslate_tiles")
            for y in range(LAAN, LAAN + 6):
                rand = x in (x1 - 1, x2 + 1) or z in (z1 - 1, z2 + 1)
                W.zet(x, y, z, "deepslate_bricks" if rand else (None if y < LAAN + 5 else "polished_deepslate"))
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            H.route[x - X0, LAAN, z - Z0] = True
    # the passage from the room to the gate (toward +a), 3 wide, 4 high
    ga, gb = A_EK + R_PLINT + 1.5, 0.0
    gx, gz = lw(ga, gb)
    door_dir = wereld_richting(F.ux, F.uz)
    dx, dz = {"east": (1, 0), "west": (-1, 0), "south": (0, 1), "north": (0, -1)}[door_dir]
    px, pz = -dz, dx
    # walk from the room's edge toward the gate
    sx_, sz_ = cx, cz
    for q in range(0, 40):
        x, z = sx_ + dx * q, sz_ + dz * q
        a_, _ = F.l(x + .5, z + .5)
        if a_ > A_EK + R_PLINT + 1.2:
            break
        for t in (-1, 0, 1):
            for y in range(LAAN, LAAN + 4):
                W.zet(x + px * t, y, z + pz * t, None)
            W.zet(x + px * t, LAAN - 1, z + pz * t, "polished_deepslate")
            H.route[x + px * t - X0, LAAN, z + pz * t - Z0] = True
        for t in (-2, 2):
            for y in range(LAAN, LAAN + 4):
                W.zet(x + px * t, y, z + pz * t, "deepslate_bricks", keep=True)
        last = (x, z)
    # the gate: a frame of chiselled stone, a lintel, and a stone Mika head above it
    gx, gz = last
    for t in (-2, 2):
        for y in range(LAAN, LAAN + 5):
            W.zet(gx + px * t, y, gz + pz * t, "chiseled_deepslate")
    for t in range(-2, 3):
        W.zet(gx + px * t, LAAN + 4, gz + pz * t, "polished_deepslate")
        W.zet(gx + px * t, LAAN + 5, gz + pz * t, "deepslate_tiles")
    mika_kop(W, gx + dx, LAAN + 6, gz + dz, dx, dz, "polished_deepslate", "deepslate_tiles")
    H.anker("zone10_oude_poort_3", gx + dx * 2, LAAN, gz + dz * 2, "de derde oude poort (achter de Eerste Koning, naar de voorraadkamer)")
    H.anker("zone10_poortbeeld_3", gx + dx * 2 + px * 3, LAAN, gz + dz * 2 + pz * 3, "poortwachtersbeeld 3 (voor de poort)")
    # inside: empty shelves, empty chests with labels, a vitrine, one note
    for x in range(x1, x2 + 1):
        for z in (z1, z2):
            if abs(x - cx) <= 1:
                continue
            for y in (LAAN + 1, LAAN + 3):
                W.zet(x, y, z, "spruce_slab[type=top,waterlogged=false]")
    for i, (x, lab) in enumerate(((x1 + 1, ["GOUD"]), (x1 + 4, ["MEER", "GOUD"]), (x1 + 7, ["NOG"]))):
        W.zet(x, LAAN, z1 + 2, "barrel[facing=up,open=true]")
        W.zet(x, LAAN, z1 + 3, None)
        W.bord(x, LAAN + 1, z1 + 2, lab, hout="spruce", rot=0)
    # the vitrine (the treasure chest appears at the anchor in front of it)
    vx, vz = x2 - 2, cz
    W.zet(vx, LAAN, vz, "polished_deepslate")
    W.zet(vx, LAAN + 1, vz, "gold_block")
    for ex, ez in ((-1, 0), (1, 0), (0, -1), (0, 1), (-1, -1), (1, -1), (-1, 1), (1, 1)):
        W.zet(vx + ex, LAAN, vz + ez, "polished_deepslate")
        W.zet(vx + ex, LAAN + 1, vz + ez, "light_blue_stained_glass_pane")
        W.zet(vx + ex, LAAN + 2, vz + ez, "light_blue_stained_glass_pane")
    W.zet(vx, LAAN + 2, vz, "light_blue_stained_glass")
    H.anker("zone10_schat_voorraadkamer", vx - 3, LAAN, vz, "de schat: voor de vitrine in de Koninklijke Voorraadkamer")
    H.anker("zone10_voorraadkamer", cx, LAAN, cz, "De Koninklijke Voorraadkamer (in de sokkel van de Eerste Koning)")
    W.bord(cx - 3, LAAN, cz + 2, ["INVENTARIS: NIKS.", "GET. IKWIL VI", "plus een kruimel.", "Weg."], hout="pale_oak", rot=8)
    for (x, z) in ((cx - 4, cz), (cx + 2, cz)):
        W.zet(x, LAAN + 3, z, "light[level=11,waterlogged=false]")


def mika_kop(W, x, y, z, dx, dz, mat, oor):
    """a small stone cat head (5 wide, 4 high, ears) on a wall, looking along (dx, dz)."""
    px, pz = -dz, dx
    for t in range(-2, 3):
        for q in range(0, 4):
            for d in (0, -1):
                W.zet(x + px * t + dx * d, y + q, z + pz * t + dz * d, mat)
    for t in (-2, 2):
        W.zet(x + px * t, y + 4, z + pz * t, oor)
        W.zet(x + px * t, y + 5, z + pz * t, oor)
    for t in (-1, 1):
        W.zet(x + px * t + dx, y + 2, z + pz * t + dz, "gold_block")
    W.zet(x + dx, y + 1, z + dz, "polished_blackstone")


# ===================================================================================================== 5. Het Keukentje, the empty seventh plinth, the guard house, Stoffer's dig
def keukentje(H):
    """the ruin of the royal kitchen behind the First King: a small, poignant room (world-aligned)."""
    W = H.W
    cx, cz = lw(147, 0)
    cx, cz = math.floor(cx), math.floor(cz)
    x1, x2, z1, z2 = cx - 8, cx + 8, cz - 6, cz + 6
    rng = np.random.default_rng(41)
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            y0 = H.vloer(x, z)
            if y0 < 0:
                continue
            rand = x in (x1, x2) or z in (z1, z2)
            if rand:
                h = 7 - int(rng.integers(0, 4)) if not ((x + z) % 7 == 0) else 2
                for y in range(LAAN, LAAN + h):
                    W.zet(x, y, z, M(("mud_bricks", 3), ("packed_mud", 1), ("bricks", 1), seed=42))
            else:
                W.zet(x, LAAN - 1, z, "terracotta" if (x + z) % 2 else "packed_mud")
                H.route[x - X0, LAAN, z - Z0] = True
    # the doorway toward the First King (-a side) and a broken corner
    d = wereld_richting(-F.ux, -F.uz)
    dx, dz = {"east": (1, 0), "west": (-1, 0), "south": (0, 1), "north": (0, -1)}[d]
    if dx:
        wx = x2 if dx > 0 else x1
        for z in range(cz - 1, cz + 2):
            for y in range(LAAN, LAAN + 4):
                W.zet(wx, y, z, None)
            W.zet(wx, LAAN - 1, z, "packed_mud")
            H.route[wx - X0, LAAN, z - Z0] = True
        muur_x = x1 if dx > 0 else x2           # the back wall (opposite the door): the drawing
        tek = ("x", muur_x + (1 if dx > 0 else -1), cz)
    else:
        wz = z2 if dz > 0 else z1
        for x in range(cx - 1, cx + 2):
            for y in range(LAAN, LAAN + 4):
                W.zet(x, y, wz, None)
            W.zet(x, LAAN - 1, wz, "packed_mud")
            H.route[x - X0, LAAN, wz - Z0] = True
        muur_z = z1 if dz > 0 else z2
        tek = ("z", cx, muur_z + (1 if dz > 0 else -1))
    # hearth with a cold cauldron and soot (no campfire: every campfire in the Vadsrijk is a checkpoint)
    hx, hz = x1 + 2, z1 + 1
    for ex in range(0, 4):
        W.zet(hx + ex, LAAN, hz, "bricks")
        W.zet(hx + ex, LAAN + 3, hz, "brick_slab[type=bottom,waterlogged=false]")
    W.zet(hx + 1, LAAN, hz + 1, "coal_block")
    W.zet(hx + 2, LAAN, hz + 1, "cauldron")
    # the long table of the cooks with empty bowls (pots), benches
    for x in range(cx - 3, cx + 4):
        W.zet(x, LAAN, cz + 2, "spruce_fence")
    for x in range(cx - 3, cx + 4):
        W.zet(x, LAAN, cz + 2, "spruce_slab[type=top,waterlogged=false]")
    for x in (cx - 2, cx, cx + 2):
        W.zet(x, LAAN + 1, cz + 2, "flower_pot")
    # shelves with empty jars along the wall
    for x in range(x1 + 2, x2 - 1):
        W.zet(x, LAAN + 2, z2 - 1, "spruce_trapdoor[facing=north,half=top,open=false,powered=false,waterlogged=false]")
        if x % 3 == 0:
            W.zet(x, LAAN + 3, z2 - 1, "decorated_pot[cracked=false,facing=north,waterlogged=false]")
    # the kitten's corner: a little worn blanket and a tiny empty bowl
    kx, kz = x2 - 2, z1 + 2
    W.zet(kx, LAAN, kz, "gray_carpet")
    W.zet(kx - 1, LAAN, kz, "gray_carpet")
    W.zet(kx, LAAN, kz + 1, "flower_pot")
    # the charcoal drawing at knee height on the back wall: a kitten with a crown sliding over its ears (white plaster, black lines)
    TEK = ["..y.y.y...",
           "..yyyyy...",
           ".b.....b..",
           ".bb...bb..",
           ".b.b.b.b..",
           ".b.....b..",
           "..b...b...",
           "...bbb...."]
    for r, rij in enumerate(TEK):
        for c, ch in enumerate(rij):
            y = LAAN + 1 + (len(TEK) - 1 - r)
            if tek[0] == "x":
                x, z = tek[1] - (1 if dx > 0 else -1), tek[2] - 5 + c
            else:
                x, z = tek[1] - 5 + c, tek[2] - (1 if dz > 0 else -1)
            W.zet(x, y, z, {"b": "black_concrete", "y": "yellow_terracotta"}.get(ch, "white_terracotta"))
    if tek[0] == "x":
        sx, sz = tek[1], tek[2]
    else:
        sx, sz = tek[1], tek[2]
    H.anker("zone10_krijtje", sx, LAAN, sz, "de houtskooltekening op de keukenmuur (kniehoogte)")
    H.anker("zone10_steentje_11", sx + (0 if tek[0] == "z" else 0), LAAN, sz + (1 if tek[0] == "x" else 0),
            "steentje 11: in het Keukentje, onder de tekening")
    H.anker("zone10_keukentje", cx, LAAN, cz, "Het Keukentje (ruine van de koninklijke keuken)")
    H.anker("zone10_tablet_6", x2 - 2, LAAN, z2 - 2, "tablet 6 (in het Keukentje)")
    W.zet(cx, LAAN + 4, cz, "light[level=9,waterlogged=false]")
    W.zet(cx - 5, LAAN + 3, cz - 3, "light[level=8,waterlogged=false]")
    H.vrij((H.A > 130) & (H.A < 170) & (np.abs(H.B) < 22))
    H.gebieden.append(dict(id="zone10_keukentje", vorm="rond", cx=cx, cz=cz, straal=14, minY=8, maxY=40, soort="rust", lv=[88, 88], hal=4,
                           biome="holleberg"))


def lege_sokkel(H):
    W = H.W
    a0 = -150.0
    x, z = lw(a0, 0)
    kop = KOP                                         # it would have looked up the lane
    B0 = HB.Beeld(W, x, z, kop, 0)
    B0.zet(B0.doos((-22, LAAN, -24), (14.4, 28.9, 24)), PLINT)
    B0.zet(B0.doos((-23, LAAN, -25), (15.4, LAAN + 1.9, 25)), "polished_deepslate")
    B0.zet(B0.doos((-22.6, 27.6, -24.6), (15.0, 28.9, 24.6)), "polished_deepslate")
    # the stone cushion with tassels and the little crown dent (five points)
    B0.zet(B0.bol((-4, 29, 0), (8, 3.4, 8), ymin=29), "polished_andesite")
    for su in (-1, 1):
        for sw in (-1, 1):
            B0.zet(B0.bol((-4 + su * 7, 29.5, sw * 7), (1.2, 1.2, 1.2)), "gold_block")
    B0.zet(B0.bol((-4, 32.2, 0), (1.6, .8, 1.6)), None)
    for i in range(5):
        th = i / 5 * 2 * math.pi
        cx_, y_, cz_ = B0.cel(-4 + 1.9 * math.cos(th), 31.9, 1.9 * math.sin(th))
        W.zet(cx_, y_, cz_, None)
    # the stair up (15 stairs) from the lane, toward +a
    st = (H.A > a0 + 14.4) & (H.A < a0 + 29.4) & (np.abs(H.B) < 6.5)
    stap = np.clip(np.floor(a0 + 29.4 - H.A), 0, 14).astype(int)
    trap(H, st, stap, LAAN, "polished_deepslate_stairs", wereld_richting(-F.ux, -F.uz))
    m = (H.A > a0 - 21) & (H.A < a0 + 14) & (np.abs(H.B) < 23)
    H.route_kol(m, 29)
    for (u, w) in ((-14, 12), (-14, -12), (8, 12), (8, -12)):
        xx, zz = B0.w(u, w)
        W.zet(xx, 31, zz, "light[level=10,waterlogged=false]")
    # the bordje on the front
    fx, fz = lw(a0 + 15.4, 0)
    face = wereld_richting(F.ux, F.uz)
    H.anker_lok("zone10_lege_sokkel", a0 + 9, 0, 29, "op de lege zevende sokkel, bij het stenen kussen")
    xx, zz = lw(a0 + 11, 6)
    W.bord(xx, 29, zz, ["KONING IKWIL", "DE ZEVENDE", "", ""], hout="dark_oak", rot={"north": 8, "south": 0, "east": 12, "west": 4}[face])
    H.vrij((H.A > a0 - 26) & (H.A < a0 + 33) & (np.abs(H.B) < 27))
    return a0


def wachthuisje(H, a0):
    """the guard house next to the empty plinth (vr3: Nogsteeds' aflosrooster)."""
    W = H.W
    cx, cz = lw(a0 + 23, 17)
    cx, cz = math.floor(cx), math.floor(cz)
    y0 = LAAN
    for x in range(cx - 3, cx + 4):
        for z in range(cz - 3, cz + 4):
            rand = abs(x - cx) == 3 or abs(z - cz) == 3
            W.zet(x, y0 - 1, z, "polished_deepslate")
            for y in range(y0, y0 + 5):
                W.zet(x, y, z, "deepslate_bricks" if rand else None)
            W.zet(x, y0 + 5, z, "deepslate_tile_slab[type=bottom,waterlogged=false]")
            if not rand:
                H.route[x - X0, y0, z - Z0] = True
    d = wereld_richting(-F.vx, -F.vz)               # the door looks at the lane
    dx, dz = {"east": (1, 0), "west": (-1, 0), "south": (0, 1), "north": (0, -1)}[d]
    for y in range(y0, y0 + 3):
        W.zet(cx + dx * 3, y, cz + dz * 3, None)
    H.route[cx + dx * 3 - X0, y0, cz + dz * 3 - Z0] = True
    # inside: the rooster on the wall, a stool, a spear rack
    W.bord(cx - dx * 2, y0 + 1, cz - dz * 2, ["AFLOSROOSTER", "Aflossing:", "zodra er", "iemand komt."], hout="spruce", muur=d)
    W.zet(cx + dz * 2, y0, cz - dx * 2, "spruce_slab[type=bottom,waterlogged=false]")
    W.zet(cx - dz * 2, y0, cz + dx * 2, "lightning_rod[facing=up,powered=false,waterlogged=false]")
    W.zet(cx, y0 + 3, cz, "light[level=10,waterlogged=false]")
    H.anker("zone10_wachthuisje", cx, y0, cz, "het wachthuisje bij de lege sokkel (vr3)")
    H.anker("zone10_tablet_5", cx + dx * 5 + dz * 3, y0, cz + dz * 5 - dx * 3, "tablet 5 (bij het wachthuisje)")
    H.vrij((np.hypot(H.A - (a0 + 23), H.B - 17) < 9))
    # the area round the plinth and the house (contains zone10_lege_sokkel)
    mx, mz = lw(a0 + 4, 16)
    H.gebieden.append(dict(id="zone10_wachthuisje", vorm="rond", cx=math.floor(mx), cz=math.floor(mz), straal=26, minY=8, maxY=40,
                           soort="rust", lv=[88, 88], hal=4, biome="holleberg"))


def stoffer(H):
    """Juffrouw Stoffer's dig: a lectern, crates, a brush, one small warm lamp (hers), behind a king's paw on the -b side."""
    W = H.W
    cx, cz = lw(-127, -17)
    cx, cz = math.floor(cx), math.floor(cz)
    ZIJ_ = LAAN
    for x in range(cx - 3, cx + 4):
        for z in range(cz - 3, cz + 4):
            W.zet(x, ZIJ_ - 1, z, "coarse_dirt" if (x * 7 + z * 3) % 5 else "packed_mud")
            H.route[x - X0, ZIJ_, z - Z0] = True
    W.zet(cx, ZIJ_, cz, "lectern[facing=%s,has_book=false,powered=false]" % wereld_richting(-F.ux, -F.uz))
    W.zet(cx + 2, ZIJ_, cz + 2, "barrel[facing=up,open=false]")
    W.zet(cx + 2, ZIJ_ + 1, cz + 2, "lantern[hanging=false,waterlogged=false]")
    W.zet(cx - 2, ZIJ_, cz + 2, "spruce_slab[type=bottom,waterlogged=false]")
    W.zet(cx + 2, ZIJ_, cz - 2, "brown_carpet")
    W.zet(cx + 1, ZIJ_, cz - 2, "brown_carpet")
    H.anker("zone10_lessenaar", cx, ZIJ_, cz - 1, "de lessenaar van Juffrouw Stoffer")
    H.anker("zone10_stoffer", cx + 1, ZIJ_, cz, "Juffrouw Stoffer (bij haar lessenaar)")
    H.vrij(np.hypot(H.A + 127, H.B + 17) < 8)


# ===================================================================================================== 6. the old gates, columns, ruins, tablets
def oude_poort(H, nr, a, b):
    """a free-standing old gateway on a side floor (world-aligned), its opening along a, a stone Mika head above."""
    W = H.W
    x, z = lw(a, b)
    x, z = math.floor(x), math.floor(z)
    y0 = H.vloer(x, z)
    if y0 < 0:
        y0 = ZIJ
    d = wereld_richting(F.ux, F.uz)                    # you walk through it along a
    dx, dz = {"east": (1, 0), "west": (-1, 0), "south": (0, 1), "north": (0, -1)}[d]
    px, pz = -dz, dx
    for t in range(-4, 5):
        for q in (-1, 0, 1):
            cx_, cz_ = x + px * t + dx * q, z + pz * t + dz * q
            W.zet(cx_, y0 - 1, cz_, "polished_deepslate")
            if abs(t) >= 2:
                for y in range(y0, y0 + 8):
                    W.zet(cx_, y, cz_, "deepslate_bricks" if abs(t) >= 3 else "chiseled_deepslate")
            else:
                for y in range(y0, y0 + 5):
                    W.zet(cx_, y, cz_, None)
                for y in range(y0 + 5, y0 + 8):
                    W.zet(cx_, y, cz_, "polished_deepslate")
            W.zet(cx_, y0 + 8, cz_, "deepslate_tile_slab[type=bottom,waterlogged=false]")
            H.route[cx_ - X0, y0, cz_ - Z0] = abs(t) <= 1
    for s in (-1, 1):
        mika_kop(W, x + dx * s * 2, y0 + 9, z + dz * s * 2, dx * s, dz * s, "polished_deepslate", "deepslate_tiles")
    for s in (-1, 1):
        W.zet(x + dx * 3 * s + px * 3, y0, z + dz * 3 * s + pz * 3, "soul_lantern[hanging=false,waterlogged=false]")
    H.anker("zone10_oude_poort_%d" % nr, x - dx * 3, y0, z - dz * 3, "oude poort %d (raadsel)" % nr)
    H.anker("zone10_poortbeeld_%d" % nr, x - dx * 3 + px * 3, y0, z - dz * 3 + pz * 3, "poortwachtersbeeld %d" % nr)
    H.vrij((np.abs(H.A - a) < 9) & (np.abs(H.B - b) < 9))


ZUILEN = [(-148, 50), (-148, -50), (-70, 66), (-70, -66), (-2, 66), (-2, -66), (124, 50), (124, -50)]
GEBROKEN = {(-70, 66): .35, (124, -50): .5}


def zuilen(H):
    W = H.W
    for (a, b) in ZUILEN:
        x, z = lw(a, b)
        i, k = H.ij(x, z)
        y0 = int(H.vl[i, k])
        top = int(H.cl[i, k])
        if y0 < 0:
            continue
        g = GEBROKEN.get((a, b))
        yt = top if g is None else int(y0 + (top - y0) * g)
        r = 6.5
        W.cil(x, z, r + 2.5, y0, y0 + 3, "polished_deepslate")
        W.cil(x, z, r + 1.5, y0 + 4, y0 + 5, "deepslate_tiles")
        W.omw(x, z, y0, [r] * (yt - y0 + 1), ZUIL, n=12, hoek=math.radians(KOP))
        # flutes: vertical grooves of polished stone
        if g is None:
            prof = [r + 1 + q * .9 for q in range(8)]
            W.omw(x, z, top - 8, prof, "polished_deepslate")
        else:
            # broken: a jagged top and a fallen drum beside it
            for q in range(6):
                W.bol(x + (q - 3) * 1.3, yt + 1, z + ((q * 7) % 5 - 2), 2.2, ZUIL)
            fx, fz = lw(a + 9, b * .92)
            W.bol(fx, y0 + 4, fz, 6, ZUIL, ry=4.5, rz=6, ymin=y0)
        H.vrij(np.hypot(H.A - a, H.B - b) < 12)
        # cold crystals growing on the shaft, glowing (the hall's mural light)
        for q in range(3):
            yy = y0 + 18 + q * 22
            if yy > yt - 6:
                break
            ang = math.radians(q * 137 + a)
            cx, cz = x + (r + .6) * math.cos(ang), z + (r + .6) * math.sin(ang)
            kristal(W, (cx, yy, cz), (cx + 5 * math.cos(ang), yy + 4, cz + 5 * math.sin(ang)), 1.6)


def kristal(W, p0, p1, r):
    """a cold crystal: blue glass round a sea lantern core."""
    W.buis([p0, p1], [r, .4], GLAS)
    mx = [(p0[i] * .65 + p1[i] * .35) for i in range(3)]
    W.zet(mx[0], mx[1], mx[2], GLOEI)


def ruines(H):
    """ruins of the old town on the side floors (world-aligned, roofless, broken), where nothing else stands; tablets 1-4, 7."""
    W = H.W
    rng = np.random.default_rng(14)
    gezet = []
    probeer = 0
    while len(gezet) < 26 and probeer < 900:
        probeer += 1
        a = rng.uniform(-150, 150)
        s = rng.choice([-1, 1])
        b = s * rng.uniform(32, 76)
        x, z = lw(a, b)
        i, k = H.ij(x, z)
        if not (0 <= i < W.s[0] and 0 <= k < W.s[2]):
            continue
        w, d, hh = int(rng.integers(7, 13)), int(rng.integers(7, 12)), int(rng.integers(4, 10))
        x1, z1 = math.floor(x) - w // 2, math.floor(z) - d // 2
        sub = (slice(x1 - X0 - 2, x1 - X0 + w + 3), slice(z1 - Z0 - 2, z1 - Z0 + d + 3))
        if sub[0].start < 0 or sub[1].start < 0 or sub[0].stop > W.s[0] or sub[1].stop > W.s[2]:
            continue
        vl = H.vl[sub]
        if ((vl == ZIJ) | (vl == ZIJ + 1)).mean() < .97 or H.verboden[sub].any():
            continue
        if any(abs(a - a2) < 14 and abs(b - b2) < 14 for (a2, b2) in gezet):
            continue
        gezet.append((a, b))
        H.verboden[sub] = True
        for xx in range(x1, x1 + w):
            for zz in range(z1, z1 + d):
                rand = xx in (x1, x1 + w - 1) or zz in (z1, z1 + d - 1)
                if not rand:
                    W.zet(xx, ZIJ - 1, zz, "deepslate_tiles" if (xx + zz) % 3 else "cracked_deepslate_tiles")
                    continue
                hgt = hh - int(abs(math.sin(xx * .7 + zz * 1.3)) * hh * .7)
                for y in range(ZIJ, ZIJ + max(1, hgt)):
                    W.zet(xx, y, zz, RUINE)
        # a doorway (a gap) on a random side, and rubble
        if rng.random() < .5:
            xx = x1 + w // 2
            for zz in (z1, z1 + d - 1):
                for y in range(ZIJ, ZIJ + 4):
                    W.zet(xx, y, zz, None)
                    W.zet(xx + 1, y, zz, None)
        else:
            zz = z1 + d // 2
            for xx in (x1, x1 + w - 1):
                for y in range(ZIJ, ZIJ + 4):
                    W.zet(xx, y, zz, None)
                    W.zet(xx, y, zz + 1, None)
        for q in range(3):
            W.zet(x1 + int(rng.integers(1, w - 1)), ZIJ, z1 + int(rng.integers(1, d - 1)),
                  "cobbled_deepslate_slab[type=bottom,waterlogged=false]")
    log("ruines: %d" % len(gezet))
    return gezet


def tabletten(H, ruines_):
    """tablets 1-4 and 7 lie in ruins (1, 2 near the old gates); 5 at the guard house, 6 in the kitchen (set there)."""
    W = H.W
    keuze = sorted(ruines_, key=lambda p: p[0])
    plekken = {1: None, 2: None, 3: None, 4: None, 7: None}
    if len(keuze) >= 5:
        idx = np.linspace(0, len(keuze) - 1, 5).astype(int)
        for n, j in zip((1, 2, 3, 4, 7), idx):
            plekken[n] = keuze[j]
    for n, p in plekken.items():
        if p is None:
            continue
        x, z = lw(*p)
        x, z = math.floor(x), math.floor(z)
        # the middle of the ruin is free floor
        W.zet(x, ZIJ, z, None)
        W.zet(x, ZIJ + 1, z, None)
        H.anker("zone10_tablet_%d" % n, x, ZIJ, z, "kleitablet %d van Nogdieper (in een ruine)" % n)
        H.route[x - X0, ZIJ, z - Z0] = True


# ===================================================================================================== 7. paths on the side floors, the echo stage, stars, crystals
def zijpaden(H):
    """paved paths on the side floors: from the stairs past the old gates to the back of the First King (stairs at a 125)."""
    W = H.W
    for s in (-1, 1):
        pts = [(-70, 30), (-70, 40), (-2, 40), (60, 40), (68, 62), (78, 62), (110, 46), (125, 32), (125, 28)]
        for (a0, b0), (a1, b1) in zip(pts[:-1], pts[1:]):
            n = int(math.hypot(a1 - a0, b1 - b0) * 2) + 1
            for q in range(n + 1):
                t = q / n
                a, b = a0 + (a1 - a0) * t, (b0 + (b1 - b0) * t) * s
                for da in (-1.5, -.5, .5, 1.5):
                    for db in (-1.5, -.5, .5, 1.5):
                        x, z = lw(a + da, b + db)
                        i, k = H.ij(x, z)
                        if 0 <= i < W.s[0] and 0 <= k < W.s[2] and H.vl[i, k] == ZIJ and not H.verboden[i, k]:
                            W.zet(x, ZIJ - 1, z, PAD)
                            H.route[i, ZIJ, k] = True
        for (a, b) in ((-36, 40), (30, 40), (100, 52)):
            x, z = lw(a, s * (b + 3))
            if H.vloer(x, z) == ZIJ:
                W.zet(x, ZIJ, z, "polished_deepslate_wall")
                W.zet(x, ZIJ + 1, z, "soul_lantern[hanging=false,waterlogged=false]")


def echopodium(H):
    """Het Echospel: a flat round stage (r 6) on the lane between the second and third pair; ring inlay."""
    W = H.W
    a0 = -2.0
    ii, kk = np.nonzero((np.hypot(H.A - a0, H.B) > 6.2) & (np.hypot(H.A - a0, H.B) < 7.2) & (H.vl == LAAN))
    W.v[ii, LAAN - 1, kk] = W.id("calcite")
    ii, kk = np.nonzero((np.hypot(H.A - a0, H.B) < 1.2) & (H.vl == LAAN))
    W.v[ii, LAAN - 1, kk] = W.id("chiseled_deepslate")
    H.anker_lok("zone10_echospel", a0, 0, LAAN, "Het Echospel: midden op het ronde podium (bellen 3,2 voor je)")
    H.anker_lok("zone10_galmvijf", a0 + 9, 4, LAAN, "Echootje Galmvijf, bij het podium")


def sterren(H):
    """the ceiling: more cold stars (sea lanterns in the rock skin above y 110) and crystals hanging from the upper walls."""
    W = H.W
    hol = H.holte
    # ceiling cells: solid with cavity below
    boven = np.zeros(W.s, bool)
    boven[:, 1:, :] = hol[:, :-1, :]
    plafond = boven & (W.v != 0) & ~hol
    plafond[:, :110, :] = False
    xs, ys, zs = np.nonzero(plafond)
    h = A.hash3(xs + X0, ys, zs + Z0, 77)
    k = h < .022
    W.v[xs[k], ys[k], zs[k]] = W.id(GLOEI)
    log("sterren: %d" % int(k.sum()))
    # crystals from the upper walls
    rng = np.random.default_rng(78)
    wand = np.zeros(W.s, bool)
    for ax, sh in ((0, 1), (0, -1), (2, 1), (2, -1)):
        wand |= np.roll(hol, sh, axis=ax) & (W.v != 0) & ~hol
    wand[:, :60, :] = False
    xs, ys, zs = np.nonzero(wand)
    for q in rng.choice(len(xs), size=min(90, len(xs)), replace=False):
        x, y, z = xs[q] + X0 + .5, ys[q] + .5, zs[q] + Z0 + .5
        a, b = F.l(x, z)
        d = np.array([-a, rng.uniform(-6, 4), -b], float)
        d /= np.linalg.norm(d)
        L = rng.uniform(5, 13)
        dx, dz = d[0] * F.ux + d[2] * F.vx, d[0] * F.uz + d[2] * F.vz
        kristal(W, (x, y, z), (x + dx * L, y + d[1] * L, z + dz * L), rng.uniform(1.3, 2.6))


# ===================================================================================================== light
LICHT = {"minecraft:sea_lantern": 15, "minecraft:soul_fire": 10, "minecraft:soul_lantern": 10, "minecraft:soul_campfire": 10,
         "minecraft:lantern": 15, "minecraft:glowstone": 15, "minecraft:shroomlight": 15, "minecraft:pearlescent_froglight": 15}


def lichtkaart(W, box=None):
    """block light (0..15) by flooding: opaque cubes stop it. box = (slices) to limit the work."""
    sl = box or (slice(None), slice(None), slice(None))
    v = W.v[sl]
    bron = np.zeros(len(W.pal), np.uint8)
    door = np.ones(len(W.pal), bool)
    for i, s in enumerate(W.pal):
        n = s.split("[")[0]
        if n in LICHT:
            bron[i] = LICHT[n]
        if n == "minecraft:light":
            bron[i] = int(s.split("level=")[1].split(",")[0].rstrip("]"))
        door[i] = (i == 0) or not A.vol_blok(s) or n in LICHT or "glass" in n
    L = bron[v].astype(np.int16)
    pas = door[v]
    for _ in range(14):
        n = L.copy()
        for ax in range(3):
            for sh in (1, -1):
                r = np.roll(L, sh, axis=ax)
                if sh == 1:
                    idx = [slice(None)] * 3
                    idx[ax] = slice(0, 1)
                    r[tuple(idx)] = 0
                else:
                    idx = [slice(None)] * 3
                    idx[ax] = slice(-1, None)
                    r[tuple(idx)] = 0
                n = np.maximum(n, r - 1)
        n = np.where(pas, n, np.minimum(n, L))
        if (n == L).all():
            break
        L = n
    return L


def route_schoon(H):
    """route cells must be stand cells: the cell and the one above it not a full block (later builds covered some)."""
    W = H.W
    vast = np.array([A.vol_blok(s) for s in W.pal], bool)
    vast[0] = False
    v = vast[W.v]
    boven = np.zeros_like(v)
    boven[:, :-1, :] = v[:, 1:, :]
    voor = int(H.route.sum())
    H.route &= ~v & ~boven
    log("route: %d stand cellen (%d bedekt)" % (int(H.route.sum()), voor - int(H.route.sum())))


def verlicht_routes(H, ronde=5):
    """hidden light blocks wherever a route stand cell is darker than 7 (a few rounds)."""
    W = H.W
    route_schoon(H)
    tot = 0
    for r in range(ronde):
        ii, yy, kk = np.nonzero(H.route)
        if not len(ii):
            return
        lo = (max(0, ii.min() - 16), max(0, yy.min() - 4), max(0, kk.min() - 16))
        hi = (min(W.s[0], ii.max() + 17), min(W.s[1], yy.max() + 8), min(W.s[2], kk.max() + 17))
        box = tuple(slice(lo[q], hi[q]) for q in range(3))
        L = lichtkaart(W, box)
        Lr = L[ii - lo[0], yy - lo[1], kk - lo[2]]
        donker = Lr < 7
        log("licht ronde %d: %d van %d routecellen donker" % (r, int(donker.sum()), len(ii)))
        if not donker.any():
            return
        gezet = np.zeros((W.s[0] // 4 + 1, W.s[2] // 4 + 1, W.s[1] // 4 + 1), bool)
        for i, y, k in zip(ii[donker], yy[donker], kk[donker]):
            g = (i // 4, k // 4, y // 4)
            if gezet[g]:
                continue
            for dy in (2, 1, 3):
                if W.v[i, y + dy, k] == 0 and H.holte[i, y + dy, k]:
                    W.v[i, y + dy, k] = W.id("light[level=15,waterlogged=false]")
                    gezet[g] = True
                    tot += 1
                    break
    log("verborgen licht: %d blokken" % tot)


def licht_beelden(H, koningen_, ek):
    """hidden light (level 10) as a soft skin 3 in front of the statues' faces, every ~7 blocks: the blue fires only light their feet,
    so without this the kings would be black shapes in the game."""
    W = H.W
    tot = 0

    def zet_licht(x, y, z, lv=10):
        nonlocal tot
        i, k = H.ij(x, z)
        yy = math.floor(y)
        if 0 <= i < W.s[0] and 0 <= k < W.s[2] and 0 < yy < 319 and H.holte[i, yy, k] and W.v[i, yy, k] == 0:
            W.v[i, yy, k] = W.id("light[level=%d,waterlogged=false]" % lv)
            tot += 1

    for info in koningen_:
        B = info["B"]
        for y in range(4, 112, 7):
            for w in range(-28, 29, 7):
                for u in np.arange(42, -30, -1.0):
                    x, yy, z = B.wy(u, y, w)
                    if not W.leeg(x, yy, z):
                        x, yy, z = B.wy(u + 3.5, y, w)
                        zet_licht(x, yy, z)
                        break
    B = ek["B"]
    for y in range(4, int(ek["top"]) - 8, 8):
        for th in range(0, 360, 24):
            c, s_ = math.cos(math.radians(th)), math.sin(math.radians(th))
            for r in np.arange(34, 4, -1.0):
                x, yy, z = B.wy(r * c, y, r * s_)
                if not W.leeg(x, yy, z):
                    x, yy, z = B.wy((r + 4) * c, y, (r + 4) * s_)
                    zet_licht(x, yy, z)
                    break
    log("licht op de beelden: %d" % tot)


# ===================================================================================================== rules, hollowing, writing
def handhaaf(H):
    """only the hall's own cavity changes: a new block in the rock's empty inside only within 2 of the cavity; a carve only of the
    cavity's skin; then no new opening into the empty inside of the mountain (refill until closed)."""
    W = H.W
    st = ndimage.generate_binary_structure(3, 1)
    dicht2 = ndimage.binary_dilation(H.holte, st, iterations=2)
    binnen_oud = (H.orig == 0) & ~H.holte                 # the mountain's empty inside (and the sky, outside the skin)
    m = binnen_oud & (W.v != 0) & ~dicht2
    W.v[m] = 0
    log("handhaaf: %d blokken buiten de hal teruggezet" % int(m.sum()))
    for ronde in range(6):
        lucht = W.v == 0
        lab, n = ndimage.label(lucht, st)
        sx, sz = cel(0, 0)
        hoofd = lab == lab[sx - X0, 40, sz - Z0]
        lek = hoofd & binnen_oud
        if not lek.any():
            log("handhaaf: dicht (ronde %d)" % ronde)
            return
        # refill every carved original block that touches the leaked inside
        gekapt = (H.orig != 0) & lucht
        buur = ndimage.binary_dilation(lek, st) & gekapt
        log("handhaaf: lek %d cellen, %d gekapte blokken terug" % (int(lek.sum()), int(buur.sum())))
        for p in np.argwhere(buur)[:12]:
            log("   gat bij", tuple(int(q) for q in p + [X0, 0, Z0]))
        if not buur.any():
            p = np.argwhere(lek)[0]
            log("  LEK zonder gekapt blok bij", tuple(int(q) for q in p + [X0, 0, Z0]))
            return
        W.v[buur] = H.orig[buur]


def schrijf(H, droog=False):
    import verbind as VB
    import nbtsnel
    W = H.W
    O = A.Omzet(W)
    onb = O.B.controleer(O.pal)
    if onb:
        log("ONBEKENDE BLOKKEN:", onb)
    vol = O.lut[W.v]
    vol = A.hol(vol, O.op)
    # the original, for the comparison
    lut_o = np.array([O.pal.id(s) if s.split("[")[0] not in ("minecraft:air", "minecraft:cave_air") else 0 for s in W.pal], np.uint16)
    origv = lut_o[H.orig]
    geschreven = []
    for tx in range(TX0, TX1 + 1):
        for tz in range(TZ0, TZ1 + 1):
            sl = (slice(tx * 64 - X0, tx * 64 - X0 + 64), slice(0, 320), slice(tz * 64 - Z0, tz * 64 - Z0 + 64))
            t = np.ascontiguousarray(vol[sl])
            if np.array_equal(t, origv[sl]) and not any(tx * 64 <= p[0] < tx * 64 + 64 and tz * 64 <= p[2] < tz * 64 + 64 for p in W.be):
                continue
            be = {}
            for (x, y, z), raw in H.be_oud.items():
                if x // 64 == tx and z // 64 == tz:
                    lx, lz = x - tx * 64, z - tz * 64
                    if t[lx, y, lz] != 0 and t[lx, y, lz] == origv[sl][lx, y, lz]:
                        be[(lx, y, lz)] = raw
            for (x, y, z), n in W.be.items():
                if x // 64 == tx and z // 64 == tz:
                    lx, lz = x - tx * 64, z - tz * 64
                    if "sign" in O.pal.lijst[t[lx, y, lz]]:
                        be[(lx, y, lz)] = n
            geschreven.append((tx, tz))
            if droog:
                continue
            xs, ys, zs = np.nonzero(t)
            ids = t[xs, ys, zs]
            gebruikt, inv = np.unique(ids, return_inverse=True)
            palette = [O.B.splits(O.pal.lijst[i]) for i in gebruikt]
            nbtsnel.schrijf(os.path.join(TEGELS, "t_%d_%d.nbt" % (tx, tz)), (64, 320, 64), palette, xs.astype(np.int32), ys.astype(np.int32),
                            zs.astype(np.int32), inv.ravel().astype(np.int32), be or None)
    log("tegels geschreven: %d %s" % (len(geschreven), geschreven))
    return geschreven


def passes(tegels):
    alleen = ";".join("%d,%d" % t for t in tegels)
    for script in ("verbind.py", "vrijpad.py"):
        log("pass", script)
        subprocess.run([sys.executable, os.path.join(VR, script), "--alleen", alleen], check=False)


# ===================================================================================================== checks
def keur(H):
    """walk without jumping from the secret stair (keuring of the zone-8 kit) on a y-slice of the window; the anchors; and the heel door
    is the ONLY way in (with its box filled, the lane is not reached)."""
    import keuring as KR
    W = H.W
    y1, y2 = 8, 215
    S = A.Venster(X0, Z0, X1, Z1, y1, y2)
    S.v = W.v[:, y1:y2, :].copy()
    S.pal, S.idx = W.pal, W.idx
    start = (V.TRAPMUUR["x"], V.TRAPMUUR["y"], V.TRAPMUUR["z"])
    ankers = {k: dict(p=(x, y, z)) for k, (x, y, z, _) in H.ankers.items() if not k.startswith(("zone10_poortbeeld", "zone10_krijtje", "zone10_kampvuur"))}
    regels = []
    R = KR.keur(S, start=start, ankers=ankers, log=lambda *a: regels.append(" ".join(str(q) for q in a)))
    for r in regels:
        log("keur", r)
    # the door: fill the box and check the lane is not reached
    hx, hy, hz = V.VOET["x"], V.VOET["y"], V.VOET["z"]
    for ex in (-1, 0, 1):
        for ez in (-1, 0, 1):
            for y in range(hy, hy + 3):
                S.v[hx + ex - X0, y - y1, hz + ez - Z0] = S.id("stone")
    L = KR.Lopen(S)
    s0 = L.node(start)
    x, z = lw(0, 0)
    t0 = L.node((math.floor(x), LAAN, math.floor(z)))
    dicht_ok = s0 >= 0 and t0 >= 0 and L.lab[s0] != L.lab[t0]
    log("hieldeur dicht -> de laan onbereikbaar vanaf de trap: %s" % ("JA" if dicht_ok else "NEE (FOUT)"))
    R["deur_enige_weg"] = dicht_ok
    return R, regels


def licht_check(H):
    W = H.W
    ii, yy, kk = np.nonzero(H.route)
    lo = (max(0, ii.min() - 16), max(0, yy.min() - 4), max(0, kk.min() - 16))
    hi = (min(W.s[0], ii.max() + 17), min(W.s[1], yy.max() + 8), min(W.s[2], kk.max() + 17))
    L = lichtkaart(W, tuple(slice(lo[q], hi[q]) for q in range(3)))
    Lr = L[ii - lo[0], yy - lo[1], kk - lo[2]]
    log("licht op routes: min %d, %d van %d cellen < 7" % (int(Lr.min()), int((Lr < 7).sum()), len(Lr)))
    return int((Lr < 7).sum()), len(Lr)


# ===================================================================================================== anchors and areas
def plekken_json(H):
    pl = {k: [int(x), int(y), int(z)] for k, (x, y, z, _) in sorted(H.ankers.items())}
    geb = list(H.gebieden)
    # the real stair: from Schacht 13 to the wall, then through the throne to the cell behind the heel door
    tx, ty, tz = V.TRAPMUUR["x"], V.TRAPMUUR["y"], V.TRAPMUUR["z"]
    t = H.ankers["zone10_trap_onder"]
    geb.insert(0, dict(id="zone10_vergeten_trap", vorm="strook", punten=[[5086, -2939], [tx, tz], [t[0], t[2]]], half=4, minY=16, maxY=66,
                       soort="rust", lv=[87, 87], hal=4, biome="holleberg"))
    p0, p1 = lw(-176, 0), lw(150, 0)
    geb.append(dict(id="zone10_koningslaan", vorm="strook", punten=[[round(p0[0]), round(p0[1])], [round(p1[0]), round(p1[1])]], half=27,
                    minY=8, maxY=208, soort="rust", lv=[87, 88], hal=4, biome="holleberg"))
    uit = {"_": "GENERATED by tools/vadsrijk/zone10/hal_4.py (z10 hal4): the real anchors and area shapes of Het Vergeten Rijk",
           "gebouwd": True, "plekken": pl, "gebieden": geb,
           "wat": {k: w for k, (_, _, _, w) in sorted(H.ankers.items())}}
    os.makedirs(os.path.dirname(PLEKKEN), exist_ok=True)
    with open(PLEKKEN, "w", encoding="utf-8", newline="\n") as f:
        json.dump(uit, f, ensure_ascii=False, indent=1)
    log("plekken: %d ankers, %d gebieden -> %s" % (len(pl), len(geb), PLEKKEN))


def vergeten_trap(H):
    """the land's secret stair inside this window (Schacht 13 -> the wall): lit (it is a route), and halfway the kerf in the wall:
    BIKKELTJE WAS HIER (a pale sign, scratched)."""
    W = H.W
    pts = V.schacht13_pad()
    (x0, z0, _), (x1, z1, _) = pts[1], pts[2]
    n = 0
    vast = lambda q: q != "minecraft:air" and A.vol_blok(q)
    for x in range(max(X0, math.floor(min(x0, x1)) - 3), min(X1, math.ceil(max(x0, x1)) + 4)):
        for z in range(math.floor(min(z0, z1)) - 3, math.ceil(max(z0, z1)) + 4):
            d, t = V.lijnstuk(np.array(x + .5), np.array(z + .5), (x0, z0), (x1, z1))
            if float(d) > 1.6:
                continue
            i, k = x - X0, z - Z0
            for y in range(28, 62):
                if H.holte[i, y, k] and vast(W.get(x, y - 1, z)) and W.leeg(x, y + 1, z):
                    H.route[i, y, k] = True
                    n += 1
    # the kerf: halfway (the contract's spot of the stair), on a wall at head height, facing into the stair
    mx, mz = (x0 + x1) / 2, (z0 + z1) / 2
    best = None
    for x in range(math.floor(mx) - 4, math.floor(mx) + 5):
        for z in range(math.floor(mz) - 4, math.floor(mz) + 5):
            if not (X0 <= x < X1):
                continue
            for y in range(30, 60):
                if not (H.holte[x - X0, y, z - Z0] and vast(W.get(x, y - 1, z))):
                    continue
                for (dx, dz, f) in ((1, 0, "west"), (-1, 0, "east"), (0, 1, "north"), (0, -1, "south")):
                    if vast(W.get(x + dx, y + 1, z + dz)) and W.leeg(x, y + 1, z):
                        dd = (x - mx) ** 2 + (z - mz) ** 2
                        if best is None or dd < best[0]:
                            best = (dd, x, y + 1, z, f)
    if best:
        _, x, y, z, f = best
        W.bord(x, y, z, ["", "BIKKELTJE", "WAS HIER", ""], hout="pale_oak", muur=f, kleur="gray")
        log("kerf BIKKELTJE WAS HIER bij", (x, y, z), f)
    log("vergeten trap: %d stapcellen als route" % n)


def vrije_plek(H, x, y, z, rmin, rmax, niet=()):
    """the nearest stand cell (floor below, 2 free) at height y, rmin..rmax from (x, z), not in the heel passage."""
    W = H.W
    vast = lambda s: s != "minecraft:air" and A.vol_blok(s)
    best = None
    for dx in range(-rmax, rmax + 1):
        for dz in range(-rmax, rmax + 1):
            d = math.hypot(dx, dz)
            if d < rmin or d > rmax or (x + dx, y, z + dz) in niet:
                continue
            if abs(x + dx - V.VOET["x"]) <= 2 and abs(z + dz - V.VOET["z"]) <= 6:
                continue
            if vast(W.get(x + dx, y - 1, z + dz)) and W.leeg(x + dx, y, z + dz) and W.leeg(x + dx, y + 1, z + dz):
                if best is None or d < best[0]:
                    best = (d, (x + dx, y, z + dz))
    return best[1] if best else (x, y, z)


# ===================================================================================================== main
def bouw(H):
    t0 = time.time()
    laan(H)
    statietrappen(H)
    kon = koningen(H)
    kIII = [k for k in kon if k["nr"] == 3][0]
    hieldeur(H, kIII)
    # steentje 10 at Ikwil III's paw (on his plinth, where you come out), Bikkel after the door
    hx, hy, hz = H.hiel_uit
    p = vrije_plek(H, hx, hy, hz, 4, 6)
    H.anker("zone10_steentje_10", *p, "steentje 10: aan de voet van Koning Ikwil III (op zijn sokkel, bij het hieldeurtje)")
    q = vrije_plek(H, hx, hy, hz, 3, 7, niet=[p])
    H.anker("zone10_bikkel_rijk", *q, "Oude Bikkel, net uit het hieldeurtje")
    ek = eerste_koning(H)
    keukentje(H)
    a0 = lege_sokkel(H)
    wachthuisje(H, a0)
    stoffer(H)
    oude_poort(H, 1, 70, 62)
    oude_poort(H, 2, 70, -62)
    zuilen(H)
    zijpaden(H)
    r = ruines(H)
    tabletten(H, r)
    echopodium(H)
    vergeten_trap(H)
    H.anker_lok("zone10_koningslaan", -40, 0, LAAN, "midden op De Koningslaan")
    H.anker_lok("zone10_vergeten_rijk", -40, 0, LAAN, "Het Vergeten Rijk (de laan)")
    sterren(H)
    licht_beelden(H, kon, ek)
    log("gebouwd in %.0f s" % (time.time() - t0))
    return kon, ek


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--droog", action="store_true")
    ap.add_argument("--geen-pass", action="store_true")
    ap.add_argument("--geen-keur", action="store_true")
    a = ap.parse_args()
    os.makedirs(LOG, exist_ok=True)
    H = Hal()
    bouw(H)
    handhaaf(H)
    verlicht_routes(H)
    handhaaf(H)
    licht_check(H)
    plekken_json(H)
    if not a.geen_keur:
        R, regels = keur(H)
        with open(os.path.join(LOG, "keur.txt"), "w", encoding="utf-8") as f:
            f.write("\n".join(regels) + "\ndeur enige weg: %s\n" % R["deur_enige_weg"])
    teg = schrijf(H, a.droog)
    if teg and not a.droog and not a.geen_pass:
        passes(teg)
    with open(os.path.join(LOG, "tegels.txt"), "w") as f:
        f.write(";".join("%d,%d" % t for t in teg))


if __name__ == "__main__":
    main()
