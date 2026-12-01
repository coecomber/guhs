"""De Etagetaart (Orde van de Das): five ever smaller decks, a far too high flat facade, a striped skirt, everything too neat.

From renders-ridders/_bron/das.py scene b (das_b.png, das_b_ooghoogte.png), on real blocks and finished inside. Fixed world coordinates,
centre (5650, -270), ground (feet) 76:
  terrein(X, Z, h, water)   the round hill with a flat top: for plan8, before the castle is drawn
  bouw(W, x, y, z)          draws everything (+ anchors z8_das_*); x, y, z only move it as a whole
Decks (feet): 85 (gate), 98, 112, 126, 139, pavilion 151. The hints that it is a machine: wheel bulges with geraniums, iron seams, the
skirt that just misses the ground, wheel chocks, bare wood, struts and paint pots at the back, two tracks under a grass mat.
Standalone (pictures + checks): python burcht_das.py [keur] [tegels] [lijst]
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
from rvorm import trap, plaat, stam, luik, lantaarn, PI, BLAD  # noqa: E402

CX, CZ = 5650, -270
G = 76
MIDDEN = (CX, G, CZ)
DOOS = (5540, -352, 5740, -188)
WITH = Mix(("white_concrete", 66), ("pale_oak_planks", 34), seed=3, vlek=5)
ZWART = "black_concrete"
LIJST = "smooth_quartz"
VL = ((28, 28, 32), (244, 244, 244))
GLAS = "gray_stained_glass"
HOUT = Mix(("oak_planks", 6), ("spruce_planks", 2), ("stripped_oak_log[axis=y]", 1), seed=2)
HX, HZ, HROK = 35, 28, 9
Y1 = G + HROK                                           # gate deck
TIERS = [(HX, HZ, 13), (27, 21, 14), (20, 15, 14), (13, 10, 13), (7, 6, 12)]
YD = [85, 98, 112, 126, 139]
TOP = 151
GX = CX - HX - 2                                        # the facade (two thick: GX, GX + 1)
WIELEN = [CX - 25, CX - 8, CX + 8, CX + 25]
TULP = "potted_white_tulip"
KALK = Mix(("calcite", 3), ("white_concrete_powder", 1), ("diorite", 1), seed=3)


def terrein(X, Z, h, water):
    """Like burcht_beer.terrein: (h, water, rots). Flat round hill at 76, slope ~110 wide; only x 5440..5850, z -470..-70 changes."""
    h, water = np.array(h, float), np.array(water, bool)
    h0 = h.copy()
    d = np.hypot((X - CX) / 84, (Z - CZ + 4) / 72)
    s = (d - 1) * 78 + 7 * vnoise(X, Z, 60, 17)
    f = 1 - glad(0, 100, s)
    h = np.where(water, h, np.maximum(h, h + (G - .4 - h) * f))
    t = np.arctan2(Z - CZ, X - CX)
    rng = np.random.RandomState(3)
    q = 1 + sum(.04 * rng.uniform(-1, 1) * np.sin((k + 2) * t + rng.uniform(0, 6.3)) for k in range(5))
    dd = ((np.abs(X - CX) / (92 * q)) ** 3 + (np.abs(Z - CZ) / (82 * q)) ** 3) ** (1 / 3)
    fp = 1 - glad(0, 30, (dd - 1) * 87)
    h = np.where(water, h, np.maximum(h, h + (G - h) * fp))
    vlak = (np.abs(X - CX) < 86) & (np.abs(Z - CZ) < 72)
    h = np.where(vlak, G, h)
    water &= ~vlak
    buiten = (X < 5440) | (X > 5850) | (Z < -470) | (Z > -70)
    return np.where(buiten, h0, h), water, np.zeros(h.shape, bool)


# ================================================================================================ parts
def streep(W, per=3, kaal=None):
    def f(x, y, z):
        u = np.floor((x + z) / per) % 2
        out = np.where(u == 0, W.matid(WITH, x, y, z), W.matid(ZWART, x, y, z))
        if kaal is not None:
            out = np.where(kaal(x, y, z), W.matid(HOUT, x, y, z), out)
        return out.astype(np.uint16)
    return f


def schaak(W, p=2, a="smooth_quartz", b="polished_blackstone"):
    return lambda x, y, z: np.where((np.floor(x / p) + np.floor(z / p)) % 2 == 0, W.id(a), W.id(b)).astype(np.uint16)


def dek(W, x1, z1, x2, z2, y, h, kaal=None, kant=True, per=3, raam=True, rand=True, hol=True):
    W.vul(x1, y, z1, x2, y + h - 1, z2, streep(W, per, kaal))
    if hol:
        W.vul(x1 + 2, y, z1 + 2, x2 - 2, y + h - 1, z2 - 2, None)
    W.vul(x1, y + h - 1, z1, x2, y + h - 1, z2, "smooth_quartz")
    for (a, c) in ((x1, z1), (x2, z1), (x1, z2), (x2, z2)):
        W.vul(a - 1, y, c - 1, a + 1, y + h, c + 1, ZWART)
    if rand:
        for (yy, u) in ((y, 1), (y + h - 1, 1)):
            for q in (z1 - u, z2 + u):
                W.vul(x1 - u, yy, q, x2 + u, yy, q, LIJST)
            for q in (x1 - u, x2 + u):
                W.vul(q, yy, z1 - u, q, yy, z2 + u, LIJST)
    if raam:
        for yy in range(y + 3, y + h - 3, 6):
            for a in range(x1 + 4, x2 - 2, 6):
                for q, o in ((z1, -1), (z2, 1)):
                    W.vul(a - 1, yy - 1, q, a + 2, yy + 3, q, LIJST)
                    W.vul(a, yy, q, a + 1, yy + 2, q, GLAS)
                    W.vul(a, yy, q - o, a + 1, yy + 2, q - o, None)
                    W.vul(a - 1, yy - 1, q + o, a + 2, yy - 1, q + o, luik("pale_oak", "south" if o > 0 else "north", False, "top"))
                    W.vul(a, yy, q + o, a + 1, yy, q + o, TULP)
            for a in range(z1 + 4, z2 - 2, 6):
                for q, o in ((x1, -1), (x2, 1)):
                    W.vul(q, yy - 1, a - 1, q, yy + 3, a + 2, LIJST)
                    W.vul(q, yy, a, q, yy + 2, a + 1, GLAS)
                    W.vul(q - o, yy, a, q - o, yy + 2, a + 1, None)
                    W.vul(q + o, yy - 1, a - 1, q + o, yy - 1, a + 2, luik("pale_oak", "east" if o > 0 else "west", False, "top"))
                    W.vul(q + o, yy, a, q + o, yy, a + 1, TULP)
    if kant:
        yt = y + h
        for a in range(x1 - 1, x2 + 2):
            for q in (z1 - 1, z2 + 1):
                W.zet(a, yt, q, ZWART)
                if (a - x1 + 1) % 4 < 2:
                    W.vul(a, yt, q, a, yt + 1, q, LIJST)
        for a in range(z1 - 1, z2 + 2):
            for q in (x1 - 1, x2 + 1):
                W.zet(q, yt, a, ZWART)
                if (a - z1 + 1) % 4 < 2:
                    W.vul(q, yt, a, q, yt + 1, a, LIJST)


def vtoren(W, cx, cz, y, h, r, dak_h=None, per=2):
    """Square tower with a pyramid roof, all exactly alike (solid inside)."""
    dek(W, cx - r, cz - r, cx + r, cz + r, y, h, None, per=per, raam=False, hol=False)
    for yy in range(y + 4, y + h - 4, 6):
        for q in (cz - r, cz + r):
            W.vul(cx - 1, yy - 1, q, cx + 1, yy + 3, q, LIJST)
            W.vul(cx, yy, q, cx, yy + 2, q, GLAS)
        for q in (cx - r, cx + r):
            W.vul(q, yy - 1, cz - 1, q, yy + 3, cz + 1, LIJST)
            W.vul(q, yy, cz, q, yy + 2, cz, GLAS)
    yt = y + h + 2
    dh = dak_h or (r + 1) * 2
    for k in range(dh):
        b = int(round((r + .9) * (1 - k / dh)))
        W.vul(cx - b, yt - 1 + k, cz - b, cx + b, yt - 1 + k, cz + b, "deepslate_tiles")
    F.vlaggenstok(W, cx, yt + dh - 1, cz, 5, VL, w=3, stok=(220, 220, 226))


def blokheg(W, x1, z1, x2, z2, y, h=1, blad="oak"):
    W.vul(x1, y, z1, x2, y + h - 1, z2, BLAD(blad), keep=True)


def blokboom(W, x, y, z, s=1):
    W.vul(x, y, z, x, y + 2, z, stam("dark_oak_log"))
    W.vul(x - s, y + 3, z - s, x + s, y + 3 + 2 * s, z + s, BLAD("oak"))


def wiel(W, cx, cy, cz, r, as_="x", dik=2):
    """Wooden wheel with an iron tyre (axle along x)."""
    R_ = r + 2
    f = (lambda x, y, z: (z - cz, y - cy, x - cx)) if as_ == "x" else (lambda x, y, z: (x - cx, y - cy, z - cz))
    box = (cx - R_, cy - R_, cz - R_, cx + R_, cy + R_, cz + R_)

    def deel(t):
        def m(x, y, z):
            a, b, c = f(x, y, z)
            d, h = np.hypot(a, b), np.arctan2(b, a)
            s = np.abs(c) <= dik / 2
            if t == 0:
                return s & (d <= r)
            if t == 1:
                return s & (d < r - 1.6) & (d > 1.4) & (np.abs(((h / PI * 4 + .5) % 1.0) - .5) > .24)
            if t == 2:
                return s & (d <= r) & (d > r - 1.1)
            return (np.abs(c) <= dik / 2 + .6) & (d <= 1.5)
        return m
    W.vorm(*box, deel(0), Mix(("dark_oak_planks", 3), ("spruce_planks", 2), seed=3))
    W.vorm(*box, deel(1), None)
    W.vorm(*box, deel(2), Mix(("polished_blackstone", 3), ("polished_deepslate", 2), seed=2))
    W.vorm(*box, deel(3), "iron_block")


def rok(W, x1, z1, x2, z2, y, h, wielen, wr):
    """Painted plank skirt all round, with bulges where the wheels are and a suspiciously level hem (half blocks that miss the grass)."""
    def f(x, yy, z):
        u = np.floor((x + z) / 2) % 2
        return np.where(u == 0, W.matid(WITH, x, yy, z), W.id(ZWART)).astype(np.uint16)
    W.vul(x1, y, z1, x2, y + h - 1, z2, f)
    W.vul(x1 + 2, y, z1 + 2, x2 - 2, y + h - 2, z2 - 2, "spruce_planks")
    for q in (z1, z2):
        W.vul(x1, y, q, x2, y, q, plaat("pale_oak", "top"))
    for q in (x1, x2):
        W.vul(q, y, z1, q, y, z2, plaat("pale_oak", "top"))
    for i, wx in enumerate(wielen):
        for q, o in ((z1, -1), (z2, 1)):
            for k in (1, 2):
                W.vorm(wx - wr, y, q + o * k - 1, wx + wr, y + h, q + o * k + 1,
                       lambda X, Y, Z, wx=wx, q=q, o=o, k=k: ((X - wx) ** 2 + (Y - y - .5) ** 2 <= (wr - .8 * k) ** 2) & (np.abs(Z - (q + o * k) - .5) < .51) & (Y > y + .4), f)
            W.vul(wx - 1, y + wr - 1, q + o, wx + 1, y + wr - 1, q + o, "grass_block[snowy=false]")
            W.vul(wx - 1, y + wr, q + o, wx + 1, y + wr, q + o, "red_tulip")
            # wheel chocks on the grass, painted white (a hint you can see from the front)
            for s_ in (-1, 1):
                for k in (1, 2):
                    W.zet(wx + s_ * (wr + 0), y, q + o * k, trap("smooth_quartz", "west" if s_ > 0 else "east"))
    for a in range(x1 + 8, x2, 16):                        # iron seams
        for q in (z1, z2):
            W.vul(a, y + 1, q, a, y + h - 1, q, "iron_block")
    for a in (z1 + 10, z2 - 10):
        W.vul(x1, y + 1, a, x1, y + h - 1, a, "iron_block")


# ================================================================================================ the castle
def bouw(W, x=MIDDEN[0], y=MIDDEN[1], z=MIDDEN[2]):
    W = W.verschoven(x - MIDDEN[0], y - MIDDEN[1], z - MIDDEN[2])
    grond(W)
    buitenkant(W)
    gevel(W)
    binnen(W)
    dakterrassen(W)
    achterkant(W)
    tuinen(W)
    voorplein(W)
    return W


def grond(W):
    """White lanes, and the two dead straight tracks to the east that nobody notices."""
    b = W.box(CX - 86, G - 1, CZ - 72, CX + 90, G - 1, CZ + 72)
    sl, x, y, z = b
    X, Z = np.abs(x + .5 - CX), np.abs(z + .5 - CZ)
    rond = (X < HX + 12) & (Z < HZ + 9) & ~((X < HX + 8) & (Z < HZ + 5))
    laan = (Z < 3.5) & (x + .5 < CX - HX) & (x + .5 > CX - 86)
    dwars = (X < 2) & (Z >= HZ + 8) & (Z < 60) & False
    gras = [W.id("grass_block[snowy=false]"), W.id("dirt"), W.id("stone"), W.id("sand")]
    W.put(sl, rond | laan | dwars, KALK, x, y, z, alleen=gras)
    spoor = (np.abs(Z - HZ - 1.5) < 2.0) & (x + .5 > CX + HX + 4) & (hash3(x, 0 * x, z, 5) < .8)
    W.put(sl, spoor, Mix(("coarse_dirt", 4), ("rooted_dirt", 2), ("packed_mud", 1), seed=2, vlek=3), x, y, z, alleen=gras)


def buitenkant(W):
    rok(W, CX - HX, CZ - HZ, CX + HX, CZ + HZ, G, HROK, WIELEN, 7)
    W.vul(CX - HX + 1, Y1 - 1, CZ - HZ + 1, CX + HX - 1, Y1 - 1, CZ + HZ - 1, "spruce_planks")
    for i, (a, b, h) in enumerate(TIERS):
        y = YD[i]
        kaal = (lambda x, yy, z, a=a, y=y: (x > CX + a - 6 - ((yy - y) % 3)) & (yy > y + 1)) if i < 4 else None
        dek(W, CX - a, CZ - b, CX + a, CZ + b, y, h, kaal, per=3)
        W.vul(CX - a, y + h - 1, CZ - b, CX + a, y + h - 1, CZ + b, schaak(W))
        if i < 4:
            r = 3 if i < 2 else 2
            for (sx, sz) in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
                vtoren(W, CX + sx * a, CZ + sz * b, y, h + 10 - i, r, 9 - i)
    # top: throne pavilion
    yt = TOP
    for (sx, sz) in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
        W.vul(CX + sx * 5, yt, CZ + sz * 4, CX + sx * 5, yt + 6, CZ + sz * 4, "quartz_pillar[axis=y]")
    for k in range(9):
        b_ = int(round(8 * (1 - k / 9)))
        W.vul(CX - b_, yt + 7 + k, CZ - b_, CX + b_, yt + 7 + k, CZ + b_, "polished_blackstone" if (k // 2) % 2 else "deepslate_tiles")
    W.vul(CX - 4, yt + 7, CZ - 3, CX + 4, yt + 7, CZ + 3, "smooth_quartz")
    F.vlaggenstok(W, CX, yt + 16, CZ, 9, VL, w=7, hh=3.4, stok=(220, 220, 226))
    W.vul(CX + 3, yt, CZ - 2, CX + 4, yt, CZ + 2, LIJST)
    for q in (-2, -1, 0, 1, 2):
        W.zet(CX + 2, yt, CZ + q, trap("smooth_quartz", "east"))
    W.vul(CX + 4, yt + 1, CZ - 1, CX + 4, yt + 4, CZ + 1, "guhs:gatenkaas")
    W.zet(CX + 3, yt + 1, CZ, trap("quartz", "east"))
    for (a, b) in ((-3, -3), (-3, 3)):
        N.kroon(W, CX + a, yt + 6, CZ + b, 1)
    # chimneys dressed up as towers (the middle one really smokes)
    for dz in (-14, 0, 14):
        W.omw(CX + 30, CZ + dz, Y1, [2.6] * 62, ZWART)
        W.omw(CX + 30, CZ + dz, Y1 + 50, [1.4] * 12, None)
        W.omw(CX + 30, CZ + dz, Y1 + 61, [3.4, 3.4, 2.8], "smooth_quartz", hol=1.6)
        W.omw(CX + 30, CZ + dz, Y1 + 57, [1.6], "hay_block[axis=y]")
        if dz == 0:
            W.zet(CX + 30, Y1 + 58, CZ, "campfire[facing=north,lit=true,signal_fire=true,waterlogged=false]")
            W.beweeg("rook", CX + 30, Y1 + 63, CZ)


def gevel(W):
    """The far too high flat facade on the west side, with painted windows and the badger's head over the gate."""
    gx, y1 = GX, Y1
    for zz in range(CZ - 22, CZ + 23):
        t = abs(zz - CZ)
        top = y1 + 13 + int(max(0, (24 - t) * .62)) + (4 if t % 16 < 2 else 0)
        W.vul(gx, y1, zz, gx, top, zz, streep(W, 3))
        W.vul(gx + 1, y1, zz, gx + 1, top, zz, HOUT if t > 4 else streep(W, 3))     # the back side was never painted
        W.vul(gx, top, zz, gx + 1, top, zz, LIJST)
    for q in (-22, 22):                                                            # its edges: bare wood, you see how thin it is
        W.vul(gx, y1, CZ + q, gx + 1, y1 + 13, CZ + q, HOUT)
    for (q, yy) in ((-16, 5), (-9, 5), (9, 5), (16, 5), (-9, 14), (9, 14), (0, 20)):
        W.vul(gx, y1 + yy - 1, CZ + q - 2, gx, y1 + yy + 5, CZ + q + 2, LIJST)
        W.vul(gx, y1 + yy, CZ + q - 1, gx, y1 + yy + 4, CZ + q + 1, ZWART)
        W.vul(gx, y1 + yy + 2, CZ + q - 1, gx, y1 + yy + 2, CZ + q + 1, "light_gray_concrete")
    # props behind it, standing on the first deck
    for q in (-18, -12, 12, 18):
        W.balk((gx + 2.5, YD[1] + 6, CZ + q + .5), (gx + 7.5, YD[1], CZ + q + .5), .8, (150, 112, 70))
    kop = lambda X, Y, Z: (((Z - CZ - .5) / 5.4) ** 2 + ((Y - y1 - 15) / 5.6) ** 2 < 1)
    W.vorm(gx - 2, y1 + 9, CZ - 6, gx, y1 + 21, CZ + 7, kop, "white_concrete")
    for q in (-1, 1):
        W.vorm(gx - 2, y1 + 9, CZ - 6, gx, y1 + 21, CZ + 7, lambda X, Y, Z, q=q: (np.abs((Z - CZ - .5) - q * 2.6) < 1.6) & (Y > y1 + 12.5) & kop(X, Y, Z), ZWART)
        W.vul(gx - 2, y1 + 15, CZ + q * 3, gx - 2, y1 + 15, CZ + q * 3, "white_concrete")
        W.vul(gx - 1, y1 + 19, CZ + q * 5 - (1 if q < 0 else 0), gx, y1 + 20, CZ + q * 5 + (1 if q > 0 else 0), ZWART)      # ears
    W.vul(gx - 3, y1 + 11, CZ, gx - 2, y1 + 12, CZ, ZWART)
    F.poort(W, gx + 2, CZ + .5, y1, 0, 7, 9, 9)
    W.vul(gx, y1 - 1, CZ - 3, gx + 4, y1 - 1, CZ + 3, LIJST)
    W.vul(gx + 2, y1 + 6, CZ - 3, gx + 2, y1 + 8, CZ + 3, "iron_bars", keep=True)
    for q in (-13, 13):
        F.vaandel(W, gx - 1, y1 + 14, CZ + q, 90, 7, 12, "das")
    # stairs up to the gate
    B.helling(W, (gx - 20, G, CZ + .5), (gx + .5, y1, CZ + .5), 7, "smooth_quartz", plaat("smooth_quartz"), onder=G - 1)
    for q in (-4, 4):
        for k in range(21):
            h = G + 9 * k / 20.5
            xx = gx - 20 + k
            W.vul(xx, G - 1, CZ + q, xx, math.floor(h) - 1, CZ + q, LIJST)
            W.zet(xx, math.floor(h), CZ + q, LIJST if k % 4 == 0 else "quartz_slab[type=bottom,waterlogged=false]")
            if k % 8 == 0:
                W.zet(xx, math.floor(h) + 1, CZ + q, lantaarn())


def _trapgat(W, x, z, y, n, f, breed, hout="smooth_quartz", zij="rechts"):
    """Straight stair of n steps with a railing of quartz walls round the hole on the upper floor."""
    N.trap_recht(W, x, z, y, f, n, breed, hout, None, zij, vrij=4)
    dx, dz = F.RICHT[f]
    sx, sz = F.RICHT[N.LOOP[f]]
    if zij == "links":
        sx, sz = -sx, -sz
    yy = y + n
    for k in range(n - 5, n):
        for s in (-1, breed):
            W.zet(x + dx * k + sx * s, yy, z + dz * k + sz * s, "polished_blackstone_wall", keep=True)
    for s in range(-1, breed + 1):
        W.zet(x + dx * (n - 6) + sx * s, yy, z + dz * (n - 6) + sz * s, "polished_blackstone_wall", keep=True)


def lampen(W, x1, z1, x2, z2, y, stap=8):
    for a in range(x1, x2 + 1, stap):
        for c in range(z1, z2 + 1, stap):
            if W.leeg(a, y, c) and not W.leeg(a, y + 1, c):
                N.kroon(W, a, y, c, 1)


def wand(W, x1, z1, x2, z2, y, h, mat=None):
    W.vul(x1, y, z1, x2, y + h - 1, z2, mat or "white_concrete")
    W.vul(x1, y, z1, x2, y, z2, ZWART)
    W.vul(x1, y + h - 1, z1, x2, y + h - 1, z2, LIJST)


def doorgang(W, x, z, y, as_, breed=3, h=4):
    n = breed // 2
    if as_ == "x":
        W.vul(x, y, z - n, x, y + h - 1, z + n, None)
        W.vul(x, y + h, z - n - 1, x, y + h, z + n + 1, LIJST)
    else:
        W.vul(x - n, y, z, x + n, y + h - 1, z, None)
        W.vul(x - n - 1, y + h, z, x + n + 1, y + h, z, LIJST)


def nepdeur(W, x, z, y, f, tekst):
    """Iron fake door in a wall (opens never) with a sign that explains too much. f = side it looks to."""
    for k, hf in ((0, "lower"), (1, "upper")):
        W.zet(x, y + k, z, "iron_door[facing=%s,half=%s,hinge=left,open=false,powered=false]" % (F.TEGEN[f], hf))
    dx, dz = F.RICHT[f]
    W.deurregel("z8_das_nepdeur_%d" % (len(W.deuren) + 1), x, y, z, "ijzeren nepdeur, gaat nooit open (massieve muur erachter)")
    W.bord(x + dx, y + 2, z + dz, tekst, hout="pale_oak", muur=f)


def binnen(W):
    # ---------------------------------------------------------------- deck 1 (85): hall, tea room, dining hall, kitchen, 'cupboards'
    y = YD[0]
    W.vul(CX - 33, y - 1, CZ - 26, CX + 33, y - 1, CZ + 26, schaak(W, 2))
    wand(W, CX + 14, CZ - 26, CX + 14, CZ + 26, y, 12)                                # east wall: behind it the 'cupboards' (solid)
    W.vul(CX + 15, y, CZ - 26, CX + 33, y + 11, CZ + 26, Mix(("spruce_planks", 3), ("dark_oak_planks", 1), seed=4))
    for dz in (-14, 0, 14):
        W.omw(CX + 30, CZ + dz, Y1, [2.6] * 12, ZWART)
    for (q, t) in ((-20, ["BEZEMS", "(echt)"]), (-8, ["NOG MEER", "BEZEMS"]), (8, ["GEEN MOTOR", "alleen bezems"]), (20, ["DROOGREK", "niet openen", "het is nat"])):
        nepdeur(W, CX + 14, CZ + q, y, "west", t)
    for q in (-10, 10):                                                              # two long walls: north and south wing
        wand(W, CX - 33, CZ + q, CX + 13, CZ + q, y, 12)
        doorgang(W, CX - 24, CZ + q, y, "z")
        doorgang(W, CX + 2 if q < 0 else CX + 4, CZ + q, y, "z")
    for q in (-1, 1):                                                                # cross walls in both wings
        wand(W, CX - 10, CZ + q * 11 if q > 0 else CZ - 26, CX - 10, CZ + q * 26 if q > 0 else CZ - 11, y, 12)
        doorgang(W, CX - 10, CZ + q * 18, y, "x")
    # entrance hall: two dead straight rows of pillars, chairs all facing the same way
    for a in range(CX - 30, CX - 9, 5):
        for q in (-7, 7):
            W.vul(a, y, CZ + q, a, y + 11, CZ + q, "quartz_pillar[axis=y]")
            W.zet(a, y, CZ + q, "chiseled_quartz_block")
    for a in range(CX - 28, CX - 12, 3):
        for q in (-8, 8):
            W.zet(a, y, CZ + q, trap("pale_oak", "north" if q < 0 else "south"))
    W.vul(CX - 33, y, CZ - 1, CX - 10, y, CZ + 1, "black_carpet", keep=True)
    W.vul(CX - 33, y, CZ, CX - 10, y, CZ, "white_carpet")
    W.bord(CX - 31, y, CZ - 4, ["WELKOM", "Wij zijn nu", "gezellig.", "Tot vijf uur."], hout="pale_oak", rot=4)
    for q in (-1, 1):
        for a in (CX - 26, CX - 16):
            F.vaandel(W, a, y + 9, CZ + q * 9, 0, 5, 7, "das")
    # the great stair up to deck 2
    _trapgat(W, CX - 5, CZ - 2, y, 13, "east", 5)
    lampen(W, CX - 30, CZ - 5, CX - 6, CZ + 5, y + 11, 5)
    lampen(W, CX + 10, CZ - 8, CX + 12, CZ + 8, y + 11, 8)
    # north-west: the tea room (z8_das_thee)
    for a in range(CX - 31, CX - 12, 6):
        for c in (CZ - 23, CZ - 15):
            if abs(a - (CX - 24)) < 2 and c > CZ - 16:
                continue
            W.zet(a, y, c, plaat("pale_oak", "top"))
            W.zet(a, y + 1, c, "cake[bites=0]")
            for (dx, f) in ((-1, "west"), (1, "east")):
                W.zet(a + dx, y, c, trap("pale_oak", f))
    W.zet(CX - 19, y, CZ - 19, plaat("pale_oak", "top"))                               # the table of Recht
    W.zet(CX - 20, y, CZ - 19, plaat("pale_oak", "top"))
    W.zet(CX - 19, y + 1, CZ - 19, "guhs:theepotje" if False else N.KANDEL)
    W.zet(CX - 20, y + 1, CZ - 19, "cake[bites=0]")
    W.zet(CX - 18, y, CZ - 19, trap("pale_oak", "east"))
    W.zet(CX - 21, y, CZ - 19, trap("pale_oak", "west"))
    for a in range(CX - 32, CX - 11, 2):                                              # cups in a row, all exactly alike
        W.zet(a, y, CZ - 26, "pale_oak_planks")
        W.zet(a, y + 1, CZ - 26, "flower_pot" if a % 4 else TULP)
    W.bord(CX - 24, y + 5, CZ - 9, ["Theezaal", "Niet slurpen", "Wel gezellig"], hout="pale_oak", muur="south")
    lampen(W, CX - 30, CZ - 22, CX - 14, CZ - 14, y + 11, 8)
    W.anker("z8_das_thee", CX - 23, y, CZ - 20, 270, "theezaaltje (Ridder Recht op z8_recht_plek)")
    W.anker("z8_recht_plek", CX - 19, y, CZ - 21, 0, "Ridder Recht")
    # north-east: the kitchen nobody ever cooked in
    for a in range(CX - 7, CX + 12, 2):
        W.zet(a, y, CZ - 26, "smoker[facing=south,lit=false]" if (a - CX) % 4 else "furnace[facing=south,lit=false]")
        W.zet(a + 1, y, CZ - 26, "smooth_quartz")
        W.zet(a + 1, y + 1, CZ - 26, "flower_pot")
        W.vul(a, y + 1, CZ - 26, a, y + 1, CZ - 26, "quartz_slab[type=bottom,waterlogged=false]")
    W.vul(CX - 4, y, CZ - 19, CX + 8, y, CZ - 18, "smooth_quartz")
    for a in range(CX - 4, CX + 9, 4):
        W.zet(a, y + 1, CZ - 19, TULP)
        W.zet(a, y, CZ - 16, "water_cauldron[level=3]")
    W.bord(CX + 2, y + 5, CZ - 9, ["Keuken", "(voor de show)"], hout="pale_oak", muur="south")
    lampen(W, CX - 6, CZ - 22, CX + 10, CZ - 14, y + 11, 8)
    # south-west: dining hall, tables and plates to the millimetre
    for c in (CZ + 14, CZ + 18, CZ + 22):
        for a in range(CX - 31, CX - 14):
            if abs(a - (CX - 23)) < 2:
                continue
            W.zet(a, y, c, plaat("pale_oak", "top"))
            if a % 2 == 0:
                W.zet(a, y, c - 1, trap("pale_oak", "north"))
                W.zet(a, y, c + 1, trap("pale_oak", "south"))
                W.zet(a, y + 1, c, "white_candle[candles=1,lit=true,waterlogged=false]" if a % 4 else "flower_pot")
    W.bord(CX - 24, y + 5, CZ + 9, ["Eetzaal", "Kauwen: 32 keer", "Glimlachen: 2"], hout="pale_oak", muur="north")
    lampen(W, CX - 30, CZ + 14, CX - 14, CZ + 24, y + 11, 8)
    # south-east: the polishing room (smithy that is too clean)
    for (a, m) in ((-6, "smithing_table"), (-4, "anvil[facing=north]"), (-2, "grindstone[face=floor,facing=north]"), (0, "stonecutter[facing=north]"), (4, "blast_furnace[facing=north,lit=false]"),
                   (6, "blast_furnace[facing=north,lit=false]"), (8, "water_cauldron[level=3]"), (10, N.VAT)):
        W.zet(CX + a, y, CZ + 26, m)
    for a in range(CX - 6, CX + 12, 3):
        W.zet(a, y, CZ + 18, "iron_block")
        W.zet(a, y + 1, CZ + 18, "carved_pumpkin[facing=north]")
    W.bord(CX + 4, y + 5, CZ + 9, ["Poetskamer", "Harnassen hier", "Deuken verboden"], hout="pale_oak", muur="north")
    lampen(W, CX - 6, CZ + 14, CX + 10, CZ + 22, y + 11, 8)
    W.anker("z8_das", CX - 20, y, CZ + 3, 90, "onderste dek: ontvangsthal")
    W.anker("z8_das_eetzaal", CX - 23, y, CZ + 16, 180, "eetzaal")
    W.anker("z8_das_poetskamer", CX + 4, y, CZ + 22, 180, "poetskamer (smid van de Das)")
    # ---------------------------------------------------------------- deck 2 (98): dormitory, practice room, medal wall
    y = YD[1]
    for q in (-6, 6):
        wand(W, CX - 25, CZ + q, CX + 25, CZ + q, y, 13)
        doorgang(W, CX - 12, CZ + q, y, "z")
        doorgang(W, CX + 18, CZ + q, y, "z")
    for a in range(CX - 23, CX + 24, 3):                                              # north: forty beds, all made
        for c, f in ((CZ - 18, "north"), (CZ - 11, "north")):
            if c == CZ - 11 and abs(a - (CX - 12)) < 3:
                continue
            N.bed(W, a, y, c, f, "black" if (a // 3) % 2 else "white")
            N.zet_meubel(W, a + 1, y, c - 1, "flower_pot+smooth_quartz")
    W.bord(CX - 12, y + 5, CZ - 5, ["Slaapzaal", "Snurken alleen", "op vrijdag"], hout="pale_oak", muur="south")
    for a in range(CX - 22, CX + 24, 5):                                              # south: practising being lazy
        if abs(a - (CX - 12)) < 2 or abs(a - (CX + 18)) < 2:
            continue
        W.vul(a, y, CZ + 13, a + 1, y, CZ + 15, "white_wool")
        W.vul(a, y + 1, CZ + 13, a + 1, y + 1, CZ + 15, "black_carpet")
        W.vul(a, y, CZ + 16, a + 1, y, CZ + 16, plaat("smooth_quartz"))
    W.vul(CX - 6, y + 2, CZ + 19, CX + 6, y + 7, CZ + 19, "green_terracotta")
    W.vul(CX - 7, y + 1, CZ + 19, CX + 7, y + 1, CZ + 19, "pale_oak_planks")
    W.vul(CX - 7, y + 8, CZ + 19, CX + 7, y + 8, CZ + 19, "pale_oak_planks")
    for (a, t) in ((-4, ["LES 1", "Liggen.", "(recht)"]), (-1, ["LES 2", "Zuchten", "op de maat"]), (2, ["LES 3", "Gapen", "zie tekening"]), (5, ["LES 4", "Niets doen", "maar dan snel"])):
        W.bord(CX + a, y + 5, CZ + 18, t, hout="pale_oak", muur="north")
    W.bord(CX + 18, y + 5, CZ + 5, ["Oefenzaal", "LUI ZIJN", "14:00-14:05"], hout="pale_oak", muur="north")
    for c in range(CZ - 3, CZ + 5, 2):                                                # medal wall in the corridor, east end
        W.zet(CX + 24, y, c, "smooth_quartz")
        W.zet(CX + 24, y + 1, c, "gold_block")
        W.zet(CX + 25, y + 3, c, "gold_block")
        W.zet(CX + 25, y + 5, c, "gold_block")
    lampen(W, CX - 22, CZ - 4, CX + 22, CZ + 4, y + 12, 8)
    lampen(W, CX - 21, CZ - 15, CX + 21, CZ - 15, y + 12, 7)
    lampen(W, CX - 21, CZ + 11, CX + 21, CZ + 17, y + 12, 7)
    # stair 2 -> 3 (98 -> 112): along the corridor's north side, to the west
    _trapgat(W, CX + 6, CZ - 3, y, 14, "west", 3)
    W.anker("z8_das_slaapzaal", CX - 12, y, CZ - 14, 0, "slaapzaal")
    W.anker("z8_das_oefenzaal", CX - 1, y, CZ + 17, 0, "oefenzaal lui zijn")
    # ---------------------------------------------------------------- deck 3 (112): trophy room
    y = YD[2]
    for a in range(CX - 16, CX + 17, 4):
        for c in (CZ - 12, CZ + 12):
            W.zet(a, y, c, "chiseled_quartz_block")
            W.zet(a, y + 1, c, ("gold_block", "guhs:gatenkaas", "raw_gold_block", "gold_block")[((a - CX) // 4) % 4])
            W.zet(a, y + 2, c, N.KANDEL) if ((a - CX) // 4) % 2 else None
    for a in range(CX - 14, CX + 15, 7):
        W.vul(a, y, CZ - 8, a, y + 12, CZ - 8, "quartz_pillar[axis=y]")
        W.vul(a, y, CZ + 9, a, y + 12, CZ + 9, "quartz_pillar[axis=y]")
    for (a, t) in ((-12, ["Medaille 1-100", "voor: meedoen"]), (-4, ["Medaille 101-200", "voor: nog eens", "meedoen"]), (4, ["Medaille 201-411", "voor: Brie"]), (12, ["Medaille 412", "voor: het maken", "van 411"])):
        W.bord(CX + a, y + 3, CZ - 12, t, hout="pale_oak", muur="south")
    for c in (-13, 13):
        for a in (-8, 0, 8):
            W.vul(CX + a, y + 4, CZ + c, CX + a, y + 8, CZ + c, None) if False else None
    W.vul(CX - 18, y, CZ, CX - 9, y, CZ, "white_carpet", keep=True)
    lampen(W, CX - 14, CZ - 10, CX + 14, CZ + 11, y + 12, 7)
    # stair 3 -> 4 (112 -> 126)
    _trapgat(W, CX - 8, CZ + 4, y, 14, "east", 3)
    W.anker("z8_das_medaillezaal", CX - 4, y, CZ - 8, 0, "medaillezaal")
    # ---------------------------------------------------------------- deck 4 (126): the room of Ridder Brie
    y = YD[3]
    W.vul(CX - 11, y, CZ - 8, CX - 9, y, CZ - 5, "black_carpet")
    for a in (CX - 9, CX - 8):
        N.bed(W, a, y, CZ - 7, "north", "black")
    for k, (a, c, m) in enumerate(((-11, -8, "lantern+barrel"), (-6, -8, "bookshelf"), (-5, -8, "bookshelf"), (-4, -8, "bookshelf"), (0, -8, "cartography_table"), (2, -8, "gold_block"), (4, -8, "cartography_table"),
                                   (6, -8, "lantern+barrel"), (-11, 8, "loom[facing=north]"), (-9, 8, N.VAT), (-5, 8, "bookshelf"), (9, 8, "lantern+barrel"), (11, 8, "bookshelf"), (11, -8, N.VAT), (11, 0, "target"), (11, 2, "target"))):
        N.zet_meubel(W, CX + a, y, CZ + c, m)
    W.vul(CX - 6, y + 1, CZ - 8, CX - 4, y + 1, CZ - 8, "bookshelf")
    W.vul(CX - 11, y, CZ + 4, CX - 11, y + 3, CZ + 6, "light_gray_stained_glass")            # the mirror he practises his bow in
    W.vul(CX - 11, y + 4, CZ + 4, CX - 11, y + 4, CZ + 6, "gold_block")
    W.zet(CX + 2, y, CZ - 6, trap("dark_oak", "south"))
    W.bord(CX + 1, y + 2, CZ - 8, ["Ridder Brie", "von Bluf", "Kloppen en", "bewonderen"], hout="pale_oak", muur="south")
    lampen(W, CX - 8, CZ - 4, CX + 8, CZ + 6, y + 11, 6)
    _trapgat(W, CX + 8, CZ - 3, y, 13, "west", 2, "smooth_quartz", "rechts")
    W.anker("z8_das_kamer_brie", CX - 4, y, CZ + 1, 90, "kamer van Ridder Brie (leeg: hij is op het veld)")
    # ---------------------------------------------------------------- deck 5 (139): lookout, spiral to the pavilion
    y = YD[4]
    for (a, c, m) in ((4, -3, "lantern+barrel"), (5, 3, "cartography_table"), (5, 1, N.VAT), (-5, 4, "lantern+barrel"), (3, 4, "bookshelf"), (1, 4, "bookshelf")):
        N.zet_meubel(W, CX + a, y, CZ + c, m)
    lampen(W, CX + 2, CZ - 1, CX + 2, CZ - 1, y + 10, 4)
    N.wentel(W, CX + 1, CZ + 1, y, TOP, 0, 1, "smooth_quartz", plaat("smooth_quartz"), hoek0=0, paal="quartz_pillar[axis=y]", per=4)
    W.vul(CX + 1, TOP, CZ + 1, CX + 1, TOP + 1, CZ + 1, "quartz_pillar[axis=y]")
    W.anker("z8_das_top", CX - 3, TOP, CZ, 90, "troonpaviljoen op het bovenste dek")


def dakterrassen(W):
    """Doors to the deck roofs, block trees, lanterns, benches, all in line."""
    for i in range(1, 5):
        a, b, h = TIERS[i]
        y = YD[i]
        for q in (-1, 1):                                  # west and east: a double door opening of 3 x 3 with a quartz frame
            x = CX + q * a
            W.vul(min(x, x - q), y, CZ - 1, max(x, x - q), y + 2, CZ + 1, None)
            W.vul(x + q, y, CZ - 3, x + q, y + 7, CZ + 3, None)
            for e in (-2, 2):
                W.vul(min(x, x - q), y, CZ + e, max(x, x - q), y + 2, CZ + e, LIJST)
            W.vul(min(x, x - q), y + 3, CZ - 2, max(x, x - q), y + 6, CZ + 2, LIJST)
            W.vul(min(x, x + q), y - 1, CZ - 1, max(x, x + q), y - 1, CZ + 1, LIJST)
    for i in range(0, 4):
        a, b, h = TIERS[i]
        an, bn = TIERS[i + 1][:2]
        y = YD[i] + h
        for k in range(-a + 8, a - 6, 8):
            for sz in (-1, 1):
                zz = CZ + sz * ((b + bn) // 2)
                if not W.leeg(CX + k, y, zz):
                    continue
                W.zet(CX + k, y, zz, "grass_block[snowy=false]")
                W.vul(CX + k, y + 1, zz, CX + k, y + 2, zz, BLAD("oak"))
                if k % 16 == 0 and W.leeg(CX + k + 4, y, zz):
                    F.ordeguh(W, "das", CX + k + 4, y, zz, 180 if sz > 0 else 0)
        for sz in (-1, 1):
            for k in (-4, 4):
                for xx in (CX - (a + an) // 2, CX + (a + an) // 2):
                    if W.leeg(xx, y, CZ + sz * 5) and not W.leeg(xx, y - 1, CZ + sz * 5):
                        W.zet(xx, y, CZ + sz * 5, trap("pale_oak", "north" if sz < 0 else "south"))


def achterkant(W):
    """The east side, where nobody looks: bare wood, struts, paint pots, a half painted patch, one wheel that peeps out."""
    ox = CX + HX
    for dz in (-20, -8, 8, 20):
        W.balk((ox + 1.5, Y1 + 8, CZ + dz + .5), (ox + 9.5, G, CZ + dz + .5), .8, (150, 112, 70))
    # the skirt lifted at one corner: you look at a wheel
    W.vul(ox - 1, G, CZ - 18, ox, G + 6, CZ - 11, None)
    W.vul(ox - 4, G, CZ - 18, ox - 2, G + 6, CZ - 11, None)
    W.vul(ox - 4, G + 7, CZ - 18, ox, G + 7, CZ - 11, "spruce_planks")
    wiel(W, ox - 2.5 + .0, G + 3.0, CZ - 14.5 + .5, 3.4, "x", 2)
    W.vul(ox - 6, G + 2, CZ - 15, ox - 4, G + 3, CZ - 14, stam("stripped_dark_oak_log", "x"))
    for a in range(CZ - 18, CZ - 10):
        W.zet(ox, G + 6, a, "white_wool" if a % 2 else "black_wool")
        if a in (CZ - 18, CZ - 11):
            W.vul(ox, G + 4, a, ox, G + 5, a, "white_wool")
    # paint: pots, a plank on barrels, a half painted board
    for (a, c, m) in ((3, 2, N.VAT), (3, 6, N.VAT), (4, -3, "powder_snow_cauldron[level=3]"), (5, -4, "cauldron"), (3, -5, N.VAT)):
        W.zet(ox + a, G, CZ + c, m)
    for c in range(2, 7):
        W.zet(ox + 3, G + 1, CZ + c, plaat("oak"))
    W.vul(ox + 3, G, CZ + 4, ox + 3, G, CZ + 4, "oak_fence")
    for (a, c, kl) in ((2, -2, "white"), (4, 0, "black"), (5, -2, "white"), (2, 8, "black"), (4, 9, "white")):
        W.zet(ox + a, G, CZ + c, kl + "_carpet", keep=True)
    W.vul(ox + 1, Y1 + 2, CZ - 2, ox + 1, Y1 + 5, CZ + 3, None)
    W.vul(ox, Y1 + 2, CZ - 3, ox, Y1 + 7, CZ + 3, Mix(("oak_planks", 5), ("white_concrete", 2), ("black_concrete", 1), seed=9, vlek=2))
    W.bord(ox + 3, G, CZ - 1, ["HIER", "KIJKT", "NIEMAND"], hout="pale_oak", rot=12)
    # the grass mat over the tracks, with drawing pins
    for q in (-1, 1):
        z0 = CZ + q * (HZ + 1)
        for a in range(ox + 14, ox + 22):
            for c in range(z0 - 2, z0 + 3):
                W.zet(a, G, c, "green_carpet" if (a + c) % 5 else "moss_carpet[bottom=true,east=none,north=none,south=none,west=none]" if False else "green_carpet", keep=True)
        for (a, c) in ((ox + 14, z0 - 2), (ox + 21, z0 - 2), (ox + 14, z0 + 2), (ox + 21, z0 + 2)):
            W.zet(a, G, c, "stone_button[face=floor,facing=north,powered=false]")
    W.anker("z8_das_achter", ox + 7, G, CZ + 2, 90, "achterkant: stutten, verfpotten, bordje")
    W.anker("z8_elf_plek", ox + 6, G, CZ - 6, 90, "Nummer Elf (voor de onthulling)")
    W.anker("z8_das_raar_4", ox + 5, G, CZ + 1, 90, "raar ding: HIER KIJKT NIEMAND, sporen en grasmat")
    W.anker("z8_modder_3", ox + 40, G, CZ + 3, 90, "modderplas voor het dassenjong (z8_da4)")
    b = W.box(ox + 36, G - 1, CZ - 3, ox + 46, G - 1, CZ + 4)
    sl, x, y, z = b
    W.put(sl, np.hypot((x + .5 - ox - 41) / 3.2, (z + .5 - CZ) / 2.6) < 1, Mix(("mud", 3), ("packed_mud", 1), seed=2), x, y, z)


def tuinen(W):
    """Ruler-straight gardens: square beds in hedges, one block tree each; five strange things to find."""
    y = G
    for sx in (-1, 1):
        for k in range(5):
            z0 = CZ - 44 + k * 18
            x0 = CX + sx * (HX + 22)
            if sx < 0 and abs(z0 + 6 - CZ) < 10:
                continue
            if sx > 0 and k == 2:
                continue
            for (a, b, c, d) in ((x0 - 6, z0, x0 + 6, z0), (x0 - 6, z0 + 12, x0 + 6, z0 + 12), (x0 - 6, z0, x0 - 6, z0 + 12), (x0 + 6, z0, x0 + 6, z0 + 12)):
                blokheg(W, a, b, c, d, y, 1)
            W.vul(x0 - 4, y, z0 + 2, x0 + 4, y, z0 + 10, "white_tulip", keep=True)
            blokboom(W, x0, y, z0 + 6)
            for q in (-1, 0, 1):                              # a gap in the hedge to walk in
                W.zet(x0 + q, y, z0, None)
            W.vul(x0 - 1, y, z0 + 1, x0 + 1, y, z0 + 4, None)
    for sz in (-1, 1):
        for k in range(-3, 4):
            x0 = CX + k * 16
            z0 = CZ + sz * (HZ + 16)
            for (a, b, c, d) in ((x0 - 5, z0 - 5, x0 + 5, z0 - 5), (x0 - 5, z0 + 5, x0 + 5, z0 + 5), (x0 - 5, z0 - 5, x0 - 5, z0 + 5), (x0 + 5, z0 - 5, x0 + 5, z0 + 5)):
                blokheg(W, a, b, c, d, y, 1)
            blokboom(W, x0, y, z0)
            W.vul(x0 - 3, y, z0 - 3, x0 + 3, y, z0 - 3, "white_tulip", keep=True)
            W.vul(x0 - 3, y, z0 + 3, x0 + 3, y, z0 + 3, "white_tulip", keep=True)
            zz = z0 - 5 if sz > 0 else z0 + 5
            for q in (-1, 0, 1):
                W.zet(x0 + q, y, zz, None)
    # the garden of Grasmat: the north-west bed beside the lane
    x0, z0 = CX - HX - 22, CZ - 44 + 18
    W.anker("z8_das_tuin", x0, y, z0 - 2, 0, "tuin met vierkante perkjes")
    W.anker("z8_grasmat_plek", x0 + 3, y, z0 - 2, 0, "Tuinman Grasmat")
    # 1 the bird on a stick
    vx, vz = x0 + 3, z0 + 3
    W.zet(vx, y, vz, "pale_oak_fence")
    W.zet(vx, y + 1, vz, "guhs:vw_automaatvogeltje[aan=true,facing=west]" if A.bestaat("guhs:vw_automaatvogeltje") else "yellow_wool")
    W.vul(vx - 2, y, vz, vx - 1, y, vz, None)
    W.anker("z8_das_raar_1", vx - 2, y, vz, 270, "raar ding: vogeltje op een stokje")
    W.bord(x0 - 8, y, z0 + 5, ["NIET OP", "HET GRAS.", "Het rolt."], hout="pale_oak", rot=4)
    # 2 the skirt (south side, between two bulges)
    W.anker("z8_das_raar_2", CX, y, CZ + HZ + 3, 180, "raar ding: de gestreepte rok hangt net boven het gras")
    # 3 the geranium bulge, front left = seen by the driver who looks west: south-west
    W.bord(CX - 25, y + 3, CZ + HZ + 3, ["GERANIUM,", "LINKSVOOR"], hout="pale_oak", muur="south")
    W.anker("z8_das_raar_3", CX - 25, y, CZ + HZ + 5, 180, "raar ding: bult met geraniums")
    # 5 the little book on a bench in the south-east bed
    bx, bz = CX + HX + 22, CZ - 44 + 4 * 18 + 3
    W.zet(bx + 2, y, bz - 1, trap("pale_oak", "east"))
    W.zet(bx + 2, y, bz, "pale_oak_planks")
    W.zet(bx + 2, y + 1, bz, "chiseled_bookshelf[facing=west,slot_0_occupied=true,slot_1_occupied=false,slot_2_occupied=false,slot_3_occupied=false,slot_4_occupied=false,slot_5_occupied=false]")
    W.vul(bx - 1, y, bz - 2, bx + 1, y, bz, None)
    W.anker("z8_das_raar_5", bx, y, bz, 270, "raar ding: het boekje Lui zijn in tien stappen")
    # the fake birdhouse with the letter (beside the lane, south bed)
    hx, hz = CX - HX - 13, CZ + 12
    W.vul(hx, y, hz, hx, y + 1, hz, "pale_oak_fence")
    W.zet(hx, y + 2, hz, "guhs:vogelhuisje[facing=east]")
    W.anker("z8_das_vogelhuisje", hx + 2, y, hz, 90, "nepvogelhuisje (brief hobby)")
    # the laundry: dead straight lines of exactly the same sheets, and the place for the bowl of soup
    for xx in (CX + HX + 3, CX + HX + 6):
        for zz in (CZ + 10, CZ + 19):
            W.vul(xx, y, zz, xx, y + 3, zz, "pale_oak_fence")
        for c in range(CZ + 11, CZ + 19):
            W.zet(xx, y + 3, c, "guhs:vw_waslijn[axis=z]")
            if c % 2 == 0:
                W.zet(xx, y + 2, c, "white_wool" if c % 4 else "black_wool")
    W.zet(CX + HX + 4, y, CZ + 22, "water_cauldron[level=3]")
    W.zet(CX + HX + 5, y, CZ + 22, N.VAT)
    W.anker("z8_das_was", CX + HX + 8, y, CZ + 15, 90, "de was (kom soep voor een knecht)")
    # De Opstelplaats (raid): an iron horseshoe in the grass, open to the west
    ox_, oz_ = CX - 74, CZ - 20
    for a in range(-5, 6):
        for c in range(-5, 6):
            d = math.hypot(a, c)
            if 3.4 < d < 5.2 and not (a < -1 and abs(c) < 2.6):
                W.zet(ox_ + a, y - 1, oz_ + c, "polished_blackstone" if d < 4.5 else "iron_block")
            elif d <= 3.4:
                W.zet(ox_ + a, y - 1, oz_ + c, KALK)
    for (a, c) in ((0, -6), (0, 6), (6, 0)):
        W.vul(ox_ + a, y, oz_ + c, ox_ + a, y + 2, oz_ + c, "pale_oak_fence")
        W.zet(ox_ + a, y + 3, oz_ + c, lantaarn())
    W.bord(ox_ + 5, y, oz_ - 4, ["De Opstelplaats", "Op het hoefijzer", "gaan staan.", "Niet ernaast."], hout="pale_oak", rot=4)
    W.anker("z8_opstelplaats", ox_, y, oz_, 90, "midden van de hoefijzercirkel (straal 3)")
    W.anker("z8_stijgbeugel_plek", ox_ + 5, y, oz_ - 2, 90, "Wachtmeester Stijgbeugel")
    W.anker("z8_toeter_plek", ox_ + 5, y, oz_ + 2, 90, "Toeter")
    # lanterns on posts along the ring lane, every eight blocks exactly
    for k in range(-40, 41, 16):
        for sz in (-1, 1):
            B.lantaarnpaal(W, CX + k, y, CZ + sz * (HZ + 10), 3, "pale_oak")


def voorplein(W):
    """The white lane with banners in a straight line, and the guards."""
    for k in range(0, 6, 2):
        for q in (-1, 1):
            x0, z0 = CX - HX - 24 - k * 4, CZ + q * 8
            W.vul(x0, G, z0, x0, G + 7, z0, "pale_oak_fence")
            for e in (-1, 0, 1):
                W.zet(x0, G + 7, z0 + e, "pale_oak_fence")
            F.vaandel(W, x0 - 1, G + 8, z0, 90, 3, 6, "das")
    for k in range(6):
        for q in (-1, 1):
            F.ordeguh(W, "das", CX - HX - 24 - k * 4, G, CZ + q * 5, 180 if q < 0 else 0)
            W.anker("z8_das_wacht_%d" % (k * 2 + (1 if q < 0 else 2)), CX - HX - 24 - k * 4, G, CZ + q * 5, 0 if q < 0 else 180, "wachter langs de laan")
    W.anker("z8_das_poort", GX - 24, G, CZ, 270, "voor de poorttrap")
    W.anker("z8_das_poort_boven", GX + 5, Y1, CZ, 270, "in de poort")
    W.anker("z8_keurig_plek", GX - 22, G, CZ + 2, 90, "Ridder Keurig")
    W.anker("z8_streng_plek", GX - 22, G, CZ - 3, 90, "Sergeant Streng (voor de onthulling)")


# ================================================================================================ standalone
def proefland(x1=5520, z1=-370, x2=5790, z2=-160, y1=60, y2=190):
    sys.path.insert(0, os.path.join(A.VR, "vasteland"))
    import plan_vl as PL
    W = A.Venster(x1, z1, x2, z2, y1, y2)
    X, Z = np.meshgrid(np.arange(x1, x2) + .5, np.arange(z1, z2) + .5, indexing="ij")
    c = PL.kolom(np.floor(X), np.floor(Z))
    h, w, rots = terrein(X, Z, c["h"] + 1.0, c["w"] > 0)
    hi = np.maximum(np.floor(h + .5).astype(int), y1 + 2)
    W.vul_kolommen(hi, w & (h < 62))
    return W


def main():
    import keuring
    W = proefland()
    W.spoor()
    bouw(W)
    A.log("gebouwd, palet", len(W.pal), "aangeraakt", int(W.raak.sum()))
    if "keur" in sys.argv or len(sys.argv) == 1:
        keuring.keur(W, (CX - 84, G, CZ), doos=DOOS)
        keuring.water_open(W)
    if "tegels" in sys.argv:
        A.maak_tegels(W, os.environ["Z8UIT"] + "/tegels_das")
    if "lijst" in sys.argv:
        A.schrijf_lijsten(W, os.environ["Z8UIT"] + "/das.json")
    return W


if __name__ == "__main__":
    main()
