"""Het Piep Paradijs: the ground plan (terrain, ledge wall, water, graded half-step paths) on one array over the whole basin.

Hooked into tools/vadsrijk/vasteland: plan_vl.kolom calls toepassen() at the very end (after the graded roads, so the roads, tunnels
and everything OUTSIDE the mountain ring stay exactly what they were); maak_vl calls kleur() (surface / rock colours) and
pp_bouw.plak() (paths' slabs, buildings, trees, plants).

  plan()  the arrays over [X0, X1) x [Z0, Z1): top (top solid y), wl (water y or -1), bov (surface code BOV), pad2 (walk surface x2 of
          path cells, else -1), soortp (path kind), wand (ring rock), rij (ledge row), mag (the columns this plan takes over)
"""
import math
import os
import sys

import numpy as np
from scipy import ndimage, sparse
from scipy.sparse import csgraph
from scipy.spatial import cKDTree

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
sys.path.insert(0, HIER)
sys.path.insert(0, os.path.join(VR, "vasteland"))
sys.path.insert(0, VR)
import pp_indeling as I  # noqa: E402
import zeenaad as ZN  # noqa: E402

VERSIE = 1
X0, X1, Z0, Z1 = 4505, 5396, -1804, -956       # (X0 / Z0 shift only by multiples of 7: the tree grid hangs on them)
NX, NZ = X1 - X0, Z1 - Z0
CACHE = os.path.join(VR, "_cache", "piep_plan.npz")
RICHEL_B = 7.0          # ledge width
RAND_PLAN = 16          # the mouths: the plan's own road stays for rr > ri - RAND_PLAN
WAND_TOT = 130           # ledge rows / trees / green up to this far into the ring

BOV = ["gras", "zand", "rzand", "meerzand", "klei", "grind", "mosk", "p1", "p2", "p3", "pr", "pg", "pad", "cd", "grindpad", "hout",
       "rots", "mos", "aarde", "parel", "veld", "podzol", "plan"]
B = {n: i for i, n in enumerate(BOV)}
KIND = {"": 0, "steen": 1, "aarde": 2, "hout": 3, "plein": 4, "zand": 5}


def sstep(t):
    t = np.clip(t, 0, 1)
    return t * t * (3 - 2 * t)


def gauss(X, Z, cx, cz, r):
    return np.exp(-((X - cx) ** 2 + (Z - cz) ** 2) / (2 * r * r))


def meer_r(X, Z):
    return 70 + (ZN.ruis2(X, Z, 25, 65) - 0.5) * 30


def heuvels(X, Z):
    def weg(naam, f):
        dx, dz, r = I.WIJKEN[naam]
        x, z = I.P(dx, dz)
        return sstep(1 - np.hypot(X - x, Z - z) / (r * f))
    w1, w2 = weg("muisjesheuvels", 1.5), weg("theewijkje", 1.6)
    w3 = weg("wolkenweide", 1.3)
    bult = np.zeros(np.shape(X))
    for (dx, dz, r, a) in [(-176, 106, 14, 4), (-190, 128, 16, 6), (-136, 166, 14, 5), (-206, 152, 15, 6), (-112, 68, 12, 4),
                           (-168, 178, 13, 5), (-222, -104, 14, 5), (-206, -188, 16, 6), (-118, -112, 12, 4), (-238, -152, 12, 5),
                           (-150, 78, 12, 5), (196, 84, 16, 3), (232, 120, 18, 4), (200, 142, 15, 3)]:
        x, z = I.P(dx, dz)
        bult = bult + a * gauss(X, Z, x, z, r * 0.6)
    n = ZN.ruis2(X, Z, 31, 91) - 0.5
    return bult + n * (1.0 + 5.0 * np.maximum(np.maximum(w1, w2 * 0.25), w3 * 0.5))


class Lijn:
    """Distance to a polyline over the domain arrays (only within maxd), + t along it."""

    def __init__(self, pts):
        self.pts = np.asarray(pts, float)
        L = np.r_[0, np.cumsum(np.hypot(*np.diff(self.pts, axis=0).T))]
        self.t = L / max(L[-1], 1e-9)
        self.lang = L[-1]
        self.boom = cKDTree(self.pts)

    def afstand(self, X, Z, maxd):
        d = np.full(X.shape, 1e9)
        t = np.zeros(X.shape)
        a, b = self.pts.min(0) - maxd, self.pts.max(0) + maxd
        m = (X >= a[0]) & (X <= b[0]) & (Z >= a[1]) & (Z <= b[1])
        if m.any():
            dd, i = self.boom.query(np.c_[X[m], Z[m]], distance_upper_bound=maxd)
            ok = np.isfinite(dd)
            i = np.minimum(i, len(self.t) - 1)
            d[m] = np.where(ok, dd, 1e9)
            t[m] = self.t[i]
        return d, t


# houses: how far the level pad reaches round the middle, and its floor offset above the local ground
PADR = {"theepot": 3, "kopje": 4, "wortel": 2, "koepel": 3, "schelp": 3, "raadhuis": 4, "molen": 3, "kraamkamer": 6, "badhuis": 2}
FLAT = [   # (dx, dz, radius, shoulder)
    (I.PLEIN[0], I.PLEIN[1], 22, 12), (*I.WIJKEN["theewijkje"][:2], 12, 12), (*I.KRAAMKAMER, 13, 6), (I.KRAAMKAMER[0], I.KRAAMKAMER[1] + 12, 12, 6),
    (*I.VAKANTIE, 20, 10), (*I.ZANGKOM, 25, 8), (*I.THEETUIN, 10, 6), (*I.NEST, 5, 5), (*I.WEIDE, 8, 10), (-62, 196, 40, 16),
]


def _waterval_geo(naam):
    """(x, z) of the waterfall's foot, the outward unit vector, half width."""
    import plan_vl as PL
    for n, dx, dz, br in I.WATERVALLEN:
        if n != naam:
            continue
        L = math.hypot(dx, dz)
        ux, uz = dx / L, dz / L
        for r in np.arange(230, 340, 0.25):
            x, z = I.P(ux * r, uz * r)
            rr, ri, _ = PL.ring_maat(np.array([x]), np.array([z]))
            if rr[0] >= ri[0] - bult_in(np.array([x]), np.array([z]))[0]:
                return x, z, ux, uz, br
    raise KeyError(naam)


def bult_in(X, Z):
    """How far the wall bulges into the basin: the rock buttress with the secret cave behind De Sluierval (the barrier starts 3
    blocks inside the real cliff edge, so a cave must lie in front of it)."""
    n, dx, dz, br = I.WATERVALLEN[0]
    L = math.hypot(dx, dz)
    ux, uz = dx / L, dz / L
    u = (X - I.CX) * -uz + (Z - I.CZ) * ux
    v = (X - I.CX) * ux + (Z - I.CZ) * uz
    return np.where(v > 200, 15.0 * np.exp(-(np.abs(u) / 14.0) ** 4), 0.0)


def _envelop(t, m, boven, g=0.30):
    """Smallest g-Lipschitz majorant (boven) / largest minorant of t on mask m (8-neighbour geodesic): a shortest path with a
    virtual source that is joined to every cell at cost (C - t)."""
    s = 1 if boven else -1
    nr = np.full(m.shape, -1, np.int64)
    I_, K_ = np.nonzero(m)
    n = len(I_)
    nr[I_, K_] = np.arange(n)
    val = (t[I_, K_] * s).astype(np.float64)
    val = np.maximum(val, -1e5)
    C = val.max() + 1.0
    r, k, w = [np.full(n, n)], [np.arange(n)], [C - val]
    for dx, dz, q in ((1, 0, g), (0, 1, g), (1, 1, g * 1.414), (1, -1, g * 1.414)):
        a, b = I_ + dx, K_ + dz
        ok = (a < m.shape[0]) & (b >= 0) & (b < m.shape[1])
        j = np.where(ok, nr[np.minimum(a, m.shape[0] - 1), np.clip(b, 0, m.shape[1] - 1)], -1)
        ok = j >= 0
        r.append(np.nonzero(ok)[0])
        k.append(j[ok])
        w.append(np.full(ok.sum(), q))
        r.append(j[ok])
        k.append(np.nonzero(ok)[0])
        w.append(np.full(ok.sum(), q))
    G = sparse.csr_matrix((np.concatenate(w), (np.concatenate(r), np.concatenate(k))), shape=(n + 1, n + 1))
    d = csgraph.dijkstra(G, indices=n)[:n]
    uit = t.astype(np.float64).copy()
    uit[I_, K_] = (C - d) * s
    return uit


def _route(X, Z, mask, nat, naam):
    """A little path from a house's sill to the nearest path cell, round the other houses (Dijkstra on 1-block cells)."""
    import heapq
    hu = I.HUIZEN[naam]
    sx, sz = I.P(*I.deur(hu, 2))
    i0, k0 = int(round(sx)) - X0, int(round(sz)) - Z0
    R_ = 70
    a0, b0 = i0 - R_, k0 - R_
    kost = np.where(nat[a0:a0 + 2 * R_, b0:b0 + 2 * R_], 12.0, 1.0)
    xx, zz = X[a0:a0 + 2 * R_, b0:b0 + 2 * R_], Z[a0:a0 + 2 * R_, b0:b0 + 2 * R_]
    nx, nz = round(math.cos(hu["ang"])), round(math.sin(hu["ang"]))
    for n, h in I.HUIZEN.items():
        x, z = I.P(h["dx"], h["dz"])
        d = np.hypot(xx - x, zz - z)
        if n == naam:
            voor = (xx - x) * nx + (zz - z) * nz
            kost += np.where((d < h["r"] + 3) & (voor < h["sill"]), 500.0, 0)
        else:
            kost += np.where(d < h["r"] + 3.5, 500.0, np.where(d < h["r"] + 6, 1.5, 0))
    for dx, dz in I.KAASMARKT:
        x, z = I.P(dx, dz)
        kost += np.where(np.hypot(xx - x, zz - z) < 5, 500.0, 0)
    doel = mask[a0:a0 + 2 * R_, b0:b0 + 2 * R_] & (kost < 400)
    dist, van = {(R_, R_): 0.0}, {}
    q = [(0.0, R_, R_)]
    eind = None
    while q:
        d, i, k = heapq.heappop(q)
        if d > dist[(i, k)]:
            continue
        if doel[i, k]:
            eind = (i, k)
            break
        for di, dk in ((1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (1, -1), (-1, 1), (-1, -1)):
            a, b = i + di, k + dk
            if 0 <= a < 2 * R_ and 0 <= b < 2 * R_:
                nd = d + kost[a, b] * (1.414 if di and dk else 1.0)
                if nd < dist.get((a, b), 1e18):
                    dist[(a, b)] = nd
                    van[(a, b)] = (i, k)
                    heapq.heappush(q, (nd, a, b))
    rij = []
    while eind is not None:
        rij.append((eind[0] + a0 + X0, eind[1] + b0 + Z0))
        eind = van.get(eind)
    rij = rij[::-1]
    return rij[3:-1:5] + rij[-1:] if len(rij) > 4 else rij[-1:]


def _bereken():
    import plan_vl as PL
    xs = np.arange(X0, X1, dtype=np.float64)
    zs = np.arange(Z0, Z1, dtype=np.float64)
    X, Z = np.meshgrid(xs, zs, indexing="ij")
    rr, ri, ro = PL.ring_maat(X, Z)
    kh, meer, bed = PL.kom(X, Z, rr, ri)
    rh = PL.ring_hoogte(X, Z, rr, ri, ro)
    lr = meer_r(X, Z)
    s = np.clip((rr - lr) / 30.0, 0, 1)
    binnen = rr <= ri
    ri_b = ri - bult_in(X, Z)
    h = kh + heuvels(X, Z) * s
    voet = sstep((rr - (ri_b - 14)) / 14.0)
    h = h + voet * 4
    bov = np.full(X.shape, B["gras"], np.uint8)
    hs = ZN.hash01(X, Z, 901)
    hs2 = ZN.hash01(X, Z, 902)

    def op(a, dx, dz):
        x, z = I.P(dx, dz)
        return float(a[int(round(x)) - X0, int(round(z)) - Z0])
    # ---- level pads (the plaza and quarters first, the houses take their pad's level)
    niveau = {}
    for dx, dz, r, ov in FLAT:
        x, z = I.P(dx, dz)
        d = np.hypot(X - x, Z - z)
        hy = math.floor(op(h, dx, dz)) + 0.02
        if (dx, dz) == I.ZANGKOM:
            hy = 65.02                    # the singing bowl's floor: walk surface y 66, well above the lake (surface y 63)
        h = np.where(d < r + ov, hy + (h - hy) * sstep((d - r) / ov), h)
    for naam, hu in I.HUIZEN.items():
        x, z = I.P(hu["dx"], hu["dz"])
        d = np.hypot(X - x, Z - z)
        r = hu["r"] + PADR[hu["soort"]]
        hy = math.floor(max(op(h, hu["dx"], hu["dz"]), 64)) + {"wortel_3": 2}.get(naam, 0) + 0.02      # (wortel_3: level with kopje_5's door)
        h = np.where(d < r + 6, hy + (h - hy) * sstep((d - r) / 6), h)
        niveau[naam] = int(math.floor(hy)) + 1
    for pid, dx, dz in I.PICKNICK:
        if pid == "pp_picknick_3":
            continue
        x, z = I.P(dx, dz)
        d = np.hypot(X - x, Z - z)
        hy = math.floor(op(h, dx, dz)) + 0.02
        h = np.where(d < 9, hy + (h - hy) * sstep((d - 4) / 5), h)
    # ---- the shore: a grassy slope with a narrow sandy rim; the Bubbelstrandje
    ov = (rr >= lr) & (rr < lr + 9)
    h = np.where(ov, np.minimum(h, 62.3 + (rr - lr) * 0.30), h)
    bov = np.where((rr >= lr) & (rr < lr + 2.2), np.where(hs < 0.4, B["rzand"], B["zand"]), bov)
    bx, bz, br = I.WIJKEN["bubbelstrandje"]
    x, z = I.P(bx, bz)
    db = np.hypot((X - x) / 1.45, Z - z) + (ZN.ruis2(X, Z, 9, 903) - 0.5) * 5
    strand = (db < br) & ~meer
    vlek = ZN.ruis2(X, Z, 5, 904)
    bov = np.where(strand, np.where(vlek < 0.45, B["rzand"], B["zand"]), bov)
    h = np.where(strand & (rr < lr + 22), np.minimum(h, 62.3 + (rr - lr) * 0.18), h)
    # ---- the lake
    bed = 61 - 6 * (1 - (rr / np.maximum(lr, 1)) ** 2)
    h = np.where(meer, np.minimum(h, bed), h)
    wl = np.where(meer, 62.0, -1.0)
    bov = np.where(meer, np.where(hs < 0.5, B["meerzand"], np.where(hs < 0.85, B["zand"], B["klei"])), bov)
    for naam, (dx, dz, r, hh) in I.EILANDEN.items():
        x, z = I.P(dx, dz)
        d = np.hypot(X - x, Z - z) / (r * (1 + 0.14 * (ZN.ruis2(X, Z, 6, 93) - 0.5)))
        top = 62 + hh * (1 - d ** 2) + 0.9
        m = d < 1
        h = np.where(m, np.maximum(h, top), h)
        voetje = (d >= 1) & (d < 1.7)
        h = np.where(voetje & meer, np.maximum(h, 61.5 - (d - 1) * 8), h)
        wl = np.where(m, -1, wl)
        bov = np.where(m, np.where(d < 0.84, B["gras"], np.where(hs < 0.4, B["rzand"], B["zand"])), bov)
    # ---- brooks (the water goes down in little cascades) and the pools under the falls
    geul = np.zeros(X.shape, bool)
    beekd = np.full(X.shape, 1e9)
    for naam, pts, bw in I.BEEKJES:
        L = Lijn(I.lijn(pts))
        d, t = L.afstand(X, Z, 12)
        hw = bw / 2.0 + (ZN.ruis2(X, Z, 11, 905) - 0.5) * 0.8
        if naam == "Paradijsbeek":
            lv = np.full(X.shape, 62.0)
        elif naam == "Fluisterbeek":
            lv = np.floor(62 + 10.5 * (1 - t) ** 1.2)
        else:
            lv = np.floor(62 + 11.5 * (1 - t) ** 1.2)
        dal = (d < hw + 8) & (wl < 0) & binnen
        if naam == "Paradijsbeek":
            rand = np.where(rr < lr + 9, h, lv + 1.2 + (h - lv - 1.2).clip(0) * sstep((d - hw) / 8.0))
            h = np.where(dal, np.minimum(h, np.maximum(rand, 62.4)), h)
        else:
            h = np.where(dal, np.minimum(h, lv + 0.5 + (h - lv - 0.5).clip(0) * sstep((d - hw) / 7.0)), h)
        g = (d < hw) & ~meer & (binnen | (naam == "Paradijsbeek")) & (rr < ri + 1)
        wl = np.where(g, np.where(wl >= 0, np.minimum(np.where(wl >= 0, wl, 99), lv), lv), wl)
        diep = 2.4 if naam == "Paradijsbeek" else 1.0
        h = np.where(g, np.minimum(h, lv - 1 - diep * (d < hw * 0.6)), h)
        bov = np.where(g, np.where(hs < 0.45, B["grind"], np.where(hs < 0.75, B["zand"], B["mosk"])), bov)
        geul |= g
        beekd = np.minimum(beekd, d)
    poelen = []
    for naam, dx, dz, br_ in I.WATERVALLEN:
        fx, fz, ux, uz, bw = _waterval_geo(naam)
        px, pz = fx - ux * (bw * 0.5 + 2), fz - uz * (bw * 0.5 + 2)
        d = np.hypot(X - px, Z - pz)
        lvp = 73 if naam != "fluisterval" else 72
        m = (d < bw + 3.5 + (ZN.ruis2(X, Z, 6, 906) - 0.5) * 2) & (rr < ri_b)
        rand = (d < bw + 8) & ~m & (rr < ri_b) & ~geul
        h = np.where(rand, np.maximum(h, lvp + 0.4 - 0.0 * d), h)
        wl = np.where(m, lvp, wl)
        h = np.where(m, lvp - 2.5, h)
        bov = np.where(m, np.where(hs < 0.5, B["grind"], B["mosk"]), bov)
        geul |= m
        poelen.append((naam, fx, fz, ux, uz, bw, lvp))
    # a brook meets its pool at the pool's level
    # ---- the flower fields
    veld = np.full(X.shape, -1, np.int8)
    for vi, (dx, dz, bw, ln, ang, kl) in enumerate(I.VELDEN):
        x, z = I.P(dx, dz)
        a = math.radians(ang)
        u = (X - x) * math.cos(a) + (Z - z) * math.sin(a)
        v = -(X - x) * math.sin(a) + (Z - z) * math.cos(a)
        golf = 2.5 * np.sin(u / 9.0)
        m = (np.abs(u) < ln / 2) & (np.abs(v - golf) < bw / 2) & (wl < 0) & (rr < ri - 12)
        veld = np.where(m, vi, veld)
    # ---- the paths: mask + kind, then one graded height field
    W = PL.wegen()
    pins = []          # (mask, level)
    paden = list(I.PADEN)
    for naam, pid in (("tunnel_w", "Westpad"), ("tunnel_z", "Zuidpad"), ("pas_no", "Paspad")):
        wi = [w[0] for w in PL.WEGEN].index(naam)
        idx = np.nonzero(W["wid"] == wi)[0]
        p = W["xz"][idx]
        prr, pri, _ = PL.ring_maat(p[:, 0], p[:, 1])
        m = (prr < pri - RAND_PLAN + 5) & (prr > pri - RAND_PLAN - 6) & (np.hypot(p[:, 0] - I.CX, p[:, 1] - I.CZ) > 200)
        q = p[m] - np.array([I.CX, I.CZ])
        if naam == "tunnel_w" and len(q) > 1 and q[0][0] > q[-1][0]:
            q = q[::-1]
        buiten_eerst = np.hypot(*q[0]) > np.hypot(*q[-1])
        if not buiten_eerst:
            q = q[::-1]
        k = [i for i, pd in enumerate(paden) if pd[0] == pid][0]
        rest = [pt for pt in paden[k][1] if math.hypot(*pt) < math.hypot(*q[-1]) - 8]
        paden[k] = (paden[k][0], [tuple(q[0]), tuple(q[len(q) // 2]), tuple(q[-1])] + rest, paden[k][2], paden[k][3])
        j = idx[m][int(np.argmin(np.abs(prr[m] - (pri[m] - RAND_PLAN - 0.5))))]
        x, z = W["xz"][j]
        pins.append(("band", x, z, float(W["hp"][j]) + 1.0))
    soortp = np.zeros(X.shape, np.uint8)
    volg = {"aarde": 1, "steen": 2, "hout": 3}
    prio = np.zeros(X.shape, np.uint8)
    punten = []
    ok_gebied = rr < ri - RAND_PLAN + 0.5

    def leg(pts, breed, kind):
        nonlocal soortp, prio
        L = Lijn(I.lijn(pts))
        d, _ = L.afstand(X, Z, breed / 2 + 2)
        m = (d < breed / 2.0 + 0.3) & ok_gebied & (prio <= volg[kind])
        soortp = np.where(m, KIND[kind], soortp)
        prio = np.where(m, volg[kind], prio)
        punten.append(L.pts)
    for naam, pts, breed, kind in paden:
        leg(pts, breed, kind)

    def schijf(dx, dz, r, kind, golf=0.0):
        nonlocal soortp, prio
        x, z = I.P(dx, dz)
        d = np.hypot(X - x, Z - z) / (1 + golf * np.sin(np.arctan2(Z - z, X - x) * 3))
        m = d < r
        soortp = np.where(m, KIND[kind], soortp)
        prio = np.where(m, 3, prio)
        return m
    plein = schijf(*I.PLEIN, I.PLEIN_R, "plein", 0.08)
    pins.append(("mask", plein, None, math.floor(op(h, *I.PLEIN)) + 1.0))
    thee = schijf(*I.WIJKEN["theewijkje"][:2], 6.5, "steen")
    pins.append(("mask", thee, None, math.floor(op(h, *I.WIJKEN["theewijkje"][:2])) + 1.0))
    # the doors: a little path from every sill to the nearest path
    for naam, hu in I.HUIZEN.items():
        sx, sz = I.deur(hu)
        kind = "aarde" if hu["soort"] == "wortel" else "steen"
        rij_ = _route(X, Z, soortp > 0, wl >= 0, naam)
        s2 = I.deur(hu, 2)
        pts = [(sx, sz), s2] + [(q[0] - I.CX, q[1] - I.CZ) for q in rij_]
        leg(pts, 2, kind)
        x, z = I.P(sx, sz)
        m = (np.abs(X - x) < 1.6) & (np.abs(Z - z) < 1.6)
        soortp = np.where(m & (prio <= 2), KIND[kind], soortp)
        prio = np.where(m, np.maximum(prio, volg[kind]), prio)
        pins.append(("mask", m, None, float(niveau[naam])))
    # the Zangkom's floor + aisle and the Wensboom's terrace stay level
    x, z = I.P(*I.ZANGKOM)
    d = np.hypot(X - x, Z - z)
    m = ((d < 10) & (X <= x)) | ((X < x) & (X > x - 24) & (np.abs(Z - z) < 2.5))
    soortp = np.where(m, KIND["steen"], soortp)
    prio = np.where(m, 3, prio)
    pins.append(("mask", m, None, 66.0))
    mask = soortp > 0
    doel = ndimage.uniform_filter(np.where(meer & (wl >= 0), 63.0, np.floor(h) + 1), 5)
    lo, hi = _envelop(doel, mask, False), _envelop(doel, mask, True)
    v = (lo + hi) / 2
    # bridges: at least this walk surface over water
    nat = (wl >= 0) & mask
    minb = np.where(nat, wl + 2, -1e6)
    houtm = soortp == KIND["hout"]
    minb = np.where(houtm, np.maximum(minb, 64.0), minb)
    pb = Lijn(I.lijn([b for b in I.BEEKJES if b[0] == "Paradijsbeek"][0][1])).afstand(X, Z, 6)[0]
    minb = np.where(mask & (pb < 3.0) & ~meer, 66.0, minb)                # the Zeilbootje passes under these
    x, z = I.P(0, -45)
    minb = np.where(houtm & (np.abs(X - x) < 3) & (np.abs(Z - z) < 5), 67.0, minb)      # the Noordbrug's arch
    v = _envelop(np.maximum(v, minb), mask, True)
    for soort, a, b, niv in pins:
        pm = a & mask if soort == "mask" else mask & (np.hypot(X - a, Z - b) < 3.2)
        if not pm.any():
            continue
        bron = np.where(pm, niv, -1e6)
        onder = _envelop(np.where(pm, niv, -1e5), mask, True)              # niv - g * d
        boven = _envelop(np.where(pm, niv, 1e5), mask, False)              # niv + g * d
        v = np.clip(v, np.where(mask, onder, -1e9), np.where(mask, boven, 1e9))
        del bron
    v = (_envelop(v, mask, False) + _envelop(v, mask, True)) / 2        # (two door sills that pull apart share the difference)
    pad2 = np.where(mask, np.round(v * 2), -1).astype(np.int16)
    vs = pad2 / 2.0
    # the ground under and beside the paths
    brug = mask & ((wl >= 0) | houtm)
    houtm_w = houtm & (wl >= 0)
    landpad = mask & ~brug
    h = np.where(landpad, np.floor(vs) - 1 + 0.01, h)
    di, (ix, iz) = ndimage.distance_transform_edt(~landpad, return_indices=True)
    pv = np.floor(vs[ix, iz]) - 1
    berm = (di > 0) & (di < 6) & (wl < 0) & binnen & ~mask
    f = sstep((di - 1) / 5)
    h = np.where(berm, pv + 0.4 + (h - pv - 0.4) * f, h)
    houtland = houtm & (wl < 0)                      # a bridge head on land: ground just under the deck
    h = np.where(houtland, np.minimum(np.maximum(h, np.floor(vs) - 2), np.floor(vs) - 1 + 0.01), h)
    # ---- the plan's own road near the three mouths: ease onto its ground
    blend = np.zeros(X.shape)
    planh = h.copy()
    houd = np.zeros(X.shape, bool)
    for soort, a, b, niv in pins:
        if soort != "band":
            continue
        L_ = math.hypot(a - I.CX, b - I.CZ)
        mx, mz = a + (a - I.CX) / L_ * RAND_PLAN, b + (b - I.CZ) / L_ * RAND_PLAN
        i0, i1 = int(mx) - X0 - 40, int(mx) - X0 + 40
        k0, k1 = int(mz) - Z0 - 40, int(mz) - Z0 + 40
        sl = (slice(i0, i1), slice(k0, k1))
        c = PL.kolom(X[sl], Z[sl], piep=False)
        a_ = sstep(1 - (c["weg_d"] - c["weg_hw"] - 1.0) / 7.0) * sstep((rr[sl] - (ri[sl] - 26)) / 8.0)
        blend[sl] = np.maximum(blend[sl], np.where(binnen[sl], a_, 0))
        planh[sl] = np.where(a_ > 0, c["h"], planh[sl])
        houd[sl] |= (c["weg_d"] < c["weg_hw"] + 1.2) & (rr[sl] > ri[sl] - RAND_PLAN) & binnen[sl]
    m = (blend > 0) & ~mask & ~geul
    h = np.where(m, h * (1 - blend) + planh * blend, h)
    # ---- integer ground + water that is always contained
    top = np.floor(h).astype(np.int32)
    schort = ndimage.maximum_filter(np.where(houd, np.floor(planh), 0), 3).astype(np.int32)          # beside a mouth's apron: one step down
    naast = (schort > 0) & ~houd & ~mask & (wl < 0) & binnen
    top = np.where(naast, np.maximum(top, schort - 1), top)
    wl = np.where(wl >= top + 1, wl, -1).astype(np.int32)
    wbuur = ndimage.maximum_filter(wl, 3)
    droog = (wl < 0) & binnen & ~houd
    fix = droog & (wbuur > top) & ~houtland
    top = np.where(fix, wbuur, top)
    # (a raised bank next to a path stays below its slab)
    # ---- the ledge wall (inside of the ring)
    din = rr - ri
    wand = rr > ri_b
    warp = np.abs((ZN.ruis2(X, Z, 41, 95) - 0.5) * 18 + (ZN.ruis2(X, Z, 13, 96) - 0.5) * 8)
    e = np.maximum(din, 0) + warp * np.clip((din - 5) / 6.0, 0, 1)
    rij = np.floor(np.maximum(e, 0) / RICHEL_B) + 1
    stap_h = 24 + 8 * (ZN.ruis2(X, Z, 57, 97) - 0.5)
    hv = 74.0 + (ZN.ruis2(X, Z, 60, 907) - 0.5) * 4
    # near the pass the first rows are doubled (the notch's sides stay sheer)
    wi = [w[0] for w in PL.WEGEN].index("pas_no")
    dp, _ = cKDTree(W["xz"][W["wid"] == wi]).query(np.c_[X.ravel(), Z.ravel()], distance_upper_bound=80)
    bijpas = np.where(np.isfinite(dp), dp, 99).reshape(X.shape)
    extra = np.where(bijpas < 66, 1.0, 0.0)
    rwand = np.minimum(rh, hv + (rij + extra) * stap_h + 1.6 * (ZN.ruis2(X, Z, 5, 98) - 0.5))
    ringm = wand & (rr < ro)
    top = np.where(ringm, np.floor(rwand), top).astype(np.int32)
    wl = np.where(ringm, -1, wl)
    # the ledges are green, fading raggedly to the bare crest: fingers and patches between ~55 and ~125 blocks behind the edge
    rafel = (ZN.ruis2(X, Z, 34, 921) - 0.5) * 70 + (ZN.ruis2(X, Z, 13, 922) - 0.5) * 34 + (ZN.ruis2(X, Z, 5, 923) - 0.5) * 12
    breed = np.maximum(ro - ri, 1)
    schaal = np.clip(breed / 220.0, 0.5, 1)
    groen = np.where(din < 0.5 * breed, np.clip((88 * schaal + rafel * schaal - din) / 14.0, 0, 1), 0)      # (never over the crest)
    pl_hoogte = np.floor(rh + 0.5)
    vol_hoog = ringm & (rwand >= rh - 1e-6)                        # up on the mountain itself: the plan's own (rounded) height
    top = np.where(vol_hoog, pl_hoogte, top).astype(np.int32)
    richel = ringm & ~vol_hoog
    bov = np.where(ringm, np.where((hs < groen) | richel, np.where(hs2 < 0.22, B["mos"], B["gras"]), B["plan"]), bov)
    # ---- the surface of the paths
    c1 = np.where(hs < 0.45, B["p1"], np.where(hs < 0.8, B["p2"], B["p3"]))
    droogpad = ~(brug & (wl >= 0))                  # (under a bridge: the brook bed stays)
    bov = np.where((soortp == KIND["steen"]) & droogpad, c1, bov)
    bov = np.where((soortp == KIND["aarde"]) & droogpad, np.where(hs < 0.75, B["pad"], B["cd"]), bov)
    px, pz = I.P(*I.PLEIN)
    dpl = np.hypot(X - px, Z - pz)
    ringetje = ((np.floor(dpl) % 4 == 0) & (dpl > 3)) | ((np.abs(np.sin(4 * np.arctan2(Z - pz, X - px))) < 0.08) & (dpl > 4))
    bov = np.where(soortp == KIND["plein"], np.where(dpl < 3, B["pg"], np.where(ringetje, B["pr"], np.where(hs < 0.5, B["p1"], np.where(
        hs < 0.8, B["p2"], B["pg"])))), bov)
    bov = np.where((soortp == KIND["hout"]) & droogpad, B["hout"], bov)
    bov = np.where((veld >= 0) & (soortp == 0), B["veld"], bov)
    mag = binnen & ~houd
    mag |= ringm & (rr < ri + np.minimum(WAND_TOT, 0.5 * (ro - ri)))              # (never over the crest: the outside stays)
    return dict(top=top.astype(np.int16), wl=wl.astype(np.int16), bov=bov.astype(np.uint8), pad2=pad2, soortp=soortp, veld=veld,
                wand=ringm, rij=rij.astype(np.int8), mag=mag, houd=houd, brug=brug, rr=rr.astype(np.float32), ri=ri.astype(np.float32),
                ro=ro.astype(np.float32), beekd=np.minimum(beekd, 99).astype(np.float32), richel=richel, bijpas=bijpas.astype(np.float32),
                poelen=np.array([(p[1], p[2], p[3], p[4], p[5], p[6]) for p in poelen]),
                niv_n=np.array(list(niveau)), niv_v=np.array([niveau[k] for k in niveau]), versie=np.int32(VERSIE))


_PLAN = None


def plan(opnieuw=False):
    global _PLAN
    if _PLAN is not None:
        return _PLAN
    import hashlib
    sl = hashlib.md5(open(__file__, "rb").read() + open(I.__file__, "rb").read()).hexdigest()
    if os.path.exists(CACHE) and not opnieuw:
        d = np.load(CACHE)
        if str(d["sleutel"]) == sl:
            _PLAN = {k: d[k] for k in d.files}
    if _PLAN is None:
        _PLAN = _bereken()
        _PLAN["sleutel"] = np.array(sl)
        os.makedirs(os.path.dirname(CACHE), exist_ok=True)
        np.savez_compressed(CACHE, **_PLAN)
    _PLAN["niveau"] = {str(k): int(v) for k, v in zip(_PLAN["niv_n"], _PLAN["niv_v"])}
    return _PLAN


def raakt(X, Z):
    return not (X.min() >= X1 or X.max() < X0 or Z.min() >= Z1 or Z.max() < Z0)


def _ik(X, Z):
    i = np.asarray(X, np.int64) - X0
    k = np.asarray(Z, np.int64) - Z0
    ok = (i >= 0) & (i < NX) & (k >= 0) & (k < NZ)
    return np.clip(i, 0, NX - 1), np.clip(k, 0, NZ - 1), ok


def toepassen(X, Z, c):
    """Put the Paradise into column data c (plan_vl.kolom, after the roads). Only the basin and the inside of the ring."""
    if not raakt(X, Z):
        return
    D = plan()
    i, k, ok = _ik(X, Z)
    mag = ok & D["mag"][i, k]
    if not mag.any():
        return
    wand = D["wand"][i, k] & mag
    grond = mag & ~wand
    top, wl = D["top"][i, k].astype(np.int32), D["wl"][i, k].astype(np.int32)
    soort = c["soort"]
    # the ring: only its height (the tunnels / culvert keep their carved space under it; the pass's notch stays)
    notch = (c["weg_kind"] == 2) & (c["weg_d"] < c["weg_hw"] + 1.7)
    rots = wand & np.isin(soort, (4, 8, 10)) & ~notch
    bult = wand & (c["rr"] <= c["ri"])
    c["h"][rots] = top[rots]
    c["opp"][rots] = np.where(D["bov"][i, k][rots] == B["plan"], c["opp"][rots], 0)
    c["h"][bult] = top[bult]
    c["w"][bult] = -1
    soort[bult] = 4
    c["opp"][bult] = 0
    # the basin
    c["h"][grond] = top[grond]
    c["w"][grond] = wl[grond]
    c["opp"][grond] = 0
    soort[grond] = np.where(wl[grond] >= 0, 3, 0)
    vrij = grond | bult
    for n, v in (("carve0", -1), ("carve1", -1), ("cul_bed", -1)):
        c[n][vrij] = v
    c["weg"][vrij] = False
    c["weg_d"][vrij] = 1e9
    c["hoofdbrug"][vrij] = False
    c["tunnelvloer"][vrij] = False
    c["piep"] = np.where(mag, np.where(wand, 2, 1), 0).astype(np.int8)
    c["piep_bov"] = np.where(mag & (rots | bult | grond), D["bov"][i, k], B["plan"])
    c["piep_rots"] = rots | bult
    # (no generic trees / plants of the plan here: pp_bouw plants the Paradise)
    c["zone"][:] = np.where(grond, 9, c["zone"])


# ---------------------------------------------------------------------------------------------------- colours (maak_vl)
BOV_BLOK = {"gras": "minecraft:grass_block[snowy=false]", "zand": "minecraft:sand", "rzand": "guhs:roze_zand",
            "meerzand": "guhs:bloesemmeertje_meerzand", "klei": "minecraft:clay", "grind": "minecraft:gravel",
            "mosk": "minecraft:mossy_cobblestone", "p1": "guhs:pastelbaksteen_vanille", "p2": "guhs:pastelbaksteen_perzik",
            "p3": "guhs:pastelbaksteen_wolkje", "pr": "guhs:pastelbaksteen_roze", "pg": "guhs:pleister_boter",
            "pad": "minecraft:dirt_path", "cd": "minecraft:coarse_dirt", "grindpad": "minecraft:gravel", "hout": "minecraft:dirt",
            "rots": "minecraft:calcite", "mos": "minecraft:moss_block", "aarde": "minecraft:dirt", "parel": "guhs:parelmoer_tegels",
            "veld": "minecraft:grass_block[snowy=false]", "podzol": "minecraft:podzol[snowy=false]"}
ROTS = ["minecraft:stone", "minecraft:andesite", "minecraft:calcite", "minecraft:diorite", "minecraft:tuff", "minecraft:moss_block",
        "minecraft:mossy_cobblestone"]
ROTS_W = [0.12, 0.08, 0.34, 0.24, 0.02, 0.13, 0.07]
AZALEA = "minecraft:flowering_azalea_leaves"


def kleur(vol, X, Z, c, P):
    """Surface blocks + the layered, mossy rock of the ledge wall (before hollowing). vol [x, y, z] in maak_vl's palette ids."""
    if "piep" not in c or not c["piep"].any():
        return []
    ids = np.zeros(len(BOV), np.uint16)
    for n, b in BOV_BLOK.items():
        ids[B[n]] = P(b)
    h = c["h"]
    bov = c["piep_bov"]
    m = (bov != B["plan"]) & (c["piep"] > 0)
    I_, K_ = np.nonzero(m)
    AARDE, ZANDST, STEEN = P("minecraft:dirt"), P("minecraft:sandstone"), P("minecraft:stone")
    ry = h[I_, K_]
    vol[I_, ry, K_] = ids[bov[I_, K_]]
    grondm = m & ~c["piep_rots"]
    zand = np.isin(bov, [B["zand"], B["rzand"], B["meerzand"]])
    pad = np.isin(bov, [B["pad"]])
    del pad
    for d in (1, 2, 3):
        I2, K2 = np.nonzero(grondm)
        vol[I2, h[I2, K2] - d, K2] = np.where(zand[I2, K2], ZANDST, AARDE)
    # the rock wall
    rots = c["piep_rots"] & (c["rr"] - c["ri"] < WAND_TOT)
    azalea = P(AZALEA)
    if rots.any():
        rids = np.array([P(q) for q in ROTS], np.uint16)
        cum = np.cumsum(ROTS_W) / sum(ROTS_W)
        rotsid = [P(q) for q in ("minecraft:stone", "minecraft:andesite", "minecraft:tuff", "minecraft:calcite", "minecraft:grass_block",
                                 "minecraft:snow_block", "minecraft:dirt", "minecraft:sand", "minecraft:gravel", "minecraft:sandstone")] + list(rids)
        strat = 9 * ZN.ruis2(X, Z, 17, 41) + 3 * ZN.ruis2(X, Z, 5, 42)
        slinger = ZN.ruis2(X, Z, 4, 43)
        gordijn = ZN.ruis2(X, Z, 7, 44) * 0.7 + ZN.ruis2(X, Z, 3, 45) * 0.3
        h1, h2 = ZN.hash01(X, Z, 911), ZN.hash01(X, Z, 912)
        I_, K_ = np.nonzero(rots)
        hh = h[I_, K_]
        st, sl, go = strat[I_, K_], slinger[I_, K_], gordijn[I_, K_]
        green = bov[I_, K_] != B["plan"]
        h1_, h2_ = h1[I_, K_], h2[I_, K_]
        for d in range(1, 130):
            y = hh - d
            ok = y >= 58
            if not ok.any():
                break
            band = np.floor((y + st) / 5.0)
            r = ZN.hash01(band, band * 0 + 3, 8) * 0.85 + 0.15 * h2_
            b = rids[np.searchsorted(cum, r, side="right").clip(0, len(rids) - 1)]
            if d <= 2:
                b = np.where(green & (d < 2), AARDE, b)
            b = np.where(green & (d >= 1) & (d < 1 + 9 * (sl - 0.45)), rids[5], b)
            b = np.where(green & (d < 2 + 34 * (go - 0.56)), rids[5], b)                     # long mossy curtains
            b = np.where(green & (d >= 1) & (d < 2 + 16 * (sl - 0.66)), azalea, b)
            cur = vol[I_[ok], y[ok], K_[ok]]
            vast = np.isin(cur, rotsid)            # only plain rock: never the culvert's water, the tunnels' floors, walls and lights
            a, yy, kk, bb = I_[ok][vast], y[ok][vast], K_[ok][vast], b[ok][vast]
            vol[a, yy, kk] = bb
    del STEEN
    return [azalea]


def niveau(naam):
    return plan()["niveau"][naam]


def grond(x, z):
    """Walk y (first air block) on the ground at world x/z (paths: their surface, rounded down)."""
    D = plan()
    i, k = int(math.floor(x)) - X0, int(math.floor(z)) - Z0
    return int(max(D["top"][i, k], D["wl"][i, k])) + 1


def loop(x, z):
    """Stand y: the path surface (block y the feet are in) or the ground."""
    D = plan()
    i, k = int(math.floor(x)) - X0, int(math.floor(z)) - Z0
    if D["pad2"][i, k] >= 0:
        return int(D["pad2"][i, k]) // 2
    return int(max(D["top"][i, k], D["wl"][i, k])) + 1


if __name__ == "__main__":
    import time
    t0 = time.time()
    p = plan(opnieuw="--opnieuw" in sys.argv)
    print("plan", time.time() - t0, "s", {k: v for k, v in p["niveau"].items()})
