"""
Guhscape (1.14) golf 4, agent bazenB (Java: feature/guhscape/baas2; see guhscape/CONTRACT_GOLF4.md).

Copies (unchanged) the user's GeckoLib models from GuhScape boss models/GuhScape_modellen/<id>/ to
  geckolib/models/entity/guhscape/<id>.geo.json, geckolib/animations/entity/guhscape/<id>.animation.json,
  textures/entity/guhscape/<id>.png (+ _glowmask.png)
for reuzenmol, zeevads, reuzendutkrab (also the ordinary dutkrab, at 0.35), hatsjoerak and snotje.

Writes (own pixel art): the loot item icons -> textures/item, models/item, items/
and every text of the slice (Dutch; en_us gets the same Dutch, as the brief says).

Standalone (from the project root):
    python tools/features/guhscape_baas2.py
"""
import json
import os
import shutil
import sys

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
from guhscape_gevecht import A, ROOT, Doek, ROZE, ROZE_D, WIT, item  # noqa: E402

BRON = r"C:\Users\Juiced\Documents\GuhScape boss models\GuhScape_modellen"
MODELLEN = ["reuzenmol", "zeevads", "reuzendutkrab", "hatsjoerak", "snotje"]


def modellen():
    for m in MODELLEN:
        src = os.path.join(BRON, m)
        if not os.path.isdir(src):
            print("guhscape_baas2: no source for", m, "(models kept as they are)")
            continue
        doelen = {
            m + ".geo.json": os.path.join(A, "geckolib", "models", "entity", "guhscape"),
            m + ".animation.json": os.path.join(A, "geckolib", "animations", "entity", "guhscape"),
            m + ".png": os.path.join(A, "textures", "entity", "guhscape"),
            m + "_glowmask.png": os.path.join(A, "textures", "entity", "guhscape"),
        }
        for naam, map_ in doelen.items():
            p = os.path.join(src, naam)
            if os.path.exists(p):
                os.makedirs(map_, exist_ok=True)
                shutil.copyfile(p, os.path.join(map_, naam))


# ---- item icons ----------------------------------------------------------------------------------------------------------------

BRUIN = (120, 84, 56, 255)
BRUIN_D = (84, 56, 36, 255)
GRIJS = (92, 92, 104, 255)
GRIJS_D = (60, 60, 70, 255)
GOUD = (240, 200, 70, 255)
GOUD_D = (190, 140, 40, 255)
STRO = (232, 200, 110, 255)
STRO_D = (196, 156, 70, 255)
PAARS = (150, 100, 196, 255)
PAARS_D = (104, 64, 150, 255)
BLAUW = (150, 210, 240, 255)
BLAUW_D = (90, 150, 200, 255)
ROOD = (200, 40, 50, 255)
ROOD_D = (140, 24, 34, 255)
ORANJE = (236, 130, 60, 255)
ORANJE_D = (190, 90, 40, 255)
BOT = (232, 236, 244, 255)
BOT_D = (170, 186, 206, 255)
ZILVER = (216, 222, 230, 255)


def mollenvel():
    d = Doek()
    d.cirkel(8, 8, 5.5, GRIJS)
    d.vak(3, 9, 12, 12, GRIJS)
    for x, y in ((5, 6), (9, 5), (11, 9), (6, 11)):
        d.p(x, y, GRIJS_D)
    d.p(2, 13, GRIJS)
    d.p(13, 13, GRIJS)
    d.p(8, 3, ROZE)
    return d.omlijn()


def strohoedje():
    d = Doek()
    d.vak(1, 10, 14, 11, STRO)
    d.vak(4, 5, 11, 9, STRO)
    d.vak(4, 8, 11, 8, ROZE)
    for x in range(1, 15, 2):
        d.p(x, 11, STRO_D)
    d.lijn(5, 5, 10, 5, STRO_D)
    return d.omlijn()


def brilletje():
    d = Doek()
    d.cirkel(4.5, 8, 2.8, (0, 0, 0, 0), GOUD)
    d.cirkel(11.5, 8, 2.8, (0, 0, 0, 0), GOUD)
    d.cirkel(4.5, 8, 1.8, (200, 230, 250, 200))
    d.cirkel(11.5, 8, 1.8, (200, 230, 250, 200))
    d.lijn(7, 7, 9, 7, GOUD_D)
    d.p(4, 7, WIT)
    d.p(11, 7, WIT)
    return d.omlijn()


def zeevis():
    d = Doek()
    d.cirkel(7, 8, 4.2, (120, 160, 190, 255))
    d.vak(4, 7, 10, 9, (150, 190, 214, 255))
    d.lijn(11, 8, 14, 5, (100, 140, 170, 255))
    d.lijn(11, 8, 14, 11, (100, 140, 170, 255))
    d.p(4, 7, (20, 20, 30, 255))
    d.lijn(6, 10, 10, 10, (230, 200, 210, 255))
    return d.omlijn()


def schub(c, dk):
    d = Doek()
    d.cirkel(8, 7, 5, c)
    d.vak(4, 8, 12, 11, c)
    d.lijn(8, 3, 8, 12, dk)
    d.lijn(5, 6, 7, 11, dk)
    d.lijn(11, 6, 9, 11, dk)
    d.p(6, 4, WIT)
    return d.omlijn()


def parel():
    d = Doek()
    d.cirkel(8, 8, 4.5, (244, 240, 250, 255))
    d.cirkel(8, 9, 3, (220, 214, 236, 255))
    d.p(6, 6, WIT)
    d.p(7, 6, WIT)
    d.p(6, 7, WIT)
    return d.omlijn()


def oortje():
    d = Doek()
    for y in range(3, 14):
        w = (y - 2) // 2
        d.vak(8 - w, y, 8 + w, y, PAARS)
    for y in range(6, 13):
        w = max(0, (y - 5) // 2 - 1)
        d.vak(8 - w, y, 8 + w, y, ROZE)
    return d.omlijn()


def krabbenvlees():
    d = Doek()
    d.cirkel(8, 9, 4.5, (244, 236, 230, 255))
    d.vak(4, 6, 12, 8, (236, 110, 80, 255))
    d.lijn(4, 6, 12, 6, (200, 70, 50, 255))
    d.p(7, 10, (220, 210, 204, 255))
    return d.omlijn()


def zeepokken():
    d = Doek()
    for cx, cy, r in ((5, 9, 3), (11, 9, 2.6), (8, 5, 2.4)):
        d.cirkel(cx, cy, r, (196, 196, 186, 255))
        d.cirkel(cx, cy, r - 1.4, (110, 110, 100, 255))
    d.vak(2, 12, 14, 13, (120, 130, 110, 255))
    return d.omlijn()


def slaapmutsje():
    d = Doek()
    for y in range(3, 13):
        w = (y - 2) // 2 + 1
        c = ROOD if (y // 2) % 2 == 0 else WIT
        d.vak(8 - w, y, 8 + w, y, c)
    d.vak(2, 12, 14, 13, WIT)
    d.cirkel(13, 3, 1.6, WIT)
    d.lijn(9, 3, 12, 3, ROOD)
    return d.omlijn()


def ijsbotten():
    d = Doek()
    d.lijn(3, 12, 12, 3, BOT, 2)
    for cx, cy in ((2, 11), (4, 13), (11, 2), (13, 4)):
        d.cirkel(cx, cy, 2.0, BOT)
    d.lijn(4, 12, 12, 4, BOT_D)
    d.p(7, 7, BLAUW)
    d.p(9, 5, BLAUW)
    return d.omlijn()


def hoestsiroop():
    d = Doek()
    d.vak(6, 2, 9, 3, (150, 110, 70, 255))
    d.vak(6, 4, 9, 5, (220, 220, 230, 160))
    d.cirkel(7.5, 10, 4.5, (220, 220, 230, 160))
    d.cirkel(7.5, 10.5, 3.6, ROOD)
    d.vak(5, 9, 10, 9, ROZE)
    d.p(5, 8, WIT)
    return d.omlijn()


def zakdoek():
    d = Doek()
    d.vak(3, 3, 12, 12, WIT)
    for i in range(3, 13, 3):
        d.lijn(i, 3, i, 12, ROZE)
        d.lijn(3, i, 12, i, ROZE)
    d.lijn(3, 12, 12, 12, (210, 206, 200, 255))
    d.p(10, 5, (140, 200, 90, 255))
    return d.omlijn()


def ijsschub():
    return schub(BLAUW, BLAUW_D)


def sjaal():
    d = Doek()
    d.lijn(2, 4, 13, 4, ROOD, 3)
    d.lijn(10, 5, 11, 13, ROOD, 3)
    for x in range(2, 14, 2):
        d.p(x, 4, ROOD_D)
    for y in (13, 14):
        for x in (9, 11, 12):
            d.p(x, y, WIT)
    return d.omlijn()


def snotje_icoon():
    d = Doek()
    d.cirkel(8, 9, 5, BLAUW)
    d.lijn(8, 4, 10, 1, BLAUW)
    d.p(6, 8, (20, 20, 30, 255))
    d.p(10, 8, (20, 20, 30, 255))
    d.lijn(4, 12, 12, 12, ROOD)
    d.p(5, 7, WIT)
    return d.omlijn()


ITEMS = {
    "gs_mollenvel": mollenvel, "gs_strohoedje": strohoedje, "gs_gouden_brilletje": brilletje,
    "gs_rauwe_zeevis": zeevis, "gs_zeevadsschub": lambda: schub(PAARS, PAARS_D), "gs_parel": parel, "gs_zeevadsoortje": oortje,
    "gs_krabbenvlees": krabbenvlees, "gs_zeepokken": zeepokken, "gs_slaapmutsje": slaapmutsje,
    "gs_ijsdrakenbotten": ijsbotten, "gs_hoestsiroop": hoestsiroop, "gs_zakdoek": zakdoek, "gs_ijzige_schub": ijsschub,
    "gs_drakensjaal": sjaal, "gs_snotje_huisdier": snotje_icoon,
}


def teksten():
    t = {
        "entity.guhs.gs_reuzenmol": "Ouwe Molshoop",
        "entity.guhs.gs_zeevads": "Zeevads",
        "entity.guhs.gs_reuzendutkrab": "Opa Dutkrab",
        "entity.guhs.gs_hatsjoerak": "Hatsjoerak",
        "entity.guhs.gs_snotje": "Snotje",
        "entity.guhs.gs_dutkrab": "Dutkrab",
        # examine (gevechtsdata.json)
        "gui.guhs.guhscape.onderzoek.gs_reuzenmol": "Hij is bijziend, maar gooit verbazend precies met aarde.",
        "gui.guhs.guhscape.onderzoek.gs_zeevads": "Hij staat op elke kaart. Niemand geloofde het. Hij heeft oortjes.",
        "gui.guhs.guhscape.onderzoek.gs_reuzendutkrab": "Er groeit zeewier op zijn rug. Zo lang slaapt hij al.",
        "gui.guhs.guhscape.onderzoek.gs_hatsjoerak": "Een oeroude ondode ijsdraak. Hij heeft al eeuwen een snotneus.",
        "gui.guhs.guhscape.onderzoek.gs_snotje": "Een weggeniesd snotje met een sjaaltje. Hij lijkt boos.",
        "gui.guhs.guhscape.baas2.onderzoek.dutkrab": "Een steen. Of toch niet?",
        # items
        "item.guhs.gs_mollenvel": "Fluwelen mollenvel",
        "item.guhs.gs_strohoedje": "Strohoedje van Molshoop",
        "item.guhs.gs_gouden_brilletje": "Gouden brilletje",
        "item.guhs.gs_rauwe_zeevis": "Rauwe zeevis",
        "item.guhs.gs_zeevadsschub": "Zeevads-schub",
        "item.guhs.gs_parel": "Parel",
        "item.guhs.gs_zeevadsoortje": "Guh-oortje van de Zeevads",
        "item.guhs.gs_krabbenvlees": "Krabbenvlees",
        "item.guhs.gs_zeepokken": "Zeepokken",
        "item.guhs.gs_slaapmutsje": "Slaapmutsje",
        "item.guhs.gs_ijsdrakenbotten": "IJsdrakenbotten",
        "item.guhs.gs_hoestsiroop": "Hoestsiroop",
        "item.guhs.gs_zakdoek": "Zakdoek",
        "item.guhs.gs_ijzige_schub": "IJzige schub",
        "item.guhs.gs_drakensjaal": "Gebreide drakensjaal",
        "item.guhs.gs_snotje_huisdier": "Snotje-huisdier",
        "gui.guhs.guhscape.onderzoek.item.gs_mollenvel": "Zo zacht als fluweel. Molshoop mist het niet, zegt hij.",
        "gui.guhs.guhscape.onderzoek.item.gs_strohoedje": "Het strohoedje van Ouwe Molshoop. Er zit nog aarde in de rand.",
        "gui.guhs.guhscape.onderzoek.item.gs_gouden_brilletje": "Een rond gouden brilletje. Alles is ineens heel scherp. Te scherp.",
        "gui.guhs.guhscape.onderzoek.item.gs_rauwe_zeevis": "Een vis uit de zee bij de Meeuwenrotsen. Hij kijkt je verwijtend aan.",
        "gui.guhs.guhscape.onderzoek.item.gs_zeevadsschub": "Een paarse schub. Hij glanst een beetje roze in het licht.",
        "gui.guhs.guhscape.onderzoek.item.gs_parel": "Een echte parel. De Zeevads had hem achter zijn oortje bewaard.",
        "gui.guhs.guhscape.onderzoek.item.gs_zeevadsoortje": "Het bewijs. Nu moeten ze je wel geloven.",
        "gui.guhs.guhscape.onderzoek.item.gs_krabbenvlees": "Zacht, zoet en een beetje zanderig.",
        "gui.guhs.guhscape.onderzoek.item.gs_zeepokken": "Zeepokken van Opa's rug. Ze waren er heel gehecht aan.",
        "gui.guhs.guhscape.onderzoek.item.gs_slaapmutsje": "Een rood-wit gestreept slaapmutsje. Dutten is serieus werk.",
        "gui.guhs.guhscape.onderzoek.item.gs_ijsdrakenbotten": "Ijskoude drakenbotten. Ze ruiken een beetje naar mentholzalf.",
        "gui.guhs.guhscape.onderzoek.item.gs_hoestsiroop": "Kersensmaak. Goed voor de keel, slecht voor je schoenen.",
        "gui.guhs.guhscape.onderzoek.item.gs_zakdoek": "Een gebruikte zakdoek. Je had hem beter kunnen laten liggen. Njeg.",
        "gui.guhs.guhscape.onderzoek.item.gs_ijzige_schub": "Een schub zo koud dat je vingers ervan tintelen.",
        "gui.guhs.guhscape.onderzoek.item.gs_drakensjaal": "Zelf gebreid door Hatsjoerak. Er zitten drie steken los.",
        "gui.guhs.guhscape.onderzoek.item.gs_snotje_huisdier": "Een klein snotje met een sjaaltje. Het wil met je mee.",
        # in, out, fainting, loot
        "gui.guhs.guhscape.baas2.mol.welkom": "Je kruipt door de enorme molshoop de Molshoopgrot in. Het ruikt naar verse aarde en aardappels.",
        "gui.guhs.guhscape.baas2.zeevads.welkom": "Je klautert de Meeuwenrotsen op. Ergens in het water steekt een guh-oortje omhoog.",
        "gui.guhs.guhscape.baas2.dutkrab.welkom": "Je loopt het Dutkrabbenstrand op. De stenen snurken zachtjes.",
        "gui.guhs.guhscape.baas2.hatsjoerak.welkom": "De boot zet je af op het ijseilandje. Uit de grot klinkt een verstopt gesnurk.",
        "gui.guhs.guhscape.baas2.flauw": "Je valt flauw en wordt wakker bij de ingang. Je spullen heb je nog: dit is maar oefenen.",
        "gui.guhs.guhscape.baas2.kc": "Je %s-killcount is: %s.",
        "gui.guhs.guhscape.baas2.uniek": "%s vond iets bijzonders: %s!",
        "gui.guhs.guhscape.baas2.fase": "Fase %s",
        "gui.guhs.guhscape.baas2.actie.porren": "Aanporren",
        # Ouwe Molshoop
        "gui.guhs.guhscape.baas2.mol.wakker": "Ouwe Molshoop zet zijn brilletje recht en snuffelt. Hij ruikt je, ook al ziet hij je niet.",
        "gui.guhs.guhscape.baas2.mol.duik": "Ouwe Molshoop graaft zich in! Kijk waar de grond trilt.",
        # Zeevads
        "gui.guhs.guhscape.baas2.zeevads.boven": "Daar is hij! De Zeevads steekt zijn oortjes boven water.",
        "gui.guhs.guhscape.baas2.zeevads.duik": "De Zeevads duikt onder. Pas op voor zijn staart!",
        "gui.guhs.guhscape.baas2.zeevads.duik2": "De Zeevads duikt nog een keer onder en komt woest weer boven!",
        # Opa Dutkrab
        "gui.guhs.guhscape.baas2.dutkrab.wakker": "Opa Dutkrab knippert met zijn oogjes. Hij is heel chagrijnig dat je hem wakker hebt gemaakt.",
        "gui.guhs.guhscape.baas2.dutkrab.schuil": "Opa Dutkrab kruipt in zijn schild. Alleen iets stomps tikt hem eruit!",
        "gui.guhs.guhscape.baas2.dutkrab.te_hard": "Zijn schild is te hard. Probeer een stomp wapen (pletten).",
        "gui.guhs.guhscape.baas2.dutkrab.getikt": "Tok! Je tikt Opa Dutkrab uit zijn schild.",
        "gui.guhs.guhscape.baas2.dutkrab.ketst": "Je aanval ketst af op zijn schild.",
        # Hatsjoerak
        "gui.guhs.guhscape.baas2.hatsjoerak.wakker": "Je port Hatsjoerak aan. Zijn snotbel knapt. Hij is wakker. En verkouden.",
        "gui.guhs.guhscape.baas2.hatsjoerak.zuur": "Hatsjoerak hoest kledders hoestsiroop over het ijs! Blijf lopen!",
        "gui.guhs.guhscape.baas2.hatsjoerak.nies_komt": "Hatsjoerak gooit zijn kop achterover. Zijn snotbel groeit...",
        "gui.guhs.guhscape.baas2.hatsjoerak.nies": "HATSJOE! Je bevriest, en er hupt een Snotje op je af!",
        "gui.guhs.guhscape.baas2.hatsjoerak.ontdooid": "Je ontdooit. Hatsjoerak snuift.",
        "gui.guhs.guhscape.baas2.hatsjoerak.roze": "Het roze vuur blaast je gebeden uit!",
        "gui.guhs.guhscape.baas2.hatsjoerak.gif": "Het groene vuur prikt in je keel. Je bent vergiftigd!",
    }
    namen = {"klap": "Klap", "magie": "Magie", "boog": "Boog", "onder": "Onder", "golf": "Golf", "schuil": "Schuilt", "vuur": "Vuur",
             "vuurbal": "Vuurbal", "zuur": "Siroop", "nies": "Nies!", "snot": "Snotje", "wakker": "Wakker"}
    for k, v in namen.items():
        t["gui.guhs.guhscape.baas2.teller." + k] = v
    return t


def build(h=None):
    modellen()
    for iid, f in ITEMS.items():
        item(iid, f(), False)
    t = teksten()
    if h is not None:
        for k, nl in t.items():
            h.lang(k, nl, nl)
    return t


def _direct():
    t = build()
    p = os.path.join(ROOT, "tools", "lang", "en", "guhscape_baas2.json")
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
    print(f"guhscape_baas2: {len(MODELLEN)} models, {len(ITEMS)} items, {len(t)} texts")


if __name__ == "__main__":
    _direct()
