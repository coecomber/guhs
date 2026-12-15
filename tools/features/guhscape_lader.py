"""Guhscape golf 4, agent lader: the texts of the world loader's ways (ingang/uitgang/klimmen/boot of plekken.csv).

Dutch everywhere; en_us gets the same Dutch (BRIEF_ALGEMEEN). Run directly: writes tools/lang/en/guhscape_lader.json and merges the
texts into assets/guhs/lang/{nl_nl,en_us}.json.
"""
import json
import os

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
A = os.path.join(ROOT, "src", "main", "resources", "assets", "guhs")
K = "gui.guhs.guhscape.lader."


def teksten():
    return {
        K + "actie.ingang": "Binnengaan",
        K + "actie.uitgang": "Naar buiten",
        K + "actie.klimmen": "Klimmen",
        K + "actie.boot": "Instappen",
        K + "naam.ingang": "Ingang",
        K + "naam.uitgang": "Uitgang",
        K + "naam.klimmen": "Ladder",
        K + "naam.boot": "Bootje",
        K + "plek.molshopengangen_in": "Enorme molshoop",
        K + "plek.molshopengangen_uit": "Gang naar boven",
        K + "plek.dichte_pas": "Hek van de Dichte Pas",
        K + "plek.riool_tikkerdam": "Rioolputje",
        K + "onderzoek.ingang": "Daar kun je naar binnen. Of erin vallen, dat kan ook.",
        K + "onderzoek.uitgang": "Daar is licht. Waarschijnlijk is dat buiten.",
        K + "onderzoek.klimmen": "Een ladder. Hij gaat omhoog en omlaag, net wat je wil.",
        K + "onderzoek.boot": "Een bootje. Het ruikt naar vis en avontuur.",
        K + "dicht": "Het zit dicht. Op het bordje staat: nog niet gebouwd. Njeg.",
        K + "gedaan.ingang": "Je gaat naar binnen.",
        K + "gedaan.uitgang": "Je komt weer buiten. Frisse lucht!",
        K + "gedaan.klimmen": "Je klimt. Vahoeg.",
        K + "gedaan.boot": "Je stapt in en roeit weg.",
        K + "gedaan.poort": "De poortwachter knikt. Je mag erdoor.",
        K + "tombe": "De tombe is dicht. Iets daarbinnen tikt in de maat. Later misschien.",
        K + "te_weinig": "Dat kost %s guhlden, en zoveel heb je niet bij je.",
        K + "betaald": "Je betaalt %s guhlden.",
        K + "plek.tolpoort": "Tolpoort",
        K + "plek.tombe": "Tombe in het Diepe Zand",
        K + "plek.riool_rioolmond": "Rioolmond",
        K + "plek.wormgat_in": "Het Wormgat",
        K + "plek.kas_in": "Overwoekerde Kas",
        K + "plek.crypte_in": "Crypte van Huize Bloedworst",
        K + "plek.veerpont_knabbelkade": "Veerpont",
        K + "plek.veerpont_snorrehaven": "Veerpont",
        K + "plek.guhschool_boot": "Bootje naar Knabbelstede",
    }


def build(h=None):
    t = teksten()
    if h is not None:
        for k, nl in t.items():
            h.lang(k, nl, nl)
    return t


def _direct():
    t = build()
    p = os.path.join(ROOT, "tools", "lang", "en", "guhscape_lader.json")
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
    print(f"guhscape_lader: {len(t)} texts")


if __name__ == "__main__":
    _direct()
