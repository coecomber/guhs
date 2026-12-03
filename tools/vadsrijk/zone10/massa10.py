"""Zone 10 mass test (BOUWPLAN10 8.4): bytes of a mountain tile (.nbt and in the map pack) solid vs hollow vs a zone-8 tile.

python tools/vadsrijk/zone10/massa10.py <map with the test tiles>   (prints a table; the pack size is KaartPak's own encoding:
dense y-z-x grid cut to the used layers, 1 or 2 bytes per cell, raw deflate level 9)"""
import os
import sys
import time
import zlib

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
sys.path.insert(0, os.path.join(VR, "audit"))
sys.path.insert(0, HIER)
import tegellezer as TL  # noqa: E402
import basis10 as BA  # noqa: E402


def pakbytes(pal, xs, ys, zs, st):
    g = np.zeros((320, 64, 64), np.int32)
    g[ys, zs, xs] = st + 1
    used = np.nonzero(g.reshape(320, -1).any(1))[0]
    if not len(used):
        return 0
    g = g[used[0]:used[-1] + 1]
    breed = len(pal) + 1 > 255
    raw = g.astype(">u2" if breed else "u1").tobytes()
    d = zlib.compressobj(9, zlib.DEFLATED, -15)
    return len(d.compress(raw) + d.flush())


def meet(pad):
    pal, (xs, ys, zs, st) = TL.lees(pad)
    return os.path.getsize(pad), len(xs), pakbytes(pal, xs, ys, zs, st)


def totaal():
    """pack bytes of every tile maak10 wrote: now vs origin/main (emulated KaartPak encoding)."""
    import subprocess
    import tempfile
    ROOT = os.path.dirname(os.path.dirname(VR))
    log = os.path.join(VR, "_cache", "z10_maak.log")
    tiles = [tuple(int(v) for v in q.split(",")) for q in open(log).read().split(";") if q]
    nu = oud = nbt_nu = nbt_oud = 0
    tmp = tempfile.mkdtemp()
    for tx, tz in tiles:
        rel = f"src/main/resources/data/guhs/structure/vadsrijk/tegels/t_{tx}_{tz}.nbt"
        b, k, pk = meet(os.path.join(ROOT, rel))
        nu, nbt_nu = nu + pk, nbt_nu + b
        data = subprocess.run(["git", "show", "origin/main:" + rel], cwd=ROOT, capture_output=True).stdout
        if data:
            q = os.path.join(tmp, "o.nbt")
            open(q, "wb").write(data)
            b, k, pk = meet(q)
            oud, nbt_oud = oud + pk, nbt_oud + b
    print(f"{len(tiles)} tiles: pack bytes {oud / 1e6:.2f} MB -> {nu / 1e6:.2f} MB (+{(nu - oud) / 1e6:.2f}); "
          f".nbt {nbt_oud / 1e6:.1f} MB -> {nbt_nu / 1e6:.1f} MB")


def main():
    if sys.argv[1] == "--totaal":
        return totaal()
    proef = sys.argv[1]
    rows = []
    for t in ("81,-38", "82,-38", "81,-37", "82,-37"):
        tx, tz = t.split(",")
        rows.append(("committed " + t, meet(os.path.join(BA.TEGELS, f"t_{tx}_{tz}.nbt"))))
        rows.append(("z10 shell " + t, meet(os.path.join(proef, f"t_{tx}_{tz}.nbt"))))
        p = os.path.join(proef, "vol", f"t_{tx}_{tz}.nbt")
        if os.path.exists(p):
            rows.append(("z10 SOLID " + t, meet(p)))
    z8 = [meet(os.path.join(BA.TEGELS, f"t_{x}_{z}.nbt")) for x in range(71, 91) for z in range(-13, 2)
          if os.path.exists(os.path.join(BA.TEGELS, f"t_{x}_{z}.nbt"))]
    a = np.array(z8, float)
    rows.append((f"zone-8 average ({len(z8)})", tuple(a.mean(0).astype(int))))
    rows.append(("zone-8 max", tuple(a.max(0).astype(int))))
    print(f"{'tile':28s} {'nbt bytes':>11s} {'blocks':>10s} {'pack bytes':>11s}")
    for n, (b, k, p) in rows:
        print(f"{n:28s} {b:11d} {k:10d} {p:11d}")


if __name__ == "__main__":
    main()
