package nl.juiced.guhs.feature.guhscape.guhschool;

import static nl.juiced.guhs.feature.guhscape.guhschool.GsTT.T;
import static nl.juiced.guhs.feature.guhscape.quest.GsGesprek.keuze;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.quest.GsGesprek;
import nl.juiced.guhs.feature.guhscape.quest.GsGesprek.Bouwer;
import nl.juiced.guhs.feature.guhscape.quest.GsGesprek.Gezicht;
import nl.juiced.guhs.feature.guhscape.quest.GsGesprek.Keuze;
import nl.juiced.guhs.feature.guhscape.quest.GsQuestStatus;
import nl.juiced.guhs.feature.guhscape.quest.GsQuests;

/**
 * What the Guhschool's guides say in the conversation box (chathead, choices) during the tutorial, from guhscape/verhaal/GUHSCHOOL.md:
 * <ul>
 *   <li>the guide of the CURRENT station: the first time its whole introduction (it hands out what you need, then "praten" ticks off),
 *   later a hint for the first open step and the choices again;</li>
 *   <li>a guide further down the route: "Eerst even bij &lt;the current guide&gt; langs, hoor.";</li>
 *   <li>a guide you already had: a short line and its choices.</li>
 * </ul>
 * Before the tour started, talking to Juf Wijsvinger starts it. Outside the tutorial the guides keep their three plain lines (GsGidsen).
 */
public final class GsTutorialGesprekken {
    private GsTutorialGesprekken() {
    }

    /** Does the tutorial do this player's conversation (on the island, school not finished or skipped)? */
    static boolean wil(ServerPlayer p) {
        GsGuhschoolStaat s = GsGuhschoolStaat.van(p);
        return s.staat == GsGuhschoolStaat.BEZIG && GsQuests.status(p, GsTutorial.ID) != GsQuestStatus.KLAAR && !GsTutorial.overgeslagen(p);
    }

    /** "Praten-met" a guide: the conversation box. */
    static void praat(ServerPlayer p, GsGids g) {
        String id = g.gidsId();
        GsGesprek.begin(p, id, g, b -> inhoud(b, id));
    }

    /** The conversation with a guide (also for the gametest, without an entity). */
    public static void inhoud(Bouwer b, String gids) {
        ServerPlayer p = b.speler();
        int k = GsTutorial.stationVan(gids);
        if (k == 0) {
            return;
        }
        if (GsQuests.status(p, GsTutorial.ID) == GsQuestStatus.NIET_BEGONNEN) {
            if (k == 1) {
                b.doe(x -> GsTutorial.start(x.speler()));
                intro(b, GsTutorial.station(1));
            } else {
                b.npc(Gezicht.NEUTRAAL, T("eerst_juf", "Eerst even bij Juf Wijsvinger langs, hoor. Op het schoolplein. Ze wijst je de weg."));
            }
            return;
        }
        int n = GsTutorial.nu(p);
        GsTutorial.Station s = GsTutorial.station(k);
        if (k > n) {
            GsTutorial.Station nu = GsTutorial.station(n);
            b.npc(Gezicht.DENKT, T("eerst_vorige", "Eerst even bij %s langs, hoor. Ik loop niet weg. Ik sta hier de hele dag.",
                    Component.translatable(GsGidsen.naamSleutel(nu == null ? "juf_wijsvinger" : nu.gids()))));
            return;
        }
        if (k < n) {
            b.npc(Gezicht.BLIJ, T("al_geweest", "Jij was hier al! Goed onthouden, hè. Vooruit, door naar de volgende."));
            keuzes(b, s, true);
            return;
        }
        if (!GsTutorial.gedaan(p, s.stappen().get(0))) {
            intro(b, s);
            return;
        }
        GsTutorial.Stap open = null;
        for (GsTutorial.Stap st : s.stappen()) {
            if (!GsTutorial.gedaan(p, st)) {
                open = st;
                break;
            }
        }
        Component h = open == null ? null : hint(open.id());
        b.npc(Gezicht.DENKT, h != null ? h : open != null ? open.tekst() : T("bijna", "Bijna klaar. Nog even."));
        keuzes(b, s, true);
    }

    /** The station's introduction; it ends with "praten" ticked off and the choices. */
    static void intro(Bouwer b, GsTutorial.Station s) {
        switch (s.id()) {
            case "besturing" -> {
                b.npc(Gezicht.BLIJ, T("besturing.1", "Welkom op de Guhschool! Nee, niet rennen. Nog niet. Eerst wijzen."));
                b.npc(T("besturing.2", "Klik ergens op de grond, dan lopen je pootjes erheen. Eén stapje per tik. Zo ging dat vroeger, en vroeger was alles beter."));
                b.npc(T("besturing.3", "Wil je om je heen kijken? Houd het muiswieltje ingedrukt en sleep, of gebruik de pijltjes. Met het wieltje zoom je in en uit."));
                b.npc(Gezicht.DENKT, T("besturing.4", "Rechtsklik op iets en je krijgt een lijstje met alles wat je ermee kunt. Ook op mij. Toe maar."));
                b.npc(T("besturing.5", "Het bolletje naast de kaart is Rennen. Rennen kost adem, maar je adem komt vanzelf terug. En daarna: naar het poortje."));
            }
            case "inventaris" -> {
                b.npc(Gezicht.BLIJ, T("inventaris.1", "Ah, een nieuwe! Laat je zakken eens zien. Achtentwintig? Net als ik. Netjes."));
                b.npc(T("inventaris.2", "Alles wat je oppakt, komt rechtsonder in je inventaris. Vol is vol, dan moet je kiezen. Ik kies nooit. Daarom ben ik zo rond."));
                b.npc(T("inventaris.3", "Klik op een spullentje en je doet het gewone ermee. Met rechtsklikken zie je de rest: gebruiken, laten vallen of onderzoeken."));
                b.npc(T("inventaris.4", "Hier: een bijltje, een tondeldoosje en een visnetje. Niet kwijtraken. Nou ja, het mag wel. Achter de schuur ligt een stapel van honderd."));
                b.doe(x -> {
                    GsTutorial.geefTot(x.speler(), "gs_brons_bijl", 1);
                    GsTutorial.geefTot(x.speler(), "gs_tondeldoos", 1);
                    GsTutorial.geefTot(x.speler(), "gs_klein_net", 1);
                });
                b.sys(T("inventaris.sys", "Opa Zakkenvol geeft je een bronzen bijltje, een tondeldoosje en een visnetje."));
                b.npc(Gezicht.DENKT, T("inventaris.5", "Onderzoek mij maar eens. En in het tabblad Uitrusting zie je wat je aanhebt."));
            }
            case "bos" -> {
                b.npc(T("bos.1", "Psst. Niet te hard praten. De bomen luisteren mee."));
                b.npc(T("bos.2", "Klik op een boom om te hakken. Je hakt tot je een blok hout hebt, of tot de boom op is. Dan blijft er een stronkje over. Dat groeit weer aan, hoor. Het is niet zielig. Een beetje."));
                b.npc(T("bos.3", "Let op: is de boom om, dan is hij om voor iedereen. Ook voor de guh naast je. Dat heet delen. Of pech."));
                b.npc(Gezicht.DENKT, T("bos.4", "Die grote donkere daar is een eik. Daar heb je level vijftien voor nodig. Hij weet dat. Hij kijkt een beetje neer op ons."));
                b.npc(T("bos.5", "Gebruik daarna je tondeldoosje op je blok hout. Zo maak je vuur. En dan stap je opzij, want vuur is warm en jij bent van pluis."));
            }
            case "vijver" -> {
                b.npc(Gezicht.BLIJ, T("vijver.1", "Daar is de vijver. In de vijver zit vis. In jou zit nog geen vis. Dat gaan we oplossen."));
                b.npc(T("vijver.2", "Klik met je netje op de plek waar het borrelt, daar zwemmen ze. Vissen is negentig procent geduld en tien procent nat."));
                b.npc(T("vijver.3", "Garnaaltjes! Leg ze op het kookvuur, hier naast het pad. Of op het vuurtje van Splinter. Hij huilt er wel een beetje bij. Hij huilt overal bij."));
                b.npc(T("vijver.4", "Eet er een op als je gewond bent. Rechtsklik, Eten. Een vol buikje geeft je levenspunten terug."));
            }
            case "mijn" -> {
                b.npc(Gezicht.BLIJ, T("mijn.1", "WELKOM BIJ HET MIJNGANGETJE! NEE, IK SCHREEUW NIET. IK PRAAT GEWOON GOED HOORBAAR."));
                b.npc(T("mijn.2", "HIER, EEN HOUWEEL EN EEN HAMER. DE HAMER LEEN JE. HIJ IS VOOR HET AAMBEELD. NIET VOOR DE STENEN. EN NIET VOOR MIJ."));
                b.doe(x -> {
                    GsTutorial.geefTot(x.speler(), "gs_brons_houweel", 1);
                    GsTutorial.geefTot(x.speler(), "gs_hamer", 1);
                });
                b.sys(T("mijn.sys", "Smid Bonk geeft je een bronzen houweel en leent je een hamer."));
                b.npc(T("mijn.3", "KLIK OP EEN STEEN MET KLEURTJES. KOPER IS ORANJE. TIN IS GRIJS. DE GRIJZE IS NIET STIEKEM KAPOT, DIE HOORT ZO."));
                b.npc(T("mijn.4", "KOPER EN TIN IN DE OVEN, DAN KRIJG JE BRONS! DAARNA OP HET AAMBEELD MET JE HAMER. WAT JE GAAT MAKEN? EEN DOLK. IEDEREEN BEGINT MET EEN DOLK."));
            }
            case "werkplaats" -> {
                b.npc(T("werkplaats.1", "Voorzichtig met de deur. O, er is geen deur. Voorzichtig met de lucht dan."));
                b.npc(T("werkplaats.2", "Dit is de werkplaats. Hier maken we werkjes. Een werkje is iets kleins dat heel lang duurt. Daar wordt een guh geduldig van."));
                b.npc(T("werkplaats.3", "Ambacht is alles met je pootjes: potjes van klei, leertjes, later sieraadjes. Klik op de draaischijf met je klei. Draaien. Niet te hard. Hij is gevoelig."));
                b.npc(T("werkplaats.4", "Nu Pijlmaken. Gebruik mijn mes op een blok hout, dan krijg je schachtjes. Vijftien tegelijk. Ik heb ze geteld. Twee keer."));
                b.npc(T("werkplaats.5", "Daarna gaan er veertjes op. De veertjes komen van de kippen in Knabbelstede. Ze gaven ze vrijwillig. Nou ja. Ze sputterden niet."));
                b.doe(x -> {
                    GsTutorial.geefTot(x.speler(), "gs_mes", 1);
                    GsTutorial.geefTot(x.speler(), "gs_zachte_klei", 1);
                    GsTutorial.geefTot(x.speler(), "minecraft:oak_log", 1);
                    GsTutorial.geefTot(x.speler(), "gs_veer", 15);
                });
                b.sys(T("werkplaats.sys", "Juffrouw Priegel leent je een mes en geeft je een klompje zachte klei, een blok hout en vijftien veertjes."));
            }
            case "oefenveld" -> {
                b.npc(Gezicht.BOOS, T("oefenveld.1", "IN DE RIJ! ...Er is maar één rij en jij bent hem. Goed zo. Sorry voor het roepen."));
                b.npc(T("oefenveld.2", "Hier, een bronzen zwaard en een houten schildje voor later. Pak je dolk erbij. Tabblad Uitrusting. Daar. Nu ben je een gevaar. Een klein gevaar."));
                b.doe(x -> {
                    GsTutorial.geefTot(x.speler(), "gs_brons_zwaard", 1);
                    GsTutorial.geefTot(x.speler(), "gs_houten_schild", 1);
                    GsTutorial.geefTot(x.speler(), "gs_brons_dolk", 1);
                });
                b.npc(T("oefenveld.3", "In het tabblad met de gekruiste zwaardjes kies je een stijl. Precies slaan traint Aanvallen, hard slaan traint Kracht en veilig slaan traint Verdediging. Je Levenspunten groeien altijd mee."));
                b.npc(Gezicht.DENKT, T("oefenveld.4", "Onthoud de driehoek. Zwaard verslaat boog, boog verslaat toverstaf, toverstaf verslaat zwaard. Schrijf het op je pootje."));
                b.npc(T("oefenveld.5", "Die poppen zijn van stro. Ze slaan niet terug. Ze kijken wel. Dat went."));
            }
            case "schietbaan" -> {
                b.npc(Gezicht.BLIJ, T("schietbaan.1", "Ha! Een leerling! Ga daar staan. Nee, dáár. Niet vóór de schijf. Dat doet de vorige leerling al. Grapje. Grotendeels."));
                b.npc(T("schietbaan.2", "Boogschieten doe je van een afstandje. Je hoeft er niet naartoe te lopen, de pijl loopt voor je. Snel ook. Hier: een korte boog en een pijlenkoker."));
                b.doe(x -> {
                    GsTutorial.geefTot(x.speler(), "gs_gewoon_kortboog", 1);
                    GsTutorial.geefTot(x.speler(), "gs_brons_pijl", 25);
                });
                b.sys(T("schietbaan.sys", "Schutter Mikmis geeft je een korte boog en bronzen pijlen."));
                b.npc(T("schietbaan.3", "Je pijlen zijn op als je ze verschiet. Een deel kun je terugrapen. Later vind je in Knabbelstede een uitvinder met een kraaitje dat ze voor je raapt. Ik heb er een besteld. Hij komt nooit."));
                b.npc(Gezicht.DENKT, T("schietbaan.4", "Dit ooglapje? Voor de concentratie. Eén oog dicht, dan zie je half zoveel. Dan mis je ook maar half zoveel."));
            }
            case "toverkring" -> {
                b.npc(Gezicht.BLIJ, T("toverkring.1", "Welkom in de Toverkring! Niet op de stenen staan. Ze zijn niet magisch, maar ik heb ze net geveegd."));
                b.npc(T("toverkring.2", "Magie kost runen. Runen zijn steentjes met een tekentje erop. Het tekentje doet het werk, jij wijst alleen. Net als Juf Wijsvinger, maar dan met vonken."));
                b.doe(x -> {
                    GsTutorial.geefTot(x.speler(), "gs_zucht_rune", 25);
                    GsTutorial.geefTot(x.speler(), "gs_pruttel_rune", 15);
                    GsTutorial.geefTot(x.speler(), "gs_plens_rune", 6);
                    GsTutorial.geefTot(x.speler(), "gs_kruimel_rune", 4);
                });
                b.sys(T("toverkring.sys", "Tovenaar Sputter geeft je een handvol runen."));
                b.npc(T("toverkring.3", "Open je spreukenboek, kies de Zuchtprik en klik dan op de pop. Hij heet Gerrit. Gerrit vindt het niet erg. Gerrit is van stro."));
                b.npc(Gezicht.DENKT, T("toverkring.4", "Kun je een spreuk ook automatisch laten gaan? Ja, met een staf. Heb je nog niet. Ik ook niet. Ik heb een stok. Die doet niks, maar ik zie er wel wijs uit."));
            }
            case "rattenhok" -> {
                b.npc(Gezicht.PANIEK, T("rattenhok.1", "Niet zo hard! Ze horen alles. Ze hebben grote oren. Kleinere dan jij, maar gemener."));
                b.npc(T("rattenhok.2", "In het hok zitten kelderratten. Klik er één aan en je valt aan. Daarna sla je om de paar tikjes vanzelf. Wild klikken helpt niks, dan wordt alleen je muis moe."));
                b.npc(Gezicht.DENKT, T("rattenhok.3", "Kies je wapen. Zwaardje, boogje of spreukje. Alles mag. Ik heb het allemaal bestudeerd. Van hieruit."));
                b.npc(T("rattenhok.4", "Ben je gewond? Eet een garnaaltje. Als je levenspunten op nul staan, val je om. Hier op school word je wakker op het schoolplein, met een rood gezicht."));
            }
            case "kapel" -> {
                b.npc(Gezicht.SLAPERIG, T("kapel.1", "Ah. Jij. Mompel mompel. Welkom in mijn kapelletje. Het heeft geen voordeur. Dat is gastvrij. En tochtig."));
                b.npc(T("kapel.2", "Begraaf je botjes. Rechtsklik, Begraven. Elk botje maakt je een beetje vromer. Of in elk geval een beetje vuiler aan je pootjes."));
                b.doe(x -> {
                    // (no bones left from the rat pen: Mompel has a spare one, so nobody gets stuck)
                    if (!GsTutorial.items(1, "gs_botten", "gs_rattenbotten", "minecraft:bone").ok(x.speler()) && !GsTutorial.geef(x.speler(), "gs_botten", 1)) {
                        GsTutorial.geef(x.speler(), "minecraft:bone", 1);
                    }
                });
                b.npc(T("kapel.3", "In het tabblad met de gevouwen pootjes staan je gebeden. Zet er één aan en hij helpt je. Maar hij slurpt je gebedspunten op. Langzaam. Zoals ik soep."));
                b.npc(Gezicht.DENKT, T("kapel.4", "Beschermgebeden houden een aanval van een monster helemaal tegen. Als je de goede kiest. Kies je de verkeerde, dan houd je alleen je adem in."));
                b.npc(Gezicht.SLAPERIG, T("kapel.5", "Op is op. Dan bid je bij een altaar en is het weer vol. Zoals een kopje thee. Maar met minder thee."));
            }
            case "runen" -> {
                b.npc(T("runen.1", "Kras. Kras. O. Bezoek. Kras."));
                b.npc(T("runen.2", "Dit is een runensteentje. Zucht-soort. Het zachtste altaar van het land."));
                b.npc(T("runen.3", "Hak blanco steentjes van het hoopje. Met je houweel. Breng ze naar het altaar. Klik. Dan zitten er tekentjes op. Dan zijn het runen. Klaar."));
                b.npc(Gezicht.DENKT, T("runen.4", "Elke rune hoort bij een altaar. In het hele land staan ze. Zoek ze maar. Ik heb een lijstje. Het is gekrast. Je kunt het niet lezen."));
            }
            case "parcours" -> {
                b.npc(Gezicht.BLIJ, T("parcours.1", "HUPSAKEE! Daar ben je! Drie, twee, één... nee, we beginnen nog niet. Ik tel graag af."));
                b.npc(T("parcours.2", "Behendigheid is over dingen heen, onder dingen door en langs dingen langs. Klik op een hindernis en je pootjes doen de rest."));
                b.npc(T("parcours.3", "Elke hindernis geeft een beetje XP, de finish geeft een flinke bonus als je alles op volgorde deed. Balk, stapstenen, zigzag, vlaggetje."));
            }
            case "moestuin" -> {
                b.npc(Gezicht.BLIJ, T("moestuin.1", "Hallo! Ik ben Onkruid. Ja. Echt. Mijn ouders wilden dat ik overal zou opduiken."));
                b.npc(T("moestuin.2", "Landbouw gaat langzaam. Je zaait, je gaat iets anders doen, en als je terugkomt is het gegroeid. Of opgegeten. Door een slak."));
                b.npc(T("moestuin.3", "Eerst wieden met de hark. Dat is: mijn naamgenoten eruit trekken. Daarna zaaien met het schepje. Die twee leen je van mij."));
                b.doe(x -> {
                    GsTutorial.geefTot(x.speler(), "gs_hark", 1);
                    GsTutorial.geefTot(x.speler(), "gs_plantschepje", 1);
                    GsTutorial.geefTot(x.speler(), "gs_zaad_aardappel", 3);
                    nl.juiced.guhs.feature.guhscape.skill.dorp.Kruidenkunde.tafel(x.speler(), "boekje");
                });
                b.sys(T("moestuin.sys", "Tuinvrouw Onkruid leent je een hark en een plantschepje, geeft je drie aardappelzaadjes en leert je de eerste kruidenregels."));
                b.npc(T("moestuin.4", "In het bedje ernaast groeien kruiden. Vies uit de grond, schoon in je drankje. Schoonmaken is Kruidenkunde. Drankjes mengen leer je in de stad. Daar hebben ze flesjes."));
            }
            case "kraampje" -> {
                b.npc(Gezicht.BOOS, T("kraampje.1", "Jij. Ja, jij. Ik zie je wel kijken. Je kijkt naar mijn taartje. Iedereen kijkt naar mijn taartje."));
                b.npc(T("kraampje.2", "Goed. Luister. Dieverij doe je van kraampjes, van kistjes en, als het moet, van louche Mika's. NOOIT van een guh. Een guh beroven is als je eigen oortjes beroven."));
                b.npc(T("kraampje.3", "Steel een stukje taart van mijn kraampje. Ik kijk nu de andere kant op. Ik kijk héél erg de andere kant op."));
                b.npc(T("kraampje.4", "Dat kistje is ook om te oefenen. Peuter het open. Er zit bijna niks in."));
            }
            case "strikken" -> {
                b.npc(T("strikken.1", "(fluisterend) Sst. Niet bewegen. ...Nu wel. Kom maar. Héél zacht."));
                b.npc(T("strikken.2", "(fluisterend) Jagen is wachten. Je zet een strik, je loopt een stukje weg, en je wacht. Dieren komen pas als jij doet alsof je er niet bent."));
                b.doe(x -> GsTutorial.geefTot(x.speler(), "gs_strik", 1));
                b.sys(T("strikken.sys", "Jager Stilletjes leent je een strik."));
                b.npc(T("strikken.3", "(fluisterend) Ga op een kaal plekje in het veld staan en kies Zetten op de strik. Dan wachten. Is er iets in? Controleren."));
            }
            case "bank" -> {
                b.npc(T("bank.1", "Goedendag. Bank van Oud-Guhland, filiaal Guhschool. U bent klant nummer één. Van vandaag. En van gisteren."));
                b.npc(T("bank.2", "Wat u niet nodig hebt, legt u straks bij een bank neer. U haalt het bij elke bank weer op. Wij hebben er een tunnel voor. Vraagt u niet hoe. Ons loket gaat binnenkort open."));
                b.npc(Gezicht.DENKT, T("bank.3", "Een waarschuwing. Valt u om, dan blijft wat u bij u had een kwartiertje bij uw grafsteentje liggen. Wat op de bank ligt, ligt altijd veilig."));
                b.npc(T("bank.4", "Dan uw questlijst. Tabblad met het boekje. Rood heeft u nog niet gedaan, geel bent u mee bezig, groen is klaar. Klikt u op een quest, dan volgt u hem."));
            }
            case "bouwen" -> {
                b.npc(Gezicht.BLIJ, T("bouwen.1", "Hé! Welkom op mijn bouwplaats! Ja, het is een leeg veldje. Het is een héél veelbelovend leeg veldje."));
                b.npc(T("bouwen.2", "Bouwen is een skill, net als de rest. Je skill-icoon is grijs. Dat betekent: komt later. Hier op Oud-Guhland zeggen we: komt morgen."));
                b.npc(Gezicht.DENKT, T("bouwen.3", "Wat ik ga bouwen? Een huisje. Met een werkplaats. En een tuintje. Morgen begin ik. Dat zei ik gisteren ook."));
            }
            case "steiger" -> {
                b.npc(T("steiger.1", "Instappen? Rechtsklik op het bootje, Instappen. Ja, ook bij boten."));
                b.npc(Gezicht.DENKT, T("steiger.2", "In Knabbelstede zoekt de kok iets. De kok zoekt altijd iets. En de boerin heeft wolproblemen. Meer zeg ik niet. Ik roei."));
                b.npc(T("steiger.3", "Dat roze zeil? Van de Guhschool. Het is niet stoer, maar je ziet het van ver. Dat is ook wat waard."));
            }
            default -> {
            }
        }
        b.doe(x -> GsTutorial.praatKlaar(x.speler(), s));
        keuzes(b, s, false);
    }

    /** The station's choices ("Jij kiest"), coming back to the menu after each answer, plus "Ik ga aan de slag." to close. */
    static void keuzes(Bouwer b, GsTutorial.Station s, boolean terug) {
        List<Keuze> l = new ArrayList<>();
        switch (s.id()) {
            case "besturing" -> {
                l.add(keuze(T("besturing.k1", "Ik ken dit al. Mag ik overslaan?"), x -> {
                    x.npc(Gezicht.DENKT, T("besturing.k1a", "Mag ik? Natuurlijk mag je. Je gaat dan meteen naar Knabbelstede, met je startspullen. Zeker weten?"));
                    x.kies(keuze(T("besturing.k1j", "Ja, overslaan."), y -> y.doe(z -> GsGuhschool.overslaan(z.speler()))),
                            keuze(T("besturing.k1n", "Nee, toch maar niet."), y -> {
                                y.npc(Gezicht.BLIJ, T("besturing.k1nn", "Verstandig. Ik wijs je de weg."));
                                keuzes(y, s, true);
                            }));
                }));
                l.add(keuze(T("besturing.k2", "Waarom wijst u zoveel?"), x -> {
                    x.npc(T("besturing.k2a", "Omdat het werkt. Kijk maar. (wijst naar een wolk) Zie je? Die heb je nu ook gezien."));
                    keuzes(x, s, true);
                }));
            }
            case "inventaris" -> {
                l.add(antwoord(s, T("inventaris.k1", "Wat zit er in zakje veertien?"), Gezicht.DENKT, T("inventaris.k1a", "Een muis. Of een heel kleine trompet. Ik durf niet te kijken.")));
                l.add(antwoord(s, T("inventaris.k2", "Mag ik er nog een paar?"), Gezicht.NEUTRAAL, T("inventaris.k2a", "Nee. Achtentwintig is genoeg. Negenentwintig is hebberig.")));
            }
            case "bos" -> {
                l.add(antwoord(s, T("bos.k1", "Sorry, boompje."), Gezicht.BLIJ, T("bos.k1a", "Dank je. Hij zegt dat het goed is. Ik hoor dat soort dingen.")));
                l.add(antwoord(s, T("bos.k2", "Het is maar een boom."), Gezicht.VERDRIETIG, T("bos.k2a", "Dat zeggen ze over mij ook. \"Het is maar een houthakker.\"")));
            }
            case "vijver" -> {
                l.add(antwoord(s, T("vijver.k1", "Waarom heet u Aanbrand?"), Gezicht.BOOS, T("vijver.k1a", "Omdat ik aanbrand. Niet de vis. Ik. Van enthousiasme.")));
                l.add(antwoord(s, T("vijver.k2", "Bijten ze?"), Gezicht.DENKT, T("vijver.k2a", "Garnaaltjes? Nee. Ze kijken alleen heel teleurgesteld.")));
            }
            case "mijn" -> {
                l.add(antwoord(s, T("mijn.k1", "Wat zit er in dat gangetje?"), Gezicht.DENKT, T("mijn.k1a", "DAAR IS NIKS. NOU JA. EEN SPIN. HIJ HEET HENK. HIJ BETAALT GEEN HUUR.")));
                l.add(antwoord(s, T("mijn.k2", "De steen is leeg!"), Gezicht.DENKT, T("mijn.k2a", "LEGE STEEN? DAN WAS IEMAND JE VOOR. HIJ KOMT WEL TERUG. DE STEEN, NIET DIE IEMAND.")));
            }
            case "werkplaats" -> {
                l.add(antwoord(s, T("werkplaats.k1", "Waarom meet u alles twee keer?"), Gezicht.DENKT,
                        T("werkplaats.k1a", "De eerste keer meet ik. De tweede keer controleer ik of ik het goed gemeten had. De derde keer doe ik stiekem.")));
                l.add(antwoord(s, T("werkplaats.k2", "Kan ik ook iets moois maken?"), Gezicht.BLIJ,
                        T("werkplaats.k2a", "Later. Eerst iets nuttigs. Daarna iets moois. Daarna iets nuttigs dat mooi is. Dat heet een carrière.")));
            }
            case "oefenveld" -> l.add(antwoord(s, T("oefenveld.k1", "Slaan de poppen echt nooit terug?"), Gezicht.NEUTRAAL,
                    T("oefenveld.k1a", "Nooit. Eén keer bijna. Toen woei het. Ik heb het hem vergeven.")));
            case "schietbaan" -> {
                l.add(antwoord(s, T("schietbaan.k1", "Waarom heet u Mikmis?"), Gezicht.NEUTRAAL, T("schietbaan.k1a", "Familienaam. Mijn vader heette Mikmis. Mijn opa heette Mikmisweer.")));
                l.add(antwoord(s, T("schietbaan.k2", "Doe het eens voor?"), Gezicht.BLIJ, T("schietbaan.k2a", "Graag! (schiet) ...Zie je die meeuw daar? Nee? Precies. Ik ook niet meer.")));
            }
            case "toverkring" -> l.add(antwoord(s, T("toverkring.k1", "Zijn uw wenkbrauwen echt nog heel?"), Gezicht.BLIJ,
                    T("toverkring.k1a", "Bijna allebei. De linker is iets korter. Die is dapperder.")));
            case "rattenhok" -> {
                l.add(antwoord(s, T("rattenhok.k1", "Waarom bent u rattenvanger geworden?"), Gezicht.VERDRIETIG,
                        T("rattenhok.k1a", "Het stond in de krant. \"Gezocht: rattenvanger.\" Ik dacht dat er \"rattenvriend\" stond.")));
                l.add(antwoord(s, T("rattenhok.k2", "Helpt u mee?"), Gezicht.PANIEK, T("rattenhok.k2a", "Ik help mee door hier te staan. Dat is morele steun. Morele steun is ook steun.")));
            }
            case "kapel" -> {
                l.add(antwoord(s, T("kapel.k1", "Slaapt u?"), Gezicht.SLAPERIG, T("kapel.k1a", "Nee. Ik bid heel diep.")));
                l.add(antwoord(s, T("kapel.k2", "Waarom staat er een gezichtje in het altaar?"), Gezicht.DENKT,
                        T("kapel.k2a", "Dat is Sint-Hooi. Hij kijkt mee. Hij is van steen, dus hij zegt er niks van.")));
            }
            case "runen" -> l.add(antwoord(s, T("runen.k1", "Wie gebruikt al die runen?"), Gezicht.NEUTRAAL,
                    T("runen.k1a", "Sputter gebruikt ze op. Ik maak ze. Zo blijft de wereld in evenwicht.")));
            case "parcours" -> {
                l.add(antwoord(s, T("parcours.k1", "Waarom roept u steeds hupsakee?"), Gezicht.BLIJ,
                        T("parcours.k1a", "Omdat \"hupsakee\" de mooiste aanmoediging is. \"Goed zo\" is ook goed. Maar \"hupsakee\" springt.")));
                l.add(antwoord(s, T("parcours.k2", "Is er een record?"), Gezicht.DENKT, T("parcours.k2a", "Ja. Ikzelf. Ik heb hem nooit gelopen, maar ik heb hem wel heel snel uitgelegd.")));
            }
            case "moestuin" -> {
                l.add(antwoord(s, T("moestuin.k1", "Vindt u het niet zielig, wieden?"), Gezicht.VERDRIETIG,
                        T("moestuin.k1a", "Elke keer. Maar ze komen altijd terug. Dat is het mooie aan onkruid. En het vervelende.")));
                l.add(antwoord(s, T("moestuin.k2", "Waarom staat er een vogelverschrikker?"), Gezicht.DENKT,
                        T("moestuin.k2a", "Dat is Stro-Sjaak junior. Zijn vader staat in Knabbelstede. Hij is nog aan het oefenen. De vogels lachen hem uit.")));
            }
            case "kraampje" -> {
                l.add(antwoord(s, T("kraampje.k1", "Waarom laat u mensen stelen?"), Gezicht.DENKT, T("kraampje.k1a", "Zodat ik weet hoe ze het doen. Kennis is macht. En taart is taart.")));
                l.add(antwoord(s, T("kraampje.k2", "Mag ik de taart houden?"), Gezicht.BOOS, T("kraampje.k2a", "Hij is al van jou. Je hebt hem gestolen. Dat is precies het probleem.")));
            }
            case "strikken" -> {
                l.add(antwoord(s, T("strikken.k1", "Waarom fluistert u?"), Gezicht.NEUTRAAL, T("strikken.k1a", "(fluisterend) Ik fluister niet. Ik praat op jacht-volume.")));
                l.add(antwoord(s, T("strikken.k2", "MAG HET IETS HARDER?"), Gezicht.PANIEK, T("strikken.k2a", "(fluisterend) ...Nu zijn ze allemaal naar het vasteland gezwommen. Dank je.")));
            }
            case "bank" -> {
                l.add(antwoord(s, T("bank.k1", "Hoeveel heb ik op de bank?"), Gezicht.BLIJ, T("bank.k1a", "Nul. Een prachtig rond getal.")));
                l.add(antwoord(s, T("bank.k2", "Is de tunnel veilig?"), Gezicht.DENKT,
                        T("bank.k2a", "Heel veilig. Er wonen alleen een paar mollen in. Die werken hier. Ze krijgen betaald in wormen. Wij hebben een wormenkluis.")));
            }
            case "bouwen" -> l.add(antwoord(s, T("bouwen.k1", "Wanneer is het af?"), Gezicht.BLIJ, T("bouwen.k1a", "Morgen. Dat is het mooie aan morgen: het blijft altijd morgen.")));
            case "steiger" -> {
                l.add(antwoord(s, T("steiger.k1", "Kan ik later terug naar de Guhschool?"), Gezicht.NEUTRAAL, T("steiger.k1a", "Nee. Scholen zijn om van af te gaan. Zo hoort het.")));
                l.add(keuze(T("steiger.k2", "Varen maar!"), x -> {
                    x.npc(Gezicht.BLIJ, T("steiger.k2a", "Dat is de eerste keer dat iemand dat zegt. Meestal vragen ze of het eiland drijft."));
                    x.doe(y -> {
                        if (GsTutorial.magVaren(y.speler()) && GsGuhschool.opEiland(y.speler())) {
                            GsTick.vervang(y.speler(), new GsGuhschool.Instappen(GsGuhschool.steigerTile()));
                        }
                    });
                }));
            }
            default -> {
            }
        }
        l.add(keuze(terug ? T("tot_zo", "Tot zo!") : T("aan_de_slag", "Ik ga aan de slag."), x -> {
        }));
        b.kies(l);
    }

    /** An option whose answer is one line, then back to the menu. */
    private static Keuze antwoord(GsTutorial.Station s, Component vraag, Gezicht g, Component antwoord) {
        return keuze(vraag, x -> {
            x.npc(g, antwoord);
            keuzes(x, s, true);
        });
    }

    /** A hint for an open step (when you talk to the guide again), or null: the step's own tracker line. */
    @Nullable
    static Component hint(String stap) {
        return switch (stap) {
            case "inventaris.uitrusting" -> T("inventaris.h1", "Rechtsklik op je bijltje: Hanteer. Dan heb je hem in je poot en je zakken vrij.");
            case "besturing.camera", "besturing.zoom" -> T("besturing.h1", "Houd het muiswieltje ingedrukt en sleep, of gebruik de pijltjes. Met het wieltje zelf zoom je in en uit.");
            case "besturing.rechtsklik" -> T("besturing.h2", "Rechtsklik op mij. Ja, op mij. Ik bijt niet. Ik wijs alleen.");
            case "besturing.rennen" -> T("besturing.h3", "Het bolletje met het laarsje naast de kaart. Klik erop, of druk op R.");
            case "besturing.hekje" -> T("besturing.h4", "Het poortje. Daar. (wijst) Klik op de grond ernaast, dan lopen je pootjes erheen.");
            case "bos.hakken" -> T("bos.h1", "Klik op een gewone boom. Niet de eik. De eik is te deftig voor ons.");
            case "bos.vuur" -> T("bos.h2", "Klik op je tondeldoosje, Gebruik, en dan op je blok hout. Wel buiten, hè. Niet onder een dak.");
            case "vijver.vissen" -> T("vijver.h1", "Klik op het borrelplekje in het water. Het verhuist soms. Vissen zijn eigenwijs.");
            case "vijver.koken" -> T("vijver.h2", "Klik op het kookvuur met je rauwe garnaaltjes in je tas. Of op een eigen vuurtje.");
            case "vijver.eten" -> T("vijver.h3", "Rechtsklik op een gebakken garnaaltje, Eten. Smakelijk.");
            case "mijn.koper", "mijn.tin" -> T("mijn.h1", "KLIK OP DE STEEN, DAN HAK JE. ORANJE IS KOPER, GRIJS IS TIN.");
            case "mijn.smelten" -> T("mijn.h2", "DE OVEN STAAT ONDER HET AFDAK. KLIK EROP MET KOPER EN TIN IN JE TAS.");
            case "mijn.smeden" -> T("mijn.h3", "HET AAMBEELD! MET DE HAMER IN JE TAS. KIES DE DOLK.");
            case "werkplaats.potje" -> T("werkplaats.h1", "De draaischijf, met de zachte klei in je tas. Draaien. Niet te hard.");
            case "werkplaats.schachten" -> T("werkplaats.h2", "Mes, Gebruik, op het blok hout. Kies pijlschachten.");
            case "werkplaats.veren" -> T("werkplaats.h3", "Veertjes, Gebruik, op de schachten. Precies werk. Mijn soort werk.");
            case "oefenveld.aantrekken" -> T("oefenveld.h1", "Rechtsklik op je dolk: Hanteer! Op je schildje: Draag! In de rij!");
            case "oefenveld.stijl" -> T("oefenveld.h1b", "Het tabblad met de gekruiste zwaardjes! Precies, hard of veilig!");
            case "oefenveld.pop" -> T("oefenveld.h2", "Klik op een strooien pop, Slaan. Drie keer. Hij kan het hebben.");
            case "schietbaan.boog" -> T("schietbaan.h1", "Rechtsklik op je boog, Hanteer. Op je pijlen, Draag. Dan zitten ze in je koker.");
            case "schietbaan.schieten" -> T("schietbaan.h2", "Klik op een schijf, Schieten-op. Je stapt vanzelf naar de schuttersplek.");
            case "toverkring.boek" -> T("toverkring.h1", "Het tabblad met het boekje met sterretjes. Of lees het boek op de lessenaar.");
            case "toverkring.spreuk" -> T("toverkring.h2", "Klik op Gerrit, Betoveren. Een zuchtrune en een pruttelrune per keer.");
            case "rattenhok.rat" -> T("rattenhok.h1", "Klik op een rat, Aanvallen. Ik kijk wel. Van hieruit.");
            case "rattenhok.loot" -> T("rattenhok.h2", "Daar liggen botjes. Klik erop, Pakken. Ik raak ze niet aan.");
            case "kapel.begraven" -> T("kapel.h1", "Rechtsklik op je botjes. Begraven. Mompel.");
            case "kapel.gebed" -> T("kapel.h2", "Het tabblad met de gevouwen pootjes. Klik op een gebed, dan staat hij aan. Mompel.");
            case "kapel.altaar" -> T("kapel.h3", "Klik op het altaar, Bidden. Ogen dicht mag.");
            case "runen.steen" -> T("runen.h1", "Hoopje. Houweel. Hakken. Vijf.");
            case "runen.maken" -> T("runen.h2", "Altaar. Klik. Runen.");
            case "parcours.balk", "parcours.stenen", "parcours.zigzag", "parcours.ronde" -> T("parcours.h1", "Klik op de hindernis! Balk, stapstenen, zigzag, vlaggetje! HUPSAKEE!");
            case "moestuin.wieden" -> T("moestuin.h1", "Klik op een vakje, Harken. Met de hark in je tas.");
            case "moestuin.zaaien" -> T("moestuin.h2", "Klik op het schone vakje, Planten. Drie zaadjes en het schepje.");
            case "moestuin.kruid" -> T("moestuin.h3", "Klik op het kruidenbedje, Plukken. Het mag vies zijn. Het moet zelfs.");
            case "moestuin.schoon" -> T("moestuin.h4", "Rechtsklik op het vieze kruid, Schoonmaken.");
            case "kraampje.stelen" -> T("kraampje.h1", "Klik op mijn kraampje, Stelen-van. Ik kijk niet. Echt niet.");
            case "kraampje.kist" -> T("kraampje.h2", "Het kistje. Klik erop, Openpeuteren. Zachtjes.");
            case "strikken.zetten" -> T("strikken.h1", "(fluisterend) Ga in het veld staan. Strik. Zetten.");
            case "strikken.vangen" -> T("strikken.h2", "(fluisterend) Wachten... Zit er iets in? Klik op de strik, Controleren.");
            case "bank.questlijst" -> T("bank.h1", "Het tabblad met het boekje. Daar staan uw quests. Ook deze school.");
            case "steiger.instappen" -> T("steiger.h1", "Rechtsklik op het bootje, Instappen. Pootjes binnenboord.");
            default -> null;
        };
    }
}
