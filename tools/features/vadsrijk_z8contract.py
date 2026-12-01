"""
Zone 8 Het Ridderrijk, slice 0 (z8-contract): the texts of the SHARED tables (zone gate, travel map, areas, book pages, craft pages,
the signs of the closed land, the "Nerd" rule). Dutch; en_us gets the same Dutch. Every slice has its own module for its own texts.
FROZEN: only the integrator changes this file (guhs_vw_tools/Z8_CONTRACT.md).

No text here names who lives in zone 8 (the reveal is main step 4): broncheck "Brie" in Z8Contract's gametest.

Standalone (from the project root): python tools/features/vadsrijk_z8contract.py
"""
import json
import os

TEKSTEN = {
    # the zone gate (ZonePoort)
    "vadsrijk.zonepoort.zone.8": "Het Ridderrijk",
    "vadsrijk.zonepoort.lijn.8": "De weg naar Het Ridderrijk is nog dicht! Houd Discord in de gaten.",
    "vadsrijk.zonepoort.reis.ridderrijk": "De weg naar Het Ridderrijk is nog dicht! Houd Discord in de gaten.",
    # travel (Reiskaart, the captains)
    "vadsrijk.npc.reiskaart.plek.ridderrijk": "Het Ridderrijk",
    "vadsrijk.npc.optie.vlieg.ridderrijk": "Naar Het Ridderrijk (De Driesprong)",
    "vadsrijk.npc.optie.vlieg.ridderrijk.slot": "Naar Het Ridderrijk (nog niet)",
    "vadsrijk.npc.reis.slot.ridderrijk": "Het Ridderrijk ligt aan het eind van de Saffraanweg. Loop er eerst zelf een keer heen, tot De Driesprong. Daarna brengen we je overal.",
    "vadsrijk.npc.reis.slot.ridderrijk.kort": "Loop er eerst zelf heen",
    # areas (Z8WereldPlekken.GEBIEDEN + the two instances)
    "vadsrijk.kern.gebied.z8_hertenburcht": "Het Gewei",
    "vadsrijk.kern.gebied.z8_zwanenburcht": "De Zwanenburcht",
    "vadsrijk.kern.gebied.z8_berenburcht": "De Berenkuil",
    "vadsrijk.kern.gebied.z8_dassenburcht": "De Dassenburcht",
    "vadsrijk.kern.gebied.z8_toernooiveld": "Het Grote Toernooiveld",
    "vadsrijk.kern.gebied.z8_driesprong": "De Driesprong",
    "vadsrijk.kern.gebied.z8_kroonheuvel": "De Kroonheuvel",
    "vadsrijk.kern.gebied.z8_jachtbos": "Het Jachtbos",
    "vadsrijk.kern.gebied.z8_hertenbos": "Het Hertenbos",
    "vadsrijk.kern.gebied.z8_dassenland": "Het Dassenland",
    "vadsrijk.kern.gebied.z8_kust": "De Ridderkust",
    "vadsrijk.kern.gebied.z8_velden": "De Ridderakkers",
    "vadsrijk.kern.gebied.z8_rijk": "Het Ridderrijk",
    "vadsrijk.kern.gebied.z8_kroonruine": "De Kroonruïne",
    "vadsrijk.kern.gebied.z8_rijdende_burcht": "De Rijdende Burcht",
    # the Verkenningsboek, the crafts book
    "vadsrijk.voltooiing.zone.zone8": "Het Ridderrijk",
    "vadsrijk.voltooiing.zone.zone8_niemandsland": "Niemandsland bij Het Ridderrijk",
    "vadsrijk.ambacht.boek.cat.plekken.8": "Plekken zone 8",
    # raid, games
    "vadsrijk.z8raid.toegang.dicht": "De burcht staat nog op de handrem. Eerst de Ronde Tafel, dan de raid.",
    "vadsrijk.z8spelen.bezig": "Je zit midden in een spel. Eerst even uitspelen!",
    "vadsrijk.uhud.deel.z8raid": "Raid De Rijdende Burcht",
    # "Nerd": only once the whole continent exists
    "gui.guhs.titels.hint.vr_kenner_van_het_continent": "Komt later: voor wie straks echt alles op het hele vasteland heeft gedaan, tot en met de Keizerzone.",
    "vadsrijk.voltooiing.nerd_later": "De titel Nerd is even opgeborgen: hij is voor wie straks het hele vasteland af heeft, tot en met de Keizerzone. Tot dan heeft niemand hem. Je boekpagina's blijven gewoon van jou.",
    # the signs round the land that is not open yet, its placeholder biome, the campfire on the north shore (VERHAAL 14)
    "vadsrijk.vasteland.bord.a.1": "Achter de heuvels",
    "vadsrijk.vasteland.bord.a.2": "klinkt een",
    "vadsrijk.vasteland.bord.a.3": "trompet. Vals.",
    "vadsrijk.vasteland.bord.a.4": "(nog in aanbouw)",
    "biome.guhs.vadsrijk_vl_kieszone_a": "Het Vadsrijk - De Trompetheuvels",
}


def build(h):
    for k, v in TEKSTEN.items():
        h.lang(k, v, v)


def _direct():
    for taal in ("nl_nl", "en_us"):
        p = os.path.join("src", "main", "resources", "assets", "guhs", "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            data = json.load(f)
        data.update(TEKSTEN)
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, ensure_ascii=False, indent=2)
            f.write("\n")
    print(f"vadsrijk_z8contract: {len(TEKSTEN)} texts")


if __name__ == "__main__":
    _direct()
