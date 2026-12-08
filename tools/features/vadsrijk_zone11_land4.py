"""
Zone 11 Het Keizerrijk, slice land4 (land IV De Hongertrappen, the Burcht and De Lege Schaal; tiles by tools/vadsrijk/zone11/land4.py, places
in PL/land4.json). This module: the assets and texts of the slice's own block, the offering bowl `vr_zone11_offerschaal` (an empty stone
bowl on a short foot, one on every landing of De Hongertrappen; right-click = the story's "leg er iets in", else the line in its rim).
Texts: Dutch, en_us the same Dutch (h.lang(key, v, v)); prefix vadsrijk.zone11land4.*; never a long dash.
Run alone: PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_zone11_land4.py
"""
import json
import os

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HIER))
A = os.path.join(ROOT, "src", "main", "resources", "assets", "guhs")
BLOK = "vr_zone11_offerschaal"
K = "vadsrijk.zone11land4."

TEKSTEN = {
    "block.guhs." + BLOK: "Lege offerschaal",
    K + "offerschaal.leeg": "In de rand van de schaal is gekrast: AFGIFTE. Hij is leeg. Hij weegt niks. Er staat niemand bij.",
    K + "offerschaal.vol": "Er ligt iets in de schaal. Van jou. Het is genoeg.",
}


def _json(p, d):
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8", newline="\n") as fh:
        json.dump(d, fh, indent=2, ensure_ascii=False)
        fh.write("\n")


def model():
    """a foot of polished deepslate, a wide shallow bowl of polished blackstone on it (an empty inside)."""
    voet, kom = "minecraft:block/polished_deepslate", "minecraft:block/polished_blackstone"

    def doos(f, t, tex):
        return {"from": f, "to": t, "faces": {k: {"texture": tex} for k in ("north", "south", "east", "west", "up", "down")}}
    el = [
        doos([5, 0, 5], [11, 2, 11], "#voet"),
        doos([6, 2, 6], [10, 6, 10], "#voet"),
        doos([2, 6, 2], [14, 8, 14], "#kom"),
        doos([2, 8, 2], [14, 11, 3.5], "#kom"),
        doos([2, 8, 12.5], [14, 11, 14], "#kom"),
        doos([2, 8, 3.5], [3.5, 11, 12.5], "#kom"),
        doos([12.5, 8, 3.5], [14, 11, 12.5], "#kom"),
    ]
    return {"parent": "minecraft:block/block", "textures": {"voet": voet, "kom": kom, "particle": kom}, "elements": el}


def assets():
    _json(os.path.join(A, "models", "block", "vadsrijk", "zone11", BLOK + ".json"), model())
    var = {}
    for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        d = {"model": "guhs:block/vadsrijk/zone11/" + BLOK}
        if y:
            d["y"] = y
        var["facing=" + f] = d
    _json(os.path.join(A, "blockstates", BLOK + ".json"), {"variants": var})


def build(h):
    assets()
    for k, v in TEKSTEN.items():
        h.lang(k, v, v)


class _Direct:
    def __init__(self):
        self.lang_nl, self.lang_en = {}, {}

    def lang(self, k, en, nl):
        self.lang_nl[k] = nl
        self.lang_en[k] = en


if __name__ == "__main__":
    h = _Direct()
    build(h)
    for taal, t in (("nl_nl", h.lang_nl), ("en_us", h.lang_en)):
        p = os.path.join(A, "lang", taal + ".json")
        with open(p, encoding="utf-8") as fh:
            d = json.load(fh)
        d.update(t)
        _json(p, d)
    print(f"vadsrijk_zone11_land4: {len(h.lang_nl)} texts, assets written")
