"""Shared helper of sprookje_05 / _06 / _07 (slice geb1): smooth shapes out of stairs, slabs and vertical slabs; climbing paths in half
steps; small furniture; the proof land, checks and pictures of one tale.

Local coordinates: the tales draw round (0, 0, 0); y = 0 is the cell the feet stand in on the flat page (page surface block = -1).
"""
import math
import os
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.abspath(os.path.join(HIER, "..", "zone8", "kit")))
import adapter as A  # noqa: E402
import rvorm as F  # noqa: E402
import rbouw as B  # noqa: E402
import binnen as N  # noqa: E402
from adapter import Mix, hash3, vnoise, vnoise3, glad  # noqa: E402,F401
from rvorm import trap, plaat, stam, luik, lantaarn, PI, BLAD, RICHT, TEGEN  # noqa: E402,F401

GRAS = "grass_block[snowy=false]"
BEELD = os.path.abspath(os.path.join(HIER, "..", "..", "..", "..", "guhs_vw_tools", "z9_geb_beelden", "g1"))
KETTING = N.KETTING
HANG = N.HANG


class Fam:
    """A block family: full block(s) + stairs + slab (+ vertical slab)."""

    def __init__(self, vol, trap_=None, plaat_=None, vplaat=None):
        b = vol if isinstance(vol, str) else None
        self.vol = vol
        self.trap = trap_ or (b + "_trap" if b and b.startswith("guhs:") else b)
        self.plaat = plaat_ or (b + "_plaat" if b and b.startswith("guhs:") else b)
        self.vplaat = vplaat


def past(n):
    """pastel / plaster family with vertical slabs."""
    return Fam("guhs:" + n, vplaat="guhs:" + n + "_vplaat")


HOEK = [(sx, sy, sz) for sx in (0, 1) for sy in (0, 1) for sz in (0, 1)]        # bit k of the code: the half cell (x, y, z)
BIT = {h: k for k, h in enumerate(HOEK)}
LINKS = {"north": "west", "south": "east", "east": "north", "west": "south"}


def _kant(h, f):
    return {"north": h[2] == 0, "south": h[2] == 1, "west": h[0] == 0, "east": h[0] == 1}[f]


def _vormen():
    uit = [(0, None), (255, "vol")]
    m = lambda fn: sum(1 << BIT[h] for h in HOEK if fn(h))
    uit.append((m(lambda h: h[1] == 0), ("plaat", "bottom")))
    uit.append((m(lambda h: h[1] == 1), ("plaat", "top")))
    for f in RICHT:
        uit.append((m(lambda h: _kant(h, f)), ("vplaat", f)))
        l, r = LINKS[f], TEGEN[LINKS[f]]
        for half, yv in (("bottom", 0), ("top", 1)):
            uit.append((m(lambda h: h[1] == yv or _kant(h, f)), ("trap", f, half, "straight")))
            for kant, nm in ((l, "left"), (r, "right")):
                uit.append((m(lambda h: h[1] == yv or (_kant(h, f) and _kant(h, kant))), ("trap", f, half, "outer_" + nm)))
                uit.append((m(lambda h: h[1] == yv or _kant(h, f) or _kant(h, kant)), ("trap", f, half, "inner_" + nm)))
    return uit


VORMEN = _vormen()
VERT = {c for c, s in VORMEN if isinstance(s, tuple) and s[0] == "vplaat"}
_LUT = {}


def _lut(vp):
    if vp not in _LUT:
        pop = [bin(i).count("1") for i in range(256)]
        kies = []
        for code in range(256):
            best = None
            for i, (c, s) in enumerate(VORMEN):
                if isinstance(s, tuple) and s[0] == "vplaat" and not vp:
                    continue
                fout = pop[c ^ code] + (0 if not isinstance(s, tuple) or s[0] != "trap" else .6 if s[3] == "straight" else 1.1)
                if best is None or fout < best[0]:
                    best = (fout, i)
            if not vp and code in VERT:                  # half a block deep on one side and no vertical slab: a full block is calmer
                best = (0, 1)
            kies.append(best[1])
        _LUT[vp] = np.array(kies)
    return _LUT[vp]


def vorm(W, x1, y1, z1, x2, y2, z2, fn, fam, keep=False, alleen=None, vol=None, min_=0):
    """Draw fn(X, Y, Z) (a mask in real coordinates) with full blocks, stairs, slabs (and vertical slabs): smooth to half a block.
    fam = Fam; vol = other material for the full cells. fam None = carve (full and half-full cells become air)."""
    b = W.box(x1, y1, z1, x2, y2, z2)
    if not b:
        return
    sl, x, y, z = b
    code = np.zeros(x.shape, np.int32)
    for k, (sx, sy, sz) in enumerate(HOEK):
        code |= fn(x + .25 + .5 * sx, y + .25 + .5 * sy, z + .25 + .5 * sz).astype(np.int32) << k
    if fam is None:
        pop = sum((code >> k) & 1 for k in range(8))
        W.put(sl, pop >= 4, None, x, y, z, keep, alleen)
        return
    k = _lut(bool(fam.vplaat))[code]
    for i in np.unique(k):
        s = VORMEN[i][1]
        if s is None:
            continue
        m = k == i
        if s == "vol":
            W.put(sl, m, vol or fam.vol, x, y, z, keep, alleen)
        elif s[0] == "plaat":
            W.put(sl, m, plaat(fam.plaat, s[1]), x, y, z, keep, alleen)
        elif s[0] == "vplaat":
            W.put(sl, m, "%s[facing=%s]" % (fam.vplaat, s[1]), x, y, z, keep, alleen)
        else:
            W.put(sl, m, trap(fam.trap, s[1], s[2], s[3]), x, y, z, keep, alleen)


def holte(W, x1, y1, z1, x2, y2, z2, fn, fam, alleen=None):
    """Carve fn out of what is there and leave its boundary smooth: the boundary cells become stairs / slabs of fam (what remains)."""
    b = W.box(x1, y1, z1, x2, y2, z2)
    sl, x, y, z = b
    code = np.zeros(x.shape, np.int32)
    for k, (sx, sy, sz) in enumerate(HOEK):
        code |= (~fn(x + .25 + .5 * sx, y + .25 + .5 * sy, z + .25 + .5 * sz)).astype(np.int32) << k
    k = _lut(bool(fam.vplaat))[code]
    bezet = W.v[sl] != 0
    for i in np.unique(k):
        s = VORMEN[i][1]
        m = (k == i) & bezet
        if s is None:
            W.put(sl, m, None, x, y, z)
        elif s == "vol":
            continue
        elif s[0] == "plaat":
            W.put(sl, m, plaat(fam.plaat, s[1]), x, y, z)
        elif s[0] == "vplaat":
            W.put(sl, m, "%s[facing=%s]" % (fam.vplaat, s[1]), x, y, z)
        else:
            W.put(sl, m, trap(fam.trap, s[1], s[2], s[3]), x, y, z)


def klimpad(W, cx, cz, y0, y1, a0, a1, rfn, breed, mat, pl, vrij=3, dik=1, onder=None, sla=None):
    """Spiral path in half steps round (cx, cz): from feet height y0 at angle a0 (degrees) to y1 at a1 (any number of turns); rfn(y) =
    inner radius. onder(y) -> True fills the column below down to the first block. Returns {(x, z, turn): height}."""
    tot = a1 - a0
    R = max(rfn(y0), rfn(y1), rfn((y0 + y1) / 2)) + breed + 6
    cel = {}
    for x in range(math.floor(cx - R), math.ceil(cx + R) + 1):
        for z in range(math.floor(cz - R), math.ceil(cz + R) + 1):
            dx, dz = x + .5 - cx, z + .5 - cz
            d = math.hypot(dx, dz)
            g = math.degrees(math.atan2(dz, dx))
            e = ((g - a0) % 360) if tot > 0 else -((a0 - g) % 360)
            k = 0
            while abs(e) <= abs(tot) + 1e-6:
                yy = y0 + (y1 - y0) * e / tot
                ri = rfn(yy)
                if ri <= d < ri + breed and not (sla and sla(x, z, yy)):
                    cel[(x, z, k)] = math.floor(yy * 2 + 1e-6) / 2
                e += 360 if tot > 0 else -360
                k += 1
    for (x, z, k), h in cel.items():
        v = math.floor(h)
        half = h - v > .25
        for j in range(0, vrij + (1 if half else 0)):
            W.zet(x, v + j, z, None)
        for q in range(1, dik + 1):
            W.zet(x, v - q, z, mat)
        if half:
            W.zet(x, v, z, pl)
        if onder and onder(h):
            for q in range(dik + 1, 40):
                if not W.leeg(x, v - q, z) or v - q < -1:
                    break
                W.zet(x, v - q, z, mat)
    return cel


def rand(W, cel, blok, binnen=False, kans=1.0, cx=0, cz=0):
    """Railing on the outer (or inner) edge of a klimpad: posts stand on the neighbouring column beside the path."""
    for (x, z, k), h in cel.items():
        d = math.hypot(x + .5 - cx, z + .5 - cz)
        for (dx, dz) in RICHT.values():
            if (x + dx, z + dz, k) in cel:
                continue
            d2 = math.hypot(x + dx + .5 - cx, z + dz + .5 - cz)
            if (d2 > d) == (not binnen):
                v = math.ceil(h - .01)
                if hash3(x, v, z, 3) <= kans and W.leeg(x + dx, v, z + dz):
                    W.zet(x + dx, v - 1, z + dz, blok[0], keep=True)
                    W.zet(x + dx, v, z + dz, blok[1], keep=True)


def pad(W, pts, br, mat, y=-1, rafel=.35):
    """Flat path in the page surface (feet stay on 0)."""
    p = np.asarray(pts, float)
    lo, hi = p.min(0) - br - 2, p.max(0) + br + 2
    b = W.box(lo[0], y, lo[1], hi[0], y, hi[1])
    sl, x, yy, z = b
    D = np.full(x.shape, 1e9)
    for i in range(len(p) - 1):
        a, c = p[i], p[i + 1]
        d = c - a
        t = np.clip(((x + .5 - a[0]) * d[0] + (z + .5 - a[1]) * d[1]) / max(1e-9, d @ d), 0, 1)
        D = np.minimum(D, np.hypot(x + .5 - a[0] - t * d[0], z + .5 - a[1] - t * d[1]))
    W.put(sl, D < br / 2 + rafel * vnoise(x, z, 5, 4), mat, x, yy, z)


def spline(l, stap=2.0):
    out = []
    for i in range(len(l) - 1):
        p0, p1, p2, p3 = (np.array(l[j], float) for j in (max(i - 1, 0), i, i + 1, min(i + 2, len(l) - 1)))
        n = max(2, int(np.linalg.norm(p2 - p1) / stap))
        for s in range(n):
            t = s / n
            out.append(.5 * ((2 * p1) + (-p0 + p2) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t * t + (-p0 + 3 * p1 - 3 * p2 + p3) * t ** 3))
    out.append(np.array(l[-1], float))
    return out


def bloemveld(W, pts, soorten, grond=None):
    """Flowers on grass cells (feet 0)."""
    for (x, z) in pts:
        g = W.get(x, -1, z).split("[")[0]
        if W.leeg(x, 0, z) and (g.endswith("grass_block") or g.endswith("moss_block") or g.endswith("dirt") or grond):
            if grond:
                W.zet(x, -1, z, grond)
            W.zet(x, 0, z, soorten[int(hash3(x, 0, z, 8) * len(soorten) * .999)])


def lichtpaal(W, x, z, y=0, h=3, hout="spruce", lamp=None):
    W.vul(x, y, z, x, y + h - 1, z, hout + "_fence")
    W.zet(x, y + h, z, lamp or lantaarn())


def spar(W, x, z, h=9, r=2.7, blad="spruce"):
    """A spruce: skirts of leaves that get smaller, one leaf on top of the trunk."""
    W.vul(x, 0, z, x, h - 1, z, stam("spruce_log"))
    k = 0
    for y in range(2, h + 1):
        t = (y - 2) / max(1, h - 2)
        rr = max(.6 if y == h else 1.15, r * (1 - t) ** .85 * (1.0 if k % 2 == 0 else .68))
        W.omw(x + .5, z + .5, y, [rr], BLAD(blad), keep=True)
        k += 1
    W.zet(x, h, z, BLAD(blad))


def rondje(r, n, a0=0.0):
    return [(r * math.cos(math.radians(a0) + k * 2 * PI / n), r * math.sin(math.radians(a0) + k * 2 * PI / n)) for k in range(n)]


def hernoem(W, voor, nr, plek):
    """Anchor ids of one tale: z9_<nn>_<place> (z9_balzaal_tegel_1 -> z9_05_tegel_1, z9_klok -> z9_05_klok). voor = the ids that were
    there before this tale was drawn."""
    for k in [k for k in W.ankers if k not in voor]:
        a = W.ankers.pop(k)
        kop, rest = ("anker_", k[6:]) if k.startswith("anker_") else ("", k)
        rest = rest[3:] if rest.startswith("z9_") else rest
        if rest.startswith(plek + "_"):
            rest = rest[len(plek) + 1:]
        W.ankers["%sz9_%s_%s" % (kop, nr, rest)] = a


def decoranker(W, x, z, half, delen, hoek=90):
    """What opens per player behind the house (drawn by decor9, never blocks): anchor z9_<nn>_decor = the middle of the hinge line."""
    W.anker("z9_decor", x, 0, z, 180, "scharnier van het opengaande decor")
    W.beweeg("decor", x, 0, z, scharnier=[W._w(x - half, 0, z), W._w(x + half, 0, z)], hoek=hoek, delen=delen)


# ================================================================================================ proof land, checks, pictures
def proef(doos, y=84, hoog=60, diep=14):
    """Flat page (grass) at world height y with the tale's centre at (0, y, 0)."""
    x1, z1, x2, z2 = doos
    W = A.Venster(x1, z1, x2, z2, y - diep, y + hoog)
    h = np.full((x2 - x1, z2 - z1), y, int)
    W.vul_kolommen(h)
    return W


def keur(W, start, doos=None):
    import keuring
    R = keuring.keur(W, start=start)
    keuring.water_open(W)
    print("plekken waar je moet springen:", R["springen"])
    L = R["lopen"]
    s = L.node(start[0] if isinstance(start[0], (tuple, list)) else start)
    h = L.lab == L.lab[s]
    q = np.nonzero(h[L.ja] & h[L.jb] & (L.L[L.jb] - L.L[L.ja] == 2))[0]
    for i in q[:14]:
        print("   SPRONG", L.wereld(L.ja[i]), L.wereld(L.jb[i]), W.get(*L.wereld(L.jb[i])))
    return R


def blokcheck(W):
    import blokken as BL
    P = BL.Palet()
    for i in np.unique(W.v):
        if i:
            P.id(W.pal[i])
    print("onbekende blokken:", BL.controleer(P))


def laag(pid=None):
    """Below-normal priority for this process (memory and cpu are shared)."""
    try:
        import psutil
        psutil.Process().nice(psutil.BELOW_NORMAL_PRIORITY_CLASS)
    except Exception:
        pass


def hoofd(nr, bouw, shots, doos, hoog, start):
    """Standalone run of one tale: build on a flat page, check, pictures ('foto' [names] ['klad'])."""
    laag()
    W = proef((doos[0] - 10, doos[1] - 10, doos[2] + 10, doos[3] + 10), hoog=hoog + 4)
    W.spoor()
    bouw(W, 0, 84, 0)
    r = np.argwhere(W._raak[0])
    print("geraakt (lokaal) x %d..%d  y %d..%d  z %d..%d" % tuple(int(q) for i, o in ((0, 0), (1, 84), (2, 0)) for q in (r[:, i].min() + W.o[i] - o, r[:, i].max() + W.o[i] - o)))
    blokcheck(W)
    keur(W, [(a, b + 84, c) for (a, b, c) in start])
    buiten = [k for k, a in W.ankers.items() if not (doos[0] <= a["p"][0] <= doos[2] and doos[1] - 1 <= a["p"][2] <= doos[3])]
    print("ankers %d, buiten de doos: %s" % (len(W.ankers), buiten))
    if "tegels" in sys.argv:                             # the shared checks on written tiles
        import tempfile
        import tegelkeur
        m = os.path.join(tempfile.gettempdir(), "z9g1_%s" % nr)
        A.maak_tegels(W, m)
        A.schrijf_lijsten(W, os.path.join(m, "lijst.json"))
        tegelkeur.main(m, os.path.join(m, "lijst.json"), [[a, b + 84, c] for (a, b, c) in start])
    if "foto" in sys.argv:
        import opname
        wil = [k for k in shots if k in sys.argv] or list(shots)[:2]
        s = []
        for k in wil:
            q = dict(shots[k])
            q["pos"], q["kijk"] = ((p[0], p[1] + 84, p[2]) for p in (q["pos"], q["kijk"]))
            s.append(dict(q, naam="z9_%s_%s" % (nr, k)))
        opname.foto(W, s, uit=BEELD, klad="klad" in sys.argv, threads=4, spp=24)
    return W
