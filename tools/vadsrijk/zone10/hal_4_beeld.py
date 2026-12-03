"""Zone 10 hall 4 Het Vergeten Rijk: the statue generator (big-scale voxel sculpting, reusable).

A Beeld is a local frame on a Venster (zone8/kit/adapter.py): u = forward (where the statue looks), w = to its left, y = up from its
base (y0 = the first free y above what it stands on). Shapes are masks in that frame (ellipsoids, tapered capsules, boxes, columns
with a radius profile and folds); every cell of the world box around a shape is turned back into the frame and tested, so a statue
can stand at any angle. Materials are kit Mixes or the local-frame materials below (folds, stripes).

    B = Beeld(W, x, z, kop, y0)
    B.zet(B.bol((u, y, w), (ru, ry, rw)), mat)        # fill
    B.zet(B.staaf(p0, p1, r0, r1), None)               # carve (None = air)
    B.verf(B.bol(...), mat)                             # repaint only what is already there

zittende_koning() and staande_koning() are the two figures of the hall: a seated Mika king (~100 high above his plinth, an empty
bowl on his lap) and the standing First King (~165 high, the bowl lifted to the ceiling, the stair inside his right sleeve).
Cats: ears, whiskers, a muzzle, a tail, paws with toes. Nothing here moves or ticks.
"""
import math

import numpy as np

STEEN = None   # set by hal_4.py (kit Mix objects need the kit on the path)


# ===================================================================================================== the frame
class Beeld:
    def __init__(self, W, x, z, kop, y0):
        self.W, self.x, self.z, self.y0 = W, float(x), float(z), float(y0)
        r = math.radians(kop)
        self.kop = kop
        self.ux, self.uz = math.cos(r), -math.sin(r)
        r2 = math.radians(kop + 90)
        self.vx, self.vz = math.cos(r2), -math.sin(r2)

    def w(self, u, w):
        return self.x + u * self.ux + w * self.vx, self.z + u * self.uz + w * self.vz

    def wy(self, u, y, w):
        x, z = self.w(u, w)
        return x, self.y0 + y, z

    def l(self, X, Z):
        dx, dz = X - self.x, Z - self.z
        return dx * self.ux + dz * self.uz, dx * self.vx + dz * self.vz

    # ---- shapes: (lo, hi, fn) with lo/hi local (u, y, w) bounds, fn(U, Y, W) -> mask
    @staticmethod
    def bol(c, r, ymin=None, ymax=None, hol=0.0):
        cu, cy, cw = c
        ru, ry, rw = (r, r, r) if np.ndim(r) == 0 else r

        def fn(U, Y, Wl):
            d = ((U - cu) / ru) ** 2 + ((Y - cy) / ry) ** 2 + ((Wl - cw) / rw) ** 2
            m = d <= 1
            if hol:
                m &= ((U - cu) / max(.5, ru - hol)) ** 2 + ((Y - cy) / max(.5, ry - hol)) ** 2 + ((Wl - cw) / max(.5, rw - hol)) ** 2 > 1
            if ymin is not None:
                m &= Y >= ymin
            if ymax is not None:
                m &= Y <= ymax
            return m
        return (cu - ru, cy - ry, cw - rw), (cu + ru, cy + ry, cw + rw), fn

    @staticmethod
    def staaf(p0, p1, r0, r1=None, plat=1.0):
        """tapered capsule from p0 to p1 (local), radius r0 -> r1; plat < 1 flattens it in y."""
        r1 = r0 if r1 is None else r1
        p0, p1 = np.asarray(p0, float), np.asarray(p1, float)
        d = p1 - p0
        L2 = float(d @ d) or 1e-9
        rm = max(r0, r1)

        def fn(U, Y, Wl):
            t = np.clip(((U - p0[0]) * d[0] + (Y - p0[1]) * d[1] + (Wl - p0[2]) * d[2]) / L2, 0, 1)
            dd = (U - p0[0] - t * d[0]) ** 2 + ((Y - p0[1] - t * d[1]) / plat) ** 2 + (Wl - p0[2] - t * d[2]) ** 2
            return dd <= (r0 + (r1 - r0) * t) ** 2
        lo = np.minimum(p0, p1) - rm
        hi = np.maximum(p0, p1) + rm
        return tuple(lo), tuple(hi), fn

    @staticmethod
    def doos(lo, hi):
        def fn(U, Y, Wl):
            return (U >= lo[0]) & (U <= hi[0]) & (Y >= lo[1]) & (Y <= hi[1]) & (Wl >= lo[2]) & (Wl <= hi[2])
        return lo, hi, fn

    @staticmethod
    def kolom(cu, cw, y0, y1, prof, plooi=None, su=1.0, hol=0.0):
        """vertical body: radius prof(Y) (array fn); plooi(theta, Y) -> radius factor (folds); su squeezes u (oval)."""
        def fn(U, Y, Wl):
            du, dw = (U - cu) / su, Wl - cw
            d = np.hypot(du, dw)
            R = prof(Y)
            if plooi is not None:
                R = R * plooi(np.arctan2(dw, du), Y)
            m = (d <= R) & (Y >= y0) & (Y <= y1)
            if hol:
                m &= d > R - hol
            return m
        rm = 40.0
        return (cu - rm * su, y0, cw - rm), (cu + rm * su, y1, cw + rm), fn

    # ---- drawing
    def _box(self, lo, hi):
        pts = [self.w(u, w) for u in (lo[0], hi[0]) for w in (lo[2], hi[2])]
        xs, zs = [p[0] for p in pts], [p[1] for p in pts]
        return self.W.box(min(xs) - 1, self.y0 + lo[1] - 1, min(zs) - 1, max(xs) + 1, self.y0 + hi[1] + 1, max(zs) + 1)

    def zet(self, vorm, mat, keep=False, verf=False, alleen_lucht=False):
        lo, hi, fn = vorm
        b = self._box(lo, hi)
        if not b:
            return 0
        sl, x, y, z = b
        U, Wl = self.l(x + .5, z + .5)
        Y = y + .5 - self.y0
        m = fn(U, Y, Wl)
        if verf:
            m &= self.W.v[sl] != 0
        if alleen_lucht:
            m &= self.W.v[sl] == 0
        self.W.put(sl, m, mat, x, y, z, keep)
        return int(m.sum())

    def verf(self, vorm, mat):
        return self.zet(vorm, mat, verf=True)

    def lijn(self, p0, p1, mat, dik=0):
        """a 1-block line (6-connected) from local p0 to p1."""
        a = self.wy(*p0)
        b = self.wy(*p1)
        for (x, y, z, _) in self.W.lijn(a, b):
            self.W.zet(x, y, z, mat)
            if dik:
                self.W.zet(x, y + 1, z, mat)

    def cel(self, u, y, w):
        x, yy, z = self.wy(u, y, w)
        return math.floor(x), math.floor(yy), math.floor(z)


# ===================================================================================================== local-frame materials
class Strepen:
    """vertical fold stripes around a local axis: dark in the hollow of a fold, light on its ridge (robes)."""

    def __init__(self, B, cu, cw, n, licht, donker, fase=0.0):
        self.B, self.cu, self.cw, self.n, self.licht, self.donker, self.fase = B, cu, cw, n, licht, donker, fase

    def ids(self, W, x, y, z):
        U, Wl = self.B.l(np.asarray(x, float) + .5, np.asarray(z, float) + .5)
        th = np.arctan2(Wl - self.cw, U - self.cu)
        s = np.cos(th * self.n + self.fase)
        a = W.matid(self.licht, x, y, z)
        b = W.matid(self.donker, x, y, z)
        a = np.broadcast_to(a, np.shape(x)) if np.ndim(a) == 0 else a
        b = np.broadcast_to(b, np.shape(x)) if np.ndim(b) == 0 else b
        return np.where(s < -.35, b, a).astype(np.uint16)


class Banden:
    """horizontal bands (a hem, a belt): mat per band of local y."""

    def __init__(self, B, banden, rest):
        self.B, self.banden, self.rest = B, banden, rest

    def ids(self, W, x, y, z):
        Y = np.asarray(y, float) + .5 - self.B.y0
        out = W.matid(self.rest, x, y, z)
        out = np.array(np.broadcast_to(out, np.shape(x)), np.uint16)
        for (y0, y1, m) in self.banden:
            q = (Y >= y0) & (Y <= y1)
            if q.any():
                d = W.matid(m, x, y, z)
                out[q] = d[q] if np.ndim(d) else d
        return out


# ===================================================================================================== a 5 x 7 font (letters in stone)
FONT = {
    "A": ["01110", "10001", "10001", "11111", "10001", "10001", "10001"],
    "D": ["11110", "10001", "10001", "10001", "10001", "10001", "11110"],
    "E": ["11111", "10000", "10000", "11110", "10000", "10000", "11111"],
    "G": ["01111", "10000", "10000", "10011", "10001", "10001", "01111"],
    "I": ["11111", "00100", "00100", "00100", "00100", "00100", "11111"],
    "K": ["10001", "10010", "10100", "11000", "10100", "10010", "10001"],
    "L": ["10000", "10000", "10000", "10000", "10000", "10000", "11111"],
    "N": ["10001", "11001", "10101", "10011", "10001", "10001", "10001"],
    "O": ["01110", "10001", "10001", "10001", "10001", "10001", "01110"],
    "P": ["11110", "10001", "10001", "11110", "10000", "10000", "10000"],
    "R": ["11110", "10001", "10001", "11110", "10100", "10010", "10001"],
    "S": ["01111", "10000", "10000", "01110", "00001", "00001", "11110"],
    "W": ["10001", "10001", "10001", "10101", "10101", "11011", "10001"],
    " ": ["00000"] * 7,
}


def tekst_pixels(t):
    """[(column, row from top)] of a text in the 5 x 7 font, 1 column between letters."""
    uit, c = [], 0
    for ch in t:
        g = FONT[ch]
        for r, rij in enumerate(g):
            for k, q in enumerate(rij):
                if q == "1":
                    uit.append((c + k, r))
        c += 6
    return uit, c - 1


# ===================================================================================================== cat faces
def snorharen(B, mu, my, mw, lengte, mat, naar_u=3.0):
    """three whiskers per side from the muzzle at (mu, my, +-mw) fanning out."""
    for s in (-1, 1):
        for dy in (1.5, 0, -1.5):
            B.lijn((mu, my + dy * .5, s * mw), (mu + naar_u, my + dy * 1.8, s * (mw + lengte)), mat)


def kattenkop(B, c, r, mat, snuit_mat, oog_mat, pupil_mat, neus_mat, oor_binnen, snor_mat, ogen="open", oor_hoog=14.0):
    """head at local c with radii r (ru, ry, rw), looking along +u: cheeks, muzzle, nose, eyes, ears, whiskers. Returns the ear bases."""
    cu, cy, cw = c
    ru, ry, rw = r
    B.zet(B.bol(c, r), mat)
    for s in (-1, 1):
        B.zet(B.bol((cu + ru * .38, cy - ry * .32, s * rw * .55), (ru * .62, ry * .55, rw * .5)), mat)            # cheeks
    # forehead slightly flat, a ridge between the eyes
    mu = cu + ru * .86
    B.zet(B.bol((mu, cy - ry * .36, 0), (ru * .42, ry * .36, rw * .5)), snuit_mat)                                 # muzzle
    B.zet(B.bol((mu + ru * .36, cy - ry * .18, 0), (ru * .14, ry * .12, rw * .14)), neus_mat)                     # nose
    B.zet(B.staaf((mu + ru * .3, cy - ry * .3, 0), (mu + ru * .3, cy - ry * .5, 0), .7), neus_mat)               # philtrum
    for s in (-1, 1):
        B.zet(B.staaf((mu + ru * .22, cy - ry * .52, 0), (mu + ru * .12, cy - ry * .58, s * rw * .3), .7), neus_mat)  # mouth "w"
    # eyes on the surface of the head
    ey, ew = cy + ry * .14, rw * .38
    eu = cu + ru * math.sqrt(max(.05, 1 - (ry * .14 / ry) ** 2 - (ew / rw) ** 2)) - .6
    for s in (-1, 1):
        if ogen == "open":
            B.zet(B.bol((eu, ey, s * ew), (1.8, ry * .2, rw * .17)), oog_mat)
            B.zet(B.doos((eu - 1.5, ey - ry * .17, s * ew - .5), (eu + 2.5, ey + ry * .17, s * ew + .5)), pupil_mat)
        else:
            # closed, content: an arc (middle higher)
            for k in range(-3, 4):
                dy = 1.0 - abs(k) * .45
                B.zet(B.doos((eu - 1, ey + dy - .5, s * ew + k - .5), (eu + 2.2, ey + dy + .5, s * ew + k + .5)), pupil_mat)
    # ears: wide base, pointed tip, darker inside facing forward
    bases = []
    for s in (-1, 1):
        b0 = (cu - ru * .1, cy + ry * .62, s * rw * .55)
        tip = (cu - ru * .16, cy + ry * .62 + oor_hoog, s * (rw * .55 + oor_hoog * .3))
        B.zet(B.staaf(b0, tip, rw * .36, .6), mat)
        B.zet(B.staaf((b0[0] + ru * .2, b0[1] + 1, b0[2]), (tip[0] + ru * .16, tip[1] - 2.5, tip[2]), rw * .22, .4), oor_binnen)
        bases.append(b0)
    snorharen(B, mu + ru * .18, cy - ry * .34, rw * .42, rw * 1.05, snor_mat)
    return bases


def kroon(B, c, r, hoog, mat, punten=5, juweel=None, ring=1.6):
    cu, cy, cw = c
    B.zet(B.kolom(cu, cw, cy, cy + hoog * .45, lambda Y: r, hol=ring), mat)
    for i in range(punten):
        ang = (i / punten) * 2 * math.pi
        pu, pw = cu + r * .82 * math.cos(ang), cw + r * .82 * math.sin(ang)
        B.zet(B.staaf((pu, cy + hoog * .3, pw), (pu, cy + hoog, pw), 1.5, .5), mat)
    if juweel:
        B.zet(B.bol((cu + r, cy + hoog * .25, cw), (.8, 1.2, 1.2)), juweel)


# ===================================================================================================== the seated king
def zittende_koning(W, x, z, kop, y0, R_schaal, m, nr, hiel=None):
    """A seated Mika king (~100 above y0 = the top of his plinth), facing kop, an empty bowl of radius R_schaal on his lap.
    m: dict of materials (steen, mantel, mantel_d, goud, snuit, oog, pupil, neus, oor, snor, plooi, zitting).
    hiel: 'r' or 'l' = the paw that gets a hollow heel (the per-player door goes through it) -> returns the heel info."""
    B = Beeld(W, x, z, kop, y0)
    S = m["steen"]
    plooi_r = Strepen(B, -9, 0, 9, m["mantel"], m["mantel_d"])
    plooi_b = Strepen(B, -12, 0, 11, m["mantel"], m["mantel_d"])
    # ---- the throne: a seat under the robe, a back to the shoulders with a rounded top and a gold bowl emblem
    B.zet(B.doos((-30, 0, -18), (0, 30, 18)), m["zitting"])
    B.zet(B.doos((-37, 0, -16), (-28, 60, 16)), m["zitting"])
    B.zet(B.bol((-32.5, 60, 0), (4.5, 10, 16)), m["zitting"])
    B.zet(B.bol((-29.5, 63, 0), (2.5, 5.5, 5.5)), m["goud"])
    # ---- the robe pooled round the seat (wider than it, deep folds), the knees under it, the paws in front
    B.zet(B.kolom(-9, 0, 0, 34, lambda Y: 21.5 - Y * .12, plooi=lambda th, Y: 1 + .07 * np.cos(th * 9), su=1.32), plooi_r)
    for s in (-1, 1):
        B.zet(B.staaf((-16, 36, s * 10), (12, 37, s * 11.5), 8.2), plooi_r)                          # thigh / knee
        B.zet(B.staaf((12, 35, s * 11.5), (12, 6, s * 10.5), 7.0, 6.0), plooi_r)                    # shin in the robe
        B.zet(B.bol((14, 3.2, s * 10.5), (8.5, 4.6, 6.6), ymin=0), S)                               # paw
        for k in (-3.2, 0, 3.2):
            B.zet(B.bol((21.5, 2.2, s * 10.5 + k), (2.6, 2.4, 1.9), ymin=0), S)
    B.zet(B.kolom(4, 0, 4, 36, lambda Y: 10.5 + (36 - Y) * .1, plooi=lambda th, Y: 1 + .08 * np.cos(th * 7), su=.9), plooi_r)  # between the knees
    B.zet(B.kolom(-9, 0, 0, 2.4, lambda Y: 22.5, su=1.32), m.get("zoom", m["goud"]))               # the hem
    # ---- body: torso, chest, shoulders with the mantle and a gold collar
    B.zet(B.bol((-12, 54, 0), (14, 26, 17)), plooi_b)
    B.zet(B.bol((-4, 50, 0), (8, 15, 13)), plooi_b)
    B.zet(B.bol((-12, 71, 0), (14, 9.5, 27)), m.get("cape", m["mantel"]))
    B.zet(B.bol((-20, 50, 0), (8, 24, 20)), m.get("cape", m["mantel"]))                            # the cape down the back
    B.zet(B.kolom(-11, 0, 74, 76.5, lambda Y: 11.5, hol=2.2, su=1.0), m["goud"])                    # collar
    B.zet(B.bol((-2.5, 66, 0), (3, 4, 8)), m["goud"])                                                # clasp
    # ---- the bowl on the lap (empty), held by both paws
    Rb = R_schaal
    by = 41 + Rb * .42
    B.zet(B.bol((6, by, 0), (Rb, Rb * .46, Rb), ymax=by + .5), m["goud"])
    B.zet(B.bol((6, by + 1.2, 0), (Rb - 1.6, Rb * .46 - .4, Rb - 1.6), ymax=by + 3), None)
    B.zet(B.kolom(6, 0, by - .5, by + .6, lambda Y: Rb + .3, hol=1.2), m["goud"])                    # the rim
    for s in (-1, 1):
        hw = min(Rb * .8, 19.0) * s
        hu = 6 + math.sqrt(max(0.0, Rb ** 2 - hw ** 2)) * .3
        B.zet(B.staaf((-12, 70, s * 22), (-7, 52, s * 24), 6.6, 6.0), plooi_b)                      # upper arm in the sleeve
        B.zet(B.staaf((-7, 52, s * 24), (-3, 50, s * 23.5), 7.0, 6.6), m.get("cape", m["mantel"]))       # the sleeve's cuff
        B.zet(B.staaf((-4, 50, s * 23.5), (hu - 3, by + .5, hw * 1.04), 5.0, 4.4), S)               # forearm (fur)
        B.zet(B.bol((hu, by + 1.4, hw), (4.4, 3.8, 4.2)), S)                                         # the paw on the rim
        for k in (-2, 0, 2):
            B.zet(B.bol((hu + 2.6, by + 3, hw - s * .5 + k), (1.8, 1.8, 1.4)), S)
    # ---- neck, head, ears, crown
    B.zet(B.staaf((-11, 72, 0), (-9, 80, 0), 9.5), S)
    kattenkop(B, (-8, 91, 0), (15, 14, 18), S, m["snuit"], m["oog"], m["pupil"], m["neus"], m["oor"], m["snor"], ogen="open",
              oor_hoog=15.0)
    kroon(B, (-10, 101.5, 0), 7.0, 10, m["goud"], punten=5, juweel=m.get("juweel"))
    # ---- the tail: from the back of the throne round the outer side onto the plinth, the tip curled up
    s = -1 if nr % 2 else 1
    if hiel:
        s = 1 if hiel == "r" else -1          # the tail goes round the other side: the heel door's way out stays free
    pts = [(-36, 4, s * 12), (-38, 3, s * 21), (-30, 2.5, s * 27.5), (-10, 2.5, s * 28.5), (8, 2.5, s * 26.5), (18, 4, s * 23.5), (19, 9, s * 21.5)]
    for p0, p1 in zip(pts[:-1], pts[1:]):
        B.zet(B.staaf(p0, p1, 3.2, 2.6, plat=.8), S)
    info = {"B": B}
    if hiel:
        s = -1 if hiel == "r" else 1
        info["hiel"] = B.w(7.0, s * 10.5)
        info["voet_buiten"] = B.w(14, s * 18.5)
    # where the inscription and the fire go (in front of the plinth)
    info["voor"] = B.w(27, 0)
    return info


# ===================================================================================================== the First King
def staande_koning(W, x, z, kop, y0, schaal_rand_y, m):
    """Koning Wiewil: standing on his plinth (y0 = its top), lifting an empty bowl to the ceiling. The bowl's rim at world y
    schaal_rand_y. Returns the key points: the sleeve stair (axis, bottom, top), the bowl (centre, floor y, radius) and the
    robe profile for the outside path."""
    B = Beeld(W, x, z, kop, y0)
    S = m["steen"]
    top = schaal_rand_y - y0                     # local y of the rim
    k = top / 158.0                              # body scale in y (the design is for a rim at local 158)

    def Y(v):
        return v * k
    # ---- the robe: a flared bell with deep folds, a train behind, a hem band
    def robe_r(yy):
        t = np.clip(yy / Y(70), 0, 1)
        return 23.5 - 6.5 * t ** .8
    plooi = Strepen(B, 0, 0, 12, m["mantel"], m["mantel_d"])
    B.zet(B.kolom(0, 0, 0, Y(72), robe_r, plooi=lambda th, yy: 1 + .085 * np.cos(th * 12) * (1 - yy / Y(90)), su=1.0), plooi)
    B.zet(B.kolom(0, 0, 0, Y(4), lambda yy: robe_r(yy) * 1.07 + .5), m["zoom"])                        # hem
    B.zet(B.bol((-14, 1, 0), (20, 6, 19), ymin=0), plooi)                                                  # the train
    for s in (-1, 1):
        B.zet(B.bol((19.5, 2.0, s * 8.5), (5.0, 3.2, 4.6), ymin=0), S)                                    # paws peeking out under the hem
        for kk in (-2.4, 0, 2.4):
            B.zet(B.bol((23.8, 1.5, s * 8.5 + kk), (1.8, 1.6, 1.4), ymin=0), S)
    # ---- torso, belt, shoulders, mantle
    plooi_b = Strepen(B, 0, 0, 10, m["mantel"], m["mantel_d"])
    B.zet(B.bol((0, Y(86), 0), (14, Y(30), 18.5)), plooi_b)
    B.zet(B.kolom(0, 0, Y(66), Y(70), lambda yy: 17.6, su=.82), m["riem"])                              # belt
    B.zet(B.bol((0, Y(110), 0), (12, Y(8), 24)), m["mantel"])
    B.zet(B.bol((7, Y(103), 0), (4, Y(5), 10)), m["goud"])                                                # clasp
    # ---- arms raised in wide sleeves (the right sleeve holds the stair), paws under the bowl
    sleeve = {}
    for s in (-1, 1):
        sw = s * 25.0
        B.zet(B.staaf((0, Y(104), s * 19), (1, Y(118), sw), 9.5, 9.8), plooi_b)                         # shoulder into sleeve
        B.zet(B.staaf((1, Y(116), sw), (2, Y(146), sw * .97), 10.2, 9.0), plooi_b)                      # the raised sleeve
        B.zet(B.kolom(2, sw * .97, Y(144), Y(148), lambda yy: 10.2, hol=2.0), m["zoom"])                 # cuff
        B.zet(B.staaf((2, Y(146), sw * .95), (3, Y(151), s * 20.5), 6.0, 5.2), S)                       # forearm
        B.zet(B.bol((3, Y(152.5), s * 19.5), (6.0, 4.0, 6.5)), S)                                         # paw holding the bowl
        sleeve[s] = (1.5, sw * .985)
    # ---- neck, head (eyes closed, content), ears, a simple circlet
    B.zet(B.staaf((0, Y(110), 0), (1, Y(120), 0), 9), S)
    kattenkop(B, (2.5, Y(122), 0), (15, 13.5, 18), S, m["snuit"], m["oog"], m["pupil"], m["neus"], m["oor"],
              m["snor"], ogen="dicht", oor_hoog=12.0)
    B.zet(B.kolom(0, 0, Y(122) + 9.0, Y(122) + 10.4, lambda yy: 10.6, hol=1.4), m["goud"])
    # ---- the bowl: rim at local `top`, depth 9, radius 25; flat floor; WIE WIL ER NOG on the inner rim (hal_4.py writes the letters)
    Rb = 25.0
    bu = 2.5
    bodem = top - 8.0                            # stand height (local) on the flat floor of the bowl

    def r_uit(yy):                               # a pan: straight rim band, then a sloped underside
        return Rb - np.maximum(0, (top - 5) - yy) * 1.15
    B.zet(B.kolom(bu, 0, top - 13, top, r_uit), m["goud"])
    B.zet(B.kolom(bu, 0, bodem, top + 3, lambda yy: r_uit(np.minimum(yy, top)) - 1.8), None)
    B.zet(B.kolom(bu, 0, top - .5, top + .6, lambda yy: Rb + .6, hol=1.6), m["goud"])                   # the rim
    info = dict(B=B, robe_r=robe_r, Y=Y, sleeve=sleeve, schaal=(bu, bodem + .5, Rb), top=top, k=k)
    return info
