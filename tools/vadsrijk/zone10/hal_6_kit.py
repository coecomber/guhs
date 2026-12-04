"""Zone 10 halls 6 + 7 (slice hal67): the build window on top of the land's tiles, and the writer back into the tiles.

The land keeps only the skin of the rock (every block with a see-through neighbour); behind the skin the mountain is EMPTY air. So:
  1. laad(): the tiles of the window as a zone-8 kit Venster (world coordinates, full height 0..320);
  2. vul_leegte(): every air cell that is not connected to the halls / galleries / the open air (seeds) is the mountain's inside:
     it becomes the rock marker MARK, so carving into the wall shows rock, never a hole into the void;
  3. the builders draw (hal_6.bouw, hal_7.bouw) with the kit methods;
  4. schrijf(): only cells inside the region mask (columns of the two halls, the gallery 6-7, the gate passage and the square) may change:
     what we drew (enclosed full blocks go back to air: the tiles stay a skin), the marker cells that became visible get the hall's
     rock (a 3 x 2 x 3 patch pick as the land), everything else keeps the committed tile byte for byte (also block entities).
Rerunnable: the generator always starts from the land's tiles of commit BASIS for cells in the region (git show), and from the
current tiles outside it, so a second run gives the same tiles.
"""
import io
import math
import os
import subprocess
import sys
import time

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
ROOT = os.path.dirname(os.path.dirname(VR))
for p in (HIER, VR, os.path.join(VR, "audit"), os.path.join(VR, "wereld"), os.path.join(VR, "zone8", "kit")):
    if p not in sys.path:
        sys.path.insert(0, p)
import adapter as A  # noqa: E402
import tegellezer as TL  # noqa: E402
from ruis10 import hash3, vnoise  # noqa: E402

T, HOOG = 64, 320
TEGELS = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "structure", "vadsrijk", "tegels")
TEGEL_GIT = "src/main/resources/data/guhs/structure/vadsrijk/tegels"
BASIS = "ae8d73721"          # 125-z10 with the land merged: the halls build on top of these tiles
MARK = "guhs:z10_rots_mark"  # the mountain's inside (never written)


def log(*a):
    print(time.strftime("%H:%M:%S"), "hal67", *a, flush=True)


# ------------------------------------------------------------------ reading
def _lees_bytes(data):
    import gzip
    import tempfile
    f = tempfile.NamedTemporaryFile(suffix=".nbt", delete=False)
    f.write(data)
    f.close()
    try:
        return TL.lees(f.name)
    finally:
        os.remove(f.name)


def git_tegel(tx, tz):
    """The tile as the land left it (commit BASIS), or None."""
    r = subprocess.run(["git", "show", f"{BASIS}:{TEGEL_GIT}/t_{tx}_{tz}.nbt"], cwd=ROOT, capture_output=True)
    if r.returncode != 0:
        return None
    return r.stdout


def laad(tx0, tx1, tz0, tz1, basis=True):
    """Window over tiles tx0..tx1 x tz0..tz1 (inclusive). basis: read the BASIS tiles from git (else the worktree's)."""
    W = A.Venster(tx0 * T, tz0 * T, (tx1 + 1) * T, (tz1 + 1) * T, 0, HOOG)
    W.huidig = {}
    for tx in range(tx0, tx1 + 1):
        for tz in range(tz0, tz1 + 1):
            p = os.path.join(TEGELS, f"t_{tx}_{tz}.nbt")
            data = git_tegel(tx, tz) if basis else None
            if data is None:
                if not os.path.exists(p):
                    continue
                data = open(p, "rb").read()
            pal, (xs, ys, zs, st) = _lees_bytes(data)
            ids = np.array([W.id(s) for s in pal], np.uint16)
            ok = (xs >= 0) & (xs < T) & (ys >= 0) & (ys < HOOG) & (zs >= 0) & (zs < T)
            i0, k0 = tx * T - W.o[0], tz * T - W.o[2]
            W.v[xs[ok] + i0, ys[ok], zs[ok] + k0] = ids[st[ok]]
    W.orig = W.v.copy()
    W.mark = W.id(MARK)
    W.spoor()
    return W


# ------------------------------------------------------------------ the inside of the mountain
DOOR = ("slab", "stairs", "bars", "water", "lava", "air", "glass", "leaves", "fence", "wall", "torch", "lantern", "chain", "sign", "door",
        "carpet", "flower", "short_grass", "tall_grass", "fern", "snow[", "rail", "campfire", "button", "plate", "trapdoor", "candle", "pane", "head", "banner",
        "pot", "rod", "vine", "bush", "sapling", "anvil", "bell", "cauldron", "hopper", "lectern", "chest", "barrel[", "_bed", "ladder",
        "scaffolding", "tulip", "poppy", "orchid", "allium", "bluet", "daisy", "cornflower", "lily", "dandelion", "torchflower", "fire",
        "light[", "structure_void", "barrier", "pickle", "coral", "kelp", "plant", "roots", "fungus", "mushroom[", "petals", "grate",
        "_ruit", "_tralies", "vadstouw", "vlaggetjes", "slinger", "kussen", "_trap", "_plaat", "_hek", "_muur", "paal", "luik", "deur",
        "statue", "lamp", "honey_block", "slime", "spore", "dripleaf", "azalea", "chorus", "end_rod", "iron_chain", "conduit", "heavy_core")


def opaak_lut(W):
    """per palette id: a full opaque cube (hollowing and the void fill: see-through = not opaque)."""
    lut = np.zeros(len(W.pal) + 64, bool)
    for i, s in enumerate(W.pal):
        n = s.split(":", 1)[1]
        if s == MARK:
            lut[i] = True
        elif n.startswith(("air", "cave_air", "void_air")):
            lut[i] = False
        else:
            lut[i] = not any(q in n for q in DOOR)
    return lut


def vul_leegte(W, zaden, y_lo=1, y_hi=HOOG):
    """Air cells not 6-connected to a seed (world (x, y, z)) become MARK. Only y_lo..y_hi (y 0 is the generator's bedrock)."""
    from scipy.ndimage import label
    t0 = time.time()
    lut = opaak_lut(W)
    sl = (slice(None), slice(y_lo, y_hi), slice(None))
    lucht = W.v[sl] == 0            # only real air conducts (a slab or a lantern in the land's skin can sit in front of the void)
    lab, n = label(lucht)
    hou = set()
    for (x, y, z) in zaden:
        i, j, k = x - W.o[0], y - y_lo, z - W.o[2]
        q = int(lab[i, j, k])
        if q == 0:
            log("zaad in steen:", (x, y, z), W.get(x, y, z))
            continue
        hou.add(q)
    keep = np.isin(lab, list(hou))
    del lab
    leeg = lucht & ~keep
    sub = W.v[sl]
    sub[leeg] = W.mark
    W.v[sl] = sub
    W.orig_mark = W.v.copy()                      # the void as rock: "base" for the change mask
    W.band = (y_lo, y_hi)
    if W.raak is not None:
        W.raak[:] = False
    log(f"leegte gevuld: {int(leeg.sum())} cellen, {len(hou)} luchtdelen gehouden ({time.time() - t0:.0f} s)")
    return int(leeg.sum())


# ------------------------------------------------------------------ rock (as maak10's palettes: patch pick, layers)
ROTS = {
    "pers": ([[("andesite", 3), ("tuff", 2)], [("stone", 2), ("cobblestone", 1)], [("tuff", 3), ("smooth_basalt", 1)],
              [("andesite", 2), ("cobblestone", 1)]], 9, 16),
    "poort": ([[("tuff", 3), ("andesite", 2)], [("cobbled_deepslate", 1), ("tuff", 3)], [("andesite", 3), ("smooth_basalt", 1)]], 9, 17),
}


def hash3c(x, y, z, seed=0):
    return hash3(np.floor(np.asarray(x) / 3), np.floor(np.asarray(y) / 2), np.floor(np.asarray(z) / 3), seed)


def gesteente(W, k, X, Y, Z):
    lagen, dik, seed = ROTS[k]
    g = vnoise(X, Z, 60, seed) * 5 + vnoise(X, Z, 17, seed + 1) * 2
    laag = np.floor((Y + g) / dik).astype(np.int64) % len(lagen)
    h = hash3c(X, Y, Z, seed + 3)
    out = np.zeros(np.shape(X), np.uint16)
    for i, pal in enumerate(lagen):
        m = laag == i
        if not m.any():
            continue
        w = np.cumsum([p[1] for p in pal], dtype=float)
        w /= w[-1]
        ids = np.array([W.id(p[0]) for p in pal], np.uint16)
        out[m] = ids[np.searchsorted(w, h[m], side="right").clip(0, len(pal) - 1)]
    return out


class RotsMix:
    """a kit material: the hall's rock (for walls we fill ourselves)."""

    def __init__(self, k):
        self.k = k

    def ids(self, W, x, y, z):
        return gesteente(W, self.k, x, y, z)


# ------------------------------------------------------------------ writing
def schrijf(W, regio, rots_van, uit=TEGELS, droog=False):
    """regio(X, Z) -> bool per column (world block middles as int arrays); rots_van(X, Z) -> 'pers'|'poort' per cell column.
    Returns the list of written tiles."""
    t0 = time.time()
    lut = opaak_lut(W)
    ox, oy, oz = W.o
    nx, ny, nz = W.s
    Xc, Zc = np.meshgrid(np.arange(nx) + ox, np.arange(nz) + oz, indexing="ij")
    reg = regio(Xc, Zc)
    occ = lut[W.v]
    y_lo, y_hi = getattr(W, "band", (1, HOOG))
    band = np.zeros(HOOG, bool)
    band[y_lo:y_hi] = True
    reg3 = reg[:, None, :] & band[None, :, None]   # only our columns, only inside the band of the void fill

    def omsloten(o):
        d = o.copy()
        d[1:-1, 1:-1, 1:-1] &= o[:-2, 1:-1, 1:-1] & o[2:, 1:-1, 1:-1] & o[1:-1, :-2, 1:-1] & o[1:-1, 2:, 1:-1] & o[1:-1, 1:-1, :-2] & o[1:-1, 1:-1, 2:]
        d[0, :, :] = d[-1, :, :] = d[:, :, 0] = d[:, :, -1] = False
        d[:, 0, :] = d[:, -1, :] = False
        return d
    dicht = omsloten(occ)                          # removal: with the real neighbours (unknown void above/below the band = air: keeps)
    vis = occ.copy()
    vis[:, :y_lo, :] = True                        # marker visibility: outside the band the inside is unknown = rock
    vis[:, y_hi:, :] = True
    zichtbaar = occ & ~omsloten(vis)
    del vis
    veranderd = (W.v != W.orig_mark) & reg3
    final = W.orig.copy()
    # (1) what we drew: enclosed full blocks back to air (the mountain's inside), else the block
    m = veranderd & dicht
    final[m] = 0
    m = veranderd & ~dicht
    final[m] = W.v[m]
    from scipy.ndimage import binary_dilation
    naast = binary_dilation(veranderd, iterations=1)
    final[dicht & reg3 & naast] = 0                # enclosed now next to what we drew (an old floor block inside a building) goes
    del naast
    # (2) marker cells that are visible now (we drew or carved next to them, or we put the marker ourselves): the hall's rock
    mk = (W.v == W.mark) & zichtbaar & reg3
    xs, ys, zs = np.nonzero(mk)
    if len(xs):
        gx, gz = xs + ox, zs + oz
        k = rots_van(gx, gz)
        ids = np.zeros(len(xs), np.uint16)
        for nm in np.unique(k):
            q = k == nm
            ids[q] = gesteente(W, str(nm), gx[q], ys[q] + oy, gz[q])
        final[xs, ys, zs] = ids
    final[final == W.mark] = 0
    # (3) original cells we never touched stay as they were (also a marker that is not visible: air)
    log(f"veranderd {int(veranderd.sum())}, nieuwe rots {len(xs)} ({time.time() - t0:.0f} s)")
    O = A.Omzet(W)
    onb = O.B.controleer(O.pal)
    if onb:
        log("ONBEKENDE BLOKKEN:", onb)
    geschreven = []
    import nbtsnel
    import verbind as VB
    tg = VB._Tegels(uit)
    for tx in range(ox // T, (ox + nx) // T):
        for tz in range(oz // T, (oz + nz) // T):
            i0, k0 = tx * T - ox, tz * T - oz
            regt = reg[i0:i0 + T, k0:k0 + T]
            p = os.path.join(uit, f"t_{tx}_{tz}.nbt")
            cur = np.zeros((T, HOOG, T), np.uint16)
            curbe = {}
            if os.path.exists(p):
                pal, (xs, ys, zs, st) = TL.lees(p)
                ids = np.array([W.id(s) for s in pal], np.uint16)
                ok = (xs >= 0) & (xs < T) & (ys >= 0) & (ys < HOOG) & (zs >= 0) & (zs < T)
                cur[xs[ok], ys[ok], zs[ok]] = ids[st[ok]]
                curbe = tg.nbt((tx, tz))
            if not regt.any() and not any(q[0] // T == tx and q[2] // T == tz for q in W.be):
                continue
            # only OUR cells: where our build differs from the land (BASIS); every other cell keeps the CURRENT tile (other slices'
            # work in shared columns survives; an integrator can rerun this on merged tiles)
            mijn = final[i0:i0 + T, :, k0:k0 + T]
            eigen = regt[:, None, :] & (mijn != W.orig[i0:i0 + T, :, k0:k0 + T])
            vreemd = eigen & (cur != W.orig[i0:i0 + T, :, k0:k0 + T]) & (cur != mijn)
            if vreemd.any():
                # a cell another slice changed too: keep theirs unless it is one of ours from an earlier run (same kind of build)
                naamid = np.array([hash(q.split("[")[0]) & 0x7FFFFFFF for q in W.pal] + [0] * (len(W.pal) + 64), np.int64)
                anders = vreemd & ~np.isin(naamid[cur], np.unique(naamid[mijn[eigen]]))     # (a pass only changes states: ours)
                if anders.any():
                    xs_, ys_, zs_ = np.nonzero(anders)
                    log(f"t_{tx}_{tz}: {int(anders.sum())} cellen van een andere slice gehouden, bv. "
                        f"{[(int(a) + tx * T, int(b), int(c) + tz * T) for a, b, c in zip(xs_[:3], ys_[:3], zs_[:3])]}")
                    eigen &= ~anders
            nieuw = np.where(eigen, mijn, cur)
            be = {q: raw for q, raw in curbe.items() if nieuw[q] == cur[q] and nieuw[q] != 0}
            for (x, y, z), n in W.be.items():
                if x // T == tx and z // T == tz:
                    be[(x - tx * T, y, z - tz * T)] = n
            if np.array_equal(nieuw, cur) and set(be) == set(curbe) and not any(isinstance(v, dict) for v in be.values()):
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
    log(f"{len(geschreven)} tegels geschreven: {geschreven} ({time.time() - t0:.0f} s)")
    W.final = final
    W.regio_tegels = [(tx, tz) for tx in range(ox // T, (ox + nx) // T) for tz in range(oz // T, (oz + nz) // T)
                      if reg[tx * T - ox:tx * T - ox + T, tz * T - oz:tz * T - oz + T].any()]
    return geschreven


def passes(tegels):
    """the shared passes on the written tiles: connected blocks, free walking lines."""
    if not tegels:
        return
    alleen = ";".join(f"{x},{z}" for x, z in tegels)
    for script in ("verbind.py", "vrijpad.py"):
        log("pass", script)
        subprocess.run([sys.executable, os.path.join(VR, script), "--alleen", alleen], check=False)
