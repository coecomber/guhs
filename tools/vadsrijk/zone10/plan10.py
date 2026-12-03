"""Zone 10 + 11: the land plan as columns (pure numpy) over the window of basis10 (x 4480..6975, z -4160..-2049).

python tools/vadsrijk/zone10/plan10.py [--opnieuw] [--beeld]   -> tools/vadsrijk/_cache/z10_plan.npz (+ a picture in the cache)

Per column ([x, z] arrays):
  soort  0 = keep the committed tile column, 1 = De Holle Berg (mountain), 2 = Het Keizerrijk ground, 3 = the new river channel
  top    first air of the new land (mountain / zone 11 / channel bed)
  g1     the ground under the mountain (zone 11 design ground on the Keizer side, the real ground elsewhere)
  zone   zone 11 (ground design area), berg (mountain mask), kam (De Grauwe Kammen)
  ceil   highest hollow ceiling (halls + galleries; -1 = none)
The hollows themselves (halls, galleries, ways, river tunnels) are evaluated per tile in maak10.py from vorm10 (cheap, exact).
"""
import math
import os
import sys
import time

import numpy as np
from scipy.ndimage import median_filter, label, binary_dilation

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
sys.path.insert(0, HIER)
sys.path.insert(0, os.path.join(VR, "zone11"))
import basis10 as BA  # noqa: E402
import vorm10 as V  # noqa: E402
import vorm11 as V11  # noqa: E402

CACHE = os.path.join(VR, "_cache", "z10_plan.npz")
X0, Z0, NX, NZ = BA.X0, BA.Z0, BA.NX, BA.NZ


def raster():
    xs = np.arange(NX) + X0 + .5
    zs = np.arange(NZ) + Z0 + .5
    return np.meshgrid(xs, zs, indexing="ij")


def zee_masker(q):
    """sea = no ground tile (ZeeVulling's sea) + water of depth >= 9 connected to it (rivers are 2..6 deep and stay land);
    land = the rest (rivers and inland water count as land)."""
    g, w = q["grond"].astype(int), q["water"].astype(int)
    diep = (w > 0) & (w - g >= 9)
    kern = (g == 0) | diep
    lb, n = label(kern)
    leeg = set(np.unique(lb[g == 0])) - {0}
    zee = np.isin(lb, list(leeg))
    # shallow water touching the sea (beaches) is sea too
    from scipy.ndimage import binary_dilation as bd
    zee |= bd(zee, iterations=4) & (w > 0) & (w - g >= 4)
    return zee


def holle_plafonds(X, Z):
    """highest hollow ceiling per column (halls + galleries), -1 = none."""
    ceil = np.full(X.shape, -1.0)
    for h in V.HALLEN:
        F = V.FR[h["k"]]
        R = max(h["L"], h["B"]) / 2 + 2
        i0, i1 = int(max(0, h["x"] - R - X0)), int(min(NX, h["x"] + R - X0))
        j0, j1 = int(max(0, h["z"] - R - Z0)), int(min(NZ, h["z"] + R - Z0))
        m, vl, c = V.hal(h["k"], X[i0:i1, j0:j1], Z[i0:i1, j0:j1])
        ceil[i0:i1, j0:j1] = np.where(m, np.maximum(ceil[i0:i1, j0:j1], c), ceil[i0:i1, j0:j1])
    for g in V.GAL:
        xa, za = min(g["A"][0], g["B"][0]) - 60, min(g["A"][1], g["B"][1]) - 60
        xb, zb = max(g["A"][0], g["B"][0]) + 60, max(g["A"][1], g["B"][1]) + 60
        i0, i1 = int(max(0, xa - X0)), int(min(NX, xb - X0))
        j0, j1 = int(max(0, za - Z0)), int(min(NZ, zb - Z0))
        m, fl, c = V.galerij(g, X[i0:i1, j0:j1], Z[i0:i1, j0:j1])
        ceil[i0:i1, j0:j1] = np.where(m, np.maximum(ceil[i0:i1, j0:j1], c), ceil[i0:i1, j0:j1])
    return ceil


def bouw():
    t0 = time.time()
    q = BA.laad()
    X, Z = raster()
    g0 = q["grond"].astype(float)
    w0 = q["water"].astype(float)
    zee = zee_masker(q)
    land = ~zee
    opp_h = np.where(g0 > 0, np.maximum(g0, w0), 62)
    g = median_filter(opp_h, 9)
    s, t = V.ridge_s_t(X, Z)
    massief = V.massief(X, Z)
    rivrand = V11.rivier_noordrand(q["water"], zee, X0, Z0)
    zone = V11.zone_masker(X, Z, land, np.zeros_like(massief), t, rivrand, X0)
    top11, r, th, kam = V11.hoogte(X, Z, land, g, zone, None)
    g1 = np.where(zone, top11, g)
    print(f"plan10: zone 11 {int(zone.sum())} columns ({time.time() - t0:.0f} s)", flush=True)
    ceil = holle_plafonds(X, Z)
    top10, M, berg, din, rel = V.berg_top(X, Z, g1, ceil)
    berg |= (ceil > 0)
    print(f"plan10: mountain {int(berg.sum())} columns, top max {top10[berg].max():.1f} ({time.time() - t0:.0f} s)", flush=True)
    soort = np.zeros(X.shape, np.uint8)
    soort[zone] = 2
    soort[berg] = 1
    top = np.where(berg, top10, np.where(zone, top11, g0))
    # the new river channel: from the river's end (x 6380) straight east to the coast
    kan = (X > V11.RIVIER_EIND - 30) & (Z >= V11.RIVIER_OOST_Z[0]) & (Z <= V11.RIVIER_OOST_Z[1]) & land & (soort == 0)
    soort[kan] = 3
    top = np.where(kan, 58, top)
    np.savez_compressed(CACHE, soort=soort, top=top.astype(np.float32), g1=g1.astype(np.float32), zone=zone, berg=berg, kam=kam,
                        ceil=ceil.astype(np.float32), rel=rel.astype(np.float32), din=din.astype(np.float32), zee=zee,
                        rivrand=rivrand.astype(np.float32), r11=r.astype(np.float32), th11=th.astype(np.float32))
    print(f"plan10: klaar in {time.time() - t0:.0f} s -> {CACHE}", flush=True)


def laad():
    if not os.path.exists(CACHE):
        bouw()
    q = np.load(CACHE)
    return {k: q[k] for k in q}


def beeld(pad):
    from PIL import Image, ImageDraw
    p = laad()
    b = BA.laad()
    top = p["top"].astype(float)
    gz, gx = np.gradient(top)
    l = np.clip(1 + (-gx * .5 - gz * .7) * .06, .4, 1.6)
    c = np.clip((top - 50) / 270, 0, 1)
    im = np.stack([c * 230 * l, c * 215 * l, (c * 190 + 30) * l], -1)
    im[p["zee"]] = (30, 60, 120)
    w = (b["water"] > 0) & (p["soort"] == 0)
    im[w] = (50, 100, 200)
    im[p["soort"] == 3] = (50, 100, 200)
    im[(p["soort"] == 2)] *= [1.0, .9, .9]
    im[p["ceil"] > 0] *= [.8, .8, 1.2]
    I = Image.fromarray(np.clip(im, 0, 255).astype(np.uint8).transpose(1, 0, 2))
    d = ImageDraw.Draw(I)
    for h in V.HALLEN:
        d.text((h["x"] - X0, h["z"] - Z0), h["k"], fill=(255, 40, 40))
    for nm, (x, z) in (("ingang", (V.INGANG["x"], V.INGANG["z"])), ("uitgang", (V.UITGANG["x"], V.UITGANG["z"])), ("uitmond", V.DE_UITMOND)):
        d.ellipse([x - X0 - 6, z - Z0 - 6, x - X0 + 6, z - Z0 + 6], outline=(255, 255, 0), width=2)
        d.text((x - X0 + 8, z - Z0), nm, fill=(255, 255, 0))
    I.save(pad)
    print("beeld", pad)


if __name__ == "__main__":
    if "--opnieuw" in sys.argv or not os.path.exists(CACHE):
        bouw()
    if "--beeld" in sys.argv:
        beeld(os.path.join(VR, "_cache", "z10_plan.png"))
