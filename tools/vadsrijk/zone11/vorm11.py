"""Zone 11 Het Keizerrijk: the ground forms (pure numpy), from the approved renders (renders-keizerrijk/_bron/zl.py, variant B
"Gebogen ringen", RENDERS_KEIZERRIJK.md): land I y 88-98 (De Grauwe Kammen up to ~175), land II flat y 100, land III terraces of
3 (104-126), land IV steps of 2 (128-150), De Lege Schaal (centre 6380, -3640, radius 120, rim 150, floor 70), the coast, the
river as the south border.

Changes against the render (land slice):
- the south border follows the REAL river (zl.rivier_z lay ~50 blocks north of it); east of its end (x 6380) the river runs on
  as a new channel straight east to the coast (z -2490..-2478), so the zone is closed by water;
- De Grauwe Kammen are cliffs, not hills: a plateau with vertical walls (>= 30 high) so nobody walks round Muur 1 over them;
- the plain in front of De Grenspoort is level at y 90 (radius 70) and meets the gate.
"""
import math
import os
import sys

import numpy as np
from scipy.ndimage import gaussian_filter, distance_transform_edt as edt, binary_dilation, label

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(os.path.dirname(HIER), "zone10"))
from ruis10 import ruis, sm, vnoise  # noqa: E402

C = (6380, -3640)
R_SCHAAL = 120
R_MUUR = [620, 440, 290, 150]
RINGEN = [  # (n, gate name, angle (0 = east, 90 = north), passage width, height)
    (1, "De Ringvingerpoort", 222, 17, 15),
    (2, "De Wijsvingerpoort", 246, 17, 19),
    (3, "De Lange-Vingerpoort", 204, 17, 25),
    (4, "De Duimpoort", 228, 18, 26),
]
MUUR = {1: dict(h=22, d=8), 2: dict(h=26, d=8), 3: dict(h=32, d=10)}
BURCHT = dict(r0=118, r1=156, yb=146, yt=212)
GRENSPOORT = (5653, -2926, 90)
RIVIER_EIND = 6380            # the real river ends here; east of it the new channel
RIVIER_OOST_Z = (-2490, -2477)  # the new channel (north bank, south bank)


def polair(x, z):
    dx, dz = np.asarray(x, float) - C[0], np.asarray(z, float) - C[1]
    return np.hypot(dx, dz), np.degrees(np.arctan2(-dz, dx)) % 360


def P(r, th):
    return C[0] + r * math.cos(math.radians(th)), C[1] - r * math.sin(math.radians(th))


def wiebel(th, n):
    t = np.radians(th)
    return (9 * np.sin(3 * t + n) + 6 * np.sin(5 * t + 2 * n) + 4 * np.sin(9 * t + .5 * n)) * (1.0 if n < 4 else 0.0)


def muur_r(th, n):
    return R_MUUR[n - 1] + wiebel(th, n)


def poort(n):
    th = RINGEN[n - 1][2]
    return P(float(muur_r(th, n)), th), th


def ontwerp(X, Z, kam_mask=True):
    """the designed height (first air) of the four lands + the bowl, before the coast and the blend."""
    r, th = polair(X, Z)
    rm = [muur_r(th, n) for n in (1, 2, 3, 4)]
    n1 = ruis(X, Z, 160, 7, 4)
    n2 = ruis(X, Z, 40, 9, 3)
    land1 = 91 + 9 * n1 + 2.5 * n2
    land2 = 100 + 0 * n2
    q3 = np.clip((rm[1] - r) / np.maximum(rm[1] - rm[2], 1), 0, 1)
    land3 = 104 + np.floor(q3 * 22 / 3) * 3
    q4 = np.clip((rm[2] - r) / np.maximum(rm[2] - rm[3], 1), 0, 1)
    land4 = 128 + np.floor(q4 * 22 / 2) * 2
    top = np.where(r > rm[0], land1, np.where(r > rm[1], land2, np.where(r > rm[2], land3, np.where(r > rm[3], land4, 150.0))))
    top = np.where((r > rm[0]) & (r < rm[0] + 40), land2 + (land1 - land2) * sm(rm[0], rm[0] + 40, r), top)
    rr = np.clip(r / R_SCHAAL, 0, 1)
    kom = 150 - 80 * (1 - rr ** 2.2) ** .55
    top = np.where(r < R_SCHAAL, kom, top)
    return top, r, th, n2


def kammen(X, Z):
    """De Grauwe Kammen (north-west, x < ~5950, z < ~-3370): (mask, plateau height). A rugged plateau with vertical walls
    (>= 30 high above land I), so nobody walks round Muur 1 over them."""
    w1 = X + 45 * vnoise(X, Z, 120, 23) + 18 * vnoise(X, Z, 30, 26) < 5950
    w2 = Z + 45 * vnoise(X, Z, 120, 24) + 18 * vnoise(X, Z, 30, 27) < -3370
    m = w1 & w2
    hh = 132 + 34 * np.clip(ruis(X, Z, 70, 21, 4) + .35, 0, 1.2) + 9 * vnoise(X, Z, 12, 25)
    return m, hh


def rivier_noordrand(water, sea, X0, Z0):
    """per x (array over the window) the north edge z of the main river (south border of zone 11), smoothed."""
    nx, nz = water.shape
    rand = np.full(nx, np.nan)
    zz = np.arange(nz) + Z0
    band = (zz > -2800) & (zz < -2400)
    rivier = (water > 0) & ~sea
    for i in range(nx):
        k = np.nonzero(rivier[i] & band)[0]
        if len(k):
            rand[i] = zz[k.min()]
    xs = np.arange(nx) + X0
    ok = np.isfinite(rand)
    rand = np.interp(xs, xs[ok], rand[ok])
    rand = np.where(xs > RIVIER_EIND, RIVIER_OOST_Z[0], rand)
    return gaussian_filter(rand, 6)


def zone_masker(X, Z, land, massief, t_as, rivrand, X0):
    """zone 11 = land on the Keizer side of the mountain axis (incl. under the massif: the mountain stands on it), north of the river."""
    rz = rivrand[(X[:, 0] - X0).astype(int)][:, None]
    zone = land & ~binary_dilation(massief, iterations=6) & (t_as > 0) & (Z < rz - 4) & (X > 4700)
    lb, n = label(zone)
    if n > 1:
        cnt = np.bincount(lb.ravel())
        cnt[0] = 0
        zone = lb == cnt.argmax()
    return zone


def hoogte(X, Z, land, grond, zone, berg_m):
    """-> top11 (float, first air) over the window: designed land inside `zone`, blended over 18 blocks into the real ground."""
    top, r, th, n2 = ontwerp(X, Z)
    km, kh = kammen(X, Z)
    top = np.where(km & (r > muur_r(th, 1)), kh, top)
    # the coast: cliffs near the castle (north-east), elsewhere a low shore
    kust = edt(land)
    ruw = 63 + kust * (.55 + 1.6 * sm(500, 260, r)) + 2 * n2
    top = np.where(zone & ~km, np.minimum(top, np.maximum(ruw, 63.5)), top)
    # the plain in front of De Grenspoort: level y 90 within 70
    gx, gz, gy = GRENSPOORT
    dg = np.hypot(X - gx, Z - gz)
    top = np.where(dg < 70, gy, np.where(dg < 110, gy + (top - gy) * sm(70, 110, dg), top))
    zd = edt(zone)
    blend = sm(0, 18, zd)
    echt = np.where(land, np.maximum(grond, 63.5), np.minimum(grond, 61))
    out = np.where(zone, echt + (top - echt) * blend, echt)
    # keep the terraces, steps and bowl crisp (no blend inside land II..IV)
    inner = zone & (zd > 20) & (r < muur_r(th, 1) - 8)
    out = np.where(inner, top, out)
    # De Grauwe Kammen keep their walls even near the zone edge (towards the mountain)
    out = np.where(zone & km & (zd > 18), top, out)
    return out, r, th, km
