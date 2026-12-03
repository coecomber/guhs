"""Zone 8 Het Ridderrijk, slice verhaal: the 43 quests (VERHAAL 3, 5, 6, 7, 9b). Read by tools/features/vadsrijk_z8verhaal.py.
D(type, doel, n, text, bron, kans, plek): text = WHAT + WHO + WHERE; plek = where the tracker points.
Levels are advice (the continent has no level lock); "na" = only zone-8 quests or z5_hq10_stormrand.
"""
QUESTS = []
NA = "z5_hq10_stormrand"


def D(soort, doel, n, tekst, bron="", kans=0.0, plek=""):
    if not plek:
        plek = "npc:" + doel if soort == "praat" else doel if doel.startswith("poi:") else ""
    return dict(soort=soort, doel=doel, n=n, tekst=tekst, bron=bron, kans=kans, plek=plek)


def Q(id, soort, gever, titel, tekst, doelen, aanbod, bezig, klaar, munten=0, items=(), loot="", lv=74, na=(), inleveren=None,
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
    return "guhs:vr_z8_npc_" + id


def mob(*namen):
    return "|".join("guhs:vr_z8_mob_" + n for n in namen)


def doe(*acties):
    """Several quest actions in a row (Z8Verhaal registers "z8_doe": parts split on '+')."""
    return "z8_doe:" + "+".join(acties) if len(acties) > 1 else acties[0]


KNECHTEN = ("piekenier", "schilddrager", "plopschutter", "trommelaar")
HQ = ["z8_hq01_inschrijving", "z8_hq02a_hert", "z8_hq02b_zwaan", "z8_hq02c_beer", "z8_hq03_toernooi", "z8_hq04_finale", "z8_hq05_ronde_tafel"]
DRIE = HQ[1:4]

# ===== the main line "Het Eeuwige Toernooi" ======================================================================================
Q(HQ[0], "hoofd", "z8_trompetje_poort", "De Inschrijving",
  "Over de heide klinkt een valse trompet. Onder een poortboog vol vaandels staat een heraut die iedereen aankondigt die langskomt, en "
  "altijd verkeerd. In het Ridderrijk is een toernooi bezig. Al driehonderd jaar. Er is nog plek.",
  [D("meld", "z8:vadskeuring", 1, "Ga op de weegschaal staan onder de poortboog aan de rand van het Hertenbos", plek="poi:z8_weegschaal"),
   D("gebied", "z8_driesprong", 1, "Volg de weg langs Het Gewei naar De Driesprong, de herberg en het marktje ten zuiden van Het Grote Toernooiveld",
     plek="poi:z8_driesprong"),
   D("kampvuur", "z8_driesprong", 1, "Steek het kampvuur van De Driesprong aan", plek="poi:z8_kampvuur_driesprong"),
   D("praat", "z8_uilke", 1, "Meld je bij Scheidsrechter Uilke onder het scorebord, naast de reuzentaart midden op Het Grote Toernooiveld"),
   D("meld", "z8:vier_tenten", 1, "Kijk wie er allemaal om jou vechten (heel beleefd) bij de vier tenten rond de taart", plek="poi:z8_taart_midden"),
   D("praat", "z8_brie", 1, "Maak kennis met Ridder Brie von Bluf bij de zwart-witte arena, zuidoost van de taart"),
   D("praat", "z8_uilke", 1, "Ga terug naar Scheidsrechter Uilke voor je inschrijving")],
  ["TETTERETET! Dames en heren! Daar komt hij aan! De nieuwe... kapstok!",
   jij("Ik ben een ridder."),
   "Een ridder! Dat zei ik. Een kapstok met een zwaard. Ik ben Trompetje, de heraut. Ik kondig iedereen aan. Mijn trompet zit recht voor mijn "
   "oren, dus ik hoor niet zo goed wie.",
   "Dit is het Ridderrijk. Vier burchten, één toernooi, en nog plek op de lijst. Maar eerst de keuring. Lees de boog maar."],
  "De vadskeuring bij de poort, De Driesprong, scheidsrechter Uilke, en de vier tenten.",
  ["Zo. Welke orde wordt het? Ik zet een kruisje bij... zzz ...bij... zzz",
   "Hm? Kijk eens aan. Drie kruisjes. Bij de Hert, bij de Zwaan en bij de Beer. En daaronder een lange streep tot aan de rand, over iets heen. "
   "Daar zal ik gezakt zijn.",
   jij("Dus ik hoor nu bij alle drie?"),
   "Wat geschreven is, is geschreven. Nooit gebeurd, in driehonderd jaar. Nou ja, ik heb niet alles gezien. Ik had mijn ogen dicht.",
   "Nu moet je nog wel geridderd worden. Drie keer. Neem een kussentje mee voor je schouders. Van de Knuffelorde ben je er ook al een. "
   "Straks ben je meer ridder dan schouder."],
  munten=62000, lv=74, na=[NA], inleveren="z8_uilke",
  praat={"z8_uilke": [
      "Hm? Ja. Wakker. Ik was wakker. Ik ben Uilke, scheidsrechter. Ik houd de stand bij van het Eeuwige Toernooi.",
      jij("Wat is de stand?"),
      "De stand. Ja. Na driehonderd jaar is de stand... zzz",
      "...hm? Juist. Wie nieuw is, moet een orde kiezen. Kijk maar even bij de tenten. Dan schrijf ik je in. Ik heb net inkt. Verse. Van vorig jaar."],
         "z8_brie": [
      "(holle stem) Gegroet. Ik ben Ridder Brie von Bluf. Van de Orde van de Das. Ik ben zeer vadsig. Kijk. Ik leun.",
      jij("Wilt u een knabbel?"),
      "(holle stem) Een knabbel. Heerlijk. Ik bewaar hem voor later. (hij laat de knabbel in zijn helm vallen: tik tik tik tok)",
      "(holle stem, friemelt aan een medaille) Vorig jaar won ik alles. Met één arm. Slapend. Op een heel klein paard. Wij zien elkaar in de "
      "finale. Ik verheug mij. Lui."]})

Q(HQ[1], "hoofd", "z8_twijg", "De stille ridderslag",
  "Heer Loof van de Orde van de Hert is zo verlegen dat hij alleen met bomen praat. Wie ridder van de Hert wil worden, moet leren luisteren. "
  "Dat is moeilijk, want er valt bijna niets te horen.",
  [D("praat", "z8_mikpunt", 1, "Vraag Boogmeester Mikpunt op de schietvloer van Het Gewei (het onderste platform, boven het linkeroor) hoe je stil wordt"),
   D("meld", "z8:stille_boom", 1, "Ga zitten bij de Stille Boom aan de voet van de hertenkop en zeg tien tellen niets (sta helemaal stil)",
     plek="poi:z8_stilleboom"),
   D("opvrolijk", mob("bokje", "stekelvark"), 4, "Vrolijk 4 bosdieren op in het Hertenbos, buiten de palissade (Bokkige Bokjes en Nurkse Stekelvarkens: "
     "ze dragen een grauwe medaille)", plek="gebied:z8_hertenbos"),
   D("gebied", "poi:z8_vliegbaan_1", 1, "Klim in het gewei naar de vliegbaan en suis van top naar top, naar de geweizaal"),
   D("praat", "z8_loof", 1, "Praat met Heer Loof in de geweizaal. Of met de boom naast hem. Dat is hetzelfde")],
  ["Ssst, welkom. Ik ben Twijg. Ik praat voor Heer Loof. Hij praat tegen de boom, de boom ritselt tegen mij, en ik zeg het door. Soms raakt er "
   "iets kwijt.",
   "Hij zegt dat je dapper bent. Of 'kaal'. Dat ritselt bijna eender.",
   "Ons kasteel kijkt dag en nacht naar het toernooi. Het knippert nooit. Dat is ook een soort luisteren.",
   "Leer eerst stil zijn. Mikpunt helpt je. Hij staat boven het linkeroor. Het zijne. Nee, zijn andere linkeroor. Hij mist nooit, behalve als "
   "er iemand kijkt."],
  "Boogmeester Mikpunt, de Stille Boom, vier bosdieren met een medaille, de vliegbaan tussen de geweitoppen, en de geweizaal.",
  ["(tegen de boom) Boom, zeg jij het? ...Nee? ...Goed dan. (heel zacht) Hoi.",
   "(zacht) Die medailles. Ik kreeg er ook één, van de Das. 'Voor het Grootste Bos.' Ik wilde hem niet. Ik vind niet dat een bos moet winnen.",
   jij("Wat heeft u ermee gedaan?"),
   "(zacht) Aan die boom daar gegeven. Hij keek zo sip. Nu wil hij de hele dag hoger zijn dan de rest. Kijk maar. Hij staat op zijn tenen.",
   "(zacht) Kniel maar. Nee wacht, ik kniel ook, anders sta ik zo alleen.",
   "(zacht) Met dit takje tik ik je op je schouder. Voelde je het? Nee? Dan was het goed.",
   "(zacht) Je bent nu Ridder van de Hert. Dat is het langste dat ik ooit gepraat heb. Ik ga even liggen, onder die struik. Dag, ridder. Dag, boom.",
   "(hij kijkt even om naar een lege stoel van twijgen) Die stoel? Die hoort bij een tafel. Een ronde. Lang geleden."],
  munten=31000, lv=75, na=[HQ[0]], inleveren="z8_loof", actie_klaar="z8_slag:hert",
  praat={"z8_mikpunt": [
      "Niet kijken! Ik schiet. (plof) ...Je keek. Stil zijn is makkelijk: ga bij de Stille Boom zitten en denk aan soep.",
      "En zachtjes met de dieren. Er lopen er een paar rond met zo'n grijs ding om hun nek. Ze willen overal de eerste zijn. Een eekhoorn duwde "
      "me van mijn eigen tak."]})

Q(HQ[2], "hoofd", "z8_satijn", "De rijmende ridderslag",
  "Hertogin Odette van Dons praat alleen op rijm. Al haar ridders ook. Haar nieuwe gedicht is uit de snavel van het slot gewaaid (dat is het "
  "keukenraam), de varende tuinzwanen op. Zonder gedicht geen ridderslag, en zonder ridderslag geen soep. Nee, dat is bij de Beer.",
  [D("gebied", "poi:z8_steiger", 1, "Ga naar de steiger bij de zuidbrug van de Zwanenburcht en vaar mee op een tuinzwaan"),
   D("geheim", "teller:z8_dichtregels", 4, "Vind de 4 weggewaaide dichtregels op de tuinzwanen rond het slot: vaar er vlak langs, ze hangen als witte papiertjes boven het water",
     plek="poi:z8_tuin_1"),
   D("meld", "z8:rijm", 1, "Maak het gedicht af bij de schrijftafel in de zwanenzaal, in de buik van de zwaan", plek="poi:z8_schrijftafel"),
   D("praat", "z8_odette", 1, "Lees het voor aan Hertogin Odette in de zwanenzaal")],
  ["Welkom aan het hof, ridder, wees niet bang.\nWij rijmen hier allemaal. Ons hele leven lang.",
   "Ons slot is een zwaan, en de stad zit vanbinnen.\nJe loopt door haar buik om aan thee te beginnen.",
   "Het waait door haar snavel, daar staat nooit iets stil.\nHaar mooiste gedicht vloog eruit, met een gil.",
   "Vier regels zijn het. Ze hangen in een heg.\nAls jij ze niet vindt, dan zijn ze... eh... foetsie. (ze bloost) Dat rijmt niet. Vertel het niet door."],
  "Vier dichtregels op de tuinzwanen, het rijm afmaken, en de zwanenzaal.",
  ["Jij vond mijn gedicht, in struik en in gras.\nWat knap dat een ridder zo handig las.",
   "Een medaille kreeg ik ook, van die heer van de Das.\n'Voor de Deftigste Hals.' Ik zet er mijn glas.",
   jij("Als onderzetter?"),
   "Precies, mijn kind, en hij zit nooit vast.\nAl kijkt mijn limonade sindsdien wat gehaast.",
   "Kniel nu, mijn ridder, en zit niet te scheef.\nIk tik met een veertje, zolang ik leef.",
   "Je bent nu een Zwaan. Houd je nek mooi recht.\nDat doet wel wat pijn, maar het staat heel echt.",
   "Die stoel van schelpen, zo leeg en zo fijn?\nDaar wacht ooit een tafel. Daar moeten wij zijn.",
   ("z8_satijn", "(zacht) Zo mooi heeft ze in jaren niet gerijmd.\nVorige week rijmde ze 'ridder' op 'slijmt'.")],
  munten=31000, lv=75, na=[HQ[0]], inleveren="z8_odette", actie_klaar="z8_slag:zwaan")

Q(HQ[3], "hoofd", "z8_omhelm", "De dikke ridderslag",
  "In De Berenkuil, de havenburcht van de Orde van de Beer, ruikt het naar soep, zout en natte vacht. Hertog Bolle Bram slaat je met liefde tot "
  "ridder. Maar eerst moet je eten. En omhelsd worden. En weer eten.",
  [D("meld", "z8:kettingbrug", 1, "Ga door de landpoort De Berenkuil in en loop de lange kettingbrug over, tussen de twee bastions boven de havenmond "
     "(hij deint: hoe zwaarder jij, hoe groter het compliment)", plek="poi:z8_kettingbrug"),
   D("meld", "z8:omhelzing", 5, "Laat je door 5 verschillende beren omhelzen op de drie terrassen (klik op ze)", plek="poi:z8_katrol_2"),
   D("opvrolijk", mob("piekenier", "schilddrager"), 5, "Jaag 5 Das-knechten weg op de helling ten noorden van de landpoort, tussen de poort en de akkers "
     "(Piekeniers en Schilddragers: ze sluipen rond met de pollepels van de keuken)", plek="gebied:z8_velden"),
   D("praat", "z8_bouillon", 1, "Breng de pollepels terug naar Tante Bouillon in de keuken op het middelste terras"),
   D("praat", "z8_bram", 1, "Schuif aan bij Hertog Bolle Bram in de donjon met de berenkop, bovenaan")],
  ["HALT! Wie daar? Een vriend? Dan moet ik je omhelzen. Een vijand? Dan ook. Zo zijn de regels.",
   "De hertog wacht op je. Al sinds het ontbijt. Dat is nog bezig.",
   "Maar er sluipen blikken knechtjes rond met onze pollepels. Wie steelt er nou een pollepel? Zonder soep?"],
  "De lange kettingbrug, vijf omhelzingen, de gestolen pollepels, en de grote zaal.",
  ["DAAR IS ZE! Of hij! Of... kom hier! (KNUFFEL) Zo. Nu weet ik wie je bent. Je bent iemand met een goede rug.",
   "ZIT! Eet! Dit is het voorgerecht. Het nagerecht. En dat daar is ook een gerecht, maar dat is Oom Bertus, die ligt te slapen.",
   jij("Kent u de Orde van de Das?"),
   "DE buren! Lieve jongens. Hun burcht lijkt net een bruidstaart. Ik heb er een hap van genomen. Hout. En ze zijn wat mager in de polsen. Ze "
   "gaven me een medaille: 'Voor de Dikste Hertog'. Taaie chocolade hoor. Ik heb er drie dagen op gekauwd.",
   "KNIEL! Hoeft niet! Blijf zitten! Ik sla je wel met een worst op de schouder, het zwaard ligt onder de taart.",
   "JE bent nu Ridder van de Beer! Dat betekent: wie honger heeft, geef je eten. Wie verdrietig is, geef je een omhelzing. Wie allebei heeft, "
   "geef je een taart in een omhelzing.",
   "ZIE je die lege stoel? Die grote? Die hoort bij de Ronde Tafel. Daar zat mijn bet-bet-bet-opa. Hij stond op om de ander voor te laten gaan. "
   "Hij staat er nog, bij wijze van spreken."],
  munten=31000, lv=76, na=[HQ[0]], inleveren="z8_bram", actie_klaar="z8_slag:beer",
  praat={"z8_bouillon": [
      "Mijn pollepels! Ze hebben er een mee geroerd in VERF! Zwart-wit!",
      "Vreemde knechtjes zijn het. Eentje stond te kwijlen bij mijn pan. Ik gaf hem een kom. Hij keek alsof het feest was. Toen rende hij weg. "
      "Met de kom."]})

Q("z8_rq_ridderpaard", "rijdier", "z8_haverbuik", "Een paard met een deukje",
  "Een ridder van drie ordes zonder paard is een wandelaar met schulden. Stalmeester Haverbuik heeft er nog één: dik, lief, en bang voor zijn "
  "eigen harnas.",
  [D("verzamel", item("haver"), 4, "Pluk 4 bosjes feesthaver (rechtsklik op de hooibosjes) op de akkers ten zuidwesten van het toernooiveld",
     plek="poi:z8_akkers"),
   D("praat", "z8_deukje", 1, "Haal het paardenharnas bij Harnassmid Deukje in De Driesprong"),
   D("meld", "z8:paard_gerust", 1, "Laat het paard aan zijn harnas wennen: klop er drie keer zachtjes op in de stal (klik op Dapper)", plek="npc:z8_dapper"),
   D("gebied", "poi:z8_lijst", 1, "Proefrit! Rij met je Ridderpaard naar de steekspelbaan"),
   D("praat", "z8_haverbuik", 1, "Rij terug naar Stalmeester Haverbuik")],
  ["Een paard? Ik heb er één. Hij heet Dapper. Hij is bang voor bladeren, hoeden, dinsdagen en zichzelf in een plas.",
   "Maar hij eet alles. En wie alles eet, heeft een groot hart. Of een grote maag. Dat zit daar vlak naast elkaar."],
  "Haver, drie stukken harnas, en een proefrit.",
  ["Moet je hem zien! Hij draagt het alsof het een deken is. Hij denkt ook dat het een deken is.",
   "Hij is van jou. Je wapenschild komt op het kleed, als je er een hebt. Vraag Verfje in het atelier. En zeg nooit 'dinsdag'."],
  munten=20000, lv=76, na=DRIE,
  praat={"z8_deukje": [
      "Harnas voor een paard? Klaar! Er zit een deuk in. Er zit in alles een deuk. Dat is mijn handtekening.",
      "Ik heb er vilt onder geplakt. Dan rammelt hij niet, dan ploft hij."]})

Q("z8_hq02d_riemleer", "zij", "z8_haverbuik", "Leer voor een dikke buik",
  "Dappers zadelriem is geknapt. Hij ademde uit. Voor een nieuwe heb je taaie bast uit het Hertenbos en vlas van de akkers nodig. (Vrijwillig: "
  "voor wie graag verzamelt, niveau 60 is fijn.)",
  [D("verzamel", item("taaie_bast"), 3, "Hak 3 stukken taaie bast van de grote bomen in het Ridderrijk (Verzamelen)", bron="houd", plek="gebied:z8_hertenbos"),
   D("verzamel", item("vlas"), 2, "Pluk 2 bosjes vlas bij de akkers van het Ridderrijk (Verzamelen)", bron="houd", plek="poi:z8_akkers")],
  ["Hij at een hooiberg. Toen zei de riem 'ping'. Ik heb hem nooit teruggevonden. De riem, niet het paard.",
   "Voor een nieuwe heb ik bast nodig die meegeeft, en vlas. Het hoeft niet. Maar het zit zoveel lekkerder."],
  "Drie taaie bast en twee vlas. Houd ze bij je.",
  ["Bast van een reuzenboom. Die rekt mee. Net als de boom, na het eten.", "Nu nog naaien. De leermeester van Naaien in De Driesprong weet hoe."],
  munten=11000, lv=76, na=["z8_rq_ridderpaard"])

Q("z8_hq02e_zadelriem", "zij", "z8_haverbuik", "De ruime zadelriem",
  "Naai een zadelriem met veel gaatjes, bij de leermeester van Naaien in De Driesprong, van je taaie bast en vlas.",
  [D("verzamel", item("zadelriem"), 1, "Naai de ruime zadelriem bij Leermeester Draadje in De Driesprong (Naaien)", plek="npc:z8_leermeester_naaien")],
  ["Draadje doet je voor hoe het moet. Veel gaatjes, zeg het erbij. Dapper heeft plannen."],
  "De ruime zadelriem naai je bij Leermeester Draadje in De Driesprong.",
  ["Twintig gaatjes! Eén voor elke maaltijd. Hij past. Nu nog wel."],
  munten=13000, lv=76, na=["z8_hq02d_riemleer"], items=[(item("ruim_zadel"), 1)], actie_klaar="z8_rijdier:ridderpaard_zadel")

Q(HQ[4], "hoofd", "z8_trompetje", "Het toernooi begint",
  "Voor het eerst in driehonderd jaar rijdt er iemand onder drie vaandels. Het hele Ridderrijk is uitgelopen. Maar er klopt iets niet aan de "
  "ridders van de Das, en hun burcht staat vanochtend dichterbij dan gisteren.",
  [D("meld", "z8spel:wapen:gemaakt", 1, "Teken je eigen wapenschild bij Schilderes Verfje in het atelier van De Driesprong", plek="npc:z8_verfje"),
   D("meld", "z8spel:steek:gespeeld", 1, "Rij een steekspel in de grote arena van de Beer, zuidwest van de taart (winnen hoeft niet, vallen mag)",
     plek="npc:z8_trompetje"),
   D("meld", "z8spel:taart:gespeeld", 1, "Doe mee aan het taartgevecht op de reuzentaart, midden op het veld (geraakt worden telt dubbel, zegt men)",
     plek="npc:z8_bavarois"),
   D("meld", "z8spel:boog:gespeeld", 1, "Schiet mee in de arena van de Hert, noordwest van de taart (elke pijl telt, ook die in de tribune)",
     plek="npc:z8_mispoes"),
   D("meld", "z8spel:zeepkist:gespeeld", 1, "Klim op de zeepkisttoren ten noorden van de taart en rij de houten achtbaan af (aankomen is genoeg, met hoeveel "
     "wielen maakt niet uit)", plek="npc:z8_badkuip"),
   D("meld", "z8:knabbeltest", 3, "Bied 3 Das-ridders rond de zwart-witte arena in het zuidoosten een knabbel aan (klik op ze) en kijk wat ze doen", plek="poi:z8_das_arena"),
   D("praat", "z8_meetlint", 1, "Vraag Landmeter Meetlint bij de tolbrug waarom hij huilt"),
   D("meld", "z8:burcht_schuift", 1, "Kijk vanaf de tolbrug naar de Dassenburcht", plek="poi:z8_tolbrug"),
   D("praat", "z8_uilke", 1, "Vertel Scheidsrechter Uilke op het veld wat je zag")],
  ["TETTERETET! Het toernooi begint! Opnieuw! Met onze nieuwe deelnemer: drie ridders op elkaar in een lange jas!",
   jij("Ik ben er maar één."),
   "Eén? Met drie vaandels? Dan heb ik me voor het eerst verteld. Ga naar Verfje voor een schild, dan weet ik tenminste wie ik aankondig."],
  "Je wapenschild, vier wedstrijden, drie Das-ridders, en een meetlint.",
  ["Een burcht die schuift? Jongen. Meisje. Ik zie zo vaak dingen schuiven. Dan blijk ik van mijn kruk te zakken.",
   jij("En ridders die geen knabbels eten?"),
   "(Uilke wordt voor het eerst echt wakker) Geen... knabbels? Geen ENE?",
   "Ik heb er niks van gezegd, vorig jaar. Ze wonnen alles. Dat mag. Maar ze JUICHTEN erbij. Een vadsje dat wint, zegt 'o jee' en deelt zijn "
   "taart. Die van hen namen de taart mee.",
   "De finale is morgen. Jij tegen Von Bluf. Kom bij me als je... zzz"],
  munten=66000, lv=77, na=DRIE + ["z8_rq_ridderpaard"], inleveren="z8_uilke",
  praat={"z8_meetlint": [
      "Mijn lint is gekrompen. Gisteren was het van de brug tot de Dassenburcht tweehonderdtwaalf passen. Vandaag tweehonderdvijf. En "
      "eergisteren... (snik)",
      "Burchten lopen niet. Dus krimpt mijn lint. Ik heb het gewassen, dat is mijn eigen schuld."]})

Q(HQ[5], "hoofd", "z8_uilke", "De finale",
  "De finale van het Eeuwige Toernooi. Aan de ene kant jij, onder drie vaandels. Aan de andere kant Ridder Brie von Bluf, die nog nooit verloren "
  "heeft. Zegt hij. Er is één ding waar hij niet tegen kan: iemand die harder opschept dan hij. En laat de Minnestreel nou net een lied over jou "
  "aan het schrijven zijn.",
  [D("praat", "z8_minnestreel", 1, "Praat met De Minnestreel op de tribune van de Beer"),
   D("praat", "z8_bouillon", 1, "Laat Tante Bouillon in De Berenkuil vertellen wat jij gedaan hebt"),
   D("praat", "z8_twijg", 1, "Laat Jonker Twijg in Het Gewei het vertellen"),
   D("praat", "z8_satijn", 1, "Laat Hofdame Satijn bij de Zwanenburcht het vertellen"),
   D("meld", "z8:finale", 1, "Ga naar de steekspelbaan en zeg tegen Heraut Trompetje dat je klaar bent (dan begint de finale)", plek="npc:z8_trompetje"),
   D("opvrolijk", mob(*KNECHTEN), 6, "Jaag 6 Das-knechten na die van het veld vluchten: over de tolbrug, op de weg naar de Dassenburcht (alle vier de "
     "soorten tellen)", plek="gebied:z8_dassenland"),
   D("praat", "z8_uilke", 1, "Praat met Scheidsrechter Uilke, die nu klaarwakker is")],
  ["Vandaag blijf ik wakker. Ik heb een mier in mijn kussen gedaan.",
   "Maar hoe win je van iemand die altijd wint? Vraag het de Minnestreel. Hij schrijft over je. Hij overdrijft een beetje. Net als de zee nat is. "
   "Een beetje."],
  "Drie heldendaden voor het lied, de finale, en een hoop blik.",
  ["Driehonderd jaar scheidsrechter. En dan zit er een kat in een blikje op mijn scorebord.",
   "Hij heeft die medailles gemaakt. Grauwe. Wie er een omdoet, wil er nog een. En dan is het nooit genoeg. Dat woord ken ik. Dat is een burcht, "
   "ver weg.",
   "Eén orde houdt die wielen niet tegen. Daar heb je er drie voor nodig. Aan één tafel. En die drie hebben al driehonderd jaar niet samen gezeten.",
   jij("Hebben ze dan ruzie?"),
   "Ruzie? Was het maar waar. Ze zijn te BELEEFD."],
  munten=70000, lv=78, na=[HQ[4]], inleveren="z8_uilke", actie_klaar="z8_onthuld",
  praat={"z8_minnestreel": [
      "(pling) Daar is mijn held! Ik heb al een lied! Luister: 'Er kwam een ridder aan, en toen viel er een berg om.'",
      jij("Er viel geen berg om."),
      "Nog niet! (pling) Ik heb drie daden nodig. Ware daden. Ik maak ze daarna wel mooier. Vraag rond bij de drie burchten."],
         "z8_bouillon": ["Wat je gedaan hebt? Je bracht mijn pollepels terug. Alle vijf. Zelfs die met het gat.",
                         ("z8_minnestreel", "(pling, van heel ver) 'Die vocht met een leger van lepels, zo hoog als een huis!'")],
         "z8_twijg": ["Je was tien tellen stil. De boom heeft het er nog over.",
                      ("z8_minnestreel", "(pling, van heel ver) 'Die zweeg er zo hard dat het bos ervan boog!'")],
         "z8_satijn": ["Vier regels vond je, in een heg vol met sneeuw.\nNou ja, het was blaadjes. Maar 'sneeuw' rijmt op 'leeuw'.",
                       ("z8_minnestreel", "(pling, van heel ver) 'Die trok een gedicht uit de bek van een leeuw!'")]})

Q(HQ[6], "hoofd", "z8_uilke", "De Ronde Tafel",
  "Onder De Kroonruïne staat de Ronde Tafel nog, met drie lege plekken en op de schaal de allerlaatste knabbel. Het Lege Harnas van Koning "
  "Guhrthur houdt er de wacht. Het laat niemand zitten, want niemand zit als eerste. Breng Hert, Zwaan en Beer bij elkaar, voor de burcht "
  "terugkomt.",
  [D("praat", "z8_bram", 1, "Vraag Hertog Bolle Bram in De Berenkuil om naar de Ronde Tafel te komen"),
   D("praat", "z8_odette", 1, "Vraag Hertogin Odette in de Zwanenburcht"),
   D("praat", "z8_loof", 1, "Vraag Heer Loof in Het Gewei (of zijn boom)"),
   D("gebied", "poi:z8_kroonruine", 1, "Ga naar De Kroonruïne, ten oosten van De Driesprong"),
   D("meld", "z8:kerker_klaar", 1, "Daal af en vrolijk Het Lege Harnas op (een kerker: neem vrienden mee)", plek="poi:z8_kroonruine"),
   D("meld", "z8:tafel", 1, "Ga als eerste zitten aan de Ronde Tafel", plek="poi:z8_ronde_tafel"),
   D("praat", "z8_bram", 1, "Bespreek het plan met Hertog Bolle Bram")],
  ["Ken je de legende? Koning Guhrthur, de Ronde Tafel, de laatste knabbel? Niemand wilde hem nemen. Dus begon dit toernooi. Om te kijken wie hem "
   "mag weggeven.",
   jij("Dus niemand wil winnen?"),
   "Natuurlijk niet! Daarom duurt het al driehonderd jaar. En toen kwam er iemand die WEL wilde winnen. Had ik maar niet geslapen.",
   "Ga naar de drie leiders. Ze zullen allemaal hetzelfde zeggen. Schrik niet."],
  "Drie leiders, drie stoelen, De Kroonruïne, en de laatste knabbel.",
  ["HET plan! We springen te paard aan boord. We slopen de wielen. En wie honger heeft, krijgt soep. Ook zij. Vooral zij. Heb je die polsen gezien?",
   ("z8_odette", "Mijn zwanen die dragen, mijn dichters die staan.\nWij zingen zo luid, dan vallen zij aan."),
   ("z8_loof", "Ik zei al iets. Dat was genoeg voor deze maand."),
   "BIJ deze: je bent de eerste Ridder van Drie Ordes. Op alle torens hangt je vaandel. En bij elke poort staat een beer met open armen. Dat is geen "
   "dreigement. Nou ja, een beetje.",
   "DE burcht komt eraan. Neem vrienden mee, of ga heel dapper alleen. En steek een broodje in je helm. Je weet nooit."],
  munten=76000, loot="episch", lv=79, na=[HQ[5]], inleveren="z8_bram", actie_aanname="z8_kerker:open", actie_klaar="z8_klaar",
  praat={"z8_bram": [
      "AAN één tafel? Graag! Maar Odette eerst. Ik ga niet zitten voor een dame zit. Dat heb ik van mijn bet-bet-bet-opa. Die staat nog.",
      "NEEM mijn stoel vast mee. Hij is zwaar. Er zit een worst in, voor onderweg."],
         "z8_odette": [
      "Ik kom met plezier, maar Loof eerst, dat moet.\nHij is nog zo jong. Laat hem voorgaan, dat's goed.",
      "Mijn stoel mag al mee, van schelp en van kant.\nPas op voor de poten. Er zit er één in zand."],
         "z8_loof": [
      "(tegen de boom) Boom, zeg dat Bram eerst mag. Hij is het dikst.",
      "(zacht) Mijn stoel is van twijgjes. Er woont een mus in. Die mag mee. Ze is heel stil. Nou ja. Ze is een mus."]})

# ===== the Sword in the Stone =====================================================================================================
Q("z8_zw1_trekken", "zij", "z8_korstje", "Trekken",
  "Al driehonderd jaar staat er een rij voor de steen. Wie het zwaard eruit trekt, mag... eh... dat is iedereen vergeten. Broodwacht Korstje bewaakt "
  "de rij.",
  [D("meld", "z8:zwaard_trek", 1, "Trek aan het zwaard boven op de steen", plek="poi:z8_zwaard_trek"),
   D("praat", "z8_juich", 1, "Vraag Supporter Juich in de rij hoe vaak hij al geprobeerd heeft"),
   D("meld", "z8:brood_proef", 1, "Proef een kruimel van de steen", plek="poi:z8_brood_proef")],
  ["Achteraan aansluiten. De rij is driehonderd jaar lang, maar hij loopt lekker door. Vorig jaar ging hij een stap vooruit.",
   "Trekken met twee handen, niet met je tanden. Dat bordje hangt er niet voor niets."],
  "Aan het zwaard trekken, Supporter Juich, en een kruimel.",
  ["BROOD? Ik heet Broodwacht. Denk je dat ik dat nooit gek vond? Ik dacht dat het een achternaam was!"],
  munten=10000, lv=74, na=[], praat={"z8_juich": ["Ik? Vierhonderd keer! Het lukt nooit! GEWELDIG, HÈ?"]})

Q("z8_zw2_thee", "zij", "z8_korstje", "Weken",
  "Oud brood krijg je zacht met thee. Voor een brood zo groot als een schuur heb je veel thee nodig, en een heel warme ketel.",
  [D("geheim", "teller:z8_theebloem", 4, "Pluk 4 theebloemen (gele bloemetjes, rechtsklik) rond de steen en langs de weg naar Het Gewei", plek="poi:z8_zwaard"),
   D("praat", "z8_schubje", 1, "Vraag Tante Schubje van het drakenpension om kokend water"),
   D("meld", "z8:thee_schenk", 1, "Schenk de thee over de steen", plek="poi:z8_thee_schenk")],
  ["Mijn oma zei altijd: is het hard, doop het. Dat ging over beschuit. Maar beschuit is ook een soort steen."],
  "Vier theebloemen, kokend water, en schenken.",
  ["Ruik je dat? Driehonderd jaar oud brood met bosvruchtenthee. Ik huil niet. Dat is stoom."],
  munten=10000, lv=75, na=["z8_zw1_trekken"],
  praat={"z8_schubje": ["Kokend water? Zet de ketel maar voor kamer drie. Die gast snurkt vuur. Om vier uur is het thee."]})

Q("z8_zw3_broodmes", "zij", "z8_korstje", "Het broodmes",
  "De steen is zacht, de rij houdt de adem in. Trek nog één keer.",
  [D("meld", "z8:zwaard_los", 1, "Trek nog één keer aan het zwaard", plek="poi:z8_zwaard_trek"),
   D("praat", "z8_stokbrood", 1, "Breng het naar Bakker Stokbrood in De Driesprong")],
  ["Nu. Twee handen. Niemand ademt. Behalve Juich. Juich kan niet anders."],
  "Nog één keer trekken, en dan naar de bakker.",
  ["Iedereen in de rij een boterham! De rij is nu voor de boterhammen. Hij is nog even lang."],
  munten=16000, loot="zeldzaam", lv=75, na=["z8_zw2_thee"], items=[(item("broodmes"), 1)], actie_klaar="z8_titel:vr_snijder_van_het_ontbijt",
  praat={"z8_stokbrood": [
      "Het Broodmes van Koning Guhrthur! Hij legde het even neer. Even! En toen viel hij in slaap. Nu kan ik eindelijk SNIJDEN. Ik scheur al mijn hele "
      "leven.",
      "Breng hem maar terug naar Korstje. Nee, ik bewaar hem niet. Dan ga ik ermee slapen."]})

# ===== chain of the Hert ===========================================================================================================
Q("z8_he1_wielen", "zij", "z8_suizebol", "Wintervoorraad",
  "De rollen van de vliegbanen zitten vol eikelknabbels: de eekhoorns dachten dat het kastjes waren.",
  [D("geheim", "teller:z8_eikelknabbel", 5, "Haal 5 voorraden eikelknabbels uit de rollen op de platforms van Het Gewei (rechtsklik op de eikels)", plek="poi:z8_hert_schietvloer"),
   D("praat", "z8_nootje", 1, "Breng ze naar Eekhoornpost Nootje bij de poort")],
  ["Ik suis al veertig jaar. Mijn haar staat naar achteren. Ik heb mijn eigen voorhoofd nog nooit zo goed gezien.",
   "Maar nu kraakt er iets in mijn rollen. Het kraakt en het ruikt naar noot."],
  "Vijf voorraden in de rollen, en dan naar Nootje.",
  ["Hoor je dat? Zzzoef. Zonder kraak. Een kraak is bijna altijd een eikel."],
  munten=10000, lv=74, na=[], praat={"z8_nootje": ["Mijn voorraad! Voor de winter! Van welke winter? Van allemaal!"]})

Q("z8_he2_proefrit", "zij", "z8_suizebol", "Drie proefritten",
  "De banen lopen weer. Nu moet iemand ze proberen. Iemand anders dan Suizebol.",
  [D("gebied", "poi:z8_vliegbaan_1", 1, "Rij de vliegbaan van top naar top"),
   D("gebied", "poi:z8_vliegbaan_2", 1, "Neem de glijbaan langs de linkerwang"),
   D("gebied", "poi:z8_vliegbaan_3", 1, "Neem de glijbaan langs de rechterwang")],
  ["Vasthouden, benen omhoog, mond dicht. De vliegen zijn hier dik."],
  "Drie banen van het gewei, in elke volgorde.",
  ["En? Heb je gegild? Goed zo. Gillen smeert de kabel."],
  munten=10000, lv=76, na=["z8_he1_wielen"])

Q("z8_he3_lange_baan", "zij", "z8_suizebol", "De Lange Baan",
  "Van de hoogste boom tot aan het toernooiveld: één kabel, één gil.",
  [D("meld", "z8:puzzel_hert", 1, "Hang de tegengewichten op volgorde, van eikel tot beer (boven, bij het begin van de Lange Baan)", plek="poi:z8_lange_baan"),
   D("gebied", "poi:z8_lange_baan_eind", 1, "Suis van Het Gewei naar het toernooiveld")],
  ["De Lange Baan. Vijfhonderd passen kabel. Maar de tegengewichten hangen door elkaar. Van licht naar zwaar moet het: van eikel tot beer."],
  "De tegengewichten, en dan één lange gil.",
  ["Je hebt niet geremd! Niemand remt! Er zit geen rem op!",
   "Vanaf nu mag je altijd mee. Nootje heeft zelfs een gaatje in zijn boom voor je vrijgemaakt. Voor je sleutels.",
   "En kijk wie de hele baan onder je meegerend heeft, met een lantaarntje in zijn bek. Hij dacht dat jij een vallende ster was. Hij wil met je "
   "mee. Doof het lantaarntje maar niet, dan gaat hij zitten."],
  munten=16000, loot="zeldzaam", lv=77, na=["z8_he2_proefrit"], items=[(item("sierkabel"), 1)], actie_klaar="z8_huisdier:hertenkalfje")

# ===== chain of the Zwaan ==========================================================================================================
Q("z8_zn1_nummer_vier", "zij", "z8_pirouet", "Nummer Vier danst tegen",
  "Rond het zwanenslot varen twaalf reuzenzwanen met torentjes en tuinen op hun rug. Vier draait linksom. De andere elf rechtsom. De torentjes "
  "hangen scheef.",
  [D("praat", "z8_veerman", 1, "Vraag Veerman Zwanendrift op de steiger wat Vier mankeert"),
   D("geheim", "teller:z8_zwanenveer", 5, "Raap 5 verloren slagpennen op aan de oever bij de zuidbrug (rechtsklik op de veren)", plek="poi:z8_zwaan_oever"),
   D("praat", "z8_pirouet", 1, "Breng ze naar Balletmeester Pirouet op de meeroever")],
  ["En één, en twee, en... BOEM, twee torens,\nvier theekransjes nat tot over hun oren!"],
  "Veerman Zwanendrift, vijf slagpennen, en terug naar Pirouet.",
  ["Vijf veren, zo wit, en geen één is stuk.\nNu nog een muziekje. Wens mij geluk."],
  munten=10000, lv=74, na=[],
  praat={"z8_veerman": ["Vier is niet dom, hoor, hij danst met gevoel.\nMaar wel op een liedje met een ander doel."]})

Q("z8_zn2_ander_lied", "zij", "z8_pirouet", "Een ander liedje",
  "Vier wil een wals. De andere elf een mars. Iemand moet iets schrijven wat allebei is.",
  [D("praat", "z8_minnestreel", 1, "Vraag de Minnestreel op de tribune van de Beer om een wals"),
   D("praat", "z8_komma", 1, "Vraag Dichter Komma in de Zwanenburcht om een tekst")],
  ["Vier wil een wals en de rest wil een mars.\nIk sta tussen twee, en ik word er wat wars."],
  "De Minnestreel om een wals, Dichter Komma om een tekst.",
  ["Een wals die ook mars is! Hij klinkt als een taart\ndie struikelt, maar vrolijk. Hij is het wel waard."],
  munten=10000, lv=76, na=["z8_zn1_nummer_vier"],
  praat={"z8_minnestreel": ["Een wals? (pling) 'Zij redde twaalf zwanen uit een brandende zee!'", jij("Gewoon een wals."), "...Saai. Goed."],
         "z8_komma": ["Ik schrijf al elf jaar aan één enkele zin.\nIk kom er niet uit, en ik kom er niet in.",
                      "Maar jij hebt een wijsje, dat maakt het wat kort.\nHier heb je mijn komma, voor als het niks wordt,"]})

Q("z8_zn3_premiere", "zij", "z8_pirouet", "De première",
  "Twaalf zwanen, twaalf linten, één kring.",
  [D("meld", "z8:puzzel_zwaan", 1, "Zet de zwanen in de goede kring, op kleur van hun lint (klik op de lessenaar van Pirouet)", plek="poi:z8_puzzel_zwaan"),
   D("gebied", "poi:z8_tuin_4", 1, "Vaar mee met de première, tot de laatste tuinzwaan")],
  ["Vandaag is het feest, en vandaag is het echt!\nMaar eerst moet de kring nog, en netjes, en recht."],
  "De kring op kleur, en dan meevaren.",
  ["Zij zweven! Zij draaien! En niemand is nat!\nIk huil van geluk op mijn balletmat.",
   "Dit kuiken danst altijd een halve tel na.\nNeem het maar mee, en zeg af en toe: ja."],
  munten=16000, loot="zeldzaam", lv=77, na=["z8_zn2_ander_lied"], actie_klaar="z8_huisdier:zwaankuiken")

Q("z8_rq_reuzenzwaan", "rijdier", "z8_veerman", "Een zwaan voor jezelf",
  "Nummer Vier wil graag eens een andere kant op dan rondjes. Maar een reuzenzwaan kiest zelf wie hij draagt.",
  [D("meld", "z8:zwaan_groet", 1, "Buig voor Nummer Vier (sluipen) op de steiger en wacht tot hij terugbuigt", plek="poi:z8_steiger"),
   D("gebied", "poi:z8_zwaan_rond", 1, "Vaar met Vier het meer rond"),
   D("gebied", "poi:z8_riviermond", 1, "Vaar de Zijdebeek af naar zee")],
  ["Hij kiest zelf zijn ruiter, je vraagt het beleefd.\nEen buiging. En hopen dat hij er een geeft."],
  "Een buiging, een rondje, en de Zijdebeek af naar zee.",
  ["Op water een pijl, zo snel en zo recht.\nOp land is het waggelen. Dat gaat hem slecht.",
   "Maar zeg het niet hardop, hij is gauw gekrenkt,\nen een zwaan van zes meter doet niet wat je denkt."],
  munten=18000, lv=77, na=["z8_zn3_premiere"])

# ===== chain of the Beer ===========================================================================================================
Q("z8_be1_ketting", "zij", "z8_bouillon", "De lunch zit in de katrol",
  "De takels op de drie terrassen haperen. Er zit iets tussen de schakels. Het ruikt naar kaas.",
  [D("meld", "z8:katrol", 3, "Haal drie boterhammen uit de katrollen (klik op de katrol), een op elk terras van De Berenkuil", plek="poi:z8_katrol_1"),
   D("praat", "z8_ketting", 1, "Breng ze naar Brugmeester Ketting bij de kettingbrug")],
  ["Tweehonderd beren, drie terrassen, één pan, en de takel hapert. Dan komt de soep koud boven. Dat noemen wij hier oorlog."],
  "Drie boterhammen uit de katrollen, en dan naar Ketting.",
  ["De ketting loopt! Nu de soep nog. Daar heb ik spullen voor nodig. Grote spullen."],
  munten=10000, lv=75, na=[], praat={"z8_ketting": ["Dat is mijn boterham! En die ook! Die derde ken ik niet, maar ik neem hem."]})

Q("z8_be2_boodschappen", "zij", "z8_bouillon", "De grote boodschappen",
  "Voor soep voor tweehonderd heb je vis, uien en geheim zout nodig.",
  [D("praat", "z8_zoutbaard", 1, "Vraag Schipper Zoutbaard op de kade om vis"),
   D("opvrolijk", mob("meeuw"), 4, "Vrolijk 4 Boze Meeuwen op langs het strand ten oosten van De Berenkuil (zij hebben de vis)", plek="gebied:z8_kust"),
   D("verzamel", item("ui"), 3, "Haal 3 reuzenuien terug van de Mokkende Mollen op de akkers (huilen mag)", bron=mob("mol"), kans=0.6, plek="poi:z8_akkers"),
   D("praat", "z8_branding", 1, "Vraag de wachter in de reuzenbeer-vuurtoren om zijn geheime zout")],
  ["Vis, uien en zout. Voor tweehonderd. Neem een grote tas mee. Of een beer."],
  "Vis van de Boze Meeuwen, uien van de Mokkende Mollen, en geheim zout.",
  ["Je ogen zijn rood. Uien? Of ben je gewoon ontroerd door mijn keuken? Beide mag."],
  munten=12000, lv=76, na=["z8_be1_ketting"],
  praat={"z8_zoutbaard": ["Vis? Ik vang er elke dag één. Dezelfde. We kennen elkaar. Maar vandaag hadden de meeuwen hem. En mijn pet."],
         "z8_branding": ["Geheim zout? Het is gewoon de zee, jongen. Maar ik schep heel geheim."]})

Q("z8_be3_ketel", "zij", "z8_bouillon", "Hijsen!",
  "De reuzenketel moet van de kade naar de berenkop, drie terrassen omhoog. Drie katrollen, één ketel, nul geduld.",
  [D("meld", "z8:puzzel_beer", 1, "Hijs de ketel: houd drie katrollen gelijk", plek="poi:z8_katrol_1"),
   D("praat", "z8_bram", 1, "Proef met Hertog Bolle Bram in de donjon")],
  ["De ketel is vol. Nu omhoog. Alle drie de katrollen gelijk, anders hebben we een soepval. Dat is mooi, maar je hebt er niks aan."],
  "De ketel omhoog, en dan proeven.",
  ["Tweehonderd kommen, en allemaal warm. En dit kleintje lag in de ketel te slapen. Schoon is hij nu wel. Neem hem mee, hij ruikt naar prei."],
  munten=16000, loot="zeldzaam", lv=77, na=["z8_be2_boodschappen"], actie_klaar="z8_huisdier:berenwelpje",
  praat={"z8_bram": ["MMMMM! Er zit iets in... wat is dat... GEZELLIGHEID! Of ui."]})

# ===== chain of the Das ============================================================================================================
Q("z8_da1_welkomsttaart", "zij", "z8_babbel", "Welkom, buren",
  "Ze wonen er al een jaar, in een burcht die eruitziet als een taart, en niemand heeft ze een taart gebracht.",
  [D("gebied", "poi:z8_das_poort", 1, "Breng de taart naar de poort van de Dassenburcht"),
   D("praat", "z8_keurig", 1, "Overhandig hem aan Ridder Keurig")],
  ["Ik roddel nooit. Maar heb je gehoord dat ze hun gordijnen STRIJKEN? Terwijl ze hangen?",
   "Een jaar wonen ze er al. Geen taart gehad. Hier, deze is nog warm. Breng hem. En kijk goed om je heen. Niet voor mij, hoor."],
  "Een taart voor de buren.",
  ["Bewaren? Een TAART? Kind, ga in die tuin kijken. Ik zeg niks. Ik wijs alleen."],
  munten=10000, lv=74, na=[], start_items=[(item("taart"), 1)],
  praat={"z8_keurig": ["Een taart. Een wapen? ...Een geschenk. Aha. Wij zullen hem wegen, meten en bewaren. Dank u. Wij zijn nu gezellig. Tot vijf uur."]})

Q("z8_da2_tuin", "zij", "z8_babbel", "De keurigste tuin",
  "Geen sprietje staat scheef. Dat is in het Ridderrijk nog nooit voorgekomen.",
  [D("geheim", "teller:z8_das_raar", 5, "Bekijk 5 rare dingen rond de Dassenburcht (rechtsklik bij het teken): in de perkjes, langs de gestreepte rok en aan de achterkant",
     plek="poi:z8_das_tuin"),
   D("praat", "z8_babbel", 1, "Vertel het Buurvrouw Babbel in De Driesprong")],
  ["Kijk in de perkjes. Langs die gestreepte rok. En aan de achterkant. Ik zeg niks. Ik geef alleen een route."],
  "Vijf rare dingen rond de Dassenburcht.",
  ["Stap één, kijk of niemand kijkt! Ik kijk ALTIJD. Daarom ben ik zo moe."],
  munten=10000, lv=75, na=["z8_da1_welkomsttaart"])

Q("z8_da3_thee", "zij", "z8_babbel", "De theevisite",
  "Ridder Recht nodigt je uit voor thee. Hij heeft het geoefend.",
  [D("meld", "z8:puzzel_das", 1, "Overleef de theevisite van Ridder Recht (op het onderste dek van de Dassenburcht): geef telkens het luiste antwoord", plek="npc:z8_recht"),
   D("praat", "z8_babbel", 1, "Vertel Buurvrouw Babbel hoe het was")],
  ["Een uitnodiging! Met een liniaal geschreven! Ga, kind, en onthoud ALLES. Vooral de gordijnen."],
  "De theevisite bij Ridder Recht.",
  ["Hij schreef alles OP? Wie schrijft er nou op hoe je ligt? Ik zeg niks. Ik zeg alleen: gordijnen."],
  munten=14000, lv=76, na=["z8_da2_tuin"], items=[(item("das_strak"), 1)], actie_klaar="z8_titel:vr_goede_buur")

Q("z8_da4_vies", "zij", "z8_keurig", "Vies mag",
  "De mascotte van de Das is het enige echte dassenjong van de hele orde. Hij is een jaar lang elke dag gewassen, gekamd en gestreken. Nu mag hij "
  "eindelijk doen wat een das doet.",
  [D("meld", "z8:modder", 3, "Laat het dassenjong in drie modderplassen springen: bij de tolbrug, in Het Jachtbos en achter de Dassenburcht", plek="poi:z8_modder_1"),
   D("praat", "z8_keurig", 1, "Breng hem vies terug naar Ridder Keurig")],
  ["(met een emmer) Hij kijkt al een week naar die plas. Ik heb hem geboend tot hij piepte. Ik schaam me. Neem hem mee. Breng hem... (slikt) ...vies "
   "terug."],
  "Drie modderplassen: bij de tolbrug, in Het Jachtbos en achter de Dassenburcht.",
  ["Hij heeft over mijn harnas gelopen. Alle vier de pootjes. (kijkt lang naar de vlekken) ...Nog een keer.",
   "Hij kijkt naar jou. Hij wil met je mee. Ga maar. En was hem niet. Dat is een bevel. Een lui bevel."],
  munten=16000, loot="zeldzaam", lv=78, na=["z8_da3_thee", HQ[5]], actie_klaar="z8_huisdier:dassenjong")

# ===== the soapbox, the loose quests ===============================================================================================
Q("z8_rq_zeepkist", "rijdier", "z8_badkuip", "De kist met het toetertje",
  "Baas Badkuip heeft een zeepkist voor je. Bijna. Hij mist nog een wiel, een wiel, een ander wiel en een toeter.",
  [D("geheim", "teller:z8_onderdelen", 4, "Raap de 4 onderdelen op rond de zeepkisttoren en bij de finishboog (rechtsklik): wiel, wiel, ander wiel, "
     "toeter", plek="poi:z8_zeephelling"),
   D("meld", "z8spel:zeepkist:gespeeld", 1, "Rij de houten achtbaan af, door de finishboog, het schuimbad in", plek="npc:z8_badkuip")],
  ["Een kist? Krijg je. Maar de onderdelen liggen daar waar ik ze gisteren voor het laatst verloor. Vier stuks. Eén toetert."],
  "Vier onderdelen, en dan de houten achtbaan af.",
  ["Remmen? Nee. Maar hij TOETERT. Dan remmen de anderen."],
  munten=16000, lv=75, na=[], actie_klaar="z8_rijdier:zeepkist")

Q("z8_s01_valk", "zij", "z8_handschoen", "De valk met hoogtevrees",
  "Duikje is een valk. Hij kan alles wat een valk moet kunnen, behalve omhoog.",
  [D("gebied", "poi:z8_tak_1", 1, "Oefen met Duikje bij de eerste lage tak"), D("gebied", "poi:z8_tak_2", 1, "En bij de tweede"),
   D("gebied", "poi:z8_tak_3", 1, "En bij de derde"), D("gebied", "poi:z8_valkenklif", 1, "Laat Duikje los op de Valkenklif")],
  ["Duikje durft niet. Hij heeft hoogtevrees. Voor een valk is dat onhandig. Zet hem op je hand en oefen. Laag. Heel laag. Drie takken."],
  "Drie lage takken, en dan de klif.",
  ["Hij vliegt! Met zijn ogen dicht! Dat doet iedereen hier, alleen meestal in bed."],
  munten=12000, lv=75, na=[], items=[(item("valkenhandschoen"), 1)])

Q("z8_s02_kamer_drie", "zij", "z8_schubje", "Gast in kamer drie",
  "Kamer drie is leeg. Het bed is nog warm (het is van steen). Waarom is het mollige groene draakje Gloei weggelopen?",
  [D("geheim", "teller:z8_gasten", 3, "Vraag 3 drakengasten in en rond het pension naar Gloei (rechtsklik op de draakjes)", plek="poi:z8_pension")],
  ["Gloei is weg. Kamer drie. Zo'n bolle, groene. Hij liet een briefje achter, maar het is verkoold. Vraag jij het de andere gasten? Mij vertellen ze "
   "niks, ik kam hun tanden."],
  "Drie drakengasten weten misschien iets.",
  ["Hij schreef: 'Ik ga schaapjes tellen.' Ik dacht: om te slapen. Hij ging ze echt HALEN."],
  munten=11000, lv=75, na=[])

Q("z8_s03_heimwee", "zij", "z8_schubje", "De draak met heimwee",
  "Gloei zit op een heuvel, met vijf schaapjes die hij niet kan tellen omdat ze bewegen. Hij mist thuis. Hij mist het zo hard dat het gras rookt.",
  [D("meld", "z8:draak", 1, "Vrolijk Gloei op, de draak met heimwee, in de wei ten zuidwesten van het pension (veldbaas: neem vrienden mee)", plek="poi:z8_draak"),
   D("geheim", "teller:z8_schaapjes", 5, "Breng 5 schaapjes terug naar hun wei: ze staan rond het pension (rechtsklik op een schaapje)", plek="poi:z8_pension")],
  ["Hij bedoelt het niet kwaad. Hij is gewoon heel groot en heel verdrietig. Neem vrienden mee. En iets van wol."],
  "Gloei opvrolijken, en vijf schaapjes terug.",
  ["Nu komt elke avond één schaap logeren. Er is een rooster. Het schaap heeft het gemaakt."],
  munten=20000, loot="episch", lv=77, na=["z8_s02_kamer_drie"])

Q("z8_s04_reus", "zij", "z8_meetlint", "De Roestige Reus",
  "Meetlint wilde de heuvel opmeten en ging even zitten. Op een grote ijzeren steen. De steen zei: 'AU.'",
  [D("meld", "z8:reus", 1, "Ga op de voet van De Roestige Reus zitten (de kale heuvel in het noorden) en vrolijk hem op (veldbaas: neem vrienden mee)",
     plek="poi:z8_reus"),
   D("praat", "z8_meetlint", 1, "Vertel het Landmeter Meetlint bij de tolbrug")],
  ["Ik zat. Het was een teen. Het was een TEEN! Ik heb hem opgemeten terwijl ik rende: een hele pas. Een hele pas teen!",
   "Dertien blokken hoog, dat beeld. Dertien! Met gras op zijn schouders. En het zei 'AU'."],
  "De Roestige Reus op de kale heuvel.",
  ["Hij is kleiner als hij zit. Eindelijk iets dat MAG krimpen."],
  munten=20000, loot="episch", lv=77, na=[], items=[(item("oliekannetje"), 1)])

Q("z8_s05_acht_post", "zij", "z8_hinkepoot", "Acht adressen",
  "Acht kaartjes voor acht buitenposten, en een postguh die nooit verder komt dan de herberg. Het mag in elke volgorde, en het loopt vanzelf mee "
  "terwijl je de ordes bezoekt.",
  [D("praat", "z8_plakpoot", 1, "Breng een kaartje naar Imkerin Plakpoot in De Honingschuur (Beer, ten westen van De Driesprong)"),
   D("praat", "z8_nietsaandehand", 1, "Breng een kaartje naar Wachter Nietsaandehand bij De Berenwacht (Beer, aan de kust)"),
   D("praat", "z8_porselein", 1, "Breng een kaartje naar Theedame Porselein in Het Theepaviljoen (Zwaan, aan het meer)"),
   D("praat", "z8_plonsveer", 1, "Breng een kaartje naar Botenbouwer Plonsveer bij Het Botenhuisje (Zwaan, in het oosten)"),
   D("praat", "z8_blaadje", 1, "Breng een kaartje naar Uitkijkster Blaadje boven in De Boomhut (Hert, aan de weg naar het zuiden)"),
   D("praat", "z8_vonkstil", 1, "Breng een kaartje naar Lantaarnhoeder Vonkstil bij De Lantaarnkapel (Hert, in het noorden)"),
   D("praat", "z8_gepast", 1, "Breng een kaartje naar Ridder Gepast bij Het Tolhuisje (Das, voorbij de tolbrug)"),
   D("praat", "z8_stram", 1, "Breng een kaartje naar Schildwacht Stram bij Het Schildwachthuisje (Das, aan de weg naar de Grensheuvel)")],
  ["Acht kaartjes. Acht adressen. Mijn been zegt nee. Mijn andere been zegt ook nee, maar die hinkt gewoon mee."],
  "Acht kaartjes voor de acht buitenposten, in elke volgorde.",
  ["Alle acht? Te voet? Ik kom er nooit. Mijn route gaat tot de herberg.",
   "Ik heb nog een negende kaartje, al driehonderd jaar in de tas. 'Aan Graaf Graaf, onder de grond, rechtdoor.' Er staat geen straat op."],
  munten=20000, loot="zeldzaam", lv=75, na=[], items=[(item("posttas"), 1)], actie_klaar="z8_titel:vr_postridder",
  praat={"z8_plakpoot": ["Voor mij? Wacht, ik pak hem... hij zit al vast."],
         "z8_nietsaandehand": ["Alles rustig, schrijf ik terug. Dat schrijf ik altijd. Met mijn ogen dicht."],
         "z8_porselein": ["Een kaartje, wat lief, en het rijmt niet eens slecht.\nNou ja, het rijmt niet. Maar het is wel echt."],
         "z8_plonsveer": ["Papier! En van goede kwaliteit, en zo droog!\nMag ik er een zeil van? Dan hijs ik hem hoog."],
         "z8_blaadje": ["(zacht) Een brief. Mag ik hem morgen lezen? Vandaag is al zo vol."],
         "z8_vonkstil": ["(zacht) Dank je. Ik steek er één aan voor de postbode."],
         "z8_gepast": ["Port betaald? Uitstekend. Uitstekend."],
         "z8_stram": ["Een kaartje. Staat niet op de lijst. Ik heb het lief. ...Dat zei ik. Ik heb het lief."]})

Q("z8_s06_vaandel", "zij", "z8_verfje", "Drie vlaggen",
  "Wie ridder is van drie ordes, hangt drie vlaggen. Verfje heeft de inkt al klaar. En een zakdoek.",
  [D("meld", "z8spel:wapen:vaandel", 3, "Hang je eigen vaandel in de burchtzalen van de Hert, de Zwaan en de Beer (klik op een leeg vaandel)",
     plek="poi:z8_vaandel_hert_3")],
  ["Drie burchten, drie zalen, drie keer jouw tekening. Hang ze op. Recht mag. Scheef is mooier."],
  "Je vaandel in de drie burchtzalen.",
  ["Mijn werk, op een toren! Drie torens! En het waait! Het kan er AF waaien! Ik kijk niet. Ik kijk wel."],
  munten=14000, lv=78, na=[HQ[6]])

Q("z8_s07_postgeheim", "zij", "z8_hinkepoot", "Wie schrijft dat?",
  "Er komen koude enveloppen langs, grauw, zonder postzegel. Hinkepoot bezorgt alles. Maar deze liggen overal, behalve in een brievenbus.",
  [D("geheim", "teller:z8_brieven", 4, "Vind 4 Grauwe brieven (rechtsklik): in het vogelhuisje in de tuin van de Dassenburcht, in een holle boom in "
     "Het Jachtbos, onder de tolbrug en op de Grensheuvel", plek="poi:z8_das_tuin")],
  ["Ik bezorg alles. Maar deze enveloppen zijn koud. Mijn tas kreeg kippenvel."],
  "Vier Grauwe brieven.",
  ["Uit Nooitgenoeg, dus. Daar bezorg ik niet. Niet omdat ik niet durf. Omdat er nooit iemand thuis is.",
   "Weet je wat ik denk? Wie zulke brieven krijgt, wil liever een kaartje."],
  munten=14000, lv=78, na=[HQ[5]], actie_klaar="z8_titel:vr_postgeheim")

Q("z8_s08_elf", "zij", "z8_bouillon", "Een kom voor Nummer Elf",
  "Tante Bouillon kan die ene knecht niet vergeten, die keek alsof het feest was en er met de kom vandoor ging. Wie honger heeft, krijgt soep. Zo "
  "zijn de regels van de Beer.",
  [D("meld", "z8:voer_knecht", 3, "Zet 3 kommen neer bij hongerige Das-knechten: achter de tent van de Das, onder de tolbrug en bij de was van de Dassenburcht",
     plek="poi:z8_kom_1"),
   D("praat", "z8_elf", 1, "Praat met Nummer Elf achter de Dassenburcht"),
   D("praat", "z8_bouillon", 1, "Breng de lege kommen terug naar Tante Bouillon")],
  ["Wie vecht er nou op een lege maag? Breng ze soep. Zet neer, kijk weg, loop door. Trots eet liever alleen."],
  "Drie kommen soep, Nummer Elf, en de lege kommen terug.",
  ["Alle kommen leeg, en eentje is afgewassen. AFGEWASSEN! Dat is geen vijand. Dat is een logé."],
  munten=12000, lv=76, na=[HQ[3]], items=[(item("soepkom"), 1)], start_items=[(item("kom_soep"), 3)], actie_klaar="z8_vlag:z8_elf",
  praat={"z8_elf": ["Is dit voor mij? Zonder dat ik iets gewonnen heb? ...Mag ik er ook een voor Nummer Twaalf? Zij is nog kleiner."]})

Q("z8_s09_jachtbos", "zij", "z8_spoorzoek", "De verdwaalde stoet",
  "In Het Jachtbos loopt een jachtstoet al sinds het voorjaar achter een picknickmand aan. Soms loopt hij er ook voor.",
  [D("opvrolijk", mob("everzwijn"), 6, "Vrolijk 6 Knorrige Everzwijnen op in Het Jachtbos", plek="poi:z8_jachtbos"),
   D("gebied", "poi:z8_jachtbos_mand", 1, "Vind de picknickmand waar de stoet al sinds het voorjaar op jaagt")],
  ["Ssst! We zitten hem op de hielen. Al sinds het voorjaar. Wij hebben alleen zulke grote hielen.",
   "Pas op voor de zwijnen. Die zijn chagrijnig. Ze willen de mand ook."],
  "Zes Knorrige Everzwijnen, en de mand.",
  ["Een listig dier, die mand. Twee oren, geen poten, en hij ruikt naar worst."],
  munten=12000, lv=78, na=[])

# ===== the Orde van de Mol (hidden: the first one is auto, started by the bell; the book leaves them out, they are one secret) ==========================================================
Q("z8_mol1_bel", "zij", "z8_graafgraaf", "Wie is daar?",
  "Een molshoop met kantelen. Er hangt een touwtje aan met een bordje: BELLEN MAG, SCHRIKKEN NIET.",
  [D("meld", "z8:mol_bel", 1, "Bel aan", plek="poi:z8_mol_deur"),
   D("gebied", "poi:z8_mol_zaal", 1, "Kruip door de poort naar de ridderzaal"),
   D("praat", "z8_graafgraaf", 1, "Praat met Graaf Graaf")],
  ["Het is zover. Er is PUBLIEK."],
  "De bel, de poort, en Graaf Graaf in de ridderzaal.",
  ["Bent u een tegenstander? Eindelijk! Ga zitten! Hebt u lang moeten zoeken? Wij ook. Driehonderd jaar.",
   jij("Jullie doen mee aan het toernooi?"),
   "Elk jaar! Orde van de Mol, vijfde orde! Wij hebben nog nooit verloren. Er was nooit iemand.",
   "We graven erheen, rechtdoor, en staan dan klaar met onze lans. Ogen dicht, dat hoort zo. 's Avonds gaan we tevreden naar huis."],
  munten=10000, lv=75, na=[], auto=True, actie_klaar="z8_mol")

Q("z8_mol2_streep", "zij", "z8_graafgraaf", "Onder de streep",
  "Als de Orde van de Mol driehonderd keer heeft meegedaan, moet er ergens een spoor van zijn. Meer dan één. Ze laten altijd een vlaggetje achter.",
  [D("geheim", "teller:z8_molvlag", 3, "Vind 3 piepkleine rode vlaggetjes waar ze verkeerd bovenkwamen (rechtsklik): in een akker, onder de tribune "
     "van de Das, in de badkamer van de Zwanenburcht", plek="poi:z8_akkers"),
   D("praat", "z8_uilke", 1, "Laat ze aan Scheidsrechter Uilke zien")],
  ["Niemand schreef ons ooit op, zegt u? Maar wij laten altijd een vlaggetje achter! Waar? Dat weten wij niet. Wij hadden de ogen dicht."],
  "Drie vlaggetjes, en dan naar Uilke.",
  ["Een mol? Wacht. Die streep. (hij pakt een gum, gumt, en wordt heel stil) M... O... L. Ze staan er. Elk jaar. Ik ben er driehonderd keer overheen "
   "gezakt.",
   "Een orde die nooit opgeeft, nooit wint en nooit klaagt. Dat zijn de beste vadsjes van allemaal. En ik heb ze doorgestreept. Ik ga vannacht "
   "WAKKER liggen. Dat is de ergste straf die ik ken."],
  munten=12000, lv=75, na=["z8_mol1_bel", HQ[0]], inleveren="z8_uilke")

Q("z8_mol3_boven", "zij", "z8_graafgraaf", "Op de goede plek",
  "Voor het eerst in driehonderd jaar weet iemand boven waar ze heen graven. Stamp op de grond, dan hoort Ridder Rechtdoor de weg.",
  [D("meld", "z8:mol_stamp", 3, "Stamp (spring) op drie plekken tussen het heuveltje en het toernooiveld, zodat ze de goede kant op graven", plek="poi:z8_mol_stamp_1"),
   D("gebied", "poi:z8_lijst", 1, "Ga naar de steekspelbaan"),
   D("meld", "z8:mol_boven", 1, "Wacht tot ze bovenkomen", plek="poi:z8_mol_boven"),
   D("praat", "z8_graafgraaf_na", 1, "Praat met Graaf Graaf op de steekspelbaan")],
  ["U weet waar het is? BOVEN? Dan stampt u! Rechtdoor hoort alles. Vooral rechtdoor."],
  "Drie keer stampen, en dan wachten bij de steekspelbaan.",
  ["Driehonderd jaar rechtdoor. En het was maar een klein stukje schuin.",
   "U bent erelid. Wij slaan niemand tot ridder. Wij kloppen. (klop, klop)"],
  munten=18000, loot="zeldzaam", lv=75, na=["z8_mol2_streep"], inleveren="z8_graafgraaf_na", items=[(item("molhelm"), 1), (item("molshoop"), 1)],
  actie_klaar=doe("z8_titel:vr_onder_de_streep", "z8_molboven"))

# ===== the strip in front of the zone (no-man's-land 8) ============================================================================
Q("z8_nl_schild1", "zij", "z8_zoek", "De Zwervende Schildknaap",
  "Schildknaap Zoek is zijn ridder kwijt. Hij weet precies waar hij is. Daar. Nee, daar.",
  [D("geheim", "teller:z8_sporen", 3, "Ga NIET waar hij wijst: zoek 3 sporen precies de andere kant op (rood sjaaltje, halve boterham, laars; rechtsklik)", plek="poi:z8_nl_schildknaap")],
  ["Mijn meester is precies... DAAR. Die kant! Zeker weten! Ik heb een neus voor richting. Hij staat alleen achterstevoren."],
  "Drie sporen, precies de andere kant op.",
  ["Zijn sjaaltje! Zijn boterham! Zijn laars! Dan is hij dus... (hij wijst) ...DAAR. Nee?"],
  munten=9000, lv=71, na=[])

Q("z8_nl_schild2", "zij", "z8_zoek", "Gevonden, denk ik",
  "Wie één laars, een halve boterham en een sjaaltje kwijt is, kan niet ver weg zijn. Kijk eens achter Zoek.",
  [D("praat", "z8_snurkema", 1, "Praat met Ridder Snurkema, die al die tijd achter Zoek lag te slapen")],
  ["Ik heb overal gekeken. Voor me. Verder voor me. Heel ver voor me."],
  "Ridder Snurkema ligt achter Zoek.",
  ["ACHTER me? Maar daar kijk ik nooit! Daar sta ik met mijn rug naartoe!",
   "Mijn neefje wil met je mee. Hij is net als ik. Hij weet precies de weg."],
  munten=10000, lv=72, na=["z8_nl_schild1"], actie_klaar="z8_huisdier:schildknaapje",
  praat={"z8_snurkema": ["...zzz... hij staat al drie weken met zijn rug naar me toe te roepen. Ik wilde hem niet storen. Hij was zo lekker bezig."]})

Q("z8_nl_tapijt", "zij", "z8_ruiltje", "Tapijt tegen helm",
  "Karavaanguh Ruiltje ruilt een tapijt voor een helm. Dan een helm voor een tapijt. Zo blijf je in beweging.",
  [D("praat", "z8_deukje", 1, "Breng het tapijt naar Harnassmid Deukje in De Driesprong en neem een helm mee terug"),
   D("praat", "z8_ruiltje", 1, "Breng de helm naar Karavaanguh Ruiltje op Karavaanhof De Blikken Bultguh")],
  ["Een helm is een pan met een mening. Ik wil er een. Hier, neem dit tapijt mee naar Deukje. Zeg dat het gelijk oversteken is."],
  "Een tapijt naar Deukje, een helm terug.",
  ["Een helm! Met een deuk! Mijn bultguh slaapt erin. Nou ja, haar neus. Hier, neem deze andere. Ik had er toch al een."],
  munten=10000, lv=73, na=[], start_items=[(item("tapijt"), 1)], items=[(item("sierhelm"), 1)],
  praat={"z8_deukje": ["Een tapijt! Eindelijk een vloer die niet terugslaat. Hier, een helm. Let op: er zit nog geen hoofd in."]})

# ===== xp (BOUWPLAN 7.2: main 98.000 json-xp x 1,35; 36 side quests together 36.010) ===============================================
HOOFD_XP = {HQ[0]: 14000, HQ[1]: 7000, HQ[2]: 7000, HQ[3]: 7000, HQ[4]: 18200, HQ[5]: 21000, HQ[6]: 23800}
ZIJ_XP, ZWAAR_XP = 900, 1351
ZWAAR = {"z8_he3_lange_baan", "z8_zn3_premiere", "z8_be3_ketel", "z8_da4_vies", "z8_zw3_broodmes", "z8_s04_reus", "z8_s03_heimwee", "z8_s05_acht_post"}
for _q in QUESTS:
    _q["beloning"]["xp"] = HOOFD_XP.get(_q["id"]) or (ZWAAR_XP if _q["id"] in ZWAAR else ZIJ_XP)
