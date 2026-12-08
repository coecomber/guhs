"""Zone 11 land II (slice land2): the building pieces of De Pompgordel (pure drawing on a land2_kit window, world coordinates,
y = the cell the feet stand in; the paving of land II is stand y 100, floor block 99).

Grey palette of the gordel (BOUWPLAN11 5): grey stone, rust, iron; freed colours only where tint11 should turn them (grass in the
tanks, flowers in the planters, leaves on the pipes and tanks). Never light_gray_concrete outside the Vadsleiding pieces (tint11 makes
it a pipe), never coloured concrete, brick or deepslate-tile roofs (tint), nothing that ticks (no copper that ages: waxed only, no
crops, no fire: the campfires are the camp's own).
"""
import math

import numpy as np

import adapter as A
from rvorm import trap, plaat

Y = 100                                 # stand height of the paving
DECOR = "guhs:vr_zone11_decor[facing={f},ring={r},soort={s}]"
LICHT = "light[level=15,waterlogged=false]"
LICHT_ZACHT = "light[level=11,waterlogged=false]"

STEEN = A.Mix(("stone_bricks", 50), ("cracked_stone_bricks", 12), ("andesite", 14), ("polished_andesite", 18), ("tuff_bricks", 6), seed=201)
VOET = A.Mix(("polished_andesite", 60), ("andesite", 25), ("cobblestone", 15), seed=202)
TANK = A.Mix(("smooth_stone", 40), ("polished_andesite", 30), ("andesite", 12), ("light_gray_terracotta", 10), ("waxed_exposed_cut_copper", 5),
             ("brown_terracotta", 3), seed=203, vlek=5.0)
TANK2 = A.Mix(("polished_andesite", 40), ("smooth_stone", 25), ("tuff", 15), ("waxed_exposed_cut_copper", 12), ("brown_terracotta", 8), seed=204,
              vlek=4.0)
BAND = "polished_deepslate"
IJZER = A.Mix(("iron_block", 70), ("waxed_exposed_cut_copper", 30), seed=205)
DONKER = A.Mix(("polished_deepslate", 55), ("deepslate_bricks", 30), ("cobbled_deepslate", 15), seed=206)
LOODS = A.Mix(("andesite", 40), ("polished_andesite", 30), ("stone", 20), ("cobblestone", 10), seed=207)
ROEST = A.Mix(("waxed_exposed_cut_copper", 50), ("waxed_weathered_cut_copper", 15), ("brown_terracotta", 35), seed=208)
LEIDING = "light_gray_concrete"          # a piece of Vadsleiding: tint11 makes it the pipe tint (blossom when freed)
PLANK = A.Mix(("spruce_planks", 70), ("dark_oak_planks", 30), seed=209)

KANT = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}
TEGEN = {"north": "south", "south": "north", "east": "west", "west": "east"}
RECHTS = {"north": "east", "east": "south", "south": "west", "west": "north"}


def decor(W, x, y, z, soort, f="south", ring=2):
    W.zet(x, y, z, DECOR.format(f=f, r=ring, s=soort))


# ------------------------------------------------------------------ small things
def lamppaal(W, x, z, y=Y, h=4):
    """a cold floodlight post: andesite wall post, a sea lantern under a slab cap."""
    for k in range(h):
        W.zet(x, y + k, z, "andesite_wall")
    W.zet(x, y + h, z, "sea_lantern")
    W.zet(x, y + h + 1, z, plaat("polished_andesite"))


def kratten(W, x, z, n=3, seed=0, y=Y):
    r = np.random.default_rng(seed)
    for i in range(n):
        for j in range(2):
            h = 1 + int(r.random() < .4)
            for k in range(h):
                c = r.random()
                W.zet(x + i, y + k, z + j, "barrel[facing=up,open=false]" if c < .45 else ("spruce_planks" if c < .75 else
                                                                                           "stripped_spruce_log[axis=x]"))


def plantenbak(W, x0, z0, x1, z1, seed=0, y=Y):
    """a planter: a stone-brick rim, dirt and flowers (tint: grey buds until the ring is freed)."""
    bloem = ["poppy", "pink_tulip", "dandelion", "oxeye_daisy", "allium", "cornflower", "red_tulip", "azure_bluet"]
    r = np.random.default_rng(seed)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            rand = x in (x0, x1) or z in (z0, z1)
            if rand:
                W.zet(x, y, z, plaat("stone_brick"))
            else:
                W.zet(x, y - 1, z, "dirt")
                W.zet(x, y, z, "grass_block[snowy=false]")
                if r.random() < .8:
                    W.zet(x, y + 1, z, bloem[int(r.random() * len(bloem))])


def rails(W, x0, z0, x1, z1, y=Y):
    """a straight rail strip on the paving (scenery; walkable)."""
    if x0 == x1:
        for z in range(min(z0, z1), max(z0, z1) + 1):
            W.zet(x0, y, z, "rail[shape=north_south,waterlogged=false]")
    else:
        for x in range(min(x0, x1), max(x0, x1) + 1):
            W.zet(x, y, z0, "rail[shape=east_west,waterlogged=false]")


def bord(W, x, y, z, regels, muur=None, rot=None):
    W.bord(x, y, z, regels, hout="dark_oak", muur=muur, rot=rot)


def wiel(W, x, y, z, as_="x", r=1):
    """a valve wheel standing in a vertical plane (as_ = the axis it turns on): iron bars round an iron hub."""
    for a in range(-r - 1, r + 2):
        for b in range(-r - 1, r + 2):
            d = math.hypot(a, b)
            if abs(d - (r + .6)) < .6 or (a == 0 or b == 0) and d <= r + .6:
                xx, zz = (x, z + a) if as_ == "x" else (x + a, z)
                W.zet(xx, y + b, zz, "iron_bars" if (a, b) != (0, 0) else "iron_block")


LETTERS = {
    "W": ["10001", "10001", "10101", "10101", "01010"], "I": ["111", "010", "010", "010", "111"], "J": ["001", "001", "001", "101", "111"],
    "S": ["111", "100", "111", "001", "111"], "V": ["101", "101", "101", "101", "010"], "N": ["110", "101", "101", "101", "101"],
    "G": ["111", "100", "101", "101", "111"], "E": ["111", "100", "110", "100", "111"], "R": ["110", "101", "110", "101", "101"],
    "P": ["111", "101", "111", "100", "100"], "O": ["111", "101", "101", "101", "111"], "T": ["111", "010", "010", "010", "010"],
    "L": ["100", "100", "100", "100", "111"], "D": ["110", "101", "101", "101", "110"], "M": ["101", "111", "101", "101", "101"],
    "A": ["010", "101", "111", "101", "101"], "U": ["101", "101", "101", "101", "111"], "K": ["101", "110", "100", "110", "101"],
    "B": ["110", "101", "110", "101", "110"], "C": ["111", "100", "100", "100", "111"], "Z": ["111", "001", "010", "100", "111"],
    "F": ["111", "100", "110", "100", "100"], "H": ["101", "101", "111", "101", "101"],
}


def tekst_cellen(woord):
    """(u, v) cells of a word in the 3 x 5 font (u to the right, v down from the top), and its width."""
    cel, u = [], 0
    for ch in woord:
        if ch == " ":
            u += 3
            continue
        for v, rij in enumerate(LETTERS[ch]):
            for k, c in enumerate(rij):
                if c == "1":
                    cel.append((u + k, v))
        u += len(LETTERS[ch][0]) + 1
    return cel, u - 1


# ------------------------------------------------------------------ tanks, chimneys
def tank(W, cx, cz, r, h, mat=TANK, y=Y, dak="koepel", deur=None, gras=False, licht=True, klimop=False):
    """a round tank (centre cx, cz: block middles at +.5), shell 1 thick, dark bands every 5, a rim; dak: koepel / plat / open.
    deur = the direction of a walk-in door (3 wide, 4 high) or None; gras = grass floor inside (tint: grass grows in freed tanks)."""
    W.cil(cx, cz, r + .35, y - 1, y - 1, VOET)                          # plinth under the shell
    W.cil(cx, cz, r, y, y + h - 1, mat, hol=1.25)
    for k in range(4, h - 1, 5):
        W.cil(cx, cz, r + .35, y + k, y + k, BAND, hol=1.6)
    W.cil(cx, cz, r + .45, y + h - 1, y + h - 1, "polished_andesite", hol=1.7)
    if dak == "koepel":
        W.bol(cx, y + h - 1, cz, r, mat, ry=max(2.0, r * .45), ymin=y + h, hol=1.3)
        W.cil(cx, cz, 1.2, y + h + int(r * .45) - 1, y + h + int(r * .45), "iron_block")
    elif dak == "plat":
        W.cil(cx, cz, r - .5, y + h - 1, y + h - 1, mat)
    if gras or deur:
        W.cil(cx, cz, r - 1.2, y - 1, y - 1, "grass_block[snowy=false]" if gras else "polished_andesite")
    if deur:
        dx, dz = KANT[deur]
        rx, rz = KANT[RECHTS[deur]]
        for s in range(-1, 2):
            for t in range(0, int(r) + 2):
                px, pz = math.floor(cx + dx * t + rx * s), math.floor(cz + dz * t + rz * s)
                d = math.hypot(px + .5 - cx, pz + .5 - cz)
                if d > r - 1.6:
                    for k in range(4):
                        W.zet(px, y + k, pz, None)
                    W.zet(px, y + 4, pz, "polished_andesite")
                    W.zet(px, y - 1, pz, "polished_andesite")
    if licht and (deur or dak != "open"):
        W.zet(math.floor(cx), y + 2, math.floor(cz), LICHT if deur else None)
    if klimop:
        rng = np.random.default_rng(int(cx * 7 + cz))
        for q in range(int(r * 3)):
            a = rng.random() * 2 * math.pi
            px, pz = math.floor(cx + (r + .6) * math.cos(a)), math.floor(cz + (r + .6) * math.sin(a))
            for k in range(int(2 + rng.random() * h * .6)):
                if W.leeg(px, y + k, pz):
                    W.zet(px, y + k, pz, "oak_leaves[distance=1,persistent=true,waterlogged=false]")


def schoorsteen(W, cx, cz, r, h, y=Y):
    W.cil(cx, cz, r + 1.2, y - 1, y + 2, VOET)
    W.cil(cx, cz, r, y + 3, y + h - 1, STEEN, hol=1.3)
    W.cil(cx, cz, r + .6, y + h - 3, y + h - 1, DONKER, hol=1.8)
    W.cil(cx, cz, r - 1.25, y + h - 4, y + h - 4, "black_concrete_powder" if False else "blackstone")


# ------------------------------------------------------------------ halls
def hal(W, x0, z0, x1, z1, h, deur="south", deur_breed=3, ramen=True, dak="plat", mat=STEEN, y=Y, licht=True, deuren=None):
    """a rectangular hall (inclusive box of the walls), floor = the paving (polished andesite inside), door gaps on the given sides,
    window bands, pilasters every 4; dak plat (parapet) or zaag (sawtooth, factory)."""
    W.vul(x0, y - 1, z0, x1, y - 1, z1, "polished_andesite")
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            rand = x in (x0, x1) or z in (z0, z1)
            if not rand:
                W.vul(x, y, z, x, y + h, z, None)
                continue
            hoek = (x in (x0, x1)) and (z in (z0, z1))
            pil = hoek or ((x - x0) % 4 == 0 and z in (z0, z1)) or ((z - z0) % 4 == 0 and x in (x0, x1))
            W.vul(x, y, z, x, y + h - 1, z, "polished_andesite" if pil else mat)
            if ramen and not pil:
                for k in (2, 3):
                    if k < h - 1:
                        W.zet(x, y + k, z, "gray_stained_glass_pane")
            W.zet(x, y + h, z, plaat("stone_brick") if not pil else "stone_bricks")
    if dak == "plat":
        W.vul(x0 + 1, y + h - 1, z0 + 1, x1 - 1, y + h - 1, z1 - 1, "polished_andesite")
    elif dak == "zaag":
        L = x1 - x0
        for x in range(x0 + 1, x1):
            for z in range(z0 + 1, z1):
                q = (z - z0 - 1) % 5
                yy = y + h - 1 + min(q, 3)
                W.zet(x, yy, z, "polished_andesite" if q < 4 else "gray_stained_glass")
                if q == 4:
                    for k in range(1, 4):
                        W.zet(x, y + h - 1 + k, z, "gray_stained_glass" if k < 3 else plaat("polished_andesite"))
        for x in (x0, x1):
            for z in range(z0, z1 + 1):
                q = (z - z0 - 1) % 5
                for k in range(0, min(q, 3) + 1):
                    W.zet(x, y + h - 1 + k, z, "stone_bricks")
    for d in (deuren or [deur]):
        dx, dz = KANT[d]
        mx, mz = (x0 + x1) // 2, (z0 + z1) // 2
        px = x1 if d == "east" else x0 if d == "west" else mx
        pz = z1 if d == "south" else z0 if d == "north" else mz
        rx, rz = KANT[RECHTS[d]]
        for s in range(-(deur_breed // 2), deur_breed - deur_breed // 2):
            W.vul(px + rx * s, y, pz + rz * s, px + rx * s, y + 2, pz + rz * s, None)
            W.zet(px + rx * s, y - 1, pz + rz * s, "polished_andesite")
        W.zet(px + rx * (-(deur_breed // 2) - 1) + dx, y + 2, pz + rz * (-(deur_breed // 2) - 1) + dz, "lantern[hanging=false,waterlogged=false]")
    if licht:
        for x in range(x0 + 2, x1 - 1, 6):
            for z in range(z0 + 2, z1 - 1, 6):
                W.zet(x, y + min(h - 2, 3), z, LICHT)


def loods(W, x0, z0, x1, z1, h=5, open_="south", y=Y):
    """an open shed: posts, back and side walls of andesite, a sloped slab roof, one open side."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            rand = x in (x0, x1) or z in (z0, z1)
            post = (x in (x0, x1) and z in (z0, z1)) or ((x - x0) % 4 == 0 and z in (z0, z1)) or ((z - z0) % 4 == 0 and x in (x0, x1))
            voor = (open_ == "south" and z == z1) or (open_ == "north" and z == z0) or (open_ == "east" and x == x1) or (open_ == "west" and x == x0)
            if rand and (post or not voor):
                W.vul(x, y, z, x, y + h - 1, z, "stripped_spruce_log[axis=y]" if post else LOODS)
                if not post and not voor and (x + z) % 3 == 0:
                    W.zet(x, y + 2, z, "iron_bars")
            dakh = y + h + (0 if open_ in ("south", "north") and ((z - z0) < (z1 - z0) / 2) == (open_ == "north") else 0)
            W.zet(x, dakh, z, plaat("polished_andesite", "bottom" if (x + z) % 2 else "top") if False else plaat("smooth_stone"))
    W.zet((x0 + x1) // 2, y + h - 1, (z0 + z1) // 2, "lantern[hanging=true,waterlogged=false]")


def kraan(W, x, z, hoek_x=True, h=16, arm=11, y=Y, seed=0):
    """a dock crane: a lattice tower of iron bars on andesite legs, a cabin, a jib with a chain and hook."""
    for (a, b) in ((0, 0), (2, 0), (0, 2), (2, 2)):
        W.vul(x + a, y, z + b, x + a, y + h - 1, z + b, "andesite_wall" if (a + b) % 4 == 0 else "iron_bars")
    for k in range(0, h, 4):
        W.vul(x, y + k, z, x + 2, y + k, z + 2, "iron_bars")
        W.zet(x + 1, y + k, z + 1, None)
    W.vul(x - 1, y + h, z - 1, x + 3, y + h + 2, z + 3, "polished_andesite")
    W.vul(x, y + h + 1, z, x + 2, y + h + 1, z + 2, "gray_stained_glass")
    for q in range(-3, arm + 1):
        xx, zz = (x + 1 + q, z + 1) if hoek_x else (x + 1, z + 1 + q)
        W.zet(xx, y + h + 3, zz, "iron_block" if q in (-3, arm) else "polished_andesite_slab[type=bottom,waterlogged=false]")
        if q == -3:
            W.vul(xx, y + h + 1, zz, xx, y + h + 2, zz, "iron_block")
    tx_, tz_ = (x + 1 + arm, z + 1) if hoek_x else (x + 1, z + 1 + arm)
    for k in range(1, 6):
        W.zet(tx_, y + h + 3 - k, tz_, "iron_chain[axis=y,waterlogged=false]")
    W.zet(tx_, y + h - 3, tz_, "lightning_rod[facing=down,powered=false,waterlogged=false]")


def pijp_stuk(W, x0, z0, lengte, r=2.0, as_="x", y=Y, open_=True):
    """a loose piece of Vadsleiding lying on the paving, flat open ends: a cylinder r ~2 (shell 1), its bottom a slab you walk in on."""
    yc = y + r - .4
    for q in range(lengte):
        for s in range(-3, 4):
            for yy in range(y, y + 5):
                d = math.hypot(s, yy + .5 - yc)
                if d > r + .05:
                    continue
                xx, zz = (x0 + q, z0 + s) if as_ == "x" else (x0 + s, z0 + q)
                if yy == y and abs(s) <= 1:
                    W.zet(xx, yy, zz, "smooth_stone_slab[type=bottom,waterlogged=false]")
                elif d > r - 1.05 or not open_:
                    W.zet(xx, yy, zz, LEIDING)
                else:
                    W.zet(xx, yy, zz, None)
