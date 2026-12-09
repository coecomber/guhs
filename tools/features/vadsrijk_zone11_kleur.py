"""
Zone 11 Het Keizerrijk, slice kleur (Java: feature/vadsrijk/zone11/kleur + kleur/client): "het grauw trekt weg" per player, the grey Oog.

Writes:
  - the tint blocks of layer A (vr_zone11_gras, _aarde, _blad, _bloem, _gewas, _verf, _dak, _dak_plaat, _leiding): blockstates, models with
    tint indexes (the overlay trick: flower specks / leaves / blossom / grain are a second face with their own tint index, cut out, invisible
    while grey), greyscale textures (the tint colours them, Z11Palet.java);
  - the decor block vr_zone11_decor (invisible; drawn per viewer by Z11DecorRenderer): blockstate + particle model;
  - the decor textures (posters, children's drawings, ring emblems, glow) under textures/vadsrijk/zone11/;
  - the sky: textures/vadsrijk/wereld/lucht_oog.png (Het Oog: grey, a vague pupil, no face) and the Burcht's far silhouette (grey / freed);
  - every text (Dutch; en_us the same Dutch, never a long dash): lang prefix vadsrijk.zone11kleur.*, block names, the two options.

Standalone (writes the assets and nl_nl/en_us directly):
    PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_zone11_kleur.py
"""
import json
import math
import os
import random

from PIL import Image, ImageDraw, ImageFilter, ImageFont

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HIER))
A = os.path.join(ROOT, "src", "main", "resources", "assets", "guhs")
TB = os.path.join(A, "textures", "block", "vadsrijk", "zone11")
TD = os.path.join(A, "textures", "vadsrijk", "zone11")
TW = os.path.join(A, "textures", "vadsrijk", "wereld")
K = "vadsrijk.zone11kleur."
M = "vadsrijk.menu.instellingen."

TEKSTEN = {
    "block.guhs.vr_zone11_gras": "Grauw gras",
    "block.guhs.vr_zone11_aarde": "Kale aarde",
    "block.guhs.vr_zone11_blad": "Kale takken",
    "block.guhs.vr_zone11_bloem": "Grijs knopje",
    "block.guhs.vr_zone11_gewas": "Grauw gewas",
    "block.guhs.vr_zone11_verf": "Grauwe pleister",
    "block.guhs.vr_zone11_dak": "Grauwe dakpannen",
    "block.guhs.vr_zone11_dak_plaat": "Grauwe dakplaat",
    "block.guhs.vr_zone11_leiding": "Vadsleiding",
    "block.guhs.vr_zone11_decor": "Keizerrijk-decor",
    K + "golf.kort": "De vads komt terug...",
    K + "bord.grauw": "WELGENOEG.",
    K + "bord.vrij": "Wie wil er nog?",
    M + "keizerrijkfilter": "Grauwfilter",
    M + "keizerrijkfilter.uitleg": "Het Keizerrijk: een lichte grauwe waas over het scherm in grauw land. Uit = alleen de mist.",
    M + "keizerrijkgolf": "Kleurgolf",
    M + "keizerrijkgolf.uitleg": "Aan: de roze golf rolt over het land. Uit: een witte flits en het land is meteen gekleurd (fijn voor een tragere computer).",
    "guhs.configuration.keizerrijkFilter": "Keizerrijk: grauwfilter",
    "guhs.configuration.keizerrijkGolf": "Keizerrijk: kleurgolf",
}

R = random.Random(1103)


# ------------------------------------------------------------------------------------------------ io
def _json(p, d):
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8", newline="\n") as fh:
        json.dump(d, fh, indent=2, ensure_ascii=False)
        fh.write("\n")


def _png(im, *pad):
    p = os.path.join(*pad)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    im.save(p)


def _ruis(n, lo, hi, seed):
    r = random.Random(seed)
    return [[r.randint(lo, hi) for _ in range(n)] for _ in range(n)]


# ------------------------------------------------------------------------------------------------ block textures (16 x 16)
def tex_grijs_ruis(lo, hi, seed, korrel=0):
    im = Image.new("RGBA", (16, 16))
    r = random.Random(seed)
    for y in range(16):
        for x in range(16):
            v = r.randint(lo, hi)
            if korrel and r.random() < korrel:
                v = max(0, v - r.randint(25, 45))
            im.putpixel((x, y), (v, v, v, 255))
    return im


def tex_aarde():
    return tex_grijs_ruis(150, 205, 11, 0.12)


def tex_pleister():
    im = tex_grijs_ruis(212, 238, 12, 0.03)
    d = ImageDraw.Draw(im)
    # a few hairline cracks and a plank seam every 4 rows (planks under the plaster)
    for y in (3, 7, 11, 15):
        for x in range(16):
            if R.random() < 0.55:
                v = im.getpixel((x, y))[0] - 18
                im.putpixel((x, y), (v, v, v, 255))
    d.line([(10, 1), (12, 4), (11, 6)], fill=(180, 180, 180, 255))
    return im


def tex_dak():
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        rij = y // 4
        for x in range(16):
            xx = (x + (2 if rij % 2 else 0)) % 16
            v = 214 + R.randint(-8, 8)
            if y % 4 == 3:
                v = 150
            elif xx % 4 == 0:
                v = 172
            elif y % 4 == 0:
                v = 232
            im.putpixel((x, y), (v, v, v, 255))
    return im


def tex_leiding():
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            v = 196 + int(14 * math.sin(x / 15 * math.pi)) + R.randint(-6, 6)
            if y in (0, 15):
                v = 150
            if y in (5, 6):
                v = 168
            im.putpixel((x, y), (v, v, v, 255))
    for x in (2, 7, 12):
        im.putpixel((x, 2), (236, 236, 236, 255))
        im.putpixel((x, 13), (236, 236, 236, 255))
    return im


def tex_spikkels(kleuren, n, seed, blad=False):
    """transparent with small flowers (2 x 2 heads with a lighter middle) in their own colours, and a few green leaves when blad."""
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    r = random.Random(seed)
    for i in range(n):
        x, y = r.randint(0, 14), r.randint(0, 14)
        k = kleuren[i % len(kleuren)]
        for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)):
            im.putpixel((x + dx, y + dy), k + (255,))
        im.putpixel((x + r.randint(0, 1), y + r.randint(0, 1)), (255, 246, 200, 255))
        if blad and y < 14:
            im.putpixel((min(15, x + 2), y + 1), (88, 160, 64, 255))
    return im


def tex_bloesem():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    r = random.Random(21)
    for _ in range(11):
        cx, cy = r.randint(1, 14), r.randint(1, 14)
        for dx in (-1, 0, 1):
            for dy in (-1, 0, 1):
                if abs(dx) + abs(dy) <= 1 or r.random() < 0.3:
                    x, y = cx + dx, cy + dy
                    if 0 <= x < 16 and 0 <= y < 16:
                        roze = r.choice([(255, 170, 210), (255, 200, 228), (250, 140, 190), (255, 236, 244)])
                        im.putpixel((x, y), roze + (255,))
        im.putpixel((cx, cy), (255, 240, 150, 255))
    return im


def tex_takken():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    w = (238, 238, 238, 255)
    for a, b in (((0, 13), (7, 8)), ((7, 8), (15, 2)), ((7, 8), (9, 15)), ((3, 0), (6, 6)), ((11, 5), (15, 9)), ((2, 11), (0, 7))):
        d.line([a, b], fill=w)
    for x, y in ((10, 4), (4, 3), (13, 7)):
        im.putpixel((x, y), (210, 210, 210, 255))
    return im


def tex_bloem_steel():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.line([(8, 15), (8, 7)], fill=(225, 225, 225, 255))
    d.line([(8, 12), (5, 10)], fill=(205, 205, 205, 255))
    d.line([(8, 11), (11, 9)], fill=(205, 205, 205, 255))
    im.putpixel((4, 9), (205, 205, 205, 255))
    im.putpixel((12, 8), (205, 205, 205, 255))
    return im


def tex_bloem_kop(v):
    """four shapes: tulip, daisy, round ball, little bells (greyscale; the tint gives grey buds or the colour)."""
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    w, l = (250, 250, 250, 255), (212, 212, 212, 255)
    if v == 0:
        d.polygon([(6, 7), (6, 3), (7, 4), (8, 2), (9, 4), (10, 3), (10, 7)], fill=w)
        d.line([(7, 6), (9, 6)], fill=l)
    elif v == 1:
        for a in range(8):
            x = 8 + round(2.6 * math.cos(a * math.pi / 4))
            y = 5 + round(2.6 * math.sin(a * math.pi / 4))
            im.putpixel((x, y), w)
        d.rectangle([7, 4, 9, 6], fill=l)
    elif v == 2:
        d.ellipse([5, 2, 11, 8], fill=w)
        d.point([(7, 4), (9, 5)], fill=l)
    else:
        for x, y in ((6, 4), (9, 3), (10, 6)):
            d.rectangle([x - 1, y, x + 1, y + 2], fill=w)
            im.putpixel((x, y + 2), l)
    return im


def tex_gewas_steel():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    for x in (2, 5, 8, 11, 14):
        top = R.randint(3, 6)
        d.line([(x, 15), (x, top)], fill=(222, 222, 222, 255))
        d.line([(x, 11), (x + 1 if x < 15 else x - 1, 9)], fill=(200, 200, 200, 255))
    return im


def tex_gewas_kop(v):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    w, l = (250, 250, 250, 255), (210, 210, 210, 255)
    for i, x in enumerate((2, 5, 8, 11, 14)):
        top = 3 + (i * 2) % 3
        if v == 0:   # ears of grain
            d.rectangle([x, top, x, top + 4], fill=w)
            im.putpixel((x - 1 if x > 0 else x + 1, top + 1), l)
        elif v == 1:   # carrot tops (orange stubs at the bottom)
            d.rectangle([x - 1 if x > 0 else x, 13, x, 15], fill=w)
        elif v == 2:   # little tomatoes
            d.ellipse([x - 1, top + 3, x + 1, top + 5], fill=w)
        else:   # beet bulbs
            d.rectangle([x - 1 if x > 0 else x, 12, min(15, x + 1), 14], fill=w)
            im.putpixel((x, 15), l)
    return im


# ------------------------------------------------------------------------------------------------ decor + sky textures
def _font(n):
    try:
        return ImageFont.load_default(size=n)
    except TypeError:
        return ImageFont.load_default()


def tex_poster_grauw():
    W, H = 128, 160
    im = Image.new("RGBA", (W, H), (196, 194, 190, 255))
    d = ImageDraw.Draw(im)
    for _ in range(900):
        x, y = R.randint(0, W - 1), R.randint(0, H - 1)
        v = R.randint(170, 205)
        im.putpixel((x, y), (v, v - 2, v - 4, 255))
    d.rectangle([3, 3, W - 4, H - 4], outline=(120, 118, 116, 255), width=3)
    f = _font(30)
    for i, woord in enumerate(("MAGER", "IS", "MOOI")):
        tw = d.textlength(woord, font=f)
        d.text(((W - tw) / 2, 12 + i * 32), woord, font=f, fill=(58, 56, 56, 255))
    # a thin grey guh silhouette, standing very straight
    d.ellipse([50, 112, 78, 140], outline=(70, 68, 68, 255), width=3)
    d.line([(64, 140), (64, 152)], fill=(70, 68, 68, 255), width=3)
    d.polygon([(52, 114), (55, 104), (59, 113)], fill=(70, 68, 68, 255))
    d.polygon([(69, 113), (73, 104), (76, 114)], fill=(70, 68, 68, 255))
    d.point([(58, 124), (70, 124)], fill=(30, 30, 30, 255))
    d.line([(60, 132), (68, 132)], fill=(30, 30, 30, 255), width=2)
    # a torn corner
    d.polygon([(W - 22, H - 1), (W - 1, H - 1), (W - 1, H - 20)], fill=(0, 0, 0, 0))
    return im


def tex_poster_kind(i):
    W, H = 128, 160
    r = random.Random(40 + i)
    im = Image.new("RGBA", (W, H), (252, 246, 230, 255))
    d = ImageDraw.Draw(im)

    def krijt(pts, k, w=4):
        pts2 = [(x + r.randint(-1, 1), y + r.randint(-1, 1)) for x, y in pts]
        d.line(pts2, fill=k, width=w, joint="curve")

    d.rectangle([2, 2, W - 3, H - 3], outline=(255, 160, 200, 255), width=3)
    # the sun with a face in a corner
    d.ellipse([90, 10, 118, 38], outline=(255, 196, 40, 255), width=4)
    for a in range(0, 360, 45):
        x0, y0 = 104 + 18 * math.cos(math.radians(a)), 24 + 18 * math.sin(math.radians(a))
        x1, y1 = 104 + 25 * math.cos(math.radians(a)), 24 + 25 * math.sin(math.radians(a))
        krijt([(x0, y0), (x1, y1)], (255, 196, 40, 255), 3)
    # a big round guh (pink, colour per drawing)
    kl = [(255, 140, 190, 255), (120, 200, 255, 255), (160, 220, 120, 255)][i]
    cx, cy = 52 + 6 * i, 92
    d.ellipse([cx - 32, cy - 30, cx + 32, cy + 30], fill=kl, outline=(80, 40, 60, 255), width=3)
    d.polygon([(cx - 26, cy - 18), (cx - 20, cy - 44), (cx - 8, cy - 26)], fill=kl, outline=(80, 40, 60, 255))
    d.polygon([(cx + 8, cy - 26), (cx + 20, cy - 44), (cx + 26, cy - 18)], fill=kl, outline=(80, 40, 60, 255))
    d.ellipse([cx - 14, cy - 8, cx - 6, cy], fill=(40, 30, 40, 255))
    d.ellipse([cx + 6, cy - 8, cx + 14, cy], fill=(40, 30, 40, 255))
    krijt([(cx - 8, cy + 10), (cx - 3, cy + 15), (cx, cy + 11), (cx + 3, cy + 15), (cx + 8, cy + 10)], (80, 40, 60, 255), 3)
    # flowers along the bottom, a little heart
    for j in range(5):
        fx = 12 + j * 24 + r.randint(-3, 3)
        krijt([(fx, H - 10), (fx, H - 28)], (60, 160, 60, 255), 3)
        d.ellipse([fx - 6, H - 38, fx + 6, H - 26], fill=r.choice([(255, 90, 140, 255), (255, 220, 60, 255), (170, 120, 255, 255)]))
    d.polygon([(18, 22), (26, 14), (34, 22), (26, 32)], fill=(255, 80, 110, 255))
    d.ellipse([16, 12, 26, 22], fill=(255, 80, 110, 255))
    d.ellipse([26, 12, 36, 22], fill=(255, 80, 110, 255))
    return im


def tex_embleem(n):
    S = 128
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    w = (255, 255, 255, 255)
    c = (64, 60)
    if n == 1:   # star
        pts = []
        for k in range(10):
            rr = 44 if k % 2 == 0 else 19
            a = -math.pi / 2 + k * math.pi / 5
            pts.append((c[0] + rr * math.cos(a), c[1] + rr * math.sin(a)))
        d.polygon(pts, fill=w)
    elif n == 2:   # a pointing hand: a fist with the index finger out to the side, the thumb on top
        d.rounded_rectangle([22, 46, 66, 94], radius=14, fill=w)
        d.rounded_rectangle([56, 50, 112, 66], radius=8, fill=w)
        d.rounded_rectangle([30, 32, 58, 50], radius=8, fill=w)
        for y in (66, 76, 86):
            d.line([(28, y), (60, y)], fill=(0, 0, 0, 0), width=2)
    elif n == 3:   # a wedge of cheese with holes
        d.polygon([(22, 92), (106, 92), (106, 46), (22, 74)], fill=w)
        for (x, y, rr) in ((50, 80, 6), (80, 66, 8), (95, 82, 4)):
            d.ellipse([x - rr, y - rr, x + rr, y + rr], fill=(0, 0, 0, 0))
    else:   # a thumbprint: nested ovals
        for k in range(7):
            rx, ry = 12 + k * 6, 16 + k * 7
            d.ellipse([c[0] - rx, c[1] - ry + 4, c[0] + rx, c[1] + ry + 4], outline=w, width=3)
    f = _font(20)
    tekst = ["I", "II", "III", "IV"][n - 1]
    tw = d.textlength(tekst, font=f)
    d.text(((S - tw) / 2, 104), tekst, font=f, fill=w)
    return im


def tex_plank_welgenoeg():
    """na_2: the plank Moeder Kwast painted, nailed over NOOIT: cream paint, pink letters WEL, two nails."""
    W, H = 64, 32
    im = Image.new("RGBA", (W, H), (244, 232, 210, 255))
    d = ImageDraw.Draw(im)
    for y in range(H):
        for x in range(W):
            if R.random() < 0.08:
                v = im.getpixel((x, y))
                im.putpixel((x, y), (v[0] - 14, v[1] - 14, v[2] - 12, 255))
    d.line([(0, 10), (W, 11)], fill=(222, 206, 182, 255))
    d.line([(0, 22), (W, 21)], fill=(222, 206, 182, 255))
    d.rectangle([0, 0, W - 1, H - 1], outline=(190, 160, 130, 255))
    f = _font(20)
    tw = d.textlength("WEL", font=f)
    d.text(((W - tw) / 2 + 1, 4), "WEL", font=f, fill=(150, 40, 90, 255))
    d.text(((W - tw) / 2, 3), "WEL", font=f, fill=(232, 80, 150, 255))
    for x in (3, W - 4):
        d.rectangle([x - 1, 14, x, 15], fill=(110, 110, 116, 255))
    return im


def tex_lucht_sok():
    """Knus's sock, as it hangs on the Oog after the finale: grey wool with a red thread, a red heel and toe."""
    S = 32
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    grijs, rood, licht = (176, 172, 176, 255), (214, 64, 72, 255), (232, 230, 232, 255)
    d.rectangle([11, 2, 20, 20], fill=grijs)                 # leg
    d.rectangle([11, 2, 20, 5], fill=licht)                  # cuff
    d.rounded_rectangle([11, 16, 29, 25], radius=4, fill=grijs)   # foot
    d.rounded_rectangle([23, 16, 29, 25], radius=4, fill=rood)    # toe
    d.rectangle([11, 20, 15, 25], fill=rood)                 # heel
    d.line([(11, 10), (20, 10)], fill=rood)                  # the red thread
    for y in range(6, 20, 2):
        d.line([(12, y), (19, y)], fill=(162, 158, 162, 255))
    return im


def tex_gloed():
    S = 64
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    for y in range(S):
        for x in range(S):
            r = math.hypot(x - S / 2 + 0.5, y - S / 2 + 0.5) / (S / 2)
            a = max(0.0, 1 - r) ** 2
            im.putpixel((x, y), (255, 255, 255, int(255 * a)))
    return im


def tex_vlak():
    return Image.new("RGBA", (16, 16), (255, 255, 255, 255))


def tex_oog():
    """Het Oog: a grey disc, soft at the edge, a faint iris ring and a vague vertical pupil a little off centre. No face."""
    S = 128
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    px = im.load()
    for y in range(S):
        for x in range(S):
            dx, dy = (x - 63.5) / 60, (y - 63.5) / 60
            r = math.hypot(dx, dy)
            if r > 1.06:
                continue
            a = 1.0 if r < 0.94 else max(0.0, (1.06 - r) / 0.12)
            v = 186 - 26 * r * r + 6 * math.sin(x * 0.31 + y * 0.17) * math.sin(y * 0.23)
            # the iris: a soft darker ring
            ir = math.hypot((x - 66) / 34, (y - 63) / 30)
            if ir < 1:
                v -= 22 * (1 - abs(ir - 0.7) / 0.7) if ir > 0.2 else 0
            # the pupil: a vague vertical slit
            pu = math.hypot((x - 67) / 7.5, (y - 63) / 24)
            if pu < 1.6:
                v -= 70 * max(0.0, 1 - pu / 1.6) ** 1.5
            v = max(40, min(230, v))
            px[x, y] = (int(v), int(v * 0.99), int(v * 1.02), int(255 * a))
    return im.filter(ImageFilter.GaussianBlur(0.8))


def tex_burcht(vrij):
    """The Burcht far away: the ring wall with eight towers, the Keizer's grey back as a ridge behind it, the throne castle (to y 306) with
    the far too small crown. Grey; or freed: evening light, the full Schaal's pink glow behind the wall."""
    W, H = 512, 256
    im = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    basis = (150, 120, 128) if vrij else (112, 110, 116)
    licht = (205, 150, 150) if vrij else (138, 136, 142)
    grond = H - 10
    if vrij:
        # the pink glow over the Schaal
        gl = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        gd = ImageDraw.Draw(gl)
        gd.ellipse([90, grond - 120, 360, grond - 20], fill=(255, 150, 200, 150))
        im.alpha_composite(gl.filter(ImageFilter.GaussianBlur(18)))
    else:
        # the Keizer's back: a grey furry ridge just over the wall
        pts = [(70, grond - 60)]
        for x in range(70, 380, 6):
            pts.append((x, grond - 64 - 16 * math.sin((x - 70) / 310 * math.pi) - 3 * math.sin(x * 0.4)))
        pts.append((380, grond - 60))
        d.polygon(pts, fill=(96, 94, 100, 255))
    # the ring wall (two curved bands: far side higher on the image, near side low)
    d.rectangle([40, grond - 60, 420, grond], fill=basis + (255,))
    for x in range(40, 420, 10):
        d.rectangle([x, grond - 66, x + 5, grond - 60], fill=basis + (255,))
    # eight towers
    for i, x in enumerate((52, 100, 150, 200, 250, 300, 352, 402)):
        h = 92 + (i % 3) * 8
        d.rectangle([x - 9, grond - h, x + 9, grond], fill=licht + (255,))
        d.ellipse([x - 11, grond - h - 10, x + 11, grond - h + 8], fill=licht + (255,))
    # the throne castle by the sea (right), far higher, with spires and the too small crown
    d.rectangle([372, grond - 170, 470, grond], fill=basis + (255,))
    d.rectangle([396, grond - 224, 446, grond - 160], fill=licht + (255,))
    d.polygon([(390, grond - 224), (421, grond - 252), (452, grond - 224)], fill=basis + (255,))
    for x in (380, 462):
        d.rectangle([x - 6, grond - 200, x + 6, grond - 150], fill=licht + (255,))
        d.polygon([(x - 8, grond - 200), (x, grond - 222), (x + 8, grond - 200)], fill=basis + (255,))
    kroon = (255, 214, 90, 255) if vrij else (190, 170, 110, 255)
    d.polygon([(415, grond - 252), (417, grond - 256), (419, grond - 252), (421, grond - 256), (423, grond - 252), (425, grond - 256),
               (427, grond - 252)], fill=kroon)
    # the cliff under it all and a soft haze over the top edges
    d.rectangle([0, grond, W, H], fill=(basis[0] - 20, basis[1] - 20, basis[2] - 16, 255))
    if vrij:
        # evening light on the tops (warm rims), no haze columns
        for x in (52, 100, 150, 200, 250, 300, 352, 402):
            d.arc([x - 11, grond - 110, x + 11, grond - 88], 200, 340, fill=(255, 200, 150, 255), width=2)
        d.line([(396, grond - 224), (446, grond - 224)], fill=(255, 200, 150, 255), width=2)
    # far away: the whole silhouette a little hazy
    return im.filter(ImageFilter.GaussianBlur(0.7))


# ------------------------------------------------------------------------------------------------ models
def _cube(tex, tint, cull=True, overlay=False):
    faces = {}
    for f in ("down", "up", "north", "south", "west", "east"):
        e = {"uv": [0, 0, 16, 16], "texture": tex, "tintindex": tint}
        if cull:
            e["cullface"] = f
        faces[f] = e
    return {"from": [0, 0, 0], "to": [16, 16, 16], "faces": faces}


def _kruis(tex, tint):
    return [{"from": [0.8, 0, 8], "to": [15.2, 16, 8], "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": 45, "rescale": True}, "shade": False,
             "faces": {"north": {"uv": [0, 0, 16, 16], "texture": tex, "tintindex": tint}, "south": {"uv": [0, 0, 16, 16], "texture": tex, "tintindex": tint}}},
            {"from": [8, 0, 0.8], "to": [8, 16, 15.2], "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": 45, "rescale": True}, "shade": False,
             "faces": {"west": {"uv": [0, 0, 16, 16], "texture": tex, "tintindex": tint}, "east": {"uv": [0, 0, 16, 16], "texture": tex, "tintindex": tint}}}]


def _gewas(tex, tint):
    els = []
    for (f, t, kant) in (([4, -1, 0], [4, 15, 16], ("west", "east")), ([12, -1, 0], [12, 15, 16], ("west", "east")),
                         ([0, -1, 4], [16, 15, 4], ("north", "south")), ([0, -1, 12], [16, 15, 12], ("north", "south"))):
        els.append({"from": f, "to": t, "shade": False,
                    "faces": {k: {"uv": [0, 0, 16, 16], "texture": tex, "tintindex": tint} for k in kant}})
    return els


def _tint(els, tint):
    for e in els:
        for f in e["faces"].values():
            f["tintindex"] = tint
    return els


# the vanilla stairs / slab elements (models/block/stairs.json, inner_stairs.json, outer_stairs.json, slab.json, slab_top.json)
_TRAP = {
    "s": [{"from": [0, 0, 0], "to": [16, 8, 16], "faces": {"down": {"uv": [0, 0, 16, 16], "texture": "#bottom", "cullface": "down"}, "up": {"uv": [0, 0, 16, 16], "texture": "#top"}, "north": {"uv": [0, 8, 16, 16], "texture": "#side", "cullface": "north"}, "south": {"uv": [0, 8, 16, 16], "texture": "#side", "cullface": "south"}, "west": {"uv": [0, 8, 16, 16], "texture": "#side", "cullface": "west"}, "east": {"uv": [0, 8, 16, 16], "texture": "#side", "cullface": "east"}}},
          {"from": [8, 8, 0], "to": [16, 16, 16], "faces": {"up": {"uv": [8, 0, 16, 16], "texture": "#top", "cullface": "up"}, "north": {"uv": [0, 0, 8, 8], "texture": "#side", "cullface": "north"}, "south": {"uv": [8, 0, 16, 8], "texture": "#side", "cullface": "south"}, "west": {"uv": [0, 0, 16, 8], "texture": "#side"}, "east": {"uv": [0, 0, 16, 8], "texture": "#side", "cullface": "east"}}}],
    "i": [{"from": [0, 0, 0], "to": [16, 8, 16], "faces": {"down": {"uv": [0, 0, 16, 16], "texture": "#bottom", "cullface": "down"}, "up": {"uv": [0, 0, 16, 16], "texture": "#top"}, "north": {"uv": [0, 8, 16, 16], "texture": "#side", "cullface": "north"}, "south": {"uv": [0, 8, 16, 16], "texture": "#side", "cullface": "south"}, "west": {"uv": [0, 8, 16, 16], "texture": "#side", "cullface": "west"}, "east": {"uv": [0, 8, 16, 16], "texture": "#side", "cullface": "east"}}},
          {"from": [8, 8, 0], "to": [16, 16, 16], "faces": {"up": {"uv": [8, 0, 16, 16], "texture": "#top", "cullface": "up"}, "north": {"uv": [0, 0, 8, 8], "texture": "#side", "cullface": "north"}, "south": {"uv": [8, 0, 16, 8], "texture": "#side", "cullface": "south"}, "west": {"uv": [0, 0, 16, 8], "texture": "#side"}, "east": {"uv": [0, 0, 16, 8], "texture": "#side", "cullface": "east"}}},
          {"from": [0, 8, 8], "to": [8, 16, 16], "faces": {"up": {"uv": [0, 8, 8, 16], "texture": "#top", "cullface": "up"}, "north": {"uv": [8, 0, 16, 8], "texture": "#side"}, "south": {"uv": [0, 0, 8, 8], "texture": "#side", "cullface": "south"}, "west": {"uv": [8, 0, 16, 8], "texture": "#side", "cullface": "west"}}}],
    "o": [{"from": [0, 0, 0], "to": [16, 8, 16], "faces": {"down": {"uv": [0, 0, 16, 16], "texture": "#bottom", "cullface": "down"}, "up": {"uv": [0, 0, 16, 16], "texture": "#top"}, "north": {"uv": [0, 8, 16, 16], "texture": "#side", "cullface": "north"}, "south": {"uv": [0, 8, 16, 16], "texture": "#side", "cullface": "south"}, "west": {"uv": [0, 8, 16, 16], "texture": "#side", "cullface": "west"}, "east": {"uv": [0, 8, 16, 16], "texture": "#side", "cullface": "east"}}},
          {"from": [8, 8, 8], "to": [16, 16, 16], "faces": {"up": {"uv": [8, 8, 16, 16], "texture": "#top", "cullface": "up"}, "north": {"uv": [0, 0, 8, 8], "texture": "#side"}, "south": {"uv": [8, 0, 16, 8], "texture": "#side", "cullface": "south"}, "west": {"uv": [8, 0, 16, 8], "texture": "#side"}, "east": {"uv": [0, 0, 8, 8], "texture": "#side", "cullface": "east"}}}],
    "onder": [{"from": [0, 0, 0], "to": [16, 8, 16], "faces": {"down": {"uv": [0, 0, 16, 16], "texture": "#bottom", "cullface": "down"}, "up": {"uv": [0, 0, 16, 16], "texture": "#top"}, "north": {"uv": [0, 8, 16, 16], "texture": "#side", "cullface": "north"}, "south": {"uv": [0, 8, 16, 16], "texture": "#side", "cullface": "south"}, "west": {"uv": [0, 8, 16, 16], "texture": "#side", "cullface": "west"}, "east": {"uv": [0, 8, 16, 16], "texture": "#side", "cullface": "east"}}}],
    "boven": [{"from": [0, 8, 0], "to": [16, 16, 16], "faces": {"down": {"uv": [0, 0, 16, 16], "texture": "#bottom"}, "up": {"uv": [0, 0, 16, 16], "texture": "#top", "cullface": "up"}, "north": {"uv": [0, 0, 16, 8], "texture": "#side", "cullface": "north"}, "south": {"uv": [0, 0, 16, 8], "texture": "#side", "cullface": "south"}, "west": {"uv": [0, 0, 16, 8], "texture": "#side", "cullface": "west"}, "east": {"uv": [0, 0, 16, 8], "texture": "#side", "cullface": "east"}}}],
}
# oak_stairs.json variants: model kind, x, y (uvlock on all turned ones)
_TRAP_VAR = {"facing=east,half=bottom,shape=inner_left": ["i", 0, 270], "facing=east,half=bottom,shape=inner_right": ["i", 0, 0], "facing=east,half=bottom,shape=outer_left": ["o", 0, 270], "facing=east,half=bottom,shape=outer_right": ["o", 0, 0], "facing=east,half=bottom,shape=straight": ["s", 0, 0], "facing=east,half=top,shape=inner_left": ["i", 180, 0], "facing=east,half=top,shape=inner_right": ["i", 180, 90], "facing=east,half=top,shape=outer_left": ["o", 180, 0], "facing=east,half=top,shape=outer_right": ["o", 180, 90], "facing=east,half=top,shape=straight": ["s", 180, 0], "facing=north,half=bottom,shape=inner_left": ["i", 0, 180], "facing=north,half=bottom,shape=inner_right": ["i", 0, 270], "facing=north,half=bottom,shape=outer_left": ["o", 0, 180], "facing=north,half=bottom,shape=outer_right": ["o", 0, 270], "facing=north,half=bottom,shape=straight": ["s", 0, 270], "facing=north,half=top,shape=inner_left": ["i", 180, 270], "facing=north,half=top,shape=inner_right": ["i", 180, 0], "facing=north,half=top,shape=outer_left": ["o", 180, 270], "facing=north,half=top,shape=outer_right": ["o", 180, 0], "facing=north,half=top,shape=straight": ["s", 180, 270], "facing=south,half=bottom,shape=inner_left": ["i", 0, 0], "facing=south,half=bottom,shape=inner_right": ["i", 0, 90], "facing=south,half=bottom,shape=outer_left": ["o", 0, 0], "facing=south,half=bottom,shape=outer_right": ["o", 0, 90], "facing=south,half=bottom,shape=straight": ["s", 0, 90], "facing=south,half=top,shape=inner_left": ["i", 180, 90], "facing=south,half=top,shape=inner_right": ["i", 180, 180], "facing=south,half=top,shape=outer_left": ["o", 180, 90], "facing=south,half=top,shape=outer_right": ["o", 180, 180], "facing=south,half=top,shape=straight": ["s", 180, 90], "facing=west,half=bottom,shape=inner_left": ["i", 0, 90], "facing=west,half=bottom,shape=inner_right": ["i", 0, 180], "facing=west,half=bottom,shape=outer_left": ["o", 0, 90], "facing=west,half=bottom,shape=outer_right": ["o", 0, 180], "facing=west,half=bottom,shape=straight": ["s", 0, 180], "facing=west,half=top,shape=inner_left": ["i", 180, 180], "facing=west,half=top,shape=inner_right": ["i", 180, 270], "facing=west,half=top,shape=outer_left": ["o", 180, 180], "facing=west,half=top,shape=outer_right": ["o", 180, 270], "facing=west,half=top,shape=straight": ["s", 180, 180]}

T = "guhs:block/vadsrijk/zone11/"
MB = "guhs:block/vadsrijk/zone11/"


def modellen():
    bs = os.path.join(A, "blockstates")
    md = os.path.join(A, "models", "block", "vadsrijk", "zone11")

    def model(naam, d):
        _json(os.path.join(md, naam + ".json"), d)

    def staat(blok, d):
        _json(os.path.join(bs, blok + ".json"), d)

    # grass: dirt sides (tint 1), grass top + side overlay (tint 0), flower specks on top (tint 2, cut out: gone while grey)
    gras = {"parent": "minecraft:block/block", "textures": {"particle": T + "aarde", "aarde": T + "aarde", "top": "minecraft:block/grass_block_top",
                                                            "overlay": "minecraft:block/grass_block_side_overlay", "spikkels": T + "bloemspikkels"},
            "elements": [
                {"from": [0, 0, 0], "to": [16, 16, 16], "faces": {
                    "down": {"uv": [0, 0, 16, 16], "texture": "#aarde", "cullface": "down", "tintindex": 1},
                    "up": {"uv": [0, 0, 16, 16], "texture": "#top", "cullface": "up", "tintindex": 0},
                    **{f: {"uv": [0, 0, 16, 16], "texture": "#aarde", "cullface": f, "tintindex": 1} for f in ("north", "south", "west", "east")}}},
                {"from": [0, 0, 0], "to": [16, 16, 16], "faces": {
                    f: {"uv": [0, 0, 16, 16], "texture": "#overlay", "cullface": f, "tintindex": 0} for f in ("north", "south", "west", "east")}},
                {"from": [0, 0, 0], "to": [16, 16, 16], "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#spikkels", "cullface": "up", "tintindex": 2}}},
            ]}
    model("gras", gras)
    staat("vr_zone11_gras", {"variants": {"": [{"model": MB + "gras"}, {"model": MB + "gras", "y": 90}, {"model": MB + "gras", "y": 180},
                                               {"model": MB + "gras", "y": 270}]}})
    model("aarde", {"parent": "minecraft:block/block", "textures": {"particle": T + "aarde", "a": T + "aarde"}, "elements": [_cube("#a", 0)]})
    staat("vr_zone11_aarde", {"variants": {"": [{"model": MB + "aarde"}, {"model": MB + "aarde", "y": 90}, {"model": MB + "aarde", "y": 180},
                                                {"model": MB + "aarde", "y": 270}]}})
    # leaves: bare twigs (0), leaves (1), blossom (2); no cull between neighbours (like fancy leaves)
    model("blad", {"parent": "minecraft:block/block", "ambientocclusion": True,
                   "textures": {"particle": T + "takken", "t": T + "takken", "b": "minecraft:block/oak_leaves", "o": T + "bloesem"},
                   "elements": [_cube("#t", 0), _cube("#b", 1), _cube("#o", 2)]})
    staat("vr_zone11_blad", {"variants": {"": [{"model": MB + "blad"}, {"model": MB + "blad", "y": 90}, {"model": MB + "blad", "x": 90}]}})
    # flowers: stem (0) + petals (1), one shape per vorm
    var = {}
    for v in range(4):
        model(f"bloem_{v}", {"ambientocclusion": False, "textures": {"particle": T + "bloem_steel", "s": T + "bloem_steel", "k": T + f"bloem_kop_{v}"},
                             "elements": _kruis("#s", 0) + _kruis("#k", 1)})
        var[f"vorm={v}"] = {"model": MB + f"bloem_{v}"}
    staat("vr_zone11_bloem", {"variants": var})
    # crops: stalks (0) + grain / heads (1)
    var = {}
    for v in range(4):
        model(f"gewas_{v}", {"ambientocclusion": False, "textures": {"particle": T + "gewas_steel", "s": T + "gewas_steel", "k": T + f"gewas_kop_{v}"},
                             "elements": _gewas("#s", 0) + _gewas("#k", 1)})
        var[f"vorm={v}"] = {"model": MB + f"gewas_{v}"}
    staat("vr_zone11_gewas", {"variants": var})
    # plaster
    model("verf", {"parent": "minecraft:block/block", "textures": {"particle": T + "pleister", "p": T + "pleister"}, "elements": [_cube("#p", 0)]})
    staat("vr_zone11_verf", {"variants": {"": {"model": MB + "verf"}}})
    # roof: stairs + slab, every face tint 0
    tx = {"particle": T + "dak", "bottom": T + "dak", "top": T + "dak", "side": T + "dak"}
    for k, naam in (("s", "dak"), ("i", "dak_binnen"), ("o", "dak_buiten")):
        model(naam, {"parent": "minecraft:block/block", "textures": tx, "elements": _tint(json.loads(json.dumps(_TRAP[k])), 0)})
    naam = {"s": "dak", "i": "dak_binnen", "o": "dak_buiten"}
    var = {}
    for sleutel, (k, x, y) in _TRAP_VAR.items():
        e = {"model": MB + naam[k]}
        if x:
            e["x"] = x
        if y:
            e["y"] = y
        if x or y:
            e["uvlock"] = True
        var[sleutel] = e
    staat("vr_zone11_dak", {"variants": var})
    model("dak_plaat", {"parent": "minecraft:block/block", "textures": tx, "elements": _tint(json.loads(json.dumps(_TRAP["onder"])), 0)})
    model("dak_plaat_boven", {"parent": "minecraft:block/block", "textures": tx, "elements": _tint(json.loads(json.dumps(_TRAP["boven"])), 0)})
    model("dak_vol", {"parent": "minecraft:block/block", "textures": {"particle": T + "dak", "p": T + "dak"}, "elements": [_cube("#p", 0)]})
    staat("vr_zone11_dak_plaat", {"variants": {"type=bottom": {"model": MB + "dak_plaat"}, "type=top": {"model": MB + "dak_plaat_boven"},
                                               "type=double": {"model": MB + "dak_vol"}}})
    # the Vadsleiding: metal (0) + blossom overlay (1)
    model("leiding", {"parent": "minecraft:block/block", "textures": {"particle": T + "leiding", "m": T + "leiding", "o": T + "leiding_bloesem"},
                      "elements": [_cube("#m", 0), _cube("#o", 1)]})
    staat("vr_zone11_leiding", {"variants": {"": [{"model": MB + "leiding"}, {"model": MB + "leiding", "y": 90}]}})
    # the decor anchor: invisible (RenderShape.INVISIBLE); a particle texture only
    model("decor", {"textures": {"particle": "minecraft:block/stone_bricks"}, "elements": []})
    staat("vr_zone11_decor", {"variants": {"": {"model": MB + "decor"}}})


def textures():
    _png(tex_aarde(), TB, "aarde.png")
    _png(tex_spikkels([(255, 150, 200), (255, 226, 80), (255, 255, 255), (190, 160, 255), (255, 120, 170)], 7, 3), TB, "bloemspikkels.png")
    _png(tex_takken(), TB, "takken.png")
    _png(tex_bloesem(), TB, "bloesem.png")
    _png(tex_bloem_steel(), TB, "bloem_steel.png")
    for v in range(4):
        _png(tex_bloem_kop(v), TB, f"bloem_kop_{v}.png")
        _png(tex_gewas_kop(v), TB, f"gewas_kop_{v}.png")
    _png(tex_gewas_steel(), TB, "gewas_steel.png")
    _png(tex_pleister(), TB, "pleister.png")
    _png(tex_dak(), TB, "dak.png")
    _png(tex_leiding(), TB, "leiding.png")
    _png(tex_spikkels([(255, 160, 205), (255, 205, 230), (255, 240, 246), (250, 130, 185)], 9, 5, blad=True), TB, "leiding_bloesem.png")
    _png(tex_poster_grauw(), TD, "poster_grauw.png")
    for i in range(3):
        _png(tex_poster_kind(i), TD, f"poster_kind_{i}.png")
    for n in range(1, 5):
        _png(tex_embleem(n), TD, f"embleem_{n}.png")
    _png(tex_gloed(), TD, "gloed.png")
    _png(tex_plank_welgenoeg(), TD, "plank_welgenoeg.png")
    _png(tex_lucht_sok(), TD, "lucht_sok.png")
    _png(tex_vlak(), TD, "vlak.png")
    _png(tex_burcht(False), TD, "lucht_burcht_grauw.png")
    _png(tex_burcht(True), TD, "lucht_burcht_vrij.png")
    _png(tex_oog(), TW, "lucht_oog.png")


def build(h):
    modellen()
    textures()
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
    print(f"vadsrijk_zone11_kleur: {len(h.lang_nl)} texts, assets written")


if __name__ == "__main__":
    _direct()
