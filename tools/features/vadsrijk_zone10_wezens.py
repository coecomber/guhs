"""
Zone 10 De Holle Berg, slice wezens (Java: feature/vadsrijk/zone10/wezens: creatures, spawners, loot, sets, pets, the cast's own models).
Texts: Dutch, en_us the same Dutch (h.lang(key, v, v)); own lang prefix vadsrijk.zone10wezens.*, never a long dash.
The models, textures, animations, icons and worn looks come from tools/features/zone10_modellen.py (only when the concept folder is there).

Standalone (from the project root): PYTHONPATH="tools;tools/features" python -B tools/features/vadsrijk_zone10_wezens.py   (the texts only)
"""
import json
import os
import sys

try:
    from features import zone10_modellen as zm
except ImportError:                                   # (run as a script from the project root)
    sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
    from features import zone10_modellen as zm

Z = "vadsrijk.zone10wezens."

ENTITEITEN = {
    "grotvleermuis": "Grauwe Grotvleermuis", "kristalkruiper": "Kristalkruiper", "stofmot": "Stofmot", "boorkever": "Boorkever", "echootje": "Echootje",
    "rotsrol": "Rotsrol", "lavasalamander": "Lavasalamander", "persknecht": "Persknecht", "persknecht_stoker": "Persknecht-Stoker",
    "persknecht_stempelaar": "Persknecht-Stempelaar", "boorknecht": "Boorknecht", "lichtmotje": "Lichtmotje", "grauwe_druppel": "Grauwe Druppel",
    "grauw_gruisje": "Grauw Gruisje", "oude_bok": "Grauwe oude bok",
}
TIPS = {
    "grotvleermuis": "Ze komen met z'n drieën. Een schaduw op de grond met een rode cirkel = hij duikt: stap opzij. Paarse kegel = een piepgil: je beeld wiebelt even.",
    "kristalkruiper": "Rolt hij zich op in zijn schild? Van voren doe je dan bijna niks: loop om hem heen en sla van achteren. Drie rode strepen = splinters.",
    "stofmot": "Paarse cirkel = een stofwolk: daarin zie je even weinig. Hou je een lantaarn vast? Dan komen ze op je af.",
    "boorkever": "Hij boort de wand in en komt ergens anders boven: let op de rode cirkel waar de rots barst. Rode streep = hij stormt.",
    "echootje": "Het doet je laatste klap na, als licht en geluid. Dat doet geen pijn. Het zweeft weg en komt van een andere kant terug.",
    "rotsrol": "Stofspoor en een rode streep = hij rolt. Stap opzij en laat hem tegen de muur rollen: dan is hij duizelig en doe je dubbel.",
    "lavasalamander": "Oranje cirkels = lavadruppels. Blijf niet in de warme ring om hem heen staan.",
    "persknecht": "Rode cirkel onder je = hij drukt. Geraakt? Dan loop je even langzamer.",
    "persknecht_stoker": "Een oranje boog = een hete briket. Daarna blijft er even een warme plek liggen.",
    "persknecht_stempelaar": "Paarse cirkel = AFGEKEURD. Dan doe je even minder schade. Een vriendje haalt de stempel weg met een knuffel (rechtsklik op hem).",
    "boorknecht": "Rode kegel = zijn handboor draait. Ga opzij staan.",
    "lichtmotje": "Klein en snel. Paarse cirkel = hij blaast het licht uit.",
    "grauwe_druppel": "Grauwe vads die weglekt. Vrolijk hem op voor hij de leiding haalt!",
    "grauw_gruisje": "Een rollend steentje. Het botst tegen je op.",
    "oude_bok": "Hij is vredig tot je hem aanspreekt. Rode streep = een kopstoot.",
}
# what it says when it is cheered up (SPELEN10 1.1 first, then one or two of the same kind); every line = parts shown one after the other
AFLOOP = {
    "grotvleermuis": [["Warm! Jij bent warm!", "Mag ik op je hoofd?", "...Grapje. Een beetje."], ["*(hangt ondersteboven en giechelt)*", "Zo zie ik je lachen. Andersom."]],
    "kristalkruiper": [["*(zwaait met één schaar)*", "Ik broedde op een paddenstoel.", "Ik dacht dat het een ei was. Zeg het niet verder."],
                       ["Mijn schild is roze!", "Kijk dan. Kijk dan!"]],
    "stofmot": [["Negenhonderd jaar vlaggen gegeten.", "Ik heb nog steeds trek.", "In kleur."], ["*(gaat op een lantaarn zitten)*", "Hier blijf ik. Het is warm en het brandt niet."]],
    "boorkever": [["*(boort een hartje in de wand)*", "Mijn eerste gat dat iets betekent."], ["Ik boor nu alleen nog in kaas.", "Zachte kaas."]],
    "echootje": [["Jij-ij-ij bent lief-ief.", "Dat zeg ik na.", "Want het is waar-aar."], ["Dank je-je-je.", "Dat zei jij niet. Dat zei ik. Eerst."],
                 ["Mooi-ooi. Mooi weer-eer.", "In een berg. Grapje-apje."]],
    "rotsrol": [["*(rolt zich open en laat zijn buik kriebelen)*", "Ik rolde omdat ik niet kon stoppen.", "Nu lig ik. Dit is beter."], ["Plat liggen.", "Ik heb het uitgevonden."]],
    "lavasalamander": [["*(gaat op een warme steen liggen)*", "Warm genoeg was ik altijd.", "Gezellig nog nooit."], ["Ik ben roze!", "Roze is warm, maar dan van binnen."]],
    "persknecht": [["Plat is netjes!", "Plat is... *poef*"], ["Ik druk alleen!", "Ik heb nooit iets anders geleerd! *poef*"]],
    "persknecht_stoker": [["Het vuur moet aan!", "Waarom? Weet ik niet! *poef*"]],
    "persknecht_stempelaar": [["Goedgekeurd! Nee, af-...", "ik ben de stempel kwijt! *poef*"]],
    "boorknecht": [["Mijn boor plakt!", "Wie heeft er snoep... *poef*"]],
    "lichtmotje": [["Sorry.", "Licht is zo lekker."]],
    "grauwe_druppel": [["*(wordt roze)*", "Blub."]],
    "grauw_gruisje": [["*(rolt tevreden weg)*", "Tik."]],
    "oude_bok": [["Meeeh.", "Hoger is niet beter.", "Dat had iemand me eerder mogen zeggen."], ["*(mekkert zacht)*", "Naar beneden. Dat is het vak."]],
}
HUISDIEREN = {
    "mijnkanarie": ("Mijnkanarie", "Een vrij kanarietje met een piepklein mijnhelmpje. Zingt mee als er iemand in de buurt is. Sta je stil, dan slaapt hij in je hoed.",
                    "Een quest van Mijnwerker Piekeltje in Dieptal.", "Cooldownreductie +1,5 (hij zingt je vlugger)"),
    "lichtpitje": ("Lichtpitje", "Een gloeiend wormpje. Gloeit feller in het donker en kruipt naar je lantaarn als je er een vasthoudt.",
                   "Een quest van Kweekster Dauwtje in De Glimgrot.", "Nachtzicht onder de grond (hij geeft een beetje licht)"),
    "kristalslakje": ("Kristalslakje", "Een slakje met een huisje van roze kristal. Laat een glinsterspoortje achter en zingt soms een A. Vals.",
                      "Een quest van Hartwachtster Zoemtoon in De Kristalkathedraal.", "Elementweerstand +3 (zijn huisje is van kristal)"),
    "grotvleermuisje": ("Grotvleermuisje", "Piepklein en roze. Hangt ondersteboven aan je hoofd als je stilstaat. Pikt soms iets warms.",
                        "Een quest van Moeder Vlerk in De Glimgrot.", "Minder valschade (hij fladdert je op)"),
    "salamandertje": ("Salamandertje", "Roze en oranje. Ligt graag bij iets warms en zucht dan tevreden. Laat warme pootafdrukjes achter.",
                      "Een quest in De Grote Pers, aan de gracht.", "Heal-kracht +3 (hij houdt je warm)"),
}
FIGUREN = {
    "verzetsleider": "Verzetsleider", "smokkelaar": "Smokkelaar", "opa_gruis": "Oude mijnwerker", "smid": "Smid", "mika_opzichter": "Opzichter",
    "mika_boorploeg": "Boorploeg", "vluchteling": "Vluchteling", "vluchtelingkind": "Vluchtelingkind", "steenwacht": "Steenwacht", "mijnwerker0": "Mijnwerker",
    "mijnwerker1": "Mijnwerker", "verzetslid0": "Verzetslid", "verzetslid1": "Verzetslid", "glimvisser0": "Glimgrotvisser", "glimvisser1": "Glimgrotvisser",
    "drukduim": "Maarschalk Drukduim", "persknecht": "Persknecht", "galmvijf": "Echootje", "kristalreus": "De Kristalreus", "vlerk": "Moeder Vlerk",
}
SETS = {
    "stut": ("Stut", ["(2) Goed geschoord: Verdediging +17 en Vads +100", "(4) Eén, twee, hak: Kracht +15", "(6) Stut onder de hele berg: Schade tegen bazen +9%%"]),
    "smokkel": ("Smokkel", ["(2) Licht uit: Behendigheid +13", "(4) Snel roeien: Aanvalssnelheid +6%%", "(6) Nooit gezien: Kritiek +4%%"]),
    "zoem": ("Zoem", ["(2) Een A: Wijsheid +13", "(4) Het hart zoemt terug: Heal-kracht +15", "(6) Kristalstem: Elementschade +8%%"]),
    "bergwerk": ("Bergwerk", ["(2) Koper en kristal: Vads +150", "(4) Reuzenkracht: Schade tegen bazen +11%%"]),
    "mijnkoning": ("Mijnkoning", ["(2) Oude helm: Verdediging +19", "(4) Eén, twee, hak: elke 20 seconden doet je volgende klap 44%% meer"]),
    "persvilt": ("Persvilt", ["(2) Dik vilt: Vads +160", "(4) Zacht gedrukt: 6%% minder schade van bazen"]),
}
# two little lines per piece ("flavour"), in the tone of the Verzet
FLAVOUR = {
    "stuthelm": ["Het lampje gaat aan als je bukt.", "Gedeukt. Zo hoort het."], "stutschort": ["Leer met een zak voor een broodje.", "Er zit nog roet in. Van vroeger."],
    "stutbroek": ["Knieën extra dik. Voor het knielen.", "Knarst niet. Dat is een goed teken."], "stutlaarzen": ["Stevige neuzen.", "Gemaakt voor trappen, niet voor dansen. Dans toch."],
    "stutwanten": ["Breiwerk van Kommandant Knus.", "Er zit een gat in de duim. Expres."], "stutsjaal": ["Een stukje van de sjaal van veertig meter.", "Nog lang genoeg om te delen."],
    "smokkelpet": ["Klep omlaag, licht uit.", "Ruikt naar rivier."], "smokkelvest": ["Met zakken waar niemand van weet.", "Donkerblauw. Zwart is te opvallend."],
    "smokkelbroek": ["Geluidloos, zelfs op grind.", "Nat geweest. Droog geworden. Nog steeds goed."], "smokkellaarzen": ["Waterdicht. Bijna.", "Voor de steiger en terug."],
    "smokkelwanten": ["Om roeiriemen vast te houden.", "Er zit een lampje in de pink."], "smokkelsjaal": ["Hou hem voor je mond in de geul.", "Glimvissen vinden hem mooi."],
    "zoemhelm": ["Er zit een stemvorkje op.", "Tik ertegen. Hoor je dat? Een A."], "zoemschort": ["Roze kristalstof, zacht als wol.", "Zoemt een beetje als je loopt."],
    "zoemrok": ["Glinstert in het donker.", "Gemaakt om in te zingen."], "zoemlaarzen": ["Ze klinken bij elke stap.", "Een toon hoger als je rent."],
    "zoemwanten": ["Om kristallen mee te aaien.", "Warm van binnen."], "zoemsjaal": ["Een capeje van kristalstof.", "Zoemtoon draagt er ook een. Kleiner."],
    "kiezelring": ["Een gekerfd kiezeltje met een gezichtje.", "Het kijkt een beetje scheel. Dat hoort zo."], "kandijring": ["Ziet eruit als kristal. Smaakt naar aardbei.", "Niet opeten."],
    "lampketting": ["Drie lampjes aan een touwtje.", "Eentje doet het niet. Dat is de reservelamp."], "kristaloorbel": ["Een splintertje van de kathedraal.", "Zingt als het waait."],
    "touwarmband": ["Van het touw van een liftkooi.", "Houdt alles bij elkaar. Ook jou."],
    "bergwerkwanten": ["Met koperen knokkels.", "Er zit nog een boorkrul in."], "bergwerkcape": ["Een pleister van de Kristalreus, uitgerekt.", "Ruikt naar slaap."],
    "bergwerkarmband": ["Een moertje van de Huurworm.", "Ruikt naar kaas en olie."], "bergwerklaarzen": ["Ze trillen als er iets onder de grond woelt.", "Handig in Dieptal."],
    "mijnkoninghelm": ["Koper met een kristallamp.", "Kiezelbaard droeg hem driehonderd jaar. Hij is nog warm."],
    "mijnkoningschort": ["Met kleine gekerfde steentjes eraan.", "Ze rammelen als een liedje."], "mijnkoningwanten": ["Eén, twee, hak.", "Versleten op precies de goede plek."],
    "mijnkoninglaarzen": ["Ze kennen de weg naar beneden.", "En terug. Dat is belangrijker."],
    "persvilthelm_r": ["Vilt en ijzer, met een duimafdruk.", "Plat. Maar zacht plat."], "persviltjas_r": ["Dik genoeg tegen een pers.", "Bijna."],
    "persviltwanten_r": ["Grote duimen.", "Je kunt er toch iets mee vasthouden."], "persviltlaarzen_r": ["Ze stampen in de maat.", "Knars. Pardon."],
    "persvilthelm_j": ["Blauw vilt, licht als een veer.", "Met een duimafdrukje op de klep."], "persviltjas_j": ["Ritselt niet.", "Goed voor sluipen langs de meter."],
    "persviltwanten_j": ["Om een pijl mee te spannen.", "Of een postzak."], "persviltlaarzen_j": ["Zacht op de persvloer.", "De Persknechten horen je niet."],
    "persvilthelm_m": ["Lila vilt met een vingerhoedje.", "Iemand heeft er een bloemetje op geborduurd."], "persviltjas_m": ["Warm als een kom soep.", "Met een duimafdruk op de rug."],
    "persviltwanten_m": ["Om brieven mee te schrijven.", "Met een punt na elk woord."], "persviltlaarzen_m": ["Ze lopen vanzelf naar de kade.", "Daar zijn de koekjes."],
}
WAPEN_FLAVOUR = {
    "pikzwaard": ["Half houweel, half zwaard, helemaal verzet.", "Voor de ridder die eerst graaft en dan pas schrikt."],
    "mijnhamer": ["Eén, twee, BONK.", "Klopt de maat van het werklied."],
    "lorrieboog": ["Gespannen met een lorrieveer.", "Remmen is voor later."],
    "spijkerkruisboog": ["Klik. Vast. In de stut.", "Hamerteen maakte hem van een oude rail."],
    "zoemvork": ["Tik hem aan en alles zoemt mee.", "Een A. Altijd een A."],
    "kaarsvetstaf": ["Eén lampje is genoeg om te weten dat iemand aan je denkt.", "Brandt op kaarsvet. En hoop."],
}
TEKSTEN = {
    Z + "kleur": "De korst springt eraf!",
    Z + "zucht.0": "Zucht...",
    Z + "zucht.1": "Pfff, oké dan.",
    Z + "zucht.2": "Ik ga al, ik ga al.",
    Z + "opgerold": "*klik*",
    Z + "schild": "Tink! (van achteren slaan)",
    Z + "duizel": "Bonk. Sterretjes.",
    Z + "plat": "Platgedrukt!",
    Z + "stempel": "AFGEKEURD! Je doet even minder schade. Laat een vriendje je knuffelen (rechtsklik).",
    Z + "stempel.weg": "%s knuffelt de stempel van je af. GOEDGEKEURD.",
    Z + "set.hak": "Eén, twee, HAK!",
    Z + "bok.mekker": "MEEEH! Hoger! HOGER!",
    Z + "huisdier.sok": "Je Grotvleermuisje heeft iets warms gevonden: een sok. Hij is van jou. Denk je.",
    Z + "set.stukken": "Set: %s (%s/%s gedragen)",
    "entity.guhs.vr_zone10_huisdier": "Huisdier",
}


def teksten():
    t = dict(TEKSTEN)
    for k, nl in ENTITEITEN.items():
        t[f"entity.guhs.vr_zone10_mob_{k}"] = nl
        t[Z + f"tip.{k}.titel"] = nl
        t[Z + f"tip.{k}"] = TIPS[k]
    for k, regels in AFLOOP.items():
        for i, delen in enumerate(regels):
            for j, d in enumerate(delen):
                t[Z + f"afloop.{k}.{i}.{j}"] = d
    for k, (soort, nl, _k, _a) in zm.GEAR.items():
        t[f"item.guhs.vr_zone10_mob_{k}"] = nl
        t[f"vadsrijk.loot.{k}"] = nl
    for k, regels in FLAVOUR.items():
        for i, r in enumerate(regels):
            t[f"vadsrijk.loot.{k}.flavour.{i}"] = "\"" + r + "\""
    for k, w in zm.WAPENS.items():
        nl = w[0]
        t[f"item.guhs.vr_zone10_{k}"] = nl
        t[f"vadsrijk.loot.{k}"] = nl
        for i, r in enumerate(WAPEN_FLAVOUR[k]):
            t[f"vadsrijk.loot.{k}.flavour.{i}"] = "\"" + r + "\""
    for h, (naam, tekst, bron, altijd) in HUISDIEREN.items():
        t[f"vadsrijk.huisdier.{h}.naam"] = naam
        t[f"vadsrijk.huisdier.{h}.tekst"] = tekst
        t[f"vadsrijk.huisdier.{h}.bron"] = bron
        t[f"vadsrijk.huisdier.{h}.altijd"] = altijd
    for rol, nl in FIGUREN.items():
        t[f"entity.guhs.vr_zone10_npc_{rol}"] = nl
    for s, (naam, regels) in SETS.items():
        t[Z + f"set.{s}"] = naam
        for i, r in enumerate(regels):
            t[Z + f"set.{s}.{2 * (i + 1)}"] = r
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
    """Only the texts (the models: python -B tools/features/zone10_modellen.py)."""
    a = os.path.join("src", "main", "resources", "assets", "guhs")
    t = teksten()
    schrijf_lang(t, a)
    print(f"vadsrijk_zone10_wezens: {len(t)} texts")


if __name__ == "__main__":
    _direct()
