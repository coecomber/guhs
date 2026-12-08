"""Zone 11 Het Keizerrijk, slice verhaal: the 41 side quests (VERHAAL11 6.1-6.5), in the order of Z11Ids.ZIJ. Same helpers as quests11.py;
their places and melds: plekken11_zij.py, their own texts: teksten11_zij.py. Levels are advice; "na" only zone-11 quests.
"""
from quests11 import D, HQ, jij, vt, item, mob, meld, spel, doe  # noqa: F401

QUESTS = []


def Q(id, soort, gever, titel, tekst, doelen, aanbod, bezig, klaar, munten=14000, items=(), loot="", lv=92, na=(), inleveren=None,
      auto=False, praat=None, actie_aanname="", actie_klaar="", start_items=()):
    def r(l):
        return [x if isinstance(x, tuple) else ("npc", x) for x in l]
    QUESTS.append(dict(id=id, soort=soort, gever=gever, titel=titel, tekst=tekst, doelen=doelen, aanbod=r(aanbod), bezig=bezig, klaar=r(klaar),
                       beloning=dict(xp=0, munten=munten, items=[list(i) for i in items], wapen=False, loot=loot), lv=lv, na=list(na),
                       inleveren=inleveren or gever, klasse=None, auto=auto, praat={k: r(v) for k, v in (praat or {}).items()},
                       actie_aanname=actie_aanname, actie_klaar=actie_klaar, start_items=[list(i) for i in start_items]))


ZWAAR_MUNTEN = 24000


def titel(t):
    return "zone11_titel:" + t


# ===== ring I: De Bezette Dorpen (10) ==============================================================================================
Q("zone11_r1_1_kelders", "zij", "zone11_kaarsvet", "Licht in alle kelders",
  "Elk dorp heeft een verstopte kelder. Of twee. Kaarsvet heeft nooit gezegd hoeveel. Ze heeft nog zes lampjes, elk in een sokje, en zes kelders die nog donker zijn.",
  [D("meld", meld("kelderlampje"), 6, "Breng zes lampjes naar de verstopte kelders in alle zes de dorpen (zoek het krijtvlammetje; in Mageroord ligt de kelder onder een omgekeerde boot)",
     plek="poi:zone11_kelder_stilleveen"),
   D("praat", "zone11_kaarsvet", 1, "Ga terug naar Kelderguh Kaarsvet in De Kaarskelder")],
  ["Eén lampje per kelder. Maar ik heb nooit gezegd hoeveel kelders.",
   "Stilleveen, Mageroord, Holle Hoeve: daar brandt nog niks. En in de andere drie zit nog een kelder onder de kelder. Neem er zes mee."],
  "Zes lampjes, zes kelders, alle zes de dorpen.",
  ["Elk dorp heeft er nu een. Nu weet het hele land dat iemand aan ze denkt.",
   "Dat is gevaarlijk. Dat is precies goed.",
   "(ze geeft je een lampje met een krasje erin) Deze is voor jou. Voor thuis. Eén is genoeg."],
  munten=ZWAAR_MUNTEN, items=[(item("kelderlamp"), 1)], lv=92, na=[HQ[0]])

Q("zone11_r1_2_muisjes", "zij", "zone11_tuitje", "Kruimels onder de pomp",
  "Onder de dorpspompen wonen pieppiepmuisjes. Ze eten de kruimels die de pomp laat liggen. De pomp laat niks liggen.",
  [D("meld", meld("voer_muisje"), 10, "Geef tien magere pieppiepmuisjes rond de dorpspompen een kruimel", plek="poi:zone11_dorpspomp_zuchtdorp"),
   D("meld", meld("muizenkoning"), 1, "Vind de muizenkoning onder de dorpspomp van Grauwbroek (hij is de magerste en wil als laatste)", plek="poi:zone11_dorpspomp_grauwbroek"),
   D("praat", "zone11_tuitje", 1, "Ga terug naar Tuitje bij de pomp van Zuchtdorp")],
  ["Ze eten kruimels die de pomp laat liggen. Maar de pomp laat niks liggen. Dus eten ze niks. Rekenen kan ik al.",
   "De muizenkoning woont onder de pomp van Grauwbroek. Hij eet altijd als laatste. Dus eet hij nooit."],
  "Tien muisjes en een muizenkoning.",
  ["Ze zijn rond! Ze rollen! Die rolt weg! Kom terug!",
   "(ze geeft je een mandje vol stro) Voor als je er een tegenkomt die nog dun is. Dan mag hij erin. Even uitrusten."],
  items=[(item("muizenmandje"), 1)], lv=92, actie_klaar=titel("vr_kruimeldief"))

Q("zone11_r1_3_zuchten", "zij", "zone11_opa_zucht", "Zevenhonderd zuchten",
  "Rond de pomp van Zuchtdorp zweven grauwe wolkjes: zuchten op weg naar de pomp. Opa Zucht wil ze niet kwijt. Hij wil ze vrijlaten. Ergens anders.",
  [D("meld", meld("zuchtje"), 10, "Vang tien zuchtjes met een weckpot: de grauwe wolkjes die rond Zuchtdorp naar de pomp zweven", plek="poi:zone11_zuchtje_1"),
   D("meld", meld("zuchten_vrij"), 1, "Laat de zuchtjes na de Afgiftedag vrij op het dorpsplein van Stilleveen", plek="poi:zone11_zuchten_vrij"),
   D("praat", "zone11_opa_zucht", 1, "Ga terug naar Opa Zucht in Zuchtdorp")],
  ["Een zucht is niet weg, jongen. Hij moet alleen ergens anders heen.",
   "Hier. Een weckpot. Vang ze voor de pomp ze drinkt. Laat ze pas los als het mag. Je merkt het wel, wanneer het mag."],
  "Tien zuchtjes in een weckpot.",
  ["Je draait de pot open, zei je? Tien zuchtjes, roze, en ze knapten open? Giechels? (hij giechelt) Ik ben het verleerd. Het klinkt als een fietspomp.",
   "Neem de pot maar mee. Er zit nog een giechel in. Die is voor jou."],
  items=[(item("weckpot_giechel"), 1)], lv=93, na=[HQ[1]], start_items=[(item("weckpot"), 1)])

Q("zone11_r1_4_kudde", "zij", "zone11_bel", "De Uitgeholde Kudde",
  "Op de grauwe weide ten oosten van Zuchtdorp loopt een kudde holle schapen achter een holle ram aan: Leegwol. Herderin Bel belt. Ze komen niet.",
  [D("meld", meld("kudde_vol"), 1, "Vrolijk De Uitgeholde Kudde en de holle ram Leegwol op, op de grauwe weide (een veldbaas: neem vrienden mee)",
     plek="gebied:zone11_kudde"),
   D("praat", "zone11_bel", 1, "Ga terug naar Herderin Bel op Holle Hoeve")],
  ["Mijn schapen lopen achter iets aan. Niet achter mij. Achter niks. Dat is erger.",
   "Leegwol loopt voorop. Hij was mijn beste ram. Nu is hij een wolkje van niks met horens."],
  "De Uitgeholde Kudde en de ram Leegwol.",
  ["Ze blaten weer. Allemaal tegelijk, allemaal vals. Mijn kudde!",
   "En kijk: dat lammetje wil niet bij mij. Het wil bij jou. Het heeft een madeliefje achter zijn oor. Neem het maar mee."],
  munten=ZWAAR_MUNTEN, loot="episch", lv=93, actie_klaar="zone11_huisdier:bloeilammetje")

Q("zone11_rq_ploegos", "rijdier", "zone11_voor", "Een os die weer wil ploegen",
  "Achter de schuur van Holle Hoeve staat een magere os met een lege blik. Hij trok vroeger de ploeg. Toen nam de Keizer het land. Nu trekt hij niks.",
  [D("meld", meld("hooi"), 3, "Haal drie bossen hooi uit Kruimelkuil voor de magere os", plek="poi:zone11_hooi_1"),
   D("meld", meld("juk"), 1, "Vind het juk van de os in de schuur van Mageroord", plek="poi:zone11_juk"),
   D("meld", meld("voor"), 3, "Ploeg met de os drie voren in de akker van Holle Hoeve", plek="poi:zone11_voor_1"),
   D("praat", "zone11_voor", 1, "Ga terug naar Boer Voor op Holle Hoeve")],
  ["Hij trok vroeger de ploeg. Toen nam de Keizer het land. Nu trekt hij niks. Een os die niks trekt, is een heel dure stoel.",
   "Hooi groeit nog in Kruimelkuil. In de kuil, waar de wind niet komt. En zijn juk ligt in Mageroord. Daar heb ik het ooit verstopt. Voor later."],
  "Hooi, een juk en drie voren.",
  ["Drie voren. Drie rechte voren! (hij veegt zijn ogen af) Ik heb er nooit een recht gekregen. Hij wel.",
   "Hij wil niet meer stilstaan. Hij wil trekken. Jou. Neem hem mee. Hij is traag, maar hij komt er altijd."],
  munten=ZWAAR_MUNTEN, lv=93, actie_klaar="zone11_rijdier:ploegos")

Q("zone11_r1_5_oma_plooi", "zij", "zone11_oma_plooi", "Post van Mientje",
  "Mager Mientje vluchtte ooit aan een vlieger weg uit het Keizerrijk. Ze landde in Hoogvads. Nu heeft ze haar oma geschreven. De brief zit in de boot van Ploeter.",
  [D("meld", meld("brief_mientje"), 1, "Haal de brief van Mientje op bij Smokkelaarster Ploeter aan De Uitmond", plek="npc:zone11_ploeter"),
   D("meld", meld("voorlezen"), 1, "Lees de brief voor aan Oma Plooi in Grauwbroek (ze ziet slecht)", plek="npc:zone11_oma_plooi"),
   D("meld", meld("antwoord"), 1, "Breng het antwoord van Oma Plooi naar de boot van Ploeter aan De Uitmond", plek="npc:zone11_ploeter"),
   D("praat", "zone11_oma_plooi", 1, "Ga terug naar Oma Plooi in Grauwbroek")],
  ["Mijn kleindochter? Ze leeft? Ze vloog weg aan een vlieger. Ik dacht: daar gaat ze, met de wind. Ze is aangekomen?",
   "Er is een brief, zeggen ze. Bij dat meisje met de lange roeispaan. Haal hem. Ik kan hem toch niet lezen. Jij leest hem voor."],
  "Een brief uit Hoogvads, voorgelezen, en een antwoord.",
  ["Ze komt. Ooit. Als het mag. Het mag nu, zeggen ze. (ze zet haar bril af en weer op) Ik zie het nog steeds slecht. Maar ik zie het.",
   "Dank je. Ik ga vanavond twee keer eten. Mientje moet het niet geloven."],
  lv=92, na=[HQ[1]])

Q("zone11_r1_6_blubs", "zij", "zone11_vlot", "Blubs in de sloot",
  "In de slootjes van Grauwbroek liggen Blubs. Plat als een vijgje. Ze bubbelen niet. Ze zijn hun badkuipjes kwijt, en een Blub moet badderen.",
  [D("meld", meld("voer_blub"), 8, "Geef acht magere Blubs in de slootjes van Grauwbroek een knabbel", plek="gebied:zone11_grauwbroek"),
   D("meld", meld("badkuip"), 3, "Zet drie badkuipjes terug in de slootjes van Grauwbroek", plek="poi:zone11_badkuip_1"),
   D("praat", "zone11_vlot", 1, "Ga terug naar Vrouw Vlot bij de sloten van Grauwbroek")],
  ["Een Blub moet bubbelen. Deze liggen alleen maar. Zo plat als een vijgje.",
   "Hun badkuipjes liggen op de kant. Omgekeerd. Iemand vond badderen te vrolijk. Zet ze terug, en geef ze wat te eten. Ronde Blubs blijven drijven."],
  "Acht Blubs en drie badkuipjes.",
  [vt("Blub. Blub. Blubblubblub!"),
   "Ze bubbelen. Het hele dorp ruikt naar zeep.",
   "Hier, het recept van mijn bubbelsoep. Hij bubbelt niet echt. Maar je denkt het wel."],
  items=[(item("blubbadje"), 1), (item("recept_bubbelsoep"), 1)], lv=92)

Q("zone11_r1_7_steentje", "zij", "zone11_tuitje", "Een steentje met een gezicht",
  "Tuitje vond bij De Uitmond een kiezel met een gekerfd gezichtje. Een te grote neus. Wie heeft hem verloren? Ze wil het weten voor ze hem houdt.",
  [D("meld", meld("steentje"), 3, "Vraag Ploeter (De Uitmond), Kaarsvet (De Kaarskelder) en Opa Zucht (Zuchtdorp) van wie het steentje is", plek="npc:zone11_ploeter"),
   D("praat", "zone11_tuitje", 1, "Ga terug naar Tuitje bij de pomp van Zuchtdorp")],
  ["Kijk. Een steentje met een gezicht. Het lag bij De Uitmond, in het riet. Het lacht een beetje scheef.",
   "Van wie is het? Ik wil het niet houden als het van iemand is. Ik wil het wel heel graag houden."],
  "Drie vragen over een steentje.",
  ["Dus hij is van iemand die hem kwijt wilde raken. Zodat iemand anders hem vond. Dat ben ik.",
   "(ze houdt hem vast alsof hij gloeit) Ik loop je achterna in Zuchtdorp. Een beetje. Als je het goed vindt."],
  lv=92, na=[HQ[0]], actie_klaar=titel("vr_gelukbrenger"))

Q("zone11_r1_8_kraaien", "zij", "zone11_strijk", "Kraaien zonder lied",
  "De Leegkraaien van het Keizerrijk stalen alle liedjes van de dorpen. Niet om te zingen. Gewoon om ze te hebben. Muzikant Strijk speelt al twintig jaar zonder snaren.",
  [D("opvrolijk", mob("leegkraai"), 8, "Vrolijk acht Leegkraaien op in het grauwe land tussen de dorpen", plek="gebied:zone11_land1"),
   D("meld", meld("liedje_vangen"), 5, "Vang de vijf liedjes die ze uitspugen voor ze wegfladderen: klik op de vliegende notenwolkjes in de dorpen", plek="poi:zone11_liedje_1"),
   D("praat", "zone11_strijk", 1, "Ga terug naar Muzikant Strijk in Stilleveen")],
  ["Ze stalen alle liedjes van het dorp. Niet om te zingen. Gewoon om ze te hebben. Zo gaat dat hier.",
   "Als een kraai blij wordt, spuugt hij een liedje uit. Het fladdert weg, naar het dichtstbijzijnde huis. Vang het. Met je handen. Zachtjes."],
  "Acht kraaien en vijf liedjes.",
  ["Snaren! (hij spant de liedjes over zijn viool) Van kraaienliedjes gemaakt. Ze zijn een beetje vals. Net als de kraaien.",
   "Stilleveen heeft weer een eigen liedje. Hier, ik heb het op een schijf gekrast. Zachtjes. Met een kraaienveer."],
  munten=ZWAAR_MUNTEN, items=[(item("muziekschijf_stilleveen"), 1)], lv=93, na=[HQ[2]], actie_klaar=titel("vr_liedjesvanger"))

Q("zone11_r1_9_vogelverschrikker", "zij", "zone11_voor", "De Keizerlijke Vogelverschrikker",
  "Op elke akker van de dorpen staat een vogelverschrikker in Keizerskleren, met een te klein kroontje. Hij moest de guhs bang maken. Niet de vogels.",
  [D("meld", meld("vogelverschrikker"), 4, "Kleed vier vogelverschrikkers op de akkers om tot guhs (een sjaal, een hoed, een bloem, een glimlach van een wortel)",
     plek="poi:zone11_vogelverschrikker_1"),
   D("praat", "zone11_voor", 1, "Ga terug naar Boer Voor op Holle Hoeve")],
  ["Hij moest de guhs bang maken. Niet de vogels. De vogels vonden hem gezellig.",
   "Vier staan er nog. Een bij Holle Hoeve, een bij Mageroord, een bij Stilleveen, een bij Kruimelkuil. Kleed ze om. Ze verdienen het."],
  "Vier vogelverschrikkers, omgekleed.",
  [vt("De vogelverschrikkers zien eruit als guhs. Een kraai gaat er op zitten. Het lijkt of ze knuffelen."),
   "Ik heb een kleintje voor je gemaakt. Van stro en een knoop. Hij schrikt niemand af. Dat is zijn talent."],
  items=[(item("vogelverschrikkertje"), 1)], lv=94, na=[HQ[3]])

# ===== ring II: De Pompgordel (10) ================================================================================================
Q("zone11_r2_1_lekke_buis", "zij", "zone11_pikhouweel", "Thuis in een buis",
  "Kamp Lekke Buis is een lege leiding met een kampvuur. Het galmt. Het tocht. Het is geen huis. Pikhouweel wil dat het een huis wordt.",
  [D("meld", meld("hangmat"), 1, "Haal een baal wit pluis voor hangmatten bij De Pluismolen", plek="poi:zone11_pluisbaal"),
   D("meld", meld("soepketel"), 1, "Vraag Ketelmeester Raclette om een soepketel, bij De Kaasgasketels (na Orders van de generaal)", plek="npc:zone11_raclette"),
   D("meld", meld("lampje_buis"), 1, "Vraag Kelderguh Kaarsvet om een lampje voor de buis, in De Kaarskelder", plek="npc:zone11_kaarsvet"),
   D("meld", meld("sokken_pakje"), 1, "Haal het pakje sokken van Knus op: het ligt bij de ingang van Kamp Lekke Buis", plek="poi:zone11_sokken_pakje"),
   D("praat", "zone11_pikhouweel", 1, "Ga terug naar Ploegbaas Pikhouweel in Kamp Lekke Buis")],
  ["Een buis is een gang die niet wil dat je blijft. Wij blijven toch.",
   "Hangmatten van pluis, een soepketel, een lampje. En Knus stuurt sokken. Ze stuurt altijd sokken. Altijd één te veel."],
  "Pluis, een ketel, een lampje en een pakje sokken.",
  ["Nu is het een buis met een deurmat. Dat is een huis.",
   "(in het pakje zitten elf sokken, er zijn tien mijnwerkers) Eentje over. \"Voor wie er nog komt,\" staat erbij. Hier. Een hangmat ook. Opgerold."],
  items=[(item("buishangmat"), 1)], lv=94, na=[HQ[4]])

Q("zone11_r2_2_grote_pomp", "zij", "zone11_lekje", "De pomp die niet stopt",
  "De Grote Pomp is de grootste jaknikker van de gordel. Hij knikt al veertig jaar ja. Op alles. Sinds kort knikt hij ook als niemand iets vraagt.",
  [D("meld", meld("pomp_vol"), 1, "Vrolijk De Grote Pomp op, de jaknikker die tot leven kwam (een veldbaas: neem vrienden mee)", plek="gebied:zone11_grote_pomp"),
   D("praat", "zone11_lekje", 1, "Ga terug naar Pompwachter Lekje in Kamp Lekke Buis")],
  ["Hij knikt al veertig jaar ja. Op alles. Nu heeft hij besloten dat hij zelf ook iets wil. Hij wil alles.",
   "Ik heb er veertig jaar op een knop gedrukt. AAN. Ik weet niet waar UIT zit. Misschien weet jij het."],
  "De Grote Pomp.",
  ["Hij knikt nee. Voor het eerst. Ik ben trots op hem.",
   "(er druppelt water van zijn kraanhoed) Dat is niet zielig. Dat is blijdschap. Uit een kraan."],
  munten=ZWAAR_MUNTEN, loot="episch", lv=95, na=[HQ[5]])

Q("zone11_rq_draisine", "rijdier", "zone11_spaak", "Over de buizen",
  "De Vadsleidingen zijn dood en ze bloeien. Ze lopen overal heen: naar elke muur, naar elk dorp. Monteur Spaak wil er een karretje op zetten. Hij heeft wielen nodig.",
  [D("meld", meld("wiel"), 4, "Haal vier wielen bij de kranen van de stilgevallen pompstations (Noord, Oost, Zuid en De Grote Pomp)", plek="poi:zone11_wiel_noord"),
   D("meld", meld("hendel"), 1, "Vraag Ketelmeester Raclette om een hendel, bij De Kaasgasketels", plek="npc:zone11_raclette"),
   D("meld", meld("draisine_rit"), 1, "Rij de draisine één keer over het hele buizennet van de gordel (vertrek bij Kamp Lekke Buis)", plek="poi:zone11_draisine_start"),
   D("praat", "zone11_spaak", 1, "Ga terug naar Monteur Spaak in Kamp Lekke Buis")],
  ["De buizen lopen overal heen. Naar elke muur, naar elk dorp. Ze zijn dood. Maar een dode buis is een prachtige weg.",
   "Vier wielen. Die zitten aan de kranen van de stations: kraanwielen, net zo rond als gewone. En een hendel. Raclette heeft hendels. Hij heeft alles van ijzer."],
  "Vier wielen, een hendel en één rit.",
  ["Hij rijdt! Hij piept, hij rammelt, hij rijdt! Over de buis gaat hij harder dan alles. Op de grond is hij een slak. Dat is zijn karakter.",
   "Hij is van jou. Pomp zelf. Neem iemand mee: met z'n tweeën pomp je sneller."],
  munten=ZWAAR_MUNTEN, lv=96, na=[HQ[7]], actie_klaar="zone11_rijdier:pompdraisine")

Q("zone11_r2_3_pluisspoken", "zij", "zone11_wiekje", "Kussens van pluis",
  "Uit de wieken van De Pluismolen waaien Pluisspoken: wolken van grauwe pluis met twee gaatjes als ogen. Molenaar Wiekje denkt dat de pluis niet grauw is. Alleen moe.",
  [D("opvrolijk", mob("pluisspook"), 8, "Vrolijk acht Pluisspoken op rond De Pluismolen", plek="gebied:zone11_pluismolen"),
   D("meld", meld("pluiszak_onderdak"), 3, "Geef drie zakken wit pluis aan Smokkelaarster Ploeter aan De Uitmond: zij vaart ze naar de vluchtelingen in Onderdak",
     plek="npc:zone11_ploeter"),
   D("praat", "zone11_wiekje", 1, "Ga terug naar Molenaar Wiekje bij De Pluismolen")],
  ["Pluis is niet grauw. Pluis is moe. Hij komt van zo ver. Uit een zwammendorp, stel je voor.",
   "Maak ze blij en hun pluis wordt weer wit en zacht. Dan maken we er kussens van. Voor Onderdak. Daar slapen ze op stenen."],
  "Acht Pluisspoken en drie zakken pluis.",
  ["Er kwam een brief van Knus, met de boot mee terug. \"Kussens! Van pluis uit Zwamzoet! Dat is ver gereisd voor een kussen. Ik heb er een sloop omheen gebreid.\"",
   "Deze is voor jou. Ook met een sloop. Ze breit sneller dan ik maal."],
  items=[(item("zwamzoetpluis_kussen"), 1)], lv=95, na=[HQ[5]])

Q("zone11_r2_4_leidingen", "zij", "zone11_pikhouweel", "Waar loopt dit heen?",
  "Drie pompstations hebben een wandpaneel vol buisstukken. Zet ze goed, en het water loopt niet meer naar de Schaal, maar naar een moestuin. Pikhouweel wil soep.",
  [D("meld", spel("leidingpuzzel:gespeeld"), 3, "Doe de Leidingpuzzel op de wandpanelen van drie pompstations (Noord, Oost en Zuid) en leid het water naar drie moestuinen",
     plek="poi:zone11_leidingpaneel_noord"),
   D("praat", "zone11_pikhouweel", 1, "Ga terug naar Ploegbaas Pikhouweel in Kamp Lekke Buis")],
  ["Water wil omlaag. Vads wil naar wie het deelt. Mika's willen naar de Schaal. Iedereen wil ergens heen. Ik wil soep.",
   "Drie panelen. Drie moestuinen. Draai tot het klopt. Ik kan het niet: ik draai alles met een houweel."],
  "Drie panelen, drie moestuinen.",
  ["Drie moestuinen in de gordel. Er groeien al radijsjes. Rood! In de gordel!",
   "Hier, het recept. Gordelgroente. Je gooit alles in een pan wat in een moestuin groeit. Klaar."],
  items=[(item("recept_gordelgroente"), 1)], lv=95, na=[HQ[5]])

Q("zone11_r2_5_raclette", "zij", "zone11_raclette", "Een ketel voor iets lekkers",
  "Ketelmeester Raclette heeft veertig jaar gas gestookt. Nu zijn de ketels uit en heeft hij een vest. Hij wil nog één keer iets stoken. Iets waar iemand blij van wordt.",
  [D("meld", meld("brood"), 1, "Haal brood bij de bakkerskar op het plein van Stilleveen", plek="poi:zone11_brood"),
   D("meld", meld("kaas"), 1, "Haal kaas bij Ketelmeester Raclette zelf (hij smelt toch)", plek="npc:zone11_raclette"),
   D("meld", meld("vork"), 1, "Haal een lange vork bij De Stempelfabriek (het rek met de lange stempelstelen)", plek="poi:zone11_vork"),
   D("meld", meld("fondue"), 1, "Maak kaasfondue in de koudste ketel van De Kaasgasketels", plek="poi:zone11_ketel_2"),
   D("praat", "zone11_raclette", 1, "Ga terug naar Ketelmeester Raclette bij De Kaasgasketels")],
  ["Ik heb veertig jaar gas gestookt. Ik wil één keer iets stoken waar iemand blij van wordt.",
   "Fondue. Brood, kaas, een vork. Kaas heb ik. Ik ben kaas. Een beetje."],
  "Brood, kaas, een lange vork en de koudste ketel.",
  ["Ze dopen! Ze dopen in mij! Nou ja, in mijn kaas. Dat is bijna hetzelfde.",
   "Hier. Het recept. Ketelfondue. Stap één: zorg dat de ketel uit is. Dat is het moeilijkste."],
  munten=ZWAAR_MUNTEN, items=[(item("recept_ketelfondue"), 1)], lv=95, na=[HQ[6]], actie_klaar=titel("vr_smeltend"))

Q("zone11_r2_6_pompmuisjes", "zij", "zone11_lekje", "Muisjes in het wiel",
  "In Pompstation Oost rennen magere muisjes in een tredmolen die een hulppomp aandrijft. Ze rennen omdat het wiel draait. Het wiel draait omdat ze rennen.",
  [D("meld", meld("voer_muisje"), 6, "Geef zes magere muisjes in Pompstation Oost een kruimel", plek="poi:zone11_pomp_oost"),
   D("meld", meld("tredmolen"), 1, "Zet de tredmolen van Pompstation Oost stil", plek="poi:zone11_tredmolen"),
   D("meld", meld("windmolentje"), 1, "Zet er een windmolentje voor in de plaats, naast de tredmolen", plek="poi:zone11_windmolentje"),
   D("praat", "zone11_lekje", 1, "Ga terug naar Pompwachter Lekje in Kamp Lekke Buis")],
  ["Ze rennen omdat het wiel draait. Het wiel draait omdat ze rennen. Niemand weet wie begon.",
   "Voer ze eerst. Een muisje met een volle buik stapt vanzelf uit een wiel. Dan het wiel stil, en een windmolentje ervoor. Wind rent nooit moe."],
  "Zes muisjes, een tredmolen, een windmolentje.",
  ["Dit muisje wil niet uit het wiel. Het vindt het leuk.",
   "Neem het maar mee, dan heeft het een groter wiel: jou."],
  lv=95, actie_klaar="zone11_huisdier:pompmuisje")

Q("zone11_r2_7_slangen", "zij", "zone11_spaak", "Slangen in de buis",
  "Om de stilgevallen buizen kronkelen Pijpslangen: slangen van grauw buisijzer met een kraantje als staart. Ze knijpen nog. Uit gewoonte.",
  [D("opvrolijk", mob("pijpslang"), 8, "Vrolijk acht Pijpslangen op langs de buizen van de Pompgordel", plek="gebied:zone11_land2"),
   D("praat", "zone11_spaak", 1, "Ga terug naar Monteur Spaak in Kamp Lekke Buis")],
  ["Ze denken dat zij de buis zijn. Ze zijn gewoon slangen. Heel lange, verwarde slangen.",
   "Mijn draisines rijden er tegenaan. Dan knijpen ze. Dan rijdt er niks meer."],
  "Acht Pijpslangen.",
  [vt("De slang ontkrult, kijkt om zich heen en ruikt aan een bloem. Hij is groen. Hij wist niet dat hij groen was."),
   "Mooi. Nu kan alles weer rollen. Bedankt. Hier, voor de moeite."],
  lv=95, na=[HQ[4]])

Q("zone11_r2_8_stempel", "zij", "zone11_comte", "Een stempel met een hartje",
  "Stempelmeester Comté heeft tienduizend stempels gemaakt. AFGEKEURD, AFGEWEZEN, NIET RELEVANT. Hij wil er één maken die hij zelf zou willen krijgen.",
  [D("meld", meld("rubber"), 1, "Haal rubber van een oud draisinewiel bij Kamp Lekke Buis", plek="poi:zone11_rubber"),
   D("meld", meld("poster_stuk"), 1, "Scheur een stukje van een poster op de tweede muur, bij De Wijsvingerpoort", plek="poi:zone11_poster_stuk"),
   D("meld", meld("roze_inkt"), 1, "Haal roze inkt in De Kleurkelder (na Een vinger die wijst)", plek="poi:zone11_roze_inkt"),
   D("meld", meld("goed_zo"), 1, "Breng alles naar Stempelmeester Comté in De Stempelfabriek", plek="npc:zone11_comte"),
   D("praat", "zone11_comte", 1, "Praat met Stempelmeester Comté")],
  ["Ik maak stempels. AFGEKEURD, AFGEWEZEN, NIET RELEVANT. Ik heb er tienduizend gemaakt. Nooit een die ik zelf zou willen krijgen.",
   "Rubber, een stukje poster voor de vorm, en inkt. Roze. Die heb ik niet. Niemand hier heeft roze. Behalve iemand onder de stad, zeggen ze."],
  "Rubber, een stukje poster, roze inkt.",
  [vt("De stempel zegt GOED ZO, met een hartje."),
   "Ik heb hem op mijn eigen hand gezet. Ik kijk er steeds naar. Hier, jij krijgt de eerste. Je kunt er boeken en kaarten mee stempelen."],
  items=[(item("stempel_goed_zo"), 1)], lv=96, na=[HQ[7]])

Q("zone11_r2_9_schoorsteen", "zij", "zone11_lekje", "De hoogste schoorsteen",
  "Pompstation Noord heeft de hoogste schoorsteen van de gordel: vierenzestig blokken. Binnenin gaat een trap omhoog. Pompwachter Lekje is er nooit geweest. Hij heeft hoogtevrees en een boterham.",
  [D("meld", meld("schoorsteen_top"), 1, "Klim de binnentrap van de schoorsteen van Pompstation Noord op, helemaal naar de top", plek="poi:zone11_schoorsteen"),
   D("praat", "zone11_lekje", 1, "Ga terug naar Pompwachter Lekje in Kamp Lekke Buis")],
  ["Van daar zie je alles. Ook dingen die je niet wilt zien. Neem een boterham mee.",
   "Bovenin heeft ooit iets gewoond, zeggen ze. Iets met lange poten. Het is weg. Er ligt nog wel iets."],
  "De binnentrap van de schoorsteen.",
  ["Je hebt alles gezien? De muren, de stad, de trap, en daarachter... hem? (hij eet zijn boterham, heel langzaam) Ik blijf hier beneden.",
   "Wat lag er boven? Munten met een pomp erop? Hou ze. Een pomp heb ik al genoeg gezien."],
  lv=95, na=[HQ[4]])

# ===== ring III: Grauwhoven (11) ==================================================================================================
Q("zone11_r3_1_wachtrij", "zij", "zone11_volgende", "Achteraan aansluiten",
  "Op het Plein van de Wachtrij staat een zigzagrij. Al veertig jaar. Mevrouw Volgende is nummer vier. Voor haar staan steeds drie anderen, met steeds iets anders wat ze komen halen.",
  [D("meld", meld("wachtrij_hulp"), 6, "Help zes guhs in de zigzagrij met wat ze komen halen (een formulier om te trouwen, een stempel voor een verjaardag, toestemming om te niezen)",
     plek="poi:zone11_wachtende_1"),
   D("praat", "zone11_volgende", 1, "Ga terug naar Mevrouw Volgende op het Plein van de Wachtrij")],
  ["Ik sta hier veertig jaar. Waarvoor weet ik niet meer. Als ik vooraan ben, hoor ik het.",
   "Help die voor me. Dan schuif ik op. Iedereen schuift op. Dat heet vooruitgang."],
  "Zes guhs in de rij.",
  ["Ik ben vooraan! Er is niemand! Er is... een bankje.",
   "O. Ik kwam voor een bankje. Om op te zitten tijdens het wachten. (ze gaat zitten) Hier, er is er nog een. Neem maar. Ik heb er veertig jaar op gewacht."],
  items=[(item("wachtrijbankje"), 1)], lv=96, na=[HQ[8]], actie_klaar=titel("vr_volgende"))

Q("zone11_r3_2_posters", "zij", "zone11_kwast", "Plakken maar",
  "In elke wijk van Grauwhoven hangen posters. MAGER IS MOOI. DELEN IS DOM. Moeder Kwast heeft een la vol kindertekeningen. Ze passen precies over een poster.",
  [D("meld", meld("posters_wijk"), 3, "Doe Posterplakken op de pleinen van drie wijken van Grauwhoven: plak de kindertekeningen uit De Kleurkelder over de posters",
     plek="poi:zone11_posterplein_1"),
   D("praat", "zone11_kwast", 1, "Ga terug naar Moeder Kwast in De Kleurkelder")],
  ["Een poster is een muur die praat. Laat hem dan iets aardigs zeggen.",
   "Pas op voor het Oogje op de paal. Waar zijn licht valt, plak je niet. Wacht. Kleur is geduldig."],
  "Posters in drie wijken.",
  ["Drie wijken vol koeien en zonnetjes. De posters zeggen nu: KIJK EEN KOE.",
   "Deze heb ik bewaard. De eerste. Van Pommeltje, zes jaar. Hang hem thuis op."],
  items=[(item("tekening_koe"), 1)], lv=96, na=[HQ[8]])

Q("zone11_r3_3_stempelkolos", "zij", "zone11_stilton", "De stempel die zelf stempelt",
  "In Het Stempelpaleis staat de grootste stempel van het rijk: De Stempelkolos. Negenhonderd jaar stempelde hij AFGEWEZEN. Gisteren kwam hij tot leven.",
  [D("meld", meld("kolos_vol"), 1, "Vrolijk De Stempelkolos op in Het Stempelpaleis (een veldbaas: neem vrienden mee)", plek="gebied:zone11_stempelkolos"),
   D("praat", "zone11_stilton", 1, "Ga terug naar Hoofdarchivaris Stilton in Het Stempelpaleis")],
  ["Hij stempelt al negenhonderd jaar AFGEWEZEN. Gisteren stempelde hij de trap. En de kat. En mij.",
   "Ik heb het reglement gelezen. Er staat niks in over een stempel die loopt. Dat maakt het erg."],
  "De Stempelkolos.",
  ["Hij stempelt een hartje. Op de vloer. Op de muur. Op mijn voorhoofd. Ik laat het zitten.",
   "Het archief ruikt naar inkt en naar iets nieuws. Ik denk dat het hoop is. Ik heb er geen map voor."],
  munten=ZWAAR_MUNTEN, loot="episch", lv=97, na=[HQ[9]])

Q("zone11_rq_vlieger", "rijdier", "zone11_knipsel", "Een vlieger van formulieren",
  "Op het dak van Het Stempelpaleis zit Vliegermaker Knipsel, vol plakband. Hij zegt dat afgewezen papier het best vliegt. Het heeft niks meer te verliezen.",
  [D("meld", meld("afgewezen_aanvraag"), 12, "Verzamel twaalf afgewezen aanvragen in het archief van Het Stempelpaleis", plek="poi:zone11_aanvraag_1"),
   D("meld", meld("goedgekeurd"), 1, "Laat Loketklerk Leerdammer de gevouwen vlieger GOEDGEKEURD stempelen, aan Het Grote Loket", plek="npc:zone11_leerdammer"),
   D("meld", meld("vliegersprong"), 1, "Spring met de vlieger van de top van De Omroeptoren", plek="poi:zone11_omroeptop"),
   D("praat", "zone11_knipsel", 1, "Ga terug naar Vliegermaker Knipsel op het dak van Het Stempelpaleis")],
  ["Afgewezen papier vliegt het best. Het heeft niks meer te verliezen.",
   "Twaalf aanvragen. Stoffer zegt dat er een miljoen liggen. Neem de droevigste. Die zijn het lichtst."],
  "Twaalf aanvragen, één stempel, één sprong.",
  ["Je vloog! Over de hele stad! Ik zag je vanaf hier. Je zwaaide. Ik zwaaide terug. Toen viel er plakband van me af.",
   "Hij is van jou. Spring van iets hoogs, en hij draagt je ver. Hij landt altijd zacht. Papier valt nooit hard."],
  munten=ZWAAR_MUNTEN, lv=97, na=[HQ[9]], actie_klaar="zone11_rijdier:formulierenvlieger")

Q("zone11_r3_4_stempelpootje", "zij", "zone11_stilton", "Een stempel die wegliep",
  "Uit het archief is een klein levend stempeltje weggelopen. Het wilde alleen nog hartjes stempelen. Overal in de stad staan nu roze hartjes. Op de stoep, op een deur, op een kat.",
  [D("meld", meld("hartje"), 8, "Volg de gestempelde hartjes door Grauwhoven", plek="poi:zone11_hartje_1"),
   D("meld", meld("stempelpootje"), 1, "Vind het stempeltje in de oude bakkerij van Grauwhoven", plek="poi:zone11_stempelpootje"),
   D("praat", "zone11_stilton", 1, "Ga terug naar Hoofdarchivaris Stilton in Het Stempelpaleis")],
  ["Een stempel mag niet kiezen. Dat staat in het reglement. Ik heb het reglement geschreven. Ik ben er niet meer zo zeker van.",
   "Volg de hartjes. Het stempelt alles wat het leuk vindt. Het vindt veel leuk."],
  "Acht hartjes en een stempeltje.",
  ["Het wil met jou mee. Het stempelt je mouw. Er staat: MIJN.",
   "Ik ga het reglement herschrijven. Artikel 1: een stempel mag kiezen. Artikel 2: zie artikel 1."],
  lv=97, na=[HQ[9]], actie_klaar="zone11_huisdier:stempelpootje")

Q("zone11_r3_5_kleurvlekje", "zij", "zone11_kwast", "Een vlek die niet weg wil",
  "Door De Kleurkelder loopt een levend vlekje verf. Het wil in geen potje. Het is het laatste stukje kleur dat Moeder Kwast nooit kon vangen. Het heeft honger. Naar kleur.",
  [D("meld", meld("kleur_stad"), 6, "Breng het vlekje zes kleuren uit de stad: tik op het rood van de bakkerij, het geel van de school, en vier andere kleuren van Grauwhoven",
     plek="poi:zone11_kleur_1"),
   D("praat", "zone11_kwast", 1, "Ga terug naar Moeder Kwast in De Kleurkelder")],
  ["Het is het laatste stukje kleur dat ik nooit kon vangen. Het wil niet in een potje. Het wil rondlopen. Dat snap ik.",
   "Het eet kleur. Laat het proeven: het rood van de bakkerij, het geel van de school. Zes kleuren. Dan is het vol."],
  "Zes kleuren voor een vlekje.",
  [vt("Het vlekje wordt alle kleuren tegelijk en springt op je schouder."),
   "Het heeft gekozen. Niet een potje. Jou. Zorg goed voor het. Het wordt de kleur van waar het zit."],
  lv=98, na=[HQ[11]], actie_klaar="zone11_huisdier:kleurvlekje")

Q("zone11_r3_6_holhonden", "zij", "zone11_kluif", "Brave hond",
  "Rond de wachtrij waken Holhonden: honden van mist met een grauwe halsband en een nummertje. Ze halen alles. Ze geven het nooit terug.",
  [D("opvrolijk", mob("holhond"), 6, "Vrolijk zes Holhonden op in de straten van Grauwhoven", plek="gebied:zone11_stad"),
   D("meld", meld("stokje"), 1, "Gooi een stokje op het Plein van de Wachtrij en raap het op als een hond het voor je voeten laat vallen", plek="poi:zone11_stokje"),
   D("praat", "zone11_kluif", 1, "Ga terug naar Hondenoppas Kluif bij het Plein van de Wachtrij")],
  ["Ze haalden alles. Maar ze gaven het nooit terug. Geef-hier is een spel voor twee, niet voor één.",
   "Maak ze blij. Gooi dan een stokje. Een blije hond brengt het terug. Een heel blije laat het vallen. Voor je voeten. Dat is geven."],
  "Zes Holhonden en één stokje.",
  ["Hij geeft hem! Hij geeft hem gewoon! Brave hond!",
   "Hier, mijn tweede fluitje. Fiet. Ze komen niet als je fluit. Ze komen als ze willen. Maar dan fluit je wel mooi."],
  items=[(item("sierfluitje"), 1)], lv=97, na=[HQ[8]], actie_klaar=titel("vr_hondenvriend"))

Q("zone11_r3_7_archief", "zij", "zone11_stoffer", "Het archief van Nooitgenoeg",
  "In het archief van Het Stempelpaleis ligt over iedereen een dossier. Ook over de vijf Vingers van de Keizer. Juffrouw Stoffer wil ze lezen. Allemaal. Met een stofdoek.",
  [D("meld", meld("dossier"), 5, "Vind de vijf dossiers van de Vingers in het archief van Het Stempelpaleis: DE PINK, DE RING, DE WIJS, DE LANGE en DE DUIM",
     plek="poi:zone11_dossier_1"),
   D("praat", "zone11_stoffer", 1, "Ga terug naar Juffrouw Stoffer in het archief")],
  ["Ze hielden alles bij. Behalve wat er toe deed.",
   "Vijf dossiers. Ergens in kast V. Of W. Of onder de ladder. Ik weet het niet. Ik ben bibliothecaresse, geen archivaris. Dat is een verschil."],
  "Vijf dossiers in het archief.",
  ["Vijf dossiers, en bij elke Vinger staat onderaan in hetzelfde handschrift: nooit tevreden.",
   "Dat gaat niet over hen. Dat gaat over wie het schreef. (ze schrijft heel lang) Ik heb er een bladzijde van gemaakt. Voor in je Gids."],
  lv=97, na=[HQ[9]], actie_klaar=titel("vr_archivaris"))

Q("zone11_r3_8_omroep", "zij", "zone11_halloumi", "Radio Guh",
  "Toetermeester Halloumi heeft veertig jaar hetzelfde bandje gedraaid. Nu mag hij kiezen wat de toeters zeggen. Hij weet niet wat hij moet kiezen. Piep.",
  [D("meld", meld("verzoekje"), 5, "Verzamel vijf verzoekjes in de stad: een liedje, een groet, een recept, een mop en een slaapliedje (vraag het de mensen van Grauwhoven)",
     plek="npc:zone11_volgende"),
   D("meld", meld("uitzending"), 1, "Zend de verzoekjes uit door de grote toeter boven in De Omroeptoren", plek="poi:zone11_grote_toeter"),
   D("praat", "zone11_halloumi", 1, "Ga terug naar Toetermeester Halloumi boven in De Omroeptoren")],
  ["Ik heb veertig jaar hetzelfde bandje gedraaid. Nu mag ik kiezen. Ik weet niet wat ik moet kiezen. Help.",
   "Vraag het de mensen. Piep. Wat willen ze horen? Ik heb het nooit gevraagd. Niemand heeft het mij ooit gevraagd."],
  "Vijf verzoekjes en één uitzending.",
  ["Goedemorgen Grauwhoven! Piep! Elke ochtend om acht uur een verzoekje. Ik heb het rooster al gemaakt.",
   "Hier, een schijf met de eerste uitzending. Je hoort mij piepen. Twee keer. Dat hoort erbij."],
  items=[(item("muziekschijf_grauwhoven"), 1)], lv=98, na=[HQ[11]], actie_klaar=titel("vr_omroeper"))

Q("zone11_r3_9_kleuren", "zij", "zone11_kwast", "Alle kleuren terug",
  "De golf van kleur ging over de hele stad. Bijna de hele stad. Er zijn hoekjes die hij vergat: een steegje, een put, een wasknijper. Moeder Kwast heeft nog een paar potjes.",
  [D("meld", meld("hoekje"), 7, "Verf zeven hoekjes die de golf vergat, met de laatste potjes van Moeder Kwast", plek="poi:zone11_hoekje_1"),
   D("praat", "zone11_kwast", 1, "Ga terug naar Moeder Kwast in De Kleurkelder")],
  ["Overal kleur. Behalve daar. En daar. Iemand moet de hoekjes doen. Iemand doet altijd de hoekjes.",
   "Neem deze potjes. Ze zijn bijna leeg. Bijna leeg is genoeg voor een hoekje."],
  "Zeven vergeten hoekjes.",
  ["Nu is alles gekleurd. Ook de wasknijper. Vooral de wasknijper.",
   "Hier. Mijn oudste kwast. Hij heeft de hele stad bewaard. Nu mag hij met jou mee."],
  munten=ZWAAR_MUNTEN, items=[(item("kwast_van_kwast"), 1)], lv=98, na=[HQ[11]], actie_klaar=titel("vr_hoekjesverver"))

Q("zone11_r3_10_brievenbus", "zij", "zone11_wisselpost", "Niet relevant",
  "Postguh Wisselpost kwam uit Onderdak om de post van de stad te bezorgen. Hij hoorde van de briefjes in de tas van Krabbel. Brieven die nooit bezorgd zijn. Hij heeft er buikpijn van.",
  [D("meld", meld("brievenbus"), 3, "Volg waar de Kinderbriefjes gebleven zijn: de brievenbus aan een toeterpaal, de prullenbak van het hof en een dakgoot waar de wind ze heen blies",
     plek="poi:zone11_brievenbus_1"),
   D("geheim", "teller:zone11_briefje", 4, "Vind de eerste vier Kinderbriefjes, ergens in het Keizerrijk (rechtsklik erop)", plek="poi:zone11_briefje_15"),
   D("praat", "zone11_wisselpost", 1, "Ga terug naar Postguh Wisselpost bij de toeterpalen van Grauwhoven")],
  ["Brieven die nooit bezorgd zijn. Dat is het ergste wat een postguh kan horen. Ik heb er buikpijn van.",
   "Waar zijn ze? Brievenbus, prullenbak, de wind. Zo gaat post hier. Ik wil weten hoe ver ze kwamen."],
  "Drie plekken en vier briefjes.",
  ["Vier. Er zijn er meer. Veel meer. Ik voel het aan mijn tas.",
   "Vind ze allemaal. Achtentwintig, zegt Krabbel. Dan bezorgen we ze. Samen. Ooit. Als we weten waar hij woont."],
  munten=ZWAAR_MUNTEN, lv=97, na=[HQ[10]])

# ===== ring IV: De Hongertrappen (6) ==============================================================================================
Q("zone11_r4_1_vingerwacht", "zij", "zone11_nogsteeds", "De Vingerwacht",
  "Op een terras van De Hongertrappen staan vijf grauwe beelden van de Vingers: Pink, Ring, Wijs, Lange en Duim. De Keizer liet ze hakken toen de echte zacht werden. Ze bewegen.",
  [D("meld", meld("vingerwacht_vol"), 1, "Vrolijk De Vingerwacht op, de vijf grauwe beelden op hun terras van De Hongertrappen (een veldbaas: neem vrienden mee)",
     plek="gebied:zone11_vingerwacht"),
   D("praat", "zone11_nogsteeds", 1, "Ga terug naar Wachter Nogsteeds in Kamp Laatste Tree")],
  ["De Keizer liet ze hakken. Van steen. Omdat de echte zacht werden. Een beeld wordt niet zacht. Dacht hij.",
   "Ik heb negenhonderd jaar stilgestaan. Zij ook. Maar zij doen nu iets anders. Dat mag niet zomaar."],
  "De vijf beelden van De Vingerwacht.",
  ["Er groeit een bloem uit elk beeld. Zelfs uit de Duim. Vooral uit de Duim.",
   "Ik ga er af en toe naast staan. Dan zijn we met zes. Zes stenen. Vijf met een bloem."],
  munten=ZWAAR_MUNTEN, loot="episch", lv=98, na=[HQ[13]])

Q("zone11_r4_2_schalen", "zij", "zone11_nogsteeds", "Elke honderdste tree",
  "Op elke overloop van De Hongertrappen staat een offerschaal. AFGIFTE, staat erin gekrast. Nogsteeds denkt dat een schaal die iets krijgt, mooi wordt.",
  [D("geheim", "teller:zone11_offerschaal", 10, "Leg in alle tien de offerschalen van De Hongertrappen iets neer om te geven (rechtsklik op de schaal)",
     plek="poi:zone11_offerschaal_1"),
   D("meld", meld("bloembak"), 4, "Pluk een bloem in elk van de vier ringen, voor de bloembakken die de schalen nu zijn (na Een volle haak)", plek="poi:zone11_bloem_1"),
   D("praat", "zone11_nogsteeds", 1, "Ga terug naar Wachter Nogsteeds in Kamp Laatste Tree")],
  ["Een schaal die iets krijgt, wordt mooi. Een schaal die alleen vraagt, blijft een schaal.",
   "Tien schalen. Tien keer iets geven. En als de trap groen wordt, worden het bakken. Dan wil ik bloemen erin. Uit alle vier de landen."],
  "Tien schalen en vier bloemen.",
  ["Tien schalen, vol bloemen. Ik kijk er elke dag naar. Ik kijk graag. Dat wist je al.",
   "Deze is voor jou. Een klein schaaltje, met een bloem. Hij vraagt niks."],
  munten=ZWAAR_MUNTEN, items=[(item("bloeischaaltje"), 1)], lv=99, na=[HQ[13]], actie_klaar=titel("vr_schalenvuller"))

Q("zone11_r4_3_blubs", "zij", "zone11_bolle", "Blubs op de trap",
  "Magere Blubs zijn de trap op gekropen, naar de Schaal. Ze dachten: daar is eten. Daar is nooit eten. Blub-oppas Bolle heeft een badje in het kamp. Het is leeg.",
  [D("meld", meld("voer_blub"), 8, "Geef acht magere Blubs op de overlopen van De Hongertrappen een knabbel", plek="gebied:zone11_trappen"),
   D("meld", meld("badje"), 1, "Laat de ronde Blubs in het badje van Kamp Laatste Tree rollen", plek="poi:zone11_badje"),
   D("praat", "zone11_bolle", 1, "Ga terug naar Blub-oppas Bolle in Kamp Laatste Tree")],
  ["Ze zijn naar boven gekropen. Naar de Schaal. Ze dachten: daar is eten. Daar is nooit eten.",
   "Voer ze. Een ronde Blub rolt vanzelf naar beneden. Naar het badje. Duw een beetje als hij twijfelt."],
  "Acht Blubs en een badje.",
  ["Acht Blubs in één badje. Het bubbelt zo hard dat de trap ervan trilt.",
   "(de badeend op haar hoofd piept) Hij wil dat je dit krijgt. Een trapbadje. Voor thuis. Blubs niet meegeleverd."],
  items=[(item("trapbadje"), 1)], lv=98, na=[HQ[12]])

Q("zone11_r4_4_piepvel", "zij", "zone11_piepvel", "Een cape zonder muisjes",
  "Graaf Piepvel heeft een nieuwe cape, met muisjes erop geborduurd. Zijn oude cape heeft hij nog in een zak: gemaakt van muisjespelsjes. Hij wil hem niet meer. Weggooien kan hij ook niet.",
  [D("meld", meld("cape"), 1, "Leg de oude cape van Graaf Piepvel als deken over de pieppiepmuisjes onder de pomp van Zuchtdorp", plek="poi:zone11_cape"),
   D("meld", meld("groeten"), 1, "Breng Graaf Piepvel de groeten van de muisjes, in Kamp Laatste Tree", plek="npc:zone11_piepvel"),
   D("praat", "zone11_piepvel", 1, "Praat met Graaf Piepvel in Kamp Laatste Tree")],
  ["Ik wil hem niet meer. Ik wil hem ook niet weggooien. Ik wil dat hij... terug is. Kan dat?",
   "Breng hem naar de muisjes. In Zuchtdorp. Onder de pomp. Ze hebben het koud. Ik weet niet of ze hem willen. Ik zou hem niet willen."],
  "Een oude cape en de groeten.",
  [vt("De muisjes kropen onder de cape. Hij is warm. Ze vielen in slaap. Je vertelt het Piepvel. Hij piept. Lang."),
   "(heel zacht) Dank je. Ik ben de Pink. Ik ben klein. Maar dit voelde groot."],
  lv=99, na=[HQ[15]], actie_klaar=titel("vr_pinkvriend"))

Q("zone11_r4_5_grijpers", "zij", "zone11_manchego", "Aangevers",
  "De Grijpers kunnen niet meer grijpen: hun haken hangen vol sokken. Ze staan maar wat. Grijpsergeant Manchego heeft een idee. Een haak kan ook iets aangeven.",
  [D("meld", meld("aangever"), 4, "Zet bij vier kampen een Grijper die soep aangeeft met zijn haak: De Kaarskelder, Kamp Lekke Buis, De Kleurkelder en Kamp Laatste Tree",
     plek="poi:zone11_aangever_1"),
   D("praat", "zone11_manchego", 1, "Ga terug naar Grijpsergeant Manchego in De Grijpkazerne")],
  ["Een haak kan ook iets aangeven. Je draait hem alleen om. Wie had dat gedacht. Niemand. Driehonderd jaar niemand.",
   "Vier kampen. Vier Grijpers. Ze willen iets doen. Laat ze soep aangeven. Ze hebben lange armen. Handig bij een ketel."],
  "Vier Grijpers bij vier kampen.",
  ["We heten nu Aangevers. Het staat op een bordje. Krabbel heeft het geschreven. Met kleurpotlood.",
   "(hij geeft je zijn derde haak, die van zijn helm) Voor de zekerheid. Niet om te grijpen. Om op te hangen. Een jas. Een sjaal."],
  lv=99, na=[HQ[14]], actie_klaar=titel("vr_omgekeerd"))

Q("zone11_r4_6_eerste_kom", "geheim", "zone11_nogsteeds", "De eerste kom",
  "Onder de onderste trede van De Hongertrappen zit een losse steen. Erachter: het kuiltje uit de herinnering. Zo groot als een bordje.",
  [D("meld", meld("eerste_kom"), 1, "Vind het kuiltje achter de losse steen onder de onderste trede van De Hongertrappen en leg er iets in", plek="poi:zone11_eerste_kom")],
  [vt("Onder de onderste trede zit iets los. Er tocht iets doorheen. Het ruikt naar heel lang geleden.")],
  "Een losse steen onder de onderste trede.",
  [vt("Een kuiltje in de grond, zo groot als een bordje. Er staat iets in gekrast, met kleine klauwtjes: MIJN. Het is leeg. Je legt er een kruimel in. Gewoon. Omdat het kan.")],
  lv=98, na=[HQ[13]], inleveren="zone11_nogsteeds", auto=True, actie_klaar=doe(titel("vr_kruimelgever"), "zone11_geheim:zone11_geheim_eerste_kom"))

# ===== everywhere and after the finale (4) ========================================================================================
Q("zone11_na_1_briefjes", "zij", "zone11_krabbel", "Post voor de Keizer",
  "Hofschrijver Krabbel stempelde de briefjes van de kinderen NIET RELEVANT. Hij kon ze nooit weggooien. Nu weet hij waar de Keizer woont. Ongeveer. Bij een kampvuur, in het westen.",
  [D("geheim", "teller:zone11_briefje", 28, "Vind alle achtentwintig Kinderbriefjes in het Keizerrijk", plek="poi:zone11_briefje_1"),
   D("meld", meld("briefjes_bezorgd"), 1, "Breng de briefjes samen met Krabbel naar Knuffelkamp en leg ze bij het kampvuur van Kok Knapperkorst", plek="npc:kok")],
  ["Achtentwintig. Ik heb er nooit één bezorgd. Ik dacht: hij leest alleen rapporten. Ik heb het nooit gevraagd.",
   "Ik weet waar hij woont. Ongeveer. Waar de kok koekjes bakt. Help me ze te vinden. Allemaal."],
  "Achtentwintig briefjes en één kampvuur.",
  [vt("De briefjes liggen in een stapeltje bij het kampvuur. Krabbel strijkt ze glad, een voor een. Hij stempelt er niks op."),
   "Ze zijn bezorgd. Mijn eerste. Ik ben nu postbode. Een beetje. Hier, het stapeltje dat over is. De dubbele. Kinderen schrijven vaak twee keer."],
  munten=ZWAAR_MUNTEN, items=[(item("stapeltje_briefjes"), 1)], lv=100, na=[HQ[17]], inleveren="kok", actie_klaar=titel("vr_postbode_van_het_keizerrijk"))

Q("zone11_na_2_welgenoeg", "zij", "zone11_kwast", "Welgenoeg",
  "Boven De Duimpoort hangt een bord: BURCHT NOOITGENOEG. Moeder Kwast vindt het een rare naam voor een huis. Ze heeft een beter woord. Het is maar drie letters.",
  [D("meld", meld("plank"), 1, "Verf een plank in De Kleurkelder, met het nieuwe woord van Moeder Kwast", plek="poi:zone11_plank"),
   D("meld", meld("welgenoeg"), 1, "Draag de plank de trap op en spijker hem over het woord NOOIT op het bord bij De Duimpoort", plek="poi:zone11_bord"),
   D("praat", "zone11_kwast", 1, "Ga terug naar Moeder Kwast in De Kleurkelder")],
  ["Nooitgenoeg is een rare naam voor een huis. Ik heb een beter woord. Het is maar drie letters.",
   "WEL. Groot. In alle kleuren. Ik verf, jij draagt. Ik ben te oud voor duizend treden. Jij niet."],
  "Een plank, een woord, een bord.",
  ["Burcht Welgenoeg. Ik heb het van beneden gezien. Met een verrekijker van Knipsel.",
   "Het past niet helemaal. De W steekt uit. Dat is goed. Zo zie je dat iemand het gedaan heeft."],
  munten=ZWAAR_MUNTEN, lv=100, na=[HQ[16]], actie_klaar=titel("vr_welgenoeg"))

Q("zone11_na_3_hand", "zij", "zone11_drukduim", "Vijf vingers, één hand",
  "De vijf Vingers stonden na de raid één keer samen. Ze hebben nog nooit samen gegeten. Maarschalk Drukduim wil ze bij elkaar aan de rand van de volle Schaal. Met koekjes.",
  [D("meld", meld("vingers_samen"), 3, "Geef Postguh Wisselpost in Grauwhoven de drie uitnodigingen: voor Hertogin Ringeling, Kanselier Wijsneus en Brie, de generaal",
     plek="npc:zone11_wisselpost"),
   D("praat", "zone11_piepvel", 1, "Nodig Graaf Piepvel zelf uit, in Kamp Laatste Tree"),
   D("meld", meld("plaatje"), 1, "Maak een plaatje van de vijf Vingers aan de rand van de volle Schaal, bij het kampvuur", plek="poi:zone11_plaatje"),
   D("praat", "zone11_drukduim", 1, "Ga terug naar Maarschalk Drukduim in De Duimpoort")],
  ["Vijf. Vingers. Nooit. Samen. Gegeten.",
   "Brieven. Voor. De anderen. Ik. Schrijf. Niet. Goed. Ik. Druk. Wel. Een. Duim. Erop."],
  "Vier uitnodigingen en één plaatje.",
  [vt("Ze zitten op de rand en eten koekjes uit de koekjespers. Niemand telt. Niemand wint. Ringeling vraagt wie er nog wil. Iedereen."),
   ("zone11_brie", "Ik heb een medaille voor iedereen! Grapje. Ik heb koekjes."),
   "Een. Hand. Hier. Het plaatje. Voor. Jou."],
  munten=ZWAAR_MUNTEN, items=[(item("sierfoto"), 1)], lv=100, na=[HQ[16]], actie_klaar=titel("vr_hand_in_hand"),
  praat={"zone11_piepvel": [
      "Een uitnodiging? Voor mij? Van de Duim? (piep) Met de anderen? Ringeling ook? Ze vond mij altijd te klein voor de tafel.",
      jij("Er is geen tafel. Het is een rand."),
      "Een rand. Daar pas ik op. Ik kom. Ik neem mijn cape mee. De nieuwe."]})

Q("zone11_na_4_brieven", "zij", "zone11_wisselpost", "Uit Nooitgenoeg",
  "Er gaan koude brieven rond in het Keizerrijk. Plat, grauw, zonder afzender. Postguh Wisselpost bezorgt ze niet. Hij wil ze hebben. Het zijn de laatste.",
  [D("geheim", "teller:zone11_brieven", 5, "Vind de vijf Grauwe brieven van het Keizerrijk (rechtsklik op een grauwe envelop)", plek="npc:zone11_wisselpost"),
   D("praat", "zone11_wisselpost", 1, "Breng ze naar Postguh Wisselpost bij de toeterpalen van Grauwhoven")],
  ["Ze zijn koud. Ze zijn de laatste. Na deze komt er geen koude post meer. Dat weet ik zeker. Ik voel het aan mijn tas.",
   "Een in een boekje, een op een bureau, een in een laatje, een op een rooster. En een die nog niemand gezien heeft."],
  "Vijf Grauwe brieven.",
  ["Vijf. Allemaal koud. Allemaal van dezelfde. (hij legt ze in een doos en doet het deksel dicht) Klaar. De laatste koude post van de wereld.",
   "Postgeheim van het Keizerrijk. Dat ben je nu. Je weet wat erin stond. En je zegt het niet. Behalve dat ene woord. Iets."],
  munten=ZWAAR_MUNTEN, lv=100, actie_klaar=titel("vr_postgeheim_van_het_keizerrijk"))


# ===== xp (SPELEN11 11.2: 28 gewone stappen 3000, 13 zware 5000) ====================================================================
ZIJ_XP, ZWAAR_XP = 3000, 5000
ZWAAR = {"zone11_r1_1_kelders", "zone11_r1_4_kudde", "zone11_rq_ploegos", "zone11_r1_8_kraaien", "zone11_r2_2_grote_pomp", "zone11_rq_draisine",
         "zone11_r2_5_raclette", "zone11_r3_3_stempelkolos", "zone11_rq_vlieger", "zone11_r3_9_kleuren", "zone11_r3_10_brievenbus",
         "zone11_r4_1_vingerwacht", "zone11_r4_2_schalen", "zone11_na_1_briefjes", "zone11_na_2_welgenoeg", "zone11_na_3_hand", "zone11_na_4_brieven"}
for _q in QUESTS:
    _q["beloning"]["xp"] = ZWAAR_XP if _q["id"] in ZWAAR else ZIJ_XP
