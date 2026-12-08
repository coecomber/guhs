"""Zone 11 slice land4 (ring IV De Hongertrappen + ring 5: the Burcht and De Lege Schaal): tile IO, the column mask, the solid
interior and small drawing helpers.

The land (126-z11-land) stored the ground, the walls and the Burcht as a HOLLOW SKIN. So:
- the build always starts from the tiles at BASIS (git show; the land + its tint pass), never from what a previous run wrote (rerunnable);
- before drawing, the empty inside of every solid of our columns is filled again with the land's own blocks (maak11's volume before its
  hollowing, `vast()`), so carving rooms, stairs and holes shows real walls; at the end it is hollowed again (only our columns);
- only the columns of `masker()` are written back into the CURRENT tiles (other slices' columns in shared tiles stay).
World coordinates; y = the cell the feet stand in unless said otherwise.
"""
import math
import os
import subprocess
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
ROOT = os.path.abspath(os.path.join(VR, "..", ".."))
for p in (HIER, VR, os.path.join(VR, "zone10"), os.path.join(VR, "zone8", "kit"), os.path.join(VR, "wereld"), os.path.join(VR, "audit")):
    if p not in sys.path:
        sys.path.insert(0, p)
import vorm11 as V  # noqa: E402
import lay11 as L  # noqa: E402
import plan11 as PL  # noqa: E402
import adapter as A  # noqa: E402
import tegellezer as TL  # noqa: E402

BASIS = "edcecae82"          # 126-z11 with contract + kleur + land (+ the tint11 fix): the land's tiles
TEGELREL = "src/main/resources/data/guhs/structure/vadsrijk/tegels"
TEGELS = os.path.join(ROOT, *TEGELREL.split("/"))
CACHE = os.path.join(VR, "_cache", "land4_basis")
T, HOOG = 64, 320
TX0, TX1, TZ0, TZ1 = 94, 104, -62, -52
X0, Z0 = TX0 * T, TZ0 * T
X1, Z1 = (TX1 + 1) * T, (TZ1 + 1) * T
Y0, Y1 = 64, 316
C = V.C
# the return portal of Kamp Laatste Tree (terugportalen.py; a live patch uses the same blocks): never written
PORTAAL = (6224, 140, -3771, 6234, 152, -3759)
DECOR = "guhs:vr_zone11_decor[facing=%s,ring=%d,soort=%s]"
LICHT = "light[level=%d,waterlogged=false]"


def log(*a):
    print("land4:", *a, flush=True)


# ================================================================================================ frames
class Frame:
    """A local frame at (cx, cz) heading th (degrees, 0 = east, 90 = north): a forward, b to the left."""

    def __init__(self, cx, cz, th):
        self.cx, self.cz, self.th = float(cx), float(cz), float(th)
        self.c, self.s = math.cos(math.radians(th)), math.sin(math.radians(th))

    def w(self, a, b):
        return self.cx + a * self.c - b * self.s, self.cz - (a * self.s + b * self.c)

    def l(self, x, z):
        dx, dn = np.asarray(x, float) - self.cx, self.cz - np.asarray(z, float)
        return dx * self.c + dn * self.s, -dx * self.s + dn * self.c

    def cellen(self, a0, a1, b0, b1):
        """world columns (x, z, a, b) whose middle lies in a0 <= a < a1, b0 <= b < b1."""
        pts = [self.w(a, b) for a in (a0, a1) for b in (b0, b1)]
        xs, zs = [p[0] for p in pts], [p[1] for p in pts]
        for x in range(int(math.floor(min(xs))) - 1, int(math.ceil(max(xs))) + 2):
            for z in range(int(math.floor(min(zs))) - 1, int(math.ceil(max(zs))) + 2):
                a, b = self.l(x + .5, z + .5)
                if a0 <= a < a1 and b0 <= b < b1:
                    yield x, z, float(a), float(b)

    def kant(self, richting="a"):
        """the cardinal direction closest to +a ('a') or +b ('b') (for stairs and facing)."""
        if richting == "a":
            vx, vz = self.c, -self.s
        elif richting == "-a":
            vx, vz = -self.c, self.s
        elif richting == "b":
            vx, vz = -self.s, -self.c
        else:
            vx, vz = self.s, self.c
        return kardinaal(vx, vz)


def kardinaal(vx, vz):
    if abs(vx) >= abs(vz):
        return "east" if vx > 0 else "west"
    return "south" if vz > 0 else "north"


def radiaal(th):
    """a frame at the Schaal's centre heading th (a = radius)."""
    return Frame(C[0], C[1], th)


def tegen(f):
    return {"north": "south", "south": "north", "east": "west", "west": "east"}[f]


def trap(n, f, half="bottom"):
    n = n if n.endswith(("_stairs", "_trap")) else n + "_stairs"
    return "%s[facing=%s,half=%s,shape=straight,waterlogged=false]" % (n, f, half)


def plaat(n, t="bottom"):
    n = n if n.endswith(("_slab", "_plaat")) else n + "_slab"
    return "%s[type=%s,waterlogged=false]" % (n, t)


def decor(soort, ring, f="south"):
    return DECOR % (f, ring, soort)


# ================================================================================================ the columns of this slice
def plan():
    return PL.laad()


def masker(p=None):
    """bool [nx, nz] over the window: land IV and the Burcht + Schaal (the plan's own zone-11 columns, ring 4 and 5), plus the gate
    house of De Lange-Vingerpoort (wall 3 within its gate towers, also its outer half; the brief gives it to land4)."""
    p = p if p is not None else plan()
    px0, pz0 = int(p["x0"]), int(p["z0"])
    i0, j0 = X0 - px0, Z0 - pz0
    mine = p["mine"][i0:i0 + (X1 - X0), j0:j0 + (Z1 - Z0)]
    ring = p["ring"][i0:i0 + (X1 - X0), j0:j0 + (Z1 - Z0)]
    m = mine & ((ring == 4) | (ring == 5))
    X, Z = np.meshgrid(np.arange(X0, X1) + .5, np.arange(Z0, Z1) + .5, indexing="ij")
    (gx, gz), th = V.poort(3)
    a, b = PL.lokaal(X, Z, gx, gz, th)
    m |= mine & (a >= -14) & (a <= 13) & (np.abs(b) <= 24)
    return m


def eigen_kolom(M, x, z):
    i, k = int(math.floor(x)) - X0, int(math.floor(z)) - Z0
    return 0 <= i < M.shape[0] and 0 <= k < M.shape[1] and bool(M[i, k])


# ================================================================================================ tiles
def tegel_pad(t, map_=TEGELS):
    return os.path.join(map_, f"t_{t[0]}_{t[1]}.nbt")


def alle_tegels():
    return [(tx, tz) for tx in range(TX0, TX1 + 1) for tz in range(TZ0, TZ1 + 1)]


def basis_tegels():
    """the land's tiles (git show BASIS) into CACHE."""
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


def vast(W, M):
    """Fill the empty inside of the land's solids in our columns with the land's own blocks (maak11 before its hollowing)."""
    import maak11 as MK
    B = MK.Maak()
    n = 0
    for t in alle_tegels():
        i0, k0 = t[0] * T - X0, t[1] * T - Z0
        mt = M[i0:i0 + T, k0:k0 + T]
        if not mt.any():
            continue
        r = B.tegel(*t)
        if r is None:
            continue
        vol = B.kleur(r[0])[MK.HALO:MK.HALO + T, Y0:Y1, MK.HALO:MK.HALO + T]
        lut = np.array([W.id(s) if not s.startswith("guhs:__") else 0 for s in MK.P.lijst], np.uint16)
        nieuw = lut[vol]
        water = W.id(MK.P.lijst[MK.WATER])
        cur = W.v[i0:i0 + T, :, k0:k0 + T]
        m = (cur == 0) & (nieuw != 0) & (nieuw != water) & mt[:, None, :]
        cur[m] = nieuw[m]
        n += int(m.sum())
    log(f"vast: {n} cells of the land's solid inside filled again")
    return n


def opaak_lut(W):
    return np.array([i > 0 and A.vol_blok(s) for i, s in enumerate(W.pal)], bool)


def uithollen(W, M):
    """Remove blocks fully enclosed by opaque cubes inside our columns (the window border stays)."""
    op = opaak_lut(W)
    occ = op[W.v]
    inn = occ.copy()
    inn[0, :, :] = inn[-1, :, :] = False
    inn[:, 0, :] = inn[:, -1, :] = False
    inn[:, :, 0] = inn[:, :, -1] = False
    inn[1:-1, 1:-1, 1:-1] &= occ[:-2, 1:-1, 1:-1] & occ[2:, 1:-1, 1:-1] & occ[1:-1, :-2, 1:-1] & \
        occ[1:-1, 2:, 1:-1] & occ[1:-1, 1:-1, :-2] & occ[1:-1, 1:-1, 2:]
    inn &= M[:, None, :]
    W.v[inn] = 0
    return int(inn.sum())


def schrijf(W, M, be_land, tegels, map_=TEGELS):
    """Write the window into the CURRENT tiles: only the columns of M (y Y0..Y1); the rest of each tile stays."""
    import verbind as VB
    import nbtsnel
    import blokken as BL
    TG = VB._Tegels(map_)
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
        be = {}
        if cur is not None and os.path.exists(TG.pad(t)):
            for k, raw in TG.nbt(t).items():
                if not (mt[k[0], k[2]] and Y0 <= k[1] < Y1):
                    be[k] = raw
        for (x, y, z), n in list(be_land.items()) + list(W.be.items()):
            if x // T == tx and z // T == tz and mt[x - tx * T, z - tz * T] and Y0 <= y < Y1:
                be[(x - tx * T, y, z - tz * T)] = n
        for k in list(be):
            s = pal[vol[k]]
            if not any(q in s for q in ("sign", "banner", "barrel", "chest", "bell", "campfire", "bed", "beehive", "lectern", "decorated_pot",
                                        "skull", "head", "vr_w_", "portaal", "kluis", "brewing", "furnace", "smoker")):
                del be[k]
        if cur is not None and np.array_equal(vol, cur.astype(np.int64)) and set(be) == set(TG.nbt(t)):
            continue
        xs, ys, zs = np.nonzero(vol)
        ids = vol[xs, ys, zs]
        gebruikt, inv = np.unique(ids, return_inverse=True)
        palette = [VB.splits(pal[i]) for i in gebruikt]
        nbtsnel.schrijf(tegel_pad(t, map_), (T, HOOG, T), palette, xs.astype(np.int32), ys.astype(np.int32), zs.astype(np.int32),
                        inv.astype(np.int32), be or None)
        TG.cache.pop(t, None)
        geschreven.append(t)
    return geschreven


# ================================================================================================ reading the window
LUCHTIG = ("air", "light[", "short_grass", "tall_grass", "fern", "carpet", "rail", "torch", "button", "pressure_plate", "sign", "flower",
           "poppy", "dandelion", "tulip", "bloem", "decor", "snow[", "petals")


def pas(s):
    n = s.split(":")[-1]
    return n.startswith(LUCHTIG) or any(n.startswith(q) for q in ("vr_zone11_bloem", "vr_zone11_decor", "vr_zone11_gewas"))


def vloer(W, x, z, y0, y1):
    """stand height at (x, z): the highest floor between y0 and y1 with 2 passable cells above (a bottom slab counts half)."""
    for y in range(int(y1), int(y0) - 1, -1):
        s = W.get(x, y, z)
        if pas(s):
            continue
        if pas(W.get(x, y + 1, z)) and pas(W.get(x, y + 2, z)):
            if ("_slab" in s or "_plaat" in s) and "type=bottom" in s:
                return y + .5
            if ("_stairs" in s or "_trap" in s or "dak[" in s) and "half=bottom" in s:
                return y + .5
            return y + 1
        return None
    return None


def stand(W, x, z, y0, y1):
    v = vloer(W, x, z, y0, y1)
    return None if v is None else int(math.floor(v))


def gevuld(W, x, y, z):
    return not pas(W.get(x, y, z))


def mix(*delen, seed=1):
    return A.Mix(*delen, seed=seed)


# ================================================================================================ drawing helpers
RICHT = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}


def helix(W, cx, cz, y0, y1, hoek0, mat, pl, r0=2.4, r1=5.5, per=6.0, vrij=3):
    """A round flight of half steps round a solid core (the shaft must be solid already: only the tunnel is carved), from floor y0
    (at angle hoek0, degrees, atan2(dz, dx)) up to floor y1, `per` blocks a turn. Returns the angle where it ends (at y1)."""
    import binnen as N
    rest = y1 - y0
    hoek, y = float(hoek0), float(y0)
    while rest > 1e-6:
        d = min(per, rest)
        span = 360.0 * d / per
        N.ring_trap(W, cx, cz, r0, r1, y, y + d, hoek, hoek + span, mat, pl, vrij=vrij)
        hoek += span
        y += d
        rest -= d
    return hoek % 360


def gang(W, x0, z0, x1, z1, y, hoog=3, vloer=None, breed=1, keep_vloer=False):
    """An axis-aligned straight passage (carved) from (x0, z0) to (x1, z1) (same x or same z) at feet level y."""
    if x0 != x1 and z0 != z1:
        raise ValueError("gang: alleen recht")
    h = (breed - 1) // 2
    if x0 == x1:
        W.vul(x0 - h, y, min(z0, z1), x0 - h + breed - 1, y + hoog - 1, max(z0, z1), None)
        if vloer:
            W.vul(x0 - h, y - 1, min(z0, z1), x0 - h + breed - 1, y - 1, max(z0, z1), vloer, keep=keep_vloer)
    else:
        W.vul(min(x0, x1), y, z0 - h, max(x0, x1), y + hoog - 1, z0 - h + breed - 1, None)
        if vloer:
            W.vul(min(x0, x1), y - 1, z0 - h, max(x0, x1), y - 1, z0 - h + breed - 1, vloer, keep=keep_vloer)


def lantaarnpaal(W, x, y, z, ring, f="south", mat="deepslate_brick_wall", kop="polished_deepslate"):
    """A post (3 high + a cap) with a lantern that is dark until the ring is freed (decor lampje on the side f of the cap)."""
    W.vul(x, y, z, x, y + 2, z, mat)
    W.zet(x, y + 3, z, kop)
    dx, dz = RICHT[f]
    W.zet(x + dx, y + 3, z + dz, decor("lampje", ring, f))


def bord(W, x, y, z, regels, muur=None, rot=0, hout="dark_oak"):
    W.bord(x, y, z, regels, hout=hout, muur=muur, rot=rot)


def vul_onder(W, x, z, y, mat, diep=12):
    """support: from y down to the first solid cell (so nothing floats)."""
    for q in range(0, diep):
        if not pas(W.get(x, y - q, z)):
            break
        W.zet(x, y - q, z, mat)


def opp(W, x, z, y0, y1):
    """(stand y as int, floor block name) or (None, None)."""
    v = vloer(W, x, z, y0, y1)
    if v is None:
        return None, None
    s = int(math.floor(v))
    return s, W.get(x, s - 1 if v % 1 == 0 else s, z)


# ================================================================================================ only our columns, also after the shared passes
VOOR = os.path.join(VR, "_cache", "land4_voor")


def snapshot(map_=TEGELS):
    """copy the window's tiles as they are now (before this run writes), so the shared passes (verbind, vrijpad, tint11) can be undone
    in every column that is not ours (they work per tile and would also touch other rings' columns)."""
    import shutil
    os.makedirs(VOOR, exist_ok=True)
    for t in alle_tegels():
        p = tegel_pad(t, map_)
        q = tegel_pad(t, VOOR)
        if os.path.exists(p):
            shutil.copyfile(p, q)
        elif os.path.exists(q):
            os.remove(q)


def herstel_buiten(M, map_=TEGELS):
    """every column outside M back as it was in the snapshot (blocks and block entities). Returns the number of columns put back."""
    import verbind as VB
    TA = VB._Tegels(VOOR)
    TB = VB._Tegels(map_)
    n = 0
    for t in alle_tegels():
        pa, pb = tegel_pad(t, VOOR), tegel_pad(t, map_)
        if not (os.path.exists(pa) and os.path.exists(pb)):
            continue
        va, vb = TA.dicht(t), TB.dicht(t)
        lut = np.array([TB.id(s) for s in TA.pal], np.uint16)
        i0, k0 = t[0] * T - X0, t[1] * T - Z0
        buiten = ~M[i0:i0 + T, k0:k0 + T]
        a2 = lut[va]
        d = (a2 != vb).any(1) & buiten
        if not d.any():
            continue
        m = np.broadcast_to(d[:, None, :], vb.shape)
        vb = vb.copy()
        vb[m] = a2[m]
        extra = {k: r for k, r in TB.nbt(t).items() if not d[k[0], k[2]] and vb[k]}
        extra.update({k: r for k, r in TA.nbt(t).items() if d[k[0], k[2]] and vb[k]})
        TB.schrijf(t, vb, extra=extra or None)
        TB.cache.pop(t, None)
        n += int(d.sum())
    return n
