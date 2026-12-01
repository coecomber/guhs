"""Zone 8 "Het Ridderrijk": THE ground plan (heights, water, surfaces, roads) of the tile box tx 71..90, tz -13..1 (x 4544..5823,
z -832..127; local = world). Pure numpy over the column grid; no blocks here (maak8.py fills and builds).

How it meets the mainland: the land starts as plan_vl.kolom (the mainland's own ground, NOT changed), and the knights' own hills come
in with a mask that is 0 on the west, north and east edge and 1 from 48 blocks inwards. The sea floor and the coast line are the
mainland's (so the tiles around the box stay as they are); only De Berenkuil digs its bay. Nothing here may change plan_vl.

Heights: h = STAND height (first free y, float), as in the kit. The mainland's h (top solid block) + 1.

    land(b) -> Plan with G (veld.Grond: X, Z, h, mat, vrij, water), zee (signed coast distance), m (edge mask), rots, wegen (dict)
"""
import math
import os
import sys

import numpy as np
from scipy.spatial import cKDTree
from scipy import ndimage

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
for _p in (os.path.join(HIER, "kit"), HIER, VR, os.path.join(VR, "vasteland")):
    if _p not in sys.path:
        sys.path.append(_p)

import adapter as A  # noqa: E402
import veld as V  # noqa: E402
import burcht_beer as BEER  # noqa: E402
import burcht_das as DAS  # noqa: E402
import burcht_hert as HERT  # noqa: E402
import buitenposten as BP  # noqa: E402
import pension as PENSION  # noqa: E402
import overgang8 as O8  # noqa: E402
from adapter import vnoise, hash3, glad  # noqa: E402

TX0, TZ0, TX1, TZ1 = 71, -13, 90, 1
X1, Z1, X2, Z2 = TX0 * 64, TZ0 * 64, TX1 * 64 + 64, TZ1 * 64 + 64       # excl. end
RAND = 48
PENSION.PLEK = (5330, 74, -782)                                          # (coordinator: z -782, gate z -744)

M_HERT, M_ZWAAN, M_BEER, M_DAS, M_VELD = (4740, -600), (5560, -670), (4850, -70), (5650, -270), (5180, -405)
REUS = (5140, -770)
VALK = (5414, -786)
GRENS = (5722, -556)
BRUG = ((5422, -349), (5455, -334))                                      # toll bridge, west bank, east bank
BRUG_N = ((5700, -818), (5640, -818))                                    # bridge over the Zijdebeek's north arm (road to zone 9)
OEVER = (5508, 66, -532)
POORTBOOG = (4575, -642)
# x, z, radius, height, run-out: lone round hills (viewpoints)
HEUVELS = [(GRENS[0], GRENS[1], 34, 92, 80), (5010, -560, 44, 82, 90), (4960, -340, 40, 80, 90), (5250, -130, 40, 82, 80), (REUS[0], REUS[1], 22, 84, 74)]
BEEK_Z = [(5592, -548), (5590, -508), (5546, -470), (5500, -430), (5486, -386), (5440, -342), (5404, -280), (5428, -224), (5436, -180), (5400, -120),
          (5388, -72), (5394, -30), (5400, 4)]
# the north arm follows the mainland's own river where it comes in (x 5670 on z -832)
BEEK_N = [(5673, -843), (5670, -827), (5667, -811), (5660, -796), (5650, -778)]
# road id -> (points, width, {pin index: stand height})
WEGEN = {
    "saffraan": ([(4520.7, -644.5), (4539.4, -637.3), (4556, -637), (4575, -642), (4600, -638), (4626, -620), (4646, -606), (4662, -598.5), (4670, -598)], 5, {0: 71, -1: 80}),
    "hert_toernooi": ([(4797, -560), (4812, -552), (4840, -536), (4900, -498), (4950, -440), (4972, -412), (4992, -405)], 5, {0: 80, -1: 68}),
    "tunnel": ([(4953.5, -836), (4957, -821), (4966, -800), (4990, -730), (5060, -686), (5120, -640), (5180, -597)], 4, {0: 80}),
    "toernooi_zwaan": ([(5180, -594), (5230, -606), (5300, -596), (5390, -560), (5450, -536), (5496, -531), (5508, -531)], 5, {-1: 66}),
    "toernooi_das": ([(5368, -405), (5384, -398), (5402, -376), (5422, -349)], 5, {0: 68, -1: 70}),
    "brug_das": ([(5455, -334), (5490, -312), (5530, -282), (5552, -272), (5568, -270)], 5, {0: 70, -1: 76}),
    "toernooi_beer": ([(5180, -217), (5160, -208), (5120, -206), (5040, -222), (4960, -226), (4895, -214), (4862, -196), (4852, -178), (4852, -158)], 5, {0: 68, -1: 104}),
    "hert_beer": ([(4803, -556), (4812, -530), (4806, -500), (4790, -430), (4800, -350), (4834, -280), (4880, -218)], 4, {}),
    "kapel": ([(4966, -800), (4946, -760), (4930, -722), (4918, -688), (4908, -650), (4868, -600), (4832, -566), (4814, -552)], 3, {}),
    "pension": ([(5230, -606), (5262, -660), (5300, -712), (5326, -728), (5330, -738)], 4, {-1: 74}),
    "valk": ([(5331, -733), (5352, -742), (5366, -760), (5380, -776), (5398, -784), (5411, -786)], 3, {0: 74, -1: 89}),
    "noord": ([(5577, -834), (5562, -818), (5546, -808), (5510, -806), (5464, -808), (5434, -815), (5406, -813), (5386, -802), (5376, -788), (5374, -771)], 4, {0: 70}),
    "zone9": ([(5552, -272), (5560, -300), (5566, -340), (5588, -410), (5622, -470), (5664, -500), (5720, -512), (5766, -552), (5788, -606), (5796, -660), (5797, -704), (5782, -760), (5750, -800),
               (5716, -818), (5700, -818)], 4, {-1: 68}),
    "zone9_boek": ([(5782, -760), (5790, -800), (5796, -833)], 4, {-1: 65}),          # to zone 9 (which writes tz <= -14; row z -832 stays the mainland's)
    "brug_n": ([(5640, -818), (5610, -822), (5586, -826), (5570, -826)], 4, {0: 68}),
    "grens": ([(5767, -553), (5756, -536), (5738, -527), (5718, -531), (5714, -546), (5721, -555)], 3, {-1: 92}),
    "boot": ([(5770, -668), (5780, -668), (5796, -672)], 3, {}),
    "kust": ([(5120, -206), (5120, -172), (5106, -134), (5070, -100), (5060, -82)], 3, {}),
    "strand": ([(5104, -132), (5110, -70), (5150, -20), (5176, 6), (5180, 16)], 3, {}),
    "kroon": ([(5180, -224), (5240, -226), (5300, -244), (5328, -258), (5330, -272)], 3, {}),
    "jacht": ([(5326, -256), (5336, -222), (5334, -176), (5326, -128), (5349, -108)], 3, {}),
    "haver": ([(4960, -226), (4963, -236), (4965, -247)], 3, {}),
    "boom": ([(4779, -394), (4793, -400)], 3, {}),
    "kapelpad": ([(4897, -656), (4908, -650)], 3, {}),
    "schild": ([(5606, -455), (5617, -460)], 3, {}),
    "reus": ([(5062, -686), (5082, -716), (5108, -742), (5124, -756), (5137, -767)], 3, {-1: 84}),
    "thee": ([(5342, -676), (5322, -688), (5290, -700)], 3, {}),
    "mand": ([(5326, -128), (5310, -138)], 3, {}),
    "modder": ([(5458, -335), (5457, -341), (5456, -346)], 3, {}),
    # into the fields, to the scarecrow (straight: half steps row by row, so a steeper slope is fine)
    "akker_1": ([(5021.5, -223), (5021.5, -236), (5021.5, -261)], 2, {}),
    "akker_3": ([(5066.5, -217), (5066.5, -190), (5066.5, -166)], 2, {}),
    "akker_4": ([(4998.5, -228), (4998.5, -200), (4998.5, -176)], 2, {}),
    "akker_5": ([(5289.5, -240), (5289.5, -226), (5289.5, -205)], 2, {}),
    "akker_6": ([(5246, -227), (5251.5, -205), (5251.5, -188), (5251.5, -166)], 2, {}),
    "akker_8": ([(5433.5, -541), (5433.5, -504), (5433.5, -480)], 2, {}),
}
LANEN = (("hert_toernooi", "oak"), ("toernooi_beer", "oak"), ("toernooi_zwaan", "cherry"), ("brug_das", "birch"), ("tunnel", "oak"), ("toernooi_das", "birch"))
# fields: corner x, z, width, depth, crop (moved a little from the render where a farm pad or an arena's rim lay under them)
AKKERS = [(4994, -284, 56, 44, "tarwe"), (4926, -328, 56, 40, "groen"), (5040, -186, 54, 40, "tarwe"), (4972, -196, 54, 40, "groen"), (5262, -222, 56, 34, "tarwe"),
          (5226, -184, 52, 36, "groen"), (4872, -380, 50, 44, "tarwe"), (5404, -500, 60, 40, "tarwe")]
# surfaces of my own (veld.MAT holds 1..9)
ZAND, AKKER, AKKER2, BOS, MODDER, KLIF = 20, 21, 22, 23, 24, 25


def spline(l, stap=1.0):
    out = []
    for i in range(len(l) - 1):
        p0, p1, p2, p3 = (np.array(l[j], float) for j in (max(i - 1, 0), i, i + 1, min(i + 2, len(l) - 1)))
        n = max(2, int(np.linalg.norm(p2 - p1) / stap))
        for s in range(n):
            t = s / n
            out.append(.5 * ((2 * p1) + (-p0 + p2) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t * t + (-p0 + 3 * p1 - 3 * p2 + p3) * t ** 3))
    out.append(np.array(l[-1], float))
    return np.array(out)


def lijn_afstand(X, Z, p, r):
    """Distance to a dense polyline + index (float arrays; 1e9 beyond r)."""
    boom = cKDTree(p)
    D, I = np.full(X.shape, 1e9), np.zeros(X.shape, np.int32)
    lo, hi = p.min(0) - r, p.max(0) + r
    m = (X > lo[0]) & (X < hi[0]) & (Z > lo[1]) & (Z < hi[1])
    if m.any():
        d, i = boom.query(np.c_[X[m], Z[m]], distance_upper_bound=r)
        ok = ~np.isinf(d)
        D[m] = np.where(ok, d, 1e9)
        I[m] = np.minimum(i, len(p) - 1)
    return D, I


def meer(x, z):
    """The swan lake's shape (render): < 1 = water."""
    dx, dz = x - M_ZWAAN[0], z - M_ZWAAN[1]
    t = np.arctan2(dz, dx)
    q = 1 + .09 * np.sin(2 * t + 1.0) + .08 * np.sin(3 * t + 2.2) + .05 * np.sin(5 * t + .6)
    return np.hypot(dx / (176 * q), dz / (130 * q))


class Plan:
    pass


def basis(X, Z):
    import plan_vl as PL
    uit = {}
    n, k = X.shape
    for i in range(0, n, 128):
        c = PL.kolom(X[i:i + 128], Z[i:i + 128], piep=False)
        for q in ("h", "opp", "soort", "C", "woest", "w"):
            uit.setdefault(q, []).append(c[q])
    return {q: np.concatenate(v) for q, v in uit.items()}


def randmasker(X, Z, r=RAND):
    """0 on the west, north and east edge of the box, 1 from r blocks inwards (the sea side has no mask)."""
    d = np.minimum(np.minimum(X - X1, X2 - X), Z - Z1) - .5
    return glad(0, r, d + np.clip(d / 12, 0, 1) * 5 * vnoise(X, Z, 34, 91)) * (d > 0)


def heuvel(h, X, Z, cx, cz, rx, rz, y, uit):
    d = np.hypot((X - cx) / rx, (Z - cz) / rz)
    s = (d - 1) * (rx + rz) / 2 + 7 * vnoise(X, Z, 60, 17)
    return np.maximum(h, h + (y - h) * (1 - glad(0, uit, s)))


def weg(P, naam, pts, br, pins, zijde=10):
    """Graded road: half steps along it (slope <= g), meets existing road cells at their height, eases the land beside it."""
    G = P.G
    p = spline(pts, 1.0)
    n = len(p)
    i = np.clip((p[:, 0] - X1).astype(int), 0, G.h.shape[0] - 1)
    k = np.clip((p[:, 1] - Z1).astype(int), 0, G.h.shape[1] - 1)
    ph = np.maximum(ndimage.uniform_filter1d(G.h[i, k], 17, mode="nearest"), 64.0)
    vast = {}
    for j in range(n):
        if G.mat[i[j], k[j]] == 3 and P.wegc[i[j], k[j]]:
            vast[j] = round(float(G.h[i[j], k[j]]) * 2) / 2
    for j, y in pins.items():
        vast[j % n] = float(y)
        if j == -1:
            for q in range(max(0, n - (8 if naam in ("grens", "valk") else 3)), n):
                vast[q] = float(y)
        elif j == 0:
            for q in range(3):
                vast[q] = float(y)
    g = .49 if naam.startswith("akker") else .27
    zijde = 4 if naam.startswith("akker") else zijde
    for _ in range(8):
        for rij in (range(1, n), range(n - 2, -1, -1)):
            for j, y in vast.items():
                ph[j] = y
            for j in rij:
                if j not in vast:
                    q = ph[j - rij.step]
                    ph[j] = min(max(ph[j], q - g), q + g)
    if naam.startswith("akker"):                             # (steep: the rounded rows may not jump either)
        ph = np.round(ph * 2) / 2
        for j in range(1, n):
            ph[j] = min(max(ph[j], ph[j - 1] - .5), ph[j - 1] + .5)
    fout = {j: (round(ph[j - 1], 1), round(ph[j], 1)) for j in range(1, n) if abs(ph[j] - ph[j - 1]) > .55}
    if fout:
        P.log.append("weg %s: te steil bij %s" % (naam, {(int(p[j][0]), int(p[j][1])): v for j, v in list(fout.items())[:4]}))
    D, I = lijn_afstand(G.X, G.Z, p, br / 2 + zijde + 1)
    hh = ph[I]
    nat = G.water > 0
    f = 1 - glad(br / 2 + 1.2, br / 2 + zijde, D)
    m = (D < br / 2 + zijde) & ~P.wegc & ~nat & ~P.vast
    G.h = np.where(m, G.h + (hh - G.h) * f, G.h)
    kern = (D < br / 2 + .3 + .4 * vnoise(G.X, G.Z, 6, 4)) & ~P.wegc & ~nat & ~P.vast
    G.h = np.where(kern, np.round(hh * 2) / 2, G.h)
    G.mat[kern] = 3
    P.wegc |= kern
    G.vrij |= D < br / 2 + 2
    P.wegd = np.minimum(P.wegd, D - br / 2)
    P.wegen[naam] = (p, ph, br)


def land(log=print):
    P = Plan()
    P.log = []
    x = np.arange(X1, X2) + .5
    z = np.arange(Z1, Z2) + .5
    X, Z = np.meshgrid(x, z, indexing="ij")
    b = basis(X, Z)
    P.basis = b
    h0 = b["h"].astype(float) + 1
    zee = b["soort"] == 1
    C = ndimage.gaussian_filter(b["C"], 1.5)
    P.zeeaf = np.where(zee, np.minimum(C, -.1), np.maximum(C, .1))
    P.m = m = randmasker(X, Z)
    # ---- the knights' own relief
    h = 70.5 + 9.0 * vnoise(X, Z, 300, 3) + 3.4 * vnoise(X, Z, 120, 4) + .5 * vnoise(X, Z, 40, 8)
    h = np.maximum(h, 66.2 + .5 * vnoise(X, Z, 60, 2))
    dm = np.hypot((X - M_VELD[0]) / 1.25, Z - M_VELD[1])
    h = h + (68.5 - h) * (1 - glad(150, 260, dm))
    for (hx, hz, r, hy, uit) in HEUVELS:
        d = np.hypot(X - hx, Z - hz) + 6 * vnoise(X, Z, 40, 21)
        f = 1 - glad(r * .35, r + uit, d)
        h = np.where(h < hy, h + (hy - h) * f, h)
    h = heuvel(h, X, Z, M_HERT[0], M_HERT[1], 84, 78, 79.6, 120)
    h = heuvel(h, X, Z, M_DAS[0], M_DAS[1] - 4, 84, 72, 75.6, 110)
    h = heuvel(h, X, Z, 4850, -118, 98, 48, 103.6, 190)
    k = glad(-2, 46, P.zeeaf)
    h = 63.2 + (h - 63.2) * k
    ml = meer(X, Z) + .03 * vnoise(X, Z, 15, 29) + .012 * vnoise(X, Z, 8, 27)                        # (no straight shore)
    P.meer = ml
    h = np.where(ml < 1.6, 64 + (h - 64) * glad(1.0, 1.6, ml), h)
    h = np.where(ml < 1.0, np.minimum(h, 62.3 - 14 * np.clip(1 - ml, 0, 1) ** .7), h)
    # ---- into the mainland
    hold = np.zeros(X.shape)
    for (hx, hz) in ((4566, -622), (5568, -816)):          # the mainland's campfires stay exactly as they are
        hold = np.maximum(hold, 1 - glad(7, 24, np.hypot(X - hx, Z - hz)))
    P.hold = hold
    f = m * (1 - hold)
    h = np.where(zee, h0, h0 + (h - h0) * f)
    water = (h < 62.5) | zee
    # ---- castles that shape the land themselves
    h = HERT.grondhoogte(X, Z, h)
    h, water, r1 = BEER.terrein(X, Z, h, water)
    h, water, r2 = DAS.terrein(X, Z, h, water)
    water = water & (h < 62.5)
    P.rots = r1 | r2
    h = np.where(zee & ~BEERVAK(X, Z), h0, h0 + (h - h0) * np.maximum(glad(0, 22, np.minimum(np.minimum(X - X1, X2 - X), Z - Z1) - .5), 0))
    # ---- brook
    for pts, r in ((BEEK_Z, 7.5), (BEEK_N, 13.5)):
        p = spline(pts, 1.0)
        D, _ = lijn_afstand(X, Z, p, r + 40)
        D = D + (1.5 if pts is BEEK_Z else .8) * vnoise(X, Z, 11, 28) * np.clip((Z - Z1 - 20) / 30, 0, 1)
        rr = r + (np.clip((Z + 130) / 60, 0, 1) * 8 if pts is BEEK_Z else 0)
        nk = 1 - hold
        h = np.where((D < rr + 30) & (nk > .5), np.minimum(h, 63.4 + np.maximum(0, D - rr - 1.5) * .42), h)
        h = np.where(D < rr, np.minimum(h, 62 - 2.8 * (1 - (D / rr) ** 2)), h)
    h = np.where((h < 62.5) & (h >= 62) & ~zee, 61.9, h)
    # ---- Valkenklif: a cliff over the lake, sloping down to the west (the path), steep on the lake side
    dx, dz = X - VALK[0], Z - VALK[1]
    d = np.hypot(dx / np.where(dx < 0, 1.9, 1.15), dz) + 2.5 * vnoise(X, Z, 14, 19)
    top = 89 - np.clip(-dx - 6, 0, 80) * .27
    fv = (1 - glad(9, 26, d)) * glad(2, 24, Z - Z1)
    h = np.where(h < top, h + (top - h) * fv, h)
    P.valk = fv
    G = V.Grond(X, Z, h)
    P.G = G
    P.wegc = np.zeros(X.shape, bool)
    P.wegd = np.full(X.shape, 1e9)
    P.vast = np.zeros(X.shape, bool)
    P.wegen = {}
    G.water = np.where((h < 62.5), 62, -99)
    # ---- the field, the village, the ruin, the sword, the inn, the outposts, the mole castle
    for n, (px, pz) in BP.PLEK.items():
        if n not in ("thee", "boten"):
            BP.Y[n] = int(round(max(67, float(np.median(h[px - X1 - 6:px - X1 + 7, pz - Z1 - 6:pz - Z1 + 7])))))
    BP.Y["tol"] = 68                                        # (level with the toll road beside it)
    for mod in V.modules():
        mod.grond(G)
    P.wegc |= np.isin(G.mat, (3, 4, 5, 8))
    for (px, pz, r, uit) in ((5236, -726, 20, 34), (5056, -440, 4, 7)):      # z8_draak (the field boss' meadow); the landing of the Lange Baan
        y = round(float(np.median(G.h[px - X1 - 4:px - X1 + 5, pz - Z1 - 4:pz - Z1 + 5])))
        oud = G.h.copy()
        G.vlak(px, pz, r, y, uit, ruis=0)
        G.h = np.where(P.wegc, oud, G.h)
    nat = G.water > 0
    G.water = np.where((G.h < 62.5) & (nat | zee), 62, np.where(nat & (G.h < 62.5), 62, -99))
    P.vast |= np.hypot((X - 4740) / 82, (Z + 600) / 78) < 1                                  # castle ground: no road cuts in
    P.vast |= (np.abs(X - 4850) < 100) & (Z > -156) & (Z < 60)
    P.vast |= (np.abs(X - 5650) < 84) & (np.abs(Z + 270) < 70)
    P.vast |= np.hypot(X - BP.PLEK["tol"][0], Z - BP.PLEK["tol"][1]) < 9.5
    # ---- fields: level terraces
    P.akkers = []
    def afstand(q, rand=3):
        ax, az, aw, ad = q[:4]
        return np.hypot(np.maximum(np.maximum(ax - rand - X, X - ax - aw - rand), 0), np.maximum(np.maximum(az - rand - Z, Z - az - ad - rand), 0))
    hv = ndimage.gaussian_filter(G.h, 5)
    pads = np.ones(X.shape)                                  # the outposts' own pads stay as they are
    for n, (px, pz) in BP.PLEK.items():
        pads = pads * glad(BP.RUIMTE[n] + 1, BP.RUIMTE[n] + 10, np.hypot(X - px, Z - pz))
    for n, q in enumerate(AKKERS):                           # mostly level; on a slope a few wide terraces are left (as in the render)
        ax, az, aw, ad, soort = q
        y = float(np.median(hv[ax - X1:ax - X1 + aw, az - Z1:az - Z1 + ad]))
        d = afstand(q)
        ff = (1 - glad(0, 26, d)) * ~P.wegc * np.where(d > 0, pads, 1)
        for q2 in AKKERS:
            if q2 is not q:
                ff = ff * glad(0, 14, afstand(q2))
        y = round(y) if n < 2 else y                         # (the two haver fields are quite level)
        G.h = G.h + ((y + (hv - y) * (0 if n < 2 else .3)) - G.h) * ff
        G.vrij |= d < 2
        binnen = (X > ax) & (X < ax + aw) & (Z > az) & (Z < az + ad)
        G.mat[binnen & ~P.wegc] = AKKER if soort == "tarwe" else AKKER2
        P.akkers.append((ax, int(round(y)), az, aw, ad, soort))
    # ---- banks and bridgeheads
    for (bx, bz), y in ((BRUG[0], 70), (BRUG[1], 70), (BRUG_N[0], 68), (BRUG_N[1], 68)):
        d = np.hypot(X - bx, Z - bz)
        G.h = np.where((d < 22) & (G.water < 0) & ~P.vast, G.h + (y - G.h) * (1 - glad(3, 22, d)), G.h)
    d = np.hypot(X - 5508, Z + 527)
    G.h = np.where((d < 26) & (G.water < 0), G.h + (66 - G.h) * (1 - glad(6, 26, d)), G.h)
    G.vrij |= d < 12
    G.vrij |= np.hypot(X - REUS[0], Z - REUS[1]) < 36
    G.vrij |= (np.hypot(X - VALK[0], Z - VALK[1]) < 14) | (np.hypot(X - GRENS[0], Z - GRENS[1]) < 16)
    G.vrij |= hold > .5
    # ---- roads
    for n, (pts, br, pins) in WEGEN.items():
        weg(P, n, pts, br, pins)
    # ---- the edge columns are the mainland's, exactly
    rand = (X < X1 + 1) | (X > X2 - 1) | (Z < Z1 + 1)
    G.h = np.where(rand, h0, G.h)
    boek = (Z < Z1 + 1) & (np.abs(X - 5796) < 12)
    G.mat[boek] = 0
    P.wegc &= ~boek
    # ---- surfaces
    st = O8.strook(X, Z)
    vrijgrond = (G.mat == 0)
    G.mat[vrijgrond & (st > 0) & (G.water < 0) & (np.hypot((X - 4740) / 88, (Z + 600) / 84) > 1)] = 0
    P.strook = np.where(vrijgrond & (np.hypot((X - 4740) / 92, (Z + 600) / 88) > 1.05) & (G.water < 0), st, 0)
    zand = vrijgrond & (((P.zeeaf < 9 + 4 * vnoise(X, Z, 12, 14)) & (G.h < 66.4)) | ((ml < 1.07 + .02 * vnoise(X, Z, 9, 5)) & (G.h < 65)) | (G.water > 0))
    for pts, r in ((BEEK_Z, 7.5), (BEEK_N, 13.5)):
        D, _ = lijn_afstand(X, Z, spline(pts, 1.0), r + 30)
        zand |= vrijgrond & (D < r + 2.6) & (G.h < 64.6)
    G.mat[zand] = ZAND
    P.beek = lijn_afstand(X, Z, spline(BEEK_Z, 1.0), 60)[0]
    # mud pools
    for (mx, mz, r) in ((5452, -352, 5.0), (5310, -140, 4.6)):
        d = np.hypot(X - mx, Z - mz) + 1.2 * vnoise(X, Z, 5, 77)
        G.mat[(d < r) & ((G.mat == 0) | (G.mat == ZAND)) & (G.water < 0)] = MODDER
        G.vrij |= d < r + 3
    P.modder = ((5452, -352), (5310, -140))
    log("plan8:", *P.log)
    P.top, P.half = V.top_van(G)
    return P


def BEERVAK(X, Z):
    return (X > 4560) & (X < 5040) & (Z > -370)


if __name__ == "__main__":
    import time
    t = time.time()
    P = land()
    print(time.time() - t, P.top.min(), P.top.max(), BP.Y)
    from PIL import Image
    G = P.G
    g = np.gradient(ndimage.gaussian_filter(G.h, .6))
    s = np.clip(.75 - .22 * (g[0] * .8 + g[1] * .6), .35, 1.2)
    kl = np.zeros(G.h.shape + (3,))
    kl[:] = (104, 146, 70)
    for c, q in ((3, (150, 120, 90)), (4, (190, 160, 110)), (5, (140, 140, 140)), (6, (120, 160, 80)), (7, (120, 90, 60)), (8, (220, 220, 215)), (9, (130, 150, 110)), (ZAND, (222, 210, 160)),
                 (AKKER, (220, 190, 80)), (AKKER2, (110, 130, 50)), (MODDER, (90, 70, 50))):
        kl[G.mat == c] = q
    for c, q in ((1, (230, 170, 190)), (2, (214, 190, 150)), (3, (140, 130, 80))):
        kl[(P.strook == c) & (G.mat == 0)] = q
    kl[P.rots] = kl[P.rots] * .3 + np.array((120, 118, 112)) * .7
    kl = kl * s[..., None] * (.75 + np.clip((G.h[..., None] - 60) / 130, 0, .5))
    kl[G.water > 0] = (70, 120, 190)
    im = Image.fromarray(np.clip(kl, 0, 255).astype(np.uint8).transpose(1, 0, 2))
    im.save(sys.argv[1] if len(sys.argv) > 1 else "plan8.png")
