"""
1.14 Guhscape, slice poppetje (guhscape/rapporten/RAPPORT_poppetje.md). Java: feature/guhscape/poppetje (+ client/).

  build(h)    the creator's texts (nl_nl and en_us both get the Dutch texts, as the Guhscape brief says)

The creator's frame/button textures in assets/guhs/textures/gui/guhscape/poppetje/ are copies of guhscape/ui/textures
(kader_A_48_rand12 -> kader, knop_A_16_rand4 -> knop, knop_roze_A_16_rand4 -> knop_roze, vakje_A_12_rand3 -> vakje) plus
the ear ornament (gs_lib.ear_pair_img 18x13 -> oortje) and the dice (-> dobbelsteen), made with guhscape/ui/_bron.

Standalone (from the project root): PYTHONPATH=tools python tools/features/guhscape_poppetje.py
"""
import json
import os

A = os.path.join("src", "main", "resources", "assets", "guhs")
P = "gui.guhs.guhscape.poppetje."

TEKSTEN = {
    P + "titel": "Maak je guh!",
    P + "onder": "Zo wandel je straks rond in Oud-Guhland.",
    P + "vachtkleur": "Vachtkleur",
    P + "oortjes": "Oortjes",
    P + "outfit": "Startoutfit",
    P + "draaien": "Draaien",
    P + "willekeurig": "Willekeurig",
    P + "klaar": "Klaar!",
    P + "tip1": "Later anders? De kapper in Knabbelstede",
    P + "tip2": "knipt en kleurt je zo weer om.",
    P + "vacht.lila": "Lila",
    P + "vacht.roze": "Roze",
    P + "vacht.wit": "Wit",
    P + "vacht.karamel": "Karamel",
    P + "vacht.choco": "Choco",
    P + "vacht.grijs": "Grijs",
    P + "vacht.mint": "Mint",
    P + "vacht.honing": "Honing",
    P + "vacht.hemel": "Hemelsblauw",
    P + "vacht.nacht": "Nacht",
    P + "oren.rondjes": "Rondjes",
    P + "oren.puntjes": "Puntjes",
    P + "oren.flapoortjes": "Flapoortjes",
    P + "oren.muizenoren": "Muizenoren",
    P + "outfit.boerenkiel": "Boerenkiel",
    P + "outfit.schildknaap": "Schildknaap",
    P + "outfit.kokkie": "Kokkie",
    P + "outfit.tovenaartje": "Tovenaartje",
    P + "outfit.zwerver": "Zwerver",
    P + "opgeslagen": "Je ziet er weer vads uit. Njeg!",
    P + "vergeten": "%s maakt bij de volgende keer inloggen opnieuw een guh.",
}


def build(h=None):
    if h is not None:
        for k, nl in TEKSTEN.items():
            h.lang(k, nl, nl)


def _w(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def _direct():
    _w(os.path.join("tools", "lang", "en", "guhscape_poppetje.json"), dict(TEKSTEN))
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            d = json.load(f)
        d.update(TEKSTEN)
        _w(p, d)
    print(f"guhscape_poppetje: {len(TEKSTEN)} texts")


if __name__ == "__main__":
    _direct()
