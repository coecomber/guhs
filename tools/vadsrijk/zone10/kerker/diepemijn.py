"""Zone 10 De Holle Berg, slice kerker: De Diepe Mijn, the old guh mine of Nogdieper under De Put in Dieptal (SPELEN10 4, BOUWPLAN10 6).

    import diepemijn; diepemijn.bouw(W)       # after the land is carved (W = zone-8 kit Venster, y window 0..44)
    diepemijn.ankers()                         # {id: (x, y, z)}: cells you stand in (also written to PL/kerker.json)

    python tools/vadsrijk/zone10/kerker/diepemijn.py keur       walking check (half steps, there and back) + rock check against the land
    python tools/vadsrijk/zone10/kerker/diepemijn.py sjabloon   writes data/guhs/structure/vadsrijk/zone10/diepe_mijn.nbt (the game places it
                                                                itself when the marker block is missing) and PL/kerker.json
    python tools/vadsrijk/zone10/kerker/diepemijn.py plan       prints a top view

THE DIMENSION STARTS AT Y 0 (dimension_type/vadsrijk.json: min_y 0). The design's y 30 > -30 cannot exist; the mine goes from the Put
(y 34) down to y 2, and Het Diepste Gat cannot lie UNDER the lava of the Kristalkathedraal (lava y 6..11, the chasm floor is y 6). It lies
as close as the rock allows: north of Dieptal, under the rim of hall 5, every carved cell at least 16 blocks (sideways) from any lava
column of the land slice (tools/vadsrijk/zone10/vorm10.py, checked by `keur` when the land slice's tools are found).

Layout (walk heights):
  De Mijnpoort (34, outside the dungeon: the land's Schacht Nul tunnel ends in it) - the dungeon door (DungeonDeur, theme koper) -
  De Schachttrap (34 > 26, half steps) - 1 De Lampenkamer (26) - the station - 2 De Lorrietrechter (a ride round a pillar, 26 > 17) -
  De Donkere Zaal (17, Knipperlicht, 8 copper wall lamps) - hek - 3 De Stuttengang (17 > 12, half steps, props) - De Steunzaal (12,
  De Stutreus) - hek - 4 De Natte Gang (12 > 10, water at the feet, three pumps) - the emmerlift (a ride down the shaft, 10 > 2) -
  5 Het Diepste Gat (2, a round hall, the hole, four rails with carts, the ore throne, the archive niche, the liftkooi back up).
Everything has a closed shell of two blocks (the land's rock is hollow inside: only its surfaces are kept). The gates and the shaft's
water are changed by the game per group (DiepeMijn.java); the tiles hold them SHUT / FULL.
"""
import json
import math
import os
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.abspath(os.path.join(HIER, "..", ".."))
ROOT = os.path.abspath(os.path.join(VR, "..", ".."))
MSS = os.path.abspath(os.path.join(ROOT, ".."))
KIT = os.path.join(VR, "zone8", "kit")
for p in (KIT, os.path.join(VR, "wereld")):
    if p not in sys.path:
        sys.path.insert(0, p)

import adapter as A  # noqa: E402
from adapter import Mix  # noqa: E402

# ==================================================================================================================== numbers (Java: Z10KerkerPlekken)
BOX = (5090, 5185, -3175, -3015)                            # x1, x2, z1, z2, y 0..31 (Z10KerkerPlekken; narrowed from the contract's box)
MARKER = (5100, 24, -3062)                                   # a chiseled block in the shell: "the mine is here" (MijnBouw)
MARKER_BLOK = "chiseled_tuff_bricks"

ANTE = (5104, 5112, -3030, -3018)                            # De Mijnpoort (walk 34, outside the dungeon; in the mountain)
D = (6862, 100, -10406)                                      # USER (VRAAG 1): the mine is a COPY far off the map: built here at the old
                                                             # numbers, placed shifted by D (x ~12000, z ~-13500, y 100..165); Java
                                                             # Z10KerkerPlekken shifts every spot of it. In the mountain only Schacht Nul.
POORT_BOX = (5105, 5111, -3042, -3032, 20, 39)               # x1, x2, z1, z2, y1, y2: the gate's passage + the cage (Z10KerkerPlekken box)
KOOI_BOVEN = (5108, 34, -3038)                               # the cage behind the door: the ride "deep down" starts here
DEUR_Z, DEUR_X = -3031, (5107, 5109)                         # the dungeon door: x 5107..5109, y 34..36, z -3031
DEUR_VOOR, DEUR_BINNEN = (5108, 34, -3028), (5108, 34, -3033)
TRAP_X = (5107, 5109)                                        # De Schachttrap: z -3032..-3034 landing (34), -3035..-3050 34 > 26
LK = (5098, 5156, -3060, -3051)                              # De Lampenkamer + the station (walk 26)
REK_X = 5099                                                 # the lamp rack (west wall)
BRIEF = (5147, 26, -3060)                                    # the note (a lectern against the north wall)
STATION = (5154, 26, -3055)                                  # where the big lorrie waits
TRECHTER = (5166, -3055)                                     # De Lorrietrechter: middle, walk 17 at the bottom
TR_R, TR_PILAAR, TR_SPOOR = 9, 2.5, 6.5                      # room, pillar and track radius
TR_BOVEN, TR_ONDER, TR_DRAAI = 26, 17, 1.75                  # track from y 26 to 17 in 1.75 turns
TR_GAT = (-0.30, -0.10)                                      # the hole in the shelf (fraction of the turns... in radians from the start: see spoor())
DZ, DZ_R = (5166, 17, -3088), 12                             # De Donkere Zaal (Knipperlicht)
DZ_HEK = (5153, (17, 19), (-3089, -3087))                    # gate x 5153, y 17..19, z -3089..-3087
SG = [(5152.5, -3088), (5142.5, -3088), (5136.5, -3082), (5128.5, -3082), (5124.5, -3088), (5120.5, -3094)]   # De Stuttengang (17 > 12)
S, S_R = (5108, 12, -3096), 11                               # De Steunzaal (De Stutreus)
STAPEL = (5115, 12, -3089)                                   # the pile of props (2 x 2 lying logs)
S_HEK = ((5106, 5110), (12, 14), -3109)                      # gate x 5106..5110, y 12..14, z -3109 (in the corridor, walls both sides)
NG_X = (5106, 5110)                                          # De Natte Gang: landing 12 to z -3110, 12 > 10.5, -3115..-3135 water, lip -3136
POMPEN = [-3119, -3125, -3131]                               # the three pumps (alcoves on the east side, x 5111..5112)
SCHACHT = (5108, -3138)                                      # the emmerlift's shaft: x 5107..5109, z -3139..-3137, y 2..10
G, G_R = (5122, 2, -3150), 13                                # Het Diepste Gat (walk 2)
G_GANG = {0: 20, 90: 22, 180: 20, 270: 16}                   # the four rail corridors (angle: length from the middle; 90 = +z, the liftkooi)
TROON_HOEK, TROON_R = 225, 11                                # the ore throne (the archive niche behind it)
KOOI = (5122, 2, -3126)                                      # the liftkooi (end of the +z corridor); shaft up to y 28

# palettes (nothing that falls or grows: no gravel, sand, dripstone, mushrooms)
ROTS = Mix(("tuff", 4), ("stone", 3), ("andesite", 2), ("cobbled_deepslate", 1), seed=21, vlek=6)
DIEP = Mix(("deepslate", 4), ("cobbled_deepslate", 2), ("tuff", 2), ("polished_deepslate", 1), seed=22, vlek=5)
MUUR = Mix(("tuff_bricks", 5), ("stone_bricks", 2), ("cracked_stone_bricks", 1), ("tuff", 2), seed=23, vlek=4)
VLOER = Mix(("polished_tuff", 4), ("tuff_bricks", 2), ("packed_mud", 1), seed=24, vlek=3)
NAT = Mix(("mossy_cobblestone", 3), ("cobbled_deepslate", 2), ("mossy_stone_bricks", 2), seed=25, vlek=3)
GAT = Mix(("deepslate_tiles", 3), ("polished_deepslate", 2), ("cracked_deepslate_tiles", 1), seed=26, vlek=3)
GRAUW = Mix(("smooth_basalt", 3), ("tuff", 2), ("polished_basalt[axis=y]", 1), seed=27, vlek=2)
PLAAT = "tuff_slab[type=bottom,waterlogged=false]"
PLAAT_NAT = "mossy_cobblestone_slab[type=bottom,waterlogged=false]"
PLANK = "spruce_planks"
BALK = "stripped_spruce_log[axis=y]"
KET = "iron_chain[axis=y,waterlogged=false]"
HANG = "lantern[hanging=true,waterlogged=false]"
LAMP_AAN = "waxed_exposed_copper_bulb[lit=true,powered=false]"
HAAK = "tripwire_hook[attached=false,facing=%s,powered=false]"
HEK = "iron_bars[east=false,north=false,south=false,west=false,waterlogged=false]"
WATER = "water[level=0]"


# ==================================================================================================================== helpers
def doos(W, a, b, mat):
    W.vul(a[0], a[1], a[2], b[0], b[1], b[2], mat)


def plaat_of_vol(W, x, z, voet, vol=VLOER, plaat=PLAAT, onder=ROTS):
    """The floor under feet at `voet` (a multiple of .5): a bottom slab on a full block, or a full block; rock below."""
    b = math.floor(voet)
    if voet > b:
        W.zet(x, b, z, plaat)
        W.zet(x, b - 1, z, vol)
    else:
        W.zet(x, b - 1, z, vol)
    W.vul(x, b - 3, z, x, b - 2, z, onder)


def gang_kolom(W, x, z, voet, hoog, vol=VLOER, plaat=PLAAT):
    b = math.floor(voet)
    W.vul(x, b, z, x, b + hoog - 1, z, None)
    plaat_of_vol(W, x, z, voet, vol, plaat)


def polylijn(pts):
    """[(x, z)] -> cumulative lengths."""
    L = [0.0]
    for (a, b), (c, d) in zip(pts[:-1], pts[1:]):
        L.append(L[-1] + math.hypot(c - a, d - b))
    return L


def dichtst(pts, L, x, z):
    """(distance, arc length, unit direction) of the polyline point nearest to (x, z)."""
    best = (1e9, 0.0, (1.0, 0.0))
    for i in range(len(pts) - 1):
        (ax, az), (bx, bz) = pts[i], pts[i + 1]
        dx, dz = bx - ax, bz - az
        l2 = dx * dx + dz * dz
        t = max(0.0, min(1.0, ((x - ax) * dx + (z - az) * dz) / l2))
        px, pz = ax + t * dx, az + t * dz
        d = math.hypot(x - px, z - pz)
        if d < best[0]:
            ln = math.sqrt(l2)
            best = (d, L[i] + t * ln, (dx / ln, dz / ln))
    return best


def sg_voet(s):
    """De Stuttengang: 17 for 6 blocks, then half a block down every 3 blocks to 12 (BOUWPLAN10 7: at most 0.5 per step)."""
    return max(12.0, 17.0 - 0.5 * max(0, math.floor((s - 6) / 3) + 1)) if s >= 6 else 17.0


def gat_hoek(h):
    r = math.radians(h)
    return math.cos(r), math.sin(r)


# ==================================================================================================================== the build
def bouw(W, log=None):
    """The mine itself (at the old numbers; the game places it shifted by D, far off the map)."""
    schil(W)
    trap(W)
    lampenkamer(W)
    trechter(W)
    donkere_zaal(W)
    steunzaal(W)
    stuttengang(W)
    natte_gang(W)
    diepste_gat(W)
    verbind(W)
    W.zet(*MARKER, MARKER_BLOK)
    for k, p in ankers().items():
        W.anker(k, *p)


def schil(W):
    """Solid rock two blocks round every room and passage (drawn first; the rooms carve it)."""
    doos(W, (TRAP_X[0] - 2, 23, -3051), (TRAP_X[1] + 2, 40, DEUR_Z), ROTS)
    doos(W, (LK[0] - 2, 23, LK[2] - 2), (LK[1] + 2, 33, LK[3] + 2), ROTS)
    W.omw(TRECHTER[0] + .5, TRECHTER[1] + .5, 14, [TR_R + 2.4] * 20, ROTS)
    doos(W, (DZ[0] - 3, 14, -3076), (DZ[0] + 3, 22, -3062), ROTS)
    W.omw(DZ[0] + .5, DZ[2] + .5, 14, [DZ_R + 2.4] * 13 + [DZ_R + 1.4, 11.5, 10, 8], ROTS)
    pts, L = SG, polylijn(SG)
    W.vorm(5116, 8, -3096, 5158, 24, -3074, lambda x, y, z: _sg_schil(x, y, z, pts, L), ROTS)
    W.omw(S[0] + .5, S[2] + .5, 8, [S_R + 2.4] * 14 + [S_R + 1.4, 10], ROTS)
    doos(W, (NG_X[0] - 3, 6, -3141), (NG_X[1] + 4, 18, -3104), NAT)
    doos(W, (SCHACHT[0] - 3, 0, SCHACHT[1] - 3), (SCHACHT[0] + 3, 14, SCHACHT[1] + 3), DIEP)
    doos(W, (SCHACHT[0] - 2, 0, -3147), (5116, 6, -3134), DIEP)
    W.omw(G[0] + .5, G[2] + .5, 0, [G_R + 2.4] * 10 + [G_R + 2, 14.5, 14, 13, 11.5, 9.5, 7, 4.5, 3], DIEP)
    for h, n in G_GANG.items():
        c, s = gat_hoek(h)
        for r in range(G_R - 2, n + 3):
            x, z = G[0] + c * r, G[2] + s * r
            doos(W, (round(x) - 3, 0, round(z) - 3), (round(x) + 3, 8, round(z) + 3), DIEP)
    doos(W, (KOOI[0] - 3, 0, KOOI[2] - 3), (KOOI[0] + 3, 31, KOOI[2] + 3), DIEP)


def _sg_schil(x, y, z, pts, L):
    uit = np.zeros(np.shape(x), bool)
    for i in np.ndindex(np.shape(x)):
        d, s, _ = dichtst(pts, L, x[i], z[i])
        v = sg_voet(s)
        uit[i] = d <= 3.6 and v - 4 <= y[i] <= v + 7
    return uit


def verbind(W):
    """The junctions a later room's skin closed again: the stair's foot into De Lampenkamer."""
    for x in range(TRAP_X[0], TRAP_X[1] + 1):
        gang_kolom(W, x, -3050, 26.0, 5)


# ---------------------------------------------------------------------------------------------------- Schacht Nul (in the mountain)
def poort(W):
    """In the mountain (real numbers): De Mijnpoort at the end of the land's Schacht Nul tunnel, the door, a short passage and the cage
    over a dark shaft: the ride "deep down" (MijnBanen.AFDAAL) starts in it and ends in the copy. Template schacht_nul.nbt."""
    x1, x2, z1, z2 = ANTE
    doos(W, (x1 - 2, 31, z1 - 3), (x2 + 2, 40, -3023), ROTS)                    # (never over the land's Schacht Nul tunnel)
    bx1, bx2, bz1, bz2, by1, by2 = POORT_BOX
    doos(W, (bx1 - 2, by1 - 2, bz1 - 2), (bx2 + 2, by2 + 1, bz2), ROTS)
    doos(W, (x1, 34, z1), (x2, 38, z2), None)
    doos(W, (x1, 33, z1), (x2, 33, z2), VLOER)
    doos(W, (x1, 39, z1), (x2, 39, z2), ROTS)
    for x in (x1, x2):                                                            # timber frames along the walls
        for z in range(z1, z2 + 1, 4):
            doos(W, (x, 34, z), (x, 37, z), BALK)
    for z in range(z1, z2 + 1, 4):
        doos(W, (x1, 38, z), (x2, 38, z), "stripped_spruce_log[axis=x]")
    W.zet(x1 + 1, 38, z1 + 2, HANG)
    W.zet(x2 - 1, 38, z1 + 2, HANG)
    W.zet(x1 + 1, 38, z2 - 3, HANG)
    W.zet(x2 - 1, 38, z2 - 3, HANG)
    # the north wall with the door (the DungeonDeur system places its blocks in the open cells: keep them AIR here)
    doos(W, (x1, 34, DEUR_Z), (x2, 38, DEUR_Z), MUUR)
    doos(W, (DEUR_X[0], 34, DEUR_Z), (DEUR_X[1], 36, DEUR_Z), None)
    doos(W, (DEUR_X[0] - 1, 34, DEUR_Z + 1), (DEUR_X[0] - 1, 37, DEUR_Z + 1), BALK)
    doos(W, (DEUR_X[1] + 1, 34, DEUR_Z + 1), (DEUR_X[1] + 1, 37, DEUR_Z + 1), BALK)
    doos(W, (DEUR_X[0] - 1, 37, DEUR_Z + 1), (DEUR_X[1] + 1, 37, DEUR_Z + 1), "stripped_spruce_log[axis=x]")
    W.zet(DEUR_X[0] + 1, 38, DEUR_Z + 1, "chiseled_tuff")                       # the carved face over the door (it looks)
    W.bord(DEUR_X[1] + 2, 36, DEUR_Z + 1, ["SCHACHT NUL", "De Diepe Mijn", "Een, twee, hak.", ""], muur="north")
    # behind the door: a short passage (walk 34) to the cage over the shaft
    doos(W, (TRAP_X[0] - 1, 33, -3040), (TRAP_X[1] + 1, 39, DEUR_Z - 1), MUUR)
    doos(W, (TRAP_X[0], 34, -3039), (TRAP_X[1], 38, DEUR_Z - 1), None)
    doos(W, (TRAP_X[0], 33, -3036), (TRAP_X[1], 33, DEUR_Z - 1), VLOER)
    kx, ky, kz = KOOI_BOVEN
    doos(W, (kx - 1, 33, kz - 1), (kx + 1, 33, kz + 1), "waxed_copper_grate")
    doos(W, (kx - 2, by1 - 1, kz - 2), (kx + 2, 32, kz + 2), DIEP)
    doos(W, (kx - 1, by1, kz - 1), (kx + 1, 32, kz + 1), None)                   # the dark shaft under the grate
    W.zet(kx, 38, kz, KET)
    W.zet(kx, 37, kz, HANG)
    doos(W, (kx - 2, 39, kz), (kx + 2, 39, kz), "stripped_spruce_log[axis=x]")
    W.bord(TRAP_X[1], 35, -3036, ["LIFTKOOI", "Naar beneden.", "Heel ver.", ""], muur="east")
    W.zet(5106, 24, -3041, "chiseled_tuff_bricks")                              # the gate's marker (MijnBouw)


# ---------------------------------------------------------------------------------------------------- the stair (in the copy)
def trap(W):
    """The top of the copy: where the cage arrives (the old door, shut for good: an end wall) and the stair down."""
    doos(W, (TRAP_X[0] - 2, 31, DEUR_Z - 1), (TRAP_X[1] + 2, 40, DEUR_Z + 1), ROTS)
    doos(W, (TRAP_X[0] - 1, 33, DEUR_Z), (TRAP_X[1] + 1, 38, DEUR_Z), MUUR)
    doos(W, (DEUR_X[0], 34, DEUR_Z), (DEUR_X[1], 36, DEUR_Z), "spruce_planks")
    W.zet(DEUR_X[0] + 1, 35, DEUR_Z, "stripped_spruce_wood[axis=y]")
    W.zet(DEUR_X[0] + 1, 37, DEUR_Z, "chiseled_tuff")
    W.zet(DEUR_X[0] + 1, 38, DEUR_Z - 1, KET)
    # the stair: landing 34 (z -3032..-3034), 16 half steps to 26 (z -3035..-3050)
    for z in range(-3050, DEUR_Z):
        v = 34.0 if z >= -3034 else max(26.0, 34.0 - 0.5 * (-3034 - z))
        b = math.floor(v)
        doos(W, (TRAP_X[0] - 1, b - 1, z), (TRAP_X[1] + 1, b + 5, z), MUUR)
        for x in range(TRAP_X[0], TRAP_X[1] + 1):
            gang_kolom(W, x, z, v, 5)
        if z % 4 == 0:
            for x in (TRAP_X[0] - 1, TRAP_X[1] + 1):
                doos(W, (x, b, z), (x, b + 3, z), BALK)
            doos(W, (TRAP_X[0] - 1, b + 4, z), (TRAP_X[1] + 1, b + 4, z), "stripped_spruce_log[axis=x]")
        if z in (-3040, -3048):
            W.zet(TRAP_X[0] + 1, b + 4, z + 1, HANG)


# ---------------------------------------------------------------------------------------------------- 1 De Lampenkamer
NAMEN = [["BIKKEL I", "Hakker"], ["GRUIS", "Sjouwer"], ["KIEZEL", "Lampman"], ["STOFJE", "Leerling"], ["BROKKEL", "Stutter"], ["KEI", "Pomper"],
         ["SPLINTER", "Wachter"], ["GRIND", "Hakker"], ["SCHOEP", "Kok"], ["HOUWEEL", "Hakker"], ["KNOL", "Sjouwer"], ["ADER", "Zoeker"],
         ["BROK", "Hakker"], ["KWARTS", "Lampman"]]


def lampenkamer(W):
    x1, x2, z1, z2 = LK
    doos(W, (x1 - 1, 25, z1 - 1), (x2 + 1, 31, z2 + 1), MUUR)
    doos(W, (x1, 26, z1), (x2, 30, z2), None)
    doos(W, (x1, 25, z1), (x2, 25, z2), VLOER)
    for x in range(x1, x2 + 1):                                                  # a rail down the middle (old, not for riding)
        if x < STATION[0] - 1:
            W.zet(x, 26, -3056, "rail[shape=east_west,waterlogged=false]")
    # hundreds of empty lamp hooks on both long walls, names in the wall between them
    for x in range(x1 + 1, x2 - 6):
        for y in (27, 28, 29):
            if (x + y) % 2 == 0:
                W.zet(x, y, z1, HAAK % "south")
                W.zet(x, y, z2, HAAK % "north")
    for i, x in enumerate(range(x1 + 3, x2 - 8, 4)):
        n = NAMEN[i % len(NAMEN)]
        W.zet(x, 27, z1 - 1, "chiseled_tuff")
        W.bord(x, 27, z1, [n[0], n[1], "Van Nogdieper", ""], muur="north")
        n = NAMEN[(i + 5) % len(NAMEN)]
        W.zet(x + 2, 27, z2 + 1, "chiseled_tuff")
        W.bord(x + 2, 27, z2, [n[0], n[1], "Van Nogdieper", ""], muur="south")
    for x in range(x1 + 2, x2 - 4, 7):                                           # timber frames
        for z in (z1, z2):
            doos(W, (x, 26, z), (x, 29, z), BALK)
        doos(W, (x, 30, z1), (x, 30, z2), "stripped_spruce_log[axis=z]")
        W.zet(x, 29, -3056, HANG)
    # the lamp rack at the west end: lamps on chains (click one: your lamp)
    for z in range(z1 + 1, z2):
        W.zet(REK_X, 30, z, KET)
        W.zet(REK_X, 29, z, HANG)
    doos(W, (REK_X - 1, 26, z1), (REK_X - 1, 30, z2), "spruce_planks")
    W.bord(REK_X + 1, 27, z1, ["LAMPEN", "Een per mijnwerker.", "Terughangen als", "je weggaat."], muur="north")
    # the note at the east end
    W.zet(*BRIEF, "lectern[facing=south,has_book=false,powered=false]")
    W.bord(BRIEF[0] - 1, 27, z1, ["Wij gaan weg.", "Wij hangen ze", "terug.", "- de ploeg"], muur="north")
    # the station: a platform with the lorrie's buffer
    for z in (z1, z2):
        doos(W, (STATION[0] - 2, 26, z), (x2, 27, z), "spruce_fence[east=true,west=true,north=false,south=false,waterlogged=false]")
    W.zet(x2, 30, -3056, KET)
    W.zet(x2, 29, -3056, HANG)


# ---------------------------------------------------------------------------------------------------- 2 De Lorrietrechter
def spoor():
    """The track of the big lorrie (Java: MijnBanen.TRECHTER): from the station round the pillar down to the bottom, north out.
    Returns [(x, y, z)] (y = the lorrie's floor), every ~0.5 block."""
    cx, cz = TRECHTER[0] + .5, TRECHTER[1] + .5
    uit = []
    x0 = STATION[0] + .5
    for i in range(0, 7):                                   # from the station into the funnel (west side, angle 180)
        uit.append((x0 + i * (cx - TR_SPOOR - x0) / 6, TR_BOVEN, cz))
    n = 160
    tot = TR_DRAAI * 2 * math.pi
    for i in range(1, n + 1):
        f = i / n
        a = math.pi - f * tot
        y = TR_BOVEN - (TR_BOVEN - TR_ONDER) * f
        if 0.55 < f < 0.62:                                   # the hole in the shelf: the lorrie hops
            g = (f - 0.55) / 0.07
            y += 1.6 * 4 * g * (1 - g)
        uit.append((cx + TR_SPOOR * math.cos(a), y, cz + TR_SPOOR * math.sin(a)))
    ex, ez = uit[-1][0], uit[-1][2]
    for i in range(1, 5):                                   # off the track, north to the corridor
        uit.append((ex + (cx - ex) * i / 4, TR_ONDER, ez + (cz - TR_R + 1.5 - ez) * i / 4))
    return uit


def trechter(W):
    cx, cz = TRECHTER[0] + .5, TRECHTER[1] + .5
    # the room: a round shaft with a pillar, floor 16, ceiling 31
    W.omw(cx, cz, 15, [TR_R + 1] * 17, MUUR)
    W.omw(cx, cz, 17, [TR_R] * 14, None)
    W.omw(cx, cz, 16, [TR_R], VLOER)
    W.omw(cx, cz, 16, [TR_PILAAR] * 15, ROTS)
    for i in range(0, 4):                                                        # timber ribs on the pillar
        a = i * math.pi / 2
        doos(W, (math.floor(cx + 2.6 * math.cos(a)), 17, math.floor(cz + 2.6 * math.sin(a))),
             (math.floor(cx + 2.6 * math.cos(a)), 30, math.floor(cz + 2.6 * math.sin(a))), BALK)
    # the entrance from the station (west)
    doos(W, (LK[1] + 1, 26, LK[2] + 2), (math.floor(cx - TR_R) + 1, 30, LK[3] - 2), None)
    # the shelf: a helix of planks under the track, with the rails on it; a hole where the lorrie hops
    tot = TR_DRAAI * 2 * math.pi
    for i in range(0, 900):
        f = i / 899
        if 0.565 < f < 0.605:
            continue
        a = math.pi - f * tot
        y = TR_BOVEN - (TR_BOVEN - TR_ONDER) * f
        for r in (4.6, 5.4, 6.2, 7.0, 7.8, 8.4):
            x, z = cx + r * math.cos(a), cz + r * math.sin(a)
            W.zet(x, math.floor(y) - 1, z, PLANK)
            if abs(r - TR_SPOOR) < .5 and y > TR_ONDER + .5:
                W.zet(x, math.floor(y), z, None)
    for i in range(0, 900, 25):                                                  # posts under the shelf
        f = i / 899
        a = math.pi - f * tot
        y = TR_BOVEN - (TR_BOVEN - TR_ONDER) * f
        x, z = cx + 8.4 * math.cos(a), cz + 8.4 * math.sin(a)
        if math.floor(y) - 2 > 16:
            doos(W, (math.floor(x), 17, math.floor(z)), (math.floor(x), math.floor(y) - 2, math.floor(z)), "spruce_fence[east=false,west=false,north=false,south=false,waterlogged=false]")
    # light: lanterns on the pillar every quarter turn
    for k in range(0, 7):
        a = math.pi - k * tot / 7
        W.zet(cx + 2.9 * math.cos(a), TR_BOVEN - (TR_BOVEN - TR_ONDER) * k / 7 + 2, cz + 2.9 * math.sin(a), LAMP_AAN)


# ---------------------------------------------------------------------------------------------------- De Donkere Zaal
def dz_lampen():
    """The 8 wall lamps (copper bulbs in the wall at y 19), Java: Z10KerkerPlekken.DZ_LAMPEN."""
    uit = []
    for k in range(8):
        a = math.radians(22.5 + 45 * k)
        uit.append((math.floor(DZ[0] + .5 + 12.4 * math.cos(a)), 19, math.floor(DZ[2] + .5 + 12.4 * math.sin(a))))
    return uit


def donkere_zaal(W):
    cx, cz = DZ[0] + .5, DZ[2] + .5
    prof = [DZ_R] * 6 + [11.6, 11, 10, 8.6, 6.4]
    W.omw(cx, cz, 15, [r + 1.6 for r in [DZ_R] * 8 + prof[6:]] + [5], MUUR)
    W.omw(cx, cz, 17, prof, None)
    W.omw(cx, cz, 16, [DZ_R], Mix(("polished_deepslate", 3), ("deepslate_tiles", 2), ("tuff_bricks", 1), seed=31, vlek=3))
    for k in range(8):                                                           # timber ribs between the lamps
        a = math.radians(45 * k)
        for y in range(17, 23):
            r = prof[y - 17] if y - 17 < len(prof) else 6
            W.zet(cx + (r + .4) * math.cos(a), y, cz + (r + .4) * math.sin(a), BALK)
    for (x, y, z) in dz_lampen():
        W.zet(x, y, z, LAMP_AAN)
        W.zet(x, y + 1, z, "chiseled_tuff_bricks")
    # the corridor north to De Donkere Zaal
    for z in range(DZ[2] + DZ_R - 1, math.floor(TRECHTER[1] + .5 - TR_R) + 2):
        for x in range(DZ[0] - 1, DZ[0] + 2):
            gang_kolom(W, x, z, 17.0, 4)
        for x in (DZ[0] - 2, DZ[0] + 2):
            doos(W, (x, 16, z), (x, 21, z), MUUR)
        doos(W, (DZ[0] - 1, 21, z), (DZ[0] + 1, 21, z), MUUR)
    W.zet(DZ[0], 20, -3068, HANG)
    # the hook in the ceiling (Knipperlicht's own: Java hangs the lamps on it)
    W.zet(cx, 27, cz, KET)
    # the gate west to De Stuttengang (SHUT in the tiles: iron bars; DiepeMijn opens it per group)
    hx, (y1, y2), (za, zb) = DZ_HEK
    for x in range(hx - 1, math.floor(cx - DZ_R) + 2):
        for z in range(za, zb + 1):
            gang_kolom(W, x, z, 17.0, 4)
    doos(W, (hx, y1, za), (hx, y2, zb), HEK)


# ---------------------------------------------------------------------------------------------------- 3 De Stuttengang
REGELS = [["Een, twee, hak.", "Een, twee, hak.", "De berg is groot,", "de koning wak."], ["Hak een gat,", "hak een gang.", "Wie wil er nog?", "Hak niet te lang."],
          ["Stut het dak,", "stut het goed,", "wie onder staat", "die weet het, toet."]]


def stuttengang(W):
    pts, L = SG, polylijn(SG)
    tot = L[-1]
    cel = {}
    for x in range(5116, 5158):
        for z in range(-3100, -3074):
            d, s, r = dichtst(pts, L, x + .5, z + .5)
            if d <= 1.6:
                cel[(x, z)] = (s, r)
    for (x, z), (s, r) in cel.items():
        v = sg_voet(s)
        b = math.floor(v)
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                q = (x + dx, z + dz)
                if q in cel or q[0] >= DZ_HEK[0] - 1 or math.hypot(q[0] + .5 - S[0] - .5, q[1] + .5 - S[2] - .5) <= S_R + .5:
                    continue
                doos(W, (q[0], b - 1, q[1]), (q[0], b + 5, q[1]), MUUR)
    for (x, z), (s, r) in cel.items():
        gang_kolom(W, x, z, sg_voet(s), 5)
    # the props: a frame every 4 blocks (posts in the walls, a beam over)
    k = 0
    s = 3.0
    while s < tot - 2:
        i = max(j for j in range(len(L)) if L[j] <= s)
        i = min(i, len(pts) - 2)
        (ax, az), (bx, bz) = pts[i], pts[i + 1]
        t = (s - L[i]) / (L[i + 1] - L[i])
        px, pz = ax + t * (bx - ax), az + t * (bz - az)
        ux, uz = (bx - ax) / (L[i + 1] - L[i]), (bz - az) / (L[i + 1] - L[i])
        nx, nz = -uz, ux
        b = math.floor(sg_voet(s))
        for q in (-2.1, 2.1):
            doos(W, (math.floor(px + nx * q), b, math.floor(pz + nz * q)), (math.floor(px + nx * q), b + 3, math.floor(pz + nz * q)), BALK)
        for q in (-1.4, -.5, .5, 1.4):
            W.zet(px + nx * q, b + 4, pz + nz * q, "stripped_spruce_log[axis=%s]" % ("x" if abs(nx) > abs(nz) else "z"))
        if k % 3 == 1:
            W.zet(px, b + 4, pz, HANG)
        if k in (2, 5, 8):                                                       # a niche with a line of the work song
            q = 2.1
            nxx, nzz = math.floor(px + nx * q + ux * 2), math.floor(pz + nz * q + uz * 2)
            W.zet(nxx, b + 1, nzz, "chiseled_tuff")
            f = "north" if abs(nz) >= abs(nx) and nz > 0 else "south" if abs(nz) >= abs(nx) else "west" if nx > 0 else "east"
            W.bord(math.floor(px + nx * 1.1 + ux * 2), b + 1, math.floor(pz + nz * 1.1 + uz * 2), REGELS[(k // 3) % 3], muur=f)
        s += 4
        k += 1


# ---------------------------------------------------------------------------------------------------- De Steunzaal
def steunzaal(W):
    cx, cz = S[0] + .5, S[2] + .5
    prof = [S_R] * 7 + [10.6, 9.6, 8]
    W.omw(cx, cz, 10, [S_R + 1.6] * 10 + [11, 9.6, 7], MUUR)
    W.omw(cx, cz, 12, prof, None)
    W.omw(cx, cz, 11, [S_R], Mix(("polished_tuff", 3), ("tuff_bricks", 2), ("packed_mud", 1), seed=41, vlek=3))
    for k in range(10):                                                          # old props round the wall, bent
        a = math.radians(18 + 36 * k)
        x, z = cx + (S_R - .4) * math.cos(a), cz + (S_R - .4) * math.sin(a)
        doos(W, (math.floor(x), 12, math.floor(z)), (math.floor(x), 18, math.floor(z)), BALK)
    for k in range(0, 6):                                                        # cracks in the ceiling (decor; the game's cracks glow)
        a = math.radians(60 * k + 10)
        W.zet(cx + 6 * math.cos(a), 21, cz + 6 * math.sin(a), "cracked_tuff_bricks" if A.bestaat("cracked_tuff_bricks") else "cracked_stone_bricks")
    for k in range(4):
        a = math.radians(45 + 90 * k)
        W.zet(cx + 9.4 * math.cos(a), 20, cz + 9.4 * math.sin(a), HANG)
    # the pile of props (lying logs, 2 x 2)
    sx, sy, sz = STAPEL
    doos(W, (sx, sy, sz - 1), (sx + 1, sy + 1, sz), "stripped_spruce_log[axis=x]")
    W.bord(sx + 2, sy + 1, sz - 2, ["STUTTEN", "Pak er een.", "Zet hem goed.", ""], muur="north")
    # in from De Stuttengang (east), out to De Natte Gang (north: z -3107, the gate)
    (hx1, hx2), (hy1, hy2), hz = S_HEK
    for z in range(-3110, math.floor(cz - S_R) + 2):
        for x in range(hx1, hx2 + 1):
            gang_kolom(W, x, z, 12.0, 4)
        if z <= -3107:
            doos(W, (hx1 - 1, 11, z), (hx1 - 1, 16, z), MUUR)
            doos(W, (hx2 + 1, 11, z), (hx2 + 1, 16, z), MUUR)
    doos(W, (hx1, hy1, hz), (hx2, hy2, hz), HEK)


# ---------------------------------------------------------------------------------------------------- 4 De Natte Gang
def ng_voet(z):
    """Landing 12 to z -3110, half steps to 10.5 (z -3113, -3114: a slab lip, dry), water at the feet z -3115..-3135, a lip at -3136."""
    if z >= -3110:
        return 12.0
    if z >= -3114:
        return max(10.5, 12.0 - 0.5 * (-3110 - z))
    return 10.5 if z == -3136 else 10.0


NG_WATER = (-3135, -3115)


def natte_gang(W):
    x1, x2 = NG_X
    for z in range(-3136, -3110):
        v = ng_voet(z)
        b = math.floor(v)
        doos(W, (x1 - 1, b - 2, z), (x2 + 1, b + 5, z), NAT)
        for x in range(x1, x2 + 1):
            gang_kolom(W, x, z, v, 5, vol=NAT, plaat=PLAAT_NAT)
        if NG_WATER[0] <= z <= NG_WATER[1]:                                     # water at the feet (still: walls, slab lips, slab alcoves)
            for x in range(x1, x2 + 1):
                W.zet(x, 10, z, WATER)
                W.zet(x, 9, z, NAT)
            if z % 5 == 0:
                W.zet(x1 + abs(z) % 5, 10, z, "sea_pickle[pickles=3,waterlogged=true]")
        if z % 4 == 2:
            for x in (x1 - 1, x2 + 1):
                doos(W, (x, b, z), (x, b + 3, z), BALK)
            doos(W, (x1 - 1, b + 4, z), (x2 + 1, b + 4, z), "stripped_spruce_log[axis=x]")
            if z % 8 == 2:
                W.zet((x1 + x2) // 2, b + 3, z, HANG)
    for pz in POMPEN:                                                            # the alcoves (floor 10.5: a slab, never a full step)
        for z in range(pz - 1, pz + 2):
            for x in (x2 + 1, x2 + 2):
                W.vul(x, 11, z, x, 14, z, None)
                W.zet(x, 10, z, PLAAT_NAT)
                W.zet(x, 9, z, NAT)
            W.vul(x2 + 3, 9, z, x2 + 3, 15, z, NAT)
        W.vul(x2 + 1, 15, pz - 1, x2 + 2, 15, pz + 1, NAT)
        W.vul(x2 + 1, 9, pz - 2, x2 + 2, 15, pz - 2, NAT)
        W.vul(x2 + 1, 9, pz + 2, x2 + 2, 15, pz + 2, NAT)
        W.zet(x2 + 2, 14, pz + 1, HANG)
    # the shaft: 3 x 3, FULL of water y 2..9 in the tiles (the pumps empty it per group); a bulkhead of planks (SCHOT) closes the tunnel
    # at its foot (east side, x 5110, y 2..5) until the water is gone (DiepeMijn opens both)
    sx, sz = SCHACHT
    doos(W, (sx - 2, 0, sz - 2), (sx + 2, 9, sz + 2), DIEP)
    doos(W, (sx - 1, 2, sz - 1), (sx + 1, 9, sz + 1), WATER)
    doos(W, (sx - 1, 10, sz - 1), (sx + 1, 15, sz + 1), None)
    doos(W, (sx - 1, 1, sz - 1), (sx + 1, 1, sz + 1), GAT)
    # the winch over the shaft (decor: the bucket itself is the ride)
    doos(W, (sx - 2, 16, sz), (sx + 2, 16, sz), "stripped_spruce_log[axis=x]")
    doos(W, (sx - 2, 10, sz - 2), (sx - 2, 15, sz - 2), BALK)
    doos(W, (sx + 2, 10, sz - 2), (sx + 2, 15, sz - 2), BALK)
    W.zet(sx, 15, sz, KET)
    W.zet(sx - 1, 14, sz + 2, HANG)


SCHOT = ((SCHACHT[0] + 2, SCHACHT[0] + 2), (2, 5), (SCHACHT[1] - 1, SCHACHT[1] + 1))    # the bulkhead (x, y, z ranges)


# ---------------------------------------------------------------------------------------------------- 5 Het Diepste Gat
def diepste_gat(W):
    cx, cz = G[0] + .5, G[2] + .5
    prof = [G_R] * 8 + [12.5, 12, 11, 10, 8.5, 6.5, 4, 2]
    W.omw(cx, cz, 0, [G_R + 1.6] * 10 + [r + 1.6 for r in prof[8:]] + [1.5], DIEP)
    W.omw(cx, cz, 2, prof, None)
    W.omw(cx, cz, 1, [G_R], GAT)
    W.omw(cx, cz, 0, [G_R], DIEP)
    W.omw(cx, cz, 0, [3.4, 3.4], "black_concrete")                               # the hole (the boss itself is the mouth and the teeth)
    W.omw(cx, cz, 1, [4.8], "polished_deepslate", hol=1.4)
    # USER (VRAAG 1): in the copy it is truly deep: over the hall a cavern up to the bottom of the Kristalkathedraal's chasm: a glass
    # ceiling with lava on it (glowing far above), pink light of the Bergeshart through the cracks
    W.omw(cx, cz, 13, [11.9] * 54, DIEP)
    W.omw(cx, cz, 13, [9.5 if y < 27 else 9.5 - (y - 27) * 0.1 for y in range(49)], None)
    W.omw(cx, cz, 62, [9.4], "orange_stained_glass")
    W.omw(cx, cz, 63, [9.4, 9.4], "lava[level=0]")
    for k in range(16):
        a = math.radians(22.5 * k + 5)
        for y in range(34 + (k * 5) % 9, 61, 3):
            r = 9.9 - (max(0, y - 40) * 0.1) + 0.6
            W.zet(cx + r * math.cos(a), y, cz + r * math.sin(a), "pink_stained_glass" if (y + k) % 2 else "pearlescent_froglight")
    # grey veins in the wall (the four aders are the game's; these are their roots)
    for k in range(24):
        a = math.radians(15 * k + 7)
        for y in range(2, 12):
            if (k * 7 + y * 3) % 5 < 2:
                W.zet(cx + (G_R + .6) * math.cos(a), y, cz + (G_R + .6) * math.sin(a), GRAUW)
    # the corridors with their rails (the carts start at the far end)
    for h, n in G_GANG.items():
        c, s = gat_hoek(h)
        for r10 in range((G_R - 2) * 4, (n + 1) * 4):
            r = r10 / 4
            x, z = cx + c * r, cz + s * r
            for q in (-1, 0, 1):
                px, pz = math.floor(x - s * q), math.floor(z + c * q)
                if math.hypot(px + .5 - cx, pz + .5 - cz) > G_R - 1.5:
                    W.vul(px, 2, pz, px, 5, pz, None)
                    W.zet(px, 1, pz, GAT)
        for r in range(5, n):
            x, z = cx + c * r, cz + s * r
            W.zet(x, 2, z, "rail[shape=%s,waterlogged=false]" % ("east_west" if abs(c) > .5 else "north_south"))
        ex, ez = cx + c * (n + .5), cz + s * (n + .5)
        W.zet(ex, 2, ez, "tuff_bricks")
        W.zet(ex, 3, ez, "tuff_bricks")
        W.zet(cx + c * (n - 1) - s * 1.2, 5, cz + s * (n - 1) + c * 1.2, HANG)
    # the ore throne against the wall, the archive niche behind it, the soup pot beside it
    c, s = gat_hoek(TROON_HOEK)
    tx, tz = cx + c * TROON_R, cz + s * TROON_R
    W.omw(tx, tz, 2, [1.6, 1.6, 1.2], Mix(("deepslate_iron_ore", 2), ("deepslate_copper_ore", 2), ("deepslate_gold_ore", 1), ("raw_iron_block", 1), seed=51))
    W.zet(tx, 2, tz, "polished_deepslate_stairs[facing=%s,half=bottom,shape=straight,waterlogged=false]" % ("south" if s < 0 else "north"))
    W.zet(tx, 3, tz, None)
    W.zet(tx, 4, tz, None)
    nx, nz = cx + c * (G_R + 1.0), cz + s * (G_R + 1.0)
    W.vul(nx, 3, nz, nx, 4, nz, None)
    W.zet(nx, 3, nz, "decorated_pot[cracked=false,facing=north,waterlogged=false]")
    W.zet(nx, 2, nz, "deepslate_bricks")
    W.zet(nx, 5, nz, "chiseled_deepslate")
    c2, s2 = gat_hoek(TROON_HOEK + 20)
    W.zet(cx + c2 * 11, 2, cz + s2 * 11, "campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]")
    W.zet(cx + c2 * 11, 3, cz + s2 * 11, "cauldron")
    # light: soul lanterns on posts round the room (blue, cold), a ring of low copper bulbs
    for k in range(8):
        a = math.radians(45 * k + 22.5)
        x, z = cx + (G_R - .8) * math.cos(a), cz + (G_R - .8) * math.sin(a)
        if abs(((45 * k + 22.5) - TROON_HOEK + 180) % 360 - 180) < 20:
            continue
        W.zet(x, 2, z, "deepslate_brick_wall[east=none,north=none,south=none,up=true,waterlogged=false,west=none]")
        W.zet(x, 3, z, "soul_lantern[hanging=false,waterlogged=false]")
    # the shaft of the emmerlift comes in from the west: a straight tunnel east from its foot to the rim, shut by the bulkhead
    sx, sz = SCHACHT
    for x in range(sx + 2, math.floor(cx - math.sqrt(G_R * G_R - (cz - sz - .5) ** 2)) + 2):
        for z in range(sz - 1, sz + 2):
            W.vul(x, 2, z, x, 5, z, None)
            W.zet(x, 1, z, GAT)
        doos(W, (x, 1, sz - 2), (x, 6, sz - 2), DIEP)
        doos(W, (x, 1, sz + 2), (x, 6, sz + 2), DIEP)
        doos(W, (x, 6, sz - 1), (x, 6, sz + 1), DIEP)
    (a1, a2), (b1, b2), (c1, c2) = SCHOT
    doos(W, (a1, b1, c1), (a2, b2, c2), "spruce_planks")
    W.zet(sx + 5, 5, sz, HANG)
    # the liftkooi: a cage cell at the end of the +z corridor, its shaft up to y 28 (the ride; the cage is the game's model)
    kx, ky, kz = KOOI
    doos(W, (kx - 1, 2, kz - 1), (kx + 1, 29, kz + 1), None)
    doos(W, (kx - 1, 1, kz - 1), (kx + 1, 1, kz + 1), "waxed_cut_copper")
    doos(W, (kx - 1, 30, kz - 1), (kx + 1, 30, kz + 1), DIEP)
    W.zet(kx, 29, kz, KET)
    W.bord(kx + 2, 3, kz, ["LIFTKOOI", "Naar boven.", "Het ploeghuis.", ""], muur="west")


# ==================================================================================================================== spots
def gat_plek(hoek, r, y=2):
    c, s = gat_hoek(hoek)
    return (math.floor(G[0] + .5 + c * r), y, math.floor(G[2] + .5 + s * r))


def poort_ankers():
    """The spots in the mountain (real numbers; PL/kerker.json)."""
    return {"zone10_kerker_mijnpoort": DEUR_VOOR, "zone10_kerker_binnen": (5108, 34, -3034), "zone10_kerker_kooi_boven": KOOI_BOVEN}


def ankers():
    """The spots of the copy (old numbers; Java Z10KerkerPlekken adds D)."""
    a = {
        "zone10_kerker_aankomst": DEUR_BINNEN,
        "zone10_kerker_lampenkamer": (REK_X + 3, 26, -3056),
        "zone10_kerker_station": STATION,
        "zone10_kerker_trechter_onder": (TRECHTER[0], 17, TRECHTER[1] - TR_R + 2),
        "zone10_kerker_donkere_zaal": DZ,
        "zone10_kerker_cp1": (DZ_HEK[0] - 3, 17, -3088),
        "zone10_kerker_stuttengang": (5136, 14, -3082),
        "zone10_kerker_steunzaal": S,
        "zone10_kerker_cp2": (5108, 12, -3110),
        "zone10_kerker_natte_gang": (5108, 12, -3110),
        "zone10_kerker_emmerlift": (SCHACHT[0], 10, SCHACHT[1] + 2),
        "zone10_kerker_cp3": (SCHACHT[0] + 3, 2, SCHACHT[1]),
        "zone10_kerker_diepste_gat": G,
        "zone10_kerker_troon": gat_plek(TROON_HOEK, TROON_R),
        "zone10_kerker_archief": gat_plek(TROON_HOEK, G_R + 1.0, 3),
        "zone10_kerker_kiezelbaard": gat_plek(TROON_HOEK, 5.5),
        "zone10_kerker_liftkooi": KOOI,
    }
    for i, p in enumerate(POMPEN):
        a["zone10_kerker_pomp_%d" % (i + 1)] = (NG_X[1] + 1, 10, p)
    return a


# ==================================================================================================================== window, checks, template
def venster():
    W = A.Venster(5080, -3180, 5190, -3010, 0, 70)
    W.spoor()
    bouw(W)
    return W


def venster_poort():
    W = A.Venster(5096, -3050, 5120, -3012, 16, 44)
    W.spoor()
    poort(W)
    return W


def keur():
    import keuring
    W = venster()
    hx, (y1, y2), (za, zb) = DZ_HEK                         # the gates and the shaft as the game opens them
    W.vul(hx, y1, za, hx, y2, zb, None)
    (hx1, hx2), (hy1, hy2), hz = S_HEK
    W.vul(hx1, hy1, hz, hx2, hy2, hz, None)
    wi = W.idx.get(A.naam(WATER))
    if wi is not None:
        W.v[W.v == wi] = 0                                   # (knee-deep water: wading is walking; keuring does not walk water)
    A_ = ankers()
    loop = {k: dict(p=p) for k, p in A_.items() if k not in ("zone10_kerker_archief", "zone10_kerker_troon")}
    delen = {"aankomst+lampenkamer": [A_["zone10_kerker_aankomst"]], "trechter+zaal+gang+steunzaal+natte gang": [A_["zone10_kerker_trechter_onder"]],
             "diepste gat": [A_["zone10_kerker_cp3"]]}
    for naam, start in delen.items():
        print("==", naam)
        keuring.keur(W, start=start, ankers=loop, log=print, kamers=6)
    print("== schacht nul (in de berg)")
    P = venster_poort()
    keuring.keur(P, start=[DEUR_VOOR], ankers={k: dict(p=p) for k, p in poort_ankers().items()}, log=print, kamers=6)
    rots()
    return W


def rots():
    """Against the land slice's shapes, for what stays in the mountain (Schacht Nul): every carved cell at least 16 blocks (sideways) from a
    lava column of the Kathedraal, and at least 3 blocks of rock under any hall or gallery floor above it (the land's own tunnel excepted)."""
    land = None
    for p in (os.path.join(VR, "zone10"), os.path.join(MSS, "guhs_vw_z10_land", "tools", "vadsrijk", "zone10")):
        if os.path.exists(os.path.join(p, "vorm10.py")):
            land = p
            break
    if land is None:
        print("rots: land slice tools not found (skipped)")
        return
    sys.path.insert(0, land)
    import vorm10 as V
    from scipy.ndimage import distance_transform_edt as edt
    P = venster_poort()
    xs = np.arange(5040, 5230)
    zs = np.arange(-3220, -2990)
    X, Z = np.meshgrid(xs, zs, indexing="ij")
    low = np.full(X.shape, 999.)
    lava = np.zeros(X.shape, bool)
    for k in ("dieptal", "vergeten", "kathedraal"):
        m, vl, ce = V.hal(k, X + .5, Z + .5)
        low = np.where(m, np.minimum(low, vl), low)
        if k == "kathedraal":
            lava |= m & (vl < 12)
    for g in V.GAL:
        m, fl, ce = V.galerij(g, X + .5, Z + .5)
        low = np.where(m, np.minimum(low, fl), low)
    d = edt(~lava)
    gebouwd = P._raak[0] & (P.v == 0)
    fout, dmin = 0, 999
    for i, j, k in zip(*np.nonzero(gebouwd)):
        x, y, z = P.o[0] + i, P.o[1] + j, P.o[2] + k
        a, b = x - xs[0], z - zs[0]
        dmin = min(dmin, d[a, b])
        if d[a, b] < 16 or z < -3022 and low[a, b] < 900 and low[a, b] - 1 - y < 3:
            fout += 1
            if fout < 10:
                print("   ROTS te dun bij", (x, y, z), "lava", round(float(d[a, b]), 1), "vloer erboven", low[a, b])
    print("rots (schacht nul): %d lucht, kleinste afstand tot lava %.1f, fouten %d" % (int(gebouwd.sum()), dmin, fout))


def _schrijf(W, naam):
    import nbtsnel
    raak = W._raak[0]
    O = A.Omzet(W)
    onb = O.B.controleer(O.pal)
    if onb:
        raise SystemExit("onbekende blokken: %r" % (onb,))
    xs, ys, zs = np.nonzero(raak)
    o = [int(xs.min()), int(ys.min()), int(zs.min())]
    maat = tuple(int(q.max()) - o[i] + 1 for i, q in enumerate((xs, ys, zs)))
    ids = O.lut[W.v[xs, ys, zs]]
    gebruikt, inv = np.unique(ids, return_inverse=True)
    palette = [O.B.splits(O.pal.lijst[i]) if O.pal.lijst[i] != "minecraft:air" else O.B.splits("minecraft:cave_air") for i in gebruikt]
    hoek = [W.o[i] + o[i] for i in range(3)]
    be = {(p[0] - hoek[0], p[1] - hoek[1], p[2] - hoek[2]): n for p, n in W.be.items() if "sign" in W.get(*p)}
    pad = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "structure", "vadsrijk", "zone10", naam + ".nbt")
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    n = nbtsnel.schrijf(pad, maat, palette, (xs - o[0]).astype(np.int32), (ys - o[1]).astype(np.int32), (zs - o[2]).astype(np.int32), inv.astype(np.int32), be or None)
    print("sjabloon", naam, n, "blokken, hoek", hoek, "maat", maat, os.path.getsize(pad), "bytes")
    return hoek


def sjabloon():
    hoek = _schrijf(venster(), "diepe_mijn")
    print("   de kopie staat op", [hoek[i] + D[i] for i in range(3)], "(Java Z10KerkerPlekken.SJABLOON)")
    poort_hoek = _schrijf(venster_poort(), "schacht_nul")
    plekken(poort_hoek)


def plekken(hoek):
    """PL/kerker.json: the dungeon's area in the mountain (Schacht Nul, the POORT_BOX) and its anchors (the copy's spots are Java's)."""
    pad = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "vadsrijk", "zone10", "plekken", "kerker.json")
    pl = {k: list(v) for k, v in sorted(poort_ankers().items())}
    pl["zone10_kerker_sjabloon_poort"] = list(hoek)
    x1, x2, z1, z2, y1, y2 = POORT_BOX
    geb = [{"id": "zone10_diepe_mijn", "vorm": "doos", "x1": x1, "z1": z1, "x2": x2, "z2": z2, "minY": y1, "maxY": y2, "soort": "kerker",
            "lv": [88, 89], "hal": 3, "biome": "holleberg"}]
    data = {"gebouwd": False, "plekken": pl, "gebieden": geb}
    with open(pad, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, ensure_ascii=False, indent=1)
        f.write("\n")
    print("plekken", len(pl), "->", pad)


def plan():
    W = venster()
    for z in range(-3175, -3014, 2):
        r = ""
        for x in range(5090, 5180):
            kol = W.v[x - W.o[0], :, z - W.o[2]]
            r += "#" if (kol != 0).any() and not any(kol[y] == 0 and W._raak[0][x - W.o[0], y, z - W.o[2]] for y in range(W.s[1])) else (
                "." if any(W._raak[0][x - W.o[0], :, z - W.o[2]]) else " ")
        print(z, r)


if __name__ == "__main__":
    wat = sys.argv[1] if len(sys.argv) > 1 else "keur"
    {"keur": keur, "sjabloon": sjabloon, "plan": plan, "rots": rots}[wat]()
