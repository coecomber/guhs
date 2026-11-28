"""[zone 7, slice stad] Writes the texts of Z7-STAD (vadsrijk.z7stad.*, plus the two new contraption kinds and the tram cabin) into
nl_nl.json and en_us.json (en_us gets the same Dutch text, like every Vadsrijk text). Idempotent; run from the project root:
    python tools/vadsrijk/zone7/stadtaal7.py
"""
import json
import os

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "..", ".."))
LANG = os.path.join(ROOT, "src", "main", "resources", "assets", "guhs", "lang")
K = "vadsrijk.z7stad."
P = K + "puzzel."
T = K + "tram."

WIJKEN = {
    "ambacht": ("De Ambachtswijk", "De Ambachtswijk gloeit!", "De dakwindrozen draaien weer boven de gieterij"),
    "haven": ("De Havenwijk", "De Havenwijk gloeit!", "De Raderkade en de Vadsschroef draaien weer"),
    "uitvinder": ("De Uitvinderswijk", "De Uitvinderswijk gloeit!", "De Stormvanger en het Hemelorrery zoemen weer"),
    "station": ("De Stationswijk", "De Stationswijk gloeit!", "De zonnebloempanelen gaan open, de buizenpost suist"),
    "platteland": ("Het platteland", "Het platteland gloeit!", "De Windvliegers en de Zonnekroon werken weer"),
}
HALTES = {"station": "het Raderstation", "zuidpoort": "de Zuidpoort", "haven": "de Binnenhaven", "gieterij": "de Messinggieterij",
          "academie": "de Uitvindersacademie", "markt": "het Marktplein"}

TEKST = {
    "entity.guhs.vw_tramcabine": "Tramcabine",
    "vadsrijk.contra.soort.klokspits": "De automatenparade (Klokspits)",
    "vadsrijk.contra.soort.tramring": "De Zweeftram (cabines)",
    # --- quest moments -------------------------------------------------------------------------------------------------------
    K + "brug.titel": "Vadswatt",
    K + "brug.onder": "De stad in stilte",
    K + "brug.chat": "De koperen ophaalbrug ligt. Welkom in Vadswatt, waar iedereen fluistert...",
    K + "ontwaak.titel": "De Centrale ontwaakt!",
    K + "ontwaak.onder": "Vadswatt gloeit weer, ring voor ring",
    K + "licht.chat": "%s gloeit weer! (%s van %s wijken)",
    K + "poortwachter.chat": "De Poortwachter knippert met zijn grote roze ogen. Hij is wakker en kent je nu, vahoeg!",
    K + "poortwachter.groet.0": "De Poortwachter zwaait met zijn lantaarn: 'Njeg, %s! Welkom terug in Vadswatt!'",
    K + "poortwachter.groet.1": "De Poortwachter bromt blij: 'VAHOEG, %s! Pas op het kanaal, het is nat.'",
    K + "poortwachter.groet.2": "De Poortwachter fluistert zo zacht als een reuzenrobot kan: 'Hoi %s... de brug ligt er voor jou.'",
    K + "klok.chat": "Boven de Zuidpoort begint de vadsklok weer te tikken. Elk uur slaat hij, voor jou. DOING!",
    # --- the tram --------------------------------------------------------------------------------------------------------------
    T + "naam": "De Zweeftram",
    T + "stil": "De tramcabines hangen stil aan de kabel. Op een bordje staat: STIL IS SNEL. (getekend: Kanselier Wijsneus). Het Raderstation moet eerst weer draaien.",
    T + "eerste": "Halte %s. De cabines zoemen weer! Stap in voor je eerste rondrit over de daken van Vadswatt, njeg.",
    T + "welkom": "Halte %s. Waar wil je heen, vahoeg?",
    T + "rondrit": "Rondrit over de daken",
    T + "blijf": "Toch maar lopen",
    T + "chat.aan": "Het Raderstation draait weer! De Zweeftram rijdt: klik op de buispostzuil bij het Raderstation voor je eerste rit.",
    T + "chat.rondrit": "Ding ding! De cabine zweeft weg voor een rondje over de daken. Je stapt uit bij %s.",
    T + "chat.rit": "Ding ding! Volgende halte: %s.",
    T + "chat.snelreis": "Je kunt nu met de Zweeftram tussen alle haltes van Vadswatt reizen: klik op de buispostzuil bij een halte.",
    # --- the puzzles -----------------------------------------------------------------------------------------------------------
    P + "stop": "Even weglopen",
    P + "los": "Oplossen",
    P + "opgelost": "Puzzel opgelost!",
    # ambacht
    P + "ambacht.titel": "De laatste klok",
    P + "ambacht.intro": "Gietmeester Klokje fluistert (hardop mag niet): 'Mijn laatste klok, njeg... Kies eerst de goede gietvorm: een klok met oortjes, zoals elke echte guh. Dan de kleppen, en onthoud mijn rijmpje: eerst het VUUR, dan SMELT het goed, dan GIET je het messing waar het moet, en KOEL pas als het gieten is gedaan. Zo gaat de klok weer slaan, vahoeg!'",
    P + "ambacht.weer": "(Deze puzzel heb je al eens opgelost. Nog een keer kan altijd!)",
    P + "ambacht.vorm.vraag": "Welke gietvorm zet je onder de gietpijp?",
    P + "ambacht.vorm.0": "De bekervorm",
    P + "ambacht.vorm.1": "De klokvorm met guh-oortjes",
    P + "ambacht.vorm.2": "De tandwielvorm",
    P + "ambacht.vorm.3": "De theepotvorm",
    P + "ambacht.vorm.goed": "Klik! De klokvorm met de guh-oortjes zit op zijn plek. Nu de kleppen.",
    P + "ambacht.vorm.fout.0": "Een beker? Daar drink je vadsthee uit, daar sla je geen uren mee. Probeer het nog eens.",
    P + "ambacht.vorm.fout.1": "Die past.",
    P + "ambacht.vorm.fout.2": "Een tandwiel tikt wel, maar het slaat niet. Nog eens!",
    P + "ambacht.vorm.fout.3": "Een theepot die fluit is nog geen klok die slaat. Bijna, njeg!",
    P + "ambacht.klep.stand": "Kleppen: %s",
    P + "ambacht.klep.vuur": "Vuurklep",
    P + "ambacht.klep.smelt": "Smeltklep",
    P + "ambacht.klep.giet": "Gietklep",
    P + "ambacht.klep.koel": "Koelklep",
    P + "ambacht.klep.fluit": "Aan de stoomfluit trekken",
    P + "ambacht.klep.fluittoon": "TUUUUT! Iedereen in de gieterij kijkt geschrokken om (stil is snel, zegt het bordje). Maar een klok giet je er niet mee.",
    P + "ambacht.klep.goed.0": "WOEF! Het vuur in de oven laait roze op.",
    P + "ambacht.klep.goed.1": "Het messing smelt en borrelt als vadssoep.",
    P + "ambacht.klep.goed.2": "Sssssss... het gloeiende messing loopt in de klokvorm.",
    P + "ambacht.klep.fout": "PSSSJT! Te vroeg, njeg! Alle kleppen springen weer dicht. (Vuur, smelt, giet, koel.)",
    P + "ambacht.klaar": "De koelklep sist, de vorm gaat open... en daar hangt hij: een glimmende messing klok met guh-oortjes! DOING! Het eerste echte geluid in de gieterij in weken, vahoeg!",
    # haven
    P + "haven.titel": "Ronkie in de sluis",
    P + "haven.intro": "Raderboot Ronkie zit vast in de sluiskolk en toetert heel zachtjes (hardop mag niet). Hij moet omlaag de binnenhaven in, en daarna moet de sluis weer vol voor de volgende boot. Een sluisdeur gaat alleen open als het water aan beide kanten even hoog staat, en nooit twee deuren tegelijk!",
    P + "haven.weer": "(Deze puzzel heb je al eens opgelost. Ronkie vindt het niet erg om nog een keer geschut te worden.)",
    P + "haven.stand": "Bovenschuif: %s · Onderschuif: %s · Bovendeur: %s · Onderdeur: %s · Water in de kolk: %s · Ronkie: %s",
    P + "haven.open": "open",
    P + "haven.dicht": "dicht",
    P + "haven.deur_open": "open",
    P + "haven.deur_dicht": "dicht",
    P + "haven.peil.0": "laag (zo laag als de binnenhaven)",
    P + "haven.peil.1": "half (het water stroomt erdoorheen)",
    P + "haven.peil.2": "hoog (zo hoog als het kanaal)",
    P + "haven.ronkie.0": "in de sluiskolk",
    P + "haven.ronkie.1": "veilig in de binnenhaven",
    P + "haven.optie.boven_open": "Bovenschuif open",
    P + "haven.optie.boven_dicht": "Bovenschuif dicht",
    P + "haven.optie.onder_open": "Onderschuif open",
    P + "haven.optie.onder_dicht": "Onderschuif dicht",
    P + "haven.optie.bovendeur_open": "Bovendeur open",
    P + "haven.optie.bovendeur_dicht": "Bovendeur dicht",
    P + "haven.optie.onderdeur_open": "Onderdeur open",
    P + "haven.optie.onderdeur_dicht": "Onderdeur dicht",
    P + "haven.optie.vooruit": "Ronkie: volle kracht vooruit!",
    P + "haven.peil.stijgt": "Klots klots, het water in de kolk stijgt.",
    P + "haven.peil.zakt": "Gorgel gorgel, het water in de kolk zakt.",
    P + "haven.peil.blijft": "Het water blijft staan waar het staat.",
    P + "haven.deur.dicht": "De sluisdeur zwaait dicht. KLONK!",
    P + "haven.deur.twee": "Nooit twee deuren tegelijk, njeg! Dan loopt het hele kanaal leeg in de haven.",
    P + "haven.deur.druk": "De deur kreunt, maar het water drukt hem dicht. Eerst het water aan beide kanten gelijk maken!",
    P + "haven.deur.open": "De sluisdeur zwaait open. Het water staat mooi gelijk.",
    P + "haven.ronkie.weg": "TOET TOET! Ronkie puft blij de binnenhaven in. Nu de sluis nog weer vol voor de volgende boot!",
    P + "haven.ronkie.verkeerd": "Ronkie wil niet terug het kanaal op, hij moet juist naar de binnenhaven!",
    P + "haven.ronkie.toet": "Ronkie toetert boos tegen een dichte deur. Toet.",
    P + "haven.bijna": "Ronkie is eruit en de deuren zijn dicht. Laat de kolk nu weer vollopen (hoog water).",
    P + "haven.klaar": "De kolk is weer vol, de deuren zijn dicht. Ronkie toetert drie keer vanuit de haven en de kranen beginnen te piepen. De Havenwijk leeft weer!",
    # uitvinder
    P + "uitvinder.titel": "Het spoelenpad",
    P + "uitvinder.intro": "Professor Piepklep piept: 'De vonk moet van de Teslatoren naar de Academie, van spoel naar spoel! Regel van het lab: de vonk springt alleen naar een spoel met dezelfde KLEUR of hetzelfde GETAL als de spoel waar hij nu zit. En spring NOOIT in een spoel met een vonkwezen erin, die eten vonken op!'",
    P + "uitvinder.weer": "(Deze puzzel heb je al eens opgelost. Piepklep wil het graag nog eens zien!)",
    P + "uitvinder.stand": "De vonk zit nu in %s. Sprong %s van %s: waar springt hij heen?",
    P + "uitvinder.kleur.0": "de roze spoel %s",
    P + "uitvinder.kleur.1": "de blauwe spoel %s",
    P + "uitvinder.kleur.2": "de groene spoel %s",
    P + "uitvinder.kleur.3": "de gele spoel %s",
    P + "uitvinder.spoel.0.0": "Blauwe spoel 3",
    P + "uitvinder.spoel.0.1": "Groene spoel 5",
    P + "uitvinder.spoel.0.2": "Gele spoel 1",
    P + "uitvinder.spoel.1.0": "Roze spoel 2",
    P + "uitvinder.spoel.1.1": "Blauwe spoel 6 (er zoemt een vonkwezen in)",
    P + "uitvinder.spoel.1.2": "Gele spoel 3",
    P + "uitvinder.spoel.2.0": "Groene spoel 4",
    P + "uitvinder.spoel.2.1": "Gele spoel 4",
    P + "uitvinder.spoel.2.2": "Roze spoel 1",
    P + "uitvinder.spoel.3.0": "Groene spoel 4",
    P + "uitvinder.spoel.3.1": "Blauwe spoel 2",
    P + "uitvinder.spoel.3.2": "Gele spoel 7 (er zoemt een vonkwezen in)",
    P + "uitvinder.spoel.4.0": "Blauwe spoel 5",
    P + "uitvinder.spoel.4.1": "Groene spoel 2 (er zoemt een vonkwezen in)",
    P + "uitvinder.spoel.4.2": "De roze Academiespoel 4",
    P + "uitvinder.vonkwezen": "HAP! Een vonkwezen slokt de vonk op en giechelt. De vonk begint weer bij de Teslatoren.",
    P + "uitvinder.dooft": "Pfff... die spoel heeft geen kleur en geen getal gemeen. De vonk dooft en begint weer bij de Teslatoren.",
    P + "uitvinder.sprong": "ZAP! De vonk springt over. Bzzzt!",
    P + "uitvinder.klaar": "ZAP ZAP ZAAAP! De vonk bereikt de Academiespoel. Overal in de proeftuin knettert het roze. Professor Piepklep piept zo hard dat zijn verbrande snor ervan krult!",
    # station
    P + "station.titel": "De wissels",
    P + "station.intro": "De Laatste Buispost: drie brieven moeten weg, maar de wissels staan verkeerd. Wissel 1: links naar wissel 2, rechts naar wissel 3. Wissel 2: links naar het Stadhuis, rechts naar de Koekjesbakkerij. Wissel 3: links naar de Academie, rechts naar... de grauwe bak van de Wijstoren. Oei.",
    P + "station.weer": "(Deze puzzel heb je al eens opgelost. Er is altijd meer post, njeg.)",
    P + "station.stand": "Brief %2$s van %3$s: %1$s · Wissel 1: %4$s · Wissel 2: %5$s · Wissel 3: %6$s",
    P + "station.brief.0": "voor Burgemeester Hoogehoed (Stadhuis)",
    P + "station.brief.1": "voor bakker Kruimelwiel (Koekjesbakkerij)",
    P + "station.brief.2": "voor Professor Piepklep (Academie)",
    P + "station.links": "links",
    P + "station.rechts": "rechts",
    P + "station.optie.w1": "Wissel 1 omzetten",
    P + "station.optie.w2": "Wissel 2 omzetten",
    P + "station.optie.w3": "Wissel 3 omzetten",
    P + "station.optie.verstuur": "Versturen! (floep)",
    P + "station.goed": "FLOEP! De capsule schiet weg en komt aan bij %s. Precies goed!",
    P + "station.fout": "FLOEP! De capsule komt aan bij %s. Verkeerd adres! Hij suist weer terug.",
    P + "station.grauw": "FLOEP! De capsule verdwijnt richting %s en komt grauw en stil terug. Brrr. Nog eens!",
    P + "station.adres.stadhuis": "het Stadhuis",
    P + "station.adres.bakkerij": "de Koekjesbakkerij",
    P + "station.adres.academie": "de Academie",
    P + "station.adres.wijstoren": "de Wijstoren",
    P + "station.klaar": "Alle drie de brieven zijn bezorgd! In de glazen buizen boven je hoofd suizen de capsules weer roze gloeiend door de stad.",
    # platteland
    P + "platteland.titel": "Draden over de masten",
    P + "platteland.intro": "Boer Bougie: 'Drie draden, drie masten, njeg. De windvlieger trekt altijd naar het noorden. De draad van de Guhrad-schuur is te kort, die haalt alleen de zuidmast. En de molen staat midden op het erf. Daarna aanzetten van zacht naar sterk: eerst wat een briesje maakt, dan wat de wind maakt, en als laatste wat de radguhs met hun pootjes maken!'",
    P + "platteland.weer": "(Deze puzzel heb je al eens opgelost. Boer Bougie vindt het gezellig als je nog eens helpt.)",
    P + "platteland.mast.vraag": "Welke draad hang je over %s?",
    P + "platteland.mast.0": "de noordmast",
    P + "platteland.mast.1": "de middenmast",
    P + "platteland.mast.2": "de zuidmast",
    P + "platteland.draad.windvlieger": "De draad van de windvlieger",
    P + "platteland.draad.molen": "De draad van de molen",
    P + "platteland.draad.schuur": "De draad van de Guhrad-schuur",
    P + "platteland.mast.goed": "Klik! De draad hangt strak over de mast.",
    P + "platteland.mast.klaar": "Alle drie de draden hangen goed. Nu de schakelaars, van zacht naar sterk.",
    P + "platteland.mast.fout.0": "De windvlieger trekt die draad meteen weer naar het noorden. Zoeff!",
    P + "platteland.mast.fout.1": "De molendraad hangt scheef: de molen staat midden op het erf.",
    P + "platteland.mast.fout.2": "Te kort! De draad van de Guhrad-schuur haalt die mast niet.",
    P + "platteland.aan.vraag": "Schakelaars aan: %s van %s. Welke zet je nu aan?",
    P + "platteland.schakel.windvlieger": "Schakelaar van de windvlieger",
    P + "platteland.schakel.molen": "Schakelaar van de molen",
    P + "platteland.schakel.schuur": "Schakelaar van de Guhrad-schuur",
    P + "platteland.aan.goed": "Zoemmm... de draad begint zachtjes roze te gloeien.",
    P + "platteland.aan.fout": "KNETTER! Te sterk te vroeg, alle schakelaars springen weer uit. Van zacht naar sterk!",
    P + "platteland.klaar": "Alle drie de draden gloeien roze en de hoogspanning zoemt naar de stad. Boer Bougie gooit zijn pet in de lucht: 'Het land draait weer, vahoeg!'",
    # --- dev commands ----------------------------------------------------------------------------------------------------------
    K + "cmd.licht": "Z7 stad: licht %s.",
    K + "cmd.puzzel.los": "Z7 stad: puzzel %s opgelost.",
    K + "cmd.tram": "Z7 stad: de Zweeftram rijdt voor jou.",
    K + "cmd.brug": "Z7 stad: de ophaalbrug-scene speelt.",
    K + "cmd.poortwachter": "Z7 stad: de Poortwachter is wakker voor jou.",
    K + "cmd.klok": "Z7 stad: de vadsklok loopt voor jou.",
    K + "cmd.parade": "Z7 stad: de automatenparade loopt nu.",
    K + "cmd.plekken": "Z7 stad: %s puzzelkastjes en tramzuilen staan.",
    K + "cmd.status": "Z7 stad: %s",
    K + "cmd.reset": "Z7 stad: alles weer stil voor jou.",
    K + "cmd.onbekend": "Z7 stad: onbekende halte %s.",
}
for w, (naam, titel, onder) in WIJKEN.items():
    TEKST[K + "wijk." + w] = naam
    TEKST[K + "licht." + w + ".titel"] = titel
    TEKST[K + "licht." + w + ".onder"] = onder
for h, naam in HALTES.items():
    TEKST[T + "halte." + h] = naam
    TEKST[T + "naar." + h] = "Naar " + naam


def schrijf(pad):
    with open(pad, encoding="utf-8") as f:
        d = json.load(f)
    n = 0
    for k, v in TEKST.items():
        if d.get(k) != v:
            d[k] = v
            n += 1
    with open(pad, "w", encoding="utf-8", newline="\n") as f:
        json.dump(d, f, ensure_ascii=False, indent=2)
        f.write("\n")
    print(os.path.basename(pad), n, "changed,", len(TEKST), "keys")


if __name__ == "__main__":
    for taal in ("nl_nl.json", "en_us.json"):
        schrijf(os.path.join(LANG, taal))
