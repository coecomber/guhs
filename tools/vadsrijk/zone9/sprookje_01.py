"""Zone 9, tale 01 De Toren met de Vlecht (variant C, De Wenteltrapvlecht): the braid is the stair, in half steps from the lawn to the balcony.

Local coordinates: (0, 0, 0) = middle of the circle (radius 30), y 0 = feet; the balcony looks SOUTH. The tower stands on (0, 4) like in the render.
The braid of blocks can be walked and may stay; a smooth hair model can be laid over it (W.beweging "vlecht_model" has its line).
python sprookje_01.py [keur] [foto] [klad] [tegels]
"""
import sys

import numpy as np

import kit9b as Z
from kit9b import A, F, B, N, Mix, hash3, trap, plaat, stam, luik, lantaarn, PI, BLAD, HANG, KETTING, VAT, KANDEL, dek, struik, math, baan

STRAAL = 30
DOOS = (-28, -32, 28, 32)
DIEP, HOOG = 8, 68
TALE = "z9_01_"
DZ = 4
H = 33                                                    # floor block of the room; feet on the balcony = H + 1
YB = H + 1
S = Mix(("stone_bricks", 60), ("andesite", 10), ("polished_andesite", 8), ("cracked_stone_bricks", 7), ("mossy_stone_bricks", 4), seed=5)
VOET = Mix(("mossy_stone_bricks", 4), ("mossy_cobblestone", 4), ("stone_bricks", 4), ("cobblestone", 2), seed=6)
DAK = Mix(("guhs:dakpan_lavendel", 6), ("guhs:dakpan_roze", 1), seed=2, vlek=3)
DON = "stripped_dark_oak_log"
# flights of the braid: r0, r1, y0, y1, angle0, angle1 (degrees, 90 = south, going down = angle decreasing)
VLUCHT = [(7.4, 10.3, YB, 28, 62, -44), (6.0, 9.0, 28, 13, -44, -384), (6.0, 9.2, 13, 0, -384, -713)]
STR = [("bamboo_mosaic", plaat("bamboo_mosaic")), ("guhs:campingmarkt_tentdoek_geel", plaat("guhs:campingmarkt_tentdoek_geel_plaat")),
       ("guhs:pleister_boter", plaat("guhs:pleister_boter_plaat"))]


def terrein(X, Z_, h, water, x, y, z):
    return Z.vlak_cirkel(X, Z_, h, water, x, y, z, STRAAL)


def decor(W):
    """Fixed scenery (blocks): blue hills and a row of trees; the sun and the cloud on its stalk open per player."""
    Z.boog(W, Z.Plaat(44, 46).heuvels("light_blue_concrete", (20, 26, 18, 30, 22, 24), 8.6), 28, steun=2)
    Z.klap(W, "01", "zon", 44, 28, 31, 41, 23, 18, "zon")
    Z.klap(W, "01", "wolk op een steel", 44, 28, 4, 18, 20, 22, "wolk")
    p = Z.Plaat(44, 28).heuvels("lime_terracotta", (9, 13, 8, 12, 9, 10), 8.6)
    for (a, h, q) in ((5, 14, 5), (14, 20, 6), (31, 19, 5), (39, 14, 5)):
        p.boom(a, h, q, "green_concrete" if a % 2 else "lime_concrete")
    Z.boog(W, p, 22)


def streng(W, half, rm=7.6):
    """Chevron of three strands along the braid (material function)."""
    def f(x, y, z):
        dx, dz = np.asarray(x) + .5, np.asarray(z) + .5
        a, r = np.arctan2(dz, dx), np.hypot(dx, dz)
        s = -a * 7.6 + np.abs(r - rm) * 1.5
        k = np.floor(s / 1.9).astype(int) % 5
        k = np.array([0, 1, 0, 2, 1])[k]
        ids = np.array([W.id(q[1 if half else 0]) for q in STR], np.uint16)
        return ids[k]
    return f


def hoek_hoogte(a):
    """Height of the braid at (continuous) angle a in degrees (62 .. -713)."""
    for (_, _, y0, y1, a0, a1) in VLUCHT:
        if a <= a0 and a >= a1:
            return y0 + (y1 - y0) * (a0 - a) / (a0 - a1)
    return YB if a > 62 else 0


def toren(W):
    prof = [5.95] * H
    W.omw(0, 0, -4, [7.6, 7.4, 7.0, 6.6], VOET)
    W.omw(0, 0, 0, prof, S)
    W.omw(0, 0, 0, prof[:6], VOET)
    for k in (11, 22):
        W.omw(0, 0, k, [5.95], "smooth_sandstone", hol=1.3)
    F.ramen(W, 0, 0, 5.9, 14, 3, 4, .85, "pink_stained_glass", "smooth_sandstone")
    F.ramen(W, 0, 0, 5.9, 25, 3, 4, .85, "pink_stained_glass", "smooth_sandstone")
    # room, roof
    F.kraag(W, 0, 0, 5.8, H - 2, "smooth_sandstone", 1.4, h=3)
    W.omw(0, 0, H, [7.2], stam(DON, "x"))
    W.omw(0, 0, YB, [6.8] * 8, Mix(("white_terracotta", 3), ("smooth_sandstone", 1), seed=2), hol=1.3)
    W.omw(0, 0, H, [5.4], "cherry_planks")
    for k in range(12):
        a = k / 12 * 2 * PI + .13
        W.vul(6.4 * math.cos(a), YB, 6.4 * math.sin(a), 6.4 * math.cos(a), YB + 7, 6.4 * math.sin(a), stam(DON))
    W.omw(0, 0, YB + 3, [6.95], stam(DON, "x"), hol=1.2)
    F.ramen(W, 0, 0, 6.8, YB + 4, 2, 6, .52, "pink_stained_glass")
    W.omw(0, 0, YB + 8, [9.0, 8.6] + F.dakprof(8.2, 16, 1.2), DAK, hol=2.2)
    W.omw(0, 0, YB + 8, [9.2], stam(DON, "x"), hol=1.2)
    W.omw(0, 0, YB + 8, [8.0], "cherry_planks")                          # ceiling
    F.vlaggenstok(W, 0, YB + 25, 0, 5, ((240, 130, 180), (255, 240, 200)), w=4)
    W.omw(-6.5, -5.3, H - 5, [.8, 1.4, 2.0] + [2.4] * 14, S)
    F.ramen(W, -6.5, -5.3, 2.4, H + 6, 2, 4, .4, "pink_stained_glass")
    W.omw(-6.5, -5.3, H + 12, F.dakprof(3.6, 9, 1.35), DAK)
    W.omw(0, 0, YB, [5.4] * 8, None)
    # balcony
    W.vul(-5, YB, 2, 4, YB + 6, 8, None)
    vl = lambda X, Y, Z_: (np.abs(X) < 5.1) & (Z_ < 9.9) & ((np.abs(X) < 4) | (Z_ < 8.9))
    W.vorm(-7, H, 3, 7, H, 11, vl, "cherry_planks")
    W.vorm(-7, H - 1, 3, 7, H - 1, 11, lambda X, Y, Z_: vl(X, Y, Z_) & (Z_ > 5), stam(DON, "x"))
    W.vul(-4, YB, 9, 3, YB, 9, "stripped_cherry_log[axis=x]")
    for q in (-5, 4):
        W.vul(q, YB, 6, q, YB, 8, "stripped_cherry_log[axis=z]")
        W.vul(q, YB, 5, q, YB + 7, 5, stam(DON))
    W.zet(-5, YB + 1, 7, lantaarn())
    W.zet(-5, YB + 1, 8, "potted_pink_tulip")
    W.zet(-4, YB + 1, 9, "potted_pink_tulip")
    for q in (-4.4, 4.4):
        W.balk((q, H - 2, 8.4), (q * .72, H - 8, 4.6), .75, (84, 58, 36))
    W.vul(-4, YB + 6, 4, 3, YB + 6, 4, "pink_wool")
    W.vul(-4, YB, 4, -4, YB + 5, 4, "pink_wool")
    W.vul(3, YB + 2, 4, 3, YB + 5, 4, "pink_wool")


def kamer(W):
    """Vlechtje's room: bath, tea table, bed, bookcase, the hair that is also the couch."""
    y = YB
    # bath
    W.vul(-5, y, -2, -3, y, 1, "smooth_quartz")
    W.vul(-4, y, -1, -4, y, 0, "water[level=0]")
    W.vul(-2, y, -1, -2, y, 0, plaat("smooth_quartz"))
    W.zet(-4, y + 1, -2, KANDEL); W.zet(-3, y + 1, 1, "potted_lily_of_the_valley")
    W.zet(-5, y + 1, 1, "lightning_rod[facing=up,powered=false,waterlogged=false]")
    # bookcase and mirror-less dressing table (north)
    W.vul(-2, y, -5, 2, y + 2, -5, "bookshelf")
    W.zet(0, y + 3, -5, "potted_azalea_bush"); W.zet(-2, y + 3, -5, KANDEL)
    # bed (east)
    W.vul(3, y, -2, 4, y, -2, "cherry_planks")
    N.bed(W, 3, y, -1, "east", "pink"); N.bed(W, 3, y, 0, "east", "pink")
    W.zet(4, y + 1, -2, KANDEL)
    W.zet(4, y, 1, VAT); W.zet(4, y + 1, 1, "potted_cornflower")
    # tea table in the middle, on the carpet
    W.vul(-1, y, -3, 2, y, 1, "pink_carpet")
    W.zet(0, y, -1, plaat("cherry", "top")); W.zet(1, y, -1, plaat("cherry", "top"))
    W.zet(0, y + 1, -1, "guhs:theepotje" if A.bestaat("guhs:theepotje") else "flower_pot")
    W.zet(1, y + 1, -1, "cake[bites=2]")
    W.zet(-1, y, -1, trap("cherry", "west")); W.zet(2, y, -1, trap("cherry", "east"))
    # hair on the floor: couch and train to the balcony
    for (a, c) in ((-1, 3), (0, 3), (1, 3), (0, 4), (1, 4), (0, 5), (1, 5), (1, 6), (2, 6), (1, 7), (2, 7), (3, 7), (2, 8), (3, 8)):
        W.zet(a, H, c, ("bamboo_mosaic", "guhs:campingmarkt_tentdoek_geel")[(a + c) % 2])
    W.vul(-3, y, 3, -2, y, 3, plaat("guhs:campingmarkt_tentdoek_geel_plaat"))
    W.zet(-2, y, 6, plaat("guhs:campingmarkt_tentdoek_geel_plaat")); W.zet(-3, y, 6, plaat("guhs:campingmarkt_tentdoek_geel_plaat"))
    # hanging lamp
    W.zet(0, y + 7, -2, KETTING); W.zet(0, y + 6, -2, HANG)
    for (a, c) in ((-3, 1), (3, 1), (-3, -3), (2, -3)):
        W.zet(a, y + 7, c, HANG)
    # shop of shampoo (ground floor)
    W.omw(0, 0, 0, [3.0] * 4, None)
    W.omw(0, 0, -1, [3.0], "spruce_planks")
    W.vul(-7, 0, -1, -3, 2, 0, None)
    W.vul(-7, -1, -1, -3, -1, 0, "mossy_stone_bricks")
    N.deur(W, -5, 0, -1, "east", "dark_oak")
    W.vul(-5, 2, -1, -5, 2, -1, S)
    W.vul(-5, 0, 0, -5, 2, 0, S); W.vul(-4, 0, 0, -4, 2, 0, S)
    W.vul(-4, 2, -1, -4, 2, -1, S)
    for k, (a, c) in enumerate(((1, -2), (2, -1), (2, 0), (1, 1))):
        W.zet(a, 0, c, "water_cauldron[level=%d]" % (k % 3 + 1))
    W.zet(0, 0, 2, VAT); W.zet(-1, 0, 2, VAT); W.zet(-1, 1, 2, KANDEL)
    W.vul(0, 3, 0, 0, 3, 0, HANG)
    W.bord(-1, 0, -2, ["SHAMPOO", "vier emmers", "en een", "tuinslang"], hout="cherry", rot=8)


def vlecht(W):
    for (r0, r1, y0, y1, a0, a1) in VLUCHT:
        N.ring_trap(W, 0, 0, r0, r1, y0, y1, a0, a1, streng(W, False), streng(W, True), vrij=3, dik=2)
    # outer rim (a bump of hair, so nobody slips off), belly, consoles, ribbons: per cell on the continuous angle
    lo, hi = -713, 62
    for x in range(-13, 13):
        for z in range(-13, 13):
            r = math.hypot(x + .5, z + .5)
            if not 5.6 < r < 11.6:
                continue
            w = math.degrees(math.atan2(z + .5, x + .5))
            for k in range(0, 3):
                a = w - 360 * k + (360 if w < -180 else 0)
                if not lo <= a <= hi:
                    continue
                fl = [q for q in VLUCHT if q[5] <= a <= q[4]][0]
                h = math.floor(hoek_hoogte(a) * 2 + 1e-6) / 2
                v = int(math.floor(h))
                if fl[1] < r <= fl[1] + 1.0 and a < 52 and h > .4:
                    m = streng(W, False)
                    W.vul(x, v - 1, z, x, v, z, m, keep=True)
                    if h > 2 and int(round(a)) % 23 < 3:
                        W.zet(x, v + 1, z, BLAD("flowering_azalea"), keep=True)
                if fl[0] + .7 < r <= fl[1] - .5 and h > 3.5:
                    W.zet(x, v - 3, z, streng(W, False), keep=True)
    # consoles
    for k in range(24):
        a = 40 - k * 29
        h = int(hoek_hoogte(a))
        if h < 6:
            continue
        c, s = math.cos(math.radians(a)), math.sin(math.radians(a))
        W.balk((5.4 * c, h - 3.5, 5.4 * s), (8.0 * c, h - 3.5, 8.0 * s), .5, (84, 58, 36))
        W.balk((5.6 * c, h - 5.5, 5.6 * s), (7.0 * c, h - 4.2, 6.6 * s), .5, (84, 58, 36))
    # ribbons: a band across the braid and a bow on the outside
    for k, a in enumerate((20, -110, -235, -360, -480, -600)):
        fl = [q for q in VLUCHT if q[5] <= a <= q[4]][0]
        wol, pl_ = (("pink_wool", plaat("guhs:pleister_roze_plaat")), ("guhs:pleister_aqua", plaat("guhs:pleister_aqua_plaat")))[k % 2]
        for x in range(-13, 13):
            for z in range(-13, 13):
                r = math.hypot(x + .5, z + .5)
                w = math.degrees(math.atan2(z + .5, x + .5))
                d = ((w - a + 180) % 360) - 180
                if fl[0] - .3 < r <= fl[1] + 1.1 and abs(math.radians(d)) * r < .75:
                    h = math.floor(hoek_hoogte(a + d) * 2 + 1e-6) / 2
                    v = int(math.floor(h))
                    W.vul(x, v - 2, z, x, v - 1, z, wol)
                    if "slab" in W.get(x, v, z) or "plaat" in W.get(x, v, z):
                        W.zet(x, v, z, pl_)
                    elif not W.leeg(x, v, z):
                        W.zet(x, v, z, wol)
        h = hoek_hoogte(a)
        c, s = math.cos(math.radians(a)), math.sin(math.radians(a))
        R = fl[1] + 1.4
        for q in (-1, 1):
            p = (R * c - s * q * 1.5, h - .2, R * s + c * q * 1.5)
            W.bol(p[0], p[1], p[2], 1.1, wol, ry=.9, keep=True)
            W.buis([(R * c, h - 1, R * s), (R * c - s * q * 1.0, h - 2.6, R * s + c * q * 1.0)], .6, wol, keep=True)
    # tail on the lawn: an open curl of half blocks, ends in a tuft
    P = [(8.2, .5, 1.0), (8.4, .5, 4.0), (8.8, .5, 7.5), (10.5, .5, 10.5), (13.5, .5, 11.5), (16.0, .5, 9.5), (16.4, .5, 6.4), (14.6, .5, 4.2), (12.6, .5, 4.6)]
    m = streng(W, True)
    for i in range(len(P) - 1):
        p, q = np.array(P[i]), np.array(P[i + 1])
        for t in np.linspace(0, 1, 14):
            c = p + (q - p) * t
            br = 1.7 - .9 * max(0, (i + t - 5) / 3)
            for x in range(math.floor(c[0] - 2), math.ceil(c[0] + 2)):
                for z in range(math.floor(c[2] - 2), math.ceil(c[2] + 2)):
                    if math.hypot(x + .5 - c[0], z + .5 - c[2]) < br and W.leeg(x, 0, z):
                        W.zet(x, 0, z, m)
    for (x, z) in ((15, 8), (16, 8), (15, 7), (16, 7), (14, 8)):
        if not W.leeg(x, 0, z):
            W.zet(x, 0, z, plaat("guhs:pleister_roze_plaat"))


def bouw(W, x=0, y=84, z=0):
    W0 = W
    W = W.verschoven(x, y, z + DZ)
    toren(W)
    vlecht(W)
    kamer(W)
    # a rail of cherry where the braid leaves the balcony (the floor there is hair)
    # number 17: the lodger's little house in the tower wall, beside the braid
    a17 = [a for a in np.arange(-384, -713, -.5) if abs(hoek_hoogte(a) - 8.5) < .02]
    a17 = float(a17[0]) if a17 else -500.0
    hc = math.radians(a17)
    nx, nz = math.floor(5.5 * math.cos(hc)), math.floor(5.5 * math.sin(hc))
    h17 = int(math.floor(hoek_hoogte(a17)))
    for (i, j) in ((0, 0),):
        W.vul(nx, h17, nz, nx, h17 + 1, nz, None)
        W.zet(nx, h17 - 1, nz, "cherry_planks")
        W.zet(nx, h17, nz, "flower_pot")
        W.zet(nx, h17 + 2, nz, "guhs:dakpan_roze")
    # nests: klitten
    def op_vlecht(a, r):
        c = math.radians(a)
        px, pz = math.floor(r * math.cos(c)), math.floor(r * math.sin(c))
        w = math.degrees(math.atan2(pz + .5, px + .5))
        d = ((w - a + 180) % 360) - 180
        return px, int(math.floor(math.floor(hoek_hoogte(a + d) * 2 + 1e-6) / 2)), pz
    # garden
    for k in range(30):
        aa = k * 2.4
        r = 9.8 + (k % 5) * 1.0
        if .0 < (aa % 6.283) < 3.4:
            continue
        struik(W, math.floor(r * math.cos(aa)), 0, math.floor(r * math.sin(aa)), 1.2, "flowering_azalea" if k % 2 else "azalea")
    for (a, c, s, hh, r) in ((-18, -9, "cherry", 6, 3.4), (17, -10, "cherry", 6, 3.2), (-19, 10, "birch", 6, 2.6)):
        Z.boom(W, a, c, s, hh, r)
    for (a, c) in ((6, 17), (-4, 18)):
        Z.lichtpaal(W, a, c)
    W.bord(4, 0, 12, ["NIET BELLEN", "TREKKEN", "KRIEBELT"], hout="cherry", rot=0)
    # the prince's bench
    W.vul(-8, 0, 12, -6, 0, 12, trap("cherry", "north"))
    an = lambda i, *q: W.anker(TALE + i, *q)
    an("toren", 2, 0, 20, 180, "poi z9_toren: on the lawn south of the tower")
    an("pad", 2, 0, 25, 180, "end of the path on the circle's south edge")
    an("optijd", -3, 0, 13, 200, "npc z9_optijd, foot of the tower (his bench is at -7, 12)")
    W.anker("anker_" + TALE + "paard", -11, 0, 13, 120, "his white horse, grey from waiting (figure)")
    an("toren_kamer", 0, YB, 2, 0, "gebied z9_toren_kamer (box: room and balcony, radius 7, feet 34..41)")
    an("vlechtje", -1, YB, 7, 0, "npc z9_vlechtje on the balcony, looks south")
    an("thee", 0, YB, 1, 180, "player spot at the tea table")
    an("uitkijk", -3, YB, 8, 0, "lookout 'top of the tower' (the text of the page can be read)")
    for k, (a, wat) in enumerate(((-560, "sparrow's nest"), (-300, "squirrel with a suitcase"), (a17, "the lodger's knot, number 17"))):
        an("klit_%d" % (k + 1), *op_vlecht(a, 7.4), 90, "teller z9_klit: green glitter on the steps: " + wat)
    an("huurder", *op_vlecht(a17, 6.6), 90, "npc z9_huurder, step seventeen, beside his door in the wall")
    an("vlecht_spel", *op_vlecht(30, 9.0), 0, "z9:vlecht: choose the strand three times (the sparrow points)")
    an("roetsj_op", *op_vlecht(50, 9.0), 90, "z9:roetsj: slide starts here")
    an("roetsj_af", 11, 0, 14, 0, "z9:roetsj: slide ends here, beside the tail")
    an("strook_1", 9, 0, 2, 270, "strip: under the lowest step of the braid") if W.leeg(9, 0, 2) else an("strook_1", 10, 0, 1, 270, "strip: under the lowest step of the braid")
    an("strook_2", -2, YB, -1, 90, "strip: in Vlechtje's bath (stand on the bath step)")
    an("slotbord", 7, 0, 19, 0, "slotbord (reads from the south), on the lawn")
    an("shampoo", -1, 0, 0, 90, "ground floor with the shampoo")
    an("decor", 0, 0, -17, 180, "decor block: in front of the middle of the scenery")
    decor(W0.verschoven(x, y, z))
    lijn = []
    for a in np.arange(60, -714, -6):
        c = math.radians(a)
        r = 8.8 if a > -44 else 7.6
        lijn.append((r * math.cos(c), hoek_hoogte(a), r * math.sin(c)))
    W.beweeg("roetsj", *lijn[0], baan=baan(W, lijn), wat2="slide along the braid, down only, speed ~7/s; the free cells above the steps are 3")
    W.beweeg("vlecht_model", *lijn[0], baan=baan(W, lijn), wat2="optional smooth braid model over the blocks (half width 1.6), see renders-sprookjes/_bron/vlecht.py haar_c")
    W.beweeg("haar_vlechtje", -1, YB, 7, wat2="hair model from Vlechtje's head over the cherry rail to the first step (3, 34, 8)")
    W.beweeg("vlag", 0, YB + 28, 0, wat2="pennant on the roof")


SHOTS = [dict(naam="buiten", pos=(14, 33, 77), kijk=(0, 29, 2), fov=58), dict(naam="boven", pos=(15, 46, 30), kijk=(1, 34, 6), fov=58), dict(naam="kamer", pos=(0.4, YB + 3.4, DZ + 7.6), kijk=(0, YB + 1.2, DZ - 5), fov=82, licht=dict(amb=(1.1, 1.08, 1.05))),
         dict(naam="voet", pos=(20, 7, 30), kijk=(5, 5, 6), fov=62)]

if __name__ == "__main__":
    Z.proef(sys.modules[__name__], "01_toren", [(2, 0, 27)], SHOTS)
