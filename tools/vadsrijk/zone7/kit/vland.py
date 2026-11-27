"""Vadswatt, ronde "fantasy": landschap tegen kale vlaktes. Bomen (eik, kers, berk, bloesemazalea, dadelpalm),
struiken, rotspartijen, heggen, boomgaarden, karrenpaden, beekjes, en het karavaanrustplaatsje aan de
Zijdeland-kant van de ophaalbrug.
"""
import math
import numpy as np
from vpalet import b, trap, plaat, staaf
import vbouw as VB
from vbouw import doos, zet, Y0

BLAD = {
    "eik": "minecraft:oak_leaves[persistent=true,distance=1,waterlogged=false]",
    "kers": "minecraft:cherry_leaves[persistent=true,distance=1,waterlogged=false]",
    "berk": "minecraft:birch_leaves[persistent=true,distance=1,waterlogged=false]",
    "azalea": "minecraft:flowering_azalea_leaves[persistent=true,distance=1,waterlogged=false]",
    "palm": "minecraft:jungle_leaves[persistent=true,distance=1,waterlogged=false]",
    "appel": "minecraft:azalea_leaves[persistent=true,distance=1,waterlogged=false]",
}
STAM = {"eik": "minecraft:oak_log[axis=y]", "kers": "minecraft:cherry_log[axis=y]", "berk": "minecraft:birch_log[axis=y]",
        "azalea": "minecraft:oak_log[axis=y]", "palm": "minecraft:jungle_log[axis=y]", "appel": "minecraft:oak_log[axis=y]"}


def grond(W, x, z):
    """y van het eerste luchtblok boven het terrein (None buiten het venster)."""
    if not W.binnen(x, Y0, z):
        return None
    T = getattr(W, "terrein", None)   # [zone 7 kaart] the ground as laid by the land + streets (bouw7: fundering7.terrein_top)
    if T is not None:
        t = int(T[W.vx(x), W.vz(z)])
        return None if t < 0 else t + 1
    h = W.hoogte(x, z)
    if h is None:
        return None
    return int(round(h)) + 1


GROND_OK = ("grass_block", "dirt", "sand", "moss", "podzol", "mud", "gravel", "roze_zand", "sandstone", "terracotta")


def _vrij_voor_boom(W, x, y, z, h, r):
    """[zone 7 kaart] a tree only on real ground, with its trunk and the middle of its crown in free air."""
    onder = W.wget(x, y - 1, z)
    if not any(w in onder for w in GROND_OK) or "dirt_path" in onder:
        return False
    for i in range(h + int(r) + 1):
        if W.wget(x, y + i, z) not in ("minecraft:air", "minecraft:cave_air", "minecraft:short_grass", "minecraft:fern"):
            return False
    for dx in (-2, 0, 2):
        for dz in (-2, 0, 2):
            s = W.wget(x + dx, y + h, z + dz)
            if s.endswith(("_log]", "_leaves]")) or "_log[" in s or "_leaves[" in s:
                return False
    return True


def boom(W, x, z, soort="eik", h=None, r=None, seed=0, y=None):
    y = grond(W, x, z) if y is None else y
    if y is None or y > Y0 + 40:
        return
    rng0 = VB.rng_van(x, z, seed, 17)
    if not _vrij_voor_boom(W, x, y, z, h or 6, r or 3.0):
        return
    rng = VB.rng_van(x, z, seed, 17)
    h = h or int(4 + rng.randint(0, 4))
    r = r or (2.2 + rng.rand() * 1.6)
    for i in range(h):
        zet(W, x, y + i, z, STAM[soort])
    blad = BLAD[soort]
    W.bol((x + 0.5, y + h + r * 0.35, z + 0.5), r, blad, ry=r * 0.8, keep=True)
    for k in range(2):
        a = rng.rand() * 6.28
        W.bol((x + 0.5 + math.cos(a) * r * 0.7, y + h - 0.5 + rng.rand(), z + 0.5 + math.sin(a) * r * 0.7), r * 0.6,
              blad, ry=r * 0.5, keep=True)
    if soort == "appel":
        for k in range(5):
            a = rng.rand() * 6.28
            zet(W, math.floor(x + 0.5 + math.cos(a) * r * 0.9), y + h + int(rng.randint(-1, 2)),
                math.floor(z + 0.5 + math.sin(a) * r * 0.9), "minecraft:red_concrete" if k % 2 else "minecraft:shroomlight")


def palm(W, x, z, h=9, seed=0):
    y = grond(W, x, z)
    if y is None:
        return
    rng = VB.rng_van(x, z, seed, 5)
    lx, lz = rng.uniform(-0.25, 0.25), rng.uniform(-0.25, 0.25)
    for i in range(h):
        zet(W, math.floor(x + lx * i), y + i, math.floor(z + lz * i), "minecraft:stripped_jungle_log[axis=y]" if i % 3 else STAM["palm"])
    tx, ty, tz = x + lx * h + 0.5, y + h, z + lz * h + 0.5
    W.bol((tx, ty, tz), 1.2, BLAD["palm"])
    for j in range(7):
        a = j * 2 * math.pi / 7 + rng.rand() * 0.4
        pts = [(tx, ty, tz), (tx + math.cos(a) * 2.8, ty + 0.8, tz + math.sin(a) * 2.8),
               (tx + math.cos(a) * 5, ty - 1.4, tz + math.sin(a) * 5)]
        W.buis(pts, [0.7, 0.6, 0.45], BLAD["palm"], keep=True)
    zet(W, math.floor(tx), ty - 1, math.floor(tz) + 1, "minecraft:cocoa[age=2,facing=north]")


def struik(W, x, z, soort="eik"):
    y = grond(W, x, z)
    if y is None:
        return
    W.bol((x + 0.5, y + 0.2, z + 0.5), 1.4, BLAD[soort], ry=1.1, keep=True, ymin=y)


def rots(W, x, z, r=4.0, seed=0, k=("minecraft:tuff", "minecraft:andesite", "minecraft:stone", "minecraft:mossy_cobblestone")):
    """Rotspartij: een paar scheve keien, deels begroeid."""
    y = grond(W, x, z)
    if y is None:
        return
    rng = VB.rng_van(x, z, seed, 23)
    for i in range(3):
        cx, cz = x + rng.uniform(-r, r) * 0.6, z + rng.uniform(-r, r) * 0.6
        rr = r * (0.45 + rng.rand() * 0.5)
        W.bol((cx, y - 1 + rr * 0.3, cz), rr, None, ry=rr * (0.7 + rng.rand() * 0.6),
              mixfn=lambda X, Y, Z, m: W.kies([b(q) for q in k], [0.45, 0.25, 0.2, 0.1], X, Y, Z, seed=seed))
    W.bol((x + 0.5, y + r * 0.6, z + 0.5), r * 0.5, BLAD["eik"], ry=0.6, keep=True)


def heg(W, pts, soort="eik", h=2):
    for (a, c) in zip(pts[:-1], pts[1:]):
        L = int(max(abs(c[0] - a[0]), abs(c[1] - a[1])))
        for i in range(L + 1):
            x = round(a[0] + (c[0] - a[0]) * i / max(L, 1))
            z = round(a[1] + (c[1] - a[1]) * i / max(L, 1))
            y = grond(W, x, z)
            if y is None:
                continue
            for k in range(h):
                zet(W, x, y + k, z, BLAD[soort], keep=True)
            if i % 11 == 5:
                boom(W, x, z, "eik" if (x + z) % 3 else "berk", seed=i)


def pad(W, pts, breed=2, k="minecraft:dirt_path", lantaarns=0):
    """Karrenpad (kronkelend tussen de punten), optioneel met lantaarnpaaltjes."""
    n = 0
    for (a, c) in zip(pts[:-1], pts[1:]):
        L = math.hypot(c[0] - a[0], c[1] - a[1])
        for i in range(int(L * 2) + 1):
            t = i / max(1, L * 2)
            x = a[0] + (c[0] - a[0]) * t
            z = a[1] + (c[1] - a[1]) * t
            ox = math.sin(t * math.pi) * math.sin((a[0] + a[1]) * 0.1) * L * 0.08
            x += ox * (c[1] - a[1]) / max(L, 1)
            z -= ox * (c[0] - a[0]) / max(L, 1)
            for dx in range(-breed // 2, breed - breed // 2):
                for dz in range(-breed // 2, breed - breed // 2):
                    xx, zz = math.floor(x) + dx, math.floor(z) + dz
                    y = grond(W, xx, zz)
                    if y is not None and y < Y0 + 30:
                        boven = W.wget(xx, y, zz)   # [zone 7 kaart] never a path under a building; plants on it go
                        if boven not in ("minecraft:air", "minecraft:cave_air"):
                            if any(w in boven for w in ("wheat", "carrots", "beetroots", "potatoes", "grass", "fern", "tulip",
                                                         "allium", "daisy", "cornflower", "bush", "leaves", "flower")):
                                zet(W, xx, y, zz, "minecraft:air")
                                if "leaves" in W.wget(xx, y + 1, zz):
                                    zet(W, xx, y + 1, zz, "minecraft:air")
                            else:
                                continue
                        zet(W, xx, y - 1, zz, k)
            n += 1
            if lantaarns and n % (lantaarns * 2) == 0:
                y = grond(W, math.floor(x) + breed, math.floor(z))
                if y is not None:
                    VB.lantaarnpaal(W, math.floor(x) + breed, y, math.floor(z), 3)


def boomgaard(W, x1, z1, x2, z2, soort="appel", stap=6, seed=0):
    rng = VB.rng_van(x1, z1, seed)
    for x in range(x1, x2 + 1, stap):
        for z in range(z1, z2 + 1, stap):
            if rng.rand() < 0.9:
                boom(W, x + int(rng.randint(-1, 2)), z + int(rng.randint(-1, 2)), soort, h=3 + int(rng.randint(0, 2)),
                     r=2.0 + rng.rand() * 0.8, seed=seed)


def beek(W, pts, breed=3):
    """Beekje: ingesneden water met kiezels langs de rand."""
    for (a, c) in zip(pts[:-1], pts[1:]):
        L = math.hypot(c[0] - a[0], c[1] - a[1])
        for i in range(int(L * 2) + 1):
            t = i / max(1, L * 2)
            x = a[0] + (c[0] - a[0]) * t + math.sin(i * 0.11) * 3
            z = a[1] + (c[1] - a[1]) * t + math.cos(i * 0.09) * 3
            for dx in range(-breed, breed + 1):
                for dz in range(-breed, breed + 1):
                    d = math.hypot(dx, dz)
                    xx, zz = math.floor(x) + dx, math.floor(z) + dz
                    y = grond(W, xx, zz)
                    if y is None or y > Y0 + 30:
                        continue
                    if d <= breed - 1.2:
                        doos(W, xx, y - 2, zz, xx, y - 1, zz, "minecraft:water[level=0]")
                        zet(W, xx, y - 3, zz, "minecraft:gravel")
                        doos(W, xx, y, zz, xx, y + 3, zz, "minecraft:air")
                    elif d <= breed:
                        zet(W, xx, y - 1, zz, "minecraft:gravel" if (xx + zz) % 3 else "minecraft:mossy_cobblestone")


def karavaan(W, x, z):
    """Rustplaats voor karavanen uit het Zijdeland: tentjes in zijdekleuren, kisten, een kampvuur en palmen."""
    for (dx, dz, kl) in ((0, 0, "orange"), (9, 4, "pink"), (3, 10, "magenta"), (-7, 7, "yellow")):
        tx, tz = x + dx, z + dz
        y = grond(W, tx, tz)
        if y is None:
            continue
        for i in range(4):
            doos(W, tx - 3 + i, y + i, tz - 2, tx + 3 - i, y + i, tz + 2, f"minecraft:{kl}_wool")
        doos(W, tx - 2, y, tz - 2, tx + 2, y + 2, tz - 2, "minecraft:air")
        zet(W, tx, y + 4, tz, "minecraft:dark_oak_fence")
        zet(W, tx, y + 5, tz, "lantaarn")
    y = grond(W, x + 2, z + 5)
    if y is not None:
        zet(W, x + 2, y, z + 5, "minecraft:campfire[lit=true,signal_fire=false,waterlogged=false,facing=north]")
        for (dx, dz) in ((4, 4), (5, 6), (-1, 3)):
            zet(W, x + dx, grond(W, x + dx, z + dz) or y, z + dz, "minecraft:barrel[facing=up,open=false]")
        W.wguh(x + 3.5, y, z + 7.5, 200, skin="guh_golden", sitting=True)
        W.wguh(x + 0.5, y, z + 6.5, 120, skin="guh", sitting=True)
    for (dx, dz) in ((-12, -2), (14, -3), (16, 12), (-10, 16), (6, 18)):
        palm(W, x + dx, z + dz, h=8 + (dx % 4), seed=dx)


def zijdeland_rand(W):
    """De Zijdeland-oever bij de brug: palmen, rotsen, struiken, de karavaanplaats en een weg met lantaarns."""
    if not W.raakt(-200, Y0 - 5, 262, 220, Y0 + 30, 470):
        return
    karavaan(W, -118, 300)
    karavaan(W, 40, 318)
    rng = VB.rng_van(4, 4, 4)
    for i in range(240):
        if i < 120:
            x = int(rng.uniform(-150, 150))
            z = int(rng.uniform(272, 380))
        else:
            x = int(rng.uniform(-190, 210))
            z = int(rng.uniform(272, 460))
        if abs(x) < 8 or (abs(x + 118) < 14 and abs(z - 307) < 14) or (abs(x - 40) < 14 and abs(z - 325) < 14):
            continue
        v = rng.rand()
        zicht = abs(x - (-98 + (350 - z) * 0.83)) < 34 and z < 350
        if zicht and v < 0.5:
            v = 0.3 + v * 0.2 if v < 0.3 else v
        if v < 0.3:
            palm(W, x, z, h=7 + int(rng.randint(0, 5)), seed=i)
        elif v < 0.5:
            rots(W, x, z, r=(1.4 + rng.rand() * 1.4) if zicht else (2.0 + rng.rand() * 2.5), seed=i,
                 k=("minecraft:smooth_sandstone", "minecraft:terracotta", "minecraft:sandstone", "minecraft:pink_terracotta"))
        elif v < 0.8:
            y = grond(W, x, z)
            if y is not None:   # [zone 7 kaart] grass only on grass, a dry bush now and then on sand (no random tufts)
                onder = W.wget(x, y - 1, z)
                if "grass_block" in onder:
                    for dx in range(-1, 2):
                        for dz in range(-1, 2):
                            if "grass_block" in W.wget(x + dx, y - 1, z + dz) and (dx + dz + i) % 2 == 0:
                                zet(W, x + dx, y, z + dz, "minecraft:short_grass", keep=True)
                elif v < 0.56:
                    zet(W, x, y, z, "minecraft:dead_bush")
        else:
            struik(W, x, z, "azalea" if v < 0.9 else "eik")
