"""Tale 12 De Gelaarsde Guh: the Laarzenkasteel (three giant LEFT boots), the blown-over cardboard castle wall, the test track (counter
clockwise only). Local coordinates round the middle of the field, ground Y = 64.

Main boot (2, -12): shop 66 (with the whole foot), workshop 75 (bridges to both other boots), the Marquis' room 83, hat floor 92,
brim and lookout on the hat (100). Red boot (-20, -8) with mill sails: store with a nose (66), mill room 75. Green boot (21, -10):
guest hall 66, bedroom 75, attic 83. See g3hulp.py for the contract.
"""
import sys

from g3hulp import *  # noqa: F401,F403
import g3hulp as G

MIDDEN = (6084, 99, -1365)
STRAAL = 34
DOOS = (-34, -34, 35, 35, -3, 60)
ankers, beweging = {}, []
LEER_B = Mix(("brown_terracotta", 6), ("packed_mud", 2), ("guhs:pastelbaksteen_mokka", 1), seed=3, vlek=5)
LEER_R = Mix(("red_terracotta", 6), ("guhs:pleister_framboos", 1), seed=4, vlek=5)
LEER_G = Mix(("green_terracotta", 6), ("guhs:pleister_salie", 1), seed=5, vlek=5)
ZOOL = Mix(("dark_oak_planks", 3), ("stripped_dark_oak_log[axis=x]", 1), seed=2)
VOER = Mix(("white_terracotta", 4), ("birch_planks", 2), ("smooth_sandstone", 1), seed=3, vlek=4)
VLOER = Mix(("spruce_planks", 4), ("stripped_spruce_log[axis=x]", 1), seed=2)
FX, FZ = -.60, .80                     # the way the noses point (southwest); every nose bends to the inside: three left boots
R0 = 66                                # feet on the insole
HB, HR, HG = (0.5, -11.5), (-16.5, -12.5), (22.5, -11.5)
F1, F2, F3, HOED = 75, 83, 92, 100
ALLES = None


def terrein(X, Z, h, water, x, y, z, straal=STRAAL):
    return G.vlak(X, Z, h, water, x, y, z, straal)


def lok(x, z, u, v):
    """u = towards the nose, v = sideways (right hand when you look at the nose from the shaft is negative)."""
    return x + u * FX + v * FZ, z + u * FZ - v * FX


def schacht(r, h):
    return [r * (1.0 + .05 * max(0, 1 - k / h * 5) - .10 * math.sin(PI * min(1, k / h * 1.5)) + .20 * (k / h) ** 2) for k in range(h)]


def voet(x, z, r, n=14):
    for k in range(n + 1):
        t = k / n
        cx, cz = lok(x, z, r * 2.45 * t, -r * .70 * t ** 2.2)
        yield t, cx, cz, r * (1.0 - .10 * math.sin(PI * t) - .16 * t), r * (1.30 - .80 * t ** .8 + .14 * t ** 2)


def laars(V, c, h, r, leer, boord, zoom):
    x, z = c
    prof = schacht(r, h)
    y0 = Y + 2
    V.omw(x, z, y0, prof, leer)
    for t, cx, cz, br, ry in voet(x, z, r):
        V.bol(cx, y0, cz, br, leer, ry=ry, rz=br, ymin=y0)
    # sole with heel
    b = V.box(x - r * 3.4, Y, z - r * 3.4, x + r * 3.4, Y + 1, z + r * 3.4)
    sl, X, YY, Z = b
    m = np.zeros(X.shape, bool)
    for t, cx, cz, br, ry in voet(x, z, r, 28):
        m |= np.hypot(X + .5 - cx, Z + .5 - cz) < br + .9
    u = (X + .5 - x) * FX + (Z + .5 - z) * FZ
    V.put(sl, m & ((YY == Y + 1) | (u < r * .55) | (u > r * 1.05)), ZOOL, X, YY, Z)
    V.put(sl, m & (YY == Y) & (u >= r * .55) & (u <= r * 1.05), "spruce_planks", X, YY, Z)
    # turned-down collar
    nb = max(4, int(round(6 * r / 7)))
    V.omw(x, z, y0 + h - nb, [prof[-nb] + 1.0 + .22 * k for k in range(nb)], boord)
    bb = V.box(x - r * 2, y0 + h - nb - 2, z - r * 2, x + r * 2, y0 + h - nb - 1, z + r * 2)
    sl, X, YY, Z = bb
    a = (np.arctan2(Z + .5 - z, X + .5 - x) / (2 * PI) * 16) % 1
    d = np.hypot(X + .5 - x, Z + .5 - z)
    V.put(sl, (d < prof[-nb - 1] + 1.1) & (d > prof[-nb - 1] - .4) & (((YY == y0 + h - nb - 1) & (a < .64)) | ((a > .16) & (a < .48))), boord, X, YY, Z)
    # seam round the shaft, strap with a buckle
    V.omw(x, z, y0 + int(h * .30), [prof[int(h * .3)] + .5], ZOOL, hol=1.2)
    vol = list(range(1, len(V.pal) + 1))
    gx, gz = lok(x, z, r * 1.45, -r * .2)
    V.vorm(x - r * 3, y0, z - r * 3, x + r * 3, y0 + r * 1.6, z + r * 3, lambda A_, Q, C: (np.abs((A_ - x) * FX + (C - z) * FZ - r * 1.45) < .8) & (np.hypot(A_ - gx, C - gz) < r * 1.12), ZOOL, alleen=vol)
    for dx in range(-1, 2):
        for dz in range(-1, 2):
            if dx or dz:
                for q in range(int(y0 + r * 1.7), int(y0), -1):
                    if not V.leeg(gx + dx, q, gz + dz):
                        V.zet(gx + dx, q + (0 if dx and dz else 0), gz + dz, "gold_block")
                        break
    return prof, y0


def uithol(V, c, h, r, prof, y0, dik=1.7, voetdik=1.5):
    """Hollow shaft and foot with a light lining; insole at R0 - 1."""
    x, z = c
    V.omw(x, z, y0, [p - dik + .7 for p in prof[:h - 1]], VOER)
    for t, cx, cz, br, ry in voet(x, z, r, 28):
        V.bol(cx, y0 - .6, cz, br - voetdik, None, ry=max(2.6, ry - voetdik + .4), rz=br - voetdik, ymin=y0)
    V.omw(x, z, y0, [p - dik for p in prof[:h - 1]], None)
    b = V.box(x - r * 3.4, R0 - 1, z - r * 3.4, x + r * 3.4, R0 - 1, z + r * 3.4)
    sl, X, YY, Z = b
    m = np.zeros(X.shape, bool)
    for t, cx, cz, br, ry in voet(x, z, r, 28):
        m |= np.hypot(X + .5 - cx, Z + .5 - cz) < br - .2
    V.put(sl, m, VLOER, X, YY, Z)


def veters(V, c, prof, y0, k0, n):
    """Laces on the front of the shaft, above the instep: crosses of white wool on the leather, a bow on top."""
    x, z = c
    for k in range(n * 2):
        q = k0 + k * 2
        rr = prof[q] + .7
        for a in np.linspace(-.5, .5, 25):
            V.zet(x + rr * (FX * math.cos(a) - FZ * math.sin(a)), y0 + q, z + rr * (FZ * math.cos(a) + FX * math.sin(a)), "white_wool")


def spiegelraam(V, c, r, hoek, y, b=1, h=2):
    G.raam(V, c[0], c[1], r, hoek, y, b, h, "stripped_dark_oak_log[axis=y]", "yellow_stained_glass_pane", diep=3)


def deurpoort(V, c, r, hoek, yv, b=3, h=4):
    """Door opening straight through a round wall towards hoek (0/90/180/270); returns the outside cell."""
    cs, sn = round(math.cos(math.radians(hoek))), round(math.sin(math.radians(hoek)))
    ox, oz = math.floor(c[0]), math.floor(c[1])
    for d in range(int(r) - 4, int(r) + 4):
        for k in range(-(b // 2), b // 2 + 1):
            V.vul(ox + cs * d - sn * k, yv, oz + sn * d + cs * k, ox + cs * d - sn * k, yv + h - 1, oz + sn * d + cs * k, None)
    return ox, oz, cs, sn


def hoofdlaars(V):
    c, h, r = HB, 26, 8.2
    prof, y0 = laars(V, c, h, r, LEER_B, "guhs:pleister_vanille", None)
    uithol(V, c, h, r, prof, y0)
    x, z = c
    top = y0 + h                                                # 92
    for f in (F1, F2):
        rr = prof[f - y0] - 1.2
        V.omw(x, z, f - 1, [rr], VLOER)
    V.omw(x, z, F3 - 1, [prof[-1] + .2], VLOER)
    V.omw(x, z, F3 - 2, [prof[-1] - 1.2], "dark_oak_planks")
    V.omw(x, z, F3 - 2, [prof[-1] + 1.4], "dark_oak_planks", hol=2.6)
    hoed(V, x, z, F3 - 1)
    # stairs along the wall (two wide)
    mt, pl = "spruce_planks", plaat("spruce")
    ri = lambda f: prof[min(f, top - 1) - y0] - 1.75
    N.ring_trap(V, x, z, 3.6, ri(F1 - 4), R0, F1, 200, 490, mt, pl, leuning="spruce_fence")
    N.ring_trap(V, x, z, 3.6, ri(F2 - 2), F1, F2, 215, 475, mt, pl, leuning="spruce_fence")
    N.ring_trap(V, x, z, 3.2, 5.6, F2, F3, 90, 428, mt, pl, leuning="spruce_fence")
    N.gat_rand(V, x, z, 3.6, F1, 410, 480, "spruce_fence")
    N.gat_rand(V, x, z, 3.6, F2, 378, 465, "spruce_fence")
    N.gat_rand(V, x, z, 3.2, F3, 325, 415, "spruce_fence")
    # main door south-east side of the shaft, stairs up to the sole (2 steps)
    ox, oz, _, _ = deurpoort(V, c, r, 0, R0, 3, 4)
    dx = ox + 8
    V.vul(dx - 1, R0, oz - 2, dx - 1, R0 + 4, oz + 2, "stripped_dark_oak_log[axis=y]")
    V.vul(dx - 1, R0, oz - 1, dx - 1, R0 + 3, oz + 1, None)
    V.vul(dx - 1, R0 + 4, oz - 2, dx - 1, R0 + 4, oz + 2, "dark_oak_planks")
    V.vul(dx - 5, R0 - 1, oz - 1, dx + 2, R0 - 1, oz + 1, VLOER)
    V.vul(dx, Y, oz - 1, dx + 2, R0 - 2, oz + 1, ZOOL)
    V.vul(dx, R0, oz - 2, dx + 2, R0, oz - 2, "spruce_fence")
    V.vul(dx, Y, oz - 2, dx + 2, R0 - 1, oz - 2, ZOOL)
    for k in range(2):                                          # steps to the south (the path side)
        V.vul(dx, Y, oz + 2 + k, dx + 2, Y, oz + 2 + k, ZOOL) if k == 0 else None
        V.vul(dx, R0 - 1 - k, oz + 2 + k, dx + 2, R0 - 1 - k, oz + 2 + k, trap("dark_oak", "north"))
        V.vul(dx, R0 - k, oz + 2 + k, dx + 2, R0 + 3, oz + 2 + k, None)
    V.vul(dx + 3, Y, oz - 2, dx + 3, R0 - 1, oz + 1, ZOOL)
    V.vul(dx + 3, R0, oz - 2, dx + 3, R0, oz + 1, "spruce_fence")
    V.zet(dx, R0 + 5, oz + 2, "dark_oak_planks")
    for k in range(-2, 3):
        V.zet(dx, R0 + 5, oz + k, "dark_oak_planks")
    V.bord(dx + 1, R0 + 5, oz - 1, ["SCHOENMAKERIJ", "EN KASTEEL"], muur="east")
    V.bord(dx + 1, R0 + 5, oz, ["DE DRIE", "LINKER-", "LAARZEN"], muur="east")
    V.bord(dx + 1, R0 + 5, oz + 1, ["alle maten", "allemaal", "links"], muur="east")
    V.zet(dx, R0 + 4, oz - 2, HANG) if V.leeg(dx, R0 + 4, oz - 2) else None
    for (g, f) in ((270, F1 + 2), (180, F2 + 2), (270, F2 + 2), (90, F2 + 2), (0, F2 + 2), (270, R0 + 3)):
        G.raam(V, x, z, prof[f - y0] - .4, g, f, 1, 2, "stripped_dark_oak_log[axis=y]", "yellow_stained_glass_pane", diep=2)
    veters(V, c, prof, y0, 12, 2)
    return prof


def hoed(V, x, z, y):
    """Broad hat: walkable brim (feet y + 1), hollow crown with a room, round stairs to the lookout on top, a long feather."""
    kl = Mix(("guhs:dakpan_lavendel", 5), ("purple_terracotta", 1), seed=3, vlek=4)
    V.omw(x, z, y, [12.4], kl)
    V.omw(x, z, y - 1, [11.6], "guhs:dakpan_lavendel")
    V.omw(x, z, y + 1, [12.5], "guhs:dakpan_lavendel_muur" if A.bestaat("guhs:dakpan_lavendel_muur") else "dark_oak_fence", hol=1.0)
    # turned-up side in the east
    V.vorm(x - 13, y, z - 13, x + 14, y + 4, z + 13, lambda A_, Q, C: (np.hypot(A_ - x, C - z) > 11.6) & (np.hypot(A_ - x, C - z) < 13.2) & (A_ - x > 5.5) & (Q - y < 1.2 + (A_ - x - 5.5) * .55), kl)
    prof = [7.2, 7.3, 7.2, 7.0, 6.9, 6.9, 7.1, 7.2]
    V.omw(x, z, y + 1, prof, kl)
    V.omw(x, z, y + 1, [7.8, 7.8], "gold_block", hol=1.2)
    V.omw(x, z, y + 1, [p - 1.1 for p in prof[:7]], None)
    V.omw(x, z, y + 8, [7.3], VLOER)
    V.omw(x, z, y + 9, [7.4], "dark_oak_fence", hol=1.0)
    # door of the crown to the south, window to the north
    X, Z = math.floor(x), math.floor(z)
    V.vul(X - 1, y + 1, Z + 4, X + 1, y + 3, Z + 8, None)
    V.vul(X - 1, y, Z + 4, X + 1, y, Z + 8, "guhs:dakpan_lavendel")
    V.vul(X - 2, y + 4, Z + 7, X + 2, y + 4, Z + 7, "gold_block")
    for q in (-4, 4):
        V.vul(X + q, y + 4, Z - 7, X + q, y + 5, Z - 3, None) if False else None
    V.vul(X, y + 4, Z - 7, X, y + 5, Z - 6, "yellow_stained_glass")
    # outside stairs round the crown, from the brim to the top
    N.ring_trap(V, x, z, 6.9, 10.2, y + 1, y + 9, 115, 345, "guhs:dakpan_lavendel", "guhs:dakpan_lavendel_plaat[type=bottom,waterlogged=false]", onder=y + 1, buiten="dark_oak_fence")
    V.vorm(x - 11, y + 9, z - 11, x + 11, y + 11, z + 11, lambda A_, Q, C: (np.hypot(A_ - x, C - z) > 6.0) & (np.hypot(A_ - x, C - z) < 10.2) & (np.abs(np.degrees(np.arctan2(C - z, A_ - x)) % 360 - 348) < 9), None)
    V.vorm(x - 11, y + 8, z - 11, x + 11, y + 8, z + 11, lambda A_, Q, C: (np.hypot(A_ - x, C - z) > 6.0) & (np.hypot(A_ - x, C - z) < 10.3) & (np.abs(np.degrees(np.arctan2(C - z, A_ - x)) % 360 - 349) < 10), "dark_oak_planks")
    # feather: a curved quill with barbs of white wool, slabs and fences
    P = [(x + 6.5, y + 1, z + 6.6), (x + 9.5, y + 7, z + 6.5), (x + 9.5, y + 12.5, z + 4.5), (x + 5, y + 16, z + 2), (x - 2, y + 16.4, z + 0), (x - 7.5, y + 14, z - 2)]
    q = []
    for i in range(len(P) - 1):
        for t in np.linspace(0, 1, 8, endpoint=False):
            p0, p1, p2, p3 = (np.array(P[j], float) for j in (max(i - 1, 0), i, i + 1, min(i + 2, len(P) - 1)))
            q.append(.5 * ((2 * p1) + (-p0 + p2) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t * t + (-p0 + 3 * p1 - 3 * p2 + p3) * t ** 3))
    q.append(np.array(P[-1], float))
    for i in range(len(q) - 1):
        t = i / len(q)
        b = 2.3 * math.sin(PI * (.10 + .86 * t)) ** .8
        for s in np.arange(-b, b + .1, .5):
            V.zet(q[i][0] + s * .3, q[i][1] + (0 if abs(s) < 1 else -abs(s) * .5), q[i][2] + s, "white_wool" if (i + int(abs(s) * 2)) % 5 else "pink_wool", keep=True)
    for a, c in zip(q[:-1], q[1:]):
        for (a_, b_, c_, _) in V.lijn(a, c):
            V.zet(a_, b_, c_, "guhs:pleister_vanille")
    G.anker(V, "laars_hoed", X, y + 9, Z, 180, "uitkijkpunt: de hoed van het Laarzenkasteel")
    G.anker(V, "laars_rand", X, y + 1, Z + 10, 0, "op de hoedrand")
    G.beweeg(V, "hoedveer", x, y + 14, z, noot="wiegt zachtjes; nu blokken")


def wieken(V, x, y, z, L=10):
    """Sails in the x-y plane (blocks): cross of spruce with cloths of wool, the word LINKS on signs at the hub."""
    kl = ("red", "white", "blue", "yellow")
    V.vul(x, y, z - 4, x, y, z + 1, "stripped_dark_oak_log[axis=z]")
    for k, (ux, uy) in enumerate(((1, 0), (0, 1), (-1, 0), (0, -1))):
        vx, vy = -uy, ux
        for q in range(1, L + 1):
            V.zet(x + ux * q, y + uy * q, z, "stripped_spruce_log[axis=%s]" % ("x" if ux else "y"))
            if q >= 3:
                for s in (1, 2):
                    V.zet(x + ux * q + vx * s, y + uy * q + vy * s, z, kl[k] + "_wool")
        for q in (3, 6, 10):
            V.zet(x + ux * q + vx * 3, y + uy * q + vy * 3, z, "spruce_fence")
    V.zet(x, y, z, "gold_block")
    V.zet(x, y, z + 1, "gold_block")
    G.beweeg(V, "wieken", x, y, z, straal=L + 1, as_="z", noot="molenwieken van de rode laars (linksom!), nu blokken")


def rodelaars(V):
    c, h, r = HR, 17, 5.2
    prof, y0 = laars(V, c, h, r, LEER_R, "guhs:pleister_boter", None)
    uithol(V, c, h, r, prof, y0)
    x, z = c
    V.omw(x, z, F1 - 1, [prof[F1 - y0] - 1.0], VLOER)
    # mill cap
    V.omw(x, z, y0 + h, [r - .2] * 3, Mix(("spruce_planks", 3), ("stripped_spruce_log[axis=y]", 1), seed=2))
    V.omw(x, z, y0 + h - 1, [r - 1.2] * 4, None)
    G.rond_dak(V, x, z, y0 + h + 3, F.dakprof(r + 1.2, 8, .85), "guhs:dakpan_kersrood", "guhs:dakpan_kersrood_trap", hol=1.6)
    X, Z = math.floor(x), math.floor(z)
    wieken(V, X, y0 + h + 1, Z + 10, 9)
    V.vul(X, y0 + h + 1, Z + 4, X, y0 + h + 1, Z + 9, "stripped_dark_oak_log[axis=z]")
    # inside stairs
    N.wentel(V, X - 1, Z - 1, R0, F1, 0, 1, "spruce_planks", plaat("spruce"), hoek0=1, paal="stripped_spruce_log[axis=y]")
    # door to the east, steps
    ox, oz, _, _ = deurpoort(V, c, r, 0, R0, 1, 3)
    ingang(V, ox + 6, oz)
    for (g, f) in ((270, R0 + 3), (180, F1 + 2), (90, F1 + 2)):
        G.raam(V, x, z, prof[f - y0] - .4, g, f, 1, 2, diep=2)
    veters(V, c, prof, y0, 9, 1)


def ingang(V, dx, oz):
    """Small doorway in the east wall: jamb, landing on the sole, two steps down to the east."""
    V.vul(dx - 1, R0, oz - 1, dx - 1, R0 + 3, oz + 1, "stripped_dark_oak_log[axis=y]")
    V.vul(dx - 1, R0, oz, dx - 1, R0 + 2, oz, None)
    N.deur(V, dx - 1, R0, oz, "west", "spruce")
    V.zet(dx - 1, R0 + 2, oz, "dark_oak_planks")
    V.vul(dx - 4, R0 - 1, oz - 0, dx - 1, R0 - 1, oz, VLOER)
    V.vul(dx, Y, oz - 1, dx, R0 - 1, oz + 1, ZOOL)
    V.vul(dx, R0, oz - 1, dx + 3, R0 + 3, oz + 1, None)
    V.vul(dx + 1, Y, oz - 1, dx + 1, Y, oz + 1, ZOOL)
    V.vul(dx + 1, R0 - 1, oz - 1, dx + 1, R0 - 1, oz + 1, trap("dark_oak", "west"))
    V.vul(dx + 2, Y, oz - 1, dx + 2, Y, oz + 1, trap("dark_oak", "west"))


def groenelaars(V):
    c, h, r = HG, 20, 5.8
    prof, y0 = laars(V, c, h, r, LEER_G, "guhs:pleister_perzik", None)
    uithol(V, c, h, r, prof, y0)
    x, z = c
    V.omw(x, z, F1 - 1, [prof[F1 - y0] - 1.0], VLOER)
    V.omw(x, z, F2 - 1, [prof[F2 - y0 - 1] - 1.0], VLOER)
    G.rond_dak(V, x, z, y0 + h, [prof[-1] + 2.0] + F.dakprof(prof[-1] + 1.4, 11, 1.15), "guhs:dakpan_mint", "guhs:dakpan_mint_trap", hol=1.7)
    F.vlaggenstok(V, x, y0 + h + 10, z, 4, ((214, 60, 70), (246, 226, 160)), w=3)
    N.wentel(V, math.floor(x) - 1, math.floor(z) - 1, R0, F2, 0, 1, "spruce_planks", plaat("spruce"), hoek0=1, paal="stripped_spruce_log[axis=y]")
    ox, oz, _, _ = deurpoort(V, c, r, 0, R0, 1, 3)
    ingang(V, ox + 6, oz)
    for (g, f) in ((270, R0 + 3), (90, F1 + 2), (0, F1 + 2), (270, F2 + 1), (0, F2 + 1)):
        G.raam(V, x, z, prof[f - y0] - .4, g, f, 1, 2, diep=2)
    veters(V, c, prof, y0, 9, 1)


def bruggen(V):
    """Lace bridges on floor F1: from the main boot west to the red one and east to the green one (level, with rope railings)."""
    xb, zb = math.floor(HB[0]), math.floor(HB[1])
    for (c2, s) in ((HR, -1), (HG, 1)):
        x2, z2 = math.floor(c2[0]), math.floor(c2[1])
        zz = zb + (2 if s < 0 else 1)
        # openings
        a, b = xb + s * 4, x2 - s * 3
        for x in range(min(a, b), max(a, b) + 1):
            binnen = math.hypot(x + .5 - HB[0], zz + .5 - HB[1]) < 5.6 or math.hypot(x + .5 - c2[0], zz + .5 - c2[1]) < 4.2
            V.vul(x, F1, zz - 1, x, F1 + 2, zz + 1, None)
            if not binnen:
                V.vul(x, F1 - 1, zz - 1, x, F1 - 1, zz + 1, "spruce_planks" if x % 3 else "stripped_spruce_log[axis=z]")
                buiten = math.hypot(x + .5 - HB[0], zz + .5 - HB[1]) > 8.6 and math.hypot(x + .5 - c2[0], zz + .5 - c2[1]) > 6.6
                if buiten:
                    for q in (-2, 2):
                        V.zet(x, F1 - 1, zz + q, "stripped_dark_oak_log[axis=x]")
                        V.zet(x, F1, zz + q, "birch_fence")
                        V.zet(x, F1 + 1, zz + q, "white_wool" if x % 2 else "birch_fence")
                        if x % 2:
                            V.zet(x, F1 + 1, zz + q, "birch_fence")
                else:
                    for q in (-2, 2):
                        V.vul(x, F1 - 1, zz + q, x, F1 + 3, zz + q, "stripped_dark_oak_log[axis=y]")
                    V.vul(x, F1 + 3, zz - 1, x, F1 + 3, zz + 1, "dark_oak_planks")
            else:
                V.vul(x, F1 - 1, zz - 1, x, F1 - 1, zz + 1, VLOER, keep=True)


def meubels(V):
    x, z = math.floor(HB[0]), math.floor(HB[1])
    # ---- shop: shaft + foot. Three pedestals in the foot
    L = lambda u, v: tuple(math.floor(q) for q in lok(HB[0], HB[1], u, v))
    for (u, v, t, kl) in ((9.5, 3.0, "LINKS", "brown"), (12.0, -1.5, "MEEST LINKS", "red"), (9.5, -5.0, "OOK LINKS", "green")):
        a, c = L(u, v)
        if V.leeg(a, R0, c):
            V.zet(a, R0, c, "quartz_pillar[axis=y]")
            V.zet(a, R0 + 1, c, kl + "_wool")
            V.zet(a, R0 + 2, c, plaat("smooth_quartz"))
            V.bord(a + 1, R0, c, [t], muur="east") if V.leeg(a + 1, R0, c) else None
            beweeg(V, "linkerlaars op sokkel (model)", a, R0 + 2, c, kleur=kl)
    # racks of boots (shelves) along the walls of the shaft
    for (a, c, sp, f) in ((0, -6, "bookshelf", "south"), (-1, -6, VAT, "south"), (1, -6, VAT, "south"), (-6, 2, "brown_wool+spruce_planks", "east"), (-6, 1, "red_wool+spruce_planks", "east"), (-6, 0, "green_wool+spruce_planks", "east"), (2, 6, "lantern+barrel", "north"), (3, 5, "brown_wool+barrel", "north")):
        if V.leeg(x + a, R0, z + c) and V.leeg(x + a, R0 + 1, z + c):
            N.zet_meubel(V, x + a, R0, z + c, sp, f)
    for k in range(3):                                         # counter
        V.zet(x - 1 + k, R0, z + 3, "dark_oak_planks")
    V.zet(x - 1, R0 + 1, z + 3, KANDEL)
    V.zet(x + 1, R0 + 1, z + 3, "flower_pot")
    for (u, v) in ((6, 0), (12, 0), (9, -4), (9, 3), (15, -4), (4, 5), (4, -5)):
        a, c = L(u, v)
        for yy in range(R0 + 8, R0 + 2, -1):
            if V.leeg(a, yy, c) and not V.leeg(a, yy + 1, c):
                V.zet(a, yy, c, HANG)
                break
    lamp_hang(V, x, F1 - 4, z)
    V.bord(x - 2, R0 + 3, z - 6, ["ALLE MATEN", "ALLE LINKS"], muur="south") if not V.leeg(x - 2, R0 + 3, z - 7) else None
    a, c = L(15.5, -6.5)
    anker(V, "laars_links", x, R0, z + 2, 0, "Laarzenmaker Links achter de toonbank")
    anker(V, "laars_winkel", x + 2, R0, z + 1, 90, "in de winkel")
    # ---- workshop
    yy = F1
    for (a, c, sp, f) in ((0, -5, "crafting_table", "south"), (1, -5, "smithing_table", "south"), (-1, -5, VAT, "south"), (2, -5, "loom[facing=south]", "south"), (-2, -5, "lantern+barrel", "south"), (0, 5, "brown_wool+spruce_planks", "north"), (1, 5, "stonecutter[facing=north]", "north"), (2, 5, "lantern+barrel", "north")):
        if V.leeg(x + a, yy, z + c) and V.leeg(x + a, yy + 1, z + c):
            N.zet_meubel(V, x + a, yy, z + c, sp, f)
    lamp_hang(V, x, F2 - 3, z)
    # ---- the Marquis' room: throne, rug, a sack with a hole
    yy = F2
    V.vul(x - 2, yy, z - 2, x + 2, yy, z + 2, "red_carpet", keep=True)
    V.zet(x, yy, z - 5, "guhs:koningstroon[facing=south,royal=true]")
    V.zet(x - 2, yy, z - 5, "lantern[hanging=false,waterlogged=false]")
    V.zet(x + 2, yy, z - 5, "gold_block")
    V.zet(x + 1, yy, z - 5, VAT)
    V.bord(x + 1, yy + 1, z - 5, ["De zak", "van de Markies", "(met gat)"], rot=0)
    lamp_hang(V, x, F3 - 5, z)
    anker(V, "laars_markieskamer", x, yy, z, 180, "kamer van de Markies")
    # ---- crown of the hat: attic
    yy = F3
    for (a, c, sp, f) in ((-4, -3, "bookshelf", "south"), (4, 3, VAT, "west"), (-5, 1, "lantern+barrel", "east"), (-4, 3, "guhs:knuffel_golden[facing=east]+spruce_planks", "east")):
        if V.leeg(x + a, yy, z + c) and V.leeg(x + a, yy + 1, z + c):
            N.zet_meubel(V, x + a, yy, z + c, sp, f)
    lamp_hang(V, x, yy + 5, z)
    # ---- red boot: store; nose with the strip
    x, z = math.floor(HR[0]), math.floor(HR[1])
    L = lambda u, v: tuple(math.floor(q) for q in lok(HR[0], HR[1], u, v))
    for (u, v, sp) in ((6, 2.4, VAT), (6, -3, "hay_block[axis=y]"), (8, 2.2, "lantern+barrel"), (10, -4.8, "lantern+barrel")):
        a, c = L(u, v)
        if V.leeg(a, R0, c) and V.leeg(a, R0 + 1, c):
            N.zet_meubel(V, a, R0, c, sp)
    a, c = L(11.2, -2.2)
    anker(V, "laars_strook_buiten", a, R0, c, 45, "strookje: in de neus van de tweede laars")
    yy = F1
    for (a, c, sp, f) in ((0, -4, VAT, "south"), (1, -4, "hay_block[axis=y]", "south"), (-1, -4, "lantern+barrel", "south"), (0, 0, "stripped_oak_log[axis=y]", "south")):
        if V.leeg(x + a, yy, z + c):
            N.zet_meubel(V, x + a, yy, z + c, sp, f)
    V.vul(x, yy, z, x, yy + 5, z, "stripped_oak_log[axis=y]")
    V.zet(x - 1, yy, z, plaat("stone"))
    V.zet(x + 1, yy + 3, z, HANG) if False else None
    anker(V, "laars_molen", x - 2, yy, z, 90, "molenkamer van de rode laars")
    # ---- green boot: hall for the king, bedroom, attic
    x, z = math.floor(HG[0]), math.floor(HG[1])
    L = lambda u, v: tuple(math.floor(q) for q in lok(HG[0], HG[1], u, v))
    for (u, v, sp) in ((6, 2.4, "bookshelf"), (6, -3, "lantern+barrel"), (9, 1.5, "potted_red_tulip+spruce_planks")):
        a, c = L(u, v)
        if V.leeg(a, R0, c) and V.leeg(a, R0 + 1, c):
            N.zet_meubel(V, a, R0, c, sp)
    a, c = L(8, -1)
    anker(V, "laars_groen", a, R0, c, 0, "voorkamer van de groene laars")
    yy = F1
    if V.leeg(x, yy, z - 4) and V.leeg(x, yy, z - 3):
        N.bed(V, x, yy, z - 3, "north", "green")
    N.zet_meubel(V, x + 1, yy, z - 4, "lantern+barrel", "south")
    N.zet_meubel(V, x - 1, yy, z - 4, "bookshelf", "south")
    yy = F2
    N.zet_meubel(V, x, yy, z - 4, "lantern+barrel", "south")
    N.zet_meubel(V, x - 1, yy, z - 4, VAT, "south")
    V.zet(x + 2, yy, z + 1, "hay_block[axis=y]")
    anker(V, "laars_groen_zolder", x + 1, yy, z + 1, 180, "zolder van de groene laars")


def muur(V):
    """The cardboard castle wall of variant A, blown over: it lies on its back in the grass, towers to the south."""
    x0, z0 = -24, 13
    karton = Mix(("guhs:pleister_mokka", 3), ("brown_terracotta", 1), seed=3)

    def zet(i, j, s):                                          # i = along the wall, j = height of the wall (now lying)
        a, c = x0 + i, z0 + j
        if math.hypot(a + .5, c + .5) > STRAAL - 1.2:
            return
        V.zet(a, Y - 1, c, s)
    for i in range(20):
        for j in range(17):
            kl = None
            if j <= 8:
                kl = "white_concrete"
                if (j in (2, 5) and (i + j * 2) % 5 < 2):
                    kl = "light_gray_concrete"
                if j == 8:
                    kl = "light_gray_concrete" if i % 4 < 2 else "white_concrete"
            for (cx, h, r, dak) in ((4, 11, 2, "blue_concrete"), (10, 13, 3, "red_concrete"), (16, 10, 2, "purple_concrete")):
                if abs(i - cx) <= r and j <= h:
                    kl = "white_concrete" if j < h else "light_gray_concrete"
                    if j in (4, 5, 9) and abs(i - cx) <= (1 if r == 3 else 0):
                        kl = "black_concrete" if i != cx or j == 4 else "yellow_concrete"
                if h < j and abs(i - cx) <= (r + 1 - (j - h - 1)) and j - h - 1 <= r + 1:
                    kl = dak
            if kl:
                zet(i, j, kl)
    # cardboard rim: a low edge of slabs, so you see it has a thickness (still no step)
    for i in range(20):
        a, c = x0 + i, z0 - 1
        V.zet(a, Y - 1, c, karton)
    for j in range(9):
        for i in (-1, 20):
            V.zet(x0 + i, Y - 1, z0 + j, karton)
    # broken props and three rope rings
    for (a, c) in ((-21, 10), (-15, 11), (-9, 11)):
        V.zet(a, Y, c, "spruce_fence")
        V.zet(a, Y + 1, c, "spruce_fence")
    for k, (a, c) in enumerate(((-20, 24), (-14, 27), (-8, 24))):
        V.zet(a, Y, c, "guhs:vadstouw[axis=x]")
        anker(V, "laars_touw_%d" % (k + 1), a, Y, c + 1, 180, "touw %d om de kartonnen muur overeind te trekken" % (k + 1))
    V.bord(-25, Y, 11, ["KASTEELMUUR", "echt steen", "(niet vouwen)"], rot=14)
    V.bord(-4, Y, 16, ["DIT IS DE", "ACHTERKANT"], rot=3)
    anker(V, "laars_muur", -12, Y, 11, 0, "voor de omgewaaide muur")
    beweeg(V, "kartonnen kasteelmuur", -14, Y, 13, maat="20 breed, 17 hoog", noot="ligt plat in het gras (blokken op vloerhoogte, x -24..-5, z 13..29); na z9:muur per kijker een model dat overeind staat op z 13")


def baan(V):
    """Test track, counterclockwise only."""
    x, z, r = 18.5, 17.5, 8
    V.vorm(x - 12, Y - 1, z - 12, x + 12, Y - 1, z + 12, lambda X, Q, Z: np.abs(np.hypot(X - x, Z - z) - r) < 1.6, Mix(("packed_mud", 3), ("smooth_sandstone", 2), seed=3))
    V.vorm(x - 12, Y - 1, z - 12, x + 12, Y - 1, z + 12, lambda X, Q, Z: (np.abs(np.abs(np.hypot(X - x, Z - z) - r) - 2.0) < .45), Mix(("red_concrete", 1), ("white_concrete", 1), seed=1))
    for k in range(12):
        a = k / 12 * 2 * PI
        px, pz = x + r * math.cos(a), z + r * math.sin(a)
        V.zet(px, Y - 1, pz, "brown_terracotta")
        V.zet(px + .9 * math.sin(a), Y - 1, pz - .9 * math.cos(a), "brown_terracotta")
    V.bord(18, Y, 17, ["TESTRONDJE", "alleen", "LINKSOM"], rot=8)
    V.zet(19, Y, 17, "brown_wool")
    V.zet(19, Y + 1, 17, plaat("birch"))
    V.bord(10, Y, 11, ["PER STUK", "Paar = 2 links"], rot=2)
    anker(V, "laars_testrondje", 18, Y, 25, 90, "start van het testrondje (straal 8 rond 18,5 / 17,5; linksom)")
    anker(V, "laars_strook_binnen", 26, Y, 17, 0, "strookje: op het testrondje (alleen linksom te halen)")
    beweeg(V, "testrondje", 18, Y, 17, straal=8, noot="linksom op twee linkerlaarzen")


def bouw(W, x, y, z):
    V = G.start(sys.modules[__name__], W, x, y, z)
    G.pad(V, [(4, 32), (4, 22), (7, 12), (8, 2), (9, -6)], 3)
    G.pad(V, [(9, 8), (12, 12)], 2)
    hoofdlaars(V)
    rodelaars(V)
    groenelaars(V)
    bruggen(V)
    meubels(V)
    muur(V)
    baan(V)
    G.pad(V, [(9, 8), (24, 4), (30, -2), (31, -10)], 2)
    G.pad(V, [(9, -6), (13, -18), (4, -24), (-8, -22), (-12, -12)], 2)
    anker(V, "laars", 7, Y, 10, 180, "voor het Laarzenkasteel")
    anker(V, "laars_gelaarsd", 5, Y, 12, 0, "De Gelaarsde Guh")
    anker(V, "laars_markies", 10, R0, -12, 0, "Markies van Kaasbas op het bordes")
    anker(V, "laars_grootspraak", 13, Y, 8, 0, "Reus Grootspraak (4,2 hoog, buiten)")
    anker(V, "laars_nogmeer", 8, Y, 14, 180, "Koning Nog-Meer op bezoek")
    G.decor(V, "12", STRAAL, [("wolk op steel links", -15, 40, 12), ("wolk op steel rechts", 15, 46, 12)], (1, 24))
    for (a, c, t) in ((0, 18, ["DIT GRAS:", "VAN DE", "MARKIES"]), (29, 10, ["DIT OOK"]), (-29, 2, ["DEZE BOOM", "OOK"])):
        V.bord(a, Y, c, t, rot=0)
    for (a, c, s, h, r) in ((12, -28, "oak", 8, 3.6), (-9, -28, "cherry", 7, 3.4), (28, -18, "birch", 7, 3)):
        if math.hypot(a, c) + r < STRAAL - 1:
            G.boom(V, a, c, s, h, r)
    V.vul(11, Y, -10, 11, Y + 1, -10, ZOOL, keep=True)
    for (a, c) in ((-16, -7), (-13, -9)):
        V.vul(a, R0, c, a, R0 + 1, c, "spruce_planks", keep=True)
    G.bloemen(V, 110, 8, 32, vrij=[(18.5, 17.5, 11), (-14, 20, 13)])


if __name__ == "__main__":
    G.hoofd(sys.modules[__name__], [(4, 64, 33)], [
        ("12_buiten", (-12, 92, 62), (1, 78, -4), 62),
        ("12_noord", (38, 100, -52), (1, 78, -6), 56),
        ("12_ooghoogte", (10, 66.4, 26), (1, 80, -10), 84),
        ("12_winkel", (4, 69.4, -9), (-9, 66.6, 4), 92, dict(binnen=True)),
        ("12_markies", (2.5, 85.8, -8), (2, 84.6, -17), 92, dict(binnen=True)),
        ("12_hoed", (14, 104, 6), (2, 94, -12), 80),
        ("12_muur", (-14, 76, 40), (-14, 64, 16), 60)])
