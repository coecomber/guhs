"""
Het Piep Paradijs, slice WEZENS (guhs_vw_tools/BRIEF_PIEP.md, PIEP_IDS.md "wezens"; Java: feature/vadsrijk/piep/wezens).

Everything generated (no hand-made art). The four new creatures follow the box models the user approved
(renders-paradijs/_bron/wezens.py): Pluiseenhoorntje B (guh body, pink mane, cream/pink horn), Bellendraakje A (mint, sitting on a
cheese-nibble pile), Glimfeetje B (round, ears, a lamp on its head, wings), Plonsje A (long neck, two horns).
  * geckolib/{models,animations}/entity/vadsrijk/piep/: pluiseenhoorntje, bellendraakje, glimfeetje, plonsje, zeepbel,
    plonsje_kopje (the pet: a mini-Plonsje in a teacup) + pet animations (huisdier_*); guh + hertguhtje (slim copies of the big guh
    model without its 450 clothes bones: the residents are many).
  * textures/vadsrijk/piep/: the same names (+ _glowmask for the fairy), muisje_goud, blub_regenboog.
  * the mount vr_eco_pluiseenhoorn (bigger, saddle of flowers): geo, animations, 3 coats, 5 patterns, glowmask, saddle icon.
  * the particle pp_bloemetje (5 sprites), the album pictures textures/gui/vadsrijk/piep/album_<id>.png (rendered from the real
    models by pp_plaatje.py), and all texts (Dutch; en_us gets the same Dutch).

Standalone (from the project root): PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_pp_wezens.py
"""
import colorsys
import json
import math
import os
import sys

import numpy as np
from PIL import Image

try:
    from features import vadsrijk_wezens as vw
    from features import vadsrijk_z2_wezens as z2
    from features import vadsrijk_t_z4wezens as z4
    from features import vadsrijk_t_rijdier as TR
    from features import vadsrijk_rijdieren as RD
    from features import pp_plaatje as PP
    from features.vadsrijk_economie import Doek
except ImportError:                                   # (run as a script from the project root)
    sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
    from features import vadsrijk_wezens as vw
    from features import vadsrijk_z2_wezens as z2
    from features import vadsrijk_t_z4wezens as z4
    from features import vadsrijk_t_rijdier as TR
    from features import vadsrijk_rijdieren as RD
    from features import pp_plaatje as PP
    from features.vadsrijk_economie import Doek

Model, kf, anim, anim_bestand = vw.Model, vw.kf, vw.anim, vw.anim_bestand
samen, adem, een = z2.samen, z2.adem, z2.een
bob, draai, hup = z4.bob, z4.draai, z4.hup
S = 4
SUB = "vadsrijk/piep"

NACHT = (46, 38, 74)
BLOS = (255, 160, 190)


# =====================================================================================================================
# building helpers: concept coordinates (front = +x, z to the side) -> Bedrock (front = -z)
# =====================================================================================================================
def C(m, bone, rol, x0, y0, z0, x1, y1, z1, rond=None, **kw):
    """A cube in the concept's coordinates (x forward, z sideways)."""
    lo = (min(z0, z1), min(y0, y1), -max(x0, x1))
    sz = (abs(z1 - z0), abs(y1 - y0), abs(x1 - x0))
    return m.cube(bone, rol, lo, sz, rond=rond, **kw)


def ogen(m, bone, voor, y, uit, w=3, h=4):
    """Two glossy eyes: thin painted plates (roles oog_l / oog_r) on the front plane z = -voor, on their own bone `bone`."""
    for sx, rol in ((-1, "oog_l"), (1, "oog_r")):
        m.cube(bone, rol, (sx * uit - w / 2, y, -voor - 0.25), (w, h, 0.25), rond=0)


def plaat(m, bone, rol, x, y, voor, w, h):
    m.cube(bone, rol, (x - w / 2, y, -voor - 0.2), (w, h, 0.2), rond=0)


def _oog_kunst(w, h, spiegel):
    """One eye (RGBA): a rounded dark eye with a blue shimmer, a big and a small white sparkle (like the mod's little animals)."""
    n = 4
    W, H = w * n, h * n
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32) + 0.5
    r = min(W, H) * 0.34
    dx = np.maximum(np.abs(xx - W / 2) - (W / 2 - r), 0)
    dy = np.maximum(np.abs(yy - H / 2) - (H / 2 - r), 0)
    binnen = np.clip(r - np.hypot(dx, dy) + 0.5, 0, 1)
    b = np.zeros((H, W, 4), np.float32)
    t = np.clip((yy / H - 0.35) / 0.65, 0, 1)[..., None]
    b[..., :3] = np.array(NACHT) * (1 - t) + np.array((74, 92, 190)) * t
    rand = np.clip(r - np.hypot(dx, dy) - 1.6 * n / 4, 0, 1)[..., None]
    b[..., :3] = b[..., :3] * rand + np.array((34, 28, 56)) * (1 - rand)
    b[..., 3] = binnen * 255

    def vlek(cx, cy, rr, kl):
        d = np.clip(rr - np.hypot(xx - cx, yy - cy) + 0.5, 0, 1)[..., None]
        b[..., :3] = b[..., :3] * (1 - d) + np.array(kl) * d
    k = -1 if spiegel else 1
    vlek(W / 2 - k * W * 0.14, H * 0.30, W * 0.20, (255, 255, 255))
    vlek(W / 2 + k * W * 0.18, H * 0.62, W * 0.10, (214, 228, 255))
    vlek(W / 2 - k * W * 0.02, H * 0.80, W * 0.13, (150, 176, 255))
    b = b.reshape(h, n, w, n, 4).mean((1, 3))
    b[..., 3] = np.where(b[..., 3] > 110, 255, 0)     # (cutout: hard edge, at 16 px a block that looks crisp)
    return b.astype(np.uint8)


def _mond3(w, h):
    """A little :3 in pixels (w x h texture pixels), centred."""
    p = ("X..XX..X", "X..XX..X", ".XX..XX.")
    b = np.zeros((h, w, 4), np.uint8)
    x0, y0 = max(0, (w - 8) // 2), max(0, (h - 3) // 2)
    for y, rij in enumerate(p):
        for x, c in enumerate(rij):
            if c == "X" and y0 + y < h and x0 + x < w:
                b[y0 + y, x0 + x] = (150, 74, 112, 255)
    return b


def _mond_kunst(w, h, soort):
    n = 4
    W, H = w * n, h * n
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32) + 0.5
    b = np.zeros((H, W, 4), np.float32)
    b[..., :3] = (176, 84, 118)
    if soort == "o":
        d = np.hypot((xx - W / 2) / (W * 0.4), (yy - H / 2) / (H * 0.42))
        b[..., 3] = (d < 1) * 255
        b[d < 0.55] = (255, 150, 180, 255)
    else:   # a little :3
        return _mond3(w, h)
    b = b.reshape(h, n, w, n, 4).mean((1, 3))
    b[..., 3] = np.where(b[..., 3] > 90, 255, 0)
    return b.astype(np.uint8)


def schilder(m, pal, seed, doorzichtig=None):
    """vw.schilder + our own art: eyes, mouths (cutout plates) and see-through roles (doorzichtig: role -> alpha)."""
    img = np.asarray(vw.schilder(m, pal, "blij", seed, False)).copy()
    for reg in m.regios:
        rol = reg["rol"]
        x, y, w, h = (v * S for v in reg["r"])
        blok = img[y:y + h, x:x + w]
        if rol in ("oog_l", "oog_r", "mond", "mond_o"):
            blok[:] = 0
            if reg["f"] == "north":
                blok[:] = _oog_kunst(w, h, rol == "oog_r") if rol.startswith("oog") else _mond_kunst(w, h, "o" if rol == "mond_o" else "3")
            elif reg["f"] in ("up", "down", "east", "west") and rol.startswith("oog"):
                blok[:] = 0
        elif doorzichtig and rol in doorzichtig:
            blok[..., 3] = doorzichtig[rol]
    return Image.fromarray(img)


def _alpha(img):
    a = np.asarray(img).copy()
    a[a[..., :3].sum(axis=2) < 12, 3] = 0
    return Image.fromarray(a)


# =====================================================================================================================
# Pluiseenhoorntje (B: the guh-like one)
# =====================================================================================================================
def _eenhoorn_kop(m, ouder, dx=0.0, dy=0.0, k=1.0):
    """The head (bone hoofd) with face, ears, horn and fringe. dx forward, dy up, k scale round (1, 7, 0) of the concept."""
    X = lambda x: (x - 1) * k + 1 + dx
    Y = lambda y: (y - 7) * k + 7 + dy
    m.bone("hoofd", ouder, (0, Y(10), -X(2)))
    C(m, "hoofd", "lijfje", X(1), Y(7), -6.5 * k, X(13), Y(18), 6.5 * k)
    m.bone("ogen", "hoofd", (0, Y(12), -X(13)))
    ogen(m, "ogen", X(13), Y(10), 3.3 * k, 3, 4)
    for sx in (-1, 1):
        plaat(m, "hoofd", "blos", sx * 4.6 * k, Y(8.9), X(13), 2, 1)
    plaat(m, "hoofd", "mond", 0, Y(9.0), X(13), 2, 1)
    for kant, sx in (("l", -1), ("r", 1)):
        b = "oor_" + kant
        m.bone(b, "hoofd", (sx * 4.5 * k, Y(17.6), -X(5)))
        C(m, b, "lijfje", X(3), Y(17.4), sx * 4.5 * k - 2 * k, X(6.4), Y(22), sx * 4.5 * k + 2 * k)
        C(m, b, "oorroze", X(6.4), Y(18.2), sx * 4.5 * k - 1.2 * k, X(6.6), Y(21.2), sx * 4.5 * k + 1.2 * k, rond=0)
    m.bone("hoorn", "hoofd", (0, Y(18), -X(10)), (6, 0, 0))
    for i in range(6):
        w = (1.6 - i * 0.24) * k
        C(m, "hoorn", "hoorn" if i % 2 else "hoorn2", X(10) - w, Y(17.6 + i * 1.2), -w, X(10) + w, Y(18.9 + i * 1.2), w, rond=0)
    # the fringe: pink tufts between the ears, hanging over the forehead and down the back of the head
    m.bone("manen", "hoofd", (0, Y(18), -X(5)))
    for i, (x, y, r, rx) in enumerate([(8.6, 18.4, 1.5, 12), (6.8, 19.5, 2.2, 0), (4.4, 19.2, 2.4, -8), (1.8, 17.6, 2.4, -16), (0.4, 14.4, 2.2, 0)]):
        C(m, "manen", "manen" if i % 2 == 0 else "manen2", X(x) - r * k, Y(y) - r * 0.75 * k, -r * k, X(x) + r * k, Y(y) + r * 0.75 * k, r * k,
          rot=(rx, 0, 0), pivot=(0, Y(y), -X(x)))
    for sx in (-1, 1):   # two side locks
        C(m, "manen", "manen2", X(2.2), Y(11.2), sx * 6.9 * k - 0.7 * k, X(5.4), Y(17.4), sx * 6.9 * k + 0.7 * k)


def m_pluiseenhoorntje():
    m = Model("pp_pluiseenhoorntje", px=S, breedte=128, bounds=(2, 2, 0.7))
    m.bone("root")
    for nm, x, z in (("leg_bl", -5, -4), ("leg_br", -5, 1.5), ("leg_fl", 2, -4), ("leg_fr", 2, 1.5)):
        m.bone(nm, "root", (z + 1.25, 4, -(x + 1.5)))
        C(m, nm, "lijfje", x, 0.8, z, x + 3, 4.6, z + 2.5, rond=0)
        C(m, nm, "hoef", x - 0.2, 0, z - 0.2, x + 3.2, 1.1, z + 2.7, rond=0)
    m.bone("body", "root", (0, 4, 0))
    C(m, "body", "lijfje", -6, 3, -4.5, 5, 11, 4.5)
    C(m, "body", "manen", -2.5, 10.6, -1.2, 1.5, 11.8, 1.2)              # a little mane strip over the shoulders
    _eenhoorn_kop(m, "body")
    m.bone("tail", "body", (0, 9, 6))
    for i, (x, y, r) in enumerate([(-7, 9, 2.2), (-9, 7, 2.4), (-9.5, 4.5, 1.8)]):
        C(m, "tail", "manen" if i % 2 == 0 else "manen2", x - r, y - r, -r, x + r, y + r, r)
    for sx in (-1, 1):   # a tiny flower at the ear
        C(m, "hoofd", "bloem", 7.4, 18.2, 5.2 * sx - 0.9, 9.2, 18.8, 5.2 * sx + 0.9, rond=0) if sx > 0 else None
    C(m, "hoofd", "hartje", 7.9, 18.8, 4.8, 8.7, 19.2, 5.6, rond=0)
    return m


PAL_EENHOORN = {
    "lijfje": ((255, 248, 252), None, None), "hoef": ((246, 206, 170), "glans", None), "oorroze": ((255, 190, 214), None, None),
    "manen": ((255, 168, 204), "strepen", (255, 190, 218)), "manen2": ((236, 150, 220), "strepen", (246, 176, 232)),
    "hoorn": ((255, 240, 214), "glans", None), "hoorn2": ((255, 200, 226), "glans", None), "blos": (BLOS, None, None),
    "bloem": ((255, 224, 120), None, None), "hartje": ((255, 140, 180), None, None),
}


def anims_eenhoorn():
    a = RD.anims_viervoeter(False)
    knip = {"ogen": {"scale": kf([(0, (1, 1, 1)), (1.9, (1, 1, 1)), (2.0, (1, 0.1, 1)), (2.1, (1, 1, 1)), (2.4, (1, 1, 1))])}}
    a["idle"]["bones"].update(knip)
    a["hop"]["bones"]["manen"] = {"rotation": kf([(0, (4, 0, 0)), (0.35, (-6, 0, 0)), (0.7, (4, 0, 0))])}
    a["ren"]["bones"]["manen"] = {"rotation": kf([(0, (-14, 0, 0)), (0.2, (-8, 0, 0)), (0.4, (-14, 0, 0))])}
    a["loop"] = a["hop"]
    a["eet"] = anim(2.0, {"hoofd": {"rotation": kf([(0, (28, 0, 0)), (0.5, (34, 6, 0)), (1.0, (28, 0, 0)), (1.5, (34, -6, 0)), (2.0, (28, 0, 0))]),
                                    "position": kf([(0, (0, -2.5, -1)), (2.0, (0, -2.5, -1))])},
                          "tail": {"rotation": kf([(0, (0, -12, 0)), (1, (0, 12, 0)), (2, (0, -12, 0))])}})
    a["blij"] = een(1.2, samen({"root": {"position": kf([(0, (0, 0, 0)), (0.2, (0, 4, 0)), (0.4, (0, 0, 0)), (0.6, (0, 4, 0)), (0.8, (0, 0, 0)), (1.2, (0, 0, 0))])},
                                "ogen": {"scale": kf([(0, (1, 1, 1)), (0.1, (1, 0.15, 1)), (1.0, (1, 0.15, 1)), (1.2, (1, 1, 1))])},
                                "tail": {"rotation": kf([(0, (0, -25, 0)), (0.3, (0, 25, 0)), (0.6, (0, -25, 0)), (0.9, (0, 25, 0)), (1.2, (0, 0, 0))])},
                                "oor_l": {"rotation": kf([(0, (0, 0, 0)), (0.3, (0, 0, 20)), (0.8, (0, 0, 20)), (1.2, (0, 0, 0))])},
                                "oor_r": {"rotation": kf([(0, (0, 0, 0)), (0.3, (0, 0, -20)), (0.8, (0, 0, -20)), (1.2, (0, 0, 0))])}}))
    a["slaap"] = anim(3.0, samen({"body": {"position": kf([(0, (0, -3, 0)), (3, (0, -3, 0))]),
                                           "scale": kf([(0, (1, 1, 1)), (1.5, (1.02, 1.03, 1.02)), (3, (1, 1, 1))])},
                                  "hoofd": {"rotation": kf([(0, (12, 14, 0)), (1.5, (14, 14, 0)), (3, (12, 14, 0))])},
                                  "ogen": {"scale": kf([(0, (1, 0.12, 1))])}},
                                 {b: {"scale": kf([(0, (1, 0.3, 1))])} for b in ("leg_fl", "leg_fr", "leg_bl", "leg_br")}))
    return a


# =====================================================================================================================
# Bellendraakje (A: mint, sitting on its cheese-nibble pile, blows soap bubbles)
# =====================================================================================================================
Y0 = 4


def m_bellendraakje():
    m = Model("pp_bellendraakje", px=S, breedte=128, bounds=(2.2, 2.2, 0.8))
    m.bone("root")
    m.bone("bergje", "root", (0, 0, 0))
    for i, (x, z, y) in enumerate([(-6, -6, 0), (-2, -7, 0), (2, -6, 0), (-7, -2, 0), (5, -2, 0), (-6, 3, 0), (-1, 5, 0),
                                   (4, 4, 0), (-3, -3, 2), (1, -3, 2), (-2, 1, 2), (2, 1, 2), (-4, -1, 2), (6, 1, 0), (1, 7, 0)]):
        C(m, "bergje", "kaas" if i % 3 else "kaas2", x - 1.7, y, z - 1.7, x + 1.7, y + 2.3, z + 1.7,
          rot=(0, i * 37 % 60 - 30, 0), pivot=(z, y, -x))
    m.bone("lijf", "root", (0, Y0, 0))
    C(m, "lijf", "huid", -5, Y0, -4.8, 4, Y0 + 10, 4.8)
    C(m, "lijf", "huid", -4, Y0 + 9, -3.8, 3, Y0 + 12, 3.8)
    C(m, "lijf", "buik", 3.2, Y0 + 0.8, -3.2, 4.6, Y0 + 9, 3.2)
    for kant, s in (("l", -1), ("r", 1)):
        C(m, "lijf", "huid", -1, Y0 - 0.2, s * 4 - 1.7, 4.6, Y0 + 3, s * 4 + 1.7)                          # feet
        for d in (-1.0, 0, 1.0):
            C(m, "lijf", "nagel", 4.4, Y0 - 0.1, s * 4 + d - 0.35, 5.2, Y0 + 0.9, s * 4 + d + 0.35, rond=0)
        b = "arm_" + kant
        m.bone(b, "lijf", (s * 4.5, Y0 + 7, -1.5))
        C(m, b, "huid", 0.8, Y0 + 4.8, s * 4.7 - 1.1, 5.2, Y0 + 7.2, s * 4.7 + 1.1)
        v = "vleugel_" + kant
        m.bone(v, "lijf", (s * 4.6, Y0 + 9, 1))
        C(m, v, "vleugel", -4, Y0 + 8, s * 5, -1, Y0 + 15, s * 5 + s * 0.6, rond=0)
        C(m, v, "vleugel", -6, Y0 + 11, s * 5.1, -2.6, Y0 + 18, s * 5.1 + s * 0.6, rond=0)
        C(m, v, "huid", -6.6, Y0 + 17.4, s * 4.9, -1.2, Y0 + 18.6, s * 4.9 + s * 1.0, rond=0)
        C(m, v, "huid", -1.6, Y0 + 8, s * 4.9, -0.6, Y0 + 18, s * 4.9 + s * 1.0, rond=0)
    m.bone("hoofd", "lijf", (0, Y0 + 12, -2))
    C(m, "hoofd", "huid", -2, Y0 + 11, -5.2, 8, Y0 + 20, 5.2, rond=1)
    C(m, "hoofd", "snuit", 7.6, Y0 + 11.8, -3.2, 11, Y0 + 15.8, 3.2)
    for s in (-1, 1):
        C(m, "hoofd", "neusgat", 10.9, Y0 + 14.2, s * 1.4 - 0.4, 11.15, Y0 + 14.9, s * 1.4 + 0.4, rond=0)
        m.cube("hoofd", "blos", (s * 4.1 - 0.9, Y0 + 14.2, -8.25), (1.8, 1, 0.25), rond=0)
        C(m, "hoofd", "hoorn", 1, Y0 + 19.6, s * 2.6 - 0.9, 2.8, Y0 + 21.6, s * 2.6 + 0.9, rond=0)
        C(m, "hoofd", "hoorn2", 1.3, Y0 + 21.6, s * 2.6 - 0.6, 2.5, Y0 + 23.2, s * 2.6 + 0.6, rond=0)
        C(m, "hoofd", "oor", 2.0, Y0 + 14.5, s * 5.2, 4.6, Y0 + 18.5, s * 5.2 + s * 1.0, rot=(0, s * -20, 0), pivot=(s * 5.2, Y0 + 16, -3))
    m.bone("ogen", "hoofd", (0, Y0 + 17, -8))
    ogen(m, "ogen", 8, Y0 + 15.5, 2.7, 3, 4)
    m.bone("mond", "hoofd", (0, Y0 + 13.1, -11))
    C(m, "mond", "tuit", 10.8, Y0 + 12.4, -0.9, 11.7, Y0 + 13.8, 0.9, rond=0)
    for i in range(5):   # the back spikes
        C(m, "lijf", "stekel", -6.2 + i * 0.4, Y0 + 2.5 + i * 2.2, -0.9, -4.4 + i * 0.4, Y0 + 4.4 + i * 2.2, 0.9, rot=(45, 0, 0),
          pivot=(0, Y0 + 3.4 + i * 2.2, 5.2 - i * 0.4), rond=0)
    C(m, "hoofd", "stekel", -2.8, Y0 + 15, -0.9, -1.4, Y0 + 17, 0.9, rond=0)
    C(m, "hoofd", "stekel", -1.6, Y0 + 19.4, -0.8, 0.0, Y0 + 21, 0.8, rond=0)
    # the tail curls round the pile to the side
    m.bone("staart", "lijf", (0, Y0 + 2, 5))
    for i, (x, z, y) in enumerate([(-6.4, 0.6, Y0 + 1), (-8.4, 3, Y0 + 0.6), (-8, 6, Y0 + 0.2), (-5.4, 8.2, Y0), (-2.4, 9.2, Y0 + 0.3)]):
        r = 2.3 - i * 0.28
        C(m, "staart", "huid", x - r, y - 0.6, z - r, x + r, y + r * 1.5, z + r)
    C(m, "staart", "stekel", -3.2, Y0 + 1.9, 9.0, -1.0, Y0 + 4.0, 10.8, rot=(0, 45, 0), pivot=(9.9, Y0 + 3, 2.1), rond=0)
    return m


PAL_DRAAK = {
    "huid": ((170, 226, 206), "plekjes", (186, 236, 218)), "buik": ((255, 244, 214), "strepen", (246, 230, 190)), "snuit": ((188, 236, 220), None, None),
    "vleugel": ((250, 190, 220), "strepen", (255, 208, 232)), "stekel": ((196, 170, 240), "glans", None), "hoorn": ((255, 240, 200), None, None),
    "hoorn2": ((255, 222, 160), "glans", None), "nagel": ((255, 255, 250), None, None), "neusgat": ((96, 140, 126), None, None),
    "blos": (BLOS, None, None), "tuit": ((255, 150, 180), None, None), "oor": ((150, 210, 190), None, None),
    "kaas": ((252, 214, 96), "stippen", (240, 186, 60)), "kaas2": ((244, 190, 70), "stippen", (226, 166, 46)),
}


def anims_draak():
    weg = {"bergje": {"scale": kf([(0, (0, 0, 0))])}}

    def laag(b, pts=None):
        """The body 4 px down (no pile) with an extra offset track."""
        pts = pts or [(0, (0, 0, 0))]
        return {"lijf": {"position": kf([(t, (x, y - Y0 + 0.2, z)) for t, (x, y, z) in pts])}}

    knip = {"ogen": {"scale": kf([(0, (1, 1, 1)), (1.7, (1, 1, 1)), (1.8, (1, 0.1, 1)), (1.9, (1, 1, 1)), (2.4, (1, 1, 1))])}}
    rust = samen({"hoofd": {"rotation": kf([(0, (0, 0, 0)), (0.8, (-3, 9, 0)), (1.6, (0, -8, 2)), (2.4, (0, 0, 0))])},
                  "vleugel_l": {"rotation": kf([(0, (0, 0, 0)), (1.2, (0, 12, 0)), (2.4, (0, 0, 0))])},
                  "vleugel_r": {"rotation": kf([(0, (0, 0, 0)), (1.2, (0, -12, 0)), (2.4, (0, 0, 0))])},
                  "staart": {"rotation": kf([(0, (0, -4, 0)), (1.2, (0, 4, 0)), (2.4, (0, -4, 0))])}}, knip)
    blaas = {"hoofd": {"rotation": kf([(0, (0, 0, 0)), (0.6, (-16, 0, 0)), (0.9, (8, 0, 0)), (1.6, (6, 0, 0)), (2.0, (0, 0, 0))])},
             "mond": {"scale": kf([(0, (1, 1, 1)), (0.6, (0.7, 0.7, 0.7)), (0.9, (1.6, 1.6, 1.6)), (1.6, (1.6, 1.6, 1.6)), (2.0, (1, 1, 1))])},
             "arm_l": {"rotation": kf([(0, (0, 0, 0)), (0.8, (-40, 0, 0)), (1.6, (-40, 0, 0)), (2.0, (0, 0, 0))])},
             "arm_r": {"rotation": kf([(0, (0, 0, 0)), (0.8, (-40, 0, 0)), (1.6, (-40, 0, 0)), (2.0, (0, 0, 0))])}}
    blij = {"vleugel_l": {"rotation": kf([(0, (0, 0, 0)), (0.15, (0, 45, 0)), (0.3, (0, 0, 0)), (0.45, (0, 45, 0)), (0.6, (0, 0, 0)), (1.2, (0, 0, 0))])},
            "vleugel_r": {"rotation": kf([(0, (0, 0, 0)), (0.15, (0, -45, 0)), (0.3, (0, 0, 0)), (0.45, (0, -45, 0)), (0.6, (0, 0, 0)), (1.2, (0, 0, 0))])},
            "ogen": {"scale": kf([(0, (1, 1, 1)), (0.1, (1, 0.15, 1)), (1.0, (1, 0.15, 1)), (1.2, (1, 1, 1))])},
            "arm_l": {"rotation": kf([(0, (0, 0, 0)), (0.3, (-60, 0, 0)), (0.9, (-60, 0, 0)), (1.2, (0, 0, 0))])},
            "arm_r": {"rotation": kf([(0, (0, 0, 0)), (0.3, (-60, 0, 0)), (0.9, (-60, 0, 0)), (1.2, (0, 0, 0))])}}
    hops = [(0, (0, 0, 0)), (0.2, (0, 3.5, 0)), (0.4, (0, 0, 0)), (0.6, (0, 3.5, 0)), (0.8, (0, 0, 0)), (1.2, (0, 0, 0))]
    hop_v = {"vleugel_l": {"rotation": kf([(0, (0, 0, 0)), (0.25, (0, 40, 0)), (0.5, (0, 0, 0))])},
             "vleugel_r": {"rotation": kf([(0, (0, 0, 0)), (0.25, (0, -40, 0)), (0.5, (0, 0, 0))])},
             "hoofd": {"rotation": kf([(0, (4, 0, 0)), (0.25, (-6, 0, 0)), (0.5, (4, 0, 0))])},
             "staart": {"rotation": kf([(0, (0, 0, 0)), (0.25, (-10, 0, 0)), (0.5, (0, 0, 0))])}}
    return {
        "idle": anim(2.4, samen(rust, weg, laag("lijf"))),
        "hop": anim(0.5, samen(hop_v, weg, laag("lijf", [(0, (0, 0, 0)), (0.25, (0, 4, 0)), (0.5, (0, 0, 0))]))),
        "ren": anim(0.4, samen({b: {k: kf([(t * 0.8, v) for t, v in ((float(a), w) for a, w in tr.items())]) for k, tr in d.items()} for b, d in hop_v.items()}, weg,
                               laag("lijf", [(0, (0, 0, 0)), (0.2, (0, 4, 0)), (0.4, (0, 0, 0))]))),
        "sprong": anim(0.4, samen({"vleugel_l": {"rotation": kf([(0, (0, 50, 0))])}, "vleugel_r": {"rotation": kf([(0, (0, -50, 0))])}}, weg, laag("lijf"))),
        "blaas": een(2.0, samen(blaas, weg, laag("lijf"))),
        "blij": een(1.2, samen(blij, weg, laag("lijf", hops))),
        "zit": anim(2.4, rust),
        "blaas_nest": een(2.0, blaas),
        "blij_nest": een(1.2, samen(blij, {"lijf": {"position": kf(hops)}})),
        "slaap": anim(3.2, {"lijf": {"rotation": kf([(0, (10, 0, 0)), (3.2, (10, 0, 0))]), "position": kf([(0, (0, -0.6, 0)), (3.2, (0, -0.6, 0))]),
                                     "scale": kf([(0, (1, 1, 1)), (1.6, (1.03, 1.02, 1.03)), (3.2, (1, 1, 1))])},
                            "hoofd": {"rotation": kf([(0, (24, 16, 6)), (1.6, (27, 16, 6)), (3.2, (24, 16, 6))])},
                            "ogen": {"scale": kf([(0, (1, 0.12, 1))])},
                            "arm_l": {"rotation": kf([(0, (20, 0, 0))])}, "arm_r": {"rotation": kf([(0, (20, 0, 0))])}}),
    }


# =====================================================================================================================
# Glimfeetje (B: a tiny round guh fairy with ears, a lamp on its head and glitter wings)
# =====================================================================================================================
def m_glimfeetje():
    m = Model("pp_glimfeetje", px=S, breedte=64, bounds=(1.4, 1.4, 0.5))
    y = 3.5
    m.bone("root")
    m.bone("lijf", "root", (0, y + 2, 0))
    C(m, "lijf", "lijfje", -2.5, y, -3, 3, y + 5.2, 3, rond=0.8)
    C(m, "lijf", "lijfje", -1.3, y - 2.4, -1.2, 1.3, y + 0.3, 1.2, rond=0.4)
    m.bone("ogen", "lijf", (0, y + 2.4, -3))
    ogen(m, "ogen", 3, y + 1.3, 1.5, 2, 3)
    for s in (-1, 1):
        plaat(m, "lijf", "blos", s * 2.1, y + 0.7, 3, 1, 0.7)
    plaat(m, "lijf", "mond", 0, y + 0.3, 3, 1.4, 0.8)
    for kant, s in (("l", -1), ("r", 1)):
        C(m, "lijf", "lijfje", -1, y + 5, s * 2 - 0.95, 1, y + 6.7, s * 2 + 0.95, rond=0.3)
        C(m, "lijf", "oorroze", 1.0, y + 5.4, s * 2 - 0.5, 1.12, y + 6.3, s * 2 + 0.5, rond=0)
        v = "vleugel_" + kant
        m.bone(v, "lijf", (s * 2.6, y + 2.4, 2))
        C(m, v, "vleugel", -2.2, y + 2, s * 3, -1.9, y + 8.5, s * 3 + s * 4.5, rond=0)
        C(m, v, "vleugel2", -2.0, y - 1.5, s * 3, -1.7, y + 2, s * 3 + s * 3, rond=0)
    m.bone("lamp", "lijf", (0, y + 6, 0))
    C(m, "lamp", "steel", 0.1, y + 5, -0.25, 0.6, y + 9, 0.25, rond=0)
    C(m, "lamp", "licht", -0.7, y + 9, -0.95, 1.2, y + 10.9, 0.95, rond=0)
    return m


PAL_FEE = {"lijfje": ((255, 242, 206), None, None), "oorroze": ((255, 190, 214), None, None), "vleugel": ((214, 232, 255), "strepen", (236, 246, 255)),
           "vleugel2": ((255, 210, 240), "strepen", (255, 232, 248)), "steel": ((206, 182, 140), None, None), "licht": ((255, 250, 200), "glans", None),
           "blos": (BLOS, None, None)}
GLOED_FEE = {"licht": (255, 236, 150), "lijfje": (150, 128, 76), "oorroze": (120, 60, 80), "vleugel": (84, 104, 140), "vleugel2": (130, 78, 112)}
DOORZICHTIG_FEE = {"vleugel": 176, "vleugel2": 176}


def anims_fee(hoog=0.0):
    def slag(t, a, b):
        return {"vleugel_l": {"rotation": kf([(0, (0, a, 0)), (t / 2, (0, b, 0)), (t, (0, a, 0))])},
                "vleugel_r": {"rotation": kf([(0, (0, -a, 0)), (t / 2, (0, -b, 0)), (t, (0, -a, 0))])}}

    def lang(d, n, t):
        """Repeat a track n times (so the fast wing beat fits a slow loop)."""
        uit = {}
        for b, ks in d.items():
            uit[b] = {}
            for k, tr in ks.items():
                pts = []
                for i in range(n):
                    pts += [(i * t + float(a), v) for a, v in tr.items()]
                uit[b][k] = {f"{a:g}": v for a, v in sorted(pts)}
        return uit

    z = lambda pts: {"root": {"position": kf([(t, (0, y + hoog, 0)) for t, y in pts])}}
    knip = {"ogen": {"scale": kf([(0, (1, 1, 1)), (1.4, (1, 1, 1)), (1.5, (1, 0.1, 1)), (1.6, (1, 1, 1)), (2.0, (1, 1, 1))])}}
    lamp = {"lamp": {"rotation": kf([(0, (-6, 0, 0)), (1, (6, 0, 0)), (2, (-6, 0, 0))])}}
    hover = samen(lang(slag(0.2, 20, -35), 10, 0.2), z([(0, 0), (0.5, 1.2), (1.0, 0), (1.5, -1.0), (2.0, 0)]), knip, lamp)
    snel = samen(lang(slag(0.1, 25, -40), 4, 0.1), z([(0, 0), (0.2, 0.6), (0.4, 0)]), {"lijf": {"rotation": kf([(0, (14, 0, 0)), (0.4, (14, 0, 0))])}})
    return {"idle": anim(2.0, hover), "vlieg": anim(0.4, snel), "hop": anim(0.4, snel), "ren": anim(0.4, snel),
            "sprong": anim(0.4, samen(lang(slag(0.1, 25, -40), 4, 0.1), z([(0, 1), (0.4, 1)]))),
            "blij": een(1.2, samen(lang(slag(0.1, 25, -40), 12, 0.1), z([(0, 0), (0.6, 5), (1.2, 0)]),
                                   {"lijf": {"rotation": kf([(0, (0, 0, 0)), (1.2, (0, 360, 0))])},
                                    "ogen": {"scale": kf([(0, (1, 1, 1)), (0.1, (1, 0.2, 1)), (1.0, (1, 0.2, 1)), (1.2, (1, 1, 1))])}})),
            "slaap": anim(3.0, samen({"vleugel_l": {"rotation": kf([(0, (0, -60, 0))])}, "vleugel_r": {"rotation": kf([(0, (0, 60, 0))])},
                                      "ogen": {"scale": kf([(0, (1, 0.15, 1))])}, "lijf": {"scale": kf([(0, (1, 1, 1)), (1.5, (1.03, 1.05, 1.03)), (3, (1, 1, 1))])}},
                                     z([(0, 0)])))}


# =====================================================================================================================
# Plonsje (A: a shy lake creature with a long neck and two little horns; y = 0 is the water surface)
# =====================================================================================================================
def _plonsje(m, ouder, k=1.0, dy=0.0, staart=True):
    """Body, neck and head on bone `ouder` (k = scale, dy = up)."""
    def B(bone, rol, x0, y0, z0, x1, y1, z1, rond=None, **kw):
        if "pivot" in kw:
            p = kw["pivot"]
            kw["pivot"] = (p[0] * k, p[1] * k + dy, p[2] * k)
        C(m, bone, rol, x0 * k, y0 * k + dy, z0 * k, x1 * k, y1 * k + dy, z1 * k, rond=rond, **kw)

    P = lambda x, y, z: (x * k, y * k + dy, z * k)
    m.bone("lijf", ouder, P(0, 0, 0))
    B("lijf", "huid", -8, -3, -5, 6, 4, 5)
    B("lijf", "huid", -6.5, 3.4, -3.6, 4, 5, 3.6)
    B("lijf", "buik", 4.6, -2.6, -3.4, 6.5, 2.6, 3.4)
    for (x, z) in ((-5, -2.4), (-2, 1.6), (-6, 1.2), (0.6, -2.8)):
        B("lijf", "vlek", x, 4.9, z, x + 2, 5.15, z + 1.6, rond=0)
    for kant, s in (("l", -1), ("r", 1)):
        b = "vin_" + kant
        m.bone(b, "lijf", P(s * 4.8, 0, -2.5))
        B(b, "vin", 0, -1, s * 4.8, 5, 0.4, s * 4.8 + s * 4)
        B(b, "vin", 0.6, -0.9, s * 8.6, 3.6, 0.3, s * 8.6 + s * 1.6)
    if staart:
        m.bone("bult", "lijf", P(0, 0, 10))
        for (x, h) in ((-12, 3), (-16, 2.2)):
            B("bult", "huid", x - 2.2, -2, -2.4, x + 2.2, h, 2.4)
        m.bone("staart", "bult", P(0, 0, 18))
        B("staart", "huid", -21.6, -1.6, -1.8, -17.6, 1.6, 1.8)
        B("staart", "roze", -24.4, -0.2, -2.6, -21.0, 0.6, 2.6, rond=0)
        B("staart", "roze", -24.0, 0.4, -1.0, -21.6, 2.4, 1.0, rond=0)
    pts = [(4.2, 4, 2.5), (6.2, 8.6, 2.35), (7.6, 13.2, 2.2), (8.2, 17.8, 2.1), (8.0, 21.4, 2.0)]
    ouder_b = "lijf"
    for i, (x, y, r) in enumerate(pts):
        b = f"hals{i}" if i in (0, 2) else None
        if b:
            m.bone(b, ouder_b, P(0, y - 2.5, -x))
            ouder_b = b
        B(ouder_b, "huid", x - r, y - 2.7, -r, x + r, y + 2.7, r)
        B(ouder_b, "buik", x + r - 0.2, y - 2.4, -r * 0.6, x + r + 0.25, y + 2.4, r * 0.6, rond=0)
    m.bone("hoofd", ouder_b, P(0, 22.4, -8.2))
    B("hoofd", "huid", 5.4, 21.4, -3.9, 12.6, 28, 3.9)
    B("hoofd", "snuit", 12.2, 21.8, -2.5, 15, 25, 2.5)
    for s in (-1, 1):
        B("hoofd", "hoorn", 8, 27.8, s * 2.2 - 0.6, 9.3, 30, s * 2.2 + 0.6, rond=0)
        B("hoofd", "roze", 7.6, 30, s * 2.2 - 1.0, 9.7, 31.4, s * 2.2 + 1.0, rond=0)
        m.cube("hoofd", "blos", (s * 3.0 * k - 0.7 * k, 23.2 * k + dy, -12.6 * k - 0.2), (1.4 * k, 0.9 * k, 0.2), rond=0)
        B("hoofd", "neusgat", 14.9, 24.0, s * 1.1 - 0.3, 15.1, 24.5, s * 1.1 + 0.3, rond=0)
        B("hoofd", "oortje", 6.4, 25, s * 3.9, 8.6, 27.2, s * 3.9 + s * 1.6)
    m.bone("ogen", "hoofd", P(0, 26, -12.6))
    w, h = (2, 3) if k >= 0.8 else (2, 2)
    for sx, rol in ((-1, "oog_l"), (1, "oog_r")):
        m.cube("ogen", rol, (sx * 2.1 * k - w * k / 2, 24.7 * k + dy, -12.6 * k - 0.22), (w * k, 2.6 * k, 0.22), rond=0)
    m.bone("mond", "hoofd", P(0, 22.6, -15))
    m.cube("mond", "mond", (-1.0 * k, 22.0 * k + dy, -15 * k - 0.15), (2.0 * k, 1.2 * k, 0.15), rond=0)


def m_plonsje():
    m = Model("pp_plonsje", px=S, breedte=128, bounds=(3.4, 3, 1))
    m.bone("root")
    m.bone("rond", "root", (0, 0, 0))
    _plonsje(m, "rond")
    return m


PAL_PLONS = {"huid": ((150, 196, 236), "plekjes", (166, 208, 244)), "buik": ((226, 240, 255), "strepen", (208, 226, 246)), "vlek": ((120, 170, 226), None, None),
             "vin": ((130, 180, 230), None, None), "roze": ((255, 190, 220), "glans", None), "hoorn": ((180, 214, 246), None, None),
             "snuit": ((168, 210, 244), None, None), "neusgat": ((90, 130, 180), None, None), "blos": (BLOS, None, None), "oortje": ((130, 180, 230), None, None)}


def anims_plonsje():
    wiebel = lambda t: {"hals0": {"rotation": kf([(0, (0, 0, -2)), (t / 2, (2, 0, 2)), (t, (0, 0, -2))])},
                        "hals2": {"rotation": kf([(0, (0, 0, 3)), (t / 2, (-2, 0, -3)), (t, (0, 0, 3))])},
                        "vin_l": {"rotation": kf([(0, (0, 0, -8)), (t / 2, (0, 14, 10)), (t, (0, 0, -8))])},
                        "vin_r": {"rotation": kf([(0, (0, 0, 8)), (t / 2, (0, -14, -10)), (t, (0, 0, 8))])},
                        "bult": {"position": kf([(0, (0, 0.6, 0)), (t / 2, (0, -0.8, 0)), (t, (0, 0.6, 0))])},
                        "staart": {"rotation": kf([(0, (0, -16, 0)), (t / 2, (0, 16, 0)), (t, (0, -16, 0))])}}
    knip = {"ogen": {"scale": kf([(0, (1, 1, 1)), (2.0, (1, 1, 1)), (2.1, (1, 0.1, 1)), (2.2, (1, 1, 1)), (3.0, (1, 1, 1))])}}
    diep = -42
    return {
        "idle": anim(3.0, samen(wiebel(3.0), knip, {"rond": {"position": kf([(0, (0, 0, 0)), (1.5, (0, -0.8, 0)), (3, (0, 0, 0))])},
                                                    "hoofd": {"rotation": kf([(0, (0, 0, 0)), (1, (0, 12, 0)), (2, (0, -10, 3)), (3, (0, 0, 0))])}})),
        "zwem": anim(1.6, samen(wiebel(1.6), {"rond": {"position": kf([(0, (0, -0.6, 0)), (0.8, (0, 0.5, 0)), (1.6, (0, -0.6, 0))])},
                                              "hoofd": {"rotation": kf([(0, (4, 0, 0)), (0.8, (-2, 0, 0)), (1.6, (4, 0, 0))])}})),
        "verlegen": anim(2.4, samen(wiebel(2.4), {"rond": {"position": kf([(0, (0, -11, 0)), (1.2, (0, -12, 0)), (2.4, (0, -11, 0))])},
                                                  "hoofd": {"rotation": kf([(0, (10, 24, 8)), (1.2, (12, 28, 8)), (2.4, (10, 24, 8))])}})),
        "op": een(1.4, {"rond": {"position": kf([(0, (0, diep, 0)), (0.9, (0, 2, 0)), (1.4, (0, 0, 0))])},
                        "hoofd": {"rotation": kf([(0, (30, 0, 0)), (0.9, (-6, 0, 0)), (1.4, (0, 0, 0))])}}),
        "duik": anim(1.0, {"rond": {"position": kf([(0, (0, 0, 0)), (0.25, (0, 2, 0)), (1.0, (0, diep, 0))])},
                           "hals0": {"rotation": kf([(0, (0, 0, 0)), (0.6, (30, 0, 0)), (1.0, (40, 0, 0))])}}, loop="hold"),
        "onder": anim(1.0, {"rond": {"position": kf([(0, (0, diep, 0))]), "scale": kf([(0, (0, 0, 0))])}}),
        "blij": een(1.4, samen({"hoofd": {"rotation": kf([(0, (0, 0, 0)), (0.25, (-14, 0, 12)), (0.6, (-14, 0, -12)), (0.95, (-14, 0, 12)), (1.4, (0, 0, 0))])},
                                "hals2": {"rotation": kf([(0, (0, 0, 0)), (0.5, (-6, 0, 0)), (1.4, (0, 0, 0))])},
                                "rond": {"position": kf([(0, (0, 0, 0)), (0.35, (0, 2.5, 0)), (0.7, (0, 0, 0)), (1.05, (0, 2.5, 0)), (1.4, (0, 0, 0))])},
                                "ogen": {"scale": kf([(0, (1, 1, 1)), (0.1, (1, 0.2, 1)), (1.2, (1, 0.2, 1)), (1.4, (1, 1, 1))])},
                                "vin_l": {"rotation": kf([(0, (0, 0, 0)), (0.35, (0, 0, 40)), (0.7, (0, 0, 0)), (1.05, (0, 0, 40)), (1.4, (0, 0, 0))])},
                                "vin_r": {"rotation": kf([(0, (0, 0, 0)), (0.35, (0, 0, -40)), (0.7, (0, 0, 0)), (1.05, (0, 0, -40)), (1.4, (0, 0, 0))])}})),
        "eet": een(1.6, {"hals0": {"rotation": kf([(0, (0, 0, 0)), (0.4, (28, 0, 0)), (1.1, (28, 0, 0)), (1.6, (0, 0, 0))])},
                         "hoofd": {"rotation": kf([(0, (0, 0, 0)), (0.4, (20, 0, 0)), (0.6, (10, 0, 0)), (0.8, (20, 0, 0)), (1.0, (10, 0, 0)), (1.6, (0, 0, 0))])},
                         "mond": {"scale": kf([(0, (1, 1, 1)), (0.5, (1.3, 1.8, 1)), (0.7, (1, 1, 1)), (0.9, (1.3, 1.8, 1)), (1.6, (1, 1, 1))])}}),
    }


# ---- the pet: a mini-Plonsje that travels in a teacup full of lake water -------------------------------------------------------
def m_plonsje_kopje():
    m = Model("pp_plonsje_kopje", px=S, breedte=96, bounds=(1.4, 1.6, 0.5))
    m.bone("root")
    m.bone("kopje", "root", (0, 0, 0))
    m.cube("kopje", "schotel", (-8, 0, -8), (16, 1, 16), rond=0.5)
    m.cube("kopje", "kop", (-5, 0.8, -5), (10, 2, 10), rond=0.8)
    m.cube("kopje", "kop", (-6.5, 2.4, -6.5), (13, 6, 13), rond=0)
    m.cube("kopje", "kopband", (-6.7, 6.6, -6.7), (13.4, 1.6, 13.4), rond=0)
    m.cube("kopje", "kop", (6.5, 3.2, -0.9), (2.6, 1.2, 1.8), rond=0)
    m.cube("kopje", "kop", (8.0, 3.2, -0.9), (1.2, 4.2, 1.8), rond=0)
    m.cube("kopje", "kop", (6.5, 6.4, -0.9), (2.6, 1.2, 1.8), rond=0)
    m.cube("kopje", "water", (-5.7, 7.6, -5.7), (11.4, 0.95, 11.4), rond=0)
    for sx in (-1, 1):
        m.cube("kopje", "bloempje", (sx * 3.0 - 0.9, 3.8, -6.75), (1.8, 1.8, 0.3), rond=0)
    m.bone("drijf", "root", (0, 8, 0))
    _plonsje(m, "drijf", k=0.62, dy=8.0, staart=False)
    return m


PAL_KOPJE = dict(PAL_PLONS, schotel=((255, 244, 248), "glans", None), kop=((255, 250, 252), "glans", None), kopband=((255, 190, 214), None, None),
                 water=((120, 190, 226), None, None), bloempje=((255, 150, 190), None, None))


def anims_kopje():
    nek = lambda t: {"hals0": {"rotation": kf([(0, (0, 0, -3)), (t / 2, (2, 0, 3)), (t, (0, 0, -3))])},
                     "hoofd": {"rotation": kf([(0, (0, 0, 2)), (t / 2, (0, 10, -2)), (t, (0, 0, 2))])},
                     "drijf": {"position": kf([(0, (0, 0, 0)), (t / 2, (0, 0.5, 0)), (t, (0, 0, 0))])},
                     "vin_l": {"rotation": kf([(0, (0, 0, 0)), (t / 2, (0, 0, 16)), (t, (0, 0, 0))])},
                     "vin_r": {"rotation": kf([(0, (0, 0, 0)), (t / 2, (0, 0, -16)), (t, (0, 0, 0))])}}
    return {"idle": anim(2.4, samen(nek(2.4), {"ogen": {"scale": kf([(0, (1, 1, 1)), (1.6, (1, 1, 1)), (1.7, (1, 0.1, 1)), (1.8, (1, 1, 1)), (2.4, (1, 1, 1))])}})),
            "hop": anim(0.5, samen(nek(0.5), {"root": {"position": kf([(0, (0, 0, 0)), (0.25, (0, 4, 0)), (0.5, (0, 0, 0))]),
                                                       "rotation": kf([(0, (0, 0, -4)), (0.25, (0, 0, 4)), (0.5, (0, 0, -4))])}})),
            "sprong": anim(0.5, samen(nek(0.5), {"root": {"rotation": kf([(0, (-10, 0, 0)), (0.5, (-10, 0, 0))])}}))}


def pet_van(anims, kop="hoofd", groei=1.18, **hernoem):
    """Pet animations (idle, hop, sprong) from a creature's own: a slightly bigger (baby) head."""
    uit = {}
    for naam, bron in (("idle", "idle"), ("hop", "hop"), ("sprong", "sprong")):
        a = json.loads(json.dumps(anims[bron]))
        if kop:
            b = a["bones"].setdefault(kop, {})
            b["scale"] = {"0": [groei, groei, groei]}
        uit[naam] = a
    return uit


# =====================================================================================================================
# the soap bubble: one flat plate (the renderer turns it to the camera)
# =====================================================================================================================
def geo_zeepbel():
    f = {"north": {"uv": [0, 0], "uv_size": [16, 16]}}   # (one face: the render type does not cull, two would mirror the shine)
    return {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry.pp_zeepbel", "texture_width": 16, "texture_height": 16, "visible_bounds_width": 1.5,
                        "visible_bounds_height": 1.5, "visible_bounds_offset": [0, 0.5, 0]},
        "bones": [{"name": "root", "pivot": [0, 5, 0], "cubes": [{"origin": [-5, 0, 0], "size": [10, 10, 0], "uv": f}]}]}]}


ANIM_ZEEPBEL = {"idle": anim(2.0, {"root": {"scale": kf([(0, (1, 1, 1)), (0.5, (1.06, 0.95, 1)), (1.0, (1, 1, 1)), (1.5, (0.95, 1.06, 1)), (2.0, (1, 1, 1))])}})}


def tex_zeepbel():
    n = 64
    yy, xx = np.mgrid[0:n, 0:n].astype(np.float32) + 0.5
    d = np.hypot(xx - n / 2, yy - n / 2) / (n / 2 - 1.5)
    hoek = np.arctan2(yy - n / 2, xx - n / 2)
    b = np.zeros((n, n, 4), np.float32)
    for c, f in enumerate((0.0, 2.1, 4.2)):
        b[..., c] = 226 + 29 * np.cos(hoek * 2 + f + d * 3)
    rand = np.exp(-((d - 0.93) / 0.07) ** 2)
    b[..., 3] = np.clip(34 + 175 * rand, 0, 255) * (d < 1)
    h1 = np.exp(-(((xx - n * 0.34) / 7) ** 2 + ((yy - n * 0.30) / 5) ** 2))
    h2 = np.exp(-(((xx - n * 0.66) / 3) ** 2 + ((yy - n * 0.70) / 3) ** 2))
    g = np.clip(h1 + h2 * 0.7, 0, 1)[..., None]
    b[..., :3] = b[..., :3] * (1 - g) + 255 * g
    b[..., 3] = np.maximum(b[..., 3], g[..., 0] * 235 * (d < 1))
    return Image.fromarray(np.clip(b, 0, 255).astype(np.uint8))


# =====================================================================================================================
# slim guh models (the big guh model has 468 bones: its clothes), the golden mouse, the rainbow Blub
# =====================================================================================================================
GUH_BASIS = ("root", "body", "tail", "head", "ear_left", "ear_right", "leg_back_left", "leg_back_right", "leg_front_left", "leg_front_right")


def slank_guh(a, extra=(), id_="pp_guh"):
    with open(os.path.join(a, "geckolib", "models", "entity", "guh.geo.json"), encoding="utf-8") as f:
        g = json.load(f)
    d = g["minecraft:geometry"][0]
    d["bones"] = [b for b in d["bones"] if b["name"] in GUH_BASIS + tuple(extra)]
    d["description"]["identifier"] = "geometry." + id_
    return g


def goud(im):
    px = np.asarray(im.convert("RGBA")).copy()
    for y in range(px.shape[0]):
        for x in range(px.shape[1]):
            r, g, b, al = (int(v) for v in px[y, x])
            if al == 0:
                continue
            h, l, s = colorsys.rgb_to_hls(r / 255, g / 255, b / 255)
            if 0.09 < l < 0.5 and s < 0.45:                                 # the dark fur -> gold (eyes, belly, nose stay)
                nr, ng, nb = colorsys.hls_to_rgb(0.122, min(0.8, 0.5 + (l - 0.16) * 1.1), 0.9)
                px[y, x, :3] = (int(nr * 255), int(ng * 255), int(nb * 255))
    return Image.fromarray(px)


def regenboog(im):
    px = np.asarray(im.convert("RGBA")).copy()
    H, W = px.shape[:2]
    for y in range(H):
        for x in range(W):
            r, g, b, al = (int(v) for v in px[y, x])
            if al == 0:
                continue
            h, l, s = colorsys.rgb_to_hls(r / 255, g / 255, b / 255)
            if s > 0.18 and 0.4 < h < 0.75 and l > 0.3:                     # the blue jelly -> a soft rainbow
                f = ((x + y) / (W * 0.5)) % 1.0
                nr, ng, nb = colorsys.hls_to_rgb(f, min(0.86, l * 0.6 + 0.36), 0.78)
                px[y, x, :3] = (int(nr * 255), int(ng * 255), int(nb * 255))
    return Image.fromarray(px)


# =====================================================================================================================
# the mount: the grown Pluiseenhoorn (a bigger, longer body with a seat behind the head)
# =====================================================================================================================
def m_rijdier():
    m = Model("eco_pluiseenhoorn", px=S, breedte=192, bounds=(2.8, 2.8, 1))
    k = 1.22
    m.bone("root")
    for nm, x, z in (("leg_bl", -8.4, -5.6), ("leg_br", -8.4, 1.8), ("leg_fl", 3.4, -5.6), ("leg_fr", 3.4, 1.8)):
        m.bone(nm, "root", (z + 1.9, 7.6, -(x + 2.1)))
        C(m, nm, "lijfje", x, 1.4, z, x + 4.2, 8.4, z + 3.8, rond=0)
        C(m, nm, "hoef", x - 0.3, 0, z - 0.3, x + 4.5, 2.0, z + 4.1, rond=0)
    m.bone("body", "root", (0, 7.6, 0))
    C(m, "body", "lijfje", -10, 6.6, -6.2, 8, 17, 6.2)
    _eenhoorn_kop(m, "body", dx=5.6, dy=4.6, k=k)
    C(m, "hoofd", "bloem", 13.2, 22.6, 6.4, 15.6, 23.4, 8.8, rond=0)
    C(m, "hoofd", "hartje", 13.9, 23.4, 7.1, 14.9, 24.0, 8.1, rond=0)
    m.bone("zadel", "body", (0, 17, 0))
    C(m, "zadel", "leer", -4.6, 16.8, -5.0, 4.0, 18.2, 5.0, rond=0.4)
    C(m, "zadel", "deken", -5.4, 12.4, -6.6, 4.6, 17.2, -6.2, rond=0)
    C(m, "zadel", "deken", -5.4, 12.4, 6.2, 4.6, 17.2, 6.6, rond=0)
    C(m, "zadel", "deken", -5.4, 16.9, -6.4, 4.6, 17.2, 6.4, rond=0)
    C(m, "zadel", "leer", -5.2, 18.0, -4.0, -4.0, 19.8, 4.0, rond=0.4)
    for i, (x, s) in enumerate([(-4.4, 1), (-1.4, 1), (1.6, 1), (-4.4, -1), (-1.4, -1), (1.6, -1)]):   # flowers on the blanket's hem
        C(m, "zadel", "bloem" if i % 2 else "hartje", x, 12.0, s * 6.5 - 0.35, x + 1.8, 13.8, s * 6.5 + 0.35, rond=0)
    m.bone("tail", "body", (0, 14.6, 10))
    for i, (x, y, r) in enumerate([(-11.2, 14.8, 2.8), (-13.8, 12.2, 3.2), (-14.8, 8.6, 2.6), (-14.2, 5.8, 1.8)]):
        C(m, "tail", "manen" if i % 2 == 0 else "manen2", x - r, y - r, -r, x + r, y + r, r)
    return m


PAL_RIJDIER = dict(PAL_EENHOORN, leer=((246, 150, 186), None, None), deken=((255, 226, 238), "strepen", (255, 206, 224)),
                   bloem=((255, 224, 120), None, None), hartje=((255, 140, 180), None, None))
GLOED_RIJDIER = {"hoorn": (70, 56, 36), "hoorn2": (90, 40, 66)}
VACHT_ROLLEN = ("lijfje",)
VACHTEN = {"bloesem": (255, 206, 226), "munt": (200, 242, 222), "nachtparel": (150, 140, 206)}
VACHTNAMEN = {"naturel": "Parelwit", "bloesem": "Bloesemroze", "munt": "Muntwolkje", "nachtparel": "Nachtparel"}
MOUNT = "pluiseenhoorn"


def anims_rijdier():
    a = anims_eenhoorn()
    return {n: a[n] for n in ("idle", "hop", "ren", "sprong")}


def icoon():
    d = Doek()
    w = (250, 240, 248)
    d.rect(4, 8, 10, 11, w)
    d.rect(8, 4, 14, 10, w)
    d.rect(9, 3, 10, 3, w)
    d.rect(13, 3, 14, 3, w)
    d.px(11, 3, (255, 200, 226))
    d.px(11, 2, (255, 240, 214))
    d.px(11, 1, (255, 200, 226))
    d.rect(7, 4, 8, 7, (255, 168, 204))
    d.px(10, 6, NACHT)
    d.px(13, 6, NACHT)
    d.px(10, 7, NACHT)
    d.px(13, 7, NACHT)
    d.px(9, 8, BLOS)
    d.px(14, 8, BLOS)
    d.rect(1, 7, 3, 9, (255, 168, 204))
    d.rect(1, 10, 2, 12, (236, 150, 220))
    for x in (4, 9):
        d.rect(x, 12, x + 1, 13, w)
        d.rect(x, 14, x + 1, 14, (246, 206, 170))
    d.rect(5, 7, 7, 8, (246, 150, 186))
    d.schaduw()
    return d.rand()


# =====================================================================================================================
# the flower particle (5 sprites, 16x16)
# =====================================================================================================================
def bloemetjes():
    uit = []
    for kl, hart in (((255, 140, 180), (255, 236, 140)), ((255, 255, 255), (255, 214, 90)), ((170, 200, 255), (255, 250, 200)),
                     ((255, 226, 110), (250, 170, 80)), ((206, 170, 250), (255, 240, 170))):
        a = np.zeros((16, 16, 4), np.uint8)

        def px(x, y, k):
            a[y, x] = (*k, 255)
        for y in range(10, 16):
            px(7, y, (104, 180, 96))
        px(8, 15, (84, 156, 80))
        for (x, y) in ((6, 13), (5, 12), (9, 14), (10, 13)):
            px(x, y, (126, 204, 112))
        donker = tuple(int(v * 0.84) for v in kl)
        for dx in range(-3, 4):
            for dy in range(-3, 4):
                if abs(dx) + abs(dy) <= 4 and not (abs(dx) == 3 and abs(dy) == 1 and False) and (abs(dx) < 3 or abs(dy) < 2) and (abs(dy) < 3 or abs(dx) < 2):
                    if abs(dx) == abs(dy) and abs(dx) >= 2:
                        continue
                    px(7 + dx, 7 + dy, donker if dy >= 2 or dx == 3 else kl)
        for dx in (-1, 0, 1):
            for dy in (-1, 0, 1):
                if abs(dx) + abs(dy) < 2:
                    px(7 + dx, 7 + dy, hart)
        uit.append(Image.fromarray(a))
    return uit


# =====================================================================================================================
# the Knuffelalbum (same order as the Java data: data/guhs/vadsrijk/piep/album.json is written here)
# =====================================================================================================================
BLUB = ("root", "lijf", "leg_front_left", "leg_front_right", "leg_back_left", "leg_back_right", "oor_l", "oor_r")
BABY = GUH_BASIS + ("baby_lok", "baby_speen")
E_ = "textures/entity/"
P_ = "textures/vadsrijk/piep/"
# id -> (geo, texture, bones or None, hidden bones, (anim file, anim, t) or None, yaw, pitch)
PLAATJES = {
    "muisje": ("pieppiepmuisje", E_ + "pieppiepmuisje.png", None, (), None),
    "blub": ("blubguh", E_ + "blubguh/blauw_0_35.png", BLUB, (), None),
    "guh": ("vadsrijk/piep/guh", E_ + "guh.png", None, (), None),
    "babyguh": ("creche_babyguh", E_ + "creche_babyguh.png", BABY, (), None),
    "pluisvinkje": ("pluisvinkje", E_ + "pluisvinkje.png", None, (), None),
    "pluisegeltje": ("pluisegeltje", E_ + "pluisegeltje.png", None, (), None),
    "pluiseekhoorntje": ("pluiseekhoorntje", E_ + "pluiseekhoorntje.png", None, (), None),
    "guh_konijntje": ("guh_konijntje", E_ + "guh_konijntje_roze.png", None, (), None),
    "hertguhtje": ("vadsrijk/piep/hertguhtje", E_ + "guh_hertguhtje.png", None, (), None),
    "lieveheersbeestje": ("lieveheersbeestje", E_ + "lieveheersbeestje.png", None, (), None),
    "knabbelvlindertje": ("knabbelvlindertje", E_ + "knabbelvlindertje_roze.png", None, (), ("knabbelvlindertje", "fly", 0.1)),
    "kikkerguh": ("kikkerguh", E_ + "kikkerguh_mint.png", None, (), None),
    "schilly": ("schilly", E_ + "schilly.png", None, (), None),
    "poepschilly": ("poepschilly", E_ + "poepschilly.png", None, (), None),
    "guhxolotl": ("guhxolotl", E_ + "guhxolotl_roze.png", None, (), None),
    "guh_eendje": ("guh_eendje", E_ + "guh_eendje.png", None, (), None),
    "koi": ("koi", E_ + "koi_roodwit.png", None, (), None),
    "knabbelkoi": ("koi", E_ + "knabbelkoi.png", None, (), None),
    "sterrenvisje": ("sterrenvisje", E_ + "sterrenvisje_roze.png", None, (), None),
    "wolkenschaapje": ("wolkenschaapje", E_ + "wolkenschaapje.png", None, (), None),
    "pluiseenhoorntje": ("vadsrijk/piep/pluiseenhoorntje", P_ + "pluiseenhoorntje.png", None, (), None),
    "bellendraakje": ("vadsrijk/piep/bellendraakje", P_ + "bellendraakje.png", None, (), None),
    "glimfeetje": ("vadsrijk/piep/glimfeetje", P_ + "glimfeetje.png", None, (), None),
    "plonsje": ("vadsrijk/piep/plonsje", P_ + "plonsje.png", None, (), None),
    "gouden_muisje": ("pieppiepmuisje", P_ + "muisje_goud.png", None, (), None),
    "regenboog_blub": ("blubguh", P_ + "blub_regenboog.png", BLUB, (), None),
    "baby_eenhoorntje": ("vadsrijk/piep/pluiseenhoorntje", P_ + "baby_eenhoorntje.png", None, (), ("vadsrijk/piep/huisdier_eenhoorntje", "idle", 0.0)),
}
ZELDZAAM = ("gouden_muisje", "regenboog_blub", "baby_eenhoorntje")
# id -> (name, hint, "weetje")
ALBUM = {
    "muisje": ("Pieppiepmuisje", "Overal, maar het liefst op het Muisjesplein, bij de theepotjes en bij de wortelholletjes.",
               "Een Pieppiepmuisje zegt gemiddeld 4000 keer per dag 'piep'. Zo'n 3900 keer daarvan betekent: 'heb jij kaas?'"),
    "blub": ("Blub", "Bij de Blub-oever, de Zangkom en het badhuis.",
             "Een Blub zingt altijd een tikkeltje vals. De andere Blubs horen dat niet, want die zingen net zo vals mee. Blub!"),
    "guh": ("Guh", "Op vakantie: rond het Vakantiehoekje en op de weide.",
            "Guhs die het Paradijs vinden, vertellen het aan niemand. Behalve aan die ene vads. En die ene andere vads. Sst."),
    "babyguh": ("Babyguhtje", "Bij de Kraamkamer.",
                "Een babyguhtje slaapt twintig uur per dag. De andere vier uur oefent het op 'VAHOEG'. Tot nu toe komt er 'vaoef' uit."),
    "pluisvinkje": ("Pluisvinkje", "Tussen de bloesem in de boomgaard.",
                    "Een pluisvinkje bouwt zijn nestje van wat jij uit je borstel haalt. Njeg, dus kam je pluis maar vaak."),
    "pluisegeltje": ("Pluisegeltje", "In het paddenstoelenbosje.",
                     "De stekels van een pluisegeltje zijn zachter dan een kussen. Het rolt zich alleen op omdat dat lekker zit."),
    "pluiseekhoorntje": ("Pluiseekhoorntje", "In de bloesemboomgaard en het paddenstoelenbosje.",
                         "Het verstopt duizend nootjes en vergeet er 999. Daarom staan er hier zoveel bomen."),
    "guh_konijntje": ("Guh-konijntje", "Op de heuveltjes bij de wortelholletjes.",
                      "Een guh-konijntje springt een binky als het blij is. Twee binky's betekent: er is wortelkoek."),
    "hertguhtje": ("Hertguhtje", "Op de Wolkenweide, bij de schaapjes.",
                   "Aan het gewei van een hertguhtje hangen 's nachts weleens glimfeetjes te slapen. Het hertguhtje staat dan heel stil."),
    "lieveheersbeestje": ("Lieveheersbeestje", "In de bloemenvelden.",
                          "Het aantal stippen zegt niets over de leeftijd, wel over hoeveel koekjes het vandaag op heeft."),
    "knabbelvlindertje": ("Knabbelvlindertje", "In de bloemenvelden en de theetuin.",
                          "Een knabbelvlindertje proeft met zijn pootjes. Daarom landt het zo graag op je boterham met kaas."),
    "kikkerguh": ("Kikkerguh", "Langs de oever van het meertje.",
                  "Kikkerguhs kwaken in canon. De dirigent is altijd degene die net in het water is gevallen."),
    "schilly": ("Schilly", "Op het Bubbelstrandje bij het badhuis.",
                "Schilly is nooit te laat. Schilly zegt gewoon dat iedereen te vroeg is."),
    "poepschilly": ("Poepschilly", "Ook op het Bubbelstrandje, meestal een stukje verderop. Uit de wind.",
                    "Het badhuis heeft voor Poepschilly een eigen badje. Met een eigen kraan. En een eigen raampje."),
    "guhxolotl": ("Guhxolotl", "In het ondiepe water bij de waterlelies.",
                  "Een guhxolotl lacht altijd. Ook als het boos is. Het is nog nooit boos geweest."),
    "guh_eendje": ("Guh-eendje", "Op het meertje, met kuikentjes erachteraan.",
                   "De kuikentjes zwemmen altijd op volgorde van honger. De voorste heeft het meeste trek."),
    "koi": ("Koi", "In het meertje.",
            "Deze koi's komen uit het Bloesemmeertje. Ze zijn tegen de stroom op gezwommen, want hier is het eten beter."),
    "knabbelkoi": ("Knabbelkoi", "In het meertje. Hij ruikt een beetje naar kaas.",
                   "De Knabbelkoi heeft ooit een heel kaaswiel opgegeten. Sindsdien drijft hij net iets hoger dan de rest."),
    "sterrenvisje": ("Sterrenvisje", "In het diepe deel van het meertje.",
                     "Sterrenvisjes komen uit Guhdromenland. Iemand droomde zo hard van zwemmen dat ze hier wakker werden."),
    "wolkenschaapje": ("Wolkenschaapje", "Op de Wolkenweide.",
                       "Tel ze niet. Wie ze telt, slaapt voor het tiende schaapje. Ze zijn er trots op."),
    "pluiseenhoorntje": ("Pluiseenhoorntje", "In de bloemenvelden. Heel verlegen: loop zachtjes, of sluip.",
                         "Waar een pluiseenhoorntje loopt groeien bloemetjes. Daarom kan het nooit goed verstoppertje spelen."),
    "bellendraakje": ("Bellendraakje", "Bij zijn nest achter het paddenstoelenbosje. 's Nachts slaapt het op zijn kaasberg.",
                      "Vuur spuwen vond het te eng. Toen het een keer een stuk zeep inslikte, wist het: dit is mijn talent."),
    "glimfeetje": ("Glimfeetje", "Komt bij schemering boven de weide, het meertje en de Wensboom.",
                   "Het lampje op zijn kop gaat feller branden als je iets aardigs zegt. Probeer het maar, vads."),
    "plonsje": ("Plonsje", "In het meertje bij de Plonsjesrots. Sta stil, of houd iets lekkers vast.",
                "Niemand weet hoe lang Plonsje is. De staart is nog nooit tegelijk met de kop boven water gezien."),
    "gouden_muisje": ("Gouden muisje", "Heel soms loopt er eentje tussen de andere muisjes.",
                      "Een gouden muisje is van binnen gewoon muis. Maar het weet heel goed hoe mooi het glimt."),
    "regenboog_blub": ("Regenboog-Blub", "Heel soms, tussen de Blubs bij de oever.",
                       "Ooit at een Blub een stukje regenboog. Het smaakte naar alle smaken limonade tegelijk. BLUB!"),
    "baby_eenhoorntje": ("Baby-eenhoorntje", "Soms loopt er een kleintje mee tussen de pluiseenhoorntjes.",
                         "Zijn eerste bloemetje is altijd een madeliefje. Daar is het een week lang trots op."),
}

PW = "vadsrijk.pp_wezens."
HUISDIEREN = {
    "pp_eenhoorntje": ("Baby-pluiseenhoorntje", "Een kleintje met een zachte roze kuif en een hoorntje als een ijsje. Het huppelt achter je aan en snuffelt aan alles wat bloeit.",
                       "Van het questlijntje van de pluiseenhoorntjes, in het Piep Paradijs.", "Heal-kracht +2 (en er bloeit af en toe een bloemetje)"),
    "pp_draakje": ("Baby-bellendraakje", "Mint, mollig en vol zeepsop. Als het hikt, komt er een bel uit.",
                   "Van het questlijntje van het bellendraakje, in het Piep Paradijs.", "Elementweerstand +3%% (een bellenschildje)"),
    "pp_glimfeetje": ("Glimfeetje", "Een piepklein guh-feetje met een lampje op zijn kop. Altijd thuis voor het donker, en anders neemt het licht mee.",
                      "Van het questlijntje van de glimfeetjes, in het Piep Paradijs.", "een beetje nachtzicht, in grotten en 's nachts buiten"),
    "pp_plonsje": ("Mini-Plonsje", "Een heel klein Plonsje in een theekopje vol meerwater. Het kopje hupt, Plonsje zwaait. Niet morsen, njeg!",
                   "Van het questlijntje van Plonsje, in het Piep Paradijs.", "je zwemt een beetje sneller en houdt je adem langer in"),
}


# FTB coverage for slice leven's chapter (one Vadsrijk chapter, tasks = hidden advancements granted by VrFtb): id -> (title, text, icon
# item). Done when PpWezens.FTB.get(id) says so.
FTB = {
    "vr_ftb_pp_album": ("Het Knuffelalbum", "Aai alle vriendjes van het Piep Paradijs (rechtsklik). Je Verkenningsboek (B) zegt waar ze wonen.", "minecraft:pink_tulip"),
    "vr_ftb_pp_zeldzaam": ("Een zeldzaam vriendje", "Aai een gouden muisje, een regenboog-Blub of een baby-eenhoorntje. Die lopen er maar heel soms.", "minecraft:gold_nugget"),
    "vr_ftb_pp_huisdieren": ("Paradijshuisdieren", "Verdien de vier huisdieren van het Piep Paradijs met de kleine questlijntjes daar.", "minecraft:lead"),
    "vr_ftb_pp_rijdier": ("Bloemen achter je aan", "Verdien de Pluiseenhoorn: voor wie het hele Knuffelalbum vol heeft.", "guhs:vr_item_zadel_pluiseenhoorn"),
}


def teksten():
    t = {}
    for i, (naam, hint, weetje) in ALBUM.items():
        t[PW + "soort." + i] = naam
        t[PW + "hint." + i] = hint
        t[PW + "weetje." + i] = weetje
    for i, (naam, tekst, bron, altijd) in HUISDIEREN.items():
        t[f"vadsrijk.huisdier.{i}.naam"] = naam
        t[f"vadsrijk.huisdier.{i}.tekst"] = tekst
        t[f"vadsrijk.huisdier.{i}.bron"] = bron
        t[f"vadsrijk.huisdier.{i}.altijd"] = altijd
    t.update({
        "entity.guhs.pp_bewoner": "Paradijsbeestje",
        "entity.guhs.pp_pluiseenhoorntje": "Pluiseenhoorntje",
        "entity.guhs.pp_bellendraakje": "Bellendraakje",
        "entity.guhs.pp_glimfeetje": "Glimfeetje",
        "entity.guhs.pp_plonsje": "Plonsje",
        "entity.guhs.pp_zeepbel": "Zeepbel",
        PW + "nieuw.titel": "Nieuw vriendje!",
        PW + "nieuw.onder": "%s (%s van de %s)",
        PW + "nieuw.zeldzaam.titel": "Een heel zeldzaam vriendje!",
        PW + "nieuw.chat": "Je aait %s. Dit vriendje staat nu in je Knuffelalbum: %s",
        PW + "vol.titel": "Knuffelalbum vol!",
        PW + "vol.onder": "Je kent alle vriendjes van het Piep Paradijs",
        PW + "vol.chat": "Alle vriendjes geaaid! De Pluiseenhoorn heeft het gehoord en wil je best een keer dragen. Vraag er maar eens naar bij Oma Piep. VAHOEG!",
        PW + "niet_slaan": "Njeg! Niet slaan, vads. Hier aaien we alleen maar (rechtsklik).",
        PW + "schrik": "Het schrikt en rent weg. Loop zachtjes, of sluip.",
        PW + "wacht": "Het geniet nog even na.",
        PW + "plonsje.lust": "Plonsje smikkelt het zo uit je hand. Hap, plons!",
        PW + "plonsje.ver": "Plonsje ligt te ver weg. Sta even stil en houd iets lekkers vast.",
        PW + "plonsje.duik": "Blub! Plonsje schrikt en duikt onder.",
        PW + "bel.1": "Plop!",
        PW + "rijdier.nog": "Je Knuffelalbum is nog niet vol: je hebt %s van de %s vriendjes geaaid.",
        PW + "rijdier.al": "De Pluiseenhoorn draagt je al, vads.",
        PW + "rijdier.tip": "Pluiseenhoorn: waar hij loopt bloeien er bloemetjes. Ze zijn zo weer weg, dus niemand hoeft te wieden.",
        "vadsrijk.economie.rijdier." + MOUNT: "Pluiseenhoorn",
        "entity.guhs.vr_eco_" + MOUNT: "Pluiseenhoorn",
        "item.guhs.vr_item_zadel_" + MOUNT: "Zadel van de Pluiseenhoorn",
        "vadsrijk.economie.rijdier.eigen." + MOUNT: "Een groot pluizig eenhoorntje met een bloemenzadel. Hij rent vlot, springt netjes en laat een spoor van bloemetjes achter "
                                                    "(alleen voor het mooi, njeg).",
        "vadsrijk.economie.stal.nog_niet." + MOUNT: "Alleen voor wie het hele Knuffelalbum van het Piep Paradijs vol heeft.",
        "vadsrijk.rijdier.bron.api.pp_" + MOUNT: "Voor een vol Knuffelalbum (Het Piep Paradijs).",
        "vadsrijk.rijdier.bron.prestatie.lv10_" + MOUNT: "Prestatie: je Pluiseenhoorn op level 10.",
        "vadsrijk.voltooiing.hint.rijdier." + MOUNT: "Aai alle vriendjes van het Piep Paradijs: voor wie het Knuffelalbum vol heeft.",
    })
    for v, n in VACHTNAMEN.items():
        t[f"vadsrijk.rijdier.vacht.{MOUNT}.{v}"] = n
    return t


# =====================================================================================================================
# writing
# =====================================================================================================================
def controleer(naam, m, anims, nodig):
    bones = {b["name"] for b in m.bones}
    for an, a in anims.items():
        for b in a["bones"]:
            assert b in bones, f"{naam}: anim {an} moves unknown bone {b}"
    for n in nodig:
        assert n in anims, f"{naam}: anim {n} missing"


WEZENS = {
    # name: (model, anims, palette, see-through roles, glow roles, needed anims)
    "pluiseenhoorntje": (m_pluiseenhoorntje, anims_eenhoorn, PAL_EENHOORN, None, None, ("idle", "loop", "hop", "ren", "eet", "blij", "slaap")),
    "bellendraakje": (m_bellendraakje, anims_draak, PAL_DRAAK, None, None, ("idle", "hop", "blaas", "blij", "zit", "blaas_nest", "blij_nest", "slaap")),
    "glimfeetje": (m_glimfeetje, anims_fee, PAL_FEE, DOORZICHTIG_FEE, GLOED_FEE, ("idle", "vlieg", "blij", "slaap")),
    "plonsje": (m_plonsje, anims_plonsje, PAL_PLONS, None, None, ("idle", "zwem", "verlegen", "op", "duik", "onder", "blij", "eet")),
    "plonsje_kopje": (m_plonsje_kopje, anims_kopje, PAL_KOPJE, None, None, ("idle", "hop", "sprong")),
}


def assets(a, w=vw._schrijf_json):
    geo = os.path.join(a, "geckolib", "models", "entity")
    ani = os.path.join(a, "geckolib", "animations", "entity")
    sub = SUB.split("/")
    tex = os.path.join(a, "textures", *sub)
    for i, (naam, (maak, maak_anims, pal, dz, glow, nodig)) in enumerate(WEZENS.items()):
        with z4._v2():
            m = maak()
        an = maak_anims()
        controleer(naam, m, an, nodig)
        w(os.path.join(geo, *sub, naam + ".geo.json"), m.geo())
        w(os.path.join(ani, *sub, naam + ".animation.json"), anim_bestand(an))
        vw._png(os.path.join(tex, naam + ".png"), schilder(m, pal, 9100 + i, dz))
        if glow:
            vw._png(os.path.join(tex, naam + "_glowmask.png"), _alpha(vw.gloed(m, glow, 9150 + i)))
        if naam == "pluiseenhoorntje":   # the baby: a softer pink
            vw._png(os.path.join(tex, "baby_eenhoorntje.png"), schilder(m, dict(pal, lijfje=((255, 228, 240), None, None),
                                                                                manen=((255, 226, 130), "strepen", (255, 238, 170)),
                                                                                manen2=((255, 200, 150), "strepen", (255, 220, 180))), 9120, None))
    # the pets: the creatures' own models with a baby-size head
    w(os.path.join(ani, *sub, "huisdier_eenhoorntje.animation.json"), anim_bestand(pet_van(anims_eenhoorn(), groei=1.22)))
    w(os.path.join(ani, *sub, "huisdier_draakje.animation.json"), anim_bestand(pet_van(anims_draak(), groei=1.18)))
    w(os.path.join(ani, *sub, "huisdier_glimfeetje.animation.json"), anim_bestand(pet_van(anims_fee(hoog=9.0), kop=None)))
    w(os.path.join(geo, *sub, "zeepbel.geo.json"), geo_zeepbel())
    w(os.path.join(ani, *sub, "zeepbel.animation.json"), anim_bestand(ANIM_ZEEPBEL))
    vw._png(os.path.join(tex, "zeepbel.png"), tex_zeepbel())
    w(os.path.join(geo, *sub, "guh.geo.json"), slank_guh(a, id_="pp_guh"))
    w(os.path.join(geo, *sub, "hertguhtje.geo.json"), slank_guh(a, ("hert_gewei_links", "hert_gewei_rechts"), "pp_hertguhtje"))
    vw._png(os.path.join(tex, "muisje_goud.png"), goud(Image.open(os.path.join(a, "textures", "entity", "pieppiepmuisje.png"))))
    vw._png(os.path.join(tex, "blub_regenboog.png"), regenboog(Image.open(os.path.join(a, "textures", "entity", "blubguh", "blauw_0_35.png"))))
    # the mount
    with z4._v2():
        m = m_rijdier()
    an = anims_rijdier()
    controleer(MOUNT, m, an, ("idle", "hop", "ren", "sprong"))
    etex = os.path.join(a, "textures", "entity")
    w(os.path.join(geo, f"vr_eco_{MOUNT}.geo.json"), m.geo())
    w(os.path.join(ani, f"vr_eco_{MOUNT}.animation.json"), anim_bestand(an))
    vw._png(os.path.join(etex, f"vr_eco_{MOUNT}.png"), schilder(m, PAL_RIJDIER, 9200, None))
    for v, kl in VACHTEN.items():
        p = dict(PAL_RIJDIER, lijfje=(kl, None, None))
        vw._png(os.path.join(etex, f"vr_eco_{MOUNT}_{v}.png"), schilder(m, p, 9200, None))
    vw._png(os.path.join(etex, f"vr_eco_{MOUNT}_glowmask.png"), _alpha(vw.gloed(m, GLOED_RIJDIER, 9205)))
    mask = TR.model_masker(m, VACHT_ROLLEN)
    for j, p in enumerate(TR.PATRONEN):
        vw._png(os.path.join(etex, f"vr_rijpatroon_{MOUNT}_{p}.png"), Image.fromarray(TR.patroon(mask, MOUNT, p, 9250 + j)))
    icoon().png(os.path.join(a, "textures", "item", RD.ITEM_TEX, f"vr_item_zadel_{MOUNT}.png"))
    w(os.path.join(a, "models", "item", f"vr_item_zadel_{MOUNT}.json"),
      {"parent": "minecraft:item/generated", "textures": {"layer0": f"guhs:item/{RD.ITEM_TEX}/vr_item_zadel_{MOUNT}"}})
    w(os.path.join(a, "items", f"vr_item_zadel_{MOUNT}.json"), {"model": {"type": "minecraft:model", "model": f"guhs:item/vr_item_zadel_{MOUNT}"}})
    # the flower particle
    for i, im in enumerate(bloemetjes()):
        vw._png(os.path.join(a, "textures", "particle", f"pp_bloemetje_{i}.png"), im)
    w(os.path.join(a, "particles", "pp_bloemetje.json"), {"textures": [f"guhs:pp_bloemetje_{i}" for i in range(5)]})
    # the album: the data + the pictures
    data = os.path.normpath(os.path.join(a, "..", "..", "data", "guhs", "vadsrijk", "piep"))
    w(os.path.join(data, "album.json"), {"soorten": [{"id": i, "zeldzaam": i in ZELDZAAM} for i in ALBUM]})
    for i, (g, t, alleen, weg, an_) in PLAATJES.items():
        im = PP.plaatje(a, g, t, 48, (an_[0], an_[1]) if an_ else None, an_[2] if an_ else 0.0, alleen=alleen, verborgen=weg)
        vw._png(os.path.join(a, "textures", "gui", "vadsrijk", "piep", f"album_{i}.png"), im)
    return len(WEZENS)


def build(h):
    assets(h.A, h.w)
    for k, v in teksten().items():
        h.lang(k, v, v)   # (make_v2.lang(key, en, nl): en_us gets the same Dutch)


def _direct():
    a = os.path.join("src", "main", "resources", "assets", "guhs")
    n = assets(a)
    t = teksten()
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(a, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            data = json.load(f)
        data.update(t)
        vw._schrijf_json(p, data)
    print(f"vadsrijk_pp_wezens: {n} creature models, the mount, {len(ALBUM)} album rows, {len(t)} texts")


if __name__ == "__main__":
    _direct()
