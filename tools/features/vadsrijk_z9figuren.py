"""
Zone 9 Het Opengeslagen Boek, slice figuren (Java: feature/vadsrijk/zone9/figuren): the names of the figures' entity types, and the block
states and names of the loose models (vr_z9_ding_<id>: one invisible block model, the block entity draws). The models themselves:
tools/vadsrijk/zone9/figuren9.py and dingen9.py (run by hand, only when a model changes). Texts: Dutch, en_us the same Dutch.

Standalone (from the project root): python tools/features/vadsrijk_z9figuren.py
"""
import json
import os
import re

A = os.path.join("src", "main", "resources", "assets", "guhs")
JAVA = os.path.join("src", "main", "java", "nl", "juiced", "guhs", "feature", "vadsrijk", "zone9", "figuren", "Z9DingenMaten.java")

FIGUREN = {
    "kantlijn": "Bladzijdewachter Kantlijn", "voetnoot": "Postguh Voetnoot", "zetfout": "Drukker Zetfout", "garen": "Boekbinder Garen", "leeslamp": "Waardin Leeslamp",
    "kolom": "Kwartiermeester Kolom", "hoofdletter": "Bankier Hoofdletter", "vlechtje": "Vlechtje", "optijd": "Prins Op-Tijd", "huurder": "De Huurder",
    "geeuw": "Kamerheer Geeuw", "wekker": "De Wekker", "doornguhsje": "Doornguhsje", "wafel": "Bigguh Wafel", "peperkoek": "Bigguh Peperkoek", "kaas": "Bigguh Kaas",
    "wolf": "De Wolf met sjaal", "guhbin": "Guhbin Hood", "kleinejan": "Kleine Jan", "tukje": "Broeder Tukje", "guhcinderella": "Guhcinderella",
    "schoenlepel": "Prins Schoenlepel", "poef": "Toverpeettante Poef", "truffel": "Truffel en Fluffel", "roodguhpje": "Roodguhpje", "wolfbed": "De Wolf in bed",
    "stamppot": "Oma Stamppot", "kiek": "Jager Kiek", "sneeuwguhtje": "Sneeuwguhtje", "nat": "Nat", "natter": "Natter", "natst": "Natst", "plons": "Plons",
    "spetter": "Spetter", "drup": "Drup", "handdoek": "Handdoek", "spiegel": "De Te Eerlijke Spiegel", "kijkmij": "Koningin Kijk-Mij", "kikkerblub": "De Kikkerblub",
    "stuiter": "Prinses Stuiter", "hein": "IJzeren Hein", "lelijk": "Het Lelijke Guhje", "kwaak": "Moeder Kwaak", "koor": "Het Eendjeskoor", "reiger": "De Oude Reiger",
    "guheizer": "De Guheizer", "sleep": "Page Sleep", "niks": "Niks", "noppes": "Noppes", "zegthet": "Guhtje Zegt-Het", "alice": "Alice", "haas": "Haas-op-de-Minuut",
    "hoedenguh": "De Hoedenguh", "grijnsguh": "De Grijnsguh", "hartenguhgin": "De Hartenguhgin", "remise": "Grootmeester Remise", "pietje": "Pion Pietje",
    "gelaarsd": "De Gelaarsde Guh", "markies": "Markies van Kaasbas", "grootspraak": "Reus Grootspraak", "links": "Laarzenmaker Links", "repelguhtje": "Repelguhtje",
    "vlasje": "Vlasje", "nogmeer": "Koning Nog-Meer",
}
DINGEN = {
    "vlecht": "Gladde vlecht", "haarsliert": "Sliert haar", "paard": "Wit paard dat grijs werd", "pannenkoek": "Zwevende pannenkoek", "ontbijttoren": "Toren van ontbijten",
    "gooikussen": "Gooikussen", "klokwijzers": "Wijzers van vijf voor twaalf", "muiltje": "Elastieken muiltje", "muis": "Lichte trekmuis", "gouden_bal": "Gouden skippybal",
    "emmer": "Putemmer met kikker", "schepnet": "Schepnet", "eierbed": "Bed van eierschaal", "eierbed_klein": "Te klein bed van eierschaal", "spiegelzwaan": "Gespiegelde zwaan",
    "windvaan": "Windvaan met eend", "eendje": "Eendje", "hanger": "Lege kleerhanger", "dubbel": "Spiegeldubbel", "theekop": "Zwevende theekop", "stoel": "Zwevende stoel",
    "sleutel": "Gouden sleutel", "reuzenguh": "Reuzenguh aan het raam", "laars_bruin": "Bruine linkerlaars", "laars_rood": "Rode linkerlaars", "laars_groen": "Groene linkerlaars",
    "kasteelmuur": "Kartonnen kasteelmuur", "groot_wiel": "Groot spinnewiel",
}
DINGEN.update({f"bedje_{n}": f"Springbedje van {n.capitalize()}" for n in ("nat", "natter", "natst", "plons", "spetter", "drup", "handdoek")})
DINGEN.update({f"pak_{n}": f"Pak uit de spiegel ({n})" for n in ("keizerlijk", "kwakkend", "zwierig", "eerlijk", "belegen", "geleerd", "kikkerlijk")})
DINGEN.update({f"schaak_{s}_{k}": f"{'Witte' if k == 'wit' else 'Paarse'} {t}" for k in ("wit", "zwart") for s, t in
               (("pion", "schaakpion"), ("toren", "schaaktoren"), ("paard", "schaakpaard"), ("loper", "schaakloper"), ("dame", "schaakdame"), ("koning", "schaakkoning"))})
DINGEN["schaak_paard_wit"], DINGEN["schaak_paard_zwart"] = "Wit schaakpaard", "Paars schaakpaard"
TEKSTEN = {**{f"entity.guhs.vr_z9_npc_{k}": v for k, v in FIGUREN.items()}, **{f"block.guhs.vr_z9_ding_{k}": v for k, v in DINGEN.items()}}


def _w(pad, obj):
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    with open(pad, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)
        f.write("\n")


def blokken():
    with open(JAVA, encoding="utf-8") as f:
        ids = re.findall(r'soort\("(\w+)"', f.read())
    if set(ids) != set(DINGEN):
        raise SystemExit(f"vadsrijk_z9figuren: names and models differ: {set(ids) ^ set(DINGEN)}")
    _w(os.path.join(A, "models", "block", "vr_z9_ding.json"), {"textures": {"particle": "minecraft:block/pink_wool"}})
    for i in ids:
        _w(os.path.join(A, "blockstates", f"vr_z9_ding_{i}.json"), {"variants": {"": {"model": "guhs:block/vr_z9_ding"}}})


def build(h):
    blokken()
    for k, v in TEKSTEN.items():
        h.lang(k, v, v)


def _direct():
    blokken()
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            data = json.load(f)
        data.update(TEKSTEN)
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, ensure_ascii=False, indent=2)
            f.write("\n")
    print(f"vadsrijk_z9figuren: {len(TEKSTEN)} texts, {len(FIGUREN)} figures, {len(DINGEN)} loose models")


if __name__ == "__main__":
    _direct()
