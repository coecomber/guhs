"""
1.11 "Vadswatt" (zone 7), slice Z7-rijdieren: the four zone-7 mounts (VASTELAND_REVAMP.md "Ronde 18"). Java:
feature/vadsrijk/zone7/rijdieren (+ one enum line each in economie.RijdierSoort).

Everything generated (no hand-made art), in the zone-6 mount style (vadsrijk_u_z6wezens.py: the Bultguh) on the v2 model kit:
  * VADSFIETS     a copper tricycle with a guh-faced headlamp, a little steam boiler on the back and a pink puff cloud; the
                  wheels and pedals turn, the puff bobs (geckolib entity/vr_eco_vadsfiets).
  * STOOMSTAPPER  a two-legged copper walking machine whose cockpit IS a guh head (face, ears); the rider sits in the open top,
                  two chimneys puff (entity/vr_eco_stoomstapper).
  * STOOMPONY     a wind-up copper pony with a spring tail, a pink fluff forelock, a glowing wind-up heart and a key in its back
                  that turns while it walks (entity/vr_eco_stoompony).
  * TANDWIELSPIN  an eight-legged copper automaton with a big turning gear on its back, two side gears and glowing eyes
                  (entity/vr_eco_tandwielspin).
Per mount: the geo + animations (idle/hop/ren/sprong, the names RijdierEntity plays), the normal texture + 3 coats
(vr_eco_<id>_<vacht>.png), one shared glowmask (vr_eco_<id>_glowmask.png: the pink glow, drawn full bright by the renderer),
the five pattern overlays (vr_rijpatroon_<id>_<patroon>.png), the saddle icon (vr_item_zadel_<id>) and all texts (nl; en_us gets
the same Dutch text, Ronde 18 rule).

Standalone (from the project root): PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_z7rijdieren.py
"""
import json
import os
import sys

import numpy as np
from PIL import Image

try:
    from features import vadsrijk_wezens as vw
    from features import vadsrijk_t_z4wezens as z4
    from features import vadsrijk_t_rijdier as TR
    from features import vadsrijk_rijdieren as RD
    from features.vadsrijk_economie import Doek
except ImportError:                                   # (run as a script from the project root)
    sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
    from features import vadsrijk_wezens as vw
    from features import vadsrijk_t_z4wezens as z4
    from features import vadsrijk_t_rijdier as TR
    from features import vadsrijk_rijdieren as RD
    from features.vadsrijk_economie import Doek

Model, kf, anim, anim_bestand = vw.Model, vw.kf, vw.anim, vw.anim_bestand
S = 4

# ---- the zone-7 colours (copper / brass / pink glow) ------------------------------------------------------------------------
KOPER = (222, 138, 104)
KOPER_D = (170, 96, 74)
MESSING = (230, 186, 96)
MESSING_D = (176, 132, 62)
IJZER = (84, 74, 88)
RUBBER = (62, 52, 66)
ROZE = (255, 128, 188)
ROZE_L = (255, 196, 222)
LEER = (236, 120, 160)
GLAS = (255, 150, 210)
WOLK = (255, 214, 236)

MESSING_GLANS = (MESSING, "glans", None)
KOPER_GLANS = (KOPER, "glans", None)


# =====================================================================================================================
# small building helpers (Bedrock: front = -z; GeckoLib rotation: +X = top toward the front, +Y = the +x side toward the front,
# +Z = the +x side down)
# =====================================================================================================================
def _rot(as_, a):
    return {"x": (a, 0, 0), "y": (0, a, 0), "z": (0, 0, a)}[as_]


def schijf(m, bone, rol, c, r, dik, as_="x", hoeken=4):
    """A round-ish disc (an octagon of `hoeken` rotated slabs) of radius r and thickness dik around centre c, axis as_."""
    cx, cy, cz = c
    w = r * 0.83
    for i in range(hoeken):
        a = i * 180.0 / hoeken
        if as_ == "x":
            o, s = (cx - dik / 2, cy - r, cz - w / 2), (dik, 2 * r, w)
        elif as_ == "y":
            o, s = (cx - w / 2, cy - dik / 2, cz - r), (w, dik, 2 * r)
        else:
            o, s = (cx - w / 2, cy - r, cz - dik / 2), (w, 2 * r, dik)
        m.cube(bone, rol, o, s, rot=_rot(as_, a) if a else None, pivot=c if a else None, rond=0)


def staaf(m, bone, rol, c, lengte, breed, dik, as_, hoek):
    """A bar through centre c lying in the plane of axis as_, turned `hoek` degrees (spokes, gear teeth, key handles)."""
    cx, cy, cz = c
    if as_ == "x":
        o, s = (cx - dik / 2, cy - lengte / 2, cz - breed / 2), (dik, lengte, breed)
    elif as_ == "y":
        o, s = (cx - breed / 2, cy - dik / 2, cz - lengte / 2), (breed, dik, lengte)
    else:
        o, s = (cx - breed / 2, cy - lengte / 2, cz - dik / 2), (breed, lengte, dik)
    m.cube(bone, rol, o, s, rot=_rot(as_, hoek) if hoek else None, pivot=c if hoek else None, rond=0)


def tandwiel(m, bone, c, r, dik, as_="x", rol="tandwiel", tand="tand", naaf="naaf"):
    """A gear: an octagonal disc, eight teeth sticking out and a hub (all on one bone, so turning the bone turns the gear)."""
    schijf(m, bone, rol, c, r * 0.82, dik, as_, 2)
    for a in (0, 45, 90, 135):
        staaf(m, bone, tand, c, 2 * r, 1.1, dik * 0.9, as_, a + 22.5)
    nd = dik + 0.6
    hr = max(0.8, r * 0.3)
    if as_ == "x":
        m.cube(bone, naaf, (c[0] - nd / 2, c[1] - hr, c[2] - hr), (nd, 2 * hr, 2 * hr), rond=0)
    elif as_ == "y":
        m.cube(bone, naaf, (c[0] - hr, c[1] - nd / 2, c[2] - hr), (2 * hr, nd, 2 * hr), rond=0)
    else:
        m.cube(bone, naaf, (c[0] - hr, c[1] - hr, c[2] - nd / 2), (2 * hr, 2 * hr, nd), rond=0)


def wiel(m, bone, c, r, dik):
    """A wheel on the x axis: a rubber tyre (octagon), a copper rim with two spokes across, a brass hub."""
    schijf(m, bone, "band", c, r, dik, "x", 4)
    for a in (0, 90):
        staaf(m, bone, "spaak", c, 2 * r * 0.86, 0.9, dik + 0.3, "x", a)
    for a in (45, 135):
        staaf(m, bone, "spaak2", c, 2 * r * 0.8, 0.6, dik + 0.25, "x", a)
    hr = max(0.9, r * 0.24)
    m.cube(bone, "naaf", (c[0] - dik / 2 - 0.4, c[1] - hr, c[2] - hr), (dik + 0.8, 2 * hr, 2 * hr), rond=0)


def draai_rond(bone, lengte, graden=360, as_="x"):
    """A bone turning steadily (wheels, pedals, gears, the key): 0 -> graden over the loop (graden a multiple of 360)."""
    v = lambda a: _rot(as_, a)
    return {bone: {"rotation": kf([(0, v(0)), (lengte / 2, v(graden / 2)), (lengte, v(graden))])}}


def golf(bone, lengte, waarde, kanaal="rotation", fase=0.0):
    """A back-and-forth wobble: value -> -value -> value (rotation/position/scale-offset triplets), optional phase (0..1)."""
    t = [0, lengte / 4, lengte / 2, 3 * lengte / 4, lengte]
    import math
    pts = []
    for tt in t:
        f = math.cos(2 * math.pi * (tt / lengte + fase))
        if kanaal == "scale":
            pts.append((tt, tuple(1 + (w - 1) * (f + 1) / 2 for w in waarde)))
        else:
            pts.append((tt, tuple(w * f for w in waarde)))
    return {bone: {kanaal: kf(pts)}}


def samen(*ds):
    out = {}
    for d in ds:
        for k, v in d.items():
            out.setdefault(k, {}).update(v)
    return out


# =====================================================================================================================
# the Vadsfiets: a copper tricycle (front wheel with pedals, two small rear wheels), boiler + pink puff cloud on the back
# =====================================================================================================================
VF_V = (0, 6.5, -10)      # the front wheel's axle
VF_RV = 6.5
VF_A = 4.5                 # rear wheels: radius, axle at y 4.5, z 8, x +-6


def m_vadsfiets():
    m = Model("eco_vadsfiets", px=S, breedte=128, bounds=(2.4, 2.2, 0.6))
    m.bone("root")
    m.bone("frame", "root", (0, 8, 0))
    m.cube("frame", "koper", (-1, 7, -9), (2, 2, 17))                       # the low main tube
    m.cube("frame", "koper", (-0.8, 9, -0.8), (1.6, 4.4, 1.6))              # the seat post (seat over z = 0)
    m.cube("frame", "messing", (-6.5, 8.6, 3.5), (13, 1, 7.5))              # the rear deck over the axle
    m.cube("frame", "ijzer", (-6.2, 4, 7.5), (12.4, 1, 1), rond=0)           # the rear axle
    for sx in (-1, 1):
        m.cube("frame", "koper", (sx * 4.5 - 0.6, 4.6, 7.4), (1.2, 4.2, 1.2), rond=0)   # struts deck -> axle
    # the seat (pink leather on a little spring)
    m.bone("zadel", "frame", (0, 14, 0))
    m.cube("zadel", "veer", (-1.5, 13.4, -1), (3, 0.6, 2), rond=0)
    m.cube("zadel", "leer", (-2.6, 14, -2.6), (5.2, 1.6, 5.2))
    # the wheels
    m.bone("wiel_v", "frame", VF_V)
    wiel(m, "wiel_v", VF_V, VF_RV, 1.4)
    for nm, sx in (("wiel_al", -1), ("wiel_ar", 1)):
        c = (sx * 6, VF_A, 8)
        m.bone(nm, "frame", c)
        wiel(m, nm, c, VF_A, 1.6)
    # the pedals on the front hub (they turn with the wheel)
    m.bone("trappers", "frame", VF_V)
    m.cube("trappers", "messing", (-2.7, 6.5, -10.5), (0.7, 3.6, 1), rond=0)
    m.cube("trappers", "leer", (-4.6, 9.6, -11), (1.9, 0.8, 2), rond=0)
    m.cube("trappers", "messing", (2.0, 2.9, -10.5), (0.7, 3.6, 1), rond=0)
    m.cube("trappers", "leer", (2.7, 2.6, -11), (1.9, 0.8, 2), rond=0)
    # the steering: fork, crown, stem, handlebar with pink grips, and the headlamp with a guh face and little guh ears
    m.bone("stuur", "frame", (0, 8, -10))
    for x0 in (-2.0, 1.2):
        m.cube("stuur", "koper", (x0, 6.5, -10.6), (0.8, 9.2, 1.2), rond=0)
    m.cube("stuur", "messing", (-2.1, 15.5, -10.8), (4.2, 1, 1.6), rond=0)
    m.cube("stuur", "koper", (-0.6, 16.5, -10.6), (1.2, 2.2, 1.2), rond=0)
    m.cube("stuur", "messing", (-5, 18.6, -10.5), (10, 1, 1), rond=0)
    m.cube("stuur", "leer", (-6.4, 18.3, -10.7), (1.5, 1.5, 1.5), rond=0)
    m.spiegel("stuur", "leer", (-6.4, 18.3, -10.7), (1.5, 1.5, 1.5), rond=0)
    m.bone("lamp", "stuur", (0, 13, -11))
    m.cube("lamp", "lampkop", (-2.6, 12.6, -13.6), (5.2, 4.6, 2.6), gezicht={"mood": "blij", "ey": 0.46})
    m.cube("lamp", "messing", (-2.9, 12.3, -11.2), (5.8, 5.2, 0.5), rond=0)  # the brass lamp ring at the back
    for kant, sx in (("l", -1), ("r", 1)):
        b = "oor_" + kant
        m.bone(b, "lamp", (sx * 1.8, 17.2, -12.3), (0, 0, sx * 18))
        if sx < 0:
            m.cube(b, "lampkop", (-3.0, 17.0, -12.9), (1.7, 2.0, 1.2), rond=0)
        else:
            m.spiegel(b, "lampkop", (-3.0, 17.0, -12.9), (1.7, 2.0, 1.2), rond=0)
    m.cube("lamp", "gloed", (-0.6, 17.2, -12.6), (1.2, 1.2, 1.2), rond=0)    # the pink bulb on top, between the ears
    # the boiler on the deck: copper, two brass bands, a pressure gauge (facing the rider), a pink glow window at the back
    m.bone("ketel", "frame", (0, 9.6, 7))
    m.cube("ketel", "ketel", (-3.5, 9.6, 3.6), (7, 7, 6.8))
    m.cube("ketel", "messing", (-3.8, 11.0, 3.3), (7.6, 0.9, 7.4), rond=0)
    m.cube("ketel", "messing", (-3.8, 14.6, 3.3), (7.6, 0.9, 7.4), rond=0)
    m.cube("ketel", "wijzer", (-1.2, 12.2, 3.15), (2.4, 2.2, 0.4), rond=0)
    m.cube("ketel", "gloed", (-1.6, 12.2, 10.35), (3.2, 2.0, 0.3), rond=0)
    m.cube("ketel", "ijzer", (-1, 16.6, 6), (2, 3.2, 2), rond=0)            # chimney
    m.cube("ketel", "messing", (-1.4, 19.6, 5.6), (2.8, 0.8, 2.8), rond=0)
    # the pink puff cloud over the chimney
    m.bone("wolkje", "ketel", (0, 21.5, 7))
    m.cube("wolkje", "wolk", (-2, 20.6, 5.6), (4, 3, 3))
    m.cube("wolkje", "wolk", (-3.4, 22.2, 6.2), (2.6, 2.4, 2.4), rond=0)
    m.cube("wolkje", "wolk", (0.9, 22.8, 6.0), (2.8, 2.6, 2.6), rond=0)
    m.cube("wolkje", "wolk", (-1.2, 23.6, 6.6), (2.4, 2.2, 2.2), rond=0)
    return m


PALET_VADSFIETS = {
    "koper": KOPER_GLANS, "ketel": (KOPER, "glans", None), "messing": MESSING_GLANS, "ijzer": (IJZER, None, None),
    "veer": (MESSING_D, None, None), "leer": (LEER, None, None), "band": (RUBBER, None, None), "spaak": (KOPER, None, None),
    "spaak2": (MESSING, None, None), "naaf": (MESSING, None, None), "lampkop": ((255, 214, 150), "glans", None),
    "gloed": (GLAS, None, None), "wijzer": ((250, 244, 230), None, None), "wolk": (WOLK, None, None),
}
GLOED_VADSFIETS = {"gloed": (255, 110, 190), "wolk": (120, 50, 90)}
KOPER_ROLLEN_VADSFIETS = ("koper", "ketel")


def anims_vadsfiets():
    def rijden(lengte, puf_kantel, puf_rek):
        a = samen(draai_rond("wiel_v", lengte, 720), draai_rond("trappers", lengte, 720),
                  draai_rond("wiel_al", lengte, 1080), draai_rond("wiel_ar", lengte, 1080),
                  golf("frame", lengte / 4, (0, 0.25, 0), "position"),
                  golf("stuur", lengte, (0, 3, 0)),
                  {"wolkje": {"rotation": kf([(0, (puf_kantel, 0, 0)), (lengte, (puf_kantel, 0, 0))]),
                              "scale": kf([(0, (1, 1, puf_rek)), (lengte / 2, (1.1, 1.1, puf_rek * 1.1)), (lengte, (1, 1, puf_rek))])}},
                  golf("oor_l", lengte / 2, (0, 0, 12)), golf("oor_r", lengte / 2, (0, 0, -12)))
        return a
    idle = samen(golf("wolkje", 2.0, (0, 0.6, 0), "position"), golf("wolkje", 2.0, (1.08, 1.08, 1.08), "scale"),
                 golf("ketel", 1.0, (1.015, 1.0, 1.015), "scale"), golf("oor_l", 2.0, (0, 0, 6)), golf("oor_r", 2.0, (0, 0, -6)),
                 golf("lamp", 4.0, (0, 4, 0)))
    sprong = {"wolkje": {"scale": kf([(0, (1.35, 1.35, 1.35))]), "position": kf([(0, (0, 1.5, 0))])},
              "stuur": {"rotation": kf([(0, (-6, 0, 0))])}, "oor_l": {"rotation": kf([(0, (0, 0, 30))])},
              "oor_r": {"rotation": kf([(0, (0, 0, -30))])}}
    return {"idle": anim(2.0, idle), "hop": anim(1.2, rijden(1.2, -12, 1.15)), "ren": anim(0.6, rijden(0.6, -28, 1.45)),
            "sprong": anim(0.4, sprong)}


# =====================================================================================================================
# the Stoomstapper: two legs and a guh-head cockpit (the rider sits in its open top), two chimneys
# =====================================================================================================================
def _stapper_been(m, kant, sx):
    hx = sx * 4.6
    dij, knie, voet = "dij_" + kant, "knie_" + kant, "voet_" + kant
    m.bone(dij, "root", (hx, 21, 0))
    m.cube(dij, "koper", (hx - 1.6, 13, -1.6), (3.2, 8.5, 3.2))
    tandwiel(m, dij, (hx + sx * 2.0, 20.4, 0), 2.6, 0.8, "x")                 # the hip gear
    m.bone(knie, dij, (hx, 13, 0))
    m.cube(knie, "messing", (hx - 1.25, 4, -1.25), (2.5, 9, 2.5))
    m.cube(knie, "ijzer", (hx - 0.7, 5.5, 1.3), (1.4, 7, 1), rond=0)          # the piston behind the shin
    m.cube(knie, "koper", (hx - 1.8, 11.6, -2.0), (3.6, 2.6, 3.6))           # knee cap
    m.bone(voet, knie, (hx, 3, 0))
    m.cube(voet, "voet", (hx - 2.6, 0, -4.6), (5.2, 3, 8))
    for dx in (-1.8, 0, 1.8):
        m.cube(voet, "teen", (hx + dx - 0.7, 0, -6.0), (1.4, 1.5, 1.6), rond=0)


def m_stoomstapper():
    m = Model("eco_stoomstapper", px=S, breedte=160, bounds=(2.6, 3.2, 1.2))
    m.bone("root")
    for kant, sx in (("l", -1), ("r", 1)):
        _stapper_been(m, kant, sx)
    m.bone("cabine", "root", (0, 21, 0))
    m.cube("cabine", "kap", (-7, 21, -7), (14, 11, 13), gezicht={"mood": "blij", "ey": 0.46, "schaal": 0.85})
    m.cube("cabine", "messing", (-6, 20.4, -6), (12, 0.6, 11), rond=0)       # the belly plate
    # the cockpit rim and the seat (rider at the top, z = 0)
    m.cube("cabine", "messing", (-6.4, 32, -6.4), (12.8, 1.4, 1), rond=0)
    m.cube("cabine", "messing", (-6.4, 32, 4.4), (12.8, 1.4, 1), rond=0)
    m.cube("cabine", "messing", (-6.4, 32, -5.4), (1, 1.4, 9.8), rond=0)
    m.spiegel("cabine", "messing", (-6.4, 32, -5.4), (1, 1.4, 9.8), rond=0)
    m.cube("cabine", "leer", (-3.2, 32, -3.2), (6.4, 1.1, 6.4))
    for sx in (-1, 1):                                                        # two levers with pink knobs
        m.cube("cabine", "messing", (sx * 3.4 - 0.4, 32, -5.6), (0.8, 3.2, 0.8), rond=0)
        m.cube("cabine", "knop", (sx * 3.4 - 0.75, 35, -5.95), (1.5, 1.5, 1.5), rond=0)
    for kant, sx in (("l", -1), ("r", 1)):
        b = "oor_" + kant
        m.bone(b, "cabine", (sx * 4.8, 32, -1.5), (0, 0, sx * 14))
        if sx < 0:
            m.cube(b, "kap", (-6.8, 32, -2.6), (3.6, 4.2, 2.2), rond=0)
            m.cube(b, "oorbinnen", (-6.2, 32.6, -2.75), (2.4, 3.0, 0.3), rond=0)
        else:
            m.spiegel(b, "kap", (-6.8, 32, -2.6), (3.6, 4.2, 2.2), rond=0)
            m.spiegel(b, "oorbinnen", (-6.2, 32.6, -2.75), (2.4, 3.0, 0.3), rond=0)
    # the boiler at the back with a pink glow window, and two chimneys
    m.cube("cabine", "ketel", (-4.6, 22.6, 6), (9.2, 8.4, 4))
    m.cube("cabine", "messing", (-4.9, 25.6, 5.8), (9.8, 0.9, 4.4), rond=0)
    m.cube("cabine", "gloed", (-1.6, 26.8, 9.95), (3.2, 2.6, 0.3), rond=0)
    m.cube("cabine", "wijzer", (2.0, 27.2, 9.95), (1.8, 1.8, 0.3), rond=0)
    for sx in (-1, 1):
        m.cube("cabine", "ijzer", (sx * 3.2 - 1, 31, 7), (2, 6.5, 2), rond=0)
        m.cube("cabine", "messing", (sx * 3.2 - 1.4, 37.2, 6.6), (2.8, 0.8, 2.8), rond=0)
    m.bone("stoom", "cabine", (0, 39, 8))
    for sx in (-1, 1):
        m.cube("stoom", "wolk", (sx * 3.2 - 1.6, 38.2, 6.4), (3.2, 2.6, 3.2), rond=0)
    m.cube("stoom", "wolk", (-1.6, 40.0, 6.8), (3.2, 2.6, 2.6), rond=0)
    return m


PALET_STOOMSTAPPER = {
    "koper": KOPER_GLANS, "kap": ((236, 150, 118), "glans", None), "ketel": KOPER_GLANS, "messing": MESSING_GLANS,
    "ijzer": (IJZER, None, None), "voet": (KOPER_D, None, None), "teen": (MESSING_D, None, None), "leer": (LEER, None, None),
    "knop": (ROZE, None, None), "oorbinnen": (ROZE_L, None, None), "gloed": (GLAS, None, None), "wijzer": ((250, 244, 230), None, None),
    "wolk": (WOLK, None, None), "tandwiel": (MESSING, None, None), "tand": (MESSING_D, None, None), "naaf": (KOPER_D, None, None),
}
GLOED_STOOMSTAPPER = {"gloed": (255, 110, 190), "knop": (200, 70, 140), "wolk": (110, 46, 84)}
KOPER_ROLLEN_STOOMSTAPPER = ("koper", "kap", "ketel")


def anims_stoomstapper():
    def stap(lengte, heup, knie, bob):
        h = lengte / 2
        a = {}
        for kant in ("l", "r"):
            # the hip swings (foot forward = -X), the knee bends while the leg comes forward, the foot stays flat
            pts = [(0, -heup), (h, heup), (lengte, -heup)]
            if kant == "r":
                pts = [(0, heup), (h, -heup), (lengte, heup)]
            a["dij_" + kant] = {"rotation": kf([(t, (v, 0, 0)) for t, v in pts])}
            if kant == "l":
                kp = [(0, 0), (h, 0), (h + lengte / 4, knie), (lengte, 0)]
            else:
                kp = [(0, 0), (lengte / 4, knie), (h, 0), (lengte, 0)]
            a["knie_" + kant] = {"rotation": kf([(t, (v, 0, 0)) for t, v in kp])}
            a["voet_" + kant] = {"rotation": kf([(t, (-v * 0.6, 0, 0)) for t, v in kp])}
        a["cabine"] = {"position": kf([(0, (0, 0, 0)), (lengte / 4, (0, bob, 0)), (h, (0, 0, 0)), (3 * lengte / 4, (0, bob, 0)), (lengte, (0, 0, 0))]),
                       "rotation": kf([(0, (0, 0, -3)), (h, (0, 0, 3)), (lengte, (0, 0, -3))])}
        a["stoom"] = {"scale": kf([(0, (1, 1, 1)), (lengte / 4, (1.25, 1.25, 1.25)), (h, (1, 1, 1)), (3 * lengte / 4, (1.25, 1.25, 1.25)), (lengte, (1, 1, 1))]),
                      "position": kf([(0, (0, 0, 0)), (lengte / 4, (0, 1, 0.5)), (h, (0, 0, 0)), (3 * lengte / 4, (0, 1, 0.5)), (lengte, (0, 0, 0))])}
        a.update(golf("oor_l", h, (0, 0, 10)))
        a.update(golf("oor_r", h, (0, 0, -10)))
        return a
    idle = samen(golf("cabine", 2.4, (0, -0.4, 0), "position"), golf("stoom", 1.6, (1.12, 1.12, 1.12), "scale"),
                 golf("stoom", 1.6, (0, 0.6, 0), "position"), golf("oor_l", 2.4, (0, 0, 7)), golf("oor_r", 2.4, (0, 0, -7)),
                 golf("cabine", 4.8, (0, 3, 0)))
    sprong = {"dij_l": {"rotation": kf([(0, (-30, 0, 0))])}, "dij_r": {"rotation": kf([(0, (-24, 0, 0))])},
              "knie_l": {"rotation": kf([(0, (50, 0, 0))])}, "knie_r": {"rotation": kf([(0, (44, 0, 0))])},
              "stoom": {"scale": kf([(0, (1.4, 1.4, 1.4))])}, "oor_l": {"rotation": kf([(0, (0, 0, 25))])},
              "oor_r": {"rotation": kf([(0, (0, 0, -25))])}}
    return {"idle": anim(2.4, idle), "hop": anim(1.0, stap(1.0, 24, 38, 1.0)), "ren": anim(0.6, stap(0.6, 34, 52, 1.6)),
            "sprong": anim(0.4, sprong)}


# =====================================================================================================================
# the Stoompony: a wind-up copper pony (spring tail, pink forelock, glowing wind-up heart, a key that turns in its back)
# =====================================================================================================================
def m_stoompony():
    m = Model("eco_stoompony", px=S, breedte=128, bounds=(2.2, 2.4, 0.9))
    m.bone("root")
    for nm, x, z in (("leg_fl", -2.8, -5.6), ("leg_fr", 2.8, -5.6), ("leg_bl", -2.8, 6.0), ("leg_br", 2.8, 6.0)):
        m.bone(nm, "root", (x, 12, z))
        m.cube(nm, "poot", (x - 1.2, 1.6, z - 1.2), (2.4, 10.6, 2.4))
        m.cube(nm, "messing", (x - 1.5, 6.2, z - 1.5), (3, 1.4, 3), rond=0)
        m.cube(nm, "hoef", (x - 1.5, 0, z - 1.6), (3, 1.8, 3.2), rond=0)
    m.bone("body", "root", (0, 12, 0))
    m.cube("body", "romp", (-4.5, 11, -8.6), (9, 8, 17.2))
    m.cube("body", "messing", (-4, 10.6, -7.5), (8, 0.6, 15), rond=0)
    m.cube("body", "messing", (-4.7, 14.4, -2.2), (9.4, 1.0, 1.0), rond=0)   # a brass seam
    m.cube("body", "gloed", (-1.5, 13.6, -8.9), (3, 3, 0.4), rond=0)          # the wind-up heart (glows)
    m.bone("zadel", "body", (0, 19, 0))
    m.cube("zadel", "leer", (-4.8, 19, -3.5), (9.6, 1.4, 7))
    m.cube("zadel", "deken", (-5.1, 15, -3.0), (0.4, 4.4, 6), rond=0)
    m.spiegel("zadel", "deken", (-5.1, 15, -3.0), (0.4, 4.4, 6), rond=0)
    # the key (behind the saddle; turns about y)
    m.bone("sleutel", "body", (0, 19, 6))
    m.cube("sleutel", "messing", (-0.6, 19, 5.4), (1.2, 3.4, 1.2), rond=0)
    m.cube("sleutel", "messing", (-0.9, 22.2, 5.2), (1.8, 1.6, 1.6), rond=0)
    m.cube("sleutel", "sleutel", (-4.2, 21.6, 5.5), (3.4, 3.2, 1.0), rond=0)
    m.spiegel("sleutel", "sleutel", (-4.2, 21.6, 5.5), (3.4, 3.2, 1.0), rond=0)
    m.cube("sleutel", "gat", (-3.4, 22.4, 5.4), (1.6, 1.6, 1.2), rond=0)
    m.spiegel("sleutel", "gat", (-3.4, 22.4, 5.4), (1.6, 1.6, 1.2), rond=0)
    # the neck with a brass gear-tooth mane, the head with a guh face, ears and a pink fluff forelock
    m.bone("nek", "body", (0, 17, -7.5))
    m.cube("nek", "romp", (-2.3, 16, -12.2), (4.6, 9, 4.6))
    m.bone("manen", "nek", (0, 21, -7.8))
    for y in (17.5, 19.8, 22.1, 24.4):
        m.cube("manen", "kam", (-0.7, y, -8.6), (1.4, 1.6, 1.6), rot=(45, 0, 0), pivot=(0, y + 0.8, -7.8), rond=0)
    m.bone("hoofd", "nek", (0, 24, -10))
    m.cube("hoofd", "kop", (-3.2, 22.4, -15.6), (6.4, 6, 6.6), gezicht={"mood": "blij", "ey": 0.44})
    m.cube("hoofd", "snuit", (-2.4, 22.4, -17.4), (4.8, 3.2, 1.8))
    m.cube("hoofd", "pluis", (-1.2, 28.2, -14.4), (2.4, 1.8, 3.0), rond=0)
    for kant, sx in (("l", -1), ("r", 1)):
        b = "oor_" + kant
        m.bone(b, "hoofd", (sx * 2.1, 28.4, -12), (0, 0, sx * -10))
        if sx < 0:
            m.cube(b, "kop", (-3.2, 28.4, -12.6), (1.9, 3.2, 1.2), rond=0)
        else:
            m.spiegel(b, "kop", (-3.2, 28.4, -12.6), (1.9, 3.2, 1.2), rond=0)
    # the spring tail with a pink fluff tip
    m.bone("tail", "body", (0, 17, 8.6))
    for i, y in enumerate((16.0, 14.8, 13.6, 12.4)):
        m.cube("tail", "veer", (-1.5 + i * 0.1, y, 8.6 + i * 0.5), (3 - i * 0.2, 0.7, 3 - i * 0.2), rond=0)
    m.cube("tail", "messing", (-0.4, 12.4, 9.6), (0.8, 4.4, 0.8), rond=0)
    m.cube("tail", "pluis", (-1.3, 10.3, 9.8), (2.6, 2.2, 2.6), rond=0)
    return m


PALET_STOOMPONY = {
    "romp": ((226, 146, 116), "glans", None), "kop": ((232, 154, 124), "glans", None), "snuit": ((246, 200, 160), None, None),
    "poot": (KOPER, None, None), "hoef": (IJZER, None, None), "messing": MESSING_GLANS, "kam": (MESSING, None, None),
    "leer": (LEER, None, None), "deken": ((255, 170, 206), "strepen", (255, 226, 150)), "sleutel": MESSING_GLANS,
    "gat": (MESSING_D, None, None), "pluis": (ROZE_L, None, None), "veer": (MESSING, None, None), "gloed": (GLAS, None, None),
}
GLOED_STOOMPONY = {"gloed": (255, 110, 190), "pluis": (90, 40, 66)}
KOPER_ROLLEN_STOOMPONY = ("romp", "kop", "poot")


def anims_stoompony():
    a = RD.anims_viervoeter(True)
    for naam, lengte in (("idle", 2.4), ("hop", 0.7), ("ren", 0.4), ("sprong", 0.4)):
        b = a[naam]["bones"]
        if naam in ("hop", "ren"):
            b.update(draai_rond("sleutel", lengte, 360, "y"))
            b["manen"] = {"rotation": kf([(0, (0, 0, -6)), (lengte / 2, (0, 0, 6)), (lengte, (0, 0, -6))])}
        elif naam == "idle":   # tick, tick: a quarter turn now and then
            b["sleutel"] = {"rotation": kf([(0, (0, 0, 0)), (1.0, (0, 0, 0)), (1.2, (0, 90, 0)), (2.2, (0, 90, 0)), (2.4, (0, 180, 0))])}
        else:
            b["sleutel"] = {"rotation": kf([(0, (0, 45, 0))])}
        b["tail"] = {"rotation": kf([(0, (14, 0, -8)), (lengte / 2, (-6, 0, 8)), (lengte, (14, 0, -8))])}
    return a


# =====================================================================================================================
# the Tandwielspin: eight legs, a big gear on its back, two side gears, glowing eyes, little brass mandibles
# =====================================================================================================================
SPIN_HEUPEN = (-4.4, -1.5, 1.5, 4.4)
SPIN_HOEK = (38, 13, -13, -38)


def m_tandwielspin():
    m = Model("eco_tandwielspin", px=S, breedte=160, bounds=(3.2, 2.0, 0.6))
    m.bone("root")
    m.bone("lijf", "root", (0, 10, 0))
    m.cube("lijf", "borst", (-5, 7, -5.5), (10, 6.6, 11))
    m.cube("lijf", "messing", (-5.3, 9.4, -5.8), (10.6, 1.0, 11.6), rond=0)
    m.cube("lijf", "leer", (-3.6, 13.6, -3.6), (7.2, 1.2, 7.2))             # the saddle (z = 0)
    m.cube("lijf", "messing", (-3.9, 13.4, 3.4), (7.8, 2.2, 0.8), rond=0)   # a backrest rim
    # the head: glowing eyes (2 big, 4 small), pink cheeks, brass mandibles
    m.bone("kop", "lijf", (0, 10, -5.5))
    m.cube("kop", "kop", (-4, 7.4, -11), (8, 5.8, 5.6))
    for sx in (-1, 1):
        m.cube("kop", "oog", (sx * 1.7 - 1.05, 9.8, -11.35), (2.1, 2.1, 0.4), rond=0)
        m.cube("kop", "oogje", (sx * 3.1 - 0.55, 11.6, -11.3), (1.1, 1.1, 0.4), rond=0)
        m.cube("kop", "oogje", (sx * 0.9 - 0.5, 12.0, -11.3), (1.0, 1.0, 0.4), rond=0)
        m.cube("kop", "wang", (sx * 3.0 - 0.8, 8.4, -11.25), (1.6, 0.9, 0.3), rond=0)
    for kant, sx in (("l", -1), ("r", 1)):
        b = "kaak_" + kant
        m.bone(b, "kop", (sx * 1.6, 8.0, -11))
        m.cube(b, "messing", (sx * 1.6 - 0.5, 6.4, -12.2), (1.0, 1.8, 1.4), rond=0)
    # the abdomen with the big back gear, side gears, a pink glow core and a little chimney
    m.bone("achterlijf", "lijf", (0, 11, 5))
    m.cube("achterlijf", "lijf", (-6, 7.4, 5), (12, 9, 11))
    m.cube("achterlijf", "messing", (-6.3, 11.0, 8.6), (12.6, 1.2, 4), rond=0)
    m.cube("achterlijf", "gloed", (-2, 10, 15.95), (4, 4, 0.4), rond=0)
    m.cube("achterlijf", "ijzer", (2.4, 16.2, 6.2), (1.4, 3.0, 1.4), rond=0)
    m.bone("stoom", "achterlijf", (3.1, 20, 6.9))
    m.cube("stoom", "wolk", (1.7, 19.2, 5.5), (2.8, 2.4, 2.8), rond=0)
    m.bone("tandwiel_rug", "achterlijf", (0, 16.9, 10.5))
    tandwiel(m, "tandwiel_rug", (0, 16.9, 10.5), 4.2, 1.0, "y")
    for kant, sx in (("l", -1), ("r", 1)):
        b = "tandwiel_" + kant
        c = (sx * 6.5, 12.2, 10.5)
        m.bone(b, "achterlijf", c)
        tandwiel(m, b, c, 2.8, 0.7, "x")
    # eight legs: hip joint, a raised upper segment out to the side, a brass knee, a long shin down to a little foot tip
    for kant, sx in (("l", -1), ("r", 1)):
        for i, (z, hoek) in enumerate(zip(SPIN_HEUPEN, SPIN_HOEK)):
            b = f"poot_{kant}{i + 1}"
            m.bone(b, "lijf", (sx * 5, 10, z), (0, sx * hoek, 0))
            x0 = sx * 5
            m.cube(b, "ijzer", (x0 - 0.9 if sx > 0 else x0 - 1.0, 9.0, z - 0.9), (1.9, 3.6, 1.8), rond=0)
            ux = (x0, x0 + 6.4) if sx > 0 else (x0 - 6.4, x0)
            m.cube(b, "poot", (ux[0], 12.0, z - 0.7), (6.4, 1.5, 1.4), rond=0)
            kx = sx * 11.6
            m.cube(b, "messing", (kx - 1.0, 11.4, z - 1.0), (2.0, 2.6, 2.0), rond=0)
            m.cube(b, "scheen", (kx - 0.65, 0.6, z - 0.65), (1.3, 11.0, 1.3), rond=0)
            m.cube(b, "messing", (kx - 0.9, 0, z - 0.9), (1.8, 0.8, 1.8), rond=0)
    return m


PALET_TANDWIELSPIN = {
    "borst": KOPER_GLANS, "kop": ((232, 150, 116), "glans", None), "lijf": KOPER_GLANS, "messing": MESSING_GLANS,
    "ijzer": (IJZER, None, None), "poot": (KOPER, None, None), "scheen": (KOPER_D, None, None), "leer": (LEER, None, None),
    "oog": ((255, 120, 200), None, None), "oogje": ((255, 170, 230), None, None), "wang": (ROZE_L, None, None),
    "gloed": (GLAS, None, None), "wolk": (WOLK, None, None), "tandwiel": (MESSING, None, None), "tand": (MESSING_D, None, None),
    "naaf": (KOPER_D, None, None),
}
GLOED_TANDWIELSPIN = {"oog": (255, 90, 190), "oogje": (255, 150, 220), "gloed": (255, 110, 190), "wang": (90, 30, 60)}
KOPER_ROLLEN_TANDWIELSPIN = ("borst", "kop", "lijf", "poot")


def _poten(lengte, zwaai, til):
    """The spider gait: legs 1/3 of one side + 2/4 of the other lift and swing together, the other group half a cycle later.
    Per leg a cycle of four poses: back on the ground, lifted halfway, forward on the ground, halfway back (on the ground)."""
    a = {}
    for kant, sx in (("l", -1), ("r", 1)):
        for i, hoek in enumerate(SPIN_HOEK):
            f = 0 if (i + (0 if kant == "l" else 1)) % 2 == 0 else 2
            y0 = sx * hoek
            standen = [(0, y0 - sx * zwaai, 0), (0, y0, -sx * til), (0, y0 + sx * zwaai, 0), (0, y0, 0)]
            pts = [(k * lengte / 4, standen[(k + f) % 4]) for k in range(5)]
            a[f"poot_{kant}{i + 1}"] = {"rotation": kf(pts)}
    return a


def anims_tandwielspin():
    idle = samen(draai_rond("tandwiel_rug", 4.0, 360, "y"), draai_rond("tandwiel_l", 2.0, 360, "x"),
                 draai_rond("tandwiel_r", 2.0, -360, "x"), golf("lijf", 2.0, (0, 0.35, 0), "position"),
                 golf("kaak_l", 1.0, (0, 10, 0)), golf("kaak_r", 1.0, (0, -10, 0)), golf("stoom", 2.0, (1.15, 1.15, 1.15), "scale"),
                 golf("kop", 4.0, (0, 5, 0)))
    for kant, sx in (("l", -1), ("r", 1)):
        for i, hoek in enumerate(SPIN_HOEK):
            idle[f"poot_{kant}{i + 1}"] = {"rotation": kf([(0, (0, sx * hoek, 0)), (2.0, (0, sx * hoek, 0))])}

    def loop(lengte, zwaai, til, bob):
        a = _poten(lengte, zwaai, til)
        a.update(draai_rond("tandwiel_rug", lengte * 2, 720, "y"))
        a.update(draai_rond("tandwiel_l", lengte, 360, "x"))
        a.update(draai_rond("tandwiel_r", lengte, -360, "x"))
        a.update(golf("lijf", lengte / 2, (0, bob, 0), "position"))
        a.update(golf("stoom", lengte / 2, (1.25, 1.25, 1.25), "scale"))
        a.update(golf("kaak_l", lengte / 2, (0, 14, 0)))
        a.update(golf("kaak_r", lengte / 2, (0, -14, 0)))
        return a
    sprong = {"tandwiel_rug": {"rotation": kf([(0, (0, 0, 0)), (0.4, (0, 180, 0))])}}
    for kant, sx in (("l", -1), ("r", 1)):
        for i, hoek in enumerate(SPIN_HOEK):
            sprong[f"poot_{kant}{i + 1}"] = {"rotation": kf([(0, (0, sx * hoek * 0.6, -sx * 22))])}
    return {"idle": anim(4.0, idle), "hop": anim(0.8, loop(0.8, 12, 16, 0.4)), "ren": anim(0.45, loop(0.45, 18, 22, 0.7)),
            "sprong": anim(0.4, sprong)}


# =====================================================================================================================
# coats, glow, rivets, icons
# =====================================================================================================================
MOUNTS = {
    # id: (model, anims, palette, glow roles, copper roles that a coat recolours)
    "vadsfiets": (m_vadsfiets, anims_vadsfiets, PALET_VADSFIETS, GLOED_VADSFIETS, KOPER_ROLLEN_VADSFIETS),
    "stoomstapper": (m_stoomstapper, anims_stoomstapper, PALET_STOOMSTAPPER, GLOED_STOOMSTAPPER, KOPER_ROLLEN_STOOMSTAPPER),
    "stoompony": (m_stoompony, anims_stoompony, PALET_STOOMPONY, GLOED_STOOMPONY, KOPER_ROLLEN_STOOMPONY),
    "tandwielspin": (m_tandwielspin, anims_tandwielspin, PALET_TANDWIELSPIN, GLOED_TANDWIELSPIN, KOPER_ROLLEN_TANDWIELSPIN),
}
# the coats (vacht id -> main colour); "naturel" = the normal texture. Java: zone7.rijdieren.Z7Rijdieren.VACHTEN (same ids)
VACHTEN = {
    "vadsfiets": {"messing": (232, 190, 98), "patina": (112, 198, 170), "zuurstok": (255, 176, 210)},
    "stoomstapper": {"messing": (232, 190, 98), "patina": (112, 198, 170), "nachtstaal": (92, 96, 150)},
    "stoompony": {"messing": (232, 190, 98), "patina": (112, 198, 170), "roze": (255, 164, 204)},
    "tandwielspin": {"messing": (232, 190, 98), "patina": (112, 198, 170), "nachtkoper": (120, 78, 132)},
}
# the first coat colour per mount is the "naturel" swatch (Java copies these as ARGB)
NATUREL = {"vadsfiets": KOPER, "stoomstapper": (236, 150, 118), "stoompony": (226, 146, 116), "tandwielspin": KOPER}


def palet_vacht(palet, rollen, kleur):
    p = dict(palet)
    basis = palet[rollen[0]][0]
    for rol in rollen:
        oud = palet[rol]
        f = sum(oud[0]) / max(1, sum(basis))
        p[rol] = (TR._schaal(kleur, f), oud[1], oud[2])
    return p


def klinknagels(img, m, rollen, seed):
    """Little brass rivets along the top and bottom edges of the big copper faces (painted on the finished texture)."""
    a = np.asarray(img).copy()
    for reg in m.regios:
        if reg["rol"] not in rollen or reg["f"] not in ("north", "south", "east", "west") or reg.get("gezicht"):
            continue
        x, y, w, h = reg["r"]
        if w < 5 or h < 4:
            continue
        x0, y0, x1, y1 = x * S, y * S, (x + w) * S, (y + h) * S
        for ry in (y0 + 3, y1 - 5):
            for rx in range(x0 + 4, x1 - 4, 9):
                a[ry:ry + 2, rx:rx + 2, :3] = (255, 226, 150)
                a[ry + 2, rx:rx + 2, :3] = np.clip(a[ry + 2, rx:rx + 2, :3].astype(int) * 0.6, 0, 255)
    return Image.fromarray(a)


def _alpha(img):
    """A glowmask with transparency: black = nothing (for GuhRenderTypes.eyes, which adds)."""
    a = np.asarray(img).copy()
    zwart = a[..., :3].sum(axis=2) < 12
    a[zwart, 3] = 0
    return Image.fromarray(a)


def icoon(naam):
    """The saddle icon of a mount (16x16): a tiny picture of it."""
    d = Doek()
    if naam == "vadsfiets":
        d.disc(4, 11, 3.2, RUBBER)
        d.disc(4, 11, 1.6, KOPER)
        d.disc(12, 12, 2.4, RUBBER)
        d.disc(12, 12, 1.1, KOPER)
        d.lijn(4, 11, 12, 11, KOPER)
        d.rect(9, 6, 13, 10, KOPER)
        d.rect(9, 7, 13, 7, MESSING)
        d.rect(7, 6, 8, 6, LEER)
        d.lijn(4, 11, 4, 4, KOPER)
        d.rect(2, 3, 6, 3, MESSING)
        d.rect(10, 4, 11, 5, IJZER)
        d.disc(11.5, 2, 1.6, WOLK)
        d.px(3, 6, (255, 214, 150))
        d.px(4, 6, (255, 214, 150))
    elif naam == "stoomstapper":
        d.rect(3, 2, 12, 9, (236, 150, 118))
        d.rect(3, 1, 4, 2, (236, 150, 118))
        d.rect(11, 1, 12, 2, (236, 150, 118))
        d.gezicht(7, 5)
        d.lijn(5, 10, 4, 14, MESSING)
        d.lijn(10, 10, 11, 14, MESSING)
        d.rect(2, 14, 5, 15, KOPER_D)
        d.rect(10, 14, 13, 15, KOPER_D)
        d.rect(13, 3, 14, 6, IJZER)
        d.px(14, 1, WOLK)
        d.px(13, 2, WOLK)
    elif naam == "stoompony":
        d.rect(3, 7, 12, 10, (226, 146, 116))
        d.rect(10, 3, 13, 7, (232, 154, 124))
        d.rect(13, 5, 14, 6, (246, 200, 160))
        d.px(11, 4, (40, 26, 40))
        d.px(10, 2, (232, 154, 124))
        d.px(12, 2, ROZE_L)
        for x in (4, 6, 9, 11):
            d.rect(x, 11, x, 14, KOPER)
            d.px(x, 15, IJZER)
        d.rect(6, 6, 8, 6, LEER)
        d.lijn(4, 6, 4, 4, MESSING)
        d.rect(2, 3, 6, 3, MESSING)
        d.px(2, 8, MESSING)
        d.px(1, 9, ROZE_L)
    else:   # tandwielspin
        d.disc(9, 9, 4.2, KOPER)
        d.disc(5, 9, 2.6, (232, 150, 116))
        for i in range(4):
            y = 7 + i * 2
            d.lijn(4, y, 1, y + 2, KOPER_D)
            d.lijn(13, y, 15, y + 3, KOPER_D)
        d.disc(10, 6, 2.2, MESSING)
        d.px(10, 6, MESSING_D)
        d.px(4, 8, (255, 90, 190))
        d.px(6, 8, (255, 90, 190))
    d.schaduw()
    return d.rand()


# =====================================================================================================================
# texts (nl; en_us gets the same Dutch text)
# =====================================================================================================================
NAMEN = {"vadsfiets": "Vadsfiets", "stoomstapper": "Stoomstapper", "stoompony": "Stoompony", "tandwielspin": "Tandwielspin"}
EIGEN = {
    "vadsfiets": "Een koperen driewieler met een stoomketeltje en een roze pufwolkje. Op straten, paden en trapjes is hij razendsnel, njeg! Maar daarbuiten trapt hij zich een ongeluk: in het gras is alleen Slakkie trager.",
    "stoomstapper": "Een tweebenige stoomloper met een guhkop als cabine. Langzaam maar stevig: hij stapt zo over drie blokken hoog "
                    "en schrikt niet van de eerste klap.",
    "stoompony": "Een opwindpony van koper met een sleutel in zijn rug. Hij begint rustig, maar hoe langer je doorrijdt, hoe sneller "
                 "hij wordt (tot 22% erbij). Stilstaan = opnieuw opwinden. Springt lekker hoog!",
    "tandwielspin": "Een achtpotige koperen automaat met draaiende tandwielen en gloeiende oogjes. Hij klautert tegen muren op "
                    "(tot zes blokken hoog). Zeldzaam, vahoeg!",
}
NOG_NIET = {
    "vadsfiets": "Help Vadswatt in hoofdstap 3 (het Raderstation): dan krijg je je eigen Vadsfiets.",
    "stoomstapper": "Doe de rijdierklus van Monteur Moer bij het Ertsstation in Vadswatt: dan stapt er een Stoomstapper met je mee.",
    "stoompony": "Help Boer Bougie op het platteland van Vadswatt: hij windt een Stoompony voor je op.",
    "tandwielspin": "Zeldzaam uit de raid De Wijstoren (zone 7). Elke keer 10% kans, en zeker na 15 keer pech.",
}
BRON = {
    "vadsfiets": "Quest: hoofdstap 3 van Vadswatt (het Raderstation).",
    "stoomstapper": "Quest: de rijdierklus van Monteur Moer (Ertsstation, Vadswatt).",
    "stoompony": "Quest: Boer Bougie (platteland van Vadswatt).",
    "tandwielspin": "Zeldzaam uit de raid De Wijstoren (zone 7).",
}
VACHTNAMEN = {
    "vadsfiets": {"naturel": "Roodkoper", "messing": "Messing", "patina": "Kopergroen", "zuurstok": "Zuurstok"},
    "stoomstapper": {"naturel": "Roodkoper", "messing": "Messing", "patina": "Kopergroen", "nachtstaal": "Nachtstaal"},
    "stoompony": {"naturel": "Roodkoper", "messing": "Messing", "patina": "Kopergroen", "roze": "Roze Pluis"},
    "tandwielspin": {"naturel": "Roodkoper", "messing": "Messing", "patina": "Kopergroen", "nachtkoper": "Nachtkoper"},
}
Z = "vadsrijk.z7rijdier."
TEKSTEN_Z7 = {
    Z + "al": "Die heb je al, vads.",
    Z + "pech.waar.raid": "de raid De Wijstoren (zone 7)",
    Z + "tip.weg": "Vadsfiets: op straten, paden en trapjes ben je razendsnel. Blijf op de weg, in het gras gaat het heeeel traag!",
    Z + "tip.opwind": "Stoompony: blijf doorrijden, dan windt hij zich op en gaat hij steeds harder. VAHOEG!",
    Z + "tip.klim": "Tandwielspin: loop tegen een muur aan en hij klautert omhoog (tot zes blokken).",
    Z + "tip.stap": "Stoomstapper: hij stapt zo over drie blokken hoog, en een klap schudt hij van zich af.",
    Z + "opgewonden": "Tik tik tik... je Stoompony is helemaal opgewonden!",
}


def teksten():
    t = {}
    E, R = "vadsrijk.economie.", "vadsrijk.rijdier."
    for n, naam in NAMEN.items():
        t[f"entity.guhs.vr_eco_{n}"] = naam
        t[E + "rijdier." + n] = naam
        t[f"item.guhs.vr_item_zadel_{n}"] = ("Sleuteltje van de " if n == "vadsfiets" else "Zadel van de ") + naam
        t[E + "rijdier.eigen." + n] = EIGEN[n]
        t[E + "stal.nog_niet." + n] = NOG_NIET[n]
        t[R + "bron.api.z7_" + n] = BRON[n]
        t[R + "bron.prestatie.lv10_" + n] = f"Prestatie: je {naam} op level 10."
        for v, vn in VACHTNAMEN[n].items():
            t[R + f"vacht.{n}.{v}"] = vn
    t.update(TEKSTEN_Z7)
    return t


# =====================================================================================================================
# writing
# =====================================================================================================================
def controleer(naam, m, anims):
    bones = {b["name"] for b in m.bones}
    for an, a in anims.items():
        for b in a["bones"]:
            assert b in bones, f"{naam}: anim {an} moves unknown bone {b}"
    for nodig in ("idle", "hop", "ren", "sprong"):
        assert nodig in anims, f"{naam}: anim {nodig} missing"


def assets(a, w=vw._schrijf_json):
    geo = os.path.join(a, "geckolib", "models", "entity")
    ani = os.path.join(a, "geckolib", "animations", "entity")
    etex = os.path.join(a, "textures", "entity")
    for i, (n, (maak, maak_anims, pal, glow, rollen)) in enumerate(MOUNTS.items()):
        with z4._v2():
            m = maak()
        an = maak_anims()
        controleer(n, m, an)
        w(os.path.join(geo, f"vr_eco_{n}.geo.json"), m.geo())
        w(os.path.join(ani, f"vr_eco_{n}.animation.json"), anim_bestand(an))
        seed = 7700 + i * 10
        nagels = rollen + ("messing",)
        vw._png(os.path.join(etex, f"vr_eco_{n}.png"), klinknagels(vw.schilder(m, pal, "blij", seed, False), m, nagels, seed))
        for v, kleur in VACHTEN[n].items():
            vw._png(os.path.join(etex, f"vr_eco_{n}_{v}.png"),
                    klinknagels(vw.schilder(m, palet_vacht(pal, rollen, kleur), "blij", seed, False), m, nagels, seed))
        vw._png(os.path.join(etex, f"vr_eco_{n}_glowmask.png"), _alpha(vw.gloed(m, glow, seed + 5)))
        mask = TR.model_masker(m, rollen)
        for j, p in enumerate(TR.PATRONEN):
            vw._png(os.path.join(etex, f"vr_rijpatroon_{n}_{p}.png"), Image.fromarray(TR.patroon(mask, n, p, seed + 50 + j)))
        icoon(n).png(os.path.join(a, "textures", "item", RD.ITEM_TEX, f"vr_item_zadel_{n}.png"))
        w(os.path.join(a, "models", "item", f"vr_item_zadel_{n}.json"),
          {"parent": "minecraft:item/generated", "textures": {"layer0": f"guhs:item/{RD.ITEM_TEX}/vr_item_zadel_{n}"}})
        w(os.path.join(a, "items", f"vr_item_zadel_{n}.json"), {"model": {"type": "minecraft:model", "model": f"guhs:item/vr_item_zadel_{n}"}})
    return len(MOUNTS)


def build(h):
    assets(h.A, h.w)
    for k, nl in teksten().items():
        h.lang(k, nl, nl)   # (make_v2.lang(key, en, nl): en_us gets the Dutch text too)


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
    print(f"vadsrijk_z7rijdieren: {n} mounts, {len(t)} texts")


if __name__ == "__main__":
    _direct()
