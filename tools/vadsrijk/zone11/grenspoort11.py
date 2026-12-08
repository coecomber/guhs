"""Zone 11 land (contract request): free the door slab of De Grenspoort's great doors in the tiles (zone 10, hall 7).

python tools/vadsrijk/zone11/grenspoort11.py [--droog]

The slab = Z10Poort.deur() (frame origin 5653, -2926, heading 162; a 6.5..9.5, b -25..25 by the cell middle, y 90..126): every cell of
it that holds door material (Z10Poort.deurMateriaal: polished deepslate, deepslate tiles, polished blackstone bricks, iron block,
polished blackstone) becomes air, like the cat flap. The per-player barrier row `zone11_grenspoort` (zone10_poort_open) keeps everybody
else out and Z10DecorClient draws the doors per viewer. Idempotent. diff11.py allows exactly these columns.
"""
import math
import os
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
for p in (HIER, VR, os.path.join(VR, "wereld"), os.path.join(VR, "audit"), os.path.join(VR, "zone10")):
    if p not in sys.path:
        sys.path.insert(0, p)

X0, Z0, KOP = 5653, -2926, 162
DA0, DA1, HALF, Y0, Y1 = 6.5, 9.5, 25, 90, 126
DEUR = ("minecraft:polished_deepslate", "minecraft:deepslate_tiles", "minecraft:polished_blackstone_bricks", "minecraft:iron_block",
        "minecraft:polished_blackstone")


def kolommen():
    ux, uz = math.cos(math.radians(KOP)), -math.sin(math.radians(KOP))
    vx, vz = math.cos(math.radians(KOP + 90)), -math.sin(math.radians(KOP + 90))
    uit = []
    for x in range(X0 - 40, X0 + 41):
        for z in range(Z0 - 40, Z0 + 41):
            dx, dz = x + .5 - X0, z + .5 - Z0
            a, b = dx * ux + dz * uz, dx * vx + dz * vz
            if DA0 <= a < DA1 and -HALF <= b < HALF:
                uit.append((x, z))
    return uit


def main():
    import verbind as VB
    import nbtsnel
    import basis10 as BA
    TG = VB._Tegels(BA.TEGELS)
    per = {}
    for (x, z) in kolommen():
        per.setdefault((x // 64, z // 64), []).append((x % 64, z % 64))
    deur_ids = None
    totaal = 0
    for t, cel in sorted(per.items()):
        v = TG.dicht(t)
        if v is None:
            continue
        deur_ids = [i for i, s in enumerate(TG.pal) if s.split("[")[0] in DEUR]
        n = 0
        for (lx, lz) in cel:
            for y in range(Y0, Y1 + 1):
                if int(v[lx, y, lz]) in deur_ids:
                    v[lx, y, lz] = 0
                    n += 1
        totaal += n
        print(f"  t_{t[0]}_{t[1]}: {n} door cells freed")
        if n and "--droog" not in sys.argv:
            extra = {k: raw for k, raw in TG.nbt(t).items() if v[k] != 0}
            TG.schrijf(t, v, extra=extra or None)
            TG.cache.pop(t, None)
    print(f"grenspoort11: {totaal} cells of the great doors' slab are air")


if __name__ == "__main__":
    main()
