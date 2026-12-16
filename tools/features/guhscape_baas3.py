"""
Guhscape (1.14) golf 4, agent bazenC (Java: feature/guhscape/baas3; see guhscape/CONTRACT_GOLF4.md).

Writes (own pixel art):
  - item icons of the bosses' loot and mechanics (6)            -> textures/item, models/item, items/
  - every text of the slice (Dutch; en_us gets the same Dutch, as the brief says)
The boss models are the user's own GeckoLib files (mijnworm, draak, demon), copied as they are to
geckolib/{models,animations}/entity/guhscape/, plus the textures mijnworm, draak_roetsnoet and demon_prutsel (+ glowmasks) in
textures/entity/guhscape/ (not by this script).

Standalone (from the project root):
    python tools/features/guhscape_baas3.py
"""
import json
import os
import sys

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
from guhscape_gevecht import A, ROOT, Doek, ROZE, ROZE_D, WIT, HOUT, HOUT_D, HOUT_L, item  # noqa: E402

GEEL = (246, 206, 60, 255)
GEEL_D = (196, 150, 30, 255)
ORANJE = (250, 150, 40, 255)
ORANJE_L = (255, 214, 120, 255)
ZWART = (40, 36, 44, 255)
ROET = (58, 62, 54, 255)
ROET_L = (92, 100, 84, 255)
ROOD = (190, 40, 40, 255)
PAARS = (140, 80, 190, 255)
PAARS_L = (200, 160, 230, 255)
ZILVER = (210, 214, 222, 255)
ZILVER_D = (150, 156, 170, 255)
ZILVER_L = (245, 247, 252, 255)
STEEN = (120, 112, 104, 255)


def gloeisteen():
    d = Doek()
    d.cirkel(8, 9, 5, STEEN)
    d.cirkel(8, 9, 3.2, ORANJE)
    d.cirkel(7, 8, 1.6, ORANJE_L)
    d.p(11, 12, (90, 84, 78, 255))
    d.p(4, 11, (90, 84, 78, 255))
    return d.omlijn()


def mijnhelm():
    d = Doek()
    d.cirkel(8, 10, 5.4, GEEL)
    d.vak(2, 10, 14, 15, (0, 0, 0, 0))
    d.vak(1, 10, 15, 11, GEEL_D)
    d.vak(6, 5, 10, 8, (120, 120, 120, 255))
    d.cirkel(8, 6, 1.6, (255, 250, 190, 255))
    d.p(8, 6, WIT)
    return d.omlijn()


def wormpje():
    d = Doek()
    pts = [(3, 12), (5, 11), (7, 12), (9, 11), (11, 9), (12, 7)]
    for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
        d.lijn(x0, y0, x1, y1, ROZE, 2)
    d.vak(7, 11, 8, 12, ROZE_D)   # (the pink band)
    d.cirkel(12, 6, 2, ROZE)
    d.vak(11, 3, 13, 4, GEEL)     # (a tiny helmet)
    d.p(13, 6, ZWART)
    return d.omlijn()


def geblakerde_schub():
    d = Doek()
    for y in range(3, 14):
        w = 5 - abs(y - 8) // 2
        d.vak(8 - w, y, 7 + w, y, ROET)
    d.lijn(8, 4, 8, 12, ROET_L)
    d.p(6, 7, ORANJE)
    d.p(10, 10, ROOD)
    return d.omlijn()


def prutsels_hoorntje():
    d = Doek()
    d.lijn(5, 13, 8, 8, PAARS_L, 2)
    d.lijn(8, 8, 11, 4, PAARS_L)
    d.p(12, 3, WIT)
    d.vak(3, 13, 7, 14, PAARS)
    d.p(5, 12, ROZE)
    return d.omlijn()


def zilveren_zwaard():
    d = Doek()
    d.lijn(5, 11, 13, 3, ZILVER, 2)
    d.lijn(6, 11, 13, 4, ZILVER_D)
    d.lijn(6, 10, 12, 3, ZILVER_L)
    d.lijn(3, 9, 7, 13, HOUT_L, 1)
    d.lijn(2, 14, 4, 12, HOUT, 2)
    d.p(2, 14, HOUT_D)
    d.p(10, 6, ROZE)
    return d.omlijn()


ICOONTJES = {
    "gs_gloeisteen": gloeisteen, "gs_mijnhelm": mijnhelm, "gs_wormpje": wormpje, "gs_geblakerde_schub": geblakerde_schub,
    "gs_prutsels_hoorntje": prutsels_hoorntje, "gs_zilveren_zwaard": zilveren_zwaard,
}
HANDHELD = {"gs_zilveren_zwaard"}


def teksten():
    b = "gui.guhs.guhscape.baas3."
    t = {
        # names
        "entity.guhs.gs_mijnworm": "Mijnworm",
        "entity.guhs.gs_roetsnoet": "Roetsnoet",
        "entity.guhs.gs_prutsel": "Prutsel",
        # examine (gevechtsdata.json)
        "gui.guhs.guhscape.onderzoek.gs_mijnworm": "Hij roept 'MIJN!'. Ook over jou.",
        "gui.guhs.guhscape.onderzoek.gs_roetsnoet": "Hij heeft per ongeluk zijn eigen eiland in brand gestoken.",
        "gui.guhs.guhscape.onderzoek.gs_prutsel": "Per ongeluk opgeroepen door een tovenaar die zich versprak.",
        # items
        "item.guhs.gs_gloeisteen": "Gloeisteen van de Wormgangen",
        "item.guhs.gs_mijnhelm": "Mijnhelm met lampje",
        "item.guhs.gs_wormpje": "Wormpje",
        "item.guhs.gs_geblakerde_schub": "Roetsnoets geblakerde schub",
        "item.guhs.gs_prutsels_hoorntje": "Prutsels hoorntje",
        "item.guhs.gs_zilveren_zwaard": "Zilveren zwaard",
        "gui.guhs.guhscape.onderzoek.item.gs_gloeisteen": "Een steen die van binnen gloeit. De Mijnworm noemde hem 'MIJN!'.",
        "gui.guhs.guhscape.onderzoek.item.gs_mijnhelm": "Een gele mijnhelm met een lampje. Hij is eindelijk terug bij een guh.",
        "gui.guhs.guhscape.onderzoek.item.gs_wormpje": "Een heel klein wormpje met een heel klein helmpje. Het roept zachtjes 'mijn'.",
        "gui.guhs.guhscape.onderzoek.item.gs_geblakerde_schub": "Een zwartgeblakerde schub van Roetsnoet. Hij ruikt nog naar kampvuur.",
        "gui.guhs.guhscape.onderzoek.item.gs_prutsels_hoorntje": "Een paars hoorntje. Prutsel liet het achter toen hij terug moest.",
        "gui.guhs.guhscape.onderzoek.item.gs_zilveren_zwaard": "Een zwaard van zilver. Demonnetjes hebben er een hekel aan.",
        # arriving, waking, fainting, loot
        b + "mijnworm.welkom": "Je daalt af in de wormkamer. Ergens onder de grond roept iets: 'MIJN!'",
        b + "roetsnoet.welkom": "Je stapt het uitgebrande eilandje op. Alles ruikt naar roet.",
        b + "prutsel.welkom": "Je komt bij de steencirkel. Er zweeft nog een beetje paarse rook.",
        b + "mijnworm.wakker": "De Mijnworm steekt zijn kop omhoog. 'MIJN! Alles hier is MIJN!'",
        b + "roetsnoet.wakker": "Roetsnoet brult en spuwt een wolkje roet. Hij heeft blosjes van boosheid.",
        b + "prutsel.wakker": "Prutsel schrikt op. 'Ik wilde helemaal niet opgeroepen worden!'",
        b + "flauw": "Je valt flauw en wordt wakker bij de ingang. Je spullen heb je nog: dit is maar oefenen.",
        b + "kc": "Je %s-killcount is: %s.",
        b + "uniek": "%s vond iets bijzonders: %s!",
        # Mijnworm
        b + "mijnworm.geblokt": "Het steengruis ketst af op de ertsblokken. Vahoeg!",
        b + "mijnworm.mijn": "'MIJN STENEN!' Er vallen stenen uit het plafond!",
        b + "mijnworm.duikt": "De Mijnworm duikt zijn gat in. Let op de grond!",
        b + "mijnworm.alles": "'ALLES IS MIJN!' De Mijnworm duikt weer onder!",
        b + "mijnworm.tril": "De grond trilt! Stap van de trillende plek af!",
        b + "mijnworm.geslingerd": "De Mijnworm schiet omhoog en slingert je weg!",
        # Roetsnoet
        b + "roetsnoet.straal": "Roetsnoet haalt diep adem. Er gloeit een baan op de grond!",
        b + "roetsnoet.geblust": "Je gebed vangt het vuur op. Njeg!",
        b + "roetsnoet.verbrand": "Au, heet! Je staat in de vuurstraal.",
        # Prutsel
        b + "prutsel.verzwakt": "Prutsel zakt in elkaar. Verban hem nu terug naar waar hij vandaan kwam!",
        b + "prutsel.te_kwiek": "Prutsel is nog veel te kwiek om te verbannen. Versla hem eerst.",
        b + "prutsel.verbannen": "Je spreekt de woorden goed uit. Prutsel tolt en zakt de grond in. Doei Prutsel!",
        # boss counter and bar
        b + "teller.intro": "Let op",
        b + "teller.rust": "Rust",
        b + "teller.kop": "Kopslag",
        b + "teller.spuug": "Spuug",
        b + "teller.erts": "Ertsregen!",
        b + "teller.duik": "Duikt onder",
        b + "teller.onder": "Onder de grond",
        b + "teller.opduiken": "Komt omhoog!",
        b + "teller.klauw": "Klauw",
        b + "teller.vuur": "Vuur",
        b + "teller.straal": "Vuurstraal!",
        b + "teller.verban": "Verbannen!",
        b + "status.mijnworm_onder": "Onder de grond",
        b + "status.mijnworm_alles": "ALLES IS MIJN!",
        b + "status.prutsel_verzwakt": "Verzwakt... verban hem!",
        # menu
        b + "actie.verbannen": "Verbannen",
    }
    return t


def build(h=None):
    for iid, f in ICOONTJES.items():
        item(iid, f(), iid in HANDHELD)
    t = teksten()
    if h is not None:
        for k, nl in t.items():
            h.lang(k, nl, nl)
    return t


def _direct():
    t = build()
    p = os.path.join(ROOT, "tools", "lang", "en", "guhscape_baas3.json")
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8", newline="\n") as f:
        json.dump(dict(t), f, indent=2, ensure_ascii=False)
        f.write("\n")
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            d = json.load(f)
        d.update(t)
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            json.dump(d, f, indent=2, ensure_ascii=False)
            f.write("\n")
    print(f"guhscape_baas3: {len(ICOONTJES)} items, {len(t)} texts")


if __name__ == "__main__":
    _direct()
