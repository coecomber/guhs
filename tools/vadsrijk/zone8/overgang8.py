"""Zone 8, the transition strip (x 4330..4543, z -832..-64 = mainland tiles tx 67..70, tz -13..-2) and the west rim of the zone box.

From the pink sand of Het Zijdeland over dry ground and heath to the birches and the Hertenbos. Only surface, plants, loose trees and
the three sights along the Saffraanweg (Karavaanhof De Blikken Bultguh, De Zwervende Schildknaap, the first banners); the heights, the
water, the road and the mainland's own spots (signpost, border post, campfire) stay as they are, and x < 4330 stays equal.

  strook(X, Z)         0 grass, 1 pink sand, 2 dry, 3 heath (used by plan8 too: the pattern runs on into the box)
  kolom(X, Z, c, opp, onder)   called by maak_vl.bouw: the surface of the strip
  masker(X, Z)         columns where maak_vl plants nothing
  plak(tx, tz, v, extra, P)    called by maak_vl.bouw: objects, plants, trees
"""
import math
import os
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
for _p in (os.path.join(HIER, "kit"), HIER):
    if _p not in sys.path:
        sys.path.append(_p)
from adapter import vnoise, hash3, glad  # noqa: E402

X1, X2, Z1, Z2 = 4330, 4544, -832, -64
VX1, VX2, VZ1, VZ2 = 4288, 4544, -832, -64                # the strip's tiles
HOF = (4420, -703)
KNAAP = (4490, -672)
OPP = ("guhs:roze_zand", "minecraft:sand", "minecraft:coarse_dirt", "minecraft:rooted_dirt", "minecraft:grass_block", "minecraft:podzol", "minecraft:moss_block")


def t_veld(X, Z):
    n = vnoise(X, Z, 60, 61) * .5 + .5
    n = .6 * n + .28 * (vnoise(X, Z, 20, 62) * .5 + .5) + .12 * (vnoise(X, Z, 7, 63) * .5 + .5)
    return (X - 4385) / (4560 - 4385) * .85 + (n - .5) * .62


def rand(X, Z):
    """How much of the strip's own surface (0 = the mainland's): fades in from x 4330 and from the north edge."""
    return glad(4330, 4372, X + 14 * vnoise(X, Z, 26, 66)) * glad(0, 44, Z + 832 + 16 * vnoise(X, Z, 30, 67)) * (X >= 4330)


def ruw(X, Z):
    """Dither threshold in small patches (not block by block)."""
    return np.clip((vnoise(X, Z, 6, 36) * .5 + .5) * .75 + hash3(X, 0 * X, Z, 34) * .25, 0.02, .98)


def strook(X, Z):
    X, Z = np.asarray(X, float), np.asarray(Z, float)
    t = t_veld(X, Z)
    r = hash3(X, 0 * X, Z, 64)
    roze = t + (r - .5) * .05 < .02
    droog = ~roze & (t + (r - .5) * .06 < .30)
    hei = ~roze & ~droog & (t + (r - .5) * .08 < .55)
    uit = np.where(roze, 1, np.where(droog, 2, np.where(hei, 3, 0)))
    return np.where(X < 4660, uit, 0)


def blok(X, Z, s):
    """Surface block name index (OPP) per column of strip surface s (1..3; 0 = grass)."""
    r = hash3(X, 0 * X, Z, 65)
    v = vnoise(X, Z, 9, 68) * .5 + .5
    q = np.clip((v - .5) * 1.5 + .42 + r * .16, 0, .999)
    droog = np.select([q < .30, q < .48, q < .60, q < .68], [1, 0, 2, 3], 4)
    hei = np.select([q < .26, q < .80, q < .95], [2, 4, 5], 6)
    return np.select([s == 1, s == 2, s == 3], [0, droog, hei], 4)


# ===================================================================================================== into maak_vl.bouw
def kolom(X, Z, c, opp, onder, P):
    """Surface of the strip columns (opp / onder = block id arrays of maak_vl; P = its palette). Returns (opp, onder)."""
    if X.max() < X1 or X.min() > X2 or Z.max() < Z1 or Z.min() > Z2:
        return opp, onder
    m = (X >= X1) & (X < X2) & (Z >= Z1) & (Z < Z2) & (c["soort"] == 0) & (c["w"] < 0) & (c["C"] > 14) & ~c["weg"]
    m &= ruw(X, Z) < rand(X, Z)
    s = strook(X, Z)
    ids = np.array([P(n) for n in OPP], np.uint16)
    onder_ids = np.array([P(n) for n in ("guhs:rozenzandsteen", "minecraft:sandstone", "minecraft:dirt", "minecraft:dirt", "minecraft:dirt", "minecraft:dirt", "minecraft:dirt")], np.uint16)
    b = blok(X, Z, s)
    return np.where(m, ids[b], opp), np.where(m, onder_ids[b], onder)


def masker(X, Z):
    return (X >= X1) & (X < X2) & (Z >= Z1) & (Z < Z2)


_W = None


def venster():
    """The strip as a kit window with everything drawn (built once): (W, full raak mask)."""
    global _W
    if _W is not None:
        return _W
    sys.path.append(os.path.join(VR, "vasteland"))
    import adapter as A
    import plan_vl as PL
    import land_bouw as LB
    import land_groen as LG
    x = np.arange(VX1, VX2) + .5
    z = np.arange(VZ1, VZ2) + .5
    X, Z = np.meshgrid(x, z, indexing="ij")
    c = PL.kolom(X, Z)
    W = A.Venster(VX1, VZ1, VX2, VZ2, 40, 130)
    top = c["h"].astype(int) + 1
    s = np.where((rand(X, Z) > ruw(X, Z)), strook(X, Z), 9)
    ids = np.array([W.id(n) for n in OPP], np.uint16)
    gras = W.id("grass_block[snowy=false]")
    ids[4] = gras
    opp = np.where(s < 9, ids[blok(X, Z, s)], np.where(np.isin(c["opp"], (0,)), gras, W.id("guhs:roze_zand")))
    opp = np.where(c["weg"], W.id("dirt_path"), opp)
    W.vul_kolommen(top, c["w"] >= 0, opp_ids=opp.astype(np.uint16))
    W.spoor()
    R = PL.wegen()
    m = R["wid"] == 0
    p, hp = R["xz"][m].astype(float), R["hp"][m].astype(int)

    def op(xx):
        i = int(np.argmin(np.abs(p[:, 0] - xx)))
        d = p[i + 2] - p[i - 2]
        return p[i], d / np.linalg.norm(d), int(hp[i]) + 1
    q, d, y = op(HOF[0])
    LB.hof(W, HOF[0], HOF[1], y, int(math.floor(q[1])) - 3)
    LB.schildknaap(W, *KNAAP)
    for i, xx in enumerate((4462, 4480, 4500, 4520, 4536)):
        q, d, y = op(xx)
        n = np.array([-d[1], d[0]])
        for zij in (-1, 1):
            a = q + n * zij * 5.4
            if math.hypot(a[0] - KNAAP[0], a[1] - KNAAP[1]) > 10:
                LB.vaandelpaal(W, a[0], a[1], ("hert", "beer", "zwaan")[(i + (zij > 0)) % 3], naar=n)
    # a caravan's camp on the way: a torn banner and a broken wheel on the dry ground
    bezet = W._raak[0].any(axis=1)
    from scipy import ndimage
    ver = ndimage.distance_transform_edt(~bezet)
    vrij = (c["soort"] == 0) & (c["w"] < 0) & (c["weg_d"] > c["weg_hw"] + 4) & (ver > 4) & (c["C"] > 14) & masker(X, Z)
    for (vx, vz) in ((4415, -683), (4322, -725)):
        vrij &= np.hypot(X - vx, Z - vz) > 7
    rng = np.random.RandomState(5)
    n = 0
    for _ in range(1500):
        xx, zz = rng.uniform(4372, 4540), rng.uniform(-826, -70)
        i, k = int(xx - VX1), int(zz - VZ1)
        f = float(np.clip((xx - 4370) / 230, 0, 1))
        t = t_veld(np.array(xx), np.array(zz))
        if not (3 < i < 252 and 4 < k < 763) or not vrij[i, k] or t < .08 or rng.rand() > f ** 1.5 * .55 + .02 or rng.rand() > float(rand(np.array(xx), np.array(zz))):
            continue
        yy = int(top[i, k])
        if not W.leeg(int(xx), yy, math.floor(zz)):
            continue
        LG.berk(W, int(xx), yy, math.floor(zz), int(rng.uniform(6, 10)), rng.uniform(2.0, 3.0), f + rng.uniform(-.22, .22), rng.randint(99))
        n += 1
    # heath, dry bushes, grass
    r, r2 = rng.rand(*X.shape), rng.rand(*X.shape)
    hv = vnoise(X, Z, 26, 71) * .5 + .5
    t = t_veld(X, Z)
    heidek = np.where(hv > .55, .34, .06) * np.clip(1.2 - np.abs(t - .34) / .4, 0, 1)
    ok = vrij & (s != 1) & (s < 9) & (c["weg_d"] > c["weg_hw"] + 1.2)
    b = blok(X, Z, s)
    grond = np.isin(b, (2, 3, 4, 5, 6))
    ii, kk = np.nonzero(ok & (r < heidek + .05))
    for i, k in zip(ii, kk):
        xx, zz, yy = int(i) + VX1, int(k) + VZ1, int(top[i, k])
        if not W.leeg(xx, yy, zz):
            continue
        if not grond[i, k]:
            W.zet(xx, yy, zz, "dead_bush") if r2[i, k] < .25 and b[i, k] in (0, 1) else None
        elif b[i, k] in (2, 3):
            W.zet(xx, yy, zz, "allium" if r2[i, k] < .4 else "dead_bush" if r2[i, k] < .6 else "short_grass")
        else:
            W.zet(xx, yy, zz, "allium" if r2[i, k] < .5 and r[i, k] < heidek[i, k] else "pink_tulip" if r2[i, k] < .58 else "short_grass")
    print("overgang8: %d berken" % n, flush=True)
    raak = W._raak[0]
    _W = (W, raak)
    return _W


def plak(tx, tz, v, extra, P):
    """Pastes the strip's drawn cells into a maak_vl tile volume (hollowed): also the ground right behind what was carved."""
    if not (VX1 // 64 <= tx < VX2 // 64 and VZ1 // 64 <= tz < VZ2 // 64):
        return False
    W, raak = venster()
    i0, k0, j0 = tx * 64 - VX1, tz * 64 - VZ1, W.o[1]
    vv, rr = W.v[i0:i0 + 64, :, k0:k0 + 64], raak[i0:i0 + 64, :, k0:k0 + 64]
    lut = np.array([0 if s == "minecraft:air" else P(s) for s in W.pal], np.uint16)
    naast = np.zeros(rr.shape, bool)
    for as_ in (0, 1, 2):
        a = [slice(None)] * 3
        b = [slice(None)] * 3
        a[as_], b[as_] = slice(1, None), slice(None, -1)
        naast[tuple(a)] |= rr[tuple(b)]
        naast[tuple(b)] |= rr[tuple(a)]
    doel = v[:, j0:j0 + W.s[1], :]
    vul = naast & ~rr & (doel == 0) & (vv != 0)
    doel[vul] = lut[vv[vul]]
    doel[rr] = lut[vv[rr]]
    for (x, y, z), n in W.be.items():
        if x // 64 == tx and z // 64 == tz:
            extra[(x - tx * 64, y, z - tz * 64)] = n
    return bool(rr.any())
