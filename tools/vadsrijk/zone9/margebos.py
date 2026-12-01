"""Roodguhpje's forest in the left margin of the book (VERHAAL9 5.6): a winding path from the middle-left ascent (z -1250) to the yard of
06 (joins z9_06_ingang, 5705,-1183), real and paper firs, ferns, mushrooms, six crumb spots and three kaasmeesjes; north of the ascent a
short side trail to a clearing. Nothing on or within 2 blocks of a letter, nothing higher than 14, stops at z -1150.

  h, water, rots = terrein(X, Z, h, water, x, y, z)      leaves the land as it is (the path adapts itself in bouw)
  bouw(W, x, y, z, hoogte=None, letters=None)            world coordinates are fixed; x, y, z only shift the whole (MIDDEN = no shift)
       call it AFTER the land, the letters and sprookje_06: it reads the ground in the window (halves included)
       letters(x, z) -> bool or a set of (x, z): extra letter columns besides the vr_z9_inktletter blocks found in the window
  python margebos.py [foto [names]] [klad]               (proof on the book's own heights: env BOEKH = boek_h.npz)
"""
import math
import sys

import numpy as np

import legger_hulp as H
from legger_hulp import A, F, Mix, hash3, vnoise, trap, plaat, stam, lantaarn, PI, BLAD

MIDDEN = (5663, 87, -1220)
DOOS = (-7, -70, 45, 70)                                # local x1, z1, x2, z2 (world 5656..5708, -1290..-1150)
X1, X2, Z1, Z2 = 5656, 5676, -1290, -1150               # where trees may stand (up to x 5676 only where no letter is near)
KRING = [(5708, -1212, 30, "06"), (5711, -1313, 31, "07"), (5702, -1086, 36, "02")]
PAD = [(5657.5, -1250.5), (5661.5, -1246), (5664.5, -1239), (5660.5, -1231.5), (5660, -1225), (5664.5, -1218), (5663, -1211), (5659.5, -1205),
       (5662, -1198.5), (5667, -1194), (5668.5, -1188.5), (5674, -1183.5), (5682, -1182.8), (5691, -1184.2), (5698, -1185.5), (5704.5, -1185.2)]
ZIJ = [(5661.5, -1247), (5663, -1254), (5660, -1261), (5664, -1268), (5662.5, -1275)]
PLEK = (5663, -1278)                                    # the clearing at the end of the side trail
PADM = Mix(("packed_mud", 4), ("mud_bricks", 2), ("coarse_dirt", 2), ("gravel", 1), seed=10)     # the path of sprookje_06
ankers, beweging = {}, []
WIT = "white_concrete"


def terrein(X, Z, h, water, x=MIDDEN[0], y=MIDDEN[1], z=MIDDEN[2]):
    h = np.array(h, float)
    return h, np.array(water, bool), np.zeros(h.shape, bool)


# ------------------------------------------------------------------------------------------------ where
class Plan:
    def __init__(self, W, letters):
        self.W = W
        self.o = W.o
        idx = [i for i, s in enumerate(W.pal) if "inktletter" in s]
        m = np.isin(W.v, idx).any(1) if idx else np.zeros((W.s[0], W.s[2]), bool)
        if letters is not None:
            for i in range(W.s[0]):
                for k in range(W.s[2]):
                    p = (i + W.o[0], k + W.o[2])
                    if (letters(*p) if callable(letters) else p in letters):
                        m[i, k] = True
        from scipy.ndimage import distance_transform_cdt
        self.dl = distance_transform_cdt(~m, metric="chessboard") if m.any() else np.full(m.shape, 99)
        self.letters = int(m.sum())
        self.pad = {}                                       # path cells -> stand height (filled by bouw)

    def dletter(self, x, z):
        i, k = math.floor(x) - self.o[0], math.floor(z) - self.o[2]
        return int(self.dl[i, k]) if 0 <= i < self.dl.shape[0] and 0 <= k < self.dl.shape[1] else 99

    def mag(self, x, z):
        """May a block stand in this column?"""
        return self.dletter(x, z) > 2 and X1 <= x <= 5710 and Z1 <= z <= Z2 - 1

    def vrij(self, x, z, r=0.0):
        """Forest ground: in the strip, off the letters and outside the circles."""
        if not (X1 <= x - r and x + r <= X2 and Z1 <= z - r and z + r <= Z2 - 1):
            return False
        if any(math.hypot(x + .5 - a, z + .5 - c) < R + 1.5 + r for (a, c, R, _) in KRING):
            return False
        return self.dletter(x, z) > 2 + r


# ------------------------------------------------------------------------------------------------ trees
def blad(W, P, x, y, z, s):
    if P.mag(x, z) and W.leeg(x, y, z):
        W.zet(x, y, z, s)


def spar(W, P, x, y, z, h, r, seed=0):
    """Real fir: trunk and tiers of needles, h high in total, narrow enough to keep the path open (needles from 3 up)."""
    n = h - 3
    for k in range(n):
        t = k / max(1, n - 1)
        rr = r * (1 - t) * (1.0 if k % 2 == 0 else .62) + .45
        R = int(rr) + 1
        for dx in range(-R, R + 1):
            for dz in range(-R, R + 1):
                q = math.hypot(dx, dz)
                if q <= rr and (dx or dz or k >= n - 2) and not (q > rr - .5 and hash3(x + dx, y + k, z + dz, seed) < .18):
                    blad(W, P, x + dx, y + 3 + k, z + dz, BLAD("spruce"))
    W.vul(x, y, z, x, y + h - 3, z, stam("spruce_log"))


def loof(W, P, x, y, z, h, r, soort, seed=0):
    """Small round tree (birch or oak)."""
    for dx in range(-3, 4):
        for dy in range(-3, 4):
            for dz in range(-3, 4):
                d = (dx / r) ** 2 + (dy / (r * .85)) ** 2 + (dz / r) ** 2
                if d * (1 + .5 * (hash3(x + dx, y + dy, z + dz, seed) - .5)) <= 1 and (dx or dz or dy > 0):
                    blad(W, P, x + dx, y + h - 1 + dy, z + dz, BLAD(soort))
    W.vul(x, y, z, x, y + h - 1, z, stam(soort + "_log"))


def papierspar(W, P, x, y, z, h, seed=0, as_="z"):
    """Paper fir: one cut-out sheet along as_ with a white cut edge on a wooden stem, a little cardboard prop behind it."""
    kl = ("green_concrete", "lime_concrete", "guhs:pastelbaksteen_pistache", "green_terracotta")[seed % 4]
    tiers = ((0, 1, 2), (1, 2, 3), (2, 3)) if h >= 10 else ((0, 1), (1, 2), (1, 2, 3)) if h >= 9 else ((0, 1, 2), (1, 2, 3))
    rij = [q for t in tiers for q in t][::-1]               # half widths, bottom first
    y0 = y + h - len(rij) - 1
    vol = {(d, j) for j, q in enumerate(rij) for d in range(-q, q + 1)}
    rand = {(d + e, j + f) for (d, j) in vol for (e, f) in ((1, 0), (-1, 0), (0, 1))} - vol
    for (d, j) in vol | rand:
        a, c = (x, z + d) if as_ == "z" else (x + d, z)
        blad(W, P, a, y0 + j, c, kl if (d, j) in vol else WIT)
    for k in range(0, y0 - y):
        W.zet(x, y + k, z, "spruce_planks")
    for k in range(2):                                      # prop
        a, c = (x + 1, z) if as_ == "z" else (x, z + 1)
        if P.mag(a, c) and (a, c) not in P.pad:
            W.zet(a, y + k, c, WIT, keep=True)


def paddenstoel(W, P, x, y, z, rood=True):
    al = "[down=true,east=true,north=true,south=true,up=true,west=true]"
    W.vul(x, y, z, x, y + 2, z, "mushroom_stem" + al)
    for dx in range(-1, 2):
        for dz in range(-1, 2):
            blad(W, P, x + dx, y + 3, z + dz, ("red" if rood else "brown") + "_mushroom_block" + al)
    if rood:
        blad(W, P, x, y + 4, z, "red_mushroom_block" + al)


def taart(W, P, x, y, z, s):
    """Cake crumb as scenery beside the path: s 1 (small) .. 4 (a whole slice)."""
    if not P.mag(x, z):
        return
    if s == 1:
        W.zet(x, y, z, plaat("guhs:pleister_roze_plaat"))
    elif s == 2:
        W.zet(x, y, z, "cake[bites=3]")
    elif s == 3:
        W.zet(x, y, z, "guhs:pleister_boter")
        W.zet(x, y + 1, z, plaat("guhs:pleister_roze_plaat"))
    else:
        for (dx, dz) in ((0, 0), (1, 0), (0, 1)):
            if P.mag(x + dx, z + dz) and W.leeg(x + dx, y, z + dz):
                W.zet(x + dx, y, z + dz, "guhs:pleister_boter")
                W.zet(x + dx, y + 1, z + dz, plaat("guhs:pleister_roze_plaat"))
        W.zet(x, y + 1, z, "guhs:pleister_roze")
        W.zet(x, y + 2, z, "red_candle[candles=1,lit=false,waterlogged=false]")


# ------------------------------------------------------------------------------------------------ build
_G = {}                                                     # ground cache: the land under the trees (filled before the first tree)


def op(W, x, z):
    """Stand cell (y) of a column, or None (half blocks: the cell of the slab)."""
    if (x, z) in _G:
        return _G[(x, z)]
    g = H.grond(W, x, z)
    return None if g is None else (math.floor(g[0]), g[1], g[0] % 1 > .25)


def vast(W, x, z, opp=None):
    """Make the column a full block (no slab) and return the first free y."""
    q = op(W, x, z)
    if q is None:
        return None
    y, s, half = q
    if half:                                                # a slab becomes the full block of the same ground, one up
        W.zet(x, y, z, opp or "guhs:vr_z9_papiergras" + ("[kleur=%s]" % s.split("kleur=")[1].split(",")[0].rstrip("]") if "kleur=" in s else "[kleur=creme]"))
        if (x, z) in _G:
            _G[(x, z)] = (y + 1, H.papiergras("creme") if opp is None else opp, False)
        return y + 1
    if opp:
        W.zet(x, y - 1, z, opp)
    return y


def bouw(W, x=MIDDEN[0], y=MIDDEN[1], z=MIDDEN[2], hoogte=None, letters=None):
    V = W.verschoven(x - MIDDEN[0], y - MIDDEN[1], z - MIDDEN[2])
    P = Plan(V, letters)
    _G.clear()
    voor = set(W.ankers)
    # ---- paths (before the trees, so the ground is read clean)
    hoog = [None, None]
    cel, L, h = H.weg(V, PAD, 3.2, PADM, plaatje, "dirt", 4, P.mag, h0=hoog[0])
    cz, Lz, hz = H.weg(V, ZIJ, 2.6, PADM, plaatje, "dirt", 2, lambda a, c: P.mag(a, c) and (a, c) not in cel)
    yp = math.floor(hz[-1] + .25)
    plek(V, P, cel, yp)
    for (a, c) in cz:                                       # the clearing has flattened the end of the side trail
        if math.hypot(a + .5 - PLEK[0], c + .5 - PLEK[1]) < 4.6:
            cz[(a, c)] = float(yp)
    P.pad = {**cz, **cel}
    # ---- forest floor
    for a in range(X1, X2 + 1):
        for c in range(Z1, Z2):
            if not P.vrij(a, c) or (a, c) in cel or (a, c) in cz:
                continue
            q = op(V, a, c)
            if q is None or q[2] or "papiergras" not in q[1] and "grass_block" not in q[1]:
                continue
            n = vnoise(np.array(a + .5), np.array(c + .5), 8, 21)
            if n > .10:
                V.zet(a, q[0] - 1, c, Mix(("podzol[snowy=false]", 4), ("moss_block", 3), ("coarse_dirt", 1), seed=4, vlek=3))
    # ---- spots and crumbs: growing towards the house
    lijn = [(q[0], q[1], hh) for q, hh in zip(L, h)]
    n = len(lijn)
    houd = []
    for k, t in enumerate((.10, .25, .41, .57, .74, .92)):
        (a, c, hh) = lijn[int(t * (n - 1))]
        (a2, c2, _) = lijn[min(n - 1, int(t * (n - 1)) + 3)]
        dx, dz = a2 - a, c2 - c
        l_ = math.hypot(dx, dz) or 1
        V.anker("z9_06_kruimel_%d" % (k + 1), math.floor(a), staan(V, a, c), math.floor(c), 0, "crumb %d of 6 (z9_kruimel), size %d" % (k + 1, 1 + k // 2))
        houd.append((a, c))
        s = 1 if k % 2 else -1
        b, d = math.floor(a - dz / l_ * 2.7 * s), math.floor(c + dx / l_ * 2.7 * s)
        if P.mag(b, d) and (b, d) not in cel and not any(math.hypot(b + .5 - q, d + .5 - w) < R + .5 for (q, w, R, _) in KRING):
            yy = vast(V, b, d)
            if yy is not None:
                taart(V, P, b, yy, d, (1, 1, 2, 3, 3, 4)[k])
                houd.append((b, d))
    for k, t in enumerate((.18, .49, .83)):                 # the three fat birds, beside the path
        (a, c, hh) = lijn[int(t * (n - 1))]
        (a2, c2, _) = lijn[min(n - 1, int(t * (n - 1)) + 3)]
        dx, dz = a2 - a, c2 - c
        l_ = math.hypot(dx, dz) or 1
        best = None
        for s in (1, -1):
            b, d = math.floor(a - dz / l_ * 1.0 * s), math.floor(c + dx / l_ * 1.0 * s)
            if (b, d) in cel:
                best = (b, d)
        b, d = best or (math.floor(a), math.floor(c))
        V.anker("z9_06_kaasmeesje_%d" % (k + 1), b, staan(V, b, d), d, 0, "kaasmeesje %d (fat bird that eats the crumbs)" % (k + 1))
        houd.append((b, d))
    V.anker("z9_06_bospad", math.floor(PAD[0][0]) + 1, staan(V, PAD[0][0] + 1, PAD[0][1]), math.floor(PAD[0][1]), 270, "start of the forest path (top of the middle-left ascent)")
    V.anker("z9_06_bospad_eind", 5700, staan(V, 5700, -1185), -1185, 270, "end of the forest path: here the yard of 06 begins")
    (a, c) = naast(cel, 5663, -1218)
    V.anker("z9_kantlijnbos", a, staan(V, a, c), c, 0, "the forest (middle of the path)")
    for a in range(X1 - 1, X2 + 3):
        for c in range(Z1 - 1, Z2 + 1):
            _G[(a, c)] = op(V, a, c)
    # ---- trees, biggest first, on a jittered grid
    rng = np.random.RandomState(606)
    pl = []
    for a in range(X1 + 1, X2 - 1, 4):
        for c in range(Z1 + 2, Z2 - 3, 4):
            pl.append((a + rng.randint(0, 3), c + rng.randint(0, 3), rng.rand(), rng.rand()))
    rng.shuffle(pl)
    staat = []
    tel = {}
    for (a, c, q, w) in pl:
        a, c = int(a), int(c)
        paf = min(math.hypot(a + .5 - s[0], c + .5 - s[1]) for s in lijn[::3] + [(p[0], p[1], 0) for p in Lz[::3]])
        if paf < 2.6 or math.hypot(a - PLEK[0], c - PLEK[1]) < 5.5 or not P.vrij(a, c, 1):
            continue
        if any(math.hypot(a - b, c - d) < (3.4 if min(q, w2) < .8 else 2.8) for (b, d, w2, _) in staat) or any(math.hypot(a + .5 - b, c + .5 - d) < 2.2 for (b, d) in houd):
            continue
        if a <= X1 + 2 and abs(c + 1250) < 8:               # the ascent stays open
            continue
        rim = a - X1 < 2
        yy = vast(V, a, c)
        if yy is None:
            continue
        s = "papier" if q < .32 else "spar" if q < .78 else "berk" if q < .90 else "paddenstoel"
        if rim and s != "papier":
            s = "papier" if w < .5 else "spar"
        if s == "papier" and any(t == "papier" and abs(a - b) < 4 and abs(c - d) < 8 for (b, d, _, t) in staat):
            s = "spar"                                      # (two sheets never stick into each other)
        tel[s] = tel.get(s, 0) + 1
        grens = 13 if yy <= 92 else 11
        if s == "papier":
            papierspar(V, P, a, yy, c, min(grens, 8 + int(w * 5)), int(w * 97))
        elif s == "spar":
            V.zet(a, yy - 1, c, "podzol[snowy=false]")
            spar(V, P, a, yy, c, min(grens, 7 + int(w * 6.5)), 2.0 + .9 * w, int(w * 97))
        elif s == "berk":
            V.zet(a, yy - 1, c, "podzol[snowy=false]")
            loof(V, P, a, yy, c, 5 + int(w * 2), 2.3, "birch" if w < .6 else "oak", int(w * 97))
        else:
            paddenstoel(V, P, a, yy, c, w < .65)
        staat.append((a, c, q, s))
    # ---- free air above the paths: nothing hangs lower than 3 over them
    for (a0, c0), hh in P.pad.items():
        for (da, dc) in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
            a, c = a0 + da, c0 + dc
            if (da or dc) and (a, c) in P.pad:
                continue
            for k in range(0 if not (da or dc) else 2, 5):
                yy = math.floor(hh) + k
                if any(q in V.get(a, yy, c) for q in ("leaves", "concrete", "pistache", "green_terracotta", "mushroom_block")):
                    V.zet(a, yy, c, None)
    # ---- undergrowth
    for a in range(X1, X2 + 1):
        for c in range(Z1, Z2):
            if not P.vrij(a, c) or (a, c) in cel or (a, c) in cz or any(math.hypot(a + .5 - b, c + .5 - d) < 1.6 for (b, d) in houd):
                continue
            q = op(V, a, c)
            if q is None or q[2] or not V.leeg(a, q[0], c) or not any(k in q[1] for k in ("papiergras", "grass_block", "podzol", "moss_block")):
                continue
            r = float(hash3(a, 3, c, 41))
            if r < .34:
                g = "papiergras" in q[1]
                s = (H.spriet(q[1].split("kleur=")[1].rstrip("]")) if g and r < .16 else "fern" if r < .20 else "short_grass" if r < .24 else "brown_mushroom" if r < .262 and not g
                     else "red_mushroom" if r < .28 and not g else ("poppy", "lily_of_the_valley", "azure_bluet", "oxeye_daisy")[int(r * 997) % 4] if r < .31 else "sweet_berry_bush[age=1]" if r < .318 else "fern")
                if "mushroom" in s and q[1].split(":")[1].split("[")[0] not in ("podzol",):
                    s = "fern"
                V.zet(a, q[0], c, s)
    # ---- firefly lamps on sticks beside the path
    for t in (.06, .33, .62, .88):
        (a, c, hh) = lijn[int(t * (n - 1))]
        (a2, c2, _) = lijn[min(n - 1, int(t * (n - 1)) + 3)]
        dx, dz = a2 - a, c2 - c
        l_ = math.hypot(dx, dz) or 1
        for s in (1, -1):
            b, d = math.floor(a - dz / l_ * 2.5 * s), math.floor(c + dx / l_ * 2.5 * s)
            if P.mag(b, d) and (b, d) not in cel and (b, d) not in cz and not any(math.hypot(b + .5 - q, d + .5 - w) < 1.2 for (q, w) in houd) and \
                    not any(math.hypot(b + .5 - q, d + .5 - w) < R - .5 for (q, w, R, _) in KRING):
                q = op(V, b, d)
                if q is None:
                    continue
                yy = vast(V, b, d)
                for k in range(3):
                    V.zet(b, yy + k, d, None)
                V.zet(b, yy, d, "spruce_fence")
                V.zet(b, yy + 1, d, "spruce_fence")
                V.zet(b, yy + 2, d, lantaarn())
                break
    nb = len(W.beweging)
    (a, c, hh) = lijn[n // 2]
    V.beweeg("vogels", math.floor(a), staan(V, a, c), math.floor(c), noot="three fat kaasmeesjes hop along the path (z9_06_kaasmeesje_1..3)")
    ankers.clear()
    ankers.update({k: dict(a_, p=tuple(a_["p"][i] - (x, y, z)[i] for i in range(3))) for k, a_ in W.ankers.items() if k not in voor})
    beweging[:] = W.beweging[nb:]
    bouw.verslag = dict(letters=P.letters, bomen=tel, padcellen=len(cel), lengte=round(float(np.linalg.norm(np.diff(L, axis=0), axis=1).sum())), cel=cel, cz=cz)
    return W


def naast(cel, x, z):
    return min(cel, key=lambda p: (p[0] - x) ** 2 + (p[1] - z) ** 2)


def staan(W, a, c):
    q = op(W, math.floor(a), math.floor(c))
    return q[0] if q else MIDDEN[1]


def plaatje(x, z):
    """Slab of the path: mud brick, now and then dirt-like spruce."""
    return plaat("mud_brick") if hash3(x, 1, z, 7) < .8 else plaat("spruce")


def plek(W, P, cel, y):
    """The clearing: stump seats round a cake crumb that has been nibbled for a year, and a lantern."""
    px, pz = PLEK
    for a in range(px - 5, px + 6):
        for c in range(pz - 5, pz + 6):
            d = math.hypot(a + .5 - px, c + .5 - pz)
            if d < 4.6 and P.mag(a, c) and a >= X1 + 1 and (a, c) not in cel:
                H.effen(W, a, c, y, Mix(("podzol[snowy=false]", 3), ("moss_block", 2), ("coarse_dirt", 2), seed=9, vlek=3), plaat("mud_brick"), vrij=3)
            elif d < 7.5 and P.mag(a, c) and a >= X1 + 1:       # ease to the land
                g = H.grond(W, a, c)
                if g is None:
                    continue
                r = math.ceil(d - 4.6)
                nw = round(min(max(g[0], y - .5 * r), y + .5 * r) * 2) / 2
                if abs(nw - g[0]) > .4:
                    top = g[1] if not H.halfblok(g[1]) else H.papiergras("creme")
                    p = H.halve(top)
                    H.effen(W, a, c, nw if p else math.floor(nw + .5), top, p, vrij=2)
    for (dx, dz, f) in ((-3, 0, "west"), (3, -1, "east"), (0, -3, "north"), (-2, -2, None)):
        a, c = px + dx, pz + dz
        if f:
            W.zet(a, y, c, plaat("spruce"))
        else:
            W.zet(a, y, c, stam("stripped_spruce_log"))
            W.zet(a, y + 1, c, lantaarn())
    for (dx, dz) in ((0, 0), (1, 0)):
        W.zet(px + dx, y, pz + dz - 1, "guhs:pleister_boter")
    W.zet(px, y + 1, pz - 1, plaat("guhs:pleister_roze_plaat"))
    W.bord(px + 2, y, pz - 3, ["Hier lag", "een taart.", "Het was een", "goede taart."], "spruce", rot=15)
    W.anker("z9_06_open_plek", px, y, pz + 1, 180, "clearing at the end of the side trail (kaasmeesjes like to sit here)")


# ------------------------------------------------------------------------------------------------ proof
def proef():
    """The book's own heights in halves, letters as vr_z9_inktletter, the circle of 06 flat with the first stretch of its path."""
    import os
    d = np.load(os.environ["BOEKH"])
    a0, b0 = int(d["x0"]), int(d["z0"])
    wx1, wz1, wx2, wz2 = 5640, -1310, 5745, -1135
    sl = (slice(wx1 - a0, wx2 - a0), slice(wz1 - b0, wz2 - b0))
    h, L, tint = d["h"][sl], d["letter"][sl], d["tint"][sl]
    hh = np.round(h * 2) / 2
    W = A.Venster(wx1, wz1, wx2, wz2, 60, 125)
    vol = np.floor(hh).astype(int)
    half = hh - vol > .25
    kl = {"roze": "roze", "geel": "geel", "blauw": "blauw", "lila": "lila", "mint": "mint", "perzik": "perzik", "creme2": "creme2"}
    TN = ["creme", "creme2", "weide", "groen", "roze", "geel", "blauw", "lila", "mint", "perzik"]
    opp = np.array([W.id(H.papiergras(kl.get(n, "creme"))) for n in TN], np.uint16)[tint]
    letter = W.id("guhs:vr_z9_inktletter[licht=false]")
    opp[L] = letter
    W.vul_kolommen(vol, opp_ids=opp, onder_ids=np.full(vol.shape, W.id(H.papier("y")), np.uint16))
    for i, k in np.argwhere(half):
        n = TN[tint[i, k]]
        s = "guhs:vr_z9_inktletter_plaat[licht=false,type=bottom,waterlogged=false]" if L[i, k] else H.papiergras_p(kl.get(n, "creme"))
        W.zet(wx1 + i, vol[i, k], wz1 + k, s)
    return W, L, (wx1, wz1)


FOTO = {
    "begin": dict(pos=(5656.6, 90.2, -1254.5), kijk=(5662, 88.5, -1238), fov=74),
    "midden": dict(pos=(5662.5, 91.5, -1222), kijk=(5662, 89.5, -1204), fov=76),
    "eind": dict(pos=(5671, 93.6, -1184.2), kijk=(5700, 95.2, -1186), fov=70),
    "plek": dict(pos=(5663.5, 91.5, -1268), kijk=(5663, 88, -1282), fov=76),
    "boven": dict(pos=(5628, 138, -1180), kijk=(5674, 88, -1226), fov=62),
    "bladzijde": dict(pos=(5718, 104, -1172), kijk=(5660, 92, -1216), fov=66),
}

if __name__ == "__main__":
    H.laag()
    W, L, (wx, wz) = proef()
    v0 = W.v.copy()
    W.spoor()
    bouw(W)
    ver = bouw.verslag
    r = np.argwhere(W._raak[0])
    print("geraakt x %d..%d  y %d..%d  z %d..%d" % tuple(int(q) for i in range(3) for q in (r[:, i].min() + W.o[i], r[:, i].max() + W.o[i])))
    print({k: ver[k] for k in ("letters", "bomen", "padcellen", "lengte")})
    from scipy.ndimage import distance_transform_cdt
    rk = W._raak[0].any(1)
    print("geraakte kolommen op of binnen 2 van een letter:", int((rk & (distance_transform_cdt(~L, metric="chessboard") <= 2)).sum()))
    g = np.array([[(H.grond(W, wx + i, wz + k) or (0,))[0] for k in range(W.s[2])] for i in range(W.s[0])])
    tp = np.array([[W.top(wx + i, wz + k) + 1 for k in range(W.s[2])] for i in range(W.s[0])])
    q = rk
    print("hoogste boven de grond:", float((tp - g)[q].max()), " hoogste y:", int(tp[q].max()))
    H.blokcheck(W)
    R = H.keur(W, (5659, math.floor(H.grond(W, 5659, -1250)[0]), -1250))
    cel = set(ver["cel"]) | set(ver["cz"])
    sp = [s for s in R["sprong"] if (s[0][0], s[0][2]) in cel and (s[1][0], s[1][2]) in cel]
    print("sprongen op het pad zelf:", len(sp), sp[:6])
    nodes = R["lopen"]
    comp = nodes.lab[nodes.node((5659, math.floor(H.grond(W, 5659, -1250)[0]), -1250))]
    alle = {**ver["cz"], **ver["cel"]}
    mis = [(a, c) for (a, c), hh in alle.items() if nodes.node((a, math.floor(hh), c), 0) < 0 or nodes.lab[nodes.node((a, math.floor(hh), c), 0)] != comp]
    print("padcellen niet bereikt:", len(mis), mis[:8])
    if "foto" in sys.argv:
        wil = [k for k in FOTO if k in sys.argv] or list(FOTO)
        H.foto(W, [dict(FOTO[k], naam="z9_margebos_" + k) for k in wil], klad="klad" in sys.argv)
