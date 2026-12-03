"""
Zone 10 De Holle Berg, slice kerker (Java: feature/vadsrijk/zone10/kerker: De Diepe Mijn): Knipperlicht, De Stutreus, Het Diepste Gat,
Mijnkoning Kiezelbaard, the rides, the pumps.
  * the models and textures are made by tools/vadsrijk/zone10/kerker/modellen.py and are NOT touched here;
  * the blocks of the mine by tools/vadsrijk/zone10/kerker/diepemijn.py (template + PL/kerker.json);
  * this module: the animations on their bones (+ the generic vfx_* moves: GeckoLib crashes the client on a missing triggered animation),
    the icons of the three loan items, all texts (Dutch; en_us the same Dutch; own prefix vadsrijk.zone10kerker., never a long dash).

Standalone (from the project root): PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_zone10_kerker.py
"""
import json
import os
import sys

try:
    from features import vadsrijk_wezens as vw
    from features import vadsrijk_t_vfx as tvfx
    from features.vadsrijk_economie import Doek
except ImportError:                                   # (run as a script from the project root)
    sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
    from features import vadsrijk_wezens as vw
    from features import vadsrijk_t_vfx as tvfx
    from features.vadsrijk_economie import Doek

from vadsrijk import geckodraai

kf, anim, anim_bestand = vw.kf, vw.anim, vw.anim_bestand
K = "vadsrijk.zone10kerker."
SUB = "vadsrijk/zone10/kerker"


# ==================================================================================================================== animations
def rot(*paren):
    return {"rotation": kf(paren)}


def pos(*paren):
    return {"position": kf(paren)}


def schaal(*paren):
    return {"scale": kf(paren)}


def eenmalig(t, bones):
    return anim(t, bones, loop=False)


def zweef(b, t, hoog, stappen=8):
    import math
    return {b: {"position": kf([(round(t * i / stappen, 4), [0, math.sin(i / stappen * 2 * math.pi) * hoog, 0]) for i in range(stappen + 1)])}}


def slinger(b, t, hoek, as_=0, stappen=8):
    import math
    return {b: {"rotation": kf([(round(t * i / stappen, 4), [math.sin(i / stappen * 2 * math.pi) * hoek if j == as_ else 0 for j in range(3)])
                                for i in range(stappen + 1)])}}


def samen(*ds):
    uit = {}
    for d in ds:
        for b, k in d.items():
            uit.setdefault(b, {}).update(k)
    return uit


def a_knipperlicht():
    flak = schaal((0, (1, 1, 1)), (.1, (.7, .6, .7)), (.2, (1.1, 1.2, 1.1)), (.3, (.8, .7, .8)), (.5, (1, 1, 1)))
    return {
        "idle": anim(2.4, samen(zweef("body", 2.4, 1.2), slinger("ring", 2.4, 10, 2), {"vlam": schaal((0, (1, 1, 1)), (1.2, (1.1, 1.15, 1.1)), (2.4, (1, 1, 1)))})),
        "walk": anim(1.2, samen(zweef("body", 1.2, 1.6), slinger("body", 1.2, 6, 2))),
        "aanval": eenmalig(.6, {"body": rot((0, (0, 0, 0)), (.25, (-25, 0, 0)), (.4, (15, 0, 0)), (.6, (0, 0, 0)))}),
        "blaas": eenmalig(1.5, {"kap": rot((0, (0, 0, 0)), (.6, (-20, 0, 0)), (1.1, (10, 0, 0)), (1.5, (0, 0, 0))),
                                "glas": schaal((0, (1, 1, 1)), (.6, (1.15, 1.05, 1.15)), (1.1, (.9, 1, .9)), (1.5, (1, 1, 1)))}),
        "knipper": eenmalig(.5, {"vlam": flak}),
        "splits": eenmalig(1.0, {"body": schaal((0, (1, 1, 1)), (.5, (.3, .3, .3)), (1.0, (.05, .05, .05)))}),
        "flakker": anim(.5, {"vlam": flak}),
        "hang": eenmalig(.8, {"ring": rot((0, (0, 0, 0)), (.4, (0, 180, 0)), (.8, (0, 360, 0))), "vlam": schaal((0, (1, 1, 1)), (.4, (1.4, 1.5, 1.4)), (.8, (1, 1, 1)))}),
    }


def a_stutreus():
    return {
        "idle": anim(3.0, samen(slinger("romp", 3.0, 1.5, 2), slinger("hoofd", 3.0, 4, 1))),
        "walk": anim(1.6, samen(slinger("been_l", 1.6, 20), slinger("been_r", 1.6, -20), slinger("romp", 1.6, 3, 2))),
        "aanval": eenmalig(.8, {"arm_r": rot((0, (0, 0, 0)), (.3, (0, 0, -60)), (.5, (0, 0, 20)), (.8, (0, 0, 0)))}),
        "trap": eenmalig(1.4, {"been_r": rot((0, (0, 0, 0)), (.8, (40, 0, 0)), (1.0, (-70, 0, 0)), (1.4, (0, 0, 0))),
                               "body": rot((0, (0, 0, 0)), (1.0, (-6, 0, 0)), (1.4, (0, 0, 0)))}),
        "zwaai": eenmalig(1.6, {"arm_l": rot((0, (0, 0, 0)), (.9, (0, 0, -30)), (1.2, (0, 0, 120)), (1.6, (0, 0, 0))),
                                "romp": rot((0, (0, 0, 0)), (1.2, (0, -25, 0)), (1.6, (0, 0, 0)))}),
        "los": eenmalig(1.2, {"arm_l": rot((0, (0, 0, 0)), (.4, (0, 0, 150)), (1.2, (0, 0, 0))), "arm_r": rot((0, (0, 0, 0)), (.4, (0, 0, -150)), (1.2, (0, 0, 0))),
                              "balk": pos((0, (0, 0, 0)), (.4, (0, -8, 0)), (1.2, (0, 0, 0)))}),
        "stamp": eenmalig(1.6, {"body": pos((0, (0, 0, 0)), (.8, (0, 6, 0)), (1.0, (0, -4, 0)), (1.6, (0, 0, 0))),
                                "been_l": rot((0, (0, 0, 0)), (.8, (30, 0, 0)), (1.0, (0, 0, 0)))}),
        "knie": anim(2.0, {"body": pos((0, (0, -16, 0)), (2.0, (0, -16, 0))), "been_l": rot((0, (-80, 0, 0)), (2.0, (-80, 0, 0))),
                           "been_r": rot((0, (-80, 0, 0)), (2.0, (-80, 0, 0))), "hoofd": rot((0, (20, 0, 0)), (1.0, (24, 0, 0)), (2.0, (20, 0, 0)))}, loop="hold"),
    }


def a_diepste_gat():
    return {
        "idle": anim(3.0, {"tanden": rot((0, (0, 0, 0)), (3.0, (0, 30, 0))), "mond": schaal((0, (1, 1, 1)), (1.5, (1.04, 1, 1.04)), (3.0, (1, 1, 1)))}),
        "walk": anim(3.0, {"tanden": rot((0, (0, 0, 0)), (3.0, (0, 30, 0)))}),
        "aanval": eenmalig(.6, {"tanden": schaal((0, (1, 1, 1)), (.3, (.85, 1.3, .85)), (.6, (1, 1, 1)))}),
        "klop": eenmalig(1.3, {"mond": schaal((0, (1, 1, 1)), (.4, (1.12, 1, 1.12)), (.6, (.94, 1, .94)), (1.3, (1, 1, 1))),
                               "tanden": pos((0, (0, 0, 0)), (.5, (0, 2, 0)), (.7, (0, 0, 0)))}),
        "spuug": eenmalig(1.2, {"tanden": pos((0, (0, 0, 0)), (.6, (0, 5, 0)), (1.2, (0, 0, 0)))}),
        "zuig": anim(1.0, {"tanden": rot((0, (0, 0, 0)), (1.0, (0, 90, 0))), "mond": schaal((0, (1, 1, 1)), (.5, (.92, 1, .92)), (1.0, (1, 1, 1)))}),
        "dicht": eenmalig(1.0, {"tanden": schaal((0, (1, 1, 1)), (.4, (.6, 1.2, .6)), (1.0, (1, 1, 1)))}),
        "hap": eenmalig(.8, {"tanden": schaal((0, (1, 1, 1)), (.2, (.7, 1.4, .7)), (.4, (1.1, .9, 1.1)), (.8, (1, 1, 1)))}),
    }


def a_object(bones):
    b = "body"
    t = {b: schaal((0, (1, 1, 1)), (.1, (1.2, .8, 1.2)), (.3, (.95, 1.08, .95)), (.5, (1, 1, 1)))}
    idle = {b: pos((0, (0, 0, 0)), (1, (0, .6, 0)), (2, (0, 0, 0)))}
    uit = {"idle": anim(2.0, idle), **{n: eenmalig(.5, t) for n in ("open", "klop", "schiet", "pomp", "grijp")}}
    if "hendel" in bones:
        uit["pomp"] = eenmalig(.5, {"hendel": rot((0, (0, 0, 0)), (.25, (40, 0, 0)), (.5, (0, 0, 0)))})
    return uit


def a_stil(bones):
    st = {"body": pos((0, (0, 0, 0)), (2, (0, 0, 0)))}
    return {"idle": anim(2.0, st), **{n: eenmalig(.5, st) for n in ("open", "klop", "schiet", "pomp", "grijp")}}


def a_kiezelbaard(bones):
    return {
        "idle": anim(3.0, samen(slinger("body", 3.0, 2, 0), slinger("hoofd", 3.0, 3, 1))),
        "open": eenmalig(1.0, {"hoofd": rot((0, (0, 0, 0)), (.5, (-20, 0, 0)), (1.0, (0, 0, 0)))}),
        "klop": eenmalig(.6, {"arm_r": rot((0, (0, 0, 0)), (.25, (-80, 0, 0)), (.4, (20, 0, 0)), (.6, (0, 0, 0)))}),
        "schiet": eenmalig(.5, {"body": rot((0, (0, 0, 0)), (.5, (0, 0, 0)))}),
        "pomp": eenmalig(.5, {"body": rot((0, (0, 0, 0)), (.5, (0, 0, 0)))}),
        "grijp": eenmalig(.8, {"arm_l": rot((0, (0, 0, 0)), (.4, (-70, 0, 0)), (.8, (0, 0, 0)))}),
    }


def a_rit(bones):
    return {"idle": anim(1.0, {})}


BAZEN_ANIMS = {"vr_zone10_kerker_baas_knipperlicht": a_knipperlicht, "vr_zone10_kerker_baas_stutreus": a_stutreus,
               "vr_zone10_kerker_baas_diepste_gat": a_diepste_gat}
NODIG = {"vr_zone10_kerker_baas_knipperlicht": ["idle", "walk", "aanval", "blaas", "knipper", "splits", "flakker", "hang"],
         "vr_zone10_kerker_baas_stutreus": ["idle", "walk", "aanval", "trap", "zwaai", "los", "stamp", "knie"],
         "vr_zone10_kerker_baas_diepste_gat": ["idle", "walk", "aanval", "klop", "spuug", "zuig", "dicht", "hap"]}
OBJECTEN = {"vr_zone10_kerker_dwaallicht": a_object, "vr_zone10_kerker_lamphaak": a_object, "vr_zone10_kerker_scheur": a_stil, "vr_zone10_kerker_ader": a_stil,
            "vr_zone10_kerker_kar": a_stil, "vr_zone10_kerker_pomp": a_object, "vr_zone10_kerker_wortels": a_stil,
            "vr_zone10_kerker_kiezelbaard_knielt": a_kiezelbaard, "vr_zone10_kerker_lorrie": a_rit, "vr_zone10_kerker_emmer": a_rit, "vr_zone10_kerker_kooi": a_rit}


def _geo(a, mid):
    with open(os.path.join(a, "geckolib", "models", "entity", mid + ".geo.json"), encoding="utf-8") as f:
        return json.load(f)["minecraft:geometry"][0]["bones"]


def animaties(a, w):
    n = 0
    for mid, f in list(BAZEN_ANIMS.items()) + list(OBJECTEN.items()):
        geo = _geo(a, mid)
        bones = {b["name"] for b in geo}
        an = f() if mid in BAZEN_ANIMS else f(bones)
        for naam, x in an.items():
            for b in x["bones"]:
                assert b in bones, f"{mid}: anim {naam} moves unknown bone {b}"
        for naam in NODIG.get(mid, ["idle"]):
            assert naam in an, f"{mid}: missing anim {naam}"
        an = dict(an)
        if mid in BAZEN_ANIMS:
            an.update(tvfx.generiek(bones))
        an = geckodraai.anims(an, geo)
        w(os.path.join(a, "geckolib", "animations", "entity", mid + ".animation.json"), anim_bestand(an))
        n += 1
    return n


# ==================================================================================================================== items
def _lamp():
    d = Doek()
    d.rect(6, 1, 9, 2, (120, 120, 128))
    d.rect(5, 3, 10, 4, (186, 112, 66))
    d.rect(5, 5, 10, 11, (250, 226, 150))
    d.rect(7, 7, 8, 9, (255, 250, 220))
    d.rect(5, 5, 5, 11, (186, 112, 66))
    d.rect(10, 5, 10, 11, (186, 112, 66))
    d.rect(4, 12, 11, 13, (186, 112, 66))
    d.schaduw()
    return d.rand()


def _stut():
    d = Doek()
    d.lijn(3, 13, 12, 2, (150, 104, 66), dik=3)
    d.lijn(3, 13, 12, 2, (176, 128, 82), dik=1)
    d.schaduw()
    return d.rand()


def _soep():
    d = Doek()
    d.disc(8, 9, 5.5, (150, 104, 70))
    d.disc(8, 8, 4.2, (230, 170, 80))
    d.disc(6.5, 7.5, 1, (120, 180, 90))
    d.disc(9.5, 8.5, 1, (220, 110, 70))
    d.rect(5, 2, 5, 4, (230, 230, 240))
    d.rect(10, 1, 10, 3, (230, 230, 240))
    d.schaduw()
    return d.rand()


ITEMS = {"vr_zone10_kerker_lamp": ("lamp", _lamp), "vr_zone10_kerker_stut": ("stut", _stut), "vr_zone10_kerker_soep": ("soep", _soep)}


def items(a, w):
    for iid, (t, icoon) in ITEMS.items():
        pad = os.path.join(a, "textures", "item", *SUB.split("/"), t + ".png")
        os.makedirs(os.path.dirname(pad), exist_ok=True)
        icoon().png(pad)
        w(os.path.join(a, "items", iid + ".json"), {"model": {"type": "minecraft:model", "model": "guhs:item/" + iid}})
        w(os.path.join(a, "models", "item", iid + ".json"), {"parent": "minecraft:item/generated", "textures": {"layer0": "guhs:item/" + SUB + "/" + t}})


# ==================================================================================================================== texts
BAZEN = {
    # id: (name, subtitle, tip, {phase: line}, op, wipe)
    "knipperlicht": ("Knipperlicht", "Bang in het donker, dus at hij al het licht",
                     "Hij blaast de koperen lampen uit. Steek ze weer aan: houd rechtsklik 2 tellen op een lamp, met jouw lamp in je hand. Bij een brandende lamp "
                     "voelt hij je dubbel; in het donker slaat hij harder. Drie lichtjes? Alleen de echte knippert op het werklied: kort, kort, kort, lang. "
                     "Is hij leeg, hang dan je lamp aan zijn haak (rechtsklik).",
                     {2: "Drie lichtjes. Eentje is echt.", 3: "Leeg. Helemaal leeg."},
                     "(knipper) Lamp... van mij... ALLES van mij... (knipper, knipper)",
                     "Donker. Maar gezellig donker. Nog een keer, met een lamp."),
    "stutreus": ("De Stutreus", "Hij houdt het plafond. Al negenhonderd jaar",
                 "Laat hij een arm los, dan zakt het plafond en gloeien er scheuren op de grond. Pak een stut van de stapel en houd rechtsklik 2 tellen op een "
                 "gloeiende scheur: een gestutte scheur valt niet meer. Rode ring: spring eroverheen. Op zijn knieen? Zet de laatste vier stutten in het midden.",
                 {2: "Twee armen los.", 3: "Moe. Heel moe."},
                 "Niet... duwen. Ik... hou... het.",
                 "Plafond is gezakt. Een beetje. Het staat jullie goed, stof."),
    "diepste_gat": ("Het Diepste Gat", "De honger van Koning Ikwil de Vierde",
                    "Zolang de grauwe aders in de wanden het voeden, voelt het je amper: hak de zwakke plekken door. Daarna zuigt het: duw de karren met puin over de "
                    "rails het gat in (loop achter de kar; met z'n tweeen gaat het snel). Trekt het iemand naar de rand? Knuffel hem terug: sluip naast hem.",
                    {2: "Honger.", 3: "Klein. Dicht. Bijna."},
                    "...nog... dieper...",
                    "Het gat heeft je even opgeslokt. Het spuugde je uit. Je smaakt naar soep. Nog een keer."),
}


def teksten():
    t = {}
    for b, (naam, onder, tip, fasen, op, wipe) in BAZEN.items():
        ent = "vr_zone10_kerker_baas_" + b
        t["entity.guhs." + ent] = naam
        t[K + "baas." + b] = naam
        t[K + "baas." + b + ".onder"] = onder
        t[K + "tip.baas_" + b] = tip
        t[K + "immuun." + b] = "Dat voelt hij niet. Nog niet."
        t[K + b + ".op"] = op
        t[K + "wipe." + b] = wipe
        for f, regel in fasen.items():
            t[f"vadsrijk.kern.beleving.fase.{ent}.{f}"] = f"Fase {f}: {regel}"
    t[K + "slaapt"] = "Hij hoort je niet. Hij luistert naar de mijn."
    for ent, naam in {"dwaallicht": "Dwaallichtje", "lamphaak": "Haak van Knipperlicht", "scheur": "Gloeiende scheur", "ader": "Grauwe ader",
                      "kar": "Kar met puin", "pomp": "Oude handpomp", "kiezelbaard": "Mijnkoning Kiezelbaard", "wortels": "Wortels van het Bergeshart",
                      "rit": "Mijnrit"}.items():
        t["entity.guhs.vr_zone10_kerker_" + ent] = naam
    t["item.guhs.vr_zone10_kerker_lamp"] = "Mijnlamp"
    t["item.guhs.vr_zone10_kerker_stut"] = "Stut"
    t["item.guhs.vr_zone10_kerker_soep"] = "Kom soep"
    t.update({
        # the door, Bikkel
        K + "naam": "De Diepe Mijn",
        K + "onder": "De verlaten mijn van Nogdieper, onder De Put",
        K + "open.1": "Oude Bikkel neuriet het werklied. Een, twee, hak.",
        K + "open.2": "Het gekerfde gezicht op het deurtje van Schacht Nul doet zijn ogen open. Het kijkt naar jou.",
        K + "open.3": "Schacht Nul is open. Neem vrienden mee. Neem een lamp mee. Neem soep mee.",
        K + "dicht": "Een deurtje met een gekerfd gezicht. Het slaapt. Misschien weet Oude Bikkel er meer van.",
        K + "binnen": "Het ruikt naar lampolie en oude soep. Ergens heel diep zingt iemand niet.",
        K + "start": "De Diepe Mijn. Pak een lamp van het rek en stap in de grote lorrie.",
        K + "venster.route": "De weg naar beneden",
        K + "venster.route.uitleg": "De Lampenkamer, de Lorrietrechter, De Donkere Zaal, De Stuttengang, De Steunzaal, De Natte Gang met de emmerlift, Het Diepste Gat. "
                                    "Een checkpoint na elke baas. Alleen kan, samen is gezelliger.",
        K + "venster.set": "Kerkerset Mijnkoning (koperen helm met kristallamp, schort, wanten, laarzen)",
        K + "venster.geheim": "Achter de troon van de mijnkoning ligt iets uit de oudste boeken.",
        K + "leen.vol": "Je tas is vol. Maak een plekje vrij.",
        # 1 De Lampenkamer
        K + "lamp.pak": "Je pakt een lamp van de haak. Hij is nog warm.",
        K + "lamp.al": "Je hebt al een lamp.",
        K + "lamp.niet": "De lampen blijven hangen. Wie gaat, neemt er een mee.",
        K + "lamp.hand": "Neem je lamp in je hand en houd rechtsklik op de lamp aan de muur.",
        K + "brief.1": "Een briefje, met roet geschreven:",
        K + "brief.2": "\"Lampen terughangen als je weggaat. Wij gaan weg. Wij hangen ze terug.\"",
        K + "brief.3": "\"Kiezelbaard zegt: neem er een mee. Hij blijft.\"",
        K + "lorrie.wacht": "In de lorrie: %s van %s. Wacht op iedereen.",
        K + "lorrie.gaat": "Iedereen erin. Houd je vast!",
        K + "rit.trechter": "De grote lorrie kiepert over de rand en draait omlaag.",
        K + "trechter.onder": "De lorrie piept tot stilstand. Verderop is het donker. Heel donker.",
        K + "deel.2": "De Donkere Zaal",
        K + "deel.2.onder": "Acht lampen. Nog wel.",
        # Knipperlicht
        K + "knipperlicht.aansteken": "Aansteken... %s/%s",
        K + "knipperlicht.aan": "De lamp brandt weer!",
        K + "knipperlicht.blaast": "Knipperlicht blaast een lamp uit.",
        K + "knipperlicht.motjes": "Lichtmotjes fladderen naar de lampen!",
        K + "knipperlicht.splits": "Hij valt uiteen in drie lichtjes!",
        K + "knipperlicht.splits.zin": "Welke... ben... ik...?",
        K + "knipperlicht.samen": "De lichtjes vliegen weer in elkaar.",
        K + "knipperlicht.samen.raak": "Raak! Het echte lichtje. Hij valt even stil.",
        K + "knipperlicht.flits": "Flits! Dat was de verkeerde.",
        K + "knipperlicht.immuun.leeg": "Hij is leeg. Hang je lamp aan zijn haak.",
        K + "knipperlicht.immuun.lichtjes": "Hij is nu drie lichtjes. Sla het echte.",
        K + "knipperlicht.leeg": "Knipperlicht is leeg",
        K + "knipperlicht.leeg.zin": "Alles... op... Nog steeds... donker...",
        K + "knipperlicht.haak": "Hang je lamp aan zijn haak (rechtsklik). Nodig: %s.",
        K + "knipperlicht.geen_lamp": "Je hebt geen lamp. Bij de ingang hangt er nog een.",
        K + "knipperlicht.gehangen": "Een lamp aan de haak: %s van %s.",
        K + "knipperlicht.blij": "(warm, geel) Ik was bang in het donker. Dus at ik al het licht. Toen was het nog donkerder. Dat is... niet slim.",
        K + "verder.1": "Knipperlicht hangt zich aan het plafond en schijnt de mijn aan. Het hek naar De Stuttengang gaat open.",
        # 3 De Stuttengang, De Stutreus
        K + "stut.pak": "Je pakt een stut van de stapel.",
        K + "stut.al": "Je hebt al een stut.",
        K + "stut.niet": "Oude stutten. Ze liggen hier al heel lang.",
        K + "stutreus.geen_stut": "Pak eerst een stut van de stapel.",
        K + "stutreus.zetten": "Stut zetten... %s/%s",
        K + "stutreus.gestut": "Gestut! Hier valt niets meer.",
        K + "stutreus.midden": "Een stut in het midden: %s van %s.",
        K + "stutreus.stamp": "Hij laat los en stampt!",
        K + "stutreus.los": "Allebei... los...!",
        K + "stutreus.moe": "De Stutreus is moe",
        K + "stutreus.moe.zin": "Mijn... knieen...",
        K + "stutreus.immuun": "Hij zit op zijn knieen. Zet de stutten in het midden.",
        K + "stutreus.blij": "Negenhonderd jaar heb ik het plafond vastgehouden. Mag ik even zitten? ...O. Ik zit al. En het plafond blijft hangen. Het kon het zelf.",
        K + "verder.2": "Het plafond blijft hangen. Het hek naar De Natte Gang gaat open.",
        # 4 De Natte Gang
        K + "pomp.nog_niet": "Een oude handpomp. Eerst verder komen.",
        K + "pomp.al": "Deze pomp is klaar.",
        K + "pomp.bezig": "Pompen... %s%%",
        K + "pomp.klaar": "Het water in de schacht zakt. Pompen klaar: %s van 3.",
        K + "pomp.alles": "De schacht is leeg! De emmer hangt klaar.",
        K + "emmer.wacht": "In de emmer: %s van %s. Wacht op iedereen.",
        K + "emmer.gaat": "De ketting rammelt. Omlaag!",
        K + "rit.emmer": "De emmer zakt de schacht in.",
        K + "emmer.onder": "Onderin is het stil. Heel stil. Iets ademt. Ver boven je gloeit de lava van de Kathedraal door het glas.",
        K + "deel.5": "Het Diepste Gat",
        K + "deel.5.onder": "Recht onder het hart",
        # Het Diepste Gat, Kiezelbaard
        K + "diepste_gat.ader": "Een ader doorgehakt: %s van %s. Het gat krimpt.",
        K + "diepste_gat.aders_weg": "Geen ader voedt het meer!",
        K + "diepste_gat.honger": "Het gat heeft honger",
        K + "diepste_gat.honger.zin": "...meer... MEER...",
        K + "diepste_gat.dicht": "De kar zit erin! Het gat is even dicht",
        K + "diepste_gat.klein": "Het gat is klein",
        K + "diepste_gat.gegrepen": "Het gat trekt aan je! Je vrienden kunnen je terugknuffelen.",
        K + "diepste_gat.grijp": "Het gat grijpt %s! Sluip naast hem om hem terug te trekken.",
        K + "diepste_gat.los.knuffel": "Teruggeknuffeld!",
        K + "diepste_gat.los.kiezelbaard": "Kiezelbaard trekt je terug aan je kraag.",
        K + "diepste_gat.los.rand": "Het gat hapte. Het spuugde je weer uit.",
        K + "diepste_gat.uitgespuugd": "In het gat staan? Het spuugt je uit.",
        K + "diepste_gat.laatste": "...nog... eentje?",
        K + "diepste_gat.blij": "(heel klein, heel ver) ...genoeg... (en dan: snurken)",
        K + "kiezelbaard.naam": "Mijnkoning Kiezelbaard",
        K + "kiezelbaard.luister": "Niet. Luisteren. Het zegt altijd hetzelfde.",
        K + "kiezelbaard.zucht": "(zucht) Eentje minder.",
        K + "kiezelbaard.hakt": "Mijn handen zijn vrij. Een, twee, hak.",
        K + "kiezelbaard.trek": "Kom hier. Daar zit niks voor jou.",
        K + "kiezelbaard.genoeg": "Nee. Genoeg.",
        K + "kiezelbaard.einde": "(hij legt zijn houweel neer) Ik hield het dicht. Dat is ook een soort graven. Andersom.",
        K + "kiezelbaard.soep_waar": "Soep? In de ketel bij mijn troon. Ik ruik hem al negenhonderd jaar.",
        K + "kiezelbaard.warm": "Ik ben warm. Ik was het vergeten, hoe dat voelt.",
        K + "kiezelbaard.dank.1": "Ik ben Kiezelbaard. Mijnkoning. Van wie er nog over zijn. Zijn er nog?",
        K + "kiezelbaard.dank.2": "In Dieptal? Ze zingen nog? Dan zingen ze mijn lied. Een, twee, hak. Dat heb ik bedacht.",
        K + "kiezelbaard.dank.3": "Het was eerst een slaapliedje. Maar je kunt niet hakken op een slaapliedje. Dus maakte ik hem sneller.",
        K + "kiezelbaard.dank.4": "Er kwam ooit een ridder van de Orde. Ze liet iets achter, achter mijn troon. Voor als er weer iemand komt. Er kwam niemand. Tot jij.",
        K + "kiezelbaard.ploeghuis": "Het grauw valt van zijn baard. Hij wordt warm bruin. Straks zit hij in het ploeghuis van Dieptal, naast Oude Bikkel.",
        K + "soep.pak": "Je schept een kom soep. Hij is nog warm. Hoe dan ook.",
        K + "soep.nog_niet": "Een ketel soep. Eerst het gat. Dan soep.",
        K + "archief.dicht": "Een blikken trommel in een nis. Hij zit vast. Eerst het gat.",
        K + "kaartje.al": "Het kaartje heb je al. Juffrouw Stoffer zal blij zijn.",
        K + "kaartje.titel": "Het kaartje uit de oudste boeken",
        K + "kaartje.onder": "Een bladzijde die eruit gescheurd was",
        K + "kaartje.1": "In de trommel, met een gelukssteentje als knop, ligt een bladzijde.",
        K + "kaartje.2": "Een kaartje met een grauwe vlek die vanaf de rand over het papier kruipt. In het midden een katje met een kroontje.",
        K + "kaartje.3": "Eronder, in een oud handschrift: \"Gezien in Nogdieper. Wie dit leest: graaf niet. Geef. Een ridder van de Orde, lang geleden.\"",
        K + "kaartje.4": "Juffrouw Stoffer zoekt hem al heel lang.",
        K + "klaar.titel": "De Diepe Mijn",
        K + "klaar.onder": "Het gat slaapt. Keer %s.",
        K + "klaar.1": "Het gat sluit zich tot een platte steen met een gezichtje erin. Het slaapt.",
        K + "klaar.2": "Geef Kiezelbaard een kom soep (de ketel bij zijn troon). De liftkooi brengt je terug naar Schacht Nul.",
        K + "klaar.eerste": "Geef Kiezelbaard een kom soep (de ketel bij zijn troon), en kijk eens achter zijn troon. De liftkooi brengt je terug naar Schacht Nul.",
        K + "rit.kooi": "De liftkooi rammelt omhoog.",
        K + "kooi.boven": "De liftkooi rammelt omhoog, heel lang. Je stapt uit bij Schacht Nul.",
        K + "rit.afdaal": "De liftkooi zakt. En zakt. En zakt nog verder.",
        K + "afdaal.onder": "Diep onder De Put. Nog dieper dan Dieptal.",
        K + "wipe": "Wipe!",
        K + "wipe.onder": "Dit deel begint opnieuw (wipe %s)",
        K + "ophalen": "Je groep is verder. Zo meteen haalt de mijn je op.",
    })
    for k, v in t.items():
        assert "—" not in v and "–" not in v, k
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
    n = animaties(a, w)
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
    print(f"vadsrijk_zone10_kerker: {n} animation files, {len(t)} texts")


if __name__ == "__main__":
    _direct()
