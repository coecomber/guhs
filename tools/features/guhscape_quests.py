"""
1.14 Guhscape, golf 3 slice quests. Java: feature/guhscape/quest (GsQuests, GsGesprek, GsBoerderij, KokQuest, WolQuest,
PijlenpikkerQuest, client/GsQuestHud, GsQuestTab, ...).

  - the quests' items guhs:gs_* (item definitions, models, 16x16 textures drawn here; a few use vanilla item textures);
  - the GUI bits: textures/gui/guhscape/quest/pijl.png (the tracker's arrow over the target) and ster.png (the minimap star);
  - the texts: item names, their examine lines (guhscape.onderzoek.guhs.gs_*, the ui slice's key form) and EVERY
    T("key", "Dutch text") found in feature/guhscape/quest/**.java (the Dutch text in the code is the source; key
    gui.guhs.guhscape.quest.<key>). The same key with two different texts is an error.

Standalone (from the project root): python tools/features/guhscape_quests.py
(nl_nl and en_us both get the Dutch texts, as the Guhscape brief says; also writes tools/lang/en/guhscape_quests.json)
"""
import json
import os
import re
import sys

from PIL import Image

A = os.path.join("src", "main", "resources", "assets", "guhs")
JAVA = os.path.join("src", "main", "java", "nl", "juiced", "guhs", "feature", "guhscape", "quest")
TEX_ITEM = os.path.join(A, "textures", "item")
TEX_GUI = os.path.join(A, "textures", "gui", "guhscape", "quest")

# id -> (name, examine, texture: "vanilla:<path>" or a drawing function name)
ITEMS = {
    "gs_emmer": ("Lege emmer", "Een lege emmer. Hij lekt niet. Niet veel.", "vanilla:item/bucket"),
    "gs_emmer_melk": ("Emmer melk", "Een emmer verse melk. Nog lauw. Niet morsen.", "vanilla:item/milk_bucket"),
    "gs_pot": ("Lege pot", "Een lege pot. Daar past alles in, behalve wat er al in zit.", "pot"),
    "gs_pot_meel": ("Pot meel", "Een pot fijn meel. Zo fijn als poedersuiker.", "pot_meel"),
    "gs_ei": ("Vers ei", "Een vers ei. Het is nog warm. Gerda doet alsof het haar niks kan schelen.", "vanilla:item/egg"),
    "gs_graan": ("Graan", "Een handje graan. Nog geen meel. Het moet nog even door de molen.", "vanilla:item/wheat"),
    "gs_schapenschaar": ("Schapenschaar", "De schapenschaar van Boerin Kluwen. Alleen voor wol. Geen staartjes, geen oortjes.", "vanilla:item/shears"),
    "gs_wolpluk": ("Pluk wol", "Een pluk wol. Vol stro en klitten. Eerst spinnen.", "wolpluk"),
    "gs_bol_wol": ("Bol wol", "Een bolletje wol. Zacht, rond en een beetje trots.", "bol_wol"),
    "gs_ijzerdraad": ("IJzerdraad", "Een rolletje ijzerdraad. Koopman Allesheb had het echt.", "ijzerdraad"),
    "gs_knoopje": ("Knoopje", "Een glimmend knoopje uit de koekjespot van Oma Opraap. Het ruikt naar koekje.", "knoopje"),
    "gs_pijlenpikker": ("Pijlenpikker", "Pikkie, een blikken kraaitje op je rug. Hij raapt je pijlen op en kijkt je verwijtend aan als je mist.", "pijlenpikker"),
    "gs_koksmuts": ("Koksmuts van Knabbelstede", "Een beetje meel erin. Dat gaat er nooit meer uit.", "koksmuts"),
    "gs_oefenvlaai": ("Oefenvlaai", "Gebakken in iemands slaap. Smaakt naar dromen en een tikje aangebrand.", "vlaai"),
    "gs_roze_oortjesmuts": ("Roze oortjesmuts", "Gebreid van het restje van Sjaaks trui. Er zit een kraaienveertje in.", "oortjesmuts"),
    "gs_kraaienknoopje": ("Kraaienknoopje", "Een bedankje in kraaientaal. Het glimt als je het niet aankijkt.", "kraaienknoopje"),
}

EXTRA = {
    "gui.guhs.guhscape.quest.npc.molenaar_wiekewaai": "Molenaar Wiekewaai",
    "gui.guhs.guhscape.quest.npc.uitvinder_vergeetbout": "Uitvinder Vergeetbout",
    "gui.guhs.guhscape.quest.npc.molenaar_wiekewaai.onderzoek": "De molenaar van De Knarsende Wiek. Hij legt alles uit, en dan nog een keer.",
    "gui.guhs.guhscape.quest.npc.uitvinder_vergeetbout.onderzoek": "Een verstrooide uitvinder met een vliegbril en pluishaar. Er steekt een schroevendraaier uit zijn oor.",
}


# ---------------------------------------------------------------------------------------------------------------------------
# little drawings (16 x 16, RGBA)
# ---------------------------------------------------------------------------------------------------------------------------
def leeg():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def pix(im, pts, kleur):
    px = im.load()
    for (x, y) in pts:
        if 0 <= x < 16 and 0 <= y < 16:
            px[x, y] = kleur + ((255,) if len(kleur) == 3 else ())


def rond(cx, cy, r, binnen=True):
    uit = []
    for y in range(16):
        for x in range(16):
            d = ((x + 0.5 - cx) ** 2 + (y + 0.5 - cy) ** 2) ** 0.5
            if (d <= r) if binnen else (r - 1 < d <= r):
                uit.append((x, y))
    return uit


def rand_om(im, kleur):
    """A dark outline around everything drawn."""
    px = im.load()
    rand = []
    for y in range(16):
        for x in range(16):
            if px[x, y][3] == 0 and any(0 <= x + dx < 16 and 0 <= y + dy < 16 and px[x + dx, y + dy][3] > 0 and px[x + dx, y + dy][:3] != kleur
                                       for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                rand.append((x, y))
    pix(im, rand, kleur)


def t_pot(meel=False):
    im = leeg()
    klei, donker, licht = (176, 104, 70), (120, 66, 44), (210, 140, 100)
    for y in range(5, 15):
        w = 4 if y in (5, 6) else 5 if y in (7, 13, 14) else 6
        pix(im, [(x, y) for x in range(8 - w, 8 + w)], klei)
        pix(im, [(8 - w, y)], donker)
        pix(im, [(9, y) for _ in [0] if 7 < y < 13], licht)
    pix(im, [(x, 4) for x in range(3, 13)], donker)
    pix(im, [(x, 5) for x in range(4, 12)], (60, 34, 24) if not meel else (245, 240, 228))
    if meel:
        pix(im, [(x, 4) for x in range(5, 11)], (250, 247, 238))
        pix(im, [(x, 3) for x in range(6, 10)], (236, 230, 216))
        pix(im, [(12, 2), (4, 3), (13, 5)], (240, 236, 226))
    pix(im, [(x, 10) for x in range(3, 13)], (226, 130, 160))     # a pink band
    rand_om(im, (40, 24, 16))
    return im


def t_wolpluk():
    im = leeg()
    wit, schaduw, stro = (240, 236, 228), (200, 194, 184), (214, 180, 90)
    for (cx, cy, r) in ((6, 9, 3.6), (10, 8, 3.4), (8, 6, 3), (9, 11, 3)):
        pix(im, rond(cx, cy, r), wit)
    pix(im, [(5, 11), (6, 12), (11, 11), (12, 10), (7, 13)], schaduw)
    pix(im, [(4, 7), (5, 6), (12, 5), (13, 4), (9, 13), (10, 14)], stro)
    rand_om(im, (110, 100, 90))
    return im


def t_bol_wol():
    im = leeg()
    basis, licht, donker = (236, 220, 200), (252, 244, 232), (196, 176, 156)
    pix(im, rond(8, 8.5, 6), basis)
    for y in range(3, 15):
        for x in range(2, 15):
            if ((x + 0.5 - 8) ** 2 + (y + 0.5 - 8.5) ** 2) ** 0.5 <= 6 and (x - y) % 3 == 0:
                pix(im, [(x, y)], donker)
    pix(im, [(6, 5), (7, 4), (5, 6)], licht)
    pix(im, [(13, 13), (14, 14), (15, 14)], basis)   # the loose end
    rand_om(im, (110, 90, 70))
    return im


def t_ijzerdraad():
    im = leeg()
    grijs, licht, donker = (150, 154, 162), (214, 218, 226), (90, 94, 104)
    for (cx, cy) in ((8, 8),):
        for r in (5.5, 3.5):
            pix(im, rond(cx, cy, r, binnen=False), grijs)
    pix(im, [(5, 4), (6, 3), (10, 6), (6, 7)], licht)
    pix(im, [(12, 12), (13, 13), (14, 13), (15, 12)], grijs)
    pix(im, [(9, 12), (11, 10), (4, 10)], donker)
    rand_om(im, (50, 52, 60))
    return im


def t_knoopje():
    im = leeg()
    roze, donker, licht = (236, 130, 170), (180, 80, 120), (255, 196, 220)
    pix(im, rond(8, 8, 5.5), roze)
    pix(im, rond(8, 8, 5.5, binnen=False), donker)
    pix(im, [(6, 6), (9, 6), (6, 9), (9, 9)], donker)
    pix(im, [(5, 4), (4, 5)], licht)
    rand_om(im, (90, 40, 60))
    return im


def t_kraaienknoopje():
    im = leeg()
    goud, donker, licht = (232, 190, 70), (170, 120, 30), (255, 240, 170)
    pix(im, rond(7, 9, 4.6), goud)
    pix(im, rond(7, 9, 4.6, binnen=False), donker)
    pix(im, [(6, 8), (8, 8), (6, 10), (8, 10)], donker)
    pix(im, [(5, 6), (4, 7)], licht)
    zwart = (40, 40, 54)
    pix(im, [(11, 2), (12, 3), (12, 4), (13, 4), (13, 5), (12, 6), (11, 5), (14, 3)], zwart)   # a crow's feather
    pix(im, [(12, 2), (13, 3)], (90, 90, 120))
    rand_om(im, (60, 40, 20))
    return im


def t_pijlenpikker():
    im = leeg()
    blik, licht, donker = (160, 166, 176), (214, 220, 230), (96, 100, 112)
    pix(im, rond(8, 9.5, 4.8), blik)                                  # body
    pix(im, rond(11, 5.5, 2.8), blik)                                 # head
    pix(im, [(14, 5), (15, 5), (14, 6)], (232, 180, 60))              # beak
    pix(im, [(11, 5)], (236, 130, 170))                               # the button eye
    pix(im, [(5, 7), (4, 8), (3, 9), (4, 10), (5, 11), (6, 12)], donker)   # wing
    pix(im, [(6, 8), (7, 7)], licht)
    pix(im, [(1, 11), (2, 11), (2, 12), (3, 12)], donker)             # tail
    pix(im, [(7, 14), (7, 15), (10, 14), (10, 15)], (232, 180, 60))   # legs
    # a little gear on the side
    pix(im, rond(8, 10, 1.6), (232, 190, 70))
    pix(im, [(8, 8), (8, 12), (6, 10), (10, 10)], (170, 120, 30))
    pix(im, [(12, 2), (12, 1)], (236, 130, 170))                      # a pink feather on its head
    rand_om(im, (40, 42, 50))
    return im


def t_koksmuts():
    im = leeg()
    wit, schaduw = (246, 244, 238), (206, 202, 196)
    for (cx, cy, r) in ((5, 6, 3.2), (8, 4.5, 3.6), (11, 6, 3.2)):
        pix(im, rond(cx, cy, r), wit)
    pix(im, [(x, y) for x in range(4, 12) for y in range(7, 13)], wit)
    pix(im, [(x, 12) for x in range(4, 12)], schaduw)
    pix(im, [(5, 9), (7, 10), (10, 8)], (236, 228, 210))              # flour
    pix(im, [(x, 11) for x in range(4, 12)], (236, 130, 170))         # a pink band
    rand_om(im, (110, 104, 96))
    return im


def t_vlaai():
    im = leeg()
    korst, vulling, donker = (214, 160, 90), (150, 44, 64), (120, 70, 30)
    pix(im, rond(8, 8.5, 6.8), korst)
    pix(im, rond(8, 8.5, 5), vulling)
    for i in range(-4, 5, 2):
        pix(im, [(8 + i, 8 + k) for k in range(-4, 5) if ((i) ** 2 + k ** 2) ** 0.5 <= 5], korst)
    pix(im, [(3, 6), (12, 12), (4, 12)], donker)                      # a bit burnt
    pix(im, [(6, 4), (7, 3)], (236, 196, 130))
    rand_om(im, (80, 46, 20))
    return im


def t_oortjesmuts():
    im = leeg()
    roze, donker, licht = (240, 150, 186), (196, 96, 138), (255, 204, 222)
    pix(im, [(x, y) for x in range(3, 13) for y in range(7, 14)], roze)
    pix(im, rond(8, 8, 5), roze)
    pix(im, [(3, 2), (3, 3), (4, 3), (3, 4), (4, 4), (5, 4), (4, 5), (5, 5)], roze)        # left ear
    pix(im, [(12, 2), (12, 3), (11, 3), (12, 4), (11, 4), (10, 4), (11, 5), (10, 5)], roze)  # right ear
    pix(im, [(4, 4), (11, 4)], licht)
    for x in range(3, 13):
        pix(im, [(x, 13)], donker if x % 2 else licht)                 # the knitted rim
    pix(im, [(6, 9), (9, 10), (7, 11)], donker)
    pix(im, [(10, 7), (11, 6)], (40, 40, 54))                         # a crow's feather
    rand_om(im, (110, 50, 80))
    return im


TEKENING = {"pot": lambda: t_pot(False), "pot_meel": lambda: t_pot(True), "wolpluk": t_wolpluk, "bol_wol": t_bol_wol,
            "ijzerdraad": t_ijzerdraad, "knoopje": t_knoopje, "kraaienknoopje": t_kraaienknoopje, "pijlenpikker": t_pijlenpikker,
            "koksmuts": t_koksmuts, "vlaai": t_vlaai, "oortjesmuts": t_oortjesmuts}


def t_pijl():
    """The tracker's arrow over the target: a fat downward arrow, warm yellow with a pink edge and a light top."""
    im = leeg()
    geel, licht, roze = (255, 224, 96), (255, 248, 200), (206, 88, 136)
    pts = [(x, y) for y in range(1, 8) for x in range(5, 11)]
    for y in range(8, 15):
        w = 14 - y
        pts += [(x, y) for x in range(8 - w, 8 + w)]
    pix(im, pts, geel)
    pix(im, [(6, y) for y in range(2, 8)] + [(7, 2)], licht)
    rand_om(im, roze)
    return im


def t_ster():
    im = Image.new("RGBA", (9, 9), (0, 0, 0, 0))
    px = im.load()
    pts = [(4, 0), (4, 1), (3, 2), (4, 2), (5, 2), (0, 3), (1, 3), (2, 3), (3, 3), (4, 3), (5, 3), (6, 3), (7, 3), (8, 3),
           (2, 4), (3, 4), (4, 4), (5, 4), (6, 4), (2, 5), (3, 5), (5, 5), (6, 5), (1, 6), (2, 6), (6, 6), (7, 6), (1, 7), (7, 7)]
    for (x, y) in pts:
        px[x, y] = (255, 224, 96, 255)
    for (x, y) in ((4, 2), (4, 3), (3, 3)):
        px[x, y] = (255, 248, 200, 255)
    return im


# ---------------------------------------------------------------------------------------------------------------------------
# texts out of the Java sources
# ---------------------------------------------------------------------------------------------------------------------------
T_RE = re.compile(r'\bT\(\s*"([a-z0-9_.]+)"\s*,\s*"((?:[^"\\]|\\.)*)"', re.S)


def java_teksten():
    uit, fout = {}, []
    for root, _, files in os.walk(JAVA):
        for f in files:
            if not f.endswith(".java"):
                continue
            src = open(os.path.join(root, f), encoding="utf-8").read()
            for m in T_RE.finditer(src):
                k = "gui.guhs.guhscape.quest." + m.group(1)
                v = bytes(m.group(2), "utf-8").decode("unicode_escape").encode("latin-1").decode("utf-8")
                if k in uit and uit[k] != v:
                    fout.append(f"{k}: '{uit[k]}' vs '{v}' ({f})")
                uit[k] = v
    return uit, fout


def _w(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def build():
    os.makedirs(TEX_ITEM, exist_ok=True)
    os.makedirs(TEX_GUI, exist_ok=True)
    teksten = dict(EXTRA)
    for iid, (naam, onderzoek, tex) in ITEMS.items():
        if tex.startswith("vanilla:"):
            laag = "minecraft:" + tex.split(":", 1)[1]
        else:
            TEKENING[tex]().save(os.path.join(TEX_ITEM, iid + ".png"))
            laag = "guhs:item/" + iid
        _w(os.path.join(A, "models", "item", iid + ".json"), {"parent": "minecraft:item/generated", "textures": {"layer0": laag}})
        _w(os.path.join(A, "items", iid + ".json"), {"model": {"type": "minecraft:model", "model": "guhs:item/" + iid}})
        teksten["item.guhs." + iid] = naam
        teksten["guhscape.onderzoek.guhs." + iid] = onderzoek
    t_pijl().save(os.path.join(TEX_GUI, "pijl.png"))
    t_ster().save(os.path.join(TEX_GUI, "ster.png"))
    uit, fout = java_teksten()
    if fout:
        print("SAME KEY, DIFFERENT TEXT:")
        for f in fout:
            print("  " + f)
        sys.exit(1)
    teksten.update(uit)
    return teksten


def main():
    teksten = build()
    _w(os.path.join("tools", "lang", "en", "guhscape_quests.json"), dict(sorted(teksten.items())))
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            d = json.load(f)
        d.update(teksten)
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            json.dump(d, f, indent=2, ensure_ascii=False)
            f.write("\n")
    print(f"guhscape_quests: {len(ITEMS)} items, 2 gui textures, {len(teksten)} texts")


if __name__ == "__main__":
    main()
