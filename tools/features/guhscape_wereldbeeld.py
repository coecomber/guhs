"""
1.14 Guhscape, golf 3 wereldbeeld: the texts of the regions/spots (zone name under the minimap, region titles) and the tooltip.
Java: feature/guhscape/gebied (GsZone, GsGebieden, client/GsZonenaam), feature/guhscape/wereldbeeld/client (GsDaken, GsTooltip,
GsVereisten, GsWereldbeeldClient).

Standalone (from the project root): python tools/features/guhscape_wereldbeeld.py
(nl_nl and en_us both get the Dutch texts, as the Guhscape brief says)
"""
import json
import os

A = os.path.join("src", "main", "resources", "assets", "guhs")
G = "gui.guhs.guhscape.gebied."
W = "gui.guhs.guhscape.wereldbeeld."

TEKSTEN = {
    # regions (KAART.md) + a short motto under the big title
    G + "knabbelstede": "Knabbelstede",
    G + "knabbelstede.motto": "Beginstad aan de Knabbel",
    G + "tikkerdam": "Tikkerdam",
    G + "tikkerdam.motto": "De hoofdstad van de Grote Tikker",
    G + "knorrewoud": "Het Knorrewoud",
    G + "knorrewoud.motto": "Bos, berg en een trillende grond",
    G + "zilte_kust": "De Zilte Kust",
    G + "zilte_kust.motto": "Zout, wind en meeuwen",
    G + "dorre_rand": "De Dorre Rand",
    G + "dorre_rand.motto": "Neem water mee, njeg",
    G + "guhschool": "Guhschool",
    G + "guhschool.motto": "Hier leer je het guh-vak",
    G + "testgebied": "Testgebied",
    G + "testgebied.motto": "Niets is hier echt, behalve de kippen",
    G + "ritme_arena": "Ritme-arena",
    G + "ritme_arena.motto": "Tel mee, en stap op tijd opzij",
    # spots of the test area
    G + "tg_loket": "Bankloket",
    G + "tg_kippenhok": "Kippenhok",
    # spots of Knabbelstede (NAMEN.md)
    G + "hertogsburcht": "Hertogsburcht",
    G + "kippenhof": "Kippenhof",
    G + "kookhuis": "Kookhuis",
    G + "plein": "Het Plein",
    G + "alles_en_nog_wat": "Alles-en-Nog-Wat",
    G + "smidse": "Smidse",
    G + "herberg": "Herberg Het Dikke Vadsje",
    G + "kerkje": "Kerkje van Sint-Hooi",
    G + "terugvindhuisje": "Het Terugvindhuisje",
    G + "moestuin": "Moestuin",
    G + "oefenveldje": "Oefenveldje van de wacht",
    G + "molen": "Molen De Knarsende Wiek",
    G + "graanvelden": "Graanvelden",
    G + "koeienwei": "Koeienwei",
    G + "schapenwei": "Schapenwei",
    G + "hertogsbrug": "Hertogsbrug",
    G + "steiger": "Het Steigertje",
    G + "oostweg": "De Oostweg",
    G + "zuidweg": "De Zuidweg",
    G + "straatjes": "De Straatjes",
    G + "knabbeloever": "Noordoever van de Knabbel",
    # tooltip
    W + "optie_meer": " / %s optie meer",
    W + "opties_meer": " / %s opties meer",
    W + "vereist": "Vereist: %s %s",
    W + "level": "  (level-%s)",
}


def build(h):
    for k, nl in TEKSTEN.items():
        h.lang(k, nl, nl)


def _direct():
    os.makedirs(os.path.join("tools", "lang", "en"), exist_ok=True)
    with open(os.path.join("tools", "lang", "en", "guhscape_wereldbeeld.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(dict(TEKSTEN), f, indent=2, ensure_ascii=False)
        f.write("\n")
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            d = json.load(f)
        d.update(TEKSTEN)
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            json.dump(d, f, indent=2, ensure_ascii=False)
            f.write("\n")
    print(f"guhscape_wereldbeeld: {len(TEKSTEN)} texts")


if __name__ == "__main__":
    _direct()
