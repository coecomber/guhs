"""Zone 10 hal 5 "De Kristalkathedraal" (slice hal5): builds the finished hall on top of the land's tiles.

python tools/vadsrijk/zone10/hal_5.py [--droog] [--geen-pass]

Rerunnable and idempotent: the hall is always built from the LAND's tiles (git commit BASIS, cached in _cache/hal5_land), and only the
columns of this slice (the hall-5 oval with its walls + gallery 5-6, never hall 6, never gallery 3-5 outside the oval) are merged into
the worktree's current tiles; every other cell of a shared tile keeps what is there now (another slice's work). A tile is only
written when it changes. Afterwards: the shared passes verbind + vrijpad on the written tiles, then plekken/hal5.json.

How the rock stays a closed shell (the land keeps only the skin): the hall's air is the land's air component that holds the hall
(label); everything else that reads as air is the hollow inside of the mountain. After building: (1) every hollow cell next to the
hall's air (or a cell this slice carved) becomes rock again ("dicht"), (2) blocks fully enclosed by opaque blocks or the hollow
inside are removed again (the tiles stay a skin), both only in this slice's columns.

The build itself: hal_5_bouw.py (design: BOUWPLAN10 2.6, renders hal5_kristalkathedraal + hal5_ooghoogte). Checks: hal_5_check.py.
Pictures: hal_5_foto.py.
"""
import argparse
import math
import os
import subprocess
import sys
import time

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
ROOT = os.path.abspath(os.path.join(VR, "..", ".."))
for _p in (HIER, VR, os.path.join(VR, "audit"), os.path.join(VR, "wereld"), os.path.join(VR, "zone8", "kit")):
    if _p not in sys.path:
        sys.path.insert(0, _p)
import adapter as A  # noqa: E402
import tegellezer as TL  # noqa: E402
import vorm10 as V  # noqa: E402

BASIS = "ae8d73721"            # 125-z10 with the land merged (the hall shells)
TX0, TX1, TZ0, TZ1 = 76, 83, -54, -49
X0, Z0 = TX0 * 64, TZ0 * 64
NX, NZ = (TX1 - TX0 + 1) * 64, (TZ1 - TZ0 + 1) * 64
SCHRIJF_TX = range(76, 83)     # tx 83 is only read (hall 6 context)
REL_TEGELS = "src/main/resources/data/guhs/structure/vadsrijk/tegels"
TEGELS = os.path.join(ROOT, *REL_TEGELS.split("/"))
LAND = os.path.join(VR, "_cache", "hal5_land")
PLEKKEN = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "vadsrijk", "zone10", "plekken", "hal5.json")
ROUTE = os.path.join(VR, "_cache", "hal5_route.npz")
LOG = os.path.join(VR, "_cache", "hal5_maak.log")
HART_PUNT = (5091, 150, -3268)     # a cell in the hall's air (the middle of the dome)

# opaque full cubes for hollowing (more than adapter.vol_blok: froglights, amethyst, concrete count as cubes)
EXTRA_VOL = ("froglight", "amethyst_block", "concrete", "glazed", "terracotta", "calcite", "tuff", "basalt", "blackstone", "deepslate",
             "iron_block", "quartz", "purpur", "sea_lantern", "crying_obsidian", "moss_block", "bricks", "planks", "wool", "barrel")
NOOIT_VOL = ("_stairs", "_slab", "_wall", "_fence", "glass", "pane", "bars", "chain", "lantern", "campfire", "cauldron", "lichen", "carpet",
             "sign", "cluster", "bud", "rod", "button", "trapdoor", "door", "lava", "water", "air")


def log(*a):
    print(time.strftime("%H:%M:%S"), "hal5", *a, flush=True)


def opaak(s):
    n = s.split("[")[0].split(":")[-1]
    if any(k in n for k in NOOIT_VOL):
        return False
    return A.vol_blok(s) or any(k in n for k in EXTRA_VOL)


# ------------------------------------------------------------------ the land's tiles (the base the hall is built on)
def land_tegels():
    os.makedirs(LAND, exist_ok=True)
    for tx in range(TX0, TX1 + 1):
        for tz in range(TZ0, TZ1 + 1):
            uit = os.path.join(LAND, f"t_{tx}_{tz}.nbt")
            if os.path.exists(uit):
                continue
            data = subprocess.run(["git", "show", f"{BASIS}:{REL_TEGELS}/t_{tx}_{tz}.nbt"], cwd=ROOT, capture_output=True).stdout
            if data:
                with open(uit, "wb") as f:
                    f.write(data)


class Hal(A.Venster):
    """The window over tx 76..83 x tz -54..-49, y 0..319, with: the hall's air (hl), the cells this slice carved (extra), the columns it
    may change (R2) and an optional write filter (only into the hall's air)."""

    def __init__(self):
        super().__init__(X0, Z0, X0 + NX, Z0 + NZ, 0, 320)
        self.hl = None
        self.holte = None
        self.extra = np.zeros(self.s, bool)
        self.R2 = None
        self.filter = None
        self.route = []          # (x, y, z) stand cells of built walking routes (for the half-step and light checks)
        self.notities = {}

    def put(self, sl, m, mat, x, y, z, keep=False, alleen=None):
        m = m & self.R2[sl[0], sl[2]][:, None, :]
        if self.filter is not None:
            m = m & self.filter[sl]
        super().put(sl, m, mat, x, y, z, keep, alleen)

    def mag(self, x, y, z):
        i, j, k = math.floor(x) - self.o[0], math.floor(y), math.floor(z) - self.o[2]
        if not (0 <= i < self.s[0] and 0 <= j < self.s[1] and 0 <= k < self.s[2]) or not self.R2[i, k]:
            return False
        return self.filter is None or bool(self.filter[i, j, k])

    def zet(self, x, y, z, s, keep=False):
        if self.mag(x, y, z):
            super().zet(x, y, z, s, keep)

    def graaf(self, x, y, z):
        """carve one cell (also into rock): it becomes visible air; the rock behind it is closed by dicht()."""
        if self.mag(x, y, z):
            super().zet(x, y, z, None)
            self.extra[math.floor(x) - self.o[0], math.floor(y), math.floor(z) - self.o[2]] = True

    def graaf_vorm(self, x1, y1, z1, x2, y2, z2, fn):
        b = self.box(x1, y1, z1, x2, y2, z2)
        if not b:
            return
        sl, x, y, z = b
        m = fn(x + .5, y + .5, z + .5) & self.R2[sl[0], sl[2]][:, None, :]
        self.v[sl][m] = 0
        self.extra[sl][m] = True

    def lucht(self, x, y, z):
        """is this cell the hall's (visible) air right now?"""
        i, j, k = math.floor(x) - self.o[0], math.floor(y), math.floor(z) - self.o[2]
        if not (0 <= i < self.s[0] and 0 <= j < self.s[1] and 0 <= k < self.s[2]):
            return False
        return self.v[i, j, k] == 0 and (self.hl[i, j, k] or self.extra[i, j, k])

    def loop(self, x, y, z):
        self.route.append((math.floor(x), math.floor(y), math.floor(z)))


def laad_venster(map_):
    W = Hal()
    for tx in range(TX0, TX1 + 1):
        for tz in range(TZ0, TZ1 + 1):
            p = os.path.join(map_, f"t_{tx}_{tz}.nbt")
            if not os.path.exists(p):
                continue
            tp, (xs, ys, zs, st) = TL.lees(p)
            ids = np.array([W.id(s) for s in tp], np.uint16)
            W.v[xs + (tx - TX0) * 64, ys, zs + (tz - TZ0) * 64] = ids[st]
    return W


def regio(W):
    """the columns of this slice: the hall-5 oval + 8 into its walls, gallery 5-6 (+6); not hall 6, not gallery 3-5 outside the oval."""
    X, Z = np.meshgrid(np.arange(NX) + X0 + .5, np.arange(NZ) + Z0 + .5, indexing="ij")
    h5, h6 = V.H["kathedraal"], V.H["pers"]
    a, b = V.FR["kathedraal"].l(X, Z)
    r5 = V.rho(h5, a, b, .05, 5)
    in5 = r5 <= 1 + 8 / 150
    g56 = [g for g in V.GAL if g["van"] == "kathedraal"][0]
    g35 = [g for g in V.GAL if g["naar"] == "kathedraal"][0]
    d56, t56 = V.lijnstuk(X, Z, g56["A"], g56["B"], 26)
    in56 = d56 <= g56["w"] / 2 + 6
    a6, b6 = V.FR["pers"].l(X, Z)
    in6 = V.rho(h6, a6, b6, .03, 6) <= 1.0
    d35, _ = V.lijnstuk(X, Z, g35["A"], g35["B"], 26)
    in35 = (d35 <= g35["w"] / 2 + 6) & (r5 > 1.0)
    return (in5 | in56) & ~in6 & ~in35


def hal_lucht(W):
    """(hall air, hollow inside of the mountain): the air component of the dome, and every air component that is neither it nor
    the sky (a component reaching the top of the world)."""
    from scipy import ndimage as nd
    lab, _ = nd.label(W.v == 0)
    c = lab[HART_PUNT[0] - X0, HART_PUNT[1], HART_PUNT[2] - Z0]
    assert c > 0, "the middle of the dome is not air?"
    hl = lab == c
    lucht = np.unique(lab[:, -1, :])
    holte = (lab > 0) & ~hl & ~np.isin(lab, lucht[lucht > 0])
    log(f"hall air {int(hl.sum())} cells, hollow inside {int(holte.sum())}")
    return hl, holte


def zes_buren(m):
    b = np.zeros_like(m)
    b[1:] |= m[:-1]
    b[:-1] |= m[1:]
    b[:, 1:] |= m[:, :-1]
    b[:, :-1] |= m[:, 1:]
    b[:, :, 1:] |= m[:, :, :-1]
    b[:, :, :-1] |= m[:, :, 1:]
    return b


def dicht(W):
    """the hollow inside of the mountain next to visible air (hall air left free, or carved) becomes rock again."""
    R3 = W.R2[:, None, :]
    leeg = W.v == 0
    zicht = leeg & (W.hl | W.extra)
    holte = leeg & W.holte & ~W.extra
    vul = holte & zes_buren(zicht) & R3
    if vul.any():
        xs, ys, zs = np.nonzero(vul)
        m = A.Mix(("tuff", 3), ("deepslate", 4), ("cobbled_deepslate", 1), seed=55)
        W.v[xs, ys, zs] = m.ids(W, xs + X0, ys, zs + Z0)
    log(f"dicht: {int(vul.sum())} rock cells closed")


def uithollen(W):
    op = np.array([opaak(s) for s in W.pal], bool)
    leeg = W.v == 0
    occ = op[W.v] | (leeg & W.holte & ~W.extra)        # the hollow inside counts as closed (never the sky)
    inn = op[W.v].copy()
    inn[0] = inn[-1] = False
    inn[:, 0] = inn[:, -1] = False
    inn[:, :, 0] = inn[:, :, -1] = False
    inn[1:-1, 1:-1, 1:-1] &= occ[:-2, 1:-1, 1:-1] & occ[2:, 1:-1, 1:-1] & occ[1:-1, :-2, 1:-1] & occ[1:-1, 2:, 1:-1] & \
        occ[1:-1, 1:-1, :-2] & occ[1:-1, 1:-1, 2:]
    inn &= W.R2[:, None, :]
    W.v[inn] = 0
    log(f"hollowed: {int(inn.sum())} enclosed blocks removed")


# ------------------------------------------------------------------ writing
def schrijf(W, droog):
    import blokken as BK
    import nbtsnel
    import verbind as VB
    onb = sorted({BK.splits(s)[0] for s in W.pal if not BK.bestaat(BK.splits(s)[0])})
    if onb:
        raise SystemExit(f"unknown blocks: {onb}")
    TG = VB._Tegels(TEGELS)
    geschreven = []
    for tx in SCHRIJF_TX:
        for tz in range(TZ0, TZ1 + 1):
            i0, k0 = (tx - TX0) * 64, (tz - TZ0) * 64
            R = W.R2[i0:i0 + 64, k0:k0 + 64]
            if not R.any():
                continue
            nieuw = W.v[i0:i0 + 64, :, k0:k0 + 64]
            p = os.path.join(TEGELS, f"t_{tx}_{tz}.nbt")
            cur = np.zeros((64, 320, 64), np.uint16)
            be_oud = {}
            if os.path.exists(p):
                tp, (xs, ys, zs, st) = TL.lees(p)
                ids = np.array([W.id(s) for s in tp], np.uint16)
                cur[xs, ys, zs] = ids[st]
                be_oud = TG.nbt((tx, tz))
            uit = np.where(R[:, None, :], nieuw, cur)
            be = {k: v for k, v in be_oud.items() if not R[k[0], k[2]]}
            for (x, y, z), n in W.be.items():
                lx, lz = x - tx * 64, z - tz * 64
                if 0 <= lx < 64 and 0 <= lz < 64 and R[lx, lz] and "sign" in W.pal[uit[lx, y, lz]]:
                    be[(lx, y, lz)] = n
            zelfde = np.array_equal(uit, cur) and set(be) == set(be_oud)
            if zelfde:
                continue
            geschreven.append((tx, tz))
            if droog:
                continue
            xs, ys, zs = np.nonzero(uit)
            ids = uit[xs, ys, zs]
            gebruikt, inv = np.unique(ids, return_inverse=True)
            palette = [BK.splits(W.pal[i]) for i in gebruikt]
            nbtsnel.schrijf(p, (64, 320, 64), palette, xs.astype(np.int32), ys.astype(np.int32), zs.astype(np.int32), inv.astype(np.int32),
                            be or None)
    return geschreven


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--droog", action="store_true")
    ap.add_argument("--geen-pass", action="store_true")
    a = ap.parse_args()
    t0 = time.time()
    land_tegels()
    W = laad_venster(LAND)
    log(f"land loaded ({time.time() - t0:.0f} s), palette {len(W.pal)}")
    W.R2 = regio(W)
    W.hl, W.holte = hal_lucht(W)
    import hal_5_bouw as B
    W.opaak = opaak
    B.bouw(W)
    log(f"light pass: {W.notities.get('lichtpas')}")
    log(f"built ({time.time() - t0:.0f} s)")
    dicht(W)
    uithollen(W)
    geschreven = schrijf(W, a.droog)
    log(f"{len(geschreven)} tiles {'would change' if a.droog else 'written'}: {geschreven}")
    os.makedirs(os.path.dirname(ROUTE), exist_ok=True)
    np.savez_compressed(ROUTE, route=np.array(W.route, np.int32).reshape(-1, 3))
    B.schrijf_plekken(W, PLEKKEN, a.droog)
    with open(LOG, "w", encoding="utf-8") as f:
        f.write(";".join(f"{x},{z}" for x, z in geschreven))
    if not a.droog and not a.geen_pass and geschreven:
        alleen = ";".join(f"{x},{z}" for x, z in geschreven)
        for script in ("verbind.py", "vrijpad.py"):
            log("pass", script)
            subprocess.run([sys.executable, os.path.join(VR, script), "--alleen", alleen], check=False)
    log(f"klaar in {time.time() - t0:.0f} s")


if __name__ == "__main__":
    main()
