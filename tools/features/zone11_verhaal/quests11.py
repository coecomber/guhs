"""Zone 11 Het Keizerrijk, slice verhaal: the 18 main quests (VERHAAL11 4) and the helpers the side quests use too (quests11_zij.py).
D(type, doel, n, text, plek): text = WHAT + WHO + WHERE; plek = where the tracker points ("npc:", "poi:", "gebied:").
Levels are advice (the continent has no level lock); "na" = only zone-10/11 quests. A meld at one or more places is data (plekken11.MELD:
walk there, click an object, or click a person); a scene that ends a step melds at its end (Z11Verhaal). Melds only from Z11Ids.MELDINGEN /
SPELMELDINGEN (contract test). Field bosses, the raid, the games and the finale are other slices': their melds (zone11:<x>_vol, raid_klaar,
finale_klaar, zone11spel:*) are waited for; Z11Haken has a stand-in at the spot while such a slice is not in the tree.
hq01 has no "na" in the json: it needs zone10_gl6_meevaren OR zone10_hq08_grenspoort, and Kaarsvet of zone 11 is only there for who did one
(Z11Zicht); the quest json cannot say "or".
"""
QUESTS = []


def D(soort, doel, n, tekst, plek="", bron="", kans=0.0):
    if not plek:
        plek = "npc:" + doel if soort == "praat" else doel if doel.startswith("poi:") else ""
    return dict(soort=soort, doel=doel, n=n, tekst=tekst, bron=bron, kans=kans, plek=plek)


def Q(id, soort, gever, titel, tekst, doelen, aanbod, bezig, klaar, munten=0, items=(), loot="", lv=92, na=(), inleveren=None,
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
    return "guhs:vr_zone11_npc_" + id


def mob(*namen):
    return "|".join("guhs:vr_zone11_mob_" + n for n in namen)


def meld(x):
    return "zone11:" + x


def spel(x):
    return "zone11spel:" + x


def doe(*acties):
    """Several quest actions in a row (Z11Verhaal registers "zone11_doe": parts split on '+')."""
    return "zone11_doe:" + "+".join(acties) if len(acties) > 1 else acties[0]


HQ = ["zone11_hq01_lampje", "zone11_hq02_zuchtdorp", "zone11_hq03_afgifteboek", "zone11_hq04_deelfeest", "zone11_hq05_ringvingerpoort",
      "zone11_hq06_pluismolen", "zone11_hq07_kaasgas", "zone11_hq08_kranen", "zone11_hq09_wijsvingerpoort", "zone11_hq10_formulier",
      "zone11_hq11_krabbel", "zone11_hq12_omroep", "zone11_hq13_lange_vingerpoort", "zone11_hq14_hongertrappen", "zone11_hq15_grijpkazerne",
      "zone11_hq16_duimpoort", "zone11_hq17_lege_schaal", "zone11_hq18_thuis"]

# ===== ring I: De Bezette Dorpen (lv 92-94) ======================================================================================
Q(HQ[0], "hoofd", "zone11_kaarsvet", "Eén lampje per kelder",
  "Achter De Holle Berg wonen nog guhs. Ze wonen in kelders, want boven is het van de Mika's. Kelderguh Kaarsvet brengt ze lampjes. "
  "Eén per kelder. Meer valt op.",
  [D("gebied", "zone11_kaarskelder", 1, "Ga naar De Kaarskelder, de kelder van Kaarsvet op de noordoever naast De Uitmond", plek="gebied:zone11_kaarskelder"),
   D("kampvuur", "zone11_kaarskelder", 1, "Steek het kampvuur aan in De Kaarskelder (onder de grond ziet het Oog niks)", plek="poi:zone11_kampvuur_kaarskelder"),
   D("praat", "zone11_kaarsvet", 1, "Praat met Kelderguh Kaarsvet in De Kaarskelder"),
   D("meld", meld("kelderlampje"), 3, "Breng drie lampjes naar de verstopte kelders van Zuchtdorp, Grauwbroek en Kruimelkuil (zoek het krijtteken: een vlammetje)",
     plek="poi:zone11_kelder_zuchtdorp"),
   D("meld", meld("holle_guh"), 1, "Kijk vanaf de heg naar de rij guhs bij de dorpspomp van Zuchtdorp", plek="poi:zone11_heg"),
   D("praat", "zone11_kaarsvet", 1, "Ga terug naar Kelderguh Kaarsvet in De Kaarskelder")],
  ["Hier zie je je eigen adem niet. Dus ademen we hard. Dan weten we dat we er nog zijn.",
   "Boven wonen guhs die niet meer naar beneden durven. Ik breng ze licht. Eén lampje per kelder. Meer valt op. Eén is genoeg om te weten "
   "dat iemand aan je denkt."],
  "De Kaarskelder, het eerste stuk grauw land, drie kelders en de eerste Uitgeholden.",
  ["Je zag ze. De bleke. Dat zijn de Uitgeholden. Ze hebben zo lang gezucht dat er niks meer over is. Alleen een vorm die doet wat er gezegd wordt.",
   "Maar luister: ze zijn niet weg. Ik heb er een keer een lampje voor gezet. Hij keek ernaar. Heel lang. Een Uitgeholde kijkt nooit ergens naar.",
   "Er kwam gisteren een brief door het kattenluik. Van Onderdak. Van een zekere Moos. \"Is ons huis er nog? Zuchtdorp, het derde huisje, de "
   "deur met de deuk.\" Ga kijken."],
  munten=35000, lv=92, na=[], actie_aanname="zone11_binnen",
  praat={"zone11_kaarsvet": [
      "(ze geeft je drie lampjes, elk in een sokje gewikkeld) Hier. Niet laten vallen. Niet laten zien. Niet laten aangaan voor je beneden bent.",
      "Elk dorp heeft een verstopte kelder. Het luik ligt onder het gras, onder een ton, onder wat dan ook. Er staat een vlammetje bij, met krijt. Klein. "
      "Alleen wie het zoekt, ziet het.",
      "Klop drie keer. Geef het lampje. Ga weg. Niet wachten op dank je. Hier zegt niemand dank je. Dat is verboden. Denk ik. Ik weet het niet eens meer.",
      "En kijk daarna in Zuchtdorp naar de pomp. Vanaf de heg. Niet te dichtbij. Dan zie je waarom we in kelders wonen."]})

Q(HQ[1], "hoofd", "zone11_kaarsvet", "Het dorp van Moos",
  "Zuchtdorp. Zestien huisjes, één pomp, en een Mika die alles telt. Hier woonden Mager Moos en Pikkie, voor ze door het kattenluik vluchtten. "
  "Hun huisje staat er nog. Er hangt een poster op de deur.",
  [D("gebied", "zone11_zuchtdorp", 1, "Ga naar Zuchtdorp, het dorp bij de eerste dorpspomp", plek="gebied:zone11_zuchtdorp"),
   D("praat", "zone11_opa_zucht", 1, "Praat met Opa Zucht op het bankje bij de pomp van Zuchtdorp (hij zucht niet: hij spaart ze op)"),
   D("meld", meld("voer_holle_guh"), 4, "Geef vier holle guhs in de rij bij de pomp van Zuchtdorp iets (een koekje, een deken, een liedje: drie gaven per guh)",
     plek="poi:zone11_rij_zuchtdorp"),
   D("meld", meld("voer_muisje"), 6, "Geef zes magere pieppiepmuisjes onder de pomp van Zuchtdorp een kruimel", plek="poi:zone11_dorpspomp_zuchtdorp"),
   D("gebied", "zone11_huisje_moos", 1, "Vind het derde huisje van Zuchtdorp, de deur met de deuk", plek="gebied:zone11_huisje_moos"),
   D("meld", meld("poster_moos"), 1, "Haal de poster van de deur van het derde huisje (MAGER IS MOOI) en kijk wat eronder zit", plek="poi:zone11_deur_moos"),
   D("praat", "zone11_opa_zucht", 1, "Ga terug naar Opa Zucht bij de pomp van Zuchtdorp")],
  ["Opa Zucht is de oudste van het dorp. Hij heeft nog nooit in de pomp gezucht. Hij zegt dat hij ze bewaart. Voor als hij ze nodig heeft. "
   "Hij heeft er nu zevenhonderd."],
  "Opa Zucht, de holle guhs, magere muisjes, het huisje van Moos.",
  ["Je hebt de deur gezien? Ik poets eromheen. Als ze terugkomen, moet hun naam er nog staan.",
   "Maar morgen, of overmorgen, wordt het erger. Edammer, de dorpsteller, liep vanochtend met een nieuw boekje. Een dik boekje. Dat betekent "
   "nooit iets goeds. Dunne boekjes zijn beter."],
  munten=35000, lv=92, na=[HQ[0]], inleveren="zone11_opa_zucht",
  praat={"zone11_opa_zucht": [
      "(houdt zijn adem in, laat hem dan heel zacht ontsnappen, opzij, weg van de pomp) Pfff. Niet in de pomp. Nooit in de pomp.",
      "Elke zucht is een stukje vads, jongen. Als je zucht, laat je iets los. De Mika's vangen het op. Ze hebben een pomp gebouwd die zuchten drinkt. "
      "Slim. Gemeen, maar slim.",
      "Mijn buren zuchtten. Elke dag. Nu zijn ze... die daar. Die bleke. Ze zuchten niet meer. Er is niks meer om te zuchten.",
      jij("Kunnen ze terugkomen?"),
      "Weet ik niet. Niemand heeft het geprobeerd. Je moet iets geven aan iemand die niks meer vraagt. Dat is moeilijk. Dat is het moeilijkste wat er is.",
      "Geef ze drie dingen. Een koekje, een deken, een liedje. Met tussenpozen. Een holle guh hoort het pas de derde keer."]})

Q(HQ[2], "hoofd", "zone11_opa_zucht", "Het boekje van Edammer",
  "Dorpsteller Edammer heeft een nieuw boekje. Er staat iets in over alle zes de dorpen tegelijk. Kaarsvet wil weten wat. Edammer legt het "
  "boekje nooit neer. Behalve als hij eet. Hij eet nooit.",
  [D("praat", "zone11_edammer", 1, "Praat met Dorpsteller Edammer bij de pomp van Zuchtdorp (hij telt je; hij telt alles)"),
   D("meld", meld("boekwissel"), 1, "Ruil het Afgifteboek van Edammer om voor het kookboekje van Kaarsvet terwijl hij zich omdraait (klik op Edammer: Opa Zucht zucht expres)",
     plek="npc:zone11_edammer"),
   D("meld", meld("afgiftedag"), 1, "Lees het Afgifteboek in De Kaarskelder, aan de tafel van Kaarsvet", plek="poi:zone11_kelder_tafel"),
   D("praat", "zone11_oma_plooi", 1, "Nodig Grauwbroek stiekem uit: geef Oma Plooi een lampje en het woord \"soep\""),
   D("praat", "zone11_vlot", 1, "Vraag Vrouw Vlot bij de sloten van Grauwbroek het woord naar Stilleveen te brengen"),
   D("praat", "zone11_tuitje", 1, "Vraag Tuitje bij de pomp van Zuchtdorp het woord naar haar neefjes in Kruimelkuil te rennen"),
   D("opvrolijk", mob("leegkraai"), 6, "Vrolijk zes Leegkraaien op die de wegen tussen de dorpen bewaken (het grauwe land buiten de dorpen)",
     plek="gebied:zone11_land1"),
   D("praat", "zone11_kaarsvet", 1, "Ga terug naar Kelderguh Kaarsvet in De Kaarskelder")],
  ["(houdt een zucht in) Kaarsvet wil dat boekje. Ik zucht één keer. Expres. Een heel grote. Dan draait hij zich om. Dan ben jij snel.",
   "Hier. Haar kookboekje. Het is even dik. Hij merkt het pas als hij omslaat."],
  "Het Afgifteboek, de Grote Afgiftedag, de andere dorpen en een geheim plan.",
  ["Een Afgiftedag. Alle dorpen op één plein. Alles dubbel in één pomp. (ze kijkt heel lang naar haar ene lampje) Weet je wat dat is? Dat is de "
   "eerste keer in jaren dat alle guhs bij elkaar zijn.",
   "Ze willen dat we zuchten. Wat als we dat niet doen? Wat als we iets anders doen?",
   jij("Wat dan?"),
   "Wat jullie in die berg deden. Wat Kolenpan altijd roept. (ze glimlacht, voor het eerst) Ik heb het altijd een gekke vraag gevonden. Nu niet meer."],
  munten=40000, lv=93, na=[HQ[1]], inleveren="zone11_kaarsvet", start_items=[(item("kookboekje"), 1), (item("lampje"), 3)],
  praat={"zone11_edammer": [
      "(een ronde Mika met een rode korst van was om zijn jas, een potlood achter zijn oor) Eén. Dat ben jij. U. Eén bezoeker. Niet aangemeld. Ik schrijf u op als zucht.",
      "Ik tel. Zuchten, guhs, muisjes, wolkjes. Alles wat het dorp afgeeft. Het moet kloppen. De Keizer heeft lange armen. En een lange lijst.",
      "(hij bladert) Morgen is het de Grote Afgiftedag. Alles dubbel. Er is een gat ergens, zegt de Omroep. Twee nullen. Wij vullen het. Met zuchten."],
         "zone11_oma_plooi": [
      "Wat zeg je? Soep? (ze pakt het lampje en houdt het heel dicht bij haar bril) Soep. Ik zeg het tegen de buren. Fluisterend. Ik fluister heel hard.",
      "Een lampje. Van Kaarsvet? Dan is het echt."],
         "zone11_vlot": [
      "Soep? (ze knikt) Ik vaar vannacht de sloten door naar Stilleveen. Met het lampje onder mijn net. Iedereen kijkt naar mijn net. Niemand naar het lampje."],
         "zone11_tuitje": [
      "Soep! (ze fluistert het nog drie keer, oefenend) Soep. Soep. Soep. Ik ren naar Kruimelkuil. Mijn neefjes kunnen geheimen houden. Bijna.",
      "Mag ik het lampje houden tot ik er ben? Ik verstop het in mijn rode sokje. Dat is mijn geheime zak."]})

Q(HQ[3], "hoofd", "zone11_kaarsvet", "Het Deelfeest",
  "Op de Grote Afgiftedag staan alle zes de dorpen op het plein van Stilleveen. De Mika's verwachten zuchten. Ze krijgen een feest. Want vads "
  "die je deelt, groeit. En wat groeit, lekt niet.",
  [D("verzamel", item("feestgoed"), 4, "Haal het feestgoed op: de soeppannen in De Kaarskelder, de kist sokken bij Ploeter aan De Uitmond, de lampjes in de "
     "kelder van Zuchtdorp en de accordeon in de schuur van Holle Hoeve", plek="poi:zone11_feest_soeppan"),
   D("gebied", "zone11_stilleveen", 1, "Ga naar het dorpsplein van Stilleveen op de Afgiftedag", plek="gebied:zone11_stilleveen"),
   D("meld", meld("geefronde"), 1, "Doe de Geefronde op het plein van Stilleveen: deel soep, sokken en lampjes uit aan alle tafels voor de pomp weer slurpt "
     "(mislukken mag: ze delen gewoon zelf verder)", plek="poi:zone11_geefronde"),
   D("meld", meld("voer_holle_guh"), 6, "Geef de zes holle guhs vooraan in de rij op het plein van Stilleveen hun derde gave", plek="poi:zone11_rij_stilleveen"),
   D("meld", meld("pomp_leeg"), 1, "Kijk wat de Grote Dorpspomp van Stilleveen doet", plek="poi:zone11_dorpspomp_stilleveen"),
   D("praat", "zone11_kaarsvet", 1, "Praat met Kelderguh Kaarsvet in De Kaarskelder")],
  ["Morgen is het zover. De Afgiftedag. Ze willen zuchten? Ze krijgen soep.",
   "Haal alles op. Soeppannen uit mijn kelder. De sokken komen per boot, bij Ploeter. Lampjes uit de kelder van Zuchtdorp. En op Holle Hoeve staat "
   "een accordeon in de schuur. Niemand speelt erop. Daar komt verandering in."],
  "Het Deelfeest, de Grote Dorpspomp, Moos en Pikkie.",
  [vt("In haar kelder branden nu twee lampjes."),
   "Twee. Ik heb er twee aangedaan. Het mag nu. Er is niemand meer die het ziet. Of nee: iedereen ziet het. Dat is anders.",
   "Achter de dorpen staat de eerste muur. Daar gaan de buizen doorheen, naar de pompen. Er zit een slot op de poort. Een ring-slot. Met een sterretje erin gekrast."],
  munten=55000, lv=94, na=[HQ[2]], inleveren="zone11_kaarsvet", actie_klaar="zone11_scene:troonzaal11_1")

# ===== ring II: De Pompgordel (lv 94-96) =========================================================================================
Q(HQ[4], "hoofd", "zone11_kaarsvet", "Een sterretje in het slot",
  "Muur 1 loopt van kust tot kust. De Vadsleidingen gaan er onder door, naar de pompen. In de poort zit een lege ringvatting met een sterretje. "
  "Hertogin Ringeling droeg de ringen van de Keizer om haar tenen. Eén heb jij nu.",
  [D("gebied", "zone11_poort1", 1, "Ga naar De Ringvingerpoort in de eerste muur, ten zuidwesten van Zuchtdorp", plek="gebied:zone11_poort1"),
   D("meld", meld("ring1"), 1, "Leg de Keizersring van de Ringvinger (uit De Sterrendovende Toren, zone 6) in de lege vatting van De Ringvingerpoort",
     plek="poi:zone11_vatting_1"),
   D("gebied", "zone11_lekke_buis", 1, "Volg de krijtpijlen (\"SOEP >\") door de Pompgordel naar Kamp Lekke Buis", plek="gebied:zone11_lekke_buis"),
   D("kampvuur", "zone11_lekke_buis", 1, "Steek het kampvuur aan in de lege leiding van Kamp Lekke Buis", plek="poi:zone11_kampvuur_lekke_buis"),
   D("praat", "zone11_pikhouweel", 1, "Praat met Ploegbaas Pikhouweel in Kamp Lekke Buis")],
  ["Achter de muur liggen de pompen. Daar zijn de mijnwerkers uit Dieptal heen. Ze wonen in een buis. Ik zou dat niet doen. Zij wel.",
   "De poort heeft een slot met een sterretje. Een ring-slot. Heb jij een ring van de Ringvinger? Die van de hertogin met de tenen? Dan past hij."],
  "De Ringvingerpoort, Kamp Lekke Buis, de mijnwerkers uit Dieptal.",
  ["Daar ben je! We zijn er al een week. Door het kattenluik. Klepje zag ons niet. Hij gaf ons wel thee.",
   "Wij kennen gaten. Wij kennen buizen. Een Vadsleiding is ook maar een buis, alleen dan gemeen. Dus wonen we erin. Deze is lek. Lekke Buis. "
   "Hier komt niks meer door, dus is hij van ons.",
   "(ze tikt met haar houweel op de wand: bong) Hoor je dat? Overal in de gordel pompen ze. Dag en nacht. Maar waar komt het vandaan, en waar gaat het "
   "heen? Dat wil ik weten. Ik heb een hekel aan dingen die ik niet weet. Bijna net zo erg als aan hoofdletters."],
  munten=40000, lv=94, na=[HQ[3]], inleveren="zone11_pikhouweel")

Q(HQ[5], "hoofd", "zone11_pikhouweel", "Waar de pluis heen gaat",
  "In De Pompgordel komt alles samen. Zakken grauwe pluis, sleeën grauw kristal, tanks Grauwgas. Pikhouweel vindt bij de molen een zak met een stempel die je kent.",
  [D("gebied", "zone11_pluismolen", 1, "Ga naar De Pluismolen in het oosten van de Pompgordel", plek="gebied:zone11_pluismolen"),
   D("meld", meld("pluiszak"), 1, "Bekijk de jutezak bij de deur van De Pluismolen", plek="poi:zone11_pluiszak"),
   D("opvrolijk", mob("pluisspook"), 6, "Vrolijk zes Pluisspoken op die uit de molenwieken van De Pluismolen waaien", plek="gebied:zone11_pluismolen"),
   D("meld", meld("leiding_volgen"), 1, "Volg de buis van de molen naar Pompstation Zuid (loop over de buis: hij is breed genoeg)", plek="poi:zone11_pomp_zuid"),
   D("meld", meld("leidingpuzzel"), 1, "Zet in Pompstation Zuid de buisstukken op het wandpaneel om, zodat één leiding in de moestuin van Kamp Lekke Buis uitkomt "
     "(de Leidingpuzzel)", plek="poi:zone11_leidingpaneel_zuid"),
   D("praat", "zone11_pikhouweel", 1, "Ga terug naar Ploegbaas Pikhouweel in Kamp Lekke Buis")],
  ["Bij de molen ligt een zak. Met een stempel. Ik lees geen stempels, daar krijg ik hoofdletters van. Lees jij hem.",
   "En als je toch daar bent: volg de buis. Ik wil weten waar het heen gaat. Alles gaat ergens heen. Behalve ik. Ik blijf hier."],
  "De Pluismolen, de Pluisspoken, de leidingen, Pompstation Zuid.",
  ["Alles komt hier langs. Van overal. Uit Zwamzoet, uit de berg, uit het zand. Ze malen het en persen het en dan gaat het naar binnen, door de volgende "
   "muur. Naar de stad. Daarna naar de Schaal.",
   "En er is iets raars. Bij De Kaasgasketels. De ketels staan aan, maar er komt geen nieuw gas meer bij. Ketelmeester Raclette zit erbij te wachten. "
   "Op orders, zegt hij. Al een jaar."],
  munten=42000, lv=95, na=[HQ[4]])

Q(HQ[6], "hoofd", "zone11_pikhouweel", "Orders van de generaal",
  "De Kaasgasketels stoken Grauwgas, zoals in het Roetfront. Ketelmeester Raclette wacht op orders van de Lange Vinger, Generaal Brie van Bluf. Die komen "
  "nooit, want Brie poetst nu medailles op het toernooiveld. Zonder orders zet Raclette niks uit. Dan maken we orders.",
  [D("praat", "zone11_raclette", 1, "Praat met Ketelmeester Raclette bij De Kaasgasketels"),
   D("gebied", "zone11_stempelfabriek", 1, "Ga naar De Stempelfabriek in de Pompgordel", plek="gebied:zone11_stempelfabriek"),
   D("meld", meld("stempel_lenen"), 1, "Leen de stempel LANGE VINGER uit de stempelkast van De Stempelfabriek (Stempelmeester Comté is bezig met een stempel voor stempels)",
     plek="poi:zone11_stempelkast"),
   D("meld", meld("order"), 1, "Schrijf de order aan de schrijftafel achter in De Stempelfabriek en stempel hem", plek="poi:zone11_schrijftafel"),
   D("meld", meld("order_geven"), 1, "Geef Ketelmeester Raclette de order (klik op hem)", plek="npc:zone11_raclette"),
   D("meld", meld("ketels_uit"), 3, "Help Raclette de drie ketels van De Kaasgasketels dicht te draaien (het wiel aan elke ketel)", plek="poi:zone11_ketel_1")],
  ["Raclette zit bij de ketels. Hij wacht op orders. Al een jaar. Weet je wat ik met wachten doe? Ik hak erin.",
   "Een order heeft een stempel nodig. De Stempelfabriek heeft stempels. Ik heb een hekel aan stempels. Leen er één."],
  "De Stempelfabriek, een stempel, een order, Raclette.",
  ["Uit. Allemaal uit. Het is voor het eerst koud hier. Ik vind het heerlijk. Ik ga een vest aantrekken. Ik heb nog nooit een vest aangehad.",
   ("zone11_pikhouweel", "(erbij) Mooi. Nu de pompen nog. Alle vier. Tegelijk. Want als je er één dichtdraait, duwen de andere drie harder. Dat heb ik geleerd "
    "van de Pers. Alles wat je dichtdrukt, wil ergens anders heen.")],
  munten=42000, lv=95, na=[HQ[5]], inleveren="zone11_raclette",
  praat={"zone11_raclette": [
      "(een brede Mika die zacht smelt als hij te dicht bij de ketel staat; hij schraapt zichzelf af met een plankje) Geen orders. Geen orders van de generaal. "
      "Een jaar al. Hij schreef dat hij gewonnen had. Toen niks meer.",
      "Ik stook door. Dat is mijn order. De laatste. \"Stoken tot nader order.\" Er komt geen nader."]})

Q(HQ[7], "hoofd", "zone11_pikhouweel", "Alle kranen dicht",
  "Vier pompstations, verbonden door één grote druk. Draai je er één dicht, dan barsten de andere bijna. Draai je ze tegelijk dicht, dan staat de "
  "hele gordel stil. Pikhouweel heeft tweehonderd mijnwerkers en één plan. Het heet \"op drie\".",
  [D("praat", "zone11_pikhouweel", 1, "Hoor het plan \"op drie\" van Ploegbaas Pikhouweel in Kamp Lekke Buis"),
   D("meld", meld("ploeg"), 3, "Breng de drie mijnploegen op hun plek: blaas het fluitje bij Pompstation Noord, Pompstation Oost en De Grote Pomp (de ploeg staat er al)",
     plek="poi:zone11_ploeg_noord"),
   D("opvrolijk", mob("pijpslang", "pompknecht"), 8, "Maak de weg vrij naar Pompstation Zuid: vrolijk acht Pijpslangen of Pompknechten op in de Pompgordel",
     plek="gebied:zone11_land2"),
   D("meld", meld("op_drie"), 1, "Draai op drie de hoofdkraan van Pompstation Zuid dicht (tel mee met de mijnwerkers in de buizen)", plek="poi:zone11_hoofdkraan"),
   D("meld", meld("stilte"), 1, "Luister, bij Pompstation Zuid", plek="poi:zone11_pomp_zuid"),
   D("praat", "zone11_pikhouweel", 1, "Praat met Ploegbaas Pikhouweel in Kamp Lekke Buis")],
  ["Raclette is uit. Maar de pompen pompen door. Harder zelfs. Alles wat je dichtdrukt, wil ergens anders heen.",
   "Ik heb een plan. Het is mijn beste. Kom zitten, dan leg ik het uit. Langzaam. Met mijn houweel."],
  "De vier pompstations, de Pompknechten, Pompmeester Gruyère.",
  ["Tweehonderd mijnwerkers, vier kranen, één tel. (ze veegt haar neus af met haar mouw) Dat was het mooiste wat ik ooit gehakt heb, en ik heb niks gehakt.",
   "De buizen zijn dood. Nou ja: ze bloeien. Je kunt erop lopen. Er rijden al guhs overheen op een karretje. Moet je zien.",
   "Achter de volgende muur ligt de stad. Daar woont het papier. Ik ga niet mee. Ik heb een hekel aan papier. Het is plat en het vindt zichzelf belangrijk. "
   "Maar er zit daar iemand die van kleur houdt. Volg het roze krijt."],
  munten=58000, lv=96, na=[HQ[6]], inleveren="zone11_pikhouweel", actie_klaar="zone11_scene:troonzaal11_2",
  praat={"zone11_pikhouweel": [
      "Het plan heet \"op drie\". Het is mijn beste plan. Het heeft maar één regel: tellen.",
      "Drie ploegen naar drie stations. Noord, Oost en De Grote Pomp. Jij blaast bij elk station op dit fluitje. Dan weet de ploeg: hij is er. Ze staan er al, "
      "ze wachten op het fluitje. Mijnwerkers wachten graag. Dan hoeven ze niet te hakken.",
      "Daarna jij naar Zuid. De hoofdkraan. Ik tel door de buizen. Op drie draait iedereen. Niet op twee. Niet op vier. Op drie.",
      jij("En als het misgaat?"),
      "Dan tel ik nog een keer. Langzamer. Voor de Mika's."]})

# ===== ring III: Grauwhoven (lv 96-98) ===========================================================================================
Q(HQ[8], "hoofd", "zone11_pikhouweel", "Een vinger die wijst",
  "Muur 2 is hoger en strakker, vol posters. Boven de poort wijst een stenen vinger naar beneden: STIL. Kanselier Wijsneus wees ooit en het werd stil. Zijn ring heb jij.",
  [D("meld", meld("ring2"), 1, "Leg de Keizersring van de Wijsvinger (uit De Wijstoren, zone 7) in de lege vatting van De Wijsvingerpoort in de tweede muur",
     plek="poi:zone11_vatting_2"),
   D("gebied", "zone11_grauwhoven", 1, "Loop door De Wijsvingerpoort de stad Grauwhoven in", plek="gebied:zone11_grauwhoven"),
   D("geheim", "teller:zone11_roze_krijt", 5, "Volg vijf roze krijtpijltjes door Grauwhoven (heel klein, laag, waar een Mika nooit kijkt; rechtsklik erop)",
     plek="poi:zone11_roze_krijt_1"),
   D("meld", meld("kelderluik"), 1, "Klop op het kelderluik met het verfspatje, achter de oude bakkerij van Grauwhoven", plek="poi:zone11_kelderluik"),
   D("kampvuur", "zone11_kleurkelder", 1, "Steek het kampvuur aan in De Kleurkelder", plek="poi:zone11_kampvuur_kleurkelder"),
   D("praat", "zone11_kwast", 1, "Praat met Moeder Kwast in De Kleurkelder")],
  ["Volg het roze krijt, zei ik. Eerst de muur. Daar zit een vinger boven de poort. Hij wijst naar beneden. Ik heb een hekel aan vingers die wijzen.",
   "Heb je de ring van de wijsvinger? Van die kanselier die alles stil wees? Leg hem in de vatting. Dan wijst hij hopelijk ergens anders heen."],
  "De Wijsvingerpoort, de stille stad, het roze krijt, De Kleurkelder.",
  ["(een oude guh met verf tot aan haar ellebogen; om haar heen honderden potjes, elk met een kleur; het enige licht komt van de potjes zelf) Dicht die deur. Kleur lekt.",
   "Toen de Mika's de stad grijs verfden, heb ik alles bewaard. Elke kleur die er was. Het rood van de bakkerij. Het geel van de school. Het blauw van de jurk "
   "van mevrouw Pommel. Ik heb ze van de muren gekrabd, voor ze er overheen kwamen. Potje voor potje.",
   "Ik wacht tot het mag. Het mag nooit. Er is een formulier voor nodig. Formulier Nul. Niemand heeft het ooit gezien.",
   "(ze kijkt naar je harnas) Jij hebt kleur aan. Hoe kom je daar zo bij? Zonder formulier?"],
  munten=45000, lv=96, na=[HQ[7]], inleveren="zone11_kwast")

Q(HQ[9], "hoofd", "zone11_kwast", "Formulier Nul",
  "In Grauwhoven heb je voor alles een stempel nodig. Voor de stempel een formulier. Voor het formulier een stempel. Iedereen zoekt Formulier Nul: "
  "het formulier waar het allemaal mee begon. Juffrouw Stoffer is er al, in het archief van het Stempelpaleis. Natuurlijk is ze er al.",
  [D("gebied", "zone11_loket", 1, "Ga naar Het Grote Loket in Grauwhoven", plek="gebied:zone11_loket"),
   D("meld", meld("loket"), 1, "Vraag Formulier Nul aan bij Loketklerk Leerdammer (het Stempelspel aan Het Grote Loket)", plek="poi:zone11_stempelspel"),
   D("meld", meld("koekje_klerk"), 1, "Leerdammer gaat dicht. Geef hem door het luikje iets, wat je wil (klik op hem)", plek="npc:zone11_leerdammer"),
   D("gebied", "zone11_stempelpaleis", 1, "Ga met zijn GOEDGEKEURD naar Het Stempelpaleis", plek="gebied:zone11_stempelpaleis"),
   D("praat", "zone11_stoffer", 1, "Vind Juffrouw Stoffer in het archief van Het Stempelpaleis (ze zit op een ladder van dertig meter)"),
   D("meld", meld("aanvraag_een"), 1, "Lees de oudste aanvraag van het Keizerrijk, helemaal onderin het archief van Het Stempelpaleis", plek="poi:zone11_aanvraag_een"),
   D("praat", "zone11_stoffer", 1, "Praat met Juffrouw Stoffer in het archief")],
  ["Formulier Nul. Iedereen wil het. Wie het heeft, mag alles. Kleur ook. Zegt men.",
   "Begin bij het loket. Leerdammer. Hij zegt volgende. Dat zegt hij altijd. Laat je niet wegsturen. Of wel. Dan kom je terug. Zo werkt het hier."],
  "Het Grote Loket, de stempels, het archief, Aanvraag Nummer Eén.",
  [vt("(ze schrijft heel lang in haar boekje. Ze zegt niks.)"),
   "Ik ben bibliothecaresse. Ik schrijf het alleen op.",
   "Maar ik heb ook iets anders gevonden. Een order van het hof. Morgen komt de hofschrijver zelf naar de stad. Om iets voor te lezen. Op het plein. Het heeft "
   "te maken met \"twee nullen\". En met de Grijpers."],
  munten=48000, lv=97, na=[HQ[8]], inleveren="zone11_stoffer",
  praat={"zone11_stoffer": [
      "(van boven) PAS OP DE LADDER! Die is... (ze kijkt naar beneden) ...niet negenhonderd jaar oud. Zes. Maar toch.",
      "Ik volgde het kaartje uit De Diepe Mijn. Het kaartje wees naar de rand. Toen een stad. Toen een paleis vol papier. Ik ben in de hemel. Een grijze, maar toch.",
      "Weet je wat er in dit archief ligt? Alles wat iemand ooit gevraagd heeft. Elke aanvraag van het hele rijk. Ze zijn allemaal afgewezen. Ik heb ze geteld. "
      "Ik ben gestopt bij een miljoen. Er was er niet één goedgekeurd. Tot vandaag. (ze kijkt naar je stempel) O. Gefeliciteerd.",
      "Maar kijk. Hier. Helemaal onderin. Nummer één."]})

Q(HQ[10], "hoofd", "zone11_stoffer", "De hofschrijver",
  "Hofschrijver Krabbel, het piepkleine Mika'tje met de veel te grote ganzenveer, komt naar het Plein van de Wachtrij om een besluit van de Keizer voor "
  "te lezen. Hij heeft het rapport over alles bij zich. En hij wil het niet voorlezen.",
  [D("gebied", "zone11_wachtrijplein", 1, "Ga naar het Plein van de Wachtrij in Grauwhoven (sluit achteraan aan; het mag, het hoeft niet)", plek="gebied:zone11_wachtrijplein"),
   D("meld", meld("besluit"), 1, "Luister naar het besluit bij het beeld van de Keizer op het Plein van de Wachtrij", plek="poi:zone11_beeld_keizer"),
   D("meld", meld("achtervolging"), 1, "Krabbel vlucht: ren hem achterna over de daken van Grauwhoven, naar het oosten van het plein", plek="poi:zone11_dak_krabbel"),
   D("verzamel", item("rapportblad"), 5, "Raap vijf bladen op die uit de tas van Krabbel waaien, op de straten en daken rond het Plein van de Wachtrij",
     plek="poi:zone11_rapportblad_1"),
   D("meld", meld("tas"), 1, "Pak de rapportentas die aan een toeter blijft hangen", plek="poi:zone11_toeter_tas"),
   D("praat", "zone11_kwast", 1, "Ga terug naar Moeder Kwast in De Kleurkelder")],
  ["Het plein. Daar staat een rij. Al veertig jaar. Sluit achteraan aan, dan valt niemand iets op. Behalve dat je kleur hebt. Doe een jas aan.",
   "En luister goed. Ik wil het opschrijven. Ik kan het niet zelf gaan horen: ik zit op een ladder."],
  "Het Plein van de Wachtrij, het besluit, een achtervolging over de daken, de rapportentas.",
  [vt("Moeder Kwast leest een briefje: \"Lieve Keizer, wil je ook een tekening? Ik heb er een van een koe. Groetjes, Pommeltje, 6 jaar.\""),
   "Ze hebben hem geschreven. De kinderen. Al die jaren. En hij heeft ze nooit gekregen.",
   "(ze zet het briefje heel voorzichtig in een leeg potje) Morgen leest de Omroep het besluit voor in de hele stad. Door elke toeter. Dan is iedereen weer stil. "
   "Tenzij... de Omroep iets anders voorleest."],
  munten=48000, lv=97, na=[HQ[9]], inleveren="zone11_kwast")

Q(HQ[11], "hoofd", "zone11_kwast", "Het liedje van Mo",
  "De Omroeptoren stuurt de stem van de Keizer naar elke toeter van de stad. Toetermeester Halloumi zit aan de knoppen. Kanselier Wijsneus was ooit de stem "
  "van de Omroep; toen jij hem opvrolijkte, speelden de toeters van de Wijstoren het liedje van Muzikant Mo. Dat liedje ken jij nog. De stad niet.",
  [D("meld", meld("posters"), 1, "Plak onderweg naar De Omroeptoren tien posters over met tekeningen uit De Kleurkelder (Posterplakken op het Plein van de Wachtrij)",
     plek="poi:zone11_posterplein_1"),
   D("gebied", "zone11_omroeptoren", 1, "Klim De Omroeptoren op (trappen, elke twintig treden een overloop)", plek="gebied:zone11_omroeptoren"),
   D("praat", "zone11_halloumi", 1, "Praat met Toetermeester Halloumi boven in De Omroeptoren"),
   D("meld", meld("liedje"), 1, "Speel het liedje van Muzikant Mo in de grote toeter boven in De Omroeptoren", plek="poi:zone11_grote_toeter"),
   D("meld", meld("kleur_open"), 1, "Ga naar beneden en help Moeder Kwast de potjes open te doen in De Kleurkelder", plek="poi:zone11_potjes"),
   D("praat", "zone11_kwast", 1, "Praat met Moeder Kwast in De Kleurkelder")],
  ["Neem deze tekeningen mee. Kindertekeningen. Ik heb ze in potjes bewaard, opgerold. Plak ze over de posters op het plein. MAGER IS MOOI. Niet meer.",
   "En dan de toren op. Halloumi zit daar. Hij praat niet. Hij piept. Zeg hem dat je een liedje kent."],
  "De Omroeptoren, Halloumi, het liedje, De Kleurkelder.",
  ["Alle potjes. Leeg. (ze lacht, ze is helemaal blauw) Weet je hoe lang ik die bewaard heb? En nu is alles weer... het is weer gewoon de bakkerij. Rood. "
   "Wat een gewone kleur. Wat een prachtige gewone kleur.",
   "(ze geeft je een penseel) De laatste muur. Daar kan ik niet bij. Daarachter is het nooit anders dan grauw geweest. De trap naar boven. En bovenaan... hij."],
  munten=60000, lv=98, na=[HQ[10]], actie_klaar="zone11_scene:troonzaal11_3",
  praat={"zone11_halloumi": [
      "(een stevige witte Mika die piept als hij beweegt, met een koptelefoon zo groot als twee pannen) Piep. Wie bent u? Piep. U mag hier niet zijn. Ik zit hier "
      "alleen. Altijd. Ik praat niet. Ik zet de stem aan. De stem van de Keizer.",
      jij("Wat zegt hij?"),
      "Delen is dom. Stil is snel. Wacht op uw beurt. Al veertig jaar. Hetzelfde bandje. Piep. Ik ken het uit mijn hoofd. Ik droom het. (heel zacht) Ik heb een hekel aan dat bandje."]})

# ===== ring IV: De Hongertrappen (lv 98-99) ======================================================================================
Q(HQ[12], "hoofd", "zone11_kwast", "Een te dunne ring",
  "Muur 3 heeft een poort met een kaasje erin gebeiteld. Het slot is voor de ring van de Lange Vinger: Generaal Brie van Bluf. Hij gaf hem je zelf, in het "
  "Ridderrijk, met een traan. Zijn ring is te dun. Hij heeft hem jaren opgepoetst, tot er bijna niks meer van over was. Past hij nog?",
  [D("meld", meld("ring3"), 1, "Leg de Keizersring van de Lange Vinger (die Generaal Brie je gaf in het Ridderrijk, zone 8) in de lege vatting van De Lange-Vingerpoort",
     plek="poi:zone11_vatting_3"),
   D("gebied", "zone11_hongertrappen", 1, "Loop door De Lange-Vingerpoort en begin aan De Hongertrappen", plek="gebied:zone11_hongertrappen"),
   D("meld", meld("overloop"), 3, "Rust op de eerste drie overlopen van De Hongertrappen (op elke overloop staat een lege offerschaal)", plek="poi:zone11_offerschaal_1"),
   D("kampvuur", "zone11_laatste_tree", 1, "Steek het kampvuur aan van Kamp Laatste Tree, op een overloop aan de zuidkant van de trap",
     plek="poi:zone11_kampvuur_laatste_tree"),
   D("praat", "zone11_nogsteeds", 1, "Praat met Wachter Nogsteeds in Kamp Laatste Tree")],
  ["De laatste muur waar ik iets van weet. Daar zit een kaasje in de poort gebeiteld. Kaas. Natuurlijk.",
   "De ring van de generaal is dun, zeggen ze. Opgepoetst tot op het bot. Probeer het. Een dunne ring is ook een ring."],
  "De Lange-Vingerpoort, de onderste treden, Kamp Laatste Tree, Wachter Nogsteeds.",
  ["(rechtop, zonder speer, met een sok van Knus over elk oor) Halt. Wie. Daar. ...Ach. Jij. Ik herken je. Ik herken bijna niemand, maar jou wel.",
   "Ik ben gekomen omdat hier een deur is. Daarboven. De grootste deur die er is. Er moet iemand naar kijken. Dat kan ik. Ik heb negenhonderd jaar naar een "
   "deur gekeken. Ik ben er heel goed in.",
   "(lager) En er is iets anders. Ik hoor iets. Dat malen. Dat spinnen. Ik ken het. Ik weet niet waarvan. Van heel lang geleden. Van onder een tafel."],
  munten=48000, lv=98, na=[HQ[11]], inleveren="zone11_nogsteeds")

Q(HQ[13], "hoofd", "zone11_nogsteeds", "Duizend treden",
  "Duizend treden naar de Burcht, met op elke honderdste een overloop en een lege offerschaal. Wie omhoog wil, moet iets afgeven. Uitgeholde Wachters staan "
  "op de treden. Magere Blubs liggen op de overlopen en wachten op iets wat nooit komt.",
  [D("opvrolijk", mob("holle_wachter"), 6, "Vrolijk zes Holle Wachters op, op de treden van De Hongertrappen", plek="gebied:zone11_trappen"),
   D("meld", meld("voer_blub"), 6, "Geef zes magere Blubs op de overlopen van De Hongertrappen een knabbel", plek="gebied:zone11_trappen"),
   D("meld", meld("offerschaal"), 5, "Leg in vijf lege offerschalen op de overlopen iets neer om te geven, niet om af te geven (rechtsklik op de schaal)",
     plek="poi:zone11_offerschaal_1"),
   D("gebied", "zone11_laatste_trede", 1, "Ga op de laatste trede staan, voor De Duimpoort", plek="gebied:zone11_laatste_trede"),
   D("meld", meld("herinnering"), 1, "Blijf even op de laatste trede staan", plek="poi:zone11_laatste_trede"),
   D("praat", "zone11_nogsteeds", 1, "Ga terug naar Wachter Nogsteeds in Kamp Laatste Tree")],
  ["Duizend treden. Ik heb ze geteld. Negenhonderdnegenennegentig. Eén zit er dubbel in. Die laatste. Daar wacht iets.",
   "Op elke overloop staat een schaal. AFGIFTE, staat erin. Leg er iets in. Niet omdat het moet. Omdat het kan."],
  "De trap, de Holle Wachters, magere Blubs, de offerschalen, de laatste trede.",
  [vt("Nogsteeds heeft het ook gezien. Hij heeft zijn ogen dicht."),
   "Dat katje. Onder de tafel. Kruimels. Nooit dank je.",
   "(lange stilte) Ik had hem een kruimel moeten geven. Eén. Ik was een wachter. Wachters geven niks. Ze staan.",
   "Boven, bij de poort, zitten de Grijpers in hun kazerne. Ze pakken iedereen die te vrolijk is. Ze hebben er heel veel gepakt. Uit alle landen. Al eeuwen. Ga kijken waar ze zijn."],
  munten=52000, lv=98, na=[HQ[12]])

Q(HQ[14], "hoofd", "zone11_nogsteeds", "Een volle haak",
  "De Grijpers zijn de lange, magere hofwachters van de Keizer, met grijphaken. Ze haalden Graaf Piepvel weg en nog veel meer. In de Grijpkazerne zitten "
  "de gegrepen guhs. Een grijphaak kan maar één ding: grijpen. Maar een volle haak kan niet grijpen.",
  [D("gebied", "zone11_kazerne", 1, "Ga De Grijpkazerne in, boven aan De Hongertrappen (de poort staat open: niemand ging ooit vrijwillig naar binnen)",
     plek="gebied:zone11_kazerne"),
   D("meld", meld("volle_haak"), 8, "Hang iets in de haak van acht Grijpers in De Grijpkazerne (een gave uit je Geefmandje): ze kunnen niet meer grijpen",
     plek="gebied:zone11_kazerne"),
   D("meld", meld("voer_gegrepen_guh"), 10, "Bevrijd tien gegrepen guhs uit de hangkooien van De Grijpkazerne: geef ze iets warms", plek="gebied:zone11_kazerne"),
   D("praat", "zone11_manchego", 1, "Praat met Grijpsergeant Manchego in De Grijpkazerne"),
   D("meld", meld("kazerne_open"), 1, "Doe de grote kazernedeuren open naar de trap", plek="poi:zone11_kazernedeur"),
   D("praat", "zone11_nogsteeds", 1, "Ga terug naar Wachter Nogsteeds in Kamp Laatste Tree")],
  ["Een grijphaak grijpt. Dat is alles wat hij kan. Maar als er al iets in zit... Hendel zegt: geef ze iets. Het Geefmandje. Koekjes, sokken, bloemen.",
   "Ik ga niet mee. Ik kijk. Naar de deur. Daar ben ik goed in."],
  "De Grijpkazerne, Grijpsergeant Manchego, de gegrepen guhs.",
  ["De trap is groen. Duizend treden, groen. Ik heb niet geweten dat je een trap kon laten bloeien.",
   "Boven is de laatste poort. Er staat een duimafdruk op, van steen, zo groot als een huis. Hij lijkt op iemand die je kent."],
  munten=60000, lv=99, na=[HQ[13]], actie_klaar="zone11_scene:troonzaal11_4",
  praat={"zone11_manchego": [
      "(een lange Mika, mager als een hark, met een haak aan elke hand en een derde op zijn helm, voor de zekerheid) Ik grijp. Al driehonderd jaar. Ik ben er goed in. "
      "Ik heb de Pink gegrepen. Ik heb een hele zwevende stad bijna gegrepen. Niet helemaal.",
      "(hij kijkt naar zijn haken, die allemaal vol hangen met sokken) En nu kan ik niks meer. Niemand heeft ooit iets in mijn haak gelegd. Ik wist niet dat dat kon. "
      "Het is... zwaar. Op een goede manier.",
      "De Pink zit boven. In de Kale Kerker. In de Burcht. Hij is zijn cape kwijt, en zijn haar, en zijn moed. De Keizer bewaart alles wat hij pakt. Hij gooit nooit "
      "iets weg. Ook niet wat hij niet meer wil."]})

Q(HQ[15], "hoofd", "zone11_nogsteeds", "De laatste duim",
  "De Duimpoort is de poort van Burcht Nooitgenoeg. Op de deuren zit een stenen zegel: een reuzenduimafdruk, zo groot als een huis, die hem dichtdrukt. De Keizer "
  "liet hem hakken naar het voorbeeld van zijn trouwste Vinger. De echte Duim houdt nu een andere deur open. Of niet?",
  [D("gebied", "zone11_poort4", 1, "Ga naar De Duimpoort, boven aan De Hongertrappen", plek="gebied:zone11_poort4"),
   D("meld", meld("ring4"), 1, "Leg de Keizersring van de Duim (uit De Grote Pers, zone 10) in de lege vatting van De Duimpoort", plek="poi:zone11_vatting_4"),
   D("praat", "zone11_drukduim", 1, "Praat met Maarschalk Drukduim in De Duimpoort"),
   D("praat", "zone11_fluister", 1, "Meld je bij Verzetsheraut Fluister in De Poortkamer, achter De Duimpoort")],
  ["De laatste poort. Er zit een duim op. Van steen. Ik heb negenhonderd jaar naar een deur gekeken. Deze is de grootste. Ik ga hem niet openkijken. Dat moet jij doen.",
   "Heb je de ring van de Duim? Uit de Pers? Leg hem in de vatting. En dan... we zien wel. Ik kijk."],
  "De Duimpoort, de ring van de Duim, Maarschalk Drukduim, de raid.",
  ["(fluisterend) Welkom bij de Burcht. Een tot tien. Vier delen. Het hof, de loketten, de kerker, de troondeur. Ga op het kussen staan.",
   "(fluisterend) Knus heeft voor iedereen een sjaal gebreid. Hij is grauw. Met een rode draad. Dat moest, voor de vermomming."],
  munten=52000, lv=99, na=[HQ[14]], inleveren="zone11_fluister", actie_klaar="zone11_raid:open",
  praat={"zone11_drukduim": [
      "(twee sokken over zijn duimen, met vijf echte vingers eronder; hij houdt de poort open met zijn schouder) Klepje. Houdt. De Grenspoort. Hij ziet. Niks. Dat is. Goed. Voor een deur.",
      "Die. Afdruk. Was. Van steen. Hij leek. Op mij. Hij was. Niet. Mij. Ik. Kies.",
      "Binnen. Is het hof. En de Grijpers. Die het niet. Gehoord hebben. Ga. Met vrienden. Ik. Hou. Hem open. Zo lang. Als nodig. Ik ben. Er goed in. Nu.",
      "(heel zacht) En daarna. Ga je. Alleen. Naar beneden. Naar hem. Dat. Moet zo. Hij heeft. Nooit iets. Gekregen. Van een groep. Alleen. Van niemand."]})

# ===== the finale and home (lv 100) ==============================================================================================
Q(HQ[16], "hoofd", "zone11_fluister", "Het enige wat hij nooit kreeg",
  "Achter de troondeur ligt een balkon boven de Lege Schaal. Een kom zo groot als een meer. Eromheen ligt hij: de Keizer, opgerold, zo lang als een bergketen, "
  "met een kroontje dat veel te klein is. Hij heeft eeuwen gepakt. De Schaal is nog nooit vol geweest. Je gaat alleen naar beneden. Zo moet het.",
  [D("meld", meld("raid_klaar"), 1, "Bestorm met je vrienden (of heel dapper alleen) Het Hof van Nooitgenoeg: ga in De Poortkamer op het kussen staan bij Verzetsheraut Fluister",
     plek="npc:zone11_fluister"),
   D("praat", "zone11_krabbel", 1, "Krabbel wacht in De Poortkamer bij de trap naar beneden. Hij heeft geen rapport bij zich"),
   D("meld", meld("finale_klaar"), 1, "Daal alleen af in De Lege Schaal en geef hem wat je hebt (de trap naar beneden in De Poortkamer)", plek="poi:zone11_finale_ingang"),
   D("praat", "zone11_krabbel", 1, "Ga terug naar Hofschrijver Krabbel in De Poortkamer")],
  ["(fluisterend) Eerst het hof. Met je vrienden. Zij gaan mee tot de troondeur. Daarna... (ze fluistert nog zachter) ...daarna ga je alleen.",
   "(fluisterend) Krabbel wacht achter de deur. Hij beeft. Hij heeft geen rapport bij zich. Dat heeft hij nog nooit gehad."],
  "Het balkon, de Schaal, de Keizer, het Oog, de pluiskoek.",
  ["Ik moet een rapport schrijven. (hij kijkt naar zijn gebroken veer; hij pakt een kleurpotlood uit de tas met kinderbriefjes) Meterstand. (hij schrijft heel groot) VOL.",
   "(dan, kleiner) Mag ik die briefjes houden? Ik wil ze bezorgen. Ik weet nu waar hij woont. Ongeveer."],
  munten=60000, lv=100, na=[HQ[15]], inleveren="zone11_krabbel", actie_klaar="start:zone11_hq18_thuis",
  praat={"zone11_krabbel": [
      "(piepklein, zonder veer; hij heeft hem gebroken) Ik heb geen rapport. Ik heb er nooit een gehad dat goed nieuws was. Ik wilde er altijd een. Eén.",
      "Hij zit beneden. Hij wacht. Hij weet niet waarop. Ik denk dat hij het zelf ook niet weet.",
      "(hij geeft je iets) Hier. Dit lag in mijn tas. Bij de briefjes. Hij is van jou, denk ik. Hij lag al... heel lang... in jouw tas eigenlijk. Ik heb hem alleen gevonden.",
      vt("Het is de pluiskoek van Kok Knapperkorst. Een beetje zwart aan de onderkant.")]})

Q(HQ[17], "hoofd", "zone11_krabbel", "Wie wil er nog?",
  "De Schaal is vol, het Oog is roze, het spinnen is zacht. En Vahoegje is ineens heel groot.",
  [D("meld", meld("vahoegje"), 1, "Kijk hoe Vahoegje zwemt in de volle Schaal (op het troonbalkon)", plek="poi:zone11_troonbalkon"),
   D("meld", meld("vleugels"), 1, "Luister naar Vahoegnir op de rand van de Schaal", plek="poi:zone11_troonbalkon"),
   D("meld", meld("rit"), 1, "Rij op Vahoegje De Hongertrappen af naar Kamp Laatste Tree (voel hoe snel hij is)", plek="poi:zone11_laatste_tree"),
   D("meld", meld("bloeiwegen"), 1, "Vahoegnir draagt jullie één keer naar het westen, vanaf Kamp Laatste Tree", plek="poi:zone11_laatste_tree"),
   D("gebied", "zone10_onderdak", 1, "Ze zet je af bij Onderdak, in De Holle Berg (Knus is laat met je verwelkomen; zij is nooit laat)", plek="gebied:zone10_onderdak"),
   D("praat", "kok", 1, "Ga naar Kok Knapperkorst op Knuffelkamp (met het luchtschip, zoals altijd)")],
  [vt("Vahoegje springt van de rand. Hij wil iets laten zien.")],
  "Vahoegje als rijdier, de vleugelregel, De Bloeiwegen, het westen, Knuffelkamp.",
  ["Daar ben je! Wat ben je groot geworden. En je draak ook. Ga zitten. Hier, een warme pluiskoek.",
   jij("Ik heb de vorige weggegeven."),
   "Goed zo. Daar zijn ze voor. (ze knipoogt) Ze zijn een beetje zwart aan de onderkant. Dat hoort zo."],
  munten=40000, lv=100, na=[HQ[16]], inleveren="kok", auto=True, actie_aanname="zone11_thuis", actie_klaar="zone11_klaar")


# ===== xp (VERHAAL11 4; SPELEN11 11.2: 13.500 x the ratio, Beloningen x1,35 for the main line) ==================================
_BASIS = 13500
_VERHOUDING = [1.0, 1.0, 1.0, 1.6, 1.0, 1.1, 1.1, 1.7, 1.0, 1.2, 1.2, 1.8, 1.0, 1.3, 1.8, 1.0, 2.5, 0.5]
HOOFD_XP = {HQ[i]: round(_BASIS * f / 100) * 100 for i, f in enumerate(_VERHOUDING)}
for _q in QUESTS:
    _q["beloning"]["xp"] = HOOFD_XP[_q["id"]]
