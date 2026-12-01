"""Zone 9: the six biome json's (colours of sky, fog, water, grass per area) + their names in both languages (both Dutch).
python tools/vadsrijk/zone9/biomen9.py   (idempotent)"""
import json
import os

HIER = os.path.dirname(os.path.abspath(__file__))
RES = os.path.abspath(os.path.join(HIER, "..", "..", "..", "src", "main", "resources"))
# id: (name, fog, sky, water, water fog, grass, foliage)
B = {
    "boek": ("Het Opengeslagen Boek", "f8f2e0", "a8d4fc", "62b4e0", "4aa2c8", "98c868", "86b858"),
    "boek_inkt": ("De inkt", "ece8ee", "a8cef4", "1e2352", "141838", "98c868", "86b858"),
    "boek_vouw": ("De vouw", "eef4ec", "a8d4fc", "5cb4dc", "44a0c4", "8ccc84", "78bc74"),
    "boek_kaft": ("De kaft", "f4e8dc", "a8d0f8", "5cacd4", "449cc0", "92c060", "80b050"),
    "boek_doorn": ("Het Doornslot", "f8dce8", "f0bcd8", "8cb4e0", "74a0cc", "a8c070", "c084a4"),
    "boek_legger": ("De Boekenlegger", "f8eee0", "a8d4fc", "5cb0dc", "44a0c8", "90c45c", "7eb44e"),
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
            anker = '  "vadsrijk.kern.gebied.z9_boekenlegger"'
            assert anker in s
            s = s.replace(anker, "\n".join(nieuw) + "\n" + anker, 1)
            json.loads(s)
            open(p, "w", encoding="utf-8", newline="").write(s)
        print(taal, len(nieuw))


if __name__ == "__main__":
    main()
