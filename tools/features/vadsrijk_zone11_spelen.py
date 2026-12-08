"""
Zone 11 Het Keizerrijk, slice spelen (Java: feature/vadsrijk/zone11/spelen: De Geefronde, De Leidingpuzzel, Het Stempelspel, Posterplakken).
The game props (GeckoLib box models with a little palette texture, drawn by zone 8's SpelProp renderer): the long table, the wish cloud and
its pictures, the four stalls, a floating gift; five pipe pieces (each its own colour AND shape, dry and wet, a plate tint per player);
the form, the four stamps, the reglement board; the poster board (MAGER IS MOOI and ten children's drawings), the hooter pole, het Oogje
and its light on the ground. Block models for the four start blocks and the Stempelrekje; item icons for the gifts and the whistle.
Texts: vadsrijk_zone11_spelen_tekst.py (Dutch, en_us the same Dutch, never a long dash). Model class from vadsrijk_z8spelen (read only).

Front of a model = -Z (it faces the prop's yaw); seen from the front, +X is on the viewer's right (GeckoLib flips Bedrock's X).
Standalone (from the project root): python tools/features/vadsrijk_zone11_spelen.py
"""
import json
import math
import os

from PIL import Image, ImageDraw, ImageFont

try:
    from features.vadsrijk_z8spelen import Model
    from features.vadsrijk_zone11_spelen_tekst import TEKSTEN
except ImportError:
    from vadsrijk_z8spelen import Model
    from vadsrijk_zone11_spelen_tekst import TEKSTEN

SUB = os.path.join("vadsrijk", "zone11spelen")
HOUT, DONKER, IJZER, WIT, ZWART, GRIJS = (150, 104, 62), (96, 66, 40), (92, 94, 104), (246, 244, 236), (28, 26, 30), (150, 150, 156)
ROZE, GEEL, BLAUW, GROEN, ROOD = (255, 150, 200), (250, 214, 90), (90, 150, 235), (110, 200, 120), (225, 80, 70)
WATER = (70, 175, 245)
SOORTEN = ["soep", "sok", "lampje", "koekje"]
KRAAMKLEUR = {"soep": (230, 120, 60), "sok": (120, 170, 240), "lampje": (250, 210, 80), "koekje": (190, 130, 80)}
STUKKEN = {"recht": (0b0101, (110, 140, 220)), "bocht": (0b0011, (240, 196, 60)), "t": (0b1110, (100, 200, 110)), "kruis": (0b1111, (180, 120, 230)),
           "eind": (0b0001, (240, 140, 60))}
EIGENAAR = [(58, 62, 74), (120, 64, 70), (60, 96, 130), (70, 110, 70), (120, 100, 50)]
STEMPELS = {"goedgekeurd": GROEN, "afgewezen": ROOD, "in_behandeling": GEEL, "niet_relevant": BLAUW}


def _schrijf_json(p, data):
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write("\n")


def _png(p, im):
    os.makedirs(os.path.dirname(p), exist_ok=True)
    im.save(p)


# ---- pictures (front faces) ------------------------------------------------------------------------------------------------------------

def icoon(soort, n=16):
    """A wish / gift picture: soup, socks, a lamp, a cookie, empty dots, a grey cross, a heart."""
    im = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    s = n / 16
    if soort == "soep":
        d.ellipse((2 * s, 7 * s, 14 * s, 14 * s), fill=(200, 110, 60, 255), outline=(120, 60, 30, 255))
        d.rectangle((2 * s, 7 * s, 14 * s, 9 * s), fill=(250, 200, 90, 255))
        for x in (5, 8, 11):
            d.line((x * s, 2 * s, x * s + s, 5 * s), fill=(235, 235, 240, 255), width=max(1, int(s)))
    elif soort == "sok":
        d.rectangle((5 * s, 1 * s, 10 * s, 10 * s), fill=(120, 170, 240, 255))
        d.rectangle((5 * s, 10 * s, 14 * s, 14 * s), fill=(120, 170, 240, 255))
        d.rectangle((5 * s, 1 * s, 10 * s, 3 * s), fill=(250, 250, 250, 255))
        d.rectangle((12 * s, 10 * s, 14 * s, 14 * s), fill=(255, 150, 200, 255))
    elif soort == "lampje":
        d.rectangle((6 * s, 1 * s, 10 * s, 3 * s), fill=(80, 80, 90, 255))
        d.ellipse((3 * s, 3 * s, 13 * s, 13 * s), fill=(255, 225, 110, 255), outline=(200, 150, 40, 255))
        d.rectangle((6 * s, 13 * s, 10 * s, 15 * s), fill=(80, 80, 90, 255))
    elif soort == "koekje":
        d.ellipse((2 * s, 2 * s, 14 * s, 14 * s), fill=(205, 145, 80, 255), outline=(140, 90, 40, 255))
        for x, y in ((5, 6), (9, 5), (7, 10), (11, 9)):
            d.rectangle((x * s, y * s, x * s + s, y * s + s), fill=(90, 50, 30, 255))
    elif soort == "grijs":
        d.line((3 * s, 3 * s, 13 * s, 13 * s), fill=(110, 110, 116, 255), width=max(2, int(2 * s)))
        d.line((13 * s, 3 * s, 3 * s, 13 * s), fill=(110, 110, 116, 255), width=max(2, int(2 * s)))
    elif soort == "blij":
        d.ellipse((2 * s, 3 * s, 8 * s, 9 * s), fill=ROZE + (255,))
        d.ellipse((8 * s, 3 * s, 14 * s, 9 * s), fill=ROZE + (255,))
        d.polygon([(2.5 * s, 7 * s), (13.5 * s, 7 * s), (8 * s, 14 * s)], fill=ROZE + (255,))
    else:   # leeg: three dots
        for x in (4, 8, 12):
            d.ellipse((x * s - s, 7 * s, x * s + s, 9 * s), fill=(150, 150, 160, 255))
    return im


def _font(n):
    try:
        return ImageFont.load_default(size=n)
    except TypeError:   # (an old Pillow: the fixed bitmap font)
        return ImageFont.load_default()


def _tekst_beeld(regels, b, h, kleur, achter):
    im = Image.new("RGBA", (b, h), achter + (255,))
    d = ImageDraw.Draw(im)
    y = 4
    for r in regels:
        w = d.textlength(r)
        d.text(((b - w) / 2, y), r, fill=kleur + (255,))
        y += 12
    return im, d


def poster_mager():
    im, d = _tekst_beeld(["MAGER", "IS MOOI"], 48, 60, (60, 60, 66), (214, 214, 210))
    # a thin grey figure under the words
    d.ellipse((19, 32, 29, 42), outline=(90, 90, 96, 255), width=1)
    d.line((24, 42, 24, 54), fill=(90, 90, 96, 255))
    d.line((24, 46, 19, 50), fill=(90, 90, 96, 255))
    d.line((24, 46, 29, 50), fill=(90, 90, 96, 255))
    d.rectangle((0, 0, 47, 59), outline=(160, 160, 164, 255))
    return im


def tekening(i):
    """Ten children's drawings (48 x 60), wobbly and bright."""
    im = Image.new("RGBA", (48, 60), (250, 248, 238, 255))
    d = ImageDraw.Draw(im)
    if i == 1:     # a cow with a little crown
        d.ellipse((8, 26, 40, 46), fill=(255, 255, 255, 255), outline=(40, 40, 40, 255))
        for x, y in ((14, 30), (26, 36), (32, 29)):
            d.ellipse((x, y, x + 6, y + 5), fill=(40, 40, 40, 255))
        d.ellipse((2, 20, 16, 34), fill=(255, 255, 255, 255), outline=(40, 40, 40, 255))
        d.polygon([(4, 20), (6, 13), (9, 18), (12, 13), (14, 20)], fill=(250, 210, 60, 255))
        for x in (12, 18, 30, 36):
            d.line((x, 45, x, 54), fill=(40, 40, 40, 255), width=2)
        d.line((0, 55, 47, 55), fill=(90, 190, 90, 255), width=3)
    elif i == 2:   # a house with smoke and a big sun
        d.ellipse((30, 2, 46, 18), fill=(255, 210, 60, 255))
        d.rectangle((8, 30, 34, 52), fill=(230, 90, 80, 255))
        d.polygon([(4, 31), (21, 16), (38, 31)], fill=(150, 90, 60, 255))
        d.rectangle((26, 18, 30, 26), fill=(120, 120, 120, 255))
        d.line((28, 16, 24, 8), fill=(170, 170, 180, 255), width=2)
        d.rectangle((17, 40, 24, 52), fill=(120, 80, 50, 255))
        d.line((0, 53, 47, 53), fill=(90, 190, 90, 255), width=3)
    elif i == 3:   # a guh giving a guh a cookie
        for x, k in ((12, (255, 160, 200)), (34, (140, 190, 250))):
            d.ellipse((x - 9, 22, x + 9, 44), fill=k + (255,))
            d.ellipse((x - 4, 28, x - 1, 31), fill=(30, 30, 30, 255))
            d.ellipse((x + 1, 28, x + 4, 31), fill=(30, 30, 30, 255))
            d.arc((x - 4, 31, x + 4, 37), 20, 160, fill=(30, 30, 30, 255))
        d.ellipse((20, 30, 26, 36), fill=(205, 145, 80, 255))
    elif i == 4:   # a flower bigger than the tower
        d.rectangle((34, 20, 42, 56), fill=(150, 150, 156, 255))
        d.line((18, 56, 18, 20), fill=(60, 160, 60, 255), width=3)
        for a in range(0, 360, 60):
            x, y = 18 + 9 * math.cos(math.radians(a)), 16 + 9 * math.sin(math.radians(a))
            d.ellipse((x - 6, y - 6, x + 6, y + 6), fill=(255, 120, 190, 255))
        d.ellipse((12, 10, 24, 22), fill=(255, 220, 70, 255))
    elif i == 5:   # a rainbow, the yellow over the edge
        for k, c in enumerate([(230, 70, 70), (250, 160, 60), (250, 230, 70), (90, 200, 90), (80, 140, 240), (160, 100, 220)]):
            d.arc((2 + 3 * k, 12 + 3 * k, 46 - 3 * k, 56 - 3 * k), 180, 360, fill=c + (255,), width=3)
        d.line((24, 18, 28, 4), fill=(250, 230, 70, 255), width=3)
    elif i == 6:   # a heart: MAM
        d.ellipse((6, 12, 26, 32), fill=(240, 70, 110, 255))
        d.ellipse((22, 12, 42, 32), fill=(240, 70, 110, 255))
        d.polygon([(7, 26), (41, 26), (24, 50)], fill=(240, 70, 110, 255))
        d.text((15, 22), "MAM", fill=(255, 255, 255, 255))
    elif i == 7:   # a flying fish
        d.ellipse((8, 22, 34, 38), fill=(90, 170, 240, 255))
        d.polygon([(34, 30), (44, 22), (44, 38)], fill=(90, 170, 240, 255))
        d.polygon([(16, 24), (24, 8), (28, 24)], fill=(200, 230, 255, 255))
        d.ellipse((12, 27, 15, 30), fill=(30, 30, 30, 255))
        for x in (6, 20, 38):
            d.ellipse((x, 46, x + 6, 50), fill=(255, 255, 255, 255), outline=(170, 200, 230, 255))
    elif i == 8:   # a tree full of apples, a cat in it
        d.rectangle((20, 34, 28, 56), fill=(130, 85, 50, 255))
        d.ellipse((4, 6, 44, 40), fill=(80, 180, 80, 255))
        for x, y in ((10, 14), (30, 10), (16, 28), (36, 26), (24, 20)):
            d.ellipse((x, y, x + 5, y + 5), fill=(230, 60, 60, 255))
        d.ellipse((26, 16, 36, 24), fill=(250, 160, 60, 255))
        d.polygon([(27, 17), (28, 12), (30, 16)], fill=(250, 160, 60, 255))
        d.polygon([(32, 16), (34, 12), (35, 17)], fill=(250, 160, 60, 255))
    elif i == 9:   # a fat kitten and a bowl of milk
        d.ellipse((6, 22, 34, 50), fill=(150, 150, 160, 255))
        d.ellipse((10, 12, 28, 30), fill=(150, 150, 160, 255))
        d.polygon([(11, 16), (12, 6), (17, 13)], fill=(150, 150, 160, 255))
        d.polygon([(21, 13), (26, 6), (27, 16)], fill=(150, 150, 160, 255))
        d.ellipse((14, 18, 17, 21), fill=(230, 60, 60, 255))
        d.ellipse((21, 18, 24, 21), fill=(230, 60, 60, 255))
        d.chord((30, 42, 46, 56), 0, 180, fill=(255, 255, 255, 255), outline=(80, 120, 220, 255))
    else:          # a pink bird with small wings: VAHOEGJE
        d.ellipse((10, 14, 38, 44), fill=(255, 140, 190, 255))
        d.polygon([(10, 26), (2, 20), (8, 32)], fill=(255, 190, 220, 255))
        d.polygon([(38, 26), (46, 20), (40, 32)], fill=(255, 190, 220, 255))
        d.ellipse((18, 22, 22, 26), fill=(30, 30, 30, 255))
        d.ellipse((26, 22, 30, 26), fill=(30, 30, 30, 255))
        d.polygon([(22, 30), (26, 30), (24, 34)], fill=(250, 190, 60, 255))
        d.text((3, 49), "VAHOEGJE", fill=(200, 60, 120, 255), font=_font(8))
    # a wobbly crayon frame
    d.rectangle((0, 0, 47, 59), outline=(200, 190, 170, 255))
    return im


def reglement_beeld():
    im, d = _tekst_beeld(["REGLEMENT"], 66, 48, (40, 40, 44), (240, 232, 205))
    for y in (22, 28, 34, 40):
        d.line((6, y, 46, y), fill=(120, 120, 126, 255))
    d.ellipse((50, 32, 60, 42), fill=(200, 50, 50, 255))
    return im


def formulier_beeld():
    im = Image.new("RGBA", (28, 20), (248, 246, 236, 255))
    d = ImageDraw.Draw(im)
    d.line((3, 3, 24, 3), fill=(120, 120, 126, 255))
    for k in range(3):
        d.rectangle((3 + 8 * k, 8, 8 + 8 * k, 15), outline=(90, 90, 96, 255))
    return im


# ---- models ------------------------------------------------------------------------------------------------------------------------------

def m_tafel():
    m = Model("vr_zone11_spel_tafel", 64, 64, 40)
    m.doos("root", (-40, 12, -10), (80, 2, 20), HOUT)
    for x in (-37, 33):
        for z in (-8, 6):
            m.doos("root", (x, 0, z), (2.5, 12, 2.5), DONKER)
    for z in (-17, 13):
        m.doos("root", (-38, 6, z), (76, 1.5, 4), DONKER)
        for x in (-36, 34):
            m.doos("root", (x, 0, z + 1), (2, 6, 2), DONKER)
    m.doos("root", (-36, 14, -2), (72, 0.3, 4), WIT)   # (a white runner)
    return m


def m_wolkje():
    """A cloud with a picture panel front and back: the texture variants paste another picture in the same spot."""
    m = Model("vr_zone11_spel_wolkje", 64, 64, 41)
    m.doos("root", (-9, 2, -3), (18, 10, 6), WIT)
    m.doos("root", (-12, 3, -2.5), (6, 7, 5), WIT)
    m.doos("root", (6, 3, -2.5), (6, 7, 5), WIT)
    m.doos("root", (-5, 11, -2.5), (10, 4, 5), WIT)
    vlak = m.beeld(icoon("leeg", 16), 32, 32)
    m.doos("root", (-6, 3.5, -3.4), (12, 12 * 0.75 + 1.5, 0.3), WIT, vlak={"north": vlak, "south": vlak})
    return m, vlak


def m_kraam(soort):
    m = Model("vr_zone11_spel_kraam", 64, 64, 42)
    k = KRAAMKLEUR[soort]
    for x in (-22, 20):
        for z in (-10, 8):
            m.doos("root", (x, 0, z), (2, 34, 2), HOUT)
    m.doos("root", (-22, 12, -10), (44, 2, 10), DONKER)
    m.doos("root", (-22, 0, -10), (44, 12, 1), HOUT)
    for i in range(6):
        m.doos("root", (-24 + i * 8, 34, -12), (8, 2, 24), k if i % 2 == 0 else WIT, rot=(-12, 0, 0), piv=(0, 34, 0))
    vlak = m.beeld(icoon(soort, 16), 48, 48)
    m.doos("root", (-6, 22, -11), (12, 10, 0.5), WIT, vlak={"north": vlak, "south": vlak})
    # the goods on the counter
    for x in (-16, -6, 4, 12):
        m.doos("root", (x, 14, -8), (5, 3, 5), k)
    return m


def m_gave():
    m = Model("vr_zone11_spel_gave", 32, 32, 43)
    vlak = m.beeld(icoon("soep", 16), 16, 16)
    m.doos("root", (-5, 0, -0.5), (10, 10, 1), WIT, vlak={"north": vlak, "south": vlak})
    return m, vlak


def m_buis(stuk, droog, eigenaar, nat):
    """One pipe piece, centred on its middle (it turns round its middle): a plate, the hub, an arm per opening (up, right, down, left)."""
    gaten, kleur = STUKKEN[stuk]
    m = Model("vr_zone11_spel_buis_" + stuk, 32, 32, 50)
    m.doos("root", (-4.8, -4.8, -0.4), (9.6, 9.6, 0.8), EIGENAAR[eigenaar])
    arm = WATER if nat else (int(kleur[0] * 0.75), int(kleur[1] * 0.75), int(kleur[2] * 0.75))
    m.staal(arm)
    m.doos("root", (-1.9, -1.9, -2.2), (3.8, 3.8, 2.0), kleur)
    if gaten & 1:
        m.doos("root", (-1.4, 1.9, -1.9), (2.8, 2.9, 1.6), arm)
    if gaten & 2:
        m.doos("root", (1.9, -1.4, -1.9), (2.9, 2.8, 1.6), arm)
    if gaten & 4:
        m.doos("root", (-1.4, -4.8, -1.9), (2.8, 2.9, 1.6), arm)
    if gaten & 8:
        m.doos("root", (-4.8, -1.4, -1.9), (2.9, 2.8, 1.6), arm)
    return m


def m_formulier():
    m = Model("vr_zone11_spel_formulier", 32, 32, 44)
    vlak = m.beeld(formulier_beeld(), 0, 8)
    m.doos("root", (-7, 0, -5), (14, 0.3, 10), WIT, vlak={"up": vlak})
    return m


def m_stempel(kleur):
    m = Model("vr_zone11_spel_stempel", 32, 32, 45)
    m.doos("root", (-3, 0, -3), (6, 1.5, 6), kleur)
    m.doos("root", (-2.5, 1.5, -2.5), (5, 2.5, 5), HOUT)
    m.doos("root", (-0.75, 4, -0.75), (1.5, 4, 1.5), DONKER)
    m.doos("root", (-1.75, 8, -1.75), (3.5, 2.5, 3.5), kleur)
    return m


def m_reglement():
    m = Model("vr_zone11_spel_reglement", 128, 128, 46)
    m.doos("root", (-1, 0, -1), (2, 20, 2), DONKER)
    vlak = m.beeld(reglement_beeld(), 0, 32)
    m.doos("root", (-11, 18, -1.6), (22, 16, 1.2), (240, 232, 205), vlak={"north": vlak})
    return m


def m_bord():
    m = Model("vr_zone11_spel_bord", 64, 128, 47)
    for x in (-10, 8):
        m.doos("root", (x, 0, 0), (2, 36, 2), DONKER)
    vlak = m.beeld(poster_mager(), 0, 64)
    m.doos("root", (-12, 6, -0.6), (24, 30, 0.8), (214, 214, 210), vlak={"north": vlak})
    m.doos("root", (-12.5, 36, -1), (25, 1.5, 2.5), DONKER)
    return m, vlak


def m_paal():
    m = Model("vr_zone11_spel_paal", 32, 32, 48)
    m.doos("root", (-3, 0, -3), (6, 2, 6), IJZER)
    m.doos("root", (-1, 2, -1), (2, 62, 2), GRIJS)
    m.doos("root", (-2, 60, -2), (4, 2, 4), IJZER)
    return m


def m_oogje(slaapt):
    m = Model("vr_zone11_spel_oogje", 64, 64, 49)
    m.doos("root", (-5, 0, -4), (10, 8, 8), IJZER)
    m.doos("root", (-4, 1, -5.5), (8, 6, 1.6), (220, 220, 210) if slaapt else WIT)
    if slaapt:
        m.doos("root", (-3.5, 3.6, -5.8), (7, 0.8, 0.4), ZWART)
    else:
        m.doos("root", (-1.5, 2.5, -5.9), (3, 3, 0.5), (230, 60, 60))
        m.doos("root", (-0.75, 3.25, -6.1), (1.5, 1.5, 0.3), ZWART)
    m.doos("root", (-5.5, 8, -4.5), (11, 1.5, 9), GRIJS)
    m.doos("root", (-2, 9.5, -2), (4, 2, 4), (255, 230, 120))
    return m


def m_licht():
    """The light of het Oogje on the ground: a wedge of 26 degrees each side, from 1.3 to 13.5 blocks in front."""
    m = Model("vr_zone11_spel_licht", 32, 32, 51)
    t = math.tan(math.radians(26))
    for k in range(1, 14):
        z0, z1 = (k + 0.3) * 16, min(13.5, k + 1.3) * 16
        if z1 <= z0:
            continue
        half = (k + 0.8) * 16 * t
        m.doos("root", (-half, 0, -z1), (2 * half, 0.25, z1 - z0), (255, 244, 160))
    return m


def _anim():
    return {"idle": {"loop": True, "animation_length": 1.0, "bones": {"root": {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 0, 0]}}}}}


def _bewaar(a, w, m, textuurnaam):
    w(os.path.join(a, "geckolib", "models", "entity", m.naam + ".geo.json"), m.geo())
    w(os.path.join(a, "geckolib", "animations", "entity", m.naam + ".animation.json"), {"format_version": "1.8.0", "animations": _anim()})
    _png(os.path.join(a, "textures", SUB, textuurnaam + ".png"), m.im)


def _met_beeld(m, vlak, beeld):
    im = m.im.copy()
    x, y, b, h = vlak
    im.paste(Image.new("RGBA", (b, h), (0, 0, 0, 0)), (x, y))
    im.paste(beeld.resize((b, h), Image.NEAREST), (x, y))
    return im


def modellen(a, w):
    n = 0
    _bewaar(a, w, m_tafel(), "tafel")
    m, vlak = m_wolkje()
    _bewaar(a, w, m, "wolk_leeg")
    for s in SOORTEN + ["grijs", "blij"]:
        im = _met_beeld(m, vlak, icoon(s, 16))
        if s == "grijs":
            px = im.load()
            for xx in range(im.width):
                for yy in range(im.height):
                    r, g, b, al = px[xx, yy]
                    if al and (xx < vlak[0] or xx >= vlak[0] + vlak[2] or yy < vlak[1] or yy >= vlak[1] + vlak[3]):
                        v = (r + g + b) // 3 * 6 // 10
                        px[xx, yy] = (v, v, v + 6, al)
        _png(os.path.join(a, "textures", SUB, "wolk_" + s + ".png"), im)
    for s in SOORTEN:
        _bewaar(a, w, m_kraam(s), "kraam_" + s)
    m, vlak = m_gave()
    _bewaar(a, w, m, "gave_soep")
    for s in SOORTEN:
        _png(os.path.join(a, "textures", SUB, "gave_" + s + ".png"), _met_beeld(m, vlak, icoon(s, 16)))
    for stuk in STUKKEN:
        eerste = True
        for e in range(5):
            for nat in (False, True):
                m = m_buis(stuk, not nat, e, nat)
                if eerste:
                    _bewaar(a, w, m, f"buis_{stuk}_droog_0")
                    eerste = False
                _png(os.path.join(a, "textures", SUB, f"buis_{stuk}_{'nat' if nat else 'droog'}_{e}.png"), m.im)
                n += 1
    _bewaar(a, w, m_formulier(), "formulier")
    for s, k in STEMPELS.items():
        _bewaar(a, w, m_stempel(k), "stempel_" + s)
    _bewaar(a, w, m_reglement(), "reglement")
    m, vlak = m_bord()
    _bewaar(a, w, m, "bord_mager")
    for i in range(1, 11):
        _png(os.path.join(a, "textures", SUB, f"bord_tekening_{i}.png"), _met_beeld(m, vlak, tekening(i)))
    _bewaar(a, w, m_paal(), "paal")
    _bewaar(a, w, m_oogje(False), "oogje")
    _png(os.path.join(a, "textures", SUB, "oogje_slaapt.png"), m_oogje(True).im)
    _bewaar(a, w, m_licht(), "licht")
    return n


# ---- blocks and items --------------------------------------------------------------------------------------------------------------------

def _el(v, t, tex):
    return {"from": v, "to": t, "faces": {z: {"texture": "#" + tex} for z in ("north", "south", "east", "west", "up", "down")}}


# (drawn facing north: the player stands north of it; for the panel the wall is south)
BLOKKEN = {
    "vr_zone11_spel_feestbel": ({"paal": "minecraft:block/stripped_oak_log", "bel": "minecraft:block/gold_block", "klepel": "minecraft:block/dark_oak_planks"}, [
        _el([7, 0, 7], [9, 10, 9], "paal"), _el([5, 10, 7], [11, 11, 9], "paal"), _el([5.5, 8, 5.5], [10.5, 13, 10.5], "bel"),
        _el([6.5, 13, 6.5], [9.5, 14, 9.5], "bel"), _el([7.5, 7, 7.5], [8.5, 8, 8.5], "klepel")]),
    "vr_zone11_spel_paneel": ({"rand": "minecraft:block/copper_block", "buis": "minecraft:block/exposed_copper", "vlak": "minecraft:block/gray_concrete"}, [
        _el([1, 0, 14], [15, 16, 16], "vlak"), _el([1, 0, 13], [15, 1.5, 14], "rand"), _el([1, 14.5, 13], [15, 16, 14], "rand"),
        _el([1, 1.5, 13], [2.5, 14.5, 14], "rand"), _el([13.5, 1.5, 13], [15, 14.5, 14], "rand"), _el([3, 7, 13], [13, 9, 14], "buis"),
        _el([7, 3, 13], [9, 7, 14], "buis"), _el([7, 9, 13], [9, 13, 14], "buis")]),
    "vr_zone11_spel_loketbel": ({"voet": "minecraft:block/dark_oak_planks", "bel": "minecraft:block/gold_block", "knop": "minecraft:block/iron_block"}, [
        _el([4, 0, 4], [12, 1, 12], "voet"), _el([5, 1, 5], [11, 4, 11], "bel"), _el([6, 4, 6], [10, 5, 10], "bel"), _el([7.5, 5, 7.5], [8.5, 7, 8.5], "knop")]),
    "vr_zone11_spel_plakemmer": ({"emmer": "minecraft:block/light_blue_concrete", "lijm": "minecraft:block/white_concrete", "steel": "minecraft:block/stripped_birch_log",
                                  "haar": "minecraft:block/hay_block"}, [
        _el([3, 0, 3], [13, 8, 13], "emmer"), _el([4, 8, 4], [12, 8.5, 12], "lijm"), _el([3, 8, 7.5], [13, 9, 8.5], "steel"),
        _el([8, 8.5, 6], [10, 14, 8], "steel"), _el([7, 6, 5.5], [11, 8.5, 8.5], "haar")]),
    "vr_zone11_spel_stempelrek": ({"hout": "minecraft:block/dark_oak_planks", "g": "minecraft:block/lime_concrete", "r": "minecraft:block/red_concrete",
                                   "y": "minecraft:block/yellow_concrete", "b": "minecraft:block/light_blue_concrete", "steel": "minecraft:block/stripped_oak_log"}, [
        _el([1, 0, 4], [15, 1, 12], "hout"), _el([1, 1, 10], [15, 12, 12], "hout"),
        *[e for i, k in enumerate("gryb") for e in (_el([2 + 3.4 * i, 1, 6], [4.6 + 3.4 * i, 2, 8.6], k), _el([2.6 + 3.4 * i, 2, 6.6], [4 + 3.4 * i, 6, 8], "steel"),
                                                      _el([2.3 + 3.4 * i, 6, 6.3], [4.3 + 3.4 * i, 7.5, 8.3], k))]]),
}
GEEN_ITEM = {"vr_zone11_spel_feestbel", "vr_zone11_spel_paneel", "vr_zone11_spel_loketbel", "vr_zone11_spel_plakemmer"}


def icoon_fluitje():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.rectangle((2, 7, 12, 10), fill=(200, 160, 90, 255), outline=(130, 90, 50, 255))
    for x in (5, 8, 11):
        d.point((x, 8), fill=(70, 40, 20, 255))
    d.rectangle((12, 6, 14, 11), fill=(170, 130, 70, 255))
    d.ellipse((1, 1, 5, 5), fill=ROZE + (255,))
    return im


def blokken(a, w):
    data = os.path.join(os.path.dirname(os.path.dirname(a)), "data", "guhs")
    for b, (tex, el) in BLOKKEN.items():
        w(os.path.join(a, "models", "block", b + ".json"), {"parent": "minecraft:block/block", "textures": dict(tex, particle=list(tex.values())[0]), "elements": el})
        w(os.path.join(a, "items", b + ".json"), {"model": {"type": "minecraft:model", "model": "guhs:block/" + b}})
        w(os.path.join(a, "blockstates", b + ".json"), {"variants": {"facing=" + f: dict({"model": "guhs:block/" + b}, **({"y": y} if y else {})) for f, y in
                                                                     (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
        if b not in GEEN_ITEM:
            w(os.path.join(data, "loot_table", "blocks", b + ".json"), {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "guhs:" + b}],
                                                                                                              "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    items = {"vr_zone11_spel_gave_" + s: icoon(s, 16) for s in SOORTEN}
    items["vr_zone11_spel_fluitje"] = icoon_fluitje()
    for item, im in items.items():
        _png(os.path.join(a, "textures", "item", "vadsrijk", "zone11spelen", item + ".png"), im)
        w(os.path.join(a, "items", item + ".json"), {"model": {"type": "minecraft:model", "model": "guhs:item/" + item}})
        w(os.path.join(a, "models", "item", item + ".json"), {"parent": "minecraft:item/generated", "textures": {"layer0": "guhs:item/vadsrijk/zone11spelen/" + item}})


def assets(a, w=_schrijf_json):
    """a = assets/guhs."""
    n = modellen(a, w)
    blokken(a, w)
    return n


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
    print(f"vadsrijk_zone11_spelen: {n} pipe textures, {len(BLOKKEN)} blocks, {len(TEKSTEN)} texts")


if __name__ == "__main__":
    _direct()
