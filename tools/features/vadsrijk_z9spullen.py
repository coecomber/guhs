"""
Zone 9 Het Opengeslagen Boek, slice spullen (Java: feature/vadsrijk/zone9/spullen): clothes, hats, deco. Texts: Dutch, en_us the same Dutch.

  HOOFD    hats of the Kledingkast (Cosmetica ACCESSOIRE, drawn by kleding/client/KledingLaag): items/vr_t_kleding_accessoire_z9_<id>.json
  KLEREN   worn elsewhere on the body (zone9/spullen/client/Z9KlerenLaag): items/vr_z9_kleren_<model>.json
  SIER     deco blocks guhs:vr_z9_sier_<id> (zone9/spullen/Z9Sier): textures, models, block states, items, loot, tags

Item space of the wearables: head px x 4..12, y 0..8, z 4..12 (front = north, z 4); body and legs: the neck/hip at (8, 0, 8), y down to -12.
Standalone (from the project root): python tools/features/vadsrijk_z9spullen.py
"""
import json
import os

from PIL import Image

RES = os.path.join("src", "main", "resources")
A = os.path.join(RES, "assets", "guhs")
D = os.path.join(RES, "data")
TI = os.path.join(A, "textures", "item", "vr_z9_spullen")
TB = os.path.join(A, "textures", "block", "z9sier")
P = "vadsrijk.z9spullen."

# ---------------------------------------------------------------------------------------------------------------- texts
# id: (name, how to get it)
HOOFD = {
    "staartlint": ("Staartlint", "Breng de slotregel van De Toren met de Vlecht terug."),
    "slaapmuts": ("Slaapmuts van Doornguhsje", "Een geheimpje... ergens ligt iemand nog vijf minuutjes."),
    "guhbinhoed": ("Guhbins Hoed", "Breng de slotregel van Guhbin Hood terug."),
    "rodekap": ("Rode Kap", "Breng de slotregel van Roodguhpje terug."),
    "papierenkroon": ("Papieren Kroon", "Breng de slotregel van De Kikkerblub terug."),
    "snavel": ("Kartonnen Snavel", "Breng de slotregel van Het Lelijke Guhje terug."),
}
KLEREN = {
    "muiltje": ("Elastieken Muiltje", "Breng de slotregel van Guhcinderella terug.", "Past iedereen. Het andere ligt nog op de trap."),
    "linkerlaarzen": ("Linkerlaarzen", "Breng de slotregel van De Gelaarsde Guh terug.", "Twee stuks. Allebei links."),
    "onderbroek": ("Onderbroek met Hartjes", "Breng de slotregel van De Kleren van de Guheizer terug.", "Over je kleren. Zo hoort het."),
    "naamkaartje": ("Naamkaartje HALLO", "Breng de slotregel van Repelguhtje terug.", "De rest van je naam blijft geheim."),
    "zwanenvleugels": ("Zwanenvleugels", "Kijk in het Spiegelwater.", "Ze staan je. Iedereen staat ze."),
}
# id: (name, the line under it in the tooltip)
SIER = {
    "staarttouw": ("Staarttouw", "Van echt staarthaar. Kriebelt."),
    "kussen": ("Nog Vijf Minuutjes", "Een sierkussen. De vijf minuutjes zijn nog niet op."),
    "wafelmuur": ("Wafelmuur", "Houdt de wolf tegen. De trek niet."),
    "peperkoekmuur": ("Peperkoekmuur", "Twee keer gebakken, voor de zekerheid."),
    "kaasmuur": ("Kaasmuur", "Met gaten. Dat zijn de ramen."),
    "groepsfoto": ("Groepsfoto", "Roodguhpje, oma, de wolf en de jager. Iedereen keek, behalve oma: de soep."),
    "handspiegeltje": ("Handspiegeltje", "Ook eerlijk, maar wat kleiner."),
    "handdoekje_nat": ("Handdoekje van Nat", "Eén van zeven."),
    "handdoekje_natter": ("Handdoekje van Natter", "Eén van zeven."),
    "handdoekje_natst": ("Handdoekje van Natst", "Eén van zeven. Druipt."),
    "handdoekje_plons": ("Handdoekje van Plons", "Eén van zeven."),
    "handdoekje_spetter": ("Handdoekje van Spetter", "Eén van zeven."),
    "handdoekje_drup": ("Handdoekje van Drup", "Eén van zeven."),
    "handdoekje_handdoek": ("Handdoekje van Handdoek", "Eén van zeven. Het enige dat droog is."),
    "eerste_sok": ("De Eerste Sok", "Het eerste stuk dat iedereen kan zien. Links. Rechts is nog in gedachten."),
    "gouden_draad": ("Gouden Draad", "Gesponnen van stro. Loopt vanzelf door naar het volgende stukje draad."),
    "zakdoek": ("Zakdoek Maat Wolf", "Ruikt naar soep en natte wolf."),
    "boekensteun": ("Boekensteun", "Houdt drie verhalen tegelijk overeind."),
    "leeslint": ("Leeslint", "Dan weet je waar je gebleven was. Bij de kaas."),
    "kaftgordijn": ("Kaftgordijn", "Dicht is het uit. Open is het er eens."),
    "inktpotlamp": ("Inktpotlamp", "Schrijf hem niet leeg."),
}
TITELS = {
    "vr_z9_verteller": ("Verteller", "Breng in Het Opengeslagen Boek elk einde terug."),
    "vr_z9_lezer": ("Lezer van Kleine Lettertjes", "Vind alle verloren slotzinnen."),
    "vr_z9_uitslaper": ("Uitslaper", "Een geheimpje... ssst."),
    "vr_z9_vierde_bigguh": ("Vierde Bigguh", "Zorg dat er genoeg huis is voor iedereen."),
    "vr_z9_vrolijke_bende": ("Van de Vrolijke Bende", "Leer iemand geven in plaats van bewaren."),
}


def teksten():
    t = {}
    for k, (naam, bron) in HOOFD.items():
        t["vadsrijk.kleding.ding.accessoire.z9_" + k] = naam
        t["vadsrijk.kleding.ding.accessoire.z9_" + k + ".bron"] = bron
    for k, (naam, bron, grap) in KLEREN.items():
        t[P + "kleren." + k] = naam
        t[P + "kleren." + k + ".bron"] = bron
        t[P + "kleren." + k + ".grap"] = grap
    for k, (naam, regel) in SIER.items():
        t["block.guhs.vr_z9_sier_" + k] = naam
        t[P + "sier." + k] = regel
    for k, (naam, hint) in TITELS.items():
        t["gui.guhs.titels.naam." + k] = naam
        t["gui.guhs.titels.hint." + k] = hint
    t.update({
        "vadsrijk.kleding.tab.kleren": "Kleren",
        P + "kleren.nieuw": "Nieuw in je Kledingkast, bij Kleren: %s! Druk op O.",
        P + "kleren.leeg": "Hier komen kleren voor je voeten, je benen en je borst. Je kunt ze allemaal tegelijk dragen.",
        P + "kleren.plek.voeten": "Voeten",
        P + "kleren.plek.benen": "Benen",
        P + "kleren.plek.borst": "Borst",
        P + "kleren.uit": "Uit",
        P + "sier.thuis": "Per post naar huis gestuurd: %s",
        P + "sier.aantal": "%sx %s",
    })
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


def _tex(naam, fn, n=16, waar=TI):
    os.makedirs(waar, exist_ok=True)
    im = Image.new("RGBA", (n, n))
    for y in range(n):
        for x in range(n):
            c = _hex(fn(x, y))
            im.putpixel((x, y), tuple(c) if len(c) == 4 else (*c, 255))
    im.save(os.path.join(waar, naam + ".png"))


LETTERS = {"A": "757.5.5", "B": "65656", "C": "34443", "D": "65556", "E": "74647", "F": "74644", "G": "34553", "H": "55755", "I": "72227", "J": "11152",
           "K": "55655", "L": "44447", "M": "57755", "N": "65555", "O": "75557", "P": "75744", "Q": "75571", "R": "75655", "S": "74717", "T": "72222",
           "U": "55557", "V": "55552", "W": "55775", "X": "55255", "Y": "55222", "Z": "71247", "5": "74717", "0": "75557", " ": "00000"}
LETTERS["A"] = "75755"


def _woord(px, tekst, x0, y0, kleur, stap=4):
    """3x5 letters into the pixel dict px."""
    for i, ch in enumerate(tekst):
        for y, rij in enumerate(LETTERS[ch]):
            for x in range(3):
                if int(rij) >> (2 - x) & 1:
                    px[(x0 + i * stap + x, y0 + y)] = kleur


def _uit(px, basis):
    return lambda x, y: px.get((x, y)) or basis(x, y)


def _stof(c, s, vouw=0.05):
    """Woven cloth."""
    return lambda x, y: _kl(c, 0.96 + 0.06 * _r(x, y, s) - (0.04 if (x + y) % 2 else 0) - (vouw if (x + y // 4) % 7 == 0 else 0))


def _vlak(c, s, ruis=0.06):
    return lambda x, y: _kl(c, 1 - ruis / 2 + ruis * _r(x // 2, y, s))


def _veer(x, y):
    f = 0.93 + 0.06 * _r(x, y, 31)
    if (x + y // 2) % 4 == 0:
        f -= 0.07
    return _kl(0xFDFBFF, f) if y < 14 else _kl(0xE6E4F4, f)


def _haar(c, s):
    """A plait seen from any side: slanting strands."""
    def f(x, y):
        v = (x + y) % 8 if (x // 8) % 2 == 0 else (y - x) % 8
        return _kl(c, (0.78, 0.90, 1.0, 1.06, 1.06, 1.0, 0.90, 0.80)[v] * (0.97 + 0.05 * _r(x, y, s)))
    return f


def _goud(x, y):
    return _kl(0xF2BE3C, 0.90 + 0.10 * _r(x // 2, y // 2, 5) + (0.14 if (x - y) % 9 == 0 else 0))


def _hout(c, s):
    return lambda x, y: _kl(c, 0.9 + 0.1 * _r(x // 5, y, s) - (0.10 if y % 4 == 3 else 0))


def _hartjes(basis, hart, stap=8):
    vorm = [".#.#.", "#####", "#####", ".###.", "..#.."]

    def f(x, y):
        xx, yy = (x + (stap // 2 if (y // stap) % 2 else 0)) % stap, y % stap
        if yy < len(vorm) and xx < len(vorm[0]) and vorm[yy][xx] == "#":
            return _kl(hart, 0.95 + 0.08 * _r(x, y, 8))
        return _stof(basis, 9, 0.03)(x, y)
    return f


def texturen_kleren():
    _tex("lint_roze", _stof(0xFF9CC8, 1))
    _tex("lint_rand", _stof(0xFFE2F0, 2))
    _tex("muts_roze", lambda x, y: _kl(0xFFF4C8, 1) if ((x + 2) % 8, (y + (4 if (x + 2) // 8 % 2 else 0)) % 8) in ((2, 2), (3, 2), (2, 3), (3, 3)) else _stof(0xF6A6C4, 3)(x, y))
    _tex("bont", lambda x, y: _kl(0xFFFFFF, 0.90 + 0.10 * _r(x, y, 4)))
    px = {}
    _woord(px, "SSST", 9, 5, (255, 255, 255))
    for x in range(32):
        for y in (0, 1, 14, 15):
            px[(x, y)] = _kl(0x4C3A86, 1)
    _tex("ssst", _uit(px, _stof(0x6E58B0, 5)), 32)
    _tex("vilt_groen", _stof(0x2F7A3A, 6, 0.07))
    _tex("vilt_donker", _stof(0x23602E, 7, 0.07))
    _tex("leer", _vlak(0x7A4E2A, 8))
    _tex("veer_wit", _veer)
    _tex("rood", _stof(0xC8283A, 10, 0.07))
    _tex("rood_donker", _stof(0xA01E30, 11, 0.07))
    _tex("wit", _stof(0xF6F2F0, 12))
    px = {}   # a paper crown, coloured in with felt pen
    for cx, c in ((4, 0xE04868), (12, 0x4A90E0), (20, 0x58B060), (28, 0xE04868)):
        for dx, dy in ((0, -2), (-1, -1), (0, -1), (1, -1), (-2, 0), (-1, 0), (0, 0), (1, 0), (2, 0), (-1, 1), (0, 1), (1, 1), (0, 2)):
            px[(cx + dx, 24 + dy)] = _kl(c, 0.95 + 0.1 * _r(cx + dx, dy + 5, 13))
    _tex("kroonpapier", _uit(px, lambda x, y: _kl(0xF6DC70, 0.95 + 0.07 * _r(x // 2, y, 14) - (0.10 if (x * 3 + y * 5) % 23 == 0 else 0))), 32)
    _tex("papier", _vlak(0xF4EEDC, 15))
    _tex("nietje", _vlak(0xB0B4C0, 16))
    _tex("karton", lambda x, y: _kl(0xC89A62, 0.94 + 0.06 * _r(x // 4, y, 17) - (0.05 if y % 5 == 4 else 0)))
    _tex("kartonrand", lambda x, y: _kl(0xB0824C if (x // 1 + (y % 2)) % 2 else 0xDCB47C, 1))
    _tex("oranje", _vlak(0xF09838, 18, 0.08))
    _tex("elastiek", lambda x, y: _kl(0xF4F0F0 if x % 3 else 0xD8D0D8, 1))
    _tex("laars", _vlak(0xB8662A, 19, 0.10))
    _tex("laarsrand", _stof(0xE8A03C, 20))
    _tex("zool", _vlak(0x4A2E1C, 21))
    px = {}
    _woord(px, "L", 6, 4, _kl(0xFFF0B0, 1))
    _tex("laars_l", _uit({(x + dx, y + dy): c for (x, y), c in px.items() for dx in (0, 1) for dy in (0, 1)}, _vlak(0xB8662A, 19, 0.10)))
    _tex("laarsblauw", _vlak(0x3C5CA8, 19, 0.10))
    _tex("laarsblauw_l", _uit({(x + dx, y + dy): c for (x, y), c in px.items() for dx in (0, 1) for dy in (0, 1)}, _vlak(0x3C5CA8, 19, 0.10)))
    _tex("rubber", lambda x, y: _kl(0xFF8CC0, 0.94 + 0.05 * _r(x // 3, y // 3, 22) + (0.14 if (x - y) % 11 in (0, 1) else 0)))
    _tex("rubber_licht", _vlak(0xFFD0E6, 23))
    _tex("hartjes", _hartjes(0xFBF6F4, 0xE0304C), 32)
    _tex("broekband", lambda x, y: _kl(0xE0304C if y % 4 == 1 else 0xFFFFFF, 0.96 + 0.04 * _r(x, y, 24)))
    px = {}   # the name tag, 28 x 20 of a 32 x 32 texture
    for x in range(28):
        for y in range(20):
            rand = x in (0, 27) or y in (0, 19)
            px[(x, y)] = _kl(0x2C5CB0, 1) if rand or y < 11 else _kl(0xFFFFFF, 0.97 + 0.03 * _r(x, y, 25))
    _woord(px, "HALLO", 4, 3, (255, 255, 255))
    for x in range(5, 23):
        px[(x, 15)] = _kl(0xB8B8C8, 1)
    for x, y in ((7, 14), (8, 13), (9, 14), (10, 15), (11, 14), (12, 13), (13, 14), (14, 14), (15, 13)):   # (a scribble: the rest stays secret)
        px[(x, y)] = _kl(0x303040, 1)
    _tex("hallo", _uit(px, lambda x, y: _kl(0xFFFFFF, 1)), 32)


# ---------------------------------------------------------------------------------------------------------------- models
KANTEN = ("north", "south", "east", "west", "up", "down")


def _box(fr, to, tex, rot=None, uv=None, tint=False, kanten=KANTEN, vlak=None):
    """A cuboid; every face takes a piece of its own size from the texture's corner (uv: fixed pieces per face; vlak: other texture per face)."""
    dx, dy, dz = (to[i] - fr[i] for i in range(3))
    maat = {"north": (dx, dy), "south": (dx, dy), "east": (dz, dy), "west": (dz, dy), "up": (dx, dz), "down": (dx, dz)}
    faces = {}
    for k in kanten:
        w, h = maat[k]
        f = {"uv": [0, 0, round(max(0.5, min(16, w)), 3), round(max(0.5, min(16, h)), 3)], "texture": "#" + (vlak or {}).get(k, tex)}
        if uv and k in uv:
            f["uv"] = list(uv[k])
        if tint:
            f["tintindex"] = 0
        faces[k] = f
    e = {"from": [round(v, 3) for v in fr], "to": [round(v, 3) for v in to], "faces": faces}
    if rot:
        as_, hoek, orig = rot
        e["rotation"] = {"angle": hoek, "axis": as_, "origin": list(orig)}
    return e


def hoofd_elementen(n):
    b = []
    if n == "staartlint":
        t = dict(tint=True)
        b.append(_box([3.4, 6.2, 3.4], [12.6, 7.4, 3.9], "lint_roze", **t))
        b.append(_box([3.4, 6.2, 12.1], [12.6, 7.4, 12.6], "lint_roze", **t))
        b.append(_box([3.4, 6.2, 3.9], [3.9, 7.4, 12.1], "lint_roze", **t))
        b.append(_box([12.1, 6.2, 3.9], [12.6, 7.4, 12.1], "lint_roze", **t))
        # the bow on the crown, towards the back
        b.append(_box([6.9, 8.4, 9.6], [9.1, 10.4, 11.8], "lint_rand", **t))
        for s in (-1, 1):
            def x(a, c):
                return (8 + a, 8 + c) if s > 0 else (8 - c, 8 - a)
            x0, x1 = x(1.1, 4.4)
            b.append(_box([x0, 8.2, 9.8], [x1, 11.6, 11.6], "lint_roze", **t))
            x0, x1 = x(4.4, 5.4)
            b.append(_box([x0, 7.8, 9.6], [x1, 12.2, 11.8], "lint_rand", **t))
            x0, x1 = x(0.6, 2.6)
            b.append(_box([x0, -3.4 - (1 if s > 0 else 0), 12.3], [x1, 8.6, 12.8], "lint_roze", **t))
            b.append(_box([x0, -4.4 - (1 if s > 0 else 0), 12.2], [x1, -3.4 - (1 if s > 0 else 0), 12.9], "lint_rand", **t))
    elif n == "slaapmuts":
        t = dict(tint=True)
        b.append(_box([3.1, 5.8, 3.1], [12.9, 7.8, 12.9], "bont"))
        b.append(_box([3.5, 7.8, 3.5], [12.5, 9.8, 12.5], "muts_roze", **t))
        b.append(_box([4.4, 9.8, 4.6], [12.6, 11.6, 11.4], "muts_roze", **t))
        b.append(_box([6.6, 11.2, 5.6], [14.2, 12.8, 10.6], "muts_roze", **t))
        b.append(_box([12.4, 8.2, 6.0], [15.2, 11.8, 10.2], "muts_roze", **t))
        b.append(_box([13.2, 5.4, 6.6], [15.4, 8.2, 9.6], "muts_roze", **t))
        b.append(_box([12.9, 2.8, 6.4], [15.7, 5.4, 9.8], "bont"))
        b.append(_box([4.2, 5.0, 2.5], [11.8, 8.2, 3.1], "ssst", uv={"north": [0, 0, 16, 8]}))   # the sleeping mask, pushed up
        b.append(_box([2.9, 6.2, 3.0], [13.1, 7.0, 13.0], "ssst", uv={k: [0, 4, 4, 5] for k in KANTEN}))
    elif n == "guhbinhoed":
        b.append(_box([2.4, 7.4, 2.0], [13.6, 8.3, 13.8], "vilt_groen"))
        b.append(_box([4.2, 7.4, 0.4], [11.8, 8.2, 2.0], "vilt_groen"))
        b.append(_box([6.0, 7.5, -0.9], [10.0, 8.1, 0.4], "vilt_groen"))
        b.append(_box([2.4, 8.3, 13.0], [13.6, 10.4, 13.8], "vilt_donker"))   # turned up at the back
        for x in (2.4, 12.8):
            b.append(_box([x, 8.3, 7.0], [x + 0.8, 9.6, 13.0], "vilt_donker"))
        b.append(_box([4.0, 8.3, 4.0], [12.0, 9.4, 12.6], "leer"))
        b.append(_box([4.2, 9.4, 4.2], [11.8, 11.2, 12.4], "vilt_groen"))
        b.append(_box([5.0, 11.2, 5.4], [11.0, 12.6, 12.0], "vilt_groen"))
        b.append(_box([6.2, 12.6, 7.2], [9.8, 13.4, 11.4], "vilt_groen"))
        v = ("x", 22.5, (12.6, 8.8, 8))
        b.append(_box([12.2, 8.6, 7.6], [12.8, 15.4, 8.2], "papier", rot=v))
        b.append(_box([12.25, 10.2, 6.4], [12.75, 15.0, 9.4], "veer_wit", rot=v))
        b.append(_box([12.25, 15.0, 7.0], [12.75, 16.4, 8.8], "veer_wit", rot=v))
    elif n == "rodekap":
        b.append(_box([3.2, 8.2, 3.4], [12.8, 9.2, 12.9], "rood"))
        b.append(_box([4.4, 9.2, 4.8], [11.6, 10.0, 12.0], "rood"))
        b.append(_box([3.2, -0.6, 12.3], [12.8, 8.2, 13.3], "rood"))
        for x in (3.0, 12.2):
            b.append(_box([x, -0.6, 3.6], [x + 0.8, 8.6, 12.6], "rood"))
        b.append(_box([2.8, 7.4, 2.9], [13.2, 9.4, 3.7], "rood_donker"))
        for x in (2.8, 12.2):
            b.append(_box([x, -0.8, 2.9], [x + 1.0, 7.4, 3.7], "rood_donker"))
        for x in (3.4, 9.8):   # ears
            b.append(_box([x, 9.2, 5.6], [x + 2.8, 11.6, 7.6], "rood"))
            b.append(_box([x + 0.6, 9.2, 5.4], [x + 2.2, 11.0, 5.7], "lint_roze"))
        b.append(_box([2.6, -1.8, 2.8], [13.4, -0.6, 13.5], "rood_donker"))
        b.append(_box([7.2, -1.9, 2.2], [8.8, -0.5, 2.9], "wit"))
        b.append(_box([4.8, -2.3, 2.3], [7.2, -0.1, 2.8], "wit"))
        b.append(_box([8.8, -2.3, 2.3], [11.2, -0.1, 2.8], "wit"))
    elif n == "papierenkroon":
        band = {k: [0, 8, 16, 16] for k in KANTEN}
        for (fr, to) in (([3.3, 6.8, 3.2], [12.7, 9.4, 3.7]), ([3.3, 6.8, 12.3], [12.7, 9.4, 12.8]), ([3.2, 6.8, 3.2], [3.7, 9.4, 12.8]), ([12.3, 6.8, 3.2], [12.8, 9.4, 12.8])):
            b.append(_box(fr, to, "kroonpapier", uv=band, tint=True))
        for i in range(4):
            x = 3.5 + i * 2.4
            for z in (3.2, 12.3):
                b.append(_box([x - 0.2, 9.4, z], [x + 2.0, 10.6, z + 0.5], "kroonpapier", tint=True))
                b.append(_box([x + 0.4, 10.6, z], [x + 1.4, 12.0, z + 0.5], "kroonpapier", tint=True))
        for i in range(1, 4):
            z = 2.6 + i * 2.4
            for x in (3.2, 12.3):
                if i == 2 and x > 8:   # one point is bent
                    b.append(_box([x, 9.2, z], [x + 2.2, 9.6, z + 1.8], "kroonpapier", tint=True))
                    continue
                b.append(_box([x, 9.4, z - 0.2], [x + 0.5, 10.6, z + 2.0], "kroonpapier", tint=True))
                b.append(_box([x, 10.6, z + 0.5], [x + 0.5, 12.0, z + 1.3], "kroonpapier", tint=True))
        b.append(_box([6.6, 7.6, 12.7], [8.8, 8.0, 12.95], "nietje"))
    elif n == "snavel":
        b.append(_box([5.0, 2.0, 0.2], [11.0, 3.2, 4.0], "karton", vlak={"east": "kartonrand", "west": "kartonrand", "north": "oranje", "up": "oranje"}))
        b.append(_box([5.8, 3.2, 1.8], [10.2, 4.0, 4.0], "oranje"))
        b.append(_box([6.2, 2.1, -1.0], [9.8, 3.0, 0.2], "oranje", vlak={"east": "kartonrand", "west": "kartonrand"}))
        b.append(_box([5.6, 0.6, 1.0], [10.4, 1.5, 4.0], "karton", vlak={"east": "kartonrand", "west": "kartonrand", "up": "oranje"}))
        b.append(_box([6.4, 4.02, 2.4], [9.6, 4.2, 3.4], "papier"))   # sticky tape
        for x in (3.35, 12.25):
            b.append(_box([x, 2.2, 3.4], [x + 0.4, 2.7, 12.6], "elastiek"))
        b.append(_box([3.35, 2.2, 12.3], [12.65, 2.7, 12.7], "elastiek"))
        b.append(_box([3.35, 2.2, 3.3], [5.2, 2.7, 3.7], "elastiek"))
        b.append(_box([10.8, 2.2, 3.3], [12.65, 2.7, 3.7], "elastiek"))
        for e in b:
            for q in (e["from"], e["to"]):
                q[1] = round(q[1] - 0.7, 3)
    return b


def _vleugels(pose):
    """A swan's wings: the arm along the top, three rows of feathers; folded behind the back or spread."""
    as_, hoek = {"dicht": ("y", 45.0), "open": ("z", 22.5)}[pose]
    uit = []
    for kant in (1, -1):
        def doos(x0, x1, y0, y1, z0, z1, tex):
            xa, xb = 8 + kant * (1 + x0), 8 + kant * (1 + x1)
            fr = [min(xa, xb), y0 - 3, z0 + 10.6]
            to = [max(xa, xb), y1 - 3, z1 + 10.6]
            uit.append(_box(fr, to, tex, rot=(as_, -kant * hoek if as_ == "y" else kant * hoek, (8 + kant, -3, 10.6))))
        doos(0, 13.5, 0.0, 2.2, -0.8, 0.8, "bont")
        doos(11.5, 14.0, -1.2, 1.2, -0.7, 0.7, "bont")
        for i, ln in enumerate((4.0, 6.0, 8.0, 9.6, 10.6, 11.0, 9.6)):
            doos(0.3 + i * 1.95, 2.6 + i * 1.95, -ln, 0.6, -0.25 + (i % 2) * 0.12, 0.15 + (i % 2) * 0.12, "veer_wit")
        for i, ln in enumerate((2.4, 3.6, 4.8, 5.6, 5.8, 5.0)):
            doos(0.2 + i * 2.1, 2.4 + i * 2.1, -ln, 0.8, 0.25, 0.7, "veer_wit")
            doos(0.2 + i * 2.1, 2.4 + i * 2.1, -ln * 0.8, 0.8, -0.7, -0.25, "veer_wit")
    return uit


def kleren_elementen(n):
    b = []
    if n == "onderbroek_band":   # on the body: the band and the seat
        uv = {"north": [0, 0, 9.2, 2.8], "south": [0, 0, 9.2, 2.8], "east": [0, 0, 4.2, 2.8], "west": [0, 0, 4.2, 2.8]}
        for fr, to in (([3.4, -12.0, 5.4], [12.6, -9.2, 5.9]), ([3.4, -12.0, 10.1], [12.6, -9.2, 10.6]), ([3.4, -12.0, 5.9], [3.9, -9.2, 10.1]), ([12.1, -12.0, 5.9], [12.6, -9.2, 10.1])):
            b.append(_box(fr, to, "hartjes", uv=uv))
        for fr, to in (([3.2, -9.4, 5.2], [12.8, -8.2, 5.9]), ([3.2, -9.4, 10.1], [12.8, -8.2, 10.8]), ([3.2, -9.4, 5.9], [3.9, -8.2, 10.1]), ([12.1, -9.4, 5.9], [12.8, -8.2, 10.1])):
            b.append(_box(fr, to, "broekband"))
        b.append(_box([7.4, -9.6, 4.9], [8.6, -8.4, 5.3], "lint_roze"))   # a tiny bow
        b.append(_box([6.2, -9.8, 5.0], [7.4, -8.2, 5.3], "broekband"))
        b.append(_box([8.6, -9.8, 5.0], [9.8, -8.2, 5.3], "broekband"))
    elif n in ("onderbroek_l", "onderbroek_r"):   # on a leg (l = the player's left = low x): no cloth between the legs
        x0, x1 = (5.35, 9.75) if n.endswith("_l") else (6.25, 10.65)
        uv = {k: [0 if n.endswith("_l") else 4, 2.7, 4.4 if n.endswith("_l") else 8.4, 7.5] for k in ("north", "south")} | {k: [0, 2.7, 5.3, 7.5] for k in ("east", "west")}
        b.append(_box([x0, -4.6, 5.35], [x1, 0.2, 10.65], "hartjes", uv=uv, kanten=("north", "south", "west", "east")))
        r0, r1 = (x0 - 0.2, x1) if n.endswith("_l") else (x0, x1 + 0.2)
        b.append(_box([r0, -5.4, 5.15], [r1, -4.4, 10.85], "broekband"))
    elif n in ("linkerlaars_l", "linkerlaars_r"):   # both feet wear a LEFT boot: the same shape, its own colour
        li = n.endswith("_l")
        la = "laars" if li else "laarsblauw"
        x0, x1 = (5.45, 9.88) if li else (6.12, 10.55)   # (nothing between the legs)
        b.append(_box([x0, -11.4, 5.4], [x1, -5.2, 10.6], la, vlak={"north": la + "_l"}, uv={"north": [1.5, 0, 13.5, 15.5]}))
        b.append(_box([x0 - (0.25 if li else 0), -6.4, 5.1], [x1 + (0 if li else 0.25), -4.8, 10.9], "laarsrand"))
        b.append(_box([x0, -11.4, 3.2], [x1, -9.0, 5.4], la))
        b.append(_box([7.6, -11.4, 1.6], [11.0, -9.2, 3.2], la))   # the big toe of a left foot
        b.append(_box([x1, -11.4, 1.9], [x1 + 0.7, -9.4, 5.0], la))
        b.append(_box([x0 - 0.1, -12.2, 3.0], [x1 + 0.1, -11.4, 10.8], "zool"))
        b.append(_box([7.4, -12.2, 1.4], [11.4, -11.4, 3.0], "zool"))
        b.append(_box([x1 + 0.1, -12.2, 3.0], [x1 + 0.9, -11.4, 5.2], "zool"))
    elif n == "muiltje":
        b.append(_box([5.2, -12.2, 2.6], [10.8, -11.4, 11.0], "rubber_licht"))
        b.append(_box([5.2, -11.4, 2.6], [10.8, -9.4, 6.2], "rubber"))
        b.append(_box([5.8, -11.6, 1.4], [10.2, -10.0, 2.6], "rubber"))
        b.append(_box([5.2, -11.4, 6.2], [5.8, -9.8, 11.0], "rubber"))
        b.append(_box([10.2, -11.4, 6.2], [10.8, -9.8, 11.0], "rubber"))
        b.append(_box([5.2, -11.4, 10.4], [10.8, -8.8, 11.0], "rubber"))
        b.append(_box([7.2, -9.6, 4.6], [8.8, -8.4, 5.6], "rubber_licht"))   # bow
        b.append(_box([5.6, -9.8, 4.7], [7.2, -8.0, 5.5], "rubber_licht"))
        b.append(_box([8.8, -9.8, 4.7], [10.4, -8.0, 5.5], "rubber_licht"))
    elif n == "naamkaartje":
        b.append(_box([3.9, -5.6, 5.25], [8.1, -2.6, 5.6], "papier", vlak={"north": "hallo"}, uv={"north": [0, 0, 14, 10]}))
        b.append(_box([5.6, -2.7, 5.15], [6.4, -2.1, 5.6], "nietje"))
    elif n.startswith("zwanenvleugels_"):
        b = _vleugels(n.split("_")[1])
    return b


KLEREN_MODELLEN = ["onderbroek_band", "onderbroek_l", "onderbroek_r", "linkerlaars_l", "linkerlaars_r", "muiltje", "naamkaartje", "zwanenvleugels_dicht", "zwanenvleugels_open"]


# ---------------------------------------------------------------------------------------------------------------- deco
HANDDOEK = {"nat": 0x8CC8F4, "natter": 0x5CA0E8, "natst": 0x3C70C8, "plons": 0x6CD0C0, "spetter": 0xF4D06C, "drup": 0xF49CB8, "handdoek": 0xF4F0E8}


def texturen_sier():
    def t(naam, fn, n=16):
        _tex(naam, fn, n, TB)
    t("touw", _haar(0xE8B85C, 40))
    t("lint_roze", _stof(0xFF9CC8, 1))
    t("lint_rood", _stof(0xC6303A, 41))
    t("goud", _goud)

    def wafel(x, y):
        rx, ry = x % 8, y % 8
        if rx == 0 or ry == 0:
            return _kl(0xE8B264, 1.0 + 0.06 * _r(x, y, 42))
        if rx == 7 or ry == 7:
            return _kl(0xC88A3E, 1.0)
        f = _kl(0xD89C4E, 0.95 + 0.06 * _r(x, y, 43))
        if (x // 8 + y // 8) % 2 == 0 and 2 <= rx <= 5 and 3 <= ry <= 6:
            f = _kl(0x9C5420, 1.0 + (0.4 if (rx, ry) == (3, 3) else 0))   # syrup
        return f
    t("wafelmuur", wafel)

    def koek(x, y):
        f = _kl(0x9C5C30, 0.92 + 0.10 * _r(x, y, 44) - (0.07 if _r(x // 2, y // 2, 45) > 0.85 else 0))
        rij = y // 8
        vx = (x + 8 * rij) % 16
        if y % 8 == 7 or vx == 0:
            f = _kl(0xFFF8F0, 0.96 + 0.04 * _r(x, y, 46))   # icing
        elif y % 8 == 0 and _r(x, y, 47) > 0.55:
            f = _kl(0xFFF0E4, 1)
        elif (vx, y % 8) in ((8, 3), (9, 3), (8, 4), (9, 4)):
            f = _kl((0xE84A5A, 0x58B858)[rij], 1.0 + (0.2 if (vx, y % 8) == (8, 3) else 0))   # a sweet
        return f
    t("peperkoekmuur", koek)

    def kaas(x, y):
        for cx, cy, r in ((4, 4, 2.3), (12, 3, 1.4), (10, 10, 2.6), (3, 12, 1.6), (15, 14, 1.3)):
            d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
            if d < r - 0.5:
                return _kl(0xC88A1E, 0.9 if y < cy else 1.05)
            if d < r + 0.3:
                return _kl(0xE0A42E, 1.0)
        return _kl(0xFFCE4C, 0.97 + 0.05 * _r(x // 2, y // 2, 48))
    t("kaasmuur", kaas)
    px = {}
    _woord(px, "NOG", 10, 5, _kl(0x8A3A6A, 1))
    _woord(px, "5", 14, 13, _kl(0x8A3A6A, 1))
    _woord(px, "MIN", 10, 21, _kl(0x8A3A6A, 1))
    t("kussen", _uit(px, lambda x, y: _kl(0xFFFFFF, 1) if x in (1, 30) or y in (1, 30) else _stof(0xF8B8D4, 49, 0.02)(x, y)), 32)
    t("kussenzij", _stof(0xF0A0C4, 50))
    t("wol", lambda x, y: _kl(0xFFFFFF, 0.90 + 0.1 * _r(x, y, 51)))
    # the group photo: 24 x 18 of 32 x 32
    px = {}
    for x in range(26):
        for y in range(20):
            px[(x, y)] = _kl(0xBCE0F0 if y < 12 else 0x9CCB7A, 0.98 + 0.03 * _r(x, y, 52))

    def kop(cx, cy, r, c, oren, extra=None):
        for x in range(cx - r, cx + r + 1):
            for y in range(cy - r, cy + r + 1):
                px[(x, y)] = _kl(c, 1)
        for ox in (cx - r, cx + r):
            px[(ox, cy - r - 1)] = _kl(oren, 1)
        for ox in (cx - 1, cx + 1):
            px[(ox, cy)] = (30, 30, 50)
        px[(cx, cy + 1)] = _kl(0xE88898, 1)
        for (dx, dy), kl in (extra or {}).items():
            px[(cx + dx, cy + dy)] = _kl(kl, 1)
    kop(12, 8, 4, 0x8C90A8, 0x6C7088, {(dx, -4): 0x6AA0E0 for dx in range(-4, 5)} | {(dx, -5): 0x6AA0E0 for dx in range(-3, 4)} | {(0, 1): 0x303040, (0, 2): 0x505060})
    kop(4, 13, 2, 0xF4DCD0, 0xD02838, {(dx, -2): 0xD02838 for dx in (-2, -1, 0, 1, 2)} | {(-2, dy): 0xD02838 for dy in (-1, 0, 1, 2)} | {(2, dy): 0xD02838 for dy in (-1, 0, 1, 2)})
    kop(21, 13, 2, 0xC8A07C, 0xA87C58, {(dx, -2): 0x4A6A34 for dx in range(-2, 3)} | {(dx, -3): 0x4A6A34 for dx in (-1, 0, 1)})
    kop(13, 16, 2, 0xD8C4DC, 0xB8A0C0, {(0, -3): 0xF4F0F4, (-1, -1): 0x404060, (1, -1): 0x404060})
    for x in range(17, 20):   # oma's pan
        px[(x, 18)] = _kl(0xD03A30, 1)
    t("foto", _uit(px, lambda x, y: _kl(0xFFFFFF, 1)), 32)
    t("fotolijst", _goud)
    t("karton", lambda x, y: _kl(0xB08854, 0.95 + 0.06 * _r(x // 4, y, 17)))
    t("spiegelglas", lambda x, y: _kl(0xF2FAFF, 1) if (x + y) % 11 in (0, 1, 4) else _kl(0x9CC8E4, 0.97 + 0.05 * _r(x // 3, y // 3, 53)))
    for k, c in HANDDOEK.items():
        px = {}
        w = k.upper()
        for x in range(32):
            for y in (2, 3, 24, 25):
                px[(x, y)] = _kl(0xFFFFFF, 0.97)
            if x % 2:
                px[(x, 31)] = _kl(c, 0.75)
        regels = [w] if len(w) < 8 else [w[:4], w[4:]]
        for i, regel in enumerate(regels):
            _woord(px, regel, (32 - len(regel) * 4 + 1) // 2, 12 if len(regels) == 1 else 8 + i * 7, _kl(c, 0.45))
        t("handdoekje_" + k, _uit(px, lambda x, y, c=c: _kl(c, 0.93 + 0.08 * _r(x, y, 54))), 32)
    t("hout", _hout(0x9C6C3C, 55))
    t("sok", lambda x, y: _kl(0xE0485C if y % 5 in (0, 1) else 0xFBF6F2, 0.95 + 0.05 * _r(x, y, 56)))
    t("sokhiel", _stof(0xF2C04C, 57))
    t("gouddraad", lambda x, y: _kl(0xFFD65A if (x + y) % 3 else 0xFFF2B0, 0.95 + 0.06 * _r(x, y, 58)))

    def doek(x, y):
        if x in (0, 1, 30, 31) or y in (0, 1, 30, 31):
            return _kl(0xFFFFFF, 0.98)
        a, c = (x // 3) % 2, (y // 3) % 2
        return _kl((0xDCE8FA, 0x8CB0EC, 0x8CB0EC, 0x4C78CC)[a * 2 + c], 0.97 + 0.04 * _r(x, y, 59))
    t("zakdoek", doek, 32)
    t("bladen", lambda x, y: _kl(0xF0E8D0, (1.0, 0.93, 0.98, 0.90)[x % 4]))
    for k, c in (("rood", 0xA83444), ("blauw", 0x3C5CA0), ("groen", 0x4A8A54), ("paars", 0x7A4C98)):
        t("boek_" + k, lambda x, y, c=c: _kl(0xE8C060, 1) if y in (2, 3, 12) else _kl(c, 0.94 + 0.08 * _r(x // 2, y, 60)))
    t("gordijn", lambda x, y: _kl(0x8C2C40, 0.96 + 0.06 * _r(x, y, 61) - (0.05 if y % 4 == 0 else 0) + (0.10 if x in (7, 8) and y % 8 in (3, 4) else 0)))
    px = {}
    for x in range(16):
        for y in (3, 4):
            px[(x, y)] = _kl(0xF0C458, 0.95 + 0.1 * _r(x, y, 62))
        if x % 4 in (1, 2):
            px[(x, 6)] = _kl(0xF0C458, 0.9)
    t("gordijngoud", _uit(px, lambda x, y: _kl(0x7C2438, 0.96 + 0.06 * _r(x, y, 63))))
    t("inkt", lambda x, y: _kl(0x6C6CF4, 0.85 + 0.25 * _r(x // 2, y // 2, 64) + (0.25 if _r(x, y, 65) > 0.93 else 0)))
    t("inktpot", lambda x, y: _kl(0x343A78, 0.94 + 0.08 * _r(x // 2, y, 66) + (0.35 if x in (2, 3) and 2 < y < 12 else 0)))
    t("veer", _veer)


def sier_modellen():
    """{model: (elements, particle texture)} in block space, authored facing north."""
    m = {}
    S = dict
    m["staarttouw"] = ([_box([6, 0, 6], [10, 16, 10], "touw", uv={k: [0, 0, 8, 16] for k in ("north", "south", "east", "west")}),
                        _box([5.2, 1, 5.2], [10.8, 5.6, 10.8], "touw", uv={k: [0, 0, 8, 8] for k in ("north", "south", "east", "west")}),
                        _box([5.2, 9, 5.2], [10.8, 13.6, 10.8], "touw", uv={k: [0, 0, 8, 8] for k in ("north", "south", "east", "west")}),
                        _box([5.0, 6.4, 5.0], [11.0, 8.2, 11.0], "lint_roze")], "touw")
    m["kussen"] = ([_box([1.5, 0.5, 3], [14.5, 4, 13], "kussenzij", vlak={"up": "kussen"}, uv={"up": [16, 16, 0, 0]}),
                    _box([2.5, 0, 4], [13.5, 0.5, 12], "kussenzij"),
                    _box([3, 4, 4.5], [13, 4.8, 11.5], "kussenzij", vlak={"up": "kussen"}, uv={"up": [14.15, 13.6, 1.85, 2.4]}, kanten=("north", "south", "east", "west", "up"))]
                   + [_box([x, 1.2, z], [x + 1.6, 2.8, z + 1.6], "wol") for x in (0.4, 14.0) for z in (2.0, 12.4)], "kussenzij")
    m["groepsfoto"] = ([_box([1, 2.5, 15], [15, 13.5, 16], "karton"),
                        _box([1, 2.5, 14.4], [15, 3.9, 15.2], "fotolijst"), _box([1, 12.1, 14.4], [15, 13.5, 15.2], "fotolijst"),
                        _box([1, 3.9, 14.4], [2.4, 12.1, 15.2], "fotolijst"), _box([13.6, 3.9, 14.4], [15, 12.1, 15.2], "fotolijst"),
                        _box([2.4, 3.9, 14.8], [13.6, 12.1, 15.05], "foto", uv={"north": [0, 0, 13, 10]}),
                        _box([7.4, 13.5, 15.2], [8.6, 14.6, 15.8], "fotolijst")], "fotolijst")
    m["handspiegeltje"] = ([_box([5.2, 0, 6], [10.8, 0.9, 10], "goud"), _box([7.2, 0.9, 7.4], [8.8, 6, 8.8], "goud"),
                            _box([6.6, 2.4, 7.2], [9.4, 3.4, 9.0], "goud"),
                            _box([4.6, 7, 7.4], [11.4, 13, 8.8], "goud"), _box([5.6, 6, 7.4], [10.4, 14, 8.8], "goud"),
                            _box([5.4, 7.2, 7.2], [10.6, 12.8, 7.5], "spiegelglas"), _box([6.2, 6.6, 7.2], [9.8, 13.4, 7.5], "spiegelglas"),
                            _box([7.3, 14, 7.6], [8.7, 15, 8.6], "goud"),
                            _box([4.0, 9.2, 7.6], [4.8, 10.8, 8.6], "goud"), _box([11.2, 9.2, 7.6], [12.0, 10.8, 8.6], "goud")], "goud")
    for k in HANDDOEK:
        tex = "handdoekje_" + k
        m[tex] = ([_box([0.5, 12.6, 13.6], [15.5, 13.6, 14.6], "hout"), _box([1, 12.4, 14.6], [2.2, 13.8, 16], "hout"), _box([13.8, 12.4, 14.6], [15, 13.8, 16], "hout"),
                   _box([2.6, 2.6, 13.0], [13.4, 13.9, 13.6], tex, uv={"north": [0, 0, 16, 16], "south": [0, 0, 16, 16], "up": [0, 2, 16, 3], "east": [0, 2, 1, 15], "west": [0, 2, 1, 15]}),
                   _box([2.6, 13.6, 13.0], [13.4, 14.2, 15.2], tex, uv={k2: [0, 2, 16, 4] for k2 in KANTEN}),
                   _box([2.6, 5.4, 14.6], [13.4, 13.6, 15.1], tex, uv={"north": [0, 0, 16, 10], "south": [0, 0, 16, 10]})], tex)
    m["eerste_sok"] = ([_box([6.4, 13.2, 14], [9.6, 15.6, 16], "hout"), _box([7.4, 13.8, 12.2], [8.6, 14.8, 14], "hout"),
                        _box([5.6, 5, 11.6], [10.4, 12.6, 14.6], "sok"), _box([5.2, 11.6, 11.2], [10.8, 13.8, 15], "lint_rood"),
                        _box([5.6, 1.6, 11.6], [10.4, 5, 14.6], "sokhiel"), _box([5.6, 1.6, 7.4], [10.4, 4.8, 11.6], "sok", uv={"up": [0, 0, 4, 5], "east": [0, 0, 4, 4], "west": [0, 0, 4, 4]}),
                        _box([5.9, 1.9, 6.2], [10.1, 4.5, 7.4], "sokhiel")], "sok")
    m["gouden_draad_kern"] = ([_box([7, 7, 7], [9, 9, 9], "gouddraad")], "gouddraad")
    m["gouden_draad_arm"] = ([_box([7.3, 7.3, 0], [8.7, 8.7, 7.2], "gouddraad", uv={k: [0, 0, 1.5, 7] for k in ("east", "west", "up", "down")})], "gouddraad")
    m["gouden_draad_item"] = ([_box([6.2, 1, 6.2], [9.8, 15, 9.8], "hout"), _box([4, 1, 4], [12, 2.6, 12], "hout"), _box([4, 13.4, 4], [12, 15, 12], "hout"),
                               _box([4.8, 2.6, 4.8], [11.2, 13.4, 11.2], "gouddraad")], "gouddraad")
    heel = {"up": [0, 0, 16, 16], "down": [0, 0, 16, 16]}
    d = [_box([-8, 0.05, -8], [24, 0.6, 24], "zakdoek", uv=heel)]
    for x0, x1, z0, z1 in ((-4, 4, 2, 4), (6, 18, 14, 16.5), (12, 15, -5, 6)):   # folds
        d.append(_box([x0, 0.6, z0], [x1, 1.3, z1], "zakdoek", uv={k: [(x0 + 8) / 2, (z0 + 8) / 2, (x1 + 8) / 2, (z1 + 8) / 2] for k in KANTEN}))
    m["zakdoek"] = (d, "zakdoek")
    m["zakdoek_item"] = ([_box([1, 5, 1], [15, 5.6, 15], "zakdoek", uv=heel), _box([2, 5.6, 2], [9, 7.4, 9], "zakdoek", uv=heel), _box([4, 7.4, 4], [8, 10, 8], "zakdoek", uv=heel)], "zakdoek")
    m["boekensteun"] = ([_box([1, 0, 3.5], [15, 1, 12.5], "goud"), _box([1, 1, 4], [2.6, 11, 12], "goud"),
                         _box([1, 11, 4.2], [2.6, 13.2, 6.4], "goud"), _box([1, 11, 9.6], [2.6, 13.2, 11.8], "goud"),   # guh ears
                         _box([2.7, 1, 4.6], [5.4, 11, 11.4], "boek_rood", vlak={"up": "bladen", "south": "bladen"}),
                         _box([5.4, 1, 5.0], [7.4, 9.4, 11.4], "boek_blauw", vlak={"up": "bladen", "south": "bladen"}),
                         _box([7.4, 1, 4.8], [10.0, 12, 11.4], "boek_groen", vlak={"up": "bladen", "south": "bladen"}),
                         _box([10.4, 1, 5.0], [12.2, 10, 11.4], "boek_paars", rot=("z", 22.5, (12.2, 1, 8)), vlak={"up": "bladen", "south": "bladen"})], "goud")
    m["leeslint_half"] = ([_box([4, 0, 0], [12, 0.6, 8], "lint_rood", uv={"up": [0, 0, 8, 8], "down": [0, 0, 8, 8]}), _box([3.4, 0, 0], [4, 0.7, 8], "goud"), _box([12, 0, 0], [12.6, 0.7, 8], "goud")], "lint_rood")
    m["leeslint_punt"] = ([_box([4, 0, 6], [12, 0.6, 8], "lint_rood", uv={"up": [0, 6, 8, 8], "down": [0, 6, 8, 8]}),
                           _box([4, 0, 4], [7.2, 0.6, 6], "lint_rood"), _box([8.8, 0, 4], [12, 0.6, 6], "lint_rood"),
                           _box([4, 0, 2], [5.8, 0.6, 4], "lint_rood"), _box([10.2, 0, 2], [12, 0.6, 4], "lint_rood"),
                           _box([3.4, 0, 1], [4, 0.7, 8], "goud"), _box([12, 0, 1], [12.6, 0.7, 8], "goud")], "lint_rood")
    m["leeslint_item"] = (m["leeslint_punt"][0] + [_box([4, 0, 8], [12, 0.6, 16], "lint_rood", uv={"up": [0, 8, 8, 16], "down": [0, 8, 8, 16]}),
                                                   _box([3.4, 0, 8], [4, 0.7, 16], "goud"), _box([12, 0, 8], [12.6, 0.7, 16], "goud")], "lint_rood")
    doek = [_box([i * 2, 0, 13.2 + (i % 2) * 0.9], [i * 2 + 2, 16, 14.8 + (i % 2) * 0.9], "gordijn",
                 uv={k: [i * 2, 0, i * 2 + 2, 16] for k in ("north", "south")}) for i in range(8)]
    m["kaftgordijn"] = (doek, "gordijn")
    m["kaftgordijn_roe"] = ([_box([0, 14, 12.4], [16, 15.6, 14], "goud"), _box([0, 12.6, 12.8], [16, 14.2, 13.1], "gordijngoud", uv={"north": [0, 3, 16, 7], "south": [0, 3, 16, 7]})], "goud")
    m["kaftgordijn_zoom"] = ([_box([0, 0.6, 12.9], [16, 3.4, 13.2], "gordijngoud", uv={"north": [0, 2, 16, 8], "south": [0, 2, 16, 8]})], "gordijngoud")
    m["inktpotlamp"] = ([_box([3.5, 0, 3.5], [12.5, 1, 12.5], "inktpot"), _box([3, 1, 3], [13, 7, 13], "inkt"),
                         ] + [_box([x, 0.6, z], [x + 1.2, 7.2, z + 1.2], "inktpot") for x in (2.6, 12.2) for z in (2.6, 12.2)] + [
                         _box([2.6, 6.6, 2.6], [13.4, 7.8, 13.4], "inktpot"), _box([5, 7.8, 5], [11, 9.4, 11], "inkt"), _box([4.4, 9.4, 4.4], [11.6, 10.6, 11.6], "goud"),
                         _box([7.6, 8, 8.2], [8.2, 20, 8.8], "veer", rot=("x", 22.5, (8, 10, 8))),
                         _box([7.7, 13, 6.8], [8.1, 19.4, 10.2], "veer", rot=("x", 22.5, (8, 10, 8))),
                         _box([7.7, 19.4, 7.6], [8.1, 21, 9.6], "veer", rot=("x", 22.5, (8, 10, 8)))], "inktpot")
    return m


# ---------------------------------------------------------------------------------------------------------------- json
def _w(pad, obj):
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    with open(pad, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")


def _texmap(elementen, waar):
    t = {}
    for e in elementen:
        for f in e["faces"].values():
            t[f["texture"][1:]] = f"guhs:{waar}/{f['texture'][1:]}"
    return t


def _bs(blok, obj):
    _w(os.path.join(A, "blockstates", blok + ".json"), obj)


def _loot(blok):
    _w(os.path.join(D, "guhs", "loot_table", "blocks", blok + ".json"), {"type": "minecraft:block", "pools": [
        {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "guhs:" + blok}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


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


def modellen_kleren():
    for n in HOOFD:
        el = hoofd_elementen(n)
        t = _texmap(el, "item/vr_z9_spullen")
        t["particle"] = next(iter(t.values()))
        _w(os.path.join(A, "models", "item", "vr_z9_spullen", "hoofd_" + n + ".json"), {"textures": t, "elements": el})
        _w(os.path.join(A, "items", "vr_t_kleding_accessoire_z9_" + n + ".json"), {"model": {
            "type": "minecraft:model", "model": "guhs:item/vr_z9_spullen/hoofd_" + n, "tints": [{"type": "minecraft:dye", "default": -1}]}})
    for n in KLEREN_MODELLEN:
        el = kleren_elementen(n)
        t = _texmap(el, "item/vr_z9_spullen")
        t["particle"] = next(iter(t.values()))
        _w(os.path.join(A, "models", "item", "vr_z9_spullen", n + ".json"), {"textures": t, "elements": el})
        _w(os.path.join(A, "items", "vr_z9_kleren_" + n + ".json"), {"model": {"type": "minecraft:model", "model": "guhs:item/vr_z9_spullen/" + n}})


HOEK = {"north": 0, "east": 90, "south": 180, "west": 270}
MUREN = ("wafelmuur", "peperkoekmuur", "kaasmuur")


def modellen_sier():
    for n, (el, deel) in sier_modellen().items():
        t = _texmap(el, "block/z9sier")
        t["particle"] = "guhs:block/z9sier/" + deel
        mod = {"parent": "minecraft:block/block", "textures": t, "elements": el}
        if n == "inktpotlamp":   # (the feather sticks out: smaller in the inventory)
            mod["display"] = {"gui": {"rotation": [30, 225, 0], "translation": [0, -1.5, 0], "scale": [0.55, 0.55, 0.55]}}
        if n == "zakdoek":
            mod["ambientocclusion"] = False
        _w(os.path.join(A, "models", "block", "z9sier", n + ".json"), mod)
    for n in MUREN:
        _w(os.path.join(A, "models", "block", "z9sier", n + ".json"), {"parent": "minecraft:block/cube_all", "textures": {"all": "guhs:block/z9sier/" + n}})
    for n in SIER:
        blok = "vr_z9_sier_" + n
        ref = "guhs:block/z9sier/"
        if n in MUREN:
            _bs(blok, {"variants": {"": {"model": ref + n}}})
        elif n == "staarttouw":
            _bs(blok, {"variants": {"axis=y": {"model": ref + n}, "axis=z": {"model": ref + n, "x": 90}, "axis=x": {"model": ref + n, "x": 90, "y": 90}}})
        elif n == "gouden_draad":
            delen = [{"apply": {"model": ref + n + "_kern"}}]
            for k, h in HOEK.items():
                delen.append({"when": {k: "true"}, "apply": dict(model=ref + n + "_arm", **({"y": h} if h else {}))})
            delen.append({"when": {"up": "true"}, "apply": {"model": ref + n + "_arm", "x": 270}})
            delen.append({"when": {"down": "true"}, "apply": {"model": ref + n + "_arm", "x": 90}})
            _bs(blok, {"multipart": delen})
        elif n == "leeslint":
            delen = []
            for as_, kant, h in (("z", "eind_a", 0), ("z", "eind_b", 180), ("x", "eind_a", 270), ("x", "eind_b", 90)):
                for e, m in (("false", "leeslint_half"), ("true", "leeslint_punt")):
                    delen.append({"when": {"axis": as_, kant: e}, "apply": dict(model=ref + m, **({"y": h} if h else {}))})
            _bs(blok, {"multipart": delen})
        elif n == "kaftgordijn":
            delen = []
            for k, h in HOEK.items():
                for m, w in (("", {}), ("_roe", {"boven": "true"}), ("_zoom", {"onder": "true"})):
                    delen.append({"when": dict(facing=k, **w), "apply": dict(model=ref + n + m, **({"y": h} if h else {}))})
            _bs(blok, {"multipart": delen})
        else:
            _bs(blok, {"variants": {"facing=" + k: dict(model=ref + n, **({"y": h} if h else {})) for k, h in HOEK.items()}})
        im = {"gouden_draad": "gouden_draad_item", "zakdoek": "zakdoek_item", "leeslint": "leeslint_item"}.get(n, n)
        ob = {"parent": ref + im}
        if n == "kaftgordijn":   # with its rail and hem
            el = [e for q in ("kaftgordijn", "kaftgordijn_roe", "kaftgordijn_zoom") for e in sier_modellen()[q][0]]
            ob = {"parent": "minecraft:block/block", "textures": dict(_texmap(el, "block/z9sier"), particle="guhs:block/z9sier/gordijn"), "elements": el}
        _w(os.path.join(A, "models", "item", blok + ".json"), ob)
        _w(os.path.join(A, "items", blok + ".json"), {"model": {"type": "minecraft:model", "model": "guhs:item/" + blok}})
        _loot(blok)
    mc = os.path.join("minecraft", "tags", "block", "mineable")
    _tag(os.path.join(mc, "axe"), ["guhs:vr_z9_sier_" + k for k in ("boekensteun", "groepsfoto")])
    _tag(os.path.join(mc, "pickaxe"), ["guhs:vr_z9_sier_" + k for k in ("peperkoekmuur", "wafelmuur", "inktpotlamp", "handspiegeltje")])


def build(h):
    texturen_kleren()
    texturen_sier()
    modellen_kleren()
    modellen_sier()
    for k, v in teksten().items():
        h.lang(k, v, v)


def _direct():
    texturen_kleren()
    texturen_sier()
    modellen_kleren()
    modellen_sier()
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            data = json.load(f)
        data.update(teksten())
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, ensure_ascii=False, indent=2)
            f.write("\n")
    print(f"vadsrijk_z9spullen: {len(teksten())} texts, {len(HOOFD)} hats, {len(KLEREN)} clothes, {len(SIER)} deco blocks")


if __name__ == "__main__":
    _direct()
