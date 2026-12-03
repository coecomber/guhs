"""Zone 10 De Holle Berg, slice verhaal: the people (VERHAAL10 13): id -> (name, 3 idle lines, WHERE), and their lines for later:
NA_HART (after hq06, flag zone10_hart), NA_RAID (after the first raid clear, flag zone10_duim_om), NA_KLAAR (after hq08, zone10_klaar).
Read by tools/features/vadsrijk_zone10_verhaal.py. Dutch; no long dashes. Mika's are named after a cheese.
"""

_ONDERDAK = "in Onderdak, de holstad net binnen de poortmond van De Holle Berg"
_GLIM = "in De Glimgrot, de hal met het ondergrondse meer"
_DIEP = "in Dieptal, de diepe kom met de vijf terrassen"
_RIJK = "in Het Vergeten Rijk, onder Dieptal"
_KATH = "in De Kristalkathedraal, de grootste hal van de berg"
_PERS = "op de kade van De Grote Pers"
_POORT = "in de hal van De Grenspoort, helemaal in het oosten van de berg"

NPCS = {
    # ===== hal 1 Onderdak ==========================================================================================================
    "zone10_knus": ("Kommandant Knus", [
        "(breit) Ik luister. Ik brei. Allebei met mijn handen.",
        "Plan? Het plan is: iedereen warm. Daarna zien we wel.",
        "(breit drie steken) Niemand slaapt hier koud. Dat is de enige regel. De rest is soep."],
        "in het Breihuis in Onderdak, het hoofdkwartier van het verzet"),
    "zone10_dichtbij": ("Poortwachter Dichtbij", [
        "Halt! ...Ach, kom maar. Je hebt een eerlijk gezicht. En een soepgezicht.",
        "Ik bewaak de muur. De muur bewaakt mij. Het is wederzijds.",
        "Het wachtwoord? Dat weet ik. Het ligt op het puntje van mijn tong. Het smaakt naar... iets warms."],
        "op de verzetsmuur net binnen de poortmond van De Holle Berg"),
    "zone10_kolenpan": ("Kokkin Kolenpan", [
        "Linksom roeren. Rechtsom is voor mensen met haast.",
        "Er is altijd nog. Ik zorg dat er altijd nog is.",
        "Wie wil er nog? ...Ik vraag het niet aan jou. Ik vraag het aan de pan. De pan wil altijd nog."],
        "bij De Soepketel, de soepkeuken van Onderdak"),
    "zone10_wolsok": ("Waardin Wolsok", [
        "Een bed? Ze zijn allemaal vol. Maar er is altijd nog een bed. Ik leg er dan een tweede deken op.",
        "Ik tel de dekens 's avonds. Er zijn er altijd een paar weg. Vleermuizen.",
        "Het Onderdekentje. Zo heet de herberg. Ook omdat je eronder ligt. Onder een dekentje. Snap je?"],
        "in herberg Het Onderdekentje in Onderdak"),
    "zone10_moos": ("Mager Moos", [
        "Wij liepen drie weken. Pikkie liep twee. Ik droeg haar de derde. Ze is licht. Te licht.",
        "In het oosten zeggen ze geen goedemorgen. Ze zeggen: is het al op? Ze bedoelen het eten.",
        "Ik heb hier mijn eerste warme kom in een jaar gehad. Ik heb hem niet opgegeten. Ik heb hem eerst een uur vastgehouden."],
        "in De Vluchthoek in Onderdak, bij de stapelbedden aan de oostkant"),
    "zone10_dunnetje": ("Oma Dunnetje", [
        "In het oosten zie je geen kleur. Hier kan ik er niet genoeg van krijgen. Kijk, die sok. Oranje.",
        "Ik heb mijn hele leven niet gezongen. Hier wel. Vals. Iedereen klapt.",
        "Ik zit hier in het licht. Daglicht. Dertig stappen ver komt het. Ik zit op stap negenentwintig."],
        "in de poortmond van De Holle Berg, waar het daglicht ophoudt"),
    "zone10_pikkie": ("Pikkie", [
        "Flapoor is niet grijs. Hij is moe.",
        "Ik heb een deken. Hij is van mij. Voor altijd. Dat zei de meneer.",
        "(rolt zich op in haar deken) Ik ben een rolletje. Rolletjes hebben het nooit koud."],
        "in De Vluchthoek in Onderdak"),
    "zone10_wisselpost": ("Postguh Wisselpost", [
        "In een berg is elk adres onder de grond. Dat scheelt zoeken. Het kost wel klimmen.",
        "Plat? Dan is hij van de Pers. Alles daar is plat. Ook de grappen.",
        "Mijn helmlampje is mijn postcode. Waar het schijnt, daar bezorg ik."],
        "bij het postkantoortje in Onderdak"),
    "zone10_bertrand": ("Bertrand", [
        "Binnen is het te warm. Ik ben het niet gewend. Ik was vroeger koud, weet je. Heel lang.",
        "Ze hebben mijn naam op de muur gezet. OOK JIJ NIET, BERTRAND. Ik ben beroemd.",
        "Ik slaap buiten. Met mijn slaapzak. Die heet ook Bertrand. Dat is makkelijk roepen."],
        "buiten bij de poortmond van De Holle Berg, naast de deurmat"),
    "zone10_kwartiermeester": ("Kwartiermeester Kraantje", [
        "Eén knipoog en je bent thuis. De berg blijft gewoon staan, die wacht wel.",
        "Elk prikje op mijn kaart is een huisje. Het Knuffelkwartier staat er vol mee.",
        "Thuis is waar je sokken liggen. Hier liggen ze overal. Dus je bent overal thuis."],
        "op het plein van Onderdak"),
    "zone10_bank": ("Bankier Kluisje", [
        "Uw geld ligt veilig. Onder een berg. Veiliger wordt het niet.",
        "Ik zit op de kluis. Dan weet ik zeker dat hij er nog is.",
        "Rente? Die krijgt u. In sokken. Nee, grapje. In munten."],
        "bij de bank van Onderdak, op een kluis"),
    "zone10_kramer": ("Kramer Breiwol", [
        "Lampjes, wol, lampjes van wol! Die laatste werken niet.",
        "Alles wat warm is, verkoop ik. Behalve soep. Soep is gratis. Dat zegt Knus.",
        "Een bolletje wol per dag houdt de kou op afstand. Zegt mijn moeder. Zij is een schaap."],
        "bij de marktkraam op het plein van Onderdak"),
    "zone10_leermeester_smeden": ("Leermeester Aambeeld", [
        "Smeden in een berg? Natuurlijk. Hier is alles al heet, behalve de mensen.",
        "Ik leer je slaan. Op ijzer. Nooit op iets anders.",
        "Een goede hamer weet zelf waar hij moet landen. Jij hoeft alleen te tillen."],
        "bij het smidsje op het plein van Onderdak"),
    "zone10_leermeester_koken": ("Leermeester Pollepel", [
        "Koken leer je van Kolenpan. Ik leer je het boodschappenlijstje.",
        "Linksom, zegt Kolenpan. Ik zeg: eerst aansteken.",
        "In een berg kook je met wat er is. Er is veel soep."],
        "bij De Soepketel in Onderdak"),
    # ===== hal 2 De Glimgrot =======================================================================================================
    "zone10_duister": ("Schipper Duister", [
        "Licht uit. Ja, ook dat lichtje. Ja, ook je ogen. Grapje. Een beetje.",
        "Ik vaar al dertig jaar naar het oosten. Ik ben er nog nooit uitgestapt. Dat is de truc.",
        "Je ziet me pas als ik praat. Nu zie je me. Zie je wel."],
        "op De Duistere Steiger, de smokkelhaven aan de zuidoever van " + _GLIM[3:]),
    "zone10_ploeter": ("Smokkelaarster Ploeter", [
        "Ik ben de snelste! Nou ja. De kleinste. Dat lijkt op elkaar in het donker.",
        "Mijn roeispaan is twee keer zo lang als ik. Dan kom je twee keer zo ver.",
        "Mijn lampje gaat nooit uit. Ik houd het heel stevig vast. Ook als ik slaap."],
        "op het Vleermuizeneiland, midden in het meer van De Glimgrot"),
    "zone10_glimoog": ("Visser Glimoog", [
        "Een glimvis bijt niet. Hij geeft. Licht. Je moet hem niet ophangen, je moet hem lenen.",
        "Ik vis al veertig jaar dezelfde vis. Hij weet het. Hij komt expres.",
        "Mijn vergrootglas is voor de vis. Dan ziet hij mij ook eens groot."],
        "op De Duistere Steiger in De Glimgrot"),
    "zone10_dauwtje": ("Kweekster Dauwtje", [
        "Paddenstoelen zijn verlegen. Ze gloeien alleen als niemand kijkt. Dus kijk ik de andere kant op. Heel de dag.",
        "Op mijn hoed woont een wormpje. Of andersom.",
        "Sporen zaaien is net als wensen doen. Je ziet er eerst niks van."],
        "in het Zwammenwoud, het gloeiende paddenstoelenbos op de noordwestoever van De Glimgrot"),
    "zone10_scharrel": ("Ome Scharrel", [
        "Knip. Wie is daar? Knip. Sorry. Dat doen mijn scharen vanzelf als ik zenuwachtig ben.",
        "Ik zie niks. Ik voel alles. Jij voelt aardig.",
        "Ik verzamel kiezels. Glimmende. Ik kan ze niet zien, maar ze voelen glimmend."],
        "onder De Duistere Steiger in De Glimgrot, tussen de palen"),
    "zone10_kaarsvet": ("Kelderguh Kaarsvet", [
        "Hier zie je je eigen adem niet. Dus ademen we hard. Dan weten we dat we er nog zijn.",
        "Eén lampje per kelder. Meer niet. Meer valt op. Eén is genoeg om te weten dat iemand aan je denkt.",
        "Er druppelt was op mijn jas. Dat is mijn agenda. Elke druppel een dag."],
        "in de eerste verzetskelder bij De Uitmond, aan de Keizerkant van de berg"),
    "zone10_vlerk": ("Moeder Vlerk", [
        "Ondersteboven zie je alles beter. Ook dat iedereen het koud heeft.",
        "Neem de jongste maar. Hij hangt toch al aan je.",
        "Mijn kinderen nemen alles mee wat warm is. Dat hebben ze van mij. Sorry."],
        "ondersteboven aan het Vleermuizeneiland in De Glimgrot"),
    # ===== hal 3 Dieptal ===========================================================================================================
    "zone10_pikhouweel": ("Ploegbaas Pikhouweel", [
        "Plan één: kandij. Plan twee: zitten. Plan drie: soep. Plan drie werkt altijd.",
        "Ik heb een hekel aan hoofdletters. Ze maken alles zwaar.",
        "Mijn vlechten zitten met touw vast. Anders hakken ze mee."],
        "in het ploeghuis op terras 82 van Dieptal"),
    "zone10_bikkel": ("Oude Bikkel", [
        "WAT? O. Ja. Schacht dertien. Daar praten we niet over. WAT? Ja, nu wel.",
        "Mijn opa zei voor elke hap: wie wil er nog. Iedereen lachte. Ik lach niet meer.",
        "Mijn lampje heeft een barstje. Daar komt het licht het best uit."],
        "in het ploeghuis op terras 82 van Dieptal, bij De Gelukswand"),
    "zone10_bikkel_rijk": ("Oude Bikkel", [
        "Opa had gelijk. Ik zeg het nog maar een keer. Opa had gelijk.",
        "Ik ben door een kier gekropen. Op mijn negentigste. Er zit stof in mijn baard.",
        "Kijk ze zitten. Zes koningen. En geen soep."],
        "in Het Vergeten Rijk, onder aan de vergeten trap"),
    "zone10_hamerteen": ("Smid Hamerteen", [
        "Valsspelen is als je iets pakt. Dit is geven van de verkeerde soort.",
        "Mijn aambeeld heeft een deuk. Het is mijn beste vriend. Vrienden hebben deuken.",
        "Eén arm voor de hamer, één arm voor de rest. De rest is minder werk."],
        "in de smidse op terras 70 van Dieptal"),
    "zone10_mozzarel": ("Opzichter Mozzarel", [
        "Ik zie niks. Ik ben opzichter, maar ik zie heel slecht. Expres.",
        "Zeg niks tegen de Boorbaas. Hij heeft gaten in zijn plannen, maar niet in zijn oren.",
        "(bekijkt een muur) Mooie muur. Ik kijk heel lang naar deze muur."],
        "bij de karren op terras 70 van Dieptal"),
    "zone10_emmentaler": ("Boorbaas Emmentaler", [
        "Volgens mijn klembord... (kijkt door een gat) ...staat hier eigenlijk niks.",
        "De Meter wacht! Met een hoofdletter!",
        "Dubbel kristal. Dat is het plan. Het plan heeft een gat. Dat is normaal."],
        "op terras 82 van Dieptal, bij het ploeghuis"),
    "zone10_emmentaler_na": ("Boorbaas Emmentaler", [
        "Ik maak gaten dicht. Het is moeilijker dan gaten maken. Maar het voelt heler.",
        "Mijn klembord heeft nog steeds gaten. Ik laat ze zitten. Als herinnering.",
        "Ik heb een emmertje. Er zit gloeimos in. Dat is mijn nieuwe plan."],
        "op de zuidrand van De Kristalkathedraal, bij het kampvuur"),
    "zone10_kiezelbaard": ("Mijnkoning Kiezelbaard", [
        "Ik hield het dicht. Dat is ook een soort graven. Andersom.",
        "Eén, twee, hak. Dat heb ik bedacht. Het was eerst een slaapliedje.",
        "Ik tel niet zo goed meer. Ik tel alleen tot hak."],
        "in het ploeghuis op terras 82 van Dieptal, naast Oude Bikkel"),
    "zone10_remmeloos": ("Lorriemeester Remmeloos", [
        "Remmen is voor later. Later is beneden.",
        "Ik ben nooit gevallen. Ik ben wel heel vaak heel snel neergekomen.",
        "Mijn haar staat naar achteren. Dat is niet de wind. Dat is de schrik."],
        "bij de lorrietoren op terras 94 van Dieptal"),
    "zone10_piekeltje": ("Mijnwerker Piekeltje", [
        "Hij zong altijd als het goed ging. Nu zingt hij niet. Dus het gaat niet goed. Hij heeft gelijk. Dat is het vervelende.",
        "Een kanarie in de mijn is een soort weerbericht. Met veertjes.",
        "Ik draag hem op mijn rug. Dan zit hij hoog. Dan ziet hij het eerst."],
        "op terras 58 van Dieptal, niet ver van de dichte Schacht 13"),
    "zone10_koor": ("Het Dieptalkoor", [
        "Eén, twee, hak! Eén, twee, soep!",
        "Wij zingen al driehonderd jaar hetzelfde lied. Hij wordt steeds beter. Hij is bijna af.",
        "Vals is ook een toon. Wij hebben er veel."],
        "op terras 82 van Dieptal, naast het ploeghuis"),
    # ===== hal 4 Het Vergeten Rijk =================================================================================================
    "zone10_nogsteeds": ("Wachter Nogsteeds", [
        "Halt. Wie. Daar. ...Ach. Dat vroeg ik gisteren ook. Of was dat in de vorige eeuw?",
        "Ik ben wachter. Ik wacht. Waarop weet ik niet meer, maar ik doe het heel goed.",
        "Ik sta hier sinds het ontbijt. Welk ontbijt weet ik niet meer."],
        "in Het Vergeten Rijk, voor de Eerste Koning aan het noordwesteind van de laan"),
    "zone10_stoffer": ("Juffrouw Stoffer", [
        "PAS OP DE VLOER! ...Sorry. Ik ben vooral boos op mijn eigen schoenen.",
        "Een gat in een boek doet pijn. In mijn tanden.",
        "Ik zit hier al elf weken. Ik heb het eten ingedeeld. Ik ben bij de kruimels."],
        "in Het Vergeten Rijk, bij haar lessenaar aan het begin van de laan"),
    "zone10_galmvijf": ("Echootje Galmvijf", [
        "Hallo-hallo-allo-lo. Sorry. Hallo.",
        "Wij zeggen alles na. Zeg eens iets aardigs. Dan hebben wij ook eens wat aardigs.",
        "Wie wil er nog-nog-og-og. Dat zeggen de koningsvoeten. Al heel lang."],
        "in Het Vergeten Rijk, zwevend bij de voeten van de Eerste Koning"),
    "zone10_poortbeeld_1": ("Het eerste poortbeeld", [
        "Een raadsel! Wij hebben er één! Al negenhonderd jaar dezelfde! Hij is nog heel goed!",
        "Ik ben een hoofd. Alleen een hoofd. Dat scheelt broeken.",
        "Mijn raadsel gaat over geven. Dat is een tip. Zeg niks tegen de anderen."],
        "in Het Vergeten Rijk, boven de eerste oude poort op de zijvloer"),
    "zone10_poortbeeld_2": ("Het tweede poortbeeld", [
        "Een raadsel! Wij hebben er één! Al negenhonderd jaar dezelfde! Hij is nog heel goed!",
        "Ik ben het slimste hoofd. De andere twee zijn ook het slimste.",
        "Iets is vol als het leeg is. Dat is geen raadsel. Dat is een hint. Oeps."],
        "in Het Vergeten Rijk, boven de tweede oude poort op de zijvloer"),
    "zone10_poortbeeld_3": ("Het derde poortbeeld", [
        "Een raadsel! Wij hebben er één! Al negenhonderd jaar dezelfde! Hij is nog heel goed!",
        "Achter mij is de voorraadkamer. Er ligt niks. Dat is ook iets.",
        "Mijn raadsel is het moeilijkste. Want het antwoord maakt niet uit."],
        "in Het Vergeten Rijk, boven de derde oude poort, achter de Eerste Koning"),
    # ===== hal 5 De Kristalkathedraal ==============================================================================================
    "zone10_zoemtoon": ("Hartwachtster Zoemtoon", [
        "Mmmmm. Dat is een A. Het hart is een A. Alles hier is een A, als het goed gaat.",
        "Ik zong elke ochtend. Het zoemde terug. Zo wisten we het allebei.",
        "Mijn stemvork is zo groot als ik. Hij zingt beter. Dat mag."],
        "op de zuidrand van De Kristalkathedraal, tussen de kristallen"),
    "zone10_parmezaan": ("Boorknecht Parmezaan", [
        "Ik rasp alles. Ook mijn eigen geduld.",
        "Harder boren. Dat is het enige wat ik weet. Ik ben hard.",
        "Mijn pak is te groot. Ik groei er nog in. Zegt de Boorbaas."],
        "bij de eerste boortoren op de rand van De Kristalkathedraal"),
    "zone10_ricotta": ("Boorknecht Ricotta", [
        "Ik boor... zzz... ik boor...",
        "Is het al pauze? Het voelt als pauze. Alles voelt als pauze.",
        "Ik ben zacht. Een zachte boor. Die boort niet goed. Gelukkig."],
        "bij de tweede boortoren op de rand van De Kristalkathedraal"),
    "zone10_feta": ("Boorknecht Feta", [
        "Ik val bijna uit elkaar. Dat is mijn smaak.",
        "Ik ben zenuwachtig. De boor ook. We trillen samen.",
        "Brokkelen is ook een vak. Ik ben er heel goed in."],
        "bij de derde boortoren op de rand van De Kristalkathedraal"),
    "zone10_kristalreus": ("De Kristalreus", [
        "Niet... in... mijn... teen.",
        "Ik slaap. Ik droom van Wiewil. Hij zong voor mij. Valser dan jullie.",
        "(snurkt in mineur)"],
        "in de nis van De Kristalreus, aan de noordwestrand van De Kristalkathedraal"),
    # ===== hal 6 De Grote Pers =====================================================================================================
    "zone10_drukduim": ("Maarschalk Drukduim", [
        "Ik. Zie. Alles. Wat. Langs. Komt. En. Weeg. Het.",
        "Een deur. Kiest niet. Een deur. Is dicht.",
        "Ik heb. Iets. Vastgehouden. Het was. Zacht. Ik wil. Het. Nog. Eens."],
        "op de kade van De Grote Pers, naast de koekjespers"),
    "zone10_drukduim_poort": ("Maarschalk Drukduim", [
        "Ik. Hou. Hem. Nog. Steeds.",
        "Wie. Erdoor. Wil. Mag. Erdoor. Ik. Kies. Dat.",
        "Mijn sokken. Zijn. Warm. Zeg. Dat. Tegen. Knus."],
        "in de grote poort van De Grenspoort, met zijn schouder tegen de deur"),
    "zone10_knarsbeen": ("Knokkel Knarsbeen", [
        "KNARS. Pardon. Dat was mijn knie. KNARS. Dat ook.",
        "Ik bedien de Pers al veertig jaar. Hij mij ook.",
        "(met een oliekannetje) Ik smeer ze. Elke dag. Ze knarsen nu van plezier."],
        "op de kade van De Grote Pers"),
    "zone10_kwark": ("Klerk Kwark", [
        "Heer zegt... (schrijft) ...punt. Heer zegt... punt. Heer, u zegt veel punten.",
        "Ik voer de Maarschalk met een lange lepel. Hij zegt nooit dank je. Hij kan het niet. Hij knikt. Dat is genoeg.",
        "Mijn pen is groter dan ik. We schrijven samen."],
        "op de kade van De Grote Pers, met een postzak"),
    "zone10_persknecht": ("Persknecht Platvoet", [
        "Halt. Bent u. Grauw?",
        "Ik druk alleen. Ik heb het nooit anders geleerd.",
        "Ik sta hier op wacht. Wat er niet langs mag, weet ik niet. Dus mag alles langs."],
        "op de kade van De Grote Pers"),
    "zone10_fluister": ("Verzetsheraut Fluister", [
        "(fluistert) Hallo. Ik praat zacht. Dat moet hier.",
        "(fluistert) Ik juich ook zacht. Hoera. Hoor je dat? Nee? Goed zo.",
        "(fluistert) De Pers hoort alles. Behalve fluisteren. Daar is hij te groot voor."],
        "bij de ingang van De Grote Pers, op de kade"),
    "zone10_hendel": ("Wachtmeester Hendel", [
        "Op het kussen staan. Ik heb het zelf neergelegd. Het eerste wat ik ooit niet platdrukte.",
        "Ik was Persknecht. Nu ben ik wachtmeester. Van een kussen.",
        "Een kussen drukt terug. Heel zacht. Dat wist ik niet."],
        "bij de ingang van De Grote Pers, naast het kussen op de kade"),
    "zone10_salamandertje": ("Een verdwaald salamandertje", [
        "(piept) Pfff. Warm. Maar niet gezellig.",
        "(kijkt naar de lava) Mama?",
        "(volgt je met zijn ogen, heel hoopvol)"],
        "op de kade van De Grote Pers, bij de trap naar de lavagracht"),
    # ===== hal 7 De Grenspoort ======================================================================================================
    "zone10_klepje": ("Luikwachter Klepje", [
        "Ik heb niks gezien. Ik zie nooit wat. Ik ben de slechtste kijker van het hele Keizerrijk. Daarom zetten ze me hier.",
        "Mijn verrekijker heeft geen lens. Dan zie ik ook niks als ik wel kijk. Dat is eerlijk.",
        "Het luikje is voor iedereen. Het is maar een luikje. Het luikje doet niet moeilijk."],
        "bij het kattenluik onder in De Grenspoort"),
    "zone10_steil": ("Geitenhoeder Steil", [
        "Naar boven is makkelijk. Iedereen kan naar boven. Naar beneden, daar zit het vak in.",
        "Mijn hoed zit aan een touw. Anders waait hij naar boven. Alles wil hier naar boven.",
        "Een bok mekkert niet voor niks. Hij mekkert omdat hij hoog staat en niet meer weet waarom."],
        "op de noordoostflank van De Holle Berg, buiten De Grenspoort"),
}

# lines for after hq06 (the heart is pink again)
NA_HART = {
    "zone10_kolenpan": ["Er is altijd nog. Nu ook in de berg zelf. Voel je dat? Het is warmer."],
    "zone10_pikhouweel": ["Tweehonderd karren echte kristal. Weggegeven. We zijn nog nooit zo rijk geweest."],
    "zone10_bikkel": ["Ik ben door een kier gekropen. Op mijn negentigste. Ik ga het nooit meer doen. Ik doe het morgen weer."],
    "zone10_mozzarel": ["Ik heb ontslag genomen. Ik ben nu lunchbrenger. Ik zie ALLES. En ik mag het zien."],
    "zone10_zoemtoon": ["Hij zoemt terug. Hij zoemt zelfs als ik niet zing. Dat is nieuw. Dat is vriendschap."],
    "zone10_parmezaan": ["(op een bankje) We doen niks meer. We hebben het nog nooit zo druk gehad."],
    "zone10_ricotta": ["(op een bankje) We doen niks meer. We hebben het nog nooit zo druk gehad. ...zzz"],
    "zone10_feta": ["(op een bankje) We doen niks meer. We hebben het nog nooit zo druk gehad. Ik brokkel van geluk."],
    "zone10_nogsteeds": ["Ik zit. Ik ben nog nooit zo goed afgelost. Ook niet door iemand die bleef."],
    "zone10_stoffer": ["Ik ga het ze voorlezen. In de Raadszaal. Langzaam. Met plaatjes."],
    "zone10_duister": ["(in het licht, met haar ogen dicht) Zo is het dus. Licht. Het is... veel."],
    "zone10_ploeter": ["Ik vaar weer! Met een vleermuis als lantaarnhouder. Hij heet Warm."],
    "zone10_scharrel": ["Ik heb een baan! Ik knip netten! De netten van de slechteriken! Knip! Met plezier!"],
    "zone10_moos": ["Ik heb vanochtend twee keer ontbeten. Ik schaam me een beetje. Een heel klein beetje."],
    "zone10_kiezelbaard": ["Ze hakken nu op mijn maat. Ik zeg niks. Ik tik alleen mee."],
}
# lines for after the first clear of De Grote Pers
NA_RAID = {
    "zone10_knus": ["De Duim kwam sokken halen. Zelf. Hij vroeg het. Met punten ertussen. Ik heb er tien gemaakt."],
    "zone10_kolenpan": ["Soep maakt alles los. Ringen, ruzies, knopen. Gewoon soep."],
    "zone10_pikkie": ["Die grote meneer had mijn knuffel vast. Hij huilde een beetje. Ik ook. Toen lachten we."],
    "zone10_kwark": ["Ik sorteer de post opnieuw. Nu met de goede kant boven."],
    "zone10_knarsbeen": ["(met een oliekannetje) Ik smeer ze. Elke dag. Ze knarsen nu van plezier."],
    "zone10_persknecht": ["(buigt zo laag dat hij plat op de grond ligt) Plat. Uit. Respect."],
    "zone10_fluister": ["(fluistert) Je mag altijd nog eens. Oefenen met een Pers die meedoet. Dat is heel gezellig. Zacht gezellig."],
    "zone10_drukduim": ["Ik kan. Drukken. Dat. Is alles. Wat ik. Kan. Dus. Druk ik. Koekjes."],
}
# lines for after hq08 (the door is open)
NA_KLAAR = {
    "zone10_knus": ["(breit) Wie wil er nog? ...IK! Dat roepen ze hier nu elke dag. Ik heb het niet bedacht. Ik heb het wel goedgekeurd."],
    "zone10_klepje": ["Er kwamen er vanochtend zeven door. Ik zag ze niet. Ik heb ze wel thee gegeven."],
    "zone10_dichtbij": ["Halt! ...Ach, jij bent het. Hallo, eh... Bertus. Nee. Berend. Kom maar."],
    "zone10_dunnetje": ["Er kwamen er weer drie door het luikje. Ze zagen die sok. Oranje. Ze moesten huilen. Ik ook."],
}
