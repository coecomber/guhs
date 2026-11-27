"""Bouwstenen voor Vadswatt (zone 7). Alles in wereldcoördinaten van een schemerkit.Wereld (x oost, z zuid).

Primitieven: doos, zet, pijp (koperen buis langs rechte stukken), tandwiel, guhrad (reuzenloopwiel), stoom (roze
damp als deeltjes), guhgezicht, lantaarnpaal, kabel (doorhangend), mast.
Gebouwen: huis (steampunk-rijtjeshuis), schoorsteen, centrale, wijstoren, station, markt, klokkentoren, gieterij,
academie, kraan, raderboot, muur, poort, ophaalbrug, sluis, windmolen, schuur, tramcabine.
"""
import math
import numpy as np
import vpalet as VP
from vpalet import b, trap, plaat, staaf, ketting

Y0 = 64  # straatniveau


def rng_van(*a):
    h = 2166136261
    for v in a:
        h = ((h ^ (int(v * 7919) & 0xFFFFFFFF)) * 16777619) & 0xFFFFFFFF
    return np.random.RandomState(h % (2 ** 31))


def doos(W, x1, y1, z1, x2, y2, z2, k, keep=False):
    W.wfill(x1, y1, z1, x2, y2, z2, b(k), keep=keep)


def zet(W, x, y, z, k, keep=False):
    if W.binnen(x, y, z):
        W.wset(x, y, z, b(k), keep=keep)


def leeg(W, x1, y1, z1, x2, y2, z2):
    W.wfill(x1, y1, z1, x2, y2, z2, "minecraft:air")


# ======================================================================================== deeltjes
def stoom(W, x, y, z, n=9, h=16, seed=0, dik=1.0, wind=(0.6, 0.25)):
    """Roze stoompluim (alleen wakker)."""
    if VP.STIL:
        return
    r = rng_van(x, y, z, seed)
    n = n * 2
    for i in range(n):
        t = i / max(1, n - 1)
        yy = y + 1 + t * h
        xx = x + 0.5 + wind[0] * t * h * 0.5 + r.uniform(-0.6, 0.6) * (0.5 + t * 2)
        zz = z + 0.5 + wind[1] * t * h * 0.5 + r.uniform(-0.6, 0.6) * (0.5 + t * 2)
        g = (0.9 + t * 2.6) * dik
        kl = (255, int(176 + 50 * t), int(218 + 25 * t))
        W.deeltjes.append((xx, yy, zz, kl, g, 0.0, "stoom"))


def vonk(W, x, y, z, n=6, seed=0, kl=(255, 140, 220)):
    if VP.STIL:
        return
    r = rng_van(x, y, z, seed, 3)
    for i in range(n):
        W.deeltjes.append((x + 0.5 + r.uniform(-2, 2), y + r.uniform(-1, 2.5), z + 0.5 + r.uniform(-2, 2), kl, 0.25,
                           1.2, "stip"))


# ======================================================================================== primitieven
def pijp(W, pts, k="koper1", flens="beitel", kijkglas=True, elke=7):
    """Koperen buis (1 blok dik) langs as-gerichte rechte stukken. Flenzen en roze kijkglaasjes om de zoveel blokken."""
    n = 0
    for (a, c) in zip(pts[:-1], pts[1:]):
        L = int(max(abs(c[0] - a[0]), abs(c[1] - a[1]), abs(c[2] - a[2])))
        for i in range(L + 1):
            t = i / max(L, 1)
            x, y, z = (round(a[j] + (c[j] - a[j]) * t) for j in range(3))
            kk = k
            if n % elke == elke - 1:
                kk = flens
            if kijkglas and n % (elke * 2) == elke:
                kk = "gloed"
            zet(W, x, y, z, kk)
            n += 1


def dunne_pijp(W, x, y1, z, y2):
    for y in range(int(y1), int(y2) + 1):
        zet(W, x, y, z, staaf("y"))


def _vlak(W, c, R, as_, d):
    """Box + lokale (u, v, w)-coördinaten voor een schijf met normaal as_."""
    cx, cy, cz = c
    if as_ == "z":
        bx = W._box(cx - R - 2, cy - R - 2, cz - d, cx + R + 2, cy + R + 2, cz + d)
    elif as_ == "x":
        bx = W._box(cx - d, cy - R - 2, cz - R - 2, cx + d, cy + R + 2, cz + R + 2)
    else:
        bx = W._box(cx - R - 2, cy - d, cz - R - 2, cx + R + 2, cy + d, cz + R + 2)
    if bx is None:
        return None
    sl, (x, y, z) = bx
    if as_ == "z":
        u, v, w = x - cx, y - cy, z - cz
    elif as_ == "x":
        u, v, w = z - cz, y - cy, x - cx
    else:
        u, v, w = x - cx, z - cz, y - cy
    return sl, u, v, w, (x, y, z)


def tandwiel(W, c, R, as_="z", dik=1, k="messing", k_naaf="koper", tanden=None, spaken=6, fase=0.0):
    """Tandwiel als schijf: rand + tanden + spaken + naaf. dik = dikte in blokken."""
    r_ = _vlak(W, c, R + 2.5, as_, dik / 2.0 + 0.01)
    if r_ is None:
        return
    sl, u, v, w, xyz = r_
    rr = np.hypot(u, v)
    a = np.arctan2(v, u) + fase
    n = tanden or max(6, int(R * 1.1))
    vlak_m = np.abs(w) <= dik / 2.0
    rand = (rr <= R) & (rr >= R - 1.6)
    tand = (rr > R) & (rr <= R + 2.0) & (((a * n / (2 * math.pi)) % 1.0) < 0.45)
    sp = np.zeros_like(rr, bool)
    for i in range(spaken):
        t = i * 2 * math.pi / spaken - fase
        d = np.abs(-math.sin(t) * u + math.cos(t) * v)
        sp |= (d < 0.75) & ((math.cos(t) * u + math.sin(t) * v) > 0) & (rr < R - 1)
    naaf = rr <= max(1.2, R * 0.22)
    W._schrijf(sl, vlak_m & (rand | tand | sp), b(k), False, None, xyz)
    W._schrijf(sl, vlak_m & naaf, b(k_naaf), False, None, xyz)


def ring(W, c, R, as_="z", dik=1, k="koper", breedte=1.6):
    r_ = _vlak(W, c, R + 1, as_, dik / 2.0 + 0.01)
    if r_ is None:
        return
    sl, u, v, w, xyz = r_
    rr = np.hypot(u, v)
    W._schrijf(sl, (np.abs(w) <= dik / 2.0) & (rr <= R) & (rr >= R - breedte), b(k), False, None, xyz)


def schijf(W, c, R, as_="z", dik=1, k="roze"):
    r_ = _vlak(W, c, R + 1, as_, dik / 2.0 + 0.01)
    if r_ is None:
        return
    sl, u, v, w, xyz = r_
    W._schrijf(sl, (np.abs(w) <= dik / 2.0) & (np.hypot(u, v) <= R), b(k), False, None, xyz)


def guhgezicht(W, cx, cy, cz, kant, s=1.0, huid="roze_wol", oor=True):
    """Rond guh-gezichtje op een gevel. kant = (dx, dz) waar het gezicht naartoe kijkt. s = schaal (1 = 5 breed)."""
    dx, dz = kant
    R = 2.6 * s
    as_ = "z" if dz else "x"
    schijf(W, (cx, cy, cz), R, as_, 1, huid)
    ux, uz = (1, 0) if dz else (0, 1)
    f = (dx, dz)

    def p(u, v, k):
        zet(W, cx + ux * u + f[0], cy + v, cz + uz * u + f[1], k)
    e = max(1, round(1.0 * s))
    for sx in (-1, 1):
        for i in range(e):
            p(sx * round(1.2 * s), round(0.5 * s) - i, "zwart")
    p(0, -round(0.7 * s), "magenta")
    if oor:
        for sx in (-1, 1):
            zet(W, cx + ux * sx * round(2.0 * s), cy + round(2.6 * s), cz + uz * sx * round(2.0 * s), huid)
            zet(W, cx + ux * sx * round(2.2 * s), cy + round(3.2 * s), cz + uz * sx * round(2.2 * s), huid)


def lantaarnpaal(W, x, y, z, h=4):
    for i in range(h):
        zet(W, x, y + i, z, "minecraft:dark_oak_fence")
    zet(W, x, y + h, z, "lantaarn")


def kabel(W, p0, p1, doorzak=4.0, k=None, stap=0.5):
    """Doorhangende kabel (ketting) tussen twee wereldpunten."""
    p0, p1 = np.array(p0, float), np.array(p1, float)
    L = np.linalg.norm(p1 - p0)
    n = int(L / stap) + 1
    as_ = "x" if abs(p1[0] - p0[0]) >= abs(p1[2] - p0[2]) else "z"
    soort = "copper_chain" if not VP.STIL else "oxidized_copper_chain"
    vorig = None
    for i in range(n + 1):
        t = i / n
        p = p0 + (p1 - p0) * t
        p[1] -= doorzak * 4 * t * (1 - t)
        cel = (math.floor(p[0]), math.floor(p[1]), math.floor(p[2]))
        # [zone 7 kaart] fill every diagonal step with axis steps (x / z first, then y): no loose diagonal pieces
        stukken = [cel] if vorig is None else VP.lijn4(vorig, cel)[1:]
        for c in stukken:
            if k:
                zet(W, c[0], c[1], c[2], k)
            else:
                d = (c[0] - vorig[0], c[1] - vorig[1], c[2] - vorig[2]) if vorig is not None else (1 if as_ == "x" else 0, 0, 0)
                a_ = "y" if d[1] else ("x" if d[0] else ("z" if d[2] else as_))
                zet(W, c[0], c[1], c[2], ketting(a_, soort))
            vorig = c
        if not stukken:
            vorig = cel


def mast(W, x, z, y0, h, arm=3, as_="x", k="koper2"):
    """Kabelmast: koperen paal met dwarsarm en twee isolatorlampjes."""
    for y in range(y0, y0 + h):
        zet(W, x, y, z, "minecraft:waxed_oxidized_copper_grate" if (y - y0) % 5 == 4 else k)
    for i in range(-arm, arm + 1):
        zet(W, x + (i if as_ == "x" else 0), y0 + h, z + (i if as_ == "z" else 0), plaat("kkoper2", "top"))
    for s in (-arm, arm):
        zet(W, x + (s if as_ == "x" else 0), y0 + h - 1, z + (s if as_ == "z" else 0), "lamp")


# ======================================================================================== gebouwen
GEVELS = [("baksteen", "baksteen"), ("hout", "balk"), ("baksteen_mokka", "baksteen"), ("kkoper1", "beitel"),
          ("baksteen", "kkoper"), ("kkoper2", "rooster2"), ("baksteen_donker", "baksteen"), ("hout", "baksteen")]
DAKEN = ["kkoper", "kkoper1", "kkoper2", "kkoper3", "kkoper3", "kkoper2"]


def huis(W, x1, z1, x2, z2, y0, h, seed=0, dak=None, terras=None, schoorsteen=True, pijpen=True, gezicht=False):
    """Steampunk-stadshuis op [x1,x2] x [z1,z2] (inclusief), h = muurhoogte. Vol gebouwd; ramen met licht erachter."""
    if not W.raakt(x1 - 3, y0 - 1, z1 - 3, x2 + 3, y0 + h + 14, z2 + 3):
        return
    r = rng_van(x1, z1, seed)
    onder = r.choice(["baksteen", "baksteen_donker", "baksteen", "steen"])
    gevel, accent = GEVELS[r.randint(len(GEVELS))]
    doos(W, x1, y0, z1, x2, y0 + 3, z2, onder)
    doos(W, x1, y0 + 4, z1, x2, y0 + h - 1, z2, gevel)
    # verdiepingsbanden + hoekbalken
    for yb in range(y0 + 4, y0 + h, 4):
        for (xa, za, xb, zb) in ((x1, z1, x2, z1), (x1, z2, x2, z2), (x1, z1, x1, z2), (x2, z1, x2, z2)):
            doos(W, xa, yb, za, xb, yb, zb, accent)
    for (cx, cz) in ((x1, z1), (x1, z2), (x2, z1), (x2, z2)):
        doos(W, cx, y0 + 4, cz, cx, y0 + h - 1, cz, accent)
    # ramen op alle vier gevels
    lit = 0.72
    for (kant, vaste, a, bb) in (("n", z1, x1, x2), ("s", z2, x1, x2), ("w", x1, z1, z2), ("o", x2, z1, z2)):
        for u in range(a + 2, bb - 1, 3):
            for yv in range(y0 + 1, y0 + h - 2, 4):
                if yv == y0 + 1 and r.rand() < 0.35:
                    continue  # deur/blinde plek beneden
                aan = r.rand() < lit
                for dy in (0, 1):
                    if kant in "ns":
                        x, z, zi = u, vaste, (vaste + (1 if kant == "n" else -1))
                        zet(W, x, yv + dy, z, "glas")
                        zet(W, x, yv + dy, zi, "raamlicht" if aan else "zwart")
                    else:
                        x, z, xi = vaste, u, (vaste + (1 if kant == "w" else -1))
                        zet(W, x, yv + dy, z, "glas")
                        zet(W, xi, yv + dy, z, "raamlicht" if aan else "zwart")
    top = y0 + h
    soort = dak or r.choice(["zadel", "zadel", "plat", "zadel", "mansarde"])
    if terras is not None:
        soort = "plat" if terras else soort
    dk = DAKEN[r.randint(len(DAKEN))]
    if soort == "plat":
        doos(W, x1, top, z1, x2, top, z2, "baksteen")
        doos(W, x1 + 1, top, z1 + 1, x2 - 1, top, z2 - 1, "hout")
        for (xa, za, xb, zb) in ((x1, z1, x2, z1), (x1, z2, x2, z2), (x1, z1, x1, z2), (x2, z1, x2, z2)):
            doos(W, xa, top + 1, za, xb, top + 1, zb, "minecraft:dark_oak_fence")
        dakterras(W, x1 + 1, z1 + 1, x2 - 1, z2 - 1, top + 1, r)
    else:
        langs_x = (x2 - x1) >= (z2 - z1)
        span = (z2 - z1) if langs_x else (x2 - x1)
        half = span // 2 + 1
        for i in range(half + 1):
            y = top + i
            if langs_x:
                za, zb = z1 - 1 + i, z2 + 1 - i
                if za > zb:
                    break
                if za == zb:
                    doos(W, x1 - 1, y, za, x2 + 1, y, za, plaat(dk))
                    break
                doos(W, x1 - 1, y, za, x2 + 1, y, za, trap(dk, "south"))
                doos(W, x1 - 1, y, zb, x2 + 1, y, zb, trap(dk, "north"))
                if zb - za > 1:
                    doos(W, x1, y, za + 1, x2, y, zb - 1, gevel)
            else:
                xa, xb = x1 - 1 + i, x2 + 1 - i
                if xa > xb:
                    break
                if xa == xb:
                    doos(W, xa, y, z1 - 1, xa, y, z2 + 1, plaat(dk))
                    break
                doos(W, xa, y, z1 - 1, xa, y, z2 + 1, trap(dk, "east"))
                doos(W, xb, y, z1 - 1, xb, y, z2 + 1, trap(dk, "west"))
                if xb - xa > 1:
                    doos(W, xa + 1, y, z1, xb - 1, y, z2, gevel)
        if soort == "mansarde" or r.rand() < 0.3:
            # dakkapel met rond roze raampje
            mx, mz = (x1 + x2) // 2, (z2 + 1 if langs_x else (z1 + z2) // 2)
            if langs_x:
                doos(W, mx - 1, top, z2 - 1, mx + 1, top + 2, z2, gevel)
                zet(W, mx, top + 1, z2, "glas")
                zet(W, mx, top + 1, z2 - 1, "raamlicht")
                doos(W, mx - 1, top + 3, z2 - 1, mx + 1, top + 3, z2, plaat(dk))
    if schoorsteen:
        n = 1 + r.randint(3)
        for i in range(n):
            sx = int(r.randint(x1 + 1, max(x1 + 2, x2)))
            sz = int(r.randint(z1 + 1, max(z1 + 2, z2)))
            sh = top + (z2 - z1) // 2 + 2 + r.randint(4)
            doos(W, sx, top, sz, sx, sh, sz, "baksteen")
            zet(W, sx, sh + 1, sz, "rooster" if r.rand() < 0.5 else "kkoper2")
            if r.rand() < 0.22:
                stoom(W, sx, sh + 1, sz, n=5, h=8 + r.randint(6), seed=i, dik=0.7)
    if pijpen:
        # pijpen langs een gevel, roze kijkglaasjes
        kant = r.randint(4)
        for i in range(1 + r.randint(2)):
            if kant < 2:
                z = z1 - 1 if kant == 0 else z2 + 1
                x = int(r.randint(x1, x2 + 1))
                pijp(W, [(x, y0, z), (x, top - 1, z)], k=r.choice(["koper1", "koper2", "koper"]))
            else:
                x = x1 - 1 if kant == 2 else x2 + 1
                z = int(r.randint(z1, z2 + 1))
                pijp(W, [(x, y0, z), (x, top - 1, z)], k=r.choice(["koper1", "koper2", "koper"]))
    # gevellampje / reclamebord met guh-gezicht
    if gezicht or r.rand() < 0.12:
        if (z2 - z1) >= 6 or (x2 - x1) >= 6:
            guhgezicht(W, (x1 + x2) // 2, y0 + h - 4, z2 + 1, (0, 1), s=0.8, huid="roze_wol")


def dakterras(W, x1, z1, x2, z2, y, r):
    """Tuintje op een plat dak: bakken met groen en bloemen, duivenhok, stoomfluit, lampjes."""
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            v = r.rand()
            if v < 0.16:
                zet(W, x, y, z, "minecraft:azalea_leaves[persistent=true,distance=1,waterlogged=false]")
            elif v < 0.24:
                zet(W, x, y, z, r.choice(["minecraft:pink_tulip", "minecraft:allium", "minecraft:peony[half=lower]",
                                          "minecraft:poppy", "minecraft:cornflower"]))
            elif v < 0.28:
                zet(W, x, y, z, "minecraft:flower_pot")
    if x2 - x1 >= 3 and z2 - z1 >= 3 and r.rand() < 0.6:
        # duivenhok
        hx, hz = x1, z1
        doos(W, hx, y, hz, hx + 1, y + 1, hz + 1, "hout")
        doos(W, hx, y + 2, hz, hx + 1, y + 2, hz + 1, plaat("kkoper2"))
        zet(W, hx + 1, y + 1, hz + 1, "minecraft:dark_oak_trapdoor[facing=south,half=top,open=true,powered=false,waterlogged=false]")
    if r.rand() < 0.5:
        sx, sz = x2, z2
        for i in range(3):
            zet(W, sx, y + i, sz, staaf("y"))
        zet(W, sx, y + 3, sz, "messing")
        stoom(W, sx, y + 3, sz, n=4, h=5, dik=0.6)
    zet(W, (x1 + x2) // 2, y, z2, "lantaarn")


# ======================================================================================== de Centrale
def guhrad(W, c, R, D, fase=0.0):
    """Reuzen-Guhrad: een loopwiel (trommel) met as langs z. c = middelpunt, R = straal, D = diepte."""
    cx, cy, cz = c
    for zz in (cz - D / 2, cz + D / 2):
        ring(W, (cx, cy, zz), R, "z", 1.2, "messing", 2.2)
        ring(W, (cx, cy, zz), R - 2.2, "z", 1.2, "koper1", 1.2)
        tandwiel(W, (cx, cy, zz), R * 0.34, "z", 1, "koper", "messing", spaken=6, fase=fase)
        # spaken van naaf naar rand
        for i in range(8):
            t = i * math.pi / 4 + fase
            pts = [(cx + math.cos(t) * R * 0.34, cy + math.sin(t) * R * 0.34, zz),
                   (cx + math.cos(t) * (R - 2), cy + math.sin(t) * (R - 2), zz)]
            W.buis(pts, [0.7, 0.7], b("koper2"))
    # treeplanken langs de binnenkant (waar de radguhs lopen): om en om koper en roze glas
    n = int(2 * math.pi * R / 2.2)
    for i in range(n):
        t = i * 2 * math.pi / n + fase
        x = cx + math.cos(t) * (R - 1.0)
        y = cy + math.sin(t) * (R - 1.0)
        k = "gloed" if i % 3 == 0 else ("kkoper" if i % 2 else "hout")
        for zi in range(int(cz - D / 2), int(cz + D / 2) + 1):
            zet(W, math.floor(x), math.floor(y), zi, k)
    # as
    W.buis([(cx, cy, cz - D / 2 - 7), (cx, cy, cz + D / 2 + 2)], [1.6, 1.6], b("messing"))
    guhgezicht(W, math.floor(cx), math.floor(cy), math.floor(cz + D / 2 + 3), (0, 1), s=1.6, huid="roze_wol")


def centrale(W, cx=0, cz=0, y0=Y0):
    """De Grote Vadscentrale: koperen kathedraal (schip oost-west), reuzen-Guhrad aan de zuidgevel,
    vier schoorstenen, glazen koepel op de kruising, kleine torentjes en buizen."""
    if not W.raakt(cx - 70, y0, cz - 60, cx + 70, y0 + 130, cz + 70):
        return
    # bordes
    doos(W, cx - 52, y0, cz - 34, cx + 52, y0 + 1, cz + 46, "steen")
    doos(W, cx - 50, y0 + 2, cz - 32, cx + 50, y0 + 2, cz + 44, "glad")
    yb = y0 + 3
    # schip (oost-west) en transept (noord-zuid)
    for (x1, z1, x2, z2, h) in ((cx - 44, cz - 14, cx + 44, cz + 14, 36), (cx - 16, cz - 30, cx + 16, cz + 22, 36)):
        doos(W, x1, yb, z1, x2, yb + 9, z2, "baksteen")
        doos(W, x1, yb + 10, z1, x2, yb + h, z2, "kkoper1")
        doos(W, x1, yb + 10, z1, x2, yb + 10, z2, "messing")
        doos(W, x1, yb + h, z1, x2, yb + h, z2, "messing")
    # hoge spitsramen + steunberen
    for x in range(cx - 40, cx + 41, 8):
        if abs(x - cx) <= 18:
            continue
        for z, zi, s in ((cz - 14, cz - 13, -1), (cz + 14, cz + 13, 1)):
            doos(W, x - 1, yb + 3, z, x + 1, yb + 30, z, "glas")
            doos(W, x - 1, yb + 3, zi, x + 1, yb + 30, zi, "raamlicht")
            zet(W, x, yb + 31, z, "glas")
            zet(W, x, yb + 31, zi, "raamlicht")
            # steunbeer
            xb = x + 4
            doos(W, xb, yb, z + s, xb, yb + 20, z + s * 3, "baksteen")
            for i in range(4):
                doos(W, xb, yb + 21 + i * 2, z + s * (3 - i), xb, yb + 22 + i * 2, z + s * (3 - i), "kkoper2")
            zet(W, xb, yb + 21, z + s * 4, "lamp")
    # zadeldaken van oxiderend koper
    for (x1, z1, x2, z2, langs_x) in ((cx - 45, cz - 15, cx + 45, cz + 15, True), (cx - 17, cz - 31, cx + 17, cz + 23, False)):
        top = yb + 37
        half = ((z2 - z1) if langs_x else (x2 - x1)) // 2
        for i in range(half + 1):
            y = top + i
            if langs_x:
                doos(W, x1, y, z1 + i, x2, y, z1 + i, trap("kkoper3", "south"))
                doos(W, x1, y, z2 - i, x2, y, z2 - i, trap("kkoper3", "north"))
                doos(W, x1 + 1, y, z1 + i + 1, x2 - 1, y, z2 - i - 1, "kkoper2")
            else:
                doos(W, x1 + i, y, z1, x1 + i, y, z2, trap("kkoper3", "east"))
                doos(W, x2 - i, y, z1, x2 - i, y, z2, trap("kkoper3", "west"))
                doos(W, x1 + i + 1, y, z1 + 1, x2 - i - 1, y, z2 - 1, "kkoper2")
    # glazen koepel op de kruising (trommel + koepel met koperen ribben)
    ky = yb + 37
    W.cilinder(cx, cz - 4, 17, ky, ky + 14, b("kkoper1"))
    for i in range(16):
        t = i * 2 * math.pi / 16
        x, z = cx + math.cos(t) * 17, cz - 4 + math.sin(t) * 17
        doos(W, math.floor(x), ky + 3, math.floor(z), math.floor(x), ky + 11, math.floor(z), "glas")
    doos_ring = ky + 15
    W.cilinder(cx, cz - 4, 18, doos_ring, doos_ring, b("messing"))
    W.bol((cx, doos_ring, cz - 4), 16.5, b("glas"), ry=20, hollow=1.2, ymin=doos_ring + 1)
    W.bol((cx, doos_ring, cz - 4), 15.0, b("raamlicht"), ry=18.5, hollow=1.0, ymin=doos_ring + 1)
    for i in range(12):
        t = i * 2 * math.pi / 12
        pts = []
        for j in range(13):
            ph = j * (math.pi / 2) / 12
            pts.append((cx + math.cos(t) * 16.8 * math.cos(ph), doos_ring + 20.3 * math.sin(ph), cz - 4 + math.sin(t) * 16.8 * math.cos(ph)))
        W.buis(pts, [0.6] * len(pts), b("kkoper"))
    # lantaarn + spits op de koepel
    lt = doos_ring + 20
    W.cilinder(cx, cz - 4, 3, lt, lt + 5, b("messing"))
    W.cilinder(cx, cz - 4, 2, lt + 1, lt + 4, b("gloed"))
    for i in range(6):
        zet(W, cx, lt + 6 + i, cz - 4, staaf("y"))
    zet(W, cx, lt + 12, cz - 4, "lamp")
    # vier schoorstenen (de hoogste punten van de stad)
    for (sx, sz) in ((cx - 36, cz - 22), (cx + 36, cz - 22), (cx - 30, cz + 24), (cx + 30, cz + 24)):
        hs = y0 + 124 + (6 if sx < cx else 0)
        W.cilinder(sx, sz, 3.6, yb, hs, b("baksteen"))
        for yy in range(yb + 12, hs, 12):
            W.cilinder(sx, sz, 4.2, yy, yy + 1, b("kkoper2"))
        W.cilinder(sx, sz, 4.6, hs, hs + 2, b("kkoper"), hollow=1.4)
        W.cilinder(sx, sz, 3.2, hs, hs + 1, b("gloed"))
        stoom(W, sx, hs + 2, sz, n=26, h=60, dik=2.8, seed=sx)
    # vier hoektorentjes van het transept
    for (tx, tz) in ((cx - 16, cz - 30), (cx + 16, cz - 30), (cx - 16, cz + 22), (cx + 16, cz + 22)):
        W.cilinder(tx, tz, 3, yb, yb + 52, b("baksteen"))
        W.cilinder(tx, tz, 3.4, yb + 36, yb + 37, b("messing"))
        for i in range(6):
            W.cilinder(tx, tz, 3.4 - i * 0.6, yb + 53 + i, yb + 53 + i, b("kkoper3"))
        zet(W, tx, yb + 59, tz, "lamp")
    # het reuzen-Guhrad voor de zuidgevel, in een messing wieg
    gy = y0 + 48
    gz = cz + 32
    # [zone 7 kaart] the Guhrad itself + its cradle are the contraption slice's moving GUHRAD (anchor 0, Y0+32, 30): no static copy
    if getattr(W, "statisch_guhrad", False):
        guhrad(W, (cx, gy, gz), 40, 8)
    # tandwielen die het rad aan het gebouw koppelen
    tandwiel(W, (cx - 26, y0 + 20, cz + 24), 8, "z", 2, "messing", "koper")
    tandwiel(W, (cx + 26, y0 + 20, cz + 24), 8, "z", 2, "messing", "koper", fase=0.2)
    tandwiel(W, (cx - 40, y0 + 26, cz + 16), 5, "z", 1, "koper1", "messing")
    tandwiel(W, (cx + 40, y0 + 26, cz + 16), 5, "z", 1, "koper1", "messing")
    # dikke vadsbuizen van de centrale naar de stad
    for s in (-1, 1):
        for i, yy in enumerate((y0 + 6, y0 + 8)):
            pijp(W, [(cx + s * 45, yy, cz - 6 + i * 4), (cx + s * 66, yy, cz - 6 + i * 4), (cx + s * 66, y0 + 1, cz - 6 + i * 4)],
                 k="koper", elke=5)
    # grote deur onder het rad
    doos(W, cx - 3, yb, cz + 14, cx + 3, yb + 7, cz + 14, "hout")
    W.label(cx, y0 + 100, cz, "De Grote Vadscentrale")
    W.label(cx, gy, gz + 8, "het reuzen-Guhrad")


# ======================================================================================== Wijstoren
def toeter(W, x, y, z, kant, L=4):
    """Omroeptoeter: grijze trechter die naar buiten wijst."""
    dx, dz = kant
    for i in range(L):
        r = 0 if i < L - 2 else (1 if i == L - 2 else 2)
        px, pz = x + dx * i, z + dz * i
        for u in range(-r, r + 1):
            for v in range(-r, r + 1):
                if abs(u) + abs(v) > r + (1 if r == 2 else 0):
                    continue
                k = "zwart" if (i == L - 1 and abs(u) < r and abs(v) < r) else ("grauw" if i < L - 1 else "grauw2")
                if dx:
                    zet(W, px, y + v, pz + u, k)
                else:
                    zet(W, px + u, y + v, pz, k)


def wijstoren(W, cx, cz, y0=Y0):
    """De grauwe Wijstoren van Kanselier Wijsneus: smalle getrapte toren vol omroeptoeters, posters en een wijzende hand."""
    if not W.raakt(cx - 20, y0, cz - 20, cx + 20, y0 + 120, cz + 20):
        return
    doos(W, cx - 12, y0, cz - 12, cx + 12, y0 + 1, cz + 12, "grauw_steen")
    lagen = ((8, 30), (6, 24), (5, 20), (3, 14))
    y = y0 + 2
    for (r, h) in lagen:
        doos(W, cx - r, y, cz - r, cx + r, y + h - 1, cz + r, "grauw")
        for (xa, xb) in ((cx - r, cx - r), (cx + r, cx + r)):
            for zz in range(cz - r + 2, cz + r - 1, 3):
                doos(W, xa, y + 2, zz, xb, y + h - 4, zz, "grauw2")
        for zz_ in (cz - r, cz + r):
            for xx in range(cx - r + 2, cx + r - 1, 3):
                doos(W, xx, y + 2, zz_, xx, y + h - 4, zz_, "grauw2")
        doos(W, cx - r - 1, y + h - 1, cz - r - 1, cx + r + 1, y + h - 1, cz + r + 1, "grauw_steen")
        # toeters op elke hoek en midden
        for (kx, kz) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            for off in (-r + 1, r - 1):
                if kx:
                    toeter(W, cx + kx * (r + 1), y + h - 5, cz + off, (kx, 0), L=3 + (r > 4))
                else:
                    toeter(W, cx + off, y + h - 5, cz + kz * (r + 1), (0, kz), L=3 + (r > 4))
        y += h
    # posters (wit papier met grauwe wijsvinger-vlek) op de onderste laag
    for zz in (cz + 9,):
        for xx in range(cx - 6, cx + 7, 4):
            doos(W, xx - 1, y0 + 5, zz, xx + 1, y0 + 8, zz, "papier")
            zet(W, xx, y0 + 7, zz, "grauw2")
            zet(W, xx, y0 + 6, zz, "zwart")
    # bovenop: een grote grauwe hand die wijst
    hy = y
    doos(W, cx - 2, hy, cz - 2, cx + 2, hy + 6, cz + 2, "grauw")
    doos(W, cx - 2, hy + 7, cz - 2, cx + 2, hy + 8, cz + 1, "grauw")
    doos(W, cx - 1, hy + 7, cz + 2, cx + 1, hy + 8, cz + 10, "grauw")  # wijsvinger naar het zuiden
    doos(W, cx - 1, hy + 9, cz + 9, cx + 1, hy + 9, cz + 10, "grauw2")
    for i in range(5):
        toeter(W, cx - 3, hy + 2 + i, cz - 1 + (i % 2), (-1, 0), L=3)
        toeter(W, cx + 3, hy + 2 + i, cz - 1 + (i % 2), (1, 0), L=3)
    W.label(cx, hy + 12, cz, "De Wijstoren (Wijsneus)")


# ======================================================================================== overige landmarks
def station(W, x1, z1, x2, z2, y0=Y0):
    """Het Raderstation: tongewelf van glas en messing (lengte langs x), met kopse gevel en klok."""
    if not W.raakt(x1 - 4, y0, z1 - 4, x2 + 4, y0 + 40, z2 + 4):
        return
    cz, R = (z1 + z2) / 2, (z2 - z1) / 2
    doos(W, x1, y0, z1, x2, y0 + 5, z2, "baksteen")
    doos(W, x1 + 1, y0 + 1, z1 + 1, x2 - 1, y0 + 5, z2 - 1, "minecraft:air")
    doos(W, x1, y0, z1, x2, y0, z2, "steen")
    for x in range(x1, x2 + 1):
        rib = (x - x1) % 5 == 0
        for i in range(60):
            t = i * math.pi / 59
            z = cz - math.cos(t) * R
            y = y0 + 6 + math.sin(t) * R * 0.9
            zet(W, x, math.floor(y), math.floor(z), "messing" if rib else ("glas_helder" if (x // 5 + i // 8) % 4 else "glas"))
    # kopgevels met grote ronde ramen en klok
    for xg, s in ((x1, -1), (x2, 1)):
        for i in range(60):
            t = i * math.pi / 59
            zz, yy = cz - math.cos(t) * R, y0 + 6 + math.sin(t) * R * 0.9
            doos(W, xg, y0 + 5, math.floor(zz), xg, math.floor(yy), math.floor(zz), "baksteen")
        schijf(W, (xg + s, y0 + 6 + R * 0.45, cz), R * 0.42, "x", 1, "glas")
        ring(W, (xg + s, y0 + 6 + R * 0.45, cz), R * 0.42, "x", 1, "messing", 1.2)
        doos(W, xg, y0 + 1, cz - 3, xg, y0 + 5, cz + 3, "minecraft:air")
    W.label((x1 + x2) / 2, y0 + 6 + R, cz, "Het Raderstation")


def markt(W, x1, z1, x2, z2, y0=Y0):
    """Overdekte markt: glazen zadeldak op messing spanten, open zijkanten met bogen, kraampjes."""
    if not W.raakt(x1 - 3, y0, z1 - 3, x2 + 3, y0 + 30, z2 + 3):
        return
    r = rng_van(x1, z1, 5)
    doos(W, x1, y0, z1, x2, y0, z2, "steen")
    for x in range(x1, x2 + 1, 6):
        for z in (z1, z2):
            doos(W, x, y0 + 1, z, x, y0 + 9, z, "messing")
    doos(W, x1, y0 + 10, z1, x2, y0 + 10, z1, "kkoper")
    doos(W, x1, y0 + 10, z2, x2, y0 + 10, z2, "kkoper")
    half = (z2 - z1) // 2
    for i in range(half + 1):
        y = y0 + 11 + i
        for x in range(x1, x2 + 1):
            k = "messing" if (x - x1) % 6 == 0 else "glas_helder"
            zet(W, x, y, z1 + i, k)
            zet(W, x, y, z2 - i, k)
    doos(W, x1, y0 + 11 + half, z1 + half, x2, y0 + 11 + half, z1 + half, "kkoper")
    # kraampjes
    for x in range(x1 + 3, x2 - 2, 6):
        for z in (z1 + 3, z2 - 3):
            kl = r.choice(["minecraft:pink_wool", "minecraft:white_wool", "minecraft:orange_wool", "minecraft:light_blue_wool"])
            doos(W, x - 1, y0 + 1, z, x + 1, y0 + 1, z, "minecraft:barrel[facing=up,open=false]")
            doos(W, x - 1, y0 + 3, z - 1, x + 1, y0 + 3, z + 1, kl)
            for dx in (-1, 1):
                zet(W, x + dx, y0 + 2, z, "minecraft:dark_oak_fence")
            zet(W, x, y0 + 2, z, "lantaarn")
            W.wguh(x + 0.5, y0 + 1, z + (2.5 if z < (z1 + z2) / 2 else -1.5), 0 if z < (z1 + z2) / 2 else 180,
                   skin=r.choice(["guh", "guh_mint", "guh_wolk", "guh_golden"]))
    W.label((x1 + x2) / 2, y0 + 14 + half, (z1 + z2) / 2, "De Overdekte Markt")


def klokkentoren(W, cx, cz, y0=Y0, h=46):
    if not W.raakt(cx - 8, y0, cz - 8, cx + 8, y0 + h + 20, cz + 8):
        return
    doos(W, cx - 4, y0, cz - 4, cx + 4, y0 + h, cz + 4, "baksteen")
    for c in ((cx - 4, cz - 4), (cx + 4, cz - 4), (cx - 4, cz + 4), (cx + 4, cz + 4)):
        doos(W, c[0], y0, c[1], c[0], y0 + h, c[1], "kkoper1")
    for yy in range(y0 + 8, y0 + h - 10, 6):
        for (dx, dz) in ((0, 5), (0, -5), (5, 0), (-5, 0)):
            zet(W, cx + dx * 0 + (dx and dx - (1 if dx > 0 else -1)), yy, cz + (dz and dz - (1 if dz > 0 else -1)), "glas")
    ky = y0 + h - 6
    for (as_, off) in (("z", (0, 0, 5)), ("z", (0, 0, -5)), ("x", (5, 0, 0)), ("x", (-5, 0, 0))):
        c = (cx + off[0], ky, cz + off[2])
        schijf(W, c, 3.6, as_, 1, "papier")
        ring(W, c, 4.2, as_, 1, "messing", 1.0)
        # wijzers (kwart over)
        if as_ == "z":
            for i in range(3):
                zet(W, cx, ky + i, c[2], "zwart")
            for i in range(2):
                zet(W, cx + 1 + i, ky, c[2], "zwart")
        else:
            for i in range(3):
                zet(W, c[0], ky + i, cz, "zwart")
            for i in range(2):
                zet(W, c[0], ky, cz + 1 + i, "zwart")
    # automatenparade: rondgang met koperen automaatjes
    py = y0 + h - 14
    doos(W, cx - 6, py, cz - 6, cx + 6, py, cz + 6, plaat("kkoper", "top"))
    for i, (dx, dz) in enumerate(((-5, 5), (-2, 6), (2, 6), (5, 5), (6, 0), (5, -5))):
        zet(W, cx + dx, py + 1, cz + dz, "kkoper" if i % 2 else "messing")
        zet(W, cx + dx, py + 2, cz + dz, "lantaarn")
    # spits
    for i in range(8):
        r_ = 5 - i * 0.65
        W.cilinder(cx, cz, max(0.6, r_), y0 + h + 1 + i * 2, y0 + h + 2 + i * 2, b("kkoper3"))
    zet(W, cx, y0 + h + 18, cz, "lamp")
    W.label(cx, y0 + h + 20, cz, "Klokkentoren (automatenparade)")


def gieterij(W, cx, cz, y0=Y0):
    """De Messinggieterij: lange bakstenen hal met zaagtanddak, ovengloed en een woud van schoorstenen."""
    if not W.raakt(cx - 30, y0, cz - 20, cx + 30, y0 + 70, cz + 20):
        return
    doos(W, cx - 26, y0, cz - 14, cx + 26, y0 + 14, cz + 14, "baksteen")
    for x in range(cx - 24, cx + 25, 4):
        doos(W, x, y0 + 3, cz + 14, x + 1, y0 + 10, cz + 14, "glas")
        doos(W, x, y0 + 3, cz + 13, x + 1, y0 + 10, cz + 13, "vuur")
    for x in range(cx - 26, cx + 26, 6):
        for i in range(6):
            doos(W, x + i, y0 + 15 + (5 - i), cz - 14, x + i, y0 + 15 + (5 - i), cz + 14, plaat("kkoper2"))
            doos(W, x + i, y0 + 15, cz - 14, x + i, y0 + 15 + (5 - i) - 1, cz + 14, "kkoper2")
        doos(W, x, y0 + 15, cz - 14, x, y0 + 20, cz + 14, "glas")
    for i, (sx, sz) in enumerate(((cx - 20, cz - 8), (cx - 8, cz + 6), (cx + 6, cz - 6), (cx + 18, cz + 4), (cx + 22, cz - 9))):
        hs = y0 + 38 + (i * 7) % 16
        W.cilinder(sx, sz, 2.2, y0 + 14, hs, b("baksteen"))
        W.cilinder(sx, sz, 2.6, hs, hs + 1, b("messing"))
        stoom(W, sx, hs + 1, sz, n=12, h=26, dik=1.6, seed=i)
    tandwiel(W, (cx + 27, y0 + 9, cz), 6, "x", 1, "messing", "koper")
    W.label(cx, y0 + 30, cz, "De Messinggieterij (Ambachtswijk)")


def academie(W, cx, cz, y0=Y0):
    """De Uitvindersacademie: statig gebouw met telescoopkoepel, vadsspoelen en een proefopstelling op het dak."""
    if not W.raakt(cx - 34, y0, cz - 26, cx + 34, y0 + 70, cz + 26):
        return
    doos(W, cx - 26, y0, cz - 16, cx + 26, y0 + 22, cz + 16, "baksteen_mokka")
    for yb in (y0 + 7, y0 + 14, y0 + 22):
        doos(W, cx - 27, yb, cz - 17, cx + 27, yb, cz + 17, "kkoper")
    for x in range(cx - 24, cx + 25, 3):
        for yy in (y0 + 2, y0 + 9, y0 + 16):
            for z, zi in ((cz + 16, cz + 15), (cz - 16, cz - 15)):
                doos(W, x, yy, z, x, yy + 3, z, "glas")
                doos(W, x, yy, zi, x, yy + 3, zi, "raamlicht")
    # telescoopkoepel
    W.bol((cx - 14, y0 + 23, cz), 9, b("kkoper3"), hollow=1, ymin=y0 + 23)
    W.buis([(cx - 14, y0 + 28, cz), (cx - 4, y0 + 40, cz - 6)], [1.4, 1.0], b("messing"))
    # vadsspoelen (tesla-achtig): koperen zuilen met roze bollen
    for i, (sx, sz) in enumerate(((cx + 6, cz - 8), (cx + 14, cz + 6), (cx + 22, cz - 6))):
        for yy in range(y0 + 23, y0 + 36 + i * 3):
            zet(W, sx, yy, sz, "rooster" if yy % 2 else "koper1")
        W.bol((sx, y0 + 38 + i * 3, sz), 2.2, b("gloed"))
        vonk(W, sx, y0 + 38 + i * 3, sz, n=10, seed=i)
    W.label(cx, y0 + 46, cz, "De Uitvindersacademie")


def kraan(W, x, z, y0, h=26, arm=14, kant=(0, 1)):
    """Havenkraan: koperen roostertoren met arm en ketting."""
    dx, dz = kant
    doos(W, x - 1, y0, z - 1, x + 1, y0 + h, z + 1, "rooster2")
    doos(W, x - 1, y0 + h + 1, z - 1, x + 1, y0 + h + 3, z + 1, "hout")
    zet(W, x - dx * 2, y0 + h + 2, z - dz * 2, "messing")
    for i in range(-4, arm + 1):
        zet(W, x + dx * i, y0 + h + 4, z + dz * i, "kkoper2")
    for i in range(8):
        zet(W, x + dx * arm, y0 + h + 3 - i, z + dz * arm, ketting("y"))
    doos(W, x + dx * arm - 1, y0 + h - 6, z + dz * arm - 1, x + dx * arm + 1, y0 + h - 5, z + dz * arm + 1, "minecraft:barrel[facing=up,open=false]")


def raderboot(W, x, z, yw, L=16, as_="x", seed=0):
    """Raderboot: donker houten romp, koperen kajuit, schoorsteen en een roze schoepenrad aan de achterkant."""
    r = rng_van(x, z, seed)
    ux, uz = (1, 0) if as_ == "x" else (0, 1)
    vx, vz = uz, ux

    def p(u, v, y, k):
        zet(W, x + ux * u + vx * v, y, z + uz * u + vz * v, k)
    for u in range(L):
        bw = 3 if 2 < u < L - 2 else 2
        for v in range(-bw, bw + 1):
            p(u, v, yw, "hout")
            if abs(v) == bw:
                p(u, v, yw + 1, "hout")
    for u in range(4, L - 5):
        for v in range(-2, 3):
            for y in range(yw + 1, yw + 4):
                p(u, v, y, "kkoper1" if abs(v) == 2 or u in (4, L - 6) else "raamlicht")
        for v in (-2, 2):
            p(u, v, yw + 2, "glas")
        for v in range(-2, 3):
            p(u, v, yw + 4, plaat("kkoper2"))
    sx = L // 2
    for y in range(yw + 4, yw + 9):
        p(sx, 0, y, "koper1")
    p(sx, 0, yw + 9, "rooster")
    stoom(W, x + ux * sx, yw + 9, z + uz * sx, n=8, h=10, seed=seed)
    # schoepenrad achter
    c = (x - ux * 2 + 0.5 * ux, yw + 1, z - uz * 2 + 0.5 * uz)
    tandwiel(W, c, 3.2, "x" if as_ == "z" else "z", 4, "roze", "messing", tanden=8, spaken=4)
    p(L - 1, 0, yw + 1, "lantaarn")


def muur_segment(W, x1, z1, x2, z2, y0=Y0, h=16, buiten=(0, 1)):
    """Stadsmuur langs een rechte lijn (as-gericht), 5 dik, met kantelen, pijpen aan de buitenkant."""
    if not W.raakt(min(x1, x2) - 8, y0 - 4, min(z1, z2) - 8, max(x1, x2) + 8, y0 + h + 10, max(z1, z2) + 8):
        return
    bx, bz = buiten
    langs_x = z1 == z2
    if langs_x:
        a, c = sorted((x1, x2))
        doos(W, a, y0 - 4, z1 - 2, c, y0 + h, z1 + 2, "baksteen")
        doos(W, a, y0 + h - 2, z1 - 2 + (0 if bz > 0 else 0), c, y0 + h - 2, z1 + 2, "kkoper2")
        for x in range(a, c + 1, 2):
            zet(W, x, y0 + h + 1, z1 + 2 * bz, "baksteen")
        doos(W, a, y0 + h + 1, z1 - 2 * bz, c, y0 + h + 1, z1 - 2 * bz, "minecraft:dark_oak_fence")
        for yy in (y0 + 6, y0 + 10):
            pijp(W, [(a, yy, z1 + 3 * bz), (c, yy, z1 + 3 * bz)], k="koper2" if yy == y0 + 6 else "koper1", elke=9)
        for x in range(a + 4, c, 12):
            pijp(W, [(x, y0, z1 + 3 * bz), (x, y0 + 5, z1 + 3 * bz)], k="koper2")
            zet(W, x, y0 + 13, z1 + 3 * bz, "lamp")
        for x in range(a, c + 1, 3):
            doos(W, x, y0 + 2, z1 + 3 * bz, x, y0 + 2, z1 + 3 * bz, "baksteen") if False else None
    else:
        a, c = sorted((z1, z2))
        doos(W, x1 - 2, y0 - 4, a, x1 + 2, y0 + h, c, "baksteen")
        doos(W, x1 - 2, y0 + h - 2, a, x1 + 2, y0 + h - 2, c, "kkoper2")
        for z in range(a, c + 1, 2):
            zet(W, x1 + 2 * bx, y0 + h + 1, z, "baksteen")
        for yy in (y0 + 6, y0 + 10):
            pijp(W, [(x1 + 3 * bx, yy, a), (x1 + 3 * bx, yy, c)], k="koper2" if yy == y0 + 6 else "koper1", elke=9)
        for z in range(a + 4, c, 12):
            zet(W, x1 + 3 * bx, y0 + 13, z, "lamp")


def wachttoren(W, cx, cz, y0=Y0, h=32, r=5):
    if not W.raakt(cx - r - 3, y0 - 4, cz - r - 3, cx + r + 3, y0 + h + 16, cz + r + 3):
        return
    W.cilinder(cx, cz, r, y0 - 4, y0 + h, b("baksteen"))
    for yy in range(y0 + 8, y0 + h, 8):
        W.cilinder(cx, cz, r + 0.5, yy, yy, b("kkoper2"))
    W.cilinder(cx, cz, r + 1.4, y0 + h + 1, y0 + h + 1, b("kkoper"))
    for i in range(12):
        t = i * 2 * math.pi / 12
        for yy in (y0 + h - 6, y0 + h - 5):
            zet(W, math.floor(cx + math.cos(t) * r), yy, math.floor(cz + math.sin(t) * r), "glas")
    for i in range(9):
        W.cilinder(cx, cz, max(0.5, r + 1.2 - i * 0.75), y0 + h + 2 + i, y0 + h + 2 + i, b("kkoper3"))
    zet(W, cx, y0 + h + 11, cz, staaf("y"))
    zet(W, cx, y0 + h + 12, cz, "lamp")


def stadspoort(W, cx, z, y0=Y0, h=26):
    """Zuidpoort: twee zware torens met koperen helmen, boog met messing valhek, guh-gezicht erboven."""
    if not W.raakt(cx - 20, y0 - 4, z - 10, cx + 20, y0 + h + 30, z + 10):
        return
    for s in (-1, 1):
        tx = cx + s * 10
        doos(W, tx - 5, y0 - 4, z - 6, tx + 5, y0 + h + 8, z + 6, "baksteen")
        doos(W, tx - 5, y0 + h + 8, z - 6, tx + 5, y0 + h + 8, z + 6, "kkoper")
        for i in range(7):
            doos(W, tx - 5 + i, y0 + h + 9 + i, z - 6 + i, tx + 5 - i, y0 + h + 9 + i, z + 6 - i, "kkoper3")
        zet(W, tx, y0 + h + 16, z, "lamp")
        for yy in (y0 + 10, y0 + 18, y0 + 26):
            for xx in (tx - 1, tx + 1):
                doos(W, xx, yy, z + 6, xx, yy + 2, z + 6, "glas")
                doos(W, xx, yy, z + 5, xx, yy + 2, z + 5, "raamlicht")
    doos(W, cx - 5, y0 - 4, z - 4, cx + 5, y0 + h, z + 4, "baksteen")
    for i in range(-5, 6):
        top = y0 + 10 + int(math.sqrt(max(0, 25 - i * i)) * 0.9)
        doos(W, cx + i, y0 + 1, z - 4, cx + i, top, z + 4, "minecraft:air")
        zet(W, cx + i, top + 1, z + 4, "messing")
    for i in range(-4, 5, 2):
        for yy in range(y0 + 12, y0 + 15):
            zet(W, cx + i, yy, z + 3, "minecraft:waxed_copper_bars")
    doos(W, cx - 5, y0, z - 4, cx + 5, y0, z + 4, "steen")
    guhgezicht(W, cx, y0 + h - 5, z + 5, (0, 1), s=1.3, huid="roze_wol")
    W.label(cx, y0 + h + 4, z + 6, "De Zuidpoort")


def ophaalbrug(W, cx, z1, z2, yw, y0=Y0, open_=0.0):
    """Koperen ophaalbrug (dubbel klapdek) over het kanaal, met brugtorens en reuzentandwielen op de zuidoever."""
    if not W.raakt(cx - 24, yw - 4, z1 - 12, cx + 24, y0 + 44, z2 + 12):
        return
    # dek
    for z in range(z1, z2 + 1):
        doos(W, cx - 5, y0, z, cx + 5, y0, z, "kkoper1" if z % 4 else "messing")
        doos(W, cx - 5, y0 - 1, z, cx + 5, y0 - 1, z, "balk" if False else "hout")
        for s in (-1, 1):
            zet(W, cx + s * 6, y0 + 1, z, "minecraft:dark_oak_fence")
            zet(W, cx + s * 6, y0, z, "messing")
    for z in range(z1, z2 + 1, 6):
        for s in (-1, 1):
            zet(W, cx + s * 6, y0 + 2, z, "lantaarn")
    # pijlers in het water
    zm = (z1 + z2) // 2
    for zz in (zm - 4, zm + 4):
        doos(W, cx - 6, yw - 6, zz - 1, cx + 6, y0 - 2, zz + 1, "baksteen")
    # brugtorentjes op de zuidoever met reuzentandwielen en kettingen naar het dek
    zt = z2 + 5
    for sx in (-1, 1):
        tx = cx + sx * 10
        doos(W, tx - 3, y0 - 4, zt - 3, tx + 3, y0 + 18, zt + 3, "baksteen")
        doos(W, tx - 3, y0 + 19, zt - 3, tx + 3, y0 + 19, zt + 3, "kkoper")
        for i in range(4):
            doos(W, tx - 3 + i, y0 + 20 + i, zt - 3 + i, tx + 3 - i, y0 + 20 + i, zt + 3 - i, "kkoper3")
        zet(W, tx, y0 + 24, zt, "lamp")
        doos(W, tx - 1, y0 + 10, zt - 3, tx + 1, y0 + 13, zt - 3, "glas")
        tandwiel(W, (tx + sx * 4.5, y0 + 9, zt), 6.5, "x", 1, "messing", "koper", fase=0.3 * sx)
        tandwiel(W, (tx + sx * 4.5, y0 + 2, zt - 7), 3.2, "x", 1, "koper1", "messing")
        kabel(W, (tx, y0 + 17, zt - 3), (cx + sx * 6, y0 + 2, zm), doorzak=2.0)
        kabel(W, (tx, y0 + 15, zt - 3), (cx + sx * 6, y0 + 2, z1 + 3), doorzak=1.0)
    doos(W, cx - 7, y0 + 13, zt - 1, cx + 7, y0 + 15, zt + 1, "baksteen")
    doos(W, cx - 7, y0 + 16, zt - 1, cx + 7, y0 + 16, zt + 1, "messing")
    guhgezicht(W, cx, y0 + 19, zt, (0, 1), s=1.0)
    W.label(cx, y0 + 28, z2 + 5, "De Koperen Ophaalbrug")


def sluis(W, x1, x2, z1, z2, yw):
    """Sluiskolk in het kanaal (stroomrichting x): twee paar puntdeuren van hout en koper, bedieningshuisjes."""
    if not W.raakt(x1 - 6, yw - 8, z1 - 6, x2 + 6, yw + 20, z2 + 6):
        return
    for xd in (x1, x2):
        zm = (z1 + z2) / 2
        for z in range(z1, z2 + 1):
            off = int(abs(z - zm) * 0.35)
            doos(W, xd - off, yw - 5, z, xd - off, yw + 2, z, "hout")
            zet(W, xd - off, yw + 2, z, "kkoper1")
        doos(W, xd - 2, yw - 6, z1 - 2, xd + 2, yw + 2, z1 - 1, "steen")
        doos(W, xd - 2, yw - 6, z2 + 1, xd + 2, yw + 2, z2 + 2, "steen")
        # bedieningshuisje met tandwiel
        doos(W, xd - 2, yw + 3, z2 + 2, xd + 2, yw + 7, z2 + 5, "hout")
        doos(W, xd - 3, yw + 8, z2 + 1, xd + 3, yw + 8, z2 + 6, plaat("kkoper2"))
        zet(W, xd, yw + 5, z2 + 1, "glas")
        tandwiel(W, (xd, yw + 6, z2 + 1), 2.4, "z", 1, "messing", "koper", tanden=8, spaken=4)
    W.label((x1 + x2) / 2, yw + 10, z2 + 4, "Sluizen")


def windmolen(W, x, z, y0, h=22, fase=0.3):
    """Vadsmolen: bakstenen romp, koperen kap, wieken met roze zeilen, kabel naar de stad."""
    if not W.raakt(x - 14, y0, z - 14, x + 14, y0 + h + 18, z + 14):
        return
    for i in range(h):
        r = 5 - i * 0.12
        W.cilinder(x, z, r, y0 + i, y0 + i, b("baksteen_mokka" if i % 7 else "kkoper"))
    W.bol((x, y0 + h, z), 4.2, b("kkoper3"), ry=3.5, ymin=y0 + h)
    c = (x, y0 + h - 1, z + 5)
    for j in range(4):
        t = fase + j * math.pi / 2
        pts = [(c[0], c[1], c[2]), (c[0] + math.cos(t) * 12, c[1] + math.sin(t) * 12, c[2])]
        W.buis(pts, [0.6, 0.6], b("hout"))
        for s in range(3, 12):
            px, py = c[0] + math.cos(t) * s, c[1] + math.sin(t) * s
            qx, qy = px - math.sin(t) * 1.6, py + math.cos(t) * 1.6
            W.buis([(px, py, c[2]), (qx, qy, c[2])], [0.55, 0.55], b("roze_wol"))
    zet(W, x, y0 + h - 1, z + 5, "messing")


def schuur(W, x, z, y0, seed=0):
    """Guhrad-schuur: houten schuur met een draaiend Guhrad aan de zijkant en een stroommast."""
    if not W.raakt(x - 14, y0, z - 12, x + 14, y0 + 30, z + 12):
        return
    doos(W, x - 8, y0, z - 6, x + 8, y0 + 7, z + 6, "hout")
    for xx in range(x - 8, x + 9, 4):
        doos(W, xx, y0, z - 6, xx, y0 + 7, z - 6, "balk")
        doos(W, xx, y0, z + 6, xx, y0 + 7, z + 6, "balk")
    for i in range(8):
        doos(W, x - 9, y0 + 8 + i, z - 7 + i, x + 9, y0 + 8 + i, z - 7 + i, trap("kkoper2", "south"))
        doos(W, x - 9, y0 + 8 + i, z + 7 - i, x + 9, y0 + 8 + i, z + 7 - i, trap("kkoper2", "north"))
        doos(W, x - 8, y0 + 8 + i, z - 6 + i, x + 8, y0 + 8 + i, z + 6 - i, "hout")
    guhrad(W, (x + 13, y0 + 7, z), 6.5, 3)
    mast(W, x + 14, z - 9, y0, 16, 2, "z")


def tramcabine(W, x, y_kabel, z, as_="x"):
    """Hangende kabeltramcabine (onder de kabel): koperen bak met roze ramen en guh-oortjes."""
    ux, uz = (1, 0) if as_ == "x" else (0, 1)
    vx, vz = uz, ux
    yt = y_kabel - 3
    for u in range(-3, 4):
        for v in range(-1, 2):
            for y in range(yt - 3, yt + 1):
                rand = abs(u) == 3 or abs(v) == 1
                k = "kkoper" if (y in (yt - 3, yt) or abs(u) == 3) else ("glas" if rand else "raamlicht")
                zet(W, x + ux * u + vx * v, y, z + uz * u + vz * v, k)
    zet(W, x, yt + 1, z, "messing")
    zet(W, x, yt + 2, z, "minecraft:copper_chain[axis=y,waterlogged=false]")
    for s in (-1, 1):
        zet(W, x + vx * s + ux * s * 2, yt + 1, z + vz * s + uz * s * 2, "roze_wol")
