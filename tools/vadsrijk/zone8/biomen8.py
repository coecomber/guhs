"""Zone 8: the biome json's (colours of sky, fog, water, grass per area) + their names in both languages (both Dutch).
python tools/vadsrijk/zone8/biomen8.py   (idempotent)"""
import json
import os

HIER = os.path.dirname(os.path.abspath(__file__))
RES = os.path.abspath(os.path.join(HIER, "..", "..", "..", "src", "main", "resources"))
# id: (name, fog, sky, water, water fog, grass, foliage)
B = {
    "ridderrijk": ("Het Ridderrijk", "e4ecd0", "a8ccf4", "58a8d0", "3a9ab8", "86c05a", "6cae48"),
    "ridderrijk_hert": ("Het Gewei", "dce4b8", "b4d0e8", "58a8c0", "3a98a8", "72b048", "5c9c3c"),
    "ridderrijk_zwaan": ("De Zwanenburcht", "e4eef8", "a4d0f8", "5cb8e4", "48a8d0", "8cc868", "78b858"),
    "ridderrijk_beer": ("De Berenkuil", "f4e4c8", "a8ccf4", "4ca4cc", "3890b4", "94c058", "7cac48"),
    "ridderrijk_das": ("De Dassenburcht", "e8e8e4", "b4c8e0", "6098b4", "4c88a0", "84b45c", "70a04c"),
    "ridderrijk_veld": ("Het Grote Toernooiveld", "f0ecd0", "a4ccfc", "58b0d8", "3aa0c0", "8cc858", "74b448"),
    "ridderrijk_kroonheuvel": ("De Kroonheuvel", "d8dccc", "a8c0dc", "5c98b0", "488898", "7cb060", "689c50"),
    "ridderrijk_jachtbos": ("Het Jachtbos", "ccdcb0", "a8c8e0", "58a0b0", "408c98", "6aa448", "54903c"),
    "ridderrijk_hertenbos": ("Het Hertenbos", "d4e0b4", "b0d0e4", "58a8b8", "3c98a0", "6cac44", "589a3a"),
    "ridderrijk_dassenland": ("Het Dassenland", "e4e8d8", "b0c8e4", "5ca0bc", "4890a8", "8ab85c", "74a44c"),
    "ridderrijk_kust": ("De Ridderkust", "eaf0e4", "a0d0fc", "48b0dc", "38a0c8", "8cc460", "78b050"),
    "ridderrijk_velden": ("De Ridderakkers", "f4ecc8", "a8d0f4", "58a8d0", "3a9ab8", "98c850", "80b444"),
}


def main():
    for k, (n, fog, sky, wat, wf, gr, fo) in B.items():
        d = {"attributes": {"minecraft:visual/fog_color": "#" + fog, "minecraft:visual/sky_color": "#" + sky, "minecraft:visual/water_fog_color": "#" + wf},
             "has_precipitation": False, "temperature": 0.7, "downfall": 0.0,
             "effects": {"water_color": "#" + wat, "foliage_color": "#" + fo, "grass_color": "#" + gr},
             "spawners": {}, "spawn_costs": {}, "carvers": [], "features": [["guhs:vr_kaart"]] + [[] for _ in range(10)]}
        with open(os.path.join(RES, "data", "guhs", "worldgen", "biome", "vadsrijk_%s.json" % k), "w", encoding="utf-8", newline="") as f:
            f.write(json.dumps(d, indent=2) + "\n")
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(RES, "assets", "guhs", "lang", taal + ".json")
        s = open(p, encoding="utf-8", newline="").read()
        nieuw = ['  "biome.guhs.vadsrijk_%s": "Het Vadsrijk - %s",' % (k, v[0]) for k, v in B.items() if '"biome.guhs.vadsrijk_%s"' % k not in s]
        if nieuw:
            anker = '  "vadsrijk.kern.gebied.z8_hertenburcht"'
            assert anker in s
            s = s.replace(anker, "\n".join(nieuw) + "\n" + anker, 1)
            json.loads(s)
            open(p, "w", encoding="utf-8", newline="").write(s)
        print(taal, len(nieuw))


if __name__ == "__main__":
    main()
