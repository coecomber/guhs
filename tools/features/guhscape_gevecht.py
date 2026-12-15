"""
Guhscape (1.14) golf 3, slice gevecht (Java: feature/guhscape/gevecht, mob/; see guhscape/CONTRACT_GOLF3.md).

Writes (own pixel art, nothing from the old game):
  - item textures + models for every combat item (melee brons/ijzer/staal, armour, bows, arrows, darts, staves, robes, leather,
    bones, test food)                                                -> textures/item/gs_*.png, models/item, items/
  - the rat (GeckoLib: the pieppiepmuisje's model and animations, an own grey-brown texture) -> geckolib/.../gs_rat.*, textures/entity
  - interface: tab icon "gevecht", 27 prayer icons, 21 spell icons, 11 empty-slot silhouettes, the special attack orb
                                                                     -> textures/gui/guhscape/{tab,gevecht}
  - every text of the slice (Dutch; en_us gets the same Dutch, as the brief says)

Standalone (from the project root, writes the assets and nl_nl/en_us directly):
    PYTHONPATH=tools python tools/features/guhscape_gevecht.py
"""
import json
import math
import os
import shutil

from PIL import Image

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HIER))
A = os.path.join(ROOT, "src", "main", "resources", "assets", "guhs")
D = os.path.join(ROOT, "src", "main", "resources", "data", "guhs")
TI = os.path.join(A, "textures", "item")
TG = os.path.join(A, "textures", "gui", "guhscape")

OMLIJN = (40, 25, 18, 255)
ROZE = (244, 143, 177, 255)
ROZE_D = (206, 88, 136, 255)
HOUT = (126, 84, 46, 255)
HOUT_D = (86, 54, 28, 255)
HOUT_L = (170, 118, 66, 255)
WIT = (240, 236, 226, 255)

METAAL = {
    "brons": ((214, 150, 90, 255), (176, 112, 58, 255), (120, 72, 36, 255)),
    "ijzer": ((206, 206, 212, 255), (150, 150, 158, 255), (96, 96, 106, 255)),
    "staal": ((232, 240, 246, 255), (176, 190, 202, 255), (108, 122, 136, 255)),
}
METAAL_NAAM = {"brons": "Bronzen", "ijzer": "IJzeren", "staal": "Stalen"}


def _w(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


class Doek:
    """A 16x16 pixel canvas with a few drawing helpers and an automatic dark outline."""

    def __init__(self, n=16):
        self.n = n
        self.im = Image.new("RGBA", (n, n), (0, 0, 0, 0))

    def p(self, x, y, c):
        if 0 <= x < self.n and 0 <= y < self.n:
            self.im.putpixel((int(x), int(y)), c)

    def lijn(self, x0, y0, x1, y1, c, dik=1):
        n = max(abs(x1 - x0), abs(y1 - y0), 1)
        for i in range(n + 1):
            x = round(x0 + (x1 - x0) * i / n)
            y = round(y0 + (y1 - y0) * i / n)
            for dx in range(dik):
                for dy in range(dik):
                    self.p(x + dx - dik // 2, y + dy - dik // 2, c)

    def vak(self, x0, y0, x1, y1, c):
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                self.p(x, y, c)

    def cirkel(self, cx, cy, r, c, rand=None):
        for x in range(self.n):
            for y in range(self.n):
                d = math.hypot(x - cx, y - cy)
                if d <= r + 0.25:
                    self.p(x, y, rand if rand and d > r - 1 else c)

    def omlijn(self, kleur=OMLIJN):
        bron = self.im.copy()
        for x in range(self.n):
            for y in range(self.n):
                if bron.getpixel((x, y))[3] != 0:
                    continue
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    xx, yy = x + dx, y + dy
                    if 0 <= xx < self.n and 0 <= yy < self.n and bron.getpixel((xx, yy))[3] > 200:
                        self.im.putpixel((x, y), kleur)
                        break
        return self

    def bewaar(self, pad):
        os.makedirs(os.path.dirname(pad), exist_ok=True)
        self.im.save(pad)


# ---- melee and armour -------------------------------------------------------------------------------------------------------

def kling(d, x0, y0, x1, y1, m, dik=2):
    """A diagonal blade from the guard (x0, y0) to the tip (x1, y1): light edge, metal, dark back."""
    l, mm, dd = m
    d.lijn(x0, y0, x1, y1, mm, dik)
    d.lijn(x0 + 1, y0, x1, y1 - 1 if dik > 1 else y1, l)
    d.lijn(x0, y0 + 1, x1 - 1 if dik > 1 else x1, y1, dd)
    d.p(x1, y1, l)


def gevest(d, gx, gy, lengte=3):
    """Cross guard around (gx, gy) and a handle down-left with a pink pommel."""
    d.lijn(gx - 2, gy - 2 + 4, gx + 2, gy + 2 - 4, HOUT_D)
    d.lijn(gx - 2, gy + 2, gx + 2, gy - 2, (140, 100, 60, 255))
    d.lijn(gx - 1, gy + 1, gx - lengte, gy + lengte, HOUT, 2)
    d.p(gx - lengte - 1, gy + lengte + 1, ROZE)


def wapen_tex(soort, metaal):
    m = METAAL[metaal]
    d = Doek()
    if soort == "dolk":
        kling(d, 7, 9, 12, 4, m, 2)
        gevest(d, 6, 10, 2)
    elif soort == "zwaard":
        kling(d, 6, 10, 13, 3, m, 2)
        gevest(d, 5, 11, 3)
    elif soort == "langzwaard":
        kling(d, 5, 11, 14, 2, m, 3)
        gevest(d, 4, 12, 3)
    elif soort == "strijdbijl":
        d.lijn(2, 14, 11, 5, HOUT, 2)
        l, mm, dd = m
        for i, (a, b) in enumerate(((7, 2), (6, 2), (6, 3), (6, 4), (7, 4), (8, 5), (9, 6))):
            pass
        pts = [(9, 2), (12, 1), (14, 3), (15, 6), (13, 7), (11, 6), (10, 4)]
        for x in range(16):
            for y in range(16):
                if _in_poly(x + 0.5, y + 0.5, pts):
                    d.p(x, y, mm)
        d.lijn(12, 1, 15, 5, l)
        d.lijn(10, 4, 12, 7, dd)
        d.p(2, 14, ROZE)
    elif soort == "knots":
        d.lijn(2, 14, 9, 7, HOUT, 2)
        l, mm, dd = m
        d.cirkel(11, 5, 3, mm)
        d.p(10, 4, l)
        d.p(11, 3, l)
        for sx, sy in ((11, 1), (15, 5), (11, 9), (7, 5), (14, 2), (14, 8)):
            d.p(sx, sy, dd)
        d.p(2, 14, ROZE)
    elif soort == "speer":
        d.lijn(1, 15, 10, 6, HOUT, 1)
        d.lijn(2, 15, 10, 7, HOUT_D, 1)
        l, mm, dd = m
        for x in range(16):
            for y in range(16):
                if _in_poly(x + 0.5, y + 0.5, [(9, 6), (11, 4), (15, 1), (12, 5), (10, 8)]):
                    d.p(x, y, mm)
        d.lijn(11, 4, 15, 1, l)
        d.p(9, 8, ROZE)
        d.p(8, 8, ROZE)
    return d.omlijn()


def _in_poly(x, y, pts):
    binnen = False
    j = len(pts) - 1
    for i in range(len(pts)):
        xi, yi = pts[i]
        xj, yj = pts[j]
        if (yi > y) != (yj > y) and x < (xj - xi) * (y - yi) / (yj - yi + 1e-9) + xi:
            binnen = not binnen
        j = i
    return binnen


def pantser_tex(soort, metaal):
    l, mm, dd = METAAL[metaal]
    d = Doek()
    if soort == "helm":
        d.cirkel(7.5, 8.5, 5.5, mm)
        d.vak(2, 9, 13, 12, mm)
        d.vak(4, 9, 11, 10, dd)
        d.lijn(7, 3, 7, 12, l)
        d.p(4, 4, ROZE)
        d.p(11, 4, ROZE)
        d.p(3, 3, ROZE)
        d.p(12, 3, ROZE)
    elif soort == "borstplaat":
        d.vak(3, 3, 12, 13, mm)
        d.vak(1, 3, 3, 7, mm)
        d.vak(12, 3, 14, 7, mm)
        d.vak(6, 2, 9, 3, (0, 0, 0, 0))
        d.lijn(7, 4, 7, 12, l)
        d.lijn(4, 9, 11, 9, dd)
        d.p(8, 5, ROZE)
    elif soort == "beenplaten":
        d.vak(3, 2, 12, 5, mm)
        d.vak(3, 6, 6, 14, mm)
        d.vak(9, 6, 12, 14, mm)
        d.lijn(4, 3, 11, 3, l)
        d.lijn(4, 7, 4, 13, l)
        d.lijn(10, 7, 10, 13, l)
        d.p(7, 4, ROZE)
    elif soort == "vierkant_schild":
        d.vak(2, 2, 13, 13, mm)
        d.vak(3, 3, 12, 3, l)
        d.vak(3, 3, 3, 12, l)
        d.vak(12, 4, 12, 12, dd)
        d.vak(4, 12, 12, 12, dd)
        d.cirkel(7.5, 8, 2, ROZE)
        d.p(5, 5, ROZE)
        d.p(10, 5, ROZE)
    return d.omlijn()


# ---- ranged -----------------------------------------------------------------------------------------------------------------

def boog_tex(hout, lang):
    h = (170, 118, 66, 255) if hout == "gewoon" else (122, 82, 44, 255)
    hd = (110, 74, 38, 255) if hout == "gewoon" else (78, 50, 26, 255)
    d = Doek()
    r = 9 if lang else 7
    for i in range(40):
        a = math.radians(-135 + 90 * i / 39)
        x = 13 - r * math.cos(a + math.pi / 4) * 1.0
        y = 13 - r * math.sin(a + math.pi / 4) * 1.0
    # an arc from bottom-left to top-right, bulging to the top-left
    pts = []
    for i in range(41):
        t = i / 40
        x = 2 + 12 * t
        y = 14 - 12 * t
        bol = math.sin(t * math.pi) * (4 if lang else 3)
        pts.append((x - bol * 0.7, y - bol * 0.7))
    for i in range(len(pts) - 1):
        d.lijn(round(pts[i][0]), round(pts[i][1]), round(pts[i + 1][0]), round(pts[i + 1][1]), h)
    d.lijn(3, 13, 13, 3, (230, 226, 210, 255))
    d.p(round(pts[20][0]), round(pts[20][1]), ROZE)
    d.p(round(pts[20][0]) + 1, round(pts[20][1]), hd)
    return d.omlijn()


def pijl_tex(metaal, werp=False):
    l, mm, dd = METAAL[metaal]
    d = Doek()
    if werp:
        d.lijn(5, 10, 10, 5, HOUT_L)
        for x in range(16):
            for y in range(16):
                if _in_poly(x + 0.5, y + 0.5, [(9, 5), (13, 2), (10, 6)]):
                    d.p(x, y, mm)
        d.p(12, 3, l)
        d.p(4, 11, ROZE)
        d.p(3, 11, ROZE)
        d.p(4, 12, ROZE)
    else:
        for off in (0, 3):
            d.lijn(2 + off, 13 - off, 11 + off, 4 - off, HOUT_L)
            d.p(12 + off, 3 - off, mm)
            d.p(13 + off, 2 - off, l)
            d.p(11 + off, 3 - off, dd)
            d.p(2 + off, 14 - off, WIT)
            d.p(1 + off, 13 - off, WIT)
            d.p(3 + off, 14 - off, ROZE)
    return d.omlijn()


def leer_tex(soort):
    c, cd, cl = (150, 98, 54, 255), (104, 64, 32, 255), (190, 136, 84, 255)
    d = Doek()
    if soort == "kap":
        d.cirkel(7.5, 8, 5.5, c)
        d.vak(4, 9, 11, 13, (0, 0, 0, 0))
        d.vak(5, 8, 10, 12, cd)
        d.lijn(5, 4, 9, 3, cl)
    elif soort == "lijfje":
        d.vak(3, 3, 12, 13, c)
        d.vak(1, 3, 3, 8, c)
        d.vak(12, 3, 14, 8, c)
        d.vak(6, 2, 9, 4, (0, 0, 0, 0))
        d.lijn(7, 5, 7, 12, cd)
        d.lijn(4, 4, 4, 12, cl)
        d.p(8, 7, ROZE)
    elif soort == "broek":
        d.vak(3, 2, 12, 5, c)
        d.vak(3, 6, 6, 14, c)
        d.vak(9, 6, 12, 14, c)
        d.lijn(3, 2, 12, 2, cd)
        d.lijn(4, 6, 4, 13, cl)
    elif soort == "handschoenen":
        d.vak(3, 5, 7, 12, c)
        d.vak(9, 4, 13, 11, c)
        d.vak(3, 11, 7, 12, cd)
        d.vak(9, 10, 13, 11, cd)
        d.p(2, 7, c)
        d.p(14, 6, c)
    elif soort == "laarsjes":
        d.vak(2, 4, 5, 12, c)
        d.vak(2, 11, 7, 13, c)
        d.vak(9, 4, 12, 12, c)
        d.vak(9, 11, 14, 13, c)
        d.lijn(2, 13, 7, 13, cd)
        d.lijn(9, 13, 14, 13, cd)
    return d.omlijn()


# ---- magic ------------------------------------------------------------------------------------------------------------------

ELEMENT = {
    "": ((200, 160, 200, 255), (150, 110, 150, 255)),
    "zucht": ((236, 244, 255, 255), (170, 196, 222, 255)),
    "plens": ((90, 160, 240, 255), (40, 100, 190, 255)),
    "kruimel": ((150, 190, 90, 255), (110, 82, 50, 255)),
    "vonk": ((255, 150, 60, 255), (210, 60, 30, 255)),
}


def staf_tex(element):
    a, b = ELEMENT[element]
    d = Doek()
    d.lijn(2, 14, 11, 5, HOUT, 1)
    d.lijn(3, 14, 11, 6, HOUT_D, 1)
    d.cirkel(12, 4, 2.2, a, b)
    d.p(11, 3, WIT)
    d.p(1, 15, ROZE)
    return d.omlijn()


def gewaad_tex(soort):
    c, cd, cl = (70, 92, 176, 255), (44, 60, 124, 255), (110, 136, 214, 255)
    d = Doek()
    if soort == "muts":
        for y in range(3, 13):
            w = (y - 2) * 0.6
            d.vak(round(7.5 - w), y, round(7.5 + w), y, c)
        d.vak(2, 11, 13, 13, cd)
        d.p(7, 2, ROZE)
        d.p(8, 2, ROZE)
        d.lijn(6, 5, 5, 10, cl)
    elif soort == "lijf":
        d.vak(4, 2, 11, 14, c)
        d.vak(1, 3, 4, 10, c)
        d.vak(11, 3, 14, 10, c)
        d.vak(6, 2, 9, 3, (0, 0, 0, 0))
        d.lijn(7, 4, 7, 14, ROZE)
        d.lijn(5, 4, 5, 13, cl)
    elif soort == "rok":
        for y in range(3, 15):
            w = 3 + (y - 3) * 0.45
            d.vak(round(7.5 - w), y, round(7.5 + w), y, c)
        d.lijn(3, 14, 12, 14, ROZE)
        d.lijn(5, 3, 10, 3, cd)
    return d.omlijn()


# ---- bones and food ---------------------------------------------------------------------------------------------------------

def bot_tex(soort):
    c = (236, 230, 210, 255) if soort != "rattenbotten" else (200, 194, 176, 255)
    dk = (180, 170, 150, 255)
    d = Doek()
    lengte = {"botten": (4, 11, 11, 4), "rattenbotten": (5, 10, 10, 5), "grote_botten": (3, 12, 12, 3)}[soort]
    x0, y0, x1, y1 = lengte
    d.lijn(x0, y0, x1, y1, c, 2)
    knob = 1.6 if soort != "grote_botten" else 2.0
    for cx, cy in ((x0 - 1, y0 - 1), (x0 + 1, y0 + 1), (x1 - 1, y1 - 1), (x1 + 1, y1 + 1)):
        d.cirkel(cx, cy, knob, c)
    d.lijn(x0 + 1, y0, x1, y1 + 1, dk)
    return d.omlijn()


def eten_tex(soort):
    d = Doek()
    if soort == "proefbrood":
        d.cirkel(7.5, 8.5, 5.5, (206, 150, 80, 255))
        d.vak(2, 9, 13, 12, (206, 150, 80, 255))
        d.lijn(4, 6, 6, 4, (240, 196, 120, 255))
        d.lijn(7, 6, 9, 4, (240, 196, 120, 255))
        d.lijn(10, 6, 12, 4, (240, 196, 120, 255))
        d.vak(3, 12, 12, 12, (150, 98, 46, 255))
    else:
        d.cirkel(7.5, 7.5, 5.5, (214, 164, 96, 255))
        d.cirkel(7.5, 7.0, 3.5, ROZE)
        for x, y in ((6, 6), (9, 7), (7, 9), (5, 8)):
            d.p(x, y, WIT)
    return d.omlijn()


# ---- interface --------------------------------------------------------------------------------------------------------------

TIER = [(205, 140, 80, 255), (205, 210, 220, 255), (240, 200, 70, 255)]


def ui_icoon(tekenaar):
    d = Doek()
    tekenaar(d)
    return d.omlijn()


def schildje(d, c, rand=None):
    for x in range(16):
        for y in range(16):
            if _in_poly(x + 0.5, y + 0.5, [(3, 2), (13, 2), (13, 8), (8, 14), (3, 8)]):
                d.p(x, y, c)
    if rand:
        d.lijn(3, 2, 13, 2, rand)


def zwaardje(d, c, x0=4, y0=12, x1=12, y1=4):
    d.lijn(x0, y0, x1, y1, c, 2)
    d.lijn(x0 - 1, y0 - 3, x0 + 3, y0 + 1, HOUT_D)
    d.p(x0 - 2, y0 + 2, HOUT)


def pootje(d, c):
    d.cirkel(8, 10, 3, c)
    for cx, cy in ((4, 5), (7, 3.5), (10, 3.5), (13, 5)):
        d.cirkel(cx, cy, 1.3, c)


def pijltje(d, c):
    d.lijn(3, 13, 12, 4, c, 1)
    d.lijn(12, 4, 9, 4, c)
    d.lijn(12, 4, 12, 7, c)
    d.p(3, 13, WIT)
    d.p(2, 12, WIT)


def ster(d, c, cx=8, cy=8, r=6):
    pts = []
    for i in range(10):
        a = -math.pi / 2 + i * math.pi / 5
        rr = r if i % 2 == 0 else r * 0.45
        pts.append((cx + rr * math.cos(a), cy + rr * math.sin(a)))
    for x in range(16):
        for y in range(16):
            if _in_poly(x + 0.5, y + 0.5, pts):
                d.p(x, y, c)


def bel(d, c):
    d.cirkel(7.5, 7.5, 7, (200, 230, 255, 90), (140, 200, 255, 255))


def hartje(d, c):
    d.cirkel(5.5, 6, 3, c)
    d.cirkel(10.5, 6, 3, c)
    for x in range(16):
        for y in range(16):
            if _in_poly(x + 0.5, y + 0.5, [(2.5, 7), (13.5, 7), (8, 14)]):
                d.p(x, y, c)


GEBEDEN = [
    # id, name, level, effect text, icon
    ("dikke_vacht", "Dikke Vacht", 1, "+5% Verdediging", lambda d: schildje(d, TIER[0])),
    ("knabbelkracht", "Knabbelkracht", 4, "+5% Kracht", lambda d: pootje(d, TIER[0])),
    ("scherp_snorretje", "Scherp Snorretje", 7, "+5% Aanvallen", lambda d: zwaardje(d, TIER[0])),
    ("arendsoogje", "Arendsoogje", 8, "+5% Boogschieten (trefkans en schade)", lambda d: pijltje(d, TIER[0])),
    ("mompeltje", "Mompeltje", 9, "+5% Magie (trefkans en verdediging)", lambda d: ster(d, TIER[0])),
    ("stenen_vacht", "Stenen Vacht", 10, "+10% Verdediging", lambda d: schildje(d, TIER[1])),
    ("oerknabbel", "Oerknabbel", 13, "+10% Kracht", lambda d: pootje(d, TIER[1])),
    ("vlugge_pootjes", "Vlugge Pootjes", 16, "+10% Aanvallen", lambda d: zwaardje(d, TIER[1])),
    ("snel_herstel", "Snel Herstel", 19, "Verlaagde en verhoogde skills komen 2x zo snel terug", lambda d: (d.cirkel(7.5, 7.5, 5.5, (0, 0, 0, 0), (90, 200, 110, 255)), d.lijn(11, 3, 13, 5, (90, 200, 110, 255)))),
    ("snelle_genezing", "Snelle Genezing", 22, "Levenspunten komen 2x zo snel terug", lambda d: hartje(d, (214, 58, 82, 255))),
    ("hou_vast", "Hou Vast", 25, "Je duurste item blijft bij je als je flauwvalt", lambda d: (d.vak(4, 7, 11, 13, TIER[2]), d.cirkel(7.5, 6, 3, (0, 0, 0, 0), TIER[1]))),
    ("haviksblik", "Haviksblik", 26, "+10% Boogschieten (trefkans en schade)", lambda d: pijltje(d, TIER[1])),
    ("diep_gemompel", "Diep Gemompel", 27, "+10% Magie (trefkans en verdediging)", lambda d: ster(d, TIER[1])),
    ("ijzeren_vacht", "IJzeren Vacht", 28, "+15% Verdediging", lambda d: schildje(d, TIER[2])),
    ("reuzenknabbel", "Reuzenknabbel", 31, "+15% Kracht", lambda d: pootje(d, TIER[2])),
    ("bliksempootjes", "Bliksempootjes", 34, "+15% Aanvallen", lambda d: zwaardje(d, TIER[2])),
    ("scherm_toverij", "Scherm tegen Toverij", 37, "Toverij van monsters doet 0 schade", lambda d: (bel(d, None), ster(d, (170, 90, 230, 255), r=4))),
    ("scherm_pijlen", "Scherm tegen Pijlen", 40, "Pijlen en stenen van monsters doen 0 schade", lambda d: (bel(d, None), d.lijn(4, 11, 11, 4, (120, 200, 90, 255)), d.lijn(11, 4, 9, 4, (120, 200, 90, 255)), d.lijn(11, 4, 11, 6, (120, 200, 90, 255)))),
    ("scherm_klappen", "Scherm tegen Klappen", 43, "Klappen, beten en steken van monsters doen 0 schade", lambda d: (bel(d, None), d.lijn(4, 11, 11, 4, (220, 70, 70, 255), 2))),
    ("valkenblik", "Valkenblik", 44, "+15% Boogschieten (trefkans en schade)", lambda d: pijltje(d, TIER[2])),
    ("oeroud_gemompel", "Oeroud Gemompel", 45, "+15% Magie (trefkans en verdediging)", lambda d: ster(d, TIER[2])),
    ("laatste_pruttel", "Laatste Pruttel", 46, "Val je flauw, dan pruttelt het rondom: schade tot 25% van je Gebed-level", lambda d: (d.cirkel(5, 9, 2.5, (120, 200, 90, 255)), d.cirkel(10, 6, 3, (120, 200, 90, 255)), d.cirkel(11, 12, 1.5, (120, 200, 90, 255)))),
    ("opkikker", "Opkikker", 49, "Onder 10% Levenspunten: je geneest 25% van je Gebed-level, je gebed gaat op 0", lambda d: (hartje(d, ROZE), d.lijn(8, 5, 8, 11, WIT), d.lijn(5, 8, 11, 8, WIT))),
    ("ridderhart", "Ridderhart", 60, "Aanvallen +15%, Kracht +18%, Verdediging +20%", lambda d: (schildje(d, TIER[2]), zwaardje(d, (240, 240, 250, 255), 5, 11, 11, 5))),
    ("vadsheiligheid", "Vadsheiligheid", 70, "Aanvallen +20%, Kracht +23%, Verdediging +25%", lambda d: (d.cirkel(8, 9, 4.5, ROZE), d.cirkel(8, 3, 3, (0, 0, 0, 0), TIER[2]), d.p(6, 8, OMLIJN), d.p(10, 8, OMLIJN), d.p(4, 5, ROZE), d.p(12, 5, ROZE))),
    ("scherpschuttershart", "Scherpschuttershart", 74, "Boogschieten: trefkans +20%, schade +23%, Verdediging +25%", lambda d: (hartje(d, TIER[2]), pijltje(d, WIT))),
    ("wijsheid_hertog", "Wijsheid van de Hertog", 77, "Magie: trefkans +25%, Verdediging +25%", lambda d: (d.vak(3, 8, 12, 12, TIER[2]), d.p(3, 6, TIER[2]), d.p(3, 7, TIER[2]), d.p(7, 5, TIER[2]), d.p(8, 5, TIER[2]), d.p(7, 6, TIER[2]), d.p(8, 6, TIER[2]), d.p(7, 7, TIER[2]), d.p(8, 7, TIER[2]), d.p(12, 6, TIER[2]), d.p(12, 7, TIER[2]), d.p(7, 10, ROZE), d.p(8, 10, ROZE))),
]

SPREUKEN = [
    # id, name
    ("thuisknabbel", "Thuisknabbel"), ("zuchtprik", "Zuchtprik"), ("verzwakken", "Verzwakken"), ("plensprik", "Plensprik"),
    ("kruimelprik", "Kruimelprik"), ("vonkprik", "Vonkprik"), ("zuchtklap", "Zuchtklap"), ("teleport_knabbelstede", "Teleport naar Knabbelstede"),
    ("plensklap", "Plensklap"), ("kruimelklap", "Kruimelklap"), ("vonkklap", "Vonkklap"), ("zuchtbui", "Zuchtbui"), ("plensbui", "Plensbui"),
    ("kluwen", "Kluwen"), ("kruimelbui", "Kruimelbui"), ("vonkbui", "Vonkbui"), ("zuchtstorm", "Zuchtstorm"), ("plensstorm", "Plensstorm"),
    ("kruimelstorm", "Kruimelstorm"), ("vonkstorm", "Vonkstorm"), ("grote_kluwen", "Grote kluwen"),
]


def spreuk_icoon(sid):
    d = Doek()
    for e in ("zucht", "plens", "kruimel", "vonk"):
        if sid.startswith(e):
            a, b = ELEMENT[e]
            tier = 0 if sid.endswith("prik") else 1 if sid.endswith("klap") else 2 if sid.endswith("bui") else 3
            r = [3, 4, 5, 6][tier]
            d.cirkel(7.5, 7.5, r, a, b)
            if tier >= 2:
                for i in range(8):
                    ang = i * math.pi / 4
                    d.p(round(7.5 + (r + 1.5) * math.cos(ang)), round(7.5 + (r + 1.5) * math.sin(ang)), a)
            if tier == 3:
                d.lijn(5, 7, 10, 8, WIT)
            d.p(6, 6, WIT)
            return d.omlijn()
    if sid == "thuisknabbel":
        d.vak(4, 8, 11, 13, (170, 118, 66, 255))
        for y in range(3, 8):
            w = y - 2
            d.vak(7 - w, y, 8 + w, y, ROZE_D)
        d.vak(7, 10, 8, 13, HOUT_D)
        d.p(4, 2, ROZE)
        d.p(11, 2, ROZE)
    elif sid == "teleport_knabbelstede":
        d.cirkel(7.5, 7.5, 6, (0, 0, 0, 0), ROZE)
        d.cirkel(7.5, 7.5, 3.5, (0, 0, 0, 0), (200, 140, 255, 255))
        d.p(7, 7, WIT)
        d.p(8, 8, WIT)
    elif sid == "verzwakken":
        c = (150, 90, 200, 255)
        d.lijn(8, 2, 8, 11, c, 2)
        d.lijn(4, 8, 8, 13, c, 2)
        d.lijn(12, 8, 8, 13, c, 2)
    elif sid in ("kluwen", "grote_kluwen"):
        c = (90, 180, 70, 255)
        d.cirkel(7.5, 7.5, 5 if sid == "kluwen" else 6, (0, 0, 0, 0), c)
        d.lijn(3, 4, 12, 11, c)
        d.lijn(3, 11, 12, 4, c)
        if sid == "grote_kluwen":
            d.cirkel(7.5, 7.5, 2, (60, 130, 50, 255))
    return d.omlijn()


VAKKEN = ["hoofd", "cape", "hals", "munitie", "wapen", "lijf", "schild", "benen", "handen", "voeten", "ring"]


def vak_icoon(v):
    c = (200, 190, 170, 70)
    d = Doek()
    if v == "hoofd":
        d.cirkel(7.5, 8.5, 5, c)
        d.vak(3, 9, 12, 12, c)
    elif v == "cape":
        for y in range(3, 14):
            w = 2 + (y - 3) * 0.45
            d.vak(round(7.5 - w), y, round(7.5 + w), y, c)
    elif v == "hals":
        d.cirkel(7.5, 6, 4.5, (0, 0, 0, 0), c)
        d.cirkel(7.5, 11.5, 2, c)
    elif v == "munitie":
        for off in (0, 3, 6):
            d.lijn(2 + off, 13, 2 + off, 3, c)
            d.p(1 + off, 3, c)
            d.p(3 + off, 3, c)
    elif v == "wapen":
        d.lijn(4, 12, 12, 4, c, 2)
        d.lijn(3, 9, 7, 13, c)
    elif v == "lijf":
        d.vak(3, 3, 12, 13, c)
        d.vak(1, 3, 3, 7, c)
        d.vak(12, 3, 14, 7, c)
    elif v == "schild":
        schildje(d, c)
    elif v == "benen":
        d.vak(3, 2, 12, 5, c)
        d.vak(3, 6, 6, 14, c)
        d.vak(9, 6, 12, 14, c)
    elif v == "handen":
        d.vak(4, 4, 11, 12, c)
        d.vak(2, 6, 3, 9, c)
    elif v == "voeten":
        d.vak(3, 4, 6, 12, c)
        d.vak(3, 11, 8, 13, c)
        d.vak(9, 4, 12, 12, c)
        d.vak(9, 11, 14, 13, c)
    elif v == "ring":
        d.cirkel(7.5, 8.5, 4.5, (0, 0, 0, 0), c)
        d.cirkel(7.5, 3.5, 1.5, c)
    return d


def orb_vulling(kleur, donker):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            t = y / 15
            c = tuple(round(kleur[i] * (1 - t) + donker[i] * t) for i in range(3)) + (255,)
            im.putpixel((x, y), c)
    return im


# ---- texts ------------------------------------------------------------------------------------------------------------------

G = "gui.guhs.guhscape.gevecht."
STIJLEN = {"pootje": "Pootje", "trap": "Trap", "afweren": "Afweren", "prikken": "Prikken", "uitval": "Uitval", "hakken": "Hakken",
           "kappen": "Kappen", "beuken": "Beuken", "rammen": "Rammen", "zwiepen": "Zwiepen", "precies": "Precies", "snel": "Snel",
           "langeafstand": "Ver weg", "spreuk": "Spreuk", "spreuk_verdedigend": "Spreuk (verd.)"}
STIJLSOORTEN = {"precies": "Precies", "agressief": "Agressief", "verdedigend": "Verdedigend", "gecontroleerd": "Gecontroleerd",
                "snel": "Snel", "langeafstand": "Langeafstand", "spreuk": "Autocast", "spreuk_verdedigend": "Verdedigend"}
WAPENSOORTEN = {"onbewapend": "Onbewapend", "dolk": "Dolk", "zwaard": "Zwaard", "langzwaard": "Langzwaard", "strijdbijl": "Strijdbijl",
                "knots": "Knots", "speer": "Speer", "kortboog": "Kortboog", "langboog": "Langboog", "werppijltje": "Werppijltjes", "staf": "Staf"}
RUNEN = {"zucht": "Zucht", "plens": "Plens", "kruimel": "Kruimel", "vonk": "Vonk", "pruttel": "Pruttel", "ster": "Ster", "groei": "Groei",
         "reis": "Reis", "nacht": "Nacht", "hart": "Hart", "vads": "Vads"}


def teksten():
    t = {
        "guhscape.tab.gevecht": "Gevecht",
        "guhscape.actie.drink": "Drink",
        "guhscape.actie.hanteer": "Hanteer",
        "guhscape.actie.draag": "Draag",
        # monsters
        "entity.guhs.gs_rat": "Rat",
        "entity.guhs.gs_reuzenspin": "Reuzenspin",
        "entity.guhs.gs_wolf": "Wolf",
        "entity.guhs.gs_distelkobold": "Distelkobold",
        G + "onderzoek.rat": "Een brutale rat met een kale staart. Hij kijkt naar je botjes.",
        G + "onderzoek.reuzenspin": "Acht pootjes en geen enkel goed idee. Snel, maar pijlen vindt hij maar niks.",
        G + "onderzoek.wolf": "Een grauwende wolf. Lief zijn is niet zijn ding. Pijlen ook niet.",
        G + "onderzoek.distelkobold": "Een prikkelig kereltje dat met distelpluis tovert. Van dichtbij is hij een stuk minder stoer.",
        # combat messages
        G + "niet_aanvalbaar": "Dat kun je nu niet aanvallen.",
        G + "iemand_anders": "Iemand anders vecht al met dit monster.",
        G + "eis": "Je hebt level %1$s %2$s nodig om dit te dragen.",
        G + "geen_ruimte": "Je hebt niet genoeg ruimte in je inventaris.",
        G + "eet": "Je eet de %s.",
        G + "eet_heelt": "Je eet de %s. Njam, dat doet goed!",
        G + "drink": "Je drinkt een slokje %s.",
        G + "geen_pijlen": "Je hebt geen pijlen in je munitievak, vads.",
        G + "geen_werppijltjes": "Je werppijltjes zijn op.",
        G + "pijl_te_sterk": "Die pijlen zijn te zwaar voor deze boog.",
        G + "spreuk_te_laag": "Je hebt Magie-level %2$s nodig voor %1$s.",
        G + "geen_runen": "Je hebt niet genoeg runen voor %1$s.",
        G + "geen_staf": "Je hebt een staf nodig om automatisch te toveren.",
        G + "kies_autocast": "Kies eerst een spreuk voor je staf: rechtsklik in het spreukenboek > Autocast.",
        G + "vast": "Je monster zit muurvast!",
        G + "thuis_wacht": "Je moet nog %s minuten wachten voor je weer thuis kunt knabbelen.",
        G + "teleport_begin": "Je mompelt %s...",
        G + "opkikker": "Opkikker! Je voelt je ineens een stuk beter. Je gebed is op.",
        G + "gebed_te_laag": "Je hebt Gebed-level %2$s nodig voor %1$s.",
        G + "gebed_verd_te_laag": "Voor %1$s heb je ook een flinke Verdediging nodig.",
        G + "gebed_boek": "Je kent %1$s nog niet. Er bestaat een boekje over...",
        G + "gebed_leeg": "Je hebt geen gebedspunten meer. Ga naar een altaar.",
        G + "gebed_op": "Je gebed is op.",
        G + "snel_leeg": "Je hebt nog geen snelgebeden gekozen (rechtsklik op het gebedsbolletje).",
        G + "spec_geen": "Dit wapen heeft geen speciale aanval.",
        G + "spec_te_weinig": "Je hebt niet genoeg energie voor de speciale aanval.",
        G + "spec_bijlbrul": "BRUL! Je Kracht is nu %1$s (van %2$s).",
        # tabs
        G + "uittrekken": "Uittrekken",
        G + "uittrekken_tip": "Klik om uit te trekken",
        G + "snelheid": "Snelheid: %1$s ticks (%2$s s)",
        G + "bonussen_knop": "Bonussen bekijken",
        G + "bonussen": "Uitrustingsbonussen",
        G + "terug": "Terug",
        G + "bonus.aanval": "Aanval",
        G + "bonus.verdediging": "Verdediging",
        G + "bonus.overig": "Overig",
        G + "bonus.steek": "Steek",
        G + "bonus.hak": "Hak",
        G + "bonus.plet": "Plet",
        G + "bonus.magie": "Magie",
        G + "bonus.afstand": "Afstand",
        G + "bonus.kracht": "Kracht",
        G + "bonus.afstandskracht": "Afstandskracht",
        G + "bonus.magieschade": "Magieschade",
        G + "bonus.gebed": "Gebed",
        G + "onbewapend": "Onbewapend",
        G + "ticks": "%s ticks",
        G + "cb": "Level %s",
        G + "terugslaan_aan": "Automatisch terugslaan: aan",
        G + "terugslaan_uit": "Automatisch terugslaan: uit",
        G + "specbalk": "Speciale aanval: %s%%",
        G + "specbalk_geen": "Speciale aanval: -",
        G + "spec": "Speciale aanval",
        G + "spec_geen_wapen": "Je wapen heeft geen speciale aanval.",
        G + "spec_orb": "%1$s%% energie: %2$s. Klik om aan te zetten.",
        G + "spec.dubbele_prik": "Dubbele Prik",
        G + "spec.vahoegzwaai": "Vahoegzwaai",
        G + "spec.bijlbrul": "Bijlbrul",
        G + "spec.dubbelschot": "Dubbelschot",
        G + "spec.dubbele_prik.uitleg": "Dubbele Prik (25%): twee snelle prikken, elk 15% preciezer en harder.",
        G + "spec.vahoegzwaai.uitleg": "Vahoegzwaai (25%): een enorme zwaai die 25% harder raakt.",
        G + "spec.bijlbrul.uitleg": "Bijlbrul (100%, meteen): -10% Aanvallen, Verdediging, Boog en Magie; Kracht +10 en meer.",
        G + "spec.dubbelschot.uitleg": "Dubbelschot (55%): twee pijlen tegelijk, iets minder precies.",
        G + "autocast": "Autocast: %s",
        G + "autocast_geen": "geen",
        G + "type.steek": "Steken",
        G + "type.hak": "Hakken",
        G + "type.plet": "Pletten",
        G + "type.boog": "Afstand",
        G + "type.magie": "Magie",
        G + "type.onweerbaar": "Onweerbaar",
        G + "xp.precies": "XP: Aanvallen (+3 onzichtbaar Aanvallen)",
        G + "xp.precies_boog": "XP: Boogschieten (+3 onzichtbaar Boogschieten)",
        G + "xp.agressief": "XP: Kracht (+3 onzichtbaar Kracht)",
        G + "xp.verdedigend": "XP: Verdediging (+3 onzichtbaar Verdediging)",
        G + "xp.gecontroleerd": "XP: Aanvallen, Kracht en Verdediging (+1 elk)",
        G + "xp.snel": "XP: Boogschieten, 1 tick sneller",
        G + "xp.langeafstand": "XP: Boogschieten en Verdediging, 2 tegels verder",
        G + "xp.spreuk": "XP: Magie (je gekozen spreuk)",
        G + "xp.spreuk_verdedigend": "XP: Magie en Verdediging (+3 onzichtbaar Verdediging)",
        G + "gebeden": "Gebeden",
        G + "snel_titel": "Kies snelgebeden",
        G + "snel_kiezen": "Snelgebeden kiezen",
        G + "snel_klaar": "Klaar met kiezen",
        G + "snel_aan": "Snelgebeden aan",
        G + "snel_uit": "Snelgebeden uit",
        G + "gebed_level": "Gebed-level %s",
        G + "gebed_drain": "Verbruik: %s",
        G + "gebed_verd": "Ook nodig: Verdediging %s",
        G + "gebed_boek_tip": "Nog niet geleerd (een boekje)",
        G + "spreukenboek": "Het Mompelboekje",
        G + "spreuk_level": "Magie-level %s",
        G + "runen": "Runen:",
        G + "spreuk_max": "Max %1$s · basis-XP %2$s",
        G + "spreuk_binden": "Zet een monster %s seconden vast",
        G + "spreuk_vloek": "Monster -5% Aanvallen, een minuut lang",
        G + "spreuk_teleport.thuisknabbel": "Gratis naar de Hertogsburcht (10 s laden, 1x per 30 min)",
        G + "spreuk_teleport.teleport_knabbelstede": "Naar de Hertogsburcht in Knabbelstede",
        G + "spreuk_tip": "Klik, dan op een monster. Rechtsklik: autocast",
        G + "spreuk_tip_teleport": "Klik om te teleporteren",
        G + "gekozen": "Klik nu op een monster!",
        G + "werpen": "Werp %s ->",
        G + "kies": "Kies",
        G + "werp_teleport": "Werp",
        G + "autocast_kies": "Autocast",
        G + "autocast_uit": "Autocast uit",
    }
    for k, v in STIJLEN.items():
        t[G + "stijl." + k] = v
    for k, v in STIJLSOORTEN.items():
        t[G + "stijlsoort." + k] = v
    for k, v in WAPENSOORTEN.items():
        t[G + "soort." + k] = v
    for k, v in RUNEN.items():
        t[G + "rune." + k] = v
    for gid, naam, lv, uitleg, _ in GEBEDEN:
        t[G + "gebed." + gid] = naam
        t[G + "gebed." + gid + ".uitleg"] = uitleg
    for sid, naam in SPREUKEN:
        t[G + "spreuk." + sid] = naam
    # items
    for mt in ("brons", "ijzer", "staal"):
        bn = METAAL_NAAM[mt]
        for s, n in (("dolk", "dolk"), ("zwaard", "zwaard"), ("langzwaard", "langzwaard"), ("strijdbijl", "strijdbijl"), ("knots", "knots"),
                     ("speer", "speer"), ("helm", "helm"), ("borstplaat", "borstplaat"), ("beenplaten", "beenplaten"),
                     ("vierkant_schild", "vierkant schild")):
            t[f"item.guhs.gs_{mt}_{s}"] = f"{bn} {n}"
        t[f"item.guhs.gs_{mt}_pijl"] = f"{bn} pijlen"
        t[f"item.guhs.gs_{mt}_werppijltje"] = f"{bn} werppijltjes"
    t["item.guhs.gs_gewoon_kortboog"] = "Kortboog"
    t["item.guhs.gs_gewoon_langboog"] = "Langboog"
    t["item.guhs.gs_eiken_kortboog"] = "Eiken kortboog"
    t["item.guhs.gs_eiken_langboog"] = "Eiken langboog"
    t["item.guhs.gs_staf"] = "Staf"
    t["item.guhs.gs_zuchtstaf"] = "Zuchtstaf"
    t["item.guhs.gs_plensstaf"] = "Plensstaf"
    t["item.guhs.gs_kruimelstaf"] = "Kruimelstaf"
    t["item.guhs.gs_vonkstaf"] = "Vonkstaf"
    t["item.guhs.gs_leerlingsgewaad_muts"] = "Leerlingsmuts"
    t["item.guhs.gs_leerlingsgewaad_lijf"] = "Leerlingsgewaad"
    t["item.guhs.gs_leerlingsgewaad_rok"] = "Leerlingsrok"
    for s, n in (("kap", "Leren kap"), ("lijfje", "Leren lijfje"), ("broek", "Leren broek"), ("handschoenen", "Leren handschoenen"),
                 ("laarsjes", "Leren laarsjes")):
        t["item.guhs.gs_leren_" + s] = n
    t["item.guhs.gs_botten"] = "Botten"
    t["item.guhs.gs_rattenbotten"] = "Rattenbotten"
    t["item.guhs.gs_grote_botten"] = "Grote botten"
    t["item.guhs.gs_proefbrood"] = "Proefbrood"
    t["item.guhs.gs_proefkoekje"] = "Proefkoekje"
    # examine lines for the items (the ui's general Onderzoek)
    o = "guhscape.onderzoek.guhs."
    t[o + "gs_botten"] = "Botten. Begraven geeft Gebed-XP, en een opgeruimd gevoel."
    t[o + "gs_rattenbotten"] = "Rattenbotjes. Klein, maar heilig genoeg."
    t[o + "gs_grote_botten"] = "Grote botten. Daar heeft iets heel hard op gekauwd."
    t[o + "gs_proefbrood"] = "Een proefbrood van de legerkeuken. Geneest 7."
    t[o + "gs_proefkoekje"] = "Een knapperig proefkoekje. Snel weg te knabbelen, ook vlak na ander eten (4)."
    return t


# ---- building -----------------------------------------------------------------------------------------------------------------

def item(iid, im, handheld):
    im.bewaar(os.path.join(TI, iid + ".png")) if isinstance(im, Doek) else im.save(os.path.join(TI, iid + ".png"))
    _w(os.path.join(A, "models", "item", iid + ".json"),
       {"parent": "minecraft:item/handheld" if handheld else "minecraft:item/generated", "textures": {"layer0": "guhs:item/" + iid}})
    _w(os.path.join(A, "items", iid + ".json"), {"model": {"type": "minecraft:model", "model": "guhs:item/" + iid}})


def items():
    n = 0
    for mt in ("brons", "ijzer", "staal"):
        for s in ("dolk", "zwaard", "langzwaard", "strijdbijl", "knots", "speer"):
            item(f"gs_{mt}_{s}", wapen_tex(s, mt), True)
            n += 1
        for s in ("helm", "borstplaat", "beenplaten", "vierkant_schild"):
            item(f"gs_{mt}_{s}", pantser_tex(s, mt), False)
            n += 1
        item(f"gs_{mt}_pijl", pijl_tex(mt), False)
        item(f"gs_{mt}_werppijltje", pijl_tex(mt, True), False)
        n += 2
    for hout in ("gewoon", "eiken"):
        item(f"gs_{hout}_kortboog", boog_tex(hout, False), True)
        item(f"gs_{hout}_langboog", boog_tex(hout, True), True)
        n += 2
    for e in ("", "zucht", "plens", "kruimel", "vonk"):
        item(f"gs_{e}staf", staf_tex(e), True)
        n += 1
    for s in ("muts", "lijf", "rok"):
        item("gs_leerlingsgewaad_" + s, gewaad_tex(s), False)
        n += 1
    for s in ("kap", "lijfje", "broek", "handschoenen", "laarsjes"):
        item("gs_leren_" + s, leer_tex(s), False)
        n += 1
    for s in ("botten", "rattenbotten", "grote_botten"):
        item("gs_" + s, bot_tex(s), False)
        n += 1
    for s in ("proefbrood", "proefkoekje"):
        item("gs_" + s, eten_tex(s), False)
        n += 1
    return n


def rat():
    geo = os.path.join(A, "geckolib")
    shutil.copyfile(os.path.join(geo, "models", "entity", "pieppiepmuisje.geo.json"), os.path.join(geo, "models", "entity", "gs_rat.geo.json"))
    shutil.copyfile(os.path.join(geo, "animations", "entity", "pieppiepmuisje.animation.json"),
                    os.path.join(geo, "animations", "entity", "gs_rat.animation.json"))
    im = Image.open(os.path.join(A, "textures", "entity", "pieppiepmuisje.png")).convert("RGBA")
    uit = Image.new("RGBA", im.size)
    for y in range(im.size[1]):
        for x in range(im.size[0]):
            r, g, b, a = im.getpixel((x, y))
            if a == 0:
                continue
            lum = 0.3 * r + 0.59 * g + 0.11 * b
            roze = r > 180 and g < 170 and b > 120   # (keep the pink nose, ears and tail tip a bit pinkish)
            if roze:
                uit.putpixel((x, y), (min(255, int(lum * 1.1 + 40)), int(lum * 0.75 + 20), int(lum * 0.75 + 20), a))
            else:
                k = lum * 1.9 + 14
                uit.putpixel((x, y), (min(255, int(k * 1.0)), min(255, int(k * 0.88)), min(255, int(k * 0.74)), a))
    uit.save(os.path.join(A, "textures", "entity", "gs_rat.png"))


def ui():
    ui_icoon(lambda d: (zwaardje(d, (220, 226, 236, 255), 3, 12, 12, 3), d.lijn(12, 12, 3, 3, (206, 150, 90, 255), 2), d.p(2, 13, ROZE),
                        d.p(13, 13, ROZE))).bewaar(os.path.join(TG, "tab", "gevecht.png"))
    for gid, _, _, _, tek in GEBEDEN:
        ui_icoon(tek).bewaar(os.path.join(TG, "gevecht", "gebed", gid + ".png"))
    for sid, _ in SPREUKEN:
        spreuk_icoon(sid).bewaar(os.path.join(TG, "gevecht", "spreuk", sid + ".png"))
    for v in VAKKEN:
        vak_icoon(v).bewaar(os.path.join(TG, "gevecht", "vak", v + ".png"))
    os.makedirs(os.path.join(TG, "gevecht"), exist_ok=True)
    orb_vulling((90, 210, 220), (20, 110, 130)).save(os.path.join(TG, "gevecht", "orb_spec.png"))
    orb_vulling((250, 214, 90), (190, 120, 20)).save(os.path.join(TG, "gevecht", "orb_spec_aan.png"))
    ui_icoon(lambda d: (zwaardje(d, WIT, 3, 13, 11, 5), ster(d, (255, 224, 112, 255), 11.5, 4.5, 4))).bewaar(os.path.join(TG, "gevecht", "spec.png"))


def loot():
    for e in ("gs_rat", "gs_reuzenspin", "gs_wolf", "gs_distelkobold"):
        _w(os.path.join(D, "loot_table", "entities", e + ".json"), {"type": "minecraft:entity", "pools": []})


def build(h=None):
    n = items()
    rat()
    ui()
    loot()
    t = teksten()
    if h is not None:
        for k, nl in t.items():
            h.lang(k, nl, nl)
    return n, t


def _direct():
    n, t = build()
    _w(os.path.join(ROOT, "tools", "lang", "en", "guhscape_gevecht.json"), dict(t))
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            d = json.load(f)
        d.update(t)
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            json.dump(d, f, indent=2, ensure_ascii=False)
            f.write("\n")
    print(f"guhscape_gevecht: {n} items, rat, {len(GEBEDEN)} prayer + {len(SPREUKEN)} spell icons, {len(t)} texts")


if __name__ == "__main__":
    _direct()
