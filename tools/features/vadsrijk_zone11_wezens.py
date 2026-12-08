"""
Zone 11 Het Keizerrijk, slice wezens (Java: feature/vadsrijk/zone11/wezens: Uitgeholden, Mika's, the non-enemies, field bosses, spawners per player
freed, loot, sets, the Geefmandje, pets, the cast's own models).
Texts: Dutch, en_us the same Dutch (h.lang(key, v, v)); own lang prefix vadsrijk.zone11wezens.* and vadsrijk.zone11bazen.*, never a long dash.
The models, textures, animations and icons come from tools/features/zone11_modellen.py (only when the concept folder is there); the spawn spots
from tools/features/zone11_spawnplekken.py (run by hand: it may read the tiles).

Standalone (from the project root): PYTHONPATH="tools;tools/features" python -B tools/features/vadsrijk_zone11_wezens.py   (the texts only)
"""
import json
import os
import sys

try:
    from features import zone11_modellen as zm
except ImportError:                                   # (run as a script from the project root)
    sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
    from features import zone11_modellen as zm

Z = "vadsrijk.zone11wezens."
B = "vadsrijk.zone11bazen."

ENTITEITEN = {
    "holschaap": "Holschaap", "leegkraai": "Leegkraai", "pijpslang": "Pijpslang", "pluisspook": "Pluisspook", "posterschim": "Posterschim",
    "holhond": "Holhond", "holle_wachter": "Holle Wachter", "dorpsteller": "Dorpsteller", "pompknecht": "Pompknecht", "klerk": "Klerk",
    "stempelaar": "Stempelaar", "grijper": "Grijper",
}
FIGUREN = {"holle_guh": "Holle guh", "gegrepen_guh": "Gegrepen guh", "magere_blub": "Magere Blub", "mager_muisje": "Mager pieppiepmuisje"}
TIPS = {
    "holschaap": "Ze lopen in een kudde. Raak je er één, dan draaien ze allemaal. Een stofspoor met een rode streep = ze stormen: stap opzij. "
                 "Hun balk is een vulmeter: elke klap vult hem met kleur.",
    "leegkraai": "Rode cirkel onder je = hij duikt: stap weg. Paarse kegel = een stille kras: daarin kun je even geen vaardigheden gebruiken.",
    "pijpslang": "De buis rammelt = hij schiet eruit langs de rode streep. Gegrepen? Spring drie keer en je bent los.",
    "pluisspook": "Paarse cirkel = een stofwolk: daarin zie je even weinig. Blijf niet te dichtbij, hij zuigt een beetje aan je.",
    "posterschim": "Rode cirkel = hij plakt een poster op je: je doet even minder schade (een vriend knuffelt hem eraf: rechtsklik). "
                   "Paarse cirkel met letters = STIL: daar even geen vaardigheden.",
    "holhond": "Hij gromt = hij rent naar wie het verst staat en sleurt hem mee. Paarse kegel = VOLGENDE: hij blaft je terug.",
    "holle_wachter": "Rode halve cirkel = zijn schaalslag. Houdt hij zijn schaal op? Dan word je traag als je ervoor staat. Leg een gave uit je "
                     "Geefmandje in zijn schaal (rechtsklik): dan laat hij hem zakken en doe je dubbel.",
    "dorpsteller": "Hij telt je: één, twee, drie. Bij drie een tik en loop je even langzamer. Loop uit zijn zicht of sla hem eerder.",
    "pompknecht": "Rode kegel = zijn grote sleutel. Rode cirkel = hij draait een kraan open: daar komt stoom.",
    "klerk": "Een boog met een rode cirkel = een stapel formulieren. Stap uit de cirkel.",
    "stempelaar": "Paarse cirkel = AFGEKEURD: je doet even minder schade. Een vriend knuffelt de stempel weg (rechtsklik op hem).",
    "grijper": "Rode streep = zijn grijphaak: wie geraakt wordt, gaat naar hem toe. Leg een gave in zijn haak (rechtsklik met je Geefmandje, dichtbij): "
               "dan is hij even verbaasd en doe je dubbel.",
}
# what it says when it is filled (SPELEN11 1.1 first, then one of the same kind); a Mika's line ends in *poef*
AFLOOP = {
    "holschaap": [["Mèèè.", "Ik weet niet wat ik zei.", "Maar ik zei het zelf."], ["*(wordt dik en wollig)*", "Mèè. Ik ben een schaap.", "Ik had het kunnen weten."]],
    "leegkraai": [["*(spuugt een liedje uit dat wegfladdert)*", "Kra! Hier.", "Die was niet van mij."], ["Zwart en glimmend.", "Zo hoort een kraai.", "Kra."]],
    "pijpslang": [["Ik dacht dat ik de buis was.", "Ik ben een slang.", "Wat een opluchting."], ["*(krult zich op met bloemetjes op zijn rug)*", "Sssst. Ik geniet."]],
    "pluisspook": [["Ik kom helemaal uit Zwamzoet.", "Mag ik hier blijven?", "Het is hier zacht nu."], ["*(wordt wit als een kussen)*", "Hoe zacht ben ik?", "Precies."]],
    "posterschim": [["*(wordt een kindertekening)*", "Kijk! Ik ben een koe!"], ["*(plakt zichzelf op een muur)*", "Een zon. Met een gezichtje.", "Dat ben ik nu."]],
    "holhond": [["*(laat een stokje voor je voeten vallen)*", "Woef! Hier! Voor jou!", "Gewoon!"], ["*(kwispelt)*", "Geen nummer meer.", "Woef."]],
    "holle_wachter": [["*(gaat op de trede zitten, een bloem in zijn schaal)*", "...Zzz... vol...", "...zzz..."],
                      ["*(legt zijn schaal neer)*", "Halt.", "...Nee. Blijf maar. Gezellig."]],
    "dorpsteller": [["Eén! Twee!", "Ik ben de tel kwijt! *poef*"], ["Drie? Vier?", "Ik tel later wel verder! *poef*"]],
    "pompknecht": [["Pompen! Waarom?", "Weet ik niet! *poef*"], ["Kraan open! Kraan dicht!", "Kraan weg! *poef*"]],
    "klerk": [["Dit staat niet", "op mijn formulier! *poef*"], ["Dat moet u aanvragen!", "Bij... mij. Ik ga al. *poef*"]],
    "stempelaar": [["AFGE... GOED...", "Ik weet het niet meer! *poef*"], ["Mijn stempel!", "Waar is mijn stempel? *poef*"]],
    "grijper": [["Grijp! Grijp!", "...Hè? Er zit iets in. *poef*"], ["Ik heb iets vast!", "Wat moet ik nu? *poef*"]],
}
BUIG = ["U... u ziet er... gekleurd uit.", "Goedendag. Ik bedoel: goede dag. Een hele goede. Voor u.", "*(buigt zo diep dat zijn neus de grond raakt)* Pardon.",
        "Ik pomp niet meer. Ik zwaai. Kijk. *(zwaait verkeerd om)*"]
HUISDIEREN = {
    "bloeilammetje": ("Bloeilammetje", "Een wit lammetje met roze krulletjes en een madeliefje achter zijn oor. Waar het stilstaat, groeien even bloemetjes. "
                      "Blaat vals als jij springt.", "Van Herderin Bel, na De Uitgeholde Kudde.", "Vads +55 (het houdt je fris)"),
    "pompmuisje": ("Pompmuisje", "Een rond pieppiepmuisje met een kraantje als hoedje. Rent rondjes om je heen als jij rent. Sta je stil, dan draait het "
                   "aan zijn kraantje en komt er een druppel uit.", "Een quest van Pompwachter Lekje.", "Loopsnelheid +3%% (het rent je vooruit)"),
    "stempelpootje": ("Stempelpootje", "Een levend stempeltje op vier pootjes, met roze inkt. Stempelt hartjes achter je op de grond. Stempelt soms je schoen.",
                      "Een quest van Hoofdarchivaris Stilton.", "Verdediging +6 (het staat altijd voor je)"),
    "kleurvlekje": ("Kleurvlekje", "Een levende vlek verf met twee oogjes. Neemt de kleur aan van waar het op zit. Springt op je schouder als je stilstaat.",
                    "Een quest van Moeder Kwast.", "Elementschade +2%% (je spreuken krijgen kleur)"),
    "roze_maantje": ("Roze Maantje", "Een piepklein roze maantje met een guhgezichtje. Zweeft boven je hoofd en gloeit zacht in de nacht. Knippert als je "
                     "iets weggeeft.", "Na de thuiskomst: een schilfertje van het Oog, in de volle Schaal.", "Nachtzicht (het gloeit een beetje)"),
}
CAST = {
    "kaarsvet": "Kelderguh Kaarsvet", "ploeter": "Smokkelaarster Ploeter", "opa_zucht": "Opa Zucht", "tuitje": "Tuitje", "pikhouweel": "Ploegbaas Pikhouweel",
    "moeder_kwast": "Moeder Kwast", "nogsteeds": "Wachter Nogsteeds", "krabbel": "Hofschrijver Krabbel", "leerdammer": "Loketklerk Leerdammer",
    "edammer": "Dorpsteller Edammer", "mevrouw_volgende": "Mevrouw Volgende", "kind_verrekijker": "Kind met verrekijker", "bezette_guh": "Bezette guh",
    "mika_pompknecht": "Pompknecht", "mika_klerk": "Klerk", "mika_stempelaar": "Stempelaar", "mika_grijper": "Grijper", "mika_dorpsteller": "Dorpsteller",
}
SETS = {
    "verzet_r": ("Verzetsset (Ridder)", ["(2) Kaarsje op de muts: Verdediging +18 en Vads +110", "(4) Rode draad: Kracht +16",
                                         "(6) Eén lampje per kelder: Schade tegen bazen +9%%"]),
    "verzet_j": ("Verzetsset (Jager)", ["(2) Zacht gebreid: Behendigheid +14", "(4) Snel door de sloot: Aanvalssnelheid +6%%", "(6) Niemand ziet je: Kritiek +4%%"]),
    "verzet_m": ("Verzetsset (Magier)", ["(2) Warm van binnen: Wijsheid +14", "(4) Soep voor iedereen: Heal-kracht +16", "(6) Het kaarsje brandt: Elementschade +8%%"]),
    "bevrijder_r": ("Bevrijdersset (Ridder)", ["(2) Een sok als schild: Vads +150", "(4) Verf op de mouwen: Verdediging +20",
                                               "(6) Wie wil er nog: Schade tegen bazen +10%%"]),
    "bevrijder_j": ("Bevrijdersset (Jager)", ["(2) Een kleurvlek op de pijl: Kritiekschade +12%%", "(4) Lichtvoetig: Behendigheid +16",
                                              "(6) Rennen door de stad: Aanvalssnelheid +7%%"]),
    "bevrijder_m": ("Bevrijdersset (Magier)", ["(2) Een liedje in je hoofd: Cooldownreductie +3%%", "(4) Potje voor potje: Wijsheid +16",
                                               "(6) Alle kleuren tegelijk: Elementschade +9%%"]),
    "veldbazen": ("Veldbazenset", ["(2) Wol, ijzer, inkt en steen: Vads +170", "(4) Vier keer vol: Schade tegen bazen +12%%"]),
}
DEEL = {"muts": "muts", "trui": "trui", "broek": "broek", "laarzen": "laarzen", "wanten": "wanten", "sjaal": "sjaal", "hoed": "hoed", "jas": "jas",
        "handschoenen": "handschoenen", "cape": "cape", "kroon": "kroontje", "mantel": "mantel"}
KLAS = {"r": "Ridder", "j": "Jager", "m": "Magier"}
NAMEN_SET = {"verzetsset": "Verzets", "bevrijdersset": "Bevrijders"}
LOS = {
    "veldbazenset_wolcape": "Wolcape", "veldbazenset_buiswanten": "Buisijzeren wanten", "veldbazenset_inktring": "Inktring",
    "veldbazenset_steenlaarzen": "Steenlaarzen", "krijtring": "Krijtring", "pluisring": "Pluisring", "sleutelketting": "Kelderssleutelketting",
    "kleurpotoorbel": "Kleurpotoorbel", "feestlintje": "Feestlintje", "kelderzwaard": "Kelderzwaard", "pompsleutel": "Pompsleutel",
    "formulierboog": "Formulierboog", "stempelkruisboog": "Stempelkruisboog", "kleurkwast": "Kleurkwast", "liedjesstaf": "Liedjesstaf",
}
FLAVOUR = {
    "verzetsset": ["Gebreid bij kaarslicht, in een kelder.", "Er zit een rode draad doorheen. Niet verder vertellen."],
    "bevrijdersset": ["Verf op de mouwen. Expres.", "Met een sok als embleem. Een rode."],
    "veldbazenset_wolcape": ["Wol van Leegwol. Een beetje roze.", "Ruikt naar gras dat nog moet komen."],
    "veldbazenset_buiswanten": ["Van buisijzer met klinknagels.", "Ze knikken als je ze omdraait."],
    "veldbazenset_inktring": ["Roze inkt in een ringetje.", "Er staat GOED ZO op. Heel klein."],
    "veldbazenset_steenlaarzen": ["Steen van een vinger.", "Er groeit een bloemetje op de neus."],
    "krijtring": ["Een stukje roze krijt in een ring.", "Teken er een vlammetje mee."], "pluisring": ["Zacht als een kussen.", "Er zit een plukje pluis in."],
    "sleutelketting": ["Het sleuteltje van een kelderluik.", "Het past op alle luiken. Bijna."], "kleurpotoorbel": ["Een piepklein potje kleur.", "Elke dag een andere."],
    "feestlintje": ["Een lint van het Deelfeest.", "Nog een beetje kleverig van de taart."],
    "kelderzwaard": ["Gesmeed in een kelder, bij één lampje.", "Voor wie eerst beschermt en dan pas slaat."],
    "pompsleutel": ["Afgepakt van een Pompknecht.", "Hij draait nu de goede kant op."],
    "formulierboog": ["Gespannen met een formulier, opgerold.", "De pijlen hebben een staartje van papier."], "stempelkruisboog": ["Klik. GOEDGEKEURD.", "Elke pijl met een hartje erop."],
    "kleurkwast": ["Uit de potjes van Moeder Kwast.", "Waar hij komt, komt kleur."], "liedjesstaf": ["Het liedje van Mo zit erin.", "Neurie maar mee."],
}
TEKSTEN = {
    Z + "vol": "Vol!",
    Z + "stil": "STIL: hier kun je even geen vaardigheden gebruiken.",
    Z + "goed": "GOEDGEKEURD: je doet even meer schade!",
    Z + "knijp": "Gegrepen! Spring drie keer om los te komen.",
    Z + "knijp.los": "Los!",
    Z + "plak": "Er plakt een poster op je! Je doet even minder schade. Laat een vriend je knuffelen (rechtsklik).",
    Z + "afgekeurd": "AFGEKEURD! Je doet even minder schade. Laat een vriend je knuffelen (rechtsklik).",
    Z + "plak.weg": "%s knuffelt het van je af. GOEDGEKEURD.",
    Z + "leus": "MAGER IS MOOI",
    Z + "woef": "Woef!",
    Z + "volgende": "VOLGENDE!",
    Z + "afgifte": "Afgifte!",
    Z + "zakt": "...De schaal zakt.",
    Z + "dubbel": "Dubbel!",
    Z + "geteld": "Geteld!",
    Z + "grijper.he": "Hè?",
    Z + "geefmand.leeg": "Je Geefmandje is leeg. Vul hem bij een kamp of kampvuur.",
    Z + "geefmand.nieuw": "Je krijgt een Geefmandje: koekjes, sokken en bloemen om weg te geven. Bij elk kamp vul je hem weer bij.",
    Z + "geefmand.vol": "Je Geefmandje is weer vol.",
    Z + "geefmand.inhoud": "Koekjes %s, sokken %s, bloemen %s (eerst: %s)",
    Z + "geefmand.keuze": "Je geeft nu eerst: %s",
    Z + "geefmand.uitleg": "Rechtsklik op wie iets nodig heeft. Bukken + rechtsklik: kies wat je eerst geeft.",
    Z + "gave.koekje": "een koekje", Z + "gave.sok": "een sok", Z + "gave.bloem": "een bloem",
    Z + "voer.al.holle_guh": "Hij staat niet meer in de rij. Hij neuriet zacht.",
    Z + "voer.al.gegrepen_guh": "Hij heeft al gegeten. Hij zwaait door de tralies.",
    Z + "voer.al.magere_blub": "Deze Blub is al rond. Blub.",
    Z + "voer.al.mager_muisje": "Dit muisje is al rond. Piep.",
    Z + "voer.niks": "Je hebt niks om te geven. Een Geefmandje krijg je bij een kamp (of in je tas als je het Keizerrijk in komt).",
    Z + "voer.wacht": "Wacht even. Hij moet het eerst snappen.",
    Z + "voer.geen.koekje": "Je hebt geen koekje meer. Vul je Geefmandje bij een kamp.",
    Z + "voer.geen.sok": "Je hebt geen sok meer. Vul je Geefmandje bij een kamp.",
    Z + "voer.holle_guh.koekje": "Je geeft de holle guh een koekje. ...Niks.",
    Z + "voer.holle_guh.sok": "Je geeft hem een sok. ...Niks.",
    Z + "voer.holle_guh.neurie": "Je neuriet een liedje. Zijn hoofd draait. Er kruipt kleur in hem.",
    Z + "huisdier.schoen": "Je Stempelpootje heeft je schoen gestempeld. Er staat GOED ZO op.",
    Z + "set.stukken": "Set: %s (%s/%s gedragen)",
    "entity.guhs.vr_zone11_huisdier": "Huisdier",
    "item.guhs.vr_zone11_geefmandje": "Geefmandje",
}
VOER_ZIN = {
    "holle_guh": ["...Hè? Waar sta ik? In een rij? Waarvoor?", "Een liedje. Dat kende ik. Van vroeger.", "Ik heb het warm. Van binnen. Raar."],
    "gegrepen_guh": ["Een koekje! Door de tralies!", "Dank je. Ik had niks meer.", "Rond! Ik pas haast niet meer in de kooi. Fijn."],
    "magere_blub": ["Blub!", "*(wordt rond en springt)*", "Bluuub."],
    "mager_muisje": ["Piep!", "*(wordt rond en draait een rondje)*", "Piep piep!"],
}

# ---- the field bosses --------------------------------------------------------------------------------------------------------------------
BAZEN = {
    "kudde": ("De Uitgeholde Kudde", "Leegwol en zijn twaalf Holschapen",
              "Vul schapen tot er nog maar zes om Leegwol staan: dan kun je hem raken. Rode streep = de kudde stormt. Onder 60%%: luid de herdersbel aan het hek. "
              "Onder 25%%: volg zijn gloeiende hoorns."),
    "grote_pomp": ("De Grote Pomp", "De grootste jaknikker van het Keizerrijk",
                   "Ja... ja... ja: waar de schaduw valt, slaat de kop neer. Draai de vier kranen dicht (rechtsklik en blijf staan). Onder 60%%: vrolijk de "
                   "Grauwe Druppels op voor ze bij de slurf zijn. Onder 25%%: stop een bloem uit je Geefmandje in elk gloeiend lek."),
    "stempelkolos": ("De Stempelkolos", "De reuzenstempel van het Stempelpaleis",
                     "Rood vlak = de stempel valt. Op AFGEWEZEN kun je even geen vaardigheden gebruiken, op GOEDGEKEURD doe je meer schade. Onder 60%%: rol een "
                     "inktkussen onder de stempel (rechtsklik). Onder 25%%: leg een koekje op een lessenaar."),
    "vingerwacht": ("De Vingerwacht", "Vijf grauwe beelden van de Vingers",
                    "De beelden komen een voor een tot leven, elk met één beweging: de Pink, de Ringvinger, de Lange-Vinger, de Wijsvinger en als laatste "
                    "de Duim. Hun eerste beweging is altijd de zachte."),
}
DOELEN = {"kudde_schaap": "Holschaap", "kudde_herdersbel": "Herdersbel", "grote_pomp_kraan": "Kraan", "grote_pomp_druppel": "Grauwe Druppel",
          "grote_pomp_lek": "Gloeiend lek", "stempelkolos_inktkussen": "Inktkussen", "stempelkolos_lessenaar": "Lessenaar",
          "vingerwacht_beeld": "Beeld", "vingerwacht_sokkel": "Sokkel"}
FASEN = {"kudde": ("De Herder", "Leeg"), "grote_pomp": ("Zuigen", "Overdruk"), "stempelkolos": ("Inkt", "Formulier Nul")}
BAZEN_TEKSTEN = {
    "kudde.immuun": "Er staan te veel schapen om Leegwol heen. Vul eerst schapen.",
    "kudde.schaap_vol": "Een schaap stapt uit de kudde! Nog %s leeg.",
    "kudde.bel": "*TINGELING* De helft van de kudde loopt naar de bel!",
    "kudde.fase2": "De Herder", "kudde.fase2.onder": "Luid de herdersbel aan het hek!",
    "kudde.herder": "Mèèè. Allemaal. Bij mij. Een muur van wol.",
    "kudde.fase3": "Leeg", "kudde.fase3.onder": "Volg de hoorns!",
    "kudde.leeg": "...",
    "kudde.weg": "Mèè. Niemand. Dan ga ik grazen. Op niks.",
    "kudde.vol.1": "*(Leegwol wordt een dikke witte ram met roze hoorns)* MÈÈÈ!",
    "kudde.vol.2": "*(de hele kudde blaat tegelijk, allemaal vals; Herderin Bel huilt)*",
    "kudde.klaar": "De kudde is vol! Er blijft een lammetje achter bij Herderin Bel.",
    "pomp.ja": "Ja.",
    "pomp.kraan": "Je draait aan de kraan... blijf staan!",
    "pomp.kraan.bezig": "Kraan dicht: %s%%",
    "pomp.kraan.dicht": "Kraan dicht! (%s van %s) De pomp wordt trager.",
    "pomp.geen_bloem": "Je hebt geen bloem in je Geefmandje.",
    "pomp.druppel_binnen": "Een Grauwe Druppel is in de slurf gekropen. De pomp knikt tevreden.",
    "pomp.druk_weg": "Het ruikt naar lente. De druk zakt!",
    "pomp.gruyere_kijkt": "Wat ruikt hier zo? Even kijken... *(Gruyère steekt zijn hoofd uit de cabine)*",
    "pomp.fase2": "Zuigen", "pomp.fase2.onder": "Vrolijk de Grauwe Druppels op!",
    "pomp.zuigen": "JA. JA. Meer. Alles. JA.",
    "pomp.fase3": "Overdruk", "pomp.fase3.onder": "Een bloem in elk lek!",
    "pomp.overdruk": "Ja ja ja ja ja ja JA",
    "pomp.weg": "Ja. ...Ja? Nee? Ja.",
    "pomp.nee": "*(de kop stopt bovenaan en knikt nog één keer)* ...Nee.",
    "pomp.gruyere": "Mijn plan was WATERDICHT! *(er spuit water uit een gat in zijn plan)* ...*poef*",
    "pomp.klaar": "De Grote Pomp staat stil. Er komt een vogeltje op de kop zitten.",
    "kolos.afgewezen": "AFGEWEZEN", "kolos.goedgekeurd": "GOEDGEKEURD",
    "kolos.vast": "Het inktkussen! De stempel zit vast!",
    "kolos.geen_koekje": "Je hebt geen koekje in je Geefmandje.",
    "kolos.aarzel": "De stempel aarzelt. Hij weet niet hoe hij een koekje moet afwijzen.",
    "kolos.fase2": "Inkt", "kolos.fase2.onder": "Rol een inktkussen onder de stempel!",
    "kolos.inkt": "*BONK* *(de stempel duikt in het inktkussen)*",
    "kolos.fase3": "Formulier Nul", "kolos.fase3.onder": "Een koekje op een lessenaar!",
    "kolos.formulier_nul": "AFGEWEZEN AFGEWEZEN AFGEWEZEN",
    "kolos.weg": "*BONK* *(niemand meer om af te wijzen)*",
    "kolos.hartje": "♥",
    "kolos.stilton": "Hoofdarchivaris Stilton: Ik laat het zitten.",
    "kolos.klaar": "De Stempelkolos stempelt hartjes. Op de vloer. Op de muur. Op Stilton.",
    "vingerwacht.beeld.pink": "De Pink", "vingerwacht.beeld.pink.onder": "Capezwier: stap uit de draaiende cirkel!",
    "vingerwacht.beeld.ringvinger": "De Ringvinger", "vingerwacht.beeld.ringvinger.onder": "Ringschop: let op de rollende ringen!",
    "vingerwacht.beeld.lange_vinger": "De Lange-Vinger", "vingerwacht.beeld.lange_vinger.onder": "Kaastoeter: spring over de soldaatjes!",
    "vingerwacht.beeld.wijsvinger": "De Wijsvinger", "vingerwacht.beeld.wijsvinger.onder": "Stilte: blijf uit het dode terrein!",
    "vingerwacht.beeld.duim": "De Duim", "vingerwacht.beeld.duim.onder": "Plet: uit de grote cirkel!",
    "vingerwacht.op.pink": "*(een stenen pink komt tot leven)* Nee nee, ik kan het uitleggen!",
    "vingerwacht.op.ringvinger": "*(de stenen ringvinger rekt zich uit)* Kijk waar ze vallen, schat.",
    "vingerwacht.op.lange_vinger": "*(de lange vinger salueert)* Eenenveertig! Ten aanval!",
    "vingerwacht.op.wijsvinger": "*(de wijsvinger wijst)* Daar. En daar.",
    "vingerwacht.op.duim": "Ik. Plet. Jou.",
    "vingerwacht.zacht.pink": "De Pink aarzelt: ...die cape heb ik niet meer.",
    "vingerwacht.zacht.ringvinger": "De ringen worden sterretjes. Ze wijzen je de weg.",
    "vingerwacht.zacht.lange_vinger": "Er marcheren er maar vier. Het leger was kleiner dan hij zei.",
    "vingerwacht.zacht.wijsvinger": "De Wijsvinger wijst één keer naar de lucht in plaats van naar jou.",
    "vingerwacht.zacht.duim": "De Duim houdt één keer iets vast in plaats van te pletten.",
    "vingerwacht.cape": "...die cape heb ik niet meer.",
    "vingerwacht.bloem": "*(de Duim houdt een stenen bloem vast)*",
    "vingerwacht.woord.ik": "IK.", "vingerwacht.woord.plet": "PLET.", "vingerwacht.woord.jou": "JOU.",
    "vingerwacht.weg": "*(de beelden worden weer stil)*",
    "vingerwacht.vol": "*(uit elk beeld groeit een bloem, uit een barst)*",
    "vingerwacht.klaar": "Alle vijf staan stil. Uit de Duim groeit de grootste bloem. Nogsteeds: Zelfs uit de Duim. Vooral uit de Duim.",
    "loot.guhddelijk": "%s vond een Guhddelijk stuk: %s!",
}
BAAS_ITEMS = {   # type: (Dutch name, flavour)
    "zone11_baas_wolplukje": ("Plukje Wol", "Een beetje roze. Hij ruikt naar gras dat nog moet komen."),
    "zone11_baas_herdersstaf": ("Herdersstaf", "Met een koebel aan de krul. Ze komen nu wel als je belt."),
    "zone11_baas_jaknikker": ("Jaknikker", "Een knikkende kop op een steel. Ja. Ja. JA."),
    "zone11_baas_knikmoer": ("Knikmoer", "Moer. Hij knikt als je hem omdraait."),
    "zone11_baas_stempelkussen": ("Stempelkussen", "Roze. Als je erop drukt, staat er GOED ZO."),
    "zone11_baas_goedzokruisboog": ("Goed-Zo-kruisboog", "Elke pijl een stempel. Elke stempel een hartje."),
    "zone11_baas_wijsvingerzwaard": ("Wijsvingerzwaard", "Hij wijst naar niks meer. Alleen naar wat je moet raken."),
    "zone11_baas_vingersteentje": ("Vingersteentje", "Steentje van een vinger. Hij wijst naar niks meer."),
}
TROFEEEN = {"kudde": "Kuddekleedje", "grote_pomp": "Knikpompje", "stempelkolos": "Hartjesstempel", "vingerwacht": "Vijf Vingers"}


def teksten():
    t = dict(TEKSTEN)
    for k, nl in ENTITEITEN.items():
        t[f"entity.guhs.vr_zone11_mob_{k}"] = nl
        t[Z + f"tip.{k}.titel"] = nl
        t[Z + f"tip.{k}"] = TIPS[k]
    for k, nl in FIGUREN.items():
        t[f"entity.guhs.vr_zone11_figuur_{k}"] = nl
        for i, z in enumerate(VOER_ZIN[k]):
            t[Z + f"voer.zin.{k}.{i}"] = z
    for k, regels in AFLOOP.items():
        for i, delen in enumerate(regels):
            for j, d in enumerate(delen):
                t[Z + f"afloop.{k}.{i}.{j}"] = d
    for i, z in enumerate(BUIG):
        t[Z + f"buig.{i}"] = z
    for h, (naam, tekst, bron, altijd) in HUISDIEREN.items():
        t[f"vadsrijk.huisdier.{h}.naam"] = naam
        t[f"vadsrijk.huisdier.{h}.tekst"] = tekst
        t[f"vadsrijk.huisdier.{h}.bron"] = bron
        t[f"vadsrijk.huisdier.{h}.altijd"] = altijd
    for rol, nl in CAST.items():
        t[f"entity.guhs.vr_zone11_npc_{rol}"] = nl
    for s, (naam, regels) in SETS.items():
        t[Z + f"set.{s}"] = naam
        for i, r in enumerate(regels):
            t[Z + f"set.{s}.{2 * (i + 1)}"] = r
    # gear: the sets per class, the loose pieces, the weapons
    for basis in zm.alle_stukken():
        set_, rest = None, basis
        for s in NAMEN_SET:
            if basis.startswith(s + "_"):
                set_, rest = s, basis[len(s) + 1:]
        if set_:
            deel, k = rest.rsplit("_", 1)
            nl = f"{NAMEN_SET[set_]}{DEEL[deel]} ({KLAS[k]})"
            fl = FLAVOUR[set_]
        else:
            nl = LOS[basis]
            fl = FLAVOUR[basis]
        t["item.guhs." + zm.item_pad(basis)] = nl
        t["vadsrijk.loot." + basis] = nl
        for i, r in enumerate(fl):
            t[f"vadsrijk.loot.{basis}.flavour.{i}"] = "\"" + r + "\""
    # the field bosses
    for k, (naam, onder, tip) in BAZEN.items():
        t[f"entity.guhs.vr_zone11_baas_{k}"] = naam
        t[B + f"baas.{k}"] = naam
        t[B + f"baas.{k}.onder"] = onder
        t[B + f"tip.baas_{k}.titel"] = naam
        t[B + f"tip.baas_{k}"] = tip
    for k, (f2, f3) in FASEN.items():
        t[f"vadsrijk.kern.beleving.fase.vr_zone11_baas_{k}.2"] = "Fase 2: " + f2
        t[f"vadsrijk.kern.beleving.fase.vr_zone11_baas_{k}.3"] = "Fase 3: " + f3
    for i, n in enumerate(["De Ringvinger", "De Lange-Vinger", "De Wijsvinger", "De Duim"]):
        t[f"vadsrijk.kern.beleving.fase.vr_zone11_baas_vingerwacht.{i + 2}"] = n
    for k, nl in DOELEN.items():
        t[f"entity.guhs.vr_zone11_baas_{k}"] = nl
    for k, v in BAZEN_TEKSTEN.items():
        t[B + k] = v
    for typ, (naam, fl) in BAAS_ITEMS.items():
        t["item.guhs.vr_" + typ] = naam
        t["vadsrijk.loot." + typ] = naam
        t["vadsrijk.loot." + typ + ".flavour.0"] = "\"" + fl + "\""
    for b, naam in TROFEEEN.items():
        t[f"item.guhs.vr_zone11_baas_trofee_{b}"] = naam
    for k, v in t.items():
        assert "—" not in v and "–" not in v, k
    return t


def build(h):
    zm.modellen(h.A)
    zm.iconen(h.A, h.w)
    zm.uiterlijken(h.A, h.w)
    for k, v in teksten().items():
        h.lang(k, v, v)   # (en_us gets the same Dutch)


def schrijf_lang(t, a=os.path.join("src", "main", "resources", "assets", "guhs")):
    """Merge texts into nl_nl and en_us (the same Dutch), keeping the file's own format."""
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(a, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            data = json.load(f)
        data.update(t)
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, ensure_ascii=False, indent=2)
            f.write("\n")


def _direct():
    """Only the texts (the models: python -B tools/features/zone11_modellen.py)."""
    a = os.path.join("src", "main", "resources", "assets", "guhs")
    t = teksten()
    schrijf_lang(t, a)
    print(f"vadsrijk_zone11_wezens: {len(t)} texts")


if __name__ == "__main__":
    _direct()
