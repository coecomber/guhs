"""Zone 11 land: which Keizerrijk columns did the zone-10 slices build on AFTER the zone-10 land slice (hall 7's square, ...)?
Those columns are never rewritten by maak11 (rerun-safe: only zone-11 columns are written).

python tools/vadsrijk/zone11/bescherm11.py   -> tools/vadsrijk/_cache/z11_bescherm.npz (mask over the plan10 window)

Compares every tile in the zone-11 range that changed between the zone-10 land commit (ae8d73721) and the zone-11 base
(3886d0b47) column by column (git show into a temp dir; the worktree is not touched)."""
import os
import subprocess
import sys
import tempfile

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
ROOT = os.path.dirname(os.path.dirname(VR))
sys.path.insert(0, os.path.join(VR, "zone10"))
sys.path.insert(0, os.path.join(VR, "audit"))
import basis10 as BA  # noqa: E402
import tegellezer as TL  # noqa: E402

LAND10, BASIS = "ae8d73721", "3886d0b47"
REL = "src/main/resources/data/guhs/structure/vadsrijk/tegels"
CACHE = os.path.join(VR, "_cache", "z11_bescherm.npz")


def dicht(pad, pal_idx):
    palette, (xs, ys, zs, st) = TL.lees(pad)
    ids = np.array([pal_idx.setdefault(s, len(pal_idx)) for s in palette], np.int32)
    v = np.zeros((64, 320, 64), np.int32)
    ok = (xs >= 0) & (xs < 64) & (ys >= 0) & (ys < 320) & (zs >= 0) & (zs < 64)
    v[xs[ok], ys[ok], zs[ok]] = ids[st[ok]]
    return v


def bouw():
    namen = subprocess.run(["git", "diff", "--name-only", LAND10, BASIS, "--", REL], cwd=ROOT, capture_output=True, text=True).stdout.split()
    mask = np.zeros((BA.NX, BA.NZ), bool)
    pal = {"minecraft:air": 0}
    tmp = tempfile.mkdtemp()
    n = 0
    for nm in namen:
        b = os.path.basename(nm)[2:-4]
        tx, tz = (int(v) for v in b.split("_"))
        if tx < 84:
            continue
        p0 = os.path.join(tmp, "a.nbt")
        with open(p0, "wb") as f:
            f.write(subprocess.run(["git", "show", f"{LAND10}:{nm}"], cwd=ROOT, capture_output=True).stdout)
        a = dicht(p0, pal)
        c = dicht(os.path.join(ROOT, nm), pal) if os.path.exists(os.path.join(ROOT, nm)) else np.zeros_like(a)
        d = (a != c).any(1)
        i0, j0 = tx * 64 - BA.X0, tz * 64 - BA.Z0
        mask[i0:i0 + 64, j0:j0 + 64] |= d
        n += int(d.sum())
        print(f"  t_{tx}_{tz}: {int(d.sum())} columns changed by zone-10 slices")
    np.savez_compressed(CACHE, bescherm=mask)
    print(f"bescherm11: {n} columns -> {CACHE}")


def laad():
    if not os.path.exists(CACHE):
        bouw()
    return np.load(CACHE)["bescherm"]


if __name__ == "__main__":
    bouw()
