"""
Zone 11 Het Keizerrijk, slice afwerking (the finishing touches; Java: feature/vadsrijk/zone11/afwerking):

  - the cosmetics nobody built (Z11Sierkleding): the hats Precies Passend Kroontje (the finale) and Grijphaakje (the raid, rare), the trail Sokjes
    (the raid, rare; drawn in kleding/client/Effecten): the two hat models (models/item/vr_t_kleding/accessoire_zone11_<naam>.json + the item
    vr_t_kleding_accessoire_zone11_<naam>, 16 px textures with PIL) and their texts;
  - the small story bits (Z11Verhaaltjes): Leerdammers luikje (the GOEDGEKEURD stamp on your hand at Het Grote Loket after hq10).
Texts: Dutch, en_us the same Dutch (h.lang(key, v, v)), never a long dash. Lang prefix vadsrijk.zone11afwerking.* (+ the Kledingkast's keys).

Standalone (writes the assets and nl_nl/en_us directly):
    PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_zone11_afwerking.py
"""
import json
import os

try:
    from PIL import Image
except ImportError:   # (the pipeline without PIL: models only)
    Image = None

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HIER))
A = os.path.join(ROOT, "src", "main", "resources", "assets", "guhs")
TI = os.path.join(A, "textures", "item", "vr_t_kleding")
K = "vadsrijk.kleding.ding."


def teksten():
    t = {
        K + "accessoire.zone11_kroontje": "Precies Passend Kroontje",
        K + "accessoire.zone11_kroontje.bron": "Voor wie de Keizer zijn koek gaf (De Lege Schaal). Het is te klein. Het past precies.",
        K + "accessoire.zone11_grijphaakje": "Grijphaakje",
        K + "accessoire.zone11_grijphaakje.bron": "Zeldzaam in de kist van Het Hof van Nooitgenoeg (niet bij je eerste keer). Er zit een bloem in.",
        K + "spoor.zone11_sokjes": "Sokjes",
        K + "spoor.zone11_sokjes.bron": "Zeldzaam in de kist van Het Hof van Nooitgenoeg (niet bij je eerste keer). Kleine sokjes achter je aan.",
        "vadsrijk.zone11afwerking.goedgekeurd": "Klets! Een stempel op je hand: GOEDGEKEURD. Je had niks gevraagd.",
    }
    for k, v in t.items():
        assert "—" not in v and "–" not in v, k
    return t


# ---------------------------------------------------------------------------------------------------------------- pixels
def _r(x, y, s=0):
    h = (x * 374761393 + y * 668265263 + s * 2147483647) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65536.0


def _kl(c, f):
    return tuple(max(0, min(255, int(round(q * f)))) for q in ((c >> 16) & 255, (c >> 8) & 255, c & 255))


def _tex(naam, fn, n=16):
    os.makedirs(TI, exist_ok=True)
    im = Image.new("RGBA", (n, n))
    for y in range(n):
        for x in range(n):
            c = fn(x, y)
            im.putpixel((x, y), tuple(c) if len(c) == 4 else (*c, 255))
    im.save(os.path.join(TI, naam + ".png"))


VOOR = "accessoire_zone11_"


def texturen():
    # the crown: warm gold with a shine every few pixels (tint-free gold; the dye tints it), the gems pink like a happy Mika's nose
    _tex(VOOR + "kroontje", lambda x, y: _kl(0xF0C048, 1.18 if (x * 3 + y) % 9 == 0 else 0.86 if y in (0, 15) else 1 + (_r(x, y, 1) - .5) * .1))
    _tex(VOOR + "kroontje_steen", lambda x, y: _kl(0xFF7AB8, 1.25 if x < 6 and y < 6 else 1 + (_r(x, y, 2) - .5) * .12))
    # the hook: grey grabber iron, a little rust; the flower: pink petals, a yellow heart, a green stalk
    _tex(VOOR + "grijphaakje", lambda x, y: _kl(0x8A8E96 if _r(x, y, 3) > .12 else 0xA06A48, 1.15 if (x + y) % 6 == 0 else 1 + (_r(x, y, 4) - .5) * .12))
    _tex(VOOR + "grijphaakje_blad", lambda x, y: _kl(0xFF9CCB, 1.12 if (x + y) % 4 == 0 else 1 + (_r(x, y, 5) - .5) * .1))
    _tex(VOOR + "grijphaakje_hart", lambda x, y: _kl(0xFFD84A, 1 + (_r(x, y, 6) - .5) * .14))
    _tex(VOOR + "grijphaakje_steel", lambda x, y: _kl(0x5AA84A, 1 + (_r(x, y, 7) - .5) * .14))


# ---------------------------------------------------------------------------------------------------------------- models
def _box(fr, to, tex, tint=False):
    """A cuboid; every face takes a piece of its own size from the texture's corner."""
    dx, dy, dz = (to[i] - fr[i] for i in range(3))
    maat = {"north": (dx, dy), "south": (dx, dy), "east": (dz, dy), "west": (dz, dy), "up": (dx, dz), "down": (dx, dz)}
    faces = {}
    for k, (w, h) in maat.items():
        f = {"uv": [0, 0, round(max(0.5, min(16, w)), 3), round(max(0.5, min(16, h)), 3)], "texture": "#" + tex}
        if tint:
            f["tintindex"] = 0
        faces[k] = f
    return {"from": [round(v, 3) for v in fr], "to": [round(v, 3) for v in to], "faces": faces}


def kroontje():
    """A crown much too small for a Keizer and exactly right for you: a band of 4.6 on top of the head (item space: the head is px x 4..12,
    y 0..8, z 4..12), four corner points and four middle points (taller), a pink stone on every side. Symmetric, so no front to get wrong."""
    e = [_box([5.7, 8, 5.7], [10.3, 9.3, 10.3], "t", tint=True)]
    for x0 in (5.7, 9.5):
        for z0 in (5.7, 9.5):
            e.append(_box([x0, 9.3, z0], [x0 + 0.8, 10.3, z0 + 0.8], "t", tint=True))
    for (x0, z0) in ((7.6, 5.7), (7.6, 9.5), (5.7, 7.6), (9.5, 7.6)):
        e.append(_box([x0, 9.3, z0], [x0 + 0.8, 11.0, z0 + 0.8], "t", tint=True))
        e.append(_box([x0 + 0.15, 11.0, z0 + 0.15], [x0 + 0.65, 11.4, z0 + 0.65], "s"))   # a little ball on the tip
    for (fr, to) in (([7.5, 8.35, 5.5], [8.5, 9.0, 5.7]), ([7.5, 8.35, 10.3], [8.5, 9.0, 10.5]),
                     ([5.5, 8.35, 7.5], [5.7, 9.0, 8.5]), ([10.3, 8.35, 7.5], [10.5, 9.0, 8.5])):
        e.append(_box(fr, to, "s"))
    return e


def grijphaakje():
    """A little Grijper hook on a clip on top of the head, bent forward like a question mark, with a pink flower hanging in its crook."""
    return [
        _box([6.6, 8, 7.4], [9.4, 8.6, 10.2], "t", tint=True),           # the clip on the head
        _box([7.5, 8.6, 8.6], [8.5, 12.6, 9.6], "t", tint=True),         # the shaft (a little to the back)
        _box([7.5, 12.6, 6.0], [8.5, 13.6, 9.6], "t", tint=True),        # the bend over the top
        _box([7.5, 11.4, 6.0], [8.5, 12.6, 7.0], "t", tint=True),        # the point, down at the front
        _box([7.55, 9.7, 7.3], [8.45, 11.2, 7.8], "g"),                  # the flower's stalk, hanging from the bend
        _box([7.1, 9.0, 7.05], [8.9, 9.8, 8.05], "b"),                   # the petals
        _box([7.45, 8.75, 7.25], [8.55, 9.05, 7.85], "b"),
        _box([7.6, 9.2, 6.95], [8.4, 9.6, 7.1], "h"),                    # the yellow heart, facing front
    ]


def _w(pad, obj):
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    with open(pad, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")


def modellen():
    pre = "guhs:item/vr_t_kleding/" + VOOR
    hoeden = {
        "kroontje": (kroontje(), {"t": pre + "kroontje", "s": pre + "kroontje_steen"}),
        "grijphaakje": (grijphaakje(), {"t": pre + "grijphaakje", "b": pre + "grijphaakje_blad", "h": pre + "grijphaakje_hart", "g": pre + "grijphaakje_steel"}),
    }
    for naam, (elementen, tex) in hoeden.items():
        _w(os.path.join(A, "models", "item", "vr_t_kleding", VOOR + naam + ".json"), {"textures": dict(tex, particle=tex["t"]), "elements": elementen})
        _w(os.path.join(A, "items", "vr_t_kleding_" + VOOR + naam + ".json"),
           {"model": {"type": "minecraft:model", "model": "guhs:item/vr_t_kleding/" + VOOR + naam, "tints": [{"type": "minecraft:dye", "default": -1}]}})
    return len(hoeden)


def assets():
    if Image is not None:
        texturen()
    else:
        print("vadsrijk_zone11_afwerking: no PIL, textures skipped")
    return modellen()


def build(h):
    assets()
    for k, v in teksten().items():
        h.lang(k, v, v)


def _direct():
    n = assets()
    t = teksten()
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            data = json.load(f)
        data.update(t)
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, indent=2, ensure_ascii=False)
            f.write("\n")
    print(f"vadsrijk_zone11_afwerking: {n} hats, {len(t)} texts")


if __name__ == "__main__":
    _direct()
