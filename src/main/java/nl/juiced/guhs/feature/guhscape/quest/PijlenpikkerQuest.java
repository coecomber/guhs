package nl.juiced.guhs.feature.guhscape.quest;

import static nl.juiced.guhs.feature.guhscape.quest.GsGesprek.keuze;
import static nl.juiced.guhs.feature.guhscape.quest.GsQT.T;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.actie.GsActie;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.quest.GsGesprek.Bouwer;
import nl.juiced.guhs.feature.guhscape.quest.GsGesprek.Gezicht;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;

/**
 * Quest 3, <b>Het Kraaitje van Vergeetbout</b> (ronde 11-14: the Pijlenpikker, early, Boogschieten 10): the absent-minded Uitvinder
 * Vergeetbout in Het Scheve Torentje builds Pikkie, a tin crow that picks up your arrows. Step 1 = the parts (a feather from the
 * Kippenhof's chickens, iron wire from Koopman Allesheb, a button from Oma Opraap's biscuit tin; counters {@code veer},
 * {@code draad}, {@code knoop}), step 2 = three hits on the practice target from the straw mat in his garden (counter {@code raak}),
 * step 3 = back to him. Reward: the item {@code guhs:gs_pijlenpikker} (cape slot; picking up arrows is the gevecht slice's).
 */
public final class PijlenpikkerQuest extends GsQuest {
    public static final String ID = "kraaitje_vergeetbout";
    static final String UITVINDER = "uitvinder_vergeetbout";
    public static final int RAAK_NODIG = 3, LEVEL = 10;
    /** Game ticks per shot. */
    static final int SCHOT_TICKS = 4;

    PijlenpikkerQuest() {
        super(ID, 1);
    }

    @Override
    public Component naam() {
        return T("pp.naam", "Het Kraaitje van Vergeetbout");
    }

    @Override
    public List<GsQuestEis> eisen() {
        return List.of(GsQuestEis.skill(GsSkill.BOOGSCHIETEN, LEVEL));
    }

    @Override
    public List<GsQuestBeloning> beloningen() {
        return List.of(GsQuestBeloning.item("guhs:gs_pijlenpikker", 1), GsQuestBeloning.xp(GsSkill.BOOGSCHIETEN, 250),
                GsQuestBeloning.xp(GsSkill.AMBACHT, 100));
    }

    private static boolean in(ServerPlayer p, String wat) {
        return GsQuests.vlag(p, ID, wat);
    }

    @Override
    public List<Regel> dagboek(ServerPlayer p) {
        List<Regel> l = new ArrayList<>();
        GsQuestStatus s = GsQuests.status(p, ID);
        if (s == GsQuestStatus.NIET_BEGONNEN) {
            l.add(Regel.van(T("pp.log.start", "In Het Scheve Torentje, tussen de molen en het plein, rommelt een uitvinder. Hij zoekt iets. Waarschijnlijk alles.")));
            return l;
        }
        boolean klaar = s == GsQuestStatus.KLAAR;
        int stap = GsQuests.stap(p, ID);
        l.add(new Regel(T("pp.log.1", "Uitvinder Vergeetbout bouwt Pikkie, een blikken kraaitje dat je pijlen opraapt. Hij is de onderdelen kwijt:"), klaar || stap > 1));
        l.add(new Regel(T("pp.log.veer", "  een veer (de kippen van het Kippenhof)"), klaar || in(p, "veer")));
        l.add(new Regel(T("pp.log.draad", "  ijzerdraad (Koopman Allesheb)"), klaar || in(p, "draad")));
        l.add(new Regel(T("pp.log.knoop", "  een knoopje als oog (Oma Opraap)"), klaar || in(p, "knoop")));
        if (stap >= 2 || klaar) {
            l.add(new Regel(T("pp.log.2", "Pikkie moet getest worden: schiet vanaf het strooien matje in de tuin drie keer raak op de oefenschijf. (%s/3)",
                    Math.min(RAAK_NODIG, GsQuests.teller(p, ID, "raak"))), klaar || stap > 2));
        }
        if (stap >= 3 && !klaar) {
            l.add(Regel.van(T("pp.log.3", "Drie keer raak. Vertel het Uitvinder Vergeetbout. Pikkie zit al te trappelen.")));
        }
        if (klaar) {
            l.add(Regel.van(T("pp.log.klaar", "Pikkie werkt! Hij raapte je pijlen op en legde er één in de goot. Vergeetbout kan hem niet bijhouden, dus Pikkie zit nu op jouw rug als Pijlenpikker.")));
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
            return new Tracker(T("pp.trk.start", "Praat met Uitvinder Vergeetbout bij Het Scheve Torentje."), List.of(), GsQuestDoelen.npc(p, UITVINDER));
        }
        int stap = GsQuests.stap(p, ID);
        if (stap == 2) {
            int raak = GsQuests.teller(p, ID, "raak");
            return new Tracker(T("pp.trk.schiet", "Schiet drie keer raak op de oefenschijf in de tuin van de toren."),
                    List.of(new Vink(T("pp.trk.raak", "Raak: %s/3", Math.min(RAAK_NODIG, raak)), raak >= RAAK_NODIG)),
                    GsQuestDoelen.blok(p, GsQuestPlekken.SCHIJF, GsQuestPlekken.P_SCHIJF));
        }
        if (stap >= 3) {
            return new Tracker(T("pp.trk.terug", "Vertel Uitvinder Vergeetbout dat Pikkie werkt."), List.of(), GsQuestDoelen.npc(p, UITVINDER));
        }
        boolean veer = in(p, "veer") || GsInventaris.aantal(p, Items.FEATHER) > 0;
        boolean draad = in(p, "draad") || GsBoerderij.heeft(p, GsQuestItems.IJZERDRAAD.get());
        boolean knoop = in(p, "knoop") || GsBoerderij.heeft(p, GsQuestItems.KNOOPJE.get());
        List<Vink> lijst = List.of(new Vink(T("pp.trk.veer", "Veer: %s/1", veer ? 1 : 0), in(p, "veer")),
                new Vink(T("pp.trk.draad", "IJzerdraad: %s/1", draad ? 1 : 0), in(p, "draad")),
                new Vink(T("pp.trk.knoop", "Knoopje: %s/1", knoop ? 1 : 0), in(p, "knoop")));
        if (veer && draad && knoop) {
            return new Tracker(T("pp.trk.breng", "Breng de onderdelen naar Uitvinder Vergeetbout."), lijst, GsQuestDoelen.npc(p, UITVINDER));
        }
        if (!draad) {
            return new Tracker(T("pp.trk.koopman", "Vraag Koopman Allesheb om ijzerdraad."), lijst, GsQuestDoelen.npc(p, "koopman_allesheb"));
        }
        if (!knoop) {
            return new Tracker(T("pp.trk.oma", "Vraag Oma Opraap om een knoopje."), lijst, GsQuestDoelen.npc(p, "oma_opraap"));
        }
        return new Tracker(T("pp.trk.kip", "Haal een veer bij de kippen van het Kippenhof."), lijst,
                GsQuestDoelen.blok(p, new int[] {81, 7, 52}, new int[] {2, 0, 6}));
    }

    // =====================================================================================================================
    // talking
    // =====================================================================================================================

    static void praat(Bouwer g) {
        ServerPlayer p = g.speler();
        switch (GsQuests.status(p, ID)) {
            case NIET_BEGONNEN -> {
                g.npc(Gezicht.DENKT, T("pp.a1", "Waar had ik... Nee. Waar was ik... Ah! Bezoek! Of ben ik bij jou op bezoek? Nee, dit is mijn toren. Hij staat scheef. Dat hoort zo."));
                g.npc(Gezicht.BLIJ, T("pp.a2", "Uitvinder Vergeetbout, aangenaam. Ik vind dingen uit. Daarna vind ik ze kwijt. Dat is het tweede deel van uitvinden."));
                menu1(g);
            }
            case BEZIG -> {
                int stap = GsQuests.stap(p, ID);
                if (stap <= 1) {
                    onderdelen(g);
                } else if (stap == 2) {
                    g.npc(T("pp.c1", "Drie keer raak, op de schijf in mijn tuin. Je staat op het strooien matje. Pikkie kijkt mee. Scheel, maar hij kijkt."));
                    g.npc(Gezicht.DENKT, T("pp.c2", "Mijn oefenboog heb je al. Denk ik. Ik weet niet meer aan wie ik hem gegeven heb, dus jij hebt hem."));
                } else {
                    finale(g);
                }
            }
            case KLAAR -> g.npc(Gezicht.DENKT, p.getRandom().nextBoolean() ? T("pp.na1", "Hoe gaat het met... eh... met dat ding? Met de veren? Pikkie! Ja! Pikkie.")
                    : T("pp.na2", "Ik ben iets nieuws aan het uitvinden. Ik weet alleen niet meer wat. Het wordt in elk geval scheef."));
        }
    }

    private static void menu1(Bouwer g) {
        g.kies(keuze(T("pp.k1a", "Wat ben je aan het uitvinden?"), x -> {
            x.jij(T("pp.k1a", "Wat ben je aan het uitvinden?"));
            pikkie(x);
        }), keuze(T("pp.k1b", "Waarom staat je toren scheef?"), x -> {
            x.jij(T("pp.k1b", "Waarom staat je toren scheef?"));
            x.npc(Gezicht.DENKT, T("pp.b1", "Ik heb hem recht gebouwd. Toen was ik een verdieping vergeten, en die heb ik later toch nog gedaan. Een beetje opzij. En toen nog een."));
            x.npc(Gezicht.BLIJ, T("pp.b2", "Als hij omvalt, valt hij in elk geval de goede kant op. Richting het plein. Daar is het gezellig."));
            menu1(x);
        }), keuze(T("pp.k1c", "Ik ga maar weer."), x -> {
            x.jij(T("pp.k1c", "Ik ga maar weer."));
            x.npc(T("pp.b3", "Ga maar. Kom maar terug. Ik weet dan vast niet meer wie je bent, dus het voelt als een nieuwe kennismaking."));
        }));
    }

    private static void pikkie(Bouwer g) {
        g.sys(T("pp.d1", "Hij houdt een blikken kraaitje omhoog. Het ratelt. Een tandwieltje valt eruit."));
        g.npc(Gezicht.BLIJ, T("pp.d2", "Pikkie! Een mechanisch kraaitje dat je pijlen opraapt. Schiet, mis, en Pikkie brengt hem terug. Of raak, en Pikkie brengt hem ook terug."));
        g.npc(Gezicht.VERDRIETIG, T("pp.d3", "Alleen: hij mist een veer, een stukje ijzerdraad voor zijn nekje en een knoopje als oog. Ik had ze. Ik heb ze op een veilige plek gelegd."));
        g.npc(Gezicht.VERDRIETIG, T("pp.d4", "Zo veilig dat ik ze zelf niet meer kan vinden."));
        g.doe(x -> {
            if (GsSkills.level(x.speler(), GsSkill.BOOGSCHIETEN) < LEVEL) {
                x.npc(Gezicht.DENKT, T("pp.d5", "Maar zeg: kun jij eigenlijk mikken? Pikkie werkt alleen voor schutters die de schijf raken. Kom terug met Boogschieten %s. Ik schrijf het op. Waar is mijn potlood.", LEVEL));
                return;
            }
            x.kies(keuze(T("pp.k2a", "Ik zoek ze wel voor je."), y -> {
                y.jij(T("pp.k2a", "Ik zoek ze wel voor je."));
                start(y);
            }), keuze(T("pp.k2b", "Daar heb ik geen tijd voor."), y -> {
                y.jij(T("pp.k2b", "Daar heb ik geen tijd voor."));
                y.npc(Gezicht.VERDRIETIG, T("pp.d6", "Tijd! Die ben ik ook kwijt. Al jaren. Als je hem vindt, mag je hem houden."));
            }));
        });
    }

    private static void start(Bouwer g) {
        g.npc(Gezicht.BLIJ, T("pp.e1", "Een held! Een held met handjes! Luister goed, want ik zeg het één keer. Of drie keer. Ik weet het niet meer."));
        g.npc(T("pp.e2", "Een veer. De kippen van het Kippenhof laten er af en toe een vallen. Meestal nadat je ze verslagen hebt. Sorry, kippen."));
        g.npc(T("pp.e3", "IJzerdraad. Koopman Allesheb zegt dat hij alles heeft. Dit is je kans om dat eens te controleren."));
        g.npc(T("pp.e4", "En een knoopje voor zijn oog. Oma Opraap heeft een koekjespot vol spulletjes. Soms zit er een koekje in. Meestal knoopjes."));
        g.doe(x -> GsQuests.start(x.speler(), ID));
    }

    private static void onderdelen(Bouwer g) {
        g.npc(Gezicht.DENKT, T("pp.f1", "Ah, jij! Jij bent... de held met handjes! Heb je iets voor Pikkie?"));
        g.doe(x -> {
            ServerPlayer p = x.speler();
            if (!in(p, "veer") && GsInventaris.verwijder(p, Items.FEATHER, 1)) {
                GsQuests.zetTeller(p, ID, "veer", 1);
                x.npc(Gezicht.BLIJ, T("pp.f2", "Een veer! Kijk, Pikkie. Een veer. Je wordt een echte kraai. Bijna."));
            }
            if (!in(p, "draad") && GsInventaris.verwijder(p, GsQuestItems.IJZERDRAAD.get(), 1)) {
                GsQuests.zetTeller(p, ID, "draad", 1);
                x.npc(Gezicht.BLIJ, T("pp.f3", "IJzerdraad! Had Allesheb het echt? Daar moet ik over nadenken. Later. Morgen. Nooit."));
            }
            if (!in(p, "knoop") && GsInventaris.verwijder(p, GsQuestItems.KNOOPJE.get(), 1)) {
                GsQuests.zetTeller(p, ID, "knoop", 1);
                x.npc(Gezicht.BLIJ, T("pp.f4", "Een knoopje! Een oog! Pikkie kan zien! ...Hij kijkt een beetje scheel. Net als mijn toren."));
            }
            if (in(p, "veer") && in(p, "draad") && in(p, "knoop")) {
                x.sys(T("pp.f5", "Vergeetbout schroeft, knoopt en buigt. Pikkie knippert met zijn knoopje."));
                x.npc(T("pp.f6", "Klaar! Bijna. Nu de proef. Ga op het strooien matje in mijn tuin staan en schiet drie keer raak op de oefenschijf. Pikkie raapt op. Hoop ik."));
                x.sys(T("pp.f7", "Uitvinder Vergeetbout leent je zijn oefenboog. Er zit een touwtje aan, zodat hij hem terugvindt."));
                x.doe(y -> GsQuests.zetStap(y.speler(), ID, 2));
                return;
            }
            x.npc(Gezicht.VERDRIETIG, T("pp.f8", "Er mist nog iets. Pikkie voelt het. Hij hangt een beetje scheef. Nog schever dan normaal."));
            if (!in(p, "veer")) {
                x.npc(Gezicht.DENKT, T("pp.f9", "Een veer: van de kippen in het Kippenhof, achter het Kookhuis."));
            }
            if (!in(p, "draad")) {
                x.npc(Gezicht.DENKT, T("pp.f10", "IJzerdraad: Koopman Allesheb, bij het plein. Hij heeft alles. Zegt hij."));
            }
            if (!in(p, "knoop")) {
                x.npc(Gezicht.DENKT, T("pp.f11", "Een knoopje: Oma Opraap, in Het Terugvindhuisje achter het kerkje."));
            }
        });
    }

    private static void finale(Bouwer g) {
        g.npc(Gezicht.BLIJ, T("pp.g1", "Drie keer raak? Drie keer! En... Pikkie?"));
        g.sys(T("pp.g2", "Pikkie fladdert ratelend naar de schijf, trekt de pijlen eruit en legt ze netjes voor je pootjes. Eentje legt hij in de goot. Die vindt hij mooi."));
        g.npc(Gezicht.PANIEK, T("pp.g3", "HIJ WERKT! Hij werkt! Ik heb iets uitgevonden dat werkt! Dat is nog nooit... nou ja, één keer. De lepel."));
        g.npc(Gezicht.DENKT, T("pp.g4", "Maar hij is te snel voor mijn oude pootjes. Neem jij hem maar mee. Op je rug, daar zit hij graag. Hij raapt je pijlen op als je mist."));
        g.jij(T("pp.g5", "Dank je wel!"));
        g.npc(Gezicht.BLIJ, T("pp.g6", "Niks te danken. Morgen weet ik niet meer dat ik hem gegeven heb. Dan denk ik dat ik hem kwijt ben. Dat voelt vertrouwd."));
        g.doe(x -> GsQuests.klaar(x.speler(), ID));
    }

    // =====================================================================================================================
    // shooting at the practice target
    // =====================================================================================================================

    /** One shot (also from the gametest): a roll on Boogschieten; a hit counts toward the 3, then step 3. */
    static boolean schot(ServerPlayer p, BlockPos schijf, boolean raakAltijd) {
        ServerLevel level = (ServerLevel) p.level();
        int lv = GsSkills.level(p, GsSkill.BOOGSCHIETEN);
        boolean raak = raakAltijd || p.getRandom().nextDouble() < Math.min(0.9, 0.45 + 0.01 * lv);
        Vec3 van = p.getEyePosition(), naar = Vec3.atCenterOf(schijf);
        for (int i = 1; i < 8; i++) {
            Vec3 v = van.lerp(naar, i / 8.0);
            level.sendParticles(ParticleTypes.CRIT, v.x, v.y, v.z, 1, 0, 0, 0, 0);
        }
        level.playSound(null, p.blockPosition(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 0.8f, 1.1f);
        if (!raak) {
            GsBericht.stuur(p, T("pp.mis", "Mis. De pijl verdwijnt in het hooi. Pikkie zucht metaal."));
            return false;
        }
        level.playSound(null, schijf, SoundEvents.ARROW_HIT, SoundSource.PLAYERS, 1f, 1f);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, naar.x, naar.y, naar.z, 6, 0.3, 0.3, 0.3, 0);
        GsSkills.geefXp(p, GsSkill.BOOGSCHIETEN, 6);
        int n = GsQuests.telOp(p, ID, "raak", 1);
        if (n >= RAAK_NODIG) {
            GsQuests.zetStap(p, ID, 3);
            GsBericht.stuur(p, T("pp.raak_klaar", "Raak! Drie keer! Pikkie fladdert naar de schijf en raapt alles op. Ga terug naar Uitvinder Vergeetbout."));
        } else {
            GsBericht.stuur(p, T("pp.raak", "Raak! (%s/3) Pikkie ratelt goedkeurend.", n));
        }
        return true;
    }

    /** "Schieten": walk onto the straw mat, then a shot every {@link #SCHOT_TICKS} ticks until three hits. */
    public static final class Schiet implements GsActie {
        private final BlockPos schijf;
        private long volgende = -1;

        public Schiet(BlockPos schijf) {
            this.schijf = schijf;
        }

        @Override
        public Stand tick(ServerPlayer p, long tick) {
            if (GsQuests.status(p, ID) != GsQuestStatus.BEZIG || GsQuests.stap(p, ID) != 2) {
                GsBericht.stuur(p, GsQuests.status(p, ID) == GsQuestStatus.KLAAR ? T("pp.niet_meer", "Pikkie zit al op je rug. De schijf heeft genoeg gaatjes.")
                        : T("pp.niet_nu", "Dit is de oefenschijf van Uitvinder Vergeetbout. Zonder zijn oefenboog schiet je er niks mee."));
                return Stand.KLAAR;
            }
            BlockPos plek = GsQuestPlekken.schietplekVoor(schijf);
            GsBeweging.Uitkomst u = GsBeweging.naarTile(p, plek);
            if (u == GsBeweging.Uitkomst.ONDERWEG) {
                return Stand.BEZIG;
            }
            if (u == GsBeweging.Uitkomst.VAST) {
                GsBericht.stuur(p, "gui.guhs.guhscape.kan_er_niet_bij");
                return Stand.KLAAR;
            }
            GsTick.loper(p).kijkNaar(Vec3.atCenterOf(schijf));
            if (volgende < 0) {
                volgende = tick + 1;
            }
            if (tick < volgende) {
                return Stand.BEZIG;
            }
            volgende = tick + SCHOT_TICKS;
            p.swing(InteractionHand.MAIN_HAND, true);
            schot(p, schijf, false);
            return GsQuests.stap(p, ID) == 2 ? Stand.BEZIG : Stand.KLAAR;
        }

        @Override
        public void gestopt(ServerPlayer p) {
            GsTick.loper(p).kijkNaar(null);
        }
    }
}
