"""Zone 11 raid: Het Hof van Nooitgenoeg (lv 99, 1-10 players): the court of the Grauwe Keizer-Mika, in its pocket far off the map.

In the world the Burcht is only the outside: De Duimpoort, De Poortkamer (Fluister, Hendel, the cushion, Drukduim in the door; slice land4 builds
the room) and one gallery. This is the inside, bigger than the real burchtring (BOUWPLAN11 7): four parts from west to east, all on ONE floor
(feet y 0, no step anywhere: halve stapjes by construction). A deftig, grey court: cream quartz and calcite, grey carpets, dark oak railings,
gold trims; the cellar in deepslate; the hall before the troondeur tall, with pink light from the Schaal behind the door.

Local coordinates (A = Z11RaidPlekken.anker(), feet on the main floor; floors are the block at y -1; east = +x):
  part 1 De Wachtrij    three zigzag rooms x -230..-176 | -172..-118 | -114..-60 (z -14..14, ceiling y 12), railings at z -5 / +5 make
                        three lanes (z -10, 0, 10); the gates between the rooms (iron bars) at x -174 (z 8..12) and x -116 (z -12..-8);
                        the loket room x -56..-36 behind a gate at x -58 (z 8..12); the loket desk (-40, 0, 0); the door to part 2 x -34
                        (z -2..2)
  part 2 De Loketzaal   round hall, middle (0, 0, 0), radius 22 (ceiling y 16), the corridor x -33..-22 (z -2..2) from the loket door;
                        four loket booths (red, yellow, blue, green) on the diagonals, four stamp posts on the axes (radius 8), six hooters
                        round the wall; the exit x 22..33 (z -2..2), bars at x 26
  part 3 De Kale Kerker corridors 3 wide (ceiling y 5): the main one z -1..1 x 34..124, the north z -17..-15 and south z 15..17 x 40..120, cross
                        corridors at x 40..42, 70..72, 100..102; alcoves for the three jailers (56, -20), (86, 20), (110, 4); the cages
                        (checkpoints) at x 36, 71, 101; Brie by the north corridor (44, 0, -16); the cell hall of Mascarpone x 126..160
                        (z -14..14, ceiling y 10) behind bars at x 124 (z -1..1); Piepvel's cell (157, 0, 10); the way on x 161..178
                        (z -2..2), bars at x 163
  part 4 De Troondeur   the hall x 180..262 (z -16..16, ceiling y 28); the troondeur at x 263..264 (z -6..6, y 0..14), the light of the Schaal
                        behind it (x 265..272); Drukduim stands in the door (261, 0, 0); six flowers of hq15 on the floor

Output: src/main/resources/data/guhs/structure/vadsrijk/zone11/raid/hof_<i>_<j>.nbt (48 x 48 pieces of the box MIN..MAX, only blocks).
Deterministic.
    python tools/vadsrijk/zone11/raid/hof_bouw.py
"""
import math
import os
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HIER, "..", "..", "..", ".."))
ZONE8 = os.path.join(ROOT, "tools", "vadsrijk", "zone8")
sys.path[:0] = [ZONE8, os.path.join(ZONE8, "kit"), os.path.join(ROOT, "tools", "vadsrijk"), os.path.join(ROOT, "tools", "vadsrijk", "wereld")]
import adapter as A  # noqa: E402
from adapter import Mix  # noqa: E402

UIT = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "structure", "vadsrijk", "zone11", "raid")
MIN, MAX = (-240, -6, -32), (287, 32, 31)
STUK = 48
NX, NZ = 11, 2
ROTS = Mix(("deepslate", 6), ("cobbled_deepslate", 2), ("tuff", 1), seed=17)
MUUR = Mix(("calcite", 4), ("smooth_quartz", 3), ("diorite", 1), seed=13)
VLOER = Mix(("polished_diorite", 3), ("smooth_quartz", 2), ("calcite", 1), seed=15)
KELDERMUUR = Mix(("deepslate_bricks", 5), ("cracked_deepslate_bricks", 1), ("polished_deepslate", 2), seed=23)
KELDERVLOER = Mix(("polished_deepslate", 3), ("deepslate_tiles", 2), ("cobbled_deepslate", 1), seed=25)
HEK = "iron_bars[east=false,north=true,south=true,west=false,waterlogged=false]"
HEK_X = "iron_bars[east=true,north=false,south=false,west=true,waterlogged=false]"
LAMP = "sea_lantern"
GOUD = "gold_block"
LOPER = "gray_carpet"

#: the gates (Java: Z11RaidPlekken.POORTEN, same order): x1, z1, x2, z2 (bars y 0..2; a line along z or along x)
POORTEN = {"zaal2": (-174, 8, -174, 12), "zaal3": (-116, -12, -116, -8), "loket": (-58, 8, -58, 12), "loketdeur": (-34, -2, -34, 2),
           "kerker": (26, -2, 26, 2), "cellen": (124, -1, 124, 1), "piepvel": (155, 9, 159, 9), "troon": (163, -2, 163, 2)}
ZALEN = [(-230, -176), (-172, -118), (-114, -60)]


def kamer(W, x1, x2, z1, z2, y1, y2, vloer=VLOER, muur=MUUR):
    """A room: walls of muur one block round, the floor (y1 - 1) of vloer, air inside (y1..y2)."""
    W.vul(x1 - 1, y1 - 1, z1 - 1, x2 + 1, y2 + 1, z2 + 1, muur)
    W.vul(x1, y1 - 1, z1, x2, y1 - 1, z2, vloer)
    W.vul(x1, y1, z1, x2, y2, z2, None)


def lamp_plafond(W, x1, x2, z1, z2, y, stap=7, blok=LAMP):
    for x in range(x1, x2 + 1, stap):
        for z in range(z1, z2 + 1, stap):
            W.zet(x, y, z, blok)


def lantaarn(W, x, y, z):
    W.zet(x, y, z, "lantern[hanging=true,waterlogged=false]")
    W.zet(x, y + 1, z, "iron_chain[axis=y,waterlogged=false]")


def gang(W, x1, x2, z1, z2, open_=True):
    """Air with a floor (for corridors that run through walls)."""
    W.vul(x1, 0, z1, x2, 3, z2, None)
    W.vul(x1, -1, z1, x2, -1, z2, VLOER)


# ================================================================================================ part 1 De Wachtrij
def wachtrij(W):
    for k, (x0, x1) in enumerate(ZALEN):
        kamer(W, x0, x1, -14, 14, 0, 12)
        noord = k != 1                       # rooms 1 and 3: in at the north lane, out at the south; room 2 the other way round
        za, zc = (-5, 5) if noord else (5, -5)
        # the railings (hekjes): the first one open at the east end, the second at the west end: a zigzag
        W.vul(x0, 0, za, x1 - 5, 0, za, "dark_oak_fence[east=true,west=true,north=false,south=false,waterlogged=false]")
        W.vul(x0 + 5, 0, zc, x1, 0, zc, "dark_oak_fence[east=true,west=true,north=false,south=false,waterlogged=false]")
        for x in range(x0, x1 + 1, 6):           # posts with a brass knob
            for z in (za, zc):
                if (z == za and x <= x1 - 5) or (z == zc and x >= x0 + 5):
                    W.zet(x, 0, z, "dark_oak_fence[east=true,west=true,north=false,south=false,waterlogged=false]")
        # grey carpets in the lanes (a queue that has worn its path)
        for zl in (-10, 0, 10):
            W.vul(x0 + 1, 0, zl - 1, x1 - 1, 0, zl + 1, LOPER)
        # number boards on the walls (dark panels with a gold rim), the ceiling rails of the Grijpers (dark iron along the lanes)
        for x in range(x0 + 4, x1, 9):
            for z in (-15, 15):
                W.vul(x, 3, z, x + 2, 5, z, "black_concrete")
                W.vul(x, 6, z, x + 2, 6, z, GOUD)
        for zl in (-10, 0, 10):
            W.vul(x0, 11, zl, x1, 11, zl, "polished_blackstone")
        lamp_plafond(W, x0 + 3, x1 - 3, -13, 13, 12, 8)
    # the walls between the rooms are the rooms' own walls (x -175, -117) plus the gaps; the gates
    for nm in ("zaal2", "zaal3"):
        x, z1, _x2, z2 = POORTEN[nm]
        W.vul(x - 2, 0, z1, x + 2, 2, z2, None)
        W.vul(x - 2, -1, z1, x + 2, -1, z2, VLOER)
    # the loket room
    kamer(W, -56, -36, -14, 14, 0, 10)
    x, z1, _x2, z2 = POORTEN["loket"]
    W.vul(x - 2, 0, z1, x + 2, 2, z2, None)
    W.vul(x - 2, -1, z1, x + 2, -1, z2, VLOER)
    W.vul(-56, 0, -1, -36, 0, 1, "red_carpet")
    # the desk of Rijbewaarder Edammer-de-Oudere: a counter with a glass window and a stamp
    W.vul(-42, 0, -4, -42, 1, 4, "stripped_dark_oak_log[axis=z]")
    W.vul(-42, 2, -4, -42, 3, 4, "glass_pane[east=false,north=true,south=true,west=false,waterlogged=false]")
    W.vul(-42, 0, -1, -42, 3, 1, None)       # the gap at the counter (the desk itself is drawn)
    W.vul(-41, -1, -4, -37, -1, 4, "spruce_planks")
    W.vul(-37, 1, -4, -37, 3, -4, "bookshelf")
    W.vul(-37, 1, 4, -37, 3, 4, "bookshelf")
    W.zet(-43, 4, 0, GOUD)
    lamp_plafond(W, -54, -38, -12, 12, 10, 8)


# ================================================================================================ part 2 De Loketzaal
LOKETTEN = [(-13, -13, "red"), (13, -13, "yellow"), (13, 13, "blue"), (-13, 13, "green")]
PALEN = [(0, -8), (8, 0), (0, 8), (-8, 0)]


def loketzaal(W):
    rond = lambda r: (lambda X, Y, Z: X ** 2 + Z ** 2 <= r * r)
    W.vorm(-25, -2, -25, 25, 18, 25, rond(25.0), MUUR)
    W.vorm(-23, 0, -23, 23, 16, 23, rond(23.0), None)
    W.vorm(-23, -1, -23, 23, -1, 23, rond(23.0), Mix(("smooth_quartz", 3), ("polished_diorite", 2), seed=31))
    W.vorm(-23, -1, -23, 23, -1, 23, lambda X, Y, Z: np.abs(np.hypot(X, Z) - 17) < .6, "gold_block")
    # the corridor from the loket door and the exit
    gang(W, -35, -21, -2, 2)
    gang(W, 21, 35, -2, 2)
    # the four loket booths: a coloured hut with a glass window facing the middle
    for (x, z, kl) in LOKETTEN:
        sx, sz = (1 if x > 0 else -1), (1 if z > 0 else -1)
        W.vul(x, 0, z, x + sx * 3, 3, z + sz * 3, f"{kl}_concrete")
        W.vul(x, 4, z, x + sx * 3, 4, z + sz * 3, GOUD)
        W.vul(x, 1, z, x, 2, z + sz * 3, f"{kl}_stained_glass")
        W.vul(x, 1, z, x + sx * 3, 2, z, f"{kl}_stained_glass")
    # the stamp posts stand on a little gold disc
    for (x, z) in PALEN:
        W.vul(x - 1, -1, z - 1, x + 1, -1, z + 1, "chiseled_quartz_block")
    # hooters: brass bells high on the wall (the hooters you switch off are drawn at the wall; these are their horns)
    for i in range(6):
        a = math.radians(i * 60 + 30)
        x, z = round(23 * math.cos(a)), round(23 * math.sin(a))
        W.zet(x, 4, z, "waxed_cut_copper")
        W.zet(x, 5, z, "waxed_cut_copper")
    lamp_plafond(W, -16, 16, -16, 16, 16, 8)
    for a in range(0, 360, 45):
        W.zet(round(23.5 * math.cos(math.radians(a))), 8, round(23.5 * math.sin(math.radians(a))), LAMP)


# ================================================================================================ part 3 De Kale Kerker
def kerker(W):
    # one block of cellar stone round all corridors, then carve
    W.vul(31, -2, -24, 162, 7, 24, KELDERMUUR)

    def g(x1, x2, z1, z2, hoog=4):
        W.vul(x1, 0, z1, x2, hoog, z2, None)
        W.vul(x1, -1, z1, x2, -1, z2, KELDERVLOER)

    g(30, 124, -1, 1)                      # the main corridor
    g(40, 120, -17, -15)                   # north
    g(40, 120, 15, 17)                     # south
    for x in (40, 70, 100):                # cross corridors
        g(x, x + 2, -17, 17)
    g(118, 120, -17, 17)
    # the jailers' alcoves
    g(54, 58, -22, -18)
    g(84, 88, 18, 22)
    g(108, 112, 2, 5)
    # cages along the corridors (the checkpoints): an iron cage in an alcove, open towards the corridor
    for x in (36, 71, 101):
        g(x - 1, x + 1, -4, -2)
        W.vul(x - 1, 0, -4, x + 1, 2, -4, HEK_X)
        W.zet(x, 3, -3, "lantern[hanging=true,waterlogged=false]")
    # hanging cages and chains along the north and south corridor, labelled crates of what the Keizer took and did not want
    for x in range(46, 118, 9):
        for z in (-16, 16):
            W.zet(x, 4, z, "iron_chain[axis=y,waterlogged=false]")
            W.zet(x, 3, z, "lantern[hanging=true,waterlogged=false]")
    # Brie's corner by the north corridor (he stands at (44, 0, -16)): a little drum stand
    W.vul(43, -1, -17, 45, -1, -15, "red_wool")
    # the cell hall of Mascarpone (ceiling 10) behind bars at x 124
    W.vul(125, -2, -16, 162, 12, 16, KELDERMUUR)
    W.vul(126, 0, -14, 160, 10, 14, None)
    W.vul(126, -1, -14, 160, -1, 14, KELDERVLOER)
    for (x, z) in ((131, -8), (131, 8), (143, -10), (143, 10), (153, -8), (153, 8), (138, 0), (148, 0)):   # the glowing tiles (fase 2)
        W.vul(x - 1, -1, z - 1, x + 1, -1, z + 1, "smooth_quartz")
    for x in range(128, 160, 5):           # cells along both walls
        for z in (-14, 14):
            W.vul(x, 0, z, x + 2, 3, z, HEK_X)
    W.vul(155, 0, 9, 159, 3, 13, None)     # Piepvel's cell (157, 0, 10), its door at z 9 (bars that the raid opens)
    W.vul(155, -1, 9, 159, -1, 13, KELDERVLOER)
    W.vul(154, 0, 10, 154, 3, 13, KELDERMUUR)
    W.vul(160, 0, 10, 160, 3, 13, KELDERMUUR)
    lamp_plafond(W, 128, 158, -12, 12, 10, 10)
    for x in range(36, 122, 10):
        lantaarn(W, x, 3, 0)
    # the way on to part 4
    gang(W, 121, 127, -1, 1)
    gang(W, 160, 179, -2, 2)


# ================================================================================================ part 4 De Troondeur
BLOEMEN = [(200, -10), (200, 10), (220, -12), (220, 12), (240, -10), (240, 10)]


def troondeur(W):
    kamer(W, 180, 262, -16, 16, 0, 28, vloer=Mix(("smooth_quartz", 3), ("polished_diorite", 1), seed=41))
    W.vul(180, 0, -2, 262, 0, 2, "red_carpet")
    for x in range(186, 260, 12):          # tall pillars with gold trims
        for z in (-14, 14):
            W.vul(x, 0, z, x + 1, 27, z + (1 if z > 0 else -1), "polished_blackstone_bricks")
            for y in (6, 14, 22):
                W.vul(x, y, z, x + 1, y, z + (1 if z > 0 else -1), GOUD)
    for (x, z) in BLOEMEN:                  # the flowers of hq15 on little moss mats (the flowers themselves are drawn: safe spots)
        W.vul(x - 1, -1, z - 1, x + 1, -1, z + 1, "moss_block")
    # the troondeur: two leaves of dark wood and gold, standing ajar; behind it the pink light of the Schaal
    W.vul(263, -1, -8, 264, 16, 8, "polished_blackstone_bricks")
    W.vul(263, 0, -6, 264, 14, 6, "dark_oak_planks")
    W.vul(263, 0, -1, 264, 13, 1, None)     # ajar: a slit where Drukduim stands with his shoulder
    W.vul(263, 15, -6, 264, 15, 6, GOUD)
    W.vul(265, -1, -8, 272, 16, 8, "pink_concrete")
    W.vul(265, 0, -7, 271, 15, 7, None)
    W.vul(265, -1, -7, 271, -1, 7, "pink_stained_glass")
    W.vul(272, 0, -7, 272, 15, 7, "pink_stained_glass")
    lamp_plafond(W, 266, 271, -6, 6, 16, 3, "pearlescent_froglight[axis=y]")
    lamp_plafond(W, 184, 258, -12, 12, 28, 9)
    gang(W, 175, 181, -2, 2)


# ================================================================================================ build, check, write
def poorten(W):
    for nm, (x1, z1, x2, z2) in POORTEN.items():
        W.vul(x1, 0, z1, x2, 2, z2, HEK if x1 == x2 else HEK_X)


def bouw():
    W = A.Venster(MIN[0], MIN[2], MAX[0] + 1, MAX[2] + 1, MIN[1], MAX[1] + 1)
    W.vul(-238, -5, -30, 285, 31, 30, ROTS)
    wachtrij(W)
    loketzaal(W)
    kerker(W)
    troondeur(W)
    poorten(W)
    return W


#: the stand spots Java uses (landings, things, bosses' middles, the cages, Brie, Drukduim)
STAAN = [(-226, 0, -10), (-168, 0, 10), (-110, 0, -10), (-52, 0, 10), (-40, 0, 0), (-44, 0, 0), (-19, 0, 0), (0, 0, 0), (36, 0, 0), (71, 0, 0), (101, 0, 0),
         (44, 0, -16), (56, 0, -20), (86, 0, 20), (110, 0, 4), (143, 0, 0), (157, 0, 11), (184, 0, 0), (220, 0, 0), (258, 0, 0), (261, 0, 0),
         (-17, 0, 4), (36, 0, -3), (128, 0, 4), (186, 0, 6), (-226, 0, -6), (-56, 0, 4)] \
    + [(x, 0, z) for (x, z) in PALEN] + [(x - (2 if x > 0 else -2), 0, z - (2 if z > 0 else -2)) for (x, z, _k) in LOKETTEN] \
    + [(x, 0, z) for (x, z) in BLOEMEN]


def controleer(W):
    """The Java contract: stand spots with headroom, every gate a line of bars, the lanes of the zigzag walkable, one floor everywhere."""
    fout = []
    for (x, y, z) in STAAN:
        if W.leeg(x, y - 1, z) or not W.leeg(x, y + 1, z) or (not W.leeg(x, y, z) and "carpet" not in W.get(x, y, z)):
            fout.append("no stand spot at %s (%s / %s / %s)" % ((x, y, z), W.get(x, y - 1, z), W.get(x, y, z), W.get(x, y + 1, z)))
    for nm, (x1, z1, x2, z2) in POORTEN.items():
        for x in range(x1, x2 + 1):
            for z in range(z1, z2 + 1):
                for y in range(3):
                    if "iron_bars" not in W.get(x, y, z):
                        fout.append("gate %s: no bars at %s" % (nm, (x, y, z)))
                if W.leeg(x, -1, z):
                    fout.append("gate %s: no floor at %s" % (nm, (x, -1, z)))
    # halve stapjes: in every room the floor is the block at y -1 (no block at y 0 that is not walkable-low: carpets, plates)
    for (x, z) in ((-200, -10), (-200, 0), (-200, 10), (-145, 10), (-90, 0), (0, 0), (80, 0), (80, -16), (80, 16), (140, 5), (230, 0)):
        if W.leeg(x, -1, z):
            fout.append("a hole in the floor at %s" % ((x, -1, z),))
    return fout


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
        if f.startswith("hof_") and f.endswith(".nbt"):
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
            nbtsnel.schrijf(os.path.join(UIT, "hof_%d_%d.nbt" % (i, j)), sub.shape, [O.B.splits(O.pal.lijst[g]) for g in geb],
                            xs.astype(np.int32), ys.astype(np.int32), zs.astype(np.int32), inv.astype(np.int32), None)
            tot += len(xs)
            stukken.append((i, j))
    print("zone11raid hof: %d blocks in %d pieces %s, %d connection states" % (tot, len(stukken), stukken, n))
    return stukken


def main():
    W = bouw()
    fout = controleer(W)
    for f in fout:
        print("FOUT", f)
    if fout:
        raise SystemExit(1)
    schrijf(W)


if __name__ == "__main__":
    main()
