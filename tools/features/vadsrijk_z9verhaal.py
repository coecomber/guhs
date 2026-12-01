"""
Zone 9 Het Opengeslagen Boek "Het einde is zoek", slice verhaal (120-z9-verhaal; Java: feature/vadsrijk/zone9/verhaal; design:
guhs1100-avontuur/zone9/VERHAAL9.md). Same quest system as zones 1-8:
  - the people: tools/vadsrijk/zone9/verhaal9_npcs.py (names, idle lines, where; lines for after their closing line);
  - the 32 quests: tools/vadsrijk/zone9/verhaal9_quests.py -> data/guhs/vadsrijk/npc/quests_z9.json (Quests.BESTAND_Z9);
  - here: the places' "where" texts, quest items, scenes, closing lines, the 32 strips, the three letters, secrets, the Gids, gossip,
    titles, the Verkenningsboek rows, advancements.
Own texts "vadsrijk.z9verhaal.*"; NPCs and quests follow zone 7 ("vadsrijk.npc.*"). Dutch; en_us gets the same Dutch.
SECRETS (checked in teksten()): the word under the dog-ear only in scene.ezelsoor; who cut the closing lines off only in the letters and in
z9_gu2_geven; no long dashes.

Standalone (from the project root): python tools/features/vadsrijk_z9verhaal.py
"""
import json
import os
import re
import sys

_HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(_HIER, "..", "vadsrijk", "zone9"))
from verhaal9_npcs import NA, NPCS  # noqa: E402
from verhaal9_quests import LAATSTE, QUESTS  # noqa: E402

P = "vadsrijk.npc."
Z = "vadsrijk.z9verhaal."
JAVA = os.path.join("src", "main", "java", "nl", "juiced", "guhs", "feature", "vadsrijk", "zone9", "verhaal")

# ---------------------------------------------------------------------------------------------------------------------------
# The tales: key -> (name, where Kantlijn sends you, closing line, the thing you can always do)
# ---------------------------------------------------------------------------------------------------------------------------
SPROOKJES = {
    "toren": ("De Toren met de Vlecht", "De Toren met de Vlecht, linksboven. Je ziet hem vanzelf. Hij is hoger dan zijn verhaal.",
              "En ze bleef lekker boven, tot de thee op was. De thee is nooit op.", "Roetsj langs de vlecht"),
    "doorn": ("Doornguhsje", "Dat slot achter de rozen, linksonder. Zachtjes praten. Ze slapen.",
              "En ze sliepen nog lang, en toen nog langer.", "Doe een dutje aan het voeteneind"),
    "bigguhs": ("De Drie Bigguhs en de wolf", "De Drie Bigguhs, midden links. Volg de geur. Niet eten onderweg, dat is iemands muur.",
                "En er was genoeg huis voor iedereen, met een beetje mosterd.", "Laat je niezen op de niesbaan"),
    "guhbin": ("Guhbin Hood", "Guhbin Hood, onderaan de linkerbladzijde, in de bomen. Hij geeft je iets mee. Neem het aan, alsjeblieft.",
               "En iedereen kreeg er twee, want van één is nog nooit iemand dik geworden.", "Doe een potje appelschieten"),
    "balzaal": ("Guhcinderella", "Het bal van Guhcinderella, rechtsboven. Het is er vijf voor twaalf. Je bent op tijd. Je bent altijd op tijd.",
                "En om twaalf uur gingen ze allemaal naar bed, behalve de muizen. Die hadden overuren.", "Dans mee op het bal"),
    "oma": ("Roodguhpje", "Roodguhpje, links in het midden, bij het huisje met het gezicht. Blijf op het pad. Het kraakt een beetje. Dat zijn de kruimels.",
            "En oma paste makkelijk in bed, want de wolf schoof op.", "Kook soep voor de wolf"),
    "blubs": ("Sneeuwguhtje en de zeven Blubs", "Sneeuwguhtje en de zeven Blubs, links bovenaan. Neem een handdoek mee. Neem er zeven mee.",
              "En iedereen was de mooiste, om de beurt, volgens het rooster.", "Spring van bedje naar bedje"),
    "kikker": ("De Kikkerblub", "De Kikkerblub, rechtsonder. Hij zegt dat hij een prins is. Wij laten hem.",
               "En hij bleef een kikker, maar wel een met een uitnodiging.", "Speel Vang de Bal in de kelder"),
    "lelijk": ("Het Lelijke Guhje", "Het Lelijke Guhje, in de vouw, bij de eierschelp. Je hoort het koor. Je hoort vooral dat er één goed zingt.",
               "En hij werd geen zwaan. Hij werd gewoon wat groter, en dat was ook mooi.", "Zing mee met het Eendjeskoor"),
    "guheizer": ("De Kleren van de Guheizer", "De Guheizer, midden op de rechterbladzijde. Prijs zijn jas. Welke? Dat maakt niet uit.",
                 "En ze kregen het allemaal koud, en daarna heel gezellig.", "Draag een pak uit de passpiegel"),
    "alice": ("Alice in Guhland", "Guhland, rechts. Er staat een bordje NIET VALLEN. Je valt. Dat geeft niet, iedereen valt.",
              "En toen werd ze wakker, keek even rond, en ging toch nog een keer terug.", "Los een schaakpuzzel op"),
    "laars": ("De Gelaarsde Guh", "De Gelaarsde Guh, bovenaan de rechterbladzijde. Houd links aan. En dan nog een keer links. Dan ben je er weer.",
              "En de laars werd een kasteel, want iedereen kneep zijn ogen een beetje dicht.", "Loop het rondje Linksom"),
    "repel": ("Repelguhtje", "Dat kleine guhtje bij De Klos, onder het midden van de rechterbladzijde. Ik mag zijn naam niet zeggen. Niemand mag het. Het staat op het bord.",
              "En niemand zei zijn naam, en iedereen wist hem.", "Raad een foute naam"),
}
SPELEN = ["glijbaan", "dutje", "niesbaan", "appelschieten", "bal", "soep", "bedjes", "vangdebal", "koor", "passpiegel", "schaak", "linksom", "raad"]

# ---------------------------------------------------------------------------------------------------------------------------
# Where (vadsrijk.npc.plek.<kind>.<id>)
# ---------------------------------------------------------------------------------------------------------------------------
_KAMER = "in de torenkamer van het slot achter de doornhaag"
_HEG = "bij de dichte heg rond het slot, linksonder op de linkerbladzijde"
PLEK_POI = {
    "z9_aankomst": "aan de rand van het boek, in het zuiden", "z9_boekenlegger": "in De Boekenlegger, aan het rode lint in het zuiden",
    "z9_noordlint": "aan de noordkop van het rode lint", "z9_inktpot_top": "boven op de veer in de inktpot, op de rechterbladzijde",
    "z9_ezelsoor_onder": "onder het ezelsoor, rechtsonder op de rechterbladzijde", "z9_duim": "op de kaft in het noordoosten", "z9_letter_e": "op de gouden letter, linksboven",
    "z9_rug": "in de rug van het boek, bij de middelste brug", "z9_lezenaar": "bij de lezenaar in De Boekenlegger", "z9_herberg": "in de herberg van De Boekenlegger",
    "z9_bank": "in de bank van De Boekenlegger", "z9_post": "in de post van De Boekenlegger", "z9_drukker": "bij de winkel van Drukker Zetfout in De Boekenlegger",
    "z9_kwartiermeester": "bij de tafel van Kwartiermeester Kolom in De Boekenlegger", "z9_kampvuur_boekenlegger": "op het plein van De Boekenlegger",
    "z9_kampvuur_inktpot": "bij de inktpot op de rechterbladzijde",
    "z9_toren_kamer": "boven in De Toren met de Vlecht, linksboven op de linkerbladzijde", "z9_klit": "op de treden van de vlecht van de toren",
    "z9_vlecht_spel": "boven aan de vlecht van de toren", "z9_roetsj_op": "boven aan de vlecht van de toren", "z9_roetsj_af": "onder aan de vlecht van de toren",
    "z9_heg_1": _HEG, "z9_heg_2": _HEG, "z9_heg_3": _HEG, "z9_heg_1_binnen": _HEG, "z9_heg_2_binnen": _HEG, "z9_heg_3_binnen": _HEG,
    "z9_doorn_uitgang": "op het hof van het slot, bij de heg", "z9_doorn_kamer": _KAMER, "z9_nachtkastje": "bij het nachtkastje " + _KAMER,
    "z9_voeteneind": "aan het voeteneind van het bed " + _KAMER, "z9_doorn_keuken": "in de slapende keuken van het slot achter de doornhaag",
    "z9_melkflessen": "bij het hek met de melkflessen, aan de linkerrand",
    "z9_bouwkoek": "tussen de letters rond de drie huizen, midden op de linkerbladzijde", "z9_wolfveld": "op het veld bij de drie huizen, midden op de linkerbladzijde",
    "z9_wolf_soep": "voor het vierde huis, bij de drie huizen op de linkerbladzijde", "z9_bouw_1": "bij het vierde huis, bij de drie huizen op de linkerbladzijde",
    "z9_bouw_2": "bij het vierde huis, bij de drie huizen", "z9_bouw_3": "bij het vierde huis, bij de drie huizen",
    "z9_guhbin_plateau": "op het middelste plateau van het boomkamp van Guhbin Hood", "z9_appelschot": "bij de schietplek in het kamp van Guhbin Hood",
    "z9_mandje_1": "bij de deur van de Onzichtbare Kledingwinkel, rechts van De Kledingkast", "z9_mandje_2": "bij de deur van de Onzichtbare Kledingwinkel",
    "z9_mandje_3": "bij de deur van de Onzichtbare Kledingwinkel",
    "z9_muiltje": "op het bordes van de reuzenpompoen, rechtsboven op de rechterbladzijde", "z9_pompoen": "rond de reuzenpompoen, rechtsboven op de rechterbladzijde",
    "z9_klok": "bij de klok, boven op de reuzenpompoen", "z9_wijzer": "bij de grote wijzer van de klok op de reuzenpompoen",
    "z9_kruimel": "op het bospad in de linkerkantlijn, tussen Sneeuwguhtje en het omahuisje", "z9_soep": "bij de ketel in het omahuisje",
    "z9_bedjes": "op de drijvende bedjes bij Het Zevengeveltje", "z9_appelboom": "bij de appelbomen rond de vijver van de Blubs",
    "z9_oven": "bij de oven van Het Zevengeveltje", "z9_spiegelvraag": "voor de spiegel op het eilandje in de vijver van de Blubs",
    "z9_ballenkelder": "in de ballenkelder onder de reuzenkikkerkop, rechtsonder op de rechterbladzijde", "z9_vangplek": "in de ballenkelder onder de reuzenkikkerkop",
    "z9_kus": "voor de troon van de Kikkerblub",
    "z9_koor_spel": "bij de klanktegels aan de vijver van Het Lelijke Guhje, in de vouw", "z9_oversteken": "aan de beek bij de vijver van Het Lelijke Guhje",
    "z9_spiegelwater": "op de plank bij het Spiegelwater, in de vouw van het boek",
    "z9_winkel": "in de Onzichtbare Kledingwinkel, rechts van De Kledingkast", "z9_pakje_1": "in de Onzichtbare Kledingwinkel", "z9_pakje_2": "in de Onzichtbare Kledingwinkel",
    "z9_pakje_3": "in de Onzichtbare Kledingwinkel", "z9_pakje_af": "voor de troon, boven in De Kledingkast", "z9_sleep_start": "bij de trap van De Kledingkast",
    "z9_sleep_eind": "aan het eind van de loper bij De Kledingkast",
    "z9_hol_landing": "onder in het hol van Guhland, onder de reuzenboom", "z9_flesje": "op de reuzentafel in de kamer onder het hol van Guhland",
    "z9_theetafel": "bij de lange theetafel in Guhland", "z9_pion_spoor": "langs het reuzenschaakbord in Guhland", "z9_schaak": "bij het reuzenschaakbord in Guhland",
    "z9_testrondje": "bij het testrondje naast het Laarzenkasteel", "z9_bordje": "langs de paden van de rechterbladzijde", "z9_touw_1": "bij de omgewaaide muur naast het Laarzenkasteel",
    "z9_touw_2": "bij de omgewaaide muur naast het Laarzenkasteel", "z9_touw_3": "bij de omgewaaide muur naast het Laarzenkasteel",
    "z9_spin": "bij het reuzenspinnewiel naast De Klos", "z9_vuur": "bij het geheime kampvuur achter De Klos", "z9_raad": "op de deurmat van De Klos",
    "z9_toren_top": "op de top van De Toren met de Vlecht", "z9_laars_hoed": "op de hoed van het Laarzenkasteel", "z9_cam_1": "bij de loper van De Kledingkast",
    "z9_cam_2": "bij de loper van De Kledingkast", "z9_vuurblok": "bij het geheime kampvuur achter De Klos", "z9_noordvuur": "bij het kampvuur aan de noordkop van het rode lint",
}
PLEK_GEBIED = {
    "z9_boekenlegger": "in De Boekenlegger", "z9_haag": "in de ring van doorns rond het slot, linksonder op de linkerbladzijde",
    "z9_inkt": "langs de inktstroom rond de inktpot, op de rechterbladzijde", "z9_vouw": "op de oevers in de vouw van het boek",
    "z9_links": "tussen de regels van de linkerbladzijde, buiten de sprookjes", "z9_rechts": "tussen de regels van de rechterbladzijde, buiten de sprookjes",
    "z9_linkerrand": "langs de linkerrand van het boek", "z9_rechterrand": "langs de rechterrand van het boek",
}
for _g in PLEK_GEBIED:
    PLEK_POI["z9_jacht_" + _g[3:]] = PLEK_GEBIED[_g]
del PLEK_POI["z9_jacht_boekenlegger"]
PLEK_KAMPVUUR = {"z9_boekenlegger": "op het plein van De Boekenlegger", "z9_inkt": "bij de inktpot", "z9_vuur": "achter De Klos", "z9_linkerrand": "aan de noordkop van het rode lint"}
UITKIJKEN = {"z9_inktpot_top": "De veer in de inktpot", "z9_toren_top": "De top van de toren", "z9_klok": "De klok op de pompoen", "z9_laars_hoed": "De hoed van het Laarzenkasteel"}

# quest items: name, vanilla texture, lore ("" = none)
QUEST_ITEMS = {
    "kaaswiel": ("Kaaswiel", "minecraft:item/honeycomb", "Rond genoeg. Er zit een hap uit, maar die zit aan de binnenkant."),
    "appel": ("Appel van de vijver", "minecraft:item/apple", ""),
    "grauwe_brief": ("Grauwe brief", "minecraft:item/paper", "Koud. Je vingers krijgen kippenvel."),
}

# ---------------------------------------------------------------------------------------------------------------------------
# Scenes (VERHAAL9 4, 5): id -> (title, subtitle: only the two with a camera), [lines]
# ---------------------------------------------------------------------------------------------------------------------------
SCENES = {
    "doornguhsje": (None, None, [
        "Een neusje beweegt. Eén oog gaat open. \"Is dat... met stroop?\"",
        "Ze eet de pannenkoek op. Het hele slot rekt zich uit. De fontein spuit. Geeuw wordt wakker, ziet jou en zegt: \"U staat echt op de lijst, hoor.\"",
        "\"Heerlijk,\" zegt Doornguhsje. \"Wat voor dag is het?\" Iemand zegt dat het maandag is. \"O,\" zegt ze.",
        "Ze trekt de deken weer over haar hoofd. Het hele slot zucht tevreden en slaapt verder."]),
    "spiegel": (None, None, [
        "\"Spiegel,\" zegt Kijk-Mij, \"wie is de mooiste van het land?\"",
        "De spiegel denkt heel lang na. Eerlijk. \"Dat weet ik niet,\" zegt hij. \"Ik kijk alleen maar naar u.\"",
        "Kijk-Mij wordt rood. \"Dat is het aardigste,\" zegt ze, \"wat een meubel ooit tegen mij gezegd heeft.\""]),
    "kikkerblub": (None, None, [
        "\"Vierhonderddertien,\" zegt de Kikkerblub zacht. Hij zet zijn kroon af. Hij is van papier. \"Ik dacht: als ik maar vaak genoeg zeg dat ik een prins ben...\"",
        "\"Waarom wilde je dat zo graag?\" vraagt Stuiter. \"Prinsen worden uitgenodigd,\" zegt hij.",
        "Stuiter stopt met stuiteren. Dat doet ze nooit. \"Zaterdag,\" zegt ze. \"Taart. Kom gewoon als kikker.\"",
        "KLENG. KLENG. KLENG. Alle banden van IJzeren Hein springen tegelijk los."]),
    "lelijk": (None, None, [
        "Hij kijkt in het water. Daar zwemt een zwaan met een kroon. Hij schrikt. Hij kijkt nog eens.",
        "\"Dat ben ik niet,\" zegt hij. \"Nee,\" zeg jij. \"Dat is gewoon een zwaan. Hij zwemt onder ons door.\"",
        "Hij lacht. Voor het eerst. En terwijl hij lacht, zakt het grauw uit zijn vacht, zoals inkt uit een doek.",
        "Hij slaat de witte mantel om. Moeder Kwaak: \"Kijk nou. En hij.\" Het koor: \"En WIJ!\""]),
    "optocht": ("De optocht", "zes meter sleep, en niets van te zien", [
        "De trompetten schallen. Het volk juicht. \"Wat een snit! Wat een kleur!\" De Guheizer schrijdt voorbij in zijn onderbroek met hartjes.",
        "Vooraan, op zijn tenen, staat Guhtje Zegt-Het. Iedereen houdt zijn adem in. \"Maar...\" zegt het guhtje.",
        "\"Maar... WIJ hebben ook allemaal niks aan.\"",
        "Het is stil. Iedereen kijkt naar beneden. Driehonderd guhs, en niet één sok. \"Al mijn hele leven,\" zegt iemand zacht.",
        "De Guheizer begint te lachen. \"Dan ben ik de enige met een onderbroek!\" roept hij. \"Ik bén het best gekleed!\""]),
    "ezelsoor": ("En ze leefden nog lang en", "eindelijk", [
        "Dertien decors klappen tegelijk helemaal open. Het papier ritselt, van de kaft tot de vouw.",
        "Het ezelsoor rechtsonder trilt. Het vouwt zich open, heel langzaam, zoals iemand die wakker wordt.",
        "Daar staat het. Eén woord. In goud. \"vadsig.\"",
        "Ergens begint iemand te klappen. Dan iemand anders. Het hele boek klapt. Voorzichtig, want niemand wil dat het dichtgaat."]),
}

# ---------------------------------------------------------------------------------------------------------------------------
# The 32 strips (VERHAAL9 7), the letters (9), secrets (8)
# ---------------------------------------------------------------------------------------------------------------------------
STROOKJES = [
    "Er was eens een einde dat geen zin meer had.",
    "Het pakte zijn koffer, want daar zaten de mooiste woorden in.",
    "\"Ik ga,\" zei het einde. \"Altijd moet ik als laatste.\"",
    "Het begin vond dat zielig, maar het begin was alweer begonnen.",
    "Het einde liep de bladzijde af en viel van de rand.",
    "Gelukkig viel het op een kaas.",
    "De kaas schrok, maar bleef beleefd.",
    "\"Bent u een punt?\" vroeg de kaas. \"Nee,\" zei het einde, \"ik ben er drie...\"",
    "Samen gingen ze op reis, want alleen is ook maar alleen.",
    "Onderweg kwamen ze een draak tegen die bang was voor vuur.",
    "Hij hikte per ongeluk en rook de rest van de dag naar toast.",
    "Iedereen kreeg trek, ook de draak.",
    "Toen kwam er een prins voorbij, maar hij bleef niet lang: hij was een zin te kort.",
    "Er kwam ook een prinses, op een kip die dacht dat hij een paard was.",
    "Niemand durfde het tegen de kip te zeggen.",
    "\"Ik zoek een einde,\" zei de prinses. \"Het mag ook een gebruikt zijn.\"",
    "Het einde bloosde tot in zijn laatste letter.",
    "\"Ik ben vrij,\" zei het, \"maar niet op dinsdag.\"",
    "De kaas huilde van geluk, en een beetje van de warmte.",
    "Ze bouwden een huisje van twee kaften en een komma.",
    "De komma bleef steeds even wachten, want dat doen komma's,",
    "en 's avonds lazen ze elkaar voor, van achteren naar voren.",
    "Zo werd elk verhaal steeds jonger, tot er iemand geboren werd.",
    "Dat was de kip.",
    "De kip begreep er niets van en legde voor de zekerheid een ei.",
    "In het ei zat een heel klein begin.",
    "\"Mama,\" zei het begin tegen het einde, en toen was het stil.",
    "Zo stil dat je de inkt kon horen drogen.",
    "Het einde tilde het begin op en hield het vast.",
    "Toen begreep het waarom het altijd als laatste moest: anders staat er niemand klaar om je op te vangen.",
    "\"Nog een keer?\" vroeg het begin.",
    "\"Eerst een boterham,\" zei het einde. En dat was het.",
]
BRIEVEN = {   # id -> (name in the book, three pages)
    "knip": ("Uit een jaszak die er niet is", [
        "In een jaszak die er niet is, zit een koude envelop. Hij hangt gewoon in de lucht.",
        "\"Aan Niks. Aan Noppes. Ik heb. Laten voorlezen. Elk verhaal. Houdt op. Bij genoeg. Gelukkig. Thuis. Klaar. Dat kan niet. Niets is. Ooit klaar. Knip het. "
        "Eraf. Breng het. Hier.\"",
        "Geen naam. Een kroontje."]),
    "strook": ("Van onder de hoek", [
        "Als boekenlegger ligt er een brief, in een heel net handschrift, met veel vlekken.",
        "\"Beste Keizer. We hebben ze geknipt. Toen viel de inktpot om. Toen kwam er wind. Toen waren ze weg. We zoeken nog. Het kan even duren. Groeten, Niks (en "
        "Noppes). P.S. Het is hier best gezellig.\"",
        "Niet verstuurd."]),
    "lezer": ("Een stuk karton", [
        "Postguh Voetnoot geeft je een stuk karton, gescheurd uit iets. Het handschrift trilt.",
        "\"Krabbel zegt. Dat er een verhaal is. Met een kaas. En een kip. Hoe. Loopt het. Af.\"",
        "(1) Er zat geen postzegel op. (2) Ik heb geantwoord dat hij het zelf moet komen lezen. (3) Ik hoop dat hij het niet doet. (4) Of wel."]),
}
SCHATTEN = {
    "ezelsoor": ("Onder het ezelsoor", "Voor wie de hoek omslaat zonder vouw."),
    "lint": ("In de zwaluwstaart van het lint", "Voor wie niet vergeet waar hij gebleven was."),
    "rug": ("In de rug van het boek", "Een kluwen boekbindersgaren, en een briefje: 'Die ene losse steek. Niet trekken. G.'"),
}
GEHEIMEN = {   # secret spot -> (name in the book, what you read there)
    "z9_duim": ("De duim", "Een inktvlek van vijftien blokken, met lijntjes erin. Een duimafdruk. Bordje van Voetnoot: \"(1) Iemand heeft hier ooit geprobeerd om te slaan. "
                "Met een natte duim. Wij weten niet wie. Wij willen het niet weten.\""),
    "z9_letter_e": ("De kleine lettertjes", "Zo klein dat je moet bukken: \"Voor wie dit leest: je hebt het gevonden. Wat? Dat weten wij ook niet. Maar goed gedaan.\" "
                    "Ernaast een tekeningetje van een draakje dat leest."),
    "z9_rug": ("De rug van het boek", "Een spleet in de rug van het boek. Je hoort papier ademen. Iemand heeft hier heel netjes genaaid. Op één steek na."),
}
VONDST_TEKST = {
    "z9_klit": "Een klit! (%s/%s)", "z9_pannenkoek": "Voor de pannenkoek! (%s/%s)", "z9_bouwkoek": "Een stuk huis! (%s/%s)",
    "z9_pompoen": "Iets wat ooit iets anders was! (%s/%s)", "z9_kruimel": "Een kruimel! (%s/%s)", "z9_appel": "Een appel! (%s/%s)",
    "z9_pion_spoor": "Een ronde voetafdruk! (%s/%s)", "z9_bordje": "Een bordje! (%s/%s)",
}
VONDST_REGEL = {
    "z9_klit": ["Een mussennest. De mus kijkt je aan. Je zet haar op de vensterbank. Ze doet alsof dat haar idee was.", "Een eekhoorn met een koffer. Hij verhuist zuchtend.",
                "Een klein guhtje met een theekopje, op nummer 17. 'Ik betaal huur!' Hij blijft."],
    "z9_pannenkoek": ["Bloem. De zak zucht als je hem optilt.", "Stroop. Heel oud, heel traag, heel lekker.",
                      "Een ei. Je schuift een pootje onder de kip. De kip droomt gewoon door. Ze glimlacht."],
    "z9_bouwkoek": ["Een halve vensterbank. Van wafel. Met bloempot.", "Een dakpan van peperkoek. Er staat een tandafdruk in. Grote.", "Een gat. Van kaas. Het zit nog om een raam heen.",
                    "Een deurbel van suiker. Hij doet het nog: ting."],
    "z9_pompoen": ["Een pompoen met een hoed op. Dat was de butler.", "Een pompoen met wieltjes. Dat was een koets. Nee, dat is nog steeds een koets.",
                   "Een pompoen die zucht. Dat was een pompoen.", "Een pompoen met een strikje. 'Ik was een strik. De rest is erbij gekomen.'"],
    "z9_kruimel": ["Een kruimel zo groot als een knoop.", "Een kruimel zo groot als een neus.", "Een kruimel zo groot als een pootje. Een kaasmeesje kijkt je heel boos aan.",
                   "Een kruimel zo groot als een hoed.", "Een kruimel zo groot als een kussen.", "Dit is geen kruimel meer. Dit is een punt."],
    "z9_pion_spoor": ["Een ronde afdruk. Recht vooruit.", "Nog een. Recht vooruit. Ernaast een heel klein picknickkleedje.", "Nog een. Hier heeft iemand lang stilgestaan. Er is een kuiltje."],
    "z9_bordje": ["VAN NIEMAND. Je draait het om. VAN DE MARKIES. De boom kijkt er niet anders van.", "VAN NIEMAND. Je draait het om. VAN DE MARKIES. De plas rimpelt trots.",
                  "VAN NIEMAND. Je draait het om. VAN DE MARKIES. De koe leest het voor. Boe.", "VAN NIEMAND. Je draait het om. VAN DE MARKIES. De wolk drijft toch door.",
                  "VAN NIEMAND. Je draait het om. VAN DE MARKIES. Dit bordje staat bij een bordje."],
}
GIDS = {
    "z9_boek": ("Zone 9: Het Opengeslagen Boek", "In de heuvels voorbij de Grensheuvel ligt een boek, open, zeshonderd blokken breed (aanbevolen lv 79-86). Op de bladzijden wonen "
                "sprookjes. Van elk verhaal is het einde zoek. Er is geen hoofdverhaal: begin waar je wilt, levels zijn alleen een advies. De Boekenlegger is de rustplek: herberg, "
                "winkel, bank, post en Kwartiermeester Kolom. Kantlijn weet welke sprookjes nog geen einde hebben."),
    "z9_slotregels": ("Slotregels en strookjes", "Speel je een sprookje uit, dan krijgt het zijn slotregel terug: in goud op het bordje bij het huis, en het decor klapt verder open. Alleen "
                      "voor jou. Over het boek liggen ook 32 strookjes met losse zinnen. Let op een gouden glinster en geritsel. Samen zijn ze een heel eigen verhaal."),
    "z9_sprookjes": ("De sprookjes", "Links wonen Vlechtje, de Drie Bigguhs, Guhbin Hood, Roodguhpje en Sneeuwguhtje. In de vouw zingt het koor van Het Lelijke Guhje. Rechts vind je "
                     "Guhcinderella, de Kikkerblub, de Guheizer, Alice, de Gelaarsde Guh en Repelguhtje. Bij elk sprookje kun je altijd iets doen, ook als het uit is. Binnen een "
                     "sprookje leven geen wezens: die zitten tussen de regels, langs de randen en in de vouw."),
    "z9_doornguhsje": ("Doornguhsje", "Ssst. Achter de doornhaag, linksonder, slaapt een heel slot. De heg gaat open als je hem kietelt: houd sluipen ingedrukt. Eruit kom je net zo."),
    "z9_koets": ("Koets en Voorleesboek", "Toverpeettante Poef heeft na 'Eindelijk twaalf uur' een koets voor je. Het wordt een pompoen. Wie alle dertien slotregels heeft, vraagt "
                 "Bladzijdewachter Kantlijn naar het boek op de lezenaar. Het zweeft."),
}
TIPS = {"z9_level": ("Alleen advies", "Bij elke quest in Het Opengeslagen Boek staat een aanbevolen level. Je mag alles meteen doen, met of zonder vrienden.")}
TITELS = {
    "vr_kenner_van_het_boek": ("Kenner van het Boek", "Verken Het Opengeslagen Boek helemaal (Verkenningsboek, toets B)."),
}
RODDEL = [
    "Er zou een bladzijde omgeslagen worden. Iedereen hield zich vast. Het was een mus.",
    "Die nieuwe komma slaapt nooit. Hij wacht. Hij zegt niet waarop.",
    "Mijn neef woont op regel negen. Uitzicht op een uitroepteken. Hij is er doof van.",
    "Ze zeggen dat er onder de hoek rechtsonder een woord ligt. Ik durf niet te kijken. Straks rijmt het.",
    "Leeslamp doet het licht nooit uit. Ik slaap met een boek op mijn gezicht. Dit boek. Het past niet.",
    "Er ligt iemand te snurken, ergens linksonder. Al jaren. Ik heb het gemeten. Het is een heel gezellige snurk.",
    "Zetfout drukte gisteren een boek zonder fouten. Hij is nu ziek.",
    "Een vreemdeling vroeg hoe het afliep. Ik zei: rechtsaf, over de brug. Hij bedoelde iets anders, geloof ik.",
    "Voetnoot heeft een brief bezorgd aan zichzelf.(1) Hij was blij verrast.",
    "Ik heb de Guheizer gezien. Alles van hem, eigenlijk.",
]
OVERIG = {
    # travel
    P + "optie.vlieg.z9_noordlint": "Naar de noordkop van het lint",
    Z + "reis.dicht": "Daar ben je nog nooit gebleven. Loop er eerst zelf een keer heen.",
    Z + "reis": "Iemand slaat je voorzichtig over. Je voelt een beetje wind, en dan sta je een stuk verderop in het verhaal.",
    Z + "noordlint": "Hier houdt het lint op. Je legt er in gedachten een vinger bij: voortaan kun je hierheen reizen (Postguh Voetnoot).",
    Z + "boekenlegger": "De Boekenlegger. Hier mag je het boek even laten liggen. Je kunt er voortaan heen reizen.",
    Z + "aankomst": "Voor je ligt een boek. Het is zo groot dat je de achterkant niet ziet. Ergens ver weg slaat iemand bijna een bladzijde om, en doet het dan toch maar niet.",
    # closing lines, scenes
    Z + "slot.titel": "Slotregel %s van %s", Z + "slot.chat": "%s heeft zijn einde terug: %s", Z + "slot.optie": "Lees mijn slotregels voor",
    Z + "scene.slot.0": "Achter het huis ritselt karton. Het decor klapt een stukje verder open. Op het lege bordje verschijnen letters, één voor één, in goud.",
    # Kantlijn, the inn
    Z + "wijs.optie": "Welke sprookjes hebben nog geen einde?", Z + "wijs.kop": "Nog %s zonder einde. Ik lees ze even voor.",
    Z + "wijs.geen": "Allemaal af. Alle dertien. Ik heb het drie keer nageteld en één keer gehuild.",
    Z + "wijs.verborgen": "En eentje die niet in de inhoud staat. Ik weet niet waar. Ik hoor alleen iemand snurken.",
    Z + "herberg.optie": "Even liggen (je vads wordt weer vol)", Z + "herberg": "Eén hoofdstuk dutten. Zo. Je ziet er weer uit als een nieuwe bladzijde.",
    Z + "drukker.optie": "Gedrukte muren (wafel, peperkoek, kaas)", "vadsrijk.economie.winkel.z9_drukker": "De muren van Drukker Zetfout",
    Z + "zegt": "%s: %s",
    # extra lines for who saw more of the continent
    Z + "extra.guhbin": "Jij was het! Van de soep! Iemand die weggeeft zonder te stelen. Kan dat zomaar?",
    Z + "extra.remise": "Ik speelde ooit tegen een harnas. Het zei steeds 'na u'. Zesentwintig uur. Remise.",
    Z + "extra.alice": "Er kwam hier een gang uit. Een graaf stak zijn hoofd erdoor, zei 'pardon, verkeerd sprookje' en ging weer.",
    Z + "extra.reiger": "Er zit een gedichtje bij. Het rijmt. Dat zal u niets verbazen.",
    # zone 8 about the book (Z9Haken.zone8)
    Z + "extra.veerman": "Dus daar ligt een boek, zeg je, dik en breed?\nDan weet ik waar mijn stroom die nieuwe inkt van heeft.",
    Z + "extra.nergens": "Dat, daar in het noorden? Dat is een boek. Ik heb het niet uit. Niemand.",
    Z + "extra.nergens.uit": "Je hebt het uit? En? Nee, niet zeggen. Ik ben bij bladzijde nul.",
    # the tower
    Z + "vlecht.0": "De vlecht hangt los. Drie strengen. De mus hipt heen en weer en wijst met haar snavel naar links.",
    Z + "vlecht.1": "Goed zo. Nu wijst ze naar rechts. Ze doet alsof ze eigenlijk naar een wolk wees.",
    Z + "vlecht.2": "Nog één. De mus gaat midden op je hoofd zitten. Dat is ook wijzen.",
    Z + "vlecht.streng.0": "De linkerstreng", Z + "vlecht.streng.1": "De middelste streng", Z + "vlecht.streng.2": "De rechterstreng",
    Z + "vlecht.fout": "Tjilp! De mus schudt haar hele lijf. Die niet.",
    Z + "vlecht.klaar": "O, wat netjes. Hij glimt. Roetsj maar naar beneden, dan zit hij meteen goed vast.",
    # Doornguhsje
    Z + "heg.1": "Hihi.", Z + "heg.2": "Niet dáár. Hihihi.", Z + "heg.3": "Genoeg! Ga maar! Maar zachtjes, ze slapen.", Z + "heg.weer": "Hihi. Jij weer.",
    Z + "heg.hint": "Kietel de heg (houd sluipen ingedrukt)", Z + "heg.uit": "Naar buiten door de heg (houd sluipen ingedrukt)", Z + "heg.terug": "De heg giechelt en laat je erdoor.",
    Z + "heg.dicht": "De heg is dicht. Heel dicht. Ergens in de takken snurkt iemand.",
    Z + "doornkamer": "Een kamer vol gordijnen. Een reuzenbed. Iets ronds onder een deken gaat langzaam op en neer.",
    Z + "wekker": "RRRRING! Een pootje komt onder de deken uit. Plok. \"Nog vijf minuutjes.\" Op de wekker staat: 10 519 200 keer uitgesteld.",
    Z + "wekker.zin": "Ik heb ook slaap. Maar ja. Plichtsgevoel.",
    Z + "kus.vraag": "Onder de deken steekt een wang uit. Een hele ronde. In het protocol staat: een kus.", Z + "kus.ja": "Een kus geven", Z + "kus.nee": "Nog even niet",
    Z + "kus": "FLAP! Een kussen. Recht in je gezicht. \"Nog. Vijf. Minuutjes.\"",
    Z + "pannenkoek": "Je zet de pannenkoek op het nachtkastje. Hij is nog warm: de kok heeft hem in zijn slaap gebakken. De geur kruipt onder de deken.",
    # the bigguhs
    Z + "wolf_soep": "Ik ruik... IK RUIK! Wafel! Peperkoek! En kaas! En natte wolf. Dat ben ik. O, wat fijn.",
    Z + "bouw.0": "Een muur van beschuit. Je smeert er boter tussen. Dat is cement.", Z + "bouw.1": "Een dak van beschuit. Met muisjes, tegen de regen.",
    Z + "bouw.2": "Een deur, hoog genoeg voor een wolf. Hij niest van blijdschap. Alles blijft staan.",
    Z + "mandje": "Een poot komt achter een leeg rek vandaan. Het mandje verdwijnt. Geknabbel. Dan heel zacht: 'O.'",
    # the ball
    Z + "muiltje": "Het past. Natuurlijk past het. Het past de kapstok ook. Het schiet van je voet en belandt op iemands hoofd. Daar past het ook.",
    Z + "klok": "Boven op de pompoen tikt een klok die niet verder komt. Vijf voor twaalf. Er hangen muizen aan de wijzer. Ze zwaaien.",
    Z + "wijzer": "Je duwt. De muizen die de wijzer tegenhielden (voor de gezelligheid) laten los. KLIK. BONG. Elf keer te laat, maar wel twaalf keer.",
    # the Blubs
    Z + "handdoek.nat": "Dank je. Ik ben nu Iets Minder Nat. Dat past niet op het bordje.", Z + "handdoek.natter": "Ik was natter. Nu ben ik droger. Dan hij, bedoel ik.",
    Z + "handdoek.natst": "Niet afdrogen! Dan ben ik niets!", Z + "handdoek.plons": "*plons* (Hij geeft de handdoek terug. Nat.)",
    Z + "handdoek.spetter": "Sorry! Dank je! Sorry! Nu is hij al nat! Sorry!", Z + "handdoek.drup": "Laat maar. Hij regent zo weer.",
    Z + "handdoek.handdoek": "Voor mij? Een handdoek voor Handdoek? ...Hij is droog. Dan mag hij blijven.",
    Z + "appeltaart": "Vijf appels, een oven en zeven Blubs die vragen of hij al klaar is. Hij is klaar. Hij is een beetje nat.",
    Z + "spiegel.0": "Ze heeft een grote neus. Dat is zo. Hoe zeg ik dat?", Z + "spiegel.0.0": "Ik kan haar altijd vinden.", Z + "spiegel.0.1": "Het is een dijk van een neus.",
    Z + "spiegel.0.2": "Van achteren zie je er niets van.",
    Z + "spiegel.1": "Hij is heel klein. Ik heb nagemeten. En nu?", Z + "spiegel.1.0": "Je ziet hem zo over het hoofd.", Z + "spiegel.1.1": "Er past er nog een bij.",
    Z + "spiegel.1.2": "Hij is nog niet af.",
    Z + "spiegel.2": "U bent oud. Dat zie ik. Hoe zeg ik dat tegen een koningin?", Z + "spiegel.2.0": "U bent goed bewaard gebleven.", Z + "spiegel.2.1": "U kraakt heel deftig.",
    Z + "spiegel.2.2": "U staat hier al het langst van iedereen. Ik ben aan u gewend.",
    Z + "spiegel.fout": "Dat is eerlijk. Maar ik voel nog niets liefs. Nog eens.", Z + "spiegel.klaar": "Het is allemaal waar. En niemand huilt. Dat dat kan.",
    # the Kikkerblub
    Z + "kelder": "Op een bord staat: PRINS 412, BEZOEK 0. Daaronder een kist papieren kronen en een bewijs: 'Ik ben een prins. Getekend: ik.'",
    Z + "kikkerkus.vraag": "Een kus? Nu? Op deze wang graag. Die andere is moe.", Z + "kikkerkus.ja": "Smak", Z + "kikkerkus.nee": "Nog even moed verzamelen",
    Z + "kikkerkus": "Smak. Een vonkje. Een wolkje. Dan... niets. Hij kijkt naar zijn voeten. Nog steeds zwemvliezen. Jij kijkt naar je eigen voeten. O.",
    # Het Lelijke Guhje
    Z + "oversteken.vraag": "Het Lelijke Guhje staat aan de kant van de beek. Hij knijpt zijn ogen dicht. \"Zeg jij maar wanneer.\"",
    Z + "oversteken.0": "Nu! (er drijft net een boomstam voorbij)", Z + "oversteken.1": "Nu! (er komt een hele stoet eenden aan)", Z + "oversteken.2": "Nu. (er is even helemaal niets)",
    Z + "oversteken.fout.0": "Bonk. De boomstam zegt niets, maar hij vindt er wat van. Nog eens.", Z + "oversteken.fout.1": "\"Kwaaak!\" Vierentwintig eenden hebben voorrang. Nog eens.",
    Z + "oversteken.klaar": "Ik ben erover! Ik heb één oog opengehad! Het linker!",
    Z + "spiegelwater": "Kijk, u hebt ook vleugels. Dat doet het water bij iedereen. Het is een beleefde poel.",
    # the Guheizer
    Z + "winkel": "U bent binnen! Dat lukt er niet veel. De deur is het enige wat we echt hebben. Een jas van de fijnste niets. Voelt u hoe licht? Dat is de kwaliteit.",
    Z + "pakje.op": "Je pakt een onzichtbaar pakje op. Denk je. (%s van 3)", Z + "pakje.mouw": "Je laat een mouw vallen. Je raapt hem op. Je hoopt dat het de mouw was.",
    Z + "pakje.af": "Je legt de pakjes neer voor de troon. Het klinkt als niets. (%s van 3)", Z + "pakje.hint": "Haal eerst de pakjes uit de Onzichtbare Kledingwinkel",
    Z + "sleep.op": "Je pakt de sleep op. Hij weegt niets. Loop er rustig mee naar het eind van de loper.", Z + "sleep.hint": "Pak eerst de sleep op, bij de trap van De Kledingkast",
    Z + "sleep.val": "Niet rennen! De sleep sleept. Je hoort het aan het gezucht van het volk. Pak hem opnieuw op bij de trap.",
    Z + "sleep.hulp": "Page Sleep: \"Wij houden hem wel vast. Pak hem nog één keer op bij de trap, dan loopt u maar hoe u wilt.\"",
    # Guhland
    Z + "landing": "Zacht, hè? Dat zijn kussens. Ik heb ze zelf ingevallen. Die sleutel ligt op de tafel. De tafel ligt heel hoog. Drink dat flesje maar.",
    # the boots
    Z + "muur": "Een, twee, hup! Hij staat. Op de achterkant staat DIT IS DE ACHTERKANT. Hij staat verkeerd om.",
    # Repelguhtje
    Z + "vuur": "Een bordje: GEHEIM KAMPVUUR. DAGELIJKS, 20:00, MET ZANG. Er staan banken voor tachtig man.",
    Z + "lied.0": "Niemand weet, niemand weet, dat ik...", Z + "lied.1": "(Hij kijkt of iemand luistert. Tachtig guhs kijken naar de lucht.)", Z + "lied.2": "...dat ik Dinges heet! Haha! Bijna!",
    Z + "lied.keus.0": "Aandachtig luisteren", Z + "lied.keus.1": "Ook naar de lucht kijken", Z + "lied.keus.2": "Zachtjes meezingen",
    Z + "lied.fout.0": "Hij schrikt en houdt zijn mond. Iedereen kijkt jou aan. Hij begint opnieuw.", Z + "lied.fout.2": "Je zingt bijna zijn naam mee. Iedereen hoest heel hard. Hij begint opnieuw.",
    Z + "lied.klaar": "Mooie lucht. Heel mooie lucht. Het lied is uit. Je hebt niets gehoord. Niemand heeft iets gehoord.",
    Z + "raad.0": "Ronde één! Hoe heet ik?", Z + "raad.0.0": "Kees", Z + "raad.0.1": "Een stoel", Z + "raad.0.2": "Repelguhtje", Z + "raad.0.3": "Mevrouw De Wit",
    Z + "raad.1": "MIS! Ronde twee! Je raadt het nooit!", Z + "raad.1.0": "Nog een stoel", Z + "raad.1.1": "Repelguhtje", Z + "raad.1.2": "Kees, maar dan boos", Z + "raad.1.3": "Dinsdag",
    Z + "raad.2": "WEER MIS! Laatste kans! Ronde drie!", Z + "raad.2.0": "Opa", Z + "raad.2.1": "Repelguhtje", Z + "raad.2.2": "Repelguhtje met een snor", Z + "raad.2.3": "De Wind",
    Z + "raad.schrik": "Het wordt doodstil. Zijn oren zakken. Vlasje hoest heel hard. \"Niemand hoorde iets!\" roept iemand. Je mag opnieuw.",
    Z + "raad.klaar": "HA! MIS! Driemaal mis! Het is REPELGU... (hij slaat zijn pootjes voor zijn mond) ...niets. Jullie hoorden niets.",
    Z + "raad.iedereen": "Iedereen, tegelijk: \"Wat? Hè? Zei iemand iets?\"",
    # the Voorleesboek
    Z + "voorlezen.vraag": "Het boek ligt op je schoot. Het luistert. Welk einde lees je voor?",
    Z + "voorlezen.0": "Je leest. Het boek luistert. Een bladzijde krult om van plezier.", Z + "voorlezen.1": "Het boek zucht. Er valt een gedroogd bloemetje uit.",
    Z + "voorlezen.2": "Het boek slaat zichzelf open, voor het eerst. Het zweeft. Het wil dat je gaat zitten.",
    # stand-ins for the games, and the net
    Z + "hulp": "\"Dat telt,\" zegt iemand naast je. \"Ik keek net even niet.\"",
    Z + "stand.roetsj": "Je gaat op de vlecht zitten. Je zet af. ROETSJ! Er zit nu een lint in je haar.",
    Z + "stand.appelschot": "Je richt. Je houdt je adem in. Tok. De appel rolt van Broeder Tukje af. \"...zzz... amen...\"",
    Z + "stand.soep": "\"Te heet.\" \"Te koud.\" \"Te weinig wortel.\" \"Te veel wortel.\" \"...ik vond de eerste ook wel goed.\"",
    Z + "stand.ballen": "Vierhonderdtwaalf ballen. Eentje giechelt. Je vangt hem met het schepnet.",
    Z + "stand.koor": "Doe, re, mi, kwaak. Je speelt het liedje na. Er zingt er één vals mee. Dat ben jij. Het klopt.",
    Z + "stand.klein": "Je drinkt. Je krimpt. Je klimt. Je duwt de sleutel van de tafel: kling. Je groeit weer. Je hebt nu één sok te klein.",
    Z + "stand.opschuiven": "\"OPSCHUIVEN!\" Je schuift op. \"OPSCHUIVEN!\" Je schuift op. Je stoel is nat. Iedereen applaudisseert.",
    Z + "stand.linksom": "Linksom. En linksom. En nog eens linksom. De wereld draait nu vanzelf.",
    Z + "stand.spin": "Trap, trap, trap. Het grote wiel zoemt. Er komt een gouden draad uit. Hij kriebelt.",
    Z + "stand.opgelost": "Pietje staat aan de overkant. Hij heeft niemand geslagen. Wel vier handen gegeven.",
    Z + "stand.wolf": "HAAA... HAAA... tsjie. Er waait alleen nog een zakdoek voorbij. Vandaag is hij al moe. Hij gaat zitten, met zijn sjaal.",
    # strips, finds, secrets, letters, the book
    Z + "strook.gevonden": "Een strookje papier! (%s van %s)", Z + "strook.naam": "Een strookje", Z + "strook.gat": "(...hier mist iets...)", Z + "strook.optie": "Lees mijn strookjes voor",
    Z + "strook.mist": "Er missen er nog %s. Ik doe alsof dat spannend is.", Z + "strook.mist.geen": "En dat was het. Ik moet even naar buiten kijken. Er zit inkt in mijn oog.",
    Z + "strook.titel": "Alle 32 strookjes", Z + "strook.onder": "samen een verhaal",
    Z + "strook.alle": "De strookjes ritselen. Ze passen. Iets kleins kruipt uit de vouw, schraapt zijn keel en begint te lezen.", Z + "strook.hint": "Een gouden glinster, en geritsel",
    Z + "vondst.naam": "Je vindt iets", Z + "schat.titel": "Schat gevonden!", Z + "brief.naam": "Een grauwe brief",
    Z + "geheim.doorn": "Doornguhsje", Z + "geheim.doorn.hint": "Zzz", Z + "geheim.ezelsoor": "Het ezelsoor", Z + "geheim.ezelsoor.hint": "Rechtsonder, waar de laatste regel ophoudt",
    Z + "cat.slotregels": "Slotregels", Z + "cat.strookjes": "Verloren slotzinnen", Z + "cat.altijd": "Altijd te doen", Z + "cat.schat": "Schatten", Z + "cat.brieven": "Brieven",
    Z + "baas.wolf": "De Grote Boze Wolf", Z + "kampvuur.0": "Kampvuur van De Boekenlegger", Z + "kampvuur.1": "Kampvuur bij de inktpot", Z + "kampvuur.2": "Het geheime kampvuur",
    Z + "kampvuur.3": "Kampvuur aan het noordlint",
    "vadsrijk.voltooiing.zone.zone9": "Het Opengeslagen Boek",
    "vadsrijk.voltooiing.hint.rijdier.pompoenkoets": "Quest 'De koets is een pompoen' (Het Opengeslagen Boek)",
    "vadsrijk.voltooiing.hint.rijdier.voorleesboek": "Quest 'Een boek wil ook weleens luisteren' (Het Opengeslagen Boek, na alle slotregels)",
    "entity.guhs.vr_z9_verhaalguh": "Iemand uit het boek",
}
OVERIG.update({"vadsrijk.wereld.uitkijk." + k: v for k, v in UITKIJKEN.items()})
OVERIG.update({f"vadsrijk.stadsleven.roddel.z9.{i}": x for i, x in enumerate(RODDEL)})
for _k, (_naam, _waar, _regel, _spel) in SPROOKJES.items():
    OVERIG[Z + "sprookje." + _k], OVERIG[Z + "wijs." + _k], OVERIG[Z + "slotregel." + _k] = _naam, _waar, _regel
for _s, (_naam, _waar, _regel, _spel) in zip(SPELEN, SPROOKJES.values()):
    OVERIG[Z + "spel." + _s] = _spel
for _k, (_n, _h) in TITELS.items():
    OVERIG["gui.guhs.titels.naam." + _k] = _n
    OVERIG["gui.guhs.titels.hint." + _k] = _h


# ---------------------------------------------------------------------------------------------------------------------------
# building
# ---------------------------------------------------------------------------------------------------------------------------
def _java_ids():
    with open(os.path.join(JAVA, "Z9VerhaalPlekken.java"), encoding="utf-8") as f:
        src = f.read()
    uit = {"npc": set(), "poi": set(), "strook": set(), "schat": set(), "brief": set()}
    vondst = {}
    for k, v in re.findall(r'Map\.entry\("([a-z]+):([a-z_0-9:]+)"', src):
        if k == "vondst":
            soort, _, nr = v.rpartition(":")
            vondst.setdefault(soort, []).append(nr)
        else:
            uit[k].add(v)
    uit["poi"] |= set(re.findall(r'"(z9_[a-z0-9_]+)"', re.search(r"WERELD_POI = List\.of\((.*?)\);", src, re.S)[1]))
    uit["vondst"] = vondst
    return uit


def teksten():
    t = dict(OVERIG)
    j = _java_ids()
    assert set(NPCS) == j["npc"], f"NPC ids differ from Z9VerhaalPlekken: {set(NPCS) ^ j['npc']}"
    for id, (naam, regels, waar) in NPCS.items():
        assert len(regels) == 3, id
        t[P + "naam." + id] = naam
        t[P + "plek.npc." + id] = waar
        for i, r in enumerate(regels, 1):
            t[P + f"praat.{id}.{i}"] = r
    for sleutel, d in NA.items():
        assert sleutel in SPROOKJES or sleutel == "alle", sleutel
        for id, l in d.items():
            assert id in NPCS, id
            for i, x in enumerate(l):
                t[Z + f"na.{sleutel}.{id}.{i}"] = x
    assert set(PLEK_POI) == j["poi"], f"POI ids differ from Z9VerhaalPlekken: {set(PLEK_POI) ^ j['poi']}"
    for soort, d in (("poi", PLEK_POI), ("gebied", PLEK_GEBIED), ("kampvuur", PLEK_KAMPVUUR)):
        for id, x in d.items():
            t[P + f"plek.{soort}.{id}"] = x
    for id, (naam, _tex, lore) in QUEST_ITEMS.items():
        t[f"item.guhs.vr_z9_npc_{id}"] = naam
        if lore:
            t[f"item.guhs.vr_z9_npc_{id}.lore"] = lore
    for q in QUESTS:
        s = P + "q." + q["id"]
        t[s + ".titel"], t[s + ".tekst"], t[s + ".bezig"] = q["titel"], q["tekst"], q["bezig"]
        for i, d in enumerate(q["doelen"]):
            t[s + f".doel.{i}"] = d["tekst"]
        for deel in ("aanbod", "klaar"):
            for i, (_w, x) in enumerate(q[deel]):
                t[s + f".{deel}.{i}"] = x
        for npc, regels in q["praat"].items():
            for i, (_w, x) in enumerate(regels):
                t[s + f".praat.{npc}.{i}"] = x
    for id, (titel, onder, regels) in SCENES.items():
        if titel:
            t[Z + f"scene.{id}.titel"], t[Z + f"scene.{id}.onder"] = titel, onder
        for i, r in enumerate(regels):
            t[Z + f"scene.{id}.{i}"] = r
    assert len(STROOKJES) == 32 and j["strook"] == {str(k) for k in range(1, 33)}, "32 strips"
    for k, x in enumerate(STROOKJES, 1):
        t[Z + f"strook.{k}"] = x
    assert set(SCHATTEN) == j["schat"], "treasure ids differ"
    for id, (naam, tekst) in SCHATTEN.items():
        t[Z + "schat." + id], t[Z + "schat.naam." + id] = tekst, naam
    assert set(BRIEVEN) - {"lezer"} == j["brief"], "letter ids differ"
    for id, (naam, blz) in BRIEVEN.items():
        t[Z + "brief.naam." + id] = naam
        for i, x in enumerate(blz):
            t[Z + f"brief.{id}.{i}"] = x
    for id, (naam, tekst) in GEHEIMEN.items():
        t[Z + "geheim." + id], t[Z + "geheim.tekst." + id] = naam, tekst
    assert set(VONDST_TEKST) == set(j["vondst"]), f"find kinds differ: {set(VONDST_TEKST) ^ set(j['vondst'])}"
    for id, x in VONDST_TEKST.items():
        t[Z + "vondst." + id] = x
    for id, l in VONDST_REGEL.items():
        assert len(l) == len(j["vondst"][id]), id
        for i, x in enumerate(l, 1):
            t[Z + f"vondst.{id}.{i}"] = x
    for deel, d in (("tip", TIPS), ("gids", GIDS)):
        for id, (titel, tekst) in d.items():
            t[P + f"{deel}.{id}" + (".tekst" if deel == "gids" else "")] = tekst
            t[P + f"{deel}.{id}.titel"] = titel
    for k, v in t.items():
        assert "%" not in v.replace("%s", ""), f"stray % in {k}"
        assert "—" not in v and "–" not in v, f"dash in {k}"
        if not k.startswith(Z + "scene.ezelsoor."):
            assert not re.search(r"\bvadsig", v, re.I), f"the word under the dog-ear in {k}"
        if not k.startswith(Z + "brief.") and not k.startswith(P + "q.z9_gu2_geven."):
            assert not re.search(r"knip|geknipt|schaar|Keizer\b", v, re.I) or re.search(r"Guheizer", v) and not re.search(r"knip|schaar", v, re.I), f"spoiler in {k}: {v}"
    for id in ("z9_boek", "z9_slotregels", "z9_sprookjes", "z9_koets"):
        assert "Doornguhsje" not in t[P + f"gids.{id}.tekst"], id
    return t


def quests_json():
    j = _java_ids()
    ids = [q["id"] for q in QUESTS]
    assert len(ids) == len(set(ids)) == 32 and all(i.startswith("z9_") for i in ids), len(ids)
    uit = []
    for q in QUESTS:
        assert q["soort"] in ("zij", "rijdier")
        for wie in (q["gever"], q["inleveren"]):
            assert wie in NPCS, f"{q['id']}: unknown NPC {wie}"
        for na in q["na"]:
            assert na in ids or na == "z5_hq10_stormrand", f"{q['id']}: {na}"
        for d in q["doelen"]:
            soort, _, x = d["plek"].partition(":")
            assert soort in ("npc", "poi", "gebied"), f"{q['id']}: objective without a plek: {d['tekst']}"
            assert x in {"npc": set(NPCS), "poi": j["poi"], "gebied": set(PLEK_GEBIED)}[soort], f"{q['id']}: unknown plek {d['plek']}"
            if d["doel"].startswith("poi:"):
                assert d["doel"][4:] in j["poi"], f"{q['id']}: unknown poi {d['doel']}"
            if d["soort"] == "praat":
                assert d["doel"] in NPCS, f"{q['id']}: unknown NPC {d['doel']}"
                assert d["doel"] in q["praat"] or d["doel"] == q["inleveren"], f"{q['id']}: no lines for {d['doel']}"
            if d["doel"].startswith("teller:"):
                assert d["n"] == len(j["vondst"][d["doel"][7:]]), f"{q['id']}: {d['doel']}"
            if d["soort"] == "opvrolijk":
                assert d["plek"].startswith("gebied:"), f"{q['id']}: a hunt without an area"
            if d["soort"] == "verzamel":
                assert d["doel"].startswith("guhs:vr_z9_npc_") and d["doel"][15:] in QUEST_ITEMS, f"{q['id']}: {d['doel']}"
            assert d["soort"] not in ("level", "hoofd")
        for groep in (q["aanbod"], q["klaar"], *q["praat"].values()):
            assert groep, q["id"]
            for wie, _x in groep:
                assert wie in ("npc", "jij", "verteller") or wie in NPCS, f"{q['id']}: unknown speaker {wie}"
        for npc in q["praat"]:
            assert npc in NPCS and any(d["soort"] == "praat" and d["doel"] == npc for d in q["doelen"]), f"{q['id']}: {npc}"
        uit.append(dict(id=q["id"], soort=q["soort"], gever=q["gever"], inleveren=q["inleveren"], lv=q["lv"], na=q["na"],
                        doelen=[dict(soort=d["soort"], doel=d["doel"], n=d["n"], bron=d["bron"], kans=d["kans"], plek=d["plek"]) for d in q["doelen"]],
                        beloning=q["beloning"], aanbod=[w for w, _x in q["aanbod"]], klaar=[w for w, _x in q["klaar"]],
                        praat={npc: [w for w, _x in r] for npc, r in q["praat"].items()}, actie_aanname=q["actie_aanname"], actie_klaar=q["actie_klaar"],
                        start_items=q["start_items"], auto=q["auto"]))
    assert sum(q["beloning"]["xp"] for q in QUESTS) == 81600
    assert len(LAATSTE) == 13 and all(f"z9_slot:{s}" in next(q for q in QUESTS if q["id"] == l)["actie_klaar"] for s, l in zip(SPROOKJES, LAATSTE))
    return {"_": "generated by tools/features/vadsrijk_z9verhaal.py; do not edit", "quests": uit}


def advancements():
    namen = ([f"vr_{q['id']}" for q in QUESTS] + [f"vr_z9_slot_{s}" for s in SPROOKJES] + [f"vr_z9_schat_{s}" for s in SCHATTEN] + [f"vr_z9_brief_{b}" for b in BRIEVEN]
             + [f"vr_{g}" for g in GEHEIMEN] + ["vr_z9_doorn", "vr_z9_ezelsoor", "vr_z9_uitkijken_alle", "vr_z9_strookjes_alle"])
    return {f"advancement/quest/{n}.json": {"criteria": {"done": {"trigger": "minecraft:impossible"}}} for n in namen}


def _assets(w, a):
    for id, (_naam, tex, _lore) in QUEST_ITEMS.items():
        w(os.path.join(a, "items", f"vr_z9_npc_{id}.json"), {"model": {"type": "minecraft:model", "model": f"guhs:item/vr_z9_npc_{id}"}})
        w(os.path.join(a, "models", "item", f"vr_z9_npc_{id}.json"), {"parent": "minecraft:item/generated", "textures": {"layer0": tex}})


def build(h):
    h.w(f"{h.D}/vadsrijk/npc/quests_z9.json", quests_json())
    for pad, obj in advancements().items():
        h.w(f"{h.D}/{pad}", obj)
    _assets(h.w, h.A)
    for k, nl in teksten().items():
        h.lang(k, nl, nl)


def _schrijf(pad, obj):
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    with open(pad, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")


_EIGEN = set(NPCS) | {q["id"] for q in QUESTS} | set(PLEK_POI) | set(PLEK_GEBIED) | set(GIDS) | set(TIPS)


def _mijn(k):
    """The lang keys this generator owns (a standalone run drops the ones it no longer writes)."""
    if k.startswith(Z) or k.startswith("item.guhs.vr_z9_npc_") or k.startswith("vadsrijk.wereld.uitkijk.z9_") or k.startswith("vadsrijk.stadsleven.roddel.z9."):
        return True
    m = re.search(r"\.(z9_[a-z0-9_]+?)(?:\.|$)", k) if k.startswith(P) else None
    return m is not None and m[1] in _EIGEN


def _direct():
    a = os.path.join("src", "main", "resources")
    d = os.path.join(a, "data", "guhs")
    _schrijf(os.path.join(d, "vadsrijk", "npc", "quests_z9.json"), quests_json())
    for pad, obj in advancements().items():
        _schrijf(os.path.join(d, *pad.split("/")), obj)
    _assets(_schrijf, os.path.join(a, "assets", "guhs"))
    t = teksten()
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(a, "assets", "guhs", "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            data = json.load(f)
        for k in [k for k in data if _mijn(k) and k not in t]:
            del data[k]
        for k, v in t.items():
            data[k] = v
        _schrijf(p, data)
    print(f"vadsrijk_z9verhaal: {len(QUESTS)} quests, {len(NPCS)} NPCs, {len(t)} texts, xp {sum(q['beloning']['xp'] for q in QUESTS)}")


if __name__ == "__main__":
    _direct()
