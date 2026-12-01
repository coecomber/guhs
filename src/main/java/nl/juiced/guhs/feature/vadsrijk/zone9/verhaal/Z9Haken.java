package nl.juiced.guhs.feature.vadsrijk.zone9.verhaal;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import nl.juiced.guhs.feature.vadsrijk.kern.Haken;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Tips;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcDef;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcHaken;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestStap;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.feature.vadsrijk.npc.RijkGuh;
import nl.juiced.guhs.feature.vadsrijk.questrobot.QuestRobot;
import nl.juiced.guhs.feature.vadsrijk.wereld.Uitkijken;
import nl.juiced.guhs.feature.vadsrijk.wereld.WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Deuren;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Stand;
import nl.juiced.guhs.feature.vadsrijk.zone9.wereld.Z9WereldPlekken;
import nl.juiced.guhs.feature.verhaal.Praat;
import nl.juiced.guhs.quest.GuhAdvancements;

/**
 * Zone 9 on top of the shared quest hooks:
 * <ul>
 *   <li>NPC clicks before the normal dialogue (KLIK_VOOR): the sleeping Geeuw, towels, the soup, the kiss, guessing wrong, the mirror; talk
 *       steps in their order; the lines of after the closing line;</li>
 *   <li>the spots, with their own radius, and what happens there;</li>
 *   <li>stand-ins for the games of the slice spelen when it is not in the tree, and a net when it is: nothing soft-locks;</li>
 *   <li>the nets for the closing lines, the dog-ear, the strips; the lookouts and the secret spots. Finds: {@link Z9Vondsten}.</li>
 * </ul>
 * Everything is per player; nothing in the world opens or closes. Memory in {@code extra("npc")}: maps z9_brieven, z9_schatten, z9_geheim,
 * z9_strook, the find kinds, z9_gegeven (one-off moments); {@code extra("z9verhaal")}: the games played, the noordlint.
 */
public final class Z9Haken {
    public static final String SCHATTEN = "z9_schatten", GEGEVEN = "z9_gegeven", BRIEVEN = "z9_brieven", GEHEIM = "z9_geheim", STROOK = "z9_strook";
    static final String DO1 = "z9_do1_zzz", DO2 = "z9_do2_ontbijt", GH1 = "z9_gh1_niets", KOETS = "z9_rq_koets";
    /** Quests whose talk steps and places may come in any order. */
    static final Set<String> LOS = Set.of("z9_bi1_huizen");
    /** The Blubs and their towels (sn1). */
    static final List<String> BLUBS = List.of("z9_nat", "z9_natter", "z9_natst", "z9_plons", "z9_spetter", "z9_drup", "z9_handdoek");
    /** The high places to read at. */
    static final List<String> VOORLEES = List.of("z9_inktpot_top", "z9_toren_top", "z9_klok");
    /** The melds of the slice spelen -> where you would play it. */
    static final Map<String, String> SPEL_PLEK = Map.of("z9:roetsj", "z9_roetsj_op", "z9:appelschot", "z9_appelschot", "z9:soep", "z9_soep", "z9:ballen", "z9_vangplek",
            "z9:koor", "z9_koor_spel", "z9:klein", "z9_flesje", "z9:opschuiven", "z9_theetafel", "z9:linksom", "z9_testrondje", "z9:spin", "z9_spin",
            "z9spel:schaak:opgelost", "z9_schaak");
    /** With the game there: so many checks (of 10 ticks) near its place with that step open and a resident helps (3 minutes). */
    static final int HULP = 360;
    /** The answers of each guessing round; the right name (which you must not say) is answer {@link #RAAD_GOED}. */
    static final int[] RAAD_GOED = {2, 1, 1};

    private static final Map<UUID, Map<String, Long>> GEPROBEERD = new HashMap<>();
    private static final Map<UUID, Map<String, Integer>> NET = new HashMap<>();
    /** The train of the parade: how often it dragged (present = you carry it). */
    private static final Map<UUID, Integer> SLEEP = new HashMap<>();

    private Z9Haken() {
    }

    static void registreer() {
        Haken.GEBIED_BETREDEN.add(Z9Haken::gebied);
        NpcHaken.EIGEN_POI.add(id -> id.startsWith("z9_"));   // (our spots are counted here, with their moment)
        QuestMotor.KLIK_VOOR.add(0, (p, g) -> {   // (first: zone 8 may answer the click itself)
            zone8(p, g.npcId());
            return false;
        });
        QuestMotor.KLIK_VOOR.add(Z9Haken::klikVoor);
        QuestRobot.PLEK_HAKEN.add((p, sl) -> {   // the quest robot / Questlopen: the spot triggers
            if (Z9VerhaalPlekken.zone9(p.getX(), p.getY(), p.getZ())) {
                vergeetBij(p);
                robot(p);
                stap(p, sl);
            }
        });
        QuestRobot.SPOEL.add(Z9Verhaal::spoel);
        QuestRobot.LOS_OP.add(Z9Keuze::losOp);
        NpcApi.MELD.add(Z9Haken::gemeld);
        QuestStap.ROUTES.add(Z9Haken::route);
    }

    // ---- quest helpers --------------------------------------------------------------------------------------------------------------

    static boolean actief(ServerPlayer p, String quest) {
        return Questlog.actief(p, quest);
    }

    /** Does an active quest wait for this objective NOW, i.e. is every earlier objective of it done? */
    static boolean wachtOp(ServerPlayer p, String doel) {
        for (Quest q : Questlog.actieve(p)) {
            for (int i = 0; i < q.doelen().size(); i++) {
                if (!Questlog.doelKlaar(p, q, i)) {
                    if (q.doelen().get(i).doel().equals(doel)) {
                        return true;
                    }
                    break;
                }
            }
        }
        return false;
    }

    /** Does an active quest still want this objective (whatever else is open)? */
    static boolean wil(ServerPlayer p, String doel) {
        for (Quest q : Questlog.actieve(p)) {
            for (int i = 0; i < q.doelen().size(); i++) {
                if (q.doelen().get(i).doel().equals(doel) && !Questlog.doelKlaar(p, q, i)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** How far this objective is (0 when no active quest has it). */
    static int stand(ServerPlayer p, String doel) {
        for (Quest q : Questlog.actieve(p)) {
            for (int i = 0; i < q.doelen().size(); i++) {
                if (q.doelen().get(i).doel().equals(doel)) {
                    return Questlog.waarde(p, q, i);
                }
            }
        }
        return 0;
    }

    static boolean gehad(ServerPlayer p, String id) {
        return Questlog.map(p, GEGEVEN).getBooleanOr(id, false);
    }

    /** A one-off story moment, remembered so it never comes twice. */
    static boolean eenmalig(ServerPlayer p, String id) {
        if (gehad(p, id)) {
            return false;
        }
        Questlog.map(p, GEGEVEN).putBoolean(id, true);
        return true;
    }

    static void meld(ServerPlayer p, String wat) {
        NpcApi.meld(p, Z9Ids.MELD, wat);
    }

    /** True at most once per {@code ticks} for this player and thing (retries, no spam). */
    static boolean probeer(ServerPlayer p, String wat, int ticks) {
        long nu = p.level().getGameTime();
        Map<String, Long> m = GEPROBEERD.computeIfAbsent(p.getUUID(), k -> new HashMap<>());
        Long was = m.get(wat);
        if (was != null && nu - was < ticks && nu >= was) {
            return false;
        }
        m.put(wat, nu);
        return true;
    }

    static boolean bij(ServerPlayer p, String poi, double straal) {
        BlockPos b = Z9VerhaalPlekken.poi(poi);
        return b != null && NpcHaken.bij(p, b, straal, 4);
    }

    // ---- what other slices report -----------------------------------------------------------------------------------------------------

    static void gemeld(ServerPlayer p, String soort, String waarde) {
        if (soort.equals(Z9Ids.MELD_SPEL)) {
            spel(p).putBoolean(waarde, true);
            if (waarde.equals("schaak:opgelost")) {
                spel(p).putBoolean("schaak:gespeeld", true);
            }
            Spelers.opgeslagen(p);
        }
    }

    /** What you played ("dutje:gespeeld" -> true): the Verkenningsboek, the strip under the pillow. */
    static CompoundTag spel(ServerPlayer p) {
        CompoundTag d = Spelers.data(p).extra("z9verhaal");
        if (!(d.get("spel") instanceof CompoundTag t)) {
            CompoundTag n = new CompoundTag();
            d.put("spel", n);
            return n;
        }
        return t;
    }

    // ---- NPC clicks -------------------------------------------------------------------------------------------------------------------

    static void regels(ServerPlayer p, @Nullable RijkGuh g, String... keys) {
        List<Praat.Regel> l = new ArrayList<>();
        for (String k : keys) {
            l.add(new Praat.Regel(g, "", Z9Verhaal.Z + k));
        }
        Praat.scene(p, Z9Verhaal.SLEUTEL, l);
    }

    private static Praat.Regel verteller(String key, Object... args) {
        return new Praat.Regel(null, "vadsrijk.npc.verteller", Z9Verhaal.Z + key, args);
    }

    static boolean klikVoor(ServerPlayer p, RijkGuh g) {
        String id = g.npcId();
        if (!id.startsWith("z9_")) {
            return false;
        }
        if (!Z9Zicht.ziet(p, id)) {
            return true;   // (not there for you)
        }
        if (BLUBS.contains(id) && wil(p, "z9:handdoek") && eenmalig(p, "handdoek_" + id)) {
            handdoek(p, g, id);
            return true;
        }
        switch (id) {
            case "z9_geeuw" -> {
                doornGevonden(p);
                Quest q = Quests.van(DO1);
                if (q != null && Questlog.status(p, DO1) == 0 && Questlog.beschikbaar(p, q)) {
                    Questlog.neemAan(p, q);   // (never offered, no marker: you found him)
                    Praat.scene(p, Z9Verhaal.SLEUTEL, QuestMotor.regels(p, g, q.aanbod(), q.sleutel() + ".aanbod."));
                    return true;
                }
            }
            case "z9_wolf" -> {
                if (wachtOp(p, "z9:wolf_soep")) {
                    wolfSoep(p, g);
                    return true;
                }
            }
            case "z9_kikkerblub" -> {
                if (wachtOp(p, "z9:kikkerkus")) {
                    kikkerkus(p, g);
                    return true;
                }
            }
            case "z9_spiegel" -> {
                if (wachtOp(p, "z9:complimenten")) {
                    compliment(p, g, false);
                    return true;
                }
            }
            case "z9_repelguhtje" -> {
                if (wachtOp(p, "z9:raad")) {
                    raad(p, g, false);
                    return true;
                }
            }
            case "z9_voetnoot" -> {
                if (Z9Stand.alle(p) && !Z9Verhaal.heeftBrief(p, "lezer")) {
                    Z9Verhaal.brief(p, "lezer");
                    return true;
                }
            }
            default -> {
            }
        }
        extra(p, id);
        return volgorde(p, g, id) || na(p, g, id);
    }

    /**
     * Talk steps come in their order (QuestMotor counts them whenever you click): not yet its turn = "how is it going" from whoever the quest
     * is of, else just a little talk. And a talk step with the NPC you also hand in at shows its own lines when more is still open.
     */
    private static boolean volgorde(ServerPlayer p, RijkGuh g, String id) {
        Quest wacht = null;
        for (Quest q : Questlog.actieve(p)) {
            if (!q.id().startsWith("z9_")) {
                continue;
            }
            int eerste = -1, open = -1, n = 0;
            for (int i = 0; i < q.doelen().size(); i++) {
                if (Questlog.doelKlaar(p, q, i)) {
                    continue;
                }
                n++;
                Quest.Doel d = q.doelen().get(i);
                eerste = eerste < 0 ? i : eerste;
                if (open < 0 && d.type() == Quest.Doel.Type.PRAAT && d.doel().equals(id)) {
                    open = i;
                }
            }
            if (open < 0) {
                continue;
            }
            if (eerste != open && !LOS.contains(q.id())) {
                wacht = q;
                continue;
            }
            if (!q.inleveren().equals(id) || n == 1) {
                return false;   // (the normal way: it counts and talks, or it counts and you hand in)
            }
            Quest.Doel d = q.doelen().get(open);
            Questlog.tel(p, d.type(), x -> x == d, 1);
            if (q.id().equals(KOETS)) {
                Z9Verhaal.doe(p, Z9Ids.ACTIE_RIJDIER + ":pompoenkoets");   // (yours from now on: the test ride is the next step)
            }
            List<String> sprekers = q.praat().get(id);
            Praat.scene(p, Z9Verhaal.SLEUTEL, sprekers == null ? List.of(new Praat.Regel(g, "", NpcDef.gedagKey(id, p.getRandom())))
                    : QuestMotor.regels(p, g, sprekers, q.sleutel() + ".praat." + id + "."));
            return true;
        }
        if (wacht == null) {
            return false;
        }
        for (Quest q : Questlog.actieve(p)) {
            if (q != wacht && q.inleveren().equals(id) && Questlog.allesKlaar(p, q)) {
                return false;   // (something else to hand in here first)
            }
        }
        if (wacht.gever().equals(id) || wacht.inleveren().equals(id)) {
            QuestStap s = QuestStap.van(p, wacht);
            Praat.scene(p, Z9Verhaal.SLEUTEL, List.of(new Praat.Regel(g, "", wacht.sleutel() + ".bezig"), new Praat.Regel(g, "", QuestStap.P + "hint", s.wat(), s.waar())));
        } else {
            Praat.scene(p, Z9Verhaal.SLEUTEL, List.of(new Praat.Regel(g, "", NpcDef.gedagKey(id, p.getRandom()))));
        }
        return true;
    }

    /** After the closing line of their tale (Kantlijn: after all of them): the new lines, two times out of three. */
    private static boolean na(ServerPlayer p, RijkGuh g, String id) {
        List<String> l = naRegels(p, id);
        if (l.isEmpty() || bezet(p, id)) {
            return false;
        }
        String k = l.get(p.getRandom().nextInt(l.size()));
        if (dienst(id) ? !eenmalig(p, "na_" + k) : gehad(p, "na_" + k) && p.getRandom().nextInt(3) == 0) {
            return false;
        }
        eenmalig(p, "na_" + k);
        Praat.scene(p, Z9Verhaal.SLEUTEL, List.of(new Praat.Regel(g, "", k)));
        return true;
    }

    /** The keys of the "after" lines this player may hear from this NPC. */
    static List<String> naRegels(ServerPlayer p, String id) {
        List<String> l = new ArrayList<>();
        for (String s : Z9Ids.SPROOKJES) {
            String k = Z9Verhaal.Z + "na." + s + "." + id + ".";
            if (Language.getInstance().has(k + "0") && Z9Stand.slot(p, s)) {
                voeg(l, k);
            }
        }
        if (Z9Stand.alle(p)) {
            voeg(l, Z9Verhaal.Z + "na.alle." + id + ".");
        }
        return l;
    }

    private static void voeg(List<String> l, String sleutel) {
        for (int i = 0; Language.getInstance().has(sleutel + i); i++) {
            l.add(sleutel + i);
        }
    }

    private static boolean dienst(String id) {
        NpcDef d = Npcs.van(id);
        return d != null && d.rol() != null || QuestMotor.EXTRA.containsKey(id);
    }

    /** Has this NPC quest business with this player now (to give, hand in, or talk about)? */
    static boolean bezet(ServerPlayer p, String id) {
        for (Quest q : Questlog.actieve(p)) {
            if (q.gever().equals(id) || q.inleveren().equals(id)) {
                return true;
            }
            for (int i = 0; i < q.doelen().size(); i++) {
                if (q.doelen().get(i).doel().equals(id) && !Questlog.doelKlaar(p, q, i)) {
                    return true;
                }
            }
        }
        for (Quest q : Quests.alle().values()) {
            if (q.gever().equals(id) && !q.auto() && Questlog.beschikbaar(p, q)) {
                return true;
            }
        }
        return false;
    }

    /** VERHAAL9 10: one extra line for who saw more of the continent (once, in chat, never needed). */
    private static void extra(ServerPlayer p, String id) {
        String k = switch (id) {
            case "z9_guhbin" -> Questlog.vlag(p, Z8Ids.VLAG_ELF) ? "guhbin" : null;
            case "z9_remise" -> Questlog.vlag(p, Z8Ids.VLAG_KLAAR) ? "remise" : null;
            case "z9_alice" -> Questlog.vlag(p, Z8Ids.VLAG_MOL) ? "alice" : null;
            case "z9_reiger" -> Questlog.vlag(p, Z8Ids.VLAG_ZWAAN) && Questlog.klaar(p, "z9_le2_spiegelwater") ? "reiger" : null;
            default -> null;
        };
        if (k != null && eenmalig(p, "extra_" + k)) {
            Z9Verhaal.zegt(p, id, "extra." + k);
        }
    }

    /** VERHAAL9 10: two people of zone 8 about the book behind their hills (each line once, in chat; nothing while zone 9 is closed). */
    static void zone8(ServerPlayer p, String id) {
        if (!id.equals("z8_veerman") && !id.equals("z8_nergens") || nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort.serverDicht(p, Z9Ids.ZONE)) {
            return;
        }
        String k = id.equals("z8_veerman") ? Z9Stand.aantal(p) > 0 ? "veerman" : null : Z9Stand.alle(p) ? "nergens.uit" : "nergens";
        if (k != null && eenmalig(p, "extra_" + k)) {
            Z9Verhaal.zegt(p, id, "extra." + k);
        }
    }

    // ---- the moments with an NPC ------------------------------------------------------------------------------------------------------

    private static void handdoek(ServerPlayer p, @Nullable RijkGuh g, String id) {
        regels(p, g, "handdoek." + id.substring(3));
        p.level().playSound(null, p.blockPosition(), SoundEvents.WOOL_PLACE, net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 1.2f);
        meld(p, "handdoek");
    }

    private static void wolfSoep(ServerPlayer p, @Nullable RijkGuh g) {
        if (g != null) {
            regels(p, g, "wolf_soep");
        } else {
            Z9Verhaal.zegt(p, "z9_wolf", "wolf_soep");
        }
        p.level().playSound(null, p.blockPosition(), SoundEvents.GENERIC_DRINK.value(), net.minecraft.sounds.SoundSource.PLAYERS, 0.9f, 0.7f);
        meld(p, "wolf_soep");
    }

    private static void kikkerkus(ServerPlayer p, @Nullable RijkGuh g) {
        Z9Keuze.vraag(p, List.of(new Praat.Regel(g, g == null ? "vadsrijk.npc.naam.z9_kikkerblub" : "", Z9Verhaal.Z + "kikkerkus.vraag")), 0,
                new Z9Keuze.Keus(Z9Verhaal.Z + "kikkerkus.ja", x -> {
                    Z9Verhaal.zeg(x, "kikkerkus", ChatFormatting.GREEN);
                    x.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 1200, 2, false, false, true));
                    x.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 1200, 0, false, false, true));
                    Z9Verhaal.geluid(x, SoundEvents.FROG_AMBIENT, 1f, 1.2f);
                    meld(x, "kikkerkus");
                }), new Z9Keuze.Keus(Z9Verhaal.Z + "kikkerkus.nee", x -> {
                }));
    }

    /** The mirror learns: three rounds, the kind answer is the first, second and third one in turn. */
    private static void compliment(ServerPlayer p, @Nullable RijkGuh g, boolean fout) {
        String Z = Z9Verhaal.Z;
        int r = stand(p, "z9:complimenten");
        List<Praat.Regel> l = new ArrayList<>();
        String naam = g == null ? "vadsrijk.npc.naam.z9_spiegel" : "";
        if (fout) {
            l.add(new Praat.Regel(g, naam, Z + "spiegel.fout"));
        }
        l.add(new Praat.Regel(g, naam, Z + "spiegel." + r));
        Z9Keuze.Keus[] k = new Z9Keuze.Keus[3];
        for (int i = 0; i < 3; i++) {
            boolean goed = i == r;
            k[i] = new Z9Keuze.Keus(Z + "spiegel." + r + "." + i, x -> {
                if (!goed) {
                    compliment(x, g, true);
                    return;
                }
                meld(x, "complimenten");
                if (wachtOp(x, "z9:complimenten")) {
                    compliment(x, g, false);
                } else {
                    Z9Verhaal.zegt(x, "z9_spiegel", "spiegel.klaar");
                }
            });
        }
        Z9Keuze.vraag(p, l, r, k);
    }

    /** Three times wrong on purpose: the real name is always among the four; whoever says it makes everybody jump and may try again. */
    private static void raad(ServerPlayer p, @Nullable RijkGuh g, boolean goedGeraden) {
        String Z = Z9Verhaal.Z;
        int r = Math.min(2, stand(p, "z9:raad"));
        List<Praat.Regel> l = new ArrayList<>();
        if (goedGeraden) {
            l.add(verteller("raad.schrik"));
        }
        l.add(new Praat.Regel(g, g == null ? "vadsrijk.npc.naam.z9_repelguhtje" : "", Z + "raad." + r));
        Z9Keuze.Keus[] k = new Z9Keuze.Keus[4];
        for (int i = 0; i < 4; i++) {
            boolean naam = i == RAAD_GOED[r];
            k[i] = new Z9Keuze.Keus(Z + "raad." + r + "." + i, x -> {
                if (naam) {
                    raad(x, g, true);
                    return;
                }
                meld(x, "raad");
                if (wachtOp(x, "z9:raad")) {
                    raad(x, g, false);
                } else {
                    Praat.scene(x, Z9Verhaal.SLEUTEL, List.of(new Praat.Regel(g, g == null ? "vadsrijk.npc.naam.z9_repelguhtje" : "", Z + "raad.klaar"), verteller("raad.iedereen")));
                }
            });
        }
        Z9Keuze.vraag(p, l, 0, k);
    }

    // ---- areas, the tracker ---------------------------------------------------------------------------------------------------------------

    static void gebied(ServerPlayer p, String gebied) {
        if (!gebied.startsWith("z9_")) {
            return;
        }
        Tips.toon(p, "vadsrijk.npc.tip.z9_level");
        if (gebied.equals("z9_boekenlegger")) {
            boekenlegger(p);
        }
        if (gebied.equals("z9_doorn_kamer")) {
            doornGevonden(p);
        }
    }

    static void boekenlegger(ServerPlayer p) {
        if (!Questlog.vlag(p, Z9Ids.VLAG_BOEKENLEGGER)) {
            Questlog.zetVlag(p, Z9Ids.VLAG_BOEKENLEGGER, true);
            Z9Verhaal.zeg(p, "boekenlegger", ChatFormatting.GOLD);
        }
    }

    /** You found Doornguhsje's castle: from now on it may be named (book, guide). */
    static void doornGevonden(ServerPlayer p) {
        if (!Questlog.vlag(p, Z9Ids.VLAG_DOORN)) {
            Questlog.zetVlag(p, Z9Ids.VLAG_DOORN, true);
            GuhAdvancements.grant(p, "vr_z9_doorn");
        }
    }

    /** On the mainland's ground east of the sea (not Hoogvads in the sky, not zone 5's tiles)? */
    private static boolean vasteland(double x, double y, double z) {
        return x >= 3200 && z < 400 && y < 250
                && nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones.zoneVan(x, y, z) != nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones.Zone.Z5;
    }

    /** Between the book and the rest of the mainland you walk, both ways (zone 8's {@code teVoet} asks it after the merge). */
    public static boolean teVoet(ServerPlayer p, BlockPos d) {
        return (Z9VerhaalPlekken.zone9(p.getX(), p.getY(), p.getZ()) || Z9VerhaalPlekken.zone9(d.getX() + 0.5, d.getY(), d.getZ() + 0.5))
                && vasteland(p.getX(), p.getY(), p.getZ()) && vasteland(d.getX(), d.getY(), d.getZ());
    }

    /** The tracker: a zone-9 target while you are not on the mainland: first zone 6's airship. And the parcels: first the shop. */
    static QuestStap route(ServerPlayer p, QuestStap s) {
        BlockPos d = s.doel();
        if (d == null || !QuestStap.inRijk(p) || !Z9VerhaalPlekken.zone9(d.getX() + 0.5, d.getY(), d.getZ() + 0.5)) {
            return s;
        }
        if (!Z9VerhaalPlekken.zone9(p.getX(), p.getY(), p.getZ()) && !teVoet(p, d)) {
            BlockPos luchthaven = nl.juiced.guhs.feature.vadsrijk.zone6.verhaal.Z6VerhaalPlekken.AANKOMST;
            return new QuestStap(s.quest(), s.hoofd(), s.titel(), s.wat(), Component.translatable(QuestStap.PLEK + "poi.z6_luchthaven"), luchthaven, s.extra());
        }
        if (d.equals(Z9VerhaalPlekken.poi("z9_pakje_af")) && wachtOp(p, "z9:pakje") && pakjesOp(p) < 3) {
            return new QuestStap(s.quest(), s.hoofd(), s.titel(), s.wat(), Component.translatable(QuestStap.PLEK + "poi.z9_winkel"), Z9VerhaalPlekken.poi("z9_pakje_1"), s.extra());
        }
        if (d.equals(Z9VerhaalPlekken.poi("z9_sleep_eind")) && wachtOp(p, "z9:sleep") && !SLEEP.containsKey(p.getUUID())) {
            return new QuestStap(s.quest(), s.hoofd(), s.titel(), s.wat(), Component.translatable(QuestStap.PLEK + "poi.z9_sleep_start"), Z9VerhaalPlekken.poi("z9_sleep_start"),
                    s.extra());
        }
        return s;
    }

    // ---- the ticker --------------------------------------------------------------------------------------------------------------------

    static void tick(MinecraftServer server) {
        long t = server.getTickCount();
        if (t % 10 != 8) {
            return;
        }
        ServerLevel sl = Vadsrijk.level(server);
        if (sl == null) {
            return;
        }
        for (ServerPlayer p : sl.players()) {
            if (p.isSpectator() || !Z9VerhaalPlekken.zone9(p.getX(), p.getY(), p.getZ())) {
                continue;
            }
            if (t % 100 == 8) {
                langzaam(p);
            }
            if (RijkScenes.bezig(p) || Z9Verhaal.bezig(p)) {
                continue;
            }
            stap(p, sl);
        }
    }

    /** Every 5 s: the nets (a closing line, the dog-ear, the strips' rewards that were missed by logging out at the wrong moment). */
    static void langzaam(ServerPlayer p) {
        if (Praat.bezig(p) || Z9Verhaal.bezig(p)) {
            return;
        }
        for (String s : Z9Ids.SPROOKJES) {
            if (!Z9Stand.slot(p, s) && Questlog.klaar(p, Z9Ids.LAATSTE.get(s)) && !Z9Verhaal.staatInRij(p, "slot_" + s)) {
                Z9Verhaal.speel(p, "slot_" + s);
                return;
            }
        }
        Z9Verhaal.ezelsoorNet(p);
        Z9Vondsten.alleStrookjes(p);
    }

    /** One check of everything zone 9's story does for this player (also called by the tests and the quest robot). */
    static void stap(ServerPlayer p, ServerLevel sl) {
        if (eenmalig(p, "aankomst")) {
            Z9Verhaal.zeg(p, "aankomst", ChatFormatting.GOLD);
        }
        if (!Questlog.vlag(p, Z9Ids.VLAG_BOEKENLEGGER) && NpcHaken.bij(p, Z9WereldPlekken.BOEKENLEGGER, 24, 16)) {
            boekenlegger(p);
        }
        Z9Reizen.kijk(p);
        plekken(p, sl);
        verhaal(p, sl);
        Z9Vondsten.zoekAlles(p, sl);
    }

    /** GEBIED "poi:z9_*": in story order, with their own radius, plus what happens there. */
    static void plekken(ServerPlayer p, ServerLevel sl) {
        for (Quest q : Questlog.actieve(p)) {
            for (int i = 0; i < q.doelen().size(); i++) {
                Quest.Doel d = q.doelen().get(i);
                if (Questlog.doelKlaar(p, q, i)) {
                    continue;
                }
                if (d.type() == Quest.Doel.Type.GEBIED && d.doel().startsWith("poi:z9_")) {
                    String poi = d.doel().substring(4);
                    BlockPos b = Z9VerhaalPlekken.poi(poi);
                    if (b != null && NpcHaken.bij(p, b, Z9VerhaalPlekken.straal(poi), Z9VerhaalPlekken.hoogte(poi))) {
                        Questlog.tel(p, d.type(), x -> x == d, 1);
                        bijPlek(p, poi);
                    }
                }
                if (!LOS.contains(q.id())) {
                    break;
                }
            }
        }
    }

    private static void bijPlek(ServerPlayer p, String poi) {
        switch (poi) {
            case "z9_ballenkelder" -> Z9Verhaal.zeg(p, "kelder", ChatFormatting.GREEN);
            case "z9_spiegelwater" -> {
                Z9Verhaal.zegt(p, "z9_reiger", "spiegelwater");
                Z9Verhaal.doe(p, "z9_leen:zwanenvleugels:60");   // (slice spullen: a minute of swan wings, only to look at)
            }
            case "z9_hol_landing" -> Z9Verhaal.zegt(p, "z9_alice", "landing");
            case "z9_doorn_kamer" -> Z9Verhaal.zeg(p, "doornkamer", ChatFormatting.LIGHT_PURPLE);
            case "z9_winkel" -> Z9Verhaal.zegt(p, "z9_niks", "winkel");
            case "z9_klok" -> Z9Verhaal.zeg(p, "klok", ChatFormatting.GOLD);
            case "z9_vuur" -> Z9Verhaal.zeg(p, "vuur", ChatFormatting.GOLD);
            default -> {
            }
        }
    }

    /** Story moments at spots, and the stand-ins for the games. */
    static void verhaal(ServerPlayer p, ServerLevel sl) {
        if (Z9Keuze.open(p) && Praat.bezig(p)) {
            return;
        }
        heg(p);
        boolean vrij = !Praat.bezig(p);
        // --- the tower
        if (vrij && wachtOp(p, "z9:vlecht") && bij(p, "z9_vlecht_spel", 3) && probeer(p, "vlecht", 60)) {
            vlecht(p, 0, false);
            return;
        }
        // --- Doornguhsje
        if (wachtOp(p, "z9:wekker") && bij(p, "z9_nachtkastje", 4)) {
            Z9Verhaal.geluid(p, SoundEvents.BELL_BLOCK, 1f, 1.6f);
            Z9Verhaal.zeg(p, "wekker", ChatFormatting.LIGHT_PURPLE);
            Z9Verhaal.zegt(p, "z9_wekker", "wekker.zin");
            meld(p, "wekker");
        }
        if (vrij && wachtOp(p, "z9:kus") && bij(p, "z9_voeteneind", 3) && probeer(p, "kus", 60)) {
            Z9Keuze.vraag(p, List.of(verteller("kus.vraag")), 0, new Z9Keuze.Keus(Z9Verhaal.Z + "kus.ja", x -> {
                Z9Verhaal.geluid(x, SoundEvents.WOOL_HIT, 1f, 0.6f);
                Z9Verhaal.zeg(x, "kus", ChatFormatting.LIGHT_PURPLE);
                meld(x, "kus");
            }), new Z9Keuze.Keus(Z9Verhaal.Z + "kus.nee", x -> {
            }));
            return;
        }
        if (vrij && wachtOp(p, "z9:pannenkoek") && bij(p, "z9_nachtkastje", 4) && probeer(p, "pannenkoek", 200)) {
            Z9Verhaal.zeg(p, "pannenkoek", ChatFormatting.GOLD);
            Z9Verhaal.speel(p, "doornguhsje");
            return;
        }
        // --- the bigguhs
        if (wachtOp(p, "z9:wolf_soep") && bij(p, "z9_wolf_soep", 2)) {
            wolfSoep(p, null);
        }
        for (int i = 1; i <= 3; i++) {
            if (wachtOp(p, "z9:huis_wolf") && bij(p, "z9_bouw_" + i, 3) && eenmalig(p, "bouw_" + i)) {
                Z9Verhaal.zeg(p, "bouw." + stand(p, "z9:huis_wolf"), ChatFormatting.YELLOW);
                Z9Verhaal.geluid(p, SoundEvents.WOOD_PLACE, 1f, 1.3f);
                meld(p, "huis_wolf");
            }
            if (wachtOp(p, "z9:mandje") && bij(p, "z9_mandje_" + i, 2) && eenmalig(p, "mandje_" + i)) {
                Z9Verhaal.zeg(p, "mandje", ChatFormatting.GRAY);
                Z9Verhaal.geluid(p, SoundEvents.GENERIC_EAT.value(), 0.7f, 1.3f);
                meld(p, "mandje");
            }
        }
        if (wachtOp(p, "z9:wolf") && bij(p, "z9_wolfveld", 14) && !BuiltInRegistries.ENTITY_TYPE.containsKey(Identifier.parse("guhs:vr_z9_baas_wolf"))) {
            Z9Verhaal.zeg(p, "stand.wolf", ChatFormatting.GRAY);
            meld(p, "wolf");
        }
        // --- the ball
        if (wachtOp(p, "z9:muiltje") && bij(p, "z9_muiltje", 3)) {
            Z9Verhaal.zeg(p, "muiltje", ChatFormatting.LIGHT_PURPLE);
            meld(p, "muiltje");
        }
        if (wachtOp(p, "z9:wijzer") && bij(p, "z9_wijzer", 3)) {
            Z9Verhaal.geluid(p, SoundEvents.BELL_BLOCK, 1f, 0.6f);
            Z9Verhaal.zeg(p, "wijzer", ChatFormatting.GOLD);
            meld(p, "wijzer");
        }
        // --- the Blubs
        if (wachtOp(p, "z9:appeltaart") && bij(p, "z9_oven", 3)) {
            Z9Verhaal.geluid(p, SoundEvents.SMOKER_SMOKE, 1f, 1f);
            Z9Verhaal.zeg(p, "appeltaart", ChatFormatting.RED);
            meld(p, "appeltaart");
        }
        if (vrij && wachtOp(p, "z9:complimenten") && bij(p, "z9_spiegelvraag", 2.5) && probeer(p, "spiegel", 100)) {
            compliment(p, null, false);
            return;
        }
        if (vrij && wachtOp(p, "z9:kikkerkus") && bij(p, "z9_kus", 2.5) && probeer(p, "kikkerkus", 200)) {
            kikkerkus(p, null);
            return;
        }
        if (vrij && wachtOp(p, "z9:oversteken") && bij(p, "z9_oversteken", 4) && probeer(p, "oversteken", 100)) {
            oversteken(p, null);
            return;
        }
        pakjes(p);
        sleep(p);
        // --- the boots, the spool, the reading
        for (int i = 1; i <= 3; i++) {
            if (wachtOp(p, "z9:muur") && bij(p, "z9_touw_" + i, 3)) {
                Z9Verhaal.geluid(p, SoundEvents.WOOL_PLACE, 1f, 0.6f);
                Z9Verhaal.zeg(p, "muur", ChatFormatting.YELLOW);
                meld(p, "muur");
            }
        }
        if (vrij && wachtOp(p, "z9:nietluisteren") && bij(p, "z9_vuur", 7) && probeer(p, "lied", 100)) {
            lied(p, null);
            return;
        }
        if (vrij && wachtOp(p, "z9:raad") && bij(p, "z9_raad", 3) && probeer(p, "raad", 200)) {
            raad(p, null, false);
            return;
        }
        for (String plek : VOORLEES) {
            if (vrij && wachtOp(p, "z9:voorlezen") && !gehad(p, "voorlees_" + plek) && bij(p, plek, 5) && probeer(p, "voorlees", 100)) {
                voorlezen(p, plek);
                return;
            }
        }
        spelen(p);
        // --- the lookouts (kern panorama + the book)
        for (String id : Z9VerhaalPlekken.UITKIJK_IDS) {
            BlockPos b = Z9VerhaalPlekken.poi(id);
            if (b != null && NpcHaken.bij(p, b, 5, 5) && Spelers.data(p).gezien.add("vr_w_uitkijk_" + id)) {
                Uitkijken.panorama(p, new WereldPlekken.Uitkijk(id, b));
                if (Z9VerhaalPlekken.UITKIJK_IDS.stream().allMatch(u -> Spelers.data(p).gezien.contains("vr_w_uitkijk_" + u))) {
                    GuhAdvancements.grant(p, "vr_z9_uitkijken_alle");
                }
                return;
            }
        }
    }

    // ---- the hedge of Doornguhsje ------------------------------------------------------------------------------------------------------

    /** Tickling works once Geeuw told you; from then on always (in and out). Getting out always works. */
    private static void heg(ServerPlayer p) {
        BlockPos h = Z9VerhaalPlekken.poi("z9_heg_1");
        if (h == null || h.distSqr(p.blockPosition()) > 80 * 80) {
            return;
        }
        for (int i = 1; i <= 3; i++) {
            if (bij(p, "z9_heg_" + i, 2.2)) {
                if (p.isShiftKeyDown()) {
                    kietel(p, i, true);
                } else if (probeer(p, "heghint", 80)) {
                    Z9Verhaal.hint(p, "heg.hint", ChatFormatting.LIGHT_PURPLE);
                }
                return;
            }
            if (bij(p, "z9_heg_" + i + "_binnen", 1.6) && p.isShiftKeyDown() && naarBuiten(p) && deurloos() && probeer(p, "heg", 40)) {
                Z9Verhaal.zeg(p, "heg.terug", ChatFormatting.LIGHT_PURPLE);
                Z9Verhaal.zet(p, Z9VerhaalPlekken.poi("z9_heg_" + i), 0f);
                return;
            }
        }
        if (bij(p, "z9_doorn_uitgang", 2) && deurloos()) {
            if (p.isShiftKeyDown() && probeer(p, "heg", 40)) {
                Z9Verhaal.zeg(p, "heg.terug", ChatFormatting.LIGHT_PURPLE);
                Z9Verhaal.zet(p, h, 0f);
            } else if (probeer(p, "heghint", 80)) {
                Z9Verhaal.hint(p, "heg.uit", ChatFormatting.LIGHT_PURPLE);
            }
        }
    }

    /** Looking out of the hedge (south); whoever came in looks the other way, so holding the sneak key never sends you back. */
    private static boolean naarBuiten(ServerPlayer p) {
        return Math.abs(net.minecraft.util.Mth.wrapDegrees(p.getYRot())) < 70;
    }

    private static boolean deurloos() {
        return Z9Deuren.alle().stream().noneMatch(d -> d.id().startsWith("z9_heg"));
    }

    /** The feathers of the slice spelen in the hedge take whoever clicks them through (its rows in {@link Z9Deuren}). */
    private static boolean veren() {
        return Z9Deuren.alle().stream().anyMatch(d -> d.id().startsWith("z9_doornheg"));
    }

    /** A tickle at hedge i (sneaking next to it, or a click on it): the meld once per hedge, and the hedge opens for a moment. */
    static void kietel(ServerPlayer p, int i, boolean erdoor) {
        if (Questlog.status(p, DO1) == 0) {
            if (probeer(p, "heg", 40)) {
                Z9Verhaal.zeg(p, "heg.dicht", ChatFormatting.GRAY);
            }
            return;
        }
        if (!probeer(p, "heg", 40)) {
            return;
        }
        Z9Verhaal.geluid(p, SoundEvents.CHERRY_LEAVES_HIT, 1f, 1.4f);
        if (wil(p, "z9:heg") && eenmalig(p, "heg_" + i)) {
            Z9Verhaal.zeg(p, "heg." + i, ChatFormatting.LIGHT_PURPLE);
            meld(p, "heg");
        } else {
            Z9Verhaal.zeg(p, "heg.weer", ChatFormatting.LIGHT_PURPLE);
        }
        if (erdoor && deurloos()) {
            Z9Verhaal.zet(p, Z9VerhaalPlekken.poi("z9_heg_" + i + "_binnen"), 180f);
        }
    }

    /** (right click on a block) The hedge next to you. */
    static void geklikt(ServerPlayer p, BlockPos b) {
        if (!Z9VerhaalPlekken.zone9(p.getX(), p.getY(), p.getZ())) {
            return;
        }
        for (int i = 1; i <= 3; i++) {
            BlockPos h = Z9VerhaalPlekken.poi("z9_heg_" + i);
            if (h != null && bij(p, "z9_heg_" + i, 4) && b.distSqr(h) < 25) {
                kietel(p, i, !veren());
                return;
            }
        }
    }

    // ---- questions at a spot ---------------------------------------------------------------------------------------------------------------

    /** The braid: three strands, the sparrow points (left, right, middle). */
    private static void vlecht(ServerPlayer p, int r, boolean fout) {
        String Z = Z9Verhaal.Z;
        int goed = new int[] {0, 2, 1}[r];
        List<Praat.Regel> l = new ArrayList<>();
        if (fout) {
            l.add(verteller("vlecht.fout"));
        }
        l.add(verteller("vlecht." + r));
        Z9Keuze.Keus[] k = new Z9Keuze.Keus[3];
        for (int i = 0; i < 3; i++) {
            int keus = i;
            k[i] = new Z9Keuze.Keus(Z + "vlecht.streng." + i, x -> {
                if (keus != goed) {
                    vlecht(x, r, true);
                } else if (r < 2) {
                    vlecht(x, r + 1, false);
                } else {
                    Z9Verhaal.zegt(x, "z9_vlechtje", "vlecht.klaar");
                    meld(x, "vlecht");
                }
            });
        }
        Z9Keuze.vraag(p, l, goed, k);
    }

    private static void oversteken(ServerPlayer p, @Nullable String fout) {
        String Z = Z9Verhaal.Z;
        List<Praat.Regel> l = new ArrayList<>();
        if (fout != null) {
            l.add(verteller("oversteken.fout." + fout));
        }
        l.add(verteller("oversteken.vraag"));
        Z9Keuze.vraag(p, l, 2, new Z9Keuze.Keus(Z + "oversteken.0", x -> oversteken(x, "0")), new Z9Keuze.Keus(Z + "oversteken.1", x -> oversteken(x, "1")),
                new Z9Keuze.Keus(Z + "oversteken.2", x -> {
                    Z9Verhaal.zegt(x, "z9_lelijk", "oversteken.klaar");
                    meld(x, "oversteken");
                }));
    }

    private static void lied(ServerPlayer p, @Nullable String fout) {
        String Z = Z9Verhaal.Z;
        List<Praat.Regel> l = new ArrayList<>();
        if (fout != null) {
            l.add(verteller("lied.fout." + fout));
        }
        l.add(new Praat.Regel(null, "vadsrijk.npc.naam.z9_repelguhtje", Z + "lied.0"));
        l.add(verteller("lied.1"));
        l.add(new Praat.Regel(null, "vadsrijk.npc.naam.z9_repelguhtje", Z + "lied.2"));
        Z9Keuze.vraag(p, l, 1, new Z9Keuze.Keus(Z + "lied.keus.0", x -> lied(x, "0")), new Z9Keuze.Keus(Z + "lied.keus.1", x -> {
            Z9Verhaal.zeg(x, "lied.klaar", ChatFormatting.GOLD);
            meld(x, "nietluisteren");
        }), new Z9Keuze.Keus(Z + "lied.keus.2", x -> lied(x, "2")));
    }

    /** Reading a closing line of your own to the book: three of them to choose from, the book likes every one. */
    private static void voorlezen(ServerPlayer p, String plek) {
        List<String> eigen = new ArrayList<>(Z9Ids.SPROOKJES.stream().filter(s -> Z9Stand.slot(p, s)).toList());
        if (eigen.isEmpty()) {
            eigen.addAll(Z9Ids.SPROOKJES.subList(0, 3));   // (a dev skip)
        }
        java.util.Collections.shuffle(eigen, new java.util.Random(p.getUUID().hashCode() * 31L + plek.hashCode()));
        int n = Math.min(3, eigen.size());
        Z9Keuze.Keus[] k = new Z9Keuze.Keus[n];
        for (int i = 0; i < n; i++) {
            k[i] = new Z9Keuze.Keus(Z9Verhaal.Z + "slotregel." + eigen.get(i), x -> {
                if (!wil(x, "z9:voorlezen") || !eenmalig(x, "voorlees_" + plek)) {
                    return;
                }
                Z9Verhaal.geluid(x, SoundEvents.BOOK_PAGE_TURN, 1f, 0.8f);
                Z9Verhaal.zeg(x, "voorlezen." + Math.min(2, stand(x, "z9:voorlezen")), ChatFormatting.GOLD);
                meld(x, "voorlezen");
            });
        }
        Z9Keuze.vraag(p, List.of(verteller("voorlezen.vraag")), 0, k);
    }

    // ---- the parcels and the train --------------------------------------------------------------------------------------------------------

    /** Parcels picked up so far (0..3). */
    static int pakjesOp(ServerPlayer p) {
        int n = 0;
        for (int i = 1; i <= 3; i++) {
            n += gehad(p, "pakje_" + i) ? 1 : 0;
        }
        return n;
    }

    private static void pakjes(ServerPlayer p) {
        if (!wachtOp(p, "z9:pakje")) {
            return;
        }
        for (int i = 1; i <= 3; i++) {
            if (bij(p, "z9_pakje_" + i, 2) && eenmalig(p, "pakje_" + i)) {
                Z9Verhaal.zeg(p, "pakje.op", ChatFormatting.GRAY, pakjesOp(p));
            }
        }
        int vast = pakjesOp(p) - stand(p, "z9:pakje");
        if (vast > 0 && p.isSprinting() && probeer(p, "mouw", 100)) {
            Z9Verhaal.zeg(p, "pakje.mouw", ChatFormatting.GRAY);
        }
        if (bij(p, "z9_pakje_af", 4)) {
            for (int i = 0; i < vast; i++) {
                meld(p, "pakje");
            }
            if (vast > 0) {
                Z9Verhaal.zeg(p, "pakje.af", ChatFormatting.GRAY, stand(p, "z9:pakje"));
            } else if (probeer(p, "pakjehint", 200)) {
                Z9Verhaal.hint(p, "pakje.hint", ChatFormatting.GRAY);
            }
        }
    }

    private static void sleep(ServerPlayer p) {
        if (!wachtOp(p, "z9:sleep")) {
            SLEEP.remove(p.getUUID());
            return;
        }
        Integer fout = SLEEP.get(p.getUUID());
        if (fout == null || fout < 0) {
            if (bij(p, "z9_sleep_start", 3)) {
                SLEEP.put(p.getUUID(), fout == null ? 0 : -fout);
                Z9Verhaal.zeg(p, "sleep.op", ChatFormatting.GOLD);
            } else if (bij(p, "z9_sleep_eind", 4) && probeer(p, "sleephint", 200)) {
                Z9Verhaal.hint(p, "sleep.hint", ChatFormatting.GOLD);
            }
            return;
        }
        if (p.isSprinting() && fout < 3) {
            SLEEP.put(p.getUUID(), -(fout + 1));   // (dropped: pick it up again; after three times the pages hold it for you)
            Z9Verhaal.zeg(p, fout + 1 < 3 ? "sleep.val" : "sleep.hulp", ChatFormatting.GOLD);
            return;
        }
        if (bij(p, "z9_sleep_eind", 4) && probeer(p, "optocht", 400)) {
            Z9Verhaal.speel(p, "optocht");
        }
    }

    // ---- the games (slice spelen): stand-ins and the net -------------------------------------------------------------------------------------

    private static void spelen(ServerPlayer p) {
        boolean spel = Z9Verhaal.heeft(Z9Ids.ACTIE_SPEL);
        for (Map.Entry<String, String> e : SPEL_PLEK.entrySet()) {
            if (!wachtOp(p, e.getKey())) {
                continue;
            }
            String id = e.getKey().substring(e.getKey().lastIndexOf(':') + 1);
            if (spel) {
                if (!bij(p, e.getValue(), 14)) {
                    continue;
                }
                int n = NET.computeIfAbsent(p.getUUID(), k -> new HashMap<>()).merge(id, 1, Integer::sum);
                if (n < HULP) {
                    continue;
                }
                Z9Verhaal.zeg(p, "hulp", ChatFormatting.GRAY);
            } else {
                if (!bij(p, e.getValue(), 5)) {
                    continue;
                }
                Z9Verhaal.zeg(p, "stand." + id, ChatFormatting.GRAY);
                if (id.equals("roetsj")) {
                    Z9Verhaal.zet(p, Z9VerhaalPlekken.poi("z9_roetsj_af"), 0f);
                }
            }
            NET.remove(p.getUUID());
            if (e.getKey().startsWith(Z9Ids.MELD_SPEL + ":")) {
                NpcApi.meld(p, Z9Ids.MELD_SPEL, "schaak:opgelost");
            } else {
                meld(p, id);
            }
        }
    }

    /** (the quest robot, Questlopen) The wolf only sits there sniffing until somebody clicks him: wakes the ones near by; how many. */
    static int wekWolf(ServerPlayer p, ServerLevel sl) {
        int n = 0;
        for (net.minecraft.world.entity.Entity e : sl.getEntities(p, p.getBoundingBox().inflate(32))) {
            if (BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString().equals("guhs:vr_z9_baas_wolf")) {
                try {
                    e.getClass().getMethod("maakWakker", ServerPlayer.class).invoke(e, p);
                    n++;
                } catch (ReflectiveOperationException ex) {
                    org.slf4j.LoggerFactory.getLogger("guhs/z9verhaal").warn("the wolf does not wake up", ex);
                }
            }
        }
        return n;
    }

    /** (the quest robot) What you do on the way to the target spot, not at it. */
    private static void robot(ServerPlayer p) {
        if (wachtOp(p, "z9:wolf") && bij(p, "z9_wolfveld", 20) && p.level() instanceof ServerLevel sl) {
            wekWolf(p, sl);
        }
        if (wachtOp(p, "z9:pakje")) {
            for (int i = 1; i <= 3; i++) {
                eenmalig(p, "pakje_" + i);
            }
        }
        if (wachtOp(p, "z9:sleep")) {
            SLEEP.putIfAbsent(p.getUUID(), 0);
        }
        if (wachtOp(p, "z9:handdoek") && bij(p, "z9_bedjes", 6)) {
            BLUBS.stream().filter(b -> eenmalig(p, "handdoek_" + b)).forEach(b -> meld(p, "handdoek"));
        }
        for (int i = 1; i <= 3; i++) {
            if (wachtOp(p, "z9:heg") && bij(p, "z9_heg_1", 6) && eenmalig(p, "heg_" + i)) {
                meld(p, "heg");
            }
            if (wachtOp(p, "z9:huis_wolf") && bij(p, "z9_bouw_1", 6) && eenmalig(p, "bouw_" + i)) {
                meld(p, "huis_wolf");
            }
            if (wachtOp(p, "z9:mandje") && bij(p, "z9_mandje_1", 6) && eenmalig(p, "mandje_" + i)) {
                meld(p, "mandje");
            }
        }
        for (String plek : VOORLEES) {
            if (wachtOp(p, "z9:voorlezen") && bij(p, "z9_inktpot_top", 6) && eenmalig(p, "voorlees_" + plek)) {
                meld(p, "voorlezen");
            }
        }
        for (Map.Entry<String, Map<String, BlockPos>> e : Z9VerhaalPlekken.VONDST.entrySet()) {
            String quest = Z9VerhaalPlekken.VONDST_QUEST.get(e.getKey());
            BlockPos eerste = e.getValue().values().iterator().next();
            if (quest != null && actief(p, quest) && p.level() instanceof ServerLevel sl && NpcHaken.bij(p, eerste, 12, 12)) {
                e.getValue().forEach((id, b) -> Z9Vondsten.vind(p, sl, e.getKey(), id, b));
            }
        }
    }

    /** (dev/tests) */
    static void vergeet(ServerPlayer p) {
        for (String m : new String[] {SCHATTEN, GEGEVEN, BRIEVEN, GEHEIM, STROOK}) {
            Questlog.data(p).remove(m);
        }
        for (String m : Z9VerhaalPlekken.VONDST.keySet()) {
            Questlog.data(p).remove(m);
        }
        for (String id : Z9VerhaalPlekken.UITKIJK_IDS) {
            Spelers.data(p).gezien.remove("vr_w_uitkijk_" + id);
        }
        Spelers.data(p).extra.remove("z9verhaal");
        vergeetBij(p);
        Z9Keuze.vergeet(p);
    }

    /** (tests, logging out) Forget the timers. */
    static void vergeetBij(ServerPlayer p) {
        UUID id = p.getUUID();
        GEPROBEERD.remove(id);
        NET.remove(id);
    }

    static void uitgelogd(ServerPlayer p) {
        vergeetBij(p);
        SLEEP.remove(p.getUUID());
    }
}
