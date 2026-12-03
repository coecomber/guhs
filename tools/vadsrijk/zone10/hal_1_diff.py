"""Zone 10 hall slice 1: the tile-diff proof. Every changed cell of every changed tile (against a git base, default the land commit)
must lie in this slice's columns (hal_1_kit.masker()); prints per tile the changed cells inside / outside.

python tools/vadsrijk/zone10/hal_1_diff.py [base]
"""
import os
import re
import subprocess
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
import hal_1_kit as K  # noqa: E402


def dicht(raw_pad):
    pal, (xs, ys, zs, st) = K.TL.lees(raw_pad)
    v = np.zeros((64, 320, 64), np.int32)
    v[xs, ys, zs] = st + 1
    return v, ["minecraft:air"] + list(pal)


def main():
    base = sys.argv[1] if len(sys.argv) > 1 else K.LAND_COMMIT
    out = subprocess.run(["git", "diff", "--name-only", base, "--", K.TEGELREL], cwd=K.ROOT, capture_output=True, text=True).stdout.split()
    M = K.masker()
    tmp = os.path.join(K.VR, "_cache", "hal1_diff_base.nbt")
    fout = 0
    for p in out:
        m = re.search(r"t_(-?\d+)_(-?\d+)\.nbt$", p)
        if not m:
            continue
        t = (int(m.group(1)), int(m.group(2)))
        r = subprocess.run(["git", "show", f"{base}:{p}"], cwd=K.ROOT, capture_output=True)
        with open(tmp, "wb") as f:
            f.write(r.stdout)
        a, pa = dicht(tmp)
        b, pb = dicht(os.path.join(K.ROOT, p))
        sa = np.array(pa, object)[a]
        sb = np.array(pb, object)[b]
        ver = sa != sb
        i0, k0 = t[0] * 64 - K.X0, t[1] * 64 - K.Z0
        if 0 <= i0 < M.shape[0] and 0 <= k0 < M.shape[1]:
            mt = M[i0:i0 + 64, k0:k0 + 64]
        else:
            mt = np.zeros((64, 64), bool)
        buiten = ver & ~mt[:, None, :]
        nb = int(buiten.sum())
        fout += nb
        msg = f"t_{t[0]}_{t[1]}: {int(ver.sum())} cells changed, outside the slice: {nb}"
        if nb:
            xs, ys, zs = np.nonzero(buiten)
            msg += f" e.g. ({xs[0] + t[0] * 64}, {ys[0]}, {zs[0] + t[1] * 64}) {sa[xs[0], ys[0], zs[0]]} -> {sb[xs[0], ys[0], zs[0]]}"
        print(msg)
    os.remove(tmp) if os.path.exists(tmp) else None
    print("hal_1_diff:", "OK: only the slice's columns changed" if not fout else f"{fout} cells outside the slice's columns")
    return 1 if fout else 0


if __name__ == "__main__":
    sys.exit(main())
