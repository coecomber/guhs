"""Vadswatt, ronde "episch + retro-futuristisch": het vadsnet en de megastructuren, plus de techniek op het platteland.

Stad: vadsaquaduct (spaken + ring vanaf de Centrale), onderstations/klephuisjes, vadsvaten, zwevende platforms rond
de koepel, De Vadsspiraal, de Tweelingtorens met skybrug + tram, De Glazen Passage, De Hoogkas (verticale boerderij),
het stoomorgel, de vadsfontein, knabbelkiosken, de meermast met guh-zeppelin.
Platteland: hoogspanningsmasten, windpark op de rug, vadskassen, kastorens, stoomtractor + oogst-automaat, akkers,
mijnspoorlijn met locomotief, watertoren, seinpalen, weerheuvel, proefveld (teslatoren, raket, zeppelinwrak, testbaan),
stuwdam met turbinehuizen.
Alles in wereldcoördinaten; elke bouwer kijkt eerst of hij in het venster valt.
"""
import math
import numpy as np
import vpalet as VP
from vpalet import b, trap, plaat, staaf, ketting
import vbouw as VB
from vbouw import doos, zet, stoom, vonk, tandwiel, ring, schijf, guhgezicht, kabel, Y0

GLOEI_BUIS = "gloed"


def _in(W, x1, y1, z1, x2, y2, z2):
    return W.raakt(min(x1, x2), y1, min(z1, z2), max(x1, x2), y2, max(z1, z2))


# ============================================================================================ vadsvat
def vadsvat(W, x, z, y0, r=3.0, h=16, label=None):
    """Hoge glazen opslagcilinder met kolkende roze vads, messing banden, koperen voet en kap."""
    if not _in(W, x - r - 2, y0, z - r - 2, x + r + 2, y0 + h + 6, z + r + 2):
        return
    if VP.DECO and r < 2.5:   # [zone 7 kaart] small tanks: a guhs:vw_vadsvat stack
        for i in range(h):
            deel = "voet" if i == 0 else ("kap" if i == h - 1 else "midden")
            zet(W, x, y0 + i, z, f"guhs:vw_vadsvat[aan={VP.aan()},deel={deel}]")
        return
    W.cilinder(x + 0.5, z + 0.5, r + 0.8, y0, y0 + 1, b("kkoper2"))
    W.cilinder(x + 0.5, z + 0.5, r, y0 + 2, y0 + h, b("glas"), hollow=1.0)
    for y in range(y0 + 2, y0 + h + 1):
        k = "magenta" if (y // 3) % 3 == 0 else "raamlicht"
        if VP.STIL:
            k = "minecraft:gray_concrete" if (y // 3) % 3 == 0 else "zwart"
        W.cilinder(x + 0.5 + 0.6 * math.sin(y / 2.0), z + 0.5 + 0.6 * math.cos(y / 2.0), r - 1.2, y, y, b(k))
    for y in range(y0 + 4, y0 + h, 4):
        W.cilinder(x + 0.5, z + 0.5, r + 0.4, y, y, b("messing"), hollow=0.9)
    W.bol((x + 0.5, y0 + h + 1, z + 0.5), r + 0.4, b("kkoper3"), ry=2.4, ymin=y0 + h + 1)
    zet(W, x, y0 + h + 4, z, staaf("y"))
    zet(W, x, y0 + h + 5, z, "lamp")
    if label:
        W.label(x, y0 + h + 6, z, label)


# ============================================================================================ vadsnet
def gloeibuis(W, pts, r=1.3, flens=6):
    """Dikke glazen buis met roze kern (het vads stroomt zichtbaar), koperen flenzen om de zoveel blokken."""
    if VP.DECO:   # [zone 7 kaart] guhs:vw_gloeibuis, a 4-connected run (the verbind pass sets its arms)
        for (a, c) in zip(pts[:-1], pts[1:]):
            for (x, y, z) in VP.lijn4(a, c):
                zet(W, x, y, z, f"guhs:vw_gloeibuis[aan={VP.aan()},down=false,east=false,north=false,south=false,up=false,west=false]")
        return
    pts = [np.array(p, float) for p in pts]
    W.buis(pts, [r] * len(pts), b("glas"))
    W.buis(pts, [r * 0.55] * len(pts), b(GLOEI_BUIS))
    for a, c in zip(pts[:-1], pts[1:]):
        L = np.linalg.norm(c - a)
        for t in np.arange(0, L, flens):
            p = a + (c - a) * (t / max(L, 1e-6))
            q = a + (c - a) * min(1.0, (t + 0.9) / max(L, 1e-6))
            W.buis([p, q], [r + 0.45, r + 0.45], b("kkoper"))


def aquaduct(W, p0, p1, y, elke=18):
    """Vadsaquaduct: gloeibuis op hoogte y van p0 naar p1 (2D), op koperen pijlers met messing kapitelen en schoren."""
    (x0, z0), (x1, z1) = p0, p1
    if not _in(W, x0 - 4, Y0, z0 - 4, x1 + 4, y + 4, z1 + 4):
        return
    gloeibuis(W, [(x0, y, z0), (x1, y, z1)], r=2.0, flens=8)
    for tt in np.arange(3, math.hypot(x1 - x0, z1 - z0), 6):
        f = tt / math.hypot(x1 - x0, z1 - z0)
        zet(W, math.floor(x0 + (x1 - x0) * f), y + 2, math.floor(z0 + (z1 - z0) * f), "lamp")
    L = math.hypot(x1 - x0, z1 - z0)
    for t in np.arange(elke / 2, L, elke):
        px, pz = x0 + (x1 - x0) * t / L, z0 + (z1 - z0) * t / L
        if not W.binnen(px, y, pz, 4):
            continue
        if VP.DECO:   # [zone 7 kaart] guhs:vw_aquaductpijler + kop under the tube
            doos(W, px - 1, Y0, pz - 1, px + 1, Y0 + 1, pz + 1, "baksteen")
            doos(W, px, Y0 + 2, pz, px, y - 2, pz, "guhs:vw_aquaductpijler")
            zet(W, px, y - 1, pz, f"guhs:vw_aquaductpijler_kop[aan={VP.aan()}]")
            continue
        doos(W, px - 1, Y0, pz - 1, px, y - 3, pz, "kkoper2")
        doos(W, px - 1, Y0, pz - 1, px, Y0 + 1, pz, "baksteen")
        doos(W, px - 2, y - 2, pz - 2, px + 1, y - 2, pz + 1, "messing")
        for s in (-1, 1):
            W.buis([(px + 0.5, y - 9, pz + 0.5), (px + 0.5 + s * (x1 - x0) / L * 5, y - 1.5, pz + 0.5 + s * (z1 - z0) / L * 5)],
                   [0.55, 0.55], b("kkoper2"))
        zet(W, px, y - 6, pz + 1, "lamp")


def klephuisje(W, x, z, y, label=None):
    """Klephuis op een aftakking: koperen kastje op poten met handwiel en drukmeter."""
    if not W.binnen(x, y, z, 8):
        return
    doos(W, x - 2, y - 2, z - 2, x + 2, y + 2, z + 2, "kkoper1")
    doos(W, x - 2, y + 3, z - 2, x + 2, y + 3, z + 2, plaat("kkoper3"))
    zet(W, x, y, z + 3, f"guhs:vw_klephuisje[aan={VP.aan()},facing=south]" if VP.DECO else "guhs:stationsklokje")
    tandwiel(W, (x + 3.5, y + 0.5, z + 0.5), 1.6, "x", 1, "messing", "koper", tanden=6, spaken=3)
    zet(W, x, y + 1, z - 3, "guhs:vw_drukmeter[facing=north]" if VP.DECO else "glas")
    if label:
        W.label(x, y + 6, z, label)


def onderstation(W, x, z, label="onderstation"):
    """Wijk-onderstation: bakstenen huisje met glazen koepeltje, drie vadsvaten, spoelen en een guh-gezicht."""
    if not _in(W, x - 14, Y0, z - 14, x + 14, Y0 + 40, z + 14):
        return
    doos(W, x - 5, Y0, z - 4, x + 5, Y0 + 9, z + 4, "baksteen")
    doos(W, x - 6, Y0 + 10, z - 5, x + 6, Y0 + 10, z + 5, "messing")
    W.bol((x + 0.5, Y0 + 11, z + 0.5), 4, b("glas"), ry=4, hollow=1, ymin=Y0 + 11)
    W.cilinder(x + 0.5, z + 0.5, 2, Y0 + 11, Y0 + 13, b("gloed"))
    for i, (dx, dz) in enumerate(((-9, -2), (9, -2), (0, -9))):
        vadsvat(W, x + dx, z + dz, Y0, 2.4, 10 + 2 * i)
    for xx in range(x - 4, x + 5, 2):
        for yy in (Y0 + 2, Y0 + 6):
            zet(W, xx, yy, z + 4, "guhs:patrijspoort_koper")
    guhgezicht(W, x, Y0 + 7, z + 5, (0, 1), s=0.7)
    W.label(x, Y0 + 18, z, label)


SPAKEN = [(250, 182, "Hoogkas"), (302, 150, "Academie"), (-14, 150, "Vadsspiraal"), (162, 140, "Tweelingtorens"),
          (90, 190, "Zuidpoort")]
AQ_Y = Y0 + 42


def vadsnet(W):
    """Het vadsnet: ringbuis rond het plein, vijf spaken over de daken naar de wijken, klephuisjes en onderstations."""
    # ringbuis rond het plein op lage bogen
    n = 40
    rr = 58
    yr = Y0 + 14
    pts = [(math.cos(i * 2 * math.pi / n) * rr, yr, math.sin(i * 2 * math.pi / n) * rr) for i in range(n + 1)]
    if _in(W, -rr - 3, Y0, -rr - 3, rr + 3, yr + 3, rr + 3):
        gloeibuis(W, pts, r=1.6, flens=5)
        for i in range(0, n, 4):
            x, _, z = pts[i]
            if abs(x) < 9 and z > 0:
                continue
            doos(W, x, Y0, z, x, yr - 2, z, "kkoper2")
            zet(W, x, yr - 1, z, "messing")
            zet(W, x, Y0 + 3, z, "lantaarn")
    for (hoek, eind, naam) in SPAKEN:
        a = math.radians(hoek)
        ux, uz = math.cos(a), math.sin(a)
        p_ring = (ux * rr, yr, uz * rr)
        p_op = (ux * 70, AQ_Y, uz * 70)
        if _in(W, min(p_ring[0], p_op[0]) - 3, Y0, min(p_ring[2], p_op[2]) - 3, max(p_ring[0], p_op[0]) + 3, AQ_Y + 3,
               max(p_ring[2], p_op[2]) + 3):
            gloeibuis(W, [p_ring, p_op], r=2.0, flens=8)
        aquaduct(W, (ux * 70, uz * 70), (ux * eind, uz * eind), AQ_Y)
        # klephuisje waar de spaak de tramring kruist
        klephuisje(W, int(ux * 110), int(uz * 110), AQ_Y + 4, "klephuis" if hoek == 302 else None)
        ex, ez = ux * eind, uz * eind
        if naam == "Zuidpoort":
            onderstation(W, int(ex) - 22, int(ez), "onderstation Zuid")
            gloeibuis(W, [(ex, AQ_Y, ez), (ex - 22, AQ_Y, ez), (ex - 22, Y0 + 14, ez)], r=1.0)
        else:
            gloeibuis(W, [(ex, AQ_Y, ez), (ex, Y0 + 20, ez)], r=1.0)
    # vadsvaten naast de Centrale (de buffer van de hele stad)
    for i, (x, z) in enumerate(((-24, -48), (-14, -54), (14, -54), (24, -48))):
        vadsvat(W, x, z, Y0, 3.4, 22 + (i % 2) * 6, label="vadsvaten" if i == 1 else None)
        gloeibuis(W, [(x, Y0 + 8, z + 4), (x * 0.6, Y0 + 8, -32)], r=0.8, flens=4)


def zweefplatforms(W):
    """Ring van zes 'zwevende' platforms rond de koepel, aan kabels van een messing mast op de lantaarn."""
    cx, cz = 0, -4
    ym = Y0 + 104
    yp = Y0 + 84
    if not _in(W, -45, yp - 4, -50, 45, ym + 3, 42):
        return
    for y in range(Y0 + 88, ym + 1):
        zet(W, cx, y, cz, "messing" if y % 4 else "gloed")
    ring(W, (cx + 0.5, ym - 4, cz + 0.5), 3.0, "y", 1, "messing", 1.0)
    for k in range(6):
        a = math.radians(30 + 60 * k)
        px, pz = cx + math.cos(a) * 31, cz + math.sin(a) * 31
        W.cilinder(px, pz, 5.5, yp, yp, b("kkoper"))
        W.cilinder(px, pz, 5.5, yp - 1, yp - 1, b("gloed"), hollow=1.2)
        W.cilinder(px, pz, 3.5, yp - 2, yp - 2, b("kkoper2"))
        W.cilinder(px, pz, 5.6, yp + 1, yp + 1, "minecraft:iron_bars", hollow=0.8)
        soort = k % 3
        if soort == 0:
            W.bol((px, yp + 3, pz), 2.6, "minecraft:flowering_azalea_leaves[persistent=true,distance=1,waterlogged=false]", ry=2.0)
            zet(W, int(px), yp + 1, int(pz), "minecraft:dark_oak_log[axis=y]")
        elif soort == 1:
            vadsvat(W, int(px), int(pz), yp + 1, 1.8, 6)
        else:
            zet(W, int(px), yp + 1, int(pz), "guhs:guh_telescoop")
        W.wguh(px + 2.2, yp + 1, pz + 1.2, (math.degrees(a) + 90) % 360, skin=["guh", "guh_mint", "guh_wolk"][k % 3])
        kabel(W, (cx, ym, cz), (px, yp + 1, pz), doorzak=1.5)
        kabel(W, (cx, ym - 10, cz), (px + math.cos(a) * 4, yp, pz + math.sin(a) * 4), doorzak=0.5)
        vonk(W, int(px), yp - 2, int(pz), n=4, seed=k)


# ============================================================================================ megastructuren
def vadsspiraal(W, cx, cz, h=112):
    """De Vadsspiraal: glazen kern met roze lichtzuil, koperen ribben, een spiraalhelling eromheen en een kroon
    met guh-oortjes en een vonkbol."""
    if not _in(W, cx - 16, Y0, cz - 16, cx + 16, Y0 + h + 16, cz + 16):
        return
    doos(W, cx - 9, Y0, cz - 9, cx + 9, Y0 + 5, cz + 9, "baksteen_donker")
    doos(W, cx - 10, Y0 + 6, cz - 10, cx + 10, Y0 + 6, cz + 10, "messing")
    for (dx, dz) in ((0, 9), (0, -9), (9, 0), (-9, 0)):
        doos(W, cx + dx - (1 if dz else 0), Y0, cz + dz - (1 if dx else 0), cx + dx + (1 if dz else 0), Y0 + 3,
             cz + dz + (1 if dx else 0), "minecraft:air")
    W.cilinder(cx + 0.5, cz + 0.5, 5.5, Y0 + 6, Y0 + h, b("glas"), hollow=1.0)
    W.cilinder(cx + 0.5, cz + 0.5, 2.0, Y0 + 6, Y0 + h, b("gloed"))
    for i in range(8):
        a = i * math.pi / 4
        x, z = cx + 0.5 + math.cos(a) * 5.9, cz + 0.5 + math.sin(a) * 5.9
        W.buis([(x, Y0 + 6, z), (x, Y0 + h, z)], [0.6, 0.6], b("kkoper"))
    for y in range(Y0 + 20, Y0 + h, 18):
        W.cilinder(cx + 0.5, cz + 0.5, 7.0, y, y, b("messing"), hollow=1.4)
    # spiraalhelling (3,5 omwentelingen), met lampjes
    pts = []
    for i in range(141):
        t = i / 140.0
        a = t * 3.5 * 2 * math.pi
        pts.append((cx + 0.5 + math.cos(a) * 9.5, Y0 + 7 + t * (h - 12), cz + 0.5 + math.sin(a) * 9.5))
    W.buis(pts, [1.3] * len(pts), b("kkoper1"), plat=0.5)
    for i in range(0, 141, 7):
        x, y, z = pts[i]
        zet(W, x, y + 1, z, "lantaarn")
    # kroon
    ky = Y0 + h
    W.cilinder(cx + 0.5, cz + 0.5, 8, ky, ky + 1, b("kkoper"))
    W.bol((cx + 0.5, ky + 2, cz + 0.5), 7, b("glas"), ry=6, hollow=1, ymin=ky + 2)
    W.bol((cx + 0.5, ky + 5, cz + 0.5), 2.6, b("gloed"))
    for s in (-1, 1):
        W.bol((cx + 0.5 + s * 5.5, ky + 8, cz + 0.5), 2.2, b("roze_wol"), ry=3.0)
    for i in range(10):
        zet(W, cx, ky + 8 + i, cz, staaf("y"))
    W.bol((cx + 0.5, ky + 19, cz + 0.5), 1.6, b("gloed"))
    vonk(W, cx, ky + 19, cz, n=12, seed=2)
    stoom(W, cx + 7, ky + 1, cz, n=6, h=10, dik=1.2)
    W.label(cx, ky + 22, cz, "De Vadsspiraal")


def _toren_modern(W, x1, z1, x2, z2, h, seed):
    """Retro-futuristische toren: messing ribben, glazen vliesgevel, koperen vloerbanden, getrapte kroon."""
    r = VB.rng_van(x1, z1, seed)
    doos(W, x1, Y0, z1, x2, Y0 + 7, z2, "baksteen_donker")
    doos(W, x1, Y0 + 8, z1, x2, Y0 + h, z2, "glas_helder")
    doos(W, x1 + 1, Y0 + 8, z1 + 1, x2 - 1, Y0 + h, z2 - 1, "raamlicht")
    for y in range(Y0 + 8, Y0 + h + 1, 6):
        doos(W, x1 - 1, y, z1 - 1, x2 + 1, y, z2 + 1, "kkoper")
    for x in range(x1, x2 + 1, 3):
        doos(W, x, Y0 + 8, z1 - 1, x, Y0 + h, z1 - 1, "messing")
        doos(W, x, Y0 + 8, z2 + 1, x, Y0 + h, z2 + 1, "messing")
    for z in range(z1, z2 + 1, 3):
        doos(W, x1 - 1, Y0 + 8, z, x1 - 1, Y0 + h, z, "messing")
        doos(W, x2 + 1, Y0 + 8, z, x2 + 1, Y0 + h, z, "messing")
    t = Y0 + h + 1
    for i, d in enumerate((1, 3, 5)):
        doos(W, x1 + d, t + i * 5, z1 + d, x2 - d, t + i * 5 + 4, z2 - d, "kkoper3" if i % 2 else "glas")
        doos(W, x1 + d - 1, t + i * 5 + 4, z1 + d - 1, x2 - d + 1, t + i * 5 + 4, z2 - d + 1, "messing")
    cx, cz = (x1 + x2) // 2, (z1 + z2) // 2
    for i in range(12):
        zet(W, cx, t + 15 + i, cz, staaf("y"))
    zet(W, cx, t + 27, cz, "lamp")
    guhgezicht(W, cx, t + 7, z2 - 2, (0, 1), s=1.0)
    return t


def tweelingtorens(W, a=(-165, -22), c=(-165, 64), h=86):
    if not _in(W, a[0] - 12, Y0, a[1] - 12, c[0] + 12, Y0 + h + 40, c[1] + 12):
        return
    for (x, z) in (a, c):
        _toren_modern(W, x - 6, z - 6, x + 6, z + 6, h, z)
    # skybrug met tram erin
    yb = Y0 + 62
    x = a[0]
    za, zc = a[1] + 7, c[1] - 7
    for z in range(za, zc + 1):
        doos(W, x - 3, yb, z, x + 3, yb, z, "kkoper")
        rib = (z - za) % 4 == 0
        for y in range(yb + 1, yb + 8):
            for xx in (x - 3, x + 3):
                zet(W, xx, y, z, "messing" if rib else "glas_helder")
        doos(W, x - 3, yb + 8, z, x + 3, yb + 8, z, "messing" if rib else "glas_helder")
        if z % 8 == 0:
            zet(W, x, yb - 1, z, "lantaarn_h")
    # tram door de brug: kabel + cabine halverwege
    for z in range(za - 2, zc + 3):
        zet(W, x, yb + 7, z, ketting("z", "copper_chain"))
    VB.tramcabine(W, x, yb + 7, (za + zc) // 2, "z")
    # schoren onder de brug
    for s, zz in ((1, za), (-1, zc)):
        W.buis([(x + 0.5, yb - 14, zz - s * 3), (x + 0.5, yb - 0.5, zz + s * 10)], [0.9, 0.9], b("messing"))
    W.label(x, yb + 12, (za + zc) / 2, "skybrug met tram")
    W.label(a[0], Y0 + h + 30, a[1], "Tweelingtorens")


def passage(W, x1=-7, x2=7, z1=-124, z2=-70):
    """De Glazen Passage: tongewelf van glas en messing over de noordlaan, met hanglampen en een toegangsboog."""
    if not _in(W, x1 - 2, Y0, z1 - 2, x2 + 2, Y0 + 30, z2 + 2):
        return
    cx = (x1 + x2) / 2 + 0.5
    R = (x2 - x1) / 2 + 0.5
    yb = Y0 + 16
    for z in range(z1, z2 + 1):
        rib = (z - z1) % 5 == 0
        for i in range(48):
            t = i * math.pi / 47
            x = cx - math.cos(t) * R
            y = yb + math.sin(t) * R * 1.1
            zet(W, math.floor(x), math.floor(y), z, "messing" if rib else ("glas_helder" if (i // 6 + z // 5) % 3 else "glas"))
        if rib:
            for xx in (x1, x2):
                doos(W, xx, Y0, z, xx, yb, z, "messing")
        if z % 10 == 0:
            for y in range(int(yb + R * 1.1) - 5, int(yb + R * 1.1)):
                zet(W, int(cx), y, z, ketting("y"))
            zet(W, int(cx), int(yb + R * 1.1) - 6, z, "lantaarn_h")
    for z in (z2 + 1,):
        for i in range(-int(R) - 1, int(R) + 2):
            top = yb + int(math.sqrt(max(0, (R + 1) ** 2 - i * i)) * 1.1)
            zet(W, int(cx) + i, top, z, "kkoper")
        guhgezicht(W, int(cx), int(yb + R * 1.1) + 2, z2 + 1, (0, 1), s=0.9)
    W.label(cx, Y0 + 30, (z1 + z2) / 2, "De Glazen Passage")


def hoogkas(W, cx, cz, n=11, half=7, label="De Hoogkas (verticale boerderij)"):
    """Verticale boerderij: gestapelde glazen akkerverdiepingen met roze groeilicht, sproeiarmen,
    oogstlift langs de zijkant en een stortkoker naar de silo's."""
    x1, z1, x2, z2 = cx - half, cz - half, cx + half, cz + half
    hv = 6
    if not _in(W, x1 - 12, Y0, z1 - 6, x2 + 12, Y0 + n * hv + 20, z2 + 6):
        return
    gewassen = ["minecraft:wheat[age=7]", "minecraft:sweet_berry_bush[age=3]", "minecraft:pink_tulip",
                "minecraft:carrots[age=7]", "minecraft:allium", "minecraft:wheat[age=5]"]
    for f in range(n):
        y = Y0 + f * hv
        doos(W, x1, y, z1, x2, y, z2, "kkoper" if f % 2 else "kkoper1")
        doos(W, x1 + 1, y, z1 + 1, x2 - 1, y, z2 - 1, "akker")
        g = gewassen[f % len(gewassen)]
        for x in range(x1 + 1, x2):
            for z in range(z1 + 1, z2):
                if (z - z1) % 3 == 0:
                    zet(W, x, y, z, "minecraft:water[level=0]" if f % 2 == 0 else "hout_licht")
                else:
                    zet(W, x, y + 1, z, g)
        # groeilicht onder de volgende vloer
        for x in range(x1 + 2, x2 - 1, 3):
            for z in range(z1 + 2, z2 - 1, 3):
                zet(W, x, y + hv - 1, z, "gloed")
        # glazen gevel + messing stijlen
        for yy in range(y + 1, y + hv):
            for x in range(x1, x2 + 1):
                for z in (z1, z2):
                    zet(W, x, yy, z, "messing" if (x - x1) % 4 == 0 else "kasglas")
            for z in range(z1, z2 + 1):
                for x in (x1, x2):
                    zet(W, x, yy, z, "messing" if (z - z1) % 4 == 0 else "kasglas")
        # sproeiarm
        for x in range(x1 + 2, x2 - 1):
            zet(W, x, y + hv - 2, cz, staaf("x"))
        vonk(W, cx, y + hv - 2, cz, n=2, seed=f, kl=(190, 230, 255))
    top = Y0 + n * hv
    doos(W, x1, top, z1, x2, top, z2, "kkoper2")
    W.bol((cx + 0.5, top + 1, cz + 0.5), half - 1, b("kasglas"), ry=5, hollow=1, ymin=top + 1)
    guhgezicht(W, cx, top - 3, z2 + 1, (0, 1), s=1.2)
    # oogstlift (oostkant) met bakken
    for y in range(Y0, top + 4):
        for dz in (-1, 0, 1):
            zet(W, x2 + 2, y, cz + dz, "rooster" if dz else ketting("y", "copper_chain"))
    for yy in (Y0 + 9, Y0 + 27, Y0 + 45):
        doos(W, x2 + 1, yy, cz - 1, x2 + 3, yy + 1, cz + 1, "kkoper")
    tandwiel(W, (x2 + 2.5, top + 5.5, cz + 0.5), 2.4, "x", 1, "messing", "koper", tanden=8, spaken=4)
    # stortkoker naar twee silo's
    for i, (sx, sz) in enumerate(((x2 + 9, cz - 4), (x2 + 9, cz + 5))):
        W.cilinder(sx + 0.5, sz + 0.5, 3, Y0, Y0 + 16, b("kkoper2" if i else "kkoper1"))
        W.bol((sx + 0.5, Y0 + 17, sz + 0.5), 3, b("kkoper3"), ry=2, ymin=Y0 + 17)
        for y in range(Y0 + 3, Y0 + 16, 4):
            W.cilinder(sx + 0.5, sz + 0.5, 3.3, y, y, b("messing"), hollow=0.8)
        W.buis([(x2 + 3, top - 8, cz), (sx + 0.5, Y0 + 19, sz + 0.5)], [0.8, 0.8], b("koper1"))
    if label:
        W.label(cx, top + 8, cz, label)
    return top


def stoomorgel(W, x, z):
    """Stoomorgel: messing pijpen in een boog, roze stoompufjes, guh-gezichtje op de kast."""
    if not W.binnen(x, Y0, z, 12):
        return
    doos(W, x - 4, Y0, z - 1, x + 4, Y0 + 2, z + 1, "hout")
    doos(W, x - 4, Y0 + 3, z - 1, x + 4, Y0 + 3, z + 1, "messing")
    for i, dx in enumerate(range(-4, 5)):
        hh = 4 + int(6 * (1 - abs(dx) / 5.0))
        for y in range(Y0 + 4, Y0 + 4 + hh):
            zet(W, x + dx, y, z, "messing" if y < Y0 + 3 + hh else "kkoper")
        if i % 2 == 0:
            stoom(W, x + dx, Y0 + 4 + hh, z, n=2, h=3, dik=0.5, wind=(0, 0))
    guhgezicht(W, x, Y0 + 1, z + 2, (0, 1), s=0.5, oor=False)
    W.label(x, Y0 + 14, z, "stoomorgel")


def vadsfontein(W, cx, cz):
    """Vadsfontein: rond bekken met roze vadswater, drie schalen en vier waterradjes op de rand."""
    if not W.binnen(cx, Y0, cz, 12):
        return
    W.cilinder(cx + 0.5, cz + 0.5, 7, Y0, Y0 + 1, b("steen"))
    W.cilinder(cx + 0.5, cz + 0.5, 6, Y0 + 1, Y0 + 1, b("glas"))
    W.cilinder(cx + 0.5, cz + 0.5, 6, Y0, Y0, b("raamlicht"))
    for i, (r_, y) in enumerate(((3.5, 3), (2.5, 6), (1.5, 9))):
        W.cilinder(cx + 0.5, cz + 0.5, 0.8, Y0, Y0 + y, b("messing"))
        W.cilinder(cx + 0.5, cz + 0.5, r_, Y0 + y, Y0 + y, b("kkoper"))
        W.cilinder(cx + 0.5, cz + 0.5, r_ - 1, Y0 + y, Y0 + y, b("glas"))
    W.wguh(cx + 0.5, Y0 + 10, cz + 0.5, 0, skin="guh_golden")
    for k in range(4):
        a = k * math.pi / 2
        tandwiel(W, (cx + 0.5 + math.cos(a) * 7.6, Y0 + 2, cz + 0.5 + math.sin(a) * 7.6), 1.6,
                 "x" if k % 2 else "z", 1, "messing", "koper", tanden=6, spaken=3)
    if not VP.STIL:
        for k in range(18):
            a = k * 2 * math.pi / 18
            W.deeltjes.append((cx + 0.5 + math.cos(a) * 3.5, Y0 + 4 + (k % 3), cz + 0.5 + math.sin(a) * 3.5,
                               (255, 150, 210), 0.3, 1.0, "stip"))
    W.label(cx, Y0 + 14, cz, "vadsfontein")


def kiosk(W, x, z, kant=(0, 1)):
    """Knabbel-automaat: koperen kiosk met roze etalage, lampje en guh-oortjes."""
    if not W.binnen(x, Y0, z, 3):
        return
    doos(W, x, Y0, z, x + 1, Y0 + 2, z, "kkoper1")
    zet(W, x, Y0 + 1, z + kant[1], "glas")
    zet(W, x + 1, Y0 + 1, z + kant[1], "glas")
    zet(W, x, Y0 + 3, z, "lamp")
    zet(W, x + 1, Y0 + 3, z, "roze_wol")
    zet(W, x, Y0 + 2, z + kant[1], "guhs:patrijspoort_koper")


def meermast(W, cx, cz, h=56):
    """Zeppelin-meermast in de Stationswijk met een afgemeerde guh-zeppelin (rond, roze-koper, propellers, gezicht)."""
    if not _in(W, cx - 6, Y0, cz - 8, cx + 40, Y0 + h + 14, cz + 8):
        return
    for y in range(Y0, Y0 + h):
        w = max(1, int(3 - (y - Y0) / 22))
        for dx in (-w, w):
            for dz in (-w, w):
                zet(W, cx + dx, y, cz + dz, "rooster2")
        if (y - Y0) % 8 == 0:
            doos(W, cx - w, y, cz - w, cx + w, y, cz + w, "kkoper2")
    doos(W, cx - 3, Y0 + h, cz - 3, cx + 3, Y0 + h, cz + 3, "kkoper")
    zet(W, cx, Y0 + h + 1, cz, "messing")
    zet(W, cx, Y0 + h + 2, cz, "lamp")
    # de zeppelin (as langs x), neus tegen de mast
    zx, zy, zz = cx + 18.5, Y0 + h + 1, cz + 0.5
    W.bol((zx, zy, zz), 15, b("roze_wol" if not VP.STIL else "minecraft:gray_wool"), ry=6.5, rz=6.5)
    for dx in (-9, -3, 3, 9):
        ring(W, (zx + dx, zy, zz), 6.6 * math.sqrt(max(0, 1 - (dx / 15) ** 2)) + 0.4, "x", 1, "kkoper", 0.9)
    doos(W, int(zx) - 4, zy - 9, int(zz) - 1, int(zx) + 4, zy - 7, int(zz) + 1, "kkoper1")
    for x in range(int(zx) - 3, int(zx) + 4, 2):
        zet(W, x, zy - 8, int(zz) + 1, "raamlicht")
        zet(W, x, zy - 8, int(zz) - 1, "raamlicht")
    for dx in (-3, 3):
        zet(W, int(zx) + dx, zy - 6, int(zz), ketting("y"))
    for s in (-1, 1):
        tandwiel(W, (zx + 12, zy - 3, zz + s * 6.5), 2.0, "x", 1, "messing", "koper", tanden=3, spaken=3)
        W.bol((zx + 13, zy, zz + s * 1.0), 1.0, b("kkoper2"), ry=5.5, rz=0.8)
    # gezicht op de neus
    for dz in (-2, 2):
        zet(W, int(zx) - 15, int(zy) + 1, int(zz) + dz, "zwart")
    zet(W, int(zx) - 15, int(zy) - 1, int(zz), "magenta")
    for dz in (-4, 4):
        W.bol((zx - 8, zy + 6.5, zz + dz), 1.6, b("roze_wol"), ry=2.4)
    W.label(zx, zy + 10, zz, "guh-zeppelin aan de meermast")


# ============================================================================================ platteland
def pyloon(W, x, z, y0, h=30, as_="x"):
    """Hoogspanningsmast: koperen vakwerk dat smaller wordt, dwarsarmen met roze glazen isolatoren."""
    for y in range(y0, y0 + h):
        w = 3 - int(2.0 * (y - y0) / h)
        for dx in (-w, w):
            for dz in (-w, w):
                zet(W, x + dx, y, z + dz, "guhs:vw_vakwerkmast" if VP.DECO else ("rooster3" if (y - y0) % 3 else "kkoper3"))
        if (y - y0) % 6 == 3:
            for i in range(-w, w + 1):
                zet(W, x + i, y, z - w, "minecraft:iron_bars")
                zet(W, x + i, y, z + w, "minecraft:iron_bars")
    ux, uz = (1, 0) if as_ == "x" else (0, 1)
    for yy, L in ((y0 + h - 1, 6), (y0 + h - 7, 4)):
        for i in range(-L, L + 1):
            zet(W, x + ux * i, yy, z + uz * i, "kkoper2")
        for s in (-L, L):
            if VP.DECO:
                zet(W, x + ux * s, yy - 1, z + uz * s, f"guhs:vw_isolator[aan={VP.aan()},facing=down]")
                continue
            zet(W, x + ux * s, yy - 1, z + uz * s, "glas")
            zet(W, x + ux * s, yy - 2, z + uz * s, "gloed")
    zet(W, x, y0 + h, z, staaf("y"))


def hoogspanningslijn(W, pts, h=30, stap=34):
    """Mastenreeks langs een polylijn met doorhangende vadskabels (twee lagen)."""
    masten = []
    for (a, c) in zip(pts[:-1], pts[1:]):
        L = math.hypot(c[0] - a[0], c[1] - a[1])
        n = max(1, int(L / stap))
        for i in range(n):
            masten.append((a[0] + (c[0] - a[0]) * i / n, a[1] + (c[1] - a[1]) * i / n))
    masten.append(pts[-1])
    for i, (x, z) in enumerate(masten):
        nxt = masten[min(i + 1, len(masten) - 1)]
        prv = masten[max(i - 1, 0)]
        dx, dz = nxt[0] - prv[0], nxt[1] - prv[1]
        as_ = "z" if abs(dx) > abs(dz) else "x"
        y0 = int(_grond(W, x, z))
        if W.binnen(x, y0, z, 10):
            pyloon(W, int(x), int(z), y0, h, as_)
        if i + 1 < len(masten):
            x2, z2 = masten[i + 1]
            y2 = int(_grond(W, x2, z2))
            if _in(W, min(x, x2) - 7, y0, min(z, z2) - 7, max(x, x2) + 7, y0 + h + 2, max(z, z2) + 7):
                for (yy, L) in ((h - 3, 6), (h - 9, 4)):
                    ux, uz = (1, 0) if as_ == "x" else (0, 1)
                    for s in (-L, L):
                        kabel(W, (x + ux * s, y0 + yy, z + uz * s), (x2 + ux * s, y2 + yy, z2 + uz * s), doorzak=4.0)


def _grond(W, x, z):
    T = getattr(W, "terrein", None)   # [zone 7 kaart] the real ground (never a tree crown or a roof)
    if T is not None and W.binnen(x, Y0, z):
        t = int(T[W.vx(x), W.vz(z)])
        return Y0 if t < 0 or t > Y0 + 30 else t + 1
    hgt = W.hoogte(x, z) if W.binnen(x, Y0, z) else None
    if hgt is None or hgt > Y0 + 30:
        return Y0
    return int(round(hgt)) + 1


def windturbine(W, x, z, h=32, fase=0.2):
    """Koperen windturbine (park op de rug): ronde mast, gondel, rotor met zes bladen naar het zuiden."""
    y0 = _grond(W, x, z)
    if not _in(W, x - 14, y0, z - 6, x + 14, y0 + h + 15, z + 6):
        return
    W.cilinder(x + 0.5, z + 0.5, 1.4, y0, y0 + h, b("kkoper2"))
    for y in range(y0 + 6, y0 + h, 8):
        W.cilinder(x + 0.5, z + 0.5, 1.7, y, y, b("messing"))
    doos(W, x - 1, y0 + h, z - 3, x + 1, y0 + h + 2, z + 1, "kkoper1")
    zet(W, x, y0 + h + 3, z - 2, "lamp")
    c = (x + 0.5, y0 + h + 1.5, z + 2.5)
    W.bol(c, 1.4, b("messing"))
    for j in range(6):
        a = fase + j * math.pi / 3
        W.buis([c, (c[0] + math.cos(a) * 13, c[1] + math.sin(a) * 13, c[2])], [0.9, 0.5], b("kkoper"))
    zet(W, x, y0 + 1, z + 2, "lamp")


def vadskassen(W, cx, cz):
    """Vadskassen: drie glazen koepels met koperen ribben, verbonden door een glazen gang; sproeiarmen erboven."""
    if not _in(W, cx - 40, Y0, cz - 30, cx + 40, Y0 + 30, cz + 30):
        return
    for i, (dx, dz, r_) in enumerate(((-22, 0, 11), (6, -8, 13), (22, 12, 9))):
        x, z = cx + dx, cz + dz
        doos(W, x - r_, Y0 - 1, z - r_, x + r_, Y0 - 1, z + r_, "akker")
        for xx in range(int(x - r_ + 2), int(x + r_ - 1)):
            for zz in range(int(z - r_ + 2), int(z + r_ - 1)):
                if (xx - x) ** 2 + (zz - z) ** 2 < (r_ - 2) ** 2:
                    zet(W, xx, Y0, zz, ["minecraft:carrots[age=7]", "minecraft:sweet_berry_bush[age=3]",
                                        "minecraft:pink_tulip", "minecraft:wheat[age=7]"][(xx // 3 + zz // 3 + i) % 4])
        W.bol((x + 0.5, Y0, z + 0.5), r_, b("kasglas"), ry=r_ * 0.8, hollow=1, ymin=Y0)
        for k in range(8):
            a = k * math.pi / 4
            pts = [(x + 0.5 + math.cos(a) * r_ * math.cos(p), Y0 + r_ * 0.8 * math.sin(p), z + 0.5 + math.sin(a) * r_ * math.cos(p))
                   for p in np.linspace(0, math.pi / 2, 9)]
            W.buis(pts, [0.55] * 9, b("kkoper"))
        top = Y0 + int(r_ * 0.8)
        for y in range(top, top + 4):
            zet(W, x, y, z, staaf("y"))
        for s in (-1, 1):
            for j in range(1, 6):
                zet(W, x + s * j, top + 3, z, staaf("x"))
            vonk(W, x + s * 6, top + 2, z, n=3, seed=i * 2 + s, kl=(190, 230, 255))
    W.buis([(cx - 11, Y0 + 2, cz), (cx - 7, Y0 + 2, cz - 6)], [1.6, 1.6], b("kasglas"))
    W.buis([(cx + 19, Y0 + 2, cz - 4), (cx + 15, Y0 + 2, cz + 6)], [1.6, 1.6], b("kasglas"))
    W.label(cx, Y0 + 20, cz, "Vadskassen")


def akker(W, x1, z1, x2, z2, gewas="minecraft:wheat[age=7]", geoogst=None, sproeiers=True):
    """Akker met rijen gewas, waterslootjes en sproeimasten. geoogst = x-grens tot waar al geoogst is."""
    if not _in(W, x1, Y0, z1, x2, Y0 + 12, z2):
        return
    for x in range(x1, x2 + 1):
        if not W.binnen(x, Y0, z1, 2) and not W.binnen(x, Y0, z2, 2):
            pass
        for z in range(z1, z2 + 1):
            if not W.binnen(x, Y0, z):
                continue
            if (z - z1) % 9 == 4:
                zet(W, x, Y0 - 1, z, "minecraft:water[level=0]")
                continue
            zet(W, x, Y0 - 1, z, "akker")
            if geoogst is not None and x < geoogst:
                if (x + z) % 5 == 0:
                    zet(W, x, Y0, z, "minecraft:wheat[age=1]")
            else:
                zet(W, x, Y0, z, gewas)
    if sproeiers:
        for x in range(x1 + 8, x2, 20):
            for z in range(z1 + 4, z2, 18):
                for y in range(Y0, Y0 + 5):
                    zet(W, x, y, z, "kkoper2")
                for s in (-1, 1):
                    for j in range(1, 6):
                        zet(W, x + s * j, Y0 + 5, z, staaf("x"))
                zet(W, x, Y0 + 6, z, "lamp")
                vonk(W, x + 5, Y0 + 4, z, n=3, seed=x, kl=(190, 230, 255))


def stoomtractor(W, x, z, kant=(1, 0)):
    """Stoomtractor: koperen ketel, grote achterwielen (tandwiel-velgen), schoorsteen met roze stoom, guh aan het stuur."""
    if not W.binnen(x, Y0, z, 8):
        return
    dx, dz = kant
    as_ = "x" if dx else "z"
    W.buis([(x - dx * 2 + 0.5, Y0 + 2.5, z - dz * 2 + 0.5), (x + dx * 3 + 0.5, Y0 + 2.5, z + dz * 3 + 0.5)],
           [1.4, 1.2], b("koper1"))
    wa = "z" if dx else "x"
    for s in (-1, 1):
        tandwiel(W, (x - dx * 2 + 0.5 + s * dz * 2.2, Y0 + 2.2, z - dz * 2 + 0.5 + s * dx * 2.2), 2.2, wa, 1,
                 "baksteen_donker", "messing", tanden=10, spaken=5)
        tandwiel(W, (x + dx * 3 + 0.5 + s * dz * 1.8, Y0 + 1.2, z + dz * 3 + 0.5 + s * dx * 1.8), 1.2, wa, 1,
                 "baksteen_donker", "messing", tanden=6, spaken=3)
    for y in range(Y0 + 3, Y0 + 7):
        zet(W, x + dx * 3, y, z + dz * 3, "baksteen")
    stoom(W, x + dx * 3, Y0 + 7, z + dz * 3, n=5, h=8, dik=0.9)
    W.wguh(x - dx * 2.5 + 0.5, Y0 + 3, z - dz * 2.5 + 0.5, 270 if dx > 0 else 90, skin="guh_golden", sitting=True)


def oogstautomaat(W, x, z):
    """Oogst-automaat (stoommaaidorser): brede messing bak met maaihaspel voorop, stortpijp opzij, schoorsteen."""
    if not W.binnen(x, Y0, z, 12):
        return
    doos(W, x - 3, Y0 + 1, z - 3, x + 3, Y0 + 5, z + 3, "kkoper1")
    doos(W, x - 3, Y0 + 6, z - 3, x + 3, Y0 + 6, z + 3, plaat("kkoper3"))
    doos(W, x - 3, Y0 + 3, z - 3, x + 3, Y0 + 3, z + 3, "messing")
    for zz in (z - 1, z + 1):
        zet(W, x - 3, Y0 + 4, zz, "guhs:patrijspoort_koper")
    tandwiel(W, (x + 5.5, Y0 + 1.5, z + 0.5), 1.6, "z", 9, "hout", "messing", tanden=6, spaken=4)
    for zz in range(z - 4, z + 5):
        zet(W, x + 4, Y0, zz, "messing")
    W.buis([(x + 0.5, Y0 + 5, z - 3), (x + 0.5, Y0 + 7, z - 9)], [0.8, 0.8], b("koper"))
    for s in (-1, 1):
        tandwiel(W, (x - 2.5, Y0 + 1, z + 0.5 + s * 3.6), 1.6, "z", 1, "baksteen_donker", "messing", tanden=8, spaken=4)
        tandwiel(W, (x + 2.5, Y0 + 1, z + 0.5 + s * 3.6), 1.6, "z", 1, "baksteen_donker", "messing", tanden=8, spaken=4)
    for y in range(Y0 + 7, Y0 + 11):
        zet(W, x - 2, y, z, "baksteen")
    stoom(W, x - 2, Y0 + 11, z, n=6, h=10, dik=1.1)
    guhgezicht(W, x + 4, Y0 + 4, z, (1, 0), s=0.6, oor=False)
    W.label(x, Y0 + 14, z, "oogst-automaat + stoomtractor")


def watertoren(W, x, z):
    y0 = _grond(W, x, z)
    if not _in(W, x - 8, y0, z - 8, x + 8, y0 + 40, z + 8):
        return
    for (dx, dz) in ((-4, -4), (4, -4), (-4, 4), (4, 4)):
        W.buis([(x + 0.5 + dx, y0, z + 0.5 + dz), (x + 0.5 + dx * 0.5, y0 + 22, z + 0.5 + dz * 0.5)], [0.7, 0.7], b("rooster3"))
    W.cilinder(x + 0.5, z + 0.5, 6, y0 + 22, y0 + 31, b("kkoper1"))
    for y in (y0 + 22, y0 + 26, y0 + 31):
        W.cilinder(x + 0.5, z + 0.5, 6.3, y, y, b("beitel"), hollow=0.8)
    for i in range(6):
        W.cilinder(x + 0.5, z + 0.5, max(0.5, 6.4 - i * 1.1), y0 + 32 + i, y0 + 32 + i, b("kkoper3"))
    guhgezicht(W, x, y0 + 27, z + 6, (0, 1), s=1.0)
    W.label(x, y0 + 40, z, "watertoren")


def seinpaal(W, x, z, stand=0):
    """Semafoor langs de grote weg: hoge paal met twee armen en een lampje."""
    y0 = _grond(W, x, z)
    if not W.binnen(x, y0, z, 4):
        return
    for y in range(y0, y0 + 10):
        zet(W, x, y, z, "minecraft:dark_oak_fence" if y < y0 + 9 else "messing")
    for i in range(1, 4):
        zet(W, x + i, y0 + 8 - (i if stand else 0), z, "roze" if i == 3 else "kkoper")
        zet(W, x - i, y0 + 6 + (0 if stand else -i + 1), z, "papier" if i == 3 else "kkoper")
    zet(W, x, y0 + 10, z, "lamp")


def weerstation(W, x, z):
    y0 = _grond(W, x, z)
    if not _in(W, x - 8, y0, z - 8, x + 8, y0 + 20, z + 8):
        return
    doos(W, x - 2, y0, z - 2, x + 2, y0 + 3, z + 2, "messing")
    zet(W, x, y0 + 4, z, "guhs:knabbel_weerstation")
    for i in range(10):
        zet(W, x, y0 + 5 + i, z, staaf("y"))
    for s in (-1, 1):
        zet(W, x + s, y0 + 14, z, "messing")
        zet(W, x, y0 + 14, z + s, "messing")
    zet(W, x, y0 + 15, z, "lamp")
    for i, (dx, dz) in enumerate(((5, 3), (-5, 2), (2, -5))):
        zet(W, x + dx, y0, z + dz, "guhs:wolkenantenne_%d" % (i + 1))
    W.label(x, y0 + 18, z, "weerheuvel")


def mijnspoor(W, pts):
    """Smalspoor met koperen bielzen; locomotiefje + ertskarretjes worden apart gezet."""
    for (a, c) in zip(pts[:-1], pts[1:]):
        L = int(max(abs(c[0] - a[0]), abs(c[1] - a[1])))
        langs_x = abs(c[0] - a[0]) >= abs(c[1] - a[1])
        for i in range(L + 1):
            x = int(round(a[0] + (c[0] - a[0]) * i / max(L, 1)))
            z = int(round(a[1] + (c[1] - a[1]) * i / max(L, 1)))
            if not W.binnen(x, Y0, z, 1):
                continue
            y = _grond(W, x, z)
            zet(W, x, y - 1, z, "minecraft:gravel")
            zet(W, x, y, z, ("guhs:vw_smalspoor[vorm=%s]" % ("x" if langs_x else "z")) if VP.DECO else
                "minecraft:rail[shape=%s,waterlogged=false]" % ("east_west" if langs_x else "north_south"))


def locomotief(W, x, z, as_="x", n_karren=3):
    if not W.binnen(x, Y0, z, 30):
        return
    y = _grond(W, x, z)
    ux, uz = (1, 0) if as_ == "x" else (0, 1)
    W.buis([(x + 0.5, y + 1.8, z + 0.5), (x + 0.5 + ux * 6, y + 1.8, z + 0.5 + uz * 6)], [1.3, 1.3], b("koper"))
    doos(W, x - ux * 3 - uz, y, z - uz * 3 - ux, x - ux * 1 + uz, y + 3, z - uz * 1 + ux, "hout")
    doos(W, x - ux * 3 - uz, y + 4, z - uz * 3 - ux, x - ux * 1 + uz, y + 4, z - uz * 1 + ux, plaat("kkoper3"))
    for i in range(3):
        zet(W, x + ux * 5, y + 3 + i, z + uz * 5, "baksteen_donker")
    stoom(W, x + ux * 5, y + 6, z + uz * 5, n=6, h=10, dik=1.0, wind=(-0.6, 0.0))
    if VP.DECO:   # [zone 7 kaart] the boiler front with the guh face + ore carts on the track
        zet(W, x + ux * 7, y + 1, z + uz * 7, f"guhs:vw_locketel[facing={VP.richting(ux, uz)}]")
        for k in range(n_karren):
            zet(W, x - ux * (5 + k * 2), y, z - uz * (5 + k * 2), f"guhs:vw_ertskar[facing={VP.richting(ux, uz)}]")
        return
    guhgezicht(W, x + ux * 7, y + 2, z + uz * 7, (ux, uz), s=0.5, oor=False)
    for k in range(n_karren):
        kx, kz = x - ux * (6 + k * 4), z - uz * (6 + k * 4)
        doos(W, kx - uz, y, kz - ux, kx + ux * 2 + uz, y + 1, kz + uz * 2 + ux, "kkoper2")
        doos(W, kx - uz, y + 2, kz - ux, kx + ux * 2 + uz, y + 2, kz + uz * 2 + ux, "minecraft:raw_copper_block")


def mijntoren(W, x, z):
    """Erstoren bij de Kopermijn: houten bok met groot schachtwiel en een stortgoot."""
    y0 = _grond(W, x, z)
    if not _in(W, x - 10, y0, z - 10, x + 10, y0 + 34, z + 10):
        return
    for (dx, dz) in ((-4, -3), (4, -3), (-4, 3), (4, 3)):
        W.buis([(x + 0.5 + dx, y0, z + 0.5 + dz), (x + 0.5 + dx * 0.3, y0 + 24, z + 0.5 + dz * 0.3)], [0.6, 0.6], b("balk"))
    doos(W, x - 2, y0 + 22, z - 2, x + 2, y0 + 24, z + 2, "hout")
    tandwiel(W, (x + 0.5, y0 + 28, z + 0.5), 4.5, "z", 1, "messing", "koper", spaken=6)
    W.buis([(x + 2, y0 + 16, z), (x + 10, y0 + 4, z)], [1.0, 1.0], b("kkoper2"))
    W.label(x, y0 + 36, z, "ertstoren (Kopermijn)")


def teslatoren(W, x, z, h=40):
    y0 = _grond(W, x, z)
    if not _in(W, x - 8, y0, z - 8, x + 8, y0 + h + 10, z + 8):
        return
    for y in range(y0, y0 + h):
        w = 3 if y < y0 + h // 2 else 2
        for dx in (-w, w):
            for dz in (-w, w):
                zet(W, x + dx, y, z + dz, "rooster")
        if (y - y0) % 5 == 0:
            W.cilinder(x + 0.5, z + 0.5, w + 0.5, y, y, b("kkoper"), hollow=0.9)
    W.bol((x + 0.5, y0 + h + 3, z + 0.5), 5, b("kkoper1"), ry=3)
    W.bol((x + 0.5, y0 + h + 3, z + 0.5), 3.4, b("gloed"), ry=2.2)
    vonk(W, x, y0 + h + 3, z, n=26, seed=5)
    W.label(x, y0 + h + 10, z, "teslatoren")


def raket(W, x, z):
    y0 = _grond(W, x, z)
    if not _in(W, x - 10, y0, z - 10, x + 10, y0 + 40, z + 10):
        return
    doos(W, x - 6, y0, z - 6, x + 6, y0, z + 6, "steen")
    W.cilinder(x + 0.5, z + 0.5, 2.6, y0 + 3, y0 + 24, b("kkoper"))
    for y in (y0 + 8, y0 + 16):
        W.cilinder(x + 0.5, z + 0.5, 2.9, y, y, b("messing"))
    for i in range(7):
        W.cilinder(x + 0.5, z + 0.5, max(0.4, 2.6 - i * 0.4), y0 + 25 + i, y0 + 25 + i, b("roze"))
    for (dx, dz) in ((3, 0), (-3, 0), (0, 3), (0, -3)):
        doos(W, x + dx, y0 + 1, z + dz, x + dx, y0 + 6, z + dz, "messing")
    zet(W, x, y0 + 14, z + 3, "guhs:patrijspoort_koper")
    for y in range(y0 + 1, y0 + 30):
        zet(W, x + 6, y, z, "rooster3")
    for i in range(1, 4):
        zet(W, x + 6 - i, y0 + 20, z, "kkoper2")
    stoom(W, x, y0 + 1, z, n=4, h=2, dik=1.4, wind=(1.0, 0.4))
    W.label(x, y0 + 36, z, "raket op het lanceerplatform")


def zeppelinwrak(W, x, z):
    y0 = _grond(W, x, z)
    if not _in(W, x - 24, y0 - 4, z - 10, x + 24, y0 + 16, z + 10):
        return
    m = W.bol((x + 0.5, y0 + 3, z + 0.5), 20, b("minecraft:white_wool"), ry=7, rz=7, hollow=1.2)
    W.bol((x + 9.5, y0 + 6, z + 0.5), 9, None, ry=5, rz=9)
    W.bol((x - 6.5, y0 + 8, z + 3.5), 4, None, ry=3, rz=4)
    for dx in (-14, -7, 0, 7, 14):
        ring(W, (x + 0.5 + dx, y0 + 3, z + 0.5), 7 * math.sqrt(max(0, 1 - (dx / 20.0) ** 2)), "x", 1, "kkoper3", 1.0)
    doos(W, x - 3, y0 - 1, z + 6, x + 3, y0 + 1, z + 9, "kkoper1")
    zet(W, x, y0 + 2, z + 9, "minecraft:air")
    W.bol((x - 14.5, y0 + 4, z + 0.5), 3, b("roze_wol"), ry=3)
    stoom(W, x + 4, y0 + 7, z, n=3, h=5, dik=1.0)
    W.label(x, y0 + 14, z, "kapotte zeppelin")


def testbaan(W, x1, z1, x2, z2):
    """Testbaan met een portaal waaraan een testpop met vliegpak hangt."""
    if not _in(W, x1 - 4, Y0, z1 - 4, x2 + 4, Y0 + 20, z2 + 4):
        return
    for x in range(x1, x2 + 1):
        for z in (z1, z2):
            zet(W, x, _grond(W, x, z) - 1, z, "minecraft:dirt_path")
    for z in range(z1, z2 + 1):
        for x in (x1, x2):
            zet(W, x, _grond(W, x, z) - 1, z, "minecraft:dirt_path")
    gx, gz = (x1 + x2) // 2, z1
    for s in (-4, 4):
        for y in range(Y0, Y0 + 12):
            zet(W, gx + s, y, gz, "rooster")
    for i in range(-4, 5):
        zet(W, gx + i, Y0 + 12, gz, "kkoper2")
    for y in range(Y0 + 7, Y0 + 12):
        zet(W, gx, y, gz, ketting("y"))
    W.wguh(gx + 0.5, Y0 + 4.5, gz + 0.5, 180, skin="guh_snow")
    zet(W, gx, Y0 + 5, gz - 1, "kkoper")
    zet(W, gx, Y0 + 4, gz - 1, "rooster")
    W.label(gx, Y0 + 15, gz, "testbaan: vliegpak-testpop")


def stuwdam(W, cx, cz):
    """Stuwdam waar de rivier binnenkomt: bakstenen dam dwars op de rivier, drie turbinehuizen met roze ramen,
    waterraderen en schuiven."""
    if not _in(W, cx - 30, Y0 - 8, cz - 30, cx + 30, Y0 + 26, cz + 30):
        return
    # de rivier loopt diagonaal (x = -z); de dam staat haaks daarop (langs x = z)
    for t in range(-20, 21):
        x, z = cx + t * 0.7071, cz + t * 0.7071
        doos(W, x - 1.5, Y0 - 8, z - 1.5, x + 1.5, Y0 + 3, z + 1.5, "baksteen")
        zet(W, x, Y0 + 4, z, "kkoper2")
    for k, t in enumerate((-12, 0, 12)):
        x, z = int(cx + t * 0.7071), int(cz + t * 0.7071)
        doos(W, x - 4, Y0 + 4, z - 4, x + 4, Y0 + 12, z + 4, "baksteen_donker")
        doos(W, x - 5, Y0 + 13, z - 5, x + 5, Y0 + 13, z + 5, "messing")
        for i in range(5):
            doos(W, x - 4 + i, Y0 + 14 + i, z - 4 + i, x + 4 - i, Y0 + 14 + i, z + 4 - i, "kkoper3")
        for dx in (-2, 0, 2):
            for y in (Y0 + 6, Y0 + 9):
                zet(W, x + dx, y, z + 4, "glas")
                zet(W, x + dx, y, z + 3, "raamlicht")
        tandwiel(W, (x - 5.5, Y0 + 2, z - 5.5), 5, "z", 2, "hout", "messing", spaken=8)
        stoom(W, x, Y0 + 19, z, n=4, h=6, dik=0.8)
    W.label(cx, Y0 + 24, cz, "stuwdam + turbinehuizen")


# layout platteland (ook voor de kaart)
WINDPARK = [(372, -246), (398, -232), (424, -218), (450, -204), (476, -190)]
RUG = ((360, -252), (490, -182), 26, 9)       # rug onder het windpark: p0, p1, breedte, hoogte
KASTORENS = [(212, -350), (240, -366), (204, -380)]
VADSKASSEN = (305, -282)
AKKERS = [(195, -310, 270, -258, "minecraft:wheat[age=7]"), (-200, -360, -120, -300, "minecraft:carrots[age=7]")]
OOGST = (232, -284)
TRACTOR = (215, -265)
WATERTOREN = (262, -228)
WEERHEUVEL = (175, -420, 30, 12)              # x, z, straal, hoogte
SEINPALEN = [(7, 300), (7, 340), (7, 380), (7, 420)]
MIJNSPOOR = [(-140, -450), (-140, -290), (-25, -290), (-25, -232)]
LOC = (-110, -290)
MIJNTOREN = (-128, -462)
HOOGSPANNING = [[(372, -246), (330, -200), (270, -150), (242, -100)],
                [(120, -300), (60, -250), (30, -246)],
                [(330, 20), (246, 20)]]
TESLA = (330, -440)
RAKET = (360, -330)
WRAK = (430, -430)
TESTBAAN = (380, -400, 450, -360)
KRATERS = [(320, -360, 8), (345, -410, 11), (400, -320, 7), (455, -340, 9), (310, -460, 6), (390, -455, 8)]
STUWDAM = (-300, 300)


def platteland(W):
    for (x, z) in WINDPARK:
        windturbine(W, x, z, fase=0.2 + x * 0.01)
    import vplat as VP2
    for i, (x, z, n) in enumerate(VP2.RONDE_KASTORENS):
        VP2.kastoren_rond(W, x, z, n=n, seed=i)
    W.label(212, Y0 + 60, -350, "kastorens")
    vadskassen(W, *VADSKASSEN)
    for (x1, z1, x2, z2, g) in AKKERS:
        akker(W, x1, z1, x2, z2, g, geoogst=(OOGST[0] if x1 == 195 else None))
    oogstautomaat(W, *OOGST)
    stoomtractor(W, *TRACTOR)
    watertoren(W, *WATERTOREN)
    weerstation(W, WEERHEUVEL[0], WEERHEUVEL[1])
    for i, (x, z) in enumerate(SEINPALEN):
        seinpaal(W, x, z, stand=i % 2)
    mijnspoor(W, MIJNSPOOR)
    locomotief(W, LOC[0], LOC[1], "x")
    mijntoren(W, *MIJNTOREN)
    for lijn in HOOGSPANNING:
        hoogspanningslijn(W, lijn)
    VP2.teslatoren(W, *TESLA)
    raket(W, *RAKET)
    VP2.zeppelinwrak(W, *WRAK)
    testbaan(W, *TESTBAAN)
    stuwdam(W, *STUWDAM)
    VP2.platteland_extra(W)


def relief(X, Z):
    """Extra hoogte op het platteland: de rug van het windpark, de weerheuvel, kraters in het proefveld."""
    (ax, az), (bx, bz), br, bh = RUG
    dx, dz = bx - ax, bz - az
    L2 = dx * dx + dz * dz
    t = np.clip(((X - ax) * dx + (Z - az) * dz) / L2, 0, 1)
    d = np.hypot(X - (ax + t * dx), Z - (az + t * dz))
    h = bh * np.clip(1 - (d / br) ** 2, 0, 1)
    wx, wz, wr, wh = WEERHEUVEL
    h += wh * np.clip(1 - ((X - wx) ** 2 + (Z - wz) ** 2) / wr ** 2, 0, 1)
    for (kx, kz, kr) in KRATERS:
        q = ((X - kx) ** 2 + (Z - kz) ** 2) / kr ** 2
        h -= 3.5 * np.clip(1 - q, 0, 1)
        h += 1.0 * np.clip(1 - np.abs(q - 1.15) * 4, 0, 1)
    import vplat as VP2
    return h + VP2.heuvels(X, Z)


def stad(W):
    vadsnet(W)
    zweefplatforms(W)
    vadsspiraal(W, *SPIRAAL)
    tweelingtorens(W)
    passage(W)
    hoogkas(W, *HOOGKAS)
    stoomorgel(W, -9, 98)
    vadsfontein(W, -38, 42)
    meermast(W, *MEERMAST)
    for z in range(-210, 215, 40):
        if abs(z) > 64:
            kiosk(W, 5, z, (0, 1))
            kiosk(W, -6, z + 12, (0, -1))
    for x in range(-210, 215, 40):
        if abs(x) > 64:
            kiosk(W, x, 5, (0, 1))


SPIRAAL = (160, -40)
HOOGKAS = (-62, -172)
MEERMAST = (150, 152)
