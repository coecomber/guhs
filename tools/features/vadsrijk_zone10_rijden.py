"""
Zone 10 De Holle Berg, slice rijden (Java: feature/vadsrijk/zone10/rijdieren): the three mounts Mijnlorre, Rotsbok and Glimrups, each with an A
and a B model (B = a coat with its own model, like zone 8), their animations, icons, glowmasks and all texts of vadsrijk.zone10rijdieren.*.

Models and textures come packed from tools/features/z10rijdieren/ (maak_bron.py there: from the approved concept models of
renders-holleberg/_bron/wezens, turns converted once to GeckoLib's order); the animations are made here. A and B share one animation file
(same bone names). Texts: Dutch, en_us the same Dutch (h.lang(key, v, v)), never a long dash.

Standalone (from the project root): PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_zone10_rijden.py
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
BRON = os.path.join(os.path.dirname(os.path.abspath(__file__)), "z10rijdieren")

# mount -> its B model (a coat with its own geo). Java: Z10Rijdieren.B (same ids)
MOUNTS = {"mijnlorre": "stoomlorre", "rotsbok": "kristalbok", "glimrups": "lila_glimrups"}
#: models with a glowmask (drawn full bright): A = <mount>, B = <mount>_<b>
GLOED = ("mijnlorre", "rotsbok", "rotsbok_kristalbok", "glimrups", "glimrups_lila_glimrups")


# =====================================================================================================================
# animations (rotation +X = top toward the front (-z), so a leg's foot goes back and a rolling wheel turns +X)
# =====================================================================================================================
def zwaai(bone, lengte, hoek, fase=0.0):
    return golf(bone, lengte, (hoek, 0, 0), fase=fase)


def anims_mijnlorre():
    wielen = ("wiel_vl", "wiel_vr", "wiel_al", "wiel_ar")

    def rol(L, hobbel, trap, rook):
        a = samen(*(draai_rond(w, L, 360) for w in wielen), draai_rond("trappers", L, 360))
        return samen(a, golf("body", L / 2, (0, hobbel, 0), "position"), golf("body", L, (.5, 0, 1.2 * hobbel)),
                     golf("hendel", L / 2, (3 * trap, 0, 0)), golf("schoorsteen", L / 2, (1 + .06 * rook, 1 - .05 * rook, 1 + .06 * rook), "scale"))
    idle = samen(golf("body", 3.0, (0, 0, .5)), golf("hendel", 3.0, (2, 0, 0)), golf("schoorsteen", 1.5, (1.03, .97, 1.03), "scale"))
    sprong = samen(*(draai_rond(w, 0.5, 360) for w in wielen), {"body": {"rotation": kf([(0, (-6, 0, 0))])}, "hendel": {"rotation": kf([(0, (8, 0, 0))])}})
    return {"idle": anim(3.0, idle), "hop": anim(0.9, rol(0.9, .3, 1, 1)), "ren": anim(0.45, rol(0.45, .6, 1.5, 2)), "sprong": anim(0.5, sprong)}


def anims_rotsbok():
    idle = samen(golf("body", 3.0, (1.012, 1.008, 1.012), "scale"), zwaai("hoofd", 3.0, 3), golf("tail", 1.2, (0, 0, 9)),
                 {"hoofd": {"rotation": kf([(0, (0, 0, 0)), (1.6, (0, 0, 0)), (1.75, (4, 0, 0)), (1.9, (-2, 0, 0)), (2.05, (4, 0, 0)), (2.2, (0, 0, 0)), (3.0, (0, 0, 0))])}})
    L = 0.8
    stap = samen(zwaai("leg_fl", L, 24), zwaai("leg_br", L, 24), zwaai("leg_fr", L, 24, .5), zwaai("leg_bl", L, 24, .5),
                 golf("body", L / 2, (0, .5, 0), "position"), zwaai("hoofd", L / 2, 3, .25), golf("tail", L / 2, (0, 0, 12)))
    G = 0.5
    # a goat bounds: front legs together, back legs together
    bonk = samen(zwaai("leg_fl", G, 38), zwaai("leg_fr", G, 38, .08), zwaai("leg_bl", G, 36, .5), zwaai("leg_br", G, 36, .58),
                 {"body": {"rotation": kf([(0, (-6, 0, 0)), (G / 2, (6, 0, 0)), (G, (-6, 0, 0))]),
                           "position": kf([(0, (0, .4, 0)), (G / 4, (0, 2.6, 0)), (G / 2, (0, .8, 0)), (3 * G / 4, (0, 0, 0)), (G, (0, .4, 0))])},
                  "hoofd": {"rotation": kf([(0, (6, 0, 0)), (G / 2, (-2, 0, 0)), (G, (6, 0, 0))])},
                  "tail": {"rotation": kf([(0, (-20, 0, 0)), (G / 2, (-34, 0, 0)), (G, (-20, 0, 0))])}})
    sprong = {"body": {"rotation": kf([(0, (-12, 0, 0))])}, "hoofd": {"rotation": kf([(0, (8, 0, 0))])},
              "leg_fl": {"rotation": kf([(0, (-55, 0, 0))])}, "leg_fr": {"rotation": kf([(0, (-50, 0, 0))])},
              "leg_bl": {"rotation": kf([(0, (40, 0, 0))])}, "leg_br": {"rotation": kf([(0, (45, 0, 0))])},
              "tail": {"rotation": kf([(0, (-40, 0, 0))])}}
    return {"idle": anim(3.0, idle), "hop": anim(L, stap), "ren": anim(G, bonk), "sprong": anim(0.4, sprong)}


def anims_glimrups():
    segs = [f"seg{i}" for i in range(6)]

    def kruip(L, hoog, knijp):
        """A wave from the head to the tail: each ring lifts and squeezes a little after the one before it."""
        d = {}
        for i, s in enumerate(segs):
            d.update(golf(s, L, (0, hoog, 0), "position", fase=-i / 6))
            d[s]["scale"] = golf(s, L, (1 - .02 * knijp, 1 + .05 * knijp, 1 - .08 * knijp), "scale", fase=-i / 6)[s]["scale"]
        return samen(d, golf("hoofd", L, (3 * knijp, 0, 2 * knijp), fase=.1), golf("zadel", L, (0, hoog * .6, 0), "position", fase=-1 / 6))
    idle = samen({s: {"scale": golf(s, 3.2, (1.01, 1.02, 1.01), "scale", fase=-i / 12)[s]["scale"]} for i, s in enumerate(segs)},
                 golf("hoofd", 3.2, (0, 6, 2)))
    sprong = samen({s: {"position": kf([(0, (0, -.6 * i, 0))])} for i, s in enumerate(segs)}, {"hoofd": {"rotation": kf([(0, (-8, 0, 0))])}})
    return {"idle": anim(3.2, idle), "hop": anim(1.2, kruip(1.2, 1.2, 1)), "ren": anim(0.7, kruip(0.7, 1.8, 1.5)), "sprong": anim(0.4, sprong)}


ANIMS = {"mijnlorre": anims_mijnlorre, "rotsbok": anims_rotsbok, "glimrups": anims_glimrups}


# =====================================================================================================================
# icons
# =====================================================================================================================
HOUT, HOUT_D, IJZER, LAMP, WIT, HOORN, GROEN, GROEN_L, GLIM = (176, 122, 74), (126, 86, 52), (90, 92, 102), (255, 214, 120), (244, 240, 232), \
    (214, 196, 160), (126, 196, 96), (196, 232, 150), (150, 250, 190)


def icoon(naam):
    d = Doek()
    if naam == "mijnlorre":
        d.rect(2, 6, 13, 11, HOUT)
        d.rect(2, 6, 13, 6, HOUT_D)
        d.rect(2, 9, 13, 9, IJZER)
        d.px(5, 8, (30, 22, 30))
        d.px(9, 8, (30, 22, 30))
        d.px(5, 7, (90, 170, 240))
        d.px(9, 7, (90, 170, 240))
        d.px(7, 10, (220, 120, 140))
        d.rect(12, 1, 12, 6, HOUT_D)
        d.rect(10, 1, 11, 1, HOUT_D)
        d.rect(9, 2, 11, 4, LAMP)
        for x in (4, 11):
            d.disc(x, 12.5, 2.0, IJZER)
            d.px(x, 12, (150, 150, 160))
    elif naam == "rotsbok":
        d.rect(4, 7, 12, 11, WIT)
        d.rect(4, 12, 5, 14, WIT)
        d.rect(11, 12, 12, 14, WIT)
        d.rect(1, 4, 5, 8, WIT)
        d.rect(2, 9, 3, 10, (226, 222, 214))
        d.lijn(2, 4, 4, 1, HOORN)
        d.lijn(4, 1, 6, 2, HOORN)
        d.lijn(6, 2, 6, 4, HOORN)
        d.px(2, 6, (30, 22, 30))
        d.px(2, 5, (90, 170, 240))
        d.rect(7, 6, 10, 7, (178, 74, 60))
        d.rect(12, 8, 13, 10, LAMP)
    else:
        for i, x in enumerate((11, 8, 5)):
            d.disc(x, 10, 2.6, GROEN if i % 2 == 0 else (114, 178, 87))
            d.px(x, 7, GLIM)
        d.disc(3, 8, 3.0, GROEN)
        d.rect(1, 11, 13, 12, GROEN_L)
        d.px(2, 7, (30, 22, 30))
        d.px(4, 7, (30, 22, 30))
        d.lijn(2, 5, 1, 2, (82, 128, 63))
        d.lijn(4, 5, 5, 2, (82, 128, 63))
        d.px(1, 1, GLIM)
        d.px(5, 1, GLIM)
        d.rect(6, 6, 8, 7, (160, 100, 60))
    d.schaduw()
    return d.rand()


# =====================================================================================================================
# texts (nl; en_us gets the same Dutch text)
# =====================================================================================================================
NAMEN = {"mijnlorre": "Mijnlorre", "rotsbok": "Rotsbok", "glimrups": "Glimrups"}
ITEM = {"mijnlorre": "Remhendel van de Mijnlorre", "rotsbok": "Halster van de Rotsbok", "glimrups": "Zitje van de Glimrups"}
EIGEN = {
    "mijnlorre": "Een houten mijnlorre met oortjes, een lantaarn en een remhendel die vooral voor de sier is. Snel op paden, treden en rails, "
                 "en op een rail rijdt hij helemaal vanzelf. In het gras piept hij een beetje.",
    "rotsbok": "Een ruige witte berggeit met krulhoorns en een sikje. Een richel van drie blokken? Daar stapt hij gewoon op, zonder te springen. "
               "Naar boven is makkelijk, zegt Steil. Naar beneden ook, zegt de bok.",
    "glimrups": "Een dikke rups met zes ringen vol gloeivlekken. Traag, maar rij tegen een muur en hij kruipt er zo tegenop. "
                "Hij gloeit, dus in de donkerste gang zie je nog waar je zit.",
}
NOG_NIET = {
    "mijnlorre": "Help Lorriemeester Remmeloos in Dieptal (De Holle Berg): ergens in een zijgang staat een oude lorrie die nog een keer wil rijden.",
    "rotsbok": "Help Geitenhoeder Steil op de noordoostflank, buiten De Grenspoort (De Holle Berg): de bokken staan te mekkeren.",
    "glimrups": "Help Hartwachtster Zoemtoon in De Kristalkathedraal (De Holle Berg), als het Bergeshart weer zoemt.",
}
BRONTEKST = {
    "mijnlorre": "Quest: Lorriemeester Remmeloos (Dieptal, De Holle Berg).",
    "rotsbok": "Quest: Geitenhoeder Steil (de noordoostflank, De Holle Berg).",
    "glimrups": "Quest: Hartwachtster Zoemtoon (De Kristalkathedraal, De Holle Berg).",
}
VACHTNAMEN = {
    "mijnlorre": {"naturel": "Houten lorre", "stoomlorre": "Trap-stoomlorre"},
    "rotsbok": {"naturel": "Ruige witte", "kristalbok": "Kristalbok"},
    "glimrups": {"naturel": "Groene gloed", "lila_glimrups": "Lila kristalrups"},
}
R_ = "vadsrijk.zone10rijdieren."
TEKSTEN = {
    "vadsrijk.rijdier.bron.api.zone10_lorrierace": "Haal drie sterren in de Lorrierace (Dieptal, De Holle Berg).",
    "vadsrijk.rijdier.bron.api.zone10_uitkijk": "Kijk uit vanaf alle zeven uitkijkpunten van De Holle Berg.",
    "vadsrijk.rijdier.bron.api.zone10_kristalstemmen": "Haal drie sterren bij Kristalstemmen (De Kristalkathedraal, De Holle Berg).",
    R_ + "al": "Die heb je al, vads.",
    R_ + "tip.mijnlorre": "Mijnlorre: snel op paden, treden en rails. Rij een rail op en hij rijdt vanzelf. S = remhendel, spatie = eraf hupsen, "
                          "achterom kijken en W = keren.",
    R_ + "tip.rotsbok": "Rotsbok: een richel tot drie blokken hoog stapt hij gewoon op, zonder te springen.",
    R_ + "tip.glimrups": "Glimrups: rij tegen een muur en hij kruipt omhoog, tot zes blokken boven de grond. Traag, maar hij gloeit.",
    R_ + "leen.verzetslorrie": "De verzetslorrie staat klaar. Op de rails rijdt hij vanzelf. Stap je uit, dan rolt hij terug naar zijn plek.",
    R_ + "leen.knarretje": "Knarretje piept: hij wil rijden! Hij is nog niet van jou. Stap je uit, dan wacht hij weer in zijn zijgang.",
    R_ + "leen.niet": "Hier is geen lorrie te leen: alleen in De Holle Berg.",
    R_ + "spoor": "Op de rails! De lorrie rijdt vanzelf.",
    R_ + "lorrielijn": "De hele lorrielijn afgereden, van Onderdak tot Dieptal!",
    R_ + "klimverbod": "Hier klimt de Glimrups niet: de Mika's van De Grote Pers kijken mee.",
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
        t[R + "bron.api.zone10_" + n] = BRONTEKST[n]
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
    for g in GLOED:
        shutil.copyfile(os.path.join(BRON, g + "_glowmask.png"), os.path.join(etex, f"vr_eco_{g}_glowmask.png"))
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
    print(f"vadsrijk_zone10_rijden: {n} mounts, {len(t)} texts")


if __name__ == "__main__":
    _direct()
