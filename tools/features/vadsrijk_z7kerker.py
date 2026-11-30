"""
1.11 zone 7 "Vadswatt", the KERKER slice (Z7_CONTRACT / Z7_IDS "kerker"; Java: feature/vadsrijk/zone7/kerker):
  * the four bosses (geckolib entity/vr_z7_baas_<id>): Ketelsmoor (a fat copper boiler automaton with a grey damper lid),
    Opperdemper Sus (the Dempers' foreman: a Mika with enormous grey earmuffs and a cushion on a stick), De Grote Demper (Kootje,
    a big Mika in a grey coat with the dempdeken on his back), De Ontspoorde Boorkop (a drill automaton on tracks, a worried
    little face in its cab). Cute guh style, copper / brass / pink glow. Every boss file also gets the six generic vfx_*
    animations (tools/features/vadsrijk_t_vfx.py generiek(): GeckoLib crashes the client on a missing triggered animation).
  * the mechanic objects vr_z7kerker_klep (a valve wheel on a pipe) and vr_z7kerker_dekenhaak (a brass hook with a grey knot);
  * textures in textures/vadsrijk/zone7/kerker/ (+ _glowmask for the AutoGlowing layer), the Gedempt effect icon;
  * all texts (nl; en_us gets the same Dutch, BRIEF_Z7).

Standalone (from the project root): PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_z7kerker.py
"""
import json
import os
import sys

from PIL import Image, ImageDraw

try:
    from features import vadsrijk_wezens as vw
    from features import vadsrijk_z2_wezens as z2
    from features import vadsrijk_t_z4wezens as z4
    from features import vadsrijk_t_z5wezens as z5
    from features import vadsrijk_t_vfx as tvfx
except ImportError:                                   # (run as a script from the project root)
    sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
    from features import vadsrijk_wezens as vw
    from features import vadsrijk_z2_wezens as z2
    from features import vadsrijk_t_z4wezens as z4
    from features import vadsrijk_t_z5wezens as z5
    from features import vadsrijk_t_vfx as tvfx

Model, kf, anim, anim_bestand = vw.Model, vw.kf, vw.anim, vw.anim_bestand
samen, adem, een, stil = z2.samen, z2.adem, z2.een, z2.stil
bob, draai, hup = z4.bob, z4.draai, z4.hup
TSUB = "vadsrijk/zone7/kerker"
KOPER = ((214, 128, 82), "glans", None)
KOPER2 = ((188, 108, 70), "strepen", (160, 90, 60))
MESSING = ((226, 182, 96), "glans", None)
IJZER = ((96, 92, 104), None, None)
GLOED = ((255, 122, 200), None, None)
GRIJS = ((150, 148, 162), "plekjes", (170, 168, 182))


def lk(a, t=0.5, as_=0):
    v = lambda s: tuple(s if j == as_ else 0 for j in range(3))
    return {"rotation": kf([(0, v(a)), (t / 2, v(-a)), (t, v(a))])}


def spin(bone, t, as_=2, keer=1):
    v = lambda d: tuple(d if j == as_ else 0 for j in range(3))
    return {bone: {"rotation": kf([(0, v(0)), (t, v(360 * keer))])}}


# ===================================================================================================================== bosses
def m_ketelsmoor():
    m = Model("vr_z7_baas_ketelsmoor", px=4, breedte=128, bounds=(3, 3.4, 1.6))
    m.bone("root")
    for nm, x, z in (("poot_lv", -6, -5), ("poot_rv", 6, -5), ("poot_la", -6, 5), ("poot_ra", 6, 5)):
        m.bone(nm, "root", (x, 5, z))
        m.cube(nm, "ijzer", (x - 1.6, 0, z - 1.6), (3.2, 5, 3.2))
        m.cube(nm, "messing", (x - 2, 0, z - 2.4), (4, 1.4, 4.4))
    m.bone("lijf", "root", (0, 5, 0))
    m.cube("lijf", "koper", (-9, 5, -8), (18, 16, 16), gezicht={"mood": "boos", "ey": 0.55})
    for y in (8, 18):
        m.cube("lijf", "messing", (-9.4, y, -8.4), (18.8, 1.2, 16.8))
    m.cube("lijf", "gloed", (-9.6, 11, -2.5), (0.6, 5, 5))
    m.cube("lijf", "gloed", (9.0, 11, -2.5), (0.6, 5, 5))
    m.cube("lijf", "meter", (-3, 14.5, 7.6), (6, 6, 0.8))
    m.cube("lijf", "ijzer", (3, 21, 3), (3.4, 7, 3.4))
    m.cube("lijf", "ijzer", (2.6, 27.5, 2.6), (4.2, 1.2, 4.2))
    m.bone("deksel", "lijf", (0, 21, 6))
    m.cube("deksel", "grijs", (-8.6, 21, -7.6), (17.2, 3, 15.2))
    m.cube("deksel", "messing", (-2.5, 24, -2.5), (5, 0.8, 5))
    m.cube("deksel", "messing", (-0.6, 24.8, -0.6), (1.2, 1.5, 1.2))
    for kant, sx in (("l", -1), ("r", 1)):
        b = "arm_" + kant
        m.bone(b, "lijf", (sx * 9, 16, 0))
        ox = -13 if sx < 0 else 9
        m.cube(b, "koper2", (ox, 9, -1.6), (4, 7, 3.2))
        m.cube(b, "messing", (ox - 0.4, 7, -2), (4.8, 2, 4))
    a = {
        "idle": anim(2.4, samen(adem("lijf", 2.4, 1.03), {"deksel": {"rotation": kf([(0, (0, 0, 0)), (1.2, (-4, 0, 0)), (2.4, (0, 0, 0))])}})),
        "walk": anim(0.8, samen({"poot_lv": lk(25, 0.8), "poot_ra": lk(25, 0.8), "poot_rv": lk(-25, 0.8), "poot_la": lk(-25, 0.8)},
                                bob("lijf", 0.8, 0.6))),
        "aanval": een(0.6, {"arm_r": {"rotation": kf([(0, (0, 0, 0)), (0.25, (-110, 0, 0)), (0.4, (20, 0, 0)), (0.6, (0, 0, 0))])}}),
        "stoot": een(0.8, {"arm_l": {"rotation": kf([(0, (0, 0, 0)), (0.3, (-90, 0, 0)), (0.8, (0, 0, 0))])},
                           "arm_r": {"rotation": kf([(0, (0, 0, 0)), (0.3, (-90, 0, 0)), (0.8, (0, 0, 0))])},
                           "lijf": {"scale": kf([(0, (1, 1, 1)), (0.3, (1.08, 0.94, 1.08)), (0.8, (1, 1, 1))])}}),
        "deksel": een(1.2, {"deksel": {"rotation": kf([(0, (0, 0, 0)), (0.3, (-70, 0, 0)), (0.9, (-70, 0, 0)), (1.2, (-20, 0, 0))])}}),
        "fluit": een(1.0, {"deksel": {"position": kf([(0, (0, 0, 0)), (0.15, (0, 2, 0)), (0.3, (0, 0, 0)), (0.45, (0, 2, 0)), (0.6, (0, 0, 0))])},
                           "lijf": {"scale": kf([(0, (1, 1, 1)), (0.3, (1.06, 1.06, 1.06)), (1.0, (1, 1, 1))])}}),
        "sprong": een(1.5, {"root": {"position": kf([(0, (0, 0, 0)), (0.2, (0, -1, 0)), (0.8, (0, 8, 0)), (1.5, (0, 0, 0))])}}),
    }
    pal = {"koper": KOPER, "koper2": KOPER2, "messing": MESSING, "ijzer": IJZER, "gloed": GLOED, "grijs": GRIJS,
           "meter": ((236, 230, 210), None, None)}
    return m, a, pal


def _mika_demper(naam, grootte_oor=1.0, vest=((112, 112, 128), "strepen", (150, 150, 170))):
    m, a = z2.mika(naam, "houweel")
    o = grootte_oor
    for sx in (-1, 1):
        x = -4.6 - 2.4 * o if sx < 0 else 4.6
        m.cube("kop", "oorwarmer", (x, 19.5, -2.6 * o), (2.4 * o, 5 * o, 5.2 * o))
    m.cube("kop", "band", (-5, 26.2, -0.8), (10, 1.2, 1.6))
    m.cube("lijf", "badge", (-1, 14, -2.9), (2, 2, 0.4))
    a["walk"] = a["loop"]
    a["stamp"] = a["klap"]
    a["fluit"] = een(0.8, {"arm_l": {"rotation": kf([(0, (0, 0, 0)), (0.2, (-140, 0, 0)), (0.6, (-140, 0, 0)), (0.8, (0, 0, 0))])},
                           "kop": {"rotation": kf([(0, (0, 0, 0)), (0.3, (-15, 0, 0)), (0.8, (0, 0, 0))])}})
    pal = z5.mika_pal(vest, helm=((84, 84, 98), "plekjes", (100, 100, 116)), oorwarmer=GRIJS, band=((60, 60, 72), None, None),
                      badge=GLOED, kussen=((168, 166, 182), "plekjes", (186, 184, 198)), lamp=((150, 148, 162), None, None))
    return m, a, pal


def m_opperdemper():
    m, a, pal = _mika_demper("vr_z7_baas_opperdemper", 1.25)
    m.cube("wapen", "kussen", (2.6, 19.0, -7.0), (4.2, 4.2, 7), rot=(-60, 0, 0), pivot=(4.7, 9.5, 0))
    a["zwaai"] = een(1.2, {"arm_r": {"rotation": kf([(0, (0, 0, 0)), (0.4, (-60, -70, 0)), (0.9, (-60, 80, 0)), (1.2, (0, 0, 0))])},
                           "lijf": {"rotation": kf([(0, (0, 0, 0)), (0.4, (0, -25, 0)), (0.9, (0, 30, 0)), (1.2, (0, 0, 0))])}})
    return m, a, pal


def m_grote_demper():
    m, a, pal = _mika_demper("vr_z7_baas_grote_demper", 1.5, vest=((92, 90, 104), "strepen", (124, 122, 138)))
    m.cube("lijf", "jas", (-4.3, 8.4, -2.9), (8.6, 9.8, 5.8))
    m.bone("deken", "lijf", (0, 18, 2.6))
    m.cube("deken", "deken", (-6.5, 3, 2.6), (13, 15, 1))
    m.cube("deken", "dekenrand", (-6.8, 2.4, 2.4), (13.6, 1.2, 1.4))
    m.cube("wapen", "kussen", (2.4, 18.5, -7.5), (4.6, 4.6, 8), rot=(-60, 0, 0), pivot=(4.7, 9.5, 0))
    a["zwiep"] = een(1.0, {"deken": {"rotation": kf([(0, (0, 0, 0)), (0.3, (-80, 0, 0)), (0.6, (-100, 40, 0)), (1.0, (0, 0, 0))])},
                           "arm_l": {"rotation": kf([(0, (0, 0, 0)), (0.3, (-150, 0, -20)), (1.0, (0, 0, 0))])}})
    a["houd"] = anim(1.6, {"arm_l": {"rotation": kf([(0, (-160, 0, -15)), (0.8, (-165, 0, -15)), (1.6, (-160, 0, -15))])},
                           "arm_r": {"rotation": kf([(0, (-160, 0, 15)), (0.8, (-165, 0, 15)), (1.6, (-160, 0, 15))])},
                           "deken": {"rotation": kf([(0, (-30, 0, 0)), (0.8, (-38, 0, 0)), (1.6, (-30, 0, 0))])}}, loop=False)
    a["duizel"] = een(2.0, {"kop": {"rotation": kf([(0, (0, 0, 0)), (0.4, (0, 0, 15)), (0.8, (0, 0, -15)), (1.2, (0, 0, 15)), (1.6, (0, 0, -10)),
                                                    (2.0, (0, 0, 0))])},
                            "lijf": {"rotation": kf([(0, (0, 0, 0)), (0.5, (8, 0, 0)), (2.0, (0, 0, 0))])}})
    pal.update({"jas": ((104, 102, 118), "strepen", (88, 86, 100)), "deken": ((140, 138, 152), "plekjes", (120, 118, 132)),
                "dekenrand": ((210, 120, 170), None, None)})
    return m, a, pal


def m_boorkop():
    m = Model("vr_z7_baas_boorkop", px=4, breedte=128, bounds=(3.2, 2.8, 2.4))
    m.bone("root")
    for kant, sx in (("l", -1), ("r", 1)):
        b = "rups_" + kant
        m.bone(b, "root", (sx * 8.5, 2.5, 0))
        m.cube(b, "rups", (sx * 8.5 - 2.5, 0, -9), (5, 5, 18))
        for z in (-6, 0, 6):
            m.cube(b, "messing", (sx * 8.5 - 2.8, 1.5, z - 1), (5.6, 2, 2))
    m.bone("lijf", "root", (0, 5, 0))
    m.cube("lijf", "koper", (-7, 5, -7), (14, 10, 14))
    m.cube("lijf", "messing", (-7.4, 9, -7.4), (14.8, 1.2, 14.8))
    m.cube("lijf", "koper2", (-5, 15, -3), (10, 8, 8), gezicht={"mood": "o", "ey": 0.55})
    m.cube("lijf", "ijzer", (2, 23, 1.5), (2.6, 5, 2.6))
    m.cube("lijf", "gloed", (-6.2, 12.5, -7.7), (2.2, 2.2, 0.6))
    m.cube("lijf", "gloed", (4.0, 12.5, -7.7), (2.2, 2.2, 0.6))
    m.bone("boor", "lijf", (0, 10, -7))
    m.cube("boor", "boor", (-4, 6, -11), (8, 8, 4))
    m.cube("boor", "boor", (-3, 7, -14), (6, 6, 3))
    m.cube("boor", "boor", (-2, 8, -16.5), (4, 4, 2.5))
    m.cube("boor", "messing", (-1, 9, -18.5), (2, 2, 2))
    a = {
        "idle": anim(2.0, samen(spin("boor", 2.0), adem("lijf", 2.0, 1.02))),
        "walk": anim(0.6, samen(spin("boor", 0.6), bob("lijf", 0.6, 0.4))),
        "aanval": een(0.6, samen(spin("boor", 0.3), {"lijf": {"position": kf([(0, (0, 0, 0)), (0.2, (0, 0, -3)), (0.6, (0, 0, 0))])}})),
        "stoot": een(1.0, samen(spin("boor", 0.25, keer=1), {"lijf": {"rotation": kf([(0, (0, 0, 0)), (0.2, (12, 0, 0)), (1.0, (0, 0, 0))])}})),
        "duik": een(1.0, {"root": {"position": kf([(0, (0, 0, 0)), (0.3, (0, 2, 0)), (1.0, (0, -26, 0))]),
                                   "rotation": kf([(0, (0, 0, 0)), (0.3, (-50, 0, 0)), (1.0, (-80, 0, 0))])}}),
        "boven": een(0.8, {"root": {"position": kf([(0, (0, -20, 0)), (0.5, (0, 3, 0)), (0.8, (0, 0, 0))]),
                                    "rotation": kf([(0, (-60, 0, 0)), (0.5, (10, 0, 0)), (0.8, (0, 0, 0))])}}),
        "vast": anim(1.0, {"lijf": {"rotation": kf([(0, (0, 0, 0)), (0.1, (0, 0, 4)), (0.2, (0, 0, -4)), (0.3, (0, 0, 3)), (0.4, (0, 0, 0))])},
                           "boor": {"rotation": kf([(0, (0, 0, 0)), (1.0, (0, 0, 30))])}}, loop=False),
        "toet": een(1.2, {"lijf": {"scale": kf([(0, (1, 1, 1)), (0.2, (1.08, 1.1, 1.08)), (0.4, (1, 1, 1)), (0.6, (1.08, 1.1, 1.08)), (1.2, (1, 1, 1))])}}),
    }
    pal = {"koper": KOPER, "koper2": ((232, 150, 100), "glans", None), "messing": MESSING, "ijzer": IJZER, "gloed": GLOED,
           "rups": ((70, 64, 72), "strepen", (52, 48, 56)), "boor": ((168, 170, 180), "strepen", (120, 122, 134))}
    return m, a, pal


# ===================================================================================================================== objects
def m_klep():
    m = Model("vr_z7kerker_klep", px=4, breedte=64, bounds=(1, 1.2, 0.5))
    m.bone("root")
    m.cube("root", "ijzer", (-1.5, 0, -1.5), (3, 8, 3))
    m.cube("root", "koper", (-2.2, 0, -2.2), (4.4, 1.2, 4.4))
    m.cube("root", "meter", (-1.2, 5, -1.9), (2.4, 2.4, 0.4))
    m.bone("wiel", "root", (0, 9, 0))
    for c in (((-4, 8.6, -0.6), (8, 0.8, 1.2)), ((-0.6, 8.6, -4), (1.2, 0.8, 8)), ((-4, 8.6, -4), (8, 0.8, 0.8)), ((-4, 8.6, 3.2), (8, 0.8, 0.8)),
              ((-4, 8.6, -4), (0.8, 0.8, 8)), ((3.2, 8.6, -4), (0.8, 0.8, 8))):
        m.cube("wiel", "messing", c[0], c[1])
    m.cube("wiel", "gloed", (-1, 9.2, -1), (2, 1, 2))
    draai_ = {"wiel": {"rotation": kf([(0, (0, 0, 0)), (0.8, (0, 180, 0))])}}
    a = {"idle": anim(2.0, {"wiel": {"scale": kf([(0, (1, 1, 1)), (1.0, (1.04, 1, 1.04)), (2.0, (1, 1, 1))])}}),
         "open": een(0.8, draai_), "klop": een(0.8, draai_), "schiet": een(0.8, draai_), "pomp": een(0.8, draai_), "grijp": een(0.8, draai_)}
    pal = {"ijzer": IJZER, "koper": KOPER, "messing": MESSING, "gloed": GLOED, "meter": ((236, 230, 210), None, None)}
    return m, a, pal


def m_dekenhaak():
    m = Model("vr_z7kerker_dekenhaak", px=4, breedte=64, bounds=(1, 1.8, 0.5))
    m.bone("root")
    m.cube("root", "koper", (-2, 0, -2), (4, 1.5, 4))
    m.cube("root", "messing", (-1, 1.5, -1), (2, 13, 2))
    m.cube("root", "touw", (-2, 9, -2), (4, 3, 4))
    m.bone("haak", "root", (0, 14.5, 0))
    m.cube("haak", "messing", (-1, 14.5, -3.5), (2, 1.6, 4.5))
    m.cube("haak", "messing", (-1, 12.5, -3.5), (2, 2.2, 1.4))
    m.cube("haak", "gloed", (-0.8, 16.2, -0.8), (1.6, 1.6, 1.6))
    schud = {"haak": {"rotation": kf([(0, (0, 0, 0)), (0.2, (-40, 0, 0)), (0.4, (-20, 0, 0)), (0.6, (-45, 0, 0)), (1.0, (0, 0, 0))])}}
    a = {"idle": anim(2.0, {"haak": {"rotation": kf([(0, (0, 0, 0)), (1.0, (-5, 0, 0)), (2.0, (0, 0, 0))])}}),
         "grijp": een(1.0, schud), "open": een(0.6, {"haak": {"rotation": kf([(0, (0, 0, 0)), (0.6, (-120, 0, 0))])}}),
         "klop": een(1.0, schud), "schiet": een(1.0, schud), "pomp": een(1.0, schud)}
    pal = {"koper": KOPER, "messing": MESSING, "gloed": GLOED, "touw": GRIJS}
    return m, a, pal


BAZEN = [("ketelsmoor", m_ketelsmoor, ["idle", "walk", "aanval", "stoot", "deksel", "fluit", "sprong"], "boos"),
         ("opperdemper", m_opperdemper, ["idle", "walk", "aanval", "zwaai", "stamp", "fluit"], "mika"),
         ("grote_demper", m_grote_demper, ["idle", "walk", "aanval", "klap", "stamp", "zwiep", "houd", "duizel"], "mika"),
         ("boorkop", m_boorkop, ["idle", "walk", "aanval", "stoot", "duik", "boven", "vast", "toet"], "o")]
OBJECTEN = [("klep", m_klep), ("dekenhaak", m_dekenhaak)]


def controleer(naam, m, anims, nodig):
    bones = {b["name"] for b in m.bones}
    for an, a in anims.items():
        for b in a["bones"]:
            assert b in bones, f"{naam}: anim {an} moves unknown bone {b}"
    for n in nodig:
        assert n in anims, f"{naam}: missing anim {n}"


def _alpha(img):
    """Glowmask: only the glowing pixels stay (alpha from brightness)."""
    img = img.convert("RGBA")
    px = img.load()
    for x in range(img.width):
        for y in range(img.height):
            r, g, b, a = px[x, y]
            if a == 0 or max(r, g, b) < 40:
                px[x, y] = (0, 0, 0, 0)
    return img


def _effect_icoon():
    im = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.arc((3, 2, 15, 14), 180, 360, fill=(70, 68, 80, 255), width=2)          # the band
    for x0 in (1, 12):
        d.ellipse((x0, 7, x0 + 5, 14), fill=(150, 148, 162, 255), outline=(90, 88, 100, 255))   # the muffs
    d.line((7, 15, 11, 15), fill=(255, 122, 200, 255))                         # "sst"
    return im


def assets(a, w=vw._schrijf_json):
    geo = os.path.join(a, "geckolib", "models", "entity")
    ani = os.path.join(a, "geckolib", "animations", "entity")
    tex = os.path.join(a, "textures", *TSUB.split("/"))
    n = 0
    alles = [(naam, f"vr_z7_baas_{naam}", maak, nodig, mood) for naam, maak, nodig, mood in BAZEN] + \
            [(naam, f"vr_z7kerker_{naam}", maak, ["idle", "open"], "blij") for naam, maak in OBJECTEN]
    for i, (naam, mid, maak, nodig, mood) in enumerate(alles):
        with z4._v2():
            m, anims, pal = maak()
        controleer(naam, m, anims, nodig)
        geo_obj = m.geo()
        bones = {b["name"] for b in m.bones}
        anims = dict(anims)
        anims.update(tvfx.generiek(bones))   # (the "vfx" controller's six moves: BRIEF_Z7 2026-11-28)
        w(os.path.join(geo, mid + ".geo.json"), geo_obj)
        w(os.path.join(ani, mid + ".animation.json"), anim_bestand(anims))
        if mood == "mika":
            basis = z2.schilder(m, pal, 7700 + i)
        else:
            basis = vw.schilder(m, pal, mood, 7700 + i, False)
        vw._png(os.path.join(tex, naam + ".png"), basis)
        vw._png(os.path.join(tex, naam + "_glowmask.png"), _alpha(vw.gloed(m, {"gloed": (255, 122, 200), "badge": (255, 122, 200),
                                                                               "dekenrand": (200, 100, 150)}, 7750 + i)))
        n += 1
    vw._png(os.path.join(a, "textures", "mob_effect", "vr_z7_gedempt.png"), _effect_icoon())
    return n


# ===================================================================================================================== texts
def teksten():
    K, G = "vadsrijk.z7kerker.", "vadsrijk.z7grot."
    t = {
        # names
        "entity.guhs.vr_z7_baas_ketelsmoor": "Ketelsmoor",
        "entity.guhs.vr_z7_baas_opperdemper": "Opperdemper Sus",
        "entity.guhs.vr_z7_baas_grote_demper": "De Grote Demper",
        "entity.guhs.vr_z7_baas_boorkop": "De Ontspoorde Boorkop",
        "entity.guhs.vr_z7kerker_klep": "Stoomklep",
        "entity.guhs.vr_z7kerker_dekenhaak": "Dekenhaak",
        "effect.guhs.vr_z7_gedempt": "Gedempt",
        "effect.guhs.vr_z7_gedempt.uitleg": "Je staat in een grijze dempcirkel: geen geluid, geen baasbalk, en je Vads lekt weg. Loop eruit, dan gaat het vanzelf over.",
        K + "baas.ketelsmoor": "Ketelsmoor",
        K + "baas.ketelsmoor.onder": "De ketel die op de ketels ging zitten",
        K + "baas.opperdemper": "Opperdemper Sus",
        K + "baas.opperdemper.onder": "Voorman van de Dempers. Sst!",
        K + "baas.grote_demper": "De Grote Demper",
        K + "baas.grote_demper.onder": "Kootje van Kanselier Wijsneus",
        K + "baas.boorkop": "De Ontspoorde Boorkop",
        K + "baas.boorkop.onder": "Hij boort alleen nog maar omlaag",
        # tips (first fight)
        K + "tip.ketelsmoor": "Ketels die rood opzwellen: draai snel aan de stoomklep onderaan (rechtsklik). In een groep: verdeel jullie over de ketels!",
        K + "tip.opperdemper": "Grijze cirkels dempen alles: geen geluid, geen baasbalk. Stap eruit. De rode halve cirkel is de tandwielarm: ga aan de andere kant staan.",
        K + "tip.grote_demper": "Bij 75, 50 en 25 % houdt Kootje de deken vast. Trek alle dekenhaken tegelijk los (rechtsklik en blijf even staan) voor de Dempers ze weer vastmaken.",
        K + "tip.boorkop": "Een rode strook = hij stormt. Ramt hij de muur, dan zit hij even vast: sla dan hard! Verdwijnt hij in de vloer, loop weg van de cirkel onder je.",
        # access + hatch
        K + "toegang.open": "Hoofdingenieur Tandje fluistert: \"Het luik in de Asput is open voor jou. Njeg... wees stil daarbeneden.\"",
        K + "luik.dicht": "Het koperen luik zit potdicht. Hoofdingenieur Tandje doet het pas open in hoofdstap 4 van Vadswatt (Het Hart van de Centrale), njeg.",
        K + "luik.neer": "Je klimt door het luik omlaag, het Hart van de Centrale in...",
        K + "luik.op": "Je klimt door het luik terug naar boven, de Asput in.",
        K + "luik.eruit": "Dit is nog niet jouw plek. Je staat weer in de Asput.",
        K + "luik.hint": "Het luik naar het Hart van de Centrale: rechtsklik om af te dalen",
        K + "luik.hint.dicht": "Een koperen luik, potdicht. (Hoofdstap 4: Het Hart van de Centrale)",
        K + "lift.hint": "De Kernlift zoemt... blijf staan om naar boven te gaan",
        K + "lift.boven": "De Kernlift brengt je naar het Centraleplein. Vahoeg!",
        # Drukkamer + Tandwielgang
        K + "druk.goed": "Klep %s goed! Psssst...",
        K + "druk.fout": "Verkeerde klep! Een wolk hete stoom. Kijk weer naar de drukmeters.",
        K + "druk.open": "Alle kleppen op volgorde! De stoomwand blaast weg: de weg omlaag is vrij (5 minuten).",
        K + "druk.al_open": "De stoomwand is al weg. Door, door!",
        K + "tandwiel.raak": "BONK! Een tandwielspaak. Wacht tot hij langs is.",
        # Ketelsmoor
        K + "ketelsmoor.overdruk": "OVERDRUK! %s ketel(s) zwellen op. Draai aan de stoomklep!",
        K + "ketelsmoor.barst": "Een ketel barst! Hete stoom vult de Ketelzaal.",
        K + "ketelsmoor.ontlucht": "Pssssssst! De stoom blaast in Ketelsmoor's gezicht.",
        K + "ketelsmoor.fase": "Het deksel vliegt eraf!",
        K + "ketelsmoor.deksel_open": "Ketelsmoor's deksel klappert open: nu gaat alles sneller!",
        # Opperdemper
        K + "opperdemper.fase": "Fluiten om Dempers!",
        K + "opperdemper.dempers": "Opperdemper Sus fluit %s Demper(s) erbij. Sssst!",
        K + "opperdemper.sst": "SSSSST! Stilte in de Raderkamer, njeg!",
        # De Grote Demper
        K + "demper.deken": "Kootje klemt de deken vast!",
        K + "demper.haken": "%s dekenhaken lichten roze op: trek ze allemaal tegelijk los!",
        K + "demper.houvast": "Afblijven! Deze deken is van Kanselier Wijsneus. Stil is snel!",
        K + "demper.dempers": "%s Demper(s) schieten toe om de haken weer vast te maken!",
        K + "demper.haak.trek": "Je trekt aan de haak... blijf staan!",
        K + "demper.haak.los": "Haak los! Houd hem los tot de rest ook los is.",
        K + "demper.haak.los_gelaten": "Je liet de haak los.",
        K + "demper.haak.al": "Deze haak is al los.",
        K + "demper.haak.dicht": "Een Demper haakt de deken weer vast!",
        K + "demper.immuun": "Kootje verstopt zich achter de deken: trek eerst de haken los!",
        K + "demper.kwart": "Een kwart van de deken eraf!",
        K + "demper.kwart.tekst": "Roze licht stroomt uit de kern! (%s/4 van de deken eraf.) Kootje is even duizelig.",
        K + "demper.au": "Au! Mijn mooie deken... dat mag niet, njeg!",
        K + "demper.sst": "Sssst. Ssssssst!",
        K + "demper.klaar": "De laatste punt van de dempdeken glijdt van de kern. Kootje vlucht in een grijze rookwolk. Het Hart van de Centrale klopt weer: BOEM... boem... BOEM!",
        K + "titel.klaar": "Het Hart klopt weer!",
        K + "titel.klaar.onder": "De dempdeken is van de kern. Vahoeg!",
        # De Kopermijn
        G + "naam": "De Kopermijn",
        G + "onder": "Met de liftkooi naar de diepte",
        G + "toegang.open": "De Kopermijn staat voor je open (lv 66-68). Neem de liftkooi omlaag!",
        G + "te_laag": "De Kopermijn is pas vanaf level %s. Kom later terug, njeg!",
        G + "start": "De liftkooi wacht in het Liftstation. Stap allemaal in: hij zakt pas als iedereen aan boord is.",
        G + "lift.instappen": "In de liftkooi: %s van %s aan boord",
        G + "lift.wacht": "Iemand stapte uit: %s van %s aan boord.",
        G + "lift.dicht": "Iedereen aan boord! De tralies sluiten... daar gaan we, omlaag!",
        G + "lift.omhoog": "Iedereen aan boord! De kooi gaat terug naar boven.",
        G + "ophalen": "De liftjongen ziet je staan: blijf even, hij haalt je op naar de kooi.",
        G + "golf.komt": "Er komen er %s uit de gang! Houd ze tegen!",
        G + "golf.over": "Nog %s over in deze gang",
        G + "golf.klaar": "Golf verslagen! Terug in de kooi: hij gaat pas verder als iedereen aan boord is.",
        G + "golf.klaar.laatste": "De Oude Werkplaats is stil. Iedereen in de kooi: helemaal naar beneden, naar de Boorput!",
        G + "stop.1": "De Bovengang",
        G + "stop.1.onder": "Ertskarretjes en vonken",
        G + "stop.2": "De Kopervenen",
        G + "stop.2.onder": "Groene aders in de rots",
        G + "stop.3": "De Oude Werkplaats",
        G + "stop.3.onder": "Hier gingen de boorautomaten kapot",
        G + "stop.4": "De Boorput",
        G + "stop.4.onder": "Helemaal onderin",
        G + "boorkop.fase": "Kopervonken!",
        G + "boorkop.vonken": "De Boorkop raakt een koperader: %s Kopervonk(en) springen eruit!",
        G + "boorkop.vast": "De Boorkop zit vast in de rots! Nu hard slaan!",
        G + "boorkop.onder": "De Boorkop zit onder de vloer!",
        G + "klaar": "De Ontspoorde Boorkop toetert blij en blaast roze stoom: weer helemaal afgesteld!",
        G + "terug": "Stap in de kooi om terug naar boven te gaan (of verlaat de dungeon via je inventaris).",
        G + "boven": "Terug in het Liftstation. Goed gedaan, mijnwerkers!",
        # 113-kerkerfix: fell down the shaft (the user's own words, test client 3)
        G + "gevallen": "Oh.. Das nie slim he... Wel leuk geprobeerd hihi. Maar we kicken je over 10 seconden de grot uit, begin maar opnieuw :3.",
        G + "venster.lift": "De liftschacht",
        G + "venster.lift.uitleg": "Je zakt met een koperen liftkooi verdieping voor verdieping omlaag. Bij elke stop komt er een golf; de kooi gaat pas verder als iedereen aan boord is. Onderin wacht de Boorkop.",
        G + "venster.stukken": "2 uitrustingsstukken van lv %s + Opwindveertjes",
        G + "venster.geheim": "Er gaan verhalen over een verborgen schacht...",
        # the secret
        G + "geheim.titel": "Het allereerste Guhrad",
        G + "geheim.onder": "Hier begon Vadswatt",
        G + "geheim.1": "Achter de vaten, diep in een oude schacht: een klein houten Guhrad met een koperen as. Het eerste ooit.",
        G + "geheim.2": "Hier draaide de allereerste radguh zijn rondjes, en uit dat ene roze vonkje groeide heel Vadswatt.",
        G + "geheim.3": "Op de as staat gekrast: \"Hard lopen, hard lachen. Zo maak je vads.\" Njeg!",
    }
    return t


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
    print(f"vadsrijk_z7kerker: {n} models, {len(t)} texts")


if __name__ == "__main__":
    _direct()
