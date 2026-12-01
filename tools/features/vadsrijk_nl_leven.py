"""
1.11 round 3, slice leven (113-leven): life in no-man's-land between Het Zijdeland (zone 6) and Vadswatt (zone 7) (VASTELAND_REVAMP
"Feedback test client 3" + "Ronde 19"). Java: feature/vadsrijk/niemandsland (NlPlekken, NlNpcs, NlHaken, NlRegistry).

  - NPCs "nl_*": the caravan rest where the desert turns green (caravan guh + campfire guard), the bridge keeper at the big bridge over
    De Vadsstroom (toll in knabbels as a joke), the fisher guh at the jetty, the sleeping guh on the picnic blanket, a joker at the
    ruined lookout tower and five travellers "op weg naar het Piep Paradijs" (spyglass, cart, stick with a knapzak) who wander along
    the roads and spread rumours about the hidden Paradijs;
  - six small quests "z7_nl_*" (1-2 steps each). Ids start with z7_ on purpose: they count for zone 7 (its Verkenningsboek page,
    category "zij", plus the category "niemandsland" for the sights) and follow zone 7's gate;
  - texts: vadsrijk.npc.* for the NPCs/quests, vadsrijk.nlleven.* for the rest. en_us gets the same Dutch for now.
Writes data/guhs/vadsrijk/npc/quests_nl.json (Quests.BESTAND_NL, read after zone 7).

Standalone (from the project root): PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_nl_leven.py
"""
import json
import os
import re

P = "vadsrijk.npc."
Z = "vadsrijk.nlleven."
JAVA = os.path.join("src", "main", "java", "nl", "juiced", "guhs", "feature", "vadsrijk", "niemandsland")

_RUST = "bij de karavaanrustplaats waar de roze woestijn groen wordt, aan de weg van het Zijdeland naar Vadswatt"
_BRUG = "bij het brugwachtershuisje aan de grote brug over De Vadsstroom, op de weg naar Vadswatt"
_STEIGER = "bij de steiger aan De Vadsstroom, oostelijk van de grote brug"
_WEIDE = "op de bloemenweide met de bijenkorf, ten noordwesten van de grote brug naar Vadswatt"
_TOREN = "bij de vervallen uitkijktoren, ten oosten van de weg naar Vadswatt"
_STAL = "bij de Pluimguh-stal aan de weg van het Zijdeland naar Vadswatt, waar het zand groen wordt (ten noordwesten van de karavaanrustplaats, het zandpaadje 'stalpad' af)"

NPCS = {
    "nl_karavaanguh": ("Karavaanguh Kameelhaar", [
        "Hier wordt de woestijn groen. Mijn bultguh weet niet wat ze ziet. Ze eet het gras. Ze eet ALLES.",
        "Wij brengen dadels naar Vadswatt en koperen pannetjes terug. Iedereen blij. Behalve mijn rug.",
        "Heb je ooit van het Piep Paradijs gehoord? Ik niet. Maar iedereen die hier langskomt, gaat erheen."], _RUST + ", naast de bultguh"),
    "nl_karavaanwacht": ("Karavaanwacht Zandloopje", [
        "Steek het reiskampvuur aan: hier word je wakker als je onderweg flauwvalt. Tussen het zand en het gras in.",
        "Ik bewaak de karavaan. Vooral tegen konijntjes. Ze zijn snel en ze willen dadels.",
        "Weet je waarom guhs niet verdwalen in de woestijn? Ze volgen hun neus. Hun neus volgt de koekjes."], _RUST + ", bij het kampvuur"),
    "nl_brugwachter": ("Tolguh Knabbeltol", [
        "Halt! Tol! Eén knabbel per voet. Je hebt er twee? Dan is het twee knabbels. Grapje. Loop maar door.",
        "Aan de overkant ligt Vadswatt. Een stad van koper. Vroeger hoorde je de tram tot hier. Nu fluistert alles.",
        "Al die reizigers op weg naar het Piep Paradijs. Niemand weet waar het is. Ik heb ze een kaart verkocht. Hij is leeg."],
        _BRUG + ", voor het huisje met het slagboompje"),
    "nl_visser": ("Visser Dobber", [
        "Ssst, de vissen luisteren. Nee, dat is niet het Stiltebevel. Dat is gewoon vissen.",
        "In De Vadsstroom zwemmen visjes, eendjes en een otterguh die op zijn rug drijft. Hij heeft het beter dan ik.",
        "Ik heb hier vorig jaar een vis gevangen zo groot als een bultguh. Ik heb hem teruggegooid. Hij keek zo lief."],
        _STEIGER + ", aan het eind van de steiger"),
    "nl_slaper": ("Dutje", [
        "...zzz... nog vijf minuutjes... zzz...",
        "...zzz... bloemen... picknick... wie heeft mijn koekje... zzz...",
        "...zzz... Piep Paradijs... achter de waterval... zzz..."], _WEIDE + ", op het picknickkleed"),
    "nl_kampvuurguh": ("Grapjesguh Giechel", [
        "Waarom nam de guh een ladder mee naar de uitkijktoren? Omdat de trap weg is! Haha. Nee echt, de trap is weg. Pas op.",
        "Wat zegt een kampvuur tegen een guh? Ik vind je heel warm! Hihi.",
        "Welke guh is altijd moe? Een slaapguh! Dutje ligt daar op de bloemenweide. Al drie dagen."], _TOREN + ", bij de deur van de toren"),
    "nl_reiziger_1": ("Reiziger Verrekijkertje", [
        "Ik ben op weg naar het Piep Paradijs! Met mijn verrekijker. Ik zie het al bijna. Dat is een berg. Hmm.",
        "Ze zeggen dat het Paradijs verstopt ligt in een kring van bergen. Met maar een paar ingangen. Geheime.",
        "Een reiziger vertelde me: zoek het water dat valt. Ik heb overal water gezien. Het viel niet."],
        "langs de weg tussen de karavaanrustplaats en de grote brug over De Vadsstroom"),
    "nl_reiziger_2": ("Karretjesguh Wiebel", [
        "Mijn karretje zit vol met alles wat je nodig hebt in het Paradijs. Koekjes. Een kussen. Nog meer koekjes.",
        "Het wiel piept. Daarom heet ik Wiebel. Of piept het wiel omdat ik Wiebel heet? Dat weet niemand.",
        "In het Paradijs zijn de muizen roze en de Blubs zingen. Dat zegt mijn tante. Mijn tante zegt veel."],
        "langs de weg ten noorden van de grote brug, op weg naar Vadswatt"),
    "nl_reiziger_3": ("Zwerfguh Knapzak", [
        "Een stok, een touw, een knapzak. Meer heb je niet nodig. Behalve misschien een paraplu. En sokken.",
        "Ik loop al drie weken naar het Piep Paradijs. Ik loop in rondjes, denk ik. Ik zie steeds dezelfde boom.",
        "Het Paradijs heeft een pas over de bergen, zeggen ze. Een geitenpaadje. Voor geiten. En voor dappere guhs."],
        "langs de weg vlak voor de Zuidoever van Vadswatt"),
    "nl_reiziger_4": ("Mevrouw Stapvoet", [
        "Ik ga naar het Piep Paradijs. Om uit te rusten. Van het lopen naar het Piep Paradijs.",
        "Bij die omgevallen kar ligt een knuffel. Ik heb hem niet meegenomen. Hij keek zo tevreden.",
        "Volg het water naar het oosten, zegt iedereen. Ik volg het water. Het water volgt mij niet."],
        "bij de omgevallen kar aan de oever, ten oosten van de brug"),
    "nl_reiziger_5": ("Opa Wandelstok", [
        "Toen ik jong was, liep ik het hele land rond. Nu loop ik het hele land rond. Langzamer.",
        "Vroeger stonden hier grenspalen van de Keizer. Grauw en lelijk. Nu groeit er mos op. Veel mooier.",
        "Het Piep Paradijs? Ik ben er geweest. Denk ik. Het was roze en er piepte iets. Of dat was mijn knie."],
        "langs de weg bij de vervallen uitkijktoren"),
    "nl_pluimmeester": ("Stalmeester Pluimpaard", [
        "Welkom in de Pluimguh-stal! Hier trainen we Pluimguhs voor de lange wegen van het vasteland. Veertjes overal. Niezen mag.",
        "Een Pluimguh op een eiland rent prima. Maar op het vasteland zijn de wegen lang. Dan moet je veren goed liggen.",
        "Ik heb ooit een Pluimguh getraind die zo snel was dat zijn eigen veren hem niet bijhielden. Ze kwamen een uur later."],
        _STAL + ", bij de staldeur"),
    "nl_reiziger_6": ("Reizigster Kompasje", [
        "Ik warm mijn pootjes bij dit kampvuurtje. Daarna op naar het Piep Paradijs. Of naar Kieszone B. Wat het eerst komt.",
        "Een geitenpaadje over de bergen, zeggen ze. Vanaf het noordoosten. Ik ben bang voor geiten.",
        "Mijn kompas wijst altijd naar de koekjes in mijn tas. Handig, maar niet voor de weg."],
        "bij het kampvuurtje aan De Oostweg, van Vadswatt naar Kieszone B"),
    "nl_reiziger_7": ("Reiziger Sjokje", [
        "Ik kom uit het Zijdeland en ik ga naar het Piep Paradijs. Ik heb zand in mijn sokken. Al weken.",
        "Ze zeggen dat er een tunnel is achter een waterval. Ik heb nog geen waterval gezien. Wel heel veel zand.",
        "Dat bordje daar zegt 'Keizerzone: NEE'. Ik ga daar dus niet heen. Ik ben gehoorzaam."],
        "bij het kampvuurtje aan de weg van het Zijdeland naar Kieszone A"),
}

PLEK_POI = {
    "z7_nl_karavaanrust": _RUST,
    "z7_nl_kist": "op het zandstrandje aan de zuidoever van De Vadsstroom, links naast de grote brug",
    "z7_nl_uitkijktoren": "boven op de vervallen uitkijktoren ten oosten van de weg naar Vadswatt",
    "z7_nl_steiger": _STEIGER,
    "z7_nl_pluimguhstal": _STAL,
    "z7_nl_baan_1": _STAL + ", op de slalom langs de pluimpalen op het noordelijke rechte stuk van de oefenbaan",
    "z7_nl_baan_2": _STAL + ", op het westelijke eind van de ovale oefenbaan",
    "z7_nl_baan_3": _STAL + ", op het zuidelijke rechte stuk van de oefenbaan",
    "z7_nl_baan_4": _STAL + ", terug bij de start van de oefenbaan, naast het bordje 'Trainingsbaan'",
    "z7_nl_weide": _WEIDE,
}

VONDST_TEKST = {
    "z7_nl_dobber": "Het rode dobbertje van Dobber! (%s/%s)",
    "z7_nl_bloemen": "Een bloemetje voor de picknick! (%s/%s)",
    "z7_nl_veren": "Een losgeschud pluimveertje! (%s/%s)",
}
KNUFFELS = {"knuffel_kar": "Karknuffeltje"}
UITKIJKEN = {"z7_nl_uitkijktoren": "De vervallen uitkijktoren"}

QUESTS = []


def D(soort, doel, n, tekst, bron="", kans=0.0, plek=""):
    return dict(soort=soort, doel=doel, n=n, tekst=tekst, bron=bron, kans=kans, plek=plek)


def Q(id, gever, titel, tekst, doelen, aanbod, bezig, klaar, munten=0, lv=62, inleveren=None, praat=None, xp=800):
    QUESTS.append(dict(id=id, soort="zij", gever=gever, titel=titel, tekst=tekst, doelen=doelen, aanbod=aanbod, bezig=bezig, klaar=klaar,
                       beloning=dict(xp=xp, munten=munten, items=[], wapen=False, loot=""), lv=lv, na=[], inleveren=inleveren or gever,
                       praat=praat or {}))


Q("z7_nl_kist", "nl_karavaanguh", "De verloren kist",
  "Bij de grote brug over De Vadsstroom viel er een kist van de karavaan. Kameelhaar zag het te laat: de bultguh was al aan het grazen. "
  "In de kist zitten dadels voor de markt van Vadswatt.",
  [D("gebied", "poi:z7_nl_kist", 1, "Pak de kist op (rechtsklik): op het zandstrandje aan de zuidoever, links naast de grote brug", plek="poi:z7_nl_kist"),
   D("praat", "z7_veerkracht", 1, "Breng de kist naar Marktkoopman Veerkracht in de Overdekte Markt van Vadswatt", plek="npc:z7_veerkracht")],
  [("npc", "Mijn kist! Ergens bij de brug is hij van de bultguh gegleden. Ze was aan het grazen. Ze graast altijd."),
   ("npc", "Wil jij hem naar Vadswatt brengen? Naar Marktkoopman Veerkracht, in de markt. Hij wacht op mijn dadels.")],
  "De kist bij de brug, en dan naar Veerkracht in Vadswatt.",
  [("npc", "(fluistert) Dadels! Van Kameelhaar! Eindelijk iets zoets in deze stille stad."),
   ("npc", "(fluistert) Hier, voor de moeite. En zeg tegen Kameelhaar dat de pannetjes klaarstaan.")],
  munten=8000)
Q("z7_nl_tol", "nl_brugwachter", "Tol in knabbels",
  "Tolguh Knabbeltol bewaakt de grote brug naar Vadswatt. Hij vraagt tol. In knabbels. Of in iets anders, als je lief kijkt.",
  [D("meld", "z7_nl:tol", 1, "Betaal de tol: klik nog eens op Tolguh Knabbeltol, bij zijn huisje aan de grote brug", plek="npc:nl_brugwachter")],
  [("npc", "Tol! Eén knabbel. Of twee. Of een knuffel. Ik neem ook knuffels aan."),
   ("npc", "Klik nog eens op me, dan betaal je. Ik heb een bakje.")],
  "De tol betalen bij Knabbeltol.",
  [("npc", "Betaald! Kijk, je knabbel. Ik geef hem je terug. Je mag altijd door. Het was maar een grapje."),
   ("npc", "Maar vertel het niet door. Dan komt niemand me meer knuffels brengen.")],
  munten=3000, xp=500)
Q("z7_nl_dobber", "nl_visser", "Het rode dobbertje",
  "Visser Dobber is zijn rode dobber kwijt. Hij dreef weg op De Vadsstroom en spoelde ergens aan.",
  [D("geheim", "teller:z7_nl_dobber", 1, "Raap het rode dobbertje op (rechtsklik): aangespoeld op het strandje oostelijk van de steiger", plek="poi:z7_nl_steiger")],
  [("npc", "Mijn dobbertje! Rood met een wit puntje. Hij dreef weg. Ik durfde niet te zwemmen. De otterguh keek."),
   ("npc", "Hij ligt vast ergens op het strandje naast de steiger. Rood zie je van ver.")],
  "Het rode dobbertje op het strandje naast de steiger.",
  [("npc", "Dat is hem! Je bent een held. Een natte held, misschien, maar een held."),
   ("npc", "Neem dit mee. Een visverhaal. Het is gratis. Ze zijn altijd gratis.")],
  munten=5000)
Q("z7_nl_picknick", "nl_slaper", "Bloemen voor de picknick",
  "Dutje ligt al drie dagen te slapen op zijn picknickkleed. In zijn slaap mompelt hij iets over bloemen.",
  [D("geheim", "teller:z7_nl_bloemen", 3, "Pluk 3 bosjes bloemetjes (rechtsklik) op de bloemenweide rond Dutjes picknickkleed",
     plek="poi:z7_nl_weide")],
  [("npc", "...zzz... de picknick... er moeten bloemen bij... drie... zzz..."),
   ("npc", "...zzz... niet wakker maken... zzz...")],
  "Drie bloemetjes voor de picknick.",
  [("npc", "...zzz... oh... bloemen... wat lief... zzz..."),
   ("npc", "...zzz... neem een koekje... ik droom er nog wel eentje... zzz...")],
  munten=5000)
Q("z7_nl_geruchten", "nl_reiziger_1", "Geruchten over het Paradijs",
  "Reiziger Verrekijkertje verzamelt alles wat de reizigers over het Piep Paradijs zeggen. Misschien vormt het samen een kaart.",
  [D("praat", "nl_reiziger_2", 1, "Vraag Karretjesguh Wiebel ten noorden van de brug wat hij over het Paradijs weet", plek="npc:nl_reiziger_2"),
   D("praat", "nl_reiziger_3", 1, "Vraag Zwerfguh Knapzak vlak voor de Zuidoever van Vadswatt", plek="npc:nl_reiziger_3"),
   D("praat", "nl_brugwachter", 1, "Vraag Tolguh Knabbeltol bij de grote brug", plek="npc:nl_brugwachter")],
  [("npc", "Iedereen weet iets over het Piep Paradijs. Niemand weet alles. Als we alles samen leggen..."),
   ("npc", "Vraag het aan Wiebel, aan Knapzak en aan de brugwachter. Ik schrijf het op.")],
  "Drie geruchten over het Paradijs.",
  [("npc", "Een kring van bergen. Water dat valt. Een geitenpaadje. En een wegwijzer die half onder de ranken ligt."),
   ("npc", "Dat is geen kaart. Dat is een raadsel. Maar wel een mooi raadsel. Dank je!")],
  munten=6000,
  praat={"nl_reiziger_2": [("npc", "Het Paradijs? Mijn tante zegt: achter het water dat valt. Je vaart er zo doorheen. Of je loopt. Nat."),
                           ("npc", "Ze zegt ook dat de muizen er roze zijn. Dat is vast waar.")],
         "nl_reiziger_3": [("npc", "Er gaat een pas over de bergen. Een geitenpaadje over richels. Ik ben er niet geweest. Ik ben geen geit."),
                           ("npc", "Zeg tegen Verrekijkertje: neem stevige schoenen mee.")],
         "nl_brugwachter": [("npc", "Het Paradijs? Ik verkoop er kaarten van. Ze zijn leeg. Maar ik weet wel iets."),
                            ("npc", "Er staat een oude wegwijzer, half onder de ranken. Er staat iets op als 'P..p P..rad..s'. Dan ben je dichtbij.")]})
Q("z7_nl_uitkijk", "nl_kampvuurguh", "De vervallen uitkijktoren",
  "Grapjesguh Giechel zegt dat je vanaf de vervallen uitkijktoren zowel het Zijdeland als Vadswatt kunt zien. En hij wil weten of het waar is.",
  [D("gebied", "poi:z7_nl_uitkijktoren", 1, "Klim binnen in de vervallen uitkijktoren naar boven en ga op de bovenste vloer staan", plek="poi:z7_nl_uitkijktoren")],
  [("npc", "Daarboven zie je alles. Zeggen ze. Ik ben er nooit geweest. Ik heb hoogtevrees. Haha. Nee echt."),
   ("npc", "Klim jij? Dan vertel je mij wat je ziet. Dan hoef ik niet.")],
  "Boven op de uitkijktoren.",
  [("npc", "Roze duinen aan de ene kant, koperen torens aan de andere? En de rivier ertussen? Wat mooi. Ik geloof je op je woord."),
   ("npc", "Weet je wat ook mooi is? Een grap. Waarom huilde de toren? Hij was vervallen! Hihi.")],
  munten=4000, xp=600)

# ===== De Pluimguh-stal (request 2026-11-28): 3 steps at the stable master; the reward is the mounts slice's nl_pluimguh:training
Q("z7_nl_pluim1", "nl_pluimmeester", "Pluimguh-stal: veertjes overal",
  "In de Pluimguh-stal hebben de Pluimguhs zich uitgeschud. Overal liggen veertjes. Stalmeester Pluimpaard wil ze terug: een Pluimguh "
  "zonder al zijn veren rent scheef.",
  [D("geheim", "teller:z7_nl_veren", 3, "Raap 3 witte pluimveertjes op (rechtsklik): in en achter de Pluimguh-stal",
     plek="poi:z7_nl_pluimguhstal")],
  [("npc", "Hatsjoe! Pardon. De Pluimguhs hebben zich uitgeschud. Hier ligt een veer, daar ligt een veer, in mijn thee ligt een veer."),
   ("npc", "Raap er drie op, dan steek ik ze terug. Voorzichtig. Ze kriebelen.")],
  "Drie pluimveertjes rond de stal.",
  [("npc", "Drie! Kijk, ze passen precies. Deze Pluimguh rent weer rechtdoor. Bijna."),
   ("npc", "Heb jij zelf een Pluimguh? Dan heb ik iets voor je. Een oefenbaan. Voor de lange wegen van het vasteland.")],
  munten=4000, xp=800)
Q("z7_nl_pluim2", "nl_pluimmeester", "Pluimguh-stal: de oefenbaan",
  "Naast de stal ligt een ovale oefenbaan, tegen de klok in: de slalom langs de pluimpalen, het westelijke eind, het zuidelijke rechte "
  "stuk en terug naar de start. Rij hem met je eigen Pluimguh. Lopen telt niet: Pluimpaard kijkt.",
  [D("gebied", "poi:z7_nl_baan_1", 1, "Rij op je Pluimguh de slalom langs de pluimpalen (noordelijke rechte stuk van de oefenbaan)",
     plek="poi:z7_nl_baan_1"),
   D("gebied", "poi:z7_nl_baan_2", 1, "Door de bocht naar het westelijke eind van de baan", plek="poi:z7_nl_baan_2"),
   D("gebied", "poi:z7_nl_baan_3", 1, "Over het zuidelijke rechte stuk", plek="poi:z7_nl_baan_3"),
   D("gebied", "poi:z7_nl_baan_4", 1, "En terug naar de start, bij het bordje 'Trainingsbaan'", plek="poi:z7_nl_baan_4")],
  [("npc", "Tegen de klok in: slalom, bocht, rechte stuk, finish. Rij op je eigen Pluimguh, anders telt het niet. Ik zie alles. Ik heb een verrekijker."),
   ("npc", "Geen Pluimguh? Die kies je bij Stalmeester Veertje in de Pluimstal van Honingtak. Ik wacht wel. Ik ben geduldig. En ik heb thee.")],
  "Op je Pluimguh langs de vier palen van de oefenbaan.",
  [("npc", "Wat een rondje! Je Pluimguh liep alsof de wind hem duwde. Of was dat jij? Hihi."),
   ("npc", "Nog één ding. De veerkeuring. Dan weet ik of hij klaar is voor het vasteland.")],
  munten=5000, lv=62, xp=900)
Q("z7_nl_pluim3", "nl_pluimmeester", "Pluimguh-stal: de veerkeuring",
  "De laatste stap: Stalmeester Pluimpaard keurt de veren van je Pluimguh. Goedgekeurd? Dan loopt hij voortaan overal een stuk harder.",
  [D("meld", "z7_nl:keuring", 1, "Klik nog eens op Stalmeester Pluimpaard bij de staldeur: hij keurt je Pluimguh", plek="npc:nl_pluimmeester")],
  [("npc", "De veerkeuring! Elke veer bekijk ik. Elke. Veer. Dat duurt even. Ga maar vast zitten."),
   ("npc", "Klik nog eens op me als je klaar bent. Met je Pluimguh erbij, natuurlijk.")],
  "De veerkeuring bij Pluimpaard.",
  [("npc", "Goedgekeurd! Met een tien. Nou ja, een negen-en-een-veertje."),
   ("npc", "Vanaf nu rent je Pluimguh overal een stuk sneller. Op de eilanden, op het vasteland, overal. Hij heeft de training in zijn veren.")],
  munten=6000, xp=1000)
# (the steps follow each other; the reward goes through z7_doe so a missing mounts slice waits instead of being lost)
QUESTS[-2]["na"] = ["z7_nl_pluim1"]
QUESTS[-1]["na"] = ["z7_nl_pluim2"]
QUESTS[-1]["actie_klaar"] = "z7_doe:nl_pluimguh:training"

OVERIG = {
    Z + "tol.betaal": "Je legt een knabbel in het bakje van Knabbeltol. Hij legt hem er meteen weer uit en geeft hem terug. 'Grapje!'",
    Z + "tol.al": "Knabbeltol zwaait. 'Jij hebt al betaald. Voor altijd. Met een knuffel.'",
    Z + "knuffel.gevonden": "Knuffel gevonden: %s! Hij lag tussen de spullen van de omgevallen kar.",
    Z + "uitkijk": "Vanaf de vervallen toren zie je de roze duinen van het Zijdeland, de rivier, en in het noorden de koperen torens van Vadswatt.",
    Z + "kist": "Tussen het riet ligt een kist met dadels. Hij ruikt zoet. Je tilt hem op. Zwaar, maar te doen.",
    Z + "categorie": "Niemandsland",
    Z + "pluim.geen": "Je hebt nog geen Pluimguh. Die kies je bij Stalmeester Veertje in de Pluimstal van Honingtak (zone 3). Kom daarna terug!",
    Z + "pluim.rijden": "Rij op je Pluimguh langs de palen: lopen telt niet. (Roep hem met X.)",
    Z + "pluim.keuring": "Pluimpaard bekijkt elke veer met een vergrootglas. Hij knikt, telt, fluit, en plakt een roze sticker op het zadel: GOEDGEKEURD.",
    Z + "pluim.wacht": "(De extra snelheid voor je Pluimguh staat klaar. Hij komt zodra de training in het spel zit.)",
}

Q_ = P + "q.z7_nl_"
# real English for the texts of 1.11.6 (the rest of no-man's-land is still Dutch in en_us)
EN = {
    Q_ + "kist.doel.0": "Pick up the chest (right-click): on the sandy bank on the south side, left of the big bridge",
    Q_ + "tol.doel.0": "Pay the toll: click Tolguh Knabbeltol once more, at his cottage by the big bridge",
    Q_ + "dobber.doel.0": "Pick up the red float (right-click): washed ashore on the little beach east of the jetty",
    Q_ + "dobber.aanbod.1": "It must be on the little beach next to the jetty. You can see red from far away.",
    Q_ + "dobber.bezig": "The red float on the little beach next to the jetty.",
    Q_ + "picknick.doel.0": "Pick 3 bunches of flowers (right-click) on the meadow round Dutje's picnic blanket",
    Q_ + "uitkijk.doel.0": "Climb up inside the ruined lookout tower and stand on the top floor",
    Q_ + "pluim1.doel.0": "Pick up 3 white plume feathers (right-click): in and behind the Plumeguh stable",
    Q_ + "pluim3.doel.0": "Click Stable Master Pluimpaard at the stable door once more: he inspects your Plumeguh",
    P + "plek.poi.z7_nl_kist": "on the sandy south bank of De Vadsstroom, left of the big bridge",
}


def _java_ids():
    with open(os.path.join(JAVA, "NlPlekken.java"), encoding="utf-8") as f:
        src = f.read()
    sl = re.findall(r'Map\.entry\("([a-z]+):([a-z_0-9:]+)"', src)
    return ({v for k, v in sl if k == "npc"}, {v for k, v in sl if k == "poi"},
            {v.rpartition(":")[0] for k, v in sl if k == "vondst"}, {v for k, v in sl if k == "knuffel"})


def teksten():
    t = dict(OVERIG)
    npc, poi, vondst, knuf = _java_ids()
    assert set(NPCS) == npc, set(NPCS) ^ npc
    assert set(PLEK_POI) == poi, set(PLEK_POI) ^ poi
    assert set(VONDST_TEKST) == vondst, set(VONDST_TEKST) ^ vondst
    assert set(KNUFFELS) == knuf
    for id, (naam, regels, waar) in NPCS.items():
        t[P + "naam." + id] = naam
        t[P + "plek.npc." + id] = waar
        for i, r in enumerate(regels, 1):
            t[P + f"praat.{id}.{i}"] = r
    for id, x in PLEK_POI.items():
        t[P + "plek.poi." + id] = x
    for id, x in VONDST_TEKST.items():
        t[Z + "vondst." + id] = x
    for id, x in KNUFFELS.items():
        t[Z + "knuffel." + id] = x
    for id, x in UITKIJKEN.items():
        t["vadsrijk.wereld.uitkijk." + id] = x
    for q in QUESTS:
        s = P + "q." + q["id"]
        t[s + ".titel"], t[s + ".tekst"], t[s + ".bezig"] = q["titel"], q["tekst"], q["bezig"]
        for i, d in enumerate(q["doelen"]):
            t[s + f".doel.{i}"] = d["tekst"]
        for i, (_w, x) in enumerate(q["aanbod"]):
            t[s + f".aanbod.{i}"] = x
        for i, (_w, x) in enumerate(q["klaar"]):
            t[s + f".klaar.{i}"] = x
        for npc_, r in q["praat"].items():
            for i, (_w, x) in enumerate(r):
                t[s + f".praat.{npc_}.{i}"] = x
    for k, v in t.items():
        assert "%" not in v.replace("%s", ""), k
    return t


def quests_json():
    npc, poi, vondst, _k = _java_ids()
    uit = []
    for q in QUESTS:
        assert q["id"].startswith("z7_nl_")
        for d in q["doelen"]:
            soort, _, x = d["plek"].partition(":")
            assert soort in ("npc", "poi") and (x in poi if soort == "poi" else x in npc or x.startswith("z7_")), (q["id"], d["plek"])
            if d["doel"].startswith("teller:"):
                assert d["doel"][7:] in vondst
        uit.append(dict(id=q["id"], soort=q["soort"], gever=q["gever"], inleveren=q["inleveren"], lv=q["lv"], na=q["na"],
                        doelen=[dict(soort=d["soort"], doel=d["doel"], n=d["n"], bron=d["bron"], kans=d["kans"], plek=d["plek"]) for d in q["doelen"]],
                        beloning=q["beloning"], aanbod=[w for w, _x in q["aanbod"]], klaar=[w for w, _x in q["klaar"]],
                        praat={n: [w for w, _x in r] for n, r in q["praat"].items()}, actie_aanname="", actie_klaar=q.get("actie_klaar", ""), start_items=[],
                        auto=False))
    return {"_": "generated by tools/features/vadsrijk_nl_leven.py; do not edit", "quests": uit}


def advancements():
    namen = [f"vr_{q['id']}" for q in QUESTS] + ["vr_nl_knuffel"]
    return {f"advancement/quest/{n}.json": {"criteria": {"done": {"trigger": "minecraft:impossible"}}} for n in namen}


def build(h):
    h.w(f"{h.D}/vadsrijk/npc/quests_nl.json", quests_json())
    for pad, obj in advancements().items():
        h.w(f"{h.D}/{pad}", obj)
    for k, nl in teksten().items():
        h.lang(k, EN.get(k, nl), nl)


def _schrijf(pad, obj):
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    with open(pad, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")


_EIGEN = set(NPCS) | {q["id"] for q in QUESTS} | set(PLEK_POI)


def _mijn_sleutel(k):
    if k.startswith(Z):
        return True
    m = re.search(r'\.((?:nl|z7_nl)_[a-z0-9_]+?)(?:\.|$)', k)
    return k.startswith(P) and m is not None and m[1] in _EIGEN


def _direct():
    a = os.path.join("src", "main", "resources")
    d = os.path.join(a, "data", "guhs")
    _schrijf(os.path.join(d, "vadsrijk", "npc", "quests_nl.json"), quests_json())
    for pad, obj in advancements().items():
        _schrijf(os.path.join(d, *pad.split("/")), obj)
    t = teksten()
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(a, "assets", "guhs", "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            data = json.load(f)
        for k in [k for k in data if _mijn_sleutel(k) and k not in t]:
            del data[k]
        for k, v in t.items():
            data[k] = EN.get(k, v) if taal == "en_us" else v
        _schrijf(p, data)
    print(f"vadsrijk_nl_leven: {len(QUESTS)} quests, {len(NPCS)} NPCs, {len(t)} texts")


if __name__ == "__main__":
    _direct()
