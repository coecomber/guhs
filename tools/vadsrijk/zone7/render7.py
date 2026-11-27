"""Check renders of the BUILT zone-7 map (the local world maak7 saved in tools/vadsrijk/_cache/z7/wereld.npz), with the concept
kit's camera (opname), to compare with the approved concept finals in renders-vadswatt/. One process, light (960x540, ss 1).

    python tools/vadsrijk/zone7/render7.py skyline|brug|vogel|platteland [groot]
Writes MineScapeStory/renders-vadswatt/ingame_check/<shot>.png. Coordinates are LOCAL (Centrale = 0, 0).
"""
import os
import sys
import time

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
sys.path.insert(1, os.path.join(HIER, "kit"))
sys.path.append(os.path.join(HIER, ".."))
CACHE = os.path.join(HIER, "..", "_cache")

import hoogkit  # noqa: E402,F401
import schemerkit as SK  # noqa: E402
import opname as O  # noqa: E402
import vpalet as VP  # noqa: E402

Y0 = 64
GROOT = "groot" in sys.argv
BREED, HOOG = (1600, 900) if GROOT else (960, 540)
O.R.WATER = (74, 150, 150)
O.R.GRASS = (132, 196, 96)
O.R.FOLIAGE = (110, 180, 80)
O.EMISSIVE |= VP.GLOEI
SK.EMISSIVE |= VP.GLOEI
GOUD = dict(O.GOUDEN_UUR, zon=(-0.80, 0.30, 0.45), zenit=(116, 126, 210), horizon=(255, 192, 182))


def venster(x1, y1, z1, x2, y2, z2):
    d = np.load(os.path.join(CACHE, "z7", "wereld.npz"))
    b = d["b"]
    v = d["v"]
    i0, i1 = int(x1 - b[0]), int(x2 - b[0])
    k0, k1 = int(z1 - b[2]), int(z2 - b[2])
    j0, j1 = int(y1 - b[1]), int(y2 - b[1])
    i0, k0, j0 = max(0, i0), max(0, k0), max(0, j0)
    i1, k1, j1 = min(v.shape[0], i1), min(v.shape[2], k1), min(v.shape[1], j1)
    W = SK.Wereld(b[0] + i0, b[1] + j0, b[2] + k0, b[0] + i1, b[1] + j1, b[2] + k1, 1.0)
    W.v[...] = v[i0:i1, j0:j1, k0:k1]
    del v
    W.pal = [str(s) for s in d["pal"]]
    W.idx = {s: i for i, s in enumerate(W.pal)}
    W.fix_connections = lambda: None
    return W


def schiet(W, naam, pos, kijk, fov, **kw):
    O.OUT = os.path.abspath(os.path.join(HIER, "..", "..", "..", "..", "renders-vadswatt", "ingame_check"))
    os.makedirs(O.OUT, exist_ok=True)
    kw.setdefault("wolken", False)
    kw.setdefault("zon_px", 1.4)
    return O.opname(W, naam, pos, kijk, fov=fov, breed=BREED, hoog=HOOG, ss=1, licht=GOUD, schaduw=True, **kw)


SHOTS = {
    "skyline": lambda: schiet(venster(-260, 52, -270, 260, 230, 320), "z7_skyline_duinen", (-150, Y0 + 50, 316), (8, Y0 + 34, 10), 58,
                              nevel=(0.18, 1100), zon_box=(-260, 52, -270, 260, 230, 320), gloed=0.8),
    "brug": lambda: schiet(venster(-120, 52, 150, 120, 150, 320), "z7_ophaalbrug", (-60, Y0 + 20, 312), (0, Y0 + 22, 232), 58,
                           nevel=(0.2, 500), zon_box=(-120, 52, 150, 120, 150, 320), gloed=0.8),
    "vogel": lambda: schiet(venster(-280, 40, -280, 280, 230, 320), "z7_vogelvlucht", (250, Y0 + 210, 300), (-5, Y0 + 10, -15), 56,
                            nevel=(0.1, 1400), zon_box=(-280, 40, -280, 280, 230, 320), gloed=1.0),
    "haven": lambda: schiet(venster(-40, 40, -576, 160, 140, -470), "z7_noordhaven", (122, Y0 + 20, -574), (20, Y0 + 10, -540), 70,
                            nevel=(0.12, 600), zon_box=(-40, 40, -576, 160, 140, -470), gloed=0.8),
    "platteland": lambda: schiet(venster(120, 40, -560, 600, 175, -100), "z7_platteland", (300, Y0 + 62, -110), (345, Y0 + 6, -390), 62,
                                 nevel=(0.2, 700), zon_box=(120, 40, -560, 600, 175, -100), gloed=0.9),
}

if __name__ == "__main__":
    for n in [a for a in sys.argv[1:] if a in SHOTS]:
        t = time.time()
        p = SHOTS[n]()
        print(n, "klaar", f"{time.time() - t:.0f} s", p, flush=True)
