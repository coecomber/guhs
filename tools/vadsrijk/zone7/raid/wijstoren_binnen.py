"""Z7-RAID: the inside of De Wijstoren (zone 7 raid "De Wijstoren, raid van de stilte", 1-10 players) as ONE structure template.

The tower OUTSIDE (grey stepped octagon 31/24/19/12, horns, the pointing hand) is in the zone-7 tiles (bouw7.wijstoren). The
raid floors (10 players, spread mechanics) do not fit in its rooms, so the inside is a pocket in the rock UNDER the tower (Java:
Z7Raid teleports you in through the south door), stacked like the real tower and self-contained (own shell), so it works
whatever the terrain is. Same frame as zone 6's binnentoren (tools/vadsrijk/zone6/raid/binnentoren.py).

Layout (local coordinates; origin A = the feet spot in the middle of floor 1; +x east, +z south; Java: Z7RaidPlekken):
  floor k (0 De Stille Wachtzaal, 1 De Posterzaal, 2 De Omroepzaal, 3 Het Wijsplatform) has its feet at y = 12 * (k - 1).
  Floors 0-2: 9 blocks of air, 3 blocks of slab. Floor 3: a dark dome (air up to +16) with a painted night skyline.
  Each floor: an octagonal hall (walkable to r ~21.5), 8 pillars, 16 wall lamps (waxed copper bulbs at r 22, +5: Java lights them
  = the raid's light language), 8 poster boards on the wall (Java puts text displays in front: Wijsneus' rules), a door east
  (x 20-23) to the landing (x 24-27 = the checkpoint) and the switchback stair (flight A x 28-29 north, flight B x 31-32 south).
  The grey glass "stiltezegel" closes flight A (x 28-29, z 2, +1..+3) until the floor's boss is cheered up.
  Floor 1: light grey checker floor, paper-white wall boards (posters).
  Floor 2: dark floor with copper inlays, copper horn brackets behind the 8 horn spots (r 20, +3), pipes on the ceiling.
  Floor 3: the Wijsplatform: a round grey platform r 15 with an iron railing (4 gaps), a copper roof ring to r 21.5, a dark wall
           with a skyline of Vadswatt (grey towers, pink windows) and a black dome with stars. Its landing = Het Archief van de
           Stilte (bookshelves).
  Floor 0: benches, the copper start circle at (-6, -12, 0) r 3, the exit arch at the west wall (-20, -12, 0), lit lamps.

Output: src/main/resources/data/guhs/structure/vadsrijk/zone7/raid_wijstoren.nbt (template min corner = A + MIN), after the
u-hekken connection pass (verbind.verbind_vol). Deterministic. Run from the project root:
    python tools/vadsrijk/zone7/raid/wijstoren_binnen.py
"""
import math
import os
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HIER, "..", "..", "..", ".."))
sys.path.insert(0, os.path.join(ROOT, "tools", "vadsrijk"))
sys.path.insert(0, os.path.join(ROOT, "tools", "vadsrijk", "wereld"))
import nbtsnel  # noqa: E402

UIT = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "structure", "vadsrijk", "zone7", "raid_wijstoren.nbt")

# ---- the numbers Java mirrors (Z7RaidPlekken) ------------------------------------------------------------------------
MIN = (-25, -14, -25)
MAX = (34, 44, 25)
VERDIEPINGEN = 3
VERDIEPING = 12
LUCHT_H = 9
DAK_H = 16
R_ARENA = 21.5
R_ZUIL = 19.0
R_MUUR = 24.2
LAMPEN, LAMP_R, LAMP_Y = 16, 22.0, 5
POSTERS, POSTER_R = 8, 21.0
TOETER_R, TOETER_Y = 20.0, 3
PLATFORM_R = 15.0
START = (-6, 0)
UITGANG = (-20, 0)

POORT = "minecraft:gray_stained_glass"     # Java Z7RaidBouw.POORT
LAMP = "minecraft:waxed_copper_bulb[lit=false,powered=false]"
LAMP_AAN = "minecraft:waxed_copper_bulb[lit=true,powered=false]"
SCHIL = "minecraft:stone"


def rond(v):
    """Java's Math.round (floor(x + 0.5)), never Python's banker's round."""
    return int(math.floor(v + 0.5))


def feet(k):
    return VERDIEPING * (k - 1)


def okt(dx, dz, rot=0.0):
    a = math.atan2(dz, dx) + rot
    sec = math.pi / 8
    return math.hypot(dx, dz) * math.cos((a % (2 * sec)) - sec)


def lamp_hoek(i):
    return i * math.pi * 2 / LAMPEN + math.pi / LAMPEN


def poster_hoek(i):
    return i * math.pi * 2 / POSTERS + math.pi / POSTERS


def toeter_hoek(i):
    return i * math.pi * 2 / 8 + math.pi / 8


class Bouw:
    def __init__(self):
        self.X, self.Y, self.Z = (MAX[i] - MIN[i] + 1 for i in range(3))
        self.pal = ["minecraft:air"]
        self.idx = {"minecraft:air": 0}
        self.vol = np.zeros((self.X, self.Y, self.Z), np.int32)
        self.vol[:] = self.id(SCHIL)

    def id(self, s):
        i = self.idx.get(s)
        if i is None:
            i = len(self.pal)
            self.pal.append(s)
            self.idx[s] = i
        return i

    def zet(self, x, y, z, s):
        ix, iy, iz = int(math.floor(x)) - MIN[0], int(y) - MIN[1], int(math.floor(z)) - MIN[2]
        if 0 <= ix < self.X and 0 <= iy < self.Y and 0 <= iz < self.Z:
            self.vol[ix, iy, iz] = self.id(s)

    def get(self, x, y, z):
        ix, iy, iz = x - MIN[0], y - MIN[1], z - MIN[2]
        if 0 <= ix < self.X and 0 <= iy < self.Y and 0 <= iz < self.Z:
            return self.pal[int(self.vol[ix, iy, iz])]
        return SCHIL

    def doos(self, x0, y0, z0, x1, y1, z1, s):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(min(y0, y1), max(y0, y1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1):
                    self.zet(x, y, z, s)


def rng(x, y, z, s=0):
    h = (x * 73856093) ^ (y * 19349663) ^ (z * 83492791) ^ (s * 2654435761)
    return ((h & 0xFFFFFFFF) % 1000) / 1000.0


# ---- themes: Wijsneus' grey + the copper/brass of Vadswatt ---------------------------------------------------------------
THEMA = {
    0: dict(vloer=["minecraft:polished_andesite", "minecraft:andesite"], wand="minecraft:stone_bricks", accent="minecraft:waxed_cut_copper",
            zuil="minecraft:polished_andesite", band="minecraft:waxed_copper_grate", plafond="minecraft:smooth_stone", trap="minecraft:stone_brick_stairs"),
    1: dict(vloer=["minecraft:light_gray_concrete", "minecraft:gray_concrete"], wand="minecraft:light_gray_terracotta",
            accent="minecraft:waxed_cut_copper", zuil="minecraft:waxed_copper_block", band="minecraft:waxed_copper_grate",
            plafond="minecraft:smooth_stone", trap="minecraft:stone_brick_stairs"),
    2: dict(vloer=["minecraft:polished_deepslate", "minecraft:deepslate_tiles"], wand="minecraft:stone_bricks",
            accent="minecraft:waxed_exposed_cut_copper", zuil="minecraft:waxed_exposed_copper", band="minecraft:waxed_exposed_copper_grate",
            plafond="minecraft:polished_deepslate", trap="minecraft:deepslate_tile_stairs"),
    3: dict(vloer=["minecraft:light_gray_concrete", "minecraft:smooth_stone"], wand="minecraft:black_concrete",
            accent="minecraft:waxed_weathered_cut_copper", zuil="minecraft:gray_concrete", band="minecraft:waxed_weathered_copper_grate",
            plafond="minecraft:black_concrete", trap="minecraft:polished_andesite_stairs"),
}


def hal(B, k):
    T = THEMA[k]
    y0 = feet(k)
    hoog = DAK_H if k == VERDIEPINGEN else LUCHT_H
    for x in range(MIN[0], MAX[0] + 1):
        for z in range(MIN[2], MAX[2] + 1):
            d = okt(x, z)
            if d > R_MUUR + 1.2:
                continue
            if d <= R_MUUR:
                vl = T["vloer"]
                s = vl[(x + z) % len(vl)] if k == 1 else vl[int(rng(x, k, z) * len(vl)) % len(vl)]
                if k == 2 and (abs(x) == abs(z) or x == 0 or z == 0) and d < R_ARENA:
                    s = "minecraft:waxed_cut_copper"
                if k == 0 and math.hypot(x, z) < 3.5:
                    s = "minecraft:waxed_chiseled_copper"
                B.zet(x, y0 - 1, z, s)
            if d <= R_ARENA:
                for y in range(y0, y0 + hoog):
                    B.zet(x, y, z, "minecraft:air")
            elif d <= R_MUUR:
                for y in range(y0, y0 + hoog):
                    s = T["wand"]
                    if y - y0 == 1:
                        s = T["band"]
                    elif y - y0 == hoog - 1:
                        s = T["accent"]
                    B.zet(x, y, z, s)
    if k < VERDIEPINGEN:
        for x in range(MIN[0], MAX[0] + 1):
            for z in range(MIN[2], MAX[2] + 1):
                d = okt(x, z)
                if d <= R_MUUR:
                    s = T["plafond"]
                    if d <= R_ARENA and (x % 6 == 0 or z % 6 == 0):
                        s = T["accent"]
                    B.zet(x, y0 + hoog, z, s)
                    if d <= R_ARENA - 1 and x % 6 != 0 and z % 6 != 0:
                        B.zet(x, y0 + hoog, z, "minecraft:air")
                        B.zet(x, y0 + hoog + 1, z, T["plafond"])
    # 8 pillars between the posters (none in front of the east door)
    for i in range(8):
        a = i * math.pi / 4
        cx, cz = math.cos(a) * R_ZUIL, math.sin(a) * R_ZUIL
        if abs(cz) < 3 and cx > 0:
            continue
        for dx in (0, 1):
            for dz in (0, 1):
                x, z = int(math.floor(cx)) + dx - 1, int(math.floor(cz)) + dz - 1
                for y in range(y0, y0 + (hoog if k < VERDIEPINGEN else 6)):
                    s = T["zuil"]
                    if y == y0 or y == y0 + hoog - 1:
                        s = T["accent"]
                    B.zet(x, y, z, s)
                if k == VERDIEPINGEN:
                    B.zet(x, y0 + 6, z, "minecraft:lantern[hanging=false]" if (dx, dz) == (0, 0) else "minecraft:waxed_cut_copper_slab[type=bottom]")
    # the 16 wall lamps (Java: Z7RaidBouw.lamp)
    for i in range(LAMPEN):
        a = lamp_hoek(i)
        x, z = rond(math.cos(a) * LAMP_R), rond(math.sin(a) * LAMP_R)
        B.zet(x, y0 + LAMP_Y, z, LAMP_AAN if k == 0 else LAMP)
        # a little copper hood over each lamp, flush with the wall
        B.zet(x, y0 + LAMP_Y + 1, z, T["accent"])
    # the 8 poster boards (paper-white planks on the wall behind the text displays)
    if k in (1, 3, 0):
        for i in range(POSTERS):
            a = poster_hoek(i)
            ux, uz = math.cos(a), math.sin(a)
            for w in (-1, 0, 1):
                bx = ux * (R_ARENA + 0.7) - uz * w
                bz = uz * (R_ARENA + 0.7) + ux * w
                for y in (y0 + 2, y0 + 3, y0 + 4):
                    B.zet(bx, y, bz, "minecraft:birch_planks" if k != 3 else "minecraft:white_concrete")
                B.zet(bx, y0 + 5 if k != 3 else y0 + 1, bz, "minecraft:waxed_cut_copper")
    # benches: slabs in front of the wall (half steps)
    if k < VERDIEPINGEN:
        for i in range(48):
            a = i * 2 * math.pi / 48
            if abs(math.sin(a)) < 0.25 and math.cos(a) > 0:
                continue
            x, z = rond(math.cos(a) * (R_ARENA - 0.4)), rond(math.sin(a) * (R_ARENA - 0.4))
            if B.get(x, y0, z) == "minecraft:air":
                B.zet(x, y0, z, T["trap"].replace("_stairs", "_slab") + "[type=bottom]")
    deur(B, k, T)
    if k < VERDIEPINGEN:
        trap(B, k, T)
        for x in range(-18, 19, 6):
            for z in range(-18, 19, 6):
                if okt(x, z) < R_ZUIL - 2 and (x, z) != (0, 0):
                    B.zet(x, y0 + LUCHT_H - 1, z, "minecraft:iron_chain[axis=y]")
                    B.zet(x, y0 + LUCHT_H - 2, z, "minecraft:lantern[hanging=true]")


def deur(B, k, T):
    y0 = feet(k)
    for x in range(20, 24):
        for z in range(-1, 2):
            for y in range(y0, y0 + 4):
                B.zet(x, y, z, "minecraft:air")
            B.zet(x, y0 - 1, z, T["accent"])
        B.zet(x, y0 + 4, -1, T["accent"])
        B.zet(x, y0 + 4, 1, T["accent"])
        B.zet(x, y0 + 4, 0, T["band"])
    for x in range(24, 33):
        for z in range(-3, 6):
            if x >= 28 and z < 3:
                continue
            for y in range(y0, y0 + 4):
                B.zet(x, y, z, "minecraft:air")
            B.zet(x, y0 - 1, z, T["vloer"][0])
            B.zet(x, y0 + 4, z, T["plafond"] if k < VERDIEPINGEN else "minecraft:dark_oak_planks")
    B.zet(26, y0, -3, "minecraft:lantern[hanging=false]")
    B.zet(24, y0, 5, T["trap"] + "[facing=north,half=bottom,shape=straight]")
    B.zet(25, y0, 5, T["trap"] + "[facing=north,half=bottom,shape=straight]")
    if k == VERDIEPINGEN:   # Het Archief van de Stilte: bookshelves along the landing walls
        for x in range(24, 28):
            for y in range(y0, y0 + 3):
                B.zet(x, y, -4, "minecraft:bookshelf")
                if x > 25:
                    B.zet(x, y, 6, "minecraft:bookshelf")
        for z in range(-3, 6):
            for y in range(y0, y0 + 3):
                if z not in (-1, 0, 1):
                    B.zet(28 if z < 3 else 33, y, z, "minecraft:bookshelf")
        B.zet(27, y0, -3, "minecraft:lectern[facing=south,has_book=false,powered=false]")


def trap(B, k, T):
    """Switchback up to floor k+1 (as zone 6): flight A (x 28-29) north, mid landing z -4..-6, flight B (x 31-32) south."""
    y0 = feet(k)
    trapblok = T["trap"]
    for x in range(28, 33):
        for z in range(-6, 3):
            for y in range(y0, y0 + VERDIEPING + 4):
                B.zet(x, y, z, "minecraft:air")
    for z in range(-6, 6):
        for y in range(y0 - 1, y0 + VERDIEPING + 4):
            B.zet(33, y, z, T["wand"] if T["wand"] != "minecraft:black_concrete" else "minecraft:stone_bricks")
    for x in range(28, 34):
        for y in range(y0 - 1, y0 + VERDIEPING + 4):
            B.zet(x, y, -7, "minecraft:stone_bricks")
    for i in range(6):
        z = 2 - i
        for x in (28, 29):
            for y in range(y0 - 1, y0 + i):
                B.zet(x, y, z, "minecraft:stone_bricks")
            B.zet(x, y0 + i, z, f"{trapblok}[facing=north,half=bottom,shape=straight]")
    for x in range(28, 33):
        for z in range(-6, -3):
            for y in range(y0 - 1, y0 + 6):
                B.zet(x, y, z, "minecraft:stone_bricks")
            B.zet(x, y0 + 5, z, T["vloer"][0])
    B.zet(30, y0 + 6, -6, "minecraft:lantern[hanging=false]")
    for j in range(6):
        z = -3 + j
        for x in (31, 32):
            for y in range(max(y0 - 1, y0 + 4 + j), y0 + 6 + j):
                B.zet(x, y, z, "minecraft:stone_bricks")
            B.zet(x, y0 + 6 + j, z, f"{trapblok}[facing=south,half=bottom,shape=straight]")
    for z in range(-3, 3):
        for y in range(y0 - 1, y0 + VERDIEPING + 3):
            B.zet(30, y, z, "minecraft:stone_bricks")
    for z in range(-3, 3):
        for x in (31, 32):
            for y in range(y0 + 7 + (z + 3), y0 + VERDIEPING + 3):
                B.zet(x, y, z, "minecraft:air")
    for z in range(-3, 3):
        for x in (28, 29):
            for y in range(y0 + 9, y0 + VERDIEPING):
                B.zet(x, y, z, "minecraft:stone_bricks")
    for x in (28, 29):
        B.zet(x, y0 + VERDIEPING, 2, "minecraft:iron_bars")
    for x in (28, 29):
        for y in range(y0 + 1, y0 + 4):
            B.zet(x, y, 2, POORT)


def thema_details(B):
    # floor 2: copper horn brackets behind the 8 horn spots, pipes along the ceiling beams
    y2 = feet(2)
    for i in range(8):
        a = toeter_hoek(i)
        ux, uz = math.cos(a), math.sin(a)
        for r in (21.6, 22.6):
            B.zet(ux * r, y2 + TOETER_Y, uz * r, "minecraft:waxed_oxidized_copper")
            B.zet(ux * r, y2 + TOETER_Y + 1, uz * r, "minecraft:waxed_oxidized_cut_copper")
        B.zet(ux * (R_ARENA + 0.2), y2 + TOETER_Y - 1, uz * (R_ARENA + 0.2), "minecraft:waxed_oxidized_copper_grate")
    for x in range(-18, 19):
        if okt(x, 0) < R_ARENA - 1:
            B.zet(x, y2 + LUCHT_H - 1, -6, "minecraft:waxed_copper_grate")
            B.zet(x, y2 + LUCHT_H - 1, 6, "minecraft:waxed_copper_grate")
    # floor 3: the Wijsplatform
    y3 = feet(3)
    for x in range(MIN[0], MAX[0] + 1):
        for z in range(MIN[2], MAX[2] + 1):
            r = math.hypot(x + 0.5, z + 0.5)
            d = okt(x, z)
            if d > R_MUUR + 1:
                continue
            if r <= PLATFORM_R:
                sector = int(((math.degrees(math.atan2(z + 0.5, x + 0.5)) + 360) % 360) // 45) % 2 == 0
                B.zet(x, y3 - 1, z, "minecraft:light_gray_concrete" if sector and r > 7.5 else "minecraft:smooth_stone")
                if abs(r - 7.5) < 0.5 or abs(r - 12) < 0.5:
                    B.zet(x, y3 - 1, z, "minecraft:polished_andesite")
            elif d <= R_ARENA:
                B.zet(x, y3 - 1, z, "minecraft:waxed_weathered_copper_grate" if (x + z) % 2 else "minecraft:waxed_weathered_cut_copper")
            # railing at the platform's edge, four gaps (N, E, S, W)
            if PLATFORM_R - 0.5 < r <= PLATFORM_R + 0.5:
                a = math.degrees(math.atan2(z + 0.5, x + 0.5)) % 90
                if not (a < 8 or a > 82):
                    B.zet(x, y3, z, "minecraft:iron_bars")
            # the dome: black, stars
            top = y3 + DAK_H + int(3 * max(0.0, 1 - (r / R_MUUR) ** 2))
            if d <= R_ARENA:
                for y in range(y3 + DAK_H, top):
                    B.zet(x, y, z, "minecraft:air")
            for y in (top, top + 1):
                s = "minecraft:black_concrete"
                if y == top and d <= R_ARENA and rng(x, y, z, 7) < 0.05:
                    s = "minecraft:sea_lantern" if rng(x, y, z, 8) < 0.3 else "minecraft:glowstone"
                B.zet(x, y, z, s)
    # the skyline of Vadswatt painted on the wall: grey towers with pink lit windows, a Centrale chimney
    for x in range(MIN[0], MAX[0] + 1):
        for z in range(MIN[2], MAX[2] + 1):
            d = okt(x, z)
            if not (R_ARENA < d <= R_ARENA + 1.2):
                continue
            a = math.atan2(z, x)
            h = 3 + int(6 * abs(math.sin(a * 5)) + 4 * abs(math.sin(a * 13 + 1)))
            if abs(math.sin(a * 2)) > 0.97:
                h = 13   # the Centrale's chimneys
            for y in range(y3 + 2, y3 + 2 + h):
                if any(t in B.get(x, y, z) for t in ("copper_bulb", "white_concrete", "cut_copper")):
                    continue   # (the lamps, their hoods and the poster boards stay)
                s = "minecraft:gray_concrete" if h < 13 else "minecraft:light_gray_concrete"
                if (y - y3) % 2 == 0 and (x + z) % 3 == 0 and y < y3 + 1 + h:
                    s = "minecraft:pink_stained_glass" if rng(x, y, z, 9) < 0.7 else "minecraft:pearlescent_froglight"
                B.zet(x, y, z, s)
    # the middle: a plaque where the light column stands after the clear
    B.zet(0, y3 - 1, 0, "minecraft:waxed_chiseled_copper")
    # floor 0: the copper start circle and the exit arch
    y0 = feet(0) - 1
    sx, sz = START
    for x in range(sx - 4, sx + 5):
        for z in range(sz - 4, sz + 5):
            d = math.hypot(x - sx, z - sz)
            if d <= 3.0:
                B.zet(x, y0, z, "minecraft:orange_glazed_terracotta")
            elif d <= 3.7:
                B.zet(x, y0, z, "minecraft:waxed_copper_block")
    ux, uz = UITGANG
    for z in range(uz - 1, uz + 2):
        for y in range(feet(0), feet(0) + 4):
            B.zet(ux - 1, y, z, "minecraft:air")
            B.zet(ux - 2, y, z, "minecraft:pink_stained_glass" if y < feet(0) + 3 else "minecraft:waxed_chiseled_copper")
            B.zet(ux - 3, y, z, "minecraft:obsidian")
    B.zet(ux - 1, feet(0) + 4, uz, "minecraft:waxed_chiseled_copper")


def bouw():
    B = Bouw()
    for k in range(VERDIEPINGEN + 1):
        hal(B, k)
    thema_details(B)
    return B


def verbind(B):
    try:
        import verbind as V
    except ImportError:
        print("wijstoren_binnen: no tools/vadsrijk/verbind.py: connection states left as written")
        return 0
    return V.verbind_vol(B.vol, B.pal, B.id, rand=0)


def schrijf(B):
    pal = []
    for s in B.pal:
        naam, _, rest = s.partition("[")
        props = {}
        if rest:
            for kv in rest.rstrip("]").split(","):
                k, v = kv.split("=")
                props[k] = v
        pal.append((naam, props))
    xs, ys, zs = np.nonzero(np.ones_like(B.vol, bool))
    st = B.vol[xs, ys, zs]
    os.makedirs(os.path.dirname(UIT), exist_ok=True)
    return nbtsnel.schrijf(UIT, (B.X, B.Y, B.Z), pal, xs.astype(np.int32), ys.astype(np.int32), zs.astype(np.int32), st.astype(np.int32))


def controleer(B):
    """Walkability + the Java contract: stair steps, headroom, gates, lamps (copper bulbs) and the start circle."""
    fout = []
    for k in range(VERDIEPINGEN):
        y0 = feet(k)
        for i in range(6):
            if "stairs" not in B.get(28, y0 + i, 2 - i):
                fout.append(f"floor {k}: flight A step {i}")
            if "stairs" not in B.get(31, y0 + 6 + i, -3 + i):
                fout.append(f"floor {k}: flight B step {i}")
        if B.get(31, y0 + VERDIEPING - 1, 3) == "minecraft:air":
            fout.append(f"floor {k}: no top landing floor")
        for dy in (0, 1):
            if B.get(31, y0 + VERDIEPING + dy, 3) != "minecraft:air":
                fout.append(f"floor {k}: top landing blocked")
        for y in range(1, 4):
            if B.get(28, y0 + y, 2) != POORT:
                fout.append(f"floor {k}: gate cell {y}")
    for k in range(VERDIEPINGEN + 1):
        y0 = feet(k)
        for (x, z) in ((25, 1), (0, 0), (29, 3), (8, 0)):
            for dy in (0, 1):
                if B.get(x, y0 + dy, z) != "minecraft:air":
                    fout.append(f"floor {k}: no headroom at {x},{z}")
            if B.get(x, y0 - 1, z) == "minecraft:air":
                fout.append(f"floor {k}: no floor at {x},{z}")
        for i in range(LAMPEN):
            a = lamp_hoek(i)
            if "copper_bulb" not in B.get(rond(math.cos(a) * LAMP_R), y0 + LAMP_Y, rond(math.sin(a) * LAMP_R)):
                fout.append(f"floor {k}: lamp {i}")
    return fout


def main():
    B = bouw()
    n = verbind(B)
    fout = controleer(B)
    for f in fout:
        print("LOOPCHECK", f)
    blokken = schrijf(B)
    print(f"wijstoren_binnen: {B.X}x{B.Y}x{B.Z}, {blokken} blocks, {len(B.pal)} states, verbind changed {n}, loopcheck {len(fout)} -> {UIT}")
    return 1 if fout else 0


if __name__ == "__main__":
    sys.exit(main())
