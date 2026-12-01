"""De Boekenlegger: the rest spot of zone 9, beside the red ribbon. Houses made of books (shapes of renders-sprookjes/_bron/legger9.py),
finished inside: inn under a face-down book, bank as an upright ledger (vault + lookout), post office as an envelope (counter + sorting
loft), open shop with a printing press, the book column of Kolom, the giant spool of Garen, campfire with pencil benches, lectern.

  h, water, rots = terrein(X, Z, h, water, x, y, z)      flat field (30) on y, blend to 40; the cover of the book stays untouched
  bouw(W, x, y, z)                                       (x, z) = the middle (5994, 69, -984), y = the cell the feet stand in
Local coordinates: (0, 0, 0) = the campfire, x east, z south, y 0 = feet. No doors: the doorways are open.
  python boekenlegger.py [foto [names]] [klad]
"""
import math
import sys

import numpy as np

import legger_hulp as H
from legger_hulp import A, F, N, Mix, hash3, vnoise, glad, trap, plaat, stam, luik, lantaarn, PI, RICHT, TEGEN, HANG, KETTING, VAT, KANDEL

MIDDEN = (5994, 69, -984)
STRAAL = 26                                             # the safe circle (z9_boekenlegger)
DOOS = (-36, -28, 29, 27)                               # local x1, z1, x2, z2 (inclusive) that bouw() may touch
HOOG = (-6, 23)
KAFTRAND = -33                                          # local z of the edge of the book's cover
ankers, beweging = {}, []

MUUR = Mix(("birch_planks", 5), ("smooth_sandstone", 2), ("white_terracotta", 2), seed=3)
PLEIN = Mix(("smooth_sandstone", 4), ("birch_planks", 3), ("white_terracotta", 2), ("packed_mud", 1), seed=5, vlek=4)
KAFT_B = Mix(("guhs:dakpan_mint", 6), ("green_terracotta", 2), seed=3, vlek=4)
ENV = Mix(("white_concrete", 3), ("smooth_quartz", 2), ("white_terracotta", 1), seed=2)
BALK = "stripped_dark_oak_log[axis=%s]"
KAST = "chiseled_bookshelf[facing=%s,slot_0_occupied=true,slot_1_occupied=%s,slot_2_occupied=true,slot_3_occupied=%s,slot_4_occupied=true,slot_5_occupied=false]"
ZIJPAD = [(-33, -19), (-27, -15), (-21, -10), (-13.5, -5)]
PORTAAL = (-18, 4)                                      # middle of the return portal (9 x 5 along z, 10 high free)


def terrein(X, Z, h, water, x=MIDDEN[0], y=MIDDEN[1], z=MIDDEN[2]):
    """Flat field; h = stand height. Everything from the cover northward stays as it is."""
    h, water = np.array(h, float), np.array(water, bool)
    d = np.hypot(X - x - .5, Z - z - .5)
    f = 1 - glad(30, 40, d)
    m = (Z - z) > KAFTRAND + 1
    h = np.where(m & (f > 0), h + (y - h) * f, h)
    return h, water & ~(m & (d <= 30)), np.zeros(h.shape, bool)


# ------------------------------------------------------------------------------------------------ shapes
def boekdak(W, xa, za, xb, zb, y, kaft, over=2):
    """An open book, spine up, as a gable roof (ridge along x): covers of stairs, two sheets of paper under them."""
    tr = lambda m, f: trap("guhs:gouden_dakpan_trap" if m else kaft + "_trap", f)
    n = zb - za + 2 * over + 1
    top = (n - 1) // 2
    for k in range(top + 1):
        a0, a1 = za - over + k, zb + over - k
        for q in range(xa - over, xb + over + 1):
            eind = q in (xa - over, xb + over)
            goud = (eind and k in (1, top - 1)) or (k == 0 and (q - xa) % 9 == 4)
            if a0 == a1:
                W.zet(q, y + k, a0, kaft)
            else:
                W.zet(q, y + k, a0, tr(goud, "south"))
                W.zet(q, y + k, a1, tr(goud, "north"))
            if not eind and k > 0:
                for a in {a0, a1}:
                    for d in (1, 2):
                        if y + k - d >= y and W.leeg(q, y + k - d, a):
                            W.zet(q, y + k - d, a, H.papier("y"))
        for a in range(a0 + 1, a1):
            for q in (xa, xb):
                if W.leeg(q, y + k, a):
                    W.zet(q, y + k, a, MUUR)
    for q in range(xa - over, xb + over + 1):               # round spine with gold bands
        p = plaat("guhs:gouden_dakpan_plaat" if (q - xa + over) % 6 == 2 else kaft + "_plaat")
        for a in {za - over + top, zb + over - top}:
            W.zet(q, y + top + 1, a, p)


def naambord(W, x, y, z, f, tekst, breed=5, mat="red_concrete", onder=""):
    """Name board of 2 high and breed wide on the wall behind it, with the name on a sign in the middle. (x, z) = middle cell."""
    sx, sz = RICHT[N.LOOP[f]]
    dx, dz = RICHT[f]
    for i in range(-(breed // 2), breed // 2 + 1):
        rand = abs(i) == breed // 2
        for j in (0, 1):
            W.zet(x + sx * i, y + j, z + sz * i, "gold_block" if rand else mat)
    W.bord(x + dx, y, z + dz, ["", tekst, onder, ""], "birch", muur=f)


def lamp(W, x, y, z):
    """Hanging lantern with a chain up to the ceiling."""
    for k in range(1, 14):
        if not W.leeg(x, y + k, z):
            break
        W.zet(x, y + k, z, KETTING)
    W.zet(x, y, z, HANG)


# ------------------------------------------------------------------------------------------------ ground
def grondwerk(W):
    b = W.box(-30, -1, -28, 29, -1, 28)
    sl, x, y, z = b
    d = np.hypot(x + .5, z + .5)
    schoon = d < 27
    W.put(sl, schoon & (W.v[sl] == 0), "dirt", x, y, z)
    b2 = W.box(-27, 0, -27, 27, 12, 27)                     # nothing in the way above the square
    s2, x2, y2, z2 = b2
    W.put(s2, np.hypot(x2 + .5, z2 + .5) < 24, None, x2, y2, z2)
    W.put(sl, d < 14.5, PLEIN, x, y, z)
    W.put(sl, (d < 14.5) & (z % 5 == 0), "light_blue_terracotta", x, y, z)     # lined paper ...
    W.put(sl, (d < 14.5) & (x == -9), "red_terracotta", x, y, z)               # ... with its margin
    # paved aprons to the doors and the portal
    for q in ((-5, -14, -2, -11), (13, -12, 17, -6), (13, -7, 17, -4), (13, 2, 17, 5), (-20, 0, -13, 8), (11, 6, 15, 10), (3, 13, 8, 18)):
        W.vul(q[0], -1, q[1], q[2], -1, q[3], PLEIN)
    W.omw(.5, .5, -1, [3.4], Mix(("coarse_dirt", 2), ("gravel", 1), seed=2))
    W.zet(0, -1, 0, "cobblestone")


def vuurplek(W):
    W.zet(0, 0, 0, N.KAMPV)
    H.potlood_bank(W, -3, 0, -5, "east", "blauw")
    H.potlood_bank(W, 3, 0, 5, "west", "geel")
    H.potlood_bank(W, 5, 0, -3, "south", "rood")
    H.potlood_bank(W, -5, 0, 3, "north", "groen")
    for k, (x, z) in enumerate(((1, -11), (11, -9), (14, -1), (10, 9), (3, 11), (-12, 10), (-13, -1), (-9, -11), (-14, 10))):
        if k != 8:
            H.potlood_paal(W, x, 0, z, ("geel", "rood", "blauw", "groen")[k % 4])
    W.anker("z9_boekenlegger", 0, 0, 3, 0, "De Boekenlegger: the square (hub, travel spot)")
    W.anker("z9_kampvuur_boekenlegger", 0, 0, 0, 0, "campfire block (De Boekenlegger)")


# ------------------------------------------------------------------------------------------------ the inn
def herberg(W):
    """x -13..5, z -25..-14, door south (x -4..-3). Taproom, bar, hearth; loft with four beds (feet 5)."""
    x1, z1, x2, z2 = -13, -25, 5, -14
    W.voet(x1, z1, x2, z2, -1, "stone_bricks")
    W.vul(x1, -1, z1, x2, -1, z2, "spruce_planks")
    W.vul(x1 + 1, -1, z1 + 1, x2 - 1, -1, z2 - 1, Mix(("spruce_planks", 4), ("dark_oak_planks", 1), seed=2))
    W.vul(x1, 0, z1, x2, 6, z2, MUUR)
    W.vul(x1 + 1, 0, z1 + 1, x2 - 1, 6, z2 - 1, None)
    for (a, b) in ((x1, z1), (x2, z1), (x1, z2), (x2, z2)):
        W.vul(a, 0, b, a, 6, b, BALK % "y")
    boekdak(W, x1, z1, x2, z2, 7, "guhs:dakpan_lavendel")
    # doorway and windows
    W.vul(-4, 0, z2, -3, 2, z2, None)
    for a in (-5, -2):
        W.vul(a, 0, z2, a, 3, z2, BALK % "y")
    W.vul(-4, 3, z2, -3, 3, z2, BALK % "x")
    for a in (-11, 2):
        W.vul(a, 1, z2, a + 1, 2, z2, "yellow_stained_glass")
    for a in (x1, x2):
        W.vul(a, 1, -20, a, 2, -19, "yellow_stained_glass")
        W.vul(a, 6, -20, a, 8, -19, "yellow_stained_glass")
    W.vul(-1, 1, z1, 0, 2, z1, "yellow_stained_glass")
    for a in (-12, -9, 1, 4):                               # flower boxes of open books would be too small: potted flowers on a shelf
        W.zet(a, 0, z2 + 1, "potted_red_tulip" if a % 2 else "potted_azure_bluet")
    naambord(W, -3, 4, z2 + 1, "south", "HERBERG", 5, "red_concrete", "bij Leeslamp")
    W.zet(-5, 3, z2 + 1, "red_concrete")
    W.zet(-1, 3, z2 + 1, "red_concrete")
    # loft floor (block y 4)
    W.vul(x1 + 1, 4, z1 + 1, x2 - 1, 4, z2 - 1, "spruce_planks")
    # chimney and hearth (north-west corner)
    W.vul(-11, 0, -24, -9, 19, -22, "bricks")
    W.zet(-10, -1, -22, "bricks")
    W.zet(-10, 0, -22, "campfire[facing=south,lit=true,signal_fire=false,waterlogged=false]")
    W.zet(-10, 1, -22, None)
    W.vul(-11, 2, -22, -9, 2, -22, "chiseled_stone_bricks")
    W.zet(-10, 19, -23, "campfire[facing=south,lit=true,signal_fire=false,waterlogged=false]")
    W.vul(-12, 0, -24, -12, 1, -22, "spruce_planks")        # firewood
    W.vul(-12, 0, -23, -12, 1, -23, stam("oak_log", "x"))
    W.zet(-12, 0, -22, stam("oak_log", "x"))
    W.zet(-12, 1, -22, stam("oak_log", "x"))
    N.stoel(W, -11, 0, -19, "south", "dark_oak")
    N.stoel(W, -9, 0, -19, "south", "dark_oak")
    W.vul(-11, 0, -20, -9, 0, -20, "red_carpet")
    # stairs along the south wall, west of the door
    N.trap_recht(W, -6, -15, 0, "west", 5, 2, "spruce")
    W.zet(-12, 0, -15, VAT)
    W.zet(-12, 0, -16, VAT)
    W.zet(-12, 1, -15, lantaarn())
    # bar along the east side
    for zz in range(-23, -17):
        W.zet(1, 0, zz, "dark_oak_planks" if zz % 2 else stam("stripped_dark_oak_log"))
        d = {-23: KANDEL, -21: "cake[bites=2]", -18: "potted_dandelion"}.get(zz)
        if d:
            W.zet(1, 1, zz, d)
    W.zet(1, 0, -24, VAT)
    W.vul(4, 0, -24, 4, 1, -19, N.vat("west"))
    W.vul(4, 2, -24, 4, 2, -19, "bookshelf")
    W.zet(4, 2, -22, "guhs:gatenkaas")
    W.zet(2, 0, -24, "smoker[facing=south,lit=true]")
    W.zet(3, 0, -24, "water_cauldron[level=3]")
    W.vul(4, 0, -16, 4, 2, -15, "bookshelf")
    # tables, bookcase wall, lamps
    N.tafel(W, -7, 0, -20, 3, "x", "dark_oak", seed=1)
    N.tafel(W, -4, 0, -22, 3, "x", "dark_oak", seed=4)
    W.vul(-8, 0, -24, -5, 2, -24, "bookshelf")
    W.zet(-7, 1, -24, KAST % ("south", "true", "false"))
    W.zet(-6, 2, -24, KAST % ("south", "false", "true"))
    W.vul(-4, 0, -15, -3, 0, -16, "red_carpet")
    for (a, b) in ((-6, -18), (-1, -20), (-3, -17), (3, -17)):
        W.zet(a, 3, b, HANG)
    W.zet(2, 3, -21, HANG)
    # ---- loft: feet 5
    f = 5
    for k, a in enumerate((-6, -3, 0, 3)):
        kl = ("red", "blue", "yellow", "green")[k]
        N.bed(W, a, f, -23, "north", kl)
        W.vul(a, f, -22, a, f, -20, kl + "_carpet")         # every bed its own bookmark
        W.zet(a + 1, f, -24, VAT)
        W.zet(a + 1, f + 1, -24, KANDEL)
    for a in range(-10, -6):                                # railing round the stairwell
        W.zet(a, f, -17, "spruce_fence")
    W.vul(-6, f, -17, -6, f, -15, "spruce_fence")
    W.vul(-2, f, -15, 1, f, -15, "bookshelf")
    N.stoel(W, 3, f, -16, "east", "dark_oak")
    W.zet(4, f, -15, VAT)
    W.zet(4, f + 1, -15, lantaarn())
    W.zet(2, f, -15, VAT)
    W.zet(-4, f, -15, VAT)
    W.zet(-4, f + 1, -15, "potted_cornflower")
    W.vul(-12, f, -24, -12, f, -22, "spruce_planks")        # laundry shelf beside the warm chimney
    W.vul(-12, f + 1, -24, -12, f + 1, -22, "white_carpet")
    lamp(W, -1, 9, -20)
    lamp(W, -8, 9, -20)
    W.anker("z9_leeslamp", 2, 0, -20, 90, "Waardin Leeslamp behind the bar")
    W.anker("z9_herberg", 0, 0, -20, 270, "in front of the bar (quest and rest spot)")
    W.anker("z9_herberg_deur", -3, 0, -12, 180, "in front of the inn")
    W.anker("z9_herberg_zolder", -2, f, -18, 0, "loft with the four beds")
    for k, a in enumerate((-6, -3, 0, 3)):
        W.anker("z9_herberg_bed_%d" % (k + 1), a, f, -22, 180, "foot end of bed %d" % (k + 1))


# ------------------------------------------------------------------------------------------------ the bank
def bank(W):
    """Upright ledger x 8..23, z -23..-13. Floors 0 (counter), 6 (vault), 12 (office), 18 (lookout on the sheets)."""
    P = H.papier("z")
    W.voet(8, -23, 22, -13, -1, "stone_bricks")
    W.vul(9, -1, -22, 21, 17, -14, P)
    W.vul(10, 0, -21, 20, 16, -15, None)
    W.vul(10, -1, -21, 20, -1, -15, Mix(("dark_oak_planks", 3), ("spruce_planks", 1), seed=4))
    for yy in (5, 11):
        W.vul(10, yy, -21, 20, yy, -15, "spruce_planks")
    for c in (-13, -23):
        W.vul(8, -1, c, 22, 18, c, KAFT_B)
    W.vul(8, -1, -23, 8, 18, -13, KAFT_B)
    for yy in (2, 6, 12, 16):
        W.vul(8, yy, -23, 8, yy, -13, "gold_block")
    for (a, b) in ((8, 1), (22, -1)):                       # gold corners
        for k in range(4):
            W.vul(a, 18 - k, -13, a + b * (3 - k), 18 - k, -13, "gold_block")
            W.vul(a, k, -13, a + b * (3 - k), k, -13, "gold_block")
            W.vul(a, 18 - k, -23, a + b * (3 - k), 18 - k, -23, "gold_block")
    W.vul(12, 8, -12, 18, 8, -12, "gold_block")
    W.vul(12, 13, -12, 18, 13, -12, "gold_block")
    W.vul(12, 10, -12, 18, 11, -12, "green_concrete")
    W.bord(15, 11, -11, ["", "BANK", "", ""], "birch", muur="south")
    W.zet(12, 10, -12, "gold_block")
    W.zet(18, 10, -12, "gold_block")
    W.vul(13, 0, -13, 17, 4, -13, "gold_block")             # doorway
    W.vul(14, 0, -14, 16, 3, -13, None)
    W.vul(14, -1, -14, 16, -1, -12, PLEIN)
    W.bord(13, 2, -12, ["BANK", "Hoofdletter", "Uw Geld Is", "Veilig"], "birch", muur="south")
    W.vul(22, 7, -20, 23, 9, -13, "gold_block")             # the clasp
    W.vul(23, 8, -18, 23, 8, -17, "black_concrete")
    for (yy, z0) in ((2, -19), (2, -17), (13, -19), (13, -17)):
        W.vul(21, yy, z0, 21, yy + 1, z0, "yellow_stained_glass")
    # ---- ground floor: the counter
    for a in range(10, 18):
        W.zet(a, 0, -18, "polished_blackstone" if a % 2 else "dark_oak_planks")
        if a not in (13, 14, 15):
            W.vul(a, 1, -18, a, 2, -18, "iron_bars[east=true,north=false,south=false,waterlogged=false,west=true]")
    W.zet(13, 1, -18, KANDEL)
    W.vul(10, 0, -21, 11, 0, -21, "gold_block")
    W.zet(10, 1, -21, "raw_gold_block")
    W.vul(10, 0, -20, 10, 2, -20, "bookshelf")
    W.zet(10, 0, -19, VAT)
    W.vul(10, 0, -15, 10, 1, -15, "bookshelf")
    W.zet(10, 0, -16, trap("dark_oak", "west"))
    W.zet(20, 0, -15, VAT)
    W.zet(20, 1, -15, "potted_fern")
    W.vul(14, 0, -17, 16, 0, -15, "green_carpet")
    W.zet(12, 4, -16, HANG)
    W.zet(18, 4, -16, HANG)
    W.zet(12, 4, -19, HANG)
    N.trap_recht(W, 18, -20, 0, "west", 6, 2, "dark_oak")
    # ---- floor 6: the vault of book spines
    g = 6
    N.trap_recht(W, 13, -16, g, "east", 6, 2, "dark_oak")
    for a in range(13, 17):
        W.zet(a, g, -19, "dark_oak_fence")
    W.vul(17, g, -21, 17, g, -19, "dark_oak_fence")
    W.vul(18, g, -21, 18, g + 4, -19, "bookshelf")
    W.vul(18, g + 1, -20, 18, g + 2, -20, "iron_bars[east=false,north=true,south=true,waterlogged=false,west=false]")
    W.vul(18, g + 3, -18, 18, g + 4, -17, "bookshelf")      # doorway of the vault: z -18..-17
    W.vul(19, g, -21, 20, g, -21, "gold_block")
    W.zet(20, g + 1, -21, "raw_gold_block")
    W.vul(20, g, -20, 20, g, -19, "gold_block")
    W.zet(20, g + 1, -20, KANDEL)
    W.zet(20, g, -18, VAT)
    W.vul(10, g, -21, 11, g + 2, -21, "bookshelf")
    W.vul(10, g, -20, 10, g + 2, -18, KAST % ("east", "true", "true"))
    W.zet(10, g, -17, VAT)
    W.zet(10, g, -15, VAT)
    W.zet(10, g + 1, -15, lantaarn())
    W.zet(14, g + 4, -18, HANG)
    W.zet(19, g + 4, -18, HANG)
    W.bord(17, g + 3, -18, ["KLUIS", "hier slaapt", "uw geld", "(sst)"], "birch", muur="west")
    # ---- floor 12: the office
    o = 12
    N.trap_recht(W, 18, -20, o, "west", 6, 2, "dark_oak")
    for a in range(15, 19):
        W.zet(a, o, -17, "dark_oak_fence")
    W.vul(14, o, -16, 14, o, -15, "dark_oak_fence")
    W.vul(10, o, -21, 10, o + 2, -19, "bookshelf")
    W.vul(11, o, -15, 13, o, -15, "bookshelf")
    W.zet(12, o + 1, -15, lantaarn())
    W.zet(10, o, -16, "lectern[facing=east,has_book=true,powered=false]")
    W.zet(10, o, -15, VAT)
    W.zet(20, o, -21, VAT)
    W.zet(20, o + 1, -21, "potted_white_tulip")
    W.zet(20, o, -18, trap("dark_oak", "east"))
    W.zet(12, o + 4, -17, HANG)
    W.zet(19, o + 4, -18, HANG)
    # ---- the lookout on top (feet 18)
    t = 18
    for zz in range(-22, -13):
        W.zet(21, t, zz, "birch_fence")
    for a in range(13, 17):
        W.zet(a, t, -19, "birch_fence")
        W.zet(a, t, -22, "birch_fence")
    W.vul(17, t, -21, 17, t, -19, "birch_fence")
    W.vul(17, t, -22, 17, t, -22, "birch_fence")
    W.zet(19, t, -15, trap("dark_oak", "south"))
    W.zet(18, t, -15, trap("dark_oak", "south"))
    W.zet(9, t, -14, lantaarn())
    W.zet(9, t, -22, lantaarn())
    W.zet(20, t, -22, lantaarn())
    W.anker("z9_hoofdletter", 14, 0, -19, 0, "Bankier Hoofdletter behind the counter")
    W.anker("z9_bank", 14, 0, -17, 180, "in front of the counter (bank)")
    W.anker("z9_bank_kluis", 19, g, -18, 270, "vault of book spines")
    W.anker("z9_bank_uitkijk", 12, t, -16, 180, "lookout on top of the ledger")


# ------------------------------------------------------------------------------------------------ the post office
def post(W):
    """Envelope x 18..26, z -8..6, 10 high, looking west; doorways z -6..-5 and 3..4. Counter, sorting loft (feet 5)."""
    W.voet(18, -8, 26, 6, -1, "stone_bricks")
    W.vul(18, -1, -8, 26, 9, 6, ENV)
    W.vul(19, 0, -7, 25, 8, 5, None)
    W.vul(19, -1, -7, 25, -1, 5, Mix(("birch_planks", 3), ("oak_planks", 1), seed=3))
    for k in range(15):                                     # the folds and the airmail edge
        q = abs(k - 7)
        yy = int(round(9 - (7 - q) * .72))
        W.zet(17, yy, -8 + k, "light_gray_concrete")
        W.zet(17, min(9, yy + 1), -8 + k, "light_gray_concrete")
        if k % 2 == 0:
            W.zet(17, 9, -8 + k, "red_concrete" if k % 4 else "blue_concrete")
        m = ("red_concrete", "white_concrete", "blue_concrete", "white_concrete")[k // 2 % 4]
        W.zet(18, 10, -8 + k, m)
        W.zet(26, 10, -8 + k, m)
    for k in range(1, 8):
        m = ("white_concrete", "red_concrete", "white_concrete", "blue_concrete")[k // 2 % 4]
        W.zet(18 + k, 10, -8, m)
        W.zet(18 + k, 10, 6, m)
    for zz in range(-8, 7):                                 # the rest of the folds, up from the lower corners
        q = abs(zz + 1)
        yy = int(round(1 + (7 - q) * .42))
        if W.leeg(17, yy, zz) and not (-7 <= zz <= -4 or 2 <= zz <= 5):
            W.zet(17, yy, zz, "light_gray_concrete")
    for yy in range(0, 10):                                 # red seal
        for zz in range(-8, 7):
            r = (zz + 1) ** 2 + (yy - 5) ** 2
            if r < 5.4:
                W.zet(16, yy, zz, "red_terracotta" if r < 1.2 else "red_concrete")
                W.zet(17, yy, zz, "light_gray_concrete")
    for zz in (-6, 3):
        W.vul(17, 0, zz, 18, 2, zz + 1, None)
        W.vul(17, -1, zz, 18, -1, zz + 1, PLEIN)
        W.vul(17, 3, zz, 17, 3, zz + 1, "red_concrete")
    W.vul(17, 7, -2, 17, 8, 0, "light_gray_concrete")
    for (zz, tk) in ((-4, ["POST", "Voetnoot", "voor(1)", "(1) iemand"]), (2, ["POST", "ook hier", "naar binnen", ""])):
        W.bord(16 if W.leeg(16, 2, zz) and not W.leeg(17, 2, zz) else 17, 2, zz, tk, "birch", muur="west")
    # stamp on the south side, window in its picture
    for a in range(20, 25):
        for yy in range(2, 8):
            rand = a in (20, 24) or yy in (2, 7)
            if rand:
                W.zet(a, yy, 7, "white_concrete" if (a + yy) % 2 else "pink_concrete")
            else:
                W.zet(a, yy, 7, "light_blue_concrete")
    W.zet(22, 4, 7, "pink_concrete")
    W.zet(22, 5, 7, "yellow_concrete")
    for zz in (-5, -1, 3):
        W.vul(26, 6, zz, 26, 7, zz, "yellow_stained_glass")
    # red letter box in front
    W.zet(15, 0, 0, "red_concrete")
    W.zet(15, 1, 0, "red_concrete")
    W.zet(15, 2, 0, plaat("guhs:campingmarkt_tentdoek_rood_plaat"))
    W.bord(14, 1, 0, ["Ook voor", "brieven(2)", "(2) graag", "met postzegel"], "birch", muur="west")
    # ---- loft
    W.vul(22, 4, -7, 25, 4, -1, "birch_planks")
    N.trap_recht(W, 25, 4, 0, "north", 5, 2, "birch", zij="links")
    for zz in range(-7, 0):
        W.zet(22, 5, zz, "birch_fence")
    W.zet(23, 5, -1, "birch_fence")
    W.vul(25, 5, -7, 25, 7, -3, KAST % ("west", "false", "true"))
    W.zet(23, 5, -7, "brown_wool")
    W.zet(23, 6, -7, "brown_carpet")
    W.zet(24, 5, -7, VAT)
    W.zet(24, 6, -7, "white_carpet")
    W.zet(23, 5, -5, trap("birch", "west"))
    W.zet(24, 8, -4, HANG)
    # ---- ground floor
    for zz in range(-7, 0):
        W.zet(22, 0, zz, "spruce_planks" if zz % 2 else stam("stripped_spruce_log"))
        if zz not in (-4, -3, -2):
            W.vul(22, 1, zz, 22, 2, zz, "iron_bars[east=false,north=true,south=true,waterlogged=false,west=false]")
    W.zet(22, 1, -2, "bell[attachment=floor,facing=west,powered=false]")
    W.vul(25, 0, -7, 25, 2, -1, KAST % ("west", "true", "false"))
    for (a, yy, zz, m) in ((24, 0, -7, "brown_wool"), (23, 0, -7, "brown_wool"), (24, 1, -7, "brown_wool"), (23, 1, -7, "brown_carpet"), (24, 0, -6, "brown_wool"), (24, 1, -6, "white_carpet")):
        W.zet(a, yy, zz, m)                                 # Voetnoot's post bag
    W.zet(19, 0, -2, "spruce_planks")                       # writing desk
    W.zet(19, 1, -2, KANDEL)
    W.zet(19, 0, -1, "spruce_planks")
    W.zet(19, 0, 0, VAT)
    W.zet(19, 1, 0, "white_carpet")
    W.zet(20, 0, -1, trap("spruce", "east"))
    W.zet(19, 0, 5, VAT)
    W.zet(19, 1, 5, "potted_poppy")
    W.zet(21, 0, 5, VAT)
    W.zet(21, 1, 5, "white_carpet")
    W.vul(20, 0, -6, 20, 0, -5, "red_carpet")
    for (a, zz) in ((20, -4), (20, 2), (23, 3)):
        lamp(W, a, 4, zz)
    W.zet(23, 3, -3, HANG)
    W.anker("z9_voetnoot", 23, 0, -3, 90, "Postguh Voetnoot behind the counter")
    W.anker("z9_post", 21, 0, -3, 270, "in front of the counter (post)")
    W.anker("z9_post_deur", 15, 0, -5, 270, "in front of the post office")
    W.anker("z9_post_zolder", 24, 5, -3, 180, "sorting loft")


# ------------------------------------------------------------------------------------------------ the shop
def winkel(W):
    """Open stall x -13..0, z 12..18 under a red book; counter to the square, open on the east side. Printing press inside."""
    x1, z1, x2, z2 = -13, 12, 0, 18
    W.voet(x1, z1, x2, z2, -1, "stone_bricks")
    W.vul(x1, -1, z1, x2, -1, z2, Mix(("spruce_planks", 4), ("dark_oak_planks", 1), seed=6))
    for (a, b) in ((x1, z1), (x2, z1), (x1, z2), (x2, z2)):
        W.vul(a, 0, b, a, 4, b, BALK % "y")
    for c in (z1, z2):
        W.vul(x1 + 1, 4, c, x2 - 1, 4, c, BALK % "x")
    for a in (x1, x2):
        W.vul(a, 4, z1 + 1, a, 4, z2 - 1, BALK % "z")
    boekdak(W, x1, z1, x2, z2, 5, "guhs:dakpan_kersrood")
    W.vul(x1 + 1, 0, z1, x2 - 1, 0, z1, N.vat("north"))
    W.vul(x1, 0, z1 + 1, x1, 0, z2 - 1, N.vat("west"))
    W.vul(x1 + 1, 0, z2, x2 - 1, 1, z2, "bookshelf")
    for k, s in enumerate(("guhs:block_of_kaasknabbels", "cake[bites=0]", "red_wool", None, "guhs:gatenkaas", "light_blue_wool")):
        if s:
            W.zet(x1 + 1 + k * 2, 1, z1, s)
    W.zet(x1, 1, z1 + 2, "potted_red_tulip")
    W.zet(x1, 1, z1 + 4, KANDEL)
    for a in (x1 + 2, x1 + 5, x2 - 3):
        W.zet(a, 2, z2, (lantaarn(), "potted_cornflower", KANDEL)[a % 3])
    W.zet(x2 - 2, 0, z2 - 1, VAT)
    W.zet(x2 - 2, 1, z2 - 1, "white_carpet")
    W.zet(x2 - 3, 0, z2 - 1, "bookshelf")
    # printing press of Drukker Zetfout
    for a in (-11, -9):
        W.vul(a, 0, 17, a, 2, 17, stam("stripped_spruce_log"))
    W.vul(-11, 3, 17, -9, 3, 17, stam("stripped_spruce_log", "x"))
    W.zet(-10, 2, 17, "piston[extended=false,facing=down]")
    W.zet(-10, 0, 17, H.papier("y"))
    W.zet(-10, 1, 17, "white_carpet")
    W.zet(-8, 0, 17, KAST % ("north", "true", "true"))
    W.zet(-7, 0, 17, "crafting_table")
    W.zet(-7, 1, 17, "red_carpet")
    lamp(W, -9, 5, 15)
    lamp(W, -3, 5, 15)
    W.bord(-6, 4, z1 - 1, ["", "WINKEL", "Zetfout", ""], "birch", muur="north")
    W.bord(-3, 4, z1 - 1, ["ALLES", "VOOR DE", "HLEFT", ""], "birch", muur="north")
    W.bord(x1 - 1, 4, 15, ["", "WINKEL", "", ""], "birch", muur="west")
    W.bord(x2 + 1, 4, 15, ["", "WNIKEL", "", ""], "birch", muur="east")
    W.anker("z9_zetfout", -6, 0, 14, 180, "Drukker Zetfout behind his counter")
    W.anker("z9_drukker", -6, 0, 11, 0, "in front of the shop counter")
    W.anker("z9_drukpers", -10, 0, 15, 0, "the printing press")


# ------------------------------------------------------------------------------------------------ column, spool, lectern, name board
def zuil(W):
    """Kolom's column of stacked books at (13, 14), spines to the square, his map desk in front."""
    kl = ("red_concrete", "blue_concrete", "yellow_terracotta", "green_terracotta", "purple_concrete")
    x, z, yy = 13, 14, 0
    W.voet(x - 5, z - 3, x + 5, z + 3, 0, "stone_bricks")
    for k in range(5):
        hh = 2 + k % 2
        o = (k * 7) % 3 - 1
        W.vul(x - 3 + o, yy, z - 2, x + 3 + o, yy + hh - 1, z + 2, H.papier("y"))
        W.vul(x - 4 + o, yy, z - 3, x + 4 + o, yy, z + 2, kl[k])
        W.vul(x - 4 + o, yy + hh, z - 3, x + 4 + o, yy + hh, z + 2, kl[k])
        W.vul(x - 4 + o, yy, z - 3, x + 4 + o, yy + hh, z - 3, kl[k])
        W.zet(x + o, yy + 1, z - 3, "gold_block")
        W.zet(x - 2 + o, yy + 1, z - 3, "gold_block")
        W.zet(x + 2 + o, yy + 1, z - 3, "gold_block")
        yy += hh + 1
    W.vul(x - 1, yy, z - 1, x + 1, yy, z + 1, "gold_block")
    W.zet(x, yy + 1, z, lantaarn())
    W.bord(x, 4, z - 4, ["", "KWARTIER-", "MEESTER", "Kolom"], "birch", muur="north")
    W.zet(x - 1, 0, 8, "cartography_table")
    W.zet(x, 0, 8, "spruce_planks")
    W.zet(x, 1, 8, "white_carpet")
    W.zet(x + 1, 0, 8, VAT)
    W.zet(x + 1, 1, 8, KANDEL)
    W.bord(x - 1, 0, 7, ["Naar het", "Knuffelkwartier?", "Sla hier", "de hoek om"], "birch", muur="north")
    W.anker("z9_kolom", x, 0, 9, 180, "Kwartiermeester Kolom at his desk (Knuffelkwartier)")
    W.anker("z9_kwartiermeester", x, 0, 7, 0, "in front of Kolom's desk")


def klos(W):
    """Boekbinder Garen (teacher of sewing): a giant spool of red thread, loom and bench, a needle with the thread through its eye."""
    W.voet(3, 19, 8, 24, 0, "stone_bricks")
    W.omw(5.5, 21.5, 0, [2.7], "spruce_planks")
    W.omw(5.5, 21.5, 1, [2.0] * 4, Mix(("red_wool", 4), ("red_concrete", 1), seed=3))
    W.omw(5.5, 21.5, 5, [2.7], "spruce_planks")
    W.zet(5, 6, 21, stam("stripped_spruce_log"))
    for (a, yy) in ((10, 0), (10, 1), (10, 2), (10, 3), (10, 4), (9, 4), (9, 5), (11, 4), (11, 5), (10, 6), (9, 6), (11, 6)):
        W.zet(a, yy, 21, "smooth_quartz")
    W.zet(8, 3, 21, "red_wool")
    W.zet(8, 4, 21, "red_wool")
    W.zet(10, 5, 21, "red_wool")                            # thread through the eye
    for a in (3, 4, 6, 7):
        W.zet(a, 0, 16, "spruce_planks")
    W.zet(5, 0, 16, "loom[facing=north]")
    W.zet(3, 1, 16, "red_wool")
    W.zet(4, 1, 16, "white_carpet")
    W.zet(7, 1, 16, KANDEL)
    W.zet(6, 1, 16, "red_carpet")
    W.zet(8, 0, 17, "bookshelf")
    W.zet(8, 1, 17, "bookshelf")
    W.bord(4, 0, 15, ["BOEKBINDER", "Garen", "er zit een", "steek los"], "birch", muur="north")
    W.anker("z9_garen", 5, 0, 17, 180, "Boekbinder Garen (teacher of sewing)")
    W.anker("z9_leermeester_naaien", 5, 0, 15, 0, "in front of Garen's bench")


def lezenaar(W):
    """The lectern with the Voorleesboek on a round step, and the watchman of the page."""
    x, z = -8, -9
    W.vul(x - 1, 0, z - 1, x + 1, 0, z + 1, plaat("smooth_sandstone"))
    W.zet(x, 0, z, "smooth_sandstone")
    W.zet(x, 1, z, "lectern[facing=south,has_book=true,powered=false]")
    W.anker("z9_lezenaar", x, 0, z + 1, 180, "in front of the lectern with the Voorleesboek (z9_rq_voorlees)")
    W.anker("anker_z9_voorleesboek", x, 1, z, 180, "lectern block (the Voorleesboek model may lie here)")
    W.anker("z9_kantlijn", -11, 0, -7, 90, "Bladzijdewachter Kantlijn")


def uithangbord(W):
    """DE BOEKENLEGGER: a big red board on two posts north of the side path; a lost strip is hidden behind it."""
    for x in (-24, -17):
        W.voet(x, -14, x, -14, 0, "stone_bricks")
        W.vul(x, 0, -14, x, 5, -14, stam("spruce_log"))
        W.zet(x, 6, -14, lantaarn())
    W.vul(-23, 2, -14, -18, 4, -14, "guhs:campingmarkt_tentdoek_rood")
    W.vul(-23, 5, -14, -18, 5, -14, plaat("guhs:gouden_dakpan_plaat"))
    for (a, b) in ((-23, 2), (-18, 2), (-23, 4), (-18, 4)):
        W.zet(a, b, -14, "gold_block")
    for x, r in ((-22, ["", "DE", "", ""]), (-21, ["", "BOEKEN-", "", ""]), (-20, ["", "LEGGER", "", ""]), (-19, ["herberg, bank", "post, winkel", "en een vuurtje", ""])):
        W.bord(x, 3, -13, r, "birch", muur="south")
    W.anker("z9_legger_strook", -20, 0, -15, 0, "lost strip behind the name board")
    W.anker("z9_legger_bord", -20, 0, -12, 180, "in front of the name board")


def portaal(W):
    """Room for the return portal (stadsleven/terugportalen): 9 x 5 along z, 10 high free, on the paved corner west of the square."""
    cx, cz = PORTAAL
    W.vul(cx - 2, 0, cz - 4, cx + 2, 10, cz + 4, None)
    W.vul(cx - 2, -1, cz - 4, cx + 2, -1, cz + 4, "smooth_sandstone")
    W.anker("anker_z9_terugportaal", cx, 0, cz, 270, "middle of the return portal, frame along z, floor 9 x 5")
    W.anker("z9_terugportaal", cx + 4, 0, cz, 90, "in front of the return portal")


def groen(W):
    """A few flowers and bushes round the houses, never on the paving."""
    rng = np.random.RandomState(9)
    for k in range(150):
        a, r = rng.uniform(0, 2 * PI), rng.uniform(15.5, 26.5)
        x, z = math.floor(r * math.cos(a)), math.floor(r * math.sin(a))
        if not W.leeg(x, 0, z) or "grass_block" not in W.get(x, -1, z) or any(abs(x - q["p"][0] + W.d[0]) + abs(z - q["p"][2] + W.d[2]) < 3 for q in W.ankers.values()):
            continue
        s = rng.rand()
        W.zet(x, 0, z, "short_grass" if s < .4 else ("poppy", "white_tulip", "oxeye_daisy", "cornflower", "allium", "dandelion")[int(s * 997) % 6])


def zijpad(W):
    """Red side path from the ribbon to the square, in half steps on the land's own height."""
    P = [(a, b) for a, b in ZIJPAD]
    vast = lambda x, z: math.hypot(x + .5, z + .5) > 14.2 and z > KAFTRAND + 1
    H.weg(W, P, 4, H.LINT, H.LINT_P, "dirt", 3, vast, h1=0.0)
    W.anker("z9_legger_zijpad", -31, round_top(W, -31, -18), -18, 90, "side path, next to the ribbon")


def round_top(W, x, z):
    g = H.grond(W, x, z)
    return math.floor(g[0]) if g else 0


def bouw(W, x=MIDDEN[0], y=MIDDEN[1], z=MIDDEN[2]):
    V = W.verschoven(x, y, z)
    voor = set(W.ankers)
    grondwerk(V)
    zijpad(V)
    herberg(V)
    bank(V)
    post(V)
    winkel(V)
    zuil(V)
    klos(V)
    lezenaar(V)
    uithangbord(V)
    portaal(V)
    vuurplek(V)
    groen(V)
    n = len(W.beweging)
    for (wat, a, b, c, noot) in (("rook", -10, 20, -23, "smoke of the inn's chimney (campfire block is there)"),
                                 ("boek", -8, 2, -9, "Voorleesboek on the lectern: sighs, will not open (model, rijden9)"),
                                 ("guhs", 0, 0, 0, "guests on the pencil benches: (-1,0,-4) (1,0,4) (4,0,0) (-4,0,0)")):
        V.beweeg(wat, a, b, c, noot=noot)
    ankers.clear()
    ankers.update({k: dict(a, p=(a["p"][0] - x, a["p"][1] - y, a["p"][2] - z)) for k, a in W.ankers.items() if k not in voor})
    beweging[:] = W.beweging[n:]
    return W


# ------------------------------------------------------------------------------------------------ proof
GEEN = ("z9_kampvuur_boekenlegger",)
BINNEN = dict(amb=(1.15, 1.02, .88), zonkl=(.5, .45, .4))
FOTO = {
    "plein": dict(pos=(-27, 13, 21), kijk=(3, 3, -8), fov=62),
    "oog": dict(pos=(-19, 2.2, -8), kijk=(6, 4, -6), fov=70),
    "herberg_binnen": dict(pos=(-3.2, 2.0, -15.4), kijk=(-5, .9, -24), fov=85, licht=BINNEN),
    "herberg_zolder": dict(pos=(-11.4, 7.2, -18.2), kijk=(4, 5.3, -20), fov=78, licht=BINNEN),
    "bank_binnen": dict(pos=(15.5, 1.9, -13.6), kijk=(15, 1.6, -21), fov=85, licht=BINNEN),
    "bank_kluis": dict(pos=(11.4, 8.4, -17.6), kijk=(20, 6.6, -18.6), fov=80, licht=BINNEN),
    "post_binnen": dict(pos=(19.4, 2.6, 4.6), kijk=(24, 1.8, -7), fov=82, licht=BINNEN),
    "winkel": dict(pos=(-3, 2.6, 6.5), kijk=(-6.5, 1.8, 16), fov=72),
    "zuil": dict(pos=(1, 2.4, 7), kijk=(11, 4, 17), fov=76),
}


def proef(echt=True):
    """Proof land: the book's own heights (renders) round the place when boek_h.npz is given, else flat."""
    import os
    X1, Z1, X2, Z2 = 5946, -1034, 6038, -940
    W = A.Venster(X1, Z1, X2, Z2, 50, 100)
    x = np.arange(X1, X2) + .5
    z = np.arange(Z1, Z2) + .5
    X, Z = np.meshgrid(x, z, indexing="ij")
    npz = os.environ.get("BOEKH")
    if npz:
        d = np.load(npz)
        a, b = X1 - int(d["x0"]), Z1 - int(d["z0"])
        h = d["h0"][a:a + X2 - X1, b:b + Z2 - Z1].copy()
    else:
        h = np.full(X.shape, 68.4)
    h, w, r = terrein(X, Z, h, np.zeros(h.shape, bool))
    W.vul_kolommen(np.round(h).astype(int))
    return W


if __name__ == "__main__":
    H.laag()
    W = proef()
    W.spoor()
    bouw(W)
    r = np.argwhere(W._raak[0])
    print("geraakt (lokaal) x %d..%d  y %d..%d  z %d..%d" % tuple(int(q) for i in range(3) for q in (r[:, i].min() + W.o[i] - MIDDEN[i], r[:, i].max() + W.o[i] - MIDDEN[i])))
    H.blokcheck(W)
    X0, Y0, Z0 = MIDDEN
    R = H.keur(W, (X0 - 4, Y0, Z0 + 2), doos=(X0 - 34, Z0 - 28, X0 + 30, Z0 + 28), geen=GEEN)
    for q in R["sprong"]:
        a = tuple(int(q[0][i] - MIDDEN[i]) for i in range(3))
        b = tuple(int(q[1][i] - MIDDEN[i]) for i in range(3))
        if math.hypot(a[0], a[2]) < 30:
            print("   SPRONG", a, b, q[2])
    if "foto" in sys.argv:
        wil = [k for k in FOTO if k in sys.argv] or list(FOTO)
        s = [dict(FOTO[k], naam="z9_legger_" + k, pos=tuple(p + m for p, m in zip(FOTO[k]["pos"], MIDDEN)), kijk=tuple(p + m for p, m in zip(FOTO[k]["kijk"], MIDDEN))) for k in wil]
        H.foto(W, s, klad="klad" in sys.argv)
