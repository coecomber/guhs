"""
1.14 Guhscape golf 3, afronding (lead merge): the few items that were only stubs before the merge and now have one owner.
- gevecht: gs_wilgen_kortboog, gs_wilgen_langboog (finished willow bows), gs_rauwe_kip, gs_rauw_vlees, gs_wolvenvacht (drops)
- quests:  gs_emmer_water, gs_boogpees (spun from flax at the spinning wheel)
- gevecht (round 4): gs_brons_bijl, gs_houten_schild (the Guhschool's starter kit); the practice target's names
Writes item definitions, models, two tinted textures and the Dutch texts (nl_nl and en_us the same, Guhscape brief).

Standalone (from the project root): python tools/features/guhscape_afronding.py
"""
import json
import os

from PIL import Image

A = os.path.join("src", "main", "resources", "assets", "guhs")
TEX = os.path.join(A, "textures", "item")

# id -> (texture, handheld)
MODELLEN = {
    "gs_wilgen_kortboog": ("guhs:item/gs_wilgen_kortboog", True),
    "gs_wilgen_langboog": ("guhs:item/gs_wilgen_langboog", True),
    "gs_rauwe_kip": ("minecraft:item/chicken", False),
    "gs_rauw_vlees": ("minecraft:item/beef", False),
    "gs_wolvenvacht": ("guhs:item/gs_wolvenvacht", False),
    "gs_emmer_water": ("minecraft:item/water_bucket", False),
    "gs_boogpees": ("minecraft:item/string", False),
    "gs_brons_bijl": ("guhs:item/gs_brons_bijl", True),
    "gs_houten_schild": ("guhs:item/gs_houten_schild", False),
}

TEKSTEN = {
    "item.guhs.gs_wilgen_kortboog": "Wilgen kortboog",
    "item.guhs.gs_wilgen_langboog": "Wilgen langboog",
    "item.guhs.gs_rauwe_kip": "Rauwe kip",
    "item.guhs.gs_rauw_vlees": "Rauw vlees",
    "item.guhs.gs_wolvenvacht": "Wolvenvacht",
    "item.guhs.gs_emmer_water": "Emmer water",
    "item.guhs.gs_boogpees": "Boogpees",
    "guhscape.onderzoek.guhs.gs_wilgen_kortboog": "Een buigzame kortboog van wilgenhout. Hij huilt een beetje als je hem spant.",
    "guhscape.onderzoek.guhs.gs_wilgen_langboog": "Een lange boog van wilgenhout. Lang, slank en een tikje dramatisch.",
    "guhscape.onderzoek.guhs.gs_rauwe_kip": "Rauwe kip. Eerst bakken, anders krijg je buikpijn van het tokken.",
    "guhscape.onderzoek.guhs.gs_rauw_vlees": "Rauw vlees. Nog niet eetbaar, wel heel rood.",
    "guhscape.onderzoek.guhs.gs_wolvenvacht": "Een ruige vacht van een wolf. Hij ruikt naar avontuur en natte hond.",
    "guhscape.onderzoek.guhs.gs_emmer_water": "Een emmer vol water. Klotst bij elke stap.",
    "guhscape.onderzoek.guhs.gs_boogpees": "Een strakke pees van gesponnen vlas. Hij zingt als je eraan plukt.",
    "item.guhs.gs_brons_bijl": "Bronzen bijl",
    "item.guhs.gs_houten_schild": "Houten schildje",
    "guhscape.onderzoek.guhs.gs_brons_bijl": "Een bronzen bijltje. Voor bomen, en in nood voor ratten.",
    "guhscape.onderzoek.guhs.gs_houten_schild": "Een rond schildje van planken. Het ruikt nog naar boom.",
    "entity.guhs.gs_oefendoel": "Oefendoel",
    "gui.guhs.guhscape.onderzoek.gs_oefendoel": "Een oefendoel. Het slaat nooit terug, en daar is het heel trots op.",
    "gui.guhs.guhscape.quest.vlas.gesponnen": "Je spint het vlas tot een boogpees. Strak, sterk en een beetje kriebelig.",
}


def _w(path, data):
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def tint(bron, doel, kleur, sterkte):
    """A copy of {bron} with every opaque pixel mixed toward {kleur} by {sterkte} (0..1)."""
    im = Image.open(os.path.join(TEX, bron + ".png")).convert("RGBA")
    px = im.load()
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            if a:
                px[x, y] = (round(r + (kleur[0] - r) * sterkte), round(g + (kleur[1] - g) * sterkte),
                            round(b + (kleur[2] - b) * sterkte), a)
    im.save(os.path.join(TEX, doel + ".png"))


def build():
    tint("gs_eiken_kortboog", "gs_wilgen_kortboog", (186, 176, 96), 0.45)    # pale yellow-green willow
    tint("gs_eiken_langboog", "gs_wilgen_langboog", (186, 176, 96), 0.45)
    tint("gs_wolpluisvachtje", "gs_wolvenvacht", (110, 104, 98), 0.6)        # grey-brown wolf
    tint("gs_brons_strijdbijl", "gs_brons_bijl", (205, 130, 70), 0.15)       # the starter hand axe
    tint("gs_brons_vierkant_schild", "gs_houten_schild", (140, 95, 50), 0.7)  # planks
    for id_, (tex, hand) in MODELLEN.items():
        _w(os.path.join(A, "items", id_ + ".json"), {"model": {"type": "minecraft:model", "model": "guhs:item/" + id_}})
        _w(os.path.join(A, "models", "item", id_ + ".json"),
           {"parent": "minecraft:item/handheld" if hand else "minecraft:item/generated", "textures": {"layer0": tex}})
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "lang", taal + ".json")
        with open(p, encoding="utf-8") as f:
            d = json.load(f)
        d.update(TEKSTEN)
        _w(p, d)


if __name__ == "__main__":
    build()
    print(f"guhscape_afronding: {len(MODELLEN)} items, {len(TEKSTEN)} texts")
