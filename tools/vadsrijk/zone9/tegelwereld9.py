"""Zone 9: the written tiles as one dense block volume (checks, poi9, pictures), with the paper blocks known to the kit's checks."""
import os
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
for _p in (os.path.join(VR, "zone8", "kit"), HIER, VR):
    if _p not in sys.path:
        sys.path.append(_p)
import keuring as KE  # noqa: E402

TEGELS = os.environ.get("Z9_TEGELS") or os.path.abspath(os.path.join(VR, "..", "..", "src", "main", "resources", "data", "guhs", "structure", "vadsrijk", "tegels"))
_kl = KE.klasse


def klasse(s):
    if "vr_z9_" in s:
        n = s.split("[")[0].split("vr_z9_")[1]
        if n in ("papierspriet", "papiertje", "decor", "slotbord", "ezelsoor", "spiegel") or n.startswith(("spel_", "ding_")):      # (no collision)
            return KE.PASS
        if n == "papiergras_sprietplaat":
            return KE.HALF
    if s.startswith("minecraft:sugar_cane"):
        return KE.PASS
    return _kl(s)


KE.klasse = klasse


class Tegels:
    def __init__(self, map_=None, x1=5568, z1=-1664, x2=6336, z2=-832, y1=0, y2=256):
        import verbind as VB
        TG = VB._Tegels(map_ or TEGELS)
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
        self.kl = np.array([KE.klasse(s) for s in self.pal], np.uint8)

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
        hier, onder = self.klasse(x, y, z), self.klasse(x, y - 1, z)
        if self.klasse(x, y + 1, z) != KE.PASS:
            return False
        if hier in (KE.HALF, KE.STAIR):
            return True
        return hier == KE.PASS and onder in (KE.SOLID, KE.STAIR)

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


class Npz:
    """The same out of _cache/z9_wereld.npz (maak9 --npz)."""

    def __init__(self, y1=0, y2=250):
        d = np.load(os.environ.get("Z9_NPZ") or os.path.join(VR, "_cache", "z9_wereld.npz"))
        o = [int(q) for q in d["o"]]
        self.v = d["v"][:, y1 - o[1]:y2 - o[1], :]
        self.pal = [str(q) for q in d["pal"]]
        self.o, self.s = (o[0], y1, o[2]), self.v.shape
        self.kl = np.array([KE.klasse(s) for s in self.pal], np.uint8)

    get, klasse, stand, snap = Tegels.get, Tegels.klasse, Tegels.stand, Tegels.snap
