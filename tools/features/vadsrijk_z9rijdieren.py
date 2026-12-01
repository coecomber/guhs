"""
Zone 9 "Het Opengeslagen Boek", slice rijden: the two mounts Pompoenkoets and Voorleesboek, their animations, icons and texts
(vadsrijk.z9rijdier.*). Java: feature/vadsrijk/zone9/rijdieren.

Models and textures come packed from tools/features/z9rijdieren/ (maak_bron.py there: from the approved concept models, turns converted once to
GeckoLib's order); the animations are made here. Texts: Dutch, en_us the same Dutch (h.lang(key, v, v)).

Standalone (from the project root): PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_z9rijdieren.py
"""
import json
import math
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

kf, anim, anim_bestand, draai_rond = vw.kf, vw.anim, vw.anim_bestand, Z7.draai_rond
BRON = os.path.join(os.path.dirname(os.path.abspath(__file__)), "z9rijdieren")
MOUNTS = ("pompoenkoets", "voorleesboek")


# =====================================================================================================================
# animations: every channel a function of the phase f (0..1 over the loop), sampled; several waves on one bone add up
# =====================================================================================================================
def s(f, fase=0.0, keer=1):
    return math.sin(2 * math.pi * (keer * f + fase))


class Beweging:
    def __init__(self, lengte, n=16):
        self.l, self.n, self.k = lengte, n, {}

    def zet(self, bone, kanaal, f):
        self.k.setdefault(bone, {}).setdefault(kanaal, []).append(f)
        return self

    def rot(self, bone, f):
        return self.zet(bone, "rotation", f)

    def pos(self, bone, f):
        return self.zet(bone, "position", f)

    def sch(self, bone, f):
        return self.zet(bone, "scale", f)

    def anim(self, extra=None):
        uit = {}
        for b, kan in self.k.items():
            for naam, fs in kan.items():
                pts = []
                for i in range(self.n + 1):
                    v = [1.0, 1.0, 1.0] if naam == "scale" else [0.0, 0.0, 0.0]
                    for g in fs:
                        w = g(i / self.n)
                        v = [a * c if naam == "scale" else a + c for a, c in zip(v, w)]
                    pts.append((round(i / self.n * self.l, 4), tuple(round(a, 3) for a in v)))
                if all(p[1] == pts[0][1] for p in pts):
                    pts = pts[:1]
                uit.setdefault(b, {})[naam] = kf(pts)
        for b, kan in (extra or {}).items():
            uit.setdefault(b, {}).update(kan)
        return anim(self.l, uit)


def muizen(m, hoek, hup, keer):
    """The two mice: on the trot (hoek = how far the feet swing, keer = steps per loop) or sitting (hoek 0)."""
    for q, fase in (("l", 0.0), ("r", .5)):
        p = f"m{q}_"
        if hoek:
            for voet, g in (("foot_fl", 0), ("foot_br", 0), ("foot_fr", .5), ("foot_bl", .5)):
                m.rot(p + voet, lambda f, g=g: (hoek * s(f, fase + g, keer), 0, 0))
                m.pos(p + voet, lambda f, g=g: (0, max(0, .8 * s(f, fase + g + .25, keer)), 0))
            m.pos(p + "body", lambda f: (0, hup * abs(s(f, fase, keer)), 0))
            m.rot(p + "body", lambda f: (3 * s(f, fase + .1, keer), 0, 0))
            m.rot(p + "tail", lambda f: (-10, 14 * s(f, fase, keer), 0))
            m.rot(p + "ear_left", lambda f: (-14 - 8 * s(f, fase, 2 * keer), 0, 0)).rot(p + "ear_right", lambda f: (-14 - 8 * s(f, fase, 2 * keer), 0, 0))
        else:
            m.sch(p + "body", lambda f: (1 + .02 * s(f, fase, 2), 1 - .02 * s(f, fase, 2), 1))
            m.rot(p + "head", lambda f: (-5 * max(0, s(f, fase, 3)), 14 * s(f, fase), 0))
            m.rot(p + "tail", lambda f: (0, 14 * s(f, fase, 2), 0))
            m.rot(p + "ear_left", lambda f: (0, 0, 9 * max(0, s(f, fase, 4)))).rot(p + "ear_right", lambda f: (0, 0, -9 * max(0, s(f, fase + .3, 4))))


def anims_pompoenkoets():
    wielen = ("wiel_vl", "wiel_vr", "wiel_al", "wiel_ar")

    def rol(L, rondes, hobbel, hoek, hup, keer):
        m = Beweging(L)
        m.pos("body", lambda f: (0, hobbel * (.5 + .5 * s(f, .1, 2)), 0))
        m.rot("body", lambda f: (.7 * hobbel * s(f, 0, 2), 0, 1.2 * hobbel * s(f, .2)))
        m.sch("body", lambda f: (1 + .006 * s(f, .6, 2), 1 - .008 * s(f, .6, 2), 1 + .006 * s(f, .6, 2)))
        muizen(m, hoek, hup, keer)
        # (cheese wheels are not quite round: a wheel bobs a little as it turns)
        extra = {}
        for i, w in enumerate(wielen):
            extra.update(draai_rond(w, L, 360 * rondes))
            extra[w]["position"] = kf([(0, (0, 0, 0)), (L / 4, (0, .35 * (i % 2), 0)), (L / 2, (0, 0, 0)), (3 * L / 4, (0, .35 * (1 - i % 2), 0)), (L, (0, 0, 0))])
        return m.anim(extra)
    idle = Beweging(4.0, 24)
    idle.sch("body", lambda f: (1 + .01 * s(f, 0, 2), 1 - .012 * s(f, 0, 2), 1 + .01 * s(f, 0, 2)))   # (it breathes: it is nervous about midnight)
    idle.rot("body", lambda f: (0, 0, .5 * s(f)))
    muizen(idle, 0, 0, 1)
    lucht = Beweging(0.8)
    lucht.rot("body", lambda f: (-6, 0, 1.2 * s(f)))
    lucht.sch("body", lambda f: (.98, 1.03, .98))
    muizen(lucht, 46, 1.2, 2)
    e = {}
    for w in wielen:
        e.update(draai_rond(w, 0.8, 360))
        e[w]["position"] = kf([(0, (0, -1.2, 0))])
    return {"idle": idle.anim(), "hop": rol(0.9, 1, .5, 34, .9, 2), "ren": rol(0.72, 2, 1.0, 48, 1.7, 2), "sprong": lucht.anim(e)}


def anims_voorleesboek():
    def boek(L, helft, blad, plat, kop, oor, staart, letters):
        """helft / blad = how far halves and pages flap, plat = the pages lean back (degrees), letters = falls per loop."""
        m = Beweging(L, 24)
        for q, n in ((-1, "l"), (1, "r")):                        # (left: up is minus)
            m.rot("helft_" + n, lambda f, q=q: (0, 0, q * helft * s(f)))
            for i in range(3):
                fase = .10 + .13 * i + (.06 if n == "r" else 0)   # (a page follows the one before it)
                m.rot(f"blad_{n}{i}", lambda f, q=q, i=i, fase=fase: (0, 0, q * (blad * (1 + .25 * i) * s(f, -fase) - plat * (1 + .3 * i))))
            m.rot("oor_" + n, lambda f, q=q, n=n: (-oor * .4, 0, q * oor * s(f, .05 if n == "l" else .3)))
        m.pos("body", lambda f: (0, .5 * kop * s(f, .4), 0))
        m.rot("hoofd", lambda f: (kop * s(f, .2), 0, 0))
        m.rot("tail", lambda f: (staart * .35 * s(f, .35), staart * s(f), 0))
        for k in range(4):
            fase = k / 4
            m.pos(f"letter_{k}", lambda f, fase=fase: (2.2 * s(f, fase), 5 - 12 * ((letters * f + fase) % 1), 0))
            m.sch(f"letter_{k}", lambda f, fase=fase: (max(.02, math.sin(math.pi * ((letters * f + fase) % 1))),) * 3)
            m.rot(f"letter_{k}", lambda f, fase=fase: (0, 40 * s(f, fase), 14 * s(f, fase + .3)))
        return m.anim()
    return {"idle": boek(4.0, 2.0, 3.5, 0, 2.0, 5, 10, 1), "zweef": boek(1.5, 5.0, 9.0, 5, 2.5, 8, 14, 1), "snel": boek(0.84, 7.0, 11.0, 14, 2.0, 12, 18, 1)}


ANIMS = {"pompoenkoets": anims_pompoenkoets, "voorleesboek": anims_voorleesboek}


# =====================================================================================================================
# icons
# =====================================================================================================================
ORANJE, ORANJE_D, GROEN, KAAS, KAAS_D, ROOD = (240, 138, 46), (206, 104, 30), (82, 140, 62), (250, 208, 80), (214, 162, 50), (206, 70, 60)
BLAUW, GOUD, PAPIER, INKT, ROZE = (74, 106, 176), (255, 208, 84), (253, 247, 231), (150, 130, 130), (214, 74, 100)


def icoon(naam):
    d = Doek()
    if naam == "pompoenkoets":
        d.rect(3, 5, 12, 11, ORANJE)
        d.rect(4, 4, 11, 4, ORANJE)
        for x in (5, 8, 11):
            d.rect(x, 5, x, 11, ORANJE_D)
        d.rect(6, 1, 13, 2, GROEN)
        d.rect(8, 0, 11, 0, GROEN)
        d.rect(11, 2, 11, 5, GROEN)
        d.rect(7, 4, 10, 6, (150, 60, 110))
        d.px(4, 7, (30, 22, 30))
        d.px(4, 6, (90, 170, 240))
        for x in (4, 12):
            d.disc(x, 12, 2.6, KAAS)
            d.disc(x, 12, 0.9, ROOD)
            d.px(x + 1, 11, KAAS_D)
    else:
        d.rect(1, 9, 14, 11, BLAUW)
        d.rect(1, 12, 14, 12, GOUD)
        d.rect(2, 7, 7, 9, PAPIER)
        d.rect(8, 7, 13, 9, PAPIER)
        d.lijn(2, 7, 0, 3, PAPIER)
        d.lijn(4, 7, 2, 1, PAPIER)
        d.lijn(6, 7, 5, 2, PAPIER)
        d.lijn(13, 7, 15, 3, PAPIER)
        d.lijn(11, 7, 13, 1, PAPIER)
        d.lijn(9, 7, 10, 2, PAPIER)
        d.rect(6, 5, 9, 10, BLAUW)
        d.rect(6, 7, 9, 7, GOUD)
        d.px(6, 7, (30, 22, 30))
        d.px(9, 7, (30, 22, 30))
        d.px(7, 9, (250, 160, 130))
        d.rect(3, 8, 5, 8, INKT)
        d.rect(10, 8, 12, 8, INKT)
        d.px(4, 14, ROZE)
        d.px(11, 14, ROZE)
    d.schaduw()
    return d.rand()


# =====================================================================================================================
# texts (nl; en_us gets the same Dutch text)
# =====================================================================================================================
NAMEN = {"pompoenkoets": "Pompoenkoets", "voorleesboek": "Voorleesboek"}
ITEM = {"pompoenkoets": "Zitje van de Pompoenkoets", "voorleesboek": "Leeslint van het Voorleesboek"}
EIGEN = {
    "pompoenkoets": "Een pompoen op vier kaaswielen. De muizen hoeven niet te trekken: ze rennen mee omdat ze anders iets missen. De klok achterop staat op "
                    "twaalf, dus het is altijd tijd om naar huis te gaan.",
    "voorleesboek": "Het heeft honderden verhalen verteld, en jij was de eerste die er een terugvertelde. Het zweeft, het glijdt, het klappert met zijn "
                    "bladzijden en het ritselt als het landt. Pas op je staart als het dichtslaat.",
}
NOG_NIET = {
    "pompoenkoets": "Help Toverpeettante Poef in Het Opengeslagen Boek, nadat Guhcinderella eindelijk twaalf uur heeft.",
    "voorleesboek": "Vind alle dertien slotregels van Het Opengeslagen Boek en praat dan met Bladzijdewachter Kantlijn in De Boekenlegger.",
}
BRONTEKST = {
    "pompoenkoets": "Quest: Toverpeettante Poef (Het Opengeslagen Boek).",
    "voorleesboek": "Quest: Bladzijdewachter Kantlijn, na alle dertien slotregels (Het Opengeslagen Boek).",
}
R_ = "vadsrijk.z9rijdier."
TEKSTEN = {
    R_ + "tip.pompoenkoets": "Pompoenkoets: de muizen houden je wel bij. De klok achterop staat op twaalf en loopt dus twee keer per dag precies goed.",
    R_ + "tip.voorleesboek": "Voorleesboek: het zweeft net als een tapijt. W = vaart maken, loslaten = uitglijden, S = remmen, A/D = opzij, spatie = hupje. Kijk eens naar beneden: je kunt lezen!",
    R_ + "nog_slotregels": "Het boek wil nog niet open. Je kent %s van de %s slotregels.",
    R_ + "bong": "BONG! Twaalf uur. De klok achterop heeft gelijk!",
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
        t[R + "bron.api.z9_" + n] = BRONTEKST[n]
    t.update(TEKSTEN)
    return t


# =====================================================================================================================
# writing
# =====================================================================================================================
def assets(a, w=vw._schrijf_json):
    geo = os.path.join(a, "geckolib", "models", "entity")
    ani = os.path.join(a, "geckolib", "animations", "entity")
    etex = os.path.join(a, "textures", "entity")
    itex = os.path.join(a, "textures", "item", RD.ITEM_TEX)
    for n in MOUNTS:
        with open(os.path.join(BRON, n + ".geo.json"), encoding="utf-8") as f:
            g = json.load(f)
        an = ANIMS[n]()
        bones = {b["name"] for b in g["minecraft:geometry"][0]["bones"]}
        for k, v in an.items():
            assert set(v["bones"]) <= bones, (n, k, set(v["bones"]) - bones)
        w(os.path.join(geo, f"vr_eco_{n}.geo.json"), g)
        w(os.path.join(ani, f"vr_eco_{n}.animation.json"), anim_bestand(an))
        shutil.copyfile(os.path.join(BRON, n + ".png"), os.path.join(etex, f"vr_eco_{n}.png"))
        icoon(n).png(os.path.join(itex, f"vr_item_zadel_{n}.png"))
        w(os.path.join(a, "models", "item", f"vr_item_zadel_{n}.json"),
          {"parent": "minecraft:item/generated", "textures": {"layer0": f"guhs:item/{RD.ITEM_TEX}/vr_item_zadel_{n}"}})
        w(os.path.join(a, "items", f"vr_item_zadel_{n}.json"), {"model": {"type": "minecraft:model", "model": f"guhs:item/vr_item_zadel_{n}"}})
    shutil.copyfile(os.path.join(BRON, "pompoenkoets_glowmask.png"), os.path.join(etex, "vr_eco_pompoenkoets_glowmask.png"))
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
    print(f"vadsrijk_z9rijdieren: {n} mounts, {len(t)} texts")


if __name__ == "__main__":
    _direct()
