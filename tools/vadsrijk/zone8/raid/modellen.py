"""Z8-RAID: the models of De Rijdende Burcht, drawn with the approved style kit of the concept sheets
(renders-ridders/wezens/_bron: stijl.py, g_brie.py, g_baas.py, g_rij.py, g_rest.py), so they look exactly like blad3/blad4/blad1.

The sources live outside the repository, so the results are kept here in modellen/ (<name>.geo.json + <name>.png); the feature module
tools/features/vadsrijk_z8raid.py puts them into the assets and adds the animations. Only run this again to change a model:
    python tools/vadsrijk/zone8/raid/modellen.py [naam ...]

Approved: Brie A (masked and unmasked; here with an own bone for the tail), Sergeant Streng B, Ridderpaard A, the Piekenier, the three
leaders and the swan. New (drawn here, same kit): De Grote Stempel, the knights of the row, the wheel, the cannon, the lever, the
runner, and the scenery that runs past.
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HIER, "..", "..", "..", ".."))
BRON = os.path.join(ROOT, "..", "renders-ridders", "wezens", "_bron")
UIT = os.path.join(HIER, "modellen")
sys.path.insert(0, os.path.abspath(BRON))
import stijl as S  # noqa: E402
sys.path.insert(0, os.path.join(HIER, "..", ".."))
import geckodraai  # noqa: E402  (the kit turns X*Y*Z, GeckoLib Z*Y*X: once, in schrijf(); the files in modellen/ are in GeckoLib's order)
from stijl import M, metaal, pluche, strepen, rand, planken, combi, gezicht, embleem, GOUD, STAAL, HOUT, HOUT_D, LEER, WIT, ROZE, ORDE, licht  # noqa: E402
import g_baas as GB  # noqa: E402
import g_brie as GR  # noqa: E402

DW, DZ = GB.DW, GB.DZ


def schrijf(m, naam=None, geo=True):
    """geo.json (compact) + a 256-colour png (a quarter of the size, same look)."""
    os.makedirs(UIT, exist_ok=True)
    n = naam or m.naam
    if geo:
        g = m.geo()
        g["minecraft:geometry"][0]["description"]["identifier"] = "geometry." + n
        geckodraai.geo(g)
        with open(os.path.join(UIT, n + ".geo.json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump(g, f, separators=(",", ":"))
    im = Image.fromarray(np.clip(m.textuur(), 0, 255).astype(np.uint8), "RGBA")
    im.quantize(256, method=Image.Quantize.FASTOCTREE).save(os.path.join(UIT, n + ".png"), optimize=True)
    print(n, im.size, len(m.bones), sum(len(b["cubes"]) for b in m.bones))


# ================================================================================================ Brie
def _brie(maak):
    """The approved model, its tail on a bone of its own (phase 2: the tail gives him away)."""
    echt = GR.dun_staartje

    def los(m, bone, c, k=1.0):
        m.bone("staart", c, bone)
        echt(m, "staart", c, k)
    GR.dun_staartje = los
    try:
        return maak()
    finally:
        GR.dun_staartje = echt


def brie_masker():
    schrijf(_brie(GR.brie_masker_a), "brie_masker")


def brie():
    schrijf(_brie(GR.brie_bloot_a), "brie")


def streng():
    schrijf(GB.streng_b(), "streng")


def paard():
    import g_rij
    r = g_rij.ridderpaard_a() if hasattr(g_rij, "ridderpaard_a") else g_rij.paard_a()
    schrijf(r[0] if isinstance(r, tuple) else r, "paard")


def knecht():
    schrijf(GR.knecht_piek(), "knecht")


def loper():
    """A Mika on a treadmill: no helmet any more (it fell off on Tuesday), tongue out."""
    m = M("loper")
    GR.mika_klein(m)
    m.b("hoofd", (0, 22.4, 0), (4, 3, 4), ROZE)
    m.kop("hoofd", (0, 28.6, -1), ROZE, gezicht(ROZE, s=.86, y=.46, a=3.3, mond="open", blos=True, soort="mika"), k=.9)
    for q in (-1, 1):
        m.oor("hoofd", q, q * 6.4, 33.6, 0, .78, ROZE, (214, 130, 140), 8)
    m.b("hoofd", (0, 34.2, 0), (12, 1.6, 9), (214, 60, 70))          # a sweatband
    m.b("hoofd", (6.8, 31, -5), (1.2, 2, .8), (140, 206, 250), fur=1)
    schrijf(m)


# ================================================================================================ De Grote Stempel
def stempel():
    m = M("stempel")
    ms, cu = (226, 178, 80), (206, 128, 84)
    m.bone("root", (0, 0, 0))
    for q in (-1, 1):                                                # castors
        for z in (-9, 9):
            m.bone(f"rol_{'l' if q > 0 else 'r'}{'v' if z < 0 else 'a'}", (q * 14, 3, z), "root")
            m.blob(f"rol_{'l' if q > 0 else 'r'}{'v' if z < 0 else 'a'}", (q * 14, 3, z), (4, 6, 6), DZ, r=1.4, verf=metaal(DZ))
    m.bone("body", (0, 5, 0), "root")
    m.b("body", (0, 8, 0), (38, 6, 28), DW, verf=combi(strepen(DZ, 20, 10), rand(GOUD, 2)))
    m.b("body", (0, 12.5, 0), (34, 3, 24), cu, verf=metaal(cu, True))
    m.b("body", (0, 14.6, 0), (22, 1.6, 18), ms, verf=metaal(ms))     # the die
    m.medaille("body", (0, 15.6, 0), 2.0)
    for q in (-1, 1):
        m.b("body", (q * 15, 36, 1), (5, 46, 8), cu, verf=metaal(cu, True))
        for y in (20, 34, 48):
            m.b("body", (q * 15, y, 1), (6, 2.4, 9), ms, verf=metaal(ms))
        m.st("body", (q * 12, 16, 10), (q * 12, 58, 10), 1.6, HOUT_D, verf=planken(30))
    m.b("body", (0, 61, 1), (40, 8, 14), DW, verf=combi(strepen(DZ, 24, 12), rand(GOUD, 2)))
    m.b("body", (0, 66, 1), (28, 3, 10), DZ, verf=metaal(DZ))
    for q in (-1, 1):                                                # badger ears on the beam
        m.oor("body", q, q * 13, 69.4, 1, 1.0, DZ, (200, 196, 200), 8)
    GR.medailles(m, "body", -14, 14, 60.6, -6.6, 1.0, 1, 7)
    # a reel of ribbon on the side
    m.bone("rol", (21, 46, 1), "body")
    for a in (0, 45, 90, 135):
        m.b("rol", (21.5, 46, 1), (3, 14, 5.8), (214, 60, 70), rotation=(a, 0, 0), pivot=(21.5, 46, 1), fur=2)
    m.b("rol", (22.4, 46, 1), (3.4, 4, 4), ms, verf=metaal(ms))
    # the crank on the other side
    m.bone("slinger", (-20, 30, 1), "body")
    m.b("slinger", (-20.6, 30, 1), (3, 4, 4), ms, verf=metaal(ms))
    m.b("slinger", (-21.4, 35, 1), (2, 12, 2.4), STAAL, verf=metaal(STAAL))
    m.b("slinger", (-24, 41, 1), (6, 2.6, 2.6), (196, 52, 62))
    # the stamp head: the face
    m.bone("kop", (0, 44, 0), "body")
    m.b("kop", (0, 54, 1), (6, 12, 6), STAAL, verf=metaal(STAAL, True))
    for y in (50, 53, 56):
        m.b("kop", (0, y, 1), (9, 1.4, 9), licht(STAAL, .8), verf=metaal(STAAL))
    vac = (222, 222, 232)
    m.blob("kop", (0, 41, 0), (24, 16, 18), vac, r=2.2, voor=combi(metaal(vac), gezicht(vac, s=1.2, y=.42, a=5.2, mond="mika", blos=True, soort="mika")), verf=metaal(vac, True))
    for q in (-1, 1):
        m.b("kop", (q * 5.4, 46.6, -9.3), (7, 1.6, 1), (60, 52, 58), rotation=(0, 0, q * 14), pivot=(q * 5.4, 46.6, -9.3))
    m.b("kop", (0, 32.2, 0), (20, 3, 16), ms, verf=metaal(ms))
    m.b("kop", (0, 30.4, 0), (12, 1.6, 12), (196, 52, 62))
    schrijf(m)


# ================================================================================================ the row of knights
def _ridder(naam, orde, mika=False):
    m = M("ridder")
    k1, k2 = ORDE["das" if mika else orde]
    vacht = ROZE if mika else {"hert": (206, 160, 112), "zwaan": (244, 240, 248), "beer": (172, 118, 84)}[orde]
    m.bone("root", (0, 0, 0))
    m.bone("body", (0, 5, 0), "root")
    m.loaf("body", (0, 7.4, 4), STAAL, 1.15, verf=metaal(STAAL, True))
    m.b("body", (0, 8, -3.6), (13, 9, 1), k1, verf=combi(strepen(k2, 16, 8), rand(GOUD, 1)))
    for q, n in ((1, "l"), (-1, "r")):
        m.bone(f"leg_{n}", (q * 5, 3, -2), "root")
        m.blob(f"leg_{n}", (q * 5, 2, -2), (5, 4, 6), STAAL, r=.9, verf=metaal(STAAL))
        m.blob(f"leg_{n}", (q * 6, 2, 9), (5, 4, 6), STAAL, r=.9, verf=metaal(STAAL))
        m.bone(f"arm_{n}", (q * 8, 11, -2), "body")
        m.blob(f"arm_{n}", (q * 8.6, 9, -2), (4.4, 6, 5), k1, r=.8)
    m.bone("hoofd", (0, 12, -3), "body")
    m.kop("hoofd", (0, 18, -4), vacht, gezicht(vacht, s=1.0, y=.46, a=3.8, mond="mika" if mika else "guh", blos=True, soort="mika" if mika else "guh",
                                               boos=0.0), k=1.05)
    for q in (-1, 1):
        m.oor("hoofd", q, q * 7.6, 24.4, -3, .9, vacht, (236, 150, 170), 6)
    # the open helmet: a cap and cheek plates in the colours of the order
    for bx, by, bz, yy in ((17.6, 3, 14, 23.4), (14.6, 2.4, 12, 25.6), (10, 2, 9, 27.2)):
        m.b("hoofd", (0, yy, -3.4), (bx, by, bz), k1, verf=combi(metaal(k1), rand(GOUD, 1, "b")))
    for q in (-1, 1):
        m.b("hoofd", (q * 8.8, 18, -3.4), (1.6, 10, 8), k1, verf=metaal(k1))
    m.pluim("hoofd", (0, 27.6, -2), k2, 1.0)
    m.bone("schild", (0, 8, -9), "body", rotation=(-6, 0, 4))
    m.schild("schild", (-7, 7.4, -9), 10, 11, k1, k2, "das" if mika else {"hert": "hert", "zwaan": "zwaan", "beer": "beer"}[orde], dik=1.2)
    return m


def ridders():
    schrijf(_ridder("ridder", "hert"), "ridder")
    schrijf(_ridder("ridder", "hert"), "ridder_hert", geo=False)
    schrijf(_ridder("ridder", "zwaan"), "ridder_zwaan", geo=False)
    schrijf(_ridder("ridder", "beer"), "ridder_beer", geo=False)
    schrijf(_ridder("ridder", "hert", True), "ridder_mika", geo=False)


# ================================================================================================ the machine's parts
def _wiel(naam, geel):
    """A third of the real wheel (radius 48 units = 3 blocks): the renderer draws it three times as big."""
    m = M("wiel")
    verf = (250, 214, 60) if geel else (150, 104, 66)
    m.bone("root", (0, 0, 0))
    m.bone("wiel", (0, 48, 0), "root")
    p = (0, 48, 0)
    for i in range(16):
        a = i * 22.5
        m.b("wiel", (0, 48 + 43.5, 0), (19.0, 7, 15), verf, verf=planken(40, as_="x"), rotation=(0, 0, a), pivot=p, fur=6)
        m.b("wiel", (0, 48 + 47.2, 0), (19.4, 2, 16.4), (70, 70, 80), verf=metaal((70, 70, 80), True), rotation=(0, 0, a), pivot=p)
    for i in range(8):
        a = i * 45.0
        m.b("wiel", (0, 48 + 24, 0), (6, 34, 8), HOUT_D, verf=planken(20), rotation=(0, 0, a), pivot=p)
        m.b("wiel", (0, 48 + 38, -7.6), (3, 3, 1.4), GOUD, rotation=(0, 0, a), pivot=p, fur=2)
    m.blob("wiel", p, (22, 22, 20), (96, 96, 108), r=4, verf=metaal((96, 96, 108), True))
    m.blob("wiel", (0, 48, -10), (12, 12, 5), GOUD, r=2.4, verf=metaal(GOUD))
    if geel:                                                          # a rope that holds it, just about
        m.st("wiel", (-14, 48, -11), (14, 52, -11), 2.2, (226, 196, 130))
        m.st("wiel", (-10, 56, -11), (12, 42, -11), 2.2, (226, 196, 130))
    else:
        for i in range(4):
            m.b("wiel", (0, 48 + 8.4, -10.4), (2.4, 2.4, 1.4), STAAL, rotation=(0, 0, 45 + i * 90), pivot=p)
            m.b("wiel", (0, 48 + 8.4, -9.8), (1.2, 1.2, 1.4), STAAL, rotation=(0, 0, i * 90), pivot=p)
    return m


def wiel():
    schrijf(_wiel("wiel", False), "wiel")
    # the yellow one has other cubes: its own geo
    schrijf(_wiel("wiel", True), "wiel_geel")


def kanon():
    m = M("kanon")
    zw = (46, 44, 54)
    m.bone("root", (0, 0, 0))
    m.bone("body", (0, 8, 0), "root")
    for q in (-1, 1):
        m.bone(f"wiel_{'l' if q > 0 else 'r'}", (q * 11, 7, 2), "root")
        for a in (0, 45, 90, 135):
            m.b(f"wiel_{'l' if q > 0 else 'r'}", (q * 11, 7, 2), (2.6, 14, 5.8), HOUT_D, rotation=(a, 0, 0), pivot=(q * 11, 7, 2), verf=planken(20))
        m.b(f"wiel_{'l' if q > 0 else 'r'}", (q * 12.4, 7, 2), (1.6, 4, 4), GOUD, verf=metaal(GOUD))
    m.b("body", (0, 8, 4), (18, 4, 22), HOUT, verf=planken(24))
    m.bone("loop", (0, 15, 3), "body", rotation=(-8, 0, 0))
    for a in (0, 45):
        for (w, l, z) in ((13, 12, 8), (11.4, 22, -6), (13.4, 4, -18)):
            m.b("loop", (0, 15, z), (w, w * .99, l), zw, rotation=(0, 0, a), pivot=(0, 15, 0), verf=combi(metaal(zw), rand(GOUD, 1) if l == 4 else None))
    m.b("loop", (0, 15, -20.4), (9, 9, 1), (20, 18, 22))
    m.blob("loop", (0, 15, -21.5), (8, 8, 4), (250, 214, 90), r=1.6)  # the cheese
    m.b("loop", (2, 16.6, -23.6), (2, 2, .6), (214, 170, 60))
    m.b("loop", (0, 15, 15), (5, 5, 3), GOUD, verf=metaal(GOUD))
    m.st("loop", (0, 21, 10), (0, 27, 13), .9, (226, 196, 130))      # the fuse
    schrijf(m)


def _hendel(wandel):
    m = M("hendel")
    kl = (90, 190, 110) if wandel else (214, 60, 70)
    m.bone("root", (0, 0, 0))
    m.bone("body", (0, 0, 0), "root")
    m.b("body", (0, 9, 0), (14, 18, 9), DW, verf=combi(strepen(DZ, 14, 7), rand(GOUD, 2)))
    m.b("body", (0, 19, 0), (16, 2.4, 11), GOUD, verf=metaal(GOUD))

    def wijzer(arr, face=None):
        h, w = arr.shape[:2]
        S.ellips(arr, w / 2, h * .5, w * .42, h * .42, (250, 246, 232))
        a = math.radians(-50 if wandel else 50)
        for t in range(0, int(h * .38)):
            x, y = int(w / 2 + math.sin(a) * t), int(h * .5 - math.cos(a) * t)
            arr[max(0, y - 1):y + 2, max(0, x - 1):x + 2, :3] = (40, 34, 40)
    m.b("body", (0, 11, -4.8), (10, 10, .8), kl, verf={"north": wijzer})
    m.bone("stok", (0, 20, 0), "body", rotation=(0, 0, -32 if wandel else 32))
    m.b("stok", (0, 25, 0), (2, 11, 2), STAAL, verf=metaal(STAAL))
    m.blob("stok", (0, 31, 0), (5, 5, 5), kl, r=1)
    return m


def hendel():
    schrijf(_hendel(False), "hendel")
    schrijf(_hendel(True), "hendel_wandel")


def sprong():
    """The three little bridges to the deck: the swan, the cable post of the Hert, Hertog Bolle Bram."""
    import g_rij
    import g_rest
    r = g_rij.zwaan_a() if hasattr(g_rij, "zwaan_a") else g_rij.reuzenzwaan_a()
    schrijf(r[0] if isinstance(r, tuple) else r, "zwaan")
    for naam in ("bram", "hertog_bolle_bram", "leider_bram"):
        if hasattr(g_rest, naam):
            schrijf(getattr(g_rest, naam)(), "bram")
            break
    m = M("kabelpaal")
    m.bone("root", (0, 0, 0))
    m.bone("body", (0, 0, 0), "root")
    m.b("body", (0, 34, 0), (6, 68, 6), HOUT_D, verf=planken(30))
    m.b("body", (0, 66, 0), (22, 4, 5), HOUT, verf=planken(30, as_="x"))
    for q in (-1, 1):                                                # an antler
        m.st("body", (q * 4, 68, 0), (q * 12, 82, 0), 2.4, (214, 180, 130))
        m.st("body", (q * 9, 77, 0), (q * 16, 80, 0), 2.0, (214, 180, 130))
        m.st("body", (q * 12, 82, 0), (q * 9, 90, 0), 2.0, (214, 180, 130))
    m.st("body", (0, 64, -2), (0, 90, -60), 1.4, (70, 62, 58))        # the cable, up to the deck
    m.b("body", (0, 46, -6), (12, 2, 8), HOUT, verf=planken(24))
    for q in (-1, 1):
        m.st("body", (q * 5, 46, -6), (0, 62, -4), .9, (226, 196, 130))
    m.b("body", (0, 56, -3.4), (9, 10, .8), ORDE["hert"][0], verf=combi(embleem("hert", GOUD), rand(GOUD, 1)))
    schrijf(m)


# ================================================================================================ the scenery that runs past
def decor():
    groen = (104, 168, 78)
    m = M("decor_boom")
    m.bone("root", (0, 0, 0))
    m.b("root", (0, 16, 0), (9, 34, 9), HOUT_D, verf=planken(12))
    for (x, y, z, s) in ((0, 46, 0, 40), (-11, 38, 5, 26), (12, 40, -6, 26), (3, 60, 4, 26)):
        m.blob("root", (x, y, z), (s, s * .82, s), licht(groen, .85 + (x + 20) % 3 * .1), r=s * .16, verf=pluche(.9, 30), fur=9)
    schrijf(m)
    m = M("decor_struik")
    m.bone("root", (0, 0, 0))
    for (x, z, s) in ((0, 0, 22), (-12, 5, 16), (11, -5, 15)):
        m.blob("root", (x, s * .36, z), (s, s * .72, s), licht(groen, .95), r=3, verf=pluche(.9, 20), fur=8)
    for (x, y, z) in ((-5, 14, -9), (6, 12, -9), (12, 9, -10), (-14, 10, -2)):
        m.b("root", (x, y, z), (3, 3, 3), (250, 150, 180), fur=2)
    schrijf(m)
    m = M("decor_hooi")
    m.bone("root", (0, 0, 0))
    for (x, y, z) in ((-9, 8, 0), (9, 8, 1), (0, 24, 0)):
        m.b("root", (x, y, z), (17, 16, 16), (230, 196, 96), verf=combi(planken(6, as_="x"), None), fur=10)
        m.b("root", (x - 4, y, z), (2, 16.6, 16.6), (190, 90, 70))
        m.b("root", (x + 4, y, z), (2, 16.6, 16.6), (190, 90, 70))
    schrijf(m)
    m = M("decor_kraam")
    m.bone("root", (0, 0, 0))
    m.b("root", (0, 8, 0), (30, 14, 14), HOUT, verf=planken(16))
    for q in (-1, 1):
        for z in (-6, 6):
            m.b("root", (q * 14, 20, z), (2, 40, 2), HOUT_D)
    for i, z in enumerate((-9, -4.5, 0, 4.5, 9)):
        m.b("root", (0, 40 + (2 - abs(i - 2)) * 2, z), (36, 2, 5), (214, 60, 70) if i % 2 else WIT, rotation=((i - 2) * -14, 0, 0), pivot=(0, 40, z))
    for x in (-10, -3, 4, 11):
        m.blob("root", (x, 17, 0), (5, 4, 5), (250, 214, 90), r=1)
    schrijf(m)
    m = M("decor_tent")
    m.bone("root", (0, 0, 0))
    for i, (w, y) in enumerate(((44, 12), (40, 26), (30, 36), (20, 45), (10, 53))):
        h = 24 if i == 0 else 9
        m.b("root", (0, y, 0), (w, h, w), (240, 236, 226), verf=strepen((70, 120, 210), 28, 14) if i != 1 else strepen((214, 60, 70), 28, 14))
    m.b("root", (0, 62, 0), (1.6, 14, 1.6), GOUD)
    m.b("root", (5, 66, 0), (9, 6, .8), (214, 60, 70))
    m.b("root", (0, 10, -22.2), (12, 20, .8), (60, 48, 70))
    schrijf(m)
    m = M("decor_hek")
    m.bone("root", (0, 0, 0))
    for x in (-28, -10, 10, 28):
        m.b("root", (x, 8, 0), (3, 17, 3), HOUT_D, verf=planken(10))
    for y in (6, 13):
        m.b("root", (0, y, -1.6), (72, 3, 1.6), HOUT, verf=planken(14, as_="x"))
    schrijf(m)
    m = M("decor_spoor")
    m.bone("root", (0, 0, 0))
    for q in (-1, 1):
        m.b("root", (0, .2, q * 18), (90, .5, 11), (126, 92, 62), verf=planken(9, .85, as_="x"), fur=12)
    for (x, z, w) in ((-30, 0, 12), (6, 4, 16), (34, -3, 10)):
        m.b("root", (x, .2, z), (w, .5, 7), (110, 150, 70), fur=12)
    schrijf(m)
    m = M("decor_guh")
    vac = (222, 178, 214)
    m.bone("root", (0, 0, 0))
    m.bone("body", (0, 5, 0), "root")
    m.loaf("body", (0, 6.6, 6), vac, 1.1, verf=pluche(.94))
    m.bone("hoofd", (0, 10, -3), "body")
    m.kop("hoofd", (0, 13, -5), vac, gezicht(vac, s=1.0, y=.44, a=3.8, mond="open", blos=True), k=1.05)
    for q in (-1, 1):
        m.oor("hoofd", q, q * 7.4, 19.6, -4, .95, vac, (250, 170, 200), 6)
        for n, z in (("f", -4), ("b", 12)):
            m.bone(f"leg_{n}{'l' if q > 0 else 'r'}", (q * 5, 3, z), "root")
            m.blob(f"leg_{n}{'l' if q > 0 else 'r'}", (q * 5, 1.8, z), (4.4, 3.6, 5), vac, r=.8)
    schrijf(m)


ALLES = dict(brie_masker=brie_masker, brie=brie, streng=streng, paard=paard, knecht=knecht, loper=loper, stempel=stempel, ridders=ridders, wiel=wiel,
             kanon=kanon, hendel=hendel, sprong=sprong, decor=decor)

if __name__ == "__main__":
    for naam in sys.argv[1:] or ALLES:
        ALLES[naam]()
