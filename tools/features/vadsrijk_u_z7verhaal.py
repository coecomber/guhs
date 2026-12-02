"""
1.11 "Het Vadsrijk", zone 7 "Vadswatt" (Het Vadswattse Land), slice verhaal (112-z7-verhaal). Java: feature/vadsrijk/zone7/verhaal.

Vadswatt is the vadskracht steampunk town north of the Zijdeland (VASTELAND_REVAMP: Zone 7, Ronde 4-18). The town lies in silence:
Kanselier Wijsneus pointed at the giant Guhrad and said "Stil is snel" (Het Stiltebevel). Running, whistling and laughing are
forbidden, the radguhs do not dare to walk, De Grote Vadscentrale stands still and the town goes dark. Everybody whispers. You
bring the power back ward by ward. Zone 7 uses the SAME quest system as zones 1-6 (feature/vadsrijk/npc); this generator adds:
  - the NPC guhs of the town, the wards and the countryside: names, idle lines (whispered), WHERE they stand
    (vadsrijk.npc.plek.npc.<id>) and one loud line each for after step 4 (vadsrijk.z7verhaal.luid.<id>);
  - the main line "De Stille Stad" (5 steps, lv 62/64/65/67/69, the raid lv 70), five ward chains (3-4 quests each, any order),
    the Stoomstapper mount quest and 10 side quests -> data/guhs/vadsrijk/npc/quests_z7.json (Quests.BESTAND_Z7, read after zone 6);
  - quest items, hidden FTB advancements guhs:quest/vr_z7_*, Gids pages, tips, scene texts, the Verkenningsboek names.
The moving world (drawbridge, tram, district light, ward puzzles, the Centrale awakening, the dungeon, the cave run, the raid, mounts,
pets) belongs to the other zone-7 slices; quests only call their actions by string (guhs_vw_tools/Z7_CONTRACT.md, Z7_IDS.md).
Ids: NPCs and quests "z7_*" (plus the hub NPCs kk_poort_vadswatt / bond_bord_vadswatt), items "vr_z7_npc_*", own texts
"vadsrijk.z7verhaal.*". In-game text is Dutch; en_us gets the same Dutch.

Standalone (from the project root): PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_u_z7verhaal.py
"""
import json
import os
import re

P = "vadsrijk.npc."             # (the shared quest system's keys)
Z = "vadsrijk.z7verhaal."       # (zone-7 own texts)
JAVA = os.path.join("src", "main", "java", "nl", "juiced", "guhs", "feature", "vadsrijk", "zone7", "verhaal")

_PLEIN = "op het Centraleplein van Vadswatt, voor De Grote Vadscentrale met het reuzen-Guhrad (midden in de stad)"
_POORT = "op het Poortplein, net binnen de Zuidpoort van Vadswatt"
_HOED = "op het Hoedenplein in het Hoedenkwartier, het deftige stuk tussen het stadhuis en de Wijstoren"
_MARKT = "in de Overdekte Markt van Vadswatt, de ronde glazen hal ten zuidoosten van de Centrale"
_GIET = "in de Ambachtswijk (noordwesten van Vadswatt)"
_HAVEN = "in de Havenwijk (zuidwesten van Vadswatt), bij de binnenhaven"
_UIT = "in de Uitvinderswijk (noordoosten van Vadswatt), bij de Uitvindersacademie, de halve maan met de koepel"
_STATION = "in de Stationswijk (zuidoosten van Vadswatt)"
_HOEVES = "op De Vadshoeves, het platteland ten noordoosten van de stadsmuur (de Hoevepoort uit)"

# ---------------------------------------------------------------------------------------------------------------------------
# NPCs: name, 3 idle lines (in silence: whispered), WHERE. Spots + clothes: Z7Npcs.java / Z7VerhaalPlekken.java.
# ---------------------------------------------------------------------------------------------------------------------------
NPCS = {
    # --- the cast --------------------------------------------------------------------------------------------------------------
    "z7_klinkhamer": ("Brugwachter Klinkhamer", [
        "Psst. Ik ben de brugwachter. Ik laat de brug zakken. Heel zachtjes. Vroeger ging dat met een vrolijke KLANG.",
        "Zie je die tandwielen? Ze willen draaien. Ze mogen alleen niet piepen. Probeer jij maar eens niet te piepen als tandwiel.",
        "Niet te hard lopen op mijn brug, ridder. Dat is tegen het Bevel. Sluipen mag. Sluipen is ook leuk."],
        "aan de zuidkant van de Koperen Ophaalbrug, bij het brughoofd over het kanaal voor de Zuidpoort"),
    "z7_tandje": ("Hoofdingenieur Tandje", [
        "(fluistert) Ik ben Tandje. Hoofdingenieur van De Grote Vadscentrale. Of wat daarvan over is. Een heel stil gebouw.",
        "(fluistert) Ik lachte altijd. Hard. HAHA. Zo. Oeps. Niet doorvertellen.",
        "(fluistert) Het Guhrad is het hart van de stad. Als het draait, gloeit alles roze. Nu is het grijs. Net als mijn humeur."],
        _PLEIN + ", aan de westkant van het plein"),
    "z7_hoogehoed": ("Burgemeester Hoogehoed", [
        "(fluistert) Regels zijn regels. Ook als ze dom zijn. Vooral als ze dom zijn, zegt de Kanselier.",
        "(fluistert) Mijn hoed is de hoogste van de stad. Dat is belangrijk. Waarom weet ik niet meer.",
        "(fluistert) Ik heb een stempel met STIL erop. Ik stempel alles. Mijn ontbijt ook."],
        "voor het stadhuis van Vadswatt, het deftige gebouw met de klok aan het Hoedenplein"),
    "z7_rap": ("Radguh Rap", [
        "(fluistert) Ik ben Rap. Ik ren in het reuzen-Guhrad. Rende. Nu sta ik. Stilstaan is saai.",
        "(fluistert) Ren is mijn tweelingbroer. Hij is de snelste. Ik ben de snelste die nog niet moe is.",
        "(fluistert) Als wij rennen, draait het rad. Als het rad draait, is er vads. Zo simpel is het."],
        "bij de grote deur van De Grote Vadscentrale (noordkant van het Centraleplein), links"),
    "z7_ren": ("Radguh Ren", [
        "(fluistert) Ik ben Ren. Rap is mijn tweelingbroer. Hij praat te veel. Ik ren liever.",
        "(fluistert) Rennen is verboden, zegt de poster. Ik ren in mijn slaap. Dat zien ze niet.",
        "(fluistert) Mijn pootjes jeuken. Ze willen rondjes."],
        "bij de grote deur van De Grote Vadscentrale (noordkant van het Centraleplein), rechts"),
    "z7_fluisterpoot": ("Stiltedirecteur Fluisterpoot", [
        "Sssst. SSSSST. Ik ben de stiltedirecteur. Ik directeer de stilte. Heel belangrijk werk.",
        "Mijn oorwarmers zijn officieel. Ze dempen alles. Ook complimentjes. Daar heb ik geen last van.",
        "Een stille stad is een snelle stad. Dat heeft de Kanselier gezegd. Ik schrijf het overal op."],
        _HOED + ", bij de bank onder de Stiltebevel-poster"),
    "z7_mo": ("Muzikant Mo", [
        "(fluistert) Ik ben Mo. Ik speelde orgel, fluit, trommel en stoomketel. Nu speel ik niks. Mijn vingers dansen in mijn zakken.",
        "(fluistert) Ik heb een liedje geschreven voor de hele stad. Het is nog niet af. Er missen bladzijden.",
        "(fluistert) Weet je wat het stilste geluid is? Een muzikant die niet mag spelen."],
        "op het Klokplein bij de Klokspits, de hoge klokkentoren met de automatenparade (zuidwesten van de Centrale)"),
    # --- ward chains -------------------------------------------------------------------------------------------------------------
    "z7_gietmeester": ("Gietmeester Klokje", [
        "(fluistert) Zestig jaar heb ik klokken gegoten. Grote, kleine, eentje met een snor. Nu mag niks meer luiden.",
        "(fluistert) Mijn oven is koud. Een koude oven is een droevige oven.",
        "(fluistert) Ik wil nog één klok gieten. Mijn laatste. De mooiste. Een die zo hard luidt dat de Kanselier zijn monocle verliest."],
        _GIET + ", voor de Messinggieterij, het hoefijzergebouw met de schoorstenen"),
    "z7_peddel": ("Schipper Peddel", [
        "(fluistert) Mijn raderboot heet Ronkie. Omdat hij ronkt. Ronkte. Hij zit vast in de sluis.",
        "(fluistert) Een raderboot die niet mag ronken, is een badkuip met wieltjes.",
        "(fluistert) Ronkie mist het kanaal. Ik hoor hem 's nachts zuchten. Of dat is de sluisdeur."],
        _HAVEN + ", aan de kade"),
    "z7_piepklep": ("Professor Piepklep", [
        "(fluistert, heel opgewonden) Ik ben Professor Piepklep! Uitvinder! Mijn snor is aangebrand! Dat hoort zo!",
        "(fluistert) Ik heb een vliegpak gemaakt. Bijna. Het mist een kern. Uit een plek die nog niet bestaat. Details.",
        "(fluistert) Het proefveld is dicht sinds mijn zeppelin neerstortte. Hij landde. Heel snel. Op zijn neus."],
        _UIT + ", voor de ingang"),
    "z7_buisje": ("Postmeester Buisje", [
        "(fluistert) Ik ben de laatste buispostguh van Vadswatt. De rest durft niet. Een buispostkoker maakt FLOEP.",
        "(fluistert) Elke brief gaat door de buizen. Zoef, floep, bezorgd. Nu ligt alles stil. Of verdwaald.",
        "(fluistert) Ik ruik het als een brief verdwaald is. Hij ruikt dan naar heimwee."],
        _STATION + ", voor het Buispostkantoor met de glazen buizen op de gevel"),
    "z7_bougie": ("Boer Bougie", [
        "Ha! Hier buiten mag je gewoon praten. Nou ja, half. De Dempers komen soms kijken. Dan hoesten we.",
        "Mijn molens staan stil, mijn oogsters zijn op hol en mijn Guhrad-schuur is zo donker als een laars.",
        "Een boer op vadskracht zonder vads is gewoon een boer. En ik ben een hele goede boer. Maar toch."],
        "bij de Raderhoeve, de hoeve met het Guhrad in de schuur aan de noordkant van de stad, buiten de muur"),
    "z7_sluiswachter": ("Sluiswachter Kiertje", [
        "(fluistert) Ik bewaak de sluis. Hij gaat niet open, hij gaat niet dicht. Makkelijk werk. Saai werk.",
        "(fluistert) De sluisdeuren piepen. Piepen is verboden. Dus gaan ze niet meer.",
        "(fluistert) Ronkie ligt al weken in mijn sluis. Ik heb hem een dekentje gegeven."],
        "bij de sluis in het kanaal, ten westen van de Zuidpoort (Havenwijk)"),
    "z7_kraanmeester": ("Kraanmachinist Haakje", [
        "(fluistert) Drie havenkranen. Ik bedien ze alle drie. Of bediende. Ze staan stil met hun armen omhoog. Alsof ze zich overgeven.",
        "(fluistert) Een kraan die niet mag kraken, verroest van verdriet.",
        "(fluistert) Mijn hijshaak heet Haakje. Ik ook. We zijn familie."],
        "op het Kraanplein in de Havenwijk, naast de binnenhaven"),
    "z7_spoeltje": ("Assistent Spoeltje", [
        "(fluistert) Ik ben de assistent van Professor Piepklep. Ik draag zijn spullen en zijn brandblusser.",
        "(fluistert) In de proeftuin springen vonken rond. Losgeslagen vads. Ze kriebelen.",
        "(fluistert) Mijn wenkbrauwen groeien terug. Bijna."],
        "in de proeftuin achter de Uitvindersacademie (Uitvinderswijk)"),
    "z7_veertje": ("Boerin Veertje", [
        "Op de Knabbelhoeve maken we knabbels op vadskracht. Of maakten. Nu doe ik het met de hand. Mijn handen zijn moe.",
        "Overdag rolt er een reusachtige stoomwals over de akkers. Hij walst alles plat. Ook mijn sla.",
        "De oogstautomaten zijn op hol. Ze oogsten de schoenen van de buren."],
        "op de Knabbelhoeve, de hoeve met de knabbelschuren op De Vadshoeves"),
    "z7_wiekje": ("Molenaar Wiekje", [
        "Mijn windvliegers hangen slap aan hun touwen. Er is wind genoeg. Ze durven alleen niet te zoemen.",
        "Een windvlieger is een molen die vliegt. Of een vlieger die maalt. Daar zijn we het nog niet over eens.",
        "Vanaf de heuvelrug zie je de hele stad. Grijs. Vroeger was ze roze. Ik mis roze."],
        "op de heuvelrug bij het windpark met de windvliegers, oostelijk op De Vadshoeves"),
    # --- mount quest -------------------------------------------------------------------------------------------------------------
    "z7_moer": ("Monteur Moer", [
        "(fluistert) Ik ben monteur. Ik heb roet op mijn neus. Dat hoort bij het vak. Ik veeg het er nooit af.",
        "(fluistert) Ik bouw stoomstappers. Grote koperen loopbenen met een zadeltje. Ze lopen over alles. Behalve over regels.",
        "(fluistert) Geef me een moersleutel en een middag, en ik bouw je een stoomstapper."],
        "bij het Ertsstation in het noorden van Vadswatt, waar de mijnkarretjes uit de Kopermijn binnenkomen"),
    "z7_bout": ("Monteur Bout", [
        "(fluistert) Moer en Bout. Wij horen bij elkaar. Zonder elkaar vallen we uit elkaar.",
        "(fluistert) Ik heb de grootste moersleutel van de stad. Hij heet Henk.",
        "(fluistert) Een monteur zonder lawaai is als een koekje zonder krak."],
        "op het Ertsplein in het noorden van Vadswatt, bij de mijnkarretjes"),
    # --- services ----------------------------------------------------------------------------------------------------------------
    "z7_bankier": ("Bankier Muntwiel", [
        "(fluistert) De bank van Vadswatt. Mijn munten tel ik op een telraam met tandwieltjes. Geruisloos. Bijna.",
        "(fluistert) Wat je bij een bankier stopt, haal je bij elke bankier weer op. Ook hier. Dat is vads-boekhouding.",
        "(fluistert) Rente? Een tandwieltje per jaar. Een glimmend."],
        "naast het stadhuis van Vadswatt aan het Hoedenplein, bij de bankloketten"),
    "z7_schroefje": ("Koopvrouw Schroefje", [
        "(fluistert) Drankjes, broodjes en stoomsnoepjes. Stoomsnoepjes fluiten als je erop zuigt. Dus... niet doen.",
        "(fluistert) Alles voor onderweg. Ook voor de stilte: oordopjes.",
        "(fluistert) Kopen mag. Hardop afrekenen niet. Ik knipoog het bedrag."],
        _MARKT + ", bij de kraam met de glazen potten"),
    "z7_veerkracht": ("Marktkoopman Veerkracht", [
        "(fluistert) Wil je iets verkopen? Het veilinghuis van Vadswatt zit bij mij. Tik op de bel. Zachtjes.",
        "(fluistert) Onderdelen, uitvindingen, halve uitvindingen. Halve zijn goedkoper.",
        "(fluistert) Deze opwindmuis is te koop. Hij doet het niet. Daarom is hij te koop."],
        _MARKT + ", bij de kraam met de onderdelen"),
    "z7_tandsteen": ("Juwelier Tandsteen", [
        "(fluistert) Edelstenen inzetten of uithalen? Ik doe het met een pincet en een vergrootglas met lampje.",
        "(fluistert) Messing glimt als goud en kost als koper. Mijn lievelingsmetaal.",
        "(fluistert) Ik heb een ring met een klein tandwieltje erin. Hij tikt. Heel zacht. Net als mijn hart."],
        _MARKT + ", bij het glazen kraampje met de lampjes"),
    "z7_klinknagel": ("Smid Klinknagel", [
        "(fluistert) Tink. Tink. Ik smeed nu met een kussentje op mijn hamer. Het gaat langzaam.",
        "(fluistert) Koper, messing en een snufje vads. Daar maak ik de mooiste dingen van.",
        "(fluistert) Kom maar binnen als je iets wilt laten maken. Maar doe de deur zachtjes dicht."],
        "op het Gietersplein in de Ambachtswijk, bij de smidse met het aambeeld voor de deur"),
    "z7_zuiger": ("Stalmeester Zuiger", [
        "(fluistert) Mijn stal staat vol koperen dieren. Ze slapen. Ze moeten opgewonden worden. Maar niet te opgewonden.",
        "(fluistert) Een stoompony hinnikt met een fluitje. Daarom staat hij op stil.",
        "(fluistert) Rijdieren? Kijk maar. Ze zijn allemaal heel lief en een beetje roestig."],
        _POORT + ", bij de stal met de koperen ruiterbeeldjes"),
    # --- side quests ----------------------------------------------------------------------------------------------------------------
    "z7_kruimelwiel": ("Bakker Kruimelwiel", [
        "(fluistert) Mijn bakkerij is automatisch. Ze bakt nog steeds. Alleen durft niemand de koekjes te eten. Ze kraken.",
        "(fluistert) Een stil koekje bestaat niet. Ik heb het geprobeerd. Het werd soep.",
        "(fluistert) Ruik je dat? Kaneel en koper. Het geheim van Vadswatt."],
        "bij de Koekjesbakkerij in de Havenwijk, het gebouw met de schoorsteen in de vorm van een koekje"),
    "z7_hoge_pet": ("Hoedenmaker Hoge Pet", [
        "(fluistert) Ik maak hoge hoeden. Hoe hoger, hoe deftiger. De burgemeester heeft de hoogste. Ik heb hem gemaakt.",
        "(fluistert) De stoom uit de geisers blaast steeds hoeden van hoofden. Ze vliegen weg als duiven.",
        "(fluistert) Een hoed zonder hoofd is een verdrietige hoed."],
        _HOED + ", bij de hoedenwinkel met de etalage vol hoge hoeden"),
    "z7_roetje": ("Schoorsteenveger Roetje", [
        "(fluistert) Ik veeg schoorstenen. Ik ken alle daken van de stad. Daar boven mag je best een beetje giechelen. Niemand hoort het.",
        "(fluistert) Van dak naar dak kom je overal. Bijna tot boven op de Centrale. Bijna.",
        "(fluistert) Ik heb een rat. Ze veegt mee. Ze is beter dan ik."],
        "in de Pijpensteeg in de Stationswijk, het smalle straatje met de buizen en het wasgoed boven je hoofd"),
    "z7_kopergraaf": ("Mijnbaas Kopergraaf", [
        "Welkom bij De Kopermijn! Hier beneden mag je gewoon praten. De Dempers zijn bang in het donker.",
        "De mijn gaat omlaag. Met een liftkooi. Verdieping per verdieping. Elke stop iets spannends.",
        "Onderin zit De Ontspoorde Boorkop. Hij boort en boort en weet niet meer waarom."],
        "bij de ingang van De Kopermijn in het noordwesten, buiten de Mijnpoort, bij de mijnkarretjes"),
    "z7_bliksem": ("Weerguh Bliksem", [
        "Hier op de weerheuvel meet ik het weer. Het weer is: grijs. Morgen ook. Tenzij jij iets doet.",
        "'s Nachts danst er iets rond de Grote Teslatoren op het proefveld. Iets met een kroon van vonken.",
        "Mijn haar staat altijd rechtop. Dat komt door de Stormvanger. Of door mijn kapper."],
        "op de top van de weerheuvel ten noorden van de stad, bij de Stormvanger"),
    # --- travel --------------------------------------------------------------------------------------------------------------------
    "z7_propeller": ("Luchtschipper Propeller", [
        "(fluistert) Welkom op de Luchtschiphaven. Mijn zeppelins mogen alleen nog fluisterend vliegen. Met de motor op stil.",
        "(fluistert) Wil je reizen? Ik heb de reiskaart. En een zeppelin naar De Vadshoeves, als je de stad een beetje kent.",
        "(fluistert) Vanaf boven zie je hoe grijs de stad is. Ik vlieg daarom liever 's nachts."],
        _STATION + ", op de Luchtschiphaven, de toren met de drie meermasten aan het Dokplein"),
    "z7_boegbeeld": ("Havenmeester Boegbeeld", [
        "Welkom in de Noordhaven! Hier waait de zeewind zo hard dat niemand je hoort fluisteren. Dus ik praat gewoon.",
        "Dat daar is het Vadsschip. Een raderstoomschip op vadskracht. Ooit vaart het naar andere landen. Ooit.",
        "Elke tien minuten toetert het. Hard. De Dempers worden er gek van. Ik vind het heerlijk."],
        "in de Noordhaven aan de noordkust, bij het havenkantoortje aan de oostpier"),
    "z7_mastwachter": ("Mastwachter Kabeltje", [
        "Dit is de zeppelinmast van De Vadshoeves. Hier landt de zeppelin uit de stad. Hij hangt aan dit touw. Ik ook, soms.",
        "Ik houd het touw vast. Dat is mijn hele baan. Ik ben er heel goed in.",
        "Terug naar de stad? Klim maar aan boord."],
        "bij de zeppelinmast op De Vadshoeves, oostelijk van de Knabbelhoeve"),
    # --- teachers (they open t-ambacht's workshops: QuestMotor.EXTRA) ---------------------------------------------------------
    "z7_leermeester_smeden": ("Leermeester Smidguh Messing", [
        "(fluistert) Messing smeden is koper overhalen om goud te worden. Met geduld en een warme hamer.",
        "(fluistert) Een tandwiel moet perfect rond zijn. Anders hinkt de hele machine.",
        "(fluistert) Kom maar mee naar de werkplaats."], "op het Gietersplein in de Ambachtswijk, naast Smid Klinknagel"),
    "z7_leermeester_naaien": ("Leermeester Naaiguh Knoopsgat", [
        "(fluistert) Overalls, monteursjasjes en een cape met tandwielknopen. Ik naai alles.",
        "(fluistert) Een goede overall heeft zeventien zakken. Voor zeventien moersleutels.",
        "(fluistert) Kom maar mee naar de werkplaats."], _HOED + ", bij de kleermakerij"),
    "z7_leermeester_koken": ("Leermeester Kookguh Stoompot", [
        "(fluistert) In een stoompot kook je alles tegelijk. Soep, pudding, en per ongeluk een sok.",
        "(fluistert) Kaneelkoekjes met een koperen randje. Het randje eet je niet op.",
        "(fluistert) Kom maar mee naar de keuken."], "bij de Koekjesbakkerij in de Havenwijk, naast Bakker Kruimelwiel"),
    "z7_leermeester_brouwen": ("Leermeester Brouwguh Bubbel", [
        "(fluistert) Roze stoomdrankjes, vonkenlimonade, en een thee waar je haar van gaat krullen.",
        "(fluistert) Een drankje met een vonkje erin kriebelt in je buik. Dat is de bedoeling.",
        "(fluistert) Kom maar mee naar de werkplaats."], _UIT + ", in het lab naast de ingang"),
    "z7_leermeester_imkeren": ("Leermeester Imker Raatje", [
        "(fluistert) Mijn bijen zoemen op stil. Ze vinden het niet leuk. Ik ook niet.",
        "(fluistert) Koperbloemhoning smaakt een beetje naar muntjes. Lekker muntjes.",
        "(fluistert) Kom maar mee, dan leg ik je alles uit."], "op het Bloemenhof bij de Bloementoren (noorden van de Centrale)"),
    # --- hubs (u-huizen / u-gilden) ---------------------------------------------------------------------------------------------
    "kk_poort_vadswatt": ("Kwartiermeester Klinkklaar", [
        "(fluistert) Een eigen huisje? In het Knuffelkwartier is het lekker luid. Ik breng je erheen.",
        "(fluistert) In Vadswatt mag je niet eens hard snurken. In het Knuffelkwartier wel.",
        "(fluistert) Je buren in het Knuffelkwartier zingen onder de douche. Heerlijk."],
        _PLEIN + ", aan de oostkant"),
    "bond_bord_vadswatt": ("Bondenbord-guh Punaisje", [
        "(fluistert) Bonden zoeken leden. Kijk maar op mijn bord. Niet hardop voorlezen.",
        "(fluistert) De Wijstoren doe je met vrienden. Hier vind je ze.",
        "(fluistert) Prik je eigen briefje maar op. Zachtjes. Punaises zijn luid."],
        _POORT + ", bij het prikbord"),
}
BURGERS = {
    "z7_burger_1": ("Uitvinder Knalpot", "op het Geiserplein bij de stoomgeisers (ten westen van de Centrale)", [
        "(fluistert) Ik heb een fluitketel uitgevonden die niet fluit. Hij heeft een prijs gewonnen. De Stilteprijs.",
        "(fluistert) Mijn snor is twee keer afgebrand deze week. Dat is een record. Een stil record.",
        "(fluistert) Die geisers spuiten roze stoom. Vroeger. Nu grijs. Grijze stoom is gewoon mist met ambitie."]),
    "z7_burger_2": ("Deftige Mevrouw Hoepel", "op het Spiraalplein bij De Vadsspiraal (oosten van de stad)", [
        "(fluistert) Mijn hoed heeft een tandwiel. Een echt tandwiel. Het draaide. Nu is het decoratie.",
        "(fluistert) Vroeger gingen we 's avonds naar het stoomorgel. Nu gaan we vroeg naar bed. Heel stil.",
        "(fluistert) Ik heb gehoord dat er een ridder is. Een luide? Spannend."]),
    "z7_burger_3": ("Monteur Roetneus", "op de Tweelinghof bij de Tweelingtorens (westen van de stad)", [
        "(fluistert) Roet op je neus is een eretitel. Ik heb er drie lagen op.",
        "(fluistert) De skybrug tussen de torens kraakt. Kraken is verboden. Hij doet het toch. Held.",
        "(fluistert) Ik repareer alles. Behalve regels."]),
    "z7_burger_4": ("Dokwerker Kogellager", "op het Dokplein bij de Luchtschiphaven (Stationswijk)", [
        "(fluistert) Ik laad zeppelins. De kisten zijn zwaar. Zuchten mag niet. Ik zucht binnenin.",
        "(fluistert) Zie je die drie masten? Vroeger hing er altijd een zeppelin aan. Nu één. Op fluistervaart.",
        "(fluistert) Ik droom van een zeppelin die toetert."]),
    "z7_burger_5": ("Uitvinder Vonkje", "op het Spoelplein in de Uitvinderswijk", [
        "(fluistert) Ik vind vonken uit. Ze zijn al uitgevonden. Ik vind ze opnieuw uit. Beter.",
        "(fluistert) De Hemelorrery op het dak van de Academie liet de planeten draaien. Nu hangen ze stil.",
        "(fluistert) Elektrisch haar is een teken van genie. Of van een ongeluk. Meestal allebei."]),
    "z7_burger_6": ("Conductrice Kaartje", "op het Buispostplein in de Stationswijk", [
        "(fluistert) Ik knip kaartjes voor de tram. De tram rijdt niet. Ik knip toch. Uit gewoonte.",
        "(fluistert) De tram reed over de daken. Je zag de hele stad. Roze en glimmend.",
        "(fluistert) Knip. Knip. Dat mag nog. Net."]),
    "z7_burger_7": ("Heer Hogekraag", "in de Glazen Passage, de glazen winkelstraat ten noorden van de Centrale", [
        "(fluistert) Mijn kraag is zo hoog dat ik mijn eigen voeten niet zie. Dat is chic.",
        "(fluistert) Ik wandel elke dag door de passage. Heel deftig. Heel langzaam. Rennen is verboden.",
        "(fluistert) Heeft u de Kanselier al gezien? Hij wijst. Dan wordt het stil. Ik ga er nooit naast staan."]),
    "z7_burger_8": ("Tuinguh Koperbloem", "op het Bloemenhof bij de Bloementoren (noorden van de Centrale)", [
        "(fluistert) In de Bloementoren groeiden bloemen onder roze lampen. Nu groeien ze een beetje grijs.",
        "(fluistert) Bloemen houden van muziek. Ik zing voor ze. In gebarentaal.",
        "(fluistert) Ruik eens. Koperbloemen. Ze ruiken naar een nieuwe cent."]),
    "z7_burger_9": ("Kadeguh Ankertje", "op het Kraanplein bij de binnenhaven (Havenwijk)", [
        "(fluistert) De raderboten liggen allemaal stil. De meeuwen zijn er blij mee. Rustige zitplaatsen.",
        "(fluistert) Ronkie ronkte zo hard dat de hele haven trilde. Ik mis het trillen.",
        "(fluistert) Kijk uit voor de stoomkevers. Ze knabbelen aan touwen."]),
    "z7_burger_10": ("Proefkonijn Pluimpje", "bij De Hoogkas, de glazen kweektoren in het noordwesten", [
        "(fluistert) Ik ben proefkonijn bij de Academie. Ik probeer uitvindingen uit. Ik heb geen wenkbrauwen meer.",
        "(fluistert) In de Hoogkas groeien tomaten tot aan het dak. Met een liftje om te oogsten.",
        "(fluistert) Volgende week probeer ik een stoomskateboard. Wens me succes. Stil."]),
}
for _id, (_naam, _waar, _r) in BURGERS.items():
    NPCS[_id] = (_naam, _r, _waar)
WACHTEN = {
    "z7_wacht_1": ("Stadswacht Grendel", "bij het kampvuur op het Poortplein, net binnen de Zuidpoort"),
    "z7_wacht_2": ("Oeverwacht Kiezel", "bij het kampvuur op de Zuidoever, aan het kanaal voor de stad"),
    "z7_wacht_3": ("Hoevewacht Schoffel", "bij het kampvuur buiten de Hoevepoort, op De Vadshoeves"),
    "z7_wacht_4": ("Wegwacht Wiel", "bij het kampvuur aan de Oostweg, ten oosten van de stad"),
    "z7_wacht_5": ("Kustwacht Zeepaal", "bij het kampvuur aan de Noordweg, op weg naar de Noordhaven"),
}
WACHT_REGELS = [
    "(fluistert) Steek het kampvuur aan: hier word je wakker als je flauwvalt. Het knettert, maar dat mag. Het is een kampvuur.",
    "(fluistert) Wij bewaken de weg. Met een lantaarn, een fluitje dat we niet mogen gebruiken, en koekjes.",
    "(fluistert) Zie je die posters? 'STIL IS SNEL.' Ik ben al jaren stil. Ik ben nog steeds niet snel."]
for _id, (_naam, _waar) in WACHTEN.items():
    NPCS[_id] = (_naam, WACHT_REGELS, _waar)

# one LOUD line per NPC for after main step 4 (the Centrale runs again; flag z7_luid). Missing = a generic loud line.
LUID = {
    "z7_klinkhamer": "KLANG! KLANG! Hoor je dat? Mijn brug zingt weer! Ik laat hem voor de lol nog een keer zakken!",
    "z7_tandje": "HAHAHA! Daar is ie! Mijn lach! Ik was hem kwijt! HAHA! Sorry. Nee, geen sorry. HAHAHA!",
    "z7_hoogehoed": "Ik heb mijn STIL-stempel in het kanaal gegooid. Hij zonk. Heel stil. Haha.",
    "z7_rap": "Rondjes! RONDJES! Ren, kom op, nog honderd!",
    "z7_ren": "Rap is moe. Ik niet. Ik ben NOOIT moe. Hijg. Hijg.",
    "z7_mo": "Tadaa! Hoor je mijn stoomorgel? Ik speel alles tegelijk! Ook dingen die niet bij elkaar passen!",
    "z7_gietmeester": "BONG! Mijn klok luidt over de hele Ambachtswijk! Zestig jaar werk in één BONG!",
    "z7_peddel": "RONK RONK! Hoor Ronkie eens! Hij ronkt van geluk!",
    "z7_piepklep": "Mijn snor is WEER aangebrand! Van blijdschap deze keer!",
    "z7_buisje": "FLOEP! FLOEP! FLOEP! Alle brieven zoeven weer! Ik ben de gelukkigste postmeester van de wereld!",
    "z7_bougie": "Mijn molens zoemen, mijn schuur gloeit, mijn sla staat recht! Wat een dag!",
    "z7_fluisterpoot": "...",
    "z7_kruimelwiel": "KRAK! Hoor je dat? Iemand eet een koekje! Hardop! Ik huil van geluk!",
    "z7_moer": "Tik-tak-BONK! Lekker sleutelen met lawaai! Zo hoort het!",
    "z7_bout": "Henk mag weer! Henk de moersleutel! KLANK!",
    "z7_sluiswachter": "Piiiiieeep! Mijn sluisdeuren piepen weer. Wat een prachtig geluid.",
    "z7_kraanmeester": "Krrrrraak! Mijn kranen zwaaien weer! Haakje en ik zwaaien mee!",
    "z7_roetje": "Ik giechel nu gewoon op de stoep! Hihihi! Iedereen hoort het!",
    "z7_hoge_pet": "Ik heb een fluitende hoed gemaakt! Hij fluit als je knikt! FIEUW!",
    "z7_propeller": "Motoren aan! VROEEEM! Mijn zeppelins brommen weer als tevreden hommels!",
}
LUID_ALGEMEEN = [
    "Hoor je de stad? Alles bromt, fluit en tikt weer! Ik praat gewoon HARD! Heerlijk!",
    "Ik heb vanochtend gefloten. Gewoon zomaar. Niemand riep sssst! Wat een vrijheid!",
    "Kijk die roze gloed! De Centrale draait! Ik heb drie keer gelachen voor het ontbijt!",
    "Mijn buurman zingt onder de douche. Vals. Het is het mooiste wat ik ooit gehoord heb.",
]

# ---------------------------------------------------------------------------------------------------------------------------
# Where: POIs / areas / campfires (vadsrijk.npc.plek.<kind>.<id>)
# ---------------------------------------------------------------------------------------------------------------------------
PLEK_POI = {
    "z7_brughoofd": "aan de zuidkant van de Koperen Ophaalbrug, voor de Zuidpoort van Vadswatt (de weg vanuit het Zijdeland naar het noorden)",
    "z7_zuidpoort": "in de Zuidpoort van Vadswatt, de poort met de grote vadsklok aan het eind van de ophaalbrug",
    "z7_poortplein": _POORT,
    "z7_centrale_plein": _PLEIN,
    "z7_bevelposter": "bij het grote aanplakbord voor De Wijstoren, de grauwe achtkantige toren in het Hoedenkwartier (ten westen van de Centrale)",
    "z7_stadhuis": "voor het stadhuis aan het Hoedenplein",
    "z7_raderstation": "bij Het Raderstation, de gebogen glazen hal langs de ring in het zuidoosten (met de Radertoren)",
    "z7_kerker": "bij de aspput in het midden van De Grote Vadscentrale (naar binnen door de grote deur aan het Centraleplein)",
    "z7_wijstoren": "voor de deur van De Wijstoren in het Hoedenkwartier",
    "z7_klokspits": "op het Klokplein onder de Klokspits",
    "z7_luchtschiphaven": "op de Luchtschiphaven aan het Dokplein (Stationswijk)",
    "z7_oven": _GIET + ", bij de koude gietoven naast de Messinggieterij",
    "z7_gieterij": _GIET + ", in de Messinggieterij",
    "z7_gietersplein": _GIET + ", bij de mengketel op het Gietersplein",
    "z7_sluis": "bij de sluis in het kanaal ten westen van de Zuidpoort",
    "z7_kraan_1": "bij de havenkraan aan de noordoostkant van de binnenhaven (Havenwijk)",
    "z7_kraan_2": "bij de havenkraan aan de oostkant van de binnenhaven (Havenwijk)",
    "z7_kraan_3": "bij de havenkraan aan de noordwestkant van de binnenhaven (Havenwijk)",
    "z7_binnenhaven": _HAVEN,
    "z7_proeftuin": "in de proeftuin achter de Uitvindersacademie",
    "z7_zeppelinwrak": "bij het zeppelinwrak op Het Proefveld, ver in het noordoosten (de Hoeveweg uit en dan noord)",
    "z7_wrak_brief": "bij de brokstukken van de gondel, aan de zuidoostkant van het zeppelinwrak op Het Proefveld",
    "z7_prototype": "bij de deur van de Uitvindersacademie, bij het half kapotte vliegpak",
    "z7_academie": _UIT,
    "z7_buispostkantoor": _STATION + ", in het Buispostkantoor",
    "z7_stationswijk": _STATION + ", op het Buispostplein",
    "z7_molen_1": "bij de eerste windvlieger, onderaan (west) op de heuvelrug van het windpark (De Vadshoeves)",
    "z7_molen_2": "bij de tweede windvlieger, naast het windpark op de heuvelrug",
    "z7_molen_3": "bij de derde windvlieger, helemaal boven op de heuvelrug",
    "z7_schuur": "bij de Guhrad-schuur van de Raderhoeve, buiten de noordmuur",
    "z7_hoeves": _HOEVES,
    "z7_windpark": "bij het windpark op de heuvelrug van De Vadshoeves",
    "z7_bakkerij": "bij de Koekjesbakkerij in de Havenwijk",
    "z7_koek_1": "op het Klokplein, aan de voet van de Klokspits",
    "z7_koek_2": "voor Het Raderstation (Stationswijk)",
    "z7_koek_3": "voor de Uitvindersacademie (Uitvinderswijk)",
    "z7_hoedenplein": _HOED,
    "z7_dak_1": "in de Pijpensteeg, onder het dakterras",
    "z7_dak_2": "op de zuidwestpunt van het glazen dak van Het Raderstation (de trap in de Radertoren op)",
    "z7_dak_3": "op de noordoostpunt van het glazen dak van Het Raderstation (de trap in de Radertoren op)",
    "z7_kopermijn": "bij de ingang van De Kopermijn, buiten de Mijnpoort in het noordwesten",
    "z7_eerste_guhrad": "diep in De Kopermijn, in de verborgen schacht onder de laatste liftstop",
    "z7_stoomwals": "op de akkers van De Vadshoeves, waar De Ontspoorde Stoomwals overdag zijn rondjes walst",
    "z7_teslatoren": "bij de Grote Teslatoren op Het Proefveld ('s nachts)",
    "z7_noordhaven": "in de Noordhaven aan de noordkust (de Noordweg uit)",
    "z7_vadsschip": "op de oostpier van de Noordhaven, naast het Vadsschip",
    "z7_vuurtoren": "bij de vuurtoren van de Noordhaven",
    "z7_markt": _MARKT,
    "z7_uitkijk_centrale": "boven op het perron van de Radertoren (Het Raderstation), met uitzicht op De Grote Vadscentrale",
    "z7_uitkijk_zuidoever": "op de Zuidoever tegenover de stad, aan het kanaal ten westen van de ophaalbrug",
    "z7_uitkijk_weerheuvel": "op de grasheuvel naast de koepel van de Weerheuvel, ten noorden van de stad",
    "z7_uitkijk_vuurtoren": "op de groene heuvel boven de Noordhaven, met zicht op de vuurtoren",
}
PLEK_GEBIED = {
    "z7_land": "in Het Vadswattse Land, ten noorden van het Zijdeland (over de brug over De Vadsstroom)",
    "z7_vadswatt": "in Vadswatt, de stad binnen de muur",
    "z7_hoeves": _HOEVES,
    "z7_kopermijn": "bij De Kopermijn in het noordwesten, buiten de Mijnpoort",
    "z7_proefveld": "op Het Proefveld in het noordoosten, achter De Vadshoeves",
    "z7_zijdeoever": "op De Zuidoever, aan het kanaal voor de stad",
    # 1.11.4: the silent streets (Z7VerhaalPlekken.GEBIED_KEUZE: the tracker picks the nearest one of a group)
    "z7_stil_pijpensteeg": "in De Pijpensteeg, een stille straat in het zuiden van Vadswatt",
    "z7_stil_glazen_passage": "in De Glazen Passage, een stille straat in het noorden van Vadswatt",
    "z7_stil_tweelinghof": "op Het Tweelinghof, een stil plein in het westen van Vadswatt",
    "z7_stil_spoelplein": "op Het Spoelplein, een stil plein in het noordoosten van Vadswatt",
    "z7_stil_ertsplein": "op Het Ertsplein, een stil plein in het noorden van Vadswatt",
    "z7_stil_spiraalplein": "op Het Spiraalplein, een stil plein in het oosten van Vadswatt",
    "z7_stil_kraanplein": "op Het Kraanplein, een stil plein bij de haven van Vadswatt",
    "z7_dempers": "in de zeven stille straten van Vadswatt",
    "z7_automaten": "in de zeven stille straten van Vadswatt",
    "z7_poetsers": "in stille straten van Vadswatt: De Pijpensteeg, De Glazen Passage, Het Ertsplein en Het Spiraalplein",
    "z7_bezorgers": "in stille straten van Vadswatt: Het Tweelinghof, Het Spoelplein, Het Kraanplein en De Glazen Passage",
}
PLEK_KAMPVUUR = {
    "z7_vadswatt": "op het Poortplein, net binnen de Zuidpoort, bij Stadswacht Grendel",
    "z7_zijdeoever": "op de Zuidoever aan het kanaal, bij Oeverwacht Kiezel",
    "z7_hoeves": "buiten de Hoevepoort, bij Hoevewacht Schoffel",
    "z7_land": "aan de Oostweg, bij Wegwacht Wiel",
    "z7_kopermijn": "aan de Noordweg, bij Kustwacht Zeepaal",
}
UITKIJKEN = {
    "z7_uitkijk_centrale": "Het perron van de Radertoren",
    "z7_uitkijk_zuidoever": "De Zuidoever",
    "z7_uitkijk_weerheuvel": "De Weerheuvel",
    "z7_uitkijk_vuurtoren": "Zicht op de Noordvuurtoren",
}

# ---------------------------------------------------------------------------------------------------------------------------
# Quest items (Z7VerhaalRegistry.QUEST_ITEMS): name, vanilla texture
# ---------------------------------------------------------------------------------------------------------------------------
QUEST_ITEMS = {
    "tandwielveer": ("Tandwielveertje voor de tram", "minecraft:item/copper_ingot"),
    "spoeldraad": ("Rol gloeiend spoeldraad", "minecraft:item/string"),
    "schroot": ("Stukje koper- en goudschroot", "minecraft:item/raw_copper"),
    "brief": ("Verdwaalde buispostbrief", "minecraft:item/paper"),
    "wrakdeel": ("Onderdeel van de zeppelin", "minecraft:item/iron_nugget"),
    "hoed": ("Weggewaaide hoge hoed", "minecraft:item/leather"),
    "poster": ("Afgescheurde Stiltebevel-poster", "minecraft:item/paper"),
    "noot": ("Bladzijde van Mo's liedje", "minecraft:item/map"),
    "koekjes": ("Trommel stille koekjes", "minecraft:item/cookie"),
    "grauwe_brief": ("Grauwe brief (aan de Wijsvinger)", "minecraft:item/paper"),
    "eerste_guhrad": ("Tandje van het Eerste Guhrad", "minecraft:item/gold_nugget"),
}

# ---------------------------------------------------------------------------------------------------------------------------
# Quests. D(type, doel, n, text, bron, kans, plek): text = WHAT + WHO + WHERE; plek = where the tracker points.
# ---------------------------------------------------------------------------------------------------------------------------
QUESTS = []


def D(soort, doel, n, tekst, bron="", kans=0.0, plek=""):
    return dict(soort=soort, doel=doel, n=n, tekst=tekst, bron=bron, kans=kans, plek=plek)


def Q(id, soort, gever, titel, tekst, doelen, aanbod, bezig, klaar, munten=0, items=(), loot="", lv=62, na=(), inleveren=None,
      auto=False, praat=None, actie_aanname="", actie_klaar="", start_items=()):
    QUESTS.append(dict(id=id, soort=soort, gever=gever, titel=titel, tekst=tekst, doelen=doelen, aanbod=aanbod, bezig=bezig, klaar=klaar,
                       beloning=dict(xp=0, munten=munten, items=[list(i) for i in items], wapen=False, loot=loot), lv=lv, na=list(na),
                       inleveren=inleveren or gever, klasse=None, auto=auto, praat=praat or {}, actie_aanname=actie_aanname,
                       actie_klaar=actie_klaar, start_items=[list(i) for i in start_items]))


def item(id):
    return "guhs:vr_z7_npc_" + id


def mob(naam):
    return "guhs:vr_z7_mob_" + naam


def doe(*acties):
    """Several quest actions in a row (Z7Verhaal registers "z7_doe": parts split on '+')."""
    return "z7_doe:" + "+".join(acties) if len(acties) > 1 else acties[0]


HQ = ["z7_hq01_ophaalbrug", "z7_hq02_stille_bevel", "z7_hq03_raderstation", "z7_hq04_hart", "z7_hq05_wijstoren"]
VORIGE = "z6_hq10_moederoase"   # (zone 6's last main quest; Z7Haken also checks the flag zone6_klaar + the zone gate)

# ===== the main story of zone 7: "De Stille Stad" (5) ========================================================================
Q(HQ[0], "hoofd", "z7_klinkhamer", "De Ophaalbrug",
  "Ten noorden van het Zijdeland, over de brug over De Vadsstroom, ligt Vadswatt: een stad die draait op vadskracht. Draaide. Achter "
  "het kanaal staat een koperen ophaalbrug, en daarachter een stad die zo stil is dat je de tandwielen hoort roesten.",
  [D("meld", "z7:brug_omlaag", 1, "Kijk hoe Brugwachter Klinkhamer de Koperen Ophaalbrug voor je laat zakken (aan het brughoofd voor de Zuidpoort)",
     plek="poi:z7_brughoofd"),
   D("gebied", "poi:z7_zuidpoort", 1, "Loop over de ophaalbrug en door de Zuidpoort de stad in", plek="poi:z7_zuidpoort"),
   D("kampvuur", "z7_vadswatt", 1, "Steek het kampvuur aan op het Poortplein, net binnen de Zuidpoort", plek="poi:z7_poortplein"),
   D("praat", "z7_rap", 1, "Loop de Zuidlaan af naar het Centraleplein en praat met Radguh Rap bij de grote deur van de Centrale",
     plek="npc:z7_rap"),
   D("praat", "z7_tandje", 1, "Zoek Hoofdingenieur Tandje aan de westkant van het Centraleplein", plek="npc:z7_tandje")],
  [("npc", "Pssst! Hier! Jij bent geen Demper. Jij hebt geen oorwarmers op. Kom je uit het Zijdeland? Over de grote brug?"),
   ("npc", "Dit is Vadswatt. De stad op vadskracht. Of de stad zonder vadskracht. Het hangt ervan af wie je het vraagt."),
   ("npc", "Ik laat de brug voor je zakken. Maar ssst. Mijn brug maakte altijd zo'n mooie KLANG. Nu moet hij fluisteren.")],
  "De ophaalbrug, de Zuidpoort, het kampvuur op het Poortplein, en Rap en Tandje op het Centraleplein.",
  [("npc", "(fluistert) Een ridder. Een echte. Met voetstappen die je hoort. Kom wat dichterbij, dan hoeven we niet zo hard te fluisteren."),
   ("npc", "(fluistert) Ik ben Tandje, hoofdingenieur van De Grote Vadscentrale. Zie je dat reuzenrad? Het Guhrad. Het hart van de stad."),
   ("npc", "(fluistert) Het staat stil. Al weken. De radguhs durven niet meer te rennen. En zonder rennende radguhs geen vads."),
   ("npc", "(fluistert) Geen vads, geen licht, geen tram, geen muziek. Alleen posters. Overal posters."),
   ("npc", "(fluistert) De Poortwachter bij de Zuidpoort kent je nu. Hij zal je groeten. Zachtjes, natuurlijk. Hij is ook bang.")],
  munten=56000, lv=62, na=[VORIGE], actie_aanname="z7_stad:brug", actie_klaar="z7_stad:poortwachter",
  praat={"z7_rap": [
      ("npc", "(fluistert) Wie ben jij? Je loopt zo... hard. Met je hielen. Dat is dapper."),
      ("npc", "(fluistert) Ik ben Rap. Ik ren in het Guhrad. Rende. Daarbinnen, zie je? Het grote rad achter het glas."),
      ("jij", "Waarom ren je niet meer?"),
      ("npc", "(fluistert) Het mag niet. Er hangt een poster. Rennen is verboden. Fluiten ook. En lachen. Vooral lachen."),
      ("npc", "(fluistert) Praat met Tandje. Hij weet alles. Hij lachte vroeger het hardst van iedereen.")]})

Q(HQ[1], "hoofd", "z7_tandje", "Het Stille Bevel",
  "Wie heeft Vadswatt stil gemaakt, en waarom? Burgemeester Hoogehoed volgt de regels, de posters hangen overal, en op het Hoedenplein "
  "zit een vreemde 'stiltedirecteur' met oorwarmers. Aan de voet van De Wijstoren hangt het grootste bevel van allemaal.",
  [D("praat", "z7_hoogehoed", 1, "Vraag Burgemeester Hoogehoed voor het stadhuis (aan het Hoedenplein) waarom de stad stil is",
     plek="npc:z7_hoogehoed"),
   D("gebied", "poi:z7_bevelposter", 1, "Lees Het Stiltebevel op het grote aanplakbord voor De Wijstoren, de grauwe achtkantige toren in het Hoedenkwartier (loop ernaartoe)",
     plek="poi:z7_bevelposter"),
   D("meld", "z7:bevel", 1, "Lees Het Stiltebevel van Kanselier Wijsneus helemaal", plek="poi:z7_bevelposter"),
   D("opvrolijk", "|".join(mob(m) for m in ("demper", "demper_toeteraar", "demper_rookguh", "demper_posterplakker")), 4,
     "Jaag 4 Dempers weg, de Mika's met oorwarmers en dempers op stokken (alle soorten tellen; ze patrouilleren in de zeven stille straten)",
     plek="gebied:z7_dempers"),
   D("praat", "z7_fluisterpoot", 1, "Spreek Stiltedirecteur Fluisterpoot op het Hoedenplein aan", plek="npc:z7_fluisterpoot"),
   D("praat", "z7_tandje", 1, "Vertel Hoofdingenieur Tandje op het Centraleplein wat je ontdekt hebt", plek="npc:z7_tandje")],
  [("npc", "(fluistert) Het begon op een dinsdag. Iemand wees. Zo. Met een lange grauwe vinger. En toen was het stil."),
   ("npc", "(fluistert) Ga naar de burgemeester. Hoogehoed. Hij heeft de hoogste hoed en de kleinste moed. Maar hij weet wat er gebeurd is.")],
  "De burgemeester, de poster bij De Wijstoren, de Dempers, en de stiltedirecteur op het Hoedenplein.",
  [("npc", "(fluistert) Stil is snel. Stil is SNEL? Ha. Ha. Sorry. Het ontsnapte."),
   ("npc", "(fluistert) Kanselier Wijsneus. Een Vinger van de Keizer. Hij wees naar het Guhrad. En de radguhs werden bang. Zo bang dat ze stopten."),
   ("npc", "(fluistert) En die stiltedirecteur... Fluisterpoot. Ik vertrouw hem niet. Niemand heeft zulke grote oorwarmers zonder reden."),
   ("npc", "(fluistert) Als we het Guhrad weer willen laten draaien, hebben we eerst de tram nodig. Daar rijden de onderdelen mee."),
   ("npc", "(fluistert) Maar de aandrijving van de tram mist zijn koperen raderkoppeling. Die moeten we eerst maken. Ik leg het je uit.")],
  munten=58000, lv=64, na=[HQ[0]], inleveren="z7_tandje",
  praat={"z7_hoogehoed": [
      ("npc", "(fluistert) Een ridder? Heeft u een vergunning om te lopen? Nee? Dan sluipt u maar. Dat mag."),
      ("jij", "Waarom is de hele stad stil?"),
      ("npc", "(fluistert) Dat staat in het Bevel. Kanselier Wijsneus heeft het geschreven. Hij is heel slim. Dat zegt hij zelf."),
      ("npc", "(fluistert) Het hangt bij zijn toren. De Wijstoren. Lees het maar. Maar niet hardop."),
      ("npc", "(fluistert) Ik volg de regels. Dat doe je als burgemeester. Ook als je hoed ervan gaat jeuken.")],
         "z7_fluisterpoot": [
      ("npc", "SSSSST! U loopt te hard. U ademt te hard. U kijkt te hard."),
      ("npc", "Ik ben Fluisterpoot, de stiltedirecteur. Ik zorg dat het Bevel gevolgd wordt. Ik ben heel gewoon. Heel gewone oorwarmers."),
      ("jij", "Waarom heb je een staart met een kroontje erop?"),
      ("npc", "Dat... is een hoedje. Voor mijn staart. Heel normaal in Vadswatt. Doorlopen. Sssst.")]})

Q(HQ[2], "hoofd", "z7_tandje", "Het Raderstation",
  "De zweeftram reed over de daken van Vadswatt, rond de Centrale, van wijk naar wijk. Het Raderstation is stil, de cabines hangen "
  "aan hun kabels, en Radguh Ren wil zo graag weer rondjes rennen in het aandrijfwiel van de Radertoren.",
  [D("praat", "z7_ren", 1, "Overtuig Radguh Ren bij de deur van de Centrale om het aandrijfwiel van de tram weer te laten draaien",
     plek="npc:z7_ren"),
   # (1.11.4: by kind, not by area: the streets are areas of their own, so "gebied:z7_vadswatt" never dropped one)
   D("verzamel", item("tandwielveer"), 3, "Haal 3 tandwielveertjes uit ontregelde Poetsers en Bezorgers in de stille straten (stel ze af, dan "
     "laten ze er vaak eentje vallen)", bron=mob("automaat_poetser") + "|" + mob("automaat_bezorger"), kans=0.6, plek="gebied:z7_automaten"),
   D("gebied", "poi:z7_raderstation", 1, "Breng de veertjes naar Het Raderstation, de gebogen glazen hal in het zuidoosten",
     plek="poi:z7_raderstation"),
   D("meld", "z7:tramrit", 1, "Maak de eerste tramrit: rechtsklik de buispostzuil bij Het Raderstation en kies 'Rondrit over de daken'",
     plek="poi:z7_raderstation"),
   D("praat", "z7_tandje", 1, "Vertel Hoofdingenieur Tandje op het Centraleplein hoe de rit was", plek="npc:z7_tandje")],
  [("npc", "(fluistert) De tram. Als die weer rijdt, kunnen we onderdelen naar de Centrale brengen. En jij komt overal snel."),
   ("npc", "(fluistert) Het aandrijfwiel in de Radertoren draait op een radguh. Ren. Hij is de snelste. Overtuig hem.")],
  "Radguh Ren, drie tandwielveertjes, Het Raderstation, en de eerste tramrit.",
  [("npc", "(fluistert) Je hebt de hele stad gezien! Van boven! En? Grijs, hè? Grijs met een randje grijs."),
   ("npc", "(fluistert) Maar de tram rijdt. Dat is het eerste wat in weken beweegt zonder dat iemand sssst roept."),
   ("npc", "(fluistert) Voor jou. Een vadsfiets. Hij trapt een beetje zwaar zonder vads, maar zodra de Centrale draait, zoeft hij."),
   ("npc", "(fluistert) Nu het echte werk. Het hart van de Centrale. Daar ligt iets op de kern. Iets zwaars en stils.")],
  munten=60000, lv=65, na=[HQ[1]], inleveren="z7_tandje", actie_aanname="z7_stad:tram", actie_klaar="z7_rijdier:vadsfiets",
  praat={"z7_ren": [
      ("npc", "(fluistert) Rennen? In het aandrijfwiel? Voor de tram? Dat is... dat is..."),
      ("npc", "(fluistert) ...dat is het beste idee dat ik deze maand gehoord heb. Maar de posters dan?"),
      ("jij", "Posters kunnen niet rennen. Jij wel."),
      ("npc", "(fluistert) Haha... oeps. Goed. Goed! Repareer de veren van de cabines, dan ren ik. Zachtjes. In het begin.")]})

Q(HQ[3], "hoofd", "z7_tandje", "Het Hart van de Centrale",
  "Diep in De Grote Vadscentrale, voorbij de ketelzalen en de tandwielgangen, ligt de kern van de stad. De Grote Demper, de Knokkel "
  "Kootje van Wijsneus, heeft er een dempdeken overheen gelegd. Haal hem eraf, en Vadswatt wordt wakker.",
  [D("gebied", "poi:z7_kerker", 1, "Ga De Grote Vadscentrale binnen (de grote deur aan het Centraleplein) naar de aspput in het midden",
     plek="poi:z7_kerker"),
   D("meld", "z7:kerker_klaar", 1, "Daal af naar Het Hart van de Centrale en haal de dempdeken van de kern (een kerker: neem vrienden mee)",
     plek="poi:z7_kerker"),
   D("gebied", "poi:z7_centrale_plein", 1, "Ga terug naar buiten, naar het Centraleplein", plek="poi:z7_centrale_plein"),
   D("meld", "z7:leiding", 1, "Kijk wat Tandje ontdekt heeft in het hart van de machine", plek="poi:z7_centrale_plein"),
   D("praat", "z7_tandje", 1, "Praat met Hoofdingenieur Tandje op het Centraleplein", plek="npc:z7_tandje")],
  [("npc", "(fluistert) De kern. Daar moet het gebeuren. Maar beneden zit De Grote Demper. Kootje. Hij is zo groot als een ketel."),
   ("npc", "(fluistert) Hij heeft een dempdeken over de kern gelegd. Zolang die erop ligt, slaapt de vads. Neem vrienden mee. Veel vrienden.")],
  "De Centrale in, Het Hart van de Centrale, de dempdeken van de kern, en terug naar Tandje.",
  [("npc", "Ha... ha... HA... HAHAHAHA! Hoor je dat? Dat ben IK! Mijn lach! Hij was gewoon zoek!"),
   ("npc", "Kijk! Het Guhrad draait! Rap en Ren rennen! De lampen gloeien roze, ring voor ring! HAHAHA!"),
   ("npc", "En de Zuidpoort! De vadsklok loopt weer! BONG! Ik hoor hem tot hier!"),
   ("npc", "Maar die Vadsleiding... Wijsneus heeft de laatste vads uit onze kern afgetapt. Naar Nooitgenoeg. Naar de Keizer."),
   ("npc", "Ik weet waar hij zit. In zijn toren. Ik ga het de burgemeester vertellen. HARDOP. Ha!")],
  munten=40000, loot="episch", lv=67, na=[HQ[2]], inleveren="z7_tandje", actie_aanname="z7_kerker:open",
  actie_klaar=doe("z7_licht:vol", "z7_stad:klok"))

Q(HQ[4], "hoofd", "z7_tandje", "De Wijstoren",
  "De stad gloeit, bromt en lacht weer. Maar in De Wijstoren zit Kanselier Wijsneus nog, met zijn omroeptoeters en zijn posters. "
  "Burgemeester Hoogehoed twijfelt, Muzikant Mo wil spelen, en de hele stad loopt met je mee naar de toren.",
  [D("praat", "z7_hoogehoed", 1, "Overtuig Burgemeester Hoogehoed voor het stadhuis om het Bevel in te trekken", plek="npc:z7_hoogehoed"),
   D("praat", "z7_mo", 1, "Haal Muzikant Mo op bij de Klokspits: hij mag weer spelen", plek="npc:z7_mo"),
   D("gebied", "poi:z7_wijstoren", 1, "Loop met de stad mee naar de deur van De Wijstoren in het Hoedenkwartier", plek="poi:z7_wijstoren"),
   D("meld", "z7:verzegeld", 1, "Kijk wat Kanselier Wijsneus doet", plek="poi:z7_wijstoren"),
   D("meld", "z7:omroep", 1, "Luister naar de omroeptoeters van De Wijstoren", plek="poi:z7_wijstoren"),
   D("praat", "z7_tandje", 1, "Ga terug naar Hoofdingenieur Tandje op het Centraleplein", plek="npc:z7_tandje")],
  [("npc", "De burgemeester moet het Bevel intrekken. Officieel. Met zijn hoed op. Anders blijven de Dempers komen."),
   ("npc", "En Mo! Haal Mo! Een stad die weer lacht, moet ook weer zingen.")],
  "De burgemeester, Muzikant Mo, en met de hele stad naar De Wijstoren.",
  [("npc", "Die stem. Uit de toeters. Dat was hem. De Keizer zelf. Ik heb het koud tot in mijn tandwielen."),
   ("npc", "Wijsneus heeft zich ingesloten. Zijn toren is een raid: neem vrienden mee. Of ga heel dapper alleen. Zijn toeters zijn gemeen."),
   ("npc", "Maar kijk om je heen. De stad gloeit. De tram rijdt. De klok slaat. En niemand fluistert nog. Dat heb jij gedaan."),
   ("npc", "Bij deze ben je Ridder van Vadswatt. Met een stoomfluitje. FIEEEUW! Dat is verplicht. HAHA!")],
  munten=44000, loot="episch", lv=69, na=[HQ[3]], inleveren="z7_tandje", actie_klaar=doe("z7_raid:open", "z7_klaar"),
  praat={"z7_hoogehoed": [
      ("npc", "Ik heb het gehoord. Iedereen heeft het gehoord. De Centrale. Het lachen. Tandje. Hij lachte zo hard dat mijn hoed afwoei."),
      ("npc", "Ik volgde de regels omdat ik dacht dat dat moest. Maar een regel die een stad laat doven, is geen regel. Het is een deken."),
      ("npc", "Hierbij trek ik het Stiltebevel in. Officieel. Met mijn hoed op. En... met een stempel. LUID!"),
      ("npc", "Pfoe. Dat voelde goed. Ga Mo halen. Ik loop met je mee. Iedereen loopt mee.")],
         "z7_mo": [
      ("npc", "Mag het? Echt? Hoor je dat, stoomorgel? WE MOGEN!"),
      ("npc", "Mijn liedje voor de stad is bijna af. Ik speel het later, als de toren stil is. Nu speel ik een mars. Een LUIDE mars."),
      ("npc", "Naar de Wijstoren! Tromgeroffel! Fluitjes! Ketelpauken!")]})

# ===== Ward chains (any order after step 1; each ends with its ward's puzzle and the district glowing half) =====================
# --- Ambachtswijk: "De Messinggieterij" ----------------------------------------------------------------------------------------
Q("z7_amb1_koude_oven", "zij", "z7_gietmeester", "De Messinggieterij: de koude oven",
  "Gietmeester Klokje wil nog één klok gieten, haar laatste en haar mooiste. Maar haar oven is koud, en de poetsautomaten van de "
  "Ambachtswijk poetsen elk kooltje weg dat ze vinden.",
  [D("gebied", "poi:z7_oven", 1, "Kijk in de koude gietoven naast de Messinggieterij in de Ambachtswijk (loop ernaartoe)", plek="poi:z7_oven"),
   D("opvrolijk", mob("automaat_poetser"), 5, "Stel 5 ontregelde Poetsers af in de stille straten van de stad (ze poetsen de kolen weg)",
     plek="gebied:z7_poetsers"),
   D("praat", "z7_klinknagel", 1, "Vraag Smid Klinknagel op het Gietersplein om een zak vadskolen", plek="npc:z7_klinknagel")],
  [("npc", "(fluistert) Een ridder! Kun jij een oven aansteken? Nee? Kun je een poetsautomaat afstellen? Dat is bijna hetzelfde."),
   ("npc", "(fluistert) Ze poetsen alles. Mijn kolen, mijn vormen, mijn wenkbrauwen. Zet ze stil, dan haal ik kolen bij Klinknagel.")],
  "De koude oven, vijf poetsautomaten, en kolen bij Smid Klinknagel.",
  [("npc", "(fluistert) Kolen! Echte vadskolen! Ruik eens. Een beetje roze, een beetje rokerig."),
   ("npc", "(fluistert) De oven gloeit weer een klein beetje. Net genoeg om messing te mengen. Daar hebben we schroot voor nodig.")],
  munten=9500, lv=62, na=[HQ[0]],
  praat={"z7_klinknagel": [
      ("npc", "(fluistert) Kolen voor Klokje? Natuurlijk. Zij heeft mijn eerste hamer gegoten. Hij heeft een gezichtje."),
      ("npc", "(fluistert) Hier, een hele zak. Draag hem zachtjes. Kolen rammelen.")]})

Q("z7_amb2_messing", "zij", "z7_gietmeester", "De Messinggieterij: messing mengen",
  "Messing is koper en een snufje goud, gemengd in de ketel op het Gietersplein. In de steegjes van de Ambachtswijk ligt genoeg schroot: "
  "je moet het alleen vinden.",
  [D("geheim", "teller:z7_schroot", 6, "Raap 6 hoopjes koper- en goudschroot op (rechtsklik) op straat in de Ambachtswijk, in het noordwesten van de stad",
     plek="poi:z7_gietersplein"),
   D("gebied", "poi:z7_gietersplein", 1, "Gooi het schroot in de mengketel op het Gietersplein (loop ernaartoe)", plek="poi:z7_gietersplein")],
  [("npc", "(fluistert) Zes stukjes schroot. Koper, een beetje goud, en één stukje met een tandje. Dat is voor het geluk."),
   ("npc", "(fluistert) Ze liggen overal in de steegjes. Ze glinsteren oranje als je dichtbij bent.")],
  "Zes stukjes schroot, en dan naar de mengketel.",
  [("npc", "(fluistert) Moet je zien! Messing! Zo glanzend dat ik mezelf zie. Ik zie er moe uit. Maar gelukkig moe."),
   ("npc", "(fluistert) Nu de vorm. De gietvormen moeten op volgorde, de kleppen ook. Dat is het moeilijke stuk.")],
  munten=9800, lv=63, na=["z7_amb1_koude_oven"])

Q("z7_amb3_laatste_klok", "zij", "z7_gietmeester", "De Messinggieterij: haar laatste klok",
  "Het messing is gemengd, de oven gloeit. Nu moet de klok gegoten worden: gietvormen op hun plek, kleppen in de goede volgorde. "
  "Als het lukt, gaan de dakwindrozen van de Ambachtswijk weer draaien.",
  [D("meld", "z7:puzzel_ambacht", 1, "Giet de klok: rechtsklik het klephuisje (kastje met kleppen) bij de Messinggieterij en zet de gietvormen en de kleppen "
     "in de goede volgorde", plek="poi:z7_gieterij"),
   D("praat", "z7_gietmeester", 1, "Ga terug naar Gietmeester Klokje voor de Messinggieterij", plek="npc:z7_gietmeester")],
  [("npc", "(fluistert) Dit is het. Mijn laatste klok. Hij gaat in de toren van de gieterij. En als hij luidt..."),
   ("npc", "(fluistert) ...dan luidt hij. Wat de posters ook zeggen.")],
  "De klok gieten in de Messinggieterij.",
  [("npc", "(fluistert) Hij is perfect. Zo rond als een knuffel. Zo glanzend als een nieuwe cent."),
   ("npc", "(fluistert) Kijk omhoog! De dakwindrozen draaien! De Ambachtswijk gloeit! Een beetje. Half. Maar het gloeit!"),
   ("npc", "(fluistert) En kijk wie er uit mijn oven kruipt. Een roetkatje. Ze wil met je mee. Ze houdt van warme ridders.")],
  munten=11000, loot="zeldzaam", lv=63, na=["z7_amb2_messing"], actie_aanname="z7_stad:puzzel_ambacht",
  actie_klaar=doe("z7_licht:ambacht", "z7_huisdier:roetkatje"))

# --- Havenwijk: "Raderboot Ronkie" ----------------------------------------------------------------------------------------------
Q("z7_hav1_sluis", "zij", "z7_peddel", "Raderboot Ronkie: vast in de sluis",
  "Raderboot Ronkie, de trots van de Havenwijk, zit al weken vast in de sluis. De sluisdeuren piepen niet meer, en in de scharnieren "
  "nestelen stoomkevers.",
  [D("praat", "z7_sluiswachter", 1, "Praat met Sluiswachter Kiertje bij de sluis ten westen van de Zuidpoort", plek="npc:z7_sluiswachter"),
   D("gebied", "poi:z7_sluis", 1, "Kijk bij de sluis in het kanaal ten westen van de Zuidpoort waar Ronkie vastzit (loop ernaartoe)", plek="poi:z7_sluis"),
   D("opvrolijk", mob("stoomkever"), 4, "Jaag 4 stoomkevers weg rond de stad en het kanaal (ze knabbelen aan de sluistouwen)",
     plek="gebied:z7_zijdeoever")],
  [("npc", "(fluistert) Ronkie. Mijn raderboot. Hij zit vast in de sluis. Hij ronkt niet. Hij zucht."),
   ("npc", "(fluistert) Kiertje, de sluiswachter, weet wat er mis is. Of hij weet het niet, maar hij zegt het heel zeker.")],
  "Sluiswachter Kiertje, de sluis, en vier stoomkevers.",
  [("npc", "(fluistert) Kevers! In mijn sluis! Geen wonder dat de deuren klemmen."),
   ("npc", "(fluistert) Maar zonder kranen krijgen we Ronkie niet los. Die staan ook stil. Natuurlijk.")],
  munten=9500, lv=62, na=[HQ[0]],
  praat={"z7_sluiswachter": [
      ("npc", "(fluistert) De sluis? Kapot. Nee, niet kapot. Bang. De deuren piepten altijd. Piepen mag niet. Dus doen ze niks."),
      ("npc", "(fluistert) En er zitten stoomkevers in de scharnieren. Ze vinden het daar lekker warm. Jaag ze weg.")]})

Q("z7_hav2_kranen", "zij", "z7_peddel", "Raderboot Ronkie: de stille kranen",
  "De drie havenkranen van de binnenhaven staan stil met hun armen in de lucht. Zonder kranen gaat er geen vracht van Ronkie af, en "
  "zonder lege boot komt hij de sluis niet uit.",
  [D("gebied", "poi:z7_kraan_1", 1, "Smeer de havenkraan aan de noordoostkant van de binnenhaven: loop naar de rode gereedschapskist aan zijn voet", plek="poi:z7_kraan_1"),
   D("gebied", "poi:z7_kraan_2", 1, "Zet de tandwielen recht van de havenkraan aan de oostkant van de binnenhaven: loop naar de gereedschapskist", plek="poi:z7_kraan_2"),
   D("gebied", "poi:z7_kraan_3", 1, "Haal het stoomkevernest uit de havenkraan aan de noordwestkant van de binnenhaven: loop naar de gereedschapskist", plek="poi:z7_kraan_3"),
   D("praat", "z7_kraanmeester", 1, "Vertel Kraanmachinist Haakje op het Kraanplein dat zijn kranen klaar zijn", plek="npc:z7_kraanmeester")],
  [("npc", "(fluistert) Drie kranen. Ze moeten Ronkie leeghalen. Zijn ruim zit vol koekjes van de bakkerij. Die zijn nooit bezorgd."),
   ("npc", "(fluistert) Haakje bedient ze. Maar ze moeten eerst gesmeerd, rechtgezet en ontkeverd.")],
  "Drie havenkranen, en dan Kraanmachinist Haakje.",
  [("npc", "(fluistert) Krrrk. Hoor je dat? Heel zachtjes. De kranen bewegen. Ronkie is leeg. Ruikt naar kaneel."),
   ("npc", "(fluistert) Nu alleen nog de waterstanden in de sluis. Dat is een puzzel. Ik ben slecht in puzzels. Ik ben goed in varen.")],
  munten=9800, lv=63, na=["z7_hav1_sluis"],
  praat={"z7_kraanmeester": [
      ("npc", "(fluistert) Ze bewegen! Mijn kranen! Ik durf ze bijna niet aan te zetten. Ze kraken zo mooi."),
      ("npc", "(fluistert) Voor Ronkie doe ik het. Heel langzaam. Krrrk.")]})

Q("z7_hav3_ronkie", "zij", "z7_peddel", "Raderboot Ronkie: ronken!",
  "Ronkie is leeg en de kranen draaien. Nu moeten de sluiswaterstanden goed: eerst omhoog, dan gelijk, dan open. Lukt het, dan gaan de "
  "Raderkade en de Vadsschroef van de Havenwijk weer draaien.",
  [D("meld", "z7:puzzel_haven", 1, "Zet de waterstanden van de sluis goed: rechtsklik het klephuisje (kastje met kleppen) bij de sluis ten westen van de Zuidpoort",
     plek="poi:z7_sluis"),
   D("praat", "z7_peddel", 1, "Ga terug naar Schipper Peddel bij de binnenhaven", plek="npc:z7_peddel")],
  [("npc", "(fluistert) Dit is het moment. Ik sta aan het roer. Jij doet het water. En dan... ronken. Een klein beetje.")],
  "De waterstanden in de sluis.",
  [("npc", "(fluistert) Hij vaart! Ronkie vaart! Hij ronkt! Zachtjes, maar hij ronkt!"),
   ("npc", "(fluistert) De Raderkade draait, de Vadsschroef pompt, de Havenwijk gloeit half roze. Prachtig."),
   ("npc", "(fluistert) En die kanaaleend die al weken op Ronkies dak woonde, wil met je mee. Ze vindt je stoer.")],
  munten=11000, loot="zeldzaam", lv=63, na=["z7_hav2_kranen"], actie_aanname="z7_stad:puzzel_haven",
  actie_klaar=doe("z7_licht:haven", "z7_huisdier:kanaaleend"))

# --- Uitvinderswijk: "Professor Piepklep" --------------------------------------------------------------------------------------
Q("z7_uit1_vonken", "zij", "z7_piepklep", "Professor Piepklep: vonken in de proeftuin",
  "In de proeftuin van de Uitvindersacademie springen vonken rond: losgeslagen vads uit Piepklep's kapotte proefopstelling. Ze kriebelen, "
  "ze knetteren en ze zetten wenkbrauwen in brand.",
  [D("gebied", "poi:z7_proeftuin", 1, "Ga naar de proeftuin achter de Uitvindersacademie", plek="poi:z7_proeftuin"),
   D("opvrolijk", mob("vonkje"), 6, "Vang 6 vonkjes, losgeslagen vads op de akkers van De Vadshoeves en op Het Proefveld", plek="gebied:z7_hoeves"),
   D("praat", "z7_spoeltje", 1, "Breng het verslag naar Assistent Spoeltje in de proeftuin", plek="npc:z7_spoeltje")],
  [("npc", "(fluistert) Mijn proefopstelling is ontploft. Een beetje. Een klein beetje heel erg."),
   ("npc", "(fluistert) De vonken zijn los. Zes stuks, minstens. Vang ze! Spoeltje houdt de brandblusser vast.")],
  "De proeftuin, zes vonkjes, en Assistent Spoeltje.",
  [("npc", "(fluistert) Allemaal gevangen? Uitstekend! Spoeltje heeft weer wenkbrauwen. Nou ja, plukjes."),
   ("npc", "(fluistert) Nu wil ik weten wat er met mijn zeppelin is gebeurd. Hij is neergestort op het proefveld. Ik durf er niet heen.")],
  munten=9800, lv=63, na=[HQ[0]],
  praat={"z7_spoeltje": [
      ("npc", "(fluistert) Zes vonkjes? En je bent niet eens geschroeid! Hoe doe je dat?"),
      ("npc", "(fluistert) Ik schrijf het op voor de professor. 'Ridder: vonkbestendig.' Hij zal blij zijn.")]})

Q("z7_uit2_zeppelinwrak", "zij", "z7_piepklep", "Professor Piepklep: het zeppelinwrak",
  "Piepklep's proefzeppelin ligt op zijn neus op Het Proefveld, en sindsdien is het proefveld dicht. Tussen de brokstukken liggen de "
  "onderdelen die hij nodig heeft. En misschien nog iets anders.",
  [D("gebied", "poi:z7_zeppelinwrak", 1, "Reis naar het zeppelinwrak op Het Proefveld (ver in het noordoosten)", plek="poi:z7_zeppelinwrak"),
   D("geheim", "teller:z7_wrakdelen", 4, "Raap 4 onderdelen op (rechtsklik) in het gras rond het wrak: de propeller, de stuurklep, het fluitje en de theepot", plek="poi:z7_zeppelinwrak"),
   D("gebied", "poi:z7_wrak_brief", 1, "Doorzoek de brokstukken van de gondel: loop naar de grauwe envelop in het gras, aan de zuidoostkant van het wrak", plek="poi:z7_wrak_brief"),
   D("praat", "z7_piepklep", 1, "Breng alles naar Professor Piepklep bij de Uitvindersacademie", plek="npc:z7_piepklep")],
  [("npc", "(fluistert) Mijn zeppelin, de Piepende Pluim, ligt op het proefveld. Hij landde. Heel snel. Op zijn neus."),
   ("npc", "(fluistert) Ik heb vier onderdelen nodig: de propeller, de stuurklep, het fluitje en de theepot. Ja, de theepot. Belangrijk.")],
  "Het zeppelinwrak, vier onderdelen, en de kapotte gondel.",
  [("npc", "(fluistert) Mijn theepot! Ongedeerd! En de rest ook. Je bent een held."),
   ("npc", "(fluistert) En wat is dit? Een grauwe brief. 'Aan de Wijsvinger.' Uit MIJN gondel?"),
   ("npc", "(fluistert) Iemand heeft mijn zeppelin laten neerstorten. Expres. Zodat het proefveld dicht moest. Zodat niemand de Teslatoren zag."),
   ("npc", "(fluistert) Bewaar die brief. Ik ga verder met mijn vliegpak. Kom straks kijken.")],
  munten=10500, lv=64, na=["z7_uit1_vonken"])

Q("z7_uit3_prototype", "zij", "z7_piepklep", "Professor Piepklep: het vliegpak",
  "In de werkplaats van de Academie hangt Piepklep's grootste uitvinding: een vads-vliegpak. Half kapot, met een gat waar de kern "
  "hoort. Hij heeft spoeldraad nodig om het in elk geval te laten zoemen.",
  [D("gebied", "poi:z7_prototype", 1, "Bekijk het vliegpak-prototype bij de deur van de Uitvindersacademie (loop ernaartoe)", plek="poi:z7_prototype"),
   D("verzamel", item("spoeldraad"), 3, "Haal 3 rollen gloeiend spoeldraad uit vonkwezens en spoelvonken (Het Proefveld)",
     bron="gebied:z7_proefveld", kans=0.4, plek="gebied:z7_proefveld"),
   D("praat", "z7_piepklep", 1, "Breng het spoeldraad naar Professor Piepklep", plek="npc:z7_piepklep")],
  [("npc", "(fluistert) Kom kijken. Mijn meesterwerk. Het vliegpak. Je draagt het op je rug en dan... zoef. In theorie."),
   ("npc", "(fluistert) In de praktijk mist het een kern. Een kern uit een plek die zo diep en zo echt is, dat nog niemand hem gevonden heeft."),
   ("npc", "(fluistert) Maar het spoeldraad kan ik zelf maken. Uit vonkwezens. Drie rollen, dan zoemt het al.")],
  "Het vliegpak bekijken, drie rollen spoeldraad.",
  [("npc", "(fluistert) Zzzzzm. Hoor je dat? Het zoemt! Het vliegt niet, maar het zoemt!"),
   ("npc", "(fluistert) Ooit vind ik die kern. Of jij. Ergens in Het echte Guheinde, zeggen de oude boeken. Dan vliegen we samen."),
   ("npc", "(fluistert) Tot die tijd: dank je. Neem dit mee. Een uitvindersbeloning. Hij is niet ontploft. Nog niet.")],
  munten=11000, loot="zeldzaam", lv=64, na=["z7_uit2_zeppelinwrak"])

Q("z7_uit4_spoelen", "zij", "z7_piepklep", "Professor Piepklep: van spoel naar spoel",
  "Om de Uitvinderswijk weer te laten gloeien moet de stroom van spoel naar spoel springen, over de Hemelorrery op het dak van de "
  "Academie tot aan de Stormvanger op de weerheuvel.",
  [D("meld", "z7:puzzel_uitvinder", 1, "Leid de stroom van spoel naar spoel: rechtsklik het klephuisje (kastje met kleppen) in de proeftuin achter de "
     "Uitvindersacademie", plek="poi:z7_proeftuin"),
   D("praat", "z7_piepklep", 1, "Ga terug naar Professor Piepklep voor de Academie", plek="npc:z7_piepklep")],
  [("npc", "(fluistert) De spoelen staan klaar. Je moet de stroom de goede weg laten springen. Zzzt, zzzt, zzzt. Niet op mijn snor.")],
  "De stroom van spoel naar spoel leiden.",
  [("npc", "(fluistert) De Hemelorrery draait! De planeten! En de Stormvanger vangt bliksem op de heuvel! Mijn snor staat rechtop!"),
   ("npc", "(fluistert) De Uitvinderswijk gloeit half. Half is een goed begin. Half is de helft van alles.")],
  munten=12000, loot="zeldzaam", lv=65, na=["z7_uit1_vonken"], actie_aanname="z7_stad:puzzel_uitvinder", actie_klaar="z7_licht:uitvinder")

# --- Stationswijk: "De Laatste Buispost" ---------------------------------------------------------------------------------------
Q("z7_sta1_brieven", "zij", "z7_buisje", "De Laatste Buispost: verdwaalde brieven",
  "Sinds de buispost stilligt, zijn de brieven uit de buizen gerold, de Stationswijk in. Postmeester Buisje is de laatste die nog "
  "bezorgt, en ze kan er niet bij.",
  [D("geheim", "teller:z7_brieven", 6, "Raap 6 verdwaalde brieven op (rechtsklik) op straat in het zuidoosten van de stad, van de Pijpensteeg tot de stadsmuur", plek="poi:z7_stationswijk"),
   D("praat", "z7_propeller", 1, "Bezorg de brief met de zeppelinstempel bij Luchtschipper Propeller op de Luchtschiphaven", plek="npc:z7_propeller")],
  [("npc", "(fluistert) Zes brieven zijn uit de buizen gerold. Ze liggen ergens in de Stationswijk te heimwee-ruiken."),
   ("npc", "(fluistert) Eentje is voor Propeller, op de Luchtschiphaven. Breng die maar meteen.")],
  "Zes verdwaalde brieven, en eentje voor Propeller.",
  [("npc", "(fluistert) Alle zes! Ze ruiken niet meer naar heimwee. Ze ruiken naar thuis."),
   ("npc", "(fluistert) Maar er was er nog één. Een grauwe. Die zat helemaal niet in mijn buizen. Roetje heeft hem gezien.")],
  munten=9500, lv=62, na=[HQ[0]],
  praat={"z7_propeller": [
      ("npc", "(fluistert) Een brief voor mij? Van mijn moeder! Ze schrijft dat ik mijn sjaal moet dragen als ik vlieg."),
      ("npc", "(fluistert) Ik draag hem al. Zie je? Dank je, ridder.")]})

Q("z7_sta2_grauwe_brief", "zij", "z7_buisje", "De Laatste Buispost: een grauwe brief",
  "Schoorsteenveger Roetje zag een grauwe envelop op een dakterras boven de Pijpensteeg. Geen gewone brief: hij heeft een zegel in "
  "de vorm van een wijzende vinger.",
  [D("praat", "z7_roetje", 1, "Vraag Schoorsteenveger Roetje in de Pijpensteeg waar hij de grauwe envelop zag", plek="npc:z7_roetje"),
   D("gebied", "poi:z7_dak_1", 1, "Pak de grauwe envelop: hij is van het dakterras gewaaid, de Pijpensteeg in (loop ernaartoe)", plek="poi:z7_dak_1"),
   D("praat", "z7_buisje", 1, "Breng de grauwe brief naar Postmeester Buisje bij het Buispostkantoor", plek="npc:z7_buisje")],
  [("npc", "(fluistert) Een grauwe envelop. Hij stond niet op mijn lijst. Ik wil weten wat erin staat. Dat mag niet. Ik wil het toch.")],
  "Roetje, het dakterras, en de grauwe brief.",
  [("npc", "(fluistert) 'Aan de Wijsvinger.' Van... Nooitgenoeg. Van de Keizer zelf?"),
   ("npc", "(fluistert) Hij wil meer vads. Steeds meer. Door een leiding onder de stad. Daarom moest alles stil: dan merkt niemand het aftappen."),
   ("npc", "(fluistert) Tandje moet dit weten. Later. Eerst de buispost. Zonder buispost geen nieuws.")],
  munten=10000, lv=63, na=["z7_sta1_brieven"],
  praat={"z7_roetje": [
      ("npc", "(fluistert) Een grauwe envelop? Ja! Op het dakterras boven de steeg. En net nu, floep, waait hij eraf."),
      ("npc", "(fluistert) Hij ligt iets verderop in de steeg, onder het terras. Raap hem op voor iemand hem wegveegt. Ik dus. Ik veeg alles weg.")]})

Q("z7_sta3_wissels", "zij", "z7_buisje", "De Laatste Buispost: de wissels",
  "De glazen buizen van de buispost lopen kriskras door de Stationswijk. Als de wissels goed staan, zoeven de capsules weer en gaan "
  "de zonnebloempanelen op de daken open.",
  [D("meld", "z7:puzzel_station", 1, "Zet de buispostwissels goed: rechtsklik het klephuisje (kastje met kleppen) bij het Buispostkantoor", plek="poi:z7_buispostkantoor"),
   D("praat", "z7_buisje", 1, "Ga terug naar Postmeester Buisje voor het Buispostkantoor", plek="npc:z7_buisje")],
  [("npc", "(fluistert) De wissels. Links, rechts, rechtdoor, floep. Als het goed staat, hoor je het.")],
  "De buispostwissels.",
  [("npc", "(fluistert) FLOEP! Oh. Sorry. Dat was ik. Van blijdschap. De buizen zoeven weer!"),
   ("npc", "(fluistert) De zonnebloempanelen draaien naar de zon. De Stationswijk gloeit half. Mijn hart helemaal."),
   ("npc", "(fluistert) En deze schoorsteenrat sliep in mijn sorteerbak. Ze wil met je mee. Ze kan heel goed brieven knabbelen. Eh, sorteren.")],
  munten=11000, loot="zeldzaam", lv=64, na=["z7_sta2_grauwe_brief"], actie_aanname="z7_stad:puzzel_station",
  actie_klaar=doe("z7_licht:station", "z7_huisdier:schoorsteenrat"))

# --- Platteland: "Boer Bougie" --------------------------------------------------------------------------------------------------
Q("z7_pla1_molens", "zij", "z7_bougie", "Boer Bougie: de windvliegers",
  "Op de heuvelrug van De Vadshoeves hangen de windvliegers slap aan hun touwen. Er is wind genoeg; ze durven alleen niet meer te zoemen.",
  [D("praat", "z7_wiekje", 1, "Praat met Molenaar Wiekje bij het windpark op de heuvelrug", plek="npc:z7_wiekje"),
   D("gebied", "poi:z7_molen_1", 1, "Laat de eerste windvlieger op, onderaan (west) op de heuvelrug: loop ernaartoe", plek="poi:z7_molen_1"),
   D("gebied", "poi:z7_molen_2", 1, "Laat de tweede windvlieger op, naast het windpark op de heuvelrug: loop ernaartoe", plek="poi:z7_molen_2"),
   D("gebied", "poi:z7_molen_3", 1, "Laat de derde windvlieger op, boven (oost) op de heuvelrug: loop ernaartoe", plek="poi:z7_molen_3")],
  [("npc", "Ha, een ridder! Buiten de muur mag je gewoon praten. Half hardop. Kijk naar mijn heuvel. Zie je die slappe vliegers?"),
   ("npc", "Dat zijn windvliegers. Ze vangen wind en maken vads. Als ze durven. Wiekje weet hoe je ze oplaat.")],
  "Molenaar Wiekje en de drie windvliegers.",
  [("npc", "Ze vliegen! Hoor je ze zoemen? Zachtjes nog. Maar ze zoemen!"),
   ("npc", "Nu mijn oogsters nog. Die zijn helemaal op hol. Ze oogsten alles. Ook dingen die geen groente zijn.")],
  munten=10000, lv=64, na=[HQ[1]],
  praat={"z7_wiekje": [
      ("npc", "Oplaten? Je pakt het touw, je kijkt de vlieger lief aan, en je zegt: vlieg maar. Niet te hard. Hij is verlegen."),
      ("npc", "Drie stuks. Van onder naar boven op de heuvelrug. De bovenste is de dapperste.")]})

Q("z7_pla2_oogsters", "zij", "z7_bougie", "Boer Bougie: ontregelde oogsters",
  "De oogstautomaten van De Vadshoeves zijn op hol. Ze oogsten sla, schoenen, wasgoed en een keer een kip. Stel ze af, dan worden ze "
  "weer lief.",
  [D("opvrolijk", mob("automaat_oogster"), 6, "Stel 6 ontregelde oogstautomaten af op De Vadshoeves (een poef van roze stoom)",
     plek="gebied:z7_hoeves"),
   D("praat", "z7_veertje", 1, "Vertel Boerin Veertje op de Knabbelhoeve dat haar akkers veilig zijn", plek="npc:z7_veertje")],
  [("npc", "Zes oogsters zijn op hol. Ze zijn niet boos. Ze zijn in de war. Zonder vads weten ze niet meer wat ze doen."),
   ("npc", "Stel ze af: een tikje hier, een klopje daar, en poef. Roze stoom. Dan zijn ze weer lief.")],
  "Zes oogstautomaten afstellen, en Boerin Veertje.",
  [("npc", "Ze oogsten weer gewoon sla! En de kip is terug. Een beetje geschrokken."),
   ("npc", "Nu de Guhrad-schuur. Die is zo donker als een laars. Daar moet iets kapot zijn.")],
  munten=10500, lv=65, na=["z7_pla1_molens"],
  praat={"z7_veertje": [
      ("npc", "Mijn akkers! Rustig! Geen enkele oogster die mijn schoenen wil! Dank je, ridder."),
      ("npc", "Hier, een mandje knabbels. Met de hand gemaakt. Daarom zijn ze een beetje scheef.")]})

Q("z7_pla3_schuur", "zij", "z7_bougie", "Boer Bougie: de Guhrad-schuur",
  "In de schuur van de Raderhoeve staat een klein Guhrad, het broertje van het grote in de Centrale. De draden ernaartoe zijn kapot en "
  "er springen vonkwezens uit.",
  [D("gebied", "poi:z7_schuur", 1, "Kijk bij de Guhrad-schuur van de Raderhoeve, net buiten de noordmuur van de stad", plek="poi:z7_schuur"),
   D("opvrolijk", mob("vonkwezen"), 4, "Vang 4 vonkwezens die uit de kapotte draden springen (rond de hoeves en het proefveld)",
     plek="gebied:z7_hoeves")],
  [("npc", "Mijn Guhrad-schuur. Daar draaide een klein Guhrad. Een boerenradje. Nu springen er vonken uit de draden."),
   ("npc", "Vonkwezens. Losgeslagen vads met een humeur. Vang er vier, dan kan ik de draden plakken.")],
  "De Guhrad-schuur, en vier vonkwezens.",
  [("npc", "Geplakt! Met tape en goede wil. Nu alleen nog de draden over de masten naar de stad koppelen."),
   ("npc", "Dat is het lastige stuk. Elke draad moet naar de goede mast. Anders krijgt de koeienstal de stroom van de kaasmakerij.")],
  munten=11000, lv=65, na=["z7_pla2_oogsters"])

Q("z7_pla4_draden", "zij", "z7_bougie", "Boer Bougie: draden over de masten",
  "De draden van de hoeves lopen over hoge masten naar de stad. Koppel ze goed, dan gaan de Windvliegers en de Zonnekroon weer stroom "
  "leveren en gloeit het platteland.",
  [D("meld", "z7:puzzel_platteland", 1, "Koppel de draden over de masten: rechtsklik het klephuisje (kastje met kleppen) bij het windpark", plek="poi:z7_windpark"),
   D("praat", "z7_bougie", 1, "Ga terug naar Boer Bougie bij de Raderhoeve", plek="npc:z7_bougie")],
  [("npc", "De laatste klus. De draden. Elke draad naar zijn eigen mast. Kijk goed naar de kleurtjes.")],
  "De draden over de masten koppelen.",
  [("npc", "Kijk! De Zonnekroon draait mee met de zon! De windvliegers zoemen! Het platteland gloeit!"),
   ("npc", "Voor jou. Een stoompony. Opwindbaar, koperen hoefjes, en een fluitje als hij blij is. Hij is altijd blij."),
   ("npc", "Wind hem op met het sleuteltje in zijn rug. Niet te ver. Dan wordt hij een stoomraket.")],
  munten=12000, loot="zeldzaam", lv=66, na=["z7_pla3_schuur"], actie_aanname="z7_stad:puzzel_platteland",
  actie_klaar=doe("z7_licht:platteland", "z7_rijdier:stoompony"))

# ===== the mount quest: the Stoomstapper (at the monteurs, like zone 6's flying carpet) =========================================
Q("z7_rq_stoomstapper", "rijdier", "z7_moer", "Een stoomstapper",
  "Monteur Moer bouwt stoomstappers: grote koperen loopbenen met een zadeltje, die over alles heen stappen. Ze heeft alleen veren en "
  "een moersleutel nodig. De grootste moersleutel van de stad.",
  [D("opvrolijk", mob("automaat_bezorger"), 4, "Stel 4 ontregelde Bezorgers af in de stille straten van de stad (ze hebben Moers veren gestolen)",
     plek="gebied:z7_bezorgers"),
   D("praat", "z7_bout", 1, "Leen de grote moersleutel Henk van Monteur Bout op het Ertsplein", plek="npc:z7_bout"),
   D("meld", "z7:stoomstapper", 1, "Breng Henk naar Monteur Moer bij het Ertsstation: zij bouwt je stoomstapper", plek="npc:z7_moer"),
   D("gebied", "poi:z7_centrale_plein", 1, "Proefrit! Stap met je stoomstapper naar het Centraleplein", plek="poi:z7_centrale_plein"),
   D("praat", "z7_moer", 1, "Stap terug naar Monteur Moer bij het Ertsstation", plek="npc:z7_moer")],
  [("npc", "(fluistert) Een stoomstapper? Voor jou? Ja. Je hebt lange benen nodig in deze stad. Al die trappetjes."),
   ("npc", "(fluistert) De bezorgautomaten hebben mijn veren gestolen. Stel ze af, dan vallen de veren eruit. En haal Henk bij Bout.")],
  "Vier bezorgautomaten, Henk de moersleutel bij Bout, de stoomstapper, en een proefrit.",
  [("npc", "(fluistert) Hij stapt! Over bankjes, over trappetjes, over Dempers als het moet. Netjes, hè?"),
   ("npc", "(fluistert) Hij heet nog niks. Geef hem een naam. Iets met een tandwiel erin.")],
  munten=30000, lv=64, na=[HQ[1]],
  praat={"z7_bout": [
      ("npc", "(fluistert) Henk? Je wilt HENK lenen? Voor Moer? ...Goed dan. Voor Moer doe ik alles."),
      ("npc", "(fluistert) Wees lief voor hem. Hij is zwaar en gevoelig.")],
         "z7_moer": [
      ("npc", "(fluistert) Henk! Daar is hij! Ga zitten. Even niet kijken. Tik. Tak. Bonk. Sssssst. Psssssh..."),
      ("npc", "(fluistert) Klaar. Een stoomstapper. Klim erop. Benen goed vast. En nu: stap!")]})

# ===== side quests (10) ==========================================================================================================
Q("z7_s01_koekjes", "zij", "z7_kruimelwiel", "Stille koekjes",
  "De automatische Koekjesbakkerij bakt nog steeds. Maar koekjes kraken, en kraken is verboden. Bakker Kruimelwiel heeft een trommel "
  "vol, en drie hongerige plekken in de stad.",
  [D("gebied", "poi:z7_koek_1", 1, "Bezorg koekjes op het Klokplein, aan de voet van de Klokspits (loop ernaartoe)", plek="poi:z7_koek_1"),
   D("gebied", "poi:z7_koek_2", 1, "Bezorg koekjes voor Het Raderstation, de gebogen glazen hal (loop ernaartoe)", plek="poi:z7_koek_2"),
   D("gebied", "poi:z7_koek_3", 1, "Bezorg koekjes voor de Uitvindersacademie in het noordoosten (loop ernaartoe)", plek="poi:z7_koek_3")],
  [("npc", "(fluistert) Mijn bakkerij bakt en bakt. Niemand eet. Ze zijn bang om te kraken."),
   ("npc", "(fluistert) Breng deze trommel rond. Op drie plekken. Zeg dat ze heel langzaam moeten kauwen.")],
  "Koekjes bezorgen bij de Klokspits, het Raderstation en de Academie.",
  [("npc", "(fluistert) Ze hebben gegeten? Allemaal? Hoorde iemand het kraken? Nee? Dan zijn het de stilste koekjes ooit."),
   ("npc", "(fluistert) Hier, de laatste. Voor jou. Mag je opeten als de stad weer lacht. Dan mag het kraken.")],
  munten=9000, lv=62, na=[HQ[0]], start_items=[(item("koekjes"), 1)])

Q("z7_s02_hoeden", "zij", "z7_hoge_pet", "Weggewaaide hoeden",
  "De stoomgeisers van Vadswatt blazen steeds hoge hoeden van deftige hoofden. Ze liggen op pleinen en straten, van het Hoedenkwartier "
  "tot Het Spiraalplein en de Bloementoren. Hoedenmaker Hoge Pet wil ze terug.",
  [D("geheim", "teller:z7_hoeden", 5, "Raap 5 weggewaaide hoge hoeden op (rechtsklik): ze liggen op straat in het noorden en oosten van de stad, bijvoorbeeld op het Hoedenplein", plek="poi:z7_hoedenplein")],
  [("npc", "(fluistert) Vijf hoeden. Weg. Weggeblazen door de geisers. Hun eigenaren staan blootshoofds. Dat is niet deftig."),
   ("npc", "(fluistert) Ze liggen op straat, hier en een paar pleinen verder. Breng ze terug, dan maak ik er nieuwe veren aan.")],
  "Vijf hoge hoeden, op straat in het noorden en oosten van de stad.",
  [("npc", "(fluistert) Alle vijf! Eentje heeft een deuk. Die van de burgemeester. Zeg het niet tegen hem."),
   ("npc", "(fluistert) Hier, een veertje voor jouw hoed. Je hebt geen hoed? Dan is het een veertje voor later.")],
  munten=9500, lv=63, na=[HQ[0]])

Q("z7_s03_posters", "zij", "z7_roetje", "Weg met de posters",
  "Overal in Vadswatt hangen de posters van Het Stiltebevel: 'STIL IS SNEL', 'NIET FLUITEN', 'LACHEN ALLEEN OP AANVRAAG'. Roetje "
  "wil ze eraf. Allemaal. Zonder dat iemand het hoort.",
  [D("geheim", "teller:z7_posters", 8, "Scheur 8 Stiltebevel-posters af (rechtsklik): 'STIL IS SNEL', op muren en aanplakborden rond de pleinen van de stad",
     plek="poi:z7_centrale_plein")],
  [("npc", "(fluistert) Zie je die posters? Ik veeg al jaren schoorstenen, maar dit is het vieste wat ik ooit gezien heb."),
   ("npc", "(fluistert) Scheur er acht af. Op de pleinen. Niet te hard scheuren. Of wel. Ik zeg niks.")],
  "Acht posters van de muren.",
  [("npc", "(fluistert) Acht! De muren kunnen weer ademen. Ze waren zo grijs. Nu zijn ze gewoon vies. Veel beter."),
   ("npc", "(fluistert) Weet je wat ik nog meer weet? Een route over het glazen dak. Helemaal tot boven in de Radertoren. Zin in?")],
  munten=10000, lv=64, na=[HQ[1]])

Q("z7_s04_dakterras", "zij", "z7_roetje", "De dakterrasroute",
  "Schoorsteenveger Roetje kent een route over de daken van Vadswatt: van zijn steeg naar het glazen dak van Het Raderstation, en dan "
  "helemaal naar boven in de Radertoren. Daar heb je het mooiste uitzicht van de stad.",
  [D("gebied", "poi:z7_dak_1", 1, "Begin in de Pijpensteeg, onder het dakterras", plek="poi:z7_dak_1"),
   D("gebied", "poi:z7_dak_2", 1, "Ga in Het Raderstation de trap van de Radertoren op, stap halverwege het glazen dak op en loop naar de zuidwestpunt", plek="poi:z7_dak_2"),
   D("gebied", "poi:z7_dak_3", 1, "Loop over het glazen dak naar de andere kant, de noordoostpunt", plek="poi:z7_dak_3"),
   D("gebied", "poi:z7_uitkijk_centrale", 1, "Ga terug de trap op, helemaal naar boven: het perron van de Radertoren, aan de kant van de Centrale", plek="poi:z7_uitkijk_centrale")],
  [("npc", "(fluistert) Boven op de daken hoort niemand je. Daar mag je giechelen. Hihi. Zie je?"),
   ("npc", "(fluistert) Eerst mijn steeg, dan het glazen dak van Het Raderstation, en dan... de Radertoren op. Niet naar beneden kijken.")],
  "Over het glazen dak tot boven in de Radertoren.",
  [("npc", "(fluistert) Je bent er geweest! Boven in de Radertoren! Heb je hard gegiecheld? Ik hoorde je hier beneden."),
   ("npc", "(fluistert) En die dakduif die je achterna vloog, is van het duivenhok. Ze wil bij jou wonen. Ze koert heel zacht.")],
  munten=11000, loot="zeldzaam", lv=64, na=["z7_s03_posters"], actie_klaar="z7_huisdier:dakduif")

Q("z7_s05_mo", "zij", "z7_mo", "Het liedje van Mo",
  "Muzikant Mo schrijft een liedje voor heel Vadswatt. Maar een Demper heeft zijn bladmuziek weggeblazen, de stad in. Vier bladzijden "
  "liggen ergens rond de Klokspits, de markt en de pleinen.",
  [D("geheim", "teller:z7_noten", 4, "Raap de 4 bladzijden van Mo's liedje op (rechtsklik): bij de Klokspits, in de Overdekte Markt, op het Geiserplein en het Hoedenplein",
     plek="poi:z7_klokspits")],
  [("npc", "(fluistert) Mijn liedje. Vier bladzijden. Weggeblazen door een Demper met een blaasbalg. Hij vond het te vrolijk."),
   ("npc", "(fluistert) Breng ze terug. Ik speel het nog niet. Maar ooit. Als de toren stil is, speel ik het voor de hele stad.")],
  "Vier bladzijden van Mo's liedje.",
  [("npc", "(fluistert) Alle vier! Kijk. 'Een stad die lacht, is nooit te stil.' Dat is het refrein."),
   ("npc", "(fluistert) Het laatste stuk speel ik door de toeters van de Wijstoren. Ooit. Dat beloof ik je. Op mijn trommel.")],
  munten=9500, lv=63, na=[HQ[0]])

Q("z7_s06_kopermijn", "zij", "z7_kopergraaf", "De Kopermijn",
  "Onder het platteland ligt De Kopermijn, met groene kopervenen, mijnkarretjes en een liftkooi die verdieping per verdieping zakt. "
  "Onderin boort De Ontspoorde Boorkop zonder te weten waarom.",
  [D("gebied", "poi:z7_kopermijn", 1, "Ga naar de ingang van De Kopermijn buiten de Mijnpoort (noordwesten)", plek="poi:z7_kopermijn"),
   D("meld", "z7:grot_klaar", 1, "Zak met de liftkooi af naar de bodem van de mijn en vrolijk De Ontspoorde Boorkop op (neem vrienden mee)",
     plek="poi:z7_kopermijn"),
   D("praat", "z7_kopergraaf", 1, "Vertel Mijnbaas Kopergraaf bij de mijningang hoe het ging", plek="npc:z7_kopergraaf")],
  [("npc", "Een ridder die wil afdalen? Mooi. De liftkooi gaat pas verder als iedereen aan boord is. En op elke stop wacht er iets."),
   ("npc", "Onderin zit de Boorkop. Hij is niet slecht. Hij is ontspoord. Stel hem af, dan stopt het gedreun in mijn oren.")],
  "De Kopermijn in, de liftkooi af, De Ontspoorde Boorkop.",
  [("npc", "Hij is stil! Niet het stil van de stad. Het goede stil. Het stil na een lange werkdag."),
   ("npc", "Wist je dat er een oude schacht is die op geen enkele kaart staat? De oude mijnwerkers fluisterden erover. Over het allereerste rad.")],
  munten=16000, loot="episch", lv=66, na=[HQ[1]], actie_aanname="z7_grot:open")

Q("z7_s07_eerste_guhrad", "zij", "z7_kopergraaf", "Het allereerste Guhrad",
  "Diep in De Kopermijn, achter een schacht die op geen enkele kaart staat, zou het allereerste Guhrad liggen: het rad waarmee Vadswatt "
  "ooit begon.",
  [D("meld", "z7:eerste_guhrad", 1, "Vind de verborgen schacht diep in De Kopermijn en het allereerste Guhrad", plek="poi:z7_eerste_guhrad"),
   D("praat", "z7_tandje", 1, "Vertel Hoofdingenieur Tandje op het Centraleplein wat je gevonden hebt", plek="npc:z7_tandje")],
  [("npc", "Het eerste Guhrad. Gebouwd door de eerste radguh, met haar eigen pootjes. Ze rende er rondjes in tot het licht werd."),
   ("npc", "Zo begon Vadswatt. Met één guh die rende. Zoek de schacht. Hij moet ergens onder de laatste liftstop zitten.")],
  "De verborgen schacht in De Kopermijn, en dan naar Tandje.",
  [("z7_tandje", "Het eerste Guhrad? Echt? Met een tandje erin gekerfd? Dat is... dat is van mijn betovergrootmoeder!"),
   ("z7_tandje", "Daarom heet ik Tandje. Ze kerfde in elk rad een tandje. Voor geluk."),
   ("z7_tandje", "Hou dat tandje maar. Ze zou het jou gegeven hebben. Ze hield van guhs die rennen.")],
  munten=18000, loot="episch", lv=67, na=["z7_s06_kopermijn"], inleveren="z7_tandje", items=[(item("eerste_guhrad"), 1)])

Q("z7_s08_stoomwals", "zij", "z7_veertje", "De Ontspoorde Stoomwals",
  "Overdag rolt een reusachtige koperen wegwals over De Vadshoeves. Hij walst rondjes over de akkers, de paden en Veertje's sla. "
  "Hij is niet boos: hij is ontspoord.",
  [D("meld", "z7:stoomwals", 1, "Stel De Ontspoorde Stoomwals af op de akkers van De Vadshoeves (overdag; veldbaas: neem vrienden mee)",
     plek="poi:z7_stoomwals"),
   D("praat", "z7_veertje", 1, "Ga terug naar Boerin Veertje op de Knabbelhoeve", plek="npc:z7_veertje")],
  [("npc", "Daar gaat hij weer. De Stoomwals. Hij walst al drie weken rondjes. Mijn sla is zo plat als een pannenkoek."),
   ("npc", "Er zitten stelkleppen op zijn rug. Draai ze dicht, dan komt hij tot rust. Neem vrienden mee. Hij is heel groot.")],
  "De Ontspoorde Stoomwals afstellen.",
  [("npc", "Hij staat stil! Hij snort tevreden. Als een kat. Een kat van tien ton."),
   ("npc", "Mijn sla groeit weer omhoog. Heel langzaam. Hij moet even bijkomen.")],
  munten=16000, loot="episch", lv=66, na=[HQ[1]])

Q("z7_s09_vonkenkoningin", "zij", "z7_bliksem", "De Vonkenkoningin",
  "'s Nachts danst er iets rond de Grote Teslatoren op Het Proefveld: een koningin van vonken, met bliksembogen tussen de spoelen. "
  "Weerguh Bliksem wil weten wat het is. En of het weg kan.",
  [D("meld", "z7:vonkenkoningin", 1, "Versla De Vonkenkoningin bij de Grote Teslatoren op Het Proefveld ('s nachts; veldbaas: neem vrienden mee)",
     plek="poi:z7_teslatoren"),
   D("praat", "z7_bliksem", 1, "Vertel Weerguh Bliksem op de weerheuvel wat er gebeurde", plek="npc:z7_bliksem")],
  [("npc", "Elke nacht. Vonken. Een kroon van bliksem. Mijn meters slaan op tilt en mijn haar ook."),
   ("npc", "Ga 's nachts naar de Teslatoren. Kijk uit voor de spoelen. Als de bogen tussen de spoelen springen: wegwezen.")],
  "De Vonkenkoningin bij de Teslatoren.",
  [("npc", "Rustig? Echt? Mijn meters wijzen weer gewoon 'grijs'. Nee wacht. 'Roze'. Dat is nieuw!"),
   ("npc", "Ze was losgeslagen vads, zeg je? Uit de Teslatoren? Dan moet iemand die toren ooit expres hebben opengezet...")],
  munten=18000, loot="episch", lv=69, na=[HQ[2]])

Q("z7_s10_vadsschip", "zij", "z7_boegbeeld", "Het Vadsschip",
  "In de Noordhaven ligt het Vadsschip: een raderstoomschip op vadskracht, met raderkasten, schoorstenen en een toeter. Havenmeester "
  "Boegbeeld laat het je graag zien.",
  [D("gebied", "poi:z7_noordhaven", 1, "Reis naar de Noordhaven aan de noordkust (de Noordweg uit)", plek="poi:z7_noordhaven"),
   D("gebied", "poi:z7_vadsschip", 1, "Bekijk het Vadsschip vanaf de oostpier", plek="poi:z7_vadsschip"),
   D("praat", "z7_boegbeeld", 1, "Praat met Havenmeester Boegbeeld bij het havenkantoortje", plek="npc:z7_boegbeeld")],
  [("npc", "Kom je het schip zien? Iedereen wil het schip zien. Ik ook, elke dag weer."),
   ("npc", "Loop maar naar de oostpier. Hij toetert zo. Schrik niet. Of schrik wel. Het is leuk om te schrikken.")],
  "De Noordhaven en het Vadsschip.",
  [("npc", "Mooi, hè? Ooit vaart hij naar andere landen. Over de grote zee. Naar plekken die nog op geen kaart staan."),
   ("npc", "Nu vaart hij een rondje en komt terug. Oefenen, zeg ik altijd. Een schip moet oefenen."),
   ("npc", "Als het zover is, krijg jij de eerste kaartjes. Beloofd. Op mijn boegbeeld.")],
  munten=9000, lv=62, na=[HQ[0]])

# ===== quest xp ==================================================================================================================
# Zone 7 "Vadswatt" (lv 62-70; VASTELAND_REVAMP Ronde 18 + "Correctie levelplafond"): a player comes from the Zijdeland at ~66
# (main only). Target: from there the main line alone ends at ~69.5 before the raid (lv 70), everything (main + ward chains +
# side + field bosses + the cave run) at ~72.5, never a rush to 100 (5-6 choice zones follow). Computed with
# tools/vadsrijk/xpbalans.py (ZONES[7], row "keten", 2 kills on the way: A 66.0 -> ~69.6); the xp curve above 66 is
# Levels.xpVoor (x (1 + 0.05 (l - 66))).
HOOFD_XP = {HQ[0]: 11000, HQ[1]: 12000, HQ[2]: 13000, HQ[3]: 15000, HQ[4]: 17000}   # (+ the quests' own kills and De Grote Demper)
ZIJ_XP = 1000        # a ward/side quest step (their kills and the walk add about as much again)
ZIJ_FINALE_XP = 1500  # the last step of a ward chain (the puzzle)
RIJDIER_XP = 1400
BAAS_ZIJ_XP = 2000   # field bosses, the cave run, the first Guhrad (the boss itself gives its own xp too)
_FINALES = {"z7_amb3_laatste_klok", "z7_hav3_ronkie", "z7_uit4_spoelen", "z7_sta3_wissels", "z7_pla4_draden"}
_BAAS_ZIJ = {"z7_s06_kopermijn", "z7_s07_eerste_guhrad", "z7_s08_stoomwals", "z7_s09_vonkenkoningin"}
for _q in QUESTS:
    if _q["soort"] == "hoofd":
        _q["beloning"]["xp"] = HOOFD_XP[_q["id"]]
    elif _q["soort"] == "rijdier":
        _q["beloning"]["xp"] = RIJDIER_XP
    elif _q["id"] in _FINALES:
        _q["beloning"]["xp"] = ZIJ_FINALE_XP
    elif _q["id"] in _BAAS_ZIJ:
        _q["beloning"]["xp"] = BAAS_ZIJ_XP
    else:
        _q["beloning"]["xp"] = ZIJ_XP

# ---------------------------------------------------------------------------------------------------------------------------
# Secrets: 8 knuffels, 3 treasures, 2 Grauwe brieven (Z7VerhaalPlekken.KNUFFEL / SCHAT) + the side-quest finds (VONDST)
# ---------------------------------------------------------------------------------------------------------------------------
KNUFFELS = {
    "knuffel_1": "Pijpenpluisje", "knuffel_2": "Sluisbolletje", "knuffel_3": "Vonkbeertje", "knuffel_4": "Knabbelkuikentje",
    "knuffel_5": "Zeppelinnetje", "knuffel_6": "Koperkruimel", "knuffel_7": "Zeemeeuwtje", "knuffel_8": "Tandwielteddy",
}
SCHATTEN = {
    "tweelingtorens": ("Bij de Tweelingtorens", "Onder de skybrug tussen de Tweelingtorens staat een koperen kistje. Er zit een briefje "
                       "op: 'Voor wie omhoog durft te kijken én omlaag.'"),
    "taarttoren": ("Bij de Taarttoren", "Aan de voet van de oostelijke Taarttoren, verstopt tussen de taartvormige lagen, staat een kist "
                   "met een strikje van messing."),
    "vuurtoren": ("Bij de Noordvuurtoren", "Achter de vuurtoren van de Noordhaven, waar de zeewind alles overstemt, staat een "
                  "scheepskist. Hij ruikt naar zout en vads."),
}
BRIEVEN = {   # the Grauwe brieven (Verkenningsboek, secret category): id -> (name, [the pages])
    "piepklep": ("Uit het zeppelinwrak", [
        "In de kapotte gondel, tussen de theekopjes, ligt een grauwe envelop met een zegel: een wijzende vinger.",
        "\"Excellentie Wijsneus. Het proefveld is dicht. De zeppelin van de professor 'viel'. Niemand kijkt nu naar de Teslatoren. "
        "Ik heb hem op stil gezet, zoals u wees. Uw Knokkel, F.\"",
        "Eronder, in een keurig, puntig handschrift: \"Uitstekend. Wat niemand hoort, mist niemand. - W.\""]),
    "buispost": ("Van het dakterras", [
        "Op het dakterras boven de Pijpensteeg ligt een grauwe envelop. Hij is nooit door de buispost gegaan.",
        "\"Wijsvinger. De vads van uw stad stroomt goed door de leiding. Meer. Nooit genoeg. Houd ze stil, dan horen ze het niet "
        "wegstromen. Wie lacht, luistert niet.\"",
        "Geen naam. Alleen een kroontje, getekend met een grauwe vinger."]),
}
VONDST_TEKST = {   # the found-message per side-quest find kind (%s/%s)
    "z7_schroot": "Een stukje schroot! (%s/%s)",
    "z7_brieven": "Een verdwaalde brief! (%s/%s)",
    "z7_wrakdelen": "Een onderdeel van de zeppelin! (%s/%s)",
    "z7_hoeden": "Een hoge hoed! (%s/%s)",
    "z7_posters": "Poster eraf! Rrrrits. Zachtjes. (%s/%s)",
    "z7_noten": "Een bladzijde van Mo's liedje! (%s/%s)",
}
WRAKDELEN = {"wrakdelen_1": "de propeller", "wrakdelen_2": "de stuurklep", "wrakdelen_3": "het fluitje", "wrakdelen_4": "de theepot"}
NOTEN = {
    "noten_1": "\"Een stad die zwijgt, die slaapt niet echt. Ze wacht.\"",
    "noten_2": "\"Ze wacht op een rad dat weer gaat draaien, op een tram die weer gaat zweven.\"",
    "noten_3": "\"Op een klok die slaat, een fluit die fluit, een guh die lacht met heel zijn snuit.\"",
    "noten_4": "\"Een stad die lacht, is nooit te stil. Een stad die lacht, doet wat ze wil.\"",
}

# ---------------------------------------------------------------------------------------------------------------------------
# Gids pages (questlog J, tab Gids), tips, scene and other texts
# ---------------------------------------------------------------------------------------------------------------------------
GIDS = {
    "z7_vadswatt": ("Zone 7: Vadswatt", "Ten noorden van het Zijdeland, over de brug over De Vadsstroom, ligt Vadswatt: een stad op vadskracht "
                    "(lv 62-70, de raid lv 70). De stad ligt stil door Het Stiltebevel van Kanselier Wijsneus. Het hoofdverhaal 'De Stille Stad' "
                    "begint bij Brugwachter Klinkhamer aan de ophaalbrug. Rond de stad liggen De Vadshoeves (64-66), De Kopermijn (66-68) en "
                    "Het Proefveld (68-70)."),
    "z7_wijken": ("De wijken van Vadswatt", "Vijf wijkketens laten Vadswatt weer oplichten, in elke volgorde: de Ambachtswijk (Gietmeester Klokje), "
                  "de Havenwijk (Schipper Peddel), de Uitvinderswijk (Professor Piepklep), de Stationswijk (Postmeester Buisje) en het "
                  "platteland (Boer Bougie). Elke keten eindigt met een puzzel; daarna gloeit die wijk half. Na 'Het Hart van de Centrale' "
                  "gloeit alles vol."),
    "z7_rijdieren": ("Vadsfiets, stoomstapper en stoompony", "In Vadswatt krijg je drie rijdieren: de vadsfiets (hoofdstap 'Het Raderstation'), "
                     "de stoomstapper (Monteur Moer bij het Ertsstation) en de stoompony (Boer Bougie, aan het eind van zijn keten). "
                     "Uit De Wijstoren kan soms een tandwielspin vallen."),
    "z7_reizen": ("Reizen in Vadswatt", "Na 'Het Raderstation' rijdt de zweeftram over de daken en kun je snel door de stad reizen. Na "
                  "'Het Stille Bevel' vliegt Luchtschipper Propeller met de zeppelin van de Luchtschiphaven naar De Vadshoeves. "
                  "Kampvuren staan op het Poortplein, de Zuidoever, bij de Hoevepoort, aan de Oostweg en aan de Noordweg."),
    "z7_steden": ("Diensten in Vadswatt", "Op het Centraleplein staan een Kwartiermeester (naar het Knuffelkwartier) en Hoofdingenieur Tandje. "
                  "In de Overdekte Markt vind je een winkel, het veilinghuis en een juwelier; de smid staat op het Gietersplein, de bank "
                  "naast het stadhuis en de stal op het Poortplein. Leermeesters staan bij de gieterij, het Hoedenplein, de bakkerij, de "
                  "Academie en het Bloemenhof."),
    "z7_wijstoren": ("De Wijstoren", "Aan het eind van 'De Stille Stad' sluit Kanselier Wijsneus zich op in De Wijstoren. Het verhaal van "
                     "Vadswatt is dan af. De toren zelf is een raid voor 1 tot 10 spelers: de raid van de stilte."),
}
TIPS = {
    "z7_veilig": ("Veilig!", "Binnen de muur van Vadswatt vallen geen gewone monsters aan. Kampvuren werken als rustpunt."),
    "z7_fluister": ("Iedereen fluistert", "In Vadswatt fluistert iedereen door Het Stiltebevel. Breng de Centrale terug, dan wordt de stad "
                    "vanzelf weer luid."),
}
OVERIG = {
    "vadsrijk.voltooiing.zone.zone7": "Vadswatt",
    "gui.guhs.titels.naam.vr_kenner_van_vadswatt": "Kenner van Vadswatt",
    "gui.guhs.titels.hint.vr_kenner_van_vadswatt": "Verken Vadswatt helemaal (Verkenningsboek, toets B).",
    "gui.guhs.titels.naam.vr_kenner_van_het_continent": "Nerd",
    "gui.guhs.titels.hint.vr_kenner_van_het_continent": "Doe alles in Het Zijdeland, Vadswatt, het niemandsland eromheen en wat daar verborgen ligt (Verkenningsboek, B).",
    "gui.guhs.titels.naam.vr_ridder_van_vadswatt": "Ridder van Vadswatt",
    "gui.guhs.titels.hint.vr_ridder_van_vadswatt": "Speel 'De Stille Stad' uit.",
    # travel
    P + "reis.kies.z7_propeller": "(fluistert) Waarheen? Kies maar rustig hieronder, of bekijk de reiskaart.",
    P + "reis.kies.z7_mastwachter": "Terug naar de stad, of verder? Kies maar.",
    P + "optie.vlieg.vadswatt": "Naar Vadswatt (Poortplein)",
    P + "optie.vlieg.vadswatt.slot": "Naar Vadswatt (nog dicht)",
    P + "reis.slot.vadswatt": "Vadswatt ligt ten noorden van het Zijdeland. De weg gaat open als je het verhaal van het Zijdeland hebt uitgespeeld "
                              "(jij: level %s).",
    P + "reis.slot.vadswatt.kort": "Na het Zijdeland (jij: %s)",
    P + "reiskaart.plek.vadswatt": "Vadswatt",
    P + "reis.naam.vadswatt": "Vadswatt",
    P + "optie.vlieg.z7_hoeves": "Met de zeppelin naar De Vadshoeves",
    P + "optie.vlieg.z7_stad": "Met de zeppelin terug naar de stad",
    "vadsrijk.luchtschip.haven.haven_z7_stad": "Luchtschiphaven Vadswatt",
    "vadsrijk.luchtschip.haven.haven_z7_hoeves": "Zeppelinmast De Vadshoeves",
    "vadsrijk.luchtschip.lijn.z7_hoeves": "Zeppelin: Vadswatt - De Vadshoeves",
    "vadsrijk.luchtschip.slot.z7_hoeves": "De zeppelin naar De Vadshoeves vliegt pas als je 'Het Stille Bevel' hebt uitgespeeld.",
    # areas, bosses (names for the Verkenningsboek; the boss slices own the entity names)
    Z + "baas.stoomwals": "De Ontspoorde Stoomwals",
    Z + "baas.vonkenkoningin": "De Vonkenkoningin",
    Z + "baas.boorkop": "De Ontspoorde Boorkop",
    Z + "baas.grote_demper": "De Grote Demper",
    Z + "baas.wijsneus": "Kanselier Wijsneus",
    Z + "geheim.eerste_guhrad": "Het allereerste Guhrad",
    # finds
    Z + "knuffel.gevonden": "Knuffel gevonden: %s! (%s/%s)",
    Z + "schat.titel": "Schat gevonden!",
    Z + "noot.naam": "Mo's liedje",
    Z + "wrak.gevonden": "Je vindt %s.",
    # spots
    Z + "oven": "De gietoven is koud als een kelder. Er ligt niet één kooltje in. Wel een poetsdoekje.",
    Z + "mengketel": "Je gooit het schroot in de mengketel. Het smelt, bubbelt en wordt goud-oranje. Messing!",
    Z + "sluis": "Ronkie ligt scheef in de sluis, met een dekentje over zijn raderkast. Hij zucht. Of de sluisdeur zucht.",
    Z + "kraan": "Je knutselt aan de havenkraan. Krrrk... krrk. Hij beweegt. Heel zachtjes.",
    Z + "proeftuin": "In de proeftuin knettert het. Kleine vonkjes springen van bloempot naar bloempot.",
    Z + "zeppelinwrak": "De Piepende Pluim ligt op zijn neus in het gras. Zijn ballon hangt als een slappe deken over een spoel.",
    Z + "prototype": "Daar hangt het vliegpak: koperen vleugeltjes, een riempje, een metertje. En in het midden een gat. Een leeg gat. "
                     "Op een kaartje staat: 'Kern: echt Guheinde? (laag 6)'.",
    Z + "windvlieger": "Je trekt aan het touw. De windvlieger schudt zich wakker en stijgt. Zzzzm.",
    Z + "schuur": "In de schuur staat een klein Guhrad, stoffig en stil. Uit de kapotte draden springen vonkjes.",
    Z + "koekjes": "Je zet de trommel neer. Iedereen pakt een koekje en kauwt heel, heel langzaam. Niemand hoort iets. Bijna.",
    Z + "dak": "Je staat op de route van Roetje. Overal schoorstenen, glas en buizen. Niemand hoort je hier giechelen.",
    Z + "noordhaven": "De zeewind waait zo hard dat je niet eens kunt fluisteren. Je praat gewoon. Wat een opluchting.",
    Z + "vadsschip": "Het Vadsschip: raderkasten, schoorstenen en een roze gloed in de ruiten. TOOOOET!",
    Z + "mijn": "De liftkooi van De Kopermijn hangt klaar. Beneden dreunt iets. Boooor. Boooor.",
    Z + "kerker.binnen": "Het Hart van de Centrale. Ketelzalen, tandwielgangen, en diep beneden een kern onder een grauwe deken.",
    Z + "kerker.fallback": "Diep in de Centrale vind je de kern, met een dempdeken eroverheen. Je trekt. Hij is zwaar en stil. Je trekt nog een "
                           "keer. Hij glijdt eraf. De kern gloeit roze.",
    Z + "brug.fallback": "Krrrk... KLANG! De Koperen Ophaalbrug zakt. Achter de muur ligt Vadswatt: grijs, stil, met een reuzenrad dat niet draait.",
    Z + "tram.fallback": "Je stapt in de cabine. Hij schokt, zoemt en zweeft over de daken. Je ziet de hele stad: grijs, stil, en de Centrale "
                         "in het midden.",
    Z + "puzzel.fallback": "(De puzzel van deze wijk is er in deze versie nog niet: de kleppen draaien voor nu vanzelf.)",
    Z + "zeppelin.vlieg": "De zeppelin zweeft fluisterend over de daken, over de muur, naar de akkers van De Vadshoeves.",
    Z + "zeppelin.terug": "De zeppelin draait zachtjes bij en zweeft terug naar de Luchtschiphaven.",
    Z + "zeppelin.dicht": "(fluistert) De zeppelin naar De Vadshoeves vliegt pas als je weet wat er met de stad aan de hand is. Speel eerst 'Het Stille Bevel'.",
    Z + "fluisterpoot.weg": "Op de bank op het Hoedenplein liggen alleen nog twee enorme oorwarmers en een staarthoedje met een kroontje. Fluisterpoot is weg.",
    Z + "fluisterpoot.weg.naam": "Een lege bank",
    Z + "toren.dicht": "De deur van De Wijstoren zit dicht. Hij gaat alleen open voor een groep: de raid van de stilte (1 tot 10 spelers).",
    Z + "luid.wacht": "Wat een herrie! Heerlijk!",
    # the end of the story, the epilogue after the raid, rewards that wait for their slice
    Z + "zone7.klaar.titel": "Ridder van Vadswatt",
    Z + "zone7.klaar.onder": "De stad lacht weer",
    Z + "zone7.klaar": "Het verhaal van Vadswatt is af! Het Guhrad draait, de tram zweeft, de klok slaat. Boven in De Wijstoren zit Kanselier "
                       "Wijsneus nog: dat is de raid, voor 1 tot 10 spelers.",
    Z + "epiloog.0": "Uit alle toeters van De Wijstoren klinkt een liedje. Eerst zacht, dan luider. Een stoomorgel, een trommel, een fluit, een ketel.",
    Z + "epiloog.1": "Muzikant Mo speelt zijn liedje voor de hele stad. 'Een stad die lacht, is nooit te stil.' Heel Vadswatt zingt mee. Vals. Prachtig.",
    Z + "aankomst.zijdeland": "Ver in het noorden, achter de brug over De Vadsstroom, glimt een stad van koper. Grijs en stil. Daar is iets mis.",
}
# Scene texts (Z7Verhaal.SCENES): id -> (title, subtitle, [lines])
SCENES = {
    "brug": ("Vadswatt", "Het Vadswattse Land", [
        "Brugwachter Klinkhamer draait aan een wiel. Heel zachtjes. De tandwielen van de ophaalbrug beginnen te draaien.",
        "De koperen brug zakt over het kanaal. Geen KLANG. Alleen een zacht tik. Als een zucht.",
        "Achter de muur: schoorstenen, torens, een glazen koepel en een reusachtig rad dat niet draait. Alles grijs. Alles stil."]),
    "bevel": ("Het Stiltebevel", "van Kanselier Wijsneus", [
        "De poster is zo groot als een huis. Bovenaan een wijzende vinger, grauw en lang.",
        "\"STIL IS SNEL. Rennen: verboden. Fluiten: verboden. Lachen: alleen op aanvraag, in drievoud, zonder geluid.\"",
        "\"Wie stil is, werkt. Wie werkt, is snel. Wie snel is, is nuttig. Getekend: Kanselier Wijsneus, Wijsvinger van de Keizer.\"",
        "Onderaan, in heel kleine letters: \"P.S. Het Guhrad ook.\""]),
    "tram": ("Het Raderstation", "de eerste rit", []),
    "kerker": ("Het Hart van de Centrale", "de dempdeken", []),
    "leiding": ("De Vadsleiding", "naar Nooitgenoeg", [
        "Tandje staat op het plein met een rol tekeningen. Zijn handen trillen.",
        "\"Onder de dempdeken zat een leiding. Een grauwe buis. Recht uit de kern, door de grond, naar het noordoosten.\"",
        "\"Wijsneus heeft de laatste vads van onze kern afgetapt. Weken lang. Daarom moest de stad stil zijn.\"",
        "\"Wie lacht, luistert niet. Maar wie stil is, hoort het ook niet wegstromen. Slim. Gemeen slim.\"",
        "\"Die leiding gaat naar Nooitgenoeg. Naar de Keizer.\" Tandje kijkt omhoog naar de Wijstoren. Daarin brandt één grauw lampje."]),
    "ontwaken": ("De Grote Vadscentrale", "wordt wakker", [
        "Diep in de Centrale bromt iets. Het reuzen-Guhrad kraakt, schudt, en draait. Langzaam. Dan sneller.",
        "Rap en Ren rennen! Roze stoom spuit uit alle schoorstenen. Een golf van licht rolt door de stad, ring voor ring.",
        "En ergens op het plein begint Tandje te lachen. Eerst zacht. Dan HARD."]),
    "verzegeld": ("De Wijstoren", "Kanselier Wijsneus", [
        "Heel Vadswatt staat voor De Wijstoren. Mo speelt. Hoogehoed zwaait met zijn hoed. Iedereen praat. Hardop.",
        "Boven op het Wijsplatform verschijnt een lange, magere guh met een monocle. Hij steekt een grauwe vinger uit.",
        "\"Wat een... herrie.\" Hij wijst naar de deur van zijn toren. De deur wordt grijs. Stil. Dicht.",
        "Naast hem staat Fluisterpoot. Zijn oorwarmers zijn af. Op zijn staart: een kroontje. Een Knokkel.",
        "\"Wie mij wil spreken, komt maar met velen. Ik luister niet naar één.\" En hij verdwijnt naar binnen."]),
    "omroep": ("De Keizer", "spreekt", [
        "Dan kraken de omroeptoeters van De Wijstoren. Allemaal tegelijk. Het plein valt stil. Echt stil.",
        "Een stem. Diep en droog, als een kast die al honderd jaar dicht zit. Hij spreekt voor het eerst hardop.",
        "\"Vadswatt. Ik. Hoor. Jullie.\"",
        "\"Lach maar. Lach zo hard als je kunt. Ik heb genoeg vads. Bijna. Nooit genoeg. Bijna.\"",
        "De toeters vallen stil. Ergens ver in het noordoosten draait iets langzaam om. Naar het zuiden. Naar jou."]),
    "wijsneus": ("Opgevrolijkt!", "Kanselier Wijsneus", [
        "Wijsneus zit op de vloer van zijn Wijsplatform. Zijn monocle is weg. Zijn vinger trilt.",
        "\"Het was... zo lekker stil. Alles werkte. Niemand lachte. Ik dacht dat dat goed was.\"",
        "Je geeft hem een knuffel. Hij verstijft. Dan kijkt hij om zich heen, naar de gloeiende stad.",
        "Onder hem klinkt muziek. Mo. Door zijn eigen toeters. Wijsneus' voet tikt mee. Hij schrikt ervan.",
        "\"Wat... is dat? Het is luid. Het is... niet nuttig. En toch...\" Hij glimlacht. Heel klein. Voor het eerst."]),
    "zeppelin": ("De Vadshoeves", "met de zeppelin", []),
}

EN = {}   # (en_us gets the same Dutch: the English pass comes at the end, all at once)


# ---------------------------------------------------------------------------------------------------------------------------
# building
# ---------------------------------------------------------------------------------------------------------------------------
def _java_ids():
    """NPC / poi / find ids from the generated block of Z7VerhaalPlekken.java (tools/vadsrijk/zone7/verhaalplek7.py)."""
    with open(os.path.join(JAVA, "Z7VerhaalPlekken.java"), encoding="utf-8") as f:
        src = f.read()
    sleutels = re.findall(r'Map\.entry\("([a-z]+):([a-z_0-9:]+)"', src)
    npc = {v for k, v in sleutels if k == "npc"}
    poi = {v for k, v in sleutels if k == "poi"}
    vondst = {}
    for k, v in sleutels:
        if k == "vondst":
            soort, _, nr = v.rpartition(":")
            vondst.setdefault(soort, []).append(nr)
    knuffel = {v for k, v in sleutels if k == "knuffel"}
    schat = {v for k, v in sleutels if k == "schat"}
    return npc, poi, vondst, knuffel, schat


def teksten():
    t = dict(OVERIG)
    npc_ids, poi_ids, vondst_ids, knuffel_ids, schat_ids = _java_ids()
    for id, (naam, regels, waar) in NPCS.items():
        assert len(regels) == 3, id
        t[P + "naam." + id] = naam
        t[P + "plek.npc." + id] = waar
        for i, r in enumerate(regels, 1):
            t[P + f"praat.{id}.{i}"] = r
    assert set(NPCS) == npc_ids, f"NPC ids differ from Z7VerhaalPlekken: {set(NPCS) ^ npc_ids}"
    for id, x in LUID.items():
        assert id in NPCS, id
        t[Z + "luid." + id] = x
    for i, x in enumerate(LUID_ALGEMEEN):
        t[Z + f"luid.algemeen.{i}"] = x
    for id, x in PLEK_POI.items():
        t[P + "plek.poi." + id] = x
    assert set(PLEK_POI) == poi_ids, f"POI ids differ from Z7VerhaalPlekken: {set(PLEK_POI) ^ poi_ids}"
    for id, x in PLEK_GEBIED.items():
        t[P + "plek.gebied." + id] = x
    for id, x in PLEK_KAMPVUUR.items():
        t[P + "plek.kampvuur." + id] = x
    for id, naam in UITKIJKEN.items():
        t["vadsrijk.wereld.uitkijk." + id] = naam
    for id, (naam, _tex) in QUEST_ITEMS.items():
        t[f"item.guhs.vr_z7_npc_{id}"] = naam
    for q in QUESTS:
        s = P + "q." + q["id"]
        t[s + ".titel"] = q["titel"]
        t[s + ".tekst"] = q["tekst"]
        t[s + ".bezig"] = q["bezig"]
        for i, d in enumerate(q["doelen"]):
            t[s + f".doel.{i}"] = d["tekst"]
        for i, (_w, x) in enumerate(q["aanbod"]):
            t[s + f".aanbod.{i}"] = x
        for i, (_w, x) in enumerate(q["klaar"]):
            t[s + f".klaar.{i}"] = x
        for npc, regels in q["praat"].items():
            for i, (_w, x) in enumerate(regels):
                t[s + f".praat.{npc}.{i}"] = x
    for id, (titel, onder, regels) in SCENES.items():
        t[Z + f"scene.{id}.titel"] = titel
        t[Z + f"scene.{id}.onder"] = onder
        for i, r in enumerate(regels):
            t[Z + f"scene.{id}.{i}"] = r
    assert set(KNUFFELS) == knuffel_ids, "knuffel ids differ from Z7VerhaalPlekken"
    for id, naam in KNUFFELS.items():
        t[Z + "knuffel." + id] = naam
    assert set(SCHATTEN) == schat_ids, "treasure ids differ from Z7VerhaalPlekken"
    for id, (naam, tekst) in SCHATTEN.items():
        t[Z + "schat." + id] = tekst
        t[Z + "schat.naam." + id] = naam
    for id, (naam, paginas) in BRIEVEN.items():
        t[Z + "brief.naam." + id] = naam
        for i, x in enumerate(paginas):
            t[Z + f"brief.{id}.{i}"] = x
    t[Z + "brief.naam"] = "Een grauwe brief"
    assert set(VONDST_TEKST) == set(vondst_ids), f"find kinds differ from Z7VerhaalPlekken: {set(VONDST_TEKST) ^ set(vondst_ids)}"
    for id, tekst in VONDST_TEKST.items():
        t[Z + "vondst." + id] = tekst
    for id, x in WRAKDELEN.items():
        t[Z + "wrak." + id] = x
    for id, x in NOTEN.items():
        t[Z + "noot." + id] = x
    for id, (titel, tekst) in TIPS.items():
        t[P + "tip." + id] = tekst
        t[P + "tip." + id + ".titel"] = titel
    for id, (titel, tekst) in GIDS.items():
        t[P + "gids." + id + ".titel"] = titel
        t[P + "gids." + id + ".tekst"] = tekst
    for k, v in t.items():
        assert "%" not in v.replace("%s", ""), f"stray % in {k}"
    return t


_PLEK_SOORTEN = ("npc:", "poi:", "gebied:")


def quests_json():
    npc_ids, poi_ids, vondst_ids, _k, _s = _java_ids()
    andere = {"z6_bron"}
    alle_npc = npc_ids | andere
    ids = [q["id"] for q in QUESTS]
    assert len(ids) == len(set(ids)), "duplicate quest id"
    assert all(i.startswith("z7_") for i in ids), "zone-7 quest ids start with z7_"
    uit = []
    for q in QUESTS:
        for wie in (q["gever"], q["inleveren"]):
            assert wie in alle_npc, f"{q['id']}: unknown NPC {wie}"
        for na in q["na"]:
            assert na in ids or not na.startswith("z7_"), f"{q['id']}: unknown previous quest {na}"
        for d in q["doelen"]:
            assert d["plek"].startswith(_PLEK_SOORTEN), f"{q['id']}: objective without a plek: {d['tekst']}"
            soort, _, x = d["plek"].partition(":")
            assert x in {"npc": alle_npc, "poi": poi_ids, "gebied": set(PLEK_GEBIED)}[soort], f"{q['id']}: unknown plek {d['plek']}"
            if d["doel"].startswith("poi:"):
                assert d["doel"][4:] in poi_ids, f"{q['id']}: unknown poi {d['doel']}"
            if d["soort"] == "praat":
                assert d["doel"] in alle_npc, f"{q['id']}: unknown NPC {d['doel']}"
            if d["doel"].startswith("teller:"):
                assert d["doel"][7:] in VONDST_TEKST, f"{q['id']}: unknown find kind {d['doel']}"
                assert d["n"] <= len(vondst_ids[d["doel"][7:]]), f"{q['id']}: more finds asked than placed"
            if d["soort"] == "verzamel":
                assert d["doel"].startswith("guhs:vr_z7_npc_") and d["doel"][15:] in QUEST_ITEMS, f"{q['id']}: unknown item {d['doel']}"
        for groep in (q["aanbod"], q["klaar"], *q["praat"].values()):
            for wie, _x in groep:
                assert wie in ("npc", "jij", "verteller") or wie in alle_npc, f"{q['id']}: unknown speaker {wie}"
        for i, _n in q["start_items"] + q["beloning"]["items"]:
            assert i.startswith("guhs:vr_z7_npc_") and i[15:] in QUEST_ITEMS, f"{q['id']}: unknown item {i}"
        o = dict(id=q["id"], soort=q["soort"], gever=q["gever"], inleveren=q["inleveren"], lv=q["lv"], na=q["na"],
                 doelen=[dict(soort=d["soort"], doel=d["doel"], n=d["n"], bron=d["bron"], kans=d["kans"], plek=d["plek"])
                         for d in q["doelen"]],
                 beloning=q["beloning"], aanbod=[w for w, _x in q["aanbod"]], klaar=[w for w, _x in q["klaar"]],
                 praat={npc: [w for w, _x in r] for npc, r in q["praat"].items()}, actie_aanname=q["actie_aanname"],
                 actie_klaar=q["actie_klaar"], start_items=q["start_items"], auto=q["auto"])
        uit.append(o)
    hoofd = [q for q in QUESTS if q["soort"] == "hoofd"]
    assert [q["id"] for q in hoofd] == HQ, "main quests in story order"
    assert [q["lv"] for q in hoofd] == [62, 64, 65, 67, 69], "main line levels (VASTELAND_REVAMP ronde 7)"
    return {"_": "generated by tools/features/vadsrijk_u_z7verhaal.py; do not edit", "quests": uit}


def advancements():
    namen = ([f"vr_{q['id']}" for q in QUESTS] + ["vr_z7_knuffels_alle", "vr_z7_uitkijken_alle", "vr_z7_wijsneus"]
             + [f"vr_z7_schat_{s}" for s in SCHATTEN] + [f"vr_z7_brief_{b}" for b in BRIEVEN])
    return {f"advancement/quest/{n}.json": {"criteria": {"done": {"trigger": "minecraft:impossible"}}} for n in namen}


def _assets(w, a):
    for id, (_naam, tex) in QUEST_ITEMS.items():
        w(os.path.join(a, "items", f"vr_z7_npc_{id}.json"), {"model": {"type": "minecraft:model", "model": f"guhs:item/vr_z7_npc_{id}"}})
        w(os.path.join(a, "models", "item", f"vr_z7_npc_{id}.json"), {"parent": "minecraft:item/generated", "textures": {"layer0": tex}})


def build(h):
    h.w(f"{h.D}/vadsrijk/npc/quests_z7.json", quests_json())
    for pad, obj in advancements().items():
        h.w(f"{h.D}/{pad}", obj)
    _assets(h.w, h.A)
    for k, nl in teksten().items():
        h.lang(k, EN.get(k, nl), nl)


# ---------------------------------------------------------------------------------------------------------------------------
# standalone
# ---------------------------------------------------------------------------------------------------------------------------
def _schrijf(pad, obj):
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    with open(pad, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")


_EIGEN_IDS = set(NPCS) | {q["id"] for q in QUESTS} | set(PLEK_POI) | set(PLEK_GEBIED) | set(PLEK_KAMPVUUR) | set(GIDS) | set(TIPS)


def _mijn_sleutel(k):
    """The lang keys this generator owns (so a standalone run can drop the ones it no longer writes)."""
    if k.startswith(Z) or k.startswith("item.guhs.vr_z7_npc_") or (k.startswith("vadsrijk.wereld.uitkijk.z7_") and not k.startswith("vadsrijk.wereld.uitkijk.z7_nl_")):
        return True
    if not k.startswith(P):
        return False
    m = re.search(r'\.((?:z7|kk_poort|bond_bord)_[a-z0-9_]+?)(?:\.|$)', k)
    # (only OUR ids: the ambacht slice's craft steps z7_hq02a/b and other slices' z7_ keys are never touched)
    return m is not None and m[1] in _EIGEN_IDS


def _direct():
    a = os.path.join("src", "main", "resources")
    d = os.path.join(a, "data", "guhs")
    _schrijf(os.path.join(d, "vadsrijk", "npc", "quests_z7.json"), quests_json())
    for pad, obj in advancements().items():
        _schrijf(os.path.join(d, *pad.split("/")), obj)
    _assets(_schrijf, os.path.join(a, "assets", "guhs"))
    t = teksten()
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(a, "assets", "guhs", "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            data = json.load(f)
        for k in [k for k in data if _mijn_sleutel(k) and k not in t]:
            del data[k]
        for k, v in t.items():
            if k in data and not _mijn_sleutel(k) and data[k] != v:
                continue   # (never overwrite another slice's existing text)
            data[k] = EN.get(k, v) if taal == "en_us" else v
        _schrijf(p, data)
    print(f"vadsrijk_u_z7verhaal: {len(QUESTS)} quests ({sum(q['soort'] == 'hoofd' for q in QUESTS)} main, "
          f"{sum(q['soort'] == 'zij' for q in QUESTS)} side), {len(NPCS)} NPCs, {len(t)} texts")


if __name__ == "__main__":
    _direct()
