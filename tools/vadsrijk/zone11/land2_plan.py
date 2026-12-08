"""Zone 11 land II (slice land2): where things may stand. Masks over ring II from the land's plan (plan11) and the pipes' track
(_cache/z11_leidingen.json), and a small packer: every structure gets a free rectangle (not on the pipe's footprint, its ramps or
crossing stairs, not on a lane, on flat paving at y 100, inside ring II), near the spot the design asks for.
"""
import json
import math
import os
import sys

import numpy as np
from scipy.ndimage import distance_transform_edt as edt

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
sys.path.insert(0, HIER)
import plan11 as PL  # noqa: E402
import vorm11 as V  # noqa: E402

P = PL.laad()
X0, Z0 = int(P["x0"]), int(P["z0"])
RING, MINE, KL, H = P["ring"], P["mine"], P["kl"], P["H"]
EIGEN = (RING == 2) & MINE                     # our columns
# ... minus Muur 1 within 40 blocks of its gate (De Ringvingerpoort and its wall are land1's there: Z11_LANDEN_BRIEF "Your area";
# the inner half of the wall is ring 2 by vorm11.ring_van): the wall band (+ the pipe collars) within 40 of gate 1
_I, _K = np.meshgrid(np.arange(RING.shape[0]) + X0, np.arange(RING.shape[1]) + Z0, indexing="ij")
_r, _th = V.polair(_I, _K)
(_px, _pz), _ = V.poort(1)
LAND1_POORT = (np.hypot(_I - _px, _K - _pz) <= 40) & (np.abs(_r - V.muur_r(_th, 1)) <= V.MUUR[1]["d"] / 2 + 5)
EIGEN &= ~LAND1_POORT
del _I, _K, _r, _th
LEID = json.load(open(os.path.join(VR, "_cache", "z11_leidingen.json")))
LAND = json.load(open(os.path.join(os.path.dirname(os.path.dirname(VR)), "src", "main", "resources", "data", "guhs", "vadsrijk", "zone11",
                                   "plekken", "land.json"), encoding="utf-8"))

# the box of ring II (plan indices)
_ii, _kk = np.nonzero(EIGEN)
BX0, BX1, BZ0, BZ1 = int(_ii.min()) + X0, int(_ii.max()) + X0, int(_kk.min()) + Z0, int(_kk.max()) + Z0


def eigen(x, z):
    i, k = int(x) - X0, int(z) - Z0
    return 0 <= i < EIGEN.shape[0] and 0 <= k < EIGEN.shape[1] and bool(EIGEN[i, k])


def kol_tegel(tx, tz):
    """64 x 64 mask of our columns in tile (tx, tz)."""
    i0, k0 = tx * 64 - X0, tz * 64 - Z0
    out = np.zeros((64, 64), bool)
    a0, a1 = max(i0, 0), min(i0 + 64, EIGEN.shape[0])
    b0, b1 = max(k0, 0), min(k0 + 64, EIGEN.shape[1])
    if a0 < a1 and b0 < b1:
        out[a0 - i0:a1 - i0, b0 - k0:b1 - k0] = EIGEN[a0:a1, b0:b1]
    return out


def tegels():
    out = []
    for tx in range(BX0 // 64, BX1 // 64 + 1):
        for tz in range(BZ0 // 64, BZ1 // 64 + 1):
            if kol_tegel(tx, tz).any():
                out.append((tx, tz))
    return out


# ------------------------------------------------------------------ the pipes in ring II (all rail cells, densified)
def _dicht(rail):
    pts = []
    for a, b in zip(rail[:-1], rail[1:]):
        n = max(1, int(math.hypot(b[0] - a[0], b[2] - a[2])))
        if n > 12:                    # a gap = a wall: no pipe between
            pts.append(a)
            continue
        for q in range(n):
            pts.append([a[0] + (b[0] - a[0]) * q / n, a[1] + (b[1] - a[1]) * q / n, a[2] + (b[2] - a[2]) * q / n])
    pts.append(rail[-1])
    return np.array(pts, float)


PIJP = {k: _dicht(v["rail"]) for k, v in LEID.items()}
_win = (slice(BX0 - X0 - 40, BX1 - X0 + 41), slice(BZ0 - Z0 - 40, BZ1 - Z0 + 41))
_vx0, _vz0 = BX0 - 40, BZ0 - 40
_shape = (BX1 - BX0 + 81, BZ1 - BZ0 + 81)
_m = np.ones(_shape, bool)
for pts in PIJP.values():
    for x, y, z in pts:
        i, k = int(round(x)) - _vx0, int(round(z)) - _vz0
        if 0 <= i < _shape[0] and 0 <= k < _shape[1]:
            _m[i, k] = False
PIJP_D = edt(_m)                     # horizontal distance to a pipe's axis
_m = np.ones(_shape, bool)
OPRIT = []
for k_, v in LAND["leidingen"].items():
    for e in v.get("trappen", []) + v.get("hellingen", []):
        OPRIT.append((e[0], e[1], e[2], e[3]))
        i, k = e[1] - _vx0, e[3] - _vz0
        if 0 <= i < _shape[0] and 0 <= k < _shape[1]:
            _m[i, k] = False
OPRIT_D = edt(_m)
_sub = lambda a: a[_win[0], _win[1]] if a.ndim == 2 else a
VLAK = (EIGEN & (KL == PL.KL["gordel"]) & (H == 100.0))[_win[0], _win[1]]
LAAN = (EIGEN & (KL == PL.KL["laan"]))[_win[0], _win[1]]
LAAN_D = edt(~LAAN)
MUUR_D = edt(~(MINE & (KL == PL.KL["muur"]))[_win[0], _win[1]])


def _staand():
    """cells (over the window) where the land's tiles already have something standing on the paving (y 100..103: trestles, ramps,
    crossing stairs, the return portal, wall feet): from the BASIS tiles, cached."""
    pad = os.path.join(VR, "_cache", "z11_land2_staand.npz")
    if os.path.exists(pad):
        return np.load(pad)["m"]
    import land2_kit as K
    m = np.zeros(_shape, bool)
    for tx in range(_vx0 // 64, (_vx0 + _shape[0]) // 64 + 1):
        for tz in range(_vz0 // 64, (_vz0 + _shape[1]) // 64 + 1):
            v = K.BRON.dicht(tx, tz)
            if v is None:
                continue
            st = (v[:, 100:104, :] != 0).any(axis=1)
            a0, b0 = tx * 64 - _vx0, tz * 64 - _vz0
            i0, k0 = max(a0, 0), max(b0, 0)
            i1, k1 = min(a0 + 64, _shape[0]), min(b0 + 64, _shape[1])
            if i0 < i1 and k0 < k1:
                m[i0:i1, k0:k1] = st[i0 - a0:i1 - a0, k0 - b0:k1 - b0]
    np.savez_compressed(pad, m=m)
    return m


STAAND = _staand()
STAAND_D = edt(~STAAND)
VRIJ = VLAK & (PIJP_D > 5.5) & (OPRIT_D > 6) & (LAAN_D > 1.5) & (MUUR_D > 3) & (STAAND_D > 2.5)
BEZET = np.zeros(_shape, bool)


def pijp_d(x, z):
    i, k = int(x) - _vx0, int(z) - _vz0
    return float(PIJP_D[i, k]) if 0 <= i < _shape[0] and 0 <= k < _shape[1] else 99.0


def laan_d(x, z):
    i, k = int(x) - _vx0, int(z) - _vz0
    return float(LAAN_D[i, k]) if 0 <= i < _shape[0] and 0 <= k < _shape[1] else 99.0


def vlak(x, z):
    i, k = int(x) - _vx0, int(z) - _vz0
    return 0 <= i < _shape[0] and 0 <= k < _shape[1] and bool(VLAK[i, k])


def vrij_rect(x0, z0, x1, z1, marge=0):
    i0, i1, k0, k1 = x0 - marge - _vx0, x1 + marge - _vx0 + 1, z0 - marge - _vz0, z1 + marge - _vz0 + 1
    if i0 < 0 or k0 < 0 or i1 > _shape[0] or k1 > _shape[1]:
        return False
    return bool(VRIJ[i0:i1, k0:k1].all() and not BEZET[i0:i1, k0:k1].any())


def bezet(x0, z0, x1, z1, marge=1):
    BEZET[x0 - marge - _vx0:x1 + marge - _vx0 + 1, z0 - marge - _vz0:z1 + marge - _vz0 + 1] = True


def zoek(cx, cz, w, d, hoek=None, afstand=0, rmax=60, marge=1, vrij_extra=None):
    """the free w x d rectangle (x0, z0, x1, z1) whose centre is nearest to the wanted spot (hoek/afstand from (cx, cz), 0 = east,
    90 = north), searched in rings; reserves it (+ marge). None if nothing fits within rmax."""
    if hoek is not None:
        wx, wz = cx + afstand * math.cos(math.radians(hoek)), cz - afstand * math.sin(math.radians(hoek))
    else:
        wx, wz = cx, cz
    best = None
    for r in range(0, rmax + 1):
        kand = []
        for a in range(-r, r + 1):
            for b in (-r, r) if abs(a) != r else range(-r, r + 1):
                kand.append((int(round(wx)) + a, int(round(wz)) + b))
        kand.sort(key=lambda q: (q[0] - wx) ** 2 + (q[1] - wz) ** 2)
        for (mx, mz) in kand:
            x0, z0 = mx - w // 2, mz - d // 2
            x1, z1 = x0 + w - 1, z0 + d - 1
            if vrij_rect(x0, z0, x1, z1, marge) and (vrij_extra is None or vrij_extra(x0, z0, x1, z1)):
                best = (x0, z0, x1, z1)
                break
        if best:
            break
    if best:
        bezet(*best, marge=marge)
    return best


def vrije_vloer(cx, cz, rmax=20, voor=None):
    """the nearest single free floor cell (stand y 100) to (cx, cz) that is not reserved; reserves 1 cell."""
    for r in range(0, rmax + 1):
        for a in range(-r, r + 1):
            for b in (-r, r) if abs(a) != r else range(-r, r + 1):
                x, z = cx + a, cz + b
                i, k = x - _vx0, z - _vz0
                if 0 <= i < _shape[0] and 0 <= k < _shape[1] and VLAK[i, k] and not BEZET[i, k] and PIJP_D[i, k] > 3.5:
                    if voor is None or voor(x, z):
                        BEZET[i, k] = True
                        return x, z
    return None
