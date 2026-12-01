"""
Zone 9 Het Opengeslagen Boek, slice decor (Java: feature/vadsrijk/zone9/decor): pop-up decors, closing-line boards, dog-ear, Spiegelwater.
Blocks (no items, no loot, unbreakable, no collision; what they show is drawn per viewer):
  vr_z9_decor[nr=1..13]           invisible anchor of a decor
  vr_z9_slotbord[facing,nr=1..13] an empty paper board on a post; the closing line is drawn on it
  vr_z9_ezelsoor                  invisible: the folded corner of 58 x 58, the block is its middle
  vr_z9_spiegel                   invisible: one above the water in the middle of the Spiegelwater
The moving parts are vox files (tools/vadsrijk/zone9/decor_vox.py). The word under the dog-ear is in no text, texture or tile.
Texts: Dutch, en_us the same Dutch (h.lang(key, v, v)).

Standalone (from the project root): python tools/features/vadsrijk_z9decor.py
"""
import json
import os

from PIL import Image

A = os.path.join("src", "main", "resources", "assets", "guhs")
SLOT = {
    "toren": "En ze bleef lekker boven, tot de thee op was. De thee is nooit op.",
    "doorn": "En ze sliepen nog lang, en toen nog langer.",
    "bigguhs": "En er was genoeg huis voor iedereen, met een beetje mosterd.",
    "guhbin": "En iedereen kreeg er twee, want van één is nog nooit iemand dik geworden.",
    "balzaal": "En om twaalf uur gingen ze allemaal naar bed, behalve de muizen. Die hadden overuren.",
    "oma": "En oma paste makkelijk in bed, want de wolf schoof op.",
    "blubs": "En iedereen was de mooiste, om de beurt, volgens het rooster.",
    "kikker": "En hij bleef een kikker, maar wel een met een uitnodiging.",
    "lelijk": "En hij werd geen zwaan. Hij werd gewoon wat groter, en dat was ook mooi.",
    "guheizer": "En ze kregen het allemaal koud, en daarna heel gezellig.",
    "alice": "En toen werd ze wakker, keek even rond, en ging toch nog een keer terug.",
    "laars": "En de laars werd een kasteel, want iedereen kneep zijn ogen een beetje dicht.",
    "repel": "En niemand zei zijn naam, en iedereen wist hem.",
}
TEKSTEN = {
    "block.guhs.vr_z9_decor": "Opengaand decor",
    "block.guhs.vr_z9_slotbord": "Bordje voor een slotregel",
    "block.guhs.vr_z9_ezelsoor": "Het ezelsoor",
    "block.guhs.vr_z9_spiegel": "Het Spiegelwater",
}
TEKSTEN.update({"vadsrijk.z9decor.slot." + k: v for k, v in SLOT.items()})


def _schrijf(pad, obj):
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    with open(pad, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")


def _r(x, y, s):
    h = (x * 374761393 + y * 668265263 + s * 2147483647) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65536.0


def vel():
    """32 x 32 = two blocks of the folded page, seen from its back: paper with a little fibre and faint ruled lines (the print shines through)."""
    im = Image.new("RGBA", (32, 32))
    for y in range(32):
        for x in range(32):
            f = 0.965 + 0.03 * _r(x // 2, y, 3) + (0.02 if _r(x, y, 4) > 0.93 else 0)
            if y % 16 == 8 and _r(x // 3, y, 5) > 0.3:
                f *= 0.955
            im.putpixel((x, y), tuple(min(255, int(q * f)) for q in (244, 236, 212)) + (255,))
    return im


def _doos(a, b, tex, uv=None):
    return {"from": a, "to": b, "faces": {k: {"texture": tex, "uv": uv or [0, 0, 16, 16]} for k in ("north", "south", "east", "west", "up", "down")}}


def bord():
    """Front to the south: post, paper panel 2.4 x 1.4 blocks, birch rim, little golden corners."""
    el = [_doos([7, 0, 6.5], [9, 9, 8.5], "#hout", [7, 0, 9, 9]), _doos([-11, 8, 7], [27, 30, 8.5], "#papier")]
    el += [_doos([-12, 7, 6.6], [28, 8, 8.9], "#hout", [0, 0, 16, 1]), _doos([-12, 30, 6.6], [28, 31, 8.9], "#hout", [0, 0, 16, 1]),
           _doos([-12, 8, 6.6], [-11, 30, 8.9], "#hout", [0, 0, 1, 16]), _doos([27, 8, 6.6], [28, 30, 8.9], "#hout", [0, 0, 1, 16])]
    for x in (-12.5, 26.5):
        for y in (6.5, 29.5):
            el.append(_doos([x, y, 6.3], [x + 2, y + 2, 9.2], "#goud", [4, 4, 6, 6]))
    return {"textures": {"hout": "minecraft:block/stripped_birch_log", "papier": "guhs:block/z9/papier", "goud": "minecraft:block/gold_block", "particle": "guhs:block/z9/papier"},
            "elements": el}


def assets():
    leeg = {"textures": {"particle": "guhs:block/z9/papier"}}
    for q in ("decor", "ezelsoor", "spiegel"):
        _schrijf(os.path.join(A, "blockstates", "vr_z9_%s.json" % q), {"variants": {"": {"model": "guhs:block/z9/decor_leeg"}}})
    _schrijf(os.path.join(A, "models", "block", "z9", "decor_leeg.json"), leeg)
    _schrijf(os.path.join(A, "models", "block", "z9", "slotbord.json"), bord())
    _schrijf(os.path.join(A, "blockstates", "vr_z9_slotbord.json"), {"variants": {"facing=%s" % f: dict({"model": "guhs:block/z9/slotbord"}, **({"y": y} if y else {}))
                                                                              for f, y in (("south", 0), ("west", 90), ("north", 180), ("east", 270))}})
    p = os.path.join(A, "textures", "entity", "vr_z9_ezelsoor.png")
    os.makedirs(os.path.dirname(p), exist_ok=True)
    vel().save(p)


def build(h):
    assets()
    for k, v in TEKSTEN.items():
        h.lang(k, v, v)


def _direct():
    assets()
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            data = json.load(f)
        data.update(TEKSTEN)
        _schrijf(p, data)
    print(f"vadsrijk_z9decor: {len(TEKSTEN)} texts")


if __name__ == "__main__":
    _direct()
