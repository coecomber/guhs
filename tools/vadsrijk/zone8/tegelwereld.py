"""Zone 8: the written tiles as one dense block volume (for poi8, loopcheck8, the pictures): Tegels(map, x1, z1, x2, z2) with the fields
of a kit Venster (o, s, v, pal, idx, get), so keuring.py and opname.py work on it. Hollow inside stays air; below the first solid block
of a column that does not matter."""
import os
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
for _p in (os.path.join(HIER, "kit"), HIER, VR):
    if _p not in sys.path:
        sys.path.append(_p)
import verbind as VB  # noqa: E402
import keuring as KE  # noqa: E402


class Tegels:
    def __init__(self, map_, x1=4288, z1=-832, x2=5824, z2=128, y1=0, y2=256):
        TG = VB._Tegels(map_)
        self.o, self.s = (x1, y1, z1), (x2 - x1, y2 - y1, z2 - z1)
        self.v = np.zeros(self.s, np.uint16)
        for tx in range(x1 // 64, (x2 - 1) // 64 + 1):
            for tz in range(z1 // 64, (z2 - 1) // 64 + 1):
                d = TG.dicht((tx, tz))
                TG.cache.clear()
                if d is None:
                    continue
                a, b = max(x1, tx * 64), min(x2, tx * 64 + 64)
                c, e = max(z1, tz * 64), min(z2, tz * 64 + 64)
                self.v[a - x1:b - x1, :, c - z1:e - z1] = d[a - tx * 64:b - tx * 64, y1:y2, c - tz * 64:e - tz * 64]
        self.pal = list(TG.pal)
        self.idx = {s: i for i, s in enumerate(self.pal)}
        self.kl = np.array([KE.klasse(s) for s in self.pal], np.uint8)
        self.ankers, self.figuren, self.vaandels, self.deuren, self.beweging, self.be = {}, [], [], [], [], {}

    def get(self, x, y, z):
        i, j, k = x - self.o[0], y - self.o[1], z - self.o[2]
        if 0 <= i < self.s[0] and 0 <= j < self.s[1] and 0 <= k < self.s[2]:
            return self.pal[self.v[i, j, k]]
        return "minecraft:air"

    def klasse(self, x, y, z):
        i, j, k = x - self.o[0], y - self.o[1], z - self.o[2]
        if 0 <= i < self.s[0] and 0 <= j < self.s[1] and 0 <= k < self.s[2]:
            return int(self.kl[self.v[i, j, k]])
        return KE.PASS

    def stand(self, x, y, z):
        """Feet in this cell: a floor (full block under it, or a slab/stair in the cell) and two free cells."""
        hier, onder = self.klasse(x, y, z), self.klasse(x, y - 1, z)
        if self.klasse(x, y + 1, z) != KE.PASS:
            return False
        if hier == KE.HALF:
            return True
        return hier == KE.PASS and onder in (KE.SOLID, KE.STAIR, KE.HALF)

    def snap(self, p, r, dy):
        x, y, z = p
        if self.stand(x, y, z):
            return (x, y, z)
        best = None
        for dx in range(-r, r + 1):
            for dz in range(-r, r + 1):
                for q in range(-dy, dy + 1):
                    d = dx * dx + dz * dz + q * q * .3
                    if (best is None or d < best[0]) and self.stand(x + dx, y + q, z + dz):
                        best = (d, (x + dx, y + q, z + dz))
        return best[1] if best else None
