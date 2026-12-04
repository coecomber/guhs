"""
Zone 10 "Vindbaar" (slice z10-steentjes, 2026-12-04; rules: guhs1100-avontuur/VINDBAAR.md). A helper module of vadsrijk_zone10_verhaal.py:

  * the OBJECTS you see in the world (client-only item displays of vondst.VondstClient, per player): one small block-style item model per
    thing, pixel textures drawn here (no image files of their own): the 21 Gelukssteentjes (a pebble of the stone of its hall with its own
    carved face on top; #11 small and round with big eyes and two tiny ears, #17 flat and wide with one big thumbprint), the opa's three
    kerfstenen, the clay tablet, the grey letter, the drill hole, the glimzwam, the steenwortel, the glimvis, the glittering kiezel, the
    plukje wol. Items "guhs:vr_zone10_vd_<id>" (Z10VerhaalRegistry registers them; never given to a player);
  * the LOOKS (data/guhs/vadsrijk/vondsten/zone10.json, format: vondst.VondstLook): every find is right-clicked now (none of them was ever
    picked up by walking in zone 10: the old "vanzelf" looks had no walker); stand "ligt" = exactly on its spot, lying, not turning;
  * the TEXTS: the tip per objective ("Rechtsklik: <tip>") and a short real place name per spot ("Volgende: <plek>", "Nog: ...");
  * PL/verhaal.json: spots of the story that the halls put where nobody can stand (the goats' ledges, the choir spot), on real floors
    (found on the written map tiles, see VONDST_NOTITIE).
"""
import os
import random

from PIL import Image

ITEM = "guhs:vr_zone10_vd_"
TEX = "guhs:item/vadsrijk/vondst/zone10_"
STEENTJES = 21

# ---------------------------------------------------------------------------------------------------------------------------------------
# colours
# ---------------------------------------------------------------------------------------------------------------------------------------
# the stone of each hall (the same stones zone10/decor/client/DecorTekenaar lays in De Gelukswand: granite, prismarine, tuff, cobbled
# deepslate, calcite, polished andesite, smooth basalt)
HAL_KLEUR = {1: (0x9C, 0x6B, 0x56), 2: (0x63, 0xA3, 0x97), 3: (0x70, 0x71, 0x6A), 4: (0x58, 0x58, 0x5E), 5: (0xDD, 0xDE, 0xD9),
             6: (0x8C, 0x8F, 0x90), 7: (0x55, 0x55, 0x5C)}


def hal(n):
    return (n - 1) // 3 + 1


def _maal(c, f):
    return tuple(max(0, min(255, int(x * f))) for x in c)


def _ruis(img, box, kleur, var=0.10, zaad=0):
    r = random.Random(zaad)
    x0, y0, x1, y1 = box
    for x in range(x0, x1):
        for y in range(y0, y1):
            img.putpixel((x, y), _maal(kleur, 1 + r.uniform(-var, var)) + (255,))


# ---------------------------------------------------------------------------------------------------------------------------------------
# the faces of the Gelukssteentjes (VERHAAL10 7; 8 wide, 7 deep, seen from above): '#' carved, '+' light, 'b' blue, 'r' red, '.' stone
# ---------------------------------------------------------------------------------------------------------------------------------------
GEZICHT = {
    1: ["........", ".##..##.", "........", "#......#", ".##.###.", "..####..", "........"],   # brede lach, een tand weg
    2: ["........", "........", ".##..##.", "........", "...##...", "...##...", "........"],   # slaperig
    3: [".#....#.", ".+....+.", "........", "........", "..####..", "........", "........"],   # kijkt omhoog
    4: ["#.......", ".##..##.", ".###.+#.", ".##..##.", "........", "..####..", "........"],   # ooglapje
    5: ["#......#", "##....##", "..#..#..", "........", "...##...", "..#..#..", "........"],   # vleermuisoortjes
    6: [".....+..", ".#..#.+.", "........", "....+...", "...##...", "...##...", "........"],   # blaast belletjes
    7: ["......+.", ".#..#.#.", "......#.", "...##...", "..#..#..", "...##...", "........"],   # zingt
    8: ["........", "##..##..", "#+..#+..", "##..##..", "........", ".###....", ".#.#...."],   # schrikt
    9: ["########", "#++++++#", "........", ".#....#.", "........", "..####..", "........"],   # te grote helm
    10: ["##....##", "..#..#..", ".#....#.", "........", "..#.#.#.", ".#.#.#..", "........"],  # bezorgd
    11: ["........", ".##..##.", "#++##++#", ".##..##.", "...##...", "........", "........"],  # grote ogen (rond, klein)
    12: ["........", "........", ".##..##.", "........", ".#....#.", "..####..", "........"],  # ogen dicht, glimlach
    13: ["........", ".##..##.", "........", "#.......", "##.###..", "#.......", "........"],  # luistert (een oor)
    14: ["......##", ".##...#.", "......##", "........", "...##...", "...##...", "........"],  # snurkt (z)
    15: ["......#.", ".#..#.#.", "......#.", ".....###", "..##..#.", "......#.", "........"],  # stemvorkje
    16: ["......b.", ".#..#.b.", "........", "........", "..####..", "........", "........"],  # zweet
    18: ["##..##rr", ".#..#.rr", "........", "........", "..####..", ".#....#.", "........"],  # boos, stempel
    19: ["........", "........", "##..##..", "#+..#+..", "........", "...###..", "........"],  # gluurt
    20: ["........", ".#.+#.+.", ".#.##.##", "........", "...###..", "........", "........"],  # kijkt naar het oosten
    21: ["#.#.#.#.", ".#.#.#.#", "........", ".#....#.", "........", "..####..", "........"],  # haren in de wind
}
# 17: no carving, one big thumbprint (10 wide, 8 deep)
DUIM = ["..######..", ".#......#.", "#..####..#", "#.#....#.#", "#.#.##.#.#", "#..#..#..#", ".#..##..#.", "..######.."]
VERF = {"b": (0x6C, 0xB8, 0xF0), "r": (0xC8, 0x30, 0x2A)}


def _steen_tex(n):
    """16x16: the top (face) at (0,0), the sides from row 8."""
    k = HAL_KLEUR[hal(n)]
    if n in (10, 11, 12):   # (old, almost smooth: a little paler and less grain)
        k = _maal(k, 1.12)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    _ruis(img, (0, 0, 16, 16), k, 0.05 if n in (10, 11, 12) else 0.10, zaad=n)
    licht = _maal(k, 1.35)
    kerf = _maal(k, 0.45) if sum(k) > 330 else _maal(k, 1.75)   # (a scratch in dark stone shows lighter)
    rij = DUIM if n == 17 else GEZICHT[n]
    for y, r in enumerate(rij):
        for x, c in enumerate(r):
            kl = {"#": kerf, "+": licht}.get(c) or VERF.get(c)
            if kl:
                img.putpixel((x, y), kl + (255,))
    return img


def _vlak_tex(kleur, var, zaad, teken=None, tekenkleur=None, tw=8):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    _ruis(img, (0, 0, 16, 16), kleur, var, zaad)
    for y, r in enumerate(teken or []):
        for x, c in enumerate(r):
            if c != ".":
                img.putpixel((x, y), (tekenkleur.get(c) if isinstance(tekenkleur, dict) else tekenkleur) + (255,))
    return img


# the opa's three marks (hq04: a little bowl, a crown, an arrow), 8 wide 8 high, on both faces of a standing stone
OPATEKEN = {
    1: ["........", "........", "#......#", "#......#", ".#....#.", "..####..", "...##...", "........"],
    2: ["........", "#..#..#.", "#.###.#.", "#######.", "#######.", ".#####..", "........", "........"],
    3: ["...#....", "..###...", ".#.#.#..", "...#....", "...#....", "...#....", "...#....", "........"],
}
TABLET = ["#.##.#.#", "........", ".#.##.#.", "........", "#.#.###.", "........", ".##.#.#.", "........", "#.#.#.##", "........"]


# ---------------------------------------------------------------------------------------------------------------------------------------
# block-style item models
# ---------------------------------------------------------------------------------------------------------------------------------------
DISPLAY = {"ground": {"translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},   # (VondstClient draws "ground" at 2x: bottom on the spot)
           "gui": {"rotation": [30, 225, 0], "scale": [0.9, 0.9, 0.9]},
           "thirdperson_righthand": {"translation": [0, 2.5, 0], "scale": [0.4, 0.4, 0.4]},
           "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [0.5, 0.5, 0.5]}}


def _uv(u, v, w, h):
    return [u, v, min(16, u + w), min(16, v + h)]


def blok(f, t, top=(0, 0), zij=(0, 8), tex="#t", boven=None):
    """A box; its top face shows the texture at `top` (or `boven` = another texture key), the other faces the side area."""
    dx, dy, dz = t[0] - f[0], t[1] - f[1], t[2] - f[2]
    su, sv = zij
    faces = {"up": {"uv": _uv(top[0], top[1], dx, dz), "texture": boven or tex}, "down": {"uv": _uv(su, sv, dx, dz), "texture": tex},
             "north": {"uv": _uv(su, sv, dx, dy), "texture": tex}, "south": {"uv": _uv(su, sv, dx, dy), "texture": tex},
             "east": {"uv": _uv(su, sv, dz, dy), "texture": tex}, "west": {"uv": _uv(su, sv, dz, dy), "texture": tex}}
    return {"from": list(f), "to": list(t), "faces": faces}


def plaat(f, t, voor=(0, 0), zij=(0, 12), tex="#t"):
    """A thin upright plate (thin along z): both big faces show the texture at `voor`."""
    dx, dy, dz = t[0] - f[0], t[1] - f[1], t[2] - f[2]
    e = blok(f, t, zij, zij, tex)
    e["faces"]["north"] = {"uv": _uv(voor[0], voor[1], dx, dy), "texture": tex}
    e["faces"]["south"] = {"uv": _uv(voor[0], voor[1], dx, dy), "texture": tex}
    return e


def _model(id, elementen, extra_tex=None):
    t = {"t": TEX + id, "particle": TEX + id}
    t.update(extra_tex or {})
    return {"textures": t, "elements": elementen, "display": DISPLAY}


def _steentje_model(n):
    if n == 17:   # pressed flat and wide by a giant thumb
        return [blok((3, 0, 4), (13, 2, 12)), blok((4, 0, 3), (12, 1, 4), (0, 8), (0, 8)), blok((4, 0, 12), (12, 1, 13), (0, 8), (0, 8))]
    if n == 11:   # small and round, with two tiny ears at the back
        return [blok((5, 0, 5), (11, 3, 11), (1, 0)), blok((6, 0, 4), (10, 2, 5), (0, 8), (0, 8)), blok((6, 0, 11), (10, 2, 12), (0, 8), (0, 8)),
                blok((4, 0, 6), (5, 2, 10), (0, 8), (0, 8)), blok((11, 0, 6), (12, 2, 10), (0, 8), (0, 8)),
                blok((5, 3, 5), (6, 4, 6), (0, 8), (0, 8)), blok((10, 3, 5), (11, 4, 6), (0, 8), (0, 8))]
    return [blok((4, 0, 4), (12, 3, 11)), blok((5, 0, 3), (11, 2, 4), (0, 8), (0, 8)), blok((5, 0, 11), (11, 2, 12), (0, 8), (0, 8)),
            blok((3, 0, 5), (4, 2, 10), (0, 8), (0, 8)), blok((12, 0, 5), (13, 2, 10), (0, 8), (0, 8))]


def modellen():
    """id -> (model json, texture image)."""
    m = {}
    for n in range(1, STEENTJES + 1):
        m[f"steentje_{n}"] = (_model(f"steentje_{n}", _steentje_model(n)), _steen_tex(n))
    steen = HAL_KLEUR[3]
    for n, teken in OPATEKEN.items():   # a standing slab of tuff with the mark on both faces
        m[f"opateken_{n}"] = (_model(f"opateken_{n}", [plaat((4, 0, 7), (12, 9, 9), (0, 0), (0, 10)), blok((5, 9, 7), (11, 10, 9), (0, 10), (0, 10))]),
                              _vlak_tex(steen, 0.10, 30 + n, teken, _maal(steen, 0.5)))
    klei = (0xB0, 0x6A, 0x48)
    m["tablet"] = (_model("tablet", [blok((4, 0, 3), (12, 1, 13), (0, 0), (8, 0)), blok((5, 1, 4), (11, 2, 12), (0, 0), (8, 0))]),
                   _vlak_tex(klei, 0.08, 40, TABLET, _maal(klei, 0.6)))
    grijs = (0x9A, 0x9A, 0xA2)
    m["brief"] = (_model("brief", [blok((3, 0, 5), (13, 1, 11), (0, 0), (0, 8))]),
                  _vlak_tex(grijs, 0.03, 41, ["#........#", ".#......#.", "..#....#..", "...#..#...", "....##....", "..........",
                                              "....rr...."], {"#": _maal(grijs, 0.7), "r": (0x6A, 0x6A, 0x70)}))
    rots = HAL_KLEUR[4]
    gat = ["..####..", ".#oooo#.", "#oo##oo#", "#o####o#", "#o####o#", "#oo##oo#", ".#oooo#.", "..####.."]
    m["boorgat"] = (_model("boorgat", [plaat((4, 4, 7), (12, 12, 9), (0, 0), (0, 10))]),
                    _vlak_tex(rots, 0.12, 42, gat, {"#": _maal(rots, 0.75), "o": _maal(rots, 0.45)}))
    m["glimzwam"] = (_model("glimzwam", [blok((7, 0, 7), (9, 4, 9), (8, 8), (8, 8)), blok((4, 4, 4), (12, 6, 12), (0, 0), (0, 8)),
                                         blok((5, 6, 5), (11, 7, 11), (0, 0), (0, 8)), blok((2, 0, 9), (3, 2, 10), (8, 8), (8, 8)),
                                         blok((1, 2, 8), (4, 3, 11), (0, 0), (0, 8))]),
                     _vlak_tex((0x5A, 0xD8, 0xE8), 0.10, 43, ["........", "..+..+..", "........", ".+...+..", "........", "...+...+",
                                                              "........", ".+......"], (0xD8, 0xFF, 0xFF)))
    # (the stem area: pale) - one texture: cap colours at the top half, the stem from (8,8)
    tex = m["glimzwam"][1]
    _ruis(tex, (8, 8, 16, 16), (0xD8, 0xD2, 0xC0), 0.05, 44)
    wortel = (0x8A, 0x70, 0x58)
    m["steenwortel"] = (_model("steenwortel", [blok((6, 0, 6), (10, 3, 10), (0, 0), (0, 8)), blok((7, 3, 7), (9, 5, 9), (0, 0), (0, 8)),
                                               blok((5, 5, 7), (7, 7, 8), (8, 0), (8, 0)), blok((9, 5, 8), (11, 7, 9), (8, 0), (8, 0)),
                                               blok((7, 5, 8), (9, 8, 9), (8, 0), (8, 0))]),
                        _vlak_tex(wortel, 0.12, 45))
    _ruis(m["steenwortel"][1], (8, 0, 16, 8), (0x7A, 0x9A, 0x58), 0.10, 46)   # (the leaves)
    vis = (0x6A, 0xE4, 0xF4)
    m["glimvis"] = (_model("glimvis", [blok((4, 0, 6), (11, 4, 10), (0, 0), (0, 8)), blok((11, 1, 7), (13, 3, 9), (8, 0), (8, 0)),
                                       blok((13, 0, 7), (14, 4, 9), (8, 0), (8, 0)), blok((6, 4, 7), (9, 5, 9), (8, 0), (8, 0))]),
                    _vlak_tex(vis, 0.08, 47, [], vis))
    for x, y in ((1, 9), (1, 10), (2, 9), (2, 10)):   # (an eye on the sides)
        m["glimvis"][1].putpixel((x, y), (0x20, 0x30, 0x40, 255))
    _ruis(m["glimvis"][1], (8, 0, 16, 8), (0xF0, 0xFF, 0xA0), 0.08, 48)
    kiezel = (0x9A, 0x9C, 0xA8)
    m["kiezel"] = (_model("kiezel", [blok((5, 0, 5), (11, 2, 10)), blok((6, 2, 6), (10, 3, 9))]),
                   _vlak_tex(kiezel, 0.06, 49, ["........", ".+....+.", "...+....", "......+.", ".+......", "....+...", "........"],
                             (0xFF, 0xFF, 0xE8)))
    wol = (0xEE, 0xE8, 0xDC)
    m["wol"] = (_model("wol", [blok((5, 0, 5), (11, 3, 11), (0, 0), (0, 8)), blok((6, 3, 6), (10, 4, 10), (0, 0), (0, 8)),
                               blok((10, 1, 9), (13, 2, 10), (0, 0), (0, 8))]),
                _vlak_tex(wol, 0.06, 50))
    return m


MODELLEN = list(modellen().keys())


def assets(w, a):
    """Writes the items, models and textures (w = the json writer, a = assets/guhs)."""
    for id, (model, img) in modellen().items():
        w(os.path.join(a, "items", f"vr_zone10_vd_{id}.json"), {"model": {"type": "minecraft:model", "model": f"guhs:item/vr_zone10_vd_{id}"}})
        w(os.path.join(a, "models", "item", f"vr_zone10_vd_{id}.json"), model)
        p = os.path.join(a, "textures", "item", "vadsrijk", "vondst", f"zone10_{id}.png")
        os.makedirs(os.path.dirname(p), exist_ok=True)
        img.save(p)


# ---------------------------------------------------------------------------------------------------------------------------------------
# the looks (VondstLook) and their texts
# ---------------------------------------------------------------------------------------------------------------------------------------
# short real place names (the map: hall jsons PL/hal1..hal7, the halls' names; checked against the written tiles 2026-12-04)
STEENTJE_PLEK = {1: "De Vluchthoek", 2: "de poortmond", 3: "de lampenkroon boven Onderdak", 4: "onder De Duistere Steiger", 5: "het Vleermuizeneiland",
                 6: "achter de waterval", 7: "de mijnbel op terras 82", 8: "onderin De Put", 9: "de kier van Schacht 13", 10: "Koning Ikwil de Derde",
                 11: "het Keukentje", 12: "de schaal van de Eerste Koning", 13: "de hartbrug", 14: "de nis van De Kristalreus",
                 15: "boven op De Zuiltrap", 16: "de lavagracht onder de kade", 17: "het Duimtuintje", 18: "de stapel TE VERZENDEN",
                 19: "het kattenluik", 20: "de poorttoren", 21: "De Platte Top"}
# per find kind: spot -> name
VONDST_PLEK = {
    "spoor": {1: "de galerij bij Onderdak", 2: "halverwege de galerij", 3: "halverwege de galerij", 4: "onderaan de galerij"},
    "opateken": {1: "de Spaarschacht (terras 46)", 2: "Schacht 13 (terras 58)", 3: "de smidse (terras 70)"},
    "tablet": {1: "de tweede oude poort", 2: "de eerste oude poort", 3: "de zijvloer achter de tweede poort", 4: "de zijvloer bij het Keukentje",
               5: "het wachthuisje", 6: "het Keukentje", 7: "de derde oude poort"},
    "boorgat": {1: "de stemkristallen", 2: "het kampvuur van de kathedraal", 3: "het reuzenbed", 4: "de westelijke boortoren", 5: "de noordrand",
                6: "de noordoostelijke boortoren", 7: "de oostrand", 8: "de zuidoostelijke boortoren"},
    "nest": {1: "de westkant van De Platte Top", 2: "de zuidwestkant van De Platte Top", 3: "de zuidkant van De Platte Top"},
    "glimzwam": {1: "het Zwammenwoud", 2: "het Zwammenwoud", 3: "het Zwammenwoud", 4: "het Zwammenwoud", 5: "het Zwammenwoud"},
    "steenwortel": {1: "de Spaarschacht (terras 46)", 2: "de Spaarschacht (terras 46)"},
    "glimvis": {1: "De Duistere Steiger", 2: "De Duistere Steiger", 3: "het steigertje bij het Zwammenwoud", 4: "de waterval",
                5: "het Vleermuizeneiland"},
    "erts": {1: "de smidse (terras 70)", 2: "terras 70, westkant", 3: "De Lichtschacht (terras 82)", 4: "De Bovenste Trede (terras 94)",
             5: "terras 70, zuidkant"},
}
# per find kind: (objective, model, colour, scale, stand, tip)
VONDST = {
    "spoor": ("teller:zone10_spoor", "wol", "E8E0D0", 1.0, "ligt", "plukje wol oprapen"),
    "opateken": ("teller:zone10_opateken", "opateken_1", "FFFFFF", 1.0, "grond", "teken bekijken"),
    "tablet": ("teller:zone10_tablet", "tablet", "C8A070", 1.2, "ligt", "kleitablet oprapen"),
    "boorgat": ("teller:zone10_boorgat", "boorgat", "7ADC5A", 1.0, "muur", "boorgat dichtmaken met gloeimos"),
    "nest": ("teller:zone10_nest", "", "C07040", 1.0, "ligt", "drakennest bekijken"),
    "glimzwam": ("guhs:vr_zone10_npc_glimzwam", "glimzwam", "9AF0FF", 1.2, "ligt", "glimzwam plukken"),
    "steenwortel": ("guhs:vr_zone10_npc_steenwortel", "steenwortel", "C8A070", 1.2, "ligt", "steenwortel opgraven"),
    "glimvis": ("guhs:vr_zone10_npc_glimvis", "glimvis", "7AE0FF", 1.0, "zweef", "glimvis vangen"),
    "erts": ("guhs:vr_zone10_npc_zingend_erts", "", "C89AFF", 1.0, "ligt", "zingend erts hakken"),
}
# per spot: own values (the written tiles: a spot on a slab, in a solid block, beside a wall)
VONDST_PLEK_EXTRA = {
    "spoor_1": {"hoog": 1.0}, "spoor_2": {"hoog": 0.5}, "spoor_3": {"hoog": 0.5}, "spoor_4": {"hoog": 0.5},
    "opateken_1": {"stand": "muur", "dz": -0.58, "hoog": 0.5},   # (carved into the north face of the rock block on its spot)
    "opateken_2": {"item": ITEM + "opateken_2"}, "opateken_3": {"item": ITEM + "opateken_3"},
    "steenwortel_2": {"hoog": 0.07},
    "boorgat_1": {"dz": 0.44, "hoog": 0.5}, "boorgat_2": {"dz": 0.44, "hoog": 0.5}, "boorgat_3": {"dz": 0.44, "hoog": 0.5},
    "boorgat_4": {"dz": -0.44, "hoog": 0.5}, "boorgat_5": {"dz": -0.44, "hoog": 0.5}, "boorgat_6": {"stand": "zweef", "hoog": 0.4},
    "boorgat_7": {"dx": 0.44, "hoog": 0.5, "draai": 90}, "boorgat_8": {"dz": 0.44, "hoog": 0.5},
    "glimvis_1": {"hoog": 0.6}, "glimvis_2": {"hoog": 0.6}, "glimvis_3": {"hoog": 0.6}, "glimvis_4": {"hoog": 0.6}, "glimvis_5": {"hoog": 0.6},
    "erts_1": {"hoog": 1.0}, "erts_2": {"hoog": 1.0}, "erts_3": {"hoog": 1.0}, "erts_4": {"hoog": 1.0}, "erts_5": {"hoog": 1.0},
}
# the melds done at several spots (Z10Haken.PLEKKEN): meld -> (tip, {spot: name}); "kiezels" is clicked (an object), the rest: walk there
PLEK_MELD = {
    "zone10:dekens": ("deken neerleggen (loop naar het bed)", {"zone10_bed_1": "het eerste stapelbed", "zone10_bed_2": "het middelste stapelbed",
                                                             "zone10_bed_3": "het laatste stapelbed"}),
    "zone10:wissel": ("kristallen wisselen (loop naar de kar)", {"zone10_kar_1": "de smidse (terras 70)", "zone10_kar_2": "Schacht 13 (terras 58)",
                                                                "zone10_kar_3": "het ploeghuis (terras 82)"}),
    "zone10:sokkel": ("opschrift lezen (loop naar de sokkel)", {"zone10_koningsvoet_1": "de eerste koning van de laan",
                                                               "zone10_koningsvoet_2": "de tweede koning", "zone10_koningsvoet_3": "de derde koning",
                                                               "zone10_koningsvoet_4": "de vierde koning", "zone10_koningsvoet_5": "de vijfde koning",
                                                               "zone10_koningsvoet_6": "de zesde koning"}),
    "zone10:boor": ("boor stilleggen (loop naar de voet van de toren)", {"zone10_boortoren_1": "de westelijke boortoren",
                                                                        "zone10_boortoren_2": "de noordoostelijke boortoren",
                                                                        "zone10_boortoren_3": "de zuidoostelijke boortoren"}),
    "zone10:sporenpotje": ("sporenpotje neerzetten (loop erheen)", {"zone10_sporenpot_1": "de noordwestkant van het Zwammenwoud",
                                                                   "zone10_sporenpot_2": "het midden van het Zwammenwoud",
                                                                   "zone10_sporenpot_3": "de noordoostkant van het Zwammenwoud",
                                                                   "zone10_sporenpot_4": "de noordoosthoek van het Zwammenwoud"}),
    "zone10:kiezels": ("glimmende kiezel oprapen", {"zone10_kiezel_1": "onder De Duistere Steiger", "zone10_kiezel_2": "de smokkelkade",
                                                   "zone10_kiezel_3": "de waterval"}),
    "zone10:lunch": ("lunchtrommel neerzetten (loop erheen)", {"zone10_lunch_1": "de smidse (terras 70)", "zone10_lunch_2": "Schacht 13 (terras 58)",
                                                              "zone10_lunch_3": "de Spaarschacht (terras 46)"}),
    "zone10:kisten": ("kist verstoppen (loop erheen)", {"zone10_kist_1": "de Spaarschacht", "zone10_kist_2": "de Spaarschacht",
                                                       "zone10_kist_3": "de Spaarschacht", "zone10_kist_4": "achterin de Spaarschacht"}),
    "zone10:bok": ("onder de bok gaan staan en roepen (loop erheen)", {"zone10_bok_1": "de richel bij Steil", "zone10_bok_2": "de noordelijke richel",
                                                                      "zone10_bok_3": "de zuidelijke richel", "zone10_bok_4": "de westelijke richel"}),
    "zone10:smeer": ("smeren (blijf even staan)", {"zone10_knarretje": "Knarretje", "zone10_kattenluik": "het kattenluik"}),
    "zone10:koekjes": ("koekjes uitdelen (loop erheen)", {"zone10_vluchthoek": "De Vluchthoek"}),
}
PLEK_MELD_ITEM = {"zone10:kiezels": ("kiezel", 1.2)}
# the objectives done at one spot (a meld or a "poi:" area): a mark and what to do there ("Hier: <tip>"); "flapoor" is clicked (an object)
EEN_PLEK = {
    "zone10:lichtspoor": "het spoor van glimvissen volgen (zwem of vaar erheen)",
    "zone10:roer": "linksom roeren in de reuzenketel (loop erheen)",
    "zone10:flapoor": "Flapoor oppakken",
    "zone10:loslaten": "de glimvissen vrijlaten (loop naar de steiger)",
    "zone10:holte": "achter het water de holte in zwemmen",
    "zone10:staking": "meedoen met de staking (loop erheen)",
    "zone10:inspectie": "stilstaan en doen of je hakt (loop erheen)",
    "zone10:lorrielijn": "de bel luiden en instappen (loop erheen)",
    "zone10:koor": "meezingen met het koor (loop erheen)",
    "zone10:kerf": "kijken hoe Bikkel kerft (loop naar de wand)",
    "zone10:puin": "het puin wegruimen (loop erheen)",
    "zone10:hiel": "op de oude manier kloppen (loop naar het deurtje)",
    "zone10:krijtje": "de tekening bekijken (loop erheen)",
    "zone10:lege_sokkel": "op de lege sokkel kijken (loop erheen)",
    "zone10:tablet": "de tabletten neerleggen (loop naar de lessenaar)",
    "zone10:aflossing": "op de plek van Nogsteeds staan, 10 tellen",
    "zone10:vaandel": "het vaandel ophangen (loop erheen)",
    "zone10:nagel": "de nagelsplinter uittrekken (loop erheen)",
    "zone10:hart_klaar": "het Bergeshart opvrolijken",
    "zone10:hartslag": "wachten op de brug",
    "zone10:zing": "de rups loszingen (loop erheen)",
    "zone10:sluip": "uit de lichtbundels blijven en naar binnen sluipen",
    "zone10:meter": "De Grote Meter bekijken (loop erheen)",
    "zone10:dictaat": "lezen wat er op het bureau ligt (loop erheen)",
    "zone10:buizenpost": "in de buizenpost stappen (loop erheen)",
    "zone10:salamander": "het salamandertje terugbrengen (loop erheen)",
    "zone10:raid_klaar": "met je vrienden de raid in (bij Verzetsheraut Fluister)",
    "zone10:ringsloten": "je Keizersringen in de sloten leggen (loop erheen)",
    "zone10:afscheid": "afscheid nemen (loop naar het plein)",
    "zone10:bordje": "het bordje neerzetten (loop erheen)",
    "zone10:mand": "de mand neerzetten (loop erheen)",
    "zone10:meevaren": "in de smokkelboot stappen (loop naar het rooster)",
    "zone10:terugvaren": "terugvaren met de smokkelboot",
    "poi:zone10_vergeten_trap": "de vergeten trap af",
    "poi:zone10_schaal": "via de mantelplooien naar de schaal klimmen",
    "poi:zone10_platte_top": "met De Lichtschacht naar boven",
    "poi:zone10_poorttoren": "de noordelijke poorttoren op klimmen",
    "poi:zone10_voorraadkamer": "door de derde poort naar binnen",
    "poi:zone10_knarretje": "Knarretje zoeken in de zijgang",
    "poi:zone10_rups": "het gloeiende spoor omhoog volgen",
}
# the objectives that are a click on a person: a mark over his head and "Hier: <tip>"; sokken and poort go to the nearest / next one
NPC_MELD = {
    "zone10:wachtwoord": "het wachtwoord zeggen (klik op Dichtbij)",
    "zone10:raadsel": "het wachtwoord raden (klik op Dichtbij)",
    "zone10:wachtersoep": "de soep geven (klik op Nogsteeds)",
    "zone10:pakje": "het pakje geven (klik op Moos)",
    "zone10:vleermuissok": "de warme sok geven (klik op Moeder Vlerk)",
    "zone10:kaarsvet": "de soep en het lampje geven (klik op Kaarsvet)",
    "zone10:sokken": "sokken geven (klik op hem)",
    "zone10:poort": "het raadsel van de poort oplossen (klik op het beeld)",
}
SOK_PLEK = {"zone10_duister": "Schipper Duister", "zone10_bikkel": "Oude Bikkel", "zone10_hamerteen": "Smid Hamerteen", "zone10_zoemtoon": "Hartwachtster Zoemtoon",
            "zone10_stoffer": "Juffrouw Stoffer", "zone10_nogsteeds": "Wachter Nogsteeds"}
POORT_PLEK = {"zone10_poortbeeld_1": "de eerste oude poort", "zone10_poortbeeld_2": "de tweede oude poort", "zone10_poortbeeld_3": "de derde oude poort"}
# the games of the slice spelen (a star): where you play them
SPEL = {"zone10spel:lorrierace:ster": "de lorriebaan rijden (bij Lorriemeester Remmeloos)", "zone10spel:echospel:ster": "het Echospel doen (bij de koningsvoeten)",
        "zone10spel:kristalstemmen:ster": "de kristallen stemmen (bij de stemkristallen)", "zone10spel:koekjespers:ster": "koekjes drukken (bij de kleinste pers)"}
# the letters (ga2): an object you click while the quest wants them; spot -> name
BRIEF_PLEK = {"meetlat": "het ploeghuis (terras 82)", "vingerhoed": "de patrouilleboot bij het rooster", "kladje": "De Meterzaal",
              "krabbel": "het kattenluik", "brie_liegt": "de Koekjespers"}
KLEUR_STEENTJE = "FFD8A0"


def looks(vondst_ids):
    """data/guhs/vadsrijk/vondsten/zone10.json. vondst_ids: kind -> [n, ...] (Z10VerhaalPlekken)."""
    o = {}
    for soort, (doel, model, kleur, schaal, stand, _tip) in VONDST.items():
        e = {"item": ITEM + model if model else "", "stand": stand, "kleur": kleur, "schaal": schaal}
        plek = {}
        for n in vondst_ids.get(soort, []):
            x = VONDST_PLEK_EXTRA.get(f"{soort}_{n}")
            if x:
                plek[f"{soort}_{n}"] = dict(x)
        if plek:
            e["plek"] = plek
        o[doel] = e
    for doel, (_tip, _namen) in PLEK_MELD.items():
        it = PLEK_MELD_ITEM.get(doel)
        o[doel] = {"item": ITEM + it[0], "stand": "ligt", "kleur": "FFF0A0", "schaal": it[1]} if it else {"item": "", "kleur": "FFD84A", "vanzelf": True}
    for doel in EEN_PLEK:
        o[doel] = {"item": "", "kleur": "FFD84A", "vanzelf": True}
    for doel in NPC_MELD:
        o[doel] = {"item": "", "kleur": "FFD84A", "hoog": 1.0, "vanzelf": True}
    for doel in SPEL:
        o[doel] = {"item": "", "kleur": "FFD84A", "vanzelf": True}
    o["zone10:flapoor"] = {"item": "guhs:knuffel_asguh", "stand": "ligt", "kleur": "C8C8D0", "schaal": 0.7}
    o["zone10:brief"] = {"item": ITEM + "brief", "stand": "ligt", "kleur": "B0B0C0", "schaal": 1.1}
    # the 21 Gelukssteentjes: as an objective (ga3: + De Gelukswand when you carry some) and as marks without a quest ("altijd")
    steen = {"item": ITEM + "steentje_1", "stand": "ligt", "kleur": KLEUR_STEENTJE, "schaal": 1.3,
             "plek": {f"steentje_{n}": {"item": ITEM + f"steentje_{n}"} for n in range(1, STEENTJES + 1)}}
    for n, h in ((5, 0.07), (8, 0.07), (9, 0.07)):   # (on the carpet of the nest, on a rail)
        steen["plek"][f"steentje_{n}"]["hoog"] = h
    o["zone10:steentje"] = steen
    wand = dict(steen, plek=dict(steen["plek"]))
    wand["plek"]["wand"] = {"item": "", "stand": "muur", "hoog": 1.0}
    o["zone10:gelukswand"] = wand
    return o


def teksten(vondst_ids):
    t = {}
    v = "vadsrijk.vondst."
    for soort, (doel, _m, _k, _s, _st, tip) in VONDST.items():
        d = doel.replace(":", ".")
        t[f"{v}tip.{d}"] = tip
        for n in vondst_ids.get(soort, []):
            t[f"{v}plek.{d}.{soort}_{n}"] = VONDST_PLEK[soort][int(n)]
    for doel, (tip, namen) in PLEK_MELD.items():
        d = doel.replace(":", ".")
        t[f"{v}tip.{d}"] = tip
        for spot, naam in namen.items():
            t[f"{v}plek.{d}.{spot}"] = naam
    for doel, tip in EEN_PLEK.items():
        t[f"{v}tip.{doel.replace(':', '.')}"] = tip
    t[f"{v}tip.zone10.brief"] = "grauwe brief oprapen"
    for id, naam in BRIEF_PLEK.items():
        t[f"{v}plek.zone10.brief.{id}"] = naam
    for doel, tip in list(NPC_MELD.items()) + list(SPEL.items()):
        t[f"{v}tip.{doel.replace(':', '.')}"] = tip
    for id, naam in SOK_PLEK.items():
        t[f"{v}plek.zone10.sokken.{id}"] = naam
    for id, naam in POORT_PLEK.items():
        t[f"{v}plek.zone10.poort.{id}"] = naam
    t[f"{v}tip.zone10.steentje"] = "Gelukssteentje oprapen"
    t[f"{v}tip.zone10.gelukswand"] = "Gelukssteentje oprapen"
    for n in range(1, STEENTJES + 1):
        t[f"{v}plek.zone10.steentje.steentje_{n}"] = STEENTJE_PLEK[n]
        t[f"{v}plek.zone10.gelukswand.steentje_{n}"] = STEENTJE_PLEK[n]
    t[f"{v}plek.zone10.gelukswand.wand"] = "De Gelukswand"
    for id in MODELLEN:
        t[f"item.guhs.vr_zone10_vd_{id}"] = {"brief": "Grauwe brief", "tablet": "Kleitablet", "boorgat": "Boorgat", "glimzwam": "Glimzwam",
                                             "steenwortel": "Steenwortel", "glimvis": "Glimvis", "kiezel": "Glimmende kiezel",
                                             "wol": "Plukje wol"}.get(id) or (f"Gelukssteentje {id[9:]}" if id.startswith("steentje_")
                                                                              else f"Teken van opa {id[9:]}")
    return t


# ---------------------------------------------------------------------------------------------------------------------------------------
# PL/verhaal.json: story spots moved onto real floors (checked on the written tiles, 2026-12-04)
# ---------------------------------------------------------------------------------------------------------------------------------------
VONDST_NOTITIE = ("GENERATED by tools/features/zone10_verhaal/vindbaar10.py (slice verhaal, z10-steentjes): story spots on real floors. The four goats "
                  "of rq_rotsbok were 7 to 16 blocks above any floor (the meld needs you within 5 up/down: never done); now ledges 4 above the "
                  "walkable flank. The choir spot of di4 hung over the edge of terrace 82.")
PLEKKEN = {"zone10_bok_1": [5723, 94, -2989], "zone10_bok_2": [5719, 94, -3000], "zone10_bok_3": [5728, 94, -2969], "zone10_bok_4": [5704, 94, -2977],
           "zone10_koor_plek": [5204, 82, -2942]}


def plekken_json():
    return {"_": VONDST_NOTITIE, "gebouwd": False, "plekken": PLEKKEN}
