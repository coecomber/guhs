"""
1.14 Guhscape, slice stad (Knabbelstede). Java: feature/guhscape/stad (GsStad, DakoortjeBlock, GsStadGuh, GsStadNpcs, ...).
The town itself (structure pieces + GsKnabbelstedeData.java): tools/guhscape/stad/maak_knabbelstede.py.

  build(h)    the block guhs:dakoortje (2 models lila/roze, 4 textures, blockstate with facing x kleur, item, loot table) and the
              town's texts (NPC names, their sample lines from guhscape/verhaal/VERHAAL.md, the wilg, the commands)

Standalone (from the project root): python tools/features/guhscape_stad.py
(writes only this slice's files; nl_nl and en_us both get the Dutch texts, as the Guhscape brief says)
"""
import json
import os
import random

from PIL import Image

A = os.path.join("src", "main", "resources", "assets", "guhs")
D = os.path.join("src", "main", "resources", "data", "guhs")
TEX = os.path.join(A, "textures", "block")

LILA = (195, 160, 205)        # the guh fur (entity/guh.png)
ROZE = (240, 150, 186)        # the pink inside of an ear (as in the concept renders)
ROZE_VACHT = (236, 164, 194)
ROZE_LICHT = (252, 216, 228)

# the NPCs of Knabbelstede (NAMEN.md): id -> (name, [sample lines from verhaal/VERHAAL.md], examine text)
NPCS = {
    "hertog_goedhart": ("Hertog Goedhart", [
        "Ah, een reiziger! Welkom in Knabbelstede. Wij hebben een rivier, een molen en een kok die heel hard kan schrikken.",
        "Hertog zijn is vooral zwaaien. Zwaai je terug? Dank je. Het is eenzaam werk.",
    ], "De heer van de Hertogsburcht. Zijn kroontje staat een tikje scheef van het zwaaien."),
    "kok_puddingbeen": ("Kok Puddingbeen", [
        "Nee. Nee nee nee nee. Nee. Oh, hallo. NEE.",
        "Het gaat prima! Ik stort alleen een beetje in. Dat doe ik elk jaar rond deze tijd.",
    ], "De kok van het Kookhuis. Zijn knietjes bibberen als pudding."),
    "pastoor_prevel": ("Pastoor Prevel", [
        "(fluisterend) Welkom in het kerkje. Begraaf je botjes met respect. Of met een schepje. Allebei mag.",
        "(fluisterend) Het altaar vult je gebed weer bij. Het kost niks. Een schietgebedje is wel netjes.",
    ], "De pastoor van het Kerkje van Sint-Hooi. Hij fluistert alles, ook 'BRAND'."),
    "koopman_allesheb": ("Koopman Allesheb", [
        "Welkom bij Allesheb! Wij hebben alles. Behalve wat jij zoekt, dat is net op.",
        "Een emmer? Natuurlijk! Hier. Hij lekt niet. Niet veel.",
    ], "De koopman van Alles-en-Nog-Wat. Hij heeft alles, zegt hij."),
    "juf_snuitje": ("Juf Snuitje", [
        "Een taakje voor jou: versla twintig kippen. Het turven doe ik wel. Ik heb een krijtje.",
        "Klaar? Knap hoor. Hier zijn je jachtpunten. Spaar ze of verspil ze. Ik turf het allemaal.",
    ], "Een strenge juf met een krijtje en een snuffelneus. Ze turft alles, ook jouw zuchten."),
    "oma_opraap": ("Oma Opraap", [
        "Ik heb niks van jou liggen, schatje. Dat is goed nieuws! Neem toch maar een koekje.",
        "Een kleinigheidje voor de koekjespot, dan krijg je alles terug. Met een koekje erbij. Het koekje is altijd gratis.",
    ], "Een lieve oma-guh met een kruiwagentje en een koekjespot."),
    "boerin_kluwen": ("Boerin Kluwen", [
        "Jij daar! Jij hebt handjes. Kun je breien?",
        "Wol? Ik koop het. Altijd. Je weet nooit wie het koud krijgt.",
    ], "Boerin Kluwen. Ze breit met de snelheid van het licht."),
}

TEKSTEN = {
    "block.guhs.dakoortje": "Dakoortje",
    "entity.guhs.gs_stad_guh": "Guh",
    "gui.guhs.guhscape.actie.praten": "Praten-met",
    "gui.guhs.guhscape.boom.wilg": "Wilg",
    "gui.guhs.guhscape.boom.te_laag.wilg": "Je hebt Houthakken-level 30 nodig om een wilg te hakken.",
    "gui.guhs.guhscape.onderzoek.wilg": "Een treurwilg. Hij hangt maar wat over de Knabbel.",
    "gui.guhs.guhscape.onderzoek.item.jungle_log": "Een blok wilgenhout. Buigzaam, net als jij.",
    "gui.guhs.guhscape.stad.bouwen": "Knabbelstede wordt gebouwd...",
    "gui.guhs.guhscape.stad.gebouwd": "Knabbelstede staat er (%s ms): %s bomen, %s guhs, %s dieren.",
    "gui.guhs.guhscape.stad.check": "Knabbelstede-check: %s",
}
for _id, (_naam, _zinnen, _onderzoek) in NPCS.items():
    TEKSTEN[f"gui.guhs.guhscape.stad.npc.{_id}"] = _naam
    for _i, _z in enumerate(_zinnen):
        TEKSTEN[f"gui.guhs.guhscape.stad.npc.{_id}.zin{_i + 1}"] = _z
    TEKSTEN[f"gui.guhs.guhscape.stad.npc.{_id}.onderzoek"] = _onderzoek


def _w(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def _vacht(kleur, seed):
    """16x16 fur: the colour with soft darker strokes (a few pixels long, downwards) and a light speck here and there."""
    r = random.Random(seed)
    im = Image.new("RGBA", (16, 16), kleur + (255,))
    px = im.load()
    for x in range(16):
        for y in range(16):
            f = 0.94 + 0.08 * r.random()
            px[x, y] = tuple(max(0, min(255, int(c * f))) for c in kleur) + (255,)
    for _ in range(14):
        x, y = r.randrange(16), r.randrange(14)
        for k in range(r.randint(2, 3)):
            if y + k < 16:
                px[x, y + k] = tuple(int(c * 0.86) for c in kleur) + (255,)
    for _ in range(6):
        x, y = r.randrange(16), r.randrange(16)
        px[x, y] = tuple(min(255, int(c * 1.07)) for c in kleur) + (255,)
    return im


def _binnen(kleur, seed):
    """16x16 inside of the ear: the colour, a little lighter in the middle."""
    r = random.Random(seed)
    im = Image.new("RGBA", (16, 16), kleur + (255,))
    px = im.load()
    for x in range(16):
        for y in range(16):
            d = ((x - 7.5) ** 2 + (y - 8) ** 2) ** 0.5 / 11
            f = 1.06 - 0.12 * d + 0.03 * r.random()
            px[x, y] = tuple(max(0, min(255, int(c * f))) for c in kleur) + (255,)
    return im


def texturen():
    os.makedirs(TEX, exist_ok=True)
    _vacht(LILA, 1).save(os.path.join(TEX, "dakoortje_vacht_lila.png"))
    _binnen(ROZE, 2).save(os.path.join(TEX, "dakoortje_binnen_lila.png"))
    _vacht(ROZE_VACHT, 3).save(os.path.join(TEX, "dakoortje_vacht_roze.png"))
    _binnen(ROZE_LICHT, 4).save(os.path.join(TEX, "dakoortje_binnen_roze.png"))


def model(kleur):
    """A guh ear standing on a roof: a rounded plate of fur (taller than a block) with the inside on its north face; the blockstate
    turns it so the inside looks at 'facing'."""
    def doos(van, tot, tex, uv=(4, 4, 12, 12)):
        return {"from": van, "to": tot, "faces": {f: {"texture": tex, "uv": list(uv)} for f in
                                                  ("north", "east", "south", "west", "up", "down")}}
    binnen = doos([3.5, 2, 6], [12.5, 14.5, 6.5], "#binnen", uv=(3.5, 1.5, 12.5, 14))
    binnen["faces"]["north"]["uv"] = [3.5, 1.5, 12.5, 14]
    return {
        "parent": "minecraft:block/block",
        "ambientocclusion": False,
        "textures": {"particle": f"guhs:block/dakoortje_vacht_{kleur}", "vacht": f"guhs:block/dakoortje_vacht_{kleur}",
                     "binnen": f"guhs:block/dakoortje_binnen_{kleur}"},
        "elements": [
            doos([1, 0, 6.5], [15, 11, 9.5], "#vacht", uv=(1, 2, 15, 13)),
            doos([2.5, 11, 6.5], [13.5, 15, 9.5], "#vacht", uv=(2.5, 4, 13.5, 8)),
            doos([4.5, 15, 6.5], [11.5, 17.5, 9.5], "#vacht", uv=(4.5, 6, 11.5, 8.5)),
            binnen,
        ],
        "display": {
            "gui": {"rotation": [20, 200, 0], "translation": [0, -1, 0], "scale": [0.7, 0.7, 0.7]},
            "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.4, 0.4, 0.4]},
            "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [0.6, 0.6, 0.6]},
            "thirdperson_righthand": {"rotation": [75, 225, 0], "translation": [0, 2.5, 0], "scale": [0.375, 0.375, 0.375]},
            "firstperson_righthand": {"rotation": [0, 225, 0], "translation": [0, 0, 0], "scale": [0.4, 0.4, 0.4]},
        },
    }


def build(h=None):
    texturen()
    for kleur in ("lila", "roze"):
        _w(os.path.join(A, "models", "block", f"dakoortje_{kleur}.json"), model(kleur))
    _w(os.path.join(A, "blockstates", "dakoortje.json"), {"variants": {
        f"facing={f},kleur={k}": ({"model": f"guhs:block/dakoortje_{k}", "y": y} if y else {"model": f"guhs:block/dakoortje_{k}"})
        for k in ("lila", "roze") for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
    _w(os.path.join(A, "items", "dakoortje.json"), {"model": {"type": "minecraft:model", "model": "guhs:block/dakoortje_lila"}})
    _w(os.path.join(D, "loot_table", "blocks", "dakoortje.json"), {
        "type": "minecraft:block",
        "pools": [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": "guhs:dakoortje"}],
                   "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    _w(os.path.join(D, "loot_table", "entities", "gs_stad_guh.json"), {"type": "minecraft:entity", "pools": []})
    if h is not None:
        for k, nl in TEKSTEN.items():
            h.lang(k, nl, nl)


def _direct():
    build()
    _w(os.path.join("tools", "lang", "en", "guhscape_stad.json"), dict(TEKSTEN))
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            d = json.load(f)
        d.update(TEKSTEN)
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            json.dump(d, f, indent=2, ensure_ascii=False)
            f.write("\n")
    print(f"guhscape_stad: dakoortje (2 models, 4 textures, blockstate, item, loot), {len(TEKSTEN)} texts")


if __name__ == "__main__":
    _direct()
