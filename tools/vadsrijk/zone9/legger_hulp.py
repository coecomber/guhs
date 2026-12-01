"""Shared helper of boekenlegger.py and margebos.py (slice geb4, zone 9): the zone 9 block ids, ground reading, paths in half steps,
pencils, and the proof side (stand-ins for blocks that contract9 is making, checks, pictures).
"""
import math
import os
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
KIT = os.path.abspath(os.path.join(HIER, "..", "zone8", "kit"))
for _p in (KIT, HIER):
    if _p not in sys.path:
        sys.path.insert(0, _p)
import adapter as A  # noqa: E402
import rvorm as F  # noqa: E402
import binnen as N  # noqa: E402
from adapter import Mix, hash3, vnoise, vnoise3, glad  # noqa: E402,F401
from rvorm import trap, plaat, stam, luik, lantaarn, PI, BLAD, RICHT, TEGEN  # noqa: E402,F401

BEELDEN = os.path.abspath(os.path.join(A.ROOT, "..", "guhs_vw_tools", "z9_geb_beelden"))
GRAS = "grass_block[snowy=false]"
HANG = N.HANG
KETTING = N.KETTING
VAT = N.VAT
KANDEL = N.KANDEL
LUCHT = ("minecraft:air", "minecraft:cave_air")

# ------------------------------------------------------------------------------------------------ zone 9 blocks (BOUWPLAN9 3.1)
LINT = "guhs:vr_z9_lint"
LINT_P = "guhs:vr_z9_lint_plaat[type=bottom,waterlogged=false]"


def papier(as_="y"):
    """Bare paper; as_ = the direction the sheets are stacked in."""
    return "guhs:vr_z9_papier[as=%s]" % as_


def papiergras(kleur="creme"):
    return "guhs:vr_z9_papiergras[kleur=%s]" % kleur


def papiergras_p(kleur="creme"):
    return "guhs:vr_z9_papiergras_plaat[kleur=%s,type=bottom,waterlogged=false]" % kleur


def spriet(kleur="creme"):
    return "guhs:vr_z9_papierspriet[kleur=%s]" % kleur


def halve(s):
    """The bottom slab of a surface block (None = this ground has no slab)."""
    n, _, p = s.partition("[")
    if n == "guhs:vr_z9_papiergras":
        return "guhs:vr_z9_papiergras_plaat[%s,type=bottom,waterlogged=false]" % p.rstrip("]")
    if n == "guhs:vr_z9_papier":
        return "guhs:vr_z9_papier_plaat[type=bottom,waterlogged=false]"
    return None


# ------------------------------------------------------------------------------------------------ ground
NIET_GROND = ("leaves", "_log", "short_grass", "tall_grass", "fern", "tulip", "poppy", "dandelion", "daisy", "cornflower", "allium", "bluet", "orchid", "lily_of",
              "spriet[", "mushroom", "bush", "petals", "wildflowers", "carpet", "papiertje", "lantern")


def is_grond(s):
    return s not in LUCHT and not ("papierspriet" in s) and not any(k in s for k in NIET_GROND)


def grond(W, x, z, y1=None):
    """(height the feet stand on as a float, id of the surface, y of the surface cell) of a column; plants and trees do not count."""
    i, k = math.floor(x) - W.o[0], math.floor(z) - W.o[2]
    if not (0 <= i < W.s[0] and 0 <= k < W.s[2]):
        return None
    top = (W.s[1] - 1) if y1 is None else min(W.s[1] - 1, y1 - W.o[1])
    kol = W.v[i, :, k]
    for j in range(top, -1, -1):
        s = W.pal[kol[j]]
        if is_grond(s):
            y = W.o[1] + j
            half = "type=bottom" in s or "_sprietplaat" in s
            if "water" in s.split("[")[0]:
                return None
            return (y + .5 if half else y + 1.0), s, y
    return None


def effen(W, x, z, h, top, plaat_, onder="dirt", vrij=4):
    """Give a column the stand height h (halves): full block + slab, filled below, free above."""
    v = math.floor(h + 1e-6)
    half = h - v > .25
    for q in range(1, 8):
        if is_grond(W.get(x, v - q, z)) and not halfblok(W.get(x, v - q, z)):
            break
        W.zet(x, v - q, z, onder)
    W.zet(x, v - 1, z, top)
    for q in range(0, vrij + 1):
        if W.get(x, v + q, z) not in LUCHT:
            W.zet(x, v + q, z, None)
    if half:
        W.zet(x, v, z, plaat_)


def halfblok(s):
    return "type=bottom" in s or "_sprietplaat" in s


# ------------------------------------------------------------------------------------------------ paths
def spline(pts, stap=.5):
    p = np.asarray(pts, float)
    uit = []
    q = np.vstack([2 * p[0] - p[1], p, 2 * p[-1] - p[-2]])
    for i in range(1, len(q) - 2):
        n = max(2, int(np.linalg.norm(q[i + 1] - q[i]) / stap))
        for t in np.arange(n) / n:
            a, b, c, d = q[i - 1], q[i], q[i + 1], q[i + 2]
            uit.append(.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3))
    uit.append(p[-1])
    return np.array(uit)


def profiel(hh, s, helling=.28, zacht=5.0):
    """Smooth heights hh along the arc length s and never steeper than helling; the ends keep their height."""
    from scipy.ndimage import gaussian_filter1d
    h = gaussian_filter1d(np.asarray(hh, float), zacht, mode="nearest")
    for _ in range(3):
        h[0], h[-1] = hh[0], hh[-1]
        for i in range(1, len(h)):
            g = helling * (s[i] - s[i - 1])
            h[i] = min(max(h[i], h[i - 1] - g), h[i - 1] + g)
        for i in range(len(h) - 2, -1, -1):
            g = helling * (s[i + 1] - s[i])
            h[i] = min(max(h[i], h[i + 1] - g), h[i + 1] + g)
    return h


def weg(W, pts, breed, vol, plaat_, onder="dirt", berm=3, mag=None, h0=None, h1=None, houd=(), vrij=4, helling=.28):
    """Path along pts (world x, z) in half steps on whatever ground the window has. vol = block or Mix, plaat_ = slab id or fn(x, z).
    mag(x, z) -> may this column be changed? berm = shoulder width that eases to the land. Returns (cells {(x, z): stand height}, line, heights)."""
    L = spline(pts)
    s = np.r_[0, np.cumsum(np.linalg.norm(np.diff(L, axis=0), axis=1))]
    g = []
    for (a, c) in L:
        q = grond(W, a, c)
        g.append(q[0] if q else np.nan)
    g = np.array(g, float)
    ok = ~np.isnan(g)
    g = np.interp(np.arange(len(g)), np.nonzero(ok)[0], g[ok])
    if h0 is not None:
        g[0] = h0
    if h1 is not None:
        g[-1] = h1
    h = profiel(g, s, helling)
    r = breed / 2
    R = int(r + berm + 2)
    d = {}
    for i, (a, c) in enumerate(L):
        for x in range(math.floor(a) - R, math.floor(a) + R + 1):
            for z in range(math.floor(c) - R, math.floor(c) + R + 1):
                q = math.hypot(x + .5 - a, z + .5 - c)
                if q < r + berm + .5 and q < d.get((x, z), (99,))[0]:
                    d[(x, z)] = (q, h[i])
    cel = {}
    for (x, z), (q, hh) in d.items():
        if q <= r and (mag is None or mag(x, z)):
            cel[(x, z)] = round(hh * 2) / 2
    for (x, z), (q, hh) in d.items():                          # shoulders
        if (x, z) in cel or q <= r or (mag is not None and not mag(x, z)) or any(a <= x <= b and c <= z <= e for (a, c, b, e) in houd):
            continue
        u = grond(W, x, z)
        if u is None:
            continue
        ring = max(1, math.ceil(q - r))
        lo, hi = hh - .5 * ring, hh + .5 * ring
        nw = min(max(u[0], lo), hi)
        nw = round(nw * 2) / 2
        if abs(nw - u[0]) < .4:
            continue
        top = u[1] if not halfblok(u[1]) else W.get(x, u[2] - 1, z)
        if "dirt" == top.split(":")[-1].split("[")[0]:
            top = "minecraft:" + GRAS
        p = halve(top)
        if p is None:
            nw = math.floor(nw + .5)
        effen(W, x, z, nw, top, p, vrij=2)
    for (x, z), hh in cel.items():
        effen(W, x, z, hh, vol, plaat_(x, z) if callable(plaat_) else plaat_, onder, vrij)
    return cel, L, h


# ------------------------------------------------------------------------------------------------ pencils
POT = {"rood": ("red_concrete", "guhs:pastelbaksteen_framboos"), "blauw": ("blue_concrete", "guhs:pastelbaksteen_korenbloem"),
       "geel": ("yellow_concrete", "guhs:pastelbaksteen_boter"), "groen": ("green_concrete", "guhs:pastelbaksteen_pistache")}


def potlood_paal(W, x, y, z, kl):
    """Standing pencil with a glowing point: 6 high + lantern."""
    W.zet(x, y - 1, z, "smooth_sandstone")
    W.zet(x, y, z, "pink_concrete")
    W.zet(x, y + 1, z, "iron_block")
    W.vul(x, y + 2, z, x, y + 4, z, POT[kl][0])
    W.zet(x, y + 5, z, stam("stripped_birch_log"))
    W.zet(x, y + 6, z, lantaarn())


def potlood_bank(W, x, y, z, f, kl, n=7):
    """Lying pencil as a bench (half a block high): rubber end at (x, z), point n - 1 cells further in direction f."""
    dx, dz = RICHT[f]
    for k in range(n):
        m = "guhs:pastelbaksteen_roze" if k == 0 else "smooth_stone" if k == 1 else "birch" if k == n - 2 else "blackstone" if k == n - 1 else POT[kl][1]
        W.zet(x + dx * k, y, z + dz * k, plaat(m + "_plaat" if m.startswith("guhs:") else m))


# ------------------------------------------------------------------------------------------------ proof side
def laag():
    try:
        import ctypes
        k = ctypes.windll.kernel32
        k.SetPriorityClass(k.GetCurrentProcess(), 0x4000)
    except Exception:
        pass


def invaller(s):
    """Stand-in of a zone 9 block (contract9 is still making them) for the checks and the pictures."""
    if "vr_z9_" not in s:
        return s
    n = s.split("[")[0].split("vr_z9_")[1]
    if n == "papierspriet":
        return "minecraft:short_grass"
    half = n.endswith("plaat")
    k = n.replace("_sprietplaat", "").replace("_plaat", "")
    if k == "lint":
        return "guhs:campingmarkt_tentdoek_rood" + ("_plaat[type=bottom,waterlogged=false]" if half else "")
    if k == "inktletter":
        return "minecraft:cut_copper_slab[type=bottom,waterlogged=false]" if half else "minecraft:blue_concrete"
    if k == "papier":
        return "minecraft:birch_slab[type=bottom,waterlogged=false]" if half else "minecraft:" + ("smooth_sandstone" if "as=y" in s else "birch_planks")
    kl = {"blauw": "pleister_aqua", "roze": "pleister_roze", "mint": "pleister_pistache", "lila": "pleister_lavendel"}.get(s.split("kleur=")[-1].split(",")[0].rstrip("]"), "pleister_boter")
    if half:
        return "guhs:%s_plaat[type=bottom,waterlogged=false]" % kl
    return "guhs:" + kl


class ProefW:
    """The window with stand-ins in its palette (cells shared)."""

    def __init__(self, W):
        import copy
        self.W = copy.copy(W)
        self.W.pal = [invaller(s) for s in W.pal]


def keur(W, start, doos=None, geen=()):
    """Kit checks on the window; returns the result plus the jumps inside the reached area."""
    import keuring
    P = ProefW(W).W
    ank = {k: a for k, a in W.ankers.items() if k not in geen}
    R = keuring.keur(P, start=start, ankers=ank, doos=doos)
    keuring.water_open(P)
    L = R["lopen"]
    comp = L.lab[L.node(start[0] if isinstance(start[0], (tuple, list)) else start)]
    h = L.lab == comp
    q = np.nonzero(h[L.ja] & h[L.jb] & (L.L[L.jb] - L.L[L.ja] == 2))[0]
    print("volle-blok-sprongen binnen het bereik:", len(q))
    R["sprong"] = [(L.wereld(L.ja[i]), L.wereld(L.jb[i]), W.get(*L.wereld(L.jb[i]))) for i in q]
    # falls: reached cells from where you can step down more than 3 (a hole or an open edge)
    return R


def blokcheck(W):
    import blokken as BL
    P = BL.Palet()
    for i in np.unique(W.v):
        if i:
            P.id(W.pal[i])
    onb = BL.controleer(P)
    z9 = [s for s in (onb or []) if "vr_z9_" in str(s)]
    print("onbekende blokken (zonder vr_z9_):", [s for s in (onb or []) if "vr_z9_" not in str(s)], "| zone 9 (contract9):", z9)


def foto(W, shots, klad=False, doos=None, ydoos=None, **k):
    import opname
    opname.foto(ProefW(W).W, shots, uit=BEELDEN, klad=klad, doos=doos, ydoos=ydoos, threads=4, spp=20, **k)
