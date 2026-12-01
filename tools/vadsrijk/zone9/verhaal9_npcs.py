"""Zone 9 Het Opengeslagen Boek, slice verhaal: the people (VERHAAL9 11): id -> (name, 3 idle lines, WHERE), and their lines for after the
closing line of their tale (NA: tale key, "alle" = all thirteen -> npc -> lines). Read by tools/features/vadsrijk_z9verhaal.py.
Rules (checked there): nobody says who cut the closing lines off (only the letters and z9_gu2_geven), nobody says the word under the
dog-ear, no long dashes.
"""

_LEG = "in De Boekenlegger, aan het rode lint in het zuiden van het boek"
_TOR = "bij De Toren met de Vlecht, linksboven op de linkerbladzijde"
_DOO = "in het slot achter de doornhaag"
_BIG = "bij de drie huizen, midden op de linkerbladzijde"
_GUH = "in het boomkamp onderaan de linkerbladzijde"
_BAL = "bij de reuzenpompoen, rechtsboven op de rechterbladzijde"
_OMA = "bij het omahuisje, links op de linkerbladzijde"
_BLU = "bij Het Zevengeveltje, links bovenaan op de linkerbladzijde"
_KIK = "bij de reuzenkikkerkop, rechtsonder op de rechterbladzijde"
_LEL = "bij de eierschelp in de vouw van het boek"
_KAS = "bij De Kledingkast, midden op de rechterbladzijde"
_ALI = "in Guhland, rechts op de rechterbladzijde"
_LAA = "bij het Laarzenkasteel, bovenaan de rechterbladzijde"
_KLO = "bij De Klos, onder het midden van de rechterbladzijde"

NPCS = {
    # ===== De Boekenlegger ======================================================================================================
    "z9_kantlijn": ("Bladzijdewachter Kantlijn", [
        "Niet op de letters lopen. Nou ja, iedereen loopt op de letters. Maar niet stampen.",
        "Ik woon in de kantlijn. Rustig, veel licht, af en toe een uitroepteken.",
        "Ik bewaak de bladzijde. Niemand mag hem omslaan. Zeker ik niet. Ik ben zo nieuwsgierig."], "bij de lezenaar " + _LEG),
    "z9_voetnoot": ("Postguh Voetnoot", [
        "Post!(1)", "(1) Voor iemand anders.", "Ik bezorg alles.(2) (2) Als ik het kan lezen. Het is nogal klein."], "in de post " + _LEG),
    "z9_zetfout": ("Drukker Zetfout", [
        "Te koop: een zwaard, een schild en een helm. Er staat 'zwaar', 'schuld' en 'hemel'. Het is wel hetzelfde.",
        "Ik maak nooit fuoten.",
        "Gisteren drukte ik een uitnodiging voor een 'feets'. Iedereen kwam op de fiets. Het was een goed feets."], "in de open winkel " + _LEG),
    "z9_garen": ("Boekbinder Garen", [
        "Ik heb dit boek gebonden. Het was een lange dag.",
        "Er zit één steek los. Ik zeg niet welke.",
        "Een goede rug is recht, stevig en een beetje warm. Dat geldt voor boeken, en voor oma's."], "bij de werkbank " + _LEG),
    "z9_leeslamp": ("Waardin Leeslamp", [
        "Nog één hoofdstuk, zeggen ze allemaal. En dan is het ochtend.",
        "De bedden zijn boven. Voorlezen mag tot tien uur. Daarna alleen fluisterend.",
        "Het licht blijft hier altijd aan. Anders weet je niet waar je gebleven was."], "achter de toog van de herberg " + _LEG),
    "z9_kolom": ("Kwartiermeester Kolom", [
        "Naar het Knuffelkwartier? Sla hier de hoek om.",
        "Ik sta de hele dag recht. Een kolom die leunt, is een alinea.",
        "Iedereen heeft hier een eigen regel. Sommigen een halve. Met een komma als buurman."], "aan zijn tafel " + _LEG),
    "z9_hoofdletter": ("Bankier Hoofdletter", [
        "Uw Geld Is Veilig. Ik Schrijf Het Altijd Groot.",
        "Een Kleine Letter? In Mijn Bank? Die Mag Wachten Op De Mat.",
        "De Kluis Is Van Boekruggen. Wie Inbreekt, Moet Eerst Alles Lezen."], "in de bank " + _LEG),
    # ===== 1 the tower ==========================================================================================================
    "z9_vlechtje": ("Vlechtje", [
        "Kom je me redden? Dan graag na de thee.",
        "Shampoo? Vier emmers. En een tuinslang.",
        "Vanaf hier zie je rode bomen, linksonder. Er komt nooit iemand uit. Ik hoor ze wel snurken."], "op het balkon van de torenkamer, " + _TOR),
    "z9_optijd": ("Prins Op-Tijd", [
        "Ik kom eraan! Ik ben er! Ben ik er al?",
        "Mijn witte paard is grijs geworden van het wachten.",
        "Ik moest honderd jaar geleden ergens een prinses wakker kussen. Iets met rozen. Is dat nog bezig?"], "op zijn bankje, " + _TOR),
    "z9_huurder": ("De Huurder", [
        "Uitzicht, zon, en elke ochtend borstelt iemand mijn dak.",
        "De mus is mijn onderbuurvrouw. Ze zingt. Ik klop op de vloer. Dat is haar.",
        "Nummer zeventien. Als je bij achttien bent, ben je te ver. En duizelig."], "op tree zeventien van de vlecht, " + _TOR),
    # ===== 2 Doornguhsje (hidden) ================================================================================================
    "z9_geeuw": ("Kamerheer Geeuw", [
        "...u wordt... aangekondigd... zo... *snurk*",
        "...ik slaap staand... dan ben ik sneller klaar met opstaan...",
        "...neemt u plaats... ergens zachts... *snurk*"], "in de doornhaag, linksonder op de linkerbladzijde"),
    "z9_wekker": ("De Wekker", [
        "Tik. Tak. Niemand zegt ooit dank je.",
        "Ik heb ook slaap. Maar ja. Plichtsgevoel.",
        "Ik loop drie seconden achter. Dat is mijn vakantie."], "op het nachtkastje in de torenkamer " + _DOO),
    "z9_doornguhsje": ("Doornguhsje", [
        "...nog vijf minuutjes...", "...doe het licht uit... van buiten...", "...zeg tegen de haan... dat ik bel..."], "in haar bed in de torenkamer " + _DOO),
    # ===== 3 the three bigguhs ===================================================================================================
    "z9_wafel": ("Bigguh Wafel", [
        "Regen? Ik ruik regen. Help, ik ruik naar ontbijt!",
        "Mijn huis heeft honderd ruitjes. In elk ruitje past precies één druppel stroop.",
        "Licht wonen, noem ik dat. Vannacht woonde ik even in de boom."], "voor het wafelhuis, " + _BIG),
    "z9_peperkoek": ("Bigguh Peperkoek", [
        "Ik was vannacht een muur dunner.",
        "Het behang is van glazuur. Ik heb drie kamers en twee tanden.",
        "Als het vriest, kraakt mijn huis. Als ik slaap, kraak ik terug."], "voor het peperkoekhuis, " + _BIG),
    "z9_kaas": ("Bigguh Kaas", [
        "Het trekt hier. Dat zijn de gaten.",
        "Ik laat mijn huis rijpen. Over tien jaar heb ik een villa. Je ruikt het dan wel.",
        "Muizen? Ja. Onderhuurders. Ze betalen in stilte."], "voor het kaashuis, " + _BIG),
    "z9_wolf": ("De Wolf met sjaal", [
        "Snif. Ik heb alleen uw dak opgegeten. En de bank. En de krant.",
        "Op zaterdag blaas ik de was. Ik heb een agenda.",
        "Boos? Nee. Verkouden. Het lijkt op elkaar van een afstand."], "in het vierde huis, " + _BIG),
    # ===== 4 Guhbin Hood =========================================================================================================
    "z9_guhbin": ("Guhbin Hood", [
        "Je geld of... een koekje? Neem een koekje. Alsjeblieft.",
        "Ik ben vogelvrij. Er zit er één op mijn hoed.",
        "Dat slot met die rozen? Daar steel ik niet. Ik was er één keer. Ik werd wakker met een dekentje om."], _GUH),
    "z9_kleinejan": ("Kleine Jan", [
        "Ik pas in elke boom. Eén keer.",
        "Deze stok is een boom. Hij weet het nog niet.",
        "Ik sta op wacht. Ik zie alles aankomen. Het duurt alleen lang voor het bij mijn voeten is."], _GUH),
    "z9_tukje": ("Broeder Tukje", [
        "...zzz... zalig zijn de... zzz... slapers...",
        "...zzz... niet van de berg eten... eerst bidden... zzz... amen... eet smakelijk...",
        "...zzz... er ligt iets op mijn hoofd... laat maar liggen... zzz"], "onder de appelboom " + _GUH),
    # ===== 5 Guhcinderella =======================================================================================================
    "z9_guhcinderella": ("Guhcinderella", [
        "Mijn jurk is van een gordijn. Als de zon schijnt, ga ik vanzelf open.",
        "Het is vijf voor twaalf. Het was gisteren ook vijf voor twaalf.",
        "Dansen is lopen zonder ergens te komen. Ik loop al drie jaar."], "op de dansvloer in de pompoen, " + _BAL),
    "z9_schoenlepel": ("Prins Schoenlepel", [
        "Mag ik uw voet? Hij krijgt hem terug.",
        "Nummer honderdtwee was een tafelpoot. Het paste.",
        "Ik ken iedereen hier van onderen. Gezichten zeggen me niets."], "op het bordes van de pompoen, " + _BAL),
    "z9_poef": ("Toverpeettante Poef", [
        "Wens maar! POEF! ...Pompoen. Maar wel een mooie.",
        "Mijn stok is een soeplepel. Dat was ook een ongelukje.",
        "Vroeger toverde ik ook weleens een courgette. Dat waren wilde jaren."], "naast de pompoen, " + _BAL),
    "z9_truffel": ("Truffel en Fluffel", [
        "\"Wij zijn boos.\" \"Maar we zitten lekker.\"",
        "\"Duw niet.\" \"Jij duwt.\"",
        "\"Wij zijn de stiefzusjes.\" \"Van wie?\" \"Dat stond op de vorige bladzijde.\""], "in het muiltje in de pompoen, " + _BAL),
    # ===== 6 Roodguhpje ==========================================================================================================
    "z9_roodguhpje": ("Roodguhpje", [
        "Ik heb een mandje met taart. Ik héb een mandje.",
        "Praat nooit met vreemde wolven. Deze kennen we.",
        "Mijn kap is rood, dan zie je de jam niet."], "op het bospad " + _OMA),
    "z9_wolfbed": ("De Wolf in bed", [
        "Ik ben de neef van. Ik blaas niet. Ik hoest.",
        "Nog een kussen graag. En die van u.",
        "Niet schudden aan het bed. Ik heb net een warm plekje gemaakt. Het is zo groot als ik."], "in het bed van het omahuisje, " + _OMA),
    "z9_stamppot": ("Oma Stamppot", [
        "Opeten of opwarmen, dat is de vraag.",
        "Hij heet Wout. Niemand vroeg het ooit.",
        "Wie mager is, heeft nog plek. Schuif aan."], "in de soeptuin, " + _OMA),
    "z9_kiek": ("Jager Kiek", [
        "Niet bewegen! KLIK. Je bewoog. Mooi, dat zie je.",
        "Vandaag al drie hazen geschoten. Alle drie wilden ze een afdruk.",
        "Zeg eens kaas. Nee, niet weglopen. Zéggen."], "op het erf, " + _OMA),
    # ===== 7 Sneeuwguhtje ========================================================================================================
    "z9_sneeuwguhtje": ("Sneeuwguhtje", [
        "Ik ben alleen wit van de kou.",
        "Zeven bedjes. Ik slaap in de wasmand.",
        "Ze zijn heel lief. Vochtig, maar lief."], "aan de vijver, " + _BLU),
    "z9_nat": ("Blub Nat", ["Nat.", "Nog steeds nat.", "Ik ben de oudste. Ik was er bij de eerste druppel."], "op zijn drijvende bedje, " + _BLU),
    "z9_natter": ("Blub Natter", ["Natter.", "Dan hij, bedoel ik. Nat.", "Het is geen wedstrijd. Maar ik win wel."], "op zijn drijvende bedje, " + _BLU),
    "z9_natst": ("Blub Natst", ["Wacht maar.", "Niet afdrogen! Dan ben ik niets!", "Boven mij is alleen de zee."], "op zijn drijvende bedje, " + _BLU),
    "z9_plons": ("Blub Plons", ["*plons*", "*plons plons*", "*plons?*"], "op zijn drijvende bedje, " + _BLU),
    "z9_spetter": ("Blub Spetter", ["Sorry! Sorry! Sorry!", "Dat was ik! En dat ook! Sorry!", "Ik zwaaide alleen maar! Sorry!"], "op zijn drijvende bedje, " + _BLU),
    "z9_drup": ("Blub Drup", [
        "Het is weer zover.", "Laat maar. Hij regent zo weer.", "Mijn wolkje houdt van mij. Dat is het probleem."], "op zijn drijvende bedje, " + _BLU),
    "z9_handdoek": ("Blub Handdoek", [
        "Blijf van me af.",
        "Ik heb nooit water aangeraakt. Ik ben allergisch voor mijn eigen naam... nee, voor die van hen.",
        "Mijn bedje drijft. Ik slaap met één oog op de rand."], "op zijn drijvende bedje, " + _BLU),
    "z9_spiegel": ("De Te Eerlijke Spiegel", [
        "U heeft vandaag uw best gedaan. Het is gezien.",
        "Mijn lijst is van goud. Mijn mening ook: zwaar.",
        "U kijkt alsof u iets aardigs wilt horen. Ik zoek nog even."], "op het eilandje in de vijver, " + _BLU),
    "z9_kijkmij": ("Koningin Kijk-Mij", [
        "Kijk! Nee, niet daar. Hier. HIER.",
        "Ik heb een zijkant, een voorkant en een mooie kant. Dat zijn er drie. Van dezelfde.",
        "Draai je eens om. Zo. Nu kijk je naar mij."], "bij het poortje, " + _BLU),
    # ===== 8 the Kikkerblub ======================================================================================================
    "z9_kikkerblub": ("De Kikkerblub", [
        "Een kus is een prins. Dat is wiskunde.",
        "Ik kwaak in het Frans. Luister: kwaak.",
        "Vierhonderdtwaalf keer mis is ook een soort raak."], "op zijn troon, " + _KIK),
    "z9_stuiter": ("Prinses Stuiter", [
        "Boing! Zeg het kort! Boing! Ik ben zo weer boven!",
        "Boing! Stilstaan is vallen! Boing! Maar dan heel langzaam!",
        "Boing! Ik heb je kruin gezien! Boing! Mooie kruin!"], "op de oever, " + _KIK),
    "z9_hein": ("IJzeren Hein", [
        "Mijn hart zit in een doosje. Met gaatjes.",
        "Trouw is zwaar. Vier kilo, zonder de moeren.",
        "Mijn hart zwelt als iemand zijn best doet. Doet u alstublieft niet te veel uw best."], "op de trap in de bek, " + _KIK),
    # ===== 9 Het Lelijke Guhje ===================================================================================================
    "z9_lelijk": ("Het Lelijke Guhje", [
        "Ben ik in de weg? Ik kan ook ergens anders zijn.",
        "Ik heb een snavel van karton gemaakt. Dan val ik minder op. Hij valt er steeds af.",
        "Ik oefen op kwaken. Het klinkt als zingen. Sorry."], "naast het koor, " + _LEL),
    "z9_kwaak": ("Moeder Kwaak", [
        "Kwak, niet duwen. Kwek, niet bijten. En hij, kom eens hier.",
        "Vijf eieren gelegd. Vier van mij en een verrassing.",
        "Wie hier valt, valt zacht. Alles is van dons. Ook ik."], _LEL),
    "z9_koor": ("Het Eendjeskoor", [
        "\"Kwaaa-aa!\" \"Kwaaa!\" \"...mag ik solo?\"",
        "\"Wij zingen in vier stemmen.\" \"Ik hoor er drie.\" \"Ik ook.\" \"Ik niet.\"",
        "\"Doe re mi kwaak.\" \"Het is fa.\" \"Het is altijd kwaak.\""], "op de treden aan de vijver, " + _LEL),
    "z9_reiger": ("De Oude Reiger", [
        "Eén, twee, en... wie was er weer drie?",
        "Ik sta op één been. Het andere heeft pauze. Om zeven uur ruilen ze.",
        "Ik zie niet zo goed meer. Maar ik dirigeer op gehoor. En dat is ook al minder."], "op de dirigentenplank, " + _LEL),
    # ===== 10 the Guheizer =======================================================================================================
    "z9_guheizer": ("De Guheizer", [
        "Is dit te veel? Ik voel me zo aangekleed.",
        "Dit draag ik alleen op gewone dagen. Voor feesten heb ik iets nóg lichters.",
        "De garderobe is vol. Ik zie het. Jij ziet het toch ook?"], "voor zijn troon in De Kledingkast, " + _KAS),
    "z9_sleep": ("Page Sleep", [
        "\"Ik heb hem.\" \"Nee, ik.\" \"Waar is hij dan?\" \"Niet.\"",
        "Ik draag de voorkant van de achterkant.",
        "Wie niets laat vallen, heeft ook niets in zijn handen. Dat leerde ik hier."], "bij de loper, " + _KAS),
    "z9_slip": ("Page Slip", [
        "Het is mooi glas. Er zit alleen geen glas in.",
        "Ik draag de achterkant. Denk ik. Sleep loopt voorop, dus het klopt.",
        "Ik heb gisteren per ongeluk op de jas gestaan. Niemand merkte het. Ik ook niet."], "bij de loper, " + _KAS),
    "z9_niks": ("Niks", [
        "Passen? U past er altijd in.",
        "Wij doen alles met de hand. Kijk: niks in de hand.",
        "Deze hanger is leeg. Die daar is uitverkocht."], "achter de toonbank van de Onzichtbare Kledingwinkel, " + _KAS),
    "z9_noppes": ("Noppes", [
        "Let op de knopen. Ze zijn er niet. Handwerk.",
        "Mijn naald is bot van het niets naaien.",
        "Wij hebben net gegeten. Niks. Het was voor twee personen."], "in de Onzichtbare Kledingwinkel, " + _KAS),
    "z9_zegthet": ("Guhtje Zegt-Het", [
        "Jij hebt een gat in je mouw. Jij hebt geen mouw.",
        "Mama zegt dat ik niet mag wijzen. Dus ik zeg het maar.",
        "Waarom kijkt iedereen omhoog als de Guheizer langskomt? Daar hangt niks."], "vooraan bij de loper, " + _KAS),
    # ===== 11 Alice in Guhland ===================================================================================================
    "z9_alice": ("Alice", [
        "Als je klein bent, is een kruimel een avondmaal.",
        "Ik ben vandaag drie keer groot geweest en twee keer klein. Nu ben ik middelgroot. Dat is het saaist, maar je past door de deur.",
        "Vallen gaat hier vanzelf. Landen moet je zelf doen."], "onder in het boomhol, " + _ALI),
    "z9_haas": ("Haas-op-de-Minuut", [
        "Nu. ...Nu. ...Nu.",
        "Te laat komen is makkelijk. Te vroeg ook. Precies is topsport.",
        "Ik heb tussen nu en straks precies geen tijd. Dank u."], "bij de theetafel, " + _ALI),
    "z9_hoedenguh": ("De Hoedenguh", [
        "Eén klontje of een emmer?",
        "Opschuiven! Mijn stoel is nat. Altijd al.",
        "Zes uur! Thee! Nog steeds! De klok hier staat stil omdat hij ook wil zitten."], "aan het hoofd van de theetafel, " + _ALI),
    "z9_grijnsguh": ("De Grijnsguh", [
        "Ik ben er bijna niet. Let maar op mijn tanden.",
        "Ik ga langzaam weg. Eerst mijn staart. Dan mijn buik. Mijn lunch blijft meestal hangen.",
        "Links is de weg. Rechts is ook de weg. Boven zit ik."], "op een tak, " + _ALI),
    "z9_hartenguhgin": ("De Hartenguhgin", [
        "KOP...!", "KOP...! KOP...! En dan iets. Het begint met een... met een...", "Niet wegrennen! Ik ben nog niet klaar! KOP...!"], "bij de rozenhaag, " + _ALI),
    "z9_remise": ("Grootmeester Remise", [
        "Remise? Nee? Straks misschien?",
        "Ik heb al mijn partijen gelijk gespeeld. Ook die tegen mezelf.",
        "Het bord is groot. Ik ben klein. Dat is eerlijk verdeeld."], "op de hoge stoel bij het reuzenschaakbord, " + _ALI),
    "z9_pietje": ("Pion Pietje", [
        "Stap. ...Wacht. ...Stap.",
        "Ik mag niet terug. Nooit. Dus ik kijk heel goed om me heen.",
        "Een toren loopt recht, een loper schuin. Ik loop dapper."], "bij het reuzenschaakbord, " + _ALI),
    # ===== 12 the Gelaarsde Guh ==================================================================================================
    "z9_gelaarsd": ("De Gelaarsde Guh", [
        "Achter mij aan! Linksom! Nee, jouw andere linksom.",
        "De vierde laars? Die is er al. Hij loopt alleen nog een rondje.",
        "Dat bos? Van de Markies. Die lucht? Van de Markies. Dit bankje? Van mij. Nee: van de Markies."], "voor de poort, " + _LAA),
    "z9_markies": ("Markies van Kaasbas", [
        "Ik ben heel rijk. Ik mag alleen niet omkijken.",
        "Vorige week was ik nog Kees. Nu heb ik bezittingen. Ze staan op bordjes.",
        "In mijn zak zit een gat. Dat is het enige wat echt van mij is."], "op het bordes, " + _LAA),
    "z9_grootspraak": ("Reus Grootspraak", [
        "Ik versla ALLES! Behalve kou. En hoogtes. En grote honden.",
        "Vraag maar wat ik moet worden! Iets groots! Dat lukt altijd half!",
        "Ik was eens bijna een olifant! Alleen de slurf! Het was een mooie slurf!"], "naast de poort, " + _LAA),
    "z9_links": ("Laarzenmaker Links", [
        "Links is ook een richting.",
        "Ik heb één keer een rechterlaars gemaakt. Hij liep weg. Naar links.",
        "Maat maakt niet uit. Kant ook niet. Het wordt links."], "achter de toonbank van zijn winkel, " + _LAA),
    # ===== 13 Repelguhtje ========================================================================================================
    "z9_repelguhtje": ("Repelguhtje", [
        "Raad je het al? Nee hè? Hihi. Je staat op mijn deurmat.",
        "Niemand weet hoe ik heet. Ik heb het aan iedereen gevraagd. Ze keken allemaal naar de lucht.",
        "Vanavond is er weer een geheim vuur. Om acht uur. Neem iedereen mee."], "op zijn deurmat, " + _KLO),
    "z9_vlasje": ("Vlasje", [
        "Stro is goud dat nog moet.",
        "Psst. Hij heet... nee. Ik zeg het niet. Hij verheugt zich er al het hele jaar op dat niemand het weet.",
        "Eerst spinnen, dan winnen. Dat rijmt. Dat doet een wiel vanzelf."], "in de spinkamer, " + _KLO),
    "z9_nogmeer": ("Koning Nog-Meer", [
        "Meer! Nee, meer! Nee, die andere meer!",
        "Is dat alles? Waar is de rest? En wat zit er achter de rest?",
        "Ik heb nooit genoeg. Ik heb het wel eens horen noemen."], "in de spinkamer, " + _KLO),
    "z9_nogmeer_bezoek": ("Koning Nog-Meer", [
        "Van wie is dat bos? En die berg? En deze laars?",
        "Ik kom kijken. Als het mooi is, wil ik het. Als het niet mooi is, wil ik er twee.",
        "Mijn koets staat om de hoek. Ik wilde er een met meer hoeken."], "op bezoek voor de poort, " + _LAA),
    "z9_nogmeer_tuin": ("Koning Nog-Meer", [
        "Vanmorgen had ik één boterham. Ik heb hem helemaal gevoeld.",
        "Ik heb een verre neef. In het oosten. Die kent dat woord ook niet. Iemand moet hem eens soep brengen. Ik durf niet.",
        "Kijk, een bloem. Eén. Ik tel hem elke dag. Het klopt steeds."], "in de tuin, " + _KLO),
}

# after the closing line of the tale ("alle": all thirteen): tale key -> npc -> lines
NA = {
    "alle": {"z9_kantlijn": ["Ik weet nu hoe het afloopt. Ik zeg het lekker niet."]},
    "toren": {"z9_vlechtje": ["Op-Tijd was er om zes. Ik was er ook. Wat een toeval."],
              "z9_optijd": ["Ik was op tijd. Te laat, maar op tijd. Ze had een stoel voor me klaargezet.", "Morgen thee om vier uur. Ik vertrek nu vast.",
                           "Sorry, mijn paard had een afspraak.", "Sorry, de brug was nog niet wakker.", "Sorry, ik moest eerst mijn kroon zoeken. Ik had hem op.",
                           "Sorry, ik stond achter een komma. Die liet me niet door."],
              "z9_huurder": ["Ze lachen boven. Mijn kopje rinkelt ervan. Ik klop niet. Voor één keer niet."]},
    "doorn": {"z9_wekker": ["Ik mag nu op zondag uitslapen. Ik ben de enige die niet weet hoe."],
              "z9_geeuw": ["...u staat op de lijst... van de welkome gasten... *snurk* ...kussen links, dromen rechts..."],
              "z9_doornguhsje": ["...jij weer... schuif maar aan... niet dat kussen..."]},
    "bigguhs": {"z9_wafel": ["De wolf blaast nu mijn stroop koel. En mijn koffie. En één keer mij."],
                "z9_peperkoek": ["Sinds hij hiernaast woont, likken we met zijn vieren. Het gaat een stuk sneller."],
                "z9_kaas": ["Vier huizen, één oven, één blaasbalg. Je ruikt ons tot aan de kantlijn."],
                "z9_wolf": ["Ze kloppen nu bij mij aan. Ik doe open. Niemand blaast. Het is heel bijzonder."]},
    "guhbin": {"z9_guhbin": ["Vandaag weer twee mandjes gegeven. Mijn hoed past niet meer. Ik groei van binnen."],
               "z9_kleinejan": ["De berg is een mandje lager. Nu zie ik eindelijk de overkant. Daar ligt ook eten."],
               "z9_tukje": ["...zzz... geven is... slapen met je handen open... zzz"]},
    "balzaal": {"z9_guhcinderella": ["Ik heb acht uur geslapen. Mijn voeten hebben applaus gegeven."],
                "z9_schoenlepel": ["Ik zit. Kijk. Ik zit nog steeds. Iemand moet het opschrijven."],
                "z9_poef": ["Om twaalf uur werd alles weer een pompoen. Dat scheelt, het wás al een pompoen."],
                "z9_truffel": ["\"We zijn eruit.\" \"En toen weer erin.\" \"Het zat zo lekker.\""]},
    "oma": {"z9_roodguhpje": ["Er kwam vandaag een hele punt aan! Ik heb hem gedragen met mijn ogen dicht."],
            "z9_wolfbed": ["Oma leest voor. Over een wolf. Hij loopt goed af. Ik doe alsof ik slaap."],
            "z9_stamppot": ["Er past er nog wel een bij, in dat bed. En anders schuift de muur op."],
            "z9_kiek": ["De groepsfoto hangt. Mijn duim staat er prachtig op."]},
    "blubs": {"z9_spiegel": ["U bent precies op tijd om naar te kijken."],
              "z9_kijkmij": ["Ik heb vandaag naar iemand anders gekeken. Het viel mee."],
              "z9_sneeuwguhtje": ["Volgens het rooster ben ik donderdag de mooiste. Ik ga er goed voor zitten."]},
    "kikker": {"z9_kikkerblub": ["Zaterdag was er taart. Ik zat naast de haard. Ik ben een beetje gekookt. Heerlijk."],
               "z9_stuiter": ["Boing! Hij komt zaterdag weer! Boing! Hij neemt vliegen mee! Boing! Voor iedereen!"],
               "z9_hein": ["Alles is los. Ik huil nu bij wegwijzers."]},
    "lelijk": {"z9_lelijk": ["Ik ben in de weg. Ze zeiden: blijf."],
               "z9_kwaak": ["Vijf van mij. Ik heb ze nog eens geteld. Vijf."],
               "z9_koor": ["\"Hij zingt voor.\" \"Wij zingen na.\" \"...mag ik óók solo?\""],
               "z9_reiger": ["Ik heb mijn bril gevonden. Hij zat op mijn neus. Ik dirigeer nu met uitzicht."]},
    "guheizer": {"z9_guheizer": ["Ik heb nu een sok. Links. Rechts is nog in gedachten."],
                 "z9_niks": ["Wij breien nu. Het is zo raar als er iets komt."],
                 "z9_noppes": ["Vandaag maakte ik een knoop. Hij was er. Ik heb ernaar gekeken tot het donker werd."],
                 "z9_sleep": ["Wij dragen nu de sok. Met zijn tweeën. Hij is niet zwaar, maar wel echt."],
                 "z9_slip": ["Ik heb hem één keer laten vallen. Ik hoorde het! Plof! Wat een geluid."],
                 "z9_zegthet": ["Iedereen vraagt nu wat ik vind. Ik vind dat er een bankje bij mag."]},
    "alice": {"z9_hartenguhgin": ["KOP THEE! En snel! Alstublieft!"],
              "z9_pietje": ["Vind je mijn hoedje te veel?"],
              "z9_alice": ["Ik werd wakker, keek even rond, en ging toch nog een keer terug. Mijn kussen lag hier."],
              "z9_remise": ["Iemand zei ja. Ik heb het opgeschreven. En ingelijst. En voorgelezen aan het bord."],
              "z9_hoedenguh": ["Ze drinkt nu elke dag mee! Veertig kopjes! Ik heb de emmer terug nodig!"]},
    "laars": {"z9_gelaarsd": ["De Markies is nu écht rijk. Ik wist het al. Ik wist het van links."],
              "z9_markies": ["Ik heb het gat verkocht. Voor drie kazen. Nu valt er niets meer uit mijn zak. Er zit ook niets meer in."],
              "z9_grootspraak": ["Ik was vannacht bijna een muis! Een heel staartje! Zeg het tegen niemand!"],
              "z9_links": ["De koning bestelde een laars voor rechts. Hij krijgt er twee van links. Dan staat hij stil."]},
    "repel": {"z9_repelguhtje": ["Nog steeds niemand! Al zoveel bladzijden! Ik ben de best bewaarde van het hele boek!"],
              "z9_vlasje": ["Trui nummer negen. Van gewoon stro. Het prikt. Iedereen wil er een."]},
}
