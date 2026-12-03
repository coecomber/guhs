"""Zone 10 hall 6 (slice hal67): the lava flower of Het Duimtuintje (guhs:vr_zone10_hal6_lavabloem): a cross plant that glows a little
and never burns (Java: zone10/hallen/Z10Hal6Blokken). Assets + texts; run standalone from the project root, or through the hallen TF
module (tools/features/vadsrijk_zone10_hallen.py calls build(h)).

python tools/vadsrijk/zone10/hal_6_bloem.py
"""
import json
import os
import random

from PIL import Image

NAAM = "vr_zone10_hal6_lavabloem"
TEKSTEN = {f"block.guhs.{NAAM}": "Lavabloem",
           f"item.guhs.{NAAM}": "Lavabloem",
           "vadsrijk.zone10hallen.lavabloem.uitleg": "Groeit alleen waar het warm is. Brandt niet. Niet aankomen (zegt de Duim)."}


def textuur():
    """16 x 16: a dark basalt stem with two leaves, a cup of glowing orange petals with a yellow heart."""
    r = random.Random(61)
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = im.load()
    for y in range(7, 16):
        px[7, y] = (52, 48, 50, 255)
        if y % 3 == 0:
            px[8, y] = (70, 64, 66, 255)
    for (x, y) in ((5, 12), (6, 11), (9, 10), (10, 9), (4, 13), (11, 10)):
        px[x, y] = (88, 74, 60, 255)
    blad = [(4, 3), (5, 2), (6, 2), (9, 2), (10, 2), (11, 3), (3, 4), (12, 4), (3, 5), (12, 5), (4, 6), (11, 6), (5, 7), (10, 7),
            (6, 3), (9, 3), (5, 3), (10, 3), (4, 4), (11, 4), (4, 5), (11, 5), (5, 6), (10, 6), (6, 7), (9, 7)]
    for (x, y) in blad:
        c = r.choice([(255, 118, 32), (240, 84, 24), (255, 146, 40), (222, 60, 20)])
        px[x, y] = c + (255,)
    for (x, y) in ((6, 4), (7, 4), (8, 4), (9, 4), (6, 5), (7, 5), (8, 5), (9, 5), (7, 6), (8, 6), (7, 3), (8, 3)):
        px[x, y] = r.choice([(255, 214, 80), (255, 236, 130), (255, 190, 60)]) + (255,)
    px[7, 1] = (255, 120, 40, 255)
    px[8, 1] = (255, 120, 40, 255)
    return im


def _w(p, obj):
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)
        f.write("\n")


def assets(A):
    _w(os.path.join(A, "blockstates", f"{NAAM}.json"), {"variants": {"": {"model": f"guhs:block/{NAAM}"}}})
    _w(os.path.join(A, "models", "block", f"{NAAM}.json"), {"parent": "minecraft:block/cross", "render_type": "minecraft:cutout",
                                                           "textures": {"cross": f"guhs:block/{NAAM}"}})
    _w(os.path.join(A, "models", "item", f"{NAAM}.json"), {"parent": "minecraft:item/generated", "textures": {"layer0": f"guhs:block/{NAAM}"}})
    _w(os.path.join(A, "items", f"{NAAM}.json"), {"model": {"type": "minecraft:model", "model": f"guhs:item/{NAAM}"}})
    p = os.path.join(A, "textures", "block", f"{NAAM}.png")
    os.makedirs(os.path.dirname(p), exist_ok=True)
    textuur().save(p)


def build(h):
    assets(h.A)
    for k, v in TEKSTEN.items():
        h.lang(k, v, v)


def _direct():
    a = os.path.join("src", "main", "resources", "assets", "guhs")
    assets(a)
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(a, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            data = json.load(f)
        data.update(TEKSTEN)
        _w(p, data)
    print(f"hal_6_bloem: {NAAM} + {len(TEKSTEN)} texts")


if __name__ == "__main__":
    _direct()
