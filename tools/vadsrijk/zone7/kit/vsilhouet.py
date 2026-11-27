"""Vadswatt, ronde "fantasy": meer silhouet boven de daken.

- stadstorens: vijf fantasy-torens tussen de huizen (de Klokspits, twee getrapte Taarttorens die een beetje
  scheef zakken, de Luchtschiphaven met dokarmen en afgemeerde schepen, en de Bloementoren met hangende tuinen).
- luchtschepen: kleine guh-zeppelins die boven de stad varen.
"""
import math
import numpy as np
import vpalet as VP
from vpalet import b, trap, plaat, staaf, ketting
import vbouw as VB
import vmuur as VM
from vbouw import doos, zet, stoom, vonk, tandwiel, ring, schijf, guhgezicht, kabel, Y0

STADSTORENS = [(-70, 92, "klokspits"), (95, -62, "taart"), (185, 88, "luchthaven"), (-150, -100, "taart"),
               (45, -172, "bloemen")]
LUCHTSCHEPEN = [(40, Y0 + 112, 150, 20, "x"), (60, Y0 + 96, -110, 16, "z"), (-160, Y0 + 88, 150, 14, "x"),
                (130, Y0 + 110, 30, 12, "z")]


def _vrijmaken(W, cx, cz, r, h):
    W.cilinder(cx, cz, r, Y0, Y0 + h, "minecraft:air")
    W.cilinder(cx, cz, r, Y0 - 1, Y0 - 1, b("steen2"))


def luchtschip(W, x, y, z, L=16, as_="x", kleur="roze_wol"):
    """Kleine guh-zeppelin: roze ballon met koperen banden, gondel met lichtjes, propellers, staartvinnen, gezicht."""
    if not W.raakt(x - L - 4, y - 10, z - L - 4, x + L + 4, y + 10, z + L + 4):
        return
    ux, uz = (1, 0) if as_ == "x" else (0, 1)
    px, pz = uz, ux
    R = L * 0.38
    W.bol((x + 0.5, y, z + 0.5), L, b(kleur), ry=R, rz=R) if as_ == "x" else W.bol((x + 0.5, y, z + 0.5), R, b(kleur), ry=R, rz=L)
    for t in (-0.55, -0.15, 0.25, 0.6):
        rr = R * math.sqrt(max(0, 1 - t * t)) + 0.4
        ring(W, (x + 0.5 + ux * t * L, y, z + 0.5 + uz * t * L), rr, as_, 1, "kkoper", 0.9)
    # gondel
    g = int(y - R - 3)
    for i in range(-int(L * 0.3), int(L * 0.3) + 1):
        for j in (-1, 0, 1):
            zet(W, x + ux * i + px * j, g, z + uz * i + pz * j, "kkoper1")
            zet(W, x + ux * i + px * j, g + 1, z + uz * i + pz * j, "raamlicht" if j == 0 or i % 2 else "kkoper1")
        if i % 4 == 0:
            zet(W, x + ux * i, g + 2, z + uz * i, ketting("y"))
    for s in (-1, 1):
        zet(W, x + ux * s * int(L * 0.3), g, z + uz * s * int(L * 0.3), "lamp")
    # staart (achteraan = -as): vinnen en propeller
    sx, sz = x - ux * int(L * 0.9), z - uz * int(L * 0.9)
    for (dy, dp) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        for i in range(1, int(R * 0.9) + 2):
            for j in range(3):
                zet(W, sx + ux * j + px * dp * (i + 1), int(y + dy * (i + 1)), sz + uz * j + pz * dp * (i + 1),
                    "roze" if i > R * 0.6 else "kkoper1")
    tandwiel(W, (sx - ux * 1.5 + 0.5, y, sz - uz * 1.5 + 0.5), 2.4, as_, 1, "messing", "koper", tanden=3, spaken=3)
    # gezicht + oortjes op de neus
    nx, nz = x + ux * (L - 1), z + uz * (L - 1)
    for s in (-2, 2):
        zet(W, nx + px * s, int(y + 1), nz + pz * s, "zwart")
        zet(W, x + ux * int(L * 0.5) + px * s, int(y + R + 0.5), z + uz * int(L * 0.5) + pz * s, kleur)
        zet(W, x + ux * int(L * 0.5) + px * s, int(y + R + 1.5), z + uz * int(L * 0.5) + pz * s, kleur)
    zet(W, nx + ux, int(y - 1), nz + uz, "magenta")
    stoom(W, sx, int(y + 2), sz, n=4, h=6, dik=0.7, wind=(-0.5 * ux, -0.5 * uz))


def klokspits(W, cx, cz, h=58):
    _vrijmaken(W, cx, cz, 8, h + 40)
    doos(W, cx - 6, Y0 - 1, cz - 6, cx + 6, Y0 + 3, cz + 6, "steen")
    doos(W, cx - 5, Y0 + 4, cz - 5, cx + 5, Y0 + h, cz + 5, "baksteen")
    for s in (-1, 1):
        for t in (-1, 1):
            doos(W, cx + s * 5, Y0 + 4, cz + t * 5, cx + s * 6, Y0 + h + 2, cz + t * 6, "steen")
            VM.koepel(W, cx + s * 5.5 + 0.5, cz + t * 5.5 + 0.5, Y0 + h + 3, 1.4, "spits", spits=False)
    for yy in range(Y0 + 10, Y0 + h - 8, 8):
        doos(W, cx - 5, yy, cz - 5, cx + 5, yy, cz + 5, "kkoper2")
        for (dx, dz) in ((0, 6), (0, -6), (6, 0), (-6, 0)):
            zet(W, cx + dx, yy + 3, cz + dz, "raamlicht")
            zet(W, cx + dx, yy + 4, cz + dz, "raamlicht")
    yc = Y0 + h - 6
    for (k, as_, d) in (("z", "z", 1), ("z", "z", -1), ("x", "x", 1), ("x", "x", -1)):
        c = (cx + 0.5 + (d * 6 if as_ == "x" else 0), yc, cz + 0.5 + (d * 6 if as_ == "z" else 0))
        if VP.DECO:   # [zone 7 kaart] the real vadsklok (3x3) on all four faces
            f = {("x", 1): "east", ("x", -1): "west", ("z", 1): "south", ("z", -1): "north"}[(as_, d)]
            ux, uz = (0, 1) if as_ == "x" else (1, 0)
            for i in (-1, 0, 1):
                for j in (-1, 0, 1):
                    zet(W, math.floor(c[0]) + ux * i, yc + j, math.floor(c[2]) + uz * i, "minecraft:air")
            zet(W, math.floor(c[0]), yc, math.floor(c[2]), f"guhs:vw_vadsklok[aan={VP.aan()},facing={f},maat=2]")
            continue
        schijf(W, c, 3.6, as_, 1, "papier")
        ring(W, c, 4.2, as_, 1, "messing", 1.2)
        zet(W, math.floor(c[0]), yc + 1, math.floor(c[2]), "zwart")
        zet(W, math.floor(c[0]), yc + 2, math.floor(c[2]), "zwart")
    # achtkante lantaarn + naald
    W.cilinder(cx + 0.5, cz + 0.5, 4.2, Y0 + h + 1, Y0 + h + 1, b("steen"))
    W.cilinder(cx + 0.5, cz + 0.5, 3.4, Y0 + h + 2, Y0 + h + 8, b("glas"), hollow=1)
    W.cilinder(cx + 0.5, cz + 0.5, 2.4, Y0 + h + 2, Y0 + h + 8, b("gloed"))
    for a in range(8):
        t = a * math.pi / 4
        for yy in range(Y0 + h + 2, Y0 + h + 9):
            zet(W, math.floor(cx + 0.5 + math.cos(t) * 3.1), yy, math.floor(cz + 0.5 + math.sin(t) * 3.1), "messing")
    VM.koepel(W, cx + 0.5, cz + 0.5, Y0 + h + 9, 4.0, "spits")
    W.label(cx, Y0 + h + 30, cz, "De Klokspits")


def taarttoren(W, cx, cz, n=6, r0=8.0, seed=0):
    """Getrapte 'taart'-toren: gestapelde ronde verdiepingen met overstekende koperen rokken, balkons en ramen;
    elke verdieping schuift een fractie op, zodat de toren een tikje scheef zakt."""
    _vrijmaken(W, cx, cz, r0 + 3, n * 9 + 30)
    W.cilinder(cx + 0.5, cz + 0.5, r0 + 2, Y0 - 1, Y0 + 1, b("steen"))
    y = Y0 + 2
    ox = 0.0
    for f in range(n):
        r = r0 - f * 1.0
        hv = 8 - (f // 2)
        x0 = cx + 0.5 + ox
        mat = ["baksteen", "kkoper1", "baksteen_mokka", "kkoper3", "baksteen", "kkoper2"][(f + seed) % 6]
        W.cilinder(x0, cz + 0.5, r, y, y + hv - 1, b(mat))
        for a in range(10):
            t = a * 2 * math.pi / 10 + f * 0.3
            for i in range(2, 5):
                zet(W, math.floor(x0 + math.cos(t) * (r - 0.3)), y + i, math.floor(cz + 0.5 + math.sin(t) * (r - 0.3)),
                    "raamlicht" if i < 4 else "messing")
        # overstekende rok (kegel) en balkonrand
        for i in range(3):
            W.cilinder(x0, cz + 0.5, r + 2.0 - i * 0.7, y + hv + i, y + hv + i, b("kkoper3" if f % 2 else "kkoper2"))
        W.cilinder(x0, cz + 0.5, r + 2.2, y + hv - 1, y + hv - 1, b("messing"), hollow=0.8)
        for a in range(6):
            t = a * math.pi / 3 + f
            zet(W, math.floor(x0 + math.cos(t) * (r + 1.8)), y + hv - 2, math.floor(cz + 0.5 + math.sin(t) * (r + 1.8)), "lantaarn_h")
        if f % 2 == 1:
            VB.stoom(W, math.floor(x0 + r - 1), y + hv + 2, cz, n=4, h=6, dik=0.7)
        y += hv + 2
        ox += 0.45
    VM.koepel(W, cx + 0.5 + ox, cz + 0.5, y, max(2.5, r0 - n * 1.0 + 0.5), "ui")


def luchthaven(W, cx, cz, h=64):
    """Luchtschiphaven: koperen vakwerktoren met lift, bovenaan een rond dek met drie dokarmen; twee schepen afgemeerd."""
    _vrijmaken(W, cx, cz, 9, h + 20)
    for y in range(Y0, Y0 + h):
        w = 5 - int(3 * (y - Y0) / h)
        for (dx, dz) in ((-w, -w), (w, -w), (-w, w), (w, w)):
            zet(W, cx + dx, y, cz + dz, "kkoper2" if (y - Y0) % 6 else "messing")
        if (y - Y0) % 6 == 3:
            for i in range(-w, w + 1):
                for (px, pz) in ((i, -w), (i, w), (-w, i), (w, i)):
                    zet(W, cx + px, y, cz + pz, "minecraft:waxed_copper_bars")
    W.cilinder(cx + 0.5, cz + 0.5, 1.2, Y0, Y0 + h, b("glas"))
    W.cilinder(cx + 0.5, cz + 0.5, 0.6, Y0, Y0 + h, b("gloed"))
    yd = Y0 + h
    W.cilinder(cx + 0.5, cz + 0.5, 7.5, yd, yd, b("kkoper"))
    W.cilinder(cx + 0.5, cz + 0.5, 7.5, yd - 1, yd - 1, b("gloed"), hollow=1)
    W.cilinder(cx + 0.5, cz + 0.5, 7.6, yd + 1, yd + 1, "minecraft:waxed_copper_bars", hollow=0.8)
    W.cilinder(cx + 0.5, cz + 0.5, 3.0, yd + 1, yd + 5, b("hout"))
    VM.koepel(W, cx + 0.5, cz + 0.5, yd + 6, 3.2, "lantaarn")
    for k in range(3):
        a = k * 2 * math.pi / 3 + 0.4
        ex, ez = cx + math.cos(a) * 20, cz + math.sin(a) * 20
        W.buis([(cx + 0.5, yd, cz + 0.5), (ex, yd, ez)], [0.9, 0.9], b("kkoper1"))
        W.buis([(cx + 0.5, yd - 6, cz + 0.5), (ex, yd - 0.5, ez)], [0.5, 0.5], b("kkoper2"))
        zet(W, math.floor(ex), yd + 1, math.floor(ez), "lamp")
        if k < 2:
            sx, sz = cx + math.cos(a) * 30, cz + math.sin(a) * 30
            luchtschip(W, int(sx), yd + 1, int(sz), 11, "x" if abs(math.cos(a)) > abs(math.sin(a)) else "z",
                       kleur="roze_wol" if k == 0 else "minecraft:magenta_wool")
            kabel(W, (ex, yd + 1, ez), (sx, yd + 1, sz), doorzak=1.0)
    W.label(cx, yd + 22, cz, "Luchtschiphaven")


def bloementoren(W, cx, cz, h=48):
    """Toren met hangende tuinen: terrassen die om en om uitsteken, met bomen en neerhangende ranken."""
    _vrijmaken(W, cx, cz, 10, h + 30)
    W.cilinder(cx + 0.5, cz + 0.5, 5, Y0, Y0 + h, b("baksteen_mokka"))
    for k, y in enumerate(range(Y0 + 8, Y0 + h, 8)):
        a = k * 2.2
        tx, tz = cx + 0.5 + math.cos(a) * 3, cz + 0.5 + math.sin(a) * 3
        W.cilinder(tx, tz, 6.5, y, y, b("kkoper2"))
        W.cilinder(tx, tz, 6.5, y + 1, y + 1, "minecraft:moss_block", hollow=1.5)
        W.cilinder(tx, tz, 6.6, y - 1, y - 1, b("gloed"), hollow=0.8)
        for j in range(3):
            bx, bz = tx + math.cos(a + j * 2) * 4.2, tz + math.sin(a + j * 2) * 4.2
            W.bol((bx, y + 3, bz), 2.0, "minecraft:flowering_azalea_leaves[persistent=true,distance=1,waterlogged=false]", ry=1.6, keep=True)
        for j in range(10):
            t = j * 2 * math.pi / 10
            vx, vz = math.floor(tx + math.cos(t) * 6.6), math.floor(tz + math.sin(t) * 6.6)
            for i in range(1, 2 + (j * 7 + k) % 5):
                zet(W, vx, y - i, vz, f"guhs:vw_gloeiranken[aan={VP.aan()}]" if VP.DECO else
                    "minecraft:cave_vines_plant[berries=%s]" % ("true" if i % 2 else "false"), keep=True)
    VM.koepel(W, cx + 0.5, cz + 0.5, Y0 + h + 1, 5.5, "ui")
    W.label(cx, Y0 + h + 22, cz, "Bloementoren (hangende tuinen)")


def bouw(W):
    for (x, z, soort) in STADSTORENS:
        if not W.raakt(x - 40, Y0, z - 40, x + 40, Y0 + 120, z + 40):
            continue
        if soort == "klokspits":
            klokspits(W, x, z)
        elif soort == "taart":
            taarttoren(W, x, z, n=6 if x > 0 else 5, seed=x)
        elif soort == "luchthaven":
            luchthaven(W, x, z)
        else:
            bloementoren(W, x, z)
    for (x, y, z, L, as_) in LUCHTSCHEPEN:
        luchtschip(W, x, y, z, L, as_)
