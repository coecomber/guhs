"""
1.12 Het Piep Paradijs, slice leven (116-piep-leven): the residents, their dialogue and the little quests (design: VASTELAND_REVAMP
"Piep Paradijs"). Java: feature/vadsrijk/piep/leven (PpLevenPlekken, PpNpcs, PpHaken, PpKoortje, PpBoek, PpRegistry).

  - NPCs "pp_*": mice (Oma Piep, Burgemuis Kaasje, ...), Blubs with their choir, guhs and the babies of the Kraamkamer;
  - quests "pp_*": small ones only (no main line, no level, no fights), the Kraamkamer ones and a two-step line per new creature.
    They never belong to a numbered zone (ZoneBoeken.paradijs): only zone 6's xp brake. XP total: see xp_totaal() (asserted < 25 000);
  - texts: vadsrijk.npc.* for the NPCs/quests, vadsrijk.pp_leven.* for the rest. en_us gets the same Dutch;
  - models: pp_npc_muis (the muisje with accessory bones), pp_npc_blub (the Blub without its breed bones) + textures per fur colour,
    the two head accessories of the Kledingkast, the map's little picture of the basin.
Writes data/guhs/vadsrijk/npc/quests_pp.json (Quests.BESTAND_PP).

Standalone (from the project root): PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_pp_leven.py
"""
import json
import math
import os
import random
import re

try:
    from PIL import Image, ImageDraw, ImageFilter
except ImportError:  # pragma: no cover
    Image = None

P = "vadsrijk.npc."
Z = "vadsrijk.pp_leven."
JAVA = os.path.join("src", "main", "java", "nl", "juiced", "guhs", "feature", "vadsrijk", "piep", "leven")
A = os.path.join("src", "main", "resources", "assets", "guhs")
XP_MAX = 25000

_PP = " in het Piep Paradijs"
_PLEIN = "op het Muisjesplein (west)" + _PP
_RAAD = "bij het Piep-raadhuisje, aan de noordkant van het Muisjesplein" + _PP
_MOLEN = "bij de Muisjesmolen aan de Paradijsbeek, bij het Muisjesplein" + _PP
_MARKT = "op het kaasmarktje van het Muisjesplein" + _PP
_THEE = "in het Theewijkje (noordwest), bij de lange theetafel" + _PP
_HOL = "bij de wortelholletjes op de Muisjesheuvels (zuidwest)" + _PP
_KRAAM = "bij de Kraamkamer, ten zuiden van het meertje" + _PP
_WENS = "bij de Wensboom op het eilandje midden in het meertje" + _PP
_OEVER = "aan de Blub-oever, aan de oostkant van het meertje" + _PP
_PIER = "op de vlonder bij het lelie-eilandje, aan de oostkant van het meertje" + _PP
_ZANG = "in de Zangkom, achter de Blub-oever (oost)" + _PP
_BAD = "bij het bubbelbadhuis aan het Bubbelstrandje (zuidoost)" + _PP
_VAK = "in het vakantiehoekje met de hangmatten (zuidoost)" + _PP
_BOOM = "in de bloesemboomgaard (noordoost)" + _PP
_PAD = "in het paddenstoelenbosje (noord)" + _PP
_VELD = "bij de bloemenvelden (zuid)" + _PP
_WEI = "op de Wolkenweide (zuidoost, achter het vakantiehoekje)" + _PP
_POORT = "waar de westtunnel het Piep Paradijs in komt"
_ROTS = "bij de Plonsjesrots, het kleine rotsje in het zuidwesten van het meertje" + _PP

# id: (naam, drie praatjes, waar)
NPCS = {
    "pp_oma_piep": ("Oma Piep", [
        "Kom zitten, vadsje. De thee is warm en de koekjes zijn zacht. Net als jij, zo te zien.",
        "Ik was hier het allereerste muisje. Nou ja, het tweede. Het eerste muisje was mijn zus. Maar die sliep.",
        "Weet je wat het geheim is van oud worden? Elke dag een dutje. En twee als er kaas is."], _THEE),
    "pp_kaasje": ("Burgemuis Kaasje", [
        "Welkom in het Piep Paradijs! Sst... lief zijn voor de muisjes. Dat is onze enige wet. We hebben er nog een over kaas, maar die snapt niemand.",
        "Als burgemuis knip ik linten door. Vandaag al drie. Er was niets te openen, maar knippen is gewoon leuk.",
        "Vahoeg! Pardon. Zo begroeten wij hoog bezoek. Jij bent hoog. Ik kom tot je knie."], _RAAD + ", op de stoep"),
    "pp_poortmuis": ("Poortmuisje Sst", [
        "Sst... Je hebt het gevonden! Niet doorvertellen, hoor. Nou ja, aan lieve vadsjes mag wel.",
        "Ik bewaak de tunnel. Mijn wapen is een heel streng vingertje. Kijk: sst.",
        "Er is hier nog nooit iemand boos binnengekomen. Tegen de tijd dat ze door de waterval zijn, zijn ze nat en moeten ze lachen."], _POORT),
    "pp_molenaar": ("Molenmuis Wiekje", [
        "Het rad draait, de kaas rijpt, en ik kijk ernaar. Dat is een heel beroep, piep.",
        "De beek doet al het werk. Ik heb hem vorig jaar een bedankkaartje gestuurd. Hij nam het mee.",
        "Ruik je dat? Dat is geluk. Of de gatenkaas van dinsdag."], _MOLEN),
    "pp_kaasboer": ("Kaasmuis Gaatje", [
        "Kaasjes! Verse kaasjes! Wel klein, hoor. We zijn muisjes.",
        "De gaatjes zijn gratis. Je betaalt alleen voor wat eromheen zit.",
        "Mijn opa at ooit een kaas zo groot als een guh. Hij woonde er daarna in. Vads geluk."], _MARKT),
    "pp_theemuis": ("Theemuisje Kamille", [
        "Eén schepje suiker of twee? Of wil je alleen suiker? Dat mag hier ook.",
        "Ik woon in een theepot. Als het regent, wordt het spannend.",
        "Pas op de kopjes, piep! Er slaapt altijd wel iemand in."], _THEE),
    "pp_wortelmuis": ("Wortelmuis Graafje", [
        "Ik heb zelf gegraven. Drie kamers, een voorraadhol en een gang die nergens heen gaat. Die laatste is mijn lievelings.",
        "Iedereen woont hier onder een boom. Als de boom zucht, slapen we allemaal beter.",
        "Njeg? Dat hoor ik door de muur. Mijn buurman is een guh met een heel klein deurtje."], _HOL),
    "pp_paddenmuis": ("Stipje Paddenstoel", [
        "Rood met witte stipjes. Net als mijn behang. En mijn soep.",
        "'s Avonds waaien er bellen door het bosje. Iemand blaast ze. Iemand met een heel klein neusje.",
        "Als je stil bent, hoor je de paddenstoelen groeien. Ze doen: pof."], _PAD),
    "pp_lampenmuis": ("Lampenmuisje Glim", [
        "Ik steek elke avond de lampjes aan bij de Wensboom. Dan komen de glimfeetjes kijken of ik het goed doe.",
        "Hang maar een wens in de boom. Het lintje mag je zelf kiezen. Roze doet het het snelst.",
        "Overdag slaap ik. Dus eigenlijk slaap ik nu. Piep. Zzz."], _WENS),
    "pp_babymuis": ("Piepje", ["Piep!", "Piep piep? Piep.", "...piep. (Het geeuwt.)"], _KRAAM + ", op de speelweide"),
    "pp_zangmeester": ("Zangmeester Bubbelbas", [
        "Blub! Do, re, mi, blub, sol. De fa is er vandaag niet. O jawel, daar zit hij.",
        "Vroeger zongen we alleen onder water. Mooi, maar niemand verstond de tekst. Blub blub blub, dat wel.",
        "Een koor is als een bad, vadsje: hoe meer, hoe schuimiger."], _ZANG + ", op het schelppodium"),
    "pp_koor_do": ("Do", ["Do!", "Dooooo. Blub.", "(Do kijkt trots. Do is de eerste noot.)"], _ZANG),
    "pp_koor_re": ("Re", ["Re!", "Reeee, blub!", "(Re zwaait naar Do. Ze zijn buren.)"], _ZANG),
    "pp_koor_mi": ("Mi", ["Mi!", "Miiii. Dat ben ik.", "(Mi zit precies in het midden en weet dat.)"], _ZANG),
    "pp_koor_fa": ("Fa", ["Fa!", "Faaaa. Sorry, ik was er net even niet.", "(Fa kijkt om zich heen. Was hij te laat?)"], _ZANG),
    "pp_koor_sol": ("Sol", ["Sol!", "Sooool! Blub!", "(Sol is de hoogste. Sol zit op een kussentje.)"], _ZANG),
    "pp_badmeester": ("Badmeester Schuimbaard", [
        "Het water is precies goed. Dat is het altijd. Ik voel elke ochtend met mijn buik.",
        "Niet rennen bij het bad. Wel glijden, dat telt als dansen.",
        "Mijn baard is van schuim. Elke avond spoelt hij weg, elke ochtend groeit hij weer aan. Vads, toch?"], _BAD),
    "pp_visblub": ("Plopje", [
        "Ik vis niet om te vangen. Ik vis om te praten. Vissen luisteren zo goed.",
        "Soms komt er een heel lange hals boven het water uit. Dan zwaai ik. Dan duikt hij. Blub.",
        "In het meertje drijven vijf huisjes van waterlelies. In een ervan ligt mijn andere sok."], _PIER),
    "pp_kraamzuster": ("Zuster Wiegje", [
        "Sst, de kleintjes slapen. Behalve die drie. Die slapen nooit, piep.",
        "Een babyguhtje heeft drie dingen nodig: melk, een knuffel en nog een knuffel.",
        "Elke guh in het Vadsrijk is ooit klein geweest. Zelfs Vahoegnir. Die paste in een emmer."], _KRAAM),
    "pp_babyguh": ("Njegje", ["Njeg.", "Njeg? Njeeeg!", "(Njegje kijkt naar je oor. Zijn eigen oor. Weer jouw oor.)"], _KRAAM + ", op de speelweide"),
    "pp_babyguh2": ("Vadsebolletje", ["Vads!", "Vahoe... vahoe... (Het lukt nog niet helemaal.)", "Njeg! (Vadsebolletje rent een rondje en valt om.)"],
                    _KRAAM + ", op de speelweide"),
    "pp_fruitguh": ("Fruitguh Appelwang", [
        "Een appeltje per dag. Of zes. Wie telt er nou appeltjes?",
        "De bloesem valt hier het hele jaar. En toch is er altijd fruit. Ik vraag niks, ik pluk gewoon.",
        "Vads fruit, vahoeg fruit, njeg fruit. Njeg fruit is een beetje zuur."], _BOOM),
    "pp_imker": ("Bijtjesguh Zoemer", [
        "De bloesembijtjes steken niet. Ze leunen alleen even tegen je aan.",
        "Zoem is bijentaal voor hallo. En voor bloem. En voor opzij.",
        "Elke korf heeft een naamplaatje. Deze heet Korf. Die andere ook."], _BOOM + ", bij de bijenkorven"),
    "pp_bloemenguh": ("Bloemenguh Madelief", [
        "Roze, wit, blauw, geel, lila, oranje. En dan opnieuw. Zo groeien ze, netjes in de rij.",
        "Soms zijn er opeens bloemen waar ik niets geplant heb. Dan is er iemand langsgelopen. Iemand met een hoorntje.",
        "Ik praat tegen de bloemen. Ze zeggen niks terug, maar wel op een lieve manier."], _VELD),
    "pp_vakantieguh": ("Vakantieguh Slofje", [
        "Ik ben hier voor een weekje. Dat was in de winter. Welk jaar is het?",
        "Een hangmat is een knuffel met touwtjes. Probeer maar.",
        "Mijn hele familie denkt dat ik aan het werk ben. Sst... lief zijn."], _VAK),
    "pp_herder": ("Wolkenherder Dommel", [
        "Een schaapje, twee schaapjes, drie sch... zzz... o. Opnieuw.",
        "Wolkenschaapjes lopen niet weg. Ze waaien weg. Dan fluit ik naar de wind.",
        "Aai ze tegen de haren in en het gaat zachtjes sneeuwen. Echt. Nou ja, pluizen."], _WEI),
}

# the guh with the spyglass, OUTSIDE in front of the hidden entrance (PpKijker): his lines in turn (the first is the owner's own), and the
# ones for who found the Paradijs. Never on the site: his spot would give it away.
KIJKER = ("Speurguh Vergeetje", [
    "Volgens de legendes van mijzelf, die er vorige week nog was maar het alweer vergeten is, zou ergens hier de ingang moeten zijn van het "
    "Pieppiep Paradijs... Maar het is zo goed verstopt!",
    "Ik heb overal gekeken. Links. Rechts. Nog een keer links. Onder die steen daar. Onder mezelf. Niks, njeg.",
    "Mooie waterval hè? Vads mooi. Ik kijk er elke dag een uurtje naar. Daarna ga ik weer verder met zoeken.",
    "Hoor je dat? Iets piepte! O nee, dat was mijn verrekijker. Of mijn knie. Vahoeg, wat spannend!",
    "Vorige week had ik nog een kaart, met een heel groot kruis erop. Daar heb ik een vliegertje van gevouwen. Hij vloog vads goed. Weg, ook.",
    "Iemand heeft hier stapstenen neergelegd. Heel netjes achter elkaar. Waar ze heen gaan? Tja, dat staat er niet bij, njeg."],
    ["Wat? Je bent er GEWEEST?! Waar dan?!... Ah, weer vergeten, njeg.",
     "Wacht, jij ruikt naar thee en kaas. Was jij in het Paradijs?! Wijs eens! ... Sorry, ik keek net even de andere kant op. Vahoeg."],
    "ergens langs het water ten oosten van de grote brug")

# every poi a quest (or a moment) uses: where it is
PLEK_POI = {
    "pp_ingang": "door de verborgen westtunnel in de bergring (achter het watergordijn, ten oosten van De Vadsstroom), het Piep Paradijs in",
    "pp_wensboom": _WENS, "pp_kaasfontein": "bij het kaasfonteintje " + _PLEIN, "pp_molen": _MOLEN, "pp_muisjesplein": _PLEIN, "pp_theewijkje": _THEE,
    "pp_wortelholletjes": _HOL, "pp_bloemenvelden": _VELD, "pp_paddenstoelen": _PAD, "pp_plonsjesrots": _ROTS, "pp_blub_oever": _OEVER,
    "pp_zangkom": _ZANG, "pp_boomgaard": _BOOM, "pp_wolkenweide": _WEI, "pp_kraamkamer": _KRAAM,
    "pp_deurtje_1": _HOL + ", bij het westelijke deurtje", "pp_deurtje_2": _HOL + ", bij het zuidelijke deurtje",
    "pp_deurtje_3": _HOL + ", bij het noordoostelijke deurtje",
    "pp_wiegje": _KRAAM + ", binnen bij de wiegjes", "pp_bubbelei": _KRAAM + ", op de speelweide bij het bubbeleitje",
    "pp_bad": "in het warme water van het bubbelbadhuis (zuidoost)" + _PP, "pp_hangmat": "in een hangmat in het vakantiehoekje (zuidoost)" + _PP,
    "pp_bellendraaknest": "ergens achter in het paddenstoelenbosje" + _PP,
}

VONDST_TEKST = {
    "pp_herinnering": "Een herinnering van Oma Piep! (%s/%s)",
    "pp_spaken": "Een houten spaak van het molenrad! (%s/%s)",
    "pp_kopjes": "Een weggerold theekopje! (%s/%s)",
    "pp_bloemspoor": "Een hoefje van bloemetjes! Hier liep een eenhoorntje. (%s/%s)",
    "pp_lampjes": "Dit lampje brandt weer! (%s/%s)",
}
HERINNERING = {
    "herinnering_1": "Een oud lintje in de Wensboom: 'Ik wens dat iedereen die moe is, hier mag slapen. Piep.'",
    "herinnering_2": "Een dichtgegroeid holletje. Binnen staat een stoeltje, zo klein als een knoop. Hier woonde het eerste muisje.",
    "herinnering_3": "Een steen in het plein, met een pootafdruk: 'Hier werd niet gevochten. Hier werd thee gedronken.'",
}
MOMENTEN = {
    "wensboom": "De linten ritselen. Als je heel stil bent, hoor je honderd kleine wensen fluisteren. De meeste gaan over kaas.",
    "deurtje_1": "Op het deurtje staat: 'Familie Knaagtand. Graag zachtjes kloppen, wij dutten.'",
    "deurtje_2": "Op het deurtje staat: 'Hier woont een guh. Ja, echt. Duwen.'",
    "deurtje_3": "Op het deurtje staat niks. Maar er komt een heerlijke koekjeslucht onderdoor.",
    "plonsjesrots": "Er kringelen belletjes omhoog. Even zie je een lange, mintgroene hals. Plons. Weg is hij. Maar hij keek wel lief.",
    "bellendraaknest": "Een berg kaasknabbels met een kuiltje erin. In het kuiltje ligt iets kleins te snurken. Bij elke snurk komt er een bel uit zijn neus.",
    "kaasfontein": "Het fonteintje borrelt warm en geel. Een muisje doopt er een koekje in en kijkt heel gelukkig.",
}
# the quarters, blankets and secrets of the book
PLEKKEN = {
    "pp_muisjesplein": "Het Muisjesplein", "pp_raadhuisje": "Het Piep-raadhuisje", "pp_molen": "De Muisjesmolen", "pp_kaasmarkt": "Het kaasmarktje",
    "pp_theewijkje": "Het Theewijkje", "pp_wortelholletjes": "De wortelholletjes", "pp_kraamkamer": "De Kraamkamer", "pp_wensboom": "De Wensboom",
    "pp_plonsjesrots": "De Plonsjesrots", "pp_blub_oever": "De Blub-oever", "pp_zangkom": "De Zangkom", "pp_badhuis": "Het bubbelbadhuis",
    "pp_vakantiehoekje": "Het vakantiehoekje", "pp_boomgaard": "De bloesemboomgaard", "pp_paddenstoelen": "Het paddenstoelenbosje",
    "pp_bloemenvelden": "De bloemenvelden", "pp_wolkenweide": "De Wolkenweide",
    "pp_picknick_1": "Kleedje bij de westtunnel", "pp_picknick_2": "Kleedje op het Muisjesplein", "pp_picknick_3": "Kleedje onder de Wensboom",
    "pp_picknick_4": "Kleedje in het Theewijkje", "pp_picknick_5": "Kleedje onder de bloesem", "pp_picknick_6": "Kleedje op het Bubbelstrandje",
    "pp_picknick_7": "Kleedje bij de zuidtunnel", "pp_picknick_8": "Kleedje op de heuveltop",
    "pp_sluierval_grotje": "Het grotje achter De Sluierval", "pp_bellendraaknest": "Het nest van het Bellendraakje", "pp_theetuin": "De geheime theetuin",
}
GEHEIM_TEKST = {
    "pp_sluierval_grotje": "Achter de Sluierval is het droog en stil. Op een richeltje staan vier paar natte slofjes. Iemand komt hier vaker.",
    "pp_bellendraaknest": "Op een berg kaasknabbels slaapt een Bellendraakje. Elke ademhaling een bel. Sst... lief zijn.",
    "pp_theetuin": "Achter de heg staat een tafeltje voor twee. De thee is nog warm. Er ligt een briefje: 'Voor wie ons vindt. Melk staat links. Piep.'",
}

QUESTS = []


def D(soort, doel, n, tekst, plek, bron="", kans=0.0):
    return dict(soort=soort, doel=doel, n=n, tekst=tekst, bron=bron, kans=kans, plek=plek)


def Q(id, gever, titel, tekst, doelen, aanbod, bezig, klaar, xp, munten, praat=None, na=(), actie_aanname="", actie_klaar="", inleveren=None):
    def r(l):
        return [x if isinstance(x, tuple) else ("npc", x) for x in l]
    QUESTS.append(dict(id=id, soort="zij", gever=gever, titel=titel, tekst=tekst, doelen=doelen, aanbod=r(aanbod), bezig=bezig, klaar=r(klaar),
                       beloning=dict(xp=xp, munten=munten, items=[], wapen=False, loot=""), lv=1, na=list(na), inleveren=inleveren or gever,
                       praat={n: r(l) for n, l in (praat or {}).items()}, actie_aanname=actie_aanname, actie_klaar=actie_klaar))


# ===== de kleine questjes ==================================================================================================
Q("pp_welkom", "pp_kaasje", "Sst... welkom!",
  "Burgemuis Kaasje heet je welkom in het Piep Paradijs. Elke nieuwe bezoeker zegt even dag tegen Oma Piep en wenst iets bij de Wensboom.",
  [D("praat", "pp_oma_piep", 1, "Zeg dag tegen Oma Piep in het Theewijkje", "npc:pp_oma_piep"),
   D("gebied", "poi:pp_wensboom", 1, "Doe een wens: ga vlak bij de Wensboom staan, op het eilandje in het meertje", "poi:pp_wensboom")],
  ["Een bezoeker! Een echte, grote, zachte bezoeker! Welkom, welkom, piep!",
   "Er is hier maar één regel: sst... lief zijn voor de muisjes. Wij zijn klein, maar ons hart is een hele kaas groot.",
   "Zeg je even dag tegen Oma Piep? En doe daarna een wens bij de Wensboom. Zo doet iedereen dat hier."],
  "Even dag zeggen tegen Oma Piep, en een wens doen bij de Wensboom.",
  ["En? Wat heb je gewenst? Nee! Niet zeggen! Dan komt het niet uit. Was het kaas? Niet zeggen!",
   "Dan ben je nu officieel op bezoek. Ik heb er een lint voor doorgeknipt. Vahoeg!"],
  350, 3000,
  praat={"pp_oma_piep": ["Ach, kijk nou toch. Wat een vads gezichtje. Kom jij ook uitrusten, lieverd?",
                         "Hier hoef je niks te vechten en niks te winnen. Je hoeft alleen maar even te zijn."]})
Q("pp_oma", "pp_oma_piep", "Het verhaal van Oma Piep",
  "Lang geleden stichtte Oma Piep hier een toevluchtsoord, verstopt voor de Mika's. Op drie plekken liggen nog herinneringen aan die tijd.",
  [D("geheim", "teller:pp_herinnering", 3, "Bekijk 3 gouden herinneringen (rechtsklik): onder de Wensboom, op de Muisjesheuvels en achter een kaaskraam op het Muisjesplein",
     "poi:pp_wensboom")],
  ["Zal ik je vertellen hoe het begon? Heel lang geleden wilden de Mika's alles grauw maken. Alles wat zacht was, was hun te zacht.",
   "Dus liepen we. Muisjes, Blubs, kleine guhs. We volgden het water. Het water kent altijd een lief plekje.",
   "En toen vonden we de kring van bergen. Te hoog voor grauwe laarzen. Precies goed voor kleine pootjes.",
   "Er liggen nog drie herinneringen van toen. Mijn knieën kraken. Wil jij ze voor me gaan bekijken?"],
  "Drie herinneringen, piep. Onder de Wensboom, bij de holletjes op de heuvels en achter een kaaskraam. Het zijn gouden lijstjes.",
  ["Je hebt ze gevonden. En je hebt ze laten liggen. Dat is precies goed.",
   "De Mika's hebben ons nooit gevonden. Weet je waarom? Ze keken altijd omhoog, naar hoe groot ze konden worden.",
   "Wie hier binnen wil, moet bukken. Dat kunnen alleen lieve vadsjes. Neem een koekje, lieverd. Neem er twee."],
  650, 5000)
Q("pp_molen", "pp_molenaar", "De molen kraakt",
  "Het waterrad van de Muisjesmolen mist drie spaken. Een ligt er nog in de molen, de rest is over het plein gerold.",
  [D("geheim", "teller:pp_spaken", 3, "Raap 3 houten spaken op (rechtsklik): in de Muisjesmolen en achter twee kaaskramen op het Muisjesplein", "poi:pp_molen")],
  ["Hoor je dat? Kraak, piep, kraak. De piep ben ik. De kraak is het rad.",
   "Er zijn drie spaken uitgesprongen. Met een rad vol gaten krijg je kaas vol... nou ja, dat wel. Maar toch."],
  "Drie spaken, in de molen en achter de kraampjes.",
  ["Daar zijn ze! Even vastkloppen. Tik, tik, piep.",
   "Het rad zingt weer. Hoor je? Dat is vads mooi."],
  500, 4000)
Q("pp_kaas", "pp_kaasboer", "Kaasjes rondbrengen",
  "Kaasmuis Gaatje heeft drie bestellingen, maar haar karretje is te klein voor de kazen. Of de kazen zijn te groot voor het karretje.",
  [D("praat", "pp_theemuis", 1, "Breng een kruidenkaasje naar Theemuisje Kamille in het Theewijkje", "npc:pp_theemuis"),
   D("praat", "pp_badmeester", 1, "Breng een zeepkaasje (ruikt lekker) naar Badmeester Schuimbaard bij het bubbelbadhuis", "npc:pp_badmeester"),
   D("praat", "pp_vakantieguh", 1, "Breng een hele dikke kaas naar Vakantieguh Slofje in het vakantiehoekje", "npc:pp_vakantieguh")],
  ["Drie bestellingen! Drie! En mijn karretje is zo groot als jouw duim.",
   "Wil jij ze brengen? Kruidenkaas voor Kamille, zeepkaas voor de badmeester, en de allerdikste voor Slofje. Die eet hem in één keer. Vads, hoor."],
  "De kazen moeten naar Kamille, Schuimbaard en Slofje.",
  ["Allemaal bezorgd? En niet eentje aangeknabbeld? Ik zie wel een hapje, maar dat kan ook een gaatje zijn.",
   "Dank je, vadsje. Hier, voor de moeite. Piep!"],
  550, 5000,
  praat={"pp_theemuis": ["O, het kruidenkaasje! Dat gaat op een toastje. En het toastje gaat in mij.", "Dank je wel, piep! Zet maar naast het kopje waar niemand in slaapt."],
         "pp_badmeester": ["Zeepkaas! Niet om te eten, hoor. Nou ja, één hapje. Blub. Nee. Zeep.", "Dank je. Nu ruikt het hele badhuis naar maandagochtend, maar dan lief."],
         "pp_vakantieguh": ["Njeg, is die voor mij? Helemaal? Vahoeg!", "Leg hem maar op mijn buik. Daar blijft hij warm."]})
Q("pp_thee", "pp_theemuis", "Weggerolde kopjes",
  "De theetafel staat scheef. Vier kopjes zijn het Theewijkje uit gerold. Hopelijk sliep er niemand in.",
  [D("geheim", "teller:pp_kopjes", 4, "Raap 4 theekopjes op (rechtsklik): elk voor de deur van een kopjeshuisje in het Theewijkje", "poi:pp_theewijkje")],
  ["De tafel staat scheef sinds de vads van gisteren eraan zat. Lieve vads, hoor. Grote vads.",
   "Vier kopjes zijn weggerold. Tingelingeling, daar gingen ze. Zoek jij mee, piep?"],
  "Vier kopjes, ergens om het Theewijkje heen.",
  ["Vier kopjes! En in eentje zat een slapend muisje. Dat tel ik als bonus.",
   "Nu is er thee voor iedereen. Ook voor jou. Blazen, hij is heet."],
  500, 4000)
Q("pp_wortel", "pp_wortelmuis", "Wie woont waar?",
  "Graafje is de postbode van de Muisjesheuvels, maar hij is vergeten wie achter welk deurtje woont. Kijk eens op de naambordjes.",
  [D("gebied", "poi:pp_deurtje_1", 1, "Lees het naambordje van het westelijke deurtje", "poi:pp_deurtje_1"),
   D("gebied", "poi:pp_deurtje_2", 1, "Lees het naambordje van het zuidelijke deurtje", "poi:pp_deurtje_2"),
   D("gebied", "poi:pp_deurtje_3", 1, "Lees het naambordje van het noordoostelijke deurtje", "poi:pp_deurtje_3")],
  ["Ik heb drie brieven en ik weet niet meer wie waar woont. Elk holletje lijkt op elk holletje. Dat krijg je met holletjes.",
   "Kun jij de naambordjes lezen? Ik ben mijn bril kwijt. Hij lag in een holletje."],
  "Drie deurtjes, drie naambordjes.",
  ["Familie Knaagtand, een guh, en een deurtje met koekjeslucht. Aha! Dat laatste is van mij!",
   "Dus die brief is voor mezelf. 'Beste Graafje, vergeet je bril niet.' Wat attent van me."],
  400, 3000)
Q("pp_vis", "pp_visblub", "Een visje om mee te praten",
  "Plopje praat graag met vissen, maar vandaag zijn ze allemaal aan de andere kant van het meertje. (Tip: je hebt Vissen niveau 48 nodig. Het makkelijkste water ligt bij zijn vlonder.)",
  [D("meld", "pp:gevist", 1, "Vang een vis (rechtsklik op een borrelplek, Vissen 48+): bij de vlonder van Plopje", "npc:pp_visblub")],
  ["Blub. Ze zijn allemaal weg vandaag. De vissen. Ik had net zo'n goed verhaal.",
   "Wil jij er eentje vangen? Alleen om even mee te praten. Daarna mag hij terug. Of mee met jou, als hij dat wil.",
   "Je moet wel een beetje kunnen vissen, hoor, zo rond niveau 48. Onze vissen zijn kieskeurig. Bij een beginner doen ze alsof ze waterplant zijn. Blub."],
  "Bijt er niks? Dan vinden ze je dobber nog te jong. Vissen niveau 48, dan komen ze vanzelf even kijken. Bij mijn vlonder is het het makkelijkst, blub.",
  ["Dag, visje! Heb ik je al verteld van mijn andere sok? Nee?",
   "Hij luistert. Kijk dan, hij luistert echt. Dank je, blub."],
  500, 4000)
Q("pp_fruit", "pp_fruitguh", "Fruit voor de theetafel",
  "Oma Piep wil vruchtentaart. Fruitguh Appelwang kan niet bij de hoogste takken, want hij zit net lekker. (Tip: je hebt Verzamelen niveau 50 nodig.)",
  [D("meld", "pp:fruit", 1, "Pluk Piepkers (rechtsklik op een bessenstruik, Verzamelen 50+) in de bloesemboomgaard", "poi:pp_boomgaard")],
  ["Vruchtentaart voor Oma Piep. Een heel grote. Voor muisjes dan. Voor jou één hap.",
   "Pluk jij het fruit? Ik zou het zelf doen, maar ik zit net zo vads.",
   "O ja, Paradijsfruit laat niet zomaar los. Met Verzamelen niveau 50 valt het bijna in je pootjes. Daaronder giechelt het alleen maar, njeg."],
  "Fruit uit de bloesemboomgaard. Giechelt het en blijft het hangen? Dan is je Verzamelen nog geen niveau 50. Trek het je niet aan, het giechelt om iedereen.",
  ["Wat een appeltjes! Wat een kersjes! Wat een... dat is een steen. Geeft niks.",
   "De taart komt eraan. Je ruikt hem straks tot in de tunnel. Njeg van geluk."],
  500, 4000)
Q("pp_honing", "pp_imker", "Zoem zoem, honing",
  "De bloesembijtjes hebben te veel honing gemaakt. Als niemand wat haalt, druipt het zo het bloemenveld in. (Tip: voor de korven in de boomgaard heb je Verzamelen niveau 50 nodig.)",
  [D("meld", "pp:honing", 1, "Haal honing (rechtsklik op een bijenkorf, Verzamelen 50+) in de bloesemboomgaard", "poi:pp_boomgaard")],
  ["De korven zitten vol! Voller dan vol. Vads vol. Als je goed luistert, hoor je ze klotsen.",
   "Haal jij er wat uit? De bijtjes vinden het fijn. Dan kunnen ze weer opnieuw beginnen.",
   "Ze vragen wel eerst je niveau. Verzamelen 50, dan mag je erbij. Daaronder leunen ze net zo lang tegen je aan tot je weer weggaat. Zoem."],
  "Honing uit een bijenkorf. Leunen ze nog tegen je aan? Dan is je Verzamelen nog geen niveau 50. Lief bedoeld, hoor. Zoem.",
  ["Bloesemhoning! Zo zoet dat je oren ervan krullen. Kijk, die van jou ook.",
   "Zoem. Dat betekent dank je. En bloem. En opzij."],
  500, 4000)
Q("pp_bad", "pp_badmeester", "Even weken",
  "Badmeester Schuimbaard vindt dat je er moe uitziet. Moe is hier geen schande, maar wel een reden voor een bad.",
  [D("meld", "pp:rust_bad", 1, "Ga in het water van het bubbelbadhuis en lig 3 tellen stil (of vraag het Schuimbaard)", "poi:pp_bad")],
  ["Jij hebt gevechten in je schouders zitten. Ik zie het. Drie draken en een trap.",
   "Het water in, vadsje. Stil liggen. Niks doen. Dat is moeilijker dan het klinkt."],
  "Even stil liggen in het warme water.",
  ["Kijk eens aan. Roze als een babyguhtje.",
   "Je pootjes zijn nu een poosje lichter. Dat doet het schuim. Kom gerust vaker."],
  350, 3000)
Q("pp_hangmat", "pp_vakantieguh", "Leren luieren",
  "Vakantieguh Slofje geeft les in luieren. De les bestaat uit een hangmat.",
  [D("meld", "pp:rust_hangmat", 1, "Ga naast een hangmat in het vakantiehoekje staan, 3 tellen stil (of vraag het Slofje)", "poi:pp_hangmat")],
  ["Jij staat. Waarom sta jij? Niemand hoeft hier te staan.",
   "Les één: ga liggen. Les twee: blijf liggen. Meer lessen zijn er niet."],
  "Een poosje stil bij de hangmatten.",
  ["Geslaagd! Met lof. Het mooiste nietsdoen dat ik dit jaar heb gezien.",
   "Je diploma ligt onder mijn rug. Ik pak het zo. Of morgen."],
  350, 3000)
Q("pp_schaapjes", "pp_herder", "Schaapjes tellen",
  "Wolkenherder Dommel moet zijn schaapjes tellen, maar hij valt steeds in slaap bij drie.",
  [D("meld", "pp:geaaid_wolkenschaapje", 3, "Aai 3 keer een wolkenschaapje (rechtsklik) op de Wolkenweide; hetzelfde mag, wacht 3 tellen", "poi:pp_wolkenweide")],
  ["Een schaapje... twee schaapjes... zzz... Zie je? Het lukt niet. Beroepsziekte.",
   "Als jij ze aait, dan weet ik dat ze er zijn. Drie is genoeg. Verder kom ik toch nooit."],
  "Drie keer een wolkenschaapje aaien.",
  ["Een, twee... en drie! Ik ben nog wakker! Vahoeg, voor het eerst in jaren!",
   "Nu weet ik eindelijk wat er na drie komt. Een dutje. Zzz."],
  400, 4000)
Q("pp_koortje", "pp_zangmeester", "Het Blub-koortje",
  "In de Zangkom oefent het Blub-koortje, maar Zangmeester Bubbelbas heeft iemand nodig die de maat aangeeft. Jij, dus.",
  [D("meld", "pp:koortje_klaar", 1, "Dirigeer het Blub-koortje in de Zangkom (praat met Bubbelbas en kies 'Zullen we zingen?')", "npc:pp_zangmeester")],
  ["Vijf Blubs, vijf noten, en niemand die wijst. Ik heb geen armen, weet je. Blub.",
   "Wil jij het koortje leiden? Vraag me om te zingen en ga in de lila kring op het podium staan. Het Blubje dat oplicht is aan de beurt: tik het aan zolang het licht."],
  "Het koortje wacht. Vraag me maar: zullen we zingen?",
  ["Heb je dat gehoord? De Fa was op tijd! Voor het eerst! Ik moet even. Blub. Er zit schuim in mijn oog.",
   "Je mag zo vaak dirigeren als je wilt. Het koortje vindt jou vads."],
  650, 5000)
Q("pp_album", "pp_kaasje", "Iedereen geaaid",
  "Burgemuis Kaasje houdt een knuffelalbum bij van iedereen die hier woont. Wie alle vriendjes heeft geaaid, krijgt iets heel bijzonders.",
  [D("meld", "pp:album_vol", 1, "Maak je knuffelalbum vol: aai elk soort beestje van het Piep Paradijs (kijk bij Vriendjes in je Verkenningsboek, B)",
     "poi:pp_muisjesplein")],
  ["Iedereen hier wil geaaid worden. Iedereen! Sommigen zeggen dat niet, maar kijk naar hun oortjes.",
   "Alle vriendjes staan in je Verkenningsboek. Heb je ze allemaal geaaid? Dan weet ik iemand die jou wil dragen. Met een hoorntje."],
  "Nog niet iedereen geaaid, piep. Kijk bij Vriendjes in je boek.",
  ["Allemaal! Elk oortje, elk buikje, elk staartje! Het hele Paradijs praat erover. Nou ja, piept.",
   "Er staat iemand op je te wachten. Ze heeft bloemetjes onder haar hoefjes. Lief voor haar zijn, hoor. Sst."],
  850, 8000, actie_aanname="pp_album", actie_klaar="pp_rijdier:eenhoorn")

# ===== de Kraamkamer =======================================================================================================
Q("pp_kraam1", "pp_kraamzuster", "Flesjestijd",
  "Drie hongerige kleintjes, twee pootjes. Zuster Wiegje kan wel wat hulp gebruiken. Theemuisje Kamille warmt de melk.",
  [D("praat", "pp_theemuis", 1, "Haal drie flesjes warme melk bij Theemuisje Kamille in het Theewijkje", "npc:pp_theemuis"),
   D("praat", "pp_babyguh", 1, "Geef Njegje een flesje", "npc:pp_babyguh"),
   D("praat", "pp_babyguh2", 1, "Geef Vadsebolletje een flesje", "npc:pp_babyguh2"),
   D("praat", "pp_babymuis", 1, "Geef Piepje een (heel klein) flesje", "npc:pp_babymuis")],
  ["Ze hebben honger. Alle drie. Tegelijk. Dat doen ze erom.",
   "Kamille warmt de melk in het Theewijkje. Haal jij drie flesjes en geef ze? Het kleinste is voor Piepje."],
  "Melk bij Kamille halen, en dan Njegje, Vadsebolletje en Piepje voeren.",
  ["Drie ronde buikjes. Kijk ze eens glimmen. Net kleine kaasjes.",
   "Jij hebt een zachte hand, vadsje. Kom nog eens terug. Er is altijd wel een luier."],
  400, 3500,
  praat={"pp_theemuis": ["Melk voor de kleintjes? Drie flesjes, precies op oortemperatuur. Voel maar. Aan je oor, ja."],
         "pp_babyguh": ["Njeg njeg njeg... (klok klok klok) ...njeg. Boer."],
         "pp_babyguh2": ["Vads! (Vadsebolletje drinkt het flesje leeg, gaat zitten, en valt tevreden om.)"],
         "pp_babymuis": ["Piep! (slurp) ...piep. (Piepje valt in slaap met het speentje nog in zijn mondje.)"]})
Q("pp_kraam2", "pp_kraamzuster", "Wiegeliedje",
  "Na het eten komt het dutje. Maar het wiegje wiegt niet vanzelf.",
  [D("meld", "pp:wieg", 6, "Wieg het wiegje in de Kraamkamer: ga ernaast staan en sluip 6 keer (buk, en weer omhoog)", "poi:pp_wiegje")],
  ["Nu nog slapen. Ze willen wel, maar hun oogjes weten het nog niet.",
   "Ga naast het wiegje staan en buk zachtjes. Op en neer. Op en neer. Niet te snel, dan worden ze misselijk."],
  "Bukken naast het wiegje. Op en neer, zachtjes.",
  ["Sst... ze slapen. Alle drie. Ik durf niet te bewegen.",
   "Dat is het mooiste geluid van het Paradijs, weet je. Drie kleine snurkjes."],
  400, 3500, na=["pp_kraam1"])
Q("pp_kraam3", "pp_kraamzuster", "Het bubbeleitje",
  "Op de speelweide ligt een eitje van zeepbel. Het beweegt! Maar het is te koud. Iemand moet er een poosje dicht bij blijven.",
  [D("meld", "pp:warm", 15, "Houd het bubbeleitje op de speelweide warm: blijf er 15 tellen vlak naast staan", "poi:pp_bubbelei")],
  ["Kom eens kijken, daar op de speelweide. Dat eitje. Het wiebelt! Dat is een baby-Blub, zeker weten.",
   "Maar het is zo koud. Blijf jij er even vlak naast zitten? Warmer dan jij wordt het niet. Vads is het allerwarmst."],
  "Vlak naast het eitje blijven tot het uitkomt.",
  ["Plop! Daar is ze! Kijk, ze blaast al een bel. Een hele kleine.",
   "Haar naam? Die mag jij kiezen. Nee, 'Blub' is al vergeven. Alle Blubs heten Blub."],
  550, 4500, na=["pp_kraam2"])

# ===== de vier nieuwe wezens ===============================================================================================
Q("pp_plonsje1", "pp_visblub", "Iets in het meertje",
  "Plopje heeft al drie keer een lange hals boven het water gezien. Hij denkt dat er iemand woont bij het rotsje in het meertje.",
  [D("gebied", "poi:pp_plonsjesrots", 1, "Kijk bij de Plonsjesrots, het kleine rotsje in het meertje (over de stapstenen)", "poi:pp_plonsjesrots")],
  ["Blub. Niet schrikken. Er woont iemand in het meertje. Iemand met een héle lange hals.",
   "Ik zwaai, hij duikt. Ik zwaai weer, hij duikt weer. Hij is verlegen. Ga jij eens kijken bij het rotsje? Zachtjes."],
  "Kijken bij het rotsje in het meertje.",
  ["Je hebt hem gezien! Dan ben ik niet gek. Nou ja, niet daardoor.",
   "Ik noem hem Plonsje. Omdat dat het enige is wat ik ooit van hem hoor."],
  400, 4000)
Q("pp_plonsje2", "pp_visblub", "Een hapje voor Plonsje",
  "Wie verlegen is, komt niet voor een praatje. Maar wel voor een hapje: een Piepkers uit de bloesemboomgaard (kijk in je Materiaaltas), Piepkaasje, kaasknabbels of iets dat je zelf gekookt hebt. Houd het in je hand, ga stilstaan bij de Plonsjesrots en klik op Plonsje.",
  [D("meld", "pp:plonsje_gevoerd", 1, "Sta stil bij de Plonsjesrots met bv. een Piepkers (bloesemboomgaard/Materiaaltas) in je hand en rechtsklik op Plonsje", "poi:pp_plonsjesrots"),
   D("meld", "pp:geaaid_plonsje", 1, "Aai Plonsje (rechtsklik met een lege hand)", "poi:pp_plonsjesrots")],
  ["Ik heb het! Hij is niet bang. Hij heeft honger! Dat krijg ik ook zo verlegen van.",
   "Geef hem iets lekkers. En als hij dan nog steeds boven water is... aaien. Heel langzaam. Blub."],
  "Een hapje in je hand, stilstaan bij het rotsje, en op Plonsje klikken. Daarna aaien met een lege hand. Een Piepkers vindt hij heerlijk, blub.",
  ["Hij liet zich aaien?! Vahoeg! Ik heb tranen. Je ziet ze niet, want ik ben een Blub.",
   "Kijk eens wat er in je zak kruipt. Een mini-Plonsje! Hij wil met jou mee. Geef hem af en toe een badje."],
  650, 6000, na=["pp_plonsje1"], actie_klaar="pp_huisdier:mini_plonsje")
Q("pp_eenhoorn1", "pp_bloemenguh", "Hoefjes van bloemen",
  "In de bloemenvelden groeien opeens bloemetjes in de vorm van hoefjes. Madelief wil weten wie daar loopt.",
  [D("geheim", "teller:pp_bloemspoor", 4, "Bekijk 4 hoefjes van bloemetjes (rechtsklik): van Madelief naar het zuidwesten van de bloemenvelden", "poi:pp_bloemenvelden")],
  ["Kijk nou. Bloemetjes. Daar. En daar. Precies vier pootjes uit elkaar. En ik heb niks geplant!",
   "Er loopt hier iemand rond met bloemen onder zijn hoefjes. Volg jij het spoor? Ik moet de lila's in de rij houden."],
  "Vier hoefjes van bloemetjes, in de bloemenvelden.",
  ["Vier hoefjes, en een roze haartje. Een manenhaartje! Dat is geen konijntje, vadsje.",
   "Dat is een Pluiseenhoorntje. Ze bestaan! Mijn oma zei het al, en die had altijd gelijk. Behalve over regen."],
  400, 4000)
Q("pp_eenhoorn2", "pp_bloemenguh", "Een verlegen vriendje",
  "Een Pluiseenhoorntje is heel verlegen. Wie rent, ziet alleen een staartje. Wie rustig loopt, mag aaien.",
  [D("meld", "pp:geaaid_pluiseenhoorntje", 1, "Aai een Pluiseenhoorntje (rechtsklik; sluip ernaartoe) in de wei ten westen van de bloemenvelden", "poi:pp_bloemenvelden")],
  ["Niet rennen. Niet springen. Niet 'vahoeg' roepen. Ook al wil je dat heel graag.",
   "Gewoon zachtjes lopen, alsof je toevallig die kant op moest. Dan blijft ze staan."],
  "Heel rustig een Pluiseenhoorntje aaien.",
  ["Je hebt roze pluisjes op je pootjes! Het is gelukt! Vahoeg! Nu mag het wel.",
   "En kijk achter je. Een heel klein eenhoorntje. Ze is je de hele weg gevolgd. Er groeit een madeliefje waar ze staat."],
  650, 6000, na=["pp_eenhoorn1"], actie_klaar="pp_huisdier:baby_pluiseenhoorntje")
Q("pp_draakje1", "pp_paddenmuis", "Wie blaast er bellen?",
  "Overdag drijven er zeepbellen achter in het paddenstoelenbosje. Stipje vindt ze prachtig, maar ze knappen op haar neus.",
  [D("meld", "pp:bel_geplopt", 3, "Plop 3 zeepbellen (loop ertegenaan): overdag, bij de Bellendraakjes achter in het paddenstoelenbosje", "poi:pp_paddenstoelen")],
  ["Bel, bel, bel, plop! Op mijn neus. Altijd op mijn neus.",
   "Plop jij er een paar? Dan ruik ik waar ze vandaan komen. Zeepbellen ruiken naar hun blazer, dat weet iedereen."],
  "Drie zeepbellen ploppen.",
  ["Snuf... kaasknabbels. Deze bel ruikt naar kaasknabbels!",
   "Dan weet ik het. Er slaapt ergens een Bellendraakje, op een bergje knabbels. Draakjes slapen altijd op iets kostbaars."],
  400, 4000)
Q("pp_draakje2", "pp_paddenmuis", "Het kaasknabbelbergje",
  "Ergens achter in het paddenstoelenbosje slaapt een Bellendraakje op zijn schat. Maak hem niet wakker. Nou ja, een beetje.",
  [D("gebied", "poi:pp_bellendraaknest", 1, "Loop naar het nest van het Bellendraakje, achter in het paddenstoelenbosje", "poi:pp_paddenstoelen"),
   D("meld", "pp:geaaid_bellendraakje", 1, "Aai een Bellendraakje (rechtsklik) bij het nest", "poi:pp_paddenstoelen")],
  ["Volg je neus. Knabbelgeur, rechtdoor, voorbij de grootste paddenstoel.",
   "Als je hem vindt: aaien achter zijn oortjes. Daar kriebelt het. Dan blaast hij een bel zo groot als een guh."],
  "Het nest zoeken en een Bellendraakje aaien.",
  ["Hij liet zich aaien? En hij blies een bel met een hartje erin? O, piep. O, piep piep piep.",
   "Er is er een wakker geworden. Een kleintje. Hij heeft één knabbel bij zich en die wil hij met jou delen. Neem hem maar mee."],
  650, 6000, na=["pp_draakje1"], actie_klaar="pp_huisdier:baby_bellendraakje")
Q("pp_feetje1", "pp_lampenmuis", "Vijf kapotte lampjes",
  "Bij de Wensboom en op het lelie-eilandje zijn vijf lampjes uitgegaan. Zonder licht durven de glimfeetjes niet te komen.",
  [D("geheim", "teller:pp_lampjes", 5, "Steek 5 lampjes aan (rechtsklik): 4 op het Wensboomeiland, 1 op het lelie-eilandje", "poi:pp_wensboom")],
  ["Vijf lampjes zijn uit. Vijf! En ik kom er niet bij, want ik ben een muisje en zij hangen.",
   "Steek jij ze aan? De glimfeetjes komen op het licht af. In het donker botsen ze overal tegenaan."],
  "Vijf lampjes, bij de Wensboom en op het lelie-eilandje.",
  ["Vijf lichtjes! Kijk eens hoe de linten glimmen. Net een verjaardag.",
   "Nu wachten op de avond. Dat kan ik heel goed. Ik doe het liggend."],
  400, 4000)
Q("pp_feetje2", "pp_lampenmuis", "Als het donker wordt",
  "Glimfeetjes komen pas als het schemert. Wacht op de avond en houd je hand stil. Misschien landt er eentje.",
  [D("meld", "pp:geaaid_glimfeetje", 1, "Aai een Glimfeetje (rechtsklik): alleen 's avonds en 's nachts, bij de Wensboom", "poi:pp_wensboom")],
  ["Als de zon achter de bergen zakt, komen ze. Met hun lantaarntjes. Tingelingeling.",
   "Steek je hand uit. Niet grijpen! Een feetje kies je niet. Een feetje kiest jou."],
  "Wachten tot het avond is, en dan een Glimfeetje aaien.",
  ["Ze landde op je hand! Ik zag het! Je hele gezicht was verlicht. Vads mooi.",
   "Ze wil bij je blijven. Ze heeft haar lampje al ingepakt. Nou ja, dat heeft ze altijd bij zich."],
  650, 6000, na=["pp_feetje1"], actie_klaar="pp_huisdier:glimfeetje")


def xp_totaal():
    return sum(q["beloning"]["xp"] for q in QUESTS)


assert xp_totaal() < XP_MAX, xp_totaal()

OVERIG = {
    Z + "titel": "Het Piep Paradijs",
    Z + "sst.titel": "Sst... lief zijn voor de muisjes",
    Z + "sst": "Sst... lief zijn voor de muisjes.",
    Z + "gevonden": "Achter de bergen ruikt het naar thee, kaas en bloesem. Ergens piept iets heel kleins. Je hebt het Piep Paradijs gevonden!",
    Z + "gevonden.boek": "Nieuw in je Verkenningsboek (B): Het Piep Paradijs. En op je reiskaart staat nu waar het ligt. Sst...",
    Z + "plekje.gevonden": "Ontdekt: %s! (Verkenningsboek, B)",
    Z + "geheim.gevonden": "Geheim gevonden: %s!",
    Z + "kleedje": "Je ploft op het picknickkleed. Uitgerust! Als je flauwvalt, word je hier wakker.",
    Z + "rust.bad": "Aaah. Lekker geweekt: 5 minuten lichtere pootjes!",
    Z + "rust.hangmat": "Zzz... Uitgerust: 5 minuten lichtere pootjes!",
    Z + "rust.voorbij": "Je vakantiegevoel is uitgewerkt. Tijd voor nog een dutje?",
    Z + "optie.bad": "Even lekker weken",
    Z + "optie.hangmat": "Even lekker luieren",
    Z + "optie.koortje": "Zullen we zingen?",
    Z + "ei.uit": "Krak... plop! Uit het bubbeleitje kruipt een piepkleine baby-Blub. Ze kijkt je aan, hikt, en blaast haar allereerste belletje.",
    Z + "koor.aftellen": "Klaar? %s...",
    Z + "koor.gestopt": "Het koortje stopt: je bent te ver weg.",
    Z + "koor.einde.0": "Blub... het was nog niet helemaal raak: %s van de %s punten (langste reeks %s). Het koortje wil het graag nog eens proberen!",
    Z + "koor.einde.1": "Het koortje zingt mee! %s van de %s punten, langste reeks %s. ★☆☆",
    Z + "koor.einde.2": "Wat een koortje! %s van de %s punten, langste reeks %s. ★★☆",
    Z + "koor.einde.3": "Kippenvel op je vads! %s van de %s punten, langste reeks %s. ★★★",
    Z + "koor.titel": "Het Blub-koortje",
    Z + "koor.titel.onder": "De hele Zangkom zingt mee",
    # 1.12.1: the koortje explains itself (conductor's spot, glow = tap now, feedback)
    Z + "koor.uitleg.1": "Het Blub-koortje! Ga op het podium in de lila kring staan, midden tussen de vijf Blubs. Dan telt Bubbelbas af.",
    Z + "koor.uitleg.2": "Het Blubje dat oplicht is aan de beurt: tik het aan (rechtsklik) zolang het licht. Precies op de tel = 2 punten, iets ernaast = 1.",
    Z + "koor.uitleg.3": "Haal %s van de %s punten en het hele koortje zingt mee. Boven je balk staat steeds wie er aan de beurt is.",
    Z + "koor.opstellen": "Ga op het podium in de lila kring staan, midden tussen het koortje",
    Z + "koor.wachtte": "Het koortje is weer gaan zitten. Vraag Bubbelbas gerust nog eens: zullen we zingen?",
    Z + "koor.nu": "Tik %s aan!",
    Z + "koor.straks": "Straks: %s",
    Z + "koor.punten": "%s punten (%s nodig)",
    Z + "koor.perfect": "Precies op de tel! +2",
    Z + "koor.goed.vroeg": "Goed! +1 (net iets te vroeg)",
    Z + "koor.goed.laat": "Goed! +1 (net iets te laat)",
    Z + "koor.fout": "Oeps, dat was %s! %s was aan de beurt.",
    Z + "koor.gemist": "Te laat! %s lichtte op",
    Z + "koor.wacht": "Te vroeg: wacht tot er een Blubje oplicht",
    Z + "koor.einde.nodig": "Je had er %s nodig. Tik elk Blubje aan zolang het oplicht; precies op de tel telt dubbel. Vraag Bubbelbas gerust nog eens!",
    Z + "cat.vriendjes": "Vriendjes",
    Z + "cat.kleedje": "Picknickkleedjes",
    Z + "cat.doen": "Activiteiten",
    Z + "hint.plekje": "Kuier er eens naartoe in het Piep Paradijs.",
    Z + "hint.kleedje": "Ga op het kleedje zitten (rechtsklik): een rustplek en een reisplek.",
    Z + "hint.pp_sluierval_grotje": "Achter het hoogste water is het droog.",
    Z + "hint.pp_bellendraaknest": "Volg de bellen tot achter in het paddenstoelenbosje.",
    Z + "hint.pp_theetuin": "Achter een heg, vlak bij de voet van de bergen, staat nog een tafeltje gedekt.",
    Z + "doen.koortje": "Dirigeer het Blub-koortje", Z + "doen.koortje.hint": "Vraag Zangmeester Bubbelbas in de Zangkom om te zingen.",
    Z + "doen.plukken": "Pluk iets moois", Z + "doen.plukken.hint": "In de bloemenvelden groeit genoeg.",
    Z + "doen.vissen": "Vang een visje", Z + "doen.vissen.hint": "In het meertje of een van de beekjes.",
    Z + "doen.honing": "Haal honing", Z + "doen.honing.hint": "Bij de bloesembijtjes in de boomgaard.",
    Z + "doen.fruit": "Pluk fruit", Z + "doen.fruit.hint": "Uit de bloesembomen van de boomgaard.",
    "vadsrijk.voltooiing.zone.zone_piep": "Het Piep Paradijs",
    "gui.guhs.titels.naam.vr_vriend_van_het_paradijs": "Vriend van het Paradijs",
    "gui.guhs.titels.hint.vr_vriend_van_het_paradijs": "Doe alles in het Piep Paradijs (Verkenningsboek, B). Eerst moet je het vinden... sst.",
    "vadsrijk.kern.gebied.piep_paradijs": "Het Piep Paradijs",
    "biome.guhs.vadsrijk_vl_paradijs": "Het Vadsrijk - Het Piep Paradijs",
    "vadsrijk.voltooiing.hint.rijdier.pluiseenhoorn": "Maak je knuffelalbum vol en praat met Burgemuis Kaasje in het Piep Paradijs.",
    "vadsrijk.kleding.ding.accessoire.bloemenkransje": "Bloemenkransje",
    "vadsrijk.kleding.ding.accessoire.bloemenkransje.bron": "Verken het Piep Paradijs voor 50%.",
    "vadsrijk.kleding.ding.accessoire.muisjesoortjes": "Muisjesoortjes",
    "vadsrijk.kleding.ding.accessoire.muisjesoortjes.bron": "Verken het Piep Paradijs voor 100%.",
    "entity.guhs.vr_pp_muis": "Pieppiepmuisje",
    "entity.guhs.vr_pp_blub": "Blub",
}


# ---------------------------------------------------------------------------------------------------------------------
# checks against the Java
# ---------------------------------------------------------------------------------------------------------------------
def _java():
    with open(os.path.join(JAVA, "PpLevenPlekken.java"), encoding="utf-8") as f:
        src = f.read()
    npc = set(re.findall(r'\bnpc\("(pp_[a-z0-9_]+)"', src))
    poi = set(re.findall(r'\bnood\("(pp_[a-z0-9_]+)"', src)) | set(re.findall(r'\bpoi\("(pp_[a-z0-9_]+)", "pp_', src))
    vondst = dict(re.findall(r'\bvondst\("(pp_[a-z]+)", "(pp_[a-z0-9]+)"', src))
    with open(os.path.join(JAVA, "PpHaken.java"), encoding="utf-8") as f:
        haken = f.read()
    momenten = set(re.findall(r'"pp_([a-z0-9_]+)"', haken[haken.index("MOMENTEN = List.of("):haken.index(");", haken.index("MOMENTEN = List.of("))]))
    return npc, poi, vondst, momenten


def teksten():
    npc, poi, vondst, momenten = _java()
    assert set(NPCS) == npc, set(NPCS) ^ npc
    assert set(PLEK_POI) - {"pp_ingang"} <= poi, set(PLEK_POI) - poi
    assert set(VONDST_TEKST) == set(vondst), set(VONDST_TEKST) ^ set(vondst)
    assert set(MOMENTEN) == momenten, set(MOMENTEN) ^ momenten
    assert set(vondst.values()) <= {q["id"] for q in QUESTS}
    assert set(PLEKKEN) <= poi, set(PLEKKEN) - poi
    t = dict(OVERIG)
    for id, (naam, regels, waar) in NPCS.items():
        assert len(regels) == 3, id
        t[P + "naam." + id] = naam
        t[P + "plek.npc." + id] = waar
        for i, r in enumerate(regels, 1):
            t[P + f"praat.{id}.{i}"] = r
    naam, regels, geweest, waar = KIJKER
    t[P + "naam.pp_verrekijker"], t[P + "plek.npc.pp_verrekijker"] = naam, waar
    for i, r in enumerate(regels, 1):
        t[Z + f"kijker.{i}"] = r
        if i <= 3:
            t[P + f"praat.pp_verrekijker.{i}"] = r   # (the general NPC checks; a click shows kijker.*)
    for i, r in enumerate(geweest, 1):
        t[Z + f"kijker.geweest.{i}"] = r
    t["entity.guhs.vr_pp_kijker"] = "Guh"
    for id, x in PLEK_POI.items():
        t[P + "plek.poi." + id] = x
    for id, x in VONDST_TEKST.items():
        t[Z + "vondst." + id] = x
    for id, x in HERINNERING.items():
        t[Z + "herinnering." + id] = x
    for id, x in MOMENTEN.items():
        t[Z + "moment." + id] = x
    for id, x in PLEKKEN.items():
        t[Z + "plek." + id] = x
    for id, x in GEHEIM_TEKST.items():
        t[Z + "geheim.tekst." + id] = x
    for q in QUESTS:
        s = P + "q." + q["id"]
        t[s + ".titel"], t[s + ".tekst"], t[s + ".bezig"] = q["titel"], q["tekst"], q["bezig"]
        for i, d in enumerate(q["doelen"]):
            t[s + f".doel.{i}"] = d["tekst"]
        for i, (_w, x) in enumerate(q["aanbod"]):
            t[s + f".aanbod.{i}"] = x
        for i, (_w, x) in enumerate(q["klaar"]):
            t[s + f".klaar.{i}"] = x
        for n, r in q["praat"].items():
            for i, (_w, x) in enumerate(r):
                t[s + f".praat.{n}.{i}"] = x
    for k, v in t.items():
        if not k.endswith(".bron"):
            assert "%" not in v.replace("%s", ""), k
    return t


def quests_json():
    npc, poi, vondst, _m = _java()
    ids = {q["id"] for q in QUESTS}
    uit = []
    for q in QUESTS:
        assert q["id"].startswith("pp_") and q["gever"] in npc and q["inleveren"] in npc and set(q["na"]) <= ids, q["id"]
        for d in q["doelen"]:
            soort, _, x = d["plek"].partition(":")
            assert soort in ("npc", "poi") and x in (npc if soort == "npc" else PLEK_POI), (q["id"], d["plek"])
            if d["soort"] == "praat":
                assert d["doel"] in npc and d["doel"] in q["praat"], (q["id"], d["doel"])
            if d["doel"].startswith("teller:"):
                assert vondst[d["doel"][7:]] == q["id"], q["id"]
            if d["doel"].startswith("poi:"):
                assert d["doel"][4:] in poi, (q["id"], d["doel"])
        uit.append(dict(id=q["id"], soort=q["soort"], gever=q["gever"], inleveren=q["inleveren"], lv=q["lv"], na=q["na"],
                        doelen=[dict(soort=d["soort"], doel=d["doel"], n=d["n"], bron=d["bron"], kans=d["kans"], plek=d["plek"]) for d in q["doelen"]],
                        beloning=q["beloning"], aanbod=[w for w, _x in q["aanbod"]], klaar=[w for w, _x in q["klaar"]],
                        praat={n: [w for w, _x in r] for n, r in q["praat"].items()}, actie_aanname=q["actie_aanname"], actie_klaar=q["actie_klaar"],
                        start_items=[], auto=False))
    return {"_": "generated by tools/features/vadsrijk_pp_leven.py; do not edit", "quests": uit}


def advancements():
    namen = [f"vr_{q['id']}" for q in QUESTS] + ["vr_pp_gevonden", "vr_pp_geheim"]
    namen += [n for n in ("vr_pp_koortje", "vr_pp_questjes", "vr_pp_vriend", *FTB_WEZENS) if n not in namen]
    return {f"advancement/quest/{n}.json": {"criteria": {"done": {"trigger": "minecraft:impossible"}}} for n in namen}


# ---------------------------------------------------------------------------------------------------------------------
# FTB Quests: an own section in the chapter Het Vadsrijk (no locks between the quests; hidden while the server keeps zone 6 closed)
# ---------------------------------------------------------------------------------------------------------------------
FTB_CHAPTER = "guhs_vadsrijk"
FTB_PORTRAIT = "guh:bloesemguh"
# the wezens slice's four (texts: FTB in vadsrijk_pp_wezens.py, predicates: PpWezens.FTB; granted by PpHaken.ftb)
FTB_WEZENS = {
    "vr_ftb_pp_album": ("Het Knuffelalbum", "Aai alle vriendjes die achter de bergen wonen (rechtsklik). Je &dVerkenningsboek&r (B) zegt waar ze wonen.", "minecraft:pink_tulip"),
    "vr_ftb_pp_zeldzaam": ("Een zeldzaam vriendje", "Aai een gouden muisje, een regenboog-Blub of een baby-eenhoorntje. Die lopen er maar heel soms.", "minecraft:gold_nugget"),
    "vr_ftb_pp_huisdieren": ("Paradijshuisdieren", "Verdien de vier huisdieren met de kleine questlijntjes daar.", "minecraft:lead"),
    "vr_ftb_pp_rijdier": ("Bloemen achter je aan", "Verdien de Pluiseenhoorn: voor wie het hele Knuffelalbum vol heeft.", "minecraft:saddle"),
}
_FTB = ["vr_ftb_pp_gevonden", "vr_ftb_pp_questjes", "vr_ftb_pp_koortje", *FTB_WEZENS, "vr_ftb_pp_vriend"]
FTB_SECTIES = [("vr_piepparadijs", "Achter de bergen", "guh:bloesemguh", _FTB)]
FTB_DEPS = {k: ["vr_ftb_poort6"] for k in _FTB}
FTB_VELDEN = {k: {"hide_dependency_lines": True, "hide_until_deps_complete": True} for k in _FTB}


def ftb(fq):
    q, adv, met = fq.q, fq.adv, fq.met
    elk = "Met welk karakter maakt niet uit. Geen level en geen quest nodig."
    q("vr_ftb_pp_gevonden", "Sst... gevonden!",
      "Reizigers op het vasteland vertellen over een plekje achter een kring van bergen, waar het naar thee en kaas ruikt. Niemand weet "
      "waar de ingang is. Volg het water... " + elk,
      "minecraft:pink_petals", [met(adv("vr_pp_gevonden"), "Het Piep Paradijs gevonden")], rewards=(), shape="diamond")
    q("vr_ftb_pp_questjes", "Lief voor iedereen",
      "Doe alle kleine questjes van de bewoners achter de bergen: de muisjes, de Blubs, de guhs en de kleintjes van de Kraamkamer. " + elk,
      "minecraft:cookie", [met(adv("vr_pp_questjes"), "Alle questjes gedaan")], rewards=(), shape="hexagon")
    q("vr_ftb_pp_koortje", "De maat van het koortje",
      "Dirigeer het Blub-koortje in de Zangkom. Eén keer is genoeg (maar het mag vaker). " + elk,
      "minecraft:note_block", [met(adv("vr_pp_koortje"), "Het koortje gedirigeerd")], rewards=())
    for k, (titel, tekst, icoon) in FTB_WEZENS.items():
        q(k, titel, tekst + " " + elk, icoon, [met(adv(k), titel)], rewards=())
    q("vr_ftb_pp_vriend", "Vriend van het Paradijs",
      "Maak de bladzijde van het Piep Paradijs in je &dVerkenningsboek&r (B) helemaal vol: questjes, vriendjes, plekjes, geheimen en activiteiten. "
      + elk, "minecraft:cherry_sapling", [met(adv("vr_pp_vriend"), "Het Piep Paradijs 100% verkend")], rewards=(), shape="gear")


# ---------------------------------------------------------------------------------------------------------------------
# models + textures
# ---------------------------------------------------------------------------------------------------------------------
def _lees(pad):
    with open(pad, encoding="utf-8") as f:
        return json.load(f)


def _schrijf(pad, obj, indent=2):
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    with open(pad, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=indent, ensure_ascii=False)
        f.write("\n")


# swatches of the accessories: name -> (column, row) of an 8x8 UV block below the mouse texture (UV space 64 x 128, the mouse: y < 64)
SWATCH = {"thee": (0, 0), "thee_bol": (1, 0), "bril": (2, 0), "monocle": (3, 0), "sjaal": (4, 0), "sjerp": (5, 0), "stro": (6, 0), "lint": (7, 0),
          "koks": (0, 1), "schort": (1, 1), "strik": (2, 1), "goud": (3, 1)}
# bone -> (parent, [(origin, size, swatch)])
ACC = {
    "acc_theemuts": ("head", [([-1.7, 4.7, -2.15], [3.4, 0.8, 2.4], "lint"), ([-1.35, 5.5, -1.9], [2.7, 1.3, 1.9], "thee"),
                              ([-0.45, 6.8, -1.35], [0.9, 0.8, 0.8], "thee_bol")]),
    "acc_bril": ("head", [([-1.75, 2.2, -4.2], [1.5, 1.5, 0.12], "bril"), ([0.25, 2.2, -4.2], [1.5, 1.5, 0.12], "bril"),
                          ([-0.3, 2.85, -4.2], [0.6, 0.25, 0.12], "goud")]),
    "acc_monocle": ("head", [([0.25, 2.2, -4.2], [1.5, 1.5, 0.12], "monocle"), ([1.5, 0.9, -4.1], [0.16, 1.5, 0.12], "goud"),
                             ([-1.5, 4.75, -2.1], [3.0, 0.3, 2.6], "lint"), ([-1.0, 5.05, -1.8], [2.0, 1.5, 2.0], "lint"),
                             ([-1.05, 5.05, -1.85], [2.1, 0.35, 2.1], "goud")]),
    "acc_sjaal": ("body", [([-2.75, 0.45, -2.75], [5.5, 4.75, 0.75], "sjaal"), ([1.1, 0.25, -3.1], [1.1, 2.4, 0.45], "sjaal")]),
    "acc_sjerp": ("body", [([-3.12, 0.3, -1.3], [6.24, 5.15, 0.9], "sjerp"), ([-0.5, 5.4, -1.35], [1.0, 0.3, 1.0], "goud")]),
    "acc_strohoed": ("head", [([-2.3, 4.75, -2.6], [4.6, 0.3, 4.0], "stro"), ([-1.3, 5.05, -1.75], [2.6, 1.2, 2.4], "stro"),
                              ([-1.35, 5.05, -1.8], [2.7, 0.4, 2.5], "lint")]),
    "acc_koksmuts": ("head", [([-1.25, 4.75, -2.0], [2.5, 0.9, 2.0], "koks"), ([-1.65, 5.65, -2.35], [3.3, 1.4, 2.7], "koks")]),
    "acc_schort": ("body", [([-3.1, 0.12, -1.7], [6.2, 2.6, 3.0], "schort"), ([-2.65, 2.7, -1.75], [5.3, 2.3, 0.3], "lint")]),
    "acc_strik": ("head", [([-0.4, 4.9, -2.75], [0.8, 0.8, 0.5], "goud"), ([-1.55, 4.8, -2.7], [1.15, 1.05, 0.4], "strik"),
                           ([0.4, 4.8, -2.7], [1.15, 1.05, 0.4], "strik")]),
}
VACHTEN = ["normal", "snow", "choco", "mint", "golden"]


def _faces(size, sw):
    u, v = SWATCH[sw][0] * 8, 64 + SWATCH[sw][1] * 8
    w, h, d = (max(0.25, min(8, x)) for x in size)
    f = {}
    for kant, (a, b) in (("north", (w, h)), ("south", (w, h)), ("east", (d, h)), ("west", (d, h)), ("up", (w, d)), ("down", (w, d))):
        vol = sw in ("bril", "monocle") and kant in ("north", "south")
        f[kant] = {"uv": [u, v], "uv_size": [8, 8] if vol else [a, b]}
    return f


def geo_muis():
    g = _lees(os.path.join(A, "geckolib", "models", "entity", "pieppiepmuisje.geo.json"))
    m = g["minecraft:geometry"][0]
    m["description"]["identifier"] = "geometry.pp_npc_muis"
    m["description"]["texture_height"] = 128
    m["description"]["visible_bounds_width"], m["description"]["visible_bounds_height"] = 2, 2
    pivot = {b["name"]: b["pivot"] for b in m["bones"]}
    for naam, (ouder, kubussen) in ACC.items():
        m["bones"].append({"name": naam, "parent": ouder, "pivot": pivot[ouder],
                           "cubes": [{"origin": o, "size": s, "uv": _faces(s, sw)} for o, s, sw in kubussen]})
    return g


def geo_blub():
    g = _lees(os.path.join(A, "geckolib", "models", "entity", "blubguh.geo.json"))
    m = g["minecraft:geometry"][0]
    m["description"]["identifier"] = "geometry.pp_npc_blub"
    houd = {"root", "lijf", "lijf_zacht", "leg_front_left", "leg_front_right", "leg_back_left", "leg_back_right", "oor_l", "oor_r"}
    m["bones"] = [b for b in m["bones"] if b["name"] in houd]
    return g


def _animaties(bron, houd, botten):
    a = _lees(os.path.join(A, "geckolib", "animations", "entity", bron + ".animation.json"))
    uit = {k: v for k, v in a["animations"].items() if k in houd}
    for v in uit.values():   # (only the bones this model has)
        v["bones"] = {b: x for b, x in v.get("bones", {}).items() if b in botten}
    a["animations"] = uit
    return a


def _tint(im, vacht):
    """The mouse texture in another fur colour (its dark purple coat and its cream face): the black eyes and the nose keep their own."""
    if vacht == "normal":
        return im
    kleur = {"snow": (236, 232, 236), "choco": (226, 194, 164), "mint": (206, 236, 220), "golden": (250, 232, 178)}[vacht]
    jas = {"snow": (150, 146, 160), "choco": (104, 70, 52), "mint": (112, 146, 134), "golden": (150, 108, 58)}[vacht]
    uit = im.copy()
    px = uit.load()
    for y in range(uit.height):
        for x in range(uit.width):
            r, g, b, a = px[x, y]
            l = (r * 3 + g * 6 + b) / 10
            if a and b > r > g and 22 <= l < 80:   # the coat
                f = 0.72 + 0.28 * l / 42
                px[x, y] = tuple(max(0, min(255, int(c * f))) for c in jas) + (a,)
                continue
            if a == 0 or l < 80 or r - g > 40:   # (the pink nose stays pink)
                continue
            f = min(1.18, l / 190)
            px[x, y] = tuple(max(0, min(255, int(c * f))) for c in kleur) + (a,)
    return uit


def tex_muis(vacht):
    s = 4   # (the mouse texture is 4 px per UV unit)
    basis = Image.open(os.path.join(A, "textures", "entity", "pieppiepmuisje.png")).convert("RGBA")
    im = Image.new("RGBA", (64 * s, 128 * s))
    im.paste(_tint(basis, vacht), (0, 0))
    d = ImageDraw.Draw(im)
    rnd = random.Random("pp_npc_muis")

    def vak(naam):
        c, r = SWATCH[naam]
        return c * 8 * s, (64 + r * 8) * s

    def vul(naam, f):
        x0, y0 = vak(naam)
        for y in range(8 * s):
            for x in range(8 * s):
                im.putpixel((x0 + x, y0 + y), f(x, y))

    def ruis(c, n=8):
        v = rnd.randint(-n, n)
        return tuple(max(0, min(255, k + v)) for k in c) + (255,)
    vul("thee", lambda x, y: ruis((246, 214, 226)) if (x // 4 + y // 4) % 2 else ruis((255, 240, 246)))
    vul("thee_bol", lambda x, y: ruis((255, 160, 200)))
    vul("sjaal", lambda x, y: ruis((214, 130, 190)) if (y // 4) % 2 else ruis((250, 214, 232)))
    vul("sjerp", lambda x, y: ruis((255, 170, 70)) if (x // 5) % 2 else ruis((255, 214, 110)))
    vul("stro", lambda x, y: ruis((240, 212, 132), 14) if (x + y) % 5 else ruis((208, 172, 96)))
    vul("lint", lambda x, y: ruis((206, 92, 148)))
    vul("koks", lambda x, y: ruis((250, 248, 250), 4) if x % 8 else ruis((224, 220, 230), 4))
    vul("schort", lambda x, y: ruis((255, 250, 252), 4) if (x % 10, y % 10) not in ((4, 4), (5, 4), (4, 5), (5, 5)) else (255, 140, 190, 255))
    sk = {"choco": (150, 226, 190), "golden": (255, 226, 110)}.get(vacht, (255, 130, 186))
    vul("strik", lambda x, y: ruis(sk) if (x + y) % 9 else ruis(tuple(min(255, c + 40) for c in sk)))
    vul("goud", lambda x, y: ruis((240, 196, 80), 12))
    for naam, kleur in (("bril", (120, 84, 60, 255)), ("monocle", (240, 196, 80, 255))):
        x0, y0 = vak(naam)
        d.ellipse([x0 + 2, y0 + 2, x0 + 8 * s - 3, y0 + 8 * s - 3], outline=kleur, width=5)
        d.ellipse([x0 + 8, y0 + 7, x0 + 12, y0 + 11], fill=(255, 255, 255, 255))
    return im


BLUB_BRON = {"normal": "blauw_0_100", "snow": "ravijn_0_100", "choco": "blauw_2_100", "mint": "weide_0_100", "golden": "blauw_1_100"}


def tex_blub(vacht):
    """A Blub in a soft pastel: the blue one's drawing, its body colour swapped."""
    im = Image.open(os.path.join(A, "textures", "entity", "blubguh", "blauw_0_100.png")).convert("RGBA")
    kleur = {"normal": None, "snow": (232, 222, 246), "choco": (246, 178, 200), "mint": (160, 226, 200), "golden": (255, 224, 138)}[vacht]
    if kleur is None:
        return im
    px = im.load()
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            l = (r * 3 + g * 6 + b) / 10
            if a == 0 or l < 70 or (r > b + 24):   # (the eyes, the mouth and the pink cheeks stay)
                continue
            f = min(1.2, l / 190)
            px[x, y] = tuple(max(0, min(255, int(c * f))) for c in kleur) + (a,)
    return im


# ----- the Kledingkast's two head accessories (item space: the head is px x 4..12, y 0..8, z 4..12; front = north) -----
def _box(fr, to):
    return {"from": fr, "to": to, "faces": {k: {"uv": [0, 0, 16, 16], "texture": "#t", "tintindex": 0} for k in ("north", "south", "east", "west", "up", "down")}}


def accessoire_elementen(naam):
    el = []
    if naam == "bloemenkransje":
        el += [_box([3.7, 6.6, 3.7], [12.3, 7.4, 4.2]), _box([3.7, 6.6, 11.8], [12.3, 7.4, 12.3]), _box([3.7, 6.6, 4.2], [4.2, 7.4, 11.8]),
               _box([11.8, 6.6, 4.2], [12.3, 7.4, 11.8])]
        for x, z in ((4.2, 3.3), (6.4, 3.1), (8.6, 3.1), (10.6, 3.3), (3.1, 6.2), (3.1, 9.0), (11.9, 6.2), (11.9, 9.0), (5.4, 11.9), (8.6, 11.9)):
            el.append(_box([x, 6.3, z], [x + 1.3, 7.8, z + 1.1]))
    else:   # muisjesoortjes
        el += [_box([3.8, 8, 7], [12.2, 8.5, 7.9]), _box([3.8, 3.4, 7], [4.3, 8, 7.9]), _box([11.7, 3.4, 7], [12.2, 8, 7.9])]
        for x in (2.4, 9.4):   # big round ears
            el += [_box([x, 8.6, 7.1], [x + 4.2, 12.0, 7.7]), _box([x + 0.6, 12.0, 7.1], [x + 3.6, 12.7, 7.7]), _box([x + 0.6, 8.1, 7.1], [x + 3.6, 8.6, 7.7]),
                   _box([x + 0.9, 9.1, 6.85], [x + 3.3, 11.6, 7.1])]
    return el


ACCESSOIRES = ["bloemenkransje", "muisjesoortjes"]


def tex_accessoire(naam):
    im = Image.new("RGBA", (16, 16))
    rnd = random.Random(naam)
    for y in range(16):
        for x in range(16):
            if naam == "bloemenkransje":
                c = [(255, 158, 208), (255, 255, 255), (255, 236, 150), (190, 236, 190), (214, 190, 255)][(x // 4 * 3 + y // 4 * 2) % 5]
                if x % 4 == 1 and y % 4 == 1:
                    c = (255, 214, 90)
            else:
                c = (255, 190, 214) if 3 < x < 12 and 3 < y < 12 else (244, 226, 234)
            v = rnd.randint(-5, 5)
            im.putpixel((x, y), tuple(max(0, min(255, k + v)) for k in c) + (255,))
    return im


def tex_kaart():
    """The travel map's little picture of the basin (168 px = the ring's inside at 0.25 px per block, soft edge)."""
    n, s = 168, 0.25
    g = 4
    im = Image.new("RGBA", (n * g, n * g))
    d = ImageDraw.Draw(im)
    c = n * g / 2

    def p(dx, dz):
        return c + dx * s * g, c + dz * s * g
    r = 285 * s * g
    d.ellipse([c - r, c - r * 0.96, c + r, c + r * 0.96], fill=(196, 236, 180, 255))
    rnd = random.Random(7)
    for dx, dz, k in ((-60, 190, 46), (110, -150, 50), (-150, -90, 50), (130, 60, 44), (-150, 120, 46), (-44, -186, 36)):   # pink and cream patches
        for _ in range(34):
            x, y = p(dx + rnd.gauss(0, k * 0.5), dz + rnd.gauss(0, k * 0.5))
            q = rnd.uniform(4, 9)
            d.ellipse([x - q, y - q, x + q, y + q], fill=rnd.choice([(255, 196, 222, 220), (255, 226, 236, 220), (255, 244, 206, 200), (214, 240, 214, 220)]))
    for pts in ([(-22, -270), (-28, -190), (-22, -128), (-6, -70)], [(200, -215), (150, -186), (96, -132), (44, -62)], [(280, 34), (196, 40), (70, 12)],
                [(-190, 215), (-130, 140), (-62, 64)], [(-60, -30), (-140, -12), (-290, -26)]):
        d.line([p(*q) for q in pts], fill=(130, 200, 224, 255), width=6, joint="curve")
    m = 70 * s * g
    d.ellipse([c - m, c - m, c + m, c + m], fill=(140, 210, 232, 255))
    d.ellipse([c - m * 0.7, c - m * 0.7, c + m * 0.4, c + m * 0.3], fill=(186, 234, 246, 255))
    q = 17 * s * g
    d.ellipse([c - q, c - q, c + q, c + q], fill=(190, 230, 170, 255))
    d.ellipse([c - 12, c - 18, c + 12, c + 4], fill=(255, 170, 210, 255))
    for dx, dz, kl in ((-150, -52, (236, 190, 120)), (-168, -150, (250, 220, 236)), (96, -14, (180, 220, 250)), (-38, 128, (250, 200, 210)), (138, -20, (250, 226, 180))):
        x, y = p(dx, dz)
        d.ellipse([x - 12, y - 10, x + 12, y + 10], fill=kl + (255,), outline=(150, 112, 120, 255), width=2)
    im = im.resize((n, n), Image.LANCZOS)
    masker = Image.new("L", (n, n), 0)
    md = ImageDraw.Draw(masker)
    rr = 262 * s
    md.ellipse([n / 2 - rr, n / 2 - rr * 0.96, n / 2 + rr, n / 2 + rr * 0.96], fill=255)
    masker = masker.filter(ImageFilter.GaussianBlur(4))
    from PIL import ImageChops
    im.putalpha(ImageChops.multiply(im.getchannel("A"), masker))
    return im


def assets(root=A):
    ent = os.path.join(root, "geckolib")
    muis, blub = geo_muis(), geo_blub()
    for naam, geo, bron, anims in (("pp_npc_muis", muis, "pieppiepmuisje", ("idle", "walk", "blij", "zit")),
                                   ("pp_npc_blub", blub, "blubguh", ("idle", "walk", "blij", "zit"))):
        _schrijf(os.path.join(ent, "models", "entity", naam + ".geo.json"), geo)
        botten = {b["name"] for b in geo["minecraft:geometry"][0]["bones"]}
        _schrijf(os.path.join(ent, "animations", "entity", naam + ".animation.json"), _animaties(bron, anims, botten))
    for a in ACCESSOIRES:
        tex = f"guhs:item/vr_t_kleding/accessoire_{a}"
        _schrijf(os.path.join(root, "models", "item", "vr_t_kleding", f"accessoire_{a}.json"), {"textures": {"t": tex, "particle": tex},
                                                                                               "elements": accessoire_elementen(a)})
        _schrijf(os.path.join(root, "items", f"vr_t_kleding_accessoire_{a}.json"),
                 {"model": {"type": "minecraft:model", "model": f"guhs:item/vr_t_kleding/accessoire_{a}", "tints": [{"type": "minecraft:dye", "default": -1}]}})
    if Image is None:
        print("vadsrijk_pp_leven: no PIL, textures skipped")
        return
    te = os.path.join(root, "textures")
    for v in VACHTEN:
        tex_muis(v).save(os.path.join(te, "entity", f"pp_npc_muis_{v}.png"), optimize=True)
        tex_blub(v).save(os.path.join(te, "entity", f"pp_npc_blub_{v}.png"), optimize=True)
    for a in ACCESSOIRES:
        tex_accessoire(a).save(os.path.join(te, "item", "vr_t_kleding", f"accessoire_{a}.png"))
    tex_kaart().save(os.path.join(te, "gui", "vadsrijk", "reiskaart_paradijs.png"), optimize=True)


def build(h):
    h.w(f"{h.D}/vadsrijk/npc/quests_pp.json", quests_json())
    for pad, obj in advancements().items():
        h.w(f"{h.D}/{pad}", obj)
    for k, nl in teksten().items():
        h.lang(k, EN.get(k, nl), nl)
    assets()


# real English for the texts of 1.11.6 (the rest of the Paradijs is the same Dutch in en_us)
_Q = P + "q.pp_"
EN = {
    # 1.12.1: the Blub-koortje
    "vadsrijk.pp_leven.koor.uitleg.1": "The Blub choir! Stand in the lilac ring on the stage, right between the five Blubs. Then Bubbelbas counts you in.",
    "vadsrijk.pp_leven.koor.uitleg.2": "The Blub that lights up is next: tap it (right-click) while it glows. Right on the beat = 2 points, a little off = 1.",
    "vadsrijk.pp_leven.koor.uitleg.3": "Score %s of the %s points and the whole choir sings along. Above your hotbar you always see whose turn it is.",
    "vadsrijk.pp_leven.koor.opstellen": "Stand in the lilac ring on the stage, right between the choir",
    "vadsrijk.pp_leven.koor.wachtte": "The choir sat down again. Just ask Bubbelbas once more: shall we sing?",
    "vadsrijk.pp_leven.koor.nu": "Tap %s!",
    "vadsrijk.pp_leven.koor.straks": "Next: %s",
    "vadsrijk.pp_leven.koor.punten": "%s points (%s needed)",
    "vadsrijk.pp_leven.koor.perfect": "Right on the beat! +2",
    "vadsrijk.pp_leven.koor.goed.vroeg": "Good! +1 (just a little early)",
    "vadsrijk.pp_leven.koor.goed.laat": "Good! +1 (just a little late)",
    "vadsrijk.pp_leven.koor.fout": "Oops, that was %s! It was %s's turn.",
    "vadsrijk.pp_leven.koor.gemist": "Too late! %s was glowing",
    "vadsrijk.pp_leven.koor.wacht": "Too early: wait until a Blub lights up",
    "vadsrijk.pp_leven.koor.einde.nodig": "You needed %s. Tap each Blub while it glows; right on the beat counts double. Just ask Bubbelbas again!",
    "vadsrijk.pp_leven.koor.aftellen": "Ready? %s...",
    "vadsrijk.pp_leven.koor.gestopt": "The choir stops: you are too far away.",
    "vadsrijk.pp_leven.koor.einde.0": "Blub... not quite there yet: %s of the %s points (longest streak %s). The choir would love to try again!",
    "vadsrijk.pp_leven.koor.einde.1": "The choir sings along! %s of the %s points, longest streak %s. ★☆☆",
    "vadsrijk.pp_leven.koor.einde.2": "What a choir! %s of the %s points, longest streak %s. ★★☆",
    "vadsrijk.pp_leven.koor.einde.3": "Goosebumps on your vads! %s of the %s points, longest streak %s. ★★★",
    "vadsrijk.pp_leven.koor.titel": "The Blub Choir",
    "vadsrijk.pp_leven.koor.titel.onder": "The whole Zangkom sings along",
    "vadsrijk.npc.q.pp_koortje.aanbod.1": "Will you lead the choir? Ask me to sing and stand in the lilac ring on the stage. The Blub that lights up is next: tap it while it glows.",
    _Q + "welkom.doel.1": "Make a wish: stand close to the Wensboom, on the little island in the lake",
    _Q + "oma.doel.0": "Look at 3 golden memories (right-click): under the Wensboom, on the Muisjesheuvels and behind a cheese stall on the Muisjesplein",
    _Q + "oma.bezig": "Three memories, squeak. Under the Wensboom, by the holes on the hills and behind a cheese stall. They are little golden frames.",
    _Q + "molen.doel.0": "Pick up 3 wooden spokes (right-click): inside the Muisjesmolen and behind two cheese stalls on the Muisjesplein",
    _Q + "thee.doel.0": "Pick up 4 teacups (right-click): each in front of the door of a teacup house in the Theewijkje",
    _Q + "vis.doel.0": "Catch a fish (right-click a bubbling spot, Fishing 48+): by Plopje's pier",
    _Q + "fruit.doel.0": "Pick Piepkers (right-click a berry bush, Gathering 50+) in the blossom orchard",
    _Q + "honing.doel.0": "Take honey (right-click a beehive, Gathering 50+) in the blossom orchard",
    _Q + "bad.doel.0": "Get into the water of the bubble bathhouse and lie still for 3 seconds (or ask Schuimbaard)",
    _Q + "hangmat.doel.0": "Stand next to a hammock in the holiday corner, still for 3 seconds (or ask Slofje)",
    _Q + "schaapjes.doel.0": "Pet a cloud sheep 3 times (right-click) on the Wolkenweide; the same one is fine, wait 3 seconds",
    _Q + "kraam2.doel.0": "Rock the cradle in the Kraamkamer: stand next to it and sneak 6 times (down, and up again)",
    _Q + "kraam3.doel.0": "Keep the bubble egg on the play meadow warm: stay right next to it for 15 seconds",
    _Q + "plonsje2.tekst": "Whoever is shy does not come for a chat. But for a snack, yes: a Piepkers from the blossom orchard (look in your Material Bag), Piepkaasje, "
                          "cheese nibbles or something you cooked yourself. Hold it in your hand, stand still at the Plonsjesrots and click Plonsje.",
    _Q + "plonsje2.doel.0": "Stand still at the Plonsjesrots with e.g. a Piepkers (blossom orchard/Material Bag) in your hand and right-click Plonsje",
    _Q + "plonsje2.doel.1": "Pet Plonsje (right-click with an empty hand)",
    _Q + "plonsje2.bezig": "A snack in your hand, stand still at the little rock, and click Plonsje. Then pet him with an empty hand. He loves a Piepkers, blub.",
    _Q + "eenhoorn1.doel.0": "Look at 4 hoofprints of flowers (right-click): from Madelief to the south-west of the flower fields",
    _Q + "eenhoorn2.doel.0": "Pet a Pluiseenhoorntje (right-click; sneak up to her) in the meadow west of the flower fields",
    _Q + "draakje1.tekst": "By day soap bubbles drift about at the back of the mushroom grove. Stipje thinks they are beautiful, but they pop on her nose.",
    _Q + "draakje1.doel.0": "Pop 3 soap bubbles (walk into them): by day, near the Bellendraakjes at the back of the mushroom grove",
    _Q + "draakje2.doel.0": "Walk to the Bellendraakje's nest, at the back of the mushroom grove",
    _Q + "draakje2.doel.1": "Pet a Bellendraakje (right-click) at the nest",
    _Q + "feetje1.doel.0": "Light 5 little lamps (right-click): 4 on the Wensboom island, 1 on the lily island",
    _Q + "feetje2.doel.0": "Pet a Glimfeetje (right-click): only in the evening and at night, near the Wensboom",
}

_EIGEN = {"pp_verrekijker"} | set(NPCS) | {q["id"] for q in QUESTS} | set(PLEK_POI)


def _mijn_sleutel(k):
    if k.startswith(Z):
        return True
    m = re.search(r'\.(pp_[a-z0-9_]+?)(?:\.|$)', k)
    return k.startswith(P) and m is not None and m[1] in _EIGEN


def _direct():
    d = os.path.join("src", "main", "resources", "data", "guhs")
    _schrijf(os.path.join(d, "vadsrijk", "npc", "quests_pp.json"), quests_json())
    for pad, obj in advancements().items():
        _schrijf(os.path.join(d, *pad.split("/")), obj)
    t = teksten()
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "lang", f"{taal}.json")
        data = _lees(p)
        for k in [k for k in data if _mijn_sleutel(k) and k not in t]:
            del data[k]
        data.update({**t, **EN} if taal == "en_us" else t)
        _schrijf(p, data)
    assets()
    print(f"vadsrijk_pp_leven: {len(QUESTS)} quests ({xp_totaal()} xp), {len(NPCS)} NPCs, {len(t)} texts")


if __name__ == "__main__":
    _direct()
