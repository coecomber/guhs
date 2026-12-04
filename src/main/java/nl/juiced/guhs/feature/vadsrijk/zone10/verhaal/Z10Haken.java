package nl.juiced.guhs.feature.vadsrijk.zone10.verhaal;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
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
import nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten;
import nl.juiced.guhs.feature.vadsrijk.wereld.Uitkijken;
import nl.juiced.guhs.feature.vadsrijk.wereld.WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;
import nl.juiced.guhs.feature.vadsrijk.zone7.raid.Keizersringen;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;
import nl.juiced.guhs.feature.verhaal.Praat;
import nl.juiced.guhs.quest.GuhAdvancements;

/**
 * Zone 10 on top of the shared quest hooks:
 * <ul>
 *   <li>NPC clicks before the normal dialogue (KLIK_VOOR): the password, the soup for Nogsteeds, the socks, the parcel, the gates' riddles;
 *       talk steps in their order; the lines of after the heart, the raid and the end;</li>
 *   <li>the spots, with their own radius, in story order, and what happens there; melds at several spots ({@link #PLEKKEN});</li>
 *   <li>stand-ins when another zone-10 slice is not in the tree (games, field bosses, the Bergeshart fight, the raid): nothing soft-locks;</li>
 *   <li>the nets (state flags after a quest that was pushed through, the raid's three scenes, the fourth ring); the lookouts and secrets.</li>
 * </ul>
 * Finds, steentjes, treasures, letters: {@link Z10Vondsten}. Everything is per player; nothing in the world opens or closes. Memory in
 * {@code extra("npc")}: maps zone10_brieven, zone10_schatten, zone10_geheim, zone10_gegeven (one-off moments), the find kinds.
 */
public final class Z10Haken {
    public static final String SCHATTEN = "zone10_schatten", GEGEVEN = "zone10_gegeven", BRIEVEN = "zone10_brieven", GEHEIM = "zone10_geheim";
    /** The six who get socks (on4). */
    static final List<String> SOKKEN = List.of("zone10_duister", "zone10_bikkel", "zone10_hamerteen", "zone10_zoemtoon", "zone10_stoffer", "zone10_nogsteeds");
    /** quest -> meld -> the spots of a meld done at several places, one count each (the same spot twice = twice there). */
    static final Map<String, Map<String, List<String>>> PLEKKEN = new LinkedHashMap<>();
    /** The melds of the slice spelen -> where you would play it (and its stand-in when spelen is not in the tree). */
    static final Map<String, String> SPEL_PLEK = Map.of("lorrierace", "zone10_lorrietoren", "echospel", "zone10_koningsvoet_1", "kristalstemmen", "zone10_kristal_1",
            "koekjespers", "zone10_koekjespers");
    /** The field bosses (slice bazen) -> their arena spot (a stand-in when the entity type is not in the tree). */
    static final Map<String, String> BAZEN = Map.of("boorworm", "zone10_put", "kristalreus", "zone10_reuzenbed");
    /** With the game there: so many checks (of 10 ticks) near its place with that step open and a resident helps (3 minutes). */
    static final int HULP = 360;

    static {
        plek("zone10_hq01_onderdak", "dekens", "zone10_bed_1", "zone10_bed_2", "zone10_bed_3");
        plek("zone10_hq03_nepkristal", "wissel", "zone10_kar_1", "zone10_kar_2", "zone10_kar_3");
        plek("zone10_hq05_wiewil", "sokkel", "zone10_koningsvoet_1", "zone10_koningsvoet_2", "zone10_koningsvoet_3", "zone10_koningsvoet_4", "zone10_koningsvoet_5",
                "zone10_koningsvoet_6");
        plek("zone10_hq06_bergeshart", "boor", "zone10_boortoren_1", "zone10_boortoren_2", "zone10_boortoren_3");
        plek("zone10_gl2_zwammen", "sporenpotje", "zone10_sporenpot_1", "zone10_sporenpot_2", "zone10_sporenpot_3", "zone10_sporenpot_4");
        plek("zone10_gl3_scharrel", "kiezels", "zone10_kiezel_1", "zone10_kiezel_2", "zone10_kiezel_3");
        plek("zone10_di3_mozzarel", "lunch", "zone10_lunch_1", "zone10_lunch_2", "zone10_lunch_3");
        plek("zone10_di6_spaarschacht", "kisten", "zone10_kist_1", "zone10_kist_2", "zone10_kist_3", "zone10_kist_4");
        plek("zone10_rq_rotsbok", "bok", "zone10_bok_1", "zone10_bok_2", "zone10_bok_3", "zone10_bok_4");
        plek("zone10_rq_mijnlorre", "smeer", "zone10_knarretje", "zone10_knarretje", "zone10_knarretje", "zone10_knarretje");
        plek("zone10_gs1_kattenluik", "smeer", "zone10_kattenluik");
        plek("zone10_gp2_koekjespers", "koekjes", "zone10_vluchthoek", "zone10_vluchthoek", "zone10_vluchthoek");
    }

    private static final Map<UUID, Map<String, Long>> GEPROBEERD = new HashMap<>();
    private static final Map<UUID, Map<String, Integer>> NET = new HashMap<>();
    private static final Set<UUID> BEGROET = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private Z10Haken() {
    }

    private static void plek(String quest, String meld, String... pois) {
        PLEKKEN.computeIfAbsent(quest, k -> new LinkedHashMap<>()).put(meld, List.of(pois));
    }

    static void registreer() {
        Haken.GEBIED_BETREDEN.add(Z10Haken::gebied);
        QuestMotor.KLIK_VOOR.add(0, (p, g) -> {   // (first: the earlier zones' people say their one line about the mountain)
            eerder(p, g.npcId());
            return false;
        });
        QuestMotor.KLIK_VOOR.add(Z10Haken::klikVoor);
        QuestRobot.PLEK_HAKEN.add((p, sl) -> {   // the quest robot / Questlopen: the spot triggers
            if (Z10VerhaalPlekken.zone10(p.getX(), p.getY(), p.getZ())) {
                vergeetBij(p);
                robot(p);
                stap(p, sl);
            }
        });
        QuestRobot.SPOEL.add(Z10Verhaal::spoel);
        QuestRobot.LOS_OP.add(Z10Keuze::losOp);
        NpcApi.MELD.add(Z10Haken::gemeld);
        for (Map<String, List<String>> m : PLEKKEN.values()) {
            for (String meld : m.keySet()) {
                if (!Z10Vindbaar.KLIK_MELD.contains(meld)) {   // (those are objects you click: Z10Vindbaar registers them)
                    Vondsten.doelwit(Z10Ids.MELD + ":" + meld, p -> nogTeDoen(p, meld));
                }
            }
        }
    }

    // ---- quest helpers --------------------------------------------------------------------------------------------------------------

    /** Does an active quest wait for this objective NOW, i.e. is every earlier objective of it done? */
    static boolean wachtOp(ServerPlayer p, String doel) {
        return wachtend(p, doel) != null;
    }

    /** The active quest that waits for this objective now (null: none). */
    @Nullable
    static Quest wachtend(ServerPlayer p, String doel) {
        for (Quest q : Questlog.actieve(p)) {
            for (int i = 0; i < q.doelen().size(); i++) {
                if (!Questlog.doelKlaar(p, q, i)) {
                    if (q.doelen().get(i).doel().equals(doel)) {
                        return q;
                    }
                    break;
                }
            }
        }
        return null;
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
        NpcApi.meld(p, Z10Ids.MELD, wat);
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
        BlockPos b = Z10VerhaalPlekken.poi(poi);
        return b != null && NpcHaken.bij(p, b, straal, Math.max(4, Z10VerhaalPlekken.hoogte(poi)));
    }

    // ---- what other slices report -----------------------------------------------------------------------------------------------------

    static void gemeld(ServerPlayer p, String soort, String waarde) {
        if (soort.equals(Z10Ids.MELD_SPEL)) {
            spel(p).putBoolean(waarde, true);
            Spelers.opgeslagen(p);
            return;
        }
        if (!soort.equals(Z10Ids.MELD)) {
            return;
        }
        switch (waarde) {
            case "raid_klaar" -> raidKlaar(p);
            case "kerker_klaar" -> Z10Verhaal.vlag(p, Z10Ids.VLAG_KERKER_KLAAR, null);
            // (the state flags follow their meld, whoever sent it: the moment itself, a test, the quest robot, a dev command)
            case "puin" -> Z10Verhaal.vlag(p, Z10Ids.VLAG_PUIN, null);
            case "hiel" -> {
                Z10Verhaal.vlag(p, Z10Ids.VLAG_HIEL, null);
                Z10Verhaal.vlag(p, Z10Ids.VLAG_RIJK, null);
            }
            case "hartslag" -> Z10Verhaal.vlag(p, Z10Ids.VLAG_HART, null);
            case "ringsloten" -> Z10Verhaal.vlag(p, Z10Ids.VLAG_LUIK, null);
            case "kerker_open" -> Z10Verhaal.vlag(p, Z10Ids.VLAG_SCHACHT_NUL, null);
            case "hart_klaar" -> {
                if (wachtOp(p, Z10Ids.MELD + ":hartslag")) {
                    Z10Verhaal.speel(p, "hartslag");   // (the whole mountain comes)
                }
            }
            default -> {
            }
        }
    }

    /** What you played ("lorrierace:ster" -> true): the Verkenningsboek. */
    static CompoundTag spel(ServerPlayer p) {
        CompoundTag d = Spelers.data(p).extra("zone10verhaal");
        if (!(d.get("spel") instanceof CompoundTag t)) {
            CompoundTag n = new CompoundTag();
            d.put("spel", n);
            return n;
        }
        return t;
    }

    /** The first clear of De Grote Pers (the raid's meld, or its flag; also the stand-in): the flag, the title, the three scenes. */
    static void raidKlaar(ServerPlayer p) {
        Z10Verhaal.vlag(p, Z10Ids.VLAG_DUIM_OM, null);
        if (eenmalig(p, "raid_scenes")) {
            GuhAdvancements.grant(p, "vr_zone10_duim_om");
            Z10Verhaal.titel(p, "vr_duimbreed");
            Z10Verhaal.speel(p, "ring");
            Z10Verhaal.speel(p, "brief_zit");
            Z10Verhaal.speel(p, "eerste_ding");
        }
    }

    // ---- NPC clicks -------------------------------------------------------------------------------------------------------------------

    static void regels(ServerPlayer p, @Nullable RijkGuh g, String... keys) {
        List<Praat.Regel> l = new ArrayList<>();
        for (String k : keys) {
            l.add(new Praat.Regel(g, "", Z10Verhaal.Z + k));
        }
        Praat.scene(p, Z10Verhaal.SLEUTEL, l);
    }

    private static Praat.Regel verteller(String key, Object... args) {
        return new Praat.Regel(null, "vadsrijk.npc.verteller", Z10Verhaal.Z + key, args);
    }

    static boolean klikVoor(ServerPlayer p, RijkGuh g) {
        String id = g.npcId();
        if (!id.startsWith("zone10_")) {
            return false;
        }
        if (!Z10Zicht.ziet(p, id)) {
            return true;   // (not there for you)
        }
        if (SOKKEN.contains(id) && wil(p, Z10Ids.MELD + ":sokken") && eenmalig(p, "sok_" + id)) {
            Praat.scene(p, Z10Verhaal.SLEUTEL, List.of(verteller("sokken.zegt", Component.translatable("vadsrijk.npc.naam." + id)),
                    new Praat.Regel(g, "", Z10Verhaal.Z + "sokken." + id)));
            meld(p, "sokken");
            return true;
        }
        switch (id) {
            case "zone10_dichtbij" -> {
                if (wachtOp(p, Z10Ids.MELD + ":wachtwoord")) {
                    Praat.scene(p, Z10Verhaal.SLEUTEL, List.of(new Praat.Regel(null, "vadsrijk.npc.jij", Z10Verhaal.Z + "wachtwoord.jij"),
                            new Praat.Regel(g, "", Z10Verhaal.Z + "wachtwoord")));
                    meld(p, "wachtwoord");
                    return true;
                }
                if (wachtOp(p, Z10Ids.MELD + ":raadsel")) {
                    raadsel(p, g, false);
                    return true;
                }
            }
            case "zone10_nogsteeds" -> {
                if (wachtOp(p, Z10Ids.MELD + ":wachtersoep")) {
                    regels(p, g, "wachtersoep");
                    Z10Verhaal.geluid(p, SoundEvents.GENERIC_DRINK.value(), 0.9f, 0.7f);
                    meld(p, "wachtersoep");
                    return true;
                }
            }
            case "zone10_moos" -> {
                if (wachtOp(p, Z10Ids.MELD + ":pakje")) {
                    regels(p, g, "pakje");
                    meld(p, "pakje");
                    return true;
                }
            }
            case "zone10_kaarsvet" -> {
                if (wachtOp(p, Z10Ids.MELD + ":kaarsvet")) {
                    regels(p, g, "kaarsvet");
                    meld(p, "kaarsvet");
                    return true;
                }
            }
            case "zone10_vlerk" -> {
                if (wachtOp(p, Z10Ids.MELD + ":vleermuissok")) {
                    regels(p, g, "vleermuissok");
                    meld(p, "vleermuissok");
                    return true;
                }
            }
            case "zone10_poortbeeld_1", "zone10_poortbeeld_2", "zone10_poortbeeld_3" -> {
                if (wachtOp(p, Z10Ids.MELD + ":poort")) {
                    poort(p, g, -1);
                    return true;
                }
            }
            case "zone10_fluister" -> {
                if (wachtOp(p, Z10Ids.MELD + ":raid_klaar") && !Z10Verhaal.heeft(Z10Ids.ACTIE_RAID)) {   // (no raid slice in this tree: a stand-in)
                    Z10Verhaal.zeg(p, "raid.stand", ChatFormatting.GRAY);
                    meld(p, "raid_klaar");
                    return true;
                }
            }
            case "zone10_bertrand" -> {
                for (int i = 1; i <= 3; i++) {
                    if (eenmalig(p, "bertrand_" + i)) {
                        Z10Verhaal.zeg(p, "bertrand." + i, ChatFormatting.GRAY);
                        return true;
                    }
                }
            }
            default -> {
            }
        }
        extra(p, id);
        return volgorde(p, g, id) || na(p, g, id);
    }

    /** Dichtbij's three riddles (on5): every answer may be tried; the right one is always soup. */
    private static void raadsel(ServerPlayer p, @Nullable RijkGuh g, boolean fout) {
        String Z = Z10Verhaal.Z;
        int r = Math.min(2, stand(p, Z10Ids.MELD + ":raadsel"));
        int goed = new int[] {0, 1, 2}[r];
        List<Praat.Regel> l = new ArrayList<>();
        String naam = g == null ? "vadsrijk.npc.naam.zone10_dichtbij" : "";
        if (fout) {
            l.add(new Praat.Regel(g, naam, Z + "raadsel.fout"));
        }
        l.add(new Praat.Regel(g, naam, Z + "raadsel." + r));
        Z10Keuze.Keus[] k = new Z10Keuze.Keus[3];
        for (int i = 0; i < 3; i++) {
            boolean ja = i == goed;
            k[i] = new Z10Keuze.Keus(Z + "raadsel." + r + "." + i, x -> {
                if (!ja) {
                    raadsel(x, g, true);
                    return;
                }
                meld(x, "raadsel");
                Z10Verhaal.zegt(x, "zone10_dichtbij", "raadsel.goed");
                if (wachtOp(x, Z10Ids.MELD + ":raadsel")) {
                    raadsel(x, g, false);
                }
            });
        }
        Z10Keuze.vraag(p, l, goed, k);
    }

    /** The three old gates (vr2), in order: the next one not opened yet. */
    private static void poort(ServerPlayer p, @Nullable RijkGuh g, int fout) {
        String Z = Z10Verhaal.Z;
        int r = Math.min(2, stand(p, Z10Ids.MELD + ":poort"));
        int[] goed = {0, 0, 2};
        List<Praat.Regel> l = new ArrayList<>();
        String naam = "vadsrijk.npc.naam.zone10_poortbeeld_" + (r + 1);
        if (fout >= 0) {
            l.add(new Praat.Regel(null, naam, Z + "poort." + fout + ".fout"));
        }
        l.add(new Praat.Regel(null, naam, Z + "poort." + r));
        Z10Keuze.Keus[] k = new Z10Keuze.Keus[3];
        for (int i = 0; i < 3; i++) {
            boolean ja = r == 0 || i == goed[r];   // (gate 1: all three are good)
            k[i] = new Z10Keuze.Keus(Z + "poort." + r + "." + i, x -> {
                if (!ja) {
                    poort(x, g, r);
                    return;
                }
                Praat.scene(x, Z10Verhaal.SLEUTEL, List.of(new Praat.Regel(null, naam, Z + "poort." + r + ".goed")));
                Z10Verhaal.geluid(x, SoundEvents.STONE_BUTTON_CLICK_ON, 1f, 0.6f);
                meld(x, "poort");
            });
        }
        Z10Keuze.vraag(p, l, goed[r], k);
    }

    /**
     * Talk steps come in their order (QuestMotor counts them whenever you click): not yet its turn = "how is it going" from whoever the quest
     * is of, else just a little talk. And a talk step with the NPC you also hand in at shows its own lines when more is still open.
     */
    private static boolean volgorde(ServerPlayer p, RijkGuh g, String id) {
        Quest wacht = null;
        for (Quest q : Questlog.actieve(p)) {
            if (!q.id().startsWith("zone10_")) {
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
            if (eerste != open) {
                wacht = q;
                continue;
            }
            if (!q.inleveren().equals(id) || n == 1) {
                bijPraat(p, q, id);
                return false;   // (the normal way: it counts and talks, or it counts and you hand in)
            }
            Quest.Doel d = q.doelen().get(open);
            Questlog.tel(p, d.type(), x -> x == d, 1);
            bijPraat(p, q, id);
            List<String> sprekers = q.praat().get(id);
            Praat.scene(p, Z10Verhaal.SLEUTEL, sprekers == null ? List.of(new Praat.Regel(g, "", NpcDef.gedagKey(id, p.getRandom())))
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
            Praat.scene(p, Z10Verhaal.SLEUTEL, List.of(new Praat.Regel(g, "", wacht.sleutel() + ".bezig"), new Praat.Regel(g, "", QuestStap.P + "hint", s.wat(), s.waar())));
        } else {
            Praat.scene(p, Z10Verhaal.SLEUTEL, List.of(new Praat.Regel(g, "", NpcDef.gedagKey(id, p.getRandom()))));
        }
        return true;
    }

    /** What a talk step hands you (suiker, kandij, deeg) and its little line. */
    private static void bijPraat(ServerPlayer p, Quest q, String npc) {
        switch (q.id() + "/" + npc) {
            case "zone10_hq03_nepkristal/zone10_kolenpan" -> Z10Verhaal.zeg(p, "suiker", ChatFormatting.GRAY);
            case "zone10_hq03_nepkristal/zone10_hamerteen" -> Z10Verhaal.zeg(p, "kandij", ChatFormatting.GRAY);
            case "zone10_gp2_koekjespers/zone10_kolenpan" -> Z10Verhaal.zeg(p, "deeg", ChatFormatting.GRAY);
            default -> {
            }
        }
    }

    /** After the heart, the raid or the end: the new lines, two times out of three. */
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
        Praat.scene(p, Z10Verhaal.SLEUTEL, List.of(new Praat.Regel(g, "", k)));
        return true;
    }

    /** The keys of the "after" lines this player may hear from this NPC. */
    static List<String> naRegels(ServerPlayer p, String id) {
        List<String> l = new ArrayList<>();
        if (Questlog.vlag(p, Z10Ids.VLAG_HART)) {
            voeg(l, Z10Verhaal.Z + "na.hart." + id + ".");
        }
        if (Questlog.vlag(p, Z10Ids.VLAG_DUIM_OM)) {
            voeg(l, Z10Verhaal.Z + "na.raid." + id + ".");
        }
        if (Questlog.vlag(p, Z10Ids.VLAG_KLAAR)) {
            voeg(l, Z10Verhaal.Z + "na.klaar." + id + ".");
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

    /** VERHAAL10 4.0: one extra line for who saw more of the continent (once, in chat, never needed). */
    private static void extra(ServerPlayer p, String id) {
        String k = switch (id) {
            case "zone10_kolenpan" -> "kolenpan";
            case "zone10_knus" -> Questlog.klaar(p, Z10Ids.HOOFD.get(0)) && Keizersringen.heeft(p, "ringvinger") ? "knus" : null;
            case "zone10_kwark" -> Keizersringen.heeft(p, "wijsvinger") ? "kwark" : null;
            case "zone10_drukduim" -> Questlog.vlag(p, Z8Ids.VLAG_BRIE_OM) ? "drukduim_brie" : zone9Af(p) ? "drukduim_boek" : null;
            case "zone10_mozzarel" -> Questlog.vlag(p, Z8Ids.VLAG_ELF) ? "mozzarel" : null;
            case "zone10_bikkel" -> Questlog.klaar(p, "zone10_ga1_platte_top") && Questlog.klaar(p, "z8_s03_heimwee") ? "bikkel_gloei" : null;
            default -> null;
        };
        if (k != null && eenmalig(p, "extra_" + k)) {
            Z10Verhaal.zegt(p, id, "extra." + k);
        }
    }

    private static boolean zone9Af(ServerPlayer p) {
        try {
            return nl.juiced.guhs.feature.vadsrijk.zone9.Z9Stand.alle(p);
        } catch (RuntimeException | LinkageError ex) {
            return false;
        }
    }

    /** VERHAAL10 8: the people of zones 2 and 8 about the mountain (each line once, in chat; nothing while zone 10 is closed). */
    static void eerder(ServerPlayer p, String id) {
        if (!id.equals("z8_schubje") && !id.equals("z8_gloei") && !id.equals("z8_nergens") && !id.equals("z2_ordemeester")
                || ZonePoort.serverDicht(p, Z10Ids.ZONE)) {
            return;
        }
        String k = switch (id) {
            case "z8_schubje" -> Questlog.vlag(p, Z10Ids.VLAG_DUIM_OM) ? "schubje" : null;
            case "z8_gloei" -> Questlog.vlag(p, Z10Ids.VLAG_DUIM_OM) ? "gloei" : null;
            case "z8_nergens" -> Questlog.vlag(p, Z10Ids.VLAG_DUIM_OM) ? "nergens" : null;
            default -> Z10Vondsten.geheim(p, "zone10_geheim_kaartje") ? "kristalijn" : null;
        };
        if (k != null && eenmalig(p, "extra_" + k)) {
            Z10Verhaal.zegt(p, id, "extra." + k);
        }
    }

    // ---- areas ------------------------------------------------------------------------------------------------------------------------

    static void gebied(ServerPlayer p, String gebied) {
        if (!gebied.startsWith("zone10_")) {
            return;
        }
        Tips.toon(p, "vadsrijk.npc.tip.zone10_level");
        switch (gebied) {
            case "zone10_onderdak" -> {
                Z10Verhaal.vlag(p, Z10Ids.VLAG_ONDERDAK, "onderdak");
                if (Questlog.vlag(p, Z10Ids.VLAG_KLAAR) && BEGROET.add(p.getUUID())) {
                    Z10Verhaal.zeg(p, "begroeting", ChatFormatting.GOLD);
                }
            }
            case "zone10_keukentje" -> {
                if (wil(p, "zone10_keukentje") && eenmalig(p, "keukentje")) {
                    Z10Verhaal.zegt(p, "zone10_nogsteeds", "keukentje.0");
                    Z10Verhaal.zegt(p, "zone10_nogsteeds", "keukentje.1");
                }
            }
            case "zone10_wachthuisje" -> {
                if (wil(p, "zone10_wachthuisje")) {
                    Z10Verhaal.zeg(p, "aflossing.rooster", ChatFormatting.GRAY);
                }
            }
            default -> {
            }
        }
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
                langzaam(p);   // (also outside the mountain: the raid copy lies far away)
            }
            if (!Z10VerhaalPlekken.zone10(p.getX(), p.getY(), p.getZ()) || RijkScenes.bezig(p) || Z10Verhaal.bezig(p)) {
                continue;
            }
            stap(p, sl);
        }
    }

    /** Every 5 s: the nets (flags of a quest that was pushed through, the raid's scenes, the fourth ring, the wall). */
    static void langzaam(ServerPlayer p) {
        if (Praat.bezig(p) || Z10Verhaal.bezig(p)) {
            return;
        }
        if (Questlog.klaar(p, Z10Ids.HOOFD.get(0)) && !Questlog.vlag(p, Z10Ids.VLAG_ONDERDAK)) {
            Z10Verhaal.vlag(p, Z10Ids.VLAG_ONDERDAK, null);
        }
        if (Questlog.klaar(p, Z10Ids.HOOFD.get(1)) && !Questlog.vlag(p, Z10Ids.VLAG_SMOKKELROUTE)) {
            Z10Verhaal.vlag(p, Z10Ids.VLAG_SMOKKELROUTE, null);
        }
        if (Questlog.klaar(p, Z10Ids.HOOFD.get(4)) && !Questlog.vlag(p, Z10Ids.VLAG_KONINGSVUUR)) {
            Z10Verhaal.vlag(p, Z10Ids.VLAG_KONINGSVUUR, null);
        }
        if (Questlog.klaar(p, Z10Ids.HOOFD.get(5)) && !Questlog.vlag(p, Z10Ids.VLAG_HART)) {
            Z10Verhaal.vlag(p, Z10Ids.VLAG_HART, null);
        }
        if (Questlog.vlag(p, Z10Ids.VLAG_DUIM_OM) && !gehad(p, "raid_scenes")) {
            raidKlaar(p);
            return;
        }
        if (Questlog.vlag(p, Z10Ids.VLAG_DUIM_OM) && wil(p, Z10Ids.MELD + ":raid_klaar")) {
            meld(p, "raid_klaar");
        }
        if (Questlog.klaar(p, Z10Ids.HOOFD.get(7)) && !Questlog.vlag(p, Z10Ids.VLAG_KLAAR)) {
            Z10Verhaal.klaar(p);
            return;
        }
        if (Questlog.vlag(p, Z10Ids.VLAG_LUIK) && !Questlog.vlag(p, Z10Ids.VLAG_POORT) && Keizersringen.aantal(p) >= 4 && !Z10Verhaal.staatInRij(p, "poort_open")) {
            Z10Verhaal.speel(p, "poort_open");   // (the fourth ring came later: the great doors now)
            return;
        }
        Z10Vondsten.netten(p);
        int wand = 0;
        for (int n = 1; n <= Z10Ids.STEENTJES; n++) {
            wand += Z10Stand.inWand(p, n) ? 1 : 0;
        }
        for (int i = stand(p, Z10Ids.MELD + ":gelukswand"); i < wand && wil(p, Z10Ids.MELD + ":gelukswand"); i++) {
            meld(p, "gelukswand");   // (laid back before the quest was taken: they count)
        }
    }

    /** One check of everything zone 10's story does for this player (also called by the tests and the quest robot). */
    static void stap(ServerPlayer p, ServerLevel sl) {
        if (eenmalig(p, "aankomst")) {
            Z10Verhaal.zeg(p, "aankomst", ChatFormatting.GOLD);
        }
        if (!Questlog.vlag(p, Z10Ids.VLAG_ONDERDAK)) {   // (also without kern's area event: standing in Onderdak, or hq01 handed in there)
            var g = nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken.gebied(p.getX(), p.getY(), p.getZ());
            if (g != null && g.id().equals("zone10_onderdak") || Questlog.klaar(p, Z10Ids.HOOFD.get(0))) {
                Z10Verhaal.vlag(p, Z10Ids.VLAG_ONDERDAK, "onderdak");
            }
        }
        if (bij(p, "zone10_poortmond", 14) && eenmalig(p, "deurmat")) {
            Z10Verhaal.zeg(p, "deurmat", ChatFormatting.GOLD);
        }
        plekken(p, sl);
        verhaal(p, sl);
        Z10Vondsten.zoekAlles(p, sl);
    }

    /** GEBIED "poi:zone10_*": in story order, with their own radius, plus what happens there. */
    static void plekken(ServerPlayer p, ServerLevel sl) {
        for (Quest q : Questlog.actieve(p)) {
            for (int i = 0; i < q.doelen().size(); i++) {
                Quest.Doel d = q.doelen().get(i);
                if (Questlog.doelKlaar(p, q, i)) {
                    continue;
                }
                if (d.type() == Quest.Doel.Type.GEBIED && d.doel().startsWith("poi:zone10_")) {
                    String poi = d.doel().substring(4);
                    BlockPos b = Z10VerhaalPlekken.poi(poi);
                    if (b != null && NpcHaken.bij(p, b, Z10VerhaalPlekken.straal(poi), Z10VerhaalPlekken.hoogte(poi))) {
                        Questlog.tel(p, d.type(), x -> x == d, 1);
                        bijPlek(p, poi);
                    }
                }
                break;
            }
        }
    }

    private static void bijPlek(ServerPlayer p, String poi) {
        switch (poi) {
            case "zone10_poortmond" -> Z10Verhaal.speel(p, "poortmond");
            case "zone10_schaal" -> Z10Verhaal.zeg(p, "schaal", ChatFormatting.AQUA);
            case "zone10_poorttoren" -> {
                Z10Verhaal.zeg(p, "poorttoren", ChatFormatting.GRAY);
                if (Questlog.klaar(p, "zone10_gl6_meevaren")) {
                    Z10Verhaal.zeg(p, "poorttoren.boot", ChatFormatting.GRAY);
                }
            }
            default -> {
            }
        }
    }

    /** The spots of a meld at several places this player still has to do (for the tracker's marks). */
    static Map<String, BlockPos> nogTeDoen(ServerPlayer p, String meld) {
        Map<String, BlockPos> m = new LinkedHashMap<>();
        Quest q = wachtend(p, Z10Ids.MELD + ":" + meld);
        List<String> l = q == null ? null : PLEKKEN.getOrDefault(q.id(), Map.of()).get(meld);
        if (l == null) {
            return m;
        }
        for (int i = 0; i < l.size(); i++) {
            BlockPos b = Z10VerhaalPlekken.poi(l.get(i));
            if (b != null && !gehad(p, q.id() + "_" + meld + "_" + i)) {
                m.putIfAbsent(l.get(i), b);
            }
        }
        return m;
    }

    /** A meld at several places: the next one (any order; the same spot twice = one after the other) when you stand there. */
    private static boolean opPlekken(ServerPlayer p) {
        for (Map.Entry<String, Map<String, List<String>>> e : PLEKKEN.entrySet()) {
            for (Map.Entry<String, List<String>> m : e.getValue().entrySet()) {
                String meld = m.getKey();
                Quest q = wachtend(p, Z10Ids.MELD + ":" + meld);
                if (q == null || !q.id().equals(e.getKey()) || meld.equals("koekjes") && Z10Verhaal.heeft(Z10Ids.ACTIE_SPEL)
                        || Z10Vindbaar.KLIK_MELD.contains(meld)) {
                    continue;   // (the trays: with the slice spelen it melds one per tray handed out itself; the kiezels are clicked)
                }
                List<String> l = m.getValue();
                for (int i = 0; i < l.size(); i++) {
                    String k = q.id() + "_" + meld + "_" + i;
                    if (gehad(p, k)) {
                        continue;
                    }
                    if (bij(p, l.get(i), Z10VerhaalPlekken.straal(l.get(i)) - 1.5) && eenmalig(p, k)) {
                        gedaan(p, meld, l, i);
                        return true;
                    }
                    if (l.subList(0, i).contains(l.get(i))) {
                        break;   // (the same spot again: one at a time)
                    }
                }
            }
        }
        return false;
    }

    private static void gedaan(ServerPlayer p, String meld, List<String> l, int i) {
        String Z = Z10Verhaal.Z;
        String t = meld.equals("smeer") && l.size() == 1 ? "smeer.luik" : Language.getInstance().has(Z + meld + "." + i) ? meld + "." + i : meld;
        if (meld.equals("sokkel")) {
            Praat.scene(p, Z10Verhaal.SLEUTEL, List.of(verteller("sokkel." + i)));
        } else {
            Z10Verhaal.zeg(p, t, ChatFormatting.YELLOW);
        }
        Z10Verhaal.geluid(p, SoundEvents.WOOL_PLACE, 0.8f, 1.1f);
        meld(p, meld);
    }

    /** A meld at several places that is an object you click (Z10Vindbaar.KLIK_MELD): the spot {@code poi} was clicked. */
    static void klikPlek(ServerPlayer p, String meld, String poi) {
        Quest q = wachtend(p, Z10Ids.MELD + ":" + meld);
        List<String> l = q == null ? null : PLEKKEN.getOrDefault(q.id(), Map.of()).get(meld);
        for (int i = 0; l != null && i < l.size(); i++) {
            if (l.get(i).equals(poi) && eenmalig(p, q.id() + "_" + meld + "_" + i)) {
                gedaan(p, meld, l, i);
                return;
            }
        }
    }

    /** Story moments at spots, and the stand-ins for the other slices. */
    static void verhaal(ServerPlayer p, ServerLevel sl) {
        if (Z10Keuze.open(p) && Praat.bezig(p)) {
            return;
        }
        boolean vrij = !Praat.bezig(p);
        String M = Z10Ids.MELD + ":";
        if (opPlekken(p)) {
            return;
        }
        // --- hal 1 / 2
        if (wachtOp(p, M + "lichtspoor") && bij(p, "zone10_lichtspoor", 10)) {
            Z10Verhaal.zeg(p, "lichtspoor", ChatFormatting.AQUA);
            meld(p, "lichtspoor");
        }
        enkel(p, "roer", "zone10_ketel", ChatFormatting.YELLOW);
        enkel(p, "loslaten", "zone10_steiger", ChatFormatting.AQUA);
        enkel(p, "holte", "zone10_waterval_holte", ChatFormatting.AQUA);
        if (vrij && Z10Boot.verhaal(p)) {
            return;
        }
        // --- hal 3
        if (wachtOp(p, M + "puin") && bij(p, "zone10_schacht13", 5)) {
            Z10Verhaal.zeg(p, "puin", ChatFormatting.YELLOW);
            Z10Verhaal.vlag(p, Z10Ids.VLAG_PUIN, null);
            Z10Verhaal.geluid(p, SoundEvents.STONE_BREAK, 1f, 0.8f);
            meld(p, "puin");
        }
        if (vrij && wachtOp(p, M + "staking") && bij(p, "zone10_staking", 6) && probeer(p, "staking", 200)) {
            Z10Verhaal.speel(p, "staking");
            return;
        }
        enkel(p, "inspectie", "zone10_inspectie", ChatFormatting.GRAY);
        if (vrij && wachtOp(p, M + "lorrielijn") && bij(p, "zone10_lorrie_start", 4) && probeer(p, "lorrielijn", 100)) {
            Z10Keuze.vraag(p, List.of(verteller("lorrielijn.vraag")), 0, new Z10Keuze.Keus(Z10Verhaal.Z + "lorrielijn.ja", x -> {
                if (Z10Verhaal.heeft(Z10Ids.ACTIE_RIJDIER)) {   // (slice rijden: the lent Knarretje; its ride over the line melds lorrielijn)
                    Z10Verhaal.zeg(x, "lorrielijn.rit", ChatFormatting.GOLD);
                    Z10Verhaal.doe(x, Z10Ids.ACTIE_RIJDIER + ":knarretje");
                    return;
                }
                Z10Verhaal.zeg(x, "lorrielijn", ChatFormatting.GOLD);
                Z10Verhaal.zet(x, Z10VerhaalPlekken.poi("zone10_lorrietoren"), 0f);
                meld(x, "lorrielijn");
            }), new Z10Keuze.Keus(Z10Verhaal.Z + "lorrielijn.nee", x -> {
            }));
            return;
        }
        if (vrij && wachtOp(p, M + "koor") && bij(p, "zone10_koor_plek", 5) && probeer(p, "koor", 100)) {
            Z10Keuze.vraag(p, List.of(verteller("koor.vraag")), 0, new Z10Keuze.Keus(Z10Verhaal.Z + "koor.ja", x -> {
                Z10Verhaal.zeg(x, "koor", ChatFormatting.YELLOW);
                Z10Verhaal.geluid(x, SoundEvents.NOTE_BLOCK_CHIME.value(), 1f, 1.2f);
                meld(x, "koor");
            }), new Z10Keuze.Keus(Z10Verhaal.Z + "koor.nee", x -> {
            }));
            return;
        }
        if (vrij && bij(p, "zone10_gelukswand", 4) && Z10Vondsten.wand(p)) {
            return;
        }
        if (wachtOp(p, M + "kerf") && bij(p, "zone10_gelukswand", 5)) {
            Z10Verhaal.zegt(p, "zone10_bikkel", "kerf");
            meld(p, "kerf");
        }
        // --- hal 4
        if (vrij && wachtOp(p, M + "hiel") && bij(p, "zone10_hiel", 4) && probeer(p, "hiel", 100)) {
            hiel(p);
            return;
        }
        if (vrij && wachtOp(p, M + "krijtje") && bij(p, "zone10_krijtje", 3) && probeer(p, "krijtje", 200)) {
            Praat.scene(p, Z10Verhaal.SLEUTEL, List.of(verteller("krijtje")));
            Z10Verhaal.speel(p, "keukenkatje");   // (the memory; it melds krijtje at its end)
            return;
        }
        enkel(p, "lege_sokkel", "zone10_lege_sokkel", ChatFormatting.GRAY);
        if (vrij && wachtOp(p, M + "tablet") && bij(p, "zone10_lessenaar", 4) && probeer(p, "tablet", 100)) {
            List<Praat.Regel> l = new ArrayList<>();
            l.add(verteller("tablet"));
            for (int i = 1; i <= 7; i++) {
                l.add(new Praat.Regel(null, "vadsrijk.npc.naam.zone10_stoffer", Z10Verhaal.Z + "tablet." + i));
            }
            l.add(verteller("tablet.achter"));
            Praat.scene(p, Z10Verhaal.SLEUTEL, l);
            meld(p, "tablet");
            return;
        }
        if (wachtOp(p, M + "aflossing")) {
            aflossing(p);
        }
        enkel(p, "vaandel", "zone10_vaandel", ChatFormatting.GOLD);
        // --- hal 5
        if (wachtOp(p, M + "nagel") && bij(p, "zone10_hartplatform", 5)) {
            Z10Verhaal.zeg(p, "nagel", ChatFormatting.LIGHT_PURPLE);
            meld(p, "nagel");
        }
        if (wachtOp(p, M + "hart_klaar") && bij(p, "zone10_hartplatform", 8) && probeer(p, "hart", 600)) {
            if (Z10Verhaal.heeft(Z10Ids.ACTIE_HART)) {
                Z10Verhaal.doe(p, Z10Ids.ACTIE_HART + ":start");   // (the bazen slice's three-phase fight; it melds hart_klaar)
            } else {
                Z10Verhaal.zeg(p, "hart.stand", ChatFormatting.LIGHT_PURPLE);
                Z10Verhaal.zeg(p, "hart.stand.uitleg", ChatFormatting.GRAY);
                meld(p, "hart_klaar");
            }
            return;
        }
        if (vrij && wachtOp(p, M + "hartslag") && bij(p, "zone10_hartbrug", 10) && !Z10Verhaal.staatInRij(p, "hartslag") && probeer(p, "hartslag", 400)) {
            Z10Verhaal.speel(p, "hartslag");
            return;
        }
        enkel(p, "zing", "zone10_rups", ChatFormatting.GREEN);
        // --- hal 6
        if (wachtOp(p, M + "sluip") && bij(p, "zone10_sluip", 8)) {
            sluip(p);
            return;
        }
        enkel(p, "meter", "zone10_meterzaal", ChatFormatting.GRAY);
        if (vrij && wachtOp(p, M + "dictaat") && bij(p, "zone10_dictaat", 4)) {
            Praat.scene(p, Z10Verhaal.SLEUTEL, List.of(verteller("dictaat.0"), verteller("dictaat.1"), verteller("dictaat.2")));
            meld(p, "dictaat");
            Z10Verhaal.speel(p, "meterzaal");
            return;
        }
        if (wachtOp(p, M + "buizenpost") && bij(p, "zone10_buizenpost", 3)) {
            Z10Verhaal.zeg(p, "buizenpost", ChatFormatting.YELLOW);
            Z10Verhaal.geluid(p, SoundEvents.PISTON_EXTEND, 1f, 0.6f);
            Z10Verhaal.zet(p, Z10VerhaalPlekken.poi("zone10_buizenpost_uit"), 0f);
            meld(p, "buizenpost");
        }
        enkel(p, "salamander", "zone10_salamander_moeder", ChatFormatting.GOLD);
        if (wachtOp(p, M + "raid_klaar") && !Z10Verhaal.heeft(Z10Ids.ACTIE_RAID) && bij(p, "zone10_raid_ingang", 6) && probeer(p, "raid", 200)) {
            Z10Verhaal.zeg(p, "raid.stand", ChatFormatting.GRAY);
            meld(p, "raid_klaar");
        }
        // --- hal 7
        if (wachtOp(p, M + "ringsloten") && bij(p, "zone10_ringslot", 4) && probeer(p, "ringsloten", 100)) {
            ringsloten(p);
            return;
        }
        if (vrij && wachtOp(p, M + "afscheid") && bij(p, "zone10_afscheid", 8) && probeer(p, "afscheid", 400)) {
            Z10Verhaal.speel(p, "afscheid");
            return;
        }
        enkel(p, "bordje", "zone10_luik_buiten", ChatFormatting.YELLOW);
        enkel(p, "mand", "zone10_mand", ChatFormatting.YELLOW);
        spelen(p);
        bazen(p);
        Z10Vondsten.plekjes(p);
        uitkijken(p);
    }

    /** A meld at one spot with its line. */
    private static void enkel(ServerPlayer p, String meld, String poi, ChatFormatting kleur) {
        if (wachtOp(p, Z10Ids.MELD + ":" + meld) && bij(p, poi, Z10VerhaalPlekken.straal(poi))) {
            Z10Verhaal.zeg(p, meld, kleur);
            meld(p, meld);
        }
    }

    /** The old knock (hq04): any answer may be tried, three wrong and the door opens by itself. */
    private static void hiel(ServerPlayer p) {
        String Z = Z10Verhaal.Z;
        List<Praat.Regel> l = new ArrayList<>();
        l.add(verteller("hiel.vraag"));
        Z10Keuze.Keus[] k = new Z10Keuze.Keus[3];
        for (int i = 0; i < 3; i++) {
            int keus = i;
            k[i] = new Z10Keuze.Keus(Z + "hiel." + i, x -> {
                if (keus != 2 && NET.getOrDefault(x.getUUID(), Map.of()).getOrDefault("hiel", 0) < 2) {
                    Praat.scene(x, Z10Verhaal.SLEUTEL, List.of(verteller("hiel." + keus + ".uit")));
                    Z10Verhaal.geluid(x, SoundEvents.WOOD_HIT, 1f, 0.6f);
                    GEPROBEERD.getOrDefault(x.getUUID(), new HashMap<>()).remove("hiel");
                    NET.computeIfAbsent(x.getUUID(), u -> new HashMap<>()).merge("hiel", 1, Integer::sum);
                    return;
                }
                Praat.scene(x, Z10Verhaal.SLEUTEL, List.of(verteller(keus == 2 ? "hiel.2.uit" : "hiel.vanzelf")));
                Z10Verhaal.vlag(x, Z10Ids.VLAG_HIEL, null);
                Z10Verhaal.vlag(x, Z10Ids.VLAG_RIJK, null);
                meld(x, "hiel");
                Z10Verhaal.speel(x, "koningslaan");
            });
        }
        int f = NET.getOrDefault(p.getUUID(), Map.of()).getOrDefault("hiel", 0);
        if (f >= 3) {
            k[0].doe().accept(p);   // (three times wrong: it was tired of waiting)
            return;
        }
        Z10Keuze.vraag(p, l, 2, k);
    }

    /** Ten counts on Nogsteeds' spot (vr3). */
    private static void aflossing(ServerPlayer p) {
        Map<String, Integer> net = NET.computeIfAbsent(p.getUUID(), u -> new HashMap<>());
        if (!bij(p, "zone10_wachtpost", 2.5)) {
            net.remove("aflossing");
            return;
        }
        int n = net.merge("aflossing", 1, Integer::sum);
        if (n % 2 == 0 && n < 20) {
            Z10Verhaal.hint(p, "aflossing.tel", ChatFormatting.GRAY, n / 2);
        }
        if (n >= 20) {
            net.remove("aflossing");
            Z10Verhaal.zeg(p, "aflossing", ChatFormatting.GOLD);
            meld(p, "aflossing");
        }
    }

    /** Sneaking in (hq07): seen once (unless you wear Mozzarel's suit), then through; never a fight. */
    private static void sluip(ServerPlayer p) {
        boolean pak = Questlog.klaar(p, "zone10_di3_mozzarel");
        if (!pak && eenmalig(p, "sluip_gezien")) {
            Z10Verhaal.zeg(p, "sluip.gezien", ChatFormatting.GRAY);
            Z10Verhaal.zet(p, Z10VerhaalPlekken.poi("zone10_pers_kade"), 0f);
            return;
        }
        Z10Verhaal.zeg(p, pak && !gehad(p, "sluip_gezien") ? "sluip.pak" : "sluip", ChatFormatting.YELLOW);
        meld(p, "sluip");
    }

    /** The ring locks (hq08): the Duim's ring opens the cat flap; all four the great doors. */
    private static void ringsloten(ServerPlayer p) {
        if (!Keizersringen.heeft(p, Z10Ids.RING)) {
            if (Questlog.vlag(p, Z10Ids.VLAG_DUIM_OM)) {
                Keizersringen.geef(p, Z10Ids.RING);   // (the net: the raid was done, the ring scene was missed)
            } else {
                Z10Verhaal.zeg(p, "ringsloten.geen", ChatFormatting.GRAY);
                return;
            }
        }
        List<Praat.Regel> l = new ArrayList<>(List.of(verteller("ringsloten.duim"), verteller("ringsloten.tel", Keizersringen.aantal(p)),
                new Praat.Regel(null, "vadsrijk.npc.naam.zone10_klepje", Z10Verhaal.Z + "ringsloten.klepje")));
        Praat.scene(p, Z10Verhaal.SLEUTEL, l);
        Z10Verhaal.geluid(p, SoundEvents.IRON_DOOR_OPEN, 1f, 0.6f);
        Z10Verhaal.vlag(p, Z10Ids.VLAG_LUIK, null);
        meld(p, "ringsloten");
        if (Keizersringen.aantal(p) >= 4) {
            Z10Verhaal.speel(p, "poort_open");
        }
    }

    /** The games of the slice spelen: with it, it melds itself (and a resident helps after 3 minutes); without it, a stand-in at the spot. */
    private static void spelen(ServerPlayer p) {
        boolean spel = Z10Verhaal.heeft(Z10Ids.ACTIE_SPEL);
        for (Map.Entry<String, String> e : SPEL_PLEK.entrySet()) {
            String doel = null;
            for (String s : List.of(":gespeeld", ":ster")) {
                if (wachtOp(p, Z10Ids.MELD_SPEL + ":" + e.getKey() + s)) {
                    doel = e.getKey() + s;
                }
            }
            if (doel == null) {
                continue;
            }
            if (spel) {
                if (!bij(p, e.getValue(), 14)) {
                    continue;
                }
                int n = NET.computeIfAbsent(p.getUUID(), k -> new HashMap<>()).merge(e.getKey(), 1, Integer::sum);
                if (n < HULP) {
                    continue;
                }
                Z10Verhaal.zeg(p, "hulp", ChatFormatting.GRAY);
            } else {
                if (!bij(p, e.getValue(), 6)) {
                    continue;
                }
                Z10Verhaal.zeg(p, "stand." + e.getKey(), ChatFormatting.GRAY);
            }
            NET.getOrDefault(p.getUUID(), new HashMap<>()).remove(e.getKey());
            NpcApi.meld(p, Z10Ids.MELD_SPEL, doel);
            if (doel.endsWith(":ster")) {
                NpcApi.meld(p, Z10Ids.MELD_SPEL, e.getKey() + ":gespeeld");
            }
        }
    }

    /** The field bosses: without the bazen slice in the tree, a stand-in at their arena. */
    private static void bazen(ServerPlayer p) {
        for (Map.Entry<String, String> e : BAZEN.entrySet()) {
            String type = "guhs:vr_zone10_baas_" + e.getKey();
            if (!wachtOp(p, type) || BuiltInRegistries.ENTITY_TYPE.containsKey(Identifier.parse(type)) || !bij(p, e.getValue(), 16)) {
                continue;
            }
            Z10Verhaal.zeg(p, "stand." + e.getKey(), ChatFormatting.GRAY);
            Questlog.tel(p, Quest.Doel.Type.BAAS, d -> d.doel().equals(type), 1);
            Questlog.kijkLive(p);
        }
    }

    /** The lookouts (kern panorama + the book). */
    static void uitkijken(ServerPlayer p) {
        for (String id : Z10VerhaalPlekken.UITKIJK_IDS) {
            BlockPos b = Z10VerhaalPlekken.poi(id);
            if (b != null && NpcHaken.bij(p, b, 6, 6) && Spelers.data(p).gezien.add("vr_w_uitkijk_" + id)) {
                Uitkijken.panorama(p, new WereldPlekken.Uitkijk(id, b));
                if (Z10VerhaalPlekken.UITKIJK_IDS.stream().allMatch(u -> Spelers.data(p).gezien.contains("vr_w_uitkijk_" + u))) {
                    GuhAdvancements.grant(p, "vr_zone10_uitkijken_alle");
                }
                return;
            }
        }
    }

    /** VERHAAL10 9.5: in the echo room an Echootje says it back, in a guh voice, with one word wrong (only you see it). */
    static void echo(ServerPlayer p, String tekst) {
        if (tekst == null || tekst.isBlank() || !Z10VerhaalPlekken.zone10(p.getX(), p.getY(), p.getZ()) || !bij(p, "zone10_echokamer", 4)) {
            return;
        }
        String[] w = tekst.trim().split(" +");
        w[p.getRandom().nextInt(w.length)] = "soep";
        String uit = String.join(" ", w);
        p.level().getServer().execute(() -> p.sendSystemMessage(Component.translatable(Z10Verhaal.Z + "echo", uit).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC)));
    }

    /** (the quest robot) What takes time or a walk at the spot: done at once. */
    private static void robot(ServerPlayer p) {
        String M = Z10Ids.MELD + ":";
        if (wachtOp(p, M + "aflossing") && bij(p, "zone10_wachtpost", 4)) {
            meld(p, "aflossing");
        }
        if (wachtOp(p, M + "hiel") && bij(p, "zone10_hiel", 5)) {
            NET.computeIfAbsent(p.getUUID(), u -> new HashMap<>()).put("hiel", 3);
        }
        if (wachtOp(p, M + "sluip")) {
            eenmalig(p, "sluip_gezien");
        }
    }

    /** (dev/tests) */
    static void vergeet(ServerPlayer p) {
        for (String m : new String[] {SCHATTEN, GEGEVEN, BRIEVEN, GEHEIM}) {
            Questlog.data(p).remove(m);
        }
        for (String m : Z10VerhaalPlekken.VONDST.keySet()) {
            Questlog.data(p).remove("zone10_" + m);
        }
        for (String id : Z10VerhaalPlekken.UITKIJK_IDS) {
            Spelers.data(p).gezien.remove("vr_w_uitkijk_" + id);
        }
        Spelers.data(p).extra.remove("zone10verhaal");
        vergeetBij(p);
        BEGROET.remove(p.getUUID());
        Z10Keuze.vergeet(p);
    }

    /** (tests, logging out) Forget the timers. */
    static void vergeetBij(ServerPlayer p) {
        UUID id = p.getUUID();
        GEPROBEERD.remove(id);
        NET.remove(id);
    }

    static void uitgelogd(ServerPlayer p) {
        vergeetBij(p);
        BEGROET.remove(p.getUUID());
    }
}
