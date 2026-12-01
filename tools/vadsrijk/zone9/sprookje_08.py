"""Zone 9, tale 08 De Kikkerblub: the giant frog head (variant B) with the well in its throat, the lily-leaf throne and the ball cellar.

Local coordinates: (0, 0, 0) = middle of the circle (radius 34), y 0 = feet on the field; the front is the SOUTH.
Route: south field - jetty - throne leaf - landing leaf - tongue (half steps) - mouth - ring stair round the well shaft - bridge - stair
along the cellar wall - cellar floor (20 under the field). DIEP: the build reaches 25 below the field.
python sprookje_08.py [keur] [foto] [klad] [tegels]
"""
import numpy as np

import kit9b as Z
from kit9b import A, F, B, N, Mix, hash3, trap, plaat, stam, luik, lantaarn, PI, BLAD, HANG, KETTING, VAT, KANDEL, WATER, blad, dek, vijver, oever, struik, math, baan

STRAAL = 34
DOOS = (-30, -33, 33, 34)
DIEP, HOOG = 27, 32
TALE = "z9_08_"
DZ = -3                                                   # the render's own zero lies 3 north of the circle's middle

HUID = Mix(("guhs:pleister_salie", 7), ("guhs:pastelbaksteen_salie", 2), seed=3, vlek=5)
STIP = Mix(("guhs:dakpan_mint", 3), ("guhs:pastelbaksteen_pistache", 1), seed=5)
BUIK = Mix(("guhs:pleister_vanille", 4), ("guhs:pleister_boter", 2), seed=4, vlek=4)
BOL = Mix(("gold_block", 5), ("yellow_concrete", 1), ("raw_gold_block", 1), seed=3)
KEI = Mix(("mossy_cobblestone", 4), ("mossy_stone_bricks", 3), ("stone_bricks", 2), ("cobblestone", 2), seed=4)
ROTS = Mix(("stone", 3), ("mossy_cobblestone", 3), ("cobblestone", 2), ("tuff", 2), ("moss_block", 2), ("rooted_dirt", 1.2), seed=4, vlek=5)
VLEES = Mix(("red_terracotta", 3), ("pink_terracotta", 2), ("red_nether_bricks", .6), seed=3, vlek=3)
TONG, TONGP = "guhs:campingmarkt_tentdoek_rood", plaat("guhs:campingmarkt_tentdoek_rood_plaat")
TRAPM, TRAPP = Mix(("mossy_stone_bricks", 2), ("stone_bricks", 2), seed=2), plaat("mossy_stone_brick")

KX, KZ = -3.5, -12.5                                      # head
PX, PZ = -3.5, -14.7                                      # well / cellar middle
KELDER = -20                                              # feet in the cellar
R_G = 15.4


def terrein(X, Z_, h, water, x, y, z):
    """Flat field (X, Z_ = block middles, h = feet height). Water and cellar are dug by bouw."""
    return Z.vlak_cirkel(X, Z_, h, water, x, y, z, STRAAL)


def decor(W):
    """Fixed scenery (blocks); sun with its stalk opens per player (W.beweging)."""
    p = Z.Plaat(52, 34).heuvels("guhs:pastelbaksteen_aqua", (16, 22, 14, 20, 15), 12)
    Z.boog(W, p, STRAAL - 1, steun=1)
    Z.klap(W, "08", "zon op een steel", 52, STRAAL - 1, 34, 46, 18, 16, "zon")
    p = Z.Plaat(46, 26)
    for a in range(2, 46, 4):
        h = 9 + (a * 7) % 8
        p.vak(a, 0, a, h, "lime_concrete").vak(a - 1, h, a + 1, h + 5, "brown_concrete")
    p.vak(0, 0, 45, 5, "green_terracotta")
    Z.boog(W, p, STRAAL - 5)


def kop(W):
    x, z = KX, KZ
    vast = F._nietlucht
    W.bol(x, 5.0, z, 14, HUID, ry=10.2, rz=9.6, ymin=-4)
    W.bol(x, 1.0, z + 1.0, 13.2, BUIK, ry=6, rz=10.0, ymin=-4, ymax=1)
    bx = (x - 15, 0, z - 11, x + 15, 17, z + 11)
    for (i, j, r) in ((-9, 8.5, 1.5), (8.5, 10.5, 1.8), (11.8, 6, 1.3), (-12, 5, 1.6)):
        W.vorm(*bx, lambda X, Y, Z_, i=i, j=j, r=r: (np.hypot(X - x - i, Y - j) < r) & (Z_ > z), STIP, alleen=vast(W))
    for q in (-1, 1):
        W.vorm(*bx, lambda X, Y, Z_, q=q: (np.hypot((X - x - q * 10.6) / 1.35, Y - 5.4) < 1.5) & (Z_ > z), "pink_concrete_powder" if False else "pink_concrete", alleen=vast(W))
        W.vorm(*bx, lambda X, Y, Z_, q=q: (np.hypot(X - x - q * 1.8, Y - 9.9) < .8) & (Z_ > z + 5), "guhs:dakpan_mint", alleen=vast(W))
    # mouth
    bek = lambda X, Y, m=0: ((X - x) / (9.4 - m)) ** 2 + ((Y - 1.2) / (5.6 - m)) ** 2 < 1
    W.vorm(x - 12, -1, z - 4, x + 12, 8, z + 12, lambda X, Y, Z_: bek(X, Y, -1.0) & (Z_ > z + 1), "guhs:dakpan_mint", alleen=vast(W))
    W.vorm(x - 12, -1, z - 7, x + 12, 8, z + 13, lambda X, Y, Z_: bek(X, Y, -1.2) & (Z_ < z + 5.5), VLEES, alleen=vast(W))
    W.vorm(x - 12, 0, z - 6, x + 12, 8, z + 13, lambda X, Y, Z_: bek(X, Y) & (((X - x) / 9.6) ** 2 + ((Z_ - z - 9) / 13.5) ** 2 < 1), None)
    W.vorm(x - 12, -1, z - 6, x + 12, -1, z + 8, lambda X, Y, Z_: np.abs(X - x) < 9.4, Mix(("red_terracotta", 2), ("pink_terracotta", 3), seed=4, vlek=3), alleen=vast(W))
    # eyes
    for q in (-1, 1):
        ex, ey, ez = x + q * 7.4, 14.2, z + 2.0
        W.bol(ex, ey - 1, ez - .3, 4.7, HUID, ry=4.6, rz=4.4)
        W.bol(ex, ey, ez + 1.0, 3.9, "white_concrete", rz=4.0)
        oog = (ex - 5, ey - 5, ez + 2, ex + 5, ey + 5, ez + 7)
        for (rr, m) in ((3.0, "light_blue_concrete"), (2.1, "black_concrete")):
            W.vorm(*oog, lambda X, Y, Z_, rr=rr: np.hypot(X - ex, Y - ey + .3) < rr, m, alleen=vast(W))
        W.vorm(*oog, lambda X, Y, Z_: np.hypot(X - ex + 1.0, Y - ey - 1.2) < 1.15, "white_concrete", alleen=vast(W))
        W.vorm(ex - 5, ey + 2, ez - 5, ex + 5, ey + 5, ez + 7, lambda X, Y, Z_: ((X - ex) / 4.5) ** 2 + ((Y - ey) / 4.5) ** 2 + ((Z_ - ez - .6) / 4.6) ** 2 < 1, HUID)
        # gills
        for k, (h, l_) in enumerate(((11, 6.0), (7.4, 8.0), (3.6, 6.4))):
            pts = [(x + q * 12.0, h - 1, z - 2), (x + q * (12 + l_ * .55), h + 1.2 + (1 - k) * 1.2, z - 2.6), (x + q * (12.5 + l_), h + 1.6 + (1 - k) * 3.0, z - 3)]
            W.buis(pts, [1.25, 1.0, .8], "pink_concrete")
            for t in (.3, .5, .7, .9, 1.0):
                pp = np.array(pts[0]) + (np.array(pts[2]) - pts[0]) * t
                for s in (-1, 1):
                    W.buis([pp, pp + (q * .6, s * 2.0, 0)], .75, Mix(("magenta_wool", 1), ("pink_wool", 2), seed=k))
    # crown
    ky, kz = 14, z - 1.0
    W.omw(x, kz, ky - 1, [4.4] * 4, "gold_block", hol=1.5)
    W.omw(x, kz, ky - 1, [4.2], "gold_block")
    for k in range(7):
        al = k / 7 * 2 * PI + PI / 2
        a, c = x + 3.7 * math.cos(al), kz + 3.7 * math.sin(al)
        W.vul(a, ky + 2, c, a, ky + 4, c, "gold_block")
        W.zet(a, ky + 5, c, ("red_concrete", "light_blue_concrete", "magenta_concrete")[k % 3])
    W.zet(x, ky + 1, kz + 4, "red_concrete")


def mond(W):
    """Inside of the mouth: the well, the stair hole, lamps, a bench, signs."""
    x, z = PX, PZ
    W.omw(x, z, -8, [7.6] * 8, ROTS)
    W.omw(x, z, -13, [3.6] * 13, KEI)
    W.vorm(x - 8, -1, z - 8, x + 8, -1, z + 9, lambda X, Y, Z_: np.hypot(X - x, Z_ - z) < 7.6, Mix(("red_terracotta", 2), ("pink_terracotta", 3), seed=4, vlek=3))
    N.ring_trap(W, x, z, 3.6, 5.9, 0, -9, 90, -200, TRAPM, TRAPP, vrij=3, dik=2)
    N.ring_trap(W, x, z, 3.6, 5.9, -9, -12, -200, -310, TRAPM, TRAPP, vrij=3, dik=2)
    W.omw(x, z, -13, [3.6] * 15, KEI, hol=1.1)            # shaft wall, 2 high in the mouth
    W.omw(x, z, -13, [2.5] * 15, None)
    W.omw(x, z, 1, [3.6], "stone_brick_slab[type=bottom,waterlogged=false]", hol=1.1)
    # rail along the hole (the entry of the stair stays free)
    for i in range(-9, 10):
        for k in range(-9, 10):
            a, c = math.floor(x) + i, math.floor(z) + k
            d, w = math.hypot(a + .5 - x, c + .5 - z), math.degrees(math.atan2(c + .5 - z, a + .5 - x))
            if 5.9 < d <= 7.0 and -20 < w < 72 and W.leeg(a, 0, c) and not W.leeg(a, -1, c):
                W.zet(a, 0, c, "mangrove_fence")
    # beam, rope and bucket over the well
    W.vul(x - 4, 3, z, x + 4, 3, z, "stripped_dark_oak_log[axis=x]")
    W.vul(x, 2, z, x, 2, z, KETTING)
    for q in (-1, 1):
        for (i, k) in ((6.4, 4.2), (5.0, 9.0)):
            a, c = math.floor(x + q * i), math.floor(z + k)
            if W.leeg(a, 0, c) and W.leeg(a, 1, c):
                W.zet(a, 0, c, lantaarn())
    W.zet(x - 5, 0, z + 7, trap("mangrove", "west")); W.zet(x - 5, 0, z + 6, trap("mangrove", "west"))


def tong(W):
    z = KZ
    pts = []
    for k in range(18):
        t = k / 17
        zz = z + 5.0 + t * 14.0
        h = 1.6 * math.sin(min(1, t * 1.08) * PI) * (1 - .25 * t) if t < .92 else -.5 * 0
        pts.append((KX + 1.2 * math.sin(t * 2.6), max(0, h) if t < .95 else -.5, zz))
    pts[-1] = (pts[-1][0], -.5, pts[-1][2])
    pts[-2] = (pts[-2][0], 0.0, pts[-2][2])
    dek(W, pts, 4.6, TONG, TONGP, vrij=4)
    # under the tongue end: a fold (strip 1 lies beside it)
    return pts


def troon(W, x, z):
    W.omw(x + .5, z + 1.0, -1, [5.0], Z.BLADVOL)
    for (rr, h, n, m, br, a0, a1) in ((3.0, 8.4, 4, "pink_concrete", 2.3, 198, 342), (3.6, 6.4, 5, "guhs:pleister_roze", 2.5, 180, 360)):
        for k in range(n):
            al = math.radians(a0 + (a1 - a0) * (k + .5) / n)
            c, s = math.cos(al), math.sin(al)

            def bl(X, Y, Z_):
                t = Y / h
                u = (X - x - .5) * c + (Z_ - z + 1.6) * s
                v = -(X - x - .5) * s + (Z_ - z + 1.6) * c
                tt = np.clip(t, 0, 1)
                return (t > 0) & (t < 1) & (np.abs(v) < br * np.sin(PI * np.clip(tt * .86 + .12, 0, 1)) ** .8) & (np.abs(u - (1.4 + rr * tt ** 1.2)) < .75)
            W.vorm(x - 9, 0, z - 10, x + 9, 10, z + 6, bl, m)
    G = "guhs:gouden_dakpan"
    W.vul(x - 1, 0, z - 2, x + 1, 0, z + 1, G)
    W.vul(x - 1, 0, z + 2, x + 1, 0, z + 2, plaat(G + "_plaat"))
    W.vul(x - 2, 0, z - 2, x + 2, 4, z - 2, "gold_block")
    W.vul(x - 1, 1, z - 2, x + 1, 4, z - 2, "red_wool")
    W.vul(x, 5, z - 2, x, 5, z - 2, "gold_block")
    W.zet(x, 6, z - 2, "red_concrete")
    for q in (-2, 2):
        W.vul(x + q, 0, z - 1, x + q, 1, z, "gold_block")
        W.zet(x + q, 2, z, KANDEL)
        W.zet(x + q, 5, z - 2, plaat(G + "_plaat"))
    W.vul(x - 1, 1, z - 1, x + 1, 1, z + 1, "red_carpet")
    W.vul(x, 0, z + 3, x, 0, z + 5, "red_carpet")


def loket(W, x, z):
    for (i, j) in ((0, 0), (4, 0), (0, 2), (4, 2)):
        W.vul(x + i, 0, z + j, x + i, 2, z + j, "guhs:roze_lakhout_hek")
    W.vul(x, 0, z + 2, x + 4, 0, z + 2, "cherry_planks")
    W.vul(x, 1, z + 2, x + 4, 1, z + 2, plaat("cherry"))
    W.vul(x, 0, z, x + 4, 1, z, "cherry_planks")
    W.zet(x + 1, 2, z, VAT); W.zet(x + 2, 2, z, "potted_pink_tulip"); W.zet(x + 3, 2, z, KANDEL)
    for i in range(-1, 6):
        for j in range(-1, 4):
            W.zet(x + i, 3 + (1 if j in (0, 1) else 0), z + j, ("pink_wool", "white_wool")[i % 2])
    W.zet(x + 2, 2, z + 3, None)
    W.vul(x + 1, 0, z + 3, x + 3, 0, z + 3, "pink_carpet")
    W.bord(x + 1, 0, z + 3, ["KUSLOKET", "1 kus = 1 prins", "(geen geld", "terug)"], hout="cherry", rot=0)
    W.anker(TALE + "loket", x + 2, 0, z + 4, 180, "Kusloket: here you stand for the daily kiss (z9:kikkerkus may also be done at the throne)")
    for k in range(4):
        W.figuur("guh", x + 2 + (k % 2) * .6, 0, z + 5 + k * 2, 180 + k * 70, wat="rij van het kusloket, kijkt liever weg")


def kelder(W):
    x, z = PX, PZ
    f = KELDER
    d = lambda X, Z_: np.hypot(X - x, Z_ - z)
    W.vorm(x - 19, f - 6, z - 19, x + 19, -9, z + 19, lambda X, Y, Z_: d(X, Z_) < 18, ROTS)
    W.vorm(x - 18, -8, z - 18, x + 18, -7, z + 18, lambda X, Y, Z_: d(X, Z_) < 16, ROTS, keep=True)
    W.vorm(x - 17, f, z - 17, x + 17, -9, z + 17, lambda X, Y, Z_: (d(X, Z_) / R_G) ** 9 + (np.maximum(Y - f, 0) / 12.2) ** 5 < 1 + .25 * (hash3(X // 2, Y // 2, Z_ // 2, 4) - .7), None)
    W.vorm(x - 18, f - 1, z - 18, x + 18, f - 1, z + 18, lambda X, Y, Z_: d(X, Z_) < R_G + 1, Mix(("moss_block", 3), ("mossy_stone_bricks", 3), ("mossy_cobblestone", 2), ("mud_bricks", 1), seed=3, vlek=4))
    W.vorm(x - 19, f, z - 19, x + 19, -9, z + 19, lambda X, Y, Z_: (d(X, Z_) > 14.6) & (d(X, Z_) < 17.6) & (np.abs(np.degrees(np.arctan2(Z_ - z, X - x)) - 116) < 78), ROTS)
    # pool under the shaft
    W.omw(x, z, f - 4, [7.4] * 4, "stone_bricks")
    W.omw(x, z, f - 1, [7.4], Mix(("mossy_stone_bricks", 3), ("mossy_cobblestone", 2), seed=2))
    W.omw(x, z, f - 1, [6.2], None)
    W.omw(x, z, f - 3, [6.2] * 2, WATER)
    W.omw(x, z, f - 3, [6.2] * 2, "stone_bricks", hol=.9)
    W.omw(x, z, f - 4, [6.2], Mix(("sand", 3), ("clay", 1), ("gold_block", .3), seed=3))
    for k, (a, c, r) in enumerate(((0, 0, 2.7), (-4.3, 1.4, 1.8), (-2.2, 4.4, 1.7), (2.6, 4.0, 1.7), (4.4, -.6, 1.8), (-2.8, -3.9, 1.7))):
        blad(W, x + a, z + c, r, hoek=k * 1.7, y=f - 1)
    # the shaft hangs into the cellar; ring stair underneath is drawn by mond(); light at the top of the tube
    # bridge from the ring stair to the wall and the stair along the wall
    a = math.radians(50)
    p = lambda r: (x + r * math.cos(a), -12, z + r * math.sin(a))
    dek(W, [p(5.0), p(13.6)], 3.2, "stone_bricks", TRAPP, vrij=3, hek="mossy_stone_brick_wall")
    N.ring_trap(W, x, z, 12.4, 15.0, -12, f, 50, 182, TRAPM, TRAPP, vrij=3, dik=1, onder=f)
    W.vorm(x - 17, -12, z - 17, x + 17, -10, z + 17, lambda X, Y, Z_: (d(X, Z_) < 15.0) & (d(X, Z_) > 4.2) & (np.abs(-(X - x) * math.sin(a) + (Z_ - z) * math.cos(a)) < 1.6) & ((X - x) * math.cos(a) + (Z_ - z) * math.sin(a) > 0), None)
    # golden balls
    for (a0, r0, prof) in ((-12, 10.8, (3.4, 2.7, 1.8, .9)), (14, 12.0, (2.0, 1.3)), (-34, 12.4, (1.8, 1.0))):
        ww = math.radians(a0)
        W.omw(x + r0 * math.cos(ww), z + r0 * math.sin(ww), f, list(prof), BOL)
    # wall of proof (north)
    wz = math.floor(z) - 14
    W.vul(x - 8, f, wz - 4, x + 8, f + 5, wz - 2, ROTS, keep=True)
    W.vul(x - 7, f, wz - 1, x + 7, f + 5, wz, "dark_oak_planks")
    W.vul(x - 7, f, wz + 1, x + 7, f + 5, wz + 1, None)
    W.vul(x - 8, f, wz - 1, x - 8, f + 5, wz, stam("dark_oak_log")); W.vul(x + 8, f, wz - 1, x + 8, f + 5, wz, stam("dark_oak_log"))
    tk = (["BEWIJS", "dat ik", "een prins ben"], ["Ik, als prins"], ["Prins te paard", "(paard niet", "in beeld)"], ["OORKONDE", "Hij is een prins.", "Getekend:", "ik"], ["Als baby", "(ook prins)"], ["Prins met zwaard", "(geleend)"])
    for k, t in enumerate(tk):
        W.bord(math.floor(x) - 6 + k * 2 + (1 if k > 2 else 0), f + 2 + (k % 2), wz + 1, t, hout="dark_oak", muur="south")
    for k in (-5, 0, 5):
        W.zet(math.floor(x) + k, f, wz + 1, VAT)
        W.zet(math.floor(x) + k, f + 1, wz + 1, KANDEL)
    # score board
    sx, sz = math.floor(x + 7.5), math.floor(z - 5.5)
    W.zet(sx, f, sz, "mossy_cobblestone")
    W.bord(sx, f + 1, sz, ["VANG DE BAL", "PRINS 412", "BEZOEK 0"], hout="dark_oak", rot=14)
    # the lily bed (west) and the chest with paper crowns
    bx, bz = math.floor(x) - 12, math.floor(z) - 3
    W.vul(bx - 1, f, bz - 1, bx + 2, f, bz + 2, "guhs:roze_lakhout_planken")
    W.vul(bx + 3, f, bz - 1, bx + 3, f, bz + 2, plaat("guhs:roze_lakhout_plaat"))
    W.vul(bx - 1, f + 1, bz - 1, bx - 1, f + 2, bz + 2, "guhs:campingmarkt_tentdoek_groen")
    for k in (0, 1):
        N.bed(W, bx + 1, f + 1, bz + k, "west", "lime")
    W.zet(bx + 1, f + 1, bz - 1, KANDEL); W.zet(bx + 1, f + 1, bz + 2, "potted_lily_of_the_valley")
    cx, cz = math.floor(x) - 11, math.floor(z) + 3
    W.zet(cx, f, cz, "chest[facing=east,type=single,waterlogged=false]")
    W.bord(cx, f, cz + 1, ["RESERVEKRONEN", "(papier)"], hout="cherry", rot=12)
    W.zet(cx - 1, f, cz - 1, VAT); W.zet(cx - 1, f + 1, cz - 1, "gold_block" if False else KANDEL)
    # light and plants
    rng = np.random.RandomState(4)
    for k in range(90):
        aa, q = rng.uniform(0, 6.28), rng.uniform(7.8, 14.6)
        i, j = math.floor(x + q * math.cos(aa)), math.floor(z + q * math.sin(aa))
        if W.leeg(i, f, j) and "moss_block" in W.get(i, f - 1, j) and W.leeg(i, f + 1, j):
            W.zet(i, f, j, ("fern", "moss_carpet", "brown_mushroom", "moss_carpet", "short_grass", "guhs:glimpaddenstoel")[k % 6])
    for k in range(70):
        aa, q = rng.uniform(0, 6.28), rng.uniform(6.5, 14)
        i, j = math.floor(x + q * math.cos(aa)), math.floor(z + q * math.sin(aa))
        if W.leeg(i, -9, j) and not W.leeg(i, -8, j) and W.leeg(i, -12, j):
            W.zet(i, -9, j, "cave_vines_plant[berries=true]")
            W.zet(i, -10, j, "cave_vines[age=25,berries=true]")
    for a0 in (20, 100, 150, 215, 262, 305, 340):
        ww = math.radians(a0)
        i, j = math.floor(x + 15.2 * math.cos(ww)), math.floor(z + 15.2 * math.sin(ww))
        W.zet(i, f + 5, j, "shroomlight")
    for (i, j) in ((-9, -8), (9, -9), (8, 8), (-8, 9)):
        W.zet(math.floor(x) + i, f - 1, math.floor(z) + j, "shroomlight")


def bouw(W, x=0, y=84, z=0):
    W0 = W
    W = W.verschoven(x, y, z + DZ)
    kelder(W)
    vijver_binnen = vijver(W, 0, 5, 22, 15, peil=1, diep=4, seed=4, oever=Mix(("moss_block", 3), ("mud", 1), seed=4))
    kop(W)
    mond(W)
    # leaves: throne leaf, landing leaf, court, hopping path in the west
    blad(W, 9.5, 9.5, 8.4, hoek=2.3, rand=True)
    blad(W, -2.5, 5.0, 4.4, hoek=3.6)
    for k, (a, c, r) in enumerate(((-.5, 15.3, 2.0), (5.5, 18.0, 2.2), (18.3, 14.0, 2.2), (19.2, 5.0, 2.6), (-7.6, 9.8, 2.4), (-12.6, 12.6, 2.2), (-16.6, 8.6, 2.4), (-9.0, 4.6, 1.6))):
        blad(W, a, c, r, hoek=k * 1.3)
    tong(W)
    troon(W, 9, 7)
    W.bord(15, -1, 11, ["IK BEN", "EEN PRINS", "(echt waar)"], hout="dark_oak", rot=1) if False else None
    W.zet(14, -1, 12, Z.BLADVOL); W.bord(14, 0, 12, ["IK BEN", "EEN PRINS", "(echt waar)"], hout="dark_oak", rot=0)
    dek(W, [(6.5, 0, 22.5), (6.5, -.5, 16.0)], 3.0, "spruce_planks", plaat("spruce"))
    for q in (4, 8):
        W.vul(q, -3, 20, q, 0, 20, stam("stripped_spruce_log")); W.zet(q, 1, 20, lantaarn())
    loket(W, 23, -10)
    oever(W, vijver_binnen, 0, 5, 22, 15, 170, weg=lambda a, c: (abs(a - KX) < 15 and c < -2) or (3 < a < 11 and c > 14) or (20 < a < 30 and -12 < c < 4))
    for (a, c, s, h, r) in ((-24, -10, "oak", 5, 3.0), (25, -18, "cherry", 5, 3.0), (27, 6, "azalea", 5, 2.8), (-25, 14, "cherry", 5, 2.8)):
        Z.boom(W, a, c, s, h, r)
    for (i, j, r) in ((-16, 4, 1.6), (15, 3, 1.4), (-14, -7, 2.0), (14, -7, 2.2)):
        struik(W, math.floor(KX + i), 0, math.floor(KZ + j), r, "flowering_azalea")
    for (a, c) in ((2, 27), (11, 27), (-10, 25)):
        Z.lichtpaal(W, a, c)
    # ---- anchors
    an = lambda i, *q: W.anker(TALE + i, *q)
    an("kikker", 0, 0, 30, 180, "poi z9_kikker: south side of the field, look north")
    an("pad", 6, 0, 35, 180, "end of the path on the circle's south edge")
    an("kikkerblub", 9, 1, 7, 0, "npc z9_kikkerblub on the throne seat (also the spot of z9:kikkerkus)")
    an("kus", 9, 0, 10, 180, "player spot for z9:kikkerkus, on the red carpet before the throne")
    an("stuiter", 1, 0, 24, 180, "npc z9_stuiter on the bank (bounces 2 high)")
    an("hein", math.floor(PX) + 2, 0, math.floor(PZ) + 8, 200, "npc z9_hein, in the mouth at the head of the stair")
    an("ballenkelder", math.floor(PX) + 8, KELDER, math.floor(PZ) + 3, 90, "gebied z9_ballenkelder (box: cellar, radius 15, feet -20..-9 under the field)")
    an("vangplek", math.floor(PX) - 5, KELDER - 1, math.floor(PZ) + 1, 270, "Vang de Bal: the player stands on a leaf; balls fall from anker_..._bal_val")
    an("strook_1", 2, -1, 6, 90, "strip: under the tongue of the frog head (landing leaf, beside the tip of the tongue)")
    an("strook_2", math.floor(PX) - 10, KELDER, math.floor(PZ) + 3, 90, "strip: in the chest with paper crowns")
    an("slotbord", 2, 0, 25, 0, "slotbord (reads from the south), on the bank west of the jetty")
    an("kust_wacht", 25, 0, 2, 0, "end of the kiss queue (townsfolk)")
    an("decor", 0, 0, -24, 180, "decor block: behind the head, in front of the middle of the scenery")
    decor(W0.verschoven(x, y, z))
    W.anker("anker_" + TALE + "bal_val", PX, -9, PZ, 0, "the balls drop out of the tube here")
    W.beweeg("bal_vangen", PX, -9, PZ, baan=baan(W, [(PX, -9, PZ), (PX, KELDER - .5, PZ)]), wat2="Vang de Bal: golden ball model (0.8) falls; the good one giggles")
    W.beweeg("kikkerblub_troon", 9, 1, 7, wat2="npc bows / takes off the paper crown in scene kikkerblub")
    W.beweeg("emmer", PX, 2, PZ, wat2="bucket model on the chain over the well, goes up and down slowly between feet 2 and -18")
    for k, (a, c) in enumerate(((-20, 13), (21, 19), (-4, 24), (24, 11))):
        W.anker("anker_" + TALE + "bal_%d" % (k + 1), a, 0, c, 0, "loose golden skippy ball (model, radius 1)")
    for k, (a, c) in enumerate(((18, 14), (19, 5), (-1, 15), (5, 18))):
        W.figuur("kikker" if k < 2 else "blub", a, -1, c, 0, wat="hofhouding op een eigen blad, kijkt naar de troon")
    W.deurregel("z9_kikker_bek", math.floor(KX), 0, math.floor(KZ) + 7, "open mouth: way in to the cellar, never closed")


SHOTS = [dict(naam="buiten", pos=(-24, 24, 53), kijk=(2, 5.4, -6), fov=52), dict(naam="bek", pos=(-5, 4.2, 12), kijk=(-3.5, 1.6, -18), fov=74, licht=dict(amb=(.9, .9, .92))),
         dict(naam="kelder", pos=(PX + .5, KELDER + 4.6, DZ + PZ + 12.0), kijk=(PX, KELDER + 1.6, DZ + PZ - 6), fov=92, licht=dict(amb=(1.5, 1.5, 1.5))),
         dict(naam="boven", pos=(0, 70, 22), kijk=(0, 0, -2), fov=56)]

if __name__ == "__main__":
    import sys
    Z.proef(sys.modules[__name__], "08_kikker", [(6, 0, 31)], SHOTS)
