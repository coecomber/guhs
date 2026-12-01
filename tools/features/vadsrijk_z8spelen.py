"""
Zone 8 Het Ridderrijk, slice spelen (Java: feature/vadsrijk/zone8/spelen): game core, cake fight, bow, falcons, pension, cup.
Models (GeckoLib, boxes with a little palette texture), item icons, blocks, loot tables and texts. Texts: Dutch, en_us the same Dutch.
The dragon guests are the field boss's model (renders-ridders, "Draak met heimwee" A, without sheep and suitcase) in eight colours with one
accessory each: tools/vadsrijk/z8spelen_bron/draak.{geo.json,png}.

Standalone (from the project root): python tools/features/vadsrijk_z8spelen.py
"""
import colorsys
import json
import os
import random

from PIL import Image, ImageDraw

try:
    from features.vadsrijk_z8spelen_tekst import TEKSTEN
except ImportError:
    from vadsrijk_z8spelen_tekst import TEKSTEN

SUB = os.path.join("vadsrijk", "z8spelen")
BRON = os.path.join("tools", "vadsrijk", "z8spelen_bron")


def _schrijf_json(p, data):
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write("\n")


def _png(p, im):
    os.makedirs(os.path.dirname(p), exist_ok=True)
    im.save(p)


def _meng(a, b, f):
    return tuple(int(round(x + (y - x) * f)) for x, y in zip(a, b))


class Model:
    """Boxes on bones, every colour an 8 x 8 swatch, plus whole pictures for single faces."""

    def __init__(self, naam, breed=64, hoog=64, seed=1):
        self.naam, self.b, self.h = naam, breed, hoog
        self.bones, self.kleur, self.r = {}, {}, random.Random(seed)
        self.im = Image.new("RGBA", (breed, hoog), (0, 0, 0, 0))
        self.volgende = 0
        self.bone("root", None, (0, 0, 0))

    def bone(self, naam, ouder, piv):
        self.bones[naam] = {"name": naam, "pivot": list(piv), "cubes": []}
        if ouder:
            self.bones[naam]["parent"] = ouder

    def staal(self, k):
        if k not in self.kleur:
            i = self.volgende
            self.volgende += 1
            x, y = i % (self.b // 8) * 8, i // (self.b // 8) * 8
            assert y + 8 <= self.h, self.naam
            for a in range(8):
                for c in range(8):
                    f = self.r.uniform(-.07, .07) - (.06 if c == 7 else 0)
                    self.im.putpixel((x + a, y + c), tuple(max(0, min(255, int(v * (1 + f)))) for v in k) + (255,))
            self.kleur[k] = (x, y)
        return self.kleur[k]

    def beeld(self, im, x, y):
        self.im.paste(im, (x, y))
        return (x, y, im.width, im.height)

    def doos(self, bone, o, s, k, rot=None, piv=None, vlak=None, infl=0):
        uv = {}
        x, y = self.staal(k)
        for z in ("north", "south", "east", "west", "up", "down"):
            if vlak and z in vlak:
                a, b, c, d = vlak[z]
                uv[z] = {"uv": [a, b], "uv_size": [c, d]}
            else:
                uv[z] = {"uv": [x, y], "uv_size": [8, 8]}
        c = {"origin": list(o), "size": list(s), "uv": uv}
        if infl:
            c["inflate"] = infl
        if rot:
            c["rotation"], c["pivot"] = list(rot), list(piv or [o[i] + s[i] / 2 for i in range(3)])
        self.bones[bone]["cubes"].append(c)

    def geo(self):
        return {"format_version": "1.12.0", "minecraft:geometry": [{"description": {
            "identifier": "geometry." + self.naam, "texture_width": self.b, "texture_height": self.h, "visible_bounds_width": 4,
            "visible_bounds_height": 4, "visible_bounds_offset": [0, 1, 0]}, "bones": list(self.bones.values())}]}


def ringen(n, kleuren):
    im = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    for i, k in enumerate(kleuren):
        m = i * n / 2 / len(kleuren)
        d.ellipse((m, m, n - 1 - m, n - 1 - m), fill=k + (255,))
    return im


def m_schijf():
    m = Model("vr_z8_spel_schijf", 64, 64, 2)
    v = m.beeld(ringen(38, [(240, 240, 232), (60, 60, 66), (70, 130, 220), (220, 60, 60), (255, 212, 74)]), 0, 24)
    hout = (150, 108, 66)
    m.doos("root", (-19, -19, -1), (38, 38, .5), hout, vlak={"north": v, "south": v, "east": (60, 60, 1, 1), "west": (60, 60, 1, 1), "up": (60, 60, 1, 1), "down": (60, 60, 1, 1)})
    for a in (0, 45):
        m.doos("root", (-15, -15, -.4), (30, 30, 1.4), (214, 184, 112), rot=(0, 0, a), piv=(0, 0, 0))
    return m


def m_ballon():
    m = Model("vr_z8_spel_ballon", 32, 32, 3)
    r, l = (255, 160, 208), (255, 206, 230)
    m.bone("bol", "root", (0, 0, 0))
    m.doos("bol", (-5, 2, -5), (10, 10, 10), r)
    m.doos("bol", (-6, 4, -4), (12, 6, 8), r)
    m.doos("bol", (-4, 4, -6), (8, 6, 12), r)
    m.doos("bol", (-4, 1, -4), (8, 12, 8), r)
    for x, y, z in ((-6, 9, -3), (4, 5, -6), (-3, 12, 1), (5, 8, 3), (-5, 4, 5), (2, 3, 5)):
        m.doos("bol", (x, y, z), (2, 2, 2), l)
    m.doos("bol", (-1, -1, -1), (2, 2, 2), (230, 120, 170))
    m.doos("bol", (-.25, -8, -.25), (.5, 7, .5), (250, 250, 250))
    return m


def m_valk():
    """Duikje: round, short wings, a hood that is too big."""
    m = Model("vr_z8_spel_valk", 64, 32, 4)
    bruin, buik, leer, geel, zw, w = (142, 100, 66), (240, 222, 190), (160, 60, 50), (250, 196, 60), (30, 26, 30), (255, 255, 255)
    m.bone("body", "root", (0, 5, 0))
    m.doos("body", (-5, 0, -4), (10, 9, 11), bruin)
    m.doos("body", (-4.2, .4, -4.6), (8.4, 7.6, 2), buik)
    m.doos("body", (-3, -1, -3), (6, 1.4, 8), buik)
    for k in range(3):
        m.doos("body", (-2.6 + k * 1.8, 1.4 + k % 2, -4.9), (1, .8, .4), bruin)
    m.bone("head", "body", (0, 8, -3))
    m.doos("head", (-3.6, 7, -6), (7.2, 6, 6.4), bruin)
    m.doos("head", (-3.9, 10.4, -6.3), (7.8, 3.2, 7), leer)
    m.doos("head", (-.8, 13.4, -3), (1.6, 2.2, 1.6), geel)
    m.doos("head", (-1.2, 8, -8), (2.4, 2, 2.4), geel)
    m.doos("head", (-.6, 7.3, -8.2), (1.2, 1.2, 1), (210, 150, 40))
    for q in (-1, 1):
        m.doos("head", (q * 2.2 - 1, 8.8, -6.5), (2, 2, .6), w)
        m.doos("head", (q * 2 - .5, 9, -6.8), (1, 1.4, .5), zw)
    for q, n in ((1, "wing_l"), (-1, "wing_r")):
        m.bone(n, "body", (q * 5, 7, 0))
        m.doos(n, (5 if q > 0 else -13, 6, -3), (8, 1.4, 7), bruin)
        m.doos(n, (12 if q > 0 else -17, 6.1, -1), (5, 1, 5), (110, 76, 50))
    m.bone("tail", "body", (0, 3, 7))
    m.doos("tail", (-3, 2.4, 6.5), (6, 1.4, 5), (110, 76, 50))
    for q in (-1, 1):
        m.doos("body", (q * 2 - .8, -2, -1), (1.6, 2, 1.8), geel)
    return m


def a_valk():
    def slag(v, hoek, l):
        return {"loop": True, "animation_length": l, "bones": {
            "wing_l": {"rotation": {"0.0": [0, 0, hoek], f"{l / 2}": [0, 0, -hoek * .7], f"{l}": [0, 0, hoek]}},
            "wing_r": {"rotation": {"0.0": [0, 0, -hoek], f"{l / 2}": [0, 0, hoek * .7], f"{l}": [0, 0, -hoek]}},
            "body": {"position": {"0.0": [0, 0, 0], f"{l / 2}": [0, v, 0], f"{l}": [0, 0, 0]}}}}
    return {"vlieg": slag(.8, 38, .5), "duik": slag(.2, 6, .4), "eet": {"loop": True, "animation_length": .8, "bones": {
        "head": {"rotation": {"0.0": [0, 0, 0], "0.4": [38, 0, 0], "0.8": [0, 0, 0]}},
        "wing_l": {"rotation": {"0.0": [0, 0, 60], "0.8": [0, 0, 60]}}, "wing_r": {"rotation": {"0.0": [0, 0, -60], "0.8": [0, 0, -60]}}}}}


def _guhgezicht(m, bone, z, y, b, streng=False):
    zw, w = (34, 26, 30), (255, 255, 255)
    for q in (-1, 1):
        m.doos(bone, (q * b - 1.2, y, z - .4), (2.4, 2.6, .5), zw)
        m.doos(bone, (q * b - .2, y + 1.3, z - .6), (.9, .9, .4), w)
    m.doos(bone, (-1, y - 1.6, z - .5), (2, 1, .5), (90, 56, 60))


def m_houtguh():
    """A wooden guh with a kaasknabbel on its head, looking very trusting."""
    m = Model("vr_z8_spel_houtguh", 64, 32, 5)
    h, d, p = (196, 150, 96), (160, 116, 70), (224, 184, 130)
    m.doos("root", (-9, 0, -5), (18, 13, 10), h)
    m.doos("root", (-10.5, 1, -4), (21, 9, 8), h)
    m.doos("root", (-7, 11, -6), (14, 10, 11), h)
    m.doos("root", (-4, 11.5, -7), (8, 4, 2), p)
    for q in (-1, 1):
        m.doos("root", (q * 6 - 2, 19, -3), (4, 3, 3), d)
        m.doos("root", (q * 6 - 2, -.2, -6.4), (4, 3, 3), d)
    for y in (3, 7):
        m.doos("root", (-9.2, y, -5.2), (18.4, .4, 10.4), d)
    _guhgezicht(m, "root", -6, 16, 3.6)
    k = (255, 190, 60)
    m.doos("root", (-4.6, 21.8, -4), (9.2, 4, 7), k)
    m.doos("root", (-3, 25.6, -3), (6, 1.6, 5), (255, 214, 110))
    m.doos("root", (-10, -1, 2), (2, 24, 2), (110, 80, 52))
    return m


def m_appel():
    m = Model("vr_z8_spel_appel", 32, 32, 6)
    r = (222, 62, 62)
    m.doos("root", (-10, -9, -8), (20, 18, 16), r)
    m.doos("root", (-8, -10.5, -9.5), (16, 20, 19), r)
    m.doos("root", (-1, 9, -1), (2, 5, 2), (110, 76, 50))
    m.doos("root", (1, 11, -2), (6, 1.4, 4), (90, 170, 80), rot=(0, 0, -18))
    for q in (-1, 1):
        m.doos("root", (q * 8 - 2.4, 8, -3), (4.8, 4, 4), (200, 48, 50))
    _guhgezicht(m, "root", -9.6, -1, 4)
    return m


def m_bruidstaart():
    m = Model("vr_z8_spel_bruidstaart", 32, 32, 7)
    w, r, g = (255, 250, 242), (255, 170, 200), (250, 206, 90)
    m.doos("root", (-9, 0, -9), (18, 6, 18), w)
    m.doos("root", (-9.4, 4.6, -9.4), (18.8, 1.8, 18.8), r)
    m.doos("root", (-6.4, 6, -6.4), (12.8, 5, 12.8), w)
    m.doos("root", (-6.8, 9.8, -6.8), (13.6, 1.5, 13.6), r)
    m.doos("root", (-3.8, 11, -3.8), (7.6, 4, 7.6), w)
    m.doos("root", (-4.1, 14.2, -4.1), (8.2, 1.2, 8.2), r)
    m.doos("root", (-1.6, 15.4, -1.6), (3.2, 3.2, 3.2), (220, 50, 60))
    for a in range(4):
        x, z = ((-8, -8), (6, -8), (-8, 6), (6, 6))[a]
        m.doos("root", (x, 6, z), (2, 2, 2), g)
    return m


def m_snackkraam():
    m = Model("vr_z8_spel_snackkraam", 64, 32, 8)
    h, d, r, w = (170, 124, 78), (120, 84, 52), (214, 70, 60), (250, 244, 232)
    m.doos("root", (-12, 0, -8), (24, 12, 16), h)
    m.doos("root", (-13, 12, -9), (26, 2, 18), d)
    for x in (-12, 10):
        for z in (-8, 6):
            m.doos("root", (x, 14, z), (2, 14, 2), d)
    for k in range(6):
        m.doos("root", (-14 + k * 14 / 3, 28, -10), (14 / 3, 2, 20), r if k % 2 else w)
        m.doos("root", (-14 + k * 14 / 3, 25.4, -10.4), (14 / 3, 3, 1), r if k % 2 else w)
    for x, z in ((-8, -4), (-2, 0), (4, -3), (0, -5)):
        m.doos("root", (x, 14, z), (3, 2.4, 3), (255, 190, 60))
    m.doos("root", (-6, 14, 3), (12, 4, 2), (240, 214, 160))
    return m


def m_vlek():
    m = Model("vr_z8_spel_vlek", 32, 32, 9)
    m.doos("root", (-3, 1, -3), (6, 6, 6), (150, 150, 130))
    m.doos("root", (-2, 2, -4), (4, 4, 8), (176, 176, 150))
    m.doos("root", (-4, 2, -2), (8, 4, 4), (176, 176, 150))
    return m


LOS = {"schijf": m_schijf, "ballon": m_ballon, "valk": m_valk, "houtguh": m_houtguh, "appel": m_appel, "bruidstaart": m_bruidstaart,
       "snackkraam": m_snackkraam, "vlek": m_vlek}
# dragon guest: hue shift (degrees), saturation and value factor, accessory
GASTEN = {"kooltje": (150, .35, .5, "lamp"), "oma_rook": (200, .25, 1.15, "bril"), "knoflook": (330, .5, 1.2, "knoflook"), "grote_kees": (260, 1.0, 1.0, "hoed"),
          "steentje": (290, .3, .85, "steen"), "graaf_geeuw": (170, .9, .75, "muts"), "zwaanvink": (80, .2, 1.45, "veer"), "blaasbalg": (255, 1.2, 1.05, "sjaal")}


def draak_idle():
    return {"idle": {"loop": True, "animation_length": 3.0, "bones": {
        "body": {"scale": {"0.0": [1, 1, 1], "1.5": [1.03, .975, 1.03], "3.0": [1, 1, 1]}},
        "hoofd": {"rotation": {"0.0": [0, 0, 0], "0.8": [2, 0, 4], "2.2": [-2, 0, -4], "3.0": [0, 0, 0]}},
        "tail": {"rotation": {"0.0": [0, 0, 0], "1.5": [0, 8, 0], "3.0": [0, 0, 0]}},
        "vleugel_l": {"rotation": {"0.0": [0, 0, 0], "1.5": [0, 0, -6], "3.0": [0, 0, 0]}},
        "vleugel_r": {"rotation": {"0.0": [0, 0, 0], "1.5": [0, 0, 6], "3.0": [0, 0, 0]}}}},
        "loop": {"loop": True, "animation_length": .8, "bones": {
            "root": {"rotation": {"0.0": [0, 0, 5], "0.4": [0, 0, -5], "0.8": [0, 0, 5]}, "position": {"0.0": [0, 0, 0], "0.2": [0, 2, 0], "0.4": [0, 0, 0], "0.6": [0, 2, 0], "0.8": [0, 0, 0]}},
            "leg_l": {"rotation": {"0.0": [24, 0, 0], "0.4": [-24, 0, 0], "0.8": [24, 0, 0]}},
            "leg_r": {"rotation": {"0.0": [-24, 0, 0], "0.4": [24, 0, 0], "0.8": [-24, 0, 0]}},
            "tail": {"rotation": {"0.0": [0, 14, 0], "0.4": [0, -14, 0], "0.8": [0, 14, 0]}}}}}


ACC = {  # (bone, origin, size, colour)
    "lamp": [("hoofd", (-2, 44, -4), (4, 1, 4), (80, 66, 60)), ("hoofd", (-1.5, 45, -3.5), (3, 4, 3), (255, 220, 110)), ("hoofd", (-2, 49, -4), (4, 1, 4), (80, 66, 60))],
    "bril": [("hoofd", (-9, 35, -9.4), (7, 6, 1), (60, 60, 70)), ("hoofd", (2, 35, -9.4), (7, 6, 1), (60, 60, 70)), ("hoofd", (-8, 36, -9.7), (5, 4, 1), (200, 226, 240)),
             ("hoofd", (3, 36, -9.7), (5, 4, 1), (200, 226, 240)), ("hoofd", (-2, 37, -9.3), (4, 1, .8), (60, 60, 70))],
    "knoflook": [("body", (-8 + k * 4, 23 - abs(k - 2), -6), (3, 4, 3), (250, 246, 236)) for k in range(5)],
    "hoed": [("hoofd", (-9, 43, -8), (18, 2, 14), (60, 44, 80)), ("hoofd", (-6, 45, -6), (12, 12, 10), (60, 44, 80)), ("hoofd", (-6.2, 46, -6.2), (12.4, 2, 10.4), (230, 190, 70))],
    "steen": [("hoofd", (-7, 43.5, -5), (6, 4, 5), (140, 140, 146)), ("hoofd", (0, 43.5, -6), (5, 3, 5), (120, 120, 128)), ("hoofd", (-3, 47, -4), (4, 3, 4), (164, 164, 170))],
    "muts": [("hoofd", (-9, 43, -7), (18, 4, 12), (244, 244, 250)), ("hoofd", (-7, 46, -5), (14, 5, 9), (90, 110, 200)), ("hoofd", (4, 50, -2), (8, 4, 5), (90, 110, 200)),
             ("hoofd", (11, 47, -2), (4, 4, 4), (244, 244, 250))],
    "veer": [("hoofd", (-4, 43, -3), (2, 9, 4), (255, 255, 255)), ("hoofd", (-1, 43, -3), (2, 11, 4), (255, 255, 255)), ("hoofd", (2, 43, -3), (2, 9, 4), (255, 255, 255)),
             ("hoofd", (-4, 30.5, -13), (8, 3, 5), (250, 150, 50))],
    "sjaal": [("body", (-13, 25, -5), (26, 4, 16), (214, 50, 50)), ("body", (6, 15, -8), (5, 11, 2), (214, 50, 50)), ("body", (6, 13, -8), (5, 2, 2), (250, 220, 220))],
}


def draken(a, w):
    with open(os.path.join(BRON, "draak.geo.json"), encoding="utf-8") as f:
        bron = json.load(f)
    basis = Image.open(os.path.join(BRON, "draak.png")).convert("RGBA")
    bw, bh = basis.size
    for naam, (hue, sat, val, acc) in GASTEN.items():
        geo = json.loads(json.dumps(bron))
        g = geo["minecraft:geometry"][0]
        g["description"]["identifier"] = "geometry.vr_z8_spel_draak_" + naam
        g["description"]["texture_height"] = bh + 16
        im = Image.new("RGBA", (bw, bh + 16), (0, 0, 0, 0))
        px, q = basis.load(), im.load()
        for x in range(bw):
            for y in range(bh):
                r, gg, b, al = px[x, y]
                if not al:
                    continue
                h, s, v = colorsys.rgb_to_hsv(r / 255, gg / 255, b / 255)
                if s > .18 and .16 < h < .5:      # only the green hide; eyes, claws, belly and wings' lining keep their colour
                    h, s, v = (h + hue / 360) % 1, min(1, s * sat), min(1, v * val)
                r, gg, b = colorsys.hsv_to_rgb(h, s, v)
                q[x, y] = (int(r * 255), int(gg * 255), int(b * 255), al)
        bones = {b["name"]: b for b in g["bones"]}
        stalen = {}
        for bone, o, s, k in ACC[acc]:
            if k not in stalen:
                i = len(stalen)
                stalen[k] = (i * 10, bh + 2)
                ImageDraw.Draw(im).rectangle((i * 10, bh + 2, i * 10 + 9, bh + 11), fill=k + (255,))
                ImageDraw.Draw(im).rectangle((i * 10, bh + 10, i * 10 + 9, bh + 11), fill=_meng(k, (0, 0, 0), .15) + (255,))
            x, y = stalen[k]
            bones[bone]["cubes"].append({"origin": list(o), "size": list(s), "uv": {z: {"uv": [x + 1, y + 1], "uv_size": [8, 8]} for z in
                                                                                    ("north", "south", "east", "west", "up", "down")}})
        w(os.path.join(a, "geckolib", "models", "entity", f"vr_z8_spel_draak_{naam}.geo.json"), geo)
        w(os.path.join(a, "geckolib", "animations", "entity", f"vr_z8_spel_draak_{naam}.animation.json"), {"format_version": "1.8.0", "animations": draak_idle()})
        _png(os.path.join(a, "textures", SUB, f"draak_{naam}.png"), im)


def mika(a, w):
    """The knights without a helmet: the mod's own mika model and texture under a name of our own, with a waddle."""
    with open(os.path.join(a, "geckolib", "models", "entity", "mika.geo.json"), encoding="utf-8") as f:
        geo = json.load(f)
    geo["minecraft:geometry"][0]["description"]["identifier"] = "geometry.vr_z8_spel_mika"
    w(os.path.join(a, "geckolib", "models", "entity", "vr_z8_spel_mika.geo.json"), geo)
    w(os.path.join(a, "geckolib", "animations", "entity", "vr_z8_spel_mika.animation.json"), {"format_version": "1.8.0", "animations": {"idle": {
        "loop": True, "animation_length": .6, "bones": {
            "root": {"rotation": {"0.0": [0, 0, 3], "0.3": [0, 0, -3], "0.6": [0, 0, 3]}},
            "tail": {"rotation": {"0.0": [0, 14, 0], "0.3": [0, -14, 0], "0.6": [0, 14, 0]}},
            "leg_front_left": {"rotation": {"0.0": [20, 0, 0], "0.3": [-20, 0, 0], "0.6": [20, 0, 0]}},
            "leg_front_right": {"rotation": {"0.0": [-20, 0, 0], "0.3": [20, 0, 0], "0.6": [-20, 0, 0]}}}}}})
    _png(os.path.join(a, "textures", SUB, "mika.png"), Image.open(os.path.join(a, "textures", "entity", "mika.png")).convert("RGBA"))


# ---- item icons ------------------------------------------------------------------------------------------------------------------

def _icoon(teken):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    teken(ImageDraw.Draw(im))
    return im


def i_boog(d):
    d.arc((1, 1, 18, 18), 130, 320, fill=(120, 80, 46, 255), width=2)
    d.line((3, 13, 13, 3), fill=(236, 236, 230, 255))
    d.rectangle((3, 4, 5, 6), fill=(220, 60, 70, 255))


def i_taart(d):
    d.ellipse((1, 5, 14, 14), fill=(206, 150, 92, 255), outline=(140, 92, 54, 255))
    d.ellipse((3, 4, 12, 11), fill=(255, 246, 236, 255))
    d.ellipse((4, 3, 11, 8), fill=(255, 255, 250, 255))
    d.ellipse((6, 1, 9, 4), fill=(214, 40, 50, 255))
    for x in (2, 6, 10, 13):
        d.point((x, 12), fill=(140, 92, 54, 255))


def i_bruid(d):
    for y0, x0, k in ((10, 1, (255, 250, 242)), (6, 3, (255, 250, 242)), (3, 5, (255, 250, 242))):
        d.rectangle((x0, y0, 15 - x0, y0 + 4), fill=k + (255,), outline=(226, 200, 190, 255))
        d.line((x0, y0, 15 - x0, y0), fill=(255, 160, 196, 255))
    d.ellipse((6, 0, 9, 3), fill=(214, 40, 50, 255))


def i_handschoen(d):
    d.rectangle((5, 6, 12, 13), fill=(150, 98, 56, 255), outline=(92, 58, 32, 255))
    for x in (5, 7, 9, 11):
        d.line((x, 2, x, 6), fill=(166, 112, 66, 255), width=2)
    d.line((3, 7, 5, 9), fill=(166, 112, 66, 255), width=2)
    d.rectangle((4, 12, 13, 15), fill=(200, 60, 56, 255))


def i_stok(d):
    d.line((2, 14, 11, 5), fill=(130, 90, 54, 255), width=2)
    d.ellipse((8, 1, 14, 7), fill=(255, 246, 240, 255), outline=(236, 190, 140, 255))
    d.point((10, 3), fill=(230, 160, 90, 255))


ITEMS = {"vr_z8_leenboog": (i_boog, True), "vr_z8_taart": (i_taart, False), "vr_z8_bruidstaart": (i_bruid, False), "vr_z8_valkhandschoen": (i_handschoen, False),
         "vr_z8_marshmallowstok": (i_stok, True)}


# ---- blocks ------------------------------------------------------------------------------------------------------------------------

def _el(v, t, tex, **faces):
    f = {z: {"texture": "#" + tex} for z in ("north", "south", "east", "west", "up", "down")}
    for z, n in faces.items():
        f[z] = {"texture": "#" + n}
    return {"from": v, "to": t, "faces": f}


BLOKKEN = {
    "vr_z8_spelbord": ({"hout": "minecraft:block/spruce_planks", "stam": "minecraft:block/stripped_spruce_log", "vlak": "guhs:block/vr_z8_spelbord"}, [
        _el([1, 0, 7], [3, 16, 9], "stam"), _el([13, 0, 7], [15, 16, 9], "stam"), _el([0, 4, 6], [16, 15, 8], "hout", north="vlak"), _el([0, 15, 5], [16, 16, 9], "stam")]),
    "vr_z8_deco_beker": ({"goud": "minecraft:block/gold_block", "voet": "minecraft:block/dark_oak_planks", "knabbel": "minecraft:block/honeycomb_block"}, [
        _el([4, 0, 4], [12, 2, 12], "voet"), _el([6.5, 2, 6.5], [9.5, 4, 9.5], "goud"), _el([5, 4, 5], [11, 9, 11], "goud"), _el([3, 5, 7], [5, 8, 9], "goud"),
        _el([11, 5, 7], [13, 8, 9], "goud"), _el([6, 9, 6], [10, 10, 10], "knabbel")]),
    "vr_z8_deco_schijf": ({"vlak": "minecraft:block/target_top", "zij": "minecraft:block/target_side", "stam": "minecraft:block/stripped_spruce_log"}, [
        _el([7, 0, 8], [9, 14, 10], "stam"), _el([4, 0, 7], [12, 1, 11], "stam"), _el([3, 5, 6], [13, 15, 8], "zij", north="vlak", south="vlak")]),
    "vr_z8_deco_taart": ({"top": "minecraft:block/cake_top", "zij": "minecraft:block/cake_side", "bord": "minecraft:block/smooth_stone", "kers": "minecraft:block/red_concrete"}, [
        _el([3, 0, 3], [13, 1, 13], "bord"), _el([4, 1, 4], [12, 5, 12], "zij", up="top"), _el([5.5, 5, 5.5], [10.5, 8, 10.5], "zij", up="top"),
        _el([7, 8, 7], [9, 10, 9], "kers")]),
    "vr_z8_deco_valk": ({"stam": "minecraft:block/stripped_dark_oak_log", "bruin": "minecraft:block/brown_wool", "buik": "minecraft:block/white_wool",
                         "kap": "minecraft:block/red_wool", "snavel": "minecraft:block/yellow_concrete", "oog": "minecraft:block/black_concrete"}, [
        _el([7, 0, 7], [9, 6, 9], "stam"), _el([4, 6, 7], [12, 7.5, 9], "stam"), _el([5, 0, 5], [11, 1, 11], "stam"), _el([5.5, 7.5, 5.5], [10.5, 12, 11], "bruin", north="buik"),
        _el([6, 12, 5.5], [10, 14.4, 9.5], "bruin"), _el([5.8, 14, 5.3], [10.2, 15.6, 9.7], "kap"), _el([7.4, 12.4, 4.5], [8.6, 13.4, 5.5], "snavel"),
        _el([6.3, 13, 5.3], [7.1, 13.8, 5.5], "oog"), _el([8.9, 13, 5.3], [9.7, 13.8, 5.5], "oog")]),
}


def bordvlak():
    im = Image.new("RGBA", (16, 16), (120, 84, 52, 255))
    d = ImageDraw.Draw(im)
    d.rectangle((1, 1, 14, 12), fill=(236, 220, 180, 255))
    for k, kl in enumerate(((176, 73, 42), (74, 123, 208), (63, 154, 74))):
        d.rectangle((2 + k * 4, 5 - k % 2, 4 + k * 4, 10), fill=kl + (255,))
    d.line((2, 11, 13, 11), fill=(120, 84, 52, 255))
    d.rectangle((5, 2, 10, 2), fill=(120, 84, 52, 255))
    return im


def assets(a, w=_schrijf_json):
    """a = assets/guhs."""
    for naam, maak in LOS.items():
        m = maak()
        w(os.path.join(a, "geckolib", "models", "entity", m.naam + ".geo.json"), m.geo())
        w(os.path.join(a, "geckolib", "animations", "entity", m.naam + ".animation.json"), {"format_version": "1.8.0", "animations": a_valk() if naam == "valk" else {
            "idle": {"loop": True, "animation_length": 1.0, "bones": {"root": {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 0, 0]}}}}}})
        _png(os.path.join(a, "textures", SUB, naam + ".png"), m.im)
        if naam == "ballon":
            goud = m.im.copy()
            p = goud.load()
            for x in range(goud.width):
                for y in range(goud.height):
                    r, g, b, al = p[x, y]
                    if al and r > b + 20 or al and g < 200:
                        v = (r + g + b) / 3 / 255
                        p[x, y] = (255, int(150 + 80 * v), int(40 + 60 * v), al)
            _png(os.path.join(a, "textures", SUB, "ballon_goud.png"), goud)
    draken(a, w)
    mika(a, w)
    for item, (teken, hand) in ITEMS.items():
        _png(os.path.join(a, "textures", "item", "vadsrijk", "z8spelen", item + ".png"), _icoon(teken))
        w(os.path.join(a, "items", item + ".json"), {"model": {"type": "minecraft:model", "model": "guhs:item/" + item}})
        w(os.path.join(a, "models", "item", item + ".json"), {"parent": "minecraft:item/handheld" if hand else "minecraft:item/generated",
                                                              "textures": {"layer0": "guhs:item/vadsrijk/z8spelen/" + item}})
    _png(os.path.join(a, "textures", "block", "vr_z8_spelbord.png"), bordvlak())
    data = os.path.join(os.path.dirname(os.path.dirname(a)), "data", "guhs")
    for b, (tex, el) in BLOKKEN.items():
        w(os.path.join(a, "models", "block", b + ".json"), {"parent": "minecraft:block/block", "textures": dict(tex, particle=list(tex.values())[0]), "elements": el})
        w(os.path.join(a, "items", b + ".json"), {"model": {"type": "minecraft:model", "model": "guhs:block/" + b}})
        w(os.path.join(a, "blockstates", b + ".json"), {"variants": {"facing=" + f: dict({"model": "guhs:block/" + b}, **({"y": y} if y else {})) for f, y in
                                                                     (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
        w(os.path.join(data, "loot_table", "blocks", b + ".json"), {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "guhs:" + b}],
                                                                                                          "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    return len(LOS) + len(GASTEN) + 1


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
    print(f"vadsrijk_z8spelen: {n} models, {len(TEKSTEN)} texts")


if __name__ == "__main__":
    _direct()
