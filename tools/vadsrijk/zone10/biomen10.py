"""Zone 10 + 11: placeholder biome json's (colours of sky, fog, water, grass), the way zones 8 and 9 did it.
python tools/vadsrijk/zone10/biomen10.py   (idempotent)

Only the json's: registering the ids (VadsrijkBiomen.IDS, the x/z lookup, the names in nl_nl/en_us) is the contract's work
(NOTITIES_Z10_LAND.md, VERZOEKEN). Until then the game never picks them: the area keeps vl_kieszone_b/c and vl_keizerrijk."""
import json
import os

HIER = os.path.dirname(os.path.abspath(__file__))
RES = os.path.abspath(os.path.join(HIER, "..", "..", "..", "src", "main", "resources"))
# id: (name, fog, sky, water, water fog, grass, foliage)
B = {
    "holleberg": ("De Holle Berg", "c8c4c8", "9cb8d8", "4c84b4", "2c4c74", "7c9c6c", "6c8c5c"),
    "holleberg_hallen": ("Diep in de berg", "141418", "101014", "24548c", "0c1c34", "5c6c5c", "4c5c4c"),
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


if __name__ == "__main__":
    main()
