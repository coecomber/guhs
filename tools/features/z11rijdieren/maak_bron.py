"""
One-off (only when a model changes): the six zone-11 mount models from the approved concepts (renders-keizerrijk/_bron/wezens/modellen, made
by g_rij11.py there; ronde 13: approved) -> packed sources in this folder (geo.json + png), read by tools/features/vadsrijk_zone11_rijden.py.
  * every turn in the geometry is converted ONCE from the concept renderer's order (X * Y * Z) to GeckoLib's (Z * Y * X): figuren9.rond;
  * A and B of one mount get the same bone names (one animation file per mount): a bone only one of them has becomes an empty bone in the other;
  * faces that are wholly transparent (the kite sheet's edges) go; hidden faces inside other boxes go (figuren9.binnen).
No glowmasks (nothing glows). The Vahoegje models (rijdier_vahoegje*) are the finale slice's (its end form).
usage (project root, next to renders-keizerrijk): python tools/features/z11rijdieren/maak_bron.py
"""
import io
import json
import os
import sys

import numpy as np
from PIL import Image

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HIER, "..", "..", ".."))
sys.path.insert(0, os.path.join(ROOT, "tools", "vadsrijk", "zone9"))
import figuren9 as F   # noqa: E402

F.BRON = os.path.join(ROOT, "..", "renders-keizerrijk", "_bron", "wezens", "modellen")
#: mount -> its B model (a coat with its own model, Java: Z11Rijdieren.B)
MOUNTS = {"ploegos": "bloesemos", "pompdraisine": "bloeidraisine", "formulierenvlieger": "kindertekeningvlieger"}
#: visible bounds (width, height) per mount: the kite is tall
KADER = {"ploegos": (4, 4), "pompdraisine": (3, 3), "formulierenvlieger": (4, 7)}


def gelijke_botten(a, b):
    """Every bone of one model also in the other (empty, same pivot and parent): one animation file for both."""
    for van, naar in ((a, b), (b, a)):
        namen = {x["name"] for x in naar["bones"]}
        for x in van["bones"]:
            if x["name"] not in namen:
                nieuw = {"name": x["name"], "pivot": list(x["pivot"])}
                if "parent" in x:
                    nieuw["parent"] = x["parent"]
                if "rotation" in x:
                    nieuw["rotation"] = list(x["rotation"])
                naar["bones"].append(nieuw)


def leeg_weg(geo, img):
    """Drops faces whose texture is wholly transparent (and cubes left without faces)."""
    n = 0
    for b in geo["bones"]:
        for c in b.get("cubes", []):
            for naam in list(c["uv"]):
                if np.asarray(F.uitsnede(c["uv"][naam], img))[..., 3].max() == 0:
                    del c["uv"][naam]
                    n += 1
        if b.get("cubes"):
            b["cubes"] = [c for c in b["cubes"] if c["uv"]]
    return n


def png(naam, img):
    buf = io.BytesIO()
    img.quantize(256, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE).save(buf, "PNG", optimize=True)
    with open(os.path.join(HIER, naam + ".png"), "wb") as f:
        f.write(buf.getvalue())
    return len(buf.getvalue())


def maak():
    for mount, bvorm in MOUNTS.items():
        paar = {}
        for naam in (mount, bvorm):
            paar[naam] = F.lees("rijdier_" + naam)
        gelijke_botten(paar[mount][0], paar[bvorm][0])
        for naam, (geo, img) in paar.items():
            weg = leeg_weg(geo, img)
            F.binnen(geo)
            tex = F.pak_een(geo, img)
            F.rond(geo)   # (zyx, once)
            uit = mount if naam == mount else f"{mount}_{naam}"
            geo["description"]["identifier"] = "geometry.vr_eco_" + uit
            w, h = KADER[mount]
            geo["description"].update({"visible_bounds_width": w, "visible_bounds_height": h, "visible_bounds_offset": [0, h / 2 - .5, 0]})
            with open(os.path.join(HIER, uit + ".geo.json"), "w", encoding="utf-8", newline="\n") as f:
                json.dump({"format_version": "1.12.0", "minecraft:geometry": [geo]}, f, separators=(",", ":"))
                f.write("\n")
            k = png(uit, tex)
            print(uit, sorted(b["name"] for b in geo["bones"]), sum(len(b.get("cubes", [])) for b in geo["bones"]), "cubes", tex.size, k // 1024, "kB,",
                  weg, "empty faces gone")


if __name__ == "__main__":
    maak()
