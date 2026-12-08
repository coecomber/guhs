"""Zone 11 land1 (ring I, De Bezette Dorpen): the build window on top of the land's tiles, and the writer back into the tiles.

Same idea as zone 10's hal_6_kit, made for open land:
  1. laad(): the tiles of a site as a zone-8 kit Venster (world coordinates, y Y0..Y1), read from the land's commit BASIS (git show), so a
     rerun always starts from the same ground (rerunnable, idempotent);
  2. vul_leegte(): the tiles are a hollow skin: every air cell that is not connected to the open sky becomes the marker MARK (the inside
     of the ground and of the walls), so a cellar dug into the ground shows earth, never a hole into the void;
  3. the builders draw with the kit methods (zet, vul, cil, ...);
  4. schrijf(): only the cells of the site's REGION (a column mask: ring I columns of the plan inside the site's footprint) change: what we
     drew (enclosed full blocks go back to air: the tiles stay a skin), marker cells that became visible get earth/stone (or the wall's
     stone above the ground), the rest of the region keeps the BASIS tile, every cell outside the region keeps the CURRENT tile byte for
     byte (other sites' and other slices' work in shared tiles survives). Block entities (signs) of our own are written with the tile.
"""
import io
import math
import os
import subprocess
import sys
import tempfile
import time

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
ROOT = os.path.dirname(os.path.dirname(VR))
for p in (HIER, VR, os.path.join(VR, "audit"), os.path.join(VR, "wereld"), os.path.join(VR, "zone10"), os.path.join(VR, "zone8", "kit")):
    if p not in sys.path:
        sys.path.insert(0, p)
import adapter as A  # noqa: E402
import tegellezer as TL  # noqa: E402
from ruis10 import hash3  # noqa: E402

T, HOOG = 64, 320
Y0, Y1 = 40, 200                     # the window's height band (ring I: ground 80..105, the wall of gate 1 to ~140)
TEGELS = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "structure", "vadsrijk", "tegels")
TEGEL_GIT = "src/main/resources/data/guhs/structure/vadsrijk/tegels"
BASIS = "45fcfc828"                  # 126-z11 with the land merged (and tinted): land1 builds on top of these tiles
MARK = "guhs:z11_grond_mark"         # the inside of the ground / the walls (never written)
LOG = []


def log(*a):
    s = time.strftime("%H:%M:%S") + " land1 " + " ".join(str(q) for q in a)
    LOG.append(s)
    print(s, flush=True)


# ------------------------------------------------------------------ reading
def _lees_bytes(data):
    f = tempfile.NamedTemporaryFile(suffix=".nbt", delete=False)
    f.write(data)
    f.close()
    try:
        return TL.lees(f.name)
    finally:
        os.remove(f.name)


def git_tegel(tx, tz):
    r = subprocess.run(["git", "show", f"{BASIS}:{TEGEL_GIT}/t_{tx}_{tz}.nbt"], cwd=ROOT, capture_output=True)
    return r.stdout if r.returncode == 0 else None


def laad(x1, z1, x2, z2):
    """Window over the tiles covering x1..x2, z1..z2 (inclusive, world), read from BASIS."""
    tx0, tx1, tz0, tz1 = x1 // T, x2 // T, z1 // T, z2 // T
    W = A.Venster(tx0 * T, tz0 * T, (tx1 + 1) * T, (tz1 + 1) * T, Y0, Y1)
    W.tegels = [(tx, tz) for tx in range(tx0, tx1 + 1) for tz in range(tz0, tz1 + 1)]
    for tx, tz in W.tegels:
        data = git_tegel(tx, tz)
        if data is None:
            p = os.path.join(TEGELS, f"t_{tx}_{tz}.nbt")
            if not os.path.exists(p):
                continue
            data = open(p, "rb").read()
        pal, (xs, ys, zs, st) = _lees_bytes(data)
        ids = np.array([W.id(s) for s in pal], np.uint16)
        ok = (xs >= 0) & (xs < T) & (ys >= Y0) & (ys < Y1) & (zs >= 0) & (zs < T)
        i0, k0 = tx * T - W.o[0], tz * T - W.o[2]
        W.v[xs[ok] + i0, ys[ok] - Y0, zs[ok] + k0] = ids[st[ok]]
    W.orig = W.v.copy()
    W.mark = W.id(MARK)
    return W


# ------------------------------------------------------------------ what you see through
DOOR = ("slab", "stairs", "bars", "water", "lava", "air", "glass", "leaves", "fence", "wall", "torch", "lantern", "chain", "sign", "door",
        "carpet", "flower", "short_grass", "tall_grass", "fern", "snow[", "rail", "campfire", "button", "plate", "trapdoor", "candle", "pane", "head",
        "banner", "pot", "rod", "vine", "bush", "sapling", "anvil", "bell", "cauldron", "hopper", "lectern", "chest", "barrel[", "_bed", "ladder",
        "scaffolding", "tulip", "poppy", "orchid", "allium", "bluet", "daisy", "cornflower", "lily", "dandelion", "torchflower", "fire",
        "light[", "structure_void", "barrier", "pickle", "kelp", "plant", "roots", "fungus", "mushroom[", "petals", "grate", "hanging",
        "vr_zone11_blad", "vr_zone11_bloem", "vr_zone11_gewas", "vr_zone11_decor", "vr_zone11_dak", "vr_zone11_spel", "vr_w_portaal",
        "composter", "grindstone", "stonecutter", "dripleaf", "azalea", "chorus", "end_rod", "iron_chain", "heavy_core", "pale_hanging_moss",
        "moss_carpet", "hay_block[", "brewing", "flower_pot", "decorated_pot", "beehive", "bee_nest")


def opaak_lut(W):
    lut = np.zeros(len(W.pal) + 256, bool)
    for i, s in enumerate(W.pal):
        n = s.split(":", 1)[1]
        if s == MARK:
            lut[i] = True
        elif n.startswith(("air", "cave_air", "void_air")):
            lut[i] = False
        else:
            lut[i] = not any(q in n for q in DOOR)
    return lut


def vul_leegte(W):
    """Air cells not 6-connected to the window's top layer (the open sky) become MARK."""
    from scipy.ndimage import label
    t0 = time.time()
    lucht = W.v == 0
    lab, n = label(lucht)
    hou = np.unique(lab[:, -1, :])
    hou = hou[hou > 0]
    leeg = lucht & ~np.isin(lab, hou)
    del lab
    W.v[leeg] = W.mark
    W.orig_mark = W.v.copy()
    W.spoor()
    W.raak[:] = False
    log(f"leegte {int(leeg.sum())} cellen ({time.time() - t0:.0f} s)")


# ------------------------------------------------------------------ helpers for the builders
def stand(W, x, z, y_hi=150, y_lo=None):
    """the stand height (first air above the highest solid/slab) of a column, below y_hi (None if nothing)."""
    i, k = x - W.o[0], z - W.o[2]
    if not (0 <= i < W.s[0] and 0 <= k < W.s[2]):
        return None
    col = W.v[i, :, k]
    if getattr(W, "_lut_n", -1) != len(W.pal):
        W._lut, W._lut_n = opaak_lut(W), len(W.pal)
    lut = W._lut
    for j in range(min(W.s[1] - 1, y_hi - W.o[1]), 0, -1):
        s = W.pal[col[j]]
        if col[j] != 0 and col[j] != W.mark and (lut[col[j]] or "slab" in s or "stairs" in s or "dak" in s):
            if "type=bottom" in s:
                return j + W.o[1] + .5
            return j + W.o[1] + 1
        if y_lo is not None and j + W.o[1] < y_lo:
            return None
    return None


# ------------------------------------------------------------------ writing
GROND = [("dirt", 3), ("coarse_dirt", 1)]
DIEP = [("stone", 3), ("andesite", 3), ("tuff", 2)]
MUURSTEEN = [("stone_bricks", 5), ("cracked_stone_bricks", 2), ("andesite", 1)]


def schrijf(W, regio, grond_y, droog=False, uit=TEGELS):
    """regio(X, Z) -> bool mask over the window's columns; grond_y(X, Z) -> the land's stand height (markers above it are wall stone)."""
    t0 = time.time()
    lut = opaak_lut(W)
    ox, oy, oz = W.o
    nx, ny, nz = W.s
    Xc, Zc = np.meshgrid(np.arange(nx) + ox, np.arange(nz) + oz, indexing="ij")
    reg = np.asarray(regio(Xc, Zc), bool)
    gy = np.asarray(grond_y(Xc, Zc), float)
    occ = lut[W.v]
    o = np.pad(occ, 1, constant_values=True)
    dicht = o[:-2, 1:-1, 1:-1] & o[2:, 1:-1, 1:-1] & o[1:-1, :-2, 1:-1] & o[1:-1, 2:, 1:-1] & o[1:-1, 1:-1, :-2] & o[1:-1, 1:-1, 2:]
    dicht &= occ
    del o
    final = W.v.copy()
    # what we drew: enclosed full blocks go back to air (the tile stays a skin)
    final[W.raak & dicht] = 0
    # markers: visible -> earth / stone / the wall's stone; else air
    mk = (W.v == W.mark)
    zicht = mk & ~dicht
    xs, ys, zs = np.nonzero(zicht)
    if len(xs):
        gx, gz, yy = xs + ox, zs + oz, ys + oy
        h = hash3(np.floor(gx / 2), np.floor(yy / 2), np.floor(gz / 2), 913)
        g = gy[xs, zs]
        diep = g - 1 - yy
        ids = np.zeros(len(xs), np.uint16)
        for (pal, m) in ((MUURSTEEN, diep < -1), (GROND, (diep >= -1) & (diep <= 3)), (DIEP, diep > 3)):
            if m.any():
                w = np.cumsum([p[1] for p in pal], dtype=float)
                w /= w[-1]
                k = np.searchsorted(w, h[m], side="right").clip(0, len(pal) - 1)
                ids[m] = np.array([W.id(p[0]) for p in pal], np.uint16)[k]
        final[xs, ys, zs] = ids
    final[final == W.mark] = 0
    final[~reg[:, None, :].repeat(ny, 1)] = W.orig[~reg[:, None, :].repeat(ny, 1)]
    final[final == W.mark] = 0
    onb = [q for q in A.Omzet(W).B.controleer(A.Omzet(W).pal) if q != MARK]
    if onb:
        log("ONBEKENDE BLOKKEN:", onb)
    import nbtsnel
    import verbind as VB
    tg = VB._Tegels(uit)
    geschreven, regio_tegels = [], []
    for tx, tz in W.tegels:
        i0, k0 = tx * T - ox, tz * T - oz
        regt = reg[i0:i0 + T, k0:k0 + T]
        eigen_be = {(x - tx * T, y, z - tz * T): n for (x, y, z), n in W.be.items() if x // T == tx and z // T == tz}
        if not regt.any():
            continue
        regio_tegels.append((tx, tz))
        p = os.path.join(uit, f"t_{tx}_{tz}.nbt")
        cur = np.zeros((T, HOOG, T), np.uint16)
        curbe = {}
        if os.path.exists(p):
            pal, (xs, ys, zs, st) = TL.lees(p)
            ids = np.array([W.id(s) for s in pal], np.uint16)
            ok = (xs >= 0) & (xs < T) & (ys >= 0) & (ys < HOOG) & (zs >= 0) & (zs < T)
            cur[xs[ok], ys[ok], zs[ok]] = ids[st[ok]]
            curbe = tg.nbt((tx, tz))
        nieuw = cur.copy()
        band = nieuw[:, oy:oy + ny, :]
        mijn = final[i0:i0 + T, :, k0:k0 + T]
        m3 = regt[:, None, :].repeat(ny, 1)
        band[m3] = mijn[m3]
        nieuw[:, oy:oy + ny, :] = band
        be = {q: raw for q, raw in curbe.items() if nieuw[q] == cur[q] and nieuw[q] != 0 and not (regt[q[0], q[2]] and q in eigen_be)}
        for q, n in eigen_be.items():
            if "sign" in W.pal[nieuw[q]]:
                be[q] = n
        if np.array_equal(nieuw, cur) and set(be) == set(curbe) and not eigen_be:
            continue
        geschreven.append((tx, tz))
        if droog:
            continue
        O = A.Omzet(W)
        vol = O.lut[nieuw]
        xs, ys, zs = np.nonzero(vol)
        ids = vol[xs, ys, zs]
        gebruikt, inv = np.unique(ids, return_inverse=True)
        palette = [O.B.splits(O.pal.lijst[i]) for i in gebruikt]
        nbtsnel.schrijf(p, (T, HOOG, T), palette, xs.astype(np.int32), ys.astype(np.int32), zs.astype(np.int32), inv.astype(np.int32),
                        be or None)
    log(f"{len(geschreven)} tegels geschreven {geschreven} ({time.time() - t0:.0f} s)")
    return regio_tegels


def passes(tegels):
    """the shared passes on the written tiles: connected blocks (fences, panes, stairs), free walking lines."""
    if not tegels:
        return
    alleen = ";".join(f"{x},{z}" for x, z in sorted(set(tegels)))
    for script in ("verbind.py", "vrijpad.py"):
        log("pass", script)
        subprocess.run([sys.executable, os.path.join(VR, script), "--alleen=" + alleen], check=False)


def momentopname(tegels):
    """the bytes of these tiles and their neighbours (before the shared passes)."""
    uit = {}
    for tx, tz in tegels:
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                t = (tx + dx, tz + dz)
                p = os.path.join(TEGELS, f"t_{t[0]}_{t[1]}.nbt")
                if t not in uit and os.path.exists(p):
                    uit[t] = open(p, "rb").read()
    return uit


def herstel_buiten(foto, regio, uit=TEGELS):
    """after the shared passes (verbind fixes connection states, tint11 tints): every column OUTSIDE our region goes back to the land's
    BASIS tile (other rings' / zone 10's blocks stay theirs, byte for byte)."""
    import nbtsnel
    import verbind as VB
    import adapter as A_
    n_t, n_k = 0, 0
    tmp = tempfile.mkdtemp()
    for (tx, tz), oud in foto.items():
        oud = git_tegel(tx, tz) or oud           # outside our region every column must be the land's (BASIS): we are its only writer here
        p = os.path.join(uit, f"t_{tx}_{tz}.nbt")
        nu = open(p, "rb").read()
        if nu == oud:
            continue
        W = A_.Venster(tx * T, tz * T, tx * T + T, tz * T + T, 0, HOOG)
        dichte = []
        for data in (oud, nu):
            pal, (xs, ys, zs, st) = _lees_bytes(data)
            ids = np.array([W.id(s) for s in pal], np.uint16)
            v = np.zeros((T, HOOG, T), np.uint16)
            ok = (ys >= 0) & (ys < HOOG)
            v[xs[ok], ys[ok], zs[ok]] = ids[st[ok]]
            dichte.append(v)
        a, b = dichte
        X, Z = np.meshgrid(np.arange(T) + tx * T, np.arange(T) + tz * T, indexing="ij")
        reg = np.asarray(regio(X, Z), bool)
        terug = (a != b).any(axis=1) & ~reg
        if not terug.any():
            continue
        b[terug[:, None, :].repeat(HOOG, 1)] = a[terug[:, None, :].repeat(HOOG, 1)]
        op = os.path.join(tmp, f"t_{tx}_{tz}.nbt")
        open(op, "wb").write(oud)
        be_oud = VB._Tegels(tmp).nbt((tx, tz))
        be_nu = VB._Tegels(uit).nbt((tx, tz))
        be = {q: r for q, r in be_nu.items() if not terug[q[0], q[2]]}
        be.update({q: r for q, r in be_oud.items() if terug[q[0], q[2]]})
        O = A_.Omzet(W)
        vol = O.lut[b]
        xs, ys, zs = np.nonzero(vol)
        ids = vol[xs, ys, zs]
        gebruikt, inv = np.unique(ids, return_inverse=True)
        palette = [O.B.splits(O.pal.lijst[i]) for i in gebruikt]
        nbtsnel.schrijf(p, (T, HOOG, T), palette, xs.astype(np.int32), ys.astype(np.int32), zs.astype(np.int32), inv.astype(np.int32), be or None)
        n_t += 1
        n_k += int(terug.sum())
    log(f"herstel: {n_k} kolommen buiten ring I terug in {n_t} tegels")
