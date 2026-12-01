"""
Zone 9 Het Opengeslagen Boek, slice spelen (Java: feature/vadsrijk/zone9/spelen): the clickable game blocks (models of boxes with textures that
exist already), the paper texture of the drawn game things, and all texts (vadsrijk_z9spelen_tekst.py; Dutch, en_us the same Dutch).

Standalone (from the project root): python tools/features/vadsrijk_z9spelen.py
"""
import json
import os
import random

from PIL import Image

try:
    from features.vadsrijk_z9spelen_tekst import BLOKNAMEN, teksten
except ImportError:
    from vadsrijk_z9spelen_tekst import BLOKNAMEN, teksten

A = os.path.join("src", "main", "resources", "assets", "guhs")
GOUD, HOUT, ROOD, ROZE, WIT = "minecraft:block/gold_block", "minecraft:block/cherry_planks", "minecraft:block/red_wool", "minecraft:block/pink_wool", "minecraft:block/white_wool"
DONKER, GEEL, BLAUW, PAPIER = "minecraft:block/dark_oak_planks", "minecraft:block/yellow_wool", "minecraft:block/light_blue_wool", "guhs:block/z9/papier_spel"
GROEN, BRUIN, IJZER, EIK, PAARS, ZWART = ("minecraft:block/lime_wool", "minecraft:block/brown_terracotta", "minecraft:block/iron_block", "minecraft:block/oak_planks",
                                         "minecraft:block/magenta_stained_glass", "minecraft:block/black_concrete")
LICHTPAARS = "minecraft:block/purple_wool"

# boxes: (x1, y1, z1, x2, y2, z2, texture[, (angle, axis, origin)]); drawn facing north (front = -z, back against +z)
VORM = {
    "koord": [(7.5, 4, 7.5, 8.5, 16, 8.5, GOUD), (6.5, 14, 6.5, 9.5, 16, 9.5, HOUT), (6, 3, 6, 10, 5, 10, ROOD), (6.5, 0, 6.5, 9.5, 3, 9.5, GOUD), (6, 8, 6, 10, 9, 10, ROOD)],
    "kietel": [(7, 2, 14, 9, 14, 15.5, WIT, (-22.5, "z", (8, 8, 15))), (5, 5, 14.4, 11, 11, 15, ROZE, (-22.5, "z", (8, 8, 15))), (6, 11, 14.4, 10, 13, 15, WIT, (-22.5, "z", (8, 8, 15))),
               (6, 3.6, 14.4, 10, 5, 15, ROZE, (-22.5, "z", (8, 8, 15)))],
    "dutkussen": [(2, 0, 2, 14, 4, 14, WIT), (3, 4, 3, 13, 5.5, 13, BLAUW), (1.5, 1, 1.5, 3, 3, 3, ROZE), (13, 1, 1.5, 14.5, 3, 3, ROZE), (1.5, 1, 13, 3, 3, 14.5, ROZE), (13, 1, 13, 14.5, 3, 14.5, ROZE)],
    "nieskruis": [(6, 0, -1, 10, 0.4, 17, ROOD, (45, "y", (8, 0, 8))), (6, 0, -1, 10, 0.41, 17, ROOD, (-45, "y", (8, 0, 8)))],
    "geefmand": [(3, 0, 3, 13, 6, 13, EIK), (2, 5, 2, 14, 7, 14, HOUT), (4, 6, 4, 8, 9, 8, "minecraft:block/red_concrete"), (8, 6, 7, 12, 10, 11, "minecraft:block/hay_block_side"), (4.5, 6, 9, 7.5, 8, 12, GEEL),
                 (7.4, 7, 2.4, 8.6, 11, 3.2, HOUT), (7.4, 7, 12.8, 8.6, 11, 13.6, HOUT), (7.4, 10, 2.4, 8.6, 11, 13.6, HOUT)],
    "soeplepel": [(7.3, 5, 7.3, 8.7, 16, 8.7, HOUT), (5, 0, 5, 11, 1, 11, HOUT), (5.5, 1, 5.5, 10.5, 5, 10.5, HOUT), (6.2, 4.6, 6.2, 9.8, 5.1, 9.8, "minecraft:block/orange_concrete")],
    "schepnet": [(7.4, 0, 7.4, 8.6, 10, 8.6, HOUT), (4, 10, 7, 12, 11, 9, GOUD), (4, 15, 7, 12, 16, 9, GOUD), (4, 11, 7, 5, 15, 9, GOUD), (11, 11, 7, 12, 15, 9, GOUD), (5, 11, 8.5, 11, 15, 10.5, WIT)],
    "kusbel": [(4, 0, 4, 12, 2, 12, DONKER), (5, 2, 5, 11, 6, 11, GOUD), (6, 6, 6, 10, 8, 10, GOUD), (7, 8, 7, 9, 9.5, 9, ROZE), (5.5, 9.5, 7.2, 8, 12.5, 8.8, ROOD), (8, 9.5, 7.2, 10.5, 12.5, 8.8, ROOD),
               (6.5, 8.6, 7.2, 9.5, 10, 8.8, ROOD)],
    "broedei": [(2.5, 0, 2.5, 13.5, 3, 13.5, "minecraft:block/hay_block_top"), (4.5, 2, 4.5, 11.5, 9, 11.5, WIT), (5.5, 9, 5.5, 10.5, 11.5, 10.5, WIT), (6.5, 11.5, 6.5, 9.5, 12.6, 9.5, WIT), (4.4, 5, 6, 4.5, 7, 8, GEEL),
                (6, 6, 4.4, 8, 8, 4.5, GEEL), (9, 3.5, 4.4, 10.5, 5, 4.5, GEEL)],
    "paskaart": [(7.4, 0, 7.4, 8.6, 5, 8.6, HOUT), (5, 0, 5, 11, 1, 11, HOUT), (4, 5, 7.2, 12, 13, 8.8, PAPIER), (5, 10.5, 7.1, 11, 11.2, 7.2, ZWART), (5, 8.5, 7.1, 11, 9.2, 7.2, ZWART), (7, 6, 7.1, 9, 7.6, 7.2, ROOD)],
    "klimvlag": [(7.4, 0, 7.4, 8.6, 16, 8.6, HOUT), (5, 0, 5, 11, 1, 11, HOUT), (8.6, 10, 7.6, 14, 15, 8.4, GEEL), (9.6, 12, 7.5, 13, 12.6, 8.5, ZWART), (7, 15.4, 7, 9, 16, 9, GOUD)],
    "drankje": [(5, 0, 5, 11, 6, 11, PAARS), (5.5, 0.4, 5.5, 10.5, 4.6, 10.5, LICHTPAARS), (6, 6, 6, 10, 7, 10, PAARS), (7, 7, 7, 9, 10.5, 9, PAARS), (6.8, 10.5, 6.8, 9.2, 12.6, 9.2, EIK), (5.6, 1.6, 4.8, 10.4, 4.6, 5, PAPIER)],
    "sleutel": [(1, 1, 6.5, 12, 4, 9.5, GOUD), (11, 0.5, 5, 13, 5, 11, GOUD), (13, 0.5, 5, 15, 5, 6.5, GOUD), (13, 0.5, 9.5, 15, 5, 11, GOUD), (14.4, 0.5, 6.5, 15.4, 5, 9.5, GOUD), (1, 1, 4.5, 2.5, 4, 6.5, GOUD),
                (3.5, 1, 5, 5, 4, 6.5, GOUD)],
    "theebel": [(4, 0, 4, 12, 1, 12, HOUT), (5, 1, 5, 11, 6, 11, "minecraft:block/white_concrete"), (5.6, 6, 5.6, 10.4, 7.4, 10.4, ROZE), (7, 7.4, 7, 9, 9, 9, GOUD), (11, 2.4, 7.2, 13.4, 3.6, 8.8, ROZE),
                (12.4, 3.6, 7.2, 13.6, 5, 8.8, ROZE), (2.8, 2, 7.4, 5, 5, 8.6, ROZE), (7.4, 9, 7.4, 8.6, 12, 8.6, GOUD)],
    "schaakbord": [(7, 0, 7, 9, 8, 9, DONKER), (4, 0, 4, 12, 1, 12, DONKER), (1, 8, 1, 15, 10, 15, HOUT)]
                  + [(1.5 + 3.25 * i, 10, 1.5 + 3.25 * j, 4.75 + 3.25 * i, 10.2, 4.75 + 3.25 * j, WIT if (i + j) % 2 else ZWART) for i in range(4) for j in range(4)]
                  + [(2.4, 10.2, 2.4, 4, 13, 4, WIT), (11.9, 10.2, 11.9, 13.5, 14, 13.5, LICHTPAARS), (5.6, 10.2, 8.9, 7.2, 12.4, 10.5, WIT)],
    "naammuur": [(1, 1, 7, 15, 15, 9, EIK)] + [(2 + 4.4 * i, 2 + 4.4 * j, 6.7, 5.4 + 4.4 * i, 5 + 4.4 * j, 7, (PAPIER, GEEL, ROZE)[(i + 2 * j) % 3]) for i in range(3) for j in range(3)]
                + [(2, 0, 7.4, 3.2, 1, 8.6, EIK), (12.8, 0, 7.4, 14, 1, 8.6, EIK)],
    "muziek": [(7.4, 0, 7.4, 8.6, 9, 8.6, GOUD), (5, 0, 5, 11, 1, 11, GOUD), (3, 9, 8, 13, 16, 9, HOUT, (-22.5, "x", (8, 9, 8))), (3, 8.6, 6.6, 13, 9.6, 9, HOUT),
               (3.6, 9.8, 7.6, 7.6, 15, 8, PAPIER, (-22.5, "x", (8, 9, 8))), (8.4, 9.8, 7.6, 12.4, 15, 8, PAPIER, (-22.5, "x", (8, 9, 8))),
               (4.4, 12, 7.4, 6.8, 12.6, 7.6, ZWART, (-22.5, "x", (8, 9, 8))), (9.2, 13, 7.4, 11.6, 13.6, 7.6, ZWART, (-22.5, "x", (8, 9, 8)))],
    "boogrek": [(2, 0, 7, 3.4, 14, 9, DONKER), (12.6, 0, 7, 14, 14, 9, DONKER), (2, 12, 7.2, 14, 13.4, 8.8, DONKER), (2, 3, 7.2, 14, 4.4, 8.8, DONKER),
                (5, 2, 5.8, 5.8, 15, 6.8, HOUT), (5.8, 1.4, 5.8, 7.2, 3, 6.8, HOUT), (5.8, 14, 5.8, 7.2, 15.6, 6.8, HOUT), (7.2, 2.4, 6.2, 7.5, 14.6, 6.4, WIT),
                (9, 2, 5.8, 9.8, 15, 6.8, HOUT), (9.8, 1.4, 5.8, 11.2, 3, 6.8, HOUT), (9.8, 14, 5.8, 11.2, 15.6, 6.8, HOUT), (11.2, 2.4, 6.2, 11.5, 14.6, 6.4, WIT)],
    "bord": None,                                             # (zone 8's board model)
    "laarzenkist": [(2, 0, 2, 14, 7, 14, DONKER), (1.6, 6.4, 1.6, 14.4, 7.6, 14.4, HOUT), (3.5, 7, 4, 6, 12, 7, BRUIN), (3.5, 7, 2.6, 6, 9, 4, BRUIN), (8, 7, 7, 10.5, 12, 10, ROOD), (8, 7, 5.4, 10.5, 9, 7, ROOD),
                    (5, 7, 10, 7.5, 11, 13, GROEN), (5, 7, 8.6, 7.5, 9, 10, GROEN)],
}


def _schrijf(p, data):
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write("\n")


def _uv(lo, hi):
    """Part of a texture as big as the side."""
    a = max(0.0, min(15.0, lo % 16))
    b = min(16.0, a + max(0.5, min(16.0, hi - lo)))
    return [round(a, 2), round(b, 2)]


def _doos(d, sleutel):
    x1, y1, z1, x2, y2, z2 = d[:6]
    x, y, z = _uv(x1, x2), _uv(y1, y2), _uv(z1, z2)
    vlak = {"north": (x, y), "south": (x, y), "east": (z, y), "west": (z, y), "up": (x, z), "down": (x, z)}
    e = {"from": [x1, y1, z1], "to": [x2, y2, z2],
         "faces": {k: {"uv": [u[0], w[0], u[1], w[1]], "texture": "#" + sleutel} for k, (u, w) in vlak.items()}}
    if len(d) > 7:
        h, as_, o = d[7]
        e["rotation"] = {"angle": h, "axis": as_, "origin": list(o)}
    return e


def blokken():
    for soort, dozen in VORM.items():
        tex, el = {}, []
        if dozen is None:
            _blokstaat("vr_z9_spel_" + soort, "guhs:block/vr_z8_spelbord")
            continue
        for d in dozen:
            k = next((k for k, v in tex.items() if v == d[6]), None)
            if k is None:
                k = "t%d" % len(tex)
                tex[k] = d[6]
            el.append(_doos(d, k))
        tex["particle"] = dozen[0][6]
        naam = "vr_z9_spel_" + soort
        _schrijf(os.path.join(A, "models", "block", "z9", naam + ".json"), {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": tex, "elements": el})
        _blokstaat(naam, "guhs:block/z9/" + naam)
    _schrijf(os.path.join(A, "items", "vr_z9_leenboog.json"), {"model": {"type": "minecraft:model", "model": "guhs:item/vr_z8_leenboog"}})


def _blokstaat(naam, m):
    _schrijf(os.path.join(A, "blockstates", naam + ".json"),
             {"variants": {"facing=" + f: ({"model": m, "y": y} if y else {"model": m}) for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})


def texturen():
    r = random.Random(9)
    for p, grijs, ruis in ((os.path.join(A, "textures", "vadsrijk", "z9spelen", "papier.png"), 244, 9), (os.path.join(A, "textures", "block", "z9", "papier_spel.png"), 238, 6)):
        im = Image.new("RGBA", (16, 16))
        for x in range(16):
            for y in range(16):
                v = max(0, min(255, grijs + r.randint(-ruis, ruis)))
                im.putpixel((x, y), (v, v, max(0, v - (8 if "block" in p else 0)), 255))
        os.makedirs(os.path.dirname(p), exist_ok=True)
        im.save(p)


def build(h):
    texturen()
    blokken()
    for k, v in teksten().items():
        h.lang(k, v, v)


def _direct():
    texturen()
    blokken()
    t = teksten()
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "lang", taal + ".json")
        with open(p, encoding="utf-8") as f:
            data = json.load(f)
        for k in [k for k in data if k.startswith("vadsrijk.z9spelen.") and k not in t]:
            del data[k]
        data.update(t)
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, ensure_ascii=False, indent=2)
            f.write("\n")
    assert set(VORM) == set(BLOKNAMEN)
    print("vadsrijk_z9spelen: %d texts, %d blocks" % (len(t), len(VORM)))


if __name__ == "__main__":
    _direct()
