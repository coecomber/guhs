"""Zone 10 De Holle Berg: the shape (pure numpy) of the massif, the seven halls, galleries, openings and the secret ways.

Taken from the approved renders (renders-holleberg/_bron: layout.py, berg.py variant A "De Zaagrug", hallen.py); the numbers of
RENDERS_HOLLEBERG.md are the anchors. Changes against the renders (land slice, see NOTITIES_Z10_LAND.md):
- every column with a hall or gallery under it has at least 32 blocks of rock above the ceiling (the render guaranteed 24);
- gallery floors meet the hall floor they open on (no 2-block step at a hall mouth): 1-2 76 -> 62, 2-3 62 -> shelf 82,
  3-5 terrace 58 -> 70; every floor is in half blocks (bottom slabs), slope <= 0.5;
- Dieptal: terraces 34, 46, 58, 70, 82, 94 (cap 94) plus rough half-step ramps 82 -> 70 -> 58 for the route;
- De Kristalkathedraal: chasm floor y 6 with still lava y 6..11, a rock pillar (Bergeshart) to y 70 in the middle;
- De Grote Pers: floor 78 only (the lava moat 26-29 is for the hall-6 slice);
- the secret stair Schacht 13 (58) -> wall of hall 4 (31) -> down onto the side floor (20) toward the heel spot;
- De Lichtschacht from terrace 94 to De Platte Top (y 262, with a thumbprint);
- the river: an inflow tunnel from the west foot into the west wall of De Glimgrot (rooster), the Smokkelgeul from the lake's east
  side to De Uitmond (rooster at both ends, 20 blocks flooded to the ceiling), the north branch ends in a sealed cave mouth.
"""
import math

import numpy as np
from scipy.ndimage import gaussian_filter, maximum_filter, distance_transform_edt as edt

from ruis10 import ruis, vnoise as vn, sm

NAN = np.nan

# ------------------------------------------------------------------ the mountain (layout.py)
AS_Z = (5590, -2170)
AS_N = (4860, -3600)
HALF = 420
TOP = 318
_dx, _dz = AS_N[0] - AS_Z[0], AS_N[1] - AS_Z[1]
LAS = (_dx * _dx + _dz * _dz) ** .5
U = (_dx / LAS, _dz / LAS)
N = (-U[1], U[0])


def st2w(s, t):
    return AS_Z[0] + s * U[0] + t * N[0], AS_Z[1] + s * U[1] + t * N[1]


def richting(r):
    c, q = math.cos(math.radians(r)), math.sin(math.radians(r))
    dx, dz = c * U[0] + q * N[0], c * U[1] + q * N[1]
    return math.degrees(math.atan2(-dz, dx))


def kopv(kop):
    r = math.radians(kop)
    return math.cos(r), -math.sin(r)


class Frame:
    """local (a, b) <-> world (x, z); a along kop, b to the left."""

    def __init__(self, x, z, kop):
        self.x, self.z, self.kop = float(x), float(z), kop
        self.ux, self.uz = kopv(kop)
        self.vx, self.vz = kopv(kop + 90)

    def w(self, a, b):
        return self.x + a * self.ux + b * self.vx, self.z + a * self.uz + b * self.vz

    def l(self, x, z):
        dx, dz = x - self.x, z - self.z
        return dx * self.ux + dz * self.uz, dx * self.vx + dz * self.vz


_H = [
    ("onderdak", "Onderdak", 335, -215, 50, 170, 120, 76, 152),
    ("glimgrot", "De Glimgrot", 580, -95, 15, 290, 210, 52, 176),
    ("dieptal", "Dieptal", 880, -50, 5, 240, 140, 34, 186),
    ("vergeten", "Het Vergeten Rijk", 930, -280, -5, 360, 210, 14, 204),
    ("kathedraal", "De Kristalkathedraal", 1205, 55, 90, 420, 300, 70, 250),
    ("pers", "De Grote Pers", 960, 255, 195, 260, 180, 78, 196),
    ("poort", "De Grenspoort", 715, 330, 135, 160, 110, 90, 172),
]
HALLEN = []
for k, n, s_, t_, r_, L_, B_, v_, p_ in _H:
    x_, z_ = st2w(s_, t_)
    HALLEN.append(dict(k=k, n=n, s=s_, t=t_, x=round(x_), z=round(z_), kop=round(richting(r_), 1), L=L_, B=B_, vloer=v_, plafond=p_))
H = {h["k"]: h for h in HALLEN}
_i = st2w(282, -318)
INGANG = dict(x=round(_i[0]), z=round(_i[1]), y=76, kop=round(richting(50), 1), breed=28, hoog=34)
_u = st2w(645, 400)
UITGANG = dict(x=round(_u[0]), z=round(_u[1]), y=90, kop=round(richting(-45), 1), breed=48, hoog=64)
GALERIJ = [("onderdak", "glimgrot", 26, 22), ("glimgrot", "dieptal", 24, 22), ("dieptal", "kathedraal", 26, 24),
           ("kathedraal", "pers", 28, 26), ("pers", "poort", 30, 28)]
# floor heights at the two ends (stand height): the hall floor at the mouth (see module doc)
GAL_Y = {("onderdak", "glimgrot"): (76, 62), ("glimgrot", "dieptal"): (62, 82), ("dieptal", "kathedraal"): (58, 70),
         ("kathedraal", "pers"): (70, 78), ("pers", "poort"): (78, 90)}


def frame(k):
    h = H[k]
    return Frame(h["x"], h["z"], h["kop"])


FR = {h["k"]: frame(h["k"]) for h in HALLEN}
_fd, _fv = FR["dieptal"], FR["vergeten"]
_g = _fd.w(30, 46.5)
GEHEIM = dict(x=round(_g[0]), z=round(_g[1]), y=58)
_w = _fv.w(-21.5, -92)
TRAPMUUR = dict(x=round(_w[0]), z=round(_w[1]), y=31)
_v = _fv.w(-21.5, -43)
VOET = dict(x=round(_v[0]), z=round(_v[1]), y=29)
DE_UITMOND = (5728, -2668)
KAARSKELDER = (5752, -2706)


def ridge_s_t(x, z):
    X, Z = np.asarray(x, float) - AS_Z[0], np.asarray(z, float) - AS_Z[1]
    return X * U[0] + Z * U[1], X * N[0] + Z * N[1]


def breedte(s):
    q = np.clip(s / LAS, 0, 1)
    return HALF * (np.sin(np.pi * q) ** .55) * (1 + .12 * np.sin(q * 9.0 + 1.3)) + 20


def ellips(h, X, Z, marge):
    a, b = FR[h["k"]].l(X, Z)
    return (a / (h["L"] / 2 + marge)) ** 2 + (b / (h["B"] / 2 + marge)) ** 2 <= 1


def massief(X, Z):
    s, t = ridge_s_t(X, Z)
    m = (np.abs(t) < breedte(s)) & (s > 0) & (s < LAS)
    for h in HALLEN:
        m |= ellips(h, X, Z, 95)
    return gaussian_filter(m.astype(float), 40) > .45


def poortplein(X, Z, g, rad):
    F = Frame(g["x"], g["z"], g["kop"])
    a, b = F.l(X, Z)
    d = np.hypot(np.minimum(a, 0) * .8, b)
    return (a < 6) & (d < rad), a, b


# ------------------------------------------------------------------ hall shapes (hallen.py), arrays a, b in the hall frame
def rho(h, a, b, wob=.05, seed=1):
    ang = np.arctan2(b, a)
    w = 1 + wob * (np.sin(ang * 3 + seed) * .6 + np.sin(ang * 7 + seed * 2.3) * .4)
    return np.sqrt((a / (h["L"] / 2)) ** 2 + (b / (h["B"] / 2)) ** 2) / w


def koepel(h, a, b, r, macht=2.2, p=.45, ruw=6.0, seed=3, spits=0.0):
    hh = h["plafond"] - h["vloer"]
    c = h["vloer"] + hh * np.clip(1 - r ** macht, 0, 1) ** p
    if spits:
        c = c + spits * hh * np.clip(1 - np.abs(b) / (h["B"] / 2), 0, 1) ** 3 * np.clip(1 - r, 0, 1)
    c = c - ruw * (vn(a * 1.0, b * 1.0, 14, seed) * .5 + .5) - ruw * .6 * (vn(a, b, 5, seed + 1) * .5 + .5)
    return np.minimum(c, h["plafond"])


def v_onderdak(h, a, b):
    r = rho(h, a, b, .05, 1)
    vl = 76 + np.minimum(np.floor(np.clip(np.abs(b) / (h["B"] / 2) - .46, 0, 1) * 34 / 4) * 4, 24)   # side terraces 80..100 (render: to 100)
    c = koepel(h, a, b, r, 2.0, .5, 5, 31)
    return r, vl, c


def v_glimgrot(h, a, b):
    r = rho(h, a, b, .07, 2)
    meer = 46 + 16 * sm(.35, .80, r + .08 * vn(a, b, 40, 3))
    oever = np.where(b > h["B"] / 2 * .28, np.maximum(meer, 64 - 6 * sm(.3, .6, r)), meer)
    # three islands (land slice): the bat island in the middle (to 62), a reed islet (59), a rock point (70)
    for (ia, ib, ir, iy) in ((10, -20, 17, 62), (-60, -35, 7, 59), (70, -45, 5, 70)):
        d = np.hypot(a - ia, b - ib) / (ir + 2.5 * vn(a, b, 7, 44))
        oever = np.where(d < 1, np.maximum(oever, iy - (iy - 50) * sm(.55, 1.0, d)), oever)
    vl = np.round(oever)
    c = koepel(h, a, b, r, 1.8, .55, 9, 32)
    return r, vl, c


def v_dieptal(h, a, b):
    r = rho(h, a, b, .04, 3)
    trap = np.minimum(np.floor(np.clip(np.abs(b) - 16, 0, 999) / 10), 5)
    vl = 34 + 12 * trap
    vl = np.where(a < -96, 82.0, np.where(a > 90, 58.0, vl))      # landing shelves at the gallery mouths (land slice)
    vl = np.minimum(np.floor(vl), 94)
    c = koepel(h, a, b, r, 2.6, .40, 8, 33)
    c = np.maximum(c, vl + 14)
    return r, vl, c


def v_vergeten(h, a, b):
    r = rho(h, a, b, .03, 4)
    ab = np.abs(b)
    vl = np.where(ab < 26, 14, np.where(ab < h["B"] / 2 * .78, 20, 20 + 40 * sm(.78, 1.0, ab / (h["B"] / 2))))
    c = koepel(h, a, b, r, 3.2, .30, 6, 34)
    return r, np.floor(vl), c


KLOOF_R = .58


def v_kathedraal(h, a, b):
    r = rho(h, a, b, .05, 5)
    kloof = r + .10 * vn(a, b, 60, 9)
    vl = np.where(kloof < KLOOF_R, 6.0, 70.0)
    vl = np.where((kloof >= KLOOF_R) & (kloof < .64), np.floor(70 - 64 * sm(.64, KLOOF_R, kloof)), vl)
    # the pillar of the Bergeshart in the middle (top = rim height); radius ~16 with a rough edge
    pr = np.hypot(a, b) / (16 + 3 * vn(a, b, 9, 77))
    vl = np.where(pr < 1, 70.0, vl)
    c = koepel(h, a, b, r, 1.7, .62, 10, 35, spits=.12)
    return r, vl, c


def v_pers(h, a, b):
    r = rho(h, a, b, .03, 6)
    vl = np.full(np.shape(a), 78.0)
    c = koepel(h, a, b, r, 3.0, .35, 5, 36)
    return r, vl, c


def v_poort(h, a, b):
    r = rho(h, a, b, .03, 7)
    vl = np.full(np.shape(a), 90.0)
    c = koepel(h, a, b, r, 3.0, .35, 4, 37)
    return r, vl, c


VORM = dict(onderdak=v_onderdak, glimgrot=v_glimgrot, dieptal=v_dieptal, vergeten=v_vergeten, kathedraal=v_kathedraal, pers=v_pers,
            poort=v_poort)


def hal(k, X, Z):
    """(inside mask, floor, ceiling) of hall k at world columns X, Z."""
    h = H[k]
    a, b = FR[k].l(X, Z)
    r, vl, c = VORM[k](h, a, b)
    c = np.maximum(c, vl + 4)
    return r <= 1, vl, c


# ------------------------------------------------------------------ galleries
def randpunt(k, naar):
    h = H[k]
    F = FR[k]
    a, b = F.l(*naar)
    n = math.hypot(a / (h["L"] / 2), b / (h["B"] / 2))
    return F.w(a / n * .96, b / n * .96)


def galerijen():
    uit = []
    for (p, q, w, hh) in GALERIJ:
        P, Q = H[p], H[q]
        A = randpunt(p, (Q["x"], Q["z"]))
        Bq = randpunt(q, (P["x"], P["z"]))
        uit.append(dict(van=p, naar=q, A=A, B=Bq, w=w, h=hh, y=GAL_Y[(p, q)]))
    return uit


GAL = galerijen()


def lijnstuk(X, Z, A, B, verleng=0.0):
    A, B = np.array(A, float), np.array(B, float)
    d = B - A
    L = float(np.linalg.norm(d))
    u = d / L
    A2, B2 = A - u * verleng, B + u * verleng
    d2 = B2 - A2
    L2 = float(d2 @ d2)
    t = np.clip(((X - A2[0]) * d2[0] + (Z - A2[1]) * d2[1]) / L2, 0, 1)
    dist = np.hypot(X - A2[0] - t * d2[0], Z - A2[1] - t * d2[1])
    tt = np.clip((t * math.sqrt(L2) - verleng) / L, 0, 1)
    return dist, tt


def galerij(g, X, Z, verleng=26):
    """(mask, floor in half blocks as float, ceiling)."""
    dist, tt = lijnstuk(X, Z, g["A"], g["B"], verleng)
    y0, y1 = g["y"]
    fl = np.round((y0 + (y1 - y0) * tt) * 2) / 2
    half = g["w"] / 2
    q = np.clip(dist / half, 0, 1)
    c = fl + g["h"] * np.sqrt(np.clip(1 - q ** 2, 0, 1)) ** .6
    return dist <= half, fl, c


# ------------------------------------------------------------------ paths (secret stair, Dieptal ramps): polylines of (x, z, y)
def pad(X, Z, punten, half, hoog):
    """a walkable tunnel/ramp along a polyline of (x, z, floor y): (mask, floor in half blocks, ceiling)."""
    best = np.full(np.shape(X), 1e9)
    fl = np.zeros(np.shape(X))
    for (x0, z0, y0), (x1, z1, y1) in zip(punten[:-1], punten[1:]):
        dist, tt = lijnstuk(X, Z, (x0, z0), (x1, z1))
        f = y0 + (y1 - y0) * tt
        beter = dist < best
        best = np.where(beter, dist, best)
        fl = np.where(beter, f, fl)
    fl = np.round(fl * 2) / 2
    m = best <= half
    return m, fl, fl + hoog


def schacht13_pad():
    """Schacht 13 (terrace 58, mouth 6 x 6) -> the wall of hall 4 at y 31 -> down onto the side floor (20) toward the heel."""
    F = FR["dieptal"]
    a, b = F.l(GEHEIM["x"], GEHEIM["z"])
    s_ = 1 if b > 0 else -1
    m0 = F.w(a, b - s_ * 2)       # inside the mouth, on the terrace
    m1 = F.w(a, b + s_ * 5)       # just inside the rock
    Fv = FR["vergeten"]
    e = Fv.w(-21.5, -70)          # on the side floor (20), 27 from the heel spot
    return [(m0[0], m0[1], 58), (m1[0], m1[1], 58), (TRAPMUUR["x"], TRAPMUUR["z"], 31), (e[0], e[1], 20)]


def dieptal_hellingen():
    """Rough half-step ramps: Dieptal (b < 0) shelf 82 -> terrace 70 -> terrace 58 (slope .35 / .40); hall 4 side floor 20 -> laan 14 (.40)."""
    F = FR["dieptal"]
    r1 = [(*F.w(-100, -28), 82), (*F.w(-97, -30), 82), (*F.w(-70, -51), 70), (*F.w(-64, -51), 70)]
    r2 = [(*F.w(34, -51), 70), (*F.w(40, -51), 70), (*F.w(68, -41), 58), (*F.w(74, -41), 58)]
    Fv = FR["vergeten"]
    v1 = [(*Fv.w(-60, -27), 20), (*Fv.w(-60, -12), 14), (*Fv.w(-60, -9), 14)]       # hall 4: side floor 20 -> laan 14
    v2 = [(*Fv.w(60, -27), 20), (*Fv.w(60, -12), 14), (*Fv.w(60, -9), 14)]
    return [r1, r2, v1, v2]


def schacht_nul_pad():
    """Schacht Nul: a 7 wide, 4 high mouth in the north end wall of De Put (y 34), 8 deep (the kerker slice digs on)."""
    F = FR["dieptal"]
    return [(*F.w(84, 0), 34), (*F.w(98, 0), 34)]


SCHACHT_NUL = FR["dieptal"].w(90, 0)


def lichtschacht_deur():
    """the passage from terrace 94 into the shaft: polyline (x, z, y)."""
    F = FR["dieptal"]
    return [(*F.w(0, 64), 94), (*F.w(0, 75), 94)]


def poortgang(g, hal_k):
    """the entrance mouth / De Grenspoort as a column hollow in the gate frame: (frame, a0, a1, half width, floor y, height)."""
    F = Frame(g["x"], g["z"], g["kop"])
    ha, hb = FR[hal_k].l(g["x"], g["z"])
    lang = math.hypot(ha, hb) + 10
    return F, -30.0, lang + 10, g["breed"] / 2, g["y"], g["hoog"]


# ------------------------------------------------------------------ De Lichtschacht and De Platte Top
def lichtschacht():
    """(x, z) of the shaft: behind terrace 94 on the west side of Dieptal (b > 0, away from the route), 5 into the rock wall."""
    F = FR["dieptal"]
    h = H["dieptal"]
    return F.w(0.0, 75.0)


PLATTE_TOP_Y = 262
PLATTE_TOP_R = 30


# ------------------------------------------------------------------ the massif top (berg.py variant A)
def berg_top(X, Z, g, ceil_eis):
    """X, Z, g: [x, z] arrays (ground = first air). ceil_eis: highest hollow ceiling per column (-1 = none).
    -> (top, M (massif mask), berg (top above ground), din, rel)."""
    s, t = ridge_s_t(X, Z)
    M = massief(X, Z)
    din = edt(M)
    # hall requirement as in the render (ceiling + 32 over the ellipse + 40) ...
    eis = np.zeros(X.shape)
    for h in HALLEN:
        a, b = FR[h["k"]].l(X, Z)
        r = np.sqrt((a / (h["L"] / 2 + 40)) ** 2 + (b / (h["B"] / 2 + 40)) ** 2)
        eis = np.maximum(eis, np.where(r < 1, h["plafond"] + 32, 0))
    sc = np.clip(s, 0, LAS)
    rng = np.random.default_rng(11)
    nat = g.astype(float).copy()
    toppen = []
    for h in HALLEN:
        toppen.append((h["x"], h["z"], min(318, h["plafond"] + 48), max(h["L"], h["B"]) / 2 + 120))
    for k in range(40):
        ss = rng.uniform(40, LAS - 40)
        ww = float(breedte(np.array(ss)))
        tt = rng.uniform(-.7, .7) * ww
        px, pz = st2w(ss, tt)
        hp = 190 + 60 * math.exp(-((ss - 1190) / 330) ** 2) + 36 * math.exp(-((ss - 560) / 200) ** 2) + rng.uniform(-40, 30)
        toppen.append((px, pz, hp, rng.uniform(150, 250)))
    x0, z0 = X[0, 0], Z[0, 0]
    for k, (px, pz, hp, Rp) in enumerate(toppen):
        R2 = Rp * 1.35
        i0, i1 = int(max(0, px - R2 - x0)), int(min(X.shape[0], px + R2 - x0 + 1))
        j0, j1 = int(max(0, pz - R2 - z0)), int(min(X.shape[1], pz + R2 - z0 + 1))
        if i1 <= i0 or j1 <= j0:
            continue
        Xs, Zs = X[i0:i1, j0:j1], Z[i0:i1, j0:j1]
        d = np.hypot(Xs - px, Zs - pz) * (1 + .22 * ruis(Xs + k * 97, Zs, 90, 100 + k, 2))
        f = np.clip(1 - d / Rp, 0, 1)
        gs = g[i0:i1, j0:j1]
        nat[i0:i1, j0:j1] = np.maximum(nat[i0:i1, j0:j1], gs + (hp - gs) * f ** 1.25)
    nat = g + (nat - g) * sm(0, 70, din)
    tekort = np.maximum(eis - nat, 0)
    nat = nat + gaussian_filter(maximum_filter(tekort, 40), 20)
    rid = np.clip(1 - np.abs(ruis(X, Z, 110, 31, 4) * 2), 0, 1)
    rid2 = np.clip(1 - np.abs(ruis(X + 400, Z, 45, 41, 3) * 2), 0, 1)
    rel = sm(4, 80, din) * sm(70, 150, nat - g)
    top = nat + (rid ** 2.5 * 46 + rid2 ** 3 * 18 - 20) * rel
    top -= 22 * sm(30, 120, nat - g) * np.clip(ruis(X, Z, 60, 51, 2) * 2.4, 0, 1)
    geul = np.clip(1 - np.abs(ruis(s * 1.0, din * .25 + t * .02, 30, 91, 3) * 2), 0, 1) ** 3
    flank = sm(8, 50, din) * (1 - sm(150, 260, din))
    top = top - geul * 46 * flank + (1 - geul) * 8 * flank
    top = np.maximum(top, g)
    top = np.maximum(top, np.where(eis > 0, eis - 8, 0))
    for gg, hoog, rad in ((INGANG, 34, 40), (UITGANG, 64, 70)):
        plein, a, b = poortplein(X, Z, gg, rad)
        top = np.where(plein, np.minimum(top, gg["y"]), top)
        wand = (a > 4) & (a < 40) & (np.abs(b) < gg["breed"] * 1.6)
        top = np.where(wand, np.maximum(top, gg["y"] + hoog + 34), top)
    top = gaussian_filter(top, 1.0)
    top = np.where(top > 298, 298 + 20 * np.tanh((top - 298) / 20), top)
    # land slice: at least 32 rock above every hollow ceiling (smoothly, never above 318)
    req = np.where(ceil_eis > 0, ceil_eis + 33, 0)
    req = gaussian_filter(maximum_filter(req, 7), 2)
    req = np.where(req > 0, req + 6 + rid ** 1.6 * 58 + rid2 ** 2 * 24, 0)   # saw-tooth crowns on the raised roofs
    top = np.maximum(top, req)
    top = np.where(top > 298, 298 + 20 * np.tanh((top - 298) / 20), top)
    # De Platte Top above Dieptal (with the shaft): flat at PLATTE_TOP_Y, a thumbprint pressed into it
    lx, lz = lichtschacht()
    d = np.hypot(X - lx, Z - lz)
    rnd = PLATTE_TOP_R + 4 * vn(X, Z, 11, 81)
    top = np.where(d < rnd, PLATTE_TOP_Y, np.where(d < rnd + 14, np.minimum(top, PLATTE_TOP_Y + 18 * sm(rnd, rnd + 14, d)), top))
    top = np.minimum(top, TOP)
    berg = M & (top > g + 2)
    return top, M, berg, din, rel


def duimafdruk(X, Z):
    """depth (0..2) of the thumbprint on De Platte Top: an oval with ridges."""
    lx, lz = lichtschacht()
    F = Frame(lx - 8, lz + 6, 40)
    a, b = F.l(X, Z)
    e = (a / 13.0) ** 2 + (b / 9.5) ** 2
    ring = (np.sin(np.sqrt(e) * 9.0 * math.pi / 2) > .3) & (e < 1)
    return np.where(e < 1, 1 + ring.astype(int), 0)
