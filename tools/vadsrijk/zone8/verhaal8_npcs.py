"""Zone 8 Het Ridderrijk, slice verhaal: the people (VERHAAL 11): id -> (name, 3 idle lines, WHERE), and their lines for after the reveal
(NA: flag z8_onthuld) or after the first raid clear (NA_RAID: flag z8_brie_om). Read by tools/features/vadsrijk_z8verhaal.py.
A line break in a rhyme is a newline. No text in NPCS / NA names who the Das really is (contract test geenSpoiler); NA_RAID may.
"""

_VELD = "op Het Grote Toernooiveld"
_UIL = _VELD + ", onder het scorebord aan de noordkant van de reuzentaart"
_DRIE = "in De Driesprong, het dorpje ten zuiden van Het Grote Toernooiveld"
_HERT = "in Het Gewei, de hertenburcht in het westen"
_ZWAAN = "in de Zwanenburcht, het slot in de vorm van een zwaan (noordoosten)"
_BEER = "in De Berenkuil, de havenburcht in het zuidwesten"
_DAS = "bij de Dassenburcht, de hoge vierkante burcht in het oosten"
_DASARENA = "bij de zwart-witte arena, zuidoost van de reuzentaart op Het Grote Toernooiveld"
_PENSION = "bij Drakenpension Bij Tante Schubje, in het noorden"
_MOL = "in De Vergeten Vijfde Burcht, onder het heuveltje met de molshopen"

NPCS = {
    # ===== the field and De Driesprong ==========================================================================================
    "z8_trompetje": ("Heraut Trompetje", [
        "TETTERETET! Daar is... een bos wortels! Nee? Een héél dapper bos wortels?",
        "Ik kondig ook mezelf aan. Vanochtend was ik een dakgoot.",
        "Mijn trompet zit recht voor mijn oren. Zo hoor ik niet zo goed wie er komt, maar wel dat het feest is."],
        "bij de steekspelbaan in de grote arena van de Beer, zuidwest van de reuzentaart op Het Grote Toernooiveld"),
    "z8_trompetje_poort": ("Heraut Trompetje", [
        "TETTERETET! Dames en heren! Daar komt hij aan! De nieuwe... kapstok!",
        "Een ridder! Dat zei ik. Een kapstok met een zwaard.",
        "Welkom, mits u niet mager bent! Dat staat op de boog. Ik heb het zelf voorgelezen. Ik las 'mits u niet kater bent'."],
        "onder de poortboog aan de Saffraanweg, aan de westrand van het Hertenbos"),
    "z8_dubbelkin": ("Poortwachter Dubbelkin", [
        "Te mager bestaat niet. Alleen nog niet gegeten.",
        "Ga gerust op de weegschaal staan. Hoe zwaarder, hoe welkomer.",
        "Ik heb twee kinnen. Eén voor overdag en één voor zondag."],
        "bij de weegschaal onder de poortboog aan de Saffraanweg"),
    "z8_uilke": ("Scheidsrechter Uilke", [
        "De stand? Die is heel spannend. Het staat namelijk... zzz",
        "Ik slaap niet. Ik kijk naar de binnenkant van mijn ogen.",
        "Vijf... nee, vier ordes. Waarom denk ik altijd vijf? Zzz."], _UIL),
    "z8_minnestreel": ("De Minnestreel", [
        "(pling) Zij liep over straat, en de straat zei: dank u!",
        "Overdrijven? Ik heb in mijn hele leven nog nooit overdreven. Geen één van de miljoen keer.",
        "(pling) Couplet negentig: zij niesde, en er ontstond een zee."],
        "op de tribune van de Beer, achter de steekspelbaan op Het Grote Toernooiveld"),
    "z8_verfje": ("Schilderes Verfje", [
        "Wil je niet liever een boterham? Iedereen herkent een boterham.",
        "Groen betekent trouw. Blauw betekent wijs. Vlekken betekenen dat ik moest niezen.",
        "Een vlek is een wapen dat nog nadenkt."], "in het schildenatelier in De Driesprong"),
    "z8_haverbuik": ("Stalmeester Haverbuik", [
        "Een paard is een hond met meningen.",
        "Dapper heeft vandaag bijna een blad aangekeken.",
        "Wie alles eet, heeft een groot hart. Of een grote maag. Dat zit daar vlak naast elkaar."], "bij de stal in De Driesprong"),
    "z8_dapper": ("Dapper", [
        "Pffrrr. (Dapper kijkt naar een blaadje. Het blaadje wint.)",
        "Hinnik? (Het klinkt als een vraag. Het is ook een vraag.)",
        "(Dapper snuffelt aan je zakken. Daar is hij nooit bang voor.)"], "in de stal van De Driesprong"),
    "z8_deukje": ("Harnassmid Deukje", [
        "Zonder deuk is het maar een bord.",
        "Ik sla nooit mis. Ik sla verrassend.",
        "Er zit in alles een deuk. Dat is mijn handtekening."], "bij de smidse in De Driesprong"),
    "z8_schuimkraag": ("Waardin Schuimkraag", [
        "Een bed? Er is alleen nog plek in het midden. Links snurkt de Beer, rechts dicht de Zwaan.",
        "De Das boekt altijd vooraf. Veertig bedden. Ze slapen er allemaal NAAST.",
        "De Dubbele Kin, zo heet mijn herberg. Wie hier eet, snapt na drie dagen waarom."], "in herberg De Dubbele Kin in De Driesprong"),
    "z8_hinkepoot": ("Postguh Hinkepoot", [
        "Ik loop mank sinds een pakje met een aambeeld. Afzender: ook ik.",
        "De Dassenburcht heeft elke dag een ander huisnummer. Terwijl er maar één huis is.",
        "Mijn route gaat tot de herberg. Daar ligt ook mijn pantoffel."], "bij het poststation in De Driesprong"),
    "z8_babbel": ("Buurvrouw Babbel", [
        "Ik zeg niks. Maar als ik iets zei, zou het lang duren.",
        "Ik kijk niet naar buiten. Buiten kijkt naar binnen, en ik kijk terug.",
        "Ik roddel nooit. Maar heb je gehoord dat ze hun gordijnen STRIJKEN? Terwijl ze hangen?"], "bij haar raam in De Driesprong"),
    "z8_meetlint": ("Landmeter Meetlint", [
        "Alles wordt kleiner. Of ik word dikker. Dat laatste vind ik fijner.",
        "Burchten lopen niet. Dus krimpt mijn lint.",
        "Ik meet alles twee keer. Dan heb ik twee antwoorden, en dan kies ik de mooiste."], "bij de tolbrug over de Zijdebeek, ten oosten van het veld"),
    "z8_juich": ("Supporter Juich", [
        "JAAA! Wat stond jij daar GOED te staan!",
        "Ik ben voor iedereen! Dan win je altijd! Ik heb al driehonderd keer gewonnen!",
        "Ik juich ook weleens voor de grond. Hij juichte TERUG!"], "in de rij bij het Zwaard in de Steen, ten noorden van het veld"),
    "z8_juich_veld": ("Supporter Juich", [
        "JAAA! Ik ben hier OOK! Ik ben overal waar gejuicht moet worden!",
        "Die pijl ging in de tribune! GEWELDIG! Ik zat ernaast!",
        "Wie wint er? Maakt niet uit! HOERA!"], "op de tribune van de Hert op Het Grote Toernooiveld"),
    "z8_bavarois": ("Banketbakster Bavarois", [
        "Elke taart is vers. De vloer ook, sinds gisteren.",
        "Je mag de reuzentaart best opeten. Begin maar. Wij wachten wel.",
        "Slagroom is geen wapen. Het is een uitnodiging."], "bij de reuzentaart midden op Het Grote Toernooiveld"),
    "z8_mispoes": ("Schutsvrouw Mispoes", [
        "Ik raak nooit iets. Maar ik geef uitstekend les.",
        "Adem in, adem uit, en schiet. Ik bedoel: adem in, schiet, en zeg sorry.",
        "De schijf is dat ronde ding. De rest is publiek."], "in de arena van de Hert, noordwest van de reuzentaart"),
    "z8_handschoen": ("Valkenier Handschoen", [
        "Duikje is een roofvogel. Hij rooft vooral mijn tijd.",
        "Hij draagt een kapje. Ik ook. Uit medeleven.",
        "Van hieraf zie je alle vier de burchten. Duikje kijkt liever naar mijn boterham."], "op de Valkenklif, het uitkijkpunt in het noorden"),
    "z8_badkuip": ("Baas Badkuip", [
        "Mijn kist heeft geen rem. Rem is een mening.",
        "Aankomen is genoeg. Met hoeveel wielen maakt niet uit.",
        "Onderaan is een schuimbad. Dat is geen straf. Dat is de prijs."], "bij de zeepkisttoren, ten noorden van de reuzentaart"),
    "z8_schubje": ("Tante Schubje", [
        "Ze zijn zindelijk. De meeste. Op hoge grond.",
        "Kamer drie is warm. Kamer vier ook. Kamer vijf is er niet meer.",
        "Om vier uur is het thee. Neem geen hout mee, dat steken ze aan."], _PENSION),
    "z8_stokbrood": ("Bakker Stokbrood", [
        "Ik heb nooit een mes gehad. Alleen verwachtingen.",
        "Kom mee de bakkerij in, dan leer ik je koken. Scheuren kan ik al.",
        "Brood is geduld met een korst."], "in de bakkerij van De Driesprong"),
    "z8_kantelaar": ("Kwartiermeester Kantelaar", [
        "Eén keer knipperen en je bent thuis. Niet smokkelen met je ogen.",
        "Naar het Knuffelkwartier? Doe je ogen dicht. Nee, pas als ik het zeg.",
        "Je eigen bed ligt er nog. Ik heb het gevraagd."], "op het plein van De Driesprong"),
    "z8_schatkist": ("Bankier Schatkist", [
        "Uw geld ligt veilig. Er zit een beer op.",
        "De beer heet Rente. Hij groeit elk jaar.",
        "Tellen doe ik hardop. Dan kan niemand zeggen dat hij het niet hoorde."], "bij de bank in De Driesprong"),
    "z8_vaandelkramer": ("Kramer Wapper", [
        "Drie vlaggen voor de prijs van drie!",
        "Alles wat wappert heb ik. En wat niet wappert, waait vanzelf om.",
        "De Das kocht er honderd. Ze vroegen of ze ook recht konden hangen."], "op de markt van De Driesprong"),
    "z8_lint": ("Madam Lint", [
        "Een lintje voor wie meedoet, schat. Wie wint krijgt er ook een. Uit medelijden.",
        "Mijn kraam heeft voor elk lintje iets moois. En voor elk moois een strik.",
        "Niet kreukelen. Nou ja. Een beetje kreukelen is persoonlijkheid."], "in de Lintjeskraam op Het Grote Toernooiveld"),
    # ===== De Hert ==============================================================================================================
    "z8_loof": ("Heer Loof", [
        "(tegen de boom) Daar is die ridder weer. Zeg jij hoi?",
        "(zacht) Ik was elf toen ik Heer werd. De boom heeft voor me gezwaaid.",
        "(zacht) Ik vind niet dat een bos moet winnen. Een bos moet ritselen."], "in de geweizaal, het hoogste platform van Het Gewei"),
    "z8_twijg": ("Jonker Twijg", [
        "Heer Loof zegt 'goedemorgen'. Of 'houtworm'.",
        "Ik heb ooit gegild in dit bos. In het jaar dat ik geboren werd. Daarna nooit meer.",
        "Ssst. Ons kasteel luistert. Het heeft er de oren voor."], "bij de poort onder de kin van het hert, " + _HERT),
    "z8_mikpunt": ("Boogmeester Mikpunt", [
        "Niet kijken!",
        "Ik raak alles wat ik niet wil raken. Een gave.",
        "Stil zijn is makkelijk: denk aan soep."], "op de schietvloer, het onderste platform in het gewei van " + "Het Gewei"),
    "z8_suizebol": ("Baanmeester Suizebol", [
        "Links hangen voor links. Rechts hangen voor spijt.",
        "Wie beneden aankomt, is er.",
        "Ik suis al veertig jaar. Mijn haar staat naar achteren. Ik heb mijn eigen voorhoofd nog nooit zo goed gezien."],
        "boven in de gewei-toppen van Het Gewei, bij de vliegbanen"),
    "z8_nootje": ("Eekhoornpost Nootje", [
        "Post voor u! Een noot. Van mij. Mag ik hem terug?",
        "Ik begraaf alles. Ook afspraken.",
        "Mijn voorraad is voor de winter. Van welke winter? Van allemaal!"], "bij de stam naast de poort van Het Gewei"),
    "z8_hertwacht": ("Wachter Mos", ["...", "(hij knikt heel langzaam)", "(hij bedoelt: welkom)"], "bij de poort van Het Gewei"),
    "z8_hertwacht_2": ("Wachter Varen", ["Hij bedoelt: welkom.", "...", "(hij wijst naar een bankje en knikt)"], "bij de poort van Het Gewei"),
    "z8_hertwacht_3": ("Wachter Schors", ["...", "...", "(heel zacht) hoi"], "bij de poort van Het Gewei"),
    # ===== De Zwaan (always in rhyme) ============================================================================================
    "z8_odette": ("Hertogin Odette van Dons", [
        "De thee is te heet en de koek is te koud,\nmaar wie blijft er zitten? Een ridder van goud.",
        "Ik rijm in mijn slaap en ik rijm in het bad.\nIk zocht ooit iets op 'herfst'. Toen had ik het gehad.",
        "De wind door de snavel, de zon op het meer,\nde koek in mijn mondje, wat wil je nog meer?"], "in de zwanenzaal, onder de vleugels van de Zwanenburcht"),
    "z8_satijn": ("Hofdame Satijn", [
        "De waterstand laag en de hoeden zijn hoog,\nzo houden wij hier onze voeten droog.",
        "Soms praat ik gewoon. Als niemand het hoort.\nDan zeg ik 'sinaasappel'. Dat heerlijke woord.",
        "Je loopt door haar buik om aan thee te beginnen.\nVeeg wel even je voeten, want je bent hier binnen."], "bij de zuidbrug van de Zwanenburcht"),
    "z8_pirouet": ("Balletmeester Pirouet", [
        "Nog eens, en nu zachter, en nu met wat pit!\nHet is een ballet, Vier, en niet wie het eerst zit.",
        "Twaalf zwanen, twaalf torens, en elf die goed gaan.\nDe twaalfde, dat is Vier, die blijft graag even staan.",
        "En één, en twee, en drie, en dan draai je een keer,\nen dan val je om, en dan doe je het weer."], "op de meeroever bij de zuidbrug van de Zwanenburcht"),
    "z8_komma": ("Dichter Komma", [
        "Mijn mooiste gedicht is al bijna begonnen.\nIk heb nu een komma. Die heb ik gewonnen,",
        "Ik schrijf al elf jaar aan één enkele zin.\nIk kom er niet uit, en ik kom er niet in,",
        "Een punt is een einde, dat vind ik te kil.\nEen komma zegt: wacht nog, en iedereen is stil,"], "op het bankje bij de fontein, " + _ZWAAN),
    "z8_veerman": ("Veerman Zwanendrift", [
        "Stap in, ga maar zitten, en hou je goed vast.\nEen zwaan heeft geen haast, tot hij plotseling... bast. (hij bloost) Dat was een noodrijm.",
        "Wat verderop ligt? Ik weet het niet, vriend.\nDaar heeft nog geen zwaan ooit zijn brood verdiend.",
        "Vier is niet dom, hoor, hij danst met gevoel.\nMaar wel op een liedje met een ander doel."], "op de steiger bij de zuidbrug van de Zwanenburcht"),
    "z8_waterlelie": ("Tuinvrouw Waterlelie", [
        "Mijn tuin vaart een rondje, dan ben ik weer hier.\nDe tulpen zijn zeeziek. De klimop heeft plezier.",
        "Ik geef nooit meer water, dat doet hier het meer.\nIk snoei en ik harke, en dat doe ik weer.",
        "Een roos op een zwaan, dat is dubbel zo fijn.\nMaar pas op je vingers, want één van de twee is van mij."], "op de steiger van de Zwanenburcht, als haar tuin aanlegt"),
    # ===== De Beer ==============================================================================================================
    "z8_bram": ("Hertog Bolle Bram", [
        "KOM HIER! Nee, niet wegrennen! Iedereen komt uiteindelijk hier!",
        "ER zijn twee soorten gasten: die van het ontbijt en die van het tweede ontbijt.",
        "ZIT! Eet! Dit is het voorgerecht. Het nagerecht. En dat daar is ook een gerecht."], "in de donjon met de berenkop, bovenaan in De Berenkuil"),
    "z8_omhelm": ("Knuffelsergeant Omhelm", [
        "Armen wijd! Dit is geen oefening! Dit is nooit een oefening!",
        "Ik tel tot drie en dan laat ik los. Eén... Eén en een half...",
        "Een vriend? Dan moet ik je omhelzen. Een vijand? Dan ook. Zo zijn de regels."], "bij de landpoort van De Berenkuil"),
    "z8_bouillon": ("Tante Bouillon", [
        "Proef. Nog eens. Je lust het? Dan is het voor jou.",
        "Een recept is een gerucht.",
        "Wie honger heeft, krijgt soep. Wie geen honger heeft, krijgt een klein kommetje."], "in de burchtkeuken op het middelste terras van De Berenkuil"),
    "z8_ketting": ("Brugmeester Ketting", [
        "Trekken, niet zingen. Nou goed, zingen.",
        "Ik heb de langste brug en de kortste pauze.",
        "Hij deint. Hoe zwaarder jij, hoe groter het compliment."], "bij de kettingbrug boven de havenmond van De Berenkuil"),
    "z8_zoutbaard": ("Schipper Zoutbaard", [
        "De vis van vandaag is die van gisteren. Hij heet Piet.",
        "Vroeger was de zee natter.",
        "Ik vang er elke dag één. Dezelfde. We kennen elkaar."], "op de kade van De Berenkuil"),
    "z8_branding": ("Vuurtorenwachter Branding", [
        "Ik woon in een beer. In zijn honingpot, om precies te zijn. Het plakt.",
        "Ik doe het licht aan. Ik doe het licht uit. Het is een carrière.",
        "'s Nachts zie ik de Dassenburcht knipperen. Met een richtingaanwijzer."], "in de reuzenbeer-vuurtoren in de haven van De Berenkuil"),
    "z8_bertus": ("Oom Bertus", ["...zzz... is er nog... zzz... taart...", "...zzz... na u... zzz...", "...zzz... (hij glimlacht in zijn slaap)"],
                  "naast (en half onder) de grote tafel in de donjon van De Berenkuil"),
    # ===== De Das (before: stiff and straight) ===================================================================================
    "z8_brie": ("Ridder Brie von Bluf", [
        "(holle stem) Ik heb vandaag al drie keer gewonnen. Waarvan? Dat zeg ik niet. Uit bescheidenheid.",
        "(holle stem) Ik lig het liefst. Rechtop. Met één been vooruit.",
        "(holle stem) Een knabbel. Heerlijk. Ik bewaar hem voor later. (tik tik tik tok)"], _DASARENA),
    "z8_brie_na": ("Brie", [
        "Deze heb ik gepoetst. En deze. Ze zijn niet van mij. Dat is juist het fijne.",
        "Ik maak Uilke elk uur wakker. Met een tikje. Een zacht tikje. Ik heb het geoefend.",
        "Ringdrager? Een verre neef. Hij draagt ringen. Ik droeg er één. Dat was al te veel."], "aan zijn poetstafeltje onder het scorebord, naast Uilke"),
    "z8_streng": ("Sergeant Streng", [
        "OP HET LIJSTJE STAAT: GEZELLIG ZIJN! VEERTIEN UUR TOT VEERTIEN UUR VIJF!",
        "Ik lig niet. Ik ben op mijn LAAGST het GEVAARLIJKST!",
        "IK SCHREEUW NIET! DIT IS MIJN BINNENSTEM!"], "bij de poort van de Dassenburcht, plat op de grond"),
    "z8_streng_na": ("Sergeant Streng", [
        "(op een kussen, onder een bordje PAUZE) Ik heb pauze. Al drie weken. Ik lag altijd al. Maar nu MAG het.",
        "(heel zacht) Zo klinkt zacht dus. Dat is best wel... zacht.",
        "Op mijn lijstje staat: niks. Ik heb het afgevinkt."], "op de tribune van de Das op Het Grote Toernooiveld, op een kussen"),
    "z8_keurig": ("Ridder Keurig", [
        "Het gras is vandaag gekamd.",
        "Wij zijn gezellig. Tot vijf uur.",
        "Een knabbel. Uitstekend. Ik eet hem op. Straks. Als niemand kijkt."], "bij de poort van de Dassenburcht"),
    "z8_keurig_veld": ("Ridder Keurig", [
        "Wij kijken naar het toernooi. Wij vinden het zeer ontspannend. Kijk. Wij leunen.",
        "Het veld is niet recht. Wij hebben het gemeten.",
        "Juichen mag. Op de maat."], _DASARENA),
    "z8_recht": ("Ridder Recht", [
        "Stap vier: gapen. Haaap. Was dat goed?",
        "Wat. Vindt u. Van het weer. Ik vind er. Een wolk van.",
        "De thee is om vier uur. Precies. Dan is hij lui."], "in het theezaaltje van de Dassenburcht, op het onderste dek"),
    "z8_recht_veld": ("Ridder Recht", [
        "Ik sta niet stil. Ik rust. Rechtop.",
        "Wij zijn zeer lui. Dat staat op mijn kaartje.",
        "Dank u. Ik ben vol. Van vanochtend."], _DASARENA),
    "z8_stijf": ("Ridder Stijf", ["Dat was mijn paard.", "Ik heb geen honger. Dat was ook mijn paard.", "(hij heeft geen paard)"], _DASARENA),
    "z8_grasmat": ("Tuinman Grasmat", [
        "Niet op het gras. Het rolt.",
        "Die vogel zingt prachtig. Druk maar.",
        "Elke ochtend een gat. Elke ochtend een grasmat. Er stond een vlaggetje in. Zo klein. Ik heb het gestreken."], "in de vierkante tuin bij de Dassenburcht"),
    "z8_elf": ("Nummer Elf", [
        "Ik ben Nummer Elf. Mijn moeder noemde me Plofje, maar die naam was al bezet.",
        "Niet kijken. Nou ja. Een beetje kijken mag.",
        "Ruik jij ook soep? Ik ruik de hele dag soep. Ik denk dat ik het verzin."], "achter de Dassenburcht, bij de stutten"),
    "z8_elf_na": ("Nummer Elf", [
        "Wij gaan vandaag verliezen! Met z'n allen! Wie het eerst valt, mag kiezen wat we eten!",
        "Nummer Twaalf heeft een tweede kom gehad. Ze is in slaap gevallen. Met haar gezicht erin. Zo lief.",
        "GEFELICITEERD! Meende ik dat? ...Ja! Ik meende het! Nummer Twaalf, ik MEENDE het!"], "in de zwart-witte arena op Het Grote Toernooiveld, bij het vaandel dat scheef hangt"),
    # ===== the sword, the pension, the outposts, the forest, the strip ===========================================================
    "z8_korstje": ("Broodwacht Korstje", [
        "Niet duwen. De rij is ouder dan jij.",
        "Trekken met twee handen, niet met je tanden. Dat bordje hangt er niet voor niets.",
        "Vorig jaar ging de rij een stap vooruit. Het was een feestdag."], "bij het Zwaard in de Steen, ten noorden van het toernooiveld"),
    "z8_gloei": ("Gloei", [
        "Dit is Bets. Zij is een schaap. Zij logeert. Morgen is het Truus.",
        "Thuis mocht ik niet meer branden. Iemand had zijn vinger op de schoorsteen.",
        "Als ik groot ben ga ik terug. Dan blaas ik hem eraf. Heel beleefd."], "in kamer drie van Drakenpension Bij Tante Schubje"),
    "z8_plakpoot": ("Imkerin Plakpoot", [
        "Niet aan de deur zitten. Die plakt. Mijn oom zit er nog aan. Dag oom.",
        "Soms komt er een pootje uit de grond met een leeg potje. Ik vul het. Het pootje zwaait. Ik zwaai terug. Dat is normaal, toch?",
        "Lik maar aan de lepel. Hij is van iedereen. En hij blijft van iedereen."], "bij De Honingschuur, de buitenpost van de Beer ten westen van De Driesprong"),
    "z8_nietsaandehand": ("Wachter Nietsaandehand", [
        "Niets aan de hand. Al elf jaar. Ik heb er een medaille voor. Een echte.",
        "Zzz... niets... zzz... aan de hand...",
        "Luid de bel maar. Dan zakt er iets lekkers. Dat is ook een soort alarm."], "bij De Berenwacht, de bakstenen toren aan de kust"),
    "z8_porselein": ("Theedame Porselein", [
        "Eén klontje of twee, en een wolkje erbij,\ndan zit ik hier weer, en dan zit u bij mij.",
        "Het water is stil en de thee is nog heet.\nIk ken een mooi rijmpje, maar ben het vergeet.",
        "De pot is zo groot als een huis, zegt men wel.\nMaar is hij ook warm? Kom, en voel het maar snel."], "in Het Theepaviljoen, de buitenpost van de Zwaan aan het meer"),
    "z8_plonsveer": ("Botenbouwer Plonsveer", [
        "Dit is mijn zesde. De vorige vijf dreven voort.\nDe ene te lang, en de ander te kort.",
        "Een zwaan van wat hout en een likje met verf,\ndie vaart nog een poosje, al zit er een kerf.",
        "Stap in, hij is klaar, en hij lekt maar een beetje.\nHet water komt hoog, en dan krijg je een kleedje."], "bij Het Botenhuisje, de buitenpost van de Zwaan in het oosten"),
    "z8_blaadje": ("Uitkijkster Blaadje", [
        "(zacht) Van hieruit is iedereen klein. Dan durf ik naar ze te zwaaien.",
        "(zacht) Omlaag mag met de glijbaan. Ik gil dan altijd. Van binnen.",
        "(zacht) Vier burchten. Ik zeg ze elke avond welterusten. Op volgorde."], "boven in De Boomhut, de buitenpost van de Hert aan de weg naar het zuiden"),
    "z8_vonkstil": ("Lantaarnhoeder Vonkstil", [
        "(zacht) Elk lichtje is voor iemand. Ik vraag niet wie. Ik weet het wel.",
        "(zacht) Steek er gerust een aan. Hij brandt een dag. Dat is lang, voor een lichtje.",
        "(zacht) De bomen luisteren mee. Ze zeggen nooit iets door."], "bij De Lantaarnkapel, de buitenpost van de Hert in het noorden"),
    "z8_gepast": ("Ridder Gepast", [
        "De tol bedraagt: nul. Gepast betalen, graag. ...Uitstekend. Uw bon.",
        "De slagboom gaat open. De slagboom gaat dicht. Beide zijn in orde.",
        "Nummers worden niet herhaald. Dat zou slordig zijn."], "bij Het Tolhuisje, net voorbij de tolbrug"),
    "z8_stram": ("Schildwacht Stram", [
        "Halt. Wie daar. Ga door. Dank u. Halt.",
        "Ik sta. Dat is mijn taak. Het dienblad is voor na mijn taak.",
        "De aflossing staat op de witte streep. Als hij er staat. Hij staat er nooit."], "bij Het Schildwachthuisje aan de weg naar de Grensheuvel"),
    "z8_zoek": ("Schildknaap Zoek", [
        "Mijn meester is precies... DAAR.",
        "Die kant! Zeker weten! Ik heb een neus voor richting. Hij staat alleen achterstevoren.",
        "Al drie weken zoek ik. Ik begin warm te worden. Vooral in mijn rug."], "op de heide langs de Saffraanweg, voor de poortboog"),
    "z8_snurkema": ("Ridder Snurkema", [
        "...hij warmt mijn rug... zzz",
        "...niet roepen... zzz... hij is zo lekker bezig...",
        "...zzz... is het al... zzz... morgen geweest..."], "op de heide, drie blokken achter Schildknaap Zoek"),
    "z8_ruiltje": ("Karavaanguh Ruiltje", [
        "Tapijt voor een helm, helm voor een tapijt. Ik eindig altijd met een tapijt en een helm. Goede handel.",
        "Een helm is een pan met een mening. Mijn bultguh slaapt erin. Nou ja, haar neus.",
        "De Blikken Bultguh, zo heet dit hof. Naar haar. Ze draagt twee emmers als helm."], "op Karavaanhof De Blikken Bultguh, het rustpunt aan de Saffraanweg"),
    "z8_spoorzoek": ("Jachtmeester Spoorzoek", [
        "Ssst. Sporen. Van ons. We zijn hier al geweest. Vaak.",
        "Een listig dier, die mand. Twee oren, geen poten, en hij ruikt naar worst.",
        "De stoet is verdwaald. Maar wel netjes achter elkaar."], "in Het Jachtbos, ten zuiden van De Kroonheuvel"),
    "z8_nergens": ("Grenswacht Nergens", [
        "Tot hier is ergens. Daar is Nergens. Zo heet ik ook. Verwarrend bij het eten.",
        "Daarachter zijn bergen. Elke avond is er één top een beetje platter. Ik heb het gezegd. Ze zeggen: erosie.",
        "Die weg? Die is nog niet af. Dat zeggen ze. Ik denk dat hij gewoon lui is."], "op de Grensheuvel in het noordoosten"),
    "z8_harnas": ("Het Lege Harnas", [
        "Ik heb geen maag. Maar ik schuif graag aan.",
        "Mijn rechterbeen is even weg. Het komt zo. Het laat iemand voor.",
        "Na u. Nee... zitten. Wij zitten. Allemaal. Wat is dat fijn."], "aan de Ronde Tafel, onder De Kroonruïne"),
    # ===== the Orde van de Mol (hidden) ==========================================================================================
    "z8_graafgraaf": ("Graaf Graaf", [
        "Ik ben Graaf Graaf. Van stand én van beroep.",
        "U bent de eerste die binnenkomt door de deur. Wij gebruiken hem als raam.",
        "Wij hebben nog nooit verloren. Er was nooit iemand."], _MOL + ", in de ridderzaal"),
    "z8_graafgraaf_na": ("Graaf Graaf", [
        "Het is hier zo licht. Ik heb mijn ogen erbij opengedaan. Wat zijn jullie GROOT.",
        "PUBLIEK! Echt publiek! Ik ga even zitten. Mijn benen doen het niet van geluk.",
        "Volgend jaar weer. Schuin rechtdoor."], "bij de steekspelbaan in de grote arena van de Beer"),
    "z8_kluit": ("Jonkvrouw Kluit", [
        "Dit jaar kwamen we boven in een rij wortels. Heel goed publiek. Stil, maar groen.",
        "Ik heb alle driehonderd toernooien opgeschreven. 'Niemand. Niemand. Niemand. Wortel.'",
        "Mijn kalender begint bij één. Daarna wordt het steeds later."], _MOL + ", bij de kalender"),
    "z8_rechtdoor": ("Ridder Rechtdoor", [
        "Ik graaf altijd rechtdoor. De wereld niet. Daar zit het verschil.",
        "Links en rechts zijn voor mensen met haast.",
        "Naar het veld? Rechtdoor! Waar je dan uitkomt, is een verrassing. Ook voor mij."], _MOL + ", aan het eind van de verse gang"),
    "z8_donker": ("Hofnar Donker", [
        "Waarom lacht niemand om mijn gezichten? ...O ja. Het is hier donker.",
        "Ik ken één mop. Hij graaft.",
        "Klop klop. Wie is daar? Niemand. Al driehonderd jaar dezelfde, en hij blijft goed."], _MOL + ", bij de kijkbuis"),
    # ===== teachers (De Driesprong) =============================================================================================
    "z8_leermeester_smeden": ("Leermeester Smidguh Malie", [
        "Een harnas smeed je van buiten naar binnen. Anders zit je erin vast.",
        "Maak het ruim. Een ridder groeit. Vooral in het midden.",
        "Kom maar mee naar de werkplaats."], "bij de smidse in De Driesprong"),
    "z8_leermeester_naaien": ("Leermeester Naaiguh Draadje", [
        "Twintig gaatjes in elke riem. Eén voor elke maaltijd.",
        "Een vaandel zoom je twee keer. Eén keer voor de wind en één keer voor het oog.",
        "Kom maar mee naar de werkplaats."], "bij de smidse in De Driesprong, aan de naaitafel"),
    "z8_leermeester_brouwen": ("Leermeester Brouwguh Kroes", [
        "Een goede drank schuimt. Een betere drank lacht.",
        "Roeren tegen de klok in. Dan ben je eerder klaar dan je begon.",
        "Kom maar mee naar de ketels."], "bij de smidse in De Driesprong, bij de ketels"),
    "z8_leermeester_imkeren": ("Leermeester Imker Zoemelot", [
        "Mijn bijen dragen harnasjes. Ze prikken niet meer. Ze tikken.",
        "Akkerhoning smaakt naar haver met een zonnetje erin.",
        "Kom maar mee, dan leg ik je alles uit."], "op de markt van De Driesprong"),
}
# the bears of De Berenkuil that hug you (hq02c): the same little text, one per terrace spot
_TERRAS = ["het onderste terras", "het onderste terras", "het middelste terras", "het middelste terras", "het bovenste terras", "het bovenste terras"]
for _i, _t in enumerate(_TERRAS, 1):
    NPCS[f"z8_knuffelbeer_{_i}"] = ("Knuffelbeer", [
        "Armen wijd! Daar is er weer een!",
        "Je ruikt naar reizen. Kom hier.",
        "Wij houden hier nooit als eerste los."], f"op {_t} van De Berenkuil")
# the hungry knights of z8_s08_elf (quiet figures, only there while that quest runs)
for _i, _w in enumerate(["achter de tent van de Das op het toernooiveld", "onder de tolbrug", "bij de was van de Dassenburcht"], 1):
    NPCS[f"z8_knecht_{_i}"] = ("Een hongerig harnas", ["...", "(het harnas snuft)", "(er knort iets in het harnas)"], _w)

# after the reveal (z8_onthuld): one line or more per NPC, said instead of the idle lines
NA = {
    "z8_trompetje": ["Eén keer gelijk gehad. Eén keer! Ik heb het laten inlijsten. Er staat: 'lijst'."],
    "z8_odette": ["Een kat in een blikje, wie had dat gedacht.\nTrompetje, zo heet hij. En wij maar gelach."],
    "z8_loof": ["(zacht, tegen jou) Hoi. Ik zei het zelf."],
    "z8_meetlint": ["Het was de BURCHT! Mijn lint is onschuldig! Ik heb het excuses aangeboden."],
    "z8_babbel": ["Ik WIST het. Ik zeg nooit wat, maar ik wist het."],
    "z8_keurig": ["Ik heb geKNOEID. Op mijn harnas. Expres."],
    "z8_recht": ["(zonder helm) Ik ben bij stap elf. Die heb ik zelf bedacht: niks."],
    "z8_stijf": ["Het was mijn maag. Het was altijd mijn maag."],
    "z8_gepast": ["De tol is een knabbel. Ik geef hem. Ik ben in de war geraakt."],
    "z8_stram": ["(in een stoel, het dienblad is leeg) Halt. Wie... ach, laat maar. Kom binnen. Er is geen binnen."],
    "z8_grasmat": ["Ik heb één sprietje scheef gezet. Kijk. Daar. Ik slaap er slecht van. Heerlijk."],
    "z8_schuimkraag": ["De Das heeft weer geboekt. Veertig bedden. Ze slapen er nu IN. Ik kon ze niet wakker krijgen voor het ontbijt."],
    "z8_hinkepoot": ["De Dassenburcht heeft sinds gisteren een vast huisnummer. Ze hebben het vier keer laten zien."],
    "z8_branding": ["Hij knippert niet meer, de Dassenburcht. Wel zwaaien ze nu. Met veertig pootjes."],
    "z8_vaandelkramer": ["De Das bracht hun vaandels terug. Of ik ze scheef kon hangen. Drie scheve voor de prijs van drie!"],
    "z8_korstje": ["Boterham? Met of zonder legende?"],
    "z8_bouillon": ["Ze komen nu door de voordeur. Met hun eigen kom. Eentje had een strikje om."],
}
# after the first raid clear (z8_brie_om)
NA_RAID = {
    "z8_uilke": ["Brie maakt me elk uur wakker. Met een tikje. Het is de eerste wekker die ik aardig vind.",
                 "Wat je pakt, is op. Wat je geeft, komt altijd weer langs. Dat weet iedereen. Nou ja. Bijna iedereen.",
                 "De punten gaan naar wie achterstaat. Zo blijft het gezellig. De Das heeft er nul. Ze zijn er dolblij mee, ze hebben het ingelijst."],
    "z8_bram": ["BRIE komt elke vrijdag eten. Hij neemt niks mee naar huis. We stoppen het in zijn helm."],
    "z8_loof": ["(zacht) Als die Duim komt, zit hij hier aan tafel of hij staat buiten. Maar hij komt niet aan Brie.", "(zacht, tegen jou) Hoi. Ik zei het zelf."],
    "z8_brie_na": ["Ik heb ze alles geleerd wat ik weet over winnen. Dat was niks. Dat kwam goed uit."],
}
