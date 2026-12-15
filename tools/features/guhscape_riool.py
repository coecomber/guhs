"""
Guhscape (1.14) golf 3, slice rattenkoning (Java: feature/guhscape/riool; see guhscape/CONTRACT_GOLF3.md).

Writes (own pixel art):
  - item icons: gs_koningsbotje, gs_kroonkurkenkroontje, gs_kaasbrokje      -> textures/item, models/item, items/
  - every text of the slice (Dutch; en_us gets the same Dutch, as the brief says)
The boss / rat / cheese models are the user's own GeckoLib files, copied as they are to
geckolib/{models,animations}/entity/guhscape/riool/ and textures/entity/guhscape/riool/ (not by this script).

Standalone (from the project root):
    python tools/features/guhscape_riool.py
"""
import json
import os
import sys

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
from guhscape_gevecht import A, ROOT, Doek, ROZE, WIT, item  # noqa: E402

GOUD = (240, 200, 70, 255)
GOUD_D = (190, 140, 40, 255)
KAAS = (250, 210, 90, 255)
KAAS_D = (214, 164, 52, 255)
BOT = (232, 226, 206, 255)
BOT_D = (182, 172, 150, 255)


def koningsbotje():
    d = Doek()
    d.lijn(4, 12, 11, 5, BOT, 2)
    for cx, cy in ((3, 11), (5, 13), (10, 4), (12, 6)):
        d.cirkel(cx, cy, 1.6, BOT)
    d.lijn(5, 12, 11, 6, BOT_D)
    # a tiny bottle-cap crown on the knob
    d.vak(9, 1, 14, 2, GOUD)
    for x, c in ((9, (200, 40, 40, 255)), (11, (40, 90, 200, 255)), (13, (60, 170, 60, 255))):
        d.p(x, 0, c)
    return d.omlijn()


def kroontje():
    d = Doek()
    d.vak(2, 8, 13, 12, GOUD)
    d.vak(2, 12, 13, 12, GOUD_D)
    kurken = [(200, 40, 40, 255), (40, 90, 200, 255), (60, 170, 60, 255), (200, 40, 40, 255), (40, 90, 200, 255)]
    for i, c in enumerate(kurken):
        x = 2 + i * 2 + (i > 2)
        d.vak(x, 5, x + 1, 7, c)
        d.p(x, 4, (230, 230, 230, 255))
    d.p(7, 10, ROZE)
    d.p(8, 10, ROZE)
    return d.omlijn()


def kaasbrokje():
    d = Doek()
    for y in range(5, 13):
        x0 = 2 + max(0, (8 - y)) * 1
        d.vak(x0, y, 13, y, KAAS)
    d.vak(2, 12, 13, 12, KAAS_D)
    for x, y in ((5, 8), (9, 7), (11, 10), (6, 11)):
        d.p(x, y, KAAS_D)
        d.p(x + 1, y, KAAS_D)
    d.lijn(10, 5, 10, 1, WIT)
    d.vak(11, 1, 13, 2, ROZE)
    return d.omlijn()


def teksten():
    return {
        "entity.guhs.gs_rattenkoning": "Rattenkoning",
        "entity.guhs.gs_rioolrat": "Rioolrat",
        "entity.guhs.gs_zwermratje": "Zwermratje",
        "entity.guhs.gs_kaasbrok": "Kaasbrok",
        "item.guhs.gs_koningsbotje": "Koningsbotje",
        "item.guhs.gs_kroonkurkenkroontje": "Kroonkurkenkroontje",
        "item.guhs.gs_kaasbrokje": "Kaasbrokje",
        "gui.guhs.guhscape.onderzoek.gs_rattenkoning": "Een enorme rat met een kroontje van kroonkurken. Het staat scheef, maar zeg dat maar niet hardop.",
        "gui.guhs.guhscape.onderzoek.item.gs_koningsbotje": "Een koninklijk botje. Er zit nog een kroonkurkje aan vast.",
        "gui.guhs.guhscape.onderzoek.item.gs_kroonkurkenkroontje": "Het kroontje van de Rattenkoning. Wie het draagt, heet voortaan Rattenvorst.",
        "gui.guhs.guhscape.onderzoek.item.gs_kaasbrokje": "Gatenkaas uit het riool. Eetbaar, als je niet te lang nadenkt.",
        "gui.guhs.guhscape.riool.onderzoek.rioolrat": "Hij ruikt naar riool. Hij vindt dat jij naar riool ruikt.",
        "gui.guhs.guhscape.riool.onderzoek.zwermratje": "Hofpersoneel van de koning, met een kroonkurk als hoedje.",
        "gui.guhs.guhscape.riool.onderzoek.kaasbrok": "Een brok gatenkaas met een roze vlaggetje. De koning heeft er al een oogje op.",
        "gui.guhs.guhscape.riool.welkom": "Je klimt Het Riool onder Tikkerdam in. Het ruikt naar oude kaas en avontuur.",
        "gui.guhs.guhscape.riool.wakker": "De Rattenkoning schrikt wakker en zet zijn kroontje recht. Hij is niet blij.",
        "gui.guhs.guhscape.riool.fase3": "De Rattenkoning stampt woedend en waggelt naar het midden!",
        "gui.guhs.guhscape.riool.kaas": "De Rattenkoning gooit een kaasbrok in de kamer. Trap hem weg voordat hij erbij is!",
        "gui.guhs.guhscape.riool.kaas_weg": "De Rattenkoning snuffelt verbaasd: waar is zijn kaas gebleven?",
        "gui.guhs.guhscape.riool.zwerm": "Een rattenzwerm piept uit de roosters!",
        "gui.guhs.guhscape.riool.flauw": "Je valt flauw en wordt wakker bij de ingang van het riool. Je spullen heb je nog: dit is maar oefenen.",
        "gui.guhs.guhscape.riool.kc": "Je Rattenkoning-killcount is: %s.",
        "gui.guhs.guhscape.riool.kroon": "%s vond het Kroonkurkenkroontje! Titel verdiend: Rattenvorst.",
        "gui.guhs.guhscape.riool.kaas_bezet": "Daar zitten de tanden van de koning al in. Njeg.",
        "gui.guhs.guhscape.riool.kaas_getrapt": "Je trapt de kaasbrok het rioolwater in. Plons!",
        "gui.guhs.guhscape.riool.kaas_gepakt": "Je pakt de kaasbrok op. Mooi niet voor de koning.",
        "gui.guhs.guhscape.riool.kaas_vol": "Je inventaris zit vol.",
        "gui.guhs.guhscape.riool.fase": "Fase %s",
        "gui.guhs.guhscape.riool.teller.klap": "Klap",
        "gui.guhs.guhscape.riool.teller.magie": "Magie",
        "gui.guhs.guhscape.riool.teller.boog": "Boog",
        "gui.guhs.guhscape.riool.teller.puin": "Puin",
        "gui.guhs.guhscape.riool.teller.kaas": "Kaas!",
        "gui.guhs.guhscape.riool.teller.zwerm": "Zwerm",
        "gui.guhs.guhscape.riool.actie.trappen": "Wegtrappen",
        "gui.guhs.guhscape.riool.actie.pakken": "Oppakken",
    }


def build(h=None):
    item("gs_koningsbotje", koningsbotje(), False)
    item("gs_kroonkurkenkroontje", kroontje(), False)
    item("gs_kaasbrokje", kaasbrokje(), False)
    t = teksten()
    if h is not None:
        for k, nl in t.items():
            h.lang(k, nl, nl)
    return t


def _direct():
    t = build()
    p = os.path.join(ROOT, "tools", "lang", "en", "guhscape_riool.json")
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8", newline="\n") as f:
        json.dump(dict(t), f, indent=2, ensure_ascii=False)
        f.write("\n")
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            d = json.load(f)
        d.update(t)
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            json.dump(d, f, indent=2, ensure_ascii=False)
            f.write("\n")
    print(f"guhscape_riool: 3 items, {len(t)} texts")


if __name__ == "__main__":
    _direct()
