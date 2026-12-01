"""06 Roodguhpje: grandma's house with a face under a red hood, the wolf in bed, the soup garden and a real little forest.

  bouw(W, x, y, z), terrein(X, Z, h, water, x, y, z); standalone: python sprookje_06.py [foto [names]] [klad]
Local: y 0 = page; the house floor is level with the page (no threshold). The front looks south. The forest inside the circle is real
(oak, birch, spruce on podzol and moss); the forest path outside the circle and the six crumbs belong to bos9.py.
"""
import math

import numpy as np

import sprookje_hulp1 as H
from sprookje_hulp1 import A, F, N, Mix, hash3, vnoise, trap, plaat, stam, luik, lantaarn, PI, BLAD, RICHT

STRAAL = 30
DOOS = (-30, -30, 30, 30)
HOOG = 26
HX, HZ = 0, -7                                          # middle cell of the house
RX, RZ, N_ = 10.0, 8.5, 4.0                             # half sizes and roundness of the walls
WH = 5                                                  # wall height under the hood
ROOD = H.Fam("guhs:campingmarkt_tentdoek_rood")
CREME = H.Fam("guhs:campingmarkt_tentdoek_creme")
BONT = H.Fam("white_wool", "smooth_quartz", "smooth_quartz")
VAN = H.past("pleister_vanille")
ZF = HZ + 8                                             # row of the front wall (face)
PAD_ = [(-3, 30), (2, 25), (13, 21), (16, 13), (8, 7), (.5, 6), (.5, 2)]


def terrein(X, Z, h, water, x=0, y=84, z=0):
    d = np.hypot(X - x - .5, Z - z - .5)
    f = 1 - A.glad(STRAAL, STRAAL + 8, d)
    return h + (y - h) * f, water & ~(d < STRAAL)


def ov(X, Z, k=0.0, n=N_):
    return (np.abs(X - HX - .5) / (RX - k)) ** n + (np.abs(Z - HZ - .5) / (RZ - k)) ** n <= 1


def kap(X, Y, Z, k=0.0):
    """The hood: a soft cap over the house, leaning back, with a flaring hem."""
    h = Y - (WH - 1)
    cz = HZ + .5 - 2.2 * np.clip(h / 12.5, 0, 1) ** 1.4
    f = np.sqrt(np.clip(1 - np.clip(h / (12.4 - k), 0, 1) ** 2.2, 0, 1))
    uit = np.where(h < 2, 1.9 - .4 * h, 1.1)
    rx, rz = np.maximum(.4, (RX + uit - k) * f), np.maximum(.4, (RZ + uit - k) * f)
    return (h >= 0) & (h < 12.4 - k) & ((np.abs(X - HX - .5) / rx) ** 2.6 + (np.abs(Z - cz) / rz) ** 2.6 <= 1)


def buisvorm(pts, r):
    """Mask of a tube through pts with radii r."""
    pts = np.asarray(pts, float)

    def fn(X, Y, Z):
        m = np.zeros(np.shape(X), bool)
        for i in range(len(pts) - 1):
            p, d = pts[i], pts[i + 1] - pts[i]
            t = np.clip(((X - p[0]) * d[0] + (Y - p[1]) * d[1] + (Z - p[2]) * d[2]) / (d @ d), 0, 1)
            m |= (X - p[0] - t * d[0]) ** 2 + (Y - p[1] - t * d[1]) ** 2 + (Z - p[2] - t * d[2]) ** 2 <= (r[i] + (r[i + 1] - r[i]) * t) ** 2
        return m
    return fn


def huis(W):
    b = (HX - 13, 0, HZ - 12, HX + 13, WH + 14, HZ + 13)
    W.vorm(HX - 12, -3, HZ - 10, HX + 12, -1, HZ + 10, lambda X, Y, Z: ov(X, Z, -.4), Mix(("mossy_cobblestone", 3), ("cobblestone", 3), ("stone_bricks", 2), seed=2))
    H.vorm(W, HX - 12, 0, HZ - 10, HX + 12, WH, HZ + 10, lambda X, Y, Z: ov(X, Z), VAN, vol=Mix(("guhs:pleister_vanille", 7), ("guhs:pleister_boter", 1), seed=3, vlek=4))
    W.vorm(HX - 12, 0, HZ - 10, HX + 12, 0, HZ + 10, lambda X, Y, Z: ov(X, Z), Mix(("mossy_cobblestone", 2), ("cobblestone", 3), ("stone_bricks", 2), seed=2))
    # hood: red outside, cream inside
    H.vorm(W, *b, kap, ROOD)
    W.vorm(*b, lambda X, Y, Z: kap(X, Y, Z, 1.2) & (Y > WH), "guhs:campingmarkt_tentdoek_creme")
    W.vorm(*b, lambda X, Y, Z: kap(X, Y, Z) & (Y < WH) & (Y > WH - 1), "white_wool")          # fur hem
    for x in range(HX - 13, HX + 14):                    # scallops under the hem
        for z in range(HZ - 12, HZ + 13):
            if W.get(x, WH - 1, z) == "minecraft:white_wool" and W.leeg(x, WH - 2, z) and (x + z) % 3 != 0:
                W.zet(x, WH - 2, z, plaat("smooth_quartz", "top"))
    # hollow
    binnen = lambda X, Z: ov(X, Z, 1.9, 5.0)
    W.vorm(HX - 12, 0, HZ - 10, HX + 12, WH - 1, HZ + 10, lambda X, Y, Z: binnen(X, Z), None)
    W.vorm(*b, lambda X, Y, Z: kap(X, Y, Z, 2.2) & binnen(X, Z) & (Y >= WH - 1), None)
    W.vorm(HX - 12, -1, HZ - 10, HX + 12, -1, HZ + 10, lambda X, Y, Z: ov(X, Z, 1.0), Mix(("spruce_planks", 4), ("oak_planks", 2), seed=3))
    # inner walls: wainscot, flowered wallpaper, picture rail
    for x in range(HX - 10, HX + 11):
        for z in range(HZ - 9, HZ + 10):
            if binnen(np.float64(x + .5), np.float64(z + .5)):
                continue
            if any(binnen(np.float64(x + dx + .5), np.float64(z + dz + .5)) for dx in (-1, 0, 1) for dz in (-1, 0, 1)):
                W.zet(x, 0, z, "stripped_spruce_log[axis=y]")
                W.zet(x, 1, z, "spruce_planks")
                W.zet(x, 2, z, "guhs:pleister_roze")
                W.zet(x, 3, z, "guhs:pleister_roze")
                W.zet(x, 4, z, "stripped_spruce_log[axis=%s]" % ("x" if abs(z - HZ) > 5 else "z"))
    # timber posts outside
    for (x, z) in ((-10, HZ - 4), (-10, HZ + 4), (10, HZ - 4), (10, HZ + 4), (-5, HZ - 8), (5, HZ - 8), (0, HZ - 8)):
        W.vul(x, 1, z, x, WH - 2, z, "dark_oak_log[axis=y]")
    # beams under the hood
    for z in (HZ - 4, HZ, HZ + 4):
        W.vorm(HX - 10, WH + 1, z, HX + 10, WH + 1, z, lambda X, Y, Z: binnen(X, Z) & kap(X, Y, Z, 1.8), "stripped_dark_oak_log[axis=x]", keep=True)
    W.vul(HX, WH + 1, HZ - 6, HX, WH + 1, HZ + 6, "stripped_dark_oak_log[axis=z]", keep=True)
    # tip of the hood: folds back, with a pompom
    H.vorm(W, HX - 6, WH + 7, HZ - 13, HX + 8, WH + 15, HZ + 2, buisvorm([(HX + .5, WH + 9, HZ - 1.5), (HX + .8, WH + 12.0, HZ - 4.4), (HX + 1.8, WH + 12.4, HZ - 7.6), (HX + 3.0, WH + 10.4, HZ - 10.0), (HX + 3.6, WH + 8.4, HZ - 10.6)], [4.6, 3.2, 2.4, 1.8, 1.3]), ROOD, keep=True)
    H.vorm(W, HX + 1, WH + 4, HZ - 13, HX + 6, WH + 10, HZ - 8, lambda X, Y, Z: (X - HX - 3.6) ** 2 + (Y - WH - 7.0) ** 2 + (Z - HZ + 10.8) ** 2 < 3.6, BONT, vol="white_wool")


def gezicht(W):
    """The face in the front: attic windows as eyes, nose, cheeks, fur round it, a bow under the chin, the door below."""
    # flat face plate, hollow behind it belongs to the room
    W.vul(HX - 6, WH - 1, ZF - 1, HX + 6, WH + 4, ZF, "guhs:pleister_vanille")
    W.vul(HX - 6, WH - 1, ZF - 2, HX + 6, WH + 5, ZF - 2, "guhs:campingmarkt_tentdoek_creme")
    ring = lambda X, Y: np.hypot((X - HX - .5) / 1.18, Y - WH - 1.0)
    W.vorm(HX - 11, WH - 1, ZF + 1, HX + 11, WH + 12, ZF + 5, lambda X, Y, Z: ring(X, Y) < 6.4, None)
    W.vorm(HX - 8, WH - 1, ZF, HX + 8, WH + 8, ZF, lambda X, Y, Z: ring(X, Y) < 6.0, "guhs:pleister_vanille")
    W.vorm(HX - 8, WH + 5, ZF - 2, HX + 8, WH + 8, ZF - 1, lambda X, Y, Z: ring(X, Y) < 7.4, "guhs:campingmarkt_tentdoek_creme", keep=True)
    H.vorm(W, HX - 11, WH - 1, ZF - 1, HX + 11, WH + 9, ZF, lambda X, Y, Z: (ring(X, Y) > 5.9) & (ring(X, Y) < 7.8), ROOD, keep=True)
    H.vorm(W, HX - 11, WH - 1, ZF + 1, HX + 11, WH + 8, ZF + 1, lambda X, Y, Z: (ring(X, Y) > 5.0) & (ring(X, Y) < 6.6), BONT)
    for q in (-1, 1):
        ex, ey = HX + q * 3, WH + 1
        W.vul(ex - 2, ey - 1, ZF, ex + 2, ey + 1, ZF, "stripped_dark_oak_log[axis=y]")
        W.vul(ex - 1, ey - 2, ZF, ex + 1, ey + 2, ZF, "stripped_dark_oak_log[axis=x]")
        for z in (ZF, ZF - 1):
            W.vul(ex - 1, ey - 1, z, ex + 1, ey + 1, z, "light_blue_stained_glass")
        W.vul(ex - 1, ey - 1, ZF - 2, ex + 1, ey + 1, ZF - 2, None)
        W.vul(ex, ey - 1, ZF, ex, ey, ZF, "black_concrete")
        W.zet(ex - 1, ey + 1, ZF, "white_concrete")
        for d in (-1, 1):                                # lashes: two little steps above each eye
            W.zet(ex + d * 2, ey + 2, ZF, "stripped_dark_oak_log[axis=y]")
        W.vul(HX + q * 5, WH - 1, ZF, HX + q * 6, WH - 1, ZF, "pink_concrete")
    W.zet(HX, WH, ZF, "guhs:pleister_framboos")
    W.zet(HX, WH, ZF + 1, "guhs:pleister_framboos_trap[facing=north,half=top,shape=straight,waterlogged=false]")
    W.vul(HX - 1, WH - 1, ZF, HX + 1, WH - 1, ZF, "guhs:pleister_framboos")
    # front wall below the face: straight, door in the middle, windows beside it
    W.vul(HX - 7, 0, ZF - 1, HX + 7, 0, ZF, Mix(("cobblestone", 3), ("mossy_cobblestone", 2), ("stone_bricks", 2), seed=2))
    W.vul(HX - 7, 1, ZF - 1, HX + 7, WH - 2, ZF, "guhs:pleister_vanille")
    W.vul(HX - 7, 1, ZF - 1, HX + 7, 1, ZF - 1, "spruce_planks")
    W.vul(HX - 7, 2, ZF - 1, HX + 7, WH - 2, ZF - 1, "guhs:pleister_roze")
    for x in (-7, -2, 2, 7):
        W.vul(HX + x, 0, ZF, HX + x, WH - 2, ZF, "dark_oak_log[axis=y]")
    W.vul(HX - 1, 0, ZF - 1, HX + 1, 2, ZF, None)
    W.vul(HX - 2, 3, ZF, HX + 2, 3, ZF, "dark_oak_log[axis=x]")
    W.vul(HX - 1, 3, ZF - 1, HX + 1, 3, ZF - 1, "spruce_planks")
    for q in (-1, 1):                                    # wide open doors: the leaves stand against the frame
        for k, hf in ((0, "lower"), (1, "upper")):
            W.zet(HX + q, k, ZF, "mangrove_door[facing=north,half=%s,hinge=%s,open=true,powered=false]" % (hf, "left" if q < 0 else "right"))
        W.zet(HX + q, 2, ZF, trap("dark_oak", "west" if q < 0 else "east", "top"))
        for a in (4, 5):
            W.vul(HX + q * a, 1, ZF - 1, HX + q * a, 2, ZF, "yellow_stained_glass")
        W.zet(HX + q * 3, 1, ZF + 1, luik("dark_oak", "south"))
        W.zet(HX + q * 6, 1, ZF + 1, luik("dark_oak", "south"))
        for a in (4, 5):                                 # flower boxes on the ground
            W.zet(HX + q * a, 0, ZF + 1, "dirt")
            W.zet(HX + q * a, 1, ZF + 1, ("poppy", "red_tulip", "azure_bluet", "oxeye_daisy")[(a + q) % 4])
            W.zet(HX + q * a, 0, ZF + 2, luik("spruce", "south"))
        W.zet(HX + q * 3, 0, ZF + 1, "spruce_planks")
        W.zet(HX + q * 6, 0, ZF + 1, "spruce_planks")
        W.zet(HX + q * 3, 1, ZF + 1, lantaarn())
    W.vul(HX - 1, -1, ZF - 1, HX + 1, -1, ZF + 1, "spruce_planks")
    # the bow: two loops, a knot, ribbons along the chin and two ends beside the door
    W.vul(HX - 7, WH - 3, ZF + 1, HX + 7, WH - 2, ZF + 3, None)
    R_, RT = "guhs:campingmarkt_tentdoek_rood", "guhs:campingmarkt_tentdoek_rood_trap"
    yb = WH - 2
    for q in (-1, 1):
        uit, in_ = ("east", "west") if q > 0 else ("west", "east")
        W.zet(HX + q, yb, ZF + 1, R_)
        W.vul(HX + q * 2, yb, ZF + 1, HX + q * 4, yb, ZF + 1, R_)
        W.zet(HX + q * 2, yb + 1, ZF + 1, trap(RT, uit, "bottom"))
        W.zet(HX + q * 3, yb + 1, ZF + 1, R_)
        W.zet(HX + q * 4, yb + 1, ZF + 1, trap(RT, in_, "bottom"))
        W.zet(HX + q * 2, yb - 1, ZF + 1, trap(RT, in_, "top"))
        W.zet(HX + q * 3, yb - 1, ZF + 1, trap(RT, uit, "top"))
        W.zet(HX + q * 4, yb - 1, ZF + 1, trap(RT, in_, "top"))
        W.zet(HX + q * 2, yb - 2, ZF + 1, plaat("guhs:campingmarkt_tentdoek_rood_plaat", "top"))
        for a in range(5, 9):                            # ribbon along the chin to the hem
            W.zet(HX + q * a, yb, ZF + 1, plaat("guhs:campingmarkt_tentdoek_rood_plaat", "top"), keep=True)
    W.zet(HX, yb, ZF + 1, "red_concrete")
    W.zet(HX, yb + 1, ZF + 1, plaat("guhs:campingmarkt_tentdoek_rood_plaat", "bottom"))


def schoorsteen(W):
    cx, cz = HX - 6, HZ - 4
    W.vul(cx - 1, WH + 1, cz - 1, cx, WH + 10, cz, Mix(("bricks", 5), ("granite", 1), seed=1), keep=True)
    for k in range(9):
        for (a, b) in ((cx - 1, cz - 1), (cx, cz - 1), (cx - 1, cz), (cx, cz)):
            W.zet(a, WH + 2 + k, b, "bricks" if hash3(a, k, b) > .2 else "granite")
    KW = H.Fam("smooth_quartz")
    for k in range(3):                                   # a stack of soup bowls
        y0 = WH + 11 + k * 2
        H.vorm(W, cx - 4, y0, cz - 4, cx + 4, y0 + 1, cz + 4, lambda X, Y, Z: np.hypot(X - cx, Z - cz) < 1.3 + (Y - y0) * .75, KW)
    W.vul(cx - 1, WH + 16, cz - 1, cx, WH + 16, cz, "resin_block")
    W.zet(cx - 1, WH + 17, cz - 1, "campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]")


def interieur(W):
    y = 0
    # --- the wolf's corner: free floor 5 x 6 against the north wall (his bed is part of his model, scale 1.7)
    W.vul(1, -1, HZ - 6, 5, -1, HZ - 1, "stripped_spruce_log[axis=x]")
    for (x, z) in ((0, HZ - 6), (6, HZ - 6)):
        W.zet(x, 0, z, "barrel[facing=up,open=false]")
        W.zet(x, 1, z, ("candle[candles=3,lit=true,waterlogged=false]", "flower_pot")[x > 3])
    W.zet(0, 0, HZ - 5, "barrel[facing=south,open=false]")                  # stack of empty bowls
    W.zet(0, 1, HZ - 5, "decorated_pot[cracked=false,facing=north,waterlogged=false]")
    for x in (1, 5):                                     # canopy posts and curtain
        W.vul(x, 3, HZ - 6, x, 4, HZ - 6, "guhs:campingmarkt_tentdoek_rood", keep=True)
    W.vul(1, 4, HZ - 6, 5, 4, HZ - 6, trap("guhs:campingmarkt_tentdoek_rood_trap", "north", "top"))
    W.anker("z9_wolfbed", 3, 0, HZ - 4, 0, "De Wolf in bed (model met bed, schaal ~1,7; vrij vak 5 x 6)")
    W.anker("z9_oma_strook_bed", 3, 0, HZ - 6, 0, "strookje onder het bed van de wolf")
    W.anker("z9_oma_wolfpraat", 3, 0, HZ, 180, "hier sta je aan het voeteneind")
    # --- soup kettle on the left, with a step and a ladle
    kx, kz = -5, HZ - 2
    W.zet(kx, 0, kz, "campfire[facing=south,lit=true,signal_fire=false,waterlogged=false]")
    for (a, b) in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
        W.zet(kx + a, 0, kz + b, "polished_blackstone_wall")
    W.vul(kx - 1, -1, kz - 1, kx + 1, -1, kz + 1, "bricks")
    W.vul(kx - 1, 1, kz - 1, kx + 1, 1, kz + 1, "polished_blackstone")
    for f, (dx, dz) in RICHT.items():
        W.zet(kx + dx * 2, 1, kz + dz * 2, trap("polished_blackstone", {"north": "south", "south": "north", "east": "west", "west": "east"}[f], "top"))
        for s in (-1, 0, 1):
            W.zet(kx + dx * 2 + dz * s, 2, kz + dz * 2 + dx * s, "polished_blackstone")
    W.vul(kx - 1, 2, kz - 1, kx + 1, 2, kz + 1, "resin_block")
    W.zet(kx, 2, kz, "honey_block")
    W.zet(kx + 1, 3, kz - 1, "spruce_fence")             # ladle
    W.zet(kx + 1, 4, kz - 1, "spruce_fence")
    for b in (-1, 0, 1):                                 # steps to the rim (half steps)
        W.zet(kx + b, 0, kz + 4, plaat("spruce"))
        W.zet(kx + b, 0, kz + 3, "spruce_planks")
    W.anker("z9_oma_soep", kx, 1, kz + 3, 180, "soep koken (z9:soep): op het trapje bij de ketel")
    # --- ingredients: a counter along the west wall and shelves in the north-west corner
    for k, m in enumerate(("composter[level=6]", "pumpkin", "barrel[facing=up,open=false]", "melon", "hay_block[axis=y]")):
        z = HZ + 2 + k if k < 4 else HZ - 6
        if k < 4:
            W.zet(-8, 0, z, m)
    for k, m in enumerate(("potted_red_mushroom", None, "cake[bites=2]", None)):
        if m:
            W.zet(-8, 1, HZ + 2 + k, m)
    for x in range(-7, -1):                              # two wall shelves with pots (north wall)
        W.zet(x, 2, HZ - 6, plaat("spruce", "top"))
        m = ("potted_red_mushroom", "flower_pot", "candle[candles=2,lit=true,waterlogged=false]", "potted_fern", "flower_pot", "potted_dandelion")[(x + 7) % 6]
        W.zet(x, 3, HZ - 6, m)
    for k, (x, m) in enumerate(((-7, "barrel[facing=south,open=false]"), (-6, "bookshelf"), (-3, "barrel[facing=south,open=false]"), (-2, "smoker[facing=south,lit=false]"))):
        W.zet(x, 0, HZ - 6, m)
    for k, (x, z) in enumerate(((-7, HZ + 2), (-7, HZ + 3), (-7, HZ + 4), (-7, HZ + 5), (-3, HZ - 5))):
        W.anker("z9_oma_ingredient_%d" % (k + 1), x, 0, z, 90 if k < 4 else 180, ("wortels", "pompoen", "uien", "meloen", "kruiden")[k])
    # --- oma's corner: fireplace on the east wall, chair, loom, wool
    N.haard(W, 8, 0, HZ + 1, "west", "bricks", 4, 3)
    W.zet(8, 2, HZ + 1, "bricks")
    W.zet(6, 0, HZ + 4, trap("cherry", "south"))
    W.zet(8, 0, HZ + 5, "loom[facing=west]")
    W.zet(8, 0, HZ + 4, "pink_wool")
    W.zet(8, 1, HZ + 4, "yellow_carpet")
    W.zet(8, 0, HZ - 2, "bookshelf")
    W.zet(8, 1, HZ - 2, "potted_red_tulip")
    W.zet(8, 0, HZ - 3, "barrel[facing=west,open=false]")
    W.zet(8, 1, HZ - 3, "cake[bites=0]")
    # rugs, lights, portraits
    W.omw(HX + .5, HZ + 2.5, 0, [2.9], "white_carpet", keep=True)
    W.omw(HX + .5, HZ + 2.5, 0, [2.2], "red_carpet")
    W.zet(HX, 0, HZ + 2, "pink_carpet")
    W.vul(3, 0, HZ + 1, 5, 0, HZ + 1, "pink_carpet", keep=True)
    for (x, z) in ((-4, HZ + 4), (4, HZ + 4), (5, HZ - 1)):
        for yy in range(WH + 8, 3, -1):
            if W.leeg(x, yy, z) and not W.leeg(x, yy + 1, z):
                for q in range(yy, 3, -1):
                    W.zet(x, q, z, H.KETTING)
                W.zet(x, 4, z, H.HANG)
                break
    W.bord(-1, 3, HZ - 6, ["", "Dagsoep:", "gisteren", "ook al"], "spruce", muur="south")
    for (x, z) in ((-9, HZ - 1), (-9, HZ), (9, HZ - 3), (9, HZ - 2)):    # side windows
        if not W.leeg(x, 2, z):
            for a in (x, x + (1 if x > 0 else -1), x - (1 if x > 0 else -1)):
                if not W.leeg(a, 2, z):
                    W.zet(a, 2, z, "yellow_stained_glass")
                    W.zet(a, 3, z, "yellow_stained_glass")
    W.anker("z9_oma", HX, 0, HZ + 4, 180, "het omahuisje (plek, binnen)")
    W.anker("z9_oma_schommelstoel", 5, 0, HZ + 3, 270, "oma's stoel bij de haard (voor als ze binnen is)")
    W.deurregel("z9_oma_deur", HX, 0, ZF, "openslaande deuren van het omahuisje (staan open)")


def dichtst(pts, x, z):
    return min(math.hypot(x + .5 - p[0], z + .5 - p[1]) for p in pts)


def taart(W, x, z, s):
    """A crumb of cake as a block deco beside the path: s 1..3."""
    if s == 1:
        W.zet(x, 0, z, "guhs:pleister_roze_plaat[type=bottom,waterlogged=false]")
    elif s == 2:
        W.zet(x, 0, z, "cake[bites=3]")
    else:
        W.zet(x, 0, z, "smooth_sandstone")
        W.zet(x, 1, z, "guhs:pleister_roze_plaat[type=bottom,waterlogged=false]")
        W.zet(x + 1, 0, z, trap("smooth_sandstone", "west"))


def erf(W):
    PADM = Mix(("packed_mud", 4), ("mud_bricks", 2), ("coarse_dirt", 2), ("gravel", 1), seed=10)
    sp = [tuple(p) for p in H.spline(PAD_, 1.0)]
    # forest floor: real ground inside the circle, frayed edge
    sl, x, y, z = W.box(-31, -1, -22, 31, -1, 31)
    d = np.hypot(x, z) + 2.2 * vnoise(x, z, 7, 5)
    W.put(sl, d < 28.5, "grass_block[snowy=false]", x, y, z)
    bos = (d < 28) & (vnoise(x, z, 9, 8) > .12) & ~((np.abs(x) < 14) & (z > -18) & (z < 13))
    W.put(sl, bos, Mix(("podzol[snowy=false]", 4), ("moss_block", 3), ("coarse_dirt", 1), seed=4, vlek=3), x, y, z)
    W.vorm(HX - 12, -1, HZ - 10, HX + 12, -1, HZ + 10, lambda X, Y, Z: ov(X, Z, -.4), Mix(("mossy_cobblestone", 3), ("cobblestone", 3), ("stone_bricks", 2), seed=2))
    W.vorm(HX - 12, -1, HZ - 10, HX + 12, -1, HZ + 10, lambda X, Y, Z: ov(X, Z, 1.0), Mix(("spruce_planks", 4), ("oak_planks", 2), seed=3))
    H.pad(W, sp, 3.4, PADM)
    H.pad(W, [(.5, 5), (-6, 7), (-9, 8)], 2.4, PADM)                        # to the soup garden
    W.vul(HX - 1, -1, ZF - 1, HX + 1, -1, ZF + 1, "spruce_planks")
    # picket fence round the yard (gates south and to the garden stay open)
    for a in range(-13, 14):
        if not (-2 <= a <= 3):
            W.zet(a, 0, 11, "birch_fence")
    for b in range(-3, 11):
        for a in (-13, 13):
            W.zet(a, 0, b, "birch_fence")
    for a in (-2, 4):
        W.zet(a, 0, 11, "birch_fence")
        W.zet(a, 1, 11, lantaarn())
    for b in range(-14, 12):                              # where the path leaves the yard
        for a in (-13, 13):
            if dichtst(sp, a, b) < 2.6 and W.get(a, 0, b).endswith("birch_fence"):
                W.zet(a, 0, b, None)
    for a in range(-13, 14):
        if dichtst(sp, a, 11) < 2.6 and "fence" in W.get(a, 0, 11):
            W.zet(a, 0, 11, None)
            W.zet(a, 1, 11, None)
    # soup garden: beds with water in between, a scarecrow
    for x in range(-12, -5):
        for z in range(4, 11):
            if 4 <= z <= 5 or 9 <= z <= 10:
                wat = x == -9
                W.zet(x, -1, z, "water[level=0]" if wat and z in (4, 10) else "farmland[moisture=7]")
                W.zet(x, 0, z, None if wat and z in (4, 10) else ("carrots[age=7]", "potatoes[age=7]", "beetroots[age=3]", "carrots[age=5]")[(x + z) % 4])
                if wat and z in (4, 10):
                    W.zet(x, -2, z, "dirt")
                    W.zet(x, 0, z, plaat("spruce"))
    W.vul(-12, 0, 7, -12, 1, 7, "spruce_fence")
    W.zet(-12, 2, 7, "carved_pumpkin[facing=east]")
    W.zet(-12, 0, 8, "composter[level=4]")
    W.zet(-6, 0, 3, "pumpkin")
    W.zet(-7, 0, 3, "barrel[facing=up,open=false]")
    W.anker("z9_stamppot", -8, 0, 7, 270, "Oma Stamppot in de soeptuin")
    W.anker("z9_oma_soeptuin", -6, 0, 7, 90, "soeptuin")
    W.anker("z9_oma_strook_tuin", -10, 0, 7, 0, "strookje in de soeptuin")
    W.bord(-5, 0, 10, ["", "Soeptuin", "niet snoepen", "(wel proeven)"], "spruce", rot=0)
    # washing line with nightcaps, Kiek's camera
    for z in (2, 8):
        W.vul(11, 0, z, 11, 2, z, "spruce_fence")
    W.vul(11, 2, 3, 11, 2, 7, "guhs:vw_waslijn[axis=z]")
    W.vul(7, 0, 9, 7, 1, 9, "spruce_fence")
    W.zet(7, 2, 9, "observer[facing=north,powered=false]")
    W.anker("z9_kiek", 7, 0, 10, 180, "Jager Kiek met zijn fotocamera")
    W.anker("z9_oma_groepsfoto", 5, 0, 5, 0, "hier staat iedereen voor de groepsfoto")
    W.anker("z9_roodguhpje", 4, 0, 13, 180, "Roodguhpje op het bospad bij het huisje")
    W.anker("z9_oma_ingang", -3, 0, 29, 180, "bospad komt de cirkel in (bos9 sluit hier aan)")
    W.bord(5, 0, 12, ["", "Oma is even", "niet zichzelf", ""], "spruce", rot=0)
    W.anker("z9_oma_slotbord", -5, 0, 14, 0, "hier komt het slotbord (vr_z9_slotbord), kijkt naar het zuiden")
    H.decoranker(W, 0, -28, 20, ["zon", "wolk", "twee hoge dennen extra"])
    # crumbs beside the path, bigger and bigger towards the house
    n = len(sp)
    for k, t in enumerate((.10, .22, .34, .46, .58, .70, .80)):
        (x0, z0), (x1, z1) = sp[int(t * n)], sp[int(t * n) + 1]
        dx, dz = x1 - x0, z1 - z0
        l = math.hypot(dx, dz) or 1
        s = 1 if k % 2 else -1
        x, z = math.floor(x0 - dz / l * 2.6 * s), math.floor(z0 + dx / l * 2.6 * s)
        if W.leeg(x, 0, z):
            taart(W, x, z, 1 if k < 3 else 2 if k < 5 else 3)
    # trees
    rng = np.random.RandomState(11)
    vrij = [a["p"] for a in W.ankers.values()]
    staan = []
    for _ in range(3000):
        x, z = int(rng.randint(-27, 28)), int(rng.randint(-20, 28))
        r = math.hypot(x, z)
        if r > 26.5 or (abs(x) < 15.5 and -21 < z < 13.5) or dichtst(sp, x, z) < 3.4 or (z < -14 and r > 22) or (z > 10 and -11 < x < 10):
            continue
        if any(math.hypot(x - a, z - b) < 4.3 for (a, b) in staan) or any(abs(x + W.d[0] - p[0]) < 3 and abs(z + W.d[2] - p[2]) < 3 for p in vrij):
            continue
        soort = ("oak", "spruce", "birch", "oak", "spruce")[rng.randint(5)]
        gr = 2.5 if r > 23 else 3.0
        W.zet(x, -1, z, "dirt")
        if soort == "spruce":
            H.spar(W, x, z, int(rng.randint(8, 12)), 2.7)
        else:
            F.boom(W, x, 0, z, soort, int(rng.randint(6, 8)), gr, 5)
        staan.append((x, z))
        if len(staan) >= 40:
            break
    # leaves never hang into the path
    for (a, b) in sp:
        for x in range(math.floor(a) - 2, math.floor(a) + 3):
            for z in range(math.floor(b) - 2, math.floor(b) + 3):
                for yy in range(0, 4):
                    if "leaves" in W.get(x, yy, z):
                        W.zet(x, yy, z, None)
    # undergrowth
    for _ in range(900):
        x, z = int(rng.randint(-28, 29)), int(rng.randint(-20, 29))
        if math.hypot(x, z) > 27.5 or not W.leeg(x, 0, z) or dichtst(sp, x, z) < 2.2 or any(abs(x + W.d[0] - p[0]) < 2 and abs(z + W.d[2] - p[2]) < 2 for p in vrij):
            continue
        g = W.get(x, -1, z).split("[")[0].split(":")[1]
        if g in ("grass_block", "podzol", "moss_block"):
            yd = abs(x) < 13 and z < 11
            q = rng.rand()
            W.zet(x, 0, z, ("short_grass", "short_grass", "oxeye_daisy", "poppy", "azure_bluet")[int(q * 4.99)] if yd else ("fern", "fern", "short_grass", "red_mushroom", "brown_mushroom", "lily_of_the_valley", "fern", "short_grass")[int(q * 7.99)])
    for (x, z) in ((-20, 6), (20, 4), (-18, 20), (21, 18), (-23, -8), (22, -9)):
        if W.leeg(x, 0, z) and W.leeg(x, 1, z):
            F.struik(W, x, 0, z, 1.3, "oak")


def bouw(W, x=0, y=84, z=0):
    W = W.verschoven(x, y, z)
    voor = set(W.ankers)
    huis(W)
    gezicht(W)
    schoorsteen(W)
    interieur(W)
    erf(W)
    H.hernoem(W, voor, "06", "oma")
    return W


BINNEN = dict(amb=(1.15, 1.02, .9), zonkl=(.5, .45, .4))
FOTO = dict(buiten=dict(pos=(-15, 14, 36), kijk=(0, 6, -3), fov=58), oog=dict(pos=(9, 2.0, 18), kijk=(0, 5, -4), fov=74), binnen=dict(pos=(.5, 3.2, HZ + 7.2), kijk=(.5, 1.6, HZ - 4), fov=92, licht=BINNEN),
            bos=dict(pos=(0, 2.2, 28.5), kijk=(12, 2.5, 14), fov=78), achter=dict(pos=(26, 18, -32), kijk=(2, 8, -8), fov=56), boven=dict(pos=(0, 44, 26), kijk=(0, 0, 0), fov=62), west=dict(pos=(6.5, 2.6, HZ + 3.5), kijk=(-8, 1.2, HZ - 2), fov=88, licht=BINNEN))

if __name__ == "__main__":
    H.hoofd("06", bouw, FOTO, DOOS, HOOG, [(-3, 0, 29)])
