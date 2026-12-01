"""Zone 9 "Het Opengeslagen Boek", helpers of the tales 01, 08, 09 and 10 (sprookje_*.py). Built on zone8/kit.

Every tale: bouw(W, x, y, z) with (x, y, z) = middle of the tale's circle, y = first free cell of the flat field (feet height).
Inside, everything is drawn in LOCAL coordinates (0, 0, 0 = that middle) on W.verschoven(x, y, z).
Anchor ids: z9_<tale>_<place>, place = the id of VERHAAL9.md without "z9_" (z9_01_vlechtje = the spot of npc z9_vlechtje).
anker_z9_... = no stand spot (a model, a camera point, the end of a path). W.beweging = what moves or is a special model (spelen9).
"""
import math
import os
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
KIT = os.path.join(HIER, "..", "zone8", "kit")
if KIT not in sys.path:
    sys.path.insert(0, KIT)
import adapter as A  # noqa: E402
import rvorm as F  # noqa: E402
import rbouw as B  # noqa: E402
import binnen as N  # noqa: E402
from adapter import Mix, hash3, vnoise, glad  # noqa: E402
from rvorm import trap, plaat, stam, luik, lantaarn, PI, BLAD, RICHT, TEGEN  # noqa: E402
from binnen import HANG, KETTING, VAT, KANDEL  # noqa: E402

WATER = "water[level=0]"
BEELD = os.path.abspath(os.path.join(HIER, "..", "..", "..", "..", "guhs_vw_tools", "z9_geb_beelden"))


def wplaat(n, t="top"):
    """Waterlogged slab (leaves and steps that lie in the water)."""
    return plaat(n, t).replace("waterlogged=false", "waterlogged=true")


# ---------------------------------------------------------------------------------------------------- water and plants
def vijver(W, cx, cz, rx, rz, peil=1, diep=4, seed=1, wob=.10, oever="moss_block", bodem=None, ruim=8, kuip="stone_bricks"):
    """Pond: water top block at y = -1 - peil (peil 0 = level with the field). Closed basin of kuip below. Returns binnen(x, z) (< 1 = water)."""
    bodem = bodem or Mix(("sand", 4), ("mud", 2), ("clay", 2), ("moss_block", 2), seed=seed, vlek=4)
    rng = np.random.RandomState(seed)
    fs = [(k + 2, rng.uniform(-1, 1) * wob, rng.uniform(0, 6.28)) for k in range(4)]
    sl, X, Y, Z = W.box(cx - rx - ruim, -diep - peil - 4, cz - rz - ruim, cx + rx + ruim, 12, cz + rz + ruim)
    dx, dz = X + .5 - cx, Z + .5 - cz
    a = np.arctan2(dz / rz, dx / rx)
    q = 1 + sum(h * np.sin(k * a + p) for k, h, p in fs)
    d = np.hypot(dx / rx, dz / rz) / q
    h = np.floor(-peil - 1 - (diep - 1) * np.clip(1 - d ** 2.2, 0, 1) ** .7)      # y of the first water cell - 1 = bottom
    in_ = d < 1
    W.put(sl, (d < 1.22) & (Y < 0) & (Y >= -diep - peil - 3), kuip, X, Y, Z, keep=True)
    W.put(sl, (d < 1.10) & (Y < h + 1) & (Y >= -diep - peil - 3), kuip, X, Y, Z)
    W.put(sl, (d >= 1) & (d < 1.16) & (Y < 0) & (Y >= -3), bodem, X, Y, Z)
    W.put(sl, in_ & (Y >= -peil), None, X, Y, Z)
    W.put(sl, in_ & (Y < -peil) & (Y >= h), WATER, X, Y, Z)
    W.put(sl, in_ & (Y < h) & (Y >= h - 2), bodem, X, Y, Z)
    if peil:                                              # a shallow edge, so that everybody gets out of the water
        W.put(sl, in_ & (d > .87) & (Y < -peil) & (Y >= -peil - 3), bodem, X, Y, Z)
    W.put(sl, (d >= 1) & (d < 1.14) & (Y == -1), oever, X, Y, Z)

    def binnen(px, pz):
        ddx, ddz = px - cx, pz - cz
        aa = np.arctan2(ddz / rz, ddx / rx)
        return np.hypot(ddx / rx, ddz / rz) / (1 + sum(hh * np.sin(k * aa + p) for k, hh, p in fs))
    return binnen


BLADMAT = Mix((plaat("guhs:campingmarkt_tentdoek_groen_plaat"), 4), (plaat("guhs:pleister_salie_plaat"), 1), seed=2, vlek=3)
BLADTOP = Mix((wplaat("guhs:campingmarkt_tentdoek_groen_plaat"), 4), (wplaat("guhs:pleister_salie_plaat"), 1), seed=2, vlek=3)
BLADVOL = Mix(("guhs:campingmarkt_tentdoek_groen", 5), ("guhs:pleister_salie", 1), ("moss_block", 1), seed=2, vlek=3)


def blad(W, cx, cz, r, hoek=.6, rand=False, inkeping=.22, top=False, y=-1, nerf=True):
    """Giant lily leaf of slabs: feet at -0.5 (top=False, water one lower) or at 0 (top=True, water level with the field); V notch at hoek."""
    sl, X, Y, Z = W.box(cx - r - 2, y, cz - r - 2, cx + r + 2, y, cz + r + 2)
    dx, dz = X + .5 - cx, Z + .5 - cz
    d = np.hypot(dx, dz)
    a = (np.arctan2(dz, dx) - hoek + PI) % (2 * PI) - PI
    ink = (np.abs(a) < inkeping * np.clip(d / r, .15, 1)) & (d > r * .25)
    in_ = (d <= r) & ~ink
    W.put(sl, in_, BLADTOP if top else BLADMAT, X, Y, Z)
    if nerf and r > 1.9:
        n = 9 if r > 4 else 6
        av = (a + PI) / (2 * PI) * n
        nr = np.abs(av - np.round(av)) * 2 * PI / n * d < (.55 if r > 4 else .42)
        W.put(sl, in_ & nr & (d < r * .93), (wplaat if top else plaat)("guhs:pleister_pistache_plaat", "top" if top else "bottom"), X, Y, Z)
    for q in range(1, 9):                                 # the stem
        if not W.get(cx, y - q, cz).startswith("minecraft:water"):
            break
        W.zet(cx, y - q, cz, "lime_concrete")
    if rand and r > 3:
        W.put(sl, in_ & (d > r - 1.0) & (np.abs(a) > .75), BLADVOL, X, Y, Z)


def dek(W, pts, breed, mat, pl, y0=None, hek=None, vul=None, vrij=3, keep=False):
    """Walkway of half steps along a polyline [(x, y, z)...] (feet heights); hek = railing block on both edges; vul = fill down to y."""
    P = np.asarray(pts, float)
    lo, hi = P.min(0) - breed - 2, P.max(0) + breed + 2
    X, Z = np.meshgrid(np.arange(math.floor(lo[0]), math.ceil(hi[0])) + .5, np.arange(math.floor(lo[2]), math.ceil(hi[2])) + .5, indexing="ij")
    D = np.full(X.shape, 1e9)
    H = np.zeros(X.shape)
    for p, q in zip(P[:-1], P[1:]):
        d = q - p
        l2 = d[0] ** 2 + d[2] ** 2
        t = np.clip(((X - p[0]) * d[0] + (Z - p[2]) * d[2]) / max(l2, 1e-9), 0, 1)
        e = np.hypot(X - p[0] - t * d[0], Z - p[2] - t * d[2])
        m = e < D - 1e-6
        D[m], H[m] = e[m], (p[1] + d[1] * t)[m]
    H = np.floor(H * 2 + .5) / 2
    uit = []
    for i, j in np.argwhere(D <= breed / 2):
        x, z, h = int(X[i, j] - .5), int(Z[i, j] - .5), H[i, j]
        v = int(math.floor(h))
        W.vul(x, v, z, x, v + vrij - 1, z, None)
        W.zet(x, v - 1, z, mat)
        if h - v > .25:
            W.zet(x, v, z, pl)
        if vul is not None:
            W.vul(x, vul, z, x, v - 2, z, mat)
        uit.append((x, z, h))
    if hek:
        for i, j in np.argwhere((D > breed / 2) & (D <= breed / 2 + 1.0)):
            x, z, v = int(X[i, j] - .5), int(Z[i, j] - .5), int(math.ceil(H[i, j]))
            if H[i, j] < .6:
                continue
            if W.leeg(x, v, z) and W.leeg(x, v - 1, z):
                W.zet(x, v - 1, z, mat)
                W.zet(x, v, z, hek)
                if vul is not None:
                    W.vul(x, vul, z, x, v - 2, z, mat, keep=True)
    return uit


def stand(W, x, z, y0=12):
    """First free cell above the highest block at or below y0 in a column."""
    y = y0
    while y > -40 and W.leeg(x, y - 1, z):
        y -= 1
    return y


def riet(W, x, y, z):
    W.zet(x, y, z, "guhs:bloesemmeertje_riet[half=lower]", keep=True)
    W.zet(x, y + 1, z, "guhs:bloesemmeertje_riet[half=upper]", keep=True)


def oever(W, binnen, cx, cz, rx, rz, n=100, seed=2, weg=lambda x, z: False, peil=1):
    """Reeds and flowers on the bank, lily pads on the edge of the water."""
    rng = np.random.RandomState(seed)
    for _ in range(n):
        a, q = rng.uniform(0, 2 * PI), rng.uniform(.60, 1.2)
        x, z = math.floor(cx + rx * q * math.cos(a)), math.floor(cz + rz * q * math.sin(a))
        if weg(x, z):
            continue
        d = float(binnen(x + .5, z + .5))
        if d < .97:
            if W.leeg(x, -peil, z) and W.get(x, -1 - peil, z).startswith("minecraft:water"):
                W.zet(x, -peil, z, "lily_pad" if rng.rand() < .7 else "guhs:guh_waterlelie")
        elif d > 1.0 and q > .9 and W.leeg(x, 0, z) and "moss_block" in W.get(x, -1, z):
            k = rng.rand()
            if k < .5:
                riet(W, x, 0, z)
            else:
                W.zet(x, 0, z, ("blue_orchid", "fern", "pink_tulip", "short_grass")[int(k * 40) % 4])


def struik(W, x, y, z, r=1.4, blad="azalea"):
    W.bol(x + .5, y + r * .3, z + .5, r, BLAD(blad), ry=r * .8, keep=True, ruis=.2, ymin=y)


def boom(W, x, z, soort="cherry", h=6, r=3.2, seed=1):
    F.boom(W, x, 0, z, soort, h, r, seed)


def lichtpaal(W, x, z, h=2, hout="cherry"):
    W.vul(x, 0, z, x, h - 1, z, hout + "_fence")
    W.zet(x, h, z, lantaarn())


# ---------------------------------------------------------------------------------------------------- a quarter turn
_DR = {"north": "west", "west": "south", "south": "east", "east": "north"}


def draai_staat(s):
    if "[" not in s:
        return s
    n, p = s[:-1].split("[")
    d = dict(q.split("=") for q in p.split(","))
    e = {}
    for k, w in d.items():
        e[_DR.get(k, k)] = _DR.get(w, w) if k == "facing" else {"x": "z", "z": "x"}.get(w, w) if k == "axis" else str((int(w) + 12) % 16) if k == "rotation" else w
    return n + "[" + ",".join("%s=%s" % q for q in e.items()) + "]"


def kwartslag(S, D, alleen_raak=True):
    """Paste window S (local, with spoor()) into D turned a quarter: north becomes west. Cell (x, y, z) -> (z, y, -x - 1)."""
    lut = np.array([D.id(draai_staat(s)) for s in S.pal], np.uint16)
    m = S._raak[0]
    ii, jj, kk = np.nonzero(m)
    x, y, z = ii + S.o[0], jj + S.o[1], kk + S.o[2]
    a, b, c = z - D.o[0], y - D.o[1], -x - 1 - D.o[2]
    ok = (a >= 0) & (a < D.s[0]) & (b >= 0) & (b < D.s[1]) & (c >= 0) & (c < D.s[2])
    D.v[a[ok], b[ok], c[ok]] = lut[S.v[ii[ok], jj[ok], kk[ok]]]
    if D._raak[0] is not None:
        D._raak[0][a[ok], b[ok], c[ok]] = True

    def p(q):
        return (q[2] + D.d[0], q[1] + D.d[1], -q[0] - 1 + D.d[2])
    for k, n in S.be.items():
        D.be[p(k)] = n
    for k, n in S.ankers.items():
        D.ankers[k] = dict(p=p(n["p"]), yaw=(n["yaw"] + 270) % 360, wat=n["wat"])
    for k in ("deuren", "vaandels", "figuren", "beweging"):
        for n in getattr(S, k):
            e = dict(n, p=p(n["p"]))
            if "yaw" in e:
                e["yaw"] = (e["yaw"] + 270) % 360
            if "naar" in e:
                e["naar"] = p(e["naar"])
            for b in ("baan", "scharnier"):
                if b in e:
                    e[b] = [[q[2] + D.d[0], q[1] + D.d[1], -q[0] + D.d[2]] for q in e[b]]
            getattr(D, k).append(e)


def baan(W, pts):
    """A moving line in world coordinates (for W.beweeg(..., baan=...))."""
    return [[round(float(p[i]) + W.d[i], 2) for i in range(3)] for p in pts]


def vlak_cirkel(X, Z, h, water, x, y, z, r):
    """Field: flat at y (feet) within r of (x, z); water stays as it is elsewhere."""
    m = np.hypot(X - x, Z - z) < r
    return np.where(m, y, h), np.asarray(water) & ~m


# ---------------------------------------------------------------------------------------------------- paper scenery (as boek2/decor9.py)
class Plaat:
    """Cut-out drawing of blocks: x to the right, y UP from 0 (copy of renders-sprookjes/_bron/z9kit.Plaat)."""

    def __init__(self, b, h):
        from PIL import Image, ImageDraw
        self.b, self.h = b, h
        self.im = Image.new("L", (b, h), 0)
        self.d = ImageDraw.Draw(self.im)
        self.mat = [None]

    def k(self, m):
        if m not in self.mat:
            self.mat.append(m)
        return self.mat.index(m)

    def veel(self, pts, m):
        self.d.polygon([(p[0], self.h - 1 - p[1]) for p in pts], fill=self.k(m) if m else 0)
        return self

    def rond(self, cx, cy, rx, m, ry=None):
        ry = ry or rx
        self.d.ellipse((cx - rx, self.h - 1 - cy - ry, cx + rx, self.h - 1 - cy + ry), fill=self.k(m) if m else 0)
        return self

    def vak(self, x0, y0, x1, y1, m):
        self.d.rectangle((x0, self.h - 1 - y1, x1, self.h - 1 - y0), fill=self.k(m) if m else 0)
        return self

    def boom(self, x, h, r, m, st="spruce_planks"):
        self.vak(x - max(1, r // 4), 0, x + max(0, r // 4 - 1), h, st)
        return self.rond(x, h, r, m, int(r * 1.05))

    def heuvels(self, m, hs, stap):
        return self.veel([(0, 0)] + [(k * stap, h) for k, h in enumerate(hs)] + [(self.b - 1, hs[-1]), (self.b - 1, 0)], m)

    def raster(self):
        a = np.flipud(np.asarray(self.im)).T.copy()
        q = np.pad(a > 0, 1)
        dil = q.copy()
        for (i, j) in ((1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (-1, 1), (1, -1), (-1, -1)):
            dil |= np.roll(np.roll(q, i, 0), j, 1)
        return a, dil[:, 1:] & ~q[:, 1:]


def _paneel(xc, R, pan=8):
    return int(round(-math.sqrt(max(1.0, R * R - min(R * .97, abs(xc)) ** 2))))


def boog(W, p, R, pan=8, rand="white_concrete", dik=2, steun=99):
    """Plate in straight panels on a circle of radius R round the middle (north side), bottom row in the field; only into air."""
    a, buiten = p.raster()
    ox, vorig = -(p.b // 2), None
    for i in range(-1, p.b + 1):
        zz = _paneel((math.floor((i - p.b / 2) / pan) + .5) * pan, R)
        kol = a[i] if 0 <= i < p.b else np.zeros(p.h, a.dtype)
        rk = buiten[i + 1]
        z0, z1 = zz - dik + 1, zz
        if vorig is not None and vorig != zz:
            z0, z1 = min(z0, vorig), max(z1, min(vorig, zz + 6)) if vorig > zz else z1
        for j in range(p.h + 1):
            c = kol[j] if j < p.h else 0
            m = p.mat[c] if c else (rand if (j < rk.shape[0] and rk[j]) else None)
            if m:
                for z in range(z0, z1 + 1):
                    W.zet(ox + i, j - 1, z, m, keep=j > 0)
        vorig = zz
    for f_ in (.2, .5, .8):                               # cardboard props
        i = int(p.b * f_)
        k = np.nonzero(a[i])[0]
        if len(k):
            zz = _paneel((math.floor((i - p.b / 2) / pan) + .5) * pan, R)
            hh = int(min(k.max() * .5, 12))
            for d_ in range(1, min(steun, hh // 2) + 1):
                for j in range(0, hh - 2 * d_ + 1):
                    W.zet(ox + i, j - 1, zz - dik + 1 - d_, rand, keep=True)


def klap(W, tale, deel, p_b, R, x0, x1, y0, hoog, soort):
    """A part that opens per player: hinge line (bottom edge, west - east end) on the back of the plate; NOT drawn in blocks."""
    ox = -(p_b // 2)
    zz = [_paneel((math.floor((x - p_b / 2) / 8) + .5) * 8, R) - 2 for x in (x0, x1)]
    a, b = (ox + x0, y0 - 1, zz[0]), (ox + x1 + 1, y0 - 1, zz[1])
    W.beweeg("decor", *a, tale=tale, deel=deel, soort=soort, hoog=hoog, breed=x1 - x0 + 1, scharnier=baan(W, [a, b]),
             wat2="lies flat behind the plate (2 degrees), stands up (90) after the slotregel; about the bottom edge")


# ---------------------------------------------------------------------------------------------------- trying out
def proefland(doos, diep=30, hoog=60, y=84):
    """Test window: a flat field (grass) with the circle's box in the middle; world = local + (0, y, 0)."""
    x1, z1, x2, z2 = doos
    W = A.Venster(x1 - 10, z1 - 10, x2 + 11, z2 + 11, y - diep - 6, y + hoog)
    h = np.full((W.s[0], W.s[2]), y)
    W.vul_kolommen(h, None)
    W.spoor()
    return W


def proef(mod, naam, starts, shots, y=84):
    """python sprookje_xx.py [keur] [foto] [klad] [tegels] [shot names]"""
    import keuring
    arg = [a for a in sys.argv[1:]]
    W = proefland(mod.DOOS, getattr(mod, "DIEP", 30), getattr(mod, "HOOG", 60), y)
    mod.bouw(W, 0, y, 0)
    A.log(naam, "gebouwd, palet", len(W.pal), "cellen", int(W._raak[0].sum()), "ankers", len(W.ankers))
    r = np.argwhere(W._raak[0])
    lo, hi = r.min(0) + W.o, r.max(0) + W.o
    d = np.hypot(r[:, 0] + W.o[0] + .5, r[:, 2] + W.o[2] + .5)
    A.log("voetafdruk x %d..%d z %d..%d y %d..%d (veld %d), straal %.1f" % (lo[0], hi[0], lo[2], hi[2], lo[1], hi[1], y, d.max()))
    for k in ("slotbord", "decor"):
        if not any(q.startswith("z9_") and q.endswith("_" + k) for q in W.ankers):
            A.log("MIST anker", k)
    onb = [s for s in W.pal if not A.bestaat(s)]
    if onb:
        A.log("ONBEKEND", onb)
    if "keur" in arg or not arg:
        R = keuring.keur(W, [(a, y + b, c) for a, b, c in starts], ankers={k: v for k, v in W.ankers.items() if not k.endswith(("_decor", "_slotbord"))}, los_min=1, log=lambda *q: None if "lily_pad" in str(q) or "waterlelie" in str(q) else print(*q))
        keuring.water_open(W)
        A.log("sprongen van 1 blok in het bereikte deel (natuur/spel):", R["springen"])
    if "tegels" in arg:
        uit = os.path.join(os.environ["Z9UIT"], naam)
        A.maak_tegels(W, uit)
        A.schrijf_lijsten(W, uit + ".json")
    if "foto" in arg:
        import opname
        for i, s in enumerate(W.pal):           # (no model in the ray tracer)
            if s.split("[")[0] in ("minecraft:barrier", "minecraft:light"):
                W.pal[i] = "minecraft:air"
        keus = [a for a in arg if a in [s["naam"] for s in shots]]
        sh = [dict(s, naam=naam + "_" + s["naam"], pos=(s["pos"][0], s["pos"][1] + y, s["pos"][2]), kijk=(s["kijk"][0], s["kijk"][1] + y, s["kijk"][2])) for s in shots if not keus or s["naam"] in keus]
        opname.foto(W, sh, uit=BEELD, klad="klad" in arg, b=1800, h=1012, spp=18, threads=4, licht=dict(zon=(-.45, .60, .62), zonkl=(1.15, 1.04, .86), amb=(.70, .71, .75)))
    return W
