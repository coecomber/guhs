"""
1.14 Guhscape golf 3, skills-berg (Mijnbouw, Smeden, Runenmaken, Ambacht). Java: feature/guhscape/skill/berg.

  build(h)    item textures + models + item definitions, block textures + models + blockstates, texts

Standalone (from the project root): python tools/features/guhscape_berg.py
(writes only berg's own files; nl_nl and en_us both get the Dutch texts, as the Guhscape brief says; the lead merges the lang json)
All textures are drawn here in code (own pixel art, recoloured per tier); vanilla block textures are only used as parts of models.
"""
import json
import math
import os
import random

from PIL import Image

A = os.path.join("src", "main", "resources", "assets", "guhs")
TEX_I = os.path.join(A, "textures", "item")
TEX_B = os.path.join(A, "textures", "block")

METALEN = ["brons", "ijzer", "staal", "kobalt", "roosstaal", "sterrijzer", "vadsiet"]
BIJV = {"brons": "Bronzen", "ijzer": "IJzeren", "staal": "Stalen", "kobalt": "Kobalten", "roosstaal": "Roosstalen",
        "sterrijzer": "Sterrijzeren", "vadsiet": "Vadsieten", "zilver": "Zilveren", "goud": "Gouden"}
METAAL_KLEUR = {"brons": (201, 128, 62), "ijzer": (168, 166, 170), "staal": (122, 134, 150), "kobalt": (62, 104, 214),
                "roosstaal": (232, 122, 172), "sterrijzer": (196, 210, 255), "vadsiet": (255, 86, 196), "zilver": (214, 220, 232),
                "goud": (246, 198, 58)}
EDELSTENEN = ["saffier", "smaragd", "robijn", "diamant", "roosjuweel"]
EDEL_KLEUR = {"saffier": (44, 86, 222), "smaragd": (40, 182, 86), "robijn": (214, 32, 56), "diamant": (222, 242, 255),
              "roosjuweel": (255, 120, 192)}
EDEL_NAAM = {"saffier": "Saffier", "smaragd": "Smaragd", "robijn": "Robijn", "diamant": "Diamant", "roosjuweel": "Roosjuweel"}
# rune: (name, colour, glyph rows 5x5)
RUNEN = {
    "zucht": ("Zuchtrune", (244, 233, 242), ["..#..", ".#.#.", "#...#", ".#.#.", "..#.."]),
    "plens": ("Plensrune", (79, 163, 232), ["..#..", ".###.", "#####", "#####", ".###."]),
    "kruimel": ("Kruimelrune", (155, 107, 62), ["#.#.#", ".....", "#.#.#", ".....", "#.#.#"]),
    "vonk": ("Vonkrune", (242, 115, 43), ["..#..", "..##.", ".###.", "#####", ".###."]),
    "pruttel": ("Pruttelrune", (110, 139, 61), [".#.#.", "#.#.#", ".....", "#####", ".###."]),
    "ster": ("Sterrune", (255, 227, 106), ["..#..", "#####", ".###.", ".#.#.", "#...#"]),
    "groei": ("Groeirune", (92, 203, 95), ["#...#", ".#.#.", "..#..", "..#..", ".###."]),
    "reis": ("Reisrune", (181, 156, 240), ["###..", "..#..", "..###", "....#", "#####"]),
    "nacht": ("Nachtrune", (102, 92, 190), [".###.", "##...", "#....", "##...", ".###."]),
    "hart": ("Hartrune", (224, 71, 91), [".#.#.", "#####", "#####", ".###.", "..#.."]),
    "vads": ("Vadsrune", (255, 143, 200), ["#...#", "##.##", "#####", "#.#.#", ".###."]),
}
ALTAAR = {"zucht": "Pluisaltaar", "plens": "Bronaltaar", "kruimel": "Aardaltaar", "vonk": "Vuuraltaar", "pruttel": "Slijkaltaar",
          "ster": "Sterrenaltaar", "groei": "Kringaltaar", "reis": "Windaltaar", "nacht": "Bergtopaltaar", "hart": "Diepaltaar",
          "vads": "Zonnealtaar"}
ALTAAR_SLEUTEL = {"zucht": "pluisaltaar", "plens": "bronaltaar", "kruimel": "aardaltaar", "vonk": "vuuraltaar", "pruttel": "slijkaltaar",
                  "ster": "sterrenaltaar", "groei": "kringaltaar", "reis": "windaltaar", "nacht": "bergtopaltaar", "hart": "diepaltaar",
                  "vads": "zonnealtaar"}
# rock kinds: (name of the rock, base colour of the stone, speck colour)
ROTSEN = {
    "koper": ("Koperrots", (118, 112, 108), (205, 112, 58)),
    "tin": ("Tinrots", (118, 114, 112), (196, 198, 190)),
    "klei": ("Kleirots", (150, 112, 86), (196, 128, 92)),
    "krabbel": ("Krabbelsteenblok", (206, 198, 220), (150, 110, 200)),
    "ijzer": ("IJzerrots", (112, 106, 104), (150, 82, 58)),
    "zilver": ("Zilverrots", (104, 104, 110), (232, 236, 246)),
    "kool": ("Kolenrots", (100, 98, 98), (32, 30, 34)),
    "goud": ("Goudrots", (114, 108, 100), (250, 204, 60)),
    "edelsteen": ("Edelsteenader", (96, 92, 104), None),
}


def _w(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def _c(k, f=1.0, a=255):
    return tuple(max(0, min(255, int(round(v * f)))) for v in k) + (a,)


def _nieuw():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def _rand(im, kleur=(30, 22, 20)):
    """A dark outline around everything that is drawn."""
    px = im.load()
    uit = im.copy()
    po = uit.load()
    for x in range(16):
        for y in range(16):
            if px[x, y][3] == 0 and any(0 <= x + dx < 16 and 0 <= y + dy < 16 and px[x + dx, y + dy][3] > 0
                                        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                po[x, y] = kleur + (255,)
    return uit


def _blob(im, cx, cy, rx, ry, kleur, seed, schaduw=True):
    r = random.Random(seed)
    px = im.load()
    for x in range(16):
        for y in range(16):
            d = ((x + 0.5 - cx) / rx) ** 2 + ((y + 0.5 - cy) / ry) ** 2
            if d <= 1.0 + (r.random() - 0.5) * 0.25:
                f = 1.12 - 0.35 * ((y - (cy - ry)) / (2 * ry)) if schaduw else 1.0
                f += (r.random() - 0.5) * 0.12
                if x + y < cx + cy - rx * 0.6:
                    f += 0.08
                px[x, y] = _c(kleur, f)


# ---- items -----------------------------------------------------------------------------------------------------------------

def erts(kleur, seed, steen=(124, 118, 114)):
    im = _nieuw()
    _blob(im, 8, 9, 6.6, 5.6, steen, seed)
    r = random.Random(seed * 7)
    px = im.load()
    for _ in range(7):
        x, y = r.randint(4, 10), r.randint(5, 11)
        if px[x, y][3] and px[x + 1, y][3] and px[x, y + 1][3]:
            px[x, y] = _c(kleur, 1.18)
            px[x + 1, y] = _c(kleur, 1.0)
            px[x, y + 1] = _c(kleur, 0.82)
            if px[x + 1, y + 1][3]:
                px[x + 1, y + 1] = _c(kleur, 0.7)
    return _rand(im)


def klomp(kleur, seed, glans=False):
    im = _nieuw()
    _blob(im, 8, 9, 6.2, 5.4, kleur, seed)
    px = im.load()
    if glans:
        for x, y in ((5, 6), (6, 6), (5, 7), (10, 8)):
            px[x, y] = _c(kleur, 1.45)
        px[11, 4] = (120, 170, 230, 255)
        px[11, 5] = (90, 140, 210, 255)
    return _rand(im)


def krabbelsteen():
    im = _nieuw()
    px = im.load()
    for x in range(3, 13):
        for y in range(3, 14):
            if (x in (3, 12) and y in (3, 13)):
                continue
            f = 1.08 - 0.2 * (y - 3) / 10
            px[x, y] = _c((214, 206, 228), f)
    for x, y in ((5, 6), (6, 7), (7, 8), (8, 7), (9, 6), (7, 10), (8, 11), (10, 10)):
        px[x, y] = (150, 110, 200, 255)
    return _rand(im, (70, 60, 90))


def ruwe_steen(kleur, seed):
    im = erts(kleur, seed, steen=(110, 106, 104))
    px = im.load()
    for x in range(5, 11):
        for y in range(5, 11):
            if abs(x - 7.5) + abs(y - 7.5) <= 3.2:
                px[x, y] = _c(kleur, 1.15 - 0.08 * (y - 5))
    px[6, 6] = _c(kleur, 1.6)
    return im


def edelsteen(kleur):
    im = _nieuw()
    px = im.load()
    for x in range(16):
        for y in range(16):
            dx, dy = abs(x - 7.5), y - 3
            if 0 <= dy <= 3 and dx <= 5.5 - (3 - dy) * 0.5:
                px[x, y] = _c(kleur, 1.25 if x < 8 else 1.05)
            elif 4 <= dy <= 11 and dx <= 5.5 - (dy - 4) * 0.7:
                px[x, y] = _c(kleur, 0.95 if x < 8 else 0.72)
    px[5, 4] = (255, 255, 255, 255)
    px[6, 4] = _c(kleur, 1.7)
    px[5, 5] = _c(kleur, 1.6)
    return _rand(im)


def staaf(kleur):
    im = _nieuw()
    px = im.load()
    # an ingot lying left-down to right-up: top face, front face
    for x in range(2, 14):
        for y in range(6, 12):
            if y <= 7 and 3 <= x <= 13:
                px[x, y] = _c(kleur, 1.3)
            elif y > 7 and 2 <= x <= 12:
                px[x, y] = _c(kleur, 0.95 - (y - 8) * 0.05)
    for y in range(8, 12):
        px[13, y] = _c(kleur, 0.66)
    px[5, 6] = _c(kleur, 1.6)
    px[6, 6] = _c(kleur, 1.55)
    return _rand(im)


def houweel(kleur):
    im = _nieuw()
    px = im.load()
    for i in range(9):   # the handle, bottom-left to the middle of the head
        x, y = 2 + i, 14 - i
        px[x, y] = (122, 84, 48, 255)
        if i < 8:
            px[x + 1, y] = (92, 62, 34, 255)
    for x in range(16):   # the head: an arc around the handle's foot, bulging to the top right
        for y in range(16):
            d = math.hypot(x + 0.5 - 2, y + 0.5 - 14.5)
            hoek = math.degrees(math.atan2(14.5 - (y + 0.5), x + 0.5 - 2))
            if 11.2 <= d <= 13.4 and 12 <= hoek <= 78:
                px[x, y] = _c(kleur, 1.2 if d > 12.3 else 0.82)
    return _rand(im)


def pijlpunt(kleur, smal=False):
    im = _nieuw()
    px = im.load()
    for bx, by in ((3, 3), (9, 5), (5, 10)):
        h = 5
        for dy in range(h):
            w = (dy // 2) if not smal else (1 if dy > 1 else 0)
            for dx in range(-w, w + 1):
                x, y = bx + 2 + dx, by + dy
                if 0 <= x < 16 and 0 <= y < 16:
                    px[x, y] = _c(kleur, 1.25 if dx < 0 else 0.95)
        if smal:
            px[bx + 2, by + h] = (150, 120, 90, 255)
    return _rand(im)


def rune(kleur, glyph, seed):
    im = _nieuw()
    _blob(im, 8, 8.5, 6.6, 6.4, (176, 168, 156), seed)
    px = im.load()
    for gy, rij in enumerate(glyph):
        for gx, ch in enumerate(rij):
            if ch == "#":
                px[5 + gx, 6 + gy] = _c(kleur, 1.0)
    return _rand(im, (52, 46, 44))


def hamer():
    im = _nieuw()
    px = im.load()
    for i in range(9):
        px[4 + i, 13 - i] = (122, 84, 48, 255)
    for x in range(8, 15):
        for y in range(1, 6):
            if not (x in (8, 14) and y in (1, 5)):
                px[x, y] = _c((150, 150, 158), 1.15 if y < 3 else 0.85)
    return _rand(im)


def beitel():
    im = _nieuw()
    px = im.load()
    for i in range(6):
        for d in (0, 1):
            px[3 + i + d, 13 - i] = (122, 84, 48, 255) if d == 0 else (92, 62, 34, 255)
    for i in range(6):
        px[9 + i, 7 - i] = _c((190, 192, 200), 1.1)
        px[9 + i, 8 - i] = _c((190, 192, 200), 0.8)
    return _rand(im)


def mal(vorm):
    im = _nieuw()
    px = im.load()
    for x in range(2, 14):
        for y in range(3, 13):
            px[x, y] = _c((178, 132, 92), 1.1 - (y - 3) * 0.03)
    holte = (70, 46, 32, 255)
    if vorm == "ring":
        for x in range(16):
            for y in range(16):
                if 2.0 <= math.hypot(x - 7.5, y - 7.5) <= 3.3:
                    px[x, y] = holte
    elif vorm == "ketting":
        for t in range(0, 180, 18):
            a = math.radians(t)
            px[int(round(7.5 + 4 * math.cos(a))), int(round(5 + 5 * math.sin(a)))] = holte
    elif vorm == "amulet":
        for t in range(0, 180, 22):
            a = math.radians(t)
            px[int(round(7.5 + 4 * math.cos(a))), int(round(4 + 3 * math.sin(a)))] = holte
        for x in range(6, 10):
            for y in range(8, 12):
                px[x, y] = holte
    else:   # the guh symbol: a round head with two ears
        for x in range(16):
            for y in range(16):
                if math.hypot(x - 7.5, y - 8.5) <= 3:
                    px[x, y] = holte
        for x, y in ((4, 4), (5, 5), (11, 4), (10, 5)):
            px[x, y] = holte
    return _rand(im)


def pot(kleur, kom=False):
    im = _nieuw()
    px = im.load()
    if kom:
        for x in range(16):
            for y in range(7, 13):
                if abs(x - 7.5) <= 6.5 - (y - 7) * 0.7:
                    px[x, y] = _c(kleur, 1.1 - (y - 7) * 0.06 if x < 8 else 0.9 - (y - 7) * 0.05)
        for x in range(2, 14):
            px[x, 7] = _c(kleur, 0.6)
    else:
        for x in range(16):
            for y in range(3, 15):
                w = 2.5 if y < 5 else 5.5 - abs(y - 9.5) * 0.35
                if abs(x - 7.5) <= w:
                    px[x, y] = _c(kleur, 1.12 if x < 7 else 0.86)
        for x in range(5, 11):
            px[x, 3] = _c(kleur, 0.6)
    return _rand(im)


def sieraad(metaal, steen, vorm):
    im = _nieuw()
    px = im.load()
    mk = METAAL_KLEUR[metaal]
    if vorm == "ring":
        for x in range(16):
            for y in range(16):
                d = math.hypot(x - 7.5, y - 9)
                if 3.2 <= d <= 4.8:
                    px[x, y] = _c(mk, 1.2 if y < 9 else 0.85)
        sx, sy = 7, 4
    elif vorm == "ketting":
        for t in range(0, 181, 12):
            a = math.radians(t)
            px[int(round(7.5 + 5.5 * math.cos(a))), int(round(3 + 7 * math.sin(a)))] = _c(mk, 1.1)
        sx, sy = 7, 10
    else:
        for t in range(0, 181, 15):
            a = math.radians(t)
            px[int(round(7.5 + 5 * math.cos(a))), int(round(2 + 5 * math.sin(a)))] = _c(mk, 1.1)
        for x in range(5, 11):
            for y in range(7, 13):
                if math.hypot(x - 7.5, y - 9.5) <= 3:
                    px[x, y] = _c(mk, 1.1 if x < 8 else 0.8)
        sx, sy = 7, 9
    if steen:
        k = EDEL_KLEUR[steen]
        for dx, dy, f in ((0, 0, 1.3), (1, 0, 1.0), (0, 1, 0.9), (1, 1, 0.7)):
            px[sx + dx, sy + dy] = _c(k, f)
    return _rand(im)


def guhsymbool():
    im = _nieuw()
    px = im.load()
    zilver = METAAL_KLEUR["zilver"]
    for x in range(16):
        for y in range(16):
            if math.hypot(x - 7.5, y - 9) <= 4.6:
                px[x, y] = _c(zilver, 1.15 if x + y < 16 else 0.85)
    for x, y in ((3, 3), (4, 3), (3, 4), (4, 4), (4, 5), (11, 3), (12, 3), (11, 4), (12, 4), (11, 5)):
        px[x, y] = _c(zilver, 1.0)
    px[3, 3] = (244, 143, 177, 255)
    px[12, 3] = (244, 143, 177, 255)
    for x, y in ((6, 8), (9, 8)):
        px[x, y] = (40, 34, 40, 255)
    for x in (7, 8):
        px[x, 11] = (244, 143, 177, 255)
    return _rand(im)


def splinter(kleur):
    im = _nieuw()
    px = im.load()
    for bx, by in ((4, 4), (9, 7), (6, 10)):
        for i in range(4):
            px[bx + i // 2, by + i] = _c(kleur, 1.3 - i * 0.12)
            px[bx + i // 2 + 1, by + i] = _c(kleur, 0.85)
    return _rand(im)


def items():
    """id -> (image, Dutch name, examine text)."""
    uit = {}
    ertsen = {"koper": ("Kopererts", (205, 112, 58)), "tin": ("Tinerts", (196, 198, 190)), "ijzer": ("IJzererts", (150, 82, 58)),
              "zilver": ("Zilvererts", (232, 236, 246)), "goud": ("Gouderts", (250, 204, 60)), "kobalt": ("Kobalterts", (62, 104, 214)),
              "roosiet": ("Roosiet", (240, 122, 172)), "sterren": ("Sterrenerts", (190, 206, 255))}
    onderzoek_erts = {"koper": "Kopererts. Samen met tin wordt het brons. Liefde op het eerste smelt.",
                      "tin": "Tinerts. Zonder koper voelt het zich een beetje alleen.",
                      "ijzer": "IJzererts. Een beetje roestig, net als Opa Zakkenvol.",
                      "zilver": "Zilvererts. Glimt als een guh-oog bij taart.",
                      "goud": "Gouderts! Niet opeten, vads.",
                      "kobalt": "Kobalterts. Blauwer dan een verdrietige guh.",
                      "roosiet": "Roosiet: roze erts uit de Wormgangen. Heel vahoeg.",
                      "sterren": "Sterrenerts. Het fonkelt, zelfs in je tas."}
    for i, (k, (naam, kleur)) in enumerate(ertsen.items()):
        uit["gs_erts_" + k] = (erts(kleur, 11 + i), naam, onderzoek_erts[k])
    uit["gs_steenkool"] = (klomp((44, 42, 48), 31), "Steenkool", "Steenkool. Stookt de oven en maakt je pootjes zwart.")
    uit["gs_klei"] = (klomp((186, 118, 86), 32), "Klei", "Een klomp klei. Eerst nat maken, dan kun je er een pot van draaien.")
    uit["gs_zachte_klei"] = (klomp((164, 98, 74), 33, glans=True), "Zachte klei", "Lekker zachte klei. Kneedbaar, net als een guh-buikje.")
    uit["gs_krabbelsteen"] = (krabbelsteen(), "Krabbelsteen", "Er zitten krabbeltjes op. Een altaar maakt er runen van.")
    uit["gs_vadsietbrok"] = (klomp((255, 86, 196), 34, glans=True), "Vadsietbrok", "Een brok vadsiet. Het zoemt een beetje. Zeldzaam!")
    uit["gs_vadsietsplinter"] = (splinter((255, 86, 196)), "Vadsietsplinters", "Splintertjes vadsiet. Tien maken een brok, zeggen de smeden.")
    for i, g in enumerate(EDELSTENEN):
        uit["gs_ruw_" + g] = (ruwe_steen(EDEL_KLEUR[g], 41 + i), "Ruwe " + EDEL_NAAM[g].lower(),
                              "Een ruwe " + EDEL_NAAM[g].lower() + ". Met een beitel wordt het pas mooi.")
        uit["gs_" + g] = (edelsteen(EDEL_KLEUR[g]), EDEL_NAAM[g], "Een geslepen " + EDEL_NAAM[g].lower() + ". Schitterend!")
    for m in METALEN + ["zilver", "goud"]:
        uit["gs_staaf_" + m] = (staaf(METAAL_KLEUR[m]), BIJV[m] + " staaf", "Een " + BIJV[m].lower() + " staaf. Klaar voor het aambeeld.")
    for m in METALEN:
        if m != "vadsiet":
            uit["gs_" + m + "_houweel"] = (houweel(METAAL_KLEUR[m]), BIJV[m] + " houweel", "Een " + BIJV[m].lower() + " houweel. Tik tik tik.")
        uit["gs_" + m + "_pijlpunt"] = (pijlpunt(METAAL_KLEUR[m]), BIJV[m] + " pijlpunten", "Pijlpunten. Puntig aan de ene kant.")
        uit["gs_" + m + "_werppijlpunt"] = (pijlpunt(METAAL_KLEUR[m], smal=True), BIJV[m] + " werppijlpunten",
                                            "Puntjes voor werppijltjes. Pas op je pootjes.")
    uit["gs_wormtand_houweel"] = (houweel((236, 224, 190)), "Wormtandhouweel", "Gemaakt van een tand van de Mijnworm. Graaft als een gek.")
    for i, (k, (naam, kleur, glyph)) in enumerate(RUNEN.items()):
        uit["gs_" + k + "_rune"] = (rune(kleur, glyph, 61 + i), naam, "Een " + naam.lower() + ". Er zit een beetje toverkracht in.")
    uit["gs_hamer"] = (hamer(), "Hamer", "Een hamer. Voor het aambeeld, niet voor je duim.")
    uit["gs_beitel"] = (beitel(), "Beitel", "Een beitel. Gebruik hem op een ruwe edelsteen.")
    for v, n in (("ring", "Ringmal"), ("ketting", "Kettingmal"), ("amulet", "Amuletmal"), ("symbool", "Symboolmal")):
        uit["gs_mal_" + v] = (mal(v), n, "Een gietvorm. Met een staaf erin bij de oven wordt het een sieraad.")
    klei_k, bak_k = (150, 140, 132), (192, 104, 62)
    uit["gs_ongebakken_pot"] = (pot(klei_k), "Ongebakken pot", "Nog zacht. Eerst in de pottenoven.")
    uit["gs_ongebakken_kom"] = (pot(klei_k, kom=True), "Ongebakken kom", "Nog zacht. Eerst in de pottenoven.")
    uit["gs_pot"] = (pot(bak_k), "Pot", "Een gebakken pot. Er past van alles in, behalve een guh.")
    uit["gs_kom"] = (pot(bak_k, kom=True), "Kom", "Een kom. Perfect voor pap, soep of knabbels.")
    vorm_naam = {"ring": "ring", "ketting": "ketting", "amulet": "amulet"}
    for s in ["goud"] + EDELSTENEN:
        for v in ("ring", "ketting", "amulet"):
            naam = ("Gouden " + vorm_naam[v]) if s == "goud" else (EDEL_NAAM[s] + vorm_naam[v])
            uit["gs_" + s + "_" + v] = (sieraad("goud", None if s == "goud" else s, v), naam,
                                       "Een " + naam.lower() + ". Glimt mooi. Een tovenaar kan er iets mee.")
    uit["gs_guhsymbool"] = (guhsymbool(), "Guhsymbool", "Een zilveren guhsymbool. Het hoofdje kijkt je vriendelijk aan.")
    return uit


# ---- blocks ----------------------------------------------------------------------------------------------------------------

def rots_tex(steen, speck, seed, edel=False, leeg=False):
    r = random.Random(seed)
    im = Image.new("RGBA", (16, 16))
    px = im.load()
    for x in range(16):
        for y in range(16):
            px[x, y] = _c(steen, 0.9 + r.random() * 0.2 - (0.12 if leeg else 0))
    for _ in range(10):
        x, y = r.randrange(15), r.randrange(15)
        px[x, y] = _c(steen, 0.72)
    if leeg:
        for x, y in ((3, 4), (4, 5), (5, 5), (6, 6), (10, 9), (11, 10), (11, 11)):
            px[x, y] = _c(steen, 0.55)
        return im
    kleuren = [EDEL_KLEUR[g] for g in EDELSTENEN[:4]] if edel else [speck]
    for i in range(9):
        x, y = r.randrange(1, 14), r.randrange(1, 14)
        k = kleuren[i % len(kleuren)]
        px[x, y] = _c(k, 1.2)
        px[x + 1, y] = _c(k, 0.95)
        px[x, y + 1] = _c(k, 0.8)
    return im


def altaar_tex(kleur, glyph):
    im = Image.new("RGBA", (16, 16))
    px = im.load()
    r = random.Random(sum(kleur))
    for x in range(16):
        for y in range(16):
            f = 0.92 + r.random() * 0.12
            if x in (0, 15) or y in (0, 15):
                f *= 0.75
            px[x, y] = _c((150, 146, 140), f)
    for gy, rij in enumerate(glyph):
        for gx, ch in enumerate(rij):
            if ch == "#":
                for dx in (0, 1):
                    for dy in (0, 1):
                        px[3 + gx * 2 + dx, 3 + gy * 2 + dy] = _c(kleur, 1.1 if dx == 0 else 0.9)
    return im


def water_tex():
    im = Image.new("RGBA", (16, 16))
    px = im.load()
    r = random.Random(5)
    for x in range(16):
        for y in range(16):
            px[x, y] = _c((58, 112, 196), 0.92 + r.random() * 0.16)
    for x, y in ((3, 3), (4, 3), (10, 6), (11, 6), (6, 11), (7, 11)):
        px[x, y] = (150, 196, 240, 255)
    return im


def gloed_tex():
    im = Image.new("RGBA", (16, 16))
    px = im.load()
    for x in range(16):
        for y in range(16):
            d = math.hypot(x - 7.5, y - 9) / 9
            px[x, y] = _c((255, 150, 40), max(0.35, 1.25 - d))
    return im


def _el(van, tot, tex, faces=("north", "east", "south", "west", "up", "down"), tops=None):
    f = {}
    for k in faces:
        t = tops if (tops and k in ("up", "down")) else tex
        f[k] = {"texture": t}
    return {"from": van, "to": tot, "faces": f}


def rots_model(tex):
    return {"parent": "minecraft:block/block", "ambientocclusion": True,
            "textures": {"particle": tex, "r": tex},
            "elements": [_el([1, 0, 1], [15, 8, 14], "#r"), _el([2.5, 8, 2.5], [12.5, 12.5, 12], "#r"),
                         _el([9, 0, 9.5], [15.5, 6, 15.5], "#r"), _el([4, 12.5, 4], [9, 14, 9], "#r")],
            "display": {"gui": {"rotation": [30, 225, 0], "scale": [0.625, 0.625, 0.625]}}}


def stations():
    m = {}
    m["gs_pottenbakkerswiel"] = {"parent": "minecraft:block/block", "textures": {
        "particle": "minecraft:block/stripped_spruce_log", "hout": "minecraft:block/stripped_spruce_log", "plank": "minecraft:block/spruce_planks",
        "schijf": "minecraft:block/terracotta", "klei": "guhs:block/gs_klei_bol"},
        "elements": [_el([2, 0, 2], [14, 2, 14], "#plank"), _el([5, 2, 5], [11, 8, 11], "#hout"),
                     _el([1, 8, 1], [15, 10, 15], "#schijf"), _el([5.5, 10, 5.5], [10.5, 13.5, 10.5], "#klei")]}
    m["gs_pottenoven"] = {"parent": "minecraft:block/block", "textures": {
        "particle": "minecraft:block/bricks", "steen": "minecraft:block/bricks", "gloed": "guhs:block/gs_gloed"},
        "elements": [_el([0, 0, 0], [16, 11, 16], "#steen"), _el([2, 11, 2], [14, 14, 14], "#steen"), _el([5, 14, 5], [11, 16, 11], "#steen"),
                     {"from": [4, 1, -0.05], "to": [12, 8, 0], "faces": {"north": {"texture": "#gloed"}}}]}
    m["gs_waterton"] = {"parent": "minecraft:block/block", "textures": {
        "particle": "minecraft:block/barrel_side", "zij": "minecraft:block/barrel_side", "bodem": "minecraft:block/barrel_bottom",
        "water": "guhs:block/gs_water"},
        "elements": [_el([2, 0, 2], [14, 13, 14], "#zij", tops="#bodem"),
                     {"from": [3, 12.5, 3], "to": [13, 13.05, 13], "faces": {"up": {"texture": "#water"}}}]}
    return m


def altaar_model(rune):
    return {"parent": "minecraft:block/block", "textures": {
        "particle": "minecraft:block/stone_bricks", "voet": "minecraft:block/stone_bricks", "zuil": "minecraft:block/chiseled_stone_bricks",
        "top": f"guhs:block/gs_altaar_{rune}", "zijkant": "minecraft:block/polished_andesite"},
        "elements": [_el([0, 0, 0], [16, 3, 16], "#voet"), _el([3, 3, 3], [13, 9, 13], "#zuil"),
                     {"from": [0.5, 9, 0.5], "to": [15.5, 12, 15.5], "faces": {
                         "up": {"texture": "#top"}, "down": {"texture": "#zijkant"},
                         **{k: {"texture": "#zijkant"} for k in ("north", "east", "south", "west")}}}]}


DRAAI = {"north": 0, "east": 90, "south": 180, "west": 270}


def build(h=None):
    os.makedirs(TEX_I, exist_ok=True)
    os.makedirs(TEX_B, exist_ok=True)
    teksten = dict(TEKSTEN)
    for iid, (im, naam, onderzoek) in items().items():
        im.save(os.path.join(TEX_I, iid + ".png"))
        _w(os.path.join(A, "models", "item", iid + ".json"), {"parent": "minecraft:item/generated", "textures": {"layer0": "guhs:item/" + iid}})
        _w(os.path.join(A, "items", iid + ".json"), {"model": {"type": "minecraft:model", "model": "guhs:item/" + iid}})
        teksten["item.guhs." + iid] = naam
        teksten["guhscape.onderzoek.guhs." + iid] = onderzoek
    # rocks
    varianten = {}
    for i, (k, (naam, steen, speck)) in enumerate(ROTSEN.items()):
        rots_tex(steen, speck, 100 + i, edel=(k == "edelsteen")).save(os.path.join(TEX_B, f"gs_rots_{k}.png"))
        _w(os.path.join(A, "models", "block", f"gs_rots_{k}.json"), rots_model(f"guhs:block/gs_rots_{k}"))
        varianten[f"soort={k},vol=true"] = {"model": f"guhs:block/gs_rots_{k}"}
        varianten[f"soort={k},vol=false"] = {"model": "guhs:block/gs_rots_leeg"}
        teksten[f"gui.guhs.guhscape.berg.rots.{k}"] = naam
    rots_tex((104, 100, 98), None, 99, leeg=True).save(os.path.join(TEX_B, "gs_rots_leeg.png"))
    _w(os.path.join(A, "models", "block", "gs_rots_leeg.json"), rots_model("guhs:block/gs_rots_leeg"))
    _w(os.path.join(A, "blockstates", "gs_rots.json"), {"variants": varianten})
    # stations
    klomp((186, 118, 86), 32).save(os.path.join(TEX_B, "gs_klei_bol.png"))
    water_tex().save(os.path.join(TEX_B, "gs_water.png"))
    gloed_tex().save(os.path.join(TEX_B, "gs_gloed.png"))
    for naam, model in stations().items():
        _w(os.path.join(A, "models", "block", naam + ".json"), model)
        _w(os.path.join(A, "blockstates", naam + ".json"), {"variants": {
            f"facing={f}": ({"model": "guhs:block/" + naam, "y": y} if y else {"model": "guhs:block/" + naam}) for f, y in DRAAI.items()}})
    _w(os.path.join(A, "blockstates", "gs_oven.json"), {"variants": {
        f"facing={f}": ({"model": "minecraft:block/blast_furnace_on", "y": y} if y else {"model": "minecraft:block/blast_furnace_on"})
        for f, y in DRAAI.items()}})
    aambeeld = {"east": 270, "north": 180, "south": 0, "west": 90}
    _w(os.path.join(A, "blockstates", "gs_aambeeld.json"), {"variants": {
        f"facing={f}": ({"model": "minecraft:block/anvil", "y": y} if y else {"model": "minecraft:block/anvil"}) for f, y in aambeeld.items()}})
    # altars
    av = {}
    for k, (naam, kleur, glyph) in RUNEN.items():
        altaar_tex(kleur, glyph).save(os.path.join(TEX_B, f"gs_altaar_{k}.png"))
        _w(os.path.join(A, "models", "block", f"gs_runenaltaar_{k}.json"), altaar_model(k))
        av[f"rune={k}"] = {"model": f"guhs:block/gs_runenaltaar_{k}"}
        teksten[f"gui.guhs.guhscape.berg.altaar.{ALTAAR_SLEUTEL[k]}"] = ALTAAR[k]
    _w(os.path.join(A, "blockstates", "gs_runenaltaar.json"), {"variants": av})
    if h is not None:
        for k, nl in teksten.items():
            h.lang(k, nl, nl)
    return teksten


# key -> Dutch text (en_us gets the same)
TEKSTEN = {
    "block.guhs.gs_rots": "Rots",
    "block.guhs.gs_oven": "Oven",
    "block.guhs.gs_aambeeld": "Aambeeld",
    "block.guhs.gs_pottenbakkerswiel": "Pottenbakkerswiel",
    "block.guhs.gs_pottenoven": "Pottenoven",
    "block.guhs.gs_waterton": "Waterton",
    "block.guhs.gs_runenaltaar": "Runenaltaar",
    "gui.guhs.guhscape.berg.rots.leeg": "Lege rots",
    "gui.guhs.guhscape.berg.station.oven": "Oven",
    "gui.guhs.guhscape.berg.station.aambeeld": "Aambeeld",
    "gui.guhs.guhscape.berg.station.pottenbakkerswiel": "Pottenbakkerswiel",
    "gui.guhs.guhscape.berg.station.pottenoven": "Pottenoven",
    "gui.guhs.guhscape.berg.station.waterton": "Waterton",
    "gui.guhs.guhscape.berg.actie.mijnen": "Mijnen",
    "gui.guhs.guhscape.berg.actie.runen_maken": "Runen-maken",
    "gui.guhs.guhscape.berg.actie.oven": "Smelten",
    "gui.guhs.guhscape.berg.actie.aambeeld": "Smeden",
    "gui.guhs.guhscape.berg.actie.pottenbakkerswiel": "Vormen",
    "gui.guhs.guhscape.berg.actie.pottenoven": "Bakken",
    "gui.guhs.guhscape.berg.actie.waterton": "Klei-natmaken",
    # mining
    "gui.guhs.guhscape.berg.mijnen_begin": "Je zwaait je houweel naar de rots.",
    "gui.guhs.guhscape.berg.erts_gekregen": "Je hakt wat %s los.",
    "gui.guhs.guhscape.berg.edelsteen_gekregen": "Je hakt een %s uit de ader. Glim glim!",
    "gui.guhs.guhscape.berg.edelsteen_gevonden": "Tussen het puin glinstert iets: je vindt een %s!",
    "gui.guhs.guhscape.berg.rots_leeg": "Er zit nu geen erts in deze rots. Even geduld, vads.",
    "gui.guhs.guhscape.berg.vol": "Je inventaris is te vol om nog meer te dragen.",
    "gui.guhs.guhscape.berg.te_laag_rots": "Je hebt Mijnbouw-level %s nodig om deze rots te mijnen.",
    "gui.guhs.guhscape.berg.geen_houweel": "Je hebt een houweel nodig. Met je pootjes kom je niet ver.",
    "gui.guhs.guhscape.berg.houweel_te_zwaar": "Dat houweel is nog te zwaar: je hebt Mijnbouw-level %s nodig.",
    # making
    "gui.guhs.guhscape.berg.scherm.oven": "Wat wil je smelten?",
    "gui.guhs.guhscape.berg.scherm.aambeeld": "Wat wil je smeden?",
    "gui.guhs.guhscape.berg.scherm.pottenbakkerswiel": "Wat wil je vormen?",
    "gui.guhs.guhscape.berg.scherm.pottenoven": "Wat wil je bakken?",
    "gui.guhs.guhscape.berg.scherm.waterton": "Klei natmaken",
    "gui.guhs.guhscape.berg.groep.staven": "Staven",
    "gui.guhs.guhscape.berg.groep.sieraden": "Sieraden",
    "gui.guhs.guhscape.berg.groep.klei": "Klei",
    "gui.guhs.guhscape.berg.groep.edelstenen": "Edelstenen",
    "gui.guhs.guhscape.berg.groep.brons": "Brons",
    "gui.guhs.guhscape.berg.groep.ijzer": "IJzer",
    "gui.guhs.guhscape.berg.groep.staal": "Staal",
    "gui.guhs.guhscape.berg.groep.kobalt": "Kobalt",
    "gui.guhs.guhscape.berg.groep.roosstaal": "Roosstaal",
    "gui.guhs.guhscape.berg.groep.sterrijzer": "Sterrijzer",
    "gui.guhs.guhscape.berg.groep.vadsiet": "Vadsiet",
    "gui.guhs.guhscape.berg.aantal": "Hoeveel?",
    "gui.guhs.guhscape.berg.alles": "Alles",
    "gui.guhs.guhscape.berg.vereist": "Vereist: %s %s",
    "gui.guhs.guhscape.berg.geeft": "Geeft er %s per keer.",
    "gui.guhs.guhscape.berg.komt_nog": "Dit kan nog niet gesmeed worden (komt nog).",
    "gui.guhs.guhscape.berg.bestaat_nog_niet": "Dat bestaat nog niet in Oud-Guhland. Komt nog!",
    "gui.guhs.guhscape.berg.te_laag": "Je hebt %s %s nodig om dat te maken.",
    "gui.guhs.guhscape.berg.geen_gereedschap": "Daarvoor heb je een %s nodig.",
    "gui.guhs.guhscape.berg.te_weinig": "Je hebt niet genoeg spullen: je hebt %s nodig.",
    "gui.guhs.guhscape.berg.geen_klei": "Je hebt geen klei bij je om nat te maken.",
    "gui.guhs.guhscape.berg.ijzer_mislukt": "Het ijzer is te onzuiver en smelt weg. Njeg.",
    "gui.guhs.guhscape.berg.gruis": "Krak! Je slaat de %s per ongeluk tot gruis.",
    "gui.guhs.guhscape.berg.gemaakt.oven": "Je smelt het erts tot een %s.",
    "gui.guhs.guhscape.berg.gemaakt.sieraad": "Je giet een %s. Mooi, vads!",
    "gui.guhs.guhscape.berg.gemaakt.aambeeld": "Je smeedt: %s.",
    "gui.guhs.guhscape.berg.gemaakt.pottenbakkerswiel": "Je draait een %s op het wiel.",
    "gui.guhs.guhscape.berg.gemaakt.pottenoven": "Je bakt een %s in de pottenoven.",
    "gui.guhs.guhscape.berg.gemaakt.waterton": "Je maakt de klei nat: %s.",
    "gui.guhs.guhscape.berg.gemaakt.beitel": "Je slijpt een %s.",
    # runes
    "gui.guhs.guhscape.berg.geen_krabbelsteen": "Je hebt geen krabbelsteen bij je. Het altaar zoemt teleurgesteld.",
    "gui.guhs.guhscape.berg.runen_gemaakt": "Het altaar gloeit en je krabbelsteen wordt %s x %s.",
    # examine
    "gui.guhs.guhscape.berg.onderzoek.rots.koper": "Een rots met koper erin. Glimt een beetje oranje.",
    "gui.guhs.guhscape.berg.onderzoek.rots.tin": "Een rots met tin erin. Grijs, maar met een gouden hartje.",
    "gui.guhs.guhscape.berg.onderzoek.rots.klei": "Een kleirots. Zacht genoeg om op te kauwen. (Niet doen.)",
    "gui.guhs.guhscape.berg.onderzoek.rots.krabbel": "Een blok vol krabbeltjes. De Runensteengroeve is ver; dit stukje is meegesmokkeld.",
    "gui.guhs.guhscape.berg.onderzoek.rots.ijzer": "Een rots met ijzer erin.",
    "gui.guhs.guhscape.berg.onderzoek.rots.zilver": "Een rots met zilver erin. Glinster glinster.",
    "gui.guhs.guhscape.berg.onderzoek.rots.kool": "Een rots vol steenkool. Zwart als de nacht in de Wormgangen.",
    "gui.guhs.guhscape.berg.onderzoek.rots.goud": "Een rots met goud erin! Je oortjes gaan er recht van staan.",
    "gui.guhs.guhscape.berg.onderzoek.rots.edelsteen": "Een ader vol edelstenen. Wat zou erin zitten?",
    "gui.guhs.guhscape.berg.onderzoek.rots.leeg": "Deze rots is leeg. Er groeit vast weer wat erts in.",
    "gui.guhs.guhscape.berg.onderzoek.oven": "Een hete oven. Smelt erts tot staven, en met een mal giet je er sieraden in.",
    "gui.guhs.guhscape.berg.onderzoek.aambeeld": "Een aambeeld. Neem een hamer mee en een staaf, dan wordt het wat.",
    "gui.guhs.guhscape.berg.onderzoek.pottenbakkerswiel": "Een pottenbakkerswiel. Draai, draai, draai, njeg.",
    "gui.guhs.guhscape.berg.onderzoek.pottenoven": "Een pottenoven met een guh-oortje erop. Bakt potten en kommen hard.",
    "gui.guhs.guhscape.berg.onderzoek.waterton": "Een ton met water. Hier maak je klei nat. Niet in springen.",
    "gui.guhs.guhscape.berg.onderzoek.altaar": "Het %s. Met krabbelsteen maak je hier een %s.",
}


def _direct():
    teksten = build()
    _w(os.path.join("tools", "lang", "en", "guhscape_berg.json"), dict(teksten))
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            d = json.load(f)
        nieuw = [k for k in teksten if k not in d]
        d.update(teksten)
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            json.dump(d, f, indent=2, ensure_ascii=False)
            f.write("\n")
    print(f"guhscape_berg: {len(items())} items, rocks/stations/altars, {len(teksten)} texts")


if __name__ == "__main__":
    _direct()
