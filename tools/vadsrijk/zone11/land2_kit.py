"""Zone 11 land II De Pompgordel (slice land2): the build windows on the land's tiles and the writer back into the tiles.

How it works (rerunnable, idempotent, only ring II's own columns):
  1. every site draws in its OWN small window (zone-8 kit Venster, world coordinates, a y band), loaded from the land's tiles of commit
     BASIS (git show); air that is not connected to the sky (the inside of the hollow ground and the hollow walls) becomes the marker
     MARK, so carving shows rock, never a hole into the void;
  2. what a site touched goes into one global edit list (a later site overrides an earlier one cell by cell); marker cells that became
     visible get the ring's rock (or the wall's stone in a wall column);
  3. per tile: the CURRENT tile, with every column of ring II (plan11: mine and ring 2) put back to BASIS and our edits applied there;
     our enclosed full blocks go back to air (the tiles stay a skin); block entities: BASIS / current / ours. Columns of other rings
     keep the current tile byte for byte (other slices' work in shared tiles survives). Then verbind + vrijpad and tint11.
"""
import gzip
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
for p in (HIER, VR, os.path.join(VR, "audit"), os.path.join(VR, "wereld"), os.path.join(VR, "zone8", "kit"), os.path.join(VR, "zone10")):
    if p not in sys.path:
        sys.path.insert(0, p)
import adapter as A  # noqa: E402
import tegellezer as TL  # noqa: E402

T, HOOG = 64, 320
TEGELS = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "structure", "vadsrijk", "tegels")
TEGEL_GIT = "src/main/resources/data/guhs/structure/vadsrijk/tegels"
BASIS = "edcecae82"            # 126-z11 with contract + kleur + land (+ tint11 fix): land II builds on these tiles
MARK = "guhs:z11_rots_mark"    # the inside of the hollow ground / walls (never written)


def log(*a):
    print(time.strftime("%H:%M:%S"), "land2", *a, flush=True)


# ------------------------------------------------------------------ the BASIS tiles (dense, global palette, cached)
class Bron:
    def __init__(self):
        self.pal = ["minecraft:air"]
        self.idx = {"minecraft:air": 0}
        self.cache = {}
        self.ruw = {}
        self.tmp = tempfile.mkdtemp(prefix="land2_")

    def id(self, s):
        i = self.idx.get(s)
        if i is None:
            i = self.idx[s] = len(self.pal)
            self.pal.append(s)
        return i

    def bytes(self, tx, tz):
        if (tx, tz) not in self.ruw:
            r = subprocess.run(["git", "show", f"{BASIS}:{TEGEL_GIT}/t_{tx}_{tz}.nbt"], cwd=ROOT, capture_output=True)
            self.ruw[(tx, tz)] = r.stdout if r.returncode == 0 else None
        return self.ruw[(tx, tz)]

    def pad(self, tx, tz):
        """the BASIS tile as a file in our temp map (for the nbt reader of verbind)."""
        p = os.path.join(self.tmp, f"t_{tx}_{tz}.nbt")
        if not os.path.exists(p):
            b = self.bytes(tx, tz)
            if b is None:
                return None
            open(p, "wb").write(b)
        return p

    def dicht(self, tx, tz):
        if (tx, tz) in self.cache:
            return self.cache[(tx, tz)]
        p = self.pad(tx, tz)
        v = None
        if p:
            palette, (xs, ys, zs, st) = TL.lees(p)
            ids = np.array([self.id(s) for s in palette], np.uint16)
            v = np.zeros((T, HOOG, T), np.uint16)
            ok = (xs >= 0) & (xs < T) & (ys >= 0) & (ys < HOOG) & (zs >= 0) & (zs < T)
            v[xs[ok], ys[ok], zs[ok]] = ids[st[ok]]
        self.cache[(tx, tz)] = v
        if len(self.cache) > 24:
            del self.cache[next(iter(self.cache))]
        return v


BRON = Bron()


# ------------------------------------------------------------------ see-through (for the void fill and the hollowing)
DOOR = ("slab", "stairs", "bars", "water", "lava", "air", "glass", "leaves", "fence", "wall", "torch", "lantern", "chain", "sign", "door",
        "carpet", "flower", "short_grass", "tall_grass", "fern", "snow[", "rail", "campfire", "button", "plate", "trapdoor", "candle", "pane", "head",
        "banner", "pot", "rod", "vine", "bush", "sapling", "anvil", "bell", "cauldron", "hopper", "lectern", "chest", "barrel[", "_bed", "ladder",
        "scaffolding", "tulip", "poppy", "orchid", "allium", "bluet", "daisy", "cornflower", "lily", "dandelion", "torchflower", "fire", "light[",
        "structure_void", "barrier", "pickle", "plant", "roots", "petals", "grate", "_ruit", "_tralies", "vadstouw", "vr_zone11_decor",
        "vr_zone11_spel", "grindstone", "composter", "crop", "wheat", "carrots", "potatoes", "beetroots", "_gewas", "_bloem", "farmland",
        "dirt_path", "portaal", "end_rod", "lightning", "iron_chain", "statue", "lamp", "hek", "paal", "luik", "deur", "_trap", "_plaat")


def opaak(s):
    n = s.split(":", 1)[1] if ":" in s else s
    if s == MARK:
        return True
    if n.startswith(("air", "cave_air", "void_air")):
        return False
    return not any(q in n for q in DOOR)


def opaak_lut(pal, extra=64):
    return np.array([opaak(s) for s in pal] + [False] * extra, bool)


# ------------------------------------------------------------------ a window
def venster(x1, z1, x2, z2, y1=84, y2=220):
    """Window x1..x2, z1..z2 (inclusive), y1..y2 (exclusive) from the BASIS tiles; the void is MARK."""
    W = A.Venster(x1, z1, x2 + 1, z2 + 1, y1, y2)
    W.pal, W.idx = list(BRON.pal), dict(BRON.idx)
    ox, oy, oz = W.o
    nx, ny, nz = W.s
    for tx in range(math.floor(x1 / T), math.floor(x2 / T) + 1):
        for tz in range(math.floor(z1 / T), math.floor(z2 / T) + 1):
            v = BRON.dicht(tx, tz)
            if v is None:
                continue
            if len(BRON.pal) > len(W.pal):          # the source palette grew (a new tile): same ids, append
                for s in BRON.pal[len(W.pal):]:
                    W.idx[s] = len(W.pal)
                    W.pal.append(s)
            a, b = max(tx * T, ox), min(tx * T + T, ox + nx)
            c, d = max(tz * T, oz), min(tz * T + T, oz + nz)
            if a >= b or c >= d:
                continue
            W.v[a - ox:b - ox, :, c - oz:d - oz] = v[a - tx * T:b - tx * T, oy:oy + ny, c - tz * T:d - tz * T]
    W.orig = W.v.copy()
    W.mark = W.id(MARK)
    from scipy.ndimage import label
    lucht = W.v == 0
    lab, n = label(lucht)
    top = np.unique(lab[:, -1, :])
    hou = top[top > 0]
    leeg = lucht & ~np.isin(lab, hou)
    W.v[leeg] = W.mark
    W.orig_mark = W.v.copy()
    W.spoor()
    return W


# ------------------------------------------------------------------ the global edits
class Bewerking:
    def __init__(self):
        self.blok = {}          # (x, y, z) -> state string
        self.be = {}            # (x, y, z) -> nbt dict
        self.ankers = {}
        self.vreemd = 0

    def neem(self, W, rots_fn):
        """take what W touched (and the marker cells it laid bare) into the edit list."""
        ox, oy, oz = W.o
        raak = W.raak
        xs, ys, zs = np.nonzero(raak)
        for i, j, k in zip(xs.tolist(), ys.tolist(), zs.tolist()):
            s = W.pal[W.v[i, j, k]]
            self.blok[(i + ox, j + oy, k + oz)] = "minecraft:air" if s == MARK else s
        # marker cells next to something see-through, near what we touched: rock
        lut = opaak_lut(W.pal)
        occ = lut[W.v]
        open_ = np.zeros(W.v.shape, bool)
        open_[1:] |= ~occ[:-1]
        open_[:-1] |= ~occ[1:]
        open_[:, 1:] |= ~occ[:, :-1]
        open_[:, :-1] |= ~occ[:, 1:]
        open_[:, :, 1:] |= ~occ[:, :, :-1]
        open_[:, :, :-1] |= ~occ[:, :, 1:]
        from scipy.ndimage import binary_dilation
        bij = binary_dilation(raak, iterations=2)
        mk = (W.v == W.mark) & open_ & bij
        xs, ys, zs = np.nonzero(mk)
        if len(xs):
            gx, gy, gz = xs + ox, ys + oy, zs + oz
            ids = rots_fn(W, gx, gy, gz)
            for q in range(len(xs)):
                self.blok[(int(gx[q]), int(gy[q]), int(gz[q]))] = W.pal[ids[q]]
        for p, n in W.be.items():
            self.be[tuple(int(c) for c in p)] = n
        self.ankers.update(W.ankers)
        return int(raak.sum())


# ------------------------------------------------------------------ writing
def schrijf(B, regio_kol, uit=TEGELS, droog=False, alleen=None):
    """B: Bewerking. regio_kol(tx, tz) -> 64 x 64 bool (our columns in that tile). Returns the written tiles."""
    t0 = time.time()
    import nbtsnel
    import verbind as VB
    import blokken as BK
    per = {}
    for (x, y, z), s in B.blok.items():
        per.setdefault((x // T, z // T), []).append((x % T, y, z % T, s))
    for (x, y, z) in B.be:
        per.setdefault((x // T, z // T), [])
    TG = VB._Tegels(uit)
    geschreven, verwerkt = [], []
    onbekend = set()
    for (tx, tz) in sorted(per):
        if alleen and (tx, tz) not in alleen:
            continue
        reg = regio_kol(tx, tz)
        basis = BRON.dicht(tx, tz)
        if basis is None or not reg.any():
            B.vreemd += len(per[(tx, tz)])
            continue
        verwerkt.append((tx, tz))
        cur = TG.dicht((tx, tz))
        lut = np.array([TG.id(s) for s in BRON.pal], np.uint16)
        bas = lut[basis]
        nieuw = cur.copy() if cur is not None else np.zeros((T, HOOG, T), np.uint16)
        r3 = np.broadcast_to(reg[:, None, :], nieuw.shape)
        nieuw[r3] = bas[r3]
        mijn = np.zeros(nieuw.shape, bool)
        for (i, y, k, s) in per[(tx, tz)]:
            if not reg[i, k]:
                B.vreemd += 1
                continue
            nieuw[i, y, k] = TG.id(BK.norm(s) if ":" in s.split("[")[0] else BK.norm("minecraft:" + s))
            mijn[i, y, k] = True
        # our enclosed full blocks go back to air
        occ = opaak_lut(TG.pal, 0)[nieuw]
        inn = occ & mijn
        inn[1:-1, 1:-1, 1:-1] &= occ[:-2, 1:-1, 1:-1] & occ[2:, 1:-1, 1:-1] & occ[1:-1, :-2, 1:-1] & occ[1:-1, 2:, 1:-1] & \
            occ[1:-1, 1:-1, :-2] & occ[1:-1, 1:-1, 2:]
        inn[0], inn[-1], inn[:, :, 0], inn[:, :, -1], inn[:, 0], inn[:, -1] = False, False, False, False, False, False
        nieuw[inn] = 0
        # block entities: BASIS in our columns, current elsewhere, ours on top
        be = {}
        if cur is not None:
            for q, raw in TG.nbt((tx, tz)).items():
                if not reg[q[0], q[2]] and nieuw[q] == cur[q] and nieuw[q]:
                    be[q] = raw
        TB = VB._Tegels(BRON.tmp)
        TB.pal, TB.idx = TG.pal, TG.idx
        if BRON.pad(tx, tz):
            for q, raw in TB.nbt((tx, tz)).items():
                if reg[q[0], q[2]] and nieuw[q] == bas[q] and nieuw[q]:
                    be[q] = raw
        for (x, y, z), n in B.be.items():
            if x // T == tx and z // T == tz and reg[x % T, z % T]:
                be[(x % T, y, z % T)] = n
        for s in TG.pal:
            if not BK.bestaat(BK.splits(s)[0]) and s != "minecraft:air":
                onbekend.add(BK.splits(s)[0])
        if cur is not None and np.array_equal(nieuw, cur):
            continue
        geschreven.append((tx, tz))
        if droog:
            continue
        xs, ys, zs = np.nonzero(nieuw)
        ids = nieuw[xs, ys, zs]
        gebruikt, inv = np.unique(ids, return_inverse=True)
        palette = [VB.splits(TG.pal[i]) for i in gebruikt]
        nbtsnel.schrijf(TG.pad((tx, tz)), (T, HOOG, T), palette, xs.astype(np.int32), ys.astype(np.int32), zs.astype(np.int32),
                        inv.astype(np.int32), be or None)
        TG.cache.pop((tx, tz), None)
    if onbekend:
        log("ONBEKENDE BLOKKEN:", sorted(onbekend))
    log(f"{len(geschreven)} tegels geschreven ({time.time() - t0:.0f} s); {B.vreemd} cellen buiten ring II overgeslagen")
    return verwerkt, sorted(onbekend)


def passes(tegels):
    if not tegels:
        return
    alleen = ";".join(f"{x},{z}" for x, z in tegels)
    for script in ("verbind.py", "vrijpad.py"):
        log("pass", script)
        subprocess.run([sys.executable, os.path.join(VR, script), "--alleen", alleen], check=False)


def momentopname(tegels, uit=TEGELS):
    """the bytes of the tiles before our run (for herstel)."""
    snap = tempfile.mkdtemp(prefix="land2_snap_")
    for (tx, tz) in tegels:
        p = os.path.join(uit, f"t_{tx}_{tz}.nbt")
        if os.path.exists(p):
            open(os.path.join(snap, f"t_{tx}_{tz}.nbt"), "wb").write(open(p, "rb").read())
    return snap


def herstel(snap, tegels, regio_kol, uit=TEGELS):
    """columns that are not ours go back exactly to how they were before our run (the passes and tint11 also touch the land's
    blocks in neighbouring columns: those are other slices' columns)."""
    import verbind as VB
    TA, TB = VB._Tegels(snap), VB._Tegels(uit)
    n = 0
    for t in tegels:
        if not os.path.exists(TA.pad(t)) or not os.path.exists(TB.pad(t)):
            continue
        va, vb = TA.dicht(t), TB.dicht(t)
        lut = np.array([TB.id(s) for s in TA.pal], np.uint16)
        reg = regio_kol(*t)
        vreemd = ~reg
        terug = np.broadcast_to(vreemd[:, None, :], vb.shape)
        nieuw = vb.copy()
        nieuw[terug] = lut[va][terug]
        if np.array_equal(nieuw, vb):
            continue
        extra = {k: r for k, r in TB.nbt(t).items() if reg[k[0], k[2]] and nieuw[k]}
        extra.update({k: r for k, r in TA.nbt(t).items() if vreemd[k[0], k[2]] and nieuw[k]})
        TB.schrijf(t, nieuw, extra=extra or None)
        TB.cache.pop(t, None)
        n += 1
    log(f"herstel: {n} tegels, kolommen buiten ring II terug zoals voor de run")
