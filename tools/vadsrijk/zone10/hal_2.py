"""Zone 10 hall 2 De Glimgrot (slice hal2, branch 125-z10-hal2): the finished hall on top of the land.

python tools/vadsrijk/zone10/hal_2.py [--droog] [--geen-pass]

BOUWPLAN10 2.3 + 2.3.1 + 3 + 4 + 7 + 8 and the approved render renders-holleberg/hal2_glimgrot.png:
  the lake (still water, top block y 56, source blocks only) with De Duistere Steiger (south shore, town: piers, smuggler boats,
  campfire), the Vleermuizeneiland (rock arch, nest, landing), the reed islet with glimzwammen, the rock point with the old smuggler's
  post; Het Zwammenwoud on the north-west shore (giant mushrooms of mushroom blocks and glowing blocks, fallen stems = zwamhout);
  the waterfall in the west wall (a no-tick waterfall curtain `guhs:pp_waterval` over a still pool, the hollow behind it with the
  treasure and steentje 6, a stair inside the rock up to De Druppelrand); the river inflow grate (west) dressed; the open canal from
  the lake to the Smokkelgeul's grate spot with the smugglers' quay (the smuggler boat starts there; the grate spot and the tunnel stay
  free water/air as the land left them); glowing fish (sea pickles) in the lake and a light trail; glow moss patches on the ceiling
  (a tiny cat with a crown among them); the walking route from gallery 1-2 to gallery 2-3 in half steps, lit (>= 7);
  the lorrielijn rails along the east shore and up gallery 2-3 to Dieptal; gallery 2-3 dressed (echo room ROEP MAAR, glimerts).

How: the land's generator (maak10.Bouwer) gives every tile's FULL volume (rock not hollowed); this script lays its edits on it inside
its own region only (hall 2, its walls and gallery 2-3; never gallery 1-2 outside the hall, never Dieptal), hollows and colours it like
the land, and pastes the region into the CURRENT tile (so other slices' work in a shared tile stays). Rerunnable, idempotent.
Then verbind + vrijpad on the written tiles, and plekken/hal2.json (anchors + area shapes). Checks: hal_2_check.py.
"""
import argparse
import json
import math
import os
import subprocess
import sys
import time

import numpy as np
from scipy.ndimage import distance_transform_edt as edt, binary_dilation

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
ROOT = os.path.dirname(os.path.dirname(VR))
for p in (HIER, VR, os.path.join(VR, "zone11"), os.path.join(VR, "wereld"), os.path.join(VR, "audit")):
    if p not in sys.path:
        sys.path.insert(0, p)
import maak10 as M  # noqa: E402
import vorm10 as V  # noqa: E402
from ruis10 import hash3, vnoise  # noqa: E402

T, HOOG = 64, 320
P = M.P
AIR, WATER, ROTS = M.AIR, M.WATER, M.ROTS_MARK
LUCHT = P.id("guhs:__lucht__")          # an edit that makes air (0 in the edit volume means "no edit")
PL_DIR = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "vadsrijk", "zone10", "plekken")
LOG = os.path.join(VR, "_cache", "z10_hal2.log")

F = V.FR["glimgrot"]
HH = V.H["glimgrot"]
G12 = [g for g in V.GAL if (g["van"], g["naar"]) == ("onderdak", "glimgrot")][0]
G23 = [g for g in V.GAL if (g["van"], g["naar"]) == ("glimgrot", "dieptal")][0]
MEER = 56                                 # top water block of the lake

# the design box (world): hall 2 + walls + gallery 2-3
X0, X1, Z0, Z1, Y0, Y1 = 5060, 5420, -2870, -2470, 30, 200
NX, NY, NZ = X1 - X0, Y1 - Y0, Z1 - Z0


def w(a, b):
    """local (a along the hall: north-ish, b: west-ish) -> world (x, z) floats."""
    return F.w(a, b)


def wi(a, b):
    x, z = F.w(a, b)
    return int(math.floor(x)), int(math.floor(z))


def S(naam, **props):
    """a block state string."""
    if ":" not in naam:
        naam = "minecraft:" + naam
    if props:
        return naam + "[" + ",".join(f"{k}={str(v).lower()}" for k, v in sorted(props.items())) + "]"
    return naam


# ------------------------------------------------------------------ the blocks (nothing that ticks: no small vanilla mushrooms, vines,
# budding amethyst, sand/gravel, dripstone; still water only; copper only waxed)
B_PAD = S("deepslate_tiles")
B_PADRAND = S("polished_deepslate")
B_PAD_PLAAT = S("deepslate_tile_slab", type="bottom", waterlogged=False)
B_RAND_PLAAT = S("polished_deepslate_slab", type="bottom", waterlogged=False)
B_PRIS = S("dark_prismarine")
B_PLANK = S("spruce_planks")
B_PLANK_PLAAT = S("spruce_slab", type="bottom", waterlogged=False)
B_PAAL = S("stripped_spruce_log", axis="y")
B_DONKER = S("dark_oak_planks")
B_BIELS = S("guhs:bielzenhout")
B_LUCHT_LICHT = lambda n: S("light", level=n, waterlogged=False)  # noqa: E731
GLOEI = {"cyaan": S("guhs:geestpaddenstoel_hoed"), "roze": S("guhs:guhpaddenstoel_hoed", north=True, east=True, south=True, west=True, up=True, down=True),
         "rood": S("guhs:paddenstoelsteen"), "lila": S("pearlescent_froglight", axis="y"), "zee": S("sea_lantern"),
         "groen": S("verdant_froglight", axis="y"), "oker": S("ochre_froglight", axis="y"), "mos": S("guhs:glimmos"),
         "blad_c": S("guhs:gloeibladeren_cyaan"), "blad_r": S("guhs:gloeibladeren_roze"), "zwam": S("shroomlight")}

# full cubes among what this script places (for hollowing: maak10's own table calls every unknown name opaque)
OPAAK = ("deepslate_tiles", "polished_deepslate", "dark_prismarine", "spruce_planks", "stripped_spruce_log", "dark_oak_planks",
         "dark_oak_log", "spruce_log", "guhs:bielzenhout", "geestpaddenstoel_hoed", "guhpaddenstoel_hoed", "paddenstoelsteen",
         "froglight", "sea_lantern", "guhs:glimmos", "shroomlight", "mushroom_stem", "red_mushroom_block", "brown_mushroom_block",
         "crimson_stem", "crimson_hyphae", "stripped_crimson_stem", "warped_wart_block", "nether_wart_block", "moss_block",
         "geestpaddenstoel_steel", "stone_bricks", "mossy_stone_bricks", "chiseled_stone_bricks", "cracked_stone_bricks",
         "deepslate_bricks", "cracked_deepslate_bricks", "chiseled_deepslate", "polished_blackstone", "polished_andesite",
         "andesite", "tuff_bricks", "chiseled_tuff", "polished_tuff", "barrel", "hay_block", "brown_wool", "mud_bricks",
         "packed_mud", "prismarine", "prismarine_bricks", "calcite", "amethyst_block", "smooth_basalt", "cobbled_deepslate",
         "deepslate", "tuff", "stone", "cobblestone", "mossy_cobblestone", "iron_block", "gray_concrete", "light_gray_concrete")


class Ontwerp:
    """The edits of hall 2 as a dense volume over the design box (palette ids of maak10.P; 0 = leave the land's block)."""

    def __init__(self):
        self.E = np.zeros((NX, NY, NZ), np.uint16)
        self.ankers = {}            # id -> (x, y, z, what)
        self.borden = {}            # (x, y, z) -> sign nbt
        self.route = {}             # (x, z) -> stand height (built walking route, for the half-step check)
        self.trap = set()           # (x, z) cells that are a stair step (+1 over the cell is allowed)
        self.rails = []             # [(x, y, z)] rail cells in ride order
        self.gebruikt = set()

    def binnen(self, x, y, z):
        return X0 <= x < X1 and Y0 <= y < Y1 and Z0 <= z < Z1

    def zet(self, x, y, z, s):
        x, y, z = int(x), int(y), int(z)
        if not self.binnen(x, y, z):
            return
        i = s if isinstance(s, (int, np.integer)) else P.id(s)
        self.gebruikt.add(int(i))
        self.E[x - X0, y - Y0, z - Z0] = i

    def leeg(self, x, y, z):
        self.zet(x, y, z, LUCHT)

    def get(self, x, y, z):
        return int(self.E[int(x) - X0, int(y) - Y0, int(z) - Z0])

    def doos(self, x0, y0, z0, x1, y1, z1, s):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(min(y0, y1), max(y0, y1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1):
                    self.zet(x, y, z, s)

    def anker(self, id_, x, y, z, wat=""):
        self.ankers[id_] = (int(x), int(y), int(z), wat)

    def bord(self, x, y, z, regels, staand=True, rot=0, facing="north", hout="spruce"):
        s = S(f"{hout}_sign", rotation=rot, waterlogged=False) if staand else S(f"{hout}_wall_sign", facing=facing, waterlogged=False)
        self.zet(x, y, z, s)
        msgs = [{"text": t} for t in (list(regels) + ["", "", "", ""])[:4]]
        leeg = {"messages": [{"text": ""}] * 4, "color": "black", "has_glowing_text": False}
        self.borden[(int(x), int(y), int(z))] = {"id": "minecraft:sign", "is_waxed": True,
                                                 "front_text": {"messages": msgs, "color": "white", "has_glowing_text": True}, "back_text": leeg}


O = Ontwerp()
BOUWER = M.Bouwer()

# ------------------------------------------------------------------ the land's fields over the design box (columns)
_XC, _ZC = np.meshgrid(np.arange(X0, X1) + .5, np.arange(Z0, Z1) + .5, indexing="ij")
HAL, VL, CE = V.hal("glimgrot", _XC, _ZC)          # hall mask, land floor (stand y), ceiling
VL = VL.copy()
_A, _B = F.l(_XC, _ZC)
RHO = V.rho(HH, _A, _B, .07, 2)
G23M, G23F, G23C = V.galerij(G23, _XC, _ZC)
_, G23T = V.lijnstuk(_XC, _ZC, G23["A"], G23["B"], 0)
G12M, _, _ = V.galerij(G12, _XC, _ZC)
DIEP, _, _ = V.hal("dieptal", _XC, _ZC)
ONDER, _, _ = V.hal("onderdak", _XC, _ZC)


def kol(x, z):
    return int(x) - X0, int(z) - Z0


def vloer_land(x, z):
    i, k = kol(x, z)
    return float(VL[i, k])


def plafond(x, z):
    i, k = kol(x, z)
    return float(CE[i, k])


# ------------------------------------------------------------------ my region (columns): hall 2 + 24 around it + gallery 2-3 + 14 around it
def regio():
    d_hal = edt(~HAL)
    r = HAL | (d_hal <= 24)
    gal = G23M | (edt(~G23M) <= 14)
    _, tt = V.lijnstuk(_XC, _ZC, G23["A"], G23["B"], 0)
    r |= gal & (tt < 1.0)
    # never: Dieptal (+3), Onderdak (+4), gallery 1-2 outside my hall (+3)
    r &= ~binary_dilation(DIEP, iterations=3)
    r &= ~binary_dilation(ONDER, iterations=10)
    r &= ~(binary_dilation(G12M, iterations=14) & ~HAL)     # (gallery 1-2 and its walls are hal1's)
    # the lorrielijn's first rails from hal1's last rail (5234, 63, -2505) into my hall (hal1's request): a 5-wide strip
    r |= (_XC >= 5232) & (_XC < 5237) & (_ZC >= -2512) & (_ZC < -2505)
    # the lorrielijn's last 4 rails up to Dieptal's first rail (5190, 82, -2824) (hal3's request): a 5-wide strip, nothing else
    r |= (_XC >= 5188) & (_XC < 5193) & (_ZC >= -2823) & (_ZC < -2819)
    return r


REGIO = regio()

# ------------------------------------------------------------------ the floor (stand height per hall column)
FL = np.where(HAL, VL, np.nan)
WATERKOL = np.zeros(FL.shape, bool)       # columns that hold lake/pool/canal water (bed = FL)
BEEK = np.zeros(FL.shape, bool)           # the waterfall pool and its stream


def ellips_lok(a0, b0, ra, rb, rot=0.0):
    """mask of a local ellipse (centre a0, b0; half axes ra along a, rb along b)."""
    da, db = _A - a0, _B - b0
    if rot:
        c, s = math.cos(math.radians(rot)), math.sin(math.radians(rot))
        da, db = da * c + db * s, -da * s + db * c
    return (da / ra) ** 2 + (db / rb) ** 2 <= 1


def strook_lok(punten, half):
    """(mask, t-free distance) of a polyline in local (a, b)."""
    best = np.full(_A.shape, 1e9)
    for (a0, b0), (a1, b1) in zip(punten[:-1], punten[1:]):
        x0, z0 = w(a0, b0)
        x1, z1 = w(a1, b1)
        d, _ = V.lijnstuk(_XC, _ZC, (x0, z0), (x1, z1))
        best = np.minimum(best, d)
    return best <= half, best


def terrein():
    """the shores: the land cut the lake off straight on its west side (a 17-block underwater wall under a 64 plateau); here the west
    shore follows a wavy line with a sloping bed and a beach (rising 1 per 3 blocks, never above the land); then the dug water
    (harbour, pool, stream, canal)."""
    global FL
    from ruis10 import sm
    meer_bed = 46 + 16 * sm(.35, .80, RHO + .08 * V.vn(_A, _B, 40, 3))
    bc = 31 + 8 * vnoise(_A, _A * 0 + 7, 30, 5) + 5 * vnoise(_A, _A * 0 + 19, 11, 6, 2)
    west = HAL & (_B > 4) & (RHO < .97)
    bed = np.maximum(meer_bed, 57 - (bc - _B) * .6)
    FL = np.where(west & (_B < bc), np.round(bed), np.where(west, 64, FL))
    meer = HAL & (FL <= MEER)
    d = edt(~meer)
    strand = 56 + np.ceil(d / 3.0)
    droog = HAL & ~meer
    FL = np.where(droog, np.minimum(np.where(west, 64, FL), np.maximum(strand, 57)), FL)
    FL = np.where(droog, np.minimum(FL, np.where(VL <= MEER, 64, VL)), FL)
    # harbour basin at De Duistere Steiger (south tip of the lake)
    haven = HAL & ((np.abs(_XC - 5263.5) / 19.5) ** 4 + (np.abs(_ZC + 2562) / 13.4) ** 4 <= 1)
    FL = np.where(haven, np.minimum(FL, 50), FL)
    # the waterfall pool in front of the west wall (also in front of the inflow grate) and the stream to the lake
    poel = HAL & (((np.abs(_XC - 5145.5) / 10.5) ** 3 + (np.abs(_ZC + 2652.5) / 18.5) ** 3 <= 1) | ((_XC < 5147) & (_ZC > -2668) & (_ZC < -2634)))
    FL = np.where(poel, np.minimum(FL, 51), FL)
    beek, _ = strook_lok(STROOM, 2.6)
    beek &= HAL
    BEEK[:] = beek | poel
    FL = np.where(beek, np.minimum(FL, 53), FL)
    # the open canal from the lake to the Smokkelgeul (the land's cut is a pipe under the shore rock: the boat needs air above)
    kan, _ = kanaal_mask()
    kan &= HAL
    FL = np.where(kan, np.minimum(FL, 50), FL)
    WATERKOL[:] = HAL & (FL <= MEER)


STROOM = [(32, 84), (36, 74), (32, 62), (35, 48), (31, 36), (30, 24)]


def kanaal_lijn():
    """the canal's axis in world (x, z): the land's gully polyline from the lake point to the grate spot (zone10_rooster)."""
    g = BOUWER.tun[1]
    return g["punten"][0], g["punten"][1]


def kanaal_mask(half=3.4):
    a, b = kanaal_lijn()
    d, tt = V.lijnstuk(_XC, _ZC, a, (b[0] + 8, b[1]), 0)
    return (d <= half) & (tt > 0) & (tt < 1.0), d


# ------------------------------------------------------------------ the walking route (half steps): polylines in WORLD (x, z, stand height)
# stand height h: a floor block at floor(h)-1, plus a bottom slab at floor(h) when h has a half
GLIMPAD = [(5245, -2507, 62), (5247, -2518, 61.5), (5251, -2531, 60.5), (5255, -2538, 60)]                       # mouth 1-2 -> the quay
WESTPAD = [(5251, -2543, 60), (5242, -2545, 60), (5232, -2548, 59.5), (5222, -2552, 59), (5206, -2566, 59), (5195, -2590, 59.5), (5186, -2615, 60),
           (5181, -2640, 60), (5179, -2656, 60.5), (5177, -2672, 60.5), (5177, -2690, 60), (5180, -2708, 60), (5184, -2725, 60.5),
           (5189, -2742, 61), (5194, -2758, 62), (5198, -2776, 62)]
OOSTPAD = [(5276, -2542, 60), (5290, -2549, 59.5), (5303, -2562, 58.5), (5309, -2571, 58), (5315, -2580, 58), (5324, -2600, 58), (5329, -2618, 58),
           (5330, -2632, 58)]
PLEIN = (5249, -2548, 5277, -2535, 60)             # De Duistere Steiger's quay square (x0, z0, x1, z1, stand)
RICHEL = (-2554, -2553)                               # the ledge under the piers (z range) ...
RICHEL_X = (5244, 5265)                               # ... from the west beach to the middle pier
PIEREN = [5254, 5263, 5272]                           # x of the three piers (3 wide), north from the quay
PIER_N = -2563                                        # their north end (z)


def pad_profiel(punten, X, Z):
    """per column: distance to the polyline and its height there (linear along the segments)."""
    best = np.full(X.shape, 1e9)
    h = np.zeros(X.shape)
    for (x0, z0, h0), (x1, z1, h1) in zip(punten[:-1], punten[1:]):
        d, tt = V.lijnstuk(X, Z, (x0 + .5, z0 + .5), (x1 + .5, z1 + .5))
        beter = d < best
        best = np.where(beter, d, best)
        h = np.where(beter, h0 + (h1 - h0) * tt, h)
    return best, h


def route_cel(x, z, h, mat="steen", over_water=False):
    i, k = kol(x, z)
    if not (0 <= i < NX and 0 <= k < NZ) or not HAL[i, k]:
        return
    if WATERKOL[i, k] and not over_water:
        return
    oud = O.route.get((x, z))
    if oud is not None and oud[0] >= h:
        return
    O.route[(x, z)] = (h, mat)


def paden():
    """the paved route: centre deepslate tiles, edges polished deepslate, rises as slabs (0.5); a 3-block blend to the ground."""
    # the quay square of the Steiger
    x0, z0, x1, z1, hp = PLEIN
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            hoek = min(x - x0, x1 - x, z - z0, z1 - z)
            if hoek == 0 and (x in (x0, x1) and z in (z0, z1)):
                continue
            route_cel(x, z, hp)
    for punten, breed, brug in ((GLIMPAD, 5.0, False), (WESTPAD, 4.2, True), (OOSTPAD, 3.6, False)):
        d, h = pad_profiel(punten, _XC, _ZC)
        h = np.round(h * 2) / 2
        op = (d <= breed / 2 + .3) & HAL
        for i, k in zip(*np.nonzero(op)):
            route_cel(i + X0, k + Z0, float(h[i, k]), over_water=brug and BEEK[i, k])
        rand = (d > breed / 2 + .3) & (d <= breed / 2 + 3.3) & HAL & ~WATERKOL
        for i, k in zip(*np.nonzero(rand)):
            if (i + X0, k + Z0) in O.route:
                continue
            f = (d[i, k] - breed / 2 - .3) / 3.0
            FL[i, k] = round(h[i, k] + (FL[i, k] - h[i, k]) * f)
    # the three piers, flush with the raised quay (stand 60, decks at 59 over the water)
    for px in PIEREN:
        for x in range(px - 1, px + 2):
            for z in range(PIER_N, z0):
                route_cel(x, z, hp, "hout", over_water=True)
    # the ledge under the piers (stand 57), joined to the west beach
    for x in range(RICHEL_X[0], RICHEL_X[1] + 1):
        for z in range(RICHEL[0], RICHEL[1] + 1):
            i, k = kol(x, z)
            if not WATERKOL[i, k] and FL[i, k] > 57:
                FL[i, k] = 57
    # the smugglers' quay along the south side of the canal
    (ax, az), (bx, bz) = kanaal_lijn()
    d, tt = V.lijnstuk(_XC, _ZC, (ax, az), (bx, bz), 0)
    zijde = (_ZC - (az + (bz - az) * tt)) > 0
    kade = (d > 3.4) & (d <= 9.5) & zijde & (tt > .62) & (tt < .85) & HAL
    for i, k in zip(*np.nonzero(kade)):
        route_cel(i + X0, k + Z0, 58)


def route_fl():
    """the floor of the route cells (not over water: there it is a deck)."""
    for (x, z), (hv, _) in O.route.items():
        i, k = kol(x, z)
        if not WATERKOL[i, k]:
            FL[i, k] = math.ceil(hv)


def leg_route():
    """the route cells into the edit volume: paving (slab on a half) on the floor, air above (4); over water a deck."""
    for (x, z), (hv, mat) in O.route.items():
        y = int(math.floor(hv))
        half = hv - y > .25
        rand = any((x + dx, z + dz) not in O.route for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        if mat == "hout":
            blok, plaat = B_PLANK, B_PLANK_PLAAT
        else:
            blok, plaat = (B_PADRAND, B_RAND_PLAAT) if rand else (B_PAD, B_PAD_PLAAT)
        O.zet(x, y - 1, z, blok)
        if half:
            O.zet(x, y, z, plaat)
        top = y + (1 if half else 0)
        for yy in range(top, top + 4):
            if yy < plafond(x, z) - .5:
                O.leeg(x, yy, z)


def leg_terrein():
    """FL -> the edit volume: rock up to FL-1, water FL..56 in water columns, air from FL (or 57) up to the land's ceiling."""
    ii, kk = np.nonzero(HAL)
    for i, k in zip(ii, kk):
        x, z = i + X0, k + Z0
        fl = FL[i, k]
        vl = VL[i, k]
        if np.isnan(fl):
            continue
        fl = int(fl)
        vl = int(vl)
        nat_water = vl <= MEER
        if fl == vl and not (WATERKOL[i, k] != nat_water):
            continue
        lo = min(fl, vl) - 1
        for y in range(max(lo, Y0), int(max(fl, vl, MEER + 1)) + 1):
            if y < fl:
                O.zet(x, y, z, ROTS)
            elif y <= MEER and WATERKOL[i, k]:
                O.zet(x, y, z, WATER)
            elif y < CE[i, k]:
                O.leeg(x, y, z)

# ================================================================== the places (after leg_terrein / leg_route)
def grond(x, z):
    """stand height of a column after the terrain and the route (None outside the hall)."""
    r = O.route.get((int(x), int(z)))
    if r is not None:
        return r[0]
    i, k = kol(x, z)
    if not (0 <= i < NX and 0 <= k < NZ) or not HAL[i, k]:
        return None
    return float(FL[i, k])


def is_water(x, z):
    i, k = kol(x, z)
    return 0 <= i < NX and 0 <= k < NZ and bool(WATERKOL[i, k])


def vrij(x, z, marge=1):
    """no route cell within marge."""
    for dx in range(-marge, marge + 1):
        for dz in range(-marge, marge + 1):
            if (int(x) + dx, int(z) + dz) in O.route:
                return False
    return True


def boot(x0, z0, lengte=7, soort="smokkel", richting="n"):
    """a moored boat of blocks: hull in the water layer (y 56), a low rim at 57; bow to the north (or east)."""
    hout = {"smokkel": ("dark_oak", "spruce"), "mika": ("polished_andesite", "andesite")}[soort]
    cellen = []
    for a in range(lengte):
        for b in (-1, 0, 1):
            if a in (0, lengte - 1) and b != 0:
                continue
            cellen.append((a, b))
    for (a, b) in cellen:
        x, z = (x0 + b, z0 - a) if richting == "n" else (x0 + a, z0 + b)
        if soort == "mika":
            O.zet(x, MEER, z, S("polished_andesite"))
            rand = (b != 0) or a in (0, lengte - 1)
            if rand:
                O.zet(x, MEER + 1, z, S("andesite_slab", type="bottom", waterlogged=False))
        else:
            O.zet(x, MEER, z, S("dark_oak_planks"))
            rand = (b != 0) or a in (0, lengte - 1)
            if rand:
                O.zet(x, MEER + 1, z, S("spruce_slab", type="bottom", waterlogged=False))
    return [(x0 + b, z0 - a) if richting == "n" else (x0 + a, z0 + b) for (a, b) in cellen]


def bezet(x, z):
    """a structure stands on this route cell: it is no longer part of the walking route (checks)."""
    O.route.pop((int(x), int(z)), None)


def steiger():
    """De Duistere Steiger: a raised quay (stand 60) with its wall into the harbour, three piers on posts (flush with the quay), a
    stone ledge under them (stand 57, reached from the west beach: Ome Scharrel and steentje 4 "under the steiger, between the
    posts"), smuggler boats, crates, the campfire, the dark corner of Schipper Duister, Glimoog's stool; the anchors."""
    x0, z0, x1, z1, hp = PLEIN
    yp = int(hp)
    # the quay wall face into the harbour (deepslate bricks from the bed up to the paving)
    for x in range(x0, x1 + 1):
        if is_water(x, z0 - 1):
            for y in range(int(FL[kol(x, z0 - 1)]), yp - 1):
                O.zet(x, y, z0, S("deepslate_bricks") if (x + y) % 5 else S("cracked_deepslate_bricks"))
    # posts under the piers (every 3 on both edges, never on the ledge), bollards and a lamp post at every head
    for n, px in enumerate(PIEREN):
        for z in range(PIER_N, z0):
            for x in (px - 1, px + 1):
                if (z - PIER_N) % 3 == 0 and is_water(x, z) and not (RICHEL[0] <= z <= RICHEL[1]):
                    for y in range(int(FL[kol(x, z)]), yp - 1):
                        O.zet(x, y, z, B_PAAL)
        O.zet(px - 1, yp, PIER_N, S("spruce_fence"))
        O.zet(px + 1, yp, PIER_N, S("spruce_fence"))
        O.zet(px + 1, yp + 1, PIER_N, S("spruce_fence"))
        O.zet(px + 1, yp + 2, PIER_N, S("lantern", hanging=False, waterlogged=False))
        bezet(px - 1, PIER_N)
        bezet(px + 1, PIER_N)
    # the ledge under the piers (block at 56, stand 57; the decks at 59 leave 57-58 free): from the west beach to the middle pier
    for x in range(RICHEL_X[0], RICHEL_X[1] + 1):
        for z in range(RICHEL[0], RICHEL[1] + 1):
            if is_water(x, z):
                O.zet(x, MEER, z, S("mossy_stone_bricks") if (x * 3 + z) % 4 else S("stone_bricks"))
                for y in range(MEER + 1, yp - 1):
                    O.leeg(x, y, z)
    mid = PIEREN[1]
    for (dx, dz, f) in ((-1, 0, "north"), (1, 1, "east"), (0, 1, "west"), (2, 0, "south"), (-2, 1, "north")):
        O.zet(mid + dx, MEER + 1, RICHEL[0] + dz, S("stone_button", face="floor", facing=f, powered=False))
    O.anker("zone10_steentje_4", mid, MEER + 1, RICHEL[0], "Gelukssteentje 4: onder de steiger, tussen de palen (richel 56, steiger 59 erboven)")
    O.anker("zone10_scharrel", mid - 3, MEER + 1, RICHEL[1], "Ome Scharrel: op de richel onder de steigers")
    O.anker("zone10_kiezel_1", mid + 1, MEER + 1, RICHEL[1], "glimmende kiezel 1 (gl3): op de richel onder de steiger")
    # boats between the piers (hull in the water layer, rim at 57), crates of soup pots, one unlit candle at a stern
    boten = []
    for bx in (PIEREN[0] + 4, PIEREN[1] + 4, PIEREN[2] + 4):
        boten.append(boot(bx, RICHEL[0] - 2, 7))
    for cel in boten:
        (ax, az) = cel[1]
        O.zet(ax, MEER + 1, az - 2, S("barrel", facing="up", open=False))
        O.zet(ax, MEER + 1, az - 4, S("decorated_pot", facing="north", cracked=False, waterlogged=False))
    sx, sz = boten[1][-1]
    O.zet(sx, MEER + 1, sz, S("spruce_fence"))
    O.zet(sx, MEER + 2, sz, S("candle", candles=1, lit=False, waterlogged=False))
    # stacks of crates and barrels on the quay (the south-east corner and the south-west corner)
    for (x, z, s_) in ((x1 - 1, z1 - 1, "barrel"), (x1 - 2, z1 - 1, "barrel"), (x1 - 1, z1 - 2, "barrel"), (x1 - 1, z1 - 1, "barrel2"),
                       (x0 + 6, z1 - 1, "barrel"), (x0 + 7, z1 - 1, "kist")):
        y = yp if s_ != "barrel2" else yp + 1
        O.zet(x, y, z, S("barrel", facing="up", open=False) if s_.startswith("barrel") else S("spruce_planks"))
        bezet(x, z)
    # Duister's dark corner: a low dark-oak lean-to at the west end of the quay (no light in it)
    dx0, dz0 = x0 + 1, z1 - 5
    for x in range(dx0, dx0 + 4):
        for z in range(dz0, dz0 + 4):
            if x in (dx0, dx0 + 3) and z in (dz0, dz0 + 3):
                for y in (yp, yp + 1, yp + 2):
                    O.zet(x, y, z, S("dark_oak_log", axis="y"))
                bezet(x, z)
            O.zet(x, yp + 3, z, S("dark_oak_slab", type="bottom", waterlogged=False))
    O.zet(dx0, yp, dz0 + 1, S("barrel", facing="up", open=False))
    bezet(dx0, dz0 + 1)
    O.anker("zone10_duister", dx0 + 2, yp, dz0 + 2, "Schipper Duister: in het donker onder het afdakje van de steiger")
    # Glimoog's stool at the head of the east pier, his fishing spot
    gx = PIEREN[2]
    O.zet(gx - 1, yp, PIER_N + 1, S("guhs:paddenstoelkrukje"))
    bezet(gx - 1, PIER_N + 1)
    O.anker("zone10_glimoog", gx, yp, PIER_N + 1, "Visser Glimoog: op de kop van de oostelijke steiger")
    O.anker("zone10_vis_steiger", gx, yp, PIER_N + 2, "visplek De Duistere Steiger (glimvis): de oostelijke steiger")
    # the campfire with log benches (east half of the quay square)
    kx, kz = x0 + 21, z1 - 4
    O.zet(kx, yp, kz, S("campfire", facing="north", lit=True, signal_fire=False, waterlogged=False))
    O.anker("zone10_kampvuur_steiger", kx, yp, kz, "kampvuurblok De Duistere Steiger")
    bezet(kx, kz)
    for (bx, bz, ax) in ((kx - 2, kz, "z"), (kx + 2, kz, "z"), (kx, kz - 2, "x")):
        O.zet(bx, yp, bz, S("stripped_spruce_log", axis=ax))
        bezet(bx, bz)
    # the sign at the entrance
    O.bord(x0 + 10, yp, z1, ["DE DUISTERE", "STEIGER", "Licht uit,", "graag."], rot=8)
    bezet(x0 + 10, z1)
    O.anker("zone10_steiger", (x0 + x1) // 2, yp, (z0 + z1) // 2 + 1, "De Duistere Steiger: midden van het kadeplein")
    O.anker("zone10_glimvis_1", PIEREN[0], yp, PIER_N + 1, "glimvis 1 (gl1): kop van de westelijke steiger")
    O.anker("zone10_glimvis_2", PIEREN[1], yp, PIER_N + 1, "glimvis 2 (gl1): kop van de middelste steiger")


def kleine_steiger(x, z, dx, dz, n, naam=None):
    """a small landing (3 wide, stand 58 = planks at 57) from the shore into the water, direction (dx, dz), n blocks."""
    for s_ in range(n):
        for q in (-1, 0, 1):
            cx, cz = x + dx * s_ + (q if dz else 0), z + dz * s_ + (q if dx else 0)
            O.route[(cx, cz)] = (58, "hout")
            if is_water(cx, cz) and s_ % 3 == 2 and q != 0:
                for y in range(int(FL[kol(cx, cz)]), 57):
                    O.zet(cx, y, cz, B_PAAL)
    return x + dx * (n - 1), z + dz * (n - 1)


def eiland():
    """Het Vleermuizeneiland: a rock arch (the colony), a nest on the ground (steentje 5), a landing toward the steiger, a stair up."""
    cx, cz = 5259, -2657
    top = grond(cx, cz)
    # the arch: a half ring of rock (radius 9, 15 high, 3 thick), its plane along NE-SW
    u = (math.cos(math.radians(35)), math.sin(math.radians(35)))
    for t in np.linspace(0, math.pi, 120):
        px, pz = cx + u[0] * 9 * math.cos(t), cz + u[1] * 9 * math.cos(t)
        py = top - 1 + 15 * math.sin(t)
        for ox in (-1, 0, 1):
            for oz in (-1, 0, 1):
                for oy in (-1, 0, 1):
                    if ox * ox + oz * oz + oy * oy <= 2:
                        O.zet(round(px + ox), round(py + oy), round(pz + oz), ROTS)
    # moss and glow on the arch's top, nests under it
    for t in np.linspace(.25 * math.pi, .75 * math.pi, 14):
        px, pz = cx + u[0] * 9 * math.cos(t), cz + u[1] * 9 * math.cos(t)
        py = top - 1 + 15 * math.sin(t)
        O.zet(round(px), round(py) + 2, round(pz), GLOEI["mos"])
        O.zet(round(px), round(py) - 2, round(pz), S("brown_wool") if int(t * 10) % 3 else GLOEI["blad_c"])
    # the legs stand in the island: fill below the arch ends down to the ground
    for sgn in (-1, 1):
        lx, lz = round(cx + u[0] * 9 * sgn), round(cz + u[1] * 9 * sgn)
        g = grond(lx, lz) or top
        for y in range(int(g) - 1, int(top) + 1):
            for ox in (-1, 0, 1):
                for oz in (-1, 0, 1):
                    O.zet(lx + ox, y, lz + oz, ROTS)
    # the nest on the ground (hay ring with an opening, brown carpet inside): steentje 5
    nx, nz = cx - 4, cz + 4
    g = int(grond(nx, nz))
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            r = max(abs(dx), abs(dz))
            if r == 2 and not (dz == 2 and dx == 0):
                O.zet(nx + dx, g, nz + dz, S("hay_block", axis="y") if (dx + dz) % 2 else S("brown_wool"))
            elif r < 2:
                O.zet(nx + dx, g, nz + dz, S("brown_carpet"))
    O.anker("zone10_steentje_5", nx, g, nz, "Gelukssteentje 5: in het nest op het Vleermuizeneiland")
    def gy(x, z):
        return int(math.ceil(grond(x, z)))
    O.anker("zone10_vlerk", cx + 1, gy(cx + 1, cz - 1), cz - 1, "Moeder Vlerk: onder de rotsboog (de kolonie)")
    O.anker("zone10_ploeter", cx + 3, gy(cx + 3, cz + 6), cz + 6, "Ploeter: bij de trap van het eiland, met haar lampje")
    O.zet(cx + 4, gy(cx + 4, cz + 7), cz + 7, S("spruce_fence"))
    O.zet(cx + 4, gy(cx + 4, cz + 7) + 1, cz + 7, S("lantern", hanging=False, waterlogged=False))
    O.anker("zone10_vleermuiseiland", cx, gy(cx, cz + 3), cz + 3, "Het Vleermuizeneiland: midden, onder de boog")
    return cx, cz, top


def eiland_route():
    """(plan phase) the landing on the south side of the island and a half-step path up to its top."""
    cx, cz = 5259, -2657
    top = float(FL[kol(cx, cz)])
    # find the south shore of the island
    z = cz
    while not is_water(cx + 1, z):
        z += 1
    ex, ez = kleine_steiger(cx + 1, z, 0, 1, 7)
    # path up: from the landing root (58) to the top
    d = top - 58
    n = int(d * 2)
    for s_ in range(n + 2):
        h = min(top, 58 + .5 * s_)
        for q in (-1, 0, 1):
            route_cel(cx + 1 + q, z - 1 - s_, h)
    O.anker("zone10_vis_eiland", ex, 58, ez, "visplek het Vleermuizeneiland: de kop van de aanlegsteiger")
    O.anker("zone10_glimvis_5", ex - 1, 58, ez - 1, "glimvis 5 (gl1): aanlegsteiger van het eiland")


def rietje_en_rotspunt():
    """the reed islet with glimzwammen; the rock point with the old smuggler's post."""
    for x in range(5280, 5299):
        for z in range(-2601, -2582):
            g = grond(x, z)
            if g is None or is_water(x, z) or g < 57:
                continue
            h = hash3(x, 5, z, 41)
            if h < .45:
                O.zet(x, int(g), z, S("guhs:bloesemmeertje_riet", half="lower"))
                O.zet(x, int(g) + 1, z, S("guhs:bloesemmeertje_riet", half="upper"))
            elif h < .6:
                O.zet(x, int(g), z, S("guhs:glimpaddenstoel"))
            elif h < .8:
                O.zet(x, int(g), z, S("tall_grass", half="lower"))
                O.zet(x, int(g) + 1, z, S("tall_grass", half="upper"))
    px, pz = 5271, -2721
    g = None
    for r in range(0, 6):
        for dx in range(-r, r + 1):
            for dz in range(-r, r + 1):
                q = grond(px + dx, pz + dz)
                if q is not None and not is_water(px + dx, pz + dz) and (g is None or q > g[0]):
                    g = (q, px + dx, pz + dz)
        if g:
            break
    if g:
        y, px, pz = int(g[0]), g[1], g[2]
        for yy in range(y, y + 10):
            O.zet(px, yy, pz, S("dark_oak_log", axis="y"))
        for q in (-1, 1, 2):
            O.zet(px + q, y + 8, pz, S("dark_oak_fence"))
        O.zet(px + 2, y + 7, pz, S("iron_chain", axis="y", waterlogged=False))
        O.zet(px + 2, y + 6, pz, S("iron_chain", axis="y", waterlogged=False))
        O.zet(px - 1, y, pz, S("barrel", facing="up", open=False))


# ------------------------------------------------------------------ Het Zwammenwoud
ZWAM = {
    "cyaan": dict(hoed=GLOEI["cyaan"], steel=S("guhs:geestpaddenstoel_steel", axis="y"), rand=GLOEI["blad_c"], onder=S("warped_wart_block")),
    "roze": dict(hoed=GLOEI["roze"], steel=S("stripped_crimson_stem", axis="y"), rand=GLOEI["lila"], onder=S("nether_wart_block")),
    "rood": dict(hoed=S("red_mushroom_block", north=True, east=True, south=True, west=True, up=True, down=True), steel=S("mushroom_stem", north=True, east=True, south=True, west=True, up=True, down=True),
                 rand=GLOEI["oker"], onder=S("brown_mushroom_block", north=False, east=False, south=False, west=False, up=False, down=False)),
    "donker": dict(hoed=S("warped_wart_block"), steel=S("crimson_hyphae", axis="y"), rand=GLOEI["zee"], onder=S("warped_wart_block")),
}


def reuzenzwam(x, z, H, R, soort):
    """a giant mushroom of blocks: a stem (1 or a plus of 5), a domed cap of radius R with a glowing rim underneath."""
    g = grond(x, z)
    if g is None:
        return False
    g = int(g)
    z_ = ZWAM[soort]
    dik = R >= 6
    for y in range(g - 1, g + H):
        for (dx, dz) in ([(0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)] if dik else [(0, 0)]):
            O.zet(x + dx, y, z + dz, z_["steel"] if y >= g else ROTS)
    yo = g + H
    hc = max(2, int(R * .45))
    for dx in range(-R, R + 1):
        for dz in range(-R, R + 1):
            r = math.hypot(dx, dz)
            if r > R + .3:
                continue
            yt = yo + int(round(hc * (1 - (r / (R + .3)) ** 2)))
            yb = yo - (1 if r > R - 1.3 else 0)
            for y in range(yb, yt + 1):
                O.zet(x + dx, y, z + dz, z_["hoed"])
            if r > R - 1.3:
                O.zet(x + dx, yb, z + dz, z_["rand"])
            elif not (dik and abs(dx) + abs(dz) <= 1):
                O.zet(x + dx, yo, z + dz, z_["onder"])
    return True


def zwammenwoud():
    """giant mushrooms (blue, pink, red, dark) on the north-west shore and a few round the lake; fallen stems (zwamhout);
    Kweekster Dauwtje's clearing, the spore-pot spots, glimzwammen, a landing; the anchors."""
    rng = np.random.default_rng(1007)
    gezet = []
    soorten = ["cyaan", "roze", "cyaan", "rood", "donker", "roze", "cyaan", "donker"]
    kand = []
    for _ in range(1400):
        x = int(rng.uniform(5150, 5232))
        z = int(rng.uniform(-2770, -2680))
        kand.append((x, z, 1.0))
    for _ in range(500):     # a few elsewhere round the lake (south-west and east shore, as in the render)
        x = int(rng.uniform(5160, 5340))
        z = int(rng.uniform(-2700, -2560))
        if (x > 5280 and -2675 < z < -2615) or math.hypot(x - 5259, z + 2657) < 24 or math.hypot(x - 5289, z + 2592) < 12:
            continue          # not at the canal, the smugglers' quay, the island, the reed islet
        kand.append((x, z, .25))
    n = 0
    for (x, z, kans) in kand:
        if rng.random() > kans:
            continue
        g = grond(x, z)
        if g is None or is_water(x, z) or g > 62.5:
            continue
        i, k = kol(x, z)
        if RHO[i, k] > .9 or BEEK[i, k]:
            continue
        groot = rng.random() < .55
        R = int(rng.integers(6, 10)) if groot else int(rng.integers(3, 6))
        H = int(rng.integers(14, 26)) if groot else int(rng.integers(5, 10))
        # the cap must fit under the ceiling, the stem never on the route, other mushrooms apart
        if plafond(x, z) < g + H + R * .5 + 4:
            continue
        if not vrij(x, z, 3):
            continue
        if any(math.hypot(x - a, z - b) < (R + r2) * .9 + 2 for (a, b, r2) in gezet):
            continue
        if any(not vrij(x + dx, z + dz, 0) and g + H < (grond(x + dx, z + dz) or 0) + 5
               for dx in range(-R, R + 1, 2) for dz in range(-R, R + 1, 2)):
            continue             # a cap low over the route
        soort = soorten[n % len(soorten)]
        if reuzenzwam(x, z, H, R, soort):
            gezet.append((x, z, R))
            n += 1
        if n >= 34:
            break
    # small glowing mushrooms (no-tick block) in groups near the path
    for (x, z, R) in gezet:
        for q in range(4):
            a = rng.uniform(0, 6.28)
            px, pz = int(x + math.cos(a) * (R + 1.5)), int(z + math.sin(a) * (R + 1.5))
            g = grond(px, pz)
            if g is not None and not is_water(px, pz) and vrij(px, pz, 0):
                O.zet(px, int(g), pz, S("guhs:glimpaddenstoel"))
    # fallen stems = zwamhout (Houthakken)
    for (x, z, L, ax) in ((5160, -2722, 9, "x"), (5166, -2740, 8, "z"), (5205, -2752, 7, "x")):
        for s_ in range(L):
            cx, cz = (x + s_, z) if ax == "x" else (x, z + s_)
            g = grond(cx, cz)
            if g is None or not vrij(cx, cz, 0):
                continue
            O.zet(cx, int(g), cz, S("crimson_stem", axis=ax))
            if s_ in (1, L - 2):
                O.zet(cx, int(g) + 1, cz, S("guhs:glimpaddenstoel"))
    O.anker("zone10_hout_zwamhout", 5163, int(grond(5163, -2724) or 60), -2724, "Houthakken (zwamhout): bij de omgevallen stelen")
    # Dauwtje's clearing next to the path: a stool, pots, a ring of glow moss in the ground
    dx0, dz0 = 5168, -2700
    for dx in range(-3, 4):
        for dz in range(-3, 4):
            if dx * dx + dz * dz <= 10 and vrij(dx0 + dx, dz0 + dz, 0):
                g = grond(dx0 + dx, dz0 + dz)
                if g is not None and dx * dx + dz * dz >= 7:
                    O.zet(dx0 + dx, int(g) - 1, dz0 + dz, GLOEI["mos"])
    g = int(grond(dx0, dz0))
    O.zet(dx0 - 2, g, dz0 - 1, S("guhs:paddenstoelkrukje"))
    O.zet(dx0 + 2, g, dz0 + 1, S("potted_crimson_fungus"))
    O.zet(dx0 + 2, g, dz0 + 2, S("potted_warped_fungus"))
    O.anker("zone10_dauwtje", dx0, g, dz0, "Kweekster Dauwtje: haar open plek in het Zwammenwoud")
    O.anker("zone10_zwammenwoud", dx0 + 6, int(grond(dx0 + 6, dz0) or g), dz0, "Het Zwammenwoud: aan het pad, bij Dauwtje")
    # the spore-pot spots (gl2) and glimzwam finds: on free ground in the wood
    plekken = []
    for _ in range(4000):
        x, z = int(rng.uniform(5155, 5228)), int(rng.uniform(-2765, -2685))
        g = grond(x, z)
        if g is None or is_water(x, z) or not vrij(x, z, 1) or g > 62:
            continue
        if O.get(x, int(g), z) != 0 or O.get(x, int(g) + 1, z) != 0:
            continue
        if any(math.hypot(x - a, z - b) < R + 2 for (a, b, R) in gezet):
            continue
        if any(math.hypot(x - a, z - b) < 9 for (a, b) in plekken):
            continue
        plekken.append((x, z))
        if len(plekken) >= 9:
            break
    for n_, (x, z) in enumerate(plekken):
        g = int(grond(x, z))
        if n_ < 4:
            O.anker(f"zone10_sporenpot_{n_ + 1}", x, g, z, f"sporenpotje {n_ + 1} (gl2): vrije grond in het Zwammenwoud")
            O.zet(x + 1, g - 1, z, GLOEI["mos"])
        else:
            O.anker(f"zone10_glimzwam_{n_ - 3}", x, g, z, f"glimzwam {n_ - 3} (vondst): in het Zwammenwoud")
            O.zet(x, g - 1, z + 1, GLOEI["mos"])
    return gezet


def woud_route():
    """(plan phase) the landing of the wood on the lake (boats: steiger, eiland, Zwammenwoud, waterval)."""
    z = -2718
    x = 5180
    while x < 5260 and not is_water(x, z):
        x += 1
    # a path from the west path to the landing
    hx = 5183
    h0 = max(O.route.get((hx, z + q), (60.0, ""))[0] for q in (-1, 0, 1))
    for xx in range(hx + 1, x):
        for q in (-1, 0, 1):
            route_cel(xx, z + q, max(58.0, h0 - .5 * ((xx - hx) // 2)))
    ex, ez = kleine_steiger(x, z, 1, 0, 6)
    O.anker("zone10_vis_woud", ex, 58, ez, "visplek Zwammenwoud: kop van de aanlegsteiger")
    O.anker("zone10_glimvis_3", ex - 1, 58, ez + 1, "glimvis 3 (gl1): aanlegsteiger Zwammenwoud")


# ------------------------------------------------------------------ the waterfall, the hollow, De Druppelrand, the inflow grate
WV_X = 5138                    # the curtain plane (x); the cliff face is WV_X - 1
WV_Z = (-2663, -2659)          # the curtain's width (z)
WV_TOP = 96


def waterval():
    # the grotto in front of the cliff: a rough niche (deepest and highest at the curtain, lower toward the hall and the sides)
    for x in range(WV_X - 1, 5152):
        for z in range(-2674, -2647):
            i, k = kol(x, z)
            dz = abs(z - (WV_Z[0] + WV_Z[1]) / 2)
            rand_x = 5146 + 3 * vnoise(x * 0 + 3, z, 7, 71) - dz * .35
            if x > rand_x and x > WV_X:
                continue
            g = FL[i, k] if HAL[i, k] else np.nan
            lo = MEER + 1 if (HAL[i, k] and WATERKOL[i, k]) else (int(g) if not np.isnan(g) else 57)
            top = int(WV_TOP + 2 * vnoise(x, z, 5, 77) - max(0, x - WV_X) * .9 - dz * .7)
            if x == WV_X - 1 and not (WV_Z[0] <= z <= WV_Z[1]):
                continue             # the cliff face stays rock (except the hollow's mouth below)
            for y in range(lo, top):
                if y < 57 + 4 or x >= WV_X:
                    O.leeg(x, y, z)
            if not HAL[i, k] and x >= WV_X:
                O.zet(x, 56, z, ROTS)
    # the curtain (no-tick waterfall block) from the notch to the pool; the notch in the cliff filled with it too
    for z in range(WV_Z[0], WV_Z[1] + 1):
        for y in range(MEER + 1, WV_TOP):
            O.zet(WV_X, y, z, S("guhs:pp_waterval", voet=(y <= MEER + 2)))
        for x in range(WV_X - 3, WV_X):
            for y in range(WV_TOP - 4, WV_TOP - 1):
                O.zet(x, y, z, S("guhs:pp_waterval", voet=False))
    # glow moss and glowing leaves on the cliff face beside the curtain (wet rock)
    for z in range(-2672, -2649):
        for y in range(59, WV_TOP - 2):
            if WV_Z[0] - 1 <= z <= WV_Z[1] + 1:
                continue
            h = float(hash3(WV_X - 1, y, z, 91))
            if h < .16:
                O.zet(WV_X - 1, y, z, GLOEI["mos"] if h < .11 else GLOEI["blad_c"])
    # light from below: froglights and sea lanterns in the pool bed under the curtain
    for z in range(-2666, -2657):
        for x in range(WV_X, WV_X + 5):
            if is_water(x, z) and (x + z) % 2 == 0:
                O.zet(x, int(FL[kol(x, z)]) - 1, z, GLOEI["zee"] if (x * 7 + z) % 3 else GLOEI["lila"])
    # the hollow behind the curtain (x 5130..WV_X-1, stand 57), the smugglers' old store: treasure + steentje 6
    for x in range(5130, WV_X):
        for z in range(-2665, -2658):
            for y in range(MEER + 1, MEER + 5):
                O.leeg(x, y, z)
            O.zet(x, MEER, z, S("mossy_cobblestone") if (x + z) % 3 else S("cobbled_deepslate"))
    for z in range(WV_Z[0], WV_Z[1] + 1):
        O.zet(WV_X - 1, MEER, z, WATER)
    O.zet(5130, 57, -2665, S("barrel", facing="up", open=False))
    O.zet(5131, 57, -2665, S("barrel", facing="up", open=False))
    O.zet(5130, 58, -2665, S("barrel", facing="up", open=False))
    O.zet(5130, 57, -2659, S("decorated_pot", facing="east", cracked=True, waterlogged=False))
    O.zet(5133, 60, -2665, S("cobweb"))
    O.zet(5134, 57, -2659, S("lantern", hanging=False, waterlogged=False))
    O.anker("zone10_schat_waterval", 5131, 57, -2662, "schat 1: achter de waterval, in de oude smokkelholte")
    O.anker("zone10_steentje_6", 5133, 57, -2664, "Gelukssteentje 6: achter de waterval")
    O.anker("zone10_waterval_holte", 5134, 57, -2662, "de holte achter de waterval (gl4)")
    # the stair inside the rock up to De Druppelrand: four flights of 9 (west, east, west, east), 2 wide, landings at both ends
    # landings: west end (x 5119..5120) at 66 and 84, east end (x 5130..5131) at 75 and 93
    for (xl, yl) in ((5120, 66), (5130, 75), (5120, 84), (5130, 93)):
        for x in (xl - 1, xl, xl + 1) if xl == 5120 else (xl, xl + 1):
            for z in range(-2666, -2660):
                O.zet(x, yl - 1, z, S("polished_deepslate"))
                for y in range(yl, yl + 4):
                    O.leeg(x, y, z)
        O.zet(xl, yl + 3, -2663, S("light", level=14, waterlogged=False))
    vluchten = [(-2662, 5129, -1, 57), (-2666, 5121, 1, 66), (-2662, 5129, -1, 75), (-2666, 5121, 1, 84)]
    for (zv, xs, dx, y0) in vluchten:
        for s_ in range(9):
            x = xs + dx * s_
            yb = y0 + s_
            for z in (zv, zv + 1):
                O.zet(x, yb, z, S("deepslate_tile_stairs", facing="west" if dx < 0 else "east", half="bottom", shape="straight", waterlogged=False))
                for y in range(yb + 1, yb + 5):
                    O.leeg(x, y, z)
            if s_ % 4 == 1:
                O.zet(x, yb + 4, zv, S("light", level=12, waterlogged=False))
    # the hollow -> first flight: the floor at 57 joins the first step (stand 58)
    # the corridor at 93 to the cliff and the balcony (De Druppelrand) beside the waterfall's notch
    for x in range(5132, WV_X + 2):
        for z in (-2666, -2665):
            O.zet(x, 92, z, S("polished_deepslate"))
            for y in range(93, 96):
                O.leeg(x, y, z)
    for x in (WV_X, WV_X + 1):
        for z in (-2667, -2664):
            O.zet(x, 93, z, S("deepslate_brick_wall"))
    for z in (-2666, -2665):
        O.zet(WV_X + 2, 92, z, S("polished_deepslate_slab", type="top", waterlogged=False))
        O.zet(WV_X + 2, 93, z, S("deepslate_brick_wall"))
    O.zet(WV_X + 1, 92, -2667, S("polished_deepslate"))
    O.zet(WV_X + 1, 92, -2664, S("polished_deepslate"))
    O.anker("zone10_druppelrand", WV_X, 93, -2665, "De Druppelrand: balkonnetje naast de waterval (trap achter het water)")
    # the inflow grate: a frame round the exposed bars, the river seeping through as thin curtains into the pool
    for y in range(56, 68):
        for z in (-2649, -2635):
            O.zet(5134, y, z, S("deepslate_bricks") if y % 4 else S("chiseled_deepslate"))
    for z in range(-2649, -2634):
        O.zet(5134, 67, z, S("deepslate_bricks"))
        O.zet(5134, 68, z, S("polished_deepslate"))
    for (dz, s_) in ((-1, "polished_blackstone"), (0, "polished_blackstone"), (1, "polished_blackstone"), (-2, "chiseled_deepslate"),
                     (2, "chiseled_deepslate")):
        O.zet(5135, 68 + (1 if abs(dz) == 2 else 0), -2642 + dz, S(s_))
    for z in (-2646, -2643, -2640, -2637):
        for y in range(MEER + 1, 62):
            O.zet(5134, y, z, S("guhs:pp_waterval", voet=(y == MEER + 1)))
    O.anker("zone10_waterval", 5148, int(math.ceil(grond(5148, -2672) or 58)), -2672, "de waterval: oever van de poel (aanleg bootjes, vissen)")
    O.anker("zone10_glimvis_4", 5154, int(math.ceil(grond(5154, -2673) or 58)), -2673, "glimvis 4 (gl1): aan de poel onder de waterval")
    O.anker("zone10_kiezel_3", 5145, int(math.ceil(grond(5145, -2674) or 58)), -2674, "glimmende kiezel 3 (gl3): bij de waterval")
    O.anker("zone10_vis_waterval", 5150, int(math.ceil(grond(5150, -2672) or 58)), -2672, "visplek onder de waterval (glimvis, grotbaars, roosterpaling)")


def waterval_route():
    """(plan phase) a path from the west path round the pool to its north shore (the landing spot, fishing)."""
    d, h = pad_profiel([(5176, -2680, 60.5), (5166, -2678, 59.5), (5156, -2675, 58.5), (5147, -2673, 58)], _XC, _ZC)
    op = (d <= 1.8) & HAL & ~WATERKOL
    for i, k in zip(*np.nonzero(op)):
        route_cel(i + X0, k + Z0, float(np.round(h[i, k] * 2) / 2))


# ------------------------------------------------------------------ the canal to the Smokkelgeul, the smugglers' quay, the Mika patrol boat
def kanaal():
    (ax, az), (bx, bz) = kanaal_lijn()
    rx, ry, rz = 5344, 57, -2642          # zone10_rooster (land, fixed): free water/air, the per-player grate is drawn elsewhere
    # open the mouth through the hall's edge to the tunnel (air 57..60 as the tunnel; the land left rock there)
    d, tt = V.lijnstuk(_XC, _ZC, (ax, az), (bx + 4, bz), 0)
    m = (d <= 3.4) & (tt > .5) & ~HAL & REGIO & (_XC < rx + 6)
    for i, k in zip(*np.nonzero(m)):
        x, z = i + X0, k + Z0
        for y in range(50, MEER + 1):
            O.zet(x, y, z, WATER)
        O.zet(x, 49, z, S("deepslate"))
        for y in range(MEER + 1, 61):
            O.leeg(x, y, z)
    # the portal frame on the wall face: pillars, a lintel, the bowl of Nogdieper above it (the opening stays free)
    for z in range(-2647, -2636):
        O.zet(5346, 61, z, S("deepslate_bricks"))
        O.zet(5346, 62, z, S("polished_deepslate"))
    for z in (-2647, -2637):
        for y in range(52, 62):
            O.zet(5346, y, z, S("chiseled_deepslate") if y % 3 == 0 else S("deepslate_bricks"))
    for (dz, dy) in ((-2, 1), (-1, 0), (0, 0), (1, 0), (2, 1)):
        O.zet(5345, 63 + dy, -2642 + dz, S("polished_blackstone"))
    O.zet(5345, 63, -2642, S("chiseled_polished_blackstone"))
    # the quay edge into the canal, bollards on its edge row
    d, tt = V.lijnstuk(_XC, _ZC, (ax, az), (bx, bz), 0)
    zijde = (_ZC - (az + (bz - az) * tt)) > 0
    rand = (d > 3.4) & (d <= 4.6) & zijde & (tt > .62) & (tt < .85) & HAL
    for i, k in zip(*np.nonzero(rand)):
        x, z = i + X0, k + Z0
        for y in range(50, 57):
            O.zet(x, y, z, S("deepslate_bricks"))
        if (x % 5) == 0:
            O.zet(x, 58, z, S("spruce_fence"))
            bezet(x, z)
    # crates on the quay's back row, a soul lantern (cold light: the grey of the Mika patrol)
    for x in (5326, 5327, 5334):
        z = int(round(az + (bz - az) * (x - ax) / (bx - ax))) + 8
        if (x, z) in O.route:
            O.zet(x, 58, z, S("barrel", facing="up", open=False))
            bezet(x, z)
    O.zet(5331, 58, -2633, S("spruce_fence"))
    bezet(5331, -2633)
    O.zet(5331, 59, -2633, S("soul_lantern", hanging=False, waterlogged=False))
    O.bord(5338, 58, -2635, ["VERBODEN", "TE VAREN.", "Op last van", "de Duim."], rot=8)
    bezet(5338, -2635)
    # the smuggler boat's start: on the canal at the quay (the verhaal slice's ride starts here)
    O.anker("zone10_smokkelboot_rooster", 5336, 57, -2643, "start van de smokkelboot: op het kanaal aan de smokkelkade (vlak voor het rooster)")
    # the boat's track (verhaal: Banen ride quay -> De Uitmond): the bends and level changes of the gully, in order, mid-channel,
    # at the water (the first air above it; in the siphon the water itself); the land's tunnel is straight from the grate to De Uitmond
    for n_, (x, y, z, wat) in enumerate(((5336, 57, -2643, "start aan de smokkelkade"), (5348, 57, -2641, "het rooster (de bocht in de wand)"),
                                         (5528, 57, -2639, "voor de sifon (water tot 56, lucht 57-60)"),
                                         (5544, 56, -2638, "in de sifon (water tot de rots, geen lucht)"),
                                         (5560, 63, -2638, "na de sifon (water tot 62, lucht 63-66)"),
                                         (5726, 63, -2635, "de mond onder de overhang bij De Uitmond"))):
        O.anker(f"zone10_geul_{n_ + 1}", x, y, z, f"smokkelgeul punt {n_ + 1}: {wat}")
    O.anker("zone10_smokkelkade", 5332, 58, -2637, "De smokkelkade: hier stap je in de smokkelboot (gl6)")
    # the Mika patrol boat (grey) moored west of the quay, on the lake; the letter "vingerhoed" lies on it
    cel = boot(5294, -2661, 9, "mika", richting="o")
    O.zet(5298, MEER + 1, -2661, S("iron_bars"))
    O.zet(5298, MEER + 2, -2661, S("iron_bars"))
    O.zet(5298, MEER + 3, -2661, S("lightning_rod", facing="up", powered=False, waterlogged=False))
    O.anker("zone10_brief_vingerhoed", 5296, MEER + 1, -2661, "brief vingerhoed: op de Mika-patrouilleboot bij de kanaalmond")
    O.anker("zone10_kiezel_2", 5333, 58, -2635, "glimmende kiezel 2 (gl3): op de smokkelkade")


# ------------------------------------------------------------------ light
def lampjes():
    """mushroom lamps along the paths (stem 2 + a 3x3 glowing cap), every ~13 blocks, alternating sides."""
    for punten, breed in ((GLIMPAD, 5.0), (WESTPAD, 4.2), (OOSTPAD, 3.6)):
        acc = 0.0
        kant = 1
        for (x0, z0, h0), (x1, z1, h1) in zip(punten[:-1], punten[1:]):
            L = math.hypot(x1 - x0, z1 - z0)
            ux, uz = (x1 - x0) / L, (z1 - z0) / L
            t = 0.0
            while t < L:
                if acc >= 13:
                    acc = 0.0
                    kant = -kant
                    off = breed / 2 + 2.2
                    px, pz = int(round(x0 + ux * t - uz * off * kant)), int(round(z0 + uz * t + ux * off * kant))
                    g = grond(px, pz)
                    if g is not None and not is_water(px, pz) and vrij(px, pz, 1) and O.get(px, int(g), pz) in (0, LUCHT):
                        g = int(g)
                        O.zet(px, g, pz, S("guhs:geestpaddenstoel_steel", axis="y"))
                        O.zet(px, g + 1, pz, S("guhs:geestpaddenstoel_steel", axis="y"))
                        for dx in (-1, 0, 1):
                            for dz in (-1, 0, 1):
                                O.zet(px + dx, g + 2, pz + dz, GLOEI["cyaan"] if abs(dx) + abs(dz) < 2 else GLOEI["blad_c"])
                        O.zet(px, g + 3, pz, GLOEI["cyaan"])
                    else:
                        acc = 11.0
                step = .5
                t += step
                acc += step


def glimvissen():
    """glowing fish = sea pickles (no tick) on the lake bed: schools at the fishing spots, a light trail from the steiger to the island."""
    rng = np.random.default_rng(56)

    def pickle(x, z, n=4):
        if not is_water(x, z):
            return
        b = int(FL[kol(x, z)])
        if b >= MEER:
            return
        if O.get(x, b, z) not in (0, WATER):
            return
        O.zet(x, b, z, S("sea_pickle", pickles=n, waterlogged=True))

    # the trail (Ploeter's lamp: the fish follow it) from the piers round to the island's landing
    spoor = [(5263, -2566), (5276, -2580), (5286, -2600), (5284, -2620), (5274, -2636), (5262, -2643)]
    for (x0, z0), (x1, z1) in zip(spoor[:-1], spoor[1:]):
        L = math.hypot(x1 - x0, z1 - z0)
        for t in np.arange(0, L, 2.5):
            x, z = int(round(x0 + (x1 - x0) * t / L)), int(round(z0 + (z1 - z0) * t / L))
            pickle(x + int(rng.integers(-1, 2)), z + int(rng.integers(-1, 2)), int(rng.integers(2, 5)))
    O.anker("zone10_lichtspoor", 5274, MEER + 1, -2636, "het lichtspoor van de glimvissen (hq02): op het water, eind van het spoor bij het eiland")
    # schools at the fishing spots and here and there
    for (cx, cz, n) in ((5272, -2566, 12), (5262, -2643, 10), (5150, -2662, 10), (5232, -2718, 10), (5300, -2700, 6), (5240, -2600, 8),
                        (5225, -2680, 6), (5305, -2630, 6)):
        for _ in range(n):
            pickle(cx + int(rng.integers(-4, 5)), cz + int(rng.integers(-4, 5)), int(rng.integers(1, 5)))
    # deep in the lake: a few glowing stones (verdant/pearlescent froglight) as resting fish
    for _ in range(40):
        x, z = int(rng.uniform(5210, 5320)), int(rng.uniform(-2730, -2570))
        if is_water(x, z) and FL[kol(x, z)] <= 50:
            O.zet(x, int(FL[kol(x, z)]) - 1, z, GLOEI["groen"] if rng.random() < .5 else GLOEI["lila"])


KAT = ["..c.c.c..",
       "..ccccc..",
       "c.......c",
       "cc.....cc",
       "c..o.o..c",
       "c...v...c",
       ".c.....c.",
       "..ccccc.."]


def plafondmos():
    """glow moss on the ceiling in loose patches (no dense carpet), a few lights in them; the tiny cat with a crown above the lake."""
    rng = np.random.default_rng(176)
    ii, kk = np.nonzero(HAL & (CE > FL + 20))
    for j in rng.permutation(len(ii))[: int(len(ii) * .0045)]:
        i, k = ii[j], kk[j]
        x, z = i + X0, k + Z0
        R = int(rng.integers(1, 4))
        for dx in range(-R, R + 1):
            for dz in range(-R, R + 1):
                if dx * dx + dz * dz > R * R + .5 or rng.random() < .25:
                    continue
                i2, k2 = kol(x + dx, z + dz)
                if not (0 <= i2 < NX and 0 <= k2 < NZ) or not HAL[i2, k2]:
                    continue
                y = int(math.ceil(CE[i2, k2]))
                h = rng.random()
                s_ = GLOEI["mos"] if h < .55 else (S("warped_wart_block") if h < .8 else S("moss_block"))
                if h > .96:
                    s_ = GLOEI["zee"] if rng.random() < .6 else GLOEI["lila"]
                O.zet(x + dx, y, z + dz, s_)
    # the cat with the crown (2 blocks per dot), above the middle of the lake
    x0, z0 = 5262, -2690
    for r, regel in enumerate(KAT):
        for c, ch in enumerate(regel):
            if ch == ".":
                continue
            x, z = x0 + c * 2, z0 + r * 2
            i, k = kol(x, z)
            y = int(math.ceil(CE[i, k]))
            O.zet(x, y, z, GLOEI["zee"] if ch in "cv" else GLOEI["lila"])


def land_plaatshouders_weg(vol, wx0, wz0):
    """(per tile) the land's glow placeholders on the hall ceiling -> rock (my moss patches replace them)."""
    zee, parel = P.id("sea_lantern"), P.id("pearlescent_froglight")
    W_ = vol.shape[0]
    for i in range(W_):
        for k in range(vol.shape[2]):
            x, z = wx0 + i, wz0 + k
            if not (X0 <= x < X1 and Z0 <= z < Z1):
                continue
            ci, ck = kol(x, z)
            if not (HAL[ci, ck] and REGIO[ci, ck]):
                continue
            y = int(math.ceil(CE[ci, ck]))
            if 0 < y < HOOG and vol[i, y, k] in (zee, parel):
                vol[i, y, k] = ROTS


# ------------------------------------------------------------------ the lorrielijn (BESLOTEN B6): rails along the east shore and up gallery 2-3
RAIL_PUNTEN = [(5234, -2506), (5234, -2511), (5256, -2511), (5256, -2524), (5288, -2524), (5288, -2534), (5300, -2534), (5300, -2546), (5312, -2546), (5312, -2560),
               (5322, -2560), (5322, -2572), (5332, -2572), (5332, -2584), (5340, -2584), (5340, -2660), (5334, -2660), (5334, -2676),
               (5328, -2676), (5328, -2690), (5322, -2690), (5322, -2702), (5314, -2702), (5314, -2712), (5306, -2712), (5306, -2722),
               (5298, -2722), (5298, -2732), (5290, -2732), (5290, -2742), (5282, -2742), (5282, -2752), (5274, -2752), (5274, -2762),
               (5205, -2762), (5205, -2784), (5203, -2784), (5203, -2792), (5200, -2792), (5200, -2800), (5197, -2800), (5197, -2808),
               (5194, -2808), (5194, -2812), (5190, -2812), (5190, -2840)]
RAIL_Y = 62


def rail_cellen():
    cel = [RAIL_PUNTEN[0]]
    for (x0, z0), (x1, z1) in zip(RAIL_PUNTEN[:-1], RAIL_PUNTEN[1:]):
        dx, dz = np.sign(x1 - x0), np.sign(z1 - z0)
        x, z = x0, z0
        while (x, z) != (x1, z1):
            x, z = x + dx, z + dz
            cel.append((int(x), int(z)))
    # keep my region only (the gallery's end belongs to Dieptal)
    uit = []
    for (x, z) in cel:
        i, k = kol(x, z)
        if not (0 <= i < NX and 0 <= k < NZ) or not REGIO[i, k]:
            break
        uit.append((x, z))
    return uit


def rails():
    cel = rail_cellen()
    n = len(cel)
    # target height: 62 in the hall, the gallery floor (rounded up) in gallery 2-3
    doel = []
    for (x, z) in cel:
        i, k = kol(x, z)
        if z >= -2512 and x <= 5236:
            doel.append(63)            # (hal1's last rail is at 63)
            continue
        if z == -2511 and 5238 <= x <= 5254:
            doel.append(66)            # over the path from gallery 1-2 (3 free above it)
            continue
        if G23M[i, k] and not HAL[i, k] and z <= -2815:
            doel.append(82)            # (meets hal3's lorrielijn station on Dieptal's shelf 82)
        elif G23M[i, k] and not HAL[i, k]:
            doel.append(int(math.ceil(G23F[i, k])))
        elif G23M[i, k] and HAL[i, k] and G23T[i, k] > 0:
            doel.append(max(RAIL_Y, int(math.ceil(G23F[i, k]))))
        else:
            doel.append(RAIL_Y)
    richting = []
    for j in range(n):
        a = cel[j - 1] if j > 0 else None
        b = cel[j + 1] if j + 1 < n else None
        richting.append((a, b))

    def bocht(j):
        a, b = richting[j]
        if a is None or b is None:
            return False
        return (a[0] != b[0]) and (a[1] != b[1])
    # heights: never below the target; slopes of at most 1 per rail, none next to a curve (raise the lower side)
    h = list(doel)
    stap = [0] + [0 if (bocht(j) or bocht(j - 1)) else 1 for j in range(1, n)]
    for _ in range(3):
        for j in range(1, n):
            h[j] = max(h[j], h[j - 1] - stap[j])
        for j in range(n - 2, -1, -1):
            h[j] = max(h[j], h[j + 1] - stap[j + 1])
    # shapes
    def kant(p, q):
        dx, dz = q[0] - p[0], q[1] - p[1]
        return {(0, -1): "north", (0, 1): "south", (1, 0): "east", (-1, 0): "west"}[(dx, dz)]
    for j, (x, z) in enumerate(cel):
        a, b = richting[j]
        if j + 1 < n and h[j + 1] == h[j] + 1:
            vorm = "ascending_" + kant((x, z), b)
        elif j > 0 and h[j - 1] == h[j] + 1:
            vorm = "ascending_" + kant((x, z), a)
        else:
            ks = sorted({kant((x, z), q) for q in (a, b) if q is not None})
            if len(ks) == 1:
                ks = [ks[0], {"north": "south", "south": "north", "east": "west", "west": "east"}[ks[0]]]
            if set(ks) == {"north", "south"}:
                vorm = "north_south"
            elif set(ks) == {"east", "west"}:
                vorm = "east_west"
            else:
                ns = "north" if "north" in ks else "south"
                ew = "east" if "east" in ks else "west"
                vorm = f"{ns}_{ew}"
        y = h[j]
        O.zet(x, y - 1, z, B_BIELS)
        O.zet(x, y, z, S("rail", shape=vorm, waterlogged=False))
        for yy in range(y + 1, y + 4):
            if O.get(x, yy, z) not in (0, LUCHT) or True:
                O.leeg(x, yy, z)
        g = grond(x, z)
        i, k = kol(x, z)
        if HAL[i, k]:
            bodem = int(FL[i, k])
            if WATERKOL[i, k]:
                bodem = int(FL[i, k])
            if bodem < y - 1 and j % 3 == 0 and not WATERKOL[i, k] and (x, z) not in O.route:
                for yy in range(bodem, y - 1):
                    O.zet(x, yy, z, B_PAAL)
            elif bodem > y - 1:
                for yy in range(y - 1 + 1, bodem):
                    O.leeg(x, yy, z)
        O.rails.append((x, y, z))
    return cel, h


# ------------------------------------------------------------------ gallery 2-3
def gal23_route():
    """(plan phase) the paved middle of gallery 2-3 on the land's half-block floor."""
    A, B = G23["A"], G23["B"]
    d, tt = V.lijnstuk(_XC, _ZC, A, B, 0)
    m = G23M & (d <= 2.6) & (tt > 0) & (tt < 1) & REGIO & ~HAL & ~binary_dilation(DIEP, iterations=6)
    for i, k in zip(*np.nonzero(m)):
        x, z = i + X0, k + Z0
        O.route[(x, z)] = (float(G23F[i, k]), "steen")


def galerij23():
    """paving in the middle (on the land's half-block floor), lamps on wooden posts, a bench, the echo room ROEP MAAR, glimerts."""
    A, B = G23["A"], G23["B"]
    ux, uz = (B[0] - A[0]), (B[1] - A[1])
    L = math.hypot(ux, uz)
    ux, uz = ux / L, uz / L
    wx, wz = uz, -ux                         # to the west side of the gallery (x-)
    if wx > 0:
        wx, wz = -wx, -wz

    def punt(t, off):
        return A[0] + ux * L * t + wx * off, A[1] + uz * L * t + wz * off

    def vloer(x, z):
        i, k = kol(x, z)
        return float(G23F[i, k])
    # lamps (lantern on a fence post) every ~10 along the west side
    for t in np.arange(.08, 1.0, .2):
        x, z = punt(t, 8)
        x, z = int(x), int(z)
        f = vloer(x, z)
        y = int(math.ceil(f))
        if f % 1:
            O.zet(x, y - 1, z, S("spruce_planks"))
        O.zet(x, y, z, S("spruce_fence"))
        O.zet(x, y + 1, z, S("spruce_fence"))
        O.zet(x, y + 2, z, S("lantern", hanging=False, waterlogged=False))
    # a bench (two stairs) against the west wall halfway
    x, z = punt(.3, 10)
    x, z = int(x), int(z)
    y = int(math.ceil(vloer(x, z)))
    for q in (0, 1):
        O.zet(x, y, z - q, S("spruce_stairs", facing="west", half="bottom", shape="straight", waterlogged=False))
        if vloer(x, z - q) % 1:
            O.zet(x, y - 1, z - q, S("spruce_planks"))
    # the echo room: a round room off the west wall at t .45 with a 3-wide passage; sign ROEP MAAR
    cx, cz = punt(.45, 20)
    ex, ez = punt(.45, 11)
    vl = int(math.ceil(vloer(int(ex), int(ez))))
    for x in range(int(cx) - 6, int(cx) + 7):
        for z in range(int(cz) - 6, int(cz) + 7):
            r = math.hypot(x - cx, z - cz)
            if r <= 5.2:
                O.zet(x, vl - 1, z, S("polished_tuff") if r < 4 else S("tuff_bricks"))
                hoog = int(7 * math.sqrt(max(0, 1 - (r / 5.6) ** 2))) + 2
                for y in range(vl, vl + hoog):
                    O.leeg(x, y, z)
    for s_ in np.arange(0, 1.01, .05):
        px, pz = ex + (cx - ex) * s_, ez + (cz - ez) * s_
        for q in (-1, 0, 1):
            x, z = int(round(px + uz * q)), int(round(pz - ux * q))
            if math.hypot(x - cx, z - cz) <= 5.2:
                continue
            O.zet(x, vl - 1, z, S("polished_tuff"))
            for y in range(vl, vl + 4):
                O.leeg(x, y, z)
            O.route[(x, z)] = (float(vl), "steen")
    O.zet(int(cx), vl + 6, int(cz), S("light", level=11, waterlogged=False))
    O.zet(int(cx) + 4, vl, int(cz), S("spruce_fence"))
    O.zet(int(cx) + 4, vl + 1, int(cz), S("lantern", hanging=False, waterlogged=False))
    sx, sz = punt(.45, 12.5)
    O.bord(int(round(sx + uz * 2)), vl, int(round(sz - ux * 2)), ["ROEP MAAR", "", "(niet te hard)", ""], rot=4)
    O.anker("zone10_echokamer", int(cx), vl, int(cz), "de echokamer (galerij 2-3): bordje ROEP MAAR")
    # glimerts: glowing crystal buds at the east wall foot round the spot (mining spot of the leven slice)
    gx, gz = punt(.78, 9)
    gx, gz = int(gx), int(gz)
    rng = np.random.default_rng(23)
    for _ in range(16):
        x, z = gx + int(rng.integers(-3, 4)), gz + int(rng.integers(-4, 5))
        i, k = kol(x, z)
        if not G23M[i, k]:
            continue
        f = float(G23F[i, k])
        y = int(math.ceil(f))
        if (x, z) in O.route or f % 1:
            continue
        O.zet(x, y, z, S("amethyst_cluster", facing="up", waterlogged=False) if rng.random() < .6 else S("large_amethyst_bud", facing="up", waterlogged=False))
    O.anker("zone10_mijn_glimerts", gx + 3, int(math.ceil(vloer(gx + 3, gz))), gz, "Verzamelen (mijnen): glimerts in galerij 2-3")
    x, z = punt(.5, 0)
    O.anker("zone10_gal_23", int(x), int(math.ceil(vloer(int(x), int(z)))), int(z), "galerij 2-3: midden")


# ================================================================== writing
_NIET_VOL = ("slab", "stairs", "wall", "fence", "trapdoor", "door", "sign", "button", "plate", "carpet", "pane", "bars", "rail",
             "lantern", "chain", "candle", "pot", "torch", "pickle", "light[", "minecraft:light", "pp_waterval", "glimpaddenstoel",
             "campfire", "chest", "riet", "grass", "fern", "lichtmos[", "ladder", "lever", "bell", "anvil", "head", "skull", "banner",
             "rod", "hopper", "cauldron", "composter", "lectern", "barrier", "bloesemmeertje", "leaves", "bladeren", "flower")


def mijn_lut():
    lut = M.opaak_lut()
    for i in O.gebruikt:
        if i >= len(lut) or i in (ROTS, WATER, LUCHT):
            continue
        n = P.lijst[i].split("[")[0]
        lut[i] = any(o in n for o in OPAAK) and not any(q in P.lijst[i] for q in _NIET_VOL)
    return lut


def tegels():
    uit = []
    for tx in range(X0 // T, (X1 - 1) // T + 1):
        for tz in range(Z0 // T, (Z1 - 1) // T + 1):
            i0, k0 = max(tx * T, X0) - X0, max(tz * T, Z0) - Z0
            i1, k1 = min(tx * T + T, X1) - X0, min(tz * T + T, Z1) - Z0
            if i1 > i0 and k1 > k0 and REGIO[i0:i1, k0:k1].any():
                uit.append((tx, tz))
    return uit


LICHTBRON = {"sea_lantern": 15, "froglight": 15, "shroomlight": 15, "minecraft:lantern": 15, "campfire": 15, "glowstone": 15,
             "geestpaddenstoel_hoed": 12, "guhpaddenstoel_hoed": 6, "glimmos": 7, "gloeibladeren": 13, "glimpaddenstoel": 10,
             "amethyst_cluster": 5, "large_amethyst_bud": 4, "soul_lantern": 10, "sea_pickle": 0, "guh_kristal": 10}
_DOORZICHT = ("air", "water", "slab", "stairs", "fence", "wall", "pane", "bars", "rail", "lantern", "chain", "candle", "pot", "torch",
              "pickle", "light", "pp_waterval", "glimpaddenstoel", "campfire", "riet", "grass", "carpet", "button", "sign", "cobweb",
              "leaves", "bladeren", "amethyst_cluster", "amethyst_bud", "rod", "krukje", "trapdoor", "door", "barrel")


def licht_luts(namen):
    """per palette name: (block light it gives, lets light through)."""
    bron = np.zeros(len(namen), np.int16)
    door = np.zeros(len(namen), bool)
    for i, s in enumerate(namen):
        n = s.split("[")[0]
        for k, v in LICHTBRON.items():
            if k in n:
                bron[i] = v
        if "sea_pickle" in n:
            m = s.find("pickles=")
            bron[i] = 3 + 3 * int(s[m + 8]) if m >= 0 and "waterlogged=true" in s else 0
        if n in ("minecraft:light",):
            m = s.find("level=")
            bron[i] = int(s[m + 6:].split(",")[0].split("]")[0])
        door[i] = n in ("minecraft:air", "minecraft:cave_air") or any(q in n for q in _DOORZICHT) and not n.endswith("_block")
        if "barrel" in n:
            door[i] = False
    return bron, door


def lichtveld(v, bron, door):
    """block light (0..15) in a volume: sources, then 14 rounds of spreading (minus 1 per step) through see-through cells."""
    L = bron[v].astype(np.int16)
    D = door[v]
    for _ in range(14):
        m = L.copy()
        m[1:] = np.maximum(m[1:], L[:-1] - 1)
        m[:-1] = np.maximum(m[:-1], L[1:] - 1)
        m[:, 1:] = np.maximum(m[:, 1:], L[:, :-1] - 1)
        m[:, :-1] = np.maximum(m[:, :-1], L[:, 1:] - 1)
        m[:, :, 1:] = np.maximum(m[:, :, 1:], L[:, :, :-1] - 1)
        m[:, :, :-1] = np.maximum(m[:, :, :-1], L[:, :, 1:] - 1)
        L = np.where(D, np.maximum(L, m), L)
    return L


def voet_y(hv):
    """the cell the feet are in on a route cell of stand height hv."""
    return int(math.floor(hv))


def bouw_tegel(tx, tz):
    """-> (the new tile (P ids), my region mask (64, 64), the current tile (P ids) or None, block-entity nbt to keep/write)."""
    B = BOUWER
    vol = B.tegel(tx, tz)
    if vol is None:
        return None
    wx0, wz0 = tx * T - M.HALO, tz * T - M.HALO
    W_ = T + 2 * M.HALO
    land_plaatshouders_weg(vol, wx0, wz0)
    ax0, ax1 = max(wx0, X0), min(wx0 + W_, X1)
    az0, az1 = max(wz0, Z0), min(wz0 + W_, Z1)
    if ax1 > ax0 and az1 > az0:
        sub = O.E[ax0 - X0:ax1 - X0, :, az0 - Z0:az1 - Z0]
        m = sub != 0
        doel = vol[ax0 - wx0:ax1 - wx0, Y0:Y1, az0 - wz0:az1 - wz0]
        doel[m] = sub[m]
        doel[doel == LUCHT] = AIR
        pl = B.plaat[ax0 - wx0:ax1 - wx0, Y0:Y1, az0 - wz0:az1 - wz0]
        pl[m] = False
    vol = M.hol(vol, mijn_lut())
    vol = B.kleur(vol)
    vol = np.ascontiguousarray(vol[M.HALO:M.HALO + T, :, M.HALO:M.HALO + T])
    reg = np.zeros((T, T), bool)
    rx0, rx1 = max(tx * T, X0), min(tx * T + T, X1)
    rz0, rz1 = max(tz * T, Z0), min(tz * T + T, Z1)
    reg[rx0 - tx * T:rx1 - tx * T, rz0 - tz * T:rz1 - tz * T] = REGIO[rx0 - X0:rx1 - X0, rz0 - Z0:rz1 - Z0]
    cur = B.TG.dicht((tx, tz))
    lutTG = np.array([P.id(s) for s in B.TG.pal], np.uint16)
    curP = lutTG[cur] if cur is not None else np.zeros_like(vol)
    nieuw = np.where(reg[:, None, :], vol, curP)
    extra = {}
    if cur is not None:
        for (x, y, z), raw in B.TG.nbt((tx, tz)).items():
            if not reg[x, z] and nieuw[x, y, z] == curP[x, y, z]:
                extra[(x, y, z)] = raw
    for (x, y, z), nbt in O.borden.items():
        if tx * T <= x < tx * T + T and tz * T <= z < tz * T + T and reg[x - tx * T, z - tz * T]:
            if nieuw[x - tx * T, y, z - tz * T] != 0:
                extra[(x - tx * T, y, z - tz * T)] = nbt
    return nieuw, reg, (curP if cur is not None else None), extra


def licht_aanvullen():
    """hidden light blocks (BOUWPLAN10 4.2: level >= 7 on every walking route) where the route is too dark: build every tile in
    memory, compute the block light of the design box, put a light block (level 15) 2 above the darkest cells (one per 7 blocks)."""
    box = np.zeros((NX, NY, NZ), np.uint16)
    for (tx, tz) in tegels():
        r = bouw_tegel(tx, tz)
        if r is None:
            continue
        nieuw = r[0]
        x0, x1 = max(tx * T, X0), min(tx * T + T, X1)
        z0, z1 = max(tz * T, Z0), min(tz * T + T, Z1)
        box[x0 - X0:x1 - X0, :, z0 - Z0:z1 - Z0] = nieuw[x0 - tx * T:x1 - tx * T, Y0:Y1, z0 - tz * T:z1 - tz * T]
    bron, door = licht_luts(P.lijst)
    L = lichtveld(box, bron, door)
    donker = []
    for (x, z), (hv, _) in O.route.items():
        y = voet_y(hv)
        if Y0 <= y < Y1 and L[x - X0, y - Y0, z - Z0] < 7:
            donker.append((int(L[x - X0, y - Y0, z - Z0]), x, y, z))
    donker.sort()
    gezet = []
    for (l, x, y, z) in donker:
        if any(abs(x - a) + abs(z - c) + abs(y - b) <= 7 for (a, b, c) in gezet):
            continue
        ly = y + 2
        if O.get(x, ly, z) in (0, LUCHT) and box[x - X0, ly - Y0, z - Z0] == 0:
            O.zet(x, ly, z, S("light", level=15, waterlogged=False))
            gezet.append((x, ly, z))
    print(f"hal_2: light: {len(donker)} route cells darker than 7 -> {len(gezet)} hidden light blocks", flush=True)
    for t in list(BOUWER.TG.cache):
        BOUWER.TG.cache.pop(t, None)


def schrijf(droog=False):
    import nbtsnel
    import verbind as VB
    B = BOUWER
    geschreven = []
    t0 = time.time()
    lijst = tegels()
    for (tx, tz) in lijst:
        r = bouw_tegel(tx, tz)
        if r is None:
            continue
        nieuw, reg, curP, extra = r
        if curP is None or (nieuw != curP).any() or extra:
            if curP is not None and not (nieuw != curP).any() and set(extra) <= set(B.TG.nbt((tx, tz))):
                continue
            geschreven.append((tx, tz))
            if not droog:
                xs, ys, zs = np.nonzero(nieuw)
                ids = nieuw[xs, ys, zs]
                gebruikt, inv = np.unique(ids, return_inverse=True)
                palette = [VB.splits(P.lijst[i]) for i in gebruikt]
                nbtsnel.schrijf(os.path.join(M.TEGELS, f"t_{tx}_{tz}.nbt"), (T, HOOG, T), palette, xs.astype(np.int32), ys.astype(np.int32),
                                zs.astype(np.int32), inv.astype(np.int32), extra or None)
                B.TG.cache.pop((tx, tz), None)
    print(f"hal_2: {len(lijst)} tiles in the region, {len(geschreven)} written ({time.time() - t0:.0f} s)", flush=True)
    with open(LOG, "w", encoding="utf-8") as f:
        f.write(";".join(f"{x},{z}" for x, z in geschreven))
    return geschreven


GEBIEDEN = [
    # the hall: as the contract's oval but 26 wider, so the hollow behind the waterfall (steentje 6, the treasure) and De Druppelrand
    # lie in hall 2 (Z10ContractGameTests.plekken: steentje n in its hall)
    {"id": "zone10_glimgrot", "vorm": "ovaal", "cx": 5242, "cz": -2643, "richting": 102, "lengte": 290, "breedte": 236, "minY": 40, "maxY": 180,
     "soort": "wild", "lv": [85, 86], "hal": 2, "biome": "holleberg"},
    # De Duistere Steiger (town: nothing spawns): the quay square, the piers and the harbour
    {"id": "zone10_steiger", "vorm": "rond", "cx": 5263, "cz": -2547, "straal": 22, "minY": 50, "maxY": 96, "soort": "stad", "lv": [85, 85],
     "hal": 2, "biome": "holleberg"},
]


def schrijf_plekken():
    uit = {"_": "GENERATED by tools/vadsrijk/zone10/hal_2.py (z10 hal2): De Glimgrot's real anchors and area shapes",
           "gebouwd": True,
           "plekken": {k: [v[0], v[1], v[2]] for k, v in sorted(O.ankers.items())},
           "gebieden": GEBIEDEN}
    pad = os.path.join(PL_DIR, "hal2.json")
    with open(pad, "w", encoding="utf-8") as f:
        json.dump(uit, f, ensure_ascii=False, indent=1)
        f.write(chr(10))
    print(f"hal_2: {pad}: {len(O.ankers)} anchors, {len(GEBIEDEN)} areas")


def passes(geschreven):
    alleen = ";".join(f"{x},{z}" for x, z in geschreven)
    for script in ("verbind.py", "vrijpad.py"):
        print("pass", script, flush=True)
        subprocess.run([sys.executable, os.path.join(VR, script), "--alleen", alleen], check=False)


def bouw():
    terrein()
    paden()
    eiland_route()
    woud_route()
    waterval_route()
    gal23_route()
    route_fl()
    leg_terrein()
    leg_route()
    steiger()
    eiland()
    rietje_en_rotspunt()
    waterval()
    kanaal()
    galerij23()
    zwammenwoud()
    lampjes()
    glimvissen()
    plafondmos()
    rails()
    O.anker("zone10_glimgrot", 5186, int(math.ceil(grond(5186, -2615))), -2615, "De Glimgrot: aan het westpad, uitzicht over het meer")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--droog", action="store_true")
    ap.add_argument("--geen-pass", action="store_true")
    a = ap.parse_args()
    t0 = time.time()
    bouw()
    print(f"hal_2: design {time.time() - t0:.0f} s, {len(O.ankers)} anchors, {len(O.route)} route cells", flush=True)
    licht_aanvullen()
    g = schrijf(a.droog)
    if not a.droog:
        schrijf_plekken()
    if not a.droog and not a.geen_pass:
        passes(tegels())          # (idempotent: also when nothing changed this run)


if __name__ == "__main__":
    main()
