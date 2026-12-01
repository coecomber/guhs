"""05 Guhcinderella: the pumpkin coach is the ballroom, the clock on top says five to twelve.

  bouw(W, x, y, z)   the tale round its centre (x, z), y = feet on the flat page; draws, fills W.ankers / W.beweging / W.deuren
  terrein(X, Z, h, water, x, y, z)   flat page under the tale
Standalone: python sprookje_05.py [foto [names]] [klad]
Heights (feet, local): page 0, ballroom 8, gallery 15, clock deck 27. The entrance is the stairs in the south; the vine starts in the west.
"""
import math
import sys

import numpy as np

import sprookje_hulp1 as H
from sprookje_hulp1 import A, F, N, Mix, hash3, trap, plaat, lantaarn, PI, BLAD, RICHT, TEGEN

PX, PZ = -4, -4                                         # middle cell of the pumpkin
CX, CZ = PX + .5, PZ + .5
CY, RXZ, RY, E_ = 16.0, 16.0, 12.0, 2.5
FL, GAL, DEK = 8, 15, 27
STRAAL = 36
DOOS = (-34, -34, 34, 34)                               # x1, z1, x2, z2 of everything bouw() touches (local)
HOOG = 46
RES = H.Fam("resin_bricks", "resin_brick", "resin_brick")
VAN = H.past("pastelbaksteen_vanille")
ROZE = H.past("pleister_roze")
MES = H.Fam("guhs:vw_messing")
KWA = H.Fam("smooth_quartz")
GDP = "guhs:gouden_dakpan_plaat[type=top,waterlogged=false]"
MUUR = "guhs:pastelbaksteen_vanille_muur"


def terrein(X, Z, h, water, x=0, y=84, z=0):
    """Flat page within STRAAL (blends over 8 blocks). X, Z = block middles; returns (h, water)."""
    d = np.hypot(X - x - .5, Z - z - .5)
    f = 1 - A.glad(STRAAL, STRAAL + 8, d)
    return h + (y - h) * f, water & ~(d < STRAAL)


# ------------------------------------------------------------------------------------------------ shape of the pumpkin
def lob(X, Z):
    a = np.arctan2(Z - CZ, X - CX)
    return .895 + .105 * np.abs(np.cos(4 * a)) ** .75


def rp(y):
    t = np.clip(1 - np.abs((np.asarray(y, float) - CY) / RY) ** E_, 0, 1)
    return RXZ * t ** (1 / E_)


def in_pomp(X, Y, Z, krimp=0.0):
    d = np.hypot(X - CX, Z - CZ) / lob(X, Z)
    boven = np.where(Y > CY, 1.7 * np.exp(-(d / 5.0) ** 2), 0)
    return (d / (RXZ - krimp)) ** E_ + ((np.abs(Y - CY) + boven) / (RY - krimp)) ** E_ <= 1


def in_zaal(X, Y, Z):
    d = np.hypot(X - CX, Z - CZ)
    n = np.where(Y > CY, np.abs(Y - CY) / (RY - 2.4), np.abs(Y - CY) / RY)
    t = np.clip(1 - n ** E_, 0, 1)
    return (Y >= FL) & (d <= .895 * RXZ * t ** (1 / E_) - 1.8)


class Schil:
    """Pumpkin skin: dark grooves, bright ribs, green round the stem."""

    def ids(self, W, x, y, z):
        t = (lob(x + .5, z + .5) - .895) / .105 + (hash3(x, y, z, 3) - .5) * .16
        n = hash3(x, y, z, 9)
        o = np.where(t < .26, np.where(n > .35, W.id("orange_terracotta"), W.id("resin_bricks")),
                     np.where(t < .78, np.where(n > .25, W.id("resin_bricks"), W.id("resin_block")), np.where(n > .4, W.id("resin_block"), W.id("orange_concrete"))))
        g = (y > CY + RY * .80) & (hash3(x, y, z, 5) > .35 + (CY + RY - y) * .16)
        return np.where(g, W.id("guhs:pleister_pistache"), o).astype(np.uint16)


def pol(a, r, cx=CX, cz=CZ):
    a = math.radians(a)
    return cx + r * math.cos(a), cz + r * math.sin(a)


def cel(a, r):
    return tuple(math.floor(q) for q in pol(a, r))


def naar(x, z):
    """Direction from the middle of the hall to (x, z)."""
    return ("west" if x < PX else "east") if abs(x - PX) > abs(z - PZ) else ("north" if z < PZ else "south")


def sect(X, Z, a0, a1):
    return ((np.degrees(np.arctan2(Z - CZ, X - CX)) - a0) % 360) <= (a1 - a0)


# ------------------------------------------------------------------------------------------------ parts
def schil(W):
    b = (PX - 18, 2, PZ - 18, PX + 18, 30, PZ + 18)
    H.vorm(W, *b, in_pomp, RES, vol=Schil())
    W.vorm(*b, lambda X, Y, Z: in_pomp(X, Y, Z, 1.3), Mix(("honeycomb_block", 2), ("guhs:pastelbaksteen_boter", 4), ("yellow_terracotta", 3), seed=4))

    class Behang:
        def ids(self, W, x, y, z):
            s = (np.arctan2(z - PZ, x - PX) / PI * 12 + 48) % 1
            return np.where(y < FL + 1, W.id("guhs:pastelbaksteen_framboos"), np.where(s < .22, W.id("guhs:pastelbaksteen_perzik"), W.id("guhs:pastelbaksteen_vanille"))).astype(np.uint16)
    W.vorm(PX - 18, FL - 1, PZ - 18, PX + 18, 30, PZ + 18, lambda X, Y, Z: in_pomp(X, Y, Z, 1.3), Behang())


def zaal(W):
    H.holte(W, PX - 18, FL, PZ - 18, PX + 18, 30, PZ + 18, in_zaal, VAN)
    for x in range(PX - 14, PX + 15):                    # low on the wall no loose stairs: full blocks (wainscot)
        for y in range(FL, FL + 4):
            for z in range(PZ - 14, PZ + 15):
                if "half=bottom" in W.get(x, y, z) or "type=bottom" in W.get(x, y, z):
                    W.zet(x, y, z, "guhs:pastelbaksteen_framboos" if y == FL else "guhs:pastelbaksteen_vanille")
    # floor: checker, gold ring, twelve rhythm tiles
    W.omw(CX, CZ, FL - 1, [11.2], lambda x, y, z: np.where((x + z) % 2 == 0, W.id("smooth_quartz"), W.id("guhs:pastelbaksteen_roze")).astype(np.uint16))
    W.omw(CX, CZ, FL - 1, [7.2], "guhs:vw_messing", hol=1.0)
    W.omw(CX, CZ, FL - 1, [1.6], "guhs:vw_messing")
    for k in range(12):
        x, z = cel(k * 30 + 15, 5.2)
        W.zet(x, FL - 1, z, "guhs:disco_dansvloer[fase=%d]" % (k % 4))
        W.anker("z9_balzaal_tegel_%d" % (k + 1), x, FL, z, 0, "ritmetegel op de dansvloer")
    # gallery over the back (angles 120..311), balustrade, pillars
    d_ = lambda X, Z: np.hypot(X - CX, Z - CZ)
    g = lambda y: (PX - 14, y, PZ - 14, PX + 14, y, PZ + 14)
    W.vorm(*g(GAL - 1), lambda X, Y, Z: in_zaal(X, Y, Z) & (d_(X, Z) > 8.6) & sect(X, Z, 120, 311), "birch_planks")
    W.vorm(*g(GAL - 1), lambda X, Y, Z: in_zaal(X, Y, Z) & (d_(X, Z) > 7.0) & sect(X, Z, 296, 311), "birch_planks")
    rand = lambda X, Z, br: (np.abs(d_(X, Z) - 9.1) < br) & sect(X, Z, 120, 297)
    W.vorm(*g(GAL - 1), lambda X, Y, Z: rand(X, Z, .62), "guhs:vw_messing")
    for x in range(PX - 14, PX + 15):
        for z in range(PZ - 14, PZ + 15):
            if rand(np.float64(x + .5), np.float64(z + .5), .62):
                W.zet(x, GAL - 2, z, trap("birch", naar(x, z), "top"))
    W.vorm(*g(GAL), lambda X, Y, Z: rand(X, Z, .75), MUUR)
    for a in (128, 156, 184, 212, 240, 268, 294):
        x, z = cel(a, 9.1)
        W.vul(x, FL, z, x, GAL - 2, z, "quartz_pillar[axis=y]")
        W.zet(x, FL, z, "chiseled_quartz_block")
        W.vul(x, GAL - 2, z, x, GAL - 1, z, "guhs:vw_messing")
        W.zet(x, GAL, z, "chiseled_quartz_block")
        W.zet(x, GAL + 1, z, lantaarn())
    # the round stairs (right side), solid underneath
    N.ring_trap(W, CX, CZ, 7.2, 10.0, FL, GAL, 62, -51, "smooth_quartz", plaat("smooth_quartz"), vrij=4, onder=FL)
    # chandelier of pumpkin seeds
    for y in range(20, 27):
        if W.leeg(PX, y, PZ):
            W.zet(PX, y, PZ, H.KETTING)
    for (r, y) in ((4.2, 19), (2.4, 21)):
        W.omw(CX, CZ, y, [r], GDP, hol=1.15)
    for k in range(-4, 5):
        W.zet(PX + k, 19, PZ, GDP)
        W.zet(PX, 19, PZ + k, GDP)
    for k in range(-2, 3):
        W.zet(PX + k, 21, PZ, GDP)
        W.zet(PX, 21, PZ + k, GDP)
    W.zet(PX, 20, PZ, H.KETTING)
    for (x, z) in H.rondje(3.7, 8, 22.5):
        W.zet(CX + x, 19, CZ + z, GDP)
        W.zet(CX + x, 20, CZ + z, "ochre_froglight[axis=y]")
        W.zet(CX + x, 18, CZ + z, H.HANG)
    for (x, z) in ((1, 1), (1, -1), (-1, 1), (-1, -1)):
        W.zet(PX + x, 21, PZ + z, GDP)
        W.zet(PX + x, 22, PZ + z, "ochre_froglight[axis=y]")
    W.zet(PX, 18, PZ, "shroomlight")
    # the giant seed (pendulum of the clock), hangs from the dome at the back
    H.vorm(W, PX - 3, 16, PZ - 8, PX + 3, 20, PZ - 4, lambda X, Y, Z: ((X - CX) / 1.3) ** 2 + ((Y - 18) / 2.0) ** 2 + ((Z - CZ + 6) / .9) ** 2 < 1, H.past("pleister_boter"))
    W.zet(PX, 19, PZ - 6, "guhs:pleister_boter")
    for y in range(20, 27):
        if W.leeg(PX, y, PZ - 6):
            W.zet(PX, y, PZ - 6, H.KETTING)
        else:
            break
    W.beweeg("slinger: de reuzenpit onder de klok (mag schommelen, hoeft niet)", PX, 18, PZ - 6)


def orkest(W):
    """Piep-orkest on the gallery at the back."""
    for k, dx in enumerate((-5, -3, 0, 3, 5)):
        z = PZ - math.floor(math.sqrt(11.5 ** 2 - dx ** 2))
        W.anker("z9_balzaal_orkest_%d" % (k + 1), PX + dx, GAL, z, 0, "lid van het Piep-orkest (muisje of blub)")
    for dx in (-4, -1, 1, 4):
        z = PZ - math.floor(math.sqrt(11.9 ** 2 - dx ** 2))
        if W.leeg(PX + dx, GAL, z) and not W.leeg(PX + dx, GAL - 1, z):
            W.zet(PX + dx, GAL, z, "note_block[instrument=harp,note=0,powered=false]")
            W.zet(PX + dx, GAL + 1, z, "candle[candles=2,lit=true,waterlogged=false]")
    W.bord(PX - 1, GAL - 1, PZ - 8, ["", "Het Piep-orkest", "walst al drie", "jaar door"], "cherry", muur="south")


def fontein(W):
    x, z = cel(212, 5.6)
    W.omw(x + .5, z + .5, FL, [2.6], plaat("smooth_quartz"))
    W.omw(x + .5, z + .5, FL, [1.6], "honey_block")
    W.vul(x, FL, z, x, FL + 2, z, "quartz_pillar[axis=y]")
    for f, (dx, dz) in RICHT.items():
        W.zet(x + dx, FL + 2, z + dz, trap("smooth_quartz", TEGEN[f], "top"))
        W.zet(x + dx, FL + 1, z + dz, "orange_stained_glass")
    W.zet(x, FL + 3, z, "honey_block")
    W.zet(x, FL + 4, z, "orange_candle[candles=4,lit=true,waterlogged=false]")
    W.anker("z9_balzaal_soepfontein", x + 3, FL, z, 90, "pompoensoepfontein (niet aan de muur likken)")


def muil(W, x, y, z, L, f="east"):
    """Elastic slipper of blocks: heel at (x, z), toe L cells further in direction f; open behind."""
    dx, dz = RICHT[f]
    k = L / 8.0

    def lok(X, Z):
        a, b = X - x - .5, Z - z - .5
        return a * dx + b * dz, -a * dz + b * dx

    def maat(u):
        s = np.clip((u + .5) / L, 0, 1)
        return (np.interp(s, [0, .12, .35, .65, .86, 1], [1.2, 1.7, 1.5, 1.95, 1.5, .5]) * k, np.interp(s, [0, .25, .5, 1], [1.2, 1.0, 0, 0]) * k,
                np.interp(s, [0, .1, .3, .5, .72, .9, 1], [2.3, 2.0, 1.2, 1.5, 1.6, 1.0, .4]) * k)

    def buiten(X, Y, Z):
        u, v = lok(X, Z)
        w, zool, h = maat(u)
        return (u > -.5) & (u < L - .5) & (np.abs(v) < w) & (Y - y > zool) & (Y - y < zool + .2 + h)

    def binnen(X, Y, Z):
        u, v = lok(X, Z)
        w, zool, h = maat(u)
        return (u > .5) & (u < L * .60) & (np.abs(v) < w - .75) & (Y - y > zool + .45)
    R_ = L + 3
    b = (x - R_, y, z - R_, x + R_, y + 6, z + R_)
    H.vorm(W, *b, lambda X, Y, Z: buiten(X, Y, Z) & ~binnen(X, Y, Z), ROZE, vol=Mix(("guhs:pleister_roze", 2), ("pink_stained_glass", 3), seed=2), keep=True)
    W.zet(x, y, z, "guhs:pleister_framboos")
    bx, bz = x + dx * round(L * .70), z + dz * round(L * .70)         # bow on the toe
    for yy in range(y, y + 6):
        if W.leeg(bx, yy, bz):
            W.zet(bx, yy, bz, "guhs:vw_messing_plaat[type=bottom,waterlogged=false]")
            for s in (-1, 1):
                if not W.leeg(bx + dz * s, yy - 1, bz + dx * s):
                    W.zet(bx + dz * s, yy, bz + dx * s, "guhs:pleister_framboos_plaat[type=bottom,waterlogged=false]", keep=True)
            break


def portaal(W):
    """Flat doorway in the front, bordes, stairs in half steps with a landing."""
    zf = PZ + 15
    W.vorm(PX - 6, FL - 3, PZ + 9, PX + 6, FL + 9, zf, lambda X, Y, Z: (np.abs(X - CX) < 4.6) & (Y < FL + 4.5 + np.sqrt(np.clip(21 - (X - CX) ** 2, 0, 99))) & ~in_zaal(X, Y, Z), RES.vol)
    boog = lambda r, X, Y: np.hypot(X - CX, np.maximum(0, Y - FL - 3.6)) < r
    H.vorm(W, PX - 6, FL, zf - 1, PX + 6, FL + 9, zf, lambda X, Y, Z: boog(4.5, X, Y), MES)
    W.vorm(PX - 6, FL, PZ + 8, PX + 6, FL + 9, zf - 2, lambda X, Y, Z: boog(3.9, X, Y) & ~in_zaal(X, Y, Z), "guhs:pastelbaksteen_framboos")
    W.vorm(PX - 5, FL, PZ + 7, PX + 5, FL + 8, zf + 1, lambda X, Y, Z: boog(3.0, X, Y), None)
    W.vul(PX - 3, FL - 1, PZ + 8, PX + 3, FL - 1, zf, "guhs:pastelbaksteen_framboos")
    for q in (-1, 1):                                    # curtains
        W.vul(PX + q * 2, FL + 3, zf - 1, PX + q * 2, FL + 5, zf - 1, "guhs:campingmarkt_tentdoek_rood", keep=True)
        W.zet(PX + q * 2, FL + 2, zf - 1, trap("guhs:campingmarkt_tentdoek_rood_trap", "east" if q > 0 else "west", "top"), keep=True)
    W.zet(PX, FL + 6, zf - 1, H.HANG)
    # bordes
    W.vul(PX - 7, -1, zf + 1, PX + 7, FL - 2, zf + 6, "smooth_quartz")
    W.vul(PX - 7, FL - 1, zf + 1, PX + 7, FL - 1, zf + 6, lambda x, y, z: np.where((x + z) % 2 == 0, W.id("smooth_quartz"), W.id("guhs:pastelbaksteen_vanille")).astype(np.uint16))
    W.vul(PX - 1, FL - 1, zf + 1, PX + 1, FL - 1, zf + 6, "guhs:pastelbaksteen_framboos")
    for q in (-1, 1):                                    # arched niches under the bordes with jack-o-lanterns
        x0 = PX + q * 5
        W.vorm(x0 - 2, 0, zf + 4, x0 + 2, 5, zf + 6, lambda X, Y, Z: np.hypot(X - x0 - .5, np.maximum(0, Y - 2.5)) < 1.6, None)
        W.zet(x0, 0, zf + 4, "jack_o_lantern[facing=south]")
    # stairs: 4 up, landing of 2, 4 up (feet height below each row, from the bordes outwards)
    hoogte = [7, 6, 5, 4, 4, 4, 3, 2, 1, 0]
    W.vul(PX - 4, -1, zf + 7, PX + 4, -1, zf + 6 + len(hoogte), "smooth_quartz")
    for k, h in enumerate(hoogte):
        zz, vl = zf + 7 + k, k in (4, 5)
        for x in range(PX - 4, PX + 5):
            loper = abs(x - PX) <= 1
            if h:
                W.vul(x, 0, zz, x, h - 1, zz, "smooth_quartz")
            if abs(x - PX) == 4:
                W.zet(x, h, zz, "smooth_quartz") if not vl else None
            elif vl:
                W.zet(x, h - 1, zz, "guhs:pastelbaksteen_framboos" if loper else "smooth_quartz")
            else:
                W.zet(x, h, zz, trap("guhs:pastelbaksteen_framboos_trap" if loper else "smooth_quartz", "north"))
        for q in (-4, 4):
            yy = h + (0 if vl else 1)
            if k in (0, 5, 9):
                W.zet(PX + q, yy, zz, "chiseled_quartz_block")
                W.zet(PX + q, yy + 1, zz, lantaarn())
            else:
                W.zet(PX + q, yy, zz, MUUR)
    for x in range(PX - 7, PX + 8):
        for zz in range(zf + 1, zf + 7):
            if (abs(x - PX) == 7 or zz == zf + 6) and abs(x - PX) > 3:
                W.zet(x, FL, zz, MUUR)
    for q in (-7, 7):
        W.zet(PX + q, FL, zf + 6, "chiseled_quartz_block")
        W.zet(PX + q, FL + 1, zf + 6, lantaarn())
    # fitting bench
    W.zet(PX - 5, FL, zf + 2, "guhs:guh_bankje_roze[facing=south]")
    W.zet(PX - 4, FL, zf + 2, "guhs:guh_bankje_roze[facing=south]")
    W.zet(PX - 6, FL, zf + 2, "barrel[facing=up,open=false]")
    W.zet(PX - 6, FL + 1, zf + 2, "guhs:pleister_roze_trap[facing=west,half=bottom,shape=straight,waterlogged=false]")
    W.anker("z9_balzaal_muiltje", PX - 4, FL, zf + 4, 180, "muiltje passen (z9:muiltje); het kleine muiltje staat op de ton (model)")
    W.anker("z9_schoenlepel", PX - 2, FL, zf + 3, 0, "Prins Schoenlepel op het bordes")
    W.anker("z9_balzaal_bordes", PX + 2, FL, zf + 4, 0, "bordes; landingsplek van de muiltje-katapult")
    W.deurregel("z9_balzaal_deur", PX, FL, zf, "altijd open poort van de balzaal")


def ramen(W):
    """Flat oval windows east, west and north; slanted slits on the diagonals."""
    def ovaal(f, cy, ry, rb):
        dx, dz = RICHT[f]
        for lang in range(10, 18):
            for s in range(-4, 5):
                for y in range(int(cy - ry - 2), int(cy + ry + 3)):
                    x, z = PX + dx * lang + (s if dz else 0), PZ + dz * lang + (s if dx else 0)
                    if in_zaal(np.float64(x + .5), np.float64(y + .5), np.float64(z + .5)):
                        continue
                    d = (s / rb) ** 2 + ((y + .5 - cy) / ry) ** 2
                    dr = (s / (rb + 1.0)) ** 2 + ((y + .5 - cy) / (ry + 1.0)) ** 2
                    if lang > 15:
                        if dr <= 1.15:
                            W.zet(x, y, z, None)
                    elif lang == 15:
                        if dr <= 1:
                            W.zet(x, y, z, "yellow_stained_glass" if d <= 1 else "guhs:vw_messing")
                    elif d <= 1:
                        W.zet(x, y, z, None)
                    elif dr <= 1 and not W.leeg(x, y, z):
                        W.zet(x, y, z, "guhs:pastelbaksteen_vanille")
    ovaal("east", 16.5, 4.4, 2.4)
    ovaal("west", 18.5, 3.4, 2.4)
    ovaal("north", 18.5, 3.4, 2.4)
    for a in (45, 135, 225, 315):
        c, s = math.cos(math.radians(a)), math.sin(math.radians(a))
        sl, x, y, z = W.box(PX - 14, 17, PZ - 14, PX + 14, 20, PZ + 14)
        X, Z = x + .5 - CX, z + .5 - CZ
        m = (X * c + Z * s > 8) & (np.abs(-X * s + Z * c) < 1.5) & (W.v[sl] != 0)
        buiten = in_pomp(x + .5, y + .5, z + .5) & ~in_pomp(x + .5, y + .5, z + .5, 1.5)
        W.put(sl, m & ~buiten & (y < 30), None, x, y, z)
        W.put(sl, m & buiten, "orange_stained_glass", x, y, z)


def wiel(W, cx, cy, z, r, uit):
    """Wheel: rim 2 thick in z and z + uit, spokes in z."""
    d = lambda X, Y: np.hypot(X - cx, Y - cy)
    lo, hi = min(z, z + uit), max(z, z + uit)
    H.vorm(W, cx - r - 1, cy - r - 1, lo, cx + r + 1, cy + r + 1, hi, lambda X, Y, Z: (d(X, Y) <= r) & (d(X, Y) > r - 1.4), MES)
    H.vorm(W, cx - r - 1, cy - r - 1, z, cx + r + 1, cy + r + 1, z,
           lambda X, Y, Z: (d(X, Y) <= r - 1.2) & ((np.abs(X - cx) < .5) | (np.abs(Y - cy) < .5) | (np.abs(np.abs(X - cx) - np.abs(Y - cy)) < .72)), KWA, keep=True)
    H.vorm(W, cx - 2, cy - 2, lo, cx + 2, cy + 2, hi, lambda X, Y, Z: d(X, Y) < 1.5, MES)
    W.vul(math.floor(cx), math.floor(cy), lo, math.floor(cx), math.floor(cy), hi, "gold_block")


def onderstel(W):
    for q in (-1, 1):
        for c in (-11, 11):
            wiel(W, PX + c + .5, 5.5, PZ + q * 14, 5.5, q)
            W.vul(PX + c, 5, PZ + q * 6, PX + c, 5, PZ + q * 13, "stripped_birch_log[axis=z]", keep=True)
            for k in range(3):                           # spring bracket between axle and belly
                W.zet(PX + c, 6 + (k > 0), PZ + q * (10 - k), "guhs:vw_messing", keep=True)
        W.vul(PX - 15, 5, PZ + q * 8, PX + 15, 5, PZ + q * 8, "stripped_birch_log[axis=x]", keep=True)
        for c in (-15, 15):
            W.zet(PX + c, 5, PZ + q * 8, "guhs:vw_messing")
            W.zet(PX + c, 4, PZ + q * 8, H.HANG)
    W.vul(PX - 13, 4, PZ - 1, PX + 15, 4, PZ + 1, "stripped_birch_log[axis=x]", keep=True)
    W.vul(PX + 15, 4, PZ - 7, PX + 15, 4, PZ + 7, "stripped_birch_log[axis=z]", keep=True)
    W.vul(PX + 15, 5, PZ - 7, PX + 15, 5, PZ + 7, "guhs:vw_messing_plaat[type=bottom,waterlogged=false]")
    # shaft with three pairs of mice
    for (x0, x1, y) in ((15, 18, 3), (18, 21, 2), (21, 33, 1)):
        W.vul(PX + x0, y, PZ, PX + x1, y, PZ, "stripped_birch_log[axis=x]")
    W.zet(PX + 33, 1, PZ, "guhs:vw_messing")
    for k in range(3):
        mx = PX + 23 + 4 * k
        W.zet(mx, 0, PZ, "birch_fence")
        for q in (-1, 1):
            W.zet(mx, 1, PZ + q, "birch_fence")
            W.anker("z9_balzaal_muis_%d" % (2 * k + (2 if q > 0 else 1)), mx, 0, PZ + q * 3, 270, "lichte muis van het span (model ~4x, 2 blokken)")


def ranken(W):
    MOS = Mix(("moss_block", 5), ("guhs:pleister_pistache", 3), ("lime_terracotta", 2), seed=6)
    PL = "guhs:pleister_pistache_plaat[type=bottom,waterlogged=false]"
    rf = lambda y: max(float(rp(min(max(y - .4, 9), 26.6))) * .97, 17.6 - y * .30, 5.0)
    c1 = H.klimpad(W, CX, CZ, 0, 12.5, 143, 240, rf, 3.0, MOS, PL, vrij=3, dik=1, onder=lambda h: h < 11)
    c2 = H.klimpad(W, CX, CZ, 12.5, 22.5, 240, 486, rf, 2.9, MOS, PL, vrij=3, dik=1)
    c3 = H.klimpad(W, CX, CZ, 22.5, DEK, 486, 556, lambda y: max(4.6, float(rp(min(y - .6, 26.4))) * .95), 2.9, MOS, PL, vrij=3, dik=1)
    for c in (c1, c2, c3):
        for (x, z, k), h in c.items():
            v, d = math.floor(h), math.hypot(x + .5 - CX, z + .5 - CZ)
            for (dx, dz) in RICHT.values():              # leaf railing on the outside
                a, b = x + dx, z + dz
                if (a, b, k) in c or math.hypot(a + .5 - CX, b + .5 - CZ) < d:
                    continue
                t = math.ceil(h - .01)
                if h > 2 and W.leeg(a, t, b) and not in_pomp(np.float64(a + .5), np.float64(t + .5), np.float64(b + .5)):
                    W.zet(a, t - 1, b, BLAD("azalea"), keep=True)
                    if W.leeg(a, t, b):
                        hh = hash3(a, t, b, 4)
                        W.zet(a, t, b, "shroomlight" if hh > .965 else BLAD("flowering_azalea" if hh > .72 else "azalea")) if hh > .25 else None


def is_dek(x, z):
    X, Z = x - PX, z - PZ
    return math.hypot(X, Z) < 9.6 or (abs(X) < 7.1 and 3 < Z < 15.6)


def kroon(W):
    y = DEK - 1
    for x in range(PX - 10, PX + 11):                    # crown walk + clock deck, filled down to the skin
        for z in range(PZ - 10, PZ + 17):
            if not is_dek(x, z):
                continue
            W.zet(x, y, z, "bamboo_planks" if hash3(x, y, z, 3) > .66 else "birch_planks")
            for q in range(1, 5):
                if not W.leeg(x, y - q, z) or math.hypot(x + .5 - CX, z + .5 - CZ) >= 13.2:
                    break
                W.zet(x, y - q, z, "resin_bricks")
            W.vul(x, DEK, z, x, DEK + 2, z, None)
    for q in (-1, 1):                                    # struts under the front of the deck
        for c in (6, 3):
            for k in range(4):
                W.zet(PX + q * c, y - 1 - k, PZ + 14 - k, "stripped_birch_log[axis=y]", keep=True)
                W.zet(PX + q * c, y - 1 - k, PZ + 13 - k, "stripped_birch_log[axis=z]", keep=True)


def klok(W):
    for x in range(PX - 10, PX + 11):                    # railing (open where the vine arrives)
        for z in range(PZ - 10, PZ + 17):
            if is_dek(x, z) and any(not is_dek(x + dx, z + dz) for dx in (-1, 0, 1) for dz in (-1, 0, 1)):
                if 168 < math.degrees(math.atan2(z - PZ, x - PX)) % 360 < 216:
                    continue
                W.zet(x, DEK, z, MUUR if z > PZ + 9 else "birch_fence")
    for (x, z) in ((PX - 7, PZ + 15), (PX + 7, PZ + 15)):
        W.zet(x, DEK, z, "chiseled_quartz_block")
        W.zet(x, DEK + 1, z, lantaarn())
    # stem with leaves
    ST = Mix(("guhs:pleister_pistache", 3), ("green_terracotta", 3), ("lime_terracotta", 3), seed=3, vlek=3)
    W.buis([(CX, 24, CZ - 1), (CX - .6, 31, CZ - 1.5), (CX, 35, CZ - 1.5), (CX + 1.6, 38.5, CZ + .6), (CX + 2.4, 40.4, CZ + 4.2), (CX + 2.4, 40.0, CZ + 7.2)], [3.8, 2.6, 2.2, 1.9, 1.6, 1.1], ST)
    # the clock stands on the deck and looks south
    kx, ky, kz = CX, DEK + 6.5, PZ + 10
    d = lambda X, Y: np.hypot(X - kx, Y - ky)
    W.vul(PX - 3, DEK, kz, PX + 3, DEK, kz + 2, "smooth_quartz")
    H.vorm(W, PX - 8, DEK, kz, PX + 8, DEK + 14, kz + 2, lambda X, Y, Z: d(X, Y) < 6.0, MES)
    for (z, m) in ((kz, "birch_planks"), (kz + 1, "smooth_quartz"), (kz + 2, "white_concrete")):
        W.vorm(PX - 8, DEK, z, PX + 8, DEK + 14, z, lambda X, Y, Z: d(X, Y) < 4.9, m)
    for k in range(12):
        a = math.radians(90 - k * 30)
        W.zet(kx + 4.3 * math.cos(a), ky + 4.3 * math.sin(a), kz + 2, "red_concrete" if k == 0 else "gold_block" if k % 3 == 0 else "orange_terracotta")
    W.vul(PX, DEK + 6, kz + 2, PX, DEK + 8, kz + 2, "black_concrete")        # hour hand: almost twelve
    W.zet(PX, DEK + 6, kz + 2, "gold_block")
    for q in (-1, 1):                                                         # two bells on top
        H.vorm(W, PX + q * 3 - 3, DEK + 11, kz, PX + q * 3 + 3, DEK + 14, kz + 2, lambda X, Y, Z: (np.hypot(X - kx - q * 3.2, Z - kz - 1.5) < 1.5) & (Y < DEK + 13.6) & (Y > DEK + 11), MES)
    W.vul(PX, DEK + 12, kz + 1, PX, DEK + 13, kz + 1, "guhs:vw_messing")
    W.zet(PX - 4, DEK, kz - 1, "barrel[facing=up,open=false]")
    W.zet(PX - 5, DEK, kz - 1, "barrel[facing=south,open=false]")
    W.zet(PX - 5, DEK + 1, kz - 1, "cake[bites=2]")
    W.anker("z9_klok", PX, DEK, PZ + 14, 180, "bij de klok (uitkijkpunt, gebied z9_klok)")
    W.anker("z9_balzaal_wijzer", PX - 2, DEK, PZ + 13, 180, "duw de grote wijzer (z9:wijzer); hangen aan de wijzer")
    W.anker("z9_balzaal_wijzermuis", PX + 2, DEK, PZ + 13, 0, "muizen die de wijzer tegenhouden")
    W.anker("z9_balzaal_strook_klok", PX + 1, DEK, kz - 1, 0, "strookje achter de grote wijzer (achter de klok)")
    W.anker("anker_z9_balzaal_wijzer", PX, DEK + 6, kz + 3, 0, "draaipunt van de grote wijzer (model, lengte 4,2), kijkt naar het zuiden")
    W.beweeg("klokwijzer: grote wijzer (model) op vijf voor twaalf, voor iedereen; tafereel draait hem naar twaalf", PX, DEK + 6, kz + 3, lengte=4.2, kijkt="south")


def inrichting(W):
    """Furniture of the ballroom and the gallery."""
    orkest(W)
    fontein(W)
    mx, mz = PX - 6, PZ + 5                              # Truffel and Fluffel in the slipper (heel open)
    muil(W, mx, FL, mz, 6, "west")
    W.vul(mx - 2, FL, mz, mx, FL + 4, mz, None)
    W.zet(mx - 1, FL, mz, "pink_carpet")
    W.zet(mx, FL, mz, "pink_carpet")
    W.anker("z9_truffel", mx - 1, FL, mz, 270, "Truffel en Fluffel samen in het muiltje")
    W.anker("z9_guhcinderella", PX, FL, PZ + 1, 0, "Guhcinderella op de dansvloer")
    W.anker("z9_balzaal", PX, FL, PZ + 6, 180, "de balzaal (plek)")
    for k, a in enumerate((30, 90, 150, 270, 330)):
        x, z = cel(a, 3.4)
        W.anker("z9_balzaal_danser_%d" % (k + 1), x, FL, z, a, "dansende guh (paartje)")
    for a in (130, 148, 172, 198, 228, 254, 284):        # benches along the wall
        x, z = cel(a, 9.9)
        if W.leeg(x, FL, z):
            W.zet(x, FL, z, trap("cherry", naar(x, z)))
    for a in (250, 290):                                 # foot tubs
        x, z = cel(a, 7.4)
        if W.leeg(x, FL, z):
            W.zet(x, FL, z, "water_cauldron[level=2]")
    for a, m in ((126, "potted_flowering_azalea_bush"), (138, "ton"), (148, "taart"), (160, "stoel"), (174, "bookshelf"), (188, "stoel"), (202, "taart"), (216, "potted_flowering_azalea_bush"), (228, "stoel"), (305, "ton")):
        x, z = cel(a, 11.5)
        if not W.leeg(x, GAL, z) or W.leeg(x, GAL - 1, z):
            continue
        if m == "stoel":
            W.zet(x, GAL, z, trap("cherry", naar(x, z)))
        elif m == "taart":
            W.zet(x, GAL, z, "cherry_planks")
            W.zet(x, GAL + 1, z, "cake[bites=%d]" % (a % 3))
        elif m == "ton":
            W.zet(x, GAL, z, "barrel[facing=up,open=false]")
            W.zet(x, GAL + 1, z, "candle[candles=3,lit=true,waterlogged=false]")
        else:
            W.zet(x, GAL, z, m)
    for k, (x, z) in enumerate(H.rondje(9.0, 8, 22.5)):  # lampions in the dome
        for yy in range(26, 18, -1):
            if W.leeg(CX + x, yy, CZ + z) and not W.leeg(CX + x, yy + 1, CZ + z):
                W.zet(CX + x, yy, CZ + z, H.KETTING)
                W.zet(CX + x, yy - 1, CZ + z, "guhs:lampion_%s[hanging=true]" % ("roze", "geel")[k % 2])
                break
    gx, gz = cel(180, 10.4)
    W.anker("z9_balzaal_galerij", gx, GAL, gz, 270, "galerij")


def erf(W):
    """Pumpkin patch, catapult, Poef, path, the empty sign."""
    PADM = Mix(("packed_mud", 4), ("mud_bricks", 2), ("coarse_dirt", 2), ("gravel", 1), seed=10)
    H.pad(W, [(CX, 21), (CX, 27), (-2, 34)], 5, PADM)
    H.pad(W, [(CX, 24), (-14, 23), (-21, 12), (-21, 6)], 3, PADM)              # to the vine
    H.pad(W, [(CX, 25), (8, 24), (16, 20)], 3, PADM)                            # to Poef
    # catapult: two posts with elastic bands, the slipper between them, aimed at the bordes
    sx, sz = -29, 13
    muil(W, sx, 0, sz, 8, "east")
    for q in (-1, 1):
        W.vul(sx + 8, 0, sz + q * 4, sx + 8, 5, sz + q * 4, "stripped_birch_log[axis=y]")
        W.zet(sx + 8, 6, sz + q * 4, "guhs:vw_messing")
        W.zet(sx + 8, 7, sz + q * 4, lantaarn())
        W.vul(sx + 4, 4, sz + q * 4, sx + 7, 4, sz + q * 4, "guhs:vadstouw[axis=x]")
        W.vul(sx + 4, 2, sz + q * 4, sx + 4, 3, sz + q * 4, "guhs:vadstouw[axis=y]")
        W.vul(sx + 4, 2, sz + q * 2, sx + 4, 2, sz + q * 3, "guhs:vadstouw[axis=z]", keep=True)
    W.anker("z9_balzaal_katapult", sx - 1, 0, sz + 1, 270, "instappen in het elastieken muiltje (katapult naar het bordes)")
    W.beweeg("katapult: het muiltje rekt en schiet de speler naar z9_balzaal_bordes", sx + 3, 1, sz, doel="z9_balzaal_bordes")
    W.bord(sx + 5, 0, sz + 6, ["Elastieken", "muiltje", "past iedereen,", "houdt niemand"], "cherry", rot=0)
    # Poef: little stand with cauldron and failed pumpkins
    px, pz = 17, 18
    W.vul(px - 2, -1, pz - 2, px + 3, -1, pz + 2, Mix(("coarse_dirt", 2), ("packed_mud", 2), seed=2))
    for (a, b) in ((-2, -2), (3, -2), (-2, 2), (3, 2)):
        W.vul(px + a, 0, pz + b, px + a, 3, pz + b, "cherry_fence")
    W.vul(px - 3, 4, pz - 3, px + 4, 4, pz + 3, lambda x, y, z: np.where(x % 2 == 0, W.id("guhs:campingmarkt_tentdoek_creme_plaat[type=bottom,waterlogged=false]"), W.id("guhs:campingmarkt_tentdoek_rood_plaat[type=bottom,waterlogged=false]")).astype(np.uint16))
    W.vul(px - 1, 4, pz - 1, px + 2, 4, pz + 1, "guhs:campingmarkt_tentdoek_creme")
    W.zet(px, 3, pz, H.HANG)
    W.zet(px + 2, 0, pz - 1, "water_cauldron[level=3]")
    W.zet(px + 2, 0, pz, "bookshelf")
    W.zet(px + 2, 1, pz, "candle[candles=3,lit=true,waterlogged=false]")
    W.zet(px + 2, 0, pz + 1, "pumpkin")
    W.zet(px - 1, 0, pz - 1, "enchanting_table")
    W.anker("z9_poef", px, 0, pz + 1, 0, "Toverpeettante Poef")

    def vier(i, x, z, wat):
        W.zet(x, 0, z, "carved_pumpkin[facing=south]" if i in (1, 4) else "pumpkin")
        W.anker("z9_balzaal_pompoen_%d" % i, x, 0, z + 1, 180, wat)
    vier(1, 10, 27, "pompoen met een hoed op (de butler)")
    W.zet(10, 1, 27, "polished_blackstone_slab[type=bottom,waterlogged=false]")
    vier(2, -19, 26, "pompoen met wieltjes (een koets)")
    for a in (-1, 1):
        W.zet(-19 + a, 0, 26, "birch_trapdoor[facing=%s,half=bottom,open=true,powered=false,waterlogged=false]" % ("west" if a < 0 else "east"))
    vier(3, 23, -20, "pompoen die zucht (was een pompoen)")
    vier(4, -25, -16, "pompoen met een strikje (was een strik)")
    W.zet(-25, 1, -16, "pink_candle[candles=4,lit=false,waterlogged=false]")
    # patch: pumpkins, leaves, shrubs; never on paths or stand spots
    rng = np.random.RandomState(6)
    n = 0
    vrij = [a["p"] for a in W.ankers.values()]
    for _ in range(500):
        a, r = rng.uniform(0, 2 * PI), rng.uniform(17.5, 32)
        x, z = int(math.floor(PX + r * math.cos(a))), int(math.floor(PZ + r * math.sin(a)))
        if math.hypot(x, z) > 31 or z < -27 or W.get(x, -1, z).split("[")[0].split(":")[1] in ("packed_mud", "mud_bricks", "coarse_dirt", "gravel", "smooth_quartz"):
            continue
        if any(not W.leeg(x + dx, yy, z + dz) for dx in (-1, 0, 1) for dz in (-1, 0, 1) for yy in (0, 1, 2, 3)):
            continue
        if any(abs(x + W.d[0] - p[0]) < 3 and abs(z + W.d[2] - p[2]) < 3 for p in vrij) or (abs(z - PZ) < 6 and x > PX + 14) or (x < -16 and 4 < z < 20):
            continue
        if rng.rand() < .45:
            W.zet(x, 0, z, ("pumpkin", "pumpkin", "jack_o_lantern[facing=%s]" % ("south", "east", "west")[n % 3])[n % 3])
            W.zet(x + 1, 0, z, BLAD("azalea"), keep=True)
        else:
            F.struik(W, x, 0, z, 1.25, ("flowering_azalea", "azalea", "cherry")[n % 3])
        n += 1
        if n > 34:
            break
    for (x, z) in ((-9, 31), (3, 31), (-11, 26), (4, 27)):
        H.lichtpaal(W, x, z, h=2, hout="cherry")
    W.anker("z9_balzaal_slotbord", -8, 0, 30, 0, "hier komt het slotbord (vr_z9_slotbord), kijkt naar het zuiden")
    H.decoranker(W, 0, -34, 26, ["vijf sterren", "drie extra torens met paars dak", "wassende maan"])
    W.anker("z9_balzaal_ingang", -2, 0, 33, 180, "begin van het pad")
    W.anker("z9_balzaal_strook_wiel", PX + 11, 0, PZ + 17, 180, "strookje aan een wiel van de pompoen")


def bouw(W, x=0, y=84, z=0):
    W = W.verschoven(x, y, z)
    voor = set(W.ankers)
    schil(W)
    onderstel(W)
    zaal(W)
    portaal(W)
    ramen(W)
    kroon(W)
    ranken(W)
    klok(W)
    inrichting(W)
    erf(W)
    H.hernoem(W, voor, "05", "balzaal")
    return W


BINNEN = dict(amb=(1.15, 1.02, .88), zonkl=(.5, .45, .4))
FOTO = dict(buiten=dict(pos=(-28, 24, 66), kijk=(-3, 16, 0), fov=58), zaal=dict(pos=(PX - .5, FL + 2.4, PZ + 9.5), kijk=(CX, FL + 4, PZ - 4), fov=88, licht=BINNEN),
            dek=dict(pos=(PX - 17, DEK + 9, PZ + 26), kijk=(PX, DEK + 2, PZ + 8), fov=62), west=dict(pos=(-52, 16, 8), kijk=(PX, 15, PZ), fov=60),
            galerij=dict(pos=(PX - 9, GAL + 2, PZ + 4), kijk=(PX + 6, GAL, PZ - 4), fov=85, licht=BINNEN))

if __name__ == "__main__":
    H.hoofd("05", bouw, FOTO, DOOS, HOOG, [(-2, 0, 33)])
