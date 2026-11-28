"""
Zone 7 "Vadswatt", slice Z7-RAID: the raid "De Wijstoren, raid van de stilte" (lv 70, 1-10 players).
Java: feature/vadsrijk/zone7/raid. The inside of the tower (blocks): tools/vadsrijk/zone7/raid/wijstoren_binnen.py.

Everything generated, on the zone-1/2 helpers (vadsrijk_wezens.Model / schilder, vadsrijk_z2_wezens Mika painter), kit v2:
  * the bosses (geckolib/.../entity/vr_z7_baas_*): posterwand (an advertising column of Wijsneus' posters come alive: copper cap,
    a stern printed face, rolled-poster arms), omroep (the Keizerlijke Omroep: a brass gramophone automaton on three legs with a
    giant horn for a head and pressure-gauge cheeks), wijsneus (Kanselier Wijsneus, a Mika chancellor: long know-it-all nose,
    monocle, top hat, chain of office, a giant white glove with one pointing finger); + T-VFX's six vfx_* moves merged in
    (BRIEF_Z7 2026-11-28: every boss with the "vfx" controller needs them, the adds too);
  * the adds (vr_z7raid_poster: a flat paper guh; vr_z7raid_demper: a Mika Dempertje with ear muffs and a muffler stick) and the
    objects (vr_z7raid_toeter: wall horn, stil/aan/lawaai; vr_z7raid_klep: steam valve, open/dicht; vr_z7raid_plakpak: the
    paper cocoon pasted over a player);
  * textures in textures/vadsrijk/z7raid/ (+ _blij, + _glowmask for the AutoGlowing layer);
  * items: the Galmkoper set (4), Galmzwaard, Omroepboog, Stemvorkstaf, Wijsneus' Monocle, Toeterreplica, the Keizersring van de
    Wijsvinger; the worn look (equipment vr_z7raid_galmkoper, tinted from the vanilla gold layer);
  * all texts (Dutch; en_us gets the same Dutch text, BRIEF_Z7).

Standalone (from the project root): python tools/features/vadsrijk_u_z7raid.py
"""
import contextlib
import json
import math
import os
import sys
import zipfile
from io import BytesIO

import numpy as np
from PIL import Image, ImageDraw

try:
    from features import vadsrijk_wezens as vw
    from features import vadsrijk_z2_wezens as z2
    from features import vadsrijk_z3_wezens as z3
    from features.vadsrijk_economie import zwaard, boog, staf
except ImportError:
    sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
    from features import vadsrijk_wezens as vw
    from features import vadsrijk_z2_wezens as z2
    from features import vadsrijk_z3_wezens as z3
    from features.vadsrijk_economie import zwaard, boog, staf

Model, kf, anim, anim_bestand = vw.Model, vw.kf, vw.anim, vw.anim_bestand
samen, adem, een = z2.samen, z2.adem, z2.een
SUB = "vadsrijk/z7raid"
DOEL_ANIMS = ["open", "klop", "schiet", "pomp", "grijp"]   # Z3Doel's trigger animations


def _v2():
    return vw.stijl(2) if hasattr(vw, "stijl") else contextlib.nullcontext()


def draai(bone, a, t=0.8, as_="z"):
    i = {"x": 0, "y": 1, "z": 2}[as_]
    v = lambda s: tuple(s if j == i else 0 for j in range(3))
    return {bone: {"rotation": kf([(0, v(a)), (t / 2, v(-a)), (t, v(a))])}}


def bob(bone, t=2.0, h=0.8):
    return {bone: {"position": kf([(0, (0, 0, 0)), (t / 2, (0, h, 0)), (t, (0, 0, 0))])}}


def rond(bone, t=2.0, as_="y"):
    i = {"x": 0, "y": 1, "z": 2}[as_]
    return {bone: {"rotation": kf([(0, (0, 0, 0)), (t, tuple(360 if j == i else 0 for j in range(3)))])}}


def puls(bone, t=1.0, f=1.15):
    return {bone: {"scale": kf([(0, (1, 1, 1)), (t / 2, (f, f, f)), (t, (1, 1, 1))])}}


def doel_anims(bone, extra=None):
    a = {n: een(0.5, puls(bone, 0.5, 1.12)) for n in DOEL_ANIMS}
    if extra:
        a.update(extra)
    return a


KOPER = ((214, 128, 74), "glans", None)
KOPER_DONKER = ((150, 84, 52), "strepen", (120, 66, 40))
MESSING = ((240, 196, 96), "glans", None)
GRAUW = ((150, 150, 162), "strepen", (132, 132, 146))
PAPIER = ((236, 228, 206), "plekjes", (222, 212, 188))


# =====================================================================================================================
# the bosses
# =====================================================================================================================
def m_posterwand():
    m = Model("z7raid_posterwand", px=2, breedte=256, bounds=(4, 5, 2))
    m.bone("root")
    for kant, sx in (("l", -1), ("r", 1)):
        b = "been_" + kant
        m.bone(b, "root", (sx * 7, 8, 0))
        m.cube(b, "koper", (sx * 7 - 4, 0, -6), (8, 4, 10))
        m.cube(b, "zuil", (sx * 7 - 3, 4, -3), (6, 5, 6))
    m.bone("body", "root", (0, 10, 0))
    m.cube("body", "koper", (-13, 8, -13), (26, 4, 26))
    m.cube("body", "zuil", (-11, 12, -11), (22, 44, 22))
    # posters pasted all round (slightly proud of the column)
    for i, (x, z, w, d) in enumerate(((-10, -11.6, 9, 0.6), (1, -11.6, 9, 0.6), (-10, 11, 20, 0.6))):
        m.cube("body", f"poster{i % 3}", (x, 14, z), (w, 18, d))
    for i, z in enumerate((-9, 1)):
        m.cube("body", f"poster{(i + 1) % 3}", (-11.6, 16, z), (0.6, 16, 8))
        m.cube("body", f"poster{(i + 2) % 3}", (11, 16, z), (0.6, 16, 8))
    m.cube("body", "poster_kop", (-8, 34, -11.8), (16, 16, 0.8), gezicht={"mood": "boos", "ey": 0.5, "schaal": 1.2})
    m.cube("body", "inkt", (-9, 32, -11.9), (18, 1.4, 0.6))
    m.cube("body", "koper", (-12, 54, -12), (24, 3, 24))
    m.bone("kap", "body", (0, 57, 0))
    m.cube("kap", "koper", (-10, 57, -10), (20, 5, 20))
    m.cube("kap", "koper_donker", (-7, 62, -7), (14, 4, 14))
    m.cube("kap", "messing", (-2, 66, -2), (4, 5, 4))
    m.cube("kap", "messing", (-0.75, 71, -0.75), (1.5, 4, 1.5))
    # the Wijsvinger stamp on top of the face poster
    m.cube("body", "inkt", (-1.5, 46, -12.1), (3, 3, 0.4))
    for kant, sx in (("l", -1), ("r", 1)):
        b = "arm_" + kant
        m.bone(b, "body", (sx * 12, 46, 0))
        x0 = -18 if sx < 0 else 12
        m.cube(b, "rol", (x0, 24, -3), (6, 22, 6))
        m.cube(b, "koper", (x0 - 0.5, 42, -3.5), (7, 2, 7))
        m.cube(b, "poster1", (x0 - 0.3, 26, -3.3), (6.6, 8, 6.6))
    a = {
        "idle": anim(3.0, samen(adem("body", 3.0, 1.01), draai("arm_l", 5, 3.0, "z"), draai("arm_r", -5, 3.0, "z"), draai("kap", 4, 3.0, "y"))),
        "walk": anim(1.4, samen(draai("been_l", 18, 1.4, "x"), draai("been_r", -18, 1.4, "x"), bob("root", 0.7, 1.2), draai("body", 3, 1.4, "z"))),
        "klap": een(0.9, {"arm_r": {"rotation": kf([(0, (0, 0, 0)), (0.35, (-150, 0, 0)), (0.55, (20, 0, 0)), (0.9, (0, 0, 0))])}}),
        "plak": een(1.0, {"arm_l": {"rotation": kf([(0, (0, 0, 0)), (0.4, (-100, 0, 30)), (0.6, (-60, 0, 0)), (1.0, (0, 0, 0))])},
                          "arm_r": {"rotation": kf([(0, (0, 0, 0)), (0.4, (-100, 0, -30)), (0.6, (-60, 0, 0)), (1.0, (0, 0, 0))])}}),
        "schud": een(0.8, {"body": {"rotation": kf([(0, (0, 0, 0)), (0.2, (0, 0, 6)), (0.4, (0, 0, -6)), (0.6, (0, 0, 4)), (0.8, (0, 0, 0))])}}),
        "roep": een(1.2, samen({"kap": {"position": kf([(0, (0, 0, 0)), (0.4, (0, 3, 0)), (1.2, (0, 0, 0))])}}, puls("body", 1.2, 1.05))),
    }
    pal = {"zuil": ((96, 96, 108), "strepen", (84, 84, 96)), "koper": KOPER, "koper_donker": KOPER_DONKER, "messing": MESSING,
           "poster0": ((236, 228, 206), "strepen", (200, 60, 60)), "poster1": ((226, 220, 200), "plekjes", (60, 60, 72)),
           "poster2": ((240, 200, 210), "strepen", (90, 90, 100)), "poster_kop": ((240, 234, 214), None, None), "inkt": ((40, 34, 44), None, None),
           "rol": ((228, 220, 198), "strepen", (200, 190, 168))}
    glow = {"poster_kop": (60, 54, 40)}
    return m, a, pal, glow


def m_omroep():
    m = Model("z7raid_omroep", px=2, breedte=256, bounds=(4, 5, 2))
    m.bone("root")
    for i, (x, z) in enumerate(((-9, -6), (9, -6), (0, 9))):
        b = f"poot{i}"
        m.bone(b, "root", (x, 18, z))
        m.cube(b, "koper_donker", (x - 1.5, 2, z - 1.5), (3, 16, 3))
        m.cube(b, "messing", (x - 3, 0, z - 3), (6, 2, 6))
    m.bone("body", "root", (0, 20, 0))
    m.cube("body", "ketel", (-12, 18, -11), (24, 26, 22))
    m.cube("body", "messing", (-12.5, 20, -11.5), (25, 2, 23))
    m.cube("body", "messing", (-12.5, 40, -11.5), (25, 2, 23))
    m.cube("body", "ketel", (-9, 23, -12.2), (18, 14, 1), gezicht={"mood": "boos", "ey": 0.45, "schaal": 1.15})
    for sx in (-1, 1):   # the gauge cheeks
        m.cube("body", "meter", (sx * 9 - 3, 24, -12.6), (6, 6, 1))
        m.cube("body", "naald", (sx * 9 - 0.3, 26.5, -13.0), (0.6, 3, 0.4))
    m.cube("body", "koper", (-6, 44, -6), (12, 4, 12))
    m.bone("hoorn", "body", (0, 48, 0), (-25, 0, 0))
    for j, (w, h, y) in enumerate(((8, 6, 48), (12, 4, 54), (18, 4, 58), (26, 3, 62), (32, 2, 65))):
        m.cube("hoorn", "messing" if j % 2 == 0 else "koper", (-w / 2, y, -w / 2 - j * 1.2), (w, h, w))
    m.cube("hoorn", "binnen", (-13, 66.5, -14.8), (26, 0.6, 26))
    for kant, sx in (("l", -1), ("r", 1)):
        b = "arm_" + kant
        m.bone(b, "body", (sx * 12, 38, 0))
        x0 = -16 if sx < 0 else 12
        m.cube(b, "koper_donker", (x0, 24, -1.5), (4, 14, 3))
        m.cube(b, "messing", (x0 - 1, 20, -3), (6, 4, 6))
        m.cube(b, "klepwiel", (x0 - 2, 18, -4), (8, 2, 8))
    a = {
        "idle": anim(2.4, samen(adem("body", 2.4, 1.02), draai("hoorn", 6, 2.4, "y"), draai("arm_l", 6, 2.4, "z"), draai("arm_r", -6, 2.4, "z"))),
        "walk": anim(1.2, samen(draai("poot0", 18, 1.2, "x"), draai("poot1", -18, 1.2, "x"), draai("poot2", 14, 1.2, "z"), bob("root", 0.6, 1.0))),
        "toeter": een(1.0, samen({"hoorn": {"rotation": kf([(0, (-25, 0, 0)), (0.3, (-45, 0, 0)), (1.0, (-25, 0, 0))])}}, puls("hoorn", 1.0, 1.15))),
        "golf": een(1.0, {"body": {"rotation": kf([(0, (0, 0, 0)), (0.4, (12, 0, 0)), (0.6, (-8, 0, 0)), (1.0, (0, 0, 0))])},
                          "hoorn": {"scale": kf([(0, (1, 1, 1)), (0.5, (1.25, 1.25, 1.25)), (1.0, (1, 1, 1))])}}),
        "stamp": een(0.8, {"root": {"position": kf([(0, (0, 0, 0)), (0.3, (0, 4, 0)), (0.45, (0, 0, 0))])}}),
        "kook": anim(1.0, samen(draai("body", 3, 0.25, "z"), puls("hoorn", 0.5, 1.08))),
    }
    pal = {"ketel": ((188, 112, 64), "glans", None), "koper": KOPER, "koper_donker": KOPER_DONKER, "messing": MESSING,
           "meter": ((240, 236, 222), None, None), "naald": ((200, 40, 40), None, None), "binnen": ((50, 30, 30), None, None),
           "klepwiel": ((200, 60, 60), "strepen", (150, 40, 40))}
    glow = {"meter": (120, 110, 90), "binnen": (90, 40, 80)}
    return m, a, pal, glow


def mika_lijf(naam, breedte=128):
    """The zone-2 Mika body (pink fur, round ears, a thin tail), like zone 6's raid Mika's."""
    m = Model(naam, px=4, breedte=breedte, bounds=(3, 3.5, 1.5))
    m.bone("root")
    for kant, sx in (("l", -1), ("r", 1)):
        b = "been_" + kant
        m.bone(b, "root", (sx * 2, 9, 0))
        m.cube(b, "broek", (sx * 2 - 1.5, 2, -1.5), (3, 7, 3))
        m.cube(b, "voet", (sx * 2 - 1.8, 0, -2.6), (3.6, 2.2, 4.2))
    m.bone("body", "root", (0, 9, 0))
    m.cube("body", "vacht", (-3.5, 9, -2.2), (7, 9, 4.4))
    m.bone("staart", "body", (0, 10, 2.2), (-40, 0, 0))
    m.cube("staart", "vacht", (-0.6, 9.5, 2.2), (1.2, 1.2, 9))
    m.bone("head", "body", (0, 18, 0))
    m.cube("head", "vacht", (-4.5, 18, -4.5), (9, 8, 8), gezicht={"mood": "mika", "ey": 0.5})
    m.cube("head", "snuit", (-2, 18.5, -5.3), (4, 2.5, 1))
    for sx in (-1, 1):
        m.cube("head", "vacht", (sx * 3.3 - 1.7, 25, -1.5), (3.4, 3.4, 1.2))
        m.cube("head", "oor", (sx * 3.3 - 1.1, 25.5, -1.7), (2.2, 2.2, 0.4))
    for kant, sx in (("l", -1), ("r", 1)):
        b = "arm_" + kant
        m.bone(b, "body", (sx * 4.5, 17, 0))
        ox = -6 if sx < 0 else 3.5
        m.cube(b, "mouw", (ox, 9.5, -1.2), (2.5, 8, 2.5))
        m.cube(b, "poot", (ox, 8.5, -1.3), (2.5, 1.5, 2.6))
    return m


def mika_anims():
    lk = lambda a, t=0.6: {"rotation": kf([(0, (a, 0, 0)), (t / 2, (-a, 0, 0)), (t, (a, 0, 0))])}
    return {
        "idle": anim(2.0, samen(adem("body", 2.0, 1.02), {"staart": {"rotation": kf([(0, (-40, -15, 0)), (1, (-40, 15, 0)), (2, (-40, -15, 0))])}})),
        "walk": anim(0.6, {"been_l": lk(30), "been_r": lk(-30), "arm_l": lk(-25), "arm_r": lk(25),
                           "staart": {"rotation": kf([(0, (-30, -20, 0)), (0.3, (-30, 20, 0)), (0.6, (-30, -20, 0))])}}),
    }


MIKA_PAL = {"vacht": ((190, 140, 166), "plekjes", (176, 126, 152)), "snuit": ((230, 172, 188), None, None), "oor": ((240, 150, 172), None, None),
            "poot": ((240, 172, 188), None, None), "voet": ((60, 56, 64), None, None), "broek": ((90, 90, 104), "strepen", (76, 76, 90))}


def m_wijsneus():
    m = mika_lijf("z7raid_wijsneus")
    m.cube("body", "jas", (-4.2, 6, -2.8), (8.4, 12, 5.6))
    m.cube("body", "jas", (-4.4, 5, 1.6), (8.8, 5, 1.4))   # coat tails
    m.cube("body", "ketting", (-3.2, 15.5, -3.0), (6.4, 0.8, 0.4))
    m.cube("body", "goud", (-1, 13.8, -3.1), (2, 2, 0.5))
    m.cube("head", "neus", (-0.9, 19.5, -10), (1.8, 1.8, 5))   # the long know-it-all nose
    m.cube("head", "neus", (-0.7, 19.2, -10.6), (1.4, 1.4, 0.8))
    m.cube("head", "goud", (1.0, 22.4, -4.9), (2.6, 2.6, 0.3))     # the monocle
    m.cube("head", "glas", (1.4, 22.8, -5.0), (1.8, 1.8, 0.2))
    m.cube("head", "goud", (2.2, 19.4, -4.8), (0.3, 3, 0.3))
    m.cube("head", "hoed", (-4, 26, -4), (8, 1, 7))                # top hat
    m.cube("head", "hoed", (-3, 27, -3), (6, 7, 5))
    m.cube("head", "band", (-3.1, 27.5, -3.1), (6.2, 1.2, 5.2))
    m.cube("head", "snor", (-3, 18.0, -5.6), (6, 0.8, 0.6))
    m.bone("hand", "arm_r", (4.75, 9, 0))
    m.cube("hand", "handschoen", (3.0, 5.5, -2.5), (3.6, 4, 4))     # the giant glove
    m.cube("hand", "handschoen", (3.8, 5.5, -7.5), (1.6, 1.6, 5.2))  # THE finger
    m.cube("hand", "handschoen", (3.2, 8.8, -2.4), (3.2, 1.4, 1.4))
    a = mika_anims()
    a["wijs"] = een(1.2, {"arm_r": {"rotation": kf([(0, (0, 0, 0)), (0.3, (-90, 0, 0)), (0.9, (-90, 0, 0)), (1.2, (0, 0, 0))])},
                          "head": {"rotation": kf([(0, (0, 0, 0)), (0.3, (-10, 0, 0)), (1.2, (0, 0, 0))])}})
    a["prik"] = een(0.7, {"arm_r": {"rotation": kf([(0, (0, 0, 0)), (0.2, (-70, 0, 0)), (0.35, (-100, 0, 0)), (0.7, (0, 0, 0))])}})
    a["bevel"] = een(1.4, {"arm_r": {"rotation": kf([(0, (0, 0, 0)), (0.3, (-160, 0, 0)), (1.1, (-160, 0, 0)), (1.4, (0, 0, 0))])},
                           "body": {"rotation": kf([(0, (0, 0, 0)), (0.3, (-8, 0, 0)), (1.4, (0, 0, 0))])}})
    a["schrik"] = een(1.0, {"root": {"position": kf([(0, (0, 0, 0)), (0.2, (0, 6, 0)), (0.5, (0, 0, 0))])},
                            "head": {"rotation": kf([(0, (0, 0, 0)), (0.2, (0, 0, 20)), (0.5, (0, 0, -20)), (1.0, (0, 0, 0))])}})
    a["nies"] = een(1.2, {"head": {"rotation": kf([(0, (0, 0, 0)), (0.6, (-25, 0, 0)), (0.75, (30, 0, 0)), (1.2, (0, 0, 0))])},
                          "body": {"rotation": kf([(0, (0, 0, 0)), (0.6, (-10, 0, 0)), (0.75, (15, 0, 0)), (1.2, (0, 0, 0))])}})
    a["lach"] = anim(1.0, samen(bob("root", 0.5, 1.2), draai("arm_l", 30, 0.5, "z"), draai("arm_r", -30, 0.5, "z"), draai("head", 8, 0.5, "z")))
    pal = dict(MIKA_PAL, mouw=((110, 110, 124), "strepen", (96, 96, 110)), jas=((120, 120, 134), "strepen", (104, 104, 118)),
               ketting=((240, 200, 90), "glans", None), goud=((250, 210, 90), "glans", None), glas=((220, 240, 255), "glans", None),
               neus=((236, 150, 170), None, None), hoed=((40, 40, 48), None, None), band=((150, 150, 166), None, None),
               snor=((70, 60, 70), None, None), handschoen=((250, 250, 252), "plekjes", (236, 236, 240)))
    glow = {"glas": (120, 140, 160), "goud": (110, 90, 40)}
    return m, a, pal, glow


# ---- adds + objects ---------------------------------------------------------------------------------------------------
def m_poster():
    m = Model("z7raid_poster", px=4, breedte=96, bounds=(1.5, 2, 0.5))
    m.bone("root")
    for kant, sx in (("l", -1), ("r", 1)):
        m.bone("been_" + kant, "root", (sx * 2.5, 4, 0))
        m.cube("been_" + kant, "inkt", (sx * 2.5 - 0.6, 0, -0.6), (1.2, 4, 1.2))
    m.bone("body", "root", (0, 4, 0))
    m.cube("body", "papier", (-6, 4, -0.6), (12, 18, 1.2), gezicht={"mood": "boos", "ey": 0.62})
    m.cube("body", "rand", (-6.2, 21, -0.8), (12.4, 1.2, 1.6))
    m.cube("body", "inkt", (-4.5, 6.5, -0.75), (9, 1.4, 0.2))
    m.cube("body", "inkt", (-3.5, 9, -0.75), (7, 1, 0.2))
    for kant, sx in (("l", -1), ("r", 1)):
        m.bone("arm_" + kant, "body", (sx * 6, 15, 0))
        m.cube("arm_" + kant, "inkt", (sx * 6 - 0.5 + sx * 0.5, 9, -0.5), (1, 6, 1))
    a = {"idle": anim(1.6, samen(draai("body", 4, 1.6, "z"), adem("body", 1.6, 1.02))),
         "walk": anim(0.5, samen(draai("been_l", 30, 0.5, "x"), draai("been_r", -30, 0.5, "x"), draai("body", 6, 0.5, "z"))),
         "klap": een(0.6, {"arm_r": {"rotation": kf([(0, (0, 0, 0)), (0.25, (-120, 0, 0)), (0.6, (0, 0, 0))])}})}
    pal = {"papier": PAPIER, "rand": ((200, 60, 60), None, None), "inkt": ((40, 34, 44), None, None)}
    return m, a, pal, {}


def m_demper():
    m = mika_lijf("z7raid_demper")
    for sx in (-1, 1):   # ear muffs
        m.cube("head", "muf", (sx * 4.6 - 1.4, 21, -1.6), (2.8, 3.4, 3.2))
    m.cube("head", "beugel", (-4.2, 26.2, -0.6), (8.4, 0.8, 1.2))
    m.cube("body", "jas", (-3.8, 8, -2.5), (7.6, 9, 5))
    m.bone("stok", "arm_r", (4.7, 9.5, 0))
    m.cube("stok", "steel", (4.2, 4, -0.5), (1, 14, 1))
    m.cube("stok", "muf", (2.7, 17, -2), (4, 4, 4))
    a = mika_anims()
    a["mep"] = een(0.7, {"arm_r": {"rotation": kf([(0, (0, 0, 0)), (0.25, (-150, 0, 0)), (0.45, (10, 0, 0)), (0.7, (0, 0, 0))])}})
    pal = dict(MIKA_PAL, mouw=((90, 90, 104), None, None), jas=((100, 100, 116), "strepen", (86, 86, 100)), muf=((230, 230, 236), "plekjes", (210, 210, 220)),
               beugel=((60, 60, 70), None, None), steel=((140, 100, 70), None, None))
    return m, a, pal, {}


def m_toeter():
    m = Model("z7raid_toeter", px=4, breedte=96, bounds=(2, 2, 0.5))
    m.bone("root")
    m.cube("root", "koper_donker", (-2, 6, 6), (4, 10, 4))
    m.cube("root", "koper", (-3, 12, 4), (6, 3, 4))
    m.bone("hoorn", "root", (0, 13, 2))
    for j, (w, z) in enumerate(((4, 2), (7, -1), (10, -4), (14, -6))):
        m.cube("hoorn", "messing" if j % 2 == 0 else "koper", (-w / 2, 13 - w / 2 + 1.5, z), (w, w, 3 if j < 3 else 1.5))
    m.cube("hoorn", "binnen", (-6, 8.5, -6.3), (12, 12, 0.4))
    a = {"idle": anim(2.0, puls("hoorn", 2.0, 1.03))}
    a.update(doel_anims("hoorn", {"schiet": een(0.6, puls("hoorn", 0.6, 1.3))}))
    pal = {"koper": KOPER, "koper_donker": KOPER_DONKER, "messing": MESSING, "binnen": ((60, 50, 56), None, None)}
    pal_aan = dict(pal, binnen=((150, 120, 200), "glans", None), messing=((170, 170, 186), "glans", None))
    pal_lawaai = dict(pal, binnen=((255, 140, 210), "glans", None))
    return m, a, pal, pal_aan, pal_lawaai


def m_klep():
    m = Model("z7raid_klep", px=4, breedte=96, bounds=(2, 2, 0.5))
    m.bone("root")
    m.cube("root", "koper_donker", (-3, 0, -3), (6, 14, 6))
    m.cube("root", "messing", (-4, 0, -4), (8, 2, 8))
    m.cube("root", "meter", (-2, 8, -3.6), (4, 4, 0.6))
    m.bone("wiel", "root", (0, 18, 0))
    m.cube("wiel", "rood", (-6, 17, -6), (12, 1.4, 12))
    m.cube("wiel", "messing", (-1, 15.5, -1), (2, 4, 2))
    m.cube("wiel", "rood", (-0.6, 17.2, -6), (1.2, 1.2, 12))
    m.cube("wiel", "rood", (-6, 17.2, -0.6), (12, 1.2, 1.2))
    a = {"idle": anim(4.0, rond("wiel", 4.0))}
    a.update(doel_anims("wiel", {"klop": een(1.0, rond("wiel", 1.0))}))
    pal = {"koper_donker": KOPER_DONKER, "messing": MESSING, "meter": ((240, 236, 222), None, None), "rood": ((200, 60, 60), "strepen", (160, 44, 44))}
    pal_dicht = dict(pal, rood=((90, 200, 120), "strepen", (60, 160, 90)))
    return m, a, pal, pal_dicht


def m_plakpak():
    m = Model("z7raid_plakpak", px=4, breedte=96, bounds=(1.5, 2.5, 0.5))
    m.bone("root")
    m.bone("pak", "root", (0, 0, 0))
    m.cube("pak", "papier", (-7, 0, -7), (14, 30, 14))
    for y in (6, 16, 26):
        m.cube("pak", "plakband", (-7.4, y, -7.4), (14.8, 2, 14.8))
    m.cube("pak", "papier", (-5, 30, -5), (10, 3, 10), gezicht={"mood": "o", "ey": 0.4})
    m.cube("pak", "inkt", (-4, 12, -7.6), (8, 6, 0.3))
    a = {"idle": anim(1.0, draai("pak", 3, 1.0, "z"))}
    a.update(doel_anims("pak"))
    pal = {"papier": PAPIER, "plakband": ((200, 180, 120), None, None), "inkt": ((200, 50, 50), None, None)}
    return m, a, pal, {}


# =====================================================================================================================
# texts (Dutch; en_us = the same Dutch text)
# =====================================================================================================================
BAZEN = {
    "posterwand": ("De Posterwand", "Een aanplakzuil vol regels van Wijsneus, tot leven gekomen"),
    "omroep": ("De Omroep", "De Keizerlijke Omroep: koperen grammofoon-automaat, één grote toeter"),
    "wijsneus": ("Kanselier Wijsneus", "de Wijsvinger: hij wijst, en het wordt stil"),
    "plakposter": ("Plakposter", "Een poster die van de muur is gelopen"),
    "dempertje": ("Dempertje", "Een Mika van Wijsneus met oorwarmers en een demper op een stok"),
}
ENTITEITEN = {
    "vr_z7_baas_posterwand": "De Posterwand",
    "vr_z7_baas_omroep": "De Omroep",
    "vr_z7_baas_wijsneus": "Kanselier Wijsneus",
    "vr_z7raid_poster": "Plakposter",
    "vr_z7raid_demper": "Dempertje",
    "vr_z7raid_toeter": "Omroeptoeter (rechtsklik: uitzetten / lawaai maken)",
    "vr_z7raid_klep": "Stoomklep (blijf ernaast: dichtdraaien)",
    "vr_z7raid_plakpak": "Aangeplakte poster (sla hem eraf!)",
}
REGELS = {
    "springen": "VERBODEN\nTE SPRINGEN",
    "rennen": "VERBODEN\nTE RENNEN",
    "rij": "IEDEREEN\nIN DE RIJ",
    "afstand": "AFSTAND\nHOUDEN",
    "onderbreek": "• • •\nSTILTE IN\nDE ZAAL",
    "aangeplakt": "U BENT\nAANGEPLAKT",
    "uitzending": "LUISTER\nNAAR DE\nOMROEP",
    "volle_uitzending": "VOLLE\nUITZENDING\nKLEPPEN DICHT?",
    "golf": "NIET VOOR\nDE TOETER\nSTAAN",
    "jij_stil": "U BENT\nDE STILTE",
    "lawaai": "LAWAAI IS\nSTRENG\nVERBODEN!",
    "sta_stil": "STA\nSTIL",
}
RUST = ["Stil is snel.", "Fluisteren\nverplicht.", "Niet lachen.\nNiet fluiten.", "Radguhs:\nNIET lopen.", "Toeteren alleen\nvoor de Omroep.",
        "Wie wijst,\nheeft gelijk.", "Lawaai = boete\n(vahoeg!)", "Getekend:\nKanselier Wijsneus"]
TEKSTEN = {
    "vadsrijk.z7raid.titel": "De Wijstoren",
    "vadsrijk.z7raid.start.onder": "%s spelers. De raid van de stilte: lees de lampen en de posters. Njeg!",
    "vadsrijk.z7raid.start.solo": "Helemaal alleen (%s)? Dapper, vads! Lees de lampen en de posters, en neem de tijd.",
    "vadsrijk.z7raid.start.tel": "Sssst... blijf staan. %s op de koperen startcirkel.",
    "vadsrijk.z7raid.open": "De Wijstoren gaat voor je open: de raid van de stilte (lv 70, 1-10 spelers). Loop door de zuiddeur van de toren.",
    "vadsrijk.z7raid.verzegeld": "De deur van de Wijstoren is verzegeld met een grijs stiltezegel. Wijsneus laat je er nog niet in.",
    "vadsrijk.z7raid.toegang.verzegeld": "Verzegeld: de Wijstoren gaat open in het verhaal van Vadswatt (hoofdstap 5).",
    "vadsrijk.z7raid.party.niet_open": "Niet iedereen in je party heeft de Wijstoren al open (hoofdstap 5 van Vadswatt).",
    "vadsrijk.z7raid.rij.erin": "De Wijstoren is bezet. Jullie staan in de rij: plek %s.",
    "vadsrijk.z7raid.rij.beurt": "Jullie zijn aan de beurt! Kom binnen 10 tellen naar De Stille Wachtzaal.",
    "vadsrijk.z7raid.wachtzaal.welkom": "De Stille Wachtzaal van De Wijstoren. Ga met 1-10 spelers 3 tellen op de koperen startcirkel staan. De uitgang is de roze boog in het westen.",
    "vadsrijk.z7raid.wachtzaal.vrij": "De Wijstoren is vrij: ga met 1-10 spelers op de koperen startcirkel staan.",
    "vadsrijk.z7raid.wachtzaal.plek": "Jullie staan in de rij: plek %s (de groep binnen is op verdieping %s).",
    "vadsrijk.z7raid.wachtzaal.bezet": "Bezet: een groep van %s is op verdieping %s (%s groep(en) in de rij). Op de startcirkel kom je in de rij.",
    "vadsrijk.z7raid.verdieping.op": "Het stiltezegel breekt!",
    "vadsrijk.z7raid.verdieping.2": "Op naar verdieping 2: De Omroep",
    "vadsrijk.z7raid.verdieping.3": "Door het Archief van de Stilte naar het Wijsplatform: Kanselier Wijsneus",
    "vadsrijk.z7raid.wipe": "Wipe!",
    "vadsrijk.z7raid.wipe.onder": "Sssst... de toren zet de verdieping terug. Wipes: %s. Diep ademhalen, en nog een keer!",
    "vadsrijk.z7raid.vrij": "De Wijstoren is weer vrij.",
    "vadsrijk.z7raid.klaar.chat": "De Wijstoren klinkt weer! Tijd %s, wipes %s. Je kist staat op het Wijsplatform; de lichtzuil in het midden brengt je naar buiten.",
    "vadsrijk.z7raid.enrage": "De stilte wordt oorverdovend!",
    "vadsrijk.z7raid.enrage.onder": "Alle lampen aan: nu of nooit, vads!",
    "vadsrijk.z7raid.onderbroken": "Onderbroken! Het blijft niet stil!",
    "vadsrijk.z7raid.cast.stil": "• • •",
    "vadsrijk.z7raid.mo": "De toeters van de toren spelen het liedje van Muzikant Mo! Heel Vadswatt hoort het. VAHOEG!",
    # hud
    "vadsrijk.z7raid.hud.verdieping": "%s: %s",
    "vadsrijk.z7raid.hud.klaar": "De Wijstoren klinkt weer!",
    "vadsrijk.z7raid.hud.klok": "Gevecht %s",
    "vadsrijk.z7raid.hud.rust": "rust",
    "vadsrijk.z7raid.hud.stilte": "(stilte)",
    "vadsrijk.z7raid.hud.wipes": "Wipes %s  Tijd %s  (%s sp.)",
    "vadsrijk.z7raid.hud.weg": "weg",
    "vadsrijk.z7raid.hud.flauw": "flauw",
    "vadsrijk.z7raid.hud.buiten": "buiten",
    "vadsrijk.z7raid.hud.stil": "stil",
    "vadsrijk.z7raid.hud.gedempt": "GEDEMPT (%s)",
    "vadsrijk.z7raid.hud.voorbeeld": "Raidframes (De Wijstoren)",
    # posterwand
    "vadsrijk.z7raid.posterwand.golf": "%s posters lopen van de muur naar de zuil: hou ze tegen!",
    "vadsrijk.z7raid.posterwand.terug": "Een poster plakt zich terug op de zuil!",
    "vadsrijk.z7raid.posterwand.jij_geplakt": "Je bent aangeplakt! Sla de poster van je af (of laat je vriendjes helpen).",
    "vadsrijk.z7raid.posterwand.los": "Losgescheurd!",
    "vadsrijk.z7raid.posterwand.fase2": "De posters laten los!",
    "vadsrijk.z7raid.posterwand.fase2.onder": "Meer posters, en hij plakt nu ook spelers vast",
    "vadsrijk.z7raid.posterwand.zeg.einde": "*kreukel* ...mag ik voortaan ook een vrolijke poster zijn?",
    # omroep
    "vadsrijk.z7raid.omroep.uitzending": "%s toeter(s) gaan aan... wie hoort er niks meer?",
    "vadsrijk.z7raid.omroep.jij_gedempt": "Een toeter dempt je! Een vriendje zet hem uit (rechtsklik), of doe het zelf: rechtsklik en blijf 3 tellen bij de toeter.",
    "vadsrijk.z7raid.omroep.weer_horen": "Je hoort weer wat!",
    "vadsrijk.z7raid.omroep.uitgezet": "Toeter uit!",
    "vadsrijk.z7raid.omroep.zelf": "Draai hem zelf uit: blijf 3 tellen bij deze toeter.",
    "vadsrijk.z7raid.omroep.toeter_al_uit": "Deze toeter staat al uit.",
    "vadsrijk.z7raid.omroep.klep_blijf": "Blijf naast de klep staan om hem dicht te draaien.",
    "vadsrijk.z7raid.omroep.klep_dicht": "Klep dicht (%s/%s)!",
    "vadsrijk.z7raid.omroep.immuun": "Volle uitzending: hij zit veilig achter zijn stoom. Draai de kleppen dicht!",
    "vadsrijk.z7raid.omroep.vol": "Volle uitzending!",
    "vadsrijk.z7raid.omroep.vol.onder": "Draai alle stoomkleppen dicht voor de druk te hoog wordt",
    "vadsrijk.z7raid.omroep.heet": "Oververhit!",
    "vadsrijk.z7raid.omroep.heet.onder": "Hij staat te dampen: nu raak je hem extra hard",
    "vadsrijk.z7raid.omroep.te_laat": "Oorverdovende stilte!",
    "vadsrijk.z7raid.omroep.te_laat.onder": "De kleppen waren niet op tijd dicht",
    "vadsrijk.z7raid.omroep.zeg.vol": "KSSSHHH... HIER... SPREEKT... DE... OMROEP... ALLES... STIL...",
    "vadsrijk.z7raid.omroep.zeg.heet": "PIEEEEP! *puf* *puf* ...mijn kleppen!",
    "vadsrijk.z7raid.omroep.zeg.einde": "*krrrk* ...hé, ik kan ook muziek maken? Waarom heeft niemand me dat ooit verteld?",
    # wijsneus
    "vadsrijk.z7raid.wijsneus.fase2": "Jij! Stil!",
    "vadsrijk.z7raid.wijsneus.fase2.onder": "Hij wijst nu ook naar spelers: wie hij aanwijst, wordt de stilte zelf",
    "vadsrijk.z7raid.wijsneus.fase3": "Lawaai!",
    "vadsrijk.z7raid.wijsneus.fase3.onder": "Blaas samen op de lawaaitoeters: daar kan hij niet tegen",
    "vadsrijk.z7raid.wijsneus.schrik": "Hij schrikt zich een hoedje!",
    "vadsrijk.z7raid.wijsneus.schrik.onder": "Geen lawaai verdragen: nu is hij kwetsbaar",
    "vadsrijk.z7raid.wijsneus.jij": "Wijsneus wijst naar JOU: je bent de stilte. Loop weg van je vriendjes, naar de rand!",
    "vadsrijk.z7raid.wijsneus.mens": "Wijsneus wijst naar %s: blijf uit de buurt!",
    "vadsrijk.z7raid.wijsneus.lawaai": "%s lawaaitoeter(s) op het platform: blaas ze tegelijk (rechtsklik)!",
    "vadsrijk.z7raid.wijsneus.geblazen": "TOEEEET! (%s/%s tegelijk)",
    "vadsrijk.z7raid.wijsneus.herstelt": "Wijsneus trekt zijn hoge hoed weer recht.",
    "vadsrijk.z7raid.wijsneus.zeg.fase2": "Regels zijn regels. En ik wijs aan wie zich er niet aan houdt.",
    "vadsrijk.z7raid.wijsneus.zeg.fase3": "Nee... wat is dat geknetter in mijn toeters?",
    "vadsrijk.z7raid.wijsneus.keizer.1": "*KRRRSSHHH* ...Wijsvinger. Hoor je mij? Stil is snel. Laat ze niet... *KSSSH*",
    "vadsrijk.z7raid.wijsneus.keizer.2": "*KRRK* ...Nooitgenoeg wacht. Alles. Alles. ALLES voor de... *PIEEP*",
    "vadsrijk.z7raid.wijsneus.zeg.keizer": "M-mijn Keizer?! Hij... sprak. Hardop. Door MIJN toeters!",
    "vadsrijk.z7raid.wijsneus.zeg.schrik": "AAAH! Wie maakt hier zo'n LAWAAI?!",
    "vadsrijk.z7raid.wijsneus.zeg.einde1": "Al dat lawaai... het kriebelt zo in mijn neus... HA... HAAA... HATSJOEEE!",
    "vadsrijk.z7raid.wijsneus.zeg.einde2": "Hihi. Hihihi! Ik... lach? Ik heb in jaren niet gelachen. Stil is helemaal niet snel. Stil is gewoon... stil.",
    "vadsrijk.z7raid.wijsneus.zeg.einde3": "Hier, neem die ring maar. De Keizer krijgt hem niet meer. Zeg tegen de radguhs dat ze weer mogen rennen, njeg!",
    # loot
    "vadsrijk.z7raid.loot.keizersring": "Je krijgt de Keizersring van de Wijsvinger! (%s van de 4 Keizersringen)",
    "vadsrijk.z7raid.loot.monocle": "%s vond Wijsneus' Monocle!",
    "item.guhs.vr_z7raid_keizersring.uitleg.1": "Viel uit de handschoen van Kanselier Wijsneus toen hij voor het eerst lachte.",
    "item.guhs.vr_z7raid_keizersring.uitleg.2": "Eén van de vier Keizersringen. Met alle vier gaat de Keizerzone open.",
    # titles
    "gui.guhs.titels.naam.z7raid_stiltebreker": "Stiltebreker",
    "gui.guhs.titels.hint.z7raid_stiltebreker": "Haal De Wijstoren uit.",
    "gui.guhs.titels.naam.z7raid_luidspreker": "Luidspreker",
    "gui.guhs.titels.hint.z7raid_luidspreker": "Haal De Wijstoren uit zonder één keer flauw te vallen.",
    # heralds, name texts, tracker
    "vadsrijk.z7raid.heraut.1": "Sssst! Welkom bij De Wijstoren, de raid van de stilte: 1 tot 10 spelers, drie verdiepingen, drie bazen.",
    "vadsrijk.z7raid.heraut.2": "Binnen hoor je bijna niks en zie je geen namen van aanvallen. Kijk naar de LAMPEN (waar het vandaan komt) en de POSTERS (wat de regel is).",
    "vadsrijk.z7raid.heraut.3": "Loop door de zuiddeur naar De Stille Wachtzaal en ga 3 tellen op de koperen startcirkel staan. Partyleider? De Party-tab kan het ook.",
    "vadsrijk.z7raid.heraut.4": "Alleen mag ook, vads: de kleppen gaan dan trager dicht en er komen minder Dempers. Weg willen? De roze boog in het westen.",
    "vadsrijk.z7raid.heraut.dicht": "(De deur is nog verzegeld voor jou. Eerst Wijsneus' verhaal in Vadswatt, njeg.)",
    "vadsrijk.z7raid.bord.poort.titel": "De Wijstoren",
    "vadsrijk.z7raid.bord.poort.1": "Raid van de stilte, 1-10 spelers",
    "vadsrijk.z7raid.bord.poort.2": "Loop naar binnen",
    "vadsrijk.z7raid.bord.cirkel.titel": "Koperen startcirkel",
    "vadsrijk.z7raid.bord.cirkel.1": "Ga met 1-10 spelers 3 tellen hier staan",
    "vadsrijk.z7raid.bord.uitgang.titel": "Uitgang: naar buiten",
    "vadsrijk.z7raid.volg.titel": "De Wijstoren (raid)",
    "vadsrijk.z7raid.volg.wat.poort": "Loop door de zuiddeur van de Wijstoren naar De Stille Wachtzaal",
    "vadsrijk.z7raid.volg.waar.poort": "De grauwe getrapte toren met de omroeptoeters in Vadswatt, de deur aan de zuidkant",
    "vadsrijk.z7raid.volg.wat.zaal": "Ga met 1-10 spelers 3 tellen op de koperen startcirkel staan",
    "vadsrijk.z7raid.volg.waar.zaal": "In De Stille Wachtzaal, onder de toren",
    "vadsrijk.z7raid.volg.extra": "1-10 spelers. Partyleider: Party-tab, \"Raid: party in de rij\".",
    "vadsrijk.npc.naam.z7raid_heraut": "Omroeper Fluisterfluit",
    "vadsrijk.npc.plek.npc.z7raid_heraut": "op de voet van de Wijstoren in Vadswatt, naast de zuiddeur",
    "vadsrijk.npc.praat.z7raid_heraut.1": "*fluistert* De Wijstoren. Een raid voor 1 tot 10 spelers. Vahoeg, maar dan zachtjes.",
    "vadsrijk.npc.praat.z7raid_heraut.2": "*fluistert* Daarbinnen hoor je niks. Kijk naar de lampjes en lees de posters, njeg.",
    "vadsrijk.npc.praat.z7raid_heraut.3": "*fluistert* Ik zou best eens hard willen toeteren. Maar ja. Regels.",
    "vadsrijk.npc.naam.z7raid_zaalwachter": "Suppoost Sssst",
    "vadsrijk.npc.plek.npc.z7raid_zaalwachter": "in De Stille Wachtzaal onder De Wijstoren, naast de koperen startcirkel",
    "vadsrijk.npc.praat.z7raid_zaalwachter.1": "Sssst. De koperen cirkel is de start: 1 tot 10 spelers, 3 tellen stilstaan.",
    "vadsrijk.npc.praat.z7raid_zaalwachter.2": "Bezet? Dan kom je op de cirkel in de rij. Ik fluister het als je aan de beurt bent.",
    "vadsrijk.npc.praat.z7raid_zaalwachter.3": "Naar buiten? Door de roze boog in het westen. Zachtjes graag.",
    "vadsrijk.npc.optie.rol.z7raid_heraut": "Hoe werkt de Wijstoren?",
}
TIPS = {
    "posterwand": "Raid-tip: geen namen, geen geluid. LEES DE POSTERS: daar staat de regel van zijn volgende aanval (niet springen, niet rennen, in de rij, afstand houden). Lopen posters naar de zuil? Hou ze tegen!",
    "omroep": "Raid-tip: een paarse straal van een toeter = die speler is gedempt. Zet die toeter uit met rechtsklik. Volle uitzending: ga naast de stoomkleppen staan tot ze dicht zijn.",
    "wijsneus": "Raid-tip: gaan de lampen aan één kant uit? Daar wijst hij: die plek wordt grijs en stil. Blijf eruit. Op het eind: blaas allemaal tegelijk op de lawaaitoeters!",
    "plakposter": "Een poster van de muur: hou hem tegen voor hij zich terugplakt.",
    "dempertje": "Een Dempertje: één mep en je hoort even niks.",
}
RAID_TIP = "Raid: iedereen doet schade, rollen zijn vrij. Flauwgevallen? Je wordt wakker op de overloop van deze verdieping. Valt de hele groep, dan begint de verdieping opnieuw."
FASES = {"posterwand": {2: "De posters laten los"}, "omroep": {2: "Volle uitzending", 3: "Nog een volle uitzending"},
         "wijsneus": {2: "Jij! Stil!", 3: "Lawaai!"}}
SET = {"galmkoper_hoed": ("hoofd", "Galmkoperen hoge hoed"),
       "galmkoper_vest": ("borst", "Galmkoperen vest"),
       "galmkoper_broek": ("benen", "Galmkoperen kleppenbroek"),
       "galmkoper_laarzen": ("voeten", "Galmkoperen stoomlaarzen")}
SET_EFFECT = "Galmkoper-set: 2 stuks = +17 Verdediging en +170 Vads; 4 stuks = Schade tegen bazen +10%"
WAPENS = {"galmzwaard": ("Galmzwaard", "Zwaard (Ridder) uit De Wijstoren", "Elke klap klinkt als een kerkklok. Stil? Nooit meer."),
          "omroepboog": ("Omroepboog", "Boog (Jager) uit De Wijstoren", "De pijlen fluiten een deuntje van Muzikant Mo."),
          "stemvorkstaf": ("Stemvorkstaf", "Staf (Magier) uit De Wijstoren", "Tik hem aan en hij zingt een zuivere A. Vahoeg!")}


def teksten():
    t = dict(TEKSTEN)
    for k, nl in ENTITEITEN.items():
        t[f"entity.guhs.{k}"] = nl
    for b, (nl, onder) in BAZEN.items():
        t[f"vadsrijk.z7raid.{b}"] = nl
        t[f"vadsrijk.z7raid.{b}.onder"] = onder
    for b, tip in TIPS.items():
        t[f"vadsrijk.z7raid.tip.{b}"] = tip
        t[f"vadsrijk.z3bazen.tip.{b}"] = RAID_TIP
    for b, f in FASES.items():
        for n, regel in f.items():
            t[f"vadsrijk.kern.beleving.fase.vr_z7_baas_{b}.{n}"] = f"Fase {n}: {regel}"
    for k, v in REGELS.items():
        t[f"vadsrijk.z7raid.regel.{k}"] = v
    for i, v in enumerate(RUST):
        t[f"vadsrijk.z7raid.regel.rust.{i}"] = v
    for k, (_slot, nl) in SET.items():
        t[f"item.guhs.vr_z7raid_{k}"] = nl
        t[f"vadsrijk.loot.z7raid_{k}"] = nl
        t[f"vadsrijk.loot.z7raid_{k}.flavour.0"] = "\"Gepoetst koper dat galmt bij elke stap. Wijsneus heeft er een hekel aan.\""
        t[f"vadsrijk.bazen.effect.z7raid_{k}"] = SET_EFFECT
    for k, (nl, effect, fl) in WAPENS.items():
        t[f"item.guhs.vr_z7raid_{k}"] = nl
        t[f"vadsrijk.loot.z7raid_{k}"] = nl
        t[f"vadsrijk.loot.z7raid_{k}.flavour.0"] = f"\"{fl}\""
        t[f"vadsrijk.bazen.effect.z7raid_{k}"] = effect
    t["item.guhs.vr_z7raid_monocle"] = "Wijsneus' Monocle"
    t["vadsrijk.loot.z7raid_monocle"] = "Wijsneus' Monocle"
    t["vadsrijk.loot.z7raid_monocle.flavour.0"] = "\"Hiermee zag hij alles wat niet mocht. Nu zie jij alles wat wel mag.\""
    t["vadsrijk.bazen.effect.z7raid_monocle"] = "Guhddelijke ketting uit De Wijstoren"
    t["item.guhs.vr_z7raid_toeterreplica"] = "Toeterreplica (gildetrofee)"
    t["item.guhs.vr_z7raid_keizersring"] = "Keizersring van de Wijsvinger"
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
        assert n in anims, f"{naam}: missing anim {n}"


def _alpha(img):
    a = np.asarray(img).copy()
    zwart = a[..., :3].sum(axis=2) < 12
    a[zwart, 3] = 0
    return Image.fromarray(a)


VFX = ["vfx_windup", "vfx_treffer", "vfx_geraakt", "vfx_fase", "vfx_woede", "vfx_juich"]


def _vfx_anims(m, anims):
    from features import vadsrijk_t_vfx as tv
    out = dict(anims)
    out.update(tv.generiek({b["name"] for b in m.bones}))
    for v in VFX:
        assert v in out, f"{m.naam if hasattr(m, 'naam') else '?'}: no {v}"
    return out


def _gezicht_mood(m, mood):
    oud = []
    for reg in m.regios:
        if reg["gezicht"]:
            oud.append((reg, dict(reg["gezicht"])))
            reg["gezicht"] = dict(reg["gezicht"], mood=mood)
    return oud


def _herstel(oud):
    for reg, g in oud:
        reg["gezicht"] = g


def _item(a, w, item, tex, img, handheld=False):
    pad = os.path.join(a, "textures", "item", *tex.split("/")) + ".png"
    if not hasattr(img, "save"):
        os.makedirs(os.path.dirname(pad), exist_ok=True)
        img.png(pad)
    else:
        vw._png(pad, img)
    parent = "minecraft:item/handheld" if handheld else "minecraft:item/generated"
    w(os.path.join(a, "items", item + ".json"), {"model": {"type": "minecraft:model", "model": "guhs:item/" + item}})
    w(os.path.join(a, "models", "item", item + ".json"), {"parent": parent, "textures": {"layer0": "guhs:item/" + tex}})


def _stemvork(d):
    d.lijn(9, 1, 9, 7, (230, 230, 240))
    d.lijn(13, 1, 13, 7, (230, 230, 240))
    d.lijn(9, 7, 13, 7, (200, 200, 214))
    d.px(11, 4, (255, 150, 210))


def keizersring_icoon():
    im = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(im)
    d.ellipse((2, 5, 13, 15), outline=(120, 80, 30, 255), width=3)
    d.ellipse((2, 5, 13, 15), outline=(250, 206, 90, 255), width=2)
    d.rectangle((5, 1, 10, 6), fill=(250, 250, 252, 255), outline=(150, 150, 166, 255))   # a tiny white glove
    d.line((7, 0, 7, 2), fill=(250, 250, 252, 255))
    im.putpixel((8, 3), (255, 140, 210, 255))
    return im


def assets(a, w=vw._schrijf_json):
    geo = os.path.join(a, "geckolib", "models", "entity")
    ani = os.path.join(a, "geckolib", "animations", "entity")
    td = os.path.join(a, "textures", *SUB.split("/"))
    n = 0

    def schrijf_model(mid, m, anims, nodig, vfx=False):
        nonlocal n
        anims = _vfx_anims(m, anims) if vfx else anims
        controleer(mid, m, anims, nodig + (VFX if vfx else []))
        w(os.path.join(geo, mid + ".geo.json"), m.geo())
        w(os.path.join(ani, mid + ".animation.json"), anim_bestand(anims))
        n += 1

    # the two automatons (zone-1 painter, boos / blij)
    for naam, maak, nodig, seed in (("posterwand", m_posterwand, ["idle", "walk", "klap", "plak", "schud", "roep"], 7100),
                                    ("omroep", m_omroep, ["idle", "walk", "toeter", "golf", "stamp", "kook"], 7200)):
        with _v2():
            m, an, pal, glow = maak()
        schrijf_model("vr_z7_baas_" + naam, m, an, nodig, vfx=True)
        vw._png(os.path.join(td, naam + ".png"), vw.schilder(m, pal, "boos", seed, False))
        oud = _gezicht_mood(m, "blij")
        vw._png(os.path.join(td, naam + "_blij.png"), vw.schilder(m, pal, "blij", seed, False))
        _herstel(oud)
        g = _alpha(vw.gloed(m, glow, seed + 1))
        vw._png(os.path.join(td, naam + "_glowmask.png"), g)
        vw._png(os.path.join(td, naam + "_blij_glowmask.png"), g)
    # Wijsneus (a Mika)
    with _v2():
        m, an, pal, glow = m_wijsneus()
    schrijf_model("vr_z7_baas_wijsneus", m, an, ["idle", "walk", "wijs", "prik", "bevel", "schrik", "nies", "lach"], vfx=True)
    vw._png(os.path.join(td, "wijsneus.png"), z2.schilder(m, pal, 7300))
    oud = _gezicht_mood(m, "blij")
    vw._png(os.path.join(td, "wijsneus_blij.png"), z2.schilder(m, pal, 7300))
    _herstel(oud)
    gm = _alpha(z2.schilder(m, pal, 7301, glow, glow=True))
    vw._png(os.path.join(td, "wijsneus_glowmask.png"), gm)
    vw._png(os.path.join(td, "wijsneus_blij_glowmask.png"), gm)
    # the adds (they have the boss "vfx" controller too)
    with _v2():
        m, an, pal, _g = m_poster()
    schrijf_model("vr_z7raid_poster", m, an, ["idle", "walk", "klap"], vfx=True)
    vw._png(os.path.join(td, "poster.png"), vw.schilder(m, pal, "boos", 7400, False))
    with _v2():
        m, an, pal, _g = m_demper()
    schrijf_model("vr_z7raid_demper", m, an, ["idle", "walk", "mep"], vfx=True)
    vw._png(os.path.join(td, "demper.png"), z2.schilder(m, pal, 7410))
    # the objects
    with _v2():
        m, an, pal, pal_aan, pal_lawaai = m_toeter()
    schrijf_model("vr_z7raid_toeter", m, an, ["idle"] + DOEL_ANIMS)
    for suf, p, gl in (("", pal, {"binnen": (20, 18, 20)}), ("_aan", pal_aan, {"binnen": (150, 110, 220)}), ("_lawaai", pal_lawaai, {"binnen": (255, 130, 210)})):
        vw._png(os.path.join(td, "toeter" + suf + ".png"), vw.schilder(m, p, "blij", 7500, False))
        vw._png(os.path.join(td, "toeter" + suf + "_glowmask.png"), _alpha(vw.gloed(m, gl, 7501)))
    with _v2():
        m, an, pal, pal_dicht = m_klep()
    schrijf_model("vr_z7raid_klep", m, an, ["idle"] + DOEL_ANIMS)
    for suf, p in (("", pal), ("_dicht", pal_dicht)):
        vw._png(os.path.join(td, "klep" + suf + ".png"), vw.schilder(m, p, "blij", 7510, False))
        vw._png(os.path.join(td, "klep" + suf + "_glowmask.png"), _alpha(vw.gloed(m, {"meter": (110, 100, 80)}, 7511)))
    with _v2():
        m, an, pal, _g = m_plakpak()
    schrijf_model("vr_z7raid_plakpak", m, an, ["idle"] + DOEL_ANIMS)
    vw._png(os.path.join(td, "plakpak.png"), vw.schilder(m, pal, "o", 7520, False))
    # items
    for i, (k, (slot, _nl)) in enumerate(SET.items()):
        _item(a, w, "vr_z7raid_" + k, f"{SUB}/{k}", vw.icoon(slot, (214, 128, 74), (240, 196, 96), None, 7600 + i))
    _item(a, w, "vr_z7raid_galmzwaard", f"{SUB}/galmzwaard", zwaard((240, 196, 96), (214, 128, 74)), handheld=True)
    _item(a, w, "vr_z7raid_omroepboog", f"{SUB}/omroepboog", boog((150, 84, 52), (240, 196, 96)), handheld=True)
    _item(a, w, "vr_z7raid_stemvorkstaf", f"{SUB}/stemvorkstaf", staf(_stemvork), handheld=True)
    _item(a, w, "vr_z7raid_monocle", f"{SUB}/monocle", z2.sieraad_icoon("ketting", (250, 210, 90), (220, 240, 255), 7610))
    _item(a, w, "vr_z7raid_toeterreplica", f"{SUB}/toeterreplica", z3.trofee_icoon((214, 128, 74), 7611))
    _item(a, w, "vr_z7raid_keizersring", f"{SUB}/keizersring", keizersring_icoon())
    return n


def uiterlijken(a, w=vw._schrijf_json):
    """The worn look of the Galmkoper set: the vanilla gold layers tinted copper with brass glints."""
    uid = "vr_z7raid_galmkoper"
    w(os.path.join(a, "equipment", uid + ".json"), {"layers": {"humanoid": [{"texture": "guhs:" + uid}], "humanoid_leggings": [{"texture": "guhs:" + uid}]}})
    jar = os.path.join("build", "moddev", "artifacts", "minecraft-patched-26.1.2.112.jar")
    if not os.path.exists(jar):
        print("vadsrijk_u_z7raid: no minecraft jar in build/ (run a gradle build first): worn look textures skipped")
        return
    with zipfile.ZipFile(jar) as z:
        for laag in ("humanoid", "humanoid_leggings"):
            img = Image.open(BytesIO(z.read(f"assets/minecraft/textures/entity/equipment/{laag}/gold.png"))).convert("RGBA")
            px = img.load()
            for y in range(img.height):
                for x in range(img.width):
                    r, g, b, al = px[x, y]
                    l = min(1.0, (0.3 * r + 0.59 * g + 0.11 * b) / 255 * 1.2)
                    k = (226, 136, 80) if (x + y) % 7 else (250, 210, 110)
                    px[x, y] = (int(k[0] * l), int(k[1] * l), int(k[2] * l), al)
            doel = os.path.join(a, "textures", "entity", "equipment", laag, uid + ".png")
            os.makedirs(os.path.dirname(doel), exist_ok=True)
            img.save(doel)


def build(h):
    assets(h.A, h.w)
    uiterlijken(h.A, h.w)
    for k, nl in teksten().items():
        h.lang(k, nl, nl)   # (en_us gets the same Dutch text)


def _direct():
    a = os.path.join("src", "main", "resources", "assets", "guhs")
    n = assets(a)
    uiterlijken(a)
    t = teksten()
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(a, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            data = json.load(f)
        data.update(t)
        vw._schrijf_json(p, data)
    print(f"vadsrijk_u_z7raid: {n} models, {len(t)} texts")


if __name__ == "__main__":
    _direct()
