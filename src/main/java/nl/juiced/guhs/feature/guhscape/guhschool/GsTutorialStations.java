package nl.juiced.guhs.feature.guhscape.guhschool;

import static nl.juiced.guhs.feature.guhscape.guhschool.GsTT.T;
import static nl.juiced.guhs.feature.guhscape.guhschool.GsTutorial.anker;
import static nl.juiced.guhs.feature.guhscape.guhschool.GsTutorial.bij;
import static nl.juiced.guhs.feature.guhscape.guhschool.GsTutorial.dichtste;
import static nl.juiced.guhs.feature.guhscape.guhschool.GsTutorial.en;
import static nl.juiced.guhs.feature.guhscape.guhschool.GsTutorial.items;
import static nl.juiced.guhs.feature.guhscape.guhschool.GsTutorial.meld;
import static nl.juiced.guhs.feature.guhscape.guhschool.GsTutorial.of;
import static nl.juiced.guhs.feature.guhscape.guhschool.GsTutorial.tab;
import static nl.juiced.guhs.feature.guhscape.guhschool.GsTutorial.xp;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import javax.annotation.Nullable;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.guhscape.gevecht.GsVak;
import nl.juiced.guhs.feature.guhscape.guhschool.GsTutorial.Check;
import nl.juiced.guhs.feature.guhscape.guhschool.GsTutorial.Stap;
import nl.juiced.guhs.feature.guhscape.guhschool.GsTutorial.Station;
import nl.juiced.guhs.feature.guhscape.quest.GsQuest;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;

/**
 * The 19 stations of the Guhschool with their steps (ids, tracker lines, checks and targets as in guhscape/verhaal/GUHSCHOOL.md). The
 * first step of every station is "praten" (ticked by the end of the guide's first conversation, {@link GsTutorialGesprekken}).
 * Tabs: 0 inventaris, 1 uitrusting, 2 skills, 3 quests, 4 gebeden, 5 spreuken, 6 vrienden, 7 instellingen, 8 gevecht.
 */
final class GsTutorialStations {
    private GsTutorialStations() {
    }

    /** Builds one station. */
    private static final class B {
        final String id, gids;
        final List<Stap> stappen = new ArrayList<>();
        @Nullable
        Component klaar;

        B(String id, String gids, Component praten) {
            this.id = id;
            this.gids = gids;
            stappen.add(new Stap(id + ".praten", praten, p -> false, null, null));
        }

        B stap(String stap, Component tekst, Check check, @Nullable Function<ServerPlayer, GsQuest.Doel> doel, @Nullable Component reactie) {
            stappen.add(new Stap(id + "." + stap, tekst, check, doel, reactie));
            return this;
        }

        B stap(String stap, Component tekst, Check check, @Nullable Function<ServerPlayer, GsQuest.Doel> doel) {
            return stap(stap, tekst, check, doel, null);
        }

        B klaar(Component c) {
            this.klaar = c;
            return this;
        }

        Station maak() {
            return new Station(id, gids, List.copyOf(stappen), klaar);
        }
    }

    static List<Station> maak() {
        GsTutorial.MELDINGEN.clear();
        List<Station> l = new ArrayList<>();

        // 1. Schoolplein: Juf Wijsvinger (besturing en camera)
        l.add(new B("besturing", "juf_wijsvinger", T("besturing.praten", "Praat met Juf Wijsvinger."))
                .stap("camera", T("besturing.camera", "Draai de camera om je heen (muiswieltje ingedrukt, of de pijltjes)."), meld("camera"), null,
                        T("besturing.r.camera", "Rond en rond. Zo zie je alles. Behalve je eigen oortjes, dat lukt nooit."))
                .stap("zoom", T("besturing.zoom", "Zoom in en uit met het muiswieltje."), meld("zoom"), null)
                .stap("rechtsklik", T("besturing.rechtsklik", "Rechtsklik op Juf Wijsvinger."), meld("rechtsklik.juf_wijsvinger"), null,
                        T("besturing.r.rechtsklik", "Zie je? \"Praten-met Juf Wijsvinger.\" Heel beleefd. En daaronder \"Overslaan\". Dat is voor guhs die al alles weten. Of denken te weten."))
                .stap("rennen", T("besturing.rennen", "Zet Rennen aan (het bolletje naast de kaart, of R)."), GsTutorial.rennen(), null,
                        T("besturing.r.rennen", "Rennen kost adem, maar je adem komt vanzelf terug. Loop nu naar het poortje. Ik wijs wel waar het is. Daar."))
                .stap("hekje", T("besturing.hekje", "Loop naar het poortje."), bij("besturing_hekje", 1), anker("besturing_hekje"))
                .klaar(T("besturing.klaar", "Prachtig gelopen. Je hebt aanleg. Of benen. Allebei, denk ik.")).maak());

        // 2. Zakkenhoek: Opa Zakkenvol (inventaris, onderzoeken, uitrusting)
        l.add(new B("inventaris", "opa_zakkenvol", T("inventaris.praten", "Praat met Opa Zakkenvol."))
                .stap("tab", T("inventaris.tab", "Open je inventaris (het tabblad met het rugzakje)."), tab(0), null)
                .stap("onderzoek", T("inventaris.onderzoek", "Onderzoek Opa Zakkenvol (rechtsklik, Onderzoeken)."), meld("onderzoek.opa_zakkenvol"), null,
                        T("inventaris.r.onderzoek", "Klopt. Zakje veertien piept. Laat maar."))
                // het bijltje vasthouden (Hanteer); zolang niemand een draagbaar bijltje registreert: het tabblad Uitrusting openen
                .stap("uitrusting", T("inventaris.uitrusting", "Houd je bijltje vast (Hanteer), en kijk in het tabblad Uitrusting."),
                        of(GsTutorial.gedragen(GsVak.WAPEN, "gs_brons_bijl"), en(tab(1), GsTutorial.nietDraagbaar("gs_brons_bijl"))), null)
                .klaar(T("inventaris.klaar", "Hup, naar het bos. Zakje veertien, stil jij.")).maak());

        // 3. Splinterbosje: Houthakker Splinter (Houthakken + Vuurmaken)
        l.add(new B("bos", "houthakker_splinter", T("bos.praten", "Praat met Houthakker Splinter."))
                .stap("hakken", T("bos.hakken", "Hak een blok hout van een gewone boom."), xp(GsSkill.HOUTHAKKEN),
                        dichtste("bos_boom_1", "bos_boom_2", "bos_boom_3", "bos_boom_4", "bos_boom_5", "bos_boom_6", "bos_boom_7", "bos_boom_8"),
                        T("bos.r.hakken", "Sorry, boompje."))
                .stap("vuur", T("bos.vuur", "Stook een vuurtje: gebruik je tondeldoosje op je blok hout."), xp(GsSkill.VUURMAKEN), anker("vuurmaken_plek"))
                .klaar(T("bos.klaar", "Mooi vuurtje. Zo eindigt een boom: als gezelligheid. Ik vind dat een troost. (snuft)")).maak());

        // 4. Aanbrandvijver: Visvrouw Aanbrand (Vissen + Koken + eten)
        l.add(new B("vijver", "visvrouw_aanbrand", T("vijver.praten", "Praat met Visvrouw Aanbrand."))
                .stap("vissen", T("vijver.vissen", "Vang twee garnaaltjes op het borrelplekje."), items(2, "gs_rauwe_garnalen", "gs_garnalen", "gs_verbrande_garnalen"),
                        GsTutorial.visplek())
                .stap("koken", T("vijver.koken", "Bak een garnaaltje op het kookvuur."), items(1, "gs_garnalen", "gs_verbrande_garnalen"), anker("koken_vuur"),
                        T("vijver.r.koken", "Knapperig of niet, het is jouw eerste. Bij mij heet zwart knapperig. Hoe beter je kookt, hoe minder knapperig."))
                .stap("eten", T("vijver.eten", "Eet een garnaaltje op (rechtsklik, Eten)."), meld("eten"), null)
                .klaar(T("vijver.klaar", "Je eerste maaltje! Niet eens knapperig. Jammer. Ga maar naar Bonk. Je hoort hem vanzelf.")).maak());

        // 5. Bonks Mijngangetje: Smid Bonk (Mijnbouw + Smeden)
        l.add(new B("mijn", "smid_bonk", T("mijn.praten", "Praat met Smid Bonk."))
                .stap("koper", T("mijn.koper", "Hak een brokje koper (de oranje steen)."), items(1, "gs_erts_koper", "gs_staaf_brons", "gs_brons_dolk"),
                        dichtste("mijn_koper_1", "mijn_koper_2", "mijn_koper_5"))
                .stap("tin", T("mijn.tin", "Hak een brokje tin (de grijze steen)."), items(1, "gs_erts_tin", "gs_staaf_brons", "gs_brons_dolk"),
                        dichtste("mijn_tin_3", "mijn_tin_4"))
                .stap("smelten", T("mijn.smelten", "Smelt koper en tin tot brons in de oven."), items(1, "gs_staaf_brons", "gs_brons_dolk"), anker("smeden_oven"))
                .stap("smeden", T("mijn.smeden", "Smeed een bronzen dolk op het aambeeld."), items(1, "gs_brons_dolk"), anker("smeden_aambeeld"))
                .klaar(T("mijn.klaar", "MOOI! KLEIN, PUNTIG EN EERLIJK. NET ALS IK. ...behalve het puntig. Doe voorzichtig, hè.")).maak());

        // 6. Priegelwerkplaats: Juffrouw Priegel (Ambacht + Pijlmaken)
        l.add(new B("werkplaats", "juffrouw_priegel", T("werkplaats.praten", "Praat met Juffrouw Priegel."))
                .stap("potje", T("werkplaats.potje", "Draai een potje van klei op de draaischijf (Ambacht)."), items(1, "gs_ongebakken_pot", "gs_ongebakken_kom"),
                        anker("ambacht_pottenbak"), T("werkplaats.r.potje", "Scheef? Dat heet handgemaakt. Daar betalen ze in Tikkerdam extra voor."))
                .stap("schachten", T("werkplaats.schachten", "Snijd pijlschachten: gebruik je mes op een blok hout (Pijlmaken)."),
                        items(15, "gs_pijlschacht", "gs_gevederde_schacht"), anker("pijlmaken_tafel"))
                .stap("veren", T("werkplaats.veren", "Zet er veertjes op: gebruik de veren op de schachten."), items(1, "gs_gevederde_schacht"), anker("pijlmaken_tafel"))
                .klaar(T("werkplaats.klaar", "Kale pijlen met veertjes. Recht. Bijna recht. Neem ze mee naar de schietbaan, daar staat iemand die ze hard nodig heeft. Heel hard.")).maak());

        // 7. Oefenveld: Sergeant Stoerpoot (melee)
        l.add(new B("oefenveld", "sergeant_stoerpoot", T("oefenveld.praten", "Praat met Sergeant Stoerpoot."))
                // dolk hanteren en het schildje dragen (agent gevecht); het houten schildje bestaat nog niet: dan alleen de dolk
                .stap("aantrekken", T("oefenveld.aantrekken", "Hanteer je dolk en draag je schildje."),
                        en(GsTutorial.gedragen(GsVak.WAPEN, "gs_brons_dolk", "gs_brons_zwaard"),
                                of(GsTutorial.gedragen(GsVak.SCHILD, "gs_houten_schild"), GsTutorial.nietDraagbaar("gs_houten_schild"))), null)
                .stap("stijl", T("oefenveld.stijl", "Kies een aanvalsstijl (tabblad Gevecht)."), tab(8), null)
                // TODO gevecht: een echte oefenpop (een GsVechter die niet terugslaat) met "Aanvallen"; nu: de tijdelijke actie "Slaan".
                .stap("pop", T("oefenveld.pop", "Sla een oefenpop drie keer."), meld("pop", 3),
                        dichtste("oefenveld_pop_1", "oefenveld_pop_2", "oefenveld_pop_3", "oefenveld_pop_4", "oefenveld_pop_5"))
                .klaar(T("oefenveld.klaar", "Goed geslagen. De pop vergeeft het je. Ga nu naar Mikmis, de schietbaan. Blijf wel áchter hem staan. Altijd áchter hem.")).maak());

        // 8. Schietbaan: Schutter Mikmis (Boogschieten)
        l.add(new B("schietbaan", "schutter_mikmis", T("schietbaan.praten", "Praat met Schutter Mikmis."))
                .stap("boog", T("schietbaan.boog", "Hanteer je boog en draag je pijlen."),
                        en(GsTutorial.gedragen(GsVak.WAPEN, "gs_gewoon_kortboog", "gs_eiken_kortboog"), GsTutorial.gedragen(GsVak.MUNITIE, "gs_brons_pijl")), null)
                // TODO gevecht: een schietschijf als echt doelwit (een GsVechter); nu: de tijdelijke actie "Schieten-op" (kost een pijl).
                .stap("schieten", T("schietbaan.schieten", "Schiet drie keer op een schijf."), meld("schot", 3), anker("schietbaan_doel_2"),
                        T("schietbaan.r.schieten", "RAAK! Was dat raak? Dat was raak! Ik heb het gezien! Met mijn goede oog!"))
                .klaar(T("schietbaan.klaar", "Drie keer raak. Dat is drie meer dan ik deze week. Ga maar naar Sputter. Neem je wenkbrauwen in acht.")).maak());

        // 9. Toverkring: Tovenaar Sputter (Magie)
        l.add(new B("toverkring", "tovenaar_sputter", T("toverkring.praten", "Praat met Tovenaar Sputter."))
                .stap("boek", T("toverkring.boek", "Open je spreukenboek (tabblad Spreuken, of het boek op de lessenaar)."), of(tab(5), meld("boek")), anker("magie_boek"))
                // TODO gevecht: Gerrit als echt doelwit voor de Zuchtprik uit het spreukenboek; nu: de tijdelijke actie "Betoveren" (kost de runen).
                .stap("spreuk", T("toverkring.spreuk", "Betover de oefenpop met een Zuchtprik."), meld("spreuk"), anker("magie_pop"),
                        T("toverkring.r.spreuk", "Ooh! Hij brandt niet! Goed zo. De vorige keer brandde Gerrit wel. Gerrit is de derde Gerrit."))
                .klaar(T("toverkring.klaar", "Je bent een natuurtalent. Je wenkbrauwen zitten er nog allebei. Ga nu maar naar het rattenhok. Daar wordt het echt.")).maak());

        // 10. Rattenhok: Rattenvanger Piepschuw (gevecht in het echt)
        l.add(new B("rattenhok", "rattenvanger_piepschuw", T("rattenhok.praten", "Praat met Rattenvanger Piepschuw."))
                // de echte kelderratten van agent gevecht (spawnpunt GsMonsters.EXTRA), melding uit GsMonsterBrein.dood
                .stap("rat", T("rattenhok.rat", "Versla een kelderrat."), meld("dood.gs_rat"), GsTutorial.rat(),
                        T("rattenhok.r.rat", "Is hij weg? Echt weg? In Oud-Guhland is weg ook echt weg. Dus kies goed wie je slaat. Ongedierte en monsters, prima. Een guh? NOOIT."))
                .stap("loot", T("rattenhok.loot", "Raap de botjes op (Pakken)."), items(1, "minecraft:bone", "gs_botten", "gs_rattenbotten"), GsTutorial.rat(),
                        T("rattenhok.r.loot", "Botjes. Broeder Mompel weet wat je ermee doet. Ik wil het niet weten."))
                .klaar(T("rattenhok.klaar", "In Knabbelstede geeft Juf Snuitje je taakjes: versla zoveel van dit, zoveel van dat. Monsterjacht heet dat. Ik kreeg \"versla één mug\". Ik zit nog op nul.")).maak());

        // 11. Kapelletje: Broeder Mompel (Gebed)
        l.add(new B("kapel", "broeder_mompel", T("kapel.praten", "Praat met Broeder Mompel."))
                .stap("begraven", T("kapel.begraven", "Begraaf de botjes (rechtsklik, Begraven)."), xp(GsSkill.GEBED), anker("gebed_graf"))
                .stap("gebed", T("kapel.gebed", "Zet een gebed aan (het tabblad met de gevouwen pootjes)."), GsTutorial.gebedAan(), null)
                // "Bidden-bij" het altaar van het eiland vult de echte gebedspunten bij (GsGebeden.herstel)
                .stap("altaar", T("kapel.altaar", "Bid bij het altaar."), meld("altaar"), anker("gebed_altaar"))
                .klaar(T("kapel.klaar", "Mooi gebeden. Ik heb het niet gezien, ik had mijn ogen dicht. Dat hoort zo. Mompel.")).maak());

        // 12. Runensteentje: Meester Kribbel (Runenmaken)
        l.add(new B("runen", "meester_kribbel", T("runen.praten", "Praat met Meester Kribbel."))
                .stap("steen", T("runen.steen", "Hak vijf blanco runensteentjes van het hoopje."), of(items(5, "gs_krabbelsteen"), xp(GsSkill.RUNENMAKEN)),
                        anker("runen_steenhoop"))
                .stap("maken", T("runen.maken", "Maak er runen van op het runensteentje."), xp(GsSkill.RUNENMAKEN), anker("runen_altaar"))
                .klaar(T("runen.klaar", "Mooi. Kras. Nu weg. Ik moet krassen.")).maak());

        // 13. Hupsakeebaan: Coach Hupsakee (Behendigheid, skills-dorp place GS)
        l.add(new B("parcours", "coach_hupsakee", T("parcours.praten", "Praat met Coach Hupsakee."))
                .stap("balk", T("parcours.balk", "Loop over de evenwichtsbalk."), meld("obstakel.gs_balk"), anker("parcours_balk"))
                .stap("stenen", T("parcours.stenen", "Spring over de stapstenen."), meld("obstakel.gs_stenen"), anker("parcours_stapstenen"))
                .stap("zigzag", T("parcours.zigzag", "Klauter over de zigzag."), meld("obstakel.gs_zigzag"), anker("parcours_zigzag"))
                .stap("ronde", T("parcours.ronde", "Tik het vlaggetje aan bij de finish."), meld("obstakel.gs_vlag"), anker("parcours_eind"))
                .klaar(T("parcours.klaar", "FINISH! Fantastisch! Wereldrecord! Nou ja. Eilandrecord. Nou ja. Het record van vandaag. Hupsakee!")).maak());

        // 14. Moestuintje: Tuinvrouw Onkruid (Landbouw + Kruidenkunde, skills-dorp place GS)
        l.add(new B("moestuin", "tuinvrouw_onkruid", T("moestuin.praten", "Praat met Tuinvrouw Onkruid."))
                .stap("wieden", T("moestuin.wieden", "Wied een moestuinvakje (Harken)."), GsTutorial.moestuin(false), dichtste("landbouw_vak_1", "landbouw_vak_2"),
                        T("moestuin.r.wieden", "Sorry, jongens."))
                .stap("zaaien", T("moestuin.zaaien", "Zaai je aardappelzaadjes in het vakje."), GsTutorial.moestuin(true), dichtste("landbouw_vak_1", "landbouw_vak_2"))
                .stap("kruid", T("moestuin.kruid", "Pluk een kruid van het kruidenbedje."), items(1, "gs_vuil_bermkruid", "gs_bermkruid"), anker("kruiden_bed"))
                .stap("schoon", T("moestuin.schoon", "Maak het kruid schoon (Kruidenkunde)."), items(1, "gs_bermkruid"), null)
                .klaar(T("moestuin.klaar", "Prachtig. Je hebt groene pootjes. Nou ja, bruine. Dat is modder. Dat hoort erbij.")).maak());

        // 15. Oefenkraampje: Kramer Achterdocht (Dieverij, skills-dorp place GS)
        l.add(new B("kraampje", "kramer_achterdocht", T("kraampje.praten", "Praat met Kramer Achterdocht."))
                .stap("stelen", T("kraampje.stelen", "Steel een stukje taart van het oefenkraampje."), meld("kraam.oefenkraam"), anker("dieverij_kraam"),
                        T("kraampje.r.stelen", "HÉ! ...O nee, dat was de bedoeling. Ga door. Ik kijk nog steeds de andere kant op."))
                .stap("kist", T("kraampje.kist", "Peuter het oefenkistje open."), meld("kist.oefenkistje"), anker("dieverij_kist"))
                .klaar(T("kraampje.klaar", "Mooi gedaan. Ik vertrouw je nog steeds niet. Dat is een compliment. Ga nu. Langzaam. Met je pootjes waar ik ze kan zien.")).maak());

        // 16. Strikkenveldje: Jager Stilletjes (Jagen)
        l.add(new B("strikken", "jager_stilletjes", T("strikken.praten", "Praat met Jager Stilletjes."))
                .stap("zetten", T("strikken.zetten", "Zet de strik op een strikplekje (rechtsklik, Zetten)."), meld("val.gezet"), dichtste("jagen_strik_1", "jagen_strik_2"))
                .stap("vangen", T("strikken.vangen", "Wacht op een vangst en haal hem op (Controleren)."), xp(GsSkill.JAGEN), dichtste("jagen_strik_1", "jagen_strik_2"))
                .klaar(T("strikken.klaar", "(fluisterend) Gevangen. Mooi. Ik zou juichen, maar dan schrikken ze. Ik juich binnenin.")).maak());

        // 17. Bankhuisje: Juffrouw Kluis (bank + questlijst). TODO bank: storten/opnemen zodra er een bank is.
        l.add(new B("bank", "juffrouw_kluis", T("bank.praten", "Praat met Juffrouw Kluis."))
                .stap("questlijst", T("bank.questlijst", "Open je questlijst (het tabblad met het boekje)."), tab(3), null)
                .klaar(T("bank.klaar", "Daar ligt uw boot. Ik zou \"tot ziens\" zeggen, maar ik zeg liever \"tot storten\".")).maak());

        // 18. Bouwkavel: Timmerguh Morgen (Bouwen, komt later)
        l.add(new B("bouwen", "timmerguh_morgen", T("bouwen.praten", "Praat met Timmerguh Morgen."))
                .klaar(T("bouwen.klaar", "Kom gerust terug als het af is. Of als het begonnen is. Of als ik mijn helmpje gevonden heb. O, hij zit op mijn hoofd.")).maak());

        // 19. Steiger: Schipper Roeisnor (de boot; "instappen" is the end: GsTutorial.afronden)
        l.add(new B("steiger", "schipper_roeisnor", T("steiger.praten", "Praat met Schipper Roeisnor."))
                .stap("instappen", T("steiger.instappen", "Stap in het bootje naar Knabbelstede."), p -> false, anker("steiger_boot"))
                .maak());
        return l;
    }
}
