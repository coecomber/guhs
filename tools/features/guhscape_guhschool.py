"""
1.14 Guhscape, golf 3: het Guhschool-eiland. Java: feature/guhscape/guhschool (GsGuhschool, GsGids, GsGidsen, ...).
The island itself (structure pieces + GsGuhschoolData.java): tools/guhscape/guhschool/maak_guhschool.py.
The full tutorial script: guhscape/verhaal/GUHSCHOOL.md (the guides' first lines below come from there).

  build(h)    the texts (guide names, their three "Praten-met" lines, examine texts, station names, messages, the choice board,
              the commands) and the empty loot table of the guide entity

Standalone (from the project root): python tools/features/guhscape_guhschool.py
(writes only this slice's files; nl_nl and en_us both get the Dutch texts, as the Guhscape brief says)
"""
import json
import os

A = os.path.join("src", "main", "resources", "assets", "guhs")
D = os.path.join("src", "main", "resources", "data", "guhs")

# id -> (name, [3 lines for "Praten-met", in order], examine text)
GIDSEN = {
    "juf_wijsvinger": ("Juf Wijsvinger", [
        "Welkom op de Guhschool! Nee, niet rennen. Nog niet. Eerst wijzen.",
        "Klik ergens op de grond, dan lopen je pootjes erheen. Eén stapje per tik. Met het muiswieltje ingedrukt draai je de camera, met het wieltje zoom je.",
        "Rechtsklik op iets en je krijgt een lijstje met alles wat je ermee kunt. Ook op mij. Daar staat ook 'Overslaan'. Dat is voor guhs die al alles weten. Of denken te weten.",
    ], "Een strenge maar hartelijke juf. Haar wijsstok heeft een roze guh-dopje."),
    "opa_zakkenvol": ("Opa Zakkenvol", [
        "Ah, een nieuwe! Laat je zakken eens zien. Achtentwintig? Net als ik. Netjes.",
        "Alles wat je oppakt, komt rechtsonder in je inventaris. Vol is vol, dan moet je kiezen. Ik kies nooit. Daarom ben ik zo rond.",
        "In het tabblad Uitrusting zie je wat je aanhebt. Hup, naar het bos. Zakje veertien, stil jij.",
    ], "Een oude guh met achtentwintig zakken. Er piept er één."),
    "houthakker_splinter": ("Houthakker Splinter", [
        "Psst. Niet te hard praten. De bomen luisteren mee.",
        "Klik op een boom om te hakken. Is hij om, dan is hij om voor iedereen. Ook voor de guh naast je. Dat heet delen. Of pech.",
        "Gebruik je tondeldoosje op je blok hout. Zo maak je vuur. Zo eindigt een boom: als gezelligheid. Ik vind dat een troost. (snuft)",
    ], "Een grote, zachte houthakker. Hij verontschuldigt zich bij elke boom."),
    "visvrouw_aanbrand": ("Visvrouw Aanbrand", [
        "Daar is de vijver. In de vijver zit vis. In jou zit nog geen vis. Dat gaan we oplossen.",
        "Klik op de plek waar het borrelt, daar zwemmen ze. Vissen is negentig procent geduld en tien procent nat.",
        "Is hij zwart? Dan is hij verbrand. Bij mij heet dat knapperig. Hoe beter je kookt, hoe minder knapperig.",
    ], "Een trotse vissersguh met laarzen tot aan haar oortjes. Ze ruikt een beetje aangebrand."),
    "smid_bonk": ("Smid Bonk", [
        "WELKOM BIJ HET MIJNGANGETJE! NEE, IK SCHREEUW NIET. IK PRAAT GEWOON GOED HOORBAAR.",
        "KLIK OP EEN STEEN MET KLEURTJES. KOPER IS ORANJE. TIN IS GRIJS. DE GRIJZE IS NIET STIEKEM KAPOT, DIE HOORT ZO.",
        "KOPER EN TIN IN DE OVEN, DAN KRIJG JE BRONS! DAARNA OP HET AAMBEELD. EEN DOLK. IEDEREEN BEGINT MET EEN DOLK.",
    ], "Een halfdove smid met een hart van boter. Van gesmolten boter."),
    "juffrouw_priegel": ("Juffrouw Priegel", [
        "Voorzichtig met de deur. O, er is geen deur. Voorzichtig met de lucht dan.",
        "Ambacht is alles met je pootjes: potjes van klei, leertjes, later sieraadjes. Klik op de draaischijf met je klei. Niet te hard. Hij is gevoelig.",
        "Pijlmaken: je mes op een blok hout, dan krijg je schachtjes. Vijftien tegelijk. Ik heb ze geteld. Twee keer.",
    ], "Een precieze guh met een vergrootglas op haar neus. Ze meet alles twee keer, ook haar thee."),
    "sergeant_stoerpoot": ("Sergeant Stoerpoot", [
        "IN DE RIJ! ...Er is maar één rij en jij bent hem. Goed zo. Sorry voor het roepen.",
        "Precies slaan traint Aanvallen, hard slaan traint Kracht en veilig slaan traint Verdediging. Je Levenspunten groeien altijd mee.",
        "Onthoud de driehoek. Zwaard verslaat boog, boog verslaat toverstaf, toverstaf verslaat zwaard. Schrijf het op je pootje.",
    ], "Een stoere sergeant met een helm vol deuken en een hart van marshmallow."),
    "schutter_mikmis": ("Schutter Mikmis", [
        "Ha! Een leerling! Ga daar staan. Nee, dáár. Niet vóór de schijf. Dat doet de vorige leerling al. Grapje. Grotendeels.",
        "Boogschieten doe je van een afstandje. Je hoeft er niet naartoe te lopen, de pijl loopt voor je. Snel ook.",
        "Dit ooglapje? Voor de concentratie. Eén oog dicht, dan zie je half zoveel. Dan mis je ook maar half zoveel.",
    ], "Een fanatieke schutter met een ooglapje. Hij heeft al heel veel geraakt. Nooit wat hij wilde."),
    "tovenaar_sputter": ("Tovenaar Sputter", [
        "Welkom in de Toverkring! Niet op de stenen staan. Ze zijn niet magisch, maar ik heb ze net geveegd.",
        "Magie kost runen. Runen zijn steentjes met een tekentje erop. Het tekentje doet het werk, jij wijst alleen.",
        "Kies de eerste spreuk en klik dan op de pop. Hij heet Gerrit. Gerrit is van stro. Gerrit is de derde Gerrit.",
    ], "Een leerling-tovenaar met een iets te grote punthoed. Hij ruikt naar verbrande toast."),
    "rattenvanger_piepschuw": ("Rattenvanger Piepschuw", [
        "Niet zo hard! Ze horen alles. Ze hebben grote oren. Kleinere dan jij, maar gemener.",
        "In het hok zitten kelderratten. Klik er één aan en je valt aan. Wild klikken helpt niks, dan wordt alleen je muis moe.",
        "In Oud-Guhland is weg ook echt weg. Dus kies goed wie je slaat. Ongedierte en monsters, prima. Een guh? NOOIT.",
    ], "Een rattenvanger die bang is voor ratten. Hij bestudeert ze. Van heel ver."),
    "broeder_mompel": ("Broeder Mompel", [
        "Ah. Jij. Mompel mompel. Welkom in mijn kapelletje. Het heeft geen voordeur. Dat is gastvrij. En tochtig.",
        "Begraaf je botjes. Rechtsklik, Begraven. Elk botje maakt je een beetje vromer. Of in elk geval een beetje vuiler aan je pootjes.",
        "Op is op. Dan bid je bij een altaar en is het weer vol. Zoals een kopje thee. Maar met minder thee.",
    ], "Een slaperige broeder. Hij bidt heel diep, zegt hij."),
    "meester_kribbel": ("Meester Kribbel", [
        "Kras. Kras. O. Bezoek. Kras.",
        "Pak blanco steentjes van het hoopje. Breng ze naar het altaar. Klik. Dan zitten er tekentjes op. Dan zijn het runen. Klaar.",
        "Sputter gebruikt ze op. Ik maak ze. Zo blijft de wereld in evenwicht.",
    ], "Een oude steenkrasser met een kraspen achter elk oor."),
    "coach_hupsakee": ("Coach Hupsakee", [
        "HUPSAKEE! Daar ben je! Drie, twee, één... nee, we beginnen nog niet. Ik tel graag af.",
        "Behendigheid is over dingen heen, onder dingen door en langs dingen langs. Klik op een hindernis en je pootjes doen de rest.",
        "Mis je een stapje? Dan val je. In het water. Dat is nat. Nat is ook een soort ervaring.",
    ], "Een sportieve guh met een fluitje. Ze moedigt alles aan, ook dingen die stilstaan."),
    "tuinvrouw_onkruid": ("Tuinvrouw Onkruid", [
        "Hallo! Ik ben Onkruid. Ja. Echt. Mijn ouders wilden dat ik overal zou opduiken.",
        "Landbouw gaat langzaam. Je zaait, je gaat iets anders doen, en als je terugkomt is het gegroeid. Of opgegeten. Door een slak.",
        "In het bedje ernaast groeien kruiden. Vies uit de grond, schoon in je drankje. Schoonmaken is Kruidenkunde.",
    ], "Een tuinvrouw met modder op haar neus. Ze praat tegen elk plantje."),
    "kramer_achterdocht": ("Kramer Achterdocht", [
        "Jij. Ja, jij. Ik zie je wel kijken. Je kijkt naar mijn taartje. Iedereen kijkt naar mijn taartje.",
        "Dieverij doe je van kraampjes, van kistjes en, als het moet, van louche Mika's. NOOIT van een guh.",
        "Steel een stukje taart van mijn kraampje. Doe het als ik de andere kant op kijk. Ik kijk nu de andere kant op. Héél erg.",
    ], "Een wantrouwige koopman. Hij vertrouwt zijn eigen kraampje niet."),
    "jager_stilletjes": ("Jager Stilletjes", [
        "(fluisterend) Sst. Niet bewegen. ...Nu wel. Kom maar. Héél zacht.",
        "(fluisterend) Jagen is wachten. Je zet een strik, je loopt een stukje weg, en je wacht. Dieren komen pas als jij doet alsof je er niet bent.",
        "(fluisterend) Zet de strik bij het hol. Daar wonen de konijntjes. Ze zijn nieuwsgierig. Dat is hun zwakte.",
    ], "Een jager die alleen fluistert. Je hoort hem bijna niet. Je ziet hem ook bijna niet."),
    "juffrouw_kluis": ("Juffrouw Kluis", [
        "Goedendag. Bank van Oud-Guhland, filiaal Guhschool. U bent klant nummer één. Van vandaag. En van gisteren.",
        "Wat u niet nodig hebt, legt u hier neer. U haalt het bij elke bank weer op. Wij hebben er een tunnel voor. Vraagt u niet hoe.",
        "Uw questlijst: tabblad met het boekje. Rood nog niet gedaan, geel bezig, groen klaar. Klikt u op een quest, dan volgt u hem.",
    ], "Een keurige bankguh met een brilletje. Ze lacht alleen bij ronde getallen."),
    "timmerguh_morgen": ("Timmerguh Morgen", [
        "Hé! Welkom op mijn bouwplaats! Ja, het is een leeg veldje. Het is een héél veelbelovend leeg veldje.",
        "Bouwen is een skill, net als de rest. Je skill-icoon is grijs. Dat betekent: komt later. Hier zeggen we: komt morgen.",
        "Morgen begin ik. Dat zei ik gisteren ook. Maar toen was het morgen nog niet.",
    ], "Een timmerguh met een gereedschapsriem vol gereedschap dat hij nog nooit gebruikt heeft."),
    "schipper_roeisnor": ("Schipper Roeisnor", [
        "Instappen? Rechtsklik op het bootje, Instappen. Ja, ook bij boten.",
        "In Knabbelstede zoekt de kok iets. De kok zoekt altijd iets. En de boerin heeft wolproblemen. Meer zeg ik niet. Ik roei.",
        "Kan je later terug? Nee. Scholen zijn om van af te gaan. Zo hoort het.",
    ], "Een droge oude schipper met een snor zo lang als een roeispaan."),
}

STATIONS = {
    "besturing": "Schoolplein", "inventaris": "Zakkenhoek", "bos": "Splinterbosje", "vijver": "Aanbrandvijver",
    "mijn": "Bonks Mijngangetje", "werkplaats": "Priegelwerkplaats", "oefenveld": "Oefenveld", "schietbaan": "Schietbaan",
    "toverkring": "Toverkring", "rattenhok": "Rattenhok", "kapel": "Kapelletje", "runen": "Runensteentje", "parcours": "Hupsakeebaan",
    "moestuin": "Moestuintje", "kraampje": "Oefenkraampje", "strikken": "Strikkenveldje", "bank": "Bankhuisje", "bouwen": "Bouwkavel",
    "steiger": "Steiger",
}

P = "gui.guhs.guhscape.guhschool."
TEKSTEN = {
    "entity.guhs.gs_gids_guh": "Gids",
    P + "naam": "Guhschool",
    P + "boot": "Bootje",
    P + "actie.overslaan": "Overslaan",
    P + "actie.instappen": "Instappen",
    P + "onderzoek_boot": "Een houten bootje met een roze zeil. Het is niet stoer, maar je ziet het van ver.",
    P + "keuze.titel": "Welkom op de Guhschool!",
    P + "keuze.regel1": "Op dit eilandje leer je alles: lopen, hakken, vissen,",
    P + "keuze.regel2": "smeden, vechten, bidden en nog veel meer (~20-30 min).",
    P + "keuze.regel3": "Al een ervaren guh? Dan vaar je meteen naar Knabbelstede.",
    P + "keuze.rondleiding": "Rondleiding volgen",
    P + "keuze.overslaan": "Overslaan",
    P + "overgeslagen": "Je slaat de Guhschool over. Welkom in Knabbelstede! Als je omvalt, word je hier wakker.",
    P + "al_klaar": "Je bent al van school af. Scholen zijn om van af te gaan.",
    P + "varen": "Varen maar. Pootjes binnenboord.",
    P + "varen_bezig": "Schipper Roeisnor roeit naar Knabbelstede...",
    P + "aankomst": "Knabbelstede. Uitstappen. En mijn boot laten liggen.",
    P + "welkom_stad": "Welkom in Knabbelstede. Als je omvalt, word je hier wakker.",
    P + "tip_instappen": "Tip: rechtsklik op het bootje en kies Instappen om naar Knabbelstede te varen.",
    P + "eerst_vorige": "Eerst even bij %s langs, hoor.",
    P + "gebouwd": "Het Guhschool-eiland staat er (%s ms): %s bomen, %s gidsen.",
    P + "check": "Guhschool-check: %s",
    P + "opnieuw": "%s begint weer opnieuw op de Guhschool.",
}
for _id, (_naam, _zinnen, _onderzoek) in GIDSEN.items():
    TEKSTEN[P + "gids." + _id] = _naam
    for _i, _z in enumerate(_zinnen):
        TEKSTEN[P + "gids." + _id + f".zin{_i + 1}"] = _z
    TEKSTEN[P + "gids." + _id + ".onderzoek"] = _onderzoek
for _id, _naam in STATIONS.items():
    TEKSTEN[P + "station." + _id] = _naam


def _w(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)


def build(h=None):
    _w(os.path.join(D, "loot_table", "entities", "gs_gids_guh.json"), {"type": "minecraft:entity", "pools": []})
    if h is not None:
        for k, nl in TEKSTEN.items():
            h.lang(k, nl, nl)


def _direct():
    build()
    _w(os.path.join("tools", "lang", "en", "guhscape_guhschool.json"), dict(TEKSTEN))
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            d = json.load(f)
        d.update(TEKSTEN)
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            json.dump(d, f, indent=2, ensure_ascii=False)
            f.write("\n")
    print(f"guhscape_guhschool: {len(TEKSTEN)} texts, loot table gs_gids_guh")


if __name__ == "__main__":
    _direct()
