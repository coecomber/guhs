"""
Zone 8 Het Ridderrijk, slice beweging (Java: feature/vadsrijk/zone8/beweging): the texts of the tracks, the things you click, the three
castle puzzles, the scenes (VERHAAL 3 - 5, word for word) and the subtitles of the three films. Dutch; en_us gets the same Dutch.

The models (.vox) and tracks (banen.json) are NOT made here: tools/vadsrijk/zone8/beweging/modellen8.py (by hand, outside sources).

Standalone (from the project root): python tools/features/vadsrijk_z8beweging.py
"""
import json
import os

K = "vadsrijk.z8beweging."
S = "vadsrijk.z8verhaal.scene."

T = {
    "entity.guhs.vr_z8_baanzitje": "Zitje",
    "entity.guhs.vr_z8_toestel": "Toestel",
    "entity.guhs.vr_z8_decor": "Decor",
    K + "cmd.reset": "Beweging vergeten: puzzels, katrollen en gezien-vinkjes van de films.",
    # the tracks
    K + "baan.dicht": "De tegengewichten van de Lange Baan hangen nog niet. Zonder tegengewicht ga je alleen maar omlaag. Recht omlaag.",
    K + "baan.start.vliegbaan_1": "Vasthouden, benen omhoog, mond dicht!",
    K + "baan.start.vliegbaan_2": "In de eikeldop, armen binnen. Zoef!",
    K + "baan.start.vliegbaan_3": "In de eikeldop, armen binnen. Zoef!",
    K + "baan.start.lange_baan": "De Lange Baan: één kabel, één gil.",
    K + "baan.start.zwaan_rond": "Er komt een zwaan aan zodra er plek is in het ballet. (Sluipen: terug naar de steiger)",
    K + "baan.start.tuin_1": "Je vaart mee. (Sluipen: terug naar de steiger)",
    K + "baan.start.tuin_2": "Je vaart mee. (Sluipen: terug naar de steiger)",
    K + "baan.start.tuin_3": "Je vaart mee. (Sluipen: terug naar de steiger)",
    K + "baan.start.tuin_4": "Je vaart mee met de première! (Sluipen: terug naar de steiger)",
    K + "baan.klaar.kabel": "Je bent er. Je haar staat naar achteren.",
    K + "baan.klaar.glij": "Plof. Zacht geland, op de plek waar iedereen zacht landt.",
    K + "baan.klaar.zwaan": "Terug bij de steiger. De zwaan knikt. Dat is veel, voor een zwaan.",
    # the things to click
    K + "toestel.steiger": "De steiger",
    K + "toestel.steiger.vraag": "Twaalf zwanen met torens, ze varen op rij. / Er is er vast één met een plekje voor jou erbij.",
    K + "toestel.steiger.ballet": "Het ballet danst in stijl nu, en niemand is nat. / Stap op als je wilt, voor een rondje langs de stad.",
    K + "toestel.steiger.rond": "Vaar een rondje om het slot",
    K + "toestel.blijf": "Nog even niet",
    K + "katrol.boterham.1": "Tussen de schakels zit een boterham. Met kaas. Hij is een beetje platgedrukt.",
    K + "katrol.boterham.2": "Hier zit er nog een. Met twee happen eruit. Iemand is gestoord tijdens de lunch.",
    K + "katrol.boterham.3": "De derde boterham hangt als een vlaggetje aan de haak. Hij wappert. Het is dus geen verse.",
    K + "katrol.leeg": "Deze katrol is schoon. Er hangt alleen nog een lucht van kaas.",
    K + "katrol.hapert": "De katrol hapert. Er zit iets tussen de schakels. Het ruikt naar kaas.",
    K + "katrol.soepel": "De katrol loopt als een zonnetje. Een heel zwaar zonnetje, aan een ketting.",
}

# the puzzles -------------------------------------------------------------------------------------------------------------------
P = K + "puzzel."
T.update({
    P + "stop": "Straks verder",
    P + "hert.titel": "De tegengewichten",
    P + "hert.onder": "de Lange Baan hangt recht",
    P + "hert.intro": "Aan een balk hangen vijf gewichten, elk in de vorm van een dier of wat een dier lekker vindt. Suizebol: \"Op volgorde, van eikel tot beer. Van licht naar zwaar. Dan veert de kabel precies goed terug.\"",
    P + "hert.weer": "De gewichten hangen al goed. Maar je mag ze er altijd nog eens af halen. Suizebol kijkt even de andere kant op.",
    P + "hert.stand": "Aan de kabel: %s (%s van de %s). Wat hang je er nu aan?",
    P + "hert.gewicht.0": "De eikel",
    P + "hert.gewicht.1": "De mus",
    P + "hert.gewicht.2": "De das",
    P + "hert.gewicht.3": "Het hert",
    P + "hert.gewicht.4": "De beer",
    P + "hert.goed.0": "Tik. De eikel hangt. Je hoort een eekhoorn zuchten.",
    P + "hert.goed.1": "Ting. De mus hangt erachter. De kabel wiebelt tevreden.",
    P + "hert.goed.2": "Tong. De das hangt. Kaarsrecht, uiteraard.",
    P + "hert.goed.3": "Tung. Het hert hangt. Nu de zwaarste nog.",
    P + "hert.fout": "De kabel slaat door en alles zwaait er weer af. Suizebol bukt zonder te kijken: \"Te zwaar, te vroeg! Van licht naar zwaar. Van eikel tot beer.\"",
    P + "hert.klaar": "DONG. De beer hangt, en de kabel zingt één lange, rechte toon, helemaal tot aan het toernooiveld. De Lange Baan is open!",
    P + "zwaan.titel": "De kring van twaalf",
    P + "zwaan.onder": "twaalf zwanen, twaalf linten",
    P + "zwaan.intro": "Pirouet: \"Ze varen in paren, per lint twee aan twee. / Zet jij ze op volgorde? Ik neurie wel mee. / Begin bij de aardbei, dan sinaasappel, zon, / dan gras en dan hemel. En pruim, als ik kon.\"",
    P + "zwaan.weer": "De kring klopt al, maar een toegift mag best. / Twaalf zwanen gaan klaarstaan. Nu jij nog de rest.",
    P + "zwaan.stand": "In de kring: %s (%s van de %s paren). Welk lint roep je nu?",
    P + "zwaan.lint.0": "Het rode lint",
    P + "zwaan.lint.1": "Het oranje lint",
    P + "zwaan.lint.2": "Het gele lint",
    P + "zwaan.lint.3": "Het groene lint",
    P + "zwaan.lint.4": "Het blauwe lint",
    P + "zwaan.lint.5": "Het paarse lint",
    P + "zwaan.goed.0": "Twee zwanen met rood, ze zwieren naar voor. / De andere tien die zingen in koor.",
    P + "zwaan.goed.1": "Oranje sluit aan met een buiging, heel sjiek. / Eén zwaan struikelt even. Dat hoort bij muziek.",
    P + "zwaan.goed.2": "Het geel glijdt erachter, zo licht als een veer. / Pirouet klapt één keer. En dan nog een keer.",
    P + "zwaan.goed.3": "Het groen komt er statig en sierlijk bij aan. / Dat zijn er al acht. Laat nu niemand meer gaan.",
    P + "zwaan.goed.4": "Daar is het blauw al, met Vier aan het roer. / Hij danst met de rest mee! Pirouet kijkt stoer.",
    P + "zwaan.fout": "BOEM. Twee torens, vier kransjes, het water wordt wild. / Opnieuw dan, vanaf rood. Pirouet heeft gegild.",
    P + "zwaan.klaar": "En paars sluit de kring, en het klopt als een klok. / Zelfs Vier danst nu rechtsom. Dat was wel een schok.",
    P + "beer.titel": "Hijsen!",
    P + "beer.onder": "de ketel staat boven",
    P + "beer.intro": "De reuzenketel hangt aan drie katrollen. De eerste trekt één tand per ruk, de tweede twee, de derde drie. Bouillon: \"Houd hem RECHT! Gaat één touw meer dan drie tanden voor, dan kiept hij. En dan zwemmen wij in de soep.\"",
    P + "beer.weer": "De ketel staat al boven, maar er is altijd een volgende portie.",
    P + "beer.stand": "Links %s  midden %s  rechts %s (elk touw moet zes tanden omhoog)",
    P + "beer.trek.1": "Trek links (1 tand)",
    P + "beer.trek.2": "Trek midden (2 tanden)",
    P + "beer.trek.3": "Trek rechts (3 tanden)",
    P + "beer.vol": "Dat touw kan zo'n ruk niet meer hebben: dan schiet de ketel over de rand.",
    P + "beer.scheef": "De ketel hangt scheef, glijdt, en zakt met een lange zucht terug naar de kade. Er is niets gemorst. Behalve één ui. Nog een keer, met beleid.",
    P + "beer.klaar": "KLONK. De ketel staat boven, kaarsrecht, zonder één druppel te morsen. Tweehonderd beren juichen. Dat voel je in de vloer.",
})

# the scenes (VERHAAL, word for word) ---------------------------------------------------------------------------------------------
SCENES = {
    "poort": ("Het Ridderrijk", "Welkom, mits u niet mager bent", [
        "Boven de boog wapperen vaandels: een hert, een zwaan, een beer. En een das. Die laatste hangt kaarsrecht, ook als het niet waait.",
        "Poortwachter Dubbelkin wijst op een grote weegschaal. \"Ga maar zitten. Niet bang zijn. Hoe zwaarder, hoe welkomer.\"",
        "De wijzer kruipt omhoog. MAGER... BIJNA... GAAT WEL... *ding!* GEZELLIG.",
        "\"Gezellig! Ga gauw door. En neem een broodje voor onderweg, anders ben je straks weer 'gaat wel'.\""]),
    "vier_tenten": ("Het Grote Toernooiveld", "drie ordes willen jou", [
        "Je zet één stap op het gras. Drie tentflappen vliegen tegelijk open.",
        "Bolle Bram: \"EEN RIDDER! Bij mij! Er is SOEP! Kom hier, dan krijg je een omhelzing!\" *KRAK* \"Dat was mijn tafel maar.\"",
        "Odette: \"Wie kiest voor de Zwaan, / die laat ik niet staan. / Wij wonen in een dier, / met uitzicht en met zwier.\"",
        "Achter een boompje fluistert iemand. Het boompje fluistert terug. Jonker Twijg: \"Heer Loof zegt... eh... 'hoi'. Dat is heel veel, voor hem.\"",
        "Dan kijken ze elkaar aan. \"Neem jij hem maar,\" zegt Bram. \"Nee, u,\" zegt Odette. \"...jij,\" zegt het boompje. Dat duurt wel even.",
        "De vierde tent gaat precies om twaalf uur open. Trompetje: \"En daar is... een stapel katten in een blikje!\" Iedereen lacht. \"Ach Trompetje. Weer mis.\""]),
    "burcht_schuift": ("De Dassenburcht", "vandaag iets dichterbij", [
        "Het is stil. De vlaggen hangen recht. Een Das-knecht kijkt links. Een Das-knecht kijkt rechts. Dan fluit hij. De gestreepte rok van de burcht gaat een heel klein stukje omhoog.",
        "*Piep. Piep. Piep.* De hele burcht schuift zeven stappen naar voren. De tuin schuift mee. De vogeltjes ook: die zitten op stokjes.",
        "Een tuinman rent erachteraan en legt een grasmat over de bandensporen. Hij veegt zijn voorhoofd af en begint te fluiten. Vals.",
        "Ergens achter je zegt Meetlint: \"Tweehonderdvijf... nee... honderdachtennegentig! Zie je wel! HET KRIMPT!\""]),
    "finale": ("De finale", "wie kan het hardst?", [
        "Trompetje: \"TETTERETET! Links: een kruiwagen met drie vlaggen! Rechts: een stapel katten in een blikje!\" Iedereen lacht. Vier arena's vol. Zelfs de taart lijkt te kijken.",
        "Eerste rit. De lansen raken elkaar. *Tik.* De Minnestreel staat op. *(pling)* \"Die vocht met een leger van lepels, zo hoog als een huis!\"",
        "Het publiek juicht. Brie stopt zijn paard. Daar kan hij niet tegen. \"Lepels? Ik versloeg eens een leger van VORKEN. Geblinddoekt.\" Hij friemelt aan een medaille. Zijn borst zwelt. *Krak.*",
        "Tweede rit. \"Die zweeg er zo hard dat het bos ervan boog!\" Brie: \"Ik zweeg eens zo hard dat een VULKAAN zijn excuses aanbood!\" Zijn borst is nu zo rond als een duif op zondag. *Krak, krak.*",
        "Derde rit. \"Die trok een gedicht uit de bek van een leeuw!\" Brie: \"Ik... ik versloeg EEN LEGER VAN TIENDUIZEND! HELEMAAL ALLEEN! MET MIJN PINK!\" Hij friemelt met twee pootjes tegelijk. Zijn borst duwt, zijn hals duwt, zijn helm piept.",
        "Jij zegt niets. Jij biedt hem een knabbel aan. Dat is te veel. ***POP!***",
        "De helm schiet omhoog. Hoger dan de zeepkisttoren. Hij draait, glimt, en landt op het scorebord. *Bonk.* Uilke: \"Punt voor...\" Hij zet zijn bril op. \"...een kat?\"",
        "Daar staat een grauwe Mika met een witte snor, een steek met een punt kaas erop, en een borst zo bol als een ballon. Die loopt langzaam leeg. *Pfffffff.* Om hem heen veertig harnassen. Uit veertig helmen steken oortjes.",
        "Het hele veld is stil. Dan zegt Trompetje heel zacht: \"Een stapel katten in een blikje. Ik had het goed.\" Hij moet even gaan zitten.",
        "Brie kijkt rond. Hij friemelt. \"Dit... was... precies... het PLAN! Ik ben Generaal Brie van Bluf! De Lange Vinger van de Keizer! Jullie zijn... eh... omsingeld!\"",
        "Van kniehoogte klinkt gebrul. Het is Sergeant Streng, plat op zijn buik, met een lijstje: \"GENERAAL! WIJ ZIJN MET EENENVEERTIG, GENERAAL!\" \"Zeg dat niet zo HARD, Streng.\" \"IK KAN NIET ZACHTER, GENERAAL!\"",
        "\"AAN DE WIELEN!\" De grasmatten rollen op. De geraniums vallen om. De gestreepte rok vliegt omhoog. Onder de burcht: acht wielen, zo hoog als huizen. De mooie gevel wappert. Het is hout. Nat hout.",
        "De hele Etagetaart dendert op het veld af. De tribunes gillen. Bolle Bram gaat er met gespreide armen voor staan: \"KOM DAN! HIER! OMHELZING!\"",
        "*Piiiiep.* De burcht stopt. Uit het onderste raampje brult Streng: \"GENERAAL! DE HANDREM ZIT ER NOG OP! EN UW MEDAILLES LIGGEN NOG IN DE WAS!\"",
        "*Piep. Piep. Piep.* De burcht rijdt achteruit, netjes terug naar zijn heuvel. \"WIJ KOMEN TERUG!\" roept Brie. \"DONDERDAG! OF EERDER!\""]),
    "tafel": ("De Ronde Tafel", "wie zit het eerst?", [
        "Drie stoelen aan de tafel. Drie leiders in de deur. \"Na u.\" \"Na u.\" \"...na u.\"",
        "Jij gaat zitten. Zomaar. In het midden van de legende klinkt een *krak*. Je stoel is driehonderd jaar oud.",
        "\"Kijk,\" zegt Het Lege Harnas. \"Een ridder van alle drie. Dan is er geen eerste. Dan is er maar één.\"",
        "Ze gaan zitten. Alle drie. Tegelijk. Bram huilt. Odette rijmt niet. Loof praat. Tegen mensen.",
        "Loof: \"We hebben boogschutters. Zij heeft zwanen. Hij heeft... armen. Als we het SAMEN doen, houden we die wielen tegen.\"",
        "De knabbel ligt in het midden. Iedereen kijkt ernaar. \"Straks,\" zegt Bram. \"Als het klaar is. Dan mag jij hem.\" \"Nee, jij.\" \"Nee, jij.\" Het Lege Harnas zucht tevreden."]),
    "broodmes": ("Het broodmes", "sjlup", [
        "Sjlup.",
        "Het zwaard glijdt eruit. Het glimt. Het heeft een geribbeld randje.",
        "Stilte. Dan zegt iemand achter in de rij: \"Dat is een broodmes.\"",
        "Korstje leest de inscriptie: \"Wie mij trekt, is de ware... Snijder van het Ontbijt.\" Hij knielt. De hele rij knielt. Iemand heeft boter bij zich."]),
    "mol_boven": ("De Orde van de Mol", "op de goede plek", [
        "Midden op de steekspelbaan komt een molshoop omhoog. Dan een vlaggetje. Dan Graaf Graaf, met zijn ogen dicht en zijn lans klaar.",
        "De hele tribune valt stil. Dan begint Supporter Juich. Dan iedereen.",
        "Graaf Graaf doet één oog open. \"Er is... PUBLIEK,\" zegt hij. En hij gaat zitten, want zijn benen doen het even niet meer.",
        "Trompetje: \"TETTERETET! Dames en heren! Een... een...\" Hij kijkt heel lang. \"...een MOL!\" Hij had het goed. Hij merkt het zelf niet."]),
    "medaille": ("De eerste echte medaille", "Voor het Eerlijk Toegeven", [
        "De burcht staat stil, midden op het toernooiveld. Op de rand zit een leeggelopen generaal, zonder helm, zonder medailles, zonder borst.",
        "\"Straf?\" vraagt hij. \"Ik kan goed straf. Ik heb het geoefend.\"",
        "Bram, Odette en Loof overleggen. Dat duurt lang, want niemand wil als eerste praten. Dan doet Loof het.",
        "Loof hangt iets om zijn nek. Een rondje koek aan een touwtje. Er staat op: VOOR HET EERLIJK TOEGEVEN.",
        "Brie kijkt ernaar. \"Deze... heb ik niet zelf gemaakt.\" Zijn snor trilt. \"Ik heb er vierhonderdtwaalf. Dit is de eerste.\"",
        "Hij huilt zo hard dat Bram hem moet omhelzen. *KRAK.* \"Dat was mijn lintje maar,\" snikt Brie.",
        "Hij schuift een ring van zijn vinger. \"Hier. Hij knelde toch. De Keizer zei dat ik erin zou groeien.\""]),
    "brief": ("Een brief naar Nooitgenoeg", "Brie's allergrootste bluf", [
        "Brie zit aan een tafeltje onder het scorebord, met een veer. Hij friemelt aan zijn koek.",
        "\"Als de Keizer hoort dat ik verloren heb, stuurt hij een leger. Een echt leger. Dus...\" Hij schrijft.",
        "*\"Aan Zijne Grauwheid. Het Ridderrijk is veroverd. Het was zwaar. Tienduizend ridders. Ik ben gewond aan mijn pink, maar ik klaag niet. Ik houd het hier bezet. U hoeft NIEMAND te sturen. Echt niet. Het is hier ook heel lelijk. Groetjes, uw Brie.\"*",
        "\"Dat is de grootste bluf van mijn leven,\" zegt hij. \"En de eerste die ik voor een ander doe.\" Hij kijkt naar zijn pootjes. Ze liggen stil.",
        "Uilke: \"Zeg, jongen. Kun jij medailles poetsen? Ik heb er honderden. En iemand moet me wakker maken.\""]),
    "knabbel": ("De laatste knabbel", "na u", [
        "Vier stoelen aan de Ronde Tafel. Eén schaal. Eén knabbel.",
        "Iedereen kijkt naar Brie. Hij heeft hem nog nooit zo dichtbij gezien. Zijn maag knort.",
        "Hij schuift de schaal weg. \"Neemt u hem maar.\" Zijn pootjes liggen stil.",
        "Het blijft lang stil. Dan zegt Bram: \"Nee, jij.\" Odette: \"Nee, u.\" Loof: \"...jullie.\"",
        "Onder de tafel klinkt: *klop, klop, klop.* Iedereen kijkt naar Bertus. Bertus slaapt.",
        "Uilke schrikt wakker. \"Onbeslist! Het toernooi begint opnieuw!\" Heel het Ridderrijk juicht."]),
    "troonzaal8": ("Nooitgenoeg", "een brief voor de Keizer", [
        "De troonzaal. Een mager grauw pootje op een leuning. Tik, tik, tik, tik, tik.",
        "Krabbel leest voor. \"...'gewond aan mijn pink', heer. 'Maar ik klaag niet.' Er zit een vlek op. Ik denk een traan. Of soep.\"",
        "Een heel lange stilte. \"Eindelijk. Eén Vinger. Die doet. Wat ik zeg.\" Het pootje schuift een grauw vlaggetje over de kaart, midden in het Ridderrijk. Het blijft niet staan. Het zakt langzaam scheef.",
        "In de schaduw staat iets groots. Heel groot en heel recht. \"Duim. Zie je? Zo doet. Brie dat.\"",
        "Een stem als een dichtvallende deur: \"Brie had een leger van eenenveertig. Ik heb ze geteld. Op mijn duim.\" \"Dat is. Eén, Duim.\" \"...Precies. Het klopt niet.\"",
        "De Duim kijkt naar het scheve vlaggetje. Heel lang."]),
}
MOL = "Onder de tafel klinkt een stemmetje. \"Nee... u.\" Het tafelblad komt omhoog. Graaf Graaf kijkt over de rand, precies de verkeerde kant op. \"Zijn wij te laat?\" \"Driehonderd jaar,\" zegt Uilke. \"Dat valt mee,\" zegt Graaf Graaf. Iemand schuift een vijfde stoel aan. Een heel lage."

# the subtitles of the films (short: you see the rest) ----------------------------------------------------------------------------
FILMS = {
    "vr_z8_burcht_schuift": ("De Dassenburcht", [
        "De Dassenburcht. Vandaag iets dichterbij.",
        "Het is stil. Een Das-knecht kijkt links. Een Das-knecht kijkt rechts. Dan fluit hij.",
        "De gestreepte rok van de burcht gaat een heel klein stukje omhoog.",
        "Piep. Piep. Piep. De tuin schuift mee. De vogeltjes ook: die zitten op stokjes.",
        "Een tuinman legt een grasmat over de bandensporen en begint te fluiten. Vals.",
        "Meetlint: Tweehonderdvijf... nee... honderdachtennegentig! Zie je wel! HET KRIMPT!"]),
    "vr_z8_finale": ("De finale", [
        "De finale. Wie kan het hardst?",
        "Trompetje: TETTERETET! Links: een kruiwagen met drie vlaggen! Rechts: een stapel katten in een blikje!",
        "De Minnestreel: (pling) \"Die vocht met een leger van lepels, zo hoog als een huis!\"",
        "Ridder Brie von Bluf: Lepels? Ik versloeg eens een leger van VORKEN. Geblinddoekt. (Krak.)",
        "De Minnestreel: \"Die zweeg er zo hard dat het bos ervan boog!\"",
        "Ridder Brie von Bluf: Ik zweeg eens zo hard dat een VULKAAN zijn excuses aanbood! (Krak, krak.)",
        "De Minnestreel: \"Die trok een gedicht uit de bek van een leeuw!\"",
        "Ridder Brie von Bluf: Ik... ik versloeg EEN LEGER VAN TIENDUIZEND! HELEMAAL ALLEEN! MET MIJN PINK!",
        "Jij zegt niets. Jij biedt hem een knabbel aan. Dat is te veel.",
        "POP!",
        "Uilke: Punt voor... (hij zet zijn bril op) ...een kat?",
        "Trompetje (heel zacht): Een stapel katten in een blikje. Ik had het goed.",
        "Brie: Dit... was... precies... het PLAN!",
        "Brie: Ik ben Generaal Brie van Bluf! De Lange Vinger van de Keizer! Jullie zijn... eh... omsingeld!",
        "Sergeant Streng: GENERAAL! WIJ ZIJN MET EENENVEERTIG, GENERAAL!",
        "Brie: Zeg dat niet zo HARD, Streng.",
        "Sergeant Streng: IK KAN NIET ZACHTER, GENERAAL!",
        "Brie: AAN DE WIELEN!",
        "Bolle Bram: KOM DAN! HIER! OMHELZING!",
        "Streng: GENERAAL! DE HANDREM ZIT ER NOG OP! EN UW MEDAILLES LIGGEN NOG IN DE WAS!",
        "Brie: WIJ KOMEN TERUG! DONDERDAG! OF EERDER!"]),
    "vr_z8_troonzaal8": ("Nooitgenoeg", [
        "Nooitgenoeg. Een brief voor de Keizer.",
        "Tik, tik, tik, tik, tik.",
        "Krabbel: ...'gewond aan mijn pink', heer. 'Maar ik klaag niet.' Er zit een vlek op. Ik denk een traan. Of soep.",
        "De Keizer: Eindelijk. Eén Vinger. Die doet. Wat ik zeg.",
        "Het pootje schuift een grauw vlaggetje over de kaart. Het blijft niet staan.",
        "De Keizer: Duim. Zie je? Zo doet. Brie dat.",
        "Een stem als een dichtvallende deur: Brie had een leger van eenenveertig. Ik heb ze geteld. Op mijn duim.",
        "De Keizer: Dat is. Eén, Duim.",
        "De stem: ...Precies. Het klopt niet.",
        "De Duim kijkt naar het scheve vlaggetje. Heel lang."]),
}


def teksten():
    t = dict(T)
    for id_, (titel, onder, regels) in SCENES.items():
        t[S + id_ + ".titel"], t[S + id_ + ".onder"] = titel, onder
        for i, r in enumerate(regels):
            t[S + id_ + "." + str(i)] = r.replace("*", "")
    t[S + "knabbel.4.mol"] = MOL
    for id_, (titel, regels) in FILMS.items():
        t["scene.guhs." + id_ + ".titel"] = titel
        for i, r in enumerate(regels):
            t["scene.guhs." + id_ + "." + str(i)] = r
    return t


def build(h):
    for k, v in teksten().items():
        h.lang(k, v, v)


def _direct():
    t = teksten()
    for taal in ("nl_nl", "en_us"):
        p = os.path.join("src", "main", "resources", "assets", "guhs", "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            data = json.load(f)
        data.update(t)
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, ensure_ascii=False, indent=2)
            f.write("\n")
    print(f"vadsrijk_z8beweging: {len(t)} texts")


if __name__ == "__main__":
    _direct()
