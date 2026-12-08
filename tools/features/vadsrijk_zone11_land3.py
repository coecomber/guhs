"""
Zone 11 Het Keizerrijk, slice land3 (land III Grauwhoven: the city, Het Grote Loket, Het Stempelpaleis, Plein van de Wachtrij, De
Omroeptoren, De Kleurkelder; the build is map tiles from tools/vadsrijk/zone11/land3.py and anchors in PL/land3.json).

Writes the one own block: vr_zone11_potjes, De Kleurkelder's glowing jar shelf (blockstate with FACING, model with five jars, each its
own tint index = its own colour from the client, the jar faces lit from inside; a greyscale jar texture), and the texts (Dutch; en_us
the same Dutch, never a long dash), lang prefix vadsrijk.zone11land3.*.

Standalone (writes the assets and nl_nl/en_us directly):
    PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_zone11_land3.py
"""
import json
import os

from PIL import Image

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HIER))
A = os.path.join(ROOT, "src", "main", "resources", "assets", "guhs")
TB = os.path.join(A, "textures", "block", "vadsrijk", "zone11")

TEKSTEN = {
    "block.guhs.vr_zone11_potjes": "Potjes kleur",
    "vadsrijk.zone11land3.potjes.uitleg": "Moeder Kwast heeft elke kleur van de stad bewaard. Potje voor potje.",
}


def _json(p, d):
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8", newline="\n") as fh:
        json.dump(d, fh, indent=2, ensure_ascii=False)
        fh.write("\n")


def tex_potje():
    """greyscale jar (the tint colours it): a light body with a shine and a darker rim; transparent outside is not needed (cube faces)."""
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = im.load()
    for x in range(16):
        for y in range(16):
            v = 215
            if x in (0, 15) or y == 15:
                v = 150
            if y < 3:
                v = 185
            if x in (3, 4) and 4 <= y <= 11:
                v = 255
            px[x, y] = (v, v, v, 255)
    return im


def _el(a, b, tex, tint=None, licht=None, cull=False):
    vlak = {}
    for f in ("north", "south", "east", "west", "up", "down"):
        d = {"texture": tex}
        if tint is not None:
            d["tintindex"] = tint
        vlak[f] = d
    e = {"from": a, "to": b, "faces": vlak}
    if licht:
        e["light_emission"] = licht
        e["shade"] = False
    return e


def model():
    hout = "#hout"
    pot = "#pot"
    els = [
        _el([0, 0, 14], [16, 16, 16], hout),           # back
        _el([0, 0, 3], [16, 2, 16], hout),            # bottom shelf
        _el([0, 8, 7], [16, 9, 16], hout),            # middle shelf
    ]
    onder = [(1, 5, 7), (6, 10, 6), (11, 15, 7)]     # three jars below (x0, x1, height)
    for n, (x0, x1, h) in enumerate(onder):
        els.append(_el([x0, 2, 5], [x1, 2 + h, 9], pot, tint=n, licht=12))
        els.append(_el([x0 + .5, 2 + h, 5.5], [x1 - .5, 3 + h, 8.5], hout))
    boven = [(2.5, 7, 5), (9, 13.5, 6)]
    for n, (x0, x1, h) in enumerate(boven, start=3):
        els.append(_el([x0, 9, 9], [x1, 9 + h, 13], pot, tint=n, licht=12))
        els.append(_el([x0 + .5, 9 + h, 9.5], [x1 - .5, 10 + h, 12.5], hout))
    return {"parent": "minecraft:block/block", "ambientocclusion": False,
            "textures": {"hout": "minecraft:block/dark_oak_planks", "pot": "guhs:block/vadsrijk/zone11/potje",
                         "particle": "guhs:block/vadsrijk/zone11/potje"},
            "elements": els}


def build(h):
    _json(os.path.join(A, "models", "block", "vadsrijk", "zone11", "potjes.json"), model())
    rot = {"north": 0, "east": 90, "south": 180, "west": 270}
    _json(os.path.join(A, "blockstates", "vr_zone11_potjes.json"),
          {"variants": {f"facing={f}": {"model": "guhs:block/vadsrijk/zone11/potjes", "y": r} if r else
                        {"model": "guhs:block/vadsrijk/zone11/potjes"} for f, r in rot.items()}})
    os.makedirs(TB, exist_ok=True)
    tex_potje().save(os.path.join(TB, "potje.png"))
    for k, v in TEKSTEN.items():
        h.lang(k, v, v)


class _Direct:
    def __init__(self):
        self.lang_nl, self.lang_en = {}, {}

    def lang(self, k, en, nl):
        self.lang_nl[k] = nl
        self.lang_en[k] = en


def _direct():
    h = _Direct()
    build(h)
    for taal, t in (("nl_nl", h.lang_nl), ("en_us", h.lang_en)):
        p = os.path.join(A, "lang", taal + ".json")
        with open(p, encoding="utf-8") as fh:
            d = json.load(fh)
        d.update(t)
        _json(p, d)
    print(f"vadsrijk_zone11_land3: {len(h.lang_nl)} texts, assets written")


if __name__ == "__main__":
    _direct()
