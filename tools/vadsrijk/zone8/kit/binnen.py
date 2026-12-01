"""Interiors and stairs for the zone-8 castles: everything walkable in half steps, every room furnished.

Stairs:  trap_recht (stair blocks), wentel (square spiral), ring_trap (round flight between two radii), par_ring helper
Rooms:   tafel, bed, haard, toog, vaten, kroon, schap, meubileer (a whole rectangle by role), woonhuis (rvorm.huis + finished inside),
         torenkamer (a room in a round tower with doorways), schijf (round floor), ring_wand (furniture along a round wall)
Coordinates are world blocks, y = the cell the feet stand in.
"""
import math

import numpy as np

import rkit as K
import rvorm as F
from rkit import Mix, hash3
from rvorm import trap, plaat, stam, luik, lantaarn, PI, RICHT, TEGEN

HANG = "lantern[hanging=true,waterlogged=false]"
KETTING = "iron_chain[axis=y,waterlogged=false]"
VAT = "barrel[facing=up,open=false]"
KANDEL = "candle[candles=3,lit=true,waterlogged=false]"
KAMPV = "campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]"
LOOP = {"north": "east", "south": "west", "east": "south", "west": "north"}


def vat(f="up"):
    return "barrel[facing=%s,open=false]" % f


def graden(dx, dz):
    return math.degrees(math.atan2(dz, dx))


# ------------------------------------------------------------------------------------------------ stairs
def trap_recht(W, x, z, y0, f, n, breed=2, hout="spruce", onder=None, zij="rechts", vrij=3):
    """n stair blocks going up in direction f, first step at (x, z) on floor y0 (ends on floor y0 + n one cell further).
    breed cells wide to the right of the walking direction; onder = fill material below (None = one block underneath)."""
    dx, dz = RICHT[f]
    sx, sz = RICHT[LOOP[f]]
    if zij == "links":
        sx, sz = -sx, -sz
    for k in range(n):
        for b in range(breed):
            a, c = x + dx * k + sx * b, z + dz * k + sz * b
            W.vul(a, y0 + k + 1, c, a, y0 + k + vrij, c, None)
            W.zet(a, y0 + k, c, trap(hout, f))
            if onder:
                W.vul(a, y0, c, a, y0 + k - 1, c, onder) if k else None
            elif k:
                W.zet(a, y0 + k - 1, c, trap(hout, TEGEN[f], "top"))
    return x + dx * n, y0 + n, z + dz * n


def wentel(W, cx, cz, y0, y1, rin=0, breed=1, mat="bricks", pl=None, hoek0=0, rechts=True, paal=None, per=None, vrij=3, leuning=None):
    """Square spiral round a pillar of (2 rin + 1)^2: climbs from floor y0 to y1 in half steps. per = rise per turn
    (max 4 (rin + 1)). hoek0 = start side 0..3 (0 = east, going south (clockwise) when rechts). Returns the end cell (x, z)."""
    pl = pl or plaat("brick")
    c0 = rin + 1
    per = min(per or 4 * c0, 4 * c0)
    R = rin + breed
    W.vul(cx - rin, y0, cz - rin, cx + rin, y1 + 1, cz + rin, paal or mat)
    cel = []
    for dx in range(-R, R + 1):
        for dz in range(-R, R + 1):
            c = max(abs(dx), abs(dz))
            if c <= rin:
                continue
            a = (math.atan2(dz if rechts else -dz, dx) / (2 * PI) - hoek0 / 4) % 1.0
            # position along the square ring (so every ring cell is an even step)
            q = _vierkant(dx, dz if rechts else -dz, c)
            fr = (q - hoek0 / 4) % 1.0
            cel.append((dx, dz, c, fr))
    rise = y1 - y0
    turns = int(math.ceil(rise / per)) + 1
    uit = (cx, cz)
    W.vul(cx - R, y0, cz - R, cx + R, y1 + vrij - 1, cz + R, None)
    W.vul(cx - rin, y0, cz - rin, cx + rin, y1 + 1, cz + rin, paal or mat)
    for t in range(turns):
        for (dx, dz, c, fr) in cel:
            h = (t + fr) * per + .5
            if h > rise + per * .0 + .49 and not (h <= rise + .5):
                continue
            hh = math.floor(h * 2 + 1e-6) / 2
            if hh > rise:
                continue
            y = y0 + hh
            v = math.floor(y)
            if y - v > .25:
                W.zet(cx + dx, v, cz + dz, pl)
                W.zet(cx + dx, v - 1, cz + dz, mat, keep=True) if False else None
            else:
                W.zet(cx + dx, v - 1, cz + dz, mat)
            if hh >= rise:
                uit = (cx + dx, cz + dz)
    return uit


def _vierkant(dx, dz, c):
    """0..1 along the square ring of radius c, starting in the middle of the east side, clockwise (x to z)."""
    if dx == c and dz < c and dz >= 0:
        p = dz
    elif dz == c and dx > -c:
        p = c + (c - dx)
    elif dx == -c and dz > -c:
        p = 3 * c + (c - dz)
    elif dz == -c and dx < c:
        p = 5 * c + (dx + c)
    else:
        p = 7 * c + (dz + c)
    return (p % (8 * c)) / (8 * c)


def ring_trap(W, cx, cz, r0, r1, y0, y1, a0, a1, mat, pl, leuning=None, vrij=3, dik=1, r1fn=None, onder=None, buiten=None):
    """Round flight of half steps between radii r0 and r1 (r1fn(y) overrides r1), from angle a0 to a1 (degrees, may exceed 360),
    from floor y0 to floor y1. Checks that no step is steeper than half a block. leuning = fence on the inner edge."""
    rond = math.radians(a1 - a0)
    eis = abs(y1 - y0) / (.5 * r0)
    if abs(rond) < eis:
        raise ValueError("ring_trap te steil: %.0f graden nodig, %.0f gegeven" % (math.degrees(eis), a1 - a0))
    R = r1 + 2
    b = W.box(cx - R, min(y0, y1) - 3, cz - R, cx + R, max(y0, y1) + vrij, cz + R)
    sl, x, y, z = b
    dx, dz = x + .5 - cx, z + .5 - cz
    d = np.hypot(dx, dz)
    sg = 1 if rond > 0 else -1
    a = ((np.arctan2(dz, dx) - math.radians(a0)) * sg) % (2 * PI)
    t = a / abs(rond)
    rb = np.vectorize(r1fn)(y).astype(float) if r1fn else r1
    ok = (t <= 1) & (d >= r0) & (d <= rb)
    hh = np.floor((y0 + (y1 - y0) * t) * 2 + 1e-6) / 2
    vol = np.floor(hh)
    W.put(sl, ok & (y >= hh) & (y < hh + vrij), None, x, y, z)
    W.put(sl, ok & (y < vol) & (y >= vol - dik) & (y >= min(y0, y1) - 1), mat, x, y, z)
    W.put(sl, ok & (y == vol) & (hh - vol > .25), pl, x, y, z)
    if onder is not None:
        W.put(sl, ok & (y < vol) & (y >= onder), mat, x, y, z)
    if leuning:
        oi = (t <= .97) & (d >= r0 - 1.0) & (d < r0)
        W.put(sl, oi & (y == np.ceil(hh)) & (hh > y0 + .6), leuning, x, y, z, keep=True)
        W.put(sl, oi & (y == np.ceil(hh) - 1) & (hh > y0 + .6), mat, x, y, z, keep=True)
    if buiten:
        oi = (t <= .97) & (d > r1) & (d <= r1 + 1.0)
        W.put(sl, oi & (y == np.ceil(hh)) & (hh > y0 + .6), buiten, x, y, z, keep=True)
        W.put(sl, oi & (y == np.ceil(hh) - 1) & (hh > y0 + .6), mat, x, y, z, keep=True)


def schijf(W, cx, cz, r, y, mat, keep=False):
    """Round floor: solid layer y (walk on y + 1)."""
    W.omw(cx, cz, y, [r], mat, keep=keep)


def gat_rand(W, cx, cz, r0, y, a0, a1, hek):
    """Railing on a floor (feet cell y) along a stair opening: on radius r0 - 1 .. r0 between two angles."""
    b = W.box(cx - r0 - 1, y, cz - r0 - 1, cx + r0 + 1, y, cz + r0 + 1)
    sl, x, yy, z = b
    dx, dz = x + .5 - cx, z + .5 - cz
    d = np.hypot(dx, dz)
    a = (np.degrees(np.arctan2(dz, dx)) - a0) % 360
    W.put(sl, (d < r0) & (d >= r0 - 1.0) & (a <= (a1 - a0) % 360), hek, x, yy, z, keep=True)


# ------------------------------------------------------------------------------------------------ furniture
def bed(W, x, y, z, f, kleur="red"):
    """Bed: foot at (x, z), head one cell further in direction f."""
    dx, dz = RICHT[f]
    W.zet(x, y, z, "%s_bed[facing=%s,occupied=false,part=foot]" % (kleur, f))
    W.zet(x + dx, y, z + dz, "%s_bed[facing=%s,occupied=false,part=head]" % (kleur, f))


def stoel(W, x, y, z, rug, hout="spruce"):
    """Chair: the back towards direction rug."""
    W.zet(x, y, z, trap(hout, rug))


def tafel(W, x, y, z, n=3, as_="x", hout="spruce", stoelen=True, dek=("cake[bites=0]", KANDEL, None), breed=1, seed=0):
    """Table of n cells along as_ with chairs on both long sides."""
    for i in range(n):
        for b in range(breed):
            a, c = (x + i, z + b) if as_ == "x" else (x + b, z + i)
            f = ("east" if i == 0 else "west") if as_ == "x" else ("south" if i == 0 else "north")
            W.zet(a, y, c, trap(hout, f, "top") if i in (0, n - 1) else plaat(hout, "top"))
            d = dek[int(hash3(a, y, c, seed + 3) * len(dek)) % len(dek)]
            if d:
                W.zet(a, y + 1, c, d)
        if stoelen and (n < 3 or i % 2 == 0 or n > 5):
            for q, f in ((-1, "north"), (breed, "south")):
                a, c = (x + i, z + q) if as_ == "x" else (x + q, z + i)
                stoel(W, a, y, c, f if as_ == "x" else {"north": "west", "south": "east"}[f], hout)


def haard(W, x, y, z, f, mat="bricks", h=4, breed=3):
    """Fireplace against the wall behind it: (x, z) = the fire cell, f = direction it looks into the room."""
    sx, sz = RICHT[LOOP[f]]
    dx, dz = RICHT[f]
    n = breed // 2
    for i in range(-n, n + 1):
        W.vul(x + sx * i, y, z + sz * i, x + sx * i, y + h - 1, z + sz * i, mat)
    W.zet(x, y, z, "campfire[facing=%s,lit=true,signal_fire=false,waterlogged=false]" % f)
    W.zet(x, y + 1, z, None)
    W.zet(x, y - 1, z, mat)
    W.vul(x - sx * n, y + 2, z - sz * n, x + sx * n, y + 2, z + sz * n, "chiseled_stone_bricks")
    W.zet(x, y + 2, z, mat)
    W.zet(x + sx * n, y + 3, z + sz * n, mat)


def kroon(W, x, y, z, n=1, blok=HANG, hang=KETTING):
    """Hanging light: ceiling cell y (first solid above is y + 1): n chains then the lamp."""
    for k in range(1, 14):                                  # reach the ceiling
        if not W.leeg(x, y + k, z):
            break
        W.zet(x, y + k, z, hang)
    for k in range(n):
        W.zet(x, y - k, z, hang)
    W.zet(x, y - n, z, blok)


def luchter(W, x, y, z, n=3, r=2, mat="dark_oak"):
    """Wheel chandelier: hangs n chains under the ceiling cell y (the chain goes on up to the first block)."""
    for k in range(1, 16):
        if not W.leeg(x, y + k, z):
            break
        W.zet(x, y + k, z, KETTING)
    for k in range(n):
        W.zet(x, y - k, z, KETTING)
    yy = y - n
    W.zet(x, yy, z, stam("stripped_%s_log" % mat))
    for (dx, dz) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        for q in range(1, r + 1):
            W.zet(x + dx * q, yy, z + dz * q, mat + "_fence")
        W.zet(x + dx * r, yy - 1, z + dz * r, HANG)
    W.zet(x, yy - 1, z, HANG)


def schap(W, x, y, z, seed=0):
    """One wall unit, 2 high, from a seed."""
    k = int(hash3(x, y, z, seed) * 6.99)
    a = ["bookshelf", VAT, "spruce_planks", VAT, "crafting_table", "bookshelf", "chiseled_bookshelf[facing=north,slot_0_occupied=true,slot_1_occupied=true,slot_2_occupied=true,slot_3_occupied=true,slot_4_occupied=true,slot_5_occupied=true]"][k]
    b = ["bookshelf", KANDEL, "potted_poppy", lantaarn(), "flower_pot", KANDEL, "potted_dandelion"][k]
    W.zet(x, y, z, a)
    W.zet(x, y + 1, z, b)


ROL = {
    "woon": [VAT, "bookshelf", "crafting_table", "loom[facing=south]", "flower_pot+spruce_planks", "lantern+barrel", "composter[level=3]", "candle+spruce_planks"],
    "slaap": ["bookshelf", "candle+spruce_planks", VAT, "flower_pot+barrel", "lantern+spruce_planks"],
    "keuken": ["furnace[facing=south,lit=false]", "smoker[facing=south,lit=true]", VAT, "cake[bites=0]+spruce_planks", "water_cauldron[level=3]", "hay_block[axis=y]", "pumpkin+barrel", "melon"],
    "smid": ["anvil[facing=north]", "blast_furnace[facing=south,lit=true]", "smithing_table", "grindstone[face=floor,facing=north]", "water_cauldron[level=3]", VAT, "iron_block", "lantern+barrel"],
    "bank": ["barrel[facing=up,open=false]", "chiseled_bookshelf[facing=north,slot_0_occupied=true,slot_1_occupied=true,slot_2_occupied=true,slot_3_occupied=false,slot_4_occupied=true,slot_5_occupied=true]", "gold_block", "lantern+barrel", "bookshelf", "raw_gold_block"],
    "herberg": [VAT, "lantern+barrel", VAT, "cake[bites=2]+spruce_planks", "hay_block[axis=y]", "candle+barrel"],
    "vis": [VAT, "dried_kelp_block", "lantern+barrel", "composter[level=5]", "sponge+barrel", "bookshelf", "water_cauldron[level=3]"],
    "bakker": ["furnace[facing=south,lit=true]", "cake[bites=0]+spruce_planks", "hay_block[axis=y]", "cake[bites=3]+barrel", VAT, "lantern+barrel"],
    "wacht": [VAT, "target", "lantern+barrel", "smithing_table", "hay_block[axis=y]", "fletching_table"],
    "honing": ["honeycomb_block", "beehive[facing=south,honey_level=5]", "lantern+barrel", VAT, "honey_block", "honeycomb_block"],
}
KAAL = {"lantern": lantaarn(), "candle": KANDEL}


def zet_meubel(W, x, y, z, m, f="south"):
    """One furniture spec ('a' or 'top+under') at a cell; facing pieces look in direction f."""
    if "+" in m:
        t, o = m.split("+")
        W.zet(x, y, z, VAT if o == "barrel" else o)
        W.zet(x, y + 1, z, KAAL.get(t, t))
        return
    W.zet(x, y, z, m.replace("facing=south", "facing=" + f) if "axis" not in m else m)


def meubileer(W, x1, z1, x2, z2, y, rol, vrij=(), seed=0, dicht=.75, midden=True, h=3, licht=True, kleur="red", bedden=0, hout="spruce"):
    """Furnish an interior rectangle (inclusive cells) by role. vrij = cells that stay free (door cells, stairs + one around them)."""
    vr = set()
    for (a, b) in vrij:
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                if abs(dx) + abs(dz) <= 1:
                    vr.add((a + dx, b + dz))
    rand = []
    for a in range(x1, x2 + 1):
        rand += [(a, z1, "south"), (a, z2, "north")]
    for b in range(z1 + 1, z2):
        rand += [(x1, b, "east"), (x2, b, "west")]
    # beds first: head against the wall z1 or z2
    n = 0
    bezet = set()
    if bedden:
        for zz, f, d in ((z1 + 1, "north", -1), (z2 - 1, "south", 1)):
            for a in range(x1, x2 + 1, 2):
                if n >= bedden:
                    break
                cs = [(a, zz), (a, zz + d)]
                if any(c in vr or not W.leeg(c[0], y, c[1]) for c in cs) or zz + d < z1 or zz + d > z2 or z2 - z1 < 3:
                    continue
                bed(W, a, y, zz, f, kleur)
                bezet |= set(cs)
                n += 1
                if a + 1 <= x2 and (a + 1, zz + d) not in vr and W.leeg(a + 1, y, zz + d):
                    zet_meubel(W, a + 1, y, zz + d, "lantern+spruce_planks" if n % 2 else "candle+barrel")
                    bezet.add((a + 1, zz + d))
    ml = ROL[rol]
    for i, (a, b, f) in enumerate(rand):
        if (a, b) in vr or (a, b) in bezet or not W.leeg(a, y, b) or not W.leeg(a, y + 1, b):
            continue
        r = float(hash3(a, y, b, seed + 11))
        if r > dicht:
            continue
        zet_meubel(W, a, y, b, ml[int(r / dicht * len(ml)) % len(ml)], f)
    if midden and x2 - x1 >= 4 and z2 - z1 >= 4:
        cx, cz = (x1 + x2) // 2, (z1 + z2) // 2
        if not any((cx + d, cz + e) in vr for d in (-1, 0, 1) for e in (-1, 0, 1)):
            tafel(W, cx - 1, y, cz, 2 if x2 - x1 < 6 else 3, "x", hout, seed=seed)
    if licht:
        cx, cz = (x1 + x2) // 2, (z1 + z2) // 2
        for k in range(h, h + 7):
            if not W.leeg(cx, y + k, cz):
                if k >= 3 and "lantern" not in W.get(cx, y + k, cz):
                    for q in range(3, k - 1):
                        W.zet(cx, y + q + 1, cz, KETTING)
                    W.zet(cx, y + 3 if k > 3 else y + k - 1, cz, HANG) if k > 3 else None
                break


# ------------------------------------------------------------------------------------------------ houses
def woonhuis(W, x, z, y, w, d, stijl="beer", nok="x", verd=1, deur="south", rol="woon", seed=0, schoorsteen=True, bloem=True, kleur="red", h=4):
    """rvorm.huis with a finished inside: furniture by role, real stairs to the upper floor, beds upstairs (or in the only room)."""
    F.huis(W, x, z, y, w, d, h, stijl, nok, verd, deur, seed=seed, schoorsteen=schoorsteen, bloem=bloem)
    s = F.STIJL[stijl]
    x2, z2 = x + w - 1, z + d - 1
    a1, b1, a2, b2 = x + 1, z + 1, x2 - 1, z2 - 1
    dx, dz = RICHT[deur]
    mx, mz = (x + x2) // 2, (z + z2) // 2
    px, pz = (mx, z2) if deur == "south" else (mx, z) if deur == "north" else (x2, mz) if deur == "east" else (x, mz)
    ix, iz = px - dx, pz - dz                            # the cell behind the door
    vrij = [(ix, iz), (ix - dx, iz - dz)]
    trapc = []
    if verd > 1:                                         # stairs along the wall opposite the door
        langs_x = deur in ("south", "north")
        n = h + 1
        if langs_x:
            zz = b1 if deur == "south" else b2
            f = "east"
            for k in range(n):
                trapc.append((a1 + k, zz))
        else:
            xx = a1 if deur == "east" else a2
            f = "south"
            for k in range(n):
                trapc.append((xx, b1 + k))
        for k, (a, b) in enumerate(trapc):
            W.vul(a, y, b, a, y + h + 2, b, None) if k >= 1 else W.vul(a, y, b, a, y + h - 1, b, None)
            W.zet(a, y + k, b, trap(s["plank"], f))
            for q in range(max(0, k - 1), k):
                W.zet(a, y + q, b, s["plank"] + "_planks" if q else trap(s["plank"], TEGEN[f], "top"))
        vrij += trapc
        vrij += [(trapc[0][0] + (0 if langs_x else (1 if deur == "east" else -1)), trapc[0][1] + ((1 if deur == "south" else -1) if langs_x else 0))]
    binnen_bed = 1 if verd == 1 and rol in ("woon", "honing", "wacht") else 0
    meubileer(W, a1, b1, a2, b2, y, rol, vrij, seed, .62, w * d >= 72, 3, True, kleur, binnen_bed, s["plank"])
    if verd > 1:
        yy = y + h + 1
        bov = list(trapc)
        la, lb = trapc[-1]
        fx, fz = RICHT[f]
        bov += [(la + fx, lb + fz)]
        # railing along the hole
        for k, (a, b) in enumerate(trapc[1:], 1):
            hx, hz = (0, 1 if deur == "south" else -1) if langs_x else (1 if deur == "east" else -1, 0)
            if k < len(trapc) - 1 or True:
                W.zet(a + hx, yy, b + hz, s["plank"] + "_fence", keep=True) if k < len(trapc) else None
        W.zet(la + (0 if langs_x else (1 if deur == "east" else -1)), yy, lb + ((1 if deur == "south" else -1) if langs_x else 0), s["plank"] + "_fence")
        meubileer(W, a1 - 1, b1 - 1, a2 + 1, b2 + 1, yy, "slaap", bov + [(a1 - 1 if not langs_x else a, b) for (a, b) in []], seed + 3, .45, False, 3, False, kleur, 3 if w * d >= 72 else 2, s["plank"])
    return (px + dx, y, pz + dz)


def torenkamer(W, cx, cz, r, y, h=4, deuren=(), vloer="spruce_planks", breed=2, hoog=3, rol="wacht", seed=0, diep=6, licht=True):
    """A room in a (closed) round tower: carve radius r, floor, doorways in the given directions (degrees), furniture on the wall."""
    W.omw(cx, cz, y, [r] * h, None)
    W.omw(cx, cz, y - 1, [r], vloer)
    for yy in (y - 1, y + h):                               # (a wider floor: no gap to the hollow shell, nobody falls in)
        W.omw(cx, cz, yy, [r + 1.9], vloer, keep=True)
    for g in deuren:
        a = math.radians(g)
        c, s = math.cos(a), math.sin(a)
        W.vorm(cx - r - diep, y, cz - r - diep, cx + r + diep, y + hoog - 1, cz + r + diep,
               lambda X, Y, Z: ((X - cx) * c + (Z - cz) * s > 0) & ((X - cx) * c + (Z - cz) * s < r + diep) & (np.abs(-(X - cx) * s + (Z - cz) * c) < breed / 2), None)
        W.vorm(cx - r - diep, y - 1, cz - r - diep, cx + r + diep, y - 1, cz + r + diep,
               lambda X, Y, Z: ((X - cx) * c + (Z - cz) * s > 0) & ((X - cx) * c + (Z - cz) * s < r + 2.5) & (np.abs(-(X - cx) * s + (Z - cz) * c) < breed / 2), vloer)
    ring_wand(W, cx, cz, r, y, rol, seed, [(g - 40, g + 40) for g in deuren])
    if licht:
        kroon(W, math.floor(cx), y + h - 1, math.floor(cz), 0)


def ring_wand(W, cx, cz, r, y, rol, seed=0, vrij=(), dicht=.6, ml=None, r_in=None):
    """Furniture cells along the inside of a round wall of radius r; vrij = [(a0, a1)] degrees that stay free."""
    b = W.box(cx - r, y, cz - r, cx + r, y, cz + r)
    sl, x, yy, z = b
    ml = ml or ROL[rol]
    for X, Z in zip(x.ravel(), z.ravel()):
        dx, dz = X + .5 - cx, Z + .5 - cz
        d = math.hypot(dx, dz)
        if d > r or d < (r_in if r_in is not None else r - 1.15):
            continue
        g = math.degrees(math.atan2(dz, dx))
        if any((g - a) % 360 <= (c - a) % 360 for (a, c) in vrij):
            continue
        if not W.leeg(X, y, Z) or not W.leeg(X, y + 1, Z):
            continue
        h = float(hash3(X, y, Z, seed + 5))
        if h > dicht:
            continue
        f = ("west" if dx > 0 else "east") if abs(dx) > abs(dz) else ("north" if dz > 0 else "south")
        zet_meubel(W, X, y, Z, ml[int(h / dicht * len(ml)) % len(ml)], f)


def deur(W, x, y, z, f, hout="spruce", dubbel=None):
    """Door in a wall: f = the direction you look when you walk in (the door stands on that side); dubbel = side of a second leaf."""
    for k, hf in ((0, "lower"), (1, "upper")):
        W.zet(x, y + k, z, "%s_door[facing=%s,half=%s,hinge=%s,open=false,powered=false]" % (hout, f, hf, "left"))
    if dubbel:
        sx, sz = RICHT[LOOP[f]]
        for k, hf in ((0, "lower"), (1, "upper")):
            W.zet(x + sx, y + k, z + sz, "%s_door[facing=%s,half=%s,hinge=right,open=false,powered=false]" % (hout, f, hf))
            W.zet(x, y + k, z, "%s_door[facing=%s,half=%s,hinge=left,open=false,powered=false]" % (hout, f, hf))


def toog(W, x, y, z, n, as_="x", hout="dark_oak"):
    """Bar counter of n cells."""
    for i in range(n):
        a, c = (x + i, z) if as_ == "x" else (x, z + i)
        W.zet(a, y, c, hout + "_planks")
        W.zet(a, y + 1, c, [None, KANDEL, None, "cake[bites=0]", "flower_pot", None][(i * 5 + 1) % 6] or None)


def kampvuur(W, x, y, z, hout="stripped_spruce_log"):
    """Campfire spot with four log seats (a kampvuur anchor belongs on it)."""
    W.zet(x, y, z, KAMPV)
    W.vul(x - 1, y - 1, z - 1, x + 1, y - 1, z + 1, "cobblestone")
    for (dx, dz, a) in ((3, 0, "z"), (-3, 0, "z"), (0, 3, "x"), (0, -3, "x")):
        for q in (-1, 0, 1):
            W.zet(x + dx + (q if a == "x" else 0), y, z + dz + (q if a == "z" else 0), plaat("spruce") if q else plaat("spruce"))
