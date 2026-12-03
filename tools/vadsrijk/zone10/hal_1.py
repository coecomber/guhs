"""Zone 10 hall slice 1: the foot of De Holle Berg on our side, the gate mouth (poortmond), Onderdak (hall 1, the resistance town)
and gallery 1-2 to De Glimgrot, built on top of the land (BOUWPLAN10 2.1, 2.2, 2.9, 3, 4; VERHAAL10 4.1, 6.1, 7, 13.1).

python tools/vadsrijk/zone10/hal_1.py [--droog] [--geen-pass] [--geen-keur]

Idempotent: it always starts from the land's tiles (hal_1_kit.LAND_COMMIT) and writes only its own columns (hal_1_kit.masker) into
the current tiles. Then: verbind + vrijpad on the written tiles, the walk check (zone8 kit keuring: running only, half steps), a light
check (block light >= 7 on every walked cell, hidden light blocks where the decor is too dark) and the anchors
(src/main/resources/data/guhs/vadsrijk/zone10/plekken/hal1.json).
"""
import argparse
import json
import math
import os
import subprocess
import sys
import time

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
import hal_1_kit as K  # noqa: E402
import hal_1_stad as S  # noqa: E402

PLEKKEN = os.path.join(K.ROOT, "src", "main", "resources", "data", "guhs", "vadsrijk", "zone10", "plekken", "hal1.json")
LIJST = os.path.join(K.VR, "_cache", "hal1_lijsten.json")


def log(*a):
    print(time.strftime("%H:%M:%S"), "hal1", *a, flush=True)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--droog", action="store_true", help="build and check, write nothing")
    ap.add_argument("--geen-pass", action="store_true")
    ap.add_argument("--geen-keur", action="store_true")
    ap.add_argument("--npz", default="", help="also save the built window (v, pal, o) to this .npz (for maps/pictures)")
    a = ap.parse_args()
    t0 = time.time()
    M = K.masker()
    tegels = [t for t in K.alle_tegels() if M[t[0] * K.T - K.X0:(t[0] + 1) * K.T - K.X0, t[1] * K.T - K.Z0:(t[1] + 1) * K.T - K.Z0].any()]
    log("tiles of this slice:", ";".join(f"{x},{z}" for x, z in tegels))
    land = K.land_tegels(K.alle_tegels())
    W, be_land = K.laad_venster(land)
    log("window", W.s, "palette", len(W.pal), f"({time.time() - t0:.0f} s)")
    vast = K.land_massa(W, log)
    hol = (W.v == 0) & vast
    open_ = ~hol
    log("hollow rock inside", int(hol.sum()))
    # the land left a few holes in the skin at the foot (old ground columns next to the mountain): close every skin gap in our columns
    M3 = np.broadcast_to(M[:, None, :], W.s)
    W.spoor()
    K.huid(W, hol, M3 & (W.v == 0) & ~hol, log)
    hol = (W.v == 0) & vast
    B = S.Bouw(W, M, open_, log)
    B.alles()
    gew = W.raak.copy()
    K.huid(W, hol, gew, log)
    n = K.uithollen(W, M3 & W.raak)
    log("hollowed", n)
    B.bloemen_los()
    B.licht_na()
    # outside our columns the window must stay the land's: drop anything drawn there
    buiten = ~M3 & W.raak
    if buiten.any():
        xs, ys, zs = np.nonzero(buiten)
        log("WARNING: drawn outside the slice's columns (dropped):", len(xs), "e.g.", (xs[0] + W.o[0], ys[0] + W.o[1], zs[0] + W.o[2]))
    if a.npz:
        np.savez_compressed(a.npz, v=W.v, pal=np.array(W.pal), o=np.array(W.o), M=M)
        log("window saved", a.npz)
    if not a.geen_keur:
        B.keur()
        if a.npz:
            np.savez_compressed(a.npz.replace(".npz", "_bereik.npz"), n=B.bereikt[0], ok=B.bereikt[1])
    B.schrijf_plekken(PLEKKEN)
    with open(LIJST, "w", encoding="utf-8") as f:
        json.dump(dict(ankers=W.ankers, figuren=W.figuren), f, ensure_ascii=False, indent=1, default=lambda q: q.item() if hasattr(q, "item") else str(q))
    if a.droog:
        log("dry run: nothing written", f"({time.time() - t0:.0f} s)")
        return
    be_nieuw = {k: v for k, v in W.be.items()}
    geschreven = K.schrijf(W, M, be_land, be_nieuw, tegels, log)
    log("written", len(geschreven), "tiles", f"({time.time() - t0:.0f} s)")
    if not a.geen_pass:
        alleen = ";".join(f"{x},{z}" for x, z in tegels)          # all of the slice's tiles (the passes are idempotent)
        for script in ("verbind.py", "vrijpad.py"):
            log("pass", script)
            subprocess.run([sys.executable, os.path.join(K.VR, script), "--alleen", alleen], check=False)
    log(f"done ({time.time() - t0:.0f} s)")


if __name__ == "__main__":
    main()
