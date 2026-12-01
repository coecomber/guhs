"""De Berenkuil (Orde van de Beer): three brick terraces round a harbour, the giant bear lighthouse, the bear-head keep, a chain bridge.

From renders-ridders/_bron/beer.py variant b (beer_b.png), on real blocks and finished inside. Fixed world coordinates, centre (4850, -70):
  terrein(X, Z, h, water)   the land the castle needs (bay, harbour bowl, plateau): for plan8, BEFORE the castle is drawn
  bouw(W, x, y, z)          draws everything (+ anchors z8_beer_*, z8_katrol_*, z8_bastion_*, ...); x, y, z only move it as a whole
Heights (feet): jetties 65, quay 66, middle terrace 80, upper terrace 92, upper town 104, bridge 92 (sags to 84), wall walk 113 (town) and 109
(arms). Standalone (pictures + checks): python burcht_beer.py [foto] [tegels]
"""
import math
import os
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HIER, "kit"))
import adapter as A  # noqa: E402
import rvorm as F  # noqa: E402
import rbouw as B  # noqa: E402
import binnen as N  # noqa: E402
from adapter import Mix, hash3, vnoise, glad  # noqa: E402
from rvorm import RODE_STEEN as RS, trap, plaat, stam, luik, lantaarn, PI  # noqa: E402

RAND = Mix(("cut_sandstone", 45), ("smooth_sandstone", 40), ("sandstone", 15), seed=2)
DAK = Mix(("guhs:dakpan_kersrood", 70), ("red_nether_bricks", 12), ("bricks", 18), seed=6)
VL = ((178, 34, 34), (246, 196, 70))
GLAS = "brown_stained_glass"
PLEIN = Mix(("granite", 4), ("cobblestone", 4), ("polished_granite", 2), ("bricks", 2), ("packed_mud", 2), ("andesite", 2), seed=8, vlek=3)
VLOER = Mix(("granite", 2), ("polished_granite", 3), ("bricks", 2), seed=3)
PLANK = Mix(("spruce_planks", 4), ("dark_oak_planks", 1), seed=3)
MIDDEN = (4850, 104, -70)
CX, CZ = 4850, -12
Y0 = 104
DOOS = (4715, -200, 4985, 130)                          # x1, z1, x2, z2 of everything bouw() touches
TERRAS = ((37, 48, 66), (48, 58, 80), (58, 69, 92))
BOVEN = [(CX - 92, -60), (CX - 88, -100), (CX - 64, -140), (CX - 20, -158), (CX + 24, -158), (CX + 66, -138), (CX + 90, -100), (CX + 94, -60)]
POORT = (CX + 2, -158)
KEEP = (CX, -108)
BAST = {-1: (CX - 60, 34), 1: (CX + 60, 34)}
HUIZEN = {66: [(-168, "vis", 2), (-150, "woon", 1), (-133, "vis", 1), (-112, "woon", 2), (-92, "herberg", 2), (-22, "vis", 2), (-6, "woon", 1)],
          80: [(-175, "woon", 1), (-160, "bakker", 2), (-62, "woon", 2), (-45, "woon", 1), (-28, "smid", 1), (-10, "woon", 2)],
          92: [(-176, "woon", 2), (-160, "woon", 1), (-143, "woon", 2), (-38, "woon", 2), (-21, "honing", 1), (-4, "woon", 2)]}   # terrace -> (angle, role, storeys)
BEERV = (CX, CZ - 2)                                    # the giant bear


# ================================================================================================ land
def terrein(X, Z, h, water):
    """X, Z = block middles, h = stand height (first free y, float), water = mask. Returns (h, water, rots): rots = cliff columns.
    Only changes a box of about 4560..5040 x -370..130 (bay + approach hill); outside it h and water come back untouched."""
    h, water = np.array(h, float), np.array(water, bool)
    h_voor0, w_voor = h.copy(), water.copy()
    # the bay: ~60-100 blocks of land dug out, frayed, open to the real sea in the south
    n = 10 * vnoise(X, Z, 46, 5) + 5 * vnoise(X, Z, 15, 6)
    s = (np.hypot((X - 4850) / 150, (Z - 64) / 96) - 1) * 115 + n          # < 0 = sea
    baai = s < 0
    # the approach hill on the land side (long slope to the north)
    d = np.hypot((X - 4850) / 98, (Z + 118) / 48)
    q = (d - 1) * 73 + 7 * vnoise(X, Z, 60, 17)
    f = (1 - glad(0, 190, q)) * glad(4650, 4725, X) * (1 - glad(5010, 5060, X))
    heuvel = np.maximum(h, h + (103.6 - h) * f)
    k = glad(-2, 46, s) * np.where(water, 0, 1)
    h = np.where(water | baai, h, 63.2 + (np.maximum(heuvel, h) - 63.2) * np.where(f > 0, k, 1))
    h = np.where(~water & ~baai & (s < 46) & (f <= 0), np.minimum(h, 63.2 + (h - 63.2) * glad(-2, 30, s)), h)
    h = np.where(baai, np.minimum(h, 61.4 - np.clip(-s * .22, 0, 7)), h)
    water = water | baai
    h_voor = h.copy()
    # the plateau of the upper town
    dx, dz = X - 4850, Z + 92
    t = np.arctan2(dz, dx)
    rng = np.random.RandomState(8)
    qq = 1 + sum(.08 * rng.uniform(-1, 1) * np.sin((j + 2) * t + rng.uniform(0, 6.3)) for j in range(5))
    dd = ((np.abs(dx) / (106 * qq)) ** 2.6 + (np.abs(dz) / (74 * qq)) ** 2.6) ** (1 / 2.6)
    ss = (dd - 1) * 90 + 2.2 * vnoise(X, Z, 9, 11) + 1.2 * vnoise(X, Z, 4, 12)
    fp = 1 - glad(0, 5, ss)
    h = np.where(fp > 0, np.maximum(h, h + (Y0 - h) * fp), h)
    water &= ~(fp > .4)
    rots = (ss > -2.5) & (ss < 6) & (Z > -120)
    fin = glad(96, 103, np.abs(dx)) * (1 - glad(-72, -66, Z)) * glad(-190, -170, Z)       # no fin of rock beside the walls
    h = h + (np.minimum(h, np.maximum(h_voor, 64)) - h) * fin
    h = np.where(np.abs(h - Y0) < .75, Y0, h)
    # the harbour bowl
    dx, dz = X - CX, Z - CZ
    kom = (np.hypot(dx, dz) < 46) | ((dz > 0) & (np.abs(dx) < 33 + dz * .4) & (Z < 90))
    h = np.where(kom, np.minimum(h, 57), h)
    water |= kom
    if h.ndim == 2 and min(h.shape) > 2:                      # steep hillsides are rock, not a stack of dirt steps
        gx, gz = np.gradient(h)
        rots |= (np.maximum(np.abs(gx), np.abs(gz)) > .78 + .25 * vnoise(X, Z, 9, 33)) & (f > .02) & ~water
    buiten = (X < 4540) | (X > 5060) | (Z < -380) | (Z > 128)
    h = np.where(buiten, h_voor0, h)
    water = np.where(buiten, w_voor, water)
    return h, water, rots & ~buiten


def klif(W, doos, diep=2):
    """Bare stone/dirt of cliffs (exposed sides) becomes the striped rock of the render."""
    b = W.box(doos[0], 48, doos[1], doos[2], 120, doos[3])
    sl, x, y, z = b
    v = W.v[sl]
    doel = np.isin(v, [W.id("stone"), W.id("dirt")])
    open_ = (v == 0) | (v == W.id(A.WATER))
    bij = np.zeros_like(open_)
    for q in range(1, diep + 1):
        bij[q:] |= open_[:-q]
        bij[:-q] |= open_[q:]
        bij[:, :, q:] |= open_[:, :, :-q]
        bij[:, :, :-q] |= open_[:, :, q:]
    m = doel & bij
    if m.any():
        W.put(sl, m, F.ROTS_BAND, x, y, z)


def P(r, hk):
    a = math.radians(hk)
    return CX + r * math.cos(a), CZ + r * math.sin(a)


# ================================================================================================ the keep
def keep_prof(r=17, h=42):
    return [r * (1 + .16 * math.sin(PI * min(1, k / h * 1.05)) ** 1.1) + 2.0 * max(0, 1 - k / 6.0) ** 1.4 for k in range(h)]


def berenkeep(W, cx, cz, y, r, h, gezicht=90):
    """De Dikke Toren: bulging round keep with bear ears, snout and eyes (looks in direction gezicht); hollow."""
    prof = keep_prof(r, h)
    W.omw(cx, cz, y, [max(0.1, p - 2.5) for p in prof], None)
    W.omw(cx, cz, y, prof, RS, hol=3)
    for t in (.30, .62):
        W.omw(cx, cz, y + int(h * t), [prof[int(h * t)] + .6], RAND, hol=1.8)
    W.omw(cx, cz, y + h - 1, [prof[-1]], PLANK)
    rk = prof[-1]
    F.kraag(W, cx, cz, rk, y + h - 2, RAND, uit=2, h=2)
    W.omw(cx, cz, y + h, [rk + 2] * 5, RS, hol=2.2)
    W.omw(cx, cz, y + h + 4, [rk + 2], RAND)
    F.kantelen(W, cx, cz, rk + 2.4, y + h + 5, RAND)
    F.ramen(W, cx, cz, rk + 2, y + h + 1, 2, 18, .1, GLAS)
    for i, t in enumerate((.18, .46, .78)):
        k = int(h * t)
        for j in range(11):                                  # no windows where the face is
            w_ = .25 + .3 * i + j * 2 * PI / 11
            af = abs((math.degrees(w_) - gezicht + 180) % 360 - 180)
            if af > (9 if i == 0 else 22 if i == 1 else 55):
                F.ramen(W, cx, cz, prof[k], y + k, 3, 1, w_, GLAS, RAND)
    a = math.radians(gezicht)
    f = np.array([math.cos(a), 0, math.sin(a)])
    s = np.array([-f[2], 0, f[0]])
    W.omw(cx, cz, y + h + 5, F.dakprof(rk - 1.2, int(r * .95), 1.15), DAK, hol=2)
    top = y + h + 5 + int(r * .95)
    for q in (-1, 1):
        e = np.array([cx, y + h + 6.5, cz]) + s * q * (rk + .6) - f * 1.5
        W.omw(e[0], e[2], y + h - 3, [2.0, 3.0, 4.0] + [4.6] * 4, RS, keep=True)
        W.bol(e[0], e[1] + 1.5, e[2], 5.4, Mix(("brown_terracotta", 2), ("bricks", 5), seed=3), ry=6.2)
        W.bol(e[0] + f[0] * 2.6, e[1] + 1.8, e[2] + f[2] * 2.6, 3.6, "guhs:pastelbaksteen_perzik", ry=4.0)
        F.vlaggenstok(W, e[0], e[1] + 7.5, e[2], 4, VL, w=3)
    ym = y + int(h * .70)
    rr = prof[int(h * .7)]
    for q in (-1, 1):
        c_ = np.array([cx, 0, cz]) + (f * math.cos(.50) + s * q * math.sin(.50)) * (rr + .2)
        W.bol(c_[0], ym + 3, c_[2], 2.6, RAND)
        W.bol(c_[0] + f[0] * .8, ym + 3, c_[2] + f[2] * .8, 2.2, "black_stained_glass")
        W.bol(c_[0] + f[0] * 1.8, ym + 3.8, c_[2] + f[2] * 1.8, 1.0, "white_concrete")
    m = np.array([cx, 0, cz]) + f * (rr + .5)
    W.bol(m[0], ym - 4, m[2], 4.6, Mix(("guhs:pastelbaksteen_perzik", 3), ("terracotta", 1), seed=4), ry=3.6)
    n = m + f * 4.0
    W.bol(n[0], ym - 2.6, n[2], 1.8, "black_concrete", ry=1.3)
    for q in (-1, 1):
        W.buis([m + f * 4.4 + (0, ym - 4.6, 0), m + f * 4.0 + s * q * 1.5 + (0, ym - 5.6, 0), m + f * 3.2 + s * q * 3.2 + (0, ym - 4.6, 0)], .55, "black_terracotta")
    # keep the inside clear of ears, snout and eyes
    W.omw(cx, cz, y, [max(.1, p - 3) for p in prof[:-1]], None)
    W.omw(cx, cz, y + h, [rk - .2] * 4, None)
    for q in (-80, 80, 180):
        F.vaandel_toren(W, cx, cz, rr + .4, y + int(h * .72), gezicht + q, 5, 13, "beer", lang=True)
    F.vlaggenstok(W, cx, top - .5, cz, 7, VL, w=5, hh=2.4)
    return top, prof


def keep_binnen(W, top, prof):
    cx, cz = KEEP
    y = Y0
    binr = lambda yy: (prof[min(max(int(yy) - y, 0), 41)] - 3.0) if yy < y + 41 else (14.0 if yy < y + 42 else 16.8)
    FL = [(y, "zaal"), (y + 14, "slaap"), (y + 26, "kop"), (y + 42, "zolder")]
    W.omw(cx, cz, y - 1, [16.5], Mix(("polished_granite", 3), ("smooth_sandstone", 2), seed=5))
    W.omw(cx, cz, y - 1, [9.5], "guhs:tegel_visgraat" if A.bestaat("guhs:tegel_visgraat") else "polished_granite", hol=1)
    for (yy, _) in FL[1:3]:
        W.omw(cx, cz, yy - 1, [binr(yy - 1) + .6], PLANK)
        W.omw(cx, cz, yy - 2, [binr(yy - 2) + .6], stam("stripped_spruce_log", "x"), hol=1.4)
        for q in (-9, -3, 3, 9):
            W.vul(cx - 13, yy - 2, cz + q, cx + 12, yy - 2, cz + q, stam("stripped_dark_oak_log", "x"), keep=True)
        W.vorm(cx - 20, yy - 2, cz - 20, cx + 20, yy - 2, cz + 20, lambda X, Y, Z: np.hypot(X - cx, Z - cz) > binr(yy) + .5, None) if False else None
    # the flights along the wall, one railing on the open side
    kw = dict(mat="spruce_planks", pl=plaat("spruce"), leuning="spruce_fence", r1fn=lambda yy: binr(yy) + .3)
    TR = [(y, y + 14, 120, 275, 11.5), (y + 14, y + 26, 290, 425, 11.5), (y + 26, y + 42, 80, 255, 11.5)]
    for (ya, yb, a0, a1, r0) in TR:
        N.ring_trap(W, cx, cz, r0, 17.2, ya, yb, a0, a1, **kw)
        N.gat_rand(W, cx, cz, r0, yb, a0 + (a1 - a0) * .62, a1 - 2, "spruce_fence")
    # attic -> roof walk: an inner spiral
    W.omw(cx, cz, y + 46, [13], PLANK, keep=True)
    N.ring_trap(W, cx, cz, 5.5, 8.2, y + 42, y + 47, 270, 375, "spruce_planks", plaat("spruce"), leuning="spruce_fence")
    W.omw(cx, cz, y + 47, [10.5, 9.8, 9.0], None)
    N.gat_rand(W, cx, cz, 5.5, y + 47, 330, 372, "spruce_fence")
    for g in (15, 195):                                     # dormers out to the roof walk
        a = math.radians(g)
        c, s = math.cos(a), math.sin(a)
        W.vorm(cx - 18, y + 46, cz - 18, cx + 18, y + 50, cz + 18, lambda X, Y, Z: ((X - cx) * c + (Z - cz) * s > 8) & ((X - cx) * c + (Z - cz) * s < 16.6) & (np.abs(-(X - cx) * s + (Z - cz) * c) < 2.6) & (Y > y + 47), RS)
        W.vorm(cx - 18, y + 47, cz - 18, cx + 18, y + 49, cz + 18, lambda X, Y, Z: ((X - cx) * c + (Z - cz) * s > 6) & ((X - cx) * c + (Z - cz) * s < 17.4) & (np.abs(-(X - cx) * s + (Z - cz) * c) < 1.1), None)
        W.vorm(cx - 18, y + 46, cz - 18, cx + 18, y + 46, cz + 18, lambda X, Y, Z: ((X - cx) * c + (Z - cz) * s > 6) & ((X - cx) * c + (Z - cz) * s < 17.4) & (np.abs(-(X - cx) * s + (Z - cz) * c) < 1.1), "smooth_sandstone")
    # ---- the great hall: south door, throne, curved feast tables, two hearths
    for (g, br, hg) in ((90, 5, 6),):
        F.poort(W, cx + .5, cz + 17, y, 90, br, hg, 12)
        W.vul(cx - 2, y - 1, cz + 12, cx + 2, y - 1, cz + 23, "polished_granite")
        for q in (-3, 3):
            W.vul(cx + q, y, cz + 20, cx + q, y + 6, cz + 20, stam("stripped_dark_oak_log"))
    zt = cz - 10
    W.vul(cx - 4, y, zt - 2, cx + 4, y, zt + 1, "smooth_sandstone")
    for a in range(cx - 4, cx + 5):
        W.zet(a, y, zt + 2, trap("smooth_sandstone", "north"))
    W.vul(cx - 2, y + 1, zt - 2, cx + 2, y + 5, zt - 2, "red_wool")
    W.vul(cx - 1, y + 1, zt - 2, cx + 1, y + 6, zt - 2, "gold_block")
    W.vul(cx - 1, y + 1, zt - 2, cx + 1, y + 5, zt - 2, "red_wool")
    for a in (-1, 0, 1):
        W.zet(cx + a, y + 1, zt - 1, trap("dark_oak", "north"))
    W.zet(cx - 2, y + 1, zt - 1, trap("dark_oak", "east", "top"))
    W.zet(cx + 2, y + 1, zt - 1, trap("dark_oak", "west", "top"))
    for q in (-1, 1):
        F.vaandel(W, cx + q * 6, y + 10, zt - 2, 0, 5, 9, "beer")
        W.vul(cx + q * 6 - 2, y + 10, zt - 2, cx + q * 6 + 2, y + 10, zt - 2, stam("stripped_dark_oak_log", "x"))
        N.kroon(W, cx + q * 6, y + 11, zt - 2, 0, "dark_oak_fence", "dark_oak_fence")
        N.haard(W, cx + q * 10, y, cz - 4, "west" if q > 0 else "east", "bricks", 5)
    eten = ("cake[bites=0]", N.KANDEL, "pumpkin", "guhs:gatenkaas", None, "honeycomb_block", None, "melon")
    for q in (-1, 1):                                       # two long tables towards the throne
        N.tafel(W, cx + q * 5, y, cz - 5, 11, "z", "dark_oak", True, eten, seed=q + 4)
    N.tafel(W, cx - 2, y, zt + 4 - 1, 5, "x", "dark_oak", False, eten, seed=9) if False else None
    W.vul(cx - 1, y, cz - 6, cx + 1, y, cz + 12, "red_carpet", keep=True)
    for (a, b) in ((-6, 2), (6, 2), (0, -2), (0, 6)):
        N.luchter(W, cx + a, y + 11, cz + b, 4, 2)
    N.ring_wand(W, cx, cz, 15.6, y, "herberg", 4, [(55, 125), (125, 280), (245, 300)], .5)
    for i, g in enumerate((-35, 215)):                      # own banners: on the hall's wall
        a = math.radians(g)
        for r in np.arange(16.8, 12, -.25):
            px, pz = math.floor(cx + .5 + r * math.cos(a)), math.floor(cz + .5 + r * math.sin(a))
            if W.leeg(px, y + 5, pz) and W.leeg(px, y + 4, pz):
                W.anker("z8_vaandel_beer_%d" % (i + 3), px, y + 5, pz, 90 if i == 0 else 270, "eigen vaandel, wand van de grote zaal (hangt, geen staplek)")
                break
    W.anker("z8_beer_zaal", cx, y, cz + 6, 180, "grote zaal in de berenkop-donjon (z8_bram op z8_bram_plek)")
    W.anker("z8_bram_plek", cx, y, zt + 4, 0, "Hertog Bolle Bram, voor zijn troon")
    W.anker("z8_bertus_plek", cx + 3, y, cz + 6, 90, "Oom Bertus, naast (half onder) de oosttafel")
    W.anker("z8_beer_ketel_boven", cx - 3, y, cz + 9, 180, "waar de reuzenketel aankomt (z8_be3)")
    # ---- first floor: the knights' dormitory (bed niches like spokes)
    y1 = y + 14
    for i, g in enumerate((90, 120, 150, 180, 210, 240)):
        a = math.radians(g)
        x_, z_ = cx + 11.5 * math.cos(a), cz + 11.5 * math.sin(a)
        f = "east" if abs(math.cos(a)) > abs(math.sin(a)) and math.cos(a) > 0 else "west" if abs(math.cos(a)) > abs(math.sin(a)) else "south" if math.sin(a) > 0 else "north"
        dx, dz = F.RICHT[f]
        N.bed(W, math.floor(x_) - dx, y1, math.floor(z_) - dz, f, ("red", "yellow", "brown")[i % 3])
        sx, sz = F.RICHT[N.LOOP[f]]
        N.zet_meubel(W, math.floor(x_) + sx, y1, math.floor(z_) + sz, "lantern+barrel" if i % 2 else "candle+spruce_planks")
    N.tafel(W, cx - 1, y1, cz, 4, "x", "spruce", True, (N.KANDEL, None, "cake[bites=1]"), seed=3)
    for (a, b) in [(p, r) for p in range(-7, 8) for r in range(-6, 7)]:
        if math.hypot(a, b) < 6.6:
            W.zet(cx + a, y1, cz + b, "red_carpet" if math.hypot(a, b) > 5.4 else ("yellow_carpet" if (a + b) % 4 == 0 else "red_carpet"), keep=True)
    for i, g in enumerate((105, 135, 165, 195, 225)):          # wardrobes and screens between the beds
        a = math.radians(g)
        for r in (11.2, 12.2, 13.2):
            px, pz = math.floor(cx + .5 + r * math.cos(a)), math.floor(cz + .5 + r * math.sin(a))
            if W.leeg(px, y1, pz):
                W.zet(px, y1, pz, "spruce_planks" if r > 11.5 else N.VAT)
                W.zet(px, y1 + 1, pz, "bookshelf" if r > 11.5 else lantaarn())
    for i, (a, b, m) in enumerate(((4, 8, "lantern+barrel"), (6, 7, "loom[facing=north]"), (2, 9, "target"), (8, 4, "bookshelf"), (8, 3, "bookshelf"), (9, 2, "cake[bites=3]+barrel"), (8, -2, "water_cauldron[level=3]"), (8, -1, "composter[level=2]"))):
        N.zet_meubel(W, cx + a, y1, cz + b, m)
    for q in (-1, 1):
        F.vaandel(W, cx + q * 4, y1 + 9, cz - 11, 0, 5, 8, "beer")
        W.vul(cx + q * 4 - 2, y1 + 9, cz - 11, cx + q * 4 + 2, y1 + 9, cz - 11, stam("stripped_dark_oak_log", "x"))
        N.kroon(W, cx + q * 4, y1 + 10, cz - 11, 0, "dark_oak_fence", "dark_oak_fence")
    for (a, b) in ((-5, 4), (5, -4), (0, 0)):
        N.luchter(W, cx + a, y1 + 9, cz + b, 3, 1)
    W.anker("z8_beer_slaapzaal", cx + 3, y1, cz + 4, 180, "slaapzaal van de ridders (1e verdieping)")
    # ---- second floor: inside the bear's head: Bram's room, behind the eyes
    y2 = y + 26
    W.vul(cx - 2, y2, cz - 7, cx + 2, y2, cz - 3, "red_wool")
    W.vul(cx - 2, y2, cz - 8, cx + 2, y2 + 2, cz - 8, "dark_oak_planks")
    W.vul(cx - 2, y2 + 1, cz - 7, cx + 2, y2 + 1, cz - 7, "white_wool")
    W.vul(cx - 2, y2 + 1, cz - 6, cx + 2, y2 + 1, cz - 3, "red_carpet")
    for (a, b) in ((-3, -8), (3, -8), (-3, -2), (3, -2)):
        W.vul(cx + a, y2, cz + b, cx + a, y2 + 4, cz + b, "dark_oak_fence")
    W.vul(cx - 3, y2 + 5, cz - 8, cx + 3, y2 + 5, cz - 2, plaat("dark_oak"))
    W.vul(cx - 3, y2 + 5, cz - 8, cx + 3, y2 + 5, cz - 8, "dark_oak_planks")
    for (a, b) in ((-7, -3), (7, -3)):
        N.zet_meubel(W, cx + a, y2, cz + b, "lantern+barrel")
    for a in range(-6, 7):                                  # honey pantry
        if abs(a) > 3:
            N.zet_meubel(W, cx + a, y2, cz - 8, ("honeycomb_block", "honey_block", "lantern+barrel", "bookshelf")[a % 4])
    N.tafel(W, cx - 1, y2, cz + 2, 3, "x", "dark_oak", True, ("cake[bites=0]", N.KANDEL, "guhs:gatenkaas"), seed=5)
    for q in (-1, 1):                                       # steps up to the eyes (window benches)
        for k in range(3):
            W.vul(cx + q * 7 - 1, y2, cz + 9 + k, cx + q * 7 + 1, y2, cz + 9 + k, "spruce_planks") if k else None
            for e in (-1, 0, 1):
                if k == 0:
                    W.zet(cx + q * 7 + e, y2, cz + 9, trap("spruce", "south"))
    for (a, b) in ((-6, 2), (6, 2), (0, 6)):
        N.luchter(W, cx + a, y2 + 13, cz + b, 5, 2)
    for (a, b, m) in ((-9, 1, "bookshelf"), (-9, 0, "bookshelf"), (-9, 2, "lantern+barrel"), (9, 1, "loom[facing=west]"), (9, 0, "bookshelf"), (9, 2, "bookshelf"),
                      (-9, -1, "cartography_table"), (9, -1, "honeycomb_block"), (-6, 7, "cake[bites=0]+spruce_planks"), (6, 7, "honey_block"), (-4, 8, "lantern+barrel"), (4, 8, "lantern+barrel")):
        N.zet_meubel(W, cx + a, y2, cz + b, m)
    for (a, b) in ((-9, 0), (-9, 1), (9, 0), (9, 2)):
        W.zet(cx + a, y2 + 1, cz + b, "bookshelf")
    for (a, b) in [(p, r) for p in range(-5, 6) for r in range(0, 7)]:
        W.zet(cx + a, y2, cz + b, "red_carpet" if (abs(a) == 5 or b in (0, 6)) else "brown_carpet", keep=True)
    for g in (150, 30, -150, -30):
        N.kroon(W, int(cx + 8 * math.cos(math.radians(g))), y2 + 12, int(cz + 8 * math.sin(math.radians(g))), 3)
    W.anker("z8_beer_kop", cx, y2, cz + 6, 0, "hertogskamer achter de ogen van de berenkop")
    # ---- attic
    y3 = y + 42
    for i, (a, b) in enumerate(((-12, 2), (-11, -5), (-12, 5), (11, 5), (12, 2), (8, 10), (-8, 10), (0, 13), (3, 13), (-3, 13))):
        N.zet_meubel(W, cx + a, y3, cz + b, ("lantern+barrel", "hay_block[axis=y]", "target", N.VAT, "fletching_table")[i % 5])
    N.kroon(W, cx - 9, y3 + 3, cz, 0)
    N.kroon(W, cx + 9, y3 + 3, cz, 0)
    W.anker("z8_beer_dak", cx + 15, y + 47, cz + 9, 0, "weergang om het dak van de donjon (uitkijk over de haven)")


# ================================================================================================ the lighthouse bear
def reuzenbeer(W, cx, cz, y):
    """Sitting giant bear of brick with a honey pot on its lap (lighthouse); hollow: stairs to the crown, a room in the pot."""
    BR = Mix(("bricks", 70), ("brown_terracotta", 18), ("granite", 8), ("mud_bricks", 6), seed=7, vlek=4)
    LI = Mix(("terracotta", 1), ("guhs:pastelbaksteen_perzik", 5), seed=2)
    F.rotszuil(W, cx, cz, 13, 46, y + 4, seed=5, taps=.4, grillig=.25, gras=False)
    W.omw(cx, cz, y + 3, [11, 11, 10.5], RAND)
    o = y + 6
    W.bol(cx, o + 8, cz, 8.6, BR, ry=10.5)
    W.bol(cx, o + 7, cz + 3.2, 6.2, LI, ry=7.6)
    for q in (-1, 1):
        W.buis([(cx + q * 6, o + 2, cz + 2), (cx + q * 8, o + 2.2, cz + 9)], [4.0, 3.4], BR)
        W.bol(cx + q * 8, o + 2.6, cz + 11.5, 3.2, LI, ry=3.4, rz=1.6)
        W.buis([(cx + q * 8, o + 13, cz), (cx + q * 10, o + 8, cz + 4), (cx + q * 5, o + 6.5, cz + 8.5)], [3.2, 3.0, 2.6], BR)
    W.bol(cx, o + 22, cz + .5, 7.4, BR, ry=6.8)
    for q in (-1, 1):
        W.bol(cx + q * 6.0, o + 28, cz - .5, 2.9, BR, rz=2.0)
        W.bol(cx + q * 6.0, o + 28, cz + .9, 1.7, LI, rz=1.2)
        W.bol(cx + q * 3.0, o + 23.5, cz + 6.9, 1.15, "black_concrete")
    W.bol(cx, o + 20.4, cz + 6.6, 3.6, LI, ry=2.7, rz=2.6)
    W.bol(cx, o + 21.6, cz + 9.0, 1.4, "black_concrete", ry=1.0, rz=1.0)
    # honey pot
    pot = [2.6, 3.4, 4.0, 4.2, 4.2, 3.9, 3.3]
    W.omw(cx, cz + 10, o, [2.2, 2.4, 2.6], RAND, keep=True)
    W.omw(cx, cz + 10, o + 3, pot, Mix(("orange_terracotta", 2), ("guhs:pleister_mokka", 2), seed=1))
    W.omw(cx, cz + 10, o + 4, [2.9, 3.0, 3.1, 3.1, 2.8], None)
    W.omw(cx, cz + 10, o + 9, [4.0], "honeycomb_block")
    W.omw(cx, cz + 10, o + 10, [3.2, 2.2], Mix(("shroomlight", 2), ("honey_block", 1), seed=3))
    for k, h in ((0, 3), (1, 4), (2, 2), (3, 4), (4, 3), (5, 5)):
        an = k / 6 * 2 * PI + .4
        W.vul(cx + 4.1 * math.cos(an), o + 9 - h, cz + 10 + 4.1 * math.sin(an), cx + 4.1 * math.cos(an), o + 9, cz + 10 + 4.1 * math.sin(an), "honeycomb_block")
    # scarf + crown
    W.omw(cx, cz, o + 16, [7.2, 7.0], "red_wool", hol=3)
    W.omw(cx, cz, o + 28, [4.4], "gold_block", hol=1.4)
    F.kantelen(W, cx, cz, 4.6, o + 29, "gold_block", n=7, vol_h=0, h=2, dik=1.4)
    W.omw(cx, cz, o + 29, [4.6], "gold_block", hol=1.0)
    # ---- inside (block centre column: cx, cz as integers)
    ix, iz = int(cx), int(cz)
    W.bol(ix + .5, o + 8, iz + .5, 6.6, None, ry=8.6, ymin=o + 1)                # belly
    W.omw(ix + .5, iz + .5, o, [5.6], PLANK)
    W.omw(ix + .5, iz + .5, o + 1, [5.0] * 6, None)
    W.omw(ix + .5, iz + .5, o + 12, [3.6] * 8, None)                             # neck
    W.bol(ix + .5, o + 22.5, iz + .5, 5.2, None, ry=5.0, ymin=o + 19, ymax=o + 26)     # head
    W.omw(ix + .5, iz + .5, o + 18, [4.4], PLANK)
    W.omw(ix + .5, iz + .5, o + 27, [4.2], "gold_block")
    N.wentel(W, ix, iz, o + 1, o + 19, 0, 2, "spruce_planks", plaat("spruce"), hoek0=3, paal=stam("stripped_dark_oak_log"), per=4.5)
    N.wentel(W, ix, iz, o + 19, o + 28, 0, 1, "spruce_planks", plaat("spruce"), hoek0=1, paal=stam("stripped_dark_oak_log"), per=4)
    W.omw(cx, cz, o + 28, [3.2, 3.2, 3.2], None)
    W.zet(ix, o + 28, iz, "gold_block")
    W.zet(ix, o + 29, iz, lantaarn())
    # eyes + mouth are lit windows
    for q in (-3, 3):
        W.zet(ix + q, o + 23, iz + 5, "yellow_stained_glass")
        W.zet(ix + q, o + 23, iz + 6, "yellow_stained_glass")
    # back door (north) + passage, window slits
    W.vul(ix - 1, o, iz - 12, ix + 1, o, iz - 5, "smooth_sandstone")
    W.vul(ix - 1, o + 1, iz - 10, ix + 1, o + 3, iz - 4, None)
    W.vul(ix - 2, o + 1, iz - 9, ix - 2, o + 4, iz - 7, BR, keep=True)
    W.vul(ix + 2, o + 1, iz - 9, ix + 2, o + 4, iz - 7, BR, keep=True)
    W.vul(ix - 2, o + 4, iz - 9, ix + 2, o + 4, iz - 6, BR, keep=True)
    # passage south into the pot: 4 half steps up (o + 1 -> o + 4)... the pot floor is o + 4
    W.vul(ix - 1, o + 1, iz + 4, ix + 1, o + 7, iz + 8, None)
    W.vul(ix - 2, o + 1, iz + 4, ix - 2, o + 8, iz + 7, BR, keep=True)
    W.vul(ix + 2, o + 1, iz + 4, ix + 2, o + 8, iz + 7, BR, keep=True)
    W.vul(ix - 2, o + 8, iz + 4, ix + 2, o + 8, iz + 7, BR)
    for k in range(3):
        W.vul(ix - 1, o, iz + 4 + k, ix + 1, o + k, iz + 4 + k, "spruce_planks")
        for e in (-1, 0, 1):
            W.zet(ix + e, o + 1 + k, iz + 4 + k, trap("spruce", "south"))
    W.vul(ix - 1, o, iz + 7, ix + 1, o + 3, iz + 8, "spruce_planks")
    W.omw(cx, cz + 10, o + 3, [2.6], "spruce_planks")
    W.omw(cx, cz + 10, o + 4, [2.9, 3.0, 3.1, 3.1, 2.8], None)
    N.bed(W, ix + 1, o + 4, iz + 10, "south", "yellow")
    N.zet_meubel(W, ix - 2, o + 4, iz + 10, "lantern+barrel")
    N.zet_meubel(W, ix - 1, o + 4, iz + 12, "honeycomb_block")
    W.zet(ix - 2, o + 5, iz + 11, None)
    for q in (-4, 3):
        W.zet(ix + q, o + 6, iz + 10, "yellow_stained_glass")
    N.kroon(W, ix, o + 8, iz + 10, 0)
    W.zet(ix, o + 7, iz + 5, N.HANG)
    # belly furniture: wood for the fire, salt barrels
    N.ring_wand(W, ix + .5, iz + .5, 5.0, o + 1, "vis", 7, [(60, 120), (240, 300)], .45, r_in=4.0)
    N.kroon(W, ix + 4, o + 9, iz, 0, "lantern[hanging=true,waterlogged=false]") if not W.leeg(ix + 4, o + 10, iz) else None
    W.beweeg("vuurtorenlicht", cx, o + 11, cz + 10)
    W.anker("z8_vuurtoren", ix, o + 1, iz - 9, 0, "ingang (rug) van de reuzenbeer-vuurtoren")
    W.anker("z8_branding_plek", ix, o + 4, iz + 9, 180, "Vuurtorenwachter Branding in zijn honingpot")
    W.anker("z8_vuurtoren_top", ix + 2, o + 28, iz, 180, "op de kroon (uitkijk)")


# ================================================================================================ the whole castle
def bouw(W, x=MIDDEN[0], y=MIDDEN[1], z=MIDDEN[2]):
    W = W.verschoven(x - MIDDEN[0], y - MIDDEN[1], z - MIDDEN[2])
    rotsen(W)
    terrassen(W)
    bovenstad(W)
    bastions(W)
    haven(W)
    b = W.box(CX - 78, Y0 - 1, -64, CX + 78, Y0 - 1, 22)                     # the ledge path
    sl, x, y, z = b
    dd = np.hypot(x + .5 - CX, np.where(z + .5 > CZ, (z + .5 - CZ) * .28, z + .5 - CZ))
    W.put(sl, (dd >= 70.6) & (dd < 73.2) & (np.abs(x + .5 - CX) > 40), PLEIN, x, y, z, alleen=[W.id("grass_block[snowy=false]"), W.id("stone"), W.id("dirt")])
    klif(W, (DOOS[0], -190, DOOS[2], 70))
    stadsleven(W)
    return W


def rotsen(W):
    for q in (-1, 1):
        for (a_, r, h, s) in ((-40, 15, 42, 1), (-8, 15, 42, 2), (20, 15, 42, 3), (42, 15, 41, 4)):
            zz = CZ + a_
            xx = CX + q * (60 + (4 if a_ > 10 else 8))
            F.rotszuil(W, xx, zz, r, 46, 62 + h, seed=s + 10 * (q + 1), taps=.35, grillig=.22, vlak_top=True)
    for (x, z, r, h, s) in ((4768, -60, 13, 32, 3), (4758, -30, 12, 26, 5), (4938, -50, 13, 30, 6), (4944, -20, 12, 24, 8), (4754, 4, 9, 16, 4), (4948, 12, 9, 18, 4)):
        F.rotszuil(W, x, z, r, 50, 62 + h, seed=s, taps=.5, grillig=.35)
    rng = np.random.RandomState(6)
    for (x, z, r, h) in ((4775, 60, 5, 9), (4930, 58, 6, 12), (4752, 40, 4, 6), (4960, 40, 5, 10), (4800, 84, 3, 4), (4900, 88, 4, 5)):
        F.rotszuil(W, x, z, r, 46, 62 + h, seed=rng.randint(99), taps=.5, grillig=.4, gras=False)
    # rock shoulders behind the arms (walkable ledge at 104, from the upper town to the bastions)
    b = W.box(CX - 92, 50, -66, CX + 92, Y0 - 1, 24)
    sl, x, y, z = b
    X, Z = np.abs(x + .5 - CX), z + .5
    wand = np.interp(Z, [-66, -60, -30, 2, 24], [94, 92, 77, 75, 73])
    m = (X > 64) & (X < wand + .5)
    W.put(sl, m & (y < Y0 - 1), F.ROTS_BAND, x, y, z, keep=True)
    W.put(sl, m & (y == Y0 - 1), "grass_block[snowy=false]", x, y, z, keep=True)
    W.put(sl, m & (y < Y0 - 1), F.ROTS_BAND, x, y, z, alleen=[W.id(A.WATER)])
    for q in (-1, 1):
        bx, bz = BAST[q]
        F.rotszuil(W, bx, bz, 17, 46, 78, seed=3 + q, taps=.35, grillig=.22, vlak_top=True)


def _terrasveld(W):
    b_ = W.box(CX - 80, 46, CZ - 80, CX + 80, 118, CZ + 46)
    sl, x, y, z = b_
    ddx, ddz = x + .5 - CX, z + .5 - CZ
    dd = np.hypot(ddx, np.where(ddz > 0, ddz * .28, ddz))
    binnen = (ddz < 44) & (np.abs(ddx) < 78)
    return sl, x, y, z, ddx, ddz, dd, binnen


def terrassen(W):
    sl, x, y, z, ddx, ddz, dd, binnen = _terrasveld(W)
    g = np.degrees(np.arctan2(ddz, ddx))
    for (r0, r1, yt) in TERRAS:
        W.put(sl, binnen & (dd >= r0) & (dd < r1) & (y < yt), RS, x, y, z)
        W.put(sl, binnen & (dd >= r0) & (dd < r1) & (y >= yt) & (y < 116), None, x, y, z)
        W.put(sl, binnen & (dd >= r0) & (dd < r1) & (y == yt - 1), VLOER, x, y, z)
        eind = binnen & (ddz >= 43) & (dd >= r0) & (dd < r1)
        rnd = binnen & (dd >= r0) & (dd < r0 + 1.1) | eind
        W.put(sl, rnd & (y == yt), RAND, x, y, z)
        ak = (np.arctan2(ddz, ddx) * r0 / 2.4) % 1.0
        W.put(sl, rnd & (y == yt + 1) & (ak < .55), RAND, x, y, z)
    # the rock behind the upper houses: a brick retaining wall with a parapet on top (the town's edge)
    W.put(sl, binnen & (dd >= 69) & (dd < 70.6) & (y >= 88) & (y < Y0), RS, x, y, z)
    W.put(sl, binnen & (dd >= 69) & (dd < 70.6) & (y == 96), RAND, x, y, z)
    W.put(sl, binnen & (dd >= 69) & (dd < 70.6) & (y == Y0 - 1), RAND, x, y, z)
    pil = ((np.arctan2(ddz, ddx) * 69) / 7.0) % 1.0
    W.put(sl, binnen & (dd >= 68.2) & (dd < 69.2) & (y >= 92) & (y < Y0 - 1) & (pil < .16), Mix(("polished_granite", 2), ("granite", 1), seed=3), x, y, z)
    # lit windows between the pilasters, and one big banner over the middle
    wv = np.abs(pil - .58) * 7
    W.put(sl, binnen & (ddz < 20) & (dd >= 69) & (dd < 70.2) & (y >= 98) & (y < 101) & (wv < .55), GLAS, x, y, z)
    W.put(sl, binnen & (ddz < 20) & (dd >= 68.4) & (dd < 69.2) & (y == 97) & (wv < 1.3), plaat("smooth_sandstone", "top"), x, y, z)
    bovenr = binnen & (dd >= 69) & (dd < 70.1) & ((ddz < -20) | (np.abs(ddx) > 60))
    W.put(sl, bovenr & (y == Y0), RAND, x, y, z)
    ak = (np.arctan2(ddz, ddx) * 69 / 2.4) % 1.0
    W.put(sl, bovenr & (y == Y0 + 1) & (ak < .55), RAND, x, y, z)
    # arcades (tall blind arches) in the fronts, not behind a house
    for (r0, r1, yt) in TERRAS:
        vrij = np.ones(g.shape, bool)
        for (hk, rol, verd) in HUIZEN.get({80: 66, 92: 80}.get(yt), ()):
            vrij &= np.abs((g - hk + 180) % 360 - 180) > 360 / (2 * PI * r0) * 7.5
        if r0 in (48, 58):                                   # nor behind a flight of stairs
            s0, s1 = {48: (-80, -32), 58: (-142, -104)}[r0]
            vrij &= (g < s0) | (g > s1)
        ab = ((np.arctan2(ddz, ddx) * r0) / 7.0) % 1.0
        q = np.abs(ab - .5) * 7
        yb = yt - 4
        boog = (y >= yb - 4) & ((y < yb) | (q ** 2 + (y - yb) ** 2 < 4.2)) & (q < 2.05) & (y > 64)
        W.put(sl, binnen & (dd >= r0 - .2) & (dd < r0 + 2.6) & boog & vrij, None, x, y, z)
        W.put(sl, binnen & (dd >= r0 + 1.8) & (dd < r0 + 2.8) & boog & vrij, Mix((GLAS, 2), ("bricks", 3), ("spruce_planks", 2), seed=4), x, y, z)
    # stairs between the terraces: A east, B west, C two flights to the keep
    mat, pl = RS, plaat("brick")
    for (r0, r1, ya, yb, a0, a1) in ((44.6, 48.1, 66, 80, -76, -35), (54.6, 58.1, 80, 92, -108, -138), (65.6, 69.1, 92, Y0, -60, -88), (65.6, 69.1, 92, Y0, -122, -94)):
        N.ring_trap(W, CX, CZ, r0, r1, ya, yb, a0, a1, mat, pl, onder=ya - 1)
        # landing: open the parapet of the upper terrace over the last steps
        s_ = 1 if a1 > a0 else -1
        for k in range(0, 5):
            for dr in (0, .5, 1, 1.5, 2.0):
                px, pz = P(r1 - .2 + dr, a1 + s_ * k * .9)
                W.vul(px, yb, pz, px, yb + 2, pz, None)
            for dr in np.arange(r0 - r1 - .0, 0.4, .5):
                px, pz = P(r1 + dr, a1 + s_ * k * .9)
                W.vul(px, yb, pz, px, yb + 2, pz, None)
                W.zet(px, yb - 1, pz, RS)
                W.voet(px, pz, px, pz, yb - 1, RS)
        # railing on the open side
        R = r0
        bx = W.box(CX - R - 2, ya, CZ - R - 2, CX + R + 2, yb + 1, CZ + R + 2)
        sl2, x2, y2, z2 = bx
        d2 = np.hypot(x2 + .5 - CX, z2 + .5 - CZ)
        t2 = ((np.degrees(np.arctan2(z2 + .5 - CZ, x2 + .5 - CX)) - a0) * s_) % 360 / abs(a1 - a0)
        hh = ya + (yb - ya) * np.clip(t2, 0, 1)
        m = (d2 >= R - 1.0) & (d2 < R) & (t2 > .05) & (t2 < 1.0 + 5 / abs(a1 - a0))
        W.put(sl2, m & (y2 < np.floor(hh)) & (y2 >= ya), RS, x2, y2, z2)
        W.put(sl2, m & (y2 == np.floor(hh)), RAND, x2, y2, z2)
        W.put(sl2, m & (y2 == np.floor(hh) + 1) & ((np.floor(t2 * 24) % 2) == 0), RAND, x2, y2, z2)
    # houses: (r, y, angle, role, w, d, storeys)
    RAD = {66: 45.2, 80: 55.7, 92: 66.2}
    i = 0
    W.huizen = getattr(W, "huizen", [])
    for yt, lijst in HUIZEN.items():
        for (hk, rol, verd) in lijst:
            r = RAD[yt]
            hx, hz = P(r + .6, hk)
            fc = B.facing_van(-math.cos(math.radians(hk)), -math.sin(math.radians(hk)))
            w, dp = (8, 7) if fc in ("south", "north") else (7, 8)
            hx, hz = int(hx - w / 2), int(hz - dp / 2)
            N.woonhuis(W, hx, hz, yt, w, dp, "beer" if i % 2 else "beer2", "x" if (i * 7 + 3) % 5 < 3 else "z", verd, fc, rol, seed=i)
            W.voet(hx, hz, hx + w - 1, hz + dp - 1, yt - 4, "granite", 24)
            i += 1
    keuken(W)
    # lanterns on the parapets
    for (r0, r1, yt) in TERRAS:
        for hk in range(-176, 0, 11):
            px, pz = P(r0 + .55, hk)
            if not W.leeg(px, yt, pz) and W.leeg(px, yt + 1, pz):
                W.zet(px, yt + 1, pz, lantaarn())


def keuken(W):
    """The castle kitchen, dug into the wall of the middle terrace (r 61-67, under the upper terrace)."""
    a0, a1 = -102, -70
    sl, x, y, z, ddx, ddz, dd, binnen = _terrasveld(W)
    g = np.degrees(np.arctan2(ddz, ddx))
    d = np.hypot(ddx, ddz)
    k = (g > a0) & (g < a1)
    W.put(sl, k & (d >= 58) & (d < 68) & (y >= 79) & (y < 91), RS, x, y, z)                     # solid first (arches away)
    W.put(sl, k & (d >= 60) & (d < 67) & (y == 79), Mix(("polished_andesite", 2), ("stone_bricks", 2), seed=2), x, y, z)
    W.put(sl, (g > a0 + 1) & (g < a1 - 1) & (d >= 60) & (d < 67) & (y >= 80) & (y < 87), None, x, y, z)
    W.put(sl, (g > a0 + 1) & (g < a1 - 1) & (d >= 60) & (d < 67) & (y == 87) & (np.floor(g) % 4 == 0), stam("stripped_dark_oak_log"), x, y, z)
    W.put(sl, (np.abs(g + 86) < 2.6) & (d >= 57) & (d < 61) & (y >= 80) & (y < 84), None, x, y, z)          # the door arch (4 wide)
    W.put(sl, (np.abs(g + 86) < 2.6) & (d >= 57) & (d < 61) & (y == 79), "polished_andesite", x, y, z)
    for gg in (-97, -92, -80, -75):                                                                  # windows
        W.put(sl, (np.abs(g - gg) < 1.1) & (d >= 57.8) & (d < 60.2) & (y >= 81) & (y < 84), GLAS, x, y, z)
    def zet(r, hk, yy, b):
        px, pz = P(r, hk)
        W.zet(px, yy, pz, b)
    # back wall: ovens, smokers, hearths, counters
    n = 0
    for hk in np.arange(a0 + 2.5, a1 - 2, .92):
        px, pz = P(66.4, hk)
        if not W.leeg(px, 80, pz):
            continue
        m = n % 7
        f = "south"
        if m in (0, 1):
            W.zet(px, 80, pz, "smoker[facing=south,lit=true]")
            W.zet(px, 81, pz, "bricks")
        elif m == 2:
            W.zet(px, 80, pz, "furnace[facing=south,lit=true]")
            W.zet(px, 81, pz, "bricks")
            W.zet(px, 82, pz, "bricks")
        elif m == 3:
            W.zet(px, 80, pz, N.VAT)
            W.zet(px, 81, pz, lantaarn())
        elif m == 4:
            W.zet(px, 80, pz, "spruce_planks")
            W.zet(px, 81, pz, "cake[bites=0]")
        elif m == 5:
            W.zet(px, 80, pz, "water_cauldron[level=3]")
        else:
            W.zet(px, 80, pz, "hay_block[axis=y]")
        n += 1
    # the soup for two hundred: the giant kettle on a fire
    kx, kz = P(63.4, -94)
    kx, kz = int(kx), int(kz)
    W.vul(kx - 1, 79, kz - 1, kx + 1, 79, kz + 1, "bricks")
    for (dx, dz) in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
        W.zet(kx + dx, 80, kz + dz, "cobblestone_wall")
    W.zet(kx, 80, kz, N.KAMPV)
    W.vul(kx - 1, 81, kz - 1, kx + 1, 82, kz + 1, "cut_copper")
    W.zet(kx, 82, kz, "orange_terracotta")
    # work table in the middle
    for j, hk in enumerate(np.arange(-82, -74, .95)):
        px, pz = P(63.2, hk)
        W.zet(px, 80, pz, "spruce_planks")
        b = ("pumpkin", None, "cake[bites=1]", N.KANDEL, "melon", None, "guhs:gatenkaas", N.KANDEL)[j % 8]
        if b:
            W.zet(px, 81, pz, b)
    for hk in (-90, -84, -78, -98):
        px, pz = P(64, hk)
        for yy in range(86, 91):
            if not W.leeg(px, yy + 1, pz):
                W.zet(px, yy, pz, N.HANG)
                break
    W.bord(*[math.floor(q) for q in (P(57.4, -81)[0], 82, P(57.4, -81)[1])], ["De Burchtkeuken", "proeven mag", "proeven moet"], muur="south")
    kx2, kz2 = P(62, -86)
    W.anker("z8_keuken", kx2, 80, kz2, 0, "burchtkeuken op het middelste terras")
    kx2, kz2 = P(64, -87.5)
    W.anker("z8_bouillon_plek", kx2, 80, kz2, 0, "Tante Bouillon")
    # flat flour bags etc. along the front wall
    for j, hk in enumerate((-100, -99, -95, -73, -72)):
        px, pz = P(60.8, hk)
        if W.leeg(px, 80, pz):
            W.zet(px, 80, pz, (N.VAT, "hay_block[axis=y]", "composter[level=4]")[j % 3])


def bovenstad(W):
    y0 = Y0
    # paving: gate street, ring round the keep, south square, two side squares
    b = W.box(CX - 95, y0 - 1, -160, CX + 95, y0 - 1, -40)
    sl, x, y, z = b
    X, Z = x + .5, z + .5
    d = np.hypot(X - KEEP[0], Z - KEEP[1])
    r = np.hypot(X - CX, Z - CZ)
    m = ((np.abs(X - POORT[0] - 1) < 4.5) & (Z < -122)) | ((d < 28 + vnoise(X, Z, 8, 3)) & (Z < -80)) | ((r < 80) & (r >= 70) & (Z < -62) & (np.abs(X - CX) < 60))
    for q in (-1, 1):
        m |= (np.hypot((X - CX - q * 48) / 1.25, Z + 92) < 17 + 1.5 * vnoise(X, Z, 7, 5))
        m |= (np.abs(Z + 92) < 2.5) & ((X - CX) * q > 20) & ((X - CX) * q < 60)
        # the lane round the houses to the wall towers
        m |= (np.hypot(X - CX, (Z + 80) * 1.15) > 73) & (np.hypot(X - CX, (Z + 80) * 1.15) < 77.5) & (Z < -50) & ((X - CX) * q > 8)
    grond = np.isin(W.v[sl], [W.id("grass_block[snowy=false]"), W.id("dirt"), W.id("stone")])
    W.put(sl, m & grond, PLEIN, x, y, z)
    b = W.box(CX - 95, y0, -160, CX + 95, y0 + 2, -40)                     # no plants on the paving
    # ---- wall, towers, gate
    for (p, q) in zip(BOVEN[:-1], BOVEN[1:]):
        for t in np.linspace(0, 1, 60):
            W.voet(p[0] + (q[0] - p[0]) * t - 1.6, p[1] + (q[1] - p[1]) * t - 1.6, p[0] + (q[0] - p[0]) * t + 1.6, p[1] + (q[1] - p[1]) * t + 1.6, y0 - 4, RS, 30)
    F.muur(W, BOVEN, y0 - 4, 13, 3.2, RS, RAND)
    for i, (px, pz) in enumerate(BOVEN):
        W.omw(px, pz, 60, [5.2] * (y0 - 8 - 60), RS, keep=True)
        F.toren(W, px, pz, y0 - 8, 20 + (i % 2) * 4, 5.6, RS, RAND, kop=1.3, buik=1.2, dak=DAK if i % 2 else None, dak_h=9, vlag=VL if i % 2 else None, glas=GLAS)
    for dx_ in (-8, 8):
        F.toren(W, POORT[0] + dx_, -158, y0 - 5, 24, 5.6, RS, RAND, kop=1.4, buik=1.2, dak=DAK, dak_h=10, vlag=VL, glas=GLAS)
    W.vul(CX - 4, y0, -162, CX + 8, y0 + 12, -154, RS)
    W.vul(CX - 4, y0 + 12, -162, CX + 8, y0 + 12, -154, RAND)
    for q in (-162, -154):
        W.vul(CX - 4, y0 + 13, q, CX + 8, y0 + 13, q, RAND)
    F.poort(W, POORT[0] + .5, -157.5, y0, 90, 7, 8, 14)
    W.vul(CX - 1, y0 - 1, -168, CX + 5, y0 - 1, -148, PLEIN)
    W.vul(CX - 1, y0 + 5, -160, CX + 5, y0 + 8, -160, "guhs:vw_valhek[axis=x]", keep=True)
    for a in (-8, 8):
        F.vaandel_toren(W, POORT[0] + a, -158, 6.9, y0 + 13, -90, 5, 9, "beer")
    W.bord(CX + 2, y0 + 9, -163, ["De Berenkuil", "Binnen is", "warmer. En er", "is soep."], muur="north", hout="dark_oak")
    # gate towers: guard rooms at ground level, open to the passage
    for dx_ in (-8, 8):
        tx = POORT[0] + dx_ + (.0)
        N.torenkamer(W, tx, -158, 3.9, y0, 4, (0 if dx_ < 0 else 180,), PLANK, 2, 3, "wacht", dx_ + 20, 3)
    F.poort(W, POORT[0] + .5, -157.5, y0, 90, 7, 8, 14)                    # (the rooms' wide floors may not stick into the passage)
    W.vul(CX - 1, y0 + 5, -160, CX + 5, y0 + 8, -160, "guhs:vw_valhek[axis=x]", keep=True)
    # wall-walk rooms through every tower
    seg = lambda i: math.degrees(math.atan2(BOVEN[i + 1][1] - BOVEN[i][1], BOVEN[i + 1][0] - BOVEN[i][0]))
    for i, (px, pz) in enumerate(BOVEN):
        dr = []
        if i < len(BOVEN) - 1:
            dr.append(seg(i))
        if i > 0:
            dr.append(seg(i - 1) + 180)
        N.torenkamer(W, px, pz, 3.6, y0 + 9, 4, dr, PLANK, 2, 3, "wacht", i, 5)
    for dx_ in (-8, 8):
        N.torenkamer(W, POORT[0] + dx_, -158, 3.9, y0 + 9, 4, (0, 180), PLANK, 2, 3, "wacht", dx_, 5)
    # the gate's own roof is the wall walk (y0 + 13): steps inside the gate towers' east/west doors
    W.vul(CX - 4, y0 + 9, -159, CX + 8, y0 + 11, -157, None)
    W.vul(CX - 4, y0 + 8, -159, CX + 8, y0 + 8, -157, PLANK)
    N.kroon(W, CX + 2, y0 + 11, -158, 0)
    # ramps up to the wall walk (half steps) on the inside of the NW and NE walls
    for (i, t0, t1) in ((2, .30, .78), (4, .72, .24)):
        p, q = np.array(BOVEN[i], float), np.array(BOVEN[i + 1], float)
        u = (q - p) / np.linalg.norm(q - p)
        n = np.array([-u[1], u[0]])
        if n @ (np.array([CX, -100]) - p) < 0:
            n = -n
        a, c = p + (q - p) * t0 + n * 3.1, p + (q - p) * t1 + n * 3.1
        B.helling(W, (a[0], y0, a[1]), (c[0], y0 + 9, c[1]), 3.4, RS, plaat("brick"), onder=y0 - 1)
        e = c + (c - a) / np.linalg.norm(c - a) * 1.6
        for s_ in np.linspace(-1.2, 4.8, 13):                  # landing: from the ramp onto the wall walk
            for w_ in np.linspace(-1.2, 1.6, 6):
                pt = e + (c - a) / np.linalg.norm(c - a) * w_ - n * (s_ - 1.2)
                W.vul(pt[0], y0 + 9, pt[1], pt[0], y0 + 11, pt[1], None)
                W.zet(pt[0], y0 + 8, pt[1], RAND)
                if s_ < 1.5:
                    W.vul(pt[0], y0 - 1, pt[1], pt[0], y0 + 7, pt[1], RS)
        # outer rail of the ramp
        L = np.linalg.norm(c - a)
        for w_ in np.linspace(0, 1.06, 60):
            pt = a + (c - a) * w_ + n * 2.1
            hh = y0 + 9 * min(1, w_)
            if w_ > .06:
                W.vul(pt[0], y0 - 1, pt[1], pt[0], math.floor(hh) - 1, pt[1], RS, keep=True)
                W.zet(pt[0], math.floor(hh), pt[1], "brick_wall", keep=True)
    # ---- the keep and its two towers
    W.omw(KEEP[0], KEEP[1], y0, [22] * 20, None)
    top, prof = berenkeep(W, KEEP[0], KEEP[1], y0, 17, 42, 92)
    for q in (-1, 1):
        tx, tz = CX + q * 27, -100
        F.toren(W, tx, tz, y0, 28, 6, RS, RAND, kop=1.4, buik=1.6, dak=DAK, dak_h=12, vlag=VL, glas=GLAS)
        F.muur(W, [(CX + q * 17.5, -106), (CX + q * 24, -101)], y0, 14, 3, RS, RAND)
        F.vaandel_toren(W, tx, tz, 7.8, y0 + 22, 90, 5, 10, "beer", lang=True)
        # ground room + spiral to the top room
        W.omw(tx, tz, y0, [4.4] * 28, None)
        W.omw(tx, tz, y0 - 1, [5.4], PLANK)
        W.omw(tx, tz, y0 + 28, [5.0], PLANK)
        N.wentel(W, int(tx), int(tz), y0, y0 + 29, 0, 1, "spruce_planks", plaat("spruce"), hoek0=0, paal=stam("stripped_dark_oak_log"), per=4)
        for (a, c) in ((-2, -2), (2, -2), (-2, 2), (2, 2)):
            N.kroon(W, int(tx) + a, y0 + 5, int(tz) + c, 0)
        F.poort(W, tx + .5, tz + 5.5, y0, 90, 3, 4, 6)
        W.vul(tx - 1, y0 - 1, tz + 3, tx + 1, y0 - 1, tz + 9, "polished_granite")
        N.ring_wand(W, tx, tz, 4.4, y0, "wacht" if q < 0 else "honing", 3 + q, [(50, 130)], .55, r_in=2.9)
        N.ring_wand(W, tx, tz, 4.6, y0 + 29, "wacht", 9 + q, [], .4, r_in=3.4)
        W.anker("z8_beer_toren_%s" % ("w" if q < 0 else "o"), int(tx), y0 + 29, int(tz) + 2, 180, "torenkamer naast de donjon")
    keep_binnen(W, top, prof)
    # ---- houses of the upper town (role by house)
    for j, (hx, hz, w, d, v, nok, fc, rol) in enumerate((
            (CX - 70, -114, 9, 8, 2, "x", "east", "woon"), (CX - 60, -126, 9, 8, 1, "z", "south", "bakker"), (CX - 44, -136, 10, 8, 2, "x", "south", "woon"),
            (CX + 34, -137, 10, 8, 2, "z", "south", "bank"), (CX + 50, -127, 9, 8, 2, "x", "south", "woon"), (CX + 64, -113, 9, 8, 1, "x", "west", "wacht"),
            (CX - 84, -88, 8, 8, 1, "z", "east", "woon"), (CX + 76, -88, 8, 8, 2, "x", "west", "woon"))):
        N.woonhuis(W, hx, hz, y0, w, d, "beer" if j % 2 else "beer2", nok, v, fc, rol, seed=40 + j)
        if rol == "bank":
            W.anker("z8_beer_bank", hx + w // 2, y0, hz + d + 1, 180, "deur van de Berenbank")
            W.bord(hx + w // 2 + 2, y0 + 2, hz + d, ["De Berenbank", "geld en koek", "achter slot"], muur="south")
    herberg(W, CX - 66, -100, y0)
    smidse(W, CX + 56, -102, y0)
    stal(W, CX + 40, -80, y0)
    # market: four stalls and a well on the west square
    for j, (a, c, f, w) in enumerate(((CX - 46, -98, "south", 0), (CX - 38, -98, "south", 1), (CX - 46, -84, "north", 3), (CX - 37, -84, "north", 5))):
        F.kraam(W, a, y0, c, ("red", "yellow") if j % 2 else ("red", "white"), f, w)
    B.put_(W, CX - 41, y0, -91, "granite", "dark_oak")
    W.anker("z8_beer_markt", CX - 41, y0, -88, 180, "markt op het westplein")
    N.kampvuur(W, CX + 44, y0, -94)
    W.anker("z8_kampvuur_beer", CX + 44, y0, -92, 180, "kampvuurplek van De Berenkuil (het vuur zelf op z -94)")
    W.anker("z8_beer", CX, y0, -82, 0, "bovenstad, plein tussen de donjon en de trappen")
    W.anker("z8_beer_poort", POORT[0], y0, -158, 0, "landpoort (in de doorgang)")
    for i, (a, c, g) in enumerate(((POORT[0] - 3, -157, 270), (POORT[0] + 3, -157, 90))):
        W.anker("z8_vaandel_beer_%d" % (i + 1), a, y0 + 4, c, g, "eigen vaandel, in de poortdoorgang (hangt, geen staplek)")
    W.anker("z8_beer_poort_buiten", POORT[0], y0, -166, 180, "voor de landpoort")
    W.anker("z8_omhelm_plek", POORT[0] + 3, y0, -150, 180, "Knuffelsergeant Omhelm")
    W.anker("z8_beer_plein", CX, y0, -84, 0, "plein voor de donjon")
    # lamps along the gate street and the squares
    for (a, c) in ((CX - 4, -146), (CX + 8, -146), (CX - 4, -134), (CX + 8, -134), (CX - 12, -84), (CX + 12, -84), (CX - 30, -90), (CX + 30, -90), (CX - 56, -80), (CX + 58, -78)):
        if W.leeg(a, y0, c):
            B.lantaarnpaal(W, a, y0, c, 3, "dark_oak")


def herberg(W, x, z, y):
    """Herberg De Dikke Pot: 16 x 11, taproom with bar and hearth, four beds upstairs, kitchen corner."""
    N.woonhuis(W, x, z, y, 16, 11, "beer2", "x", 2, "south", "herberg", seed=71)
    # empty the taproom's middle and lay it out by hand
    W.vul(x + 1, y, z + 2, x + 14, y + 2, z + 9, None)
    mx = x + 7
    N.toog(W, x + 9, y, z + 4, 5, "x")
    W.vul(x + 14, y, z + 2, x + 14, y + 1, z + 4, N.vat("west"))
    W.vul(x + 12, y, z + 1, x + 13, y + 1, z + 1, N.vat("south")) if W.leeg(x + 12, y, z + 1) else None
    N.haard(W, x + 1, y, z + 6, "east", "bricks", 4)
    for (a, c) in ((x + 3, z + 4), (x + 3, z + 8), (x + 10, z + 8)):
        N.tafel(W, a, y, c, 3, "x", "spruce", True, (N.KANDEL, "cake[bites=2]", None), seed=a + c)
    for (a, c) in ((x + 4, z + 6), (x + 11, z + 6)):
        W.zet(a, y + 3, c, N.HANG)
    W.bord(mx + 2, y + 2, z + 11, ["Herberg", "De Dikke Pot"], muur="south", hout="dark_oak")
    W.anker("z8_beer_herberg", mx, y, z + 12, 180, "deur van herberg De Dikke Pot")
    W.anker("z8_beer_herberg_binnen", mx, y, z + 6, 180, "gelagkamer")
    W.anker("z8_beer_herberg_waard", x + 11, y, z + 3, 0, "achter de toog")


def smidse(W, x, z, y):
    """Open forge with a closed back room."""
    W.vul(x - 1, y, z - 1, x + 8, y + 6, z + 7, None)
    B.smidse(W, x, y, z, "beer")
    W.vul(x, y - 1, z, x + 7, y - 1, z + 6, "polished_granite")
    W.vul(x + 4, y, z + 1, x + 6, y, z + 1, N.VAT)
    W.zet(x + 5, y + 1, z + 1, lantaarn())
    W.zet(x + 4, y + 3, z + 3, N.HANG) if not W.leeg(x + 4, y + 4, z + 3) else None
    W.anker("z8_beer_smid", x + 3, y, z + 5, 180, "smid van de Beer")


def stal(W, x, z, y):
    """Small stable: four boxes with hay."""
    w, d = 16, 7
    W.vul(x, y, z, x + w, y + 5, z + d, None)
    W.vul(x, y - 1, z, x + w, y - 1, z + d, Mix(("coarse_dirt", 2), ("packed_mud", 2), seed=3))
    s = F.STIJL["beer"]
    W.vul(x, y, z, x + w, y + 3, z, s["muur"])
    for a in range(x, x + w + 1, 4):
        W.vul(a, y, z + d, a, y + 3, z + d, stam("dark_oak_log"))
        W.vul(a, y, z, a, y + 3, z, stam("dark_oak_log"))
        W.vul(a, y, z + 1, a, y, z + d - 1, "spruce_fence")
    for a in range(x + 1, x + w):
        if (a - x) % 4 and (a - x) % 4 != 2:
            W.zet(a, y, z + d, "spruce_fence")
        elif (a - x) % 4 == 2:
            W.zet(a, y, z + d, "spruce_fence_gate[facing=south,in_wall=false,open=false,powered=false]")
    for k in range(4):
        W.vul(x + 1 + 4 * k, y, z + 1, x + 2 + 4 * k, y, z + 1, "hay_block[axis=x]")
        W.zet(x + 3 + 4 * k, y, z + 1, "water_cauldron[level=3]")
    for j in (0, 1, 2, 3):
        W.vul(x - 1, y + 4 + j // 2, z - 1 + j * 2, x + w + 1, y + 4 + j // 2, z + j * 2, "brick_slab[type=%s,waterlogged=false]" % ("bottom" if j % 2 == 0 else "top")) if False else None
    W.vul(x - 1, y + 4, z - 1, x + w + 1, y + 4, z + d + 1, plaat("brick"))
    W.vul(x - 1, y + 4, z + 2, x + w + 1, y + 4, z + d - 2, "bricks")
    W.vul(x - 1, y + 5, z + 3, x + w + 1, y + 5, z + d - 3, plaat("brick"))
    for k in range(4):
        W.zet(x + 2 + 4 * k, y + 3, z + 4, N.HANG)
    W.anker("z8_beer_stal", x + 8, y, z + d + 2, 180, "stal")


def bastions(W):
    for q in (-1, 1):
        bx, bz = BAST[q]
        F.toren(W, bx, bz, 74, 32, 11, RS, RAND, kop=2, kop_h=5, buik=2.4, glas=GLAS, vlag=None, raam_n=9, band=RAND)
        F.vaandel_toren(W, bx, bz, 13.2, 101, 80, 7, 14, "beer", lang=True)
        F.toren(W, bx + q * 11, bz - 10, 74, 40, 4.5, RS, RAND, kop=1.2, buik=.8, dak=DAK, dak_h=9, vlag=VL, glas=GLAS)
        W.voet(bx + q * 11 - 4, bz - 14, bx + q * 11 + 4, bz - 6, 74, RS)
        # the arm walls, on the rock shoulder behind the upper terrace
        lijn = [(bx + q * 12, bz - 12), (CX + q * 75, 2), (CX + q * 77, -30), BOVEN[0] if q < 0 else BOVEN[-1]]
        for (p, r) in zip(lijn[:-1], lijn[1:]):
            for t in np.linspace(0, 1, 50):
                W.voet(p[0] + (r[0] - p[0]) * t - 1.6, p[1] + (r[1] - p[1]) * t - 1.6, p[0] + (r[0] - p[0]) * t + 1.6, p[1] + (r[1] - p[1]) * t + 1.6, 98, RS, 40)
        F.muur(W, lijn, 98, 11, 3.2, RS, RAND)
        F.toren(W, CX + q * 75, -4, 94, 18, 5, RS, RAND, kop=1.2, buik=1, dak=DAK, dak_h=9, glas=GLAS)
        W.voet(CX + q * 75 - 5, -9, CX + q * 75 + 5, 1, 94, RS)
        g1 = math.degrees(math.atan2(2 - lijn[0][1], CX + q * 75 - lijn[0][0]))
        N.torenkamer(W, CX + q * 75, -4, 3.2, 109 - 5, 8, (90, -90 + q * 3, 90 if False else (180 if q > 0 else 0)), PLANK, 2, 3, "wacht", q + 3, 5, False)
        bastion_binnen(W, q, bx, bz)
    # the arm walls climb to the town wall: a ramp 109 -> 113 on top of each, up to the tower room
    for q, (p, e) in ((-1, (np.array(BOVEN[0], float), np.array((CX - 77, -30), float))), (1, (np.array(BOVEN[-1], float), np.array((CX + 77, -30), float)))):
        u = (e - p) / np.linalg.norm(e - p)
        a, c = p + u * 17, p + u * 6.0
        B.helling(W, (a[0], 109, a[1]), (c[0], 113, c[1]), 2.6, RS, plaat("brick"), onder=107)
        n_ = np.array([-u[1], u[0]])
        for w_ in np.linspace(0, 1.0, 40):
            pt = a + (c - a) * w_
            hh = math.floor(109 + 4 * w_)
            for d in np.linspace(-1.2, 1.2, 5):
                W.vul(pt[0] + n_[0] * d, math.ceil(109 + 4 * w_), pt[1] + n_[1] * d, pt[0] + n_[0] * d, hh + 3, pt[1] + n_[1] * d, None) if False else None
            for d in (-2.0, 2.0):
                W.vul(pt[0] + n_[0] * d, 108, pt[1] + n_[1] * d, pt[0] + n_[0] * d, hh + 1, pt[1] + n_[1] * d, RAND)
        g = math.degrees(math.atan2(u[1], u[0]))
        N.torenkamer(W, p[0], p[1], 3.6, Y0 + 9, 4, (g,), PLANK, 2, 3, "wacht", q + 30, 3)
    B.kettingbrug(W, (CX - 47, 92, 34.5), (CX + 47, 92, 34.5), 5, 8.0, paal_h=9, vaandel=None)
    havenketting(W)
    for q in (-1, 1):
        for dz in (31, 37):
            W.vul(CX + q * 47.5, 89, dz, CX + q * 50, 98, dz, "polished_granite", keep=True)
    W.vul(4765, 85, -39, 4765, 88, -39, F.ROTS_BAND, keep=True)
    W.anker("z8_kettingbrug", CX, 84, 34, 90, "midden van de kettingbrug")
    W.anker("z8_ketting_plek", CX - 51, 92, 36, 270, "Brugmeester Ketting, aan de westkant van de brug")


def havenketting(W):
    """The harbour chain: thick links of deepslate wall with iron chain between them, sagging to just above the water."""
    for k in range(2):
        for i, (x, y_, z, as_) in enumerate([c for a, b in zip(range(-50, 50, 4), range(-46, 51, 4)) for c in
                                             W.lijn((CX + a, 70 - k * 2 - 5 * (1 - (a / 50) ** 2) + .01, 37), (CX + b, 70 - k * 2 - 5 * (1 - (b / 50) ** 2) + .01, 37))[:-1]]):
            land = any(W.get(x, y_ - q, z).split(":")[1].split("[")[0] not in ("air", "water", "polished_deepslate_wall", "iron_chain") for q in range(1, 6))
            W.zet(x, y_, z, "polished_deepslate" if land else "polished_deepslate_wall" if i % 4 < 3 else "iron_chain[axis=%s,waterlogged=false]" % as_, keep=True)
    W.beweeg("havenketting", CX, 66, 37)


def bastion_binnen(W, q, bx, bz):
    """Cellar 78, bridge hall 92 (doors to the bridge and the upper terrace), top room 106, roof 111."""
    cx, cz = bx + .5, bz + .5
    binr = 9.2
    W.omw(cx, cz, 78, [binr] * 27, None)
    for (yy, mat) in ((77, "polished_granite"), (91, PLANK), (105, PLANK)):
        W.omw(cx, cz, yy, [binr + .8], mat)
    W.omw(cx, cz, 106, [10.4] * 4, None)
    W.omw(cx, cz, 105, [10.8], PLANK, keep=True)
    W.omw(cx, cz, 106, [12.4] * 4, RS, hol=2.0, keep=True)
    kw = dict(mat="spruce_planks", pl=plaat("spruce"), leuning="spruce_fence")
    s0 = 200 if q < 0 else 20                                # flights stay away from bridge door and terrace door
    for (ya, yb, a0, a1) in ((78, 92, 60, 326), (92, 106, 30, 296), (106, 111, 60, 160)):
        if q < 0:                                            # mirrored
            a0, a1 = 180 - a0, 180 - a1
        N.ring_trap(W, cx, cz, 6.2, 9.3 if yb < 111 else 11.0, ya, yb, a0, a1, **kw)
        lo, hi = (a0 + (a1 - a0) * .7, a1)
        if lo > hi:
            lo, hi = hi, lo
        N.gat_rand(W, cx, cz, 6.2, yb, lo, hi, "spruce_fence")
    # bridge door (towards the harbour mouth) and terrace door (north)
    k = -q
    W.vul(bx + k * 8, 92, bz - 2, bx + k * 16, 96, bz + 2, None)
    W.vul(bx + k * 8, 91, bz - 2, bx + k * 14, 91, bz + 2, "spruce_planks")
    for dz in (-3, 3):
        W.vul(bx + k * 13, 92, bz + dz, bx + k * 13, 97, bz + dz, "polished_granite")
    W.vul(bx + k * 13, 97, bz - 3, bx + k * 13, 97, bz + 3, "polished_granite")
    W.vul(bx + k * 2 - 1, 92, bz - 16, bx + k * 2 + 1, 95, bz - 7, None)
    W.vul(bx + k * 2 - 1, 91, bz - 16, bx + k * 2 + 1, 91, bz - 7, "polished_granite")
    # furniture
    for (yy, rol, s_) in ((78, "vis" if q > 0 else "wacht", 5), (92, "wacht", 6), (106, "wacht" if q > 0 else "herberg", 7)):
        N.ring_wand(W, cx, cz, 5.2 if yy < 106 else 10.3, yy, rol, s_ + q, [(-40, 40), (140, 220), (250, 290), (60, 100)] if yy == 92 else [(60, 120), (240, 300)], .5 if yy < 106 else .35, r_in=4.3 if yy < 106 else 9.4)
    for d in (-1, 1):
        F.vaandel(W, bx + d * 4, 101, bz + 5, 0, 5, 7, "beer")
        W.vul(bx + d * 4 - 2, 101, bz + 5, bx + d * 4 + 2, 101, bz + 5, stam("stripped_dark_oak_log", "x"))
        N.kroon(W, bx + d * 4, 102, bz + 5, 0, "dark_oak_fence", "dark_oak_fence")
    if q < 0:
        for (dx, dz) in ((-4, 2), (-4, -2)):                 # the winch of the harbour chain
            W.vul(bx + dx, 78, bz + dz, bx + dx, 79, bz + dz, "cobbled_deepslate")
        W.vul(bx - 4, 79, bz - 1, bx - 4, 79, bz + 1, stam("stripped_dark_oak_log", "z"))
        W.zet(bx - 4, 80, bz, "spruce_planks")
    for (dx, dz, f) in ((-2, 2, "south"), (0, 2, "south"), (2, 2, "south")):
        N.bed(W, bx + dx, 92, bz + dz, f, "red" if q < 0 else "yellow")
    N.zet_meubel(W, bx - 1, 92, bz + 3, "lantern+barrel")
    N.zet_meubel(W, bx + 1, 92, bz + 3, "lantern+barrel")
    N.tafel(W, bx - 1, 78, bz - 1, 3, "x", "spruce", True, (N.KANDEL, "cake[bites=3]", None))
    N.tafel(W, bx - 1, 106, bz - 1, 3, "x", "spruce", True, (N.KANDEL, None, "cake[bites=1]"))
    for yy in (84, 98, 109):
        N.kroon(W, bx, yy + (6 if yy < 109 else 0), bz, 2 if yy < 109 else 0)
    F.vlaggenstok(W, bx, 111, bz, 8, VL, w=4, hh=2)
    W.anker("z8_bastion_w" if q < 0 else "z8_bastion_o", bx + k * 4, 92, bz, 270 if k > 0 else 90, "brugzaal van het bastion")
    W.anker("z8_bastion_w_dak" if q < 0 else "z8_bastion_o_dak", bx + 3, 111, bz + 3, 180, "dak van het bastion (uitkijk)")


def haven(W):
    # jetties from the quay into the bowl, with an opening in the parapet and a half step
    for hk in (-152, -112, -62, -26):
        (x0, z0), (x1, z1) = P(38.5, hk), P(22, hk)
        B.steiger(W, (x0, z0), (x1, z1), 65, 3)
        kade_opening(W, hk, 2.4)
    # the long jetty to the lighthouse: straight north-south at x = CX (from the quay at z -49 to the rock at z -25)
    ix, iz = int(BEERV[0]), int(BEERV[1])
    B.steiger(W, (ix + .5, -48.5), (ix + .5, -25), 65, 3)
    kade_opening(W, -90, 2.4)
    for e in (-1, 0, 1):                                     # 65 -> 69 (the door sill)
        for k in range(4):
            W.vul(ix + e, 62, -26 + k, ix + e, 64 + k, -26 + k, "smooth_sandstone")
            W.zet(ix + e, 65 + k, -26 + k, trap("smooth_sandstone", "south"))
            W.vul(ix + e, 66 + k, -26 + k, ix + e, 69 + k, -26 + k, None)
    W.vul(ix - 1, 68, -22, ix + 1, 68, -20, "smooth_sandstone")
    W.vul(ix - 1, 69, -22, ix + 1, 71, -20, None)
    reuzenbeer(W, BEERV[0], BEERV[1], 62)
    for e in (-1, 0, 1):
        for k in range(4):
            W.vul(ix + e, 66 + k, -26 + k, ix + e, 69 + k, -26 + k, None)
            W.vul(ix + e, 62, -26 + k, ix + e, 64 + k, -26 + k, "smooth_sandstone")
            W.zet(ix + e, 65 + k, -26 + k, trap("smooth_sandstone", "south"))
        W.vul(ix + e, 69, -22, ix + e, 71, -19, None)
        W.vul(ix + e, 68, -22, ix + e, 68, -19, "smooth_sandstone")
    B.boot(W, CX - 24, CZ + 8, 63, 14, 60, orde="beer")
    B.boot(W, CX + 24, CZ - 8, 63, 13, 110, orde="beer")
    B.boot(W, CX + 10, CZ + 72, 63, 20, 250, orde="beer")
    B.boot(W, CX - 80, CZ + 84, 63, 12, 20, zeil=("white", "red"))
    # hoists: one per terrace (z8_katrol_1..3) and one more for the picture
    for i, (hk, r, yt, last, diep) in enumerate(((-70, 39.6, 66, "krat", 7), (-98, 50.4, 80, "krat", 13), (-146, 60.4, 92, "ketel", 15), (-40, 60.4, 92, "krat", 16))):
        px, pz = P(r, hk)
        B.takel(W, px, yt, pz, hk + 180, 9, diep, last)
        if i < 3:
            for (dx, dz) in ((2, 2), (-2, 2), (2, -2), (-2, -2), (2, 0), (-2, 0), (0, 2), (0, -2)):
                if math.hypot(px + dx - CX, pz + dz - CZ) > r and W.leeg(px + dx, yt, pz + dz) and W.leeg(px + dx, yt + 1, pz + dz) and not W.leeg(px + dx, yt - 1, pz + dz):
                    W.anker("z8_katrol_%d" % (i + 1), px + dx, yt, pz + dz, 0, "bij de katrol van terras %d" % (i + 1))
                    break
    # fish, nets and barrels on the quay
    for i, hk in enumerate((-141, -139, -122, -101, -80, -52, -48, -14)):
        px, pz = P(39.6, hk)
        if W.leeg(px, 66, pz):
            N.zet_meubel(W, px, 66, pz, (N.VAT, "lantern+barrel", "dried_kelp_block", "hay_block[axis=y]")[i % 4])
    px, pz = P(40.5, -118)
    W.anker("z8_zoutbaard_plek", px, 66, pz, 270, "Schipper Zoutbaard op de kade")
    px, pz = P(24, -112)
    W.anker("z8_haven", px, 65, pz, 0, "steigers in de kom")


def kade_opening(W, hk, half):
    """Open the quay's parapet (r 37-38.1) over half blocks on both sides and make the half step 65 -> 65.5 -> 66."""
    a = math.radians(hk)
    c, s = math.cos(a), math.sin(a)
    for t in np.arange(36.6, 39.2, .4):
        for w in np.arange(-half + .6, half - .5, .5):
            x, z = CX + c * t - s * w, CZ + s * t + c * w
            d = math.hypot(math.floor(x) + .5 - CX, math.floor(z) + .5 - CZ)
            if d < 36.9 or d > 38.6:
                continue
            W.vul(x, 66, z, x, 68, z, None)
            W.zet(x, 65, z, plaat("brick"))
            W.zet(x, 64, z, RS)


def stadsleven(W):
    """Bears to hug and other folk: only places (listed), on the terraces and squares."""
    pts = []
    for (r, yt) in ((40.5, 66), (50.8, 80), (60.8, 92)):
        for hk in range(-168, -6, 18):
            hk2 = hk + (r % 7)
            px, pz = P(r, hk2)
            if W.leeg(px, yt, pz) and W.leeg(px, yt + 1, pz) and not W.leeg(px, yt - 1, pz):
                pts.append((px, yt, pz))
    for i, (px, yt, pz) in enumerate(pts):
        if i % 3 == 0 and sum(k.startswith("z8_beer_knuffel_") for k in W.ankers) < 8:
            n = sum(k.startswith("z8_beer_knuffel_") for k in W.ankers) + 1
            W.anker("z8_beer_knuffel_%d" % n, px, yt, pz, 0, "beer om te omhelzen (terras %d)" % yt)
        F.beer(W, px, yt, pz, 0)


# ================================================================================================ standalone
def proefland(x1=4700, z1=-230, x2=5000, z2=134, y1=44, y2=180):
    """A window with the real mainland (plan_vl) + terrein(), for pictures and checks before plan8 exists."""
    sys.path.insert(0, os.path.join(A.VR, "vasteland"))
    import plan_vl as PL
    W = A.Venster(x1, z1, x2, z2, y1, y2)
    X, Z = np.meshgrid(np.arange(x1, x2) + .5, np.arange(z1, z2) + .5, indexing="ij")
    c = PL.kolom(np.floor(X), np.floor(Z))
    h, w, rots = terrein(X, Z, c["h"] + 1.0, c["w"] > 0)
    hi = np.floor(h + .5).astype(int)
    opp = np.full(hi.shape, W.id("grass_block[snowy=false]"), np.uint16)
    opp[rots] = W.id("stone")
    zand = w | (hi < 66)
    opp[zand] = W.id("sand")
    ond = np.where(zand, W.id("sand"), W.id("dirt")).astype(np.uint16)
    W.vul_kolommen(hi, w, opp_ids=opp, onder_ids=ond)
    return W


def main():
    import keuring
    W = proefland()
    W.spoor()
    bouw(W)
    A.log("gebouwd, palet", len(W.pal), "aangeraakt", int(W.raak.sum()))
    if "keur" in sys.argv or len(sys.argv) == 1:
        keuring.keur(W, (POORT[0], Y0, -168), doos=DOOS)
        keuring.water_open(W)
    if "tegels" in sys.argv:
        A.maak_tegels(W, os.environ["Z8UIT"] + "/tegels_beer")
    if "lijst" in sys.argv:
        A.schrijf_lijsten(W, os.environ["Z8UIT"] + "/beer.json")
    if "bewaar" in sys.argv:
        np.savez(os.environ["Z8UIT"] + "/beer.npz", v=W.v, pal=np.array(W.pal), o=np.array(W.o))
    return W


if __name__ == "__main__":
    main()
