"""
1.14 Guhscape golf 3, skills-dorp (guhscape/CONTRACT_GOLF3.md). Java: feature/guhscape/skill/dorp (Landbouw, Kruidenkunde, Dieverij,
Behendigheid). Writes: 16x16 item textures (pixel art, generated), item models + item definitions, and the texts (nl_nl and en_us
both get the Dutch texts, as the Guhscape brief says; tools/lang/en/guhscape_dorp.json for the lead's merge).

Standalone (from the project root): python tools/features/guhscape_dorp.py
"""
import json
import os

from PIL import Image, ImageDraw

A = os.path.join("src", "main", "resources", "assets", "guhs")
TEX = os.path.join(A, "textures", "item")

GEWASSEN = [  # id, name, colour, moestuin?
    ("aardappel", "Aardappel", (176, 128, 72), True),
    ("goudsbloem", "Goudsbloem", (240, 150, 30), False),
    ("ui", "Ui", (214, 190, 220), True),
    ("kool", "Kool", (96, 170, 70), True),
    ("bermkruid", "Bermkruid", (170, 200, 60), False),
    ("vlas", "Vlas", (120, 150, 235), True),
    ("tomaat", "Tomaat", (220, 50, 40), True),
    ("knabbelblad", "Knabbelblad", (150, 200, 120), False),
    ("moerasmunt", "Moerasmunt", (60, 170, 150), False),
    ("mais", "Mais", (245, 210, 60), True),
    ("vadsblad", "Vadsblad", (235, 120, 180), False),
    ("aardbei", "Aardbei", (230, 40, 70), True),
    ("rozenkruid", "Rozenkruid", (210, 70, 110), False),
    ("klaverhart", "Klaverhart", (60, 160, 60), False),
]
KRUIDEN = [  # id, name, colour
    ("bermkruid", "Bermkruid", (170, 200, 60)),
    ("knabbelblad", "Knabbelblad", (150, 200, 120)),
    ("moerasmunt", "Moerasmunt", (60, 170, 150)),
    ("vadsblad", "Vadsblad", (235, 120, 180)),
    ("rozenkruid", "Rozenkruid", (210, 70, 110)),
    ("klaverhart", "Klaverhart", (60, 160, 60)),
    ("distelroos", "Distelroos", (150, 90, 190)),
]
DRANKEN = [  # id, name, colour, herb
    ("aanval", "Aanvalsdrankje", (220, 70, 40), "bermkruid"),
    ("tegengif", "Tegengif", (90, 190, 70), "knabbelblad"),
    ("kracht", "Krachtdrankje", (240, 140, 30), "moerasmunt"),
    ("herstel", "Herstel-drankje", (240, 130, 190), "vadsblad"),
    ("energie", "Energiedrankje", (250, 220, 60), "vadsblad"),
    ("verdediging", "Verdedigingsdrankje", (70, 120, 230), "rozenkruid"),
    ("gebed", "Gebedsdrankje", (120, 220, 230), "klaverhart"),
]

TEKSTEN = {}
ONDERZOEK = {}


def t(k, v):
    TEKSTEN[k] = v


def item(id_, naam, onderzoek):
    t(f"item.guhs.{id_}", naam)
    ONDERZOEK[f"guhscape.onderzoek.guhs.{id_}"] = onderzoek


# ---------------------------------------------------------------------------------------------------------------------
# pixel art
# ---------------------------------------------------------------------------------------------------------------------

def leeg():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def donker(c, f=0.6):
    return tuple(int(x * f) for x in c[:3]) + (255,)


def licht(c, f=0.4):
    return tuple(int(x + (255 - x) * f) for x in c[:3]) + (255,)


def rgba(c):
    return tuple(c[:3]) + (255,)


def omlijn(img, kleur=(40, 28, 20, 255)):
    """A dark outline around everything that is drawn."""
    px = img.load()
    uit = img.copy()
    po = uit.load()
    for x in range(16):
        for y in range(16):
            if px[x, y][3] == 0:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < 16 and 0 <= ny < 16 and px[nx, ny][3] > 0:
                        po[x, y] = kleur
                        break
    return uit


def zaadje(kleur):
    img = leeg()
    d = ImageDraw.Draw(img)
    zak = (196, 160, 104, 255)
    d.polygon([(4, 5), (11, 5), (13, 14), (2, 14)], fill=zak)
    d.rectangle([5, 3, 10, 5], fill=donker(zak, 0.8))
    d.line([(5, 6), (10, 6)], fill=(120, 80, 40, 255))
    for (x, y) in ((5, 9), (8, 8), (10, 11), (6, 12), (9, 13)):
        d.point((x, y), fill=rgba(kleur))
    d.point((12, 4), fill=(240, 150, 200, 255))
    return omlijn(img)


def gewas(id_, kleur):
    img = leeg()
    d = ImageDraw.Draw(img)
    k, dk, lk = rgba(kleur), donker(kleur), licht(kleur)
    if id_ == "aardappel":
        d.ellipse([3, 5, 12, 12], fill=k)
        d.ellipse([4, 6, 8, 9], fill=lk)
        for p in ((6, 10), (10, 8), (9, 11)):
            d.point(p, fill=dk)
    elif id_ == "ui":
        d.ellipse([3, 6, 12, 14], fill=k)
        d.polygon([(7, 1), (9, 1), (9, 6), (7, 6)], fill=(120, 170, 80, 255))
        d.line([(6, 8), (6, 12)], fill=lk)
        d.line([(9, 8), (9, 13)], fill=dk)
    elif id_ == "kool":
        d.ellipse([2, 3, 13, 14], fill=k)
        d.ellipse([5, 5, 10, 11], fill=lk)
        d.line([(7, 4), (7, 13)], fill=dk)
        d.line([(3, 9), (12, 8)], fill=dk)
    elif id_ == "vlas":
        for x in (4, 7, 10):
            d.line([(x, 14), (x + 1, 6)], fill=(150, 170, 90, 255))
            d.ellipse([x - 1, 3, x + 2, 6], fill=k)
            d.point((x + 1, 4), fill=(250, 240, 150, 255))
    elif id_ == "tomaat":
        d.ellipse([2, 4, 13, 14], fill=k)
        d.ellipse([4, 6, 7, 9], fill=lk)
        d.polygon([(5, 4), (8, 2), (11, 4), (8, 5)], fill=(70, 150, 50, 255))
    elif id_ == "mais":
        d.ellipse([5, 2, 10, 14], fill=k)
        for y in range(4, 13, 2):
            d.line([(6, y), (9, y)], fill=dk)
        d.polygon([(4, 14), (5, 6), (7, 14)], fill=(110, 170, 70, 255))
        d.polygon([(11, 14), (10, 6), (8, 14)], fill=(110, 170, 70, 255))
    elif id_ == "aardbei":
        d.polygon([(3, 5), (12, 5), (8, 14)], fill=k)
        d.ellipse([3, 4, 12, 10], fill=k)
        for p in ((5, 7), (8, 6), (10, 8), (7, 9), (8, 11)):
            d.point(p, fill=(250, 230, 120, 255))
        d.polygon([(5, 4), (8, 2), (11, 4)], fill=(70, 150, 50, 255))
    elif id_ == "goudsbloem":
        d.line([(8, 14), (8, 9)], fill=(80, 150, 60, 255))
        for dx, dy in ((0, -3), (3, 0), (0, 3), (-3, 0), (2, 2), (-2, -2), (2, -2), (-2, 2)):
            d.ellipse([8 + dx - 2, 6 + dy - 2, 8 + dx + 1, 6 + dy + 1], fill=k)
        d.ellipse([6, 4, 9, 7], fill=(150, 70, 20, 255))
    return omlijn(img)


def blad(kleur, vuil):
    img = leeg()
    d = ImageDraw.Draw(img)
    k = donker(kleur, 0.55) if vuil else rgba(kleur)
    nerf = donker(kleur, 0.35) if vuil else donker(kleur, 0.7)
    d.polygon([(3, 13), (5, 6), (9, 2), (13, 3), (12, 8), (7, 12)], fill=k)
    d.line([(4, 13), (11, 4)], fill=nerf)
    d.line([(7, 9), (9, 11)], fill=nerf)
    d.line([(8, 7), (11, 7)], fill=nerf)
    if vuil:
        for p in ((6, 8), (10, 5), (8, 10), (5, 11), (11, 6)):
            d.point(p, fill=(95, 70, 40, 255))
    else:
        d.point((10, 4), fill=licht(kleur, 0.6))
    return omlijn(img)


def fles(vloeistof, hoogte, blaadje=None):
    """A little round flask: glass, a cork, liquid up to 'hoogte' (0..6 rows of the belly)."""
    img = leeg()
    d = ImageDraw.Draw(img)
    glas = (200, 225, 235, 170)
    d.ellipse([3, 6, 12, 15], fill=glas)
    d.rectangle([6, 2, 9, 7], fill=glas)
    d.rectangle([6, 1, 9, 2], fill=(150, 105, 60, 255))
    if vloeistof is not None and hoogte > 0:
        for y in range(15 - hoogte - 1, 15):
            for x in range(3, 13):
                if (x - 7.5) ** 2 / 20.25 + (y - 10.5) ** 2 / 20.25 <= 1.0 and img.getpixel((x, y))[3] > 0:
                    img.putpixel((x, y), rgba(vloeistof))
        d.point((5, 13 - hoogte // 2), fill=licht(vloeistof, 0.5))
    d.point((5, 8), fill=(255, 255, 255, 230))
    d.point((4, 9), fill=(255, 255, 255, 200))
    if blaadje is not None:
        d.polygon([(10, 4), (13, 2), (14, 5), (11, 6)], fill=rgba(blaadje))
    return omlijn(img)


def gereedschap(id_):
    img = leeg()
    d = ImageDraw.Draw(img)
    hout, ijzer = (150, 100, 55, 255), (170, 175, 185, 255)
    if id_ == "gs_hark":
        d.line([(3, 14), (11, 4)], fill=hout, width=2)
        d.line([(8, 1), (14, 7)], fill=ijzer, width=2)
        for i in range(4):
            d.point((9 + i, 1 + i + 2), fill=ijzer)
    elif id_ == "gs_plantschepje":
        d.line([(2, 14), (6, 10)], fill=hout, width=2)
        d.polygon([(6, 9), (12, 2), (14, 4), (8, 11)], fill=ijzer)
        d.point((11, 5), fill=(220, 225, 230, 255))
    elif id_ == "gs_gieter":
        d.rectangle([3, 6, 10, 13], fill=(90, 150, 90, 255))
        d.line([(10, 8), (14, 4)], fill=(90, 150, 90, 255), width=2)
        d.arc([4, 2, 10, 9], 180, 360, fill=(70, 120, 70, 255))
        d.point((5, 8), fill=(150, 210, 150, 255))
        d.point((14, 3), fill=(120, 190, 240, 255))
    elif id_ == "gs_snoeischaar":
        d.line([(3, 13), (8, 8)], fill=(220, 70, 90, 255), width=2)
        d.line([(3, 9), (7, 10)], fill=(220, 70, 90, 255), width=2)
        d.polygon([(8, 7), (14, 2), (13, 5), (9, 9)], fill=ijzer)
        d.polygon([(8, 9), (14, 6), (12, 8)], fill=donker(ijzer, 0.8))
    return omlijn(img)


def emmer(inhoud, glim=False):
    img = leeg()
    d = ImageDraw.Draw(img)
    d.polygon([(3, 5), (12, 5), (11, 14), (4, 14)], fill=(160, 165, 170, 255))
    d.rectangle([3, 4, 12, 6], fill=rgba(inhoud))
    d.arc([3, 0, 12, 9], 180, 360, fill=(110, 110, 115, 255))
    d.line([(5, 7), (5, 13)], fill=(200, 205, 210, 255))
    if glim:
        for p in ((6, 4), (10, 5), (8, 3)):
            d.point(p, fill=(250, 230, 120, 255))
    return omlijn(img)


def onkruid():
    img = leeg()
    d = ImageDraw.Draw(img)
    for x0, top in ((4, 4), (7, 2), (10, 5), (12, 8), (3, 8)):
        d.line([(8, 14), (x0, top)], fill=(90, 140, 50, 255))
    d.ellipse([6, 12, 10, 14], fill=(110, 80, 50, 255))
    return omlijn(img)


def kikkerdril():
    img = leeg()
    d = ImageDraw.Draw(img)
    for x, y in ((4, 5), (8, 4), (11, 7), (5, 9), (9, 10), (7, 13), (12, 11)):
        d.ellipse([x - 2, y - 2, x + 2, y + 2], fill=(200, 220, 210, 190))
        d.point((x, y), fill=(30, 30, 30, 255))
    return omlijn(img, (60, 90, 80, 255))


def brandnetel():
    img = leeg()
    d = ImageDraw.Draw(img)
    g = (60, 130, 50, 255)
    d.line([(8, 15), (8, 3)], fill=donker(g, 0.8))
    for y, links in ((4, True), (7, False), (10, True)):
        if links:
            d.polygon([(8, y), (3, y - 2), (2, y + 1), (5, y + 3)], fill=g)
        else:
            d.polygon([(8, y), (13, y - 2), (14, y + 1), (11, y + 3)], fill=g)
    for p in ((3, 3), (13, 6), (2, 9), (6, 12)):
        d.point(p, fill=(200, 230, 150, 255))
    return omlijn(img)


def veertje():
    img = leeg()
    d = ImageDraw.Draw(img)
    goud, licht_ = (240, 190, 40, 255), (255, 240, 150, 255)
    d.polygon([(3, 14), (6, 7), (11, 2), (13, 3), (10, 9), (5, 13)], fill=goud)
    d.line([(3, 14), (12, 3)], fill=(170, 120, 20, 255))
    d.point((10, 4), fill=licht_)
    d.point((7, 8), fill=licht_)
    d.point((13, 1), fill=(255, 255, 255, 255))
    return omlijn(img)


# ---------------------------------------------------------------------------------------------------------------------
# items, models, texts
# ---------------------------------------------------------------------------------------------------------------------

def _w(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def textuur(id_, img):
    os.makedirs(TEX, exist_ok=True)
    img.save(os.path.join(TEX, id_ + ".png"))
    _w(os.path.join(A, "models", "item", id_ + ".json"), {"parent": "minecraft:item/generated", "textures": {"layer0": "guhs:item/" + id_}})
    _w(os.path.join(A, "items", id_ + ".json"), {"model": {"type": "minecraft:model", "model": "guhs:item/" + id_}})


def items():
    gr = {"gs_hark": ("Hark", "Om onkruid weg te harken. Niet om op te stappen."),
          "gs_plantschepje": ("Plantschepje", "Een klein schepje om zaadjes in de grond te stoppen."),
          "gs_gieter": ("Gieter", "Een beetje water en je plantje blijft gezond. Klots."),
          "gs_snoeischaar": ("Snoeischaar", "Knip knip, weg met die zieke blaadjes."),
          "gs_compost": ("Emmer compost", "Ruikt naar... ja. Maar plantjes vinden het vahoeg."),
          "gs_supercompost": ("Emmer supercompost", "Compost van de bovenste plank. Het glimt een beetje."),
          "gs_onkruid": ("Onkruid", "Weggeharkt onkruid. Prima voor de compostbak.")}
    for id_, (naam, oz) in gr.items():
        if id_ in ("gs_compost", "gs_supercompost"):
            textuur(id_, emmer((95, 65, 35) if id_ == "gs_compost" else (60, 40, 25), id_ == "gs_supercompost"))
        elif id_ == "gs_onkruid":
            textuur(id_, onkruid())
        else:
            textuur(id_, gereedschap(id_))
        item(id_, naam, oz)
    for id_, naam, kleur, moes in GEWASSEN:
        textuur(f"gs_zaad_{id_}", zaadje(kleur))
        lw = naam.lower()
        item(f"gs_zaad_{id_}", f"{naam}zaad" if moes or id_ == "goudsbloem" else f"{naam}zaad",
             f"Zaadjes voor {lw}. " + ("Drie in een moestuinvak." if moes else "Eentje per vakje."))
        t(f"gui.guhs.guhscape.dorp.gewas.{id_}", naam)
        if not any(k[0] == id_ for k in KRUIDEN):
            textuur(f"gs_{id_}", gewas(id_, kleur))
    item("gs_aardappel", "Aardappel", "Een piepertje. Bakken, koken of in de stoof.")
    item("gs_ui", "Ui", "Niet aan ruiken. Te laat: je huilt al.")
    item("gs_kool", "Kool", "Een stevige kool. Ruikt naar soep.")
    item("gs_vlas", "Vlas", "Blauwe bloemetjes en taaie vezels. Daar spin je pezen van.")
    item("gs_tomaat", "Tomaat", "Rood, rond en een beetje plof.")
    item("gs_mais", "Mais", "Een kolf mais. Pop pop.")
    item("gs_aardbei", "Aardbei", "Zoet! Niet alles opeten voor de taart.")
    item("gs_goudsbloem", "Goudsbloem", "Een oranje bloem. Ongedierte vindt hem maar niks.")
    for id_, naam, kleur in KRUIDEN:
        textuur(f"gs_vuil_{id_}", blad(kleur, True))
        textuur(f"gs_{id_}", blad(kleur, False))
        item(f"gs_vuil_{id_}", f"Vuil {naam.lower()}", "Een vies kruid vol modder. Eerst schoonmaken.")
        item(f"gs_{id_}", naam, f"Schoon {naam.lower()}. Klaar voor een flesje water.")
    for id_, naam, kleur, kruid in DRANKEN:
        kk = next(k for k in KRUIDEN if k[0] == kruid)
        ong = f"gs_ongemengd_{kruid}"
        if not os.path.exists(os.path.join(TEX, ong + ".png")) or True:
            textuur(ong, fles((140, 190, 210), 5, kk[2]))
            item(ong, f"Ongemengd {kk[1].lower()}-drankje", "Een kruid in een flesje water. Nog iets erbij en het werkt.")
        for n in (4, 3, 2, 1):
            did = f"gs_{id_}_drankje_{n}"
            textuur(did, fles(kleur, {4: 6, 3: 5, 2: 3, 1: 2}[n]))
            item(did, f"{naam} ({n})", f"Nog {n} {'slokje' if n == 1 else 'slokjes'}. Proost, vads!")
    textuur("gs_flesje", fles(None, 0))
    item("gs_flesje", "Flesje", "Een leeg flesje. Vul het met water.")
    textuur("gs_flesje_water", fles((120, 170, 235), 6))
    item("gs_flesje_water", "Flesje water", "Een flesje water. Doe er een schoon kruid in.")
    textuur("gs_kikkerdril", kikkerdril())
    item("gs_kikkerdril", "Kikkerdril", "Glibberige bolletjes uit de sloot. Bah. Goed voor een aanvalsdrankje.")
    textuur("gs_brandnetel", brandnetel())
    item("gs_brandnetel", "Brandnetel", "Au. Gaat in een krachtdrankje.")
    textuur("gs_gouden_veertje", veertje())
    item("gs_gouden_veertje", "Gouden veertje", "Gevonden op een behendigheidsbaan. Dakloper Wipwap spaart ze.")


def teksten():
    t("guhscape.actie.schoonmaken", "Schoonmaken")
    t("entity.guhs.gs_dorp_mika", "Louche Mika")
    t("entity.guhs.gs_dorp_kraam_guh", "Kraamguh")
    for id_, naam in (("kwajongen", "Mika-kwajongen"), ("boerenknecht", "Mika-boerenknecht"), ("straatventer", "Mika-straatventer"),
                      ("matroos", "Mika-matroos")):
        t(f"entity.guhs.gs_dorp_mika.{id_}", naam)
    t("gui.guhs.guhscape.dorp.onderzoek.mika.kwajongen", "Een Mika-kwajongen. Hij fluit onschuldig. Te onschuldig.")
    t("gui.guhs.guhscape.dorp.onderzoek.mika.boerenknecht", "Een Mika-boerenknecht. Zijn zakken rammelen van de zaadjes.")
    t("gui.guhs.guhscape.dorp.onderzoek.mika.straatventer", "Een Mika-straatventer. Alles is 'echt, echt waar' van goud.")
    t("gui.guhs.guhscape.dorp.onderzoek.mika.matroos", "Een Mika-matroos. Ruikt naar vis en smokkelwaar.")
    t("gui.guhs.guhscape.dorp.onderzoek.eigenaar", "Een kraamguh. Die let goed op zijn spulletjes. Meestal.")
    for k, naam in (("koekkraam", "Bakkersguh Kruimeltje"), ("groentekraam", "Groenteguh Knolletje"), ("stoffenkraam", "Stoffenguh Lapje"),
                    ("viskraam", "Visguh Schubbie"), ("kruidenkraam", "Kruidenguh Snuifje")):
        t(f"gui.guhs.guhscape.dorp.eigenaar.{k}", naam)
    t("gui.guhs.guhscape.dorp.eigenaar.zin1", "Kijken mag, pakken kost guhlden. Njeg.")
    t("gui.guhs.guhscape.dorp.eigenaar.zin2", "Alles vers vandaag! Nou ja, het meeste.")
    t("gui.guhs.guhscape.dorp.eigenaar.zin3", "Ik heb ogen in mijn achterhoofd, hoor. Niet echt, maar toch.")
    plekken = {
        "moestuin": ("Moestuin", "Een moestuinvak. Jouw eigen stukje grond, njeg."),
        "bloem": ("Bloemvak", "Een vakje voor bloemen. Een goudsbloem houdt ongedierte uit de moestuin."),
        "kruid": ("Kruidenvak", "Een vakje voor kruiden. Groeit langzaam, maar dan heb je ook wat."),
        "compostbak": ("Compostbak", "Stop er 15 dingen in, wacht even, en je hebt compost."),
        "gereedschap": ("Gereedschapston", "Een ton van Boerin Kluwen met reservegereedschap. Je mag lenen."),
        "kruidentafel": ("Kruidentafel", "Lege flesjes en een kruidenboekje van Kruidenvrouw Bosbes."),
        "waterbak": ("Waterbak", "Schoon slootwater. Goed om flesjes mee te vullen."),
        "kikkerdril": ("Kikkerdril", "Kikkerdril op het water. Glibberig, maar nuttig."),
        "brandnetels": ("Brandnetels", "Brandnetels. Zonder handschoenen doet dat au."),
        "koekkraam": ("Koekkraam", "Een kraam vol koekjes en brood. Het ruikt hier vahoeg."),
        "groentekraam": ("Groentekraam", "Een kraam met verse groenten uit de streek."),
        "stoffenkraam": ("Stoffenkraam", "Rollen zijde en wol in alle kleuren roze."),
        "viskraam": ("Viskraam", "Vis op ijs. De meeuwen kijken jaloers."),
        "kruidenkraam": ("Kruidenkraam", "Potjes met kruiden. Snuif snuif."),
        "muntenkistje": ("Muntenkistje", "Een klein kistje van een Mika. Er zit vast een valletje op."),
        "rioolkist": ("Rioolkist", "Een kist in het riool. Wie zet er nou een kist in het riool?"),
        "hooibalen": ("Hooibalen", "Een muur van hooibalen. Klim erover!"),
        "hekjes": ("Hekjes", "Drie hekjes op een rij. Springen maar."),
        "molenbalk": ("Molenbalk", "Een oude molenbalk over de sloot. Wiebelig."),
        "touw": ("Slingerketting", "Een ketting om over de sloot te slingeren. Tarzan-guh!"),
        "ladder": ("Schuurladder", "Een ladder tegen de schuur. Naar het dak!"),
        "schoorsteen": ("Schoorsteen", "Een schoorsteen precies in de weg. Er langs klauteren dan."),
        "hooiberg": ("Hooiberg", "Een zachte hooiberg. Precies goed om in te springen."),
        "water": ("Water", "Water. Nat, zoals altijd."),
    }
    for k, (naam, oz) in plekken.items():
        t(f"gui.guhs.guhscape.dorp.plek.{k}", naam)
        t(f"gui.guhs.guhscape.dorp.onderzoek.{k}", oz)
    acties = {
        "zakkenrollen": "Zakkenrollen", "praten": "Praten-met", "gebruik": "Gebruik ->", "harken": "Harken", "planten": "Planten",
        "bemesten": "Bemesten", "water_geven": "Water-geven", "snoeien": "Snoeien", "plukken": "Plukken", "oogsten": "Oogsten",
        "opruimen": "Opruimen", "bekijken": "Bekijken", "leeghalen": "Leeghalen", "vullen": "Vullen", "pakken": "Gereedschap-pakken",
        "flesjes_pakken": "Flesjes-pakken", "boekje_lezen": "Boekje-lezen", "vullen_flesjes": "Flesjes-vullen", "scheppen": "Scheppen",
        "stelen_van": "Stelen-van", "openpeuteren": "Openpeuteren", "klauteren_over": "Klauteren-over", "springen_over": "Springen-over",
        "balanceren_over": "Balanceren-over", "slingeren_aan": "Slingeren-aan", "klimmen_op": "Klimmen-op", "klauteren_langs": "Klauteren-langs",
        "springen_in": "Springen-in",
    }
    for k, v in acties.items():
        t(f"gui.guhs.guhscape.dorp.actie.{k}", v)
    L = "gui.guhs.guhscape.dorp.landbouw."
    for k, v in {
        "geen_onkruid": "Hier valt niks meer te harken.",
        "geen_hark": "Je hebt een hark nodig.",
        "geharkt": "Het vak is schoon geharkt. Tijd om te planten!",
        "al_bezet": "Er staat al iets in dit vak.",
        "eerst_harken": "Eerst het onkruid weg harken, vads.",
        "geen_schepje": "Je hebt een plantschepje nodig.",
        "geen_zaad.moestuin": "Je hebt geen moestuinzaadjes die je hier kunt planten (drie per vak).",
        "geen_zaad.bloem": "Je hebt geen bloemzaadjes die je hier kunt planten.",
        "geen_zaad.kruid": "Je hebt geen kruidenzaadjes die je hier kunt planten.",
        "verkeerd_vak": "Dat zaadje hoort niet in dit soort vak.",
        "te_laag": "Je hebt Landbouw-level %s nodig om %s te planten.",
        "te_weinig_zaad": "Je hebt %s zaadjes nodig voor dit vak.",
        "geplant": "Je plant %s. Groei, kleintje!",
        "al_bemest": "Dit vak is al bemest.",
        "niet_bemesten": "Dit vak kun je nu niet bemesten.",
        "geen_compost": "Je hebt geen compost.",
        "bemest": "Je strooit compost over het vak.",
        "bemest_super": "Je strooit supercompost over het vak. Het ruikt... super.",
        "geen_water_nodig": "Dit vak heeft geen water nodig.",
        "geen_gieter": "Je hebt een gieter nodig.",
        "water": "Je geeft het plantje water. Klots klots.",
        "niet_ziek": "Dit plantje is niet ziek.",
        "geen_snoeischaar": "Je hebt een snoeischaar nodig.",
        "gesnoeid": "Je knipt de zieke blaadjes weg. Het plantje knapt op.",
        "niet_dood": "Hier valt niks op te ruimen.",
        "opgeruimd": "Je ruimt het dode plantje op.",
        "niks_te_oogsten": "Er valt hier niks te oogsten.",
        "leeg_geoogst": "Het vak is leeg geoogst.",
        "staat.onkruid": "Het vak staat vol onkruid (%s).",
        "staat.leeg": "Het vak is leeg en geharkt. Klaar om te planten.",
        "staat.dood": "De %s is dood. Opruimen maar.",
        "staat.ziek": "De %s is ziek! Snel snoeien, anders gaat hij dood.",
        "staat.klaar": "De %s is klaar om te oogsten.",
        "staat.groeit": "De %s groeit (%s%%).",
        "staat.compost": "Het vak is bemest met compost.",
        "staat.super": "Het vak is bemest met supercompost.",
    }.items():
        t(L + k, v)
    C = "gui.guhs.guhscape.dorp.compost."
    for k, v in {
        "eerst_leeg": "Haal de compost er eerst uit.",
        "rot": "De compostbak is dicht. Het ligt te rotten. Even wachten.",
        "niks": "Je hebt niks dat in de compostbak kan.",
        "dicht": "De compostbak zit vol. Je doet het deksel dicht. Nu rotten maar!",
        "niet_klaar": "Er zit nog geen compost in de bak.",
        "geen_emmer": "Je hebt een lege emmer nodig.",
        "staat.klaar": "Er zit compost in de bak: nog %s emmers.",
        "staat.rot": "De bak is dicht en rot lekker door.",
        "staat.open": "De compostbak is open: %s van %s.",
    }.items():
        t(C + k, v)
    t("gui.guhs.guhscape.dorp.gereedschap.niks", "Je hebt alles al. Boerin Kluwen knikt tevreden.")
    t("gui.guhs.guhscape.dorp.gereedschap.gekregen", "Je leent wat gereedschap en zaadjes uit de ton.")
    K = "gui.guhs.guhscape.dorp.kruid."
    for k, v in {
        "te_laag": "Je hebt Kruidenkunde-level %s nodig om dit kruid schoon te maken.",
        "schoon": "Je maakt het kruid schoon: %s.",
        "meng_te_laag": "Je hebt Kruidenkunde-level %s nodig om dat te mengen.",
        "gemengd": "Je mengt een %s.",
        "geen_flesje": "Je hebt geen lege flesjes.",
        "gevuld": "Je vult je flesjes met water.",
        "boekje_al": "Je hebt het kruidenboekje al gelezen.",
        "boekje": "Je leest het kruidenboekje van Kruidenvrouw Bosbes. Je weet nu hoe je kruiden schoonmaakt en mengt!",
        "flesjes": "Je pakt een paar lege flesjes.",
    }.items():
        t(K + k, v)
    t("gui.guhs.guhscape.dorp.netel.op", "Alle brandnetels zijn al geplukt. Ze groeien snel terug.")
    t("gui.guhs.guhscape.dorp.netel.au", "Au! Je plukt een brandnetel met je blote pootjes.")
    t("gui.guhs.guhscape.dorp.netel.geplukt", "Je plukt een brandnetel. Handschoenen, slim!")
    t("gui.guhs.guhscape.dorp.kikker.op", "Er drijft geen kikkerdril meer. Even wachten.")
    t("gui.guhs.guhscape.dorp.kikker.geschept", "Je schept wat kikkerdril op. Glibber.")
    for id_, effect in (("aanval", "Je voelt je scherper. Aanvallen omhoog!"), ("tegengif", "Je buik voelt beschermd tegen gif."),
                        ("kracht", "Je spierballetjes zwellen op. Kracht omhoog!"), ("herstel", "Je voelt je weer helemaal jezelf."),
                        ("energie", "Je pootjes tintelen. Rennen maar!"), ("verdediging", "Je vacht voelt stevig als een harnas. Verdediging omhoog!"),
                        ("gebed", "Een warm, heilig gevoel. Je gebed laadt op.")):
        t(f"gui.guhs.guhscape.dorp.drank.effect.{id_}", effect)
    D = "gui.guhs.guhscape.dorp.dief."
    for k, v in {
        "kraam_te_laag": "Je hebt Dieverij-level %s nodig om van deze kraam te stelen.",
        "kraam_leeg": "De kraam is leeg. Even wachten tot hij weer vol ligt.",
        "gestolen": "Je pikt stiekem: %s.",
        "roep1": "Njeg! Pootjes thuis!",
        "roep2": "Hé! Dat is niet van jou! Wegwezen!",
        "roep3": "Dief! Dief! Ksst, ksst!",
        "weggejaagd": "Betrapt! De kraamguh jaagt je weg.",
        "mika_te_laag": "Je hebt Dieverij-level %s nodig om bij deze Mika te zakkenrollen.",
        "zakken": "Je rolt de zakken van de %s.",
        "mika_roep1": "Hé! Blijf met je pootjes van m'n spullen af!",
        "mika_roep2": "Wat denk jij wel, vads?!",
        "mika_roep3": "Ik zag dat heus wel, hoor!",
        "betrapt": "Je bent betrapt! Je ziet sterretjes.",
        "probeer_zak": "Je probeert stiekem in een zak te graaien...",
        "kist_te_laag": "Je hebt Dieverij-level %s nodig om dit kistje open te peuteren.",
        "kist_leeg": "Het kistje is leeg. Iemand was je voor.",
        "valletje": "Klik! Een valletje. Au!",
        "kist_open": "Je peutert het kistje open: %s.",
    }.items():
        t(D + k, v)
    t("gui.guhs.guhscape.dorp.verdoofd", "Je bent nog verdoofd...")
    B = "gui.guhs.guhscape.dorp.baan."
    t(B + "te_laag", "Je hebt Behendigheid-level %s nodig voor dit obstakel.")
    t(B + "ronde", "Je haalt een rondje op de Hooibalenbaan! Bonus-ervaring.")
    for k, v in {"hooibalen": "Je klautert over de hooibalen...", "hekjes": "Je neemt een aanloopje...",
                 "molenbalk": "Je stapt voorzichtig op de molenbalk...", "touw": "Je pakt de ketting vast...",
                 "ladder": "Je klimt de ladder op...", "schoorsteen": "Je klautert langs de schoorsteen...",
                 "hooiberg": "Je springt van het dak... Hup!"}.items():
        t(B + "begin." + k, v)
    t(B + "faal.hekjes", "Je blijft met je pootje haken en struikelt. Au!")
    t(B + "faal.molenbalk", "Je wiebelt... en plonst in de sloot! Je klautert druipend de kant op.")
    t(B + "faal.touw", "Je glipt van de ketting en valt in het water. Plons!")


def build(h=None):
    items()
    teksten()
    alles = dict(TEKSTEN)
    alles.update(ONDERZOEK)
    if h is not None:
        for k, nl in alles.items():
            h.lang(k, nl, nl)
    return alles


def _direct():
    alles = build()
    _w(os.path.join("tools", "lang", "en", "guhscape_dorp.json"), alles)
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            d = json.load(f)
        d.update(alles)
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            json.dump(d, f, indent=2, ensure_ascii=False)
            f.write("\n")
    n = len([f for f in os.listdir(TEX) if f.startswith("gs_")])
    print(f"guhscape_dorp: {n} gs_ item textures in textures/item, {len(alles)} texts")


if __name__ == "__main__":
    _direct()
