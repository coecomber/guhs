"""Tale 04 Guhbin Hood: the tree camp (four giant trees with platforms, furnished huts, rope bridges, a cable), the mountain of stolen
food on the ground (as high as a tree, you can walk to the top), archery range, campfire, geefmand. Ground Y = 64; platforms 77.
See g3hulp.py for the contract.
"""
import sys

from g3hulp import *  # noqa: F401,F403
import g3hulp as G

MIDDEN = (5806, 103, -1143)
STRAAL = 38
DOOS = (-39, -39, 40, 40, -4, 48)
ankers, beweging = {}, []
P = 77
BOMEN = [(0.5, -2.5, 33, 4.4, 12), (-20.5, 5.5, 28, 3.6, 9), (20.5, 2.5, 30, 3.8, 9.5), (4.5, -22.5, 29, 3.6, 9)]
STAMM = Mix(("spruce_wood[axis=y]", 34), ("oak_wood[axis=y]", 34), ("dark_oak_wood[axis=y]", 8), ("moss_block", 12), ("jungle_wood[axis=y]", 12), seed=3, vlek=4)
GL = Mix((BLAD("oak"), 46), (BLAD("birch"), 18), (BLAD("jungle"), 16), (BLAD("flowering_azalea"), 4), (BLAD("azalea"), 8), (BLAD("dark_oak"), 8), seed=2, vlek=8)
VLOER = Mix(("spruce_planks", 4), ("dark_oak_planks", 1), seed=3)
WAND = Mix(("spruce_planks", 60), ("stripped_spruce_log[axis=y]", 16), ("oak_planks", 16), seed=3)
ETEN = Mix(("guhs:block_of_kaasknabbels", 4), ("guhs:gatenkaas", 3), ("hay_block[axis=y]", 2), ("pumpkin", 1.6), ("melon", 1.6), ("honeycomb_block", 1.2), ("guhs:belegen_kaas_stenen", 1),
           ("dried_kelp_block", .5), ("guhs:kaaskorst", .8), seed=4)
KOPER = ("oxidized_cut_copper", "oxidized_cut_copper")


def terrein(X, Z, h, water, x, y, z, straal=STRAAL):
    return G.vlak(X, Z, h, water, x, y, z, straal)


def plateau(V, k):
    x, z, h, r, kr = BOMEN[k]
    R = 9.4 if k == 0 else 7.6
    V.omw(x, z, P - 1, [R], VLOER)
    V.omw(x, z, P - 2, [R - .8], "dark_oak_planks", hol=1.6)
    n = 10 if k == 0 else 8
    for q in range(n):
        a = (q + .5) / n * 2 * PI
        V.balk((x + math.cos(a) * (R - 1), P - 2, z + math.sin(a) * (R - 1)), (x + math.cos(a) * (r * .8), P - 2 - R * .7, z + math.sin(a) * (r * .8)), .5, (72, 50, 30))
    G.hek_ring(V, x, z, R, P, "dark_oak_fence")
    for q in range(6):
        a = q / 6 * 2 * PI + .3
        c = (math.floor(x + math.cos(a) * (R - .5)), math.floor(z + math.sin(a) * (R - .5)))
        if "fence" in V.get(c[0], P, c[1]):
            V.zet(c[0], P + 1, c[1], lantaarn())
    return R


def hut(V, k, g, r=3.7, rol="woon"):
    """Furnished hut on the rim of platform k, outward in direction g (degrees); the door looks at the trunk."""
    x, z, h, rs, kr = BOMEN[k]
    R = 9.4 if k == 0 else 7.6
    a = math.radians(g)
    cx, cz = x + math.cos(a) * (R + .6), z + math.sin(a) * (R + .6)
    cx, cz = math.floor(cx) + .5, math.floor(cz) + .5
    V.omw(cx, cz, P - 1, [r + .5], VLOER)
    V.omw(cx, cz, P - 2, [r - .4], "dark_oak_planks")
    for q in (-1, 1):
        b = a + q * .5
        V.balk((cx + math.cos(b) * 2, P - 3, cz + math.sin(b) * 2), (x + math.cos(a) * rs * .7, P - 9, z + math.sin(a) * rs * .7), .5, (72, 50, 30))
    V.omw(cx, cz, P, [r] * 4, None)
    V.omw(cx, cz, P, [r] * 4, WAND, hol=1.05)
    for q in range(8):
        b = q * PI / 4 + PI / 8
        V.vul(cx + math.cos(b) * (r - .3), P, cz + math.sin(b) * (r - .3), cx + math.cos(b) * (r - .3), P + 3, cz + math.sin(b) * (r - .3), "dark_oak_log[axis=y]")
    V.omw(cx, cz, P + 3, [r], "stripped_dark_oak_log[axis=x]", hol=1.05)
    dak = ("guhs:dakpan_mint", "guhs:dakpan_mint_trap") if k % 2 == 0 else ("dark_oak_planks", "dark_oak")
    G.rond_dak(V, cx, cz, P + 4, [r + 1.2] + F.dakprof(r + .6, 6, 1.05), dak[0], dak[1], hol=1.5)
    # door towards the trunk
    dx, dz = -math.cos(a), -math.sin(a)
    f = ("east" if dx > 0 else "west") if abs(dx) > abs(dz) else ("south" if dz > 0 else "north")
    ux, uz = RICHT[f]
    for d in range(1, 7):
        for yy in range(P, P + 3):
            q = (math.floor(cx) + ux * d, math.floor(cz) + uz * d)
            s = V.get(q[0], yy, q[1])
            if "wood" not in s and "moss" not in s:
                V.zet(q[0], yy, q[1], None)
        V.zet(math.floor(cx) + ux * d, P - 1, math.floor(cz) + uz * d, VLOER) if d < 6 and V.leeg(math.floor(cx) + ux * d, P - 1, math.floor(cz) + uz * d) else None
    di = int(r)
    N.deur(V, math.floor(cx) + ux * di, P, math.floor(cz) + uz * di, TEGEN[f], "spruce")
    V.zet(math.floor(cx) + ux * di, P + 2, math.floor(cz) + uz * di, "dark_oak_planks")
    # windows on the other three sides
    for w in RICHT:
        if w != f:
            V.zet(math.floor(cx) + RICHT[w][0] * di, P + 1, math.floor(cz) + RICHT[w][1] * di, "glass_pane")
    # furniture
    X, Z = math.floor(cx), math.floor(cz)
    bx, bz = -ux, -uz                                        # away from the door
    sx, sz = RICHT[N.LOOP[f]]
    if rol == "slaap":
        N.bed(V, X + sx, P, Z + sz, TEGEN[f], "green")
        N.bed(V, X - sx, P, Z - sz, TEGEN[f], "lime")
        N.zet_meubel(V, X + bx, P, Z + bz, "lantern+barrel")
        N.zet_meubel(V, X + sx * 2, P, Z + sz * 2, VAT)
    elif rol == "kok":
        for q, sp in ((-2, "smoker[facing=south,lit=true]"), (2, VAT)):
            N.zet_meubel(V, X + sx * q, P, Z + sz * q, sp, f)
        N.zet_meubel(V, X + bx * 2, P, Z + bz * 2, "cake[bites=0]+spruce_planks")
        N.zet_meubel(V, X + bx + sx, P, Z + bz + sz, "cake[bites=3]+barrel")
        N.zet_meubel(V, X + bx - sx, P, Z + bz - sz, "guhs:block_of_kaasknabbels")
    elif rol == "wapen":
        for q, sp in ((-2, "fletching_table"), (2, "smithing_table")):
            N.zet_meubel(V, X + sx * q, P, Z + sz * q, sp, f)
        N.zet_meubel(V, X + bx * 2, P, Z + bz * 2, "target")
        N.zet_meubel(V, X + bx + sx, P, Z + bz + sz, "lantern+barrel")
    else:
        V.zet(X, P, Z, plaat("spruce", "top"))
        V.zet(X, P + 1, Z, KANDEL)
        N.zet_meubel(V, X + sx * 2, P, Z + sz * 2, "bookshelf")
        N.zet_meubel(V, X + bx * 2, P, Z + bz * 2, "lantern+barrel")
        V.zet(X + bx, P, Z + bz, trap("spruce", TEGEN[f]))
        N.zet_meubel(V, X - sx * 2, P, Z - sz * 2, "guhs:gatenkaas")
    G.lamp_hang(V, X, P + 4, Z) if rol != "woon" else None
    return X, Z


def brug(V, a, b):
    """Rope bridge between two platforms: level heads, sags one block in half steps, fence railings, open in both railings."""
    xa, za, _, _, _ = BOMEN[a]
    xb, zb, _, _, _ = BOMEN[b]
    ra, rb = (9.4 if a == 0 else 7.6), (9.4 if b == 0 else 7.6)
    d = np.array([xb - xa, zb - za])
    L = np.linalg.norm(d)
    u = d / L
    n = np.array([-u[1], u[0]])
    p0, p1 = np.array([xa, za]) + u * (ra - 1.4), np.array([xb, zb]) - u * (rb - 1.4)
    L2 = np.linalg.norm(p1 - p0)
    bx = V.box(min(p0[0], p1[0]) - 4, P - 4, min(p0[1], p1[1]) - 4, max(p0[0], p1[0]) + 4, P + 4, max(p0[1], p1[1]) + 4)
    sl, X, YY, Z = bx
    t = ((X + .5 - p0[0]) * u[0] + (Z + .5 - p0[1]) * u[1])
    s = (X + .5 - p0[0]) * n[0] + (Z + .5 - p0[1]) * n[1]
    q = np.clip(t / L2, 0, 1)
    hh = P - np.where((q > .2) & (q < .8), .5, 0)
    op = (t >= -1.2) & (t <= L2 + 1.2) & (np.abs(s) <= 1.5)
    V.put(sl, op & (YY >= hh) & (YY < P + 3), None, X, YY, Z)
    mid = (t > .9) & (t < L2 - .9)
    vol = np.floor(hh)
    V.put(sl, op & mid & (YY == vol) & (hh - vol > .25), plaat("spruce"), X, YY, Z)
    V.put(sl, op & mid & (YY == vol - 1), Mix(("spruce_planks", 3), ("stripped_spruce_log[axis=x]", 1), seed=2), X, YY, Z)
    rand = mid & (np.abs(s) > 1.5) & (np.abs(s) <= 2.6)
    V.put(sl, rand & (YY == np.ceil(hh) - 1), "stripped_dark_oak_log[axis=x]", X, YY, Z, keep=True)
    V.put(sl, rand & (YY == np.ceil(hh)), "spruce_fence", X, YY, Z, keep=True)


def opgang(V):
    x, z, h, r, kr = BOMEN[0]
    N.ring_trap(V, x, z, 5.6, 7.8, Y, P, 70, 395, "spruce_planks", plaat("spruce"), buiten="spruce_fence")
    N.gat_rand(V, x, z, 5.6, P, 322, 385, "dark_oak_fence")
    b = V.box(x - 9, P, z - 9, x + 9, P, z + 9)
    # posts under the stairs
    for g in range(130, 390, 40):
        a = math.radians(g)
        px, pz = x + math.cos(a) * 7.2, z + math.sin(a) * 7.2
        yy = int(Y + (g - 70) / 325 * 13)
        for q in range(yy - 2, Y - 1, -1):
            if V.leeg(px, q, pz):
                V.zet(px, q, pz, "stripped_dark_oak_log[axis=y]")


def berg(V, x, z):
    """Mountain of food: three steps you can run up, heaps in between."""
    V.omw(x, z, Y - 1, [8.6], "spruce_planks")
    V.omw(x, z, Y, [6.4] * 4, ETEN)
    V.omw(x, z, Y + 4, [4.5] * 4, ETEN)
    V.omw(x, z, Y + 8, [2.7] * 4, ETEN)
    for y0, r in ((Y, 6.4), (Y + 4, 4.5)):
        for k in range(26):
            a = k * 2.4
            q = r + .2
            for yy in range(3):
                if hash3(k, yy, r, 3) > .25 + yy * .3:
                    V.zet(x + q * math.cos(a), y0 + yy, z + q * math.sin(a), ETEN, keep=True)
    mt, pl = "guhs:gatenkaas_stenen", "guhs:gatenkaas_stenen_plaat[type=bottom,waterlogged=false]"
    N.ring_trap(V, x, z, 6.5, 8.3, Y, Y + 4, 100, 180, mt, pl, onder=Y)
    N.ring_trap(V, x, z, 4.6, 6.4, Y + 4, Y + 8, 195, 305, mt, pl, onder=Y + 4)
    N.ring_trap(V, x, z, 2.8, 4.5, Y + 8, Y + 12, 320, 490, mt, pl, onder=Y + 8)
    # a solid landing between the flights
    for (yy, r0, r1, g0, g1) in ((Y + 4, 4.5, 8.3, 178, 198), (Y + 8, 2.7, 6.4, 303, 322), (Y + 12, 0, 4.5, 486, 500)):
        bb = V.box(x - 9, yy - 1, z - 9, x + 9, yy + 2, z + 9)
        sl, X, YY, Z = bb
        d = np.hypot(X + .5 - x, Z + .5 - z)
        g = (np.degrees(np.arctan2(Z + .5 - z, X + .5 - x)) - g0) % 360
        m = (d >= r0) & (d <= r1) & (g <= g1 - g0)
        V.put(sl, m & (YY == yy - 1), mt, X, YY, Z)
        V.put(sl, m & (YY >= yy), None, X, YY, Z)
    bb = V.box(x - 10, Y, z - 10, x + 10, Y + 12, z + 10)     # under the steps it is food again
    sl, X, YY, Z = bb
    vv = V.v[sl]
    kaas = V.id("guhs:gatenkaas_stenen")
    vol = vv != 0
    m = (vv == kaas)
    m[:, :-1] &= vol[:, 1:]
    V.put(sl, m, ETEN, X, YY, Z)
    X, Z = math.floor(x), math.floor(z)
    V.zet(X, Y + 12, Z, None)
    V.zet(X - 1, Y + 12, Z, "guhs:guh_taart[bites=0]")
    V.zet(X, Y + 12, Z - 2, "cake[bites=0]")
    V.zet(X - 1, Y + 12, Z - 1, lantaarn())
    for (a, c, yy, s) in ((4, -3, 4, "cake[bites=1]"), (-3, -4, 4, "guhs:guh_taart[bites=0]"), (3, 4, 4, "cake[bites=0]"), (-1, 3, 8, "cake[bites=2]")):
        if V.leeg(X + a, Y + yy, Z + c) and not V.leeg(X + a, Y + yy - 1, Z + c):
            V.zet(X + a, Y + yy, Z + c, s)
    anker(V, "guhbin_berg", X, Y + 12, Z, 180, "boven op de voedselberg")
    anker(V, "guhbin_strook_buiten", X, Y + 12, Z, 0, "strookje: boven op de voedselberg")


def baan(V):
    """Archery range: four targets in the north, shooters in the south; Broeder Tukje sleeps in front of the second target."""
    for k in range(4):
        a, c = -25 + k * 5, 17 - (k == 0) * -1
        V.vul(a, Y, c, a, Y + 2, c, "hay_block[axis=x]")
        V.zet(a, Y + 1, c, "target")
        V.zet(a, Y + 2, c, "hay_block[axis=x]")
        V.zet(a - 1, Y, c, "spruce_fence")
        V.zet(a + 1, Y, c, "spruce_fence")
    V.vul(-22, Y - 1, 30, -8, Y - 1, 31, VLOER)
    for k in range(4):
        V.zet(-21 + k * 4, Y, 29, "spruce_fence")
        V.zet(-19 + k * 4, Y, 29, "spruce_fence") if k < 3 else None
    for k in range(13):
        V.zet(-21 + k, Y, 29, "spruce_fence")
    V.zet(-16, Y, 29, "spruce_fence_gate[facing=north,in_wall=false,open=true,powered=false]")
    V.bord(-7, Y, 30, ["APPELSCHIETEN", "Tukje slaapt", "dus ssst", "(raken mag)"], rot=1)
    V.omw(-14.5, 21.5, Y - 1, [1.6], "moss_block")
    V.zet(-17, Y, 21, "red_mushroom") if False else None
    anker(V, "guhbin_tukje", -15, Y, 21, 0, "Broeder Tukje slaapt met de appel op zijn hoofd")
    anker(V, "guhbin_appelschot", -15, Y, 30, 180, "schietplek voor de appel (recht naar het noorden)")
    for k in range(4):
        anker(V, "guhbin_schijf_%d" % (k + 1), -25 + k * 5, Y, 19, 180, "voor schijf %d" % (k + 1))
    beweeg(V, "appel op Tukjes hoofd", -15, Y + 1, 21, noot="pijl raakt appel: meld z9:appelschot")


def kamp(V):
    x, z = 1, 17
    V.vorm(x - 7, Y - 1, z - 7, x + 7, Y - 1, z + 7, lambda X, Q, Z: np.hypot(X - x - .5, Z - z - .5) < 5.2 + .6 * vnoise(X, Z, 4, 3), Mix(("coarse_dirt", 2), ("packed_mud", 2), ("gravel", 1), seed=3))
    N.kampvuur(V, x, Y, z)
    # Guhbin's table with loot, Kleine Jan's log, a washing line
    V.vul(x + 5, Y, z + 7, x + 7, Y, z + 7, plaat("spruce", "top"))
    V.zet(x + 5, Y + 1, z + 7, "cake[bites=0]")
    V.zet(x + 7, Y + 1, z + 7, "guhs:gatenkaas")
    V.vul(x - 8, Y, z - 4, x - 5, Y, z - 4, "stripped_spruce_log[axis=x]")
    for (a, c, sp) in ((6, 9, VAT), (7, 9, VAT), (7, 10, "guhs:block_of_kaasknabbels"), (-7, 3, VAT), (-7, 4, "hay_block[axis=x]")):
        V.zet(x + a, Y, z + c, sp)
    V.zet(x + 6, Y + 1, z + 9, VAT)
    # the basket for giving
    gx, gz = 7, 30
    V.zet(gx, Y, gz, "composter[level=8]")
    for (a, c, f) in ((-1, 0, "west"), (1, 0, "east"), (0, -1, "north"), (0, 1, "south")):
        V.zet(gx + a, Y, gz + c, luik("spruce", f))
    V.bord(gx + 2, Y, gz + 1, ["GEEFMAND", "neem iets.", "ALSJEBLIEFT.", ""], rot=15)
    V.bord(-9, Y, 12, ["NIEMAND IS", "HIER MAGER", "(we zoeken", "nog)"], rot=14)
    anker(V, "guhbin_vuur", x, Y, z + 2, 180, "kampvuur van de bende")
    anker(V, "guhbin_guhbin", x + 4, Y, z + 4, 45, "Guhbin Hood")
    anker(V, "guhbin_kleinejan", x - 6, Y, z - 1, 300, "Kleine Jan (4,2 hoog, buiten)")
    anker(V, "guhbin_geefmand", gx - 1 - 1, Y, gz, 270, "voor de geefmand")
    anker(V, "guhbin_strook_binnen", gx, Y, gz + 2, 180, "strookje: onder de geefmand")
    anker(V, "guhbin_bende_1", x - 1, Y, z - 4, 0, "bendelid")
    anker(V, "guhbin_bende_2", x + 4, Y, z - 2, 60, "bendelid")


def bouw(W, x, y, z):
    V = G.start(sys.modules[__name__], W, x, y, z)
    G.pad(V, [(4, 36), (3, 26), (1, 18), (1, 9)], 3)
    G.pad(V, [(1, 18), (-8, 26), (-15, 30)], 2)
    G.pad(V, [(3, 26), (10, 28), (14, 30)], 2)
    for k, (bx, bz, h, r, kr) in enumerate(BOMEN):
        F.reuzenboom(V, bx, bz, Y, h, r, kruin=kr, seed=20 + k, takken=5 if k == 0 else 4, stamm=STAMM, blad=GL, krom=1.2, wortels=6)
    for k, (bx, bz, h, r, kr) in enumerate(BOMEN):     # leaves and branches never in the living space of the platforms
        V.vorm(bx - 12, P, bz - 12, bx + 12, P + 4, bz + 12, lambda X, Q, Z: (np.hypot(X - bx, Z - bz) < 11) & (np.hypot(X - bx, Z - bz) > r * .95), None, alleen=[i for i, s in enumerate(V.pal) if "leaves" in s])
    for k in range(4):
        plateau(V, k)
    opgang(V)
    hut(V, 0, 250, 3.9, "woon")
    hut(V, 0, 330 - 30, 3.4, "slaap") if False else None
    hut(V, 1, 180, 3.6, "kok")
    hut(V, 1, 100, 3.4, "slaap")
    hut(V, 2, 0, 3.6, "wapen")
    hut(V, 2, 285, 3.4, "slaap")
    hut(V, 3, 200, 3.4, "woon")
    for k in (1, 2, 3):
        brug(V, 0, k)
    berg(V, 17.5, 21.5)
    baan(V)
    kamp(V)
    # cable from the east platform down to the range side (slice spelen9 / beweging has zip lines)
    ex, ez = math.floor(BOMEN[2][0]), math.floor(BOMEN[2][1])
    wx, wz = math.floor(BOMEN[1][0]), math.floor(BOMEN[1][1])
    beweeg(V, "kabelbaan", ex - 4, P + 3, ez + 5, naar=(wx + 5 + 0, P + 2 - Y, wz + 4), noot="van het oostplateau naar het westplateau boven het kamp langs; mandje met guh")
    anker(V, "guhbin_kabel_oost", ex - 1, P, ez + 5, 90, "start kabelbaan")
    anker(V, "guhbin_kabel_west", wx + 4, P, wz + 3, 270, "eind kabelbaan")
    # beehives on the platforms
    for k, (a, c, f) in enumerate(((ex + 4, ez + 5, "west"), (wx - 3, wz - 5, "south"), (math.floor(BOMEN[3][0]) + 4, math.floor(BOMEN[3][1]) - 4, "south"))):
        if V.leeg(a, P, c):
            V.zet(a, P, c, "spruce_planks")
            V.zet(a, P + 1, c, "beehive[facing=%s,honey_level=5]" % f)
        q = RICHT[f]
        anker(V, "guhbin_korf_%d" % (k + 1), a + q[0], P, c + q[1], 0, "bijenkorf (imkeren 64)")
    # food on the platforms
    rng = np.random.RandomState(4)
    for k, (bx, bz, h, r, kr) in enumerate(BOMEN):
        for q in range(7):
            a = rng.uniform(0, 6.28)
            rr = (9.4 if k == 0 else 7.6) - 1.7
            c = (math.floor(bx + rr * math.cos(a)), math.floor(bz + rr * math.sin(a)))
            vrij = all(V.leeg(c[0] + i, P, c[1] + j) for i in (-1, 0, 1) for j in (-1, 0, 1))
            if vrij and V.get(c[0], P - 1, c[1]).endswith("planks"):
                V.zet(c[0], P, c[1], (VAT, "guhs:gatenkaas", "guhs:block_of_kaasknabbels", "pumpkin")[q % 4])
    anker(V, "guhbin", 2, Y, 12, 180, "in het boomkamp")
    anker(V, "guhbin_plateau", 2, P, 4, 180, "middelste plateau")
    anker(V, "guhbin_plateau_west", wx + 3, P, wz - 4, 180, "westplateau")
    anker(V, "guhbin_plateau_oost", ex - 4, P, ez - 2, 180, "oostplateau")
    anker(V, "guhbin_plateau_noord", math.floor(BOMEN[3][0]) + 4, P, math.floor(BOMEN[3][1]) + 3, 180, "noordplateau")
    G.decor(V, "04", STRAAL, [("boomkruin links", -10, 42, 18), ("boomkruin rechts", 7, 45, 20)], (6, 25))
    for (a, c, s, h, r) in ((-30, -14, "oak", 8, 3.6), (28, -18, "birch", 8, 3.2), (-14, -28, "oak", 8, 3.6), (30, 12, "oak", 7, 3.2), (-30, 12, "birch", 7, 3)):
        if math.hypot(a, c) + r < STRAAL - 1:
            G.boom(V, a, c, s, h, r)
    V.vul(-2, Y, 2, -2, Y + 1, 2, "moss_block", keep=True)            # (a pit between two roots)
    G.opruimen(V, STRAAL + 1)
    G.bloemen(V, 120, 8, 36, vrij=[(17.5, 21.5, 10), (1, 17, 7), (-15, 24, 5)])


if __name__ == "__main__":
    G.hoofd(sys.modules[__name__], [(4, 64, 35)], [
        ("04_buiten", (20, 88, 58), (0, 78, 2), 62),
        ("04_plateau", (2.5, 80.4, 4.5), (-18, 77, 4), 84),
        ("04_boven", (8, 110, 30), (0, 77, -4), 62),
        ("04_hut", (-2.5, 78.9, -9.8), (-4, 78, -14), 95, dict(binnen=True)),
        ("04_berg", (6, 70, 34), (17, 70, 20), 70),
        ("04_baan", (-10, 68, 35), (-17, 65, 16), 76)])
