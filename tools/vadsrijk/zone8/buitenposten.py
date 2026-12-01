"""Zone 8: the eight outposts (two per order; VERHAAL 9, buitenposten.png). Interface: see veld.py.
Y = walk height per post; the world slice may change it before grond()/bouw()/ankers() (all three read it)."""
import math

import numpy as np

import veld as V
from veld import F, B, Mix, hash3, trap, plaat, stam, luik, lantaarn, BLAD, PI, TON, vlag, wentel, tafel, glad

PLEK = {"honing": (4965, -262), "wacht": (5046, -62), "thee": (5366, -676), "boten": (5752, -668), "boomhut": (4770, -402),
        "kapel": (4896, -676), "tol": (5474, -336), "schild": (5606, -462)}
Y = {"honing": 76, "wacht": 89, "thee": 64, "boten": 64, "boomhut": 74, "kapel": 72, "tol": 67, "schild": 70}
RUIMTE = {"honing": 21, "wacht": 15, "thee": 13, "boten": 13, "boomhut": 15, "kapel": 17, "tol": 11, "schild": 10}
# little paths to the nearest road of the world slice (walk heights = the land's own, half steps come from the fill)
LINK = {"honing": [(4965, -246), (4963, -236), (4961, -228)], "thee": [(5344, -676), (5326, -686), (5306, -708)], "boomhut": [(4779, -394), (4793, -398)],
        "tol": [(5474, -329), (5471, -324)], "schild": [(5606, -455), (5616, -456)], "wacht": [(5047, -56), (5046, -50)]}
TOLWEG = ((5455.0, -334.0), (5490.0, -312.0))          # the road piece the toll bar stands on (brug_das)

# order materials (from hert.py, zwaan.py, beer.py, das.py of the renders)
GL = Mix((BLAD("oak"), 46), (BLAD("birch"), 18), (BLAD("jungle"), 16), (BLAD("flowering_azalea"), 4), (BLAD("azalea"), 8), (BLAD("dark_oak"), 8), seed=2, vlek=8)
KOPER = Mix(("oxidized_cut_copper", 50), ("weathered_cut_copper", 26), ("oxidized_copper", 16), ("exposed_cut_copper", 5), seed=4, vlek=5)
DAKH = Mix(("dark_oak_planks", 5), ("dark_oak_wood[axis=y]", 2), ("moss_block", 1.2), ("spruce_planks", 1), seed=5)
STAM = Mix(("spruce_wood[axis=y]", 34), ("oak_wood[axis=y]", 34), ("dark_oak_wood[axis=y]", 8), ("moss_block", 14), ("jungle_wood[axis=y]", 12), seed=3, vlek=4)
PLANK = Mix(("spruce_planks", 60), ("stripped_spruce_log[axis=y]", 16), ("oak_planks", 16), ("dark_oak_planks", 6), seed=3)
DAKB = Mix(("guhs:dakpan_hemelsblauw", 62), ("guhs:pastelbaksteen_korenbloem", 38), seed=5, vlek=5)
RANDZ = Mix(("smooth_quartz", 50), ("quartz_bricks", 30), ("chiseled_quartz_block", 10), seed=2)
RANDB = Mix(("cut_sandstone", 45), ("smooth_sandstone", 40), ("sandstone", 15), seed=2)
DAKR = Mix(("guhs:dakpan_kersrood", 70), ("red_nether_bricks", 12), ("bricks", 18), seed=6)
DASW, DASZ, LIJST = "white_concrete", "black_concrete", "smooth_quartz"


# ------------------------------------------------------------------------------------------------ parts of the Deer
def plateau(W, x, z, y, r, rail=True, steun=True, lamp=6, gat=None):
    """Round wooden deck; y = walk height; gat = (r0, r1) of a stair that comes through (no rail is lost: the stair clears its own)."""
    W.omw(x, z, y - 1, [r], Mix(("spruce_planks", 4), ("dark_oak_planks", 1), seed=3))
    W.omw(x, z, y - 2, [r - .6], stam("dark_oak_log", "x"), hol=1.4)
    if steun:
        n = max(6, int(r * 1.2))
        for k in range(n):
            a = k / n * 2 * PI
            W.balk((x + math.cos(a) * (r - .6), y - 2, z + math.sin(a) * (r - .6)), (x + math.cos(a) * r * .35, y - 2 - r * .75, z + math.sin(a) * r * .35), .5, (72, 50, 30))
    if rail:
        W.omw(x, z, y, [r], "dark_oak_fence", hol=1.2)
        for k in range(lamp):
            a = k / lamp * 2 * PI + .3
            W.zet(x + math.cos(a) * (r - .6), y, z + math.sin(a) * (r - .6), "dark_oak_fence")
            W.zet(x + math.cos(a) * (r - .6), y + 1, z + math.sin(a) * (r - .6), lantaarn())
    return y


def hut(W, x, z, y, r, h=4, dak=None, deur=0.0, inhoud=True):
    W.omw(x, z, y, [r] * h, PLANK, hol=1.1)
    W.omw(x, z, y, [r - 1.1] * h, None)
    n = max(6, int(r * 2))
    for k in range(n):
        a = k / n * 2 * PI
        W.vul(x + math.cos(a) * (r - .3), y, z + math.sin(a) * (r - .3), x + math.cos(a) * (r - .3), y + h - 1, z + math.sin(a) * (r - .3), "dark_oak_log[axis=y]")
    F.ramen(W, x, z, r, y + 1, 2, max(4, n // 2), .35, "orange_stained_glass")
    dh = int(r * 1.5)
    W.omw(x, z, y + h, F.dakprof(r + 1.5, dh, 1.2), dak or KOPER, hol=1.6)
    W.omw(x, z, y + h, [r + 1.6], "dark_oak_planks", hol=1.2)
    F.poort(W, x + math.cos(deur) * r, z + math.sin(deur) * r, y, math.degrees(deur), 1.6, 3, 3)
    W.zet(x, y + h + dh, z, "lightning_rod[facing=up,powered=false,waterlogged=false]")
    if inhoud:
        q = r - 1.6
        W.zet(x - math.cos(deur) * q, y, z - math.sin(deur) * q, TON)
        W.zet(x - math.cos(deur + .8) * q, y, z - math.sin(deur + .8) * q, "hay_block[axis=y]")
        W.zet(x - math.cos(deur + .8) * q, y + 1, z - math.sin(deur + .8) * q, "green_carpet")
        W.zet(x, y + h - 1, z, "dark_oak_planks")
        W.zet(x, y + h - 2, z, "lantern[hanging=true,waterlogged=false]") if h > 3 else None


def staaf(W, cx, cz, y, lagen=2, br=6, dp=5, wand=5, spits=10, dak="dark_oak", vol="dark_oak_planks", dak2=("oxidized_cut_copper", "oxidized_cut_copper")):
    yy, bx, bz = y, br, dp
    for l in range(lagen):
        x1, z1, x2, z2 = cx - bx, cz - bz, cx + bx, cz + bz
        h = wand if l == 0 else max(3, wand - 1 - l // 2)
        W.vul(x1, yy, z1, x2, yy + h - 1, z2, PLANK)
        W.vul(x1 + 1, yy, z1 + 1, x2 - 1, yy + h - 1, z2 - 1, None)
        for q in range(x1, x2 + 1, 3):
            for c in (z1, z2):
                W.vul(q, yy, c, q, yy + h - 1, c, "dark_oak_log[axis=y]")
        for q in range(z1, z2 + 1, 3):
            for c in (x1, x2):
                W.vul(c, yy, q, c, yy + h - 1, q, "dark_oak_log[axis=y]")
        for c in (z1, z2):
            W.vul(x1, yy + h - 1, c, x2, yy + h - 1, c, "stripped_dark_oak_log[axis=x]")
        for c in (x1, x2):
            W.vul(c, yy + h - 1, z1, c, yy + h - 1, z2, "stripped_dark_oak_log[axis=z]")
        for q in range(x1 + 1, x2, 3):
            for c in (z1, z2):
                W.vul(q, yy + 1, c, q, yy + max(1, h - 3), c, "orange_stained_glass")
        for q in range(z1 + 1, z2, 3):
            for c in (x1, x2):
                W.vul(c, yy + 1, q, c, yy + max(1, h - 3), q, "orange_stained_glass")
        d_, v_ = (dak, vol) if l % 2 == 0 else dak2
        n = 3 if l < lagen - 1 else 99
        a1, c1, a2, c2, k, yd = x1 - 2, z1 - 2, x2 + 2, z2 + 2, 0, yy + h - 1
        while a1 <= a2 and c1 <= c2 and k < n + 2:
            W.vul(a1, yd + k, c1, a2, yd + k, c1, trap(d_, "south"))
            W.vul(a1, yd + k, c2, a2, yd + k, c2, trap(d_, "north"))
            W.vul(a1, yd + k, c1, a1, yd + k, c2, trap(d_, "east"))
            W.vul(a2, yd + k, c1, a2, yd + k, c2, trap(d_, "west"))
            if a2 - a1 > 1 and c2 - c1 > 1 and k > 0:
                W.vul(a1 + 1, yd + k, c1 + 1, a2 - 1, yd + k, c2 - 1, v_)
            a1, c1, a2, c2, k = a1 + 1, c1 + 1, a2 - 1, c2 - 1, k + 1
        for (a, b, sx, sz) in ((x1 - 2, z1 - 2, -1, -1), (x2 + 2, z1 - 2, 1, -1), (x1 - 2, z2 + 2, -1, 1), (x2 + 2, z2 + 2, 1, 1)):
            W.zet(a, yd + 1, b, "oak_fence")
            W.zet(a, yd + 2, b, "oak_fence")
            W.zet(a + sx, yd + 2, b, "oak_fence")
        yy = yd + k
        if l == lagen - 1:
            break
        bx, bz = max(2, bx - 3), max(2, bz - (2 if bz > 5 else 1))
    W.omw(cx + .5, cz + .5, yy - 1, F.dakprof(2.4, spits, 1.2), KOPER)
    return yy + spits


def snoer(W, p0, p1, zak=2, om=4):
    """Sagging rope with a lantern every few blocks (hanging from the rope)."""
    pts = W.touw(p0, p1, zak=zak)
    n = len(pts)
    for i in range(1, n - 1):
        if i % max(1, om // 3) == 0:
            W.zet(pts[i][0], math.floor(pts[i][1]) - 1, pts[i][2], "lantern[hanging=true,waterlogged=false]", keep=True)


# ================================================================================================ ground
def grond(G):
    for n, (x, z) in PLEK.items():
        if not ((np.abs(G.X - x) < 90) & (np.abs(G.Z - z) < 90)).any():
            continue
        y, r = Y[n], RUIMTE[n]
        G.pad([(a, b, 0) for a, b in LINK[n]], 3 if n in ("honing", "thee") else 2.4, 0, alleen_mat=True) if n in LINK else None
        if n == "thee":
            land = G.X < x + 13
            d = np.hypot(G.X - x + 4, G.Z - z + 5)
            f = 1 - glad(17, 40, d)
            G.h = np.where(land & (d < 40), G.h + (y - G.h) * f, G.h)
            G.vrij |= d < 19
            # water under the eastern half and around the jetty
            e = np.hypot((G.X - x - 30) / 1.5, G.Z - z)
            m = (G.X > x + 10 + 2.5 * V.vnoise(G.X, G.Z, 9, 5)) & (e < 15)
            G.h = np.where(m, np.minimum(G.h, 58.5), G.h)
            G.water = np.where(m, 62, G.water)
            G.pad([(x - 22, z, y), (x - 14, z, y)], 3, 5)
        elif n == "boten":
            m = (G.X < x + 6) & (np.hypot((G.X - x + 14) / 1.35, G.Z - z) < 20)
            G.h = np.where(m, np.minimum(G.h, 57.5), G.h)
            G.water = np.where(m, 62, G.water)
            d = np.hypot(G.X - x - 15, (G.Z - z) / 1.2)
            k = (G.X >= x + 6) & (d < 30)
            G.h = np.where(k, G.h + (y - G.h) * (1 - glad(9, 30, d)), G.h)
            G.vrij |= (d < 13) | m
            G.pad([(x + 12, z, y), (x + 22, z, y)], 3, 5)
        else:
            G.vlak(x, z, r, y, 44 if n != "tol" else 12, ruis=1.0)
            if n == "honing":
                G.pad([(x, z + 4, y), (x, z + 18, y)], 2.2, 3)
            elif n == "kapel":
                G.mat[np.hypot(G.X - x - .5, G.Z - z - .5) < 10.4] = 9
                G.pad([(x + 1, z + 9, y), (x + 1, z + 22, y)], 2.2, 3)
            elif n == "schild":
                G.mat[(np.abs(G.X - x) < 8) & (G.Z > z - 1) & (G.Z < z + 4)] = 8


# ================================================================================================ BEER
def honing(W, x, z, y):
    s = F.STIJL["beer"]
    x1, z1, x2, z2 = x - 9, z - 9, x + 7, z + 3
    W.vul(x1, y - 4, z1, x2, y - 1, z2, "granite")
    W.vul(x1, y, z1, x2, y + 6, z2, s["muur"])
    W.vul(x1 + 1, y, z1 + 1, x2 - 1, y + 6, z2 - 1, None)
    W.vul(x1 + 1, y - 1, z1 + 1, x2 - 1, y - 1, z2 - 1, Mix(("spruce_planks", 4), ("packed_mud", 1), seed=2))
    for q in (z1, z2):
        W.vul(x1, y, q, x2, y, q, "granite")
    for q in (x1, x2):
        W.vul(q, y, z1, q, y, z2, "granite")
    for a in (x1, x1 + 5, x2 - 5, x2):
        for c in (z1, z2):
            W.vul(a, y, c, a, y + 6, c, stam("dark_oak_log"))
    for c in (z1, z2):
        W.vul(x1, y + 6, c, x2, y + 6, c, stam("dark_oak_log", "x"))
    for a in (x1, x2):
        W.vul(a, y + 6, z1, a, y + 6, z2, stam("dark_oak_log", "z"))
    F.zadel(W, x1, z1, x2, z2, y + 7, dict(s, dak="guhs:dakpan_kersrood_trap", dakvol="guhs:dakpan_kersrood"), "x", over=1)
    for a in (x1 + 1, x - 1, x2 - 1):                                   # tie beams
        W.vul(a, y + 6, z1 + 1, a, y + 6, z2 - 1, stam("stripped_dark_oak_log", "z"))
    W.vul(x - 4, y, z2, x + 2, y + 4, z2, None)
    W.vul(x - 4, y - 1, z2, x + 2, y - 1, z2, "spruce_planks")
    W.vul(x - 4, y + 5, z2, x + 2, y + 5, z2, stam("stripped_dark_oak_log", "x"))
    # big open doors with white crosses
    for (a, d) in ((x - 5, -1), (x + 3, 1)):
        W.vul(a, y, z2 + 1, a + d * 3, y + 4, z2 + 1, "spruce_planks")
        for (p, q) in ((0, 0), (1, 1), (1, 2), (2, 3), (3, 4), (0, 4), (1, 3), (2, 2), (2, 1), (3, 0)):
            W.zet(a + d * p, y + q, z2 + 1, "white_wool")
    # honey stock: combs, barrels, jars; a shelf along the back, a tasting table, uncle's door
    W.vul(x - 8, y, z1 + 1, x - 2, y + 1, z1 + 1, Mix((TON, 3), ("honeycomb_block", 3), ("hay_block[axis=x]", 1), seed=2))
    W.vul(x - 8, y + 2, z1 + 1, x - 4, y + 2, z1 + 1, Mix((TON, 2), ("honeycomb_block", 2), seed=5))
    W.vul(x + 1, y, z1 + 1, x + 6, y + 2, z1 + 1, Mix(("honeycomb_block", 3), (TON, 2), ("honey_block", 1), seed=6))
    W.vul(x - 8, y, z1 + 2, x - 8, y, z1 + 6, TON)
    W.vul(x - 8, y + 1, z1 + 2, x - 8, y + 1, z1 + 4, "honeycomb_block")
    W.vul(x + 6, y, z1 + 3, x + 6, y + 1, z1 + 5, "hay_block[axis=z]")
    for k in range(3):
        tafel(W, x - 5 + k, y, z - 2, "spruce_fence", "yellow_carpet")
    W.zet(x - 5, y, z - 1, trap("spruce", "south"))
    W.zet(x - 3, y, z - 3, trap("spruce", "north"))
    # the tasting pot with the giant spoon (kleinigheid)
    W.omw(x + 3.5, z - 2.5, y, [1.7, 1.7], "orange_terracotta", hol=1.0)
    W.vul(x + 3, y + 1, z - 3, x + 3, y + 1, z - 3, "honey_block")
    W.omw(x + 3.5, z - 2.5, y + 1, [.9], "honey_block")
    W.vul(x + 3, y + 2, z - 3, x + 3, y + 5, z - 3, "stripped_birch_log[axis=y]")
    W.zet(x - 1, y + 5, z - 3, "lantern[hanging=true,waterlogged=false]")
    W.zet(x1 + 1, y + 5, z - 3, "lantern[hanging=true,waterlogged=false]")
    W.zet(x2 - 1, y + 5, z - 3, "lantern[hanging=true,waterlogged=false]")
    for a in (x - 7, x + 5):
        W.vul(a, y + 2, z2, a, y + 3, z2, s["raam"])
        W.vul(a, y + 2, z1, a, y + 3, z1, s["raam"]) if a < x else None
    W.bord(x - 1, y + 6, z2 + 1, ["", "De Honingschuur", "(niet aan de", "deur zitten)"], muur="south")
    # the honey pot silo
    px, pz = x + 13.5, z - 2.5
    KLEI = Mix(("orange_terracotta", 4), ("terracotta", 2), ("guhs:pleister_mokka", 1), seed=1)
    W.omw(px, pz, y - 3, [4.6] * 3, "granite")
    W.omw(px, pz, y, [4.2, 4.9, 5.3, 5.5, 5.5, 5.5, 5.4, 5.2, 4.9, 4.5, 4.2], KLEI)
    W.omw(px, pz, y + 11, [5.0, 5.0], RANDB)
    W.omw(px, pz, y + 12, [4.0], "honey_block")
    W.omw(px, pz, y + 13, [3.2, 2.0], Mix(("honeycomb_block", 2), ("shroomlight", 1), seed=3))
    for k in range(11):
        a = k / 11 * 2 * PI
        n = (2, 5, 3, 1, 4, 2, 6, 3, 1, 4, 2)[k]
        W.vul(px + 5.2 * math.cos(a), y + 11 - n, pz + 5.2 * math.sin(a), px + 5.2 * math.cos(a), y + 11, pz + 5.2 * math.sin(a), "honeycomb_block")
    F.vaandel_toren(W, px, pz, 5.5, y + 9, 90, 3, 6, "beer")
    W.balk((px, y + 13, pz), (px + 3.5, y + 20, pz - 1), .5, (150, 106, 60))
    W.bol(px + 4, y + 21, pz - 1, 1.5, "stripped_birch_wood[axis=y]", ry=1.2)
    # hives and flowers on the west side
    for k in range(5):
        hz = z - 7 + k * 3
        W.zet(x - 14, y, hz, "spruce_fence")
        W.zet(x - 14, y + 1, hz, "beehive[facing=west,honey_level=5]")
        W.zet(x - 14, y + 2, hz, plaat("spruce"))
    for k in range(44):
        a, c = x - 19 + int(hash3(k, 1, 0, 3) * 9), z - 9 + int(hash3(k, 2, 0, 3) * 18)
        if abs(a - x + 14) > 1 and W.leeg(a, y, c) and "grass_block" in W.get(a, y - 1, c):
            W.zet(a, y, c, ("allium", "cornflower", "dandelion", "oxeye_daisy")[k % 4])
    # the honey cart
    cx, cz = x - 8, z + 9
    W.vul(cx, y, cz, cx + 3, y, cz + 2, plaat("spruce", "top"))
    W.vul(cx, y + 1, cz, cx + 3, y + 1, cz + 2, "honeycomb_block")
    W.vul(cx + 1, y + 2, cz + 1, cx + 2, y + 2, cz + 1, "honeycomb_block")
    for a in (cx, cx + 3):
        for c, f in ((cz - 1, "north"), (cz + 3, "south")):
            W.zet(a, y, c, luik("dark_oak", f))
    W.vul(cx + 4, y, cz, cx + 5, y, cz, "spruce_fence")
    W.vul(cx + 4, y, cz + 2, cx + 5, y, cz + 2, "spruce_fence")
    for (a, c) in ((x + 6, z + 5), (x + 7, z + 5), (x + 7, z + 6)):
        W.zet(a, y, c, TON)
    W.zet(x + 7, y + 1, z + 5, "honeycomb_block")


def wacht(W, x, z, y):
    W.omw(x, z, y - 5, [9.0, 8.8, 8.6, 8.4], F.ROTS_BAND)
    W.omw(x, z, y - 1, [8.4], Mix(("granite", 2), ("cobblestone", 2), ("bricks", 1), seed=3))
    top, rr = F.toren(W, x, z, y, 19, 4.6, F.RODE_STEEN, RANDB, kop=1.6, kop_h=4, buik=.5, glas="brown_stained_glass", raam_n=5, band=RANDB)
    LI = Mix(("terracotta", 1), ("guhs:pastelbaksteen_perzik", 4), seed=2)
    BR = Mix(("bricks", 4), ("brown_terracotta", 2), seed=3)
    W.omw(x, z, top, F.dakprof(rr + .6, 6, .75), DAKR, hol=1.8)
    for q in (-1, 1):
        W.bol(x + q * 5.4, top + 1.6, z, 2.5, BR, rz=1.5)
        W.bol(x + q * 5.4, top + 1.6, z + .9, 1.4, LI, rz=1.0)
    W.bol(x, top - 4.0, z + rr - .2, 2.2, LI, ry=1.5, rz=1.6)
    W.bol(x, top - 3.4, z + rr + 1.2, .8, "black_concrete", ry=.6)
    for q in (-1, 1):
        ex = x + (3 if q > 0 else -4)
        for k in range(2):
            W.vul(ex, top - 2 + k, z + 4, ex, top - 2 + k, z + 4, "black_concrete")
            W.zet(ex, top - 2 + k, z + 5, "black_concrete" if k == 0 else "white_concrete")
    vlag(W, x, top + 5, z, 5, "beer", w=3)
    F.vaandel_toren(W, x, z, 5.2, y + 15, 60, 3, 6, "beer")
    # ground room: the snack store
    W.omw(x, z, y - 1, [3.0], "spruce_planks")
    W.omw(x, z, y, [2.6] * 4, None)
    W.omw(x, z, y + 4, [3.0], "spruce_planks")
    F.poort(W, x, z + 4.6, y, 90, 2, 3, 5)
    W.vul(x - 1, y - 1, z + 2, x, y - 1, z + 7, "granite")
    for (a, c, b) in ((-2, -2, TON), (1, -2, TON), (-2, -1, "hay_block[axis=x]"), (0, -3, "guhs:block_of_kaasknabbels"), (-1, -3, "guhs:gatenkaas")):
        if W.leeg(x + a, y, z + c):
            W.zet(x + a, y, z + c, b)
    W.zet(x - 1, y + 3, z - 1, "lantern[hanging=true,waterlogged=false]")
    # outside stairs in half steps up to the guard room at y + 12 (door), ladder to the bear's head
    h0, rond = math.radians(120), math.radians(255)
    wentel(W, x, z, 5.6, 7.8, y, y + 12, h0, rond, F.RODE_STEEN, plaat("brick"), dik=3, leuning="brick_wall", vrij=3)
    e = h0 + rond
    for s in np.arange(1.6, 7.2, .5):
        for d in (-.6, 0, .6):
            px, pz = x + s * math.cos(e - .07) - d * math.sin(e), z + s * math.sin(e - .07) + d * math.cos(e)
            W.vul(px, y + 12, pz, px, y + 14, pz, None)
            W.zet(px, y + 11, pz, "spruce_planks") if 2.2 < s < 5.5 else None
    W.omw(x, z, y + 11, [2.9], "spruce_planks")
    W.omw(x, z, y + 12, [2.6] * 4, None)
    W.omw(x, z, y + 16, [2.9], "spruce_planks")
    W.zet(x - 2, y + 12, z, "hay_block[axis=z]")
    W.zet(x - 2, y + 13, z, "red_carpet")
    W.zet(x - 2, y + 12, z - 1, "hay_block[axis=z]")
    W.zet(x - 2, y + 13, z - 1, "white_carpet")
    tafel(W, x, y + 12, z - 3, kleed="red_carpet") if W.leeg(x, y + 12, z - 3) else None
    W.zet(x, y + 15, z, "lantern[hanging=true,waterlogged=false]")
    # ladder in the north-west of the shaft up into the head
    lx, lz = x + 1, z - 2
    W.vul(lx, y + 12, lz - 1, lx, y + 19, lz - 1, F.RODE_STEEN)
    W.vul(lx, y + 12, lz, lx, y + 19, lz, "ladder[facing=south,waterlogged=false]")
    W.omw(x, z, y + 17, [2.6] * 2, None, keep=False)
    W.vul(lx, y + 12, lz, lx, y + 19, lz, "ladder[facing=south,waterlogged=false]")
    W.omw(x, z, y + 19, [3.8], "spruce_planks")
    W.zet(lx, y + 19, lz, "ladder[facing=south,waterlogged=false]")
    W.omw(x, z, y + 20, [3.6] * 3, None)
    W.zet(x - 2, y + 20, z + 1, TON)
    W.vul(x - 3, y + 23, z, x + 3, y + 23, z, "stripped_dark_oak_log[axis=x]")
    W.zet(x, y + 22, z, "lantern[hanging=true,waterlogged=false]")
    # fire basket, the snack bell, fish barrels
    W.omw(x + 11, z + 4, y - 2, [2.4, 2.0, 1.6], "cobblestone")
    W.zet(x + 11, y + 1, z + 4, "campfire[lit=true,signal_fire=false,facing=north,waterlogged=false]")
    for q in (0, 4):
        W.vul(x - 12 + q, y, z + 4, x - 12 + q, y + 3, z + 4, "stripped_spruce_log[axis=y]")
    W.vul(x - 13, y + 4, z + 4, x - 7, y + 4, z + 4, "dark_oak_planks")
    W.vul(x - 13, y + 5, z + 4, x - 7, y + 5, z + 4, plaat("dark_oak"))
    W.zet(x - 10, y + 3, z + 4, "bell[attachment=ceiling,facing=south,powered=false]")
    W.zet(x - 10, y + 2, z + 4, "guhs:vadstouw[axis=y]")
    W.bord(x - 12, y + 2, z + 5, ["", "SNACKBEL", "hard trekken"], muur="south")
    for (a, c) in ((x + 8, z - 3), (x + 9, z - 3), (x + 9, z - 4)):
        W.zet(a, y, c, TON)
    for k in (-1, 1):
        vlag(W, int(x + k * 12), y, z + 12, 5, "beer")
    # basket rope from the window above the door
    W.vul(x, y + 15, z + 6, x, y + 15, z + 7, "stripped_spruce_log[axis=z]")
    W.vul(x, y + 8, z + 7, x, y + 14, z + 7, "guhs:vadstouw[axis=y]")


# ================================================================================================ ZWAAN
def thee(W, x, z, y):
    cx, cz = x + 10, z
    W.omw(cx, cz, 55, [11] * (y - 55 + 1), F.WIT_VOET)
    W.omw(cx, cz, y, [11.6], F.WIT)
    W.omw(cx, cz, y, [10.4], Mix(("smooth_quartz", 2), ("guhs:pastelbaksteen_hemelsblauw", 1), ("calcite", 2), seed=3))
    v = y + 1
    W.omw(cx, cz, v, [11.4] * 10, None)
    W.omw(cx, cz, v, [11.4], RANDZ, hol=1.0)
    for k in range(8):
        a = k / 8 * 2 * PI + PI / 8
        px, pz = cx + 8.2 * math.cos(a), cz + 8.2 * math.sin(a)
        W.omw(px, pz, v, [1.0] * 8, "quartz_pillar[axis=y]")
        W.omw(px, pz, v + 7, [1.6], "chiseled_quartz_block")
        W.zet(px, v + 6, pz, "gold_block")
    W.omw(cx, cz, v + 8, [9.8], RANDZ)
    W.omw(cx, cz, v + 9, [9.4], RANDZ)
    W.omw(cx, cz, v + 9, [10.2], "gold_block", hol=1.2)
    W.omw(cx, cz, v + 10, F.uiprof(9.2, 12), DAKB, hol=2)
    W.vul(cx, v + 21, cz, cx, v + 24, cz, "end_rod[facing=up]")
    W.bol(cx + .5, v + 25.6, cz + .5, 1.1, "gold_block")
    W.omw(cx, cz, v + 8, [2.0], "sea_lantern")
    W.vul(cx - 13, v, z - 2, cx - 9, v + 3, z + 2, None)
    B.helling(W, (cx - 9, v, z + .5), (x - 14, y, z + .5), 5, F.WIT, plaat("smooth_quartz"), onder=y - 3)
    W.vul(cx + 9, v, z - 1, cx + 13, v + 2, z + 1, None)
    B.steiger(W, (cx + 10, z + .5), (cx + 24, z + .5), v, 3, "birch")
    # tea table with cake and four chairs, a sideboard with cups
    W.omw(cx + .5, cz + .5, v, [.8], "quartz_pillar[axis=y]")
    W.omw(cx + .5, cz + .5, v + 1, [2.6], plaat("smooth_quartz"))
    W.zet(cx + 1, v + 2, cz, "cake[bites=0]")
    W.zet(cx - 1, v + 2, cz + 1, "cake[bites=3]")
    W.zet(cx, v + 2, cz - 1, "guhs:theepotje") if V.F.V.has_block("guhs:theepotje") else None
    for (a, c, f) in ((4, 0, "east"), (-4, 0, "west"), (0, 4, "south"), (0, -4, "north")):
        W.zet(cx + a, v, cz + c, trap("quartz", f))
    for (a, c) in ((4, -6), (5, -5)):
        W.zet(cx + a, v, cz + c, "chiseled_quartz_block")
        W.zet(cx + a, v + 1, cz + c, "flower_pot")
    for (a, c) in ((-5, 6), (-6, 5), (5, 6)):
        W.zet(cx + a, v, cz + c, "smooth_quartz")
        W.zet(cx + a, v + 1, cz + c, "potted_pink_tulip")
    # the giant teapot on the lawn
    tx, tz = x - 8, z - 12
    ty = y
    W.omw(tx, tz, ty - 3, [4.2, 4.2, 4.2, 4.2], "smooth_quartz")
    W.bol(tx, ty + 3.9, tz, 4.0, Mix(("white_concrete", 5), ("light_blue_concrete", 1), seed=2), ry=3.5)
    W.omw(tx, tz, ty + 7, [2.6, 1.6], "light_blue_concrete")
    W.bol(tx + .5, ty + 9.3, tz + .5, .9, "gold_block")
    W.buis([(tx + 3, ty + 3.5, tz), (tx + 5.4, ty + 5, tz), (tx + 6.6, ty + 7.6, tz)], [1.2, 1.0, .7], "white_concrete")
    W.buis([(tx - 3.4, ty + 6, tz), (tx - 6, ty + 5.6, tz), (tx - 5.6, ty + 3, tz), (tx - 3.4, ty + 2.6, tz)], .8, "light_blue_concrete")
    for (a, b) in ((-18, -4), (-12, -18), (-14, 12)):
        F.boom(W, x + a, y, z + b, "cherry", 4, 2.6, 3)
    F.vaandel(W, cx - 10, v + 8, z + 5.5, 90, 3, 6, "zwaan")
    F.vaandel(W, cx - 10, v + 8, z - 4.5, 90, 3, 6, "zwaan")
    W.bord(cx - 10, v, z + 3, ["Het", "Theepaviljoen", "rijmen mag", "zitten ook"], hout="birch", rot=4)


def boten(W, x, z, y):
    x1, z1, x2, z2 = x - 8, z - 6, x + 4, z + 6
    v = y + 1
    W.vul(x1, 54, z1, x2, y, z2, F.WIT_VOET)
    W.vul(x1 - 8, 60, z - 3, x - 1, y, z + 3, None)
    W.vul(x1 - 8, 57, z - 3, x - 1, 62, z + 3, "water[level=0]")
    W.vul(x1, 56, z - 3, x - 1, 56, z + 3, "calcite")
    W.vul(x1, v, z1, x2, v + 6, z2, F.STIJL["zwaan"]["muur"])
    W.vul(x1 + 1, v, z1 + 1, x2 - 1, v + 6, z2 - 1, None)
    W.vul(x1 + 1, y, z1 + 1, x2 - 1, y, z - 4, "birch_planks")
    W.vul(x1 + 1, y, z + 4, x2 - 1, y, z2 - 1, "birch_planks")
    W.vul(x, y, z - 3, x2 - 1, y, z + 3, "birch_planks")
    W.vul(x1, v, z - 3, x1, v + 4, z + 3, None)
    W.vul(x1, v + 5, z - 2, x1, v + 5, z + 2, None)
    for (a, c) in ((x1, z1), (x2, z1), (x1, z2), (x2, z2), (x1, z - 4), (x1, z + 4)):
        W.vul(a, 56, c, a, v + 6, c, "quartz_pillar[axis=y]")
    for c in (z1, z2):
        for a in (x1 + 3, x1 + 6, x1 + 9):
            W.vul(a, v + 1, c, a, v + 4, c, "light_blue_stained_glass")
        W.vul(x1, v + 6, c, x2, v + 6, c, "gold_block")
    for a in (x1, x2):
        W.vul(a, v + 6, z1, a, v + 6, z2, "gold_block")
    F.zadel(W, x1, z1, x2, z2, v + 7, F.STIJL["zwaan"], "x", over=1)
    # slim tower on the north-east corner
    tx, tz = x2 - 1.5, z1 + 1.5
    W.vul(x2 - 2, v, z1, x2, v + 6, z1 + 2, F.WIT)
    F.toren(W, tx, tz, v + 4, 12, 2.4, F.WIT, RANDZ, kop=.9, kop_h=4, dak=DAKB, dak_h=9, krul=1.35, taps=.1, voet=0, glas="light_blue_stained_glass", raam_n=4, raam_rijen=[6], dak_rand=1.4)
    W.omw(tx, tz, v + 19, [2.4 * .9 + 1.4], "gold_block", hol=1.2)
    vlag(W, int(math.floor(tx)), v + 29, int(math.floor(tz)), 4, "zwaan")
    # land door
    W.vul(x2, v, z - 1, x2, v + 3, z + 1, None)
    W.vul(x2, y, z - 1, x2, y, z + 1, "smooth_quartz")
    W.vul(x2, v + 4, z - 1, x2, v + 4, z + 1, "chiseled_quartz_block")
    F.vaandel(W, x1 - 1, v + 11, z, 90, 3, 5, "zwaan")
    B.helling(W, (x2, v, z + .5), (x + 14, y, z + .5), 4, F.WIT, plaat("smooth_quartz"), onder=58)
    # jetty, and steps in half steps down to the water at the back of the channel
    B.steiger(W, (x1 + 1, z + 5.5), (x1 - 16, z + 5.5), v, 3, "birch")
    W.vul(x1, v, z + 4, x1, v + 2, z + 6, None)
    W.vul(x1, y, z + 4, x1, y, z + 6, "birch_planks")
    for k, (a, hh) in enumerate(((-2, 64.5), (-3, 64.0), (-4, 63.5), (-5, 63.0))):
        W.vul(x + a, 58, z + 2, x + a, int(math.floor(hh)) - 1, z + 3, "birch_planks")
        if hh % 1:
            W.vul(x + a, int(hh), z + 2, x + a, int(hh), z + 3, plaat("birch"))
    W.vul(x - 1, 58, z + 2, x - 1, y, z + 3, "birch_planks")
    # workshop: work bench, half-built swan, rope, paint
    for (a, c, b) in ((x + 1, z - 5, "crafting_table"), (x, z - 5, TON), (x - 1, z - 5, "stonecutter[facing=south]"), (x + 3, z + 5, TON), (x + 3, z + 4, "birch_planks"),
                      (x - 4, z - 5, "white_wool"), (x - 3, z - 5, "white_wool"), (x - 6, z - 5, TON), (x - 4, z + 5, TON), (x - 6, z + 5, "white_wool")):
        W.zet(a, v, c, b)
    W.zet(x - 4, v + 1, z - 5, "white_wool")
    W.zet(x - 4, v + 2, z - 5, "white_carpet")
    W.zet(x - 3, v + 1, z - 5, "orange_carpet")
    W.zet(x + 3, v + 1, z + 4, "flower_pot")
    W.vul(x + 1, v + 6, z1 + 1, x + 1, v + 6, z2 - 1, "stripped_birch_log[axis=z]")
    W.vul(x - 5, v + 6, z1 + 1, x - 5, v + 6, z2 - 1, "stripped_birch_log[axis=z]")
    W.zet(x + 1, v + 5, z, "lantern[hanging=true,waterlogged=false]")
    W.zet(x - 5, v + 5, z, "lantern[hanging=true,waterlogged=false]")
    W.vul(x1 - 9, v, z + 7, x1 - 9, v + 1, z + 7, "birch_fence")
    W.zet(x1 - 9, v - 1, z + 7, "birch_planks")
    W.bord(x1 - 9, v + 1, z + 6, ["GRATIS RONDJE", "", "(betalen met", "een gedicht)"], hout="birch", muur="north")
    for (a, c) in ((x + 17, z + 9), (x + 15, z - 10)):
        F.boom(W, a, y, c, "cherry", 4, 2.6, 2)


# ================================================================================================ HERT
def boomhut(W, x, z, y):
    F.reuzenboom(W, x, z, y, 31, 3.8, kruin=13, seed=21, stamm=STAM, blad=GL, takken=6)
    p1, p2 = y + 13, y + 34
    W.omw(x + .5, z + .5, y + 24, [2.4] * (p2 - y - 24), STAM)
    plateau(W, x + .5, z + .5, p1, 10.4, lamp=8)
    plateau(W, x + .5, z + .5, p2, 8.8, lamp=5)
    TR = Mix(("spruce_planks", 3), ("dark_oak_planks", 1), seed=2)
    hut(W, x + 8.0, z - 4.2, p1, 2.8, 4, KOPER, deur=math.radians(150))
    hut(W, x - 5.4, z + 7.2, p1, 2.7, 4, DAKH, deur=math.radians(310))
    # lower spiral outside the roots, upper spiral tight around the trunk
    wentel(W, x + .5, z + .5, 6.4, 8.7, y, p1, math.radians(60), math.radians(330), TR, plaat("spruce"), dik=1, leuning="dark_oak_fence", vrij=4)
    wentel(W, x + .5, z + .5, 3.4, 5.4, p1, p2, math.radians(200), math.radians(770), TR, plaat("spruce"), dik=1, leuning="dark_oak_fence", vrij=4)
    b = W.box(x - 12, p2, z - 12, x + 12, p2 + 4, z + 12)
    if b:
        bl = np.array([i for i, q in enumerate(W.pal) if "leaves" in q], np.uint16)
        W.put(b[0], np.hypot(b[1] - x, b[3] - z) < 11, None, *b[1:], alleen=bl)
    for k in range(5):
        a = k / 5 * 2 * PI + .2
        W.vul(x + .5 + 6.2 * math.cos(a), p2, z + .5 + 6.2 * math.sin(a), x + .5 + 6.2 * math.cos(a), p2 + 4, z + .5 + 6.2 * math.sin(a), "stripped_dark_oak_log[axis=y]")
    W.omw(x + .5, z + .5, p2 + 5, F.dakprof(9.8, 9, 1.25), KOPER, hol=1.6)
    vlag(W, x, p2 + 14, z, 5, "hert", w=3)
    W.zet(x - 3, p2, z + 14, None)
    # spyglass
    W.zet(x + 4, p2, z + 7, "dark_oak_fence")
    W.zet(x + 4, p2 + 1, z + 7, "lightning_rod[facing=south,powered=false,waterlogged=false]")
    # the slide: half a pipe from the lower deck to the lawn, with a soft landing
    W.vul(x - 11, p1, z + 1, x - 8, p1 + 2, z + 4, None)
    W.vul(x - 11, p1 - 1, z + 1, x - 9, p1 - 1, z + 4, "spruce_planks")
    glijbaan(W, [(x - 10, p1 - .5, z + 2.5), (x - 15, p1 - 2.6, z + 6), (x - 15, p1 - 6.6, z + 12), (x - 8, p1 - 10, z + 16), (x, y + 1.4, z + 17), (x + 6, y + .9, z + 16)])
    W.vul(x + 7, y - 1, z + 14, x + 10, y - 1, z + 18, "hay_block[axis=y]")
    W.vul(x + 7, y, z + 14, x + 10, y, z + 18, None)
    # lantern post, target, log bench at the foot
    W.vul(x + 14, y, z + 14, x + 14, y + 5, z + 14, "stripped_dark_oak_log[axis=y]")
    W.zet(x + 14, y + 6, z + 14, lantaarn())
    W.zet(x + 13, y + 5, z + 14, "dark_oak_fence")
    W.zet(x + 13, y + 4, z + 14, "lantern[hanging=true,waterlogged=false]")
    W.vul(x + 18, y, z + 6, x + 18, y + 2, z + 6, "hay_block[axis=x]")
    W.vul(x + 18, y, z + 5, x + 18, y + 1, z + 7, "hay_block[axis=z]", keep=True)
    W.zet(x + 18, y + 1, z + 6, "target")
    W.vul(x + 10, y, z + 9, x + 12, y, z + 9, stam("stripped_spruce_log", "x"))
    W.bord(x + 8, y, z + 7, ["De Boomhut", "naar boven: trap", "naar beneden:", "wiiiiie"], rot=0)


def glijbaan(W, pts):
    mat = Mix(("stripped_oak_wood[axis=y]", 5), ("oak_planks", 3), ("birch_planks", 1), seed=2)
    pts = np.array(pts, float)
    fijn = []
    for i in range(len(pts) - 1):
        n = max(2, int(np.linalg.norm(pts[i + 1] - pts[i]) / 2))
        p0, p1, p2, p3 = pts[max(i - 1, 0)], pts[i], pts[i + 1], pts[min(i + 2, len(pts) - 1)]
        for s in range(n):
            t = s / n
            fijn.append(.5 * ((2 * p1) + (-p0 + p2) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t * t + (-p0 + 3 * p1 - 3 * p2 + p3) * t ** 3))
    fijn.append(pts[-1])
    fijn = np.array(fijn)
    W.buis(fijn, 2.1, mat, plat=.9)
    W.buis(fijn + (0, 1.35, 0), 1.75, None)
    W.buis(fijn + (0, 2.4, 0), 1.5, None)
    return fijn


def kapel(W, x, z, y):
    W.omw(x + .5, z + .5, y - 4, [11] * 3, F.ROTS_NAT)
    W.omw(x + .5, z + .5, y - 1, [10.4], Mix(("mossy_cobblestone", 3), ("grass_block[snowy=false]", 4), ("cobblestone", 2), seed=2))
    staaf(W, x, z, y)
    W.vul(x - 5, y - 1, z - 4, x + 5, y - 1, z + 4, "spruce_planks")
    W.vul(x - 1, y, z + 5, x + 1, y + 2, z + 5, None)
    W.vul(x - 1, y - 1, z + 5, x + 1, y - 1, z + 8, "spruce_planks")
    W.vul(x - 2, y, z + 5, x - 2, y + 3, z + 5, "dark_oak_log[axis=y]")
    W.vul(x + 2, y, z + 5, x + 2, y + 3, z + 5, "dark_oak_log[axis=y]")
    # roof overhang above the door stays 3 high free
    W.vul(x - 1, y, z + 6, x + 1, y + 2, z + 8, None)
    # inside: benches, the aisle carpet, the lantern altar with many little lights
    for c in (z + 2, z):
        W.vul(x - 4, y, c, x - 2, y, c, trap("spruce", "south"))
        W.vul(x + 2, y, c, x + 4, y, c, trap("spruce", "south"))
    W.vul(x, y, z - 2, x, y, z + 4, "green_carpet")
    W.vul(x - 2, y, z - 4, x + 2, y, z - 4, "mossy_stone_bricks")
    W.vul(x - 1, y + 1, z - 4, x + 1, y + 1, z - 4, "mossy_stone_bricks")
    for a, h in ((-2, 1), (-1, 2), (0, 2), (1, 2), (2, 1)):
        W.zet(x + a, y + h, z - 4, lantaarn())
    for a in (-4, 4):
        W.zet(x + a, y, z - 3, "dark_oak_fence")
        W.zet(x + a, y + 1, z - 3, lantaarn())
    for k in range(-6, 7, 3):
        if k:
            W.zet(x + k, y + 3, z + 7, "lantern[hanging=true,waterlogged=false]")
        W.zet(x + k, y + 3, z - 7, "lantern[hanging=true,waterlogged=false]")
    # two crooked lantern trees
    for q in (-1, 1):
        bx, bz = x + .5 + q * 12, z + 8
        W.buis([(bx, y - 2, bz), (bx + q * .6, y + 7, bz), (bx - q * 2.2, y + 12, bz)], [1.3, .9, .6], STAM)
        for (a, b, c) in ((-3.6, 12.6, 0), (3, 11, 1.6), (-1, 13.6, -2)):
            e = np.array([bx - q * 1.2 + a * .9, y + b, bz + c])
            W.buis([(bx - q * 1.2, y + 10.5, bz), e], [.7, .6], STAM)
            W.bol(e[0], e[1] + 1.2, e[2], 2.4, GL, ry=1.6, keep=True, ruis=.3, seed=int(a + 9))
            ln = 2 + int(abs(a))
            yy = int(math.floor(e[1])) - 1
            W.zet(e[0], yy + 1, e[2], "oak_wood[axis=y]")
            for k in range(ln - 1):
                W.zet(e[0], yy - k, e[2], "iron_chain[axis=y,waterlogged=false]")
            W.zet(e[0], yy - ln + 1, e[2], "lantern[hanging=true,waterlogged=false]")
    # wish lanterns on posts along the path (one is empty: yours)
    for k in range(4):
        for q in (-2, 4):
            px, pz = x + q, z + 10 + k * 3
            W.vul(px, y, pz, px, y + k % 2, pz, "dark_oak_fence")
            if not (k == 1 and q == 4):
                W.zet(px, y + 1 + k % 2, pz, lantaarn())
    for q in (-6, 6):
        W.vul(x + q, y, z + 10, x + q + 2, y, z + 10, trap("spruce", "north"))
    F.vaandel(W, x, y + 13, z + 5, 0, 3, 4, "hert")
    for a in (-3, 3):
        W.zet(x + a, y + 4, z, "stripped_dark_oak_log[axis=z]")
        W.zet(x + a, y + 3, z, "lantern[hanging=true,waterlogged=false]")
    for k in range(3):
        a = 3.6 + k * .9
        F.reuzenboom(W, x + 21 * math.cos(a), z + 19 * math.sin(a), y, 27, 3.4, kruin=11, seed=60 + k, stamm=STAM, blad=GL, takken=4)
    W.bord(x - 3, y, z + 9, ["De Lantaarn-", "kapel", "elk lichtje is", "voor iemand"], hout="dark_oak", rot=0)


# ================================================================================================ DAS
def blokboom(W, x, y, z, s=1):
    W.vul(x, y, z, x, y + 2, z, stam("dark_oak_log"))
    W.vul(x - s, y + 3, z - s, x + s, y + 3 + 2 * s, z + s, BLAD("oak"))


def _streep(W, per):
    ia, ib = W.id(DASW), W.id(DASZ)

    def f(x, y, z):
        return np.where(np.floor((x + z) / per) % 2 == 0, ia, ib).astype(np.uint16)
    return f


def tol(W, x, z, y):
    W.vul(x - 8, y - 4, z - 8, x + 8, y - 2, z + 8, "dirt")
    W.vul(x - 8, y - 1, z - 8, x + 8, y - 1, z + 8, "grass_block[snowy=false]")
    W.vul(x - 5, y - 3, z - 5, x + 5, y - 1, z + 5, "polished_blackstone")
    x1, z1, x2, z2, h = x - 4, z - 4, x + 4, z + 4, 6
    W.vul(x1, y, z1, x2, y + h - 1, z2, _streep(W, 2))
    W.vul(x1 + 1, y, z1 + 1, x2 - 1, y + h - 2, z2 - 1, None)
    W.vul(x1, y + h - 1, z1, x2, y + h - 1, z2, LIJST)
    for (a, c) in ((x1, z1), (x2, z1), (x1, z2), (x2, z2)):
        W.vul(a, y, c, a, y + h, c, DASZ)
    for yy in (y, y + h - 1):
        for q in (z1 - 1, z2 + 1):
            W.vul(x1 - 1, yy, q, x2 + 1, yy, q, LIJST)
        for q in (x1 - 1, x2 + 1):
            W.vul(q, yy, z1 - 1, q, yy, z2 + 1, LIJST)
    for a in range(x1 - 1, x2 + 2):
        for q in (z1 - 1, z2 + 1):
            W.vul(a, y + h, q, a, y + h + (1 if (a - x1 + 1) % 4 < 2 else 0), q, LIJST if (a - x1 + 1) % 4 < 2 else DASZ)
    for a in range(z1 - 1, z2 + 2):
        for q in (x1 - 1, x2 + 1):
            W.vul(q, y + h, a, q, y + h + (1 if (a - z1 + 1) % 4 < 2 else 0), a, LIJST if (a - z1 + 1) % 4 < 2 else DASZ)
    for q in (z1, z2):
        for a in (x - 2, x + 2):
            W.vul(a, y + 2, q, a, y + 3, q, "gray_stained_glass")
            W.zet(a, y + 1, q, LIJST)
    # roof: pyramid on the crenels
    for k in range(6):
        W.vul(x - 5 + k, y + 8 + k, z - 5 + k, x + 5 - k, y + 8 + k, z + 5 - k, "deepslate_tiles")
    vlag(W, x, y + 14, z, 4, "das")
    # door on the west side (threshold in a half step), the counter window on the south side (towards the road)
    W.vul(x1, y, z, x1, y + 2, z, None)
    W.vul(x1 - 1, y, z - 1, x1 - 1, y, z + 1, None)
    W.vul(x1, y + 3, z - 1, x1, y + 3, z + 1, LIJST)
    W.zet(x1, y - 1, z, LIJST)
    W.vul(x - 1, y + 1, z2, x + 1, y + 2, z2, None)
    W.vul(x - 1, y, z2, x + 1, y, z2, DASZ)
    W.vul(x - 1, y, z2 + 1, x + 1, y, z2 + 1, LIJST)
    # inside: exactly two of everything
    W.vul(x - 2, y, z2 - 2, x + 2, y, z2 - 2, plaat("smooth_quartz", "top"))
    for a in (x - 2, x + 2):
        W.zet(a, y, z1 + 1, TON)
        W.zet(a, y + 1, z1 + 1, TON)
        W.zet(a, y, z1 + 2, trap("dark_oak", "south"))
    W.zet(x, y, z1 + 1, "lectern[facing=south,has_book=false,powered=false]")
    W.vul(x2 - 1, y, z - 1, x2 - 1, y, z + 1, "bookshelf")
    W.vul(x - 1, y, z - 1, x + 1, y, z, "white_carpet")
    W.zet(x, y + 4, z, "lantern[hanging=true,waterlogged=false]")
    # the raised toll bar beside the road and its counter post
    (ax, az), (bx, bz) = TOLWEG
    d = np.array([bx - ax, bz - az])
    d /= np.linalg.norm(d)
    n = np.array([-d[1], d[0]])
    c = np.array([ax, az]) + d * 18 - np.array([5474., -336.]) + np.array([x, z])
    A, Bp = c - n * 4.4, c + n * 4.6
    gy, gz = int(W.top(A[0], A[1])) + 1, int(W.top(Bp[0], Bp[1])) + 1
    gy, gz = (gy if abs(gy - y) < 8 else y), (gz if abs(gz - y) < 8 else y)
    W.vul(A[0], gy - 2, A[1], A[0], gy + 1, A[1], "polished_blackstone")
    for k in range(8):
        W.zet(A[0], gy + 2 + k, A[1], DASW if k % 2 else DASZ)
    W.zet(A[0], gy + 10, A[1], "red_wool")
    W.vul(A[0] - 1, gy - 2, A[1], A[0] - 1, gy, A[1], "polished_blackstone_wall")
    W.zet(A[0] - 1, gy + 1, A[1], lantaarn())
    W.vul(Bp[0], gz - 2, Bp[1], Bp[0], gz + 1, Bp[1], "polished_blackstone_wall")
    W.zet(Bp[0], gz + 2, Bp[1], lantaarn())
    # four exactly equal beds
    for sx_ in (-7, 5):
        for sz_ in (-7, 5):
            W.vul(x + sx_, y, z + sz_, x + sx_ + 2, y, z + sz_ + 2, BLAD("oak"))
            W.zet(x + sx_ + 1, y, z + sz_ + 1, None)
            blokboom(W, x + sx_ + 1, y, z + sz_ + 1, 1) if sz_ < 0 else W.zet(x + sx_ + 1, y, z + sz_ + 1, "white_tulip")
    W.vul(x + 3, y, z + 7, x + 3, y + 1, z + 7, "dark_oak_fence")
    W.bord(x + 3, y + 1, z + 8, ["TOL: NIETS.", "", "(maar wel", "netjes)"], hout="dark_oak", muur="south", kleur="white")
    W.zet(x + 2, y, z + 6, TON)
    W.zet(x + 2, y + 1, z + 6, "cake[bites=0]")


def schild(W, x, z, y):
    W.vul(x - 8, y - 4, z - 7, x + 8, y - 2, z + 7, "dirt")
    W.vul(x - 8, y - 1, z - 7, x + 8, y - 1, z + 7, "grass_block[snowy=false]")
    W.vul(x - 7, y - 1, z - 1, x + 7, y - 1, z + 3, Mix(("calcite", 3), ("diorite", 1), seed=3))
    for q in (-5, 5):
        cx = x + q
        W.vul(cx - 2, y - 2, z - 4, cx + 2, y - 1, z, "polished_blackstone")
        for yy in range(y, y + 6):
            W.vul(cx - 2, yy, z - 4, cx + 2, yy, z, DASZ if ((yy - y) // 2) % 2 else DASW)
        W.vul(cx - 1, y, z - 3, cx + 1, y + 4, z, None)
        W.vul(cx, y + 5, z, cx, y + 5, z, None)
        W.vul(cx - 3, y + 6, z - 5, cx + 3, y + 6, z + 1, LIJST)
        for k in range(4):
            W.vul(cx - 3 + k, y + 7 + k, z - 5 + k, cx + 3 - k, y + 7 + k, z + 1 - k, "deepslate_tiles")
        vlag(W, cx, y + 11, z - 2, 3, "das")
        # inside: a stool nobody may use, a barrel, a lantern
        W.zet(cx + 1, y, z - 3, trap("dark_oak", "north"))
        W.zet(cx - 1, y, z - 3, TON)
        W.zet(cx, y + 5, z - 2, "lantern[hanging=true,waterlogged=false]")
    # the white stripe you may stand on
    W.vul(x - 2, y - 1, z + 1, x + 2, y - 1, z + 1, "white_concrete")
    W.vul(x - 8, y, z - 6, x - 8, y + 1, z + 6, BLAD("oak"))
    W.vul(x + 8, y, z - 6, x + 8, y + 1, z + 6, BLAD("oak"))
    W.vul(x - 8, y, z - 6, x + 8, y + 1, z - 6, BLAD("oak"))
    for a in (x - 6, x + 6):
        blokboom(W, a, y, z + 5, 1)
    # banner on a frame between the boxes
    for a in (x - 2, x + 2):
        W.vul(a, y, z - 4, a, y + 7, z - 4, "dark_oak_fence")
    W.vul(x - 2, y + 8, z - 4, x + 2, y + 8, z - 4, "dark_oak_planks")
    F.vaandel(W, x, y + 8, z - 4, 0, 3, 6, "das")
    # the untouched tray
    W.omw(x + .5, z + 3.5, y, [.8], "quartz_pillar[axis=y]")
    W.omw(x + .5, z + 3.5, y + 1, [1.7], plaat("smooth_quartz"))
    W.zet(x, y, z + 3, "quartz_pillar[axis=y]")
    W.zet(x, y + 1, z + 3, "smooth_quartz")
    W.zet(x, y + 2, z + 3, "guhs:block_of_kaasknabbels")
    W.zet(x + 1, y + 1, z + 4, "smooth_quartz")
    W.zet(x + 1, y, z + 4, "quartz_pillar[axis=y]")
    W.zet(x + 1, y + 2, z + 4, "cake[bites=0]")
    W.zet(x, y, z + 4, "quartz_pillar[axis=y]")
    W.bord(x, y, z + 5, ["NIET AANRAKEN", "", "wij hebben al", "gegeten"], hout="dark_oak", muur="south", kleur="white")


FN = {"honing": honing, "wacht": wacht, "thee": thee, "boten": boten, "boomhut": boomhut, "kapel": kapel, "tol": tol, "schild": schild}


def bouw(W, x=None, y=None, z=None, log=None, alleen=None):
    for n in alleen or FN:
        FN[n](W, PLEK[n][0], PLEK[n][1], Y[n])
        V.zet_ankers(W, {k: p for k, p in ankers().items() if k.startswith(NAAM[n]) or (n == "tol" and k == "anker_z8_slagboom")})


# spots relative to (x, y, z) of the post
REL = {"honing": {"": (-5, 0, 7), "_bewoner": (-10, 0, 7), "_lepel": (3, 0, 0), "_binnen": (0, 0, -1)},
       "wacht": {"": (0, 0, 10), "_bewoner": (4, 0, 10), "_bel": (-10, 0, 6), "_mand": (0, 0, 9), "_kamer": (0, 12, 0)},
       "thee": {"": (-12, 0, 2), "_bewoner": (13, 1, -5), "_kopje": (10, 1, -5), "_steiger": (30, 1, 0)},
       "boten": {"": (11, 0, 0), "_bewoner": (1, 1, 1), "_instap": (-5, -1, 2), "_steiger": (-22, 1, 5)},
       "boomhut": {"": (9, 0, 9), "_bewoner": (5, 34, 3), "_uitkijk": (3, 34, 6), "_dek": (0, 13, 9), "_glijbaan": (-9, 13, 2), "_landing": (8, 0, 16)},
       "kapel": {"": (1, 0, 12), "_bewoner": (3, 0, 9), "_wens": (3, 0, 13), "_binnen": (0, 0, -1)},
       "tol": {"": (0, 0, 7), "_bewoner": (0, 0, 6), "_binnen": (-1, 0, 0), "_loket": (-1, 0, 6)},
       "schild": {"": (0, 0, 8), "_bewoner": (-5, 0, 1), "_streep": (0, 0, 1), "_dienblad": (2, 0, 5)}}
NAAM = {"honing": "z8_post_honing", "wacht": "z8_post_wacht", "thee": "z8_post_thee", "boten": "z8_post_boot", "boomhut": "z8_post_boomhut",
        "kapel": "z8_post_kapel", "tol": "z8_post_tol", "schild": "z8_post_schildwacht"}


def ankers(x=None, y=None, z=None):
    A = {}
    for n, rel in REL.items():
        for k, (a, b, c) in rel.items():
            A[NAAM[n] + k] = (PLEK[n][0] + a, Y[n] + b, PLEK[n][1] + c)
    (ax, az), (bx, bz) = TOLWEG
    d = np.array([bx - ax, bz - az]) / math.hypot(bx - ax, bz - az)
    c = np.array([ax, az]) + d * 18 - np.array([5474., -336.]) + np.array(PLEK["tol"])
    A["anker_z8_slagboom"] = (int(math.floor(c[0] + d[1] * 4.4)), Y["tol"] + 2, int(math.floor(c[1] - d[0] * 4.4)))
    return A
