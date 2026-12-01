"""
Zone 8 "Het Ridderrijk", slice rijden: the three mounts (Ridderpaard, Reuzenzwaan, Zeepkist, each with an A and a B model), the joust's
lance and shield, the soapbox track, and all texts of vadsrijk.z8rijdier.*, vadsrijk.z8spelen.steek.* and vadsrijk.z8spelen.zeepkist.*.
Java: feature/vadsrijk/zone8/rijdieren, zone8/spelen/{steekspel,zeepkist}.

Models and textures come packed from tools/features/z8rijdieren/ (maak_bron.py there: from renders-ridders/wezens/_bron/g_rij.py); the
animations are made here. B is a coat ("vacht") of the same mount with its own model: vr_eco_<mount>_<vacht>.geo.json; A and B share one
animation file (same bone names). The coat-of-arms faces stay empty (z8rijdieren/wapenvlakken.json, slice wapen).

Standalone (from the project root): PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_z8rijdieren.py
"""
import json
import os
import shutil
import sys

from PIL import Image

try:
    from features import vadsrijk_wezens as vw
    from features import vadsrijk_rijdieren as RD
    from features import vadsrijk_z7rijdieren as Z7
    from features.vadsrijk_economie import Doek
except ImportError:                                   # (run as a script from the project root)
    sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
    from features import vadsrijk_wezens as vw
    from features import vadsrijk_rijdieren as RD
    from features import vadsrijk_z7rijdieren as Z7
    from features.vadsrijk_economie import Doek

kf, anim, anim_bestand = vw.kf, vw.anim, vw.anim_bestand
golf, samen, draai_rond = Z7.golf, Z7.samen, Z7.draai_rond
BRON = os.path.join(os.path.dirname(os.path.abspath(__file__)), "z8rijdieren")
BAAN = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "vadsrijk", "zone8", "zeepkistbaan.json")

# mount -> (B model = coat with its own geo, the other coats of model A). Java: Z8Rijdieren.VACHTEN (same ids, same order)
MOUNTS = {"ridderpaard": ("dikke_pony", ("moorkop", "goudvos", "ridderzadel")),
          "reuzenzwaan": ("guhzwaan", ("zwart", "roze")),
          "zeepkist": ("badkuip", ("zuurstok",))}


# =====================================================================================================================
# animations (rotation +X = top toward the front (-z), so a leg's foot goes back)
# =====================================================================================================================
def zwaai(bone, lengte, hoek, fase=0.0):
    return golf(bone, lengte, (hoek, 0, 0), fase=fase)


def anims_ridderpaard():
    idle = samen(golf("body", 3.0, (1.012, 1.008, 1.012), "scale"), zwaai("hoofd", 3.0, 3), golf("tail", 2.0, (0, 0, 7)),
                 {"oor_l": {"rotation": kf([(0, (0, 0, 0)), (1.2, (0, 0, 0)), (1.3, (0, 0, 14)), (1.45, (0, 0, 0)), (3.0, (0, 0, 0))])},
                  "oor_r": {"rotation": kf([(0, (0, 0, 0)), (2.1, (0, 0, 0)), (2.2, (0, 0, -14)), (2.35, (0, 0, 0)), (3.0, (0, 0, 0))])}})
    L = 0.9
    stap = samen(zwaai("leg_fl", L, 20), zwaai("leg_br", L, 20), zwaai("leg_fr", L, 20, .5), zwaai("leg_bl", L, 20, .5),
                 golf("body", L / 2, (0, .5, 0), "position"), zwaai("nek", L / 2, 3), zwaai("hoofd", L / 2, 3, .25),
                 golf("tail", L, (4, 0, 9)), golf("kleed", L, (0, 0, 1.2)))
    G = 0.52
    galop = samen(zwaai("leg_fl", G, 40), zwaai("leg_fr", G, 40, .1), zwaai("leg_bl", G, 38, .5), zwaai("leg_br", G, 38, .6),
                  {"body": {"rotation": kf([(0, (-5, 0, 0)), (G / 2, (5, 0, 0)), (G, (-5, 0, 0))]),
                            "position": kf([(0, (0, .4, 0)), (G / 4, (0, 2.4, 0)), (G / 2, (0, .8, 0)), (3 * G / 4, (0, 0, 0)), (G, (0, .4, 0))])}},
                  {"nek": {"rotation": kf([(0, (9, 0, 0)), (G / 2, (1, 0, 0)), (G, (9, 0, 0))])},
                   "tail": {"rotation": kf([(0, (30, 0, 4)), (G / 2, (40, 0, -4)), (G, (30, 0, 4))])},
                   "kleed": {"rotation": kf([(0, (0, 0, 1.5)), (G / 2, (0, 0, -1.5)), (G, (0, 0, 1.5))])},
                   "oor_l": {"rotation": kf([(0, (-18, 0, 4))])}, "oor_r": {"rotation": kf([(0, (-18, 0, -4))])}})
    sprong = {"body": {"rotation": kf([(0, (-9, 0, 0))])}, "nek": {"rotation": kf([(0, (6, 0, 0))])},
              "leg_fl": {"rotation": kf([(0, (-48, 0, 0))])}, "leg_fr": {"rotation": kf([(0, (-40, 0, 0))])},
              "leg_bl": {"rotation": kf([(0, (36, 0, 0))])}, "leg_br": {"rotation": kf([(0, (42, 0, 0))])},
              "tail": {"rotation": kf([(0, (38, 0, 0))])}}
    return {"idle": anim(3.0, idle), "hop": anim(L, stap), "ren": anim(G, galop), "sprong": anim(0.4, sprong)}


def anims_reuzenzwaan():
    idle = samen(golf("body", 3.2, (1.01, 1.012, 1.01), "scale"), golf("nek", 3.2, (2, 0, 1)), golf("hoofd", 3.2, (-3, 6, 0)),
                 {"tail": {"rotation": kf([(0, (0, 0, 0)), (2.0, (0, 0, 0)), (2.1, (0, 14, 0)), (2.25, (0, -14, 0)), (2.4, (0, 10, 0)), (2.55, (0, 0, 0)), (3.2, (0, 0, 0))])}},
                 golf("vleugel_l", 3.2, (0, 0, 2)), golf("vleugel_r", 3.2, (0, 0, -2)))

    def waggel(L, hoek, klap):
        a = samen(golf("root", L, (0, 0, hoek)), golf("nek", L, (0, 0, -hoek * .8)), golf("hoofd", L / 2, (4, 0, 0)), golf("tail", L / 2, (0, 12, 0)),
                  {"voet_l": {"position": kf([(0, (0, 0, 0)), (L / 4, (0, 2.6, -1.6)), (L / 2, (0, 0, 0)), (L, (0, 0, 0))])},
                   "voet_r": {"position": kf([(0, (0, 0, 0)), (L / 2, (0, 0, 0)), (3 * L / 4, (0, 2.6, -1.6)), (L, (0, 0, 0))])}})
        if klap:
            a = samen(a, golf("vleugel_l", L / 2, (0, 0, klap)), golf("vleugel_r", L / 2, (0, 0, -klap)))
        return a
    Z = 1.6
    zwem = samen(golf("body", Z, (1.2, 0, 0)), golf("body", Z, (0, .4, 0), "position", .25), golf("nek", Z / 2, (3, 0, 0)), golf("hoofd", Z / 2, (-3, 0, 0)),
                 golf("tail", Z / 2, (0, 10, 0)), zwaai("voet_l", Z / 2, 34), zwaai("voet_r", Z / 2, 34, .5))
    S = 0.7
    snel = samen(golf("body", S, (1.5, 0, 0)), {"body": {"position": kf([(0, (0, .8, 0)), (S / 2, (0, 1.6, 0)), (S, (0, .8, 0))])}},
                 {"nek": {"rotation": kf([(0, (14, 0, 0)), (S / 2, (18, 0, 0)), (S, (14, 0, 0))])},
                  "hoofd": {"rotation": kf([(0, (-12, 0, 0)), (S / 2, (-15, 0, 0)), (S, (-12, 0, 0))])},
                  "vleugel_l": {"rotation": kf([(0, (-6, 10, 12)), (S / 2, (-6, 12, 18)), (S, (-6, 10, 12))])},
                  "vleugel_r": {"rotation": kf([(0, (-6, -10, -12)), (S / 2, (-6, -12, -18)), (S, (-6, -10, -12))])}},
                 golf("tail", S / 2, (6, 8, 0)), zwaai("voet_l", S / 2, 40), zwaai("voet_r", S / 2, 40, .5))
    sprong = samen(golf("vleugel_l", 0.3, (0, 0, 30)), golf("vleugel_r", 0.3, (0, 0, -30)), {"nek": {"rotation": kf([(0, (8, 0, 0))])},
                   "voet_l": {"rotation": kf([(0, (40, 0, 0))])}, "voet_r": {"rotation": kf([(0, (40, 0, 0))])}})
    return {"idle": anim(3.2, idle), "hop": anim(0.9, waggel(0.9, 8, 0)), "ren": anim(0.6, waggel(0.6, 10, 22)), "sprong": anim(0.3, sprong),
            "zwem": anim(Z, zwem), "zwemsnel": anim(S, snel)}


def anims_zeepkist():
    wielen = ("wiel_vl", "wiel_vr", "wiel_al", "wiel_ar")

    def rol(L, graden, hobbel):
        a = samen(*(draai_rond(w, L, graden) for w in wielen))
        return samen(a, golf("body", L / 2, (0, hobbel, 0), "position"), golf("body", L, (.4, 0, .9 if hobbel < .5 else 1.4)), golf("vaandel", L / 2, (0, 16, 0)))
    idle = samen(golf("vaandel", 2.4, (0, 12, 0)), golf("body", 2.4, (0, 0, .4)))
    return {"idle": anim(2.4, idle), "hop": anim(1.0, rol(1.0, 360, .25)), "ren": anim(0.5, rol(0.5, 360, .6)),
            "sprong": anim(0.5, samen(rol(0.5, 360, 0), {"body": {"rotation": kf([(0, (-7, 0, 0))])}}))}


ANIMS = {"ridderpaard": anims_ridderpaard, "reuzenzwaan": anims_reuzenzwaan, "zeepkist": anims_zeepkist}


# =====================================================================================================================
# icons
# =====================================================================================================================
STAAL, GOUD, ROZE, BLAUW, HOUT, WIT, DONKER = (186, 194, 210), (255, 208, 84), (214, 74, 128), (96, 170, 220), (206, 152, 96), (250, 250, 254), (70, 50, 46)


def icoon(naam):
    d = Doek()
    if naam == "ridderpaard":
        d.rect(5, 4, 10, 12, (236, 222, 204))
        d.rect(2, 8, 5, 12, (252, 246, 236))
        d.rect(5, 3, 9, 5, STAAL)
        d.rect(10, 4, 12, 13, (150, 92, 70))
        d.rect(6, 0, 10, 2, ROZE)
        d.px(10, 1, BLAUW)
        d.rect(5, 12, 11, 15, ROZE)
        d.rect(7, 12, 8, 15, BLAUW)
        d.px(6, 7, (30, 22, 30))
        d.px(6, 8, (90, 170, 240))
        d.px(3, 10, (186, 120, 120))
    elif naam == "reuzenzwaan":
        d.rect(3, 9, 14, 13, WIT)
        d.rect(5, 13, 12, 14, (222, 230, 246))
        d.rect(3, 4, 5, 10, WIT)
        d.rect(3, 3, 6, 5, WIT)
        d.rect(1, 5, 2, 5, (250, 150, 66))
        d.px(4, 4, (40, 30, 44))
        d.rect(3, 1, 6, 2, GOUD)
        d.rect(8, 7, 12, 8, BLAUW)
        d.lijn(12, 9, 15, 7, (222, 230, 246))
        d.rect(0, 14, 15, 15, (90, 160, 230))
    else:
        d.rect(3, 6, 13, 11, HOUT)
        d.rect(3, 6, 13, 6, (150, 104, 64))
        d.rect(5, 8, 6, 9, (206, 70, 110))
        d.rect(8, 8, 9, 9, (206, 70, 110))
        d.rect(13, 1, 13, 6, (110, 76, 50))
        d.rect(9, 1, 12, 4, ROZE)
        d.rect(10, 2, 11, 3, BLAUW)
        for x in (4, 12):
            d.disc(x, 12, 2.4, (120, 80, 50))
            d.disc(x, 12, 0.9, GOUD)
        d.disc(1.6, 4, 1.3, (214, 236, 255))
        d.px(4, 2, (214, 236, 255))
    d.schaduw()
    return d.rand()


# =====================================================================================================================
# the joust's lance and shield: item models (drawn on the horse, never in anyone's bag)
# =====================================================================================================================
def itemmodel(naam, dz, dy=8):
    """A bone-less geo (axis-aligned cubes) as an item model around (8, dy, dz)."""
    with open(os.path.join(BRON, naam + ".geo.json"), encoding="utf-8") as f:
        g = json.load(f)["minecraft:geometry"][0]
    W, H = g["description"]["texture_width"], g["description"]["texture_height"]
    els = []
    for b in g["bones"]:
        for c in b.get("cubes", []):
            o, s = c["origin"], c["size"]
            # (Bedrock x is mirrored in a Java model)
            van = [8 - o[0] - s[0], dy + o[1], dz + o[2]]
            faces = {}
            for f, uv in c["uv"].items():
                u, v, w, h = uv["uv"][0] / W * 16, uv["uv"][1] / H * 16, uv["uv_size"][0] / W * 16, uv["uv_size"][1] / H * 16
                faces[f] = {"uv": [round(u, 4), round(v, 4), round(u + w, 4), round(v + h, 4)], "texture": "#t"}
            els.append({"from": [round(v, 3) for v in van], "to": [round(v + w, 3) for v, w in zip(van, s)], "faces": faces})
    for e in els:
        assert all(-16 <= v <= 32 for v in e["from"] + e["to"]), (naam, e)
    return {"textures": {"t": f"guhs:item/{RD.ITEM_TEX}/vr_z8_{naam}", "particle": f"guhs:item/{RD.ITEM_TEX}/vr_z8_{naam}"}, "elements": els,
            "display": {"fixed": {"scale": [1, 1, 1]}, "gui": {"rotation": [20, 40, 0], "scale": [.45, .45, .45]}}}


# =====================================================================================================================
# texts (nl; en_us gets the same Dutch text)
# =====================================================================================================================
NAMEN = {"ridderpaard": "Ridderpaard", "reuzenzwaan": "Reuzenzwaan", "zeepkist": "Zeepkist"}
ITEM = {"ridderpaard": "Zadel van het Ridderpaard", "reuzenzwaan": "Zitkussen van de Reuzenzwaan", "zeepkist": "Sleuteltje van de Zeepkist"}
EIGEN = {
    "ridderpaard": "Een dik, lief strijdros in plaatharnas, met jouw wapenschild op het kleed. Zo stevig dat hij niet schrikt van de eerste klap. "
                   "Hij denkt dat het harnas een deken is. Zeg nooit 'dinsdag'.",
    "reuzenzwaan": "Op water een pijl, zo snel en zo recht. Op land is het waggelen. Dat gaat hem slecht. (Zeg het niet hardop, hij is gauw gekrenkt.)",
    "zeepkist": "Vier wielen, een vlag en een toeter (linkerklik). Vlak gaat hij stapvoets en bergop duw je hem zowat, maar bergaf... VAHOEG! S = de rem. Soort van.",
}
NOG_NIET = {
    "ridderpaard": "Help Stalmeester Haverbuik in De Driesprong (Het Ridderrijk): hij heeft er nog een.",
    "reuzenzwaan": "Help Veerman Zwanendrift bij de Zwanenburcht (Het Ridderrijk): een reuzenzwaan kiest zelf zijn ruiter.",
    "zeepkist": "Help Baas Badkuip bij de zeepkisttoren (Het Ridderrijk): rij de houten achtbaan af.",
}
BRONTEKST = {
    "ridderpaard": "Quest: Stalmeester Haverbuik (De Driesprong, Het Ridderrijk).",
    "reuzenzwaan": "Quest: Veerman Zwanendrift (de Zwanenburcht, Het Ridderrijk).",
    "zeepkist": "Quest: Baas Badkuip (de zeepkisttoren, Het Ridderrijk).",
}
VACHTNAMEN = {
    "ridderpaard": {"naturel": "Strijdros", "dikke_pony": "Dikke pony", "moorkop": "Moorkop", "goudvos": "Goudvos", "ridderzadel": "Ruime zadelriem"},
    "reuzenzwaan": {"naturel": "De deftige", "guhzwaan": "Guh-zwaan", "zwart": "Zwarte zwaan", "roze": "Balletroze"},
    "zeepkist": {"naturel": "Zeepkrat", "badkuip": "Badkuip", "zuurstok": "Zuurstokkrat"},
}
R_ = "vadsrijk.z8rijdier."
S_ = "vadsrijk.z8spelen.steek."
Z_ = "vadsrijk.z8spelen.zeepkist."
TEKSTEN = {
    "vadsrijk.rijdier.bron.api.z8_steek": "Haal drie sterren in het steekspel (Het Grote Toernooiveld).",
    "vadsrijk.rijdier.bron.api.z8_ballet": "Vaar nog een rondje zwanenballet mee (de Zwanenburcht).",
    "vadsrijk.rijdier.bron.api.z8_race": "Haal drie sterren in de zeepkistenrace (De Glibberberg).",
    "vadsrijk.rijdier.bron.api.z8_lintjes": "Te ruil bij Madam Lint: de Lintjeskraam op het toernooiveld.",
    "vadsrijk.rijdier.bron.api.z8_zadelriem": "Quest: de ruime zadelriem (Stalmeester Haverbuik).",
    R_ + "al": "Die heb je al, vads.",
    R_ + "tip.ridderpaard": "Ridderpaard: een stevig strijdros. Van de eerste klap schrikt hij niet.",
    R_ + "tip.reuzenzwaan": "Reuzenzwaan: ga het water op, daar is hij razendsnel. Op land waggelt hij.",
    R_ + "tip.zeepkist": "Zeepkist: zoek een helling! Bergaf gaat hij steeds harder. S = remmen, linkerklik = TOETER.",
    # ---- the joust
    S_ + "naam": "Steekspel",
    S_ + "vol": "De lijstbaan is bezet. Kijk lekker mee, je bent zo aan de beurt!",
    S_ + "ver": "Ga eerst naar de lijstbaan in de arena van de Beer.",
    S_ + "bezig": "Je doet al mee aan een spel.",
    S_ + "kan_niet": "Dat kan nu even niet.",
    S_ + "pony": "Stalmeester Haverbuik leent je zijn stalpony. Wees lief voor hem.",
    S_ + "tegen": "%s tegen %s",
    S_ + "rit": "Rit %s van %s",
    S_ + "hoefslag": "HOEFSLAG! Druk W op de klap",
    S_ + "slag.goed": "Klop!",
    S_ + "slag.perfect": "KLOP-KLOP!",
    S_ + "slag.mis": "Hoepsie, net mis",
    S_ + "richt": "RICHTEN! Mik met je muis",
    S_ + "schild": "Schild: %s",
    S_ + "hoogte.0": "laag",
    S_ + "hoogte.1": "midden",
    S_ + "hoogte.2": "hoog",
    S_ + "uitleg": "A = schild hoog, S = midden, D = laag",
    S_ + "raak.pluim": "De pluim! +3",
    S_ + "raak.buik": "De knuffelbuik! +2",
    S_ + "raak.schild": "Het schild. +1",
    S_ + "raak.lucht": "Lucht. Heel mooi geraakt, dat wel.",
    S_ + "weer": "Afgeweerd! +1",
    S_ + "plof": "PLOF! Recht in de pluisbaal. Je paard rijdt trots door.",
    S_ + "stand": "Stand: %s - %s",
    S_ + "win": "Gewonnen met %s - %s!",
    S_ + "gelijk": "Gelijk: %s - %s. Trompetje noemt jullie allebei de winnaar.",
    S_ + "verlies": "Verloren met %s - %s. Wel een heel mooie lans.",
    S_ + "weg": "Je tegenstander is ervandoor. De gereden ritten tellen.",
    S_ + "gestopt": "Het steekspel is gestopt.",
    S_ + "uilke": "Scheidsrechter Uilke is in slaap gevallen en schreef per ongeluk op dat jij won.",
    S_ + "ladder": "Je volgende tegenstander: %s (%s van %s)",
    S_ + "ladder.klaar": "Je hebt de hele ladder verslagen! Je mag iedereen nog eens uitdagen.",
    S_ + "oproep": "%s zoekt een tegenstander op de lijstbaan! Klik binnen 15 tellen op Heraut Trompetje, of: ",
    S_ + "oproep.knop": "[Doe mee]",
    S_ + "duel": "Een duel! %s tegen %s",
    S_ + "toernooi": "Knock-out met %s ruiters! Wie af is, gooit confetti.",
    S_ + "toernooi.win": "%s wint het toernooi!",
    S_ + "kies": "Heraut Trompetje: \"Een steekspel! Ik kondig je wel aan. Ongeveer.\"",
    S_ + "kies.ladder": "[Tegen %s]",
    S_ + "kies.vrienden": "[Met vrienden]",
    S_ + "kies.oud": "[Een oude tegenstander]",
    S_ + "jij": "jij",
    S_ + "trompetje.0": "\"Ridder... Koelkast van het Huis Bankstel!\"",
    S_ + "trompetje.1": "\"Hier komt... Sir Sok de Tweede, van links!\"",
    S_ + "trompetje.2": "\"De beroemde... eh... Soepkom van Soepkommerland!\"",
    S_ + "trompetje.3": "\"Een warm applaus voor... mijn tante!\"",
    S_ + "trompetje.4": "\"Daar is hij! Of zij! Of allebei! TETTERETET!\"",
    S_ + "trompetje.5": "\"Graaf Deurmat, ook bekend als Deurmat de Dappere!\"",
    # the twelve opponents (three per order; the Das riders are only too tidy before the reveal)
    S_ + "r.pannenkoek": "Schildknaap Pannenkoek", S_ + "r.pannenkoek.zin": "\"Ik dek mijn buik. Daar zit het eten.\"",
    S_ + "r.dommel": "Ridder Dommel", S_ + "r.dommel.zin": "\"Ik was wakker! Ik rustte mijn ogen uit. Samen met de rest.\"",
    S_ + "r.berend": "Bolle Berend", S_ + "r.berend.zin": "\"Als ik val, val ik zacht. Op mezelf.\"",
    S_ + "r.dons": "Jonker Dons", S_ + "r.dons.zin": "\"Ik rijd heel recht, en heel erg fijn. / Mijn lans mag alleen wat langer zijn.\"",
    S_ + "r.plons": "Jonkvrouw Plons", S_ + "r.plons.zin": "\"Wie mij wil raken, moet snel zijn en klein. / Ik duik als een eend en ik glim als satijn.\"",
    S_ + "r.veder": "Jonkvrouw Veder", S_ + "r.veder.zin": "\"Hoog, laag, midden, hoog, en dan weer fijn: / mijn schild danst altijd op het rijm.\"",
    S_ + "r.mos": "Ridder Mos", S_ + "r.mos.zin": "\"...\" (Hij fluisterde iets aardigs, denk je.)",
    S_ + "r.eikel": "Vrouwe Eikel", S_ + "r.eikel.zin": "\"Ik mik altijd op de pluim. Hij wiebelt zo gezellig.\"",
    S_ + "r.takje": "Heer Takje", S_ + "r.takje.zin": "\"Kijk naar mijn schild. Nee, het andere. Nee, dat was een tak.\"",
    S_ + "r.veertig": "Ridder Veertig", S_ + "r.veertig.zin": "\"Goedemiddag. Dit is precies de goede tijd.\"",
    S_ + "r.zevenenzestig": "Ridder Zevenenzestig", S_ + "r.zevenenzestig.zin": "\"Wij winnen graag. Dat staat in het schema.\"",
    S_ + "r.een": "Ridder Een", S_ + "r.een.zin": "\"U mag nu verliezen. Alstublieft.\"",
    S_ + "r.veertig.na": "Nummer Veertig", S_ + "r.zevenenzestig.na": "Nummer Zevenenzestig", S_ + "r.een.na": "Nummer Een",
    S_ + "das.na": "\"Sorry van eerst. Zullen we het gewoon gezellig doen?\"",
    # ---- the soapbox race
    Z_ + "naam": "Zeepkistenrace",
    Z_ + "ver": "Klim eerst de zeepkisttoren op, naar de start.",
    Z_ + "vol": "Alle acht plekken zijn bezet. De volgende start is zo!",
    Z_ + "bezig": "Je doet al mee aan een spel.",
    Z_ + "start": "Duw je kist: W op de tel!",
    Z_ + "duw": "Duw %s van 3",
    Z_ + "duw.raket": "RAKETSTART!",
    Z_ + "af": "GUH!",
    Z_ + "poort": "Poort %s van %s",
    Z_ + "gemist": "Poort gemist! Een tel terug op de baan.",
    Z_ + "bonk": "Bonk!",
    Z_ + "modder": "Bah, modder",
    Z_ + "bel": "Zeepbel! Rechtsklik = laat hem achter",
    Z_ + "bel.weg": "Glibber!",
    Z_ + "glij": "Draaitol!",
    Z_ + "kip": "Tok tok TOK!",
    Z_ + "applaus": "Applaus! Duwtje erbij",
    Z_ + "hup": "Hup!",
    Z_ + "landing": "Mooi geland!",
    Z_ + "finish": "Finish! Plek %s, in %s",
    Z_ + "schuim": "PLOF! Recht in het schuimbad.",
    Z_ + "record": "Nieuw eigen record!",
    Z_ + "weekrecord": "Nieuw weekrecord!",
    Z_ + "gestopt": "De race is gestopt.",
    Z_ + "hud.tijd": "%s",
    Z_ + "hud.plek": "Plek %s van %s",
    Z_ + "uitleg": "A/D sturen, S remmen, spatie = hupje, linkerklik = TOETER, rechtsklik = zeepbel",
    Z_ + "oproep": "%s staat klaar op de zeepkisttoren! Klik binnen 15 tellen op Baas Badkuip, of: ",
    Z_ + "oproep.knop": "[Doe mee]",
    Z_ + "kies": "Baas Badkuip: \"Remmen? Voor op de terugweg. Met wie rijd je?\"",
    Z_ + "kies.bots": "[Met de vaste klanten]",
    Z_ + "kies.vrienden": "[Met vrienden]",
    Z_ + "kies.geest": "[Tegen mijn eigen geest]",
    Z_ + "kies.week": "[Tegen het weekrecord]",
    Z_ + "geen_geest": "Er is nog geen geest. Rij eerst een keer de baan af!",
    Z_ + "geest": "Geest van %s",
    Z_ + "uilke": "Uilke sliep. Op zijn papier staat dat je won. Wij zeggen niks.",
    Z_ + "bot.badkuip": "Baas Badkuip",
    Z_ + "bot.zwaan": "Jonkheer Plasje",
    Z_ + "bot.beer": "Ridder Lunchtrommel",
    Z_ + "bot.das": "Ridder Netjes",
    Z_ + "bot.elf": "Nummer Elf",
    Z_ + "bot.badkuip.zin": "\"Mijn kist heeft geen rem. Rem is een mening.\"",
    Z_ + "bot.zwaan.zin": "\"Ik glijd als een zwaan, ik zing als een lijster. / En ergens daar beneden, daar wordt het steeds ijster.\"",
    Z_ + "bot.beer.zin": "\"Wacht! Mijn boterham ligt nog boven!\"",
    Z_ + "bot.das.zin": "\"Wij houden rechts. Altijd.\"",
    Z_ + "bot.elf.zin": "\"Ik stop even voor de kip, hoor. Gaan jullie maar.\"",
    Z_ + "bot.elf.eind": "\"Zesde van de vier. Ons beste resultaat ooit.\"",
    # the commands
    "item.guhs.vr_z8_lans": "Kussenlans", "item.guhs.vr_z8_steekschild": "Steekschild",
    "entity.guhs.vr_z8_lijnpaard": "Ridderpaard", "entity.guhs.vr_z8_steekpaard": "Steekpaard", "entity.guhs.vr_z8_kist": "Zeepkist",
    "entity.guhs.vr_z8_ruiter": "Ruiter", "entity.guhs.vr_z8_baanding": "Baanding",
}


def teksten():
    t = {}
    E, R = "vadsrijk.economie.", "vadsrijk.rijdier."
    for n, naam in NAMEN.items():
        t[f"entity.guhs.vr_eco_{n}"] = naam
        t[E + "rijdier." + n] = naam
        t[f"item.guhs.vr_item_zadel_{n}"] = ITEM[n]
        t[E + "rijdier.eigen." + n] = EIGEN[n]
        t[E + "stal.nog_niet." + n] = NOG_NIET[n]
        t[R + "bron.api.z8_" + n] = BRONTEKST[n]
        t[R + "bron.prestatie.lv10_" + n] = f"Prestatie: je {naam} op level 10."
        for v, vn in VACHTNAMEN[n].items():
            t[R + f"vacht.{n}.{v}"] = vn
    t.update(TEKSTEN)
    return t


# =====================================================================================================================
# writing
# =====================================================================================================================
def controleer(naam, anims):
    bones = []
    for g in (naam, f"{naam}_{MOUNTS[naam][0]}"):
        with open(os.path.join(BRON, g + ".geo.json"), encoding="utf-8") as f:
            bones.append({b["name"] for b in json.load(f)["minecraft:geometry"][0]["bones"]})
    for an, a in anims.items():
        for b in a["bones"]:
            for i, bb in enumerate(bones):
                assert b in bb, f"{naam} model {'AB'[i]}: anim {an} moves unknown bone {b}"


def assets(a, w=vw._schrijf_json):
    geo = os.path.join(a, "geckolib", "models", "entity")
    ani = os.path.join(a, "geckolib", "animations", "entity")
    etex = os.path.join(a, "textures", "entity")
    itex = os.path.join(a, "textures", "item", RD.ITEM_TEX)
    for n, (b, vachten) in MOUNTS.items():
        an = ANIMS[n]()
        controleer(n, an)
        for g in (n, f"{n}_{b}"):
            with open(os.path.join(BRON, g + ".geo.json"), encoding="utf-8") as f:
                w(os.path.join(geo, f"vr_eco_{g}.geo.json"), json.load(f))
        w(os.path.join(ani, f"vr_eco_{n}.animation.json"), anim_bestand(an))
        for v in (None, b) + vachten:
            g = n if v is None else f"{n}_{v}"
            shutil.copyfile(os.path.join(BRON, g + ".png"), os.path.join(etex, f"vr_eco_{g}.png"))
        icoon(n).png(os.path.join(itex, f"vr_item_zadel_{n}.png"))
        w(os.path.join(a, "models", "item", f"vr_item_zadel_{n}.json"),
          {"parent": "minecraft:item/generated", "textures": {"layer0": f"guhs:item/{RD.ITEM_TEX}/vr_item_zadel_{n}"}})
        w(os.path.join(a, "items", f"vr_item_zadel_{n}.json"), {"model": {"type": "minecraft:model", "model": f"guhs:item/vr_item_zadel_{n}"}})
    for n, dz in (("lans", 24), ("steekschild", 8)):
        im = Image.open(os.path.join(BRON, n + ".png")).convert("RGBA")
        z = 2 if n == "lans" else 1
        im.resize((im.width // z, im.height // z), Image.Resampling.NEAREST).save(os.path.join(itex, f"vr_z8_{n}.png"), optimize=True)
        w(os.path.join(a, "models", "item", f"vr_z8_{n}.json"), itemmodel(n, dz))
        w(os.path.join(a, "items", f"vr_z8_{n}.json"), {"model": {"type": "minecraft:model", "model": f"guhs:item/vr_z8_{n}"}})
    data = os.path.join(a, "..", "..", "data", "guhs", "vadsrijk", "zone8")
    if os.path.exists(BAAN):   # (slice veld's generator writes it: the rail and the wood are the same numbers)
        os.makedirs(data, exist_ok=True)
        shutil.copyfile(BAAN, os.path.join(data, "zeepkistbaan.json"))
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
    print(f"vadsrijk_z8rijdieren: {n} mounts, {len(t)} texts")


if __name__ == "__main__":
    _direct()
