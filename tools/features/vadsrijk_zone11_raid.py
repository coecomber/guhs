"""
Zone 11 Het Keizerrijk, slice raid (Java: feature/vadsrijk/zone11/raid): the raid Het Hof van Nooitgenoeg (lv 99 advice, 1-10 players, 4 parts:
De Wachtrij, De Loketzaal, De Kale Kerker, De Troondeur; the Geefmandje: cookies, socks, flowers). The court itself:
tools/vadsrijk/zone11/raid/hof_bouw.py; the models: tools/vadsrijk/zone11/raid/modellen.py (from the approved concept sheet blad2_bazen).

This module puts the models + textures into the assets (geckolib/models/entity/vr_zone11_raid_<model>, textures/vadsrijk/zone11raid/<model>.png),
writes the animations (one file per model: a boss and its cheered-up form have different bones), the items (the three gifts, the Welgenoeg
set), the worn look and all texts (VERHAAL11 4.5 + 5.3, SPELEN11 5). Texts: Dutch, en_us the same Dutch (h.lang(key, v, v)); own lang prefix
vadsrijk.zone11raid.* (guhs_vw_tools/Z11_CONTRACT.md), never a long dash. PL/raid.json is written here too (no places of its own: the room in
De Poortkamer is slice land4's).

Standalone (from the project root): python tools/features/vadsrijk_zone11_raid.py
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
except ImportError:
    sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
    from features import vadsrijk_wezens as vw
    from features import vadsrijk_z2_wezens as z2

from vadsrijk import geckodraai

kf, anim, anim_bestand = vw.kf, vw.anim, vw.anim_bestand
samen, adem, een = z2.samen, z2.adem, z2.een
SUB = "vadsrijk/zone11raid"
BRON = os.path.join(os.path.dirname(__file__), "..", "vadsrijk", "zone11", "raid", "modellen")
VFX = ["vfx_windup", "vfx_treffer", "vfx_geraakt", "vfx_fase", "vfx_woede", "vfx_juich"]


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


def loop_basis(lengte=1.2, stap=22):
    return {"leg_l": heen(stap, lengte), "leg_r": heen(-stap, lengte), "body": rot((0, (0, 0, 3)), (lengte / 2, (0, 0, -3)), (lengte, (0, 0, 3)))}


def a_camembert():
    return {
        "idle": anim(3.0, samen(adem("body", 3.0, 1.015), {"hoofd": rot((0, (4, -6, 0)), (1.5, (4, 6, 0)), (3.0, (4, -6, 0))),
                                                           "korst": rot((0, (6, 0, 0)), (1.5, (8, 0, 0)), (3.0, (6, 0, 0)))})),
        "walk": anim(1.6, samen(loop_basis(1.6, 14), {"korst": rot((0, (6, 0, 2)), (0.8, (6, 0, -2)), (1.6, (6, 0, 2)))})),
        "zit": anim(3.0, adem("body", 3.0, 1.02)),
        # a stamp: the right arm up, then down hard
        "stempel": een(0.9, {"arm_r": rot((0, O), (0.4, (-110, 0, -10)), (0.55, (20, 0, 0)), (0.9, O)), "body": rot((0, O), (0.4, (-6, 0, 0)), (0.55, (10, 0, 0)), (0.9, O))}),
        # "Afgewezen!": both arms out, the head shaking
        "afgewezen": een(1.2, {"hoofd": rot((0, O), (0.2, (0, 20, 0)), (0.4, (0, -20, 0)), (0.6, (0, 20, 0)), (0.8, (0, -20, 0)), (1.2, O)),
                               "arm_l": rot((0, O), (0.3, (-40, 0, -50)), (1.0, (-40, 0, -50)), (1.2, O))}),
        # the crust bursts: he shrinks, then wobbles
        "barst": een(1.0, {"korst": sch((0, 1), (0.15, 1.15), (0.4, 0.9), (1.0, 1)), "root": sch((0, 1), (0.15, (1.1, 0.9, 1.1)), (0.5, 1)),
                           "hoofd": rot((0, O), (0.2, (-14, 0, 0)), (1.0, O))}),
        # melting a bit
        "smelt": een(1.6, {"root": sch((0, 1), (0.6, (1.1, 0.85, 1.1)), (1.6, (1.05, 0.95, 1.05))), "hoofd": rot((0, O), (0.6, (12, 0, 8)), (1.6, (6, 0, 4)))}),
    }


def a_camembert_gesmolten():
    return {
        "idle": anim(3.0, samen(adem("body", 3.0, 1.03), {"hoofd": rot((0, (0, -4, 0)), (1.5, (0, 4, 0)), (3.0, (0, -4, 0)))})),
        "walk": anim(3.0, adem("body", 3.0, 1.03)),
        "zit": anim(3.0, samen(adem("body", 3.0, 1.03), {"hoofd": rot((0, (0, -4, 2)), (1.5, (0, 4, -2)), (3.0, (0, -4, 2)))})),
    }


def a_mascarpone():
    return {
        "idle": anim(2.4, samen(adem("body", 2.4, 1.03), {"hoofd": rot((0, (0, -8, 0)), (1.2, (0, 8, 0)), (2.4, (0, -8, 0))),
                                                          "arm_l": rot((0, O), (1.2, (-6, 0, 0)), (2.4, O))})),
        "walk": anim(1.2, loop_basis(1.2, 18)),
        "zit": anim(3.0, adem("body", 3.0, 1.02)),
        # keys like throwing stars
        "werp": een(0.8, {"arm_r": rot((0, O), (0.3, (-60, 0, 40)), (0.45, (-20, 0, -40)), (0.8, O)), "body": rot((0, O), (0.3, (0, 20, 0)), (0.45, (0, -15, 0)), (0.8, O))}),
        # the keys slip: both arms flap
        "glip": een(1.2, {"arm_l": rot((0, O), (0.2, (-30, 0, -30)), (0.4, (10, 0, 0)), (0.6, (-30, 0, -30)), (1.2, O)),
                          "arm_r": rot((0, O), (0.2, (-30, 0, 30)), (0.4, (10, 0, 0)), (0.6, (-30, 0, 30)), (1.2, O)),
                          "hoofd": rot((0, O), (0.3, (-16, 0, 0)), (1.2, O))}),
        # the floor turns: he spins round once
        "draai": een(1.5, {"root": rot((0, O), (1.5, (0, 360, 0)))}),
    }


def a_mascarpone_zit():
    return {
        "idle": anim(3.0, samen(adem("body", 3.0, 1.02), {"hoofd": rot((0, (6, -4, 0)), (1.5, (6, 4, 0)), (3.0, (6, -4, 0)))})),
        "walk": anim(3.0, adem("body", 3.0, 1.02)),
        "zit": anim(3.0, samen(adem("body", 3.0, 1.02), {"hoofd": rot((0, (6, -4, 0)), (1.5, (6, 4, 0)), (3.0, (6, -4, 0)))})),
    }


def a_pecorino():
    return {
        "idle": anim(3.2, samen(adem("body", 3.2, 1.012), {"hoofd": rot((0, (0, -6, 0)), (1.6, (0, 6, 0)), (3.2, (0, -6, 0))),
                                                           "arm_l": rot((0, O), (1.6, (-4, 0, -4)), (3.2, O)), "arm_r": rot((0, O), (1.6, (-4, 0, 4)), (3.2, O))})),
        "walk": anim(1.8, samen(loop_basis(1.8, 16), {"arm_l": heen(-10, 1.8), "arm_r": heen(10, 1.8)})),
        "zit": anim(3.0, adem("body", 3.0, 1.02)),
        # Lange arm: one hook swept across the whole hall
        "lange_arm": een(1.6, {"arm_r": rot((0, O), (0.6, (-90, -60, 0)), (0.9, (-90, 60, 0)), (1.6, O)), "body": rot((0, O), (0.6, (0, -20, 0)), (0.9, (0, 20, 0)), (1.6, O))}),
        # Grijp: he looks, the hook comes up
        "grijp": een(2.0, {"arm_l": rot((0, O), (1.6, (-120, 0, -10)), (1.8, (-40, 0, 0)), (2.0, O)), "hoofd": rot((0, O), (0.4, (14, 0, 0)), (2.0, O))}),
        # Naar de deur: he turns and stretches to the door
        "deur": een(3.0, {"body": rot((0, O), (0.6, (10, 0, 0)), (2.6, (10, 0, 0)), (3.0, O)), "arm_r": rot((0, O), (0.6, (-100, 0, 0)), (2.6, (-100, 0, 0)), (3.0, O)),
                          "arm_l": rot((0, O), (0.6, (-100, 0, 0)), (2.6, (-100, 0, 0)), (3.0, O))}),
        # "De Keizer heeft lange armen": both arms wide
        "armen": een(3.0, {"arm_l": rot((0, O), (0.8, (-90, 0, -80)), (2.6, (-90, 0, -80)), (3.0, O)), "arm_r": rot((0, O), (0.8, (-90, 0, 80)), (2.6, (-90, 0, 80)), (3.0, O)),
                           "hoofd": rot((0, O), (0.8, (-20, 0, 0)), (3.0, O))}),
        # a gift in his hook: the grab fails, he looks at it
        "mis": een(2.0, {"arm_l": rot((0, O), (0.3, (-60, 0, 0)), (2.0, (-50, 0, 0))), "hoofd": rot((0, O), (0.4, (24, -10, 0)), (2.0, (20, -10, 0)))}),
    }


def a_pecorino_zit():
    return {
        "idle": anim(3.0, samen(adem("body", 3.0, 1.02), {"hoofd": rot((0, (8, -4, 0)), (1.5, (8, 4, 0)), (3.0, (8, -4, 0)))})),
        "walk": anim(3.0, adem("body", 3.0, 1.02)),
        "zit": anim(3.0, samen(adem("body", 3.0, 1.02), {"hoofd": rot((0, (8, -4, 0)), (1.5, (8, 4, 0)), (3.0, (8, -4, 0)))})),
    }


def a_grijper():
    return {
        "idle": anim(2.4, samen(adem("body", 2.4, 1.02), {"hoofd": rot((0, (0, -10, 0)), (1.2, (0, 10, 0)), (2.4, (0, -10, 0))),
                                                          "arm_l": rot((0, O), (1.2, (-6, 0, 0)), (2.4, O))})),
        "walk": anim(1.0, samen(loop_basis(1.0, 24), {"arm_l": heen(-12, 1.0), "arm_r": heen(12, 1.0)})),
        "zit": anim(2.0, {"root": pos((0, (0, -4, 0)))}),
        # the hook comes down
        "grijp": een(1.0, {"arm_l": rot((0, O), (0.3, (-130, 0, 0)), (0.6, (20, 0, 0)), (1.0, O)), "body": rot((0, O), (0.3, (-8, 0, 0)), (0.6, (14, 0, 0)), (1.0, O))}),
        # "...He?": a gift in his hook, he stares at it
        "verbaasd": een(6.0, {"arm_l": rot((0, O), (0.3, (-70, 0, 0)), (5.6, (-70, 0, 0)), (6.0, O)), "hoofd": rot((0, O), (0.4, (26, 0, -12)), (5.6, (26, 0, 12)), (6.0, O))}),
        "prik": een(0.6, {"arm_r": rot((0, O), (0.2, (-30, 0, 0)), (0.32, (-80, 0, 0)), (0.6, O))}),
    }


#: animation file id (= model) -> animations
ANIMS = {"camembert": a_camembert, "camembert_gesmolten": a_camembert_gesmolten, "mascarpone": a_mascarpone, "mascarpone_zit": a_mascarpone_zit,
         "pecorino": a_pecorino, "pecorino_zit": a_pecorino_zit, "grijper": a_grijper}
MODELLEN = list(ANIMS)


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
    os.makedirs(ani, exist_ok=True)
    os.makedirs(td, exist_ok=True)
    for m in MODELLEN:
        mid = "vr_zone11_raid_" + m
        with open(os.path.join(BRON, m + ".geo.json"), encoding="utf-8") as f:
            g = json.load(f)
        g["minecraft:geometry"][0]["description"]["identifier"] = "geometry." + mid
        if m.startswith("pecorino"):
            g["minecraft:geometry"][0]["description"].update(visible_bounds_width=8, visible_bounds_height=8)
        with open(os.path.join(geo, mid + ".geo.json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump(g, f, separators=(",", ":"))
            f.write("\n")
        shutil.copyfile(os.path.join(BRON, m + ".png"), os.path.join(td, m + ".png"))
        an = ANIMS[m]()
        bb = botten(m)
        an.update(tv.generiek(bb))
        for naam, x in an.items():
            for b in x["bones"]:
                assert b in bb, f"{mid}: anim {naam} moves unknown bone {b}"
        for v in VFX:
            assert v in an, f"{mid}: no {v}"
        an = geckodraai.anims(an, rust(m))
        with open(os.path.join(ani, mid + ".animation.json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump(anim_bestand(an), f, separators=(",", ":"))
            f.write("\n")
    items(a, w)
    return len(MODELLEN)


# =====================================================================================================================
# items
# =====================================================================================================================
FLUWEEL, WOL, ROZE = (150, 104, 160), (226, 214, 196), (255, 150, 196)


def _item(a, w, item, tex, img):
    pad = os.path.join(a, "textures", "item", *tex.split("/")) + ".png"
    if not hasattr(img, "save"):
        os.makedirs(os.path.dirname(pad), exist_ok=True)
        img.png(pad)
    else:
        vw._png(pad, img)
    w(os.path.join(a, "items", item + ".json"), {"model": {"type": "minecraft:model", "model": "guhs:item/" + item}})
    w(os.path.join(a, "models", "item", item + ".json"), {"parent": "minecraft:item/generated", "textures": {"layer0": "guhs:item/" + tex}})


def koekje_icoon():
    """A round cookie with chocolate drops."""
    im = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(im)
    d.ellipse((2, 2, 13, 13), fill=(214, 160, 92, 255), outline=(150, 98, 46, 255))
    for (x, y) in ((5, 5), (9, 6), (6, 9), (10, 10), (8, 4)):
        im.putpixel((x, y), (92, 54, 30, 255))
    return im


def sok_icoon():
    """A knitted sock of Knus: grey with a red thread."""
    im = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(im)
    d.rectangle((6, 1, 10, 10), fill=(168, 168, 176, 255), outline=(110, 110, 120, 255))
    d.rounded_rectangle((3, 8, 10, 14), 2, fill=(168, 168, 176, 255), outline=(110, 110, 120, 255))
    d.line((6, 3, 10, 3), fill=(210, 60, 60, 255))
    d.line((6, 4, 10, 4), fill=(210, 60, 60, 255))
    return im


def bloem_icoon():
    """A pink flower on a green stem."""
    im = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(im)
    d.line((8, 8, 8, 15), fill=(80, 150, 70, 255))
    d.line((8, 12, 11, 10), fill=(80, 150, 70, 255))
    for (x, y) in ((8, 3), (5, 6), (11, 6), (6, 9), (10, 9)):
        d.ellipse((x - 2, y - 2, x + 2, y + 2), fill=(255, 150, 196, 255))
    d.ellipse((7, 5, 9, 7), fill=(255, 220, 110, 255))
    return im


def items(a, w):
    for i, (k, (slot, _nl)) in enumerate(SET.items()):
        _item(a, w, "vr_zone11_raid_" + k, f"{SUB}/{k}", vw.icoon(slot, FLUWEEL, ROZE, None, 11900 + i))
    _item(a, w, "vr_zone11_raid_koekje", f"{SUB}/koekje", koekje_icoon())
    _item(a, w, "vr_zone11_raid_sok", f"{SUB}/sok", sok_icoon())
    _item(a, w, "vr_zone11_raid_bloem", f"{SUB}/bloem", bloem_icoon())


def uiterlijken(a, w=vw._schrijf_json):
    """The worn look of the Welgenoeg set: the vanilla leather layers turned into soft velvet with knitted wool rims and a little pink bowl."""
    uid = "vr_zone11_raid_welgenoeg"
    w(os.path.join(a, "equipment", uid + ".json"), {"layers": {"humanoid": [{"texture": "guhs:" + uid}], "humanoid_leggings": [{"texture": "guhs:" + uid}]}})
    jar = os.path.join("build", "moddev", "artifacts", "minecraft-patched-26.1.2.112.jar")
    if not os.path.exists(jar):
        print("vadsrijk_zone11_raid: no minecraft jar in build/ (run a gradle build first): worn look textures skipped")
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
                    l = min(1.1, (0.3 * r + 0.59 * g + 0.11 * b) / 255 * 1.2)
                    k = WOL if (y % 16 in (0, 1) or x % 8 == 0) else ROZE if (x * 5 + y * 3) % 37 == 0 else FLUWEEL
                    px[x, y] = (min(255, int(k[0] * l)), min(255, int(k[1] * l)), min(255, int(k[2] * l)), al)
            doel_ = os.path.join(a, "textures", "entity", "equipment", laag, uid + ".png")
            os.makedirs(os.path.dirname(doel_), exist_ok=True)
            img.save(doel_)


# =====================================================================================================================
# texts
# =====================================================================================================================
R = "vadsrijk.zone11raid."
BAZEN = {
    "camembert": ("Kamerheer Camembert", "heeft u een afspraak?"),
    "mascarpone": ("Sleutelmeester Mascarpone", "ik kan niets vasthouden"),
    "pecorino": ("Opper-Grijper Pecorino", "de langste arm"),
}
GRIJPERS = ["Grijper aan de rails", "Grijper met lantaarn", "Cipier", "Grijper"]
ENTITEITEN = {
    "vr_zone11_raid_baas_camembert": "Kamerheer Camembert",
    "vr_zone11_raid_baas_mascarpone": "Sleutelmeester Mascarpone",
    "vr_zone11_raid_baas_pecorino": "Opper-Grijper Pecorino",
    "vr_zone11_raid_grijper": "Grijper",
    "vr_zone11_raid_ding": "Ding van het hof",
    "vr_zone11_raid_vinger": "Vinger",
}
WIE = {"fluister": "Verzetsheraut Fluister", "hendel": "Wachtmeester Hendel", "ringeling": "Hertogin Ringeling", "wijsneus": "Kanselier Wijsneus",
       "brie": "Generaal Brie van Bluf", "piepvel": "Graaf Piepvel", "drukduim": "Maarschalk Drukduim", "edammer": "Rijbewaarder Edammer-de-Oudere",
       "keizer": "Een toeter (de stem van de Keizer)", "krabbel": "Krabbel, door een toeter"}
KLEUREN = ["rood", "geel", "blauw", "groen"]
VORMEN = ["rond", "vierkant", "driehoek", "ster"]
TEKSTEN = {
    R + "titel": "Het Hof van Nooitgenoeg",
    R + "deel.1": "De Wachtrij",
    R + "deel.1.onder": "achteraan aansluiten",
    R + "deel.2": "De Loketzaal",
    R + "deel.2.onder": "heeft u een afspraak?",
    R + "deel.3": "De Kale Kerker",
    R + "deel.3.onder": "wie wil er nog?",
    R + "deel.4": "De Troondeur",
    R + "deel.4.onder": "de langste arm",
    R + "halte.2": "Volgende! De deur naar De Loketzaal gaat open. Haal het juiste formulier, stempel het en geef het aan Camembert.",
    R + "halte.3": "Camembert zit in een plasje van zichzelf. De trap af, De Kale Kerker in: loop als Brie toetert.",
    R + "halte.4": "Graaf Piepvel gaat mee. De gang naar de troondeur: Drukduim houdt hem open. Een gave is een schild.",
    R + "start.groep": "Het hof gaat open! Met z'n %s. Iedereen draagt een Geefmandje: vijf koekjes, vijf sokken, vijf bloemen.",
    R + "start.solo": "Het hof gaat open! Helemaal alleen (%s). De haken zakken langzamer, uit beleefdheid. Bijna beleefdheid.",
    R + "start.tel": "Blijf op het kussen staan... (%s op het kussen)",
    R + "start.bouwt": "Het hof wordt nog even neergezet. Een paar tellen geduld.",
    R + "open": "De raid Het Hof van Nooitgenoeg is voor je open (aanbevolen lv 99, 1-10 spelers). Verzetsheraut Fluister wacht in De Poortkamer achter De Duimpoort.",
    R + "toegang.dicht": "(fluistert) De Burcht is nog dicht. Eerst de laatste duim: De Duimpoort.",
    R + "party.niet_open": "Niet iedereen in je party heeft deze raid al open (eerst 'De laatste duim').",
    R + "rij.erin": "Het hof is bezet door een andere groep. Jullie staan in de rij: plek %s. Wachten op het kussen in De Poortkamer is ook goed.",
    R + "rij.beurt": "Jullie zijn aan de beurt! Kom binnen een minuut naar het kussen in De Poortkamer.",
    R + "wacht.vrij": "Het hof is vrij: ga met 1-10 spelers 3 tellen op het kussen staan.",
    R + "wacht.plek": "Jullie staan in de rij: plek %s (de groep binnen is in deel %s).",
    R + "wacht.bezet": "Bezet: een groep van %s is in deel %s (%s groep(en) in de rij). Op het kussen kom je in de rij.",
    R + "verlaat.knop": "[Uit de raid stappen]",
    R + "verlaat.niet": "Je bent niet in de raid.",
    R + "verlaten": "Je bent uit de raid gestapt. Je groep is nog binnen? Ga weer 3 tellen op het kussen staan, dan ga je terug.",
    R + "voorbij": "De raid is voorbij: je staat weer in De Poortkamer.",
    R + "vrij": "Het Hof van Nooitgenoeg is weer vrij.",
    R + "wipe": "Gegrepen!",
    R + "wipe.onder": "Gegrepen. Maar zacht gegrepen. Nog een keer, ik fluister je moed in.",
    R + "wipe.verslag": "Krabbel, door een toeter: 'Indringers: %s. Aantal keer teruggezet in de rij: veel. Ik schrijf het niet op. Ik wil het niet opschrijven.'",
    R + "klaar.chat": "De troondeur staat open! Tijd %s, opnieuw begonnen: %s keer. Je kist staat in de zaal; het licht bij de deur brengt je terug naar De Poortkamer.",
    R + "vahoegje": "Vahoegje snuffelt aan de troondeur. Hij wil erdoor. Hij weet iets. Hij is een draakje. Hij weet het toch.",
    R + "enrage": "De troondeur valt dicht!",
    R + "enrage.onder": "Nog even volhouden",
    R + "iemand": "Iemand",
    # the Geefmandje
    R + "gaven.uitleg": "Je draagt het Geefmandje: vijf koekjes, vijf sokken, vijf bloemen. Geven = rechtermuisknop met de gave in je hand op een haak, een luikje, iemand of een plek. Het hof kan alleen pakken. Wat het krijgt, weet het niet te plaatsen.",
    R + "gaven.hoe": "Geef het aan iemand of iets: rechtermuisknop met de gave op een haak, een cipier, een loket of een teamgenoot aan een haak.",
    R + "mand.vol": "Je mandje is nog vol.",
    R + "mand.wacht": "Nog %s tellen, dan vult Hendel je mandje weer.",
    R + "mand.tas": "Je tas is te vol: maak een plekje vrij voor de gaven.",
    R + "mand.gevuld": "Hendel vult je Geefmandje: vijf koekjes, vijf sokken, vijf bloemen.",
    R + "bloem.gelegd": "Je legt een bloem neer: een veilige plek, even.",
    # part 1
    R + "wachtrij.start": "Ik heb jaren sterren gevangen. Nu laat ik ze los. Kijk waar ze vallen, schat.",
    R + "wachtrij.hangt": "Gegrepen! Je hangt aan een haak. Een teamgenoot kan je aangeven met een sok.",
    R + "wachtrij.hangt.solo": "Gegrepen! Gebruik een sok (rechtermuisknop) om jezelf los te maken: dat kan na 2 tellen.",
    R + "wachtrij.aangeven": "%s hangt aan een haak! Snel: rechtermuisknop met een sok op hem.",
    R + "wachtrij.aangegeven": "Je geeft %s een sok. Hij valt terug op zijn plek.",
    R + "wachtrij.sok": "Daar is een sok voor nodig.",
    R + "wachtrij.los": "Losgelaten! Je staat weer op je plek in de rij.",
    R + "wachtrij.zelf.nog": "Nog even hangen... (na 2 tellen kan het)",
    R + "wachtrij.wacht": "Je hangt. Wacht tot iemand je een sok geeft.",
    R + "wachtrij.achteraan": "Achteraan aansluiten! Je staat weer aan het begin van de zigzag.",
    R + "wachtrij.zaal": "Alle Grijpers van deze zaal zijn opgevrolijkt: het hekje gaat open. Zaal %s.",
    R + "wachtrij.loket": "Het laatste hekje gaat open. Daar is het loket.",
    R + "wachtrij.ringeling.1": "Nog een zaal. Ze laten hun haken zakken. Ik laat sterretjes vallen. Wij zijn sneller, schat.",
    R + "wachtrij.ringeling.2": "De laatste zigzag. Daarna een loket. Er is altijd een loket.",
    R + "loket.roep": "Volgende! ...Volgende? Is daar iemand? Nummer?",
    R + "loket.nummer": "Nummer? U heeft geen nummer. U kunt niet... Heeft u misschien iets anders? Iets ronds? Iets met kruimels?",
    R + "loket.koekje": "o. U heeft een koekje. *(stempel)*",
    R + "loket.volgende": "Volgende.",
    R + "loket.al": "Het loket is al geweest. Volgende!",
    R + "loket.dicht": "Het loket is nog dicht: eerst door de hele rij.",
    R + "holle_guh": "Een holle guh staat in de rij. Hij wacht al heel lang. Misschien wil hij iets hebben.",
    R + "holle_guh.opzij": "De holle guh neemt de gave aan, kijkt ernaar, en stapt opzij. Hij glimlacht. Een beetje.",
    R + "grijper.immuun": "Een Grijper kun je niet raken zolang zijn haak leeg is. Geef hem iets: rechtermuisknop met een gave.",
    R + "grijper.immuun.kerker": "Deze Grijper doet zijn werk. Raak hem niet: geef hem iets, of loop als hij niet kijkt.",
    R + "grijper.he": "Grijp. Grijp. ...He?",
    R + "grijper.al": "Zijn haak zit al vol.",
    R + "grijper.op": "Een Grijper is opgevrolijkt!",
    R + "grijper.zeg.0": "Ik grijp. Dat is wat ik doe. ...Mag ik dit houden?",
    R + "grijper.zeg.1": "Een koekje? Voor mij? Niemand geeft een Grijper iets.",
    R + "grijper.zeg.2": "Mijn haak zit vol. Ik weet niet wat ik nu moet doen.",
    R + "grijper.zeg.3": "Ik ga even zitten. Met mijn sok.",
    # part 2
    R + "camembert.vraag": "Camembert wil een formulier: kijk boven zijn hoofd (en in je raid-scherm).",
    R + "camembert.formulier.0": "Je pakt een rood formulier. Nu nog stempelen.",
    R + "camembert.formulier.1": "Je pakt een geel formulier. Nu nog stempelen.",
    R + "camembert.formulier.2": "Je pakt een blauw formulier. Nu nog stempelen.",
    R + "camembert.formulier.3": "Je pakt een groen formulier. Nu nog stempelen.",
    R + "camembert.gestempeld.0": "Gestempeld: rond. Geef het aan Camembert.",
    R + "camembert.gestempeld.1": "Gestempeld: vierkant. Geef het aan Camembert.",
    R + "camembert.gestempeld.2": "Gestempeld: driehoek. Geef het aan Camembert.",
    R + "camembert.gestempeld.3": "Gestempeld: ster. Geef het aan Camembert.",
    R + "camembert.geen": "Je hebt geen formulier. Haal er een bij het loket in de juiste kleur.",
    R + "camembert.stempel": "Dit formulier is nog niet gestempeld. Er staan vier stempelpalen in de zaal.",
    R + "camembert.immuun": "Camembert is te hard geworden. Warm een sok op een komfoor en geef hem die.",
    R + "camembert.nog_niet": "Er is hier nog niemand om een formulier aan te geven.",
    R + "camembert.warm.nodig": "Hij wil geen formulier meer. Hij heeft het koud. Een warme sok misschien?",
    R + "camembert.barst": "Goedgekeurd!",
    R + "camembert.barst.onder": "Zijn korst barst open: nu dubbele schade",
    R + "camembert.zeg.goed": "Goedgekeurd? Ik keur nooit iets goed. ...Mijn korst!",
    R + "camembert.zeg.afgewezen": "Afgewezen! Verkeerde kleur, verkeerde vorm, verkeerde u.",
    R + "camembert.zeg.afspraak": "Heeft u een afspraak? Nee? Dan bestaat u niet. Volgende.",
    R + "camembert.zeg.wacht": "Wachters! Er staan mensen in mijn zaal zonder nummer!",
    R + "camembert.zeg.fase2": "Twee formulieren tegelijk. Dat is het protocol. Ik heb het net bedacht.",
    R + "camembert.fase2": "Dubbel protocol",
    R + "camembert.fase2.onder": "Twee formulieren tegelijk, de vormen omgewisseld",
    R + "camembert.zeg.fase3": "Het is hier... warm. Waarom is het hier warm? Wie heeft de komforen aangestoken?",
    R + "camembert.fase3": "Hij smelt",
    R + "camembert.fase3.onder": "Warm een sok op een komfoor en geef hem die",
    R + "camembert.zeg.zacht": "Dit is... zacht. Dat staat niet in het protocol.",
    R + "camembert.zeg.plas": "Ik... zak... een beetje...",
    R + "camembert.zeg.einde": "Heeft u een afspraak? ...Ach. Komt u maar. Er is niemand die op u wacht. Behalve hij.",
    R + "komfoor.koud": "Het komfoor is nog koud. Later misschien.",
    R + "komfoor.geen": "Je hebt geen sok meer om op te warmen. Hendel's mand vult je mandje.",
    R + "komfoor.warm": "Je warmt een sok op het komfoor. Warme sokken bij je: %s.",
    R + "toeter.stil": "Deze toeter is stil. Wijsneus wijst wel naar de goede.",
    R + "toeter.draait": "Uitzetten... %s%%",
    R + "toeter.uit": "Toeter uit! Stilte is hier een geschenk.",
    R + "toeter.keizer.0": "Delen... is dom.",
    R + "toeter.keizer.1": "Meer. Ik wil meer. Wie wil er nog? Niemand. Alleen ik.",
    R + "toeter.keizer.2": "Een schaal is om te vullen. Niet om te geven.",
    R + "wijsneus.daar": "Daar.",
    # part 3
    R + "kerker.start": "Eenenveertig! Dat is een echt getal! Ik heb ze zelf geteld! Op mijn pink! Die is genezen! Als ik toeter: lopen.",
    R + "kerker.brie.0": "Leger! Klaar voor de mars! (toetert alvast)",
    R + "kerker.brie.1": "Eenenveertig ridders, stap voor stap! Nou ja. Vier. En een toeter.",
    R + "kerker.brie.2": "Opgelet! Een, twee, een, twee... Daar gaan ze!",
    R + "kerker.mars": "Brie's leger marcheert! Alle Grijpers kijken die kant op: loop nu.",
    R + "kerker.gezien": "Gezien! Gegrepen. Terug naar de laatste kooi (geen schade).",
    R + "kerker.grijp": "Grijp. Terug jij.",
    R + "kerker.sleutel": "De sleutel valt uit de haak! (%s/%s)",
    R + "kerker.open": "Drie sleutels! De celdeur gaat open. Daar zit... de sleutelmeester. Hij laat steeds alles vallen.",
    R + "cipier.koekje": "Een koekje? Dan moet ik mijn haak... o. Daar gaat de sleutel.",
    R + "cipier.wil": "De cipier kijkt naar je gave. 'Ik wil iets ronds. Met kruimels.'",
    R + "cipier.leeg": "Zijn haak is al leeg. Hij kauwt.",
    R + "mascarpone.zeg.glip": "Nee, nee, blijf nou... daar gaan ze weer.",
    R + "mascarpone.zeg.draai": "De cellen schuiven! Ik heb het niet gedaan. Ik heb nooit iets gedaan.",
    R + "mascarpone.zeg.fase2": "Alles glipt. Ook de vloer.",
    R + "mascarpone.fase2": "De vloer draait",
    R + "mascarpone.fase2.onder": "Sta op een gloeiende tegel",
    R + "mascarpone.zeg.einde": "Ik heb nooit iets vast kunnen houden. Hier. Neem ze allemaal.",
    R + "piepvel.gered": "De ridder?! Kom je me... redden? Waarom? Ik was gemeen. Ik naaide capes van muisjes. ...Ze zijn hun vacht teruggegroeid? Echt?",
    R + "piepvel.piep": "Piep!",
    # part 4
    R + "pecorino.kijkt": "Pecorino kijkt naar je! Iemand: een gave in zijn haak!",
    R + "pecorino.nu_niet": "Zijn haak is nu niet open. Wacht tot hij grijpt.",
    R + "pecorino.open": "Grijp mislukt!",
    R + "pecorino.open.onder": "Hij is even open: dubbele schade",
    R + "pecorino.deur": "Naar de deur!",
    R + "pecorino.deur.onder": "Sta tussen de haak en de Duim, met een gave in je hand",
    R + "pecorino.schild": "%s houdt een gave omhoog: de haak pakt de gave, niet de deur.",
    R + "pecorino.dichter": "De deur gaat dichter!",
    R + "pecorino.dichter.onder": "Drukduim houdt hem nog. Bijna niet.",
    R + "pecorino.armen": "De Keizer heeft lange armen",
    R + "pecorino.armen.onder": "Sta bij een bloem, of leg er zelf een neer",
    R + "pecorino.dicht": "De troondeur is dicht",
    R + "pecorino.dicht.onder": "Gegrepen. Maar zacht gegrepen.",
    R + "pecorino.zeg.grijp": "Grijp.",
    R + "pecorino.zeg.mis": "Wat is dit? Een... sok? Ik grijp. Ik krijg niets. Wat moet ik hiermee?",
    R + "pecorino.zeg.deur": "Die deur. Die deur moet dicht.",
    R + "pecorino.zeg.schild": "Weer een gave. Ik pak hem. Waarom pak ik hem?",
    R + "pecorino.zeg.armen": "De Keizer heeft lange armen. Ik ben er een van.",
    R + "pecorino.zeg.fase2": "Twee haken. Twee keer grijpen. Twee keer niets.",
    R + "pecorino.fase2": "Beide haken",
    R + "pecorino.fase2.onder": "Grijp en lange arm door elkaar",
    R + "pecorino.zeg.fase3": "Grijpers! Uit de muren! Allemaal!",
    R + "pecorino.fase3": "De Keizer heeft lange armen",
    R + "pecorino.fase3.onder": "Bloemen zijn veilig",
    R + "pecorino.zeg.einde": "Ik heb altijd gegrepen. Ik heb nog nooit iets vastgehouden. Het is anders. Het is warmer.",
    R + "drukduim.dichter": "Ik. Hou. Hem. ...Nog.",
    R + "drukduim.wipe": "Ik. Hield. Hem. Niet. Sorry. Nog een keer.",
    # loot
    R + "loot.grijphaakje": "%s vond een Grijphaakje in het hof! (zeldzame hoed: een haak met een bloem erin)",
    R + "loot.sokjes": "%s laat voortaan Sokjes achter! (zeldzaam spoor)",
    # the herald and the waiting room
    R + "heraut.1": "(fluistert) Welkom bij de Burcht. Een tot tien. Vier delen. Het hof, de loketten, de kerker, de troondeur.",
    R + "heraut.2": "(fluistert) Wachtrij: kijk naar de sterretjes, en geef wie gegrepen is een sok. Loketzaal: eerst de toeter uit, dan het formulier. Kerker: loop als Brie toetert. Troondeur: sta tussen de haak en de Duim; een gave is een schild.",
    R + "heraut.3": "(fluistert) Ga op het kussen staan, 3 tellen. Alleen mag ook. Knus heeft voor iedereen een sjaal gebreid. Hij is grauw. Met een rode draad. Dat moest, voor de vermomming.",
    R + "hendel": "Wachtmeester Hendel: Een koekje, een sok, een bloem. Van elk vijf. Ze kunnen alleen pakken, daarbinnen. Dus geef je.",
    R + "bord.titel": "Het Hof van Nooitgenoeg",
    R + "bord.1": "Raid, 1-10 spelers: 3 tellen op het kussen staan",
    R + "volg.titel": "Het Hof van Nooitgenoeg (raid)",
    R + "volg.wat": "Ga met 1-10 spelers 3 tellen op het kussen in De Poortkamer staan",
    R + "volg.waar": "De Poortkamer, achter De Duimpoort",
    R + "volg.extra": "Fluister wacht er. Alleen mag ook.",
    # the Vingers when you click them
    R + "vinger.ringeling": "Kijk waar ze vallen, schat.",
    R + "vinger.wijsneus": "Daar. En daar. Nu mag ik wijzen naar iets moois.",
    R + "vinger.brie": "Eenenveertig! Dat is een echt getal!",
    R + "vinger.piepvel": "Nee nee, ik kan het uitleggen! ...Kom je me halen? Echt?",
    R + "vinger.piepvel.vrij": "Ik piep als hij komt. Ik ben klein, maar ik hoor alles.",
    R + "vinger.drukduim": "Ik. Hou. Hem. Open.",
    # the HUD
    R + "hud.voorbeeld": "Het Hof van Nooitgenoeg (raid)",
    R + "hud.klaar": "De troondeur staat open!",
    R + "hud.deel": "Deel %s: %s",
    R + "hud.rust": "rust",
    R + "hud.klok": "Gevecht %s",
    R + "hud.wipes": "Gegrepen: %s  Tijd: %s  (%s)",
    R + "hud.gaven": "Koekjes %s  Sokken %s  Bloemen %s",
    R + "hud.hangt": "Je hangt aan een haak!",
    R + "hud.wil": "Wil:",
    R + "hud.draagt": "Jij:",
    R + "hud.warm": "Warme sokken: %s",
    R + "hud.weg": "weg",
    R + "hud.flauw": "flauw",
    R + "hud.buiten": "buiten",
    R + "hud.aan_haak": "haak!",
    R + "hud.zaal": "Zalen %s%%",
    R + "hud.grijpers": "Grijpers opgevrolijkt %s%%",
    R + "hud.sleutels": "Sleutels %s%%",
    R + "hud.brie": "Brie's leger %s%%",
    R + "hud.mars": "Het leger marcheert %s%%",
    R + "hud.korst": "Korst open %s%%",
    R + "hud.smelt": "Gesmolten %s%%",
    R + "hud.deur": "Troondeur dicht %s%%",
    R + "hud.open": "Pecorino open %s%%",
}
TIPS = {
    "camembert": "Raid-tip: eerst de toeter uit (Wijsneus wijst), dan het formulier: loket in de kleur, stempel met de vorm, geef het hem.",
    "mascarpone": "Raid-tip: ontwijk de sleutelsterren (lijnen). Als de vloer draait: sta op een gloeiende tegel.",
    "pecorino": "Raid-tip: kijkt hij je aan? Geef hem een gave in zijn haak. Strekt hij zich naar de deur? Sta ertussen met een gave in je hand.",
    "grijper": "Een Grijper: 'Grijp. Grijp. ...He?'",
}
RAID_TIP = "Raid: iedereen doet schade, rollen zijn vrij. Flauwgevallen? Je wordt wakker bij het begin van dit deel. Valt iedereen flauw, dan begint het deel opnieuw."
FASES = {"camembert": {2: "Dubbel protocol", 3: "Hij smelt"}, "mascarpone": {2: "De vloer draait"},
         "pecorino": {2: "Beide haken", 3: "De Keizer heeft lange armen"}}
SET = {"welgenoeg_helm": ("hoofd", "Welgenoeg-muts"),
       "welgenoeg_jas": ("borst", "Welgenoeg-vest"),
       "welgenoeg_broek": ("benen", "Welgenoeg-broek"),
       "welgenoeg_sloffen": ("voeten", "Welgenoeg-sloffen")}
SET_EFFECT = "Welgenoeg-set: 2 stuks = +27 Verdediging en +270 Vads; 4 stuks = Schade tegen bazen +10%"
SET_FL = {"welgenoeg_helm": "Gebreid, met een gevuld schaaltje op de voorkant. Het is genoeg.",
          "welgenoeg_jas": "Zacht fluweel. Niemand trekt eraan. Niemand hoeft eraan te trekken.",
          "welgenoeg_broek": "Er zit een koekje in de zak. Er zit altijd een koekje in de zak.",
          "welgenoeg_sloffen": "Ze laten soms kleine sokjes achter. Niet altijd."}
GAVEN = {"koekje": ("Koekje uit het Geefmandje", "Rond, met kruimels. Geef het weg."),
         "sok": ("Sok uit het Geefmandje", "Gebreid door Knus. Grauw, met een rode draad."),
         "bloem": ("Bloem uit het Geefmandje", "Een roze bloem. Op de grond is het een veilige plek.")}
NPC = {
    "vadsrijk.npc.naam.zone11_fluister": "Verzetsheraut Fluister",
    "vadsrijk.npc.plek.npc.zone11_fluister": "in De Poortkamer achter De Duimpoort",
    "vadsrijk.npc.praat.zone11_fluister.1": "(fluistert) Welkom bij de Burcht. Ik fluister. Dat moet hier. Anders hoort hij het.",
    "vadsrijk.npc.praat.zone11_fluister.2": "(fluistert) Hoera. Ik weet het, het klinkt niet zo. Het is wel gemeend.",
    "vadsrijk.npc.praat.zone11_fluister.3": "(fluistert) Het hof blijft altijd te doen. Oefenen met geven is nooit verkeerd.",
    "vadsrijk.npc.naam.zone11_hendel": "Wachtmeester Hendel",
    "vadsrijk.npc.plek.npc.zone11_hendel": "in De Poortkamer achter De Duimpoort",
    "vadsrijk.npc.praat.zone11_hendel.1": "Een koekje, een sok, een bloem. Van elk vijf. Ik vul je mandje.",
    "vadsrijk.npc.praat.zone11_hendel.2": "Ik was Persknecht. Veertig jaar drukken. Nu geef ik dingen weg. Dat drukt minder.",
    "vadsrijk.npc.praat.zone11_hendel.3": "Bezet? Dan sta je in de rij. Ik let op het kussen.",
    "vadsrijk.npc.naam.zone11_drukduim": "Maarschalk Drukduim",
    "vadsrijk.npc.plek.npc.zone11_drukduim": "in de deur van De Duimpoort",
    "vadsrijk.npc.praat.zone11_drukduim.1": "Ik. Hou. Hem. Open.",
    "vadsrijk.npc.praat.zone11_drukduim.2": "Ik. Kies.",
    "vadsrijk.npc.praat.zone11_drukduim.3": "Binnen. Is het hof. Ga. Met vrienden. Ik. Hou. Hem. Open.",
    "vadsrijk.npc.optie.rol.zone11raid_heraut": "Hoe werkt Het Hof van Nooitgenoeg?",
}


def teksten():
    t = dict(TEKSTEN)
    t.update(NPC)
    for k, nl in ENTITEITEN.items():
        t[f"entity.guhs.{k}"] = nl
    for k, nl in WIE.items():
        t[R + "wie." + k] = nl
    for b, (nl, onder) in BAZEN.items():
        t[R + b] = nl
        t[R + b + ".onder"] = onder
    for i, nl in enumerate(GRIJPERS):
        t[R + f"grijper.{i}"] = nl
    for b, tip in TIPS.items():
        t[R + "tip." + b] = tip
    for b in BAZEN:
        t[f"vadsrijk.z3bazen.tip.{b}"] = RAID_TIP
    for b, f in FASES.items():
        for n, regel in f.items():
            t[f"vadsrijk.kern.beleving.fase.vr_zone11_raid_baas_{b}.{n}"] = f"Fase {n}: {regel}"
    for k, (_slot, nl) in SET.items():
        t[f"item.guhs.vr_zone11_raid_{k}"] = nl
        t[f"vadsrijk.loot.zone11_raid_{k}"] = nl
        t[f"vadsrijk.loot.zone11_raid_{k}.flavour.0"] = f"\"{SET_FL[k]}\""
        t[f"vadsrijk.bazen.effect.zone11_raid_{k}"] = SET_EFFECT
    for k, (nl, uitleg) in GAVEN.items():
        t[f"item.guhs.vr_zone11_raid_{k}"] = nl
        t[f"item.guhs.vr_zone11_raid_{k}.uitleg"] = uitleg
    t["vadsrijk.uhud.deel.zone11raid"] = "Raid van Het Keizerrijk"
    t["gui.guhs.titels.naam.vr_deurenopener"] = "Deurenopener"
    return t


def plekken(root="."):
    """PL/raid.json: no places of its own (the room in De Poortkamer is land4's; the raid reads zone11_raid_ingang and, when land4 sets them,
    zone11_raid_fluister, _hendel, _drukduim, _mand, _uit). Kept as the raid's file in the reading order of Z11WereldPlekken."""
    p = os.path.join(root, "src", "main", "resources", "data", "guhs", "vadsrijk", "zone11", "plekken", "raid.json")
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8", newline="\n") as f:
        json.dump({"_": "GENERATED by tools/features/vadsrijk_zone11_raid.py (z11-raid): the raid lives in its pocket (Z11RaidPlekken); the room "
                        "in De Poortkamer and its spots are slice land4's (zone11_raid_ingang, zone11_raid_fluister/_hendel/_drukduim/_mand/_uit)",
                   "gebouwd": False, "plekken": {}}, f, indent=1)
        f.write("\n")


def _controle(t):
    for k, v in t.items():
        assert "—" not in v and "–" not in v, f"long dash in {k}"
        assert "z11_" not in k or "zone11_" in k, f"id z11_ in {k}"


def build(h):
    assets(h.A, h.w)
    uiterlijken(h.A, h.w)
    plekken()
    t = teksten()
    _controle(t)
    for k, nl in t.items():
        h.lang(k, nl, nl)   # (en_us gets the same Dutch text)


def _direct():
    a = os.path.join("src", "main", "resources", "assets", "guhs")
    n = assets(a)
    uiterlijken(a)
    plekken()
    t = teksten()
    _controle(t)
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(a, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            data = json.load(f)
        data.update(t)
        vw._schrijf_json(p, data)
    print(f"vadsrijk_zone11_raid: {n} models, {len(t)} texts")


if __name__ == "__main__":
    _direct()
