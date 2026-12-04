"""
Zone 10 De Holle Berg, the finishing slice (afwerking; Java: feature/vadsrijk/zone10/afwerking + zone10/decor): the leftovers of the other slices.

The parts live in helper modules (not features themselves; the wiki reads z(\d) from feature file names, so they are called zone10_afwerking_*):
  - zone10_afwerking_muziek.py: the music of the five films (koningslaan, keukenkatje, hartslag, poort_open, troonzaal10): sounds.json + lang;
  - zone10_afwerking_sier.py: the deco recipes (Z10Sier blocks: models, textures, loot, lang) and the cosmetics (Vingerhoedje, Duimafdrukjes,
    Lamp van Knipperlicht: models, lang);
  - the decor texts (strike signs etc.) here in DECOR.
Texts: Dutch, en_us the same Dutch (h.lang(key, v, v)), never a long dash. Lang prefix vadsrijk.zone10afwerking.*.

Standalone (writes sounds.json + nl_nl/en_us + the generated assets directly):
    PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_zone10_afwerking.py
"""
import importlib
import json
import os

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HIER))
A = os.path.join(ROOT, "src", "main", "resources", "assets", "guhs")
D = os.path.join(ROOT, "src", "main", "resources", "data", "guhs")

DELEN = ("zone10_afwerking_muziek", "zone10_afwerking_sier")

# the decor texts (strike signs in Dieptal after hq03, the stall signs in hall 7 after hq08; read by zone10/decor/Z10Wereldstand)
DECOR = {
    "vadsrijk.zone10afwerking.platte_top.warm": "Uit de spleten komt warme lucht. Het ruikt naar rook. De berg ademt weer.",
}
_STAKING = [("ZITTEN", "IS OOK", "WERK", "- Dieptal"), ("EERST", "SOEP.", "DAN", "PRATEN."), ("WIJ ZITTEN.", "JULLIE", "WACHTEN.", ""),
            ("KRISTAL", "BLIJFT", "THUIS.", "Kandij mag mee.")]
_KRAAM = [("SOKKEN", "VAN OMA", "Warm. Gratis.", "Wie wil er nog?"), ("POTJES EN", "PANNETJES", "Uit het oosten.", "Bijna heel."),
          ("KOEK", "van de Duim", "Zacht gedrukt.", "")]
for _i, _r in enumerate(_STAKING):
    for _n, _t in enumerate(_r):
        DECOR[f"vadsrijk.zone10afwerking.staking.{_i}.{_n}"] = _t
for _i, _r in enumerate(_KRAAM):
    for _n, _t in enumerate(_r):
        DECOR[f"vadsrijk.zone10afwerking.kraam.{_i}.{_n}"] = _t


def _delen():
    for naam in DELEN:
        yield importlib.import_module(naam)


def build(h):
    for m in _delen():
        m.build(h)
    for k, v in DECOR.items():
        h.lang(k, v, v)


class _Direct:
    """The h of the pipeline for a standalone run: lang and json patches straight into the resources."""

    def __init__(self):
        self.lang_nl, self.lang_en, self.patches = {}, {}, []

    def lang(self, k, en, nl):   # (make_v2 order: key, en, nl; zone 10 passes the same Dutch twice)
        self.lang_nl[k] = nl
        self.lang_en[k] = en

    def patch_json(self, pad, doe):
        self.patches.append((pad, doe))

    def w(self, pad, obj):
        _json(pad, obj)


def _json(p, d):
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8", newline="\n") as fh:
        if isinstance(d, (dict, list)):
            json.dump(d, fh, indent=2, ensure_ascii=False)
            fh.write("\n")
        else:
            fh.write(d)


def _direct():
    h = _Direct()
    build(h)
    for pad, doe in h.patches:
        with open(pad, encoding="utf-8") as fh:
            d = json.load(fh)
        doe(d)
        _json(pad, d)
    for taal, t in (("nl_nl", h.lang_nl), ("en_us", h.lang_en)):
        p = os.path.join(A, "lang", taal + ".json")
        with open(p, encoding="utf-8") as fh:
            d = json.load(fh)
        d.update(t)
        _json(p, d)
    print(f"vadsrijk_zone10_afwerking: {len(h.lang_nl)} texts, {len(h.patches)} json patches")


if __name__ == "__main__":
    _direct()
