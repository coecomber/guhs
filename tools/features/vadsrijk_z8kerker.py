"""
Zone 8 Het Ridderrijk, slice bazen en kerker (Java: feature/vadsrijk/zone8/bazen + kerker): the field bosses De Roestige Reus and De
draak met heimwee, the dungeon De Kroonruine (De Deurwachters, De Kruimelwacht, Het Lege Harnas).
  * the models and textures are made by tools/vadsrijk/zone8/bazenmodellen.py (from the chosen concepts) and are NOT touched here;
  * this module: the animations on their bones (+ the six generic vfx_* moves: GeckoLib crashes the client on a missing triggered
    animation), the icons of the named items and trophies, the Oliekannetje block, all texts (Dutch; en_us the same Dutch).

Standalone (from the project root): PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_z8kerker.py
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
    from features import vadsrijk_t_vfx as tvfx
    from features.vadsrijk_economie import Doek, zwaard, boog, staf
except ImportError:                                   # (run as a script from the project root)
    sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
    from features import vadsrijk_wezens as vw
    from features import vadsrijk_z2_wezens as z2
    from features import vadsrijk_z3_wezens as z3
    from features import vadsrijk_t_z4wezens as z4
    from features import vadsrijk_t_vfx as tvfx
    from features.vadsrijk_economie import Doek, zwaard, boog, staf

from vadsrijk import geckodraai

kf, anim, anim_bestand = vw.kf, vw.anim, vw.anim_bestand
B, K = "vadsrijk.z8bazen.", "vadsrijk.z8kerker."
SUB = "vadsrijk/zone8/bazen"


# ==================================================================================================================== animations
def rot(*paren):
    return {"rotation": kf(paren)}


def pose(p, extra=None, t=2.0, adem=1.2):
    """A held pose {bone: {"rot": .., "pos": ..}} as a loop, with a little breath on the bones of `extra`."""
    uit = {}
    for b, q in p.items():
        d = {}
        if "rot" in q:
            d["rotation"] = kf([(0, q["rot"]), (t, q["rot"])])
        if "pos" in q:
            d["position"] = kf([(0, q["pos"]), (t, q["pos"])])
        uit[b] = d
    for b, as_ in (extra or {}).items():
        r = p.get(b, {}).get("rot", [0, 0, 0])
        m = [r[j] + (adem if j == as_ else 0) for j in range(3)]
        uit.setdefault(b, {})["rotation"] = kf([(0, r), (t / 2, m), (t, r)])
    return anim(t, uit)


def plus(a, b):
    return [a[i] + b[i] for i in range(3)]


def eenmalig(t, bones):
    return anim(t, bones, loop=False)


def slinger(b, t, hoek, as_=0, basis=(0, 0, 0), fase=0.0, stappen=8):
    """A smooth swing round basis."""
    import math
    r = []
    for i in range(stappen + 1):
        s = math.sin((i / stappen + fase) * 2 * math.pi) * hoek
        r.append((round(t * i / stappen, 4), [basis[j] + (s if j == as_ else 0) for j in range(3)]))
    return {b: {"rotation": kf(r)}}


def zweef(b, t, hoog, fase=0.0, stappen=8):
    import math
    r = []
    for i in range(stappen + 1):
        s = math.sin((i / stappen + fase) * 2 * math.pi) * hoog
        r.append((round(t * i / stappen, 4), [0, s, 0]))
    return {b: {"position": kf(r)}}


def samen(*ds):
    uit = {}
    for d in ds:
        for b, k in d.items():
            uit.setdefault(b, {}).update(k)
    return uit


# De Roestige Reus: the poses of the concept (g_ridder2.A_*), + lying on his face
R_STAAT = {"arm_l": {"rot": [-58, 0, 24]}, "arm_r": {"rot": [-58, 0, -24]}, "onderarm_l": {"rot": [-18, 0, 22]}, "onderarm_r": {"rot": [-18, 0, -22]}, "hoofd": {"rot": [4, 0, 0]}}
R_SLAAP = dict(R_STAAT, hoofd={"rot": [20, 0, 0]}, romp={"rot": [3, 0, 0]})
R_BUIGT = {"heup": {"pos": [0, -17, 12]}, "leg_l": {"rot": [-88, -10, 0]}, "leg_r": {"rot": [-88, 10, 0]}, "knie_l": {"rot": [88, 0, 0]}, "knie_r": {"rot": [88, 0, 0]},
           "romp": {"rot": [64, 0, 0]}, "hoofd": {"rot": [-34, 0, 0]}, "arm_l": {"rot": [40, 0, -58]}, "arm_r": {"rot": [-70, 0, 30]},
           "onderarm_r": {"rot": [-60, 0, 60]}, "onderarm_l": {"rot": [-16, 0, 0]}}
R_ZIT = {"heup": {"pos": [0, -35, 6]}, "leg_l": {"rot": [-89, -14, 0]}, "leg_r": {"rot": [-89, 14, 0]}, "knie_l": {"rot": [2, 0, 0]}, "knie_r": {"rot": [2, 0, 0]},
         "arm_l": {"rot": [-12, 0, -16]}, "arm_r": {"rot": [-12, 0, 16]}, "onderarm_l": {"rot": [-30, 0, 0]}, "onderarm_r": {"rot": [-30, 0, 0]}, "hoofd": {"rot": [-6, 0, 6]}}
R_LIGT = {"heup": {"rot": [84, 0, 0], "pos": [0, -24, -20]}, "leg_l": {"rot": [-4, 0, -6]}, "leg_r": {"rot": [-4, 0, 6]}, "hoofd": {"rot": [-30, 0, 0]},
          "arm_l": {"rot": [-150, 0, -30]}, "arm_r": {"rot": [-150, 0, 30]}}


def a_reus():
    s = R_STAAT
    al, ar = s["arm_l"]["rot"], s["arm_r"]["rot"]
    stap = samen(slinger("leg_l", 2.4, 14), slinger("leg_r", 2.4, -14), slinger("knie_l", 2.4, 8, basis=(6, 0, 0), fase=.25), slinger("knie_r", 2.4, 8, basis=(6, 0, 0), fase=.75),
                 {"heup": {"position": kf([(0, (0, 0, 0)), (.6, (0, -1.6, 0)), (1.2, (0, 0, 0)), (1.8, (0, -1.6, 0)), (2.4, (0, 0, 0))])}},
                 slinger("romp", 2.4, 2.5, as_=2), slinger("hoofd", 2.4, 3, as_=1, basis=(4, 0, 0)),
                 {"arm_l": {"rotation": kf([(0, al), (2.4, al)])}, "arm_r": {"rotation": kf([(0, ar), (2.4, ar)])},
                  "onderarm_l": {"rotation": kf([(0, s["onderarm_l"]["rot"]), (2.4, s["onderarm_l"]["rot"])])},
                  "onderarm_r": {"rotation": kf([(0, s["onderarm_r"]["rot"]), (2.4, s["onderarm_r"]["rot"])])}})

    def stamp(q):
        l, k = "leg_" + q, "knie_" + q
        z = 3 if q == "l" else -3
        return eenmalig(1.7, {l: rot((0, (0, 0, 0)), (.9, (-46, 0, 0)), (1.45, (-50, 0, 0)), (1.6, (4, 0, 0)), (1.7, (0, 0, 0))),
                              k: rot((0, (0, 0, 0)), (.9, (40, 0, 0)), (1.45, (44, 0, 0)), (1.6, (0, 0, 0)), (1.7, (0, 0, 0))),
                              "romp": rot((0, (0, 0, 0)), (.9, (-4, 0, z)), (1.45, (-5, 0, z)), (1.62, (6, 0, 0)), (1.7, (0, 0, 0)))})
    return {
        "idle": pose(s, {"romp": 0, "hoofd": 1}, 3.2, 1.6),
        "walk": anim(2.4, stap),
        "slaap": pose(R_SLAAP, None, 2.0),
        "buigt": pose(R_BUIGT, {"hoofd": 1}, 2.4, 3),
        "ligt": pose(R_LIGT, {"hoofd": 1}, 1.6, 5),
        "zit": pose(R_ZIT, {"hoofd": 2, "romp": 0}, 3.6, 2.2),
        "aanval": eenmalig(.9, {"leg_r": rot((0, (0, 0, 0)), (.3, (18, 0, 0)), (.5, (-36, 0, 0)), (.9, (0, 0, 0))), "romp": rot((0, (0, 0, 0)), (.5, (-4, 0, 0)), (.9, (0, 0, 0)))}),
        "stamp_l": stamp("l"),
        "stamp_r": stamp("r"),
        "veeg": eenmalig(2.1, {"romp": rot((0, (0, 0, 0)), (1.2, (4, 46, 0)), (1.5, (4, 50, 0)), (1.75, (8, -52, 0)), (2.1, (0, 0, 0))),
                               "arm_r": rot((0, ar), (1.2, (-84, 0, 30)), (1.75, (-84, 0, -30)), (2.1, ar)),
                               "arm_l": rot((0, al), (1.2, (-84, 0, 40)), (1.75, (-84, 0, 0)), (2.1, al)),
                               "zwaard": {"rotation": kf([(0, (0, 0, 0)), (1.0, (-84, 0, 0)), (1.8, (-84, 0, 0)), (2.1, (0, 0, 0))]),
                                          "position": kf([(0, (0, 0, 0)), (1.0, (0, 54, -34)), (1.8, (0, 54, -34)), (2.1, (0, 0, 0))])}}),
        "roep": eenmalig(1.6, {"arm_r": rot((0, ar), (.4, (-160, 0, -10)), (1.2, (-160, 0, -10)), (1.6, ar)),
                               "hoofd": rot((0, (4, 0, 0)), (.4, (-10, 0, 0)), (.8, (-10, 8, 0)), (1.2, (-10, -8, 0)), (1.6, (4, 0, 0)))}),
        "op": eenmalig(1.2, {"hoofd": rot((0, (30, 0, 0)), (.5, (-8, 0, 0)), (.7, (-8, 14, 0)), (.9, (-8, -14, 0)), (1.2, (4, 0, 0))),
                             "romp": rot((0, (14, 0, 0)), (.5, (-5, 0, 0)), (1.2, (0, 0, 0)))}),
    }


def a_draak():
    return {
        "idle": anim(3.0, samen({"body": {"scale": kf([(0, (1, 1, 1)), (1.5, (1.02, .985, 1.02)), (3, (1, 1, 1))])}}, slinger("tail", 3, 4, 1), slinger("hoofd", 3, 3, 2),
                                slinger("vleugel_l", 3, 4, 2), slinger("vleugel_r", 3, -4, 2))),
        "walk": anim(1.0, samen({"root": {"position": kf([(0, (0, 0, 0)), (.25, (0, 4, 0)), (.5, (0, 0, 0)), (.75, (0, 4, 0)), (1, (0, 0, 0))])}}, slinger("root", 1.0, 5, 2),
                                slinger("leg_l", 1, 22), slinger("leg_r", 1, -22), slinger("tail", 1, 10, 1))),
        "aanval": eenmalig(.7, {"arm_r": rot((0, (0, 0, 0)), (.25, (-80, 0, 0)), (.4, (20, 0, 0)), (.7, (0, 0, 0))), "body": rot((0, (0, 0, 0)), (.4, (10, 0, 0)), (.7, (0, 0, 0)))}),
        "snik": eenmalig(1.4, {"hoofd": rot((0, (0, 0, 0)), (.2, (-14, 0, 0)), (.4, (10, 0, 0)), (.6, (-10, 0, 0)), (.8, (10, 0, 0)), (1.4, (0, 0, 0))),
                               "body": {"scale": kf([(0, (1, 1, 1)), (.2, (.96, 1.06, .96)), (.4, (1.05, .95, 1.05)), (.7, (.97, 1.04, .97)), (1.4, (1, 1, 1))])}}),
        "zucht": eenmalig(2.0, {"hoofd": rot((0, (0, 0, 0)), (1.1, (-30, 0, 0)), (1.35, (-34, 0, 0)), (1.5, (18, 0, 0)), (2, (0, 0, 0))),
                                "body": {"scale": kf([(0, (1, 1, 1)), (1.35, (1.1, 1.08, 1.1)), (1.5, (.95, .97, .95)), (2, (1, 1, 1))])},
                                "vleugel_l": rot((0, (0, 0, 0)), (1.3, (0, -30, 0)), (2, (0, 0, 0))), "vleugel_r": rot((0, (0, 0, 0)), (1.3, (0, 30, 0)), (2, (0, 0, 0)))}),
        "staart": eenmalig(1.8, {"root": rot((0, (0, 0, 0)), (1.2, (0, 24, 0)), (1.6, (0, -336, 0)), (1.8, (0, -360, 0))), "tail": rot((0, (0, 0, 0)), (1.2, (0, 20, 0)), (1.8, (0, 0, 0)))}),
        "knuffel": eenmalig(2.6, {"arm_l": rot((0, (0, 0, 0)), (.5, (-40, 0, -70)), (2.2, (-40, 0, -70)), (2.6, (0, 0, 0))),
                                  "arm_r": rot((0, (0, 0, 0)), (.5, (-40, 0, 70)), (2.2, (-40, 0, 70)), (2.6, (0, 0, 0))), "hoofd": rot((0, (0, 0, 0)), (.5, (0, 0, 10)), (2.2, (0, 0, -10)), (2.6, (0, 0, 0)))}),
        "lied": eenmalig(3.6, samen({"hoofd": rot((0, (0, 0, 0)), (.4, (-34, 0, 0)), (1.2, (-34, 0, 12)), (2.2, (-34, 0, -12)), (3.2, (-34, 0, 0)), (3.6, (0, 0, 0)))},
                                    {"body": {"scale": kf([(0, (1, 1, 1)), (.6, (1.06, 1.04, 1.06)), (1.6, (1, 1, 1)), (2.6, (1.06, 1.04, 1.06)), (3.6, (1, 1, 1))])}})),
    }


H_DELEN = ["laars_l", "laars_r", "borst", "schouder_l", "schouder_r", "hand_r", "hand_l", "helm", "cape", "lichtjes"]


def a_harnas():
    zwevend = samen(*[zweef(b, 3.2, .8 + .25 * (i % 3), fase=i / len(H_DELEN)) for i, b in enumerate(H_DELEN)])
    uit = {}
    weg = {"laars_l": (22, 0, 20), "laars_r": (-24, 0, 16), "borst": (0, -6, 0), "schouder_l": (30, 10, -14), "schouder_r": (-30, 14, -10), "hand_r": (-36, 2, -20),
           "hand_l": (38, -4, -18), "helm": (6, 16, 10), "cape": (0, 10, 26), "lichtjes": (0, 4, 0)}
    import math
    for i, (b, v) in enumerate(weg.items()):
        r = []
        for k in range(9):
            h = (k / 8 + i / 10) * 2 * math.pi
            r.append((round(4 * k / 8, 3), (v[0] + 4 * math.cos(h), v[1] + 3 * math.sin(h), v[2] + 4 * math.sin(h))))
        uit[b] = {"position": kf(r), "rotation": kf([(0, (0, 0, 0)), (2, (0, 180 if i % 2 else -180, 0)), (4, (0, 360 if i % 2 else -360, 0))])}
    inval = {b: {"position": kf([(0, plus(v, (0, 0, 0))), (.25, tuple(q * .35 for q in v)), (.4, (0, 0, 0)), (.5, (0, 1.2, 0)), (.6, (0, 0, 0))])} for b, v in weg.items()}
    wacht = {b: {"position": kf([(0, (v[0] * .3, min(0, -6 if b in ("helm", "borst", "schouder_l", "schouder_r", "hand_r") else 0), v[2] * .25)),
                                 (2, (v[0] * .3, min(0, -6 if b in ("helm", "borst", "schouder_l", "schouder_r", "hand_r") else 0) - .6, v[2] * .25)),
                                 (4, (v[0] * .3, min(0, -6 if b in ("helm", "borst", "schouder_l", "schouder_r", "hand_r") else 0), v[2] * .25))])} for b, v in weg.items() if b != "hand_l"}
    wacht["hand_l"] = {"position": kf([(0, (8, -8, -22)), (4, (8, -8, -22))]),
                       "rotation": kf([(0, (0, 0, 0)), (.3, (-14, 0, 0)), (.6, (0, 0, 0)), (.9, (-14, 0, 0)), (1.2, (0, 0, 0)), (4, (0, 0, 0))])}   # it drums
    wacht["helm"]["rotation"] = kf([(0, (14, 0, 10)), (2, (18, 0, 6)), (4, (14, 0, 10))])
    return {
        "idle": anim(3.2, zwevend),
        "walk": anim(1.2, samen(*[zweef(b, 1.2, 1.2, fase=i / 10) for i, b in enumerate(H_DELEN)], slinger("laars_l", 1.2, 26), slinger("laars_r", 1.2, -26), slinger("cape", 1.2, 8))),
        "wacht": anim(4.0, wacht),
        "uiteen": anim(4.0, uit),
        "blij": anim(1.2, samen({"root": {"position": kf([(0, (0, 0, 0)), (.3, (0, 5, 0)), (.6, (0, 0, 0)), (.9, (0, 5, 0)), (1.2, (0, 0, 0))])}}, slinger("helm", 1.2, 12, 2),
                                {"hand_l": rot((0, (-120, 0, 0)), (.6, (-150, 0, 0)), (1.2, (-120, 0, 0))), "hand_r": rot((0, (-120, 0, 0)), (.6, (-150, 0, 0)), (1.2, (-120, 0, 0)))})),
        "aanval": eenmalig(.7, {"hand_l": {"position": kf([(0, (0, 0, 0)), (.25, (0, 6, 6)), (.4, (0, -2, -14)), (.7, (0, 0, 0))])}}),
        "mes": eenmalig(2.0, {"hand_r": {"rotation": kf([(0, (0, 0, 0)), (1.1, (-60, 60, 0)), (1.4, (-64, 70, 0)), (1.6, (-50, -80, 0)), (2, (0, 0, 0))]),
                                         "position": kf([(0, (0, 0, 0)), (1.4, (-6, 10, 0)), (1.6, (14, 0, -14)), (2, (0, 0, 0))])},
                              "borst": rot((0, (0, 0, 0)), (1.4, (0, 24, 0)), (1.6, (0, -24, 0)), (2, (0, 0, 0)))}),
        "hand": eenmalig(2.2, {"hand_l": {"position": kf([(0, (0, 0, 0)), (1.2, (0, 30, -8)), (1.5, (0, -14, -26)), (2.2, (0, 0, 0))])},
                               "hand_r": {"position": kf([(0, (0, 0, 0)), (1.6, (0, 30, -8)), (2.0, (0, -10, -24)), (2.2, (0, 0, 0))])}}),
        "laars": eenmalig(3.0, {"laars_l": {"position": kf([(0, (0, 0, 0)), (.4, (0, 8, -14)), (.8, (0, 0, -30)), (1.4, (0, 8, -44)), (2, (0, 0, -60)), (3, (0, 0, 0))])},
                                "laars_r": {"position": kf([(0, (0, 0, 0)), (.8, (0, 8, -20)), (1.2, (0, 0, -38)), (1.8, (0, 8, -52)), (2.4, (0, 0, -68)), (3, (0, 0, 0))])}}),
        "helm": eenmalig(3.4, {"helm": {"position": kf([(0, (0, 0, 0)), (1.2, (0, -34, -6)), (1.4, (0, -38, -8)), (2.2, (0, -38, -140)), (2.6, (0, -38, -140)), (3.2, (0, -38, -8)), (3.4, (0, 0, 0))]),
                                        "rotation": kf([(0, (0, 0, 0)), (1.4, (0, 0, 0)), (2.2, (-720, 0, 0)), (2.6, (-720, 0, 0)), (3.2, (0, 0, 0)), (3.4, (0, 0, 0))])}}),
        "samen": eenmalig(.6, inval),
        "roep": eenmalig(1.6, {"helm": rot((0, (0, 0, 0)), (.4, (-24, 0, 0)), (1.2, (-24, 0, 0)), (1.6, (0, 0, 0))), "hand_l": rot((0, (0, 0, 0)), (.4, (-110, 0, 0)), (1.2, (-110, 0, 0)), (1.6, (0, 0, 0)))}),
    }


def a_deurwachters():
    def beide(f):
        return samen(f("l_"), f("r_"))
    loop = beide(lambda p: samen(slinger(p + "laars_l", .9, 30, fase=0 if p == "l_" else .5), slinger(p + "laars_r", .9, -30, fase=0 if p == "l_" else .5),
                                 zweef(p + "body", .45, .7, fase=0 if p == "l_" else .5)))
    return {
        "idle": anim(2.6, samen(zweef("l_body", 2.6, .4), zweef("r_body", 2.6, .4, fase=.5), slinger("l_helm", 2.6, 12, 1), slinger("r_helm", 2.6, -12, 1))),
        "walk": anim(.9, loop),
        "aanval": eenmalig(.7, beide(lambda p: {p + "body": rot((0, (0, 0, 0)), (.25, (-10, 0, 0)), (.4, (22, 0, 0)), (.7, (0, 0, 0)))})),
        "hak_l": eenmalig(1.7, {"r_hand_l": rot((0, (0, 0, 0)), (.9, (-70, 0, 0)), (1.15, (-76, 0, 0)), (1.3, (60, 0, 0)), (1.7, (0, 0, 0))),
                                "r_body": rot((0, (0, 0, 0)), (1.15, (-10, 0, 0)), (1.3, (16, 0, 0)), (1.7, (0, 0, 0)))}),
        "hak_r": eenmalig(1.7, {"l_hand_r": rot((0, (0, 0, 0)), (.9, (-70, 0, 0)), (1.15, (-76, 0, 0)), (1.3, (60, 0, 0)), (1.7, (0, 0, 0))),
                                "l_body": rot((0, (0, 0, 0)), (1.15, (-10, 0, 0)), (1.3, (16, 0, 0)), (1.7, (0, 0, 0)))}),
        "buig": eenmalig(2.0, beide(lambda p: {p + "body": rot((0, (0, 0, 0)), (1.1, (-8, 0, 0)), (1.5, (46, 0, 0)), (1.7, (46, 0, 0)), (2, (0, 0, 0)))})),
        "dans": eenmalig(2.2, {"root": rot((0, (0, 0, 0)), (1.4, (0, 0, 0)), (2.2, (0, 360, 0)))}),
        "val": eenmalig(5.0, {"l_body": rot((0, (0, 0, 0)), (.3, (0, 0, -50)), (4.4, (0, 0, -50)), (5, (0, 0, 0))), "r_body": rot((0, (0, 0, 0)), (.3, (0, 0, 50)), (4.4, (0, 0, 50)), (5, (0, 0, 0))),
                              "l_helm": rot((0, (0, 0, 0)), (.3, (0, 0, 30)), (4.4, (0, 60, 30)), (5, (0, 0, 0))), "r_helm": rot((0, (0, 0, 0)), (.3, (0, 0, -30)), (4.4, (0, -60, -30)), (5, (0, 0, 0)))}),
    }


def a_kruimels():
    return {
        "idle": anim(2.2, samen(zweef("body", 2.2, .4), slinger("hand_r", 2.2, 8, 1), slinger("helm", 2.2, 6, 1))),
        "walk": anim(.8, samen(slinger("laars_l", .8, 32), slinger("laars_r", .8, -32), zweef("body", .4, .7), slinger("hand_r", .8, 16, 1))),
        "aanval": eenmalig(.6, {"hand_r": rot((0, (0, 0, 0)), (.2, (-60, 0, 0)), (.35, (30, 0, 0)), (.6, (0, 0, 0)))}),
        "veeg": eenmalig(1.8, {"hand_r": rot((0, (0, 0, 0)), (.9, (-20, 70, 0)), (1.15, (-20, 80, 0)), (1.35, (-10, -80, 0)), (1.8, (0, 0, 0))),
                               "body": rot((0, (0, 0, 0)), (1.15, (0, 40, 0)), (1.35, (0, -46, 0)), (1.8, (0, 0, 0)))}),
        "stof": eenmalig(1.8, {"root": rot((0, (0, 0, 0)), (1.0, (0, 30, 0)), (1.5, (0, -330, 0)), (1.8, (0, -360, 0)))}),
        "schud": eenmalig(1.2, {"hand_l": rot((0, (0, 0, 0)), (.3, (-90, 0, 0)), (.5, (-90, 0, 30)), (.7, (-90, 0, -30)), (.9, (-90, 0, 0)), (1.2, (0, 0, 0)))}),
        "boos": eenmalig(1.4, {"helm": rot((0, (0, 0, 0)), (.2, (14, 0, 0)), (.5, (14, 16, 0)), (.8, (14, -16, 0)), (1.1, (14, 0, 0)), (1.4, (0, 0, 0))),
                               "hand_r": rot((0, (0, 0, 0)), (.3, (-100, 0, 0)), (1.1, (-100, 0, 0)), (1.4, (0, 0, 0)))}),
    }


def a_object(bones):
    b = "body"
    t = {b: {"scale": kf([(0, (1, 1, 1)), (.1, (1.2, .8, 1.2)), (.3, (.95, 1.08, .95)), (.5, (1, 1, 1))])}}
    idle = {b: {"position": kf([(0, (0, 0, 0)), (1, (0, 1, 0)), (2, (0, 0, 0))])}}
    if "ring" in bones:
        idle["ring"] = {"rotation": kf([(0, (0, 0, 0)), (2, (0, 0, 90))])}
    return {"idle": anim(2.0, idle), **{n: eenmalig(.5, t) for n in ("open", "klop", "schiet", "pomp", "grijp")}}


def a_schaap(bones):
    a = a_object(bones)
    a["idle"] = anim(1.6, {"body": {"position": kf([(0, (0, 0, 0)), (.2, (0, 1.4, 0)), (.4, (0, 0, 0)), (1.6, (0, 0, 0))]), "rotation": kf([(0, (0, 0, 0)), (.8, (0, 0, 2)), (1.6, (0, 0, 0))])}})
    return a


ANIMS = {"vr_z8_baas_reus": a_reus, "vr_z8_baas_draak": a_draak, "vr_z8kerker_baas_harnas": a_harnas, "vr_z8kerker_baas_deurwachters": a_deurwachters,
         "vr_z8kerker_baas_kruimels": a_kruimels, "vr_z8_baas_oliekan": a_object, "vr_z8_baas_smeerpunt": a_object, "vr_z8_baas_schaap": a_schaap,
         "vr_z8kerker_kruimelhoop": a_object, "vr_z8kerker_duwplek": a_object, "vr_z8kerker_zitkussen": a_object}
OBJECTEN = {"vr_z8_baas_oliekan", "vr_z8_baas_smeerpunt", "vr_z8_baas_schaap", "vr_z8kerker_kruimelhoop", "vr_z8kerker_duwplek", "vr_z8kerker_zitkussen"}
NODIG = {"vr_z8_baas_reus": ["idle", "walk", "slaap", "buigt", "ligt", "zit", "aanval", "stamp_l", "stamp_r", "veeg", "roep", "op"],
         "vr_z8_baas_draak": ["idle", "walk", "aanval", "snik", "zucht", "staart", "knuffel", "lied"],
         "vr_z8kerker_baas_harnas": ["idle", "walk", "wacht", "uiteen", "blij", "aanval", "mes", "hand", "laars", "helm", "samen", "roep"],
         "vr_z8kerker_baas_deurwachters": ["idle", "walk", "aanval", "hak_l", "hak_r", "buig", "dans", "val"],
         "vr_z8kerker_baas_kruimels": ["idle", "walk", "aanval", "veeg", "stof", "schud", "boos"]}


def _geo(a, mid):
    with open(os.path.join(a, "geckolib", "models", "entity", mid + ".geo.json"), encoding="utf-8") as f:
        return json.load(f)["minecraft:geometry"][0]["bones"]


def _bones(a, mid):
    return {b["name"] for b in _geo(a, mid)}


def animaties(a, w):
    for mid, f in ANIMS.items():
        bones = _bones(a, mid)
        an = f(bones) if mid in OBJECTEN else f()
        for n, x in an.items():
            for b in x["bones"]:
                assert b in bones, f"{mid}: anim {n} moves unknown bone {b}"
        for n in NODIG.get(mid, ["idle", "open", "klop"]):
            assert n in an, f"{mid}: missing anim {n}"
        an = dict(an)
        an.update(tvfx.generiek(bones))
        if mid not in OBJECTEN:
            an = geckodraai.anims(an, _geo(a, mid))   # (the bones' rest turns are in GeckoLib's order since bazenmodellen.py)
        w(os.path.join(a, "geckolib", "animations", "entity", mid + ".animation.json"), anim_bestand(an))


# ==================================================================================================================== items
GOUD, STAAL, ROEST, HOUT, LILA = (240, 198, 92), (196, 204, 218), (190, 108, 62), (140, 92, 58), (178, 140, 240)


def _lam(d):
    d.disc(11.5, 4.5, 3, (250, 246, 240))
    d.disc(11.5, 4.5, 1.4, (255, 210, 214))


def _kandelaar(d):
    d.rect(8, 4, 14, 4, GOUD)
    for x in (8, 11, 14):
        d.rect(x, 2, x, 3, (250, 246, 236))
        d.rect(x, 1, x, 1, (255, 170, 60))


def _beurt():
    d = Doek()
    d.rect(4, 5, 11, 12, (206, 160, 104))
    d.rect(4, 5, 11, 5, (230, 190, 130))
    d.rect(7, 7, 8, 11, (70, 42, 30))
    d.rect(6, 8, 6, 8, (70, 42, 30))
    d.rect(5, 3, 5, 4, (110, 80, 56))
    d.rect(10, 3, 10, 4, (110, 80, 56))
    d.rect(6, 2, 9, 2, (110, 80, 56))
    d.schaduw()
    return d.rand()


# id: (item id, name, flavour, effect, icon, handheld)
ITEMS = {
    "z8baas_stilstaander": ("vr_z8_baas_stilstaander", "De Stilstaander", "Driehonderd jaar heeft hij erop geleund.", "sta je 1,5 seconde stil, dan doe je 18%% meer schade",
                            lambda: zwaard(STAAL, ROEST), True),
    "z8baas_ketelhoed": ("vr_z8_baas_ketelhoed", "Ketelhoed van Stilstaan", "Met nest. Het vogeltje komt zo terug.", "8%% minder schade van bazen",
                         lambda: vw.icoon("hoofd", ROEST, (96, 150, 70), None, 8801), False),
    "z8baas_beurtnummer": ("vr_z8_baas_beurtnummer", "Beurtnummer 1", "Eindelijk aan de beurt. Wat nu?", "elke 15 seconden doet je volgende klap 40%% meer", _beurt, False),
    "z8baas_heimweeboog": ("vr_z8_baas_heimweeboog", "Heimweeboog", "De pees zingt zacht een liedje van thuis.", "15%% kans dat je doel het 3 seconden warm krijgt (brandend)",
                           lambda: boog((112, 188, 140), (244, 190, 120)), True),
    "z8baas_herdersstaf": ("vr_z8_baas_herdersstaf", "Herdersstaf van Gloei", "Het schaap bovenop telt mee.", "je elementen doen 9%% meer", lambda: staf(_lam), True),
    "z8baas_troostdekentje": ("vr_z8_baas_troostdekentje", "Troostdekentje", "Ruikt naar schaap, rook en koekjes.", "in Het Ridderrijk krijg je 8%% minder schade",
                              lambda: z4.nieuw_icoon("cape", (112, 188, 140), (250, 246, 240), 8802), False),
    "z8kerker_scheve_kroon": ("vr_z8kerker_scheve_kroon", "De Scheve Kroon", "Hij zit niet recht. Dat hoort bij de koning.", "+7%% schade tegen bazen",
                              lambda: vw.icoon("hoofd", GOUD, LILA, None, 8803), False),
    "z8kerker_broodzaag": ("vr_z8kerker_broodzaag", "Broodzaag van de Ronde Tafel", "Voor dikke plakken. En dunne excuses.", "+20%% schade aan vijanden onder 30%% Vads",
                           lambda: zwaard((232, 236, 244), GOUD), True),
    "z8kerker_tafelboog": ("vr_z8kerker_tafelboog", "Tafelboog", "Gebogen uit de poot van een heel ronde tafel.", "elke 10 seconden doet je volgende klap 35%% meer",
                           lambda: boog(HOUT, GOUD), True),
    "z8kerker_kandelaar": ("vr_z8kerker_kandelaar", "Kandelaar van Guhrthur", "Drie kaarsjes. Eentje gaat voor. Na u.", "12%% kans op een tweede vlam (35%% van je klap)", lambda: staf(_kandelaar), True),
    "z8kerker_knabbelring": ("vr_z8kerker_knabbelring", "De Laatste Knabbelring", "Hij is nog warm. Niemand weet hoe.", "onder 30%% Vads krijg je 25%% terug (een keer per minuut)",
                             lambda: z2.sieraad_icoon("ring", GOUD, (214, 150, 80), 8804), False),
}
TROFEE = {"reus": ("De Roestige Reus", ROEST), "draak": ("De draak met heimwee", (112, 188, 140)), "harnas": ("Het Lege Harnas", LILA)}


def items(a, w):
    def bewaar(pad, icoon):
        os.makedirs(os.path.dirname(pad), exist_ok=True)
        if hasattr(icoon, "png"):
            icoon.png(pad)
        else:
            vw._png(pad, icoon if isinstance(icoon, Image.Image) else Image.fromarray(np.asarray(icoon).astype(np.uint8)))

    def item(iid, tex, icoon, hand=False):
        bewaar(os.path.join(a, "textures", "item", *tex.split("/")) + ".png", icoon)
        w(os.path.join(a, "items", iid + ".json"), {"model": {"type": "minecraft:model", "model": "guhs:item/" + iid}})
        w(os.path.join(a, "models", "item", iid + ".json"), {"parent": "minecraft:item/handheld" if hand else "minecraft:item/generated", "textures": {"layer0": "guhs:item/" + tex}})
    for t, (iid, _n, _f, _e, icoon, hand) in ITEMS.items():
        item(iid, SUB + "/" + t, icoon(), hand)
    for i, (b, (_n, kl)) in enumerate(TROFEE.items()):
        item("vr_z8_baas_trofee_" + b, f"{SUB}/trofee_{b}", z3.trofee_icoon(kl, 8810 + i))
    # the Oliekannetje: a small block model of copper
    cu, w2 = "minecraft:block/cut_copper", "minecraft:block/weathered_copper"

    def el(x0, y0, z0, x1, y1, z1, t="#k", rot_=None):
        e = {"from": [x0, y0, z0], "to": [x1, y1, z1], "faces": {f: {"texture": t} for f in ("north", "south", "east", "west", "up", "down")}}
        if rot_:
            e["rotation"] = rot_
        return e
    model = {"parent": "minecraft:block/block", "textures": {"k": cu, "d": w2, "particle": cu},
             "elements": [el(4.5, 0, 4.5, 11.5, 5, 11.5), el(5.5, 5, 5.5, 10.5, 7, 10.5), el(7, 7, 7, 9, 8.5, 9, "#d"), el(4, 3.5, 4, 12, 4.2, 12, "#d"),
                          el(7.4, 4.5, 1, 8.6, 5.7, 5.5, "#d", {"origin": [8, 5, 5], "axis": "x", "angle": -22.5}),
                          el(7.4, 5.6, 11, 8.6, 6.6, 13.5, "#d"), el(7.4, 1.5, 12.6, 8.6, 6.6, 13.6, "#d"), el(7.4, 1.5, 11.2, 8.6, 2.5, 13, "#d")]}
    w(os.path.join(a, "models", "block", "vr_z8_oliekannetje.json"), model)
    w(os.path.join(a, "blockstates", "vr_z8_oliekannetje.json"), {"variants": {"": {"model": "guhs:block/vr_z8_oliekannetje"}}})
    w(os.path.join(a, "items", "vr_z8_oliekannetje.json"), {"model": {"type": "minecraft:model", "model": "guhs:block/vr_z8_oliekannetje"}})
    d = os.path.join(a, "..", "..", "data", "guhs", "loot_table", "blocks")
    w(os.path.join(d, "vr_z8_oliekannetje.json"), {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "guhs:vr_z8_oliekannetje"}],
                                                                                       "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


# ==================================================================================================================== texts
BAZEN = {
    # id: (taal prefix, entity, name, subtitle, tip, {phase: line})
    "reus": (B, "vr_z8_baas_reus", "De Roestige Reus", "Ridder Stilstaan, al driehonderd jaar aan de beurt",
             "Smeer zijn gewrichten: pak een oliekannetje van de grond (rechtsklik) en klik op een oranje gewricht met een druppel, of sla het los. Piept er een been? Dat been komt eraan. "
             "Pas als hij buigt of valt kun je bij zijn schouders en zijn nek. Zolang hij stijf is, lacht hij minder hard.", {2: "IK. BUIG. VOOR. U.", 3: "NA. U. NEE. NA. U."}),
    "draak": (B, "vr_z8_baas_draak", "De draak met heimwee", "Gloei telt schaapjes, maar niet om te slapen",
              "Telt hij schaapjes, dan is hij even niet te raken: klik op een schaap (rechtsklik) en loop ermee naar de roze cirkel. Gele cirkel: samen knuffelen. Paarse ring: kruip tegen hem aan of stap weg.",
              {2: "Een schaapje...", 3: "Twee schaapjes...", 4: "Het heimweelied"}),
    "deurwachters": (K, "vr_z8kerker_baas_deurwachters", "De Deurwachters", "Na u. Nee, na u. Sinds de winter van '32",
                     "Bij de helft en bij 20 % gaan ze voor de deur staan en gaat niemand eerst. Duw ze ALLEBEI in de rug (rechtsklik op de roze handen), kort na elkaar. Rode strook: daar komt een hellebaard.",
                     {2: "Na u. Nee, na u.", 3: "Nee, echt, na u!"}),
    "kruimels": (K, "vr_z8kerker_baas_kruimels", "De Kruimelwacht", "Hoeder van 4.218.906 kruimels",
                 "Liggen er kruimelhopen, dan voel je hem amper: veeg ze weg (drie keer rechtsklik) of sla ze stuk. Kijkt hij boos naar jou? Blijf lopen, want je morst.",
                 {2: "ALLE kruimels!", 3: "ALLE kruimels, nog een keer!"}),
    "harnas": (K, "vr_z8kerker_baas_harnas", "Het Lege Harnas", "Wie... zit... er... eerst?",
               "Valt hij uit elkaar? Ga op een stoel met een roze kussen staan, iedereen op een eigen stoel, voor de bel gaat. Spring over de rode armen van de handschoenen. Gele cirkel: deel de laatste knabbel.",
               {2: "Niemand... kwam... zitten.", 3: "Een tafel... zonder vrienden..."}),
}


def teksten():
    t = {}
    for b, (p, ent, naam, onder, tip, fases) in BAZEN.items():
        t["entity.guhs." + ent] = naam
        t[p + "baas." + b] = naam
        t[p + "baas." + b + ".onder"] = onder
        t[p + "tip.baas_" + b + ".titel"] = naam
        t[p + "tip.baas_" + b] = tip
        for zone in ("z2bazen", "z3bazen"):              # (the zone-2/3 engine shows these too)
            t[f"vadsrijk.{zone}.tip.{b}.titel"] = naam
            t[f"vadsrijk.{zone}.tip.{b}"] = tip
        for f, regel in fases.items():
            t[f"vadsrijk.kern.beleving.fase.{ent}.{f}"] = f"Fase {f}: {regel}"
    for k, (iid, naam, fl, eff, _i, _h) in ITEMS.items():
        t["item.guhs." + iid] = naam
        t["vadsrijk.loot." + k] = naam
        t["vadsrijk.loot." + k + ".flavour.0"] = "\"" + fl + "\""
        t["vadsrijk.bazen.effect." + k] = eff
    for b, (naam, _k) in TROFEE.items():
        t["item.guhs.vr_z8_baas_trofee_" + b] = "Trofee: " + naam
    t.update({
        "entity.guhs.vr_z8_baas_oliekan": "Oliekannetje",
        "entity.guhs.vr_z8_baas_smeerpunt": "Roestig gewricht",
        "entity.guhs.vr_z8_baas_schaap": "Schaapje van Gloei",
        "entity.guhs.vr_z8_nachtschaap": "Logeerschaapje",
        "entity.guhs.vr_z8_zitplek": "Zitplek",
        "entity.guhs.vr_z8kerker_duwplek": "Duw hier",
        "entity.guhs.vr_z8kerker_kruimelhoop": "Kruimelhoop",
        "entity.guhs.vr_z8kerker_zitkussen": "Vrije stoel",
        "block.guhs.vr_z8_oliekannetje": "Oliekannetje",
        B + "loot.guhddelijk": "%s vond een Guhddelijk stuk: %s!",
        B + "slaapt": "Hij slaapt.",
        # ---- De Roestige Reus
        B + "reus.slaan": "Slaan doet niets: het is een standbeeld. Maar die teen lijkt wel een bankje (rechtsklik).",
        B + "reus.zit": "Je gaat op een grote ijzeren steen zitten. Blijf even zitten...",
        B + "reus.wakker.1": "WIE. ZIT. OP. MIJN. TEEN.",
        B + "reus.wakker.2": "IS. HET. MIJN. BEURT? (Er valt een vogelnest uit zijn helm. Hij zet het voorzichtig terug.)",
        B + "reus.kan": "Je hebt een oliekannetje. Klik op een gewricht met een druppel!",
        B + "reus.geen_olie": "Pak eerst een oliekannetje van de grond, of sla het gewricht los.",
        B + "reus.gesmeerd": "Psssj, gesmeerd! Nog %s te gaan.",
        B + "reus.gesmeerd.kaart": "Gesmeerd!",
        B + "reus.gesmeerd.kaart.onder": "Hij is even helemaal soepel: nu!",
        B + "reus.soepel.1": "OOOH. DAT. KON. IK. EERST. NIET.",
        B + "reus.soepel.2": "MIJN. SCHOUDERS. IK. HAD. SCHOUDERS.",
        B + "reus.soepel.3": "IK. KAN. KNIKKEN. JA. JA. JA.",
        B + "reus.stijf.1": "Zijn knieën zijn te stijf. Smeer ze eerst!",
        B + "reus.stijf.2": "Zijn schouders zijn te stijf. Wacht tot hij buigt en smeer ze!",
        B + "reus.stijf.3": "Zijn nek is te stijf. Wacht tot hij valt en smeer hem!",
        B + "reus.vanzelf": "Krak! Een plak roest valt er vanzelf af.",
        B + "reus.fase2": "IK. BUIG. VOOR. U.",
        B + "reus.fase2.onder": "Weg onder die helm! Smeer daarna zijn schouders.",
        B + "reus.fase3": "NA. U. NEE. NA. U.",
        B + "reus.fase3.onder": "Hij wiebelt... Smeer zijn nek als hij ligt.",
        B + "reus.buig": "IK. BUIG. VOOR. U.",
        B + "reus.val": "NA. U. NEE. NA. U. O. JEE. IK. VAL.",
        B + "reus.schouders": "Hij blijft even gebogen: nu kun je bij zijn schouders!",
        B + "reus.nek": "Hij ligt! Nu kun je bij zijn nek!",
        B + "reus.beurt": "NUMMER. %s. DAT. IS. %s.",
        B + "reus.beurt.jij": "Je bent aan de beurt! Loop naar de roze cirkel.",
        B + "reus.beurt.goed": "Netjes op tijd. Je krijgt een druppel olie mee!",
        B + "reus.beurt.mis": "Te laat! Je beurt is voorbij.",
        B + "reus.zitten.1": "ZITTEN. MAG. DAT?",
        B + "reus.zitten.2": "DRIEHONDERD. JAAR. STAAN. VOOR. EEN. STOEL. HET. WAS. HET. WAARD.",
        B + "reus.staat_op": "IK. ROEST. WEER. EEN. BEETJE. IK. GA. STAAN.",
        B + "reus.knie.1": "is het uw beurt? ga maar. ik zit. (Hij fluistert. De heuvel trilt.)",
        B + "reus.knie.2": "u zit goed? ik ook. (Heel zacht.)",
        B + "reus.knie.3": "uw nummer? u heeft geen nummer? dan mag u blijven. (Bijna niet te horen.)",
        # ---- Gloei
        B + "draak.fase2": "Een schaapje...",
        B + "draak.fase2.onder": "Breng zijn schaapje naar de roze cirkel.",
        B + "draak.fase3": "Twee schaapjes...",
        B + "draak.fase3.onder": "Breng zijn schaapjes naar de roze cirkel.",
        B + "draak.fase4": "Drie... vier... snik",
        B + "draak.fase4.onder": "De laatste twee schaapjes moeten naar huis.",
        B + "draak.tel.1": "Een schaapje... en nog een... tellen helpt. Dat zegt tante Schubje.",
        B + "draak.tel.2": "Een schaapje, twee schaapjes... ik slaap er alleen niet van.",
        B + "draak.tel.3": "Thuis telde mama ze. Thuis mocht ik niet meer branden. Iemand had zijn vinger op de schoorsteen.",
        B + "draak.schapen": "%s schaapje(s) los! Rechtsklik er een aan en loop naar de roze cirkel.",
        B + "draak.volgt": "Het schaapje loopt met je mee. Naar de roze cirkel!",
        B + "draak.al_een": "Er loopt al een schaapje met je mee.",
        B + "draak.thuis": "Bèèèh! Schaapje terug (%s van %s).",
        B + "draak.terug.1": "Is ze terug? Echt? Was ze boos?",
        B + "draak.terug.2": "Snik. Dank u. Ze waren zo zacht.",
        B + "draak.immuun": "Hij telt schaapjes.",
        B + "draak.knuffel": "Mag... mag ik een knuffel? Allemaal?",
        B + "draak.lied": "Thuuuis, waar de bergen waaarm zijn...",
        B + "draak.blij.1": "Blijven jullie nog even? Ik heb koekjes. Ik heb ze zelf gebrand.",
        B + "draak.blij.2": "Als ik groot ben ga ik terug. Dan blaas ik hem eraf. Heel beleefd.",
        B + "draak.klaar": "Gloei gaat terug naar het pension. Elke avond komt er nu één schaap bij hem logeren.",
        B + "immuun.draak": "Hij telt schaapjes en ziet je niet. Breng ze eerst terug!",
        B + "immuun.reus": "Hij is te stijf om te lachen.",
        B + "nacht.schaap": "Dit is %s. Zij logeert vannacht bij Gloei. Er is een rooster. Het schaap heeft het gemaakt.",
        B + "nacht.naam.1": "Bets", B + "nacht.naam.2": "Truus", B + "nacht.naam.3": "Wollie", B + "nacht.naam.4": "Krullemien",
        B + "nacht.naam.5": "Oma Vacht", B + "nacht.naam.6": "Bèèrnadette", B + "nacht.naam.7": "Het Zwarte Schaap (zij is wit)",
        # ---- De Kroonruine
        K + "slaapt": "Het wacht.",
        K + "toegang.open": "Scheidsrechter Uilke knikt: de poort onder De Kroonruïne gaat voor je open.",
        K + "binnen": "Trappen naar beneden. Vaandels vol stof. Op elke deur een bordje: NA U.",
        K + "eruit": "Dit is nog niet jouw plek. Je staat weer in de wachtkamer.",
        K + "poort.hint": "De poort naar De Ronde Tafel: rechtsklik om naar binnen te gaan",
        K + "poort.hint.dicht": "Een dichte poort. Er staat: na u. (Hoofdstap: De Ronde Tafel)",
        K + "deur.in": "Je gaat gewoon door de deur. Iemand achter je zegt: 'O. Dat kan dus ook.'",
        K + "deur.uit": "Terug door de deur.",
        K + "deur.dicht.poort": "De poort is dicht. De hoofdstap De Ronde Tafel opent hem (praat met Scheidsrechter Uilke op het Grote Toernooiveld).",
        K + "deur.dicht.deur_na_u": "Er gaat niemand door deze deur voor De Deurwachters erdoor zijn. Vrolijk ze eerst op.",
        K + "deur.dicht.deur_kruimels": "De Kruimelwacht laat niemand door met kruimels aan zijn schoenen. Vrolijk hem eerst op.",
        K + "lift.hint": "De etenslift kraakt... blijf staan om naar boven te gaan",
        K + "lift.boven": "Je staat weer boven, bij De Kroonruïne. Je ruikt een beetje naar soep.",
        K + "lift.neer": "De etenslift brengt je terug naar De Ronde Tafel.",
        K + "lift.soep": "De etenslift van Koning Guhrthur. Er staat een pan soep in van driehonderd jaar. Wie aan de tafel is geweest, mag erin.",
        K + "lift.terug": "Achter de tafel staat de etenslift: ga erop staan om naar boven te gaan. Vanuit de wachtkamer brengt hij je voortaan ook omlaag.",
        K + "stoel.0": "Je stoel zegt 'krak'. Hij is driehonderd jaar oud.",
        K + "stoel.1": "Een brede stoel. Er zit een worst in, voor onderweg.",
        K + "stoel.2": "Een stoel van schelp en van kant. Eén poot staat in het zand.",
        K + "stoel.3": "Een stoel van twijgjes. Er woont een mus in. Ze is heel stil.",
        K + "stoel.4": "Een lege stoel. Iemand heeft hem voor je aangeschoven.",
        K + "immuun.deurwachters": "Ze staan voor de deur en kijken alleen naar elkaar. Duw ze allebei in de rug!",
        K + "immuun.harnas": "De stukken zweven los. Ga samen zitten!",
        K + "immuun.kruimels": "Hij bewaakt zijn kruimels.",
        K + "deur.samen": "Na u. Nee, na u.",
        K + "deur.samen.onder": "Duw ze er samen door!",
        K + "deur.na_u.1": "Na u.",
        K + "deur.na_u.2": "Nee, na u.",
        K + "deur.duw": "Duw ze allebei in de rug, kort na elkaar (rechtsklik op de roze handen)!",
        K + "deur.een": "Die ene wiebelt. Nu snel de andere!",
        K + "deur.door": "Samen door de deur!",
        K + "deur.door.onder": "Ze zijn even de kluts kwijt.",
        K + "deur.door.zin": "O. Dat... ging. Wie was er eerst? Niemand? Niemand!",
        K + "deur.buig": "Wij buigen voor u. Eerst. Nee, wij eerst.",
        K + "deur.opgeven": "Ze geven het op. Voor nu. Na u. Nee, na u.",
        K + "deur.blij": "We zijn erdoor. Samen. Wat staat hier achter? Nog een deur? Na u!",
        K + "deur.open": "De deur achter De Deurwachters is open!",
        K + "kruimels.alle": "ALLE kruimels!",
        K + "kruimels.alle.onder": "Veeg de kruimelhopen weg (3x rechtsklik) of sla ze stuk.",
        K + "kruimels.bewaard": "WIJ... hebben... de kruimels... bewaard. Driehonderd jaar. ALLE kruimels.",
        K + "kruimels.hopen": "%s kruimelhopen! Zolang ze er liggen, voel je hem amper.",
        K + "kruimels.veeg": "Je veegt... (%s van %s)",
        K + "kruimels.over": "Nog %s kruimelhopen.",
        K + "kruimels.weg": "Mijn... kruimels. Opgeruimd? Dat... mocht?",
        K + "kruimels.overstuur": "Helemaal schoon!",
        K + "kruimels.overstuur.onder": "De Kruimelwacht weet even niet wat hij moet vegen.",
        K + "kruimels.mors": "Dit is... morsen, %s. (Een leeg vizier kijkt heel boos.)",
        K + "kruimels.mors.jij": "Je morst! Blijf lopen, er vallen kruimels waar je staat.",
        K + "kruimels.blij": "Schoon. Voor het eerst in driehonderd jaar... schoon. Mag ik nu... een koekje?",
        K + "kruimels.open": "De deur achter De Kruimelwacht is open!",
        K + "harnas.tik": "De tafel is zo rond als een kaas. Het Lege Harnas wacht. Tik het beleefd op de schouder (rechtsklik) als jullie er klaar voor zijn.",
        K + "harnas.eerst": "Wie... zit... er... eerst?",
        K + "harnas.zin2": "Ik heb... gewacht. Niemand... kwam... zitten.",
        K + "harnas.zin3": "Een tafel... zonder vrienden... is een... plank.",
        K + "harnas.fase2": "Niemand... kwam... zitten.",
        K + "harnas.fase2.onder": "Het harnas valt uit elkaar!",
        K + "harnas.fase3": "Zonder vrienden... een plank.",
        K + "harnas.fase3.onder": "Het harnas valt weer uit elkaar!",
        K + "harnas.zit": "Ga samen zitten!",
        K + "harnas.zit.onder": "Iedereen op een eigen stoel voor de bel gaat.",
        K + "harnas.zit.uitleg": "%s stoel(en) met een roze kussen: ga er allemaal op tijd op staan, en spring over de rode armen!",
        K + "harnas.zit.tel": "De bel gaat over %s...",
        K + "harnas.zit.mis": "Niet samen! De stukken zoeken verder.",
        K + "harnas.vanzelf": "De stukken vinden elkaar per ongeluk. Klik. Klak.",
        K + "harnas.samen": "Klik, klak, klok!",
        K + "harnas.samen.onder": "Jullie zaten samen: hij past weer in elkaar.",
        K + "harnas.knabbel": "De laatste... knabbel. Wie... deelt... er?",
        K + "harnas.blij.1": "Jullie... zitten. Allemaal. Tegelijk. Dat... kon dus ook.",
        K + "harnas.blij.2": "(Uit het harnas klinkt een heel oude lach, en dan een heel oude maag.) Is er... nog... soep?",
        K + "titel.klaar": "De Ronde Tafel is vrij",
        K + "titel.klaar.onder": "Het Lege Harnas past weer in elkaar",
    })
    return t


def build(h):
    animaties(h.A, h.w)
    items(h.A, h.w)
    for k, v in teksten().items():
        h.lang(k, v, v)


def _direct():
    a = os.path.join("src", "main", "resources", "assets", "guhs")

    def w(pad, obj):
        os.makedirs(os.path.dirname(pad), exist_ok=True)
        with open(pad, "w", encoding="utf-8", newline="\n") as f:
            json.dump(obj, f, ensure_ascii=False, indent=2)
            f.write("\n")
    animaties(a, w)
    items(a, w)
    t = teksten()
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(a, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            data = json.load(f)
        data.update(t)
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, ensure_ascii=False, indent=2)
            f.write("\n")
    print(f"vadsrijk_z8kerker: {len(ANIMS)} animation files, {len(t)} texts")


if __name__ == "__main__":
    _direct()
