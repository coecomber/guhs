"""Z8-RAID: De Rijdende Burcht (zone 8 raid, 1-10 players): the place of the raid, in its pocket far off the map.

One build, the chase AND the climb: De Etagetaart on eight wheels (renders-ridders/_bron/das.py, rijdend=True), a bit chunkier than
the castle on the hill, so that every deck holds a fight for ten (half sizes 35/31/28/25 instead of 35/27/20/13; same five-deck
cake, same facade, towers, cannons, chimneys and ram). It stands still; the scenery runs past it (Java: RaidDecor entities), so
phase 1 is ridden on the two lanes beside it, and the rest is the same castle from the inside, deck by deck up to the top.

Local coordinates (A = Z8RaidPlekken.anker(), feet on the grass under the middle of the castle; -x = the front, it drives west):
  lanes      z 33.5..52 and z -33.5..-52, x -46..46 (Java keeps the horses in there), grass ellipse 125 x 90 with hills round it
  wheels     entities (Java), middle (x -25, -8, 8, 25; y 9; z +-30), radius 9; here only the axles
  deck 1     feet 19  De Machinekamer (hall x -33..17, z -26..26)     deck 2  feet 32  De Kanonnenzaal (x -29..17, z -23..23)
  deck 3     feet 45  De Medaillefabriek (x -26..17, z -21..21)       deck 4  feet 58  Sergeant Streng (x -23..17, z -19..19)
  top        feet 71  open deck (x -24..24, z -20..20), Brie; his throne stands on the east side
  stairs     x 20..22, every flight 13 steps north (z 7 -> -5); landing of a deck: (21, feet, -9); door into the hall: x 18, z -11..-9
             (open); door out of the hall to the next flight: x 18, z 9..11, closed by the portcullis (iron bars, Java opens it)
  cardboard  deck 2: the painted wall x -28, y 33..40, z -12..12 (white terracotta; the turned cannons shoot it away)

Output: src/main/resources/data/guhs/structure/vadsrijk/zone8/raid/burcht_<i>_<j>.nbt, 48 x 48 pieces of the box MIN..MAX, only the
blocks (no air). Deterministic. Uses the zone-8 kit (tools/vadsrijk/zone8/kit + burcht_das.py, slice burchten-zuid).
    python tools/vadsrijk/zone8/raid/burcht_rijdend.py [foto <map>]
"""
import math
import os
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HIER, "..", "..", "..", ".."))
ZONE8 = os.path.join(ROOT, "tools", "vadsrijk", "zone8")
if not os.path.exists(os.path.join(ZONE8, "kit", "adapter.py")):        # (before the integration: the kit of slice burchten-zuid)
    ZONE8 = os.path.join(ROOT, "..", "guhs_vw_z8_burchtz", "tools", "vadsrijk", "zone8")
sys.path[:0] = [ZONE8, os.path.join(ZONE8, "kit"), os.path.join(ROOT, "tools", "vadsrijk"), os.path.join(ROOT, "tools", "vadsrijk", "wereld")]
import adapter as A  # noqa: E402
import rvorm as F  # noqa: E402
import burcht_das as D  # noqa: E402
from adapter import Mix, hash3, vnoise, glad  # noqa: E402
from rvorm import stam, plaat, trap, BLAD  # noqa: E402

UIT = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "structure", "vadsrijk", "zone8", "raid")
MIN, MAX = (-130, -24, -96), (129, 127, 95)
STUK = 48
VOET = [19, 32, 45, 58, 71]
HALF = [(35, 28), (31, 25), (28, 23), (25, 21)]
H = 13
WIELEN = [-25, -8, 8, 25]
TRAP_X = (20, 22)
WIT, ZWART, LIJST = D.WITH, D.ZWART, D.LIJST
ROK = 13
HEK = "iron_bars[east=false,north=true,south=true,waterlogged=false,west=false]"
KARTON = "white_terracotta"


def schaak(W, p=2):
    return D.schaak(W, p)


# ================================================================================================ the land
def land(W):
    """A grass island: flat round the castle, hills at the rim (they hide the edge), bushes and trees on the hills."""
    x = np.arange(MIN[0], MAX[0] + 1)
    z = np.arange(MIN[2], MAX[2] + 1)
    X, Z = np.meshgrid(x, z, indexing="ij")
    d = np.hypot(X / 125.0, Z / 90.0)
    h = glad(.66, .95, d) * (9 + 12 * vnoise(X, Z, 34, 5)) * (d < 1.0)
    h = np.where(d < .66, 0, np.maximum(0, h)).astype(int)
    vloer = W.id("grass_block[snowy=false]"), W.id("dirt"), W.id("stone")
    spoor = np.abs(np.abs(Z) - 43) < 9
    for i in range(len(x)):
        for k in range(len(z)):
            if d[i, k] >= 1.0:
                continue
            xx, zz, top = int(x[i]), int(z[k]), int(h[i, k]) - 1
            diep = 4 + int(14 * max(0.0, 1 - d[i, k] ** 2) * .5) if d[i, k] > .9 or (xx + zz) % 2 == 0 else 4
            a = xx - MIN[0]
            b = zz - MIN[2]
            W.v[a, top - MIN[1], b] = vloer[0]
            W.v[a, max(0, top - 2 - MIN[1]):top - MIN[1], b] = vloer[1]
            W.v[a, max(0, top - min(diep, 8) - MIN[1]):top - 2 - MIN[1], b] = vloer[2]
            if spoor[i, k] and top == -1 and abs(xx) < 78:
                r = hash3(xx, 0, zz, 3)
                W.v[a, top - MIN[1], b] = W.id("coarse_dirt") if r < .10 else W.id("rooted_dirt") if r < .13 else vloer[0]
    # trees and bushes on the hills
    for n in range(420):
        xx = int(MIN[0] + hash3(n, 1, 0, 11) * (MAX[0] - MIN[0]))
        zz = int(MIN[2] + hash3(n, 2, 0, 12) * (MAX[2] - MIN[2]))
        dd = math.hypot(xx / 125.0, zz / 90.0)
        if not .70 < dd < .97:
            continue
        y = int(h[xx - MIN[0], zz - MIN[2]])
        t = 3 + int(hash3(n, 3, 0, 13) * 4)
        W.vul(xx, y, zz, xx, y + t, zz, stam("oak_log"))
        r = 2.2 + hash3(n, 4, 0, 14) * 1.6
        W.vorm(xx - 4, y + t - 2, zz - 4, xx + 4, y + t + 4, zz + 4,
               lambda X_, Y_, Z_, xx=xx, y=y, t=t, zz=zz, r=r: (X_ - xx - .5) ** 2 + ((Y_ - y - t - .5) * 1.15) ** 2 + (Z_ - zz - .5) ** 2 < r * r,
               BLAD("oak"), keep=True)


# ================================================================================================ the machine under the skirt
def onderstel(W):
    """Beams, axles and copper gears under the castle; the wheels themselves are entities (they turn, and come off)."""
    W.vul(-33, 11, -26, 33, 17, 26, Mix(("spruce_planks", 3), ("dark_oak_planks", 2), seed=3))
    W.vul(-31, 12, -24, 31, 16, 24, None)
    W.vul(-33, 18, -26, 33, 18, 26, "spruce_planks")
    for wx in WIELEN:
        W.buis([(wx + .5, 9.5, -29), (wx + .5, 9.5, 29)], 1.3, stam("stripped_dark_oak_log", "z"))
        for q in (-1, 1):                       # the hub the wheel entity turns on
            W.vul(wx - 1, 8, q * 28, wx + 1, 10, q * 28, "polished_blackstone")
    for k, wx in enumerate(WIELEN[:-1]):
        mx = (wx + WIELEN[k + 1]) / 2
        for q in (-1, 1):
            zz = q * 26
            W.vorm(mx - 6, 5, zz - 1, mx + 6, 19, zz + 1,
                   lambda X, Y, Z, mx=mx: (np.hypot(X - mx, Y - 12) < 4.2 + .9 * (np.sin(np.arctan2(Y - 12, X - mx) * 10) > 0)) & (np.hypot(X - mx, Y - 12) > 1.4),
                   Mix(("waxed_cut_copper", 3), ("waxed_exposed_cut_copper", 1), seed=1))
    # the pulled-up skirt: scalloped curtains
    for q in (-29, 29):
        for a in range(-36, 37):
            d = int(1 + 2.6 * abs(math.sin((a + 36) / 8.5 * math.pi)))
            W.vul(a, 18 - d, q, a, 18, q, "white_wool" if (a // 2) % 2 else "black_wool")
    for q in (-36, 36):
        for a in range(-29, 30):
            d = int(1 + 2.6 * abs(math.sin((a + 29) / 8.5 * math.pi)))
            W.vul(q, 18 - d, a, q, 18, a, "white_wool" if (a // 2) % 2 else "black_wool")


def kanon(W, x, y, z, dx, dz, L=5):
    d = np.array([dx, 0, dz], float)
    p = np.array([x + .5, y + .5, z + .5])
    W.buis([p - d, p + d * L], [1.7, 1.3], Mix(("polished_blackstone", 3), ("black_concrete", 1), seed=1))
    W.buis([p + d * (L - 1.6), p + d * (L - 1.2)], [1.7, 1.7], "gold_block")
    W.bol(*(p + d * (L + .3)), .9, "guhs:gatenkaas")


def ram(W, x, y, z):
    """The battering ram with the Mika snout."""
    p = np.array([x, y, z + .5], float)
    W.buis([p + (4, 0, 0), p + (-9, 0, 0)], [2.6, 2.6], stam("dark_oak_log", "x"))
    gr = Mix(("light_gray_wool", 5), ("light_gray_concrete", 2), seed=3)
    W.bol(p[0] - 11, p[1], p[2], 5.4, gr, ry=5.0)
    W.buis([p + (-13, -.6, 0), p + (-18.5, -1.6, 0)], [3.2, 1.3], gr)
    W.bol(p[0] - 19.5, p[1] - 1.4, p[2], 1.3, "pink_concrete")
    for q in (-1, 1):
        W.bol(p[0] - 9.5, p[1] + 5.0, p[2] + q * 4.6, 3.0, "gray_concrete", rz=2.6)
        W.bol(p[0] - 10.6, p[1] + 5.0, p[2] + q * 4.6, 2.2, "pink_concrete")
        W.bol(p[0] - 15.2, p[1] + 2.0, p[2] + q * 2.6, 1.25, "black_concrete")
        W.vul(p[0] - 18, p[1] - 3.4, p[2] + q * .8, p[0] - 17, p[1] - 2.8, p[2] + q * .8, "white_concrete")
    for q in (-2, 2):
        W.touw(p + (-6, 2, q), p + (2, 12, q), zak=0, w=.5, kleur=(70, 72, 80), ketting=True)


# ================================================================================================ the outside
def buiten(W):
    for i, (a, b) in enumerate(HALF):
        y = VOET[i]
        kaal = lambda x, yy, z, a=a, y=y: (x > a - 6 - ((yy - y) % 3)) & (yy > y + 1)
        D.dek(W, -a, -b, a, b, y, H, kaal, per=3)
        W.vul(-a, y + H - 1, -b, a, y + H - 1, b, schaak(W))
        r = 3 if i < 2 else 2
        for (sx, sz) in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
            D.vtoren(W, sx * a, sz * b, y, H + (9 - i if i < 3 else 4), r, 8 - i)
        for k in range(-a + 8, a - 6, 8):                       # block trees on the terraces
            if i == 0:
                continue
            la, lb = HALF[i - 1]
            for sz in (-1, 1):
                zz = sz * (b + 2)
                W.vul(k, y, zz, k, y, zz, "grass_block[snowy=false]", keep=True)
                W.vul(k, y + 1, zz, k, y + 2, zz, BLAD("oak"), keep=True)
    # chimneys at the back (the middle one really smokes)
    for dz in (-14, 0, 14):
        W.omw(39, dz, 12, [2.6] * 70, ZWART)
        W.omw(39, dz, 70, [1.4] * 12, None)
        W.omw(39, dz, 81, [3.4, 3.4, 2.8], LIJST, hol=1.6)
        W.omw(39, dz, 77, [1.6], "hay_block[axis=y]")
        W.zet(39, 78, dz, "campfire[facing=north,lit=true,signal_fire=true,waterlogged=false]")
        W.vul(36, 20, dz - 1, 38, 22, dz + 1, "iron_block")
    # cannons (cardboard barrels, real cheese)
    for k in range(-26, 28, 13):
        for sz in (-1, 1):
            kanon(W, k, VOET[0] + 4, sz * 29, 0, sz, 4)
    for k in (-18, -9, 9, 18):
        kanon(W, -32, VOET[1] + 6, k, -1, 0, 5)
    gevel(W)
    ram(W, -38, 14, 0)


def gevel(W):
    """The far too high flat facade on the front, with painted windows, the badger's head and the gate."""
    gx, y1 = -37, VOET[0]
    for zz in range(-24, 25):
        t = abs(zz)
        top = y1 + 13 + int(max(0, (26 - t) * .62)) + (4 if t % 16 < 2 else 0)
        W.vul(gx, y1, zz, gx, top, zz, D.streep(W, 3))
        W.vul(gx + 1, y1, zz, gx + 1, top, zz, D.HOUT if t > 4 else D.streep(W, 3))
        W.vul(gx, top, zz, gx + 1, top, zz, LIJST)
    for (q, yy) in ((-17, 5), (-10, 5), (10, 5), (17, 5), (-10, 14), (10, 14), (0, 22)):
        W.vul(gx, y1 + yy - 1, q - 2, gx, y1 + yy + 5, q + 2, LIJST)
        W.vul(gx, y1 + yy, q - 1, gx, y1 + yy + 4, q + 1, ZWART)
        W.vul(gx, y1 + yy + 2, q - 1, gx, y1 + yy + 2, q + 1, "light_gray_concrete")
    kop = lambda X, Y, Z: (((Z - .5) / 5.4) ** 2 + ((Y - y1 - 15) / 5.6) ** 2 < 1)
    W.vorm(gx - 2, y1 + 9, -6, gx, y1 + 21, 7, kop, "white_concrete")
    for q in (-1, 1):
        W.vorm(gx - 2, y1 + 9, -6, gx, y1 + 21, 7, lambda X, Y, Z, q=q: (np.abs((Z - .5) - q * 2.6) < 1.6) & (Y > y1 + 12.5) & kop(X, Y, Z), ZWART)
        W.vul(gx - 2, y1 + 15, q * 3, gx - 2, y1 + 15, q * 3, "white_concrete")
        W.vul(gx - 1, y1 + 19, q * 5 - (1 if q < 0 else 0), gx, y1 + 20, q * 5 + (1 if q > 0 else 0), ZWART)
    W.vul(gx - 3, y1 + 11, 0, gx - 2, y1 + 12, 0, ZWART)
    W.vul(gx, y1, -4, gx + 1, y1 + 8, 4, LIJST)                  # the gate: shut, it is a wall with a picture of a gate
    W.vul(gx, y1, -3, gx, y1 + 7, 3, "dark_oak_planks")
    W.vul(gx, y1 + 3, -3, gx, y1 + 3, 3, "iron_block")
    for q in (-13, 13):
        F.vaandel(W, gx - 1, y1 + 14, q, 90, 7, 12, "das")


# ================================================================================================ the inside
def stenen(W, x, y, z, hoog):
    W.vul(x, y, z, x, y + hoog - 1, z, LIJST)


def trapzone(W, i):
    """The east side of deck i: the landing (north), the partition, the flight up (south to north), the two doors of the hall."""
    y = VOET[i]
    a, b = HALF[i]
    xw = a - 2                                                   # last free column
    W.vul(18, y, -b + 2, 18, y + H - 2, b - 2, WIT)              # the wall between hall and stairs
    for yy in (y + 3, y + 7):
        W.vul(18, yy, -b + 2, 18, yy, b - 2, ZWART)
    for z0 in (-11, 9):                                          # doors 3 wide, 4 high
        W.vul(18, y, z0, 18, y + 3, z0 + 2, None)
        W.vul(18, y + 4, z0 - 1, 18, y + 4, z0 + 3, LIJST)
        for q in (z0 - 1, z0 + 3):
            W.vul(18, y, q, 18, y + 4, q, LIJST)
    W.vul(18, y, 9, 18, y + 3, 11, HEK)
    # partition
    W.vul(19, y, 1, xw, y + H - 2, 1, WIT)
    W.vul(19, y + 4, 1, xw, y + 4, 1, ZWART)
    # the flight: step n at z 7 - n, y + n; full underneath south of z 0, a thin slab north of it (the lower flight comes up there)
    x1, x2 = TRAP_X
    for n in range(H):
        z = 7 - n
        W.vul(x1, y + n + 1, z, x2, min(y + n + 4, y + H + 3), z, None)
        onder = y if z >= 0 else y + n - 2
        if n > 0:
            W.vul(x1, onder, z, x2, y + n - 1, z, LIJST)
        for x in range(x1, x2 + 1):
            W.zet(x, y + n, z, trap("smooth_quartz", "north"))
        for x in (x1 - 1, x2 + 1):                               # a banister on both sides
            if x <= xw and 0 < n < H - 1:
                W.zet(x, y + n + 1, z, "birch_fence", keep=True)
                if z >= 0:
                    W.vul(x, y, z, x, y + n, z, LIJST)
    # the hole in the next floor (z -4..-1) and its railing
    yv = y + H
    W.vul(x1, yv - 1, -4, x2, yv - 1, -1, None)
    for x in (x1 - 1, x2 + 1):
        if x <= xw:
            W.vul(x, yv - 1, -5, x, yv - 1, 0, LIJST)
            W.vul(x, yv, -5, x, yv, 0, "birch_fence")
    W.vul(x1, yv, 0, x2, yv, 0, "birch_fence")
    for (lx, lz) in ((18, -14), (18, -5), (18, 5), (18, 14)):
        lamp(W, lx, y + 3, lz)
    W.vul(21, y, 12, 21, y, 12, None)


def lamp(W, x, y, z):
    W.zet(x, y, z, "sea_lantern")


def hal(W, i):
    y = VOET[i]
    a, b = HALF[i]
    W.vul(-a + 2, y, -b + 2, a - 2, y + H - 2, b - 2, None)
    vloer = [Mix(("dark_oak_planks", 3), ("spruce_planks", 2), seed=4, vlek=3), Mix(("polished_andesite", 3), ("andesite", 1), seed=5), None, None][i]
    if vloer is not None:
        W.vul(-a + 2, y - 1, -b + 2, 17, y - 1, b - 2, vloer)
    # lamps in the walls, hanging lanterns
    for x in range(-a + 6, 17, 6):
        for q in (-b + 1, b - 1):
            lamp(W, x, y + 4, q)
            W.zet(x, y + 4, q + (1 if q < 0 else -1), None)
    for z in range(-b + 6, b - 4, 6):
        lamp(W, -a + 1, y + 4, z)
    for x in range(-a + 7, 17, 8):                               # lanterns on long chains: light on the floor, free above your head
        for z in range(-b + 7, b - 5, 8):
            W.vul(x, y + 6, z, x, y + H - 2, z, "iron_chain[axis=y,waterlogged=false]")
            W.zet(x, y + 5, z, "lantern[hanging=true,waterlogged=false]")


def band(W, x, y, z):
    """A treadmill 7 x 3 (x -3..3): the runner stands on it; Java: the lever entity at x + 5."""
    W.vul(x - 3, y - 1, z - 1, x + 3, y - 1, z + 1, "gray_concrete")
    for k in range(-3, 4, 2):
        W.vul(x + k, y - 1, z - 1, x + k, y - 1, z + 1, "black_concrete")
    for q in (-2, 2):
        W.vul(x - 3, y, z + q, x + 3, y, z + q, "iron_bars")
    W.vul(x - 4, y - 1, z - 2, x - 4, y, z + 2, "waxed_cut_copper")


BANDEN = [(-26, -16), (-26, 16), (-8, -20), (-8, 20), (8, -18), (8, 18)]
KANONNEN = [(-20, -19), (-20, 19), (-6, -19), (-6, 19), (8, -19), (8, 19)]
STEMPELS = 8
STEMPEL_R = 10.0
MIDDEN = [(-8, 0), (-6, 0), (-4, 0), (-3, 0), (-3, 0)]


def machinekamer(W):
    y = VOET[0]
    for (x, z) in BANDEN:
        band(W, x, y, z)
    # the boiler at the west wall, gears on the walls, belts across the floor (Java: they push you)
    W.vorm(-33, y, -8, -27, y + 9, 8, lambda X, Y, Z: ((X + 30) / 4) ** 2 + (Z / 7.0) ** 2 + ((Y - y - 3) / 6.5) ** 2 < 1, Mix(("waxed_cut_copper", 4), ("waxed_exposed_cut_copper", 1), seed=2))
    W.vul(-27, y + 1, -1, -27, y + 3, 1, "blast_furnace[facing=east,lit=true]")
    for (z0, z1) in ((-8, -5), (5, 8)):
        for x in range(-24, 16):
            W.vul(x, y - 1, z0, x, y - 1, z1, "black_concrete" if (x // 2) % 2 else "gray_concrete")
        for q in (z0 - 1, z1 + 1):
            W.vul(-24, y - 1, q, 15, y - 1, q, "yellow_concrete")
    for x in (-18, 0, 14):
        for q in (-25, 25):
            W.vorm(x - 4, y + 5, q, x + 4, y + 12, q, lambda X, Y, Z, x=x: (np.hypot(X - x, Y - y - 8) < 3.2 + .7 * (np.sin(np.arctan2(Y - y - 8, X - x) * 8) > 0)) & (np.hypot(X - x, Y - y - 8) > 1.0), "waxed_cut_copper", keep=True)


def kanonnenzaal(W):
    y = VOET[1]
    # the painted cardboard wall in the west: a heroic victory (from the back: planks)
    W.vul(-29, y, -14, -29, y + 10, 14, "spruce_planks")
    W.vul(-28, y + 1, -12, -28, y + 8, 12, KARTON)
    W.vul(-28, y, -13, -28, y, 13, "dark_oak_planks")
    W.vul(-28, y + 9, -13, -28, y + 9, 13, "dark_oak_planks")
    for q in (-13, 13):
        W.vul(-28, y, q, -28, y + 9, q, "dark_oak_planks")
    for (x, z) in KANONNEN:                                      # the gun ports
        q = -1 if z < 0 else 1
        W.vul(x - 2, y - 1, z - 2, x + 2, y - 1, z + 2, "polished_blackstone")
        W.vul(x - 1, y + 1, q * 23, x + 1, y + 3, q * 23, None)
        W.vul(x - 1, y + 1, q * 24, x + 1, y + 3, q * 24, "black_concrete")
    for (x, z) in ((-13, -21), (1, 21), (-13, 21), (1, -21), (15, -20), (15, 20)):
        W.vul(x, y, z, x + 1, y, z, "guhs:gatenkaas")
        W.zet(x, y + 1, z, "guhs:gatenkaas")


def fabriek(W):
    y = VOET[2]
    cx, cz = MIDDEN[2]
    W.vul(-26, y - 1, -21, 17, y - 1, 21, Mix(("smooth_stone", 4), ("polished_andesite", 1), seed=6))
    for x in range(-24, 17):
        for z in range(-20, 21):
            r = math.hypot(x - cx, z - cz)
            if 17.0 < r < 18.0:
                W.zet(x, y - 1, z, "yellow_concrete")
            elif 12.8 < r < 13.6:
                W.zet(x, y - 1, z, "gray_concrete")
    for k in range(STEMPELS):
        t = 2 * math.pi * k / STEMPELS
        sx, sz = cx + math.cos(t) * STEMPEL_R, cz + math.sin(t) * STEMPEL_R
        for x in range(-30, 20):
            for z in range(-22, 23):
                if math.hypot(x - sx, z - sz) < 2.3:
                    W.zet(x, y - 1, z, "iron_block")
    # ribbons of medals along the walls
    for x in range(-24, 16, 4):
        for q in (-21, 21):
            W.zet(x, y, q, "barrel[facing=up,open=false]")
            W.zet(x, y + 1, q, "yellow_carpet" if (x // 4) % 2 else "red_carpet")
    W.vul(-26, y, -6, -26, y + 6, 6, "waxed_cut_copper")
    W.vul(-25, y + 2, -2, -25, y + 4, 2, "gold_block")


def exercitie(W):
    y = VOET[3]
    cx, cz = MIDDEN[3]
    W.vul(-23, y - 1, -19, 17, y - 1, 19, lambda x, yy, z: np.where((np.floor(x / 2) + np.floor(z / 2)) % 2 == 0, W.id("smooth_quartz"), W.id("polished_blackstone")).astype(np.uint16))
    for x in range(-23, 18):
        for z in range(-19, 20):
            r = math.hypot(x - cx, z - cz)
            if 17.2 < r < 18.2:
                W.zet(x, y - 1, z, "red_concrete")
    W.vul(-22, y - 1, -14, -22, y - 1, 14, "white_concrete")
    for z in range(-18, 19, 4):                                  # lockers
        W.vul(-23, y, z, -23, y + 1, z, "barrel[facing=east,open=false]")
        W.zet(-23, y + 2, z, "white_wool" if (z // 4) % 2 else "black_wool")
    W.vul(-23, y + 5, -7, -23, y + 8, 7, "birch_planks")         # the list
    W.bord(-22, y + 6, 0, ["LIJSTJE", "14.02 indringers", "14.05 pauze?", "(doorgestreept)"], hout="pale_oak", muur="east")


def dak(W):
    y = VOET[4]
    cx, cz = MIDDEN[4]
    W.vul(-23, y - 1, -19, 23, y - 1, 19, lambda x, yy, z: np.where((np.floor(x / 2) + np.floor(z / 2)) % 2 == 0, W.id("smooth_quartz"), W.id("polished_blackstone")).astype(np.uint16))
    x1, x2 = TRAP_X
    W.vul(x1, y - 1, -4, x2, y - 1, -1, None)
    for x in range(-24, 19):
        for z in range(-20, 21):
            r = math.hypot(x - cx, z - cz)
            if 17.2 < r < 18.2:
                W.zet(x, y - 1, z, "gold_block" if (x + z) % 5 == 0 else "red_concrete")
    # the trapdoors of "De vloer verdwijnt!": the two halves are drawn on the deck
    W.vul(cx, y - 1, -17, cx, y - 1, 17, "spruce_planks")
    # a parapet you cannot fall over (2 high), on top of the crenellation
    for x in range(-25, 26):
        for q in (-21, 21):
            W.vul(x, y, q, x, y + 1, q, LIJST if x % 4 < 2 else ZWART)
    for z in range(-21, 22):
        for q in (-25, 25):
            W.vul(q, y, z, q, y + 1, z, LIJST if z % 4 < 2 else ZWART)
    for (sx, sz) in ((-1, -1), (-1, 1), (1, 1), (1, -1)):
        W.vul(sx * 24, y, sz * 20, sx * 24, y + 3, sz * 20, "quartz_pillar[axis=y]")
        W.zet(sx * 24, y + 4, sz * 20, "lantern[hanging=false,waterlogged=false]")
    # the throne of cheese, under the top of the cake
    W.vul(17, y, 4, 23, y, 14, LIJST)
    W.vul(17, y, 4, 17, y, 14, plaat("smooth_quartz"))
    for (x, z) in ((18, 5), (23, 5), (18, 13), (23, 13)):
        W.vul(x, y + 1, z, x, y + 7, z, "quartz_pillar[axis=y]")
    for k in range(8):
        r = int(round(6 * (1 - k / 8)))
        W.vul(20 - r, y + 8 + k, 9 - r, 20 + r, y + 8 + k, 9 + r, "polished_blackstone" if (k // 2) % 2 else "deepslate_tiles")
    W.vul(22, y + 1, 8, 22, y + 4, 10, "guhs:gatenkaas")
    W.zet(21, y + 1, 9, trap("quartz", "east"))
    F.vlaggenstok(W, 20, y + 16, 9, 8, D.VL, w=7, hh=3.4, stok=(220, 220, 226))
    # the second flag post: the banner Brie swings
    F.vlaggenstok(W, -23, y, 18, 10, D.VL, w=4, hh=3.0, stok=(220, 220, 226))


def bouw():
    W = A.Venster(MIN[0], MIN[2], MAX[0] + 1, MAX[2] + 1, MIN[1], MAX[1] + 1)
    land(W)
    onderstel(W)
    buiten(W)
    for i in range(4):
        hal(W, i)
    machinekamer(W)
    kanonnenzaal(W)
    fabriek(W)
    exercitie(W)
    dak(W)
    for i in range(4):
        trapzone(W, i)
    return W


# ================================================================================================ checks + writing
def controleer(W):
    """The Java contract: floors, headroom, flights without a full-block step, doors, portcullis, hall middles."""
    fout = []
    leeg = lambda x, y, z: W.leeg(x, y, z) or "carpet" in W.get(x, y, z)
    for i in range(4):
        y = VOET[i]
        for n in range(H):
            for x in range(TRAP_X[0], TRAP_X[1] + 1):
                if "stairs" not in W.get(x, y + n, 7 - n):
                    fout.append("deck %d step %d: %s" % (i + 1, n, W.get(x, y + n, 7 - n)))
                for dy in (1, 2):
                    if not W.leeg(x, y + n + dy, 7 - n):
                        fout.append("deck %d step %d no headroom %s" % (i + 1, n, W.get(x, y + n + dy, 7 - n)))
        for z in (-11, -10, -9):
            for dy in range(3):
                if not W.leeg(18, y + dy, z):
                    fout.append("deck %d: door in blocked" % (i + 1))
        for z in (9, 10, 11):
            for dy in range(4):
                if "iron_bars" not in W.get(18, y + dy, z):
                    fout.append("deck %d: no portcullis" % (i + 1))
        for z in (8, 9, 10):
            for x in (19, 20, 21):
                for dy in range(2):
                    if not W.leeg(x, y + dy, z):
                        fout.append("deck %d: stair foot blocked at %s: %s" % (i + 1, (x, y + dy, z), W.get(x, y + dy, z)))
    for i in range(5):
        y = VOET[i]
        for p in (MIDDEN[i], (21, -9), (16, -10) if i < 4 else (10, -10)):
            if W.leeg(p[0], y - 1, p[1]) or not leeg(p[0], y, p[1]) or not W.leeg(p[0], y + 1, p[1]):
                fout.append("deck %d: no stand spot at %s (%s / %s)" % (i + 1, p, W.get(p[0], y - 1, p[1]), W.get(p[0], y, p[1])))
    # the partition: landing and stair foot are not connected on one deck
    for i in range(4):
        y, xw = VOET[i], HALF[i][0] - 2
        open_, zag, rand = [(21, y, -9)], {(21, y, -9)}, False
        while open_:
            x, yy, z = open_.pop()
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                q = (x + dx, yy, z + dz)
                if q in zag or not 19 <= q[0] <= xw or not W.leeg(*q) or W.leeg(q[0], yy - 1, q[2]):
                    continue
                zag.add(q)
                open_.append(q)
        if (21, y, 9) in zag:
            fout.append("deck %d: the landing reaches the stair foot past the partition" % (i + 1))
    for (x, z) in BANDEN + KANONNEN:
        pass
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
        if f.startswith("burcht_") and f.endswith(".nbt"):
            os.remove(os.path.join(UIT, f))
    import nbtsnel
    tot = 0
    X, Y, Z = vol.shape
    for i in range((X + STUK - 1) // STUK):
        for j in range((Z + STUK - 1) // STUK):
            sub = vol[i * STUK:(i + 1) * STUK, :, j * STUK:(j + 1) * STUK]
            if not sub.any():
                continue
            xs, ys, zs = np.nonzero(sub)
            geb, inv = np.unique(sub[xs, ys, zs], return_inverse=True)
            be = {(x - MIN[0] - i * STUK, y - MIN[1], z - MIN[2] - j * STUK): nn for (x, y, z), nn in W.be.items()
                  if (x - MIN[0]) // STUK == i and (z - MIN[2]) // STUK == j}
            nbtsnel.schrijf(os.path.join(UIT, "burcht_%d_%d.nbt" % (i, j)), sub.shape, [O.B.splits(O.pal.lijst[g]) for g in geb],
                            xs.astype(np.int32), ys.astype(np.int32), zs.astype(np.int32), inv.astype(np.int32), be or None)
            tot += len(xs)
    print("raid_burcht: %d blocks, %d connection states" % (tot, n))


def main():
    W = bouw()
    fout = controleer(W)
    for f in fout:
        print("FOUT", f)
    if "foto" in sys.argv:
        import opname
        uit = sys.argv[sys.argv.index("foto") + 1]
        os.makedirs(uit, exist_ok=True)
        opname.foto(W, [dict(naam="voor", pos=(-112, 30, 74), kijk=(-6, 34, 0), fov=62),
                        dict(naam="baan", pos=(34, 2.6, 44), kijk=(-20, 12, 34), fov=80),
                        dict(naam="dak", pos=(-21, 73.6, -15), kijk=(14, 73, 6), fov=80),
                        dict(naam="machine", pos=(14, 23, 0), kijk=(-30, 22, 0), fov=85),
                        dict(naam="trap", pos=(21.5, 20.6, 11), kijk=(21.5, 30, -6), fov=75)], uit=uit, klad=True)
    if fout:
        raise SystemExit(1)
    schrijf(W)


if __name__ == "__main__":
    main()
