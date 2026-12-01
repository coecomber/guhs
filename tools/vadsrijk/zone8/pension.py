"""Zone 8: Drakenpension "Bij Tante Schubje": barn with eight rooms (room five is no longer there), reception, hay loft, bath tub, straw nests,
yard with a fence. Interface: see veld.py. Render: klein_drakenpension.png; SPELEN 8.
The barn stands 12 north of the middle, the yard opens to the south (gate z + 38, where the road of the world slice arrives)."""
import math

import numpy as np

import veld as V
from veld import F, B, Mix, hash3, trap, plaat, stam, lantaarn, PI, TON, HEK, tafel, vlag

PLEK = (5330, 74, -800)
RD = Mix(("mangrove_planks", 5), ("stripped_mangrove_log[axis=y]", 1), seed=2)
HOOI = Mix(("hay_block[axis=y]", 3), ("hay_block[axis=x]", 1), seed=3)
GAST = {1: "Kooltje", 2: "Oma Rook", 3: "Gloei (uit)", 4: "Grote Kees", 5: "er was eens", 6: "Knoflook", 7: "Blaasbalg", 8: "Graaf Geeuw"}


def grond(G):
    x, y, z = PLEK
    if not ((np.abs(G.X - x) < 100) & (np.abs(G.Z - z - 12) < 100)).any():
        return
    d = np.hypot(G.X - x, (G.Z - z - 12) * 1.12)
    G.h = np.where(d < 90, G.h + (y - G.h) * (1 - V.glad(46, 90, d)), G.h)
    G.vrij |= d < 46
    G.pad([(x, z + 5, y), (x, z + 44, y)], 3.4, 3)
    G.pad([(x, z + 14, y), (x + 12, z + 16, y)], 2.4, 2)


def _drakenkop(W, x, y, z):
    """The sign: a lime dragon head with wings on the roof."""
    for q in (-1, 1):
        W.buis([(x + q * 2, y + 17, z + 5), (x + q * 9, y + 22, z + 5), (x + q * 13, y + 18, z + 5)], [1.2, 1.0, .5], "lime_concrete")
        for k in range(4):
            px = x + q * (3 + k * 2.3)
            W.vul(px, y + 13 + k, z + 5, px, y + 18 + k, z + 5, "lime_stained_glass", keep=True)
    W.bol(x, y + 17, z + 5.5, 3.2, "lime_concrete", rz=1.4)
    for q in (-1, 1):
        W.bol(x + q * 1.4, y + 18, z + 7, .8, "black_concrete")
        W.zet(x + q * 2, y + 20, z + 5, "yellow_concrete")


def _nummer(W, x, y, z, n, facing="south"):
    W.bord(x, y, z, ["", "Kamer %d" % n, GAST[n]], muur=facing)


def bouw(W, x=PLEK[0], y=PLEK[1], z=PLEK[2], log=None):
    W.vul(x - 16, y - 4, z - 12, x + 16, y - 1, z + 4, "cobblestone")
    W.vul(x - 16, y, z - 12, x + 16, y + 10, z + 4, RD)
    W.vul(x - 15, y, z - 11, x + 15, y + 10, z + 3, None)
    W.vul(x - 15, y - 1, z - 11, x + 15, y - 1, z + 3, Mix(("cobblestone", 3), ("packed_mud", 2), ("stone_bricks", 1), seed=4))
    for a in range(x - 16, x + 17, 8):
        W.vul(a, y, z + 4, a, y + 10, z + 4, "white_concrete")
        W.vul(a, y, z - 12, a, y + 10, z - 12, "white_concrete")
    W.vul(x - 16, y + 10, z + 4, x + 16, y + 10, z + 4, "white_concrete")
    F.zadel(W, x - 16, z - 12, x + 16, z + 4, y + 11, dict(dak="dark_oak", dakvol="dark_oak_planks", muur=RD, raam="white_stained_glass"), "x", over=2)
    for (a, b_) in ((-14, -9), (-5, 5), (9, 14)):
        W.vul(x + a, y, z + 4, x + b_, y + 7, z + 4, None)
        W.vul(x + a, y + 8, z + 4, x + b_, y + 8, z + 4, "white_concrete")
        W.vul(x + a, y - 1, z + 4, x + b_, y - 1, z + 4, "cobblestone")
    for a in (-12, -4, 4, 12):                                # windows in the back wall, high
        W.vul(x + a, y + 7, z - 12, x + a + 1, y + 8, z - 12, "white_stained_glass")
    for a in (x - 16, x + 16):
        W.vul(a, y + 4, z - 6, a, y + 6, z - 3, "white_stained_glass")
    for a in (-8, 0, 8):                                      # trusses with lamps
        W.vul(x + a, y + 10, z - 11, x + a, y + 10, z + 3, stam("stripped_dark_oak_log", "z"))
        W.vul(x + a, y + 8, z - 1, x + a, y + 9, z - 1, "iron_chain[axis=y,waterlogged=false]")
        W.zet(x + a, y + 7, z - 1, "lantern[hanging=true,waterlogged=false]")
    _drakenkop(W, x, y, z)
    # ---- rooms 1-5 along the back wall: boxes of 5 wide and 5 deep with a low wall and an open front
    for k in range(5):
        a0 = x - 15 + k * 6
        if k:
            W.vul(a0, y, z - 11, a0, y + 2, z - 7, "spruce_planks")
        if k < 4:
            W.vul(a0 + (1 if k else 0), y - 1, z - 11, a0 + 5, y - 1, z - 7, HOOI)
        W.vul(a0 + 1, y, z - 6, a0 + 2, y, z - 6, HEK)
        W.vul(a0 + 5, y, z - 6, a0 + 5, y, z - 6, HEK)
        W.vul(a0, y, z - 6, a0, y + 3, z - 6, stam("stripped_dark_oak_log"))
        _nummer(W, a0, y + 2, z - 5, k + 1)
    W.vul(x + 15, y, z - 6, x + 15, y, z - 6, HEK)
    a0 = x + 9                                               # room five: burnt out
    W.vul(a0 + 1, y - 1, z - 11, a0 + 6, y - 1, z - 7, Mix(("coal_block", 2), ("blackstone", 3), ("gray_concrete_powder", 2), seed=3))
    W.vul(a0 + 1, y, z - 12, a0 + 5, y + 4, z - 12, Mix(("coal_block", 2), ("blackstone", 2), ("mangrove_planks", 1), seed=5))
    W.vul(a0 + 2, y + 2, z - 12, a0 + 4, y + 3, z - 12, None)
    W.zet(a0 + 3, y, z - 10, "campfire[lit=false,signal_fire=false,facing=north,waterlogged=false]")
    W.zet(a0 + 5, y, z - 11, "black_carpet")
    for (k, dx, dz, b) in ((0, 1, 0, "hay_block[axis=x]"), (0, 4, 0, "torch"), (0, 2, 0, "orange_wool"), (1, 2, 0, "hay_block[axis=x]"), (1, 3, 0, "bookshelf"), (1, 4, 0, "pink_wool"),
                           (2, 2, 0, "green_wool"), (2, 3, 0, "white_wool"), (2, 5, 0, "hay_block[axis=z]"), (3, 2, 0, "hay_block[axis=x]"), (3, 3, 0, TON), (3, 4, 0, "yellow_wool")):
        W.zet(x - 15 + k * 6 + dx, y, z - 11 + dz, b)
    W.zet(x - 1, y + 1, z - 11, "white_carpet")
    W.bord(x + 1, y, z - 11, ["Ik ga schaapjes", "tellen.", "Tot straks.", "Gloei"], rot=0)
    # ---- rooms 6 and 7: the two corner stalls behind the side doors
    for (x0, x1, n) in ((-15, -8, 6), (8, 15, 7)):
        W.vul(x + x0, y - 1, z - 3, x + x1, y - 1, z + 3, HOOI)
        c = x + (x1 if n == 6 else x0)
        W.vul(c, y, z - 3, c, y + 1, z + 3, "spruce_planks")
        W.vul(c, y, z - 1, c, y + 1, z + 1, None)
        _nummer(W, x + (-15 if n == 6 else 15), y + 2, z + 3, n, "north")
        e = x + (x0 if n == 6 else x1)
        W.zet(e, y, z + 2, "hay_block[axis=x]")
        W.zet(e, y, z + 1, "lime_wool" if n == 6 else "light_blue_wool")
        W.zet(e, y, z - 2, "water_cauldron[level=3]")
    # ---- reception in the middle: desk with the guest book, the cupboard with the Egg, the hearth for the kettle
    W.vul(x - 3, y, z - 2, x + 3, y, z - 2, "spruce_planks")
    W.zet(x - 3, y, z - 3, "spruce_planks")
    W.zet(x, y + 1, z - 2, "flower_pot")
    W.zet(x - 2, y + 1, z - 2, "lectern[facing=south,has_book=false,powered=false]")
    W.zet(x + 2, y + 1, z - 2, "bell[attachment=floor,facing=south,powered=false]")
    W.vul(x - 7, y, z - 2, x - 5, y + 2, z - 2, "spruce_planks")
    W.zet(x - 6, y, z - 2, "chiseled_bookshelf[facing=south,slot_0_occupied=false,slot_1_occupied=true,slot_2_occupied=false,slot_3_occupied=true,slot_4_occupied=false,slot_5_occupied=false]")
    W.zet(x - 6, y + 1, z - 2, None)
    W.zet(x - 6, y + 1, z - 2, "hay_block[axis=y]")
    W.zet(x - 6, y + 2, z - 2, None)
    W.vul(x - 7, y + 3, z - 2, x - 5, y + 3, z - 2, plaat("spruce"))
    W.zet(x + 6, y, z - 3, "campfire[lit=true,signal_fire=false,facing=north,waterlogged=false]")
    W.zet(x + 5, y, z - 3, "water_cauldron[level=3]")
    W.zet(x + 4, y, z - 3, TON)
    W.bord(x, y, z - 1, ["Bij Tante", "SCHUBJE", "zindelijk", "(de meeste)"], muur="south")
    # ---- hay loft (room 8) over the back rooms on the west half, real stairs in half steps
    v = y + 6
    W.vul(x - 15, v - 1, z - 11, x + 1, v - 1, z - 6, "spruce_planks")
    W.vul(x - 15, v, z - 6, x + 1, v, z - 6, HEK)
    W.vul(x + 1, v, z - 11, x + 1, v, z - 6, HEK)
    for k in range(6):                                        # stairs to the west: from x - 3 to x - 8
        px = x - 3 - k
        if k:
            W.vul(px, y, z - 4, px, y + k - 1, z - 3, "spruce_planks")
        W.vul(px, y + k + 1, z - 4, px, y + k + 5, z - 3, None)
        W.vul(px, y + k, z - 4, px, y + k, z - 3, trap("spruce", "west"))
    W.vul(x - 11, v - 1, z - 5, x - 9, v - 1, z - 2, "spruce_planks")
    W.vul(x - 11, v, z - 5, x - 9, v + 3, z - 3, None)
    W.vul(x - 11, v, z - 2, x - 9, v, z - 2, HEK)
    W.vul(x - 12, v - 1, z - 5, x - 12, v - 1, z - 2, "spruce_planks")
    W.vul(x - 12, v, z - 5, x - 12, v, z - 2, HEK)
    W.vul(x - 12, y, z - 4, x - 12, v - 2, z - 4, stam("stripped_dark_oak_log"))
    W.vul(x - 11, v, z - 6, x - 9, v, z - 6, None)
    for (a, c, b) in ((-14, -10, "hay_block[axis=x]"), (-13, -10, "hay_block[axis=x]"), (-14, -9, "hay_block[axis=z]"), (-6, -11, "hay_block[axis=x]"), (-5, -11, "hay_block[axis=y]"),
                      (-2, -11, TON), (-1, -11, "hay_block[axis=z]"), (0, -10, "hay_block[axis=x]")):
        W.zet(x + a, v, z + c, b)
    W.zet(x - 14, v + 1, z - 10, "red_carpet")
    W.zet(x - 13, v + 1, z - 10, "white_carpet")
    W.zet(x - 8, v, z - 11, "spruce_planks")
    W.zet(x - 8, v + 1, z - 11, lantaarn())
    W.bord(x - 11, v + 1, z - 11, ["", "Kamer 8", "Graaf Geeuw", "vliegt morgen"], muur="south")
    # ---- yard: fence with a gate, nests, bath tub, stall, barrels
    for k in range(-30, 31):
        if abs(k) > 3:
            W.zet(x + k, y, z + 38, HEK)
    for k in range(5, 39):
        for a in (x - 30, x + 30):
            W.zet(a, y, z + k, HEK)
    for k in list(range(-30, -16)) + list(range(17, 31)):
        W.zet(x + k, y, z + 5, HEK)
    for a in (-4, 4):
        W.vul(x + a, y, z + 38, x + a, y + 3, z + 38, stam("stripped_dark_oak_log"))
    W.vul(x - 4, y + 4, z + 38, x + 4, y + 4, z + 38, stam("stripped_dark_oak_log", "x"))
    for a in (-4, 4):
        W.zet(x + a, y + 5, z + 38, lantaarn())
    W.vul(x - 2, y + 5, z + 38, x + 2, y + 5, z + 38, "lime_wool")
    W.bord(x, y + 4, z + 39, ["", "DRAKENPENSION", "vegen s.v.p.", ""], muur="south")
    for (cx, cz, r) in ((x - 16, z + 18, 6.5), (x - 4, z + 27, 5.0), (x + 16, z + 30, 4.6)):
        W.omw(cx, cz, y - 1, [r], HOOI)
        W.omw(cx, cz, y, [r + .4], Mix(("hay_block[axis=x]", 2), ("hay_block[axis=z]", 2), seed=2), hol=1.4)
        W.vul(cx - 1, y, cz + r - 2, cx + 1, y, cz + r + 1, None)
    # bath tub: water one deep inside, steps in half steps up the west side
    bx, bz = x + 18, z + 16
    W.omw(bx, bz, y - 1, [5.4], "smooth_quartz")
    W.omw(bx, bz, y, [5.4, 6.0, 6.2, 6.4], "smooth_quartz", hol=1.6)
    W.omw(bx, bz, y, [5.2, 5.2], "smooth_quartz")
    W.omw(bx, bz, y + 2, [4.8], "water[level=0]")
    for k in range(6):
        hh = y + .5 * (k + 1)
        px = bx - 12 + k
        if hh >= y + 1:
            W.vul(px, y, bz - 1, px, math.floor(hh) - 1, bz + 1, "smooth_quartz")
        if hh % 1:
            W.vul(px, math.floor(hh), bz - 1, px, math.floor(hh), bz + 1, plaat("smooth_quartz"))
    W.vul(bx - 7, y + 3, bz - 1, bx - 4, y + 5, bz + 1, None)
    W.vul(bx - 6, y, bz - 1, bx - 5, y + 2, bz + 1, "smooth_quartz")
    W.vul(bx - 4, y + 2, bz - 1, bx - 4, y + 2, bz + 1, "smooth_quartz_slab[type=bottom,waterlogged=true]")
    for k in range(26):
        a = float(hash3(k, 1, 4, 3)) * 2 * PI
        if abs(a - PI) < .5:
            continue
        W.bol(bx + 5 * math.cos(a), y + 3.4 + 1.4 * float(hash3(k, 2, 4, 3)), bz + 5 * math.sin(a), .6 + .6 * float(hash3(k, 3, 4, 3)), "white_stained_glass" if k % 3 else "white_wool", keep=True)
    for k in range(4):
        W.zet(x - 13 + k * 2, y, z + 7, TON if k % 2 else "water_cauldron[level=3]")
    F.kraam(W, x - 28, y, z + 9, ("lime", "white"), "south", waar=0)
    W.zet(x - 27, y, z + 10, None)
    # marshmallow corner, the four sniffing spots of the walk
    W.zet(x + 9, y, z + 25, "campfire[lit=true,signal_fire=false,facing=north,waterlogged=false]")
    for (a, c, as_) in ((7, 25, "z"), (11, 25, "z"), (9, 27, "x")):
        W.zet(x + a, y, z + c, stam("stripped_spruce_log", as_))
    for (a, c, b) in ((-24, 33, BLADBOL), (-2, 35, "mossy_cobblestone"), (24, 35, "hay_block[axis=y]"), (26, 8, BLADBOL)):
        W.zet(x + a, y, z + c, b)
    V.zet_ankers(W, ankers(x, y, z))


BLADBOL = "flowering_azalea_leaves[distance=1,persistent=true,waterlogged=false]"


def ankers(x=PLEK[0], y=PLEK[1], z=PLEK[2]):
    R = {"z8_pension": (0, 0, 8), "z8_schubje": (0, 0, -3), "z8_gastenboek": (-2, 0, 0), "z8_ei": (-6, 0, 0), "z8_thee_ketel": (5, 0, -1), "z8_pension_poort": (0, 0, 41),
         "z8_kamer_1": (-11, 0, -8), "z8_kamer_2": (-5, 0, -8), "z8_kamer_3": (1, 0, -8), "z8_kamer_4": (7, 0, -8), "z8_kamer_5": (13, 0, -8), "z8_kamer_6": (-11, 0, 0),
         "z8_kamer_7": (11, 0, 0), "z8_kamer_8": (-11, 6, -9), "z8_badkuip_draak": (11, 0, 12), "z8_nest_1": (-16, 0, 18), "z8_nest_2": (-4, 0, 27), "z8_nest_3": (16, 0, 30),
         "z8_marshmallow": (9, 0, 23), "z8_snuffel_1": (-23, 0, 33), "z8_snuffel_2": (-2, 0, 34), "z8_snuffel_3": (23, 0, 35), "z8_snuffel_4": (25, 0, 8),
         "z8_gloei": (2, 0, -9), "z8_pension_erf": (2, 0, 18)}
    A = {k: (x + a, y + b, z + c) for k, (a, b, c) in R.items()}
    A["anker_z8_ei"] = (x - 6, y + 2, z - 2)
    return A


_CAM = [((-34, 27, 70), (0, 6, 10), 54), ((0, 1.6, 12), (0, 4, 0), 80), ((-3, 1.6, 2), (-8, 3, -8), 95), ((6, 1.6, 1), (-8, 3, -8), 95), ((-12, 7.6, -8), (6, 4, -5), 95), ((10, 2, 20), (18, 2, 16), 75)]
