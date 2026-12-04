"""Zone 10 De Holle Berg, slice verhaal: the 43 quests (VERHAAL10 4, 6). Read by tools/features/vadsrijk_zone10_verhaal.py.
D(type, doel, n, text, bron, kans, plek): text = WHAT + WHO + WHERE; plek = where the tracker points.
Levels are advice (the continent has no level lock); "na" = only zone-10 quests or z5_hq10_stormrand. A gebied step on a spot is
"poi:<id>" (counted by Z10Haken with its own radius). Melds only from Z10Ids.MELDINGEN / SPELMELDINGEN (contract test ids).
The raid De Grote Pers is no quest: its first clear is the first step of hq08 (meld zone10:raid_klaar).
"""
QUESTS = []
NA = "z5_hq10_stormrand"


def D(soort, doel, n, tekst, bron="", kans=0.0, plek=""):
    if not plek:
        plek = "npc:" + doel if soort == "praat" else doel if doel.startswith("poi:") else ""
    return dict(soort=soort, doel=doel, n=n, tekst=tekst, bron=bron, kans=kans, plek=plek)


def Q(id, soort, gever, titel, tekst, doelen, aanbod, bezig, klaar, munten=0, items=(), loot="", lv=84, na=(), inleveren=None,
      auto=False, praat=None, actie_aanname="", actie_klaar="", start_items=()):
    def r(l):
        return [x if isinstance(x, tuple) else ("npc", x) for x in l]
    QUESTS.append(dict(id=id, soort=soort, gever=gever, titel=titel, tekst=tekst, doelen=doelen, aanbod=r(aanbod), bezig=bezig, klaar=r(klaar),
                       beloning=dict(xp=0, munten=munten, items=[list(i) for i in items], wapen=False, loot=loot), lv=lv, na=list(na),
                       inleveren=inleveren or gever, klasse=None, auto=auto, praat={k: r(v) for k, v in (praat or {}).items()},
                       actie_aanname=actie_aanname, actie_klaar=actie_klaar, start_items=[list(i) for i in start_items]))


def jij(x):
    return ("jij", x)


def vt(x):
    return ("verteller", x)


def item(id):
    return "guhs:vr_zone10_npc_" + id


def mob(*namen):
    return "|".join("guhs:vr_zone10_mob_" + n for n in namen)


def baas(naam):
    return "guhs:vr_zone10_baas_" + naam


def doe(*acties):
    """Several quest actions in a row (Z10Verhaal registers "zone10_doe": parts split on '+')."""
    return "zone10_doe:" + "+".join(acties) if len(acties) > 1 else acties[0]


HQ = ["zone10_hq01_onderdak", "zone10_hq02_glimgrot", "zone10_hq03_nepkristal", "zone10_hq04_schacht13", "zone10_hq05_wiewil",
      "zone10_hq06_bergeshart", "zone10_hq07_pers", "zone10_hq08_grenspoort"]

# ===== de hoofdlijn "De Laatste Deur" =============================================================================================
Q(HQ[0], "hoofd", "zone10_dichtbij", "Onderdak",
  "Aan de voet van de scherpste bergen van het continent gaapt een poort zo hoog als een toren. Er komt warme lucht uit, en een geur van "
  "soep. Binnen wonen guhs die nooit naar buiten gaan, behalve als iemand hulp nodig heeft. Dat is vaak.",
  [D("gebied", "poi:zone10_poortmond", 1, "Loop door de poortmond aan de zuidwestvoet van De Holle Berg"),
   D("meld", "zone10:wachtwoord", 1, "Geef Poortwachter Dichtbij het wachtwoord bij de verzetsmuur (hij is het zelf vergeten)", plek="npc:zone10_dichtbij"),
   D("kampvuur", "zone10_onderdak", 1, "Steek het kampvuur aan op het plein van Onderdak", plek="poi:zone10_kampvuur_onderdak"),
   D("praat", "zone10_knus", 1, "Meld je bij Kommandant Knus in het Breihuis in Onderdak"),
   D("meld", "zone10:dekens", 3, "Leg drie warme dekens bij de nieuwe vluchtelingen in De Vluchthoek, bij de oostgalerij van Onderdak", plek="poi:zone10_bed_1"),
   D("praat", "zone10_moos", 1, "Vraag Mager Moos in De Vluchthoek hoe ze door de Grenspoort zijn gekomen"),
   D("praat", "zone10_knus", 1, "Ga terug naar Kommandant Knus in het Breihuis")],
  ["Halt! Wie daar? Een ridder? Dat zeggen ze allemaal. Nou ja, niemand zegt dat. Er komt hier nooit een ridder.",
   "Wachtwoord, graag. ...Ik ben het zelf ook vergeten. Het staat hier op een briefje. Het briefje is opgegeten.",
   "Loop eerst maar even de poortmond in. Dan bedenk ik het ondertussen. Of jij."],
  "De poortmond, het wachtwoord, Onderdak, Kommandant Knus en de vluchtelingen.",
  ["Dus het kattenluik is ook dicht. (ze breit drie steken heel snel) Dan smokkelen we nu alleen nog over het water.",
   "Ga naar Schipper Duister, aan het meer in de volgende hal. Zij brengt soep en licht naar het oosten. Gisteren kwam een van haar boten leeg terug.",
   "En jij: eet eerst iets. Je bent ridder, zeggen ze. Ridders doen altijd alsof ze geen honger hebben. Hier niet. Hier eet je."],
  munten=60000, lv=84, na=[NA], inleveren="zone10_knus",
  praat={"zone10_knus": [
      "(breit, kijkt niet op) Kommandant Knus. Verzet van Onderdak. Je bent laat. Iedereen is laat. Ga zitten. Steek je armen uit.",
      "(ze meet een mouw langs je arm) Goed zo. Die van jou wordt rood.",
      jij("Ik kom om door de berg te gaan. Naar het oosten."),
      "Dan ben je een week te laat. De Grenspoort is dicht. Al zeven dagen. Zelfs het kattenluik. De Duim laat niemand meer door.",
      "Hij is ergens boos over. Dat zie je niet aan hem; je hoort het. Hoor je dat boem? Dat is zijn Pers. Normaal doet hij boem... boem. Nu doet hij boem. Boem.",
      "Gisternacht kwam er nog één gezinnetje door. Het laatste. Ze zitten in De Vluchthoek. Ze hebben het koud. Dat mag hier niet. Neem dekens mee."],
         "zone10_moos": [
      "We kwamen door het kattenluik. Onder in de poort. Het is voor de Mika's: die zijn katten, en een kat wil overal door.",
      "Er zit een wachter bij, Klepje. Die keek de andere kant op. Hij zei: 'Ik heb niks gezien. Ik zie nooit wat. Ik ben heel slecht in kijken.'",
      "Toen we door waren, viel het luik achter ons op slot. Klik. En daar bovenop kwam een duim. Een héle grote. Toen ging de hele poort dicht.",
      "(zacht) Daarachter staan er nog meer. Die wachten."]})

Q(HQ[1], "hoofd", "zone10_knus", "Licht over het water",
  "In de tweede hal ligt een meer onder de grond, verlicht door gloeiende paddenstoelen en vissen die schijnen. Het verzet smokkelt hier potten "
  "soep, knuffels en lantaarns naar het oosten, met de stroom mee. De kleinste smokkelaar, Ploeter, is niet teruggekomen. Haar boot wel.",
  [D("gebied", "poi:zone10_steiger", 1, "Ga door de galerij naar De Duistere Steiger aan de zuidoever van De Glimgrot"),
   D("praat", "zone10_duister", 1, "Vraag Schipper Duister op de steiger wat er gebeurd is"),
   D("meld", "zone10:lichtspoor", 1, "Volg het spoor van glimvissen over het meer (ze volgen het lampje van Ploeter) naar het Vleermuizeneiland",
     plek="poi:zone10_lichtspoor"),
   D("opvrolijk", mob("grotvleermuis"), 5, "Vrolijk 5 Grauwe Grotvleermuizen op in De Glimgrot, rond het Vleermuizeneiland", plek="gebied:zone10_glimgrot"),
   D("praat", "zone10_ploeter", 1, "Praat met Smokkelaarster Ploeter op het Vleermuizeneiland"),
   D("praat", "zone10_duister", 1, "Breng het nieuws naar Schipper Duister op De Duistere Steiger")],
  ["Duister werkt alleen in het donker. Je ziet haar pas als ze praat. Schrik niet. Iedereen schrikt. Ik ook, en ik ken haar al veertig jaar.",
   "(breit) Neem een sjaal mee. Op het water is het fris. En nat. Dat is het water."],
  "De Duistere Steiger, het lichtspoor van de glimvissen, het Vleermuizeneiland en Ploeter.",
  ["Eenenveertig. (stilte) Ik ken geen eenenveertig van iets. Wel weet ik wie wel alles telt: de mijnwerkers in Dieptal. Elk kristal dat ze afgeven, "
   "wordt geteld. Twee keer, sinds een week.",
   "Vraag naar Pikhouweel. Ze heeft een plan. Ze heeft altijd een plan. Meestal met staken erin.",
   "Je mag mijn bootjes gebruiken. Ze varen vanzelf terug. Ze zijn het gewend.",
   "En nog iets. Wie een smokkelaar terugbrengt, mag mee. Met de stroom mee, onder de berg door, naar de overkant. Daar wonen guhs in kelders die "
   "op ons lampje wachten. Niet vandaag. Als je wilt."],
  munten=60000, lv=85, na=[HQ[0]], inleveren="zone10_duister", actie_klaar="zone10_smokkelroute",
  praat={"zone10_duister": [
      "(uit het donker) Hier. Nee, hier. Ja. Schipper Duister. Licht uit, graag. Licht trekt aandacht. Dat is het hele idee van licht.",
      "Mijn boten varen met de stroom mee, onder de berg door, naar de Keizerkant. Daar wonen nog guhs, in kelders. Ze krijgen soep van ons. En een lampje. Eén per kelder.",
      "Ploeter voer gisteren. Haar boot kwam terug, leeg, met een grauw plasje erin. Haar lampje was weg. De glimvissen ook, op een rij. Die volgen haar lampje overal heen.",
      "Volg de vissen. Ik kan niet: ik ben te bekend bij de vissen. Ze denken dat ik de lamp ben."],
         "zone10_ploeter": [
      "(op een rots, ze houdt een lampje heel stevig vast) Niet zo hard! De vleermuizen dachten dat ik een warme bal was. Ze droegen me hierheen. Ik ben warm, ja. Maar ik ben geen bal.",
      "Er kwam een Mika-patrouille. Een platte boot, en een Persknecht met een kraan. Hij nam alles. De soep, de knuffels. Hij zei: 'De Maarschalk telt alles. Ook wat er niet is.'",
      jij("Wat is er niet?"),
      "Dat vroeg ik ook. Hij keek in een boekje. 'Eenenveertig,' zei hij. 'Het moesten er tienduizend zijn.' Toen voer hij weg. Ik snap er niks van. Jij?"]})

Q(HQ[2], "hoofd", "zone10_duister", "Kandij in de karren",
  "In Dieptal hakken mijnwerkers kristal uit de wanden van een diepe kom met vijf terrassen. Sinds een week moeten ze het dubbele afgeven aan de "
  "Mika's. Ploegbaas Pikhouweel heeft een plan: de Mika's krijgen wat ze willen. Het smaakt alleen naar aardbei.",
  [D("gebied", "poi:zone10_ploeghuis", 1, "Ga door de galerij naar Dieptal en meld je bij het ploeghuis op terras 82"),
   D("praat", "zone10_pikhouweel", 1, "Hoor het plan van Ploegbaas Pikhouweel in het ploeghuis"),
   D("praat", "zone10_kolenpan", 1, "Haal drie zakken suiker bij Kokkin Kolenpan in De Soepketel in Onderdak"),
   D("praat", "zone10_hamerteen", 1, "Laat Smid Hamerteen in de smidse op terras 70 kandijkristallen gieten in zijn kristalmallen"),
   D("meld", "zone10:wissel", 3, "Wissel de kristallen in drie Mika-karren (bij de smidse op terras 70, bij Schacht 13 op 58, bij het ploeghuis op 82): loop naar de kar als de opzichter wegkijkt",
     plek="poi:zone10_kar_1"),
   D("meld", "zone10:staking", 1, "Doe mee met de staking bij het ploeghuis: ga zitten en zing mee als Boorbaas Emmentaler komt kijken", plek="poi:zone10_staking"),
   D("praat", "zone10_pikhouweel", 1, "Ga terug naar Ploegbaas Pikhouweel")],
  ["Neem een lampje mee. In Dieptal is het licht, maar in je hoofd is het donker als je hoort wat ze daar moeten doen.",
   "En als je Pikhouweel ziet: ze praat hard. Ze bedoelt het lief."],
  "Suiker, kandijkristallen, drie karren, de staking, en een oude mijnwerker die meer weet.",
  ["Ze slikken het! Letterlijk, zag je dat? Hij likte eraan!",
   "Maar luister. Oude Bikkel wil je spreken. Hij is de oudste van ons. Hij zegt dat de Mika's vroeger nooit zoveel wilden.",
   "'Er is maar één keer eerder zo gegraven,' zei hij. 'En dat ging slecht af.' Hij praat over Schacht 13. Daar praat niemand over."],
  munten=72000, lv=86, na=[HQ[1]], inleveren="zone10_pikhouweel", start_items=(),
  praat={"zone10_pikhouweel": [
      "Twee keer zoveel kristal. Voor wat? 'Voor de meter,' zegt Emmentaler. Welke meter? 'De Meter,' zegt hij. Met een hoofdletter. Ik heb een hekel aan hoofdletters.",
      "Dus: we geven ze kristal. Maar niet ons kristal. Kandij. Roze kandij, grauw geverfd. Een Mika ziet het verschil niet. Een Mika proeft het pas als het te laat is.",
      "En de echte kristallen? Die gaan in de Spaarschacht. Voor later. Voor iets goeds. Ik weet nog niet wat.",
      jij("En als ze het merken?"),
      "Dan staken we. Dat is ons tweede plan. Het eerste plan heet 'kandij'. Het tweede heet 'zitten'. Haal eerst suiker bij Kolenpan, in Onderdak."],
         "zone10_kolenpan": [
      "Suiker? Drie zakken? Voor Pikhouweel? Dan wordt het weer kandij. Dat ruik ik al aan je.",
      "Hier. Linksom dragen. Dan valt er niks uit. Dat is geen regel. Dat is ervaring."],
         "zone10_hamerteen": [
      "Kristalmallen heb ik. Voor oefenkristallen, voor de leerlingen. Kandij erin, laten stollen, grijs verven.",
      "Wat zeg je? Dat dit valsspelen is? (hij giet) Valsspelen is als je iets pakt. Dit is geven. Van de verkeerde soort."]})

Q(HQ[3], "hoofd", "zone10_bikkel", "Schacht Dertien",
  "Er zijn in Dieptal twaalf schachten. En één met een dichte mond van puin. Oude Bikkels opa ging er als jongen in en kwam er pas de volgende dag "
  "uit. Hij praatte daarna anders. Hij zei voor elke hap: 'Wie wil er nog?'",
  [D("praat", "zone10_bikkel", 1, "Luister naar Oude Bikkel in het ploeghuis op terras 82"),
   D("geheim", "teller:zone10_opateken", 3, "Vind de drie tekens die zijn opa in de rots kraste (een schaaltje, een kroontje en een pijl) op terras 46, 58 en 70 en rechtsklik erop",
     plek="poi:zone10_opateken_1"),
   D("meld", "zone10:puin", 1, "Ruim het puin voor Schacht 13 op terras 58 weg, op een kier na", plek="poi:zone10_schacht13"),
   D("gebied", "poi:zone10_vergeten_trap", 1, "Kruip door de kier en daal de vergeten trap af, 27 treden diep"),
   D("meld", "zone10:hiel", 1, "Klop op de oude manier op het deurtje onderaan de trap", plek="poi:zone10_hiel"),
   D("praat", "zone10_bikkel_rijk", 1, "Ga terug naar Oude Bikkel. Of nee: hij staat al achter je")],
  ["Bikkel is ouder dan de berg. Dat zegt hij zelf. Hij is ook een beetje doof, dus praat hard. Nee, harder. Nee, nu schreeuw je."],
  "De drie tekens van opa Bikkel, het puin, de vergeten trap en een deurtje dat niet in een muur zit.",
  ["Hier kom ik vandaan, jongen. Wij allemaal. Wij hakten hier ooit, voor koningen. Dat stond in geen enkel boek. Nou weet ik waarom: niemand heeft het opgeschreven.",
   "Wacht. Daar beweegt iets. Achter die koningsvoet. Een lampje.",
   ("zone10_stoffer", "PAS OP DE VLOER! Die is negenhonderd jaar oud! ...O. Hallo. Ik ben Juffrouw Stoffer. Ik zit hier al elf weken. Niemand geloofde me.")],
  munten=60000, lv=87, na=[HQ[2]], inleveren="zone10_bikkel_rijk",
  praat={"zone10_bikkel": [
      "Mijn opa was een kleine jongen. Hij volgde een kat. Zomaar een grijs katje, in Schacht dertien. Toen viel het puin.",
      "Hij kwam er de volgende dag uit, door een kier. Hij zei dat hij koningen had gezien. Zo groot als de berg. Met lege kommen.",
      "Iedereen lachte. Hij niet meer. Hij krabde drie tekens in de rots, zodat hij de weg niet zou vergeten. Toen dichtten de Mika's de schacht. 'Gevaarlijk,' zeiden ze.",
      "Hm. Gevaarlijk voor wie?"]})

Q(HQ[4], "hoofd", "zone10_stoffer", "Wie wil er nog?",
  "Juffrouw Stoffer, oudheidkundige uit de bibliotheek van Hoogvads, kwam hier op zoek naar één bladzijde die in een oud boek ontbrak. Ze vond een "
  "heel rijk. Het heette Nogdieper. De koningen hebben elk iets op hun sokkel laten zetten. En helemaal achteraan staat al negenhonderd jaar een "
  "wachter op wacht. Hij weet nog niet dat het rijk weg is.",
  [D("praat", "zone10_stoffer", 1, "Laat Juffrouw Stoffer bij haar lessenaar vertellen wat ze al weet"),
   D("meld", "zone10:sokkel", 6, "Lees de opschriften op de sokkels van de zes zittende koningen langs de laan: loop naar elke sokkel (van jong naar oud, de laan in)", plek="poi:zone10_koningsvoet_1"),
   D("praat", "zone10_nogsteeds", 1, "Praat met de stenen wachter voor de Eerste Koning, aan het eind van de laan"),
   D("meld", "zone10:wachtersoep", 1, "Geef Wachter Nogsteeds een kom soep van Kolenpan (Knus heeft er een in je tas gestopt)", plek="npc:zone10_nogsteeds"),
   D("gebied", "zone10_keukentje", 1, "Volg Nogsteeds naar de ruïne van de koninklijke keuken, achter de Eerste Koning", plek="poi:zone10_keukentje"),
   D("meld", "zone10:krijtje", 1, "Bekijk de tekening op de keukenmuur", plek="poi:zone10_krijtje"),
   D("meld", "zone10:lege_sokkel", 1, "Zoek de zevende koning, aan het begin van de laan", plek="poi:zone10_lege_sokkel"),
   D("gebied", "poi:zone10_schaal", 1, "Klim via de mantelplooien naar de schaal van de Eerste Koning en lees de rand"),
   D("praat", "zone10_nogsteeds", 1, "Vertel Wachter Nogsteeds wat er op de rand staat")],
  ["In de oudste boeken van de Orde, in Hoogvads, mist een bladzijde. Eruit gescheurd. Ik ben bibliothecaresse. Een gat in een boek doet mij pijn. In mijn tanden.",
   "Ik volgde een voetnoot. En een voetnoot van de voetnoot. En die wees naar een berg. Toen een schacht. Toen een kier. Ik ben nogal dun. Het ging.",
   "Kijk op de sokkels. Elke koning heeft iets laten beitelen. Je loopt van de jongste naar de oudste. Dat is de verkeerde kant op, maar zo is de deur nu eenmaal gebouwd."],
  "De zes koningen, Wachter Nogsteeds, het Keukentje, de lege sokkel en de schaal van de Eerste Koning.",
  ["Wie wil er nog. (hij zegt het heel langzaam) Dat zei de Eerste Koning. Koning Wiewil. Hij tilde zijn schaal op om te geven. Niet om te krijgen. Ze hebben het allemaal verkeerd gehoord.",
   "Hij zei ook: de berg heeft een hart. Daar graaf je niet in. Is dat hart er nog?",
   jij("De Mika's boren erin. Nu."),
   "(het laatste grauw valt van zijn schouders) Dan ga ik mee. Ik ben een wachter. Ik heb lang genoeg naar een deur staan kijken.",
   ("zone10_stoffer", "(zacht, tegen jou) Dat katje. Met die te grote kroon. Ik heb vluchtelingen horen zeggen dat de Keizer een kroon draagt die véél te klein is. "
    "(stilte) Niks zeggen. Ik ben bibliothecaresse. Ik schrijf het alleen op.")],
  munten=96000, lv=88, na=[HQ[3]], inleveren="zone10_nogsteeds", start_items=[(item("kom_soep"), 1)], actie_klaar=doe("zone10_koningsvuur", "zone10_kerker:open"),
  praat={"zone10_stoffer": [
      "De opschriften zijn het mooiste. Het zijn er zes. Het verhaal gaat achteruit, dus je leest het vooruit. Of andersom. Begin bij de hiel."],
         "zone10_nogsteeds": [
      "(een grauwe stenen Mika met een speer, stof op zijn oren) Halt. Wie. Daar. Heeft u een afspraak met de koning?",
      jij("Welke koning?"),
      "(heel lang denken) Die. Daar. Ik sta hier sinds... het ontbijt. Welk ontbijt weet ik niet meer. Ik heb trek. Dat zal het ontbijt zijn dat ik mis."]})

Q(HQ[5], "hoofd", "zone10_nogsteeds", "Het hart van de berg",
  "In de grootste hal van de berg, een kathedraal van roze kristal boven een kloof met lava, staat het Bergeshart. Het verwarmt de hele berg al "
  "sinds Koning Wiewil. Nu staan er drie Mika-boortorens omheen. Er steekt iets grauws in. Het hart klopt nog. Langzaam.",
  [D("gebied", "zone10_kathedraal", 1, "Ga door de galerij van Dieptal naar De Kristalkathedraal", plek="poi:zone10_kampvuur_kathedraal"),
   D("praat", "zone10_zoemtoon", 1, "Vind Hartwachtster Zoemtoon, die zich verstopt tussen de kristallen op de zuidrand"),
   D("meld", "zone10:boor", 3, "Leg de drie boortorens op de rand stil: loop naar de voet van elke toren en stop kandij in de boorkop (het plakt)", plek="poi:zone10_boortoren_1"),
   D("opvrolijk", mob("persknecht", "boorknecht", "boorkever"), 6,
     "Verjaag 6 Persknechten van de boorploeg of vrolijk Boorkevers op langs de rand van De Kristalkathedraal", plek="gebied:zone10_kathedraal"),
   D("gebied", "zone10_hartbrug", 1, "Loop over de hartbrug naar het Bergeshart", plek="poi:zone10_hartbrug"),
   D("meld", "zone10:nagel", 1, "Trek de grauwe nagelsplinter uit het hart", plek="poi:zone10_hartplatform"),
   D("meld", "zone10:hart_klaar", 1, "Vrolijk het Bergeshart op (het vecht uit angst: niemand wordt geraakt)", plek="poi:zone10_hartplatform"),
   D("meld", "zone10:hartslag", 1, "Wacht op de brug: de hele berg komt", plek="poi:zone10_hartbrug"),
   D("praat", "zone10_zoemtoon", 1, "Praat met Hartwachtster Zoemtoon")],
  ["Ik weet de weg. Ik weet ook het liedje. Er is een slaapliedje voor het hart. Mijn moeder zong het.",
   "De woorden weet ik nog. De wijs ben ik kwijt. Een liedje zonder wijs is een gedicht. Daar wordt een hart niet warm van.",
   "Ga voor. Ik kom. Ik ben van steen. Ik ben niet snel. Ik ben wel zeker."],
  "Hartwachtster Zoemtoon, de drie boren, de hartbrug, de Nagel, het Bergeshart en iedereen uit de berg.",
  ["Hoor je dat? Het zoemt terug. (ze huilt in haar stemvork; die zoemt ervan)",
   "Maar de Pers heeft het ook gemerkt. Alles wat hier wegliep, ging naar de Duim. Nu komt er niks meer. Hij gaat zoeken waarom.",
   "Knus wil je spreken. Ze breit niet meer. Dat is slecht nieuws."],
  munten=102000, loot="episch", lv=89, na=[HQ[4]], inleveren="zone10_zoemtoon", items=[(item("muziekschijf"), 1)],
  praat={"zone10_zoemtoon": [
      "(een piepklein guhtje met een stemvork) Ssst. Ze horen alles. Ik ben Zoemtoon. Ik zong elke ochtend voor het hart. Eén toon. Dan zoemde het terug.",
      "Toen kwamen de boren. Ze boorden een splinter in het hart, grauw en krom. Sindsdien zoemt het niet meer terug. Het lekt. Alles loopt door die buizen naar het oosten. Naar de Pers.",
      jij("Hoe krijgen we die splinter eruit?"),
      "Eerst de boren stil. Daarna heel voorzichtig trekken. En dan... iets teruggeven. Een hart dat leeg is, vult zich niet vanzelf. Dat weet iedereen. Behalve Mika's."]})

Q(HQ[6], "hoofd", "zone10_knus", "Onder de duim",
  "De Grote Pers is de vesting van Maarschalk Drukduim: drie reuzenpersen die vads uit kristallen knijpen. Niemand van het verzet is er ooit binnen "
  "geweest. Jij gaat er nu in. In vermomming. Knus heeft hem gebreid.",
  [D("praat", "zone10_knus", 1, "Haal je vermomming bij Kommandant Knus in het Breihuis"),
   D("gebied", "zone10_gal_56", 1, "Ga door de galerij van De Kristalkathedraal naar De Grote Pers", plek="poi:zone10_gal_56"),
   D("meld", "zone10:sluip", 1, "Sluip door de buitenwerken naar binnen: blijf uit de lichtbundels van de wachters (gezien = terug, geen gevecht)",
     plek="poi:zone10_sluip"),
   D("gebied", "zone10_meterzaal", 1, "Vind De Meterzaal in de vesting", plek="poi:zone10_meterzaal"),
   D("meld", "zone10:meter", 1, "Bekijk De Grote Meter", plek="poi:zone10_meterzaal"),
   D("meld", "zone10:dictaat", 1, "Lees wat er op het bureau van Klerk Kwark ligt", plek="poi:zone10_dictaat"),
   D("meld", "zone10:buizenpost", 1, "Ontsnap door de buizenpost", plek="poi:zone10_buizenpost"),
   D("praat", "zone10_knus", 1, "Vertel Kommandant Knus in Onderdak wat je zag")],
  ["(ze houdt iets grijs omhoog) Het is een harnas. Gebreid. Grijs. Er zit een capuchon aan met oortjes.",
   "Een Mika kijkt nooit goed. Hij kijkt alleen of je grauw bent.",
   "Ga kijken wat hij wil. Kom terug. In die volgorde."],
  "De vermomming, de buitenwerken, De Meterzaal, de brief en een snelle weg naar buiten.",
  ["Hij weet het van Brie. Hij wil naar het westen. Met de Pers. Door de berg. (ze legt haar breiwerk neer. Het is voor het eerst stil in het Breihuis.)",
   "Dan staat hij hier. In Onderdak. Tussen de stapelbedden.",
   "Nee. (ze staat op; ze is heel klein) We stoppen hem. Niet ik alleen, niet jij alleen. Met z'n allen. Pak wie je kunt pakken. Eén vriend. Tien. "
   "Alleen mag ook, als je dapper bent en een goeie sjaal hebt.",
   "Verzetsheraut Fluister wacht bij de kade van de Pers. Ze praat heel zacht. Dat moet daar."],
  munten=78000, lv=90, na=[HQ[5]], inleveren="zone10_knus", actie_klaar="zone10_raid:open",
  praat={"zone10_knus": [
      "(ze geeft je het gebreide harnas) Het kriebelt. Dat is goed. Een Mika kriebelt ook altijd. Je valt niet op.",
      "Als je een echt pak hebt van die zachte opzichter: doe het mijne eronder. Het is daar koud. Geloof me. Ik heb het gebreid voor koud."]})

Q(HQ[7], "hoofd", "zone10_knus", "De laatste deur",
  "Knus heeft het gezegd: met z'n allen. Bestorm De Grote Pers, haal de ring van de Duim, en dan wacht achter de laatste hal de Grenspoort, met "
  "vier ringsloten erin en een kattenluik. Daarachter ligt het Keizerrijk. Iedereen wil je uitzwaaien. Ook wie je niet verwacht.",
  [D("meld", "zone10:raid_klaar", 1, "Bestorm De Grote Pers met je vrienden (raid, 1 tot 10 spelers; Verzetsheraut Fluister wacht op de kade) en krijg de ring van de Duim",
     plek="poi:zone10_raid_ingang"),
   D("praat", "zone10_knus", 1, "Haal Knus op in het Breihuis in Onderdak. Ze heeft iets voor je gebreid"),
   D("gebied", "zone10_grenspoort", 1, "Ga naar de hal van De Grenspoort, helemaal in het oosten van de berg", plek="poi:zone10_kampvuur_grenspoort"),
   D("meld", "zone10:ringsloten", 1, "Leg je Keizersringen in de ringsloten van de grote poort", plek="poi:zone10_ringslot"),
   D("gebied", "poi:zone10_poorttoren", 1, "Klim de noordelijke poorttoren op en kijk het Keizerrijk in"),
   D("meld", "zone10:afscheid", 1, "Neem afscheid van het verzet op het plein bij de poort", plek="poi:zone10_afscheid"),
   D("praat", "zone10_knus", 1, "Knus heeft nog één ding te zeggen")],
  ["Hij weet het van Brie. Hij wil naar het westen. Dat gaat niet gebeuren. (breit) Fluister wacht op je, bij de kade van de Pers.",
   "Als je terugkomt met die ring, kom dan eerst hier. Ik brei iets. Ik weet nog niet wat. Iets langs."],
  "De Grote Pers, de vier ringsloten, de poorttoren, het afscheid en een kijkje in het oosten.",
  ["(ze breit weer) Ga maar. We blijven hier. Iemand moet de soep warm houden voor wie er nog komt. En ze komen. Nu het luik open is, komen ze allemaal.",
   "Als je terugkomt, ben je weer laat. Dat geeft niet. Voor laat hebben we een bed.",
   "(ze kijkt niet op) Niemand slaapt hier koud. Ook jij niet. Ook niet daar."],
  munten=90000, loot="episch", lv=91, na=[HQ[6]], inleveren="zone10_knus", items=[(item("sjaal"), 1)],
  actie_klaar=doe("zone10_titel:vr_door_de_laatste_deur", "zone10_klaar"),
  praat={"zone10_knus": [
      "Hier. Een sjaal. Er zit een rode draad doorheen, van de mouw die ik in het begin maakte. Daar is het mee begonnen.",
      "Doe hem om. In het oosten is het koud. Ze zeggen dat je daar je eigen adem niet ziet. Omdat er geen adem is."]})

# ===== hal 1 Onderdak ===============================================================================================================
Q("zone10_on1_bed", "zij", "zone10_wolsok", "Een warm bed",
  "In herberg Het Onderdekentje zijn de bedden vol en de dekens op. Vleermuizen nemen alles mee wat warm is. Hun dons is dus eigenlijk van Wolsok.",
  [D("verzamel", item("vleermuisdons"), 6, "Haal 6 plukjes vleermuisdons van opgevrolijkte Grauwe Grotvleermuizen in de galerij tussen Onderdak en De Glimgrot",
     bron="gebied:zone10_gal_12", kans=0.6, plek="gebied:zone10_gal_12"),
   D("praat", "zone10_wolsok", 1, "Breng het dons naar Waardin Wolsok in Het Onderdekentje")],
  ["Vleermuizen nemen alles mee wat warm is. Ze slapen er dan bovenop. Dat dons is dus van ons. Het ligt alleen... bij hen.",
   "Zes plukjes. Dan stop ik vier dekens. Vier dekens is vier keer 'voor altijd?'. Daar doe ik het voor."],
  "Zes plukjes vleermuisdons uit de galerij naar De Glimgrot.",
  ["Vier bedden, vier dekens, vier keer 'voor altijd?'. Ja. Voor altijd.",
   "Kom maar uitrusten hier, wanneer je wilt. Er is altijd nog een bed. Ik leg er dan een tweede deken op."],
  munten=12000, lv=84, na=[HQ[0]], items=[(item("onderdekentje"), 1)])

Q("zone10_on2_soep", "zij", "zone10_kolenpan", "Soep voor wie binnenkomt",
  "Kokkin Kolenpan maakt soep voor iedereen die binnenkomt. Ook als hij net soep had. Ze komt glimzwammen en steenwortels tekort, en iemand moet roeren.",
  [D("verzamel", item("glimzwam"), 3, "Pluk 3 glimzwammen in het Zwammenwoud op de noordwestoever van De Glimgrot (rechtsklik op een gloeiende zwam)", plek="poi:zone10_zwammenwoud"),
   D("verzamel", item("steenwortel"), 2, "Graaf 2 steenwortels op terras 46 van Dieptal, bij de Spaarschacht (rechtsklik op een wortel)", plek="poi:zone10_steenwortel_1"),
   D("meld", "zone10:roer", 1, "Roer de reuzenketel van De Soepketel linksom (op de maat)", plek="poi:zone10_ketel"),
   D("praat", "zone10_kolenpan", 1, "Laat Kokkin Kolenpan proeven")],
  ["Wie binnenkomt, krijgt soep. Ook als hij net soep had. Dat is geen regel. Dat is liefde met een lepel.",
   "Ik heb glimzwammen nodig. Die geven licht in je buik. En steenwortels. Die geven niks, maar ze zijn er altijd."],
  "Drie glimzwammen, twee steenwortels, en linksom roeren.",
  ["(ze proeft) Linksom geroerd. Dat proef je. Rechtsom smaakt naar haast.",
   "Hier. Het recept. Bergsoep. Vertel het niet door. Nou ja. Vertel het aan iedereen."],
  munten=12000, lv=85, na=[HQ[0]], items=[(item("soepkom"), 1)])

Q("zone10_on3_flapoor", "zij", "zone10_pikkie", "Flapoor is weg",
  "Pikkie had één knuffel mee uit het oosten: Flapoor. Hij is weg. Er liggen plukjes wol in de galerij naar De Glimgrot.",
  [D("geheim", "teller:zone10_spoor", 4, "Volg 4 plukjes wol door de galerij tussen Onderdak en De Glimgrot (rechtsklik om ze op te rapen)", plek="poi:zone10_spoor_1"),
   D("meld", "zone10:flapoor", 1, "Haal Flapoor uit het vleermuizennest onderaan de galerij, aan de kant van De Glimgrot (rechtsklik op Flapoor)", plek="poi:zone10_vleermuisnest"),
   D("praat", "zone10_pikkie", 1, "Breng Flapoor terug naar Pikkie in De Vluchthoek")],
  ["Flapoor is niet grijs. Hij is moe. Hij liep de hele weg.",
   "Hij is weg. Ik heb overal gekeken. Onder mijn deken. Twee keer."],
  "Vier plukjes wol, een vleermuizennest, en Pikkie.",
  ["Hij is al een beetje roze. Zie je? Aan zijn oor.",
   "Hier. Een tekening. Van jou en Flapoor. Jij bent de grote. Flapoor is de mooie."],
  munten=12000, lv=85, na=[HQ[0]], items=[(item("tekening"), 1)])

Q("zone10_on4_sokken", "zij", "zone10_knus", "Honderd sokken",
  "Kommandant Knus breit al dagen sokken. Honderd. Ze wil dat iedereen in de berg warme voeten heeft. Zelfs wie van steen is.",
  [D("meld", "zone10:sokken", 6, "Breng een paar sokken naar Schipper Duister, Oude Bikkel, Smid Hamerteen, Hartwachtster Zoemtoon, Juffrouw Stoffer en "
     "Wachter Nogsteeds (klik op ze; Nogsteeds pas als hij wakker is)", plek="npc:zone10_duister"),
   D("praat", "zone10_knus", 1, "Ga terug naar Kommandant Knus")],
  ["Iedereen heeft koude voeten. Zelfs wie van steen is. Vooral wie van steen is.",
   "(geeft je een stapel) Zes paar. Breng ze maar rond. Je komt die mensen vanzelf tegen."],
  "Zes paar sokken, door de hele berg.",
  ["Zes paar. Allemaal aan. Ik voel het tot hier.",
   "Hier. Een paar voor jou. En een titel, want je hebt gelopen. De Sokkenbrigade. Daar zit verder niemand in. Nog niet."],
  munten=16000, lv=88, na=[HQ[4]], items=[(item("knus_sokken"), 1)], actie_klaar="zone10_titel:vr_sokkenbrigade")

Q("zone10_on5_wachtwoord", "zij", "zone10_dichtbij", "Het wachtwoord van vandaag",
  "Poortwachter Dichtbij vergeet het wachtwoord elke dag. Hij geeft je een raadsel. Als jij het weet, weet hij het weer.",
  [D("meld", "zone10:raadsel", 3, "Raad drie keer het wachtwoord van Poortwachter Dichtbij bij de verzetsmuur", plek="npc:zone10_dichtbij"),
   D("praat", "zone10_dichtbij", 1, "Zeg het Poortwachter Dichtbij nog één keer")],
  ["Het wachtwoord is... iets warms, iets wat je deelt, met een lepel. ...Ik weet het weer niet.",
   "Laten we het zo doen: ik geef je een raadsel. Jij zegt het antwoord. Dan heb ik het ook weer."],
  "Drie raadsels bij de verzetsmuur.",
  ["Het is altijd soep geweest. Altijd. Ik schaam me niet. Ik heb honger.",
   "Hier. Voor je moeite. En voortaan groet ik je bij naam. Dag... Bertus."],
  munten=14000, lv=84, na=[HQ[0]])

Q("zone10_on6_mientje", "zij", "zone10_wisselpost", "Post uit Hoogvads",
  "Postguh Wisselpost heeft een pakje van de Grote Soepkeuken in Hoogvads. Het is voor Mager Moos. Het handschrift is rond, als een lepel.",
  [D("meld", "zone10:pakje", 1, "Breng het pakje naar Mager Moos in De Vluchthoek (klik op hem)", plek="npc:zone10_moos"),
   D("praat", "zone10_wisselpost", 1, "Vertel Postguh Wisselpost dat het is aangekomen")],
  ["In een berg is elk adres onder de grond. Dat scheelt zoeken. Dit pakje kost wel klimmen. Het is voor Moos, in De Vluchthoek."],
  "Het pakje naar Mager Moos.",
  ["Aangekomen? Mooi. Een pakje dat aankomt is het mooiste wat er is. Daarna pas soep."],
  munten=12000, lv=84, na=[HQ[0]], start_items=[(item("pakje"), 1)])

# ===== hal 2 De Glimgrot =============================================================================================================
Q("zone10_gl1_glimvis", "zij", "zone10_glimoog", "Licht in de netten",
  "De smokkelboten hebben lantaarns nodig. Visser Glimoog vangt daarvoor glimvissen. Een nacht licht, en dan terug in het meer. Dat is de afspraak.",
  [D("verzamel", item("glimvis"), 5, "Vang 5 glimvissen bij de steigertjes van De Glimgrot: rechtsklik op een glimvis die boven het water springt", plek="poi:zone10_glimvis_1"),
   D("meld", "zone10:loslaten", 1, "Laat de glimvissen weer vrij bij De Duistere Steiger, als de lantaarns gevuld zijn", plek="poi:zone10_steiger"),
   D("praat", "zone10_glimoog", 1, "Ga terug naar Visser Glimoog")],
  ["Een glimvis in een pot geeft licht voor een nacht. Daarna wil hij terug. Je moet hem laten gaan.",
   "Dat is de afspraak. Hij houdt zich eraan, ik ook."],
  "Vijf glimvissen, en dan weer vrijlaten.",
  ["Zie je ze gaan? Als een rij kinderen achter een juf. Morgen komen ze terug. Expres.",
   "Hier, een potje. Er zit een heel klein lichtje in dat niet meer weg wil. Neem maar mee."],
  munten=12000, lv=85, na=[HQ[1]], items=[(item("vispotje"), 1)])

Q("zone10_gl2_zwammen", "zij", "zone10_dauwtje", "Het Zwammenwoud dooft",
  "In het Zwammenwoud gaan de paddenstoelen één voor één uit. Er zitten kristalkruipers op. Ze denken dat het eieren zijn.",
  [D("opvrolijk", mob("kristalkruiper"), 5, "Vrolijk 5 Kristalkruipers op die op de paddenstoelen van De Glimgrot zitten", plek="gebied:zone10_glimgrot"),
   D("meld", "zone10:sporenpotje", 4, "Zet 4 sporenpotjes uit op de kale plekjes in het Zwammenwoud (loop erheen)", plek="poi:zone10_sporenpot_1"),
   D("praat", "zone10_dauwtje", 1, "Ga terug naar Kweekster Dauwtje")],
  ["Ze zitten erop te broeden. Op een paddenstoel. Ze denken dat het een ei is. Zo dom is een kristal.",
   "Jaag ze er zacht af. En zet dan een potje sporen neer. Niet kijken. Ze gloeien pas als niemand kijkt."],
  "Vijf Kristalkruipers en vier sporenpotjes.",
  ["Kijk. Ze gloeien. Niet kijken!",
   "En dit wormpje woont in mijn hoed. Het wil met je mee. Laat je lampje aan, dan blijft het."],
  munten=12000, lv=85, na=[HQ[1]], actie_klaar="zone10_huisdier:glimwormpje")

Q("zone10_gl3_scharrel", "zij", "zone10_duister", "Ome Scharrel knipt",
  "Elke nacht zijn de touwen van de smokkelboten doorgeknipt. Netjes. Knip, knip. Iemand onder de steiger houdt van knippen.",
  [D("praat", "zone10_scharrel", 1, "Zoek uit wie er onder De Duistere Steiger knipt"),
   D("meld", "zone10:kiezels", 3, "Raap 3 glimmende kiezels op voor zijn verzameling: onder de steiger, bij de smokkelkade en bij de waterval (rechtsklik)", plek="poi:zone10_kiezel_1"),
   D("praat", "zone10_scharrel", 1, "Breng de kiezels naar Ome Scharrel")],
  ["Elke ochtend drijft er een boot weg. Het touw is doorgeknipt. Recht. Dat doet geen Mika. Mika's scheuren.",
   "Kijk eens onder de steiger. Ik durf niet. Het knipt."],
  "Wie knipt er onder de steiger, en drie glimmende kiezels.",
  ["Knip! Ze voelen glimmend! (hij legt ze heel voorzichtig in een rij)",
   "Ik knip voortaan de netten van de Mika-patrouille. Dan heb ik iets vast te houden. En jullie boten blijven liggen.",
   ("zone10_duister", "(uit het donker) Een kreeft in dienst. Dat staat goed op het briefpapier. En hij weet een kortere weg over het meer.")],
  munten=12000, lv=85, na=[HQ[1]], inleveren="zone10_scharrel", items=[(item("kreeftenkiezels"), 1)],
  praat={"zone10_scharrel": [
      "Knip. Wie is daar? Knip. Sorry. Dat doen mijn scharen vanzelf als ik zenuwachtig ben.",
      "Knip. Ik knip omdat ik iets wil vasthouden. Maar knippen is het enige wat mijn scharen kunnen. Dat is een probleem.",
      "Als ik iets glimmends had. Om vast te houden. Dan hoefde ik niet te knippen. Drie kiezels. Glimmende."]})

Q("zone10_gl4_waterval", "zij", "zone10_duister", "Achter het water",
  "Achter de waterval in de westwand van De Glimgrot zit een oude smokkelholte. Duisters moeder verstopte daar iets. Duister kan niet zwemmen.",
  [D("meld", "zone10:holte", 1, "Zwem achter de waterval in de westwand van De Glimgrot en vind de oude smokkelholte", plek="poi:zone10_waterval_holte"),
   D("praat", "zone10_duister", 1, "Vertel Schipper Duister wat je vond")],
  ["Wie zwemt, weet. Wie niet zwemt, weet ook iets: dat hij nat wordt.",
   "Mijn moeder zei: achter het water ligt wat we niet nodig hebben. Ik heb het nooit nodig gehad. Ik wil het wel weten."],
  "De smokkelholte achter de waterval.",
  ["'Het licht is niet van ons. We lenen het alleen. Ma.' (stilte) Dat zei ze altijd. Ik dacht dat ze het over lampen had.",
   "Hou wat er lag. Ze zou het je zelf gegeven hebben. Ze gaf alles weg. Behalve haar pet."],
  munten=14000, lv=86, na=[HQ[1]])

Q("zone10_gl5_vleermuizen", "zij", "zone10_vlerk", "De Vleermuizenmoeder",
  "Op het Vleermuizeneiland hangt Moeder Vlerk, een reuzenvleermuis met een sok als slaapzak. Haar kinderen zijn grauw sinds het koud werd.",
  [D("opvrolijk", mob("grotvleermuis"), 8, "Vrolijk 8 Grauwe Grotvleermuizen op in De Glimgrot", plek="gebied:zone10_glimgrot"),
   D("meld", "zone10:vleermuissok", 1, "Breng de kolonie een warme sok van Knus om in te slapen (klik op Moeder Vlerk)", plek="npc:zone10_vlerk"),
   D("praat", "zone10_vlerk", 1, "Praat met Moeder Vlerk")],
  ["Ze zijn grauw sinds het koud werd. Een vleermuis in de kou pikt alles wat warm is. Ook ridders. Sorry daarvoor.",
   "Vrolijk ze op. En als je een sok hebt... Knus heeft altijd sokken."],
  "Acht Grotvleermuizen en een warme sok.",
  ["Kijk ze hangen. In één sok. Allemaal. Zo hoort het.",
   "Dit jongste wil niet op het eiland blijven. Het wil op jouw hoofd hangen. Laat het maar. Het is warm daar."],
  munten=12000, lv=86, na=[HQ[1]], actie_klaar="zone10_huisdier:grotvleermuisje")

Q("zone10_gl6_meevaren", "zij", "zone10_duister", "Mee met de stroom",
  "Wie een smokkelaar terugbrengt, mag mee. Met de smokkelboot onder de berg door, door de Smokkelgeul, naar De Uitmond aan de Keizerkant. Daar "
  "wacht Kelderguh Kaarsvet op soep en een lampje. Daarbuiten begint het Keizerrijk.",
  [D("meld", "zone10:meevaren", 1, "Stap bij het rooster aan de oostkant van het meer in de smokkelboot en vaar door de Smokkelgeul naar De Uitmond",
     plek="poi:zone10_smokkelboot_rooster"),
   D("meld", "zone10:kaarsvet", 1, "Breng drie potten soep en een lampje naar Kelderguh Kaarsvet in de eerste verzetskelder bij De Uitmond", plek="npc:zone10_kaarsvet"),
   D("meld", "zone10:terugvaren", 1, "Vaar met de smokkelboot terug naar De Glimgrot", plek="poi:zone10_smokkelboot_uitmond"),
   D("praat", "zone10_duister", 1, "Ga terug naar Schipper Duister op De Duistere Steiger")],
  ["Licht uit. Hoofd omlaag. Niet zingen. Daar is het stil, en stil moet je niet storen.",
   "Hier. Drie potten soep, van Kolenpan. En een lampje. Eén. Meer valt op.",
   "Het is daar grauw. Echt grauw. Wie daar rondloopt, moet sterk zijn. Of een goeie sjaal hebben."],
  "De smokkelboot, De Uitmond, Kelderguh Kaarsvet, en terug.",
  ["Nu weet je de weg. Vaar wanneer je wilt. De boot is van iedereen die iets brengt.",
   "Stromer. Zo noemen we wie heen en weer gaat. Het is een titel. Het is ook een waarschuwing."],
  munten=18000, lv=90, na=[HQ[1]], start_items=[(item("soeppot"), 3), (item("lampje"), 1)], actie_klaar="zone10_titel:vr_stromer")

# ===== hal 3 Dieptal =================================================================================================================
Q("zone10_di1_lorrie", "zij", "zone10_remmeloos", "Remmen is voor later",
  "Van de lorrietoren op terras 94 loopt een lorriebaan naar de bodem van Dieptal. Lorriemeester Remmeloos zoekt een proefrijder. Hij heeft er al veel gehad.",
  [D("meld", "zone10spel:lorrierace:ster", 1, "Rij de lorriebaan van de lorrietoren op terras 94 naar de bodem van Dieptal en haal een ster", plek="poi:zone10_lorrietoren"),
   D("praat", "zone10_remmeloos", 1, "Ga terug naar Lorriemeester Remmeloos")],
  ["Rem? Er zit een rem op. Hij heet 'hopen'.",
   "Instappen, vasthouden, niet naar beneden kijken. Naar beneden kijken doet de lorrie al."],
  "De lorriebaan van terras 94 naar de bodem.",
  ["Je bent heel! Nou, heler dan de meeste.",
   "Weet je wat? Ik heb nog een lorrie. Een oude. Met een eigen wil. Vraag er maar naar."],
  munten=12000, lv=86, na=[HQ[2]])

Q("zone10_rq_mijnlorre", "rijdier", "zone10_remmeloos", "Een lorrie met een eigen wil",
  "Ergens in een verlaten zijgang van Dieptal staat Knarretje, de oudste lorrie van de berg. Hij rijdt niet altijd op de rails. Hij wil soms gewoon ergens heen.",
  [D("gebied", "poi:zone10_knarretje", 1, "Vind de oude lorrie Knarretje in een verlaten zijgang bij de Spaarschacht op terras 46"),
   D("meld", "zone10:smeer", 4, "Smeer de vier wielen van Knarretje: blijf even bij hem staan (olie van Smid Hamerteen zit in je tas)", plek="poi:zone10_knarretje"),
   D("meld", "zone10:lorrielijn", 1, "Rij met Knarretje de hele lorrielijn af, van Onderdak tot Dieptal (luid de bel bij het lorriestation in de poortmond en stap in)",
     plek="poi:zone10_lorrie_start"),
   D("praat", "zone10_remmeloos", 1, "Rij terug naar Lorriemeester Remmeloos")],
  ["Hij wil niet altijd op de rails. Hij wil soms gewoon ergens heen. Net als ik, vroeger.",
   "Hij staat in een zijgang bij de Spaarschacht. Hij piept. Dat is geen pijn. Dat is heimwee naar olie."],
  "Knarretje, vier wielen, en de hele lorrielijn.",
  ["Kijk hem gaan. Hij is van jou. Hij luistert niet. Dat doen goede lorries nooit.",
   "Een lorrie die ergens heen wil, heeft iemand nodig die mee wil. Dat ben jij."],
  munten=16000, lv=86, na=["zone10_di1_lorrie"], start_items=[(item("olie"), 1)], actie_klaar="zone10_rijdier:mijnlorre")

Q("zone10_di2_bel", "zij", "zone10_hamerteen", "Een bel die terugzingt",
  "Smid Hamerteen wil één ding maken dat niet zwaar is. Een bel. Die is zwaar. Maar hij klinkt licht. Daar heeft hij zingend erts voor nodig, en de juiste toon.",
  [D("verzamel", item("zingend_erts"), 5, "Hak 5 brokken zingend erts uit de wanden van Dieptal op de terrassen 70 tot 94: rechtsklik op de paarse kristalletjes",
     plek="poi:zone10_erts_1"),
   D("praat", "zone10_zoemtoon", 1, "Vraag Hartwachtster Zoemtoon in De Kristalkathedraal om een stemvork"),
   D("praat", "zone10_hamerteen", 1, "Breng alles naar Smid Hamerteen in de smidse")],
  ["Ik wil één ding maken dat niet zwaar is. Een bel. Die is zwaar. Maar hij klinkt licht.",
   "Zingend erts zit hoog in de wanden. Het zoemt. En ik heb een toon nodig. Zoemtoon heeft er een. Altijd een A."],
  "Vijf brokken zingend erts en een stemvork.",
  ["(hij slaat) Pingggg. (iedereen in Dieptal kijkt op) Hij zingt terug. Hoor je dat?",
   "Hij hangt boven het ploeghuis. Hij luidt bij elke ploegwissel. En dit is voor jou: een klein belletje. En hoe je het maakt."],
  munten=14000, lv=89, na=[HQ[5]], items=[(item("mijnbelletje"), 1)],
  praat={"zone10_zoemtoon": ["Een stemvork? Voor een bel? (ze geeft je een kleintje) Hij zingt een A. Alles hier is een A, als het goed gaat."]})

Q("zone10_di3_mozzarel", "zij", "zone10_mozzarel", "Een Mika die zacht is",
  "Opzichter Mozzarel is een Mika. Hij moet opletten dat de mijnwerkers hard werken. Hij let vooral op dat ze eten. Dat mag niet. Dus doet hij het stiekem.",
  [D("meld", "zone10:lunch", 3, "Breng zijn drie lunchtrommels stiekem naar de mijnwerkers op terras 70, 58 en 46 (loop erheen), zonder dat Boorbaas Emmentaler het ziet",
     plek="poi:zone10_lunch_1"),
   D("praat", "zone10_mozzarel", 1, "Ga terug naar Opzichter Mozzarel")],
  ["Ik ben opzichter. Ik zie dingen. Ik zie bijvoorbeeld dat ze geen lunch hebben. Dat mag ik niet zien. Dus kijk ik naar muren.",
   "Hier. Drie trommels. Als iemand vraagt van wie ze zijn: van de muur."],
  "Drie lunchtrommels, stiekem.",
  ["Ze hebben gegeten? Alle drie? (hij kijkt heel blij naar een muur)",
   "Hier. Een pak. Het past niemand. Het past iedereen een beetje. Als je ooit De Grote Pers in moet: hierin kijkt niemand naar je.",
   "Je bent nu een kaasvriend. Dat is een titel. Ik heb hem net verzonnen. Hij is zacht."],
  munten=14000, lv=86, na=[HQ[2]], start_items=[(item("lunchtrommel"), 3)], items=[(item("persknechtpak"), 1)], actie_klaar="zone10_titel:vr_kaasvriend")

Q("zone10_di4_kanarie", "zij", "zone10_piekeltje", "Het kanarietje zingt niet",
  "Mijnwerker Piekeltje heeft een kanarietje. Als het zingt, gaat het goed. Het zingt al een week niet. Het kijkt alleen. Grauw.",
  [D("meld", "zone10:koor", 3, "Zing drie keer mee met het Dieptalkoor bij het ploeghuis, bij drie ploegwissels (het kanarietje kijkt toe)", plek="poi:zone10_koor_plek"),
   D("praat", "zone10_piekeltje", 1, "Ga terug naar Mijnwerker Piekeltje")],
  ["Een kanarie die niet zingt, zegt: hier is iets mis. Hij zegt het al een week. Wij zeiden: weten we.",
   "Misschien moet hij het horen. Hoe het moet. Het koor zingt bij elke ploegwissel. Zing mee."],
  "Drie keer meezingen met het koor.",
  [vt("Tjilp."),
   "Hij zingt! Op de maat! Nou, bijna.",
   "Hij wil met jou mee. Hij zegt het. Tjilp. Dat betekent ja. Of zaadjes."],
  munten=12000, lv=86, na=[HQ[2]], actie_klaar="zone10_huisdier:mijnkanarie")

Q("zone10_di5_boorworm", "zij", "zone10_pikhouweel", "De Grote Boorworm",
  "In De Put, de bodem van Dieptal, woelt De Grote Boorworm. Hij graaft van onderen. Als hij zo doorgaat, staan alle terrassen straks in de lucht.",
  [D("baas", baas("boorworm"), 1, "Stop De Grote Boorworm in De Put, de bodem van Dieptal (een veldbaas: neem vrienden mee)", plek="gebied:zone10_put"),
   D("praat", "zone10_pikhouweel", 1, "Ga terug naar Ploegbaas Pikhouweel")],
  ["Hij graaft van onderen. Wij van boven. Op een dag ontmoeten we elkaar, en dan staan we allemaal in de lucht.",
   "Hij is niet gemeen. Hij is een boor. Een boor weet niet beter. Maak hem blij. Dan stopt hij vanzelf."],
  "De Grote Boorworm in De Put.",
  ["Stil. De terrassen staan nog. Allemaal.",
   "De boorkop staat nu in het ploeghuis. Als soepketel. Hij past precies. Dat wist hij zelf ook niet."],
  munten=16000, loot="episch", lv=87, na=[HQ[2]])

Q("zone10_di6_spaarschacht", "zij", "zone10_bikkel", "De Spaarschacht",
  "In de Spaarschacht op terras 46 liggen de echte kristallen van Dieptal. Voor later. Maar de Mika's houden inspectie.",
  [D("meld", "zone10:kisten", 4, "Verstop 4 kisten met echte kristallen dieper in de Spaarschacht op terras 46 (loop naar elke plek)", plek="poi:zone10_kist_1"),
   D("meld", "zone10:inspectie", 1, "Doe of je bezig bent als Boorbaas Emmentaler langskomt (blijf stilstaan, houweel omhoog)", plek="poi:zone10_inspectie"),
   D("praat", "zone10_bikkel", 1, "Ga terug naar Oude Bikkel in het ploeghuis")],
  ["Sparen is ook geven. Aan later.",
   "Als Emmentaler komt kijken: stilstaan, houweel omhoog, gezicht als een rots. Dat kan ik heel goed. Ik oefen al negentig jaar."],
  "Vier kisten en een inspectie.",
  ["Ze liggen veilig. Ik weet niet waarvoor. Maar het voelt als iets goeds.",
   "Mijn opa zei het altijd al. Hij zei: wie wil er nog. Ik snap het nog niet. Maar ik spaar."],
  munten=14000, lv=86, na=[HQ[2]], items=[(item("spaarkist"), 1)])

# ===== hal 4 Het Vergeten Rijk =======================================================================================================
Q("zone10_vr1_scherven", "zij", "zone10_stoffer", "Scherven van het oude verhaal",
  "Op de zijvloeren en in de ruïnes van Het Vergeten Rijk liggen zeven kleitabletten. Samen zijn ze het verhaal van Nogdieper. Juffrouw Stoffer wil ze op volgorde.",
  [D("geheim", "teller:zone10_tablet", 7, "Vind de 7 kleitabletten van Nogdieper bij de oude poorten, het Keukentje en het wachthuisje van Het Vergeten Rijk (rechtsklik)", plek="poi:zone10_tablet_1"),
   D("meld", "zone10:tablet", 1, "Leg de tabletten op volgorde bij de lessenaar van Juffrouw Stoffer", plek="poi:zone10_lessenaar"),
   D("praat", "zone10_stoffer", 1, "Laat Juffrouw Stoffer het verhaal lezen")],
  ["Zeven tabletten. Ik heb er nul. Ik heb wel een stoffer. Die is voor als jij ze hebt.",
   "Leg ze op volgorde. Dat is het moeilijkste aan geschiedenis. De volgorde."],
  "Zeven tabletten en een lessenaar.",
  ["Zeven tabletten, één verhaal, en het eind is een keukenkatje.",
   "Ik ga het niet aan de Hoge Raad vertellen. Ik ga het ze voorlezen. Langzaam.",
   "Je bent nu een Oudheidkundige. Dat is iemand die oude dingen begrijpt. Of in elk geval stoft."],
  munten=16000, lv=88, na=[HQ[3]], actie_klaar="zone10_titel:vr_oudheidkundige")

Q("zone10_vr2_poorten", "zij", "zone10_poortbeeld_1", "Het raadsel van de oude poorten",
  "Op de zijvloeren van Het Vergeten Rijk staan drie oude poorten. Boven elke poort zit een stenen hoofdje met één raadsel. Al negenhonderd jaar hetzelfde.",
  [D("meld", "zone10:poort", 3, "Los de raadsels van de drie oude poorten op (klik op de poortbeelden)", plek="npc:zone10_poortbeeld_1"),
   D("gebied", "poi:zone10_voorraadkamer", 1, "Ga door de derde poort de koninklijke voorraadkamer in"),
   D("praat", "zone10_stoffer", 1, "Laat Juffrouw Stoffer zien wat je vond")],
  ["Een raadsel! Wij hebben er één! Al negenhonderd jaar dezelfde! Hij is nog heel goed!",
   "Mijn broers boven de andere poorten hebben er ook een. Het zijn er drie. Samen één antwoord. Dat is niet waar. Het zijn drie antwoorden."],
  "Drie poorten, drie raadsels, en de voorraadkamer.",
  ["Een lepel. (ze bekijkt hem met haar bril op haar voorhoofd) Een soeplepel. WIE WIL ER NOG, staat op de steel.",
   "De Ikwils hebben hem weggezet. 'Want een koning schept niet zelf.' (ze snuift) Neem hem mee. Hij wil scheppen."],
  munten=16000, lv=88, na=[HQ[4]], inleveren="zone10_stoffer", items=[(item("opscheplepel"), 1)])

Q("zone10_vr3_aflossing", "zij", "zone10_nogsteeds", "De aflossing",
  "Wachter Nogsteeds staat al negenhonderd jaar op wacht. Er moest iemand komen om hem af te lossen. Er kwam niemand. Behalve jij.",
  [D("gebied", "zone10_wachthuisje", 1, "Vind zijn aflosrooster in het wachthuisje bij de lege sokkel, aan het begin van de laan", plek="poi:zone10_wachthuisje"),
   D("meld", "zone10:aflossing", 1, "Ga op de plek van Nogsteeds staan voor de Eerste Koning, en blijf 10 tellen staan", plek="poi:zone10_wachtpost"),
   D("praat", "zone10_nogsteeds", 1, "Praat met Wachter Nogsteeds")],
  ["Ik dacht: er komt nog iemand. Er is altijd een aflossing. Er hangt een rooster. Ergens.",
   "Ik ben zo lang niet gaan zitten. Ik weet niet eens meer of ik knieën heb."],
  "Het aflosrooster en tien tellen staan.",
  ["Ik dacht: er komt nog iemand. En jij kwam. Dus. Mag ik zitten?",
   "(hij zit; het kraakt; hij zucht als een berg) Afgelost. Zo heet dat. Neem mijn helm maar. Ik zit nu."],
  munten=14000, lv=89, na=[HQ[5]], items=[(item("wachtershelm"), 1)], actie_klaar="zone10_titel:vr_afgelost")

Q("zone10_vr4_vaandels", "zij", "zone10_stoffer", "De vaandels van Nogdieper",
  "In de koningshallen hangen alleen nog stokken. De vaandels zijn opgegeten. Door stofmotten. Negenhonderd jaar lang.",
  [D("opvrolijk", mob("stofmot"), 6, "Vrolijk 6 Stofmotten op in Het Vergeten Rijk (ze spugen de oude draadjes terug)", plek="gebied:zone10_vergeten_rijk"),
   D("meld", "zone10:vaandel", 1, "Hang het geweven vaandel van Wiewil aan de Eerste Koning", plek="poi:zone10_vaandel"),
   D("praat", "zone10_stoffer", 1, "Ga terug naar Juffrouw Stoffer")],
  ["Ze hebben negenhonderd jaar vlaggen gegeten. Ze zijn er niet dikker van geworden. Grauwheid maakt geen buik.",
   "Breng me de draadjes. Ik weef. Ik ben bibliothecaresse. Ik kan alles wat met draadjes is. Boeken zijn ook draadjes."],
  "Zes Stofmotten en het vaandel van Wiewil.",
  ["Een schaal met een hartje. Dat was zijn vaandel. Niet een kroon. Een schaal met een hartje.",
   "Neem dit kleintje mee. Voor thuis. Het is van dezelfde draad."],
  munten=14000, lv=88, na=[HQ[3]], items=[(item("vaandel"), 1)])

Q("zone10_vr5_echolied", "zij", "zone10_galmvijf", "Het Echolied",
  "De voeten van de koningen echoën. Al negenhonderd jaar zeggen ze hetzelfde na. Echootje Galmvijf wil dat ze eens iets nieuws zeggen.",
  [D("meld", "zone10spel:echospel:ster", 1, "Doe het Echospel bij de voeten van de koningen en haal een ster: zing hun echo na tot ze iets nieuws terugzeggen (Echootje Galmvijf)", plek="poi:zone10_koningsvoet_1"),
   D("praat", "zone10_galmvijf", 1, "Ga terug naar Echootje Galmvijf")],
  ["Wij zeggen al negenhonderd jaar hetzelfde. Wil je iets anders zeggen? Dan zeggen wij dat ook. Heel graag.",
   "Zing maar. Wij zingen na. Met één woord verkeerd. Dat is onze stijl."],
  "Het Echospel bij de koningsvoeten.",
  ["Hoor je ze? Wie wil er nog. Wie wil er nog. Ze zeggen het nu als je langsloopt.",
   "Je mag altijd terugkomen. Wij zeggen het na. Altijd. Dat is onze baan."],
  munten=12000, lv=88, na=[HQ[3]])

# ===== hal 5 De Kristalkathedraal ======================================================================================================
Q("zone10_kk1_stemmen", "zij", "zone10_zoemtoon", "Kristallen stemmen",
  "Rond de kloof van De Kristalkathedraal staan zeven grote kristallen. Sinds de boren zijn ze vals. Zoemtoon wil ze weer op de toon van het hart.",
  [D("meld", "zone10spel:kristalstemmen:ster", 1, "Stem de grote kristallen langs de rand op de toon van het hart en haal een ster (Kristalstemmen, bij Hartwachtster Zoemtoon)", plek="poi:zone10_kristal_1"),
   D("praat", "zone10_zoemtoon", 1, "Ga terug naar Hartwachtster Zoemtoon")],
  ["Een vals kristal is niet stout. Het weet gewoon niet meer hoe het hoort te klinken. Net als Nogsteeds.",
   "Tik ze aan. Luister. Een A. Alles moet een A."],
  "Zeven kristallen, één toon.",
  ["Hoor je dat? Zeven keer A. Ik moet even zitten.",
   "Dit slakje zat in het laagste kristal. Het zong mee. Vals. Ik vind het prachtig. Het wil met je mee."],
  munten=14000, lv=89, na=[HQ[5]], actie_klaar="zone10_huisdier:kristalslakje")

Q("zone10_kk2_kristalreus", "zij", "zone10_zoemtoon", "De Kristalreus",
  "In een nis aan de noordwestrand van De Kristalkathedraal sliep De Kristalreus. Sinds Wiewil. Toen boorden de Mika's in zijn teen.",
  [D("baas", baas("kristalreus"), 1, "Vrolijk De Kristalreus op in zijn nis aan de noordwestrand van De Kristalkathedraal (een veldbaas: neem vrienden mee)",
     plek="gebied:zone10_reuzenbed"),
   D("praat", "zone10_zoemtoon", 1, "Ga terug naar Hartwachtster Zoemtoon")],
  ["Hij sliep al sinds Wiewil. Toen boorden ze in zijn teen. Wie zou daar niet boos van worden?",
   "Maak hem blij. Hij is groot. Hij is vooral moe."],
  "De Kristalreus in zijn nis.",
  ["Hij ligt weer. Met zijn hoofd op zijn arm. Hij snurkt in mineur.",
   "Dank je. Hij was mijn buurman. Nu is hij dat weer. Een stille buurman. Op het snurken na."],
  munten=16000, loot="episch", lv=89, na=[HQ[4]])

Q("zone10_kk3_boorgaten", "zij", "zone10_emmentaler_na", "Gaten dichten",
  "Boorbaas Emmentaler heeft zijn hele leven gaten gemaakt. In kaas, in plannen, in bergen. Nu staat hij met een emmertje gloeimos op de rand van de kathedraal.",
  [D("geheim", "teller:zone10_boorgat", 8, "Vul 8 boorgaten in de wanden langs de rand van De Kristalkathedraal met gloeimos (rechtsklik op een gat)", plek="poi:zone10_boorgat_1"),
   D("opvrolijk", mob("boorkever"), 5, "Vrolijk 5 Boorkevers op die er steeds nieuwe gaten in maken", plek="gebied:zone10_kathedraal"),
   D("praat", "zone10_emmentaler_na", 1, "Ga terug naar Boorbaas Emmentaler")],
  ["Ik heb mijn hele leven gaten gemaakt. In kaas, in plannen, in bergen. Nu wil ik er eentje dichtmaken. Eentje. Om te zien hoe dat voelt.",
   "Acht, eigenlijk. Ik ben een Mika. Eentje is nooit genoeg. Daar werk ik aan."],
  "Acht boorgaten en vijf Boorkevers.",
  ["Het voelt... heel.",
   "Gatenvuller. Dat ben je nu. Ik ook, een beetje. Wij zijn de eersten."],
  munten=14000, lv=89, na=[HQ[5]], actie_klaar="zone10_titel:vr_gatenvuller")

Q("zone10_rq_glimrups", "rijdier", "zone10_zoemtoon", "Een rups die plafonds loopt",
  "Hoog tegen de westwand van De Kristalkathedraal zit een gloeiende rups vastgegroeid in een kristal. Hij zingt zacht. Vals.",
  [D("gebied", "poi:zone10_rups", 1, "Volg het gloeiende spoor tegen de wand omhoog naar de rups in het kristal (via de zuiltrap)"),
   D("meld", "zone10:zing", 1, "Zing de rups los met één toon", plek="poi:zone10_rups"),
   D("verzamel", item("glimzwam"), 5, "Pluk 5 glimzwammen in het Zwammenwoud van De Glimgrot (gloeiende plekjes)", plek="poi:zone10_zwammenwoud"),
   D("praat", "zone10_zoemtoon", 1, "Voer de rups bij Hartwachtster Zoemtoon")],
  ["Hij kruipt overal. Op de muur, aan het plafond, op mijn hoofd. Hij is traag, maar hij komt overal waar jij niet komt.",
   "Zing hem los. Een A. En neem glimzwammen mee. Hij eet alleen wat gloeit."],
  "Het spoor, één toon, vijf glimzwammen.",
  ["(de rups eet en gloeit groener) Hij is van jou. Hij gaat waar jij niet kunt. Jij gaat waar hij niet kan. Samen gaan jullie overal."],
  munten=16000, lv=89, na=[HQ[5]], actie_klaar="zone10_rijdier:glimrups")

# ===== hal 6 De Grote Pers ===========================================================================================================
Q("zone10_gp1_salamander", "zij", "zone10_salamandertje", "Warme voetjes",
  "Op de kade van De Grote Pers zit een salamandertje. Verdwaald. Het is warm genoeg hier. Maar niet gezellig genoeg.",
  [D("opvrolijk", mob("lavasalamander"), 5, "Vrolijk 5 Lavasalamanders op langs de lavagracht onder de kade van De Grote Pers", plek="gebied:zone10_pers_buiten"),
   D("meld", "zone10:salamander", 1, "Breng het salamandertje terug naar zijn moeder, bij de lavagracht", plek="poi:zone10_salamander_moeder"),
   D("praat", "zone10_salamandertje", 1, "Kijk hoe het salamandertje het doet")],
  [vt("Het salamandertje kijkt naar de lava. Dan naar jou. Dan weer naar de lava. Het piept."),
   vt("Langs de gracht zitten grauwe salamanders. Ergens daartussen zit zijn moeder.")],
  "Vijf Lavasalamanders en een moeder.",
  [vt("Het salamandertje vindt zijn moeder. Ze likken elkaar. Dan kijkt het naar jou."),
   vt("Het loopt achter je aan. Het gaat niet weg. Het is warm genoeg bij je. En gezellig genoeg.")],
  munten=14000, lv=90, na=[HQ[5]], actie_klaar="zone10_huisdier:salamandertje")

Q("zone10_gp2_koekjespers", "zij", "zone10_drukduim", "De Koekjespers",
  "De Grote Pers staat stil. Maarschalk Drukduim staat op de kade naast de kleinste pers van allemaal. Hij kan maar één ding. Hij wil het goed doen.",
  [D("praat", "zone10_kolenpan", 1, "Haal deeg bij Kokkin Kolenpan in Onderdak"),
   D("meld", "zone10spel:koekjespers:ster", 1, "Druk koekjes met de kleinste pers op de kade van De Grote Pers en haal een ster (Koekjespers, bij Maarschalk Drukduim)", plek="poi:zone10_koekjespers"),
   D("meld", "zone10:koekjes", 3, "Deel 3 bakken koekjes uit in De Vluchthoek in Onderdak", plek="poi:zone10_vluchthoek"),
   D("praat", "zone10_drukduim", 1, "Ga terug naar Maarschalk Drukduim")],
  ["Ik kan. Drukken. Dat. Is alles. Wat ik. Kan. Dus. Druk ik. Koekjes.",
   "Deeg. Van. Kolenpan. Linksom. Geroerd. Zegt. Zij."],
  "Deeg, de Koekjespers en drie bakken naar De Vluchthoek.",
  ["Ze. Aten. Ze. Op.",
   "(stilte) Dat is. Het mooiste. Wat er. Met iets. Kan gebeuren.",
   "Zacht. Gedrukt. Dat. Ben jij. Nu."],
  munten=16000, lv=91, na=[HQ[7]], actie_klaar="zone10_titel:vr_zacht_gedrukt",
  praat={"zone10_kolenpan": ["Deeg? Voor de Duim? (ze lacht) Hier. Linksom geroerd. Zeg hem dat hij niet te hard drukt. Hij weet het al."]})

# ===== hal 7 De Grenspoort en buiten ===================================================================================================
Q("zone10_gs1_kattenluik", "zij", "zone10_klepje", "Het piepende luik",
  "Het kattenluik onder in De Grenspoort is open. Er komen vluchtelingen door. Het piept. Elke keer. Luikwachter Klepje schrikt er elke keer van.",
  [D("meld", "zone10:smeer", 1, "Smeer het kattenluik met olie van Smid Hamerteen", plek="poi:zone10_kattenluik"),
   D("meld", "zone10:bordje", 1, "Zet een bordje neer aan de buitenkant van het luik", plek="poi:zone10_luik_buiten"),
   D("meld", "zone10:mand", 1, "Zet een mand met dekens bij het luik, voor wie er doorkomt", plek="poi:zone10_mand"),
   D("praat", "zone10_klepje", 1, "Ga terug naar Luikwachter Klepje")],
  ["Het piept. Elke keer. Dan schrik ik. Dan kijk ik. En ik ben heel slecht in kijken. Dat is mijn hele carrière.",
   "Olie heeft Hamerteen. Een bordje heeft iedereen. En dekens heeft Wolsok. Ik heb niks. Ik heb een verrekijker zonder lens."],
  "Olie, een bordje en een mand met dekens.",
  ["Hij piept niet meer. Nu zie ik ze ook niet meer aankomen. Prima. Ik had niks gezien.",
   "Je mag voortaan hierheen reizen. Via het kampvuur. Zeg niks tegen de Keizer. Hij leest toch geen post."],
  munten=14000, lv=91, na=[HQ[7]], start_items=[(item("olie"), 1), (item("bordje"), 1), (item("dekenmand"), 1)])

Q("zone10_rq_rotsbok", "rijdier", "zone10_steil", "De bok die naar boven wil",
  "Op de noordoostflank van De Holle Berg, buiten De Grenspoort, staan bokken te mekkeren op de steilste richels. Ze wilden hoger. Nu willen ze terug.",
  [D("meld", "zone10:bok", 4, "Vind 4 bokken die op de richels van de oostflank staan te mekkeren: ga eronder staan", plek="poi:zone10_bok_1"),
   D("opvrolijk", mob("oude_bok"), 1, "Vrolijk hun leider op, een grauwe oude bok op de flank", plek="gebied:zone10_flank_oost"),
   D("praat", "zone10_steil", 1, "Ga terug naar Geitenhoeder Steil")],
  ["Een rotsbok wil altijd hoger. Dat is goed. Tot hij merkt dat hoger niet beter is. Dan wil hij terug. Dat gaat niet. Dan roept hij mij.",
   "Hun leider is oud en grauw. Als hij weer blij is, gaan ze allemaal vanzelf naar beneden."],
  "Vier bokken en hun oude leider.",
  ["Kijk ze huppelen. Naar beneden. Daar zit het vak in.",
   "Deze wil met jou mee. Hij is wit. Hij springt. Hij weet nu dat terug ook mag."],
  munten=16000, lv=90, na=[HQ[6]], actie_klaar="zone10_rijdier:rotsbok")

Q("zone10_ga1_platte_top", "zij", "zone10_bikkel", "De Platte Top",
  "Oude Bikkel zegt het al zestig jaar: de berg wordt elk jaar een duim lager. Boven Dieptal zit een top die plat is. Via De Lichtschacht kom je er.",
  [D("gebied", "poi:zone10_platte_top", 1, "Neem De Lichtschacht vanaf terras 94 van Dieptal omhoog naar de afgeplatte top"),
   D("geheim", "teller:zone10_nest", 3, "Zoek de drie lege drakennesten rond de duimafdruk op De Platte Top (rechtsklik op een nest)", plek="poi:zone10_drakennest_1"),
   D("praat", "zone10_bikkel", 1, "Vertel Oude Bikkel wat je zag")],
  ["Elk jaar is de berg een duim lager. Ik zeg het al zestig jaar. Ga zelf maar kijken, en neem een jas mee.",
   "Boven op de top zit een afdruk. Van een duim. Zo groot als een plein. Niemand gelooft me. Jij wel. Jij hebt een eerlijk gezicht."],
  "De Lichtschacht, de duimafdruk en drie lege nesten.",
  ["Zie je wel. Een duim. Ik zeg het al zestig jaar.",
   "Bovenop. Dat ben je nu. Ik was het ook, vierenzestig jaar geleden. Toen was hij nog spits."],
  munten=14000, lv=88, na=[HQ[2]], actie_klaar="zone10_titel:vr_bovenop")

Q("zone10_ga2_brieven", "zij", "zone10_wisselpost", "Koude enveloppen",
  "Postguh Wisselpost bezorgt alles. Maar er gaan brieven rond in de berg die hij niet wil bezorgen. Koud. Plat. Grauw.",
  [D("meld", "zone10:brief", 4, "Vind 4 grauwe brieven in De Holle Berg, waar de Mika's wat neerlegden (rechtsklik op een grauwe envelop)", plek="npc:zone10_wisselpost"),
   D("praat", "zone10_wisselpost", 1, "Breng ze naar Postguh Wisselpost")],
  ["Ik bezorg alles. Maar deze zijn koud. En plat. Plat als een dubbeltje dat erg zijn best heeft gedaan.",
   "Als je er een vindt: niet bezorgen. Bij mij brengen. Ik leg ze in de koelkast. Daar horen ze."],
  "Vier grauwe brieven.",
  ["Vier. Allemaal koud. Allemaal voor iemand die niet terugschrijft.",
   "Postgeheim van de Berg. Dat ben je nu. Het betekent: je weet wat er in de post zat. En je zegt het niet."],
  munten=14000, lv=89, na=[HQ[2]], actie_klaar="zone10_titel:vr_postgeheim_van_de_berg")

Q("zone10_ga3_gelukswand", "zij", "zone10_bikkel", "Een wand vol geluk",
  "In het ploeghuis van Dieptal is een rotswand met 21 lege nisjes. Erboven staat: VOOR WAT KWIJT IS. Overal in de berg liggen Gelukssteentjes die mijnwerkers verloren.",
  [D("meld", "zone10:gelukswand", 21, "Raap de 21 Gelukssteentjes op in de hele berg (rechtsklik, 3 per hal) en leg ze terug in De Gelukswand in het ploeghuis",
     plek="poi:zone10_gelukswand"),
   D("meld", "zone10:kerf", 1, "Kijk toe hoe Oude Bikkel een tweeëntwintigste kerft", plek="poi:zone10_gelukswand"),
   D("praat", "zone10_bikkel", 1, "Praat met Oude Bikkel")],
  ["Eenentwintig nisjes. Gekerfd door de opa's van de opa's. Voor elk steentje dat kwijt is, een plekje om terug te komen.",
   "Ze liggen overal. In de hele berg. Drie per hal, zeggen ze. Zoek maar. Zoeken is ook een soort geluk."],
  "Eenentwintig Gelukssteentjes in de wand.",
  ["Eenentwintig gezichtjes, eenentwintig keer iemand die aan een ander dacht. En allemaal kwijt. Dat is het mooie: wie zoekt, vindt iemand.",
   "Deze is voor jou. Hij lijkt niet op je. Dat doen ze nooit. Dat is juist het geluk."],
  munten=20000, lv=91, na=[HQ[2]], items=[(item("jouw_steentje"), 1)], actie_klaar="zone10_titel:vr_geluksvinder")

# ===== xp (VERHAAL10 4: 1,0 1,0 1,2 1,0 1,6 1,7 1,3 1,5 x the base; Beloningen x1,35 for the main line; xpbalans.py: in ~84,6 out ~91,5) =====
_BASIS = 15600
_VERHOUDING = [1.0, 1.0, 1.2, 1.0, 1.6, 1.7, 1.3, 1.5]
HOOFD_XP = {HQ[i]: round(_BASIS * f / 100) * 100 for i, f in enumerate(_VERHOUDING)}
ZIJ_XP, ZWAAR_XP = 1300, 1950
ZWAAR = {"zone10_gl6_meevaren", "zone10_rq_mijnlorre", "zone10_di5_boorworm", "zone10_kk2_kristalreus", "zone10_rq_glimrups", "zone10_rq_rotsbok",
         "zone10_ga3_gelukswand", "zone10_vr1_scherven", "zone10_on4_sokken"}
for _q in QUESTS:
    _q["beloning"]["xp"] = HOOFD_XP.get(_q["id"]) or (ZWAAR_XP if _q["id"] in ZWAAR else ZIJ_XP)
