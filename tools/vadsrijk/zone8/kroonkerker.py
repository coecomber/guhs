"""Zone 8: De Kroonruine, the dungeon UNDER the ruin (slice bazen + kerker; VERHAAL 3.8). Same interface as the veld modules:

    import kroonkerker; kroonkerker.bouw(W)          # after ruine.bouw (W = kit Venster, y window must reach 8..66)
    kroonkerker.ankers()                             # {id: (x, y, z)}: cells you stand in

Layout (walk heights): the foot of the ruin's shaft (y 60) - De Wachtkamer (y 60) with the gate - a long stair west and down -
De Zaal van Na U (y 49, De Deurwachters) - stair south - De Kruimelzaal (y 40, De Kruimelwacht) - De Wachtrij, stair east - the hall of
De Ronde Tafel (y 30, Het Lege Harnas) right under the ruin, with Guhrthur's food lift back up. Everything has a closed double shell
of stone (the underground of the countryside may be empty), all routes are half steps, the three doors are DICHT (the game opens them:
Z8Deuren / Kroonruine.java).

    python tools/vadsrijk/zone8/kroonkerker.py keur      walking check (with the ruin on top, when its module is found)
    python tools/vadsrijk/zone8/kroonkerker.py foto MAP  pictures of every room
    python tools/vadsrijk/zone8/kroonkerker.py sjabloon  writes data/guhs/structure/vadsrijk/zone8/kroonruine.nbt (the game places it
                                                         itself when the tiles do not have it)
Needs the kit of slice burchten-zuid (Z8_KIT = its folder, else ./kit).
"""
import math
import os
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
MSS = os.path.abspath(os.path.join(HIER, "..", "..", "..", ".."))
KIT = os.environ.get("Z8_KIT") or next((p for p in (os.path.join(HIER, "kit"), os.path.join(MSS, "guhs_vw_z8_wereld", "tools", "vadsrijk", "zone8", "kit"),
                                                    os.path.join(MSS, "guhs_vw_z8_veld", "tools", "vadsrijk", "zone8", "kit")) if os.path.isdir(p)), "kit")
sys.path.insert(0, KIT)
if HIER not in sys.path:
    sys.path.append(HIER)

import adapter as A  # noqa: E402
import rvorm as F  # noqa: E402
from adapter import Mix, hash3  # noqa: E402
from rvorm import trap, plaat, stam  # noqa: E402

PLEK = (5330, 68, -300)
# the rooms (middle block, walk height); Java: Z8KerkerPlekken
ZAAL_A = (5285, 49, -312)
ZAAL_B = (5285, 40, -257)
HAL = (5330, 30, -300)
R_A, R_B, R_HAL = 12, 12, 18
MARKER = (5270, 46, -312)                                # a chiseled block in the shell: "the dungeon is here" (KroonBouw)
MARKER_BLOK = "chiseled_tuff_bricks"

STEEN = Mix(("stone_bricks", 6), ("mossy_stone_bricks", 2), ("cracked_stone_bricks", 2), ("andesite", 1), seed=8, vlek=5)
ROTS = Mix(("stone", 3), ("andesite", 2), ("tuff", 1), seed=3, vlek=7)
VLOER = Mix(("polished_andesite", 5), ("stone_bricks", 2), ("andesite", 1), seed=5, vlek=4)
GROOT = Mix(("polished_deepslate", 3), ("deepslate_bricks", 2), ("cracked_deepslate_bricks", 1), seed=6, vlek=3)
KET = "iron_chain[axis=y,waterlogged=false]"
HANG = "lantern[hanging=true,waterlogged=false]"
LICHT = "light[level=13,waterlogged=false]"
KAARS = "white_candle[candles=3,lit=true,waterlogged=false]"
DEUR = Mix(("dark_oak_planks", 3), ("stripped_dark_oak_log[axis=y]", 1), seed=4)
PLAAT_V = plaat("polished_andesite")
KLEED = "purple_carpet"
HAL_KOEPEL = [17.8, 17.2, 16.4, 15.2, 13.6, 11.6, 9.0, 5.6]   # from y 42


# ==================================================================================================================== helpers
def _doos(W, a, b, mat):
    W.vul(a[0], a[1], a[2], b[0], b[1], b[2], mat)


def _rond(W, c, r, y0, prof, mat, hol=0.0):
    W.omw(c[0] + .5, c[2] + .5, y0, prof, mat, hol)


def trede(W, x, z, voet, breed_as, breed, mat=STEEN, hoog=4):
    """One column row of a stair: feet at `voet` (a multiple of .5); carves the room above it and lays a slab or a full block."""
    for q in range(-breed, breed + 1):
        px, pz = (x, z + q) if breed_as == "z" else (x + q, z)
        b = math.floor(voet)
        W.vul(px, b, pz, px, b + hoog, pz, None)
        if voet > b:
            W.zet(px, b, pz, PLAAT_V)
            W.zet(px, b - 1, pz, mat)
        else:
            W.zet(px, b - 1, pz, VLOER)
        W.vul(px, b - 3, pz, px, b - 2, pz, mat)


def fakkel(W, x, y, z, f):
    W.zet(x, y, z, "wall_torch[facing=%s]" % f)


def banier(W, x, y, z, f, kl):
    W.zet(x, y, z, "%s_wall_banner[facing=%s]" % (kl, f))


def schild_banieren(W, c, r, y, n, hoek0=0.0, kleuren=("red", "blue", "green", "purple"), over=()):
    """Long cloths against a round wall: three blocks of wool in a frame."""
    for k in range(n):
        if k in over:
            continue
        a = hoek0 + k / n * 2 * math.pi
        x, z = math.floor(c[0] + .5 + (r - .35) * math.cos(a)), math.floor(c[2] + .5 + (r - .35) * math.sin(a))
        kl = kleuren[k % len(kleuren)]
        W.vul(x, y, z, x, y + 2, z, kl + "_wool")
        W.zet(x, y + 3, z, "stripped_dark_oak_log[axis=y]")


def luchter(W, x, y, z, hoog):
    """A lantern on a chain from the ceiling down to y."""
    for q in range(1, 20):
        if not W.leeg(x, y + q, z):
            break
        W.zet(x, y + q, z, KET)
    W.zet(x, y, z, HANG)


# ==================================================================================================================== the build
def bouw(W, x=PLEK[0], y=PLEK[1], z=PLEK[2], log=None):
    if (x, y, z) != PLEK:
        W = W.verschoven(x - PLEK[0], y - PLEK[1], z - PLEK[2])
    schil(W)
    uithollen(W)
    wachtkamer(W)
    zaal_a(W)
    zaal_b(W)
    wachtrij(W)
    hal(W)
    deuren(W)
    W.zet(*MARKER, MARKER_BLOK)
    for k, p in ankers().items():
        W.anker(k, *p)


def schil(W):
    """The shells: solid masonry two blocks thick round every room and passage."""
    _doos(W, (5324, 58, -319), (5340, 64, -307), ROTS)                                      # Wachtkamer (never into the ruin's shaft)
    for i in range(0, 26):                                                                  # stair west (5324 -> 5299)
        px = 5324 - i
        v = 60 if i < 2 else 60 - (i - 1) * .5
        v = max(49, v)
        _doos(W, (px, math.floor(v) - 3, -315), (px, math.floor(v) + 6, -309), ROTS)
    _rond(W, ZAAL_A, R_A, 46, [15.4] * 13 + [14.4, 13, 11, 7], ROTS)                        # Zaal van Na U
    for i in range(0, 30):                                                                  # stair south (z -299 -> -270)
        pz = -299 + i
        v = max(40, min(49, 49 - (i - 2) * .5))
        _doos(W, (5282, math.floor(v) - 3, pz), (5288, math.floor(v) + 6, pz), ROTS)
    _rond(W, ZAAL_B, R_B, 37, [15.4] * 13 + [14.4, 13, 11, 7], ROTS)                        # Kruimelzaal
    for i in range(0, 37):                                                                  # De Wachtrij (x 5298 -> 5334)
        px = 5298 + i
        v = max(30, min(40, 40 - (i - 3) * .5))
        _doos(W, (px, math.floor(v) - 3, -262), (px, math.floor(v) + 7, -252), ROTS)
    _doos(W, (5326, 27, -282), (5334, 37, -252), ROTS)                                      # to the hall
    _rond(W, HAL, R_HAL, 27, [21.2] * 15 + [r + 3.2 for r in HAL_KOEPEL] + [6, 4], ROTS)    # the hall
    _doos(W, (5326, 27, -324), (5334, 37, -317), ROTS)                                      # the lift's niche


def uithollen(W):
    """The rooms: air, inner walls and floors."""
    # De Wachtkamer + the opening in the ruin's shaft wall
    _doos(W, (5325, 59, -318), (5339, 64, -307), STEEN)
    _doos(W, (5326, 60, -317), (5338, 63, -307), None)
    _doos(W, (5326, 59, -317), (5338, 59, -307), VLOER)
    for px in (5331, 5332, 5333):
        for pz in (-306, -305, -304):
            if math.hypot(px + .5 - 5330, pz + .5 + 300) > 4.25:
                W.vul(px, 60, pz, px, 62, pz, None)
                W.zet(px, 59, pz, VLOER)
                W.zet(px, 63, pz, STEEN)
    # stair west: landing 5324..5323, 22 half steps 5322..5301, landing 5300..5298
    for px in range(5298, 5325):
        v = 60 if px >= 5323 else max(49, 60 - (5323 - px) * .5)
        b = math.floor(v)
        _doos(W, (px, b - 2, -314), (px, b + 5, -310), STEEN)
    # De Zaal van Na U
    _rond(W, ZAAL_A, R_A, 47, [13.6] * 11 + [12.8, 11.4, 9.4, 6], STEEN)
    _rond(W, ZAAL_A, R_A, 49, [12.4] * 7 + [11.8, 10.6, 8.8, 6, 3], None)
    _rond(W, ZAAL_A, R_A, 48, [12.4], VLOER)
    # stair south: landing -298..-297, 18 half steps -296..-279, landing -278..-270
    for pz in range(-299, -269):
        v = 49 if pz <= -297 else max(40, 49 - (pz + 297) * .5)
        b = math.floor(v)
        _doos(W, (5283, b - 2, pz), (5287, b + 5, pz), STEEN)
    # De Kruimelzaal
    _rond(W, ZAAL_B, R_B, 38, [13.6] * 11 + [12.8, 11.4, 9.4, 6], STEEN)
    _rond(W, ZAAL_B, R_B, 40, [12.4] * 7 + [11.8, 10.6, 8.8, 6, 3], None)
    _rond(W, ZAAL_B, R_B, 39, [12.4], VLOER)
    W.vul(5284, 40, -271, 5286, 43, -269, None)
    W.vul(5284, 39, -271, 5286, 39, -269, VLOER)
    # De Wachtrij: 5 wide, landing 5298..5301, 20 half steps 5302..5321, then flat
    for px in range(5297, 5334):
        v = 40 if px <= 5301 else max(30, 40 - (px - 5301) * .5)
        b = math.floor(v)
        _doos(W, (px, b - 2, -260), (px, b + 6, -254), STEEN)
    _doos(W, (5327, 28, -283), (5333, 36, -254), STEEN)
    _doos(W, (5328, 30, -283), (5332, 35, -255), None)
    _doos(W, (5328, 29, -283), (5332, 29, -255), VLOER)
    # the hall
    _rond(W, HAL, R_HAL, 28, [19.4] * 14 + [r + 1.6 for r in HAL_KOEPEL] + [4], STEEN)
    _rond(W, HAL, R_HAL, 30, [18.4] * 12 + HAL_KOEPEL, None)
    _rond(W, HAL, R_HAL, 29, [18.4], VLOER)
    _doos(W, (5328, 30, -283), (5332, 35, -280), None)
    # the stairs, through the walls
    for px in range(5297, 5325):
        trede(W, px, -312, 60 if px >= 5323 else max(49, 60 - (5323 - px) * .5), "z", 1)
    for pz in range(-300, -268):
        trede(W, 5285, pz, 49 if pz <= -297 else max(40, 49 - (pz + 297) * .5), "x", 1)
    for px in range(5297, 5333):
        trede(W, px, -257, 40 if px <= 5301 else max(30, 40 - (px - 5301) * .5), "z", 2, hoog=5)
    # the lift's niche in the north
    _doos(W, (5327, 28, -322), (5333, 35, -317), STEEN)
    _doos(W, (5328, 30, -321), (5332, 34, -317), None)
    _doos(W, (5328, 29, -321), (5332, 29, -317), VLOER)


def wachtkamer(W):
    for px in range(5326, 5339):                                                            # a purple runner to the gate
        if px <= 5333:
            W.zet(px, 60, -312, KLEED)
    for pz in range(-311, -306):
        W.zet(5332, 60, pz, KLEED)
    for q, pz in enumerate((-316, -314, -310, -308)):                                       # benches: the waiting room
        W.zet(5338, 60, pz, trap("dark_oak", "east"))
    for px in (5328, 5330, 5334, 5336):
        W.zet(px, 60, -317, trap("dark_oak", "north"))
    W.zet(5326, 60, -317, "decorated_pot[cracked=false,facing=south,waterlogged=false]")
    W.zet(5338, 60, -317, "barrel[facing=up,open=false]")
    for px in (5329, 5335):
        fakkel(W, px, 62, -317, "south")
    fakkel(W, 5338, 62, -312, "west")
    fakkel(W, 5326, 62, -309, "east")
    fakkel(W, 5326, 62, -315, "east")
    W.bord(5329, 61, -307, ["WACHTKAMER", "neem een", "nummer", "(of twee)"], muur="north")
    W.bord(5336, 61, -307, ["Nu aan de", "beurt: niemand.", "Na u.", ""], muur="north")
    W.bord(5326, 61, -310, ["NA U", "", "", ""], muur="east")
    W.bord(5326, 61, -314, ["NEE,", "NA U", "", ""], muur="east")
    W.zet(5337, 63, -315, HANG)
    W.zet(5327, 63, -308, HANG)
    # the food lift's hatch (the way back down for who has been): a counter in the north east corner
    W.zet(5338, 60, -316, "barrel[facing=up,open=false]")
    W.zet(5337, 60, -317, "smoker[facing=south,lit=false]")
    for px in range(5308, 5324, 5):                                                         # torches along the stair
        b = math.floor(60 - (5323 - px) * .5)
        fakkel(W, px, b + 2, -311, "north")
        fakkel(W, px, b + 2, -313, "south")
    fakkel(W, 5301, 51, -311, "north")


def zaal_a(W):
    cx, vy, cz = ZAAL_A
    _rond(W, ZAAL_A, R_A, 48, [8.4], "polished_diorite", hol=1.0)
    _rond(W, ZAAL_A, R_A, 48, [4.4], "gold_block", hol=.8)
    _rond(W, ZAAL_A, R_A, 48, [3.4], GROOT)
    for pz in range(cz + 4, cz + 13):                                                       # the runner to the door in the south
        W.zet(cx, vy, pz, KLEED)
    for k in range(8):                                                                      # half pillars with light
        a = math.radians(22.5 + 45 * k)
        px, pz = math.floor(cx + .5 + 11.4 * math.cos(a)), math.floor(cz + .5 + 11.4 * math.sin(a))
        W.vul(px, vy, pz, px, vy + 6, pz, "polished_andesite")
        W.zet(px, vy + 3, pz, "chiseled_stone_bricks")
    schild_banieren(W, ZAAL_A, 12.4, vy + 3, 8, kleuren=("purple", "red", "purple", "blue", "purple", "green", "purple", "yellow"), over=(0, 2))
    luchter(W, cx - 4, vy + 6, cz, 4)
    luchter(W, cx + 4, vy + 6, cz, 4)
    luchter(W, cx, vy + 6, cz - 4, 4)
    luchter(W, cx, vy + 6, cz + 4, 4)
    for (dx, dz) in ((-8, 0), (0, -8), (6, 6), (-6, 6), (6, -6), (-6, -6)):
        W.zet(cx + dx, vy + 4, cz + dz, LICHT)
    # two plinths beside the south door: here the guards have stood
    for q in (-3, 3):
        W.zet(cx + q, vy, cz + 11, "polished_diorite_slab[type=bottom,waterlogged=false]")
    for q, t in ((-3, ["NA U", "", "", ""]), (3, ["NEE,", "NA U", "", ""])):
        W.bord(cx + q, vy + 2, cz + 11, t, muur="north") if W.get(cx + q, vy + 2, cz + 12) != "minecraft:air" else None


def zaal_b(W):
    cx, vy, cz = ZAAL_B
    _rond(W, ZAAL_B, R_B, 39, [12.4], Mix(("oak_planks", 4), ("spruce_planks", 2), ("stripped_oak_log[axis=x]", 1), seed=3, vlek=3))
    _rond(W, ZAAL_B, R_B, 39, [9.4], "spruce_planks", hol=.9)
    _rond(W, ZAAL_B, R_B, 39, [3.2], "smooth_sandstone")
    # shelves full of jars: three hundred years of crumbs, sorted
    for k in range(16):
        a = math.radians(11.25 + 22.5 * k)
        if abs(math.cos(a)) > .95 and math.cos(a) > 0 or abs(math.sin(a)) > .95 and math.sin(a) < 0:
            continue
        px, pz = math.floor(cx + .5 + 11.7 * math.cos(a)), math.floor(cz + .5 + 11.7 * math.sin(a))
        W.zet(px, vy, pz, "barrel[facing=up,open=false]")
        W.zet(px, vy + 1, pz, "decorated_pot[cracked=false,facing=north,waterlogged=false]" if k % 3 else "barrel[facing=up,open=false]")
        W.zet(px, vy + 2, pz, "chiseled_bookshelf[facing=north,slot_0_occupied=true,slot_1_occupied=false,slot_2_occupied=true,slot_3_occupied=true,"
                              "slot_4_occupied=false,slot_5_occupied=true]" if k % 2 else "honeycomb_block")
    for k in range(9):                                                                      # swept piles along the wall, very tidy
        a = math.radians(200 + 16 * k)
        px, pz = math.floor(cx + .5 + 9.8 * math.cos(a)), math.floor(cz + .5 + 9.8 * math.sin(a))
        if W.leeg(px, vy, pz):
            W.zet(px, vy, pz, "yellow_carpet" if k % 2 else "brown_carpet")
    for (dx, dz) in ((-5, -5), (5, -5), (-5, 5), (5, 5)):
        luchter(W, cx + dx, vy + 6, cz + dz, 3)
    for (dx, dz) in ((-8, 0), (0, 8), (8, 0), (0, 0), (0, -8)):
        W.zet(cx + dx, vy + 4, cz + dz, LICHT)
    W.bord(cx + 2, vy + 2, cz - 11, ["Kruimels 1 t/m", "4.218.906:", "geteld.", "Na u."], muur="south") if W.get(cx + 2, vy + 2, cz - 12) != "minecraft:air" else None
    for pz in (-290, -282, -276):                                                           # torches on the stair south
        b = math.floor(max(40, min(49, 49 - (pz + 297) * .5)))
        fakkel(W, 5286, b + 2, pz, "west")
        fakkel(W, 5284, b + 2, pz, "east")


def wachtrij(W):
    """The queue corridor: ropes, numbers, and who has been waiting for three hundred years."""
    for i, px in enumerate(range(5304, 5327, 4)):
        v = 40 if px <= 5301 else max(30, 40 - (px - 5301) * .5)
        b = math.floor(v)
        fakkel(W, px, b + 2, -255, "north")
        fakkel(W, px, b + 2, -259, "south")
    for i, pz in enumerate((-262, -266, -270, -274, -278)):                                 # statues in the last stretch, both sides
        for px, f in ((5328, "east"), (5332, "west")):
            W.zet(px, 30, pz, "polished_andesite")
            W.zet(px, 31, pz, "chiseled_stone_bricks")
            W.zet(px, 32, pz, "lantern[hanging=false,waterlogged=false]")
            W.bord(px, 31, pz + 1, ["NUMMER", str(2 * i + (1 if px == 5328 else 2)), "", "(wacht nog)"], muur="south")
    for pz in range(-283, -254):
        W.zet(5330, 30, pz, KLEED)
    for px in range(5322, 5330):
        W.zet(px, 30, -257, KLEED)
    for pz in (-260, -272, -280):
        W.zet(5330, 35, pz, HANG)
    W.zet(5327, 35, -257, HANG)
    W.zet(5330, 33, -257, LICHT)


def hal(W):
    cx, vy, cz = HAL
    _rond(W, HAL, R_HAL, 29, [16.4], "polished_diorite", hol=1.0)
    _rond(W, HAL, R_HAL, 29, [12.4], GROOT)
    _rond(W, HAL, R_HAL, 29, [10.4], "gold_block", hol=.7)
    _rond(W, HAL, R_HAL, 29, [8.4], Mix(("smooth_stone", 3), ("polished_diorite", 2), seed=2, vlek=3))
    _rond(W, HAL, R_HAL, 29, [4.6], "dark_oak_planks")
    # the Round Table: top slabs on one fat trunk, the plate in the middle
    _rond(W, HAL, R_HAL, 30, [3.9], "dark_oak_slab[type=top,waterlogged=false]")
    _rond(W, HAL, R_HAL, 30, [3.9], "spruce_slab[type=top,waterlogged=false]", hol=.9)
    _rond(W, HAL, R_HAL, 30, [1.3], "stripped_dark_oak_log[axis=y]")
    W.zet(cx, vy + 1, cz, "light_weighted_pressure_plate[power=0]")
    for (dx, dz) in ((2, 0), (-2, 0), (0, 2), (0, -2)):
        W.zet(cx + dx, vy + 1, cz + dz, KAARS)
    # eight chairs (free lanes on the four winds); three have a colour, one is cracked: yours
    for k, (px, pz, f, hout) in enumerate(STOELEN):
        W.zet(px, vy, pz, trap(hout, f))
    for k in range(10):                                                                     # pillars
        a = math.radians(36 * k)
        px, pz = cx + .5 + 15 * math.cos(a), cz + .5 + 15 * math.sin(a)
        W.omw(px, pz, vy, [1.5, 1.2] + [1.0] * 8 + [1.3, 1.8, 2.2], STEEN)
        W.zet(px, vy + 4, pz, "chiseled_stone_bricks")
    for k in range(10):                                                                     # cloths between the pillars, light behind
        a = math.radians(18 + 36 * k)
        px, pz = math.floor(cx + .5 + 18.1 * math.cos(a)), math.floor(cz + .5 + 18.1 * math.sin(a))
        if abs(px - cx) <= 3 and (pz > cz or pz < cz):
            continue
        W.vul(px, vy + 3, pz, px, vy + 8, pz, ("red_wool", "blue_wool", "green_wool")[k % 3])
        W.zet(px, vy + 9, pz, "gold_block")
        W.zet(px, vy + 2, pz, "shroomlight")
    # the chandelier: a crown of gold and lanterns over the table
    for k in range(48):
        a = k / 48 * 2 * math.pi
        px, pz = cx + .5 + 5.2 * math.cos(a), cz + .5 + 5.2 * math.sin(a)
        W.zet(px, vy + 11, pz, "gold_block" if k // 3 % 2 else "raw_gold_block")
        if k % 12 == 0:
            W.zet(px, vy + 10, pz, HANG)
            W.zet(px, vy + 12, pz, "gold_block")
            for q in range(vy + 13, vy + 20):
                if W.leeg(px, q, pz):
                    W.zet(px, q, pz, KET)
    for k in range(8):
        a = math.radians(45 * k)
        W.zet(cx + .5 + 12 * math.cos(a), vy + 6, cz + .5 + 12 * math.sin(a), LICHT)
        W.zet(cx + .5 + 7 * math.cos(a), vy + 5, cz + .5 + 7 * math.sin(a), LICHT)
    W.zet(cx, vy + 9, cz, LICHT)
    # the food lift of Guhrthur in the north: a platform on chains under a little roof
    for px in (5328, 5332):
        for q in range(30, 35):
            W.zet(px, q, -321, KET)
    W.vul(5329, 29, -321, 5331, 29, -319, "dark_oak_planks")
    W.zet(5330, 29, -320, "lodestone")
    W.vul(5329, 34, -321, 5331, 34, -321, "dark_oak_slab[type=bottom,waterlogged=false]")
    for px in (5328, 5332):
        W.zet(px, 33, -318, HANG)
        W.zet(px, 34, -318, "stone_bricks")
    W.bord(5327 + 1, 31, -320, ["ETENSLIFT", "van Koning", "Guhrthur", "(de soep eerst)"], muur="east")


#: the chairs: (x, z, facing of the stair's back, wood); 0 = yours (cracked), 1 Beer, 2 Zwaan, 3 Hert
STOELEN = [(5330 - 2, -300 + 5, "south", "mossy_cobblestone"), (5330 + 5, -300 - 2, "east", "mangrove"), (5330 + 5, -300 + 2, "east", "warped"),
           (5330 - 5, -300 - 2, "west", "jungle"), (5330 - 5, -300 + 2, "west", "dark_oak"), (5330 + 2, -300 + 5, "south", "dark_oak"),
           (5330 - 2, -300 - 5, "north", "dark_oak"), (5330 + 2, -300 - 5, "north", "dark_oak")]


#: id -> (from, to, what opens it); the same rows as Z8Deuren (Z8KerkerRegistry)
DEUREN = {"z8_kerker_poort": ((5325, 60, -313), (5325, 62, -311), "z8_hq05 (z8_kerker:open)"),
          "z8_kerker_deur_na_u": ((5284, 49, -299), (5286, 51, -299), "De Deurwachters opgevrolijkt"),
          "z8_kerker_deur_kruimels": ((5298, 40, -258), (5298, 42, -256), "De Kruimelwacht opgevrolijkt")}


def deuren(W):
    # the gate: a frame of logs, planks with iron studs; the walls round the three openings are closed up to the ceiling
    for px in (5324, 5325):
        _doos(W, (px, 60, -314), (px, 64, -310), STEEN)
        _doos(W, (px, 60, -313), (px, 62, -311), None)
    _doos(W, (5283, 49, -299), (5287, 54, -299), STEEN)
    _doos(W, (5298, 40, -260), (5298, 46, -254), STEEN)
    for id_, (a, b, wat) in DEUREN.items():
        _doos(W, a, b, DEUR)
        m = ((a[0] + b[0]) // 2, a[1] + 1, (a[2] + b[2]) // 2)
        W.zet(*m, "stripped_dark_oak_wood[axis=y]")
        W.deurregel(id_, *m, wat)
    W.bord(5326, 62, -312, ["DE RONDE TAFEL", "Na u.", "Nee, na u.", "(tot je mag)"], muur="east")
    W.bord(5285, 52, -300, ["NA U", "", "", ""], muur="north")
    W.bord(5297, 43, -257, ["NA U", "", "", ""], muur="west")


def ankers():
    return {"z8_kerker_poort_voor": (5328, 60, -312), "z8_kerker_poort_achter": (5323, 60, -312), "z8_kerker_zaal_a": (5296, 49, -312),
            "z8_kerker_deur_a_voor": (5285, 49, -302), "z8_kerker_deur_a_achter": (5285, 49, -297), "z8_kerker_zaal_b": (5285, 40, -268),
            "z8_kerker_deur_b_voor": (5295, 40, -257), "z8_kerker_deur_b_achter": (5300, 40, -257), "z8_kerker_wachtrij": (5330, 30, -266),
            "z8_kerker_tafel": (5330, 30, -290), "z8_ronde_tafel": (5330, 30, -292), "z8_kerker_lift": (5330, 30, -320), "z8_kerker_luik_lift": (5336, 60, -315)}


# ==================================================================================================================== checks
def venster(met_ruine=True):
    W = A.Venster(5262, -368, 5398, -232, 2, 100)
    ruine = None
    for p in (HIER, os.path.join(KIT, "..")):
        if os.path.exists(os.path.join(p, "ruine.py")):
            sys.path.append(p)
            import ruine
            break
    if met_ruine and ruine is not None:
        W.vul(5262, 2, -368, 5397, 67, -233, "stone")
        W.vul(5262, 68, -368, 5397, 99, -233, None)
        ruine.bouw(W)
    W.spoor()
    bouw(W)
    return W


def keur():
    import keuring
    W = venster()
    start = [(5330, 68, -280)]
    # with the doors shut only the waiting room is reached; then one by one
    L = keuring.Lopen(W)
    print("punten:", len(L.n))
    for id_, (a, b, wat) in DEUREN.items():
        _doos(W, a, b, None)
    R = keuring.keur(W, start=start, log=print)
    return R


def foto(map_, welke=None):
    import opname
    W = venster()
    shots = [dict(naam="wachtkamer", pos=(5337.5, 62, -308), kijk=(5326, 60.5, -314), fov=85),
             dict(naam="trap", pos=(5323.5, 61.8, -311.5), kijk=(5300, 50, -311.5), fov=75),
             dict(naam="zaal_a", pos=(5297, 52, -312), kijk=(5280, 50, -309), fov=90),
             dict(naam="deur_a", pos=(5285.5, 51, -309), kijk=(5285.5, 50.5, -299), fov=75),
             dict(naam="zaal_b", pos=(5285.5, 43, -268), kijk=(5286, 41, -252), fov=90),
             dict(naam="wachtrij", pos=(5330.5, 32, -258), kijk=(5330.5, 32, -290), fov=75),
             dict(naam="hal", pos=(5330.5, 35, -283.5), kijk=(5330.5, 33, -306), fov=95),
             dict(naam="hal_op", pos=(5344, 32, -300), kijk=(5326, 37, -301), fov=95),
             dict(naam="lift", pos=(5330.5, 32, -309), kijk=(5330.5, 31.5, -322), fov=70)]
    shots = [s for s in shots if not welke or s["naam"] in welke]
    opname.foto(W, shots, uit=map_, klad=True, b=1280, h=800, spp=12, threads=2)


def sjabloon():
    sys.path.append(os.path.join(HIER, "..", "wereld"))
    import nbtsnel
    W = venster(met_ruine=False)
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
    pad = os.path.join(HIER, "..", "..", "..", "src", "main", "resources", "data", "guhs", "structure", "vadsrijk", "zone8", "kroonruine.nbt")
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    n = nbtsnel.schrijf(pad, maat, palette, (xs - o[0]).astype(np.int32), (ys - o[1]).astype(np.int32), (zs - o[2]).astype(np.int32), inv.astype(np.int32), be or None)
    print("sjabloon", n, "blokken, hoek", hoek, "maat", maat, os.path.getsize(pad), "bytes")


if __name__ == "__main__":
    wat = sys.argv[1] if len(sys.argv) > 1 else "keur"
    if wat == "keur":
        keur()
    elif wat == "foto":
        foto(sys.argv[2], sys.argv[3:])
    else:
        sjabloon()
