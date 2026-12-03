"""
Zone 10 De Holle Berg, slice raid (Java: feature/vadsrijk/zone10/raid): the raid De Grote Pers against Maarschalk Drukduim (lv 90 advice, 1-10
players, 4 parts, Knus' cushions). The Pers itself: tools/vadsrijk/zone10/raid/pers_bouw.py; the models: tools/vadsrijk/zone10/raid/modellen.py.

This module puts the models + textures into the assets (geckolib/models/entity/vr_zone10_raid_<model>, textures/vadsrijk/zone10raid/<model>.png),
writes the animations, the items (Persvilt set, the Keizersring van de Duim, Knus' cushion), the worn look and all texts (VERHAAL10 4.9 + 5,
SPELEN10 5). Texts: Dutch, en_us the same Dutch (h.lang(key, v, v)); own lang prefix vadsrijk.zone10raid.*, never a long dash.

Standalone (from the project root): python tools/features/vadsrijk_zone10_raid.py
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
SUB = "vadsrijk/zone10raid"
BRON = os.path.join(os.path.dirname(__file__), "..", "vadsrijk", "zone10", "raid", "modellen")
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


def a_drukduim():
    return {
        "idle": anim(3.0, samen(adem("body", 3.0, 1.015), {"hoofd": rot((0, (0, -4, 0)), (1.5, (0, 4, 0)), (3.0, (0, -4, 0))),
                                                           "duim_l": rot((0, O), (1.5, (-6, 0, 0)), (3.0, O))})),
        "walk": anim(1.4, {"leg_l": heen(16, 1.4), "leg_r": heen(-16, 1.4), "body": rot((0, (0, 0, 2)), (0.7, (0, 0, -2)), (1.4, (0, 0, 2))),
                           "arm_l": heen(-8, 1.4), "arm_r": heen(8, 1.4)}),
        "zit": anim(4.0, samen(adem("body", 4.0, 1.02), {"hoofd": rot((0, (0, 0, -4)), (2.0, (4, 0, -6)), (4.0, (0, 0, -4)))})),
        # "Ik. Plet. ...": both thumbs up high, then down on the full stop
        "plet": een(1.0, {"arm_l": rot((0, O), (0.45, (-130, 0, 10)), (0.6, (20, 0, 0)), (1.0, O)), "arm_r": rot((0, O), (0.45, (-130, 0, -10)), (0.6, (20, 0, 0)), (1.0, O)),
                          "body": rot((0, O), (0.45, (-8, 0, 0)), (0.6, (14, 0, 0)), (1.0, O))}),
        # "Ik. Druk. Door.": both mittens forward, a long push
        "druk": een(1.2, {"arm_l": rot((0, O), (0.3, (-80, 0, 0)), (1.0, (-80, 0, 0)), (1.2, O)), "arm_r": rot((0, O), (0.3, (-80, 0, 0)), (1.0, (-80, 0, 0)), (1.2, O)),
                          "body": rot((0, O), (0.3, (10, 0, 0)), (1.0, (10, 0, 0)), (1.2, O))}),
        # "Tel.": the left thumb taps the tally marks
        "tel": een(1.6, {"arm_l": rot((0, O), (0.2, (-50, 0, -20)), (1.4, (-50, 0, -20)), (1.6, O)),
                         "duim_l": rot((0, O), (0.3, (-20, 0, 0)), (0.5, O), (0.7, (-20, 0, 0)), (0.9, O), (1.1, (-20, 0, 0)), (1.3, O)),
                         "hoofd": rot((0, O), (0.3, (14, 0, 0)), (1.4, (14, 0, 0)), (1.6, O))}),
        # "...Zacht.": he sits down for 8 s
        "zacht": een(8.0, {"root": pos((0, O), (0.6, (0, -7, 0)), (7.4, (0, -7, 0)), (8.0, O)),
                           "leg_l": rot((0, O), (0.6, (-80, 0, -10)), (7.4, (-80, 0, -10)), (8.0, O)), "leg_r": rot((0, O), (0.6, (-80, 0, 10)), (7.4, (-80, 0, 10)), (8.0, O)),
                           "hoofd": rot((0, O), (0.8, (10, 0, -8)), (7.2, (10, 0, -8)), (8.0, O)),
                           "vingerhoed": rot((0, O), (0.8, (-8, 0, 12)), (7.2, (-8, 0, 12)), (8.0, O))}),
        "sla": een(0.8, {"arm_r": rot((0, O), (0.3, (-100, 0, -20)), (0.45, (10, 0, 0)), (0.8, O)), "body": rot((0, O), (0.3, (0, -14, 0)), (0.45, (0, 12, 0)), (0.8, O))}),
        # "Ik. Kan. Niet. ...Meer."
        "kan_niet": een(2.4, {"arm_l": rot((0, O), (1.0, (20, 0, 20)), (2.4, (20, 0, 20))), "arm_r": rot((0, O), (1.0, (20, 0, -20)), (2.4, (20, 0, -20))),
                              "hoofd": rot((0, O), (1.2, (24, 0, 0)), (2.4, (24, 0, 0))), "root": pos((0, O), (1.6, (0, -3, 0)), (2.4, (0, -3, 0)))}),
    }


def a_knarsbeen():
    knik = lambda n: rot((0, O), (0.06, (-40, 0, 0)), (0.18, O))
    return {
        "idle": anim(2.4, samen(adem("body", 2.4, 1.02), {"hoofd": rot((0, (0, -8, 0)), (1.2, (0, 8, 0)), (2.4, (0, -8, 0)))})),
        "walk": anim(0.9, {"leg_l": heen(26, 0.9), "leg_r": heen(-26, 0.9), "body": rot((0, (0, 0, 3)), (0.45, (0, 0, -3)), (0.9, (0, 0, 3)))}),
        # KNARS: a knee jerks
        "knars": een(0.4, {"leg_l": knik(1), "body": pos((0, O), (0.06, (0, -1.2, 0)), (0.2, O)), "hoofd": rot((0, O), (0.06, (-10, 0, 0)), (0.2, O))}),
        "hendel": een(0.8, {"arm_r": rot((0, O), (0.3, (-140, 0, 0)), (0.5, (-40, 0, 0)), (0.8, O)), "body": rot((0, O), (0.5, (10, 0, 0)), (0.8, O))}),
        "kijk": een(2.0, {"body": rot((0, O), (0.5, (30, 0, 0)), (1.6, (30, 0, 0)), (2.0, O)), "hoofd": rot((0, O), (0.6, (20, 10, 0)), (1.2, (20, -10, 0)), (2.0, O))}),
        "zit": anim(3.0, {"root": pos((0, (0, -5, 0))), "leg_l": rot((0, (-84, 10, 0))), "leg_r": rot((0, (-84, -10, 0))),
                          "hoofd": rot((0, (4, 0, 0)), (1.5, (8, 0, 4)), (3.0, (4, 0, 0)))}),
    }


def a_kwark():
    return {
        "idle": anim(1.6, samen(adem("body", 1.6, 1.03), {"hoofd": rot((0, (0, -10, 0)), (0.8, (0, 10, 0)), (1.6, (0, -10, 0)))})),
        "walk": anim(0.4, {"leg_l": heen(36, 0.4), "leg_r": heen(-36, 0.4), "body": rot((0, (0, 0, 5)), (0.2, (0, 0, -5)), (0.4, (0, 0, 5)))}),
        "schrijf": een(1.2, {"arm_r": rot((0, (-52, 10, 0)), (0.2, (-60, 20, 0)), (0.4, (-52, 0, 0)), (0.6, (-60, 20, 0)), (0.8, (-52, 0, 0)), (1.2, (-52, 10, 0))),
                             "hoofd": rot((0, (14, 0, 0)), (1.2, (14, 0, 0)))}),
        "vlag": een(3.0, {"arm_l": rot((0, O), (0.4, (-170, 0, 0)), (2.6, (-170, 0, 0)), (3.0, O)), "hoofd": rot((0, O), (0.5, (-10, 0, 0)), (3.0, O))}),
        "schrik": een(0.6, {"root": pos((0, O), (0.15, (0, 4, 0)), (0.35, O)), "body": sch((0, 1), (0.15, (0.9, 1.15, 0.9)), (0.4, 1))}),
        "zit": anim(2.0, {"root": pos((0, (0, -4, 0))), "leg_l": rot((0, (-84, 10, 0))), "leg_r": rot((0, (-84, -10, 0))), "arm_l": rot((0, (-170, 0, 0)))}),
    }


def a_persknecht():
    return {
        "idle": anim(2.0, samen(adem("body", 2.0, 1.02), {"hoofd": rot((0, (0, -8, 0)), (1, (4, 10, 0)), (2, (0, -8, 0)))})),
        "walk": anim(0.5, {"leg_l": heen(34, 0.5), "leg_r": heen(-34, 0.5), "body": rot((0, (6, 0, 3)), (0.25, (6, 0, -3)), (0.5, (6, 0, 3)))}),
        "prik": een(0.6, {"arm_r": rot((0, O), (0.2, (-30, 0, 0)), (0.32, (-80, 0, 0)), (0.6, O))}),
        "stempel": een(0.8, {"arm_r": rot((0, O), (0.3, (-150, 0, 0)), (0.45, (0, 0, 0)), (0.8, O)), "body": rot((0, O), (0.3, (-6, 0, 0)), (0.45, (12, 0, 0)), (0.8, O))}),
        "zit": anim(2.0, {"root": pos((0, (0, -4, 0)))}),
    }


#: animation id -> (animations, the models they must fit)
ANIMS = {"drukduim": (a_drukduim, ["drukduim", "drukduim_blij"]), "knarsbeen": (a_knarsbeen, ["knarsbeen"]), "kwark": (a_kwark, ["kwark"]),
         "persknecht": (a_persknecht, ["persknecht"])}
MODELLEN = ["drukduim", "drukduim_blij", "knarsbeen", "kwark", "persknecht"]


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
        mid = "vr_zone10_raid_" + m
        with open(os.path.join(BRON, m + ".geo.json"), encoding="utf-8") as f:
            g = json.load(f)
        g["minecraft:geometry"][0]["description"]["identifier"] = "geometry." + mid
        if m.startswith("drukduim"):
            g["minecraft:geometry"][0]["description"].update(visible_bounds_width=9, visible_bounds_height=9)
        with open(os.path.join(geo, mid + ".geo.json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump(g, f, separators=(",", ":"))
            f.write("\n")
        shutil.copyfile(os.path.join(BRON, m + ".png"), os.path.join(td, m + ".png"))
    for mid, (maak, modellen) in ANIMS.items():
        an = maak()
        bb = set.intersection(*[botten(m) for m in modellen])
        an.update(tv.generiek(bb))
        for naam, x in an.items():
            for b in x["bones"]:
                assert b in bb, f"{mid}: anim {naam} moves unknown bone {b}"
        for v in VFX:
            assert v in an, f"{mid}: no {v}"
        an = geckodraai.anims(an, rust(modellen[0]))
        with open(os.path.join(ani, "vr_zone10_raid_" + mid + ".animation.json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump(anim_bestand(an), f, separators=(",", ":"))
            f.write("\n")
    items(a, w)
    return len(MODELLEN)


# =====================================================================================================================
# items
# =====================================================================================================================
VILT, IJZER, ROZE = (138, 134, 146), (176, 180, 190), (255, 150, 196)


def _item(a, w, item, tex, img):
    pad = os.path.join(a, "textures", "item", *tex.split("/")) + ".png"
    if not hasattr(img, "save"):
        os.makedirs(os.path.dirname(pad), exist_ok=True)
        img.png(pad)
    else:
        vw._png(pad, img)
    w(os.path.join(a, "items", item + ".json"), {"model": {"type": "minecraft:model", "model": "guhs:item/" + item}})
    w(os.path.join(a, "models", "item", item + ".json"), {"parent": "minecraft:item/generated", "textures": {"layer0": "guhs:item/" + tex}})


def ring_icoon():
    """A grey ring, a thumbprint in the middle."""
    im = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(im)
    d.ellipse((1, 3, 14, 15), outline=(70, 70, 80, 255), width=3)
    d.ellipse((1, 3, 14, 15), outline=(196, 198, 208, 255), width=2)
    d.ellipse((5, 6, 10, 12), fill=(150, 150, 160, 255))
    for y in (7, 9, 11):
        d.line((6, y, 9, y), fill=(110, 110, 120, 255))
    im.putpixel((7, 2), (255, 170, 210, 255))
    return im


def kussen_icoon():
    """Knus' big cushion: pink with a mint stripe and four tassels."""
    im = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(im)
    d.rounded_rectangle((1, 4, 14, 13), 3, fill=(255, 160, 200, 255), outline=(200, 90, 140, 255))
    d.line((2, 8, 13, 8), fill=(150, 230, 180, 255))
    d.line((2, 9, 13, 9), fill=(150, 230, 180, 255))
    for (x, y) in ((1, 4), (14, 4), (1, 13), (14, 13)):
        im.putpixel((x, y), (255, 255, 255, 255))
    return im


def items(a, w):
    for i, (k, (slot, _nl)) in enumerate(SET.items()):
        _item(a, w, "vr_zone10_raid_" + k, f"{SUB}/{k}", vw.icoon(slot, VILT, ROZE, None, 10900 + i))
    _item(a, w, "vr_zone10_raid_keizersring", f"{SUB}/keizersring", ring_icoon())
    _item(a, w, "vr_zone10_raid_kussen", f"{SUB}/kussen", kussen_icoon())


def uiterlijken(a, w=vw._schrijf_json):
    """The worn look of the Persvilt set: the vanilla iron layers turned into grey felt with iron seams and a pink thumbprint here and there."""
    uid = "vr_zone10_raid_persvilt"
    w(os.path.join(a, "equipment", uid + ".json"), {"layers": {"humanoid": [{"texture": "guhs:" + uid}], "humanoid_leggings": [{"texture": "guhs:" + uid}]}})
    jar = os.path.join("build", "moddev", "artifacts", "minecraft-patched-26.1.2.112.jar")
    if not os.path.exists(jar):
        print("vadsrijk_zone10_raid: no minecraft jar in build/ (run a gradle build first): worn look textures skipped")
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
                    k = IJZER if (x % 8 == 0 or y % 16 == 1) else ROZE if (x * 7 + y * 3) % 41 == 0 else VILT
                    px[x, y] = (min(255, int(k[0] * l)), min(255, int(k[1] * l)), min(255, int(k[2] * l)), al)
            doel_ = os.path.join(a, "textures", "entity", "equipment", laag, uid + ".png")
            os.makedirs(os.path.dirname(doel_), exist_ok=True)
            img.save(doel_)


# =====================================================================================================================
# texts
# =====================================================================================================================
R = "vadsrijk.zone10raid."
BAZEN = {
    "knarsbeen": ("Knokkel Knarsbeen", "veertig jaar knieen"),
    "kwark": ("Klerk Kwark", "post voor de Keizer"),
    "drukduim": ("Maarschalk Drukduim", "de laatste deur"),
}
PERSKNECHTEN = ["Persknecht", "Persknecht-Stoker", "Persknecht-Stempelaar", "Boorknecht"]
ENTITEITEN = {
    "vr_zone10_raid_baas_knarsbeen": "Knokkel Knarsbeen",
    "vr_zone10_raid_baas_kwark": "Klerk Kwark",
    "vr_zone10_raid_baas_drukduim": "Maarschalk Drukduim",
    "vr_zone10_raid_persknecht": "Persknecht",
    "vr_zone10_raid_ding": "Ding van De Grote Pers",
    "vr_zone10_raid_pers": "Pers",
    "vr_zone10_raid_kussen": "Kussen van Knus",
    "vr_zone10_raid_koker": "Postkoker",
}
WIE = {"fluister": "Verzetsheraut Fluister", "hendel": "Wachtmeester Hendel", "knarsbeen": "Knarsbeen (door een toeter)", "kwark": "Klerk Kwark",
       "drukduim": "Maarschalk Drukduim"}
WOORDEN = {"plet_jou": ["Ik.", "Plet.", "Jou."], "plet_alles": ["Ik.", "Plet.", "Alles."], "druk_door": ["Ik.", "Druk.", "Door."], "deur_dicht": ["Deur.", "Dicht."],
           "tel": ["Tel."]}
TELLEN = ["Een.", "Twee.", "Drie.", "Vier.", "Vijf.", "Zes.", "Zeven.", "Acht.", "Negen.", "Tien."]
TEKSTEN = {
    R + "titel": "De Grote Pers",
    R + "deel.1": "De Gracht",
    R + "deel.1.onder": "over een brug die een pers is",
    R + "deel.2": "De Persvloer",
    R + "deel.2.onder": "veertig jaar knieen",
    R + "deel.3": "De Buizenpost",
    R + "deel.3.onder": "post voor de Keizer",
    R + "deel.4": "Maarschalk Drukduim",
    R + "deel.4.onder": "de laatste deur",
    R + "halte.2": "Het valhek gaat omhoog! De Persvloer: tel de KNARSEN, en ruil de kristallen voor kandij.",
    R + "halte.3": "Het valhek gaat omhoog! Kwark rent met de brief de buizenpost in. Spring hem achterna, in de grote buis.",
    R + "halte.4": "Kwark geeft zich over. De brief valt de valbuis in, naar beneden. Spring erachteraan: naar de laatste zaal.",
    R + "start.groep": "De Pers start! Met z'n %s. Leg een kussen onder de pers, dan pas draaien aan de ventielen.",
    R + "start.solo": "De Pers start! Helemaal alleen (%s). Knus heeft voor jou ook een sjaal gebreid. De pers wacht wat langer, uit beleefdheid.",
    R + "start.tel": "Blijf op het kussen staan... (%s op het kussen)",
    R + "start.bouwt": "De Pers wordt nog even in elkaar gezet. Een paar tellen geduld.",
    R + "open": "De raid De Grote Pers is voor je open (aanbevolen lv 90, 1-10 spelers). Verzetsheraut Fluister wacht op de kade van de Pers.",
    R + "toegang.dicht": "(fluistert) De Pers is nog dicht. Eerst moet je weten waar je heen gaat. Sluip eerst eens naar binnen.",
    R + "party.niet_open": "Niet iedereen in je party heeft deze raid al open (eerst 'Onder de duim').",
    R + "rij.erin": "De Pers is bezet door een andere groep. Jullie staan in de rij: plek %s. Op het kussen van Hendel wachten is ook goed.",
    R + "rij.beurt": "Jullie zijn aan de beurt! Kom binnen een minuut naar de kade van de Pers.",
    R + "wacht.vrij": "De Pers staat klaar: ga met 1-10 spelers 3 tellen op het grote kussen staan.",
    R + "wacht.plek": "Jullie staan in de rij: plek %s (de groep binnen is in deel %s).",
    R + "wacht.bezet": "Bezet: een groep van %s is in deel %s (%s groep(en) in de rij). Op het kussen kom je in de rij.",
    R + "verlaat.knop": "[Uit de raid stappen]",
    R + "verlaat.niet": "Je bent niet in de raid.",
    R + "verlaten": "Je bent uit de raid gestapt. Je groep is nog binnen? Ga weer 3 tellen op het kussen staan, dan ga je terug.",
    R + "voorbij": "De raid is voorbij: je staat weer op de kade.",
    R + "vrij": "De Grote Pers staat weer vrij.",
    R + "wipe": "Plat!",
    R + "wipe.onder": "Plat. Maar zacht plat. Nog een keer, ik fluister je moed in.",
    R + "wipe.verslag": "Kwark schreef het op: 'Indringers: %s. Aantal keer platgedrukt: veel.'",
    R + "klaar.chat": "De Pers staat stil! Tijd %s, opnieuw begonnen: %s keer. Je kist staat in de zaal; de lichtzuil in het midden brengt je naar buiten.",
    R + "vahoegje": "Uit de stilgevallen Pers stroomt de vads terug de berg in. Vahoegje hapt, boert een roze wolkje en is weer een maat groter. Hij kan nu bijna op je schouder. Bijna.",
    R + "enrage": "De Grote Pers zakt!",
    R + "enrage.onder": "Nog even volhouden",
    R + "iemand": "Iemand",
    # the cushions
    R + "kussen.uitleg": "Je draagt een groot kussen van Knus. Rechtermuisknop = neerleggen, waar je kijkt. Een pers kan niks oppakken: het kussen blijft liggen. Na 20 tellen mag je er weer een pakken uit een kussenmand.",
    R + "kussen.al": "Je hebt al een kussen.",
    R + "kussen.wacht": "Nog %s tellen, dan mag je een nieuw kussen pakken.",
    R + "kussen.vol": "Je tas is vol: maak een plekje vrij voor het kussen.",
    R + "kussen.gepakt": "Een kussen van Knus. Zacht.",
    # part 1
    R + "gracht.start": "(fluistert) Een kussen onder de pers. Dan pas draaien. Niet andersom.",
    R + "gracht.boem": "BOEM! De Duim kwam omlaag.",
    R + "gracht.terug": "De vloer schudt: het ventiel draait terug!",
    R + "gracht.pfoef": "PFOEF",
    R + "gracht.pfoef.onder": "De Duim hangt op het kussen. Snel, de ventielen!",
    R + "gracht.al": "Dit ventiel is al dicht.",
    R + "gracht.draait": "Vasthouden... %s%%",
    R + "gracht.dicht": "Ventiel dicht! (%s/%s)",
    R + "gracht.klaar": "KNARS. Pardon. Ze zijn binnen. KNARS.",
    # part 2
    R + "knarsbeen.immuun": "Knarsbeen staat te hoog. Ruil kristallen op de band voor kandij: dan moet hij naar beneden komen kijken.",
    R + "knarsbeen.knars.1": "KNARS.",
    R + "knarsbeen.knars.2": "KNARS. KNARS.",
    R + "knarsbeen.knars.3": "KNARS. KNARS. KNARS.",
    R + "knarsbeen.zeg.vast": "KNARS. Hij zit vast? Hij zit nooit vast. Ik kom even kijken. KNARS.",
    R + "knarsbeen.beneden": "Knarsbeen komt kijken!",
    R + "knarsbeen.beneden.onder": "Nu is hij te raken",
    R + "knarsbeen.zeg.au.0": "Au! Mijn knie! Ik ga weer naar boven. KNARS.",
    R + "knarsbeen.zeg.au.1": "KNARS. Pardon. Dat was mijn andere knie.",
    R + "knarsbeen.zeg.au.2": "Ik bedien de Pers al veertig jaar. Hij mij ook.",
    R + "knarsbeen.zeg.terug": "Het is kandij. Wie doet er nou kandij in een Pers? KNARS. Terug naar mijn hendels.",
    R + "knarsbeen.zeg.fase2": "KNARS. Pardon. Dat was mijn knie. KNARS. Dat ook.",
    R + "knarsbeen.zeg.fase3": "Mijn knieen. Mijn knieen doen nu allebei mee.",
    R + "knarsbeen.zeg.einde": "*gaat zitten* Mag ik even? Veertig jaar staan. Dat is lang.",
    R + "knarsbeen.oliekan": "%s geeft Knarsbeen een oliekannetje. Hij smeert zijn knieen. 'Ze knarsen... van plezier.'",
    R + "kandij.gepakt": "Je pakt %s kandij uit de krat. Er staat op: 'Met dank, de mijnwerkers.'",
    R + "kandij.leeg": "Je hebt geen kandij. Pak wat uit een krat naast de banden.",
    R + "kandij.gewisseld": "Kristal geruild voor kandij! (%s/%s)",
    # part 3
    R + "buis.vlucht": "Hij is de brief! Ik bedoel: ik heb de brief! Niet achter mij aan komen, het is post!",
    R + "buis.fwoep": "FWOEP! Kijk waar je heen wilt, niet waar je bent.",
    R + "buis.val": "De valbuis in! FWOEP, naar beneden.",
    R + "buis.links": "Wissel: links!",
    R + "buis.rechts": "Wissel: rechts!",
    R + "buis.afgekeurd": "AFGEKEURD! Terug naar de laatste wissel.",
    R + "buis.zegel": "Postzegel! (%s)",
    R + "buis.ster": "Aangekomen in De Postkamer, met %s postzegels: een ster voor de verzameling!",
    R + "buis.aan": "Aangekomen in De Postkamer (%s postzegels).",
    R + "kwark.immuun": "Ik ben klerk! Niet slaan, ik heb een bril! Trek liever aan de noodremmen.",
    R + "kwark.al": "Deze noodrem is al getrokken.",
    R + "kwark.trekt": "Trekken... %s%%",
    R + "kwark.rem": "Noodrem getrokken! (%s/%s)",
    R + "kwark.zeg.rem.0": "Niet aan de noodrem! Daar is een formulier voor!",
    R + "kwark.zeg.rem.1": "Twee noodremmen? Dat is een noodrem te veel. Dat schrijf ik op.",
    R + "kwark.zeg.rem.2": "Drie! Heer zegt... punt. Heer zegt niks meer.",
    R + "kwark.haast": "De Duim zakt!",
    R + "kwark.haast.onder": "Trek aan de noodremmen",
    R + "kwark.zeg.0": "Heer zegt... (schrijft) ...punt. Heer zegt... punt. Heer, u zegt veel punten.",
    R + "kwark.zeg.1": "Ik voer de Maarschalk met een lange lepel. Hij zegt nooit dank je. Hij knikt. Dat is genoeg.",
    R + "kwark.zeg.2": "Dit is de Postkamer. Hier wordt post gesorteerd. Niet u. U bent geen post.",
    R + "kwark.zeg.3": "Stempelaars! Stempel ze! AFGEKEURD, allemaal!",
    R + "kwark.zeg.4": "Als de Duim zakt, zak ik ook. Daar heb ik geen formulier voor.",
    R + "kwark.zeg.over": "Ik geef me over! Schriftelijk! Wilt u een doorslag?",
    R + "kwark.brief": "Kwark steekt een wit vlaggetje op. De brief vliegt uit zijn handen, de buis in, naar beneden. Op de envelop staat: BRIE. LIEGT.",
    # part 4
    R + "drukduim.zeg.zacht": "...Zacht.",
    R + "drukduim.zit": "Drukduim gaat zitten!",
    R + "drukduim.zit.onder": "Zacht: nu dubbele schade",
    R + "drukduim.zeg.op": "Ik. Sta. Weer. Op.",
    R + "drukduim.plat": "Plat!",
    R + "drukduim.plat.onder": "De Grote Pers raakt de vloer",
    R + "drukduim.zeg.fase2": "Twee. Nullen. Ik heb. Nog nooit. Twee. Nullen. Gehad.",
    R + "drukduim.fase2": "Twee. Nullen.",
    R + "drukduim.fase2.onder": "Beide duimen: goud is links, blauw is rechts",
    R + "drukduim.zeg.fase3": "De. Grote. Pers.",
    R + "drukduim.fase3": "De Grote Pers",
    R + "drukduim.fase3.onder": "Het plafond komt omlaag: kussens houden hem op",
    R + "drukduim.zeg.kan_niet": "Ik. Kan. Niet. ...Meer.",
    # loot
    R + "loot.keizersring": "Je krijgt de Keizersring van de Duim! (%s van de 4 Keizersringen)",
    R + "loot.vingerhoedje": "%s vond een Vingerhoedje in De Grote Pers! (zeldzame hoed)",
    R + "loot.duimafdrukjes": "%s laat voortaan Duimafdrukjes achter! (zeldzaam spoor)",
    # the herald and the waiting room
    R + "heraut.1": "(fluistert) Welkom bij De Grote Pers. Een tot tien. Vier delen. Niet hard roepen. Ik weet het, het is een raid. Toch niet hard roepen.",
    R + "heraut.2": "(fluistert) Eerst de gracht en de brug. Dan de persvloer en Knarsbeen. Dan de buizenpost. Dan de Duim. Let op zijn woorden: hij zegt wat hij doet. Bij de punt komt het.",
    R + "heraut.3": "(fluistert) Ga op het kussen op de kade staan, 3 tellen. Alleen mag ook. Knus heeft voor iedereen een sjaal gebreid. Ook voor wie alleen gaat.",
    R + "hendel": "Wachtmeester Hendel: Op het kussen staan. Ik heb het zelf neergelegd. Het eerste wat ik ooit niet platdrukte.",
    R + "bord.titel": "De Grote Pers",
    R + "bord.1": "Raid, 1-10 spelers: 3 tellen op het kussen staan",
    R + "volg.titel": "De Grote Pers (raid)",
    R + "volg.wat": "Ga met 1-10 spelers 3 tellen op het grote kussen op de kade staan",
    R + "volg.waar": "De kade van De Grote Pers",
    R + "volg.extra": "Fluister wacht er. Alleen mag ook.",
    # the HUD
    R + "hud.voorbeeld": "De Grote Pers (raid)",
    R + "hud.klaar": "De Pers staat stil!",
    R + "hud.deel": "Deel %s: %s",
    R + "hud.rust": "rust",
    R + "hud.klok": "Gevecht %s",
    R + "hud.wipes": "Plat: %s  Tijd: %s  (%s)",
    R + "hud.kussen.ja": "Kussen: bij je",
    R + "hud.kussen.nee": "Kussen: pak er een uit een mand",
    R + "hud.draagt": "Kandij in je armen: %s",
    R + "hud.weg": "weg",
    R + "hud.flauw": "flauw",
    R + "hud.buiten": "buiten",
    R + "hud.ventielen": "Ventielen %s%%",
    R + "hud.hangt": "Duim hangt %s%%",
    R + "hud.pers": "Duim komt %s%%",
    R + "hud.kandij": "Kandij %s%%",
    R + "hud.beneden": "Knarsbeen beneden %s%%",
    R + "hud.remmen": "Noodremmen %s%%",
    R + "hud.duim3": "Derde Duim zakt %s%%",
    R + "hud.zacht": "Zacht %s%%",
    R + "hud.plafond": "Ruimte onder de Pers %s%%",
}
TIPS = {
    "knarsbeen": "Raid-tip: tel de KNARSEN. Een = links, twee = rechts, drie = alles (roze tegel of naast een kussen). Ruil kristallen op de band voor kandij.",
    "kwark": "Raid-tip: Kwark kun je niet slaan. Houd de drie noodremmen vast (rechtermuisknop) voor de Duim de vloer raakt.",
    "drukduim": "Raid-tip: luister naar de punten. Hij zegt wat hij doet, een woord per tel. Leg je kussen waar je straks moet staan.",
    "persknecht": "Een Persknecht: 'Halt. Bent u. Grauw?'",
}
RAID_TIP = "Raid: iedereen doet schade, rollen zijn vrij. Flauwgevallen? Je wordt wakker bij het begin van dit deel. Wordt iedereen platgedrukt, dan begint het deel opnieuw."
FASES = {"knarsbeen": {2: "Twee knieen", 3: "Alle knieen"}, "drukduim": {2: "Twee. Nullen.", 3: "De Grote Pers"}}
KNECHT_ZEG = ["Ik druk alleen. Ik heb het nooit anders geleerd.", "Halt. Bent u. Grauw?", "Dit komt in het rapport!", "Ik ga een kussen halen. Voor mezelf."]
SET = {"persvilt_helm": ("hoofd", "Persvilten helm"),
       "persvilt_jas": ("borst", "Persvilten jas"),
       "persvilt_broek": ("benen", "Persvilten broek"),
       "persvilt_klompen": ("voeten", "Persvilten klompen")}
SET_EFFECT = "Persvilt-set: 2 stuks = +24 Verdediging en +240 Vads; 4 stuks = Schade tegen bazen +10%"
SET_FL = {"persvilt_helm": "Een vingerhoed met een voering. Zit zacht. Drukt niet.", "persvilt_jas": "Vilt en ijzer, met een duimafdruk als embleem.",
          "persvilt_broek": "Platgedrukt, en toch warm.", "persvilt_klompen": "Ze laten kleine duimafdrukjes achter. Niet altijd."}
NPC = {
    "vadsrijk.npc.naam.zone10_fluister": "Verzetsheraut Fluister",
    "vadsrijk.npc.plek.npc.zone10_fluister": "op de kade van De Grote Pers",
    "vadsrijk.npc.praat.zone10_fluister.1": "(fluistert) Hoera. Ik weet het, het klinkt niet zo. Het is wel gemeend.",
    "vadsrijk.npc.praat.zone10_fluister.2": "(fluistert) Ik praat zacht. Dat moet hier. Anders hoort hij het.",
    "vadsrijk.npc.praat.zone10_fluister.3": "(fluistert) De raid blijft altijd te doen. Oefenen met een Pers die meedoet.",
    "vadsrijk.npc.naam.zone10_hendel": "Wachtmeester Hendel",
    "vadsrijk.npc.plek.npc.zone10_hendel": "op de kade van De Grote Pers",
    "vadsrijk.npc.praat.zone10_hendel.1": "Op het kussen staan. Ik heb het zelf neergelegd. Het eerste wat ik ooit niet platdrukte.",
    "vadsrijk.npc.praat.zone10_hendel.2": "Ik was Persknecht. Veertig jaar drukken. Nu wacht ik. Wachten is ook werk, maar zachter.",
    "vadsrijk.npc.praat.zone10_hendel.3": "Bezet? Dan sta je in de rij. Ik let op het kussen.",
    "vadsrijk.npc.optie.rol.zone10raid_heraut": "Hoe werkt De Grote Pers?",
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
    for i, nl in enumerate(PERSKNECHTEN):
        t[R + f"persknecht.{i}"] = nl
    for i, nl in enumerate(KNECHT_ZEG):
        t[R + f"persknecht.zeg.{i}"] = nl
    for b, tip in TIPS.items():
        t[R + "tip." + b] = tip
        t[f"vadsrijk.z3bazen.tip.{b}"] = RAID_TIP
    for b, f in FASES.items():
        for n, regel in f.items():
            t[f"vadsrijk.kern.beleving.fase.vr_zone10_raid_baas_{b}.{n}"] = f"Fase {n}: {regel}"
    for zin, woorden in WOORDEN.items():
        for i, wd in enumerate(woorden):
            t[R + f"drukduim.woord.{zin}.{i}"] = wd
    for i, wd in enumerate(TELLEN):
        t[R + f"drukduim.tel.{i + 1}"] = wd
    for k, (_slot, nl) in SET.items():
        t[f"item.guhs.vr_zone10_raid_{k}"] = nl
        t[f"vadsrijk.loot.zone10_raid_{k}"] = nl
        t[f"vadsrijk.loot.zone10_raid_{k}.flavour.0"] = f"\"{SET_FL[k]}\""
        t[f"vadsrijk.bazen.effect.zone10_raid_{k}"] = SET_EFFECT
    t["item.guhs.vr_zone10_raid_keizersring"] = "Keizersring van de Duim"
    t["item.guhs.vr_zone10_raid_keizersring.uitleg.1"] = "Driehonderd jaar zat hij vast. Soep maakt alles los."
    t["item.guhs.vr_zone10_raid_keizersring.uitleg.2"] = "Een van de vier Keizersringen. Hij past in het grote slot van De Grenspoort."
    t["item.guhs.vr_zone10_raid_kussen"] = "Kussen van Knus"
    t["vadsrijk.uhud.deel.zone10raid"] = "Raid van De Holle Berg"
    t["gui.guhs.titels.naam.vr_duimbreed"] = "Duimbreed"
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
    print(f"vadsrijk_zone10_raid: {n} models, {len(t)} texts")


if __name__ == "__main__":
    _direct()
