package nl.juiced.guhs.feature.guhscape.quest;

import static nl.juiced.guhs.feature.guhscape.quest.GsGesprek.keuze;
import static nl.juiced.guhs.feature.guhscape.quest.GsQT.T;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.quest.GsGesprek.Bouwer;
import nl.juiced.guhs.feature.guhscape.quest.GsGesprek.Gezicht;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;

/**
 * Quest 1, <b>De Vlaaibelasting</b> (VERHAAL hoofdstuk 3): Kok Puddingbeen needs an egg, a bucket of milk and a pot of flour for the
 * Vlaaitol; the twist is that he bakes in his sleep. Step 1 = gathering (counters {@code ei}, {@code melk}, {@code meel} = handed
 * in; clues {@code klomp} (the nest), {@code deeg} (Dientje), {@code nacht} (the miller)), step 2 = all handed in (the twist).
 */
public final class KokQuest extends GsQuest {
    public static final String ID = "vlaaibelasting";
    static final String KOK = "kok_puddingbeen";

    KokQuest() {
        super(ID, 1);
    }

    @Override
    public Component naam() {
        return T("kok.naam", "De Vlaaibelasting");
    }

    @Override
    public List<GsQuestBeloning> beloningen() {
        return List.of(GsQuestBeloning.xp(GsSkill.KOKEN, 500), GsQuestBeloning.item("guhs:gs_koksmuts", 1), GsQuestBeloning.item("guhs:gs_oefenvlaai", 3),
                GsQuestBeloning.regel(T("kok.beloning_oven", "Je mag de oven van het Kookhuis gebruiken")));
    }

    private static boolean in(ServerPlayer p, String wat) {
        return GsQuests.vlag(p, ID, wat);
    }

    // =====================================================================================================================
    // journal + tracker
    // =====================================================================================================================

    @Override
    public List<Regel> dagboek(ServerPlayer p) {
        List<Regel> l = new ArrayList<>();
        GsQuestStatus s = GsQuests.status(p, ID);
        if (s == GsQuestStatus.NIET_BEGONNEN) {
            l.add(Regel.van(T("kok.log.start", "Kok Puddingbeen staat in het Kookhuis van Knabbelstede te bibberen. Misschien moet je vragen waarom. En hem een stoel geven.")));
            return l;
        }
        if (s == GsQuestStatus.KLAAR) {
            l.add(new Regel(T("kok.log.bezig", "Vandaag komt Keurmeester Proefneus de Vlaaitol proeven. Wordt hij afgekeurd, dan heet het stadje voortaan Kruimelstede. De voorraadkast is leeg, dus Kok Puddingbeen heeft nodig:"), true));
            l.add(Regel.van(T("kok.log.klaar", "De vlaai is goedgekeurd en Knabbelstede blijft Knabbelstede. De dief bleek de kok zelf te zijn: hij bakt in zijn slaap. Zevenendertig oefenvlaaien gaan als vooruitbetaling naar Tikkerdam. De kok is opgelucht, en daardoor erg zenuwachtig.")));
            l.add(Regel.van(GsQuests.VOLTOOID));
            return l;
        }
        l.add(Regel.van(T("kok.log.bezig", "Vandaag komt Keurmeester Proefneus de Vlaaitol proeven. Wordt hij afgekeurd, dan heet het stadje voortaan Kruimelstede. De voorraadkast is leeg, dus Kok Puddingbeen heeft nodig:")));
        l.add(new Regel(T("kok.log.ei", "  een vers ei (Kippenhof)"), in(p, "ei")));
        l.add(new Regel(T("kok.log.melk", "  een emmer verse melk (Koeienwei)"), in(p, "melk")));
        l.add(new Regel(T("kok.log.meel", "  een pot fijn meel (molen De Knarsende Wiek)"), in(p, "meel")));
        if (GsQuests.stap(p, ID) >= 2) {
            l.add(Regel.van(T("kok.log.alles", "Alles is er. Kok Puddingbeen ruikt iets uit de kelder. Praat met hem.")));
        } else {
            l.add(Regel.van(T("kok.log.wie", "Wie heeft de voorraadkast leeggehaald? Kip Gerda weet het misschien. Ze zegt alleen niks.")));
        }
        return l;
    }

    @Override
    public Tracker tracker(ServerPlayer p) {
        GsQuestStatus s = GsQuests.status(p, ID);
        if (s == GsQuestStatus.KLAAR) {
            return null;
        }
        if (s == GsQuestStatus.NIET_BEGONNEN) {
            return new Tracker(T("kok.trk.start", "Praat met Kok Puddingbeen voor het Kookhuis."), List.of(), GsQuestDoelen.npc(p, KOK));
        }
        boolean ei = in(p, "ei") || GsBoerderij.heeft(p, GsQuestItems.EI.get());
        boolean melk = in(p, "melk") || GsBoerderij.heeft(p, GsQuestItems.EMMER_MELK.get());
        boolean meel = in(p, "meel") || GsBoerderij.heeft(p, GsQuestItems.POT_MEEL.get());
        List<Vink> lijst = List.of(
                new Vink(T("kok.trk.ei", "Vers ei: %s/1", ei ? 1 : 0), in(p, "ei")),
                new Vink(T("kok.trk.melk", "Emmer melk: %s/1", melk ? 1 : 0), in(p, "melk")),
                new Vink(T("kok.trk.meel", "Pot meel: %s/1", meel ? 1 : 0), in(p, "meel")));
        if (GsQuests.stap(p, ID) >= 2 || ei && melk && meel) {
            return new Tracker(GsQuests.stap(p, ID) >= 2 ? T("kok.trk.kelder", "Praat met Kok Puddingbeen. Wat ruikt daar zo lekker?")
                    : T("kok.trk.breng", "Breng alles naar Kok Puddingbeen."), lijst, GsQuestDoelen.npc(p, KOK));
        }
        if (!ei) {
            return new Tracker(T("kok.trk.raap", "Raap een vers ei in het Kippenhof."), lijst,
                    GsQuestDoelen.blok(p, GsQuestPlekken.NESTEN[0], GsQuestPlekken.P_NESTEN[0]));
        }
        if (!melk) {
            if (!GsBoerderij.heeft(p, GsQuestItems.EMMER.get())) {
                return new Tracker(T("kok.trk.emmer", "Je hebt een lege emmer nodig. Koopman Allesheb heeft er altijd een."), lijst, GsQuestDoelen.npc(p, "koopman_allesheb"));
            }
            GsQuest.Doel wei = GsQuestDoelen.plek(p, new int[] {GsQuestPlekken.KOEIEN[0], GsQuestPlekken.KOEIEN[1], GsQuestPlekken.KOEIEN[2]}, new int[] {6, 0, 17});
            return new Tracker(T("kok.trk.melken", "Melk een koe in de Koeienwei."), lijst, GsQuestDoelen.dier(p, Cow.class, e -> true, wei));
        }
        if (!GsBoerderij.heeft(p, GsQuestItems.POT.get())) {
            return new Tracker(T("kok.trk.pot", "Je hebt een lege pot nodig. Koopman Allesheb heeft er vast een."), lijst, GsQuestDoelen.npc(p, "koopman_allesheb"));
        }
        if (GsBoerderij.meelInBak(p) > 0) {
            return new Tracker(T("kok.trk.schep", "Schep het meel uit de meelbak met je pot."), lijst,
                    GsQuestDoelen.blok(p, GsQuestPlekken.MEELBAK, GsQuestPlekken.P_MEELBAK));
        }
        if (GsBoerderij.trechterVol(p)) {
            return new Tracker(T("kok.trk.hendel", "Haal de hendel van de molen over."), lijst, GsQuestDoelen.blok(p, GsQuestPlekken.HENDEL, GsQuestPlekken.P_HENDEL));
        }
        if (GsBoerderij.heeft(p, GsQuestItems.GRAAN.get())) {
            return new Tracker(T("kok.trk.trechter", "Doe het graan in de trechter van de molen."), lijst,
                    GsQuestDoelen.blok(p, GsQuestPlekken.TRECHTER, GsQuestPlekken.P_TRECHTER));
        }
        return new Tracker(T("kok.trk.graan", "Pluk graan op het akkertje bij de molen."), lijst, GsQuestDoelen.plek(p, new int[] {40, 7, 86}, new int[] {14, 0, 6}));
    }

    // =====================================================================================================================
    // talking
    // =====================================================================================================================

    static void praat(Bouwer g) {
        ServerPlayer p = g.speler();
        switch (GsQuests.status(p, ID)) {
            case NIET_BEGONNEN -> {
                g.npc(Gezicht.PANIEK, T("kok.a1", "Nee. Nee nee nee nee. Nee. Oh, hallo. NEE."));
                g.kies(keuze(T("kok.k1a", "Gaat het wel?"), x -> {
                    x.jij(T("kok.k1a", "Gaat het wel?"));
                    x.npc(Gezicht.PANIEK, T("kok.a2", "Het gaat prima! Ik stort alleen een beetje in. Dat doe ik elk jaar rond deze tijd."));
                    verhaal(x);
                }), keuze(T("kok.k1b", "Wat is er met je benen?"), x -> {
                    x.jij(T("kok.k1b", "Wat is er met je benen?"));
                    x.npc(Gezicht.VERDRIETIG, T("kok.a3", "Puddingbenen. Heb ik van mijn vader. Hij was ook kok. Hij stortte ook altijd in."));
                    verhaal(x);
                }), keuze(T("kok.k1c", "Ik loop wel even door."), x -> {
                    x.jij(T("kok.k1c", "Ik loop wel even door."));
                    x.npc(Gezicht.PANIEK, T("kok.a4", "Ja. Ja, goed. Loop door. Laat een bibberende kok achter. Ik red me wel. Niet."));
                }));
            }
            case BEZIG -> {
                if (GsQuests.stap(p, ID) >= 2) {
                    twist(g);
                } else {
                    tussendoor(g);
                }
            }
            case KLAAR -> g.npc(Gezicht.NEUTRAAL, p.getRandom().nextBoolean() ? T("kok.na1", "Ik slaap nu met een wekker. En een deegroller. Voor de zekerheid.")
                    : T("kok.na2", "Ben je ooit zo rustig geweest dat je er zenuwachtig van werd? Ik nu wel."));
        }
    }

    private static void verhaal(Bouwer g) {
        g.npc(T("kok.b1", "Vandaag komt Keurmeester Proefneus uit Tikkerdam. Voor de Vlaaitol."));
        g.jij(T("kok.b2", "De Vlaaitol?"));
        g.npc(T("kok.b3", "Elk jaar betaalt Knabbelstede één vlaai belasting. Eén maar, maar dan wel een volmaakte. Keurt hij hem af, dan zijn we Knabbelstede niet meer. Dan heten we Kruimelstede."));
        g.npc(Gezicht.DENKT, T("kok.b4", "Dat staat in de oorkonde. Met een zegel. Er zitten kruimels op."));
        g.jij(T("kok.b5", "En wat is het probleem?"));
        g.npc(Gezicht.PANIEK, T("kok.b6", "De voorraadkast is leeg! Geen ei, geen melk, geen meel. Gisteravond zat hij nog vol, vanochtend: niks. Nou ja, één rozijn. Die heeft nooit iemand gewild."));
        menu2(g);
    }

    private static void menu2(Bouwer g) {
        g.kies(keuze(T("kok.k2a", "Ik haal het wel voor je."), x -> {
            x.jij(T("kok.k2a", "Ik haal het wel voor je."));
            start(x);
        }), keuze(T("kok.k2b", "Wie heeft het gepakt?"), x -> {
            x.jij(T("kok.k2b", "Wie heeft het gepakt?"));
            x.npc(Gezicht.PANIEK, T("kok.c1", "Weet ik niet! Een dief! Een spook! Een héél hongerige mot!"));
            menu2(x);
        }), keuze(T("kok.k2c", "Klinkt als jouw probleem."), x -> {
            x.jij(T("kok.k2c", "Klinkt als jouw probleem."));
            x.npc(Gezicht.BOOS, T("kok.c2", "Het IS mijn probleem! Daarom praat ik er ook zo hard over!"));
        }));
    }

    private static void start(Bouwer g) {
        g.npc(Gezicht.BLIJ, T("kok.d1", "Echt waar? O, dank je, dank je. Ik zou je knuffelen, maar dan zakken mijn benen in."));
        g.npc(T("kok.d2", "Ik heb nodig: één vers ei, een emmer verse melk en een pot fijn meel. Hier zijn een lege emmer en een lege pot. Die waren leeg, daarom staan ze er nog."));
        g.doe(x -> {
            ServerPlayer p = x.speler();
            GsQuests.start(p, ID);
            GsQuestBeloning.geefOfLeg(p, new ItemStack(GsQuestItems.EMMER.get()));
            GsQuestBeloning.geefOfLeg(p, new ItemStack(GsQuestItems.POT.get()));
        });
        g.sys(T("kok.d3", "Kok Puddingbeen geeft je een lege emmer en een lege pot."));
        g.npc(T("kok.d4", "De kippen lopen op het Kippenhof, de koeien staan in de Koeienwei. Meel maak je in molen De Knarsende Wiek, bij Molenaar Wiekewaai."));
        g.npc(Gezicht.DENKT, T("kok.d5", "Hij legt graag uit hoe het moet. Lang ook."));
    }

    /** Hands in what the player carries, one line per thing; all three in: the twist. */
    private static void tussendoor(Bouwer g) {
        g.npc(Gezicht.PANIEK, T("kok.e1", "En? Heb je het? Zeg ja. Zeg niks als het nee is."));
        g.doe(x -> {
            ServerPlayer p = x.speler();
            boolean iets = false;
            if (!in(p, "ei") && GsInventaris.verwijder(p, GsQuestItems.EI.get(), 1)) {
                GsQuests.zetTeller(p, ID, "ei", 1);
                x.npc(Gezicht.BLIJ, T("kok.e2", "Een ei!"));
                iets = true;
            }
            if (!in(p, "melk") && GsInventaris.verwijder(p, GsQuestItems.EMMER_MELK.get(), 1)) {
                GsQuests.zetTeller(p, ID, "melk", 1);
                x.npc(Gezicht.BLIJ, T("kok.e3", "Melk! Nog lauw!"));
                iets = true;
            }
            if (!in(p, "meel") && GsInventaris.verwijder(p, GsQuestItems.POT_MEEL.get(), 1)) {
                GsQuests.zetTeller(p, ID, "meel", 1);
                x.npc(Gezicht.BLIJ, T("kok.e4", "Meel! Zo fijn als poedersuiker!"));
                iets = true;
            }
            if (in(p, "ei") && in(p, "melk") && in(p, "meel")) {
                GsQuests.zetStap(p, ID, 2);
                twist(x);
                return;
            }
            x.npc(Gezicht.PANIEK, T("kok.e5", "Er ontbreekt nog wat. Ik voel het in mijn benen."));
            if (!iets) {
                hint(x, p);
            }
        });
    }

    private static void hint(Bouwer g, ServerPlayer p) {
        if (!in(p, "ei")) {
            g.npc(Gezicht.DENKT, T("kok.h1", "Een ei. Op het Kippenhof, achter het Kookhuis. Gerda is er de baas. Vraag het beleefd."));
        } else if (!in(p, "melk")) {
            g.npc(Gezicht.DENKT, T("kok.h2", "Melk. De koeien staan in de Koeienwei, over de brug. Neem een lege emmer mee, anders wordt het knoeien."));
        } else {
            g.npc(Gezicht.DENKT, T("kok.h3", "Meel. Graan plukken, in de trechter van de molen, hendel over, scheppen. Molenaar Wiekewaai legt het uit. Lang."));
        }
        if (!in(p, "melk") && !GsBoerderij.heeft(p, GsQuestItems.EMMER.get()) && !GsBoerderij.heeft(p, GsQuestItems.EMMER_MELK.get())
                || !in(p, "meel") && !GsBoerderij.heeft(p, GsQuestItems.POT.get()) && !GsBoerderij.heeft(p, GsQuestItems.POT_MEEL.get())) {
            g.npc(Gezicht.VERDRIETIG, T("kok.h4", "Ben je mijn emmer of pot kwijt? Koopman Allesheb heeft er altijd een. Zegt hij."));
        }
    }

    /** The twist: the smell from the cellar, the 37 practice pies, Keurmeester Proefneus, the Hertog. */
    private static void twist(Bouwer g) {
        ServerPlayer p = g.speler();
        g.npc(Gezicht.BLIJ, T("kok.f1", "Alles is er! Ei, melk, meel. Nu de oven nog, en... (snuffelt) Wat ruikt hier zo lekker?"));
        List<GsGesprek.Keuze> k = new ArrayList<>();
        if (in(p, "nacht")) {
            k.add(keuze(T("kok.k3a", "De molenaar zegt dat jij vannacht meel kwam halen. In je nachthemd."), x -> {
                x.jij(T("kok.k3a", "De molenaar zegt dat jij vannacht meel kwam halen. In je nachthemd."));
                kelder(x);
            }));
        }
        if (in(p, "klomp") || in(p, "deeg")) {
            k.add(keuze(T("kok.k3b", "Er stond een klompje met een lepel in het kippenhok."), x -> {
                x.jij(T("kok.k3b", "Er stond een klompje met een lepel in het kippenhok."));
                kelder(x);
            }));
        }
        k.add(keuze(T("kok.k3c", "Ruikt naar vlaai. Uit de kelder."), x -> {
            x.jij(T("kok.k3c", "Ruikt naar vlaai. Uit de kelder."));
            kelder(x);
        }));
        g.kies(k);
    }

    private static void kelder(Bouwer g) {
        String proefneus = "keurmeester_proefneus";
        Component pn = T("npc.keurmeester_proefneus", "Keurmeester Proefneus");
        g.npc(Gezicht.DENKT, T("kok.g1", "Vannacht? Ik? Ik lag in bed. Met mijn deegroller. Ik slaap altijd met mijn deegroller."));
        g.npc(Gezicht.DENKT, T("kok.g2", "...Waarom ligt er dan meel op mijn kussen?"));
        g.sys(T("kok.g3", "Hij opent de kelderdeur. Een stapel vlaaien tot aan het plafond."));
        g.npc(Gezicht.PANIEK, T("kok.g4", "Oefenvlaaien. Zevenendertig. Ik bak in mijn slaap. Als ik zenuwachtig ben, bak ik. En ik ben altijd zenuwachtig."));
        g.jij(T("kok.g5", "Dus de dief was..."));
        g.npc(Gezicht.VERDRIETIG, T("kok.g6", "Ik. Zeg het niet hardop. De vlaaien horen het."));
        g.sys(T("kok.g7", "Hij bakt de vlaai van de Vlaaitol, met jouw ei, melk en meel. Het hele Kookhuis ruikt naar goedgekeurd."));
        g.sys(T("kok.g8", "Keurmeester Proefneus komt binnen, met een lepel in zijn poot."));
        g.ander(proefneus, pn, Gezicht.NEUTRAAL, T("kok.g9", "Keurmeester Proefneus, uit Tikkerdam. Ik kom voor de Vlaaitol. Ik heb een lepel en ik ben niet bang om hem te gebruiken."));
        g.sys(T("kok.g10", "Hij proeft."));
        g.ander(proefneus, pn, Gezicht.DENKT, T("kok.g11", "Hm."));
        g.npc(Gezicht.PANIEK, T("kok.g12", "(zakt door één been)"));
        g.ander(proefneus, pn, Gezicht.DENKT, T("kok.g13", "Hmmmm."));
        g.npc(Gezicht.PANIEK, T("kok.g14", "(zakt door het andere been)"));
        g.ander(proefneus, pn, Gezicht.BLIJ, T("kok.g15", "Goedgekeurd. Knabbelstede blijft Knabbelstede."));
        g.ander(proefneus, pn, Gezicht.DENKT, T("kok.g16", "...En wat staat daar in de kelder?"));
        g.npc(T("kok.g17", "Niks! Oefenvlaaien. Zevenendertig stuks."));
        g.ander(proefneus, pn, Gezicht.NEUTRAAL, T("kok.g18", "Zevenendertig. Dan neem ik die als vooruitbetaling mee. Dan hoef ik zevenendertig jaar niet meer te komen."));
        g.ander(proefneus, pn, Gezicht.NEUTRAAL, T("kok.g19", "Ik zet ze in de vlaaikelder onder Tikkerdam. Daar is het koel en er komt nooit iemand. Op de ratten na."));
        g.sys(T("kok.g20", "De keurmeester vertrekt met een kar vol vlaaien. Hij neemt er onderweg al eentje."));
        g.ander("hertog_goedhart", Component.translatable("gui.guhs.guhscape.stad.npc.hertog_goedhart"), Gezicht.BLIJ,
                T("kok.g21", "(steekt zijn hoofd om de deur) Knabbelstede blijft Knabbelstede? Heerlijk! Ik had de nieuwe borden al besteld, die met \"Kruimelstede\". Die zetten we in de schuur. Voor de zekerheid."));
        g.npc(Gezicht.BLIJ, T("kok.g22", "Zevenendertig jaar geen Vlaaitol. Zevenendertig jaar nergens zenuwachtig voor hoeven zijn..."));
        g.npc(Gezicht.PANIEK, T("kok.g23", "...Daar word ik zó zenuwachtig van."));
        g.doe(x -> GsQuests.klaar(x.speler(), ID));
    }
}
