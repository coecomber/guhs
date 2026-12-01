"""Zone 9 Het Opengeslagen Boek, slice verhaal: the 32 quests (VERHAAL9 5). Read by tools/features/vadsrijk_z9verhaal.py.
D(type, doel, n, text, bron, kans, plek): text = WHAT + WHO + WHERE; plek = where the tracker points.
No main line. Levels are advice; "na" = inside a tale, for the two mounts, else only Hoogvads (z5_hq10_stormrand, the continent's only lock).
A gebied step of VERHAAL9 is "poi:<id>" (counted by Z9Haken with its own radius), so a moved room never breaks it.
"""
QUESTS = []
NA = "z5_hq10_stormrand"


def D(soort, doel, n, tekst, bron="", kans=0.0, plek=""):
    if not plek:
        plek = "npc:" + doel if soort == "praat" else doel if doel.startswith("poi:") else ""
    return dict(soort=soort, doel=doel, n=n, tekst=tekst, bron=bron, kans=kans, plek=plek)


def Q(id, gever, titel, tekst, doelen, aanbod, bezig, klaar, lv, na=None, inleveren=None, soort="zij", auto=False, praat=None, actie_aanname="", actie_klaar=""):
    def r(l):
        return [x if isinstance(x, tuple) else ("npc", x) for x in l]
    QUESTS.append(dict(id=id, soort=soort, gever=gever, titel=titel, tekst=tekst, doelen=doelen, aanbod=r(aanbod), bezig=bezig, klaar=r(klaar),
                       beloning=dict(xp=0, munten=0, items=[], wapen=False, loot=""), lv=lv, na=[NA] if na is None else list(na), inleveren=inleveren or gever, klasse=None,
                       auto=auto, praat={k: r(v) for k, v in (praat or {}).items()}, actie_aanname=actie_aanname, actie_klaar=actie_klaar, start_items=[]))


def jij(x):
    return ("jij", x)


def vt(x):
    return ("verteller", x)


def item(id):
    return "guhs:vr_z9_npc_" + id


def mob(*namen):
    return "|".join("guhs:vr_z9_mob_" + n for n in namen)


def doe(*acties):
    """Several quest actions in a row (Z9Verhaal registers "z9_doe": parts split on '+')."""
    return "z9_doe:" + "+".join(acties) if len(acties) > 1 else acties[0]


def slot(sleutel, *extra):
    """The end of a tale: the rewards, then the closing line (its scene)."""
    return doe(*extra, "z9_slot:" + sleutel)


# ===== 1 De Toren met de Vlecht ==================================================================================================
Q("z9_vl1_gered", "z9_optijd", "Alweer gered",
  "Om een hoge toren slingert een vlecht als een wenteltrap. Onderaan staat een bordje: NIET BELLEN, TREKKEN KRIEBELT.",
  [D("gebied", "poi:z9_toren_kamer", 1, "Klim over de vlecht omhoog naar de torenkamer"),
   D("praat", "z9_vlechtje", 1, "Praat met Vlechtje op haar balkon"),
   D("praat", "z9_optijd", 1, "Vertel Prins Op-Tijd aan de voet van de toren dat hij weer te laat is")],
  ["Ben ik op tijd? Er moet hier iemand gered worden. Van die toren. Ik was er vorige week ook, toen was het net gebeurd.",
   "Wil jij even boven kijken of ze er nog is? Dan doe ik alvast of ik uitgeput ben."],
  "De vlecht op, Vlechtje, en dan Prins Op-Tijd. Daarna terug naar boven.",
  ["Je bent de eerste die niet zei dat ik een arme stakker ben. Ga zitten. Niet op mijn haar. Dat is ook de bank."],
  lv=79, inleveren="z9_vlechtje",
  praat={"z9_vlechtje": [
      "Laat me raden. Je komt me redden. Ik ben deze week al vier keer gered. Ik moest na elke keer weer al die trappen op.",
      jij("Wilt u er dan niet uit?"),
      "Uit? Ik heb hier uitzicht, thee en een bad. Ik heb alleen een knoop. Ergens rond tree zeventien."],
         "z9_optijd": ["Ben ik te laat? Alweer? Is ze gered? Door wie? Goh. Hoe laat morgen?"]})

Q("z9_vl2_klit", "z9_vlechtje", "Een klit van belang",
  "In een vlecht van veertig blokken woont van alles. Een mus, een eekhoorn en iemand die huur betaalt.",
  [D("geheim", "teller:z9_klit", 3, "Haal 3 klitten uit de vlecht: zoek de groene glinsters op de treden", plek="poi:z9_klit"),
   D("praat", "z9_links", 1, "Laat Laarzenmaker Links in het Laarzenkasteel een kam maken (bovenaan de rechterbladzijde)"),
   D("praat", "z9_vlechtje", 1, "Breng de reuzenkam naar boven, naar Vlechtje")],
  ["Het jeukt. Al sinds het begin van het hoofdstuk. Ergens onder tree twintig.",
   "Haal jij de klitten eruit? Wees lief, er wonen mensen. En vraag Links om een kam. Een grote."],
  "Drie klitten met een groene glinster, en een kam van Laarzenmaker Links.",
  ["Aaaah. Tree zeventien. Precies daar. Niet stoppen. Nee echt, niet stoppen."],
  lv=79, na=["z9_vl1_gered"],
  praat={"z9_links": ["Een kam van twee blokken? Dat is een hek. Ik maak alleen linkerdingen. Het wordt een linkerhek."]})

Q("z9_vl3_vlecht", "z9_vlechtje", "De mooiste vlecht van het boek",
  "Hoe het afloopt met een guh in een toren? Ze komt eruit, dat staat overal. Maar wie heeft dat bedacht?",
  [D("meld", "z9:vlecht", 1, "Vlecht het laatste stuk, boven aan de vlecht: kies drie keer de goede streng (de mus wijst)", plek="poi:z9_vlecht_spel"),
   D("meld", "z9:roetsj", 1, "Roetsj langs de vlecht omlaag tot aan het lint", plek="poi:z9_roetsj_op"),
   D("praat", "z9_optijd", 1, "Nodig Prins Op-Tijd uit voor de thee")],
  ["Iedereen weet hoe ik afloop, zeggen ze. Behalve ik. Mijn laatste zin is weg. Dan mag ik hem dus zelf bedenken.",
   "Eerst het haar. Het laatste stuk hangt los. De mus weet hoe het moet. En daarna wil ik bezoek. Eén. Voor de thee."],
  "Drie strengen kiezen, omlaag roetsjen, en Prins Op-Tijd uitnodigen.",
  ["Om zes. Dat is precies goed. Om vier uur zat ik in bad.",
   "En nu? Nu blijf ik lekker boven. Tot de thee op is."],
  lv=80, na=["z9_vl2_klit"], actie_klaar=slot("toren", "z9_beloon:staartlint", "z9_beloon:staarttouw"),
  praat={"z9_optijd": ["Op de thee? Niet redden? Gewoon... zitten? Om vier uur? Dan kom ik om zes."]})

# ===== 2 Doornguhsje (hidden: auto, no marker; a click on the sleeping Geeuw starts it) ===========================================
Q("z9_do1_zzz", "z9_geeuw", "Zzz",
  "Achter de rozen ligt een slot waar iedereen slaapt. De wacht slaapt. De fontein slaapt. Zelfs de echo slaapt: die geeft pas na een "
  "minuut antwoord.",
  [D("opvrolijk", mob("doornrank"), 4, "Kriebel 4 Doornranken wakker in de ring van doorns rond het slot", plek="gebied:z9_haag"),
   D("meld", "z9:heg", 3, "Kietel je door de dichte heg: drie keer, steeds een stukje verder (houd sluipen ingedrukt of klik op de heg)", plek="poi:z9_heg_1"),
   D("gebied", "poi:z9_doorn_kamer", 1, "Sluip naar de torenkamer"),
   D("meld", "z9:wekker", 1, "Luister naar De Wekker op het nachtkastje", plek="poi:z9_nachtkastje")],
  ["...welkom in het slot van Prinses Doornguhsje... *snurk* ...u staat op de lijst... de kussenlijst...",
   "...de heg is dicht... hij kan niet tegen kietelen... *snurk*"],
  "...eerst de ranken... dan de heg... dan zachtjes... *snurk*",
  ["...u moet haar kussen... dat staat in het protocol... *snurk* ...ik zou een helm dragen..."],
  lv=82, auto=True)

Q("z9_do2_ontbijt", "z9_geeuw", "Een ontbijt van honderd jaar",
  "Een prinses die al honderd jaar ligt, heeft honderd jaar ontbijt gemist. Daar moet iets mee te doen zijn.",
  [D("meld", "z9:kus", 1, "Probeer het met een kus, want dat hoort zo (ga aan het voeteneind van het bed staan)", plek="poi:z9_voeteneind"),
   D("geheim", "teller:z9_pannenkoek", 3, "Verzamel bloem, stroop en een ei in de slapende keuken (het ei ligt onder een slapende kip: zachtjes)",
     plek="poi:z9_doorn_keuken"),
   D("meld", "z9:pannenkoek", 1, "Bak een pannenkoek en zet hem op het nachtkastje in de torenkamer", plek="poi:z9_nachtkastje")],
  ["...honderd jaar geen ontbijt... *snurk* ...dat moet pijn doen... het protocol zegt een kus... de keuken zegt iets anders..."],
  "...een kus... bloem... stroop... een ei... zachtjes voor de kip... *snurk*",
  ["...jij bent lief... er is nog plek aan het voeteneind... neem een kussen... maar niet dat ene, dat gooit beter..."],
  lv=83, na=["z9_do1_zzz"], inleveren="z9_doornguhsje",
  actie_klaar=slot("doorn", "z9_beloon:slaapmuts_doornguhsje", "z9_beloon:nog_vijf_minuutjes", "z9_titel:vr_uitslaper"))

# ===== 3 De Drie Bigguhs ==========================================================================================================
Q("z9_bi1_huizen", "z9_kaas", "Drie lekkere huizen",
  "Drie bigguhs, drie huizen, en elke ochtend mist er een stuk. Er zitten tanden in de voordeur. Grote.",
  [D("praat", "z9_wafel", 1, "Praat met Bigguh Wafel voor het wafelhuis"),
   D("praat", "z9_peperkoek", 1, "Praat met Bigguh Peperkoek voor het peperkoekhuis"),
   D("geheim", "teller:z9_bouwkoek", 4, "Raap 4 weggewaaide stukken huis op tussen de letters rond de drie huizen: zoek de gele glinsters", plek="poi:z9_bouwkoek")],
  ["Kaas. Van onder tot boven. De gaten zijn ramen. Een wolf? Ik ben niet bang voor een wolf. Ik ben bang voor de zomer.",
   "Maar er mist elke ochtend een stuk. Niet alleen bij mij. Vraag het maar aan de andere twee. En wat wegwaait, dat wil ik graag terug. Het is mijn muur."],
  "Praat met Wafel en Peperkoek, en zoek vier stukken huis tussen de letters.",
  ["Mijn voordeur! Er zit een hap uit. Een heel grote hap. Met een niesplek."],
  lv=80,
  praat={"z9_wafel": ["Mijn huis is van wafel. Heel licht. Heel luchtig. Bij regen heb ik pap."],
         "z9_peperkoek": ["Het mijne is stevig, maar ik word er 's nachts dik van. Ik lik aan de muren. Iedereen likt aan zijn muren, toch?"]})

Q("z9_bi2_wolf", "z9_kaas", "De Grote Boze Wolf",
  "Hij haalt diep adem, en dan waait alles weg. Hij schijnt heel boos te zijn. Of heel verkouden.",
  [D("meld", "z9:wolf", 1, "Vrolijk De Grote Boze Wolf op, op het veld bij de drie huizen (neem vrienden mee; hij komt rond het eten)", plek="poi:z9_wolfveld"),
   D("praat", "z9_kaas", 1, "Vertel het Bigguh Kaas")],
  ["Hij komt altijd rond het eten. Hij haalt diep adem en dan... HAAA... HAAA... HATSJOE. Weg dak."],
  "Op het veld bij de drie huizen, rond etenstijd. Je hoort hem vanzelf.",
  ["Hij huilt? Hij wil alleen weten hoe het ruikt, maar zijn neus zit dicht? Ach. Ach toch. Nu smelt ik weer."],
  lv=82, na=["z9_bi1_huizen"])

Q("z9_bi3_vierde", "z9_kaas", "Het vierde huis",
  "Een wolf met een dichte neus hoort niet buiten te slapen. Er is nog plek voor een vierde huis.",
  [D("praat", "z9_stamppot", 1, "Haal neuzensoep (met ui) bij Oma Stamppot in de soeptuin van het omahuisje"),
   D("meld", "z9:wolf_soep", 1, "Geef de wolf zijn soep, voor het vierde huis (klik op hem)", plek="poi:z9_wolf_soep"),
   D("meld", "z9:huis_wolf", 3, "Help het vierde huis bouwen, van beschuit: drie bouwplekken rond het huis", plek="poi:z9_bouw_1")],
  ["Hij slaapt onder mijn raam. Hij snurkt door zijn mond, want zijn neus zit dicht. Het hele huis trilt. Kaas hoort niet te trillen.",
   "We bouwen hem er een. Van beschuit. Daar kun je tegen niezen. Maar eerst soep. Oma Stamppot heeft vast nog een pan."],
  "Soep van Oma Stamppot, een wolf, en drie bouwplekken.",
  ["Nu blaast hij onze oven aan en onze soep koel. Op zaterdag blaast hij de was droog. Van het hele boek."],
  lv=82, na=["z9_bi2_wolf"],
  actie_klaar=slot("bigguhs", "z9_beloon:wafelmuur", "z9_beloon:peperkoekmuur", "z9_beloon:kaasmuur", "z9_titel:vr_vierde_bigguh"),
  praat={"z9_stamppot": ["Nog een wolf met een verstopte neus? Ik zet een grotere pan op. Dat is nooit fout."]})

# ===== 4 Guhbin Hood ==============================================================================================================
Q("z9_gu1_bende", "z9_guhbin", "De vrolijke bende",
  "In de bomen woont Guhbin Hood met zijn bende. Ze stelen van de dikken om aan de mageren te geven. Er is één probleem.",
  [D("gebied", "poi:z9_guhbin_plateau", 1, "Klim naar het boomkamp, naar het middelste plateau"),
   D("praat", "z9_kleinejan", 1, "Praat met Kleine Jan, de grootste guh die je ooit zag"),
   D("meld", "z9:appelschot", 1, "Schiet de appel van Broeder Tukje (hij slaapt, hij merkt niks)", plek="poi:z9_appelschot")],
  ["Halt! Je knabbels of je... nou ja, je knabbels. Ik steel van de dikken en geef aan de mageren. Al elf jaar.",
   jij("En hoe gaat dat?"),
   "Het stelen gaat prima. (hij wijst op de berg) Het geven loopt wat achter."],
  "Het boomkamp, Kleine Jan, en de appel van Broeder Tukje.",
  ["Goed geschoten! Je hoort erbij. Hier is je aandeel. Wil je het meenemen? Alsjeblieft? We kunnen er niet meer bij."],
  lv=80,
  praat={"z9_kleinejan": ["Ze noemen me Kleine Jan omdat mijn broer Grote Jan heet. Hij woont in twee dalen."]})

Q("z9_gu2_geven", "z9_guhbin", "Eindelijk geven",
  "Voor het eerst in elf jaar heeft iemand honger gezien. Guhbin is zo zenuwachtig dat hij zijn hoed achterstevoren op heeft.",
  [D("opvrolijk", mob("kabouter"), 4, "Vrolijk 4 Boze Kabouters op tussen de regels van de linkerbladzijde, rond het boomkamp (zij bewaken de koekjes tegen "
     "iedereen, ook tegen de eigenaar)", plek="gebied:z9_links"),
   D("meld", "z9:mandje", 3, "Zet 3 mandjes neer bij de Onzichtbare Kledingwinkel, naast De Kledingkast op de rechterbladzijde", plek="poi:z9_mandje_1"),
   D("praat", "z9_noppes", 1, "Praat met Noppes in de Onzichtbare Kledingwinkel")],
  ["Ik zag ze in hun winkel. Twee kleermakers. Dun als een draadje. Ze zeiden dat ze net gegeten hadden. Wat dan? 'Niks,' zeiden ze. Ik dacht dat dat een "
   "naam was. Het IS ook een naam.",
   "Eindelijk! Iemand om aan te geven! Alleen zitten de kabouters op de koekjes. Haal jij de koekjes? Ik pak vast de mandjes. Mijn poten trillen."],
  "Vier Boze Kabouters, drie mandjes bij de winkel, en Noppes.",
  ["Het is gelukt. Ik heb iets gegeven. Mijn hart doet bonk bonk. Broeder Tukje, is dat normaal?",
   ("z9_tukje", "...zzz... ja jongen... dat is vads... zzz")],
  lv=81, na=["z9_gu1_bende"], actie_klaar=slot("guhbin", "z9_beloon:guhbins_hoed", "z9_titel:vr_van_de_vrolijke_bende"),
  praat={"z9_noppes": [
      "Wij verkopen lucht. We eten het ook. Al een jaar. Dit is... met jam?",
      jij("Waarom gaan jullie niet naar huis?"),
      "We moesten iets knippen voor iemand. We zijn het kwijtgeraakt. Als we thuiskomen zonder, dan... (hij kijkt naar zijn schaar) ...mag ik ook een mandje "
      "voor Niks?"]})

# ===== 5 Guhcinderella ============================================================================================================
Q("z9_gc1_past", "z9_schoenlepel", "Het past",
  "In een reuzenpompoen is een bal bezig. Prins Schoenlepel zoekt de guh bij wie het muiltje past. Het past tot nu toe bij negenentachtig guhs, een "
  "kapstok en een kip.",
  [D("meld", "z9:muiltje", 1, "Pas het muiltje op het bordes van de pompoen", plek="poi:z9_muiltje"),
   D("praat", "z9_truffel", 1, "Praat met Truffel en Fluffel, die er samen in zitten (binnen, in de balzaal)"),
   D("geheim", "teller:z9_pompoen", 4, "Zoek 4 dingen rond de pompoen die ooit iets anders waren: zoek de oranje glinsters", plek="poi:z9_pompoen"),
   D("praat", "z9_poef", 1, "Breng ze naar Toverpeettante Poef, naast de pompoen")],
  ["Het past! U bent het! ...Nee? Ook niet? Nummer negentig dan. Mag ik uw voet even teruggeven."],
  "Het muiltje passen, Truffel en Fluffel, en vier dingen die ooit iets anders waren.",
  ["Ik kan alles toveren wat je wilt! Als het een pompoen is. Ik heb twaalf jaar school gehad. Het was een lange les.",
   "Dank je, lieverd. Ik tover ze terug. POEF. ...Pompoen. Ach."],
  lv=83, inleveren="z9_poef",
  praat={"z9_truffel": ["\"Het past ons allebei.\" \"Tegelijk.\" \"Nu kunnen we er niet meer uit.\" \"Het zit eigenlijk best goed.\""]})

Q("z9_gc2_twaalf", "z9_poef", "Eindelijk twaalf uur",
  "Guhcinderella wil helemaal geen prins. Ze wil naar bed. Maar zolang het geen twaalf uur is, mag niemand naar huis.",
  [D("praat", "z9_guhcinderella", 1, "Praat met Guhcinderella op de dansvloer"),
   D("gebied", "poi:z9_klok", 1, "Klim langs de rank naar de klok, boven op de pompoen"),
   D("meld", "z9:wijzer", 1, "Duw de grote wijzer naar de twaalf", plek="poi:z9_wijzer"),
   D("praat", "z9_schoenlepel", 1, "Vertel het Prins Schoenlepel op het bordes")],
  ["Lieverd, er danst er eentje binnen die geen prins wil. Ze wil haar bed. Ik zou er een voor haar toveren, maar dan ligt ze in een pompoen.",
   "Praat eens met haar. Zachtjes. Ze slaapt al met haar ene been."],
  "Guhcinderella, de klok, de wijzer, en dan de prins.",
  ["Welterusten allemaal. Morgen weer. Maar dan tot twaalf. Echt twaalf."],
  lv=84, na=["z9_gc1_past"], inleveren="z9_guhcinderella", actie_klaar=slot("balzaal", "z9_beloon:elastieken_muiltje"),
  praat={"z9_guhcinderella": ["Ik dans hier al drie jaar. Mijn jurk is een gordijn. Als ik stilsta, trekt iemand me dicht. Weet jij hoe je een klok duwt?"],
         "z9_schoenlepel": ["Twaalf uur? Dan mag ik... zitten? (hij gaat zitten) Dit is het mooiste moment van mijn leven. Van wie was dat muiltje eigenlijk?",
                            ("z9_guhcinderella", "Van mij. Je mag het houden. Het is een kous geworden.")]})

Q("z9_rq_koets", "z9_poef", "De koets is een pompoen",
  "Poef wil je bedanken met een koets. Ze weet al wat het wordt.",
  [D("verzamel", item("kaaswiel"), 4, "Haal 4 kaaswielen terug die de wezens op de rechterbladzijde meegenomen hebben (Ezelsoren en Zetfoutjes, buiten de sprookjes)",
     bron=mob("ezelsoor", "zetfoutje"), kans=0.5, plek="gebied:z9_rechts"),
   D("praat", "z9_poef", 1, "Breng de kaaswielen naar Toverpeettante Poef"),
   D("gebied", "poi:z9_boekenlegger", 1, "Proefrit! Rij over het lint naar De Boekenlegger"),
   D("praat", "z9_poef", 1, "Ga terug naar Toverpeettante Poef")],
  ["Ik tover je een paard! POEF. ...Nou, dan een koets.",
   "Alleen zijn de wielen weg. Vier stuks. Van kaas. Dat rolt zo lekker. De ezelsoren zijn ermee vandoor, en die scheve lettertjes ook."],
  "Vier kaaswielen, en dan een proefrit naar De Boekenlegger.",
  ["Hij heeft een klok achterop. Die staat op twaalf. Dan weet je altijd hoe laat het is: tijd om naar huis te gaan."],
  lv=83, na=["z9_gc2_twaalf"], soort="rijdier", actie_klaar="z9_rijdier:pompoenkoets",
  praat={"z9_poef": ["Vier wielen! Rond! Nou ja, vier keer bijna. Even roeren... POEF. Hij staat. Hij rolt. Hij is een pompoen.",
                     "Rij maar eens naar De Boekenlegger, over het lint. Kijken of hij het houdt."]})

# ===== 6 Roodguhpje ===============================================================================================================
Q("z9_ro1_kruimels", "z9_roodguhpje", "Het kruimelpad",
  "Roodguhpje brengt al een jaar taart naar oma. Er komt nooit taart aan. Wel een heel lang pad van kruimels, en drie dikke vogels.",
  [D("geheim", "teller:z9_kruimel", 6, "Raap 6 kruimels op langs het bospad in de linkerkantlijn, voordat de kaasmeesjes ze pakken (ze worden groter naar het huis toe)",
     plek="poi:z9_kruimel"),
   D("opvrolijk", mob("slaapmutswolf"), 3, "Vrolijk 3 Slaapmutswolven op langs de linkerrand (ze zijn de weg naar bed kwijt)", plek="gebied:z9_linkerrand"),
   D("praat", "z9_roodguhpje", 1, "Breng de kruimels naar Roodguhpje bij het omahuisje")],
  ["Oma zegt: blijf op het pad. Dat doe ik! Ik maak het pad zelf. Van taart."],
  "Zes kruimels op het bospad, drie Slaapmutswolven, en dan terug.",
  ["Zes kruimels! Als je ze tegen elkaar drukt, is het weer taart. Een beetje. Met een veertje erin."],
  lv=81)

Q("z9_ro2_lepel", "z9_roodguhpje", "Wat een grote lepel",
  "In oma's bed ligt iemand met grote oren, grote ogen en een heel grote lepel. Hij heeft koorts. Hij wil soep. Er ontbreekt steeds iets aan.",
  [D("praat", "z9_wolfbed", 1, "Vraag De Wolf in bed naar zijn oren, zijn ogen en zijn lepel"),
   D("meld", "z9:soep", 1, "Kook de soep zoals hij hem lekker vindt, bij de ketel in het omahuisje", plek="poi:z9_soep"),
   D("praat", "z9_stamppot", 1, "Laat Oma Stamppot proeven in de soeptuin"),
   D("praat", "z9_kiek", 1, "Vraag Jager Kiek op het erf om een groepsfoto")],
  ["Er ligt iemand in oma's bed. Hij heeft oma's muts op. Oma's bril. En een lepel die niet van oma is.",
   "Ik durf het niet te vragen. Ik weet wel wát ik moet vragen. Het staat in het boek. Vraag jij het?"],
  "De Wolf in bed, een pan soep, Oma Stamppot, en een foto.",
  ["Op de foto sta ik, oma, de wolf, jij en een duim. Die is van Kiek."],
  lv=82, na=["z9_ro1_kruimels"], actie_klaar=slot("oma", "z9_beloon:rode_kap", "z9_beloon:groepsfoto"),
  praat={"z9_wolfbed": ["Wat heb je grote oren? Om te horen of de soep al kookt. Wat heb je grote ogen? Koorts. Wat heb je een grote LEPEL? (zucht) Eindelijk. "
                        "Niemand vraagt ooit naar de lepel."],
         "z9_stamppot": ["Opgegeten? Mij? Kind, ik stond in de tuin. Ik pas niet eens in een wolf. Ik heb het gemeten."],
         "z9_kiek": ["Ik ben jager. Ik schiet altijd raak. Kijk eens naar het vogeltje. KLIK. Je had je ogen dicht. Nog eentje."]})

# ===== 7 Sneeuwguhtje =============================================================================================================
Q("z9_sn1_handdoek", "z9_sneeuwguhtje", "Zeven natte bedjes",
  "Sneeuwguhtje logeert bij zeven Blubs. Ze is lief, ze is welkom, en ze is al drie weken doorweekt.",
  [D("meld", "z9:handdoek", 7, "Geef elke Blub zijn eigen handdoek, op kleur (spring van bedje naar bedje en klik op ze; wie blijft staan zakt weg)", plek="poi:z9_bedjes"),
   D("praat", "z9_handdoek", 1, "Praat met Handdoek, de enige droge Blub, op het laatste bedje")],
  ["Wie heeft er in mijn bedje geslapen? Iedereen. Het drijft steeds weg.",
   "Hier, zeven handdoeken. Ieder zijn eigen kleur. Ik heb ze gestreken. Op de lucht."],
  "Zeven handdoeken, op zeven drijvende bedjes.",
  ["Ik heb droge sokken! Wie had dat gedacht, in een vijver!"],
  lv=81,
  praat={"z9_handdoek": ["Ik heb nooit water aangeraakt. Ik ben allergisch voor mijn eigen naam... nee, voor die van hen."]})

Q("z9_sn2_taart", "z9_sneeuwguhtje", "Een appel, maar dan beter",
  "Koningin Kijk-Mij heeft een appel gestuurd. Er zit een wit poeder op. Iedereen houdt zijn adem in. Het is poedersuiker.",
  [D("verzamel", item("appel"), 4, "Pluk 4 appels bij de vijver: zoek de rode glinsters onder de appelbomen", plek="poi:z9_appelboom"),
   D("opvrolijk", mob("kabouter"), 3, "Vrolijk 3 Boze Kabouters op tussen de regels van de linkerbladzijde (ze zijn boos dat Blubs hun rol hebben ingepikt)",
     plek="gebied:z9_links"),
   D("meld", "z9:appeltaart", 1, "Bak de taart in de oven van Het Zevengeveltje", plek="poi:z9_oven"),
   D("praat", "z9_kijkmij", 1, "Breng een punt naar Koningin Kijk-Mij bij het poortje")],
  ["Een appel. Van de koningin. Iedereen zegt: niet doen. Ik zeg: taart. Van één appel krijg je geen taart. Van vijf wel."],
  "Vier appels, drie Boze Kabouters, een taart, en een punt voor de koningin.",
  ["Ze heeft drie punten gegeten en niet één keer in een spiegel gekeken. Dat is een record."],
  lv=81, na=["z9_sn1_handdoek"],
  praat={"z9_kijkmij": ["Is er gif in? Nee? Waarom niet? ...O. Omdat je me áárdig vindt. Dat is nieuw. Mag ik nog een punt?"]})

Q("z9_sn3_spiegel", "z9_kijkmij", "De Te Eerlijke Spiegel",
  "Elke dag vraagt de koningin wie de mooiste is. Elke dag geeft de spiegel eerlijk antwoord. Sindsdien praat niemand meer met hem.",
  [D("praat", "z9_spiegel", 1, "Vraag de spiegel op het eilandje wie de mooiste is"),
   D("meld", "z9:complimenten", 3, "Leer hem eerlijk én lief te zijn: kies drie keer de goede zin (voor de spiegel)", plek="poi:z9_spiegelvraag"),
   D("praat", "z9_kijkmij", 1, "Laat Koningin Kijk-Mij het nog een keer vragen")],
  ["Ik vraag het elke dag. Hij antwoordt elke dag. En dan huil ik elke dag, aan mijn mooie kant.",
   "Hij liegt niet. Dat is het ergste. Leer jij hem iets? Niet liegen. Iets wat erop lijkt, maar dan lief."],
  "De spiegel, drie lieve zinnen, en dan vraagt de koningin het nog een keer.",
  ["Nog één keer dan. Ga naast me staan. Voor als hij eerlijk is."],
  lv=82, na=["z9_sn2_taart"], actie_klaar=slot("blubs", "z9_beloon:handspiegeltje", "z9_beloon:zeven_handdoekjes", "z9_scene:spiegel"),
  praat={"z9_spiegel": ["De mooiste? U heeft spinazie. Hij heeft één wenkbrauw. Zij heeft een toren op haar hoofd. Ik zeg alleen wat ik zie. Daarom ben ik alleen."]})

# ===== 8 De Kikkerblub ============================================================================================================
Q("z9_ki1_bal", "z9_stuiter", "Vierhonderdtwaalf ballen",
  "Prinses Stuiter heeft haar gouden skippybal in de put laten vallen. De Kikkerblub wil hem wel halen. Voor een kus. Hij heeft er beneden nog "
  "vierhonderdelf liggen.",
  [D("gebied", "poi:z9_ballenkelder", 1, "Ga door de bek van de kikkerkop de kelder in"),
   D("meld", "z9:ballen", 1, "Vang de goede bal met het schepnet (de goede giechelt)", plek="poi:z9_vangplek"),
   D("praat", "z9_stuiter", 1, "Breng hem terug naar Prinses Stuiter op de oever")],
  ["Boing! Mijn bal! Boing! Is in de put! Boing! Ik stuiter nu op mijn reservebal! Boing! Die is van steen!"],
  "De kelder onder de kikkerkop, en de bal die giechelt.",
  ["Boing! Dank je! Heb je hem gekust? Nee? Verstandig. Hij smaakt naar vijver."],
  lv=82)

Q("z9_ki2_kus", "z9_stuiter", "De kus",
  "Er moet gekust worden. Zo staat het er. IJzeren Hein houdt zijn hart vast, en dat bedoelt hij letterlijk.",
  [D("praat", "z9_hein", 1, "Vraag IJzeren Hein op de trap in de bek waarom hij banden om zijn hart heeft"),
   D("meld", "z9:kikkerkus", 1, "Kus de Kikkerblub op zijn wang (klik op hem, op zijn troon)", plek="poi:z9_kus"),
   D("praat", "z9_kikkerblub", 1, "Kijk wat er gebeurt")],
  ["Boing! Er moet gekust! Boing! Het staat op de bladzijde! Boing! Vraag eerst Hein! Boing! Die houdt zijn hart al vast!"],
  "IJzeren Hein, en dan een kus. Op de wang.",
  ["(hij kijkt heel lang naar zijn zwemvliezen) ...Vierhonderddertien dus."],
  lv=83, na=["z9_ki1_bal"], inleveren="z9_kikkerblub", actie_klaar=slot("kikker", "z9_beloon:papieren_kroon", "z9_scene:kikkerblub"),
  praat={"z9_hein": ["Mijn hart zwelt zo als iemand zijn best doet. Bij elke mislukte kus springt er een band. KLENG. Ik koop ze nu per dozijn."]})

# ===== 9 Het Lelijke Guhje ========================================================================================================
Q("z9_le1_koor", "z9_reiger", "Vals",
  "Het Eendjeskoor van Moeder Kwaak oefent. Eén zanger zingt heel mooi. Dat is het probleem: de rest zingt vals, en dus klinkt hij verkeerd.",
  [D("praat", "z9_kwaak", 1, "Praat met Moeder Kwaak bij de eierschelp"),
   D("meld", "z9:koor", 1, "Speel het liedje na op de klanktegels met het koor", plek="poi:z9_koor_spel"),
   D("praat", "z9_lelijk", 1, "Praat met Het Lelijke Guhje, naast het koor")],
  ["Eén, twee, en... wie was er weer drie? Er zingt er één zuiver. Dat hoort iedereen. Het stoort enorm.",
   "Vraag de moeder maar. Ik dirigeer. Ik kan niet ook nog luisteren."],
  "Moeder Kwaak, de klanktegels, en Het Lelijke Guhje.",
  ["Voor het eerst klonk het goed. Iemand heeft zich aan hém aangepast. Dat was jij. En de rest was vals, maar vrolijk."],
  lv=81,
  praat={"z9_kwaak": ["Kwak, kwek, kwik, kwok, en hij. Vier van mij en eentje die in het verkeerde ei zat. Wij houden van hem. Hij houdt alleen nog niet van zichzelf."],
         "z9_lelijk": ["Ik heb een snavel van karton gemaakt. Dan val ik minder op. Hij valt er steeds af.", jij("Je zong het mooist van allemaal."),
                       "Dat zeg je omdat je geen eend bent. ...Ben ik wel een eend?"]})

Q("z9_le2_spiegelwater", "z9_reiger", "Het Spiegelwater",
  "In de ronde poel onder de wilg zie je wie je later wordt, zegt de Oude Reiger. Of wie je nu al bent. Hij heeft zijn bril niet op.",
  [D("opvrolijk", mob("vouwvogel"), 4, "Vrolijk 4 Vouwvogels op langs de vouw (ze pesten omdat ze zelf zo vaak gevouwen zijn)", plek="gebied:z9_vouw"),
   D("meld", "z9:oversteken", 1, "Help Het Lelijke Guhje op het goede moment de beek over", plek="poi:z9_oversteken"),
   D("gebied", "poi:z9_spiegelwater", 1, "Kijk samen in het Spiegelwater"),
   D("praat", "z9_reiger", 1, "Haal bij De Oude Reiger het pakje op dat met de zwanenboot kwam")],
  ["Hij vraagt wat hij is. Ik zei: kijk in het Spiegelwater, daar staat het altijd. Alleen durft hij de beek niet over, en de vouwvogels lachen hem uit.",
   "Ga jij mee? Ik zou zelf gaan, maar mijn andere been heeft pauze."],
  "Vier Vouwvogels, de beek over, en samen in het water kijken.",
  ["Dit kwam de beek af. Uit een wit slot ver weg. 'Voor wie het koud heeft van het denken.' Geen naam erbij. Het past hem."],
  lv=82, na=["z9_le1_koor"], actie_klaar=slot("lelijk", "z9_beloon:kartonnen_snavel", "z9_scene:lelijk"))

# ===== 10 De Kleren van de Guheizer ===============================================================================================
Q("z9_gh1_niets", "z9_sleep", "Een pakje met niets",
  "De Guheizer wacht op zijn nieuwe garderobe. Pages Sleep en Slip moeten hem ophalen in de Onzichtbare Kledingwinkel. Ze kunnen de deur niet vinden.",
  [D("gebied", "poi:z9_winkel", 1, "Vind de deur van de Onzichtbare Kledingwinkel, rechts van De Kledingkast (alleen door de deur kun je naar binnen)"),
   D("meld", "z9:pakje", 3, "Pak in de winkel 3 onzichtbare pakjes op en draag ze naar De Kledingkast, voor de troon (sprint niet)", plek="poi:z9_pakje_af"),
   D("praat", "z9_guheizer", 1, "Lever ze af bij De Guheizer in De Kledingkast")],
  [("z9_sleep", "We lopen al een uur tegen de etalage op."), ("z9_slip", "Het is mooi glas. Er zit alleen geen glas in."),
   ("z9_sleep", "Haal jij de pakjes? Drie stuks. Je herkent ze aan niets.")],
  "Drie pakjes uit de Onzichtbare Kledingwinkel, voor De Guheizer.",
  ["Wat zit dit goed! Ik voel er niets van! Is het niet wat doorzichtig? ...Dat vond ik al zo feestelijk."],
  lv=83, inleveren="z9_guheizer")

Q("z9_gh2_optocht", "z9_guheizer", "De optocht",
  "Vandaag loopt de Guheizer door de stad in zijn nieuwe pak. Iemand moet de sleep dragen. Hij is zes meter lang en er is niets van te zien.",
  [D("meld", "z9:sleep", 1, "Draag de sleep mee in de optocht, van de trap van De Kledingkast tot het eind van de loper (loop in de maat, sprint niet)", plek="poi:z9_sleep_eind"),
   D("praat", "z9_zegthet", 1, "Luister naar Guhtje Zegt-Het, vooraan bij de loper"),
   D("praat", "z9_niks", 1, "Vraag Niks in de Onzichtbare Kledingwinkel wat er nu moet gebeuren")],
  ["Vandaag loop ik! Door de hele stad! Iedereen moet het zien! Draag jij de sleep? Zes meter. Voorzichtig, hij is heel fijn geweven. Je voelt hem bijna niet."],
  "De sleep, Guhtje Zegt-Het, en Niks.",
  ["Een sok! Gebreid! Met een gat erin. Daar kan je voet door naar buiten. Dat is nieuw."],
  lv=84, na=["z9_gh1_niets"], actie_klaar=slot("guheizer", "z9_beloon:onderbroek_hartjes", "z9_beloon:eerste_sok"),
  praat={"z9_zegthet": ["Ik zei het. Iemand moest het zeggen. Ik heb het ook aan mijn opa gezegd. Die zit nu onder een deken."],
         "z9_niks": ["Wij zijn betrapt. Voor het eerst. Het voelt... (hij bekijkt zijn lege hanger) ...ik zou eigenlijk best eens iets willen maken dat er wél is. Een sok. Eén sok."]})

# ===== 11 Alice in Guhland ========================================================================================================
Q("z9_al1_hol", "z9_haas", "NIET VALLEN",
  "Onder een reuzenboom is een gat. Erboven staat: NIET VALLEN. Je struikelt over het bordje.",
  [D("gebied", "poi:z9_hol_landing", 1, "Spring in het hol onder de reuzenboom en zweef naar beneden"),
   D("meld", "z9:klein", 1, "Drink het flesje, klim op de reuzentafel en rol de sleutel eraf (in de kamer onder het hol)", plek="poi:z9_flesje"),
   D("meld", "z9:opschuiven", 1, "Doe mee aan het theekransje, boven (als iemand OPSCHUIVEN roept, schuif je op)", plek="poi:z9_theetafel"),
   D("praat", "z9_hartenguhgin", 1, "Vraag de Hartenguhgin bij de rozenhaag hoe haar zin afloopt")],
  ["Het is 14.07 uur en nul seconden. Ik ben er. Ik moet er nu weer niet zijn om 14.07 uur en één seconde. Dag.",
   "Zoek je Alice? Die is gevallen. Om 14.06. Over het bordje. Recht naar beneden, kan niet missen."],
  "Het hol in, het flesje, het theekransje, en de Hartenguhgin.",
  ["Ze heeft nu al veertig kopjes op. Ze roept nog steeds, maar nu komt er iemand met een dienblad."],
  lv=84, inleveren="z9_alice",
  praat={"z9_hartenguhgin": ["KOP...! KOP...! (ze kijkt jou aan) Ik weet de rest niet meer. Het stond op de laatste regel.", jij("Kop... thee?"),
                             "...KOP THEE! Is het dát? Al die jaren! Iedereen rende altijd weg!"]})

Q("z9_sc1_pion", "z9_remise", "De pion die niet wilde",
  "Op het reuzenschaakbord ontbreekt een pion. Pietje is weggelopen. Ver kan hij niet zijn: hij mag maar één stapje per keer.",
  [D("geheim", "teller:z9_pion_spoor", 3, "Volg de 3 ronde voetafdrukken langs het bord (recht vooruit)", plek="poi:z9_pion_spoor"),
   D("praat", "z9_pietje", 1, "Praat met Pion Pietje, aan het eind van het spoor")],
  ["Ik bood hem remise aan. Toen liep hij weg. Hij mag niet eens lopen. Alleen stappen. Remise?"],
  "Drie ronde voetafdrukken, recht vooruit.",
  ["Hij wil niet slaan? Dan spelen we het anders. Wie op je vakje komt, krijgt een hand. En dan remise."],
  lv=84, na=["z9_al1_hol"],
  praat={"z9_pietje": ["Ik ben tot hier gekomen. In drie maanden. Schuin mag alleen als ik iemand sla. Ik wil niemand slaan."]})

Q("z9_sc2_overkant", "z9_remise", "De overkant",
  "Elke pion droomt van de overkant.",
  [D("meld", "z9spel:schaak:opgelost", 1, "Los je eerste schaakpuzzel op op het reuzenschaakbord en breng Pietje naar de overkant", plek="poi:z9_schaak"),
   D("praat", "z9_pietje", 1, "Praat met Pion Pietje")],
  ["Hij wil naar de overkant. Zonder iemand te slaan. Dat kan alleen met heel goed nadenken. Ik heb een puzzel klaargelegd. Remise mag ook."],
  "Een schaakpuzzel, en dan Pietje.",
  ["Hij is er. En niemand is geslagen. Dat noemen ze... (hij durft het bijna niet te zeggen) ...remise?", jij("Remise."),
   "U zegt JA? Niemand zei ooit ja! Wat moet ik nu de rest van de dag doen?"],
  lv=85, na=["z9_sc1_pion"], actie_klaar=slot("alice", "z9_huisdier:schaakpionnetje"),
  praat={"z9_pietje": ["Ik mag nu alles worden! Een dame! Een toren! Ik word... Pietje. Maar dan met een hoedje."]})

# ===== 12 De Gelaarsde Guh ========================================================================================================
Q("z9_la1_linksom", "z9_gelaarsd", "Alleen linksom",
  "De Gelaarsde Guh moet dringend naar de koning. Die woont rechts.",
  [D("praat", "z9_links", 1, "Vraag Laarzenmaker Links om een rechterlaars"),
   D("meld", "z9:linksom", 1, "Loop het testrondje op twee linkerlaarzen (ze trekken naar links; tegensturen)", plek="poi:z9_testrondje"),
   D("praat", "z9_gelaarsd", 1, "Vertel De Gelaarsde Guh hoe het voelt")],
  ["Ik ben de Gelaarsde Guh, dienaar van de machtige Markies van Kaasbas! Ik zou een buiging maken, maar dan val ik om. Naar links."],
  "Laarzenmaker Links, en het testrondje.",
  ["Duizelig? Dat heet reizen. Je bent nu overal geweest, behalve rechts."],
  lv=82,
  praat={"z9_links": ["Een rechter? Die maak ik niet. Ik heb twee linkerhanden. Daar komt het door."]})

Q("z9_la2_markies", "z9_gelaarsd", "Van de Markies",
  "De koning komt langs om te zien hoe rijk de Markies van Kaasbas is. De Markies bezit een zak met een gat. Wie zet er nog snel een paar bordjes "
  "neer? En wie trekt de kasteelmuur overeind? Hij is van karton en net omgewaaid.",
  [D("geheim", "teller:z9_bordje", 5, "Draai 5 bordjes om langs de paden van de rechterbladzijde, zodat er VAN DE MARKIES staat: zoek de witte glinsters", plek="poi:z9_bordje"),
   D("meld", "z9:muur", 1, "Trek de omgewaaide kasteelmuur naast het Laarzenkasteel overeind, aan een van de drie touwen (samen kan ook)", plek="poi:z9_touw_2"),
   D("opvrolijk", mob("zetfoutje"), 4, "Vrolijk 4 Zetfoutjes op tussen de regels van de rechterbladzijde (ze hebben er MARKEIS van gemaakt)", plek="gebied:z9_rechts"),
   D("praat", "z9_grootspraak", 1, "Vraag Reus Grootspraak naast de poort of hij ook een muis kan worden"),
   D("praat", "z9_nogmeer_bezoek", 1, "Ontvang Koning Nog-Meer voor de poort")],
  ["De koning komt! Om te kijken hoe rijk mijn markies is! Hij is heel rijk. Je moet alleen even de bordjes omdraaien. Vijf. En de muur overeind trekken. Van links."],
  "Vijf bordjes, een muur, vier Zetfoutjes, een reus, en dan de koning.",
  ["Hij heeft het gat gekocht. Voor drie kazen. Nu is de Markies écht rijk. Ik zei het toch. Ik zei het van links."],
  lv=83, na=["z9_la1_linksom"], actie_klaar=slot("laars", "z9_beloon:linkerlaarzen"),
  praat={"z9_grootspraak": ["Ik kan ALLES! Leeuw! (hij wordt half leeuw) Draak! (hij krijgt één vleugel) Een MUIS? Makkelijk! (alleen een staartje) ...Verder kom ik niet. "
                            "Zeg het tegen niemand. Het bord is zo mooi geschilderd."],
         "z9_nogmeer_bezoek": ["\"Van wie is dat bos?\" \"Van de Markies.\" \"En die berg?\" \"Van de Markies.\" \"En dit bordje?\" \"...Dat ook.\" \"Dan wil ik NOG MEER zien!\"",
                               ("z9_markies", "Majesteit, dit is alles. Het is van niemand. Ik heb een zak. Er zit een gat in."),
                               "Wat eerlijk. (hij kijkt in de zak) Mag ik het gat?"]})

# ===== 13 Repelguhtje =============================================================================================================
Q("z9_re1_draad", "z9_vlasje", "De gouden draad",
  "Vlasje spint stro tot goud voor Koning Nog-Meer. Eigenlijk doet een klein guhtje het. Eigenlijk weet iedereen dat. Er loopt een gouden draad van "
  "zijn huis naar een geheim kampvuur. Er staat een bordje bij.",
  [D("meld", "z9:spin", 1, "Help Vlasje aan het reuzenspinnewiel naast De Klos: spin op de maat", plek="poi:z9_spin"),
   D("gebied", "poi:z9_vuur", 1, "Volg de gouden draad naar het geheime kampvuur"),
   D("opvrolijk", mob("inktvlek"), 4, "Vrolijk 4 Morsige Inktvlekken op bij de inktstroom rond de inktpot (ze hebben zijn danspas ondergekliederd)", plek="gebied:z9_inkt"),
   D("meld", "z9:nietluisteren", 1, "Luister bij het geheime kampvuur expres niet naar zijn lied", plek="poi:z9_vuur")],
  ["Psst. Hij heet... nee. Ik zeg het niet. Hij verheugt zich er al het hele jaar op dat niemand het weet.",
   "Help je even met het grote wiel? Goud spinnen gaat vanzelf als je de maat houdt. En volg daarna de draad maar. Hij loopt zo."],
  "Het spinnewiel, het geheime kampvuur, vier Morsige Inktvlekken, en vooral niet luisteren.",
  ["Je hebt niets gehoord, hè? Goed zo. Morgen kom ik bij je langs. Dan moet je raden. Drie keer. Je raadt het NOOIT."],
  lv=84, inleveren="z9_repelguhtje")

Q("z9_re2_raad", "z9_repelguhtje", "Raad eens",
  "Op de brievenbus staat Repelguhtje. Op de deurmat staat Repelguhtje. Op zijn rug zit een naamkaartje: HALLO, IK BEN. Nu komt het erop aan.",
  [D("meld", "z9:raad", 3, "Raad drie keer fout: klik op hem, op zijn deurmat voor De Klos (de goede naam staat er telkens bij)", plek="poi:z9_raad"),
   D("praat", "z9_nogmeer", 1, "Vertel Koning Nog-Meer in de spinkamer dat het goud op is"),
   D("praat", "z9_vlasje", 1, "Praat met Vlasje in de spinkamer")],
  ["Het is morgen! Nou ja, bijna. Raad je? Drie keer. Wie het goed raadt, wint. Maar dat kan niet. Dat kan nooit. Hihi."],
  "Drie keer raden. Fout. En dan Koning Nog-Meer en Vlasje.",
  ["Hij heeft 'dank je' gezegd. Dat kende hij nog niet. Nu spin ik gewoon truien."],
  lv=85, na=["z9_re1_draad"], inleveren="z9_vlasje", actie_klaar=slot("repel", "z9_beloon:gouden_draad", "z9_beloon:naamkaartje_hallo"),
  praat={"z9_nogmeer": ["Het goud is op? Dan wil ik NOG MEER!", jij("Hebt u weleens genoeg geprobeerd?"),
                        "Genoeg? Wat is dat? Is het groter? (Vlasje geeft hem een kom soep) ...Warm. ...Rond. ...(heel lang stil) Ik geloof dat ik het nu heb. Is dit het? "
                        "Zit het hier? (hij wijst op zijn buik)"]})

# ===== the Voorleesboek ===========================================================================================================
LAATSTE = ["z9_vl3_vlecht", "z9_do2_ontbijt", "z9_bi3_vierde", "z9_gu2_geven", "z9_gc2_twaalf", "z9_ro2_lepel", "z9_sn3_spiegel", "z9_ki2_kus", "z9_le2_spiegelwater",
           "z9_gh2_optocht", "z9_sc2_overkant", "z9_la2_markies", "z9_re2_raad"]
Q("z9_rq_voorlees", "z9_kantlijn", "Een boek wil ook weleens luisteren",
  "Op een lezenaar ligt een boek dat niet open wil. Het heeft honderden verhalen verteld. Niemand heeft het er ooit een terugverteld. Jij kent nu alle eindes.",
  [D("meld", "z9:voorlezen", 3, "Lees het boek voor op drie hoge plekken: de veer in de inktpot, de top van de toren en de klok op de pompoen (je kiest uit je eigen "
     "slotregels)", plek="poi:z9_inktpot_top"),
   D("praat", "z9_kantlijn", 1, "Ga terug naar Bladzijdewachter Kantlijn bij de lezenaar in De Boekenlegger")],
  ["Zie je dat boek op de lezenaar? Het wil niet open. Ik heb het gevraagd, gekieteld en voor de kachel gelegd.",
   "Het heeft honderden verhalen verteld, en niemand vertelde het er een terug. Jij kent alle eindes. Neem het mee naar drie hoge plekken. Daar hoort het je het best."],
  "Drie hoge plekken: de veer, de toren en de klok.",
  ["Hij heeft mij nooit aangekeken. En nu lacht hij met zijn ezelsoren. Neem hem mee. Sla hem niet dicht met je staart ertussen."],
  lv=85, na=LAATSTE, soort="rijdier", actie_klaar="z9_rijdier:voorleesboek")

# ===== xp and coins (BOUWPLAN9 6: paid out as they are, 81.600 together) ===========================================================
for _q in QUESTS:
    _xp, _m = (4000, 26000) if _q["id"] == "z9_bi2_wolf" else (3200, 20000) if _q["id"] in LAATSTE else (2000, 12000)
    _q["beloning"]["xp"], _q["beloning"]["munten"] = _xp, _m
