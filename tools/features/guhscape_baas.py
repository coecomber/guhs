"""
Guhscape (1.14) golf 4, agent bazenA (Java: feature/guhscape/baas; see guhscape/CONTRACT_GOLF4.md).

Writes (own pixel art):
  - item icons of the bosses' loot and mechanics (14)          -> textures/item, models/item, items/
  - every text of the slice (Dutch; en_us gets the same Dutch, as the brief says)
The boss models are the user's own GeckoLib files, copied as they are to geckolib/{models,animations}/entity/guhscape/ and
textures/entity/guhscape/ (not by this script).

Standalone (from the project root):
    python tools/features/guhscape_baas.py
"""
import json
import os
import sys

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
from guhscape_gevecht import A, ROOT, Doek, ROZE, ROZE_D, WIT, HOUT, HOUT_D, HOUT_L, item  # noqa: E402

STEEN = (150, 150, 146, 255)
STEEN_D = (104, 104, 100, 255)
STEEN_L = (190, 190, 184, 255)
GOUD = (240, 200, 70, 255)
GOUD_D = (190, 140, 40, 255)
GROEN = (96, 168, 64, 255)
GROEN_D = (58, 112, 40, 255)
GROEN_L = (150, 210, 100, 255)
ROOD = (200, 40, 40, 255)
ROOD_D = (130, 20, 24, 255)
ZWART = (40, 36, 44, 255)
VLEES = (210, 90, 90, 255)
VLEES_L = (240, 170, 160, 255)
PAARS = (150, 80, 180, 255)
BLAUW = (90, 140, 220, 255)


def kei():
    d = Doek()
    d.cirkel(8, 9, 5.2, STEEN)
    d.cirkel(7, 8, 3, STEEN_L)
    d.p(10, 12, STEEN_D)
    d.p(11, 11, STEEN_D)
    d.p(5, 11, STEEN_D)
    return d.omlijn()


def reuzenknots():
    d = Doek()
    d.lijn(3, 13, 9, 7, HOUT, 2)
    d.lijn(3, 14, 9, 8, HOUT_D)
    d.cirkel(11, 5, 3.6, HOUT_L)
    for x, y in ((9, 2), (13, 3), (14, 7), (10, 8), (8, 5), (12, 1)):
        d.p(x, y, STEEN_L)
    return d.omlijn()


def takkenkroontje():
    d = Doek()
    for x in range(2, 14):
        d.lijn(x, 9, x + (1 if x % 2 else -1), 12, HOUT if x % 3 else HOUT_L)
    d.vak(4, 8, 11, 9, HOUT_D)
    d.cirkel(8, 7, 1.6, (230, 220, 200, 255))   # (an egg)
    d.p(10, 6, (120, 170, 220, 255))            # (the little bird)
    d.p(11, 6, (120, 170, 220, 255))
    d.p(11, 5, ZWART)
    return d.omlijn()


def vogeltje():
    d = Doek()
    d.cirkel(8, 9, 4, (120, 170, 220, 255))
    d.cirkel(8, 10, 2.2, (220, 230, 240, 255))
    d.p(9, 7, ZWART)
    d.vak(11, 8, 12, 8, GOUD)
    d.p(6, 6, ROZE)
    d.vak(5, 13, 6, 14, GOUD_D)
    d.vak(9, 13, 10, 14, GOUD_D)
    return d.omlijn()


def biefstuk():
    d = Doek()
    d.cirkel(8, 9, 5, VLEES)
    d.cirkel(9, 9, 2.4, VLEES_L)
    d.lijn(4, 7, 7, 5, WIT)
    d.p(6, 11, VLEES_L)
    return d.omlijn()


def zweetbandje():
    d = Doek()
    d.vak(2, 6, 13, 9, ROOD)
    d.vak(2, 9, 13, 9, ROOD_D)
    d.vak(7, 7, 8, 8, WIT)
    return d.omlijn()


def kampioensriem():
    d = Doek()
    d.vak(1, 7, 14, 9, (60, 40, 30, 255))
    d.cirkel(8, 8, 3.4, GOUD)
    d.cirkel(8, 8, 1.6, GOUD_D)
    d.p(8, 8, ROZE)
    return d.omlijn()


def mosbol():
    d = Doek()
    d.cirkel(8, 9, 4.6, GROEN)
    d.cirkel(7, 8, 2.4, GROEN_L)
    d.p(10, 11, GROEN_D)
    d.p(5, 10, GROEN_D)
    d.p(9, 5, ROZE)
    return d.omlijn()


def schorsstafknop():
    d = Doek()
    d.vak(7, 9, 9, 14, HOUT_D)
    d.cirkel(8, 6, 3.4, (120, 230, 120, 255))
    d.cirkel(7, 5, 1.4, (210, 255, 200, 255))
    return d.omlijn()


def bloemenkransje():
    d = Doek()
    d.cirkel(8, 8, 5, GROEN)
    d.cirkel(8, 8, 3, (0, 0, 0, 0))
    for x, y, c in ((8, 3, ROZE), (13, 8, (250, 230, 90, 255)), (8, 13, ROZE_D), (3, 8, WIT), (11, 4, PAARS), (4, 12, ROZE)):
        d.cirkel(x, y, 1.2, c)
    return d.omlijn()


def bloedworst():
    d = Doek()
    d.lijn(3, 11, 12, 5, (70, 24, 30, 255), 3)
    d.lijn(4, 11, 12, 6, (110, 40, 48, 255))
    d.p(3, 12, WIT)
    d.p(13, 4, WIT)
    d.p(7, 8, (200, 180, 170, 255))
    d.p(10, 6, (200, 180, 170, 255))
    return d.omlijn()


def knoflook():
    d = Doek()
    d.cirkel(8, 10, 4.2, (240, 236, 226, 255))
    d.lijn(8, 6, 8, 14, (210, 200, 190, 255))
    d.lijn(6, 7, 5, 13, (220, 212, 200, 255))
    d.lijn(10, 7, 11, 13, (220, 212, 200, 255))
    d.lijn(8, 2, 8, 6, GROEN_D)
    d.p(7, 14, (180, 160, 120, 255))
    return d.omlijn()


def vampiercape():
    d = Doek()
    for y in range(3, 15):
        w = 2 + (y - 3) // 2
        d.vak(8 - w, y, 7 + w, y, ZWART)
    for y in range(6, 15):
        w = (y - 4) // 2
        d.vak(8 - w, y, 7 + w, y, ROOD_D)
    d.vak(4, 2, 11, 3, ROOD)
    return d.omlijn()


def houten_staak():
    d = Doek()
    d.lijn(4, 12, 12, 4, HOUT, 2)
    d.lijn(4, 13, 12, 5, HOUT_D)
    d.lijn(2, 14, 4, 12, HOUT_L)
    d.p(13, 3, HOUT_D)
    return d.omlijn()


ICOONTJES = {
    "gs_kei": kei, "gs_reuzenknots": reuzenknots, "gs_takkenkroontje": takkenkroontje, "gs_vogeltje": vogeltje,
    "gs_rauwe_biefstuk": biefstuk, "gs_zweetbandje": zweetbandje, "gs_kampioensriem": kampioensriem, "gs_mosbol": mosbol,
    "gs_schorsstafknop": schorsstafknop, "gs_bloemenkransje": bloemenkransje, "gs_bloedworst": bloedworst,
    "gs_knoflookteen": knoflook, "gs_vampiercape": vampiercape, "gs_houten_staak": houten_staak,
}
HANDHELD = {"gs_reuzenknots", "gs_houten_staak"}


def teksten():
    b = "gui.guhs.guhscape.baas."
    t = {
        # names
        "entity.guhs.gs_takkenkroon": "Takkenkroon",
        "entity.guhs.gs_spierbal": "Spierbal",
        "entity.guhs.gs_mosmoeke": "Mosmoeke",
        "entity.guhs.gs_stekje": "Stekje",
        "entity.guhs.gs_baron_bloedworst": "Baron Bloedworst",
        # examine (gevechtsdata.json)
        "gui.guhs.guhscape.onderzoek.gs_takkenkroon": "Hij kroonde zichzelf met een vogelnestje. Het vogeltje woont er nog.",
        "gui.guhs.guhscape.onderzoek.gs_spierbal": "Deze stier slaat nooit een beendag over.",
        "gui.guhs.guhscape.onderzoek.gs_mosmoeke": "Ze houdt al honderd jaar deze kas bij. Niet op haar plantjes gaan staan.",
        "gui.guhs.guhscape.onderzoek.gs_stekje": "Een stekje dat te hard is gegroeid.",
        "gui.guhs.guhscape.onderzoek.gs_baron_bloedworst": "Een sjieke vampier. Hij ruikt een beetje naar bloedworst.",
        # items
        "item.guhs.gs_kei": "Kei",
        "item.guhs.gs_reuzenknots": "Reuzenknots",
        "item.guhs.gs_takkenkroontje": "Takkenkroontje",
        "item.guhs.gs_vogeltje": "Vogeltje",
        "item.guhs.gs_rauwe_biefstuk": "Rauwe biefstuk",
        "item.guhs.gs_zweetbandje": "Zweetbandje",
        "item.guhs.gs_kampioensriem": "Kampioensriem",
        "item.guhs.gs_mosbol": "Mosbol",
        "item.guhs.gs_schorsstafknop": "Schorsstaf-knop",
        "item.guhs.gs_bloemenkransje": "Bloemenkransje van Mosmoeke",
        "item.guhs.gs_bloedworst": "Bloedworst",
        "item.guhs.gs_knoflookteen": "Knoflookteen",
        "item.guhs.gs_vampiercape": "Vampiercape",
        "item.guhs.gs_houten_staak": "Houten staak",
        "gui.guhs.guhscape.onderzoek.item.gs_kei": "Een kei uit het Keienhol. Er zit nog een vingerafdruk van een reus in.",
        "gui.guhs.guhscape.onderzoek.item.gs_reuzenknots": "Een knots met spijkers, net iets te groot voor een guh. Vahoeg!",
        "gui.guhs.guhscape.onderzoek.item.gs_takkenkroontje": "Een kroontje van takjes. Het ei is gelukkig niet meegekomen.",
        "gui.guhs.guhscape.onderzoek.item.gs_vogeltje": "Het vogeltje uit de kroon van Takkenkroon. Het wil met je mee.",
        "gui.guhs.guhscape.onderzoek.item.gs_rauwe_biefstuk": "Rauwe biefstuk. Erg gespierd.",
        "gui.guhs.guhscape.onderzoek.item.gs_zweetbandje": "Een rood zweetbandje. Het ruikt naar hard werken.",
        "gui.guhs.guhscape.onderzoek.item.gs_kampioensriem": "De kampioensriem van de boerenkermis. Nu ben jij de kampioen.",
        "gui.guhs.guhscape.onderzoek.item.gs_mosbol": "Een bolletje mos. Zacht, groen en een beetje vochtig.",
        "gui.guhs.guhscape.onderzoek.item.gs_schorsstafknop": "De gloeiende knop van de schorsstaf van Mosmoeke.",
        "gui.guhs.guhscape.onderzoek.item.gs_bloemenkransje": "Het bloemenkransje van Mosmoeke. Het bloeit nog steeds.",
        "gui.guhs.guhscape.onderzoek.item.gs_bloedworst": "Bloedworst. Het lievelingseten van een baron.",
        "gui.guhs.guhscape.onderzoek.item.gs_knoflookteen": "Een teentje knoflook. Vampiers houden er niet van, guhs wel.",
        "gui.guhs.guhscape.onderzoek.item.gs_vampiercape": "Een cape met een hoge kraag en een rode voering. Heel sjiek.",
        "gui.guhs.guhscape.onderzoek.item.gs_houten_staak": "Een puntige houten staak. Met een hamer erbij maak je er iets definitiefs van.",
        # arriving, waking, fainting, loot
        b + "takkenkroon.welkom": "Je klimt Het Keienhol in. Diep beneden ligt iets heel groots te snurken.",
        b + "spierbal.welkom": "Je stapt De Stierenwei in. Het ruikt naar gras en zweet.",
        b + "mosmoeke.welkom": "Je komt De Overwoekerde Kas binnen. Alles is groen en het is er warm.",
        b + "baron_bloedworst.welkom": "Je daalt af in de crypte. Achterin staat een doodskist met een gouden kruisje.",
        b + "takkenkroon.wakker": "Takkenkroon schrikt wakker en brult. Hij wilde nog even uitslapen!",
        b + "spierbal.wakker": "Spierbal spant zijn spierballen. Hij daagt je uit!",
        b + "mosmoeke.wakker": "Mosmoeke kijkt op van haar plantjes. Ze is niet blij met je modderpootjes.",
        b + "baron_bloedworst.wakker": "Het deksel van de doodskist klapt open. Baron Bloedworst staat op.",
        b + "flauw": "Je valt flauw en wordt wakker bij de ingang. Je spullen heb je nog: dit is maar oefenen.",
        b + "kc": "Je %s-killcount is: %s.",
        b + "uniek": "%s vond iets bijzonders: %s!",
        # Takkenkroon
        b + "takkenkroon.duw": "De knots duwt je naar achteren!",
        b + "takkenkroon.neer": "De knots gooit je omver! Je ligt even plat.",
        # Spierbal
        b + "spierbal.bots": "Spierbal knalt tegen de voerbak en ziet sterretjes.",
        # Mosmoeke
        b + "mosmoeke.stekjes": "Mosmoeke steekt haar staf in de grond. Er groeien stekjes uit!",
        b + "mosmoeke.beschermd": "De stekjes beschermen Mosmoeke. Snoei ze eerst!",
        b + "mosmoeke.kwetsbaar": "Alle stekjes zijn gesnoeid. Mosmoeke is weer kwetsbaar!",
        b + "mosmoeke.groeit_door": "Het stekje groeit gewoon door. Je hebt een snoeischaar of bijl nodig.",
        b + "mosmoeke.geen_schaar": "Om te snoeien heb je een snoeischaar of een bijl nodig.",
        b + "mosmoeke.gesnoeid": "Knip! Je snoeit het stekje. Zijn blaadjes vallen eraf.",
        # Baron Bloedworst
        b + "baron_bloedworst.knoflook": "Je houdt de baron een knoflookteen voor. Hij deinst terug en wordt zwak!",
        b + "baron_bloedworst.al_verzwakt": "De baron is al verzwakt. Meer knoflook helpt niet.",
        b + "baron_bloedworst.geen_knoflook": "Je hebt geen knoflookteen.",
        b + "baron_bloedworst.zakt": "De baron zakt door zijn knieën... maar hij begint al te herstellen! Staak hem nu!",
        b + "baron_bloedworst.zakt_verzwakt": "De baron zakt door zijn knieën. Door de knoflook herstelt hij langzaam. Staak hem nu!",
        b + "baron_bloedworst.weer_op": "De baron staat weer op, helemaal hersteld. Njeg!",
        b + "baron_bloedworst.te_kwiek": "Daar is de baron nog veel te kwiek voor. Versla hem eerst.",
        b + "baron_bloedworst.geen_staak": "Je hebt een houten staak en een hamer nodig.",
        b + "baron_bloedworst.gestaakt": "Je slaat de staak erin. De baron verpulvert tot stof. Hij is echt weg.",
        # boss counter and bar
        b + "teller.intro": "Let op",
        b + "teller.rust": "Rust",
        b + "teller.knots": "Knots",
        b + "teller.kei": "Kei",
        b + "teller.kop": "Kopstoot",
        b + "teller.charge": "Charge!",
        b + "teller.slam": "Hoefslag!",
        b + "teller.special": "Special",
        b + "teller.verdwaasd": "Duizelig",
        b + "teller.staf": "Staf",
        b + "teller.magie": "Magie",
        b + "teller.stekjes": "Stekjes!",
        b + "teller.beet": "Beet",
        b + "teller.herstel": "Herstel",
        b + "status.beschermd": "Beschermd door stekjes",
        b + "status.verzwakt": "Verzwakt door knoflook",
        b + "status.herstelt": "Herstelt... staak hem!",
        # menu
        b + "actie.snoeien": "Snoeien",
        b + "actie.knoflook": "Knoflook voorhouden",
        b + "actie.staken": "Staken",
    }
    return t


def build(h=None):
    for iid, f in ICOONTJES.items():
        item(iid, f(), iid in HANDHELD)
    t = teksten()
    if h is not None:
        for k, nl in t.items():
            h.lang(k, nl, nl)
    return t


def _direct():
    t = build()
    p = os.path.join(ROOT, "tools", "lang", "en", "guhscape_baas.json")
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8", newline="\n") as f:
        json.dump(dict(t), f, indent=2, ensure_ascii=False)
        f.write("\n")
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            d = json.load(f)
        d.update(t)
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            json.dump(d, f, indent=2, ensure_ascii=False)
            f.write("\n")
    print(f"guhscape_baas: {len(ICOONTJES)} items, {len(t)} texts")


if __name__ == "__main__":
    _direct()
