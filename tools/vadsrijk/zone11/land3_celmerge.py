"""Zone 11 land3: cell merge of conflicting map tiles after `git merge 126-z11`: ring III's columns (land3's mask) from our side (:2),
every other column from theirs (:3), block entities likewise. Then `git add` the tile.

python tools/vadsrijk/zone11/land3_celmerge.py
"""
import os
import subprocess
import sys
import tempfile

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
import land3_basis as LB  # noqa: E402


def main():
    import verbind as VB
    import nbtsnel
    rel = subprocess.run(["git", "diff", "--name-only", "--diff-filter=U"], cwd=LB.ROOT, capture_output=True, text=True).stdout.split()
    tegels = [p for p in rel if p.startswith(LB.TEGELREL) and p.endswith(".nbt")]
    import plan11 as PL
    pp = PL.laad()
    px, pz = int(pp["x0"]), int(pp["z0"])
    ring = pp["ring"][LB.X0 - px:LB.X0 - px + LB.NX, LB.Z0 - pz:LB.Z0 - pz + LB.NZ]
    M = LB.eigen_masker() & (ring == 3)          # (the gate-3 columns of ring IV: theirs, land4 builds the stair there)
    tmp = tempfile.mkdtemp()
    for p in tegels:
        naam = os.path.basename(p)
        tx, tz = (int(q) for q in naam[2:-4].split("_"))
        kanten = {}
        for st, k in ((2, "ons"), (3, "hun")):
            d = os.path.join(tmp, k)
            os.makedirs(d, exist_ok=True)
            open(os.path.join(d, naam), "wb").write(subprocess.run(["git", "show", f":{st}:{p}"], cwd=LB.ROOT, capture_output=True).stdout)
            kanten[k] = VB._Tegels(d)
        ons, hun = kanten["ons"], kanten["hun"]
        a, b = ons.dicht((tx, tz)), hun.dicht((tx, tz))
        i0, k0 = tx * 64 - LB.X0, tz * 64 - LB.Z0
        m = np.zeros((64, 64), bool)
        if 0 <= i0 < LB.NX and 0 <= k0 < LB.NZ:
            m = M[i0:i0 + 64, k0:k0 + 64]
        pal = list(hun.pal)
        idx = {s: i for i, s in enumerate(pal)}
        lut = np.array([idx.setdefault(s, len(idx)) for s in ons.pal], np.int64)
        pal = [None] * len(idx)
        for s, i in idx.items():
            pal[i] = s
        vol = b.astype(np.int64)
        m3 = np.broadcast_to(m[:, None, :], vol.shape)
        vol[m3] = lut[a.astype(np.int64)][m3]
        be = {k: v for k, v in hun.nbt((tx, tz)).items() if not m[k[0], k[2]]}
        be.update({k: v for k, v in ons.nbt((tx, tz)).items() if m[k[0], k[2]]})
        xs, ys, zs = np.nonzero(vol)
        ids = vol[xs, ys, zs]
        gebruikt, inv = np.unique(ids, return_inverse=True)
        palette = [VB.splits(pal[i]) for i in gebruikt]
        nbtsnel.schrijf(os.path.join(LB.ROOT, p), (64, 320, 64), palette, xs.astype(np.int32), ys.astype(np.int32), zs.astype(np.int32),
                        inv.astype(np.int32), be or None)
        subprocess.run(["git", "add", p], cwd=LB.ROOT)
        print(naam, "ring III columns from ours:", int(m.sum()))


if __name__ == "__main__":
    main()
