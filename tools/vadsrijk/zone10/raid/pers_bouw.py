"""Zone 10 raid: De Grote Pers (zone 10 raid, 1-10 players): the inside of Maarschalk Drukduim's fortress, in its pocket far off the map.

Hall 6 in the world is the outside (the quay, the outer works, De Meterzaal, the Duimtuintje; slice hal6). This is the inside, bigger than what
fits in the hall (BOUWPLAN10 6): four parts from west to east, every part a room in solid deepslate, iron and felt-grey, cold white light behind
glass and orange oven slits; lava only in the ditch of part 1 (still source blocks in a basin, nothing burnable within 8).

Local coordinates (A = Z10RaidPlekken.anker(), feet on the main floor; floors are the block at y -1; east = +x):
  part 1 De Gracht      quay x -166..-145 (landing -153), bridge x -144..-111 z -2..2 over the lava ditch (lava y -16), the first Duim's frame
                        over x -133..-121, valve platform x -110..-80 (z -16..16), side doors (-94, +-16), portcullis x -79 (z -2..2, y 0..2)
  part 2 De Persvloer   hall x -72..-12 z -20..20 (ceiling y 15), belts z -10..-8 / 8..10 from x -62 to -26, pink safe tiles 3x3 round
                        (-52|-42|-32, 0), the second Duim's frame x -24..-16, Knarsbeen's catwalk y 8 at x -22..-18; portcullis x -11
  part 3 De Buizenpost  the tube mouth (2, 0, 0) in a small hall x -10..8; the tube hall x 9..61 (y 0..36) with glass tubes along buizen.json;
                        De Postkamer x 62..98 z -16..16 (floor y 29, ceiling y 46), sorting cabinets in front of Kwark (92, 30, 0); the drop tube
                        from (99, 30, 0) through the east wall down to (114, 0, 0)
  part 4 Drukduim       corridor x 104..117 z -3..3, round arena middle (140, 0, 0) radius 22 (ceiling y 21: De Grote Pers hangs under it), four
                        door alcoves (125|156, +-16), De Grote Meter on the east wall (x 160..163)

Output: src/main/resources/data/guhs/structure/vadsrijk/zone10/raid/pers_<i>_<j>.nbt (48 x 48 pieces of the box MIN..MAX, only blocks), and
src/main/resources/data/guhs/vadsrijk/zone10/raid/buizen.json (the tubes the capsules ride: Java reads it). Deterministic.
    python tools/vadsrijk/zone10/raid/pers_bouw.py
"""
import json
import math
import os
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HIER, "..", "..", "..", ".."))
ZONE8 = os.path.join(ROOT, "tools", "vadsrijk", "zone8")
sys.path[:0] = [ZONE8, os.path.join(ZONE8, "kit"), os.path.join(ROOT, "tools", "vadsrijk"), os.path.join(ROOT, "tools", "vadsrijk", "wereld")]
import adapter as A  # noqa: E402
from adapter import Mix, hash3  # noqa: E402

UIT = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "structure", "vadsrijk", "zone10", "raid")
BUIZEN = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "vadsrijk", "zone10", "raid", "buizen.json")
MIN, MAX = (-170, -24, -32), (169, 50, 31)
STUK = 48
NX, NZ = 8, 2
ROTS = Mix(("deepslate", 6), ("cobbled_deepslate", 2), ("tuff", 1), seed=7)
MUUR = Mix(("deepslate_bricks", 5), ("cracked_deepslate_bricks", 1), ("polished_deepslate", 2), seed=3)
VLOER = Mix(("polished_andesite", 4), ("smooth_stone", 3), ("andesite", 1), seed=5)
IJZER = "iron_block"
HEK = "iron_bars"
LAMP = "sea_lantern"
OVEN = "orange_stained_glass"

# ---- the tubes (local; the capsule's floor line; Java: Buizen) --------------------------------------------------------------------
SEG = {
    "start": dict(punten=[(2, 1, 0), (10, 1, 0), (16, 4, 0), (20, 7, 0)], links="w1_l", rechts="w1_r"),
    "w1_l": dict(punten=[(20, 7, 0), (25, 9, -6), (32, 12, -11), (40, 15, -11), (46, 18, -5), (49, 19, 0)], links="w2_l", rechts="w2_r"),
    "w1_r": dict(punten=[(20, 7, 0), (25, 9, 6), (32, 12, 11), (40, 15, 11), (46, 18, 5), (49, 19, 0)], links="w2_l", rechts="w2_r"),
    "w2_l": dict(punten=[(49, 19, 0), (53, 22, -6), (57, 26, -8), (59, 29, -4), (60, 31, 0)], volgende="eind"),
    "w2_r": dict(punten=[(49, 19, 0), (53, 22, 6), (57, 26, 8), (59, 29, 4), (60, 31, 0)], volgende="eind"),
    "eind": dict(punten=[(60, 31, 0), (64, 31, 0), (66, 31, 0)], uit=(67.0, 30.0, 0.0)),
    "val": dict(punten=[(99, 31, 0), (104, 27, 0), (108, 17, 0), (110, 8, 0), (112, 2, 0), (113, 1, 0)], uit=(114.5, 0.0, 0.0)),
}
STEMPELS = [("w1_l", 12.0), ("w1_r", 16.0), ("w2_l", 6.0), ("w2_r", 4.0)]
ZEGELS = [("start", 6.0), ("start", 13.0), ("w1_l", 6.0), ("w1_l", 20.0), ("w1_r", 9.0), ("w1_r", 22.0), ("w2_l", 9.5), ("w2_r", 8.0), ("eind", 3.0)]


def stairs(mat, facing, half="bottom"):
    return f"{mat}_stairs[facing={facing},half={half},shape=straight,waterlogged=false]"


def slab(mat, t="bottom"):
    return f"{mat}_slab[type={t},waterlogged=false]"


def lamp_plafond(W, x1, x2, z1, z2, y, stap=7):
    for x in range(x1, x2 + 1, stap):
        for z in range(z1, z2 + 1, stap):
            W.zet(x, y, z, LAMP)


def lantaarns(W, x1, x2, z, y, stap=8):
    for x in range(x1, x2 + 1, stap):
        W.zet(x, y, z, "lantern[hanging=true,waterlogged=false]")
        W.zet(x, y + 1, z, "iron_chain[axis=y,waterlogged=false]")


def kamer(W, x1, x2, z1, z2, y1, y2, vloer=VLOER, muur=MUUR):
    """A room: walls of muur one block round, the floor (y1 - 1) of vloer, air inside (y1..y2)."""
    W.vul(x1 - 1, y1 - 1, z1 - 1, x2 + 1, y2 + 1, z2 + 1, muur)
    W.vul(x1, y1 - 1, z1, x2, y1 - 1, z2, vloer)
    W.vul(x1, y1, z1, x2, y2, z2, None)


# ================================================================================================ part 1 De Gracht
def gracht(W):
    kamer(W, -166, -80, -18, 18, 0, 14)
    # the quay: stone bricks, a few crates "TE VERZENDEN"
    W.vul(-166, -1, -18, -145, -1, 18, Mix(("stone_bricks", 3), ("mossy_stone_bricks", 1), seed=11))
    for (x, z) in ((-163, -15), (-163, 15), (-160, -15), (-163, 12)):
        W.zet(x, 0, z, "barrel[facing=up,open=false]")
    # the lava ditch: a basin of still lava, deep down, closed walls of blackstone
    W.vul(-144, -18, -18, -111, -1, 18, "polished_blackstone_bricks")
    W.vul(-143, -16, -17, -112, -1, 17, None)
    W.vul(-143, -16, -17, -112, -16, 17, "lava")
    W.vul(-143, -17, -17, -112, -17, 17, "magma_block")
    # the bridge: the underside of the first Duim, iron and deepslate, rails of iron bars
    W.vul(-144, -2, -2, -111, -1, 2, "polished_deepslate")
    W.vul(-144, -1, -2, -111, -1, 2, Mix(("polished_deepslate", 3), ("deepslate_tiles", 2), seed=2))
    W.vul(-133, -1, -2, -121, -1, 2, Mix(("iron_block", 3), ("polished_blackstone", 1), seed=4))   # the press's plate
    for z in (-3, 3):
        W.vul(-144, -1, z, -111, -1, z, "polished_deepslate")
        W.vul(-144, 0, z, -111, 0, z, HEK)
    for x in range(-144, -110, 6):   # pillars down into the lava
        for z in (-3, 3):
            W.vul(x, -16, z, x, -2, z, "polished_blackstone_bricks")
    # the first Duim's frame: two towers and a beam with chains (the press itself is drawn: an entity)
    for x in (-135, -119):
        for z in (-5, 5):
            W.vul(x, -1, z, x + 1, 13, z, IJZER)
    W.vul(-135, 12, -5, -118, 13, 5, Mix((IJZER, 2), ("polished_deepslate", 1), seed=9))
    W.vul(-134, 12, -4, -119, 12, 4, None)
    # the valve platform
    W.vul(-110, -1, -16, -80, -1, 16, Mix(("polished_andesite", 3), ("deepslate_tiles", 2), ("iron_block", 1), seed=6))
    for (x, z) in ((-102, -10), (-92, 11), (-84, -6)):   # copper pipes from the ceiling to every valve
        W.vul(x, 2, z, x, 14, z, "waxed_cut_copper")
        W.zet(x, 2, z, "waxed_copper_grate")
    # the side doors the Persknechten come out of
    for z in (-1, 1):
        zz = z * 18
        W.vul(-95, 0, zz, -93, 2, zz + z * 3, None)
        W.vul(-96, -1, zz, -92, -1, zz + z * 3, VLOER)
        W.vul(-95, 0, zz + z * 3, -93, 2, zz + z * 3, "black_concrete")
    # light: cold white behind glass, oven slits
    lamp_plafond(W, -164, -82, -14, 14, 14)
    for x in range(-160, -82, 10):
        for z in (-19, 19):
            W.vul(x, 3, z, x + 2, 4, z, OVEN)
            W.vul(x, 3, z + (1 if z > 0 else -1), x + 2, 4, z + (1 if z > 0 else -1), "shroomlight")


# ================================================================================================ part 2 De Persvloer
def persvloer(W):
    kamer(W, -72, -12, -20, 20, 0, 15)
    W.vul(-72, -1, -20, -12, -1, 20, Mix(("polished_deepslate", 3), ("deepslate_tiles", 2), seed=12))
    for z in (-9, 9):   # the belts: dark rubber between iron edges
        W.vul(-62, -1, z - 1, -26, -1, z + 1, "black_concrete")
        W.vul(-62, -1, z - 2, -26, -1, z - 2, IJZER)
        W.vul(-62, -1, z + 2, -26, -1, z + 2, IJZER)
        for x in range(-62, -25, 3):
            W.zet(x, -1, z, "gray_concrete")
    for x in (-52, -42, -32):   # pink safe tiles
        W.vul(x - 1, -1, -1, x + 1, -1, 1, "pink_concrete")
    # the second Duim's frame at the end of the belts, Knarsbeen's catwalk above it (no way up: he is out of reach)
    for z in (-12, 12):
        W.vul(-25, -1, z, -24, 14, z + (1 if z > 0 else -1), IJZER)
    W.vul(-25, 12, -12, -15, 13, 12, Mix((IJZER, 2), ("polished_deepslate", 1), seed=8))
    W.vul(-22, 8, -18, -18, 8, 18, slab("polished_andesite", "top"))
    for x in (-22, -18):
        W.vul(x, 9, -18, x, 9, 18, HEK)
    W.vul(-22, 9, -18, -18, 9, -18, HEK)
    W.vul(-22, 9, 18, -18, 9, 18, HEK)
    W.vul(-21, 9, -17, -19, 11, 17, None)
    for z in (-15, -5, 5, 15):   # the levers he pulls
        W.zet(-20, 9, z, "lever[face=floor,facing=east,powered=false]")
    # crates of kandij from Dieptal by the belts (the crates themselves are drawn; a heap of empty ones round them)
    for z in (-1, 1):
        for (dx, dz) in ((0, 2), (1, 2), (0, 3)):
            W.zet(-66 + dx, 0, z * (14 + dz), "barrel[facing=up,open=false]")
    lamp_plafond(W, -70, -14, -18, 18, 15)
    lantaarns(W, -66, -30, -20 + 1, 10)
    lantaarns(W, -66, -30, 19, 10)


# ================================================================================================ part 3 De Buizenpost
def buizenpost(W):
    kamer(W, -10, 8, -8, 8, 0, 10)                    # the hall of the mouth
    kamer(W, 9, 61, -20, 20, 0, 36, vloer=Mix(("polished_deepslate", 2), ("deepslate_tiles", 1), seed=14))   # the tube hall
    # the mouth of the big tube: a copper ring round (2, 0..3, 0), open towards the player
    for y in range(0, 4):
        for z in (-2, 2):
            W.zet(1, y, z, "waxed_cut_copper")
            W.zet(3, y, z, "waxed_cut_copper")
    W.vul(1, 4, -2, 3, 4, 2, "waxed_cut_copper")
    W.vul(1, -1, -1, 3, -1, 1, "waxed_copper_grate")
    # glass tubes along the lines (hollow: glass outside, air inside), on posts in the tube hall
    for nm, s in SEG.items():
        if nm in ("val", "eind"):
            continue
        p = [(x + .5, y + .4, z + .5) for (x, y, z) in s["punten"]]
        if nm == "start":
            p = p[1:]
        W.buis(p, 2.3, "light_blue_stained_glass", keep=True)
    for nm, s in SEG.items():
        if nm == "val":
            continue
        p = [(x + .5, y + .4, z + .5) for (x, y, z) in s["punten"]]
        W.buis(p, 1.7, None)
    for nm in ("w1_l", "w1_r", "w2_l", "w2_r"):
        for (x, y, z) in SEG[nm]["punten"][1:-1]:
            if 9 <= x <= 61:
                W.vul(x, 0, z, x, y - 2, z, "polished_deepslate_wall")
    # stamps in the tube walls: a little iron block where each AFGEKEURD stamp comes out
    lamp_plafond(W, 12, 58, -16, 16, 36, 9)
    for x in range(12, 60, 8):   # the Pers inside: big gears and pipes along the walls
        for z in (-20, 20):
            W.vul(x, 2, z, x + 3, 5, z, "waxed_exposed_copper")
            W.vul(x + 1, 6, z, x + 2, 30, z, "waxed_cut_copper")
    # De Postkamer: the floor at y 29, sorting cabinets, a hole for the tube, the drop tube in the east wall
    kamer(W, 62, 98, -16, 16, 30, 46, vloer=Mix(("spruce_planks", 3), ("dark_oak_planks", 1), seed=21))
    W.vul(59, 30, -2, 66, 33, 2, None)                # the tube comes in through the west wall
    W.vul(62, 29, -2, 66, 29, 2, "spruce_planks")
    for x in (72, 78, 84):                             # rows of cabinets (letters in little drawers)
        for z0, z1 in ((-14, -4), (4, 14)):
            W.vul(x, 30, z0, x, 33, z1, "chiseled_bookshelf[facing=east,slot_0_occupied=false,slot_1_occupied=false,slot_2_occupied=false,"
                  "slot_3_occupied=false,slot_4_occupied=false,slot_5_occupied=false]")
    for z0, z1 in ((-7, -2), (2, 7)):                  # Kwark's cabinets: he hides behind them
        W.vul(89, 30, z0, 89, 32, z1, "barrel[facing=west,open=false]")
    W.vul(99, 30, -1, 101, 32, 1, None)                # the drop tube's mouth
    W.vul(99, 29, -1, 101, 29, 1, "waxed_copper_grate")
    lamp_plafond(W, 64, 96, -14, 14, 46, 8)
    for x in range(64, 98, 6):
        W.zet(x, 33, -17, OVEN)
        W.zet(x, 33, 17, OVEN)


# ================================================================================================ part 4 Drukduim
def drukduim(W):
    c = (140, 0)
    W.vorm(140 - 26, -2, -26, 140 + 26, 22, 26, lambda X, Y, Z: (X - c[0] - .5) ** 2 + Z ** 2 <= 25.5 ** 2, MUUR)
    W.vorm(140 - 24, 0, -24, 140 + 24, 21, 24, lambda X, Y, Z: (X - c[0] - .5) ** 2 + Z ** 2 <= 23.5 ** 2, None)
    W.vorm(140 - 24, -1, -24, 140 + 24, -1, 24, lambda X, Y, Z: (X - c[0] - .5) ** 2 + Z ** 2 <= 23.5 ** 2,
           Mix(("polished_deepslate", 3), ("deepslate_tiles", 2), ("iron_block", 1), seed=31))
    # rings on the floor: where the cushion baskets stand
    W.vorm(140 - 20, -1, -20, 140 + 20, -1, 20, lambda X, Y, Z: np.abs(np.hypot(X - c[0] - .5, Z) - 18) < .6, "gray_concrete")
    # the corridor from the drop tube
    kamer(W, 104, 117, -3, 3, 0, 5)
    W.vul(104, 6, -1, 113, 33, 1, None)                # the drop tube shaft (the capsule falls through it)
    W.vul(102, 26, -1, 104, 33, 1, None)
    W.vul(100, 29, -1, 104, 33, 1, None)
    W.buis([(x + .5, y + .4, z + .5) for (x, y, z) in SEG["val"]["punten"]], 1.7, None)
    W.vul(117, 0, -3, 118, 4, 3, None)
    # four door alcoves
    for (x, z) in ((125, -16), (156, -16), (125, 16), (156, 16)):
        dz = 1 if z > 0 else -1
        W.vul(x - 1, 0, z + dz * 3, x + 1, 2, z + dz * 6, None)
        W.vul(x - 1, 3, z + dz * 3, x + 1, 3, z + dz * 6, IJZER)
        W.vul(x - 1, 0, z + dz * 6, x + 1, 2, z + dz * 6, "black_concrete")
    # De Grote Meter on the east wall: dials with red hands
    for i, z in enumerate(range(-12, 13, 6)):
        for y0 in (4, 11):
            W.vul(161, y0, z - 2, 161, y0 + 4, z + 2, "white_concrete")
            W.zet(160, y0 + 2, z, "red_concrete")
            W.zet(160, y0 + 3 - (i % 2), z + (1 if i % 2 else 0), "red_concrete")
    W.vul(161, 17, -14, 161, 19, 14, "polished_blackstone")
    # the ceiling: De Grote Pers is drawn under it; light round the rim
    for a in range(0, 360, 30):
        x, z = 140 + 22 * math.cos(math.radians(a)), 22 * math.sin(math.radians(a))
        W.zet(round(x), 8, round(z), LAMP)
    lamp_plafond(W, 124, 156, -14, 14, 21, 8)


# ================================================================================================ build, check, write
def deuren(W):
    """The ways between the rooms, after all rooms stand (a room's walls would close them again)."""
    W.vul(-79, 0, -2, -73, 3, 2, None)               # part 1 -> 2: the portcullis and a short corridor
    W.vul(-79, -1, -2, -73, -1, 2, VLOER)
    W.vul(-79, 0, -2, -79, 2, 2, HEK)
    W.vul(-11, 0, -2, -11, 3, 2, None)               # part 2 -> 3: the portcullis in the shared wall
    W.vul(-11, -1, -2, -11, -1, 2, VLOER)
    W.vul(-11, 0, -2, -11, 2, 2, HEK)
    W.vul(8, 0, -6, 9, 8, 6, None)                    # the mouth's hall -> the tube hall
    W.vul(8, -1, -6, 9, -1, 6, VLOER)
    W.vul(59, 30, -2, 66, 33, 2, None)                # the tube into De Postkamer
    W.vul(98, 29, -1, 99, 29, 1, "waxed_copper_grate")  # the drop tube's mouth: you stand on the grate, the bars keep you from the shaft
    W.vul(101, 29, -1, 101, 32, 1, HEK)


def bouw():
    W = A.Venster(MIN[0], MIN[2], MAX[0] + 1, MAX[2] + 1, MIN[1], MAX[1] + 1)
    W.vul(-168, -20, -30, 168, 48, 30, ROTS)
    gracht(W)
    persvloer(W)
    buizenpost(W)
    drukduim(W)
    deuren(W)
    return W


def controleer(W):
    """The Java contract: stand spots (landings, valves, baskets, Kwark), headroom, the portcullises, the tube insides free, the arena round."""
    fout = []
    staan = [(-153, 0, 0), (-66, 0, 0), (-4, 0, 0), (114, 0, 0), (67, 30, 0), (92, 30, 0), (140, 0, 0), (-102, 0, -10), (-92, 0, 11), (-84, 0, -6),
             (-150, 0, 5), (-104, 0, -12), (-94, 0, 13), (-86, 0, -9), (-66, 0, 6), (-48, 0, 0), (-36, 0, 0), (70, 30, 0), (81, 30, 0), (124, 0, 0),
             (140, 0, -18), (140, 0, 18), (156, 0, 0), (66, 30, -13), (94, 30, 13), (86, 30, -14), (-27, 0, 0), (-20, 9, 0), (-64, 0, -14), (-64, 0, 14),
             (2, 0, 0), (99, 30, 0)]
    for (x, y, z) in staan:
        if W.leeg(x, y - 1, z) or not W.leeg(x, y, z) or not W.leeg(x, y + 1, z):
            fout.append("no stand spot at %s (%s / %s / %s)" % ((x, y, z), W.get(x, y - 1, z), W.get(x, y, z), W.get(x, y + 1, z)))
    for x in (-79, -11):
        for z in range(-2, 3):
            for y in range(3):
                if "iron_bars" not in W.get(x, y, z):
                    fout.append("no portcullis at %s" % ((x, y, z),))
    for nm, s in SEG.items():
        pts = s["punten"]
        for i in range(len(pts) - 1):
            a, b = np.array(pts[i], float), np.array(pts[i + 1], float)
            n = max(2, int(np.linalg.norm(b - a) * 2))
            for t in np.linspace(0, 1, n):
                p = a + (b - a) * t
                for dy in (-0.4, 1.1):
                    q = (math.floor(p[0] + .5), math.floor(p[1] + dy), math.floor(p[2] + .5))
                    if not W.leeg(*q) and "iron_bars" not in W.get(*q):   # (the guard bars of the drop tube: the capsule goes through)
                        fout.append("tube %s blocked at %s: %s" % (nm, q, W.get(*q)))
                        break
    return fout


def schrijf_buizen():
    o = {"segmenten": {}, "stempels": [list(s) for s in STEMPELS], "zegels": [list(s) for s in ZEGELS]}
    for nm, s in SEG.items():
        d = {"punten": [list(p) for p in s["punten"]]}
        for k in ("links", "rechts", "volgende"):
            if k in s:
                d[k] = s[k]
        if "uit" in s:
            d["uit"] = list(s["uit"])
        o["segmenten"][nm] = d
    os.makedirs(os.path.dirname(BUIZEN), exist_ok=True)
    with open(BUIZEN, "w", encoding="utf-8", newline="\n") as f:
        json.dump(o, f, indent=1)
        f.write("\n")


def schrijf(W):
    import verbind as V
    n = V.verbind_vol(W.v, W.pal, W.id, rand=0)
    O = A.Omzet(W)
    onb = O.B.controleer(O.pal)
    if onb:
        raise SystemExit("unknown blocks: %s" % onb)
    vol = O.lut[W.v]
    vol = A.hol(vol, O.op)
    os.makedirs(UIT, exist_ok=True)
    for f in os.listdir(UIT):
        if f.startswith("pers_") and f.endswith(".nbt"):
            os.remove(os.path.join(UIT, f))
    import nbtsnel
    tot = 0
    X, Y, Z = vol.shape
    stukken = []
    for i in range((X + STUK - 1) // STUK):
        for j in range((Z + STUK - 1) // STUK):
            sub = vol[i * STUK:(i + 1) * STUK, :, j * STUK:(j + 1) * STUK]
            if not sub.any():
                continue
            xs, ys, zs = np.nonzero(sub)
            geb, inv = np.unique(sub[xs, ys, zs], return_inverse=True)
            nbtsnel.schrijf(os.path.join(UIT, "pers_%d_%d.nbt" % (i, j)), sub.shape, [O.B.splits(O.pal.lijst[g]) for g in geb],
                            xs.astype(np.int32), ys.astype(np.int32), zs.astype(np.int32), inv.astype(np.int32), None)
            tot += len(xs)
            stukken.append((i, j))
    print("zone10raid pers: %d blocks in %d pieces %s, %d connection states" % (tot, len(stukken), stukken, n))
    return stukken


def main():
    W = bouw()
    fout = controleer(W)
    for f in fout:
        print("FOUT", f)
    if fout:
        raise SystemExit(1)
    schrijf(W)
    schrijf_buizen()


if __name__ == "__main__":
    main()
