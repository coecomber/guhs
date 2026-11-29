"""Het Piep Paradijs: the layout (one source for the terrain, the buildings, the POIs and the checks).

Taken over from the approved concept renders (MineScapeStory/renders-paradijs/_bron/pindeling.py, 2026-11-28), in (dx, dz) from the
lake's middle (4950, -1380) = plan_vl.RING_CX/RING_CZ (north = -dz). Changes for the build: the path network meets the real tunnel /
pass mouths, every house door has its own little path, the Zangkom lies above the lake and has an open aisle.
"""
import math

import numpy as np

CX, CZ = 4950, -1380


def P(dx, dz):
    return CX + dx, CZ + dz


# ---------------------------------------------------------------- the lake and its islands
EILANDEN = {   # name: (dx, dz, radius, height above the water)
    "Wensboomeiland": (0, 0, 17, 3), "Theekopjeseiland": (-34, -30, 7.5, 1.4),
    "Lelie-eilandje": (36, 14, 6, 1.2), "Plonsjesrots": (-30, 34, 4.5, 2),
}
WATERLELIEHUISJES = [(56, -2), (50, -19), (38, -32), (26, -48), (58, -36)]
STAPSTENEN = [
    [(-13, 9), (-19, 15), (-23, 21), (-27, 27), (-29, 31)],                     # Wensboom -> Plonsjesrots
    [(-32, 38), (-40, 42), (-47, 47), (-53, 52), (-58, 57), (-66, 63)],         # Plonsjesrots -> south-west shore
    [(-11, -11), (-18, -17), (-24, -22), (-29, -26)],                           # Wensboom -> Theekopjeseiland
    [(-40, -34), (-47, -38), (-54, -42), (-61, -46), (-71, -51)],               # Theekopjeseiland -> west shore
    # the water-lily houses, strung from the lily island to the Blub shore
    [(40, 9), (46, 5), (52, 1)], [(54, -6), (52, -14)], [(47, -23), (42, -29)], [(43, -34), (53, -36)], [(63, -37), (74, -40)],
    [(34, -36), (30, -43)],
]

# ---------------------------------------------------------------- brooks (from the waterfalls to the lake)
BEEKJES = [   # (name, points, width)
    ("Sluierbeek", [(-22, -282), (-30, -250), (-12, -222), (-28, -190), (-8, -160), (-22, -128), (-4, -98), (-6, -66)], 4),
    ("Bloesembeek", [(204, -222), (176, -196), (150, -186), (128, -150), (96, -132), (70, -100), (42, -58)], 3),
    ("Oostbeek", [(288, 34), (252, 42), (224, 26), (196, 40), (164, 30), (130, 36), (106, 16), (64, 12)], 3),
    ("Heuvelbeek", [(-196, 222), (-176, 190), (-150, 176), (-130, 140), (-104, 126), (-86, 96), (-58, 60)], 3),
    ("Fluisterbeek", [(-286, -96), (-262, -92), (-244, -74), (-226, -62), (-214, -34)], 3),      # the fifth: into the Paradijsbeek
    ("Paradijsbeek", [(-56, -28), (-70, -34), (-140, -12), (-205, -32), (-250, -26), (-304, -26)], 7),
]
WATERVALLEN = [  # (name, dx, dz, half width) at the foot of the wall
    ("sluierval", -22, -284, 6), ("bloesemval", 208, -226, 4), ("oostval", 292, 34, 4), ("heuvelval", -198, 226, 4),
    ("fluisterval", -286, -96, 3),
]


def _rondje():
    pts = []
    for i in range(0, 361, 12):
        a = math.radians(i)
        r = 90 + 8 * math.sin(3 * a + 0.6) + 5 * math.sin(5 * a)
        pts.append((r * math.cos(a), r * math.sin(a) * 0.96))
    return pts


# ---------------------------------------------------------------- quarters (dx, dz, radius)
WIJKEN = {
    "muisjesplein": (-150, -52, 20), "theewijkje": (-168, -150, 44), "muisjesheuvels": (-150, 120, 70),
    "bloemenvelden": (-62, 196, 50), "kraamkamer": (-38, 128, 14), "blub_oever": (96, -34, 40), "bubbelstrandje": (82, 46, 24),
    "zangkom": (140, -20, 24), "vakantiehoekje": (130, 122, 24), "boomgaard": (110, -150, 52), "paddenstoelen": (-44, -186, 40),
    "theetuin": (-236, -120, 11), "wolkenweide": (210, 110, 55),
}
PLEIN, PLEIN_R = (-150, -52), 15
MOLEN = (-142, -25)
RAADHUIS = (-150, -80)
KAASMARKT = [(-164, -45), (-163, -60), (-136, -45), (-137, -60)]
THEEPOTTEN = [(-150, -124, 6, "roze"), (-182, -138, 6, "aqua"), (-136, -160, 5, "boter"), (-192, -172, 6, "lavendel"),
              (-160, -192, 6, "hemelsblauw"), (-210, -130, 5, "perzik")]
KOPJES = [(-124, -136, 4, "wolkje"), (-170, -114, 4, "roze"), (-186, -200, 4, "pistache"), (-126, -184, 4, "boter"),
          (-214, -156, 4, "hemelsblauw")]
WORTELHOLEN = [(-166, -174), (-148, -172), (-200, -152), (-150, 92), (-176, 124), (-128, 150), (-196, 142), (-110, 82), (-160, 164)]
BUBBELKOEPELS = [(80, -68, 6), (105, -52, 6), (86, -34, 7), (112, -32, 5), (80, -8, 5)]
SCHELPHUISJES = [(104, 34, 5), (112, 54, 4), (62, 74, 4)]
BADHUIS = (90, 70)
ZANGKOM = (140, -20)
KRAAMKAMER = (-38, 128)
HANGMATTEN = [(118, 112), (126, 120), (134, 112), (142, 122)]
WENSBOOM = (0, 0)
MOLENTJES = [(-18, -150, "Sluierbeek"), (118, -144, "Bloesembeek"), (-116, 144, "Heuvelbeek"), (182, 46, "Oostbeek")]
PICKNICK = [   # (id, dx, dz): rest + travel spots (like campfires)
    ("pp_picknick_1", -262, 4), ("pp_picknick_2", -136, -70), ("pp_picknick_3", 9, 11), ("pp_picknick_4", -166, -141),
    ("pp_picknick_5", 96, -178), ("pp_picknick_6", 72, 42), ("pp_picknick_7", 16, 238), ("pp_picknick_8", -168, 104),
]
PICKNICK_NAAM = ["Bij de Westtunnel", "Op het Muisjesplein", "Wensboomeiland", "Theewijkje", "Onder de bloesem", "Bubbelstrandje",
                 "Bij de Zuidtunnel", "Heuveltop"]
NEST = (-30, -214)
THEETUIN = (-236, -120)
VAKANTIE = (130, 122)
WEIDE = (210, 110)
VELD_HOEK = 18

# ---------------------------------------------------------------- paths: (name, points, width, kind)  kind: steen / aarde / hout
PADEN = [
    ("Rondje Meertje", _rondje(), 3, "steen"),
    ("Westpad", [(-296, -19), (-272, -18), (-250, -10), (-226, -14), (-196, -44), (-180, -52), (-164, -52)], 3, "steen"),
    ("Pleinpad", [(-136, -52), (-112, -50), (-96, -42), (-84, -34)], 3, "steen"),
    ("Theepad", [(-150, -92), (-158, -104), (-156, -114), (-166, -128), (-168, -140), (-168, -150)], 2, "steen"),
    ("Raadpad", [(-150, -66), (-150, -72)], 4, "steen"),
    ("Raadlus", [(-142, -64), (-136, -74), (-136, -84), (-142, -92), (-150, -92)], 2, "steen"),
    ("Molenpad", [(-142, -40), (-142, -34)], 3, "steen"),
    ("Theelus", [(-168, -150), (-150, -158), (-146, -176), (-146, -206)], 2, "steen"),
    ("Zuidpad", [(0, 272), (4, 250), (-6, 214), (8, 176), (-4, 136), (2, 98), (0, 86)], 3, "steen"),
    ("Paspad", [(138, -219), (130, -196), (112, -166), (96, -140), (72, -116), (58, -86)], 2, "aarde"),
    ("Heuvelpad", [(-80, 60), (-100, 92), (-122, 108), (-140, 112), (-170, 136), (-196, 158)], 2, "aarde"),
    ("Kraampad", [(-46, 76), (-52, 92), (-56, 116), (-50, 136), (-38, 137)], 2, "steen"),
    ("Paddenstoelpad", [(-34, -88), (-48, -130), (-40, -168), (-58, -200)], 2, "aarde"),
    ("Blubpad", [(96, 0), (108, -10), (116, -20), (128, -20)], 3, "steen"),
    ("Oeverpad", [(95, -14), (99, -28), (99, -38), (95, -52), (93, -68), (80, -84), (64, -90)], 2, "steen"),
    ("Vakantiepad", [(40, 84), (58, 90), (82, 92), (102, 98), (116, 110), (130, 122)], 2, "steen"),
    ("Theepad-west", [(-146, -206), (-120, -200), (-90, -190), (-58, -200)], 2, "aarde"),
    ("Bospad", [(-58, -200), (-30, -178), (10, -172), (44, -160), (78, -168), (112, -166)], 2, "aarde"),
    ("Boomgaardpad", [(112, -166), (142, -128), (160, -96), (168, -60), (172, -24), (170, 16)], 2, "aarde"),
    ("Zangpad", [(100, 4), (126, 14), (150, 16), (170, 16), (178, 56), (174, 92), (152, 118), (130, 122)], 2, "aarde"),
    ("Weidepad", [(174, 92), (190, 100), (206, 108)], 2, "aarde"),
    ("Weidelus", [(130, 122), (110, 150), (70, 160), (36, 166), (6, 176)], 2, "aarde"),
    ("Veldpad", [(8, 176), (-14, 170), (-30, 156), (-60, 150), (-96, 140), (-122, 108)], 2, "aarde"),
    ("Veldpad-diep", [(8, 176), (-6, 190), (-20, 206), (-22, 226), (-40, 240)], 2, "aarde"),
    ("Kraamlus", [(-38, 137), (-27, 139), (-25, 148), (-30, 156)], 2, "steen"),
    ("Heuvellus", [(-196, 158), (-222, 110), (-226, 56), (-216, 10), (-196, -44)], 2, "aarde"),
    ("Pleinlus", [(-96, -42), (-66, -66), (-34, -88)], 2, "aarde"),
    ("Sluierpad", [(-58, -200), (-46, -226), (-40, -252), (-36, -266)], 2, "aarde"),
    ("Strandpad", [(92, 14), (86, 34), (74, 38)], 2, "steen"),
    # bridges over the lake
    ("Noordbrug", [(0, -90), (0, -74), (0, -46), (0, -14)], 3, "hout"),
    ("Leliebrug", [(12, 5), (19, 7), (32, 12), (36, 14)], 3, "hout"),
    ("Vlonder", [(36, 14), (48, 18), (62, 22), (78, 28)], 3, "hout"),
    ("Eilandpad", [(0, -14), (5, -9), (8, -2), (12, 5), (9, 9)], 2, "steen"),
]
# the inner mouths (rr just inside the wall): from the plan's roads
INGANGEN = {"pp_ingang_west": (-280, -19), "pp_ingang_zuid": (1, 258), "pp_ingang_noordoost": (130, -200)}


def velden():
    """The flower fields: parallel, gently waving colour strips (dx, dz, width, length, angle, colour)."""
    a = math.radians(VELD_HOEK)
    px, pz = -math.sin(a), math.cos(a)
    kleuren = ["roze", "wit", "blauw", "geel", "lila", "oranje", "roze", "wit"]
    return [(-62 + px * (i - 3.5) * 11 + (i % 2) * 6, 196 + pz * (i - 3.5) * 11, 10, 58 - abs(i - 3.5) * 5, VELD_HOEK, kl)
            for i, kl in enumerate(kleuren)]


VELDEN = velden()


def glad(pts, stap=1.0):
    """Catmull-Rom through the points (world), for winding lines."""
    p = [pts[0]] + list(pts) + [pts[-1]]
    uit = []
    for i in range(1, len(p) - 2):
        p0, p1, p2, p3 = (np.array(q, float) for q in (p[i - 1], p[i], p[i + 1], p[i + 2]))
        n = max(2, int(np.hypot(*(p2 - p1)) / stap))
        for t in np.linspace(0, 1, n, endpoint=False):
            t2, t3 = t * t, t * t * t
            uit.append(0.5 * (2 * p1 + (-p0 + p2) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t2 + (-p0 + 3 * p1 - 3 * p2 + p3) * t3))
    uit.append(np.array(pts[-1], float))
    return np.array(uit)


def lijn(pts, stap=0.7):
    return glad([P(a, b) for a, b in pts], stap)


# ---------------------------------------------------------------- houses: id -> (dx, dz, door angle, distance of the sill from the middle)
def _naar(dx, dz, tx, tz):
    return math.atan2(tz - dz, tx - dx)


def kardinaal(ang):
    """Snap an angle to the nearest of the four directions (real doors need a wall in a cardinal direction)."""
    return round(ang / (math.pi / 2)) * (math.pi / 2)


def huizen():
    """Every house with a door: {id: dict(dx, dz, ang (snapped), sill, soort, r, kleur)}."""
    tx, tz = WIJKEN["theewijkje"][:2]
    uit = {}

    def zet(naam, dx, dz, ang, sill, soort, r, kleur=""):
        uit[naam] = dict(dx=dx, dz=dz, ang=kardinaal(ang), sill=sill, soort=soort, r=r, kleur=kleur)
    for i, (dx, dz, r, kl) in enumerate(THEEPOTTEN):
        zet(f"theepot_{i + 1}", dx, dz, _naar(dx, dz, tx, tz), r + 1, "theepot", r, kl)
    for i, (dx, dz, r, kl) in enumerate(KOPJES):
        zet(f"kopje_{i + 1}", dx, dz, _naar(dx, dz, tx, tz), r + 1, "kopje", r, kl)
    for i, (dx, dz) in enumerate(WORTELHOLEN):
        dicht = math.hypot(dx - tx, dz - tz) < 50
        zet(f"wortel_{i + 1}", dx, dz, _naar(dx, dz, tx, tz) if dicht else _naar(dx, dz, -152, 116), 4, "wortel", 4)
    for i, (dx, dz, r) in enumerate(BUBBELKOEPELS):
        zet(f"bubbelkoepel_{i + 1}", dx, dz, [0, math.pi, 0, math.pi, 0][i], r + 1, "koepel", r)
    for i, (dx, dz, r) in enumerate(SCHELPHUISJES):
        zet(f"schelp_{i + 1}", dx, dz, _naar(dx, dz, 82, 46), r + 2, "schelp", r)
    zet("raadhuisje", RAADHUIS[0], RAADHUIS[1], math.pi / 2, 8, "raadhuis", 8)
    zet("molen", MOLEN[0], MOLEN[1], -math.pi / 2, 7, "molen", 6)
    zet("kraamkamer", KRAAMKAMER[0], KRAAMKAMER[1], math.pi / 2, 7, "kraamkamer", 7)
    zet("badhuis", BADHUIS[0], BADHUIS[1], -math.pi / 2, 11, "badhuis", 11)
    return uit


HUIZEN = huizen()


def deur(h, extra=0.0):
    """(dx, dz) of the sill in front of a house's door."""
    d = h["sill"] + extra
    return h["dx"] + round(math.cos(h["ang"])) * d, h["dz"] + round(math.sin(h["ang"])) * d
