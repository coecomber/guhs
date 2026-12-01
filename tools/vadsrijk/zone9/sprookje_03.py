"""Tale 03 De Drie Bigguhs en de wolf: waffle house, gingerbread house, cheese house, the fourth house (rusk with muisjes), the sneeze
track (cross -> haystack) and an open lawn for the field boss. Ground Y = 64. See g3hulp.py for the contract.
"""
import sys

from g3hulp import *  # noqa: F401,F403
import g3hulp as G

MIDDEN = (5787, 102, -1258)
STRAAL = 47
DOOS = (-48, -48, 49, 49, -3, 30)
ankers, beweging = {}, []
WA, PE, KA, BE = (-26, -4), (-4, -12), (19, -8), (34, 10)       # middles of the houses
WAF_R = "honeycomb_block"
WAF_V = Mix(("orange_terracotta", 4), ("guhs:pleister_perzik", 1), seed=2, vlek=3)
PK = Mix(("brown_terracotta", 6), ("guhs:pleister_mokka", 1), ("packed_mud", 1), seed=2, vlek=4)
KS = Mix(("guhs:gatenkaas", 7), ("guhs:gatenkaas_stenen", 1), seed=3, vlek=3)
BS = Mix(("guhs:pastelbaksteen_perzik", 3), ("smooth_sandstone", 2), ("birch_planks", 2), seed=3, vlek=3)
KORST = Mix(("terracotta", 3), ("brown_terracotta", 2), ("guhs:pastelbaksteen_mokka", 1), seed=4, vlek=3)
KL = ("red_concrete", "lime_concrete", "yellow_concrete", "light_blue_concrete", "magenta_concrete", "orange_concrete")


def terrein(X, Z, h, water, x, y, z, straal=STRAAL):
    return G.vlak(X, Z, h, water, x, y, z, straal)


def deur(V, x, z, kader, hout):
    """Door in the south wall at (x, z), frame of 3 x 4."""
    V.vul(x - 1, Y, z, x + 1, Y + 3, z, kader)
    V.vul(x, Y, z - 2, x, Y + 2, z - 1, None)
    V.vul(x, Y, z, x, Y + 1, z, None)
    N.deur(V, x, Y, z, "north", hout)
    V.vul(x - 1, Y, z + 1, x + 1, Y + 2, z + 3, None)


def ruit(V, x, z, y, kader, glas, b=2, h=2):
    V.vul(x - 1, y - 1, z, x + b, y + h, z, kader)
    V.vul(x, y, z, x + b - 1, y + h - 1, z, glas)


def ruit_z(V, x, z, y, kader, glas, b=2, h=2):
    V.vul(x, y - 1, z - 1, x, y + h, z + b, kader)
    V.vul(x, y, z, x, y + h - 1, z + b - 1, glas)


def zolder(V, x, z, w, d, h, vloer, tr, hek, kleur):
    """Loft over the west half with a stair along the back wall (from the east), a bed and a lamp. Floor Y + h."""
    V.vul(x - w + 1, Y + h - 1, z - d + 1, x - 1, Y + h - 1, z + d - 1, vloer)
    for k in range(h):                                           # stair going west along z - d + 1 .. + 2
        a = x + h - 1 - k
        for c in (z - d + 1, z - d + 2):
            V.zet(a, Y + k, c, trap(tr, "west"))
            V.vul(a, Y + k + 1, c, a, Y + k + 4, c, None)
            if k:
                V.zet(a, Y + k - 1, c, trap(tr, "east", "top"))
    V.vul(x - 1, Y + h, z - d + 3, x - 1, Y + h, z + d - 1, hek)
    N.bed(V, x - w + 3, Y + h, z + 1, "south", kleur)
    V.zet(x - w + 2, Y + h, z + 2, VAT)
    V.zet(x - w + 2, Y + h + 1, z + 2, lantaarn())
    V.zet(x - w + 5, Y + h, z + 2, "bookshelf")


def wafelhuis(V):
    x, z = WA
    w, d, h = 7, 5, 6
    V.vul(x - w - 1, Y - 1, z - d - 1, x + w + 1, Y - 1, z + d + 1, "guhs:pastelbaksteen_vanille")
    b = V.box(x - w, Y, z - d, x + w, Y + h, z + d)
    sl, X, YY, Z = b
    rand = (np.abs(X - x) == w) | (np.abs(Z - z) == d)
    u = np.where(np.abs(Z - z) == d, X - x + w, Z - z + d)
    rib = rand & ((u % 3 == 0) | ((YY - Y) % 3 == 0) | ((np.abs(X - x) == w) & (np.abs(Z - z) == d)))
    binnen = (np.abs(X - x) < w) & (np.abs(Z - z) < d)
    V.put(sl, binnen, None, X, YY, Z)
    V.put(sl, rand & ~rib, WAF_V, X, YY, Z)
    V.put(sl, rib, WAF_R, X, YY, Z)
    # inner lining
    V.put(sl, (np.abs(X - x) == w - 1) & (np.abs(Z - z) < d) & (YY == Y), "guhs:pastelbaksteen_vanille", X, YY, Z) if False else None
    for k in range(d + 3):
        for q in (-1, 1):
            zz = z + q * (d + 2 - k)
            for a in range(x - w - 1, x + w + 2):
                r = (a - x + w) % 3 == 0 or k % 3 == 0
                V.zet(a, Y + h + 1 + k, zz, WAF_R if r else "orange_terracotta")
                if zz != z:
                    V.zet(a, Y + h + 1 + k, zz - q, "orange_terracotta", keep=True) if d + 1 - k > 0 else None
        for a in (x - w, x + w):
            V.vul(a, Y + h + 1 + k, z - (d + 1 - k) + 1, a, Y + h + 1 + k, z + (d + 1 - k) - 1, WAF_V, keep=True)
    # cream, strawberry, syrup
    t = Y + h + d + 3
    V.bol(x + .5, t + 1.4, z + .5, 3.2, "white_wool", ry=2.2, rz=2.8, ymin=t)
    V.bol(x - 1.5, t + 1, z + 1.5, 2.0, "white_wool", ry=1.6, ymin=t)
    V.bol(x + 3.0, t + 1, z - .5, 2.0, "white_wool", ry=1.6, ymin=t)
    V.bol(x + .5, t + 4.0, z + .5, 1.9, "red_concrete", ry=1.9)
    V.vul(x, t + 6, z, x, t + 6, z, "lime_concrete")
    for (a, l) in ((-6, 5), (-3, 8), (3, 7), (5, 9)):
        for j in range(l):
            zz = z + 1 + j
            yy = Y + h + 1 + (d + 2 - abs(zz - z)) + 1
            if abs(zz - z) <= d + 2:
                V.zet(x + a, yy, zz, "honey_block")
        if l > 7:
            V.vul(x + a, Y + h - 2, z + d + 3, x + a, Y + h + 1, z + d + 3, "honey_block", keep=True)
            V.zet(x + a, Y + h + 2, z + d + 3, "honey_block")
    deur(V, x, z + d, "guhs:pastelbaksteen_vanille", "birch")
    for a in (-5, 4):
        ruit(V, x + a, z + d, Y + 2, "guhs:pastelbaksteen_vanille", "light_blue_stained_glass")
        ruit(V, x + a, z - d, Y + 3, "guhs:pastelbaksteen_vanille", "light_blue_stained_glass")
    ruit_z(V, x - w, z, Y + 2, "guhs:pastelbaksteen_vanille", "light_blue_stained_glass")
    ruit_z(V, x + w, z, Y + 2, "guhs:pastelbaksteen_vanille", "light_blue_stained_glass")
    V.zet(x - w, Y + h + 4, z, "yellow_stained_glass")
    V.zet(x + w, Y + h + 4, z, "yellow_stained_glass")
    # the bite (roof corner, with teeth marks) does not reach the rooms
    V.bol(x + w + 1.5, Y + h + 2, z + d + 2.5, 2.2, None)
    for (a, c) in ((-1.6, 2.6), (1.0, .6)):
        V.bol(x + w + a, Y + h + 2.5, z + d + c + .4, 1.1, None)
    # inside: pancake table and bed of pancakes, syrup tap
    V.vul(x - w + 1, Y - 1, z - d + 1, x + w - 1, Y - 1, z + d - 1, "guhs:pastelbaksteen_vanille")
    zolder(V, x, z, w, d, 6, "birch_planks", "birch", "birch_fence", "orange")
    V.omw(x - 3.5, z - 1.5, Y, [1.7], "smooth_red_sandstone_slab[type=bottom,waterlogged=false]")
    V.vul(x - 4, Y, z - 2, x - 3, Y, z - 1, "orange_terracotta")
    V.vul(x - 4, Y + 1, z - 2, x - 3, Y + 1, z - 1, plaat("smooth_sandstone"))
    V.zet(x - 4, Y + 1, z - 2, "guhs:guh_taart[bites=0]") if False else None
    for (a, c, sp, f) in ((-6, -4, "furnace[facing=south,lit=true]", "south"), (-5, -4, VAT, "south"), (-4, -4, "cake[bites=0]+birch_planks", "south"), (-6, 2, "honeycomb_block", "east"), (-6, 3, "bookshelf", "east"), (4, 4, "lantern+barrel", "north"), (3, 4, "loom[facing=north]", "north"), (6, 2, VAT, "west")):
        N.zet_meubel(V, x + a, Y, z + c, sp, f)
    V.vul(x + 2, Y, z + 1, x + 3, Y, z + 1, plaat("birch", "top"))
    V.zet(x + 2, Y + 1, z + 1, "cake[bites=1]")
    V.zet(x + 3, Y + 1, z + 1, KANDEL)
    stoel(V, x + 2, Y, z + 2, "south", "birch")
    stoel(V, x + 3, Y, z + 2, "south", "birch")
    V.zet(x + 6, Y, z + 3, "water_cauldron[level=3]")
    V.zet(x + 6, Y + 1, z + 4, "honey_block")
    V.zet(x + 6, Y, z + 4, "honey_block")
    V.bord(x - 2, Y + 2, z + 4, ["BIJ REGEN:", "PAP"], muur="north", hout="birch")
    lamp_hang(V, x + 2, Y + 7, z + 1)
    lamp_hang(V, x - 4, Y + 3, z + 1)
    anker(V, "bigguhs_wafelhuis", x + 1, Y, z, 0, "in het wafelhuis")
    anker(V, "bigguhs_wafel", x + 2, Y, z + 9, 0, "Bigguh Wafel voor de deur")


def peperhuis(V):
    x, z = PE
    w, d, h = 7, 5, 6
    V.vul(x - w - 1, Y - 1, z - d - 1, x + w + 1, Y - 1, z + d + 1, "guhs:pastelbaksteen_mokka")
    V.vul(x - w, Y, z - d, x + w, Y + h, z + d, PK)
    V.vul(x - w + 1, Y, z - d + 1, x + w - 1, Y + h, z + d - 1, None)
    V.vul(x - w + 1, Y - 1, z - d + 1, x + w - 1, Y - 1, z + d - 1, lambda X, Q, Z: np.where((X + Z) % 2 == 0, V.id("white_concrete"), V.id("guhs:pastelbaksteen_roze")).astype(np.uint16))
    for k in range(d + 3):
        for q in (-1, 1):
            zz = z + q * (d + 2 - k)
            V.vul(x - w - 1, Y + h + 1 + k, zz, x + w + 1, Y + h + 1 + k, zz, PK)
            if d + 1 - k > 0:
                V.vul(x - w - 1, Y + h + 1 + k, zz - q, x + w + 1, Y + h + 1 + k, zz - q, PK, keep=True)
            for a in (x - w - 1, x + w + 1):
                V.zet(a, Y + h + 1 + k, zz, "white_concrete")
        for a in (x - w, x + w):
            V.vul(a, Y + h + 1 + k, z - (d + 1 - k) + 1, a, Y + h + 1 + k, z + (d + 1 - k) - 1, PK, keep=True)
    V.vul(x - w - 1, Y + h + d + 3, z, x + w + 1, Y + h + d + 3, z, "white_concrete")
    for a in range(x - w - 1, x + w + 2):                         # icing drips on both long sides
        for s in (-1, 1):
            l = int(1 + 2.4 * hash3(a, 0, s, 3).item())
            V.zet(a, Y + h + 2, z + s * (d + 1), "white_concrete")
            V.vul(a, Y + h + 2 - l, z + s * (d + 2), a, Y + h + 1, z + s * (d + 2), "white_concrete")
            if l > 1 and hash3(a, 1, s, 3) > .4:
                V.zet(a, Y + h + 1 - l, z + s * (d + 2), plaat("smooth_quartz", "top"), keep=True)
    for k in range(8):
        V.zet(x - w + k * 2, Y + h + d + 4, z, KL[k % 6])
    for rij in range(3):
        for s in (-1, 1):
            for k in range(7 - rij % 2):
                V.zet(x - w + 1 + k * 2 + rij % 2, Y + h + 3 + rij * 2, z + s * (d + 1 - rij * 2), KL[(k + rij * 2) % 6], keep=True)
    for (a, c) in ((-w - 1, d + 1), (w + 1, d + 1), (-w - 1, -d - 1), (w + 1, -d - 1)):
        for j in range(h + 1):
            V.zet(x + a, Y + j, z + c, "red_concrete" if j % 2 else "white_concrete")
    deur(V, x, z + d, "white_concrete", "cherry")
    for a in (-5, 4):
        ruit(V, x + a, z + d, Y + 2, "white_concrete", "pink_stained_glass")
        ruit(V, x + a, z - d, Y + 3, "white_concrete", "pink_stained_glass")
    ruit_z(V, x - w, z, Y + 2, "white_concrete", "pink_stained_glass")
    ruit_z(V, x + w, z, Y + 2, "white_concrete", "pink_stained_glass")
    for a in (x - w, x + w):
        V.zet(a, Y + h + 4, z, "pink_stained_glass")
    for q, kl in ((-3, "magenta"), (3, "light_blue")):
        V.vul(x + q, Y, z + d + 4, x + q, Y + 2, z + d + 4, "birch_fence")
        V.vul(x + q - 1, Y + 3, z + d + 4, x + q + 1, Y + 5, z + d + 4, kl + "_concrete")
        V.zet(x + q, Y + 4, z + d + 4, "white_concrete")
    V.vul(x + 4, Y + h + 4, z - 3, x + 5, Y + h + 10, z - 2, "guhs:pastelbaksteen_mokka")
    V.vul(x + 4, Y + h + 11, z - 3, x + 5, Y + h + 11, z - 2, plaat("smooth_quartz"))
    beweeg(V, "rook", x + 5, Y + h + 12, z - 2, kleur="wit")
    zolder(V, x, z, w, d, 6, "dark_oak_planks", "dark_oak", "birch_fence", "pink")
    # licked spots on the walls: bare cake colour
    for (a, b_, s) in ((2, 2, 1), (3, 2, 1), (3, 3, 1), (2, 3, 1), (1, 2, 1), (5, 1, 1)):
        V.zet(x + w if a < 0 else x - a, Y + b_, z + d, "guhs:pastelbaksteen_perzik") if not V.get(x - a, Y + b_, z + d).endswith("glass") and "concrete" not in V.get(x - a, Y + b_, z + d) else None
    for (c, yy) in ((-3, 1), (-3, 2), (-2, 2), (2, 1), (3, 1), (3, 2)):
        if "concrete" not in V.get(x + w, Y + yy, z + c) and "glass" not in V.get(x + w, Y + yy, z + c):
            V.zet(x + w, Y + yy, z + c, "guhs:pastelbaksteen_perzik")
    V.bord(x + w - 1, Y + 3, z + 3, ["LIKKEN MAG", "1 x per muur"], muur="west", hout="birch") if not V.leeg(x + w, Y + 3, z + 3) else None
    # oven, gingerbread guhs, table
    V.vul(x - w + 1, Y, z - d + 1, x - w + 3, Y + 2, z - d + 1, "bricks")
    V.zet(x - w + 2, Y, z - d + 1, "furnace[facing=south,lit=true]")
    V.zet(x - w + 2, Y + 1, z - d + 1, "smoker[facing=south,lit=true]")
    for (a, c, sp, f) in ((-6, 0, VAT, "east"), (-6, 1, "cake[bites=0]+barrel", "east"), (-6, 2, "lantern+barrel", "east"), (-3, -4, "cake[bites=2]+dark_oak_planks", "south"), (-2, -4, VAT, "south"), (4, 4, VAT, "north"), (5, 4, "potted_pink_tulip+dark_oak_planks", "north")):
        N.zet_meubel(V, x + a, Y, z + c, sp, f)
    V.vul(x + 2, Y, z + 0, x + 4, Y, z + 0, plaat("dark_oak", "top"))
    V.zet(x + 2, Y + 1, z, "cake[bites=0]")
    V.zet(x + 3, Y + 1, z, "guhs:guh_taart[bites=0]")
    V.zet(x + 4, Y + 1, z, KANDEL)
    for a in (2, 3, 4):
        stoel(V, x + a, Y, z + 1, "south", "dark_oak")
    lamp_hang(V, x + 2, Y + 7, z)
    lamp_hang(V, x - 4, Y + 3, z + 1)
    anker(V, "bigguhs_peperkoekhuis", x + 1, Y, z + 3, 180, "in het peperkoekhuis")
    anker(V, "bigguhs_peperkoek", x + 2, Y, z + 9, 0, "Bigguh Peperkoek voor de deur")


def kaashuis(V):
    """A giant wedge of cheese: high in the east, point in the west. Two floors, slide, fondue bath."""
    x, z = KA
    w, d = 9, 6
    V.vul(x - w - 1, Y - 1, z - d - 1, x + w + 1, Y - 1, z + d + 1, "guhs:belegen_kaas_stenen")
    b = V.box(x - w - 1, Y, z - d, x + w, Y + 22, z + d)
    sl, X, YY, Z = b
    top = 6 + (X - (x - w)) * .74
    punt = np.abs(Z - z) <= d - np.clip((x - w + 4 - X) * .9, 0, 9)
    vol = punt & (YY - Y <= top)
    V.put(sl, vol, KS, X, YY, Z)
    V.put(sl, vol & (X == x + w), "guhs:kaaskorst", X, YY, Z)
    inn = (np.abs(Z - z) <= d - 1 - np.clip((x - w + 4 - X) * .9, 0, 9)) & (YY - Y <= top - 1.5) & (X > x - w + 1) & (X < x + w - 0)
    V.put(sl, inn, None, X, YY, Z)
    # half steps on the sloping top
    tr = V.box(x - w - 1, Y + 5, z - d, x + w, Y + 23, z + d)
    sl, X, YY, Z = tr
    top = 6 + (X - (x - w)) * .74
    punt = np.abs(Z - z) <= d - np.clip((x - w + 4 - X) * .9, 0, 9)
    V.put(sl, punt & (YY - Y == np.floor(top) + 1) & ((top - np.floor(top)) > .4) & (X < x + w), "guhs:belegen_kaas_plaat[type=bottom,waterlogged=false]", X, YY, Z, keep=True)
    F2 = Y + 6
    # floor two over the east half
    V.vul(x + 1, F2 - 1, z - d + 1, x + w - 1, F2 - 1, z + d - 1, "guhs:belegen_kaas_tegels")
    # stairs along the north wall, from the west going east
    for k in range(6):
        a = x - 4 + k
        for c in (z - d + 1, z - d + 2):
            V.zet(a, Y + k, c, trap("guhs:gatenkaas_stenen_trap", "east"))
            V.vul(a, Y + k + 1, c, a, Y + k + 3, c, None)
            if k:
                V.vul(a, Y, c, a, Y + k - 1, c, "guhs:gatenkaas_stenen")
    V.vul(x + 1, F2, z - d + 3, x + 1, F2, z + d - 1, "birch_fence")
    for a in range(x - 4, x + 2):                                  # head room over the stair (the roof is higher there)
        pass
    # slide of cheese from the upper floor: an opening in the fence, a chute of slabs
    V.zet(x + 1, F2, z + 2, None)
    V.zet(x + 1, F2, z + 3, None)
    for k in range(11):
        h = 5.5 - k * .5
        a = x - k
        if h > 0 and a > x - w + 3:
            for c in (z + 2, z + 3):
                V.zet(a, Y + int(h), c, "guhs:belegen_kaas_plaat[type=bottom,waterlogged=false]" if h % 1 else "guhs:gatenkaas")
                if h % 1 == 0:
                    V.zet(a, Y + int(h), c, None)
                    V.zet(a, Y + int(h) - 1, c, "guhs:gatenkaas")
                for q in range(int(h) - 1):
                    V.zet(a, Y + q, c, "birch_fence") if k % 4 == 0 else None
    # holes = windows
    for (a, hh, r, s) in ((-4, 3.4, 1.3, 1), (5, 2.6, 1.3, 1), (6, 9.2, 1.6, 1), (2, 8.6, 1.1, 1), (6, 13.2, 1.2, 1), (-1, 5.6, .8, 1), (-3, 3.2, 1.2, -1), (4, 9, 1.6, -1), (7, 3.0, 1.2, -1)):
        zz = z + s * d
        V.vorm(x + a - 3, Y, zz, x + a + 4, Y + 18, zz, lambda X, Q, C: np.hypot(X - x - a - .5, Q - Y - hh) < r, "yellow_stained_glass")
    for (c, hh) in ((-3, 8.5), (2, 12.2), (3, 3.4), (-2, 3)):
        V.vorm(x + w, Y, z + c - 3, x + w, Y + 18, z + c + 3, lambda X, Q, C: np.hypot(C - z - c - .5, Q - Y - hh) < 1.2, "yellow_stained_glass")
    for (a, c) in ((-5, -1), (2, 4), (4, -4)):                     # dents in the top
        yy = int(Y + 6 + (a + w) * .74)
        V.bol(x + a + .5, yy + 1, z + c + .5, 1.2, None)
        V.vul(x + a - 1, yy - 1, z + c - 1, x + a + 1, yy - 1, z + c + 1, "guhs:gatenkaas")
    deur(V, x + 1, z + d, "guhs:belegen_kaas_tegels", "birch")
    V.omw(x + 6.5, z - 3.5, Y + 12, [1.5] * 10, "guhs:belegen_kaas_stenen", hol=.9)
    V.vul(x + 5, Y + 22, z - 5, x + 7, Y + 22, z - 3, None)
    beweeg(V, "rook", x + 6, Y + 22, z - 4, kleur="geel")
    F.vlaggenstok(V, x - 2.5, Y + 12, z + .5, 5, ((214, 60, 70), (250, 246, 240)), w=3)
    V.vul(x - 3, Y + 10, z, x - 3, Y + 14, z, "birch_fence")
    # inside, ground: fondue bath in the point, kitchen in the east
    V.vul(x - w + 2, Y - 1, z - d + 1, x + w - 1, Y - 1, z + d - 1, "guhs:belegen_kaas_tegels")
    V.omw(x - 5.0, z + .0, Y, [1.9], "guhs:belegen_kaas_stenen_plaat" if A.bestaat("guhs:belegen_kaas_stenen_plaat") else "guhs:belegen_kaas_plaat[type=bottom,waterlogged=false]")
    V.vul(x - 6, Y - 1, z - 1, x - 5, Y - 1, z, "honey_block")
    V.vul(x - 6, Y, z - 1, x - 5, Y, z, None)
    V.bord(x - 3, Y + 2, z + d - 1, ["FONDUEBAD"], muur="north", hout="birch") if not V.leeg(x - 3, Y + 2, z + d) else None
    for (a, c, sp, f) in ((8, -5, "smoker[facing=west,lit=true]", "west"), (8, -4, "furnace[facing=west,lit=true]", "west"), (8, -3, VAT, "west"), (8, 2, "guhs:block_of_kaasknabbels", "west"), (8, 3, "lantern+barrel", "west"), (8, 4, VAT, "west"), (5, 5, "guhs:gatenkaas", "north"), (6, 5, "bookshelf", "north")):
        N.zet_meubel(V, x + a, Y, z + c, sp, f)
    V.vul(x + 4, Y, z - 1, x + 6, Y, z - 1, plaat("birch", "top"))
    V.zet(x + 4, Y + 1, z - 1, "guhs:gouden_kaasje") if False else V.zet(x + 4, Y + 1, z - 1, "cake[bites=0]")
    V.zet(x + 6, Y + 1, z - 1, KANDEL)
    for a in (4, 5, 6):
        stoel(V, x + a, Y, z, "south", "birch")
    lamp_hang(V, x + 5, F2 - 3, z + 2)
    lamp_hang(V, x - 3, Y + 4, z - 1)
    # upstairs: bed and shelf
    N.bed(V, x + 6, F2, z + 3, "east", "yellow")
    for (a, c, sp, f) in ((8, 1, "lantern+barrel", "west"), (8, -2, "bookshelf", "west"), (8, -3, VAT, "west"), (4, 5, "guhs:knuffel_golden[facing=north]+birch_planks", "north"), (3, 5, "potted_dandelion+birch_planks", "north")):
        N.zet_meubel(V, x + a, F2, z + c, sp, f)
    V.vul(x + 3, F2, z - 1, x + 5, F2, z + 1, "yellow_carpet")
    anker(V, "bigguhs_kaashuis", x + 2, Y, z + 3, 180, "in het kaashuis")
    anker(V, "bigguhs_kaas", x + 4, Y, z + 9, 0, "Bigguh Kaas voor de deur")
    anker(V, "bigguhs_kaaszolder", x + 4, F2, z - 2, 90, "boven in het kaashuis (begin glijbaan)")
    anker(V, "bigguhs_strook_buiten", x - 4, Y, z + d + 2, 180, "strookje: in een gat van het kaashuis (gat op hoogte +3)")
    beweeg(V, "glijbaan", x, F2, z + 3, naar=(x - 10, 0, z + 3), noot="kaasglijbaan; de platen zijn ook een trap")


def beschuithuis(V):
    """The fourth house: a rusk with muisjes; open front (3 x 4), the wolf fits in."""
    x, z = BE
    V.omw(x + .5, z + .5, Y - 1, [8.4], "smooth_sandstone")
    V.omw(x + .5, z + .5, Y, [7.0, 7.4, 7.4, 7.2], KORST, hol=1.6)
    V.omw(x + .5, z + .5, Y + 4, [7.0], BS, hol=1.6)
    V.omw(x + .5, z + .5, Y + 5, [7.6, 8.0, 7.6], KORST, hol=1.8)
    V.omw(x + .5, z + .5, Y + 7, [7.2], "smooth_quartz")
    V.omw(x + .5, z + .5, Y + 6, [6.6], BS)
    V.omw(x + .5, z + .5, Y, [5.6] * 6, None)
    for k in range(90):                                              # muisjes
        a, r = k * 2.39996, 6.6 * math.sqrt(k / 90)
        V.zet(x + .5 + r * math.cos(a), Y + 8, z + .5 + r * math.sin(a), ("pink_carpet", "white_carpet", "magenta_carpet")[k % 3])
    # door to the west-south-west side (towards the lawn)
    V.vul(x - 9, Y, z - 1, x - 4, Y + 3, z + 1, None)
    V.vul(x - 8, Y - 1, z - 1, x - 4, Y - 1, z + 1, "smooth_sandstone")
    for s in (-2, 2):
        V.vul(x - 7, Y, z + s, x - 7, Y + 4, z + s, "stripped_spruce_log[axis=y]")
    V.vul(x - 7, Y + 4, z - 2, x - 7, Y + 4, z + 2, "stripped_spruce_log[axis=z]")
    V.bord(x - 8, Y + 4, z, ["WOLF", "(eerst niezen,", "dan bellen)"], muur="west")
    for (g, yy) in ((90, Y + 1), (270, Y + 1)):
        G.raam(V, x + .5, z + .5, 7.0, g, yy, 2 + 1, 2, "stripped_spruce_log[axis=y]", "light_blue_stained_glass_pane", diep=2)
    # inside
    V.vul(x - 2, Y, z - 2, x + 2, Y, z + 2, "red_carpet")
    V.vul(x + 3, Y, z - 2, x + 5, Y, z + 1, plaat("spruce"))
    V.vul(x + 4, Y, z - 2, x + 5, Y, z + 1, "gray_wool")
    V.vul(x + 5, Y + 1, z - 2, x + 5, Y + 1, z + 1, "white_carpet")
    for (a, c, sp, f) in ((0, -5, "smoker[facing=south,lit=true]", "south"), (1, -5, VAT, "south"), (-1, -5, "water_cauldron[level=3]", "south"), (2, -4, "lantern+barrel", "south"), (0, 5, "bookshelf", "north"), (1, 5, "loom[facing=north]", "north"), (-1, 5, "red_wool+spruce_planks", "north"), (3, 4, "lantern+barrel", "north"), (-3, 4, VAT, "north"), (-3, -4, "hay_block[axis=y]", "south")):
        if V.leeg(x + a, Y, z + c):
            N.zet_meubel(V, x + a, Y, z + c, sp, f)
    V.bord(x + 1, Y + 2, z + 4, ["Zaterdag:", "was blazen", "(agenda)"], muur="north") if not V.leeg(x + 1, Y + 2, z + 5) else None
    lamp_hang(V, x, Y + 4, z)
    lamp_hang(V, x + 3, Y + 4, z - 1) if False else None
    # scaffold with more rusk
    V.omw(x - 2.5, z + 12.5, Y, [2.0, 2.2, 2.0], KORST)
    V.omw(x - 2.5, z + 12.5, Y + 3, [1.8], "smooth_quartz")
    V.omw(x + 2.5, z + 11.5, Y, [1.6, 1.8, 1.6], KORST)
    for k, (a, c) in enumerate(((x - 6, z + 5), (x - 5, z + 9), (x - 8, z - 5))):
        anker(V, "bigguhs_bouw_%d" % (k + 1), a, Y, c, 270, "bouwplek %d van het vierde huis (z9:huis_wolf)" % (k + 1))
    anker(V, "bigguhs_wolf", x - 1, Y, z, 90, "De Wolf met sjaal in het vierde huis")
    anker(V, "bigguhs_soep", x - 10, Y, z, 270, "soepplek (z9:wolf_soep)")
    anker(V, "bigguhs_vierde", x - 12, Y, z + 1, 270, "voor het vierde huis (stapel beschuit per kijker: mesh)")
    beweeg(V, "stapel beschuit", x - 8, Y, z + 1, noot="per kijker voor het vierde huis zolang z9_bi3_vierde niet klaar is (decor9)")


def niesbaan(V):
    cx, cz = -8, 17
    for k in range(-2, 3):
        V.zet(cx + k, Y - 1, cz + k, "red_concrete")
        V.zet(cx + k, Y - 1, cz - k, "red_concrete")
    hx, hz = -37.5, 16.5
    V.omw(hx, hz, Y, [5.6, 5.4, 4.9, 4.2, 3.2, 2.0], Mix(("hay_block[axis=y]", 3), ("hay_block[axis=x]", 2), ("hay_block[axis=z]", 1), seed=3))
    V.omw(hx, hz, Y, [3.0, 3.0, 2.6], None)
    V.vul(-38, Y, 9, -38, Y + 1, 16, None)                          # crawl gap from the north for the strip
    V.bord(-30, Y, 20, ["NIESBAAN", "record van", "vandaag:", ""], rot=14)
    for k in range(4):
        V.zet(-13 - k * 5, Y - 1, 17, "white_concrete")
        V.bord(-13 - k * 5, Y, 19, [str(5 + k * 5)], rot=0)
    anker(V, "bigguhs_kruis", cx, Y, cz, 90, "kruis van de niesbaan (kijkt naar de hooiberg, 30 blokken)")
    anker(V, "bigguhs_hooiberg", -37, Y + 6, 16, 270, "landing op de hooiberg") if False else anker(V, "bigguhs_hooiberg", -31, Y, 17, 90, "naast de hooiberg (landing: %d, %d, straal 5)" % (-38, 16))
    anker(V, "bigguhs_strook_binnen", -38, Y, 16, 0, "strookje: in de hooiberg")
    anker(V, "bigguhs_bord", -30, Y, 21, 180, "recordbord van de niesbaan")
    beweeg(V, "niesbaan", cx, Y, cz, naar=(-38, 6, 16), noot="de wolf niest je in de hooiberg; dagrecord op het bord")


def bouw(W, x, y, z):
    V = G.start(sys.modules[__name__], W, x, y, z)
    G.pad(V, [(4, 43), (3, 32), (0, 20), (-4, 8), (-4, -4)], 3)
    G.pad(V, [(0, 20), (-14, 12), (-26, 4)], 2)
    G.pad(V, [(0, 20), (12, 12), (20, 0)], 2)
    G.pad(V, [(0, 20), (14, 14), (25, 10)], 2)
    wafelhuis(V)
    peperhuis(V)
    kaashuis(V)
    beschuithuis(V)
    niesbaan(V)
    # waffle-stick fences
    for (cx, cz, n) in ((WA[0], WA[1] + 9, 7), (PE[0], PE[1] + 9, 7), (KA[0] + 1, KA[1] + 10, 6)):
        for k in range(-n, n + 1):
            if abs(k) > 2:
                V.zet(cx + k, Y, cz, "birch_fence", keep=True)
    # blown-away bits of roof in the grass
    for (a, c, s) in ((-14, 20, "orange_terracotta"), (6, 30, WAF_R), (-20, 26, WAF_R), (14, 24, "brown_terracotta")):
        V.zet(a, Y - 1, c, s)
    anker(V, "bigguhs", 2, Y, 26, 180, "bij de drie huizen")
    anker(V, "bigguhs_veldbaas", 5, Y, 18, 180, "De Grote Boze Wolf (veldbaas): vrij veld straal 12")
    anker(V, "bigguhs_wolf_duik", 10, Y, -2, 180, "achter een huis duiken (oma-vermomming)")
    G.decor(V, "03", STRAAL, [("zon", -14, 32, 13), ("wolk op steel", 17, 37, 12)], (0, 28))
    for (a, c, s, h, r) in ((-38, -16, "oak", 8, 3.6), (36, -18, "cherry", 8, 3.8), (-16, -30, "oak", 8, 3.8), (6, -32, "birch", 8, 3.4), (-34, 30, "birch", 7, 3.2), (30, 32, "oak", 7, 3.4)):
        G.boom(V, a, c, s, h, r)
    G.opruimen(V, STRAAL)
    G.bloemen(V, 150, 8, 45, vrij=[(5, 18, 12), (-8, 17, 5), (-37, 16, 7)])


if __name__ == "__main__":
    G.hoofd(sys.modules[__name__], [(4, 64, 44)], [
        ("03_buiten", (2, 92, 58), (1, 67, -4), 68),
        ("03_wafel", (-21, 67.6, -1), (-30, 65.5, -7), 92, dict(binnen=True)),
        ("03_peper", (1.5, 67.6, -9), (-9, 65.6, -14), 92, dict(binnen=True)),
        ("03_kaas", (24, 68, -4.5), (12, 66, -10), 92, dict(binnen=True)),
        ("03_wolfhuis", (29.5, 66.8, 10.5), (38, 65.4, 10), 96, dict(binnen=True)),
        ("03_noord", (-20, 90, -50), (0, 68, 0), 66)])
