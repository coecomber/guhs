"""Zone 8: De Driesprong: inn De Dubbele Kin, post, shield studio, market, bank, smithy, stable, master crafters, Babbel's window, a square
with a well and a campfire along the south road (x 5180). All houses are furnished; upper floors have real stairs. Interface: see veld.py."""
import math

import numpy as np

import veld as V
from veld import F, B, Mix, trap, plaat, stam, luik, lantaarn, PI, TON, HEK, vlag, tafel

PLEK = (5190, 68, -248)
DORP = F.STIJL["dorp"]


def grond(G):
    x, y, z = PLEK
    if not ((np.abs(G.X - x) < 100) & (np.abs(G.Z - z) < 100)).any():
        return
    weg = (np.abs(G.X - 5180.5) < 3.6) & (G.mat == 3)
    G.vlak(x - 2, z, 46, y, 24, ruis=0)
    d = np.hypot(G.X - x - .5, G.Z - z - .5)
    G.mat[(d < 17) & ~weg] = 5
    for pts in ([(x - 9, z - 2, y), (x - 24, z - 1, y)], [(x - 9, z - 18, y), (x - 20, z - 20, y)], [(x - 9, z + 14, y), (x - 20, z + 16, y)],
                [(x - 9, z + 28, y), (x - 20, z + 30, y)], [(x + 3, z - 14, y), (x + 3, z - 22, y)], [(x + 14, z - 12, y), (x + 19, z - 20, y)],
                [(x + 12, z + 10, y), (x + 15, z + 14, y)], [(x + 3, z + 14, y), (x + 3, z + 19, y)], [(x + 14, z - 4, y), (x + 17, z - 4, y)]):
        G.pad(pts, 2.6, 3)


# ------------------------------------------------------------------------------------------------ interior parts
def binnentrap(W, x, z, y, kant, n=5, hek=True):
    """Straight stairs inside (n steps), opening in the floor above, railing around the hole."""
    dx, dz = F.RICHT[kant]
    for k in range(n):
        px, pz = x + dx * k, z + dz * k
        if k:
            W.vul(px, y, pz, px, y + k - 1, pz, "spruce_planks")
        W.vul(px, y + k + 1, pz, px, y + k + 4, pz, None)
        W.zet(px, y + k, pz, trap("spruce", kant))
    if hek:
        for k in range(1, n):
            for q in (-1, 1):
                px, pz = x + dx * k + dz * q, z + dz * k + dx * q
                if W.leeg(px, y + n, pz) and not W.leeg(px, y + n - 1, pz):
                    W.zet(px, y + n, pz, "spruce_fence")
        px, pz = x, z
        if W.leeg(px, y + n, pz) and W.leeg(px, y + n - 1, pz):
            W.zet(px, y + n - 1, pz, "spruce_planks")
        if W.leeg(px, y + n, pz):
            W.zet(px, y + n, pz, "spruce_fence")


def bed(W, x, z, y, kant, kl="red"):
    """Bed of two blocks: slab + carpets (head at x, z, foot in direction kant)."""
    dx, dz = F.RICHT[kant]
    W.zet(x, y, z, "%s_wool" % "white")
    W.zet(x + dx, y, z + dz, "%s_wool" % kl)


def stoeltafel(W, x, y, z, kl="red_carpet", as_="x"):
    tafel(W, x, y, z, "spruce_fence", kl)
    if as_ == "x":
        W.zet(x - 1, y, z, trap("spruce", "west"))
        W.zet(x + 1, y, z, trap("spruce", "east"))
    else:
        W.zet(x, y, z - 1, trap("spruce", "north"))
        W.zet(x, y, z + 1, trap("spruce", "south"))


def hang(W, x, y, z):
    W.zet(x, y, z, "lantern[hanging=true,waterlogged=false]")


def huis(W, x, z, y, w, d, nok, verd, deur, seed):
    """F.huis + a full floor and free door cells (windows flowers never in front of the door)."""
    F.huis(W, x, z, y, w, d, 4, "dorp", nok, verd, deur, seed=seed)
    ddx, ddz = F.RICHT[deur]
    mx, mz = x + (w - 1) // 2, z + (d - 1) // 2
    px, pz = (mx, z + d - 1) if deur == "south" else (mx, z) if deur == "north" else (x + w - 1, mz) if deur == "east" else (x, mz)
    W.vul(px + ddx, y, pz + ddz, px + ddx, y + 1, pz + ddz, None)
    W.zet(px + ddx, y - 1, pz + ddz, "cobblestone")
    return px, pz


# ------------------------------------------------------------------------------------------------ houses
def herberg(W, x, z, y):
    """De Dubbele Kin: 15 x 10, three floors, door south. Ground: taproom; first: the room with the beds in the middle; attic: forty (folded) beds."""
    huis(W, x, z, y, 15, 10, "x", 3, "south", 1)
    # taproom: bar in the west, hearth in the east, four tables
    W.vul(x + 1, y, z + 5, x + 4, y, z + 5, "spruce_planks")
    W.vul(x + 4, y, z + 2, x + 4, y, z + 5, "spruce_planks")
    for k in range(4):
        W.zet(x + 1 + k, y + 1, z + 5, ("flower_pot", "cake[bites=0]", "white_carpet", "potted_dandelion")[k])
    W.vul(x + 1, y, z + 1, x + 2, y + 1, z + 1, TON)
    W.vul(x + 12, y, z + 2, x + 13, y + 2, z + 4, "bricks")
    W.vul(x + 12, y, z + 3, x + 12, y + 1, z + 3, None)
    W.zet(x + 12, y, z + 3, "campfire[lit=true,signal_fire=false,facing=west,waterlogged=false]")
    W.vul(x + 13, y + 3, z + 3, x + 13, y + 17, z + 3, "bricks")
    for (a, c, kl) in ((7, 3, "red_carpet"), (10, 6, "yellow_carpet"), (11, 1, "red_carpet")):
        stoeltafel(W, x + a, y, z + c, kl)
    stoeltafel(W, x + 5, y, z + 7, "yellow_carpet")
    for (a, c) in ((5, 4), (9, 4), (9, 7)):
        hang(W, x + a, y + 3, z + c)
    binnentrap(W, x + 13, z + 8, y, "west")
    # first floor: three rooms in one: left snores the Bear, right rhymes the Swan, the middle bed is free
    f = y + 5
    for k, kl in ((2, "red"), (6, "lime"), (10, "blue")):
        bed(W, x + k, z + 1, f, "south", kl)
        W.zet(x + k + 1, f, z + 1, "spruce_planks")
        W.zet(x + k + 1, f + 1, z + 1, lantaarn())
    W.vul(x + 4, f, z, x + 4, f + 1, z + 3, "spruce_planks")
    W.vul(x + 8, f, z, x + 8, f + 1, z + 3, "spruce_planks")
    W.zet(x + 1, f, z + 6, TON)
    W.zet(x + 12, f, z + 2, "bookshelf")
    stoeltafel(W, x + 4, f, z + 7, "white_carpet")
    hang(W, x + 6, f + 3, z + 5)
    binnentrap(W, x + 1, z + 8, f, "north")
    # attic: the Badger booked forty beds and sleeps beside them
    g = y + 10
    for k in range(5):
        for c in (2, 6):
            bed(W, x + 3 + k * 2, z + c, g, "south", "black" if (k + c) % 2 else "light_gray")
    hang(W, x + 7, g + 3, z + 4) if not W.leeg(x + 7, g + 4, z + 4) else W.zet(x + 12, g, z + 5, lantaarn())
    W.bord(x + 5, y + 3, z + 10, ["Herberg", "DE DUBBELE KIN", "er is plek", "in het midden"], muur="south", hout="oak")
    for k, o in enumerate(("beer", "zwaan", "hert")):
        V.banier(W, x + 2 + k * 5, y + 8, z + 11, "south", o)


def bakkerij(W, x, z, y):
    huis(W, x, z, y, 9, 8, "z", 2, "south", 2)
    W.vul(x + 1, y, z + 1, x + 3, y + 2, z + 1, "bricks")
    W.zet(x + 2, y, z + 1, "smoker[facing=south,lit=true]")
    W.zet(x + 1, y, z + 2, "furnace[facing=east,lit=true]")
    W.vul(x + 1, y, z + 4, x + 5, y, z + 4, "spruce_planks")
    for k in range(5):
        W.zet(x + 1 + k, y + 1, z + 4, ("cake[bites=0]", "yellow_carpet", "cake[bites=2]", "flower_pot", "yellow_carpet")[k])
    W.vul(x + 4, y, z + 1, x + 5, y, z + 1, "hay_block[axis=x]")
    W.zet(x + 4, y + 1, z + 1, TON)
    hang(W, x + 3, y + 3, z + 3)
    binnentrap(W, x + 7, z + 5, y, "north")
    f = y + 5
    bed(W, x + 1, z + 1, f, "south", "orange")
    W.zet(x + 2, f, z + 1, "spruce_planks")
    W.zet(x + 2, f + 1, z + 1, lantaarn())
    W.zet(x + 1, f, z + 5, TON)
    stoeltafel(W, x + 3, f, z + 5, "white_carpet")
    W.bord(x + 2, y + 3, z + 8, ["Bakker", "STOKBROOD", "gescheurd,", "nooit gesneden"], muur="south", hout="oak")


def atelier(W, x, z, y):
    """Shield studio of Verfje: 10 x 13, door west; easels, paint, a drawing table, shields on the wall."""
    huis(W, x, z, y, 10, 13, "z", 2, "west", 3)
    KL = ("red", "orange", "yellow", "lime", "light_blue", "blue", "purple", "pink")
    for k, c in enumerate((2, 4, 8, 10)):
        W.zet(x + 2, y, z + c, HEK)
        W.zet(x + 2, y + 1, z + c, "white_wool")
    for k in range(6):
        W.zet(x + 8, y, z + 1 + k, "%s_terracotta" % KL[k])
        W.zet(x + 8, y + 1, z + 1 + k, "%s_carpet" % KL[k])
    W.vul(x + 5, y, z + 5, x + 5, y, z + 7, "spruce_planks")
    W.zet(x + 5, y + 1, z + 5, "flower_pot")
    W.zet(x + 5, y + 1, z + 6, "white_carpet")
    W.zet(x + 5, y + 1, z + 7, "pink_carpet")
    W.zet(x + 4, y, z + 1, "loom[facing=south]")
    W.zet(x + 3, y, z + 1, "cartography_table")
    W.zet(x + 1, y, z + 11, TON)
    for (k, o) in enumerate(("beer", "zwaan", "hert")):
        V.banier(W, x + 3 + k * 2, y + 3, z + 11, "north", o)
    hang(W, x + 4, y + 3, z + 4)
    hang(W, x + 4, y + 3, z + 9)
    binnentrap(W, x + 8, z + 11, y, "north")
    f = y + 5
    bed(W, x + 2, z + 1, f, "south", "pink")
    W.zet(x + 3, f, z + 1, lantaarn())
    for k in range(5):
        W.zet(x + 1, f, z + 5 + k, "%s_wool" % KL[k])
    stoeltafel(W, x + 5, f, z + 3, "pink_carpet")
    W.bord(x - 1, y + 3, z + 8, ["SCHILDEN-", "ATELIER", "Verfje", "(ook boterhammen)"], muur="west", hout="oak")
    for k, o in enumerate(("beer", "zwaan", "hert")):
        V.banier(W, x - 2, y + 8, z + 2 + k * 4, "west", o)


def post(W, x, z, y):
    huis(W, x, z, y, 10, 9, "x", 2, "west", 4)
    W.vul(x + 4, y, z + 1, x + 4, y, z + 5, "spruce_planks")
    W.zet(x + 4, y + 1, z + 2, "flower_pot")
    W.zet(x + 4, y + 1, z + 4, "bell[attachment=floor,facing=west,powered=false]")
    W.vul(x + 8, y, z + 1, x + 8, y + 2, z + 5, "chiseled_bookshelf[facing=west,slot_0_occupied=true,slot_1_occupied=false,slot_2_occupied=true,slot_3_occupied=true,slot_4_occupied=false,slot_5_occupied=true]")
    W.zet(x + 6, y, z + 1, TON)
    W.zet(x + 6, y + 1, z + 1, "white_carpet")
    W.zet(x + 1, y, z + 1, "brown_wool")
    W.zet(x + 1, y + 1, z + 1, "brown_carpet")
    W.zet(x + 2, y, z + 1, "brown_wool")
    hang(W, x + 2, y + 3, z + 4)
    hang(W, x + 6, y + 3, z + 4)
    binnentrap(W, x + 2, z + 7, y, "east")
    f = y + 5
    bed(W, x + 1, z + 1, f, "south", "brown")
    W.zet(x + 2, f, z + 1, lantaarn())
    W.zet(x + 8, f, z + 1, TON)
    stoeltafel(W, x + 6, f, z + 3, "white_carpet")
    W.bord(x - 1, y + 3, z + 2, ["POSTSTATION", "Hinkepoot", "alles komt aan", "(ooit)"], muur="west", hout="oak")
    W.zet(x - 1, y, z + 2, "red_wool")
    W.zet(x - 1, y + 1, z + 2, plaat("smooth_stone"))


def smidse(W, x, z, y):
    """Deukje: 12 x 9 house (door north) with an open smithy on the west side."""
    huis(W, x, z, y, 12, 9, "x", 1, "north", 5)
    W.vul(x + 1, y, z + 6, x + 1, y, z + 7, TON)
    bed(W, x + 10, z + 7, y, "north", "gray")
    W.zet(x + 9, y, z + 7, lantaarn())
    W.zet(x + 2, y, z + 7, "smithing_table")
    W.zet(x + 3, y, z + 7, "chiseled_stone_bricks")
    stoeltafel(W, x + 7, y, z + 5, "gray_carpet")
    for k in range(3):                              # dented armour on stands
        W.zet(x + 1, y, z + 1 + k, HEK)
        W.zet(x + 1, y + 1, z + 1 + k, ("iron_block", "exposed_copper", "iron_block")[k])
    W.zet(x + 4, y + 3, z + 4, "lantern[hanging=true,waterlogged=false]") if not W.leeg(x + 4, y + 4, z + 4) else W.zet(x + 4, y, z + 7, lantaarn())
    W.bord(x + 3, y + 3, z - 1, ["Harnassmid", "DEUKJE", "zonder deuk", "is het een bord"], muur="north", hout="oak")
    # open smithy
    sx, sz = x - 9, z + 1
    W.vul(sx, y - 1, sz, sx + 7, y - 1, sz + 6, "cobblestone")
    for (a, b) in ((0, 0), (7, 0), (0, 6), (7, 6)):
        W.vul(sx + a, y, sz + b, sx + a, y + 3, sz + b, stam("dark_oak_log"))
    W.vul(sx, y, sz + 6, sx + 7, y + 3, sz + 6, "cobblestone")
    F.zadel(W, sx, sz, sx + 7, sz + 6, y + 4, dict(DORP, dak="brick", dakvol="bricks", muur="cobblestone"), "x")
    W.vul(sx + 1, y, sz + 4, sx + 3, y + 8, sz + 5, "bricks")
    W.vul(sx + 2, y, sz + 4, sx + 2, y + 1, sz + 4, None)
    W.zet(sx + 2, y, sz + 4, "magma_block")
    W.zet(sx + 2, y + 9, sz + 4, "campfire[lit=true,signal_fire=true,facing=north,waterlogged=false]")
    W.zet(sx + 4, y, sz + 3, "anvil[facing=north]")
    W.zet(sx + 6, y, sz + 2, "grindstone[face=floor,facing=north]")
    W.zet(sx + 6, y, sz + 4, "water_cauldron[level=3]")
    W.zet(sx + 1, y, sz + 2, TON)
    W.zet(sx + 4, y, sz + 5, "blast_furnace[facing=north,lit=true]")


def bank(W, x, z, y):
    huis(W, x, z, y, 10, 10, "z", 2, "east", 6)
    W.vul(x + 4, y, z + 1, x + 4, y, z + 6, "polished_andesite")
    W.vul(x + 4, y + 1, z + 1, x + 4, y + 2, z + 2, "iron_bars")
    W.vul(x + 4, y + 1, z + 5, x + 4, y + 2, z + 6, "iron_bars")
    W.zet(x + 4, y + 1, z + 4, "gold_block")
    W.vul(x + 1, y, z + 1, x + 1, y + 1, z + 4, TON)
    W.zet(x + 2, y, z + 1, "gold_block")
    W.zet(x + 1, y + 2, z + 2, "gold_block")
    hang(W, x + 6, y + 3, z + 4)
    hang(W, x + 2, y + 3, z + 5)
    binnentrap(W, x + 8, z + 8, y, "west")
    f = y + 5
    bed(W, x + 1, z + 1, f, "south", "yellow")
    W.zet(x + 2, f, z + 1, lantaarn())
    stoeltafel(W, x + 6, f, z + 3, "yellow_carpet")
    W.zet(x + 8, f, z + 1, "bookshelf")
    W.bord(x + 10, y + 3, z + 7, ["BANK", "Schatkist", "er zit een", "beer op"], muur="east", hout="oak")


def stal(W, x, z, y):
    """Haverbuik's stable, open to the east: 12 x 9, four boxes, hay loft corner, harness rack."""
    W.vul(x, y - 3, z, x + 11, y - 1, z + 8, "cobblestone")
    W.vul(x, y - 1, z, x + 11, y - 1, z + 8, Mix(("packed_mud", 3), ("coarse_dirt", 2), seed=2))
    W.vul(x, y, z, x + 11, y + 4, z + 8, None)
    W.vul(x, y, z, x, y + 4, z + 8, "spruce_planks")
    for c in (z, z + 8):
        W.vul(x, y, c, x + 11, y + 4, c, "spruce_planks")
    for a in (x, x + 4, x + 8, x + 11):
        for c in (z, z + 8):
            W.vul(a, y, c, a, y + 4, c, stam("oak_log"))
    for c in (z, z + 4, z + 8):
        W.vul(x + 11, y, c, x + 11, y + 4, c, stam("oak_log"))
    W.vul(x + 11, y + 4, z, x + 11, y + 4, z + 8, stam("oak_log", "z"))
    F.zadel(W, x, z, x + 11, z + 8, y + 5, dict(DORP, muur="spruce_planks"), "x")
    # boxes: two on each side of the aisle (z + 4), low walls with gates
    for a in (x + 1, x + 5):
        for (c0, c1, r) in ((z + 1, z + 2, z + 3), (z + 6, z + 7, z + 5)):
            W.vul(a + 3, y, min(c0, c1), a + 3, y + 1, max(c0, c1), "spruce_planks")
            W.vul(a, y, r, a + 3, y, r, HEK)
            W.zet(a + 1, y, r, "spruce_fence_gate[facing=south,in_wall=false,open=false,powered=false]")
            W.vul(a, y - 1, min(c0, c1), a + 2, y - 1, max(c0, c1), Mix(("hay_block[axis=y]", 2), ("packed_mud", 2), seed=3))
            W.zet(a, y, c0 if c0 < z + 4 else c1, "hay_block[axis=x]")
    W.zet(x + 1, y, z + 4, "water_cauldron[level=3]")
    W.zet(x + 9, y, z + 1, "hay_block[axis=x]")
    W.zet(x + 9, y + 1, z + 1, "hay_block[axis=z]")
    W.zet(x + 10, y, z + 1, TON)
    W.zet(x + 10, y, z + 7, HEK)                 # harness rack
    W.zet(x + 10, y + 1, z + 7, "iron_block")
    W.zet(x + 9, y, z + 7, HEK)
    W.zet(x + 9, y + 1, z + 7, "red_wool")
    W.vul(x + 6, y + 4, z + 1, x + 6, y + 4, z + 7, stam("stripped_oak_log", "z"))
    hang(W, x + 6, y + 3, z + 4)
    W.bord(x + 12, y + 2, z + 8, ["STAL", "Haverbuik", "zeg nooit", "'dinsdag'"], muur="east", hout="oak")


def babbel(W, x, z, y):
    huis(W, x, z, y, 9, 9, "z", 1, "east", 8)
    # the window she looks out of: a wide open one next to the door, with flower box and cushion
    W.vul(x + 8, y + 1, z + 1, x + 8, y + 2, z + 2, None)
    W.vul(x + 9, y + 1, z + 1, x + 9, y + 2, z + 3, None)
    W.vul(x + 8, y, z + 1, x + 8, y, z + 2, "oak_planks")
    W.vul(x + 7, y, z + 1, x + 7, y, z + 2, trap("spruce", "west"))
    bed(W, x + 1, z + 1, y, "south", "magenta")
    W.zet(x + 2, y, z + 1, lantaarn())
    stoeltafel(W, x + 3, y, z + 5, "pink_carpet")
    W.zet(x + 1, y, z + 7, TON)
    W.zet(x + 4, y, z + 1, "bookshelf")
    W.zet(x + 5, y, z + 1, "potted_allium")
    W.zet(x + 6, y, z + 7, "loom[facing=north]")


def meesters(W, x, z, y):
    """House of the master crafters: 11 x 9, door east: cooking, sewing, carving corners."""
    huis(W, x, z, y, 11, 9, "z", 1, "east", 9)
    W.zet(x + 1, y, z + 1, "smoker[facing=south,lit=true]")
    W.zet(x + 2, y, z + 1, "water_cauldron[level=3]")
    W.zet(x + 3, y, z + 1, TON)
    W.zet(x + 8, y, z + 1, "loom[facing=south]")
    W.zet(x + 9, y, z + 1, "white_wool")
    W.zet(x + 7, y, z + 1, "red_wool")
    W.zet(x + 1, y, z + 7, "stonecutter[facing=north]")
    W.zet(x + 2, y, z + 7, "crafting_table")
    W.zet(x + 3, y, z + 7, stam("stripped_oak_log", "x"))
    W.zet(x + 8, y, z + 7, "fletching_table")
    W.vul(x + 5, y, z + 1, x + 5, y + 1, z + 1, "bookshelf")
    stoeltafel(W, x + 5, y, z + 5, "lime_carpet", "z")
    W.zet(x + 6, y, z + 7, lantaarn())
    W.bord(x + 11, y + 3, z + 2, ["LEERMEESTERS", "koken, naaien,", "smeden, snoepen", ""], muur="east", hout="oak")


# ------------------------------------------------------------------------------------------------ all
H = {"herberg": (-4, -33), "bakkerij": (15, -29), "atelier": (18, -10), "post": (16, 10), "smidse": (2, 20), "bank": (-34, -6), "stal": (-34, 12), "babbel": (-30, -24), "meesters": (-32, 26)}


def bouw(W, x=PLEK[0], y=PLEK[1], z=PLEK[2], log=None):
    FN = dict(herberg=herberg, bakkerij=bakkerij, atelier=atelier, post=post, smidse=smidse, bank=bank, stal=stal, babbel=babbel, meesters=meesters)
    for n, f in FN.items():
        a, c = H[n]
        f(W, x + a, z + c, y)
    KL = (("red", "yellow"), ("blue", "white"), ("green", "orange"), ("black", "white"))
    for k in range(4):
        F.kraam(W, x - 4 + (k % 2) * 8, y, z - 8 + (k // 2) * 10, KL[k], "south" if k < 2 else "north", waar=(2, 5, 0, 3)[k])
        # (the stock block inside the stall would fill the keeper's place)
        W.zet(x - 4 + (k % 2) * 8 + 1, y, z - 8 + (k // 2) * 10 + 1, None)
    B.put_(W, x + 13, y, z - 1, "cobblestone", "spruce")
    # campfire with log benches in the south of the square
    W.zet(x + 1, y, z + 13, "campfire[lit=true,signal_fire=false,facing=north,waterlogged=false]")
    for (a, c, as_) in ((-2, 12, "z"), (-2, 13, "z"), (4, 12, "z"), (4, 13, "z")):
        W.zet(x + a, y, z + c, stam("stripped_spruce_log", as_))
    # portal spot of Kwartiermeester Kantelaar: a round paved place (the portal itself comes from the world slice)
    W.omw(x + 11.5, z - 12.5, y - 1, [4.2], Mix(("stone_bricks", 3), ("polished_andesite", 2), seed=4))
    W.omw(x + 11.5, z - 12.5, y - 1, [1.6], "chiseled_stone_bricks")
    # signpost with four arms at the road
    px, pz = x - 5, z + 12
    W.vul(px, y, pz, px, y + 3, pz, "stripped_spruce_log[axis=y]")
    W.bord(px, y + 3, pz - 1, ["", "Toernooiveld", "(taart!)", ""], muur="north")
    W.bord(px, y + 2, pz + 1, ["", "De Berenkuil", "zee en soep", ""], muur="south")
    W.bord(px + 1, y + 3, pz, ["", "De Kroonruïne", "na u", ""], muur="east")
    W.bord(px - 1, y + 2, pz, ["", "De Driesprong", "u bent er al", ""], muur="west")
    W.zet(px, y + 4, pz, lantaarn())
    for (a, b) in ((-4, -13), (14, 12), (-4, 8), (9, -15), (-16, -8), (-16, 8), (-16, 24), (6, -20)):
        B.lantaarnpaal(W, x + a, y, z + b)
    for k, o in enumerate(("beer", "zwaan", "hert", "das")):
        vlag(W, x - 5 + k * 5, y, z - 17, 7, o, w=3) if k else None
    V.zet_ankers(W, ankers(x, y, z))


def ankers(x=PLEK[0], y=PLEK[1], z=PLEK[2]):
    R = {"z8_driesprong": (2, 0, 9), "z8_schuimkraag": (2, 0, -30), "z8_herberg": (4, 0, -27), "z8_herberg_bed": (2, 5, -30), "z8_stokbrood": (18, 0, -27),
         "z8_bakkerij": (18, 0, -24), "z8_atelier": (20, 0, -4), "z8_verfje": (24, 0, -4), "z8_hinkepoot": (21, 0, 14), "z8_post": (18, 0, 14),
         "z8_deukje": (-4, 0, 24), "z8_smidse": (-5, 0, 22), "z8_schatkist": (-32, 0, -2), "z8_bank": (-28, 0, -2), "z8_haverbuik": (-24, 0, 16), "z8_stal": (-21, 0, 16),
         "z8_paard_gerust": (-27, 0, 16), "z8_babbel": (-23, 0, -21), "z8_babbel_raam": (-20, 0, -21), "z8_leermeester_kok": (-30, 0, 28), "z8_leermeester_naai": (-24, 0, 28),
         "z8_leermeesters": (-25, 0, 30), "z8_kantelaar": (8, 0, -12), "z8_vaandelkramer": (-2, 0, -7), "z8_markt": (0, 0, -3), "z8_herautpost": (-3, 0, 13)}
    A = {k: (x + a, y + b, z + c) for k, (a, b, c) in R.items()}
    A["anker_z8_terugportaal"] = (x + 11, y, z - 13)
    A["anker_z8_kampvuur_driesprong"] = (x + 1, y, z + 13)
    return A
