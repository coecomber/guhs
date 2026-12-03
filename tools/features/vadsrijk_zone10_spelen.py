"""
Zone 10 De Holle Berg, slice spelen (Java: feature/vadsrijk/zone10/spelen: Lorrierace, Echospel, Kristalstemmen, Koekjespers).
The game props (GeckoLib box models with a little palette texture, drawn by zone 8's SpelProp renderer): the lorrie (and its ghost), five
crystal bells (each its own colour AND shape, lit and unlit), the pink glow of a tuned crystal, dough, cookie, pancake, thumb cookie, the
smallest press and its belt; three deco blocks for home and the cookie tray. Texts: vadsrijk_zone10_spelen_tekst.py (Dutch, en_us the same
Dutch, never a long dash). Model class from vadsrijk_z8spelen (read only).

Standalone (from the project root): python tools/features/vadsrijk_zone10_spelen.py
"""
import json
import os

from PIL import Image, ImageDraw

try:
    from features.vadsrijk_z8spelen import Model
    from features.vadsrijk_zone10_spelen_tekst import TEKSTEN
except ImportError:
    from vadsrijk_z8spelen import Model
    from vadsrijk_zone10_spelen_tekst import TEKSTEN

SUB = os.path.join("vadsrijk", "zone10spelen")
HOUT, DONKER, IJZER, LAMP, WIT, ZWART = (150, 104, 62), (104, 70, 42), (78, 80, 90), (255, 214, 110), (250, 250, 246), (28, 26, 30)
BELKLEUR = [(255, 140, 190), (120, 190, 255), (120, 230, 170), (255, 225, 110), (190, 150, 255)]


def _schrijf_json(p, data):
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write("\n")


def _png(p, im):
    os.makedirs(os.path.dirname(p), exist_ok=True)
    im.save(p)


def _verander(im, f):
    """A copy with every opaque pixel through f(r, g, b)."""
    im = im.copy()
    px = im.load()
    for x in range(im.width):
        for y in range(im.height):
            r, g, b, a = px[x, y]
            if a:
                px[x, y] = tuple(max(0, min(255, int(c))) for c in f(r, g, b)) + (a,)
    return im


# ---- models (front = -Z, 16 = one block) --------------------------------------------------------------------------------------------

def m_lorrie():
    m = Model("vr_zone10_spel_lorrie", 64, 64, 10)
    for x in (-8.5, 6.5):
        for z in (-7, 5):
            m.doos("root", (x, 0, z), (2, 4, 4), IJZER)
            m.doos("root", (x + (0.6 if x < 0 else -0.4), 1.2, z + 1.2), (0.8, 1.6, 1.6), DONKER)
    m.doos("root", (-7, 3, -10), (14, 1.5, 20), DONKER)
    m.doos("root", (-7.5, 3, -10), (1.5, 8, 20), HOUT)
    m.doos("root", (6, 3, -10), (1.5, 8, 20), HOUT)
    m.doos("root", (-7, 3, -10.5), (14, 8, 1.5), HOUT)
    m.doos("root", (-7, 3, 9), (14, 8, 1.5), HOUT)
    for x in (-7.8, 6.2):
        m.doos("root", (x, 10.5, -10.8), (1.6, 1, 21.6), IJZER)
        m.doos("root", (x, 5.5, -10.8), (1.6, 1, 21.6), IJZER)
    for z in (-10.8, 9.2):
        m.doos("root", (-7.8, 10.5, z), (15.6, 1, 1.6), IJZER)
    # the oil lamp in front and the guh eyes on the front plate
    m.doos("root", (-0.5, 11, -11.5), (1, 2.5, 1), IJZER)
    m.doos("root", (-1.5, 12.5, -13), (3, 3, 2.5), LAMP)
    m.doos("root", (-2, 15.5, -13.3), (4, 0.8, 3), IJZER)
    for x in (-4.6, 1.6):
        m.doos("root", (x, 5.6, -10.9), (3, 3, 0.5), WIT)
        m.doos("root", (x + 0.9, 6.1, -11.05), (1.4, 1.6, 0.3), ZWART)
    return m


def m_bel(i):
    """Five shapes: round, tall, wide, diamond, double; each on a little wooden stand."""
    m = Model(f"vr_zone10_spel_bel_{i + 1}", 32, 32, 20 + i)
    k = BELKLEUR[i]
    rand = tuple(int(c * 0.8) for c in k)
    m.doos("root", (-4, 0, -4), (8, 1.5, 8), DONKER)
    m.doos("root", (-0.75, 1.5, -0.75), (1.5, 4, 1.5), HOUT)
    if i == 0:
        m.doos("root", (-5, 5.5, -5), (10, 1.5, 10), rand)
        m.doos("root", (-4, 7, -4), (8, 6, 8), k)
        m.doos("root", (-3, 13, -3), (6, 2, 6), k)
    elif i == 1:
        m.doos("root", (-4, 5.5, -4), (8, 1.5, 8), rand)
        m.doos("root", (-3, 7, -3), (6, 10, 6), k)
        m.doos("root", (-2, 17, -2), (4, 1.5, 4), rand)
    elif i == 2:
        m.doos("root", (-6.5, 5.5, -6.5), (13, 1.5, 13), rand)
        m.doos("root", (-5.5, 7, -5.5), (11, 3.5, 11), k)
        m.doos("root", (-3.5, 10.5, -3.5), (7, 2.5, 7), k)
        m.doos("root", (-1.5, 13, -1.5), (3, 1.5, 3), rand)
    elif i == 3:
        m.doos("root", (-3.5, 7.5, -3.5), (7, 7, 7), k, rot=(45, 0, 45), piv=(0, 11, 0))
        m.doos("root", (-1, 5.5, -1), (2, 2.5, 2), rand)
    else:
        m.doos("root", (-4.5, 5.5, -4.5), (9, 1.5, 9), rand)
        m.doos("root", (-3.5, 7, -3.5), (7, 4, 7), k)
        m.doos("root", (-3, 11.5, -3), (6, 1, 6), rand)
        m.doos("root", (-2.5, 12.5, -2.5), (5, 3.5, 5), k)
        m.doos("root", (-1, 16, -1), (2, 1.5, 2), rand)
    return m


def m_kristalgloed():
    m = Model("vr_zone10_spel_kristalgloed", 32, 32, 30)
    roze, licht = (255, 120, 200), (255, 190, 232)
    m.doos("root", (-3, 0, -3), (6, 26, 6), roze, rot=(0, 15, 0), piv=(0, 0, 0))
    m.doos("root", (-1.5, 26, -1.5), (3, 4, 3), licht, rot=(0, 15, 0), piv=(0, 0, 0))
    m.doos("root", (2, 0, 1), (4, 17, 4), licht, rot=(0, 0, -12), piv=(4, 0, 3))
    m.doos("root", (-6, 0, -1), (4, 20, 4), roze, rot=(10, 0, 10), piv=(-4, 0, 1))
    m.doos("root", (-1, 0, 3), (3, 12, 3), licht, rot=(-14, 0, 0), piv=(0, 0, 4))
    return m


def m_deeg():
    m = Model("vr_zone10_spel_deeg", 16, 16, 31)
    m.doos("root", (-3, 0, -3), (6, 2.5, 6), (236, 214, 170))
    m.doos("root", (-2, 2.5, -2), (4, 1, 4), (244, 226, 188))
    return m


def m_koekje():
    m = Model("vr_zone10_spel_koekje", 16, 16, 32)
    k, roze = (210, 150, 80), (255, 150, 200)
    m.doos("root", (-3.5, 0, -2.5), (3.5, 1.5, 3), k)
    m.doos("root", (0, 0, -2.5), (3.5, 1.5, 3), k)
    m.doos("root", (-2.5, 0, 0.5), (5, 1.5, 2), k)
    m.doos("root", (-1, 0, 2.5), (2, 1.5, 1.5), k)
    m.doos("root", (-1.5, 1.5, -1.5), (3, 0.3, 2.5), roze)
    return m


def m_pannenkoek():
    m = Model("vr_zone10_spel_pannenkoek", 16, 16, 33)
    m.doos("root", (-4.5, 0, -4.5), (9, 0.6, 9), (228, 190, 120))
    m.doos("root", (-2, 0.6, -1), (2, 0.2, 2), (200, 150, 90))
    return m


def m_duimkoekje():
    m = Model("vr_zone10_spel_duimkoekje", 16, 16, 34)
    m.doos("root", (-3, 0, -3), (6, 1.5, 6), (200, 140, 74))
    m.doos("root", (-1.5, 1.3, -1.8), (3, 0.4, 3.6), (130, 86, 44))
    return m


def m_pers():
    m = Model("vr_zone10_spel_pers", 32, 32, 35)
    m.doos("root", (-3, 0, -6.5), (6, 22, 2), IJZER)
    m.doos("root", (-3, 0, 4.5), (6, 22, 2), IJZER)
    m.doos("root", (-3.5, 22, -6.5), (7, 3, 13), (96, 98, 110))
    m.bone("plaat", "root", (0, 14, 0))
    m.doos("plaat", (-4, 12, -4), (8, 2, 8), (130, 132, 142))
    m.doos("plaat", (-1, 14, -1), (2, 8, 2), IJZER)
    m.doos("plaat", (-2.5, 11.6, -2.5), (5, 0.4, 5), (255, 160, 200))   # (a heart-pink stamp)
    return m


def m_band():
    m = Model("vr_zone10_spel_band", 32, 32, 36)
    m.doos("root", (-136, 0, -5), (208, 1.6, 10), (52, 52, 58))
    m.doos("root", (-136, 0, -6), (208, 2.4, 1), (110, 112, 122))
    m.doos("root", (-136, 0, 5), (208, 2.4, 1), (110, 112, 122))
    for x in range(-132, 72, 16):
        m.doos("root", (x, 1.6, -5), (1, 0.2, 10), (80, 80, 88))
    return m


MODELLEN = {"lorrie": m_lorrie, "kristalgloed": m_kristalgloed, "deeg": m_deeg, "koekje": m_koekje, "pannenkoek": m_pannenkoek, "duimkoekje": m_duimkoekje,
            "pers": m_pers, "band": m_band, **{f"bel_{i + 1}": (lambda i=i: m_bel(i)) for i in range(5)}}


def _anim(naam):
    stil = {"idle": {"loop": True, "animation_length": 1.0, "bones": {"root": {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 0, 0]}}}}}
    if naam != "pers":
        return stil
    druk = {"loop": "hold_on_last_frame", "animation_length": 0.4,
            "bones": {"plaat": {"position": {"0.0": [0, 0, 0], "0.1": [0, -9.5, 0], "0.18": [0, -9.5, 0], "0.4": [0, 0, 0]}}}}
    return dict(stil, druk=druk, druk2=druk)


# ---- blocks and the tray ------------------------------------------------------------------------------------------------------------

def _el(v, t, tex):
    return {"from": v, "to": t, "faces": {z: {"texture": "#" + tex} for z in ("north", "south", "east", "west", "up", "down")}}


BLOKKEN = {
    "vr_zone10_spel_echobel": ({"voet": "minecraft:block/dark_oak_planks", "bel": "minecraft:block/amethyst_block", "paal": "minecraft:block/stripped_dark_oak_log"}, [
        _el([4, 0, 4], [12, 2, 12], "voet"), _el([7.5, 2, 7.5], [8.5, 4, 8.5], "paal"), _el([4.5, 4, 4.5], [11.5, 5, 11.5], "bel"),
        _el([5, 5, 5], [11, 10, 11], "bel"), _el([6.5, 10, 6.5], [9.5, 12, 9.5], "bel"), _el([7.5, 12, 7.5], [8.5, 13, 8.5], "paal")]),
    "vr_zone10_spel_koekjesschaal": ({"bord": "minecraft:block/white_concrete", "koek": "minecraft:block/terracotta", "roze": "minecraft:block/pink_concrete"}, [
        _el([2, 0, 2], [14, 1, 14], "bord"), _el([4, 1, 4], [8, 2.5, 8], "koek"), _el([8.5, 1, 5], [12.5, 2.5, 9], "koek"), _el([5.5, 1, 9], [9.5, 2.5, 13], "koek"),
        _el([5.5, 2.5, 5.5], [6.5, 2.8, 6.5], "roze"), _el([10, 2.5, 6.5], [11, 2.8, 7.5], "roze"), _el([7, 2.5, 10.5], [8, 2.8, 11.5], "roze")]),
    "vr_zone10_spel_duimkoekje": ({"bord": "minecraft:block/white_concrete", "koek": "minecraft:block/terracotta", "duim": "minecraft:block/brown_terracotta"}, [
        _el([4, 0, 4], [12, 1, 12], "bord"), _el([5, 1, 5], [11, 2.5, 11], "koek"), _el([7, 2.5, 6.5], [9, 2.8, 9.5], "duim")]),
}


def icoon_bak():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.rectangle((1, 9, 14, 13), fill=(120, 122, 134, 255), outline=(70, 72, 82, 255))
    for x, y in ((3, 6), (7, 5), (11, 6)):
        d.ellipse((x - 2, y, x + 2, y + 4), fill=(210, 150, 80, 255), outline=(150, 100, 50, 255))
        d.point((x, y + 2), fill=(255, 150, 200, 255))
    return im


def assets(a, w=_schrijf_json):
    """a = assets/guhs."""
    for naam, maak in MODELLEN.items():
        m = maak()
        w(os.path.join(a, "geckolib", "models", "entity", m.naam + ".geo.json"), m.geo())
        w(os.path.join(a, "geckolib", "animations", "entity", m.naam + ".animation.json"), {"format_version": "1.8.0", "animations": _anim(naam)})
        _png(os.path.join(a, "textures", SUB, naam + ".png"), m.im)
        if naam == "lorrie":
            _png(os.path.join(a, "textures", SUB, "lorrie_geest.png"), _verander(m.im, lambda r, g, b: (150 + (r + g + b) / 6, 190 + (r + g + b) / 8, 235)))
        if naam.startswith("bel_"):
            _png(os.path.join(a, "textures", SUB, naam + "_aan.png"), _verander(m.im, lambda r, g, b: (r + (255 - r) * 0.6, g + (255 - g) * 0.6, b + (255 - b) * 0.6)))
        if naam == "deeg":
            _png(os.path.join(a, "textures", SUB, "deeg_grauw.png"), _verander(m.im, lambda r, g, b: ((r + g + b) / 3 * 0.7,) * 3))
    data = os.path.join(os.path.dirname(os.path.dirname(a)), "data", "guhs")
    for b, (tex, el) in BLOKKEN.items():
        w(os.path.join(a, "models", "block", b + ".json"), {"parent": "minecraft:block/block", "textures": dict(tex, particle=list(tex.values())[0]), "elements": el})
        w(os.path.join(a, "items", b + ".json"), {"model": {"type": "minecraft:model", "model": "guhs:block/" + b}})
        w(os.path.join(a, "blockstates", b + ".json"), {"variants": {"facing=" + f: dict({"model": "guhs:block/" + b}, **({"y": y} if y else {})) for f, y in
                                                                     (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
        w(os.path.join(data, "loot_table", "blocks", b + ".json"), {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "guhs:" + b}],
                                                                                                          "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    item = "vr_zone10_spel_koekjesbak"
    _png(os.path.join(a, "textures", "item", "vadsrijk", "zone10spelen", item + ".png"), icoon_bak())
    w(os.path.join(a, "items", item + ".json"), {"model": {"type": "minecraft:model", "model": "guhs:item/" + item}})
    w(os.path.join(a, "models", "item", item + ".json"), {"parent": "minecraft:item/generated", "textures": {"layer0": "guhs:item/vadsrijk/zone10spelen/" + item}})
    return len(MODELLEN)


def build(h):
    assets(h.A, h.w)
    for k, v in TEKSTEN.items():
        h.lang(k, v, v)   # (make_v2.lang(key, en, nl): en_us gets the same Dutch)


def _direct():
    a = os.path.join("src", "main", "resources", "assets", "guhs")
    n = assets(a)
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(a, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            data = json.load(f)
        data.update(TEKSTEN)
        _schrijf_json(p, data)
    print(f"vadsrijk_zone10_spelen: {n} models, {len(BLOKKEN)} blocks, {len(TEKSTEN)} texts")


if __name__ == "__main__":
    _direct()
