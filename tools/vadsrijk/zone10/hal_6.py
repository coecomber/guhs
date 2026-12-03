"""Zone 10 hall 6 De Grote Pers (BOUWPLAN10 2.7): the OUTSIDE of Drukduim's fortress (the raid itself is an instance far away).

World-axis build on the land's hall (floor y 78, dome to 196). Everything in world blocks; y = the cell the feet stand in.
  - the fortress (81 x 111, walls to 124, pilasters, arches in the moat, slits with cold lamps behind glass, oven slits orange),
    two gate towers on the west front (caps of dark tiles), the closed gate with portcullis and the raised drawbridge;
  - the lava moat all round (14 wide, air down to 30, still SOURCE lava 26..29, rock floor 25), parapets on the outer edge;
  - three giant press frames ("de Duimen", static) over the roof, each with a thumb-shaped press block half down in its roof slot;
  - De Kade (west, where gallery 5-6 comes in): paving, the raid cushion (3 x 3 pink wool, flush) with room for Fluister and Hendel,
    crates TE VERZENDEN with the end of the buizenpost (glass tube from the Meterzaal over the moat), the Koekjespers spot;
    under the quay a stair down along the moat wall to a lava ledge (salamander mother, steentje 16);
  - De Buitenwerken (hq07): scaffold stair -> catwalk on the big Persleiding over the moat -> wall galleries on the fortress with
    watch lamps and shadow niches -> side door -> De Meterzaal; side paths: up to the roof (the reserve thimble, treasure) and over a
    plank bridge to Het Duimtuintje (a walled garden on a bastion over the moat, own lava flowers);
  - De Meterzaal: De Grote Meter (12 dials, RIDDERRIJK at zero), 41 scratches and KLOPT. NIET., Kwark's desk and waste bin,
    the door made for Drukduim, the mouth of the buizenpost;
  - the road round the south of the moat to gallery 6-7, cranes, crates, light (cold white, oven orange, the moat).
"""
import math

import numpy as np

import adapter as A
from rvorm import trap, plaat

CX, CZ = 5381, -3141
Y = 78                          # stand height of the hall floor (floor block 77)
VX0, VX1, VZ0, VZ1 = 5341, 5421, -3201, -3091       # fortress footprint (inclusive)
GR = 14
GX0, GX1, GZ0, GZ1 = VX0 - GR, VX1 + GR, VZ0 - GR, VZ1 + GR   # moat outer box (inclusive)
DAK = 124                       # roof block (stand 125)
LAVA0, LAVA1 = 26, 29
GANG = 94                       # deck block of the outworks galleries (stand 95)
MZ = dict(x0=5390, x1=5414, z0=-3166, z1=-3142, y=95, top=121)   # De Meterzaal (inner air box, stand y)
PERS_Z = (-3177, -3146, -3115)  # the three press frames (centre z)
KUSSEN = (5321, -3146)          # raid cushion centre (in front of the gate)

VESTING = A.Mix(("stone_bricks", 64), ("polished_andesite", 14), ("cracked_stone_bricks", 8), ("andesite", 8), ("cobbled_deepslate", 6), seed=61)
DONKER = A.Mix(("polished_deepslate", 60), ("deepslate_bricks", 30), ("cobbled_deepslate", 10), seed=62)
IJZER = "iron_block"
BASALT = "polished_basalt[axis=y]"
KADE = A.Mix(("polished_andesite", 60), ("stone_bricks", 25), ("andesite", 15), seed=63)
LICHT = "light[level=13,waterlogged=false]"
LICHT_ZACHT = "light[level=9,waterlogged=false]"


def S(n):
    return plaat(n)


def kant(f):
    return {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}[f]


# ------------------------------------------------------------------ helpers
def lamp_achter_glas(W, x, y, z, f, kleur="light_gray"):
    """a cold lamp behind a pane in a wall: the pane on the face (x, y, z), the lamp one block into the wall (direction -f)."""
    dx, dz = kant(f)
    W.zet(x, y, z, f"{kleur}_stained_glass_pane")
    W.zet(x - dx, y, z - dz, "sea_lantern")


def ovenspleet(W, x, y, z, f, n=3):
    dx, dz = kant(f)
    for k in range(n):
        W.zet(x, y + k, z, "orange_stained_glass_pane")
        W.zet(x - dx, y + k, z - dz, "shroomlight")


def stapel(W, x, z, y, n, seed):
    """a small heap of crates (barrels and logs) n wide, 1-2 high, NOT on a route."""
    r = np.random.default_rng(seed)
    for i in range(n):
        for j in range(2):
            h = 1 + int(r.random() < .45)
            for k in range(h):
                W.zet(x + i, y + k, z + j, "barrel[facing=up,open=false]" if r.random() < .6 else "spruce_planks")


def lichtraster(W, x0, z0, x1, z1, y, stap=7, lvl=15, test=None, hoog=1):
    """invisible light blocks over a floor (stand y), every stap blocks, only in free air (level 15, stap 7, one above the floor:
    every cell of the floor gets block light >= 7, BOUWPLAN10 4.2)."""
    for x in range(x0, x1 + 1, stap):
        for z in range(z0, z1 + 1, stap):
            if test is not None and not test(x, z):
                continue
            if W.leeg(x, y + hoog, z) and W.leeg(x, y, z) and not W.leeg(x, y - 1, z):
                W.zet(x, y + hoog, z, f"light[level={lvl},waterlogged=false]")


def bocht_trap(W, x, z, y0, f, n, breed, mat, vrij=3, onder=None, leuning=None):
    """n stair blocks up in direction f from floor y0 (first step at (x, z)), breed wide to the right; below: onder (fill) or an
    upside-down stair; leuning = fence on both sides (one block above each step)."""
    dx, dz = kant(f)
    rx, rz = {"north": (1, 0), "south": (-1, 0), "east": (0, 1), "west": (0, -1)}[f]
    for k in range(n):
        for b in range(breed):
            a, c = x + dx * k + rx * b, z + dz * k + rz * b
            W.vul(a, y0 + k + 1, c, a, y0 + k + vrij, c, None)
            W.zet(a, y0 + k, c, trap(mat, f))
            if onder and k:
                W.vul(a, y0 - 1, c, a, y0 + k - 1, c, onder)
            elif k:
                W.zet(a, y0 + k - 1, c, trap(mat, {"north": "south", "south": "north", "east": "west", "west": "east"}[f], "top"))
        if leuning:
            for b in (-1, breed):
                a, c = x + dx * k + rx * b, z + dz * k + rz * b
                if W.leeg(a, y0 + k + 1, c):
                    W.zet(a, y0 + k + 1, c, leuning)
    return x + dx * n, y0 + n, z + dz * n


# ------------------------------------------------------------------ the moat
def gracht(W):
    for x in range(GX0, GX1 + 1):
        for z in range(GZ0, GZ1 + 1):
            if VX0 <= x <= VX1 and VZ0 <= z <= VZ1:
                continue
            W.vul(x, 30, z, x, Y - 1, z, None)
            W.vul(x, LAVA0, z, x, LAVA1, z, "lava[level=0]")
            W.zet(x, LAVA0 - 1, z, "blackstone")
    # coping + parapet on the outer edge (1.5 high wall: no stepping off into the 50-block drop)
    for x in range(GX0 - 1, GX1 + 2):
        for z in (GZ0 - 1, GZ1 + 1):
            W.zet(x, Y - 1, z, "polished_andesite")
            W.zet(x, Y, z, "andesite_wall")
    for z in range(GZ0 - 1, GZ1 + 2):
        for x in (GX0 - 1, GX1 + 1):
            W.zet(x, Y - 1, z, "polished_andesite")
            W.zet(x, Y, z, "andesite_wall")
    # the outer moat wall: dressed stone in the top band (rough rock below shows by itself)
    for x in range(GX0, GX1 + 1):
        for z in (GZ0, GZ1):
            pass
    # oven glow from the depth: shroomlight behind orange panes in the outer wall, low
    for z in range(GZ0 + 6, GZ1 - 4, 18):
        ovenspleet(W, GX1, 34, z, "west")
    for x in range(GX0 + 8, GX1 - 4, 18):
        ovenspleet(W, x, 34, GZ0, "south")
        ovenspleet(W, x, 34, GZ1, "north")


# ------------------------------------------------------------------ the fortress
def vesting(W):
    W.vul(VX0, LAVA0 - 1, VZ0, VX1, DAK, VZ1, VESTING)
    # pilasters every 10 (2 wide, 1 out), from the lava to the roof; arches between them in the moat
    for x in list(range(VX0, VX1 + 1, 10)):
        for z, f in ((VZ0 - 1, -1), (VZ1 + 1, 1)):
            W.vul(x, LAVA0 - 1, z, min(x + 1, VX1), DAK, z, DONKER)
    for z in list(range(VZ0, VZ1 + 1, 10)):
        for x in (VX0 - 1, VX1 + 1):
            W.vul(x, LAVA0 - 1, z, x, DAK, min(z + 1, VZ1), DONKER)
    # recessed arches between the pilasters (y 30..56 + a half circle), oven slits in their middle
    def boog(x, z, f, lang):
        dx, dz = kant(f)
        ux, uz = (0, 1) if f in ("east", "west") else (1, 0)
        r = lang / 2.0
        for k in range(lang):
            t = k + .5 - r
            top = 54 + int(math.sqrt(max(0.0, r * r - t * t)))
            for y in range(31, top + 1):
                W.zet(x + ux * k, y, z + uz * k, None)
        ovenspleet(W, x + ux * (lang // 2) - dx, 40, z + uz * (lang // 2) - dz, f, 4)
    for x in range(VX0 + 2, VX1 - 7, 10):
        boog(x, VZ0, "north", 8)
        boog(x, VZ1, "south", 8)
    for z in range(VZ0 + 2, VZ1 - 7, 10):
        boog(VX0, z, "west", 8)
        boog(VX1, z, "east", 8)
    # string courses at the hall floor and at 108; crenellations on the roof edge
    for y in (Y - 1, 108):
        for x in range(VX0, VX1 + 1):
            for z in (VZ0, VZ1):
                W.zet(x, y, z, "polished_andesite")
        for z in range(VZ0, VZ1 + 1):
            for x in (VX0, VX1):
                W.zet(x, y, z, "polished_andesite")
    for x in range(VX0, VX1 + 1):
        for z in (VZ0, VZ1):
            if (x - VX0) % 3 != 2:
                W.zet(x, DAK + 1, z, "stone_bricks")
    for z in range(VZ0, VZ1 + 1):
        for x in (VX0, VX1):
            if (z - VZ0) % 3 != 2:
                W.zet(x, DAK + 1, z, "stone_bricks")
    # the roof itself: dark tiles
    W.vul(VX0 + 1, DAK, VZ0 + 1, VX1 - 1, DAK, VZ1 - 1, A.Mix(("polished_deepslate", 50), ("deepslate_tiles", 50), seed=64))
    # slits with cold lamps behind glass, in every bay at 88 and 100 and 116
    for y in (88, 100, 116):
        for x in range(VX0 + 6, VX1 - 2, 10):
            for k in range(3):
                lamp_achter_glas(W, x, y + k, VZ0, "north")
                lamp_achter_glas(W, x, y + k, VZ1, "south")
        for z in range(VZ0 + 6, VZ1 - 2, 10):
            if not (-3155 <= z <= -3137):         # not over the gate
                for k in range(3):
                    lamp_achter_glas(W, VX0, y + k, z, "west")
                    lamp_achter_glas(W, VX1, y + k, z, "east")
    torens(W)
    poort(W)


def torens(W):
    for (z0, z1) in ((-3173, -3162), (-3130, -3119)):
        x0, x1 = VX0 - 4, VX0 + 7
        W.vul(x0, LAVA0 - 1, z0, x1, 146, z1, VESTING)
        for x in (x0, x1):
            for z in (z0, z1):
                W.vul(x, LAVA0 - 1, z, x, 147, z, DONKER)
        for x in range(x0, x1 + 1):
            for z in (z0, z1):
                if (x - x0) % 2 == 0:
                    W.zet(x, 147, z, "stone_bricks")
        for z in range(z0, z1 + 1):
            for x in (x0, x1):
                if (z - z0) % 2 == 0:
                    W.zet(x, 147, z, "stone_bricks")
        # cap: a stepped pyramid of dark tiles with a lamp in the top
        cx, cz = (x0 + x1) / 2, (z0 + z1) / 2
        for k in range(7):
            r = 5.5 - k * .8
            for x in range(x0, x1 + 1):
                for z in range(z0, z1 + 1):
                    if abs(x + .5 - cx - .5) <= r and abs(z + .5 - cz - .5) <= r:
                        W.zet(x, 147 + k, z, "deepslate_tiles")
        W.zet(int(cx), 154, int(cz), "sea_lantern")
        for y in (96, 112, 128, 140):
            for z in range(z0 + 4, z1 - 2, 4):
                lamp_achter_glas(W, x0, y, z, "west")
                lamp_achter_glas(W, x0, y + 1, z, "west")


def poort(W):
    """the closed gate between the towers (west front), the portcullis and the raised drawbridge."""
    z0, z1 = -3150, -3143
    for z in range(z0, z1 + 1):
        t = z + .5 - (z0 + z1 + 1) / 2
        top = 88 + int(math.sqrt(max(0.0, 16 - t * t)))
        W.vul(VX0 - 1, Y, z, VX0 + 1, top, z, None)
        W.vul(VX0 + 2, Y, z, VX0 + 2, top, z, IJZER if (z - z0) % 3 == 0 else "dark_oak_planks")
        W.vul(VX0, Y, z, VX0, top, z, "iron_bars")
    W.vul(VX0 - 1, Y - 1, z0 - 1, VX0 + 1, Y - 1, z1 + 1, "polished_basalt[axis=x]")
    # frame
    for z in (z0 - 1, z1 + 1):
        W.vul(VX0 - 1, Y, z, VX0 - 1, 93, z, BASALT)
    W.vul(VX0 - 1, 93, z0 - 1, VX0 - 1, 94, z1 + 1, "polished_deepslate")
    # the raised drawbridge: a plate standing up in front of the gate (over the moat), chains to the wall above
    W.vul(VX0 - 2, Y - 1, z0, VX0 - 2, Y + 13, z1, A.Mix(("spruce_planks", 70), ("stripped_spruce_log[axis=y]", 30), seed=65))
    for y in (Y + 2, Y + 7, Y + 12):
        W.vul(VX0 - 3, y, z0, VX0 - 3, y, z1, "iron_block")
    for z in (z0, z1):
        for (x, y, zz, as_) in W.lijn((VX0 - 2.5, Y + 14.5, z + .5), (VX0 - .5, 101.5, z + .5)):
            if W.leeg(x, y, zz):
                W.zet(x, y, zz, "iron_chain[axis=%s,waterlogged=false]" % as_)


def persen(W):
    """three giant press frames over the roof, the thumb half down in its roof slot (static; the client may move them)."""
    for cz in PERS_Z:
        for (x0, x1) in ((5345, 5350), (5412, 5417)):
            W.vul(x0, DAK + 1, cz - 3, x1, 171, cz + 2, A.Mix(("polished_deepslate", 55), ("iron_block", 15), ("deepslate_tiles", 30), seed=66))
            for y in range(DAK + 4, 170, 8):
                W.vul(x0, y, cz - 3, x1, y, cz + 2, "iron_block")
        W.vul(5345, 166, cz - 3, 5417, 172, cz + 2, A.Mix(("polished_deepslate", 60), ("iron_block", 25), ("smooth_basalt", 15), seed=67))
        W.vul(5345, 168, cz - 3, 5417, 168, cz + 2, "iron_block")
        # the slot in the roof and the pink glow of the pressed crystals in it
        W.vul(5372, DAK - 6, cz - 5, 5390, DAK, cz + 4, None)
        W.vul(5372, DAK - 7, cz - 5, 5390, DAK - 7, cz + 4, "pink_stained_glass")
        W.vul(5373, DAK - 8, cz - 4, 5389, DAK - 8, cz + 3, "pearlescent_froglight")
        # the thumb: a capsule (14 wide, 8 deep) from y 120 to 162 with a nail on the west side
        cx = 5381
        W.vorm(cx - 8, DAK - 5, cz - 5, cx + 8, 163, cz + 5,
               lambda x, y, z, cz=cz: ((x - cx - .5) / 7.2) ** 2 + ((z - cz - .5) / 4.6) ** 2 + (np.minimum(y - 128.0, 0) / 8.5) ** 2 <= 1,
               A.Mix(("iron_block", 55), ("smooth_stone", 30), ("polished_andesite", 15), seed=68))
        W.vorm(cx - 8, DAK - 3, cz - 4, cx - 5, 134, cz + 3,
               lambda x, y, z, cz=cz: (((z - cz - .5) / 3.4) ** 2 + ((y - 128.0) / 5.0) ** 2 <= 1) & (x < cx - 4.8)
               & (((x - cx - .5) / 7.2) ** 2 + ((z - cz - .5) / 4.6) ** 2 + (np.minimum(y - 128.0, 0) / 8.5) ** 2 <= 1),
               "smooth_quartz", alleen=[W.id("iron_block"), W.id("smooth_stone"), W.id("polished_andesite")])
        for dz in (-2, 1):
            for dx in (-4, 3):
                W.vul(cx + dx, 163, cz + dz, cx + dx, 165, cz + dz, BASALT)


# ------------------------------------------------------------------ the quay (De Kade)
def kade(W, inhal):
    x0, x1, z0, z1 = 5284, GX0 - 2, -3214, -3066
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if inhal(x, z) and W.get(x, Y - 1, z) != "minecraft:air" and W.leeg(x, Y, z):
                W.zet(x, Y - 1, z, KADE)
    # border stripes (stone bricks) every 8 along z, the edge band along the moat
    for z in range(z0, z1 + 1, 8):
        for x in range(x0, x1 + 1):
            if inhal(x, z) and W.leeg(x, Y, z):
                W.zet(x, Y - 1, z, "stone_bricks")
    # the raid cushion: 3 x 3 pink wool, flush with the quay (stand on it); a pink carpet rim around it
    kx, kz = KUSSEN
    W.vul(kx - 1, Y - 1, kz - 1, kx + 1, Y - 1, kz + 1, "pink_wool")
    W.vul(kx - 2, Y - 1, kz - 2, kx + 2, Y - 1, kz - 2, "polished_basalt[axis=x]")
    W.vul(kx - 2, Y - 1, kz + 2, kx + 2, Y - 1, kz + 2, "polished_basalt[axis=x]")
    W.vul(kx - 2, Y - 1, kz - 1, kx - 2, Y - 1, kz + 1, "polished_basalt[axis=z]")
    W.vul(kx + 2, Y - 1, kz - 1, kx + 2, Y - 1, kz + 1, "polished_basalt[axis=z]")
    W.anker("zone10_raid_ingang", kx, Y, kz, 270, "het grote kussen op de kade (raidingang)")
    # crates TE VERZENDEN and the end of the buizenpost (south part of the quay)
    tx, tz = 5316, -3110
    stapel(W, tx - 6, tz + 4, Y, 4, 3)
    stapel(W, tx - 2, tz + 6, Y, 3, 4)
    W.vul(tx - 1, Y, tz + 1, tx + 1, Y, tz + 2, "barrel[facing=up,open=false]")
    W.zet(tx, Y + 1, tz + 1, "barrel[facing=up,open=false]")
    W.zet(tx - 2, Y, tz + 1, S("spruce"))           # half step up onto the pile (steentje 18)
    W.bord(tx + 2, Y, tz + 1, ["TE VERZENDEN", "Aan: de Keizer", "Afz.: de Duim", ""], hout="spruce", rot=12)
    W.anker("zone10_steentje_18", tx - 1, Y + 1, tz + 1, 90, "op de stapel TE VERZENDEN")
    W.anker("zone10_buizenpost_uit", tx - 2, Y, tz - 2, 90, "waar de buizenpost je op de kade legt")
    W.anker("zone10_pers_kade", 5308, Y, -3146, 270, "De Kade")
    # the Koekjespers spot: flat and free x -9..+5, z -6..+3 (props are entities); Drukduim stands at +4
    kp = (5309, -3196)
    for x in range(kp[0] - 10, kp[0] + 7):
        for z in range(kp[1] - 7, kp[1] + 5):
            if inhal(x, z):
                W.vul(x, Y, z, x, Y + 5, z, None)
    W.anker("zone10_koekjespers", kp[0], Y, kp[1], 180, "De Koekjespers (spelen; vrij vlak x -9..+5, z -6..+3)")
    W.anker("zone10_drukduim", kp[0] + 4, Y, kp[1], 180, "Drukduim na de raid, bij de koekjespers")
    W.anker("zone10_brief_brie_liegt", kp[0] + 5, Y, kp[1] + 2, 180, "de brief waar hij op zit")
    # npc spots on the quay (the raid places Fluister and Hendel 3 west of the cushion itself: kept free)
    W.anker("zone10_knarsbeen", 5312, Y, -3128, 270, "Knarsbeen smeert zijn knieen (na de raid)")
    W.anker("zone10_kwark", 5310, Y, -3162, 270, "Kwark sorteert de post (na de raid)")
    W.anker("zone10_persknecht", 5300, Y, -3120, 90, "een Persknecht op de kade")
    W.anker("zone10_salamandertje", 5304, Y, -3138, 90, "het verdwaalde salamandertje (gp1)")
    # quay lamps: cold lamp posts along the parapet (on the outer side of the walking area)
    for z in range(-3206, -3070, 12):
        if abs(z - KUSSEN[1]) < 5:
            continue
        x = GX0 - 2
        W.vul(x, Y, z, x, Y + 2, z, "polished_andesite_wall" if False else "andesite_wall")
        W.zet(x, Y + 3, z, "sea_lantern")
        W.zet(x, Y + 4, z, "polished_andesite_slab[type=bottom,waterlogged=false]")
    W.bord(KUSSEN[0] - 1, Y, KUSSEN[1] + 3, ["DE GROTE PERS", "Raidingang", "Op het kussen", "staan. 3 tellen."], hout="spruce", rot=4)


def onder_de_kade(W):
    """a stair under the quay along the west moat wall down to a ledge over the lava (gp1 salamanders, steentje 16)."""
    x0, x1 = GX0 - 5, GX0 - 2          # corridor 4 wide, in the rock under the quay; the moat side gets a parapet
    ztop = -3090
    # the opening in the quay with a parapet round it
    n = Y - 33
    for k in range(n + 1):
        z = ztop - k
        by = Y - k if k else Y - 1    # step k: a stair block at Y - k (back half on the quay side); k = 0: the quay floor
        W.vul(x0, by + 1, z, x1 + 1, by + 3, z, None)
        for x in range(x0, x1 + 1):
            W.zet(x, by, z, trap("stone_brick", "south") if k else "stone_bricks")
            W.zet(x, by - 1, z, "stone_bricks")
        y = by + 1
        W.zet(x1 + 1, by, z, "stone_bricks")
        W.zet(x1 + 1, y, z, "stone_bricks")
        W.zet(x1 + 1, y + 1, z, "andesite_wall")
        if k > 5:
            W.vul(x1 + 1, y + 2, z, x1 + 1, y + 3, z, None if k % 5 else "stone_bricks")
        W.zet(x1 + 1, y + 4, z, "stone_bricks")
    # the opening: from the quay surface down (railing on the quay round the hole)
    for z in range(ztop - 4, ztop + 1):
        W.zet(x0 - 1, Y, z, "andesite_wall")
    for x in range(x0 - 1, x1 + 2):
        W.zet(x, Y, ztop - 5, "andesite_wall")
    W.vul(x0, Y, ztop + 1, x1, Y, ztop + 1, None)
    # the ledge at stand 33, open to the moat over a 2-high parapet, arched windows
    zl0, zl1 = ztop - n - 1, -3205
    for z in range(zl1, zl0 + 1):
        W.vul(x0, 33, z, x1, 37, z, None)
        W.vul(x0, 32, z, x1, 32, z, A.Mix(("stone_bricks", 70), ("polished_andesite", 30), seed=69))
        W.zet(x1 + 1, 32, z, "stone_bricks")
        W.zet(x1 + 1, 33, z, "stone_bricks")
        W.zet(x1 + 1, 34, z, "andesite_wall")
        W.vul(x1 + 1, 35, z, x1 + 1, 37, z, None if (z - zl1) % 6 else "stone_bricks")
        W.zet(x1 + 1, 38, z, "stone_bricks")
    for z in range(zl1, zl0 + 1, 6):
        W.zet(x0 + 1, 35, z, "light[level=14,waterlogged=false]")
        W.zet(x0 - 1, 35, z, "shroomlight")
    for k in range(0, n, 6):
        W.zet(x0 - 1, Y - k + 1, ztop - k, "shroomlight")
    W.anker("zone10_salamander_moeder", x0 + 1, 33, -3170, 90, "de salamandermoeder aan de lavagracht onder de kade (gp1)")
    W.anker("zone10_steentje_16", x0 + 1, 33, zl1 + 2, 90, "onder de kade, bij de lavagracht (zweet)")
    W.bord(x0 - 1 + 1, Y, ztop + 2, ["NAAR DE GRACHT", "Warm. Heel warm.", "Niet aaien:", "salamanders"], hout="spruce", rot=8)


# ------------------------------------------------------------------ the outworks (hq07)
def buitenwerken(W, inhal):
    # the big Persleiding: from the north wall over the floor and the moat into the fortress (centre y 89, radius 4)
    px = 5381
    W.buis([(px + .5, 89.5, -3282.0), (px + .5, 89.5, VZ0 + 2.0)], 4.2, A.Mix(("gray_concrete", 50), ("polished_andesite", 30), ("iron_block", 20), seed=70))
    for z in range(-3268, VZ0, 6):
        W.vul(px - 4, 89 - 1, z, px + 4, 89 + 1, z, None) if False else None
        W.buis([(px + .5, 89.5, z + .2), (px + .5, 89.5, z + .8)], 4.6, "iron_block")
    for z in range(-3256, GZ0 - 2, 12):
        W.vul(px - 1, Y, z, px + 1, 85, z, "polished_andesite")
    # the deck on the pipe (stand 95): z -3239 .. the fortress wall, 3 wide, railings
    for z in range(-3239, VZ0 - 3):
        W.vul(px - 1, GANG, z, px + 1, GANG, z, "spruce_planks")
        W.vul(px - 1, GANG + 1, z, px + 1, GANG + 3, z, None)
        if -3235 <= z < VZ0 - 5:
            W.zet(px - 2, GANG + 1, z, "spruce_fence")
            W.zet(px + 2, GANG + 1, z, "spruce_fence")
            W.zet(px - 2, GANG, z, "spruce_planks")
            W.zet(px + 2, GANG, z, "spruce_planks")
    # the scaffold stair up from the floor (west of the pipe), climbing south, and the landing to the deck
    sx = 5370
    ex, ey, ez = bocht_trap(W, sx + 2, -3257, Y, "south", GANG + 1 - Y, 3, "spruce", leuning="spruce_fence")
    for z in range(ez, -3235):
        W.vul(sx, GANG, z, px + 2, GANG, z, "spruce_planks")
        W.vul(sx, GANG + 1, z, px + 2, GANG + 3, z, None)
    for x in range(sx - 1, px - 1):
        W.zet(x, GANG + 1, -3235, "spruce_fence")
    for x in range(sx + 3, px + 3):
        W.zet(x, GANG + 1, ez - 1, "spruce_fence")
    W.zet(px + 2, GANG + 1, ez, "spruce_fence")
    for z in range(ez, -3235):
        W.zet(sx - 1, GANG + 1, z, "spruce_fence")
    for z in range(-3253, ez, 4):
        for x in (sx, sx + 2):
            top = Y + (z + 3257) - 2
            if top >= Y:
                W.vul(x, Y, z, x, top, z, "spruce_fence")
    W.bord(sx + 1, Y, -3260, ["SLUIPEN", "VERBODEN", "Op last van", "de Maarschalk."], hout="spruce", rot=0)
    W.anker("zone10_sluip_start", sx + 1, Y, -3259, 0, "begin van de sluiproute (buitenwerken)")
    # galleries on the fortress wall (deck 94): north face, then the east face down to the side door
    gz0, gz1 = VZ0 - 4, VZ0 - 2
    for x in range(px - 2, VX1 + 5):
        W.vul(x, GANG, gz0, x, GANG, gz1, "spruce_planks")
        W.vul(x, GANG + 1, gz0, x, GANG + 3, gz1, None)
        if not (px - 1 <= x <= px + 1):
            W.zet(x, GANG + 1, gz0 - 1, "spruce_fence")
        W.zet(x, GANG - 1, gz1, trap("stone_brick", "south", "top"))
    gx0, gx1 = VX1 + 2, VX1 + 4
    deurz = -3154
    for z in range(gz0, deurz + 3):
        W.vul(gx0, GANG, z, gx1, GANG, z, "spruce_planks")
        W.vul(gx0, GANG + 1, z, gx1, GANG + 3, z, None)
        W.zet(gx1 + 1, GANG + 1, z, "spruce_fence")
        W.zet(gx0, GANG - 1, z, trap("stone_brick", "west", "top"))
    for x in range(gx0, gx1 + 2):
        W.zet(x, GANG + 1, deurz + 3, "spruce_fence")
    # watch lamps (the client turns their beams) and shadow niches in the wall
    lampen = [(px + 2, -3237), (5400, gz0 - 1), (gx1 + 1, gz0 - 1), (gx1 + 1, -3176)]
    for i, (x, z) in enumerate(lampen, 1):
        W.vul(x, GANG + 1, z, x, GANG + 2, z, "andesite_wall")
        W.zet(x, GANG + 3, z, "sea_lantern")
        W.zet(x, GANG + 4, z, "iron_trapdoor[facing=north,half=bottom,open=false,powered=false,waterlogged=false]")
        W.anker(f"zone10_wachtlamp_{i}", x, GANG + 3, z, 0, "draaiende wachtlamp (lichtbundel, client)")
    for x in (5395, 5405):
        W.vul(x, GANG + 1, VZ0, x + 2, GANG + 3, VZ0 + 1, None)
        W.vul(x, GANG, VZ0, x + 2, GANG, VZ0 + 1, "spruce_planks")
    for z in (-3188, -3168):
        W.vul(VX1 - 1, GANG + 1, z, VX1, GANG + 3, z + 2, None)
        W.vul(VX1 - 1, GANG, z, VX1, GANG, z + 2, "spruce_planks")
    # the side door into the Meterzaal
    W.vul(MZ["x1"] + 1, GANG + 1, deurz - 1, VX1 + 1, GANG + 4, deurz + 1, None)
    W.vul(MZ["x1"] + 1, GANG, deurz - 1, VX1 + 1, GANG, deurz + 1, "polished_andesite")
    W.anker("zone10_sluip", VX1 - 2, GANG + 1, deurz, 90, "einde van de sluiproute: de zijdeur van De Meterzaal")
    # side path A: up the east face to the roof (the reserve thimble)
    rx = gx1 + 2
    W.vul(gx1 + 1, GANG, gz0, rx + 1, GANG, gz0, "spruce_planks")
    W.vul(gx1 + 1, GANG + 1, gz0, rx + 1, GANG + 3, gz0, None)
    for x in range(gx1 + 1, rx + 3):
        W.zet(x, GANG + 1, gz0 - 1, "spruce_fence")
    W.zet(rx + 2, GANG + 1, gz0, "spruce_fence")
    ex, ey, ez = bocht_trap(W, rx + 1, gz0 + 1, GANG + 1, "south", DAK - GANG, 2, "spruce", leuning="spruce_fence")
    for z in range(ez, ez + 3):
        W.vul(VX1 - 1, DAK, z, rx + 1, DAK, z, "spruce_planks")
        W.vul(VX1 - 1, DAK + 1, z, rx + 1, DAK + 3, z, None)
    W.vul(rx + 2, DAK + 1, ez, rx + 2, DAK + 1, ez + 2, "spruce_fence")
    W.vul(VX1 + 1, DAK + 1, ez + 3, rx + 2, DAK + 1, ez + 3, "spruce_fence")
    vingerhoed(W, 5402, -3188)
    # side path B: a plank bridge east over the moat to the bastion of Het Duimtuintje
    duimtuintje(W, gx1)
    # cranes on the outer floor, crates
    kraan(W, 5336, -3238, 1)
    kraan(W, 5452, -3110, -1)
    for (x, z, s) in ((5300, -3226, 1), (5346, -3252, 2), (5440, -3226, 3), (5452, -3150, 4), (5446, -3086, 5), (5340, -3058, 6)):
        if inhal(x, z) and inhal(x + 4, z + 2):
            stapel(W, x, z, Y, 4, 10 + s)


def kraan(W, x, z, kant_):
    """a lattice crane: tower of iron bars and andesite posts, a jib over the moat with a hanging crate."""
    for dx in (0, 3):
        for dz in (0, 3):
            W.vul(x + dx, Y, z + dz, x + dx, Y + 30, z + dz, "polished_andesite")
    for y in range(Y, Y + 31, 3):
        W.vul(x, y, z, x + 3, y, z + 3, "polished_andesite")
        W.vul(x + 1, y, z + 1, x + 2, y, z + 2, None)
    for y in range(Y + 1, Y + 30):
        if y % 3:
            for (a, b) in ((1, 0), (2, 0), (1, 3), (2, 3), (0, 1), (0, 2), (3, 1), (3, 2)):
                W.zet(x + a, y, z + b, "iron_bars")
    W.vul(x - 1, Y + 31, z - 1, x + 4, Y + 33, z + 4, "polished_andesite")
    L = 24
    for k in range(L):
        xx = x + 2 + kant_ * k if kant_ > 0 else x + 1 + kant_ * k
        W.zet(xx, Y + 33, z + 1, "polished_andesite")
        W.zet(xx, Y + 33, z + 2, "polished_andesite")
        if k % 2:
            W.zet(xx, Y + 34, z + 1, "iron_bars")
            W.zet(xx, Y + 34, z + 2, "iron_bars")
    W.vul(x - kant_ * 6 + 1, Y + 31, z, x - kant_ * 6 + 2, Y + 32, z + 3, "iron_block")      # counterweight
    hx = x + 2 + kant_ * (L - 3) if kant_ > 0 else x + 1 + kant_ * (L - 3)
    for y in range(Y + 22, Y + 33):
        W.zet(hx, y, z + 1, "iron_chain[axis=y,waterlogged=false]")
    W.vul(hx - 1, Y + 19, z, hx + 1, Y + 21, z + 2, "barrel[facing=up,open=false]")


def vingerhoed(W, x, z):
    """the reserve thimble on the roof (treasure inside): lying, open to the west, dimpled."""
    cy = DAK + 4.5
    W.vorm(x - 1, DAK + 1, z - 5, x + 9, DAK + 9, z + 5,
           lambda X, Y_, Z: ((Y_ - cy) ** 2 + (Z - z - .5) ** 2 <= 4.6 ** 2) & (X > x) & (X < x + 8.5 + np.sqrt(np.maximum(0, 4.6 ** 2 - (Y_ - cy) ** 2 - (Z - z - .5) ** 2)) * .4),
           A.Mix(("iron_block", 70), ("polished_andesite", 20), ("polished_blackstone", 10), seed=71, vlek=.0))
    W.vorm(x - 1, DAK + 1, z - 4, x + 8, DAK + 8, z + 4,
           lambda X, Y_, Z: ((Y_ - cy) ** 2 + (Z - z - .5) ** 2 <= 3.5 ** 2) & (X < x + 7) & (Y_ > DAK + 1), None)
    W.vul(x + 1, DAK, z - 2, x + 6, DAK, z + 2, "polished_andesite")
    W.anker("zone10_schat_vingerhoed", x + 5, DAK + 1, z, 270, "in de reservevingerhoed op het dak (schat)")


def duimtuintje(W, gx1):
    bx0, bx1, bz0, bz1 = 5431, 5444, -3201, -3187
    bastion = A.Mix(("andesite", 40), ("polished_andesite", 25), ("tuff", 20), ("cobbled_deepslate", 15), seed=72)
    W.vul(bx0, LAVA0 - 1, bz0, bx1, GANG - 1, bz1, bastion)
    W.vul(bx0, GANG, bz0, bx1, GANG, bz1, "polished_andesite")
    W.vul(bx0, GANG + 1, bz0, bx1, GANG + 4, bz1, bastion)
    W.vul(bx0 + 1, GANG + 1, bz0 + 1, bx1 - 1, GANG + 5, bz1 - 1, None)
    for x in range(bx0, bx1 + 1, 2):
        W.zet(x, GANG + 5, bz0, "andesite_wall")
        W.zet(x, GANG + 5, bz1, "andesite_wall")
    # the floor over the moat part: iron grates (you see the lava glow far below)
    for (za, zb) in ((bz0 + 2, bz0 + 4), (bz1 - 4, bz1 - 2)):
        W.vul(bx0 + 1, GANG, za, GX1, GANG, zb, "iron_bars")
        W.vul(bx0 + 1, LAVA1 + 1, za, GX1, GANG - 1, zb, None)
        W.vul(bx0 + 1, LAVA0, za, GX1, LAVA1, zb, "lava[level=0]")
    # the low door (2 high) with a thumbprint relief instead of a handle, and the plank bridge to it
    dz0 = -3194
    W.vul(bx0, GANG + 1, dz0, bx0, GANG + 2, dz0 + 1, None)
    W.vorm(bx0, GANG + 3, dz0 - 1, bx0, GANG + 4, dz0 + 2, lambda X, Y_, Z: np.ones(np.shape(X), bool), "chiseled_stone_bricks")
    for x in range(gx1 + 1, bx0):
        W.vul(x, GANG, dz0, x, GANG, dz0 + 1, "spruce_planks")
        W.vul(x, GANG + 1, dz0, x, GANG + 3, dz0 + 1, None)
    W.vul(gx1 + 1, GANG + 1, dz0, gx1 + 1, GANG + 1, dz0 + 1, None)
    for x in range(gx1 + 1, bx0):
        W.zet(x, GANG + 1, dz0 - 1, "spruce_fence")
        W.zet(x, GANG + 1, dz0 + 2, "spruce_fence")
    # inside: beds of lava flowers (own block; falls back to crimson roots), the huge sat-flat stone, warm light
    bloem = "guhs:vr_zone10_hal6_lavabloem"
    for (x, z) in ((5441, -3199), (5442, -3199), (5443, -3199), (5443, -3198), (5443, -3197), (5441, -3189), (5442, -3189), (5443, -3189),
                   (5443, -3190), (5439, -3199), (5438, -3199)):
        W.zet(x, GANG, z, "magma_block" if False else "basalt[axis=y]")
        W.zet(x, GANG + 1, z, bloem)
    W.vul(5437, GANG + 1, -3195, 5440, GANG + 1, -3192, "smooth_stone_slab[type=bottom,waterlogged=false]")
    W.zet(bx1, GANG + 2, -3194, "shroomlight")
    W.zet(bx1, GANG + 2, -3191, "shroomlight")
    W.zet(bx0 + 1, GANG + 4, bz0 + 1, LICHT_ZACHT)
    W.bord(bx1 - 1, GANG + 2, -3192, ["NIET.", "AANKOMEN.", "", ""], hout="crimson", muur="west")
    W.anker("zone10_duimtuintje", 5438, GANG + 1, -3196, 90, "Het Duimtuintje (geheim)")
    W.anker("zone10_steentje_17", 5436, GANG + 1, -3191, 90, "een grote duimafdruk in het Duimtuintje")


# ------------------------------------------------------------------ De Meterzaal
WIJZERS = [  # (name lines, needle angle in degrees: -135 = zero, 0 = up, 135 = max; > 45 = red), rows from the bottom
    (["HET BOEK"], 100), (["RIDDERRIJK", "(natte verf)"], -135), (["DE BERG"], 112),
    (["ZIJDELAND"], 120), (["VADSWATT"], 96), (["HOOGVADS"], 128),
    (["LAMPIONKUST"], 88), (["SCHEMERWORTEL"], 116), (["KNUFFEL-", "ZWAMMEN"], 124),
]


def meterzaal(W):
    x0, x1, z0, z1, y, top = MZ["x0"], MZ["x1"], MZ["z0"], MZ["z1"], MZ["y"], MZ["top"]
    W.vul(x0, y, z0, x1, top, z1, None)
    W.vul(x0, y - 1, z0, x1, y - 1, z1, A.Mix(("polished_andesite", 60), ("polished_deepslate", 25), ("iron_block", 15), seed=73))
    for x in range(x0, x1 + 1, 4):
        W.vul(x, y - 1, z0, x, y - 1, z1, "polished_deepslate")
    # cold light: lamps behind glass high on the walls, a ring of light blocks for the floor
    for yy in (106, 120):
        for z in range(z0 + 2, z1, 6):
            lamp_achter_glas(W, x1 + 1, yy, z, "west")
        for x in range(x0 + 3, x1, 6):
            lamp_achter_glas(W, x, yy, z0 - 1, "south")
            lamp_achter_glas(W, x, yy, z1 + 1, "north")
    lichtraster(W, x0 + 2, z0 + 2, x1 - 1, z1 - 1, y, stap=6, lvl=15, hoog=2)
    # De Grote Meter on the west wall (x0 - 1), 3 columns x 4 rows, facing east
    wx = x0 - 1
    W.vul(wx, y, z0, wx, top, z1, A.Mix(("polished_andesite", 70), ("smooth_stone", 30), seed=74))
    cols = [z0 + 4, (z0 + z1) // 2, z1 - 4]
    rows = [100, 108, 116]
    for i, (naam, hoek) in enumerate(WIJZERS):
        cz, cy = cols[i % 3], rows[i // 3]
        wijzer(W, wx, cy, cz, hoek)
        if i < 3:
            W.bord(wx + 1, cy - 4, cz, ([n for n in naam] + ["", "", ""])[:4], hout="dark_oak", muur="east")
        else:
            W.bord(wx + 1, cy - 4, cz + 4 if cz < z1 - 4 else cz - 4, ([n for n in naam] + ["", "", ""])[:4], hout="dark_oak", muur="east")
    W.anker("zone10_meter", x0 + 3, y, (z0 + z1) // 2, 90, "voor De Grote Meter")
    # the scratches: 41, in groups of five, on the north wall next to the meter; KLOPT. NIET. under them
    kz = z0 - 1
    n = 0
    for rij, yy in enumerate((98, 102)):
        x = x0 + 1
        while n < 41 and x < x1 - 1:
            for k in range(5):
                if n >= 41:
                    break
                W.vul(x, yy, kz, x, yy + 2, kz, "polished_blackstone")
                x += 1
                n += 1
            x += 1
            if rij == 0 and n >= 20:
                break
    W.bord(x0 + 4, y + 2, kz + 1, ["KLOPT.", "NIET.", "", ""], hout="dark_oak", muur="south")
    # Kwark's desk (very small), the waste bin with the dictation, a stool
    dx_, dz_ = x0 + 5, z1 - 6
    W.vul(dx_, y, dz_, dx_ + 2, y, dz_, "polished_andesite_slab[type=top,waterlogged=false]")
    W.zet(dx_, y, dz_ - 1, trap("spruce", "south"))
    W.zet(dx_ + 3, y, dz_, "lectern[facing=west,has_book=false,powered=false]")
    W.zet(dx_ - 1, y, dz_ + 2, "cauldron")
    W.anker("zone10_dictaat", dx_ - 1, y, dz_ + 1, 90, "de prullenbak van Klerk Kwark (dictaat)")
    W.anker("zone10_brief_kladje", dx_ + 1, y, dz_ - 2, 180, "brief kladje bij het bureau")
    W.bord(dx_ + 1, y + 1, dz_ + 1, ["KLERK KWARK", "Post. Dictaat.", "Niet storen.", "(punt)"], hout="dark_oak", muur="north") if False else None
    # the door made for Drukduim (south wall, closed: iron), 5 wide, 9 high
    for x in range(x1 - 8, x1 - 3):
        W.vul(x, y, z1 + 1, x, y + 8, z1 + 1, IJZER if (x - x1) % 2 else "polished_blackstone")
    W.vul(x1 - 9, y, z1 + 1, x1 - 9, y + 9, z1 + 1, BASALT)
    W.vul(x1 - 3, y, z1 + 1, x1 - 3, y + 9, z1 + 1, BASALT)
    W.vul(x1 - 9, y + 9, z1 + 1, x1 - 3, y + 9, z1 + 1, "polished_deepslate")
    # the mouth of the buizenpost (south wall, west part) and the tube through the fortress, over the moat to the quay
    mx, my = x0 + 3, y + 2
    buis = [(mx + .5, my + .5, z1 + 4.5), (mx + .5, my + .5, -3112.5), (VX0 - 1.0, 99.5, -3112.5), (GX0 - 4.0, 86.5, -3112.5), (5316.5, 80.5, -3112.5)]
    W.buis(buis, 2.4, "light_gray_stained_glass")
    W.buis(buis, 1.3, None)
    W.vul(mx - 1, y, z1 + 1, mx + 1, y + 3, z1 + 3, None)
    W.vul(mx - 1, y - 1, z1 + 1, mx + 1, y - 1, z1 + 3, "polished_andesite")
    W.vul(mx - 2, y + 4, z1 + 1, mx + 2, y + 4, z1 + 1, "polished_basalt[axis=x]")
    W.vul(mx - 2, y - 1, z1 - 1, mx + 2, y - 1, z1 - 1, "polished_basalt[axis=x]")
    W.vul(5320, Y, -3113, 5320, 82, -3112, "polished_andesite")
    W.vul(5313, Y, -3114, 5316, Y + 3, -3111, None)
    W.anker("zone10_buizenpost", mx, y, z1 - 1, 0, "de grote buis van de buizenpost (in De Meterzaal)")
    W.anker("zone10_meterzaal", (x0 + x1) // 2, y, (z0 + z1) // 2, 270, "De Meterzaal")


def wijzer(W, wx, cy, cz, hoek):
    """one dial (radius 3) in the wall plane x = wx, read from the east (right = north = -z): iron rim, white face, a red band at the
    top end of the scale, a black zero mark, a black needle."""
    for dy in range(-3, 4):
        for dz in range(-3, 4):
            r = math.hypot(dy, dz)
            if r > 3.45:
                continue
            ang = math.degrees(math.atan2(-dz, dy))      # 0 = up, + = toward the reader's right (north)
            if r > 2.55:
                b = "iron_block"
            elif r >= 1.6 and 45 <= ang <= 140:
                b = "red_concrete"
            else:
                b = "white_concrete"
            W.zet(wx, cy + dy, cz + dz, b)
    W.zet(wx, cy - 2, cz + 2, "gray_concrete")             # the zero mark (lower left)
    a = math.radians(hoek)
    for t in (0.0, .9, 1.7, 2.4):
        W.zet(wx, cy + round(t * math.cos(a)), cz - round(t * math.sin(a)), "black_concrete")
    W.zet(wx, cy, cz, "polished_blackstone")


# ------------------------------------------------------------------ the road and the light
def weg(W, inhal):
    """the road from the quay round the south of the moat to gallery 6-7 (7 wide, kerbs flush), and the floor light."""
    pts = [(5300, -3086), (5326, -3070), (5440, -3070), (5462, -3058)]
    for (ax, az), (bx, bz) in zip(pts[:-1], pts[1:]):
        L = int(math.hypot(bx - ax, bz - az)) + 1
        for i in range(L + 1):
            t = i / L
            x, z = ax + (bx - ax) * t, az + (bz - az) * t
            for dx in range(-3, 4):
                for dz in range(-3, 4):
                    if dx * dx + dz * dz <= 11:
                        X, Z = int(round(x + dx)), int(round(z + dz))
                        if inhal(X, Z) and W.leeg(X, Y, Z) and W.get(X, Y - 1, Z) != "minecraft:air" and not (GX0 - 1 <= X <= GX1 + 1 and GZ0 - 1 <= Z <= GZ1 + 1):
                            W.zet(X, Y - 1, Z, "stone_bricks" if dx * dx + dz * dz > 6 else KADE)


def licht(W, inhal):
    """route light (block light >= 7 on every walking route, BOUWPLAN10 4.2): the quay and the south road full, the outer floors of
    the outworks a little sparser (shadows to sneak in), the decks along their middle; the niches stay dark."""
    def kade_weg(x, z):
        return inhal(x, z) and not (GX0 - 1 <= x <= GX1 + 1 and GZ0 - 1 <= z <= GZ1 + 1) and (x < GX0 or z > GZ1)

    def buiten(x, z):
        return inhal(x, z) and not (GX0 - 1 <= x <= GX1 + 1 and GZ0 - 1 <= z <= GZ1 + 1) and not (x < GX0 or z > GZ1)
    lichtraster(W, 5280, -3272, 5480, -3010, Y, stap=7, lvl=15, test=kade_weg)
    lichtraster(W, 5280, -3272, 5480, -3010, Y, stap=9, lvl=14, test=buiten)
    for x in range(5378, VX1 + 5, 6):
        if not (5394 <= x <= 5398 or 5404 <= x <= 5408):
            W.zet(x, GANG + 2, VZ0 - 3, "light[level=15,waterlogged=false]")
    for z in range(VZ0 - 4, -3150, 6):
        if not (-3189 <= z <= -3185 or -3169 <= z <= -3165):
            W.zet(VX1 + 3, GANG + 2, z, "light[level=15,waterlogged=false]")
    for z in range(-3239, VZ0 - 3, 6):
        W.zet(5381, GANG + 2, z, "light[level=15,waterlogged=false]")
    for z in range(-3256, -3238, 4):
        W.zet(5371, Y + (z + 3257) + 2, z, "light[level=15,waterlogged=false]")
    for z in range(-3203, -3172, 5):
        W.zet(VX1 + 6, GANG + 2 + (z + 3204) + 1, z, "light[level=15,waterlogged=false]")
    W.zet(5440, GANG + 2, -3193, "light[level=13,waterlogged=false]")
    lichtraster(W, VX0 + 2, VZ0 + 2, VX1 - 2, VZ1 - 2, DAK + 1, stap=7, lvl=15)        # the roof (side path A, the thimble)
    W.anker("zone10_pers", 5380, Y, -3066, 180, "De Grote Pers (de weg ten zuiden van de gracht)")


def leiding_hal5(W):
    """the grey Persleiding of drill tower 3 (hall 5 slice: it runs along gallery 5-6 and ends at (5301.4, 91, -3186.8)): on over the
    quay and the moat into the west wall of the fortress; same pipe (radius 1.6, light grey concrete + polished andesite), iron rings
    every 9, legs of polished blackstone down to the quay."""
    s0 = (5292.6, 89.8, -3190.7)                           # hal5's real end (its pipe stops at about (5293, 90, -3191))
    p, q = (5301.4, 91.0, -3186.8), (VX0 + 2.5, 91.0, -3186.8)
    W.buis([s0, p, q], 1.6, A.Mix(("light_gray_concrete", 3), ("polished_andesite", 2), seed=18))
    L = q[0] - p[0]
    for t in np.arange(4, L, 9):
        x = p[0] + t
        W.buis([(x, 91.0, p[2]), (x + .9, 91.0, p[2])], 2.1, IJZER)
        if x < GX0 - 2:
            for y in range(Y, 89):
                W.zet(x, y, p[2], "polished_blackstone")


def bouw(W, inhal):
    gracht(W)
    vesting(W)
    persen(W)
    kade(W, inhal)
    onder_de_kade(W)
    meterzaal(W)
    buitenwerken(W, inhal)
    leiding_hal5(W)
    weg(W, inhal)
    licht(W, inhal)
