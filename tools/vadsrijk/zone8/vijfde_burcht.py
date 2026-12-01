"""Zone 8: De Vergeten Vijfde Burcht (Orde van de Mol), hidden: no marker, no path, not on the map. Interface: see veld.py.
Renders: vijfde_burcht.png / vijfde_burcht_binnen.png. PLEK = the middle of the gate (it looks south); y = the gate's walk height: 4 below
the land (72), in a little pit. Everything inside is on the axis x (north-south); the way down to the jousting tunnel starts in the
south-east of the throne room (in the render it ran under the stairs and cut them)."""
import math

import numpy as np

import veld as V
from veld import F, B, Mix, hash3, vnoise, trap, plaat, lantaarn, PI, glad
import buitenposten as BP

PLEK = (5035, 68, -505)
START = (5055, 72, -478)
WAND = Mix(("mud_bricks", 64), ("packed_mud", 20), ("rooted_dirt", 8), ("bricks", 5), seed=4)
DAK = Mix(("moss_block", 7), ("packed_mud", 2), ("guhs:dakpan_lavendel", 1.6), ("rooted_dirt", 1), seed=3, vlek=2.0)
AARDE = Mix(("dirt", 46), ("coarse_dirt", 16), ("rooted_dirt", 18), ("packed_mud", 16), seed=5, vlek=5)
WORTEL = Mix(("oak_wood[axis=y]", 4), ("spruce_wood[axis=y]", 2), ("moss_block", 1), seed=3, vlek=3)
VLOER = Mix(("mud_bricks", 3), ("packed_mud", 2), seed=3)
HOOP = Mix(("coarse_dirt", 3), ("rooted_dirt", 2), ("dirt", 2), seed=2)
MAAIVELD = 72


def grond(G):
    x, y, z = PLEK
    if not ((np.abs(G.X - x) < 80) & (np.abs(G.Z - z + 8) < 80)).any():
        return
    d0 = np.hypot(G.X - x, (G.Z - z + 8))
    G.h = np.where(d0 < 60, G.h + (MAAIVELD - G.h) * (1 - glad(30, 60, d0)), G.h)
    d = np.hypot(G.X - x - .5, (G.Z - z - 5) * 1.1) + .8 * vnoise(G.X, G.Z, 6, 3)
    G.h = np.where((d < 19) & (G.Z > z - .6), G.h + (y - G.h) * (1 - glad(9, 19, d)), G.h)
    e = np.sqrt(((G.X - x - .5) / 15.5) ** 2 + ((G.Z - z + 11) / 13.0) ** 2) + .05 * vnoise(G.X, G.Z, 7, 8)
    bult = y + 8.0 * np.clip(1 - e ** 2.0, 0, 1) ** .62
    m = G.Z < z - .4
    G.h = np.where(m & (e < 1), np.maximum(G.h, bult), G.h)
    G.mat[m & (e < .93)] = 7
    G.vrij |= (np.abs(G.X - x) < 24) & (G.Z > z - 34) & (G.Z < z + 14)


def _hoogte(x, z):
    """Ground height (first air) of the mole hill at a column."""
    g = V.Grond(np.array([[math.floor(x) + .5]]), np.array([[math.floor(z) + .5]]), np.array([[float(MAAIVELD)]]))
    grond(g)
    return int(V.top_van(g)[0][0, 0])


def vlagje(W, x, y, z, rot=4):
    W.zet(x, y, z, "spruce_fence")
    W.zet(x, y + 1, z, "pink_banner[rotation=%d]" % rot)


def buiten(W, x, y, z):
    zet = W.zet
    for dx in range(-8, 9):
        hoog = 3 - (abs(dx) // 5)
        W.vul(x + dx, y - 3, z - 2, x + dx, y + hoog - 1, z, WAND)
        if abs(dx) > 2:
            zet(x + dx, y + hoog, z, "mud_brick_wall" if dx % 2 else plaat("mud_brick"))
        if abs(dx) == 4:
            zet(x + dx, y + 1, z, "mud_brick_wall")
    # gate house, much too proud, with a door of two high
    W.vul(x - 2, y - 3, z - 2, x + 2, y + 5, z + 1, WAND)
    for q in (-2, 2):
        W.vul(x + q, y, z + 1, x + q, y + 5, z + 1, "polished_granite")
        zet(x + q, y, z + 2, "polished_granite")
        zet(x + q, y + 6, z + 1, "gold_block")
    W.vul(x - 1, y + 6, z + 1, x + 1, y + 6, z + 1, "polished_granite")
    W.vul(x - 1, y + 7, z + 1, x + 1, y + 7, z + 1, trap("polished_granite", "north"))
    zet(x, y + 7, z + 1, "gold_block")
    zet(x - 2, y + 7, z + 1, plaat("polished_granite"))
    zet(x + 2, y + 7, z + 1, plaat("polished_granite"))
    W.vul(x - 1, y, z + 1, x + 1, y + 3, z + 1, WAND)
    W.vul(x, y, z - 4, x, y + 1, z + 1, None)
    for q in (-1, 1):
        W.vul(x + q, y, z + 1, x + q, y + 2, z + 1, "stripped_dark_oak_log[axis=y]")
    zet(x, y + 2, z + 1, "gold_block")
    W.vul(x - 1, y + 3, z + 1, x + 1, y + 3, z + 1, "stripped_dark_oak_log[axis=x]")
    for k, hf in ((0, "lower"), (1, "upper")):
        zet(x, y + k, z, "dark_oak_door[facing=north,half=%s,hinge=left,open=false,powered=false]" % hf)
    zet(x - 2, y + 2, z + 2, "wall_torch[facing=south]")
    zet(x + 2, y + 2, z + 2, "wall_torch[facing=south]")
    V.banier(W, x, y + 5, z + 2, "south", "mol")
    W.bord(x, y + 3, z + 2, ["", "ORDE VAN", "DE MOL", ""], muur="south", hout="dark_oak", kleur="pink")
    # the bell rope beside the gate
    zet(x + 3, y + 3, z + 1, "mud_brick_wall")
    zet(x + 3, y + 2, z + 1, "guhs:vadstouw[axis=y]")
    zet(x + 3, y + 1, z + 1, "guhs:vadstouw[axis=y]")
    W.bord(x + 5, y, z + 2, ["BELLEN MAG,", "", "SCHRIKKEN", "NIET"], rot=0)
    # two little gate towers with roofs of moss and mud
    for q in (-1, 1):
        tx, tz = x + .5 + q * 6.0, z + .5
        W.omw(tx, tz, y - 3, [1.8] * 3 + [1.5] * 5, WAND)
        W.omw(tx, tz, y + 5, [2.1], "mud_bricks")
        W.omw(tx, tz, y + 6, F.dakprof(1.9, 4, 1.0), DAK)
        zet(tx, y + 10, tz, "spruce_fence")
        zet(tx, y + 11, tz, "pink_banner[rotation=4]")
        zet(tx, y + 3, tz + 1, "yellow_stained_glass")
    # donjon on the hill
    g = _hoogte(x, z - 9)
    W.omw(x + .5, z - 8.5, g - 2, [2.5] * 2 + [2.0] * 2, WAND)
    W.omw(x + .5, z - 8.5, g + 1, [2.5], "mud_bricks")
    zet(x, g, z - 7, "yellow_stained_glass")
    W.omw(x + .5, z - 8.5, g + 2, F.dakprof(2.6, 4, 1.0), DAK)
    zet(x, g + 6, z - 9, "spruce_fence")
    zet(x, g + 7, z - 9, "pink_banner[rotation=4]")
    # battlements around the crown of the hill
    for k in range(34):
        a = k / 34 * 2 * PI
        px, pz = math.floor(x + .5 + 15.5 * .7 * math.cos(a)), math.floor(z - 11 + 13 * .7 * math.sin(a))
        if pz > z - 3:
            continue
        gg = _hoogte(px, pz)
        W.vul(px, gg - 1, pz, px, gg, pz, "mud_bricks")
        if k % 2:
            zet(px, gg + 1, pz, "mud_brick_wall")
    for (dx, dz, h) in ((-9, -6, 1), (9, -7, 2), (-6, -15, 1), (7, -15, 1)):
        gg = _hoogte(x + dx, z + dz)
        W.omw(x + dx + .5, z + dz + .5, gg - 2, [1.3] * (2 + h), WAND)
        zet(x + dx, gg, z + dz + 1, "yellow_stained_glass")
        W.omw(x + dx + .5, z + dz + .5, gg + h, F.dakprof(1.8, 3, 1.1), DAK)
        zet(x + dx, gg + h + 3, z + dz, "spruce_fence")
        zet(x + dx, gg + h + 4, z + dz, "pink_banner[rotation=4]")
    # the old oak that hides it all
    ex, ez = x - 13, z - 10
    F.reuzenboom(W, ex, ez, _hoogte(ex, ez), 10, 1.4, kruin=7.0, seed=17, stamm=WORTEL, blad=BP.GL, takken=6, wortels=7, krom=1.0)
    for (a, b_, c, e, r) in (((-4, 3, -8), (-7, 4.6, -3.2), (-7.4, 3.4, .8), (-8, -.5, 2.6), .75), ((0, 3, -9), (6, 6.2, -4.0), (7.4, 4.0, .9), (8.8, -.5, 2.2), .65)):
        W.buis([(x + p[0] + .5, y + p[1], z + p[2]) for p in (a, b_, c, e)], [r * 1.5, r * 1.2, r, r * .7], WORTEL)
    zet(x - 12, y + 10, z - 8, None)
    # moat of one wide with a plank, the pink runner
    for dx in range(-9, 10):
        if abs(dx) > 1:
            zet(x + dx, y - 1, z + 3, "water[level=0]")
            zet(x + dx, y - 2, z + 3, "mud")
            zet(x + dx, y, z + 3, None)
            for c in (z + 2, z + 4):
                if W.leeg(x + dx, y - 1, c):
                    zet(x + dx, y - 1, c, "packed_mud")
    for dx in (-10, 10):
        if W.leeg(x + dx, y - 1, z + 3):
            zet(x + dx, y - 1, z + 3, "packed_mud")
    for k in range(2, 10):
        if k != 3:
            zet(x, y - 1, z + k, "packed_mud")
            zet(x, y, z + k, "pink_carpet")
    W.vul(x - 1, y - 1, z + 3, x + 1, y - 1, z + 3, plaat("dark_oak", "top"))
    W.vul(x - 1, y - 2, z + 3, x + 1, y - 2, z + 3, "mud")
    # stamped steps out of the pit to the south-east (the only opening in the bushes)
    xs, zs = np.meshgrid(np.arange(x - 2, x + 26) + .5, np.arange(z + 6, z + 30) + .5, indexing="ij")
    G = V.Grond(xs, zs, np.full(xs.shape, float(MAAIVELD)))
    grond(G)
    D, T = G.lijn([(x + .5, z + 8.5), (x + 5, z + 13), (x + 12, z + 18), (x + 20, z + 26)])
    L_ = np.array([0, 6.4, 15.0, 26.3])
    hh = np.floor(np.interp(np.interp(T, np.arange(4), L_), [2, 14], [y, MAAIVELD]) * 2) / 2
    for (i, k) in np.argwhere(D < 1.6):
        px, pz, q = math.floor(G.X[i, k]), math.floor(G.Z[i, k]), hh[i, k]
        W.vul(px, int(q), pz, px, int(q) + 4, pz, None)
        W.vul(px, int(q) - 3, pz, px, int(q) - 2, pz, "dirt", keep=True)
        zet(px, int(q) - 1, pz, "packed_mud" if (px * 3 + pz) % 4 else "coarse_dirt")
        if q % 1:
            zet(px, int(q), pz, plaat("mud_brick"))
    # mole hills, bushes; a gap in the bush screen in the south-east (30-88 degrees)
    for (dx, dz, r) in ((-11, 6, 1.7), (12, 3, 1.8), (-7, 11, 1.3), (-14, 0, 1.6)):
        gg = _hoogte(x + dx, z + dz)
        W.bol(x + dx + .5, gg - .2, z + dz + .5, r, HOOP, ry=r * .75)
    for k in range(46):
        a = k / 46 * 2 * PI
        if 30 < math.degrees(a) < 88:
            continue
        rr = 22 + 4 * float(hash3(k, 1, 2, 9)) - 1.5
        px, pz = int(x + rr * math.cos(a)), int(z - 2 + rr * math.sin(a))
        F.struik(W, px, _hoogte(px, pz), pz, 2.0 + 1.4 * float(hash3(k, 2, 2, 9)), ("oak", "azalea", "oak", "birch")[k % 4])
    for (dx, dz, r) in ((-13, 3, 2.0), (-11, -2, 2.4), (13, -1, 2.2), (15, 6, 1.9), (-16, 7, 2.2)):
        F.struik(W, x + dx, _hoogte(x + dx, z + dz), z + dz, r, "azalea" if r > 2.1 else "oak")


def binnen(W, x, y, z):
    """Hall, stairs down, throne room, sleeping holes, pantry, jousting tunnel, fresh tunnel."""
    f1, f2 = y - 9, y - 16
    M = x + .5
    Zv = lambda v: z - v + .5
    zet = W.zet
    # packed earth around everything underground, so no loose gravel or caves open into it
    b = W.box(x - 15, f2 - 3, z - 82, x + 15, y + 1, z + 30)
    if b:
        sl, X, Y_, Z = b
        houd = np.array([0] + [i for i, s in enumerate(W.pal) if any(q in s for q in ("water", "mud", "wood", "granite", "log", "planks"))], np.uint16)
        W.put(sl, ~np.isin(W.v[sl], houd) & ((Z < z - 2) | (Y_ < y - 4)) & (Y_ < np.where(Z < z - 2, y + 2, y - 1)), AARDE, X, Y_, Z)
        W.put(sl, (W.v[sl] == 0) & (Y_ < y - 6), AARDE, X, Y_, Z)
    # gate hall
    W.vul(x - 4, y - 1, z - 10, x + 4, y - 1, z - 2, VLOER)
    W.vul(x - 4, y, z - 11, x + 4, y + 4, z - 3, WAND)
    W.vorm(x - 4, y, z - 10, x + 4, y + 3, z - 3, lambda a, b_, c: (np.abs(a - M) < 3.6) & (b_ - y < 2.2 + 1.8 * np.sqrt(np.clip(1 - ((a - M) / 3.8) ** 2, 0, 1))), None)
    W.vul(x, y, z - 4, x, y + 1, z - 1, None)
    for q in (-1, 1):
        W.vul(x + q, y, z - 2, x + q, y + 2, z - 1, WAND)
    W.vul(x, y + 2, z - 2, x, y + 3, z - 1, WAND)
    for k in range(2, 9):
        zet(x, y, z - k, "pink_carpet")
    zet(x - 3, y, z - 4, lantaarn())
    zet(x + 3, y, z - 4, "cauldron")                         # the bucket somebody always falls over
    for a in (-3, 3):
        zet(x + a, y, z - 8, "mud_bricks")
        zet(x + a, y + 1, z - 8, lantaarn())
    # stairs down in half steps, 3 wide; the ceiling follows
    for v2 in range(0, 2 * 18 + 3):
        v = 10 + v2 / 2
        t = min(1.0, max(0.0, (v - 10) / 18.0))
        fy = math.floor(y - 9 * t)
        W.vul(x - 1, fy, z - v, x + 1, fy + 3, z - v, None)
    B.helling(W, (M, y, Zv(10)), (M, f1, Zv(28)), 3.2, "mud_bricks", plaat("mud_brick"), dik=2)
    for v in (13, 19, 25):
        fy = math.floor(y - (v - 10) / 2)
        zet(x + 2, fy + 2, z - v, "mud_bricks")
        zet(x + 1, fy + 2, z - v, "wall_torch[facing=west]")
    # throne room
    tv = 38
    W.vorm(x - 11, f1, z - tv - 11, x + 11, f1 + 10, z - tv + 11, lambda a, b_, c: (((a - M) / 9.6) ** 2 + ((c - Zv(tv)) / 9.8) ** 2 < 1) & (((a - M) / 10.2) ** 2 + ((c - Zv(tv)) / 10.2) ** 2 + ((b_ - f1) / 9.4) ** 2 < 1), None)
    W.omw(M, Zv(tv), f1 - 1, [10.2], Mix(("mud_bricks", 4), ("packed_mud", 3), ("polished_granite", 1), seed=3))
    W.omw(M, Zv(tv), f1 - 1, [7.0], Mix(("packed_mud", 2), ("purple_terracotta", 1), seed=5), hol=1.0)
    for k in range(12):                                        # root ribs along the wall (never in front of a doorway)
        a = math.radians(15 + k * 30)
        if abs(math.cos(a)) < .3 or (math.sin(a) > .4 and math.cos(a) > .2):
            continue
        p = [(M + 9.6 * math.cos(a) * q, f1 + h, Zv(tv) + 9.8 * math.sin(a) * q) for q, h in ((1.02, -.5), (1.0, 3.2), (.84, 6.2), (.5, 8.4), (.1, 9.4))]
        W.buis(p, [.8, .7, .65, .6, .55], WORTEL)
    cx_, cz_ = x, z - tv
    W.vul(cx_, f1 + 6, cz_, cx_, f1 + 10, cz_, "oak_wood[axis=y]")
    for (a, c) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        zet(cx_ + a, f1 + 6, cz_ + c, "oak_wood[axis=y]")
        zet(cx_ + a, f1 + 5, cz_ + c, "lantern[hanging=true,waterlogged=false]")
    for a in (28, 152, 208, 332):                              # candles on stumps
        px, pz = M + 8.0 * math.cos(math.radians(a)), Zv(tv) + 8.0 * math.sin(math.radians(a))
        if W.leeg(px, f1, pz):
            zet(px, f1, pz, "mud_brick_wall")
            zet(px, f1 + 1, pz, lantaarn())
    # throne in the north on a step in half steps
    tz = z - tv - 6
    W.vul(x - 1, f1, tz - 1, x + 1, f1, tz + 1, "mud_bricks")
    W.vul(x - 1, f1, tz + 2, x + 1, f1, tz + 2, plaat("mud_brick"))
    W.vul(x, f1 + 1, tz - 1, x, f1 + 5, tz - 1, "polished_granite")
    for q in (-1, 1):
        W.vul(x + q, f1 + 1, tz - 1, x + q, f1 + 4, tz - 1, "mud_bricks")
        zet(x + q, f1 + 1, tz, "mud_brick_wall")
    zet(x, f1 + 6, tz - 1, "gold_block")
    zet(x, f1 + 1, tz, trap("polished_granite", "north"))
    for k in range(3, 9):
        zet(x, f1, tz + k, "pink_carpet")
    # the cup of mud on a plinth, west of the runner
    kx, kz = x - 3, z - tv
    W.vul(kx - 1, f1, kz - 1, kx + 1, f1, kz + 1, "polished_granite")
    zet(kx, f1 + 1, kz, "mud_bricks")
    zet(kx, f1 + 2, kz, "mud_brick_wall")
    for (a, c) in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
        zet(kx + a, f1 + 3, kz + c, "packed_mud")
    W.vul(kx - 1, f1 + 4, kz - 1, kx + 1, f1 + 4, kz + 1, "packed_mud")
    zet(kx, f1 + 4, kz, "mud")
    for c in (-2, 2):
        zet(kx, f1 + 4, kz + c, "mud_brick_wall")
    W.bord(kx + 2, f1, kz, ["GOUDEN", "KNABBELBEKER", "(van modder)", ""], rot=12, hout="dark_oak", kleur="pink")
    # feast table for three guests who never come
    for c in range(-3, 4):
        zet(x - 8, f1, z - tv + c, "dark_oak_slab[type=top,waterlogged=false]")
    for i, od in enumerate(("beer", "zwaan", "hert")):
        c = z - tv - 3 + i * 3
        zet(x - 8, f1 + 1, c, ("cake[bites=0]", "guhs:block_of_kaasknabbels", "cake[bites=0]")[i])
        if i != 1:
            zet(x - 6, f1, c, trap("spruce", "east"))
        wx = x - 8
        while W.leeg(wx - 1, f1 + 4, c) and wx > x - 12:
            wx -= 1
        V.banier(W, wx, f1 + 4, c, "east", od)
    # periscope to the tournament, in the east
    px, pz = x + 6, z - tv - 2
    top = _hoogte(px, pz)
    W.vul(px, f1 + 2, pz, px, top, pz, "cut_copper")
    zet(px, top + 1, pz, "cut_copper")
    zet(px, top + 1, pz + 1, "lightning_rod[facing=south,powered=false,waterlogged=false]")
    zet(px, f1 + 1, pz, "lightning_rod[facing=down,powered=false,waterlogged=false]")
    zet(px, f1, pz, plaat("spruce"))
    # passages on both sides of the throne to the sleeping holes and the pantry
    W.vul(x - 3, f1, z - 51, x + 3, f1 + 2, z - 46, None)
    W.vul(x - 3, f1 - 1, z - 51, x + 3, f1 - 1, z - 46, VLOER)
    W.vul(x - 1, f1, tz - 1, x + 1, f1, tz + 1, "mud_bricks")
    W.vul(x - 1, f1 + 1, tz - 1, x + 1, f1 + 4, tz - 1, "mud_bricks")
    zet(x, f1 + 5, tz - 1, "polished_granite")
    W.vorm(x - 3, f1, z - 75, x + 3, f1 + 3, z - 50, lambda a, b_, c: (np.abs(a - M) < 1.7) & (b_ - f1 < 2.0 + 1.0 * np.sqrt(np.clip(1 - ((a - M) / 1.8) ** 2, 0, 1))), None)
    W.vul(x - 1, f1 - 1, z - 73, x + 1, f1 - 1, z - 50, Mix(("packed_mud", 3), ("mud_bricks", 1), seed=2))
    for v, kl in ((54, "pink"), (58, "purple"), (62, "magenta")):
        W.bol(x - 2.4, f1 + 1.4, Zv(v), 1.9, None, ymin=f1)
        W.vul(x - 4, f1 - 1, z - v - 1, x - 2, f1 - 1, z - v + 1, "packed_mud")
        zet(x - 4, f1, z - v, "white_wool")
        zet(x - 3, f1, z - v, kl + "_wool")
        zet(x + 2, f1 + 1, z - v, "mud_bricks")
        zet(x + 1, f1 + 1, z - v, "wall_torch[facing=west]")
    W.bol(x + .5, f1 + 2.0, Zv(70), 5.4, None, ry=3.8, ymin=f1)
    W.omw(x + .5, Zv(70), f1 - 1, [5.4], "packed_mud")
    for (dx, dz, b_) in ((-3, -3, V.TON), (-4, -1, "guhs:block_of_kaasknabbels"), (-4, 0, "guhs:block_of_kaasknabbels"), (-3, 2, "hay_block[axis=x]"), (3, 3, V.TON),
                         (3, -3, "guhs:gatenkaas"), (-4, 1, V.TON), (4, 0, "pumpkin"), (4, 1, V.TON)):
        zet(x + dx, f1, z - 70 + dz, b_)
    zet(x - 4, f1 + 1, z - 70, "guhs:block_of_kaasknabbels")
    W.vul(x, f1 + 5, z - 70, x, f1 + 6, z - 70, "oak_wood[axis=y]")
    zet(x, f1 + 4, z - 70, "lantern[hanging=true,waterlogged=false]")
    # ramp to the jousting tunnel: from the south-east of the throne room, 5 east of the stairs, in half steps
    RX = x + 5
    W.vul(RX - 1, f1, z - 36, RX + 1, f1 + 2, z - 30, None)
    W.vul(RX - 1, f1 - 1, z - 36, RX + 1, f1 - 1, z - 30, VLOER)
    for v2 in range(0, 2 * 16):
        v = 30.5 - v2 / 2
        t = float(np.clip((30 - v) / 14.0, 0, 1))
        fy = math.floor(f1 - 7 * t)
        W.vul(RX - 1, fy, z - v, RX + 1, fy + 3, z - v, None)
    B.helling(W, (RX + .5, f1, Zv(30)), (RX + .5, f2, Zv(16)), 3.0, "packed_mud", plaat("mud_brick"), dik=1)
    W.vul(RX - 1, f2 - 1, z - 16, RX + 1, f2 - 1, z - 12, "packed_mud")
    W.vul(RX - 1, f2, z - 16, RX + 1, f2 + 2, z - 12, None)
    zet(RX + 2, f1 - 1, z - 24, "mud_bricks")
    zet(RX + 1, f1 - 1, z - 24, "wall_torch[facing=west]")
    # jousting tunnel with the tilt and the bench for the public
    W.vorm(x - 6, f2, z - 14, x + 6, f2 + 5, z + 12, lambda a, b_, c: (np.abs(a - M) < 5.4) & (b_ - f2 < 1.8 + 3.4 * np.sqrt(np.clip(1 - ((a - M) / 5.6) ** 2, 0, 1))) & (c > z - 14) & (c < z + 12), None)
    W.vul(x - 5, f2 - 1, z - 14, x + 5, f2 - 1, z + 12, Mix(("packed_mud", 4), ("coarse_dirt", 2), ("mud_bricks", 1), seed=3))
    for c in range(z - 9, z + 8):
        zet(x, f2, c, "pink_wool" if (c // 2) % 2 else "purple_wool")
    for c in range(z - 11, z + 11):
        if c % 6:
            zet(x - 5, f2, c, plaat("mud_brick"))
    for c in range(z - 10, z + 11, 5):
        for a in (-3, 3):
            zet(x + a, f2 + 5, c, "oak_wood[axis=y]")
            zet(x + a, f2 + 4, c, "lantern[hanging=true,waterlogged=false]")
    # fresh tunnel straight at the tournament
    W.buis([(M, f2 + 1.6, z + 11), (M, f2 + 1.5, z + 20)], [1.8, 1.7], None)
    W.vul(x - 1, f2 - 1, z + 11, x + 1, f2 - 1, z + 20, "packed_mud")
    W.vul(x - 1, f2, z + 11, x + 1, f2 + 1, z + 20, None)
    zet(x, f2, z + 20, "coarse_dirt")
    zet(x + 1, f2, z + 20, lantaarn())
    zet(x - 1, f2, z + 19, plaat("mud_brick"))


def molshopen():
    """The trail of mole hills from the field at 4890, -366 to the castle: [(x, z, flag?)]; every fifth carries a tiny flag."""
    p0, p1 = np.array([4948.0, -372.0]), np.array([5030.0, -474.0])
    out = []
    for k in range(16):
        q = p0 + (p1 - p0) * (k / 15)
        off = 5 * math.sin(k * 1.7)
        out.append((int(q[0] + off), int(q[1] + off * .6), k % 5 == 4))
    return out


def spoor(W, top):
    """Builds the trail; top(x, z) = first air y of the land (world slice)."""
    for (px, pz, vl) in molshopen():
        g = int(top(px, pz))
        W.bol(px + .5, g - .3, pz + .5, 1.5, HOOP, ry=1.2)
        if vl:
            q = g + 1
            while not W.leeg(px, q, pz) and q < g + 4:
                q += 1
            vlagje(W, px, q, pz)


def bouw(W, x=PLEK[0], y=PLEK[1], z=PLEK[2], log=None):
    buiten(W, x, y, z)
    binnen(W, x, y, z)
    V.zet_ankers(W, ankers(x, y, z))


def ankers(x=PLEK[0], y=PLEK[1], z=PLEK[2]):
    R = {"z8_mol_deur": (0, 0, 4), "z8_mol_bel": (3, 0, 4), "z8_mol_hal": (0, 0, -6), "z8_mol_zaal": (2, -9, -37), "z8_graafgraaf": (2, -9, -42), "z8_kluit": (-6, -9, -38),
         "z8_donker": (5, -9, -39), "z8_rechtdoor": (0, -16, 18), "z8_molgang": (0, -16, 15), "z8_mol_slaap": (0, -9, -56), "z8_mol_voorraad": (0, -9, -70),
         "z8_mol_steekspel": (3, -16, 0)}
    A = {k: (x + a, y + b, z + c) for k, (a, b, c) in R.items()}
    A["anker_z8_mol_troon"] = (x, y - 8, z - 44)
    A["anker_z8_mol_touw"] = (x + 3, y + 1, z + 1)
    return A


_CAM = [((17, 14, 31), (3.6, 3.2, -3), 56), ((-30, 8, 44), (0, 5, 0), 62), ((0, 1.6, 8), (0, 3, 0), 80), ((0, 1.6, -4), (0, -2, -14), 90), ((1, -7.2, -30), (0, -5, -41), 95), ((5, -7, -42), (-3, -7, -34), 95),
        ((1, -7.4, -51), (-1, -8, -60), 90), ((4, -14.4, -12), (-2, -15, 4), 95), ((2, -14.4, 9), (0, -15, 20), 90)]
