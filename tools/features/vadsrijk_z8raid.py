"""
Zone 8 Het Ridderrijk, slice raid (Java: feature/vadsrijk/zone8/raid): De Rijdende Burcht (lv 80 advice, 1-10 players, 4 parts).
The castle itself: tools/vadsrijk/zone8/raid/burcht_rijdend.py; the models: tools/vadsrijk/zone8/raid/modellen.py -> modellen/.

This module puts the models + textures into the assets (geckolib/models/entity/vr_z8raid_<model>, textures/vadsrijk/z8raid/<model>.png),
writes the animations, the items (Pronkblik set, 3 weapons, Medaille Nummer 413, Stempelreplica, the Keizersring van de Lange Vinger), the
worn look and all texts (VERHAAL.md 4 and 4b; Dutch, en_us the same Dutch). No text outside vadsrijk.z8raid.* / npc lines names who lives
in the Dassenburcht (Z8_IDS 9).

Standalone (from the project root): python tools/features/vadsrijk_z8raid.py
"""
import json
import os
import shutil
import sys
import zipfile
from io import BytesIO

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

from vadsrijk import geckodraai

kf, anim, anim_bestand = vw.kf, vw.anim, vw.anim_bestand
samen, adem, een = z2.samen, z2.adem, z2.een
SUB = "vadsrijk/z8raid"
BRON = os.path.join(os.path.dirname(__file__), "..", "vadsrijk", "zone8", "raid", "modellen")
DOEL_ANIMS = ["open", "klop", "schiet", "pomp", "grijp"]   # Z3Doel's trigger animations
VFX = ["vfx_windup", "vfx_treffer", "vfx_geraakt", "vfx_fase", "vfx_woede", "vfx_juich"]
DECOR = ["boom", "struik", "hooi", "kraam", "tent", "hek", "spoor", "guh"]


# =====================================================================================================================
# animations
# =====================================================================================================================
def rot(*p):
    return {"rotation": kf(p)}


def pos(*p):
    return {"position": kf(p)}


def sch(*p):
    return {"scale": kf([(t, (f, f, f) if not isinstance(f, tuple) else f) for t, f in p])}


O = (0, 0, 0)


def heen(a, t, as_="x"):
    i = "xyz".index(as_)
    v = lambda s: tuple(s if j == i else 0 for j in range(3))
    return rot((0, v(a)), (t / 2, v(-a)), (t, v(a)))


def doel(bone="root", extra=None):
    a = {n: een(0.5, {bone: sch((0, 1), (0.25, 1.12), (0.5, 1))}) for n in DOEL_ANIMS}
    a.update(extra or {})
    return a


def a_brie():
    kwispel = rot((0, (0, -14, 0)), (1, (0, 14, 0)), (2, (0, -14, 0)))
    return {
        "idle": anim(2.4, samen(adem("body", 2.4, 1.025), {"hoofd": rot((0, (0, -5, 0)), (1.2, (0, 6, 0)), (2.4, (0, -5, 0))), "body_cape": heen(3, 2.4),
                                                            "staart": rot((0, (0, -14, 0)), (1.2, (0, 14, 0)), (2.4, (0, -14, 0)))})),
        "walk": anim(0.7, {"leg_l": heen(28, 0.7), "leg_r": heen(-28, 0.7), "body": rot((0, (4, 0, 3)), (0.35, (4, 0, -3)), (0.7, (4, 0, 3))), "body_cape": heen(9, 0.7),
                           "staart": kwispel}),
        # he announces: sword up, chest forward
        "roep": een(1.0, {"arm_r": rot((0, O), (0.25, (-70, 0, 10)), (0.75, (-70, 0, 10)), (1.0, O)), "hoofd": rot((0, O), (0.25, (-16, 0, 0)), (0.8, (-10, 0, 0)), (1.0, O)),
                          "body": rot((0, O), (0.25, (-8, 0, 0)), (1.0, O))}),
        # BLUF: the left paw goes to a medal and fiddles
        "friemel": een(0.6, {"arm_l": rot((0, (-46, 34, 52)), (0.12, (-52, 34, 46)), (0.24, (-46, 34, 54)), (0.36, (-52, 34, 46)), (0.48, (-46, 34, 54)), (0.6, (-46, 34, 52))),
                             "hoofd": rot((0, (10, 0, 0)), (0.3, (12, -8, 4)), (0.6, (10, 0, 0)))}),
        # BLUF in phase 2: the tail fiddles
        "staart": een(0.6, {"staart": rot((0, (0, 40, 0)), (0.12, (30, -40, 0)), (0.24, (-20, 46, 0)), (0.36, (30, -46, 0)), (0.48, (-20, 40, 0)), (0.6, (0, 40, 0)))}),
        # REAL: stiff, paws at his sides
        "stil": een(0.6, {"arm_l": rot((0, (0, 0, 24)), (0.6, (0, 0, 24))), "arm_r": rot((0, (52, 0, -8)), (0.6, (52, 0, -8))), "body": rot((0, O), (0.6, O))}),
        "sla": een(0.6, {"arm_r": rot((0, O), (0.18, (-60, 0, 20)), (0.32, (58, 0, -10)), (0.6, O)), "body": rot((0, O), (0.18, (-8, -14, 0)), (0.32, (14, 16, 0)), (0.6, O))}),
        "zwaai": een(2.8, {"root": rot((0, O), (0.5, O), (2.8, (0, 360, 0))), "arm_r": rot((0, O), (0.4, (-20, 0, 0)), (2.6, (-20, 0, 0)), (2.8, O))}),
        "zwel": een(0.8, {"body": sch((0, 1), (0.3, (1.28, 1.16, 1.28)), (0.6, (1.16, 1.08, 1.16)), (0.8, 1))}),
        "leeg": een(1.2, {"body": sch((0, 1), (0.15, 1.14), (0.5, (0.84, 0.86, 0.84)), (0.9, (0.9, 0.9, 0.9)), (1.2, 1)), "hoofd": rot((0, O), (0.5, (24, 0, 0)), (1.2, O))}),
        "pop": een(0.8, {"hoofd": samen({"hoofd": sch((0, 1), (0.1, 1.25), (0.3, 0.92), (0.8, 1))}, {"hoofd": pos((0, O), (0.1, (0, 3, 0)), (0.35, O))})["hoofd"]}),
        "opgeven": een(2.0, {"arm_l": rot((0, O), (0.5, (0, 0, -90)), (2.0, (0, 0, -90))), "arm_r": rot((0, O), (0.5, (64, 0, 80)), (2.0, (64, 0, 80))),
                             "hoofd": rot((0, O), (0.6, (26, 0, 0)), (2.0, (26, 0, 0))), "body": sch((0, 1), (0.8, (0.88, 0.9, 0.88)), (2.0, (0.88, 0.9, 0.88)))}),
    }


def a_streng():
    return {
        "idle": anim(2.2, samen(adem("body", 2.2, 1.02), {"hoofd": rot((0, (0, -10, 0)), (1.1, (0, 10, 0)), (2.2, (0, -10, 0)))})),
        "walk": anim(0.8, {"root": rot((0, (0, 0, 4)), (0.4, (0, 0, -4)), (0.8, (0, 0, 4))), "leg_l": rot((0, (14, 0, 0)), (0.4, (-14, 0, 0)), (0.8, (14, 0, 0))),
                           "leg_r": rot((0, (-14, 0, 0)), (0.4, (14, 0, 0)), (0.8, (-14, 0, 0)))}),
        # AAAAAN...
        "adem": een(2.0, {"body": sch((0, 1), (1.8, (1.1, 1.22, 1.06)), (2.0, 1)), "hoofd": rot((0, O), (1.6, (-26, 0, 0)), (1.9, (-30, 0, 0)), (2.0, O))}),
        # ...GETREDEN!
        "brul": een(0.9, {"hoofd": samen({"hoofd": rot((0, (-30, 0, 0)), (0.1, (16, 0, 0)), (0.6, (10, 0, 4)), (0.9, O))}, {"hoofd": sch((0, 1), (0.1, 1.2), (0.6, 1.12), (0.9, 1))})["hoofd"],
                          "body": sch((0, (1.1, 1.2, 1.06)), (0.15, (1.06, 0.84, 1.1)), (0.9, 1))}),
        "fluit": een(0.7, {"hoofd": rot((0, O), (0.15, (-18, 0, 0)), (0.45, (-18, 14, 0)), (0.7, O))}),
        "scheur": een(1.4, {"hoofd": rot((0, O), (0.3, (12, 24, 0)), (0.6, (12, -24, 0)), (0.9, (12, 20, 0)), (1.4, O)), "body": rot((0, O), (0.3, (0, 8, 0)), (0.6, (0, -8, 0)), (1.4, O))}),
        "zacht": een(1.6, {"hoofd": rot((0, O), (0.5, (14, 0, 8)), (1.2, (14, 0, 8)), (1.6, O)), "body": sch((0, 1), (0.6, (1.02, 0.92, 1.02)), (1.6, 1))}),
    }


def a_stempel():
    return {
        "idle": anim(2.0, {"kop": pos((0, O), (1.0, (0, -2, 0)), (2.0, O)), "rol": rot((0, O), (2.0, (360, 0, 0))), "slinger": rot((0, O), (1.0, (14, 0, 0)), (2.0, O))}),
        "walk": anim(1.0, {"body": rot((0, (0, 0, 2)), (0.5, (0, 0, -2)), (1.0, (0, 0, 2)))}),
        "klang": een(0.6, {"kop": pos((0, O), (0.2, (0, 4, 0)), (0.32, (0, -14, 0)), (0.42, (0, -14, 0)), (0.6, O)), "slinger": rot((0, O), (0.3, (180, 0, 0)), (0.6, (360, 0, 0))),
                           "body": sch((0, 1), (0.32, (1.04, 0.95, 1.04)), (0.6, 1))}),
        "schud": een(0.8, {"body": rot((0, O), (0.15, (0, 0, 5)), (0.3, (0, 0, -5)), (0.45, (0, 0, 5)), (0.6, (0, 0, -3)), (0.8, O)), "rol": rot((0, O), (0.8, (720, 0, 0)))}),
        "hartje": een(2.0, {"kop": pos((0, O), (0.8, (0, -14, 0)), (1.4, (0, -14, 0)), (2.0, O)), "body": rot((0, O), (1.0, (6, 0, 0)), (2.0, O))}),
    }


def a_knecht():
    lk = lambda a, t=0.5: heen(a, t)
    return {
        "idle": anim(2.0, samen(adem("body", 2.0, 1.02), {"helm": rot((0, (0, -8, 0)), (1, (4, 10, 0)), (2, (0, -8, 0)))})),
        "walk": anim(0.5, {"leg_l": lk(34), "leg_r": lk(-34), "body": rot((0, (6, 0, 3)), (0.25, (6, 0, -3)), (0.5, (6, 0, 3))), "helm": heen(5, 0.5, "z")}),
        "prik": een(0.6, {"arm_r": rot((0, O), (0.2, (-30, 0, 0)), (0.32, (-80, 0, 0)), (0.6, O)), "helm": rot((0, O), (0.32, (18, 0, 0)), (0.6, O))}),
    }


def a_wiel():
    r = lambda s: anim(1.6, {"wiel": rot((0, O), (1.6, (0, 0, s * 360)))})
    return doel("wiel", {"idle": anim(2.0, {"wiel": rot((0, O))}), "rol_l": r(-1), "rol_r": r(1)})


def a_loper():
    return doel("root", {
        "idle": anim(0.4, {"leg_l": heen(48, 0.4), "leg_r": heen(-48, 0.4), "arm_l": heen(-40, 0.4), "arm_r": heen(40, 0.4),
                           "root": pos((0, O), (0.1, (0, 1.6, 0)), (0.2, O), (0.3, (0, 1.6, 0)), (0.4, O)), "hoofd": rot((0, (-8, 0, 0)))}),
        "zit": anim(2.4, {"root": pos((0, (0, -5, 0))), "leg_l": rot((0, (-84, 14, 0))), "leg_r": rot((0, (-84, -14, 0))),
                          "arm_r": rot((0, (-40, 0, 0)), (0.6, (-110, 0, 0)), (1.0, (-110, 0, 0)), (1.6, (-40, 0, 0)), (2.4, (-40, 0, 0))),
                          "hoofd": rot((0, (6, 0, 0)), (1.2, (10, 0, 4)), (2.4, (6, 0, 0)))}),
    })


def a_ridder():
    return doel("root", {
        "idle": anim(2.6, samen(adem("body", 2.6, 1.015), {"hoofd": rot((0, (0, -6, 0)), (1.3, (0, 8, 0)), (2.6, (0, -6, 0)))})),
        "wiebel": anim(0.6, {"body": rot((0, (0, 0, 5)), (0.3, (0, 0, -5)), (0.6, (0, 0, 5))), "arm_l": heen(30, 0.6, "z"), "arm_r": heen(-30, 0.6, "z")}),
        "klop": een(0.9, {"hoofd": rot((0, O), (0.15, (18, 0, 0)), (0.3, (-4, 0, 0)), (0.45, (18, 0, 0)), (0.6, (-4, 0, 0)), (0.9, O))}),
    })


def a_paard():
    b = 0.46
    return {"galop": anim(b, {
        "leg_fl": rot((0, (38, 0, 0)), (b * .5, (-42, 0, 0)), (b, (38, 0, 0))), "leg_fr": rot((0, (20, 0, 0)), (b * .35, (40, 0, 0)), (b * .85, (-42, 0, 0)), (b, (20, 0, 0))),
        "leg_bl": rot((0, (-40, 0, 0)), (b * .5, (40, 0, 0)), (b, (-40, 0, 0))), "leg_br": rot((0, (-20, 0, 0)), (b * .35, (-42, 0, 0)), (b * .85, (40, 0, 0)), (b, (-20, 0, 0))),
        "body": samen({"body": rot((0, (4, 0, 0)), (b * .5, (-4, 0, 0)), (b, (4, 0, 0)))}, {"body": pos((0, O), (b * .5, (0, 3, 0)), (b, O))})["body"],
        "nek": rot((0, (-6, 0, 0)), (b * .5, (8, 0, 0)), (b, (-6, 0, 0))), "tail": rot((0, (-24, 0, 0)), (b * .5, (-38, 0, 0)), (b, (-24, 0, 0))),
        "kleed": rot((0, (0, 0, 0)), (b * .5, (0, 0, 0)))}), "idle": anim(2.0, adem("body", 2.0, 1.015))}


def a_decor():
    t = 0.36
    return {"idle": anim(2.0, {"root": rot((0, O))}),
            "vlucht": anim(t, {"body": samen({"body": rot((0, (6, 0, 0)), (t / 2, (-8, 0, 0)), (t, (6, 0, 0)))}, {"body": pos((0, O), (t / 2, (0, 4, 0)), (t, O))})["body"],
                               "leg_fl": heen(50, t), "leg_fr": heen(50, t), "leg_bl": heen(-50, t), "leg_br": heen(-50, t)})}


#: model id -> (animations, needs the boss moves)
ANIMS = {"brie": (a_brie, True), "streng": (a_streng, True), "stempel": (a_stempel, True), "knecht": (a_knecht, True), "wiel": (a_wiel, False),
         "hendel": (lambda: doel("root", {"idle": anim(2.0, {"root": rot((0, O))})}), False),
         "kanon": (lambda: doel("root", {"idle": anim(2.0, {"loop": rot((0, O))}), "schiet": een(0.6, {"loop": samen({"loop": rot((0, O), (0.1, (-14, 0, 0)), (0.6, O))},
                                                                                                             {"loop": pos((0, O), (0.1, (0, 0, 4)), (0.6, O))})["loop"]})}), False),
         "loper": (a_loper, False), "ridder": (a_ridder, False), "sprong": (lambda: doel("root", {"idle": anim(2.4, {"root": pos((0, O), (1.2, (0, 1, 0)), (2.4, O))})}), False),
         "paard": (a_paard, False), "decor": (a_decor, False)}
MODELLEN = ["brie", "brie_masker", "streng", "stempel", "knecht", "loper", "wiel", "wiel_geel", "hendel", "hendel_wandel", "kanon", "ridder", "zwaan", "kabelpaal", "bram",
            "paard"] + ["decor_" + d for d in DECOR]
TEXTUREN = [m for m in MODELLEN if m != "ridder"] + ["ridder_hert", "ridder_zwaan", "ridder_beer", "ridder_mika"]
#: the model the animations of an id are checked against
PROEF = {"brie": ["brie", "brie_masker"], "wiel": ["wiel", "wiel_geel"], "hendel": ["hendel", "hendel_wandel"], "sprong": ["zwaan", "kabelpaal", "bram"], "decor": ["decor_guh"]}


def rust(model):
    with open(os.path.join(BRON, model + ".geo.json"), encoding="utf-8") as f:
        return json.load(f)["minecraft:geometry"][0]["bones"]


def botten(model):
    return {b["name"] for b in rust(model)}


def assets(a, w=vw._schrijf_json):
    from features import vadsrijk_t_vfx as tv
    geo = os.path.join(a, "geckolib", "models", "entity")
    ani = os.path.join(a, "geckolib", "animations", "entity")
    td = os.path.join(a, "textures", *SUB.split("/"))
    os.makedirs(geo, exist_ok=True)
    os.makedirs(td, exist_ok=True)
    for m in MODELLEN:
        mid = "vr_z8raid_" + m
        with open(os.path.join(BRON, m + ".geo.json"), encoding="utf-8") as f:
            g = json.load(f)
        g["minecraft:geometry"][0]["description"]["identifier"] = "geometry." + mid
        if m.startswith("wiel"):
            g["minecraft:geometry"][0]["description"].update(visible_bounds_width=8, visible_bounds_height=8)
        with open(os.path.join(geo, mid + ".geo.json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump(g, f, separators=(",", ":"))
            f.write("\n")
    for t in TEXTUREN:
        shutil.copyfile(os.path.join(BRON, t + ".png"), os.path.join(td, t + ".png"))
    for mid, (maak, baas) in ANIMS.items():
        an = maak()
        for model in PROEF.get(mid, [mid]):
            bb = botten(model)
            if baas:
                an.update(tv.generiek(bb))
            for naam, x in an.items():
                if mid == "decor" and naam == "idle" or mid == "sprong":
                    continue
                for b in x["bones"]:
                    assert b in bb, f"{mid}: anim {naam} moves unknown bone {b} of {model}"
        for v in VFX if baas else []:
            assert v in an, f"{mid}: no {v}"
        an = geckodraai.anims(an, rust(PROEF.get(mid, [mid])[0]))
        with open(os.path.join(ani, "vr_z8raid_" + mid + ".animation.json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump(anim_bestand(an), f, separators=(",", ":"))
            f.write("\n")
    items(a, w)
    return len(MODELLEN)


# =====================================================================================================================
# items
# =====================================================================================================================
BLIK, GOUD, LINT = (196, 204, 216), (240, 196, 80), (214, 60, 70)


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


def _vaandel(d):
    for y in range(1, 8):
        d.lijn(9, y, 14, y, (246, 242, 232) if (y // 2) % 2 else (40, 38, 46))
    d.lijn(9, 0, 14, 0, GOUD)


def medaille_icoon(groot=False):
    im = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(im)
    d.polygon([(3, 0), (7, 0), (9, 6), (6, 8)], fill=LINT + (255,))
    d.polygon([(12, 0), (8, 0), (6, 6), (9, 8)], fill=(70, 120, 210, 255))
    d.ellipse((4, 6, 11, 14), fill=GOUD + (255,), outline=(140, 96, 30, 255))
    d.ellipse((6, 8, 9, 12), fill=(250, 226, 150, 255))
    return im


def ring_icoon():
    im = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(im)
    d.ellipse((2, 5, 13, 15), outline=(120, 80, 30, 255), width=3)
    d.ellipse((2, 5, 13, 15), outline=(250, 206, 90, 255), width=2)
    d.polygon([(4, 6), (11, 6), (9, 1), (6, 1)], fill=(246, 222, 150, 255), outline=(255, 248, 226, 255))   # a slice of brie
    im.putpixel((7, 3), (200, 160, 80, 255))
    return im


def items(a, w):
    for i, (k, (slot, _nl)) in enumerate(SET.items()):
        _item(a, w, "vr_z8raid_" + k, f"{SUB}/{k}", vw.icoon(slot, BLIK, GOUD, None, 8600 + i))
    _item(a, w, "vr_z8raid_kaasmes", f"{SUB}/kaasmes", zwaard((220, 226, 236), GOUD), handheld=True)
    _item(a, w, "vr_z8raid_plopkanon", f"{SUB}/plopkanon", boog((128, 86, 54), (206, 70, 66)), handheld=True)
    _item(a, w, "vr_z8raid_vaandelstaf", f"{SUB}/vaandelstaf", staf(_vaandel), handheld=True)
    _item(a, w, "vr_z8raid_medaille", f"{SUB}/medaille", medaille_icoon())
    _item(a, w, "vr_z8raid_stempelreplica", f"{SUB}/stempelreplica", z3.trofee_icoon(BLIK, 8611))
    _item(a, w, "vr_z8raid_keizersring", f"{SUB}/keizersring", ring_icoon())


def uiterlijken(a, w=vw._schrijf_json):
    """The worn look of the Pronkblik set: the vanilla iron layers, polished, with gold and a red ribbon stripe."""
    uid = "vr_z8raid_pronkblik"
    w(os.path.join(a, "equipment", uid + ".json"), {"layers": {"humanoid": [{"texture": "guhs:" + uid}], "humanoid_leggings": [{"texture": "guhs:" + uid}]}})
    jar = os.path.join("build", "moddev", "artifacts", "minecraft-patched-26.1.2.112.jar")
    if not os.path.exists(jar):
        print("vadsrijk_z8raid: no minecraft jar in build/ (run a gradle build first): worn look textures skipped")
        return
    with zipfile.ZipFile(jar) as z:
        for laag in ("humanoid", "humanoid_leggings"):
            img = Image.open(BytesIO(z.read(f"assets/minecraft/textures/entity/equipment/{laag}/iron.png"))).convert("RGBA")
            px = img.load()
            for y in range(img.height):
                for x in range(img.width):
                    r, g, b, al = px[x, y]
                    if al == 0:
                        continue
                    l = min(1.12, (0.3 * r + 0.59 * g + 0.11 * b) / 255 * 1.25)
                    k = GOUD if (x % 8 == 0 or y % 16 == 1) else LINT if (x + y) % 23 == 0 else (214, 220, 230)
                    px[x, y] = (min(255, int(k[0] * l)), min(255, int(k[1] * l)), min(255, int(k[2] * l)), al)
            doel_ = os.path.join(a, "textures", "entity", "equipment", laag, uid + ".png")
            os.makedirs(os.path.dirname(doel_), exist_ok=True)
            img.save(doel_)


# =====================================================================================================================
# texts
# =====================================================================================================================
BAZEN = {
    "stempel": ("De Grote Stempel", "voor alles een medaille"),
    "streng": ("Sergeant Streng", "de brulboei: laag bij de grond, luid in de oren"),
    "brie": ("Brie van Bluf", "de Lange Vinger: hij zegt alles, en niet alles is waar"),
    "knecht": ("Das-knecht", "een Mika in een veel te groot harnas"),
}
ENTITEITEN = {
    "vr_z8raid_baas_stempel": "De Grote Stempel",
    "vr_z8raid_baas_streng": "Sergeant Streng",
    "vr_z8raid_baas_brie": "Generaal Brie van Bluf",
    "vr_z8raid_knecht": "Das-knecht",
    "vr_z8raid_wiel": "Wiel met gele verf",
    "vr_z8raid_hendel": "Loopband (rechtsklik: Wandelen)",
    "vr_z8raid_loper": "Hardlopende Mika",
    "vr_z8raid_kanon": "Kaaskanon (blijf ernaast: omdraaien)",
    "vr_z8raid_ridder": "Ridder (rechtsklik: knabbel aanbieden)",
    "vr_z8raid_sprong": "Aan boord!",
    "vr_z8raid_paard": "Leenpaard",
    "vr_z8raid_decor": "Landschap",
}
WIE = {"brie": "Brie (door een toeter)", "trompetje": "Heraut Trompetje", "bram": "Hertog Bolle Bram", "zwaan": "Reuzenzwaan", "kabel": "Baanmeester Suizebol",
       "loper": "Hardlopende Mika's", "elf": "Nummer Elf", "knecht": "Das-knechten"}
R = "vadsrijk.z8raid."
TEKSTEN = {
    R + "titel": "De Rijdende Burcht",
    R + "deel.1": "De achtervolging",
    R + "deel.1.onder": "te paard achter acht wielen aan",
    R + "deel.2": "Dek voor dek",
    R + "deel.2.onder": "waar de burcht zijn pootjes heeft",
    R + "deel.3": "Sergeant Streng",
    R + "deel.3.onder": "de brulboei: laag bij de grond, luid in de oren",
    R + "deel.4": "Brie's Grote Bluf",
    R + "deel.4.onder": "de Lange Vinger: hij zegt alles, en niet alles is waar",
    R + "halte.2": "De Machinekamer: zet alle loopbanden op Wandelen.",
    R + "halte.3": "Het valhek gaat omhoog! De trap op naar De Kanonnenzaal: kaas kan ook ontploffen.",
    R + "halte.4": "Het valhek gaat omhoog! De trap op naar De Medaillefabriek: voor alles een medaille.",
    R + "halte.5": "Het valhek gaat omhoog! De trap op naar het exercitiedek: daar ligt Sergeant Streng.",
    R + "halte.6": "Het valhek gaat omhoog! De trap op naar het bovenste dek: daar staat Brie.",
    R + "start.groep": "De burcht start! %s ridders te paard. Blijf naast het wiel met de gele verf: dat zit los.",
    R + "start.solo": "De burcht start! Helemaal alleen (%s)? Dan rijdt hij wat langzamer. Uit beleefdheid. Blijf naast het wiel met de gele verf: dat zit los.",
    R + "start.tel": "Blijf op het hoefijzer staan... (%s op het hoefijzer)",
    R + "start.bouwt": "De burcht wordt nog even van stal gehaald. Een paar tellen geduld.",
    R + "open": "De raid De Rijdende Burcht is voor je open (aanbevolen lv 80, 1-10 spelers). Ga naar De Opstelplaats bij de Dassenburcht.",
    R + "party.niet_open": "Niet iedereen in je party heeft De Rijdende Burcht al open (eerst de Ronde Tafel).",
    R + "rij.erin": "De burcht is onderweg met een andere groep. Jullie staan in de rij: plek %s. Na u, hoor.",
    R + "rij.beurt": "Jullie zijn aan de beurt! Kom binnen een minuut naar De Opstelplaats.",
    R + "wacht.vrij": "De burcht staat klaar: ga met 1-10 spelers 3 tellen op het hoefijzer staan.",
    R + "wacht.plek": "Jullie staan in de rij: plek %s (de groep binnen is in deel %s).",
    R + "wacht.bezet": "Bezet: een groep van %s is in deel %s (%s groep(en) in de rij). Op het hoefijzer kom je in de rij.",
    R + "verlaat.knop": "[Uit de raid stappen]",
    R + "verlaat.niet": "Je bent niet in de raid.",
    R + "verlaten": "Je bent uit de raid gestapt. Je groep is nog binnen? Ga weer 3 tellen op het hoefijzer staan, dan ga je terug.",
    R + "voorbij": "De raid is voorbij: je staat weer bij De Opstelplaats.",
    R + "vrij": "De Rijdende Burcht staat weer vrij.",
    R + "wipe": "Opnieuw!",
    R + "wipe.onder": "Brie schrijft alvast een verslag. Diep ademhalen, en nog een keer!",
    R + "wipe.verslag": "Verslag: 'Vandaag tienduizend ridders verslagen.' (Het waren er %s.)",
    R + "klaar.chat": "De burcht staat stil! Tijd %s, opnieuw begonnen: %s keer. Je kist staat op het dek; de lichtzuil in het midden brengt je naar buiten.",
    R + "vahoegje": "Uit de medaillefabriek stroomt alle vads terug die in de grauwe medailles zat. Vahoegje hapt, boert een roze wolkje en is weer een stukje groter. Njeg!",
    R + "enrage": "Nu wordt het menens!",
    R + "enrage.onder": "De burcht schudt: nog even volhouden",
    R + "onderbroken": "Onderbroken!",
    R + "cast.iedereen": "Voor Iedereen!",
    # part 1
    R + "achtervolging.start": "VOORUIT! Naar het veld! Naar de ROEM! ...Streng, welke kant is vooruit?",
    R + "achtervolging.trompetje": "TETTERETET! In de achtervolging: een zwerm postduiven! Nee wacht. Ridders! IK ZIE HET! Het zijn RIDDERS! O, wat een fijne dag.",
    R + "achtervolging.tussen.0": "TETTERETET! Daar rijdt een heel grote kaas! Nee. Een burcht. Met kaas.",
    R + "achtervolging.tussen.1": "Links: hooi! Rechts: ook hooi! Ik heb het TWEE keer goed!",
    R + "achtervolging.tussen.2": "Ik zie acht wielen! Ik tel het nog eens. Acht! Of zeven. Het rijdt zo hard.",
    R + "achtervolging.tussen.3": "TETTERETET! Publiek! Ik weet niet wie er wint, maar iedereen heeft een mooi paard!",
    R + "achtervolging.wiel.0": "Wie heeft dat wiel daar neergezet? O. Wij.",
    R + "achtervolging.wiel.1": "Dat wiel was toch al voor de sier!",
    R + "achtervolging.laatste": "We rijden nog! We rijden... op karakter!",
    R + "achtervolging.af": "Wiel eraf! (%s/%s)",
    R + "achtervolging.paard": "Je zit op een leenpaard: lopen = rijden, springen = springen.",
    R + "achtervolging.spring": "Aan boord!",
    R + "achtervolging.spring.onder": "Rijd naar de zwaan, de kabel of Bolle Bram",
    R + "achtervolging.sprong.0": "Stap maar op mijn rug. Ik vlieg u vlug / naar boven, heer ridder. Ik kom niet terug.",
    R + "achtervolging.sprong.1": "Haak aan! Enkele reis omhoog! Hou je pluim vast!",
    R + "achtervolging.sprong.2": "Klaar? VLIEG!",
    R + "achtervolging.telaat": "Het toernooiveld! We zijn er! Waar is de beker? ...O. Opgegeten?",
    R + "achtervolging.bram": "*zet de burcht met zijn blote armen weer aan het begin* NOG EEN KEER!",
    # part 2
    R + "machine.start.0": "Is het al pauze?",
    R + "machine.start.1": "Wij rennen al sinds dinsdag.",
    R + "machine.tussen.0": "Links. Rechts. Links. Was dat al rechts?",
    R + "machine.tussen.1": "Ik ren. Ik kom nergens. Zo voelt werk.",
    R + "machine.tussen.2": "Mag die hendel naar beneden? Wij mogen er zelf niet aankomen.",
    R + "machine.wandelt": "Wandelen! (%s/%s tegelijk)",
    R + "machine.al": "Deze band staat al goed.",
    R + "machine.ronde.1": "O. O! Wandelen. Dat bestaat ook.",
    R + "machine.ronde.2": "Ik zit. Ik ZIT. Wie heeft er een knabbel?",
    R + "machine.ronde.3": "Pauze! *ze gaan zitten en eten je knabbels op*",
    R + "machine.elf.0": "Ik zeg niks. Ik struikelde over de knop. Drie keer.",
    R + "machine.elf.1": "Oeps. Weer gestruikeld. Wat een knop.",
    R + "machine.elf.2": "Nummer Twaalf, leun jij daar even? Heel toevallig?",
    R + "kanon.start.0": "Vuur!",
    R + "kanon.start.1": "Welke?",
    R + "kanon.start.2": "De rijpste!",
    R + "kanon.rijpste": "DE RIJPSTE! *iedereen rent weg, ook de schutters*",
    R + "kanon.blijf": "Blijf naast het kanon staan om het om te draaien.",
    R + "kanon.draait": "Het kanon draait: %s%%",
    R + "kanon.om.0": "Hé. Dat kijkt de verkeerde kant op.",
    R + "kanon.om.1": "Is die kant ook vooruit?",
    R + "kanon.om.2": "Ik sta nu achter het kanon. Dat is nieuw.",
    R + "kanon.salvo": "VUUR! ...Wacht. Waar wijzen ze heen?",
    R + "kanon.karton": "Het is karton. Alles is karton. Wie heeft dat geverfd? O ja. Wij.",
    R + "stempel.klang.0": "KLANG! Voor Deelname!",
    R + "stempel.klang.1": "KLANG! Voor Ademen!",
    R + "stempel.klang.2": "KLANG! Voor De Mooiste Schaduw!",
    R + "stempel.klang.3": "KLANG! Voor Ook Komen!",
    R + "stempel.klang.4": "KLANG! Voor Bijna!",
    R + "stempel.klang.5": "KLANG! Voor Twee Voeten!",
    R + "stempel.nogeentje": "Nog Eentje! Je wilt er nog een: je pootjes lopen vanzelf. Laat een vriendje je knuffelen (kom bij elkaar staan).",
    R + "stempel.nogeentje.solo": "Nog Eentje! Je wilt er nog een: je pootjes lopen vanzelf. Buk twee tellen (sluipen), dan valt hij eraf.",
    R + "stempel.knuffel": "Een knuffel! De medaille valt eraf.",
    R + "stempel.bukken": "Je bukt en de medaille glijdt van je af.",
    R + "stempel.fase2": "Extra ploegendienst!",
    R + "stempel.fase2.onder": "Meer stempels tegelijk, en knechten die er ook een willen",
    R + "stempel.zeg.fase2": "KLANG KLANG! Voor Doorzetten! Voor Doorzetten Na Doorzetten!",
    R + "stempel.zeg.allen": "Voor IEDEREEN! Iedereen wint! IEDEREEN!",
    R + "stempel.zeg.enrage": "KLANGKLANGKLANG! Alle medailles! ALLEMAAL!",
    R + "stempel.zeg.einde": "KLANG... voor... Rust. *hij stempelt heel zachtjes een hartje*",
    # part 3
    R + "streng.zeg.aan": "AAAAAN...",
    R + "streng.zeg.getreden": "...GETREDEN!",
    R + "streng.zeg.rij": "OP HET LIJSTJE STAAT: 14.02 UUR, INDRINGERS! HET IS 14.02 UUR! NETJES! IN DE RIJ!",
    R + "streng.zeg.exercitie": "IK SCHREEUW NIET! DIT IS MIJN BINNENSTEM!",
    R + "streng.zeg.nietoplijst": "DIT STAAT NIET OP HET LIJSTJE!",
    R + "streng.zeg.fase2": "DIT STAAT NIET OP HET LIJSTJE! IK HEB HET TWEE KEER NAGEKEKEN!",
    R + "streng.zeg.fase3": "*scheurt het lijstje door* Zonder lijstje... *(hoest)* ...is dit hoe zacht klinkt?",
    R + "streng.zeg.zacht": "aan... getreden. Als jullie willen.",
    R + "streng.zeg.enrage": "PAUZE IS VOOR WIE KLAAR IS! WIJ ZIJN NOOIT KLAAR!",
    R + "streng.zeg.einde1": "Ik heb in twaalf jaar geen pauze gehad. Is dit er een?",
    R + "streng.zeg.einde2": "...Ik lag al. Maar nu lig ik LEKKER.",
    R + "streng.spring": "Hij haalt adem: SPRING over de brul!",
    R + "streng.rij": "Een rij ridders! %s is/zijn nep. Bied een knabbel aan (rechtsklik): wie weigert, is een Mika.",
    R + "streng.njam": "Njam! Een echte.",
    R + "streng.geweigerd": "Geen knabbel? Dan is het een Mika! Knuffel hem de rij uit.",
    R + "streng.telaat": "Te laat: de schijnridders stormen eropaf!",
    R + "streng.nep.0": "Ik ben een echte beer. Kijk. Grom. Zei ik. Grom.",
    R + "streng.nep.1": "Ik lust geen knabbels. Ridders lusten geen... o.",
    R + "streng.nep.2": "Dit is geen staart. Dit is een touwtje. Van mij.",
    R + "streng.au.0": "*(zacht)* Au. Ik zag je aankomen. Ik zei niks. Ik ben van de Hert.",
    R + "streng.au.1": "AU! Ik bén van de Zwaan, zoals je ziet! / Ik had net een hap en jij sloeg. Wat een verdriet!",
    R + "streng.au.2": "AU! Nou ja. Kom hier. OMHELZING!",
    R + "streng.duizelig": "De rij klopt weer!",
    R + "streng.duizelig.onder": "Streng zoekt zijn lijstje: nu raak je hem extra hard",
    R + "streng.fase2": "Dit staat niet op het lijstje!",
    R + "streng.fase2.onder": "Zijn brul komt nu twee keer",
    R + "streng.fase3": "Het lijstje is gescheurd",
    R + "streng.fase3.onder": "Voor het eerst praat hij zacht",
    # part 4
    R + "brie.zeg.start": "Ah. Daar zijn jullie. Ik heb op jullie gewacht. *(friemelt)* Ik was NIET me aan het omkleden.",
    R + "brie.zeg.pop": "*POP!* Mijn helm! Die... hoort zo hoog.",
    R + "brie.zeg.fase2": "Jullie zien het aan mijn pootjes? *(stopt ze in zijn zakken)* En nu?",
    R + "brie.zeg.fase3": "Ik heb... niks meer om aan te friemelen.",
    R + "brie.zeg.enrage": "De Keizer komt kijken! *(staat stil)* ...Dat is geen bluf. Daar ben ik bang voor.",
    R + "brie.zeg.geloofd": "HA! Zie je wel! Iedereen is bang voor mij! Zet dat in het verslag!",
    R + "brie.zeg.doorzien.0": "Pfff... Dat was... een oefening.",
    R + "brie.zeg.doorzien.1": "Hoe wisten jullie dat?! Het klonk zo echt!",
    R + "brie.zeg.doorzien.2": "Blijf nou niet zo rustig staan! Dat is onbeleefd!",
    R + "brie.zeg.doorzien.3": "Mijn mooiste medaille! Die had ik gisteren nog gemaakt!",
    R + "brie.zeg.einde1": "Ik geef me over. *(staat stil)* Echt.",
    R + "brie.zeg.einde2": "Ik heb nog nooit een veldslag gewonnen. Ik heb er ook nog nooit een gehad. Ik schrijf gewoon heel mooie verslagen.",
    R + "brie.kondig.kanonnen": "En nu mijn DUIZEND KANONNEN!",
    R + "brie.kondig.draak": "Mijn DRAAK! Kom maar, draak!",
    R + "brie.kondig.vloer": "De vloer verdwijnt!",
    R + "brie.kondig.onzichtbaar": "Ik word onzichtbaar!",
    R + "brie.kondig.wapen": "Mijn GEHEIME wapen!",
    R + "brie.kondig.overgave": "Ik geef me over.",
    R + "brie.klein.kanonnen": "*plop* Eén kurk.",
    R + "brie.klein.draak": "Een knecht met een zaklampje en een laken. \"Boe?\"",
    R + "brie.klein.vloer": "Er wordt een matje weggetrokken.",
    R + "brie.klein.onzichtbaar": "Hij doet zijn eigen ogen dicht.",
    R + "brie.klein.wapen": "Zijn tandenborstel.",
    R + "brie.zet.kanonnen": "Duizend kanonnen!",
    R + "brie.zet.draak": "De draak!",
    R + "brie.zet.vloer": "De vloer verdwijnt!",
    R + "brie.zet.onzichtbaar": "Onzichtbaar!",
    R + "brie.zet.wapen": "Het geheime wapen!",
    R + "brie.zet.overgave": "\"Ik geef me over.\"",
    R + "brie.doorzien": "Bluf doorzien!",
    R + "brie.doorzien.onder": "Er valt een medaille af en hij loopt leeg: nu!",
    R + "brie.geloofd": "Jullie geloofden hem: een medaille erbij. Friemelt hij? Dan blijven staan!",
    R + "brie.springt": "Zijn borst is zo vol dat er vanzelf een medaille afspringt.",
    R + "brie.trots": "Zijn borst is te vol trots. Doorzie eerst zijn bluf: friemelt hij, blijf dan staan.",
    R + "brie.fase2": "Pootjes in de zakken",
    R + "brie.fase2.onder": "Nu friemelt zijn staart",
    R + "brie.fase3": "Niks meer om aan te friemelen",
    R + "brie.fase3.onder": "Hij zegt alleen nog ware dingen",
    R + "brie.eerlijk.0": "Ik kom van LINKS! Ik zeg het gewoon! Van LINKS! Zie je wel!",
    R + "brie.eerlijk.1": "Van RECHTS! Ik lieg niet! IK BEN HEEL EERLIJK EN HET IS VRESELIJK!",
    R + "brie.eerlijk.2": "Van VOREN! Gewoon van VOREN! Wie doet zoiets!",
    R + "brie.eerlijk.3": "Van ACHTEREN! Bij de troon! Ik verklap het! Ik kan niet meer stoppen!",
    R + "brie.kant.0": "Van links (noord)!",
    R + "brie.kant.1": "Van rechts (zuid)!",
    R + "brie.kant.2": "Van voren (west)!",
    R + "brie.kant.3": "Van achteren (oost, bij de troon)!",
    R + "knecht.zeg.0": "Is het al pauze?",
    R + "knecht.zeg.1": "Ik prikte er met opzet naast. Bijna altijd.",
    R + "knecht.zeg.2": "Mag mijn helm af? Dank u.",
    # hud
    R + "hud.deel": "Deel %s: %s",
    R + "hud.halte.1": "Achtervolging",
    R + "hud.halte.2": "Machinekamer",
    R + "hud.halte.3": "Kanonnenzaal",
    R + "hud.halte.4": "Medaillefabriek",
    R + "hud.halte.5": "Streng",
    R + "hud.halte.6": "Grote Bluf",
    R + "hud.klaar": "De burcht staat stil!",
    R + "hud.klok": "Gevecht %s",
    R + "hud.rust": "rust",
    R + "hud.wipes": "Opnieuw %s  Tijd %s  (%s sp.)",
    R + "hud.weg": "weg",
    R + "hud.flauw": "flauw",
    R + "hud.buiten": "buiten",
    R + "hud.voorbeeld": "Raidframes (De Rijdende Burcht)",
    R + "hud.wielen": "Wielen eraf %s%%",
    R + "hud.veld": "Weg naar het veld %s%%",
    R + "hud.springen": "Spring aan boord!",
    R + "hud.rondes": "Machinekamer %s%%",
    R + "hud.wandelen": "Wandelen %s%%",
    R + "hud.kanonnen": "Omgedraaid %s%%",
    R + "hud.nogeentje": "Nog Eentje %s%%",
    R + "hud.rij": "De rij %s%%",
    R + "hud.medailles": "Trots %s%%",
    # loot + titles
    R + "loot.keizersring": "Je krijgt de Keizersring van de Lange Vinger! (%s van de 4 Keizersringen)",
    R + "loot.medaille": "%s vond Medaille Nummer 413!",
    "item.guhs.vr_z8raid_keizersring.uitleg.1": "\"Hier. Hij knelde toch. De Keizer zei dat ik erin zou groeien.\"",
    "item.guhs.vr_z8raid_keizersring.uitleg.2": "Eén van de vier Keizersringen. Met alle vier gaat de Keizerzone open.",
    "gui.guhs.titels.naam.z8raid_blufdoorziener": "Blufdoorziener",
    "gui.guhs.titels.hint.z8raid_blufdoorziener": "Haal de raid van Het Ridderrijk uit.",
    "gui.guhs.titels.naam.z8raid_ongedeukt": "Ongedeukt",
    "gui.guhs.titels.hint.z8raid_ongedeukt": "Haal de raid van Het Ridderrijk uit zonder één keer flauw te vallen.",
    # heralds, name text, tracker
    R + "heraut.1": "Welkom bij De Rijdende Burcht. Een raid. Eén tot tien spelers. Vier delen. Dat is alles. Ik vind dat al best spannend.",
    R + "heraut.2": "Eerst rijd je achter de burcht aan. Dan ga je dek voor dek omhoog. Dan Sergeant Streng. Dan de generaal. Let op zijn pootjes. Friemelt hij, dan bluft hij.",
    R + "heraut.3": "Ga naar De Opstelplaats en blijf 3 tellen op de hoefijzercirkel staan. Alleen mag ook. Dan rijdt de burcht wat langzamer. Uit beleefdheid. (Aanbevolen: lv 80.)",
    R + "bord.titel": "De Opstelplaats",
    R + "bord.1": "Op het hoefijzer gaan staan. Niet ernaast.",
    R + "volg.titel": "De Rijdende Burcht (raid)",
    R + "volg.wat": "Ga met 1-10 spelers 3 tellen op het hoefijzer van De Opstelplaats staan",
    R + "volg.waar": "Voor de Dassenburcht, in het zuidoosten van Het Ridderrijk",
    R + "volg.extra": "Aanbevolen lv 80, alleen mag ook. Partyleider: Party-tab, \"Raid: party in de rij\".",
    "vadsrijk.npc.naam.z8raid_toeter": "Raidheraut Toeter",
    "vadsrijk.npc.plek.npc.z8raid_toeter": "bij De Opstelplaats, voor de Dassenburcht",
    "vadsrijk.npc.praat.z8raid_toeter.1": "Ik ben de neef van Trompetje. Ik zeg alles goed. Daar schaamt de familie zich voor.",
    "vadsrijk.npc.praat.z8raid_toeter.2": "Het is nu vandaag. Dat klopt. Ik heb het nagekeken.",
    "vadsrijk.npc.praat.z8raid_toeter.3": "Dit is een hoefijzer. Dat zeg ik altijd. Het is ook altijd zo.",
    "vadsrijk.npc.naam.z8raid_stijgbeugel": "Wachtmeester Stijgbeugel",
    "vadsrijk.npc.plek.npc.z8raid_stijgbeugel": "bij De Opstelplaats, voor de Dassenburcht",
    "vadsrijk.npc.praat.z8raid_stijgbeugel.1": "Op het hoefijzer gaan staan. Niet ernaast. Dat brengt ongeluk, en het telt niet.",
    "vadsrijk.npc.praat.z8raid_stijgbeugel.2": "Bezet? Dan sta je in de rij. Na u, hoor.",
    "vadsrijk.npc.praat.z8raid_stijgbeugel.3": "Ik heb hier al in geen jaren een paard gezien dat te laat was. Ruiters wel.",
    "vadsrijk.npc.optie.rol.z8raid_heraut": "Hoe werkt De Opstelplaats?",
}
TIPS = {
    "stempel": "Raid-tip: gaat een stempelplaat rood aan? Eraf. Toch een medaille (Nog Eentje)? Laat je knuffelen door een vriendje, of buk twee tellen.",
    "streng": "Raid-tip: haalt hij adem, SPRING over de brul. Staat er een rij ridders? Geef iedereen een knabbel (rechtsklik) voor je mept.",
    "brie": "Raid-tip: kijk naar zijn pootjes, niet naar zijn woorden. Friemelt hij, dan is het bluf: blijf staan. Staan zijn pootjes stil, dan is het echt.",
    "knecht": "Een Das-knecht: hij prikt er meestal naast.",
}
RAID_TIP = "Raid: iedereen doet schade, rollen zijn vrij. Flauwgevallen? Je wordt wakker bij het begin van dit deel. Valt de hele groep, dan begint het dek opnieuw."
FASES = {"stempel": {2: "Extra ploegendienst"}, "streng": {2: "Dit staat niet op het lijstje", 3: "Het lijstje is gescheurd"},
         "brie": {2: "Pootjes in de zakken", 3: "Niks meer om aan te friemelen"}}
SET = {"pronkblik_helm": ("hoofd", "Pronkblikken helm"),
       "pronkblik_borstplaat": ("borst", "Pronkblikken borstplaat"),
       "pronkblik_beenplaten": ("benen", "Pronkblikken beenplaten"),
       "pronkblik_laarzen": ("voeten", "Pronkblikken laarzen")}
SET_EFFECT = "Pronkblik-set: 2 stuks = +21 Verdediging en +210 Vads; 4 stuks = Schade tegen bazen +10%"
SET_FL = {"pronkblik_helm": "Er zit een knabbel in de helm. Hij rammelt.", "pronkblik_borstplaat": "Blik, maar met trots gedragen.",
          "pronkblik_beenplaten": "Blik, maar met trots gedragen. Vooral in de knieën.", "pronkblik_laarzen": "Piep. Piep. Piep. Achteruit gaat ook."}
WAPENS = {"kaasmes": ("Kaasmes van de generaal", "Zwaard (Ridder) uit De Rijdende Burcht", "Nooit gebruikt in een veldslag. Wel bij de borrel."),
          "plopkanon": ("Plopkanon", "Boog (Jager) uit De Rijdende Burcht", "Schiet één kurk tegelijk. Meer is ook niet nodig."),
          "vaandelstaf": ("Vaandelstaf", "Staf (Magier) uit De Rijdende Burcht", "Kaarsrecht. Ook zonder wind. Eng.")}


def teksten():
    t = dict(TEKSTEN)
    for k, nl in ENTITEITEN.items():
        t[f"entity.guhs.{k}"] = nl
    for k, nl in WIE.items():
        t[R + "wie." + k] = nl
    for b, (nl, onder) in BAZEN.items():
        t[R + b] = nl
        t[R + b + ".onder"] = onder
    for b, tip in TIPS.items():
        t[R + "tip." + b] = tip
        t[f"vadsrijk.z3bazen.tip.{b}"] = RAID_TIP
    for b, f in FASES.items():
        for n, regel in f.items():
            t[f"vadsrijk.kern.beleving.fase.vr_z8raid_baas_{b}.{n}"] = f"Fase {n}: {regel}"
    for k, (_slot, nl) in SET.items():
        t[f"item.guhs.vr_z8raid_{k}"] = nl
        t[f"vadsrijk.loot.z8raid_{k}"] = nl
        t[f"vadsrijk.loot.z8raid_{k}.flavour.0"] = f"\"{SET_FL[k]}\""
        t[f"vadsrijk.bazen.effect.z8raid_{k}"] = SET_EFFECT
    for k, (nl, effect, fl) in WAPENS.items():
        t[f"item.guhs.vr_z8raid_{k}"] = nl
        t[f"vadsrijk.loot.z8raid_{k}"] = nl
        t[f"vadsrijk.loot.z8raid_{k}.flavour.0"] = f"\"{fl}\""
        t[f"vadsrijk.bazen.effect.z8raid_{k}"] = effect
    t["item.guhs.vr_z8raid_medaille"] = "Medaille Nummer 413"
    t["vadsrijk.loot.z8raid_medaille"] = "Medaille Nummer 413"
    t["vadsrijk.loot.z8raid_medaille.flavour.0"] = "\"Voor wie deze vindt. Zelfgemaakt. Sorry.\""
    t["vadsrijk.bazen.effect.z8raid_medaille"] = "Guhddelijke ketting uit De Rijdende Burcht"
    t["item.guhs.vr_z8raid_stempelreplica"] = "Stempelreplica (gildetrofee)"
    t["item.guhs.vr_z8raid_keizersring"] = "Keizersring van de Lange Vinger"
    return t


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
    print(f"vadsrijk_z8raid: {n} models, {len(t)} texts")


if __name__ == "__main__":
    _direct()
