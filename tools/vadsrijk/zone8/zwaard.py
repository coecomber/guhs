"""Zone 8: Het Zwaard in de Steen: a bread knife in a 300 year old loaf, the teapot that soaks it, the bake oven, the queue.
Interface: see veld.py. Render: klein_zwaard_in_de_steen.png; story: VERHAAL 5.1."""
import math

import numpy as np

import veld as V
from veld import F, B, Mix, trap, plaat, stam, lantaarn, PI, TON

PLEK = (5060, 75, -650)
KORST = Mix(("terracotta", 4), ("brown_terracotta", 3), ("orange_terracotta", 2), seed=4, vlek=3)
KRUIM = Mix(("smooth_sandstone", 3), ("white_terracotta", 2), seed=2)


def grond(G):
    x, y, z = PLEK
    if not ((np.abs(G.X - x) < 90) & (np.abs(G.Z - z) < 90)).any():
        return
    G.vlak(x, z, 24, y, 44, ruis=1.0)
    # the queue comes in from the north (the tunnel road)
    G.pad([(x + 10, z - 30, 0), (x + 9, z - 22, 0), (x + 13, z - 12, 0)], 3, 0, alleen_mat=True)
    G.mat[np.hypot(G.X - x - .5, G.Z - z - .5) < 16.2] = 9


def bouw(W, x=PLEK[0], y=PLEK[1], z=PLEK[2], log=None):
    W.omw(x, z, y - 4, [17, 16.6, 16], F.ROTS_NAT)
    W.omw(x, z, y - 1, [15.8], Mix(("mossy_cobblestone", 3), ("grass_block[snowy=false]", 4), ("stone_bricks", 2), seed=2))
    # the loaf with three scored cuts (crumb shows)
    W.bol(x, y + 2, z, 10.5, KORST, ry=6.5, rz=6.2, ymin=y - 1)
    for k in (-5, 0, 5):
        W.buis([(x + k - 2, y + 7.4 - abs(k) * .16, z - 4.2), (x + k + 2, y + 7.4 - abs(k) * .16, z + 4.2)], 1.15, KRUIM)
    for k in range(40):                                  # sesame
        a, b = float(V.hash3(k, 1, 0, 4)) * 2 * PI, float(V.hash3(k, 2, 0, 4))
        px, pz = x + 8.5 * b * math.cos(a), z + 4.6 * b * math.sin(a)
        t = W.top(px, pz)
        if y + 3 < t < y + 10:
            W.zet(px, t + 1, pz, "birch_button[face=floor,facing=north,powered=false]")
    # the bread knife: 3 wide, serrated on one side
    W.vorm(x - 3, y + 6, z - 1, x + 3, y + 21, z + 1, lambda X, Y, Z: (np.abs(Z - z - .5) < .6) & (X > x - 1.2) & (X < x + 1.6 + .5 * (np.floor(Y) % 2)), Mix(("iron_block", 4), ("smooth_quartz", 1), seed=1))
    W.vul(x - 3, y + 22, z - 1, x + 3, y + 22, z + 1, "gold_block")
    W.vul(x - 1, y + 23, z - 1, x + 1, y + 28, z + 1, stam("stripped_dark_oak_log"))
    W.vul(x - 1, y + 29, z - 1, x + 1, y + 29, z + 1, "gold_block")
    for yy in (24, 27):
        for c in (z - 2, z + 2):
            W.zet(x, y + yy, c - (1 if c > z else -1), "gold_block")
    # stairs (half steps) up the south side of the loaf to a little deck at the blade
    W.vul(x - 2, y + 8, z + 1, x + 3, y + 12, z + 4, None)
    W.vul(x - 2, y + 7, z + 1, x + 3, y + 7, z + 3, KRUIM)
    for k in range(8):                                   # step k: walk height y + k + 1 at z + 11 - k
        zz = z + 11 - k
        W.vul(x + 4, y - 1, zz, x + 6, y + k - 1, zz, KORST)
        W.vul(x + 4, y + k, zz, x + 6, y + k, zz, trap("smooth_sandstone", "north"))
        W.vul(x + 4, y + k + 1, zz, x + 6, y + k + 5, zz, None)
        for q in (x + 3, x + 7):
            W.vul(q, y - 1, zz, q, y + k, zz, KORST)
            W.zet(q, y + k + 1, zz, "brick_wall")
    W.vul(x + 3, y + 8, z + 1, x + 6, y + 12, z + 3, None)
    W.vul(x + 3, y + 7, z + 1, x + 6, y + 7, z + 3, KRUIM)
    W.vul(x + 7, y + 7, z + 1, x + 7, y + 7, z + 3, KORST)
    W.vul(x + 7, y + 8, z + 1, x + 7, y + 8, z + 3, "brick_wall")
    W.vul(x - 2, y + 8, z + 4, x + 3, y + 8, z + 4, "brick_wall")
    W.vul(x - 2, y + 7, z + 4, x + 3, y + 7, z + 4, KORST)
    for a in range(x - 2, x + 8):                         # deck carried by the loaf (no floating edge)
        for c in range(z + 1, z + 5):
            q = y + 6
            while q >= y and W.leeg(a, q, c):
                W.zet(a, q, c, KORST)
                q -= 1
    # ropes from the guard down to the deck, for the pullers
    for a in (x - 2, x + 3):
        W.vul(a, y + 9, z + 2, a, y + 21, z + 2, "guhs:vadstouw[axis=y]")
        W.zet(a, y + 22, z + 2, "gold_block")
    W.bord(x + 8, y, z + 12, ["Trekken met", "twee handen,", "niet met je", "tanden."], rot=0)
    W.bord(x + 1, y + 8, z + 3, ["Wie mij trekt,", "is de ware...", "(de rest zit", "in het brood)"], rot=8)
    # teapot on legs that pours on the loaf, and the puddle of tea
    tx, tz = x - 12, z + 4
    W.bol(tx, y + 8.5, tz, 4.2, Mix(("white_concrete", 2), ("light_blue_concrete", 1), seed=2, vlek=3), ry=3.6)
    W.omw(tx, tz, y + 11, [2.4, 1.6, .9], "light_blue_concrete")
    W.zet(tx - 1, y + 14, tz - 1, "gold_block")
    W.buis([(tx + 3, y + 8, tz - .6), (tx + 6, y + 9, tz - 1.6), (tx + 7.5, y + 11, tz - 2)], [1.1, .9, .7], "white_concrete")
    W.buis([(tx - 3, y + 10, tz), (tx - 6.4, y + 9.6, tz), (tx - 6, y + 6.6, tz), (tx - 3.4, y + 6.4, tz)], .7, "light_blue_concrete")
    W.buis([(tx + 7.6, y + 10.6, tz - 2), (tx + 8.8, y + 8, tz - 2.4), (tx + 9, y + 5.4, tz - 2.6)], .75, Mix(("orange_stained_glass", 1), ("brown_stained_glass", 1), seed=1))
    for (a, b) in ((-3, 2), (3, 2), (-3, -3), (3, -3)):
        W.balk((tx + a + .5, y, tz + b + .5), (tx + a * .5 + .5, y + 6.4, tz + b * .5 + .5), .6, (110, 78, 48))
    W.vul(tx - 1, y, tz - 1, tx, y, tz, "campfire[lit=true,signal_fire=false,facing=north,waterlogged=false]")
    W.omw(x - 3, z + 8, y - 1, [4.4], Mix(("orange_terracotta", 2), ("brown_terracotta", 1), seed=2))
    # the bake oven of the Broodwacht with a bench and a kettle stand
    ox, oz = x - 14, z - 9
    W.vul(ox - 2, y - 1, oz - 2, ox + 2, y - 1, oz + 2, "bricks")
    W.vul(ox - 2, y, oz - 2, ox + 2, y + 2, oz + 2, "bricks")
    W.vul(ox - 1, y + 3, oz - 1, ox + 1, y + 3, oz + 1, "bricks")
    W.vul(ox, y, oz + 2, ox, y + 1, oz + 2, None)
    W.vul(ox, y, oz + 1, ox, y, oz + 1, "campfire[lit=true,signal_fire=false,facing=south,waterlogged=false]")
    W.vul(ox, y + 1, oz - 1, ox, y + 1, oz + 1, None)
    W.vul(ox, y + 4, oz - 1, ox, y + 6, oz - 1, "brick_wall")
    for (a, c, f) in ((-2, 2, "east"), (2, 2, "west")):
        W.zet(ox + a, y + 2, oz + c, trap("brick", "north"))
    W.zet(ox + 3, y, oz + 1, "smoker[facing=south,lit=false]")
    W.zet(ox + 3, y, oz, TON)
    W.zet(ox - 3, y, oz + 1, "hay_block[axis=x]")
    W.zet(ox + 4, y, oz + 3, "crafting_table")
    W.zet(ox + 4, y + 1, oz + 3, "cake[bites=2]")
    # the queue: posts with ropes in a zigzag on the east side, a bench for who waits longest
    for k, (qx, qz) in enumerate(((12, -4), (12, -1), (12, 2), (12, 5), (15, -6), (15, -3), (15, 0), (15, 3))):
        W.vul(x + qx, y, z + qz, x + qx, y, z + qz, "spruce_fence")
        W.zet(x + qx, y + 1, z + qz, lantaarn()) if k in (0, 4) else W.zet(x + qx, y + 1, z + qz, plaat("spruce"))
    for c in (-5, -4, -3, -2, -1, 0, 1, 2, 3, 4, 5):
        W.zet(x + 12, y, z + c, "spruce_fence")
        W.zet(x + 15, y, z + c - 2, "spruce_fence")
    W.vul(x + 17, y, z - 2, x + 17, y, z + 2, trap("spruce", "east"))
    W.bord(x + 12, y + 1, z - 5, ["DE RIJ", "wachttijd:", "300 jaar", "(loopt lekker door)"], rot=8)
    W.zet(x + 12, y, z - 5, "spruce_planks")
    # stone circle on the north side
    for k in range(9):
        a = k / 9 * 2 * PI + 2.6
        if math.sin(a) > .3 or (math.cos(a) > .55 and math.sin(a) > -.95):
            continue
        W.omw(x + 14 * math.cos(a), z + 14 * math.sin(a), y - 1, [1.5, 1.4, 1.5, 1.4, 1.2, 1.0][:4 + k % 3], Mix(("mossy_cobblestone", 2), ("andesite", 2), ("mossy_stone_bricks", 2), seed=k))
    for k in range(5):
        W.zet(x - 8 + k * 4, y - 1, z + 15, "stone_bricks")
        W.zet(x - 8 + k * 4, y, z + 15, lantaarn())
    V.zet_ankers(W, ankers(x, y, z))


def ankers(x=PLEK[0], y=PLEK[1], z=PLEK[2]):
    R = {"z8_zwaard": (0, 0, 13), "z8_zwaard_trek": (0, 8, 2), "z8_korstje": (9, 0, 9), "z8_brood_proef": (-1, 0, 8), "z8_thee_schenk": (-5, 0, 11),
         "z8_juich": (14, 0, 2), "z8_rij_1": (14, 0, 4), "z8_rij_2": (14, 0, 0), "z8_rij_3": (14, 0, -2), "z8_rij_4": (14, 0, -4), "z8_rij_5": (11, 0, -9),
         "z8_rij_6": (10, 0, -14), "z8_oven": (-14, 0, -5), "z8_theebloem_1": (-19, 0, 2), "z8_theebloem_2": (4, 0, -18), "z8_theebloem_3": (18, 0, 11),
         "z8_zwaard_neer": (-2, 0, 18)}
    A = {k: (x + a, y + b, z + c) for k, (a, b, c) in R.items()}
    A["anker_z8_zwaard_heft"] = (x, y + 23, z)
    return A
