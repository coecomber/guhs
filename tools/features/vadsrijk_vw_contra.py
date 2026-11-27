"""
Vadswatt (zone 7), slice VW-CONTRA (Java: feature/vadsrijk/contra): the big moving vadskracht machines.

  - the anchor block guhs:vw_contraptie (invisible: a blockstate for every state -> a model with only a particle texture; no
    item, no loot table: it is never obtainable);
  - all texts (Dutch; en_us gets the same Dutch text, per the Vadswatt batch rule).

Standalone (from the project root): PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_vw_contra.py
"""
import json
import os

ID = "vw_contraptie"
K = "vadsrijk.contra."

SOORTEN = {
    "raderkade": "De Raderkade (waterrad)",
    "zonnekroon": "De Zonnekroon",
    "stormvanger": "De Stormvanger",
    "windvlieger": "Windvlieger",
    "poortwachter": "De Poortwachter",
    "stoomgeisers": "De Stoomgeisers",
    "hemelorrery": "Het Hemelorrery",
    "raderlift": "De Raderlift",
    "bubbelbatterijen": "De Bubbelbatterijen",
    "vadsschroef": "De Vadsschroef",
    "stoomcarrousel": "De Stoomcarrousel",
    "guhrad": "Het Reuzen-Guhrad",
    "vadsschip": "Het Vadsschip (ligplaats)",
}

TEKSTEN = {
    f"block.guhs.{ID}": "Vadskracht-contraptie",
    K + "cmd.zet": "%s staat er, op %s. Het geraamte is meteen gebouwd.",
    K + "cmd.weg": "%s bij %s is weggehaald, geraamte en al.",
    K + "cmd.geen": "Geen contraptie binnen 64 blokken.",
    K + "cmd.lijst": "%s contrapties in de buurt:",
    K + "cmd.vulling": "Bubbelbatterijen: toren %s staat nu op %s van de 4 streepjes.",
    K + "cmd.geen_batterij": "Geen Bubbelbatterijen binnen 96 blokken.",
    K + "cmd.onbekend": "Die contraptie ken ik niet: %s",
    K + "cmd.vadswatt": "Vadswatt: %s van de %s contrapties nieuw neergezet (de rest stond er al).",
    K + "cmd.geen_rijk": "Het Vadsrijk is er niet (geen Vadsrijk-wereld geladen).",
    "entity.guhs.vw_vadsschip": "Het Vadsschip",
    K + "schip.teaser.0": "Binnenkort varen we naar verre landen, njeg!",
    K + "schip.teaser.1": "Kapitein Stoomsnor: 'De vadsketel moet nog even warm draaien. Straks varen we naar verre landen!'",
    K + "schip.teaser.2": "Het Vadsschip maakt alleen nog proefvaartjes. Verre landen? Binnenkort, vahoeg!",
    K + "schip.vanboord": "Iedereen van boord! Het Vadsschip gaat op proefvaart. Tot straks!",
    K + "cmd.schip.vertrek": "Het Vadsschip toetert en vertrekt!",
    K + "cmd.schip.interval": "Het Vadsschip vaart nu elke %s seconden uit.",
}
TEKSTEN.update({K + "soort." + k: v for k, v in SOORTEN.items()})


def _schrijf(pad, obj):
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    with open(pad, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")


def assets(A, D, w=_schrijf):
    w(os.path.join(A, "models", "block", f"{ID}.json"), {"textures": {"particle": "minecraft:block/copper_block"}})
    w(os.path.join(A, "blockstates", f"{ID}.json"), {"variants": {"": {"model": f"guhs:block/{ID}"}}})


def build(h):
    assets(h.A, h.D, h.w)
    for k, nl in TEKSTEN.items():
        h.lang(k, nl, nl)


def _direct():
    r = os.path.join("src", "main", "resources")
    a, d = os.path.join(r, "assets", "guhs"), os.path.join(r, "data", "guhs")
    assets(a, d)
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(a, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            data = json.load(f)
        data.update(TEKSTEN)
        _schrijf(p, data)
    print(f"vadsrijk_vw_contra: anchor block assets, {len(TEKSTEN)} texts")


if __name__ == "__main__":
    _direct()
