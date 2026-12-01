package nl.juiced.guhs.feature.vadsrijk.zone8.verhaal;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.ambacht.Materialen;
import nl.juiced.guhs.feature.vadsrijk.ambacht.MateriaalTas;
import nl.juiced.guhs.feature.vadsrijk.ambacht.NodeSoort;
import nl.juiced.guhs.feature.vadsrijk.kern.Haken;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Tips;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisType;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootBundel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Zeldzaamheid;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.ZonePools;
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
import nl.juiced.guhs.feature.vadsrijk.zone8.wereld.Z8WereldPlekken;
import nl.juiced.guhs.feature.verhaal.Praat;
import nl.juiced.guhs.quest.GuhAdvancements;

/**
 * Zone 8 on top of the shared quest hooks:
 * <ul>
 *   <li>NPC clicks before the normal dialogue (KLIK_VOOR): hugs, Dapper, the knabbel test, the tea visit, the finale's question, the
 *       hungry knights, a talk step in the middle of a quest with the NPC that also ends it, the lines of after the reveal / the raid;</li>
 *   <li>the spots, with their own radius, plus what happens there;</li>
 *   <li>stand-ins when another zone-8 slice is not in the tree (scenes, kerker, puzzles, field bosses), so nothing soft-locks;</li>
 *   <li>secrets, finds (only while their quest runs), the six letters, greetings, the extra lines for who saw more.</li>
 * </ul>
 * Everything is per player; nothing in the world locks for others. Memory in {@code extra("npc")}: maps z8_knuffels, z8_schatten,
 * z8_brieven, the find kinds, z8_gegeven (one-off moments); {@code extra("z8verhaal")}: the stars of the games for the book.
 */
public final class Z8Haken {
    public static final String KNUFFELS = "z8_knuffels", SCHATTEN = "z8_schatten", GEGEVEN = "z8_gegeven", BRIEVEN = "z8_brieven";
    static final String S08 = "z8_s08_elf", MOL1 = "z8_mol1_bel", MOL3 = "z8_mol3_boven";
    /** The chains (VERHAAL 6), in order; the last one holds the puzzle. */
    public static final Map<String, List<String>> KETENS = Map.of("hert", List.of("z8_he1_wielen", "z8_he2_proefrit", "z8_he3_lange_baan"), "zwaan",
            List.of("z8_zn1_nummer_vier", "z8_zn2_ander_lied", "z8_zn3_premiere"), "beer", List.of("z8_be1_ketting", "z8_be2_boodschappen", "z8_be3_ketel"), "das",
            List.of("z8_da1_welkomsttaart", "z8_da2_tuin", "z8_da3_thee", "z8_da4_vies"), "zwaard", List.of("z8_zw1_trekken", "z8_zw2_thee", "z8_zw3_broodmes"), "mol",
            List.of(MOL1, "z8_mol2_streep", MOL3));
    /** Quests whose places may be visited in any order. */
    static final Set<String> LOS = Set.of("z8_he2_proefrit");
    /** The bears you can be hugged by (hq02c). */
    static final Set<String> BEREN = Set.of("z8_omhelm", "z8_bouillon", "z8_ketting", "z8_zoutbaard", "z8_branding", "z8_bram", "z8_bertus", "z8_knuffelbeer_1",
            "z8_knuffelbeer_2", "z8_knuffelbeer_3", "z8_knuffelbeer_4", "z8_knuffelbeer_5", "z8_knuffelbeer_6");
    static final Set<String> KNABBELRIDDERS = Set.of("z8_keurig_veld", "z8_recht_veld", "z8_stijf");
    private static final Map<String, String> BAAS_MELD = Map.of("reus", "guhs:vr_z8_baas_reus", "draak", "guhs:vr_z8_baas_draak");
    private static final Map<String, String> PUZZEL = Map.of("puzzel_hert", "z8_lange_baan", "puzzel_zwaan", "z8_steiger", "puzzel_beer", "z8_katrol_1");
    /** 3 days of playing (VERHAAL 8, letter "goed"). */
    static final int DRIE_DAGEN = 72000;

    private static final Map<UUID, Map<String, Long>> GEPROBEERD = new HashMap<>();
    private static final Map<UUID, int[]> TELLER = new HashMap<>();   // {checks still at the tree, -, knocks on Dapper}
    private static final Map<UUID, Vec3> STIL = new HashMap<>();
    private static final Map<UUID, Long> GROET = new HashMap<>();
    private static final Map<UUID, String> IN_GEBIED = new HashMap<>();

    private Z8Haken() {
    }

    static void registreer() {
        Haken.GEBIED_BETREDEN.add(Z8Haken::gebied);
        NpcHaken.EIGEN_POI.add(id -> id.startsWith("z8_"));   // (our spots are counted here, with their moment)
        QuestMotor.KLIK_VOOR.add(Z8Haken::klikVoor);
        QuestRobot.PLEK_HAKEN.add((p, sl) -> {   // the quest robot / Questlopen: the spot triggers
            vergeetBij(p);
            stap(p, sl);
        });
        QuestRobot.SPOEL.add(Z8Verhaal::spoel);
        QuestRobot.LOS_OP.add(Z8Keuze::losOp);
        NpcApi.MELD.add(Z8Haken::gemeld);
        NpcApi.QUEST_KLAAR.add(Z8Haken::questKlaar);
        MateriaalTas.GEGEVEN.add(Z8Haken::verzameld);
        QuestStap.ROUTES.add(Z8Haken::route);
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
        NpcApi.meld(p, Z8Ids.MELD, wat);
    }

    private static int[] teller(ServerPlayer p) {
        return TELLER.computeIfAbsent(p.getUUID(), k -> new int[3]);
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

    // ---- what other slices report -----------------------------------------------------------------------------------------------------

    static void gemeld(ServerPlayer p, String soort, String waarde) {
        if (soort.equals(Z8Ids.MELD) && waarde.equals("finale")) {
            Z8Verhaal.onthuld(p);   // (the helmet is off: from now on the world talks about it)
        } else if (soort.equals(Z8Ids.MELD_SPEL)) {
            CompoundTag t = spel(p);
            t.putBoolean(waarde, true);
            if (waarde.endsWith(":ster3")) {
                t.putBoolean(waarde.replace(":ster3", ":ster1"), true);
            }
            Spelers.opgeslagen(p);
        }
    }

    /** What you did in the games ("steek:ster1" -> true): for the Verkenningsboek. */
    static CompoundTag spel(ServerPlayer p) {
        CompoundTag d = Spelers.data(p).extra("z8verhaal");
        if (!(d.get("spel") instanceof CompoundTag t)) {
            CompoundTag n = new CompoundTag();
            d.put("spel", n);
            return n;
        }
        return t;
    }

    static void questKlaar(ServerPlayer p, String quest) {
        if (quest.equals(Z8Ids.HQ04)) {
            Z8Verhaal.onthuld(p);
        }
    }

    /** MateriaalTas.GEGEVEN: wood and plants of tier 6+ in the Ridderrijk give bark and flax while Haverbuik's quest asks for it. */
    static void verzameld(ServerPlayer p, ItemStack s) {
        Materialen.Materiaal m = Materialen.van(s);
        if (m == null || m.tier() < 6 || !actief(p, "z8_hq02d_riemleer") || !Z8VerhaalPlekken.zone8(p.getX(), p.getY(), p.getZ())) {
            return;
        }
        String id = m.soort() == NodeSoort.HOUT ? "taaie_bast" : m.soort() == NodeSoort.KRUID ? "vlas" : null;
        if (id != null && wil(p, "guhs:vr_z8_npc_" + id)) {
            Questlog.geef(p, new ItemStack(Z8VerhaalRegistry.item(id)));
            Z8Verhaal.zeg(p, id.equals("vlas") ? "vlas" : "bast", ChatFormatting.GREEN);
            Questlog.kijkLive(p);
        }
    }

    // ---- NPC clicks -------------------------------------------------------------------------------------------------------------------

    private static void regels(ServerPlayer p, @Nullable RijkGuh g, String... keys) {
        List<Praat.Regel> l = new ArrayList<>();
        for (String k : keys) {
            l.add(new Praat.Regel(g, "", Z8Verhaal.Z + k));
        }
        Praat.scene(p, Z8Verhaal.SLEUTEL, l);
    }

    static boolean klikVoor(ServerPlayer p, RijkGuh g) {
        String id = g.npcId();
        if (!id.startsWith("z8_")) {
            return false;
        }
        if (!Z8Zicht.ziet(p, id)) {
            return true;   // (not there for you)
        }
        if (BEREN.contains(id)) {
            if (wil(p, "z8:omhelzing") && eenmalig(p, "omhelsd_" + id)) {
                omhelzing(p, g, Math.floorMod(id.hashCode(), 5));
                meld(p, "omhelzing");
                return true;
            }
            if (id.startsWith("z8_knuffelbeer_") && gehad(p, "omhelsd_" + id)) {
                omhelzing(p, g, -1);
                return true;
            }
        }
        if (KNABBELRIDDERS.contains(id) && (wil(p, "z8:knabbeltest") || actief(p, Z8Ids.HQ03) && gehad(p, "knabbel_" + id))) {
            boolean nieuw = eenmalig(p, "knabbel_" + id);
            regels(p, g, nieuw ? "knabbel." + id : "knabbel.al");
            if (nieuw) {
                meld(p, "knabbeltest");
            }
            return true;
        }
        if (id.startsWith("z8_knecht_")) {
            kom(p, id.substring(10));
            return true;
        }
        switch (id) {
            case "z8_dapper" -> {
                if (wil(p, "z8:paard_gerust")) {
                    int n = ++teller(p)[2];
                    p.level().playSound(null, g.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.NEUTRAL, 1f, 0.8f + 0.2f * n);
                    Z8Verhaal.zeg(p, "klop." + Math.min(3, n), ChatFormatting.GOLD);
                    if (n >= 3) {
                        teller(p)[2] = 0;
                        Z8Verhaal.doe(p, Z8Ids.ACTIE_RIJDIER + ":ridderpaard");   // (yours from now on: the test ride is the next step)
                        meld(p, "paard_gerust");
                    }
                    return true;
                }
            }
            case "z8_recht" -> {
                if (wil(p, "z8:puzzel_das")) {
                    thee(p, g, 1, false);
                    return true;
                }
            }
            case "z8_trompetje" -> {
                if (wachtOp(p, "z8:finale")) {
                    Z8Keuze.vraag(p, List.of(new Praat.Regel(g, "", Z8Verhaal.Z + "finale.vraag")), 0,
                            new Z8Keuze.Keus(Z8Verhaal.Z + "finale.ja", x -> Z8Verhaal.speel(x, "finale")), new Z8Keuze.Keus(Z8Verhaal.Z + "finale.nee", x -> {
                            }));
                    return true;
                }
            }
            case "z8_verfje" -> {
                if (wil(p, "z8spel:wapen:gemaakt") && Z8Verhaal.heeft(Z8Ids.ACTIE_WAPEN)) {
                    String Z = Z8Verhaal.Z;
                    Z8Keuze.vraag(p, List.of(new Praat.Regel(g, "", Z + "verfje.0"), new Praat.Regel(g, "", Z + "verfje.1"), new Praat.Regel(g, "", Z + "verfje.2")), 0,
                            new Z8Keuze.Keus(Z + "verfje.optie", x -> Z8Verhaal.doe(x, Z8Ids.ACTIE_WAPEN + ":teken")), new Z8Keuze.Keus(Z + "verfje.later", x -> {
                            }));
                    return true;
                }
            }
            case "z8_graafgraaf" -> {
                if (Questlog.status(p, MOL1) == 0) {   // (walked in without ringing: he heard you anyway)
                    bel(p);
                }
                Z8Verhaal.molGevonden(p);
            }
            case "z8_hinkepoot" -> {
                if (goedDaar(p)) {
                    Z8Verhaal.brief(p, "goed");
                    return true;
                }
            }
            default -> {
            }
        }
        extra(p, id);
        return midden(p, g, id) || na(p, g, id);
    }

    private static void omhelzing(ServerPlayer p, RijkGuh g, int n) {
        regels(p, g, n < 0 ? "omhelzing.al" : "omhelzing." + n);
        if (p.level() instanceof ServerLevel sl) {
            sl.sendParticles(p, ParticleTypes.HEART, true, true, p.getX(), p.getY() + 1.6, p.getZ(), 8, 0.5, 0.4, 0.5, 0.02);
        }
        p.level().playSound(null, p.blockPosition(), SoundEvents.WOOL_HIT, SoundSource.PLAYERS, 1f, 0.7f);
    }

    /**
     * A talk step with the NPC that also ends the quest (Uilke in hq01, Bram in hq05): only the step whose turn it is counts, with its own
     * lines; not yet its turn = the "how is it going" line. (QuestMotor would count both steps at once, without the lines.)
     */
    private static boolean midden(ServerPlayer p, RijkGuh g, String id) {
        for (Quest q : Questlog.actieve(p)) {
            if (!q.inleveren().equals(id) || !q.id().startsWith("z8_") || !q.praat().containsKey(id)) {
                continue;
            }
            int eerste = -1, n = 0, open = -1;
            for (int i = 0; i < q.doelen().size(); i++) {
                Quest.Doel d = q.doelen().get(i);
                boolean praat = d.type() == Quest.Doel.Type.PRAAT && d.doel().equals(id);
                n += praat ? 1 : 0;
                if (!Questlog.doelKlaar(p, q, i)) {
                    if (eerste < 0) {
                        eerste = i;
                    }
                    if (praat && open < 0) {
                        open = i;
                    }
                }
            }
            if (n < 2 || open < 0) {
                continue;
            }
            if (open == q.doelen().size() - 1) {   // only the last one left: the normal hand-in, or not its turn yet
                if (eerste == open) {
                    return false;
                }
            } else if (eerste == open || q.id().equals(Z8Ids.HQ05)) {   // (hq05: the three leaders in any order)
                Quest.Doel d = q.doelen().get(open);
                Questlog.tel(p, d.type(), x -> x == d, 1);
                Praat.scene(p, Z8Verhaal.SLEUTEL, QuestMotor.regels(p, g, q.praat().get(id), q.sleutel() + ".praat." + id + "."));
                return true;
            }
            QuestStap s = QuestStap.van(p, q);
            Praat.scene(p, Z8Verhaal.SLEUTEL, List.of(new Praat.Regel(g, "", q.sleutel() + ".bezig"), new Praat.Regel(g, "", QuestStap.P + "hint", s.wat(), s.waar())));
            return true;
        }
        return false;
    }

    /** After the reveal / the raid / the sword: the new lines. An NPC with a service says one once, then stays at its work. */
    private static boolean na(ServerPlayer p, RijkGuh g, String id) {
        List<String> l = new ArrayList<>();
        if (Questlog.vlag(p, Z8Ids.VLAG_BRIE_OM)) {
            voeg(l, "na.raid." + id);
        }
        if (l.isEmpty() && (id.equals("z8_korstje") ? Questlog.klaar(p, "z8_zw3_broodmes") : Questlog.vlag(p, Z8Ids.VLAG_ONTHULD))) {
            voeg(l, "na." + id);
        }
        if (l.isEmpty() || bezet(p, id)) {
            return false;
        }
        String k = l.get(p.getRandom().nextInt(l.size()));
        if (dienst(id) && !eenmalig(p, "na_" + k)) {
            return false;
        }
        Praat.scene(p, Z8Verhaal.SLEUTEL, List.of(new Praat.Regel(g, "", k)));
        return true;
    }

    private static void voeg(List<String> l, String sleutel) {
        for (int i = 0; Language.getInstance().has(Z8Verhaal.Z + sleutel + "." + i); i++) {
            l.add(Z8Verhaal.Z + sleutel + "." + i);
        }
    }

    private static boolean dienst(String id) {
        NpcDef d = Npcs.van(id);
        return d != null && d.rol() != null || QuestMotor.EXTRA.containsKey(id) || QuestMotor.reisNpc(id);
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

    /** VERHAAL 3.0: one extra line for who saw more of the continent (once, in chat, never needed). */
    private static void extra(ServerPlayer p, String id) {
        String k = switch (id) {
            case "z8_trompetje_poort" -> Questlog.vlag(p, "zone7_klaar") ? "trompetje" : null;
            case "z8_uilke" -> Questlog.vlag(p, "zone7_klaar") && Questlog.klaar(p, Z8Ids.HQ01) ? "uilke" : null;
            case "z8_loof" -> Questlog.vlag(p, "z7_wijsneus_opgevrolijkt") ? "loof" : null;
            case "z8_ruiltje" -> Questlog.vlag(p, "zone6_klaar") ? "ruiltje" : null;
            case "z8_bram" -> Spelers.data(p).extra("z6raid").getBooleanOr("clear", false) && Questlog.vlag(p, Z8Ids.VLAG_KLAAR) ? "bram" : null;
            case "z8_snurkema" -> nl.juiced.guhs.feature.vadsrijk.piep.leven.PpGebied.gevonden(p) ? "snurkema" : null;
            default -> null;
        };
        if (k != null && eenmalig(p, "extra_" + k)) {
            Z8Verhaal.zegt(p, id, "extra." + k);
        }
    }

    /** The letter "goed": 3 days of playing after Brie came round. */
    private static boolean goedDaar(ServerPlayer p) {
        if (!Questlog.vlag(p, Z8Ids.VLAG_BRIE_OM) || Questlog.map(p, BRIEVEN).getBooleanOr("goed", false)) {
            return false;
        }
        CompoundTag d = Spelers.data(p).extra("z8verhaal");
        int nu = p.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME));
        return d.contains("raidTijd") && nu - d.getIntOr("raidTijd", nu) >= DRIE_DAGEN;
    }

    private static void thee(ServerPlayer p, RijkGuh g, int n, boolean nee) {
        List<Praat.Regel> l = new ArrayList<>();
        String Z = Z8Verhaal.Z;
        if (nee) {
            l.add(new Praat.Regel(g, "", Z + "thee.nee"));
        } else if (n == 1) {
            l.add(new Praat.Regel(g, "", Z + "thee.welkom"));
        }
        l.add(new Praat.Regel(g, "", Z + "thee." + n));
        Z8Keuze.vraag(p, l, 1, new Z8Keuze.Keus(Z + "thee." + n + ".fout", x -> thee(x, g, n, true)), new Z8Keuze.Keus(Z + "thee." + n + ".goed", x -> {
            if (n < 3) {
                thee(x, g, n + 1, false);
            } else {
                regels(x, g, "thee.klaar");
                meld(x, "puzzel_das");
            }
        }), new Z8Keuze.Keus(Z + "thee." + n + ".half", x -> thee(x, g, n, true)));
    }

    private static void rijm(ServerPlayer p, @Nullable String fout) {
        String Z = Z8Verhaal.Z;
        List<Praat.Regel> l = new ArrayList<>();
        if (fout != null) {
            l.add(new Praat.Regel(null, "vadsrijk.npc.verteller", Z + "rijm.fout." + fout));
        }
        for (int i = 1; i <= 3; i++) {
            l.add(new Praat.Regel(null, "vadsrijk.npc.verteller", Z + "vondst.z8_dichtregels." + i));
        }
        l.add(new Praat.Regel(null, "vadsrijk.npc.verteller", Z + "rijm.vraag"));
        Z8Keuze.vraag(p, l, 0, new Z8Keuze.Keus(Z + "rijm.acht", x -> {
            Z8Verhaal.zegt(x, "z8_odette", "rijm.goed");
            meld(x, "rijm");
        }), new Z8Keuze.Keus(Z + "rijm.zeven", x -> rijm(x, "zeven")), new Z8Keuze.Keus(Z + "rijm.raam", x -> rijm(x, "raam")));
    }

    /** The bell of the Vijfde Burcht: the hidden chain starts. */
    static void bel(ServerPlayer p) {
        Quest q = Quests.van(MOL1);
        if (q != null && Questlog.status(p, MOL1) == 0 && Questlog.beschikbaar(p, q)) {
            Questlog.neemAan(p, q);
        }
        p.level().playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1f, 1.8f);
        Z8Verhaal.zeg(p, "mol.bel", ChatFormatting.GRAY);
        meld(p, "mol_bel");
    }

    private static void kom(ServerPlayer p, String nr) {
        if (wil(p, "z8:voer_knecht") && eenmalig(p, "kom_" + nr)) {
            Z8Verhaal.zeg(p, "kom", ChatFormatting.GRAY);
            p.level().playSound(null, p.blockPosition(), SoundEvents.GENERIC_DRINK.value(), SoundSource.PLAYERS, 0.8f, 0.9f);
            meld(p, "voer_knecht");
        }
    }

    // ---- areas, greetings -------------------------------------------------------------------------------------------------------------

    static String trompet(ServerPlayer p) {
        return Z8Verhaal.Z + "trompet." + p.getRandom().nextInt(12);
    }

    static void gebied(ServerPlayer p, String gebied) {
        if (!gebied.startsWith("z8_")) {
            return;
        }
        Z8WereldPlekken.Gebied g = null;
        for (Z8WereldPlekken.Gebied x : Z8WereldPlekken.GEBIEDEN) {
            g = x.id().equals(gebied) ? x : g;
        }
        Tips.toon(p, "vadsrijk.npc.tip.z8_level");
        if (g != null && g.stad()) {
            Tips.toon(p, "vadsrijk.npc.tip.z8_veilig");
        }
        if (gebied.equals("z8_driesprong")) {
            Questlog.zetVlag(p, Z8Ids.VLAG_DRIESPRONG, true);
        }
        groet(p, gebied);
    }

    /** At most once per visit and once per 5 minutes: the greeting of an orde that knighted you. */
    private static void groet(ServerPlayer p, String gebied) {
        String vlag = switch (gebied) {
            case "z8_hertenburcht" -> Z8Ids.VLAG_HERT;
            case "z8_zwanenburcht" -> Z8Ids.VLAG_ZWAAN;
            case "z8_berenburcht" -> Z8Ids.VLAG_BEER;
            case "z8_dassenburcht" -> Z8Ids.VLAG_ONTHULD;
            case "z8_toernooiveld" -> Z8Ids.VLAG_KLAAR;
            default -> null;
        };
        long nu = p.level().getGameTime();
        if (vlag == null || !Questlog.vlag(p, vlag) || gebied.equals(IN_GEBIED.put(p.getUUID(), gebied)) || nu - GROET.getOrDefault(p.getUUID(), -99999L) < 6000) {
            return;
        }
        GROET.put(p.getUUID(), nu);
        if (Questlog.vlag(p, Z8Ids.VLAG_KLAAR)) {
            Z8Verhaal.geluid(p, SoundEvents.NOTE_BLOCK_BIT.value(), 0.8f, 0.6f);   // (a trumpet at every gate)
        }
        switch (gebied) {
            case "z8_hertenburcht" -> Z8Verhaal.zeg(p, Questlog.vlag(p, Z8Ids.VLAG_KLAAR) ? "groet.hert" : "groet.hert.zacht", ChatFormatting.GREEN);
            case "z8_zwanenburcht" -> Z8Verhaal.zeg(p, "groet.zwaan", ChatFormatting.AQUA);
            case "z8_berenburcht" -> Z8Verhaal.zeg(p, "groet.beer", ChatFormatting.RED);
            case "z8_dassenburcht" -> Z8Verhaal.zeg(p, "na.groet.das", ChatFormatting.GRAY);
            default -> Z8Verhaal.zeg(p, "groet.veld", ChatFormatting.GOLD, Component.translatable(trompet(p)));
        }
    }

    /** On the mainland's ground east of the sea (zones 6-8 and no-man's-land; not Hoogvads in the sky, not zone 5's tiles)? */
    private static boolean vasteland(double x, double y, double z) {
        return x >= 3200 && z < 400 && y < 250
                && nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones.zoneVan(x, y, z) != nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones.Zone.Z5;
    }

    /** Between the Ridderrijk and the rest of the mainland you walk, both ways (never an airship): also asked by zone 6's and 7's routes. */
    public static boolean teVoet(ServerPlayer p, BlockPos d) {
        return nl.juiced.guhs.feature.vadsrijk.zone9.verhaal.Z9Haken.teVoet(p, d)   // z9-verhaal: the book too
                || (Z8VerhaalPlekken.hier(p.getX(), p.getY(), p.getZ()) || Z8VerhaalPlekken.hier(d.getX() + 0.5, d.getY(), d.getZ() + 0.5))
                && vasteland(p.getX(), p.getY(), p.getZ()) && vasteland(d.getX(), d.getY(), d.getZ());
    }

    /** The tracker: a zone-8 target while you are not on the mainland: first zone 6's airship (from there you walk the Saffraanweg). */
    static QuestStap route(ServerPlayer p, QuestStap s) {
        BlockPos d = s.doel();
        if (d == null || !QuestStap.inRijk(p) || !Z8VerhaalPlekken.hier(d.getX() + 0.5, d.getY(), d.getZ() + 0.5)
                || Z8VerhaalPlekken.hier(p.getX(), p.getY(), p.getZ()) || teVoet(p, d)) {
            return s;   // (on the mainland: walk there)
        }
        BlockPos luchthaven = nl.juiced.guhs.feature.vadsrijk.zone6.verhaal.Z6VerhaalPlekken.AANKOMST;
        return new QuestStap(s.quest(), s.hoofd(), s.titel(), s.wat(), Component.translatable(QuestStap.PLEK + "poi.z6_luchthaven"), luchthaven, s.extra());
    }

    // ---- the ticker --------------------------------------------------------------------------------------------------------------------

    static void tick(MinecraftServer server) {
        long t = server.getTickCount();
        if (t % 10 != 6) {
            return;
        }
        ServerLevel sl = Vadsrijk.level(server);
        if (sl == null) {
            return;
        }
        for (ServerPlayer p : sl.players()) {
            if (p.isSpectator()) {
                continue;
            }
            if (t % 100 == 6) {
                langzaam(p);
            }
            if (!Z8VerhaalPlekken.hier(p.getX(), p.getY(), p.getZ()) || RijkScenes.bezig(p) || Z8Verhaal.bezig(p)) {
                continue;
            }
            Z8WereldPlekken.Gebied g = Z8WereldPlekken.gebied(p.getX(), p.getZ());
            if (g == null || !g.stad()) {
                IN_GEBIED.remove(p.getUUID());
            }
            aankomst(p);
            stap(p, sl);
            Z8Posten.tik(p, sl);
        }
    }

    /** Every 5 s: the raid was cleared (the raid slice's own data, by string) but its flag never came. */
    static void langzaam(ServerPlayer p) {
        if (Spelers.data(p).extra("z8raid").getBooleanOr("clear", false) && !Questlog.vlag(p, Z8Ids.VLAG_BRIE_OM)) {
            Questlog.zetVlag(p, Z8Ids.VLAG_BRIE_OM, true);
        }
        if (Questlog.vlag(p, Z8Ids.VLAG_BRIE_OM)) {
            CompoundTag d = Spelers.data(p).extra("z8verhaal");
            if (!d.contains("raidTijd")) {
                d.putInt("raidTijd", p.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)));
                GuhAdvancements.grant(p, "vr_z8_brie");
                Spelers.opgeslagen(p);
            }
        }
    }

    private static void aankomst(ServerPlayer p) {
        if (Z8VerhaalPlekken.zone8(p.getX(), p.getY(), p.getZ()) && Questlog.status(p, Z8Ids.HQ01) == 0 && !Praat.bezig(p) && eenmalig(p, "aankomst")) {
            Z8Verhaal.zeg(p, p.getZ() > 40 ? "aankomst.tunnel" : "aankomst.heide", ChatFormatting.GOLD);   // (the tunnel comes up in the south)
        }
    }

    /** One check of everything zone 8's story does for this player (also called by the tests and the quest robot). */
    static void stap(ServerPlayer p, ServerLevel sl) {
        plekken(p, sl);
        verhaal(p, sl);
        geheimen(p, sl);
    }

    /** GEBIED "poi:z8_*": in story order (any order for {@link #LOS}), with their own radius, plus what happens there. */
    static void plekken(ServerPlayer p, ServerLevel sl) {
        for (Quest q : Questlog.actieve(p)) {
            for (int i = 0; i < q.doelen().size(); i++) {
                Quest.Doel d = q.doelen().get(i);
                if (Questlog.doelKlaar(p, q, i)) {
                    continue;
                }
                if (d.type() == Quest.Doel.Type.GEBIED && d.doel().startsWith("poi:z8_")) {
                    String poi = d.doel().substring(4);
                    BlockPos b = Z8VerhaalPlekken.poi(poi);
                    if (b != null && NpcHaken.bij(p, b, Z8VerhaalPlekken.straal(poi), Z8VerhaalPlekken.hoogte(poi))) {
                        Questlog.tel(p, d.type(), x -> x == d, 1);
                        bijPlek(p, sl, poi, b);
                    }
                }
                if (!LOS.contains(q.id())) {
                    break;
                }
            }
        }
    }

    private static void bijPlek(ServerPlayer p, ServerLevel sl, String poi, BlockPos b) {
        switch (poi) {
            case "z8_tak_1", "z8_tak_2", "z8_tak_3" -> {
                Z8Verhaal.zeg(p, "valk.tak", ChatFormatting.YELLOW);
                Z8Verhaal.deeltjes(p, sl, ParticleTypes.CLOUD, Vec3.atCenterOf(b).add(0, 1.5, 0), 8, 0.4, 0.02);
            }
            case "z8_valkenklif" -> Z8Verhaal.zeg(p, "valk.klif", ChatFormatting.YELLOW);
            case "z8_jachtbos_mand" -> Z8Verhaal.zeg(p, "mand", ChatFormatting.GREEN);
            case "z8_das_poort" -> Z8Verhaal.zeg(p, "taart", ChatFormatting.GRAY);
            case "z8_riviermond" -> Z8Verhaal.zeg(p, "riviermond", ChatFormatting.AQUA);
            case "z8_mol_zaal" -> Z8Verhaal.molGevonden(p);
            case "z8_lange_baan_eind", "z8_vliegbaan_1", "z8_vliegbaan_2", "z8_vliegbaan_3" -> Z8Verhaal.zeg(p, "vlieg", ChatFormatting.GREEN);
            default -> {
            }
        }
    }

    private static boolean bij(ServerPlayer p, String poi, double straal, double hoogte) {
        BlockPos b = Z8VerhaalPlekken.poi(poi);
        return b != null && NpcHaken.bij(p, b, straal, hoogte);
    }

    /** Story moments at spots, and the stand-ins for absent slices. */
    static void verhaal(ServerPlayer p, ServerLevel sl) {
        if (Praat.bezig(p) && Z8Keuze.open(p)) {
            return;
        }
        if (!Questlog.vlag(p, Z8Ids.VLAG_DRIESPRONG) && NpcHaken.bij(p, Z8WereldPlekken.DRIESPRONG, 24, 16)) {
            Questlog.zetVlag(p, Z8Ids.VLAG_DRIESPRONG, true);
        }
        // --- the main line
        if (wachtOp(p, "z8:vadskeuring") && bij(p, "z8_weegschaal", 3, 4)) {
            meld(p, "vadskeuring");
            Z8Verhaal.speel(p, "poort");
            return;
        }
        if (wachtOp(p, "z8:vier_tenten") && bij(p, "z8_taart_midden", 40, 24) && probeer(p, "vier_tenten", 900)) {
            Z8Verhaal.speel(p, "vier_tenten");
            return;
        }
        if (wil(p, "z8:burcht_schuift") && bij(p, "z8_tolbrug", 8, 8) && probeer(p, "burcht_schuift", 900)) {
            Z8Verhaal.speel(p, "burcht_schuift");
            return;
        }
        if (wachtOp(p, "z8:kerker_klaar") && !Z8Verhaal.heeft(Z8Ids.ACTIE_KERKER) && bij(p, "z8_kroonruine", 8, 8)) {
            Z8Verhaal.zeg(p, "kerker.binnen", ChatFormatting.GRAY);
            Z8Verhaal.zeg(p, "kerker.fallback", ChatFormatting.GOLD);
            meld(p, "kerker_klaar");
        }
        if (wachtOp(p, "z8:tafel") && (bij(p, "z8_ronde_tafel", 14, 8) || !Z8Verhaal.heeft(Z8Ids.ACTIE_KERKER) && bij(p, "z8_kroonruine", 8, 8))
                && probeer(p, "tafel", 900)) {
            Z8Verhaal.speel(p, "tafel");
            return;
        }
        stilleBoom(p);
        if (wil(p, "z8:kettingbrug") && bij(p, "z8_kettingbrug", 7, 6)) {
            Z8Verhaal.zeg(p, "kettingbrug", ChatFormatting.GOLD);
            meld(p, "kettingbrug");
        }
        if (wachtOp(p, "z8:rijm") && bij(p, "z8_schrijftafel", 4, 4) && !Praat.bezig(p) && probeer(p, "rijm", 60)) {
            rijm(p, null);
            return;
        }
        // --- the sword
        if (wachtOp(p, "z8:zwaard_trek") && bij(p, "z8_zwaard_trek", 5, 5)) {
            Z8Verhaal.zeg(p, "zwaard.trek", ChatFormatting.YELLOW);
            p.level().playSound(null, p.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.3f, 1.6f);
            meld(p, "zwaard_trek");
        }
        if (wachtOp(p, "z8:brood_proef") && bij(p, "z8_brood_proef", 5, 5)) {
            Z8Verhaal.zeg(p, "zwaard.proef", ChatFormatting.YELLOW);
            p.level().playSound(null, p.blockPosition(), SoundEvents.GENERIC_EAT.value(), SoundSource.PLAYERS, 0.8f, 0.7f);
            meld(p, "brood_proef");
        }
        if (wachtOp(p, "z8:thee_schenk") && bij(p, "z8_thee_schenk", 5, 5)) {
            Z8Verhaal.zeg(p, "zwaard.thee", ChatFormatting.YELLOW);
            p.level().playSound(null, p.blockPosition(), SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 1f, 0.7f);
            meld(p, "thee_schenk");
        }
        if (wachtOp(p, "z8:zwaard_los") && bij(p, "z8_zwaard_trek", 5, 5)) {
            meld(p, "zwaard_los");
            Z8Verhaal.speel(p, "broodmes");
            return;
        }
        // --- the rest
        for (int i = 1; i <= 3; i++) {
            if (wil(p, "z8:voer_knecht") && bij(p, "z8_kom_" + i, 4, 4)) {
                kom(p, "" + i);
            }
            if (wil(p, "z8:modder") && bij(p, "z8_modder_" + i, 4, 4) && eenmalig(p, "modder_" + i)) {
                int n = 0;
                for (int j = 1; j <= 3; j++) {
                    n += gehad(p, "modder_" + j) ? 1 : 0;
                }
                Z8Verhaal.zeg(p, "modder." + n, ChatFormatting.GOLD);
                p.level().playSound(null, p.blockPosition(), SoundEvents.MUD_FALL, SoundSource.PLAYERS, 1f, 1f);
                meld(p, "modder");
            }
            if (wil(p, "z8:mol_stamp") && !gehad(p, "stamp_" + i) && bij(p, "z8_mol_stamp_" + i, 5, 6) && probeer(p, "stamp_hint_" + i, 200)) {
                p.sendOverlayMessage(Component.translatable(Z8Verhaal.Z + "mol.stamp.hint").withStyle(ChatFormatting.LIGHT_PURPLE));
            }
        }
        if (Questlog.status(p, MOL1) == 0 && bij(p, "z8_mol_deur", 4, 4) && !Praat.bezig(p) && probeer(p, "bel", 400)) {
            Z8Keuze.vraag(p, List.of(new Praat.Regel(null, "vadsrijk.npc.verteller", Z8Verhaal.Z + "mol.touwtje")), 0,
                    new Z8Keuze.Keus(Z8Verhaal.Z + "mol.bel.ja", Z8Haken::bel), new Z8Keuze.Keus(Z8Verhaal.Z + "mol.bel.nee", x -> {
                    }));
            return;
        }
        if (wachtOp(p, "z8:mol_bel") && bij(p, "z8_mol_deur", 4, 4)) {   // (the quest came another way: the string is still there)
            bel(p);
        }
        if (wachtOp(p, "z8:mol_boven") && bij(p, "z8_mol_boven", 16, 12) && probeer(p, "mol_boven", 900)) {
            Z8Verhaal.speel(p, "mol_boven");
            return;
        }
        if (wachtOp(p, "z8:zwaan_groet") && bij(p, "z8_steiger", 8, 6)) {
            if (p.isShiftKeyDown()) {
                Z8Verhaal.zeg(p, "groet", ChatFormatting.AQUA);
                Z8Verhaal.doe(p, Z8Ids.ACTIE_RIJDIER + ":reuzenzwaan");
                meld(p, "zwaan_groet");
            } else if (probeer(p, "groet_hint", 120)) {
                p.sendOverlayMessage(Component.translatable(Z8Verhaal.Z + "groet.hint").withStyle(ChatFormatting.AQUA));
            }
        }
        // a second round of the ballet, on your own swan or sailing along: the guh-zwaan (VERHAAL 7)
        if (p.isPassenger() && Questlog.klaar(p, "z8_rq_reuzenzwaan") && !gehad(p, "ballet2") && bij(p, "z8_tuin_4", 22, 14) && Z8Verhaal.heeft(Z8Ids.ACTIE_RIJDIER)
                && eenmalig(p, "ballet2")) {
            Z8Verhaal.doe(p, Z8Ids.ACTIE_RIJDIER + ":reuzenzwaan_b");
        }
        // --- stand-ins for beweging (puzzles, pulleys) and bazen (field bosses)
        if (!Z8Verhaal.heeft(Z8Ids.ACTIE_BAAN)) {
            for (Map.Entry<String, String> e : PUZZEL.entrySet()) {
                if (wachtOp(p, "z8:" + e.getKey()) && bij(p, e.getValue(), 8, 8)) {
                    Z8Verhaal.zeg(p, "puzzel.fallback", ChatFormatting.GRAY);
                    meld(p, e.getKey());
                }
            }
            for (int i = 1; i <= 3; i++) {
                if (wil(p, "z8:katrol") && bij(p, "z8_katrol_" + i, 5, 5) && eenmalig(p, "katrol_" + i)) {
                    Z8Verhaal.zeg(p, "katrol", ChatFormatting.YELLOW);
                    meld(p, "katrol");
                }
            }
        }
        for (Map.Entry<String, String> e : BAAS_MELD.entrySet()) {
            if (wachtOp(p, "z8:" + e.getKey()) && !BuiltInRegistries.ENTITY_TYPE.containsKey(Identifier.parse(e.getValue()))
                    && bij(p, e.getKey().equals("reus") ? "z8_reus" : "z8_draak", 14, 14)) {
                meld(p, e.getKey());
            }
        }
        // --- the lookouts (kern panorama + the book)
        for (String id : Z8VerhaalPlekken.UITKIJK_IDS) {
            BlockPos b = Z8VerhaalPlekken.poi(id);
            if (b != null && NpcHaken.bij(p, b, 5, 5) && Spelers.data(p).gezien.add("vr_w_uitkijk_" + id)) {
                Uitkijken.panorama(p, new WereldPlekken.Uitkijk(id, b));
                if (Z8VerhaalPlekken.UITKIJK_IDS.stream().allMatch(u -> Spelers.data(p).gezien.contains("vr_w_uitkijk_" + u))) {
                    GuhAdvancements.grant(p, "vr_z8_uitkijken_alle");
                }
                return;
            }
        }
    }

    /** The Stille Boom: ten seconds without moving (every 10 ticks: 20 times). */
    private static void stilleBoom(ServerPlayer p) {
        int[] t = teller(p);
        if (!wil(p, "z8:stille_boom") || !bij(p, "z8_stilleboom", 4, 4)) {
            t[0] = 0;
            return;
        }
        Vec3 was = STIL.put(p.getUUID(), p.position());
        if (was != null && was.distanceToSqr(p.position()) > 0.01) {
            if (t[0] > 4) {
                p.sendOverlayMessage(Component.translatable(Z8Verhaal.Z + "stil.praat").withStyle(ChatFormatting.GREEN));
            }
            t[0] = 0;
            return;
        }
        t[0]++;
        if (t[0] >= 20) {
            t[0] = 0;
            Z8Verhaal.zeg(p, "stil", ChatFormatting.GREEN);
            meld(p, "stille_boom");
        } else if (t[0] % 2 == 0) {
            p.sendOverlayMessage(Component.translatable(Z8Verhaal.Z + "stil.tel", 10 - t[0] / 2).withStyle(ChatFormatting.GREEN));
        }
    }

    /** (chat at the Stille Boom) Saying something is not "ten counts of nothing". */
    static void gepraat(ServerPlayer p) {
        if (teller(p)[0] > 0 && wil(p, "z8:stille_boom")) {
            teller(p)[0] = 0;
            p.sendOverlayMessage(Component.translatable(Z8Verhaal.Z + "stil.praat").withStyle(ChatFormatting.GREEN));
        }
    }

    /** A jump (LivingJumpEvent): stamping for Ridder Rechtdoor. */
    static void gesprongen(ServerPlayer p) {
        if (!wil(p, "z8:mol_stamp")) {
            return;
        }
        for (int i = 1; i <= 3; i++) {
            if (bij(p, "z8_mol_stamp_" + i, 5, 6) && eenmalig(p, "stamp_" + i)) {
                Z8Verhaal.zeg(p, "mol.stamp." + i, ChatFormatting.LIGHT_PURPLE);
                p.level().playSound(null, p.blockPosition(), SoundEvents.GRASS_BREAK, SoundSource.PLAYERS, 1f, 0.5f);
                meld(p, "mol_stamp");
            }
        }
    }

    // ---- secrets + finds -----------------------------------------------------------------------------------------------------------------

    static void geheimen(ServerPlayer p, ServerLevel sl) {
        zoek(p, sl, Z8VerhaalPlekken.KNUFFEL, KNUFFELS, ParticleTypes.HEART);
        zoek(p, sl, Z8VerhaalPlekken.SCHAT, SCHATTEN, ParticleTypes.WAX_ON);
        for (Map.Entry<String, BlockPos> e : Z8VerhaalPlekken.BRIEF.entrySet()) {
            if (Z8Verhaal.briefOpen(p, e.getKey()) && !Questlog.map(p, BRIEVEN).getBooleanOr(e.getKey(), false)) {
                glinster(p, sl, e.getValue(), new DustParticleOptions(0x8A8A9A, 1.2f));
                if (!Praat.bezig(p) && NpcHaken.bij(p, e.getValue(), 3, Z8VerhaalPlekken.VIND_HOOGTE)) {
                    Z8Verhaal.brief(p, e.getKey());
                    Questlog.kijkLive(p);
                    return;
                }
            }
        }
        for (Map.Entry<String, Map<String, BlockPos>> e : Z8VerhaalPlekken.VONDST.entrySet()) {
            String quest = Z8VerhaalPlekken.VONDST_QUEST.get(e.getKey());
            if (quest != null && actief(p, quest)) {
                if (e.getKey().equals("z8_haver") && Questlog.map(p, "z8_haver").size() >= e.getValue().size() && wil(p, "guhs:vr_z8_npc_haver")) {
                    Questlog.data(p).remove("z8_haver");   // (lost on the way: it grows back)
                }
                zoek(p, sl, e.getValue(), e.getKey(), kleur(e.getKey()));
            }
        }
    }

    private static ParticleOptions kleur(String soort) {
        return switch (soort) {
            case "z8_eikelknabbel" -> ParticleTypes.HAPPY_VILLAGER;
            case "z8_theebloem" -> new DustParticleOptions(0xFFE060, 1.2f);
            case "z8_haver" -> new DustParticleOptions(0xFFC840, 1.2f);
            case "z8_molvlag" -> new DustParticleOptions(0xFF3030, 0.6f);
            case "z8_onderdelen" -> new DustParticleOptions(0xC0C8D0, 1.2f);
            case "z8_gasten" -> ParticleTypes.FLAME;
            case "z8_schaapjes", "z8_dichtregels", "z8_zwanenveer", "z8_das_raar" -> new DustParticleOptions(0xFFFFFF, 1.2f);
            default -> ParticleTypes.END_ROD;
        };
    }

    private static void glinster(ServerPlayer p, ServerLevel sl, BlockPos b, ParticleOptions soort) {
        double dx = p.getX() - (b.getX() + 0.5), dz = p.getZ() - (b.getZ() + 0.5);
        if (dx * dx + dz * dz < 14 * 14 && Math.abs(p.getY() - b.getY()) < 12) {
            sl.sendParticles(p, soort, false, false, b.getX() + 0.5, b.getY() + 0.8, b.getZ() + 0.5, 2, 0.25, 0.3, 0.25, 0.01);
        }
    }

    private static void zoek(ServerPlayer p, ServerLevel sl, Map<String, BlockPos> plekken, String soort, ParticleOptions glinster) {
        CompoundTag gevonden = Questlog.map(p, soort);
        for (Map.Entry<String, BlockPos> e : plekken.entrySet()) {
            if (gevonden.getBooleanOr(e.getKey(), false)) {
                continue;
            }
            glinster(p, sl, e.getValue(), glinster);
            boolean water = soort.equals("z8_dichtregels");   // (on the swans' route: you sail past)
            if (NpcHaken.bij(p, e.getValue(), water ? 9 : Z8VerhaalPlekken.VIND_STRAAL, water ? 8 : Z8VerhaalPlekken.VIND_HOOGTE)) {
                vind(p, sl, soort, e.getKey(), e.getValue());
            }
        }
    }

    public static void vind(ServerPlayer p, ServerLevel sl, String soort, String id, BlockPos b) {
        CompoundTag gevonden = Questlog.map(p, soort);
        if (gevonden.getBooleanOr(id, false)) {
            return;
        }
        gevonden.putBoolean(id, true);
        int n = gevonden.size();
        Vec3 c = Vec3.atCenterOf(b);
        String Z = Z8Verhaal.Z;
        switch (soort) {
            case KNUFFELS -> {
                sl.sendParticles(p, ParticleTypes.HEART, false, false, c.x, c.y + 0.8, c.z, 8, 0.4, 0.4, 0.4, 0.05);
                p.level().playSound(null, b, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 1.5f);
                p.sendSystemMessage(Component.translatable(Z + "knuffel.gevonden", Component.translatable(Z + "knuffel." + id), n, Z8VerhaalPlekken.KNUFFEL.size())
                        .withStyle(ChatFormatting.LIGHT_PURPLE));
                if (n >= Z8VerhaalPlekken.KNUFFEL.size()) {
                    GuhAdvancements.grant(p, "vr_z8_knuffels_alle");
                }
            }
            case SCHATTEN -> {
                p.level().playSound(null, b, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1f, 1.3f);
                RijkScenes.titel(p, Component.translatable(Z + "schat.titel").withStyle(ChatFormatting.GOLD), Component.translatable(Z + "schat." + id), 60, 0xFFD24A);
                BasisType bt = stukVoor(p);
                List<ItemStack> buit = bt == null ? List.of() : List.of(Rollen.stack(Rollen.rol(bt, Math.max(1, Spelers.level(p)),
                        id.equals("vuurtoren") ? Zeldzaamheid.EPISCH : Zeldzaamheid.ZELDZAAM, p.getRandom())));
                LootBundel.laatVallen(p, c.add(0, 0.8, 0), new LootTabel.Resultaat(buit, 26000), 2);
                GuhAdvancements.grant(p, "vr_z8_schat_" + id);
            }
            default -> {   // a find of a quest
                Z8Verhaal.deeltjes(p, sl, kleur(soort), c.add(0, 0.8, 0), 14, 0.4, 0.05);
                p.level().playSound(null, b, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 1.6f);
                if (soort.equals("z8_haver")) {
                    Questlog.geef(p, new ItemStack(Z8VerhaalRegistry.item("haver")));
                }
                Map<String, BlockPos> m = Z8VerhaalPlekken.VONDST.get(soort);
                p.sendSystemMessage(Component.translatable(Z + "vondst." + soort, n, m == null ? n : m.size()).withStyle(ChatFormatting.LIGHT_PURPLE));
                String nr = id.substring(id.lastIndexOf('_') + 1), key = Z + "vondst." + soort + "." + nr;
                if (Language.getInstance().has(key)) {
                    Praat.scene(p, Z8Verhaal.SLEUTEL, List.of(new Praat.Regel(null, Z + "vondst.naam", key)));
                }
            }
        }
        Questlog.tel(p, Quest.Doel.Type.GEHEIM, d -> d.doel().equals("teller:" + soort), 1);
        Questlog.kijkLive(p);
    }

    /** A random piece the player can use: zone 8's pool, until it is there zone 7's. */
    @Nullable
    static BasisType stukVoor(ServerPlayer p) {
        BasisType bt = ZonePools.stuk(8, Spelers.data(p).klasse, p.getRandom());
        return bt != null ? bt : ZonePools.stuk(7, Spelers.data(p).klasse, p.getRandom());
    }

    /** (dev/tests) */
    static void vergeet(ServerPlayer p) {
        for (String m : new String[] {KNUFFELS, SCHATTEN, GEGEVEN, BRIEVEN}) {
            Questlog.data(p).remove(m);
        }
        for (String m : Z8VerhaalPlekken.VONDST.keySet()) {
            Questlog.data(p).remove(m);
        }
        for (String id : Z8VerhaalPlekken.UITKIJK_IDS) {
            Spelers.data(p).gezien.remove("vr_w_uitkijk_" + id);
        }
        Spelers.data(p).extra.remove("z8verhaal");
        vergeetBij(p);
        Z8Keuze.vergeet(p);
    }

    /** (tests, logging out) Forget the timers. */
    static void vergeetBij(ServerPlayer p) {
        UUID id = p.getUUID();
        GEPROBEERD.remove(id);
        TELLER.remove(id);
        STIL.remove(id);
        GROET.remove(id);
        IN_GEBIED.remove(id);
    }
}
