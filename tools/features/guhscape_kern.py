"""
1.14 Guhscape POC, kern slice (guhscape/CONTRACT_POC.md). Java: feature/guhscape (GuhscapeFeature, kern/, actie/, wereld/, mob/,
client/). Hand-written data files: data/guhs/dimension/guhscape.json, dimension_type/guhscape.json, worldgen/biome/guhscape.json.

  build(h)    the retro guh-pc (placeholder model + textures, blockstate, item, loot table) and the kern's texts

Standalone (from the project root): PYTHONPATH=tools python tools/features/guhscape_kern.py
(writes only the kern's own files; nl_nl and en_us both get the Dutch texts, as the Guhscape brief says)
"""
import json
import os

from PIL import Image, ImageDraw

A = os.path.join("src", "main", "resources", "assets", "guhs")
D = os.path.join("src", "main", "resources", "data", "guhs")
TEX = os.path.join(A, "textures", "block")

# key -> Dutch text (en_us gets the same)
TEKSTEN = {
    "block.guhs.retro_guhpc": "Retro guh-pc",
    "entity.guhs.gs_kip": "Kip",
    "gui.guhs.guhscape.al_binnen": "Je bent al in Guhscape.",
    "gui.guhs.guhscape.niet_vanuit_vadsrijk": "Log eerst uit het Vadsrijk: de retro guh-pc werkt alleen thuis.",
    "gui.guhs.guhscape.niet_vanuit_guhpixel": "Vanuit de Guhpixel-lobby kun je niet inloggen. Ga eerst naar huis.",
    "gui.guhs.guhscape.storing": "Storing! Oud-Guhland is niet te bereiken.",
    "gui.guhs.guhscape.welkom_eerste": "Welkom in Oud-Guhland, vads! Klik om te lopen, rechtsklik voor meer opties.",
    "gui.guhs.guhscape.welkom": "Welkom terug in Oud-Guhland.",
    "gui.guhs.guhscape.flauw": "Oh njeg, je bent flauwgevallen! Je wordt wakker bij het begin. De kip lacht je uit.",
    "gui.guhs.guhscape.inventaris_vol": "Je inventaris is vol.",
    "gui.guhs.guhscape.kan_er_niet_bij": "Daar kan je pootje niet bij.",
    "gui.guhs.guhscape.boom.boom": "Boom",
    "gui.guhs.guhscape.boom.eik": "Eik",
    "gui.guhs.guhscape.boom.stronk_naam": "Boomstronk",
    "gui.guhs.guhscape.boom.stronk": "Deze boom is al omgehakt.",
    "gui.guhs.guhscape.boom.te_laag.boom": "Je hebt Houthakken-level 1 nodig om deze boom te hakken.",
    "gui.guhs.guhscape.boom.te_laag.eik": "Je hebt Houthakken-level 15 nodig om een eik te hakken.",
    "gui.guhs.guhscape.hout_vol": "Je inventaris is te vol om nog meer hout te dragen.",
    "gui.guhs.guhscape.hakken_begin": "Je begint aan de boom te hakken.",
    "gui.guhs.guhscape.hout_gekregen": "Je hakt wat hout.",
    "gui.guhs.guhscape.bank_dicht": "De bankguh doet een dutje. (De bank komt later!)",
    "gui.guhs.guhscape.onderzoek.kip": "Tok tok. Een kip. Gelukkig geen guh.",
    "gui.guhs.guhscape.onderzoek.boom": "Een gewone boom. Hij ziet er hakbaar uit.",
    "gui.guhs.guhscape.onderzoek.eik": "Een stevige eik. Daar heb je wat ervaring voor nodig.",
    "gui.guhs.guhscape.onderzoek.stronk": "Hier stond ooit een boom. Hij groeit vast weer terug.",
    "gui.guhs.guhscape.onderzoek.loket": "Het bankloket. Er hangt een bordje: 'Even een dutje'.",
    "gui.guhs.guhscape.onderzoek.item.bone": "Botjes. Van een kip, hopelijk.",
    "gui.guhs.guhscape.onderzoek.item.chicken": "Rauwe kip. Eerst bakken, vads.",
    "gui.guhs.guhscape.onderzoek.item.feather": "Veren. Kietel kietel.",
    "gui.guhs.guhscape.onderzoek.item.oak_log": "Een houtblok van een gewone boom.",
    "gui.guhs.guhscape.onderzoek.item.dark_oak_log": "Een stevig blok eikenhout.",
    "gui.guhs.guhscape.menu.kop": "Kies een optie",
    "gui.guhs.guhscape.menu.annuleren": "Annuleren",
    "gui.guhs.guhscape.meer_opties": " / %s meer opties",
    "gui.guhs.guhscape.actie.aanvallen": "Aanvallen",
    "gui.guhs.guhscape.actie.pakken": "Pakken",
    "gui.guhs.guhscape.actie.hakken": "Hakken",
    "gui.guhs.guhscape.actie.bankieren": "Bankieren",
    "gui.guhs.guhscape.actie.onderzoeken": "Onderzoeken",
    "gui.guhs.guhscape.actie.lopen": "Lopen hier",
    "gui.guhs.guhscape.level": "  (level-%s)",
    "gui.guhs.guhscape.loket": "Bankloket",
    "gui.guhs.guhscape.login.titel": "Guhscape",
    "gui.guhs.guhscape.login.logo": "Guhscape",
    "gui.guhs.guhscape.login.onder": "Oud-Guhland wacht op je, vads.",
    "gui.guhs.guhscape.login.klein": "Klik om te lopen. Rechtsklik voor meer. Njeg!",
    "gui.guhs.guhscape.login.inloggen": "Inloggen",
    "gui.guhs.guhscape.login.annuleren": "Annuleren",
}


def _w(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def texturen():
    """16x16 pixel art: the beige casing, the green-on-black screen, the keyboard, the pink ear."""
    os.makedirs(TEX, exist_ok=True)
    kast = Image.new("RGBA", (16, 16), (214, 200, 160, 255))
    d = ImageDraw.Draw(kast)
    d.rectangle([0, 0, 15, 15], outline=(168, 152, 112, 255))
    for x in range(2, 14, 3):
        d.point((x, 13), fill=(150, 136, 100, 255))
    d.point((13, 2), fill=(232, 143, 181, 255))   # (a pink power light)
    kast.save(os.path.join(TEX, "retro_guhpc_kast.png"))

    scherm = Image.new("RGBA", (16, 16), (214, 200, 160, 255))
    d = ImageDraw.Draw(scherm)
    d.rectangle([1, 1, 14, 12], fill=(24, 30, 26, 255), outline=(120, 110, 80, 255))
    groen = (111, 224, 138, 255)
    for y, (x0, x1) in zip((3, 5, 7, 9), ((3, 10), (3, 8), (3, 11), (3, 6))):
        d.line([(x0, y), (x1, y)], fill=groen)
    d.point((12, 9), fill=groen)
    d.rectangle([6, 13, 9, 14], fill=(168, 152, 112, 255))
    scherm.save(os.path.join(TEX, "retro_guhpc_scherm.png"))

    toets = Image.new("RGBA", (16, 16), (200, 186, 146, 255))
    d = ImageDraw.Draw(toets)
    for y in range(2, 14, 3):
        for x in range(1, 15, 2):
            d.point((x, y), fill=(120, 108, 80, 255))
    toets.save(os.path.join(TEX, "retro_guhpc_toets.png"))

    oor = Image.new("RGBA", (16, 16), (214, 200, 160, 255))
    d = ImageDraw.Draw(oor)
    d.rectangle([4, 4, 11, 11], fill=(232, 143, 181, 255))
    oor.save(os.path.join(TEX, "retro_guhpc_oor.png"))


def model():
    def doos(van, tot, kant, boven=None, voor=None):
        faces = {}
        for f in ("north", "east", "south", "west", "up", "down"):
            t = kant
            if f == "up" and boven:
                t = boven
            if f == "north" and voor:
                t = voor
            faces[f] = {"texture": t}
        return {"from": van, "to": tot, "faces": faces}

    return {
        "parent": "minecraft:block/block",
        "textures": {"particle": "guhs:block/retro_guhpc_kast", "kast": "guhs:block/retro_guhpc_kast",
                     "scherm": "guhs:block/retro_guhpc_scherm", "toets": "guhs:block/retro_guhpc_toets", "oor": "guhs:block/retro_guhpc_oor"},
        "elements": [
            doos([2, 0, 1], [14, 1.5, 5], "#kast", boven="#toets"),
            doos([2.5, 0, 5.5], [13.5, 12, 15], "#kast", voor="#scherm"),
            doos([3.5, 12, 9], [6.5, 14.5, 11], "#oor"),
            doos([9.5, 12, 9], [12.5, 14.5, 11], "#oor"),
        ],
    }


def build(h=None):
    texturen()
    _w(os.path.join(A, "models", "block", "retro_guhpc.json"), model())
    _w(os.path.join(A, "blockstates", "retro_guhpc.json"), {"variants": {
        f"facing={f}": ({"model": "guhs:block/retro_guhpc", "y": y} if y else {"model": "guhs:block/retro_guhpc"})
        for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
    _w(os.path.join(A, "items", "retro_guhpc.json"), {"model": {"type": "minecraft:model", "model": "guhs:block/retro_guhpc"}})
    _w(os.path.join(D, "loot_table", "blocks", "retro_guhpc.json"), {
        "type": "minecraft:block",
        "pools": [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": "guhs:retro_guhpc"}],
                   "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    _w(os.path.join(D, "loot_table", "entities", "gs_kip.json"), {"type": "minecraft:entity", "pools": []})
    if h is not None:
        for k, nl in TEKSTEN.items():
            h.lang(k, nl, nl)


def _direct():
    build()
    _w(os.path.join("tools", "lang", "en", "guhscape_kern.json"), dict(TEKSTEN))
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            d = json.load(f)
        d.update(TEKSTEN)
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            json.dump(d, f, indent=2, ensure_ascii=False)
            f.write("\n")
    print(f"guhscape_kern: retro guh-pc (model, 4 textures, blockstate, item, loot), {len(TEKSTEN)} texts")


if __name__ == "__main__":
    _direct()
