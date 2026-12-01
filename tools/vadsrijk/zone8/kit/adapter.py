"""Zone 8 "Het Ridderrijk": the build window the render kit's code draws into, and the writer that turns it into map tiles.

Venster = renders-ridders/_bron/rkit.Wereld (same methods, WORLD coordinates, loophoogte = first free y) on real blocks only:
  - what was only DRAWN in the renders (beams, ropes, chains) becomes blocks (balk/touw below), or goes on a list:
    W.vaandels, W.figuren, W.beweging, W.getekend (quads that have no block);
  - signs with text (bord), block-entity nbt (be), anchors (anker), door rows (deurregel);
  - a per-cell "touched" mask (spoor/raak), so a castle built in its own window can be pasted into another one (plak);
  - verschoven(dx, dy, dz): the same window seen shifted, so a builder that draws at fixed coordinates moves as a whole.
Cell 0 = air. A window normally holds its terrain first (vul_kolommen); the builders carve and fill in it.

Tiles: maak_tegels(W, map, tegels=None) writes t_<tx>_<tz>.nbt (64 x 320 x 64, the structure format of the other zones; hollowed).
No raytracer or jars are needed here. Pictures: kit/opname.py, checks: kit/keuring.py.
"""
import copy
import json
import math
import os
import sys
import time

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
VR = os.path.abspath(os.path.join(HERE, "..", ".."))
ROOT = os.path.abspath(os.path.join(VR, "..", ".."))
for _p in (os.path.join(VR, "wereld"), VR):
    if _p not in sys.path:
        sys.path.append(_p)
T, HOOG, ZEE = 64, 320, 62
WATER = "minecraft:water[level=0]"


def log(*a):
    print(time.strftime("%H:%M:%S"), "z8", *a, flush=True)


def naam(s):
    return s if ":" in s.split("[")[0] else "minecraft:" + s


# ===================================================================================================== noise (schemerkit)
def _hash2(ix, iz, seed):
    h = (ix.astype(np.int64) * 374761393 + iz.astype(np.int64) * 668265263 + seed * 2147483647) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0


def _hash3(ix, iy, iz, seed):
    h = (ix.astype(np.int64) * 374761393 + iy.astype(np.int64) * 1103515245 + iz.astype(np.int64) * 668265263
         + seed * 2147483647) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0


def hash3(x, y, z, seed=0):
    return _hash3(np.floor(np.asarray(x, float)), np.floor(np.asarray(y, float)), np.floor(np.asarray(z, float)), seed)


def vnoise(x, z, cell=32.0, seed=1, oct=3):
    x, z = np.asarray(x, float), np.asarray(z, float)
    tot, amp, out = 0.0, 1.0, 0.0
    for o in range(oct):
        fx, fz = x / cell, z / cell
        ix, iz = np.floor(fx), np.floor(fz)
        tx, tz = fx - ix, fz - iz
        tx, tz = tx * tx * (3 - 2 * tx), tz * tz * (3 - 2 * tz)
        s = seed * 31 + o * 7
        a, b, c, d = _hash2(ix, iz, s), _hash2(ix + 1, iz, s), _hash2(ix, iz + 1, s), _hash2(ix + 1, iz + 1, s)
        v = (a * (1 - tx) + b * tx) * (1 - tz) + (c * (1 - tx) + d * tx) * tz
        out = out + amp * (v * 2 - 1)
        tot += amp
        amp *= 0.5
        cell /= 2.0
    return out / tot


def vnoise3(x, y, z, cell=24.0, seed=1, oct=2):
    x, y, z = (np.asarray(a, float) for a in (x, y, z))
    tot, amp, out = 0.0, 1.0, 0.0
    for o in range(oct):
        f = [a / cell for a in (x, y, z)]
        i = [np.floor(a) for a in f]
        t = [a - b for a, b in zip(f, i)]
        t = [a * a * (3 - 2 * a) for a in t]
        s = seed * 31 + o * 7
        acc = 0.0
        for dx in (0, 1):
            for dy in (0, 1):
                for dz in (0, 1):
                    w = (t[0] if dx else 1 - t[0]) * (t[1] if dy else 1 - t[1]) * (t[2] if dz else 1 - t[2])
                    acc = acc + w * _hash3(i[0] + dx, i[1] + dy, i[2] + dz, s)
        out = out + amp * (acc * 2 - 1)
        tot += amp
        amp *= 0.5
        cell /= 2.0
    return out / tot


def glad(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


# ===================================================================================================== materials
class Mix:
    """Block mix: [(block, weight)...]; vlek > 0 = mix in patches (noise) instead of per block."""

    def __init__(self, *delen, seed=1, vlek=0.0):
        self.b = [d[0] for d in delen]
        w = np.cumsum(np.array([d[1] for d in delen], float))
        self.w = w / w[-1]
        self.seed, self.vlek = seed, vlek

    def ids(self, W, x, y, z):
        ids = [W.matid(b, x, y, z) for b in self.b]
        if self.vlek:
            h = vnoise3(np.asarray(x, float), np.asarray(y, float), np.asarray(z, float), self.vlek, self.seed, 2)
            h = np.clip(np.asarray(h) * 0.85 + 0.5, 0, 0.9999)
            h = np.clip(h + (hash3(x, y, z, self.seed + 9) - 0.5) * 0.25, 0, 0.9999)
        else:
            h = hash3(x, y, z, self.seed)
        k = np.searchsorted(self.w, h, side="right").clip(0, len(ids) - 1)
        out = np.zeros(np.shape(k), np.uint16)
        for i, d in enumerate(ids):
            m = k == i
            out[m] = d[m] if np.ndim(d) else d
        return out


class Laag:
    """Layers by height: [(y_up_to, mat), ...] with a frayed edge."""

    def __init__(self, *lagen, rafel=2.0, seed=3):
        self.l, self.rafel, self.seed = lagen, rafel, seed

    def ids(self, W, x, y, z):
        yy = y + (hash3(x, np.zeros_like(y), z, self.seed) - 0.5) * 2 * self.rafel
        out = np.zeros(np.shape(yy), np.uint16)
        klaar = np.zeros(np.shape(yy), bool)
        for (yt, m) in self.l:
            q = (~klaar) & (yy < yt)
            if q.any():
                d = W.matid(m, x, y, z)
                out[q] = d[q] if np.ndim(d) else d
            klaar |= q
        return out


def bestaat(s):
    import blokken as B
    return B.bestaat(naam(s).split("[")[0])


# ===================================================================================================== the window
WOL = {"white": (234, 236, 237), "light_gray": (142, 142, 135), "gray": (63, 68, 72), "black": (21, 21, 26), "red": (161, 39, 35),
       "orange": (241, 118, 20), "yellow": (249, 198, 40), "lime": (112, 185, 26), "green": (85, 110, 28), "cyan": (21, 138, 145),
       "light_blue": (58, 175, 217), "blue": (53, 57, 157), "purple": (122, 42, 173), "brown": (114, 72, 41), "pink": (238, 141, 172)}


def wol(rgb):
    """Nearest wool colour name of an rgb."""
    return min(WOL, key=lambda k: sum((a - b) ** 2 for a, b in zip(WOL[k], rgb)))


def balkblok(kleur, w):
    """Block for a drawn beam: (name, kind) with kind log / hek / ketting / staaf / vol."""
    if isinstance(kleur, str):
        return (naam(kleur), "log" if "log" in kleur else "vol")
    if not isinstance(kleur, tuple):
        return ("minecraft:spruce_fence", "hek")
    r, g, b = kleur[:3]
    if max(r, g, b) - min(r, g, b) < 26:                       # grey / white / black
        if min(r, g, b) > 180:
            return ("minecraft:end_rod", "staaf")
        return ("minecraft:iron_chain", "ketting") if w < .7 or r > 60 else ("minecraft:polished_blackstone", "vol")
    if r > 200 and g > 150 and b < 140:                        # gold
        return ("minecraft:gold_block", "vol") if w >= .6 else ("minecraft:lightning_rod", "staaf")
    licht = (r + g + b) / 3
    if w >= .35:
        return ("minecraft:stripped_%s_log" % ("dark_oak" if licht < 62 else "spruce"), "log")
    return ("minecraft:%s_fence" % ("dark_oak" if licht < 62 else "spruce"), "hek")


class Venster:
    """Same drawing methods as rkit.Wereld; (x1, z1)-(x2, z2) excl. in world blocks, y1..y2 excl."""

    def __init__(self, x1, z1, x2, z2, y1=44, y2=232):
        self.o = (int(x1), int(y1), int(z1))
        self.s = (int(x2 - x1), int(y2 - y1), int(z2 - z1))
        self.v = np.zeros(self.s, np.uint16)
        self.raak = None                        # touched cells since spoor()
        self._raak = [None]
        self.pal = ["minecraft:air"]
        self.idx = {"minecraft:air": 0}
        self.be = {}                            # (x, y, z) world -> block-entity nbt dict
        self.ankers = {}                        # id -> dict(p=(x, y, z) stand cell, yaw, wat)
        self.deuren = []                        # dict(id, p, wat)
        self.vaandels, self.figuren, self.beweging, self.getekend = [], [], [], []
        self.extra, self.labels, self.stip, self.snel = [], [], [], []      # (render kit fields: unused)
        self.far = None
        self.d = (0, 0, 0)

    # ---- ids
    def id(self, s):
        s = naam(s)
        i = self.idx.get(s)
        if i is None:
            i = self.idx[s] = len(self.pal)
            self.pal.append(s)
        return i

    def matid(self, m, x, y, z):
        if isinstance(m, str):
            return self.id(m)
        if m is None:
            return 0
        if hasattr(m, "ids"):
            return m.ids(self, x, y, z)
        return m(x, y, z)

    # ---- shift / touched / paste
    def verschoven(self, dx, dy, dz):
        """The same window, seen so that drawing at (x, y, z) lands on (x + dx, y + dy, z + dz)."""
        if not (dx or dy or dz):
            return self
        W = copy.copy(self)                     # shares v, pal, lists and the touched mask
        W.o = (self.o[0] - dx, self.o[1] - dy, self.o[2] - dz)
        W.d = (self.d[0] + dx, self.d[1] + dy, self.d[2] + dz)
        return W

    def spoor(self, aan=True):
        """Start (or stop) remembering which cells are written."""
        if aan and self._raak[0] is None:
            self._raak[0] = np.zeros(self.s, bool)
        self.raak = self._raak[0]
        return self

    def plak(self, doel):
        """Paste every touched cell (also carved air) into another window (same world coordinates); also the lists."""
        lut = np.array([doel.id(s) for s in self.pal], np.uint16)
        a = [max(self.o[i], doel.o[i]) for i in range(3)]
        b = [min(self.o[i] + self.s[i], doel.o[i] + doel.s[i]) for i in range(3)]
        if any(p >= q for p, q in zip(a, b)):
            return 0
        sb = tuple(slice(a[i] - self.o[i], b[i] - self.o[i]) for i in range(3))
        sd = tuple(slice(a[i] - doel.o[i], b[i] - doel.o[i]) for i in range(3))
        m = self._raak[0][sb]
        doel.v[sd][m] = lut[self.v[sb][m]]
        if doel._raak[0] is not None:
            doel._raak[0][sd][m] = True
        for p, n in self.be.items():
            if all(a[i] <= p[i] < b[i] for i in range(3)):
                doel.be[p] = n
        doel.ankers.update(self.ankers)
        for k in ("deuren", "vaandels", "figuren", "beweging"):
            getattr(doel, k).extend(getattr(self, k))
        return int(m.sum())

    # ---- cells
    def box(self, x1, y1, z1, x2, y2, z2):
        a, b = max(0, math.floor(x1) - self.o[0]), min(self.s[0], math.floor(x2) + 1 - self.o[0])
        c, d = max(0, math.floor(y1) - self.o[1]), min(self.s[1], math.floor(y2) + 1 - self.o[1])
        e, f = max(0, math.floor(z1) - self.o[2]), min(self.s[2], math.floor(z2) + 1 - self.o[2])
        if a >= b or c >= d or e >= f:
            return None
        sl = (slice(a, b), slice(c, d), slice(e, f))
        x, y, z = np.meshgrid(np.arange(a, b) + self.o[0], np.arange(c, d) + self.o[1], np.arange(e, f) + self.o[2], indexing="ij")
        return sl, x, y, z

    def put(self, sl, m, mat, x, y, z, keep=False, alleen=None):
        vv = self.v[sl]
        if keep:
            m = m & (vv == 0)
        if alleen is not None:
            m = m & np.isin(vv, alleen)
        if not m.any():
            return
        if isinstance(mat, str) or mat is None:
            vv[m] = self.id(mat) if mat else 0
        else:
            vv[m] = self.matid(mat, x[m], y[m], z[m])
        if self._raak[0] is not None:
            self._raak[0][sl][m] = True

    def zet(self, x, y, z, s, keep=False):
        x, y, z = math.floor(x), math.floor(y), math.floor(z)
        i, j, k = x - self.o[0], y - self.o[1], z - self.o[2]
        if 0 <= i < self.s[0] and 0 <= j < self.s[1] and 0 <= k < self.s[2]:
            if keep and self.v[i, j, k] != 0:
                return
            if not s:
                self.v[i, j, k] = 0
            elif isinstance(s, str):
                self.v[i, j, k] = self.id(s)
            else:
                self.v[i, j, k] = np.ravel(self.matid(s, np.array([x]), np.array([y]), np.array([z])))[0]
            if self._raak[0] is not None:
                self._raak[0][i, j, k] = True

    def get(self, x, y, z):
        i, j, k = math.floor(x) - self.o[0], math.floor(y) - self.o[1], math.floor(z) - self.o[2]
        if 0 <= i < self.s[0] and 0 <= j < self.s[1] and 0 <= k < self.s[2]:
            return self.pal[self.v[i, j, k]]
        return "minecraft:air"

    def leeg(self, x, y, z):
        return self.get(x, y, z) == "minecraft:air"

    def vul(self, x1, y1, z1, x2, y2, z2, mat, keep=False):
        b = self.box(min(x1, x2), min(y1, y2), min(z1, z2), max(x1, x2), max(y1, y2), max(z1, z2))
        if b:
            self.put(b[0], np.ones(b[1].shape, bool), mat, b[1], b[2], b[3], keep)

    def vorm(self, x1, y1, z1, x2, y2, z2, fn, mat, keep=False, alleen=None):
        """fn(x, y, z) -> mask; x, y, z are block middles (+0.5)."""
        b = self.box(x1, y1, z1, x2, y2, z2)
        if b:
            sl, x, y, z = b
            self.put(sl, fn(x + 0.5, y + 0.5, z + 0.5), mat, x, y, z, keep, alleen)

    def top(self, x, z):
        """y of the highest non-air block."""
        i, k = math.floor(x) - self.o[0], math.floor(z) - self.o[2]
        if not (0 <= i < self.s[0] and 0 <= k < self.s[2]):
            return self.o[1]
        nz = np.nonzero(self.v[i, :, k])[0]
        return self.o[1] + (int(nz.max()) if len(nz) else 0)

    def voet(self, x1, z1, x2, z2, y, mat, diep=48):
        """Foundation: from y - 1 down to the first solid cell, so nothing floats (through air, water and plants)."""
        for x in range(math.floor(min(x1, x2)), math.floor(max(x1, x2)) + 1):
            for z in range(math.floor(min(z1, z2)), math.floor(max(z1, z2)) + 1):
                for q in range(1, diep):
                    g = self.get(x, y - q, z).split("[")[0]
                    if g != "minecraft:air" and "water" not in g and "leaves" not in g and not g.endswith(("short_grass", "fern", "tulip", "poppy")):
                        break
                    self.zet(x, y - q, z, mat)

    # ---- round shapes
    def cil(self, cx, cz, r, y0, y1, mat, hol=0.0, n=0, hoek=0.0, keep=False):
        self.omw(cx, cz, y0, [r] * int(y1 - y0 + 1), mat, hol, n, hoek, keep)

    def omw(self, cx, cz, y0, prof, mat, hol=0.0, n=0, hoek=0.0, keep=False, sx=1.0, sz=1.0):
        prof = np.asarray(prof, float)
        rm = prof.max() + 1
        b = self.box(cx - rm * sx, y0, cz - rm * sz, cx + rm * sx, y0 + len(prof) - 1, cz + rm * sz)
        if not b:
            return
        sl, x, y, z = b
        dx, dz = (x + 0.5 - cx) / sx, (z + 0.5 - cz) / sz
        d = np.hypot(dx, dz)
        if n:
            a = np.arctan2(dz, dx) - hoek
            s = 2 * math.pi / n
            a = (a + s / 2) % s - s / 2
            d = d * np.cos(a) / math.cos(math.pi / n) if n > 2 else d
        r = prof[np.clip(y - math.floor(y0), 0, len(prof) - 1)]
        m = d <= r
        if hol:
            m &= d > r - hol
        self.put(sl, m, mat, x, y, z, keep)

    def bol(self, cx, cy, cz, rx, mat, ry=None, rz=None, hol=0.0, ymin=None, ymax=None, keep=False, ruis=0.0, seed=1):
        ry = rx if ry is None else ry
        rz = rx if rz is None else rz
        m_ = 1 + ruis
        b = self.box(cx - rx * m_ - 1, cy - ry * m_ - 1, cz - rz * m_ - 1, cx + rx * m_ + 1, cy + ry * m_ + 1, cz + rz * m_ + 1)
        if not b:
            return
        sl, x, y, z = b
        dx, dy, dz = x + .5 - cx, y + .5 - cy, z + .5 - cz
        d = (dx / rx) ** 2 + (dy / ry) ** 2 + (dz / rz) ** 2
        if ruis:
            d = d * (1 + ruis * 2 * (vnoise3(x.astype(float), y.astype(float), z.astype(float), max(3, min(rx, ry) * .5), seed, 2)))
        m = d <= 1
        if hol:
            m &= (dx / max(.5, rx - hol)) ** 2 + (dy / max(.5, ry - hol)) ** 2 + (dz / max(.5, rz - hol)) ** 2 > 1
        if ymin is not None:
            m &= y >= ymin
        if ymax is not None:
            m &= y <= ymax
        self.put(sl, m, mat, x, y, z, keep)

    def buis(self, pts, r, mat, keep=False, plat=1.0):
        pts = np.asarray(pts, float)
        rr_ = np.full(len(pts), r, float) if np.ndim(r) == 0 else np.asarray(r, float)
        for i in range(len(pts) - 1):
            p0, p1, r0, r1 = pts[i], pts[i + 1], rr_[i], rr_[i + 1]
            rm = max(r0, r1) + 1
            lo, hi = np.minimum(p0, p1) - rm, np.maximum(p0, p1) + rm
            b = self.box(*lo, *hi)
            if not b:
                continue
            sl, x, y, z = b
            d = p1 - p0
            L2 = float(d @ d) or 1e-9
            t = np.clip(((x + .5 - p0[0]) * d[0] + (y + .5 - p0[1]) * d[1] + (z + .5 - p0[2]) * d[2]) / L2, 0, 1)
            dd = (x + .5 - p0[0] - t * d[0]) ** 2 + ((y + .5 - p0[1] - t * d[1]) / plat) ** 2 + (z + .5 - p0[2] - t * d[2]) ** 2
            self.put(sl, dd <= (r0 + (r1 - r0) * t) ** 2, mat, x, y, z, keep)

    def veld(self, x1, z1, x2, z2, topfn, mat, plaat=None, onder=None, dik=1, masker=None, keep=False):
        """Surface: topfn(x, z) -> height (top side). Fills dik blocks down (or down to onder(x, z)); half blocks with plaat."""
        b = self.box(x1, self.o[1], z1, x2, self.o[1] + self.s[1] - 1, z2)
        if not b:
            return
        sl, x, y, z = b
        X, Z = x[:, 0, :] + .5, z[:, 0, :] + .5
        h = np.asarray(topfn(X, Z), float)
        m0 = np.isfinite(h)
        if masker is not None:
            m0 &= masker(X, Z)
        h = np.where(m0, h, -1e6)
        hf = np.floor(h * 2 + 1e-6) / 2
        vol = np.floor(hf)
        lo = (np.asarray(onder(X, Z), float) if onder is not None else vol - dik)
        m = (y < vol[:, None, :]) & (y >= lo[:, None, :]) & m0[:, None, :]
        self.put(sl, m, mat, x, y, z, keep)
        if plaat:
            m = (y == vol[:, None, :]) & ((hf - vol)[:, None, :] > .25) & m0[:, None, :]
            self.put(sl, m, plaat, x, y, z, keep)

    # ---- lines: what the renders drew
    def lijn(self, p0, p1):
        """6-connected cells between two points: [(x, y, z, axis)]."""
        p0, p1 = np.asarray(p0, float), np.asarray(p1, float)
        n = max(1, int(np.abs(p1 - p0).sum() * 3))
        out, vor = [], None
        for i in range(n + 1):
            c = tuple(int(math.floor(q)) for q in p0 + (p1 - p0) * i / n)
            if c == vor:
                continue
            if vor is None:
                out.append(c + (None,))
            while vor is not None and vor != c:      # one axis at a time, the longest first
                d = [c[j] - vor[j] for j in range(3)]
                j = max(range(3), key=lambda q: abs(d[q]))
                vor = tuple(vor[q] + (int(math.copysign(1, d[q])) if q == j else 0) for q in range(3))
                out.append(vor + ("xyz"[j],))
            vor = c
        if out and out[0][3] is None:
            out[0] = out[0][:3] + (out[1][3] if len(out) > 1 else "y",)
        return out

    def balk(self, p0, p1, w, kleur, h=None, em=False, keep=True):
        b, soort = balkblok(kleur, w)
        for (x, y, z, as_) in self.lijn(p0, p1):
            if soort == "log":
                s = b + "[axis=%s]" % as_
            elif soort == "ketting":
                s = b + "[axis=%s,waterlogged=false]" % as_
            elif soort == "staaf":
                s = b + "[facing=%s]" % ({"x": "east", "y": "up", "z": "south"}[as_])
                if "lightning" in b:
                    s = s[:-1] + ",powered=false,waterlogged=false]"
            else:
                s = b
            self.zet(x, y, z, s, keep)

    def touw(self, p0, p1, zak=2.0, w=0.12, kleur=(96, 78, 56), n=None, ketting=False, keep=True, blok=None):
        """Sagging rope (guhs:vadstouw) or chain (iron_chain) as blocks; returns the curve points."""
        p0, p1 = np.asarray(p0, float), np.asarray(p1, float)
        L = np.linalg.norm(p1 - p0)
        n = n or max(3, int(L / 3))
        pts = [p0 + (p1 - p0) * (i / n) - np.array([0, zak * 4 * (i / n) * (1 - i / n), 0]) for i in range(n + 1)]
        b = blok or ("minecraft:iron_chain" if ketting or (isinstance(kleur, tuple) and max(kleur) - min(kleur) < 26) else "guhs:vadstouw")
        for i in range(n):
            for (x, y, z, as_) in self.lijn(pts[i], pts[i + 1]):
                self.zet(x, y, z, b + ("[axis=%s,waterlogged=false]" % as_ if "chain" in b else "[axis=%s]" % as_), keep)
        return pts

    def quad(self, *a, **k):
        self.getekend.append("quad")

    def quads(self, *a, **k):
        self.getekend.append("quads")

    def label(self, x, y, z, t):
        self.labels.append((x, y, z, t))

    # ---- lists for other slices
    def _w(self, x, y, z):
        return (math.floor(x) + self.d[0], math.floor(y) + self.d[1], math.floor(z) + self.d[2])

    def anker(self, id_, x, y, z, yaw=0, wat=""):
        """Anchor = the cell the feet stand in. yaw: 0 = looks south, 90 = west, 180 = north, 270 = east (Minecraft)."""
        self.ankers[id_] = dict(p=self._w(x, y, z), yaw=yaw, wat=wat)

    def deurregel(self, id_, x, y, z, wat):
        self.deuren.append(dict(id=id_, p=self._w(x, y, z), wat=wat))

    def figuur(self, soort, x, y, z, yaw=0, **k):
        self.figuren.append(dict(soort=soort, p=self._w(x, y, z), yaw=yaw, **k))

    def beweeg(self, wat, x, y, z, **k):
        self.beweging.append(dict(wat=wat, p=self._w(x, y, z), **k))

    def bord(self, x, y, z, regels, hout="spruce", rot=None, muur=None, kleur="black"):
        """Sign with text: rot 0..15 (standing, 0 = reads from the south) or muur = facing (hangs on the block behind it)."""
        r = (list(regels) + ["", "", "", ""])[:4]
        s = ("%s_wall_sign[facing=%s,waterlogged=false]" % (hout, muur)) if muur else "%s_sign[rotation=%d,waterlogged=false]" % (hout, rot or 0)
        self.zet(x, y, z, s)
        kant = {"messages": [{"text": t} for t in r], "color": kleur, "has_glowing_text": False}
        leeg = {"messages": [{"text": ""} for _ in range(4)], "color": "black", "has_glowing_text": False}
        self.be[self._w(x, y, z)] = {"id": "minecraft:sign", "is_waxed": True, "front_text": kant, "back_text": leeg}

    # ---- terrain
    def vul_kolommen(self, h, water=None, opp="grass_block[snowy=false]", onder="dirt", steen="stone", opp_ids=None, onder_ids=None):
        """Fill whole columns: h[i, k] = first free y (int array over the window); water = mask with the sea up to y 62."""
        h = np.asarray(h).astype(np.int32)
        y = np.arange(self.s[1], dtype=np.int32)[None, :, None] + self.o[1]
        H = h[:, None, :]
        self.v[np.broadcast_to(y < H, self.s)] = self.id(steen)
        m = np.broadcast_to((y < H) & (y >= H - 4), self.s)
        ids = onder_ids if onder_ids is not None else np.full(h.shape, self.id(onder), np.uint16)
        self.v[m] = np.broadcast_to(ids[:, None, :], self.s)[m]
        m = np.broadcast_to(y == H - 1, self.s)
        ids = opp_ids if opp_ids is not None else np.full(h.shape, self.id(opp), np.uint16)
        self.v[m] = np.broadcast_to(ids[:, None, :], self.s)[m]
        if water is not None:
            self.v[np.broadcast_to((y >= H) & (y <= ZEE) & np.asarray(water)[:, None, :], self.s)] = self.id(WATER)


Wereld = Venster


# ===================================================================================================== tiles
VOL_WOORD = ("_planks", "planken", "stone", "bricks", "stenen", "baksteen", "concrete", "terracotta", "wool", "_log", "_wood", "dirt", "grass_block",
             "sand", "gravel", "granite", "diorite", "andesite", "tuff", "calcite", "quartz", "deepslate", "basalt", "podzol", "mud", "clay",
             "pleister", "dakpan", "knuffelblok", "gatenkaas", "block", "copper", "packed", "cobble", "obsidian", "nylium", "bookshelf", "barrel",
             "tegel_", "crafting_table", "shroomlight", "melon", "pumpkin", "cartography", "smithing_table", "fletching", "loom", "furnace", "smoker")
NIET_VOL = ("_stairs", "_slab", "_wall", "_fence", "glass", "glas", "pane", "leaves", "carpet", "door", "pressure", "button", "sign", "trap", "plaat", "muur",
            "hek", "paal", "hoekje", "dak_half", "dak_kwart", "water", "honey_block", "slime", "barrier", "potted", "tapijt", "brewing", "grate",
            "bars", "chain", "lantern", "bulb", "stonecutter", "grindstone", "torch", "lightning", "redstone_wire", "head", "rod", "_rail",
            "farmland", "dirt_path", "soul_sand", "snow[", "_bed", "bell", "golem", "statue", "balk", "bord", "deur", "luik", "vw_", "vr_", "kussen",
            "dripstone", "campfire", "cauldron", "anvil", "stem", "mud[", "chorus", "flower", "tulip", "hopper", "lectern", "composter", "guh_")


def vol_blok(s):
    """Surely a full opaque cube? (conservative: unknown = no; used for hollowing and for support checks)"""
    n = naam(s).split("[")[0].split(":")[1]
    if any(k in n for k in NIET_VOL):
        return False
    return any(k in n for k in VOL_WOORD)


class Omzet:
    """Window palette -> global tile palette (26.1 names) + which states are full opaque cubes (for hollowing)."""

    def __init__(self, W):
        import blokken as B
        self.B = B
        self.pal = B.Palet()
        self.lut = np.zeros(len(W.pal), np.uint16)
        for i, s in enumerate(W.pal):
            if s.split("[")[0] not in ("minecraft:air", "minecraft:cave_air"):
                self.lut[i] = self.pal.id(s)
        self.op = np.array([i >= 2 and vol_blok(s) for i, s in enumerate(self.pal.lijst)], bool)


def hol(vol, op):
    """Remove blocks fully enclosed by opaque cubes (tile edges stay)."""
    occ = op[vol]
    inn = occ.copy()
    inn[0, :, :] = inn[-1, :, :] = False
    inn[:, 0, :] = inn[:, -1, :] = False
    inn[:, :, 0] = inn[:, :, -1] = False
    inn[1:-1, 1:-1, 1:-1] &= occ[:-2, 1:-1, 1:-1] & occ[2:, 1:-1, 1:-1] & occ[1:-1, :-2, 1:-1] & \
        occ[1:-1, 2:, 1:-1] & occ[1:-1, 1:-1, :-2] & occ[1:-1, 1:-1, 2:]
    vol = vol.copy()
    vol[inn] = 0
    return vol


def tegel(W, O, tx, tz):
    """Volume 64 x 320 x 64 of one world tile out of the window (parts outside the window stay empty)."""
    vol = np.zeros((T, HOOG, T), np.uint16)
    ox, oy, oz = W.o
    a, b = max(tx * T, ox), min(tx * T + T, ox + W.s[0])
    c, d = max(tz * T, oz), min(tz * T + T, oz + W.s[2])
    if a >= b or c >= d:
        return vol
    sub = W.v[a - ox:b - ox, :, c - oz:d - oz]
    vol[a - tx * T:b - tx * T, oy:oy + W.s[1], c - tz * T:d - tz * T] = O.lut[sub]
    return vol


def schrijf_tegel(O, vol, pad, be=None):
    import nbtsnel
    xs, ys, zs = np.nonzero(vol)
    ids = vol[xs, ys, zs]
    gebruikt, inv = np.unique(ids, return_inverse=True)
    palette = [O.B.splits(O.pal.lijst[i]) for i in gebruikt]
    return nbtsnel.schrijf(pad, (T, HOOG, T), palette, xs.astype(np.int32), ys.astype(np.int32), zs.astype(np.int32), inv.astype(np.int32), be or None)


def tegels_van(W):
    ox, oz = W.o[0], W.o[2]
    return [(tx, tz) for tx in range(ox // T, (ox + W.s[0] - 1) // T + 1) for tz in range(oz // T, (oz + W.s[2] - 1) // T + 1)]


def maak_tegels(W, map_, tegels=None, uithollen=True, na=True):
    """Write the tiles of the window into a folder. na = run the shared connection pass (verbind) on that folder."""
    os.makedirs(map_, exist_ok=True)
    O = Omzet(W)
    onb = O.B.controleer(O.pal)
    if onb:
        log("ONBEKENDE BLOKKEN:", onb)
    tot, uit = 0, []
    for (tx, tz) in tegels or tegels_van(W):
        vol = tegel(W, O, tx, tz)
        if not vol.any():
            continue
        be = {(x - tx * T, y, z - tz * T): n for (x, y, z), n in W.be.items() if x // T == tx and z // T == tz}
        for p in list(be):                       # a sign that was overwritten later
            if "sign" not in O.pal.lijst[vol[p]]:
                log("bord overschreven op", tx * T + p[0], p[1], tz * T + p[2])
                del be[p]
        if uithollen:
            vol = hol(vol, O.op)
        tot += schrijf_tegel(O, vol, os.path.join(map_, "t_%d_%d.nbt" % (tx, tz)), be)
        uit.append((tx, tz))
    log("%d tegels, %d blokken -> %s" % (len(uit), tot, map_))
    if na and uit:
        import verbind
        verbind.naloop(uit, map_, praat=False, werkers=2)
    return uit


def lijsten(W):
    return dict(ankers=W.ankers, deuren=W.deuren, vaandels=W.vaandels, figuren=W.figuren, beweging=W.beweging)


def schrijf_lijsten(W, pad):
    """Anchors, doors, banners, figures and moving things of a build as json (for poi8, beweging, wapen, verhaal)."""
    with open(pad, "w", encoding="utf-8", newline="") as f:
        json.dump(lijsten(W), f, ensure_ascii=False, indent=1, default=lambda q: q.item() if hasattr(q, "item") else str(q))
