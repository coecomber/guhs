"""
Zone 10 De Holle Berg, the finishing slice, part "sier" (helper of vadsrijk_zone10_afwerking.py; not a feature itself):

  - the deco blocks guhs:vr_zone10_sier_<id> of the deco recipes (Java: zone10/afwerking/Z10Sier, recipes post_zone10_<id> in ambacht/Recepten):
    Mijnbelletje, Spaarschachtkist, Vispotje, Onderdekentje, Bergsoep, Knus-sokken (the Duimkoekje is spelen's block): blockstates (facing),
    block + item models, 16 px textures (PIL), loot tables, mineable tags;
  - the Kledingkast's hat Vingerhoedje (accessoire:zone10_vingerhoedje: models/item/vr_t_kleding/accessoire_zone10_vingerhoedje.json + the item
    vr_t_kleding_accessoire_zone10_vingerhoedje), the texts of the trail Duimafdrukjes and the aura Lamp van Knipperlicht (Java:
    zone10/afwerking/Z10Sierkleding; drawn in kleding/client/Effecten);
  - all texts (Dutch, en_us the same Dutch, never a long dash).

    PYTHONPATH="tools;tools/features" python tools/features/zone10_afwerking_sier.py     # assets only (textures, models, loot, tags)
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
D = os.path.join(ROOT, "src", "main", "resources", "data")
TB = os.path.join(A, "textures", "block", "zone10sier")
TI = os.path.join(A, "textures", "item", "vr_t_kleding")
VOOR = "vr_zone10_sier_"

# id -> (name, lore)
SIER = {
    "mijnbelletje": ("Mijnbelletje", "Een klein belletje van zingend erts. Het is zwaar, maar het klinkt licht."),
    "spaarschachtkist": ("Spaarschachtkist", "Sparen is ook geven. Aan later."),
    "vispotje": ("Vispotje", "Een glimvis in een pot geeft licht voor een nacht. Daarna wil hij terug."),
    "onderdekentje": ("Onderdekentje", "Er is altijd nog een bed. Dan leg je er een tweede deken op."),
    "bergsoep": ("Bergsoep", "Linksom geroerd. Wie binnenkomt, krijgt soep. Ook als hij net soep had."),
    "knus_sokken": ("Knus-sokken", "Iedereen heeft koude voeten. Zelfs wie van steen is."),
}
# the recipe order of Z10Sier.RECEPTEN (the Duimkoekje is spelen's block, its name is theirs)
RECEPTEN = {"onderdekentje": "Onderdekentje", "knus_sokken": "Knus-sokken", "bergsoep": "Bergsoep", "spaarschachtkist": "Spaarschachtkist",
            "duimkoekje": "Duimkoekje", "vispotje": "Vispotje", "mijnbelletje": "Mijnbelletje"}
HANGEND = ("mijnbelletje", "knus_sokken")
DOORZICHTIG = ("vispotje",)


def teksten():
    t = {}
    for k, (naam, lore) in SIER.items():
        t[f"block.guhs.{VOOR}{k}"] = naam
        t[f"vadsrijk.zone10afwerking.sier.{k}"] = lore
    for k, naam in RECEPTEN.items():
        t[f"vadsrijk.ambacht.recept.post_zone10_{k}"] = naam + " (naar huis)"
    K = "vadsrijk.kleding.ding."
    t[K + "accessoire.zone10_vingerhoedje"] = "Vingerhoedje"
    t[K + "accessoire.zone10_vingerhoedje.bron"] = "Zeldzaam in de kist van De Grote Pers (niet bij je eerste keer)."
    t[K + "spoor.zone10_duimafdrukjes"] = "Duimafdrukjes"
    t[K + "spoor.zone10_duimafdrukjes.bron"] = "Zeldzaam in de kist van De Grote Pers (niet bij je eerste keer)."
    t[K + "aura.zone10_knipperlicht"] = "Lamp van Knipperlicht"
    t[K + "aura.zone10_knipperlicht.bron"] = "Zeldzaam in de kist van Knipperlicht in De Diepe Mijn (niet bij je eerste keer)."
    t["vadsrijk.zone10afwerking.lamp.gevonden"] = "%s vond de Lamp van Knipperlicht! Sta stil en hij knippert: kort, kort, kort, lang."
    return t


# ---------------------------------------------------------------------------------------------------------------- pixels
def _r(x, y, s=0):
    h = (x * 374761393 + y * 668265263 + s * 2147483647) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65536.0


def _hex(c):
    return ((c >> 16) & 255, (c >> 8) & 255, c & 255) if isinstance(c, int) else c


def _kl(c, f):
    return tuple(max(0, min(255, int(round(q * f)))) for q in _hex(c)[:3])


def _tex(naam, fn, waar=TB, n=16):
    os.makedirs(waar, exist_ok=True)
    im = Image.new("RGBA", (n, n))
    for y in range(n):
        for x in range(n):
            c = fn(x, y)
            c = _hex(c) if isinstance(c, int) else c
            im.putpixel((x, y), tuple(c) if len(c) == 4 else (*c, 255))
    im.save(os.path.join(waar, naam + ".png"))


def _vlak(c, s, ruis=0.07):
    return lambda x, y: _kl(c, 1 + (_r(x, y, s) - 0.5) * ruis * 2)


def texturen():
    _tex("messing", lambda x, y: _kl(0xD8B048, 1.18 if (x + y) % 7 == 0 else 0.82 if x in (0, 15) else 1 + (_r(x, y, 1) - .5) * .1))
    _tex("ijzer", _vlak(0x5A5E66, 3, 0.1))
    _tex("hout", lambda x, y: _kl(0x8A5A34, (0.84 if y % 4 == 0 else 1.0) * (1 + (_r(x // 3, y, 4) - .5) * .14)))
    _tex("goud", lambda x, y: _kl(0xF0C848, 1.15 if (x * 3 + y) % 9 == 0 else 1 + (_r(x, y, 5) - .5) * .08))
    _tex("kristal", lambda x, y: _kl(0xF49CC8, 1.25 if (x + 2 * y) % 6 == 0 else 1 + (_r(x, y, 6) - .5) * .16))
    _tex("glas", lambda x, y: (230, 246, 255, 200) if x in (0, 15) or y in (0, 15) else (255, 255, 255, 170) if x in (2, 3) and 2 < y < 10 else (200, 232, 250, 70))
    _tex("water", lambda x, y: (*_kl(0x3C9CC8, 1 + (_r(x, y, 7) - .5) * .2), 150))
    _tex("vis", lambda x, y: _kl(0xFFB060, 1.25 if (x + y) % 5 == 0 else 1 + (_r(x, y, 8) - .5) * .12) if 2 < y < 13 else _kl(0xFFE0A0, 1))
    _tex("kurk", lambda x, y: _kl(0xB8875A, 0.8 if _r(x, y, 9) < .2 else 1 + (_r(x, y, 10) - .5) * .12))
    # the blanket: orange and red knit with a cream stripe
    _tex("deken", lambda x, y: _kl(0xFFF0D8 if y % 8 in (3, 4) else 0xE8782C if (x // 4 + y // 8) % 2 == 0 else 0xC8402C,
                                    0.88 if (x + y) % 2 == 0 else 1.0))
    _tex("pot", lambda x, y: _kl(0xB06038, 0.82 if y in (3, 12) else 1 + (_r(x, y, 11) - .5) * .1))
    _tex("soep", lambda x, y: _kl(0xF0A040 if _r(x, y, 12) > .18 else 0x7CB050 if _r(x, y, 13) > .5 else 0xFFF0C0, 1 + (_r(x, y, 14) - .5) * .1))
    # the socks: red with white rings, the heel and toe white
    _tex("sok", lambda x, y: _kl(0xFFF4EA if y % 6 in (0, 1) else 0xD8384A, 0.9 if x % 2 == 0 else 1.0))
    _tex("sokhiel", _vlak(0xFFF4EA, 15, 0.05))
    # the thimble: silver with dimples (a tint-free silver; the dye tints it)
    _tex("accessoire_zone10_vingerhoedje", lambda x, y: _kl(0xC8CCD4, 0.72 if x % 3 == 1 and y % 3 == 1 else 1.12 if x % 3 == 0 and y % 3 == 0 else 1.0),
         waar=TI)


# ---------------------------------------------------------------------------------------------------------------- models
KANTEN = ("north", "south", "east", "west", "up", "down")


def _box(fr, to, tex, rot=None, kanten=KANTEN, vlak=None, tint=False):
    """A cuboid; every face takes a piece of its own size from the texture's corner (vlak: another texture per face)."""
    dx, dy, dz = (to[i] - fr[i] for i in range(3))
    maat = {"north": (dx, dy), "south": (dx, dy), "east": (dz, dy), "west": (dz, dy), "up": (dx, dz), "down": (dx, dz)}
    faces = {}
    for k in kanten:
        w, h = maat[k]
        f = {"uv": [0, 0, round(max(0.5, min(16, w)), 3), round(max(0.5, min(16, h)), 3)], "texture": "#" + (vlak or {}).get(k, tex)}
        if tint:
            f["tintindex"] = 0
        faces[k] = f
    e = {"from": [round(v, 3) for v in fr], "to": [round(v, 3) for v in to], "faces": faces}
    if rot:
        as_, hoek, orig = rot
        e["rotation"] = {"angle": hoek, "axis": as_, "origin": list(orig)}
    return e


def sier_modellen():
    """{id: (elements, particle texture)} in block space, authored facing north (the hanging ones: their back on the wall at z 16)."""
    m = {}
    # a little bell on a wall bracket
    m["mijnbelletje"] = ([_box([6, 11.5, 15], [10, 15.5, 16], "hout"), _box([7.4, 13, 10.2], [8.6, 14.2, 15], "hout"),
                          _box([7.6, 12, 10.6], [8.4, 13, 11.4], "ijzer"),
                          _box([6.6, 10, 9.1], [9.4, 12, 11.9], "messing"), _box([5.6, 5, 8.1], [10.4, 10, 12.9], "messing"),
                          _box([5, 4, 7.5], [11, 5, 13.5], "messing"), _box([7.5, 2.6, 10], [8.5, 4, 11], "ijzer")], "messing")
    # a small chest with iron bands, a gold lock and a pink crystal on top
    m["spaarschachtkist"] = ([_box([2, 0, 3], [14, 7, 13], "hout"), _box([1.8, 7, 2.8], [14.2, 9.6, 13.2], "hout"),
                              _box([3.5, 0, 2.7], [4.5, 9.8, 13.3], "ijzer"), _box([11.5, 0, 2.7], [12.5, 9.8, 13.3], "ijzer"),
                              _box([7, 4.6, 2.3], [9, 7.6, 2.8], "goud"),
                              _box([6.6, 9.6, 6.6], [8.4, 12.4, 8.4], "kristal", rot=("y", 22.5, (7.5, 10, 7.5))),
                              _box([8.6, 9.6, 8.2], [9.8, 11.2, 9.4], "kristal", rot=("y", -22.5, (9.2, 10, 8.8)))], "hout")
    # a jar with a glowing fish, a cork and a string
    m["vispotje"] = ([_box([5.2, 0.4, 5.2], [10.8, 7.6, 10.8], "water", kanten=("north", "south", "east", "west", "up")),
                      _box([6.4, 3, 7.6], [9.4, 5.2, 8.4], "vis"), _box([9.4, 3.3, 7.7], [10.4, 4.9, 8.3], "vis"),
                      _box([4.6, 0, 4.6], [11.4, 9, 11.4], "glas"), _box([5.6, 9, 5.6], [10.4, 10, 10.4], "glas"),
                      _box([6.2, 10, 6.2], [9.8, 11.6, 9.8], "kurk"), _box([5.4, 9.2, 5.4], [10.6, 9.6, 10.6], "kurk")], "glas")
    # a folded blanket
    m["onderdekentje"] = ([_box([1.5, 0, 2.5], [14.5, 1.8, 13.5], "deken"), _box([1.5, 1.8, 2.5], [14.5, 3.4, 11.5], "deken"),
                           _box([2.2, 3.4, 3.2], [13.8, 4.8, 10.2], "deken")], "deken")
    # a pot of soup with a ladle
    pot = [_box([4, 0, 4], [12, 1, 12], "pot"), _box([4, 1, 4], [12, 6.2, 12], "pot", vlak={"up": "soep"}),
           _box([3, 1, 3], [13, 7, 4], "pot"), _box([3, 1, 12], [13, 7, 13], "pot"), _box([3, 1, 4], [4, 7, 12], "pot"), _box([12, 1, 4], [13, 7, 12], "pot"),
           _box([1.6, 4, 7.2], [3, 5.2, 8.8], "pot"), _box([13, 4, 7.2], [14.4, 5.2, 8.8], "pot"),
           _box([9.6, 5, 7.6], [10.6, 13, 8.4], "hout", rot=("z", 22.5, (10, 6, 8)))]
    m["bergsoep"] = (pot, "pot")
    # two knitted socks on a peg
    sokken = [_box([7, 13.4, 14.4], [9, 15.4, 16], "hout"), _box([2, 14, 14.6], [14, 14.6, 15.2], "hout")]
    for x0 in (2.6, 9.4):
        sokken += [_box([x0, 6, 13.2], [x0 + 4, 14, 15], "sok"), _box([x0, 3, 13.2], [x0 + 4, 6, 15], "sokhiel"),
                   _box([x0, 3, 10.4], [x0 + 4, 5.6, 13.2], "sok"), _box([x0 + 0.3, 3.2, 9.4], [x0 + 3.7, 5.3, 10.4], "sokhiel")]
    m["knus_sokken"] = (sokken, "sok")
    return m


def hoed_elementen():
    """The thimble on top of the head (item space: the head is px x 4..12, y 0..8, z 4..12)."""
    r = None
    return [_box([5.3, 8, 5.3], [10.7, 8.8, 10.7], "t", rot=r, tint=True), _box([5.6, 8.8, 5.6], [10.4, 11.4, 10.4], "t", rot=r, tint=True),
            _box([6.1, 11.4, 6.1], [9.9, 12.6, 9.9], "t", rot=r, tint=True), _box([6.8, 12.6, 6.8], [9.2, 13.1, 9.2], "t", rot=r, tint=True)]


# ---------------------------------------------------------------------------------------------------------------- json
def _w(pad, obj):
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    with open(pad, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")


def _texmap(elementen):
    t = {}
    for e in elementen:
        for f in e["faces"].values():
            t[f["texture"][1:]] = "guhs:block/zone10sier/" + f["texture"][1:]
    return t


def _tag(pad, waarden):
    p = os.path.join(D, pad + ".json")
    d = {"replace": False, "values": []}
    if os.path.isfile(p):
        with open(p, encoding="utf-8") as f:
            d = json.load(f)
    nieuw = [v for v in waarden if v not in d["values"]]
    if nieuw:
        d["values"] += nieuw
        _w(p, d)


HOEK = {"north": 0, "east": 90, "south": 180, "west": 270}


def modellen():
    ref = "guhs:block/zone10sier/"
    for n, (el, deel) in sier_modellen().items():
        t = _texmap(el)
        t["particle"] = ref + deel
        mod = {"parent": "minecraft:block/block", "textures": t, "elements": el}
        if n in DOORZICHTIG:
            mod["render_type"] = "minecraft:translucent"
        _w(os.path.join(A, "models", "block", "zone10sier", n + ".json"), mod)
        blok = VOOR + n
        _w(os.path.join(A, "blockstates", blok + ".json"), {"variants": {"facing=" + k: dict(model=ref + n, **({"y": h} if h else {})) for k, h in HOEK.items()}})
        _w(os.path.join(A, "models", "item", blok + ".json"), {"parent": ref + n})
        _w(os.path.join(A, "items", blok + ".json"), {"model": {"type": "minecraft:model", "model": "guhs:item/" + blok}})
        _w(os.path.join(D, "guhs", "loot_table", "blocks", blok + ".json"), {"type": "minecraft:block", "pools": [
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "guhs:" + blok}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    mc = os.path.join("minecraft", "tags", "block", "mineable")
    _tag(os.path.join(mc, "axe"), ["guhs:" + VOOR + "spaarschachtkist"])
    _tag(os.path.join(mc, "pickaxe"), ["guhs:" + VOOR + k for k in ("mijnbelletje", "vispotje", "bergsoep")])
    # the hat of the Kledingkast
    tex = "guhs:item/vr_t_kleding/accessoire_zone10_vingerhoedje"
    _w(os.path.join(A, "models", "item", "vr_t_kleding", "accessoire_zone10_vingerhoedje.json"), {"textures": {"t": tex, "particle": tex},
                                                                                                   "elements": hoed_elementen()})
    _w(os.path.join(A, "items", "vr_t_kleding_accessoire_zone10_vingerhoedje.json"),
       {"model": {"type": "minecraft:model", "model": "guhs:item/vr_t_kleding/accessoire_zone10_vingerhoedje", "tints": [{"type": "minecraft:dye", "default": -1}]}})


def assets():
    if Image is not None:
        texturen()
    else:
        print("zone10_afwerking_sier: no PIL, textures skipped")
    modellen()


def build(h):
    assets()
    for k, v in teksten().items():
        h.lang(k, v, v)


if __name__ == "__main__":
    assets()
    print(f"zone10_afwerking_sier: {len(SIER)} deco blocks + the Vingerhoedje written (assets only; texts via vadsrijk_zone10_afwerking.py)")
