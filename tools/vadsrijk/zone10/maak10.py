"""Zone 10 + 11 land slice: writes the map tiles of De Holle Berg and Het Keizerrijk (land only: no buildings, NPCs or decor).

python tools/vadsrijk/zone10/maak10.py [--alleen tx,tz;...] [--droog] [--geen-pass]

plan10 (columns) + vorm10 (halls, galleries, ways, river tunnels) + vorm11 (zone 11 ground) -> per tile a dense volume:
  1. committed tile; columns with plan soort != 0 are rebuilt (mountain / Keizerrijk ground / new river channel);
  2. halls, galleries, gate passages, the secret stair, the ramps, the shaft and the river tunnels are carved; floors in half blocks;
  3. still water (lake y <= 56, tunnels), still lava (Kristalkathedraal chasm y 6..11), roosters (iron bars);
  4. rock palettes per hall (warm west, grey east), snow on the peaks, the four ring walls of zone 11 as plain outlines;
  5. glowing placeholders where the renders show the main light;
  6. hollowed like every tile (only blocks with an air/fluid neighbour stay) and written; then verbind + vrijpad on these tiles.
Only tiles with a changed column are written (all in tx 70..108, tz -65..-33; never a zone 1-9 or Piep Paradijs tile).
"""
import argparse
import math
import os
import sys
import time

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
for p in (HIER, VR, os.path.join(VR, "zone11"), os.path.join(VR, "wereld"), os.path.join(VR, "audit")):
    if p not in sys.path:
        sys.path.insert(0, p)
import basis10 as BA  # noqa: E402
import plan10 as PL  # noqa: E402
import vorm10 as V  # noqa: E402
import vorm11 as V11  # noqa: E402
from ruis10 import hash3, vnoise, sm  # noqa: E402

T, HOOG = 64, 320
HALO = 1
TEGELS = BA.TEGELS
LOG = os.path.join(VR, "_cache", "z10_maak.log")

# ------------------------------------------------------------------ palettes (no gravel/sand/powder, nothing that ticks)
ROTS = {
    "onderdak": ([[("stone", 5), ("andesite", 2), ("cobblestone", 1)], [("granite", 1), ("stone", 4)], [("stone", 4), ("tuff", 1)],
                  [("andesite", 3), ("stone", 2)]], 8, 11),
    "glimgrot": ([[("deepslate", 4), ("tuff", 1)], [("stone", 3), ("andesite", 1)], [("deepslate", 3), ("cobbled_deepslate", 1)],
                  [("tuff", 3), ("deepslate", 1)]], 9, 12),
    "dieptal": ([[("stone", 4), ("andesite", 2)], [("tuff", 3), ("stone", 1)], [("granite", 1), ("stone", 3)],
                 [("deepslate", 2), ("tuff", 2)]], 12, 13),
    "vergeten": ([[("deepslate", 4), ("blackstone", 1)], [("tuff", 2), ("deepslate", 2)], [("basalt", 1), ("deepslate", 3)],
                  [("cobbled_deepslate", 2), ("deepslate", 2)]], 10, 14),
    "kathedraal": ([[("deepslate", 4), ("tuff", 1)], [("calcite", 1), ("tuff", 3)], [("deepslate", 3), ("smooth_basalt", 1)],
                    [("tuff", 3), ("deepslate", 1)]], 11, 15),
    "pers": ([[("andesite", 3), ("tuff", 2)], [("stone", 2), ("cobblestone", 1)], [("tuff", 3), ("smooth_basalt", 1)],
              [("andesite", 2), ("cobblestone", 1)]], 9, 16),
    "poort": ([[("tuff", 3), ("andesite", 2)], [("cobbled_deepslate", 1), ("tuff", 3)], [("andesite", 3), ("smooth_basalt", 1)]], 9, 17),
}
HAL_VOLGORDE = [h["k"] for h in V.HALLEN]
BUITEN_W = [("stone", 5), ("andesite", 3), ("tuff", 1), ("cobblestone", .5)]
BUITEN_O = [("tuff", 3), ("andesite", 2), ("cobbled_deepslate", 1), ("smooth_basalt", 1), ("stone", 1)]
LAND = {1: [("andesite", 3), ("tuff", 3), ("stone", 2), ("cobblestone", 1), ("light_gray_terracotta", 1), ("coarse_dirt", .6)],
        2: [("polished_andesite", 4), ("andesite", 2), ("stone", 1)],
        3: [("stone_bricks", 4), ("polished_andesite", 3), ("smooth_stone", 1)],
        4: [("polished_deepslate", 4), ("deepslate_tiles", 3), ("cobbled_deepslate", 1)]}
KAM = [("tuff", 3), ("andesite", 2), ("cobbled_deepslate", 1), ("stone", 2)]
KUST = [("stone", 2), ("andesite", 2), ("tuff", 1)]
MUUR_MAT = {1: "stone_bricks", 2: "polished_andesite", 3: "deepslate_bricks", 4: "polished_blackstone_bricks"}
SLAB = {"stone": "stone_slab", "andesite": "andesite_slab", "cobblestone": "cobblestone_slab", "granite": "granite_slab",
        "tuff": "tuff_slab", "deepslate": "cobbled_deepslate_slab", "cobbled_deepslate": "cobbled_deepslate_slab",
        "blackstone": "blackstone_slab", "basalt": "cobbled_deepslate_slab", "calcite": "tuff_slab", "smooth_basalt": "cobbled_deepslate_slab",
        "deepslate_tiles": "deepslate_tile_slab", "stone_bricks": "stone_brick_slab", "snow_block": "stone_slab", "grass_block": "stone_slab"}
GLOED = {"onderdak": "shroomlight", "glimgrot": ("sea_lantern", "pearlescent_froglight"), "dieptal": "shroomlight",
         "vergeten": "sea_lantern", "kathedraal": "pearlescent_froglight", "pers": "sea_lantern", "poort": None}
GLOED_P = {"onderdak": .006, "glimgrot": .010, "dieptal": .004, "vergeten": .006, "kathedraal": .006, "pers": .003, "poort": 0}

OPAAK_NIET = ("slab", "stairs", "bars", "water", "lava", "air", "glass", "leaves", "fence", "wall", "torch", "lantern", "chain", "sign",
              "door", "carpet", "flower", "grass[", "short_grass", "tall_grass", "fern", "snow[", "rail", "campfire", "button", "plate")


class Palet:
    def __init__(self):
        self.lijst = ["minecraft:air"]
        self.idx = {"minecraft:air": 0}

    def id(self, s):
        if ":" not in s.split("[")[0]:
            s = "minecraft:" + s
        i = self.idx.get(s)
        if i is None:
            i = self.idx[s] = len(self.lijst)
            self.lijst.append(s)
        return i


P = Palet()
AIR = 0
WATER = P.id("water[level=0]")
LAVA = P.id("lava[level=0]")
TRALIE = P.id("iron_bars[east=false,north=false,south=false,waterlogged=false,west=false]")
TRALIE_NAT = P.id("iron_bars[east=false,north=false,south=false,waterlogged=true,west=false]")
SNEEUW = P.id("snow_block")
STEEN = P.id("stone")
ROTS_MARK = P.id("guhs:__rots__")


def hash3c(x, y, z, seed=0):
    """patchy choice: one pick per 3 x 2 x 3 blocks (the mass test: per-block noise made a mountain tile 30 % bigger in the pack)."""
    return hash3(np.floor(np.asarray(x) / 3), np.floor(np.asarray(y) / 2), np.floor(np.asarray(z) / 3), seed)


def kies(pal, h):
    """pick from [(name, weight)] with hash h (0..1) -> palette ids."""
    w = np.cumsum([p[1] for p in pal], dtype=float)
    w /= w[-1]
    ids = np.array([P.id(p[0]) for p in pal], np.uint16)
    return ids[np.searchsorted(w, h, side="right").clip(0, len(pal) - 1)]


def gesteente(k, X, Y, Z):
    lagen, dik, seed = ROTS[k]
    g = vnoise(X, Z, 60, seed) * 5 + vnoise(X, Z, 17, seed + 1) * 2
    laag = np.floor((Y + g) / dik).astype(np.int64) % len(lagen)
    h = hash3c(X, Y, Z, seed + 3)
    out = np.zeros(np.shape(X), np.uint16)
    for i, pal in enumerate(lagen):
        m = laag == i
        if m.any():
            out[m] = kies(pal, h[m])
    return out


_SLAB_ID = {}


def slab_van(i):
    if i not in _SLAB_ID:
        naam = P.lijst[i].split("[")[0].split(":")[1]
        s = SLAB.get(naam, "stone_slab")
        _SLAB_ID[i] = P.id(s + "[type=bottom,waterlogged=false]")
    return _SLAB_ID[i]


# ------------------------------------------------------------------ the special ways (fixed once)
def rivierpunten(plan, basis):
    """(west, east): where the river meets the mountain foot: mean of river columns next to the mountain."""
    from scipy.ndimage import binary_dilation
    w = (basis["water"] > 0) & ~plan["zee"] & (plan["soort"] == 0)
    rand = binary_dilation(plan["soort"] == 1, iterations=3) & w
    xs, zs = np.nonzero(rand)
    xs, zs = xs + BA.X0, zs + BA.Z0
    west = (xs < 5300) & (zs > -2800) & (zs < -2500)
    oost = (xs > 5500) & (zs > -2800) & (zs < -2500)
    return (float(xs[west].mean()), float(zs[west].mean())), (float(xs[oost].mean()), float(zs[oost].mean()))


def tunnels(plan, basis):
    """the river tunnels as dicts: polyline (x, z), half width, bed, then per segment (t0, t1, water top, ceiling)."""
    pw, po = rivierpunten(plan, basis)
    Fg = V.FR["glimgrot"]
    rw = V.randpunt("glimgrot", pw)
    ro = V.randpunt("glimgrot", po)
    meer = Fg.w(0, -50)
    inv = dict(naam="instroom", punten=[pw, rw], half=5, bed=57, seg=[(0, 1, 62, 67)], hal="glimgrot")
    L = math.hypot(po[0] - ro[0], po[1] - ro[1])
    ts = .55
    geul = dict(naam="smokkelgeul", punten=[meer, ro, po], half=3, bed=50,
                seg=[(0, ts, 56, 61), (ts, ts + 20 / L, 56, 57), (ts + 20 / L, 1.01, 62, 67)], hal="glimgrot", L=L)
    return [inv, geul]


def tunnel_kolom(tn, X, Z):
    """-> (mask, t along the whole polyline 0..1, distance to the hall boundary side)."""
    pts = tn["punten"]
    lens = [math.hypot(b[0] - a[0], b[1] - a[1]) for a, b in zip(pts[:-1], pts[1:])]
    tot = sum(lens)
    best = np.full(np.shape(X), 1e9)
    tt = np.zeros(np.shape(X))
    acc = 0.0
    for (a, b), L in zip(zip(pts[:-1], pts[1:]), lens):
        dist, t = V.lijnstuk(X, Z, a, b)
        beter = dist < best
        best = np.where(beter, dist, best)
        tt = np.where(beter, (acc + t * L) / tot, tt)
        acc += L
    return best <= tn["half"], tt


# ------------------------------------------------------------------ one tile
class Bouwer:
    def __init__(self):
        import verbind as VB
        self.VB = VB
        self.TG = VB._Tegels(TEGELS)
        self.plan = PL.laad()
        self.basis = BA.laad()
        self.tun = tunnels(self.plan, self.basis)
        self.namen = list(self.basis["namen"])
        self.lek = []

    def kol(self, naam, tx, tz):
        """the plan/basis columns of tile (tx, tz) with a HALO-wide border (outside the plan window: edge values, soort 0)."""
        a = self.plan[naam] if naam in self.plan else self.basis[naam]
        i0, j0 = tx * T - BA.X0 - HALO, tz * T - BA.Z0 - HALO
        ii = np.clip(np.arange(i0, i0 + T + 2 * HALO), 0, a.shape[0] - 1)
        jj = np.clip(np.arange(j0, j0 + T + 2 * HALO), 0, a.shape[1] - 1)
        uit = a[np.ix_(ii, jj)]
        if naam == "soort":
            buiten = ((np.arange(i0, i0 + T + 2 * HALO) < 0) | (np.arange(i0, i0 + T + 2 * HALO) >= a.shape[0]))[:, None] |                      ((np.arange(j0, j0 + T + 2 * HALO) < 0) | (np.arange(j0, j0 + T + 2 * HALO) >= a.shape[1]))[None, :]
            uit = np.where(buiten, 0, uit)
        return uit

    def plan_bij(self, naam, x, z):
        a = self.plan[naam]
        i = np.clip(np.floor(x).astype(int) - BA.X0, 0, a.shape[0] - 1)
        j = np.clip(np.floor(z).astype(int) - BA.Z0, 0, a.shape[1] - 1)
        return a[i, j]

    def tegel(self, tx, tz):
        soort = self.kol("soort", tx, tz)
        if not soort[HALO:-HALO, HALO:-HALO].any():
            return None
        # the committed tile with a HALO border from its neighbours (so the hollowing sees across the tile edges)
        TGd = self.VB.venster(self.TG, (tx, tz), HALO)
        lut = np.array([P.id(s) for s in self.TG.pal], np.uint16)
        vol = lut[TGd]
        x0, z0 = tx * T - HALO, tz * T - HALO
        W = T + 2 * HALO
        X, Z = np.meshgrid(np.arange(W) + x0 + .5, np.arange(W) + z0 + .5, indexing="ij")
        Xi, Zi = np.floor(X).astype(np.int64), np.floor(Z).astype(np.int64)
        Y = np.arange(HOOG)[None, :, None]
        X3 = np.broadcast_to(Xi[:, None, :], vol.shape)
        Z3 = np.broadcast_to(Zi[:, None, :], vol.shape)
        Y3 = np.broadcast_to(Y, vol.shape)
        top = self.kol("top", tx, tz).astype(float)
        ti = np.round(top).astype(int)
        g1 = self.kol("g1", tx, tz).astype(float)
        nieuw = soort != 0
        # keep tree blocks above the new ground on the gentle mountain foot (blends with the forest next to it)
        g0 = self.kol("grond", tx, tz).astype(int)
        houd = (soort == 1) & (top - g1 < 6)
        boom = np.zeros(vol.shape, bool)
        if houd.any():
            groei = np.array([("leaves" in s or "_log" in s) for s in P.lijst], bool)
            boom = groei[vol] & houd[:, None, :] & (Y >= ti[:, None, :])
        oud = vol.copy()
        vol[np.broadcast_to(nieuw[:, None, :], vol.shape)] = 0
        vol[boom] = oud[boom]
        # original columns next to new ones: close their hollow underside (it could show in a cut)
        from scipy.ndimage import binary_dilation
        rand = binary_dilation(nieuw, iterations=2) & ~nieuw
        if rand.any():
            onder = (vol == 0) & (Y < g0[:, None, :] - 1) & rand[:, None, :]
            vol[onder] = STEEN
        geul = self.tun[1]
        gm, gt = tunnel_kolom(dict(geul, half=9), X, Z)
        boog = gm & (gt > .9) & (soort == 1)
        if boog.any():                                                   # De Uitmond: the gully leaves the mountain under a rock overhang
            ti = np.where(boog, np.maximum(ti, 76), ti)
            top = np.where(boog, np.maximum(top, 76.0), top)
        solid = nieuw[:, None, :] & (Y < ti[:, None, :]) & (Y >= 1)      # y 0 = the generator's bedrock
        vol[solid] = ROTS_MARK          # generic rock: its block is chosen after hollowing (only the skin is kept)
        nat = nieuw & (ti <= 62)        # the new river channel, the coast of zone 11: still water up to y 62
        if nat.any():
            vol[nat[:, None, :] & (Y >= ti[:, None, :]) & (Y <= 62)] = WATER
        # --- hollows (mountain only)
        lucht = np.zeros(vol.shape, bool)
        plaat = np.zeros(vol.shape, bool)
        info = {}

        def holte(m, fl, c, naam):
            if not m.any():
                return
            lo = np.where(m, np.ceil(fl), 1e9)
            hi = np.where(m, np.ceil(c), -1e9)
            lucht[:] |= (Y3 >= lo[:, None, :]) & (Y3 < hi[:, None, :])
            ii, kk = np.nonzero(m)
            f = fl[ii, kk]
            half = (f % 1) > .25
            plaat[ii[half], np.floor(f[half]).astype(int), kk[half]] = True
            if naam in info:
                m0, c0 = info[naam]
                info[naam] = (m | m0, np.where(m, c, c0))
            else:
                info[naam] = (m, np.where(m, c, -1))

        in_berg = soort == 1
        for h in V.HALLEN:
            R = max(h["L"], h["B"]) / 2 + 4
            if abs(h["x"] - (x0 + 32)) > R + 46 or abs(h["z"] - (z0 + 32)) > R + 46:
                continue
            m, vl, c = V.hal(h["k"], X, Z)
            holte(m & in_berg, vl, c, h["k"])
        for g in V.GAL:
            m, fl, c = V.galerij(g, X, Z)
            holte(m & in_berg, fl, c, "gal")
        for gg, hk in ((V.INGANG, "onderdak"), (V.UITGANG, "poort")):
            F, a0, a1, br, y, hoog = V.poortgang(gg, hk)
            a, b = F.l(X, Z)
            m = (a > a0) & (a < a1) & (np.abs(b) <= br) & in_berg
            q = np.clip(np.abs(b) / br, 0, 1)
            c = y + hoog * (1 - .5 * (1 - np.sqrt(1 - q * q)))
            holte(m, np.full(X.shape, float(y)), c, "poort_" + hk)
        # the shaft (Lichtschacht): from terrace 94 to the sky
        lx, lz = V.lichtschacht()
        m = (np.hypot(X - lx, Z - lz) < 3.2) & in_berg
        holte(m, np.full(X.shape, 94.0), np.full(X.shape, 400.0), "lichtschacht")
        vol[lucht] = AIR
        # slabs where a half floor sits on rock that no hollow took
        self.plaat = plaat & ~lucht & (vol != AIR)
        # --- gallery floors between the two rim points are a ramp of rock (no step where a hall's wobbly edge carved deeper)
        for g in V.GAL:
            m, fl, c = V.galerij(g, X, Z)
            _, tt = V.lijnstuk(X, Z, g["A"], g["B"], 26)
            Lg = math.hypot(g["A"][0] - g["B"][0], g["A"][1] - g["B"][1])
            m &= in_berg & (tt > 0) & (tt < 1)
            if not m.any():
                continue
            lo = np.where(m, np.floor(fl), -1)
            half = m & ((fl % 1) > .25)
            vul = (Y3 < lo[:, None, :]) & (vol == AIR)
            vol[vul] = ROTS_MARK
            hc = half[:, None, :] & (Y3 == lo[:, None, :]) & (vol == AIR)
            vol[hc] = ROTS_MARK
            self.plaat |= hc
        # --- paths with fill: Dieptal ramps, the secret stair, the shaft door, Schacht 13's mouth
        paden = [(p, 3.5, 5, "tuff") for p in V.dieptal_hellingen()]
        paden.append((V.schacht13_pad(), 1.5, 3, "deepslate_tiles"))
        paden.append((V.lichtschacht_deur(), 2.0, 4, "stone"))
        Fd = V.FR["dieptal"]
        ga, gb = Fd.l(V.GEHEIM["x"], V.GEHEIM["z"])
        paden.append(([(*Fd.w(ga, gb - 3), 58), (*Fd.w(ga, gb + 4), 58)], 3.0, 6, "deepslate_tiles"))
        paden.append((V.schacht_nul_pad(), 3.5, 4, "tuff"))
        for pts, half, hoog, mn in paden:
            xs_ = [p[0] for p in pts]
            zs_ = [p[1] for p in pts]
            if min(xs_) - 8 > x0 + W or max(xs_) + 8 < x0 or min(zs_) - 8 > z0 + T or max(zs_) + 8 < z0:
                continue
            m, fl, c = V.pad(X, Z, pts, half, hoog)
            m &= in_berg
            if not m.any():
                continue
            ii, kk = np.nonzero(m)
            mid = P.id(mn)
            for j in range(len(ii)):
                f = fl[ii[j], kk[j]]
                fi = int(math.floor(f))
                col = vol[ii[j], :, kk[j]]
                onder = col[:fi] == AIR
                col[:fi][onder] = ROTS_MARK
                col[fi - 1] = mid
                col[fi:int(math.ceil(c[ii[j], kk[j]]))] = AIR
                self.plaat[ii[j], fi:int(math.ceil(c[ii[j], kk[j]])), kk[j]] = False
                if f - fi > .25:
                    col[fi] = slab_van(mid)
        # --- fluids
        if "glimgrot" in info:
            m = info["glimgrot"][0][:, None, :] & (vol == AIR) & (Y3 <= 56) & (Y3 >= 1)
            vol[m] = WATER
        if "kathedraal" in info:
            m = info["kathedraal"][0][:, None, :] & (vol == AIR) & (Y3 <= 11) & (Y3 >= 1)
            vol[m] = LAVA
        for tn in self.tun:
            xs_ = [p[0] for p in tn["punten"]]
            zs_ = [p[1] for p in tn["punten"]]
            if min(xs_) - 10 > x0 + W or max(xs_) + 10 < x0 or min(zs_) - 10 > z0 + T or max(zs_) + 10 < z0:
                continue
            m, tt = tunnel_kolom(tn, X, Z)
            m &= in_berg
            if not m.any():
                continue
            hm, _, _ = V.hal(tn["hal"], X, Z)
            Fh = V.FR[tn["hal"]]
            # the rooster band: within 3 outside the hall boundary
            ah, bh = Fh.l(X, Z)
            hh = V.H[tn["hal"]]
            rr = V.rho(hh, ah, bh, .07, 2)
            band = (rr > 1) & (rr <= 1 + 3.0 / (hh["B"] / 2))
            ii, kk = np.nonzero(m)
            for j in range(len(ii)):
                i, k = ii[j], kk[j]
                t = tt[i, k]
                wtop, ceil = None, None
                for (a, b, w, c) in tn["seg"]:
                    if a <= t < b:
                        wtop, ceil = w, c
                if wtop is None:
                    continue
                col = vol[i, :, k]
                if hm[i, k] and tn["naam"] == "instroom":
                    continue          # the inflow stops at the rooster (no water inside the hall)
                if hm[i, k]:
                    # the lake channel inside the hall: cut through the shore at the lake's level
                    col[tn["bed"]:wtop + 1] = WATER
                    col[tn["bed"] - 1] = P.id("deepslate")
                    continue
                col[tn["bed"] - 1] = P.id("deepslate")
                if band[i, k] and tn["naam"] == "instroom":
                    col[tn["bed"]:ceil] = TRALIE      # the inflow ends in a fixed grate (no way in from the west)
                    continue
                # (the Smokkelgeul's grate is a per-player door: free water/air in the tiles, Z10Barrieres shuts it)
                col[tn["bed"]:wtop + 1] = WATER
                col[wtop + 1:ceil] = AIR
        # --- glow placeholders: ceiling stars + the Bergeshart
        for k, (m, cc) in info.items():
            if k not in GLOED or not GLOED[k]:
                continue
            ii, kk = np.nonzero(m)
            hsh = hash3(Xi[ii, kk], Xi[ii, kk] * 0 + 7, Zi[ii, kk], 81)
            for j in np.nonzero(hsh < GLOED_P[k])[0]:
                i, kz = ii[j], kk[j]
                yc = int(math.ceil(cc[i, kz]))
                if 0 < yc < HOOG and vol[i, yc, kz] == ROTS_MARK and vol[i, yc - 1, kz] == AIR and yc < ti[i, kz] - 2:
                    g = GLOED[k]
                    if isinstance(g, tuple):
                        g = g[int(hsh[j] * 1e4) % 2]
                    vol[i, yc, kz] = P.id(g)
        if "kathedraal" in info:
            Fk = V.FR["kathedraal"]
            a, b = Fk.l(X, Z)
            d = np.hypot(a, b)
            m = (d < 4.5) & in_berg
            for i, kz in zip(*np.nonzero(m)):
                hgt = int(5 - d[i, kz])
                vol[i, 70:70 + hgt, kz] = P.id("pearlescent_froglight")
        # galleries: one warm light in the ceiling every ~20 blocks along the axis
        if "gal" in info:
            gm, gc = info["gal"]
            for g in V.GAL:
                dist, tt = V.lijnstuk(X, Z, g["A"], g["B"], 0)
                L = math.hypot(g["A"][0] - g["B"][0], g["A"][1] - g["B"][1])
                m = (dist < .8) & ((tt * L) % 20 < 1) & gm
                for i, kz in zip(*np.nonzero(m)):
                    yc = int(math.ceil(gc[i, kz]))
                    if 0 < yc < ti[i, kz] - 2 and vol[i, yc, kz] == ROTS_MARK and vol[i, yc - 1, kz] == AIR:
                        vol[i, yc, kz] = P.id("shroomlight")
        # --- zone 11: the four ring walls (plain outlines, full height, gaps at the gates)
        if (soort == 2).any():
            self.muren(vol, X, Z, Xi, Zi, Y3, soort, top, ti)
        # --- leaks inside this tile (fluid next to air)
        self.lekcheck(vol, tx, tz)
        self.ctx = dict(tx=tx, tz=tz, X=X, Z=Z, Xi=Xi, Zi=Zi, X3=X3, Y3=Y3, Z3=Z3, soort=soort, top=top, ti=ti, g1=g1)
        return vol

    def kleur(self, vol):
        """after hollowing: the rock of every kept ROTS_MARK cell, then the half floors become slabs of that rock."""
        c = self.ctx
        X, Z, Xi, Zi, soort, top, ti, g1 = c["X"], c["Z"], c["Xi"], c["Zi"], c["soort"], c["top"], c["ti"], c["g1"]
        mk = vol == ROTS_MARK
        xs, ys, zs = np.nonzero(mk)
        if len(xs):
            gx, gz = Xi[xs, zs], Zi[xs, zs]
            srt = soort[xs, zs]
            tic = ti[xs, zs]
            uit = np.full(len(xs), STEEN, np.uint16)
            # --- the mountain (and everything carved: also for soort 0 next to it)
            m1 = srt != 2
            if m1.any():
                best = np.full(len(xs), 1e9)
                halk = np.zeros(len(xs), int)
                for i, h in enumerate(V.HALLEN):
                    a, b = V.FR[h["k"]].l(gx + .5, gz + .5)
                    d = np.hypot(a / h["L"], b / h["B"])
                    beter = d < best
                    best = np.where(beter, d, best)
                    halk = np.where(beter, i, halk)
                binnen = m1 & (ys < tic - 6)
                for i, k in enumerate(HAL_VOLGORDE):
                    m = binnen & (halk == i)
                    if m.any():
                        uit[m] = gesteente(k, gx[m], ys[m], gz[m])
                buiten = m1 & ~binnen
                if buiten.any():
                    _, t_ = V.ridge_s_t(gx[buiten] + .5, gz[buiten] + .5)
                    h = hash3c(gx[buiten], ys[buiten], gz[buiten], 61)
                    ew = hash3c(gx[buiten], ys[buiten] * 0, gz[buiten], 62) < sm(-80, 80, t_)
                    uit[buiten] = np.where(ew, kies(BUITEN_O, h), kies(BUITEN_W, h))
                    # the top block: snow high up (not on steep faces, except very high), the committed surface on the low foot
                    gtz, gtx = np.gradient(top)
                    steil = np.hypot(gtx, gtz) > 1.6
                    sneeuwlijn = 236 + 14 * vnoise(X, Z, 40, 63)
                    tb = buiten & (ys == tic - 1) & (srt == 1)
                    if tb.any():
                        k_ = np.nonzero(tb)[0]
                        tt_ = top[xs[k_], zs[k_]]
                        sl = sneeuwlijn[xs[k_], zs[k_]]
                        vlek = hash3(gx[k_], gx[k_] * 0 + 3, gz[k_], 64)          # snow in patches (the render: speckled crowns)
                        sn = ((tt_ > sl + 8) & ~steil[xs[k_], zs[k_]] & (vlek < .62)) | ((tt_ > sl + 34) & (vlek < .85))
                        uit[k_[sn]] = SNEEUW
                        voet = (tt_ - g1[xs[k_], zs[k_]] < 4) & (tt_ < 120) & ~sn
                        if voet.any():
                            opp = self.kol("opp", c["tx"], c["tz"])
                            for j in k_[voet]:
                                o = str(self.namen[opp[xs[j], zs[j]]])
                                if o and o != "minecraft:air" and not any(q in o for q in ("sand", "gravel", "powder", "water", "path")):
                                    uit[j] = P.id(o + "[snowy=false]" if o in ("minecraft:grass_block", "minecraft:podzol", "minecraft:mycelium") else o)
            # --- Het Keizerrijk
            m2 = srt == 2
            if m2.any():
                r, th = V11.polair(gx[m2] + .5, gz[m2] + .5)
                land = np.where(r > V11.muur_r(th, 1), 1, np.where(r > V11.muur_r(th, 2), 2, np.where(r > V11.muur_r(th, 3), 3,
                                np.where(r > V11.muur_r(th, 4), 4, 5))))
                kam = self.kol("kam", c["tx"], c["tz"])[xs[m2], zs[m2]] & (top[xs[m2], zs[m2]] > 120)
                kust = top[xs[m2], zs[m2]] < 66
                dicht = ys[m2] >= tic[m2] - 4
                h = hash3c(gx[m2], ys[m2], gz[m2], 71)
                u2 = np.full(int(m2.sum()), STEEN, np.uint16)
                for n in (1, 2, 3, 4):
                    m = dicht & (land == n) & ~kam & ~kust
                    if m.any():
                        u2[m] = kies(LAND[n], h[m])
                m = dicht & (land == 5)
                if m.any():
                    yy = ys[m2][m]
                    u2[m] = np.where(yy < 74, np.where(h[m] < .6, P.id("light_gray_concrete"), P.id("gray_concrete")),
                                     np.where((yy % 6) < 3, P.id("calcite"), P.id("polished_diorite")))
                m = dicht & kust & ~kam
                if m.any():
                    u2[m] = kies(KUST, h[m])
                m = kam
                if m.any():
                    u2[m] = kies(KAM, h[m])
                uit[m2] = u2
            vol[xs, ys, zs] = uit
        pl = self.plaat & (vol != AIR) & (vol != WATER) & (vol != LAVA)
        if pl.any():
            for i in np.unique(vol[pl]):
                vol[pl & (vol == i)] = slab_van(int(i))
        return vol

    def muren(self, vol, X, Z, Xi, Zi, Y3, soort, top, ti):
        r, th = V11.polair(X, Z)
        zone = (soort == 2)
        for n in (1, 2, 3, 4):
            if n < 4:
                M = V11.MUUR[n]
                rm = V11.muur_r(th, n)
                dd = r - rm
                kol = (np.abs(dd) <= M["d"] / 2) & zone
                if not kol.any():
                    continue
                # ground along the wall: the highest of inside and outside
                ux, uz = (X - V11.C[0]) / np.maximum(r, 1), (Z - V11.C[1]) / np.maximum(r, 1)
                gu = self.plan_bij("top", V11.C[0] + ux * (rm + M["d"]), V11.C[1] + uz * (rm + M["d"]))
                gi = self.plan_bij("top", V11.C[0] + ux * (rm - M["d"]), V11.C[1] + uz * (rm - M["d"]))
                gr = np.maximum(np.maximum(gu, gi), top)
                hoog = M["h"]
            else:
                kol = (r >= V11.BURCHT["r0"]) & (r <= V11.BURCHT["r1"]) & zone
                if not kol.any():
                    continue
                rm = (V11.BURCHT["r0"] + V11.BURCHT["r1"]) / 2 + 0 * r
                gr = np.full(r.shape, float(V11.BURCHT["yb"]))
                hoog = V11.BURCHT["yt"] - V11.BURCHT["yb"]
            _, thp, breed, ph = V11.RINGEN[n - 1][1:]
            dth = (th - thp + 180) % 360 - 180
            boog = dth * np.pi / 180 * rm
            gat = np.abs(boog) < breed / 2
            onder = np.minimum(ti, np.floor(gr).astype(int)) - 2
            boven = np.floor(gr + hoog).astype(int)
            pas = np.floor(gr).astype(int) + ph
            mid = P.id(MUUR_MAT[n])
            for i, k in zip(*np.nonzero(kol)):
                a, b = max(onder[i, k], 0), min(boven[i, k], HOOG)
                col = vol[i, :, k]
                if gat[i, k]:
                    col[a:ti[i, k]] = mid
                    col[max(pas[i, k], ti[i, k]):b] = mid
                else:
                    col[a:b] = mid

    def lekcheck(self, vol, tx, tz):
        vl = (vol == WATER) | (vol == LAVA)
        if not vl.any():
            return
        lucht = vol == AIR
        lucht[:, 0, :] = False            # y 0 = the generator's bedrock
        bur = np.zeros(vol.shape, bool)
        bur[1:] |= lucht[:-1]
        bur[:-1] |= lucht[1:]
        bur[:, :, 1:] |= lucht[:, :, :-1]
        bur[:, :, :-1] |= lucht[:, :, 1:]
        bur[:, :-1] |= lucht[:, 1:] & False
        bur[:, 1:] |= lucht[:, :-1]          # air below a fluid
        lek = vl & bur
        if lek.any():
            xs, ys, zs = np.nonzero(lek)
            self.lek.append((tx, tz, int(lek.sum()), int(xs[0] + tx * T - HALO), int(ys[0]), int(zs[0] + tz * T - HALO)))


def opaak_lut():
    lut = np.zeros(len(P.lijst), bool)
    for i, s in enumerate(P.lijst):
        n = s.split(":")[1]
        lut[i] = not any(q in n for q in OPAAK_NIET) and not n.startswith(("air", "cave_air"))
        if "leaves" in n or "log" in n or "glass" in n or "_planks" in n and "[" in n:
            lut[i] = "log" in n
    return lut


def hol(vol, lut):
    """keep only blocks with a see-through neighbour. vol has a HALO border (only the middle is written); y 0 is the bedrock."""
    occ = lut[vol]
    occ[:, 0, :] = True
    inn = occ.copy()
    inn[0, :, :] = inn[-1, :, :] = False
    inn[:, 0, :] = inn[:, -1, :] = False
    inn[:, :, 0] = inn[:, :, -1] = False
    inn[1:-1, 1:-1, 1:-1] &= occ[:-2, 1:-1, 1:-1] & occ[2:, 1:-1, 1:-1] & occ[1:-1, :-2, 1:-1] & \
        occ[1:-1, 2:, 1:-1] & occ[1:-1, 1:-1, :-2] & occ[1:-1, 1:-1, 2:]
    vol[inn] = 0
    return vol


def tegels_om_te_schrijven(plan):
    s = plan["soort"]
    uit = []
    for tx in range(BA.TX0, BA.TX1 + 1):
        for tz in range(BA.TZ0, BA.TZ1 + 1):
            i0, j0 = tx * T - BA.X0, tz * T - BA.Z0
            if s[i0:i0 + T, j0:j0 + T].any():
                uit.append((tx, tz))
    return uit


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--alleen", default="")
    ap.add_argument("--droog", action="store_true")
    ap.add_argument("--geen-pass", action="store_true")
    ap.add_argument("--uit", default=TEGELS)
    a = ap.parse_args()
    t0 = time.time()
    B = Bouwer()
    lijst = tegels_om_te_schrijven(B.plan)
    if a.alleen:
        want = {tuple(int(v) for v in p.split(",")) for p in a.alleen.split(";") if p}
        lijst = [t for t in lijst if t in want]
    print(f"maak10: {len(lijst)} tiles; tunnels {[(tn['naam'], [tuple(round(v) for v in p) for p in tn['punten']]) for tn in B.tun]}", flush=True)
    import nbtsnel
    import verbind as VB
    geschreven = []
    for n, (tx, tz) in enumerate(lijst):
        vol = B.tegel(tx, tz)
        if vol is None:
            continue
        lut = opaak_lut()
        vol = hol(vol, lut)
        vol = B.kleur(vol)
        vol = np.ascontiguousarray(vol[HALO:HALO + T, :, HALO:HALO + T])
        if not a.droog:
            extra = {}
            if os.path.exists(B.TG.pad((tx, tz))):
                oud = B.TG.dicht((tx, tz))
                for k, raw in B.TG.nbt((tx, tz)).items():
                    if vol[k] != 0 and P.lijst[vol[k]] == B.TG.pal[oud[k]]:
                        extra[k] = raw
            xs, ys, zs = np.nonzero(vol)
            ids = vol[xs, ys, zs]
            gebruikt, inv = np.unique(ids, return_inverse=True)
            palette = [VB.splits(P.lijst[i]) for i in gebruikt]
            nbtsnel.schrijf(os.path.join(a.uit, f"t_{tx}_{tz}.nbt"), (T, HOOG, T), palette, xs.astype(np.int32), ys.astype(np.int32),
                            zs.astype(np.int32), inv.astype(np.int32), extra or None)
            B.TG.cache.pop((tx, tz), None)
        geschreven.append((tx, tz))
        if n % 25 == 0:
            print(f"  {n}/{len(lijst)} t_{tx}_{tz} ({time.time() - t0:.0f} s)", flush=True)
    print(f"maak10: {len(geschreven)} tiles in {time.time() - t0:.0f} s; leaks: {len(B.lek)}", flush=True)
    for l in B.lek[:30]:
        print("  lek", l)
    if a.alleen and os.path.exists(LOG):          # a partial run keeps the full list of written tiles
        geschreven = sorted(set(geschreven) | {tuple(int(v) for v in q.split(",")) for q in open(LOG).read().split(";") if q})
    with open(LOG, "w", encoding="utf-8") as f:
        f.write(";".join(f"{x},{z}" for x, z in geschreven))
    if not a.droog and not a.geen_pass and geschreven and a.uit == TEGELS:
        alleen = ";".join(f"{x},{z}" for x, z in geschreven)
        import subprocess
        for script in ("verbind.py", "vrijpad.py"):
            print("pass", script, flush=True)
            subprocess.run([sys.executable, os.path.join(VR, script), "--alleen", alleen], check=False)


if __name__ == "__main__":
    main()
