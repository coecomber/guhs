"""Vadswatt, ronde "fantasy": het platteland voller en epischer.

- heuvels: glooiend terrein met hier en daar terrassen, vlak gehouden onder akkers, kassen en gebouwen.
- hoeves: boerderijgehuchtjes (boerderijhuizen, schuur, ronde silo met uikoepel, vijver, hooibalen, moestuin,
  wei met guhs) aangesloten op het vadsnet.
- vadsleiding: gloeiende pijpleiding op koperen bokjes over het land, met klephuisjes, van de hoeves naar de stad.
- kastoren_rond: ronde, getrapte verticale boerderij (vervangt de rechthoekige kastorens op het land).
- teslatoren: sierlijke teslatoren (achtkante sokkel, taps vakwerk, drie spoelringen, omloop, grote bol met
  stralen, twee satellietspoelen met boogontladingen).
- zeppelinwrak: een herkenbare neergestorte guh-zeppelin (neus in de grond, gescheurde ballon met blootliggende
  ribben, losgeslagen gondel, staartvinnen, propeller, sleepspoor met brokstukken).
"""
import math
import numpy as np
import schemerkit as SK
import vpalet as VP
from vpalet import b, trap, plaat, staaf, ketting
import vbouw as VB
import vhuis as VH
import vmuur as VM
import vland as VL
from vbouw import doos, zet, stoom, vonk, tandwiel, ring, schijf, guhgezicht, kabel, Y0

HOEVES = [(300, -215, "Knabbelhoeve"), (430, -275, "Pluishoeve"), (-90, -380, "Wortelhoeve"), (150, -232, None)]
BOOMGAARDEN = [(190, -205, 236, -180, "appel"), (372, -300, 404, -280, "kers"), (250, -420, 290, -390, "appel"),
               (-60, -340, -20, -310, "kers"), (455, -250, 490, -225, "appel")]
EXTRA_AKKERS = [(330, -196, 368, -176, "minecraft:pink_tulip"), (378, -176, 412, -152, "minecraft:carrots[age=7]"),
                (178, -250, 200, -220, "minecraft:beetroots[age=3]"), (482, -292, 522, -262, "minecraft:potatoes[age=7]")]
VADSLEIDING = [[(430, -275), (372, -236), (300, -215), (268, -180), (244, -150)],
               [(150, -232), (110, -240), (60, -248)]]
PADEN = [[(244, -140), (284, -184), (300, -200), (360, -236), (430, -256), (480, -300)],
         [(300, -215), (322, -260), (330, -330), (335, -425)],
         [(150, -232), (200, -238), (284, -184)]]
BEEK = [(560, -300), (520, -260), (505, -200), (470, -160), (400, -150), (330, -152), (285, -128)]
RONDE_KASTORENS = [(212, -350, 9), (240, -366, 12), (204, -385, 7)]


def _vlakzones():
    import vtech as VT
    z = []
    for (x1, z1, x2, z2, g) in VT.AKKERS + EXTRA_AKKERS:
        z.append((x1, z1, x2, z2))
    vx, vz = VT.VADSKASSEN
    z.append((vx - 42, vz - 30, vx + 42, vz + 30))
    for (x, zz, n) in RONDE_KASTORENS:
        z.append((x - 12, zz - 12, x + 12, zz + 12))
    z.append(VT.PROEFVELD if hasattr(VT, "PROEFVELD") else (300, -470, 470, -300))
    for (x, zz, _) in HOEVES:
        z.append((x - 24, zz - 20, x + 24, zz + 20))
    for (x1, z1, x2, z2, s) in BOOMGAARDEN:
        z.append((x1 - 2, z1 - 2, x2 + 2, z2 + 2))
    import vwereld as VW
    for (x, zz) in VW.MOLENS + VW.SCHUREN:
        z.append((x - 16, zz - 14, x + 16, zz + 14))
    z.append((VT.STUWDAM[0] - 40, VT.STUWDAM[1] - 40, VT.STUWDAM[0] + 40, VT.STUWDAM[1] + 40))
    for (x, zz, _) in VW.BOERDERIJEN:          # [zone 7 kaart] the four older vads farms get a yard too
        z.append((x - 28, zz - 26, x + 28, zz + 26))
    z.append((520, -520, 570, -420))           # [zone 7 kaart] the Zonnekroon meadow
    return z


def heuvels(X, Z):
    """Glooiende heuvels buiten de muur (0 vlak bij de muur en in de vlakke zones), deels in terrassen."""
    n1 = SK.vnoise(X, Z, cell=120, seed=31, oct=3)
    n2 = SK.vnoise(X, Z, cell=38, seed=33, oct=2)
    h = np.clip(n1 + 0.1, 0, None) * 26 + np.clip(n2, 0, None) * 2.5
    dw = np.maximum(np.abs(X), np.abs(Z)) - 250
    h *= np.clip(dw / 45.0, 0, 1)
    h *= (Z < 225)
    vlak = np.zeros(X.shape)
    for (x1, z1, x2, z2) in _vlakzones():
        dx = np.maximum(np.maximum(x1 - X, X - x2), 0)
        dz = np.maximum(np.maximum(z1 - Z, Z - z2), 0)
        d = np.hypot(dx, dz)
        vlak = np.maximum(vlak, np.clip(1 - d / 16.0, 0, 1))
    h *= (1 - vlak)
    # [zone 7 kaart] no 2-block terraces (unclimbable steps in the game; loopcheck VAL)
    return h


# ============================================================================================ hoeve
def silo(W, x, z, y, r=3.2, h=14):
    W.cilinder(x + 0.5, z + 0.5, r, y, y + h, "guhs:vw_silowand" if VP.DECO else b("kkoper1"))
    for yy in range(y + 3, y + h, 4):
        W.cilinder(x + 0.5, z + 0.5, r + 0.4, yy, yy, b("messing"))
    VM.koepel(W, x + 0.5, z + 0.5, y + h + 1, r + 0.4, "ui")
    zet(W, x, y + h - 3, z + int(r + 1), "lamp")


def hoeve(W, cx, cz, naam=None):
    if not W.raakt(cx - 30, Y0 - 2, cz - 26, cx + 30, Y0 + 40, cz + 26):
        return
    seed = cx * 3 + cz
    VH.huis(W, cx - 14, cz - 12, cx - 4, cz - 4, Y0, 11, seed=seed, straat=("s", "o"), hoek=True,
            stijl="vakwerk")
    VH.huis(W, cx - 16, cz - 2, cx - 9, cz + 6, Y0, 8, seed=seed + 1, straat=("o", "s"), stijl="mokka")
    VB.schuur(W, cx + 10, cz - 8, Y0, seed=seed)
    silo(W, cx + 2, cz + 10, Y0, r=3.4, h=15)
    silo(W, cx + 9, cz + 12, Y0, r=2.6, h=11)
    # erf met kinderkopjes, hooibalen, moestuin, vijver
    for x in range(cx - 4, cx + 4):
        for z in range(cz - 4, cz + 5):
            zet(W, x, Y0 - 1, z, "minecraft:cobblestone" if (x + z) % 3 else "minecraft:coarse_dirt")
    for (dx, dz) in ((-2, 6), (-1, 6), (-2, 7), (6, 2), (7, 2), (6, 1)):
        zet(W, cx + dx, Y0, cz + dz, "minecraft:hay_block[axis=y]")
    zet(W, cx - 2, Y0 + 1, cz + 6, "minecraft:hay_block[axis=x]")
    for x in range(cx - 22, cx - 17):
        for z in range(cz - 10, cz + 8):
            zet(W, x, Y0 - 1, z, "akker")
            zet(W, x, Y0, z, ["minecraft:carrots[age=7]", "minecraft:beetroots[age=3]", "minecraft:pink_tulip",
                              "minecraft:potatoes[age=7]"][(z // 2) % 4] if x % 2 else "minecraft:air")
    vx, vz = cx + 18, cz + 10
    for x in range(vx - 6, vx + 7):
        for z in range(vz - 4, vz + 5):
            if ((x - vx) / 6.5) ** 2 + ((z - vz) / 4.5) ** 2 <= 1:
                zet(W, x, Y0 - 1, z, "minecraft:water[level=0]")
                zet(W, x, Y0 - 2, z, "minecraft:clay")
                if (x * 7 + z * 3) % 11 == 0:
                    zet(W, x, Y0, z, "minecraft:lily_pad")
    # wei met hekje en guhs
    for x in range(cx - 4, cx + 22):
        for z in (cz - 22, cz - 14):
            zet(W, x, Y0, z, "minecraft:spruce_fence" if not (z == cz - 14 and x in (cx - 1, cx))
                else "minecraft:spruce_fence_gate[facing=south,in_wall=false,open=false,powered=false]")   # [zone 7 kaart] a gate
    for z in range(cz - 22, cz - 13):
        for x in (cx - 4, cx + 22):
            zet(W, x, Y0, z, "minecraft:spruce_fence")
    for i, (dx, dz, s) in enumerate(((2, -18, "guh"), (9, -19, "guh_wolk"), (15, -17, "guh_snow"), (19, -20, "guh_mint"))):
        W.wguh(cx + dx + 0.5, Y0, cz + dz + 0.5, (i * 70) % 360, skin=s)
    W.wguh(cx + 0.5, Y0, cz + 1.5, 200, skin="guh_golden")
    for (dx, dz) in ((-3, -3), (3, -3), (-3, 4)):
        VB.lantaarnpaal(W, cx + dx, Y0, cz + dz, 3)
    VL.boom(W, cx - 6, cz + 12, "eik", h=6, r=3.5, y=Y0)
    VL.boom(W, cx + 24, cz - 4, "kers", h=5, r=3.2, y=Y0)
    VL.boom(W, cx - 20, cz - 16, "berk", h=7, r=2.6, y=Y0)
    import vtech as VT
    VT.klephuisje(W, cx + 4, cz - 8, Y0 + 3)
    if naam:
        W.label(cx, Y0 + 30, cz, naam)


# ============================================================================================ vadsleiding
def vadsleiding(W, pts, hoog=4, elke=7):
    """Gloeiende pijpleiding over het land op koperen bokjes: per stuk waterpas (als een aquaductje) op de hoogte
    van het hoogste punt eronder, met klephuisjes op de knikken."""
    import vtech as VT
    for (a, c) in zip(pts[:-1], pts[1:]):
        L = math.hypot(c[0] - a[0], c[1] - a[1])
        n = max(1, int(L / elke))
        gs = []
        for i in range(n + 1):
            t = i / n
            x, z = a[0] + (c[0] - a[0]) * t, a[1] + (c[1] - a[1]) * t
            gs.append((x, z, VL.grond(W, math.floor(x), math.floor(z))))
        geldig = [g for (_, _, g) in gs if g is not None]
        if not geldig:
            continue
        y = min(max(geldig), Y0 + 26) + hoog
        if VP.DECO:   # [zone 7 kaart] guhs:vw_gloeibuis on guhs:vw_aquaductpijler bokjes
            VT_ = __import__("vtech")
            VT_.gloeibuis(W, [(a[0], y, a[1]), (c[0], y, c[1])])
            for (x, z, g) in gs:
                if g is None or g >= y:
                    continue
                zet(W, math.floor(x), g - 1, math.floor(z), "steen")
                for yy in range(g, y - 1):
                    zet(W, math.floor(x), yy, math.floor(z), "guhs:vw_aquaductpijler")
                zet(W, math.floor(x), y - 1, math.floor(z), f"guhs:vw_aquaductpijler_kop[aan={VP.aan()}]")
            if gs[-1][2] is not None:
                VT.klephuisje(W, math.floor(c[0]), math.floor(c[1]), y)
            continue
        p_a = (a[0] + 0.5, y + 0.5, a[1] + 0.5)
        p_c = (c[0] + 0.5, y + 0.5, c[1] + 0.5)
        W.buis([p_a, p_c], [0.75, 0.75], b("glas"))
        W.buis([p_a, p_c], [0.4, 0.4], b("gloed"))
        for (x, z, g) in gs:
            if g is None:
                continue
            for yy in range(g, y):
                zet(W, math.floor(x), yy, math.floor(z), "kkoper2" if (yy - g) % 4 else "messing")
            zet(W, math.floor(x), g, math.floor(z), "steen")
            p = (x + 0.5, y + 0.5, z + 0.5)
            W.buis([(p[0] - 0.3, p[1], p[2] - 0.3), (p[0] + 0.3, p[1], p[2] + 0.3)], [1.0, 1.0], b("kkoper"))
        if gs[-1][2] is not None:
            VT.klephuisje(W, math.floor(c[0]), math.floor(c[1]), y)


# ============================================================================================ ronde kastoren
def kastoren_rond(W, cx, cz, n=9, r=6.5, seed=0):
    """Ronde verticale boerderij: glazen kasverdiepingen met groeilicht en gewassen, uitkragende koperen vloeren
    met balkonnetjes, smaller wordend naar boven, met een windrotor en een vadsbol als kroon."""
    hv = 5
    if not W.raakt(cx - r - 6, Y0, cz - r - 6, cx + r + 6, Y0 + n * hv + 30, cz + r + 6):
        return
    gew = ["minecraft:wheat[age=7]", "minecraft:pink_tulip", "minecraft:carrots[age=7]", "minecraft:sweet_berry_bush[age=3]",
           "minecraft:allium", "minecraft:beetroots[age=3]"]
    W.cilinder(cx + 0.5, cz + 0.5, r + 2, Y0 - 1, Y0, b("steen"))
    for f in range(n):
        rr = r - f * 0.28
        y = Y0 + 1 + f * hv
        W.cilinder(cx + 0.5, cz + 0.5, rr + 1.3, y, y, b("kkoper" if f % 2 else "kkoper1"))
        if VP.DECO:   # [zone 7 kaart] guhs:vw_kastorenbalkon on the balcony rim (railing on the outer edge)
            for a in range(int(2 * math.pi * (rr + 1)) + 1):
                t = a / (rr + 1)
                zet(W, math.floor(cx + 0.5 + math.cos(t) * (rr + 0.9)), y, math.floor(cz + 0.5 + math.sin(t) * (rr + 0.9)),
                    f"guhs:vw_kastorenbalkon[facing={VP.richting(math.cos(t), math.sin(t))}]")
        else:
            W.cilinder(cx + 0.5, cz + 0.5, rr + 1.3, y + 1, y + 1, "minecraft:waxed_copper_bars", hollow=0.8)
        W.cilinder(cx + 0.5, cz + 0.5, rr - 1, y, y, b("akker"))
        g = gew[(f + seed) % len(gew)]
        W.cilinder(cx + 0.5, cz + 0.5, rr - 1.2, y + 1, y + 1, g)
        W.cilinder(cx + 0.5, cz + 0.5, rr, y + 1, y + hv - 1, b("kasglas"), hollow=0.9)
        W.cilinder(cx + 0.5, cz + 0.5, 0.9, y + 1, y + hv - 1, b("koper1"))
        zet(W, cx, y + hv - 1, cz, "gloed")
        for a in range(6):
            t = a * math.pi / 3 + f * 0.4
            zet(W, math.floor(cx + 0.5 + math.cos(t) * (rr - 0.2)), y + hv - 1, math.floor(cz + 0.5 + math.sin(t) * (rr - 0.2)), "messing")
    yt = Y0 + 1 + n * hv
    W.cilinder(cx + 0.5, cz + 0.5, r - n * 0.28 + 1.5, yt, yt, b("kkoper"))
    top = VM.koepel(W, cx + 0.5, cz + 0.5, yt + 1, max(2.5, r - n * 0.28), "ui", spits=False)
    for i in range(5):
        zet(W, cx, top + i, cz, staaf("y"))
    c = (cx + 0.5, top + 5.5, cz + 2.5)
    W.bol(c, 1.0, b("messing"))
    for j in range(6):
        a = j * math.pi / 3 + seed
        W.buis([c, (c[0] + math.cos(a) * 6, c[1] + math.sin(a) * 6, c[2])], [0.6, 0.4], b("kkoper"))
    # oogstlift langs de buitenkant
    lx = cx + int(r + 2)
    for y in range(Y0, yt):
        zet(W, lx, y, cz, "rooster" if y % 4 else "kkoper2")
    tandwiel(W, (lx + 0.5, yt + 1.5, cz + 0.5), 2.2, "x", 1, "messing", "koper", tanden=8, spaken=4)


# ============================================================================================ teslatoren
def teslatoren(W, x, z, h=46):
    y0 = VL.grond(W, x, z) or Y0
    if not W.raakt(x - 24, y0 - 2, z - 24, x + 24, y0 + h + 20, z + 24):
        return
    # achtkante, getrapte sokkel met trapjes
    for i, rr in enumerate((9.5, 8.0, 6.5)):
        W.cilinder(x + 0.5, z + 0.5, rr, y0 - 1 + i, y0 - 1 + i, b("steen" if i < 2 else "tuf"))
    for s in (-1, 1):
        for i in range(3):
            zet(W, x + s * (9 - i), y0 - 1 + i, z, trap("steen", "west" if s > 0 else "east"))
    yb = y0 + 2
    # taps vakwerk met vier poten
    for y in range(yb, yb + h):
        t = (y - yb) / h
        w = 5.5 * (1 - t) + 1.5 * t
        for (dx, dz) in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
            zet(W, math.floor(x + 0.5 + dx * w), y, math.floor(z + 0.5 + dz * w), "kkoper" if (y - yb) % 6 else "messing")
        if (y - yb) % 6 == 3:
            for i in range(-int(w), int(w) + 1):
                for (px, pz) in ((i, -w), (i, w), (-w, i), (w, i)):
                    zet(W, math.floor(x + 0.5 + px), y, math.floor(z + 0.5 + pz), "minecraft:waxed_copper_bars")
    # gloeiende kern
    W.cilinder(x + 0.5, z + 0.5, 1.0, yb, yb + h, b("glas"))
    W.cilinder(x + 0.5, z + 0.5, 0.5, yb, yb + h, b("gloed"))
    # drie spoelringen (toroïden)
    for k, f in enumerate((0.3, 0.55, 0.78)):
        yy = yb + int(h * f)
        w = 5.5 * (1 - f) + 1.5 * f
        R = w + 3.5 - k * 0.5
        W.buis([(x + 0.5 + math.cos(a) * R, yy, z + 0.5 + math.sin(a) * R) for a in np.linspace(0, 2 * math.pi, 25)],
               [0.9] * 25, b("kkoper1"))
        W.buis([(x + 0.5 + math.cos(a) * R, yy + 1, z + 0.5 + math.sin(a) * R) for a in np.linspace(0, 2 * math.pi, 25)],
               [0.55] * 25, b("gloed"))
    # omloop met hekje
    yo = yb + int(h * 0.55) - 3
    W.cilinder(x + 0.5, z + 0.5, 6.0, yo, yo, plaat("kkoper2", "top"))
    W.cilinder(x + 0.5, z + 0.5, 6.0, yo + 1, yo + 1, "minecraft:waxed_copper_bars", hollow=0.8)
    W.wguh(x + 4.5, yo + 1, z + 0.5, 90, skin="guh_golden")
    # kroon: schotel + grote bol met stralen
    yk = yb + h
    W.bol((x + 0.5, yk + 1, z + 0.5), 5.5, b("kkoper2"), ry=1.6, ymax=yk + 1)
    W.bol((x + 0.5, yk + 6, z + 0.5), 5.2, b("kkoper1"))
    W.bol((x + 0.5, yk + 6, z + 0.5), 5.4, b("glas"), ymin=yk + 5, ymax=yk + 7)
    for j in range(10):
        a = j * 2 * math.pi / 10
        for e in (-0.5, 0.6):
            p0 = (x + 0.5 + math.cos(a) * 4.8, yk + 6 + e * 3, z + 0.5 + math.sin(a) * 4.8)
            p1 = (x + 0.5 + math.cos(a) * 8.0, yk + 6 + e * 5, z + 0.5 + math.sin(a) * 8.0)
            W.buis([p0, p1], [0.4, 0.4], b("messing"))
            zet(W, math.floor(p1[0]), math.floor(p1[1]), math.floor(p1[2]), "gloed")
    for i in range(4):
        zet(W, x, yk + 11 + i, z, staaf("y"))
    zet(W, x, yk + 15, z, f"guhs:vw_teslabol[aan={VP.aan()}]" if VP.DECO else "gloed")
    vonk(W, x, yk + 6, z, n=40, seed=5)
    vonk(W, x, yk + 12, z, n=20, seed=6)
    # satellietspoelen met boogontladingen (zigzag van gloeiblokken)
    for k, (dx, dz) in enumerate(((16, 6), (-14, 10))):
        sx, sz = x + dx, z + dz
        g = VL.grond(W, sx, sz) or y0
        W.cilinder(sx + 0.5, sz + 0.5, 2.2, g - 1, g, b("steen"))
        W.cilinder(sx + 0.5, sz + 0.5, 1.2, g + 1, g + 12, b("kkoper"))
        for yy in range(g + 2, g + 12, 2):
            if VP.DECO:
                zet(W, sx, yy, sz, f"guhs:vw_spoelring[aan={VP.aan()}]")
            else:
                W.cilinder(sx + 0.5, sz + 0.5, 1.8, yy, yy, b("messing"))
        if VP.DECO:
            zet(W, sx, g + 13, sz, "kkoper")
            zet(W, sx, g + 14, sz, f"guhs:vw_teslabol[aan={VP.aan()}]")
        else:
            W.bol((sx + 0.5, g + 14, sz + 0.5), 2.2, b("kkoper1"))
            zet(W, sx, g + 14, sz, "gloed")
        p0 = np.array([sx + 0.5, g + 15.0, sz + 0.5])
        p1 = np.array([x + 0.5, yk + 4.0, z + 0.5])
        rng = VB.rng_van(sx, sz, 9)
        prev = p0
        for i in range(1, 9):
            t = i / 8
            q = p0 + (p1 - p0) * t + (np.array([rng.uniform(-2, 2), rng.uniform(-1.5, 1.5), rng.uniform(-2, 2)]) if i < 8 else 0)
            if VP.DECO:   # [zone 7 kaart] guhs:vw_ontladingsboog, the zigzag discharge
                for (cx_, cy_, cz_) in VP.lijn4(prev, q):
                    zet(W, cx_, cy_, cz_, f"guhs:vw_ontladingsboog[aan={VP.aan()},axis={'x' if abs(q[0] - prev[0]) >= abs(q[2] - prev[2]) else 'z'}]")
            else:
                W.buis([prev, q], [0.45, 0.45], "minecraft:pearlescent_froglight")
            prev = q
        vonk(W, sx, g + 14, sz, n=10, seed=k)
    W.label(x, yk + 18, z, "De Grote Teslatoren")


# ============================================================================================ zeppelinwrak
def zeppelinwrak(W, x, z):
    """Neergestorte guh-zeppelin: neus schuin in de grond, gescheurde roze ballon met blootliggende koperen
    ribben, de staart met vinnen omhoog, losgeslagen gondel, propeller, sleepspoor met brokstukken."""
    y0 = VL.grond(W, x, z) or Y0
    if not W.raakt(x - 40, y0 - 8, z - 16, x + 40, y0 + 30, z + 16):
        return
    L = 34.0
    hoek = math.radians(16)
    ca, sa = math.cos(hoek), math.sin(hoek)
    # as: van neus (x - L/2, laag) naar staart (x + L/2, hoog)
    neus = np.array([x - L / 2 * ca, y0 - 2.0, z + 0.5])
    def pos(t):  # t in -1..1 langs de ballon
        return neus + np.array([(t + 1) * L / 2 * ca, (t + 1) * L / 2 * sa, 0.0])
    # sleepspoor: geploegde voor met brokstukken
    for i in range(46):
        xx = int(neus[0]) - 2 - i
        for dz in range(-3, 4):
            g = VL.grond(W, xx, z + dz)
            if g is None:
                continue
            zet(W, xx, g - 1, z + dz, "minecraft:coarse_dirt" if abs(dz) < 2 else "minecraft:rooted_dirt")
        if i % 5 == 2:
            g = VL.grond(W, xx, z + (i % 7) - 3) or y0
            zet(W, xx, g, z + (i % 7) - 3, ["kkoper2", "messing", "roze_wol", "minecraft:barrel[facing=up,open=false]"][i % 4])
    # de ballon in stukjes langs de as, met een gat (scheur) halverwege
    rng = VB.rng_van(x, z, 77)
    for k in range(40):
        t = -1 + 2 * k / 39
        c = pos(t)
        R = 7.5 * math.sqrt(max(0.05, 1 - t * t)) + 0.3
        gat = -0.05 < t < 0.35
        rib = k % 4 == 0
        a_ = np.linspace(0, 2 * math.pi, 40, endpoint=False)
        for a in a_:
            if gat and (math.sin(a) > -0.3):
                if rib:
                    zet(W, math.floor(c[0]), math.floor(c[1] + math.sin(a) * R), math.floor(c[2] + math.cos(a) * R), "kkoper3")
                continue
            if rng.rand() < 0.06 and t > -0.3:
                continue
            px, py, pz = c[0] - math.sin(a) * R * sa * 0.2, c[1] + math.sin(a) * R, c[2] + math.cos(a) * R
            k_ = "kkoper" if rib else ("roze_wol" if (k // 2) % 5 else "minecraft:pink_terracotta")
            if VP.DECO:   # [zone 7 kaart] balloon cloth (torn every few strips) and copper ribs
                k_ = "guhs:vw_koperrib[axis=x]" if rib else ("guhs:vw_zeppelinstof[axis=x]" if (k // 2) % 4 else "guhs:vw_zeppelinstof_gescheurd[axis=x]")
            zet(W, math.floor(px), math.floor(py), math.floor(pz), k_)
    # neus: het guh-gezicht, half begraven, en een opgeworpen aardwal
    c = pos(-0.95)
    for dz in (-2, 2):
        zet(W, math.floor(c[0]) - 1, math.floor(c[1]) + 2, math.floor(c[2]) + dz, "zwart")
    zet(W, math.floor(c[0]) - 1, math.floor(c[1]), math.floor(c[2]), "magenta")
    for dz in range(-8, 9):
        for i in range(3):
            g = VL.grond(W, int(neus[0]) - 3 - i, z + dz) or y0
            if abs(dz) < 8 - i * 2:
                zet(W, int(neus[0]) - 3 - i, g, z + dz, "minecraft:coarse_dirt")
    # staartvinnen (kruis) en een stilstaande propeller
    st = pos(0.92)
    for (dy, dz) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        for i in range(1, 7):
            for j in range(4):
                zet(W, math.floor(st[0]) + j, math.floor(st[1] + dy * (i + 3)), math.floor(st[2] + dz * (i + 3)),
                    "roze" if i > 4 else "kkoper1")
    tandwiel(W, (st[0] + 6, st[1], st[2]), 2.6, "x", 1, "messing", "koper", tanden=3, spaken=3, fase=0.5)
    # losgeslagen gondel op zijn kant, met patrijspoorten en een guh die de schade bekijkt
    gx, gz = int(x) - 4, int(z) + 15
    g = VL.grond(W, gx, gz) or y0
    for i in range(-5, 6):
        for j in range(0, 4):
            for d in range(-1, 2):
                zet(W, gx + i, g + j, gz + d + (1 if i > 2 else 0), "kkoper1" if j in (0, 3) or abs(i) == 5 else
                    ("raamlicht" if d == 0 else "glas"))
    for i in (-3, 0, 3):
        zet(W, gx + i, g + 2, gz + 2, "guhs:patrijspoort_koper")
    W.wguh(gx + 0.5, g, gz + 5.5, 200, skin="guh_snow")
    W.wguh(gx + 9.5, g, gz + 3.5, 250, skin="guh")
    for (dx, dz) in ((6, 9), (10, -12), (-12, 12), (16, 10)):
        g2 = VL.grond(W, x + dx, z + dz) or y0
        zet(W, x + dx, g2, z + dz, "minecraft:barrel[facing=up,open=false]")
        zet(W, x + dx + 1, g2, z + dz, "kkoper3")
    stoom(W, int(pos(0.1)[0]), int(pos(0.1)[1]), z, n=8, h=14, dik=1.2)
    W.label(x, y0 + 26, z, "De neergestorte zeppelin")


# ============================================================================================ alles
def platteland_extra(W):
    import vtech as VT
    for (x1, z1, x2, z2, g) in EXTRA_AKKERS:
        VT.akker(W, x1, z1, x2, z2, g, sproeiers=(g != "minecraft:pink_tulip"))
        xm = (x1 + x2) // 2   # [zone 7 kaart] a gap in the hedge (south side) so you can walk into the field
        VL.heg(W, [(xm + 2, z2 + 2), (x2 + 2, z2 + 2), (x2 + 2, z1 - 2), (x1 - 2, z1 - 2), (x1 - 2, z2 + 2), (xm - 2, z2 + 2)])
    for (x1, z1, x2, z2, g) in VT.AKKERS:
        VL.heg(W, [(x1 - 2, z1 - 2), (x2 + 2, z1 - 2)])
    for (x1, z1, x2, z2, s) in BOOMGAARDEN:
        VL.boomgaard(W, x1, z1, x2, z2, s, stap=6, seed=x1)
    for (x, z, n) in HOEVES:
        hoeve(W, x, z, n)
    for p in PADEN:
        VL.pad(W, p, breed=3, lantaarns=9)
    VL.beek(W, BEEK)
    for p in VADSLEIDING:
        vadsleiding(W, p)
    # bosjes, losse bomen en rotspartijen op de heuvels
    if W.raakt(-300, Y0, -620, 620, Y0 + 40, -150):
        rng = VB.rng_van(8, 8, 8)
        for i in range(520):
            x = int(rng.uniform(-280, 600))
            z = int(rng.uniform(-600, -160))
            if VW_in_zone(x, z):
                continue
            g = VL.grond(W, x, z)
            if g is None:
                continue
            v = rng.rand()
            if g > Y0 + 7 and v < 0.35:
                VL.rots(W, x, z, r=2.5 + rng.rand() * 3.5, seed=i)
            elif v < 0.62:
                # bosjes: groepjes van 3-6 bomen
                soort = rng.choice(["eik", "berk", "kers", "azalea", "eik"])
                for j in range(int(rng.randint(2, 6))):
                    VL.boom(W, x + int(rng.randint(-6, 7)), z + int(rng.randint(-6, 7)), soort, seed=i * 7 + j)
            elif v < 0.8:
                VL.struik(W, x, z, rng.choice(["eik", "azalea"]))
            else:
                for j in range(6):
                    xx, zz = x + int(rng.randint(-4, 5)), z + int(rng.randint(-4, 5))
                    gg = VL.grond(W, xx, zz)
                    if gg is not None:
                        zet(W, xx, gg, zz, rng.choice(["minecraft:pink_tulip", "minecraft:allium", "minecraft:oxeye_daisy",
                                                       "minecraft:cornflower", "minecraft:short_grass"]))


_ZONES = None


def VW_in_zone(x, z):
    """Liggen hier gebouwen/akkers (dan geen bomen)?"""
    global _ZONES
    if _ZONES is None:
        _ZONES = _vlakzones()
    if max(abs(x), abs(z)) < 252:
        return True
    for (x1, z1, x2, z2) in _ZONES:
        if x1 - 3 <= x <= x2 + 3 and z1 - 3 <= z <= z2 + 3:
            return True
    return False
