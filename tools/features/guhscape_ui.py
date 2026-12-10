"""
Guhscape (1.14) POC, slice ui (Java: feature/guhscape/skill, inv, bericht, ui, client/ui; see guhscape/CONTRACT_POC.md).

Writes:
  - the interface textures (own pixel art, tools/features/guhscape_ui_tex.py): 23 skill icons (+ Bouwen grey), 8 tab icons,
    the wood/stone/pink frame pieces, orbs, the minimap ring with guh ears, the compass   -> textures/gui/guhscape/
  - every text of the slice (Dutch; en_us gets the same Dutch for now): prefix guhscape.* and the dev key.

Standalone (from the project root, writes the assets and nl_nl/en_us directly):
    PYTHONPATH=tools python tools/features/guhscape_ui.py
    PYTHONPATH=tools python tools/features/guhscape_ui.py preview <out_dir>    (an 8x sheet of all icons)
"""
import json
import os
import sys

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
import guhscape_ui_tex as tex  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(HIER))
A = os.path.join(ROOT, "src", "main", "resources", "assets", "guhs")
T = os.path.join(A, "textures", "gui", "guhscape")
G = "guhscape."

SKILLS = {
    "aanvallen": "Aanvallen", "kracht": "Kracht", "verdediging": "Verdediging", "levenspunten": "Levenspunten",
    "boogschieten": "Boogschieten", "magie": "Magie", "gebed": "Gebed", "houthakken": "Houthakken", "vuurmaken": "Vuurmaken",
    "vissen": "Vissen", "koken": "Koken", "mijnbouw": "Mijnbouw", "smeden": "Smeden", "ambacht": "Ambacht", "pijlmaken": "Pijlmaken",
    "kruidenkunde": "Kruidenkunde", "behendigheid": "Behendigheid", "dieverij": "Dieverij", "landbouw": "Landbouw", "jagen": "Jagen",
    "bouwen": "Bouwen", "runenmaken": "Runenmaken", "monsterjacht": "Monsterjacht",
}

TEKSTEN = {
    "key.guhs.guhscape_uitest": "Guhscape: interface testen (dev)",
    # messages
    G + "bericht.inventaris_vol": "Je inventaris is vol.",
    G + "bericht.level_omhoog": "Vahoeg! Je %1$s-level is nu %2$s.",
    G + "bericht.level_99": "NJEG! Level %2$s in %1$s! Hoger kan niet. Alle guhs in Oud-Guhland klappen in hun pootjes.",
    G + "bericht.eet": "Je eet de %s. Njam!",
    G + "bericht.begraaf": "Je begraaft de botten. Rust zacht, njeg.",
    G + "bericht.gebruik_niks": "Je wrijft ze tegen elkaar. Er gebeurt niks, njeg.",
    G + "bericht.welkom": "Welkom in Guhscape, njeg!",
    G + "bericht.uitest": "Testmodus van de interface: druk op F6 of typ /guhs guhscape uitest uit om hem weer uit te zetten.",
    # item actions
    G + "actie.eet": "Eet",
    G + "actie.begraaf": "Begraaf",
    G + "actie.gebruik": "Gebruik",
    G + "actie.laat_vallen": "Laat vallen",
    G + "actie.onderzoek": "Onderzoek",
    # examine texts (POC items; the rest gets the general line)
    G + "onderzoek.minecraft.oak_log": "Een stevig blok eikenhout. Ruikt naar bos en een beetje naar vads.",
    G + "onderzoek.minecraft.chicken": "Rauwe kip. Eerst bakken, anders krijg je buikpijn, njeg.",
    G + "onderzoek.minecraft.cooked_chicken": "Een gebakken kippenpootje. Knapperig!",
    G + "onderzoek.minecraft.feather": "Veren. Handig voor pijlen, of om iemand mee te kietelen.",
    G + "onderzoek.minecraft.bone": "Botten. Iemand heeft hier ooit erg zijn best gedaan.",
    G + "onderzoek.minecraft.iron_axe": "Een ijzeren bijl. Bomen zijn er een beetje bang voor.",
    G + "onderzoek.minecraft.gold_nugget": "Guhlden! Het geld van Oud-Guhland. Rinkel rinkel.",
    # tabs
    G + "tab.inventaris": "Inventaris",
    G + "tab.uitrusting": "Uitrusting",
    G + "tab.skills": "Skills",
    G + "tab.quests": "Quests",
    G + "tab.gebeden": "Gebeden",
    G + "tab.spreuken": "Spreuken",
    G + "tab.vrienden": "Vrienden",
    G + "tab.instellingen": "Instellingen",
    # skills tab
    G + "skills.xp": "XP: %s",
    G + "skills.volgende": "Volgende level bij: %s XP",
    G + "skills.nog": "Nog nodig: %s XP",
    G + "skills.voortgang": "Voortgang: %s%%",
    G + "skills.max": "Level 99! Hoger gaat het niet. Vahoeg!",
    G + "skills.komt_later": "Komt later, njeg.",
    G + "skills.komt_later2": "Eerst nog even stenen sparen.",
    G + "skills.totaal": "Totaal",
    G + "skills.totaal_level": "Totaal level: %s",
    G + "skills.totaal_xp": "Totale XP: %s",
    G + "skills.gevecht": "Gevechtslevel: %s",
    # equipment (placeholder)
    G + "uitrusting.hoofd": "Hoofd",
    G + "uitrusting.cape": "Cape",
    G + "uitrusting.hals": "Hals",
    G + "uitrusting.munitie": "Munitie",
    G + "uitrusting.wapen": "Wapen",
    G + "uitrusting.lijf": "Lijf",
    G + "uitrusting.schild": "Schild",
    G + "uitrusting.benen": "Benen",
    G + "uitrusting.handen": "Handen",
    G + "uitrusting.voeten": "Voeten",
    G + "uitrusting.ring": "Ring",
    G + "uitrusting.leeg": "Leeg",
    G + "uitrusting.komt_later": "Uitrusting komt nog. Voor nu loop je er lekker luchtig bij.",
    # quests (the real names of the 1.14 quests, guhscape/NAMEN.md; not playable in the POC yet)
    G + "quests.punten": "Questpunten: %s",
    G + "quests.knabbelstede": "Knabbelstede",
    G + "quests.q_kok": "De Vlaaibelasting",
    G + "quests.q_wol": "Een Trui voor Stro-Sjaak",
    G + "quests.niet_gestart": "Nog niet begonnen.",
    G + "quests.meer": "Meer quests volgen. De guhs zijn ze nog aan het verzinnen.",
    # placeholder tabs
    G + "gebeden.titel": "Gebeden",
    G + "gebeden.leeg": "Je kent nog geen gebeden. De priester-guh in het kerkje leert ze je later.",
    G + "spreuken.titel": "Spreuken",
    G + "spreuken.leeg": "Je spreukenboek is nog leeg. Er zit alleen een ezelsoor in.",
    G + "vrienden.titel": "Vrienden (0/200)",
    G + "vrienden.leeg": "Nog geen vrienden toegevoegd. Iedereen is welkom, njeg.",
    # settings
    G + "instellingen.grootte": "Grootte: %sx",
    G + "instellingen.xpdruppels": "XP-druppels: %s",
    G + "instellingen.minimap": "Kaart draait mee: %s",
    G + "instellingen.uitleg": "Grootte: klik links voor kleiner, rechts voor groter. Geldt voor deze sessie.",
    G + "aan": "aan",
    G + "uit": "uit",
    # mouse-over line, menu, chat
    G + "muis.meer": " / %s meer opties",
    G + "muis.gebruik_op": "Gebruik %s ->",
    G + "menu.kop": "Kies een optie",
    G + "menu.annuleer": "Annuleer",
    G + "chat.alles": "Alles",
    G + "chat.spel": "Spel",
    G + "chat.openbaar": "Openbaar",
    # level up banner
    G + "levelup.kop": "Vahoeg, een level erbij!",
    G + "levelup.tekst": "Je %1$s-level is nu %2$s.",
    G + "levelup.klik": "Klik om verder te gaan",
    # orbs, compass, test mode
    G + "orb.hp": "%s / %s",
    G + "orb.gebed": "Gebedspunten: %s / %s",
    G + "orb.ren": "Rennen",
    G + "orb.ren_aan": "Energie %s%%. Je rent (klik: lopen).",
    G + "orb.ren_uit": "Energie %s%%. Je loopt (klik: rennen).",
    G + "kompas": "Kompas: de roze naald wijst naar het noorden",
    G + "uitest.label": "Guhscape-interface (testmodus, F6)",
}
for _id, _naam in SKILLS.items():
    TEKSTEN[G + "skill." + _id] = _naam


def textures():
    n = 0
    for rel, im in tex.alles().items():
        p = os.path.join(T, *rel.split("/"))
        os.makedirs(os.path.dirname(p), exist_ok=True)
        im.save(p)
        n += 1
    return n


def lang():
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            d = json.load(f)
        d.update(TEKSTEN)
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            json.dump(d, f, indent=2, ensure_ascii=False)
            f.write("\n")


def preview(out):
    from PIL import Image, ImageDraw
    im = tex.alles()
    icons = [k for k in im if k.startswith(("skill/", "tab/"))]
    s, cols = 6, 8
    rows = (len(icons) + cols - 1) // cols
    sheet = Image.new("RGBA", (cols * (16 * s + 12) + 12, rows * (16 * s + 24) + 12), (52, 40, 32, 255))
    d = ImageDraw.Draw(sheet)
    for i, k in enumerate(icons):
        x, y = 12 + (i % cols) * (16 * s + 12), 12 + (i // cols) * (16 * s + 24)
        sheet.alpha_composite(im[k].resize((16 * s, 16 * s), Image.NEAREST), (x, y))
        d.text((x, y + 16 * s + 2), k.split("/")[1][:-4], fill=(240, 230, 200, 255))
    os.makedirs(out, exist_ok=True)
    sheet.save(os.path.join(out, "guhscape_ui_iconen.png"))


if __name__ == "__main__":
    if len(sys.argv) > 1 and sys.argv[1] == "preview":
        preview(sys.argv[2] if len(sys.argv) > 2 else ".")
    else:
        n = textures()
        lang()
        print(f"guhscape_ui: {n} textures, {len(TEKSTEN)} texts")
