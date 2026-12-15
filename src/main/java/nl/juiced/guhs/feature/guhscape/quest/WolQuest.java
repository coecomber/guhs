package nl.juiced.guhs.feature.guhscape.quest;

import static nl.juiced.guhs.feature.guhscape.quest.GsGesprek.keuze;
import static nl.juiced.guhs.feature.guhscape.quest.GsQT.T;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.sheep.Sheep;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.quest.GsGesprek.Bouwer;
import nl.juiced.guhs.feature.guhscape.quest.GsGesprek.Gezicht;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;

/**
 * Quest 2, <b>Een Trui voor Stro-Sjaak</b> (VERHAAL hoofdstuk 4): Boerin Kluwen knits her shivering scarecrow a jumper from 12 balls
 * of wool; it turns out pink with ears, and the crows move in. Step 1 = gathering (counter {@code bollen} = handed in so far).
 */
public final class WolQuest extends GsQuest {
    public static final String ID = "trui_sjaak";
    static final String BOERIN = "boerin_kluwen";
    public static final int NODIG = 12;

    WolQuest() {
        super(ID, 1);
    }

    @Override
    public Component naam() {
        return T("wol.naam", "Een Trui voor Stro-Sjaak");
    }

    @Override
    public List<GsQuestBeloning> beloningen() {
        return List.of(GsQuestBeloning.xp(GsSkill.AMBACHT, 400), GsQuestBeloning.guhlden(60), GsQuestBeloning.item("guhs:gs_roze_oortjesmuts", 1),
                GsQuestBeloning.item("guhs:gs_kraaienknoopje", 1), GsQuestBeloning.regel(T("wol.beloning_winkel", "Boerin Kluwen koopt voortaan bollen wol van je")));
    }

    static int ingeleverd(ServerPlayer p) {
        return GsQuests.teller(p, ID, "bollen");
    }

    @Override
    public List<Regel> dagboek(ServerPlayer p) {
        List<Regel> l = new ArrayList<>();
        GsQuestStatus s = GsQuests.status(p, ID);
        if (s == GsQuestStatus.NIET_BEGONNEN) {
            l.add(Regel.van(T("wol.log.start", "Boerin Kluwen staat met haar handen in haar zij naar haar vogelverschrikker te kijken. Ze ziet eruit alsof ze iemand met handjes zoekt.")));
            return l;
        }
        boolean klaar = s == GsQuestStatus.KLAAR;
        l.add(new Regel(T("wol.log.bezig1", "Stro-Sjaak rilt van de kou, dus de kraaien vinden hem niet eng. Boerin Kluwen wil een trui voor hem breien en heeft 12 bollen wol nodig."), klaar));
        l.add(new Regel(T("wol.log.bezig2", "Scheer schapen met de schapenschaar (spijker naast de deur) en spin de wol op het spinnewiel bij molen De Knarsende Wiek."), klaar));
        l.add(new Regel(T("wol.log.teller", "Bollen ingeleverd: %s / 12", Math.min(NODIG, ingeleverd(p))), klaar || ingeleverd(p) >= NODIG));
        if (klaar) {
            l.add(Regel.van(T("wol.log.klaar", "Stro-Sjaak heeft een dikke roze trui met oortjes. Hij rilt niet meer, maar de kraaien zijn bij hem ingetrokken. Hij is nu officieel een vogelverwelkomer. Een kraai gaf je een knoopje.")));
            l.add(Regel.van(GsQuests.VOLTOOID));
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
            return new Tracker(T("wol.trk.start", "Praat met Boerin Kluwen bij de Schapenwei."), List.of(), GsQuestDoelen.npc(p, BOERIN));
        }
        int in = ingeleverd(p);
        int bollen = GsInventaris.aantal(p, GsQuestItems.BOL_WOL.get());
        int plukken = GsInventaris.aantal(p, GsQuestItems.WOLPLUK.get());
        List<Vink> lijst = new ArrayList<>();
        lijst.add(new Vink(T("wol.trk.bollen", "Bollen wol: %s/12", Math.min(NODIG, in + bollen)), in >= NODIG));
        if (plukken > 0) {
            lijst.add(new Vink(T("wol.trk.plukken", "Plukken wol om te spinnen: %s", plukken), false));
        }
        if (in + bollen >= NODIG) {
            return new Tracker(T("wol.trk.breng", "Breng de bollen wol naar Boerin Kluwen."), lijst, GsQuestDoelen.npc(p, BOERIN));
        }
        if (plukken > 0 && (in + bollen + plukken >= NODIG || GsInventaris.vrijeVakken(p) == 0)) {
            return new Tracker(T("wol.trk.spin", "Spin de wol op het spinnewiel bij de molen."), lijst, GsQuestDoelen.blok(p, GsQuestPlekken.SPINNEWIEL, GsQuestPlekken.P_SPINNEWIEL));
        }
        if (!GsBoerderij.heeft(p, GsQuestItems.SCHAAR.get())) {
            return new Tracker(T("wol.trk.schaar", "Pak de schapenschaar van de spijker naast de deur van Boerin Kluwen."), lijst,
                    GsQuestDoelen.blok(p, GsQuestPlekken.SPIJKER, GsQuestPlekken.P_SPIJKER));
        }
        GsQuest.Doel wei = GsQuestDoelen.plek(p, new int[] {GsQuestPlekken.SCHAPEN[0], GsQuestPlekken.SCHAPEN[1], GsQuestPlekken.SCHAPEN[2]}, new int[] {6, 0, 17});
        return new Tracker(T("wol.trk.scheer", "Scheer de schapen in de Schapenwei. Dan spinnen bij de molen."), lijst,
                GsQuestDoelen.dier(p, Sheep.class, e -> !((Sheep) e).isSheared(), wei));
    }

    // =====================================================================================================================
    // talking
    // =====================================================================================================================

    static void praat(Bouwer g) {
        ServerPlayer p = g.speler();
        switch (GsQuests.status(p, ID)) {
            case NIET_BEGONNEN -> {
                g.npc(Gezicht.BLIJ, T("wol.a1", "Jij daar! Jij hebt handjes. Kun je breien?"));
                g.kies(keuze(T("wol.k1a", "Een beetje."), x -> {
                    x.jij(T("wol.k1a", "Een beetje."));
                    x.npc(T("wol.a2", "Een beetje is genoeg! Het breien doe ik wel. Jij gaat wol halen."));
                    sjaak(x);
                }), keuze(T("wol.k1b", "Nee."), x -> {
                    x.jij(T("wol.k1b", "Nee."));
                    x.npc(T("wol.a3", "Mooi. Dan breien we niet samen, dat scheelt ruzie. Ik brei, jij haalt wol."));
                    sjaak(x);
                }), keuze(T("wol.k1c", "Wat is er aan de hand?"), x -> {
                    x.jij(T("wol.k1c", "Wat is er aan de hand?"));
                    x.npc(Gezicht.VERDRIETIG, T("wol.a4", "Kijk naar het veld. Zie je die vogelverschrikker? Nou dan."));
                    sjaak(x);
                }));
            }
            case BEZIG -> tussendoor(g);
            case KLAAR -> g.npc(Gezicht.BLIJ, p.getRandom().nextBoolean() ? T("wol.na1", "Sjaak heeft nu negen kraaien. Ze zingen 's ochtends. Vals.")
                    : T("wol.na2", "Wol? Ik koop het. Altijd. Je weet nooit wie het koud krijgt."));
        }
    }

    private static void sjaak(Bouwer g) {
        g.npc(T("wol.b1", "Dat is Stro-Sjaak. Hij moet de kraaien wegjagen. Maar kijk dan: ze zitten op zijn hoed. Eentje zit in zijn mouw."));
        g.npc(Gezicht.BOOS, T("wol.b2", "Ze eten mijn kool op en hij doet niks."));
        g.kies(keuze(T("wol.k2a", "Misschien is hij gewoon niet eng."), x -> {
            x.jij(T("wol.k2a", "Misschien is hij gewoon niet eng."));
            x.npc(Gezicht.BOOS, T("wol.b3", "Hij is wel eng! Hij is alleen koud. Een rillende vogelverschrikker is niet eng, die is zielig. Dat zien de kraaien ook."));
            trui(x);
        }), keuze(T("wol.k2b", "Een vogelverschrikker kan het toch niet koud hebben?"), x -> {
            x.jij(T("wol.k2b", "Een vogelverschrikker kan het toch niet koud hebben?"));
            x.npc(T("wol.b4", "Zeg dat maar tegen hem. Hij rilt al sinds de herfst. 's Nachts hoor ik zijn strootjes klapperen."));
            trui(x);
        }));
    }

    private static void trui(Bouwer g) {
        g.npc(Gezicht.DENKT, T("wol.c1", "Dus ik brei hem een trui. Dik en wollig, zodat hij groot en stoer wordt. Daar heb ik twaalf bollen wol voor nodig."));
        g.npc(Gezicht.DENKT, T("wol.c2", "Hij is breed: hij heeft een stoere strobuik."));
        menu3(g);
    }

    private static void menu3(Bouwer g) {
        g.kies(keuze(T("wol.k3a", "Ik haal de wol wel."), x -> {
            x.jij(T("wol.k3a", "Ik haal de wol wel."));
            x.npc(Gezicht.BLIJ, T("wol.d1", "Heerlijk! De schapenschaar hangt aan de spijker naast de deur. Knip alleen wol. Geen staartjes, geen oortjes. Daar komt gedoe van."));
            x.npc(T("wol.d2", "En breng me geen losse plukken, die zitten vol stro en klitten. Spin ze eerst tot een bol op het spinnewiel bij molen De Knarsende Wiek. Eén pluk wordt één bol."));
            x.doe(y -> GsQuests.start(y.speler(), ID));
        }), keuze(T("wol.k3b", "Waarom twaalf?"), x -> {
            x.jij(T("wol.k3b", "Waarom twaalf?"));
            x.npc(Gezicht.DENKT, T("wol.d3", "Tien voor de trui en twee voor de mouwen. Of andersom. Ik tel niet zo goed als ik brei."));
            menu3(x);
        }), keuze(T("wol.k3c", "Ik heb een hekel aan schapen."), x -> {
            x.jij(T("wol.k3c", "Ik heb een hekel aan schapen."));
            x.npc(T("wol.d4", "Niemand heeft een hekel aan schapen. Schapen hebben hooguit een hekel aan jou. Kom maar terug als je eruit bent."));
        }));
    }

    private static void tussendoor(Bouwer g) {
        g.npc(T("wol.e1", "Hoeveel heb je er? Laat eens zien."));
        g.doe(x -> {
            ServerPlayer p = x.speler();
            int nog = NODIG - ingeleverd(p);
            int geef = Math.min(nog, GsInventaris.aantal(p, GsQuestItems.BOL_WOL.get()));
            if (geef > 0) {
                GsInventaris.verwijder(p, GsQuestItems.BOL_WOL.get(), geef);
                GsQuests.telOp(p, ID, "bollen", geef);
                nog -= geef;
                x.sys(T("wol.e2", "Je geeft Boerin Kluwen %s bollen wol.", geef));
            }
            if (nog <= 0) {
                twist(x);
                return;
            }
            if (geef == 0 && GsBoerderij.heeft(p, GsQuestItems.WOLPLUK.get())) {
                x.npc(Gezicht.BOOS, T("wol.e3", "Plukken! Daar zitten klitten in. Eerst spinnen, op het spinnewiel bij de molen."));
            }
            x.npc(T("wol.e4", "Nog %s bollen, schatje. Sjaak telt ook mee. Sjaak kan niet tellen.", nog));
            if (!GsBoerderij.heeft(p, GsQuestItems.SCHAAR.get())) {
                x.npc(Gezicht.DENKT, T("wol.e5", "De schapenschaar hangt aan de spijker naast mijn deur. Hij bijt niet. De schapen ook niet."));
            }
        });
    }

    private static void twist(Bouwer g) {
        g.npc(Gezicht.BLIJ, T("wol.f1", "Twaalf! Ga even zitten, dit duurt niet lang. Ik brei snel. Ik brei al sinds ik twee pootjes had."));
        g.sys(T("wol.f2", "Het geklik van breinaalden. Héél snel geklik. Er vliegt een beetje wol door de lucht."));
        g.npc(Gezicht.BLIJ, T("wol.f3", "Klaar!"));
        g.sys(T("wol.f4", "Ze houdt een enorme ROZE trui omhoog, met een capuchon met guh-oortjes."));
        g.kies(keuze(T("wol.k4a", "Hij is... roze."), x -> {
            x.jij(T("wol.k4a", "Hij is... roze."));
            x.npc(T("wol.g1", "Ik had alleen bietensap. Roze is ook een kleur. Een strenge kleur, als je goed kijkt."));
            slot(x);
        }), keuze(T("wol.k4b", "Hij heeft oortjes."), x -> {
            x.jij(T("wol.k4b", "Hij heeft oortjes."));
            x.npc(T("wol.g2", "Natuurlijk heeft hij oortjes. Zonder oortjes kan ik niet breien. Dat voelt bloot."));
            slot(x);
        }), keuze(T("wol.k4c", "Hij is perfect."), x -> {
            x.jij(T("wol.k4c", "Hij is perfect."));
            x.npc(Gezicht.BLIJ, T("wol.g3", "Hè, dank je. Dat zegt nooit iemand. Meestal zeggen ze \"roze\"."));
            slot(x);
        }));
    }

    private static void slot(Bouwer g) {
        g.sys(T("wol.h1", "Je trekt Stro-Sjaak de trui aan. Hij rilt niet meer. Hij ziet er heel tevreden uit. Voor een zak stro."));
        g.sys(T("wol.h2", "Een kraai landt op zijn schouder. Dan nog een. Ze kruipen in de capuchon."));
        g.npc(Gezicht.DENKT, T("wol.h3", "...Ze gaan zitten."));
        g.npc(Gezicht.PANIEK, T("wol.h4", "Ze gaan LIGGEN."));
        g.npc(Gezicht.VERDRIETIG, T("wol.h5", "Een kraai brengt een kussentje mee. Waar haalt hij een kussentje vandaan?"));
        g.jij(T("wol.h6", "Volgens mij vinden ze hem lief."));
        g.npc(Gezicht.DENKT, T("wol.h7", "Nou. Dan is hij voortaan geen vogelverschrikker meer, maar een vogelverwelkomer. Mijn kool ben ik kwijt."));
        g.npc(T("wol.h8", "Maar hij rilt niet meer, en dat was eigenlijk het belangrijkste."));
        g.sys(T("wol.h9", "Een kraai hupt naar je toe en legt iets glimmends bij je pootjes."));
        g.npc(Gezicht.BLIJ, T("wol.h10", "Kijk! Een bedankje. Kraaien verzamelen glimmertjes. Dat ene knoopje zoek ik al drie jaar, maar hou het maar. Jij hebt het verdiend."));
        g.doe(x -> GsQuests.klaar(x.speler(), ID));
    }
}
