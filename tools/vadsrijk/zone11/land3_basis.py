"""Zone 11 land3 (Grauwhoven, ring III): the window, the masks, the ground helpers and the tile writer.

The land (126-z11-land, BASIS) wrote the ground as a 1-block SKIN: under the surface there is nothing (void). So a build:
  1. reads the land's tiles at BASIS (git show, cached in _cache/land3_land): never what a previous run wrote (idempotent);
  2. makes the ground solid again below the plan's floor (plan11: H = first air) in every land column of the window ("vast");
  3. draws (spoor: touched cells are remembered);
  4. hollows again (only blocks with a see-through neighbour stay) and writes ONLY this slice's columns (M) into the CURRENT tiles:
     a touched column = the new hollowed column, an untouched column of M = the land's column exactly; every other column of a
     shared tile keeps what is there now (another slice's work).
Coordinates are world blocks. A "stand y" / feet cell = the first air cell above the floor (plan H 113 -> 113; H 113.5 -> 113, on a slab).
"""
import math
import os
import subprocess
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
ROOT = os.path.abspath(os.path.join(VR, "..", ".."))
for _p in (HIER, VR, os.path.join(VR, "zone10"), os.path.join(VR, "zone8", "kit"), os.path.join(VR, "wereld"), os.path.join(VR, "audit")):
    if _p not in sys.path:
        sys.path.insert(0, _p)
import adapter as A  # noqa: E402
import tegellezer as TL  # noqa: E402
import vorm11 as V  # noqa: E402
import lay11 as L  # noqa: E402
import plan11 as PL  # noqa: E402

BASIS = "45fcfc828"                     # 126-z11 with the land merged (ground, walls, gates, pipes, plots, tint)
TEGELREL = "src/main/resources/data/guhs/structure/vadsrijk/tegels"
TEGELS = os.path.join(ROOT, *TEGELREL.split("/"))
CACHE = os.path.join(VR, "_cache", "land3_land")
T, HOOG = 64, 320
TX0, TX1, TZ0, TZ1 = 92, 105, -63, -51
X0, Z0 = TX0 * T, TZ0 * T
X1, Z1 = (TX1 + 1) * T, (TZ1 + 1) * T
NX, NZ = X1 - X0, Z1 - Z0
Y0, Y1 = 60, 252
KL = PL.KL
RING = 3
GEEN_GROND = ("air", "water", "lava", "light")


def log(*a):
    import time
    print(time.strftime("%H:%M:%S"), "land3", *a, flush=True)


def tegel_pad(t, map_=TEGELS):
    return os.path.join(map_, f"t_{t[0]}_{t[1]}.nbt")


def alle_tegels():
    return [(tx, tz) for tx in range(TX0, TX1 + 1) for tz in range(TZ0, TZ1 + 1)]


def land_tegels():
    os.makedirs(CACHE, exist_ok=True)
    for t in alle_tegels():
        p = tegel_pad(t, CACHE)
        if os.path.exists(p):
            continue
        r = subprocess.run(["git", "show", f"{BASIS}:{TEGELREL}/t_{t[0]}_{t[1]}.nbt"], cwd=ROOT, capture_output=True)
        if r.returncode == 0:
            with open(p, "wb") as f:
                f.write(r.stdout)
    return CACHE


# ------------------------------------------------------------------------------------------------ geometry
def polair(x, z):
    return V.polair(x, z)


def P(r, th):
    return V.P(r, th)


def richting(th):
    """unit vector (dx, dz) pointing outward (away from the Schaal) at angle th."""
    t = math.radians(th)
    return math.cos(t), -math.sin(t)


def facing_van(dx, dz):
    """the horizontal facing nearest to a direction (dx, dz) in world terms (east = +x, south = +z)."""
    if abs(dx) >= abs(dz):
        return "east" if dx > 0 else "west"
    return "south" if dz > 0 else "north"


TEGEN = {"north": "south", "south": "north", "east": "west", "west": "east"}
DIR = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}


class Frame:
    """a local frame at (cx, cz): a along direction th (degrees, 0 = east, 90 = north), b to the left of a."""

    def __init__(self, cx, cz, th):
        self.cx, self.cz, self.th = cx, cz, th
        t = math.radians(th)
        self.ax, self.az = math.cos(t), -math.sin(t)          # a in world
        self.bx, self.bz = -math.sin(t), -math.cos(t)         # b in world (left of a)

    def w(self, a, b):
        return self.cx + a * self.ax + b * self.bx, self.cz + a * self.az + b * self.bz

    def l(self, x, z):
        dx, dz = np.asarray(x, float) - self.cx, np.asarray(z, float) - self.cz
        return dx * self.ax + dz * self.az, dx * self.bx + dz * self.bz

    def facing(self, a, b):
        """the world facing of the local direction (a, b)."""
        return facing_van(a * self.ax + b * self.bx, a * self.az + b * self.bz)


def eigen_masker():
    """the M mask of Bouw.eigen without reading the tiles (for the checks)."""
    class _Q:
        pass
    q = _Q()
    p = PL.laad()
    px, pz = int(p["x0"]), int(p["z0"])
    sl = (slice(X0 - px, X0 - px + NX), slice(Z0 - pz, Z0 - pz + NZ))
    q.mine, q.ring = p["mine"][sl], p["ring"][sl]
    xs = np.arange(X0, X1) + .5
    zs = np.arange(Z0, Z1) + .5
    q.X, q.Z = np.meshgrid(xs, zs, indexing="ij")
    q.r, q.th = V.polair(q.X, q.Z)
    return Bouw.eigen(q)


# ------------------------------------------------------------------------------------------------ the build state
class Bouw:
    def __init__(self):
        land_tegels()
        p = PL.laad()
        px, pz = int(p["x0"]), int(p["z0"])
        i0, k0 = X0 - px, Z0 - pz
        sl = (slice(i0, i0 + NX), slice(k0, k0 + NZ))
        self.H = p["H"][sl].astype(float)          # floor (first air, half blocks)
        self.kl = p["kl"][sl]
        self.ring = p["ring"][sl]
        self.mine = p["mine"][sl]
        self.net = p["net"][sl]
        xs = np.arange(X0, X1) + .5
        zs = np.arange(Z0, Z1) + .5
        self.X, self.Z = np.meshgrid(xs, zs, indexing="ij")
        self.r, self.th = V.polair(self.X, self.Z)
        self.M = self.eigen()
        self.Hn = self.H.copy()                    # the new floor (regraded plazas)
        self.vrij = np.zeros((NX, NZ), bool)       # cells where no city house may stand (special places, squares, pipes)
        self.ankers = {}                           # id -> [x, y, z]
        self.gebieden = []
        self.tellers = {}
        self.W = A.Venster(X0, Z0, X1, Z1, Y0, Y1)
        self.be_land = {}
        self.laad()
        self.vast()
        self.W.spoor()

    # ---- masks
    def eigen(self):
        """bool [NX, NZ]: the columns land3 writes: ring III of the plan, without the wall-2 structure within 40 of gate 2 (land2's
        gate) and without De Lange-Vingerpoort's gatehouse and Muur 3 within 40 of it (land4's)."""
        m = self.mine & (self.ring == RING)
        (g2x, g2z), _ = V.poort(2)
        (g3x, g3z), _ = V.poort(3)
        muur2 = V.muur_voet(self.X, self.Z, extra=1) & (np.abs(self.r - V.muur_r(self.th, 2)) < 30)
        m &= ~(muur2 & (np.hypot(self.X - g2x, self.Z - g2z) < 40))
        muur3 = V.muur_voet(self.X, self.Z, extra=1) & (np.abs(self.r - V.muur_r(self.th, 3)) < 30)
        m &= ~(muur3 & (np.hypot(self.X - g3x, self.Z - g3z) < 40))
        # De Lange-Vingerpoort's gatehouse is land4's (both halves of Muur 3 between its towers, its decor): frame a -14..13, |b| <= 24
        a, b = PL.lokaal(self.X, self.Z, g3x, g3z, V.RINGEN[2][2])
        m &= ~((a >= -15) & (a <= 14) & (np.abs(b) <= 25))
        return m

    def ij(self, x, z):
        return int(math.floor(x)) - X0, int(math.floor(z)) - Z0

    def binnen(self, x, z):
        i, k = self.ij(x, z)
        return 0 <= i < NX and 0 <= k < NZ

    def eigen_op(self, x, z):
        i, k = self.ij(x, z)
        return 0 <= i < NX and 0 <= k < NZ and bool(self.M[i, k])

    def vloer(self, x, z):
        """feet cell y of the (new) floor at a column."""
        i, k = self.ij(x, z)
        return int(math.floor(self.Hn[i, k]))

    def hoogte(self, x, z):
        i, k = self.ij(x, z)
        return float(self.Hn[i, k])

    # ---- read the land
    def laad(self):
        """the window: the CURRENT tiles (the neighbours' work round ring III), with ring III's own columns (M) from the land's
        tiles at BASIS (so a rerun always starts from the bare ground of ring III)."""
        import verbind as VB
        W = self.W
        for map_ in (TEGELS, CACHE):
            TG = VB._Tegels(map_)
            for t in alle_tegels():
                p = tegel_pad(t, map_)
                if not os.path.exists(p):
                    continue
                pal, (xs, ys, zs, st) = TL.lees(p)
                lut = np.array([W.id(s) for s in pal], np.uint16)
                ok = (ys >= Y0) & (ys < Y1)
                gx, gz = xs + t[0] * T - X0, zs + t[1] * T - Z0
                if map_ == CACHE:
                    i0, k0 = t[0] * T - X0, t[1] * T - Z0
                    mt = self.M[i0:i0 + T, k0:k0 + T]
                    W.v[i0:i0 + T, :, k0:k0 + T][np.broadcast_to(mt[:, None, :], (T, W.s[1], T))] = 0
                    ok &= mt[xs, zs]
                W.v[gx[ok], ys[ok] - Y0, gz[ok]] = lut[st[ok]]
                if map_ == CACHE:
                    for k, raw in TG.nbt(t).items():
                        self.be_land[(k[0] + t[0] * T, k[1], k[2] + t[1] * T)] = raw
        self.basis_v = None
        log("land read", W.s, len(W.pal), "states")

    def vast(self):
        """the ground solid again below the plan's floor in every land column of the window (air only)."""
        W = self.W
        lucht = np.array([any(w in s for w in GEEN_GROND) for s in W.pal], bool)
        steen = W.id("minecraft:stone")
        top = np.floor(self.H).astype(int) - Y0                     # cells y < floor(H) are ground
        Y = np.arange(W.s[1])[None, :, None]
        for i0 in range(0, NX, 64):
            sl = slice(i0, i0 + 64)
            v = W.v[sl]
            m = (Y < top[sl][:, None, :]) & self.mine[sl][:, None, :] & lucht[v]
            v[m] = steen
        self.basis_v = None

    # ---- ground editing (columns)
    def grond(self, x, z, h, opp="polished_andesite", onder="stone_bricks", plaat=None, ruim=6):
        """set the floor of a column to h (half blocks): solid up to it, a bottom slab on .5, air above (ruim cells over the old top)."""
        i, k = self.ij(x, z)
        if not (0 <= i < NX and 0 <= k < NZ):
            return
        W = self.W
        oud = self.Hn[i, k]
        f = int(math.floor(h))
        hoog = int(max(oud, h)) + ruim
        W.vul(x, f, z, x, hoog, z, None)
        W.vul(x, Y0 + 1, z, x, f - 2, z, onder, keep=True)
        for y in range(f - 2, f):
            W.zet(x, y, z, onder if y < f - 1 else opp)
        if h - f > .25:
            W.zet(x, f, z, plaat or A_SLAB.get(opp.split("[")[0], "stone_brick_slab") + "[type=bottom,waterlogged=false]")
        self.Hn[i, k] = h

    def zetv(self, I, Y, K, s):
        """vectorised set: window column indices I, K and world Y (arrays of the same length); s = state (None = air)."""
        W = self.W
        I, Y, K = np.atleast_1d(I), np.atleast_1d(Y), np.atleast_1d(K)
        j = Y - Y0
        ok = (j >= 0) & (j < W.s[1]) & (I >= 0) & (I < NX) & (K >= 0) & (K < NZ)
        W.v[I[ok], j[ok], K[ok]] = W.id(s) if s else 0
        W._raak[0][I[ok], j[ok], K[ok]] = True

    def kolom(self, mask, y1, y2, s, alleen_lucht=False):
        """fill y1..y2 (incl.) in every column of a 2D window mask."""
        I, K = np.nonzero(mask)
        if not len(I):
            return
        W = self.W
        sid = W.id(s) if s else 0
        for y in range(int(y1), int(y2) + 1):
            j = y - Y0
            if 0 <= j < W.s[1]:
                if alleen_lucht:
                    ok = W.v[I, j, K] == 0
                    W.v[I[ok], j, K[ok]] = sid
                    W._raak[0][I[ok], j, K[ok]] = True
                else:
                    W.v[I, j, K] = sid
                    W._raak[0][I, j, K] = True

    def schijf(self, cx, cz, r):
        """2D window mask of a disk (block middles)."""
        return np.hypot(self.X - cx, self.Z - cz) <= r

    def stand(self, x, y, z):
        """is (x, y, z) a stand cell (2 free cells on a solid/slab/stair)?"""
        W = self.W
        a, b, c = W.get(x, y - 1, z), W.get(x, y, z), W.get(x, y + 1, z)
        vrij = lambda s: s.split("[")[0] in ("minecraft:air", "minecraft:light") or "decor" in s or "carpet" in s
        return vrij(b) and vrij(c) and not vrij(a) and "fence" not in a and "_wall" not in a and "pane" not in a

    def decor(self, x, y, z, soort, facing="south", ring=RING):
        self.W.zet(x, y, z, f"guhs:vr_zone11_decor[facing={facing},ring={ring},soort={soort}]")
        self.tellers[soort] = self.tellers.get(soort, 0) + 1

    def anker(self, id_, x, y, z):
        self.ankers[id_] = [int(math.floor(x)), int(y), int(math.floor(z))]


A_SLAB = {"polished_andesite": "polished_andesite_slab", "stone_bricks": "stone_brick_slab", "andesite": "andesite_slab",
          "smooth_stone": "smooth_stone_slab", "stone": "stone_slab", "cobblestone": "cobblestone_slab", "tuff": "tuff_slab",
          "polished_tuff": "polished_tuff_slab", "tuff_bricks": "tuff_brick_slab", "deepslate_tiles": "deepslate_tile_slab",
          "polished_deepslate": "polished_deepslate_slab", "deepslate_bricks": "deepslate_brick_slab", "bricks": "brick_slab",
          "mud_bricks": "mud_brick_slab", "cracked_stone_bricks": "stone_brick_slab", "chiseled_stone_bricks": "stone_brick_slab"}


# ------------------------------------------------------------------------------------------------ hollow + write
def opaak_lut(pal):
    return np.array([i > 0 and A.vol_blok(s) and "light" not in s for i, s in enumerate(pal)], bool)


def schrijf(B, droog=False):
    """Hollow the window and write the M columns into the current tiles (touched = new, untouched = the land's column)."""
    import verbind as VB
    import nbtsnel
    import blokken as BL
    W = B.W
    raak = W._raak[0]
    geraakt = raak.any(axis=1) & B.M                     # [NX, NZ]
    log("columns touched", int(geraakt.sum()), "of", int(B.M.sum()))
    op = opaak_lut(W.pal)
    # land columns as they are in the base tiles (for the untouched M columns): read again from the cache
    TG0 = VB._Tegels(CACHE)
    TG = VB._Tegels(TEGELS)
    onb = BL.controleer(type("P", (), {"lijst": [s for s in W.pal]})())
    if onb:
        log("ONBEKENDE BLOKKEN:", onb)
    geschreven = []
    for t in alle_tegels():
        tx, tz = t
        i0, k0 = tx * T - X0, tz * T - Z0
        mt = B.M[i0:i0 + T, k0:k0 + T]
        if not mt.any():
            continue
        gt = geraakt[i0:i0 + T, k0:k0 + T]
        cur = TG.dicht(t)
        pal = list(TG.pal)
        idx = {s: i for i, s in enumerate(pal)}

        def pid(s):
            i = idx.get(s)
            if i is None:
                i = idx[s] = len(pal)
                pal.append(s)
                TG.idx[s] = i
                TG.pal.append(s)
            return i

        vol = cur.astype(np.int64) if cur is not None else np.zeros((T, HOOG, T), np.int64)
        # untouched M columns: exactly the land's column (idempotent: a rerun that touches less leaves nothing of an older run)
        base = TG0.dicht(t)
        if base is not None:
            lut0 = np.array([pid(s) for s in TG0.pal], np.int64)
            b3 = np.broadcast_to((mt & ~gt)[:, None, :], vol.shape)
            vol[b3] = lut0[base.astype(np.int64)][b3]
        # touched columns: the hollowed window (with a 1-cell border from the window for the neighbours)
        if gt.any():
            a0, a1 = max(i0 - 1, 0), min(i0 + T + 1, NX)
            c0, c1 = max(k0 - 1, 0), min(k0 + T + 1, NZ)
            sub = W.v[a0:a1, :, c0:c1]
            occ = op[sub]
            inn = occ.copy()
            inn[:, 0, :] = True                               # (the window's bottom: below is ground)
            inn[:, -1, :] = False
            inn[0, :, :] = inn[-1, :, :] = False
            inn[:, :, 0] = inn[:, :, -1] = False
            inn[1:-1, 1:-1, 1:-1] = occ[1:-1, 1:-1, 1:-1] & occ[:-2, 1:-1, 1:-1] & occ[2:, 1:-1, 1:-1] & occ[1:-1, :-2, 1:-1] & \
                occ[1:-1, 2:, 1:-1] & occ[1:-1, 1:-1, :-2] & occ[1:-1, 1:-1, 2:]
            inn[:, 0, :] = occ[:, 0, :] & np.roll(occ, -1, axis=1)[:, 0, :]
            h = sub.astype(np.int64)
            h[inn] = 0
            lut = np.array([pid(s) if i else 0 for i, s in enumerate(W.pal)], np.int64)
            h = lut[h]
            ii, kk = i0 - a0, k0 - c0
            hh = h[ii:ii + T, :, kk:kk + T]
            reg = vol[:, Y0:Y1, :]
            g3 = np.broadcast_to(gt[:, None, :], reg.shape)
            reg[g3] = hh[g3]
            # below the window: nothing changes (the land's skin)
        # block entities
        be = {}
        if cur is not None and os.path.exists(TG.pad(t)):
            for k, raw in TG.nbt(t).items():
                if not mt[k[0], k[2]]:
                    be[k] = raw
        for (x, y, z), n in B.be_land.items():
            if x // T == tx and z // T == tz and mt[x - tx * T, z - tz * T] and not (gt[x - tx * T, z - tz * T] and Y0 <= y < Y1):
                be[(x - tx * T, y, z - tz * T)] = n
        for (x, y, z), n in W.be.items():
            if x // T == tx and z // T == tz and gt[x - tx * T, z - tz * T] and Y0 <= y < Y1:
                be[(x - tx * T, y, z - tz * T)] = n
        for (x, y, z), n in B.be_land.items():
            if x // T == tx and z // T == tz and gt[x - tx * T, z - tz * T] and Y0 <= y < Y1 and (x, y, z) not in W.be:
                be[(x - tx * T, y, z - tz * T)] = n
        for k in list(be):
            s = pal[vol[k]]
            if not any(q in s for q in ("sign", "banner", "barrel", "chest", "bell", "campfire", "bed", "beehive", "lectern", "decorated_pot",
                                        "skull", "head", "vr_w_", "portaal", "kluis", "brewing", "furnace", "smoker")):
                del be[k]
        if cur is not None and np.array_equal(vol, cur.astype(np.int64)) and set(be) == set(TG.nbt(t)):
            continue
        if droog:
            geschreven.append(t)
            continue
        xs, ys, zs = np.nonzero(vol)
        ids = vol[xs, ys, zs]
        gebruikt, inv = np.unique(ids, return_inverse=True)
        palette = [VB.splits(pal[i]) for i in gebruikt]
        nbtsnel.schrijf(tegel_pad(t), (T, HOOG, T), palette, xs.astype(np.int32), ys.astype(np.int32), zs.astype(np.int32),
                        inv.astype(np.int32), be or None)
        TG.cache.pop(t, None)
        geschreven.append(t)
    log("tiles written", len(geschreven))
    return geschreven


VOOR = os.path.join(VR, "_cache", "land3_voor")


def snapshot():
    """the current tiles of the window before this run writes (herstel puts every non-ring-III column back from here)."""
    import shutil
    if os.path.isdir(VOOR):
        shutil.rmtree(VOOR)
    os.makedirs(VOOR)
    for t in alle_tegels():
        p = tegel_pad(t)
        if os.path.exists(p):
            shutil.copy2(p, tegel_pad(t, VOOR))


def herstel(tegels, bron=None):
    """after the shared passes (verbind fixes the land's iron-bar collars in walls 2 and 3, tint11): every column of these tiles that
    is not land3's back exactly as it was before this run (snapshot: the land's and the other rings' work; the diff shows only ring III)."""
    import verbind as VB
    import nbtsnel
    M = eigen_masker()
    TG0 = VB._Tegels(bron or VOOR)
    TG = VB._Tegels(TEGELS)
    n = 0
    for t in tegels:
        cur, base = TG.dicht(t), TG0.dicht(t)
        if cur is None or base is None:
            continue
        i0, k0 = t[0] * T - X0, t[1] * T - Z0
        niet = ~M[i0:i0 + T, k0:k0 + T]
        la = np.array(TG.pal, dtype=object)
        lb = np.array(TG0.pal, dtype=object)
        anders = (la[cur] != lb[base]).any(axis=1) & niet
        if not anders.any():
            continue
        pal = list(TG.pal)
        idx = {s: i for i, s in enumerate(pal)}
        lut0 = np.array([idx.setdefault(s, len(idx)) for s in TG0.pal], np.int64)
        pal = [None] * len(idx)
        for s, i in idx.items():
            pal[i] = s
        vol = cur.astype(np.int64)
        m3 = np.broadcast_to(anders[:, None, :], vol.shape)
        vol[m3] = lut0[base.astype(np.int64)][m3]
        be = {k: v for k, v in TG.nbt(t).items() if not anders[k[0], k[2]]}
        for k, v in TG0.nbt(t).items():
            if anders[k[0], k[2]]:
                be[k] = v
        xs, ys, zs = np.nonzero(vol)
        ids = vol[xs, ys, zs]
        gebruikt, inv = np.unique(ids, return_inverse=True)
        palette = [VB.splits(pal[i]) for i in gebruikt]
        nbtsnel.schrijf(tegel_pad(t), (T, HOOG, T), palette, xs.astype(np.int32), ys.astype(np.int32), zs.astype(np.int32),
                        inv.astype(np.int32), be or None)
        n += int(anders.sum())
    log("herstel: columns outside ring III put back", n)
