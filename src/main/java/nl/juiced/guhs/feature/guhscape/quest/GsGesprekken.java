package nl.juiced.guhs.feature.guhscape.quest;

import static nl.juiced.guhs.feature.guhscape.quest.GsGesprek.keuze;
import static nl.juiced.guhs.feature.guhscape.quest.GsQT.T;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.feature.emotes.Emote;
import nl.juiced.guhs.feature.emotes.GuhEmotes;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.quest.GsGesprek.Bouwer;
import nl.juiced.guhs.feature.guhscape.quest.GsGesprek.Gezicht;
import nl.juiced.guhs.feature.guhscape.stad.GsStadGuh;

/**
 * What the guhs of Knabbelstede say in the conversation box ("Praten-met", through GsStadNpcs.praatHaak): the quest givers
 * ({@link KokQuest}, {@link WolQuest}, {@link PijlenpikkerQuest}), the helpers (Molenaar Wiekewaai, Koopman Allesheb with buckets,
 * pots and iron wire, Oma Opraap with a button), and the rest one of their own lines from VERHAAL.
 */
public final class GsGesprekken {
    private GsGesprekken() {
    }

    /** The town's "Praten-met" hook: in Guhscape every townsguh talks in the box. */
    static boolean praat(ServerPlayer p, GsStadGuh g) {
        if (!GsKern.isInGuhscape(p) && !GsQuestFeature.testBuiten) {
            return false;
        }
        String id = g.npcId();
        GsGesprek.begin(p, id, g, b -> inhoud(b, id));
        return true;
    }

    /** The conversation of a guh (also for the gametest, without an entity). */
    static void inhoud(Bouwer b, String id) {
        switch (id) {
            case KokQuest.KOK -> KokQuest.praat(b);
            case WolQuest.BOERIN -> WolQuest.praat(b);
            case PijlenpikkerQuest.UITVINDER -> PijlenpikkerQuest.praat(b);
            case "molenaar_wiekewaai" -> molenaar(b);
            case "koopman_allesheb" -> koopman(b);
            case "oma_opraap" -> oma(b);
            default -> standaard(b, id);
        }
    }

    private static Gezicht gezicht(String id) {
        return switch (id) {
            case "hertog_goedhart", "oma_opraap" -> Gezicht.BLIJ;
            case "pastoor_prevel" -> Gezicht.SLAPERIG;
            case "juf_snuitje" -> Gezicht.DENKT;
            default -> Gezicht.NEUTRAAL;
        };
    }

    /** One of the guh's own sample lines (the stad slice's texts). */
    private static void standaard(Bouwer b, String id) {
        int n = 1 + b.speler().getRandom().nextInt(2);
        b.npc(gezicht(id), Component.translatable("gui.guhs.guhscape.stad.npc." + id + ".zin" + n));
        if ("hertog_goedhart".equals(id)) {
            b.doe(x -> {
                GsStadGuh g = (GsStadGuh) GsGesprek.zoekGuh(x.speler(), id);
                if (g != null) {
                    g.emotes.start(Emote.ZWAAIEN, false, GuhEmotes.Source.SELF);   // (hertog zijn is vooral zwaaien)
                }
            });
        }
    }

    // =====================================================================================================================
    // Molenaar Wiekewaai
    // =====================================================================================================================

    static void molenaar(Bouwer b) {
        b.npc(Gezicht.BLIJ, T("mol.a1", "Meel? Meel! Kom binnen, kom binnen. Nou ja, kom erbij. Zal ik het uitleggen? Ik leg het uit."));
        b.npc(T("mol.a2", "Pluk graan op het akkertje. Doe het boven in de trechter. Haal de hendel over. Dan valt het meel beneden in de bak, en daar schep je het met je pot uit."));
        b.npc(Gezicht.DENKT, T("mol.a3", "Zo gaat dat al driehonderd jaar. Ik ben er tweehonderd van bij geweest."));
        molenaarMenu(b);
    }

    private static void molenaarMenu(Bouwer b) {
        b.kies(keuze(T("mol.k1", "Is er vannacht iemand geweest?"), x -> {
            x.jij(T("mol.k1", "Is er vannacht iemand geweest?"));
            x.npc(Gezicht.DENKT, T("mol.b1", "Nu je het zegt: om drie uur 's nachts stond de kok hier. In zijn nachthemd, met zijn ogen dicht."));
            x.npc(Gezicht.DENKT, T("mol.b2", "Hij zei \"hallo\" tegen de deur en nam vier zakken meel mee. Ik dacht: hij heeft haast."));
            x.doe(y -> {
                if (GsQuests.status(y.speler(), KokQuest.ID) == GsQuestStatus.BEZIG) {
                    GsQuests.zetTeller(y.speler(), KokQuest.ID, "nacht", 1);
                }
            });
            molenaarMenu(x);
        }), keuze(T("mol.k2", "Waarom staat het spinnewiel buiten?"), x -> {
            x.jij(T("mol.k2", "Waarom staat het spinnewiel buiten?"));
            x.npc(T("mol.b3", "Binnen staat de maalsteen, en die is jaloers. Het spinnewiel wilde ook wat van de wereld zien. Boerin Kluwen spint hier haar wol."));
            molenaarMenu(x);
        }), keuze(T("mol.k3", "Dank je, ik snap het."), x -> {
            x.jij(T("mol.k3", "Dank je, ik snap het."));
            x.npc(Gezicht.VERDRIETIG, T("mol.b4", "Weet je het zeker? Er is nog een deel over de wind... nee? Goed. Een volgende keer."));
        }));
    }

    // =====================================================================================================================
    // Koopman Allesheb
    // =====================================================================================================================

    static void koopman(Bouwer b) {
        b.npc(Gezicht.BLIJ, T("kp.a1", "Welkom bij Allesheb! Wij hebben alles. Behalve wat jij zoekt, dat is net op."));
        koopmanMenu(b);
    }

    private static void koopmanMenu(Bouwer b) {
        ServerPlayer p = b.speler();
        List<GsGesprek.Keuze> k = new ArrayList<>();
        k.add(keuze(T("kp.k1", "Heb je een lege emmer?"), x -> {
            x.jij(T("kp.k1", "Heb je een lege emmer?"));
            if (GsBoerderij.heeft(x.speler(), GsQuestItems.EMMER.get()) || GsBoerderij.heeft(x.speler(), GsQuestItems.EMMER_MELK.get())) {
                x.npc(T("kp.b1", "Je hebt er al een! Twee emmers is gierig. Eén emmer is precies genoeg emmer."));
            } else {
                x.npc(Gezicht.BLIJ, T("kp.b2", "Een emmer? Natuurlijk! Hier. Hij lekt niet. Niet veel."));
                x.doe(y -> GsQuestBeloning.geefOfLeg(y.speler(), new ItemStack(GsQuestItems.EMMER.get())));
            }
        }));
        k.add(keuze(T("kp.k2", "Heb je een lege pot?"), x -> {
            x.jij(T("kp.k2", "Heb je een lege pot?"));
            if (GsBoerderij.heeft(x.speler(), GsQuestItems.POT.get()) || GsBoerderij.heeft(x.speler(), GsQuestItems.POT_MEEL.get())) {
                x.npc(T("kp.b3", "Je hebt er al een. Zet hem eerst eens vol, dan praten we verder."));
            } else {
                x.npc(Gezicht.BLIJ, T("kp.b4", "Een pot! Leeg zelfs. De beste soort. Daar past alles in, behalve wat er al in zit."));
                x.doe(y -> GsQuestBeloning.geefOfLeg(y.speler(), new ItemStack(GsQuestItems.POT.get())));
            }
        }));
        if (GsQuests.status(p, PijlenpikkerQuest.ID) == GsQuestStatus.BEZIG && GsQuests.stap(p, PijlenpikkerQuest.ID) <= 1
                && !GsQuests.vlag(p, PijlenpikkerQuest.ID, "draad") && !GsBoerderij.heeft(p, GsQuestItems.IJZERDRAAD.get())) {
            k.add(keuze(T("kp.k3", "Heb je ijzerdraad?"), x -> {
                x.jij(T("kp.k3", "Heb je ijzerdraad?"));
                x.npc(Gezicht.DENKT, T("kp.c1", "IJzerdraad? Nee, dat is net... wacht eens."));
                x.sys(T("kp.c2", "Koopman Allesheb rommelt onder de toonbank. Er valt een emmer om. Hij lekt."));
                x.npc(Gezicht.PANIEK, T("kp.c3", "Ik HEB het. Ik heb het écht. Dit is nog nooit gebeurd. Neem het snel mee, voor het weer op is."));
                x.doe(y -> GsQuestBeloning.geefOfLeg(y.speler(), new ItemStack(GsQuestItems.IJZERDRAAD.get())));
                x.sys(T("kp.c4", "Koopman Allesheb geeft je een rolletje ijzerdraad."));
            }));
        }
        k.add(keuze(T("kp.k4", "Wat verkoop je?"), x -> {
            x.jij(T("kp.k4", "Wat verkoop je?"));
            x.npc(T("kp.b5", "Alles! De winkel gaat binnenkort echt open. Dan heb ik ook alles wat je niet zoekt."));
            koopmanMenu(x);
        }));
        k.add(keuze(T("kp.k5", "Tot ziens."), x -> {
            x.jij(T("kp.k5", "Tot ziens."));
            x.npc(T("kp.b6", "Tot ziens! Kom terug als je iets zoekt wat ik niet heb."));
        }));
        b.kies(k);
    }

    // =====================================================================================================================
    // Oma Opraap
    // =====================================================================================================================

    static void oma(Bouwer b) {
        ServerPlayer p = b.speler();
        b.npc(Gezicht.BLIJ, Component.translatable("gui.guhs.guhscape.stad.npc.oma_opraap.zin" + (1 + p.getRandom().nextInt(2))));
        if (GsQuests.status(p, PijlenpikkerQuest.ID) == GsQuestStatus.BEZIG && GsQuests.stap(p, PijlenpikkerQuest.ID) <= 1
                && !GsQuests.vlag(p, PijlenpikkerQuest.ID, "knoop") && !GsBoerderij.heeft(p, GsQuestItems.KNOOPJE.get())) {
            b.kies(keuze(T("oma.k1", "Heb je een knoopje voor me?"), x -> {
                x.jij(T("oma.k1", "Heb je een knoopje voor me?"));
                x.npc(Gezicht.DENKT, T("oma.a1", "Een knoopje? In mijn koekjespot zitten er drie. En één koekje. Het koekje is gratis."));
                x.npc(Gezicht.BLIJ, T("oma.a2", "Voor een kraaitje? Wat lief. Neem de glimmendste. Kraaitjes houden van glimmend."));
                x.doe(y -> GsQuestBeloning.geefOfLeg(y.speler(), new ItemStack(GsQuestItems.KNOOPJE.get())));
                x.sys(T("oma.a3", "Oma Opraap geeft je een knoopje. En een koekje, maar dat eet je meteen op."));
            }), keuze(T("oma.k2", "Dag oma."), x -> {
                x.jij(T("oma.k2", "Dag oma."));
                x.npc(T("oma.a4", "Dag lieverd. Niet omvallen, hè. En als je toch omvalt: ik ruim wel op."));
            }));
        }
    }
}
