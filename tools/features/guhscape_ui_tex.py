"""
Guhscape (1.14) POC, slice ui: the pixel art of the interface (own guh look, never OSRS art).

  - 23 skill icons, 16x16          textures/gui/guhscape/skill/<id>.png
  - 8 tab icons, 16x16             textures/gui/guhscape/tab/<id>.png
  - the frame pieces (wood + stone + pink): hoek, rand_h, rand_v, vulling, perkament, tab, tab_aan, orb, orb vullingen,
    minimap_rand, kompas, vak_kies         textures/gui/guhscape/*.png

Every icon is drawn on a 16x16 canvas without anti-aliasing, then gets a dark 1px outline (the same style for all).
Used by tools/features/guhscape_ui.py (build + preview).
"""
import math
import os
import random

from PIL import Image, ImageDraw

# ---- palette ----------------------------------------------------------------------------------------------------------------
OUT = (40, 25, 18, 255)
WOOD, WOOD_D, WOOD_L = (139, 94, 52, 255), (98, 64, 36, 255), (178, 128, 76, 255)
STEEL, STEEL_D, STEEL_L = (172, 178, 188, 255), (112, 118, 130, 255), (226, 230, 236, 255)
PINK, PINK_D, PINK_L = (244, 143, 177, 255), (206, 88, 136, 255), (255, 204, 222, 255)
RED, RED_D, RED_L = (216, 66, 76, 255), (150, 36, 50, 255), (246, 128, 128, 255)
GREEN, GREEN_D, GREEN_L = (98, 172, 74, 255), (56, 116, 46, 255), (156, 214, 112, 255)
BLUE, BLUE_D, BLUE_L = (82, 142, 222, 255), (46, 90, 162, 255), (156, 204, 250, 255)
YELLOW, ORANGE = (252, 214, 84, 255), (242, 142, 52, 255)
GOLD, GOLD_D = (232, 182, 62, 255), (168, 118, 30, 255)
PURPLE, PURPLE_D, PURPLE_L = (154, 94, 196, 255), (100, 56, 142, 255), (200, 160, 236, 255)
STONE, STONE_D, STONE_L = (142, 142, 152, 255), (98, 98, 108, 255), (186, 186, 194, 255)
WHITE = (250, 246, 236, 255)
CREAM = (238, 224, 190, 255)
BROWN = (120, 78, 44, 255)
CLEAR = (0, 0, 0, 0)


class C:
    """A 16x16 canvas with tiny aliased drawing helpers."""

    def __init__(self, n=16):
        self.n = n
        self.im = Image.new("RGBA", (n, n), CLEAR)
        self.d = ImageDraw.Draw(self.im)

    def p(self, x, y, c):
        if 0 <= x < self.n and 0 <= y < self.n:
            self.im.putpixel((x, y), c)

    def ps(self, pts, c):
        for x, y in pts:
            self.p(x, y, c)

    def r(self, x0, y0, x1, y1, c):          # inclusive rectangle
        self.d.rectangle((x0, y0, x1, y1), fill=c)

    def l(self, x0, y0, x1, y1, c):          # 1px line
        self.d.line((x0, y0, x1, y1), fill=c, width=1)

    def e(self, x0, y0, x1, y1, c):          # filled ellipse
        self.d.ellipse((x0, y0, x1, y1), fill=c)

    def poly(self, pts, c):
        self.d.polygon(pts, fill=c)

    def outline(self, c=OUT):
        """Every transparent pixel next to (4-neighbour) an opaque one becomes the outline colour."""
        src = self.im.copy()
        n = self.n
        for y in range(n):
            for x in range(n):
                if src.getpixel((x, y))[3] != 0:
                    continue
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    xx, yy = x + dx, y + dy
                    if 0 <= xx < n and 0 <= yy < n and src.getpixel((xx, yy))[3] != 0 and src.getpixel((xx, yy)) != c:
                        self.im.putpixel((x, y), c)
                        break
        return self.im


# ---- the 23 skill icons -----------------------------------------------------------------------------------------------------

def i_aanvallen():
    """A wooden practice sword, pink grip, at an angle."""
    c = C()
    for i in range(9):                       # blade, diagonal from top right
        c.p(12 - i, 2 + i, STEEL_L)
        c.p(13 - i, 2 + i, STEEL)
        c.p(13 - i, 3 + i, STEEL_D)
    c.p(13, 1, STEEL_L)
    c.l(2, 9, 7, 14, GOLD)                   # cross guard
    c.l(3, 9, 7, 13, GOLD_D)
    c.ps([(3, 12), (2, 13), (1, 14)], PINK)  # grip
    c.ps([(4, 12), (3, 13)], PINK_D)
    c.p(1, 15, PINK_L)
    return c.outline()


def i_kracht():
    """A pink dumbbell (halter)."""
    c = C()
    c.r(1, 5, 4, 11, PINK_D)
    c.r(2, 4, 3, 12, PINK)
    c.r(11, 5, 14, 11, PINK_D)
    c.r(12, 4, 13, 12, PINK)
    c.r(5, 7, 10, 9, STEEL)
    c.l(5, 7, 10, 7, STEEL_L)
    c.ps([(2, 5), (12, 5)], PINK_L)
    return c.outline()


def i_verdediging():
    """A round wooden shield with a pink heart boss and iron rim."""
    c = C()
    c.e(1, 1, 14, 14, STEEL_D)
    c.e(2, 2, 13, 13, WOOD)
    for x in (5, 8, 11):
        c.l(x, 3, x, 12, WOOD_D)
    c.ps([(6, 6), (7, 6), (9, 6), (10, 6), (5, 7), (6, 7), (7, 7), (8, 7), (9, 7), (10, 7), (11, 7), (6, 8), (7, 8), (8, 8), (9, 8), (10, 8),
          (7, 9), (8, 9), (9, 9), (8, 10)], PINK)
    c.ps([(6, 6), (9, 6)], PINK_L)
    c.ps([(3, 3), (4, 2)], STEEL_L)
    return c.outline()


def i_levenspunten():
    """A heart with little guh ears."""
    c = C()
    c.poly([(1, 6), (3, 3), (6, 3), (8, 5), (10, 3), (13, 3), (15, 6), (15, 8), (8, 15), (1, 8)], RED)
    c.poly([(9, 12), (14, 8), (15, 6), (15, 8), (8, 15)], RED_D)
    c.ps([(3, 5), (4, 4), (5, 4)], RED_L)
    c.ps([(2, 1), (3, 1), (2, 2), (3, 2), (12, 1), (13, 1), (12, 2), (13, 2)], PINK)   # ears
    c.ps([(5, 7), (10, 7)], OUT)                                                   # eyes
    c.ps([(7, 9), (8, 9)], PINK_L)                                                 # smile
    return c.outline()


def i_boogschieten():
    """A bow drawn back with an arrow nocked (the arrow points left)."""
    c = C()
    for y in range(16):
        t = (y - 7.5) / 7.5
        x = 10 - round(6 * (1 - t * t))
        c.p(x, y, WOOD_L if y < 8 else WOOD)
        c.p(x + 1, y, WOOD_D)
    c.l(10, 0, 13, 7, CREAM)                 # the pulled string
    c.l(13, 8, 10, 15, CREAM)
    c.l(2, 7, 13, 7, WOOD_D)                 # arrow shaft
    c.ps([(0, 7), (1, 6), (1, 7), (1, 8), (2, 6), (2, 8)], STEEL_L)
    c.ps([(13, 6), (14, 5), (14, 6), (13, 8), (14, 8), (14, 9)], PINK)
    c.p(15, 7, PINK_D)
    return c.outline()


def i_magie():
    """A pointy wizard hat with stars."""
    c = C()
    c.poly([(8, 1), (13, 12), (3, 12)], PURPLE)
    c.poly([(8, 1), (13, 12), (10, 12)], PURPLE_D)
    c.r(1, 12, 14, 13, PURPLE_D)
    c.l(1, 12, 14, 12, PURPLE)
    c.ps([(7, 5), (6, 8), (9, 9), (8, 7)], YELLOW)
    c.ps([(5, 10), (10, 6)], PINK_L)
    c.p(8, 1, PINK)
    return c.outline()


def i_gebed():
    """A candle with a halo of light."""
    c = C()
    c.ps([(8, 0), (7, 1), (8, 1), (9, 1), (7, 2), (8, 2), (9, 2), (8, 3)], YELLOW)
    c.ps([(8, 2)], WHITE)
    c.ps([(5, 1), (11, 1), (4, 3), (12, 3), (5, 5), (11, 5)], PINK_L)
    c.l(8, 4, 8, 5, OUT)
    c.r(6, 5, 10, 13, CREAM)
    c.r(9, 5, 10, 13, (214, 196, 160, 255))
    c.ps([(7, 6), (7, 7)], WHITE)
    c.r(4, 13, 12, 14, GOLD)
    c.l(4, 14, 12, 14, GOLD_D)
    return c.outline()


def i_houthakken():
    """An axe chopping into a log."""
    c = C()
    c.e(0, 10, 15, 15, WOOD)                 # the log lying down
    c.e(0, 10, 5, 15, WOOD_L)
    c.e(1, 11, 4, 14, (206, 160, 100, 255))
    c.l(6, 11, 14, 11, WOOD_L)
    c.l(6, 14, 14, 14, WOOD_D)
    c.l(6, 12, 13, 1, WOOD_D)                # handle
    c.l(7, 12, 14, 1, BROWN)
    c.poly([(5, 2), (9, 0), (11, 3), (11, 6), (8, 8), (5, 7)], STEEL)
    c.l(5, 2, 5, 7, STEEL_L)
    c.ps([(6, 3), (6, 4)], STEEL_L)
    c.ps([(10, 4), (10, 5), (9, 6)], STEEL_D)
    c.p(14, 0, PINK)
    c.p(15, 0, PINK)
    return c.outline()


def i_vuurmaken():
    """A little campfire: crossed logs and a flame."""
    c = C()
    c.l(1, 14, 14, 11, WOOD)
    c.l(1, 13, 14, 10, WOOD_D)
    c.l(1, 11, 14, 14, WOOD_L)
    c.l(1, 10, 14, 13, WOOD)
    c.poly([(8, 1), (12, 7), (11, 10), (5, 10), (4, 7), (6, 4)], ORANGE)
    c.poly([(8, 4), (10, 8), (9, 10), (7, 10), (6, 8)], YELLOW)
    c.ps([(8, 7), (8, 8)], WHITE)
    c.ps([(11, 3), (3, 5)], PINK)
    return c.outline()


def i_vissen():
    """A blue fish with pink fins, on a hook."""
    c = C()
    c.e(2, 6, 11, 12, BLUE)
    c.e(3, 9, 10, 12, BLUE_D)
    c.poly([(11, 9), (15, 6), (15, 12)], PINK)
    c.ps([(6, 5), (7, 5), (7, 4)], PINK)
    c.p(4, 8, OUT)
    c.ps([(5, 7), (6, 7)], BLUE_L)
    c.ps([(8, 1), (8, 2), (8, 3), (8, 4)], STEEL)
    c.ps([(3, 0), (4, 0), (5, 0), (6, 0), (7, 0), (8, 0)], CREAM)
    return c.outline()


def i_koken():
    """A cooking pot with steam."""
    c = C()
    c.r(2, 7, 13, 13, STONE_D)
    c.r(3, 7, 12, 12, STONE)
    c.l(1, 7, 14, 7, STONE_L)
    c.r(4, 14, 11, 14, STONE_D)
    c.ps([(1, 8), (1, 9), (14, 8), (14, 9)], STONE_D)
    c.r(4, 8, 11, 9, (214, 150, 80, 255))      # soup
    c.ps([(6, 8), (9, 9)], ORANGE)
    c.ps([(5, 5), (6, 4), (5, 3), (6, 2), (9, 5), (10, 4), (9, 3), (10, 2), (10, 1)], WHITE)
    c.p(7, 10, PINK)
    c.p(8, 10, PINK)
    return c.outline()


def i_mijnbouw():
    """A pickaxe over a rock with a pink gem."""
    c = C()
    c.e(1, 9, 14, 15, STONE)
    c.e(2, 10, 9, 14, STONE_L)
    c.ps([(10, 11), (11, 12), (10, 12)], PINK)
    c.p(11, 11, PINK_L)
    c.l(4, 12, 11, 3, WOOD)                   # handle
    c.l(5, 12, 12, 3, WOOD_D)
    c.ps([(6, 1), (7, 1), (8, 1), (9, 2), (10, 2), (11, 2), (12, 2), (13, 3), (14, 4), (14, 5), (15, 6)], STEEL)
    c.ps([(5, 2), (6, 2), (13, 4)], STEEL_L)
    return c.outline()


def i_smeden():
    """An anvil with a glowing pink-hot bar."""
    c = C()
    c.r(2, 6, 13, 8, STEEL_D)
    c.r(3, 5, 13, 6, STEEL)
    c.poly([(0, 5), (3, 5), (3, 7)], STEEL)
    c.r(5, 9, 10, 11, STEEL_D)
    c.r(3, 12, 12, 14, STEEL_D)
    c.l(3, 12, 12, 12, STEEL)
    c.l(4, 5, 12, 5, STEEL_L)
    c.r(6, 3, 11, 4, PINK)
    c.l(6, 3, 11, 3, PINK_L)
    c.ps([(8, 1), (10, 0), (5, 1)], YELLOW)
    return c.outline()


def i_ambacht():
    """A spool of pink yarn with a needle."""
    c = C()
    c.r(3, 3, 11, 4, WOOD)
    c.r(3, 12, 11, 13, WOOD)
    c.r(4, 5, 10, 11, PINK)
    for y in (6, 8, 10):
        c.l(4, y, 10, y, PINK_D)
    c.ps([(5, 5), (6, 7)], PINK_L)
    c.l(10, 14, 15, 1, STEEL_L)
    c.l(11, 14, 15, 2, STEEL_D)
    c.ps([(13, 6), (12, 9)], PINK)
    return c.outline()


def i_pijlmaken():
    """Three fanned arrows with pink feathers."""
    c = C()
    for (x0, y0, x1, y1) in ((3, 13, 13, 1), (2, 12, 7, 1), (4, 14, 15, 7)):
        c.l(x0, y0, x1, y1, WOOD_L)
    c.ps([(12, 1), (13, 1), (13, 2), (14, 0)], STEEL_L)
    c.ps([(6, 0), (7, 0), (7, 1), (8, 1)], STEEL_L)
    c.ps([(14, 6), (15, 6), (15, 7), (15, 8)], STEEL_L)
    c.ps([(1, 13), (2, 14), (3, 15), (1, 12), (2, 11), (1, 14), (2, 15), (4, 15), (5, 15)], PINK)
    c.ps([(1, 11), (3, 14)], PINK_D)
    return c.outline()


def i_kruidenkunde():
    """A mortar and pestle with a green leaf."""
    c = C()
    c.poly([(2, 8), (13, 8), (11, 13), (4, 13)], STONE)
    c.poly([(9, 8), (13, 8), (11, 13), (9, 13)], STONE_D)
    c.l(2, 8, 13, 8, STONE_L)
    c.r(5, 14, 10, 14, STONE_D)
    c.l(7, 7, 12, 1, WOOD_L)
    c.l(8, 7, 13, 1, WOOD)
    c.poly([(2, 6), (4, 2), (7, 2), (5, 6)], GREEN)
    c.l(2, 6, 6, 2, GREEN_D)
    c.ps([(4, 3)], GREEN_L)
    c.ps([(5, 9), (9, 9)], GREEN_L)
    return c.outline()


def i_behendigheid():
    """A boot with a little pink wing."""
    c = C()
    c.r(4, 3, 9, 11, WOOD)
    c.r(4, 10, 14, 13, WOOD)
    c.l(4, 3, 9, 3, WOOD_L)
    c.r(3, 14, 15, 14, WOOD_D)
    c.l(10, 11, 14, 11, WOOD_L)
    c.ps([(5, 6), (8, 6), (5, 8), (8, 8)], CREAM)
    c.ps([(0, 4), (1, 4), (2, 4), (3, 5), (0, 6), (1, 6), (2, 6), (3, 7), (1, 8), (2, 8), (3, 9), (1, 2), (2, 3)], PINK)
    c.ps([(1, 5), (2, 7)], PINK_L)
    return c.outline()


def i_dieverij():
    """A loot sack tied with a pink string, a coin peeking out."""
    c = C()
    c.e(2, 5, 13, 15, (196, 164, 112, 255))
    c.e(3, 9, 12, 15, (168, 136, 88, 255))
    c.poly([(5, 5), (10, 5), (12, 1), (3, 1)], (196, 164, 112, 255))
    c.l(4, 5, 11, 5, PINK)
    c.ps([(12, 4), (13, 5)], PINK)
    c.ps([(6, 0), (7, 0), (8, 0)], GOLD)
    c.ps([(6, 1), (7, 1)], YELLOW)
    c.ps([(5, 9), (6, 10), (9, 9), (10, 10)], OUT)     # sneaky eyes
    return c.outline()


def i_landbouw():
    """A carrot sprouting from a patch of soil."""
    c = C()
    c.r(0, 11, 15, 14, (110, 74, 44, 255))
    c.l(0, 11, 15, 11, (140, 98, 60, 255))
    c.ps([(2, 13), (6, 12), (12, 13)], (84, 54, 30, 255))
    c.poly([(6, 6), (10, 6), (9, 12), (8, 14), (7, 12)], ORANGE)
    c.ps([(7, 8), (9, 10)], (200, 100, 30, 255))
    c.ps([(6, 1), (7, 2), (7, 3), (8, 4), (8, 5), (9, 1), (9, 2), (9, 3), (10, 2), (11, 3), (5, 3), (6, 4)], GREEN)
    c.ps([(8, 2), (10, 3)], GREEN_L)
    c.p(12, 6, PINK)
    return c.outline()


def i_jagen():
    """A butterfly net."""
    c = C()
    c.e(5, 1, 14, 9, WHITE)
    c.e(6, 2, 13, 8, (226, 226, 236, 255))
    for x in (7, 9, 11):
        c.l(x, 2, x, 8, STONE_L)
    for y in (4, 6):
        c.l(6, y, 13, y, STONE_L)
    c.d.ellipse((5, 1, 14, 9), outline=WOOD_D)
    c.l(1, 15, 6, 8, WOOD)
    c.l(2, 15, 7, 8, WOOD_D)
    c.ps([(1, 2), (2, 3), (3, 2), (2, 1), (3, 4)], PINK)    # the butterfly that got away
    return c.outline()


def i_bouwen():
    """A little house with guh ears on the roof."""
    c = C()
    c.poly([(8, 2), (15, 8), (1, 8)], RED)
    c.poly([(8, 2), (15, 8), (11, 8)], RED_D)
    c.ps([(3, 2), (4, 2), (3, 3), (4, 3), (12, 2), (13, 2), (12, 3), (13, 3)], PINK)   # guh ears on the roof
    c.r(3, 9, 13, 14, CREAM)
    c.r(10, 9, 13, 14, (214, 196, 160, 255))
    c.r(7, 11, 9, 14, WOOD)
    c.r(4, 10, 5, 11, BLUE_L)
    c.r(11, 10, 12, 11, BLUE_L)
    return c.outline()


def i_runenmaken():
    """A smooth pebble with a glowing pink spiral glyph."""
    c = C()
    c.e(1, 2, 14, 14, STONE)
    c.e(2, 3, 12, 12, STONE_L)
    c.ps([(7, 6), (8, 6), (9, 7), (9, 8), (8, 9), (7, 9), (6, 8), (6, 7), (5, 6), (5, 5), (6, 4), (8, 4), (10, 5), (11, 7), (11, 9), (10, 10)], PINK)
    c.ps([(7, 7), (8, 8)], PINK_L)
    c.ps([(3, 11), (4, 12), (12, 11), (11, 12)], STONE_D)
    return c.outline()


def i_monsterjacht():
    """A horned monster face in a target ring."""
    c = C()
    c.d.ellipse((0, 0, 15, 15), outline=RED)
    c.e(3, 4, 12, 13, PURPLE)
    c.e(4, 9, 11, 13, PURPLE_D)
    c.ps([(3, 2), (3, 3), (4, 4), (12, 2), (12, 3), (11, 4)], CREAM)       # horns
    c.ps([(5, 7), (6, 7), (9, 7), (10, 7)], YELLOW)
    c.ps([(6, 7), (10, 7)], OUT)
    c.ps([(6, 11), (9, 11)], WHITE)                                        # fangs
    c.l(6, 10, 9, 10, OUT)
    return c.outline()


SKILLS = [
    ("aanvallen", i_aanvallen), ("kracht", i_kracht), ("verdediging", i_verdediging), ("levenspunten", i_levenspunten),
    ("boogschieten", i_boogschieten), ("magie", i_magie), ("gebed", i_gebed), ("houthakken", i_houthakken),
    ("vuurmaken", i_vuurmaken), ("vissen", i_vissen), ("koken", i_koken), ("mijnbouw", i_mijnbouw), ("smeden", i_smeden),
    ("ambacht", i_ambacht), ("pijlmaken", i_pijlmaken), ("kruidenkunde", i_kruidenkunde), ("behendigheid", i_behendigheid),
    ("dieverij", i_dieverij), ("landbouw", i_landbouw), ("jagen", i_jagen), ("bouwen", i_bouwen), ("runenmaken", i_runenmaken),
    ("monsterjacht", i_monsterjacht),
]


# ---- the 8 tab icons --------------------------------------------------------------------------------------------------------

def t_inventaris():
    """A knapsack with a pink strap."""
    c = C()
    c.r(3, 4, 12, 14, WOOD)
    c.r(3, 4, 12, 7, WOOD_L)
    c.l(3, 7, 12, 7, WOOD_D)
    c.r(5, 9, 10, 12, WOOD_D)
    c.r(7, 9, 8, 10, GOLD)
    c.d.arc((5, 0, 10, 6), 180, 360, fill=PINK)
    c.l(2, 6, 2, 13, PINK)
    c.l(13, 6, 13, 13, PINK)
    return c.outline()


def t_uitrusting():
    """A breastplate."""
    c = C()
    c.poly([(2, 2), (5, 2), (8, 4), (11, 2), (14, 2), (13, 7), (12, 14), (4, 14), (3, 7)], STEEL)
    c.poly([(8, 4), (11, 2), (14, 2), (13, 7), (12, 14), (8, 14)], STEEL_D)
    c.l(8, 5, 8, 13, STEEL_L)
    c.ps([(4, 3), (5, 4)], STEEL_L)
    c.ps([(7, 8), (9, 8), (6, 9), (7, 9), (8, 9), (9, 9), (10, 9), (7, 10), (8, 10), (9, 10), (8, 11)], PINK)
    return c.outline()


def t_skills():
    """A medal on a pink ribbon."""
    c = C()
    c.poly([(3, 0), (7, 0), (9, 6), (6, 7)], PINK)
    c.poly([(9, 0), (13, 0), (10, 7), (7, 6)], PINK_D)
    c.e(3, 6, 12, 15, GOLD_D)
    c.e(4, 7, 11, 14, GOLD)
    c.ps([(7, 9), (8, 9), (6, 10), (9, 10), (7, 11), (8, 11), (7, 12), (8, 12), (6, 12), (9, 12)], YELLOW)
    c.p(5, 8, WHITE)
    return c.outline()


def t_quests():
    """A scroll with a pink ribbon."""
    c = C()
    c.r(3, 3, 12, 12, CREAM)
    c.r(2, 1, 13, 3, (214, 196, 160, 255))
    c.r(2, 12, 13, 14, (214, 196, 160, 255))
    c.l(2, 2, 13, 2, WOOD_L)
    c.l(2, 13, 13, 13, WOOD_L)
    for y in (5, 7, 9):
        c.l(5, y, 10, y, BROWN)
    c.r(7, 4, 8, 11, PINK)
    c.ps([(6, 11), (9, 11)], PINK_D)
    return c.outline()


def t_gebeden():
    """A little chapel bell."""
    c = C()
    c.poly([(8, 2), (12, 6), (13, 12), (3, 12), (4, 6)], GOLD)
    c.poly([(8, 2), (12, 6), (13, 12), (10, 12)], GOLD_D)
    c.r(2, 12, 14, 13, GOLD_D)
    c.r(7, 0, 9, 2, WOOD)
    c.r(7, 14, 9, 15, PINK)
    c.ps([(6, 5), (5, 7)], YELLOW)
    return c.outline()


def t_spreuken():
    """A purple spellbook with a pink star."""
    c = C()
    c.r(2, 2, 13, 14, PURPLE)
    c.r(2, 2, 4, 14, PURPLE_D)
    c.r(5, 13, 13, 14, CREAM)
    c.ps([(9, 4), (9, 5), (8, 6), (9, 6), (10, 6), (7, 7), (8, 7), (9, 7), (10, 7), (11, 7), (8, 8), (9, 8), (10, 8), (8, 9), (10, 9)], PINK)
    c.p(9, 7, PINK_L)
    return c.outline()


def t_vrienden():
    """Two little guh faces side by side."""
    c = C()
    for ox, kl, kl_d in ((0, CREAM, (214, 196, 160, 255)), (6, PINK_L, PINK)):
        c.e(ox + 1, 5, ox + 9, 13, kl)
        c.ps([(ox + 1, 3), (ox + 2, 3), (ox + 1, 4), (ox + 2, 4), (ox + 8, 3), (ox + 9, 3), (ox + 8, 4), (ox + 9, 4)], kl_d)
        c.ps([(ox + 3, 8), (ox + 7, 8)], OUT)
        c.ps([(ox + 4, 10), (ox + 5, 11), (ox + 6, 10)], OUT)
    return c.outline()


def t_instellingen():
    """A cogwheel with a pink centre."""
    c = C()
    c.e(3, 3, 12, 12, STEEL)
    for (x0, y0, x1, y1) in ((7, 0, 8, 15), (0, 7, 15, 8)):
        c.r(x0, y0, x1, y1, STEEL)
    for (x, y) in ((2, 2), (13, 2), (2, 13), (13, 13), (3, 2), (2, 3), (12, 2), (13, 3), (2, 12), (3, 13), (12, 13), (13, 12)):
        c.p(x, y, STEEL)
    c.e(5, 5, 10, 10, STEEL_D)
    c.e(6, 6, 9, 9, PINK)
    c.ps([(4, 4), (5, 3)], STEEL_L)
    return c.outline()


TABS = [
    ("inventaris", t_inventaris), ("uitrusting", t_uitrusting), ("skills", t_skills), ("quests", t_quests),
    ("gebeden", t_gebeden), ("spreuken", t_spreuken), ("vrienden", t_vrienden), ("instellingen", t_instellingen),
]


# ---- frame pieces ------------------------------------------------------------------------------------------------------------

def _hout(w, h, horizontaal, seed):
    """A wood plank strip: light top edge, dark bottom edge, grain lines, a knot here and there."""
    rnd = random.Random(seed)
    im = Image.new("RGBA", (w, h), WOOD)
    L = w if horizontaal else h
    D = h if horizontaal else w

    def put(a, b, c):
        im.putpixel((a, b) if horizontaal else (b, a), c)

    for a in range(L):
        for b in range(D):
            n = rnd.random()
            col = WOOD if n > 0.18 else (WOOD_D if n < 0.06 else (150, 102, 58, 255))
            put(a, b, col)
    for b in range(1, D - 1):                        # grain lines
        if b % 2 == 1:
            for a in range(L):
                if rnd.random() < 0.55:
                    put(a, b, (122, 82, 46, 255))
    for _ in range(max(1, L // 24)):                 # knots
        a, b = rnd.randrange(2, L - 2), rnd.randrange(1, D - 1)
        put(a, b, WOOD_D)
        put(a + 1, b, (84, 54, 30, 255))
    for a in range(L):
        put(a, 0, OUT)
        put(a, 1, WOOD_L)
        put(a, D - 2, WOOD_D)
        put(a, D - 1, OUT)
    return im


def hoek():
    """A stone corner block (10x10) with a pink gem in the middle and rivets."""
    im = Image.new("RGBA", (10, 10), STONE)
    rnd = random.Random(7)
    for y in range(10):
        for x in range(10):
            n = rnd.random()
            if n < 0.15:
                im.putpixel((x, y), STONE_D)
            elif n > 0.9:
                im.putpixel((x, y), STONE_L)
    d = ImageDraw.Draw(im)
    d.rectangle((0, 0, 9, 9), outline=OUT)
    d.line((1, 1, 8, 1), fill=STONE_L)
    d.line((1, 1, 1, 8), fill=STONE_L)
    d.line((2, 8, 8, 8), fill=STONE_D)
    d.line((8, 2, 8, 8), fill=STONE_D)
    for (x, y) in ((4, 3), (5, 3), (3, 4), (4, 4), (5, 4), (6, 4), (3, 5), (4, 5), (5, 5), (6, 5), (4, 6), (5, 6)):
        im.putpixel((x, y), PINK)
    im.putpixel((4, 4), PINK_L)
    im.putpixel((5, 6), PINK_D)
    im.putpixel((4, 3), PINK_L)
    return im


def vulling(seed=3, basis=(52, 40, 32), var=6):
    """The dark inner panel (32x32 tile): warm dark stone with faint flecks."""
    rnd = random.Random(seed)
    im = Image.new("RGBA", (32, 32))
    for y in range(32):
        for x in range(32):
            v = rnd.randint(-var, var)
            im.putpixel((x, y), (basis[0] + v, basis[1] + v, basis[2] + v, 238))
    for _ in range(10):                              # faint stone joints
        x, y = rnd.randrange(32), rnd.randrange(32)
        for i in range(rnd.randint(2, 5)):
            im.putpixel(((x + i) % 32, y), (basis[0] - 10, basis[1] - 10, basis[2] - 10, 238))
    return im


def perkament():
    """The chat parchment (32x32 tile)."""
    rnd = random.Random(11)
    im = Image.new("RGBA", (32, 32))
    for y in range(32):
        for x in range(32):
            v = rnd.randint(-5, 5)
            im.putpixel((x, y), (222 + v, 204 + v, 162 + v, 236))
    for _ in range(14):
        x, y = rnd.randrange(32), rnd.randrange(32)
        im.putpixel((x, y), (200, 178, 132, 236))
    return im


def tab(aan):
    """A tab button 30x22: stone face with wooden top; the chosen one glows pink."""
    w, h = 30, 22
    im = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    face = (112, 60, 82, 255) if aan else (78, 64, 56, 255)
    d.rounded_rectangle((0, 0, w - 1, h - 1), radius=3, fill=face, outline=OUT)
    d.line((2, 1, w - 3, 1), fill=PINK if aan else (110, 92, 80, 255))
    d.line((1, h - 2, w - 2, h - 2), fill=(70, 34, 50, 255) if aan else (56, 44, 38, 255))
    if aan:
        d.rounded_rectangle((1, 1, w - 2, h - 2), radius=3, outline=PINK)
        d.point([(2, 2), (w - 3, 2)], fill=PINK_L)
    return im


def orb():
    """The orb ring (24x24): stone ring, the inner 18x18 circle left clear for the fill."""
    im = Image.new("RGBA", (24, 24), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.ellipse((0, 0, 23, 23), fill=OUT)
    d.ellipse((1, 1, 22, 22), fill=STONE)
    d.arc((1, 1, 22, 22), 180, 300, fill=STONE_L)
    d.arc((1, 1, 22, 22), 0, 120, fill=STONE_D)
    d.ellipse((3, 3, 20, 20), fill=OUT)
    d.ellipse((4, 4, 19, 19), fill=(0, 0, 0, 0))
    im.putpixel((11, 1), PINK)
    im.putpixel((12, 1), PINK)
    return im


def orb_vulling(kleur, licht):
    """An orb fill (16x16 circle) with a little shine."""
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.ellipse((0, 0, 15, 15), fill=kleur)
    d.ellipse((2, 2, 7, 6), fill=licht)
    d.arc((0, 0, 15, 15), 20, 160, fill=tuple(max(0, v - 50) for v in kleur[:3]) + (255,))
    return im


def orb_leeg():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    ImageDraw.Draw(im).ellipse((0, 0, 15, 15), fill=(30, 22, 18, 255))
    return im


# the minimap: the map circle has radius MAP_R around (MID, MID + 4); the ring + two guh ears around it
MINI_W = 104
MAP_R = 41
MINI_MID = (52, 52)


def minimap_rand():
    """The minimap ring (104x104): a stone ring with mortar joints, a wooden band, two pink guh ears on top."""
    W = MINI_W
    cx, cy = MINI_MID
    im = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    rnd = random.Random(5)
    for y in range(W):
        for x in range(W):
            r = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
            if MAP_R <= r < MAP_R + 2:
                im.putpixel((x, y), WOOD_D if r < MAP_R + 1 else WOOD)
            elif MAP_R + 2 <= r < MAP_R + 9:
                ang = math.atan2(y + 0.5 - cy, x + 0.5 - cx)
                seg = int((ang + math.pi) / (2 * math.pi) * 28)
                joint = abs(((ang + math.pi) / (2 * math.pi) * 28) - round((ang + math.pi) / (2 * math.pi) * 28)) < 0.06
                base = STONE if seg % 2 == 0 else (128, 128, 138, 255)
                if joint or r >= MAP_R + 8:
                    base = OUT
                elif r < MAP_R + 3:
                    base = STONE_L if y < cy else STONE_D
                elif rnd.random() < 0.12:
                    base = STONE_D
                im.putpixel((x, y), base)
            elif MAP_R + 9 <= r < MAP_R + 10:
                im.putpixel((x, y), (OUT[0], OUT[1], OUT[2], 255))
    d = ImageDraw.Draw(im)
    for ex in (cx - 30, cx + 30):                     # guh ears (round, pink inside)
        ey = cy - 40
        d.ellipse((ex - 9, ey - 9, ex + 9, ey + 9), fill=OUT)
        d.ellipse((ex - 8, ey - 8, ex + 8, ey + 8), fill=CREAM)
        d.ellipse((ex - 5, ey - 5, ex + 5, ey + 5), fill=PINK)
        d.ellipse((ex - 3, ey - 4, ex + 1, ey), fill=PINK_L)
    # the map hole must stay clear (the ears overlap the ring only)
    for y in range(W):
        for x in range(W):
            if math.hypot(x + 0.5 - cx, y + 0.5 - cy) < MAP_R:
                im.putpixel((x, y), (0, 0, 0, 0))
    return im


def kompas():
    """A small compass button (15x15): stone disc, a pink N needle up."""
    im = Image.new("RGBA", (15, 15), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.ellipse((0, 0, 14, 14), fill=OUT)
    d.ellipse((1, 1, 13, 13), fill=CREAM)
    d.polygon([(7, 1), (9, 7), (5, 7)], fill=PINK_D)
    d.polygon([(7, 13), (9, 7), (5, 7)], fill=STONE_D)
    im.putpixel((7, 7), OUT)
    return im


def bouwen_grijs(im):
    """The greyed-out Bouwen icon (komt later)."""
    g = Image.new("RGBA", im.size)
    for y in range(im.size[1]):
        for x in range(im.size[0]):
            r, gg, b, a = im.getpixel((x, y))
            v = int(0.3 * r + 0.59 * gg + 0.11 * b)
            v = 70 + v // 3
            g.putpixel((x, y), (v, v, v, a))
    return g


def alles():
    """{relative path under textures/gui/guhscape: image}"""
    out = {}
    for sid, f in SKILLS:
        out[f"skill/{sid}.png"] = f()
    out["skill/bouwen_grijs.png"] = bouwen_grijs(out["skill/bouwen.png"])
    for tid, f in TABS:
        out[f"tab/{tid}.png"] = f()
    out["hoek.png"] = hoek()
    out["rand_h.png"] = _hout(32, 7, True, 1)
    out["rand_v.png"] = _hout(7, 32, False, 2)
    out["vulling.png"] = vulling()
    out["perkament.png"] = perkament()
    out["tab.png"] = tab(False)
    out["tab_aan.png"] = tab(True)
    out["orb.png"] = orb()
    out["orb_hp.png"] = orb_vulling((214, 58, 82, 255), (248, 150, 170, 255))
    out["orb_gebed.png"] = orb_vulling((80, 170, 220, 255), (190, 232, 252, 255))
    out["orb_ren.png"] = orb_vulling((214, 196, 70, 255), (250, 240, 170, 255))
    out["orb_ren_aan.png"] = orb_vulling((244, 143, 177, 255), (255, 214, 230, 255))
    out["orb_leeg.png"] = orb_leeg()
    out["minimap_rand.png"] = minimap_rand()
    out["kompas.png"] = kompas()
    return out
