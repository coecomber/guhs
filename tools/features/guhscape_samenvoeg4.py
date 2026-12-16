"""
Guhscape (1.14) golf 4, lead merge samenvoeg4 (Java: skill/dorp/DorpItems registers gs_guhlden; see guhscape/CONTRACT_GOLF4.md).

Writes (own pixel art):
  - the one coin of Guhscape, the Guhlden (gs_guhlden): a gold coin with guh ears and a pink heart  -> textures/item, models/item, items/
  - its texts (Dutch; en_us gets the same Dutch, as the brief says)

Standalone (from the project root):
    python tools/features/guhscape_samenvoeg4.py
"""
import json
import os
import sys

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
from guhscape_gevecht import A, ROOT, Doek, ROZE, ROZE_D, item  # noqa: E402

GOUD = (240, 200, 70, 255)
GOUD_D = (190, 140, 40, 255)
GOUD_L = (255, 236, 150, 255)


def guhlden():
    d = Doek()
    # two guh ears on top of the coin
    d.vak(4, 3, 5, 5, GOUD_D)
    d.vak(10, 3, 11, 5, GOUD_D)
    d.p(4, 4, ROZE)
    d.p(11, 4, ROZE)
    d.cirkel(7.5, 9, 5.4, GOUD, GOUD_D)
    d.cirkel(7.5, 9, 3.2, GOUD_L)
    # a small pink heart stamped in the middle
    for x, y in ((6, 8), (7, 9), (8, 9), (9, 8), (6, 9), (9, 9), (7, 10), (8, 10)):
        d.p(x, y, ROZE)
    d.p(7, 11, ROZE_D)
    d.p(8, 11, ROZE_D)
    d.p(5, 7, (255, 255, 255, 255))   # (a shine)
    return d.omlijn()


ICOONTJES = {"gs_guhlden": guhlden}


def teksten():
    return {
        "item.guhs.gs_guhlden": "Guhlden",
        "gui.guhs.guhscape.onderzoek.item.gs_guhlden": "Guhlden! Het geld van Oud-Guhland. Er staan oortjes op, dus het is echt. Rinkel rinkel.",
        # (oefenarena's van baas/baas3: de oefenspullen passen niet in een volle tas)
        "gui.guhs.guhscape.baas.oefen_tas_vol": "Je tas zit vol: %s past er niet in (%s keer). Maak ruimte en kom nog eens binnen, njeg.",
    }


def build(h=None):
    for iid, f in ICOONTJES.items():
        item(iid, f(), False)
    t = teksten()
    if h is not None:
        for k, nl in t.items():
            h.lang(k, nl, nl)
    return t


def _direct():
    t = build()
    p = os.path.join(ROOT, "tools", "lang", "en", "guhscape_samenvoeg4.json")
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
    print(f"guhscape_samenvoeg4: {len(ICOONTJES)} items, {len(t)} texts")


if __name__ == "__main__":
    _direct()
