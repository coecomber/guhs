"""Zone 9 "Het Opengeslagen Boek": THE ground plan (heights, water, surfaces, letters, paths) of the tile box tx 87..98, tz -26..-14
(x 5568..6335, z -1664..-833; local = world). Pure numpy over the column grid, no blocks (maak9.py fills and builds).

  land(log) -> Plan: X, Z, U, V (from the fold / the middle), h (STAND height = first free y, float), top (int), half (bool),
                     mat (codes below), tint (index in TINTEN), water (62 or -99), letter, blad / kaft masks, paden, wegen, bruggen, ...

How it meets the rest: the land starts as plan_vl.kolom (the mainland, NOT changed); my own land comes in with a mask of 48 blocks along
the four sides, so every edge column is exactly plan_vl's (the row z -833 too: zone 8 does the same on z -832). The Zijdebeek gets a new
course between z -853 and z -1616 (its old bed is filled in).

Half steps everywhere on the book: outside the cliffs the height never changes more than half a block per block (glijbaan(): the
greatest function under the wanted height with slope <= .5, with the fields of the tales fixed), so rounding to halves is walkable.
All numbers: renders-sprookjes/RENDERS_SPROOKJES.md "VERSIE 2" (boek.py / boek2.py).
"""
import heapq
import json
import math
import os
import sys

import numpy as np
from scipy import ndimage
from scipy.ndimage import distance_transform_edt as edt
from scipy.spatial import cKDTree

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
for _p in (os.path.join(VR, "zone8", "kit"), HIER, VR, os.path.join(VR, "vasteland")):
    if _p not in sys.path:
        sys.path.append(_p)
import adapter as A  # noqa: E402
from adapter import vnoise, hash3, glad  # noqa: E402

TX0, TZ0, TX1, TZ1 = 87, -26, 98, -14
X1, Z1, X2, Z2 = TX0 * 64, TZ0 * 64, TX1 * 64 + 64, TZ1 * 64 + 64        # excl. end
RAND = 48
CX, CZ, PB, PH, KR = 5940, -1250, 285, 215, 18
HTOP, HRAND, KAFT, GROND = (103.0, 101.0), (84.0, 86.0), 71, 68
#      key, nr, x, y, z, radius, tint
TALEN = [("toren", 1, 5782, 101, -1364, 30, "lila"), ("doorn", 2, 5702, 91, -1086, 36, "roze"), ("bigguhs", 3, 5787, 102, -1258, 47, "geel"),
         ("guhbin", 4, 5806, 103, -1143, 38, "mint"), ("balzaal", 5, 6171, 92, -1384, 36, "perzik"), ("oma", 6, 5708, 95, -1212, 30, "blauw"),
         ("blubs", 7, 5711, 92, -1313, 31, "mint"), ("kikker", 8, 6174, 92, -1131, 34, "mint"), ("lelijk", 9, 5906, 63, -1140, 0, "blauw"),
         ("guheizer", 10, 6072, 102, -1262, 33, "roze"), ("alice", 11, 6166, 95, -1241, 46, "lila"), ("laars", 12, 6084, 99, -1365, 34, "geel"),
         ("repel", 13, 6090, 100, -1181, 30, "perzik")]
LEGGER = (5994, 69, -984, 26)
POT = (6080, -1108)                                                      # the inkpot, flat (radius 17) on its own height
E_VAK = (CX - PB + 16, CZ - PH + 12, 66, 74)                            # frame of the golden E (x0, z0, width, depth)
OOR, OOR_BLAD, OOR_LAAG = 58, 88, 87.5                                    # dog-ear: size, height of the folded part, height of the corner (half a block lower)
LINT = [(5952, -1492), (5957, -1462), (5956, -1400), (5961, -1330), (5955, -1250), (5961, -1170), (5956, -1100), (5960, -1040), (5962, -1008),
        (5946, -972), (5918, -936)]
BEEK = [(5675, -838), (5675, -853), (5728, -900), (5800, -940), (5880, -968), (5928, -1002), (5940, -1036), (5937, -1100), (5943, -1170), (5937, -1250), (5943, -1330),
        (5936, -1400), (5941, -1466), (5972, -1506), (6030, -1548), (6089.5, -1617), (6094, -1640)]
BRUGGEN = {"z9_brug_1": -1320, "z9_brug_2": -1192, "z9_brug_3": -1082}
WEGEN = {                                                                # id -> (points, width, {pin index: height})
    "kantlijn": ([(5577, -833), (5596, -852), (5617, -870), (5660, -893), (5680, -891), (5688, -889.5)], 4, {0: None, -1: 67}),
    "kantlijn_oost": ([(5743, -884), (5770, -880), (5790, -874), (5812, -868)], 4, {0: 67}),
    "boekweg": ([(5918, -936), (5905, -920), (5862, -900), (5812, -868), (5801, -850), (5796, -834)], 4, {-1: None}),
    "noordweg": ([(5865, -1664), (5874, -1640), (5882, -1616), (5916, -1566), (5944, -1530), (5950, -1509)], 4, {0: None, -1: 67}),
}
# the six ascents: (id, side, coordinate of the top along the side, direction of the way down, colour)
OPGANGEN = [("w", "west", -1250, 1, "framboos"), ("o", "oost", -1256, 1, "hemelsblauw"), ("nw", "noord", 5672, 1, "boter"), ("no", "noord", 6186, -1, "pistache"),
            ("zw", "zuid", 5668, 1, "lavendel"), ("zo", "zuid", 6188, 1, "perzik")]
PADDOEL = {                                                              # path -> goal cell (the builder's own entrance)
    "lelijk": (5918, -1174), "guheizer": (6050, -1236), "repel": (6086, -1150), "laars": (6088, -1331), "bigguhs": (5791, -1212), "toren": (5784, -1333),
    "guhbin": (5810, -1105), "kikker": (6180, -1097), "alice": (6162, -1195), "balzaal": (6169, -1347), "blubs": (5713, -1282), "oma": (5705, -1182),
    "inktpot": (6058, -1106), "opgang_o": (6221, -1254), "letter_e": (5741, -1410)}
TINTEN = ["creme", "creme2", "lila", "roze", "geel", "mint", "perzik", "blauw"]
# surfaces
NATUUR, ZAND, WEG, GRAS, PAPIER, LETTER, LIJST, KRUL, LINTM, LINTR, PADM, LEER, GOUD, INKT, TAB, DUIM = 0, 2, 3, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22
LETTERS = os.path.join(HIER, "letters9.json")
STAP = .4999
NOORDVUUR = (5968, -1453)                                               # campfire at the head of the ribbon
POTVUUR = (6062, -1102)
NAUW = (3, 6, 7)
SMAL = {"bigguhs": (-76, -55, 2.8), "blubs": (76, 55, 1.2)}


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
    """Distance to a dense polyline + index of the nearest point (1e9 beyond r)."""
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


class Plan:
    pass


# ------------------------------------------------------------------------------------------------ the mainland
def basis(X, Z):
    """plan_vl's columns (with roads) and the dry land under them (no river, no road)."""
    import plan_vl as PL
    uit = {}
    pad = os.path.join(VR, "_cache", "z9_basis.npz")
    if os.path.exists(pad) and os.path.getmtime(pad) > os.path.getmtime(PL.__file__):
        d = np.load(pad)
        return {k: d[k] for k in d.files}
    for i in range(0, X.shape[0], 128):
        c = PL.kolom(X[i:i + 128], Z[i:i + 128], piep=False)
        for q in ("h", "opp", "soort", "C", "weg", "zone"):
            uit.setdefault(q, []).append(c[q])

    class Droog:
        def query(self, p, distance_upper_bound=0):
            return np.full(len(p), np.inf), np.zeros(len(p), int)
    echt = PL.rivieren
    P_, HW, RID, _ = echt()
    PL.rivieren = lambda: (P_, HW, RID, Droog())
    try:
        for i in range(0, X.shape[0], 128):
            c = PL.kolom(X[i:i + 128], Z[i:i + 128], met_wegen=False, piep=False)
            uit.setdefault("hd", []).append(c["h"])
            uit.setdefault("oppd", []).append(c["opp"])
    finally:
        PL.rivieren = echt
    uit = {q: np.concatenate(v) for q, v in uit.items()}
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    np.savez(pad, **uit)
    return uit


# ------------------------------------------------------------------------------------------------ slope limit
_BUUR = [(1, 0, 1.0), (-1, 0, 1.0), (0, 1, 1.0), (0, -1, 1.0), (1, 1, 1.414), (1, -1, 1.414), (-1, 1, 1.414), (-1, -1, 1.414)]


def _schuif(a, di, dj, leeg):
    b = np.full_like(a, leeg)
    n, m = a.shape
    b[max(0, di):n + min(0, di), max(0, dj):m + min(0, dj)] = a[max(0, -di):n + min(0, -di), max(0, -dj):m + min(0, -dj)]
    return b


def omlaag(h, masker, stap=STAP, n=400, l1=False):
    """Greatest function <= h on the mask whose steps are <= stap per block (diagonal 1.41 x; l1: only the four sides count)."""
    f = np.where(masker, h, np.inf)
    for _ in range(n):
        g = f
        for (di, dj, w) in _BUUR[:4] if l1 else _BUUR:
            g = np.minimum(g, _schuif(f, di, dj, np.inf) + stap * w)
        g = np.where(masker, g, np.inf)
        if not (g < f - 1e-9).any():
            break
        f = g
    return f


def omhoog(h, masker, stap=STAP, n=400, l1=False):
    return -omlaag(-h, masker, stap, n, l1)


def weg(P, naam, pts, br, pins, zijde=10, mat=WEG):
    """Graded road on the land: half steps along it, eases the land beside it."""
    p = spline(pts, 1.0)
    n = len(p)
    i = np.clip((p[:, 0] - X1).astype(int), 0, P.h.shape[0] - 1)
    k = np.clip((p[:, 1] - Z1).astype(int), 0, P.h.shape[1] - 1)
    ph = np.maximum(ndimage.uniform_filter1d(P.h[i, k], 17, mode="nearest"), 64.0)
    vast = {j: round(float(P.h[i[j], k[j]]) * 2) / 2 for j in range(n) if P.mat[i[j], k[j]] in (WEG, LINTM, LINTR)}
    for j, y in pins.items():
        j = j % n
        y = float(P.h[i[j], k[j]]) if y is None else float(y)
        for q in range(max(0, j - 2), min(n, j + 3)):
            vast[q] = y
    for _ in range(8):
        for rij in (range(1, n), range(n - 2, -1, -1)):
            for j, y in vast.items():
                ph[j] = y
            for j in rij:
                if j not in vast:
                    q = ph[j - rij.step]
                    ph[j] = min(max(ph[j], q - .27), q + .27)
    fout = [(int(p[j][0]), int(p[j][1]), round(ph[j - 1], 1), round(ph[j], 1)) for j in range(1, n) if abs(ph[j] - ph[j - 1]) > .55]
    if fout:
        P.log.append("weg %s te steil: %s" % (naam, fout[:3]))
    D, I = lijn_afstand(P.X, P.Z, p, br / 2 + zijde + 1)
    hh = ph[I]
    vrij = ~np.isin(P.mat, (WEG, LINTM, LINTR)) & ~(P.water > 0) & ~P.kaft & ~P.rand0
    f = 1 - glad(br / 2 + 1.2, br / 2 + zijde, D)
    P.h = np.where((D < br / 2 + zijde) & vrij, P.h + (hh - P.h) * f, P.h)
    kern = (D < br / 2 + .3 + (.4 * vnoise(P.X, P.Z, 6, 4) if mat == WEG else 0)) & vrij
    P.h = np.where(kern, np.round(hh * 2) / 2, P.h)
    P.mat[kern] = mat
    P.routeh |= (D < br / 2 + zijde)
    P.vrij |= D < br / 2 + 2
    P.wegen[naam] = (p, ph, br)
    return D


# ------------------------------------------------------------------------------------------------ the land
def land(log=print):
    P = Plan()
    P.log = []
    X, Z = np.meshgrid(np.arange(X1, X2) + .5, np.arange(Z1, Z2) + .5, indexing="ij")
    P.X, P.Z = X, Z
    U, V = X - CX, Z - CZ
    P.U, P.V = U, V
    d, av = np.abs(U), np.abs(V)
    b = basis(X, Z)
    P.basis = b
    h0 = b["h"].astype(float) + 1
    P.h0 = h0
    zee = b["soort"] == 1
    P.zee = zee
    randd = np.minimum(np.minimum(X - X1, X2 - X), np.minimum(Z - Z1, Z2 - Z)) - .5
    P.randd = randd
    P.rand0 = randd < 1
    m = glad(0, RAND, randd + np.clip(randd / 12, 0, 1) * 5 * vnoise(X, Z, 34, 91)) * (randd > .6)
    P.m = m
    # ---- the mainland without the old bed of the brook
    tussen = glad(0, 14, -853 - Z) * glad(0, 14, Z + 1616)
    droog = ndimage.gaussian_filter(b["hd"].astype(float) + 1, 2.0)
    rivier = (b["soort"] == 2) | (b["hd"] + 1 - h0 > .5)
    hg = np.where(zee, h0, h0 + np.where(rivier, np.maximum(0, droog - h0), 0) * tussen)
    glads = ndimage.gaussian_filter(hg, 2.0)
    hg = np.where(zee, h0, hg + (glads - hg) * m)
    # ---- the ground round the book
    rf = np.maximum(d - PB, av - PH) - KR                                  # > 0: outside the cover
    vlak = GROND + .8 * vnoise(X, Z, 40, 77) * glad(16, 34, rf)
    hg = np.where((rf < 70) & ~zee, hg + (vlak - hg) * (1 - glad(0, 70, rf)) * m, hg)
    P.blad = blad = (d < PB) & (av < PH)
    P.kaft = kaft = (rf < 0) & (d > 22) & ~blad
    P.rf = rf
    P.buiten = np.maximum(d - PB, av - PH)                                  # > 0 outside the pages
    P.mat = mat = np.zeros(X.shape, np.int8)
    P.tint = np.zeros(X.shape, np.int8)
    P.vrij = np.zeros(X.shape, bool)
    P.routeh = np.zeros(X.shape, bool)
    P.water = np.where(zee, 62, -99)
    P.tab = np.zeros(X.shape, np.int8)
    P.wegen = {}
    # ---- one page
    ht, hr = np.where(U < 0, *HTOP), np.where(U < 0, *HRAND)
    p = 65 + (ht - 65) * glad(21, 138, d)
    p = np.where(d > 138, ht + (hr - ht) * glad(130, 325, d), p)
    golf = (1.5 * np.sin(Z / 41 + .7 * np.sign(U)) + 1.2 * vnoise(X, Z, 60, 74)) * glad(30, 100, d)
    p = p + golf
    # ---- the brook
    bp = spline(BEEK, 1.0)
    Db, Ib = lijn_afstand(X, Z, bp, 80)
    uit = np.maximum(0, av - PH)
    r = 7.0 + 2.6 * glad(20, 90, uit) + 4.9 * glad(-960, -856, Z)           # 14 wide in the fold, 19 outside, 29 where it joins the old bed
    r = r - .8 * glad(1560, 1612, -Z)                                      # (and 18 wide again where it joins in the north)
    Db = np.where(uit > 30, Db + 1.1 * vnoise(X, Z, 11, 28) * glad(30, 60, uit) * tussen, Db)
    P.Db, P.beekr = Db, r
    nieuw = (Z < -852) & (Z > -1617)
    # ---- fixed heights on the pages
    vast = np.full(X.shape, np.nan)
    P.dplek = np.full(X.shape, 999.0)
    P.veld = np.zeros(X.shape, np.int8)
    for (k, nr, cx, cy, cz, rr, t) in TALEN:
        if not rr:
            continue
        q = np.hypot(X - cx - .5, Z - cz - .5)
        rim = np.full(X.shape, rr + .9)
        if k in SMAL:                                                     # its rim slopes a little where a neighbour lies too close (only lawn there)
            dx, dz, minder = SMAL[k]
            rim = rim - (minder + .9) * glad(.78, .94, ((X - cx) * dx + (Z - cz) * dz) / np.maximum(q * math.hypot(dx, dz), 1))
        vast[q < rim] = cy
        P.veld[q < rr + .8] = nr
        P.vrij |= q < rr + 1
        P.dplek = np.minimum(P.dplek, q - rr)
    u, v = X - E_VAK[0], Z - E_VAK[1]
    vak = (u > 0) & (u < E_VAK[2]) & (v > 0) & (v < E_VAK[3])
    P.evak = vak
    P.ey = int(round(float(np.median(p[vak]))))
    vast[vak] = P.ey
    qp = np.hypot(X - POT[0] - .5, Z - POT[1] - .5)
    P.qpot = qp
    P.poty = int(round(float(np.median(p[qp < 16]))))
    vast[qp < 22.5] = P.poty
    for (fx, fz) in (NOORDVUUR,):
        vast[np.hypot(X - fx - .5, Z - fz - .5) < 5.5] = 65
        P.vrij |= np.hypot(X - fx - .5, Z - fz - .5) < 6
    # dog-ear
    a, c = PB - U, PH - V
    hoek = blad & (a > 0) & (c > 0) & (a + c < OOR)
    om = blad & (a < OOR) & (c < OOR) & (a + c >= OOR)
    P.oor, P.oorhoek, P.oorom = hoek | om, hoek, om
    vast[om] = OOR_BLAD
    vast[hoek] = OOR_LAAG
    # Het Lelijke Guhje: the box in the fold
    sa, sc = np.abs(X - 5906) / 25.5, np.abs(Z + 1140) / 35.0
    s = ((sa ** 4 + sc ** 4) ** .25 - 1) * 30
    lel = s < .3
    P.lel, P.lels = lel, s
    P.veld[lel] = 9
    P.vrij |= s < 2
    P.dplek = np.minimum(P.dplek, s)
    # ---- slope limit on the pages
    nat = Db <= r
    reg = blad & ~lel & ~nat
    oever = 63.0 + np.maximum(0, Db - r - 1.2) * .48
    wens = np.minimum(p, oever)
    vk = reg & ~np.isnan(vast)
    nauw = np.isin(P.veld, NAUW)                                          # (tales that lie close together: the diagonal counts double)
    hi = np.minimum(omlaag(np.where(vk & ~nauw, vast, np.inf), reg), omlaag(np.where(vk & nauw, vast, np.inf), reg, l1=True))
    lo = np.maximum(omhoog(np.where(vk & ~nauw, vast, -np.inf), reg), omhoog(np.where(vk & nauw, vast, -np.inf), reg, l1=True))
    strijd = reg & (lo > hi + .05)
    if strijd.any():
        ii = np.argwhere(strijd)
        P.log.append("VELDEN BOTSEN: %d kolommen, bv %s (%.1f > %.1f)" % (len(ii), (int(ii[0][0]) + X1, int(ii[0][1]) + Z1), lo[ii[0][0], ii[0][1]], hi[ii[0][0], ii[0][1]]))
    hp = omlaag(np.clip(np.clip(wens, lo, None), None, hi), reg)
    P.strijd = strijd                                                     # (no room for half steps: the rest is shared, whole steps at most)
    hp = np.where(strijd, (lo + hi) / 2, hp)
    hp = np.where(vk, vast, hp)
    P.lo, P.hi = lo, hi
    # ---- behind the box the page ends in a paper cliff with one broad ledge
    # (the page cannot come down from Guhbin's field in half steps): the leaves of the book fan out as a stack of torn, planted terraces
    lm = np.zeros(X.shape, bool)
    for z_, rij in json.load(open(LETTERS, encoding="utf-8"))["rijen"].items():
        for (a_, n_) in rij:
            lm[a_ - X1:a_ - X1 + n_, int(z_) - Z1] = True
    pm = np.ones(X.shape, bool)
    pad_ = os.path.join(HIER, "paden9.json")
    if os.path.exists(pad_):
        for l_ in json.load(open(pad_))["paden"].values():
            for (a_, b_) in l_:
                pm[a_ - X1, b_ - Z1] = False
    WAAIER = 11.0
    hoog_ = np.where(reg, hp - 63, 0)
    klif = reg & (s < WAAIER) & (U < 0) & (hoog_ > 4) & (edt(~lm) > 2.3) & (edt(pm) > 4.5)
    t_ = np.clip((s + 1.1 * vnoise(X, Z, 9, 51) + .5 * vnoise(X, Z, 3.5, 52) + .6) / WAAIER, 0, .999)
    trap_ = np.maximum(2, np.ceil(ndimage.median_filter(hoog_, 9) / 3.1))
    waaier = np.round(63 + hoog_ * (np.floor(t_ * trap_) + .55) / trap_)
    hp = np.where(klif, np.minimum(hp, waaier), hp)
    P.klif = klif
    # red ribbons hang down over the leaves
    hk_ = np.degrees(np.arctan2(Z + 1140, X - 5906)) % 360
    P.lintval = klif & np.isin(np.floor(hk_ / 2.6).astype(int), [int(q / 2.6) for q in (150, 183, 212)])
    # ---- put it together
    h = hg
    # the gutter of the spine runs on through the cover
    dal = (d < 60) & ~blad & (av < PH + KR + 60)
    h = np.where(dal & (d < 24), np.minimum(h, 65 + 4 * glad(14, 24, d)), h)
    kh = np.minimum(KAFT, 65 + .5 * np.floor(d - 20))                     # the cover is round at the spine
    h = np.where(kaft, kh, h)
    dk = np.maximum(d - 22, 0)
    # the ground in front of the cover: flat, so every ramp ends well
    h = np.where((rf >= 0) & (rf < 14) & (d > 60) & ~zee, GROND, h)
    h = np.where(blad, p, h)
    h = np.where(reg, hp, h)
    h = np.where(lel, 63, h)
    P.h = h
    # brook: outside the pages a soft valley, then the bed
    bu = nieuw & ~lel
    k = np.where(uit > 0, 1.0, 0.0)
    val = 63.0 + np.maximum(0, Db - r - 1.2) * np.where(uit > 0, .3, .48)
    P.h = np.where(bu & (Db > r) & (k > 0) & (Db < 70) & ~kaft, np.minimum(P.h, val), P.h)
    P.h = np.where(bu & (Db <= r) & (Z < -853), np.minimum(P.h, 62 - .6 - 2.4 * (1 - (Db / r) ** 2)), P.h)
    P.h = np.where(bu & (Db <= r) & (Z >= -853), np.minimum(h0, P.h), P.h)
    oud = (Z >= -853) | (Z <= -1616)
    P.h = np.where(oud, h0 + (P.h - h0) * np.where(rivier, 0, m), P.h)
    P.h = np.where(P.rand0, h0, P.h)
    P.water = np.where((P.h < 62.5) & ~zee & ~lel, 62, P.water)
    P.h = np.where((P.water > 0) & ~zee, np.minimum(P.h, 61.9), P.h)
    mat[blad] = GRAS
    mat[kaft] = LEER
    P.beekbed = (P.water > 0) & ~zee
    nz = ndimage.binary_dilation(P.beekbed, iterations=2)
    mat[(nz & (mat == NATUUR)) | ((Db < r + 1.7) & nieuw & ~kaft & ~lel)] = ZAND
    # De Boekenlegger
    import boekenlegger as BL
    h2, w2, _ = BL.terrein(X, Z, P.h, P.water > 0, LEGGER[0], LEGGER[1], LEGGER[2])
    h2 = np.where(kaft | blad, P.h, h2)
    P.h = np.where(P.water > 0, P.h, h2)
    P.qleg = np.hypot(X - LEGGER[0] - .5, Z - LEGGER[2] - .5)
    P.vrij |= P.qleg < LEGGER[3] + 5
    kleuren(P)
    klimwerk(P)
    letters(P)
    lint(P)
    for n, (pts, br, pins) in WEGEN.items():
        weg(P, n, pts, br, pins)
    paden(P, log)
    inkt(P)
    P.h = np.where(P.rand0, h0, P.h)
    afmaken(P)
    log("plan9:", *P.log)
    return P


def kleuren(P):
    """Tints (water colours per tale) and bare paper."""
    X, Z, U, V, d, mat = P.X, P.Z, P.U, P.V, np.abs(P.U), P.mat
    n1 = vnoise(X, Z, 46, 82)
    hs = np.clip(.5 + .62 * vnoise(X, Z, 9, 83) + .34 * vnoise(X, Z, 3.2, 84) + .12 * (hash3(X, 0 * X, Z, 83) - .5), 0, 1)
    t = np.where(hs < .30 + .25 * n1, 1, 0).astype(np.int8)
    for (k, nr, cx, cy, cz, r, tn) in TALEN:
        if r:
            q0 = np.hypot(X - cx - .5, Z - cz - .5)
        else:
            q0, r = P.lels + 27, 27
        q = q0 + 7 * vnoise(X, Z, 15, 85) + 3 * vnoise(X, Z, 5, 86)
        kans = 1 - glad(r * .80, r * 1.28, q)
        ring = np.exp(-((q - r * 1.02) / 2.2) ** 2) * .5
        t[hs < np.maximum(kans, ring)] = TINTEN.index(tn)
    vouw = (d < 30 + 8 * n1) & (hs < 1 - glad(14, 34, d)) & P.blad
    t[vouw & (t < 2)] = TINTEN.index("mint")
    t[P.evak] = TINTEN.index("roze")
    t[P.oor & (hs < .6)] = TINTEN.index("perzik")
    P.tint = t
    pv = vnoise(X, Z, 24, 87) + .5 * vnoise(X, Z, 8, 88)
    pap = P.blad & (pv > .42) & (P.dplek > 1) & ~P.oor
    pap |= P.blad & (P.buiten > -3) & (d > 30)
    pap |= P.oorhoek | (P.oorom & (hash3(X, 0 * X, Z, 93) > .35))
    mat[pap & (mat == GRAS)] = PAPIER
    mat[P.evak] = GRAS
    u, v = X - E_VAK[0], Z - E_VAK[1]
    rnd = P.evak & ((u < 4) | (u > 62) | (v < 4) | (v > 70))
    mat[rnd] = LIJST
    mat[P.evak & ~rnd & (np.abs(np.sin(u * .34 + 1.4 * np.sin(v * .25)) * 2 + np.sin(v * .42)) < .22)] = KRUL
    P.vrij |= P.evak
    # cover: golden corners and line; the thumb print
    k = P.kaft
    av = np.abs(V)
    hoek = k & ((PB + KR - d) + (PH + KR - av) < 46)
    lijn = k & (np.abs(np.minimum(PB + KR - d, PH + KR - av) - 3.5) < 1)
    mat[hoek | lijn] = GOUD
    # thumb print (from above): a swirl of ink lines, 15 long
    tx, tz = X - 6234.5, Z + 1472.5
    c, s = math.cos(.55), math.sin(.55)
    a, b = (tx * c + tz * s) / 5.6, (-tx * s + tz * c) / 8.2
    q = np.hypot(a, b)
    w = q * 5.4 + .5 * np.sin(np.arctan2(b, a) * 2 + .7)
    mat[k & (q < 1) & (np.mod(w, 1.35) < .72)] = DUIM


def klimwerk(P):
    """The six ascents along the cliffs (coloured tabs), the ramps of the cover."""
    X, Z, h = P.X, P.Z, P.h
    P.opgang = np.zeros(X.shape, np.int8)
    P.opgangen = {}
    for n, (oid, kant, t0, richt, kleur) in enumerate(OPGANGEN, 1):
        lang = Z if kant in ("west", "oost") else X
        if kant == "west":
            q, rand = CX - PB - X, (CX - PB, None)
        elif kant == "oost":
            q, rand = X - (CX + PB), (CX + PB - 1, None)
        elif kant == "noord":
            q, rand = CZ - PH - Z, (None, CZ - PH)
        else:
            q, rand = Z - (CZ + PH), (None, CZ + PH - 1)
        ci = (rand[0] if rand[0] is not None else t0), (rand[1] if rand[1] is not None else t0)
        top = round(float(h[int(ci[0] - X1), int(ci[1] - Z1)]) * 2) / 2
        s = (lang - t0) * richt                                           # along the way down
        n_ = int(round((top - KAFT) * 2))
        hh = np.clip(top - .5 * np.maximum(0, np.floor(s) - 1), KAFT, top)
        m = (q > 0) & (q < 3) & (s > -3) & (s < n_ + 3)
        P.h = np.where(m, hh, P.h)
        P.mat[m] = TAB
        P.tab[m] = n
        P.vrij |= (q > -3) & (q < 5) & (s > -5) & (s < n_ + 5)
        # the page at the top is level with the landing
        bij = P.blad & (q > -4) & (q <= 0) & (s > -3) & (s < 2)
        P.opgangen[oid] = (ci, top, kleur, kant)
        P.log.append("opgang %s top %.1f op %s" % (oid, top, ci))
        P.opgang[bij] = n
    # cover ramps: every <= 36 blocks, six half steps down to the ground
    rf, U, V = P.rf, P.U, P.V
    buiten = (rf > 0) & (rf < 6)
    hh = KAFT - .5 * np.ceil(rf)
    for kant in (0, 1):
        lang = V if kant == 0 else U
        dwars = np.abs(U) - (PB + KR) if kant == 0 else np.abs(V) - (PH + KR)
        L = (PH if kant == 0 else PB) + KR
        for t in np.arange(-L + 22, L - 10, 34.5):
            if kant == 1 and abs(t) < 46:
                continue
            m = buiten & (np.abs(lang - t) < 2.5) & (dwars > 0) & (dwars < 6)
            if kant == 1:
                m &= ~((V > 0) & (P.qleg < 60) & (U > 8) & (np.abs(U - 54) < 30))
            P.h = np.where(m, hh, P.h)
            P.mat[m] = LEER
            P.vrij |= m


def letters(P):
    P.letter = np.zeros(P.X.shape, bool)
    d = json.load(open(LETTERS, encoding="utf-8"))
    for z, rij in d["rijen"].items():
        for (a, n) in rij:
            P.letter[a - X1:a - X1 + n, int(z) - Z1] = True
    P.letterd = edt(~P.letter)
    assert int(P.letter.sum()) == d["aantal"] and not (P.letter & ~P.blad).any()
    P.mat[P.letter] = LETTER


def lint(P):
    X, Z = P.X, P.Z
    p = spline(LINT, 1.0)
    n = len(p)
    i, k = (p[:, 0] - X1).astype(int), (p[:, 1] - Z1).astype(int)
    ph = np.where(P.water[i, k] > 0, np.nan, P.h[i, k])
    ok = ~np.isnan(ph)
    ph = np.interp(np.arange(n), np.arange(n)[ok], ph[ok])
    # the north bridge: where the ribbon crosses the brook
    nat = P.Db[i, k] < P.beekr[i, k] + 2.5
    P.lint_nat = nat
    ph = np.where(nat, 66.0, ndimage.uniform_filter1d(ph, 15, mode="nearest"))
    ph = np.maximum(ph, 64.5)
    for _ in range(6):
        for rij in (range(1, n), range(n - 2, -1, -1)):
            for j in rij:
                q = ph[j - rij.step]
                ph[j] = min(max(ph[j], q - .3), q + .3)
    D, I = lijn_afstand(X, Z, p, 16)
    hh = ph[I]
    w = P.water > 0
    f = (1 - glad(5, 14, D)) * (D < 15) * ~w
    bk = P.blad & (P.Db < P.beekr + 3)
    P.h = np.where(bk, P.h, P.h + (hh - P.h) * f)
    kern = (D < 3.6) & ~w
    P.h = np.where(kern, np.round(hh * 2) / 2, P.h)
    P.mat[kern] = LINTM
    P.mat[(np.abs(D - 3.2) < .75) & (P.mat == LINTM)] = LINTR
    P.vrij |= D < 6
    e, t = p[-1], p[-1] - p[-4]
    t = t / np.linalg.norm(t)
    a, q = (X - e[0]) * t[0] + (Z - e[1]) * t[1], -(X - e[0]) * t[1] + (Z - e[1]) * t[0]
    st = (a > -6) & (a < 12) & (np.abs(q) < 5.5) & (a < 4 + np.abs(q) * 1.4)
    y = round(float(ph[-1]) * 2) / 2
    P.h = np.where(st, y, P.h)
    near = ndimage.binary_dilation(st, iterations=10) & ~st & ~kern & ~w
    ds = edt(~st)
    P.h = np.where(near, P.h + (y - P.h) * (1 - glad(1, 10, ds)), P.h)
    P.mat[st] = np.where(np.abs(np.abs(q[st]) - 4.2) < .7, LINTR, LINTM)
    P.routeh |= (D < 15) | (ds < 10)
    P.lintd = np.minimum(D, np.where(st, 0, 1e9))
    P.wegen["lint"] = (p, ph, 7)


def bruggen_masker(P):
    b = np.zeros(P.X.shape, bool)
    for z in BRUGGEN.values():
        b |= (np.abs(P.U) < 18) & (np.abs(P.Z - z - .5) < 2)
    return b


def paden(P, log):
    """Paths between the lines (Dijkstra): never over letters, through a tale's circle or water; over the brook only on the bridges."""
    pad = os.path.join(HIER, "paden9.json")
    X, Z, U, V = P.X, P.Z, P.U, P.V
    x0, z0 = CX - PB - X1, CZ - PH - Z1
    n, m = 2 * PB, 2 * PH
    sl = (slice(x0, x0 + n), slice(z0, z0 + m))
    sleutel = "%d %d" % (int(P.letter.sum()), 6)
    oud = json.load(open(pad)) if os.path.exists(pad) else {}
    if oud.get("sleutel") == sleutel and set(oud["paden"]) == set(PADDOEL):
        lijnen = [(k, l) for k, l in oud["paden"].items()]
    else:
        dls = P.letterd[sl]
        base = 1 + np.where(dls < 3.2, 1.5, 0)
        brug = bruggen_masker(P)[sl]
        nat = P.Db[sl] < P.beekr[sl] + 2.5
        dicht = (dls < 2.15) | (nat & ~brug) | P.evak[sl] | P.oor[sl] | (P.buiten[sl] > -4) | (P.qpot[sl] < 20)
        dicht |= (P.lels[sl] < 2.4)
        steil = np.maximum(np.abs(np.gradient(P.h[sl])[0]), np.abs(np.gradient(P.h[sl])[1]))
        dicht |= (steil > .8) & ~brug
        for (k, nr, cx, cy, cz, r, t) in TALEN:
            if r:
                dicht |= np.hypot(X[sl] - cx - .5, Z[sl] - cz - .5) < r + 2.2
        net = np.isin(P.mat[sl], (LINTM, LINTR))
        net |= brug
        net0 = net.copy()
        kost0 = base
        buren = [(1, 0, 1), (-1, 0, 1), (0, 1, 1), (0, -1, 1), (1, 1, 1.42), (1, -1, 1.42), (-1, 1, 1.42), (-1, -1, 1.42)]
        lijnen = []
        for k, (gx, gz) in PADDOEL.items():
            g = (gx - (CX - PB), gz - (CZ - PH))
            f = dicht.copy()
            f[np.hypot(X[sl] - gx - .5, Z[sl] - gz - .5) < 7] = False
            for (kk, nr, cx, cy, cz, r, t) in TALEN:                      # along the inside of its own rim (not the north side)
                if kk == k and r:
                    q = np.hypot(X[sl] - cx - .5, Z[sl] - cz - .5)
                    f[(q > r - 4) & (q < r + 2.3) & (Z[sl] > cz - .2 * r)] = False
            f |= dls < 1.6
            f |= P.evak[sl]
            D = np.full(f.shape, np.inf)
            V0 = np.full(f.shape, -1, np.int64)
            hp = []
            for (i, j) in np.argwhere(net & ~f):
                D[i, j] = 0
                hp.append((0.0, i * m + j))
            heapq.heapify(hp)
            kost = np.where(f, np.inf, kost0)
            while hp:
                dd, c = heapq.heappop(hp)
                i, j = divmod(c, m)
                if dd > D[i, j]:
                    continue
                if (i, j) == g:
                    break
                for (a, b, w) in buren:
                    p, q = i + a, j + b
                    if 0 <= p < n and 0 <= q < m:
                        nd = dd + w * kost[p, q]
                        if nd < D[p, q]:
                            D[p, q] = nd
                            V0[p, q] = c
                            heapq.heappush(hp, (nd, p * m + q))
            if not np.isfinite(D[g]):
                P.log.append("GEEN PAD %s" % k)
                continue
            c, l = g[0] * m + g[1], []
            while c >= 0:
                i, j = divmod(c, m)
                l.append((int(i + CX - PB), int(j + CZ - PH)))
                if net[i, j]:
                    break
                c = V0[i, j]
            l = l[::-1]
            for (a, b) in l:
                i, j = a - (CX - PB), b - (CZ - PH)
                net[max(0, i - 1):i + 2, max(0, j - 1):j + 2] = True
            lijnen.append((k, l))
            log("pad", k, len(l), "vanaf", l[0])
        json.dump({"sleutel": sleutel, "paden": dict(lijnen)}, open(pad, "w", newline=""))
    P.paden = {}
    for (k, l) in lijnen:
        if len(l) < 3:
            continue
        p = spline([(a + .5, b + .5) for a, b in l[::5] + [l[-1]]], 1.0)
        D, _ = lijn_afstand(X, Z, p, 6)
        kern = (D < 1.8 + .25 * vnoise(X, Z, 6, 4)) & P.blad & np.isin(P.mat, (GRAS, PAPIER)) & ~P.beekbed & ~P.lel
        P.mat[kern] = PADM
        P.vrij |= D < 3
        P.paden[k] = p


def inkt(P):
    """The pool round the inkpot, a stream to the fold and one to the right edge: terraced (level water behind paper sills)."""
    X, Z = P.X, P.Z
    P.ink = np.zeros(X.shape, np.int16)                                   # 0 = none, else the y of the ink's surface block
    P.inkrand = np.zeros(X.shape, bool)                                   # rim and sills: paper, with the surface at inky + 1
    P.inkh = np.zeros(X.shape, np.int16)
    vrij = P.blad & (P.letterd > 1.4) & (P.dplek > 3) & np.isin(P.mat, (GRAS, PAPIER)) & ~P.oor & ~P.beekbed
    ruim = vrij & ndimage.minimum_filter(vrij, 3)
    q = P.qpot + 2.2 * vnoise(X, Z, 10, 95) + 1.2 * vnoise(X, Z, 4, 96)
    hk = np.degrees(np.arctan2(Z - POT[1] - .5, X - POT[0] - .5)) % 360
    plas = (q < 16) & (P.qpot < 17) & ruim & ~((hk > 158) & (hk < 200))      # (dry ground at the foot of the paper stair)
    y = P.poty - 1
    P.ink[plas] = y
    P.stroom = {}
    kaal = ndimage.gaussian_filter(P.h, 1.0)
    for naam, doel in (("beek", (14, 150)), ("rand", (PB - 2, 150))):
        l = _stroom(P, doel)
        if not l:
            P.log.append("geen inktstroom " + naam)
            continue
        p = np.array([(a + .5, b + .5) for a, b in l], float)
        p = np.stack([ndimage.uniform_filter1d(p[:, 0], 5, mode="nearest"), ndimage.uniform_filter1d(p[:, 1], 5, mode="nearest")], 1)
        p = p[np.hypot(p[:, 0] - POT[0], p[:, 1] - POT[1]) > 13]
        P.stroom[naam] = p
        D, I = lijn_afstand(X, Z, p, 5)
        # the lowest ground beside every point of the stream -> level of the water there, never rising
        n = len(p)
        laag = np.full(n, 999.0)
        m = (D < 3.2)
        np.minimum.at(laag, I[m], np.floor(P.h[m]))
        laag = np.minimum(laag, 999)
        peil = np.zeros(n, int)
        cur = y
        start = 0
        drempel = np.zeros(n, bool)
        j = 0
        while j < n:
            e = min(n, j + 6)
            nodig = int(laag[j:e].min()) - 1
            if nodig < cur:
                if j:
                    drempel[j] = True
                cur = nodig
            peil[j:e] = cur
            j = e
        br = 2.0 + .6 * vnoise(X, Z, 7, 97)
        bed = (D < br) & vrij
        # a sill across the stream where the level drops
        sil = np.zeros(X.shape, bool)
        for j in np.nonzero(drempel)[0]:
            sil |= (np.abs(I - j) < 1) & (D < 3)
        wat = bed & ~sil & (P.ink == 0)
        P.ink[wat] = peil[I][wat]
    for k, (a, rr, s) in enumerate(((.3, 21, 2.0), (1.2, 25, 1.6), (2.4, 24, 2.2), (3.0, 29, 1.4), (3.7, 23, 1.9), (4.4, 27, 1.5), (5.2, 24, 2.1), (5.9, 28, 1.6), (.8, 33, 1.3), (2.0, 35, 1.5), (4.9, 34, 1.2), (5.6, 38, 1.4))):
        qq = np.hypot(X - POT[0] - math.cos(a) * rr, Z - POT[1] - math.sin(a) * rr * .8)
        sp = (qq < s) & ruim & (P.letterd > 2.5) & (P.ink == 0) & (P.qpot > 18)
        if sp.sum() < 3:
            continue
        P.ink[sp] = int(np.floor(P.h[ndimage.binary_dilation(sp)]).min()) - 1
    # every ink cell has ink on its own level or something solid beside it: raise a rim where the ground beside is lower, sill where levels meet
    for _ in range(3):
        for (di, dj) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            bu = _schuif(P.ink, di, dj, 0)
            # a cell with a higher level than its neighbour loses its water (becomes sill)
            weg_ = (P.ink > 0) & (bu > 0) & (P.ink > bu)
            P.inkh = np.where(weg_, P.ink + 1, P.inkh)
            P.ink = np.where(weg_, 0, P.ink)
    nat = P.ink > 0
    for (di, dj) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        bu = _schuif(P.ink, di, dj, 0)
        rim = (bu > 0) & ~nat & ~P.beekbed
        P.inkh = np.where(rim, np.maximum(P.inkh, bu + 1), P.inkh)
    P.inkrand = (P.inkh > 0) & ~nat
    P.mat[nat] = INKT
    P.vrij |= nat | (P.qpot < 22)


def _stroom(P, doel):
    X, Z, U, V = P.X, P.Z, P.U, P.V
    x0, z0 = CX - PB - X1, CZ - PH - Z1
    n, m = 2 * PB, 2 * PH
    sl = (slice(x0, x0 + n), slice(z0, z0 + m))
    u, v = U[sl], V[sl]
    f = (P.letterd[sl] < 2.8) | P.oor[sl] | (P.dplek[sl] < 4)
    kost = np.where(f, np.inf, 1 + .8 * (vnoise(u, v, 12, 9) + 1) + (P.mat[sl] == PADM) * 4 + np.where(P.h[sl] > P.poty + .4, 2.0, 0))
    a = (POT[0] - CX, POT[1] - CZ)
    kost[np.hypot(u - a[0], v - a[1]) < 16] = 1
    D = np.full(u.shape, np.inf)
    V0 = np.full(u.shape, -1, np.int64)
    s = (int(a[0] + PB), int(a[1] + PH))
    D[s] = 0
    hp = [(0.0, s[0] * m + s[1])]
    while hp:
        d, c = heapq.heappop(hp)
        i, j = divmod(c, m)
        if d > D[i, j]:
            continue
        if (doel[0] < 60 and u[i, j] < doel[0] + 6) or (doel[0] > 200 and i >= n - 4):
            l = []
            while c >= 0:
                i, j = divmod(c, m)
                l.append((i + CX - PB, j + CZ - PH))
                c = V0[i, j]
            return l[::-1]
        for (p, q, w) in ((1, 0, 1), (-1, 0, 1), (0, 1, 1), (0, -1, 1), (1, 1, 1.42), (1, -1, 1.42), (-1, 1, 1.42), (-1, -1, 1.42)):
            p, q = i + p, j + q
            if 0 <= p < n and 0 <= q < m:
                nd = d + w * kost[p, q]
                if nd < D[p, q]:
                    D[p, q] = nd
                    V0[p, q] = c
                    heapq.heappush(hp, (nd, p * m + q))
    return None


def afmaken(P):
    """Last slope limit round the ribbon and paths, rounding to halves, surfaces on steep parts."""
    h = P.h
    boek = P.blad & ~P.beekbed & ~P.lel
    klif = boek & (P.lels < 13) & (P.U < 0)
    reg = boek & ~klif
    vast = reg & ((P.veld > 0) | P.strijd)
    P.h = np.where(reg, np.where(vast, h, omlaag(h, reg, l1=True)), h)
    # the ground in front of the cover and along the ribbon outside the pages: half steps too
    buiten = ~P.blad & ~P.kaft & (P.water < 0) & ~P.zee & (P.rf > -KR) & ((P.rf < 40) | P.routeh | (P.qleg < 50)) & (P.randd > 1)
    P.boekgrond = buiten
    weg_ = np.isin(P.mat, (LEER, TAB))
    reg = buiten & ~weg_
    P.h = np.where(reg, omlaag(P.h, reg), P.h)
    hf = np.floor(P.h * 2 + 1e-6) / 2
    natuur = np.isin(P.mat, (NATUUR, ZAND))                               # nature keeps whole blocks; everything built is in halves
    top = np.where(natuur | (P.water > 0), np.floor(P.h + .5), np.floor(hf)).astype(int)
    half = ~natuur & ~(P.water > 0) & (hf - np.floor(hf) > .25)
    nat = P.ink > 0                                                       # ink and its rims are level
    top = np.where(nat, P.ink + 1, top)
    half &= ~nat
    top = np.where(P.inkrand, np.maximum(top, P.inkh), top)
    half &= ~(P.inkrand & (P.inkh >= top))
    top = np.where(P.rand0, P.h0.astype(int), top)
    half &= ~P.rand0
    P.top, P.half = top, half
    P.hf = top + .5 * half


def klimcheck(P, log=print):
    """On the columns: run (steps of half a block, there and back) from the ribbon. Returns the mask of what is reached."""
    from scipy.sparse import coo_matrix
    from scipy.sparse.csgraph import connected_components
    ok = ~(P.water > 0) & ~(P.ink > 0)
    br = bruggen_masker(P)
    hf = np.where(br, np.maximum(P.hf, 65), P.hf)
    ok |= br
    N = ok.size
    ids = np.arange(N).reshape(ok.shape)
    a, b = [], []
    for (x, y) in (((slice(1, None), slice(None)), (slice(None, -1), slice(None))), ((slice(None), slice(1, None)), (slice(None), slice(None, -1)))):
        m = ok[x] & ok[y] & (np.abs(hf[x] - hf[y]) < .51)
        a.append(ids[x][m])
        b.append(ids[y][m])
    a, b = np.concatenate(a), np.concatenate(b)
    _, lab = connected_components(coo_matrix((np.ones(len(a), np.int8), (a, b)), shape=(N, N)), directed=False)
    lab = lab.reshape(ok.shape)
    vanaf = lab[5956 - X1, -1400 - Z1]
    in_ = lab == vanaf
    for n, m in (("bladzijden", P.blad & ok & ~P.lel), ("velden", (P.veld > 0) & ok), ("kaft", P.kaft), ("lint", np.isin(P.mat, (LINTM, LINTR))), ("paden", P.mat == PADM), ("wegen", P.mat == WEG),
                 ("opgangen", P.mat == TAB), ("boekgrond", P.boekgrond & ok), ("letters", P.letter)):
        log("  %-11s %6d kolommen, rennend bereikt %.2f %%" % (n, m.sum(), 100 * (m & in_).sum() / max(1, m.sum())))
    tel = np.bincount(lab[ok & ~in_ & (P.rf < 30)])
    for c in np.argsort(tel)[::-1][:10]:
        if tel[c] > 20:
            q = np.argwhere(lab == c)
            log("   los stuk van %d: x %d..%d z %d..%d h %.1f" % (tel[c], q[:, 0].min() + X1, q[:, 0].max() + X1, q[:, 1].min() + Z1, q[:, 1].max() + Z1, hf[lab == c].mean()))
    return in_


def plaatje(P, pad):
    from PIL import Image
    kl = np.zeros(P.X.shape + (3,))
    kl[:] = (112, 150, 78)
    T = np.array([(236, 228, 190), (222, 222, 170), (210, 194, 230), (240, 196, 200), (242, 222, 136), (176, 222, 186), (243, 206, 164), (180, 212, 230)])
    m = P.mat == GRAS
    kl[m] = T[P.tint[m]]
    for c, q in ((ZAND, (222, 210, 160)), (WEG, (150, 120, 90)), (PAPIER, (246, 240, 222)), (LETTER, (52, 54, 104)), (LIJST, (236, 184, 70)), (KRUL, (200, 90, 130)), (LINTM, (198, 48, 58)),
                 (LINTR, (236, 184, 70)), (PADM, (150, 112, 84)), (LEER, (150, 60, 44)), (GOUD, (236, 190, 80)), (INKT, (30, 35, 82)), (TAB, (240, 120, 170)), (DUIM, (30, 30, 60))):
        kl[P.mat == c] = q
    g = np.gradient(P.hf)
    s = np.clip(.95 - .10 * (g[0] * .8 + g[1] * .6), .5, 1.2)
    kl = kl * s[..., None]
    kl[(P.water > 0) & ~(P.ink > 0)] = (90, 150, 210)
    Image.fromarray(np.clip(kl, 0, 255).astype(np.uint8).transpose(1, 0, 2)).save(pad)


if __name__ == "__main__":
    import time
    t = time.time()
    P = land()
    print("%.0f s" % (time.time() - t), P.top.min(), P.top.max(), "pot", P.poty, "E", P.ey)
    klimcheck(P)
    plaatje(P, sys.argv[1] if len(sys.argv) > 1 else "plan9.png")
