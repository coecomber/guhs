"""Tale 02 Doornguhsje (hidden, no path): a closed thorn hedge round the castle. You tickle your way in: three hedge walls in the south with
pockets in between (slice spelen9 lets a player pass; no block changes). Courtyard with fountain, hall with the sleeping kitchen and the
dormitory, the big tower with the bed chamber (90). Outside, at the west edge: the fence with a hundred milk bottles. Ground Y = 64.
See g3hulp.py for the contract.
"""
import sys

from g3hulp import *  # noqa: F401,F403
import g3hulp as G

MIDDEN = (5702, 91, -1086)
STRAAL = 36
DOOS = (-37, -37, 38, 38, -4, 56)
ankers, beweging = {}, []
STEEN = Mix(("stone_bricks", 5), ("mossy_stone_bricks", 4), ("andesite", 1), ("cracked_stone_bricks", 1), seed=3, vlek=5)
RAND = "smooth_sandstone"
VLOER = Mix(("cherry_planks", 4), ("stripped_cherry_log[axis=x]", 1), seed=2)
DAK, DAKT = Mix(("guhs:dakpan_roze", 6), ("guhs:dakpan_lavendel", 2), seed=4, vlek=4), "guhs:dakpan_roze_trap"
HAAG = Mix((BLAD("azalea"), 5), (BLAD("oak"), 3), (BLAD("dark_oak"), 2), (BLAD("flowering_azalea"), 2), seed=5, vlek=3)
TX, TZ, TR = 10.5, -8.5, 7.0
F2, FK = 71, 90                       # dormitory, bed chamber
HX1, HX2, HZ1, HZ2 = -14, 4, -15, -3  # hall


def terrein(X, Z, h, water, x, y, z, straal=STRAAL):
    return G.vlak(X, Z, h, water, x, y, z, straal)


# ------------------------------------------------------------------------------------------------ hedge
def heg(V):
    b = V.box(-35, Y, -35, 35, Y + 10, 35)
    sl, X, YY, Z = b
    d = np.hypot(X + .5, Z + .5)
    hoog = 7.5 + 1.8 * vnoise(X, Z, 9, 4)
    V.put(sl, (d < 33.2) & (d > 30.2) & (YY - Y < hoog), HAAG, X, YY, Z)
    # corridor in the south with two more walls
    V.put(sl, (np.abs(np.abs(X) - 7) < 1.5) & (Z >= 12) & (d < 31.5) & (YY - Y < hoog - 1), HAAG, X, YY, Z)
    V.put(sl, (np.abs(X) <= 6) & (Z >= 13) & (Z <= 15) & (YY - Y < hoog), HAAG, X, YY, Z)
    V.put(sl, (np.abs(X) <= 6) & (Z >= 20) & (Z <= 22) & (YY - Y < hoog), HAAG, X, YY, Z)
    # thorns and roses
    rng = np.random.RandomState(5)
    DR = Mix(("dark_oak_wood[axis=y]", 4), ("mangrove_wood[axis=y]", 1), ("moss_block", 1), seed=2)
    for k in range(30):
        a = k / 30 * 2 * PI + .08
        if abs(math.sin(a) - 1) < .06:
            continue
        p = np.array([31.6 * math.cos(a), Y - .5, 31.6 * math.sin(a)])
        pts = [p]
        for j in range(3):
            p = p + (rng.uniform(-2.4, 2.4) - 1.0 * math.cos(a), rng.uniform(2.6, 4.2) * (1 if j < 2 else .3), rng.uniform(-2.4, 2.4) - 1.0 * math.sin(a))
            pts.append(p)
        V.buis(pts, [1.3, 1.1, .9, .6], DR)
        for j in range(4):
            q = pts[j] + rng.uniform(-1.4, 1.4, 3) + (0, 2.0, 0)
            if "leaves" in V.get(*q) or "wood" in V.get(*q):
                V.zet(q[0], q[1], q[2], ("red_wool", "red_wool", "pink_wool")[j % 3])
    for k in range(110):
        a = k * 2.39996
        x, z, yy = math.floor(33 * math.cos(a)), math.floor(33 * math.sin(a)), Y + 1 + k % 6
        for s in (0, 1):
            if "leaves" in V.get(x - s * round(math.cos(a)), yy, z - s * round(math.sin(a))):
                V.zet(x - s * round(math.cos(a)), yy, z - s * round(math.sin(a)), ("red_wool", "pink_wool", "red_wool", BLAD("flowering_azalea"))[k % 4])
                break
    for (x, z) in ((-4, 22), (3, 22), (5, 22), (-2, 15), (4, 15), (-5, 15), (0, 22), (1, 15)):
        V.zet(x, Y + 2 + (x + z) % 3, z, "red_wool" if x % 2 else "pink_wool")
    V.vul(-5, Y - 1, 16, 5, Y - 1, 19, "moss_block")
    V.vul(-5, Y - 1, 23, 5, Y - 1, 29, "moss_block", keep=False)
    V.bord(3, Y, 35, ["NIET STOREN", "(nog 5", "minuutjes)"], rot=0)
    for i, (zi, zo) in enumerate(((29, 34), (19, 23), (12, 16))):
        anker(V, "doorn_heg_%d" % (i + 1), 0, Y, zo, 180, "kietelplek %d (buitenkant van heg %d)" % (i + 1, i + 1))
        anker(V, "doorn_heg_%d_binnen" % (i + 1), 0, Y, zi, 180, "waar je achter heg %d uitkomt" % (i + 1))
    beweeg(V, "heg giechelt", 0, Y, 31, noot="3 keer kietelen (z9:heg): per kijker een tel open / speler door heg z 30-33, 20-22, 13-15 (x -2..2, 3 hoog); terug naar buiten altijd vrij")
    anker(V, "doorn_geeuw", 3, Y, 27, 180, "Kamerheer Geeuw slaapt staand, in de eerste pocket van de doornhaag")
    anker(V, "doorn_geeuw_buiten", -3, Y, 34, 180, "klikplek: Geeuw steekt half door de heg (start z9_do1_zzz)")


# ------------------------------------------------------------------------------------------------ castle
def toren(V, x, z, h, r, dakh):
    """Slim round tower: foot, band, upside-down stairs under the head, panes in frames, smooth roof."""
    V.omw(x, z, Y - 3, [r + .9] * 3, STEEN)
    V.omw(x, z, Y, [r + .9, r + .7, r + .4] + [r] * (h - 3), STEEN)
    V.omw(x, z, Y + h // 2, [r + .5], RAND, hol=1.0)
    G_kraag(V, x, z, r, Y + h - 1)
    V.omw(x, z, Y + h, [r + 1.0] * 4, STEEN)
    V.omw(x, z, Y + h, [r + 1.1], RAND, hol=1.0)
    V.omw(x, z, Y + h + 3, [r + 1.1], RAND, hol=1.0)
    ox, oz = math.floor(x), math.floor(z)
    for (dx, dz) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        R = int(math.floor(r + 1.0 + (x - ox if dx > 0 or dz > 0 else 0)))
        for q in (1, 2):
            for R_ in range(int(r) + 3, int(r) - 2, -1):
                if not V.leeg(ox + dx * R_, Y + h + q, oz + dz * R_):
                    V.zet(ox + dx * R_, Y + h + q, oz + dz * R_, "pink_stained_glass")
                    break
        for yy in (Y + h // 3, Y + h // 3 + 1):
            for R_ in range(int(r) + 2, int(r) - 2, -1):
                if not V.leeg(ox + dx * R_, yy, oz + dz * R_):
                    V.zet(ox + dx * R_, yy, oz + dz * R_, "pink_stained_glass")
                    break
    pr = [r + 2.2] + F.dakprof(r + 1.6, dakh, 1.15)
    G.rond_dak(V, x, z, Y + h + 4, pr, DAK, DAKT, hol=0)
    t = Y + h + 4 + len(pr)
    V.vul(ox, t, oz, ox, t + 1, oz, "lightning_rod[facing=up,powered=false,waterlogged=false]")


def G_kraag(V, x, z, r, y):
    """Ring of upside-down stairs that carries the wider head."""
    b = V.box(x - r - 3, y, z - r - 3, x + r + 3, y, z + r + 3)
    sl, X, YY, Z = b
    dx, dz = X + .5 - x, Z + .5 - z
    d = np.hypot(dx, dz)
    m = (d > r) & (d <= r + 1.0)
    k = np.abs(dx) > np.abs(dz)
    for f, mm in (("west", k & (dx > 0)), ("east", k & (dx <= 0)), ("north", ~k & (dz > 0)), ("south", ~k & (dz <= 0))):
        V.put(sl, m & mm, trap("smooth_sandstone", f, "top"), X, YY, Z, keep=True)


def muren(V):
    P = [(-16.5, -17.5), (17.5, -17.5), (17.5, 9.5), (-16.5, 9.5)]
    F.muur(V, P, Y - 2, 9, 2.0, STEEN, RAND, gesloten=True)
    for i, (a, c) in enumerate(P):
        toren(V, a, c, 10 + (i % 2) * 2, 3.0, 8)
    # gate house
    for s in (-1, 1):
        toren(V, s * 4.5 + .5, 10.5, 9, 2.2, 6)
    V.vul(-3, Y, 9, 3, Y + 6, 11, STEEN)
    V.vul(-3, Y + 7, 9, 3, Y + 7, 11, RAND)
    F.poort(V, .5, 10.5, Y, 90, 4, 5, 8)
    V.vul(-2, Y - 1, 8, 2, Y - 1, 12, "smooth_sandstone")
    V.bord(0, Y + 5, 12, ["PRINSES D.", "Slaapt.", "Komt zo."], muur="south")


def hof(V):
    V.vul(-14, Y - 1, -2, 15, Y - 1, 7, Mix((GRAS, 5), ("moss_block", 2), seed=3))
    V.vul(-1, Y - 1, -2, 1, Y - 1, 8, Mix(("smooth_sandstone", 3), ("mossy_cobblestone", 2), seed=2))
    # the sleeping fountain
    V.omw(-7.5, 2.5, Y, [3.2], plaat("smooth_sandstone"))
    V.omw(-7.5, 2.5, Y - 1, [2.2], "water[level=0]")
    V.omw(-7.5, 2.5, Y, [2.2], None)
    V.vul(-8, Y, 5, -7, Y, 6, None)                                  # an edge without rim: you can swim out
    V.vul(-8, Y - 1, 2, -8, Y + 1, 2, "smooth_sandstone")
    V.zet(-8, Y + 2, 2, BLAD("flowering_azalea"))
    beweeg(V, "fontein", -8, Y + 2, 2, noot="slaapt; spuit in de scene doornguhsje")
    for (x, z) in ((11, 6), (14, 2), (-13, 7), (12, 1)):
        F.struik(V, x, Y, z, 1.3, "flowering_azalea")
    G.bloeiboom(V, 9, 4, 5, 2.4)
    # hay and sleeping things
    V.zet(13, Y, 5, "hay_block[axis=x]")
    anker(V, "doorn", 0, Y, 5, 180, "in het slot (gebied)")
    anker(V, "doorn_hof_1", -4, Y, 6, 90, "slapende wacht")
    anker(V, "doorn_hof_2", 5, Y, 6, 270, "slapende wacht")
    anker(V, "doorn_hof_3", 12, Y, 4, 0, "slapend schaapje")
    anker(V, "doorn_fontein", -4, Y, 2, 90, "bij de slapende fontein")
    anker(V, "doorn_uitgang", 2, Y, 7, 0, "uitgang: terug naar buiten (heg)")


def hal(V):
    x1, x2, z1, z2 = HX1, HX2, HZ1, HZ2
    V.vul(x1, Y - 2, z1, x2, Y - 1, z2, "stone_bricks")
    V.vul(x1, Y, z1, x2, Y + 13, z2, STEEN)
    V.vul(x1, Y, z1, x2, Y, z2, "mossy_stone_bricks")
    V.vul(x1 + 1, Y, z1 + 1, x2 - 1, Y + 5, z2 - 1, None)
    V.vul(x1 + 1, Y - 1, z1 + 1, x2 - 1, Y - 1, z2 - 1, Mix(("smooth_sandstone", 2), ("guhs:pastelbaksteen_vanille", 2), seed=2))
    V.vul(x1 + 1, F2 - 1, z1 + 1, x2 - 1, F2 - 1, z2 - 1, VLOER)
    V.vul(x1 + 1, F2, z1 + 1, x2 - 1, Y + 13, z2 - 1, None)
    V.vul(x1 - 1, Y + 6, z1 - 1, x2 + 1, Y + 6, z2 + 1, None, keep=True)
    for q in (z1 - 0, z2 + 0):
        V.vul(x1, F2 - 1, q, x2, F2 - 1, q, RAND)
    s = dict(dak="guhs:dakpan_roze_trap", dakvol="guhs:dakpan_roze", muur=STEEN, raam="pink_stained_glass")
    F.zadel(V, x1, z1, x2, z2, Y + 14, s, "x")
    V.vul(x1 + 1, Y + 14, z1 + 1, x2 - 1, Y + 17, z2 - 1, None, keep=False) if False else None
    # windows
    for a in (-11, -8, -5, 2):
        for (q, f) in ((z2, "south"), (z1, "north")):
            V.vul(a, Y + 2, q, a, Y + 4, q, "pink_stained_glass_pane") if not (f == "north" and a == 2) else None
            V.vul(a, F2 + 1, q, a, F2 + 3, q, "pink_stained_glass_pane")
    # front door
    V.vul(-2, Y, z2, 1, Y + 3, z2, "stripped_cherry_log[axis=y]")
    V.vul(-1, Y, z2, 0, Y + 2, z2, None)
    N.deur(V, -1, Y, z2, "north", "cherry")
    N.deur(V, 0, Y, z2, "north", "cherry")
    V.vul(-1, Y + 2, z2, 0, Y + 2, z2, "pink_stained_glass")
    # wall between kitchen (west) and stair hall
    V.vul(-4, Y, z1 + 1, -4, Y + 5, z2 - 1, STEEN)
    V.vul(-4, Y, -9, -4, Y + 2, -8, None)
    # stair to the dormitory: along the north wall of the stair hall, going west
    N.trap_recht(V, 2, z1 + 1, Y, "west", 7, 2, "cherry", zij="links")
    for (a, c) in ((-4, z1 + 1), (-5, z1 + 1), (-4, z1 + 2), (-5, z1 + 2)):
        V.vul(a, F2, c, a, F2 + 3, c, None)
    V.vul(-5, F2 - 1, z1 + 1, -5, F2 - 1, z1 + 2, VLOER)
    V.vul(-4, F2, z1 + 3, 3, F2, z1 + 3, "cherry_fence")
    V.vul(3, F2, z1 + 1, 3, F2, z1 + 2, "cherry_fence")
    # kitchen: the cook sleeps in the middle of a pancake
    X = x1 + 1
    for (a, c, sp, f) in ((X, -14, "smoker[facing=east,lit=false]", "east"), (X, -13, "furnace[facing=east,lit=true]", "east"), (X, -12, "furnace[facing=east,lit=false]", "east"), (X, -11, VAT, "east"), (X, -10, "water_cauldron[level=3]", "east"),
                          (-11, -14, VAT, "south"), (-10, -14, "cake[bites=3]+barrel", "south"), (-9, -14, "hay_block[axis=x]", "south"), (-8, -14, "bookshelf", "south"), (-6, -14, VAT, "south"), (-5, -14, "lantern+barrel", "south"),
                          (X, -5, "composter[level=8]", "east"), (X, -4, VAT, "east"), (-12, -4, "pumpkin", "north"), (-6, -4, "lantern+barrel", "north"), (-5, -4, VAT, "north")):
        N.zet_meubel(V, a, Y, c, sp, f)
    V.vul(-10, Y, -9, -7, Y, -9, plaat("cherry", "top"))
    for (a, t) in ((-10, "cake[bites=0]"), (-9, KANDEL), (-8, "flower_pot"), (-7, "cake[bites=5]")):
        V.zet(a, Y + 1, -9, t)
    for a in (-10, -8, -7):
        stoel(V, a, Y, -8, "south", "cherry")
    V.bord(-12, Y + 2, -14, ["HALVERWEGE", "(sinds 1926)"], muur="south")
    V.zet(-12, Y, -6, "hay_block[axis=x]")
    V.zet(-11, Y, -6, plaat("spruce"))
    for (a, c) in ((-9, -6), (-11, -12)):
        G.lamp_hang(V, a, Y + 4, c)
    anker(V, "doorn_keuken", -7, Y, -6, 90, "de slapende keuken")
    anker(V, "doorn_kok", -12, Y, -13, 90, "de kok, halverwege een pannenkoek")
    anker(V, "doorn_pannenkoek_1", -11, Y, -13, 0, "bloem (teller z9_pannenkoek)")
    anker(V, "doorn_pannenkoek_2", -6, Y, -13, 0, "stroop (teller z9_pannenkoek)")
    anker(V, "doorn_pannenkoek_3", -12, Y, -5, 180, "ei onder de slapende kip (op de hooibaal: zachtjes)")
    beweeg(V, "pannenkoek hangt in de lucht", -12, Y + 2, -12, noot="model boven het fornuis")
    # stair hall: sleeping lackeys, carpet
    V.vul(-1, Y, -8, 0, Y, -4, "red_carpet")
    for (a, c, sp, f) in ((3, -4, "potted_red_tulip+cherry_planks", "north"), (-3, -4, "potted_pink_tulip+cherry_planks", "north")):
        N.zet_meubel(V, a, Y, c, sp, f)
    G.lamp_hang(V, 0, Y + 4, -7)
    anker(V, "doorn_hal", 1, Y, -6, 180, "trappenhuis")
    # dormitory
    for k, a in enumerate((-13, -11, -9, -7)):
        N.bed(V, a, F2, -5, "south", ("pink", "light_blue", "yellow", "lime")[k])
        V.zet(a + 1, F2, -4, VAT)
    for k, a in enumerate((-13, -11, -9)):
        N.bed(V, a, F2, -13, "north", ("white", "purple", "pink")[k])
    for (a, c, sp, f) in ((-12, -14, "lantern+barrel", "south"), (-10, -14, "candle+cherry_planks", "south"), (-13, -9, "bookshelf", "east"), (3, -4, "bookshelf", "north"), (2, -4, "lantern+barrel", "north"), (1, -4, VAT, "north"), (-3, -4, "guhs:knuffel_normal[facing=north]+cherry_planks", "north")):
        N.zet_meubel(V, a, F2, c, sp, f)
    V.vul(-4, F2, -9, 1, F2, -7, "pink_carpet")
    N.luchter(V, -8, Y + 13, -9, 2, 2, "spruce")
    N.luchter(V, 0, Y + 13, -8, 2, 2, "spruce")
    anker(V, "doorn_slaapzaal", -3, F2, -8, 90, "slaapzaal van de hofhouding")


def grotetoren(V):
    x, z, r = TX, TZ, TR
    h = FK - Y - 2
    V.omw(x, z, Y - 3, [r + 1] * 3, STEEN)
    V.omw(x, z, Y, [r + 1.2, r + .9, r + .6, r + .3] + [r] * (h - 4), STEEN, hol=2.0)
    for q in (9, 18):
        V.omw(x, z, Y + q, [r + .5], RAND, hol=1.0)
    V.omw(x, z, Y - 1, [r - .5], "smooth_sandstone")
    V.omw(x, z, Y, [5.2] * h, None)
    for k in range(3):
        G_kraag(V, x, z, r + k * .7, FK - 4 + k) if k < 2 else None
        V.omw(x, z, FK - 3 + k, [r + .7 * (k + 1)], STEEN) if k < 2 else None
    V.omw(x, z, FK - 1, [r + 2.0], VLOER)
    V.omw(x, z, FK - 2, [r + 1.4], "stripped_dark_oak_log[axis=x]")
    V.omw(x, z, FK - 2, [5.2], "cherry_planks")
    V.omw(x, z, FK, [r + 2.0] * 8, Mix(("guhs:pleister_perzik", 3), ("guhs:pleister_vanille", 2), ("guhs:pleister_roze", 1), seed=4, vlek=3), hol=1.1)
    V.omw(x, z, FK - 1, [r + 2.1], RAND, hol=1.1)
    V.omw(x, z, FK + 7, [r + 2.1], RAND, hol=1.2)
    for k in range(12):
        a = k / 12 * 2 * PI + PI / 12
        V.vul(x + (r + 1.5) * math.cos(a), FK, z + (r + 1.5) * math.sin(a), x + (r + 1.5) * math.cos(a), FK + 7, z + (r + 1.5) * math.sin(a), "stripped_cherry_log[axis=y]")
    pr = [r + 3.2, r + 2.8] + F.dakprof(r + 2.4, 15, 1.15)
    G.rond_dak(V, x, z, FK + 8, pr, DAK, DAKT, hol=2.2)
    V.omw(x, z, FK + 8, [r + 1.0], "cherry_planks")
    t = FK + 8 + len(pr)
    F.vlaggenstok(V, x, t - 1, z, 4, ((240, 130, 180), (255, 240, 220)), w=3)
    # doors: from the hall (ground), and the stairs
    V.vul(HX2 - 3, Y, -9, HX2 + 4, Y + 2, -8, None)
    V.vul(HX2 - 3, Y - 1, -9, HX2 + 4, Y - 1, -8, "smooth_sandstone")
    V.omw(x, z, Y, [3.1] * (h + 1), STEEN)
    for k, (a, b) in enumerate(((Y, 71), (71, 78), (78, 84), (84, FK))):           # three turns (ring_trap draws at most one)
        g0, g1 = 235 + (a - Y) / (FK - Y) * 1065, 235 + (b - Y) / (FK - Y) * 1065
        N.ring_trap(V, x, z, 3.2, 5.2, a, b, g0, min(g1, g0 + 359.9), "stone_bricks", plaat("stone_brick"), vrij=3, dik=2)
    V.vul(13, Y, -10, 13, Y + 1, -8, STEEN, keep=True)
    for k in range(6):
        g = 280 + k * 160
        yy = int(Y + (g - 235) / 1065 * (FK - Y)) + 2
        a = math.radians(g)
        V.vorm(x - r - 2, yy, z - r - 2, x + r + 2, yy + 1, z + r + 2, lambda A_, Q, C: (np.hypot(A_ - x, C - z) > 4.9) & ((A_ - x) * math.cos(a) + (C - z) * math.sin(a) > 0) & (np.abs(-(A_ - x) * math.sin(a) + (C - z) * math.cos(a)) < .6), "pink_stained_glass", alleen=[i for i, s in enumerate(V.pal) if "stone" in s or "andesite" in s])
    for k in range(4):
        g = 235 + k * 215 + 90
        yy = int(Y + (g - 235) / 1065 * (FK - Y)) + 3
        a = math.radians(g)
        for rr in (4.8, 4.4):
            c = (math.floor(x + rr * math.cos(a)), math.floor(z + rr * math.sin(a)))
            if V.leeg(c[0], yy, c[1]) and "stone" in V.get(x + (rr + 1) * math.cos(a), yy, z + (rr + 1) * math.sin(a)):
                V.zet(c[0], yy, c[1], "glowstone") if False else None
        V.zet(x + 2.8 * math.cos(a), yy, z + 2.8 * math.sin(a), "glowstone")
    for g in (90, 180, 0, 270):
        G.raam(V, x, z, r + 1.4, g, FK + 2, 3, 3, "stripped_cherry_log[axis=y]", "pink_stained_glass_pane", diep=1)
    kamer(V)


def kamer(V):
    """The bed chamber. The bed comes with the model of Doornguhsje: dais and canopy only."""
    x, z, y = math.floor(TX), math.floor(TZ), FK
    N.gat_rand(V, TX, TZ, 3.2, y, 85, 180, "cherry_fence")
    b = V.box(TX - 8, y, TZ - 8, TX + 8, y, TZ + 8)                    # outer railing along the stair hole
    sl, X, YY, Z = b
    d = np.hypot(X + .5 - TX, Z + .5 - TZ)
    g = (np.degrees(np.arctan2(Z + .5 - TZ, X + .5 - TX)) - 85) % 360
    V.put(sl, (d > 5.2) & (d <= 6.35) & (g <= 92), "cherry_fence", X, YY, Z, keep=True)
    # dais in the north-east, canopy on four posts
    bx, bz = x + 1, z - 5
    V.vul(bx - 3, y, bz - 2, bx + 3, y, bz + 2, "cherry_planks", keep=True)
    V.vul(bx - 3, y, bz + 3, bx + 3, y, bz + 3, plaat("cherry"), keep=True)
    for (a, c) in ((-3, -2), (3, -2), (-3, 2), (3, 2)):
        V.vul(bx + a, y + 1, bz + c, bx + a, y + 5, bz + c, "stripped_birch_log[axis=y]", keep=True)
    V.vul(bx - 3, y + 6, bz - 2, bx + 3, y + 6, bz + 2, "guhs:knuffelblok_roze")
    for a in range(bx - 3, bx + 4, 2):
        V.zet(a, y + 5, bz + 2, "guhs:knuffelblok_lavendel")
    V.vul(bx - 2, y + 1, bz - 2, bx + 2, y + 3, bz - 2, "pink_wool", keep=True)
    anker(V, "doorn_doornguhsje", bx, y + 1, bz, 0, "Doornguhsje (model met eigen bed, 5 x 4 vrij op de verhoging)")
    # night stand with the alarm clock, breakfast tower, cushions
    V.zet(x + 5, y, z - 3, "guhs:nachtkastje[facing=west,lit=true]")
    V.bord(x + 6, y + 2, z - 3, ["RRRING", "uitgesteld:", "10 519 200 x"], muur="west") if not V.leeg(x + 7, y + 2, z - 3) else None
    anker(V, "doorn_wekker", x + 4, y, z - 2, 270, "De Wekker op het nachtkastje (z9:wekker, z9:pannenkoek)")
    for k in range(6):
        V.zet(x + 6, y + k, z + 2, ("birch_planks", "guhs:gatenkaas", "birch_planks", "orange_terracotta", "birch_planks", "white_wool")[k])
        V.zet(x + 5, y + k, z + 3, ("birch_planks", "orange_terracotta", "birch_planks", "guhs:gatenkaas")[k]) if k < 4 else None
    V.zet(x + 6, y + 6, z + 2, "cake[bites=0]")
    V.zet(x + 5, y + 4, z + 3, "cake[bites=4]")
    beweeg(V, "ontbijttoren", x + 6, y, z + 2, noot="honderd dienbladen (model), wiebelt")
    for (a, c, kl, f) in ((-5, -3, "pink", "east"), (-6, -2, "yellow", "east"), (-6, 1, "purple", "east")):
        if V.leeg(x + a, y, z + c):
            V.zet(x + a, y, z + c, "guhs:%s_kussen[facing=%s]" % (kl, f))
    for (a, c, kl) in ((-6, -4, "roze"), (-5, -5, "lavendel"), (-6, -3, "boter")):
        if V.leeg(x + a, y, z + c):
            V.zet(x + a, y, z + c, "guhs:knuffelblok_" + kl)
    for (a, c, sp, f) in ((-7, 0, "bookshelf", "east"), (5, 5, "potted_red_tulip+cherry_planks", "north"), (-5, 4, "guhs:knuffel_wolk[facing=east]+cherry_planks", "east")):
        if V.leeg(x + a, y, z + c):
            N.zet_meubel(V, x + a, y, z + c, sp, f)
    N.luchter(V, x, y + 7, z + 1, 1, 2, "spruce")
    V.zet(bx, y + 5, bz, HANG)
    anker(V, "doorn_kamer", x + 3, y, z + 1, 180, "de torenkamer (gebied)")
    anker(V, "doorn_voeteneind", bx - 1, y, bz + 4, 180, "dutje aan het voeteneind; kus (z9:kus)")
    anker(V, "doorn_strook_binnen", x - 4, y, z - 2, 90, "strookje: onder het gooikussen")
    beweeg(V, "gooikussen", bx, y + 2, bz + 2, noot="vliegt bij z9:kus in je gezicht")


# ------------------------------------------------------------------------------------------------ outside
def melk(V):
    """The fence with a hundred milk bottles (25 x 4 candles), west edge."""
    n = 0
    for k in range(25):
        g = 180 - 22 + k * 1.85
        a = math.radians(g)
        x, z = math.floor(35 * math.cos(a)), math.floor(35 * math.sin(a))
        if V.leeg(x, Y, z):
            V.zet(x, Y, z, "spruce_planks" if k % 2 else VAT)
            V.zet(x, Y + 1, z, "white_candle[candles=4,lit=false,waterlogged=false]" if k % 6 else "yellow_candle[candles=4,lit=false,waterlogged=false]")
            n += 1
    V.bord(-33, Y, 14, ["MELKBOER:", "zet maar neer", "ik kom zo.", "Prinses D."], rot=4)
    anker(V, "doorn_melk", -35, Y, 12, 180, "bij de melkflessen")
    anker(V, "doorn_strook_buiten", -36, Y, 8, 270, "strookje: tussen de melkflessen")


def bouw(W, x, y, z):
    V = G.start(sys.modules[__name__], W, x, y, z)
    muren(V)
    hof(V)
    hal(V)
    grotetoren(V)
    heg(V)
    melk(V)
    # roses and ivy on the walls
    rng = np.random.RandomState(4)
    for (a, c, hh) in ((-13, -2, 9), (-6, -2, 6), (3, -2, 8), (-15, -8, 10), (-15, -12, 7), (4, 10, 5), (-9, 11, 5), (9, 11, 5)):
        for k in range(hh):
            b_ = a + round(1.2 * math.sin(k * .8))
            for s in (0, 1):
                V.zet(b_ + (s if abs(c) < 12 and c != -8 else 0), Y + k, c, BLAD("flowering_azalea" if rng.rand() < .3 else "azalea"), keep=True)
    for (a, c, s, h, r) in ((-24, -10, "cherry", 7, 3.4), (-22, 14, "cherry", 7, 3.2), (23, 2, "cherry", 7, 3.4), (0, -25, "cherry", 7, 3.4), (22, 14, "cherry", 6, 3), (-13, 21, "bloei", 5, 2.6), (14, 20, "bloei", 5, 2.6), (14, -24, "cherry", 7, 3)):
        (G.bloeiboom(V, a, c, h, r) if s == "bloei" else G.boom(V, a, c, s, h, r))
    G.decor(V, "02", STRAAL, [("maan", -15, 44, 14), ("ster 1", -3, 47, 7), ("ster 2", 3, 52, 7), ("ster 3", 9, 50, 7), ("ster 4", 15, 48, 7), ("ster 5", 21, 53, 7)], (-2, 4))
    V.vul(0, Y, -(STRAAL - 4), 0, Y + 1, -(STRAAL - 4), None)         # cell of the decor anchor block in the hedge
    G.opruimen(V, STRAAL)
    G.bloemen(V, 120, 18, 30, ("poppy", "red_tulip", "pink_tulip", "lily_of_the_valley", "azure_bluet"), vrij=[(0, 20, 7)])


if __name__ == "__main__":
    G.hoofd(sys.modules[__name__], [(0, 64, 35), (0, 64, 25), (0, 64, 18), (0, 64, 8)], [
        ("02_buiten", (26, 100, 66), (1, 80, -2), 62),
        ("02_noord", (-40, 96, -50), (0, 80, -4), 60),
        ("02_heg", (5, 66.4, 42), (-1, 69, 24), 78),
        ("02_hof", (2, 68, 8.4), (-4, 70, -8), 88),
        ("02_keuken", (-5.4, 66.5, -4.6), (-12, 65, -12), 92, dict(binnen=True)),
        ("02_zaal", (1, 73.5, -4.6), (-9, 72, -10), 92, dict(binnen=True)),
        ("02_kamer", (7.4, 92.6, -2.6), (12, 91, -13), 95, dict(binnen=True)),
        ("02_boven", (0, 124, 30), (0, 64, 2), 62)])
