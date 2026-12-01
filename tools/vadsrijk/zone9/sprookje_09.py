"""Zone 9, tale 09 Het Lelijke Guhje: the egg shell with the duck choir, the sound tiles, the nest house and the Spiegelwater, in the fold.

DRAWN with the egg in the north and the pond in front (south); bouw() turns it a quarter: the egg stands in the WEST with its back to the
slope of the page, the pond and the front look EAST to the brook (like boek2). Local (0, 0, 0) = middle of the box of 50 x 70, y 0 = feet
(63 in the world); the pond's top water block is y -1 (62), level with the brook. The channel leaves the box at the east side (anchor).
python sprookje_09.py [keur] [foto] [klad] [tegels]
"""
import sys

import numpy as np
from scipy import ndimage

import kit9b as Z
from kit9b import A, F, B, N, Mix, hash3, trap, plaat, stam, luik, lantaarn, PI, BLAD, HANG, KETTING, VAT, KANDEL, WATER, blad, dek, vijver, oever, math, baan

STRAAL = 35                                               # box 50 (x) x 70 (z), super-ellipse
DOOS = (-27, -36, 26, 36)
DIEP, HOOG = 12, 24
TALE = "z9_09_"

SCHAAL = Mix(("guhs:pleister_vanille", 6), ("calcite", 2), ("white_concrete", 2), ("guhs:pleister_hemelsblauw", .9), seed=4)
DOOIER = "guhs:pleister_boter"
TAK = Mix(("spruce_wood[axis=x]", 3), ("dark_oak_wood[axis=z]", 2), ("stripped_spruce_wood[axis=z]", 2), ("hay_block[axis=x]", 2.4), ("oak_wood[axis=x]", 2), ("hay_block[axis=z]", 1.6), seed=3)
WILG = Mix((BLAD("oak"), 4), (BLAD("azalea"), 3), seed=3)
KLEUR = ("red", "orange", "yellow", "lime", "light_blue", "blue", "magenta", "pink")
TREDE, TREDEP = "guhs:pleister_hemelsblauw", plaat("guhs:pleister_hemelsblauw_plaat")
VX, VZ, VRX, VRZ = 5, 4, 20, 12.5                         # pond
EX, EZ = 2.5, -13.5                                       # egg
NX, NZ, NR, NY = 23.0, -6.5, 7.6, 4                       # nest house (floor feet NY)
PX, PZ, PR = -23.5, 0.5, 6.6                              # Spiegelwater


def terrein(X, Z_, h, water, x, y, z):
    """Flat at y inside the box of 50 x 70 (world axes; the pond's basin and the canal are made by bouw)."""
    m = (np.abs(X - x) / 25.5) ** 4 + (np.abs(Z_ - z) / 35.0) ** 4 < 1
    return np.where(m, y, h), np.asarray(water) & ~m


def ei_masker(X, Y, Z_, rx=12, ry=19, rz=10.5):
    t = np.clip((Y + 2) / (ry + 2), 0, 1.2)
    f = np.where(t < .34, np.sqrt(np.clip(1 - ((.34 - t) / .46) ** 2, 0, 1)), np.sqrt(np.clip(1 - ((t - .34) / .70) ** 2, 0, 1)))
    return ((X - EX) / np.maximum(.1, rx * f)) ** 2 + ((Z_ - EZ) / np.maximum(.1, rz * f)) ** 2 < 1


def schelp(W):
    b = W.box(EX - 15, -2, EZ - 13, EX + 15, 22, EZ + 13)
    sl, X, Y, Z_ = b
    xm, ym, zm = X + .5, Y + .5, Z_ + .5
    m = ei_masker(xm, ym, zm) & (Y < 19)
    in1 = ndimage.binary_erosion(m, iterations=1, border_value=1)
    in2 = ndimage.binary_erosion(m, iterations=2, border_value=1)
    W.put(sl, m, SCHAAL, X, Y, Z_)
    W.put(sl, in1 & (Y >= 0), DOOIER, X, Y, Z_)
    W.put(sl, in2 & (Y >= 0), None, X, Y, Z_)
    u = np.abs(((xm - EX) + 2 * ym) % 5 - 2.5) * .8 + np.abs(((xm - EX) * 1.3 - ym * 1.1) % 7 - 3.5) * .5
    rand = np.sqrt(np.clip(1 - ((xm - EX) / 10.3) ** 2, 0, 1)) * 15.2
    op = (zm > EZ - .5) & (ym < rand + u - 2.2) & (np.abs(xm - EX) < 10.1 + u * .3 - .6) & (Y >= 0)
    W.put(sl, m & op, None, X, Y, Z_)
    # stage floor, over the bank
    W.vorm(EX - 13, -1, EZ - 12, EX + 13, -1, EZ + 13, lambda x, y, z: ((x - EX) / 12.2) ** 2 + ((z - EZ) / 11.6) ** 2 < 1, Mix(("spruce_planks", 3), ("stripped_spruce_log[axis=x]", 1), seed=2))
    W.vorm(EX - 13, -2, EZ - 12, EX + 13, -2, EZ + 13, lambda x, y, z: ((x - EX) / 12.2) ** 2 + ((z - EZ) / 11.6) ** 2 < 1, "spruce_planks", keep=True)
    # risers: four rows of half a block, two deep
    for r in range(4):
        z1 = EZ + .5 - r * 2
        h = (r + 1) * .5
        sel = lambda x, y, z, z1=z1: (z < z1) & (z > z1 - (2 if r < 3 else 8))
        sl, X, Y, Z_ = W.box(EX - 13, 0, EZ - 12, EX + 13, 2, EZ + 2)
        q = sel(X + .5, Y, Z_ + .5) & (W.v[sl][:, :1, :] == 0) & ei_masker(X + .5, np.full(X.shape, 3.5), Z_ + .5)
        v = int(math.floor(h))
        W.put(sl, q & (Y < v), TREDE, X, Y, Z_)
        if h - v > .25:
            W.put(sl, q & (Y == v), TREDEP, X, Y, Z_)
    # curtains and lamps
    for (a, h) in ((-7, 9), (7, 9), (0, 13), (-4, 11), (4, 11)):
        x, z = math.floor(EX + a), math.floor(EZ - 1)
        y = h
        while y < 20 and W.leeg(x, y + 1, z):
            y += 1
        W.zet(x, y, z, KETTING); W.zet(x, y - 1, z, HANG)
    for k in range(4):
        W.zet(math.floor(EX + (k - 1.5) * 4), 0, math.floor(EZ + 4), "lectern[facing=north,has_book=false,powered=false]")
    # loose shards
    for (a, c, h) in ((-12.5, 5, 2.6), (12.5, 4.5, 2.0)):
        W.vorm(EX + a - 3, 0, EZ + c - 3, EX + a + 3, 4, EZ + c + 3, lambda X, Y, Z_: (np.abs(np.hypot(X - EX - a, Z_ - EZ - c) - 2.2) < .7) & (Z_ > EZ + c) & (Y < h - np.abs(X - EX - a) * .6 + (np.floor(X) % 2)), SCHAAL)


def eibed(W, x, y, z, klein=False):
    """Half an egg shell as a bed: a ring of quartz slabs (round: no corners in the small one) round a yolk cushion."""
    W.zet(x, y, z, plaat("guhs:pleister_boter_plaat"))
    for k, (a, c) in enumerate(((1, 0), (0, 1), (-1, 0), (0, -1))):
        if W.leeg(x + a, y, z + c) and not (klein and k % 2):
            W.zet(x + a, y, z + c, trap("guhs:pleister_vanille_trap", ("west", "north", "east", "south")[k]) if not klein else plaat("guhs:pleister_vanille_plaat"))


def nest(W):
    x, z, y, r = NX, NZ, NY, NR
    W.omw(x, z, y - 5, [r * .3, r * .5, r * .72, r * .9, r * 1.02], TAK)
    W.omw(x, z, y, [r * 1.10, r * 1.08], TAK, hol=1.7)
    W.omw(x, z, y - 1, [r - .5], Mix(("hay_block[axis=x]", 2), ("hay_block[axis=z]", 2), ("spruce_planks", 1), seed=3))
    W.omw(x, z, y, [r - .7] * 5, None)
    posts = [k / 9 * 2 * PI + .12 for k in range(9)]
    for a in posts:
        W.vul(x + (r - .1) * math.cos(a), y, z + (r - .1) * math.sin(a), x + (r - .1) * math.cos(a), y + 5, z + (r - .1) * math.sin(a), stam("stripped_spruce_log"))
    prof = [r * 1.18, r * 1.12, r * 1.03, r * .92, r * .78, r * .61, r * .42, r * .22]
    W.omw(x, z, y + 5, [r * 1.10], "stripped_spruce_log[axis=x]", hol=1.6)
    W.omw(x, z, y + 6, prof, "guhs:rieten_dak", hol=1.8)
    W.omw(x, z, y + 5, [r - 1.2], None)
    W.zet(x, y + 13, z, "guhs:rieten_dak"); W.zet(x, y + 14, z, "lightning_rod[facing=up,powered=false,waterlogged=false]")
    for k in range(6):
        a = k / 6 * 2 * PI + .3
        W.vul(x + r * .62 * math.cos(a), -6, z + r * .62 * math.sin(a), x + r * .62 * math.cos(a), y - 2, z + r * .62 * math.sin(a), stam("spruce_log"))
    # beam ends sticking out of the bowl
    rng = np.random.RandomState(4)
    for k in range(14):
        a = k / 14 * 2 * PI + .1
        p = np.array([x + r * .98 * math.cos(a), y - 1 - rng.randint(0, 2), z + r * .98 * math.sin(a)])
        W.zet(p[0] + math.cos(a), p[1], p[2] + math.sin(a), stam("spruce_wood", "x" if abs(math.cos(a)) > .7 else "z"), keep=True)
    # the ramp: from the front lawn straight up along the east side, in sight of the pond
    for c in range(-3, 12):
        h = max(.5, min(4, (12 - c) * .5))
        v = int(h)
        W.vul(26, v, c, 28, v + 3, c, None)
        if c > -3:
            W.vul(26, v - 1, c, 28, v - 1, c, "spruce_planks")
        if h - v > .25:
            W.vul(26, v, c, 28, v, c, plaat("spruce"))
        if c >= 1:
            t = int(math.ceil(h))
            for q in (25, 29):
                W.zet(q, t - 1, c, "stripped_spruce_log[axis=z]")
                W.zet(q, t, c, "spruce_fence")
                if c in (2, 5, 8):
                    W.vul(q, -1, c, q, t - 2, c, stam("spruce_log"))
                if h < 4 and c < 11 and t - 1 < int(math.ceil(min(4, (12 - c + 1) * .5))) - 1:
                    W.zet(q, t, c, "stripped_spruce_log[axis=z]"); W.zet(q, t + 1, c, "spruce_fence")
        if c in (2, 5, 8):
            W.vul(26, v - 2, c, 28, v - 2, c, "stripped_spruce_log[axis=x]")
    W.zet(25, 5, 1, lantaarn()) if W.get(25, 4, 1).endswith("fence") else None


def kamer(W):
    """Inside the nest house: four shell beds, a far too small one, the brooding game, lamps, bunting."""
    x, z, y = NX, NZ, NY
    W.omw(x, z, y, [4.6], "lime_carpet", keep=True)
    W.omw(x, z, y, [2.2], "light_blue_carpet")
    nm = ("KWAK", "KWEK", "KWIK", "KWOK", "EN HIJ")
    for k in range(5):
        a = math.radians(152 + k * 47)
        bx, bz = math.floor(x + 5.0 * math.cos(a)), math.floor(z + 5.0 * math.sin(a))
        eibed(W, bx, y, bz, klein=k == 4)
        W.anker(TALE + "bed_%d" % (k + 1), bx, y, bz, 0, "bed " + nm[k])
        sx, sz = math.floor(x + 7.0 * math.cos(a)), math.floor(z + 7.0 * math.sin(a))
        # name board: on the rim of the nest
        yy = y + 2
        if W.leeg(sx, yy, sz) and not W.leeg(sx, yy - 1, sz):
            W.bord(sx, yy, sz, [nm[k]], hout="spruce", rot=int(round(((math.degrees(math.atan2(-math.sin(a), -math.cos(a))) - 90) % 360) / 22.5)) % 16)
        else:
            W.bord(bx, y + 1, bz, [nm[k]], hout="spruce", rot=0) if False else None
    for k, (i, j) in enumerate(((-2, 1), (2, 2), (0, -1))):
        ex, ez = math.floor(x) + i, math.floor(z) + j
        W.zet(ex, y - 1, ez, "hay_block[axis=y]")
        W.zet(ex, y, ez, "guhs:kippennestje[eieren=%d]" % (3, 2, 1)[k])
        W.anker("anker_" + TALE + "ei_%d" % (k + 1), ex, y, ez, 0, "egg of the brooding game (sit on it until it hatches; daily)")
    W.anker(TALE + "broeden", math.floor(x) + 1, y, math.floor(z), 180, "brooding game, player spot between the eggs")
    for k in range(5):
        a = k / 5 * 2 * PI + .5
        a, c = math.floor(x + 4.0 * math.cos(a)), math.floor(z + 4.0 * math.sin(a))
        yy = y + 4
        while yy < y + 12 and W.leeg(a, yy + 1, c):
            yy += 1
        W.zet(a, yy, c, HANG)
    yy = y + 4
    while W.leeg(math.floor(x), yy + 1, math.floor(z)) and yy < y + 13:
        yy += 1
    W.vul(x, y + 7, z, x, yy, z, KETTING); W.zet(x, y + 6, z, HANG)
    W.zet(math.floor(x) + 5, y, math.floor(z) - 2, VAT); W.zet(math.floor(x) + 5, y + 1, math.floor(z) - 2, KANDEL)


def spiegelwater(W):
    x, z, r = PX, PZ, PR
    W.omw(x, z, -9, [r + 1.4] * 8, Mix(("mossy_stone_bricks", 2), ("stone_bricks", 2), seed=2))
    W.omw(x, z, -1, [r + 1.5], Mix(("smooth_quartz", 4), ("calcite", 2), ("guhs:wolkmarmer_gepolijst", 2), seed=2))
    W.omw(x, z, 0, [r + 1.5] * 5, None)
    W.omw(x, z, 0, [r + .9], plaat("smooth_quartz"), hol=1.2)
    W.omw(x, z, -8, [r], Mix(("dark_prismarine", 3), ("prismarine_bricks", 1), ("blue_terracotta", 1), seed=2))
    W.omw(x, z, -7, [r - .1] * 7, "dark_prismarine")
    W.omw(x, z, -7, [r - .8] * 7, WATER)
    W.omw(x, z, 0, [r - .4], None)
    for k in range(8):
        a = k / 8 * 2 * PI + PI / 8
        px, pz = x + (r + .5) * math.cos(a), z + (r + .5) * math.sin(a)
        W.zet(px, 0, pz, "smooth_quartz")
        W.zet(px, 1, pz, KANDEL if k % 2 else "potted_white_tulip")
    # the plank (north side) over the water
    fx = math.floor(x)
    for k in range(6):
        zz = math.floor(z - r - 1 + k)
        W.vul(fx - 1, 0, zz, fx + 1, 0, zz, plaat("birch"))
    for (a, c) in ((-3, 2), (3, 3), (1, 4), (-4, -1)):
        if W.get(fx + a, -1, math.floor(z) + c).startswith("minecraft:water"):
            W.zet(fx + a, 0, math.floor(z) + c, "lily_pad")


def wilg(W, x, z, h=10, r=6.6, seed=3):
    W.buis([(x, -2, z), (x + .6, h * .5, z - .4), (x + .2, h, z)], [1.6, 1.2, 1.0], Mix(("oak_wood[axis=y]", 3), ("spruce_wood[axis=y]", 1), seed=2))
    W.bol(x, h + .5, z, r * .8, WILG, ry=r * .46, keep=True, ruis=.25, seed=seed)
    rng = np.random.RandomState(seed)
    for k in range(34):
        a = k / 34 * 2 * PI
        q = r * rng.uniform(.72, 1.02)
        px, pz = x + q * math.cos(a), z + q * math.sin(a)
        W.buis([(x + r * .4 * math.cos(a), h + 1, z + r * .4 * math.sin(a)), (px, h - .4, pz)], .85, WILG, keep=True)
        n = rng.randint(3, 7)
        for j in range(n):
            if h - 1 - j > 3 and W.leeg(px, h - 1 - j, pz) and not W.leeg(px, h - j, pz):
                W.zet(px, h - 1 - j, pz, BLAD("azalea") if k % 2 else BLAD("oak"))


def teken(W):
    """Everything in the drawing direction (egg north)."""
    b = vijver(W, VX, VZ, VRX, VRZ, peil=0, diep=4, seed=9, oever=Mix(("moss_block", 4), ("mud", 1), seed=9))
    schelp(W)
    spiegelwater(W)
    # canal to the brook: world z +12..+17 (RENDERS), water level with the pond
    W.vul(-19, -5, 8, -12, -1, 26, "stone_bricks")
    W.vul(-19, -1, 8, -12, -1, 26, "moss_block")
    W.vul(-13, -5, 5, -8, -1, 10, "stone_bricks", keep=True)
    W.vul(-18, -4, 9, -13, -4, 26, Mix(("sand", 3), ("gravel", 1), seed=1))
    W.vul(-18, -3, 9, -13, -1, 26, WATER)
    W.vul(-14, -3, 8, -10, -1, 10, WATER)
    W.vul(-19, 0, 8, -12, 2, 26, None)
    W.vul(-20, -1, 19, -11, -1, 21, "spruce_planks")
    for c in (18, 22):
        for a in (-20, -11):
            W.zet(a, 0, c, "spruce_fence"); W.zet(a, 1, c, lantaarn())
    nest(W)
    kamer(W)
    # sound tiles: an octave on an arc of leaves, level with the lawn
    pts = []
    for k in range(60):
        a = math.radians(186 - k * 3.5)
        pts.append((EX + 13.0 * math.cos(a), 0, .4 + 8.6 * math.sin(a)))
    for (px, _, pz) in pts:
        if float(b(px, pz)) < 1.02:
            W.omw(px, pz, -1, [1.5], Z.BLADTOP)
    for k in range(8):
        a = math.radians(172 - k * 23)
        px, pz = math.floor(EX + 13.0 * math.cos(a)), math.floor(.4 + 8.6 * math.sin(a))
        blad(W, px + .5, pz + .5, 2.3, hoek=k * 1.1, top=True)
        W.vul(px - 1, -1, pz - 1, px + 1, -1, pz + 1, KLEUR[k] + "_concrete")
        W.anker(TALE + "toon_%d" % (k + 1), px, 0, pz, 180, "sound tile %d (%s), 3 x 3 level with the leaf" % (k + 1, KLEUR[k]))
    for (px, pz, q) in ((-10.5, -3.5, 2.0), (-8.0, -6.0, 2.2), (-6.0, -8.0, 1.8), (15.5, -4.5, 2.2), (13.0, -6.5, 2.0), (2.5, 11.5, 2.2), (2.5, 14.5, 2.2), (2.5, 16.6, 1.6)):
        W.omw(px, pz, -1, [q], Z.BLADTOP)
    # conductor's plank
    W.omw(EX, -4.5, 0, [1.5], plaat("spruce"))
    wilg(W, -26.5, -12.5, r=6.0)
    oever(W, b, VX, VZ, VRX, VRZ, 150, weg=lambda a, c: (abs(a - EX) < 14 and c < -2) or a < -11 or (a > 23 and c > -2) or (0 < a < 6 and c > 10), peil=0)
    # scenery: paper reeds left and right of the egg (fixed); the sun and the swan cloud open per player
    for (x0, x1) in ((-25, -13), (17, 25)):
        for a in range(x0, x1 + 1, 2):
            h = 7 + (a * 7) % 6
            if abs(a) / 35 < .9:
                W.vul(a, -1, -25, a, h, -25, "lime_concrete"); W.vul(a, h + 1, -25, a, h + 4, -25, "brown_concrete")
        W.vul(x0, -1, -25, x1, 4, -25, "green_terracotta", keep=True)
        W.vul(x0 - 1, 5, -25, x1 + 1, 5, -25, "white_concrete", keep=True)
    W.beweeg("decor", -22, 4, -26, tale="09", deel="zwanenwolk", soort="wolk", hoog=14, breed=11, scharnier=baan(W, [(-24, 4, -26), (-13, 4, -26)]), wat2="lies flat behind the reeds, stands up after the slotregel")
    W.beweeg("decor", 18, 4, -26, tale="09", deel="zon", soort="zon", hoog=14, breed=8, scharnier=baan(W, [(17, 4, -26), (25, 4, -26)]), wat2="lies flat behind the reeds, stands up after the slotregel")
    # benches for the audience
    for (a, f) in ((-8, "south"), (-2, "south"), (3, "south")):
        W.vul(a, 0, 19, a + 2, 0, 19, trap("spruce", "south"))
    for (a, c) in ((-9, 23), (18, 18), (-14, -11)):
        Z.lichtpaal(W, a, c, hout="spruce")
    W.bord(-12, 0, -11, ["EENDENKOOR", "vals mag niet"], hout="spruce", rot=0)
    W.bord(-21, 0, 10, ["SPIEGELWATER", "kijk eens", "goed"], hout="birch", rot=0)
    for (a, c, s, h, r) in ((-19, -19, "birch", 7, 2.6), (-28, 15, "birch", 6, 2.2), (30, 17, "birch", 6, 2.2)):
        Z.boom(W, a, c, s, h, r)
    an = lambda i, *q: W.anker(TALE + i, *q)
    ex = math.floor(EX)
    an("schelp", ex, 0, 18, 180, "poi z9_schelp: lawn in front of the pond")
    an("pad", 0, 0, 24, 180, "end of the path (the lint and the brook side, east in the world)")
    an("pad_2", 31, 0, 12, 270, "way out along the pond (to the north/south lawn of the fold)")
    an("kwaak", ex - 8, 0, math.floor(EZ) + 6, 180 + 180, "npc z9_kwaak (Moeder Kwaak) at the edge of the stage")
    an("lelijk", ex + 8, 0, math.floor(EZ) + 5, 0, "npc z9_lelijk, beside the choir, at the edge of the shell")
    an("reiger", ex, 0, -5, 180, "npc z9_reiger on the conductor's plank (half a block), looks at the choir")
    for k, (a, r) in enumerate(((-5, 0), (-2, 0), (2, 0), (5, 0), (-3, 1), (0, 1), (3, 1), (-4, 2), (0, 2), (4, 2), (-2, 3), (2, 3))):
        zz = math.floor(EZ - r * 2 - .5)
        an("koor_%d" % (k + 1), ex + a, int((r + 1) // 2), zz, 0, "npc z9_koor, singer %d on row %d (feet at +%.1f)" % (k + 1, r + 1, (r + 1) * .5))
    an("koor_spel", 2, 0, 15, 180, "z9:koor, player start: the leaf between lawn and tiles")
    an("spiegelwater", math.floor(PX), 0, math.floor(PZ - PR) - 3, 0, "gebied z9_spiegelwater (box: pool and plank, radius 9, feet -2..4)")
    an("spiegel_plank", math.floor(PX), 0, math.floor(PZ - PR) + 2, 0, "on the plank: look into the water (swan wings for a minute)")
    an("oversteek_van", -9, 0, 19, 0, "z9:oversteken: Het Lelijke Guhje waits here (the brook crossing itself belongs to the world: bridge over the Zijdebeek east of the box)")
    an("pakje", -11, 0, 24, 90, "the parcel of the swan boat lies here, beside the canal")
    an("strook_1", 19, 0, 16, 0, "strip: in the reeds") 
    an("strook_2", math.floor(NX + 4.2 * math.cos(math.radians(152 + 4 * 47))), NY, math.floor(NZ + 4.2 * math.sin(math.radians(152 + 4 * 47))) + 1, 0, "strip: in the smallest bed of the nest house")
    an("slotbord", -10, 0, 21, 0, "slotbord on the front lawn (reads from the front = east in the world)")
    an("vissen", 3, 0, 18, 180, "fishing spot: the pond of Het Lelijke Guhje (level 68)")
    W.anker("anker_" + TALE + "kanaal", -15, -1, 26, 0, "end of the canal (6 wide: world local z +12..+17, water blocks y -3..-1, at local x +26): the world builder continues to the brook")
    an("decor", -13, 0, -22, 180, "decor block: behind the egg, beside the reeds")
    yw = -.12
    W.beweeg("spiegelzwaan", PX, -1, math.floor(PZ - PR) + 2.5, wat2="mirrored swan model UPSIDE DOWN under the water: mirror plane y %.2f (world: feet %.2f); shown to whoever stands on the plank; the same for the player (double with swan wings)" % (yw, yw))
    W.beweeg("eendjes", 14, 0, 9, baan=baan(W, [(18, -.1, 8), (14, -.1, 10), (9, -.1, 8), (14, -.1, 6)]), wat2="five ducklings swim in a row")
    W.beweeg("dirigent", ex, 0, -5, wat2="Oude Reiger beats time")
    W.beweeg("windvaan", NX, NY + 15, NZ, wat2="golden duck weather vane model on the nest roof")
    for k in range(5):
        W.figuur("guh", (-8, -2, 4, -5, 7)[k], 0, 22, 180, wat="publiek")


def bouw(W, x=0, y=84, z=0):
    V = W.verschoven(x, y, z)
    S = A.Venster(-40, -32, 40, 32, -16, 30)
    # the drawing needs the ground it stands on (moss, banks): start from solid ground below 0
    S.v[:, :16, :] = S.id("stone")
    S.spoor()
    teken(S)
    Z.kwartslag(S, V)


SHOTS = [dict(naam="buiten", pos=(53, 25, 20), kijk=(-3, 3.5, -1), fov=56), dict(naam="boven", pos=(6, 75, 0), kijk=(0, 0, 0), fov=62), dict(naam="spiegel", pos=(PZ + 8.5, 4.4, -PX - 3.0), kijk=(PZ - 2.5, 0, -PX), fov=66),
         dict(naam="nest", pos=(NZ + 5.6, NY + 3.6, -NX + .2), kijk=(NZ - 2, NY + .8, -NX), fov=94, licht=dict(amb=(1.2, 1.18, 1.1))),
         dict(naam="nesttrap", pos=(26, 8, -14), kijk=(0, 4, -25), fov=66), dict(naam="koor", pos=(6, 4.5, -2.6), kijk=(-14, 3.0, -2.6), fov=70, licht=dict(amb=(1.0, .99, .95)))]

if __name__ == "__main__":
    Z.proef(sys.modules[__name__], "09_lelijk", [(24, 0, 0)], SHOTS)
