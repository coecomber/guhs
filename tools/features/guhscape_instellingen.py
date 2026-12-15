"""
Guhscape (1.14), golf 3 slice instellingen (Java: feature/guhscape/client/instellingen + feature/guhscape/instellingen).

Writes the texts of the settings screen, the key dialog, tab 7 and the hulpjes into nl_nl.json and en_us.json (en_us gets the
same Dutch, as the Guhscape brief says). Only keys under gui.guhs.guhscape.instellingen.* are added; nothing else is touched.

Standalone (from the project root):
    python tools/features/guhscape_instellingen.py
"""
import json
import os

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HIER))
A = os.path.join(ROOT, "src", "main", "resources", "assets", "guhs")
P = "gui.guhs.guhscape.instellingen."

# (key, name, explanation) per row of the settings screen; choices as key.k<i>
RIJEN = [
    ("toetsen.aan", "F-toetsen van Guhscape",
     "F1-F12 openen de tabs van het zijpaneel. Uit: de F-toetsen doen weer wat Minecraft wil (F1 HUD weg, F3 debug)."),
    ("toetsen.instellen", "Toetsen voor de tabs", "Kies welke F-toets (of Esc) welke tab opent."),
    ("toetsen.esc_sluit", "Esc sluit eerst menu's",
     "Esc sluit eerst het rechtermuismenu of de muzieklijst, en pas daarna komt het pauzemenu."),
    ("klik.shift_laten_vallen", "Shift-klik = laten vallen",
     "Shift ingedrukt + linksklik op een spul in je inventaris laat het meteen vallen. Handig bij het powerhakken, njeg."),
    ("klik.aanvallen", "Aanvallen met linksklik",
     "Nooit: aanvallen alleen via rechtsklik. Lager level: linksklik als het monster jouw level of lager is, anders staat Lopen hier bovenaan. Altijd: altijd linksklik."),
    ("klik.linksklik_kiezen", "Shift + rechtsklik kiest",
     "Shift + rechtsklik op iets: dan kies je zelf wat linksklik ermee doet. Je keuzes staan bij Linksklik."),
    ("camera.zoom_min", "Zoom: dichtbij", "Hoe dichtbij de camera mag komen (blokken van je guh)."),
    ("camera.zoom_max", "Zoom: veraf", "Hoe ver de camera weg mag (blokken van je guh)."),
    ("camera.draaisnelheid", "Draaien met de muis", "Hoe snel de camera draait als je sleept met de middelste muisknop."),
    ("camera.pijltjes", "Draaien met pijltjes", "Hoe snel de pijltjestoetsen de camera draaien en kantelen."),
    ("camera.middelknop", "Middelste muisknop draait",
     "Uit: slepen met de middelste muisknop doet niks. Draaien kan dan nog met de pijltjes."),
    ("chat.spel", "Spelberichten",
     "Gefilterd: hetzelfde bericht vlak na elkaar zie je maar een keer. Geen muur meer van 'Je hakt wat hout.'"),
    ("chat.publiek", "Publieke chat", "Wat andere spelers in de buurt zeggen."),
    ("chat.ruilen", "Ruilverzoeken", "Verzoeken van andere spelers om te ruilen."),
    ("xp.aan", "XP-druppels", "De +XP-cijfertjes die omhoog drijven als je XP krijgt."),
    ("xp.teller", "Totaal-XP-teller", "Een vakje boven de druppels met al je XP bij elkaar."),
    ("xp.snelheid", "Druppelsnelheid", "Hoe snel de druppels omhoog drijven."),
    ("xp.positie", "Druppelplek", "Waar de druppels drijven: rechts bij de minikaart, in het midden of links."),
    ("xp.skill", "Druppels voor deze skills:", "Klik een skill aan of uit."),
    ("volume.muziek", "Muziek", "Het volume van de Guhscape-deuntjes. De Muziek-schuif van Minecraft telt ook mee."),
    ("volume.effecten", "Effecten", "Hakken, meppen, stapjes en andere geluiden in Guhscape."),
    ("volume.omgeving", "Omgeving", "Vogeltjes, wind, regen en ander achtergrondgeluid in Guhscape."),
    ("ui.grootte", "Interfacegrootte",
     "Groter of kleiner zijpaneel, kaart en chat. Past het niet meer in je venster, dan blijft het zo groot als past."),
    ("ui.minimap_draait", "Kaart draait mee", "Uit: het noorden blijft altijd boven op de minikaart."),
    ("namen.npc", "NPC-namen", "De naambordjes boven de guhs en andere wezens."),
    ("namen.grond", "Namen van grondspullen", "Oranje naampjes boven spullen die op de grond liggen."),
    ("tooltip.aan", "Muisover-tekst",
     "De regel linksboven ('Hakken Eik') en het vakje bij je muis ('Vereist: 15 Houthakken')."),
    ("zonenaam.aan", "Gebiedsnaam",
     "Het gebied en de plek onder de minikaart, en de grote titel als je een nieuw gebied binnenloopt."),
    ("daken.verbergen", "Daken verbergen", "Alles boven je eigen verdieping wordt niet getekend en is niet aan te klikken."),
    ("daken.boomkruinen", "Boomkruinen verbergen", "Verberg ook de bladeren van bomen boven je hoofd."),
    ("hulp.echte_tegel", "Echte tegel",
     "Een roze randje om de tegel waar de server je echt heeft. Je guh loopt er een tikje achteraan."),
    ("hulp.bestemming", "Bestemmingstegel", "Het gele randje om de tegel waar je heen loopt."),
    ("hulp.metronoom", "Tick-metronoom",
     "Een lantaarntje onder de minikaart dat op elke tick (0,6 s) oplicht: roze, geel, roze, geel..."),
    ("hulp.metronoom_geluid", "Metronoom-tikje", "Ook een zacht tik-tok-geluidje op elke tick."),
    ("hulp.grote_hitsplats", "Grotere hitsplats", "De schadecijfertjes op monsters anderhalf keer zo groot."),
    ("hulp.gebedsflick", "Gebeds-flick-hulp", "Laat zien wanneer je een gebed precies op de tick aan- en uitzet."),
    ("hulp.baasteller", "Baasvaardigheid-teller", "Telt af tot de volgende speciale aanval van een baas."),
]

KEUZES = {
    "klik.aanvallen": ["Nooit", "Lager level", "Altijd"],
    "chat.spel": ["Alles", "Gefilterd"],
    "chat.publiek": ["Aan", "Uit"],
    "chat.ruilen": ["Aan", "Uit"],
    "xp.snelheid": ["Langzaam", "Normaal", "Snel"],
    "xp.positie": ["Rechts", "Midden", "Links"],
}

LOS = {
    "titel": "Instellingen",
    "aan": "aan",
    "uit": "uit",
    "cat.bediening": "Bediening",
    "cat.camera": "Camera",
    "cat.chat": "Chat & XP",
    "cat.geluid": "Geluid",
    "cat.weergave": "Weergave",
    "cat.hulpjes": "Hulpjes",
    "cat.linksklik": "Linksklik",
    "standaard": "Standaard",
    "standaard.uitleg": "Zet alles bij %s terug zoals het was.",
    "alles_wissen": "Alles wissen",
    "alles_wissen.uitleg": "Wist al je eigen linksklik-keuzes.",
    "klaar": "Klaar",
    "bewaard": "Wordt meteen bewaard.",
    "wis": "Wis",
    "toetsen.instellen.knop": "Instellen »",
    "xp.skill.aan": "Druppels aan (klik: uit)",
    "xp.skill.uit": "Druppels uit (klik: aan)",
    "xp.teller_tekst": "XP %s",
    "linksklik.leeg": "Nog geen eigen keuzes. Houd Shift ingedrukt en rechtsklik op een monster, guh, boom of spul: "
                      "dan kies je zelf wat linksklik ermee doet.",
    "linksklik.hoe": "Shift + rechtsklik op iets om een keuze te maken of te wijzigen. 'Wis' zet het terug zoals het spel het wil.",
    "linksklik.rij": "Linksklik: %s",
    "linksklik.menu": "Linksklik: %s",
    "linksklik.standaard_menu": "Linksklik: standaard",
    "linksklik.gezet": "Linksklik op %s doet nu: %s.",
    "linksklik.gewist": "Linksklik op %s doet weer wat het spel wil.",
    "toetsen.titel": "Toetsen",
    "toetsen.geen": "Geen",
    "toetsen.tab_gevecht": "Gevecht",
    "toetsen.knop_tip": "Klik om een toets te kiezen.",
    "toetsen.komt_nog": "Deze tab komt er nog aan; de toets werkt dan meteen.",
    "toetsen.kies": "Toets voor %s:",
    "toetsen.shift": "Shift + F-toets doet wat Minecraft normaal doet: Shift+F3 = debugscherm, Shift+F1 = HUD weg, "
                     "Shift+F2 = screenshot. Buiten Guhscape verandert er niks.",
    "toetsen.uit": "De F-toetsen van Guhscape staan uit: alle F-toetsen doen wat Minecraft wil.",
    "tab.grootte": "Grootte",
    "tab.volume.muziek": "Muziek",
    "tab.volume.effecten": "Effecten",
    "tab.volume.omgeving": "Omgeving",
    "tab.volume_tip": "Klik op de balk om te kiezen. Helemaal links is uit.",
    "tab.alles": "Alle instellingen »",
    "tab.toetsen": "Toetsen (F1-F12) »",
    "tab.toetsen_tip": "Nu: %s inventaris, %s gebeden, %s spreuken, %s uitrusting.",
    "tab.hint": "Shift + rechtsklik: kies zelf wat linksklik doet.",
}


def teksten():
    d = {}
    for sleutel, naam, uitleg in RIJEN:
        d[P + sleutel] = naam
        d[P + sleutel + ".uitleg"] = uitleg
    for sleutel, keuzes in KEUZES.items():
        for i, k in enumerate(keuzes):
            d[P + sleutel + ".k" + str(i)] = k
    for sleutel, t in LOS.items():
        d[P + sleutel] = t
    return d


def lang():
    t = teksten()
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            d = json.load(f)
        d.update(t)
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            json.dump(d, f, indent=2, ensure_ascii=False)
            f.write("\n")
    return len(t)


if __name__ == "__main__":
    print(f"guhscape_instellingen: {lang()} texts")
