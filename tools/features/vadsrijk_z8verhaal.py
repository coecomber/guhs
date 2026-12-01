"""
Zone 8 Het Ridderrijk "Het Eeuwige Toernooi", slice verhaal (120-z8-verhaal; Java: feature/vadsrijk/zone8/verhaal; design:
guhs1100-avontuur/zone8/VERHAAL.md). Same quest system as zones 1-7:
  - the people: tools/vadsrijk/zone8/verhaal8_npcs.py (names, idle lines, where; lines for after the reveal and after the raid);
  - the 43 quests: tools/vadsrijk/zone8/verhaal8_quests.py -> data/guhs/vadsrijk/npc/quests_z8.json (Quests.BESTAND_Z8);
  - here: the places' "where" texts, quest items, scene texts (the beweging slice plays them by key), the six Grauwe brieven, secrets,
    the Gids, the little things of the eight outposts, greetings, titles, the Verkenningsboek rows, advancements.
Own texts "vadsrijk.z8verhaal.*"; NPCs and quests follow zone 7 ("vadsrijk.npc.*"). Dutch; en_us gets the same Dutch.
SPOILER RULE (contract test geenSpoiler): only keys with z8verhaal.na. / z8verhaal.scene. / onthuld / z8raid may say who the Das is.

Standalone (from the project root): python tools/features/vadsrijk_z8verhaal.py
"""
import json
import os
import re
import sys

_HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(_HIER, "..", "vadsrijk", "zone8"))
from verhaal8_npcs import NA, NA_RAID, NPCS  # noqa: E402
from verhaal8_quests import HQ, QUESTS  # noqa: E402

P = "vadsrijk.npc."
Z = "vadsrijk.z8verhaal."
JAVA = os.path.join("src", "main", "java", "nl", "juiced", "guhs", "feature", "vadsrijk", "zone8", "verhaal")

# ---------------------------------------------------------------------------------------------------------------------------
# Where (vadsrijk.npc.plek.<kind>.<id>)
# ---------------------------------------------------------------------------------------------------------------------------
PLEK_POI = {
    "z8_poortboog": "bij de poortboog aan de Saffraanweg, aan de westrand van het Hertenbos",
    "z8_weegschaal": "bij de weegschaal onder de poortboog aan de Saffraanweg",
    "z8_driesprong": "in De Driesprong, ten zuiden van Het Grote Toernooiveld",
    "z8_kampvuur_driesprong": "op het plein van De Driesprong",
    "z8_scorebord": "onder het scorebord, aan de noordkant van de reuzentaart op Het Grote Toernooiveld",
    "z8_taart_midden": "bij de reuzentaart midden op Het Grote Toernooiveld",
    "z8_das_arena": "bij de zwart-witte arena, zuidoost van de reuzentaart",
    "z8_lijst": "bij de steekspelbaan in de grote arena van de Beer, zuidwest van de reuzentaart",
    "z8_schietbaan": "in de arena van de Hert, noordwest van de reuzentaart",
    "z8_zeephelling": "bij de zeepkisttoren, ten noorden van de reuzentaart",
    "z8_zeepkist_start": "boven op de zeepkisttoren",
    "z8_finish": "bij de finishboog van de houten achtbaan, aan de oostkant van het veld",
    "z8_veld": "op Het Grote Toernooiveld",
    "z8_tolbrug": "op de tolbrug over de Zijdebeek, ten oosten van het veld",
    "z8_kroonruine": "bij De Kroonruïne, ten oosten van De Driesprong",
    "z8_ronde_tafel": "bij de Ronde Tafel, onder De Kroonruïne",
    "z8_stilleboom": "bij de Stille Boom in Het Gewei",
    "z8_hert_poort": "bij de poort van Het Gewei, de hertenburcht in het westen",
    "z8_hert_schietvloer": "op de platforms in het gewei van Het Gewei",
    "z8_hert_zaal": "in de geweizaal, hoog in Het Gewei",
    "z8_hert_top": "op de hoogste geweitop van Het Gewei",
    "z8_vliegbaan_1": "bij de vliegbaan van geweitop naar geweitop, hoog in Het Gewei",
    "z8_vliegbaan_2": "bij de glijbaan langs de linkerwang van Het Gewei",
    "z8_vliegbaan_3": "bij de glijbaan langs de rechterwang van Het Gewei",
    "z8_lange_baan": "bij het begin van de Lange Baan, boven in Het Gewei",
    "z8_lange_baan_eind": "aan het eind van de Lange Baan, bij het toernooiveld",
    "z8_steiger": "op de steiger bij de zuidbrug van de Zwanenburcht",
    "z8_schrijftafel": "bij de schrijftafel in de zwanenzaal",
    "z8_zwaan_zaal": "in de zwanenzaal van de Zwanenburcht",
    "z8_zwaan_oever": "op de zuidoever van het zwanenmeer, bij de brug naar het slot",
    "z8_zwaan_brug": "op de zuidbrug van de Zwanenburcht",
    "z8_hals": "op de lichtkroon, hoog in de hals van de Zwanenburcht",
    "z8_tuin_1": "op het meer rond de Zwanenburcht (vaar mee met een tuinzwaan)",
    "z8_tuin_4": "op het meer rond de Zwanenburcht, bij de laatste tuinzwaan",
    "z8_zwaan_rond": "op het zwanenmeer, halverwege het rondje",
    "z8_riviermond": "waar de Zijdebeek in zee stroomt, in het zuiden",
    "z8_kettingbrug": "midden op de kettingbrug boven de havenmond van De Berenkuil",
    "z8_keuken": "in de burchtkeuken op het middelste terras van De Berenkuil",
    "z8_beer_poort": "bij de landpoort van De Berenkuil, in het zuidwesten",
    "z8_beer_zaal": "in de donjon met de berenkop, boven in De Berenkuil",
    "z8_katrol_1": "bij de katrollen op de terrassen van De Berenkuil",
    "z8_katrol_2": "op de terrassen van De Berenkuil",
    "z8_katrol_3": "bij de katrol op het bovenste terras van De Berenkuil",
    "z8_haven": "op de steigers in de haven van De Berenkuil",
    "z8_vuurtoren": "bij de reuzenbeer-vuurtoren in de haven van De Berenkuil",
    "z8_bastion_o": "op het oostbastion van De Berenkuil",
    "z8_strand": "op het strand ten oosten van De Berenkuil",
    "z8_akkers": "op de akkers van het Ridderrijk, ten zuidwesten van het toernooiveld",
    "z8_akker_2": "op de akkers van het Ridderrijk",
    "z8_stal": "bij de stal in De Driesprong",
    "z8_smidse": "bij de smidse in De Driesprong",
    "z8_atelier": "in het schildenatelier in De Driesprong",
    "z8_zwaard": "bij het Zwaard in de Steen, ten noorden van het toernooiveld",
    "z8_zwaard_trek": "boven op de steen, bij het gevest van het zwaard",
    "z8_brood_proef": "onderaan de steen",
    "z8_thee_schenk": "onderaan de steen",
    "z8_paard_gerust": "in de stal van De Driesprong",
    "z8_pension": "bij Drakenpension Bij Tante Schubje, in het noorden",
    "z8_das_poort": "bij de poort van de Dassenburcht, in het oosten",
    "z8_das_tuin": "in de vierkante tuin bij de Dassenburcht",
    "z8_das_thee": "in het theezaaltje van de Dassenburcht",
    "z8_das_achter": "achter de Dassenburcht",
    "z8_modder_1": "bij de modderplas aan de tolbrug",
    "z8_modder_2": "bij de modderplas in Het Jachtbos",
    "z8_modder_3": "bij de modderplas achter de Dassenburcht",
    "z8_valkenklif": "op de Valkenklif, het uitkijkpunt in het noorden",
    "z8_jachtbos": "in Het Jachtbos, ten zuiden van De Kroonheuvel",
    "z8_jachtbos_mand": "ergens in Het Jachtbos, in het zuidoosten ervan",
    "z8_reus": "op de kale heuvel in het noorden, bij het grote roestige standbeeld",
    "z8_grensheuvel": "op de Grensheuvel in het noordoosten",
    "z8_mol_deur": "bij het heuveltje met de vijf molshopen, ten noordwesten van het toernooiveld",
    "z8_mol_zaal": "in de ridderzaal onder het heuveltje met de molshopen",
    "z8_mol_boven": "op de steekspelbaan in de arena van de Beer",
    "z8_mol_stamp_1": "tussen het heuveltje met de molshopen en het toernooiveld",
    "z8_mol_stamp_2": "tussen het heuveltje met de molshopen en het toernooiveld, halverwege",
    "z8_mol_stamp_3": "tussen het heuveltje met de molshopen en het toernooiveld, bijna bij de tribune",
    "z8_post_boomhut_top": "boven in De Boomhut",
    "z8_opstelplaats": "op De Opstelplaats, bij de Dassenburcht",
    "z8_brie_tafel": "onder het scorebord, naast Uilke",
    "z8_nl_tapijtrust": "op Karavaanhof De Blikken Bultguh, aan de Saffraanweg",
    "z8_nl_schildknaap": "op de heide langs de Saffraanweg, voor de poortboog",
    "z8_vaandel_hert_1": "in de burchtzalen van Het Gewei, de Zwanenburcht en De Berenkuil",
    "z8_vaandel_zwaan_1": "in de Zwanenburcht", "z8_vaandel_beer_1": "in De Berenkuil",
    "z8_kom_1": "achter de tent van de Das op het toernooiveld", "z8_kom_2": "onder de tolbrug", "z8_kom_3": "bij de was van de Dassenburcht",
    "z8_tak_1": "bij de eerste lage tak, onder de Valkenklif", "z8_tak_2": "bij de tweede lage tak, onder de Valkenklif",
    "z8_tak_3": "bij de derde lage tak, onder de Valkenklif",
    "z8_streep": "op de witte streep bij Het Schildwachthuisje",
    "z8_nl_vuur": "bij het kampvuur van Karavaanhof De Blikken Bultguh",
    "z8_draak": "in de wei ten zuidwesten van Drakenpension Bij Tante Schubje",
    "z8_lepel": "bij de lepel van De Honingschuur",
    "z8_jacht_bos": "in het Hertenbos, buiten de palissade van Het Gewei",
    "z8_jacht_helling": "op de helling ten noorden van de landpoort van De Berenkuil",
    "z8_jacht_das": "in het Dassenland, voorbij de tolbrug",
}
PLEK_GEBIED = {
    "z8_hertenbos": "in het Hertenbos, buiten de palissade van Het Gewei",
    "z8_velden": "op de helling ten noorden van De Berenkuil en langs de akkers",
    "z8_kust": "langs het strand ten oosten van De Berenkuil",
    "z8_dassenland": "in het Dassenland, van de tolbrug tot de Dassenburcht",
    "z8_driesprong": "in De Driesprong",
    "z8_toernooiveld": "op Het Grote Toernooiveld",
    "z8_hertenburcht": "in Het Gewei, de hertenburcht in het westen",
    "z8_zwanenburcht": "in de Zwanenburcht, in het noordoosten",
    "z8_berenburcht": "in De Berenkuil, in het zuidwesten",
    "z8_dassenburcht": "bij de Dassenburcht, in het oosten",
    "z8_jachtbos": "in Het Jachtbos",
    "z8_kroonheuvel": "op De Kroonheuvel",
    "z8_rijk": "in Het Ridderrijk",
}
PLEK_KAMPVUUR = {
    "z8_driesprong": "op het plein van De Driesprong", "z8_hertenburcht": "in Het Gewei", "z8_zwanenburcht": "op de oever bij de Zwanenburcht",
    "z8_berenburcht": "boven in De Berenkuil", "z8_dassenland": "op de Grensheuvel",
}
UITKIJKEN = {"z8_valkenklif": "De Valkenklif", "z8_post_boomhut_top": "De Boomhut van Blaadje", "z8_hert_top": "De hoogste geweitop", "z8_hals": "De lichtkroon",
             "z8_bastion_o": "Het oostbastion"}

# ---------------------------------------------------------------------------------------------------------------------------
# Quest items and keepsakes (Z8VerhaalRegistry.QUEST_ITEMS): name, vanilla texture, lore ("" = none)
# ---------------------------------------------------------------------------------------------------------------------------
QUEST_ITEMS = {
    "haver": ("Bosje feesthaver", "minecraft:item/wheat", ""),
    "ui": ("Reuzenui", "minecraft:item/beetroot", "Huilen mag."),
    "taaie_bast": ("Taaie bast", "minecraft:item/leather", "Rekt mee. Net als de boom, na het eten."),
    "vlas": ("Bosje vlas", "minecraft:item/string", ""),
    "zadelriem": ("Ruime zadelriem", "minecraft:item/lead", "Twintig gaatjes. Eén voor elke maaltijd."),
    "taart": ("Welkomsttaart", "minecraft:item/cake", "Nog warm. Voor de buren."),
    "kom_soep": ("Kom soep van Tante Bouillon", "minecraft:item/mushroom_stew", "Zet neer, kijk weg, loop door."),
    "tapijt": ("Opgerold tapijt", "minecraft:item/rabbit_hide", "Ruilwaar. Vliegt niet. Het ligt."),
    "grauwe_brief": ("Grauwe brief", "minecraft:item/paper", "Koud. Je vingers krijgen kippenvel."),
    # keepsakes (sier)
    "broodmes": ("Broodmes van Guhrthur", "minecraft:item/iron_sword", "Wie mij trekt, is de ware... Snijder van het Ontbijt."),
    "ruim_zadel": ("Dappers ruime zadel", "minecraft:item/saddle", "Past. Nu nog wel."),
    "sierkabel": ("Stukje Lange Baan", "minecraft:item/lead", "Gesmeerd met gegil."),
    "das_strak": ("Sierset Das-strak", "minecraft:item/white_banner", "Twee zwart-witte vaandels en een vogel op een stokje. Kaarsrecht. Ook zonder wind. Eng."),
    "valkenhandschoen": ("Valkenhandschoen", "minecraft:item/leather", "Van Duikje. Met afdruk van een boterham."),
    "oliekannetje": ("Oliekannetje", "minecraft:item/bucket", "OOOH. DAT. KON. IK. EERST. NIET."),
    "posttas": ("Posttas van Hinkepoot", "minecraft:item/bundle", "Er zit nog één kaartje in. Onder de grond, rechtdoor."),
    "soepkom": ("Afgewassen soepkom", "minecraft:item/bowl", "AFGEWASSEN! Dat is een logé."),
    "sierhelm": ("Helm van Ruiltje", "minecraft:item/iron_helmet", "Een pan met een mening."),
    "bonnenrol": ("Bonnenrol", "minecraft:item/paper", "Tien bonnetjes. Alle tien voor nul. Alle tien uitstekend."),
    "molhelm": ("Molhelm", "minecraft:item/leather_helmet", "Met lampje. Je kijkt vanzelf rechtdoor."),
    "molshoop": ("Molshoop met vlaggetje", "minecraft:item/brown_dye", "Het vlaggetje is zo groot als een hand."),
    "broodding": ("Dingetje uit het brood", "minecraft:item/stick", "Zat in een brood van driehonderd jaar oud."),
    "boterham": ("Boterham met legende", "minecraft:item/bread", "Afgesneden met het Broodmes van Koning Guhrthur."),
    "hapje": ("Hapje uit het mandje", "minecraft:item/cookie", "Uit De Berenwacht. Alles rustig."),
}

# ---------------------------------------------------------------------------------------------------------------------------
# Secrets, finds, letters
# ---------------------------------------------------------------------------------------------------------------------------
KNUFFELS = {"knuffel_1": "Pluimhelmpje", "knuffel_2": "Broodbeertje", "knuffel_3": "Roestmuisje", "knuffel_4": "Zwaantje Zeeziek",
            "knuffel_5": "Knabbelbekertje", "knuffel_6": "Wieltje Acht", "knuffel_7": "Schaapje Bets", "knuffel_8": "Blikken Katje"}
SCHATTEN = {
    "vuurtoren": ("In de kroon van de vuurtoren", "Voor wie het licht aan liet."),
    "tribune": ("Onder de tribune", "Drie eeuwen aan gevallen knabbels. Verzameld. Gesorteerd."),
    "zwaan": ("Onder de staart van de zwaan", "Wie hier komt te kijken, die kijkt goed, mijn vriend.\nIk lag hier te wachten. Je hebt me verdiend."),
}
# the letters "Uit Nooitgenoeg": id -> (name, pages before the reveal (None = cannot be found yet), pages after it)
BRIEVEN = {
    "hobby": ("Uit het vogelhuisje", [
        "In het vogelhuisje zit geen vogel, maar een koude envelop.",
        "\"Aan de L... (de rest is weggepikt).\nU bent daar nu een jaar. Een rijk. Veroveren. Is geen hobby.\"",
        "Eronder, met potlood: \"Beste Keizer. Het gaat heel goed. Ik heb vandaag weer gewonnen. Met boogschieten.\""], [
        "In het vogelhuisje zit geen vogel, maar een koude envelop.",
        "\"Aan de Lange Vinger. U bent daar nu een jaar. Een rijk. Veroveren. Is geen hobby.\"",
        "Eronder, met potlood: \"Beste Keizer. Het gaat heel goed. Ik heb vandaag weer gewonnen. Met boogschieten.\""]),
    "verslag": ("Uit de holle boom", [
        "In een holle boom zit een verfrommeld vel. Een kladversie.",
        "\"Verslag, dag 212. Vandaag een stad veroverd.\" (doorgestreept: een dorp. Doorgestreept: een tent.)",
        "\"Vandaag een tent veroverd. Er zat niemand in. Er stond wel taart. Wij hebben de taart gespaard.\""], None),
    "bestelling": ("Onder de tolbrug", [
        "Onder de planken van de tolbrug zit een koude envelop.",
        "\"Bestelbon. 4000 medailles, grauw, maat groot. Op de achterkant: NOG EENTJE. Wie ze draagt, levert vanzelf. De opbrengst gaat naar het "
        "oosten. Retour: nooit.\"",
        "In de kantlijn, klein: \"Ik heb er één voor mezelf gehouden. Voor als ik jarig ben.\" (de letter eronder is een vlek)"], [
        "Onder de planken van de tolbrug zit een koude envelop.",
        "\"Bestelbon. 4000 medailles, grauw, maat groot. Op de achterkant: NOG EENTJE. Wie ze draagt, levert vanzelf. De opbrengst gaat naar het "
        "oosten. Retour: nooit.\"",
        "In de kantlijn, klein: \"Ik heb er één voor mezelf gehouden. Voor als ik jarig ben. B.\""]),
    "duim": ("Van de Grensheuvel", None, [
        "De envelop is zo plat als papier. De steen ook. Alles eromheen ook.",
        "\"Brie. Tienduizend soldaten. Eten veel. Ik zie. Geen. Rook. Van. Keukens.\"",
        "\"Ik kom. Eens. Kijken. Als ik. Klaar ben. Met de bergen. D.\""]),
    "bluf": ("Van Brie's poetstafel", None, [
        "De klad van de brief aan de Keizer. Er is veel doorgestreept.",
        "\"Ik heb (doorgestreept: verloren) gewonnen. Het was (doorgestreept: fijn) zwaar. Ze waren heel (doorgestreept: lief) talrijk.\"",
        "\"Ik (doorgestreept: wil nooit meer weg) houd het hier bezet.\""]),
    "goed": ("Van Postguh Hinkepoot", None, [
        "Eén vel. Eén woord. Grauwe inkt.",
        "\"Goed.\"",
        "Brie: \"Hij heeft nog nooit 'goed' geschreven. Aan niemand.\" Hij vouwt hem dubbel, en legt hem onder de tafelpoot. \"Zo. Nu wiebelt hij niet meer.\""]),
}
VONDST_TEKST = {
    "z8_dichtregels": "Een dichtregel! (%s/%s)", "z8_theebloem": "Een theebloem! (%s/%s)", "z8_eikelknabbel": "Een voorraad eikelknabbels! (%s/%s)",
    "z8_zwanenveer": "Een slagpen! (%s/%s)", "z8_das_raar": "Iets raars! (%s/%s)", "z8_molvlag": "Een vlaggetje van één centimeter! (%s/%s)",
    "z8_haver": "Een bosje feesthaver! (%s/%s)", "z8_sporen": "Een spoor! (%s/%s)", "z8_onderdelen": "Een onderdeel! (%s/%s)",
    "z8_gasten": "Een drakengast vertelt iets. (%s/%s)", "z8_schaapjes": "Een schaapje! Het loopt vanzelf naar huis. (%s/%s)",
}
# what a find says (kind -> n -> text; speaker: the narrator, or a name)
VONDST_REGEL = {
    "z8_dichtregels": ["\"Een zwaan is wit, een zwaan is zacht,\"", "\"zij zweeft door de lucht bij dag en bij nacht.\"", "\"Wat is het geheim van haar sierlijke kracht?\"",
                       "\"Zij at gisteravond voor ...\""],
    "z8_das_raar": ["Een vogeltje. Op een stokje. Het fluit als je in zijn buik knijpt.",
                    "De muur heeft een rok aan. Gestreept. Hij hangt net boven het gras. Je voelt tocht. En olie.",
                    "Een ronde bult met geraniums erop. Je klopt. De bult zegt: bonk. Op de bult staat: GERANIUM, LINKSVOOR.",
                    "Aan de achterkant is de verf op. Er staat een bordje bij: HIER KIJKT NIEMAND. Twee sporen lopen weg in het gras. Er ligt een grasmat op, met punaises.",
                    "Een boekje: 'Lui zijn in tien stappen. Stap 1: kijk of niemand kijkt.'"],
    "z8_molvlag": ["Een vlaggetje tussen de sla. Eronder een briefje: 'Gewonnen. Denk ik. Jaar 112.'", "Een vlaggetje onder de bank. 'Veel voeten gezien. Geen tegenstander. Jaar 301.'",
                   "Een vlaggetje in het zeepbakje. 'Verkeerde zaal. Mevrouw was aardig. Jaar 208.'"],
    "z8_sporen": ["Een rood sjaaltje. Het ruikt naar dutje.", "Een halve boterham. De andere helft is op. Zorgvuldig.", "Een laars. Hij snurkt niet. Maar iets in de buurt wel."],
    "z8_onderdelen": ["Een wiel.", "Een wiel.", "Een ander wiel.", "Een toeter! TOET! (Er vliegt een eend op.)"],
    "z8_gasten": ["Kooltje: 'Gloei? Die slaapt slecht. Ik ook. Het is hier zo donker als ik mijn ogen dichtdoe.'",
                  "Oma Rook: 'Hij telde hardop, de lieverd. Bij vier raakte hij altijd de tel kwijt. Er liep er één weg.'",
                  "Grote Kees: 'Hij miste thuis. In de bergen is het zo stil, sinds kort. Hij vroeg of ik dat ook hoorde.'"],
}

# ---------------------------------------------------------------------------------------------------------------------------
# Scenes: id -> (title, subtitle, [lines]) (VERHAAL 3, 4, 5.1, 9b): the texts of our FALLBACK (vadsrijk.z8verhaal.na.scene.*); the real
# scenes and their texts (vadsrijk.z8verhaal.scene.*) are the beweging slice's
# ---------------------------------------------------------------------------------------------------------------------------
SCENES = {
    "poort": ("Het Ridderrijk", "Welkom, mits u niet mager bent", [
        "Boven de boog wapperen vaandels: een hert, een zwaan, een beer. En een das. Die laatste hangt kaarsrecht, ook als het niet waait.",
        "Poortwachter Dubbelkin wijst op een grote weegschaal. \"Ga maar zitten. Niet bang zijn. Hoe zwaarder, hoe welkomer.\"",
        "De wijzer kruipt omhoog. MAGER... BIJNA... GAAT WEL... ding! GEZELLIG.",
        "\"Gezellig! Ga gauw door. En neem een broodje voor onderweg, anders ben je straks weer 'gaat wel'.\""]),
    "vier_tenten": ("Het Grote Toernooiveld", "drie ordes willen jou", [
        "Je zet één stap op het gras. Drie tentflappen vliegen tegelijk open.",
        "Bolle Bram: \"EEN RIDDER! Bij mij! Er is SOEP! Kom hier, dan krijg je een omhelzing!\" KRAK. \"Dat was mijn tafel maar.\"",
        "Odette: \"Wie kiest voor de Zwaan, die laat ik niet staan. Wij wonen in een dier, met uitzicht en met zwier.\"",
        "Achter een boompje fluistert iemand. Het boompje fluistert terug. Jonker Twijg: \"Heer Loof zegt... eh... 'hoi'. Dat is heel veel, voor hem.\"",
        "Dan kijken ze elkaar aan. \"Neem jij hem maar,\" zegt Bram. \"Nee, u,\" zegt Odette. \"...jij,\" zegt het boompje. Dat duurt wel even.",
        "De vierde tent gaat precies om twaalf uur open. Trompetje: \"En daar is... een stapel katten in een blikje!\" Iedereen lacht. \"Ach Trompetje. Weer mis.\""]),
    "burcht_schuift": ("De Dassenburcht", "vandaag iets dichterbij", [
        "Het is stil. De vlaggen hangen recht. Een Das-knecht kijkt links. Een Das-knecht kijkt rechts. Dan fluit hij. De gestreepte rok van de burcht gaat een "
        "heel klein stukje omhoog.",
        "Piep. Piep. Piep. De hele burcht schuift zeven stappen naar voren. De tuin schuift mee. De vogeltjes ook: die zitten op stokjes.",
        "Een tuinman rent erachteraan en legt een grasmat over de bandensporen. Hij veegt zijn voorhoofd af en begint te fluiten. Vals.",
        "Ergens achter je zegt Meetlint: \"Tweehonderdvijf... nee... honderdachtennegentig! Zie je wel! HET KRIMPT!\""]),
    "finale": ("De finale", "wie kan het hardst?", [
        "Trompetje: \"TETTERETET! Links: een kruiwagen met drie vlaggen! Rechts: een stapel katten in een blikje!\" Iedereen lacht. Vier arena's vol. Zelfs de "
        "taart lijkt te kijken.",
        "Eerste rit. De lansen raken elkaar. Tik. De Minnestreel staat op. (pling) \"Die vocht met een leger van lepels, zo hoog als een huis!\"",
        "Het publiek juicht. Brie stopt zijn paard. Daar kan hij niet tegen. \"Lepels? Ik versloeg eens een leger van VORKEN. Geblinddoekt.\" Hij friemelt aan een "
        "medaille. Zijn borst zwelt. Krak.",
        "Tweede rit. \"Die zweeg er zo hard dat het bos ervan boog!\" Brie: \"Ik zweeg eens zo hard dat een VULKAAN zijn excuses aanbood!\" Zijn borst is nu zo rond "
        "als een duif op zondag. Krak, krak.",
        "Derde rit. \"Die trok een gedicht uit de bek van een leeuw!\" Brie: \"Ik... ik versloeg EEN LEGER VAN TIENDUIZEND! HELEMAAL ALLEEN! MET MIJN PINK!\" Hij "
        "friemelt met twee pootjes tegelijk. Zijn borst duwt, zijn hals duwt, zijn helm piept.",
        "Jij zegt niets. Jij biedt hem een knabbel aan. Dat is te veel. POP!"]),
    "onthulling": ("POP!", "de helm vliegt eraf", [
        "De helm schiet omhoog. Hoger dan de zeepkisttoren. Hij draait, glimt, en landt op het scorebord. Bonk. Uilke: \"Punt voor...\" Hij zet zijn bril op. "
        "\"...een kat?\"",
        "Daar staat een grauwe Mika met een witte snor, een steek met een punt kaas erop, en een borst zo bol als een ballon. Die loopt langzaam leeg. Pfffffff. "
        "Om hem heen veertig harnassen. Uit veertig helmen steken oortjes.",
        "Het hele veld is stil. Dan zegt Trompetje heel zacht: \"Een stapel katten in een blikje. Ik had het goed.\" Hij moet even gaan zitten.",
        "Brie kijkt rond. Hij friemelt. \"Dit... was... precies... het PLAN! Ik ben Generaal Brie van Bluf! De Lange Vinger van de Keizer! Jullie zijn... eh... "
        "omsingeld!\"",
        "Van kniehoogte klinkt gebrul. Het is Sergeant Streng, plat op zijn buik, met een lijstje: \"GENERAAL! WIJ ZIJN MET EENENVEERTIG, GENERAAL!\" \"Zeg dat niet "
        "zo HARD, Streng.\" \"IK KAN NIET ZACHTER, GENERAAL!\""]),
    "wielen": ("De Rijdende Burcht", "de nieuwe buren vertrekken", [
        "\"AAN DE WIELEN!\" De grasmatten rollen op. De geraniums vallen om. De gestreepte rok vliegt omhoog. Onder de burcht: acht wielen, zo hoog als huizen. De "
        "mooie gevel wappert. Het is hout. Nat hout.",
        "De hele Etagetaart dendert op het veld af. De tribunes gillen. Bolle Bram gaat er met gespreide armen voor staan: \"KOM DAN! HIER! OMHELZING!\"",
        "Piiiiep. De burcht stopt. Uit het onderste raampje brult Streng: \"GENERAAL! DE HANDREM ZIT ER NOG OP! EN UW MEDAILLES LIGGEN NOG IN DE WAS!\"",
        "Piep. Piep. Piep. De burcht rijdt achteruit, netjes terug naar zijn heuvel. \"WIJ KOMEN TERUG!\" roept Brie. \"DONDERDAG! OF EERDER!\""]),
    "tafel": ("De Ronde Tafel", "wie zit het eerst?", [
        "Drie stoelen aan de tafel. Drie leiders in de deur. \"Na u.\" \"Na u.\" \"...na u.\"",
        "Jij gaat zitten. Zomaar. In het midden van de legende klinkt een krak. Je stoel is driehonderd jaar oud.",
        "\"Kijk,\" zegt Het Lege Harnas. \"Een ridder van alle drie. Dan is er geen eerste. Dan is er maar één.\"",
        "Ze gaan zitten. Alle drie. Tegelijk. Bram huilt. Odette rijmt niet. Loof praat. Tegen mensen.",
        "Loof: \"We hebben boogschutters. Zij heeft zwanen. Hij heeft... armen. Als we het SAMEN doen, houden we die wielen tegen.\"",
        "De knabbel ligt in het midden. Iedereen kijkt ernaar. \"Straks,\" zegt Bram. \"Als het klaar is. Dan mag jij hem.\" \"Nee, jij.\" \"Nee, jij.\" Het Lege Harnas "
        "zucht tevreden."]),
    "broodmes": ("Sjlup.", "het zwaard van Guhrthur", [
        "Het zwaard glijdt eruit. Het glimt. Het heeft een geribbeld randje.",
        "Stilte. Dan zegt iemand achter in de rij: \"Dat is een broodmes.\"",
        "Korstje leest de inscriptie: \"Wie mij trekt, is de ware... Snijder van het Ontbijt.\" Hij knielt. De hele rij knielt. Iemand heeft boter bij zich."]),
    "mol_boven": ("De Orde van de Mol", "op de goede plek", [
        "Midden op de steekspelbaan komt een molshoop omhoog. Dan een vlaggetje. Dan Graaf Graaf, met zijn ogen dicht en zijn lans klaar.",
        "De hele tribune valt stil. Dan begint Supporter Juich. Dan iedereen.",
        "Graaf Graaf doet één oog open. \"Er is... PUBLIEK,\" zegt hij. En hij gaat zitten, want zijn benen doen het even niet meer.",
        "Trompetje: \"TETTERETET! Dames en heren! Een... een...\" Hij kijkt heel lang. \"...een MOL!\" Hij had het goed. Hij merkt het zelf niet."]),
    "medaille": ("De eerste echte medaille", "Voor het Eerlijk Toegeven", [
        "De burcht staat stil, midden op het toernooiveld. Op de rand zit een leeggelopen generaal, zonder helm, zonder medailles, zonder borst.",
        "\"Straf?\" vraagt hij. \"Ik kan goed straf. Ik heb het geoefend.\"",
        "Bram, Odette en Loof overleggen. Dat duurt lang, want niemand wil als eerste praten. Dan doet Loof het.",
        "Loof hangt iets om zijn nek. Een rondje koek aan een touwtje. Er staat op: VOOR HET EERLIJK TOEGEVEN.",
        "Brie kijkt ernaar. \"Deze... heb ik niet zelf gemaakt.\" Zijn snor trilt. \"Ik heb er vierhonderdtwaalf. Dit is de eerste.\"",
        "Hij huilt zo hard dat Bram hem moet omhelzen. KRAK. \"Dat was mijn lintje maar,\" snikt Brie.",
        "Hij schuift een ring van zijn vinger. \"Hier. Hij knelde toch. De Keizer zei dat ik erin zou groeien.\""]),
    "brief": ("Een brief naar Nooitgenoeg", "Brie's allergrootste bluf", [
        "Brie zit aan een tafeltje onder het scorebord, met een veer. Hij friemelt aan zijn koek.",
        "\"Als de Keizer hoort dat ik verloren heb, stuurt hij een leger. Een echt leger. Dus...\" Hij schrijft.",
        "\"Aan Zijne Grauwheid. Het Ridderrijk is veroverd. Het was zwaar. Tienduizend ridders. Ik ben gewond aan mijn pink, maar ik klaag niet. Ik houd het hier "
        "bezet. U hoeft NIEMAND te sturen. Echt niet. Het is hier ook heel lelijk. Groetjes, uw Brie.\"",
        "\"Dat is de grootste bluf van mijn leven,\" zegt hij. \"En de eerste die ik voor een ander doe.\" Hij kijkt naar zijn pootjes. Ze liggen stil.",
        "Uilke: \"Zeg, jongen. Kun jij medailles poetsen? Ik heb er honderden. En iemand moet me wakker maken.\""]),
    "knabbel": ("De laatste knabbel", "na u", [
        "Vier stoelen aan de Ronde Tafel. Eén schaal. Eén knabbel.",
        "Iedereen kijkt naar Brie. Hij heeft hem nog nooit zo dichtbij gezien. Zijn maag knort.",
        "Hij schuift de schaal weg. \"Neemt u hem maar.\" Zijn pootjes liggen stil.",
        "Het blijft lang stil. Dan zegt Bram: \"Nee, jij.\" Odette: \"Nee, u.\" Loof: \"...jullie.\"",
        "Uilke schrikt wakker. \"Onbeslist! Het toernooi begint opnieuw!\" Heel het Ridderrijk juicht."]),
    "troonzaal8": ("Nooitgenoeg", "een brief voor de Keizer", [
        "De troonzaal. Een mager grauw pootje op een leuning. Tik, tik, tik, tik, tik.",
        "Krabbel leest voor. \"...'gewond aan mijn pink', heer. 'Maar ik klaag niet.' Er zit een vlek op. Ik denk een traan. Of soep.\" Hij krabt. \"De Pink is toch "
        "al kaal, heer?\"",
        "Een heel lange stilte. \"Eindelijk. Eén Vinger. Die doet. Wat ik zeg.\" Het pootje schuift een grauw vlaggetje over de kaart, midden in het Ridderrijk. Het "
        "blijft niet staan. Het zakt langzaam scheef.",
        "In de schaduw staat iets groots. Heel groot en heel recht. \"Duim. Zie je? Zo doet. Brie dat.\"",
        "Een stem als een dichtvallende deur: \"Brie had een leger van eenenveertig. Ik heb ze geteld. Op mijn duim.\" \"Dat is. Eén, Duim.\" \"...Precies. Het klopt "
        "niet.\"",
        "De Duim kijkt naar het scheve vlaggetje. Heel lang."]),
}
# the two endings of scene knabbel (VERHAAL 4): with / without the Orde van de Mol, after line 3
SCENE_EXTRA = {
    "knabbel.mol": "Onder de tafel klinkt een stemmetje. \"Nee... u.\" Het tafelblad komt omhoog. Graaf Graaf kijkt over de rand, precies de verkeerde kant op. \"Zijn wij te "
                   "laat?\" \"Driehonderd jaar,\" zegt Uilke. \"Dat valt mee,\" zegt Graaf Graaf. Iemand schuift een vijfde stoel aan. Een heel lage.",
    "knabbel.klop": "Onder de tafel klinkt: klop, klop, klop. Iedereen kijkt naar Bertus. Bertus slaapt.",
}

# ---------------------------------------------------------------------------------------------------------------------------
# Gids, tips, the rest
# ---------------------------------------------------------------------------------------------------------------------------
GIDS = {
    "z8_ridderrijk": ("Zone 8: Het Ridderrijk", "Aan het eind van de Saffraanweg ligt Het Ridderrijk (aanbevolen lv 74-82, de raid lv 80): vier burchten en een toernooi dat al "
                      "driehonderd jaar duurt, want niemand wil winnen. Het hoofdverhaal 'Het Eeuwige Toernooi' begint bij Heraut Trompetje onder de poortboog. Levels zijn "
                      "alleen een advies."),
    "z8_ordes": ("De drie ordes", "De Orde van de Hert (Het Gewei, heel stil), de Orde van de Zwaan (de Zwanenburcht, alles op rijm) en de Orde van de Beer (De Berenkuil, veel soep). En "
                 "de nieuwe buren. Bij elke burcht hoort een keten van quests, in elke volgorde. Tip: biedt iemand je een medaille aan? Vraag eerst of er chocola in zit."),
    "z8_legende": ("De legende", "Koning Guhrthur legde ooit zijn zwaard even neer. Het steekt nog steeds in de steen, ten noorden van het toernooiveld. Er staat een rij. Broodwacht "
                   "Korstje bewaakt hem. Onder De Kroonruïne staat de Ronde Tafel. Rond, want dan zit iedereen even dicht bij de kaas."),
    "z8_buitenposten": ("De acht buitenposten", "Twee per orde: De Honingschuur en De Berenwacht (Beer), Het Theepaviljoen en Het Botenhuisje (Zwaan), De Boomhut en De Lantaarnkapel "
                        "(Hert), Het Tolhuisje en Het Schildwachthuisje (Das). Elke post heeft één bewoner en één kleinigheid. Postguh Hinkepoot heeft acht kaartjes voor ze."),
    "z8_reizen": ("Reizen in het Ridderrijk", "Wie ooit in De Driesprong is geweest, reist erheen met de reiskaart of met de wagen van Karavaanhof De Blikken Bultguh. Kampvuren staan in De "
                  "Driesprong, in de drie burchten en op de Grensheuvel. In Het Gewei suis je met vliegbanen, rond de Zwanenburcht vaar je mee, en van de zeepkisttoren "
                  "ga je vanzelf."),
    "z8_mol": ("De Vergeten Vijfde Burcht", "Onder het heuveltje met de vijf molshopen woont de Orde van de Mol. Ze deden driehonderd keer mee aan het toernooi. Rechtdoor. Ridder Rechtdoor "
               "graaft je graag naar het veld: je komt altijd ergens uit."),
    "z8_burcht": ("De Rijdende Burcht", "Na 'De finale' weet je wat er onder de gestreepte rok zit: wielen. Na 'De Ronde Tafel' is De Rijdende Burcht een raid voor 1 tot 10 spelers, bij De "
                  "Opstelplaats. Tip: kijk naar de pootjes, niet naar de woorden."),
}
TIPS = {
    "z8_veilig": ("Veilig!", "In de burchten, De Driesprong en op het toernooiveld vallen geen gewone wezens aan. Kampvuren werken als rustpunt."),
    "z8_level": ("Alleen advies", "Bij elke quest in het Ridderrijk staat een aanbevolen level. Je mag alles meteen doen, met of zonder vrienden."),
}
TITELS = {
    "vr_ridder_van_drie_ordes": ("Ridder van de Drie Ordes", "Speel 'Het Eeuwige Toernooi' uit."),
    "vr_kenner_van_het_ridderrijk": ("Kenner van het Ridderrijk", "Verken Het Ridderrijk helemaal (Verkenningsboek, toets B)."),
    "vr_snijder_van_het_ontbijt": ("Snijder van het Ontbijt", "Trek het zwaard uit de steen."),
    "vr_goede_buur": ("Goede Buur", "Overleef de theevisite van Ridder Recht."),
    "vr_postridder": ("Postridder", "Bezorg een kaartje op alle acht buitenposten."),
    "vr_postgeheim": ("Postgeheim", "Vind vier Grauwe brieven in het Ridderrijk."),
    "vr_onder_de_streep": ("Onder de Streep", "Er ligt iets onder een heuveltje. Kijk eens goed."),
}
# the inns (the names of the four inns; signs and innkeepers: leven / burchten)
HERBERGEN = {"driesprong": "De Dubbele Kin", "beer": "De Dikke Pot", "hert": "De Halve Fluister", "zwaan": "De Laatste Regel"}
BLAADJE = ["(zacht) Daar ligt Het Gewei. Het kijkt terug. Altijd.", "(zacht) Daar drijft de Zwanenburcht. Vanaf hier rijmt ze niet. Dat is ook weleens fijn.",
           "(zacht) Daar is De Berenkuil. Je ruikt de soep als de wind goed staat.",
           "(zacht) En daar staat de Dassenburcht. Gisteren stond hij daar. (ze wijst iets naar rechts) Vandaag daar."]
TROMPET = ["een aardappel met ambitie", "een heel dapper krukje", "drie kussens in een laars", "een wandelende paraplu", "een kaasplankje met haast", "de koning van het bankstel",
           "een zeehond met een rijbewijs", "een oven op vakantie", "een trap die niet wil", "een berg wasgoed van adel", "een theelepel met een leger", "een half paard, en wat een half paard"]
OVERIG = {
    "vadsrijk.wereld.uitkijk." + k: v for k, v in UITKIJKEN.items()}
OVERIG.update({
    # titles, travel
    P + "optie.vlieg.z8_wagen": "Met de wagen naar De Driesprong",
    P + "optie.vlieg.z8_hof": "Met de wagen naar Karavaanhof De Blikken Bultguh",
    P + "optie.vlieg.z8_lange_baan": "Met de Lange Baan naar het toernooiveld",
    Z + "reis.dicht": "De wagen kent de weg naar De Driesprong pas als jij er zelf eens heen bent gelopen.",
    Z + "reis.wagen": "De wagen hobbelt. De bultguh hobbelt. Jij hobbelt mee. Het is bijna een dansje.",
    Z + "reis.vader": "Heraut Trompetje kondigt je aan: \"%s!\"",
    # the knighting cards, the end of the story
    Z + "slag.hert.titel": "Ridder van de Hert", Z + "slag.hert.onder": "met een takje, heel zacht",
    Z + "slag.zwaan.titel": "Ridder van de Zwaan", Z + "slag.zwaan.onder": "met een veertje, en op rijm",
    Z + "slag.beer.titel": "Ridder van de Beer", Z + "slag.beer.onder": "met een worst op de schouder",
    Z + "zone8.klaar.titel": "Ridder van Drie Ordes", Z + "zone8.klaar.onder": "De tafel is weer vol",
    Z + "zone8.klaar": "Het verhaal van het Ridderrijk is af. De tafel is vol, de ordes zitten, en Trompetje heeft één keer gelijk gehad. Op de heuvel in het oosten staat "
                       "De Rijdende Burcht warm te draaien: dat is de raid, voor 1 tot 10 spelers.",
    Z + "tafel.mol": "Het tafelblad komt een eindje omhoog. Er komt een heel klein vlaggetje uit een kier. Bram: \"En JULLIE ook! Kom erbij! Wie zijn jullie?\"",
    Z + "tafel.klop": "Klop. Klop. Klop. Onder de tafel. Bram: \"Bertus, hou op.\" (Oom Bertus ligt aan de andere kant van het rijk.)",
    # arriving
    Z + "aankomst.heide": "Achter de heuvels klinkt een trompet. Vals. Heel vals. Maar wel vrolijk. Daar is iets te doen.",
    Z + "aankomst.tunnel": "Achter de laatste bocht ruik je gras, paarden en heel veel soep. In de verte wapperen vaandels in vier kleuren. Eén ervan wappert kaarsrecht. Dat kan "
                           "eigenlijk niet.",
    # extra lines for who saw more (VERHAAL 3.0)
    Z + "zegt": "%s: %s",
    Z + "extra.trompetje": "U draagt een stoomfluitje! Een collega! Samen zijn wij een... een... heel hard ontbijt!",
    Z + "extra.uilke": "Je bent ook al ergens ridder met een fluitje, zo te zien. Daar zit een deuk.",
    Z + "extra.loof": "(zacht) Ze zeggen dat jij een hele stad weer liet praten. Wij gaan het rustig opbouwen.",
    Z + "extra.ruiltje": "Jij bent van de karavaan! Oma Dadel zegt dat je te weinig eet. Dat zegt ze van iedereen. Ze heeft altijd gelijk.",
    Z + "extra.bram": "EEN Vinger met blote tenen aan de thee? Dan past er ook wel een bij de soep.",
    Z + "extra.snurkema": "...ik droomde van muizen... heel lief... niet wakker maken... zzz",
    # the moments
    Z + "stil": "Je zegt niets. De boom zegt niets. Het is het fijnste gesprek van de week. Dan valt er een eikel op je hoofd. Dat is zijn manier van knuffelen.",
    Z + "stil.tel": "Stil... %s",
    Z + "stil.praat": "Ssst. Opnieuw beginnen. De boom wacht wel.",
    Z + "kettingbrug": "De brug deint. Hij kreunt. Hij zucht. Dat is een compliment, zegt Ketting. Van een brug krijg je dat niet zomaar.",
    Z + "omhelzing.0": "Oef.", Z + "omhelzing.1": "Ik voelde iets kraken. Dat was mijn riem.", Z + "omhelzing.2": "Je ruikt naar reizen. Nog eentje.",
    Z + "omhelzing.3": "Ik hou nooit los als eerste. Jij ook niet? Dan staan we hier nog wel even.",
    Z + "omhelzing.4": "Mijn moeder zegt dat een goede omhelzing drie tellen duurt. Mijn moeder is een worstelaar.",
    Z + "omhelzing.al": "Jou heb ik al gehad. Maar kom maar. Dit is er een van het huis.",
    Z + "klop.1": "Klop. (Dapper schrikt.)", Z + "klop.2": "Klop. (Dapper kijkt wie daar is.)", Z + "klop.3": "Klop. (Dapper klopt terug.) Nu zijn jullie vrienden.",
    Z + "knabbel.z8_keurig_veld": "Een knabbel. Uitstekend. Ik eet hem op. Nu. Kijk de andere kant op. ...Op. (Achter hem valt iets op een stapel van veertig knabbels.)",
    Z + "knabbel.z8_recht_veld": "Dank u. Ik ben vol. Van vanochtend. Toen at ik... een hele. Een hele wat? Een hele.",
    Z + "knabbel.z8_stijf": "KNABB... (Zijn maag knort zo hard dat zijn helm rinkelt.) Dat was mijn paard. (Hij heeft geen paard.)",
    Z + "knabbel.al": "Nog een? Wij zijn nog bezig met de vorige. Binnenkort. Stiekem.",
    Z + "zwaard.trek": "Je trekt. Je trekt harder. Het zwaard beweegt niet. Jij wel: je laarzen staan nog bij de steen en jij ligt in het gras.",
    Z + "zwaard.proef": "Krak. Dat is geen steen. Dat is korst. Heel, heel oude korst. Met sesam.",
    Z + "zwaard.thee": "Je schenkt. De steen zucht. Hij ruikt ineens naar zondagochtend.",
    Z + "zwaard.dag": "Je trekt. Sjlup. Vandaag zat er in het brood: %s.",
    Z + "zwaard.morgen": "Vandaag heb je al getrokken. Het brood moet even rijzen. Morgen weer.",
    Z + "zwaard.optie": "Trek aan het brood (één keer per dag)",
    Z + "zwaard.ding.0": "een pollepel", Z + "zwaard.ding.1": "een schoenlepel", Z + "zwaard.ding.2": "een sleutel van niets", Z + "zwaard.ding.3": "een paraplu",
    Z + "zwaard.ding.4": "nóg een broodmes", Z + "zwaard.ding.5": "een boterham",
    Z + "kom": "Een harnas kijkt links. Kijkt rechts. Het vizier gaat open. Slurp. 'O,' zegt het harnas heel zacht. 'O.'",
    Z + "modder.1": "Hij ruikt. Hij kijkt om of iemand boos wordt. Niemand wordt boos. PLONS.",
    Z + "modder.2": "Hij is nu bruin met zwarte strepen. Of zwart met bruine. Niemand weet het nog.",
    Z + "modder.3": "Je ziet alleen nog twee oogjes. Ze stralen.",
    Z + "groet": "Je buigt. Nummer Vier kijkt. Heel lang. Dan buigt hij terug, zo diep dat zijn snavel nat wordt.",
    Z + "groet.hint": "Buig voor Nummer Vier (houd sluipen ingedrukt).",
    Z + "valk.tak": "Duikje kijkt naar beneden. Dertig centimeter. Hij doet zijn ogen dicht. Hop. Hij zit op de tak!",
    Z + "valk.klif": "Duikje spreidt zijn vleugels. Hij piept. Hij valt. Nee: hij vliegt! Met zijn ogen dicht.",
    Z + "mand": "Daar staat de picknickmand, onder een struik. Er zitten drie tandafdrukken in. Van de stoet. Ze hebben hem dus al eens gehad.",
    Z + "vlieg": "Je suist. De vliegen zijn hier dik.",
    Z + "taart": "Alles staat hier recht. Het gras is gekamd. Iemand heeft de stoeptegels genummerd.",
    Z + "riviermond": "De Zijdebeek wordt breder, zouter en dan is hij zee. Vier kijkt. Hij heeft dit nooit gezien. Hij zegt er niets over, maar hij zwemt ineens rechtop.",
    Z + "bast": "Je snijdt een stuk taaie bast los.", Z + "vlas": "Tussen de kruiden vind je een bosje vlas.",
    Z + "naai.optie": "Naai de ruime zadelriem (3 taaie bast, 2 vlas)", Z + "naai.mist": "Daar heb je drie stukken taaie bast en twee bosjes vlas voor nodig.",
    Z + "naai.klaar": "Twintig gaatjes, en nog eentje voor zondag. De zadelriem is klaar.",
    # the rhyme and the tea
    Z + "rijm.vraag": "Op het perkament staat het bijna af: \"Zij at gisteravond voor...\"",
    Z + "rijm.acht": "acht.", Z + "rijm.zeven": "zeven.", Z + "rijm.raam": "het raam.",
    Z + "rijm.goed": "PERFECT! Zo rond als een zwaan na het eten!", Z + "rijm.fout.zeven": "Het rijmt niet, maar wel bescheiden. Probeer nog eens.",
    Z + "rijm.fout.raam": "Dat klopt wel, maar het rijmt niet. Probeer nog eens.",
    Z + "thee.welkom": "Wat. Vindt u. Van het weer. Ik vind er. Een wolk van. (hij leest van een kaartje)",
    Z + "thee.1": "Vraag één. Wat doet een vadsje op zondag? Wij denken: marcheren?", Z + "thee.2": "En op maandag? Wij denken: marcheren, maar dan lui?",
    Z + "thee.3": "Hoe laat is lui? Wij denken: zes uur precies.",
    Z + "thee.1.goed": "Liggen.", Z + "thee.1.fout": "Marcheren.", Z + "thee.1.half": "Een lijstje maken.",
    Z + "thee.2.goed": "Uitrusten van zondag.", Z + "thee.2.fout": "Marcheren, maar dan lui.", Z + "thee.2.half": "De gordijnen strijken.",
    Z + "thee.3.goed": "Als je het vraagt, ben je te wakker.", Z + "thee.3.fout": "Zes uur precies.", Z + "thee.3.half": "Kwart over vijf.",
    Z + "thee.nee": "(hij streept iets door) Dat stond ook op mijn kaartje. Het voelt niet lui. Nog eens.",
    Z + "thee.klaar": "(hij schrijft alles op, met een liniaal) Uitstekend. Ik ga dit oefenen. Om zes uur. Nee. Straks.",
    Z + "thee.optie": "Aanschuiven voor de thee",
    # the finale: Trompetje's button
    Z + "finale.vraag": "Klaar? Dan blaas ik. Als ik 'ontbijt' roep, bedoel ik 'start'.", Z + "finale.ja": "Ik ben klaar", Z + "finale.nee": "Nog even niet",
    # Verfje and the drawing
    Z + "verfje.0": "Hier is het penseel. Teken maar. Een leeuw? Iedereen wil een leeuw. Niemand weet hoe een leeuw eruitziet. Wil je niet liever een boterham?",
    Z + "verfje.1": "Een vlek mag ook. Een vlek is een wapen dat nog nadenkt.",
    Z + "verfje.2": "De Das bestelde er honderd. Allemaal hetzelfde. Met een liniaal. Mijn penseel moest ervan huilen.",
    Z + "verfje.optie": "Mijn wapenschild tekenen", Z + "verfje.later": "Straks",
    "vadsrijk.voltooiing.hint.rijdier.ridderpaard": "Quest 'Een paard met een deukje' (Het Ridderrijk)",
    "vadsrijk.voltooiing.hint.rijdier.reuzenzwaan": "Quest 'Een zwaan voor jezelf' (Het Ridderrijk)",
    "vadsrijk.voltooiing.hint.rijdier.zeepkist": "Quest 'De kist met het toetertje' (Het Ridderrijk)",
    # the Mol
    Z + "mol.touwtje": "Een molshoop met kantelen. Er hangt een touwtje aan met een bordje: BELLEN MAG, SCHRIKKEN NIET.",
    Z + "mol.bel": "Ting. Stilte. Geschuifel. Iemand fluistert: 'Het is zover. Er is PUBLIEK.' Iemand valt over een emmer.",
    Z + "mol.bel.ja": "Aan het touwtje trekken", Z + "mol.bel.nee": "Niet aankomen",
    Z + "mol.stamp.1": "BONK. Onder je klinkt: 'Daar! Links!' 'Wat is links?' 'Die kant!' 'Aaah, SCHUIN rechtdoor!'",
    Z + "mol.stamp.2": "BONK. Onder je klinkt: 'Hoorde je dat?' 'Nee.' 'Ik ook niet. Die kant op!'", Z + "mol.stamp.3": "BONK. Onder je klinkt: 'PUBLIEK! Ik hoor voeten!' 'Hoeveel?' 'Twee!' 'Zoveel?!'",
    Z + "mol.stamp.hint": "Stamp hier op de grond (spring).",
    Z + "mol.gang.optie": "Met de Molgang naar het veld (\"Rechtdoor!\")",
    Z + "mol.gang.goed": "Rechtdoor! Je komt boven op het toernooiveld. Dat lukt één op de vijf keer. Ridder Rechtdoor huilt van trots.",
    Z + "mol.gang.fout": "Rechtdoor! Je komt boven. Dit is niet het toernooiveld. Uit de grond klinkt: 'Gewonnen, denk ik!'",
    Z + "mol.gang.dicht": "Rechtdoor? Waarheen? Eerst moet u weten waar wij uit moeten komen.",
    # the outposts' little things
    Z + "post.honing.optie": "Aan de lepel likken", Z + "post.honing": "Je likt. Het is heerlijk. Er zit nu een honingsnor op je gezicht. Een half uur lang.",
    Z + "post.wacht.optie": "De snackbel luiden", Z + "post.wacht": "Ting! Uit de toren zakt een mandje met een hapje. Boven snurkt iemand gewoon door.",
    Z + "post.wacht.morgen": "Ting. Er zakt een briefje: 'Vandaag al gehad. Alles rustig. Morgen weer.'",
    Z + "post.thee.optie": "Haar rijm afmaken", Z + "post.thee.vraag": "De pot is gevuld en het kopje staat klaar,\nde suiker, het lepeltje, alles is...",
    Z + "post.thee.1": "...daar.", Z + "post.thee.2": "...op.", Z + "post.thee.3": "...zoek.", Z + "post.thee.goed": "Wat prachtig, wat netjes, en dat in één keer!\nGa zitten, ga zitten, en lust je nog meer?",
    Z + "post.thee.fout": "Dat kan, zou ik zeggen, maar 't klinkt niet als thee.\nProbeer het nog eens, en ik tel met je mee.",
    Z + "post.boot.optie": "In een zwaanbootje stappen (gratis rondje)", Z + "post.boot": "Het bootje wiebelt, de zwaan knikt, en de oever glijdt voorbij. Het lekt maar een beetje.",
    Z + "post.boomhut.optie": "Naar de vier burchten kijken",
    Z + "post.kapel.optie": "Een wenslantaarn aansteken", Z + "post.kapel.vraag": "(zacht) Voor wie is dit lichtje?", Z + "post.kapel.iedereen": "Voor iedereen",
    Z + "post.kapel": "Je steekt een lantaarn aan voor %s. Hij brandt een dag. Alleen jij ziet de naam.", Z + "post.kapel.brandt": "Jouw lantaarn voor %s brandt nog. (zacht) Het is een goed lichtje.",
    Z + "post.tol.optie": "De tol betalen (nul)", Z + "post.tol": "U krijgt bon nummer %s. Nul betaald. Uitstekend. (%s van 10 voor de Bonnenrol)", Z + "post.tol.rol": "Tien bonnen. Zorgvuldig bewaard. Dat verdient een Bonnenrol.",
    Z + "post.tol.net": "U heeft net betaald. Twee keer nul is te veel.",
    Z + "post.streep.tel": "Je staat op de streep... %s", Z + "post.streep": "Halt. U bent mijn aflossing. (hij gaat heel even zitten) Dit is mijn... mijn... knieën. Ik heb knieën. Wat fijn.",
    # greetings
    Z + "groet.hert": "De wachters buigen zo diep dat hun gewei in de grond blijft steken. \"...help\"", Z + "groet.hert.zacht": "Wachter Schors, heel zacht: \"hoera\"",
    Z + "groet.zwaan": "\"Daar is hij, daar is zij, wij buigen met zwier.\nWie rijmt er op ridder? Wij niet. Wel op bier.\"", Z + "groet.beer": "\"EREWACHT! ARMEN... WIJD!\"",
    Z + "na.groet.das": "\"U mag door. U mag altijd door. Wij oefenen nog met het hek.\"",
    Z + "groet.veld": "TETTERETET! Dames en heren! Daar is... %s!",
    # finds, secrets, the book
    Z + "knuffel.gevonden": "Knuffel gevonden: %s! (%s/%s)", Z + "schat.titel": "Schat gevonden!", Z + "brief.naam": "Een grauwe brief",
    Z + "vondst.naam": "Je vindt iets",
    Z + "geheim.mol": "De Vergeten Vijfde Burcht", Z + "geheim.mol.hint": "Onder de streep",
    Z + "cat.toernooi": "Het Toernooi", Z + "cat.posten": "De acht buitenposten",
    Z + "toernooi.steek": "Steekspel: haal 1 ster", Z + "toernooi.taart": "Taartgevecht: haal 1 ster", Z + "toernooi.boog": "Boog: haal 1 ster", Z + "toernooi.zeepkist": "Zeepkist: haal 1 ster",
    Z + "toernooi.pension": "Drakenpension: help 1 gast", Z + "toernooi.wapen": "Teken je eigen wapenschild", Z + "toernooi.hint": "Op Het Grote Toernooiveld en omstreken",
    Z + "post.z8_post_honing": "De Honingschuur", Z + "post.z8_post_wacht": "De Berenwacht", Z + "post.z8_post_thee": "Het Theepaviljoen", Z + "post.z8_post_boot": "Het Botenhuisje",
    Z + "post.z8_post_boomhut": "De Boomhut", Z + "post.z8_post_kapel": "De Lantaarnkapel", Z + "post.z8_post_tol": "Het Tolhuisje", Z + "post.z8_post_schildwacht": "Het Schildwachthuisje",
    Z + "post.hint": "Een buitenpost van een van de ordes",
    Z + "baas.reus": "De Roestige Reus", Z + "baas.draak": "De draak met heimwee", Z + "baas.harnas": "Het Lege Harnas", Z + "onthuld.baas": "Generaal Brie van Bluf",
    Z + "nl.vuur": "Kampvuur van Karavaanhof De Blikken Bultguh", Z + "nl.z8_nl_tapijtrust": "Karavaanhof De Blikken Bultguh", Z + "nl.z8_nl_schildknaap": "De heide van de Zwervende Schildknaap",
    Z + "kampvuur.slaap": "Je rust bij het vuur.",
    # the two names that are a thing
    P + "naam.z8_reus": "De Roestige Reus", Z + "na.reus": "IS. HET. UW. BEURT? GA. MAAR. IK. ZIT.",
    # fallbacks
    Z + "kerker.binnen": "Trappen naar beneden. Vaandels vol stof. Op elke deur een bordje: NA U.",
    Z + "kerker.fallback": "Alle stukken klikken aan elkaar: klik, klak, klok. \"Jullie... zitten. Allemaal. Tegelijk. Dat... kon dus ook.\" Uit het harnas klinkt een heel oude lach, en dan een "
                           "heel oude maag. \"Is er... nog... soep?\"",
    Z + "puzzel.fallback": "(Deze puzzel is er in deze versie nog niet: voor nu gaat het vanzelf.)",
    Z + "katrol": "Tussen de schakels zit een boterham. Met kaas. Je peutert hem los.",
})
# the entity types of the people (Z8Figuren): only a fallback name, every one carries its own
OVERIG["entity.guhs.vr_z8_npc"] = "Iemand uit het Ridderrijk"
for _k, _x in {"streng_dicht": "Sergeant", "piekenier": "Ridder van de Das", "dapper": "Dapper", "harnas": "Het Lege Harnas", "gloei": "Gloei"}.items():
    OVERIG["entity.guhs.vr_z8_npc_" + _k] = _x
for _i, _x in enumerate(BLAADJE):
    OVERIG[Z + f"post.boomhut.{_i}"] = _x
for _i, _x in enumerate(TROMPET):
    OVERIG[Z + f"trompet.{_i}"] = _x
for _k, _x in HERBERGEN.items():
    OVERIG[Z + f"herberg.{_k}"] = _x
for _k, (_n, _h) in TITELS.items():
    OVERIG["gui.guhs.titels.naam." + _k] = _n
    OVERIG["gui.guhs.titels.hint." + _k] = _h


# ---------------------------------------------------------------------------------------------------------------------------
# building
# ---------------------------------------------------------------------------------------------------------------------------
def _java_ids():
    with open(os.path.join(JAVA, "Z8VerhaalPlekken.java"), encoding="utf-8") as f:
        src = f.read()
    uit = {"npc": set(), "poi": set(), "knuffel": set(), "schat": set(), "brief": set()}
    vondst = {}
    for k, v in re.findall(r'Map\.entry\("([a-z]+):([a-z_0-9:]+)"', src):
        if k == "vondst":
            soort, _, nr = v.rpartition(":")
            vondst.setdefault(soort, []).append(nr)
        else:
            uit[k].add(v)
    uit["poi"] |= set(re.findall(r'"(z8_[a-z0-9_]+)"', re.search(r"WERELD_POI = List\.of\((.*?)\);", src, re.S)[1]))
    uit["vondst"] = vondst
    return uit


def teksten():
    t = dict(OVERIG)
    j = _java_ids()
    assert set(NPCS) == j["npc"], f"NPC ids differ from Z8VerhaalPlekken: {set(NPCS) ^ j['npc']}"
    for id, (naam, regels, waar) in NPCS.items():
        assert len(regels) == 3, id
        t[P + "naam." + id] = naam
        t[P + "plek.npc." + id] = waar
        for i, r in enumerate(regels, 1):
            t[P + f"praat.{id}.{i}"] = r
    for bron, deel in ((NA, "na."), (NA_RAID, "na.raid.")):
        for id, l in bron.items():
            assert id in NPCS, id
            for i, x in enumerate(l):
                t[Z + f"{deel}{id}.{i}"] = x
    assert set(PLEK_POI) == j["poi"], f"POI ids differ from Z8VerhaalPlekken: {set(PLEK_POI) ^ j['poi']}"
    for soort, d in (("poi", PLEK_POI), ("gebied", PLEK_GEBIED), ("kampvuur", PLEK_KAMPVUUR)):
        for id, x in d.items():
            t[P + f"plek.{soort}.{id}"] = x
    for id, (naam, _tex, lore) in QUEST_ITEMS.items():
        t[f"item.guhs.vr_z8_npc_{id}"] = naam
        if lore:
            t[f"item.guhs.vr_z8_npc_{id}.lore"] = lore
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
        t[Z + f"na.scene.{id}.titel"], t[Z + f"na.scene.{id}.onder"] = titel, onder
        for i, r in enumerate(regels):
            t[Z + f"na.scene.{id}.{i}"] = r
    for id, x in SCENE_EXTRA.items():
        t[Z + "na.scene." + id] = x
    assert set(KNUFFELS) == j["knuffel"] and set(SCHATTEN) == j["schat"], "knuffel/treasure ids differ"
    for id, naam in KNUFFELS.items():
        t[Z + "knuffel." + id] = naam
    for id, (naam, tekst) in SCHATTEN.items():
        t[Z + "schat." + id], t[Z + "schat.naam." + id] = tekst, naam
    assert set(BRIEVEN) - {"goed"} == j["brief"], "letter ids differ"
    for id, (naam, voor, na) in BRIEVEN.items():
        t[Z + ("brief.naam." if voor else "na.brief.naam.") + id] = naam
        for i, x in enumerate(voor or []):
            t[Z + f"brief.{id}.{i}"] = x
        for i, x in enumerate(na or []):
            t[Z + f"na.brief.{id}.{i}"] = x
    for id in BRIEVEN:   # (the book's row name: a plain one, also for the letters of after the reveal)
        t[Z + "brief.naam." + id] = BRIEVEN[id][0] if BRIEVEN[id][1] else "Grauwe brief"
    assert set(VONDST_TEKST) == set(j["vondst"]), f"find kinds differ: {set(VONDST_TEKST) ^ set(j['vondst'])}"
    for id, x in VONDST_TEKST.items():
        t[Z + "vondst." + id] = x
    for id, l in VONDST_REGEL.items():
        for i, x in enumerate(l, 1):
            t[Z + f"vondst.{id}.{i}"] = x
    for deel, d in (("tip", TIPS), ("gids", GIDS)):
        for id, (titel, tekst) in d.items():
            t[P + f"{deel}.{id}" + (".tekst" if deel == "gids" else "")] = tekst
            t[P + f"{deel}.{id}.titel"] = titel
    for k, v in t.items():
        assert "%" not in v.replace("%s", ""), f"stray % in {k}"
        assert "—" not in v and "–" not in v, f"dash in {k}"
        if "z8verhaal.na." not in k and "z8verhaal.scene." not in k and "onthuld" not in k:
            assert not re.search(r"Brie van Bluf|Generaal Brie|Lange Vinger", v), f"spoiler in {k}"
    return t


def quests_json():
    j = _java_ids()
    ids = [q["id"] for q in QUESTS]
    assert len(ids) == len(set(ids)) == 43 and all(i.startswith("z8_") for i in ids), len(ids)
    uit = []
    for q in QUESTS:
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
            if d["doel"].startswith("teller:"):
                k = d["doel"][7:]
                assert k == "z8_brieven" or d["n"] <= len(j["vondst"][k]), f"{q['id']}: {k}"
            if d["soort"] == "verzamel":
                assert d["doel"].startswith("guhs:vr_z8_npc_") and d["doel"][15:] in QUEST_ITEMS, f"{q['id']}: {d['doel']}"
            assert d["soort"] != "level"
        for groep in (q["aanbod"], q["klaar"], *q["praat"].values()):
            for wie, _x in groep:
                assert wie in ("npc", "jij", "verteller") or wie in NPCS, f"{q['id']}: unknown speaker {wie}"
        for npc in q["praat"]:
            assert npc in NPCS
        for i, _n in q["start_items"] + q["beloning"]["items"]:
            assert i.startswith("guhs:vr_z8_npc_") and i[15:] in QUEST_ITEMS, f"{q['id']}: unknown item {i}"
        uit.append(dict(id=q["id"], soort=q["soort"], gever=q["gever"], inleveren=q["inleveren"], lv=q["lv"], na=q["na"],
                        doelen=[dict(soort=d["soort"], doel=d["doel"], n=d["n"], bron=d["bron"], kans=d["kans"], plek=d["plek"]) for d in q["doelen"]],
                        beloning=q["beloning"], aanbod=[w for w, _x in q["aanbod"]], klaar=[w for w, _x in q["klaar"]],
                        praat={npc: [w for w, _x in r] for npc, r in q["praat"].items()}, actie_aanname=q["actie_aanname"], actie_klaar=q["actie_klaar"],
                        start_items=q["start_items"], auto=q["auto"]))
    assert [q["id"] for q in QUESTS if q["soort"] == "hoofd"] == HQ, "main quests in story order"
    zij = sum(q["beloning"]["xp"] for q in QUESTS if q["soort"] != "hoofd")
    assert abs(zij - 36010) <= 20, f"side xp {zij}"
    return {"_": "generated by tools/features/vadsrijk_z8verhaal.py; do not edit", "quests": uit}


def advancements():
    namen = ([f"vr_{q['id']}" for q in QUESTS] + ["vr_z8_knuffels_alle", "vr_z8_uitkijken_alle", "vr_z8_brie", "vr_z8_mol", "vr_z8_onthuld"]
             + [f"vr_z8_schat_{s}" for s in SCHATTEN] + [f"vr_z8_brief_{b}" for b in BRIEVEN])
    return {f"advancement/quest/{n}.json": {"criteria": {"done": {"trigger": "minecraft:impossible"}}} for n in namen}


def _assets(w, a):
    for id, (_naam, tex, _lore) in QUEST_ITEMS.items():
        w(os.path.join(a, "items", f"vr_z8_npc_{id}.json"), {"model": {"type": "minecraft:model", "model": f"guhs:item/vr_z8_npc_{id}"}})
        w(os.path.join(a, "models", "item", f"vr_z8_npc_{id}.json"), {"parent": "minecraft:item/generated", "textures": {"layer0": tex}})


def build(h):
    h.w(f"{h.D}/vadsrijk/npc/quests_z8.json", quests_json())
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
    if k.startswith(Z + "scene."):   # (beweging's)
        return False
    if k.startswith(Z) or k.startswith("item.guhs.vr_z8_npc_") or k.startswith("vadsrijk.wereld.uitkijk.z8_") or k.startswith("entity.guhs.vr_z8_npc"):
        return True
    m = re.search(r"\.(z8_[a-z0-9_]+?)(?:\.|$)", k) if k.startswith(P) else None
    return m is not None and m[1] in _EIGEN


def _direct():
    a = os.path.join("src", "main", "resources")
    d = os.path.join(a, "data", "guhs")
    _schrijf(os.path.join(d, "vadsrijk", "npc", "quests_z8.json"), quests_json())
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
    print(f"vadsrijk_z8verhaal: {len(QUESTS)} quests ({sum(q['soort'] == 'hoofd' for q in QUESTS)} main), {len(NPCS)} NPCs, {len(t)} texts, side xp "
          f"{sum(q['beloning']['xp'] for q in QUESTS if q['soort'] != 'hoofd')}")


if __name__ == "__main__":
    _direct()
