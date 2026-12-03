"""Zone 10 + 11: placeholder biome json's (colours of sky, fog, water, grass), the way zones 8 and 9 did it.
python tools/vadsrijk/zone10/biomen10.py   (idempotent)

Zone 10: holleberg, holleberg_voet, holleberg_keizerkant (the ids the contract's areas name; Z10Wereld.BIOMEN lists them).
Zone 11: keizerrijk, keizerrijk_schaal (json + name only: the zone-11 contract registers them; until then vl_keizerrijk)."""
import json
import os

HIER = os.path.dirname(os.path.abspath(__file__))
RES = os.path.abspath(os.path.join(HIER, "..", "..", "..", "src", "main", "resources"))
# id: (name, fog, sky, water, water fog, grass, foliage)
B = {
    "holleberg": ("De Holle Berg", "c8c4c8", "9cb8d8", "4c84b4", "2c4c74", "7c9c6c", "6c8c5c"),
    "holleberg_voet": ("De voet van De Holle Berg", "d4d8d4", "a8c8e8", "4c8cbc", "2c5480", "88b070", "78a060"),
    "holleberg_keizerkant": ("De Keizerkant van De Holle Berg", "b0b0b0", "a0a4ac", "5c7484", "34485c", "8c9488", "7c8478"),
    # zone 11 (not registered yet: the zone-11 contract adds them to VadsrijkBiomen)
    "keizerrijk": ("Het Keizerrijk", "a8a8a8", "9c9ca4", "5c6c7c", "3c4854", "8c9488", "7c8478"),
    "keizerrijk_schaal": ("De Lege Schaal", "8c8c90", "8c8c94", "5c6470", "343c44", "84887c", "74786c"),
}


def main():
    for k, (n, fog, sky, wat, wf, gr, fo) in B.items():
        d = {"attributes": {"minecraft:visual/fog_color": "#" + fog, "minecraft:visual/sky_color": "#" + sky, "minecraft:visual/water_fog_color": "#" + wf},
             "has_precipitation": False, "temperature": 0.5 if k.startswith("holleberg") else 0.6, "downfall": 0.0,
             "effects": {"water_color": "#" + wat, "foliage_color": "#" + fo, "grass_color": "#" + gr},
             "spawners": {}, "spawn_costs": {}, "carvers": [], "features": [["guhs:vr_kaart"]] + [[] for _ in range(10)]}
        with open(os.path.join(RES, "data", "guhs", "worldgen", "biome", "vadsrijk_%s.json" % k), "w", encoding="utf-8", newline="") as f:
            f.write(json.dumps(d, indent=2) + "\n")
        print("vadsrijk_" + k, n)
    for taal in ("nl_nl", "en_us"):          # names (en_us = the same Dutch), before the zone-10 area names
        p = os.path.join(RES, "assets", "guhs", "lang", taal + ".json")
        s = open(p, encoding="utf-8", newline="").read()
        nieuw = ['  "biome.guhs.vadsrijk_%s": "Het Vadsrijk - %s",' % (k, v[0]) for k, v in B.items() if '"biome.guhs.vadsrijk_%s"' % k not in s]
        if nieuw:
            anker = '  "biome.guhs.vadsrijk_boek_legger"'
            i = s.index(anker)
            j = s.index(chr(10), i) + 1
            s = s[:j] + chr(10).join(nieuw) + chr(10) + s[j:]
            json.loads(s)
            open(p, "w", encoding="utf-8", newline="").write(s)
        print(taal, len(nieuw))


if __name__ == "__main__":
    main()
