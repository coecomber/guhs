"""Zone 9, tale 10 De Kleren van de Guheizer (variant B): the giant wardrobe with the mirror hall in its plinth, the climbing course, the
square, the Onzichtbare Kledingwinkel (barrier walls, only the door is a way in) and the parade's carpet.

Local coordinates: (0, 0, 0) = middle of the circle (radius 33), y 0 = feet on the field, front SOUTH. The wardrobe's axis is x = 2.
Feet: hall 3 (entrance under the stairs), wardrobe floor 10, hat boxes 14 / 18 / 21, ribbon over the hangers 23.
python sprookje_10.py [keur] [foto] [klad] [tegels]
"""
import sys

import numpy as np

import kit9b as Z
from kit9b import A, F, B, N, Mix, hash3, trap, plaat, stam, luik, lantaarn, PI, BLAD, HANG, KETTING, VAT, KANDEL, dek, math, baan

STRAAL = 33
DOOS = (-33, -35, 33, 33)
DIEP, HOOG = 6, 56
TALE = "z9_10_"
C = 2                                                     # axis
ZF, ZA = -8, -20                                          # front and back wall of the wardrobe
BR = 15                                                   # half width
HAL, VL, TOPK = 3, 10, 30                                 # feet in the hall, on the wardrobe floor; y of the cornice
GOUD = Mix(("gold_block", 3), ("guhs:gouden_dakpan", 3), ("yellow_concrete", .6), seed=2)
KAST = Mix(("cherry_planks", 6), ("stripped_cherry_log[axis=x]", 1), seed=3)
RAND, RANDT, RANDP = "guhs:pleister_vanille", "guhs:pleister_vanille_trap", plaat("guhs:pleister_vanille_plaat")
PLEIN = Mix(("guhs:roze_marmer_gepolijst", 3), ("smooth_quartz", 3), ("guhs:wolkmarmer_gepolijst", 2), seed=5)
BEHANG = "guhs:behang_streepjes_roze[plint=false]"
LOPER = [(C + .5, 21.5), (C - .5, 23.0), (-4, 24.5), (-12, 25.0), (-19, 25.5)]
SX, SZ = 15, 8                                            # shop: north-west corner, 11 x 8
SPIEGEL = ("keizerlijk", "kwakkend", "zwierig", "eerlijk", "belegen", "geleerd", "kikkerlijk")


def terrein(X, Z_, h, water, x, y, z):
    return Z.vlak_cirkel(X, Z_, h, water, x, y, z, STRAAL)


def decor(W):
    """Fixed scenery: the striped tent curtain; the crown above it opens per player."""
    p = Z.Plaat(50, 60)
    p.vak(0, 0, 49, 44, "guhs:pastelbaksteen_lavendel")
    for a in range(0, 50, 6):
        p.vak(a, 0, a + 2, 44, "guhs:pastelbaksteen_orchidee")
    for s in (0, 1):
        f = (lambda q: q) if not s else (lambda q: 49 - q)
        p.veel([(f(0), 44), (f(18), 44), (f(8), 20), (f(10), 0), (f(0), 0)], "red_concrete")
        p.vak(min(f(0), f(9)), 19, max(f(0), f(9)), 21, "yellow_concrete")
    p.vak(0, 45, 49, 48, "yellow_concrete")
    Z.boog(W, p, STRAAL - 1, steun=0)
    Z.klap(W, "10", "kroon boven het gordijn", 50, STRAAL - 1, 11, 39, 49, 11, "kroon")


def romp(W):
    x1, x2 = C - BR, C + BR
    for a in (x1 + 2, x2 - 1):
        for c in (ZA + 2, ZF - 2):
            W.bol(a, .8, c, 2.9, GOUD, ry=2.4, ymin=0)
    W.vul(x1, 2, ZA, x2, 2, ZF, RAND)
    W.vul(x1, 3, ZA, x2, 29, ZF, KAST)
    # plinth = the mirror hall
    W.vul(x1 + 1, HAL, ZA + 1, x2 - 1, 8, ZF - 1, None)
    W.vul(x1 + 1, 2, ZA + 1, x2 - 1, 2, ZF - 1, lambda X, Y, Z_: np.where((np.floor(X / 2) + np.floor(Z_ / 2)) % 2 == 0, W.id("guhs:wolkmarmer_gepolijst"), W.id("guhs:roze_marmer_gepolijst")).astype(np.uint16))
    # wardrobe room
    W.vul(x1 + 1, VL, ZA + 1, x2 - 1, 28, ZF, None)
    W.vul(x1 + 1, VL, ZA + 1, x2 - 1, 28, ZA + 1, BEHANG)
    W.vul(x1 + 1, VL, ZA + 1, x1 + 1, 28, ZF - 1, "guhs:pleister_lavendel")
    W.vul(x2 - 1, VL, ZA + 1, x2 - 1, 28, ZF - 1, "guhs:pleister_lavendel")
    W.vul(x1 + 1, VL - 1, ZA + 1, x2 - 1, VL - 1, ZF, "guhs:tegel_hartjes")
    for a in (x1, x2):
        q = 1 if a == x1 else -1
        W.vul(min(a, a + q), 3, ZF + 1, max(a, a + q), 29, ZF + 1, RAND)
        W.vul(a, 3, ZF + 1, a, 29, ZF + 1, "quartz_pillar[axis=y]")
        for k in (9, 16, 23):
            W.vul(min(a, a + q), k, ZF + 1, max(a, a + q), k, ZF + 1, "gold_block")
    W.vul(x1, VL - 1, ZF + 1, x2, VL - 1, ZF + 1, "gold_block")
    # rail along the open front, free in the middle
    for a in list(range(x1 + 2, C - 4)) + list(range(C + 5, x2 - 1)):
        W.zet(a, VL, ZF, "guhs:roze_lakhout_hek")
    # cornice, pediment, crown
    W.vul(x1 - 1, TOPK, ZA - 1, x2 + 1, TOPK, ZF + 2, RAND)
    W.vul(x1 - 2, TOPK + 1, ZA - 2, x2 + 2, TOPK + 1, ZF + 3, "gold_block")
    W.vul(x1 - 1, TOPK + 2, ZA - 1, x2 + 1, TOPK + 2, ZF + 2, RAND)
    y0 = TOPK + 3
    boogl = lambda X: 6.5 * np.cos(np.clip((X - C - .5) / (BR + 1) * PI / 2, -PI / 2, PI / 2)) ** 1.4
    W.vorm(x1, y0, ZF - 1, x2, y0 + 7, ZF + 1, lambda X, Y, Z_: (Y - y0) < boogl(X), KAST)
    W.vorm(x1, y0, ZF, x2, y0 + 8, ZF + 2, lambda X, Y, Z_: np.abs((Y - y0) - boogl(X)) < .8, "gold_block")
    kx, kz, ky = C + .5, ZF + .5, y0 + 6
    W.omw(kx, kz, ky - 1, [3.6, 4.2, 4.2, 4.4], "gold_block", hol=1.4)
    W.omw(kx, kz, ky - 1, [3.2] * 4, "red_wool")
    for k in range(8):
        a = k / 8 * 2 * PI + PI / 8
        W.vul(kx + 3.9 * math.cos(a), ky + 3, kz + 3.9 * math.sin(a), kx + 3.9 * math.cos(a), ky + 4, kz + 3.9 * math.sin(a), "gold_block")
        W.zet(kx + 3.9 * math.cos(a), ky + 5, kz + 3.9 * math.sin(a), ("red_concrete", "light_blue_concrete", "magenta_concrete", "lime_concrete")[k % 4])
    # hanger emblem on the pediment
    for (a, b) in ((0, 4), (-1, 3), (1, 3), (-2, 2), (2, 2), (-3, 1), (3, 1), (-2, 1), (-1, 1), (0, 1), (1, 1), (2, 1), (0, 5)):
        if a or b < 5:
            W.zet(C + a, y0 + b, ZF + 2 if W.leeg(C + a, y0 + b, ZF + 1) is False else ZF + 1, RAND)
    # doors, ajar outwards
    for q in (-1, 1):
        al = math.radians(112)
        hx, hz = C + .5 + q * (BR + .2), ZF + 1.2
        ux, uz = -q * math.cos(al), math.sin(al)
        L_ = BR - .5
        m = (C - 40, VL, ZF - 2, C + 40, 28, ZF + 20)

        def deur(X, Y, Z_, lo=0, hi=L_, dik=.75, ylo=-99, yhi=99):
            t = (X - hx) * ux + (Z_ - hz) * uz
            s = -(X - hx) * uz + (Z_ - hz) * ux
            return (t > lo) & (t < hi) & (np.abs(s) < dik) & (Y > ylo) & (Y < yhi)
        W.vorm(*m, deur, KAST)
        for (ylo, yhi) in ((12, 18), (20, 27)):
            W.vorm(*m, lambda X, Y, Z_: deur(X, Y, Z_, 2.2, L_ - 2.2, .75, ylo, yhi), RAND)
            W.vorm(*m, lambda X, Y, Z_: deur(X, Y, Z_, 4.2, L_ - 4.2, .75, ylo + 2, yhi - 2), "guhs:pleister_roze")
        W.vorm(*m, lambda X, Y, Z_: deur(X, Y, Z_, 0, L_, .75, 10, 11) | deur(X, Y, Z_, 0, L_, .75, 28, 29.5), "gold_block")
        kn = (hx + ux * (L_ - 1.4), 19.3, hz + uz * (L_ - 1.4))
        W.bol(kn[0] - uz * 1.3 * -q, kn[1], kn[2] + ux * 1.3 * -q, 1.1, "gold_block", keep=True)
        W.bol(kn[0] - uz * 1.3 * q, kn[1], kn[2] + ux * 1.3 * q, 1.1, "gold_block", keep=True)
    # drawers: flower balconies
    for (a0, a1, uit, yy) in ((-13, -6, 2, 3), (6, 13, 3, 3), (-13, -6, 1, 6), (6, 13, 1, 6)):
        W.vul(C + a0, yy, ZF + 1, C + a1, yy + 2, ZF + 1 + uit, RAND)
        if uit > 1:
            W.vul(C + a0 + 1, yy + 2, ZF + 2, C + a1 - 1, yy + 2, ZF + uit, None)
            W.vul(C + a0 + 1, yy + 1, ZF + 2, C + a1 - 1, yy + 1, ZF + uit, "grass_block[snowy=false]")
            for i in range(a0 + 1, a1):
                for j in range(2, uit + 1):
                    W.zet(C + i, yy + 2, ZF + j, ("pink_tulip", "allium", "oxeye_daisy", "poppy", "azure_bluet")[(i * 3 + j) % 5])
        mx = C + (a0 + a1) // 2
        W.vul(mx, yy + 1, ZF + 2 + uit, mx + 1, yy + 1, ZF + 2 + uit, "gold_block")


def trappen(W):
    """The grand stair (2 cells per half step would be too long: half a block per block, 20 long) with an arch under it to the hall."""
    # porch
    W.vul(C - 4, 0, ZF + 1, C + 4, VL - 1, ZF + 6, RAND)
    W.vul(C - 3, VL - 1, ZF, C + 3, VL - 1, ZF + 6, "red_wool")
    W.vul(C - 4, VL - 1, ZF + 1, C - 4, VL - 1, ZF + 6, "gold_block"); W.vul(C + 4, VL - 1, ZF + 1, C + 4, VL - 1, ZF + 6, "gold_block")
    W.vul(C - 4, VL, ZF + 1, C - 4, VL, ZF + 6, "guhs:roze_lakhout_hek"); W.vul(C + 4, VL, ZF + 1, C + 4, VL, ZF + 6, "guhs:roze_lakhout_hek")
    z0 = ZF + 7                                           # first step down
    for k in range(20):
        c = z0 + k
        h = VL - (k + 1) * .5
        v = int(math.floor(h))
        for a in range(C - 4, C + 5):
            rand_ = abs(a - C) == 4
            if v >= 1:
                W.vul(a, 0, c, a, v - 1, c, RAND)
            if rand_:
                W.zet(a, v, c, RAND)
                W.zet(a, v + 1, c, RANDP)
            elif h - v > .25:
                W.zet(a, v, c, RANDP if abs(a - C) > 2 else plaat("mangrove"))
            if not rand_ and abs(a - C) <= 2 and v >= 1:
                W.zet(a, v - 1, c, "red_wool" if h - v < .25 else "mangrove_planks")
    for a in (C - 4, C + 4):
        W.vul(a, 0, z0 + 20, a, 1, z0 + 20, RAND); W.zet(a, 2, z0 + 20, lantaarn())
    # arch under the stair (east-west) and the passage north to the hall
    gz = z0 + 1
    W.vorm(C - 6, 0, gz - 1, C + 6, 5, gz + 5, lambda X, Y, Z_: (np.abs(Z_ - gz - 1.5) < 2.5) & ((Y < 3.2) | ((Z_ - gz - 1.5) ** 2 + (Y - 3.2) ** 2 < 6.0)) & (Y < 5), None)
    W.vul(C - 5, -1, gz - 1, C + 5, -1, gz + 4, PLEIN)
    W.vul(C - 1, 0, ZF + 1, C + 1, 6, gz, None)
    for k in range(6):                                    # 6 half steps up to the hall
        c = ZF + 6 - k
        h = (k + 1) * .5
        v = int(h)
        W.vul(C - 1, -1, c, C + 1, v - 1, c, RAND)
        if h - v > .25:
            W.vul(C - 1, v, c, C + 1, v, c, RANDP)
    W.vul(C - 1, 0, ZF + 7, C + 1, 4, gz, None)
    W.vul(C - 1, -1, ZF + 7, C + 1, -1, gz, PLEIN)
    W.vul(C - 1, HAL, ZF, C + 1, HAL + 3, ZF, None)
    W.vul(C - 1, 2, ZF, C + 1, 2, ZF, RAND)
    W.vul(C - 2, HAL, ZF, C - 2, HAL + 3, ZF, "gold_block"); W.vul(C + 2, HAL, ZF, C + 2, HAL + 3, ZF, "gold_block")
    W.zet(C, 5, ZF + 3, None); W.zet(C, 6, ZF + 2, HANG)
    W.zet(C, 4, gz + 2, HANG) if not W.leeg(C, 5, gz + 2) else None
    W.bord(C + 5, 3, gz + 4, ["PASKAMER", "niets past", "altijd"], hout="cherry", muur="east")
    W.bord(C - 5, 3, gz + 4, ["PASKAMER", "niets past", "altijd"], hout="cherry", muur="west")


def hal(W):
    """The mirror hall: seven mirrors along the back wall, podium, racks, lamps."""
    f = HAL
    x1, x2 = C - BR + 1, C + BR - 1
    W.vul(x1, f, ZA + 1, x2, 8, ZA + 1, BEHANG)
    W.vul(x1, f, ZA + 1, x1, 8, ZF - 1, BEHANG); W.vul(x2, f, ZA + 1, x2, 8, ZF - 1, BEHANG)
    W.vul(x1, 8, ZA + 1, x2, 8, ZA + 1, "guhs:gouden_kroonlijst")
    zw = ZA + 4                                           # front of the mirror wall
    W.vul(x1, f, ZA + 2, x2, 8, zw, BEHANG)
    W.vul(x1, 8, zw, x2, 8, zw, "guhs:gouden_kroonlijst")
    for k in range(7):
        m = C + (k - 3) * 4
        g = "iron_block" if k == 3 else "gold_block"
        W.vul(m - 2, f, zw, m + 2, f + 4, zw, g if False else "guhs:roze_marmer_gepolijst")
        W.vul(m - 1, f, zw, m + 1, f + 4, zw, g)
        W.vul(m - 1, f, ZA + 2, m + 1, f + 3, zw - 1, None)
        W.vul(m - 1, f, ZA + 1, m + 1, f + 3, ZA + 1, "light_blue_concrete" if k % 2 else "light_blue_terracotta" if False else "guhs:pleister_hemelsblauw")
        W.vul(m - 1, f + 4, ZA + 2, m + 1, f + 4, zw - 1, "sea_lantern")
        W.vul(m - 1, f - 1, ZA + 2, m + 1, f - 1, zw - 1, "smooth_quartz")
        W.vul(m - 1, f, zw, m + 1, f + 3, zw, "light_blue_stained_glass_pane" if False else None)
        W.vul(m - 1, f, zw, m + 1, f + 3, zw, "glass")
        for a in (m - 2, m + 2):
            W.vul(a, f, zw, a, f + 4, zw, g)
        W.vul(m - 1, f + 4, zw, m + 1, f + 4, zw, g)
        W.bord(m, f + 4, zw + 1, [SPIEGEL[k]], hout="cherry", muur="south")
        W.anker(TALE + "spiegel_%d" % (k + 1), m, f, zw + 2, 180, "fitting mirror '%s' (choose: wear that outfit 5 minutes)" % SPIEGEL[k])
        W.anker("anker_" + TALE + "dubbel_%d" % (k + 1), m, f, ZA + 3, 0, "double in the player's skin with outfit '%s', inside the niche, looks south" % SPIEGEL[k])
        W.beweeg("passpiegel", m, f, ZA + 3, nr=k + 1, wat2="double of the viewer (outfit '%s') copies the player's turn; glass in front is blocks" % SPIEGEL[k])
    # podium with half steps
    px, pz = C + 5, ZF - 4
    W.vul(px - 2, f, pz - 1, px + 2, f, pz + 2, plaat("smooth_quartz"))
    W.vul(px - 1, f, pz, px + 1, f, pz + 1, "guhs:roze_marmer_gepolijst")
    W.vul(px - 1, f + 1, pz, px + 1, f + 1, pz + 1, "red_carpet")
    W.anker(TALE + "podium", px, f + 1, pz, 180, "podium of the fitting hall")
    # furniture
    for (a, b) in ((x1 + 1, "guhs:naaitafel[facing=east]"), (x2 - 1, "guhs:wolbalrek[facing=west]")):
        W.zet(a, f, ZF - 3, b)
    rek(W, x1 + 2, f, ZF - 1, 4, "x"); rek(W, x2 - 5, f, ZF - 1, 4, "x")
    for a in (C - 9, C - 4, C + 10):
        W.zet(a, f, ZF - 4, "guhs:pink_kussen[facing=north]")
    for (a, c) in ((x1 + 1, ZF - 1), (x2 - 1, ZF - 1)):
        W.zet(a, f, c, "gold_block"); W.zet(a, f + 1, c, "potted_azalea_bush")
    for a in (C - 8, C, C + 8):
        for c in (ZF - 4, ):
            W.zet(a, 8, c, HANG)
    W.vul(x1 + 1, f, ZF - 6, x2 - 1, f, ZF - 6, "pink_carpet", keep=True)
    W.vul(C, f, ZF - 1, C, f, ZF - 5, "red_carpet")
    for a in (C - 6, C - 3):
        W.zet(a, f, ZF - 1, "guhs:guh_bankje_roze[facing=north]")


def rek(W, x, y, z, n, as_):
    """Clothes rail with empty hangers (block stand-in: a log rail on posts, hooks under it; the hanger model hangs on the hooks)."""
    dx, dz = (1, 0) if as_ == "x" else (0, 1)
    for k in range(n):
        a, c = x + dx * k, z + dz * k
        if k in (0, n - 1):
            W.vul(a, y, c, a, y + 1, c, "birch_fence")
        W.zet(a, y + 2, c, "stripped_birch_log[axis=%s]" % as_)
        if 0 < k < n - 1:
            W.zet(a, y + 1, c, KETTING)
            W.beweeg("lege_hanger", a, y + 1, c, wat2="empty coat hanger model on the hook; sways when somebody walks by")


def klim(W):
    """The climbing course: measuring tape - hat boxes - ribbon over the hangers - tape stair down. Every step half a block."""
    # 1 the measuring tape: along the back wall, 10 -> 18
    tape = Mix(("guhs:campingmarkt_tentdoek_geel", 5), ("guhs:pastelbaksteen_boter", 1), seed=4)
    tp = plaat("guhs:campingmarkt_tentdoek_geel_plaat")
    for k in range(16):
        a = C + 8 - k
        h = VL + (k + 1) * .5
        v = int(h)
        for c in (ZA + 2, ZA + 3):
            W.zet(a, v - 1, c, "black_wool" if k % 4 == 3 and c == ZA + 3 and h - v < .25 else tape)
            if h - v > .25:
                W.zet(a, v, c, tp)
            W.vul(a, v + 1, c, a, v + 3, c, None)
        t = int(math.ceil(h))
        if h > VL + 1:
            W.zet(a, t - 1, ZA + 4, tape); W.zet(a, t, ZA + 4, "guhs:roze_lakhout_hek")
        if k % 5 == 4:
            W.vul(a, VL, ZA + 4, a, t - 2, ZA + 4, "stripped_birch_log[axis=y]")
    # 2 three hat boxes
    bx, bz = C - 10.5, ZA + 6.5

    def doos(r, y0, h, m1, m2, deksel):
        W.omw(bx, bz, y0, [r] * h, m1)
        W.vorm(bx - r - 1, y0, bz - r - 1, bx + r + 1, y0 + h - 1, bz + r + 1, lambda X, Y, Z_: (np.hypot(X - bx, Z_ - bz) < r) & (np.floor((np.arctan2(Z_ - bz, X - bx) / PI + 1) * 5) % 2 == 0), m2, alleen=F._nietlucht(W))
        W.omw(bx, bz, y0 + h, [deksel], m2)
    doos(3.5, VL, 7, "guhs:pleister_hemelsblauw", "white_concrete", 4.3)          # feet 18
    doos(2.0, VL + 8, 2, "guhs:pleister_lavendel", "white_concrete", 2.5)         # feet 21
    W.omw(bx, bz, VL + 3, [3.9], "white_concrete", hol=1.2)
    for a in range(C - 9, C - 6):                                                # from the tape to the lid
        for c in (ZA + 2, ZA + 3, ZA + 4):
            W.zet(a, VL + 7, c, tape)
            W.vul(a, VL + 8, c, a, VL + 10, c, None)
    N.ring_trap(W, bx, bz, 2.5, 4.3, VL + 8, VL + 11, -60, 150, "white_concrete", plaat("smooth_quartz"), vrij=3, dik=1, onder=VL + 8)
    W.omw(bx, bz, VL + 10, [2.5], "white_concrete")
    W.omw(bx, bz, VL + 11, [2.4] * 3, None)
    # 3 rail, hangers and the ribbon over them
    rz = ZF - 6
    W.vul(C - BR + 1, 27, rz, C + BR - 1, 27, rz, GOUD)
    for k, a in enumerate((C - 4, C, C + 4, C + 8, C + 12)):
        m = ("stripped_birch_log", "guhs:pleister_roze")[k % 2]
        lg = (lambda as_: m + "[axis=%s]" % as_) if k % 2 == 0 else (lambda as_: m)
        W.vul(a, 22, rz - 4, a, 22, rz + 4, lg("z"))
        W.vul(a, 23, rz - 1, a, 25, rz + 1, None)
        for d in range(1, 5):
            for q in (-1, 1):
                W.zet(a, 27 - d, rz + q * d, lg("z"))
        W.zet(a, 26, rz, "iron_block")
    for a in range(C - 9, C + 14):
        h = 21 + min(2, max(0, (a - (C - 9)) * .5))
        v = int(h)
        for c in (rz, rz + 1):
            W.vul(a, v, c, a, v + 2, c, None)
            W.zet(a, v - 1, c, "pink_wool")
            if h - v > .25:
                W.zet(a, v, c, plaat("guhs:pleister_roze_plaat"))
        for c in (rz - 1, rz + 2):
            if h > 21 and W.leeg(a, v, c) and a < C + 13:
                W.zet(a, int(math.ceil(h)) - 1, c, "pink_wool")
                if W.leeg(a, int(math.ceil(h)), c):
                    W.zet(a, int(math.ceil(h)), c, "guhs:roze_lakhout_hek")
    # ribbon bows at the hangers
    for a in (C, C + 8):
        W.zet(a + 1, 21, rz + 2, "pink_wool"); W.zet(a + 1, 20, rz + 2, "magenta_wool"); W.zet(a + 2, 20, rz + 2, "magenta_wool") if False else None
    # 4 down: the tape stair (stair blocks), from the east end along the front
    x_ = C + 13
    W.vul(C + 12, 22, rz + 2, C + 13, 22, ZF - 2, "pink_wool")
    W.vul(C + 12, 23, rz, C + 13, 25, ZF - 2, None)
    for k in range(13):
        a = C + 11 - k
        v = 22 - k
        for c in (ZF - 3, ZF - 2):
            W.vul(a, v, c, a, v + 3, c, None)
            W.zet(a, v, c, trap("guhs:campingmarkt_tentdoek_geel_trap", "east"))
            W.zet(a, v - 1, c, trap("guhs:campingmarkt_tentdoek_geel_trap", "west", "top"), keep=True) if v > VL else None
    W.vul(C + 12, 22, ZF - 3, C + 13, 22, ZF - 2, "pink_wool")
    # spool of thread and pin cushion (landmarks)
    cx, cz = C + 10, ZA + 8.5
    W.omw(cx, cz, VL, [3.0], "spruce_planks")
    W.omw(cx, cz, VL + 1, [2.0, 2.3, 2.3, 2.0], Mix(("magenta_wool", 3), ("pink_wool", 2), seed=2))
    W.omw(cx, cz, VL + 5, [3.0], "spruce_planks")
    W.vul(cx + 2, VL, ZF - 1, cx + 2, VL, ZF - 1, "potted_pink_tulip")
    # the Guheizer's corner: throne, carpet, table, lamps
    W.vul(C - 1, VL, ZF - 7, C + 1, VL, ZF, "red_carpet", keep=True)
    W.zet(C, VL, ZF - 8, "guhs:koningstroon[facing=south,royal=true]")
    for q in (-2, 2):
        W.zet(C + q, VL, ZF - 8, "gold_block"); W.zet(C + q, VL + 1, ZF - 8, KANDEL)
    W.zet(C - 5, VL, ZF - 3, plaat("cherry", "top")); W.zet(C - 4, VL, ZF - 3, plaat("cherry", "top")); W.zet(C - 5, VL + 1, ZF - 3, "cake[bites=1]")
    W.zet(C - 6, VL, ZF - 3, trap("cherry", "west"))
    for a in (C - 11, C - 6, C + 2, C + 6):
        W.zet(a, 28, ZF - 2, HANG)
    for a in (C - 12, C + 12):
        W.zet(a, VL + 8, ZA + 2, "guhs:gouden_wandluchter[facing=south]")


def winkel(W):
    x, z, b, d = SX, SZ, 11, 8
    W.vul(x, -1, z, x + b - 1, -1, z + d - 1, Mix(("birch_planks", 3), ("stripped_birch_log[axis=x]", 1), seed=2))
    h = 6
    W.vul(x, 0, z, x + b - 1, h - 1, z, "barrier"); W.vul(x, 0, z + d - 1, x + b - 1, h - 1, z + d - 1, "barrier")
    W.vul(x, 0, z, x, h - 1, z + d - 1, "barrier"); W.vul(x + b - 1, 0, z, x + b - 1, h - 1, z + d - 1, "barrier")
    for i in range(-1, b + 1):
        kl = "guhs:pleister_lavendel" if (i // 2) % 2 == 0 else "white_concrete"
        for k in range(5):
            W.zet(x + i, h + k, z - 1 + k, kl)
            W.zet(x + i, h + k, z + d - k, kl)
            if k:
                W.zet(x + i, h + k - 1, z - 1 + k, "birch_planks")
                W.zet(x + i, h + k - 1, z + d - k, "birch_planks")
        if i % 2 == 0:
            W.zet(x + i, h - 1, z + d, kl)
            W.zet(x + i, h - 1, z - 1, kl)
    W.vul(x + b - 3, h + 3, z + 2, x + b - 3, h + 6, z + 2, "bricks")
    W.vul(x + 1, h, z + 1, x + b - 2, h, z + d - 2, "birch_planks")
    for a in (x + 2, x + 8):
        W.zet(a, h - 1, z + 3, HANG)
    # the door (2 high), in a birch frame; the only way in
    dx = x + 5
    W.vul(dx - 1, 0, z + d - 1, dx - 1, 2, z + d - 1, "stripped_birch_log[axis=y]"); W.vul(dx + 1, 0, z + d - 1, dx + 1, 2, z + d - 1, "stripped_birch_log[axis=y]")
    W.zet(dx, 2, z + d - 1, "stripped_birch_log[axis=x]")
    N.deur(W, dx, 0, z + d - 1, "north", "cherry")
    W.bord(dx, h, z + d + 1, ["KLEDING", "(u ziet", "het niet)"], hout="birch", muur="south") if not W.leeg(dx, h, z + d) else None
    # windows hang in the air
    for wx in (x + 1, x + 8):
        for i in (0, 1):
            W.zet(wx + i, 1, z + d - 1, "white_stained_glass_pane"); W.zet(wx + i, 2, z + d - 1, "white_stained_glass_pane")
            W.zet(wx + i, 0, z + d, luik("birch", "south", False, "top"))
            W.zet(wx + i, 1, z + d, ("potted_red_tulip", "potted_allium")[i])
    # inside
    rek(W, x + 1, 0, z + 1, 4, "x"); rek(W, x + 6, 0, z + 1, 4, "x")
    rek(W, x + 1, 0, z + 4, 3, "x")
    W.vul(x + 7, 0, z + 3, x + 9, 0, z + 3, "cherry_planks")
    W.vul(x + 7, 1, z + 3, x + 9, 1, z + 3, plaat("cherry"))
    W.bord(x + 9, 0, z + 6, ["JAS VAN NIETS", "99 knabbels"], hout="birch", rot=8)
    W.bord(x + 1, 0, z + 6, ["BROEK VAN", "MINDER", "131 knabbels"], hout="birch", rot=8)
    W.bord(x + 12, 0, z + 8, ["NIEUW BINNEN:", "niets"], hout="cherry", rot=0)


def loper(W):
    P = [np.array(q, float) for q in LOPER]
    cel = set()
    for p, q in zip(P[:-1], P[1:]):
        n = max(2, int(np.linalg.norm(q - p) * 4))
        d = (q - p) / np.linalg.norm(q - p)
        for k in range(n + 1):
            c = p + (q - p) * k / n
            for s in np.linspace(-1.9, 1.9, 9):
                cel.add((math.floor(c[0] - d[1] * s), math.floor(c[1] + d[0] * s)))
    for (a, c) in cel:
        if W.leeg(a, 0, c):
            W.zet(a, 0, c, "red_carpet")
    # posts with a rope on both sides, with gaps
    rand_ = set()
    for (a, c) in cel:
        for (i, j) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if (a + i, c + j) not in cel and W.leeg(a + i, 0, c + j):
                rand_.add((a + i, c + j))
    for (a, c) in rand_:
        if a < -3 and (a // 5) % 3 != 1 and a > -19:
            W.zet(a, 0, c, "guhs:roze_lakhout_hek")
    return cel


def bouw(W, x=0, y=84, z=0):
    W0 = W
    W = W.verschoven(x, y, z)
    W.vorm(C - 22, -1, ZF, C + 22, -1, 18, lambda X, Y, Z_: ((X - C) / 19) ** 2 + ((Z_ - 6) / 10.5) ** 2 < 1, PLEIN)
    romp(W)
    hal(W)
    trappen(W)
    klim(W)
    winkel(W)
    loper(W)
    for (a, c, s, h, r) in ((-24, -8, "cherry", 6, 3.0), (25, -6, "cherry", 6, 3.0), (-27, 8, "cherry", 5, 2.6), (-26, -14, "cherry", 5, 2.6), (-20, -17, "birch", 6, 2.2)):
        Z.boom(W, a, c, s, h, r)
    for (a, c) in ((-18, 4), (-22, 17), (27, 4)):
        Z.struik(W, a, 0, c, 1.4, "flowering_azalea")
    for (a, c) in ((-10, 14), (12, 18), (-12, 2)):
        Z.lichtpaal(W, a, c)
    an = lambda i, *q: W.anker(TALE + i, *q)
    an("kast", C, 0, 24, 180, "poi z9_kast: on the carpet before the stairs")
    an("pad", -20, 0, 26, 270, "end of the carpet = end of the path (cut to the circle)")
    an("winkel", SX + 5, 0, SZ + 5, 180, "gebied z9_winkel (box: inside the shop, 9 x 6, feet 0..4)")
    an("winkel_deur", SX + 5, 0, SZ + 9, 180, "in front of the only door of the shop")
    for k, (a, c) in enumerate(((SX + 2, SZ + 2), (SX + 8, SZ + 2), (SX + 3, SZ + 5))):
        an("pakje_%d" % (k + 1), a, 0, c, 180, "z9:pakje: take invisible parcel %d" % (k + 1))
    an("pakje_af", C + 2, VL, ZF - 5, 180, "z9:pakje: put the parcels down before the throne")
    an("guheizer", C, VL, ZF - 7, 0, "npc z9_guheizer before his throne in the wardrobe")
    an("niks", SX + 8, 0, SZ + 2, 0, "npc z9_niks behind the counter")
    an("noppes", SX + 4, 0, SZ + 5, 0, "npc z9_noppes, shop")
    an("sleep", C - 3, 0, 23, 0, "npc z9_sleep (Pages Sleep en Slip, two spots: also z9_10_slip)")
    an("slip", C - 5, 0, 23, 0, "second page")
    an("zegthet", C + 4, 0, 23, 110, "npc z9_zegthet, in front at the carpet")
    an("sleep_start", C, 0, 22, 90, "z9:sleep: player takes the train here")
    an("sleep_eind", -18, 0, 25, 270, "z9:sleep: the parade ends here")
    an("slotbord", C + 7, 0, 20, 0, "slotbord (reads from the south), beside the stairs")
    an("klim_start", C + 9, VL, ZA + 3, 90, "climbing course: foot of the measuring tape")
    an("klim_doos", math.floor(C - 10.5), VL + 11, ZA + 6, 90, "climbing course: the top hat box")
    an("klim_top", C + 12, 23, ZF - 5, 270, "climbing course: end of the ribbon, the tape stair goes down")
    an("klim_eind", C - 4, VL, ZF - 2, 270, "climbing course: foot of the tape stair")
    an("strook_1", SX - 1, 0, SZ + 2, 90, "strip: on the empty hanger outside the shop's west wall")
    an("strook_2", math.floor(C - 10.5) + 1, VL + 11, ZA + 6, 90, "strip: in the top hat box")
    an("decor", C, 0, ZA - 4, 180, "decor block behind the wardrobe, before the middle of the curtain")
    for k, (a, c, w) in enumerate(((-9, 23, 0), (-13, 23, 0), (-7, 27, 180), (-11, 28, 180), (-15, 28, 180), (C + 5, 26, 90))):
        W.figuur("guh", a, 0, c, w, wat="publiek van de optocht (zonder kleren)")
    lijn = baan(W, [(q[0], .06, q[1]) for q in LOPER])
    W.beweeg("optocht", C, 0, 21, baan=lijn, wat2="parade: two trumpets 5.6 ahead, Guheizer, four bearers with poles (canopy without cloth) at 2.0 x 1.9, two pages 4.6 behind with the invisible train of 6")
    W.anker("anker_" + TALE + "cam_1", -14, 4, 31, 200, "camera of scene optocht, over the carpet")
    W.anker("anker_" + TALE + "cam_2", C + 9, 3, 28, 130, "camera of scene optocht, on Zegt-Het")
    W.beweeg("glijbaan_lint", C + 12, 23, ZF - 3, baan=baan(W, [(C + 12, 23, ZF - 2), (C - 2, VL, ZF - 2)]), wat2="slide down the tape stair")
    W.beweeg("kastdeuren", C, VL, ZF, wat2="doors stand open for good; they are blocks")
    W.deurregel("z9_winkel_deur", SX + 5, 0, SZ + 7, "cherry door, always usable; walls are barrier")
    decor(W0.verschoven(x, y, z))


SHOTS = [dict(naam="buiten", pos=(-24, 26, 74), kijk=(2, 16, 0), fov=58), dict(naam="binnen", pos=(1, VL + 8, 6), kijk=(2.5, VL + 6, -14), fov=84, licht=dict(amb=(1.0, .99, 1.0))),
         dict(naam="hal", pos=(C - 9.5, HAL + 3.2, ZF - 1.4), kijk=(C + 2.5, HAL + 1.6, ZA), fov=92, licht=dict(amb=(1.4, 1.38, 1.4))), dict(naam="winkel", pos=(14, 4.2, 27), kijk=(20.5, 3.4, 11), fov=64),
         dict(naam="poortje", pos=(-9, 4, 8), kijk=(3, 3, 1), fov=68), dict(naam="klim", pos=(-9, VL + 12, 2), kijk=(5, VL + 9, -15), fov=80, licht=dict(amb=(1.1, 1.1, 1.1)))]

if __name__ == "__main__":
    Z.proef(sys.modules[__name__], "10_guheizer", [(2, 0, 26)], SHOTS)
