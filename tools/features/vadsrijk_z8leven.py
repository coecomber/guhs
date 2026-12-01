"""
Zone 8 Het Ridderrijk, slice leven (Java: feature/vadsrijk/zone8/leven, ambacht/Zone8Haken, stadsleven/Ridders, geluid/GeluidPlan).

  - sounds.json (add-only): 7 area themes, 12 town tunes, 8 boss themes + last-phase loops + fanfares, Brie out of tune, the raid's
    gallop, the finale film, a stinger, 2 beds + their now-and-then sounds, the towns' sounds;
  - the texts: town names, newspapers, gossip per order, guards, crowd, the gathering groups, the recipes and the knights' deco;
  - the 8 deco blocks (models on vanilla textures).
The OGGs are committed; make them with (SoundFont GeneralUser GS: GUHS_SF2, see maak_muziek.py)
  python tools/vadsrijk/geluid/maak_muziek.py ridder z8_ reus draak deurwachters kruimels harnas stempel streng brie
  python tools/vadsrijk/geluid/ridderrijk_sfeer.py
Texts: Dutch, en_us the same Dutch. Standalone from the project root:  PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_z8leven.py
"""
import json
import os

A = os.path.join("src", "main", "resources")
SND = os.path.join(A, "assets", "guhs", "sounds", "vadsrijk")
L = "vadsrijk.z8leven."
STEDEN = ["z8_hert", "z8_zwaan", "z8_beer", "z8_das", "z8_veld", "z8_driesprong"]

GEBIED = ["ridder_velden", "ridder_velden_nacht", "ridder_hertenbos", "ridder_kust", "ridder_kroonheuvel", "ridder_jachtbos", "ridder_dassenland"]
BAZEN = ["reus", "draak", "deurwachters", "kruimels", "harnas", "stempel", "streng", "brie"]
STINGERS = ["ridderslag"]
BEDDEN = ["toernooi", "burcht"]
LOS = {"vaandel": 3, "hoefjes": 3, "verhoorn": 3, "klink": 3, "juich": 3, "meeuw": 3, "klonk": 3, "tandwiel": 3, "vogel": 4, "belletje": 3, "golf": 2, "kraak": 2}


def f(soort, w=1, vol=1.0, pitch=1.0):
    return [{"name": f"guhs:vadsrijk/sfeer/{soort}_{i}", "weight": w, "volume": vol, "pitch": pitch} for i in range(1, LOS[soort] + 1)]


def guh(nrs, w=1, vol=0.5, pitch=1.1):
    return [{"name": f"guhs:guh_ambient{n}", "weight": w, "volume": vol, "pitch": pitch} for n in nrs]


def ev(naam, w=1, vol=1.0, pitch=1.0):
    return {"name": naam, "type": "event", "weight": w, "volume": vol, "pitch": pitch}


SFEER = {
    "toernooi": f("juich", 2, 0.35) + f("hoefjes", 2, 0.35) + f("vaandel", 2, 0.4) + f("verhoorn", 1, 0.3),
    "burcht": f("kraak", 2, 0.4) + f("tandwiel", 2, 0.35) + f("klink", 1, 0.3),
}
STAD_SFEER = {
    "z8_hert": f("vogel", 3, 0.4) + f("vaandel", 2, 0.3) + guh([3], 1, 0.15, 0.9) + [ev("minecraft:block.azalea_leaves.step", 2, 0.4, 0.8)],
    "z8_zwaan": f("belletje", 3, 0.35) + f("golf", 2, 0.3) + f("vogel", 1, 0.35) + guh([5, 9], 1, 0.35, 1.25),
    "z8_beer": f("meeuw", 2, 0.35) + f("golf", 2, 0.35) + f("juich", 1, 0.25, 0.85) + guh([2, 7, 12], 3, 0.5, 0.9) + [ev("minecraft:block.bell.use", 1, 0.15, 0.8)],
    "z8_das": f("klink", 3, 0.35) + f("tandwiel", 2, 0.22, 0.8) + f("klonk", 1, 0.2) + [ev("minecraft:block.iron_door.close", 1, 0.12, 1.4)],
    "z8_veld": f("juich", 3, 0.45) + f("hoefjes", 2, 0.45) + f("vaandel", 2, 0.45) + f("verhoorn", 1, 0.35) + guh([2, 5, 9, 12], 3, 0.5, 1.15),
    "z8_driesprong": f("klonk", 2, 0.35) + f("hoefjes", 2, 0.4) + f("vaandel", 1, 0.35) + f("verhoorn", 1, 0.2) + guh([2, 5, 7, 9], 3, 0.5, 1.1),
}


def muziek(pad, stroom=True):
    s = {"name": f"guhs:vadsrijk/muziek/{pad}"}
    if stroom:
        s["stream"] = True
    return {"sounds": [s]}


def sounds(d):
    for t in GEBIED:
        d[f"vr.geluid.gebied.{t}"] = muziek(f"gebied/{t}")
    for b in BAZEN:
        d[f"vr.geluid.baas.{b}"] = muziek(f"baas/{b}")
        d[f"vr.geluid.baas.{b}_fase"] = muziek(f"baas/{b}_fase")
        d[f"vr.geluid.fanfare.{b}"] = muziek(f"fanfare/{b}", False)
    d["vr.geluid.baas.brie_vals"] = muziek("baas/brie_vals")
    d["vr.z8raid.muziek.achtervolging"] = muziek("baas/ridder_galop")
    d["vr.z8leven.film.finale"] = muziek("film/ridder_finale")
    d["vr.z8leven.juich"] = {"sounds": f("juich", 1, 0.9)}
    for s in STINGERS:
        d[f"vr.geluid.stinger.{s}"] = muziek(f"stinger/{s}", False)
    for b in BEDDEN:
        d[f"vr.geluid.bed.{b}"] = {"sounds": [{"name": f"guhs:vadsrijk/sfeer/bed_{b}"}]}
        d[f"vr.geluid.sfeer.{b}"] = {"sounds": SFEER[b]}
    for s in STEDEN:
        for n in (1, 2):
            d[f"vr.stad.muziek.{s}_{n}"] = muziek(f"stad/{s}_{n}")
        d[f"vr.stad.sfeer.{s}"] = {"sounds": STAD_SFEER[s]}


def bestanden():
    l = [os.path.join("muziek", "gebied", t) for t in GEBIED]
    l += [os.path.join("muziek", "baas", b + x) for b in BAZEN for x in ("", "_fase")] + [os.path.join("muziek", "baas", x) for x in ("brie_vals", "ridder_galop")]
    l += [os.path.join("muziek", "fanfare", b) for b in BAZEN] + [os.path.join("muziek", "stinger", s) for s in STINGERS]
    l += [os.path.join("muziek", "film", "ridder_finale")] + [os.path.join("muziek", "stad", f"{s}_{n}") for s in STEDEN for n in (1, 2)]
    l += [os.path.join("sfeer", "bed_" + b) for b in BEDDEN] + [os.path.join("sfeer", f"{s}_{i}") for s, n in LOS.items() for i in range(1, n + 1)]
    return l


def controleer():
    mis = [p for p in bestanden() if not os.path.exists(os.path.join(SND, p + ".ogg"))]
    if mis:
        raise SystemExit(f"vadsrijk_z8leven: sounds missing: {mis}")


# ---- texts -------------------------------------------------------------------------------------------------------------------------
T = {}


def t(k, v):
    assert k not in T and "—" not in v and "–" not in v, (k, v)
    T[k] = v


def rij(k, *regels):
    for i, r in enumerate(regels):
        t(f"{k}.{i}", r)


NAMEN = {"z8_hert": ("De Hertenburcht", "Het Fluisterblaadje van de Hert"), "z8_zwaan": ("De Zwanenburcht", "Het Rijmende Pluizenblaadje"),
         "z8_beer": ("De Berenburcht", "Het Dikke Pluizenblaadje"), "z8_das": ("De Dassenburcht", "Het Officiële Mededelingenblad"),
         "z8_veld": ("het toernooiveld", "Het Toernooiblaadje"), "z8_driesprong": ("De Driesprong", "Het Driesprongse Pluizenblaadje")}
NIEUWS = {
    "z8_hert": ["(zacht) Er is nieuws. Het is stil nieuws. Meer staat er niet.",
                "Wachter blijft met zijn gewei in een tak hangen. Tak heeft er geen bezwaar tegen.",
                "Boogschutter raakt de roos. Roos raakt beledigd. Er wordt bemiddeld.",
                "Vliegbaan twee is geolied. Wie nu gaat, komt eerder aan dan hij vertrekt.",
                "De Stille Boom heeft vannacht iets gezegd. Niemand was er. Dat is juist het mooie.",
                "Gevonden: eikelknabbel. Verloren: eikelknabbel. Vermoedelijk dezelfde, vermoedelijk op."],
    "z8_zwaan": ["Een zwaan zwom een rondje, een gast zwom een stuk. De gast werd wat natter. De zwaan had geluk.",
                 "Te huur in de hals, met uitzicht op meer: een kamer met echo, echo, en meer.",
                 "De kok zocht een rijmwoord op zilveruisoep. Hij zoekt nog. De soep is nu koud. Het is troep.",
                 "De balletles van heden gaat door in de regen. Wie uitglijdt, glijdt sierlijk. Daar is niemand tegen.",
                 "Gevonden: één veer, en hij kietelt enorm. Af te halen bij Satijn, in de kleinste vorm.",
                 "Het weer voor de morgen: wat wolk en wat zon. Het rijmt niet, maar zo is het weer, pardon."],
    "z8_beer": ["SOEP is vandaag met balletjes. Gisteren ook. Morgen ook. Het gaat goed met het land.",
                "Wachter houdt de kettingbrug tegen met zijn buik. Brug komt zijn excuses aanbieden.",
                "VERMIST: één worst. Verdachte: iedereen. De zaak is gesloten wegens trek.",
                "Vuurtoren schijnt weer. Wachter Branding meldt: hij deed het licht aan. Hij deed het uit. Hij deed het aan.",
                "Meeuw steelt boterham. Meeuw brengt boterham terug. Er zat sla op.",
                "Katapult test nieuwe vlucht. Passagier landt in de slaapzaal en wordt meteen ingestopt."],
    "z8_das": ["Er is geen nieuws. Er is nooit nieuws. Wij verzoeken u daar tevreden over te zijn.",
               "Het gras is 3,0 centimeter. Het was 3,1. De verantwoordelijke spriet is gewaarschuwd.",
               "De gordijnen zijn gestreken. Daarna zijn de plooien gestreken. Daarna is het strijkijzer gestreken.",
               "Het hek gaat open om acht uur. Het hek gaat dicht om acht uur. Wees op tijd.",
               "Rectificatie: in het vorige nummer stond een grapje. De komma is ontslagen.",
               "Een buurvrouw meent dat het kasteel gisteren verder naar links stond. Het kasteel heeft geen commentaar."],
    "z8_veld": ["Scheidsrechter Uilke valt in slaap bij 0-0. Wordt wakker bij 0-0. Noemt het een spannende wedstrijd.",
                "Reuzentaart groeit vannacht weer aan. Wetenschappers nemen nog een hapje, voor het onderzoek.",
                "Zeepkist zonder rem wint. Zeepkist met rem staat nog boven.",
                "Trompetje kondigt een ridder aan als 'een wandelend kussen'. Ridder is ontroerd.",
                "Pijl raakt tribune. Tribune juicht. Pijl voelt zich gezien.",
                "Verloren op de steekspelbaan: één evenwicht. Vinder mag het houden."],
    "z8_driesprong": ["Een paard is hier gisteren iemand tegengekomen. Het was dezelfde als eergisteren.",
                      "Schilderes Verfje verft een schild met een boterham. Schild ruikt nu naar kaas.",
                      "Veertig bedden gereserveerd in De Dubbele Kin. Alle gasten slapen op hun rug en op de maat.",
                      "Smid Deukje slaat een deuk uit een deuk. Er zit nu een bobbel in. Vahoeg.",
                      "Postguh Hinkepoot bezorgt een brief op drie adressen. De brief is moe.",
                      "Nachtmarkt vanavond op het plein. Wie slaapt, mist knabbels. Wie wakker is, ook, maar dan op."],
}
for _s, (_n, _k) in NAMEN.items():
    t("vadsrijk.stadsleven.stad." + _s, _n)
    t("vadsrijk.uritme.stad." + _s, _n)
    t("vadsrijk.uritme.krant.titel." + _s, _k)
    for _i, _r in enumerate(NIEUWS[_s], 1):
        t(f"vadsrijk.uritme.krant.nieuws.{_s}.{_i}", _r)

rij("vadsrijk.stadsleven.roddel.z8",
    "Ze zeggen dat het toernooi al driehonderd jaar bezig is. Ik heb nog steeds geen programma.",
    "Dat beeld op de heuvel in het noorden, dat kreunt als er niemand naast zit. Denk ik. Ik zat er niet naast.",
    "Mijn neef wilde ridder worden. Hij bukte voor de helm. Hij zit er nog in.",
    "In de ruïne staat een tafel die rond is. Dan zit niemand aan het hoofd. Handig met ruzie, lastig met het zout.",
    "Er groeit iets paars tussen de akkers. Het graaft. Het zwaait. Ik zwaai terug.",
    "Bij Tante Schubje in het pension is kamer vijf er niet meer. De draak wel. Die betaalt netjes.",
    "Iedereen trekt aan dat zwaard. Niemand vraagt of het zwaard er zin in heeft.",
    "De Zijdebeek smaakt bij de monding naar zout en bij de bron naar kaas. Ik heb vrienden hoger op.",
    "Als je een trompet hoort die vals klinkt, dan komt er bezoek. Als hij zuiver klinkt, is het iemand anders.",
    "Ze meten de grens weer op. Elke keer is er een stukje minder land en een stukje meer das.")

RODDEL = {
    "z8_hert": ["(zacht) Wij praten niet. Wij wijzen. *wijst*", "Praat tegen de boom. Hij luistert. Hij zegt er nooit iets van.",
                "(zacht) Mijn gewei bleef hangen achter de lamp. Nu ben ik de lamp.", "In het bos lopen dieren met een grauw ding om hun nek. Zachtjes doen. Ze schamen zich.",
                "(zacht) De hoogste tak kraakt als er iemand komt. Vandaag kraakte hij twee keer.", "Ridder Loof heeft vorig jaar een heel woord gezegd. Wij praten er nog over. Zachtjes.",
                "Als je heel stil bent, hoor je de vliegbaan zingen. Als je gilt, hoor je jezelf.", "(zacht) Wie hier fluit, moet het uitleggen aan een uil."],
    "z8_zwaan": ["Ik zag er een das, en hij stond er zo recht. Mijn zus vond het vreemd. Ikzelf vond het slecht.",
                 "De veerman vaart over, de veerman vaart weer. Hij zegt: 'Nog een rondje?' Ik zeg: 'Nog een keer.'",
                 "Mijn rijm is versleten, mijn rijm is wat plat. Ik rijm nu op kussen, dan zit ik wat.",
                 "Een zwaan van de tuin wou vannacht niet naar bed. Ze hebben hem toen maar weer recht gezet.",
                 "De keuken zit hoog en de soep zakt omlaag. Hij komt soms wat koud, maar hij komt heel graag.",
                 "Komma zegt: 'Wacht,' en dan wacht zij een uur. Haar zinnen zijn prachtig. Haar stiltes zijn duur.",
                 "Odette schreef een vers op de rug van een blad. Het blad dreef toen weg. Nu is het meer wat.",
                 "Er woont in de hals iets dat zachtjes lacht. Het is maar de wind. Of Satijn, elke nacht."],
    "z8_beer": ["WIE zei dat ik vol zat? Ik heb alleen even gerust. Geef door.", "De kok zegt dat er tweehonderd kommen zijn. Ik tel er honderdnegenennegentig en één helm.",
                "ARMEN wijd! ...Sorry. Gewoonte.", "Branding woont in een honingpot. Hij komt er elke ochtend uit. Dat duurt tot de middag.",
                "De meeuwen hier zijn brutaal. Ze vragen of er mosterd bij kan.", "TANTE Bouillon proeft elke soep zelf. Er is nooit meer dan een halve.",
                "Vroeger was dit een gewone beer. Toen kwam er een kasteel in. Of andersom.", "BRAM heeft gisteren een kanon omhelsd. Het kanon rookt er nog van."],
    "z8_das": ["Goedemiddag. Het is elf over twee. U staat op een naad.", "Wij roddelen niet. Wij noteren.", "De tuinman harkt het grind op volgorde van grootte. Wij vinden dat ontspannend.",
               "Piep. ...Dat was het hek. Alles piept hier een beetje. Ook het gras.", "Ik heb vandaag bijna gelachen. Het is gemeld.", "Wie hier fluit, fluit het volkslied. Achterstevoren mag alleen op dinsdag.",
               "De buurvrouw zegt dat wij verhuizen. Wij verhuizen nooit. Wij worden verplaatst.", "Er ligt iets rails-achtigs onder de heg. Het is sier. Alles is sier."],
    "z8_veld": ["Ik ben voor de Beer. En voor de Hert. En voor wie er valt.", "Wie wint er? Maakt niet uit. Ik kwam voor de taart.", "Ze zeggen dat de beker vol zit met knabbels. Ik zeg: wás.",
                "Vorig jaar viel er een ridder in de taart. Hij kwam er dit jaar uit. Dikker.", "De zeepkisten gaan zo hard dat mijn hoed nu ergens anders woont.",
                "Uilke floot gisteren voor het einde. Het was de pauze. Van vorige week.", "Madam Lint verkoopt lintjes voor lintjes. Ik snap het niet, maar ik heb er nu acht.",
                "Onder de Berentribune liggen driehonderd jaar aan knabbels. Gesorteerd. Niemand zegt door wie."],
    "z8_driesprong": ["Links is stil, rechts rijmt, rechtdoor eet. Ik blijf hier, ik ben alle drie.", "Buurvrouw Babbel heeft niks gezegd. Een uur lang. Aan één stuk.",
                      "In De Dubbele Kin snurken ze in canon. De Beer zet in.", "Mijn paard heeft een mening over haver. Hij vindt: meer.", "Stokbrood bakt zo hard dat de smid erop slaat.",
                      "Er kwam een heer voorbij met een medaille. Hij glom zo, dat mijn kat hem achterna zat.", "Verfje schildert je wapen zoals jij het wilt. Daarna met een boterham.",
                      "De bank is veilig. Er zit een beer op. Vraag niet welke kant boven is."],
}
for _s, _l in RODDEL.items():
    assert len(_l) == 8, _s
    rij(L + "roddel." + _s, *_l)

BUIG = {"z8_hert": ["(zacht) Ridder. *buigt* ...Help. Gewei zit vast.", "(zacht) Diep. Dieper. ...Ik zie mijn tenen.", "*buigt zonder geluid*", "(zacht) U mag door. Ik ook, als ik weer los ben."],
        "z8_zwaan": ["Daar is hij, daar is zij, wij buigen met zwier!", "Een knik en een buiging, een strik en een veer. De ridder is binnen, dus buigen wij weer.",
                     "Wij buigen zo diep als het water het vraagt. En wie er dan nat wordt, heeft niemand geplaagd.", "O ridder, o ridder, wat fijn dat u kwam. De soep is al koud, maar wij hebben nog ham."],
        "z8_beer": ["EREWACHT! Armen... WIJD!", "BUIGEN! ...Zo diep kan ik niet. Dit is hem.", "RIDDER! Heb je al gegeten? Nog een keer dan.", "WELKOM! Mijn buik buigt ook."],
        "z8_das": ["U mag door. U mag altijd door. Wij oefenen nog met het hek.", "Buiging nummer vier. Zij is eerlijk gemeend. Dat is nieuw.", "Wij stonden scheef. Wij vonden het fijn. Excuses.",
                   "Goedemiddag, ridder. Wij hebben geleerd te zwaaien. Kijk. *zwaait op de maat*"]}
WACHT = {"z8_hert": ["(zacht) Sst.", "(zacht) Loop gerust door. Maar loop zachtjes.", "*knikt heel langzaam*", "(zacht) Bent u ridder? Nog niet? De boom weet het al."],
         "z8_zwaan": ["Wie hier wil passeren, die groet en die lacht. Dat is alles, vriend. Dat is heel de wacht.", "Een ridder? Nog niet? Dan een gast, des te beter. Een gast eet wat minder. Of nee: een gast eet er.",
                      "Pas op voor de rand, want het water is nat. Wij weten dat goed, want wij hebben dat gehad.", "Loop verder, loop verder, en rijm als je kan. En kan je het niet, dan begin er niet an."],
         "z8_beer": ["HALT! ...Grapje. Er is soep.", "WIE daar? Ah. Honger. Die kennen we.", "Ik bewaak de poort. De poort bewaakt mij. Wij zijn een team.", "ZIE jij er mager uit? Nee. Goed. Doorlopen."],
         "z8_das": ["Goedemiddag. U staat een halve tegel te ver naar links.", "Wij bewaken. U passeert. Dank u.", "Het grind is voor u geharkt. Wij verzoeken u te zweven.", "Er is hier niets te zien. Dat staat op het bord. Het bord is verplaatst."]}
for _s in BUIG:
    rij(L + "buig." + _s, *BUIG[_s])
    rij(L + "wacht." + _s, *WACHT[_s])
rij(L + "publiek", "JAAA! Wat doen ze eigenlijk?", "Zet je helm af! Ik zie alleen maar pluim!", "Ik ben voor iedereen. Dan wint er altijd iemand.", "Heeft er nog iemand knabbels?",
    "Die met het paard! Nee, die ANDERE met het paard!", "Njeg, dat was bijna raak. Bijna raak is ook een soort raak.", "Ik zit hier sinds gisteren. Goede plek.", "Vahoeg! Nog een keer!",
    "Mijn billen slapen. De rest is klaarwakker.", "Wie is er aan het winnen? De taart?", "Als hij valt, klap ik. Als hij staat, klap ik ook. Ik klap gewoon graag.", "Sst. Zo meteen gebeurt er misschien iets.")

GROEPEN = {
    "z8_mijn_westklif": "de witte kliffen ten westen van de Berenburcht", "z8_mijn_oostklif": "de kliffen ten oosten van de Berenburcht",
    "z8_mijn_valkenklif": "de rotsen van de Valkenklif", "z8_mijn_grensheuvel": "de grensheuvel van Nergens",
    "z8_hout_boomhut": "de bomen bij de boomhut van Blaadje", "z8_hout_hertenbos": "het diepe Hertenbos", "z8_hout_kapel": "het bos rond de lantaarnkapel",
    "z8_hout_jachtbos": "de eiken van het Jachtbos", "z8_pluk_akkers": "de randen van de akkers", "z8_pluk_thee": "de theetuin van het paviljoen",
    "z8_pluk_jachtbos": "de struiken van het Jachtbos", "z8_pluk_dassenland": "het keurige gras van het Dassenland", "z8_vis_strand": "het zuidstrand van het Ridderrijk",
    "z8_vis_tolbrug": "de Zijdebeek bij de tolbrug", "z8_vis_thee": "het Zwanenmeer bij het theepaviljoen", "z8_vis_riviermond": "de monding van de Zijdebeek",
    "z8_vis_botenhuis": "het Zwanenmeer bij het botenhuisje", "z8_korf_honingschuur": "de bloemenwei van de honingschuur", "z8_korf_wachttoren": "de bloemen bij de bakstenen wachttoren"}
for _id, _nl in GROEPEN.items():
    t("vadsrijk.ambacht.groep." + _id, _nl)

SIER = {"vaandel_hert": "Vaandel van de Hert", "vaandel_zwaan": "Vaandel van de Zwaan", "vaandel_beer": "Vaandel van de Beer", "soepkom": "Reuzensoepkom",
        "schild": "Toernooischild", "wapenrek": "Lansenrek", "molshoop": "Molshoop met vlaggetje", "harnasje": "Klein Leeg Harnasje"}
for _id, _nl in SIER.items():
    t("block.guhs.vr_z8_sier_" + _id, _nl)
    t("vadsrijk.ambacht.recept.post_z8_" + _id, _nl + " (naar huis)")


# ---- the deco blocks (models on vanilla textures) -------------------------------------------------------------------------------------
def _el(v, t_, tex, **faces):
    fl = {z: {"texture": "#" + tex} for z in ("north", "south", "east", "west", "up", "down")}
    for z, n in faces.items():
        fl[z] = {"texture": "#" + n}
    return {"from": v, "to": t_, "faces": fl}


def _vaandel(a, b):
    return ({"doek": f"minecraft:block/{a}_wool", "band": f"minecraft:block/{b}_wool", "stok": "minecraft:block/stripped_spruce_log", "goud": "minecraft:block/gold_block"}, [
        _el([4, 0, 6], [12, 1, 10], "stok"), _el([7.25, 1, 7.25], [8.75, 15, 8.75], "stok"), _el([2, 14, 7.5], [14, 15, 8.5], "stok"), _el([7, 15, 7], [9, 16, 9], "goud"),
        _el([3, 4, 6.6], [13, 14, 7.2], "doek"), _el([6.5, 4, 6.3], [9.5, 14, 6.7], "band"), _el([4, 3, 6.6], [6.5, 4, 7.2], "doek"), _el([9.5, 3, 6.6], [12, 4, 7.2], "doek"),
        _el([3, 10, 6.4], [13, 11.5, 6.6], "band")])


BLOKKEN = {
    "vaandel_hert": _vaandel("green", "orange"), "vaandel_zwaan": _vaandel("blue", "white"), "vaandel_beer": _vaandel("red", "yellow"),
    "soepkom": ({"kom": "minecraft:block/copper_block", "rand": "minecraft:block/cut_copper", "soep": "minecraft:block/orange_concrete", "bal": "minecraft:block/brown_concrete",
                 "groen": "minecraft:block/lime_concrete"}, [
        _el([5, 0, 5], [11, 1, 11], "rand"), _el([3, 1, 3], [13, 3, 13], "kom"), _el([2, 3, 2], [14, 7, 3], "kom"), _el([2, 3, 13], [14, 7, 14], "kom"),
        _el([2, 3, 3], [3, 7, 13], "kom"), _el([13, 3, 3], [14, 7, 13], "kom"), _el([3, 3, 3], [13, 6, 13], "soep"), _el([0.5, 5, 6.5], [2, 6.5, 9.5], "rand"),
        _el([14, 5, 6.5], [15.5, 6.5, 9.5], "rand"), _el([5, 6, 5], [7, 7.2, 7], "bal"), _el([9, 6, 8], [11, 7.2, 10], "bal"), _el([8, 6, 4.5], [9, 6.6, 5.5], "groen"),
        _el([5, 6, 10], [6, 6.6, 11], "groen")]),
    "schild": ({"hout": "minecraft:block/stripped_dark_oak_log", "rood": "minecraft:block/red_concrete", "geel": "minecraft:block/yellow_concrete", "ijzer": "minecraft:block/iron_block"}, [
        _el([4, 0, 7], [12, 1, 11], "hout"), _el([7, 1, 8.5], [9, 8, 10], "hout"), _el([3, 5, 7], [13, 14, 8], "rood"), _el([4, 3.5, 7], [12, 5, 8], "rood"),
        _el([5.5, 2.2, 7], [10.5, 3.5, 8], "rood"), _el([8, 5, 6.9], [13, 14, 7.1], "geel"), _el([8, 3.5, 6.9], [12, 5, 7.1], "geel"), _el([2.6, 13.4, 6.7], [13.4, 14.2, 8.2], "ijzer"),
        _el([6.7, 8, 6.4], [9.3, 10.6, 7], "ijzer")]),
    "wapenrek": ({"hout": "minecraft:block/stripped_spruce_log", "lans": "minecraft:block/stripped_birch_log", "rood": "minecraft:block/red_concrete", "blauw": "minecraft:block/blue_concrete",
                  "ijzer": "minecraft:block/iron_block"}, [
        _el([1, 0, 6], [3, 10, 10], "hout"), _el([13, 0, 6], [15, 10, 10], "hout"), _el([3, 2, 7], [13, 3.5, 9], "hout"), _el([3, 8, 7], [13, 9.5, 9], "hout"),
        _el([4, 1, 5.8], [5.2, 15, 7], "lans"), _el([7.4, 1, 5.8], [8.6, 15.6, 7], "lans"), _el([10.8, 1, 5.8], [12, 15, 7], "lans"), _el([3.6, 4, 5.4], [5.6, 5.4, 7.4], "rood"),
        _el([7, 4, 5.4], [9, 5.4, 7.4], "blauw"), _el([10.4, 4, 5.4], [12.4, 5.4, 7.4], "rood"), _el([4.2, 15, 6], [5, 16, 6.8], "ijzer"), _el([7.6, 15.2, 6], [8.4, 16, 6.8], "ijzer"),
        _el([11, 15, 6], [11.8, 16, 6.8], "ijzer")]),
    "molshoop": ({"aarde": "minecraft:block/rooted_dirt", "gras": "minecraft:block/moss_block", "stok": "minecraft:block/stripped_spruce_log", "vlag": "minecraft:block/purple_wool",
                  "roze": "minecraft:block/pink_wool"}, [
        _el([2, 0, 2], [14, 2, 14], "aarde"), _el([3.5, 2, 3.5], [12.5, 4, 12.5], "aarde"), _el([5, 4, 5], [11, 6, 11], "aarde"), _el([2.5, 2, 9], [5, 2.6, 13], "gras"),
        _el([10.5, 2, 2.5], [13.5, 2.6, 5], "gras"), _el([7.6, 6, 7.6], [8.4, 15, 8.4], "stok"), _el([8.4, 11, 7.8], [13, 14.6, 8.2], "vlag"), _el([9.6, 12, 7.7], [11.4, 13.6, 8.3], "roze")]),
    "harnasje": ({"ijzer": "minecraft:block/iron_block", "donker": "minecraft:block/black_concrete", "pluim": "minecraft:block/pink_wool", "hout": "minecraft:block/stripped_dark_oak_log"}, [
        _el([4, 0, 5], [12, 1, 11], "hout"), _el([5.2, 1, 6.6], [7.4, 5, 9.4], "ijzer"), _el([8.6, 1, 6.6], [10.8, 5, 9.4], "ijzer"), _el([5, 5, 6.2], [11, 10, 9.8], "ijzer"),
        _el([3.2, 6, 6.8], [4.8, 10, 9.2], "ijzer"), _el([11.2, 6, 6.8], [12.8, 10, 9.2], "ijzer"), _el([5.6, 10.6, 5.8], [10.4, 14.4, 10.2], "ijzer"),
        _el([6.2, 12, 5.6], [9.8, 13, 5.9], "donker"), _el([7.4, 14.4, 7], [8.6, 16, 10.6], "pluim")]),
}


def _json(p, d):
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8", newline="\n") as fh:
        json.dump(d, fh, indent=2, ensure_ascii=False)
        fh.write("\n")


def assets(a, w=_json):
    data = os.path.join(os.path.dirname(os.path.dirname(a)), "data", "guhs")
    assert list(BLOKKEN) == list(SIER)
    for n, (tex, el) in BLOKKEN.items():
        b = "vr_z8_sier_" + n
        w(os.path.join(a, "models", "block", b + ".json"), {"parent": "minecraft:block/block", "textures": dict(tex, particle=list(tex.values())[0]), "elements": el})
        w(os.path.join(a, "items", b + ".json"), {"model": {"type": "minecraft:model", "model": "guhs:block/" + b}})
        w(os.path.join(a, "blockstates", b + ".json"), {"variants": {"facing=" + r: dict({"model": "guhs:block/" + b}, **({"y": y} if y else {}))
                                                                     for r, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
        w(os.path.join(data, "loot_table", "blocks", b + ".json"), {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "guhs:" + b}],
                                                                                                          "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


def build(h):
    controleer()
    assets(h.A, h.w)
    h.patch_json(os.path.join(A, "assets", "guhs", "sounds.json"), sounds)
    for k, v in T.items():
        h.lang(k, v, v)


def _direct():
    controleer()
    a = os.path.join(A, "assets", "guhs")
    assets(a)
    p = os.path.join(a, "sounds.json")
    with open(p, encoding="utf-8") as fh:
        d = json.load(fh)
    sounds(d)
    _json(p, d)
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(a, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as fh:
            d = json.load(fh)
        d.update(T)
        _json(p, d)
    print(f"vadsrijk_z8leven: {len(bestanden())} sound files checked, {len(T)} texts, {len(BLOKKEN)} deco blocks")


if __name__ == "__main__":
    _direct()
