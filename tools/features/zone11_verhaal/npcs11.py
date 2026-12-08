"""Zone 11 Het Keizerrijk, slice verhaal: the people (VERHAAL11 13): id -> (name, 3 idle lines, WHERE), and their lines for later:
NA_RING[n] (after ring n is freed: zone11_ring<n>_vrij), NA_RAID (after the first raid clear, zone11_raid), NA_KLAAR (after the finale,
keizer_verslagen). The "_na" ids are the second figure of a two-set NPC (entity tag zone11_set:<ring>:na; the kleur slice shows each set
to the right viewers); a click on it counts as the NPC itself (Z11Guh.npcId). Read by tools/features/vadsrijk_zone11_verhaal.py.
Dutch; no long dashes. Mika's are named after a cheese.
"""

_KELDER = "in De Kaarskelder, de kelder van Kaarsvet naast De Uitmond"
_ZUCHT = "in Zuchtdorp, het eerste dorp achter De Grenspoort"
_GRAUW = "in Grauwbroek, het slootjesdorp in de polder"
_STIL = "in Stilleveen, het grootste dorp, op het dorpsplein"
_HOEVE = "op Holle Hoeve, het boerenerf tegen De Grauwe Kammen"
_BUIS = "in Kamp Lekke Buis, het verzetskamp in een lege Vadsleiding"
_STAD = "in Grauwhoven, de grauwe hoofdstad achter de tweede muur"
_TREE = "in Kamp Laatste Tree, op een overloop van De Hongertrappen"
_POORTKAMER = "in De Poortkamer, achter De Duimpoort van Burcht Nooitgenoeg"
_RAND = "aan de rand van de volle Schaal, bij het kampvuur"

NPCS = {
    # ===== ring I De Bezette Dorpen =================================================================================================
    "zone11_kaarsvet": ("Kelderguh Kaarsvet", [
        "Hier zie je je eigen adem niet. Dus ademen we hard.",
        "Eén lampje per kelder. Meer valt op.",
        "(ze poetst het glas van een lampje) Een lampje is klein. Daarom zie je het pas als het donker is. Daarom werkt het."],
        _KELDER),
    "zone11_kramer": ("Kelderkramer Lontje", [
        "Wat wil je? Kaarsjes, lucifers, een deken met maar twee gaten. Alles gesmokkeld. Alles eerlijk.",
        "Ik verkoop in het donker. Dan ziet niemand de prijs. Ook ik niet.",
        "Soep is gratis. Dat staat nergens. Het is gewoon zo."],
        _KELDER),
    "zone11_leermeester_koken": ("Kookmoeder Walm", [
        "In een kelder kook je zacht. Geur trekt naar boven. Boven ruiken ze mee.",
        "Een pan soep is een lampje voor je buik.",
        "Pak een lepel. Proef. Nee, niet zo. Met je ogen dicht. Ja."],
        _KELDER),
    "zone11_ploeter": ("Smokkelaarster Ploeter", [
        "Ik vaar heen en weer. Meestal heen. Terug is saai.",
        "Mijn roeispaan is twee keer zo lang als ik. Daarom roei ik twee keer zo hard.",
        "Zakken in een boot hebben altijd een gat. Dat is de wet van de boot."],
        "aan De Uitmond, bij de smokkelboot onder de overhang"),
    "zone11_opa_zucht": ("Opa Zucht", [
        "Pfff. Niet in de pomp. Nooit in de pomp.",
        "Ik heb er zevenhonderd. Ik bewaar ze voor iets moois.",
        "(houdt zijn adem in, zijn wangen worden rond) ...Nog niet. Nog niet."],
        "op het bankje bij de dorpspomp van Zuchtdorp"),
    "zone11_opa_zucht_na": ("Opa Zucht", [
        "Ik giechel. Op mijn leeftijd. Het klinkt als een fietspomp. Ik vind het prachtig.",
        "Ik sta. Ik heb veertig jaar gezeten. Staan is hoger. Je ziet meer.",
        "Zevenhonderd zuchten. Ik heb er één gebruikt. Voor een liedje. De rest bewaar ik nog. Voor nog meer liedjes."],
        "bij de dorpspomp van Zuchtdorp"),
    "zone11_edammer": ("Dorpsteller Edammer", [
        "Eén. Dat ben jij. Twee. Dat ben jij weer, ik tel dubbel, voor de zekerheid.",
        "Alles moet kloppen. Niks klopt. Dus tel ik harder.",
        "(hij likt aan zijn potlood) Zucht. Zucht. Halve zucht. Die telt niet."],
        "bij de dorpspomp van Zuchtdorp, met zijn boekje"),
    "zone11_edammer_na": ("Dorpsteller Edammer", [
        "Ik heb pannenkoeken gebakken. Ik heb ze geteld. Elf. Ik heb ze opgegeten. Nul. Het klopt!",
        "Mag ik u tellen? Gewoon. Voor de gezelligheid. Eén. Dank u.",
        "(hij bladert in het kookboek) Driehonderd gram bloem. Een kluitje boter. Ik ken het uit mijn hoofd. Ik lees het toch."],
        "een eindje van de pomp van Zuchtdorp, met een kookboek"),
    "zone11_tuitje": ("Tuitje", [
        "Ik heb een rood sokje. Niet verder vertellen. Het is verboden. Het is mijn lievelingskleur.",
        "Rekenen kan ik al. Twee muisjes plus nul kruimels is twee dunne muisjes.",
        "Mijn neefjes wonen in Kruimelkuil. Daar ren ik soms heen. Met mijn ogen dicht. Ik weet de weg."],
        "bij de dorpspomp van Zuchtdorp"),
    "zone11_oma_plooi": ("Oma Plooi", [
        "Wat zeg je? Een brief? Lees jij maar. Mijn ogen zijn met pensioen.",
        "Mijn kleindochter heette Mientje. Heet. Ze heet Mientje.",
        "Ik eet één keer per dag. Het is een kleine keer."],
        _GRAUW),
    "zone11_vlot": ("Vrouw Vlot", [
        "In Grauwbroek staat het water tot je knieën en de moed tot je enkels.",
        "Ik vaar met mijn net de sloten door. Ik vang niks. Ik vang nieuws.",
        "Laarzen tot je oksels. Dan kan alles. Behalve gaan zitten."],
        "bij de slootjes van " + _GRAUW[3:]),
    "zone11_strijk": ("Muzikant Strijk", [
        "Ik speel al twintig jaar zonder snaren. Het is heel stil. Mensen klappen toch. Uit beleefdheid.",
        "Stilleveen had een eigen liedje. De kraaien hebben het. Ik wil het terug.",
        "(hij strijkt over niks) Hoor je dat? Nee? Dat is de bedoeling niet."],
        _STIL),
    "zone11_bel": ("Herderin Bel", [
        "Ik bel en ze komen niet. Ik bel harder en ze komen nog steeds niet. Ik heb nu oorpijn.",
        "Een schaap dat niet blaat, is een wolkje op poten. Een droevig wolkje.",
        "(ze rinkelt haar koebel) Tingeling. ...Niks. Altijd niks."],
        _HOEVE),
    "zone11_voor": ("Boer Voor", [
        "Een voor is een rechte lijn in de grond. Ik heb er nooit een recht gekregen. Hij heet toch zo.",
        "Een os die niks trekt, is een heel dure stoel.",
        "(hij kijkt door het gat in zijn hoed) Daar boven is de lucht. Grauw. Net als altijd. Ik kijk toch."],
        _HOEVE),
    "zone11_bertrand2": ("Bertolt", [
        "Binnen is te warm. Buiten is te koud. Ik slaap in de deuropening. Dat is eerlijk.",
        "Mijn broer woont in een berg. Hij slaapt ook buiten. Het zit in de familie. Koud zit in de familie.",
        "Mijn slaapzak heet Bertolt. Net als ik. Dan weet ik altijd wie er wakker is."],
        "voor een deur in Zuchtdorp, in zijn slaapzak"),
    "zone11_moos": ("Mager Moos", [
        "Het derde huisje. De deur met de deuk. Het staat er nog. Wij ook.",
        "Opa Zucht heeft om onze namen heen gepoetst. Elke dag. Ik heb hem een knuffel gegeven. Hij zuchtte niet eens.",
        "Ik ben al een beetje ronder. Pikkie zegt het. Pikkie zegt alles."],
        "bij het derde huisje van Zuchtdorp, de deur met de deuk"),
    "zone11_pikkie": ("Pikkie", [
        "Flapoor zit op het dak. Hij wilde het zien.",
        "Ons huis ruikt naar thuis. Dat wist ik niet meer.",
        "Ik heb een deken uit Onderdak. Hij is nu een dakdeken. Voor Flapoor."],
        "bij het derde huisje van Zuchtdorp"),
    # ===== ring II De Pompgordel ==================================================================================================
    "zone11_pikhouweel": ("Ploegbaas Pikhouweel", [
        "Plan één: kijken. Plan twee: kranen. Plan drie: soep. Plan drie werkt altijd.",
        "Een buis is ook maar een gat met een rand.",
        "(tik tik met haar houweel) Hoor je dat? Hol. Alles is hier hol. Ik word er zenuwachtig van."],
        _BUIS),
    "zone11_lekje": ("Pompwachter Lekje", [
        "Ik heb veertig jaar op een knop gedrukt. Hij heet AAN. Er is geen knop UIT. Daar had ik al iets van moeten denken.",
        "(er druppelt water van zijn kraanhoed) Dat is niet zielig. Dat is mijn hoed.",
        "De Grote Pomp knikt ja. Op alles. Vraag hem iets. Hij zegt ja."],
        _BUIS),
    "zone11_spaak": ("Monteur Spaak", [
        "Alles wat rolt, kan ik maken. Alles wat niet rolt, kan ik laten rollen.",
        "Twee sleutels achter mijn oren. Eentje voor links, eentje voor als ik links kwijt ben.",
        "Een wiel is een rondje dat ergens heen wil."],
        _BUIS),
    "zone11_leermeester_smeden": ("Smidsmeester Bout", [
        "In een buis klinkt elke hamerslag twee keer. Gratis echo.",
        "Ik smeed van oude kranen. Ze zijn toch dicht.",
        "Slaan op het ritme van de mijnwerkers. Eén, twee, hak."],
        _BUIS),
    "zone11_wiekje": ("Molenaar Wiekje", [
        "Ik maalde pluis. Grijs pluis. Het werd grijs poeder. Niemand wilde het. Behalve de Schaal.",
        "(er stuift meel van hem af) Ik ben niet oud. Ik ben gepoederd.",
        "De wieken draaien nog. Uit gewoonte. Net als ik."],
        "bij De Pluismolen, in de oostelijke Pompgordel"),
    "zone11_gruyere": ("Pompmeester Gruyère", [
        "Mijn plan is waterdicht. (er spuit water uit een gat in zijn plan) ...Bijna.",
        "Vier stations, één druk. Wie aan mijn kranen zit, zit aan mij.",
        "Gaten zijn geen fouten. Gaten zijn ventilatie."],
        "bij Pompstation Zuid, op de trap naar de hoofdkraan"),
    "zone11_raclette": ("Ketelmeester Raclette", [
        "Stoken tot nader order.",
        "(hij schraapt zich af met een plankje) Te warm. Altijd te warm.",
        "Geen orders. Geen orders van de generaal. Een jaar al."],
        "bij De Kaasgasketels, in de westelijke Pompgordel"),
    "zone11_raclette_na": ("Ketelmeester Raclette", [
        "Een vest! Ik heb een vest! Het is koud en ik vind het heerlijk!",
        "Ik stook nu alleen nog fondue. Op bestelling. Vooral op mijn eigen bestelling.",
        "(hij knoopt zijn vest dicht, en weer open, en weer dicht) Ik oefen."],
        "bij De Kaasgasketels, in een vest"),
    "zone11_comte": ("Stempelmeester Comté", [
        "Ik maak een stempel voor stempels. Dan weet je welke stempel gestempeld is.",
        "AFGEKEURD. AFGEWEZEN. NIET RELEVANT. Allemaal van mij. Ik ben er niet trots op. Wel een beetje.",
        "(inkt aan alle tien zijn vingers) Niet aanraken. Dan sta je erin."],
        "in De Stempelfabriek, bij de stempelkast"),
    # ===== ring III Grauwhoven =====================================================================================================
    "zone11_kwast": ("Moeder Kwast", [
        "Dicht die deur. Kleur lekt.",
        "Ik heb alles bewaard. Potje voor potje.",
        "(ze houdt een potje tegen het licht) Het rood van de bakkerij. Het was een heel rood rood."],
        "in De Kleurkelder, onder de oude bakkerij van Grauwhoven"),
    "zone11_stoffer": ("Juffrouw Stoffer", [
        "PAS OP DE LADDER! ...Sorry.",
        "Ik ben bibliothecaresse. Ik schrijf het alleen op.",
        "Een archief is een geheugen met laatjes. Dit geheugen is heel streng."],
        "in het archief van Het Stempelpaleis, op een ladder"),
    "zone11_leerdammer": ("Loketklerk Leerdammer", [
        "Volgende.",
        "Daarvoor heeft u formulier... (hij zucht) ...een ander formulier nodig.",
        "Het loket is open. Dat betekent niet dat het open is."],
        "achter Het Grote Loket in Grauwhoven"),
    "zone11_stilton": ("Hoofdarchivaris Stilton", [
        "In dit archief ligt alles wat ooit gevraagd is. Niets ervan is ooit gegeven. Het is een heel droevig archief. Maar heel netjes.",
        "(hij ruikt aan een map) Negenhonderd jaar oud. Een goed jaar.",
        "Stilte in het archief. Ook voor mij. Vooral voor mij."],
        "in Het Stempelpaleis, tussen de kasten"),
    "zone11_halloumi": ("Toetermeester Halloumi", [
        "Piep. Ik zet de stem aan. Ik ben niet de stem. Ik ben de knop.",
        "(zijn koptelefoon is zo groot als twee pannen) Wat? Piep. Wat?",
        "Delen is dom. Stil is snel. Wacht op uw beurt. ...Sorry. Het zit in mijn hoofd."],
        "boven in De Omroeptoren, bij de knoppen"),
    "zone11_volgende": ("Mevrouw Volgende", [
        "Ik sta hier veertig jaar. Ik ben nummer vier. Er waren er altijd drie voor me. Het waren steeds andere drie.",
        "Achteraan aansluiten. Ook als je nergens voor komt. Dat is de regel.",
        "(ze tikt met haar voet) Niet dansen. Ik tik. Dat is iets anders."],
        "in de zigzagrij op het Plein van de Wachtrij"),
    "zone11_volgende_na": ("Mevrouw Volgende", [
        "Ik heb gedanst! In de rij! Uit de rij! Ik weet niet meer waar de rij is!",
        "Nummer vier is nu mijn geluksgetal. Vier keer rondjes, dan rust.",
        "Volgende! ...Ik zeg het nu tegen de muziek."],
        "op het Plein van de Wachtrij, dansend"),
    "zone11_kluif": ("Hondenoppas Kluif", [
        "Ze haalden alles. Gaven niks. Net als de baas. Honden doen wat ze zien.",
        "(fluitje) Fiet! ...Ze luisteren niet. Ze horen wel. Dat is anders.",
        "Mijn zakken zitten vol stokjes. Voor als ze ooit willen spelen."],
        "bij het Plein van de Wachtrij, met zijn fluitje"),
    "zone11_knipsel": ("Vliegermaker Knipsel", [
        "Papier wil vliegen. Daarom waait het altijd weg. Je moet het alleen een staart geven.",
        "(er hangt plakband aan zijn oor) Laat maar. Dat hoort bij mij.",
        "Van het dak van het paleis zie je de wind. Echt. Hij is grijs."],
        "op het dak van Het Stempelpaleis"),
    "zone11_wisselpost": ("Postguh Wisselpost", [
        "Brieven die nooit bezorgd zijn. Daar krijg ik buikpijn van.",
        "Mijn helmlampje is mijn postcode. Ook hier. Vooral hier.",
        "In Grauwhoven hangt een brievenbus aan elke toeterpaal. Niemand weet waar ze heen gaan. Ik wel. Nergens."],
        "bij de brievenbussen aan de toeterpalen van Grauwhoven"),
    "zone11_krabbel": ("Hofschrijver Krabbel", [
        "Ik lees voor. Ik bedenk niks. Ik heb nog nooit iets bedacht. Behalve... laat maar.",
        "Niet relevant. (stempel) Sorry. Dat gaat vanzelf.",
        "(hij kijkt naar zijn gebroken veer) Ik schrijf nu met kleurpotlood. Het voelt als liegen. Maar dan mooi."],
        _POORTKAMER),
    # ===== ring IV, the Burcht and the court =========================================================================================
    "zone11_nogsteeds": ("Wachter Nogsteeds", [
        "Halt. Wie. Daar. ...Ach, jij.",
        "Ik heb negenhonderd jaar naar een deur gekeken. Ik ben er heel goed in.",
        "(hij trekt een sok van Knus over zijn oor recht) Warm. Raar. Fijn."],
        _TREE),
    "zone11_bolle": ("Blub-oppas Bolle", [
        "Blubs zijn rond als je ze eten geeft. Dat is wetenschap.",
        "(de badeend op haar hoofd piept) Hij is het met me eens.",
        "Een Blub die niet bubbelt, is een Blub die iets mist. Meestal een bad."],
        _TREE),
    "zone11_manchego": ("Grijpsergeant Manchego", [
        "Ik grijp. Ik ben er goed in.",
        "Een haak aan elke hand. En een op mijn helm. Voor de zekerheid.",
        "De Keizer heeft lange armen. Wij zijn de armen. ...Dat klinkt raar als ik het zo zeg."],
        "in De Grijpkazerne, boven aan De Hongertrappen"),
    "zone11_piepvel": ("Graaf Piepvel", [
        "Nee nee, ik kan het uitleggen!",
        "Ik heb een cape. Met muisjes erop. Geborduurd. Niet... van. Erop. Dat is een groot verschil.",
        "(piep) Zeg het niet tegen de muisjes. Dat ik er was. Ze weten het al, hè?"],
        _TREE),
    "zone11_drukduim": ("Maarschalk Drukduim", [
        "Ik. Hou. Hem. Open.",
        "Ik. Kies.",
        "Sokken. Over mijn. Duimen. Van Knus. Ze. Passen."],
        "in De Duimpoort, met zijn schouder tegen de deur"),
    "zone11_fluister": ("Verzetsheraut Fluister", [
        "(fluisterend) Welkom bij de Burcht. Zachtjes. Muren hebben oren. Deze heeft er acht.",
        "(fluisterend) Ik fluister alles. Ook goed nieuws. Dan klinkt het als een geheim.",
        "(fluisterend) Ga op het kussen staan als je klaar bent. Met vrienden. Of dapper alleen."],
        _POORTKAMER),
    "zone11_hendel": ("Wachtmeester Hendel", [
        "Geefmandje vol? Koekjes, sokken, bloemen. Wie geeft, wint. Hier wel.",
        "Ik vul bij. Altijd. Dat is mijn hele werk. Ik vind het een goed werk.",
        "Stop een koekje in een haak. Kijk wat er gebeurt. Ik kijk elke keer weer."],
        _POORTKAMER),
    "zone11_ringeling": ("Hertogin Ringeling", [
        "Kijk waar ze vallen, schat.",
        "Negen ringen om mijn tenen. Eén weggegeven. Ik loop er lichter van.",
        "Wie wil er nog? Ik vraag het nu ook. Het is een heerlijke vraag."],
        _RAND),
    "zone11_wijsneus": ("Kanselier Wijsneus", [
        "Daar. En daar. Nu mag ik wijzen naar iets moois.",
        "(hij fluit, vals) Het liedje van Mo. Ik krijg het er niet meer uit. Gelukkig.",
        "Stilte was mijn werk. Nu is het mijn vakantie."],
        _RAND),
    "zone11_brie": ("Generaal Brie van Bluf", [
        "Eenenveertig! Dat is een écht getal!",
        "Ik heb een medaille voor iedereen! Grapje. Ik heb koekjes.",
        "Ik heb nog nooit iets gewonnen. Behalve vrienden. Dat telt dubbel, zegt Uilke."],
        _RAND),
}

# extra lines after ring n is freed (the NPC of that ring, or anyone who saw it)
NA_RING = {
    1: {
        "zone11_kaarsvet": ["Alle lampjes aan. Overdag. Ik weet niet eens of dat zin heeft. Ik doe het toch.",
                            "Wie wil er nog? ...IK! Dat roepen ze hier nu. In mijn kelder. Bij daglicht."],
        "zone11_ploeter": ["Nu mag ik overdag varen! Met het lampje aan! Iedereen zwaait! Ik zwaai terug! Ik vaar tegen een paal!"],
        "zone11_tuitje": ["Ik draag nu twee rode sokjes. Tegelijk!"],
        "zone11_oma_plooi": ["Ik eet twee keer. Mientje moet het niet geloven."],
        "zone11_vlot": ["De sloten bubbelen. Ik vang nu echt iets. Zeepbellen. Ik laat ze weer gaan."],
        "zone11_strijk": ["Snaren! Van kraaienliedjes gemaakt! Ze zijn een beetje vals. Net als de kraaien."],
        "zone11_bel": ["Ze blaten. Allemaal tegelijk. Ik heb weer oorpijn. Van geluk."],
        "zone11_voor": ["De grond is bruin. Bruin! Ik had niet gedacht dat ik daar blij van kon worden."],
        "zone11_bertrand2": ["Het is buiten minder koud nu. Ik slaap nog steeds buiten. Uit principe."],
    },
    2: {
        "zone11_pikhouweel": ["De buizen bloeien. Ik heb nog nooit bloemen gehakt. Ik doe het ook niet. Ik kijk."],
        "zone11_lekje": ["Er is nu een knop UIT. Ik heb hem zelf gemaakt. Van een kurk."],
        "zone11_spaak": ["Over de buizen rijdt het lekker. Ik heb er vandaag zeven gebouwd. Draisines. Of acht. Eentje rijdt nog."],
        "zone11_wiekje": ["Het pluis is wit. Ik maal het nu tot kussens. Zachter kan niet."],
        "zone11_gruyere": ["(buigt heel diep, er valt een helm af) U... u ziet er... gekleurd uit."],
        "zone11_comte": ["GOED ZO. Met een hartje. Ik heb hem op mijn eigen hand gezet. Ik kijk er steeds naar."],
    },
    3: {
        "zone11_kwast": ["Alle potjes leeg. Ik ben nog nooit zo rijk geweest."],
        "zone11_stoffer": ["Een miljoen aanvragen. Ik ga ze allemaal goedkeuren. Een voor een. Dat duurt even. Ik heb tijd."],
        "zone11_leerdammer": ["GOEDGEKEURD! Jij ook! Iedereen! Ik heb een nieuw stempelkussen nodig."],
        "zone11_stilton": ["Ik heb een kast opengezet. Zomaar. Er is niks gebeurd. Behalve dat het licht erin viel."],
        "zone11_halloumi": ["Goedemorgen Grauwhoven! Piep! Het eerste verzoekje is van... mij! Ik wil een liedje!"],
        "zone11_kluif": ["Ze brengen me stokjes. De hele dag. Ik heb nu drie zakken vol. Ik ben de rijkste oppas van de stad."],
        "zone11_knipsel": ["De lucht is blauw boven de stad. Mijn vliegers weten niet waar ze moeten kijken."],
        "zone11_wisselpost": ["Er gaan weer brieven rond. Gewone. Warme. Ik bezorg ze met twee handen."],
    },
    4: {
        "zone11_nogsteeds": ["De trap is groen. Duizend treden, groen. Ik tel ze. Ik ben bij driehonderd. Ik tel nog steeds."],
        "zone11_bolle": ["Ronde Blubs overal. Ik moet ze nu tegenhouden. Ze rollen de trap af. Van plezier."],
        "zone11_manchego": ["Een haak kan ook iets aangeven. Je draait hem gewoon om."],
    },
}
# lines for after the first clear of Het Hof van Nooitgenoeg
NA_RAID = {
    "zone11_fluister": ["(fluisterend) Jullie hebben het hof leeggefluisterd. Nu nog één deur. Die van hem."],
    "zone11_hendel": ["Ze kwamen terug met lege mandjes. Allemaal. Ik heb ze bijgevuld. Voor de terugweg."],
    "zone11_drukduim": ["Een. Hand. Vijf. Vingers. Bijna. Vol."],
    "zone11_piepvel": ["Ik heb een cape. Met muisjes erop. Ik kijk er steeds naar. Ze kijken terug."],
    "zone11_manchego": ["Pecorino zit op de trap. Met zijn haken vol sokken. Hij zegt niks. Hij glimlacht. Dat had ik nog nooit gezien."],
}
# lines for after the finale (keizer_verslagen)
NA_KLAAR = {
    "zone11_kaarsvet": ["Ik heb mijn lampje uitgeblazen. Voor het eerst. Er is genoeg licht. Ik hou het wel bij me. Voor de zekerheid."],
    "zone11_nogsteeds": ["Ik had hem een kruimel moeten geven. Nu heeft hij een koek. Dat is beter. Dat is veel beter."],
    "zone11_krabbel": ["Meterstand: VOL. Ik heb het drie keer opgeschreven. Ik blijf het opschrijven. Het is het mooiste woord dat ik ken."],
    "zone11_drukduim": ["Een. Hand. Vijf. Vingers. Het is. Vol."],
    "zone11_ploeter": ["Mijn boot kan nu overal heen. Overal waar water is. Dat is... heel veel overal."],
    "zone11_kwast": ["Het Oog is roze. Ik heb geen potje dat zo roze is. Ik ga er een mengen. Het wordt mijn mooiste."],
    "zone11_pikhouweel": ["Klaar. Alles. Ik weet niet wat ik nu moet doen. Soep. Plan drie. Werkt altijd."],
    "zone11_halloumi": ["Piep! Er zit een sok op het Oog. Hoe? Niemand weet het. Ik heb het omgeroepen."],
}
