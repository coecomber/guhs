"""Tale 11 Alice in Guhland: rabbit hole under the giant tree (slow-fall shaft of 27), the big-and-small room with the giant table, the
underground garden and the stairs back up (inside a giant mushroom), tea party with the teapot house, giant chess board (squares of 4,
puzzle pieces are entities), rose hedge, lawn kept free for croquet. Ground Y = 64; underground floor K = 37. See g3hulp.py.
"""
import sys

from g3hulp import *  # noqa: F401,F403
import g3hulp as G

MIDDEN = (6166, 95, -1241)
STRAAL = 46
DOOS = (-47, -47, 48, 48, -32, 36)
ankers, beweging = {}, []
K = 37
HX, HZ = -14, -6                       # middle of the shaft
BX, BZ = -24.5, -20.5                  # tree
SX, SZ, S = 18, 8, 4                   # chess board
TX, TZ = -21, 18                       # tea table
PX, PZ = -33.5, 5.5                    # teapot house
RX1, RX2, RZ1, RZ2, RH = -4, 25, -22, -6, 22
MX, MZ = 32, -21                       # mushroom with the stairs up
AARDE = Mix(("dirt", 6), ("coarse_dirt", 2), ("rooted_dirt", 2), ("packed_mud", 1), seed=3, vlek=4)
ST = Mix(("oak_wood[axis=y]", 5), ("spruce_wood[axis=y]", 3), ("moss_block", 1), ("stripped_oak_wood[axis=y]", .6), seed=4, vlek=4)
AL = "[down=true,east=true,north=true,south=true,up=true,west=true]"


def behang(V):
    return lambda X, Q, Z: np.where(((X + Z) % 4) < 2, V.id("guhs:pleister_boter"), V.id("guhs:pleister_perzik")).astype(np.uint16)


def ruit(V):
    return lambda X, Q, Z: np.where((np.floor(X / 2) + np.floor(Z / 2)) % 2 == 0, V.id("white_concrete"), V.id("guhs:pastelbaksteen_framboos")).astype(np.uint16)


def terrein(X, Z, h, water, x, y, z, straal=STRAAL):
    return G.vlak(X, Z, h, water, x, y, z, straal)


# ------------------------------------------------------------------------------------------------ tree, hole, shaft
def midden(yy):
    """Middle of the shaft at height yy (it winds a little)."""
    return HX + .5 + 1.2 * math.sin((Y - yy) / 27 * 5), HZ + .5


def hol(V):
    F.reuzenboom(V, BX, BZ, Y, 24, 4.6, kruin=12, seed=12, takken=6, stamm=ST, blad=Mix((BLAD("oak"), 5), (BLAD("azalea"), 2), (BLAD("flowering_azalea"), 2), (BLAD("cherry"), 1.4), seed=3, vlek=7), krom=2.4)
    # mound with a round wooden mouth towards the south
    V.bol(HX + .5, Y - 1, HZ + .5, 8.4, GRAS, ry=7.0, rz=8.2, ymin=Y)
    V.bol(HX + .5, Y - 1.5, HZ + .5, 7.8, AARDE, ry=6.4, rz=7.6, ymin=Y)
    V.omw(HX + .5, HZ + .5, Y, [5.4, 5.4, 5.2, 4.6, 3.6], None)
    b = V.box(HX - 6, Y, HZ + 3, HX + 7, Y + 6, HZ + 10)
    sl, X, YY, Z = b
    d = np.hypot(X - HX, YY + .5 - (Y + 1.9))
    V.put(sl, (d < 4.3) & (Z >= HZ + 6) & (Z <= HZ + 8), Mix(("stripped_spruce_wood[axis=z]", 3), ("spruce_wood[axis=z]", 2), seed=3), X, YY, Z)
    V.put(sl, (d < 5.2) & (d >= 4.3) & (Z == HZ + 7), Mix(("mossy_cobblestone", 2), ("cobblestone", 2), ("moss_block", 1), seed=3), X, YY, Z)
    V.put(sl, d < 3.0, None, X, YY, Z)
    V.vul(HX - 2, Y - 1, HZ + 4, HX + 2, Y - 1, HZ + 9, "packed_mud")
    # shaft
    for yy in range(Y - 2, K - 2, -1):
        cx, cz = midden(yy)
        V.omw(cx, cz, yy, [5.7 + (1.4 if yy < K + 6 else 0)], AARDE)
    for yy in range(Y - 1, K - 1, -1):
        cx, cz = midden(yy)
        V.omw(cx, cz, yy, [4.2 + (1.4 if yy < K + 6 else 0)], None)
    V.vorm(HX - 6, Y - 1, HZ - 6, HX + 7, Y - 1, HZ + 7, lambda A_, Q, C: (np.hypot(A_ - HX - .5, C - HZ - .5) < 5.5) & (np.hypot(A_ - HX - .5, C - HZ - .5) > 3.4), "packed_mud")
    V.vul(HX - 2, Y - 1, HZ + 4, HX + 2, Y - 1, HZ + 5, "packed_mud")
    V.bord(HX - 3, Y, HZ + 9, ["NIET", "VALLEN", "(vallen mag", "wel)"], rot=0)
    # things on the walls of the shaft
    spul = ("bookshelf", VAT, "guhs:gatenkaas", "chiseled_bookshelf[facing=south,slot_0_occupied=true,slot_1_occupied=true,slot_2_occupied=false,slot_3_occupied=true,slot_4_occupied=true,slot_5_occupied=true]",
            "bookshelf", "guhs:block_of_kaasknabbels", "jack_o_lantern[facing=south]", "guhs:guhklok[facing=south,signaal=false,snoet=slaapt]")
    for k in range(34):
        yy = Y - 4 - int(k * .66)
        cx, cz = midden(yy)
        a = k * 2.4
        rr = 3.9 + (1.4 if yy < K + 6 else 0)
        x, z = cx + rr * math.cos(a), cz + rr * math.sin(a)
        f = ("west" if math.cos(a) > 0 else "east") if abs(math.cos(a)) > abs(math.sin(a)) else ("north" if math.sin(a) > 0 else "south")
        V.zet(x, yy, z, spul[k % 8].replace("facing=south", "facing=" + f))
        if k % 3 == 0 and k % 8 != 6 and V.leeg(x, yy + 1, z):
            V.zet(x, yy + 1, z, lantaarn())
        if k % 3 == 1 and V.leeg(x, yy + 1, z):
            V.zet(x, yy + 1, z, ("cake[bites=0]", "guhs:theepotje[facing=%s]" % f, "flower_pot")[k % 9 // 3])
    # soft landing: bouncy cushions
    cx, cz = midden(K)
    V.vorm(cx - 6, K - 1, cz - 6, cx + 6, K - 1, cz + 6, lambda A_, Q, C: np.hypot(A_ - cx, C - cz) < 5.6, "guhs:pastelbaksteen_vanille")
    V.vorm(cx - 6, K - 2, cz - 6, cx + 6, K - 2, cz + 6, lambda A_, Q, C: np.hypot(A_ - cx, C - cz) < 5.6, "stone")
    b = V.box(cx - 5, K - 1, cz - 5, cx + 5, K - 1, cz + 5)
    sl, X, YY, Z = b
    m = np.hypot(X + .5 - cx, Z + .5 - cz) < 4.6
    ids = np.array([V.id("guhs:stuiterkussen_" + q) for q in ("roze", "lavendel", "boter", "aqua", "perzik", "wolkje")], np.uint16)
    V.put(sl, m, lambda A_, Q, C: ids[((A_ // 2) * 3 + (C // 2) * 5) % 6], X, YY, Z)
    anker(V, "hol", HX, Y, HZ + 9, 180, "voor het hol")
    anker(V, "hol_rand", HX, Y, HZ + 4, 180, "op de rand van het gat")
    anker(V, "hol_landing", HX, K, HZ, 0, "landing onder in de schacht (stuiterkussens)")
    anker(V, "hol_strook_binnen", HX - 3, K, HZ - 3, 0, "strookje: onder in de valschacht, tussen de boeken")
    V.zet(HX - 5, K, HZ - 3, "bookshelf")
    V.zet(HX - 4, K, HZ - 4, "bookshelf")
    V.zet(HX - 5, K + 1, HZ - 3, lantaarn())
    beweeg(V, "valschacht", HX, K, HZ, hoog=27, straal=4.2, noot="langzaam vallen van loophoogte 0 tot -27 (local), straal 4,2 rond het midden (slingert 1,2 in x); landt op stuiterkussens")
    beweeg(V, "zwevende theekop", HX + 1, K + 12, HZ, noot="model, tolt langzaam")
    beweeg(V, "zwevende stoel", HX - 1, K + 18, HZ, noot="model, tolt langzaam")


# ------------------------------------------------------------------------------------------------ underground
def kamer(V):
    # corridor from the landing to the room, with fake (iron) doors
    V.vul(HX + 3, K - 2, HZ - 7, RX1 - 1, K + 5, HZ - 1, "guhs:pleister_framboos")
    V.vul(HX + 3, K, HZ - 6, RX1 - 1, K + 3, HZ - 2, None)
    V.vul(HX + 3, K - 1, HZ - 6, RX1 - 1, K - 1, HZ - 2, "guhs:pastelbaksteen_vanille")
    cx, cz = midden(K)
    V.vorm(cx - 6, K, cz - 6, cx + 6, K + 4, cz + 6, lambda A_, Q, C: np.hypot(A_ - cx, C - cz) < 5.5, None, alleen=[V.id("guhs:pleister_framboos")])
    for x in (-9, -7):
        for z, f in ((HZ - 7, "north"), (HZ - 1, "south")):
            for q, hf in ((0, "lower"), (1, "upper")):
                V.zet(x, K + q, z, "iron_door[facing=%s,half=%s,hinge=left,open=false,powered=false]" % (f, hf))
            V.vul(x, K, z + (-1 if f == "north" else 1), x, K + 1, z + (-1 if f == "north" else 1), "guhs:pleister_framboos")
    V.bord(-8, K + 2, HZ - 6, ["ALLE DEUREN", "OP SLOT", "(heel gezellig)"], muur="south")
    V.zet(-9, K + 3, HZ - 4, HANG)
    V.zet(-6, K + 3, HZ - 4, HANG)
    # ---- the big-and-small room
    V.vul(RX1 - 1, K - 2, RZ1 - 1, RX2 + 1, K + RH + 1, RZ2 + 1, "guhs:pleister_lavendel")
    V.vul(RX1, K, RZ1, RX2, K + RH - 1, RZ2, None)
    for (a, b_, c, d_) in ((RX1 - 1, RX2 + 1, RZ1 - 1, RZ1 - 1), (RX1 - 1, RX2 + 1, RZ2 + 1, RZ2 + 1), (RX1 - 1, RX1 - 1, RZ1, RZ2), (RX2 + 1, RX2 + 1, RZ1, RZ2)):
        V.vul(a, K + 2, c, b_, K + RH - 2, d_, behang(V))
        V.vul(a, K, c, b_, K + 1, d_, "dark_oak_planks")
        V.vul(a, K + RH - 1, c, b_, K + RH - 1, d_, "smooth_quartz")
    V.vul(RX1, K - 1, RZ1, RX2, K - 1, RZ2, ruit(V))
    V.vul(RX1 - 1, K, HZ - 6, RX1 - 1, K + 3, HZ - 2, None)
    V.vul(RX1 - 1, K - 1, HZ - 6, RX1 - 1, K - 1, HZ - 2, "guhs:pastelbaksteen_vanille")
    # giant table: top at K + 13 (feet)
    x1, x2, z1, z2, th = -2, 10, -19, -9, 13
    V.vul(x1 - 1, K + th - 1, z1 - 1, x2 + 1, K + th - 1, z2 + 1, "dark_oak_planks")
    V.vul(x1, K + th - 1, z1, x2, K + th - 1, z2, "light_blue_stained_glass")
    for (a, c) in ((x1 + 2, z1 + 1), (x2 - 1, z1 + 1), (x1 + 5, z2 - 1), (x2 - 1, z2 - 1)):
        V.omw(a + .5, c + .5, K, [1.5, 1.2] + [.8] * 3 + [1.2] + [.8] * (th - 8) + [1.2, 1.5], "stripped_dark_oak_log[axis=y]")
    hek = "dark_oak_fence"
    V.vul(x1 - 1, K + th, z1 - 1, x2 + 1, K + th, z1 - 1, hek)
    V.vul(x1 - 1, K + th, z1 - 1, x1 - 1, K + th, z2 + 1, hek)
    V.vul(x2 + 1, K + th, z1 - 1, x2 + 1, K + th, z2 + 1, hek)
    V.vul(x1 + 4, K + th, z2 + 1, x2 + 1, K + th, z2 + 1, hek)
    V.vul(x2 + 1, K + th, -15, x2 + 1, K + th, -13, None)                  # here the key rolls off (east side)
    goud = "guhs:gouden_dakpan_plaat[type=bottom,waterlogged=false]"
    V.vul(2, K + th, -14, 7, K + th, -14, goud)
    for (a, c) in ((0, -15), (1, -15), (0, -13), (1, -13), (-1, -14), (7, -13), (5, -13)):
        V.zet(a, K + th, c, goud)
    V.omw(7.5, -16.5, K + th, [1.6, 2.1, 2.1, 1.7, 1.0, .8, .8], "purple_stained_glass")
    V.omw(7.5, -16.5, K + th + 7, [1.1], "stripped_oak_log[axis=y]")
    V.zet(7, K + th + 1, -15, "white_concrete")
    V.zet(7, K + th, -15, "white_concrete")
    V.bord(7, K + th + 1, -14, ["DRINK", "MIJ"], muur="south")
    V.zet(1, K + th, -18, "cake[bites=0]")
    V.bord(2, K + th, -18, ["EET MIJ"], rot=0)
    V.zet(x1, K + th, z1, lantaarn())
    V.zet(x2, K + th, z2, lantaarn())
    # book stairs along the south wall
    kl = ("red_terracotta", "light_blue_terracotta", "yellow_terracotta", "lime_terracotta", "magenta_terracotta", "orange_terracotta")
    for i in range(26):
        x = 24 - i
        h = (i + 1) / 2
        for z in (-7, -6):
            if h >= 1:
                V.vul(x, K, z, x, K + int(h) - 1, z, kl[(i // 5) % 6])
            if h % 1:
                V.zet(x, K + int(h), z, plaat("smooth_quartz"))
        if int(h) > 1:
            V.zet(x, K + int(h) - 2, -7, "smooth_quartz")
    V.vul(-1, K + th - 1, -8, 0, K + th - 1, -8, "birch_planks")
    V.vul(-1, K + th, -8, 0, K + th + 2, -8, None)
    V.vul(-2, K + th - 1, -8, -2, K + th - 1, -6, "birch_planks")
    V.vul(-2, K + th, -8, -2, K + th, -6, "birch_fence")
    V.zet(1, K + th - 1, -8, "birch_planks")
    V.zet(1, K + th, -8, hek)
    # giant chair
    cx1, cz1 = 15, -20
    V.vul(cx1, K + 6, cz1, cx1 + 7, K + 6, cz1 + 7, "cherry_planks")
    V.vul(cx1 + 1, K + 7, cz1 + 1, cx1 + 6, K + 7, cz1 + 6, "guhs:knuffelblok_roze")
    for (a, c) in ((cx1, cz1), (cx1 + 7, cz1), (cx1, cz1 + 7), (cx1 + 7, cz1 + 7)):
        V.vul(a, K, c, a, K + 5, c, "cherry_log[axis=y]")
    for c in (cz1, cz1 + 7):
        V.vul(cx1 + 7, K + 6, c, cx1 + 7, K + 18, c, "cherry_log[axis=y]")
    for yy in (11, 14, 18):
        V.vul(cx1 + 7, K + yy, cz1 + 1, cx1 + 7, K + yy, cz1 + 6, "cherry_planks")
    # windows with painted sky, clock, chandeliers
    for x in (2, 9):
        V.vul(x - 1, K + 15, RZ1 - 1, x + 4, K + 19, RZ1 - 1, "dark_oak_planks")
        V.vul(x, K + 16, RZ1 - 1, x + 3, K + 18, RZ1 - 1, "light_blue_concrete")
        V.vul(x + 1, K + 17, RZ1 - 1, x + 2, K + 17, RZ1 - 1, "white_wool")
        V.zet(x + 3, K + 16, RZ1 - 1, "sea_lantern")
    V.vorm(-5, K + 12, -18, -4, K + 20, -10, lambda A_, Q, C: (np.hypot(C + 14, Q - K - 16) < 3.1) & (A_ < -4), "gold_block")
    V.vorm(-5, K + 12, -18, -4, K + 20, -10, lambda A_, Q, C: (np.hypot(C + 14, Q - K - 16) < 2.2) & (A_ < -4), "white_concrete")
    for (c, q) in ((-14, 16), (-14, 15), (-14, 17), (-13, 16)):
        V.zet(-5, K + q, c, "black_concrete")
    for x in (4, 18):
        N.luchter(V, x, K + RH - 1, -13, 3, 3)
    for (x, z) in ((-3, -21), (24, -21), (-3, -9), (12, -21), (24, -9)):
        V.vul(x, K, z, x, K + 2, z, "dark_oak_fence")
        V.zet(x, K + 3, z, lantaarn())
    V.omw(21.5, -9.5 - 6.5 + 6.5, K, [1.0], "honeycomb_block") if False else None
    V.vul(12, K, -12, 13, K + 1, -11, "guhs:gatenkaas")
    V.zet(12, K + 2, -12, "honeycomb_block")
    V.bord(13, K, -10, ["EET MIJ", "(groot)"], rot=0)
    # the tiny door (normal size for us) to the garden
    V.vul(RX2 + 1, K, -12, RX2 + 2, K + 2, -11, None)
    V.vul(RX2 + 1, K - 1, -12, RX2 + 2, K - 1, -11, "guhs:pastelbaksteen_vanille")
    V.vul(RX2 + 1, K + 2, -13, RX2 + 1, K + 2, -10, "stripped_dark_oak_log[axis=z]")
    for z in (-13, -10):
        V.vul(RX2 + 1, K, z, RX2 + 1, K + 1, z, "stripped_dark_oak_log[axis=y]")
    N.deur(V, RX2 + 1, K, -12, "east", "cherry")
    N.deur(V, RX2 + 1, K, -11, "east", "cherry")
    V.bord(RX2, K + 3, -11, ["TUIN", "kleine mensen", "eerst"], muur="west")
    anker(V, "hol_kamer", 12, K, -14, 90, "de groot-en-klein-kamer")
    anker(V, "hol_alice", -8, K, HZ - 5, 90, "Alice onder in het boomhol")
    anker(V, "hol_flesje", 4, K + th, -17, 270, "bij het flesje DRINK MIJ (z9:klein)")
    anker(V, "hol_sleutel", 9, K + th, -14, 270, "duw de sleutel van de tafel (gat in de rand op x 11, z -15..-13)")
    anker(V, "hol_deurtje", RX2 - 1, K, -11, 270, "voor het deurtje naar de tuin")
    beweeg(V, "gouden sleutel", 3, K + th, -14, noot="nu gouden platen; model dat van de tafel rolt, landt op x 13, z -14")
    beweeg(V, "reuzenguh aan het raam", 4, K + 16, RZ1 + 1, noot="kijkt door het nepraam (model, schaal 8)")


def tuin(V):
    g1, g2, h1, h2 = 28, 40, -15, -4
    V.vul(g1 - 1, K - 2, h1 - 1, g2 + 1, K + 10, h2 + 1, "light_blue_concrete")
    V.vul(g1, K, h1, g2, K + 8, h2, None)
    V.vul(g1, K - 1, h1, g2, K - 1, h2, GRAS)
    for (x, y, z) in ((g1 - 1, 5, -8), (g1 - 1, 6, -7), (g2 + 1, 6, -10), (g2 + 1, 6, -9), (g2 + 1, 5, -6), (33, 6, h2 + 1), (34, 6, h2 + 1), (37, 5, h2 + 1), (37, 5, h1 - 1), (39, 6, h1 - 1)):
        V.zet(x, K + y, z, "white_wool")
    for (x, z) in ((30, -13), (38, -6), (31, -6), (38, -13)):
        V.zet(x, K + 9, z, "sea_lantern")
    V.vul(33, K + 9, -10, 35, K + 9, -8, "glowstone")
    V.vul(g1 - 1, K, -12, g1, K + 2, -11, None)
    V.vul(g1 - 2, K - 1, -12, g1 - 1, K - 1, -11, "guhs:pastelbaksteen_vanille")
    for (a, b, c, d) in ((28, -12, 33, -11), (32, -15, 33, -11), (33, -11, 34, -9)):
        V.vul(a, K - 1, b, c, K - 1, d, "smooth_sandstone")
    for (x, z) in ((28, -15), (40, -15), (28, -4), (40, -4), (40, -9), (34, -4), (36, -15), (31, -4), (40, -12)):
        V.vul(x, K, z, x, K + 1, z, BLAD("flowering_azalea"))
        V.zet(x, K + 2, z, BLAD("azalea"))
    V.vul(36, K - 1, -9, 37, K - 1, -7, "water[level=0]")
    V.zet(38, K, -8, "guhs:park_bankje[facing=west]")
    for k in range(60):
        a, c = g1 + int(hash3(k, 0, 1, 3) * 12.9), h1 + int(hash3(k, 0, 2, 3) * 11.9)
        if V.leeg(a, K, c) and "grass_block" in V.get(a, K - 1, c):
            V.zet(a, K, c, ("poppy", "white_tulip", "red_tulip", "oxeye_daisy", "short_grass")[k % 5])
    anker(V, "hol_tuin", 33, K, -10, 180, "het tuintje onder de grond")
    # stairs up, inside the mushroom
    V.vul(MX - 4, K - 2, MZ - 4, MX + 4, Y - 2, MZ + 4, "guhs:pleister_mokka")
    V.vul(MX - 4, K - 1, MZ - 4, MX + 4, K - 1, MZ + 4, "smooth_sandstone")
    V.omw(MX + .5, MZ + .5, Y - 1, [6.2], "spruce_planks")
    V.omw(MX + .5, MZ + .5, Y, [6.3, 6.2, 6.0, 6.0, 5.9, 5.8], "mushroom_stem" + AL)
    V.omw(MX + .5, MZ + .5, Y, [5.2] * 5, None)
    V.omw(MX + .5, MZ + .5, Y + 5, [8.2, 8.4], "red_mushroom_block" + AL, hol=2.8)
    V.omw(MX + .5, MZ + .5, Y + 6, [8.2, 7.7, 6.8, 5.4, 3.4], "red_mushroom_block" + AL)
    V.omw(MX + .5, MZ + .5, Y + 5, [5.2], "mushroom_stem" + AL)
    for k in range(13):
        a = k * 2.4
        q = 7.6 - (k % 4) * 1.6
        xx, zz = math.floor(MX + .5 + q * math.cos(a)), math.floor(MZ + .5 + q * math.sin(a))
        for yy in range(Y + 11, Y + 4, -1):
            if "red_mushroom" in V.get(xx, yy, zz):
                V.zet(xx, yy, zz, "mushroom_stem" + AL)
                break
    N.wentel(V, MX, MZ, K, Y, 1, 2, "spruce_planks", plaat("spruce"), hoek0=1, paal="stripped_spruce_log[axis=y]", per=6.75, vrij=4)
    V.vul(MX - 1, K, MZ + 3, MX + 1, K + 2, h1, None)
    V.vul(MX - 1, K - 1, MZ + 4, MX + 1, K - 1, h1, "smooth_sandstone")
    for k in range(5):
        yy = K + 4 + k * 5
        for (a, c) in ((MX + 4, MZ), (MX - 4, MZ)):
            V.zet(a, yy, c, "sea_lantern")
    V.vul(MX - 1, Y, MZ + 4, MX + 1, Y + 2, MZ + 8, None)
    V.vul(MX - 2, Y, MZ + 6, MX - 2, Y + 2, MZ + 6, "stripped_spruce_log[axis=y]")
    V.vul(MX + 2, Y, MZ + 6, MX + 2, Y + 2, MZ + 6, "stripped_spruce_log[axis=y]")
    V.vul(MX - 2, Y + 3, MZ + 6, MX + 2, Y + 3, MZ + 6, "stripped_spruce_log[axis=x]")
    V.vul(MX - 3, Y - 1, MZ + 4, MX + 3, Y - 1, MZ + 6, "spruce_planks")
    V.zet(MX - 6, Y + 2, MZ, "yellow_stained_glass")
    V.zet(MX + 6, Y + 2, MZ, "yellow_stained_glass")
    V.bord(MX + 3, Y, MZ + 8, ["UITGANG", "(en ingang", "voor lafaards)"], rot=0)
    anker(V, "hol_terug", MX, Y, MZ + 8, 0, "voor de paddenstoel met de trap terug")
    anker(V, "hol_terug_boven", MX, Y, MZ + 5, 0, "boven aan de trap, in de paddenstoel")
    anker(V, "hol_terug_onder", MX, K, MZ + 5, 180, "onder aan de trap")


# ------------------------------------------------------------------------------------------------ tea party
def theetafel(V):
    x, z = TX, TZ
    for a in range(x - 10, x + 11):
        for c in (z - 1, z, z + 1):
            V.zet(a, Y, c, "birch_planks" if abs(a - x) in (10, 3) and c != z else plaat("birch", "top"))
            V.zet(a, Y + 1, c, "white_carpet" if c == z else ("pink_carpet" if a % 2 else "white_carpet"))
    dek = {(-8, 0): "guhs:theepotje[facing=south]", (-4, 0): "guhs:guh_taart[bites=0]", (-1, 0): "guhs:theeset[facing=south]", (2, 0): "cake[bites=0]", (5, 0): "guhs:theepotje[facing=north]", (8, 0): "cake[bites=1]",
           (-6, 0): KANDEL, (0, 0): KANDEL, (6, 0): KANDEL, (-9, 1): "guhs:theeset[facing=south]", (-5, -1): "guhs:theeset[facing=north]", (3, 1): "guhs:theeset[facing=south]", (7, -1): "guhs:theeset[facing=north]", (-2, 1): "flower_pot", (9, 0): "potted_pink_tulip"}
    for (a, c), s in dek.items():
        V.zet(x + a, Y + 1, z + c, s)
    hout = ("oak", "spruce", "birch", "cherry", "dark_oak", "acacia", "mangrove", "bamboo", "crimson", "warped", "pale_oak", "jungle")
    for k in range(9):
        for s in (-1, 1):
            i = k * 2 + (s > 0)
            a, c = x - 9 + k * 2 + (s > 0), z + s * 2
            f = "south" if s > 0 else "north"
            if i % 5 == 4:
                V.zet(a, Y, c, gf("guh_stoel", TEGEN[f]))
            elif i % 7 == 5:
                V.zet(a, Y, c, gf(("pink", "lime", "yellow")[k % 3] + "_kussen", TEGEN[f]))
            else:
                V.zet(a, Y, c, trap(hout[i % 12], f))
            anker(V, "theetafel_stoel_%d" % (i + 1), a, Y, c + s, 180 if s > 0 else 0, "achter stoel %d" % (i + 1))
    V.zet(x + 12, Y, z, trap("cherry", "east"))
    V.vul(x - 14, Y - 1, z - 1, x - 11, Y - 1, z + 1, "guhs:pastelbaksteen_framboos")
    V.bord(x + 13, Y, z - 2, ["GEEN PLAATS!", "(20 stoelen", "vrij)"], rot=12)
    V.vul(x - 8, Y, z - 5, x - 8, Y + 3, z - 5, "spruce_fence")
    V.vul(x - 9, Y + 4, z - 5, x - 7, Y + 6, z - 5, "gold_block")
    V.vul(x - 8, Y + 4, z - 5, x - 8, Y + 6, z - 5, "white_concrete")
    V.bord(x - 8, Y + 5, z - 4, ["ZES UUR", "", "(theetijd)"], muur="south")
    anker(V, "theetafel", x + 2, Y, z + 5, 180, "bij de theetafel (z9:opschuiven)")
    anker(V, "theetafel_hoedenguh", x - 13, Y, z, 270, "De Hoedenguh aan het hoofd (3,3 hoog)")
    anker(V, "theetafel_haas", x + 4, Y, z - 4, 0, "Haas-op-de-Minuut bij de thee (14.07 uur)")
    beweeg(V, "opschuiven", x, Y, z, noot="18 stoelen; elke minuut een plek opschuiven; te laat = thee over je heen")
    beweeg(V, "muisje op de theepot", x - 8, Y + 2, z, noot="slaapt (pieppiepmuisje)")


def theepothuis(V):
    x, z = PX, PZ
    BL, RZ, VA = "guhs:pleister_hemelsblauw", "guhs:pleister_roze", "guhs:pleister_vanille"
    prof = [4.6, 5.1, 5.6, 5.9, 6.1, 6.1, 6.0, 5.6, 5.0]
    V.omw(x, z, Y - 1, [4.8], "birch_planks")
    V.omw(x, z, Y, prof, BL, hol=1.5)
    V.omw(x, z, Y + 5, [6.4], RZ, hol=1.3)
    for k in range(10):
        a = k / 10 * 2 * PI + .3
        V.zet(x + 6.6 * math.cos(a), Y + 5, z + 6.6 * math.sin(a), BLAD("flowering_azalea"), keep=True)
    G.rond_dak(V, x, z, Y + 9, [5.3, 4.8, 4.0, 2.9, 1.6], VA, "guhs:pleister_vanille_trap", hol=1.7)
    V.omw(x, z, Y + 9, [5.8], VA, hol=1.1)
    V.omw(x, z, Y + 14, [1.2, 1.4, .8], "gold_block")
    # belly softened with upside-down stairs
    b = V.box(x - 8, Y, z - 8, x + 8, Y + 3, z + 8)
    sl, X, YY, Z = b
    dx, dz = X + .5 - x, Z + .5 - z
    d = np.hypot(dx, dz)
    p = np.array(prof)
    r0, r1 = p[np.clip(YY - Y, 0, 8)], p[np.clip(YY - Y + 1, 0, 8)]
    m = (d > r0) & (d <= r1)
    k_ = np.abs(dx) > np.abs(dz)
    for f, mm in (("west", k_ & (dx > 0)), ("east", k_ & (dx <= 0)), ("north", ~k_ & (dz > 0)), ("south", ~k_ & (dz <= 0))):
        V.put(sl, m & mm, trap("guhs:pleister_hemelsblauw_trap", f, "top"), X, YY, Z, keep=True)
    # spout (east) and handle (west)
    V.buis([(x + 5.2, Y + 3, z), (x + 7.6, Y + 4.4, z), (x + 9.0, Y + 8.4, z)], [1.7, 1.25, 1.0], BL)
    V.buis([(x - 5.6, Y + 7.2, z), (x - 8.0, Y + 7.0, z), (x - 8.6, Y + 5, z), (x - 8.0, Y + 2.8, z), (x - 5.4, Y + 2.2, z)], .85, VA)
    beweeg(V, "stoom uit de tuit", x + 9, Y + 10, z, kleur="wit")
    X0, Z0 = math.floor(x), math.floor(z)
    V.omw(x, z, Y, [q - 1.2 for q in prof], None)
    V.vul(X0 - 1, Y, Z0 + 3, X0 + 1, Y + 3, Z0 + 6, None)
    V.vul(X0 - 2, Y, Z0 + 5, X0 + 2, Y + 3, Z0 + 5, VA)
    V.vul(X0 - 1, Y + 4, Z0 + 5, X0 + 1, Y + 4, Z0 + 5, VA)
    V.vul(X0, Y, Z0 + 5, X0, Y + 2, Z0 + 5, None)
    N.deur(V, X0, Y, Z0 + 5, "north", "birch")
    V.zet(X0, Y + 2, Z0 + 5, "yellow_stained_glass")
    V.vul(X0 - 1, Y - 1, Z0 + 3, X0 + 1, Y - 1, Z0 + 7, "birch_planks")
    for g in (30, 150, 270):
        a = math.radians(g)
        wx, wz = x + 5.4 * math.cos(a), z + 5.4 * math.sin(a)
        V.vorm(wx - 2, Y + 2, wz - 2, wx + 2, Y + 4, wz + 2, lambda A_, Q, C: (np.hypot(A_ - wx, C - wz) < 1.35), "yellow_stained_glass", alleen=[V.id(BL)])
    for (a, c, sp, f) in ((-3, -2, "bookshelf", "east"), (-3, -1, "lantern+barrel", "east"), (-3, 0, VAT, "east"), (-2, -3, "guhs:theepotje[facing=south]+birch_planks", "south"), (-1, -4, "guhs:theeset[facing=south]+birch_planks", "south"),
                          (0, -4, "cake[bites=0]+barrel", "south"), (1, -4, "guhs:theepotje[facing=south]+birch_planks", "south"), (2, -3, VAT, "south"), (3, -2, "smoker[facing=west,lit=true]", "west"), (3, -1, "water_cauldron[level=3]", "west")):
        if V.leeg(X0 + a, Y, Z0 + c):
            N.zet_meubel(V, X0 + a, Y, Z0 + c, sp, f)
    V.zet(X0 + 1, Y, Z0, plaat("birch", "top"))
    V.zet(X0 + 1, Y + 1, Z0, "guhs:theeset[facing=south]")
    stoel(V, X0 + 2, Y, Z0, "east", "cherry")
    stoel(V, X0 + 1, Y, Z0 + 1, "south", "cherry")
    V.zet(X0 - 1, Y, Z0 + 1, "pink_carpet")
    lamp_hang(V, X0, Y + 6, Z0)
    anker(V, "theetafel_theepot", X0 - 1, Y, Z0 - 1, 180, "in het theepothuis")
    anker(V, "theetafel_strook_buiten", X0 + 8, Y, Z0 + 1, 180, "strookje: onder de theepot (onder de tuit)")


# ------------------------------------------------------------------------------------------------ chess
def schaak(V):
    n = 4 * S
    x0, z0 = SX - n, SZ - n
    V.vul(x0 - 3, Y - 2, z0 - 3, x0 + 2 * n + 2, Y - 2, z0 + 2 * n + 2, "dark_oak_planks")
    V.vul(x0 - 3, Y - 1, z0 - 3, x0 + 2 * n + 2, Y - 1, z0 + 2 * n + 2, Mix(("stripped_dark_oak_log[axis=x]", 1), ("dark_oak_planks", 3), seed=2))
    V.vul(x0 - 1, Y - 1, z0 - 1, x0 + 2 * n, Y - 1, z0 + 2 * n, "gold_block")
    V.vul(x0, Y - 1, z0, x0 + 2 * n - 1, Y - 1, z0 + 2 * n - 1,
          lambda A_, Q, C: np.where(((A_ - x0) // S + (C - z0) // S) % 2 == 0, V.id("smooth_quartz"), V.id("guhs:pleister_lavendel")).astype(np.uint16))
    for k in range(8):
        V.bord(x0 + S * k + 1, Y, z0 + 2 * n + 2, ["", "abcdefgh"[k]], rot=0)
        V.bord(x0 - 3, Y, z0 + 2 * n - S * k - 2, ["", str(k + 1)], rot=4)
    for (a, c) in ((x0 - 3, z0 - 3), (x0 + 2 * n + 2, z0 - 3), (x0 - 3, z0 + 2 * n + 2), (x0 + 2 * n + 2, z0 + 2 * n + 2)):
        V.vul(a, Y, c, a, Y + 2, c, "dark_oak_fence")
        V.zet(a, Y + 3, c, lantaarn())
    for k in range(4):
        zz = z0 + 4 + k * 4
        V.vul(x0 + 2 * n + 4, Y, zz, x0 + 2 * n + 5, Y, zz + 1, ("pink", "light_blue", "yellow", "lime")[k] + "_carpet")
        anker(V, "schaak_slaap_%d" % (k + 1), x0 + 2 * n + 4, Y, zz, 90, "slapend stuk onder een dekentje")
    qx, qz = x0 + 2 * n + 5, SZ + 9
    for (a, c) in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
        V.vul(qx + a, Y, qz + c, qx + a, Y + 3, qz + c, "stripped_spruce_log[axis=y]")
    V.vul(qx - 1, Y + 4, qz - 1, qx + 1, Y + 4, qz + 1, "spruce_planks")
    for k in range(5):
        V.zet(qx, Y + k, qz + 6 - k, trap("spruce", "north"))
        if k:
            V.zet(qx, Y + k - 1, qz + 6 - k, trap("spruce", "south", "top"))
    V.vul(qx + 1, Y + 5, qz - 1, qx + 1, Y + 6, qz + 1, "spruce_fence")
    V.zet(qx - 1, Y + 5, qz + 1, "spruce_fence")
    V.zet(qx - 1, Y + 5, qz - 1, "spruce_fence")
    V.bord(qx, Y + 5, qz - 1, ["REMISE?"], rot=4)
    anker(V, "schaak_remise", qx, Y + 5, qz, 90, "Grootmeester Remise op de hoge stoel")
    anker(V, "schaak", x0 - 5, Y, SZ, 270, "bij het reuzenschaakbord")
    anker(V, "schaak_a1", x0 + 1, Y, z0 + 2 * n - 2, 180, "vak a1: cellen x %d..%d, z %d..%d (vakken van 4; a = west, 1 = zuid)" % (x0, x0 + 3, z0 + 2 * n - 4, z0 + 2 * n - 1))
    anker(V, "schaak_h8", x0 + 2 * n - 2, Y, z0 + 1, 0, "vak h8")
    anker(V, "schaak_hoek", x0, Y, z0, 0, "noordwesthoek van het bord (cel van vak a8)")
    for k in range(3):
        V.zet(x0 - 6, Y - 1, SZ + 14 - k * 6, "brown_terracotta")
        V.zet(x0 - 6, Y - 1, SZ + 12 - k * 6, "brown_terracotta")
        anker(V, "schaak_spoor_%d" % (k + 1), x0 - 6, Y, SZ + 13 - k * 6, 180, "ronde voetafdruk %d van Pietje (teller z9_pion_spoor)" % (k + 1))
    anker(V, "schaak_pietje", x0 - 6, Y, SZ - 9, 180, "Pion Pietje")
    beweeg(V, "schaakstukken", SX, Y, SZ, vak=4, noot="entities, alleen de puzzelstukken; eigen stand per speler")


# ------------------------------------------------------------------------------------------------ rose hedge, branch
def rozen(V):
    pts = [(-8, -27), (2, -30), (14, -31), (22, -30)]
    haag = Mix((BLAD("azalea"), 4), (BLAD("oak"), 3), (BLAD("flowering_azalea"), 1), seed=3)
    for (a, b) in zip(pts[:-1], pts[1:]):
        for (x, _, z, _2) in V.lijn((a[0] + .5, Y, a[1] + .5), (b[0] + .5, Y, b[1] + .5)):
            V.vul(x, Y, z, x, Y + 2, z + 1, haag)
    n = 0
    for x in range(-8, 23, 2):
        for zz in range(-34, -20):
            if "leaves" in V.get(x, Y + 1, zz) and V.leeg(x, Y + 1, zz + 1):
                V.zet(x, Y + 1 + n % 2, zz, ("red" if x < 9 else "white") + "_wool")
                n += 1
    for x in (4, 8, 12):
        V.zet(x, Y, -26, "water_cauldron[level=3]" if x == 8 else VAT)
    V.zet(4, Y + 1, -26, "red_carpet")
    V.bord(14, Y, -26, ["VERVEN", "niet likken"], rot=0)
    anker(V, "hol_hartenguhgin", 6, Y, -22, 0, "De Hartenguhgin bij de rozenhaag")
    for k in range(3):
        anker(V, "hol_schilder_%d" % (k + 1), 2 + k * 5, Y, -27, 180, "speelkaart-guh die rozen rood verft")
    # low bough for the Grijnsguh: a fallen trunk you can run up
    for k in range(9):
        x = -31 + k
        h = min(6, k) / 2
        for z in (-9, -8):
            V.vul(x, Y, z, x, Y + 4, z, None)
            if h >= 1:
                V.vul(x, Y, z, x, Y + int(h) - 1, z, "oak_wood[axis=x]")
            if h % 1:
                V.zet(x, Y + int(h), z, plaat("oak"))
    V.vul(-25, Y + 3, -11, -23, Y + 4, -10, BLAD("flowering_azalea"), keep=True)
    anker(V, "hol_grijnsguh", -24, Y + 3, -8, 0, "De Grijnsguh op de tak")
    beweeg(V, "Grijnsguh verdwijnt", -24, Y + 3, -8, noot="staart, buik, dan alleen grijns en ogen")


def bouw(W, x, y, z):
    V = G.start(sys.modules[__name__], W, x, y, z)
    G.pad(V, [(-4, 44), (-5, 32), (-6, 20), (-9, 8), (-13, 4)], 3)
    G.pad(V, [(-6, 24), (-10, 26), (-22, 25), (-33, 14)], 2)
    G.pad(V, [(-6, 12), (-2, 8)], 2)
    G.pad(V, [(-6, 2), (-4, -14), (4, -20), (20, -18), (32, -13)], 2)
    hol(V)
    kamer(V)
    tuin(V)
    theetafel(V)
    theepothuis(V)
    schaak(V)
    rozen(V)
    G.paddenstoel(V, -40, -4, 4, 3.4)
    G.paddenstoel(V, -37, -13, 6, 2.6, "brown_mushroom_block", stip=False)
    G.paddenstoel(V, -41, 14, 3, 2.0)
    anker(V, "hol_rups", -36, Y, -5, 45, "rups bij de paddenstoel")
    V.bord(0, Y, 36, ["CROQUET", "(later)", "flamingo's", "verplicht"], rot=2)
    anker(V, "hol_croquet", 8, Y, 35, 180, "grasveld voor croquet (later), x 1..20, z 30..40")
    G.decor(V, "11", STRAAL, [("speelkaart harten links", -27, 24, 13), ("speelkaart schoppen", -14, 31, 13), ("speelkaart harten midden", 0, 36, 13), ("speelkaart klaver", 14, 31, 13), ("speelkaart schoppen rechts", 27, 24, 13)], (-1, 34))
    for (a, c, s, h, r) in ((-39, 22, "cherry", 7, 3.2), (-8, -37, "cherry", 7, 3.6), (-28, 33, "birch", 8, 3.2)):
        if math.hypot(a, c) + r < STRAAL:
            G.boom(V, a, c, s, h, r)
    G.bloeiboom(V, 26, 33, 6, 3.2)
    G.opruimen(V, STRAAL)
    G.bloemen(V, 150, 8, 44, ("red_tulip", "white_tulip", "allium", "oxeye_daisy", "pink_tulip", "cornflower"), vrij=[(10, 35, 11), (TX, TZ, 6), (SX, SZ, 20)])


if __name__ == "__main__":
    G.hoofd(sys.modules[__name__], [(-4, 64, 44)], [
        ("11_buiten", (2, 98, 72), (0, 64, 0), 64),
        ("11_thee", (-18, 69, 29), (-28, 65, 10), 76),
        ("11_tpot", (-36, 68, 21), (-33, 69, 6), 78),
        ("11_tpot_binnen", (-33.5, 66, 8.4), (-33, 65.3, 3), 100, dict(binnen=True)),
        ("11_hol", (-9, 67, 9), (-15, 66, -6), 78),
        ("11_schacht", (-14, 41, -3.5), (-13.6, 60, -6.2), 95, dict(binnen=True)),
        ("11_kamer", (23.5, 47, -8.6), (4, 45, -16), 88, dict(binnen=True)),
        ("11_tafel", (-1, 52.2, -9.2), (8, 51, -17), 88, dict(binnen=True)),
        ("11_tuin", (29, 39.4, -5), (36, 38, -12), 92, dict(binnen=True)),
        ("11_schaak", (-8, 76, 14), (20, 64, 8), 66)])
