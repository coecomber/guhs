"""Zone 10, hall 3 Dieptal (slice hal3): the tiles of the hall as one dense block volume, read from the LAND's tiles (commit BASIS), so every
run of hal_3.py starts from the same ground (idempotent) and only writes what differs from the land.

The land's tiles are hollow shells: rock behind the skin is AIR (void). `Vol.open_lucht()` floods the real hall air from known points; every
other air cell is rock void. Whatever we carve into the rock gets a new skin from `Vol.huid()` (rock palette of maak10 for Dieptal).
"""
import os
import subprocess
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
ROOT = os.path.abspath(os.path.join(VR, "..", ".."))
for _p in (HIER, VR, os.path.join(VR, "audit"), os.path.join(VR, "wereld")):
    if _p not in sys.path:
        sys.path.insert(0, _p)
import tegellezer as TL  # noqa: E402

BASIS = "ae8d73721"                       # 125-z10 after the land merge: the ground we build on
TEGELPAD = "src/main/resources/data/guhs/structure/vadsrijk/tegels"
TEGELS = os.path.join(ROOT, *TEGELPAD.split("/"))
CACHE = os.path.join(VR, "_cache", "hal3_basis")
T, HOOG = 64, 320
# the hall-3 box (world): the hall oval + 10, gallery 3-5, the Lichtschacht and De Platte Top
X1, X2 = 5016, 5272
Z1, Z2 = -3136, -2776
Y1, Y2 = 0, 320


def tegels():
    return [(tx, tz) for tx in range(X1 // T, (X2 - 1) // T + 1) for tz in range(Z1 // T, (Z2 - 1) // T + 1)]


def basis_pad(t):
    """the land's version of tile t (extracted once from git into the cache)."""
    os.makedirs(CACHE, exist_ok=True)
    p = os.path.join(CACHE, f"t_{t[0]}_{t[1]}.nbt")
    if not os.path.exists(p):
        data = subprocess.run(["git", "-C", ROOT, "show", f"{BASIS}:{TEGELPAD}/t_{t[0]}_{t[1]}.nbt"], capture_output=True, check=True).stdout
        with open(p + ".tmp", "wb") as f:
            f.write(data)
        os.replace(p + ".tmp", p)
    return p


def naam(s):
    s = s.strip()
    if ":" not in s.split("[")[0]:
        s = "minecraft:" + s
    return s


class Vol:
    def __init__(self, bron="basis"):
        self.o = (X1, Y1, Z1)
        self.s = (X2 - X1, Y2 - Y1, Z2 - Z1)
        self.v = np.zeros(self.s, np.uint16)
        self.pal = ["minecraft:air"]
        self.idx = {"minecraft:air": 0}
        self.be = {}                      # (x, y, z) world -> block-entity nbt (dict or raw bytes)
        for t in tegels():
            p = basis_pad(t) if bron == "basis" else os.path.join(TEGELS, f"t_{t[0]}_{t[1]}.nbt")
            if not os.path.exists(p):
                continue
            tp, (xs, ys, zs, st) = TL.lees(p)
            ids = np.array([self.id(q) for q in tp], np.uint16)
            wx, wz = xs + t[0] * T - X1, zs + t[1] * T - Z1
            ok = (xs >= 0) & (xs < T) & (zs >= 0) & (zs < T) & (ys >= Y1) & (ys < Y2) & (wx >= 0) & (wx < self.s[0]) & (wz >= 0) & (wz < self.s[2])
            self.v[wx[ok], ys[ok] - Y1, wz[ok]] = ids[st[ok]]
        self.gebouwd = np.zeros(self.s, bool)
        self.basis = None

    # ------------------------------------------------------------------ palette, access
    def id(self, s):
        s = naam(s)
        i = self.idx.get(s)
        if i is None:
            i = self.idx[s] = len(self.pal)
            self.pal.append(s)
        return i

    def binnen(self, x, y, z):
        return X1 <= x < X2 and Y1 <= y < Y2 and Z1 <= z < Z2

    def get(self, x, y, z):
        if not self.binnen(x, y, z):
            return "minecraft:air"
        return self.pal[self.v[x - X1, y - Y1, z - Z1]]

    def zet(self, x, y, z, s, be=None):
        x, y, z = int(round(x)), int(round(y)), int(round(z))
        if not self.binnen(x, y, z):
            return
        i = s if isinstance(s, (int, np.integer)) else self.id(s)
        self.v[x - X1, y - Y1, z - Z1] = i
        self.gebouwd[x - X1, y - Y1, z - Z1] = True
        if be is not None:
            self.be[(x, y, z)] = be
        else:
            self.be.pop((x, y, z), None)

    def vul(self, x1, y1, z1, x2, y2, z2, s):
        xa, xb = sorted((int(x1), int(x2)))
        ya, yb = sorted((int(y1), int(y2)))
        za, zb = sorted((int(z1), int(z2)))
        xa, xb = max(xa, X1), min(xb, X2 - 1)
        ya, yb = max(ya, Y1), min(yb, Y2 - 1)
        za, zb = max(za, Z1), min(zb, Z2 - 1)
        if xa > xb or ya > yb or za > zb:
            return
        i = self.id(s)
        self.v[xa - X1:xb - X1 + 1, ya - Y1:yb - Y1 + 1, za - Z1:zb - Z1 + 1] = i
        self.gebouwd[xa - X1:xb - X1 + 1, ya - Y1:yb - Y1 + 1, za - Z1:zb - Z1 + 1] = True
        for k in [k for k in self.be if xa <= k[0] <= xb and ya <= k[1] <= yb and za <= k[2] <= zb]:
            del self.be[k]

    def lucht(self, x, y, z):
        return self.get(x, y, z) in ("minecraft:air", "minecraft:cave_air")

    # ------------------------------------------------------------------ open air vs rock void
    def open_lucht(self, zaden):
        """mask of the air connected (6-way) to the seed points (world x, y, z): the hall's real air. Everything else that is air is void."""
        from scipy.ndimage import label
        lucht = self.v == 0
        lab, n = label(lucht)
        keep = set()
        for (x, y, z) in zaden:
            if self.binnen(x, y, z):
                q = lab[x - X1, y - Y1, z - Z1]
                if q:
                    keep.add(int(q))
        self.open = np.isin(lab, list(keep))
        self.leegte = lucht & ~self.open
        return self.open

    def hoogte(self, x, z, y_van, y_tot=0):
        """highest y in [y_tot, y_van] whose block is not air (or None)."""
        for y in range(int(y_van), int(y_tot) - 1, -1):
            if not self.lucht(x, y, z):
                return y
        return None
