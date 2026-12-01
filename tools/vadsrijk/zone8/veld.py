"""Zone 8 Het Ridderrijk: Het Grote Toernooiveld "Het Klavertje" (slice veld) + the small tools the other veld modules share.

Design: renders-ridders/RENDERS_RIDDERS.md "versie 2", toernooiveld_b2.png, zone8/SPELEN.md 2-5 and 10-11.

HOW THE WORLD SLICE USES THE VELD MODULES (veld, ruine, driesprong, zwaard, pension, buitenposten, vijfde_burcht):
  1. heights, before the land is filled (pure functions of x and z, so quadrants agree):
         G = veld.Grond(X, Z, h)                 # X, Z = column centres (+.5), h = first air y (float)
         for m in veld.modules(): m.grond(G)     # fixed order: veld first
         -> G.h, G.mat (codes of veld.MAT; 0 = your own ground), G.vrij (no trees/plants), G.water (-99 or water level)
     (stand-alone: veld.leg(W, G) writes exactly that ground into a world object)
  2. after the land is filled:  m.bouw(W, x, y, z)  with (x, y, z) = m.PLEK (the defaults).
  3. spots: m.ankers(x, y, z) -> {poi-id: (x, y, z)}: the block a player/npc STANDS in (feet), block or prop spots start with anker_.
bouw() also puts the same spots in W.ankers. Signs are in W.be (kit/adapter.py).
"""
import json
import math
import os
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.environ.get("Z8_KIT") or os.path.join(HIER, "kit"))
if HIER not in sys.path:
    sys.path.append(HIER)

import rvorm as F  # noqa: E402
import rbouw as B  # noqa: E402
from rkit import Mix, hash3, vnoise  # noqa: E402
from rvorm import trap, plaat, stam, luik, lantaarn, BLAD, PI  # noqa: E402

PLEK = (5180, 64, -405)
CX, CZ = 5180, -405
G0 = 68                                   # the flat land around the field
VL = 64                                   # arena floor (first air)
ORDES = ("das", "beer", "hert", "zwaan")
WOL = {"beer": ("red_wool", "yellow_wool"), "zwaan": ("blue_wool", "white_wool"), "hert": ("green_wool", "orange_wool"),
       "das": ("black_wool", "white_wool"), "mol": ("purple_wool", "pink_wool")}
ZAND = Mix(("packed_mud", 46), ("coarse_dirt", 14), ("rooted_dirt", 8), seed=4, vlek=4)
HOUT = Mix(("spruce_planks", 4), ("oak_planks", 2), seed=3)
TOREN = Mix(("spruce_planks", 4), ("stripped_spruce_log[axis=y]", 2), ("dark_oak_planks", 1), seed=2)
TON = "barrel[facing=up,open=false]"
HEK = "spruce_fence"


# =============================================================================================================================
# shared tools
# =============================================================================================================================
def glad(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


MAT = {1: ("rots", None),                                    # the world's own rock
       3: (F.PAD, "mud_brick_slab[type=bottom,waterlogged=false]"),           # road: half steps
       4: (ZAND, "mud_brick_slab[type=bottom,waterlogged=false]"),            # arena sand
       5: (Mix(("cobblestone", 3), ("andesite", 2), ("packed_mud", 2), ("gravel", 1), seed=3), "cobblestone_slab[type=bottom,waterlogged=false]"),
       6: ("grass_block[snowy=false]", None),
       7: (Mix(("coarse_dirt", 5), ("rooted_dirt", 4), ("dirt", 3), ("grass_block[snowy=false]", 2), seed=7, vlek=3), None),   # mole hill
       8: (Mix(("calcite", 3), ("diorite", 1), seed=3), "diorite_slab[type=bottom,waterlogged=false]"),
       9: (Mix(("mossy_cobblestone", 3), ("grass_block[snowy=false]", 4), ("stone_bricks", 2), seed=2), "mossy_cobblestone_slab[type=bottom,waterlogged=false]")}


class Grond:
    """Heights and ground of a window of columns."""

    def __init__(self, X, Z, h):
        self.X, self.Z = np.asarray(X, float), np.asarray(Z, float)
        self.h = np.array(h, float)
        self.mat = np.zeros(self.h.shape, np.int8)
        self.vrij = np.zeros(self.h.shape, bool)
        self.water = np.full(self.h.shape, -99)

    def vlak(self, cx, cz, r, y, uit=20, mat=None, ruis=1.2, vrij=3):
        """Round level pad of radius r at y, running out over uit blocks."""
        d = np.hypot(self.X - cx - .5, self.Z - cz - .5) + (ruis * vnoise(self.X, self.Z, 14, 33) if ruis else 0)
        self.h = np.where(d < r + uit, np.where(d < r, y, self.h + (y - self.h) * (1 - glad(r, r + uit, d))), self.h)
        self.vrij |= d < r + vrij
        if mat is not None:
            self.mat[d < r] = mat
        return d

    def lijn(self, pts):
        """Distance to a polyline [(x, z, ...)] and the point parameter (index + t)."""
        D, T = np.full(self.h.shape, 1e9), np.zeros(self.h.shape)
        P = np.asarray(pts, float)
        for i in range(len(P) - 1):
            a, d = P[i, :2], P[i + 1, :2] - P[i, :2]
            t = np.clip(((self.X - a[0]) * d[0] + (self.Z - a[1]) * d[1]) / max(1e-9, d @ d), 0, 1)
            q = np.hypot(self.X - a[0] - t * d[0], self.Z - a[1] - t * d[1])
            m = q < D
            D[m], T[m] = q[m], (i + t)[m]
        return D, T

    def pad(self, pts, breed=3, zijde=7, mat=3, alleen_mat=False):
        """Road along [(x, z, y)] (y = walk height, straight between the points): half steps come from the fill."""
        P = np.asarray(pts, float)
        D, T = self.lijn(P)
        kern = D < breed / 2 + .35 + .35 * vnoise(self.X, self.Z, 6, 4)
        if not alleen_mat:
            hh = np.interp(T, np.arange(len(P)), P[:, 2])
            f = 1 - glad(breed / 2 + .8, breed / 2 + zijde, D)
            self.h = np.where(D < breed / 2 + zijde, self.h + (hh - self.h) * f, self.h)
            self.h = np.where(kern, hh, self.h)
        self.mat[kern] = mat
        self.vrij |= D < breed / 2 + 2


def top_van(G):
    """(first air y, slab on top?) per column, exactly as leg() fills it."""
    hf = np.floor(G.h * 2 + 1e-6) / 2
    heeft = np.isin(G.mat, [k for k, v in MAT.items() if v[1]])
    top = np.where(heeft, np.floor(hf), np.floor(G.h + .5)).astype(int)
    return top, heeft & ((hf - np.floor(hf)) > .25)


def leg(W, G, diep=14, hoog=24, masker=None):
    """Write the ground of G into W (columns from top - diep, air up to top + hoog). Only where G.mat or the mask says so."""
    top, half = top_van(G)
    m0 = np.ones(G.h.shape, bool) if masker is None else masker
    xi, zi = np.floor(G.X).astype(int), np.floor(G.Z).astype(int)
    b = W.box(xi.min(), int(top[m0].min()) - diep, zi.min(), xi.max(), int(top[m0].max()) + hoog, zi.max())
    if not b:
        return
    sl, x, y, z = b
    i0, k0 = sl[0].start + W.o[0] - xi.min(), sl[2].start + W.o[2] - zi.min()
    ii, kk = slice(i0, i0 + x.shape[0]), slice(k0, k0 + x.shape[2])
    t, hf, mt, mm = (a[ii, kk][:, None, :] for a in (top, half, G.mat, m0))
    W.put(sl, mm & (y >= t) & (y < t + hoog), None, x, y, z)
    W.put(sl, mm & (y < t - 3) & (y >= t - diep), F.ROTS, x, y, z)
    W.put(sl, mm & (y < t - 1) & (y >= t - 3), "dirt", x, y, z)
    W.put(sl, mm & (y == t - 1), "grass_block[snowy=false]", x, y, z)
    for k, (mat, pl) in MAT.items():
        if mat == "rots":
            mat = F.ROTS
        W.put(sl, mm & (y == t - 1) & (mt == k), mat, x, y, z)
        if pl:
            W.put(sl, mm & (y == t) & (mt == k) & hf, pl, x, y, z)


def modules():
    import ruine, driesprong, zwaard, pension, buitenposten, vijfde_burcht
    return [sys.modules[__name__], ruine, driesprong, zwaard, pension, buitenposten, vijfde_burcht]


def bord(W, x, y, z, regels, facing="south", hout="spruce", kleur="black"):
    """Wall sign with plain Dutch text that looks to facing."""
    W.bord(x, y, z, regels, hout=hout, muur=facing, kleur=kleur)


def zet_ankers(W, A):
    """The spots also go into the window's own list (W.ankers), like the castles do."""
    for k, (x, y, z) in A.items():
        W.anker(k, x, y, z)


def vlag(W, x, y, z, h, orde, kant="east", hek="spruce_fence", w=2):
    """Pole with a pennant of wool; first block at y."""
    a, b = WOL[orde]
    dx, dz = F.RICHT[kant]
    W.vul(x, y, z, x, y + h - 1, z, hek)
    for k in range(1, w + 1):
        W.zet(x + dx * k, y + h - 1, z + dz * k, a)
    for k in range(1, w):
        W.zet(x + dx * k, y + h - 2, z + dz * k, b)
    W.zet(x, y + h, z, "gold_block" if w > 2 else lantaarn())


def banier(W, x, y, z, facing, orde, k=0):
    W.zet(x, y, z, "%s_wall_banner[facing=%s]" % (WOL[orde][k].replace("_wool", ""), facing))


def wentel(W, cx, cz, r0, r1, y0, y1, hoek0, rond, mat, pl, dik=1, leuning=None, rand=None, binnen=None, vrij=3):
    """Spiral stairs in half steps (slabs) with a railing; hoek0/rond in radians, y0/y1 = walk heights."""
    b = W.box(cx - r1 - 2, y0 - 3, cz - r1 - 2, cx + r1 + 2, y1 + 4, cz + r1 + 2)
    if not b:
        return
    sl, x, y, z = b
    dx, dz = x + .5 - cx, z + .5 - cz
    d = np.hypot(dx, dz)
    sg = 1 if rond > 0 else -1
    a = ((np.arctan2(dz, dx) - hoek0) * sg) % (2 * PI)
    for k in range(int(abs(rond) / (2 * PI)) + 1):
        t = (a + k * 2 * PI) / abs(rond)
        in_ = (t >= 0) & (t <= 1)
        hh = np.floor((y0 + (y1 - y0) * t) * 2 + 1e-6) / 2
        vol = np.floor(hh)
        ok = in_ & (d >= r0) & (d <= r1)
        W.put(sl, ok & (y >= hh) & (y < hh + vrij), None, x, y, z)
        W.put(sl, ok & (y < vol) & (y >= vol - dik), mat, x, y, z)
        W.put(sl, ok & (y == vol) & (hh - vol > .25), pl, x, y, z)
        for (q0, q1, aan) in ((r1, r1 + 1.05, leuning), (r0 - 1.05, r0, binnen)):
            if aan:
                re = in_ & (d > q0) & (d <= q1) if q0 >= r1 else in_ & (d >= q0) & (d < q1)
                W.put(sl, re & (y == vol - 1), rand or mat, x, y, z, keep=True)
                W.put(sl, re & (y == vol), aan, x, y, z, keep=True)


def paal(W, x, y0, y1, z, blok="stripped_spruce_log[axis=y]"):
    W.vul(x, y0, z, x, y1, z, blok)


def lijnblok(W, p0, p1, y, blok, keep=True):
    """Straight 4-connected row of blocks from p0 to p1 (x, z) at height y."""
    x0, z0, x1, z1 = int(math.floor(p0[0])), int(math.floor(p0[1])), int(math.floor(p1[0])), int(math.floor(p1[1]))
    n = max(abs(x1 - x0), abs(z1 - z0), 1)
    px, pz = x0, z0
    W.zet(px, y, pz, blok, keep=keep)
    for k in range(1, n + 1):
        qx, qz = int(round(x0 + (x1 - x0) * k / n)), int(round(z0 + (z1 - z0) * k / n))
        if qx != px and qz != pz:
            W.zet(qx, y, pz, blok, keep=keep)
        W.zet(qx, y, qz, blok, keep=keep)
        px, pz = qx, qz


def tafel(W, x, y, z, blok="spruce_fence", kleed="white_carpet"):
    W.zet(x, y, z, blok)
    W.zet(x, y + 1, z, kleed)


def tent(W, cx, cz, y, r, h, orde, deur="south", wand=3, inboedel=True):
    """Round striped tournament tent with a cone roof, a doorway and a little furniture."""
    kl = WOL[orde]
    n = max(8, int(round(2 * PI * r / 2.2)) // 2 * 2)

    def streep(a_, b_):
        ia, ib = W.id(a_), W.id(b_)

        def f(x, y_, z):
            t = np.floor((np.arctan2(z + .5 - cz - .5, x + .5 - cx - .5) / (2 * PI) + .5) * n) % 2
            return np.where(t < 1, ia, ib).astype(np.uint16)
        return f
    W.omw(cx + .5, cz + .5, y - 1, [r], Mix(("grass_block[snowy=false]", 2), ("coarse_dirt", 1), seed=2))
    W.omw(cx + .5, cz + .5, y, [r + 1.5] * (wand + h), None)
    W.omw(cx + .5, cz + .5, y, [r] * wand, streep(*kl), hol=1.2)
    W.omw(cx + .5, cz + .5, y + wand, [r + 1.2] + [max(.5, (r + .8) * (1 - (k + 1) / h) ** 1.35) for k in range(int(h) - 1)], streep(kl[1], kl[0]), hol=1.6)
    W.vul(cx, y, cz, cx, y + wand + h - 2, cz, "stripped_spruce_log[axis=y]")
    dx, dz = F.RICHT[deur]
    for s in (-1, 0, 1) if r >= 5 else (-1, 0):
        px, pz = cx + dx * (r - 1) + (s if dz else 0), cz + dz * (r - 1) + (s if dx else 0)
        W.vul(px, y, pz, px + dx * 2, y + 2, pz + dz * 2, None)
    vlag(W, cx, y + wand + h - 1, cz, 3, orde)
    if inboedel:
        q = int(r) - 2
        W.zet(cx - dx * q - dz, y, cz - dz * q - dx, TON)
        W.zet(cx - dx * q, y, cz - dz * q, "hay_block[axis=x]")
        W.zet(cx - dx * q, y + 1, cz - dz * q, kl[0].replace("wool", "carpet"))
        W.zet(cx - dx * q + dz, y, cz - dz * q + dx, "crafting_table")
        W.zet(cx - dx, y + 2, cz - dz, "lantern[hanging=true,waterlogged=false]") if wand < 3 else None
        W.zet(cx + dz, y + 2, cz + dx, "wall_torch[facing=%s]" % {(1, 0): "east", (-1, 0): "west", (0, 1): "south", (0, -1): "north"}[(dz, dx)])


def slinger(W, x0, z0, x1, z1, y, blok="guhs:vlaggetjes"):
    """Garland between two posts (straight along x or z)."""
    if z0 == z1:
        for x in range(min(x0, x1) + 1, max(x0, x1)):
            W.zet(x, y, z0, blok + "[axis=x]", keep=True)
    else:
        for z in range(min(z0, z1) + 1, max(z0, z1)):
            W.zet(x0, y, z, blok + "[axis=z]", keep=True)


# =============================================================================================================================
# the soapbox track (renders-ridders/_bron/baan2.py): only straight pieces and arcs of a known radius
# =============================================================================================================================
TX, TZ = 5180.5, -536.5
Y0, Y1 = 113.0, 71.0
STAP = 1.5
BREED = 7
RONDE, R_TOREN, FINISH = 1.36, 18.0, 24
CMDS = [("L", 62), ("B", 40, 36.87), ("B", 40, -36.87), ("L", 17.5), ("B", 34, -90), ("B", 34, -68), ("B", 36, 68), ("L", 84)]
_LIJN = None


def _schildpad(x, z, h, cmds):
    P = [(x, z)]
    for c in cmds:
        if c[0] == "L":
            n = max(1, int(round(c[1] / STAP)))
            d = c[1] / n
            for _ in range(n):
                x, z = x + d * math.cos(math.radians(h)), z + d * math.sin(math.radians(h))
                P.append((x, z))
        else:
            r, g = c[1], c[2]
            s = 1 if g > 0 else -1
            mx, mz = x - s * r * math.sin(math.radians(h)), z + s * r * math.cos(math.radians(h))
            a0 = math.degrees(math.atan2(z - mz, x - mx))
            n = max(2, int(round(math.radians(abs(g)) * r / STAP)))
            for k in range(1, n + 1):
                a = math.radians(a0 + g * k / n)
                P.append((mx + r * math.cos(a), mz + r * math.sin(a)))
            x, z = P[-1]
            h += g
    return np.array(P), h


def lijn():
    """(points (n, 3): x, y, z; distance along) of the middle line; y = the real (smooth) height."""
    global _LIJN
    if _LIJN is None:
        n = int(2 * math.pi * R_TOREN * RONDE / STAP)
        a = np.radians(np.linspace(180 + 360 * RONDE, 180, n + 1))
        P = np.stack([TX + R_TOREN * np.cos(a), TZ + R_TOREN * np.sin(a)], 1)
        Q, _ = _schildpad(P[-1, 0], P[-1, 1], 90.0, CMDS)
        P = np.concatenate([P, Q[1:]])
        s = np.concatenate([[0], np.cumsum(np.hypot(*np.diff(P, axis=0).T))])
        g = np.clip((s - 8) / (s[-1] - FINISH - 8), 0, 1)
        y = Y0 - (Y0 - Y1) * (g + .035 * np.sin(2 * np.pi * 3 * g) / 3)
        _LIJN = (np.stack([P[:, 0], y, P[:, 1]], 1), s)
    return _LIJN


def meet():
    P, s = lijn()
    d = np.diff(P, axis=0)
    ds = np.hypot(d[:, 0], d[:, 2])
    hk = np.unwrap(np.arctan2(d[:, 2], d[:, 0]))
    R = 1 / np.maximum(np.abs(np.diff(hk)) / ((ds[1:] + ds[:-1]) / 2), 1e-6)
    hel = np.abs(d[:, 1]) / ds
    return dict(lengte=round(float(s[-1]), 1), kleinste_straal=round(float(R.min()), 2), breedte=BREED,
                daling=round(float(P[0, 1] - P[-1, 1]), 1), gemiddeld_pct=round(float((P[0, 1] - P[-1, 1]) / s[-1] * 100), 2),
                steilst_pct=round(float(hel.max() * 100), 2), start=[round(float(v), 2) for v in P[0]], finish=[round(float(v), 2) for v in P[-1]])


def schrijf_baan(pad=None):
    """zeepkistbaan.json: the rail for the race (slice rijden)."""
    P, s = lijn()
    d = np.gradient(P[:, [0, 2]], axis=0)
    poorten = [int(np.searchsorted(s, s[-1] * f)) for f in (.16, .33, .5, .67, .84)]
    boog = len(P) - 14
    data = dict(naam="De Glibberberg", meting=meet(),
                uitleg="punten: [x, y, z, s, koers]; x/z/y = middellijn van de baan (y = vloer, glad; de blokken volgen in halve stapjes), s = afstand, "
                       "koers = graden (0 = +x, 90 = +z). breedte = vrije breedte tussen de strobalen. poorten/finish/start = index in punten.",
                breedte=BREED, start=4, finish=boog, poorten=poorten, schuimbad=[round(float(P[-1, 0]) + 9, 2), Y1, round(float(P[-1, 2]), 2)],
                punten=[[round(float(p[0]), 3), round(float(p[1]), 3), round(float(p[2]), 3), round(float(a), 3), round(math.degrees(math.atan2(q[1], q[0])), 2)] for p, a, q in zip(P, s, d)])
    pad = pad or os.path.join(HIER, "zeepkistbaan.json")
    with open(pad, "w", encoding="utf-8", newline="\n") as f:
        kop = {k: v for k, v in data.items() if k != "punten"}
        f.write(json.dumps(kop, ensure_ascii=False, indent=1)[:-2] + ',\n "punten": [\n' + ",\n".join("  " + json.dumps(p) for p in data["punten"]) + "\n ]\n}\n")
    return pad


def _bij_baan(X, Z, stap=2):
    """(distance to the track's middle line, its height there) for columns; the LOWEST piece within reach wins where it crosses itself."""
    P, _ = lijn()
    D, H = np.full(np.shape(X), 1e9), np.zeros(np.shape(X))
    for i in range(0, len(P) - 1):
        a, d = P[i], P[i + 1] - P[i]
        t = np.clip(((X - a[0]) * d[0] + (Z - a[2]) * d[2]) / (d[0] ** 2 + d[2] ** 2), 0, 1)
        q = np.hypot(X - a[0] - t * d[0], Z - a[2] - t * d[2])
        m = q < D - 1e-9
        D, H = np.where(m, q, D), np.where(m, a[1] + d[1] * t, H)
    return D, H


# =============================================================================================================================
# ground of the field
# =============================================================================================================================
HOEK = {"das": 45, "beer": 135, "hert": 225, "zwaan": 315}
RR = {"das": 34, "beer": 52, "hert": 34, "zwaan": 34}
DD = {"das": 52, "beer": 76, "hert": 52, "zwaan": 52}
ARENA = {o: (CX + DD[o] * 1.22 * math.cos(math.radians(HOEK[o])), CZ + DD[o] * math.sin(math.radians(HOEK[o])), RR[o]) for o in HOEK}
BEERT = (5052, 72, -375)                     # the Bear's tower (pad)
HERTB = (5091, -486)                         # the Deer's giant tree
HERTB_Y = 74
DAST = (5266, -327)                          # the Badger's towers
DAST_Y = 73
FIN = (5338, 71, -419)                       # foam bath
NOORDWEG = [(5180, -497), (5194, -517), (5206, -539), (5198, -567), (5180, -597)]


def wegprofiel(u, noord=False):
    """Walk height of an access road at distance u from the cake: 64 -> 74 (u 34-92), over the rim, down to 68."""
    op = VL + np.clip((u - 34) / 58.0, 0, 1) * 10
    return op - 6 * glad(92, 132, u) if noord else op - 6 * glad(112, 160, u)


def arenaveld(X, Z):
    sm = np.hypot(X - CX, Z - CZ) - 30
    for (x, z, r) in ARENA.values():
        sm = np.minimum(sm, np.hypot(X - x, Z - z) - r)
    return sm


def grond(G):
    X, Z = G.X, G.Z
    q = np.hypot((X - CX) / 1.3, Z - CZ)
    if q.min() > 215:
        return
    G.h = np.where(q < 200, G0 + (G.h - G0) * glad(140, 200, q), G.h)
    G.vrij |= q < 112
    sm = arenaveld(X, Z)
    h = G.h
    h = np.where(sm < 22, np.where(sm < 0, VL, np.minimum(G0 + 8, VL + np.floor(np.maximum(0, sm) / 2.0))), h)
    h = np.where((sm >= 22) & (sm < 60), h + (G0 + 7 - h) * (1 - glad(22, 60, sm)), h)
    G.vrij |= sm < 40
    G.mat[(sm >= 0) & (sm < 24)] = 6
    G.mat[sm < 0] = 4
    # the four access roads: up out of the bowl in half steps, grass terraces beside them
    for (dx, dz) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        br = np.abs((X - CX - .5) * dz + (Z - CZ - .5) * dx)
        u = (X - CX - .5) * dx + (Z - CZ - .5) * dz
        eind = 96 if dz == -1 else 190
        m = (br < 3.6) & (u > 20) & (u < eind)
        weg = wegprofiel(u, dz == -1)
        zij = (br >= 3.6) & (br < 24) & (u > 22) & (u < (104 if dz == -1 else 186))
        kh = np.floor(weg) - np.floor(np.maximum(0, br - 3.6) / 1.35)
        hoger = zij & (kh > h)
        h = np.where(hoger, kh, h)
        G.mat[hoger] = 6
        h = np.where(zij & (u > 40), np.minimum(h, weg + np.maximum(0, br - 4.0) * .6), h)        # cut the banks where the land is higher
        h = np.where(m, weg, h)
        G.mat[m] = 3
        G.vrij |= br < np.where((u > 20) & (u < eind), 6, -1)
    G.h = h
    # finish field
    d = np.hypot(np.maximum(0, np.abs(X - FIN[0]) - 26), np.maximum(0, np.abs(Z - FIN[2] + 4) - 14))
    weg_m = G.mat == 3
    G.h = np.where((d < 34) & ~weg_m, G.h + (Y1 - G.h) * (1 - glad(0, 34, d)), G.h)
    G.vrij |= d < 14
    # where the track lies in the ground: cut the banks back
    D, H = _bij_baan(X, Z)
    kant = H + np.maximum(0, D - 6.5) * .55
    G.h = np.where((D < 30) & (H < 78) & (G.h > kant) & (G.mat != 3), kant, G.h)
    G.mat[(D < 6) & (H < 78) & (G.mat != 3) & (np.abs(G.h - H) < 4)] = 6
    # level pads under the landmarks
    G.vlak(BEERT[0], BEERT[2], 10, BEERT[1], 10, ruis=0)
    G.pad([(BEERT[0], BEERT[2] - 8, BEERT[1]), (BEERT[0], -391, BEERT[1] + .6), (BEERT[0], -401.5, float(wegprofiel(128)))], 3, 6)
    G.vlak(HERTB[0], HERTB[1], 12, HERTB_Y, 8, ruis=0)
    G.pad([(5062, -408.5, float(wegprofiel(118))), (5064, -440, 74), (5071, -468, 74), (5080, -483, HERTB_Y)], 3, 6)
    G.vlak(DAST[0], DAST[1], 10, DAST_Y, 8, ruis=0)
    G.pad([(DAST[0] + 7, DAST[1], DAST_Y), (5281, -340, 72.5), (5283, -372, 72), (5283, -401.5, float(wegprofiel(103)))], 3, 6)
    # the road around the soapbox tower
    P = NOORDWEG
    G.pad([(x, z, hh) for (x, z), hh in zip(P, (wegprofiel(92, True), wegprofiel(116, True), G0, G0, G0))][:4] + [(5180, -590, G0)], 5, 9)
    G.pad([(5189, -580, 0), (5180, -597, 0)], 5, 0, alleen_mat=True)
    # level floor under the soapbox tower
    G.vlak(5180, -537, 13, G0, 12, ruis=0)
    # stalls along the west road, tents
    for (x, z, o, r_, h_, deur, yt) in _tenten():
        G.vlak(x, z, 8, yt, 6, ruis=0)
    k = (X > 4990) & (X < 5026) & (np.abs(Z - CZ - .5) >= 3.6) & (np.abs(Z - CZ - .5) < 15)
    G.h = np.where(k, G0, G.h)
    G.vrij |= k


def _basis(x, z):
    """Land height at a point without roads and pads (the flat land + the rim around the arenas)."""
    sm = float(arenaveld(np.array(x + .5), np.array(z + .5)))
    h = float(G0)
    if sm < 60:
        h = h + 7 * (1 - float(glad(22, 60, max(22, sm))))
    d = math.hypot(max(0, abs(x - FIN[0]) - 26), max(0, abs(z - FIN[2] + 4) - 14))
    if d < 34:
        h = h + (Y1 - h) * (1 - float(glad(0, 34, d)))
    return int(round(h))


def _tenten():
    """(x, z, orde, r, h, deur, y): the fourteen tournament tents of the render."""
    L = [(-148, 24, "beer"), (-166, 37, "beer"), (-140, -26, "hert"), (-152, -46, "hert"), (112, 16, "das"), (126, 30, "das"),
         (126, -84, "zwaan"), (148, -74, "zwaan"), (-156, 72, "beer"), (112, 54, "das"), (-172, 60, "beer"), (142, 22, "das"), (-146, 46, "beer"), (150, -98, "zwaan")]
    out = []
    for k, (dx, dz, o) in enumerate(L):
        deur = "south" if dz < 0 else "north"
        if abs(dx) < 60:
            deur = "east" if dx < 0 else "west"
        out.append((CX + dx, CZ + dz, o, 4 + k % 3, 8 + k % 3, deur, _basis(CX + dx, CZ + dz)))
    return out


# =============================================================================================================================
# parts
# =============================================================================================================================
def tribune(W, orde, a0, a1, rijen=7, dak=False, gangen=None):
    """Curved wooden stand: rows of 2 deep and 1 high, aisles in half steps (slabs), striped seats and a back wall."""
    cx, cz, r = ARENA[orde]
    R1, y = r + 1, VL
    a0, a1 = math.radians(a0), math.radians(a1)
    D = R1 + rijen * 2 + 5
    b = W.box(cx - D, y - 1, cz - D, cx + D, y + rijen + 12, cz + D)
    if not b:
        return
    sl, x, yy, z = b
    dx, dz = x + .5 - cx, z + .5 - cz
    s = np.hypot(dx, dz) - R1
    a = np.arctan2(dz, dx)
    da = (a - a0) % (2 * PI)
    boog = a1 - a0
    in_ = da <= boog
    rij = np.floor(s / 2)
    ok = in_ & (s >= 0) & (rij < rijen)
    wa, wb = W.id(WOL[orde][0]), W.id(WOL[orde][1])
    n = gangen or max(3, int(round(boog * R1 / 16)))
    gang = np.zeros(s.shape, bool)
    for k in range(n):
        am = a0 + boog * (k + .5) / n
        gang |= np.abs(((a - am + PI) % (2 * PI) - PI)) * (s + R1) < 1.25
    vv = W.v[sl]
    W.put(sl, in_ & (s >= -1.2) & (s < rijen * 2 + 1.4) & (yy >= y) , None, x, yy, z)
    W.put(sl, ok & (yy < y + rij + 1), "spruce_planks", x, yy, z)
    seg = np.floor((a * (R1 + rijen)) / 4) % 2
    zit = np.where(seg == 0, wa, wb).astype(np.uint16)
    m = ok & ~gang & (yy == y + rij + 1) & ((s / 2 - rij) >= .5)
    vv[m] = zit[m]
    # aisles: level = y + (floor(s) + 1) / 2
    lv = (np.floor(s) + 1) / 2
    g = ok & gang
    W.put(sl, g & (yy >= y), None, x, yy, z)
    W.put(sl, g & (yy < y + np.floor(lv)), "dark_oak_planks", x, yy, z)
    W.put(sl, g & (yy == y + np.floor(lv)) & (lv - np.floor(lv) > .25), plaat("dark_oak"), x, yy, z)
    # front board (open at the aisles)
    voor = in_ & (s >= -1.2) & (s < 0) & ~gang
    W.put(sl, voor & (yy == y), stam("stripped_spruce_log"), x, yy, z)
    m = voor & (yy == y + 1)
    vv[m] = zit[m]
    # back wall
    ach = in_ & (s >= rijen * 2) & (s < rijen * 2 + 1.4)
    W.put(sl, ach & (yy < y + rijen + 3), Mix(("spruce_planks", 3), ("stripped_spruce_log[axis=y]", 1), seed=2), x, yy, z)
    pl = (np.floor(a * (R1 + rijen * 2)) % 6) == 0
    top = rijen + (6 if dak else 3)
    W.put(sl, ach & pl & (yy < y + top), stam("stripped_dark_oak_log"), x, yy, z)
    if dak:
        yd = np.floor(y + rijen + 6 - (rijen * 2 + 2 - s) * .2)
        md = in_ & (s > 2.6) & (s < rijen * 2 + 2.6) & (yy == yd)
        vv[md] = zit[md]
        vo = in_ & (s > 2.6) & (s < 3.7) & ((np.floor(a * (R1 + 3)) % 7) == 0) & ~gang
        W.put(sl, vo & (yy >= y + 2) & (yy < yd), stam("stripped_dark_oak_log"), x, yy, z)
    k, stap = 0, 11.0 / (R1 + rijen * 2)
    an = a0 + stap * .6
    while an < a1:
        rr = R1 + rijen * 2 + .7
        px, pz = math.floor(cx + rr * math.cos(an)), math.floor(cz + rr * math.sin(an))
        yt = y + rijen + (7 if dak else 3)
        W.zet(px, yt - 1, pz, stam("stripped_dark_oak_log"))
        vlag(W, px, yt, pz, 4, orde, "east" if k % 2 else "south")
        an += stap
        k += 1


def _tp(orde, hoek, s, rij_off=0.0):
    """Stand block on a tribune: angle (degrees), distance s behind the edge."""
    cx, cz, r = ARENA[orde]
    a = math.radians(hoek)
    return int(math.floor(cx + (r + 1 + s) * math.cos(a))), int(math.floor(cz + (r + 1 + s) * math.sin(a)))


def nis(W, orde, hoek, diep=6, hoog=3, inhoud="knabbels"):
    """A little room under a stand, entered from the arena floor (a secret)."""
    cx, cz, r = ARENA[orde]
    a = math.radians(hoek)
    u, n = (math.cos(a), math.sin(a)), (-math.sin(a), math.cos(a))
    p0 = (cx + (r - .6) * u[0], cz + (r - .6) * u[1])
    for s10 in range(0, (diep + 9) * 2):
        s = s10 / 2
        w = .9 if s < 8 else 2.6
        for q in np.arange(-w, w + .01, .5):
            px, pz = p0[0] + u[0] * s + n[0] * q, p0[1] + u[1] * s + n[1] * q
            if s < diep + 8:
                W.vul(px, VL, pz, px, VL + (1 if s < 8 else 2), pz, None)
                W.zet(px, VL - 1, pz, "spruce_planks")
                W.zet(px, VL + (2 if s < 8 else 3), pz, "dark_oak_planks") if s > 1.5 else None
    m = (cx + (r + 10.2) * u[0], cz + (r + 10.2) * u[1])
    W.zet(m[0], VL + 2, m[1], "lantern[hanging=true,waterlogged=false]")
    if inhoud == "knabbels":
        for k, q in enumerate((-2, -1, 1, 2)):
            W.zet(m[0] + u[0] * 3 + n[0] * q, VL, m[1] + u[1] * 3 + n[1] * q, TON if k % 2 else "guhs:block_of_kaasknabbels")
    return int(math.floor(m[0])), VL, int(math.floor(m[1]))


def reuzentaart(W):
    cx, cz, y, r = CX + .5, CZ + .5, VL, 17
    rr, yy = r, y
    kl = ["pink_wool", "yellow_wool", "light_blue_wool"]
    W.omw(cx, cz, y - 1, [r + 5.4], "smooth_quartz")
    W.omw(cx, cz, y, [r + 5.0], plaat("smooth_quartz"), hol=1.3)
    tops = []
    for l in range(3):
        h = 5 if l == 0 else 4
        W.omw(cx, cz, yy, [rr] * h, "guhs:pleister_vanille" if l % 2 == 0 else "guhs:pleister_perzik")
        W.omw(cx, cz, yy + h // 2, [rr + .05], Mix(("red_concrete", 2), ("pink_concrete", 1), seed=2))
        b = W.box(cx - rr - 2, yy, cz - rr - 2, cx + rr + 2, yy + h, cz + rr + 2)
        if b:
            sl, x, yv, z = b
            dx, dz = x + .5 - cx, z + .5 - cz
            d, a = np.hypot(dx, dz), np.arctan2(dz, dx)
            dr = 1.2 + 1.2 * np.sin(a * rr * 1.1) + .8 * np.sin(a * rr * .63 + 1)
            W.put(sl, (d <= rr + .9) & (d > rr - 1.2) & (yv >= yy + h - np.maximum(1, dr)) & (yv < yy + h), kl[l], x, yv, z)
            W.put(sl, (d <= rr - .2) & (yv == yy + h - 1), kl[l] if l % 2 else "white_wool", x, yv, z)
        tops.append((rr, yy + h))
        yy += h
        rr -= max(3.5, r * .30)
    # whipped tufts on the rim, then the waffle stairs (half steps) that open a gap where they arrive
    trappen = []
    vorige = y
    for i, (ra, yt) in enumerate(tops):
        h_ = yt - vorige
        n = 4 if i < 2 else 2
        rond = (h_ * 2 + 2) * 1.35 / (ra + 1.5)
        for k in range(n):
            trappen.append((ra, vorige, yt, .9 + i * .9 + k * 2 * PI / n, rond))
        vorige = yt
    for i, (ra, yt) in enumerate(tops):
        n = int(ra * 1.6)
        for k in range(n):
            an = k / n * 2 * PI
            if any(t[0] == ra and abs((an - t[3] - t[4] + .06 + PI) % (2 * PI) - PI) * ra < 3.4 for t in trappen):
                continue
            px, pz = cx + (ra - .8) * math.cos(an), cz + (ra - .8) * math.sin(an)
            W.zet(px, yt, pz, "snow_block" if k % 2 else "red_concrete")
            if k % 2 and ra > 6:
                W.zet(px, yt + 1, pz, plaat("smooth_quartz"))
    WAF = Mix(("honeycomb_block", 2), ("smooth_sandstone", 3), seed=2)
    for (ra, va, yt, st, rond) in trappen:
        wentel(W, cx, cz, ra - .1, ra + 2.6, va, yt, st, rond, WAF, plaat("smooth_sandstone"), dik=yt - va + 1, vrij=4)
    # candles and the giant cherry on a tuft of cream
    ra, yt = tops[-1]
    for k in range(6):
        an = k / 6 * 2 * PI + .5
        px, pz = cx + ra * .58 * math.cos(an), cz + ra * .58 * math.sin(an)
        W.vul(px, yt, pz, px, yt + 3, pz, ("white_concrete", "light_blue_concrete", "pink_concrete")[k % 3])
        W.zet(px, yt + 4, pz, "shroomlight")
    W.omw(cx, cz, yt, [1.6], "snow_block")
    W.bol(cx, yt + 2.2, cz, 1.6, Mix(("red_concrete", 3), ("red_wool", 1), seed=2), ymin=yt + 1)
    W.zet(cx, yt + 4, cz, "oak_fence")
    W.zet(cx, yt + 5, cz, "oak_fence")
    W.zet(cx + 1, yt + 5, cz, BLAD("oak"))
    return tops


TAART = [(17, 69), (11.9, 73), (6.8, 77)]


def lijstbaan(W):
    """Tilt with striped boards along the diagonal (half length 44), two lanes of 3 wide, posts at both ends."""
    cx, cz, r = ARENA["beer"]
    c = s = -math.sqrt(.5)
    vorig = None
    for k2 in range(-88, 89):
        k = k2 / 2
        x, z = math.floor(cx + k * c), math.floor(cz + k * s)
        blok = stam("stripped_spruce_log") if int(k) % 4 == 0 else ("red_wool" if int(math.floor(k / 4)) % 2 else "white_wool")
        if vorig and vorig[0] != x and vorig[1] != z:
            W.zet(x, VL, vorig[1], blok)
            W.zet(x, VL + 1, vorig[1], plaat("spruce"))
        W.zet(x, VL, z, blok)
        W.zet(x, VL + 1, z, plaat("spruce"))
        vorig = (x, z)
    for q, o in ((-1, "zwaan"), (1, "beer")):
        ex, ez = math.floor(cx + q * 46 * c), math.floor(cz + q * 46 * s)
        vlag(W, ex, VL, ez, 6, o, "east", w=3)
        for k in (-1, 1):                # start marks of both lanes
            px, pz = cx + q * 44 * c - s * k * 2.6, cz + q * 44 * s + c * k * 2.6
            for e in (-1, 0, 1):
                for f in (-1, 0, 1):
                    W.zet(px + e, VL - 1, pz + f, "smooth_sandstone" if (e + f) % 2 else "red_terracotta")


BANEN = (5116, 5121, 5126, 5131, 5136)


def schietbaan(W):
    """Five lanes to the north: shooters on z -422, marks at 20 / 30 / 40, hay behind."""
    for k, x in enumerate(BANEN):
        W.vul(x - 2, VL - 1, -421, x + 2, VL - 1, -421, "stripped_spruce_log[axis=x]")
        W.zet(x - 2, VL, -423, "spruce_fence")
        W.zet(x - 2, VL + 1, -423, lantaarn())
        for d in (20, 30, 40):
            W.vul(x - 1, VL - 1, -422 - d, x + 1, VL - 1, -422 - d, "smooth_quartz")
        W.vul(x - 2, VL, -466, x + 2, VL + 2, -466, Mix(("hay_block[axis=x]", 3), ("hay_block[axis=z]", 2), seed=k))
        W.zet(x, VL + 1, -465, "target")
        W.zet(x, VL + 3, -466, "hay_block[axis=x]")
        # bow rack
        W.zet(x + 2, VL, -421, TON)
    W.vul(5138, VL, -423, 5138, VL, -423, "spruce_fence")
    W.zet(5138, VL + 1, -423, lantaarn())
    # falcon deck at the western edge, 2 up, stairs on the south-east side, perches beside it
    x, z = 5107, -432
    W.vul(x - 3, VL, z - 3, x + 3, VL + 1, z + 3, None)
    W.vul(x - 2, VL + 1, z - 2, x + 2, VL + 1, z + 2, "spruce_planks")
    W.vul(x - 2, VL, z - 2, x + 2, VL, z + 2, "stripped_spruce_log[axis=y]")
    for a in range(-2, 3):
        for (px, pz) in ((x + a, z - 2), (x - 2, z + a)):
            W.zet(px, VL + 2, pz, HEK)
    W.vul(x - 1, VL, z + 3, x + 1, VL, z + 3, "spruce_planks")
    W.vul(x - 1, VL + 1, z + 3, x + 1, VL + 1, z + 3, plaat("spruce"))
    W.vul(x - 1, VL, z + 4, x + 1, VL, z + 4, "spruce_planks")
    W.vul(x - 1, VL, z + 5, x + 1, VL, z + 5, plaat("spruce"))
    W.zet(x - 2, VL + 3, z - 2, lantaarn())
    for k in range(5):
        px = x + 4 + k * 2
        W.vul(px, VL, z + 6, px, VL + 1, z + 6, "dark_oak_fence")
        W.zet(px, VL + 2, z + 6, plaat("dark_oak"))


def arena_rest(W):
    # Zwaan: parade ground, start of the Grote Vierkamp
    cx, cz, r = ARENA["zwaan"]
    for k in range(6):
        a = k / 6 * 2 * PI
        W.vul(cx + 18 * math.cos(a), VL, cz + 18 * math.sin(a), cx + 18 * math.cos(a), VL + 1, cz + 18 * math.sin(a), "hay_block[axis=y]")
        W.zet(cx + 18 * math.cos(a), VL + 2, cz + 18 * math.sin(a), "white_carpet")
    W.omw(cx, cz, VL - 1, [8.4], Mix(("smooth_quartz", 2), ("light_blue_terracotta", 1), seed=3), hol=1.2)
    W.omw(cx, cz, VL - 1, [4.4], "smooth_quartz")
    W.omw(cx, cz, VL, [4.4], plaat("smooth_quartz"))
    W.omw(cx, cz, VL, [3.2], "smooth_quartz")
    for k, o in enumerate(("beer", "zwaan", "hert", "das")):
        a = PI / 4 + k * PI / 2
        vlag(W, math.floor(cx + 6.4 * math.cos(a)), VL, math.floor(cz + 6.4 * math.sin(a)), 5, o)
    # Das: exercise yard, everything in exact rows
    cx, cz = (int(v) for v in ARENA["das"][:2])
    for k in range(4):
        for j in range(5):
            px, pz = cx - 10 + j * 5, cz - 8 + k * 5
            W.zet(px, VL - 1, pz, "white_concrete")
            W.vul(px, VL, pz, px, VL + 1, pz, "dark_oak_fence")
            W.zet(px, VL + 1, pz, "black_wool" if (j + k) % 2 else "white_wool")
            W.zet(px, VL + 2, pz, plaat("smooth_quartz"))
    for e in (-13, 13):
        W.vul(cx + e, VL - 1, cz - 11, cx + e, VL - 1, cz + 10, "white_concrete")
    for e in (-11, 10):
        W.vul(cx - 13, VL - 1, cz + e, cx + 13, VL - 1, cz + e, "white_concrete")


def vtoren(W, cx, cz, y, h, r, dak_h):
    """Square badger tower, all exactly alike."""
    ZW, WI, LI = "black_concrete", "white_concrete", "smooth_quartz"
    for k in range(h):
        W.vul(cx - r, y + k, cz - r, cx + r, y + k, cz + r, ZW)
    for a in range(-r, r + 1):
        blok = WI if (a + r) // 2 % 2 else ZW
        for q in (-r, r):
            W.vul(cx + a, y, cz + q, cx + a, y + h - 1, cz + q, blok)
            W.vul(cx + q, y, cz + a, cx + q, y + h - 1, cz + a, blok)
    W.vul(cx - r + 1, y, cz - r + 1, cx + r - 1, y + h - 2, cz + r - 1, None)
    for (a, c) in ((-r, -r), (r, -r), (-r, r), (r, r)):
        W.vul(cx + a, y, cz + c, cx + a, y + h - 1, cz + c, ZW)
    for yy in (y, y + h - 1):
        for q in (-r - 1, r + 1):
            W.vul(cx - r - 1, yy, cz + q, cx + r + 1, yy, cz + q, LI)
            W.vul(cx + q, yy, cz - r - 1, cx + q, yy, cz + r + 1, LI)
    for yy in range(y + 5, y + h - 4, 6):
        for q in (-r, r):
            W.vul(cx - 1, yy - 1, cz + q, cx + 1, yy + 3, cz + q, LI)
            W.vul(cx, yy, cz + q, cx, yy + 2, cz + q, "gray_stained_glass")
            W.vul(cx + q, yy - 1, cz - 1, cx + q, yy + 3, cz + 1, LI)
            W.vul(cx + q, yy, cz, cx + q, yy + 2, cz, "gray_stained_glass")
    yt = y + h
    for a in range(-r - 1, r + 2):
        for q in (-r - 1, r + 1):
            W.zet(cx + a, yt, cz + q, LI if (a + r) % 4 < 2 else ZW)
            W.zet(cx + q, yt, cz + a, LI if (a + r) % 4 < 2 else ZW)
    for k in range(dak_h):
        b = int(round((r + .9) * (1 - k / dak_h)))
        W.vul(cx - b, yt + k, cz - b, cx + b, yt + k, cz + b, "deepslate_tiles")
    vlag(W, cx, yt + dak_h, cz, 4, "das")


def koppen(W):
    """The landmark behind each stand."""
    # Bear: brick tower with a changing room
    x, y, z = BEERT
    F.toren(W, x + .5, z + .5, y - 4, 24, 6.5, F.RODE_STEEN, "cut_sandstone", kop=1.6, buik=1.4, dak=Mix(("guhs:dakpan_kersrood", 1)), dak_h=10, vlag=None,
            glas="brown_stained_glass", raam_rijen=[10, 16, 21])
    W.omw(x + .5, z + .5, y - 1, [5.9], "spruce_planks")
    W.omw(x + .5, z + .5, y, [5.4] * 5, None)
    W.omw(x + .5, z + .5, y + 5, [6.0], "dark_oak_planks")
    W.vul(x - 1, y, z - 9, x + 1, y + 2, z - 4, None)
    W.vul(x - 1, y + 3, z - 9, x + 1, y + 3, z - 5, "cut_sandstone")
    W.vul(x - 1, y - 1, z - 9, x + 1, y - 1, z - 4, "spruce_planks")
    for (a, b, s) in ((-4, 0, TON), (-4, 1, "hay_block[axis=z]"), (-3, 3, TON), (4, -1, "smithing_table"), (4, 0, "hay_block[axis=z]"), (4, 1, TON), (0, 4, "guhs:block_of_kaasknabbels"), (1, 4, TON)):
        W.zet(x + a, y, z + b, s)
    W.zet(x, y + 4, z, "lantern[hanging=true,waterlogged=false]")
    tafel(W, x, y, z + 1, kleed="red_carpet")
    vlag(W, x, y + 34, z, 4, "beer")
    F.vaandel_toren(W, x + .5, z + .5, 7.6, y + 13, 70, 3, 6, "beer")
    bord(W, x - 2, y + 2, z - 8, ["Kleedkamer", "van de Beer", "(ruime maten)"], "north")
    # Deer: giant tree, spiral in half steps to a deck with a hut
    import buitenposten as BP
    x, z = HERTB
    y = HERTB_Y
    F.reuzenboom(W, x, z, y, 34, 4.6, kruin=13, seed=3, stamm=BP.STAM, blad=BP.GL, takken=5)
    BP.plateau(W, x, z, y + 15, 10.4, gat=(6.0, 8.6))
    wentel(W, x, z, 6.2, 8.4, y, y + 15, math.radians(165), math.radians(330), Mix(("spruce_planks", 3), ("dark_oak_planks", 1), seed=2), plaat("spruce"), dik=1, leuning="dark_oak_fence", vrij=4)
    BP.hut(W, x - 3.6, z - 5.2, y + 15, 3.0, 4, deur=math.radians(60))
    for q in (-1, 1):
        an = math.radians(225)
        F.reuzenboom(W, x + q * 22 * math.sin(an), z - q * 22 * math.cos(an), y, 24, 3.2, kruin=10, seed=5 + q, stamm=BP.STAM, blad=BP.GL, takken=4)
    W.zet(x - 11, y + 36, z + 2, None)                    # (a single loose leaf)
    # Swan: the giant swan and two towers
    an = math.radians(315)
    x, z = 5261, -478
    F.reuzenzwaan(W, x, z, G0 + 4, 26, 150)
    for q in (-1, 1):
        tx, tz = x + q * 14 * math.sin(an), z - q * 14 * math.cos(an)
        F.toren(W, tx, tz, G0, 26, 3, F.WIT, "smooth_quartz", kop=1.2, dak="guhs:dakpan_hemelsblauw", dak_h=13, krul=1.35, vlag=None, glas="light_blue_stained_glass")
        vlag(W, math.floor(tx), G0 + 42, math.floor(tz), 4, "zwaan")
    # Badger: three towers, all alike; in the middle one the pile of knabbels nobody ate
    x, z = DAST
    an = math.radians(45)
    y = DAST_Y
    W.vul(x - 7, y - 6, z - 7, x + 7, y - 1, z + 7, "polished_blackstone")
    vtoren(W, x, z, y, 22, 5, 12)
    for q in (-1, 1):
        tx, tz = int(x + q * 16 * math.sin(an)), int(z - q * 16 * math.cos(an))
        W.vul(tx - 4, y - 6, tz - 4, tx + 4, y - 1, tz + 4, "polished_blackstone")
        vtoren(W, tx, tz, y, 16, 3, 9)
    W.vul(x + 5, y, z, x + 6, y + 2, z, None)
    W.vul(x + 6, y - 1, z - 1, x + 7, y - 1, z + 1, "smooth_quartz")
    W.vul(x + 6, y, z - 1, x + 6, y, z + 1, None)
    for (a, b, h) in ((2, 0, 3), (1, 1, 2), (2, 1, 2), (1, -1, 2), (2, -1, 1), (3, 0, 2), (0, 0, 1), (2, 2, 1), (3, 1, 1), (1, -2, 1)):
        W.vul(x - a, y, z + b, x - a, y + h - 1, z + b, "guhs:block_of_kaasknabbels")
    W.vul(x - 4, y + 6, z - 4, x + 4, y + 6, z + 4, "smooth_quartz")
    W.zet(x + 1, y + 5, z, "lantern[hanging=true,waterlogged=false]")
    W.zet(x + 3, y, z + 3, TON)
    bord(W, x + 6, y + 2, z + 2, ["OPSLAG", "geen knabbels"], "east", "dark_oak")


def plein(W):
    """Around the cake: scoreboard, the cup, the row of honour, the ribbon stall, lamps."""
    x, z = 5170, -433
    W.vul(x - 6, VL, z - 1, x + 6, VL + 9, z + 1, None)
    for a in (-6, 6):
        W.vul(x + a, VL, z, x + a, VL + 8, z, "stripped_dark_oak_log[axis=y]")
    W.vul(x - 5, VL + 2, z, x + 5, VL + 7, z, "spruce_planks")
    W.vul(x - 6, VL + 8, z, x + 6, VL + 8, z, "stripped_dark_oak_log[axis=x]")
    for k in range(-7, 8):
        W.zet(x + k, VL + 9, z, trap("dark_oak", "west") if k == 7 else trap("dark_oak", "east") if k == -7 else "dark_oak_planks")
    W.vul(x - 3, VL + 10, z, x + 3, VL + 10, z, plaat("dark_oak"))
    # three bars without numbers, and an empty fourth column with a frame
    for a, h, b in ((-4, 4, "red_wool"), (-1, 5, "blue_wool"), (2, 4, "green_wool")):
        W.vul(x + a, VL + 2, z + 1, x + a, VL + 1 + h, z + 1, b)
    W.zet(x + 5, VL + 3, z + 1, "spruce_trapdoor[facing=south,half=bottom,open=true,powered=false,waterlogged=false]")
    bord(W, x - 3, VL + 7, z + 1, ["", "De stand", "(ongeveer)"], "south")
    bord(W, x + 1, VL + 7, z + 1, ["", "Beer: heel veel", "Zwaan: ook", "Hert: psst"], "south")
    # Uilke's stool and the paper roll of forty blocks (rolled up)
    W.zet(x, VL, z + 2, "spruce_stairs[facing=north,half=bottom,shape=straight,waterlogged=false]")
    W.vul(x + 3, VL, z + 2, x + 5, VL, z + 2, "white_wool")
    for k in range(1, 4):
        W.zet(x + 5, VL, z + 2 + k, "white_carpet")
    W.zet(x - 3, VL, z + 2, "spruce_fence")
    W.zet(x - 3, VL + 1, z + 2, "bell[attachment=floor,facing=north,powered=false]")
    # the Gouden Knabbelbeker
    x, z = 5190.5, -430.5
    W.omw(x, z, VL - 1, [6.2], "smooth_quartz")
    W.omw(x, z, VL, [5.2], plaat("smooth_quartz"))
    W.omw(x, z, VL, [4.2, 3.2, 2.4], "smooth_quartz")
    W.omw(x, z, VL + 3, [1.6, .9, .7, .8, 1.6, 2.6, 3.0, 3.1, 3.1], "gold_block")
    W.omw(x, z, VL + 12, [2.6, 1.8], "guhs:block_of_kaasknabbels")
    for q in (-1, 1):
        W.buis([(x + q * 3, VL + 11, z), (x + q * 5, VL + 10, z), (x + q * 4.4, VL + 8, z), (x + q * 2, VL + 7, z)], .6, "gold_block")
    # row of honour: twelve plinths on the south side of the square
    for (px, pz) in rij_van_eer():
        W.zet(px, VL, pz, "chiseled_stone_bricks")
    # ribbon stall of Madam Lint
    F.kraam(W, 5152, VL, -420, ("magenta", "white"), "south", waar=2)
    # lamp posts around the square (never on a road)
    for k in range(8):
        a = PI / 8 + k * PI / 4
        px, pz = math.floor(CX + .5 + 24.5 * math.cos(a)), math.floor(CZ + .5 + 24.5 * math.sin(a))
        if k in (5,):
            continue
        W.vul(px, VL, pz, px, VL + 3, pz, "dark_oak_fence")
        W.zet(px, VL + 4, pz, lantaarn())


def rij_van_eer():
    out = []
    for a in [46 + 7 * k for k in range(6)] + [99 + 7 * k for k in range(6)]:
        out.append((math.floor(CX + .5 + 27.5 * math.cos(math.radians(a))), math.floor(CZ + .5 + 27.5 * math.sin(math.radians(a)))))
    return out


def wegen_aankleding(W):
    """Garlands between posts over the four roads, stalls and tents."""
    for (dx, dz) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        for u in (44, 62, 80):
            h = int(math.floor(float(wegprofiel(u))))
            for q in (-5, 5):
                px, pz = CX + dx * u + dz * q, CZ + dz * u + dx * q
                W.vul(px, h - 5, pz, px, h - 1, pz, "cobblestone")
                W.vul(px, h, pz, px, h + 5, pz, "spruce_fence")
                W.zet(px, h + 6, pz, lantaarn())
            p0, p1 = (CX + dx * u - dz * 5, CZ + dz * u - dx * 5), (CX + dx * u + dz * 5, CZ + dz * u + dx * 5)
            slinger(W, p0[0], p0[1], p1[0], p1[1], h + 5)
    for k in range(8):
        x, z = CX - 160 - (k % 4) * 8, CZ + (7 if k < 4 else -10)
        F.kraam(W, x, G0, z, (("red", "yellow"), ("blue", "white"), ("green", "orange"), ("black", "white"))[k % 4], "south" if k >= 4 else "north", waar=k)
    for (x, z, o, r, h, deur, yt) in _tenten():
        tent(W, x, z, yt, r, h, o, deur)
        W.zet(x + r + 2, yt, z + 3, "campfire[lit=true,signal_fire=false,facing=north,waterlogged=false]")
        W.zet(x + r + 3, yt, z + 5, stam("stripped_spruce_log", "x"))
        W.zet(x + r + 2, yt, z + 5, stam("stripped_spruce_log", "x"))


# ------------------------------------------------------------------------------------------------ soapbox tower and track
def toren(W):
    cx, cz, y0 = TX, TZ, int(Y0) - 1                       # y0 = top floor block, walk height y0 + 1
    prof = [9.4 - .03 * k for k in range(y0 - G0 + 2)]
    W.omw(cx, cz, G0 - 4, [11.4, 11.0, 10.6, 10.2], "cobblestone")
    W.omw(cx, cz, G0, [r_ - 1.5 for r_ in prof[2:-2]], None)
    W.omw(cx, cz, G0, prof[2:], TOREN, hol=1.6)
    W.omw(cx, cz, G0 - 1, [9.2], Mix(("spruce_planks", 4), ("dark_oak_planks", 1), seed=2))
    for t in (12, 25):
        W.omw(cx, cz, G0 + t, [9.6], "red_wool", hol=1.4)
        W.omw(cx, cz, G0 + t + 1, [9.6], "white_wool", hol=1.4)
    F.ramen(W, cx, cz, 9.0, G0 + 8, 3, 6, .5, "yellow_stained_glass")
    F.ramen(W, cx, cz, 8.8, G0 + 19, 3, 6, .2, "yellow_stained_glass")
    F.ramen(W, cx, cz, 8.5, G0 + 31, 3, 6, .5, "yellow_stained_glass")
    W.omw(cx, cz, y0 - 2, [10.4, 11.4], "spruce_planks", hol=4.0)
    W.omw(cx, cz, y0, [12.4], "spruce_planks")
    W.omw(cx, cz, y0 + 1, [12.4], "dark_oak_planks", hol=1.0)
    b = W.box(cx - 13, y0 + 2, cz - 13, cx + 13, y0 + 2, cz + 13)
    if b:
        sl, x, y, z = b
        d = np.hypot(x + .5 - cx, z + .5 - cz)
        a = (np.arctan2(z + .5 - cz, x + .5 - cx) / (2 * PI) * 30) % 1
        W.put(sl, (d <= 12.4) & (d > 11.4) & (a < .55), "dark_oak_planks", x, y, z)
    # the striped tent on top, with the lift in the middle
    ix, iz = math.floor(cx), math.floor(cz)
    n = 14
    ia, ib = W.id("red_wool"), W.id("yellow_wool")

    def streep(x, y, z):
        t = np.floor((np.arctan2(z + .5 - cz, x + .5 - cx) / (2 * PI) + .5) * n) % 2
        return np.where(t < 1, ia, ib).astype(np.uint16)
    W.omw(cx, cz, y0 + 4, [6.2] + [max(.5, 5.8 * (1 - (k + 1) / 9) ** 1.35) for k in range(8)], streep, hol=1.6)
    for k in range(8):
        a = k / 8 * 2 * PI + PI / 8
        px, pz = cx + 4.9 * math.cos(a), cz + 4.9 * math.sin(a)
        W.vul(px, y0 + 1, pz, px, y0 + 3, pz, "stripped_spruce_log[axis=y]")
    vlag(W, ix, y0 + 12, iz, 4, "beer", w=3)
    # spiral stairs along the wall in half steps; lift shaft (r 2) in the middle stays open
    rond = (y0 + 1 - G0) * 2 * 1.2 / 5.5
    wentel(W, cx, cz, 5.4, 7.5, G0, y0 + 1, math.radians(60), rond, Mix(("spruce_planks", 3), ("oak_planks", 1), seed=2), plaat("spruce"), dik=1, binnen="spruce_fence", vrij=4)
    # shaft: frame of fences, open to the south at the bottom and the top
    for a, c in ((-2, -2), (2, -2), (-2, 2), (2, 2)):
        W.vul(ix + a, G0, iz + c, ix + a, y0, iz + c, "stripped_dark_oak_log[axis=y]")
    for y in range(G0 + 8, y0 - 2, 9):
        for k in (-1, 0, 1):
            for (a, c) in ((k, -2), (k, 2), (-2, k), (2, k)):
                W.zet(ix + a, y, iz + c, "dark_oak_fence")
        for (a, c) in ((-2, -2), (2, -2), (-2, 2), (2, 2)):
            W.zet(ix + a, y + 1, iz + c, "shroomlight")
            W.zet(ix + a, y - 4, iz + c, "shroomlight")
    W.vul(ix - 1, G0, iz - 1, ix + 1, y0, iz + 1, None)
    W.vul(ix - 1, G0 - 1, iz - 1, ix + 1, G0 - 1, iz + 1, "smooth_stone")
    W.vul(ix - 1, y0 + 1, iz - 2, ix + 1, y0 + 1, iz - 2, "spruce_fence")
    for q in (-2, 2):
        W.vul(ix + q, y0 + 1, iz - 2, ix + q, y0 + 1, iz + 1, "spruce_fence")
    # (south side of the top opening stays free for stepping in; a fence gate closes it)
    W.vul(ix - 1, y0 + 1, iz + 2, ix + 1, y0 + 1, iz + 2, "spruce_fence_gate[facing=south,in_wall=false,open=false,powered=false]")
    W.zet(ix - 2, y0 + 1, iz + 2, "spruce_fence")
    W.zet(ix + 2, y0 + 1, iz + 2, "spruce_fence")
    # railing around the stair hole on the top floor
    b = W.box(cx - 9, y0 + 1, cz - 9, cx + 9, y0 + 1, cz + 9)
    if b:
        sl, x, y, z = b
        d = np.hypot(x + .5 - cx, z + .5 - cz)
        lucht = W.v[(sl[0], slice(sl[1].start - 1, sl[1].stop - 1), sl[2])] == 0
        W.put(sl, (d > 7.5) & (d <= 8.6) & _naast(lucht) & ~lucht, "spruce_fence", x, y, z, keep=True)
    # doors: south (to the cake) and east (to the road); workshop on the ground floor
    for (dx, dz) in ((0, 1), (1, 0)):
        for s in (-1, 0, 1):
            px, pz = ix + dx * 8 + dz * s, iz + dz * 8 + dx * s
            W.vul(px - dx, G0, pz - dz, px + dx * 3, G0 + 2, pz + dz * 3, None)
            W.vul(px - dx, G0 - 1, pz - dz, px + dx * 3, G0 - 1, pz + dz * 3, "spruce_planks")
            W.zet(px + dx, G0 + 3, pz + dz, "dark_oak_planks")
    for (a, c, s) in ((-6, -3, "crafting_table"), (-6, -2, TON), (-6, -1, "smithing_table"), (-5, -4, TON), (-6, 0, "hay_block[axis=z]"), (-3, -7, "hay_block[axis=x]"), (-2, -7, TON), (-1, -7, "stonecutter[facing=south]")):
        if W.get(ix + a, G0 + 1, iz + c) == "minecraft:air" and W.get(ix + a, G0, iz + c) == "minecraft:air":
            W.zet(ix + a, G0, iz + c, s)
    bord(W, ix + 2, G0 + 2, iz + 10, ["ZEEPKISTEN", "naar boven:", "lift of benen"], "south")
    W.zet(ix + 2, G0 + 2, iz + 9, "spruce_planks")


def _naast(m):
    p = np.pad(m, ((1, 1), (0, 0), (1, 1)))
    return p[:-2, :, 1:-1] | p[2:, :, 1:-1] | p[1:-1, :, :-2] | p[1:-1, :, 2:]


def _baanstuk(W, PP, c0, vl):
    """One piece (points c0 .. c0 + 16) of the track; the neighbours' points count too, so a seam never gets a cross bar."""
    a0, a1 = max(0, c0 - 6), min(len(PP), c0 + 16 + 7)
    P = PP[a0:a1]
    lo, hi = P.min(0) - BREED - 3, P.max(0) + BREED + 3
    b = W.box(lo[0], lo[1] - 4, lo[2], hi[0], hi[1] + 6, hi[2])
    if not b:
        return
    sl, x, y, z = b
    X, Z = x[:, 0, :] + .5, z[:, 0, :] + .5
    D, H, T = np.full(X.shape, 1e9), np.zeros(X.shape), np.zeros(X.shape)
    for i in range(len(P) - 1):
        d = P[i + 1] - P[i]
        t = np.clip(((X - P[i][0]) * d[0] + (Z - P[i][2]) * d[2]) / (d[0] ** 2 + d[2] ** 2 + 1e-9), 0, 1)
        q = np.hypot(X - P[i][0] - t * d[0], Z - P[i][2] - t * d[2])
        m = q < D
        D[m], H[m], T[m] = q[m], (P[i][1] + d[1] * t)[m], (a0 + i + t)[m]
    D = np.where((T < c0 - 1e-6) | (T > c0 + 16 + 1e-6) | ((T >= len(PP) - 1 - 1e-6)), 1e9, D)
    hh = np.floor(H * 2 + 1e-6) / 2
    D, hh = D[:, None, :], hh[:, None, :]
    vol = np.floor(hh)
    br = BREED / 2 + .6                        # 7 free blocks between the bales on every heading
    baan, rand = D <= br, (D > br) & (D <= br + 1.4)
    W.put(sl, (D <= br + 1.4) & (y < vol) & (y >= vol - 3), vl, x, y, z)
    W.put(sl, (D <= br + 1.4) & (y >= hh) & (y < hh + 5), None, x, y, z)
    W.put(sl, baan & (y == vol) & (hh - vol > .25), plaat("mud_brick"), x, y, z)
    st = (np.floor(T / 1.2) % 4)[:, None, :]
    W.put(sl, rand & (y == vol) & (st < 2), "hay_block[axis=x]", x, y, z)
    W.put(sl, rand & (y == vol) & (st == 2), "white_wool", x, y, z)
    W.put(sl, rand & (y == vol) & (st == 3), "red_wool", x, y, z)


def _op_weg(x, z):
    """Is this column on an access road or the road around the tower (no posts there)?"""
    if abs(z - CZ) < 5 and abs(x - CX) > 18 or abs(x - CX) < 5 and abs(z - CZ) > 18 and z > CZ - 96:
        return True
    for i in range(len(NOORDWEG) - 1):
        a, d = np.array(NOORDWEG[i], float), np.array(NOORDWEG[i + 1], float) - NOORDWEG[i]
        t = np.clip(((x - a[0]) * d[0] + (z - a[1]) * d[1]) / (d @ d), 0, 1)
        if math.hypot(x - a[0] - t * d[0], z - a[1] - t * d[1]) < 4.2:
            return True
    return False


def baan(W):
    P, s = lijn()
    for c0 in range(0, len(P) - 1, 16):
        _baanstuk(W, P, c0, HOUT)
    # start deck from the tower to the first point of the track
    y0 = int(Y0)
    r = np.array([P[0, 0] - TX, P[0, 2] - TZ])
    r /= np.linalg.norm(r)
    B.helling(W, (TX + r[0] * 11.0, y0, TZ + r[1] * 11.0), (TX + r[0] * 21.6, y0, TZ + r[1] * 21.6), 9, "spruce_planks", plaat("spruce"), dik=2)
    n = np.array([-r[1], r[0]])
    for q in np.arange(-3.5, 3.6, .5):               # no parapet and no bales on the deck
        for e in np.arange(10.6, 22.0, .5):
            px, pz = TX + r[0] * e + n[0] * q, TZ + r[1] * e + n[1] * q
            W.vul(px, y0, pz, px, y0 + 3, pz, None)
    # start bales behind the first point, so nobody rolls the wrong way round
    u0 = P[1] - P[0]
    u0 = np.array([u0[0], u0[2]]) / math.hypot(u0[0], u0[2])
    nn = np.array([-u0[1], u0[0]])
    for q in np.arange(-5.2, 5.3, .5):
        px, pz = P[0, 0] - u0[0] * 6.4 + nn[0] * q, P[0, 2] - u0[1] * 6.4 + nn[1] * q
        W.zet(px, y0 - 1, pz, "spruce_planks", keep=True)
        W.zet(px, y0, pz, "hay_block[axis=x]")
        for e in np.arange(0, 6.3, .5):
            W.zet(px + u0[0] * e, y0 - 1, pz + u0[1] * e, "spruce_planks", keep=True)
    _poortboog(W, P[4], u0, nn, ("red", "yellow"))
    # the five race gates: pennants beside the track
    for f in (.16, .33, .5, .67, .84):
        i = int(np.searchsorted(s, s[-1] * f))
        d = P[i + 1] - P[i]
        d = np.array([d[0], d[2]]) / math.hypot(d[0], d[2])
        for q in (-1, 1):
            px, pz = P[i, 0] - d[1] * q * 5.7, P[i, 2] + d[0] * q * 5.7
            yy = int(math.floor(P[i, 1]))
            W.vul(px, yy, pz, px, yy + 4, pz, "stripped_dark_oak_log[axis=y]")
            W.zet(px, yy + 5, pz, "yellow_wool")
            W.zet(px, yy + 6, pz, lantaarn())
    _palen(W, P)
    finish(W, P)


def _poortboog(W, p, u, n, kl, geblokt=False):
    y = int(math.floor(p[1]))
    for q in (-1, 1):
        a = (p[0] + n[0] * q * 6.0, p[2] + n[1] * q * 6.0)
        W.omw(a[0], a[1], y - 4, [1.3] * 13, "stripped_dark_oak_log[axis=y]")
        W.omw(a[0], a[1], y + 9, [1.8], "gold_block")
    for s in np.arange(-5.0, 5.01, .5):
        a = (p[0] + n[0] * s, p[2] + n[1] * s)
        for h in (6, 7, 8):
            W.zet(a[0], y + h, a[1], "%s_wool" % kl[(int(math.floor(s + 20)) + (h if geblokt else 0)) % 2])


def _palen(W, P):
    """Wooden trestles under the track."""
    for i in range(10, len(P) - 10, 7):
        p = P[i]
        d = P[i + 1] - P[i]
        d = np.array([d[0], d[2]]) / math.hypot(d[0], d[2])
        q = np.array([-d[1], d[0]])
        if math.hypot(p[0] - CX - .5, p[2] - CZ - .5) < 24:
            continue
        lager = [k for k in range(len(P)) if abs(k - i) > 14 and math.hypot(P[k][0] - p[0], P[k][2] - p[2]) < 10 and P[k][1] < p[1]]
        v = 5.0 if lager else 4.0
        voet = []
        for k in (-1, 1):
            ex, ez = p[0] + q[0] * v * k, p[2] + q[1] * v * k
            if lager and math.hypot(ex - TX, ez - TZ) < 23.4:
                # over a lower piece of the track: the post stands outside of it
                vv = 6.0
                ex, ez = p[0] + q[0] * vv * k, p[2] + q[1] * vv * k
            voet.append((ex, ez))
        j = int(math.floor(p[1])) - 4
        for (ex, ez) in voet:
            if _op_weg(ex, ez):
                continue
            g0 = _veldhoogte(ex, ez)
            if j - g0 < 2:
                continue
            W.vul(ex, g0 - 2, ez, ex, j + 1, ez, "stripped_spruce_log[axis=y]", keep=False) if not _in_baan(P, ex, ez, p[1]) else _paal_rond_baan(W, P, ex, ez, g0, j, p[1])
        if any(_op_weg(*e) for e in voet):
            continue
        lijnblok(W, voet[0], voet[1], j, "stripped_spruce_log[axis=x]" if abs(q[0]) > abs(q[1]) else "stripped_spruce_log[axis=z]")
        g0 = max(_veldhoogte(*e) for e in voet)
        n_ = int((j - g0) / 11)
        for k in range(1, n_ + 1):
            yy = int(g0 + (j - g0) * k / (n_ + 1))
            if yy - g0 > 5 and not any(_in_baan_h(P, e, yy) for e in voet) and not lager:
                lijnblok(W, voet[0], voet[1], yy, "spruce_fence")


def _in_baan(P, x, z, ytop):
    d = np.hypot(P[:, 0] - x, P[:, 2] - z)
    return bool(((d < 5.7) & (P[:, 1] < ytop - 5)).any())


def _in_baan_h(P, e, y):
    d = np.hypot(P[:, 0] - e[0], P[:, 2] - e[1])
    return bool(((d < 9) & (np.abs(P[:, 1] - y) < 6)).any())


def _paal_rond_baan(W, P, x, z, g0, j, ytop):
    """A post that would stand on a lower piece of track rests on that piece's edge beam instead (no post on the driving line)."""
    d = np.hypot(P[:, 0] - x, P[:, 2] - z)
    k = int(np.argmin(np.where(P[:, 1] < ytop - 5, d, 1e9)))
    if d[k] > 4.6:                      # on the bales: stand on them
        W.vul(x, int(math.floor(P[k, 1])) + 1, z, x, j + 1, z, "stripped_spruce_log[axis=y]")


def _veldhoogte(x, z):
    G = Grond(np.array([[x]]), np.array([[z]]), np.array([[float(G0)]]))
    grond(G)
    return int(top_van(G)[0][0, 0])


def finish(W, P):
    """Finish arch and the foam bath: sunk 1 deep, half steps all around the inside."""
    e = P[-1]
    u, n = np.array([1.0, 0.0]), np.array([0.0, 1.0])
    _poortboog(W, P[-14], u, n, ("black", "white"), geblokt=True)
    y = int(Y1)
    for k in range(-4, 4):
        for j in range(2):
            W.zet(P[-14][0] + j, y - 1, e[2] + k, "white_concrete" if (k + j) % 2 else "black_concrete")
    cx, cz = e[0] + 9, e[2]
    W.omw(cx, cz, y - 3, [11.0, 10.8], "spruce_planks", sx=1.25)
    W.omw(cx, cz, y - 1, [10.6], HOUT, sx=1.25)
    W.omw(cx, cz, y, [12.0] * 6, None, sx=1.25)
    W.omw(cx, cz, y, [10.6], Mix(("hay_block[axis=x]", 3), ("red_wool", 1), ("white_wool", 1), seed=5), hol=1.3, sx=1.25)
    W.omw(cx, cz, y - 1, [8.8], "spruce_slab[type=bottom,waterlogged=true]", sx=1.25)
    W.omw(cx, cz, y - 1, [7.6], "water[level=0]", sx=1.25)
    W.omw(cx, cz, y - 2, [8.8], "smooth_quartz", sx=1.25)
    # the way in (west) and the way out (east): no bales
    W.vul(e[0] - 6, y, e[2] - 4, cx - 8, y + 3, e[2] + 3, None)
    W.vul(cx + 9, y, e[2] - 2, cx + 14, y + 3, e[2] + 1, None)
    W.vul(cx + 12, y - 1, e[2] - 2, cx + 15, y - 1, e[2] + 1, "spruce_planks")
    # foam: heaps on the rim and little puffs on the water, the middle lane stays open
    for k in range(34):
        a = k / 34 * 2 * PI
        if abs(math.sin(a)) < .45:
            continue
        px, pz = cx + 12.6 * math.cos(a), cz + 10.2 * math.sin(a)
        r = .8 + 1.0 * float(hash3(k, 1, 2, 5))
        W.bol(px, y + .9 + float(hash3(k, 2, 2, 5)), pz, r, "white_wool" if k % 3 else "guhs:wolkenblok_roze", keep=True)
    for q in (-1, 1):
        vlag(W, math.floor(cx + 12), y, math.floor(e[2] + q * 10), 7, "beer" if q < 0 else "zwaan", w=3)
    # jury table and a bench for the public
    jx, jz = math.floor(e[0]) - 2, math.floor(e[2]) - 12
    for k in range(5):
        tafel(W, jx + k, y, jz, "spruce_fence", "red_carpet" if k % 2 else "yellow_carpet")
        W.zet(jx + k, y, jz - 1, trap("spruce", "north"))
    for k in range(9):
        W.zet(jx - 2 + k, y, jz - 5, trap("spruce", "north"))


# =============================================================================================================================
def bouw(W, x=CX, y=VL, z=CZ, log=None):
    assert (x, z) == (CX, CZ), "het toernooiveld staat vast"
    tribune(W, "hert", 174, 288)
    tribune(W, "zwaan", 241, 375)
    tribune(W, "das", -24, 119, dak=True)
    tribune(W, "beer", 80, 188)
    koppen(W)
    lijstbaan(W)
    schietbaan(W)
    arena_rest(W)
    reuzentaart(W)
    plein(W)
    wegen_aankleding(W)
    toren(W)
    baan(W)
    # secrets under the stands: three centuries of fallen knabbels (Beer), the mole's flag (Das)
    nis(W, "beer", 134, inhoud="knabbels")
    nis(W, "das", 52, inhoud="vlag")
    zet_ankers(W, ankers())


def ankers(x=CX, y=VL, z=CZ):
    P, s = lijn()
    A = {}
    cx, cz, r = ARENA["beer"]
    w = math.sqrt(.5)
    A["z8_lijst"] = (cx + 4 * w, VL, cz - 4 * w)
    A["z8_lijstbaan_w"] = (cx - 44 * w + 2.6 * w, VL, cz - 44 * w - 2.6 * w)          # lane north of the tilt, west end
    A["z8_lijstbaan_o"] = (cx + 44 * w - 2.6 * w, VL, cz + 44 * w + 2.6 * w)          # lane south of the tilt, east end
    A["z8_trompetje_lijst"] = (cx + 8 * w, VL, cz - 8 * w)
    A["z8_mol_boven"] = (cx - 6 * w, VL, cz + 6 * w)
    A["z8_taart_midden"] = (CX, TAART[2][1], CZ + 3)
    A["anker_z8_taart_kers"] = (CX, TAART[2][1] + 1, CZ)
    A["z8_bavarois"] = (CX + 3, VL, CZ - 23)
    for k in range(4):
        a = PI / 4 + k * PI / 2
        A["z8_taart_team_%d" % (k + 1)] = (CX + .5 + 23.6 * math.cos(a), VL, CZ + .5 + 23.6 * math.sin(a))
    A["z8_taart_bruidstaart"] = (CX - 3, TAART[2][1], CZ - 1)
    for k, bx in enumerate(BANEN):
        A["z8_schietbaan_%d" % (k + 1)] = (bx, VL, -422)
    A["z8_schietbaan"] = (5126, VL, -419)
    A["z8_mispoes"] = (5122, VL, -418)
    A["z8_valkplatform"] = (5107, VL + 2, -432)
    A["z8_parade"] = (ARENA["zwaan"][0], VL + 1, ARENA["zwaan"][1])
    A["z8_das_arena"] = (ARENA["das"][0] + 2, VL, ARENA["das"][1])
    A["z8_zeephelling"] = (TX + 1, G0, TZ + 13)
    A["z8_badkuip"] = (TX + 4, G0, TZ + 12)
    A["z8_zeepkist_start"] = (P[2, 0], int(Y0), P[2, 2])
    A["z8_zeepkist_top"] = (TX, int(Y0), TZ + 9.5)
    A["anker_z8_zeepkist_lift_onder"] = (TX, G0, TZ)
    A["anker_z8_zeepkist_lift_boven"] = (TX, int(Y0), TZ)
    A["z8_zeepkist_lift_in"] = (TX, G0, TZ + 3)
    A["z8_zeepkist_lift_uit"] = (TX, int(Y0), TZ + 3)
    A["z8_finish"] = (FIN[0] - 18, int(Y1), FIN[2])
    A["anker_z8_schuimbad"] = (FIN[0], int(Y1), FIN[2])
    A["z8_zeepkist_jury"] = (P[-1, 0] - 1, int(Y1), P[-1, 2] - 10)
    A["z8_scorebord"] = (5170, VL, -428)
    A["z8_uilke"] = (5172, VL, -430)
    A["z8_brie_n"] = (5168, VL, -430)
    A["z8_beker"] = (5184, VL, -428)
    A["z8_lintjeskraam"] = (5154, VL, -416)
    A["anker_z8_lint"] = (5154, VL, -419)
    A["z8_veld"] = (CX + 26, VL, CZ)
    A["z8_rij_van_eer"] = (CX, VL, CZ + 26)
    for k, (px, pz) in enumerate(rij_van_eer()):
        A["anker_z8_rij_van_eer_%d" % (k + 1)] = (px, VL + 1, pz)
    A["anker_z8_vaandel_mol"] = (CX + 6, VL, CZ + 28)
    for o, hk in (("beer", _gang("beer", 80, 188, 2)), ("zwaan", _gang("zwaan", 241, 375, 2)), ("hert", _gang("hert", 174, 288, 2)), ("das", _gang("das", -24, 119, 2))):
        px, pz = _tp(o, hk, 7.4)
        A["z8_tribune_" + o] = (px, VL + 4, pz)
    px, pz = _tp("beer", _gang("beer", 80, 188, 4), 5.4)
    A["z8_minnestreel"] = (px, VL + 3, pz)
    A["z8_schat_tribune"] = _nisplek("beer", 134)
    A["z8_molvlag_tribune"] = _nisplek("das", 52)
    A["z8_opslag_das"] = (DAST[0] + 3, DAST_Y, DAST[1] - 2)
    A["z8_kleedkamer_beer"] = (BEERT[0] - 2, BEERT[1], BEERT[2] + 1)
    A["z8_hert_boom"] = (HERTB[0] - 8, HERTB_Y + 15, HERTB[1] - 1)
    for k, u in enumerate((-100, 100)):
        A["z8_veld_%s" % ("w" if u < 0 else "o")] = (CX + u, None, CZ)
    # walk points on the cake for the cake knights (28)
    n = 0
    for (rad, yy, m, fase) in ((16.0 - .6, 69, 10, .25), (10.9 - .5, 73, 8, .2), (4.9, 77, 4, .75), (21.3, VL, 6, .3)):
        for k in range(m):
            a = fase + k / m * 2 * PI
            n += 1
            A["z8_taart_loop_%02d" % n] = (CX + .5 + rad * math.cos(a), yy, CZ + .5 + rad * math.sin(a))
    A = {k: v for k, v in A.items() if v[1] is not None}
    return {k: (int(math.floor(v[0])), int(v[1]), int(math.floor(v[2]))) for k, v in A.items()}


def _gang(orde, a0, a1, k):
    """Angle of the k-th aisle of a stand."""
    r = ARENA[orde][2] + 1
    n = max(3, int(round(math.radians(a1 - a0) * r / 16)))
    return a0 + (a1 - a0) * (min(k, n - 1) + .5) / n


def _nisplek(orde, hoek):
    cx, cz, r = ARENA[orde]
    a = math.radians(hoek)
    return (cx + (r + 11.2) * math.cos(a), VL, cz + (r + 11.2) * math.sin(a))


if __name__ == "__main__":
    print(meet())
    print(schrijf_baan())
