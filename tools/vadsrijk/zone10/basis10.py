"""Zone 10/11: the land as it is now (the committed tiles), read once into columns for the plan.

python tools/vadsrijk/zone10/basis10.py [--opnieuw]  -> tools/vadsrijk/_cache/z10_basis.npz

Window: tiles tx 70..108, tz -65..-33 (x 4480..6975, z -4160..-2049), every column:
  grond  first air above the highest ground block (not leaves, logs, plants, snow layers), 0 = no ground (void)
  water  first air above the highest water block above the ground (0 = dry)
  boven  first air above the highest non-air block at all (trees, buildings)
  opp    index into `namen` of the top ground block
The original tiles are read, never written. A second run reads the cache.
"""
import os
import sys
import time

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
ROOT = os.path.dirname(os.path.dirname(VR))
sys.path.insert(0, os.path.join(VR, "audit"))
import tegellezer as TL  # noqa: E402

TEGELS = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "structure", "vadsrijk", "tegels")
CACHE = os.path.join(VR, "_cache", "z10_basis.npz")
TX0, TX1, TZ0, TZ1 = 70, 108, -65, -33          # inclusive
X0, Z0 = TX0 * 64, TZ0 * 64
NX, NZ = (TX1 - TX0 + 1) * 64, (TZ1 - TZ0 + 1) * 64


def soort(naam):
    """0 air, 1 ground, 2 water, 3 growth (not ground)."""
    n = naam.split("[")[0]
    if n in ("minecraft:air", "minecraft:cave_air", "minecraft:void_air", "minecraft:structure_void", "minecraft:barrier", "minecraft:light"):
        return 0
    if n in ("minecraft:water", "minecraft:bubble_column") or "waterlogged=true" in naam and ("seagrass" in n or "kelp" in n):
        return 2
    if n.endswith(("_leaves", "_log", "_wood", "_stem", "_hyphae", "snow", "grass", "fern", "flower", "_sapling", "vine", "vines", "_roots",
                   "_bush", "_tulip", "poppy", "dandelion", "_orchid", "allium", "azure_bluet", "oxeye_daisy", "cornflower", "lily_of_the_valley",
                   "seagrass", "kelp", "kelp_plant", "lily_pad", "sugar_cane", "_carpet", "_petals", "moss_carpet", "dead_bush", "bamboo", "torch",
                   "lantern", "_sign", "_banner", "_fence", "_wall", "_pane", "_bars", "chain", "_button", "_plate", "_door", "_trapdoor",
                   "_slab", "_stairs", "leaf_litter", "glow_lichen", "short_dry_grass", "tall_dry_grass", "firefly_bush", "cactus")):
        return 3
    if n.startswith("guhs:") and any(k in n for k in ("blad", "bloem", "plant", "gras_", "struik", "lamp", "lantaarn", "bord", "hek")):
        return 3
    return 1


def bouw():
    grond = np.zeros((NX, NZ), np.int16)
    water = np.zeros((NX, NZ), np.int16)
    boven = np.zeros((NX, NZ), np.int16)
    opp = np.zeros((NX, NZ), np.int16)
    namen, nidx = ["minecraft:air"], {"minecraft:air": 0}
    t0 = time.time()
    n = 0
    for tx in range(TX0, TX1 + 1):
        for tz in range(TZ0, TZ1 + 1):
            p = os.path.join(TEGELS, f"t_{tx}_{tz}.nbt")
            if not os.path.exists(p):
                continue
            pal, (xs, ys, zs, st) = TL.lees(p)
            ok = (xs >= 0) & (xs < 64) & (zs >= 0) & (zs < 64) & (ys >= 0) & (ys < 320)
            xs, ys, zs, st = xs[ok], ys[ok], zs[ok], st[ok]
            ks = np.array([soort(s) for s in pal], np.int8)
            gid = np.array([nidx.setdefault(s.split("[")[0], len(nidx)) for s in pal], np.int16)
            for s in pal:
                b = s.split("[")[0]
                if len(namen) < len(nidx) and b not in namen:
                    namen.append(b)
            k = ks[st]
            i0, j0 = (tx - TX0) * 64, (tz - TZ0) * 64
            v = np.full((64, 64), -1, np.int32)
            # highest of each kind per column
            for kind, doel in ((1, grond), (2, water)):
                m = k == kind
                v[:] = -1
                np.maximum.at(v, (xs[m], zs[m]), ys[m])
                doel[i0:i0 + 64, j0:j0 + 64] = v + 1
            m = k != 0
            v[:] = -1
            np.maximum.at(v, (xs[m], zs[m]), ys[m])
            boven[i0:i0 + 64, j0:j0 + 64] = v + 1
            # top ground block name
            m = k == 1
            g = grond[i0:i0 + 64, j0:j0 + 64]
            top = m & (ys == g[xs, zs] - 1)
            o = np.zeros((64, 64), np.int16)
            o[xs[top], zs[top]] = gid[st[top]]
            opp[i0:i0 + 64, j0:j0 + 64] = o
            n += 1
    namen = [None] * len(nidx)
    for s, i in nidx.items():
        namen[i] = s
    water = np.where(water > grond, water, 0).astype(np.int16)
    os.makedirs(os.path.dirname(CACHE), exist_ok=True)
    np.savez_compressed(CACHE, grond=grond, water=water, boven=boven, opp=opp, namen=np.array(namen))
    print(f"basis10: {n} tiles in {time.time() - t0:.0f} s -> {CACHE}")


def laad():
    if not os.path.exists(CACHE):
        bouw()
    q = np.load(CACHE)
    return {k: q[k] for k in q}


if __name__ == "__main__":
    if "--opnieuw" in sys.argv or not os.path.exists(CACHE):
        bouw()
    q = laad()
    g = q["grond"]
    print("grond", g.min(), g.max(), "water cols", int((q["water"] > 0).sum()))
