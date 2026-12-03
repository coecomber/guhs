"""Zone 10 hall 2 (slice hal2): the tile diff against git HEAD (or a given commit): changed tiles, and changed cells OUTSIDE my region
(must be 0; verbind may only touch connecting blocks). python tools/vadsrijk/zone10/hal_2_diff.py [commit]"""
import os
import subprocess
import sys
import tempfile

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
sys.path.insert(0, os.path.join(os.path.dirname(HIER), "audit"))
import tegellezer as TL  # noqa: E402
import hal_2 as H  # noqa: E402

ROOT = H.ROOT


def dicht(pad):
    pal, (xs, ys, zs, st) = TL.lees(pad)
    v = np.empty((64, 320, 64), object)
    v[:] = "minecraft:air"
    p = np.array(pal, object)
    v[xs, ys, zs] = p[st]
    return v


def main():
    ref = sys.argv[1] if len(sys.argv) > 1 else "HEAD"
    rel = "src/main/resources/data/guhs/structure/vadsrijk/tegels"
    uit = subprocess.run(["git", "-C", ROOT, "diff", "--name-only", ref, "--", rel], capture_output=True, text=True).stdout.split()
    buiten_tot = 0
    for f in uit:
        t = os.path.basename(f)[2:-4].split("_")
        tx, tz = int(t[0]), int(t[1])
        tmp = tempfile.NamedTemporaryFile(suffix=".nbt", delete=False)
        tmp.write(subprocess.run(["git", "-C", ROOT, "show", f"{ref}:{f}"], capture_output=True).stdout)
        tmp.close()
        a, b = dicht(tmp.name), dicht(os.path.join(ROOT, f))
        os.remove(tmp.name)
        d = a != b
        reg = np.zeros((64, 64), bool)
        for i in range(64):
            for k in range(64):
                x, z = tx * 64 + i, tz * 64 + k
                if H.X0 <= x < H.X1 and H.Z0 <= z < H.Z1:
                    reg[i, k] = H.REGIO[x - H.X0, z - H.Z0]
        buiten = d & ~reg[:, None, :]
        nb = int(buiten.sum())
        buiten_tot += nb
        print(f"t_{tx}_{tz}: {int(d.sum())} cells changed, {nb} outside my region")
        if nb:
            xs, ys, zs = np.nonzero(buiten)
            for j in range(min(4, nb)):
                print("   ", xs[j] + tx * 64, ys[j], zs[j] + tz * 64, a[xs[j], ys[j], zs[j]], "->", b[xs[j], ys[j], zs[j]])
    print(f"hal_2_diff: {len(uit)} tiles changed against {ref}, {buiten_tot} cells outside the hall-2 region")


if __name__ == "__main__":
    main()
