"""Zone 7 seam: the Zijdeland walks up to the Vadswatt canal.

Zone 6's tiles end at world z -1152 with ~38 blocks of open sea north of its coast (land from z ~-1114). Zone 7's dune strip
south of the canal (local z 262..319) ends at z -1153. This pass changes ONLY zone-6 tiles of the north row (tz -18, tx 55..66)
and ONLY open-sea columns there (water from the floor up to y 62, nothing above, no block entities): they become low dunes
of pink sand / sandstone whose height runs smoothly from zone 7's edge (y 63) down to zone 6's coast (62), with a few dry
bushes, so the Zuidweg from the Ophaalbrug meets the Zijdeland on foot. West of x 3566 (the river mouth of the stuwdam) and
east of x 4250 (zone 6's own east coast) the sea is kept. Idempotent (a column that is no longer open sea is skipped).

Run from the project root (after maak7):  python tools/vadsrijk/zone7/naad7.py [--droog]
"""
import argparse
import os
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HIER, ".."))
import overgang as OG  # noqa: E402
import zeenaad as ZN  # noqa: E402

T = 64
TZ = -18
X0, X1 = 3566, 4250          # world x range that gets land
Z_RAND = -1152               # the tile row's north edge (zone 7's tiles start just north of it)


def verwerk(tx, droog=False):
    pad = os.path.join(OG.UIT, f"t_{tx}_{TZ}.nbt")
    if not os.path.exists(pad):
        return 0
    Tg = OG.Tegel(pad)
    vol = Tg.vol
    n_pal = len(Tg.pal)
    water_l = np.array([n == "minecraft:water" for n, _ in Tg.pal] + [False, False])
    leeg_l = np.array([n in OG.VAST_NIET for n, _ in Tg.pal] + [False, True])
    gi = np.where(vol == -2, n_pal, np.where(vol == -1, n_pal + 1, vol))
    isW, isL = water_l[gi], leeg_l[gi]
    ZAND = Tg.id("guhs:roze_zand")
    ZST = Tg.id("minecraft:sandstone")
    GRAS = Tg.id("minecraft:short_grass")
    STRUIK = Tg.id("minecraft:dead_bush")
    n = 0
    for i in range(T):
        x = tx * T + i
        if not (X0 <= x <= X1):
            continue
        # where does zone 6's land start in this column? (the first non-open-sea column going south)
        for k in range(T):
            if Tg.slot[i, k]:
                continue
            z = TZ * T + k
            kolW = isW[i, :, k]
            if not kolW[OG.ZEE - 1]:
                continue
            if not np.all(isL[i, OG.ZEE + 1:OG.ZEE + 30, k]):
                continue
            # land height: 63 at the zone-7 edge, 62 near the zone-6 coast (z ~-1114), soft wobble; fade at the x ends
            t = np.clip((z - Z_RAND) / 38.0, 0, 1)
            rim = min(1.0, (x - X0) / 14.0, (X1 - x) / 14.0)
            h = 63 - t * 1.0 + (ZN.ruis2(np.array([float(x)]), np.array([float(z)]), 18, 77)[0] - 0.5) * 2.0
            h = int(np.floor(OG.ZEE - 3 + (h - (OG.ZEE - 3)) * max(0.0, rim)))
            if h < OG.ZEE:
                continue
            y = OG.ZEE - 1
            while y > 10 and kolW[y]:
                y -= 1
            vol[i, y + 1:h - 2, k] = ZST
            vol[i, max(y + 1, h - 2):h + 1, k] = ZAND
            vol[i, h + 1:OG.ZEE + 1, k] = -1
            hs = ZN.hash01(np.array([float(x)]), np.array([float(z)]), 91)[0]
            if hs < 0.012:
                vol[i, h + 1, k] = STRUIK
            elif hs < 0.03:
                vol[i, h + 1, k] = GRAS
            n += 1
    if n and not droog:
        Tg.schrijf(pad)
    return n


def main(droog=False):
    tot = 0
    for tx in range(X0 // T, X1 // T + 1):
        c = verwerk(tx, droog)
        print(f"naad7: t_{tx}_{TZ}: {c} kolommen land", flush=True)
        tot += c
    print(f"naad7: {tot} kolommen")


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("--droog", action="store_true")
    main(ap.parse_args().droog)
