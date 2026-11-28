"""
1.11 "Het Vadsrijk", zone 7 "Vadswatt": the combat slice Z7-WEZENS (VASTELAND_REVAMP Ronde 7/12/18, guhs_vw_tools/Z7_IDS.md).
Java: feature/vadsrijk/zone7/wezens.

Everything generated (no hand-made art), on the zone-1/2/4/6 helpers and t-models' kit v2, copper/brass/pink-glow steampunk:
  * 14 creature models + animations (assets/guhs/geckolib/{models,animations}/entity/vadsrijk/zone7/wezens/):
      Dempers  demper, demper_toeteraar, demper_rookguh, demper_posterplakker (Wijsneus' Mika's: ear warmers, a damper on a stick)
      Vonken   vonkje, vonkwezen, spoelvonk, kopervonk (round sparks with a guh face)
      Automaten automaat_poetser, automaat_bezorger, automaat_oogster, automaat_boor, automaat_wachter, stoomkever (wind-up copper)
    per creature <naam>.png (automatons: dull and grumpy), <naam>_blij.png (shiny, happy), _gloed (pink vadskracht), _elite.
  * the field bosses (geckolib/.../entity/vr_z7_baas_*): stoomwals, vonkenkoningin (+ _blij, + _glowmask) with the six vfx_*
    animations merged in here (vadsrijk_t_vfx.generiek: a boss without them crashes the client); objects stelklep (bone wiel),
    teslaspoel (+ "_uit" textures for turned / grounded) in textures/vadsrijk/zone7/bazen/.
  * the 8 pets (huisdier_<id>: tandwielslakje, koperen_uiltje, opwindmuisje, stoomkikker, dakduif, roetkatje, kanaaleend,
    schoorsteenrat) + huisdier.animation.json (root only); the Tandwielslakje at home uses the same model.
  * gear icons (4 sets, 5 jewellery, 6 weapons, 2 crystals, 6 named boss items, 2 trophies, Opwindveertje, Opwindsleuteltje), the
    worn armour looks, and all texts: Dutch in nl_nl AND en_us (zone-7 rule).

Standalone (from the project root): PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_u_z7wezens.py
"""
import json
import os
import sys

import numpy as np
from PIL import Image

try:
    from features import vadsrijk_wezens as vw
    from features import vadsrijk_z2_wezens as z2
    from features import vadsrijk_z3_wezens as z3
    from features import vadsrijk_t_z4wezens as z4
    from features import vadsrijk_t_vfx as vfx
    from features.vadsrijk_economie import Doek, zwaard, boog, staf
    from features.vadsrijk_z2_systemen import kristal, kruisboog
    from features.vadsrijk_z3_systemen import knots
except ImportError:                                   # (run as a script from the project root)
    sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
    from features import vadsrijk_wezens as vw
    from features import vadsrijk_z2_wezens as z2
    from features import vadsrijk_z3_wezens as z3
    from features import vadsrijk_t_z4wezens as z4
    from features import vadsrijk_t_vfx as vfx
    from features.vadsrijk_economie import Doek, zwaard, boog, staf
    from features.vadsrijk_z2_systemen import kristal, kruisboog
    from features.vadsrijk_z3_systemen import knots

Model, kf, anim, anim_bestand = vw.Model, vw.kf, vw.anim, vw.anim_bestand
samen, adem, een, stil = z2.samen, z2.adem, z2.een, z2.stil
bob, draai, hup, rond = z4.bob, z4.draai, z4.hup, z4.rond
SUB = "vadsrijk/zone7/wezens"
BSUB = "vadsrijk/zone7/bazen"

# the Vadswatt palette
KOPER = ((214, 132, 80), "glans", None)
KOPER_DONKER = ((170, 96, 58), None, None)
VERWEERD = ((112, 190, 160), "plekjes", (150, 214, 186))
MESSING = ((230, 188, 96), "glans", None)
HOUT = ((104, 70, 48), None, None)
ROZE_GLOED = ((255, 120, 206), "glans", None)
GLAS = ((200, 236, 250), "glans", None)
ROET = ((62, 56, 64), None, None)
WIT = ((246, 240, 236), None, None)
OOG_ROZE = (255, 110, 200)


def lk(a, t=0.5, as_=0):
    v = lambda s: tuple(s if j == as_ else 0 for j in range(3))
    return {"rotation": kf([(0, v(a)), (t / 2, v(-a)), (t, v(a))])}


def tandwiel(m, bone, rol, cx, cy, cz, r, dik=1.0, as_="z", tanden=8):
    """A gear: a square disc + teeth round it. as_ = the axle ("z": the gear faces you, "x": side-on, "y": lying flat)."""
    import math
    if as_ == "z":
        m.cube(bone, rol, (cx - r, cy - r, cz - dik / 2), (2 * r, 2 * r, dik))
    elif as_ == "x":
        m.cube(bone, rol, (cx - dik / 2, cy - r, cz - r), (dik, 2 * r, 2 * r))
    else:
        m.cube(bone, rol, (cx - r, cy - dik / 2, cz - r), (2 * r, dik, 2 * r))
    t = max(0.8, r * 0.35)
    for i in range(tanden):
        a = i * 360.0 / tanden
        ar = math.radians(a)
        x, y = math.cos(ar) * (r + t / 2), math.sin(ar) * (r + t / 2)
        if as_ == "z":
            m.cube(bone, rol, (cx + x - t / 2, cy + y - t / 2, cz - dik / 2), (t, t, dik), rot=(0, 0, a), pivot=(cx + x, cy + y, cz), rond=0)
        elif as_ == "x":
            m.cube(bone, rol, (cx - dik / 2, cy + y - t / 2, cz + x - t / 2), (dik, t, t), rot=(a, 0, 0), pivot=(cx, cy + y, cz + x), rond=0)
        else:
            m.cube(bone, rol, (cx + x - t / 2, cy - dik / 2, cz + y - t / 2), (t, dik, t), rot=(0, a, 0), pivot=(cx + x, cy, cz + y), rond=0)


def opwindsleutel(m, ouder, x, y, z, naam="sleutel"):
    """The crooked wind-up key on an automaton's back (bone `naam`, turns round z)."""
    m.bone(naam, ouder, (x, y, z))
    m.cube(naam, "messing", (x - 0.4, y - 0.4, z), (0.8, 0.8, 2.4))
    m.cube(naam, "messing", (x - 2.2, y - 0.5, z + 2.2), (4.4, 1.0, 0.8))
    m.cube(naam, "messing", (x - 2.2, y - 1.6, z + 2.2), (1.2, 3.2, 0.8))
    m.cube(naam, "messing", (x + 1.0, y - 1.6, z + 2.2), (1.2, 3.2, 0.8))
    return {naam: {"rotation": kf([(0, (0, 0, 0)), (1.0, (0, 0, -180)), (2.0, (0, 0, -360))])}}


def schoorsteen(m, bone, x, y, z, w=2.0, h=3.0):
    m.cube(bone, "messing", (x - w / 2, y, z - w / 2), (w, h, w))
    m.cube(bone, "messing", (x - w / 2 - 0.4, y + h, z - w / 2 - 0.4), (w + 0.8, 0.8, w + 0.8))


# =====================================================================================================================
# De Dempers: Mika's in grey uniforms, ear warmers, a brass STIL badge, a damper on a stick (front = -z)
# =====================================================================================================================
def demper_basis(naam):
    m = Model(naam, px=4, breedte=128, bounds=(3, 3, 1))
    m.bone("root")
    for kant, sx in (("l", -1), ("r", 1)):
        b = "been_" + kant
        m.bone(b, "root", (sx * 2, 9, 0))
        m.cube(b, "broek", (sx * 2 - 1.5, 2, -1.5), (3, 7, 3))
        m.cube(b, "laars", (sx * 2 - 1.8, 0, -2.3), (3.6, 2.5, 4))
    m.bone("lijf", "root", (0, 9, 0))
    m.cube("lijf", "vacht", (-3.5, 9, -2.2), (7, 9, 4.4))
    m.cube("lijf", "jas", (-3.8, 10, -2.5), (7.6, 7.5, 5))
    m.cube("lijf", "insigne", (-1.4, 14.2, -2.8), (2.8, 1.6, 0.4))
    m.cube("lijf", "messing", (-3.9, 10.6, -2.7), (7.8, 0.8, 5.4))
    m.bone("staart", "lijf", (0, 10, 2.2), (-40, 0, 0))
    m.cube("staart", "vacht", (-0.6, 9.5, 2.2), (1.2, 1.2, 9))
    m.bone("kop", "lijf", (0, 18, 0))
    m.cube("kop", "vacht", (-4.5, 18, -4.5), (9, 8, 8), gezicht={"mood": "mika", "ey": 0.5})
    m.cube("kop", "snuit", (-2, 18.5, -5.3), (4, 2.5, 1))
    for sx in (-1, 1):
        m.cube("kop", "vacht", (sx * 3.3 - 1.7, 25, -1.5), (3.4, 3.4, 1.2))
        m.cube("kop", "oor", (sx * 3.3 - 1.1, 25.5, -1.7), (2.2, 2.2, 0.4))
        # the ear warmers: big fluffy grey muffs over the cheeks + a band over the head
        m.cube("kop", "warmer", (sx * 5.0 - 1.6, 19.6, -2.2), (3.2, 4.4, 4.4))
    m.cube("kop", "band", (-5.0, 26.0, -0.8), (10, 1.0, 1.6))
    m.cube("kop", "pet", (-4.8, 25.6, -4.8), (9.6, 1.6, 8.6))
    m.cube("kop", "pet", (-4.0, 25.6, -6.6), (8, 0.6, 2.0))
    for kant, sx in (("l", -1), ("r", 1)):
        b = "arm_" + kant
        m.bone(b, "lijf", (sx * 4.5, 17, 0))
        ox = -6 if sx < 0 else 3.5
        m.cube(b, "jas", (ox, 9.5, -1.2), (2.5, 8, 2.5))
        m.cube(b, "poot", (ox, 8.5, -1.3), (2.5, 1.5, 2.6))
    m.bone("wapen", "arm_r", (4.7, 9.5, 0))
    a = {
        "idle": anim(2.0, samen(adem("lijf", 2.0, 1.02), {"staart": {"rotation": kf([(0, (-40, -15, 0)), (1, (-40, 15, 0)), (2, (-40, -15, 0))])}})),
        "loop": anim(0.6, {"been_l": lk(30, 0.6), "been_r": lk(-30, 0.6), "arm_l": lk(-25, 0.6),
                           "staart": {"rotation": kf([(0, (-30, -20, 0)), (0.3, (-30, 20, 0)), (0.6, (-30, -20, 0))])}}),
        "aanval": een(0.5, {"arm_r": {"rotation": kf([(0, (0, 0, 0)), (0.2, (-100, 0, 0)), (0.35, (30, 0, 0)), (0.5, (0, 0, 0))])}}),
        "klap": een(0.6, {"arm_r": {"rotation": kf([(0, (0, 0, 0)), (0.25, (-160, 0, 0)), (0.4, (20, 0, 0)), (0.6, (0, 0, 0))])},
                          "kop": {"rotation": kf([(0, (0, 0, 0)), (0.4, (10, 0, 0)), (0.6, (0, 0, 0))])}}),
        "spuug": een(0.5, {"arm_r": {"rotation": kf([(0, (-80, 0, 0)), (0.15, (-60, 0, 0)), (0.5, (0, 0, 0))])},
                           "wapen": {"scale": kf([(0, (1, 1, 1)), (0.15, (1.2, 1.2, 1.2)), (0.5, (1, 1, 1))])}}),
        "uithaal": een(0.5, {"arm_r": {"rotation": kf([(0, (0, 0, 0)), (0.2, (-130, 0, -20)), (0.35, (-40, 0, 20)), (0.5, (0, 0, 0))])},
                             "arm_l": {"rotation": kf([(0, (0, 0, 0)), (0.2, (-90, 0, 0)), (0.5, (0, 0, 0))])}}),
        "blij": anim(1.0, stil()),
    }
    return m, a


def demper_pal(jas, **extra):
    p = {"vacht": ((206, 146, 166), "plekjes", (190, 132, 152)), "snuit": ((232, 172, 188), None, None), "oor": ((238, 148, 168), None, None),
         "poot": ((238, 168, 184), None, None), "jas": jas, "broek": ((84, 84, 96), None, None), "laars": ((48, 40, 36), None, None),
         "warmer": ((196, 196, 206), "plekjes", (226, 226, 234)), "band": ((150, 150, 160), None, None), "pet": ((96, 96, 110), None, None),
         "insigne": MESSING, "messing": MESSING, "steel": HOUT, "demper": ((214, 214, 222), "plekjes", (236, 236, 240))}
    p.update(extra)
    return p


def m_demper():
    m, a = demper_basis("demper")
    m.cube("wapen", "steel", (4.1, 9, -0.6), (1.2, 14, 1.2), rot=(-60, 0, 0), pivot=(4.7, 9.5, 0))
    m.cube("wapen", "demper", (2.4, 21, -6.5), (4.6, 4.6, 4.6), rot=(-60, 0, 0), pivot=(4.7, 9.5, 0))
    return m, a, demper_pal(((120, 120, 136), "strepen", (104, 104, 120))), {"insigne": (120, 100, 40)}


def m_demper_toeteraar():
    m, a = demper_basis("demper_toeteraar")
    # an upside-down horn that sucks sound in
    m.cube("wapen", "messing", (4.1, 8.5, -1.2), (1.2, 1.2, 4))
    m.cube("wapen", "toeter", (3.3, 7.7, -5.6), (2.8, 2.8, 2.4))
    m.cube("wapen", "toeter", (2.5, 6.9, -8.4), (4.4, 4.4, 2.8))
    m.cube("wapen", "binnen", (3.0, 7.4, -8.8), (3.4, 3.4, 0.4))
    return m, a, demper_pal(((110, 112, 132), "strepen", (130, 132, 150)), toeter=MESSING, binnen=((60, 40, 50), None, None)), \
        {"insigne": (120, 100, 40), "binnen": (90, 40, 120)}


def m_demper_rookguh():
    m, a = demper_basis("demper_rookguh")
    # a chimney-sweep's brush + a top hat, soot everywhere
    m.cube("kop", "hoed", (-3.4, 27.0, -3.4), (6.8, 5.5, 6.8))
    m.cube("kop", "hoed", (-4.8, 26.8, -4.8), (9.6, 0.8, 9.6))
    m.cube("wapen", "steel", (4.1, 9, -0.6), (1.2, 15, 1.2), rot=(-60, 0, 0), pivot=(4.7, 9.5, 0))
    m.cube("wapen", "borstel", (2.2, 22.5, -6.8), (5, 1.5, 5), rot=(-60, 0, 0), pivot=(4.7, 9.5, 0))
    m.cube("lijf", "roetbom", (2.6, 11, -3.4), (2.2, 2.2, 2.2))
    return m, a, demper_pal(ROET, hoed=((40, 36, 44), None, None), borstel=((30, 28, 34), "strepen", (70, 66, 74)),
                            roetbom=((40, 40, 46), "glans", None)), {"insigne": (120, 100, 40)}


def m_demper_posterplakker():
    m, a = demper_basis("demper_posterplakker")
    # a paste brush and a roll of grey posters on the back
    m.cube("wapen", "steel", (4.1, 9, -0.6), (1.2, 10, 1.2), rot=(-60, 0, 0), pivot=(4.7, 9.5, 0))
    m.cube("wapen", "kwast", (3.2, 17.5, -5.2), (3, 3, 2), rot=(-60, 0, 0), pivot=(4.7, 9.5, 0))
    m.cube("lijf", "posterrol", (-4.5, 15.5, 2.4), (9, 2.6, 2.6))
    m.cube("lijf", "poster", (-2.5, 9.8, -2.95), (5, 4, 0.3))
    return m, a, demper_pal(((128, 120, 140), "strepen", (148, 140, 160)), kwast=((236, 232, 220), "plekjes", (200, 196, 186)),
                            posterrol=((176, 176, 186), "strepen", (150, 150, 160)), poster=((206, 206, 214), "plekjes", (90, 90, 100))), \
        {"insigne": (120, 100, 40)}


# =====================================================================================================================
# De Vonkwezens: round sparks with a guh face (pink-white; the Kopervonk copper-green)
# =====================================================================================================================
def vonk_stralen(m, bone, cy, r, n=6, rol="straal", lengte=2.5):
    for i in range(n):
        h = i * 360.0 / n
        m.cube(bone, rol, (-0.5, cy + r - 0.3, -0.5), (1, lengte, 1), rot=(0, 0, h), pivot=(0, cy, 0), rond=0)


def m_vonkje():
    m = Model("vonkje", px=4, breedte=64, bounds=(1, 1, 0.4))
    m.bone("root")
    m.bone("lijf", "root", (0, 4, 0))
    m.cube("lijf", "vonk", (-2.5, 1.5, -2.5), (5, 5, 5), gezicht={"mood": "blij", "ey": 0.45})
    m.bone("stralen", "lijf", (0, 4, 0))
    vonk_stralen(m, "stralen", 4, 2.5, 6, lengte=2)
    a = {
        "idle": anim(0.8, samen(bob("lijf", 0.8, 0.6), {"stralen": {"rotation": kf([(0, (0, 0, 0)), (0.8, (0, 0, 60))])}})),
        "loop": anim(0.5, samen(bob("lijf", 0.5, 0.8), {"stralen": {"rotation": kf([(0, (0, 0, 0)), (0.5, (0, 0, 60))])}})),
        "aanval": een(0.3, {"lijf": {"scale": kf([(0, (1, 1, 1)), (0.12, (1.4, 1.4, 1.4)), (0.3, (1, 1, 1))])}}),
        "blij": anim(0.5, hup("root", 0.5, 2)),
    }
    pal = {"vonk": ((255, 196, 236), "glans", None), "straal": ((255, 240, 250), None, None)}
    return m, a, pal, {"vonk": (255, 120, 210), "straal": (255, 220, 245)}


def m_vonkwezen():
    m = Model("vonkwezen", px=4, breedte=96, bounds=(1.4, 1.4, 0.5))
    m.bone("root")
    m.bone("lijf", "root", (0, 7, 0))
    m.cube("lijf", "vonk", (-4, 3, -4), (8, 8, 8), gezicht={"mood": "blij", "ey": 0.45})
    m.cube("lijf", "kern", (-2.5, 4.5, -2.5), (5, 5, 5), inflate=0.2)
    m.bone("stralen", "lijf", (0, 7, 0))
    vonk_stralen(m, "stralen", 7, 4, 8, lengte=3)
    for kant, sx in (("l", -1), ("r", 1)):
        b = "arm_" + kant
        m.bone(b, "lijf", (sx * 4, 6, 0))
        m.cube(b, "straal", (sx * 4 + (0 if sx > 0 else -3), 5.5, -0.5), (3, 1, 1))
    a = {
        "idle": anim(1.4, samen(bob("lijf", 1.4, 0.8), {"stralen": {"rotation": kf([(0, (0, 0, 0)), (1.4, (0, 0, 45))])}})),
        "loop": anim(0.8, samen(bob("lijf", 0.8, 1.0), {"stralen": {"rotation": kf([(0, (0, 0, 0)), (0.8, (0, 0, 45))])}})),
        "speciaal": een(0.6, {"lijf": {"scale": kf([(0, (1, 1, 1)), (0.25, (1.3, 1.3, 1.3)), (0.6, (1, 1, 1))])},
                              "arm_r": {"rotation": kf([(0, (0, 0, 0)), (0.25, (0, 70, 0)), (0.6, (0, 0, 0))])}}),
        "aanval": een(0.4, {"lijf": {"rotation": kf([(0, (0, 0, 0)), (0.2, (-20, 0, 0)), (0.4, (0, 0, 0))])}}),
        "blij": anim(0.6, hup("root", 0.6, 3)),
    }
    pal = {"vonk": ((255, 170, 226), "glans", None), "kern": ((255, 250, 252), None, None), "straal": ((255, 236, 248), None, None)}
    return m, a, pal, {"vonk": (255, 100, 200), "kern": (255, 236, 250), "straal": (255, 210, 240)}


def m_spoelvonk():
    m = Model("spoelvonk", px=4, breedte=96, bounds=(1.2, 1.6, 0.5))
    m.bone("root")
    m.bone("lijf", "root", (0, 0, 0))
    # a little copper coil: a stack of rings round a pink core, a spark-ball head on top
    m.cube("lijf", "koper", (-3.5, 0, -3.5), (7, 1.5, 7))
    for i in range(4):
        y = 1.5 + i * 2.2
        m.cube("lijf", "wikkel", (-2.8, y, -2.8), (5.6, 1.4, 5.6))
        m.cube("lijf", "kern", (-1.6, y + 1.2, -1.6), (3.2, 1.0, 3.2))
    m.bone("kop", "lijf", (0, 11, 0))
    m.cube("kop", "vonk", (-3, 10.5, -3), (6, 6, 6), gezicht={"mood": "blij", "ey": 0.45})
    m.bone("stralen", "kop", (0, 13.5, 0))
    vonk_stralen(m, "stralen", 13.5, 3, 6, lengte=2)
    a = {
        "idle": anim(1.2, samen(adem("lijf", 1.2, 1.03), {"stralen": {"rotation": kf([(0, (0, 0, 0)), (1.2, (0, 0, 60))])}})),
        "hop": anim(0.5, samen(hup("root", 0.5, 2.5), {"lijf": {"scale": kf([(0, (1, 1, 1)), (0.1, (1.1, 0.85, 1.1)), (0.5, (1, 1, 1))])}})),
        "speciaal": een(0.8, {"lijf": {"scale": kf([(0, (1, 1, 1)), (0.4, (1.15, 0.8, 1.15)), (0.55, (0.95, 1.2, 0.95)), (0.8, (1, 1, 1))])}}),
        "blij": anim(0.6, hup("root", 0.6, 2.5)),
    }
    pal = {"koper": KOPER, "wikkel": ((206, 120, 70), "strepen", (232, 150, 96)), "kern": ROZE_GLOED, "vonk": ((255, 186, 232), "glans", None),
           "straal": ((255, 236, 248), None, None)}
    return m, a, pal, {"kern": (255, 100, 200), "vonk": (255, 120, 210), "straal": (255, 210, 240)}


def m_kopervonk():
    m = Model("kopervonk", px=4, breedte=96, bounds=(1.2, 1, 0.5))
    m.bone("root")
    m.bone("lijf", "root", (0, 3, 0))
    m.cube("lijf", "vonk", (-3.5, 0.5, -3.5), (7, 6, 7), gezicht={"mood": "blij", "ey": 0.48})
    m.cube("lijf", "erts", (-2, 6.5, -1.5), (2, 2, 2), rot=(20, 30, 10), pivot=(-1, 7.5, -0.5))
    m.cube("lijf", "erts", (1, 6.3, 0.5), (2.2, 2.4, 2.2), rot=(-15, 20, -10), pivot=(2, 7.5, 1.5))
    m.cube("lijf", "erts", (-3.8, 3, 1.5), (1.8, 1.8, 1.8), rot=(10, 0, 25), pivot=(-3, 4, 2.5))
    for i, (x, z) in enumerate(((-2.5, -2.5), (2.5, -2.5), (-2.5, 2.5), (2.5, 2.5))):
        b = f"poot{i}"
        m.bone(b, "root", (x, 1, z))
        m.cube(b, "koper", (x - 0.6, 0, z - 0.6), (1.2, 1.5, 1.2))
    a = {
        "idle": anim(1.6, samen(adem("lijf", 1.6, 1.04), draai("lijf", 4, 1.6, "y"))),
        "loop": anim(0.4, samen(bob("lijf", 0.4, 0.5), {"poot0": lk(25, 0.4), "poot3": lk(25, 0.4), "poot1": lk(-25, 0.4), "poot2": lk(-25, 0.4)})),
        "spuug": een(0.5, {"lijf": {"scale": kf([(0, (1, 1, 1)), (0.2, (1.2, 0.85, 1.2)), (0.5, (1, 1, 1))])}}),
        "blij": anim(0.6, hup("root", 0.6, 2)),
    }
    pal = {"vonk": ((120, 214, 176), "glans", None), "erts": ((214, 132, 80), "facet", (240, 170, 110)), "koper": KOPER_DONKER}
    return m, a, pal, {"vonk": (90, 200, 150), "erts": (200, 110, 60)}


# =====================================================================================================================
# the unruly automatons: wind-up copper guh robots (front = -z). Grumpy dull copper; set right: shiny + pink eyes
# =====================================================================================================================
def automaat_kop(m, ouder, y, w=7, h=6, d=6, rol="koper"):
    m.bone("kop", ouder, (0, y, 0))
    m.cube("kop", rol, (-w / 2, y, -d / 2), (w, h, d), gezicht={"mood": "blij", "ey": 0.5})
    m.cube("kop", "messing", (-w / 2 - 0.3, y - 0.3, -d / 2 - 0.3), (w + 0.6, 0.8, d + 0.6))
    for sx in (-1, 1):   # little guh ears as rivets
        m.cube("kop", "messing", (sx * (w / 2 - 1.2) - 1, y + h, -1), (2, 1.6, 2))
    m.cube("kop", "veer", (-0.3, y + h, -0.3), (0.6, 2.2, 0.6))
    m.cube("kop", "lampje", (-0.8, y + h + 2.2, -0.8), (1.6, 1.6, 1.6))


def m_automaat_poetser():
    m = Model("automaat_poetser", px=4, breedte=128, bounds=(1.4, 1.6, 0.5))
    m.bone("root")
    m.bone("lijf", "root", (0, 2, 0))
    m.cube("lijf", "messing", (-3.5, 0, -3.5), (7, 2, 7))   # the brush skirt
    m.cube("lijf", "borstel", (-4, 0, -4), (8, 1, 8))
    m.cube("lijf", "koper", (-3, 2, -3), (6, 7, 6))
    tandwiel(m, "lijf", "messing", 0, 5.5, -3.3, 1.8, 0.6)
    automaat_kop(m, "lijf", 9)
    for kant, sx in (("l", -1), ("r", 1)):
        b = "arm_" + kant
        m.bone(b, "lijf", (sx * 3.2, 8, 0))
        ox = -4.8 if sx < 0 else 3.2
        m.cube(b, "koper_donker", (ox, 3, -0.8), (1.6, 5, 1.6))
        m.cube(b, "borstel", (ox - 0.7, 1.4, -1.5), (3, 1.8, 3))
    sl = opwindsleutel(m, "lijf", 0, 6, 3)
    a = {
        "idle": anim(2.0, samen(adem("lijf", 2.0, 1.02), sl)),
        "loop": anim(0.5, samen(bob("lijf", 0.5, 0.4), draai("arm_l", 20, 0.5, "x"), draai("arm_r", -20, 0.5, "x"), sl)),
        "aanval": een(0.4, {"arm_r": {"rotation": kf([(0, (0, 0, 0)), (0.15, (-90, 0, 0)), (0.4, (0, 0, 0))])}}),
        "speciaal": een(0.8, {"lijf": {"rotation": kf([(0, (0, 0, 0)), (0.8, (0, 720, 0))])},
                              "arm_l": {"rotation": kf([(0, (0, 0, -80))])}, "arm_r": {"rotation": kf([(0, (0, 0, 80))])}}),
        "blij": anim(0.6, samen(hup("root", 0.6, 3), draai("arm_l", 60, 0.3), draai("arm_r", -60, 0.3), sl)),
    }
    pal = {"koper": KOPER, "koper_donker": KOPER_DONKER, "messing": MESSING, "borstel": ((240, 220, 140), "strepen", (200, 180, 100)),
           "veer": MESSING, "lampje": ROZE_GLOED}
    return m, a, pal, {"lampje": (255, 110, 200)}


def m_automaat_bezorger():
    m = Model("automaat_bezorger", px=4, breedte=128, bounds=(1.2, 1.6, 0.5))
    m.bone("root")
    m.bone("wiel", "root", (0, 2.5, 0))
    tandwiel(m, "wiel", "koper_donker", 0, 2.5, 0, 2.3, 1.6, as_="x", tanden=10)
    m.bone("lijf", "root", (0, 5, 0))
    m.cube("lijf", "koper", (-2.8, 5, -2.5), (5.6, 6, 5))
    m.cube("lijf", "pet", (-3.0, 10.6, -2.7), (6, 0.6, 5.4))
    automaat_kop(m, "lijf", 11, 6, 5.5, 5.5)
    m.cube("kop", "pet", (-3.2, 16.4, -3.6), (6.4, 1.2, 6.4))   # a postman's cap
    m.cube("kop", "pet", (-2.6, 16.4, -4.8), (5.2, 0.5, 1.6))
    m.bone("pakjes", "lijf", (0, 8, 3))
    m.cube("pakjes", "pakje", (-2.5, 6, 2.6), (5, 3, 3))
    m.cube("pakjes", "pakje2", (-2, 9, 2.8), (4, 2.5, 2.6))
    m.cube("pakjes", "touw", (-0.3, 6, 2.5), (0.6, 5.6, 3.2))
    for kant, sx in (("l", -1), ("r", 1)):
        b = "arm_" + kant
        m.bone(b, "lijf", (sx * 3, 10, 0))
        m.cube(b, "koper_donker", (sx * 3 + (0 if sx > 0 else -1.4), 5.5, -0.7), (1.4, 4.5, 1.4))
    sl = opwindsleutel(m, "lijf", 0, 7, 2.5, "sleutel")
    a = {
        "idle": anim(1.6, samen(adem("lijf", 1.6, 1.02), sl)),
        "loop": anim(0.4, samen({"wiel": {"rotation": kf([(0, (0, 0, 0)), (0.4, (-360, 0, 0))])}}, bob("lijf", 0.4, 0.3), sl)),
        "aanval": een(0.4, {"arm_r": {"rotation": kf([(0, (0, 0, 0)), (0.15, (-100, 0, 0)), (0.4, (0, 0, 0))])}}),
        "spuug": een(0.5, {"arm_r": {"rotation": kf([(0, (0, 0, 0)), (0.2, (-160, 0, 0)), (0.35, (-60, 0, 0)), (0.5, (0, 0, 0))])},
                           "pakjes": {"position": kf([(0, (0, 0, 0)), (0.2, (0, 2, 0)), (0.5, (0, 0, 0))])}}),
        "blij": anim(0.5, samen(hup("root", 0.5, 3), draai("arm_l", 50, 0.25), draai("arm_r", -50, 0.25), sl)),
    }
    pal = {"koper": KOPER, "koper_donker": KOPER_DONKER, "messing": MESSING, "veer": MESSING, "lampje": ROZE_GLOED,
           "pet": ((70, 90, 150), None, None), "pakje": ((196, 160, 110), None, None), "pakje2": ((214, 180, 130), None, None),
           "touw": ((230, 90, 110), None, None)}
    return m, a, pal, {"lampje": (255, 110, 200)}


def m_automaat_oogster():
    m = Model("automaat_oogster", px=4, breedte=128, bounds=(2, 2, 0.6))
    m.bone("root")
    for kant, sx in (("l", -1), ("r", 1)):   # caterpillar tracks
        b = "rups_" + kant
        m.bone(b, "root", (sx * 4.5, 2, 0))
        m.cube(b, "rups", (sx * 4.5 - 1.6, 0, -5), (3.2, 3.4, 10))
    m.bone("lijf", "root", (0, 3, 0))
    m.cube("lijf", "koper", (-5, 3, -4.5), (10, 9, 9))
    m.cube("lijf", "verweerd", (-5.2, 3, -4.7), (10.4, 1.4, 9.4))
    m.cube("lijf", "glas", (-2.5, 6, -4.8), (5, 4, 0.4))
    m.cube("lijf", "graan", (-2.2, 6.3, -4.9), (4.4, 2.0, 0.3))
    schoorsteen(m, "lijf", 3, 12, 2.5, 1.8, 4)
    automaat_kop(m, "lijf", 12, 8, 6, 6.5)
    for kant, sx in (("l", -1), ("r", 1)):
        b = "arm_" + kant
        m.bone(b, "lijf", (sx * 5.5, 10, -1))
        m.cube(b, "koper_donker", (sx * 5.5 - 0.9, 9.2, -6), (1.8, 1.8, 5.5))
        m.cube(b, "zeis", (sx * 5.5 - 0.3 + (0 if sx > 0 else -3.4), 6.5, -7.5), (3.7, 4.5, 0.6))
    sl = opwindsleutel(m, "lijf", 0, 8, 4.5)
    a = {
        "idle": anim(2.4, samen(adem("lijf", 2.4, 1.02), draai("arm_l", 6, 2.4, "y"), draai("arm_r", -6, 2.4, "y"), sl)),
        "loop": anim(0.8, samen(bob("lijf", 0.8, 0.4), draai("arm_l", 15, 0.8, "y"), draai("arm_r", -15, 0.8, "y"), sl)),
        "aanval": een(0.5, {"arm_r": {"rotation": kf([(0, (0, 0, 0)), (0.2, (0, -60, 0)), (0.5, (0, 0, 0))])}}),
        "uithaal": een(0.9, {"arm_l": {"rotation": kf([(0, (0, 0, 0)), (0.3, (0, 70, 0)), (0.6, (0, -70, 0)), (0.9, (0, 0, 0))])},
                             "arm_r": {"rotation": kf([(0, (0, 0, 0)), (0.3, (0, -70, 0)), (0.6, (0, 70, 0)), (0.9, (0, 0, 0))])}}),
        "blij": anim(0.8, samen(hup("root", 0.8, 2.5), draai("arm_l", 40, 0.4, "y"), draai("arm_r", -40, 0.4, "y"), sl)),
    }
    pal = {"koper": KOPER, "koper_donker": KOPER_DONKER, "verweerd": VERWEERD, "messing": MESSING, "veer": MESSING, "lampje": ROZE_GLOED,
           "rups": ((70, 60, 58), "strepen", (100, 90, 86)), "glas": GLAS, "graan": ((240, 210, 110), "plekjes", (220, 180, 80)),
           "zeis": ((214, 214, 222), "glans", None)}
    return m, a, pal, {"lampje": (255, 110, 200), "glas": (120, 60, 110)}


def m_automaat_boor():
    m = Model("automaat_boor", px=4, breedte=128, bounds=(1.6, 1.6, 0.6))
    m.bone("root")
    for kant, sx in (("l", -1), ("r", 1)):
        b = "been_" + kant
        m.bone(b, "root", (sx * 2.6, 4, 0))
        m.cube(b, "koper_donker", (sx * 2.6 - 1.3, 0, -1.5), (2.6, 4, 3))
    m.bone("lijf", "root", (0, 4, 0))
    m.cube("lijf", "koper", (-4, 4, -3.5), (8, 7, 7))
    m.cube("lijf", "verweerd", (-4.2, 9.6, -3.7), (8.4, 1.0, 7.4))
    m.cube("lijf", "erts", (-3.8, 4.5, 2.4), (2.4, 2.4, 1.4))
    automaat_kop(m, "lijf", 11, 7, 5.5, 6)
    m.cube("kop", "helm", (-4, 15.5, -3.4), (8, 1.6, 6.8))
    m.cube("kop", "lampje", (-1, 15.4, -4.2), (2, 1.6, 1))
    m.bone("boor", "lijf", (0, 7.5, -3.5))
    m.cube("boor", "messing", (-2.2, 5.3, -5.5), (4.4, 4.4, 2))
    m.cube("boor", "punt", (-1.6, 5.9, -8.5), (3.2, 3.2, 3))
    m.cube("boor", "punt", (-0.9, 6.6, -10.5), (1.8, 1.8, 2))
    sl = opwindsleutel(m, "lijf", 0, 8, 3.5)
    a = {
        "idle": anim(1.6, samen(adem("lijf", 1.6, 1.02), {"boor": {"rotation": kf([(0, (0, 0, 0)), (1.6, (0, 0, 360))])}}, sl)),
        "loop": anim(0.6, samen({"been_l": lk(25, 0.6), "been_r": lk(-25, 0.6)}, bob("lijf", 0.6, 0.4),
                                {"boor": {"rotation": kf([(0, (0, 0, 0)), (0.6, (0, 0, 360))])}}, sl)),
        "aanval": een(0.4, {"boor": {"position": kf([(0, (0, 0, 0)), (0.15, (0, 0, -3)), (0.4, (0, 0, 0))])}}),
        "speciaal": een(0.7, {"root": {"position": kf([(0, (0, -14, 0)), (0.3, (0, 2, 0)), (0.7, (0, 0, 0))])},
                              "boor": {"rotation": kf([(0, (-90, 0, 0)), (0.3, (-90, 0, 360)), (0.7, (0, 0, 720))])}}),
        "onder": anim(0.4, samen({"root": {"position": kf([(0, (0, -15, 0))])}}, {"boor": {"rotation": kf([(0, (-90, 0, 0)), (0.4, (-90, 0, 360))])}})),
        "blij": anim(0.6, samen(hup("root", 0.6, 3), {"boor": {"rotation": kf([(0, (0, 0, 0)), (0.6, (0, 0, 720))])}}, sl)),
    }
    pal = {"koper": KOPER, "koper_donker": KOPER_DONKER, "verweerd": VERWEERD, "messing": MESSING, "veer": MESSING, "lampje": ROZE_GLOED,
           "helm": ((230, 190, 70), None, None), "punt": ((180, 184, 196), "strepen", (140, 144, 156)), "erts": ((214, 132, 80), "facet", (120, 200, 160))}
    return m, a, pal, {"lampje": (255, 110, 200)}


def m_automaat_wachter():
    m = Model("automaat_wachter", px=4, breedte=128, bounds=(1.6, 2.4, 0.6))
    m.bone("root")
    for kant, sx in (("l", -1), ("r", 1)):
        b = "been_" + kant
        m.bone(b, "root", (sx * 2.2, 11, 0))
        m.cube(b, "koper_donker", (sx * 2.2 - 1.3, 2, -1.3), (2.6, 9, 2.6))
        m.cube(b, "messing", (sx * 2.2 - 1.8, 0, -2.2), (3.6, 2.2, 4))
    m.bone("lijf", "root", (0, 11, 0))
    m.cube("lijf", "koper", (-4, 11, -2.8), (8, 10, 5.6))
    m.cube("lijf", "verweerd", (-4.2, 11, -3.0), (8.4, 1.4, 6))
    tandwiel(m, "lijf", "messing", 0, 16.5, -3.0, 2.0, 0.6)
    m.bone("kop", "lijf", (0, 21, 0))
    m.cube("kop", "messing", (-3.2, 21, -3.2), (6.4, 1.2, 6.4))
    m.cube("kop", "glas", (-2.8, 22.2, -2.8), (5.6, 5.4, 5.6), gezicht={"mood": "blij", "ey": 0.55})
    m.cube("kop", "licht", (-1.6, 23.2, -1.6), (3.2, 3.2, 3.2))
    m.cube("kop", "messing", (-3.4, 27.6, -3.4), (6.8, 1.2, 6.8))
    m.cube("kop", "messing", (-1.6, 28.8, -1.6), (3.2, 1.6, 3.2))
    m.cube("kop", "messing", (-0.5, 30.4, -0.5), (1, 1.6, 1))
    for kant, sx in (("l", -1), ("r", 1)):
        b = "arm_" + kant
        m.bone(b, "lijf", (sx * 4.8, 20, 0))
        ox = -6.2 if sx < 0 else 4
        m.cube(b, "koper_donker", (ox, 12, -1.1), (2.2, 8, 2.2))
        m.cube(b, "messing", (ox - 0.2, 10.6, -1.3), (2.6, 1.6, 2.6))
    sl = opwindsleutel(m, "lijf", 0, 17, 2.8)
    a = {
        "idle": anim(2.6, samen(adem("lijf", 2.6, 1.02), draai("kop", 15, 2.6, "y"), sl)),
        "loop": anim(1.0, samen({"been_l": lk(22, 1.0), "been_r": lk(-22, 1.0), "arm_l": lk(-15, 1.0), "arm_r": lk(15, 1.0)}, sl)),
        "standbeeld": anim(2.0, stil()),
        "aanval": een(0.5, {"arm_r": {"rotation": kf([(0, (0, 0, 0)), (0.2, (-110, 0, 0)), (0.5, (0, 0, 0))])}}),
        "glim": een(0.8, {"kop": {"scale": kf([(0, (1, 1, 1)), (0.3, (1.15, 1.15, 1.15)), (0.8, (1, 1, 1))])}}),
        "blij": anim(0.8, samen(hup("root", 0.8, 2), draai("arm_l", 70, 0.4), draai("arm_r", -70, 0.4), sl)),
    }
    pal = {"koper": KOPER, "koper_donker": KOPER_DONKER, "verweerd": VERWEERD, "messing": MESSING, "glas": GLAS,
           "licht": ((255, 236, 170), "glans", None)}
    return m, a, pal, {"licht": (255, 200, 120), "glas": (150, 70, 130)}


def m_stoomkever():
    m = Model("stoomkever", px=4, breedte=128, bounds=(1.6, 1, 0.5))
    m.bone("root")
    m.bone("lijf", "root", (0, 3, 0))
    m.cube("lijf", "schild", (-4, 3, -3.5), (8, 5, 9))
    m.cube("lijf", "naad", (-0.3, 7.9, -3.5), (0.6, 0.4, 9))
    m.cube("lijf", "buik", (-3.5, 2, -3), (7, 1.2, 8))
    for x in (-2.2, 2.2):
        m.cube("lijf", "klinknagel", (x - 0.5, 8, 0.5), (1, 0.5, 1))
    schoorsteen(m, "lijf", 0, 8, 3.5, 1.6, 2.2)
    m.bone("kop", "lijf", (0, 5, -3.5))
    m.cube("kop", "koper", (-3, 2.5, -7.5), (6, 4.5, 4), gezicht={"mood": "blij", "ey": 0.5})
    for kant, sx in (("l", -1), ("r", 1)):
        m.cube("kop", "messing", (sx * 1.6 - 0.3, 7, -6.5), (0.6, 2.4, 0.6), rot=(-20, 0, sx * 20), pivot=(sx * 1.6, 7, -6.2))
    for kant, sx in (("l", -1), ("r", 1)):
        p = "poten_" + kant
        m.bone(p, "root", (sx * 4, 2.5, 0))
        for z in (-2.5, 0.5, 3.5):
            m.cube(p, "koper_donker", (sx * 4 + (0 if sx > 0 else -2.4), 1.5, z - 0.4), (2.4, 0.8, 0.8), rot=(0, 0, -30 * sx), pivot=(sx * 4, 2.5, z))
    sl = opwindsleutel(m, "lijf", 0, 6, 5.5)
    a = {
        "idle": anim(1.6, samen(adem("lijf", 1.6, 1.02), sl)),
        "loop": anim(0.35, samen(draai("poten_l", 20, 0.35, "y"), draai("poten_r", -20, 0.35, "y"), bob("lijf", 0.35, 0.3), sl)),
        "aanval": een(0.35, {"kop": {"rotation": kf([(0, (0, 0, 0)), (0.15, (20, 0, 0)), (0.35, (0, 0, 0))])}}),
        "puf": een(0.6, {"lijf": {"scale": kf([(0, (1, 1, 1)), (0.2, (1.1, 1.15, 1.1)), (0.6, (1, 1, 1))])}}),
        "ram": een(0.5, {"lijf": {"rotation": kf([(0, (0, 0, 0)), (0.15, (15, 0, 0)), (0.5, (0, 0, 0))])}}),
        "blij": anim(0.5, samen(hup("root", 0.5, 2.5), sl)),
    }
    pal = {"schild": ((214, 132, 80), "glans", None), "naad": KOPER_DONKER, "buik": KOPER_DONKER, "klinknagel": MESSING, "messing": MESSING,
           "koper": KOPER, "koper_donker": KOPER_DONKER}
    return m, a, pal, {"klinknagel": (200, 160, 60)}


WEZENS = [("demper", m_demper), ("demper_toeteraar", m_demper_toeteraar), ("demper_rookguh", m_demper_rookguh),
          ("demper_posterplakker", m_demper_posterplakker), ("vonkje", m_vonkje), ("vonkwezen", m_vonkwezen), ("spoelvonk", m_spoelvonk),
          ("kopervonk", m_kopervonk), ("automaat_poetser", m_automaat_poetser), ("automaat_bezorger", m_automaat_bezorger),
          ("automaat_oogster", m_automaat_oogster), ("automaat_boor", m_automaat_boor), ("automaat_wachter", m_automaat_wachter),
          ("stoomkever", m_stoomkever)]
DEMPERS = {"demper", "demper_toeteraar", "demper_rookguh", "demper_posterplakker"}
VONKEN = {"vonkje", "vonkwezen", "spoelvonk", "kopervonk"}
NODIG = {
    "demper": ["idle", "loop", "aanval", "klap", "blij"], "demper_toeteraar": ["idle", "loop", "spuug", "blij"],
    "demper_rookguh": ["idle", "loop", "spuug", "blij"], "demper_posterplakker": ["idle", "loop", "uithaal", "blij"],
    "vonkje": ["idle", "loop", "aanval", "blij"], "vonkwezen": ["idle", "loop", "speciaal", "blij"], "spoelvonk": ["idle", "hop", "speciaal", "blij"],
    "kopervonk": ["idle", "loop", "spuug", "blij"], "automaat_poetser": ["idle", "loop", "speciaal", "blij"],
    "automaat_bezorger": ["idle", "loop", "spuug", "blij"], "automaat_oogster": ["idle", "loop", "uithaal", "blij"],
    "automaat_boor": ["idle", "loop", "speciaal", "onder", "blij"], "automaat_wachter": ["idle", "loop", "standbeeld", "glim", "blij"],
    "stoomkever": ["idle", "loop", "puf", "ram", "blij"],
}


# =====================================================================================================================
# the field bosses and their objects
# =====================================================================================================================
def m_stoomwals():
    """De Ontspoorde Stoomwals: a huge copper road roller with a guh face on the boiler, a front roller, a chimney, a cab."""
    m = Model("vr_z7_baas_stoomwals", px=4, breedte=256, bounds=(3.6, 3.6, 2))
    m.bone("root")
    m.bone("lijf", "root", (0, 0, 0))
    m.bone("rol", "lijf", (0, 8, -14))   # the big front roller (rolls round x)
    m.cube("rol", "rol", (-13, 0, -22), (26, 16, 16))
    m.cube("rol", "messing", (-13.6, 2, -20), (1.0, 12, 12))
    m.cube("rol", "messing", (12.6, 2, -20), (1.0, 12, 12))
    for z in (-21, -16, -11):
        m.cube("rol", "naad", (-13.1, 15.6, z), (26.2, 0.6, 1.2))
    m.cube("lijf", "koper", (-10, 10, -14), (20, 4, 6))   # the yoke over the roller
    # the boiler: the body with the face
    m.cube("lijf", "ketel", (-9, 10, -8), (18, 16, 18), gezicht={"mood": "blij", "ey": 0.52})
    for y in (12, 18, 24):
        m.cube("lijf", "messing", (-9.4, y, -8.4), (18.8, 1.0, 18.8))
    for sx in (-1, 1):   # guh ears on the boiler
        m.cube("lijf", "koper", (sx * 6 - 2.2, 26, -4), (4.4, 3.5, 3.5))
    m.cube("lijf", "stelklep", (-11, 15, 0), (2, 4, 4))
    m.cube("lijf", "stelklep", (9, 15, 0), (2, 4, 4))
    m.bone("schoorsteen", "lijf", (0, 26, 2))
    m.cube("schoorsteen", "roet", (-2.5, 26, -0.5), (5, 12, 5))
    m.cube("schoorsteen", "messing", (-3.5, 38, -1.5), (7, 2, 7))
    m.cube("schoorsteen", "gloed", (-1.5, 39.5, 0.5), (3, 0.6, 3))
    # the cab at the back with the big rear wheels
    m.cube("lijf", "hout", (-8, 14, 10), (16, 12, 8))
    m.cube("lijf", "glas", (-6, 19, 17.8), (12, 5, 0.4))
    m.cube("lijf", "koper", (-9, 26, 9), (18, 1.5, 10))
    for kant, sx in (("l", -1), ("r", 1)):
        b = "wiel_" + kant
        m.bone(b, "lijf", (sx * 11, 8, 14))
        tandwiel(m, b, "wiel", sx * 11, 8, 14, 7, 3, as_="x", tanden=12)
        m.cube(b, "messing", (sx * 11 - 2, 6, 12), (4, 4, 4))
    m.bone("fluit", "lijf", (6, 26, 6))
    m.cube("fluit", "messing", (5, 26, 5), (2, 5, 2))
    m.cube("fluit", "messing", (4.5, 31, 4.5), (3, 1, 3))
    sl = opwindsleutel(m, "lijf", 0, 20, 18, "sleutel")
    rol_ = lambda t: {"rol": {"rotation": kf([(0, (0, 0, 0)), (t, (-360, 0, 0))])}, "wiel_l": {"rotation": kf([(0, (0, 0, 0)), (t, (-360, 0, 0))])},
                      "wiel_r": {"rotation": kf([(0, (0, 0, 0)), (t, (-360, 0, 0))])}}
    a = {
        "idle": anim(2.0, samen(adem("lijf", 2.0, 1.01), {"schoorsteen": {"scale": kf([(0, (1, 1, 1)), (1.0, (1.03, 1.06, 1.03)), (2.0, (1, 1, 1))])}}, sl)),
        "walk": anim(1.6, samen(rol_(1.6), bob("lijf", 0.8, 0.3), sl)),
        "aanval": een(0.6, {"lijf": {"rotation": kf([(0, (0, 0, 0)), (0.25, (8, 0, 0)), (0.6, (0, 0, 0))])}}),
        "rit": een(1.2, samen({"lijf": {"rotation": kf([(0, (0, 0, 0)), (0.3, (-6, 0, 0)), (1.2, (0, 0, 0))])}}, rol_(0.6))),
        "fluit": een(1.0, {"fluit": {"scale": kf([(0, (1, 1, 1)), (0.2, (1.3, 1.6, 1.3)), (0.8, (1.3, 1.6, 1.3)), (1.0, (1, 1, 1))])},
                           "lijf": {"scale": kf([(0, (1, 1, 1)), (0.3, (1.04, 1.02, 1.04)), (1.0, (1, 1, 1))])}}),
        "kolen": een(0.8, {"schoorsteen": {"scale": kf([(0, (1, 1, 1)), (0.2, (1.2, 0.8, 1.2)), (0.4, (0.9, 1.3, 0.9)), (0.8, (1, 1, 1))])}}),
        "hapert": een(1.2, {"lijf": {"rotation": kf([(0, (0, 0, 0)), (0.2, (0, 0, 4)), (0.4, (0, 0, -4)), (0.6, (0, 0, 3)), (0.9, (0, 0, -2)), (1.2, (0, 0, 0))])}}),
        "blij": anim(1.0, samen(hup("root", 1.0, 2), rol_(1.0), sl)),
        "hop": anim(0.5, hup("root", 0.5, 2)), "sprong": een(0.6, hup("root", 0.6, 4)),
    }
    pal = {"rol": ((150, 152, 160), "strepen", (120, 122, 130)), "naad": ((110, 110, 120), None, None), "koper": KOPER, "ketel": KOPER,
           "messing": MESSING, "stelklep": MESSING, "roet": ROET, "gloed": ROZE_GLOED, "hout": HOUT, "glas": GLAS,
           "wiel": ((170, 96, 58), None, None)}
    return m, a, pal


def m_vonkenkoningin():
    """De Vonkenkoningin: a tall crowned spark-guh in a bell-shaped dress of crackling pink light, a coil sceptre."""
    m = Model("vr_z7_baas_vonkenkoningin", px=4, breedte=192, bounds=(1.6, 3.8, 1))
    m.bone("root")
    m.bone("jurk", "root", (0, 0, 0))
    for i, (y, r) in enumerate(((0, 11), (5, 9.5), (10, 8), (15, 6.5), (20, 5.2))):
        m.cube("jurk", "jurk" if i % 2 == 0 else "jurk2", (-r, y, -r), (2 * r, 5.2, 2 * r))
    m.bone("lijf", "jurk", (0, 25, 0))
    m.cube("lijf", "lijf", (-4.5, 25, -3.5), (9, 9, 7))
    m.cube("lijf", "kern", (-2, 28, -3.8), (4, 4, 0.6))
    m.bone("kop", "lijf", (0, 34, 0))
    m.cube("kop", "vonk", (-6, 34, -6), (12, 11, 12), gezicht={"mood": "blij", "ey": 0.5})
    for sx in (-1, 1):
        m.cube("kop", "vonk", (sx * 4.2 - 2, 45, -1.5), (4, 3.5, 3))
    m.bone("kroon", "kop", (0, 45, 0))
    m.cube("kroon", "messing", (-5, 45, -5), (10, 1.6, 10))
    for i, (x, z) in enumerate(((-4, -4), (0, -4.6), (4, -4), (-4.6, 0), (4.6, 0), (0, 4.6))):
        m.cube("kroon", "messing", (x - 0.8, 46.6, z - 0.8), (1.6, 3 + (i % 2) * 1.5, 1.6))
        m.cube("kroon", "gloed", (x - 0.7, 49.6 + (i % 2) * 1.5, z - 0.7), (1.4, 1.4, 1.4))
    m.bone("stralen", "kop", (0, 40, 0))
    vonk_stralen(m, "stralen", 40, 7, 10, lengte=3)
    for kant, sx in (("l", -1), ("r", 1)):
        b = "arm_" + kant
        m.bone(b, "lijf", (sx * 5, 33, 0))
        ox = -7 if sx < 0 else 5
        m.cube(b, "lijf", (ox, 24, -1.2), (2, 9, 2.4))
        m.cube(b, "vonk", (ox - 0.5, 22.5, -1.6), (3, 2, 3.2))
    m.bone("scepter", "arm_r", (6, 24, 0))
    m.cube("scepter", "messing", (5.4, 10, -0.6), (1.2, 16, 1.2))
    for i in range(3):
        m.cube("scepter", "wikkel", (4.6, 26 + i * 1.6, -1.4), (2.8, 1.0, 2.8))
    m.cube("scepter", "gloed", (4.4, 31, -1.6), (3.2, 3.2, 3.2))
    a = {
        "idle": anim(2.2, samen(adem("lijf", 2.2, 1.03), bob("kop", 2.2, 0.5), {"stralen": {"rotation": kf([(0, (0, 0, 0)), (2.2, (0, 0, 36))])}},
                                {"jurk": {"scale": kf([(0, (1, 1, 1)), (1.1, (1.04, 1, 1.04)), (2.2, (1, 1, 1))])}})),
        "walk": anim(1.2, samen(bob("lijf", 0.6, 0.6), draai("arm_l", 15, 1.2, "x"), {"stralen": {"rotation": kf([(0, (0, 0, 0)), (1.2, (0, 0, 36))])}})),
        "aanval": een(0.6, {"arm_r": {"rotation": kf([(0, (0, 0, 0)), (0.25, (-120, 0, 0)), (0.45, (20, 0, 0)), (0.6, (0, 0, 0))])}}),
        "boog": een(1.0, {"arm_l": {"rotation": kf([(0, (0, 0, 0)), (0.3, (-90, 0, -40)), (1.0, (0, 0, 0))])},
                          "arm_r": {"rotation": kf([(0, (0, 0, 0)), (0.3, (-90, 0, 40)), (1.0, (0, 0, 0))])}}),
        "kroon": een(1.2, {"arm_l": {"rotation": kf([(0, (0, 0, 0)), (0.4, (-170, 0, 0)), (1.2, (-170, 0, 0))])},
                           "arm_r": {"rotation": kf([(0, (0, 0, 0)), (0.4, (-170, 0, 0)), (1.2, (-170, 0, 0))])},
                           "kroon": {"scale": kf([(0, (1, 1, 1)), (0.6, (1.3, 1.3, 1.3)), (1.2, (1, 1, 1))])}}),
        "ketting": een(0.8, {"scepter": {"rotation": kf([(0, (0, 0, 0)), (0.3, (-60, 0, 0)), (0.8, (0, 0, 0))])},
                             "arm_r": {"rotation": kf([(0, (0, 0, 0)), (0.3, (-110, 0, 0)), (0.8, (0, 0, 0))])}}),
        "val": een(1.0, {"root": {"position": kf([(0, (0, 4, 0)), (0.3, (0, -2, 0)), (1.0, (0, 0, 0))])},
                         "kop": {"rotation": kf([(0, (0, 0, 0)), (0.3, (15, 0, 10)), (1.0, (0, 0, 0))])}}),
        "blij": anim(1.0, samen(hup("root", 1.0, 2), draai("arm_l", 60, 0.5), draai("arm_r", -60, 0.5))),
        "hop": anim(0.5, hup("root", 0.5, 2)), "sprong": een(0.6, hup("root", 0.6, 4)),
    }
    pal = {"jurk": ((255, 150, 220), "glans", None), "jurk2": ((240, 120, 200), "strepen", (255, 190, 236)), "lijf": ((255, 186, 230), None, None),
           "kern": ((255, 250, 252), None, None), "vonk": ((255, 200, 240), "glans", None), "messing": MESSING, "gloed": ((255, 120, 206), None, None),
           "straal": ((255, 236, 248), None, None), "wikkel": ((206, 120, 70), "strepen", (232, 150, 96))}
    return m, a, pal


def m_stelklep():
    m = Model("vr_z7_baas_stelklep", px=4, breedte=96, bounds=(1.2, 1.6, 0.4))
    m.bone("root")
    m.cube("root", "koper", (-1.5, 0, -1.5), (3, 9, 3))
    m.cube("root", "messing", (-2.2, 0, -2.2), (4.4, 1.2, 4.4))
    m.cube("root", "meter", (-1.8, 5, -2.2), (3.6, 3.6, 0.6))
    m.bone("wiel", "root", (0, 11, 0))
    m.cube("wiel", "messing", (-0.6, 9, -0.6), (1.2, 2, 1.2))
    tandwiel(m, "wiel", "rood", 0, 11.5, 0, 2.8, 0.8, as_="y", tanden=6)
    a = {"idle": anim(1.0, {"root": {"scale": kf([(0, (1, 1, 1)), (0.5, (1.02, 1.04, 1.02)), (1.0, (1, 1, 1))])}}),
         "klop": een(0.5, {"wiel": {"rotation": kf([(0, (0, 0, 0)), (0.5, (0, 180, 0))])}})}
    return m, a, {"koper": KOPER, "messing": MESSING, "meter": ((250, 246, 230), None, None), "rood": ((230, 80, 90), "glans", None)}


def m_teslaspoel():
    m = Model("vr_z7_baas_teslaspoel", px=4, breedte=128, bounds=(1.4, 3.2, 0.5))
    m.bone("root")
    m.cube("root", "hout", (-4, 0, -4), (8, 2, 8))
    m.cube("root", "koper", (-2.5, 2, -2.5), (5, 4, 5))
    for i in range(10):
        m.cube("root", "wikkel" if i % 2 == 0 else "koper", (-2, 6 + i * 2, -2), (4, 2, 4))
    m.cube("root", "messing", (-1, 26, -1), (2, 8, 2))
    m.bone("bol", "root", (0, 37, 0))
    m.cube("bol", "bol", (-5, 34, -5), (10, 6, 10))
    m.cube("bol", "gloed", (-2.5, 40, -2.5), (5, 2, 5))
    a = {"idle": anim(1.0, {"bol": {"scale": kf([(0, (1, 1, 1)), (0.5, (1.04, 1.08, 1.04)), (1.0, (1, 1, 1))])}}),
         "klop": een(0.6, {"bol": {"scale": kf([(0, (1, 1, 1)), (0.2, (0.85, 0.85, 0.85)), (0.6, (1, 1, 1))])}})}
    return m, a, {"hout": HOUT, "koper": KOPER, "wikkel": ((206, 120, 70), "strepen", (232, 150, 96)), "messing": MESSING,
                  "bol": ((236, 236, 242), "glans", None), "gloed": ROZE_GLOED}


# =====================================================================================================================
# the pets (little models, root-only shared animation)
# =====================================================================================================================
def p_tandwielslakje():
    m = Model("huisdier_tandwielslakje", px=4, breedte=96, bounds=(0.8, 0.8, 0.4))
    m.bone("root")
    m.cube("root", "lijf", (-1.8, 0, -5), (3.6, 2.4, 9), gezicht={"mood": "blij", "ey": 0.55})
    m.cube("root", "lijf", (-1.4, 2.4, -5), (2.8, 2.2, 2.4))
    for sx in (-1, 1):
        m.cube("root", "messing", (sx * 0.9 - 0.25, 4.6, -4.4), (0.5, 2.2, 0.5))
        m.cube("root", "oog", (sx * 0.9 - 0.5, 6.6, -4.6), (1.0, 1.0, 1.0))
    tandwiel(m, "root", "schelp", 0, 6, 1.5, 3.4, 2.4, as_="x", tanden=10)
    m.cube("root", "gloed", (-1.3, 5, 0.5), (2.6, 2, 2))
    return m, {"lijf": ((214, 132, 80), "glans", None), "messing": MESSING, "oog": ((255, 120, 206), None, None),
               "schelp": ((232, 190, 96), "glans", None), "gloed": ROZE_GLOED}, {"oog": (255, 110, 200), "gloed": (255, 110, 200)}


def p_koperen_uiltje():
    m = Model("huisdier_koperen_uiltje", px=4, breedte=96, bounds=(0.8, 0.9, 0.4))
    m.bone("root")
    m.cube("root", "lijf", (-3, 0, -2.5), (6, 7, 5), gezicht={"mood": "blij", "ey": 0.62, "schaal": 1.2})
    m.cube("root", "buik", (-2, 0.5, -2.7), (4, 4, 0.4))
    for sx in (-1, 1):
        m.cube("root", "lijf", (sx * 2 - 1, 7, -1), (2, 2, 2), rot=(0, 0, sx * -15), pivot=(sx * 2, 7, 0))
        m.cube("root", "vleugel", (sx * 3 + (0 if sx > 0 else -1), 1.5, -1.5), (1, 4.5, 3.5))
    m.cube("root", "messing", (-0.5, 4.4, -3.2), (1, 1, 0.8))
    tandwiel(m, "root", "messing", 0, 3.5, 2.7, 1.5, 0.5)
    m.cube("root", "messing", (-2, -0.2, -2), (1.4, 0.6, 2))
    m.cube("root", "messing", (0.6, -0.2, -2), (1.4, 0.6, 2))
    return m, {"lijf": KOPER, "buik": ((240, 214, 170), "strepen", (220, 190, 140)), "vleugel": KOPER_DONKER, "messing": MESSING}, {}


def p_opwindmuisje():
    m = Model("huisdier_opwindmuisje", px=4, breedte=96, bounds=(0.8, 0.7, 0.4))
    m.bone("root")
    m.cube("root", "lijf", (-2.2, 0.6, -3.5), (4.4, 3.6, 6.5), gezicht={"mood": "blij", "ey": 0.5})
    m.cube("root", "snuit", (-0.8, 1.2, -4.6), (1.6, 1.4, 1.2))
    m.cube("root", "neus", (-0.4, 1.8, -5), (0.8, 0.8, 0.5))
    for sx in (-1, 1):
        m.cube("root", "oor", (sx * 1.8 - 1.2, 4.2, -2), (2.4, 2.4, 0.5))
    m.cube("root", "staart", (-0.3, 1.2, 3), (0.6, 0.6, 4))
    tandwiel(m, "root", "messing", -2.3, 1.3, 1, 1.0, 0.5, as_="x", tanden=6)
    tandwiel(m, "root", "messing", 2.3, 1.3, 1, 1.0, 0.5, as_="x", tanden=6)
    opwindsleutel(m, "root", 0, 4, 2.5)
    return m, {"lijf": ((200, 200, 210), "glans", None), "snuit": ((230, 230, 236), None, None), "neus": ((255, 140, 180), None, None),
               "oor": ((255, 180, 200), None, None), "staart": MESSING, "messing": MESSING}, {"neus": (255, 110, 170)}


def p_stoomkikker():
    m = Model("huisdier_stoomkikker", px=4, breedte=96, bounds=(0.8, 0.6, 0.4))
    m.bone("root")
    m.cube("root", "lijf", (-3, 0.5, -3), (6, 3.5, 5.5), gezicht={"mood": "blij", "ey": 0.4})
    for sx in (-1, 1):
        m.cube("root", "oog", (sx * 1.6 - 1, 4, -2.6), (2, 1.8, 2))
        m.cube("root", "poot", (sx * 3 - 1, 0, -1.5), (2, 1.2, 3.5))
    schoorsteen(m, "root", 0, 4, 1.2, 1.2, 1.4)
    m.cube("root", "buik", (-2.4, 0.4, -3.2), (4.8, 1.6, 0.4))
    return m, {"lijf": VERWEERD, "oog": MESSING, "poot": KOPER_DONKER, "messing": MESSING, "buik": ((236, 220, 170), None, None)}, \
        {"oog": (220, 180, 80)}


def p_dakduif():
    m = Model("huisdier_dakduif", px=4, breedte=96, bounds=(0.7, 0.8, 0.4))
    m.bone("root")
    m.cube("root", "veren", (-2.2, 1.2, -3), (4.4, 4, 6))
    m.cube("root", "kop", (-1.8, 5, -3.4), (3.6, 3.4, 3.4), gezicht={"mood": "blij", "ey": 0.5})
    m.cube("root", "snavel", (-0.6, 5.6, -4.4), (1.2, 0.9, 1.1))
    m.cube("root", "hals", (-2.0, 4.2, -3.1), (4.0, 1.2, 3.2))
    for sx in (-1, 1):
        m.cube("root", "vleugel", (sx * 2.2 + (0 if sx > 0 else -0.8), 1.8, -2), (0.8, 3, 5))
        m.cube("root", "poot", (sx * 1 - 0.4, 0, -0.6), (0.8, 1.2, 0.8))
    m.cube("root", "staart", (-1.6, 2, 3), (3.2, 1, 2.4))
    return m, {"veren": ((170, 176, 196), "plekjes", (150, 156, 176)), "kop": ((160, 166, 190), None, None), "snavel": ((240, 200, 120), None, None),
               "hals": ((140, 200, 170), "glans", None), "vleugel": ((140, 146, 168), "strepen", (120, 126, 150)), "poot": ((230, 130, 140), None, None),
               "staart": ((120, 126, 150), None, None)}, {}


def p_roetkatje():
    m = Model("huisdier_roetkatje", px=4, breedte=96, bounds=(0.8, 0.8, 0.4))
    m.bone("root")
    m.cube("root", "vacht", (-2, 1.5, -2.5), (4, 3.5, 6))
    m.cube("root", "vacht", (-2.6, 4, -4), (5.2, 4.4, 4), gezicht={"mood": "blij", "ey": 0.5})
    for sx in (-1, 1):
        m.cube("root", "vacht", (sx * 1.6 - 0.9, 8.4, -3), (1.8, 1.8, 1))
        m.cube("root", "oor", (sx * 1.6 - 0.5, 8.6, -3.1), (1.0, 1.2, 0.3))
        m.cube("root", "poot", (sx * 1.2 - 0.6, 0, -2.2), (1.2, 1.6, 1.2))
        m.cube("root", "poot", (sx * 1.2 - 0.6, 0, 2), (1.2, 1.6, 1.2))
    m.cube("root", "vacht", (-0.4, 4, 3.3), (0.8, 4.5, 0.8), rot=(-25, 0, 0), pivot=(0, 4, 3.5))
    m.cube("root", "sjaal", (-2.7, 3.8, -4.2), (5.4, 1, 4.3))
    return m, {"vacht": ((58, 52, 60), "plekjes", (80, 74, 84)), "oor": ((255, 170, 190), None, None), "poot": ((240, 236, 232), None, None),
               "sjaal": ((230, 90, 120), "strepen", (255, 200, 120))}, {}


def p_kanaaleend():
    m = Model("huisdier_kanaaleend", px=4, breedte=96, bounds=(0.8, 0.8, 0.4))
    m.bone("root")
    m.cube("root", "veren", (-2.4, 0.6, -2.5), (4.8, 3.6, 6))
    m.cube("root", "kop", (-1.7, 4, -3.4), (3.4, 3.4, 3.2), gezicht={"mood": "blij", "ey": 0.55})
    m.cube("root", "snavel", (-1, 4.4, -4.8), (2, 0.9, 1.6))
    m.cube("root", "staart", (-1.2, 2.6, 3.4), (2.4, 1.6, 1.2), rot=(-25, 0, 0), pivot=(0, 2.6, 3.4))
    m.cube("root", "kraag", (-1.8, 3.6, -3.5), (3.6, 0.7, 3.4))
    for sx in (-1, 1):
        m.cube("root", "vleugel", (sx * 2.4 + (0 if sx > 0 else -0.6), 1.4, -1.5), (0.6, 2.4, 4))
    m.cube("root", "pet", (-1.8, 7.4, -3.4), (3.6, 1, 3.4))   # a little skipper's cap (Havenwijk)
    return m, {"veren": ((236, 214, 170), "plekjes", (214, 190, 146)), "kop": ((90, 170, 120), "glans", None), "snavel": ((250, 170, 70), None, None),
               "staart": ((200, 180, 140), None, None), "kraag": WIT, "vleugel": ((170, 150, 120), "strepen", (150, 130, 100)),
               "pet": ((50, 70, 120), None, None)}, {}


def p_schoorsteenrat():
    m = Model("huisdier_schoorsteenrat", px=4, breedte=96, bounds=(0.8, 0.7, 0.4))
    m.bone("root")
    m.cube("root", "vacht", (-2, 0.5, -3), (4, 3.4, 6.5), gezicht={"mood": "knaag", "ey": 0.5})
    m.cube("root", "snuit", (-0.9, 1.0, -4.2), (1.8, 1.6, 1.4))
    for sx in (-1, 1):
        m.cube("root", "oor", (sx * 1.6 - 0.9, 3.9, -2), (1.8, 1.8, 0.5))
    m.cube("root", "staart", (-0.3, 1.2, 3.4), (0.6, 0.6, 4.4))
    m.cube("root", "hoed", (-1.6, 3.9, -2.2), (3.2, 2.8, 3))   # a little sweep's top hat
    m.cube("root", "hoed", (-2.1, 3.8, -2.7), (4.2, 0.5, 4))
    m.cube("root", "borstel", (1.8, 0.5, -1.5), (0.5, 0.5, 5))
    m.cube("root", "borstel", (1.4, 0.1, 3.2), (1.3, 1.3, 1.3))
    return m, {"vacht": ((120, 112, 116), "plekjes", (92, 86, 90)), "snuit": ((180, 160, 166), None, None), "oor": ((240, 170, 180), None, None),
               "staart": ((230, 170, 180), None, None), "hoed": ((40, 36, 44), None, None), "borstel": ((60, 50, 40), "strepen", (30, 26, 24))}, {}


HUISDIEREN = [("tandwielslakje", p_tandwielslakje), ("koperen_uiltje", p_koperen_uiltje), ("opwindmuisje", p_opwindmuisje),
              ("stoomkikker", p_stoomkikker), ("dakduif", p_dakduif), ("roetkatje", p_roetkatje), ("kanaaleend", p_kanaaleend),
              ("schoorsteenrat", p_schoorsteenrat)]


# =====================================================================================================================
# Ronde 19: the new no-man's-land animals (NlBeestjes; the others reuse guh_eendje, kikkerguh, guh_konijntje, knabbelvlindertje, blubguh)
# =====================================================================================================================
NLSUB = "vadsrijk/beestjes"


def b_visje():
    m = Model("visje", px=4, breedte=64, bounds=(0.6, 0.4, 0.3))
    m.bone("root")
    m.bone("lijf", "root", (0, 1.5, 0))
    m.cube("lijf", "schub", (-1.2, 0.2, -3), (2.4, 2.6, 4.5), gezicht={"mood": "blij", "ey": 0.45})
    m.cube("lijf", "buik", (-1.0, 0.1, -2.6), (2.0, 0.6, 3.8))
    m.cube("lijf", "vin", (-0.2, 2.8, -1.2), (0.4, 1.2, 2.2))
    m.bone("staart", "lijf", (0, 1.5, 1.5))
    m.cube("staart", "vin", (-0.2, 0.3, 1.5), (0.4, 2.4, 2.2))
    a = {"idle": anim(1.0, samen(draai("staart", 15, 1.0, "y"), bob("lijf", 1.0, 0.2))),
         "zwem": anim(0.5, samen(draai("staart", 30, 0.5, "y"), draai("lijf", 6, 0.5, "y"))),
         "spring": anim(0.7, samen({"lijf": {"rotation": kf([(0, (30, 0, 0)), (0.35, (0, 0, 0)), (0.7, (-30, 0, 0))])}}, draai("staart", 40, 0.25, "y")))}
    return m, a


def b_otterguh():
    m = Model("otterguh", px=4, breedte=96, bounds=(1, 0.6, 0.4))
    m.bone("root")
    m.bone("lijf", "root", (0, 1, 0))
    m.cube("lijf", "vacht", (-2.5, 0, -3.5), (5, 3, 8))
    m.cube("lijf", "buik", (-2, 3, -3), (4, 0.4, 7))
    m.bone("kop", "lijf", (0, 2, -3.5))
    m.cube("kop", "vacht", (-2.4, 0.6, -7.5), (4.8, 4.2, 4), rot=(-35, 0, 0), pivot=(0, 2, -4.5), gezicht={"mood": "blij", "ey": 0.5})
    for sx in (-1, 1):
        m.cube("kop", "vacht", (sx * 1.8 - 0.6, 4.4, -6.6), (1.2, 1.2, 0.8), rot=(-35, 0, 0), pivot=(0, 2, -4.5))
    m.bone("pootjes", "lijf", (0, 3.2, -1))
    for sx in (-1, 1):
        m.cube("pootjes", "poot", (sx * 1.3 - 0.6, 3.2, -1.6), (1.2, 1.2, 2))
    m.cube("pootjes", "schelp", (-1.2, 3.6, -0.6), (2.4, 0.8, 2))
    m.bone("staart", "lijf", (0, 1.5, 4.5))
    m.cube("staart", "vacht", (-1, 0.8, 4.5), (2, 1.4, 4))
    for sx in (-1, 1):
        m.cube("lijf", "poot", (sx * 1.6 - 0.6, 2.6, 3.2), (1.2, 1.2, 1.4))
    a = {"idle": anim(2.0, samen(bob("lijf", 2.0, 0.2), draai("staart", 10, 2.0, "y"))),
         "drijf": anim(3.0, samen({"lijf": {"rotation": kf([(0, (0, 0, -4)), (1.5, (0, 0, 4)), (3.0, (0, 0, -4))])}}, draai("staart", 12, 3.0, "y"),
                                  draai("kop", 5, 3.0, "x"))),
         "klap": anim(0.4, samen({"pootjes": {"position": kf([(0, (0, 0, 0)), (0.2, (0, 1, 0)), (0.4, (0, 0, 0))])}}, draai("kop", 8, 0.4, "x")))}
    return m, a


def b_wilde_guh():
    m = Model("wilde_guh", px=4, breedte=96, bounds=(1, 1, 0.5))
    m.bone("root")
    for nm, x, z in (("poot_lv", -2, -3), ("poot_rv", 2, -3), ("poot_la", -2, 3), ("poot_ra", 2, 3)):
        m.bone(nm, "root", (x, 3, z))
        m.cube(nm, "poot", (x - 1, 0, z - 1), (2, 3, 2))
    m.bone("lijf", "root", (0, 3, 0))
    m.cube("lijf", "vacht", (-3.5, 3, -4.5), (7, 6, 9))
    m.cube("lijf", "buik", (-3, 2.8, -4), (6, 0.5, 8))
    m.bone("staart", "lijf", (0, 7, 4.5), (-30, 0, 0))
    m.cube("staart", "vacht", (-0.8, 6.2, 4.5), (1.6, 1.6, 3))
    m.bone("kop", "lijf", (0, 8, -4))
    m.cube("kop", "vacht", (-3.5, 6.5, -9.5), (7, 6.5, 6), gezicht={"mood": "blij", "ey": 0.5})
    m.cube("kop", "snuit", (-1.5, 7, -10.2), (3, 1.8, 0.8))
    for sx, nm in ((-1, "oor_l"), (1, "oor_r")):
        m.bone(nm, "kop", (sx * 2.4, 13, -6.5))
        m.cube(nm, "oor", (sx * 2.4 - 1.4, 12.8, -7.2), (2.8, 2.8, 1.2))
    lk4 = lambda t, a_: {"poot_lv": lk(a_, t), "poot_ra": lk(a_, t), "poot_rv": lk(-a_, t), "poot_la": lk(-a_, t)}
    a = {"idle": anim(2.0, samen(adem("lijf", 2.0, 1.03), draai("oor_l", 8, 2.0), draai("oor_r", -8, 2.0), draai("staart", 15, 2.0, "y"))),
         "walk": anim(0.8, samen(lk4(0.8, 25), bob("lijf", 0.8, 0.4), draai("staart", 20, 0.8, "y"))),
         "eet": anim(1.2, samen({"kop": {"rotation": kf([(0, (30, 0, 0)), (0.6, (38, 0, 0)), (1.2, (30, 0, 0))])}}, draai("staart", 20, 1.2, "y"))),
         "blij": anim(0.6, samen(hup("root", 0.6, 2.5), draai("oor_l", 30, 0.3), draai("oor_r", -30, 0.3)))}
    return m, a


def _guh_pal(v, b, p, s, o):
    return {"vacht": (v, "plekjes", tuple(min(255, c + 16) for c in v)), "buik": (b, None, None), "poot": (p, None, None), "snuit": (s, None, None),
            "oor": (o, None, None)}


NL_MODELLEN = {
    "visje": (b_visje, {"": {"schub": ((150, 200, 240), "glans", None), "buik": ((236, 246, 255), None, None), "vin": ((120, 170, 230), None, None)},
                        "_roze": {"schub": ((255, 170, 200), "glans", None), "buik": ((255, 236, 244), None, None), "vin": ((240, 130, 180), None, None)},
                        "_zilver": {"schub": ((210, 216, 226), "glans", None), "buik": ((246, 248, 252), None, None), "vin": ((170, 180, 196), None, None)}}),
    "otterguh": (b_otterguh, {"": {"vacht": ((150, 104, 72), "plekjes", (176, 128, 92)), "buik": ((236, 210, 180), None, None),
                                   "poot": ((110, 76, 52), None, None), "schelp": ((255, 186, 210), "strepen", (255, 226, 236))}}),
    "wilde_guh": (b_wilde_guh, {"": _guh_pal((250, 186, 206), (255, 232, 240), (236, 166, 190), (255, 220, 232), (240, 150, 180)),
                                "_room": _guh_pal((250, 240, 226), (255, 252, 246), (236, 220, 200), (255, 246, 236), (240, 210, 190)),
                                "_karamel": _guh_pal((214, 160, 110), (246, 222, 190), (190, 136, 92), (240, 210, 176), (180, 120, 80)),
                                "_lavendel": _guh_pal((206, 186, 240), (240, 232, 255), (180, 160, 220), (236, 226, 255), (170, 140, 220))}),
}


def nl_assets(a, w=vw._schrijf_json):
    geo = os.path.join(a, "geckolib", "models", "entity")
    ani = os.path.join(a, "geckolib", "animations", "entity")
    tex = os.path.join(a, "textures", *NLSUB.split("/"))
    for i, (naam, (maak, paletten)) in enumerate(NL_MODELLEN.items()):
        with z4._v2():
            m, anims = maak()
        controleer(naam, m, anims, list(anims))
        w(os.path.join(geo, *NLSUB.split("/"), naam + ".geo.json"), m.geo())
        w(os.path.join(ani, *NLSUB.split("/"), naam + ".animation.json"), anim_bestand(anims))
        for suf, pal in paletten.items():
            vw._png(os.path.join(tex, naam + suf + ".png"), vw.schilder(m, pal, "blij", 8100 + i, False))


# Ronde 19: every pet's always-on bonus (Java: huisdieren/AltijdBonus.TABEL); "vadsrijk.huisdier.<id>.altijd"
ALTIJD = {
    "klodderreus": "Vads +40 (hij is lekker stevig)", "koning_klodder": "Heal-kracht +2", "galmwolf": "Kritiek +1,5%%",
    "zoempje": "Aanvalssnelheid +2%%", "glimhoedje": "een beetje nachtzicht in grotten (hij gloeit)", "tinkeltje": "Kritiekschade +4%%",
    "knoestje": "Verdediging +5", "zeurtje": "Elementweerstand +2%%", "pluisje": "20%% minder valschade (zacht pluis)",
    "galmpje": "Cooldownreductie +1,5%%", "kruinroofvogel": "25%% minder valschade (hij vangt je een beetje op)",
    "piepje": "2%% kans op extra buit", "vahoegje": "Elementschade +2%%", "zeeslurfje": "je zwemt een beetje sneller",
    "vliegertje": "Loopsnelheid +2%%", "droomwalvisje": "Wijsheid +4", "donderbuikje": "Verdediging +6", "warmpje": "Heal-kracht +3",
    "lokpopje": "Kritiekschade +5%%", "fennekje": "Behendigheid +4 (hij hoort alles)", "springpiepje": "20%% minder valschade",
    "sterretje": "een beetje nachtzicht in grotten", "dadelaapje": "3%% kans op extra buit (hij pikt wat)", "bobbeltje": "Vads +50",
    "wormelientje": "Verdediging +5", "zoutklontje": "Elementweerstand +2%%", "sterrenguhtje": "Wijsheid +4", "sterrenpluisje": "Elementschade +2%%",
    "tandwielslakje": "Verdediging +5 (een stevig huisje)", "koperen_uiltje": "een beetje nachtzicht in grotten",
    "opwindmuisje": "Loopsnelheid +3%%", "stoomkikker": "Kracht +4", "dakduif": "25%% minder valschade",
    "roetkatje": "3%% kans op extra buit", "kanaaleend": "je zwemt een beetje sneller", "schoorsteenrat": "Kritiek +1,5%%",
}


# =====================================================================================================================
# gear + texts (Dutch only: en_us gets the same)
# =====================================================================================================================
# id: (slot kind, name, colour, accent)
GEAR = {
    "monteurspet": ("hoofd", "Monteurspet", (70, 90, 140), (230, 188, 96)),
    "monteursoverall": ("borst", "Monteursoverall", (64, 96, 150), (214, 132, 80)),
    "monteursbroek": ("benen", "Monteursbroek", (60, 88, 140), (214, 132, 80)),
    "monteursklompen": ("voeten", "Monteursklompen", (170, 120, 80), (230, 188, 96)),
    "monteurswanten": ("handschoenen", "Monteurswanten", (90, 80, 70), (214, 132, 80)),
    "monteurscape": ("cape", "Monteurscape", (80, 100, 150), (230, 188, 96)),
    "uitvindersbril": ("hoofd", "Uitvindersbril", (230, 188, 96), (200, 236, 250)),
    "uitvindersjas": ("borst", "Uitvindersjas", (150, 70, 110), (230, 188, 96)),
    "uitvindersbroek": ("benen", "Uitvindersbroek", (130, 64, 100), (230, 188, 96)),
    "uitvinderslaarsjes": ("voeten", "Uitvinderslaarsjes", (110, 70, 50), (255, 120, 206)),
    "uitvindershandschoenen": ("handschoenen", "Uitvindershandschoenen", (180, 150, 110), (255, 120, 206)),
    "uitvinderscape": ("cape", "Uitvinderscape", (160, 80, 130), (255, 120, 206)),
    "raderwachtwanten": ("handschoenen", "Raderwachtwanten", (214, 132, 80), (112, 190, 160)),
    "raderwachtcape": ("cape", "Raderwachtcape", (180, 100, 60), (230, 188, 96)),
    "raderwachtarmband": ("armband", "Raderwachtarmband", (230, 188, 96), (214, 132, 80)),
    "raderwachtlaarzen": ("voeten", "Raderwachtlaarzen", (170, 96, 58), (230, 188, 96)),
    "centralehelm": ("hoofd", "Centralehelm", (190, 110, 70), (255, 120, 206)),
    "centraleharnas": ("borst", "Centraleharnas", (200, 120, 76), (255, 120, 206)),
    "centralebroek": ("benen", "Centralebroek", (180, 104, 66), (255, 120, 206)),
    "centralelaarzen": ("voeten", "Centralelaarzen", (160, 90, 56), (230, 188, 96)),
    "centralehandschoenen": ("handschoenen", "Centralehandschoenen", (200, 120, 76), (255, 120, 206)),
    "centralecape": ("cape", "Centralecape", (112, 190, 160), (255, 120, 206)),
    "koperring": ("ring", "Koperring", (214, 132, 80), (112, 190, 160)),
    "messingring": ("ring", "Messingring", (230, 188, 96), (255, 120, 206)),
    "tandwielketting": ("ketting", "Tandwielketting", (230, 188, 96), (214, 132, 80)),
    "vonkoorbel": ("oorbel", "Vonkoorbel", (255, 186, 232), (255, 250, 252)),
    "opwindarmband": ("armband", "Opwindarmband", (214, 132, 80), (230, 188, 96)),
}
SETNAAM = {"monteur": "Monteursset", "uitvinder": "Uitvindersset", "raderwacht": "Raderwachtset", "centralewacht": "Centralewachtset"}
FLAVOUR = {
    "monteurspet": ["Met een veiligheidsbril op de klep.", "Er zit een vlekje roet op. Altijd."],
    "monteursoverall": ["Zeventien zakken. In elke zak een moertje.", "Ruikt naar olie en koekjes."],
    "monteursbroek": ["Knieën extra dik, voor onder de machines.", "Rammelt een beetje als je loopt."],
    "monteursklompen": ["Koperen neuzen. Laat ze maar vallen, die sleutel.", "Klik-klak op de kinderkopjes."],
    "monteurswanten": ["Voor hete pijpen en koude ochtenden.", "Een duim met een moersleuteltje."],
    "monteurscape": ["Eigenlijk een poetsdoek. Een hele grote.", "Wappert als een stoomfluit."],
    "uitvindersbril": ["Drie lenzen. Eentje doet niks.", "Je ziet alles beter. Behalve wat je zoekt."],
    "uitvindersjas": ["Een beetje aangebrand aan de mouwen.", "Vol aantekeningen in potlood."],
    "uitvindersbroek": ["Met een meetlint als riem.", "Er zitten nog vonkjes in de naden."],
    "uitvinderslaarsjes": ["Roze veters. Gloeien in het donker.", "Gemaakt om te rennen als een proef ontploft."],
    "uitvindershandschoenen": ["Isoleren tegen vonken. Meestal.", "Elke vinger een andere kleur."],
    "uitvinderscape": ["Een tekening van een vliegpak op de binnenkant.", "Fladdert als je een idee hebt."],
    "raderwachtwanten": ["Messing plaatjes met kleine draaiende raderen.", "Tik-tik-tik, zeggen ze bij elke klap."],
    "raderwachtcape": ["De kleuren van de oude Raderwacht.", "Ruikt naar stoom en kaneel."],
    "raderwachtarmband": ["Een tandwieltje dat altijd draait.", "Wind hem op en hij neuriet."],
    "raderwachtlaarzen": ["Voor wie de Stoomwals bijhoudt.", "Met veertjes in de hak. Boing."],
    "centralehelm": ["Uit het hart van de Centrale.", "Er loopt een roze buisje overheen. Het gloeit."],
    "centraleharnas": ["Geklonken koper, nog warm.", "Hoor je dat? Dat is de Centrale die weer zoemt."],
    "centralebroek": ["Met kniebeschermers van messing.", "Voor lange nachten in de ketelzaal."],
    "centralelaarzen": ["Ze laten roze voetstapjes achter.", "Klinknagels als noppen."],
    "centralehandschoenen": ["Draaien elk rad los. Ook vastgeroeste.", "Drukmeters op de knokkels."],
    "centralecape": ["Verweerd groen koper, zacht als stof.", "Een kaartje van de Centrale op de binnenkant."],
    "koperring": ["Groen aangelopen. Dat hoort zo.", "Past om elke vinger, ook je tweede ringvinger."],
    "messingring": ["Glanst als een gepoetste ketel.", "Een cadeautje uit de Messinggieterij."],
    "tandwielketting": ["Zeven tandwieltjes die in elkaar grijpen.", "Draai er eentje en ze draaien allemaal."],
    "vonkoorbel": ["Een gevangen vonkje. Het kietelt.", "Knettert zachtjes als je lacht."],
    "opwindarmband": ["Opwinden, en je klappen gaan sneller.", "Er zit een piepklein sleuteltje aan."],
}
SPEC = {"messingsabel": "schildridder", "stoomhamer": "reuzenkussen", "veerboog": "scherpschutter", "klinknagelkruisboog": "strikkenzetter",
        "teslastaf": "sterrenwever", "stoomfluit": "zegenzanger"}


def _teslatop(d):
    d.disc(11.5, 4.5, 3, (236, 236, 242))
    d.disc(11.5, 4.5, 1.5, (255, 120, 206))


def _fluittop(d):
    d.rect(9, 1, 14, 3, (230, 188, 96))
    for x in (10, 12):
        d.rect(x, 4, x, 4, (90, 60, 40))


WAPENS = {
    "messingsabel": ("Messingsabel", lambda: zwaard((230, 188, 96), (214, 132, 80)), ["Gepoetst tot je jezelf ziet.", "Voor de ridder met een schild en een snor."]),
    "stoomhamer": ("Stoomhamer", lambda: knots((170, 96, 58), (230, 188, 96)), ["Pfff... BONK!", "Er komt roze stoom uit als je raakt."]),
    "veerboog": ("Veerboog", lambda: boog((214, 132, 80), (230, 188, 96)), ["Een opwindveer als pees. Boing!", "Schiet tot over de daken."]),
    "klinknagelkruisboog": ("Klinknagelkruisboog", lambda: kruisboog((170, 96, 58), (112, 190, 160)), ["Schiet klinknagels. Klik-klik-klik.",
                                                                                                     "Gemaakt voor strikjes en valletjes."]),
    "teslastaf": ("Teslastaf", lambda: staf(_teslatop), ["Een spoeltje op een stokje. Het knettert.", "Laat vonkjes dansen op je wil."]),
    "stoomfluit": ("Stoomfluit", lambda: staf(_fluittop), ["Eén fluitje en iedereen voelt zich beter.", "Klinkt als een vrolijke ketel."]),
}
KRISTALLEN = {"kopergroen": ("Kopergroen", 0x6AC8A8, "Verweerd koper, hard als steen. Je klappen negeren verdediging."),
              "vonkkwarts": ("Vonkkwarts", 0xFF8AD8, "Een gestold vonkje. Je klapt sneller.")}
BAAS_ITEMS = {
    # id: (name, flavour, effect, icon, handheld)
    "walsknots": ("Walsknots", "Een stukje van de grote wals. Nog een beetje warm.", "+20%% schade tegen automaten",
                  lambda: knots((150, 152, 160), (214, 132, 80)), True),
    "stoomwalslaarzen": ("Stoomwalslaarzen", "Je rolt door Vadswatt alsof de weg van jou is.", "in Vadswatt loop je 12%% sneller",
                         lambda: vw.icoon("voeten", (170, 96, 58), (230, 188, 96), None, 7801), False),
    "fluitketeltje": ("Fluitketeltje", "Het fluitje van de Stoomwals. Het fluit als je blij bent.", "in Vadswatt krijg je 8%% minder schade",
                      lambda: z2.sieraad_icoon("oorbel", (230, 188, 96), (255, 120, 206), 7802), False),
    "vonkenkroon": ("Vonkenkroon", "Een van de puntjes van haar kroon. Het knettert zacht.", "elke 12 s doet je volgende klap 30%% meer",
                    lambda: vw.icoon("hoofd", (230, 188, 96), (255, 120, 206), None, 7803), False),
    "bliksemboog": ("Bliksemboog", "Een pees van gevangen bliksem.", "12%% kans: een vonk springt over naar een tweede vijand (40%% schade)",
                    lambda: boog((255, 186, 232), (230, 188, 96)), True),
    "spoelscepter": ("Spoelscepter", "Haar scepter. Ze gaf hem graag; hij kietelde.", "je elementen doen 8%% meer",
                     lambda: staf(lambda d: (d.disc(11.5, 4.5, 3, (255, 120, 206)), d.rect(10, 7, 13, 8, (206, 120, 70)))), True),
}
BAZEN = {
    # id: (name, subtitle, tip)
    "stoomwals": ("De Ontspoorde Stoomwals", "Hij walst zijn rondjes, al sinds de stilte",
                  "Je vecht waar je hem tegenhoudt. Rode strook = Walsrit: stap opzij. Paarse ring = Stoomfluit: sta tegen hem aan of ver weg. "
                  "Fase 2 en 3: draai de drie stelkleppen (2x rechtsklik): pas dan voelt hij je klappen echt en hapert hij even."),
    "vonkenkoningin": ("De Vonkenkoningin", "Koningin van de losgeslagen vadskracht",
                       "Rode lijnen tussen de spoelen = bliksembogen. Rechtsklik een spoel om hem te aarden (20 s geen bogen). "
                       "Zweeft ze boven de toren? Aard de spoelen tot er hoogstens één geladen is: dan valt ze. Fase 3: paars teken = kettingbliksem, ga uit elkaar!"),
}
FASES = {"stoomwals": {2: "Ontspoord!", 3: "Volle stoom!"}, "vonkenkoningin": {2: "Kroonlading!", 3: "Kettingbliksem!"}}
DOELEN = {"stelklep": "Stelklep", "teslaspoel": "Teslaspoel"}
HUISDIEREN_TEKST = {
    "tandwielslakje": ("Tandwielslakje", "Een opwindslakje met een tandwiel als huisje. Neem hem mee naar huis: op je akker groeien de gewassen een beetje sneller.",
                       "Stel De Ontspoorde Stoomwals af (eerste keer)."),
    "koperen_uiltje": ("Koperen uiltje", "Een koperen nachtuiltje dat 's nachts bovenin de Teslatoren zat. Hoe-hoe-tik.",
                       "Kalmeer De Vonkenkoningin (eerste keer)."),
    "opwindmuisje": ("Opwindmuisje", "Draai aan het sleuteltje en hij rent rondjes om je heen.", "Zeldzaam: stel een Automaat-Bezorger af."),
    "stoomkikker": ("Stoomkikker", "Kwaak-pfff! Een kikkertje met een schoorsteentje.", "Zeldzaam: stel een Stoomkever af."),
    "dakduif": ("Dakduif", "Een duif van de dakterrassen. Hij koert als een stoomfluitje.", "Een quest in Vadswatt."),
    "roetkatje": ("Roetkatje", "Een zwart katje dat in een schoorsteen sliep. Laat roze pootjes achter.", "Een quest in Vadswatt."),
    "kanaaleend": ("Kanaaleend", "Een eend met een schipperspetje uit de Havenwijk. Kwak!", "Een quest in Vadswatt."),
    "schoorsteenrat": ("Schoorsteenrat", "Een rat met een hoge hoed en een borsteltje. Heel netjes.", "Een quest in Vadswatt."),
}
ENTITEITEN = {
    "demper": "Demper", "demper_toeteraar": "Demper-Toeteraar", "demper_rookguh": "Demper-Rookguh", "demper_posterplakker": "Demper-Posterplakker",
    "vonkje": "Vonkje", "vonkwezen": "Vonkwezen", "spoelvonk": "Spoelvonk", "kopervonk": "Kopervonk",
    "automaat_poetser": "Automaat-Poetser", "automaat_bezorger": "Automaat-Bezorger", "automaat_oogster": "Automaat-Oogster",
    "automaat_boor": "Automaat-Boor", "automaat_wachter": "Automaat-Wachter", "stoomkever": "Stoomkever",
}
TIPS = {
    "demper": "Een Demper van Wijsneus: rond hem valt het geluid weg. Rode kegel = zijn dempslag (je wordt duizelig). Hij vlucht als je wint.",
    "demper_toeteraar": "Zijn omgekeerde toeter zuigt geluid op. Paarse cirkel = stiltegolf: je voeten plakken. Loop eruit!",
    "demper_rookguh": "Hij gooit roetbommen (rode cirkel). Onder de helft verdwijnt hij in rook en duikt hij achter je op.",
    "demper_posterplakker": "Rode cirkel = een poster op je hoofd: even plakkerig. 'STIL IS SNEL', zegt de poster. Niet waar!",
    "vonkje": "Kleine vonkjes in groepjes. Ze zoemen om je heen en prikken als ze je raken.",
    "vonkwezen": "Een bol losgeslagen vadskracht. Rode streep = bliksemboog: stap opzij.",
    "spoelvonk": "Rode RING om hem heen = hij ontlaadt. Sta tegen hem aan of ver weg.",
    "kopervonk": "Uit de Kopermijn. Drie rode cirkeltjes = kopersplinters (een beetje giftig).",
    "automaat_poetser": "Een ontregelde poetsrobot. Rode cirkel om hem heen = hij gaat draaien: afstand!",
    "automaat_bezorger": "Hij gooit pakketjes (rode cirkel) en rijdt dan op je af. Stel hem af: soms wil een opwindmuisje mee!",
    "automaat_oogster": "Groot en traag. Brede rode kegel = maaiwerk. Ga achter hem staan.",
    "automaat_boor": "Hij boort zich in de grond en komt onder je weer op: rode cirkel = weg daar!",
    "automaat_wachter": "Een nachtwacht die stilstaat als een beeld... tot je dichtbij komt. Rode streep = zoeklicht: je staat even stil.",
    "stoomkever": "Rode kegel = stoomstoot, rode streep = hij ramt. Stel hem af: soms springt er een stoomkikker mee.",
}
LEIDERS = {"snor": "Opperdemper Snor", "kever_ketel": "Kever Ketel", "ouwe_ploeg": "Ouwe Ploeg", "boorbaas_bram": "Boorbaas Bram",
           "flits": "Spoelvonk Flits"}
STRATEN = {"pijpensteeg": "De Pijpensteeg", "glazen_passage": "De Glazen Passage", "tweelinghof": "Het Tweelinghof", "spoelplein": "Het Spoelplein",
           "ertsplein": "Het Ertsplein", "spiraalplein": "Het Spiraalplein", "kraanplein": "Het Kraanplein"}
VFX_AANVALLEN = {"walsrit": "Walsrit", "stoomfluit": "Stoomfluit", "spoelboog": "Spoelbogen", "kettingbliksem": "Kettingbliksem"}

Z = "vadsrijk.z7wezens."
TEKSTEN = {
    Z + "demper.weg.0": "Sssst! Dit komt in mijn stilterapport!",
    Z + "demper.weg.1": "De Kanselier hoort hiervan! ...zachtjes.",
    Z + "demper.weg.2": "Mijn demper! Mijn mooie demper!",
    Z + "demper.weg.3": "Stil is snel! Ik ben... weg!",
    Z + "afgesteld": "Poef! Afgesteld!",
    Z + "rookguh.achter": "Kiekeboe!",
    Z + "poster.geplakt": "Geplakt!",
    Z + "wachter.wakker": "Tik-tik... WIE DAAR?",
    Z + "huisdier.gevonden": "✦ Een nieuw huisdier wil met je mee: %s! (druk P)",
    Z + "set.stukken": "Set: %s (%s/%s gedragen)",
    Z + "set.monteur.2": "(2) Stevig gesleuteld: Verdediging +15 en Vads +86",
    Z + "set.monteur.4": "(4) Moertje erbij: Schade tegen bazen +8%%",
    Z + "set.monteur.6": "(6) Opgewonden: Aanvalssnelheid +6%%",
    Z + "set.uitvinder.2": "(2) Helder idee: Wijsheid +11",
    Z + "set.uitvinder.4": "(4) Proefopstelling: Heal-kracht +13",
    Z + "set.uitvinder.6": "(6) Vonkenregen: Elementschade +7%%",
    Z + "set.raderwacht.2": "(2) Raderwacht: Vads +130",
    Z + "set.raderwacht.4": "(4) Wachtronde: Schade tegen bazen +10%%",
    Z + "set.centralewacht.2": "(2) Drukmeter: Kritiek +4%%",
    Z + "set.centralewacht.4": "(4) Ketelzaal: Cooldownreductie +6%%",
    Z + "set.centralewacht.6": "(6) Stoomdruk: elke 20 s doet je volgende klap +40%% schade",
    Z + "set.stoomdruk": "Stoomdruk!",
    Z + "loot.guhddelijk": "✦ %s vond iets GUHDDELIJKS: %s!",
    # Stoomwals
    Z + "sw.gestopt": "De Stoomwals piept en stopt. Hij heeft je gezien!",
    Z + "sw.fase2": "ONTSPOORD!", Z + "sw.fase2.onder": "Draai de drie stelkleppen (2x rechtsklik)!",
    Z + "sw.fase3": "VOLLE STOOM!", Z + "sw.fase3.onder": "De kleppen weer, en kolenregen!",
    Z + "sw.kleppen": "Drie stelkleppen schieten open! De stoom beschermt hem: draai ze dicht.",
    Z + "sw.klep_half": "Nog één slag...",
    Z + "sw.klep_goed": "Stelklep afgesteld! (%s van de 3)",
    Z + "sw.hapert": "De Stoomwals hapert! NU raken!",
    Z + "sw.schild": "De stoom beschermt hem! Draai eerst de stelkleppen.",
    Z + "sw.blij": "Poef! Roze stoom! De Stoomwals toetert vrolijk... hij is weer afgesteld.",
    # Vonkenkoningin
    Z + "vk.fase2": "KROONLADING!", Z + "vk.fase2.onder": "Aard de spoelen om haar naar beneden te halen!",
    Z + "vk.fase3": "KETTINGBLIKSEM!", Z + "vk.fase3.onder": "Ga uit elkaar staan!",
    Z + "vk.kroon": "KROONLADING", Z + "vk.kroon.onder": "Aard de spoelen (rechtsklik)!",
    Z + "vk.immuun": "Ze hangt in haar kroonlading! Aard de spoelen.",
    Z + "vk.geaard": "Spoel geaard! (nog %s geladen)",
    Z + "vk.al_geaard": "Deze spoel is al geaard.",
    Z + "vk.gevallen": "De Vonkenkoningin valt uit de lucht! NU raken!",
    Z + "vk.ketting": "Kettingbliksem op %s! Ga uit elkaar!",
    Z + "vk.blij": "De Vonkenkoningin gloeit zacht roze. De spoelen zoemen een liedje.",
    # the Tandwielslakje at home
    Z + "slakje.sleutel": "✦ Het Tandwielslakje wil mee naar huis! Het Opwindsleuteltje zit in je tas: rechtsklik ermee op je akker.",
    Z + "slakje.geen": "Je hebt nog geen Tandwielslakje. Stel eerst De Ontspoorde Stoomwals af in Vadswatt.",
    Z + "slakje.alleen_thuis": "Het Opwindsleuteltje krijg je thuis, buiten het Vadsrijk.",
    Z + "slakje.heb_al": "Je hebt het Opwindsleuteltje al.",
    Z + "slakje.niet_rijk": "In het Vadsrijk loopt het slakje gewoon met je mee (druk P).",
    Z + "slakje.niet_van_jou": "Dit sleuteltje hoort bij iemand anders zijn slakje.",
    Z + "slakje.geen_plek": "Daar past het slakje niet.",
    Z + "slakje.gezet": "Het Tandwielslakje zit! Gewassen in de buurt groeien nu een beetje sneller.",
    Z + "slakje.weg": "Tik-tik... het slakje gaat even naar huis.",
    Z + "slakje.hoi.0": "Tik-tik! Het slakje is blij je te zien.",
    Z + "slakje.hoi.1": "Het slakje draait een rondje met zijn tandwiel.",
    Z + "slakje.hoi.2": "Pfff! Een roze stoomwolkje van blijdschap.",
    Z + "slakje.van_iemand": "Dit slakje helpt iemands akker. Tik-tik.",
    "item.guhs.tandwielslakje_sleutel": "Opwindsleuteltje",
    "item.guhs.tandwielslakje_sleutel.lore": "Rechtsklik op de grond: je Tandwielslakje komt daar zitten.",
    "item.guhs.tandwielslakje_sleutel.lore2": "Gewassen dichtbij groeien een beetje sneller. Shift-rechtsklik op het slakje: naar huis.",
    "entity.guhs.tandwielslakje_thuis": "Tandwielslakje",
    "entity.guhs.vr_nl_beest": "Beestje",
    "item.guhs.vr_z7_opwindveertje": "Opwindveertje",
}


def teksten():
    """{key: text} (Dutch; en_us gets the same)."""
    t = dict(TEKSTEN)
    for k, nl in ENTITEITEN.items():
        t[f"entity.guhs.vr_z7_mob_{k}"] = nl
    for k, tip in TIPS.items():
        t[Z + f"tip.{k}.titel"] = ENTITEITEN[k]
        t[Z + f"tip.{k}"] = tip
    for k, nl in LEIDERS.items():
        t[Z + f"leider.{k}"] = nl
    for k, nl in STRATEN.items():
        t[f"vadsrijk.kern.gebied.z7_stil_{k}"] = nl
    for s, nl in SETNAAM.items():
        t[Z + f"set.{s}"] = nl
    for k, (soort, nl, kleur, accent) in GEAR.items():
        t[f"item.guhs.vr_z7_mob_{k}"] = nl
        t[f"vadsrijk.loot.{k}"] = nl
    for k, regels in FLAVOUR.items():
        for i, r in enumerate(regels):
            t[f"vadsrijk.loot.{k}.flavour.{i}"] = "\"" + r + "\""
    for k, (nl, _i, fl) in WAPENS.items():
        t[f"item.guhs.vr_z7_{k}"] = nl
        t[f"vadsrijk.loot.{k}"] = nl
        for i, r in enumerate(fl):
            t[f"vadsrijk.loot.{k}.flavour.{i}"] = "\"" + r + "\""
    for k, (nl, _kleur, fl) in KRISTALLEN.items():
        t[f"item.guhs.vr_z7_kristal_{k}"] = nl
        t[f"item.guhs.vr_z7_kristal_{k}.flavour"] = fl
    for k, (nl, fl, effect, _i, _h) in BAAS_ITEMS.items():
        t[f"item.guhs.vr_z7_baas_{k}"] = nl
        t[f"vadsrijk.loot.z7baas_{k}"] = nl
        t[f"vadsrijk.loot.z7baas_{k}.flavour.0"] = "\"" + fl + "\""
        t[f"vadsrijk.bazen.effect.z7baas_{k}"] = effect
    for b, (nl, onder, tip) in BAZEN.items():
        t[f"entity.guhs.vr_z7_baas_{b}"] = nl
        t[Z + f"baas.{b}"] = nl
        t[Z + f"baas.{b}.onder"] = onder
        t[Z + f"tip.baas_{b}.titel"] = nl
        t[Z + f"tip.baas_{b}"] = tip
        for zone in ("z2bazen", "z3bazen"):   # (the zone-2/3 engine shows these too)
            t[f"vadsrijk.{zone}.tip.{b}.titel"] = nl
            t[f"vadsrijk.{zone}.tip.{b}"] = tip
        for f, regel in FASES.get(b, {}).items():
            t[f"vadsrijk.kern.beleving.fase.vr_z7_baas_{b}.{f}"] = f"Fase {f}: {regel}"
        t[f"item.guhs.vr_z7_baas_trofee_{b}"] = "Trofee: " + nl
    for k, nl in DOELEN.items():
        t[f"entity.guhs.vr_z7_baas_{k}"] = nl
    for k, nl in VFX_AANVALLEN.items():
        t[f"vadsrijk.vfx.aanval.{k}"] = nl
    for h, (naam, tekst, bron) in HUISDIEREN_TEKST.items():
        t[f"vadsrijk.huisdier.{h}.naam"] = naam
        t[f"vadsrijk.huisdier.{h}.tekst"] = tekst
        t[f"vadsrijk.huisdier.{h}.bron"] = bron
    for h, tekst in ALTIJD.items():
        t[f"vadsrijk.huisdier.{h}.altijd"] = tekst
    t["vadsrijk.huisdieren.altijd"] = "Eigen bonus (altijd): %s"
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


def _bewaar(pad, icoon):
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    if isinstance(icoon, Image.Image):
        vw._png(pad, icoon)
    elif hasattr(icoon, "png"):
        icoon.png(pad)
    else:
        vw._png(pad, Image.fromarray(np.asarray(icoon).astype(np.uint8)))


def _item(a, w, item, tex, icoon, handheld=False):
    _bewaar(os.path.join(a, "textures", "item", *tex.split("/")) + ".png", icoon)
    parent = "minecraft:item/handheld" if handheld else "minecraft:item/generated"
    w(os.path.join(a, "items", item + ".json"), {"model": {"type": "minecraft:model", "model": "guhs:item/" + item}})
    w(os.path.join(a, "models", "item", item + ".json"), {"parent": parent, "textures": {"layer0": "guhs:item/" + tex}})


def _alpha(img):
    return z4._alpha(img)


def _veertje():
    d = Doek()
    for i in range(5):
        d.disc(8, 3 + i * 2.2, 2.6 - i * 0.2, (230, 188, 96))
        d.disc(8, 3 + i * 2.2, 1.4 - i * 0.1, (170, 120, 60))
    d.disc(8, 13.5, 1, (255, 120, 206))
    d.schaduw()
    return d.rand()


def _sleuteltje():
    d = Doek()
    d.rect(7, 3, 8, 12, (230, 188, 96))
    d.disc(5, 3.5, 2.3, (230, 188, 96))
    d.disc(10.5, 3.5, 2.3, (230, 188, 96))
    d.disc(5, 3.5, 1, (120, 80, 40))
    d.disc(10.5, 3.5, 1, (120, 80, 40))
    d.disc(8, 13, 2.2, (214, 132, 80))
    d.disc(8, 13, 1.0, (255, 120, 206))
    d.schaduw()
    return d.rand()


def _met_vfx(anims, m):
    """Merges t-vfx's six generic boss anims (vfx_windup, ...) in: a boss without them crashes the client."""
    anims = dict(anims)
    anims.update(vfx.generiek({b["name"] for b in m.bones}))
    return anims


def assets(a, w=vw._schrijf_json):
    geo = os.path.join(a, "geckolib", "models", "entity")
    ani = os.path.join(a, "geckolib", "animations", "entity")
    tex_dir = os.path.join(a, "textures", *SUB.split("/"))
    btex = os.path.join(a, "textures", *BSUB.split("/"))
    n = 0
    for i, (naam, maak) in enumerate(WEZENS):
        with z4._v2():
            m, anims, pal, glow = maak()
        anims = z4._naloop(m, z2.leg_anims(m, anims))
        controleer(naam, m, anims, NODIG[naam])
        w(os.path.join(geo, *SUB.split("/"), naam + ".geo.json"), m.geo())
        w(os.path.join(ani, *SUB.split("/"), naam + ".animation.json"), anim_bestand(anims))
        if naam in DEMPERS:
            tex = z2.schilder(m, pal, 7400 + i)
            blij = tex
        elif naam in VONKEN:
            tex = vw.schilder(m, pal, "blij", 7400 + i, False)
            blij = tex
        else:
            tex = vw.schilder(m, pal, "blij", 7400 + i, True)             # in the silence: dull and grumpy
            blij = vw.schilder(m, pal, "blij", 7400 + i, False)           # set right: shiny copper, pink glow
        vw._png(os.path.join(tex_dir, naam + ".png"), tex)
        vw._png(os.path.join(tex_dir, naam + "_blij.png"), blij)
        vw._png(os.path.join(tex_dir, naam + "_gloed.png"), vw.gloed(m, glow, 7500 + i))
        vw._png(os.path.join(tex_dir, naam + "_elite.png"), vw.elite_gloed(tex))
        n += 1
    # the pets' shared animation (root only) + their own little models
    huis = {"idle": anim(1.6, {"root": {"position": kf([(0, (0, 0, 0)), (0.8, (0, 0.8, 0)), (1.6, (0, 0, 0))])}}),
            "hop": anim(0.5, {"root": {"position": kf([(0, (0, 0, 0)), (0.25, (0, 3, 0)), (0.5, (0, 0, 0))])}}),
            "sprong": een(0.6, {"root": {"position": kf([(0, (0, 0, 0)), (0.3, (0, 6, 0)), (0.6, (0, 0, 0))]),
                                         "rotation": kf([(0, (0, 0, 0)), (0.6, (0, 360, 0))])}})}
    w(os.path.join(ani, *SUB.split("/"), "huisdier.animation.json"), anim_bestand(huis))
    for i, (pet, maak) in enumerate(HUISDIEREN):
        with z4._v2():
            m, pal, glow = maak()
        w(os.path.join(geo, *SUB.split("/"), "huisdier_" + pet + ".geo.json"), m.geo())
        vw._png(os.path.join(tex_dir, "huisdier_" + pet + ".png"), vw.schilder(m, pal, "blij", 7600 + i, False))
        vw._png(os.path.join(tex_dir, "huisdier_" + pet + "_glowmask.png"), _alpha(vw.gloed(m, glow, 7650 + i)))
    # bosses (+ the vfx anims) and objects
    for naam, maak, nodig, gl in (("stoomwals", m_stoomwals, ["idle", "walk", "rit", "fluit", "kolen", "hapert", "blij"],
                                   {"gloed": (255, 110, 200), "glas": (150, 80, 130)}),
                                  ("vonkenkoningin", m_vonkenkoningin, ["idle", "walk", "boog", "kroon", "ketting", "val", "blij"],
                                   {"gloed": (255, 110, 200), "kern": (255, 230, 250), "jurk": (200, 70, 160), "straal": (255, 200, 240)})):
        with z4._v2():
            m, anims, pal = maak()
        controleer(naam, m, anims, nodig)
        anims = _met_vfx(anims, m)
        w(os.path.join(geo, f"vr_z7_baas_{naam}.geo.json"), m.geo())
        w(os.path.join(ani, f"vr_z7_baas_{naam}.animation.json"), anim_bestand(anims))
        grauw = naam == "stoomwals"
        basis = vw.schilder(m, pal, "blij", 7700 + len(naam), grauw)
        vw._png(os.path.join(btex, naam + ".png"), basis)
        vw._png(os.path.join(btex, naam + "_glowmask.png"), _alpha(vw.gloed(m, gl if not grauw else {"gloed": (255, 110, 200)}, 7750)))
        blij = vw.schilder(m, pal, "blij", 7700 + len(naam), False)
        vw._png(os.path.join(btex, naam + "_blij.png"), blij)
        vw._png(os.path.join(btex, naam + "_blij_glowmask.png"), _alpha(vw.gloed(m, gl, 7760)))
        n += 1
    for naam, maak, gloed in (("stelklep", m_stelklep, {"rood": (200, 60, 80)}), ("teslaspoel", m_teslaspoel, {"gloed": (255, 110, 200), "bol": (200, 120, 200)})):
        with z4._v2():
            m, anims, pal = maak()
        controleer(naam, m, anims, ["idle", "klop"])
        w(os.path.join(geo, f"vr_z7_baas_{naam}.geo.json"), m.geo())
        w(os.path.join(ani, f"vr_z7_baas_{naam}.animation.json"), anim_bestand(_met_vfx(anims, m)))
        vw._png(os.path.join(btex, naam + ".png"), vw.schilder(m, pal, "blij", 7800 + len(naam), False))
        vw._png(os.path.join(btex, naam + "_glowmask.png"), _alpha(vw.gloed(m, gloed, 7850)))
        uit = dict(pal)
        if naam == "stelklep":
            uit["rood"] = ((90, 200, 120), "glans", None)   # turned: green
            uitgloed = {"rood": (60, 200, 100)}
        else:
            uit["gloed"] = ((90, 86, 96), None, None)   # grounded: dark
            uit["bol"] = ((150, 150, 160), None, None)
            uitgloed = {}
        vw._png(os.path.join(btex, naam + "_uit.png"), vw.schilder(m, uit, "blij", 7800 + len(naam), False))
        vw._png(os.path.join(btex, naam + "_uit_glowmask.png"), _alpha(vw.gloed(m, uitgloed, 7860)))
    # ---- items ----------------------------------------------------------------------------------------------------------------
    for i, (k, (soort, nl, kleur, accent)) in enumerate(GEAR.items()):
        if soort in ("hoofd", "borst", "benen", "voeten"):
            icoon = vw.icoon(soort, kleur, accent, None, 7900 + i)
        elif soort in ("ring", "ketting", "oorbel"):
            icoon = z2.sieraad_icoon(soort, kleur, accent, 7900 + i)
        else:
            icoon = z4.nieuw_icoon(soort, kleur, accent, 7900 + i)
        _item(a, w, "vr_z7_mob_" + k, f"{SUB}/{k}", icoon)
    for k, (nl, icoon, _fl) in WAPENS.items():
        _item(a, w, "vr_z7_" + k, f"{SUB}/{k}", icoon(), handheld=True)
    for i, (k, (nl, kleur, _fl)) in enumerate(KRISTALLEN.items()):
        _item(a, w, "vr_z7_kristal_" + k, f"{SUB}/kristal_{k}", kristal(kleur, i + 7))
    for k, (nl, fl, effect, icoon, hand) in BAAS_ITEMS.items():
        _item(a, w, "vr_z7_baas_" + k, f"{BSUB}/{k}", icoon(), handheld=hand)
    for i, b in enumerate(("stoomwals", "vonkenkoningin")):
        _item(a, w, "vr_z7_baas_trofee_" + b, f"{BSUB}/trofee_{b}", z3.trofee_icoon(((214, 132, 80), (255, 150, 220))[i], 7990 + i))
    _item(a, w, "vr_z7_opwindveertje", f"{SUB}/opwindveertje", _veertje())
    _item(a, w, "tandwielslakje_sleutel", f"{SUB}/tandwielslakje_sleutel", _sleuteltje())
    nl_assets(a, w)
    return n


def uiterlijken(a, w=vw._schrijf_json):
    """The worn look of every armour piece (head/chest/legs/feet): vanilla iron tinted (needs the minecraft jar in build/)."""
    import zipfile
    from io import BytesIO
    import glob
    jars = sorted(glob.glob(os.path.join("build", "moddev", "artifacts", "minecraft-patched-26.1.2*.jar")))
    bron = {}
    if jars:
        with zipfile.ZipFile(jars[-1]) as zf:
            for laag in ("humanoid", "humanoid_leggings"):
                bron[laag] = Image.open(BytesIO(zf.read(f"assets/minecraft/textures/entity/equipment/{laag}/iron.png"))).convert("RGBA")
    for hid, (soort, _nl, kleur, _k2) in GEAR.items():
        if soort not in ("hoofd", "borst", "benen", "voeten"):
            continue
        uid = "vr_z7_mob_" + hid
        w(os.path.join(a, "equipment", uid + ".json"), {"layers": {"humanoid": [{"texture": "guhs:" + uid}], "humanoid_leggings": [{"texture": "guhs:" + uid}]}})
        for laag in ("humanoid", "humanoid_leggings"):
            doel = os.path.join(a, "textures", "entity", "equipment", laag, uid + ".png")
            if laag not in bron:
                if not os.path.exists(doel):
                    print("vadsrijk_u_z7wezens: no minecraft jar (run a gradle build first) for", doel)
                continue
            img = bron[laag].copy()
            px = img.load()
            for y in range(img.height):
                for x in range(img.width):
                    r, g, b, al = px[x, y]
                    l = min(1.0, (0.3 * r + 0.59 * g + 0.11 * b) / 255 * 1.15)
                    px[x, y] = (int(kleur[0] * l), int(kleur[1] * l), int(kleur[2] * l), al)
            os.makedirs(os.path.dirname(doel), exist_ok=True)
            img.save(doel)


def build(h):
    assets(h.A, h.w)
    uiterlijken(h.A, h.w)
    for k, v in teksten().items():
        h.lang(k, v, v)   # (make_v2.lang(key, en, nl): en_us gets the same Dutch)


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
    print(f"vadsrijk_u_z7wezens: {n} creature/boss models, {len(HUISDIEREN)} pets, {len(GEAR) + len(WAPENS)} gear items, {len(t)} texts")


if __name__ == "__main__":
    _direct()
