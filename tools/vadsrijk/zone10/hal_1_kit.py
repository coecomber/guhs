"""Zone 10 hall slice 1 (Onderdak, the poortmond, the foot, gallery 1-2): tile IO, the area mask and small drawing helpers.

The land (125-z10-land, ae8d73721) wrote the halls as 1-block rock SHELLS: behind every rock face is empty space. So:
- the build always starts from the land's own tiles at LAND_COMMIT (git show), never from what a previous run wrote (idempotent);
- only the columns of MASKER (this slice's area: the foot, the gate mouth, hall 1, gallery 1-2 up to hall 2) are written back into the
  CURRENT tiles, so other slices' work in shared tiles stays (the integrator can rerun this after a merge);
- everything that is carved or opened gets a rock skin where it would look into the hollow mountain (huid()).
Coordinates are world blocks; y = the cell the feet stand in, unless said otherwise.
"""
import math
import os
import subprocess
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
ROOT = os.path.abspath(os.path.join(VR, "..", ".."))
for p in (HIER, VR, os.path.join(VR, "zone8", "kit"), os.path.join(VR, "wereld"), os.path.join(VR, "audit")):
    if p not in sys.path:
        sys.path.insert(0, p)
import vorm10 as V  # noqa: E402
import adapter as A  # noqa: E402
import tegellezer as TL  # noqa: E402
from ruis10 import hash3  # noqa: E402

LAND_COMMIT = "ae8d73721"
TEGELREL = "src/main/resources/data/guhs/structure/vadsrijk/tegels"
TEGELS = os.path.join(ROOT, *TEGELREL.split("/"))
CACHE = os.path.join(VR, "_cache", "hal1_land")
T, HOOG = 64, 320
# the window: tiles tx 79..83, tz -40..-35 (everything of this slice lies inside), y 56..205
TX0, TX1, TZ0, TZ1 = 79, 83, -40, -35
X0, Z0 = TX0 * T, TZ0 * T
X1, Z1 = (TX1 + 1) * T, (TZ1 + 1) * T
Y0, Y1 = 56, 206

FH = V.FR["onderdak"]                                       # hall frame: a along the hall (SW -> NNE), b to the west side
FG = V.Frame(V.INGANG["x"], V.INGANG["z"], V.INGANG["kop"])  # gate frame: a into the mountain (face at a ~ 5), b like the hall
GAL = V.GAL[0]                                              # gallery 1-2 (A = hall-1 rim, B = hall-2 rim)


def hw(a, b):
    return FH.w(a, b)


def gw(a, b):
    return FG.w(a, b)


def hl(x, z):
    return FH.l(x, z)


def gl(x, z):
    return FG.l(x, z)


# ------------------------------------------------------------------ the area of this slice (columns)
def masker():
    """bool [nx, nz] over the window: the columns this slice owns and writes."""
    xs = np.arange(X0, X1) + .5
    zs = np.arange(Z0, Z1) + .5
    X, Z = np.meshgrid(xs, zs, indexing="ij")
    h = V.H["onderdak"]
    a, b = FH.l(X, Z)
    r = V.rho(h, a, b, .05, 1)
    m = r <= 1.16                                           # hall 1 and ~10 blocks of its walls (rooms cut into the terraces)
    ga, gb = FG.l(X, Z)
    m |= (ga > -66) & (ga < 52) & (np.abs(gb) <= 48)          # the gate mouth, the passage and the square in front of it
    m |= (X >= 5092) & (X < 5160) & (Z >= -2252) & (Z < -2214)  # the bee spot against the foot and the road end
    d, tt = V.lijnstuk(X, Z, GAL["A"], GAL["B"], 26)
    h2 = V.H["glimgrot"]
    a2, b2 = V.FR["glimgrot"].l(X, Z)
    r2 = V.rho(h2, a2, b2, .07, 2)
    m |= (d <= GAL["w"] / 2 + 7) & (r2 > 1.0) & (r <= 2.2)     # gallery 1-2 up to the rim of De Glimgrot (hall 2 is not ours)
    return m


# ------------------------------------------------------------------ tiles
def tegel_pad(t, map_=TEGELS):
    return os.path.join(map_, f"t_{t[0]}_{t[1]}.nbt")


def land_tegels(tegels):
    """the land's tiles (git show LAND_COMMIT) into CACHE; returns the folder."""
    os.makedirs(CACHE, exist_ok=True)
    for t in tegels:
        p = tegel_pad(t, CACHE)
        if os.path.exists(p):
            continue
        rel = f"{TEGELREL}/t_{t[0]}_{t[1]}.nbt"
        r = subprocess.run(["git", "show", f"{LAND_COMMIT}:{rel}"], cwd=ROOT, capture_output=True)
        if r.returncode == 0:
            with open(p, "wb") as f:
                f.write(r.stdout)
    return CACHE


def alle_tegels():
    return [(tx, tz) for tx in range(TX0, TX1 + 1) for tz in range(TZ0, TZ1 + 1)]


def laad_venster(map_):
    """A Venster over the window filled with the tiles of map_ (+ their block-entity nbt per world cell)."""
    W = A.Venster(X0, Z0, X1, Z1, Y0, Y1)
    nbt = {}
    import verbind as VB
    TG = VB._Tegels(map_)
    for t in alle_tegels():
        p = tegel_pad(t, map_)
        if not os.path.exists(p):
            continue
        pal, (xs, ys, zs, st) = TL.lees(p)
        lut = np.array([W.id(s) for s in pal], np.uint16)
        ok = (ys >= Y0) & (ys < Y1)
        W.v[xs[ok] + t[0] * T - X0, ys[ok] - Y0, zs[ok] + t[1] * T - Z0] = lut[st[ok]]
        for k, raw in TG.nbt(t).items():
            nbt[(k[0] + t[0] * T, k[1], k[2] + t[1] * T)] = raw
    return W, nbt


def schrijf(W, M, be_land, be_nieuw, tegels, log=print):
    """Write the window into the CURRENT tiles: only the columns of M (and only y Y0..Y1); the rest of each tile stays."""
    import verbind as VB
    sys.path.insert(0, os.path.join(VR, "wereld"))
    import nbtsnel
    import blokken as BL
    TG = VB._Tegels(TEGELS)
    onb = BL.controleer(type("P", (), {"lijst": [s for s in W.pal]})())
    if onb:
        log("ONBEKENDE BLOKKEN:", onb)
    geschreven = []
    for t in tegels:
        tx, tz = t
        i0, k0 = tx * T - X0, tz * T - Z0
        mt = M[i0:i0 + T, k0:k0 + T]
        if not mt.any():
            continue
        cur = TG.dicht(t)
        pal = list(TG.pal)
        idx = {s: i for i, s in enumerate(pal)}

        def pid(s):
            i = idx.get(s)
            if i is None:
                i = idx[s] = len(pal)
                pal.append(s)
            return i
        lut = np.array([pid(s) for s in W.pal], np.int64)
        vol = cur.astype(np.int64) if cur is not None else np.zeros((T, HOOG, T), np.int64)
        sub = lut[W.v[i0:i0 + T, :, k0:k0 + T]]
        m3 = np.broadcast_to(mt[:, None, :], sub.shape)
        reg = vol[:, Y0:Y1, :]
        reg[m3] = sub[m3]
        # block entities: the current ones outside our columns, the land's/ours inside
        be = {}
        if cur is not None and os.path.exists(TG.pad(t)):
            for k, raw in TG.nbt(t).items():
                if not (mt[k[0], k[2]] and Y0 <= k[1] < Y1):
                    be[k] = raw
        for (x, y, z), n in list(be_land.items()) + list(be_nieuw.items()):
            if x // T == tx and z // T == tz and mt[x - tx * T, z - tz * T] and Y0 <= y < Y1:
                be[(x - tx * T, y, z - tz * T)] = n
        for k in list(be):
            s = pal[vol[k]]
            if not any(q in s for q in ("sign", "banner", "barrel", "chest", "bell", "campfire", "bed", "beehive", "lectern", "decorated_pot",
                                        "skull", "head", "vr_w_", "portaal", "kluis", "brewing", "furnace", "smoker")):
                del be[k]
        if cur is not None and np.array_equal(vol, cur.astype(np.int64)) and set(be) == set(TG.nbt(t)):
            continue                                    # nothing changed in this tile: leave the file as it is
        xs, ys, zs = np.nonzero(vol)
        ids = vol[xs, ys, zs]
        gebruikt, inv = np.unique(ids, return_inverse=True)
        palette = [VB.splits(pal[i]) for i in gebruikt]
        nbtsnel.schrijf(tegel_pad(t), (T, HOOG, T), palette, xs.astype(np.int32), ys.astype(np.int32), zs.astype(np.int32),
                        inv.astype(np.int32), be or None)
        TG.cache.pop(t, None)
        geschreven.append(t)
    return geschreven


# ------------------------------------------------------------------ the hollow mountain: open air vs. the empty inside of the rock
def land_massa(W, log=print):
    """bool over the window: where the LAND is solid before its hollowing (maak10.Bouwer on the land's own tiles; columns the land did
    not rebuild: below their first-air height). Air in the tiles there = the empty inside of the rock (or of the ground)."""
    import maak10 as MK
    import verbind as VB
    B = MK.Bouwer()
    B.TG = VB._Tegels(CACHE)
    vast = np.zeros(W.s, bool)
    lucht_ids = {MK.AIR}
    for t in alle_tegels():
        vol = B.tegel(*t)
        i0, k0 = t[0] * T - X0, t[1] * T - Z0
        g0 = B.kol("grond", *t)[MK.HALO:-MK.HALO, MK.HALO:-MK.HALO].astype(int)
        Y = np.arange(Y0, Y1)[None, :, None]
        onder = Y < (g0[:, None, :] - 1)
        if vol is None:
            vast[i0:i0 + T, :, k0:k0 + T] = onder
            continue
        v = vol[MK.HALO:MK.HALO + T, Y0:Y1, MK.HALO:MK.HALO + T]
        soort = B.ctx["soort"][MK.HALO:-MK.HALO, MK.HALO:-MK.HALO]
        m = (v != MK.AIR) & (v != MK.WATER) & (v != MK.LAVA)
        m |= onder & (soort == 0)[:, None, :]
        vast[i0:i0 + T, :, k0:k0 + T] = m
    log("land mass (pre-hollow) cells", int(vast.sum()))
    return vast


def open_lucht(W, zaden):
    """bool mask of the air connected (6-way) to the seed cells: the halls, galleries and the sky. Air not in it = inside the rock."""
    from scipy import ndimage
    kl = passeer_lut(W)
    lucht = kl[W.v]
    lab, n = ndimage.label(lucht)
    ids = set()
    for (x, y, z) in zaden:
        i, j, k = x - W.o[0], y - W.o[1], z - W.o[2]
        if lab[i, j, k]:
            ids.add(int(lab[i, j, k]))
    # everything that touches the top of the window is sky too
    ids |= set(np.unique(lab[:, -1, :]).tolist()) - {0}
    return np.isin(lab, list(ids))


def passeer_lut(W):
    """cells a player/light passes (air, plants, ...): from keuring.klasse == PASS."""
    import keuring as KE
    return np.array([KE.klasse(s) == KE.PASS for s in W.pal], bool)


def opaak_lut(W):
    return np.array([i > 0 and A.vol_blok(s) for i, s in enumerate(W.pal)], bool)


ROTS = [("stone", 5), ("andesite", 2), ("cobblestone", 1), ("granite", 1), ("tuff", 1)]


def rots_mix():
    return A.Mix(*ROTS, seed=31)


def huid(W, hol, gewijzigd, log=print):
    """Every non-opaque cell this build made (gewijzigd) that looks into the hollow inside of the rock (hol) gets that neighbour
    filled with rock: the 1-block skin stays closed (the land's rule)."""
    op = opaak_lut(W)
    zicht = gewijzigd & ~op[W.v]
    nb = np.zeros_like(zicht)
    nb[1:] |= zicht[:-1]
    nb[:-1] |= zicht[1:]
    nb[:, 1:] |= zicht[:, :-1]
    nb[:, :-1] |= zicht[:, 1:]
    nb[:, :, 1:] |= zicht[:, :, :-1]
    nb[:, :, :-1] |= zicht[:, :, 1:]
    vul = nb & hol & (W.v == 0) & ~gewijzigd          # (a cell this build carved on purpose is not hollow rock)
    xs, ys, zs = np.nonzero(vul)
    if len(xs):
        ids = rots_mix().ids(W, xs + W.o[0], ys + W.o[1], zs + W.o[2])
        W.v[xs, ys, zs] = ids
    log(f"huid: {len(xs)} rock cells closed behind carved/opened cells")
    return len(xs)


def uithollen(W, M3):
    """Remove blocks fully enclosed by opaque cubes inside the mask (the window border stays)."""
    op = opaak_lut(W)
    occ = op[W.v]
    inn = occ.copy()
    inn[0, :, :] = inn[-1, :, :] = False
    inn[:, 0, :] = inn[:, -1, :] = False
    inn[:, :, 0] = inn[:, :, -1] = False
    inn[1:-1, 1:-1, 1:-1] &= occ[:-2, 1:-1, 1:-1] & occ[2:, 1:-1, 1:-1] & occ[1:-1, :-2, 1:-1] & \
        occ[1:-1, 2:, 1:-1] & occ[1:-1, 1:-1, :-2] & occ[1:-1, 1:-1, 2:]
    inn &= M3
    W.v[inn] = 0
    return int(inn.sum())


# ------------------------------------------------------------------ light (block light, flood fill like the game)
LICHT = {"lantern": 15, "soul_lantern": 10, "campfire": 15, "shroomlight": 15, "glowstone": 15, "sea_lantern": 15, "froglight": 15,
         "torch": 14, "end_rod": 14, "candle": 3, "jack_o_lantern": 15, "redstone_lamp": 0, "light[": -1, "beacon": 15, "lava": 15,
         "fire": 15, "sierlantaarn[aan=true": 15, "lampion": 15, "glow_lichen": 7, "vw_raamlicht": 12}


def emissie_lut(W):
    e = np.zeros(len(W.pal), np.int16)
    for i, s in enumerate(W.pal):
        n = s.split(":")[-1]
        for k, v in LICHT.items():
            if k in n:
                if v < 0:
                    e[i] = int(s.split("level=")[1].split(",")[0].rstrip("]")) if "level=" in s else 15
                elif k == "candle":
                    c = int(s.split("candles=")[1][0]) if "candles=" in s else 1
                    e[i] = 3 * c if "lit=true" in s else 0
                elif k == "campfire":
                    e[i] = 15 if "lit=true" in s else 0
                else:
                    e[i] = v
                break
    return e


def lichtveld(W, y0, y1, lucht=False):
    """block light 0..15 in the window rows y0..y1 (world): 15 flood steps through every non-opaque cell. lucht = also day light:
    every cell above the highest block of its column (and below the window top, which lies above the mountain there) is 15."""
    j0, j1 = max(0, y0 - W.o[1] - 15), min(W.s[1], y1 - W.o[1] + 15)
    v = W.v[:, j0:j1, :]
    em = emissie_lut(W)[v].astype(np.int16)
    tr = ~opaak_lut(W)[v]
    if lucht:
        vast = W.v != 0
        top = np.where(vast.any(1), W.s[1] - 1 - np.argmax(vast[:, ::-1, :], axis=1), -1)
        open_kol = top < W.s[1] - 2
        jj = np.arange(j0, j1)[None, :, None]
        em = np.where(open_kol[:, None, :] & (jj > top[:, None, :]), 15, em).astype(np.int16)
    L = em.copy()
    for _ in range(15):
        n = np.zeros_like(L)
        n[1:] = np.maximum(n[1:], L[:-1])
        n[:-1] = np.maximum(n[:-1], L[1:])
        n[:, 1:] = np.maximum(n[:, 1:], L[:, :-1])
        n[:, :-1] = np.maximum(n[:, :-1], L[:, 1:])
        n[:, :, 1:] = np.maximum(n[:, :, 1:], L[:, :, :-1])
        n[:, :, :-1] = np.maximum(n[:, :, :-1], L[:, :, 1:])
        L = np.maximum(L, np.where(tr, n - 1, 0))
    return L, j0


# ------------------------------------------------------------------ small helpers
def h01(x, y, z, seed):
    return float(hash3(np.floor(x), np.floor(y), np.floor(z), seed))


def kies(lijst, r):
    w = np.cumsum([q[1] for q in lijst], dtype=float)
    return lijst[int(np.searchsorted(w / w[-1], r, side="right").clip(0, len(lijst) - 1))][0]


def lijn4(p0, p1):
    """4-connected cells from p0 to p1 (x, z ints), both included."""
    x, z = int(math.floor(p0[0])), int(math.floor(p0[1]))
    x1, z1 = int(math.floor(p1[0])), int(math.floor(p1[1]))
    uit = [(x, z)]
    dx, dz = x1 - x, z1 - z
    n = abs(dx) + abs(dz)
    sx, sz = (1 if dx > 0 else -1), (1 if dz > 0 else -1)
    ex, ez = 0, 0
    for _ in range(n):
        # step along the axis that keeps the cell closest to the line
        if abs(dx) and (not abs(dz) or abs((ex + 1) * abs(dz) - ez * abs(dx)) <= abs(ex * abs(dz) - (ez + 1) * abs(dx))):
            x += sx
            ex += 1
        else:
            z += sz
            ez += 1
        uit.append((x, z))
    return uit


def polylijn4(punten):
    uit = []
    for p, q in zip(punten[:-1], punten[1:]):
        seg = lijn4(p, q)
        if uit and seg[0] == uit[-1]:
            seg = seg[1:]
        uit += seg
    return uit
