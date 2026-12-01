"""
piep-ambacht: the crafts and the mood of Het Piep Paradijs (BRIEF_PIEP). Java: feature/vadsrijk/ambacht/PiepHaken (the spots),
feature/vadsrijk/piep/sfeer (sounds, cheese mill, rainbow), feature/vadsrijk/geluid/client/PiepGeluiden (point sounds).

One source for:
  - the icons of the Paradise materials, dishes and drink (the t-ambacht painters);
  - the cheese mill block guhs:pp_kaasmolentje (textures, 4 crank models, blockstate; no item, no loot);
  - sounds.json: the beds vr.geluid.bed/sfeer.paradijs + .feetjes, the loops pp.lus.*, the one-shots pp.los.* (own OGGs from
    tools/vadsrijk/geluid/paradijs_sfeer.py; the squeaks are the mod's real pieppiepmuisje takes, the choir its own Blub song), with
    Dutch subtitles;
  - every text (Dutch; en_us gets the same Dutch).

Standalone (from the project root): PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_pp_ambacht.py
"""
import json
import os

from vadsrijk_economie import Doek, _licht, drankje
import vadsrijk_t_ambacht as T
import vadsrijk_u_ambacht2 as U

A = os.path.join("src", "main", "resources", "assets", "guhs")
SND = os.path.join(A, "sounds", "vadsrijk")
S, PP = "vadsrijk.ambacht.", "vadsrijk.pp_ambacht."
BLOK = "pp_kaasmolentje"

TEKSTEN = {}   # key -> Dutch (en_us gets the same)


def t(k, nl):
    assert k not in TEKSTEN, k
    TEKSTEN[k] = nl


# ---- the materials (same ids and colours as Materialen.java) ----------------------------------------------------------------------
MATERIALEN = {   # id: (painter, colour, Dutch name, flavour)
    "paradijsbloesem": ("bloem", 0xFFB0D8, "Paradijsbloesem", "Een roze bloesem die alleen in Het Piep Paradijs bloeit. Ruikt naar thee en naar een dutje in de zon."),
    "piepkers": ("kers", 0xFF4A7A, "Piepkers", "Een kersje uit de bloesemboomgaard. Piept heel zachtjes als je erin knijpt, vahoeg!"),
    "piepkaasje": ("kaasje", 0xFFD860, "Piepkaasje", "Een rond kaasje uit de Muisjesmolen. De gaatjes zijn precies zo groot als een muizensnuitje."),
    "paradijshoning": ("honing", 0xFFC8A0, "Paradijshoning", "Honing van de bloesembijtjes uit Het Piep Paradijs. Zo zoet dat je er vanzelf van gaat fluisteren."),
    "parelkoi": ("koi", 0xFFF0F4, "Parelkoi", "Een koi met schubben als parels. Woont alleen in het meertje van Het Piep Paradijs en laat zich graag aaien."),
}
ETEN = {   # id: (shape, colour, Dutch)
    "paradijstaartje": ("pudding", 0xFFA8C8, "Paradijstaartje"),
    "piepkaasfondue": ("kom", 0xFFD860, "Piepkaasfondue"),
}
DRANKEN = {"bloesemthee": (0xFFB8D8, "Gebrouwen Bloesemthee", "Bloesemthee")}   # id: (colour, item name, recipe name)
for _id, (_s, _k, _n, _u) in MATERIALEN.items():
    t(f"item.guhs.vr_amb_{_id}", _n)
    t(f"item.guhs.vr_amb_{_id}.uitleg", _u)
for _id, (_s, _k, _nl) in ETEN.items():
    t(f"item.guhs.vr_amb_eten_{_id}", _nl)
    t(S + "recept." + _id, _nl)
for _id, (_k, _nl, _rnl) in DRANKEN.items():
    t(f"item.guhs.vr_amb_drank_{_id}", _nl)
    t(S + "recept." + _id, _rnl)
t(S + "recept.post_oorstrikje", "Roze oorstrikje (naar huis)")
t(S + "vis.paradijs", "Alleen in Het Piep Paradijs. Sst!")
t(S + "boek.hint.vis.paradijs", "Zwemt alleen in een heel geheim meertje (%s). Sst!")
t(S + "boek.cat.plekken.99", "Plekken Piep Paradijs")   # (99 = PiepHaken.ZONE; 8 is Het Ridderrijk)

# ---- the spot groups (PiepHaken) ----------------------------------------------------------------------------------------------------
GROEPEN = {
    "pp_pluk_bloemenvelden": "de bloemenvelden van Het Piep Paradijs",
    "pp_pluk_heuvels": "de heuveltjes met de muizenholletjes",
    "pp_pluk_wolkenweide": "de Wolkenweide",
    "pp_pluk_paddenstoelen": "het paddenstoelenbosje in Het Piep Paradijs",
    "pp_pluk_vakantie": "de bermen van het vakantiehoekje",
    "pp_pluk_theetuin": "de geheime theetuin",
    "pp_pluk_bellendraak": "de open plek bij het bellendraaknest",
    "pp_fruit_boomgaard": "de kersjes van de bloesemboomgaard",
    "pp_fruit_bloesem": "de oudste bomen van de bloesemboomgaard",
    "pp_vis_strandje": "het bubbelstrandje",
    "pp_vis_oever": "de Blub-oever",
    "pp_vis_wensboom": "het water rond het Wensboomeiland",
    "pp_vis_plonsjesrots": "het diepe water bij de Plonsjesrots",
    "pp_vis_westoever": "de westoever van het meertje",
    "pp_vis_sluierval": "de poel onder de Sluierval",
    "pp_korf_boomgaard": "de bloesembijtjes van de boomgaard",
    "pp_korf_bloemenvelden": "de bijtjes van de bloemenvelden",
}
for _id, _nl in GROEPEN.items():
    t(S + "groep." + _id, _nl)

# ---- our own texts --------------------------------------------------------------------------------------------------------------------
t(PP + "naam", "Piep Paradijs")
t(PP + "parelkoi", "Wat glinstert daar? Een %s!")
t(PP + "kaas.draai", "Je draait aan het kaasmolentje (%s van de %s)")
t(PP + "kaas.klaar", "Piep! Er rolt een Piepkaasje uit het molentje.")
t(PP + "kaas.rust", "De melk moet nog even stremmen, njeg. Nog %s tellen.")
t(f"block.guhs.{BLOK}", "Kaasmolentje")
ONDERTITELS = {
    "lus.waterval": "Waterval ruist", "lus.beek": "Beekje kabbelt", "lus.molentje": "Molentje klappert", "lus.blubkoor": "Blubs zingen",
    "los.kopjes": "Kopjes rinkelen", "los.piep": "Muisje piept", "los.feetjes": "Feetjes tinkelen", "los.molen": "Kaasmolentje draait",
}
for _id, _nl in ONDERTITELS.items():
    t(PP + "ondertitel." + _id, _nl)


# ======================================================================================================================
# sounds
# ======================================================================================================================
def _s(naam, vol=1.0, pitch=1.0, w=1, afstand=None):
    d = {"name": naam, "weight": w, "volume": vol, "pitch": pitch}
    if afstand:
        d["attenuation_distance"] = afstand
    return d


def _ev(naam, w, vol, pitch=1.0):
    return {"name": naam, "type": "event", "weight": w, "volume": vol, "pitch": pitch}


P = "guhs:vadsrijk/paradijs/"
LUSSEN = {"waterval": "guhs:waterval/ruis", "beek": P + "lus_beek", "molentje": P + "lus_molentje", "blubkoor": P + "lus_blubkoor"}
LOS = {
    "kopjes": [_s(f"{P}kopje_{i}", 0.8, pt, 1, 14) for i in range(1, 6) for pt in (1.0, 1.08)],
    "piep": [_s(f"guhs:piep_ambient{i}", 0.8, pt, 1, 16) for i in range(1, 6) for pt in (1.0, 1.1)],   # the real mouse squeaks
    "feetjes": [_s(f"{P}feetje_{i}", 0.7, 1.0, 1, 18) for i in range(1, 6)],
    "molen": [_s(f"{P}maal_{i}", 0.8, 1.0, 1, 14) for i in range(1, 4)],
}
# the now-and-then sounds of the two beds (soft)
SFEER = {
    "paradijs": [_s(f"guhs:vadsrijk/sfeer/vogel_{i}", 0.5) for i in (1, 2, 3)]
                + [_s(f"{P}feetje_{i}", 0.22, 1.05) for i in (1, 2)],
    "feetjes": [_s(f"{P}feetje_{i}", 0.45, 1.0, 2) for i in range(1, 6)] + [_s(f"guhs:vadsrijk/sfeer/krekel_{i}", 0.4) for i in (1, 2)]
               + [_ev("guhs:vogels.guh_uiltje", 2, 0.35)],
}


def sounds(d):
    for b in ("paradijs", "feetjes"):
        d[f"vr.geluid.bed.{b}"] = {"sounds": [{"name": f"guhs:vadsrijk/sfeer/bed_{b}"}]}
        d[f"vr.geluid.sfeer.{b}"] = {"sounds": SFEER[b]}
    for k, naam in LUSSEN.items():
        d[f"pp.lus.{k}"] = {"sounds": [{"name": naam, "stream": True}] if k == "blubkoor" else [{"name": naam}],
                            "subtitle": f"{PP}ondertitel.lus.{k}"}
    for k, l in LOS.items():
        d[f"pp.los.{k}"] = {"sounds": l, "subtitle": f"{PP}ondertitel.los.{k}"}


def controleer():
    namen = [os.path.join("sfeer", "bed_" + b) for b in ("paradijs", "feetjes")] + [os.path.join("paradijs", "lus_" + x) for x in ("beek", "molentje", "blubkoor")]
    namen += [os.path.join("paradijs", f"{s}_{i}") for s, n in (("kopje", 5), ("feetje", 5), ("maal", 3)) for i in range(1, n + 1)]
    mis = [n for n in namen if not os.path.exists(os.path.join(SND, n + ".ogg"))]
    if mis:
        raise SystemExit(f"vadsrijk_pp_ambacht: sounds missing: {mis} (run tools/vadsrijk/geluid/paradijs_sfeer.py)")


# ======================================================================================================================
# icons
# ======================================================================================================================
def kers(c):
    """Two cherries on their stalks, one with a tiny mouse face."""
    d = Doek()
    groen = (84, 150, 70)
    d.lijn(5, 9, 9, 2, groen)
    d.lijn(11, 8, 9, 2, groen)
    d.disc(11, 3, 1.6, (120, 200, 96))
    d.disc(11, 10, 3.0, _licht(c, 0.82))
    d.disc(5, 11, 3.6, c)
    d.px(3, 9, _licht(c, 1.5))
    d.px(4, 11, (40, 20, 40))
    d.px(7, 11, (40, 20, 40))
    d.px(3, 12, (255, 170, 200))
    d.px(8, 12, (255, 170, 200))
    d.schaduw()
    return d.rand()


def kaasje(c):
    """A little round cheese with holes, two ears and a snout."""
    d = Doek()
    d.disc(4, 5, 2.2, _licht(c, 0.9))
    d.disc(12, 5, 2.2, _licht(c, 0.9))
    d.px(4, 5, (255, 170, 190))
    d.px(12, 5, (255, 170, 190))
    d.disc(8, 9, 5.0, c)
    d.px(6, 8, (60, 40, 40))
    d.px(10, 8, (60, 40, 40))
    d.px(8, 10, (255, 120, 150))
    for x, y in ((5, 11), (11, 12), (8, 6), (12, 9)):
        d.px(x, y, _licht(c, 0.68))
    d.schaduw()
    return d.rand()


def koi(c):
    """A round pearly koi with pink patches and a pearl on its head."""
    d = Doek()
    d.disc(8, 8, 4.5, c)
    d.poly([(12, 8), (15, 4), (15, 12)], (255, 176, 200))
    d.disc(9, 5, 1.7, (255, 130, 160))
    d.disc(10, 10, 1.5, (255, 150, 120))
    d.px(8, 8, (224, 226, 255))
    d.px(9, 8, (224, 226, 255))
    d.px(6, 4, (200, 240, 255))
    d.px(5, 7, (40, 26, 40))
    d.px(4, 9, (255, 140, 180))
    d.schaduw()
    return d.rand()


SCHILDER = dict(U.SCHILDER)
SCHILDER.update({"kers": kers, "kaasje": kaasje, "koi": koi})


# ======================================================================================================================
# the cheese mill
# ======================================================================================================================
BT = f"guhs:block/{BLOK}/"


def _hout(seed, rand=False):
    import numpy as np
    r = np.random.default_rng(seed)
    d = Doek()
    basis, donker = (214, 160, 116), (172, 118, 82)
    for y in range(16):
        for x in range(16):
            f = 1 + 0.05 * r.standard_normal()
            d.px(x, y, tuple(min(255, v * f) for v in basis))
    for x in (0, 4, 8, 12):
        for y in range(16):
            d.px(x, y, donker)
    if rand:
        for y in (2, 13):
            for x in range(16):
                d.px(x, y, (255, 170, 200))
            for x in range(16):
                d.px(x, y + 1, (210, 120, 158))
    return d


def _voor():
    """The front: the barrel with its pink hoops and a mouse face."""
    d = _hout(3, True)
    d.disc(7.5, 10, 3.6, (236, 228, 226))   # (the face of the model shows rows 6-13)
    d.px(6, 9, (50, 36, 44))
    d.px(9, 9, (50, 36, 44))
    d.px(7, 11, (255, 130, 160))
    d.px(8, 11, (255, 130, 160))
    d.px(5, 10, (255, 190, 206))
    d.px(10, 10, (255, 190, 206))
    d.px(7, 12, (120, 90, 100))
    d.px(8, 12, (120, 90, 100))
    return d


def _boven():
    """The top: a wooden rim round the milk with a floating cheese."""
    d = _hout(5)
    d.disc(7.5, 7.5, 6.2, (250, 246, 236))
    d.disc(7.5, 7.5, 5.0, (255, 252, 244))
    d.disc(10, 10, 1.8, (255, 216, 96))
    d.px(10, 10, (222, 170, 60))
    return d


def _vlak(c, seed):
    import numpy as np
    r = np.random.default_rng(seed)
    d = Doek()
    for y in range(16):
        for x in range(16):
            f = 1 + 0.05 * r.standard_normal()
            d.px(x, y, tuple(min(255, v * f) for v in c))
    return d


def _el(van, tot, tex, zijden=("north", "south", "east", "west", "up", "down"), **extra):
    f = {}
    for z in zijden:
        f[z] = {"texture": extra.get(z, tex)}
    return {"from": list(van), "to": list(tot), "faces": f}


def _model(stand):
    """The mill: a barrel on a foot, mouse ears at the back, the crank on top in one of four quarters (south/west/north/east)."""
    els = [
        _el((2, 0, 2), (14, 2, 14), "#donker"),
        _el((3, 2, 3), (13, 10, 13), "#hout", south="#voor", up="#boven"),
        _el((2, 8, 2), (14, 9, 3), "#roze"), _el((2, 8, 13), (14, 9, 14), "#roze"), _el((2, 8, 3), (3, 9, 13), "#roze"), _el((13, 8, 3), (14, 9, 13), "#roze"),
        # the ears
        _el((3, 9, 2), (6, 13, 3), "#oor"), _el((10, 9, 2), (13, 13, 3), "#oor"),
        # the spout with a little cheese on the front
        _el((6, 2, 13), (10, 3, 15), "#donker"), _el((6.5, 3, 13), (9.5, 4.5, 14.8), "#kaas"),
        # the crank: hub, arm, knob
        _el((7, 10, 7), (9, 12, 9), "#donker"),
    ]
    arm = {0: ((7.4, 11.4, 9), (8.6, 12.4, 13)), 1: ((3, 11.4, 7.4), (7, 12.4, 8.6)), 2: ((7.4, 11.4, 3), (8.6, 12.4, 7)), 3: ((9, 11.4, 7.4), (13, 12.4, 8.6))}[stand]
    knop = {0: (8, 12.5), 1: (3.5, 8), 2: (8, 3.5), 3: (12.5, 8)}[stand]
    els.append(_el(*arm, "#donker"))
    els.append(_el((knop[0] - 0.8, 12.2, knop[1] - 0.8), (knop[0] + 0.8, 14, knop[1] + 0.8), "#roze"))
    return {"parent": "minecraft:block/block",
            "textures": {"particle": BT + "hout", "hout": BT + "hout", "voor": BT + "voor", "boven": BT + "boven", "donker": BT + "donker",
                         "roze": BT + "roze", "oor": BT + "oor", "kaas": BT + "kaas"},
            "elements": els}


def _blok():
    tex = os.path.join(A, "textures", "block", BLOK)
    for naam, doek in (("hout", _hout(3, True)), ("voor", _voor()), ("boven", _boven()), ("donker", _vlak((150, 102, 72), 9)), ("roze", _vlak((255, 160, 196), 11)),
                       ("oor", _vlak((236, 200, 206), 13)), ("kaas", _vlak((255, 214, 96), 15))):
        doek.png(os.path.join(tex, naam + ".png"))
    for s in range(4):
        T._schrijf(os.path.join(A, "models", "block", f"{BLOK}_{s}.json"), _model(s))
    v = {}
    for richting, y in (("south", 0), ("west", 90), ("north", 180), ("east", 270)):
        for s in range(4):
            v[f"facing={richting},stand={s}"] = {"model": f"guhs:block/{BLOK}_{s}", **({"y": y} if y else {})}
    T._schrijf(os.path.join(A, "blockstates", f"{BLOK}.json"), {"variants": v})


def _assets():
    for _id, (s, k, _n, _u) in MATERIALEN.items():
        T._item(f"vr_amb_{_id}", SCHILDER[s](T._hex(k)))
    for _id, (s, k, _n) in ETEN.items():
        T._item(f"vr_amb_eten_{_id}", T.eten(s, T._hex(k)))
    for _id, (k, *_r) in DRANKEN.items():
        T._item(f"vr_amb_drank_{_id}", drankje(T._hex(k)))
    _blok()


def build(h):
    controleer()
    _assets()
    h.patch_json(os.path.join(A, "sounds.json"), sounds)
    for k, nl in TEKSTEN.items():
        h.lang(k, nl, nl)   # (make_v2.lang(key, en, nl): en_us = the Dutch text)


def _direct():
    controleer()
    _assets()
    p = os.path.join(A, "sounds.json")
    with open(p, encoding="utf-8") as f:
        d = json.load(f)
    sounds(d)
    T._schrijf(p, d)
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            data = json.load(f)
        data.update(TEKSTEN)
        T._schrijf(p, data)
    print(f"vadsrijk_pp_ambacht: {len(TEKSTEN)} texts (nl_nl + en_us), {len(MATERIALEN)} materials, the cheese mill, {4 + len(LUSSEN) + len(LOS)} sounds")


if __name__ == "__main__":
    _direct()
