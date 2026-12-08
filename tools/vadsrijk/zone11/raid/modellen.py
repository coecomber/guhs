"""Zone 11 raid: the models of Het Hof van Nooitgenoeg, taken from the approved concept sheet blad2_bazen (renders-keizerrijk/_bron/wezens/
modellen: Kamerheer Camembert and his melted form, Sleutelmeester Mascarpone and sitting, Opper-Grijper Pecorino and sitting) and blad3_wezens
(the Grijper, the raid's own copy: the wezens slice owns the open-world Grijper).

The concept files are in the concept's turn order (X * Y * Z); GeckoLib turns Z * Y * X, so every geometry goes through geckodraai.geo() exactly
once, here, right before it is written. The textures (1024 wide, 4 px per model pixel) are packed to 256 colours. The results are kept in
modellen/ (<name>.geo.json + <name>.png); the feature module tools/features/vadsrijk_zone11_raid.py puts them into the assets and adds the
animations. Only run this again to change a model:
    python tools/vadsrijk/zone11/raid/modellen.py [naam ...]
"""
import json
import os
import sys

from PIL import Image

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HIER, "..", "..", "..", ".."))
BRON = os.path.join(ROOT, "..", "renders-keizerrijk", "_bron", "wezens", "modellen")
UIT = os.path.join(HIER, "modellen")
sys.path.insert(0, os.path.join(HIER, "..", ".."))
import geckodraai  # noqa: E402

#: our name -> the concept's file name
ALLE = {
    "camembert": "camembert",
    "camembert_gesmolten": "camembert_gesmolten",
    "mascarpone": "mascarpone",
    "mascarpone_zit": "mascarpone_zit",
    "pecorino": "pecorino",
    "pecorino_zit": "pecorino_zit",
    "grijper": "mika11_grijper",
}


def schrijf(naam, bron):
    with open(os.path.join(BRON, bron + ".geo.json"), encoding="utf-8") as f:
        g = json.load(f)
    g["minecraft:geometry"][0]["description"]["identifier"] = "geometry.vr_zone11_raid_" + naam
    geckodraai.geo(g)
    os.makedirs(UIT, exist_ok=True)
    with open(os.path.join(UIT, naam + ".geo.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(g, f, separators=(",", ":"))
    im = Image.open(os.path.join(BRON, bron + ".png")).convert("RGBA")
    a = im.getchannel("A")
    q = im.convert("RGB").quantize(255, method=Image.Quantize.MEDIANCUT).convert("RGBA")
    q.putalpha(a.point(lambda v: 255 if v > 127 else 0))
    q.save(os.path.join(UIT, naam + ".png"), optimize=True)
    print(naam, im.size, len(g["minecraft:geometry"][0]["bones"]))


if __name__ == "__main__":
    for n in (sys.argv[1:] or ALLE):
        schrijf(n, ALLE[n])
