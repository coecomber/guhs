"""Zone 8, Het Gewei (Orde van de Hert): a wooden deer's head as the keep; its antlers are two living trees with platforms, spiral stairs,
bridges and slides. Render blueprint: renders-ridders/_bron/hert.py c().

bouw(W, x, y, z)  W = kit/adapter.Venster (terrain already in it), (x, y, z) = centre (default 4740, 80, -600; y = the ring town's
                  loophoogte). grondhoogte(X, Z, h) = the hill this castle wants (plan8 may use it as it is).
Frame: v = forward (the snout, to the south-east), q = sideways; q < 0 = the deer's LEFT (north-east), q > 0 = its right (south-west).
Way up: gate under the chin -> spiral in the head -> attic -> balcony -> ear -> spiral -> platform 1 -> spiral -> 2 -> spiral -> 3, on both sides.
"""
import math

import numpy as np

import rbouw as B
import rvorm as F
from burcht_zwaan import RICHT, TAFEL, TEGEN, VAT, Route, bed, deur_open, inrichten, stoel, stoep, vrije_lampen, wentel, yaw_van, zacht
from rkit import Mix, hash3
from rvorm import BLAD, PI, lantaarn, plaat, stam, trap

X0, Y0, Z0 = 4740, 80, -600
G, GP = 80, 88                                                     # ring town, head square
RX, RZ = 72.0, 68.0                                                # palisade
PLANK = Mix(("spruce_planks", 60), ("stripped_spruce_log[axis=y]", 16), ("oak_planks", 16), ("dark_oak_planks", 6), seed=3)
KOPER = Mix(("oxidized_cut_copper", 50), ("weathered_cut_copper", 26), ("oxidized_copper", 16), ("exposed_cut_copper", 5), seed=4, vlek=5)
DAKH = Mix(("dark_oak_planks", 5), ("dark_oak_wood[axis=y]", 2), ("moss_block", 1.2), ("spruce_planks", 1), seed=5)
VL = ((36, 112, 52), (214, 140, 70))
GLAS = "orange_stained_glass"
STAM = Mix(("spruce_wood[axis=y]", 34), ("oak_wood[axis=y]", 34), ("dark_oak_wood[axis=y]", 8), ("moss_block", 14), ("jungle_wood[axis=y]", 12), seed=3, vlek=4)
GL = Mix((BLAD("oak"), 46), (BLAD("birch"), 18), (BLAD("jungle"), 16), (BLAD("flowering_azalea"), 4), (BLAD("azalea"), 8), (BLAD("dark_oak"), 8), seed=2, vlek=8)
HOUT = Mix(("spruce_planks", 62), ("stripped_spruce_wood[axis=y]", 30), ("stripped_jungle_wood[axis=y]", 8), seed=3, vlek=7)
LICHTH = Mix(("stripped_oak_wood[axis=y]", 3), ("oak_planks", 3), ("birch_planks", 1), seed=3)
GEW = Mix(("stripped_oak_wood[axis=y]", 36), ("stripped_birch_wood[axis=y]", 18), ("oak_wood[axis=y]", 10), ("moss_block", 8), ("stripped_jungle_wood[axis=y]", 10), seed=3, vlek=5)
BL = Mix((BLAD("oak"), 50), (BLAD("jungle"), 22), (BLAD("flowering_azalea"), 8), (BLAD("azalea"), 12), seed=2, vlek=7)
DEK = Mix(("spruce_planks", 5), ("oak_planks", 1), seed=3)
KEI = Mix(("mossy_cobblestone", 2), ("cobblestone", 3), ("stone_bricks", 2), seed=2)
PAD = Mix(("dirt_path", 3), ("coarse_dirt", 2), ("packed_mud", 2), ("gravel", 1), seed=10)
SPL, KPL = plaat("spruce"), plaat("cobblestone")
STEUNH = "stripped_spruce_wood[axis=y]"
AN = math.radians(52)
FW = np.array([math.cos(AN), 0, math.sin(AN)])
SW = np.array([-FW[2], 0, FW[0]])
AF, AS = AN, math.atan2(SW[2], SW[0])
O = np.array([X0, GP, Z0], float)
L1, L2, L3, L4, L5 = 88, 97, 106, 116, 128                         # floors in the head


def P(v, h, q=0.0):
    return O + FW * v + np.array([0, h, 0]) + SW * q


def XZ(v, q=0.0):
    p = O + FW * v + SW * q
    return float(p[0]), float(p[2])


def XYZ(v, y, q=0.0):
    a, b = XZ(v, q)
    return a, y, b


def hk(v, q):
    """World angle of direction (v, q)."""
    return math.atan2(FW[2] * v + SW[2] * q, FW[0] * v + SW[0] * q)


# antlers: the two main limbs (same for both sides, q mirrored)
LIM = [(-5, 34, 6), (-7, 46, 16), (-9, 56, 28), (-9, 68, 38), (-6, 82, 43), (-2, 96, 42)]
P1, P2, P3 = (-9, 28), (-9, 38), (-6, 43)                          # platform centres (v, q)
H1, H2, H3 = 146, 158, 172                                         # their loophoogte
R1, R2, R3 = 10.5, 9.5, 8.6
OOR, HO = (1.0, 20.0), 131                                         # ear platform
T1, T2, T3 = (5.0, 23.5), (-22.6, 38.0), (5.0, 50.0)               # spiral towers: ear -> P1, P1 -> P2, P2 -> P3
RT = 3.5
STAT = (-6, 33.0)                                                  # cable station deck at P3
LB = (3.2, 37.4)                                                   # Lange Baan deck at the right P3
LBDIR = (.858, -.513)


def grondhoogte(X, Z, h):
    """Height field with the castle hill: flat 80 inside the palisade, a soft slope of 46 blocks around it."""
    s = (np.hypot((X - X0) / 80.0, (Z - Z0) / 76.0) - 1) * 78
    t = np.clip(s / 46.0, 0, 1)
    f = 1 - t * t * (3 - 2 * t)
    return h + (G - h) * f


def omtrek():
    """Outline in world x/z (default anchor): the ellipse that gets built on, with the five giant trees, and the far masts."""
    return dict(midden=(X0, Z0), palissade=(RX, RZ), bomenring=(102, 96), hoogte=G, x=(X0 - 104, X0 + 104), z=(Z0 - 98, Z0 + 98),
                poorten={"zuidoost": (4798, G, -560), "west": (4668, G, -598)}, lange_baan=lange_baan())


# ===================================================================================================== small parts
def doorgang(W, x, z, y, hoek, breed, hoog, diep, mat=None, vloer=None):
    """Square passage: hoek (rad) = walking direction."""
    c, s = math.cos(hoek), math.sin(hoek)
    b = W.box(x - diep, y - 1, z - diep, x + diep, y + hoog, z + diep)
    sl, X, Y, Z = b
    dx, dz = X + .5 - x, Z + .5 - z
    t, q = dx * c + dz * s, np.abs(-dx * s + dz * c)
    m = (np.abs(t) <= diep / 2) & (q <= breed / 2)
    W.put(sl, m & (Y >= y) & (Y < y + hoog), mat, X, Y, Z)
    if vloer:
        W.put(sl, m & (Y == y - 1), vloer, X, Y, Z)


def plateau(W, R, v, q, y, r, steun=True, rail=True, lampen=5, naar=None):
    """Round wooden platform (loophoogte y) with struts and hanging lanterns below."""
    x, z = XZ(v, q)
    W.omw(x, z, y - 2, [r - .6], "spruce_planks", hol=1.2, keep=True)
    R.schijf(x, z, y, r, DEK, rail=rail)
    if steun:
        n = max(5, int(r * .7))
        for k in range(n):
            a = k / n * 2 * PI
            W.buis([(x + math.cos(a) * (r - .8), y - 2.2, z + math.sin(a) * (r - .8)), (x + math.cos(a) * r * .3, y - 2.2 - r * .75, z + math.sin(a) * r * .3)], .62, STEUNH, keep=True)
    for k in range(lampen):
        a = k / lampen * 2 * PI + .7
        a_, b_ = x + math.cos(a) * (r - 1.2), z + math.sin(a) * (r - 1.2)
        if zacht(W.get(a_, y - 3, b_)):
            W.zet(a_, y - 3, b_, lantaarn(True))


def hut(W, v, q, y, r, h=4, dak=None, deur=0.0, vlag=False):
    """Round hut on a platform; deur = world angle of the doorway. Furnished with a stool, barrel and lamp."""
    x, z = XZ(v, q)
    dak = dak or DAKH
    W.omw(x, z, y, [r] * h, PLANK, hol=1.1)
    W.omw(x, z, y, [r - 1.1] * h, None)
    n = max(6, int(r * 2))
    for k in range(n):
        a = k / n * 2 * PI
        W.vul(x + math.cos(a) * (r - .3), y, z + math.sin(a) * (r - .3), x + math.cos(a) * (r - .3), y + h - 1, z + math.sin(a) * (r - .3), "dark_oak_log[axis=y]")
    F.ramen(W, x, z, r, y + 1, 2, max(4, n // 2), .35, GLAS)
    dh = int(r * 1.6) + 1
    W.omw(x, z, y + h, F.dakprof(r + 1.5, dh, 1.2), dak, hol=1.6)
    W.omw(x, z, y + h, [r + 1.6], "dark_oak_planks", hol=1.3)
    doorgang(W, x + math.cos(deur) * r, z + math.sin(deur) * r, y, deur, 1.8, 3, 3.2)
    W.zet(x, y + h + dh, z, "lightning_rod[facing=up,powered=false,waterlogged=false]")
    if vlag:
        F.vlaggenstok(W, x, y + h + dh, z, 4, VL, w=3)
    for (da, s) in ((PI, VAT), (PI - 1.0, "bookshelf"), (PI + 1.0, "crafting_table")):
        a_, b_ = x + math.cos(deur + da) * (r - 1.6), z + math.sin(deur + da) * (r - 1.6)
        if W.get(a_, y, b_) == "minecraft:air":
            W.zet(a_, y, b_, s)
    W.vul(x - r, y + h, z, x + r, y + h, z, "dark_oak_log[axis=x]")
    W.zet(x, y + h - 1, z, lantaarn(True))


def glijbaan(W, R, pts):
    """Slide (half pipe) along points; returns the centre line of its floor (for the rider)."""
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
    W.buis(fijn, 2.15, mat, plat=.95)
    W.buis(fijn + (0, 1.35, 0), 1.75, None)
    for p, u, y in ((fijn[0], fijn[1] - fijn[0], H2), (fijn[-1], fijn[-1] - fijn[-2], GP)):    # no lip at the ends
        u = np.array([u[0], u[2]]) / np.hypot(u[0], u[2])
        for t in np.arange(-3.2, 1.2, .4) if y == H2 else np.arange(-.6, 3.2, .4):
            for s in np.arange(-1.5, 1.6, .4):
                xx, zz = p[0] + u[0] * t - u[1] * s, p[2] + u[1] * t + u[0] * s
                for k in range(3):
                    W.zet(xx, y + k, zz, None)
                if y == H2:
                    W.zet(xx, y - 1, zz, DEK)
        if y == H2:
            for t in np.arange(-3.2, 2.2, .4):
                for s in (-2.8, -2.4, -2.0, 2.0, 2.4, 2.8):
                    xx, zz = p[0] + u[0] * t - u[1] * s, p[2] + u[1] * t + u[0] * s
                    W.zet(xx, y - 1, zz, DEK, keep=True)
                    if t > -1:
                        W.zet(xx, y, zz, "spruce_fence", keep=True)
    return fijn


def _ringpunt(a, s):
    """Point on the ellipse ring at angle a, s blocks outside (+) / inside (-) of the palisade."""
    x, z = RX * math.cos(a), RZ * math.sin(a)
    n = np.array([math.cos(a) / RX, math.sin(a) / RZ])
    n /= np.hypot(*n)
    return X0 + x + n[0] * s, Z0 + z + n[1] * s


# ===================================================================================================== parts
def _grond(W):
    sl, x, y, z = W.box(X0 - 80, G - 14, Z0 - 76, X0 + 80, G + 24, Z0 + 76)
    m = np.hypot((x + .5 - X0) / (RX + 4), (z + .5 - Z0) / (RZ + 4)) < 1
    W.put(sl, m & (y >= G), None, x, y, z)
    W.put(sl, m & (y < G - 1), "dirt", x, y, z, alleen=[0])
    W.put(sl, m & (y == G - 1), "grass_block[snowy=false]", x, y, z)
    # streets: ring street, gate road, west road
    d = np.hypot(x + .5 - X0, (z + .5 - Z0) * 1.03)
    n = np.asarray(hash3(x // 2, 0 * x, z // 2, 7))
    W.put(sl, m & (y == G - 1) & (np.abs(d - 44) < 2.6 + .8 * n), PAD, x, y, z)
    for (a, r0, r1) in ((36, 50, 78), (178, 44, 78), (42, 44, 58)):
        a = math.radians(a)
        c, s = math.cos(a), math.sin(a)
        t, q = (x + .5 - X0) * c + (z + .5 - Z0) * s, np.abs(-(x + .5 - X0) * s + (z + .5 - Z0) * c)
        W.put(sl, (y == G - 1) & (t > r0) & (t < r1) & (q < 2.8) & m, PAD, x, y, z)
    # the mound with the head square
    W.omw(X0, Z0, 74, [38 - .25 * k for k in range(14)], F.ROTS_NAT)
    W.omw(X0, Z0, GP - 1, [34.4], "grass_block[snowy=false]")
    W.omw(X0, Z0, GP, [34.8], F.ROTS_NAT, hol=1.3)
    F.kantelen(W, X0, Z0, 34.8, GP + 1, F.ROTS_NAT, vol_h=0)


def _kop(W, R):
    """The deer's head: outside as rendered, inside five floors."""
    W.buis([P(-4, 0), P(-4, 16), P(-2, 28), P(0, 36)], [16, 15, 14, 11], HOUT)
    W.buis([P(2, 30), P(12, 22), P(20, 13)], [10.5, 9, 6.6], HOUT)
    W.buis([P(16, 17), P(22, 11.5)], [7.2, 6.4], LICHTH)
    W.buis([P(8, 36), P(14, 27)], [3.0, 2.2], LICHTH)
    W.bol(*P(13.2, 38), 3.4, LICHTH)
    W.bol(*P(27, 13.5), 3.4, "black_concrete", ry=2.6)
    for q in (-1, 1):
        W.bol(*P(9.5, 31, q * 9.6), 4.2, LICHTH)
        W.bol(*P(11.6, 31.0, q * 10.4), 3.2, "black_concrete")
        W.bol(*P(14.2, 32.4, q * 10.2), 1.2, "white_concrete")
        W.buis([P(-3, 36, q * 11), P(-5, 39, q * 19), P(-6, 37, q * 26)], [3.4, 4.2, 1.6], HOUT)
        W.buis([P(-2, 36, q * 13), P(-3.4, 38.4, q * 19), P(-4.4, 37, q * 24)], [1.8, 2.6, 1.0], LICHTH)
    cx, cz = XZ(-4)
    W.omw(cx, cz, GP - 3, [16] * 3, F.ROTS_NAT)
    # hollow
    for y in range(GP, 128):
        h = y - GP
        c = XZ(float(np.interp(h, [0, 16, 28, 36], [-4, -4, -2, 0])))
        W.omw(c[0], c[1], y, [float(np.interp(h, [0, 16, 28, 36, 40], [16, 15, 14, 11, 10])) - 2.2], None)
    for L, v0 in ((L1, 0), (L2, 0), (L3, 0), (L4, 0)):              # light wainscot, two high, around every floor
        for y in (L, L + 1):
            h = y - GP
            c = XZ(float(np.interp(h, [0, 16, 28, 36], [-4, -4, -2, 0])))
            W.omw(c[0], c[1], y, [float(np.interp(h, [0, 16, 28, 36, 40], [16, 15, 14, 11, 10])) - 1.2], "stripped_oak_wood[axis=y]" if y == L else "oak_planks", hol=1.0)
    # crest: eaves, copper cone, pole
    W.omw(cx, cz, 126, [13.6, 13.4], DAKH, hol=2)
    W.omw(cx, cz, 128, F.dakprof(12.5, 13, 1.1), KOPER, hol=2)
    for k in range(9):
        W.omw(cx, cz, 128 + k, [max(.5, 12.5 * (1 - k / 13) ** 1.1 - 2)], None)
    F.vlaggenstok(W, cx, GP + 52, cz, 6, VL, w=5, hh=2.4)
    for k in range(12):
        a2 = k / 12 * 2 * PI
        W.buis([(cx + 15.6 * math.cos(a2), GP, cz + 15.6 * math.sin(a2)), (cx + 14.4 * math.cos(a2), GP + 20, cz + 14.4 * math.sin(a2))], 1.2, "dark_oak_wood[axis=y]")
    for yy in (5, 13, 22):
        for k in range(10):                                         # windows through the whole wall
            a = .3 + yy + k * 2 * PI / 10
            for d in np.arange(12.0, 17.5, .4):
                xx, zz = cx + math.cos(a) * d, cz + math.sin(a) * d
                for y in range(GP + yy, GP + yy + 3):
                    if not zacht(W.get(xx, y, zz)):
                        W.zet(xx, y, zz, GLAS if zacht(W.get(cx + math.cos(a) * (d + 1.1), y, cz + math.sin(a) * (d + 1.1))) else None)
    # floors
    for L, r, v in ((L1, 14.2, -4), (L2, 13.6, -4), (L3, 13.1, -4), (L4, 12.4, -2), (L5, 11.6, -4)):
        W.omw(*XZ(v), L - 1, [r], Mix(("spruce_planks", 3), ("oak_planks", 2), ("dark_oak_planks", 1), seed=L))
        if L > L1:
            W.omw(*XZ(v), L - 2, [r], "dark_oak_log[axis=x]", hol=1.2)
        c = XZ(v)
        for i in range(-15, 16):
            for k in range(-15, 16):
                if math.hypot(math.floor(c[0]) + i + .5 - c[0], math.floor(c[1]) + k + .5 - c[1]) <= r:
                    R.vloer(math.floor(c[0]) + i, math.floor(c[1]) + k, L)
    # gate under the chin
    g = P(13, 0)
    F.poort(W, g[0], g[2], GP, 52, 6, 8, 12)
    doorgang(W, *XZ(11), GP, AN, 5, 5, 12, vloer=KEI)
    for q in (-1, 1):
        h_ = P(11.4, 10, q * 8.8)
        F.vaandel(W, h_[0], h_[1] + 1, h_[2], 52 + 90, 3, 7, "hert")
        for dy in (-1, -4):
            for i in (-1, 0, 1):
                for t in range(1, 6):
                    W.zet(*(h_ - FW * t * .7 + SW * i * .7 + (0, dy, 0)), "dark_oak_planks", keep=True)
    # eyes: you can look out of them
    for q in (-1, 1):
        for y in range(L4, L4 + 7):
            for v in np.arange(2, 15, .4):
                for s in np.arange(-1.6, 1.7, .4):
                    e = P(v, 0, q * (v * .86 + .6) + 0) + SW * s * q
                    W_ = W.get(e[0], y, e[2])
                    if zacht(W_):
                        continue
                    d = math.sqrt(sum((a - b) ** 2 for a, b in zip((e[0], y + .5, e[2]), P(11.6, 31.0, q * 10.4))))
                    if L4 + 1 <= y < L4 + 5 and v < 14:
                        if 2.2 < d < 3.4 and v > 9:
                            W.zet(e[0], y, e[2], "black_stained_glass")
                        elif d <= 2.2 or v <= 10:
                            W.zet(e[0], y, e[2], None)
                    elif y == L4 and v < 9:
                        W.zet(e[0], y, e[2], None)
    for q in (-1, 1):                                               # eye floors
        for v in np.arange(4, 11.6, .4):
            for s in np.arange(-1.6, 1.7, .4):
                e = P(v, 0, q * (v * .86 + .6)) + SW * s * q
                if W.get(e[0], L4, e[2]) == "minecraft:air" and zacht(W.get(e[0], L4 - 1, e[2])):
                    W.zet(e[0], L4 - 1, e[2], "spruce_planks")


def _gewei(W):
    """The two antlers: limbs, branches, leaf balls."""
    for q in (-1, 1):
        hoofd = [P(a, b, q * c) for a, b, c in LIM]
        W.buis(hoofd, [5.4, 4.8, 4.4, 3.8, 3.0, 1.2], GEW)
        m23, m34, m45 = (hoofd[2] + hoofd[3]) / 2, (hoofd[3] + hoofd[4]) / 2, hoofd[4] * .45 + hoofd[5] * .55
        for (b, e, r) in ((hoofd[1], P(8, 62, q * 16.5), 3.4), (m23, P(7, 71, q * 34), 3.0), (m34, P(-19, 84, q * 30), 2.8), (m34, P(-5, 79, q * 58), 2.6),
                          (m45, P(8, 95, q * 49), 2.2), (m45, P(-16, 98, q * 46), 2.2), (m23, P(-25, 68, q * 22), 2.6)):
            m = (b + e) / 2 + (0, -1.2, 0)
            W.buis([b, m, e], [r, r * .8, .9], GEW)
            W.bol(e[0], e[1] + 1.5, e[2], 5.6, BL, ry=4.2, keep=True, ruis=.3, seed=int(abs(e[0])) % 7)


def _kopstijl(W, R):
    """Spiral in the head, attic doors, balconies, ear platforms."""
    c = XZ(-8)
    wentel(R, c, L1, L5, .8, 4.2, AF + .6, AF + .6, DEK, SPL, spil="stripped_dark_oak_wood[axis=y]", spoed=10, hek="dark_oak_fence", draag="dark_oak_planks",
           vloeren=(L2, L3, L4, L5), spil_op=3)
    for q in (-1, 1):
        a = hk(math.cos(.87), math.sin(.87) * q)
        p0 = XZ(-4 + 6.5 * math.cos(.87), q * 6.5 * math.sin(.87))
        cc = XZ(-4 + 12.0 * math.cos(.87), q * 12.0 * math.sin(.87))
        doorgang(W, cc[0], cc[1], L5, a, 2.6, 3, 9.5)
        # dormer
        for d in (11.5, 12.5, 13.5):
            for s in (-2, -1, 0, 1, 2):
                xx, zz = XZ(-4 + d * math.cos(.87) - s * math.sin(.87), q * (d * math.sin(.87) + s * math.cos(.87)))
                W.zet(xx, L5 + 3, zz, "oxidized_cut_copper")
                if abs(s) == 2:
                    for y in range(L5, L5 + 3):
                        W.zet(xx, y, zz, "stripped_dark_oak_log[axis=y]", keep=True)
        pts = [(*XZ(-4 + 8.4 * math.cos(.87), q * 8.4 * math.sin(.87)), L5), (*XZ(3.2, q * 8.6), L5), (*XZ(5.2, q * 11.0), L5 + 1.0), (*XZ(7.2, q * 14.0), L5 + 2.2),
               (*XZ(5.8, q * 16.8), HO), (*XZ(3.6, q * 18.6), HO)]
        R.pad([(x, y, z) for (x, z, y) in pts], 1.4, DEK, SPL, hek="dark_oak_fence")
        W.buis([P(4, 38.5, q * 10), P(6, 38.6, q * 13.6)], .8, STEUNH, keep=True)
        plateau(W, R, OOR[0], q * OOR[1], HO, 4.8, steun=False, lampen=0)
        for (dv, dq) in ((3.5, 3.5), (3.5, -3.5), (-3, 4), (4.6, 0)):
            W.buis([P(OOR[0] + dv, 41.6, q * (OOR[1] + dq)), P(-3.2, 37, q * 19)], .65, STEUNH, keep=True)
        x, z = XZ(0, q * 20)
        W.omw(x, z, HO - 2, [4.0], "spruce_planks", keep=True)


def _toren(W, R, c, y0, y1, van, naar):
    """Open spiral stairs around a pole between two levels; van / naar = (v, q) it comes from / goes to."""
    x, z = XZ(*c)
    a0, a1 = hk(van[0] - c[0], van[1] - c[1]), hk(naar[0] - c[0], naar[1] - c[1])
    r = 1 if c[1] > 0 else -1
    wentel(R, (x, z), y0, y1, .8, RT, a0, a1, DEK, SPL, spil="stripped_spruce_wood[axis=y]", spoed=7.4, richting=r, hek="spruce_fence", spil_op=5)
    W.zet(x, y1 + 5, z, lantaarn())


def _tussen(c, d, r0, r1):
    """Points on the line c -> d: at r0 from c and at r1 before d."""
    c, d = np.array(c, float), np.array(d, float)
    L = np.linalg.norm(d - c)
    u = (d - c) / L
    return c + u * r0, d - u * r1


def _platforms(W, R):
    uit = {}
    for q in (-1, 1):
        S = lambda p: (p[0], p[1] * q)
        links = q < 0
        plateau(W, R, *S(P1), H1, R1)
        plateau(W, R, *S(P2), H2, R2)
        plateau(W, R, *S(P3), H3, R3, rail=not links)
        plateau(W, R, *S(STAT), H3, 3.4, lampen=2)
        W.buis([P(STAT[0], H3 - GP - 2, q * STAT[1]), P(-6.5, 78, q * 41)], .8, STEUNH, keep=True)
        # spiral towers
        x, z = XZ(*S(T2))
        for c, y in ((T2, H1), (T3, H2)):
            xx, zz = XZ(*S(c))
            R.schijf(xx, zz, y, RT + .2, DEK)
            W.buis([P(c[0], y - GP - 2.5, q * c[1]), P(c[0], y - GP - 5.5, q * c[1])], [1.6, .7], STEUNH)
        _toren(W, R, S(T1), HO, H1, S(OOR), S(P1))
        _toren(W, R, S(T2), H1, H2, S(P1), S(P2))
        _toren(W, R, S(T3), H2, H3, S(P2), S(P3))
        # base of tower 1 stands on the ear platform
        xx, zz = XZ(*S(T1))
        R.schijf(xx, zz, HO, RT + .2, DEK)
        # gangways (tower head -> platform, platform -> tower foot)
        for (a, b, y, ra, rb) in ((T1, P1, H1, 2.6, R1 - 1.5), (P1, T2, H1, R1 - 1.5, 2.6), (T2, P2, H2, 2.6, R2 - 1.5), (P2, T3, H2, R2 - 1.5, 2.6), (T3, P3, H3, 2.6, R3 - 2.2)):
            p, d = _tussen(S(a), S(b), ra, rb)
            p_, d_ = XZ(*p), XZ(*d)
            R.pad([(p_[0], y, p_[1]), (d_[0], y, d_[1])], 1.3, DEK, SPL, dik=1)
            m = (np.array(S(a)) + np.array(S(b))) / 2
            W.buis([P(m[0], y - GP - 1.6, m[1]), P(b[0], y - GP - 5, q * b[1]) if b in (P1, P2, P3) else P(a[0], y - GP - 5, q * a[1])], .6, STEUNH, keep=True)
        # huts
        hut(W, *S((-4.3, 21.3)), H1, 2.9, 4, KOPER, deur=hk(-.9, .5 * q), vlag=True)
        hut(W, *S((-3.4, 32.2)), H2, 2.5, 4, DAKH, deur=hk(-.7, .7 * q), vlag=True)
        hut(W, *S((-14.4, 43.6)), H2, 2.5, 3, KOPER, deur=hk(.7, -.7 * q))
        if not links:
            hut(W, *S((-10.6, 47.0)), H3, 2.5, 4, KOPER, deur=hk(.8, -.5 * q), vlag=True)
        # slide from platform 2 along the cheek
        p0 = P(*[P2[0], 70, q * P2[1]])
        pts = [p0 + FW * 7, p0 + FW * 16 + (0, -9, 0) + SW * q * 4, p0 + FW * 22 + (0, -22, 0) - SW * q * 6, p0 + FW * 22 + (0, -36, 0) - SW * q * 16, P(24, 4, q * 18), P(26, .5, q * 12)]
        fj = glijbaan(W, R, pts)
        uit["glij_links" if links else "glij_rechts"] = fj
        for p in fj[:4]:
            for a in range(-2, 3):
                for b in range(-2, 3):
                    if math.hypot(a, b) < 2.3:
                        R.vloer(math.floor(p[0]) + a, math.floor(p[2]) + b, H2)
    # bridges between the antlers
    for (y, p, r, zak) in ((H1, P1, R1, 4.0), (H2, P2, R2, 4.0)):
        n = 30
        a, b = -(p[1] - r + 1.2), p[1] - r + 1.2
        pts = []
        for i in range(n + 1):
            t = i / n
            x, z = XZ(p[0], a + (b - a) * t)
            pts.append((x, y - zak * 4 * t * (1 - t), z))
        R.pad(pts, 1.7, DEK, SPL)
        for s in (-1, 1):                                           # end posts with a lamp
            for e in (XYZ(p[0] + s * 2.4, y, a - .6), XYZ(p[0] + s * 2.4, y, b + .6)):
                W.vul(e[0], y - 1, e[2], e[0], y + 2, e[2], "stripped_dark_oak_log[axis=y]")
                W.zet(e[0], y + 3, e[2], lantaarn())
    return uit


def _geweizaal(W, R):
    """Left top: the antler hall of Heer Loof, round, with the living limb through the middle."""
    x, z = XZ(P3[0], -P3[1])
    y = H3
    W.omw(x, z, y, [8.6] * 6, PLANK, hol=1.1)
    for y_ in range(y, y + 6):                                      # clear the ring room, keep the limb
        for i in range(-9, 10):
            for k in range(-9, 10):
                d = math.hypot(i, k)
                c = math.floor(x) + i, math.floor(z) + k
                if d < 7.6 and zacht(W.get(c[0], y_, c[1])):
                    W.zet(c[0], y_, c[1], None)
    for k in range(16):
        a = k / 16 * 2 * PI
        W.vul(x + math.cos(a) * 8.2, y, z + math.sin(a) * 8.2, x + math.cos(a) * 8.2, y + 5, z + math.sin(a) * 8.2, "dark_oak_log[axis=y]")
    F.ramen(W, x, z, 8.6, y + 1, 3, 16, PI / 16, GLAS)
    W.omw(x, z, y + 6, [9.8], "dark_oak_planks", hol=2.4)
    W.omw(x, z, y + 6, F.dakprof(9.6, 10, 1.15), KOPER, hol=2.0)
    for d, c in ((T3, 0), (STAT, 0)):
        a = hk(d[0] - P3[0], -(d[1] - P3[1]))
        doorgang(W, x + math.cos(a) * 8.2, z + math.sin(a) * 8.2, y, a, 2.6, 3, 4.4, vloer=DEK)
    for k in range(6):
        a = k / 6 * 2 * PI + .3
        a_, b_ = x + math.cos(a) * 6.0, z + math.sin(a) * 6.0
        W.zet(a_, y + 6, b_, "dark_oak_planks")
        W.zet(a_, y + 5, b_, lantaarn(True))
    return x, z


def _inrichting_kop(W):
    """Furniture on the five floors."""
    def z_(v, q, y, s):
        x, zz = XZ(v, q)
        if W.get(x, y, zz) == "minecraft:air":
            W.zet(x, y, zz, s)
    for k in range(8):
        a = k / 8 * 2 * PI + .4
        x, zz = XZ(-3 + 10.8 * math.cos(a), 10.8 * math.sin(a))
        if W.get(x, L2 - 2, zz) == "minecraft:air":
            W.zet(x, L2 - 2, zz, lantaarn(True))
    # 88: great hall: two long tables, hearth at the side, green runner from the gate
    for v in np.arange(-2, 9, .5):
        for s in (-.8, 0, .8):
            x, zz = XZ(v, s)
            if W.get(x, GP, zz) == "minecraft:air" and not zacht(W.get(x, GP - 1, zz)):
                W.zet(x, GP, zz, "green_carpet")
    fs = B.facing_van(SW[0], SW[2])
    for q in (-1, 1):
        for v in np.arange(-3, 6, 1.4):
            z_(v, q * 6, GP, TAFEL)
            z_(v, q * 7.6, GP, stoel(fs if q < 0 else TEGEN[fs]))
            z_(v, q * 4.4, GP, stoel(TEGEN[fs] if q < 0 else fs))
        for v in (-9, -11):
            z_(v, q * 8, GP, VAT)
            z_(v, q * 9.2, GP, VAT)
        z_(4, q * 10, GP, "bookshelf")
        z_(6, q * 8.8, GP, "decorated_pot[cracked=false,facing=north,waterlogged=false]")
        for v in (-12.5, -13.5):
            x, zz = XZ(v, q * 3)
            z_(v, q * 3, GP, "cobblestone")
    x, zz = XZ(-15.2, 0)
    for s in (-1, 0, 1):                                            # hearth at the back, behind the stairs
        x, zz = XZ(-14.8, s * 1.2)
        W.vul(x, GP, zz, x, GP + 3, zz, "cobblestone")
    x, zz = XZ(-14.0, 0)
    W.zet(x, GP, zz, "campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]")
    # 97: bow makers
    for (v, q, s) in ((4, 8, "fletching_table"), (6, 6, "fletching_table"), (4, -8, "target[power=0]"), (6, -6, "target[power=0]"), (-2, 11, VAT), (-4, 11, "stonecutter[facing=north]"),
                      (-2, -11, VAT), (-4, -11, "crafting_table"), (8, 0, TAFEL), (-12, 6, "bookshelf"), (-12, -6, "bookshelf"), (-13, 5, "bookshelf"), (2, 10, VAT), (2, -10, "smithing_table")):
        z_(v, q, L2, s)
    # 106: dormitory
    for q in (-1, 1):
        for v in (-6, -2.5, 1, 4.5):
            f = B.facing_van(SW[0] * q, SW[2] * q)
            x, zz = XZ(v, q * 8.4)
            dx, dz = RICHT[f]
            if W.get(x, L3, zz) == "minecraft:air" and W.get(x + dx, L3, zz + dz) == "minecraft:air":
                bed(W, x, L3, zz, f, "green")
            z_(v + 1.6, q * 9.2, L3, VAT)
        z_(7, q * 5, L3, "bookshelf")
    for s in (-2, 0, 2):
        z_(8.6 - abs(s) * .3, s * 1.2, L3, "guhs:guh_kast[facing=%s,open=false]" % B.facing_van(-FW[0], -FW[2]))
    # 116: the eye room: benches towards the eyes, a map table
    for q in (-1, 1):
        z_(1, q * 4, L4, "guhs:guh_bank[facing=%s]" % B.facing_van(FW[0] * .7 + SW[0] * q, FW[2] * .7 + SW[2] * q))
        z_(6.5, q * 2.5, L4, "bookshelf")
    z_(3, 0, L4, "cartography_table")
    z_(7.5, 0, L4, VAT)
    # 128: attic
    for (v, q, s) in ((-12, 0, VAT), (-10.5, 4, VAT), (-10.5, -4, "bookshelf"), (3.5, 0, "guhs:theetafel[gedekt=true]")):
        z_(v, q, L5, s)
    # glowing knots in the wall and lamps under every floor
    for L, v, rr in ((L1, -4, 13.6), (L2, -4, 13.2), (L3, -4, 12.8), (L4, -2, 12.0)):
        for k in range(10):
            a = k / 10 * 2 * PI + .62
            x, zz = XZ(v)
            for d in np.arange(rr - 1.5, rr + 2.5, .3):
                xx, z2 = x + math.cos(a) * d, zz + math.sin(a) * d
                if not zacht(W.get(xx, L + 3, z2)):
                    if "glass" not in W.get(xx, L + 3, z2):
                        W.zet(xx, L + 3, z2, "shroomlight")
                    break
    for L, r in ((L2, 8), (L3, 8), (L4, 7), (L5, 6)):
        for k in range(6):
            a = k / 6 * 2 * PI + .4
            x, zz = XZ(-3 + r * math.cos(a), r * math.sin(a))
            for y in (L - 2, L - 3):
                if W.get(x, y, zz) == "minecraft:air" and not zacht(W.get(x, y + 1, zz)):
                    W.zet(x, y, zz, lantaarn(True))
                    break
    x, zz = XZ(-3, 0)
    for y in range(L5 + 3, L5 + 13):
        if not zacht(W.get(XZ(-1)[0], y, XZ(-1)[1])):
            W.zet(XZ(-1)[0], y - 1, XZ(-1)[1], lantaarn(True))
            break


def _inrichting_gewei(W):
    def z_(v, q, y, s):
        x, zz = XZ(v, q)
        if W.get(x, y, zz) == "minecraft:air":
            W.zet(x, y, zz, s)
            return True
    # left platform 1: shooting floor. Three targets on a frame that sticks out to the front (over nothing), hit from the railing
    for i, (v, q) in enumerate(((8.5, -33.5), (9.5, -36.5), (7.5, -39.0))):
        p = XYZ(v, H1 + 1, q)
        W.zet(*p, "target[power=0]")
        W.zet(p[0], p[1] - 1, p[2], "spruce_fence")
        e = XZ(-1.5, -30.5 - i * 2)
        for (a, b, c, as_) in W.lijn((e[0], H1 - 2 + .5, e[1]), (p[0], H1 - 2 + .5, p[2])):
            W.zet(a, b, c, "stripped_spruce_log[axis=%s]" % as_, keep=True)
        W.zet(p[0], H1 - 1, p[2], "spruce_fence")
        W.zet(p[0], H1 - 2, p[2], "stripped_spruce_log[axis=y]")
    for (v, q, s) in ((-13.5, -22.5, "fletching_table"), (-15.5, -24.5, VAT), (-16.5, -27, "target[power=0]"), (-12, -19.8, VAT), (-2.2, -35, "hay_block[axis=y]"), (-14, -34.5, "guhs:guh_bank[facing=north]")):
        z_(v, q, H1, s)
    # right platform 1: the rope workshop
    for (v, q, s) in ((-13.5, 22.5, "loom[facing=north]"), (-15.5, 24.5, VAT), (-16.5, 27, "crafting_table"), (-12, 19.8, VAT), (-2.2, 35, "hay_block[axis=y]"), (-14, 34.5, "smithing_table"),
                      (-1.2, 31.5, "grindstone[face=floor,facing=north]")):
        z_(v, q, H1, s)
    for q in (-1, 1):
        for (v, w, s) in ((-12, 31.5, VAT), (-16.6, 36, "guhs:guh_bank[facing=north]"), (-9, 46.2, "azalea")):
            z_(v, q * w, H2, s)
    # the antler hall: Loof's seat by the limb, the empty chair of twigs, moss, saplings
    x, z = XZ(P3[0], -P3[1])
    for (v, q, s) in ((-6 - 4.6, -43 - 1.0, "moss_block"), (-6 - 5.6, -43 - 2.2, "flowering_azalea"), (-6 - 5.4, -43 + .6, "azalea"), (-6 + 1.5, -43 - 6.2, "flowering_azalea"), (-6 + 5.4, -43 + 2.6, "bookshelf"),
                      (-6 - 2.0, -43 + 5.8, VAT), (-6 - 3.4, -43 - 5.4, "bookshelf")):
        z_(v, q, H3, s)
    p = XYZ(-6 - 1.2, H3, -43 - 6.2)                                # chair of twigs
    W.zet(*p, "mangrove_roots[waterlogged=false]")
    W.zet(p[0], H3 + 1, p[2], "spruce_pressure_plate[powered=false]")
    for k in range(40):                                             # moss carpet around the limb
        a, d = k * 2.4, 3.6 + (k % 5) * .4
        xx, zz = x + math.cos(a) * d, z + math.sin(a) * d
        if W.get(xx, H3, zz) == "minecraft:air" and not zacht(W.get(xx, H3 - 1, zz)):
            W.zet(xx, H3, zz, "moss_carpet")


def _stations(W, R):
    """Cable station frames: top-to-top line, Lange Baan, gates in the railings."""
    punten = {}
    for q in (-1, 1):
        for s in (-2.4, 2.4):
            x, z = XZ(STAT[0] + s, q * (STAT[1] - 1.5))
            W.vul(x, H3 - 1, z, x, H3 + 5, z, "stripped_dark_oak_log[axis=y]")
        for (x, y, z, as_) in W.lijn(XYZ(STAT[0] - 2.4, H3 + 5, q * (STAT[1] - 1.5)), XYZ(STAT[0] + 2.4, H3 + 5, q * (STAT[1] - 1.5))):
            W.zet(x, y, z, "stripped_dark_oak_log[axis=%s]" % as_)
        x, z = XZ(STAT[0], q * (STAT[1] - 1.5))
        W.zet(x, H3 + 4, z, "chiseled_copper")
    a, b = XYZ(STAT[0], H3 + 4.5, STAT[1] - 2.2), XYZ(STAT[0], H3 + 4.5, -(STAT[1] - 2.2))
    a, b = np.array(a), np.array(b)
    for i in range(40):
        t0, t1 = i / 40, (i + 1) / 40
        pa, pb = (a + (b - a) * t - (0, 20 * t * (1 - t), 0) for t in (t0, t1))
        for (x, y, z, as_) in W.lijn(pa, pb):
            W.zet(x, y, z, "dark_oak_fence", keep=True)
    punten["z8_vliegbaan_1"] = dict(van=XYZ(STAT[0], H3, STAT[1]), naar=XYZ(STAT[0], H3, -STAT[1]), zak=5, kabel_y=H3 + 4.5)
    # Lange Baan deck on the right top
    plateau(W, R, *LB, H3, 3.6, lampen=2)
    W.buis([P(LB[0], H3 - GP - 2, LB[1]), P(-5, 80, 42)], .8, STEUNH, keep=True)
    u = np.array(LBDIR)
    n = np.array([-u[1], u[0]])
    for s in (-2.4, 2.4):
        x, z = XZ(*(np.array(LB) + u * 1.6 + n * s))
        W.vul(x, H3 - 1, z, x, H3 + 5, z, "stripped_dark_oak_log[axis=y]")
    e0, e1 = XZ(*(np.array(LB) + u * 1.6 - n * 2.4)), XZ(*(np.array(LB) + u * 1.6 + n * 2.4))
    for (x, y, z, as_) in W.lijn((e0[0], H3 + 5, e0[1]), (e1[0], H3 + 5, e1[1])):
        W.zet(x, y, z, "stripped_dark_oak_log[axis=%s]" % as_)
    x, z = XZ(*(np.array(LB) + u * 1.6))
    W.zet(x, H3 + 4, z, "chiseled_copper")
    punten["z8_lange_baan"] = lange_baan()
    # the counterweights of z8:puzzel_hert hang on a rack next to it
    for i in range(5):
        x, z = XZ(*(np.array(LB) - u * (1.0) + n * (2.9)) + np.array([0, 0]))
        break
    return punten


def lange_baan():
    """Points of the Lange Baan (x, y, z of the cable): deck -> three masts -> the tournament field. The masts are built by mast()."""
    s = np.array([*XZ(*(np.array(LB) + np.array(LBDIR) * 1.8))])
    e = np.array([5060.0, -440.0])
    uit = [(round(float(s[0]), 1), H3 + 4.5, round(float(s[1]), 1))]
    for t, y in ((.30, 138), (.60, 116), (.86, 102), (1.0, 92)):
        p = s + (e - s) * t
        uit.append((round(float(p[0]), 1), y, round(float(p[1]), 1)))
    return uit


def mast(W, x, z, gy, y):
    """Wooden mast for the Lange Baan (for the slice that owns the ground there): four legs from gy to the cable at y."""
    W.omw(x, z, gy - 3, [2.6] * 4, F.ROTS_NAT)
    for (a, b) in ((-2, -2), (2, 2), (-2, 2), (2, -2)):
        W.balk((x + a, gy, z + b), (x + a * .5, y, z + b * .5), .5, (84, 58, 36))
    for t in (.33, .66):
        yy = int(gy + (y - gy) * t)
        W.vul(x - 1, yy, z - 1, x + 1, yy, z + 1, "dark_oak_planks")
    W.vul(x - 2, y, z - 2, x + 2, y, z + 2, "dark_oak_planks")
    F.vlaggenstok(W, x, y + 1, z, 4, VL, w=3)


def _hekjes(W, R):
    """Gates in the railings at the cable stations (closed, so nobody steps into the air by accident)."""
    lijst = [(STAT[0], STAT[1], (0, -1), 3.4), (STAT[0], -STAT[1], (0, 1), 3.4), (LB[0], LB[1], LBDIR, 3.6)]
    for (v, q, u, r) in lijst:
        u = np.array(u, float)
        n = np.array([-u[1], u[0]])
        for s in np.arange(-.9, 1.0, .3):
            for d in np.arange(r - .6, r + 1.5, .3):
                x, z = XZ(*(np.array([v, q]) + u * d + n * s))
                g = W.get(x, H3, z)
                if g.endswith("_fence") or "_fence[" in g:
                    f = B.facing_van(FW[0] * u[0] + SW[0] * u[1], FW[2] * u[0] + SW[2] * u[1])
                    W.zet(x, H3, z, "spruce_fence_gate[facing=%s,in_wall=false,open=false,powered=false]" % f)
                    if "_fence" in W.get(x, H3 + 1, z) or "lantern" in W.get(x, H3 + 1, z):
                        W.zet(x, H3 + 1, z, None)


POORT = {36: "zuidoost", 178: "west"}
WACHT = (0, 70, 105, 140, 215, 250, 285, 320)


def _ringmuur(W, R):
    """Palisade with a wall walk (loophoogte 86), towers, two gates, four ramps."""
    sl, x, y, z = W.box(X0 - 82, G - 4, Z0 - 78, X0 + 82, G + 12, Z0 + 78)
    dx, dz = x + .5 - X0, z + .5 - Z0
    a = np.arctan2(dz / RZ, dx / RX)
    e = np.hypot(dx / RX, dz / RZ)
    n = np.hypot(np.cos(a) / RX, np.sin(a) / RZ)
    s = (e - 1) / n
    k = np.floor((a + PI) / (2 * PI) * 440).astype(int)
    stok = np.array([W.id(q) for q in ("spruce_log[axis=y]", "oak_log[axis=y]", "stripped_spruce_log[axis=y]", "spruce_log[axis=y]", "oak_log[axis=y]")], np.uint16)
    hoog = np.where(k % 5 == 2, 86, 88 + (k % 2))
    mat = lambda xx, yy, zz: stok[(np.floor((np.arctan2((zz + .5 - Z0) / RZ, (xx + .5 - X0) / RX) + PI) / (2 * PI) * 440).astype(int) * 7) % 5]
    W.put(sl, (np.abs(s) < .85) & (y >= G - 2) & (y <= hoog), mat, x, y, z)
    W.put(sl, (s < -.85) & (s > -3.4) & (y == 85), "spruce_planks", x, y, z)
    W.put(sl, (s <= -2.3) & (s > -3.4) & (y >= G) & (y < 85) & (k % 11 == 0), "stripped_dark_oak_log[axis=y]", x, y, z)
    W.put(sl, (s < -.85) & (s > -3.4) & (y == 84) & (k % 11 == 0), "stripped_dark_oak_log[axis=y]", x, y, z)
    m = (s < -.85) & (s > -3.4) & (y == 86)
    for i, j in zip(x[m], z[m]):
        R.vloer(i, j, 86)
    m = (s <= -3.4) & (s > -4.5) & (y == 86)
    for i, j in zip(x[m], z[m]):
        R.rail.append((int(i), int(j), 86.0, "spruce_fence", "spruce_planks"))
    # towers
    tor = []
    for g in POORT:
        for q in (-1, 1):
            a2 = math.radians(g)
            px, pz = X0 + RX * math.cos(a2), Z0 + RZ * math.sin(a2)
            tor.append((px - math.sin(a2) * 6.5 * q, pz + math.cos(a2) * 6.5 * q, 14, 3.4, q > 0))
    for g in WACHT:
        a2 = math.radians(g)
        tor.append((X0 + RX * math.cos(a2), Z0 + RZ * math.sin(a2), 11, 3.2, g % 4 == 0))
    for (tx, tz, h, r, koper) in tor:
        wachthuis(W, tx, tz, G, h, r, koper)
        a2 = math.atan2((tz - Z0) / RZ, (tx - X0) / RX)
        t = np.array([-RX * math.sin(a2), RZ * math.cos(a2)])
        t /= np.hypot(*t)
        nn = np.array([math.cos(a2) / RX, math.sin(a2) / RZ])
        nn /= np.hypot(*nn)
        c = np.array([tx, tz]) - nn * (2.0 if h == 11 else 1.2)
        W.omw(tx, tz, 85, [r - .3], "spruce_planks")
        doorgang(W, c[0], c[1], 86, math.atan2(t[1], t[0]), 2.2, 3, 2 * r + 4, vloer="spruce_planks")
        for d in np.arange(-r - 1.6, r + 1.7, .4):
            for w in (-.8, 0, .8):
                p = c + t * d + nn * w
                R.vloer(math.floor(p[0]), math.floor(p[1]), 86)
        W.zet(tx, G + h, tz, "dark_oak_planks")
        W.zet(tx, G + h - 1, tz, lantaarn(True))
    # gates: opening, beam, wall walk across
    for g in POORT:
        a2 = math.radians(g)
        px, pz = X0 + RX * math.cos(a2), Z0 + RZ * math.sin(a2)
        doorgang(W, px, pz, G, a2, 7, 5, 13, vloer=PAD)
        t = np.array([-math.sin(a2), math.cos(a2)])
        u = np.array([math.cos(a2), math.sin(a2)])
        for d in np.arange(-5, 5.1, .4):
            for w in np.arange(-3.2, 1.3, .4):
                p = np.array([px, pz]) + t * d + u * w
                W.zet(p[0], 85, p[1], "dark_oak_planks" if w > -.5 else "spruce_planks")
                if w > -.5:
                    W.zet(p[0], 86, p[1], "dark_oak_planks")
                    if int(d * 1.0) % 2 == 0:
                        W.zet(p[0], 87, p[1], "stripped_dark_oak_log[axis=y]")
                    else:
                        W.zet(p[0], 87, p[1], None)
                else:
                    for yy in (86, 87, 88):
                        W.zet(p[0], yy, p[1], None)
                    R.vloer(math.floor(p[0]), math.floor(p[1]), 86)
                if -1.2 < w < 0 and abs(d) in (2.0, 2.4) and zacht(W.get(p[0], 84, p[1])):
                    W.zet(p[0], 84, p[1], lantaarn(True))
            for w in (-3.6, -4.0):
                p = np.array([px, pz]) + t * d + u * w
                R.rail.append((math.floor(p[0]), math.floor(p[1]), 86.0, "spruce_fence", "spruce_planks"))
        for q in (-1, 1):
            F.vaandel_toren(W, px - math.sin(a2) * 6.5 * q, pz + math.cos(a2) * 6.5 * q, 3.4, 91, g, 3, 5, "hert")
    # ramps up to the wall walk
    for g in (18, 88, 200, 305):
        a0 = math.radians(g)
        pts = []
        n_ = 26
        for i in range(n_ + 1):
            t = i / n_
            h = 80 + 6 * min(1, max(0, (t - .04) / .9))
            xx, zz = _ringpunt(a0 + .24 * t, -5.2)
            pts.append((xx, h, zz))
        xx, zz = _ringpunt(a0 + .255, -2.4)
        pts.append((xx, 86, zz))
        R.pad(pts, 1.3, "spruce_planks", SPL, dik=1)
        for i in range(4, n_, 4):
            W.vul(pts[i][0], G, pts[i][2], pts[i][0], pts[i][1] - 2, pts[i][2], "stripped_dark_oak_log[axis=y]", keep=True)
    return tor


def wachthuis(W, x, z, y, h=14, r=3.4, koper=False):
    """Wooden tower on a stone foot; the crown is a closed look-out room (no walkway)."""
    W.omw(x, z, y - 4, [r + .8] * 8, F.ROTS_NAT, hol=2)
    W.omw(x, z, y + 4, [r] * (h - 4), PLANK, hol=1.2)
    for k in range(8):
        a = k / 8 * 2 * PI
        W.vul(x + math.cos(a) * (r - .3), y + 4, z + math.sin(a) * (r - .3), x + math.cos(a) * (r - .3), y + h - 1, z + math.sin(a) * (r - .3), "dark_oak_log[axis=y]")
    F.ramen(W, x, z, r, y + h - 4, 2, 4, .4, GLAS)
    W.omw(x, z, y + h, [r + 1.6], "dark_oak_planks")
    F.kraag(W, x, z, r, y + h - 2, "dark_oak_log[axis=y]", 1.4)
    W.omw(x, z, y + h + 1, [r + 1.0], "spruce_planks", hol=1.1)
    W.omw(x, z, y + h + 2, [r + 1.0] * 2, "orange_stained_glass_pane" if False else GLAS, hol=1.1)
    W.omw(x, z, y + h + 4, [r + 1.0], "dark_oak_planks", hol=1.3)
    for k in range(6):
        a = k / 6 * 2 * PI
        W.vul(x + math.cos(a) * (r + .6), y + h + 1, z + math.sin(a) * (r + .6), x + math.cos(a) * (r + .6), y + h + 4, z + math.sin(a) * (r + .6), "stripped_dark_oak_log[axis=y]")
    W.omw(x, z, y + h + 5, F.dakprof(r + 3, 9, 1.25), KOPER if koper else DAKH, hol=1.8)
    W.zet(x, y + h + 1, z, "dark_oak_fence")
    W.zet(x, y + h + 2, z, lantaarn())
    F.vlaggenstok(W, x, y + h + 13, z, 4, VL, w=3)


SOORT = ["herberg", "woon", "boog", "woon", "bakker", "wever", "woon", "woon", "winkel", "woon", "smid", "soep", "boog", "woon"]      # (1 and 7 are gate roads)


def _huizen(W):
    uit = []
    for k in range(14):
        a = k / 14 * 2 * PI + .05
        if any(abs(((a - math.radians(h) + PI) % (2 * PI)) - PI) < .24 for h in (39, 178)):
            continue
        soort = SOORT[k]
        x, z = X0 + 55.5 * math.cos(a), Z0 + 52 * math.sin(a)
        fc = B.facing_van(X0 - x, Z0 - z)
        groot = soort == "herberg"
        w, d = ((11, 9) if groot else (9, 8)) if fc in ("north", "south") else ((9, 11) if groot else (8, 9))
        verd = 2 if groot else 1 + k % 2
        hx, hz = int(round(x - w / 2)), int(round(z - d / 2))
        F.huis(W, hx, hz, G, w, d, 4, "hert2" if k % 2 else "hert", "x" if w > d else "z", verd, fc, seed=k)
        inrichten(W, hx, hz, G, w, d, fc, soort, "green", verd, 5, k)
        stoep(W, hx, hz, w, d, fc, G, "spruce_fence")
        uit.append((soort + "_%d" % k, hx, hz, w, d, fc))
        # path from the door to the ring street
        (_, _, _), (px, _, pz) = deur_open(W, hx, hz, w, d, fc, G)
        dx, dz = RICHT[fc]
        for t in range(0, 12):
            for s in (-1, 0, 1):
                xx, zz = px + dx * t + (s if dz else 0), pz + dz * t + (s if dx else 0)
                if math.hypot(xx + .5 - X0, zz + .5 - Z0) > 41 and "grass_block" in W.get(xx, G - 1, zz) and W.get(xx, G, zz) == "minecraft:air":
                    W.zet(xx, G - 1, zz, PAD)
    return uit


def _plein(W, R):
    """Head square: ramp, quiet tree, benches, stalls, lamps; ring town: stump of Nootje, well, trees."""
    a2 = math.radians(42)
    u = np.array([math.cos(a2), math.sin(a2)])
    p0, p1 = (X0 + 55 * u[0], G, Z0 + 55 * u[1]), (X0 + 32.6 * u[0], GP, Z0 + 32.6 * u[1])
    B.helling(W, p0, p1, 7, KEI, KPL, onder=74)
    F.poort(W, X0 + 34.5 * u[0], Z0 + 34.5 * u[1], GP, 42, 7, 6, 6)
    R.pad([(p0[0], p0[1], p0[2]), (p1[0], p1[1], p1[2])], 3.5, KEI, KPL, dik=2, hek="cobblestone_wall", draag="cobblestone", boven=4)
    for q in (-1, 1):                                               # two posts with a lamp at the foot and the head of the ramp
        for (p, y) in ((p0, G), (p1, GP)):
            xx, zz = p[0] - u[1] * 4.6 * q, p[2] + u[0] * 4.6 * q
            W.vul(xx, y - 2, zz, xx, y + 2, zz, "mossy_stone_bricks")
            W.zet(xx, y + 3, zz, lantaarn())
    # the quiet tree at the foot of the head: on its toes (raised roots), with a seat and a grey medal
    tx, tz = XZ(5, -23)
    for k in range(6):
        a = k / 6 * 2 * PI + .2
        W.buis([(tx + math.cos(a) * 3.2, GP - 1, tz + math.sin(a) * 3.2), (tx + math.cos(a) * 1.6, GP + 1.6, tz + math.sin(a) * 1.6), (tx, GP + 4, tz)], [.75, .75, 1.0], STAM)
    W.buis([(tx, GP + 3, tz), (tx + .6, GP + 9, tz - .4), (tx - .3, GP + 14, tz + .5)], [1.7, 1.3, .9], STAM)
    for (dx, dy, dz, rr) in ((0, 15.5, 0, 5.4), (3.5, 13, 2, 3.2), (-3.4, 12.6, -2.4, 3.2), (1, 12, -4, 2.8)):
        W.bol(tx + dx, GP + dy, tz + dz, rr, GL, ry=rr * .72, keep=True, ruis=.28, seed=3)
    sx, sz = XZ(5 + 5.5, -23 + 2)
    W.zet(sx, GP, sz, "guhs:park_bankje[facing=%s]" % B.facing_van(tx - sx, tz - sz))
    W.zet(tx + 1.9, GP + 5, tz, "polished_andesite")
    for k in range(26):
        a, d = k * 2.4, 4.4 + (k % 4) * .8
        xx, zz = tx + math.cos(a) * d, tz + math.sin(a) * d
        if W.get(xx, GP, zz) == "minecraft:air" and "grass_block" in W.get(xx, GP - 1, zz):
            W.zet(xx, GP, zz, ("moss_carpet", "fern", "short_grass", "lily_of_the_valley")[k % 4])
    # square: a path from the ramp to the gate, benches, lamps
    g0 = np.array([X0 + 31 * u[0], Z0 + 31 * u[1]])
    g1 = np.array(XZ(16))
    for t in np.arange(0, 1.01, .02):
        p = g0 + (g1 - g0) * t
        for i in range(-3, 4):
            for j in range(-3, 4):
                if math.hypot(i, j) < 2.8 and "grass_block" in W.get(p[0] + i, GP - 1, p[1] + j):
                    W.zet(p[0] + i, GP - 1, p[1] + j, PAD)
    for (v, q) in ((20, 6), (20, -6), (28, 4), (12, 20), (14, -18), (-6, 24), (-6, -24), (-24, 8), (-24, -8)):
        x, z = XZ(v, q)
        if W.get(x, GP, z) == "minecraft:air" and not zacht(W.get(x, GP - 1, z)):
            W.vul(x, GP, z, x, GP + 2, z, "spruce_fence")
            W.zet(x, GP + 3, z, lantaarn())
    for (v, q) in ((18, 9), (18, -9), (-22, 0)):
        x, z = XZ(v, q)
        W.zet(x, GP, z, "guhs:park_bankje[facing=%s]" % B.facing_van(-FW[0] if v > 0 else FW[0], -FW[2] if v > 0 else FW[2]))
    for (v, q) in ((-24, 14), (-26, -12), (-18, 24), (-12, -27), (2, 28)):
        x, z = XZ(v, q)
        F.boom(W, int(x), GP, int(z), "birch", 6, 2.6, 3)
    # stalls in the ring street, at the foot of the ramp
    for (a, kl, waar, fc) in ((64, ("green", "yellow"), 0, "south"), (72, ("green", "white"), 2, "south"), (14, ("yellow", "green"), 3, "south")):
        x, z = X0 + 49.5 * math.cos(math.radians(a)), Z0 + 47 * math.sin(math.radians(a))
        F.kraam(W, int(x), G, int(z), kl, fc, waar)
    # Nootje's stump by the south-east gate
    a = math.radians(45)
    x, z = X0 + 63 * math.cos(a), Z0 + 60 * math.sin(a)
    W.omw(x, z, G - 2, [3.4, 3.2, 3.0, 2.8, 2.7, 2.7, 2.7, 2.6], STAM, hol=0)
    W.omw(x, z, G, [1.8] * 4, None)
    W.omw(x, z, G + 6, [3.6], BL, keep=True)
    W.omw(x, z, G + 6, [2.4, 1.6], BL)
    hd = math.atan2(Z0 - z, X0 - x)
    doorgang(W, x + math.cos(hd) * 2.2, z + math.sin(hd) * 2.2, G, hd, 1.2, 2, 3)
    W.zet(x - math.cos(hd) * 1.4, G, z - math.sin(hd) * 1.4, VAT)
    W.zet(x, G + 4, z, "spruce_planks")
    W.zet(x, G + 3, z, lantaarn(True))
    noot = (x + math.cos(hd) * 4.4, z + math.sin(hd) * 4.4)
    # well and trees in the town, lamps along the ring street
    x, z = X0 + 49 * math.cos(math.radians(232)), Z0 + 46 * math.sin(math.radians(232))
    B.put_(W, int(x), G, int(z), "mossy_stone_bricks", "spruce")
    for k in range(18):
        a = k / 18 * 2 * PI + .1
        x, z = X0 + 47.6 * math.cos(a), Z0 + 46.4 * math.sin(a)
        if W.get(x, G, z) == "minecraft:air" and not any(W.get(x + i, G, z + j) != "minecraft:air" for i in (-1, 0, 1) for j in (-1, 0, 1)) and abs(((a - math.radians(42) + PI) % (2 * PI)) - PI) > .12:
            W.vul(x, G, z, x, G + 2, z, "spruce_fence")
            W.zet(x, G + 3, z, lantaarn())
    rng = np.random.RandomState(7)
    for _ in range(2600):
        a, d = rng.uniform(0, 6.283), rng.uniform(18, 70)
        x, z = X0 + d * math.cos(a), Z0 + d * .95 * math.sin(a)
        y = GP if d < 33 else G
        if 33 <= d < 40:
            continue
        if W.get(x, y, z) == "minecraft:air" and "grass_block" in W.get(x, y - 1, z):
            W.zet(x, y, z, ["short_grass", "short_grass", "fern", "short_grass", "oxeye_daisy", "cornflower", "dandelion", "fern"][rng.randint(8)])
    return noot


def _reuzenbomen(W):
    for k in range(5):
        a3 = k / 5 * 2 * PI + 1.6
        x, z = X0 + 88 * math.cos(a3), Z0 + 82 * math.sin(a3)
        F.reuzenboom(W, x, z, W.top(x, z) + 1, 32, 4.2, kruin=13, seed=40 + k, stamm=STAM)


def _losse_stukjes(W, log=None):
    """Remove crumbs (at most 8 blocks, no lanterns) that hang in the air: leaf noise, splinters of carved shapes."""
    from scipy import ndimage
    sl, x, y, z = W.box(X0 - 125, G + 2, Z0 - 120, X0 + 125, 260, Z0 + 120)
    v = W.v[sl]
    lb, n = ndimage.label(v != 0, np.ones((3, 3, 3), bool))
    tel = np.bincount(lb.ravel())
    vast = np.zeros(n + 1, bool)
    vast[np.unique(lb[:, 0, :])] = True
    weg = (tel <= 8) & ~vast
    weg[0] = False
    m = weg[lb]
    W.put(sl, m, None, x, y, z)
    return int(m.sum())


def _wegblad(W, R):
    """No leaf within reach of a walkway (two blocks around, three up)."""
    leaf = np.array(["leaves" in s for s in W.pal])
    for (x, z), hs in R.vl.items():
        for h in hs:
            if h < 100:
                continue
            y = math.floor(h)
            for i in (-1, 0, 1):
                for k in (-1, 0, 1):
                    for q in range(0, 4):
                        a, b, c = x + i - W.o[0], y + q - W.o[1], z + k - W.o[2]
                        if 0 <= a < W.s[0] and 0 <= b < W.s[1] and 0 <= c < W.s[2] and leaf[W.v[a, b, c]]:
                            W.zet(x + i, y + q, z + k, None)


# ===================================================================================================== bouw
def bouw(W, x=X0, y=Y0, z=Z0):
    """Build Het Gewei. Returns dict(huizen, banen); anchors go on W.ankers, tracks on W.beweging."""
    W = W.verschoven(x - X0, y - Y0, z - Z0)
    R = Route(W, "spruce_fence", "spruce_planks")
    _grond(W)
    _reuzenbomen(W)
    _kop(W, R)
    _gewei(W)
    _kopstijl(W, R)
    banen = _platforms(W, R)
    _geweizaal(W, R)
    tor = _ringmuur(W, R)
    huizen = _huizen(W)
    noot = _plein(W, R)
    stat = _stations(W, R)
    _wegblad(W, R)
    _losse_stukjes(W)
    R.leuningen(lamp=17)
    R.dicht()
    R.hoeken()
    _hekjes(W, R)
    _inrichting_kop(W)
    _inrichting_gewei(W)
    vrije_lampen(W)
    # ---- anchors
    A = W.anker

    def zet(id_, v, q, yy, naar=(60, 0), wat=""):
        a, b = XZ(v, q)
        t = XZ(*naar)
        A(id_, a, yy, b, yaw_van(t[0] - a, t[1] - b), wat)
    zet("z8_hert", 24, 0, GP, (0, 0), "plein voor de kop")
    zet("kampvuur_z8_hert", 21, -14, GP, (30, 0), "vrije plek 3x3 voor het kampvuur")
    zet("z8_hert_kopdeur", 17, 0, GP, (0, 0), "poort onder de kin")
    zet("z8_twijg", 15.5, 2, GP, (40, 0), "Jonker Twijg, poort onder de kin")
    zet("z8_hert_hal", 0, 0, GP, (30, 0), "grote hal")
    zet("z8_hert_oogkamer", 4, 2.5, L4, (20, 8), "oogkamer: uitkijken door de ogen")
    zet("z8_hert_zolder", 0, 0, L5, (30, 0), "zolder, deuren naar de oren")
    for q, n in ((-1, "links"), (1, "rechts")):
        zet("z8_hert_oor_" + n, OOR[0] + 1, q * OOR[1], HO, (60, q * 20), "platform op het oor")
        zet("z8_hert_p1_" + n, -9.0, q * 20.0, H1, (60, q * 28), "platform 1")
        zet("z8_hert_p2_" + n, P2[0] + 1, q * (P2[1] - 6.4), H2, (60, q * 30), "platform 2")
        zet("z8_glij_" + n, P2[0] + 7, q * P2[1], H2, (60, q * 38), "instap glijbaan")
    zet("z8_hert_schietvloer", -2.2, -32.5, H1, (8, -34), "schietvloer (platform 1, linkergewei)")
    zet("z8_mikpunt", -4.0, -33.8, H1, (8, -36), "Boogmeester Mikpunt")
    zet("z8_hert_zaal", -10.6, -40.0, H3, (-6, -43), "geweizaal (platform 3, linkergewei)")
    zet("z8_loof", -9.2, -47.2, H3, (-6, -43), "Heer Loof, naast de levende tak")
    zet("z8_vliegbaan_1", STAT[0], STAT[1], H3, (STAT[0], 0), "vliegbaan van top naar top: opstap rechtergewei")
    zet("z8_vliegbaan_1_uit", STAT[0], -STAT[1], H3, (STAT[0], -43), "aankomst linkergewei, deur van de geweizaal")
    zet("z8_vliegbaan_2", P2[0] + 7, -P2[1], H2, (60, -38), "glijbaan linkerwang")
    zet("z8_vliegbaan_3", P2[0] + 7, P2[1], H2, (60, 38), "glijbaan rechterwang")
    zet("z8_vliegbaan_2_uit", 27.5, -9.5, GP, (40, 0), "uitstap glijbaan links")
    zet("z8_vliegbaan_3_uit", 27.5, 9.5, GP, (40, 0), "uitstap glijbaan rechts")
    zet("z8_lange_baan", *LB, H3, (LB[0] + LBDIR[0] * 10, LB[1] + LBDIR[1] * 10), "begin van de Lange Baan (rechtergewei, top)")
    zet("z8_suizebol", LB[0] - 4.5, LB[1] + 4.0, H3, (LB[0] + 5, LB[1]), "Baanmeester Suizebol, top van het rechtergewei")
    zet("z8_puzzel_hert", LB[0] - 1.2, LB[1] + 1.8, H3, (LB[0] + 5, LB[1]), "tegengewichten z8:puzzel_hert")
    zet("z8_stilleboom", 9.5, -22.0, GP, (5, -23), "zitplek bij de Stille Boom")
    A("z8_nootje", noot[0], G, noot[1], yaw_van(X0 - noot[0], Z0 - noot[1]), "Eekhoornpost Nootje, stam bij de poort")
    for g, n in POORT.items():
        a2 = math.radians(g)
        u = np.array([math.cos(a2), math.sin(a2)])
        px, pz = X0 + RX * u[0], Z0 + RZ * u[1]
        A("z8_hert_poort" if n == "zuidoost" else "z8_hert_poort_west", px, G, pz, yaw_van(u[0], u[1]), "poort " + n)
        if n == "zuidoost":
            for i, w in enumerate((-2.6, 2.6, 4.4)):
                b = (5.5, 5.5, -5.0)[i]
                A("z8_hertwacht_%d" % (i + 1), px + u[0] * b - u[1] * w, G, pz + u[1] * b + u[0] * w, yaw_van(u[0], u[1]), "wachter Mos, Varen of Schors")
    xx, zz = _ringpunt(math.radians(330), -2.2)
    A("z8_hert_weergang", xx, 86, zz, 0, "weergang op de palissade")
    for i, (v, q, yy, w) in enumerate(((-15.5, 30.5, H1, "touwwerkplaats"), (-14.0, -30.5, H1, "schietvloer"), (-12.0, 45.0, H2, "rechts 2"), (-16.0, -40.0, H2, "links 2"), (STAT[0] + 1.6, STAT[1] + 1.0, H3, "station rechts"))):
        zet("z8_eikelknabbel_%d" % (i + 1), v, q, yy, (0, 0), "groene glinster: " + w)
    for n, hx, hz, w, d, fc in huizen:
        (px, py, pz), (ux, uy, uz) = deur_open(W, hx, hz, w, d, fc, G)
        W.deurregel("z8_hert_" + n, px, py, pz, "houten deur, opent (%s)" % n)
        if n.startswith(("herberg", "smid", "bakker", "winkel")):
            A("z8_hert_" + n.split("_")[0], ux, uy, uz, yaw_van(*[-q for q in RICHT[fc]]), "deur: " + n)
    sch = lambda p: tuple(round(float(q), 2) for q in (p[0] + x - X0, p[1] + y - Y0, p[2] + z - Z0))
    for n, fj in banen.items():
        W.beweeg("glijbaan", *fj[0], naam={"glij_links": "z8_vliegbaan_2", "glij_rechts": "z8_vliegbaan_3"}[n], punten=[sch(p) for p in fj])
    k = stat["z8_vliegbaan_1"]
    W.beweeg("kabelbaan", *k["van"], naam="z8_vliegbaan_1", van=sch(k["van"]), naar=sch(k["naar"]), zak=k["zak"], kabel_y=k["kabel_y"] + y - Y0)
    W.beweeg("kabelbaan", *stat["z8_lange_baan"][0], naam="z8_lange_baan", punten=[sch(p) for p in stat["z8_lange_baan"]])
    return dict(huizen=huizen, banen=banen, stations=stat, torens=tor)
