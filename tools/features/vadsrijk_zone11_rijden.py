"""
Zone 11 Het Keizerrijk, slice rijden (Java: feature/vadsrijk/zone11/rijdieren): the three mounts Ploegos, Pompdraisine and Formulierenvlieger,
each with an A and a B model (B = a coat with its own model, like zones 8 and 10), their animations, icons and all texts of
vadsrijk.zone11rijden.* (the mounts, the draisine net, Vahoegje's wing rule).

Models and textures come packed from tools/features/z11rijdieren/ (maak_bron.py there: from the approved concept models of
renders-keizerrijk/_bron/wezens, turns converted once to GeckoLib's order); the animations are made here. A and B share one animation file
(same bone names). The provisional draisine net (data/guhs/vadsrijk/zone11/rijdieren/draisinenet.json) is made by z11rijdieren/maak_net.py.
Texts: Dutch, en_us the same Dutch (h.lang(key, v, v)), never a long dash.

Standalone (from the project root): PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_zone11_rijden.py
"""
import json
import os
import shutil
import sys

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
BRON = os.path.join(os.path.dirname(os.path.abspath(__file__)), "z11rijdieren")

# mount -> its B model (a coat with its own geo). Java: Z11Rijdieren.B (same ids)
MOUNTS = {"ploegos": "bloesemos", "pompdraisine": "bloeidraisine", "formulierenvlieger": "kindertekeningvlieger"}


# =====================================================================================================================
# animations (rotation +X = top toward the front (-z), so a leg's foot goes back and a rolling wheel turns +X)
# =====================================================================================================================
def zwaai(bone, lengte, hoek, fase=0.0):
    return golf(bone, lengte, (hoek, 0, 0), fase=fase)


def anims_ploegos():
    idle = samen(golf("body", 3.4, (1.01, 1.012, 1.01), "scale"), zwaai("hoofd", 3.4, 3), golf("tail", 1.6, (0, 0, 12)),
                 golf("juk", 3.4, (0, 0, 1.5)))
    L = 1.0
    stap = samen(zwaai("leg_fl", L, 20), zwaai("leg_br", L, 20), zwaai("leg_fr", L, 20, .5), zwaai("leg_bl", L, 20, .5),
                 golf("body", L / 2, (0, .4, 0), "position"), zwaai("hoofd", L / 2, 4, .25), golf("tail", L / 2, (0, 0, 10)),
                 golf("juk", L / 2, (0, 0, 2.5)))
    G = 0.6
    draf = samen(zwaai("leg_fl", G, 30), zwaai("leg_br", G, 30), zwaai("leg_fr", G, 30, .5), zwaai("leg_bl", G, 30, .5),
                 golf("body", G / 2, (0, .9, 0), "position"), golf("body", G, (1.5, 0, 0)), zwaai("hoofd", G / 2, 6, .25),
                 golf("tail", G / 2, (0, 0, 16)), golf("juk", G / 2, (0, 0, 4)))
    sprong = {"body": {"rotation": kf([(0, (-8, 0, 0))])}, "hoofd": {"rotation": kf([(0, (6, 0, 0))])},
              "leg_fl": {"rotation": kf([(0, (-40, 0, 0))])}, "leg_fr": {"rotation": kf([(0, (-36, 0, 0))])},
              "leg_bl": {"rotation": kf([(0, (30, 0, 0))])}, "leg_br": {"rotation": kf([(0, (34, 0, 0))])},
              "tail": {"rotation": kf([(0, (-30, 0, 0))])}}
    return {"idle": anim(3.4, idle), "hop": anim(L, stap), "ren": anim(G, draf), "sprong": anim(0.5, sprong)}


def anims_pompdraisine():
    wielen = ("wiel_vl", "wiel_vr", "wiel_al", "wiel_ar")

    def rol(L, pomp, hobbel):
        # two guhs pump the see-saw lever: up, down ("een, twee, hak")
        return samen(*(draai_rond(w, L, 360) for w in wielen), golf("hendel", L, (pomp, 0, 0)),
                     golf("body", L / 2, (0, hobbel, 0), "position"))
    idle = samen(golf("hendel", 3.0, (3, 0, 0)), golf("body", 3.0, (0, 0, .4)))
    sprong = samen({"body": {"rotation": kf([(0, (-5, 0, 0))])}, "hendel": {"rotation": kf([(0, (10, 0, 0))])}})
    return {"idle": anim(3.0, idle), "hop": anim(1.0, rol(1.0, 14, .2)), "ren": anim(0.5, rol(0.5, 18, .35)), "sprong": anim(0.5, sprong)}


def anims_formulierenvlieger():
    idle = samen(golf("vlieger", 2.6, (3, 0, 4)), golf("vlieger", 2.6, (0, .5, 0), "position"))
    hop = samen(golf("vlieger", 1.2, (5, 0, 6)), golf("body", 1.2, (0, .6, 0), "position"))
    ren = samen(golf("vlieger", 0.7, (7, 2, 8)), golf("body", 0.7, (0, .8, 0), "position"))
    # gliding: the sheet flutters, the whole kite rocks a little
    zweef = samen(golf("vlieger", 0.5, (6, 3, 10)), golf("body", 1.6, (0, 0, 4)), golf("vlieger", 0.25, (1.0, 1.02, 1.0), "scale"))
    return {"idle": anim(2.6, idle), "hop": anim(1.2, hop), "ren": anim(0.7, ren), "sprong": anim(1.6, zweef)}


ANIMS = {"ploegos": anims_ploegos, "pompdraisine": anims_pompdraisine, "formulierenvlieger": anims_formulierenvlieger}


# =====================================================================================================================
# icons
# =====================================================================================================================
BRUIN, BRUIN_L, HOORN, ROZE, HOUT, HOUT_D, ROOD, IJZER, PAPIER, STEMPEL = (150, 100, 64), (214, 178, 140), (236, 226, 200), (240, 170, 186), \
    (170, 120, 76), (120, 84, 54), (206, 50, 50), (110, 112, 122), (214, 212, 208), (206, 60, 60)


def icoon(naam):
    d = Doek()
    if naam == "ploegos":
        d.rect(5, 6, 14, 11, BRUIN)
        d.rect(5, 12, 6, 14, BRUIN)
        d.rect(12, 12, 13, 14, BRUIN)
        d.rect(1, 4, 6, 9, BRUIN)
        d.rect(1, 8, 5, 10, (236, 200, 196))
        d.px(2, 9, (150, 90, 100))
        d.px(4, 9, (150, 90, 100))
        d.px(2, 6, (30, 22, 30))
        d.px(5, 6, (30, 22, 30))
        d.lijn(1, 3, 0, 1, HOORN)
        d.lijn(6, 3, 7, 1, HOORN)
        d.rect(7, 4, 8, 11, HOUT)
        d.disc(8, 12, 1.2, (240, 200, 70))
        d.rect(9, 6, 13, 7, (160, 80, 60))
    elif naam == "pompdraisine":
        d.rect(1, 7, 14, 10, HOUT)
        d.rect(1, 10, 14, 10, HOUT_D)
        d.px(4, 8, (30, 22, 30))
        d.px(7, 8, (30, 22, 30))
        d.px(5, 9, (220, 120, 140))
        d.rect(7, 3, 8, 7, IJZER)
        d.lijn(3, 3, 12, 2, ROOD)
        d.rect(2, 2, 4, 3, (60, 50, 50))
        d.rect(11, 1, 13, 2, (60, 50, 50))
        for x in (3, 12):
            d.disc(x, 12.5, 2.0, (70, 68, 76))
            d.px(x, 12, IJZER)
    else:
        d.poly([(8, 0), (14, 5), (8, 13), (2, 5)], PAPIER)
        d.lijn(8, 0, 8, 13, HOUT_D)
        d.lijn(2, 5, 14, 5, HOUT_D)
        d.px(6, 4, (30, 22, 30))
        d.px(10, 4, (30, 22, 30))
        d.px(5, 6, (240, 150, 170))
        d.px(11, 6, (240, 150, 170))
        d.lijn(7, 7, 9, 7, (120, 70, 80))
        d.px(4, 8, STEMPEL)
        d.px(11, 9, STEMPEL)
        d.lijn(8, 13, 10, 15, (230, 230, 230))
        d.px(10, 14, STEMPEL)
    d.schaduw()
    return d.rand()


# =====================================================================================================================
# texts (nl; en_us gets the same Dutch text)
# =====================================================================================================================
NAMEN = {"ploegos": "Ploegos", "pompdraisine": "Pompdraisine", "formulierenvlieger": "Formulierenvlieger"}
ITEM = {"ploegos": "Juk van de Ploegos", "pompdraisine": "Pomphendel van de Pompdraisine", "formulierenvlieger": "Touwtje van de Formulierenvlieger"}
EIGEN = {
    "ploegos": "Een bruine os met een houten juk, een koebelletje en een krans van madeliefjes. Traag, maar zo stevig als een schuur: de eerste "
               "klap deert hem niet. Er past nog iemand achterop.",
    "pompdraisine": "Een houten draisine met een guhgezicht, een rode pomphendel en twee bankjes. Op de grond kruipt hij. Maar rij hem een "
                    "oprit op, de buizen op, en hij rijdt vanzelf, sneller dan wat ook. Met z'n tweeen pompen gaat het nog harder.",
    "formulierenvlieger": "Een grote ruitvlieger van afgewezen formulieren, met rode stempels en een getekend guhgezichtje. Je hangt aan het "
                          "kruislat. Hij valt heel langzaam en kan in de lucht nog een keer springen: van een toren zweef je over de halve stad.",
}
NOG_NIET = {
    "ploegos": "Help Boer Voor op De Holle Hoeve (Het Keizerrijk): zijn magere os wil weer ploegen.",
    "pompdraisine": "Help Monteur Spaak in Kamp Lekke Buis (Het Keizerrijk), als de pompen stilstaan.",
    "formulierenvlieger": "Help Vliegermaker Knipsel op het dak van het Stempelpaleis (Het Keizerrijk).",
}
BRONTEKST = {
    "ploegos": "Quest: Boer Voor (De Holle Hoeve, Het Keizerrijk).",
    "pompdraisine": "Quest: Monteur Spaak (Kamp Lekke Buis, Het Keizerrijk).",
    "formulierenvlieger": "Quest: Vliegermaker Knipsel (het Stempelpaleis, Het Keizerrijk).",
}
VACHTNAMEN = {
    "ploegos": {"naturel": "Bruine os", "bloesemos": "Bloesemos"},
    "pompdraisine": {"naturel": "Houten draisine", "bloeidraisine": "Bloeidraisine"},
    "formulierenvlieger": {"naturel": "Grijze formulieren", "kindertekeningvlieger": "Kindertekeningvlieger"},
}
R_ = "vadsrijk.zone11rijden."
D_ = R_ + "draisine."
V_ = R_ + "vleugels."
TEKSTEN = {
    "entity.guhs.vr_zone11_draisinewagen": "Draisinewagen",
    "vadsrijk.voltooiing.hint.rijdier.ploegos": "Quest 'Een os die weer wil ploegen' bij Boer Voor (De Holle Hoeve, Het Keizerrijk)",
    "vadsrijk.voltooiing.hint.rijdier.pompdraisine": "Quest 'Over de buizen' bij Monteur Spaak (Kamp Lekke Buis), na 'Alle kranen dicht'",
    "vadsrijk.voltooiing.hint.rijdier.formulierenvlieger": "Quest 'Een vlieger van formulieren' bij Vliegermaker Knipsel (het dak van het Stempelpaleis), na 'Formulier Nul'",
    "vadsrijk.rijdier.bron.api.zone11_geefronde": "Haal drie sterren in De Geefronde (Stilleveen, Het Keizerrijk).",
    "vadsrijk.rijdier.bron.api.zone11_leidingpuzzel": "Haal drie sterren in De Leidingpuzzel (de pompstations, Het Keizerrijk).",
    "vadsrijk.rijdier.bron.api.zone11_posterplakken": "Haal drie sterren bij Posterplakken (Grauwhoven, Het Keizerrijk).",
    R_ + "al": "Die heb je al, vads.",
    R_ + "tip.ploegos": "Ploegos: traag maar stevig, de eerste klap deert hem niet. Een vriend kan achterop springen (rechtsklik op de os).",
    R_ + "tip.pompdraisine": "Pompdraisine: op de grond traag. Rij een oprit of trap op naar een Vadsleiding en hij gaat de rails op: daar rijdt "
                             "hij vanzelf en sneller dan alles.",
    R_ + "tip.formulierenvlieger": "Formulierenvlieger: hij valt heel langzaam en springt nog een keer in de lucht. Spring van een toren en "
                                   "zweef ver weg.",
    R_ + "leen.verzetsdraisine": "Een verzetsdraisine, van het verzet geleend. Stap je af, dan rolt hij terug naar zijn kamp.",
    R_ + "leen.proefvlieger": "Knipsel houdt de vlieger vast: \"Niet loslaten. Of wel. Dan vliegt hij.\" Hij is nog niet van jou.",
    R_ + "leen.niet": "Hier is niets te leen: alleen in het Vadsrijk.",
    R_ + "vliegersprong": "Je zweeft van de Omroeptoren over de stad. Het papier ritselt. Niemand stempelt je af.",
    D_ + "op": "Op de buis! De draisine rijdt vanzelf. W = pompen, S = remmen, A/D = kies bij een wissel, spatie bij een oprit = eraf.",
    D_ + "tip": "Op de buizen: W = pompen (daarna rolt hij door), S = remmen, achterom kijken en W = keren, A of D = links of rechts bij de "
                "volgende wissel, spatie bij een oprit of trap = eraf, sluipen = lopend afstappen op de buis.",
    D_ + "af": "Van de buis af.",
    D_ + "uit.niet": "Afstappen kan bij een oprit of een trap. Of sluip, dan stap je lopend af op de buis.",
    D_ + "draaischijf": "Een rooster in de muur: verder kan niet. De draaischijf draait je om.",
    D_ + "wissel.links": "Bij de volgende wissel: links.",
    D_ + "wissel.rechts": "Bij de volgende wissel: rechts.",
    D_ + "wissel.om": "Over de wissel!",
    D_ + "dicht": "De buizen zijn nog niet van jou: eerst moeten de pompen stil (Monteur Spaak in Kamp Lekke Buis weet meer).",
    D_ + "leen": "De verzetsdraisine staat klaar. W = pompen. Stap je af, dan rolt hij terug naar zijn kamp.",
    D_ + "geen": "Hier ligt geen buis met een oprit in de buurt.",
    D_ + "rit": "Je hebt het hele buizennet van de gordel afgereden! Monteur Spaak zal trots zijn.",
    V_ + "zone": "%s: %s %%.",
    V_ + "zone_nr": "zone %s",
    V_ + "niet": "Vahoegje kent deze lucht nog niet.%s Kijk in de Gids, bladzijde Vleugels.",
    V_ + "daalt": "Vahoegje kent deze lucht nog niet en daalt zachtjes.",
    V_ + "aan.eilanden": "Je kent de eilanden helemaal. Vahoegje mag nu vliegen boven alle vijf de eilanden!",
    V_ + "aan.vasteland": "Je kent het hele vasteland. Vahoegje mag nu vliegen boven het vasteland, en over de muren van het Keizerrijk!",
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
        t[R + "bron.api.zone11_" + n] = BRONTEKST[n]
        for v, vn in VACHTNAMEN[n].items():
            t[R + f"vacht.{n}.{v}"] = vn
    t.update(TEKSTEN)
    for k, v in t.items():
        assert "—" not in v and "–" not in v, k
    return t


# =====================================================================================================================
# writing
# =====================================================================================================================
def controleer(naam, anims):
    for g in (naam, f"{naam}_{MOUNTS[naam]}"):
        with open(os.path.join(BRON, g + ".geo.json"), encoding="utf-8") as f:
            bones = {b["name"] for b in json.load(f)["minecraft:geometry"][0]["bones"]}
        for an, a in anims.items():
            for b in a["bones"]:
                assert b in bones, f"{g}: anim {an} moves unknown bone {b}"


def assets(a, w=vw._schrijf_json):
    geo = os.path.join(a, "geckolib", "models", "entity")
    ani = os.path.join(a, "geckolib", "animations", "entity")
    etex = os.path.join(a, "textures", "entity")
    itex = os.path.join(a, "textures", "item", RD.ITEM_TEX)
    for d in (geo, ani, etex, itex, os.path.join(a, "models", "item"), os.path.join(a, "items")):
        os.makedirs(d, exist_ok=True)
    for n, b in MOUNTS.items():
        an = ANIMS[n]()
        controleer(n, an)
        for g in (n, f"{n}_{b}"):
            with open(os.path.join(BRON, g + ".geo.json"), encoding="utf-8") as f:
                w(os.path.join(geo, f"vr_eco_{g}.geo.json"), json.load(f))
            shutil.copyfile(os.path.join(BRON, g + ".png"), os.path.join(etex, f"vr_eco_{g}.png"))
        w(os.path.join(ani, f"vr_eco_{n}.animation.json"), anim_bestand(an))
        icoon(n).png(os.path.join(itex, f"vr_item_zadel_{n}.png"))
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
    print(f"vadsrijk_zone11_rijden: {n} mounts, {len(t)} texts")


if __name__ == "__main__":
    _direct()
