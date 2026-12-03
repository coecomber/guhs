"""Zone 10 raid: the models of De Grote Pers, drawn with the approved style kit of the concept sheets (renders-holleberg/_bron/wezens: hkit,
g_baas10, g_wezen10), so they look exactly like blad2/blad3 and kies_drukduim.

The sources live outside the repository, so the results are kept here in modellen/ (<name>.geo.json + <name>.png); the feature module
tools/features/vadsrijk_zone10_raid.py puts them into the assets and adds the animations. Only run this again to change a model:
    python tools/vadsrijk/zone10/raid/modellen.py [naam ...]

Approved (ZONE10_11 round 10): Maarschalk Drukduim C, the Reuzen-Mika (and his cheered-up form: sitting, socks of Knus over his thumbs, a cookie),
the Persknecht. New here, same kit: Knokkel Knarsbeen (long thin Mika, knees as iron hinges, an overall, oil stains) and Klerk Kwark (a tiny
Mika with a far too big pen, glasses on the tip of his nose, a post bag). Small fixes of round 10 for Drukduim (a clearer mouth, bigger tally
marks) are left for the user to judge in the client.
"""
import json
import os
import sys

import numpy as np
from PIL import Image

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HIER, "..", "..", "..", ".."))
BRON = os.path.join(ROOT, "..", "renders-holleberg", "_bron", "wezens")
UIT = os.path.join(HIER, "modellen")
sys.path.insert(0, os.path.abspath(BRON))
sys.path.insert(0, os.path.join(HIER, "..", ".."))
import geckodraai  # noqa: E402  (the kit turns X*Y*Z, GeckoLib Z*Y*X: once, in schrijf(); the files in modellen/ are in GeckoLib's order)
from hkit import *  # noqa: E402,F401,F403
from hkit import M  # noqa: E402
import g_baas10 as GB  # noqa: E402
import g_wezen10 as GW  # noqa: E402


def schrijf(m, naam):
    """geo.json (compact) + a 256-colour png (same look)."""
    os.makedirs(UIT, exist_ok=True)
    g = m.geo()
    g["minecraft:geometry"][0]["description"]["identifier"] = "geometry." + naam
    geckodraai.geo(g)
    with open(os.path.join(UIT, naam + ".geo.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(g, f, separators=(",", ":"))
    im = Image.fromarray(np.clip(m.textuur(), 0, 255).astype(np.uint8), "RGBA")
    im.quantize(256, method=Image.Quantize.FASTOCTREE).save(os.path.join(UIT, naam + ".png"), optimize=True)
    print(naam, im.size, len(m.bones), sum(len(b["cubes"]) for b in m.bones))


def drukduim():
    schrijf(GB.drukduim_c(False), "drukduim")


def drukduim_blij():
    schrijf(GB.drukduim_c(True), "drukduim_blij")


def persknecht():
    schrijf(GW.persknecht(False), "persknecht")


OVERAL, OVERAL_D = (112, 116, 128), (80, 84, 96)
OLIE = (52, 46, 40)


def knarsbeen():
    """Knokkel Knarsbeen: a long thin grey Mika in an overall, knees as iron hinges, a spanner in his belt, oil stains."""
    m = N("knarsbeen")
    g = gezicht(GRAUW, s=1.0, y=.44, a=3.6, soort="mika", mond="mika", blos=False)
    mika(m, GRAUW, gz=g, buik=.72, armL=(8, 10, 0), armR=(30, 12, 0), mouw=OVERAL, beenk=OVERAL, voetk=(60, 56, 64))
    tuniek(m, OVERAL, combi(metaal(OVERAL, rand=False), knoop(2, IJZER, 1.2)))
    for q, n in ((1, "l"), (-1, "r")):
        x = q * 3.9 * .72
        m.b(f"leg_{n}", (x, 4.2, -3.6), (3.4, 3.4, 1.2), IJZER, verf=metaal(IJZER, True))          # the hinge
        m.b(f"leg_{n}", (x, 4.2, -4.4), (1.2, 1.2, .8), (200, 204, 214))
        m.b(f"leg_{n}", (x + q * 3.0, 4.2, 0), (1, 3, 3), IJZER_D, verf=metaal(IJZER_D))
    m.b("body", (-4.2, 6.4, -6.4), (5, 1.2, 1.2), IJZER, verf=metaal(IJZER))                        # a spanner in his belt
    m.b("body", (0, 5.6, 0), (12.4, 1.4, 10.6), (60, 50, 44))
    for (x, y) in ((2.5, 12), (-3, 9), (1, 7.5)):
        m.b("body", (x, y, -6.9), (1.6, 1.2, .3), OLIE, fur=1)
    # a little work cap
    m.b("hoofd", (0, 31.2, -.4), (11, 2.2, 10), OVERAL_D, verf=metaal(OVERAL_D, rand=False))
    m.b("hoofd", (0, 30.4, -6.2), (9, .8, 3.4), OVERAL_D)
    return schrijf(m, "knarsbeen")


def kwark():
    """Klerk Kwark: a tiny Mika, a far too big pen, glasses on the tip of his nose, a post bag over his shoulder."""
    m = N("kwark")
    g = gezicht(MV, s=1.0, y=.44, a=3.6, soort="mika", mond="mika", blos=True)
    mika(m, MV, gz=g, buik=.9, armL=(10, 8, 0), armR=(52, 10, 0), mouw=(220, 214, 200), beenk=None)
    tuniek(m, (220, 214, 200), combi(PL, knoop(3, (90, 90, 110), 1.0)))
    bril(m, y=23.2, z=-8.4, a=3.6, r=2.2, k=(60, 60, 70), dik=.6, arm=7.6)
    h, c = hand(m, "r")
    m.st(h, (c[0], c[1] - 1, c[2] - 1), (c[0], c[1] + 14, c[2] - 3), 1.2, (240, 236, 226))    # the pen
    m.b(h, (c[0], c[1] + 14.6, c[2] - 3.1), (2.6, 4, .6), (250, 250, 250), fur=2)
    m.b(h, (c[0], c[1] - 2.2, c[2] - .8), (.8, 1.6, .8), (40, 40, 60))
    m.st("body", (6.6, 15.4, -6), (-6.4, 6.2, 6), 1.2, (150, 104, 70), d=.6)                    # the bag's strap
    m.blob("body", (-7.4, 7.4, 1), (3, 6, 7), (150, 104, 70), r=.8, verf=planken(10, .9))
    m.b("body", (-9.0, 8.4, 1), (.4, 2.2, 2.6), (240, 236, 226))                                  # letters sticking out
    return schrijf(m, "kwark")


ALLE = {"drukduim": drukduim, "drukduim_blij": drukduim_blij, "persknecht": persknecht, "knarsbeen": knarsbeen, "kwark": kwark}

if __name__ == "__main__":
    for n in (sys.argv[1:] or ALLE):
        ALLE[n]()
