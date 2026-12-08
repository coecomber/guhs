package nl.juiced.guhs.feature.vadsrijk.zone11.verhaal;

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
import net.minecraft.world.item.ItemStack;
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
import nl.juiced.guhs.feature.vadsrijk.npc.QuestPlek;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestStap;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.feature.vadsrijk.npc.RijkGuh;
import nl.juiced.guhs.feature.vadsrijk.questrobot.QuestRobot;
import nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten;
import nl.juiced.guhs.feature.vadsrijk.wereld.Uitkijken;
import nl.juiced.guhs.feature.vadsrijk.wereld.WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone7.raid.Keizersringen;
import nl.juiced.guhs.feature.verhaal.Praat;
import nl.juiced.guhs.quest.GuhAdvancements;

/**
 * Zone 11 on top of the shared quest hooks:
 * <ul>
 *   <li>NPC clicks before the normal dialogue (KLIK_VOOR): the melds at a person (data, {@link Z11VerhaalPlekken#MELD} "npc"), talk steps in
 *       their order, the extra line for who saw more of the continent, the lines after each ring, the raid and the finale;</li>
 *   <li>the melds at places (data): walk there ("loop"), or right-click the object there ("klik", Vindbaar), each spot once, any order, with its
 *       line, a question first, a scene, a decor switch, a quest item, and an action once the objective is complete (the waves);</li>
 *   <li>the four ring settings: the Keizersring in your bag + a click = the wall's scene, the gate flag at its end;</li>
 *   <li>stand-ins when another zone-11 slice is not in the tree (games, field bosses, the raid, the finale), and with it: its start, and after
 *       three minutes at the spot a resident who helps: nothing soft-locks;</li>
 *   <li>the nets (state flags of a quest that was pushed through, the waves, the raid's three scenes, hq18), the lookouts and secrets.</li>
 * </ul>
 * Finds, briefjes, treasures, letters: {@link Z11Vondsten}. Everything is per player; nothing in the world opens or closes. Memory in
 * {@code extra("npc")}: maps zone11_gegeven (one-off moments and done spots), zone11_schatten, zone11_brieven, zone11_geheim, zone11_briefje.
 */
public final class Z11Haken {
    public static final String GEGEVEN = "zone11_gegeven", SCHATTEN = "zone11_schatten", BRIEVEN = "zone11_brieven", GEHEIM = "zone11_geheim",
            BRIEFJES = "zone11_briefje";
    /** The story melds a game of the slice spelen stands for, and where you play it (its stand-in spot). */
    static final Map<String, String[]> SPEL = Map.of("geefronde", new String[] {"geefronde", "zone11_geefronde"},
            "leidingpuzzel", new String[] {"leidingpuzzel", "zone11_leidingpaneel_zuid"}, "loket", new String[] {"stempelspel", "zone11_stempelspel"},
            "posters", new String[] {"posterplakken", "zone11_posterplein_1"});
    /** The field bosses (slice wezens): meld -> {boss id, arena area, stand-in line}. */
    static final Map<String, String[]> BAZEN = Map.of("kudde_vol", new String[] {"kudde", "zone11_kudde", "kudde"},
            "pomp_vol", new String[] {"grote_pomp", "zone11_grote_pomp", "pomp"}, "kolos_vol", new String[] {"stempelkolos", "zone11_stempelkolos", "kolos"},
            "vingerwacht_vol", new String[] {"vingerwacht", "zone11_vingerwacht", "vingerwacht"});
    /** The quest of each ring setting and the main quest whose end frees each ring. */
    static final String[] RING_QUEST = {"", Z11Ids.HOOFD.get(4), Z11Ids.HOOFD.get(8), Z11Ids.HOOFD.get(12), Z11Ids.HOOFD.get(15)};
    static final String[] GOLF_QUEST = {"", Z11Ids.HOOFD.get(3), Z11Ids.HOOFD.get(7), Z11Ids.HOOFD.get(11), Z11Ids.HOOFD.get(14)};
    static final String[] GOLF_MELD = {"", "pomp_leeg", "stilte", "kleur_open", "kazerne_open"};
    /** With a game or a boss in the tree: so many checks (of 10 ticks) near its place with that step open and a resident helps (3 minutes). */
    static final int HULP = 360;

    private static final Map<UUID, Map<String, Long>> GEPROBEERD = new HashMap<>();
    private static final Map<UUID, Map<String, Integer>> NET = new HashMap<>();
    private static final Map<UUID, Set<String>> BEGROET = new java.util.concurrent.ConcurrentHashMap<>();

    private Z11Haken() {
    }

    static void registreer() {
        Haken.GEBIED_BETREDEN.add(Z11Haken::gebied);
        QuestMotor.KLIK_VOOR.add(Z11Haken::klikVoor);
        QuestRobot.PLEK_HAKEN.add((p, sl) -> {   // the quest robot / Questlopen: the spot triggers
            if (Z11VerhaalPlekken.keizerrijk(p.getX(), p.getY(), p.getZ()) || Questlog.actief(p, Z11Ids.HOOFD.get(17))) {
                vergeetBij(p);
                robot(p);
                stap(p, sl);
            }
        });
        QuestRobot.SPOEL.add(Z11Verhaal::spoel);
        QuestRobot.LOS_OP.add(Z11Keuze::losOp);
        NpcApi.MELD.add(Z11Haken::gemeld);
        NpcApi.QUEST_KLAAR.add(Z11Haken::questKlaar);
        Vondsten.IN_VOLGORDE.add("zone11_");
        java.util.Set<String> gedaan = new java.util.HashSet<>();
        for (Z11VerhaalPlekken.MeldPlek m : Z11VerhaalPlekken.MELD) {
            if (!gedaan.add(m.doel())) {
                continue;   // (one registration per objective: the quest that waits now picks its own spots)
            }
            if (m.soort().equals("klik")) {
                Vondsten.vondst(m.doel(), p -> missend(p, m.doel()), (p, sl, id, b) -> klikPlek(p, m.doel(), id));
            } else {
                Vondsten.doelwit(m.doel(), p -> missend(p, m.doel()));
            }
        }
        for (int n = 1; n <= 4; n++) {
            int nr = n;
            String doel = Z11Ids.MELD + ":ring" + n;
            Vondsten.vondst(doel, p -> {
                BlockPos b = Z11VerhaalPlekken.poi("zone11_vatting_" + nr);
                return b != null && wachtOp(p, doel) ? Map.of("zone11_vatting_" + nr, b) : Map.of();
            }, (p, sl, id, b) -> vatting(p, nr));
        }
        for (Map.Entry<String, String[]> e : SPEL.entrySet()) {
            String doel = Z11Ids.MELD + ":" + e.getKey();
            Vondsten.doelwit(doel, p -> plekAls(p, doel, e.getValue()[1]));
        }
        for (Map.Entry<String, String[]> e : BAZEN.entrySet()) {
            String doel = Z11Ids.MELD + ":" + e.getKey();
            Vondsten.doelwit(doel, p -> plekAls(p, doel, e.getValue()[1]));
        }
        for (String[] x : new String[][] {{"raid_klaar", "zone11_raid_ingang"}, {"finale_klaar", "zone11_finale_ingang"}, {"rit", "zone11_laatste_tree"},
                {"vahoegje", "zone11_troonbalkon"}, {"vleugels", "zone11_troonbalkon"}, {"bloeiwegen", "zone11_laatste_tree"}}) {
            String doel = Z11Ids.MELD + ":" + x[0];
            Vondsten.doelwit(doel, p -> plekAls(p, doel, x[1]));
        }
    }

    private static Map<String, BlockPos> plekAls(ServerPlayer p, String doel, String poi) {
        BlockPos b = Z11VerhaalPlekken.poi(poi);
        return b != null && wachtOp(p, doel) ? Map.of(poi, b) : Map.of();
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

    /** Is objective "doel" of this quest done (also when the quest is handed in)? */
    static boolean gedaanIn(ServerPlayer p, String quest, String doel) {
        if (Questlog.klaar(p, quest)) {
            return true;
        }
        Quest q = Quests.van(quest);
        if (q == null || !Questlog.actief(p, quest)) {
            return false;
        }
        for (int i = 0; i < q.doelen().size(); i++) {
            if (q.doelen().get(i).doel().equals(doel)) {
                return Questlog.doelKlaar(p, q, i);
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
        NpcApi.meld(p, Z11Ids.MELD, wat);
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
        BlockPos b = Z11VerhaalPlekken.poi(poi);
        return b != null && NpcHaken.bij(p, b, straal, Z11VerhaalPlekken.POI_HOOGTE);
    }

    // ---- the melds at places (data) ---------------------------------------------------------------------------------------------------

    private static String sleutel(Quest q, Z11VerhaalPlekken.MeldPlek m, int i) {
        return q.id() + "_" + m.meld() + "_" + i;
    }

    static boolean open(ServerPlayer p, Z11VerhaalPlekken.MeldPlek m) {
        return m.open().isEmpty() || Questlog.klaar(p, m.open());
    }

    @Nullable
    private static BlockPos plekVan(Z11VerhaalPlekken.MeldPlek m, String id) {
        if (m.soort().equals("npc")) {
            BlockPos b = Z11VerhaalPlekken.NPC.get(id);
            NpcDef d = Npcs.van(id);
            return b != null ? b : d == null ? null : d.plek();
        }
        return Z11VerhaalPlekken.poi(id);
    }

    /** The spots of this objective this player still has to do now (for the tracker, the marks and the objects). */
    static Map<String, BlockPos> missend(ServerPlayer p, String doel) {
        Map<String, BlockPos> uit = new LinkedHashMap<>();
        Quest q = wachtend(p, doel);
        Z11VerhaalPlekken.MeldPlek m = q == null ? null : Z11VerhaalPlekken.meldPlek(q.id(), doel.substring(Z11Ids.MELD.length() + 1));
        if (m == null || !open(p, m)) {
            return uit;
        }
        for (int i = 0; i < m.plekken().size(); i++) {
            BlockPos b = plekVan(m, m.plekken().get(i));
            if (b != null && !gehad(p, sleutel(q, m, i))) {
                uit.putIfAbsent(m.plekken().get(i), b);
            }
        }
        return uit;
    }

    /** A meld spot that is an object you click: spot {@code id} was clicked. */
    static void klikPlek(ServerPlayer p, String doel, String id) {
        Quest q = wachtend(p, doel);
        Z11VerhaalPlekken.MeldPlek m = q == null ? null : Z11VerhaalPlekken.meldPlek(q.id(), doel.substring(Z11Ids.MELD.length() + 1));
        if (m == null || !open(p, m)) {
            return;
        }
        for (int i = 0; i < m.plekken().size(); i++) {
            if (m.plekken().get(i).equals(id) && !gehad(p, sleutel(q, m, i))) {
                plek(p, q, m, i, null);
                return;
            }
        }
    }

    /** One spot of a meld: a question first, a scene, or the line; then the spot is done and the meld counts. */
    static void plek(ServerPlayer p, Quest q, Z11VerhaalPlekken.MeldPlek m, int i, @Nullable RijkGuh g) {
        if (!m.liever().isEmpty() && Z11Verhaal.heeft(m.liever().substring(0, m.liever().indexOf(':') < 0 ? m.liever().length() : m.liever().indexOf(':')))) {
            if (probeer(p, "liever_" + m.liever(), 400)) {
                Z11Verhaal.doe(p, m.liever());   // (another slice's ride or game here; it melds itself)
            }
            return;
        }
        if (!m.keuze().isEmpty()) {
            vraag(p, q, m, i, g, false);
            return;
        }
        if (!m.scene().isEmpty()) {
            if (!Z11Verhaal.staatInRij(p, m.scene()) && probeer(p, "scene_" + m.scene(), 400)) {
                Z11Verhaal.speel(p, m.scene());   // (it melds at its end; the spot is asked again after a logout)
            }
            return;
        }
        gedaan(p, q, m, i, -1);
    }

    /** The question of a meld spot (Z11Keuze; teksten11.KEUZE): only the right answer counts; three wrong and a resident helps. */
    private static void vraag(ServerPlayer p, Quest q, Z11VerhaalPlekken.MeldPlek m, int i, @Nullable RijkGuh g, boolean fout) {
        String Z = Z11Verhaal.Z, k = "keuze." + m.keuze() + ".";
        int goed = Z11VerhaalPlekken.goed(m.keuze());
        List<Praat.Regel> l = new ArrayList<>();
        if (fout && Language.getInstance().has(Z + k + "fout")) {
            l.add(new Praat.Regel(null, "vadsrijk.npc.verteller", Z + k + "fout"));
        }
        for (int r = 0; Language.getInstance().has(Z + k + r); r++) {
            l.add(new Praat.Regel(null, "vadsrijk.npc.verteller", Z + k + r));
        }
        List<Z11Keuze.Keus> opties = new ArrayList<>();
        for (int o = 0; Language.getInstance().has(Z + k + "optie." + o); o++) {
            int keus = o;
            boolean ja = goed < 0 || o == goed;
            opties.add(new Z11Keuze.Keus(Z + k + "optie." + o, x -> {
                int fouten = NET.computeIfAbsent(x.getUUID(), u -> new HashMap<>()).getOrDefault("keuze_" + m.keuze(), 0);
                if (!ja && fouten < 2) {
                    NET.get(x.getUUID()).merge("keuze_" + m.keuze(), 1, Integer::sum);
                    vraag(x, q, m, i, g, true);
                    return;
                }
                NET.computeIfAbsent(x.getUUID(), u -> new HashMap<>()).remove("keuze_" + m.keuze());
                if (!ja) {
                    Z11Verhaal.zeg(x, "hulp", ChatFormatting.GRAY);
                }
                if (Language.getInstance().has(Z + k + "uit." + keus)) {
                    Praat.scene(x, Z11Verhaal.SLEUTEL, List.of(new Praat.Regel(null, "vadsrijk.npc.verteller", Z + k + "uit." + keus)));
                }
                if (!m.scene().isEmpty()) {
                    Z11Verhaal.speel(x, m.scene());
                } else {
                    gedaan(x, q, m, i, keus);
                }
            }));
        }
        Z11Keuze.vraag(p, l, Math.max(0, goed), opties.toArray(new Z11Keuze.Keus[0]));
    }

    /** The spot is done: its line, its switch, its map, its item; the meld; and the action once the objective is complete. */
    private static void gedaan(ServerPlayer p, Quest q, Z11VerhaalPlekken.MeldPlek m, int i, int keus) {
        if (!eenmalig(p, sleutel(q, m, i))) {
            return;
        }
        String zin = m.zin(i);
        if (zin != null && keus < 0) {
            Praat.scene(p, Z11Verhaal.SLEUTEL, List.of(new Praat.Regel(null, m.spreker().isEmpty() ? "vadsrijk.npc.verteller" : "vadsrijk.npc.naam." + m.spreker(), zin)));
        } else if (zin != null) {
            Z11Verhaal.zegKey(p, zin, ChatFormatting.YELLOW);
        }
        String s = m.schakelaar(i);
        if (s != null && !s.isEmpty() && Z11Stand.SCHAKELAARS.contains(s)) {
            Z11Stand.zetSchakelaar(p, s, true);
        }
        if (!m.map().isEmpty()) {
            Questlog.map(p, m.map()).putBoolean(m.plekken().get(i), true);
        }
        if (!m.geef().isEmpty()) {
            Questlog.geef(p, new ItemStack(Z11VerhaalRegistry.item(m.geef())));
        }
        Z11Verhaal.geluid(p, SoundEvents.WOOL_PLACE, 0.8f, 1.1f);
        meld(p, m.meld());
        Questlog.kijkLive(p);
        if (!m.na().isEmpty() && gedaanIn(p, q.id(), m.doel())) {
            Z11Verhaal.doe(p, m.na());
        }
    }

    /** The walking spots of the data: the next one (any order) when you stand there. */
    private static boolean opPlekken(ServerPlayer p) {
        for (Z11VerhaalPlekken.MeldPlek m : Z11VerhaalPlekken.MELD) {
            if (!m.soort().equals("loop")) {
                continue;
            }
            Quest q = wachtend(p, m.doel());
            if (q == null || !q.id().equals(m.quest()) || !open(p, m)) {
                continue;
            }
            int straal = m.straal() > 0 ? m.straal() : Z11VerhaalPlekken.POI_STRAAL;
            for (int i = 0; i < m.plekken().size(); i++) {
                if (!gehad(p, sleutel(q, m, i)) && bij(p, m.plekken().get(i), straal)) {
                    plek(p, q, m, i, null);
                    return true;
                }
            }
        }
        return false;
    }

    // ---- the four ring settings -------------------------------------------------------------------------------------------------------

    /** A click on the empty setting of gate n: with the ring of its Vinger the wall's scene (the gate opens at its end), without it the line where it is. */
    static void vatting(ServerPlayer p, int n) {
        String ring = Z11Ids.RINGEN.get(n - 1), doel = Z11Ids.MELD + ":ring" + n;
        if (!Keizersringen.heeft(p, ring)) {
            if (probeer(p, "vatting_" + n, 60)) {
                Praat.scene(p, Z11Verhaal.SLEUTEL, List.of(new Praat.Regel(null, "vadsrijk.npc.verteller", Z11Verhaal.Z + "ring.geen." + n)));
            }
            return;
        }
        if (!wachtOp(p, doel)) {
            if (probeer(p, "vatting_" + n, 60)) {
                Z11Verhaal.zeg(p, "ring.lijn", ChatFormatting.GRAY);
            }
            return;
        }
        if (!Z11Verhaal.staatInRij(p, "ringpoort" + n) && probeer(p, "ringpoort" + n, 200)) {
            Z11Verhaal.speel(p, "ringpoort" + n);
        }
    }

    // ---- what other slices report -----------------------------------------------------------------------------------------------------

    static void gemeld(ServerPlayer p, String soort, String waarde) {
        if (soort.equals(Z11Ids.MELD_SPEL)) {
            spel(p).putBoolean(waarde, true);
            Spelers.opgeslagen(p);
            for (Map.Entry<String, String[]> e : SPEL.entrySet()) {   // (a game played: the story's step of that game counts)
                if (waarde.equals(e.getValue()[0] + ":gespeeld") && wachtOp(p, Z11Ids.MELD + ":" + e.getKey())) {
                    meld(p, e.getKey());
                }
            }
            return;
        }
        if (!soort.equals(Z11Ids.MELD)) {
            return;
        }
        switch (waarde) {
            case "raid_klaar" -> raidKlaar(p);
            case "finale_klaar" -> {
                Z11Verhaal.vlag(p, Z11Ids.VLAG_KEIZER, null);   // (the finale sets them; a net for a stand-in or a robot)
                Z11Verhaal.vlag(p, Z11Ids.VLAG_SCHAAL_VOL, null);
            }
            case "ring1", "ring2", "ring3", "ring4" -> Z11Verhaal.vlag(p, Z11Ids.poortVlag(waarde.charAt(4) - '0'), null);
            case "pomp_leeg" -> Z11Verhaal.golf(p, 1);
            case "stilte" -> Z11Verhaal.golf(p, 2);
            case "kleur_open" -> Z11Verhaal.golf(p, 3);
            case "kazerne_open" -> Z11Verhaal.golf(p, 4);
            case "eerste_kom" -> {
                Z11Vondsten.vindGeheim(p, "zone11_geheim_eerste_kom");
                Quest q = Quests.van("zone11_r4_6_eerste_kom");
                if (q != null && Questlog.actief(p, q.id()) && Questlog.allesKlaar(p, q)) {   // (the secret quest has no one to hand in to)
                    Questlog.voltooi(p, q);
                    QuestMotor.doeActie(p, q.actieKlaar(), null);
                    Z11Verhaal.zeg(p, "eerste_kom.kruimel", ChatFormatting.LIGHT_PURPLE);
                }
            }
            case "aanvraag_een" -> Z11Vondsten.vindGeheim(p, "zone11_geheim_aanvraag_een");
            default -> {
            }
        }
    }

    /** What you played ("geefronde:ster" -> true): the Verkenningsboek. */
    static CompoundTag spel(ServerPlayer p) {
        CompoundTag d = Spelers.data(p).extra("zone11verhaal");
        if (!(d.get("spel") instanceof CompoundTag t)) {
            CompoundTag n = new CompoundTag();
            d.put("spel", n);
            return n;
        }
        return t;
    }

    static void questKlaar(ServerPlayer p, String quest) {
        switch (quest) {
            case "hq01_welkom" -> Z11Pluiskoek.geef(p, false);   // (Kok Knapperkorst: "Hier, een warme pluiskoek.")
            case "zone11_r2_4_leidingen" -> {
                for (int i = 1; i <= 3; i++) {
                    Z11Stand.zetSchakelaar(p, "zone11_moestuin_" + i, true);
                }
                Z11Verhaal.zeg(p, "moestuinen", ChatFormatting.GREEN);
            }
            // r1_7: was it your own steentje (Bikkel gave you one at the end of zone 10, VERHAAL11 4.0)?
            case "zone11_r1_7_steentje" -> Z11Verhaal.zeg(p, Questlog.klaar(p, Z11Ids.NA_LUIK) ? "steentje.met" : "steentje.zonder", ChatFormatting.YELLOW);
            default -> {
            }
        }
    }

    /** The first clear of Het Hof van Nooitgenoeg (the raid's meld, or its flag; also the stand-in): flag, title, the three scenes. */
    static void raidKlaar(ServerPlayer p) {
        Z11Verhaal.vlag(p, Z11Ids.VLAG_RAID, null);
        if (Z11Verhaal.heeft(Z11Ids.ACTIE_RAID)) {
            raidBoekhouding(p);   // (the raid slice asks the three scenes itself, one by one, also after a logout: zone11_scene:piepvel_vrij ...)
            return;
        }
        if (!gehad(p, "raid_scenes")) {
            raidBoekhouding(p);
            Z11Verhaal.speel(p, "piepvel_vrij");
            Z11Verhaal.speel(p, "vijf_vingers");
            Z11Verhaal.speel(p, "troondeur");
        }
    }

    /** The raid's first clear, once: the advancement and the title (also when the raid slice plays the three scenes itself). */
    static void raidBoekhouding(ServerPlayer p) {
        if (eenmalig(p, "raid_scenes")) {
            GuhAdvancements.grant(p, "vr_zone11_raid");
            Z11Verhaal.titel(p, "vr_deurenopener");
        }
    }

    // ---- NPC clicks -------------------------------------------------------------------------------------------------------------------

    static boolean klikVoor(ServerPlayer p, RijkGuh g) {
        String id = g.npcId();
        String def = g instanceof Z11Guh z ? z.defId() : id;
        if (id.startsWith("zone11_") && !Z11Zicht.aanwezig(p, def)) {
            return true;   // (not there for you)
        }
        for (Z11VerhaalPlekken.MeldPlek m : Z11VerhaalPlekken.MELD) {   // a meld at this person (data)
            if (!m.soort().equals("npc") || !m.plekken().contains(id)) {
                continue;
            }
            Quest q = wachtend(p, m.doel());
            if (q == null || !q.id().equals(m.quest()) || !open(p, m)) {
                continue;
            }
            for (int i = 0; i < m.plekken().size(); i++) {
                if (m.plekken().get(i).equals(id) && !gehad(p, sleutel(q, m, i))) {
                    plek(p, q, m, i, g);
                    return true;
                }
            }
        }
        if (id.equals("z5_mientje") && Questlog.klaar(p, "zone11_r1_5_oma_plooi") && eenmalig(p, "mientje_n")) {
            Z11Verhaal.zegt(p, id, "mientje.n");   // (r1_5: her grandmother eats again; Mientje in Hoogvads knows)
        }
        if (!id.startsWith("zone11_")) {
            return false;
        }
        if (id.equals("zone11_fluister") && wachtOp(p, Z11Ids.MELD + ":raid_klaar") && !Z11Verhaal.heeft(Z11Ids.ACTIE_RAID)) {
            raidStand(p);   // (no raid slice in this tree: a stand-in)
            return true;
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
            if (!q.id().startsWith("zone11_")) {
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
            Praat.scene(p, Z11Verhaal.SLEUTEL, sprekers == null ? List.of(new Praat.Regel(g, "", NpcDef.gedagKey(id, p.getRandom())))
                    : QuestMotor.regels(p, g, sprekers, q.sleutel() + ".praat." + id + "."));
            return true;
        }
        if (wacht == null) {
            return false;
        }
        for (Quest o : Quests.alle().values()) {   // (a quest of this person to take: offered, even while another of his runs)
            if (o.gever().equals(id) && !o.auto() && o.id().startsWith("zone11_") && Questlog.beschikbaar(p, o)) {
                bied(p, g, o);
                return true;
            }
        }
        for (Quest q : Questlog.actieve(p)) {
            if (q != wacht && q.inleveren().equals(id) && Questlog.allesKlaar(p, q)) {
                return false;   // (something else to hand in here first)
            }
        }
        if (wacht.gever().equals(id) || wacht.inleveren().equals(id)) {
            QuestStap s = QuestStap.van(p, wacht);
            Praat.scene(p, Z11Verhaal.SLEUTEL, List.of(new Praat.Regel(g, "", wacht.sleutel() + ".bezig"), new Praat.Regel(g, "", QuestStap.P + "hint", s.wat(), s.waar())));
        } else {
            Praat.scene(p, Z11Verhaal.SLEUTEL, List.of(new Praat.Regel(g, "", NpcDef.gedagKey(id, p.getRandom()))));
        }
        return true;
    }

    /** Offer a quest on our own question screen (QuestMotor's is busy with the quest that runs): yes takes it. */
    private static void bied(ServerPlayer p, RijkGuh g, Quest q) {
        List<Praat.Regel> l = new ArrayList<>(QuestMotor.regels(p, g, q.aanbod(), q.sleutel() + ".aanbod."));
        Z11Keuze.vraag(p, l, 0, new Z11Keuze.Keus(q.hoofd() ? "vadsrijk.npc.optie.hoofd" : "vadsrijk.npc.optie.ja", x -> {
            if (Questlog.status(x, q.id()) == 0 && Questlog.beschikbaar(x, q)) {
                Questlog.neemAan(x, q);
                QuestMotor.doeActie(x, q.actieAanname(), null);
            }
        }), new Z11Keuze.Keus("vadsrijk.npc.optie.later", x -> {
        }));
    }

    /** What a talk step hands you. */
    private static void bijPraat(ServerPlayer p, Quest q, String npc) {
        if ((q.id() + "/" + npc).equals(Z11Ids.HOOFD.get(16) + "/zone11_krabbel")) {
            Z11Pluiskoek.geef(p, false);   // (Krabbel "found" it: it was in your bag all along; a new one only if it is not there)
        }
    }

    /** After a ring, the raid or the finale: the new lines, two times out of three. */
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
        Praat.scene(p, Z11Verhaal.SLEUTEL, List.of(new Praat.Regel(g, "", k)));
        return true;
    }

    /** The keys of the "after" lines this player may hear from this NPC. */
    static List<String> naRegels(ServerPlayer p, String id) {
        List<String> l = new ArrayList<>();
        for (int n = 1; n <= 4; n++) {
            if (Z11Stand.vrij(p, n)) {
                voeg(l, Z11Verhaal.Z + "na.ring" + n + "." + id + ".");
            }
        }
        if (Z11Zicht.naRaid(p)) {
            voeg(l, Z11Verhaal.Z + "na.raid." + id + ".");
        }
        if (Questlog.vlag(p, Z11Ids.VLAG_KEIZER)) {
            voeg(l, Z11Verhaal.Z + "na.klaar." + id + ".");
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

    /** VERHAAL11 4.0: one extra line for who saw more of the continent (once, in chat, never needed); Kaarsvet's first words by boat or flap. */
    private static void extra(ServerPlayer p, String id) {
        if (id.equals("zone11_kaarsvet") && Questlog.status(p, Z11Ids.HOOFD.get(0)) == 0 && eenmalig(p, "kaarsvet_ab")) {
            Z11Verhaal.zeg(p, Questlog.klaar(p, Z11Ids.NA_BOOT) ? "kaarsvet.a" : "kaarsvet.b", ChatFormatting.GOLD);
        }
        String k = switch (id) {
            case "zone11_kaarsvet" -> Questlog.klaar(p, Z11Ids.NA_LUIK) ? "kaarsvet_steentje" : null;
            case "zone11_opa_zucht" -> Questlog.vlag(p, nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids.VLAG_ELF) ? "opa_ridder" : null;
            case "zone11_pikhouweel" -> Questlog.vlag(p, nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids.VLAG_KERKER_KLAAR) ? "pikhouweel_mijn" : null;
            case "zone11_stoffer" -> zone9Af(p) ? "stoffer_boek" : null;
            case "zone11_raclette" -> Questlog.vlag(p, nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids.VLAG_BRIE_OM) ? "raclette_brie" : null;
            case "zone11_halloumi" -> Keizersringen.heeft(p, "wijsvinger") ? "halloumi_wijsneus" : null;
            default -> null;
        };
        if (k != null && eenmalig(p, "extra_" + k)) {
            Z11Verhaal.zegt(p, id, "extra." + k);
        }
    }

    private static boolean zone9Af(ServerPlayer p) {
        try {
            return nl.juiced.guhs.feature.vadsrijk.zone9.Z9Stand.alle(p);
        } catch (RuntimeException | LinkageError ex) {
            return false;
        }
    }

    // ---- areas ------------------------------------------------------------------------------------------------------------------------

    static void gebied(ServerPlayer p, String gebied) {
        if (!gebied.startsWith("zone11_")) {
            return;
        }
        Tips.toon(p, "vadsrijk.npc.tip.zone11_drie");
        if (gebied.equals("zone11_grauwhoven") && eenmalig(p, "grauwhoven")) {
            Praat.scene(p, Z11Verhaal.SLEUTEL, List.of(new Praat.Regel(null, "vadsrijk.npc.verteller", Z11Verhaal.Z + "grauwhoven")));
        }
        if (Z11Ids.DORPEN.contains(gebied) && Z11Stand.vrij(p, 1) && BEGROET.computeIfAbsent(p.getUUID(), u -> java.util.concurrent.ConcurrentHashMap.newKeySet()).add(gebied)) {
            Z11Verhaal.zeg(p, "begroeting", ChatFormatting.GOLD);
        }
    }

    // ---- the ticker --------------------------------------------------------------------------------------------------------------------

    static void tick(MinecraftServer server) {
        long t = server.getTickCount();
        if (t % 10 != 7) {
            return;
        }
        ServerLevel sl = Vadsrijk.level(server);
        if (sl == null) {
            return;
        }
        if (t % 20 == 7) {
            setTags(sl);
        }
        for (ServerPlayer p : sl.players()) {
            if (p.isSpectator()) {
                continue;
            }
            if (t % 100 == 7) {
                langzaam(p);   // (also outside the Keizerrijk: the raid and the finale copies lie far away, Knuffelkamp, the pluiskoek)
            }
            if (!Z11VerhaalPlekken.keizerrijk(p.getX(), p.getY(), p.getZ()) && !Questlog.actief(p, Z11Ids.HOOFD.get(17))
                    || RijkScenes.bezig(p) || Z11Verhaal.bezig(p)) {
                continue;
            }
            stap(p, sl);
        }
    }

    /** The two-set figures carry their set tag whatever made them (our Z11Guh tags itself; a cast figure of the wezens slice gets it here). */
    static void setTags(ServerLevel sl) {
        for (String id : Z11Zicht.SET.keySet()) {
            RijkGuh g = Npcs.levend(sl, id);
            String tag = Z11Zicht.setTag(id);
            if (g != null && tag != null && !g.entityTags().contains(tag)) {
                g.addTag(tag);
            }
        }
    }

    /** Every 5 s: the nets (flags of a quest that was pushed through, the waves, the raid's scenes, hq18, the pluiskoek). */
    static void langzaam(ServerPlayer p) {
        Z11Pluiskoek.netten(p);
        if (Praat.bezig(p) || Z11Verhaal.bezig(p) || !Z11Zicht.kaarsvet(p)) {
            return;
        }
        if (Questlog.status(p, Z11Ids.HOOFD.get(0)) != 0) {
            Z11Verhaal.vlag(p, Z11Ids.VLAG_BINNEN, null);
        }
        for (int n = 1; n <= 4; n++) {
            if (!Z11Stand.poortOpen(p, n) && gedaanIn(p, RING_QUEST[n], Z11Ids.MELD + ":ring" + n) && !Z11Verhaal.staatInRij(p, "ringpoort" + n)) {
                Z11Verhaal.vlag(p, Z11Ids.poortVlag(n), null);
            }
            if (!Z11Stand.vrij(p, n) && gedaanIn(p, GOLF_QUEST[n], Z11Ids.MELD + ":" + GOLF_MELD[n]) && !Z11Verhaal.staatInRij(p, "grauw_weg_" + n)) {
                Z11Verhaal.golf(p, n);
                return;
            }
            if (!Questlog.vlag(p, Z11Ids.restgrauwVrij(n)) && ringAf(p, n)) {
                Z11Stand.zet(p, Z11Ids.restgrauwVrij(n), true);
            }
        }
        if ((Questlog.vlag(p, Z11Ids.VLAG_RAID) || Spelers.data(p).extra(Z11Ids.RAID_DATA).getBooleanOr("clear", false)) && !gehad(p, "raid_scenes")) {
            raidKlaar(p);
            return;
        }
        if ((Questlog.vlag(p, Z11Ids.VLAG_RAID) || Spelers.data(p).extra(Z11Ids.RAID_DATA).getBooleanOr("clear", false)) && wil(p, Z11Ids.MELD + ":raid_klaar")) {
            meld(p, "raid_klaar");
        }
        if (Questlog.vlag(p, Z11Ids.VLAG_KEIZER) && wil(p, Z11Ids.MELD + ":finale_klaar")) {
            meld(p, "finale_klaar");
        }
        Quest thuis = Quests.van(Z11Ids.HOOFD.get(17));
        if (thuis != null && Questlog.klaar(p, Z11Ids.HOOFD.get(16)) && Questlog.status(p, thuis.id()) == 0) {
            Questlog.neemAan(p, thuis);   // (hq17's "start:" was missed: a logout at the hand-in)
            QuestMotor.doeActie(p, thuis.actieAanname(), null);
            return;
        }
        for (String[] s : new String[][] {{"vahoegje", "vahoegje_groot"}, {"vleugels", "vleugels"}}) {
            if (wachtOp(p, Z11Ids.MELD + ":" + s[0]) && !Z11Verhaal.staatInRij(p, s[1]) && probeer(p, "net_" + s[1], 1200)) {
                Z11Verhaal.finaleScene(p, s[1]);
                return;
            }
        }
        Z11Verhaal.finaleNet(p);
        if (Questlog.klaar(p, Z11Ids.HOOFD.get(17)) && !Questlog.vlag(p, Z11Ids.VLAG_KLAAR)) {
            Z11Verhaal.klaar(p);
            return;
        }
        Z11Vondsten.netten(p);
    }

    /** Are all quests of ring n done (its four main quests and its side quests)? Then its last grey corner turns too. */
    static boolean ringAf(ServerPlayer p, int n) {
        for (int i = (n - 1) * 4; i < n * 4; i++) {
            if (!Questlog.klaar(p, Z11Ids.HOOFD.get(i))) {
                return false;
            }
        }
        for (String q : Z11Ids.ZIJ) {
            if (Z11Ids.ringVanZij(q) == n && Quests.van(q) != null && !Questlog.klaar(p, q)) {
                return false;
            }
        }
        return true;
    }

    /** One check of everything zone 11's story does for this player (also called by the tests and the quest robot). */
    static void stap(ServerPlayer p, ServerLevel sl) {
        if (eenmalig(p, "aankomst")) {
            Z11Verhaal.zeg(p, "aankomst", ChatFormatting.GOLD);
        }
        if (Z11VerhaalPlekken.zone11(p.getX(), p.getY(), p.getZ()) && eenmalig(p, "burcht")) {
            Z11Verhaal.zeg(p, "burcht", ChatFormatting.GRAY);
        }
        gebiedNet(p);
        plekken(p);
        verhaal(p, sl);
        Z11Vondsten.zoekAlles(p, sl);
    }

    /** A "go to area x" step while you stand in it already (kern only reports ENTERING an area; Questlog.neemAan counts only at accepting). */
    private static void gebiedNet(ServerPlayer p) {
        Z11WereldPlekken.Gebied g = Z11WereldPlekken.gebied(p.getX(), p.getY(), p.getZ());
        if (g != null && wachtOp(p, g.id())) {
            Questlog.tel(p, Quest.Doel.Type.GEBIED, d -> d.doel().equals(g.id()), 1);
            Questlog.kijkLive(p);
        }
        if (wachtOp(p, "zone10_onderdak")) {
            var o = nl.juiced.guhs.feature.vadsrijk.kern.Gebieden.op(p.getX(), p.getY(), p.getZ());
            if (o != null && o.id().equals("zone10_onderdak")) {
                Questlog.tel(p, Quest.Doel.Type.GEBIED, d -> d.doel().equals("zone10_onderdak"), 1);
            }
        }
    }

    /** GEBIED "poi:zone11_*": in story order, with their own radius. */
    static void plekken(ServerPlayer p) {
        for (Quest q : Questlog.actieve(p)) {
            for (int i = 0; i < q.doelen().size(); i++) {
                Quest.Doel d = q.doelen().get(i);
                if (Questlog.doelKlaar(p, q, i)) {
                    continue;
                }
                if (d.type() == Quest.Doel.Type.GEBIED && d.doel().startsWith("poi:zone11_")) {
                    String poi = d.doel().substring(4);
                    if (bij(p, poi, Z11VerhaalPlekken.POI_STRAAL + 1)) {
                        Questlog.tel(p, d.type(), x -> x == d, 1);
                        Questlog.kijkLive(p);
                    }
                }
                break;
            }
        }
    }

    /** Story moments at spots, and the stand-ins for the other slices. */
    static void verhaal(ServerPlayer p, ServerLevel sl) {
        if (Z11Keuze.open(p) && Praat.bezig(p)) {
            return;
        }
        boolean vrij = !Praat.bezig(p);
        String M = Z11Ids.MELD + ":";
        if (vrij && opPlekken(p)) {
            return;
        }
        // hq04: the feast starts when you stand on the square
        Quest feest = Quests.van(Z11Ids.HOOFD.get(3));
        if (vrij && feest != null && Questlog.actief(p, feest.id()) && Questlog.doelKlaar(p, feest, 1) && !Questlog.doelKlaar(p, feest, 2) && eenmalig(p, "deelfeest")) {
            Z11Verhaal.speel(p, "deelfeest");
            return;
        }
        spelen(p);
        bazen(p);
        // the raid and the finale (their own slices; stand-ins without them)
        if (wachtOp(p, M + "raid_klaar") && !Z11Verhaal.heeft(Z11Ids.ACTIE_RAID) && bij(p, "zone11_raid_ingang", 6) && probeer(p, "raid", 200)) {
            raidStand(p);
        }
        if (wachtOp(p, M + "finale_klaar") && bij(p, "zone11_finale_ingang", 6) && probeer(p, "finale", 600)) {
            if (Z11Verhaal.heeft(Z11Ids.ACTIE_FINALE)) {
                Z11Verhaal.doe(p, Z11Ids.ACTIE_FINALE + ":start");
            } else {
                Z11Verhaal.zeg(p, "stand.finale", ChatFormatting.GRAY);
                Z11Verhaal.vlag(p, Z11Ids.VLAG_KEIZER, null);
                Z11Verhaal.vlag(p, Z11Ids.VLAG_SCHAAL_VOL, null);
                meld(p, "finale_klaar");
            }
            return;
        }
        // hq18: ride down to Kamp Laatste Tree, then Vahoegnir carries you west
        if (wachtOp(p, M + "rit") && bij(p, "zone11_laatste_tree", 14)) {
            meld(p, "rit");
        }
        if (vrij && wachtOp(p, M + "bloeiwegen") && bij(p, "zone11_laatste_tree", 16) && !Z11Verhaal.staatInRij(p, "bloeiwegen") && probeer(p, "bloeiwegen", 1200)) {
            Z11Verhaal.finaleScene(p, "bloeiwegen");
            return;
        }
        // r4_6 (secret, no giver): it starts when you find the little hollow under the bottom tread
        Quest kom = Quests.van("zone11_r4_6_eerste_kom");
        if (kom != null && Questlog.status(p, kom.id()) == 0 && Questlog.beschikbaar(p, kom) && bij(p, "zone11_eerste_kom", 6)) {
            Questlog.neemAan(p, kom);
        }
        Z11Vondsten.plekjes(p);
        uitkijken(p);
    }

    /** The raid without its slice: Fluister lets it count. */
    private static void raidStand(ServerPlayer p) {
        Z11Verhaal.zeg(p, "stand.raid", ChatFormatting.GRAY);
        Z11Verhaal.vlag(p, Z11Ids.VLAG_RAID, null);
        meld(p, "raid_klaar");
    }

    /** The games of the slice spelen: with it, its start at the spot (and a resident helps after 3 minutes); without it, a stand-in there. */
    private static void spelen(ServerPlayer p) {
        boolean spel = Z11Verhaal.heeft(Z11Ids.ACTIE_SPEL);
        for (Map.Entry<String, String[]> e : SPEL.entrySet()) {
            String doel = Z11Ids.MELD + ":" + e.getKey(), naam = e.getValue()[0], poi = e.getValue()[1];
            if (!wachtOp(p, doel)) {
                continue;
            }
            spelOp(p, spel, naam, poi, () -> meld(p, e.getKey()));
        }
        for (Quest q : Questlog.actieve(p)) {   // (side quests that ask a game's own meld)
            for (int i = 0; i < q.doelen().size(); i++) {
                if (Questlog.doelKlaar(p, q, i)) {
                    continue;
                }
                Quest.Doel d = q.doelen().get(i);
                if (d.type() == Quest.Doel.Type.MELD && d.doel().startsWith(Z11Ids.MELD_SPEL + ":") && q.id().startsWith("zone11_")) {
                    String waarde = d.doel().substring(Z11Ids.MELD_SPEL.length() + 1);
                    String naam = waarde.substring(0, waarde.indexOf(':'));
                    BlockPos b = QuestPlek.pos(p.level() instanceof ServerLevel sl ? sl : null, d.plek());
                    if (b != null) {
                        String poi = "spel_" + naam;
                        Z11VerhaalPlekken.POI.putIfAbsent(poi, b);
                        spelOp(p, spel, naam, poi, () -> {
                            NpcApi.meld(p, Z11Ids.MELD_SPEL, waarde);
                            if (waarde.endsWith(":ster")) {
                                NpcApi.meld(p, Z11Ids.MELD_SPEL, naam + ":gespeeld");
                            }
                        });
                    }
                }
                break;
            }
        }
    }

    private static void spelOp(ServerPlayer p, boolean spel, String naam, String poi, Runnable telt) {
        if (spel) {
            if (!bij(p, poi, 14)) {
                return;
            }
            if (probeer(p, "spel_" + naam, 1200)) {
                Z11Verhaal.doe(p, Z11Ids.ACTIE_SPEL + ":" + naam);
            }
            int n = NET.computeIfAbsent(p.getUUID(), k -> new HashMap<>()).merge(naam, 1, Integer::sum);
            if (n < HULP) {
                return;
            }
            Z11Verhaal.zeg(p, "hulp", ChatFormatting.GRAY);
        } else {
            if (!bij(p, poi, 7)) {
                return;
            }
            Z11Verhaal.zeg(p, "stand." + naam, ChatFormatting.GRAY);
        }
        NET.getOrDefault(p.getUUID(), new HashMap<>()).remove(naam);
        telt.run();
    }

    /** The field bosses: with the wezens slice its call at the arena; without it, a stand-in there. */
    private static void bazen(ServerPlayer p) {
        for (Map.Entry<String, String[]> e : BAZEN.entrySet()) {
            String doel = Z11Ids.MELD + ":" + e.getKey();
            if (!wachtOp(p, doel)) {
                continue;
            }
            String[] b = e.getValue();
            boolean wezens = BuiltInRegistries.ENTITY_TYPE.containsKey(Identifier.parse("guhs:vr_zone11_baas_" + b[0])) && Z11Verhaal.heeft(Z11Ids.ACTIE_VELDBAAS);
            if (wezens) {
                if (bij(p, b[1], 40) && probeer(p, "baas_" + b[0], 1200)) {
                    Z11Verhaal.doe(p, Z11Ids.ACTIE_VELDBAAS + ":" + b[0]);
                }
            } else if (bij(p, b[1], 20)) {
                Z11Verhaal.zeg(p, "stand." + b[2], ChatFormatting.GRAY);
                meld(p, e.getKey());
            }
        }
    }

    /** The lookouts (kern panorama + the book): De Duimtoren after hq16, the throne balcony after the finale; the palace roof shows the breathing ridge. */
    static void uitkijken(ServerPlayer p) {
        for (String id : Z11VerhaalPlekken.UITKIJK_IDS) {
            if (id.equals("zone11_duimtoren") && !Questlog.klaar(p, Z11Ids.HOOFD.get(15)) || id.equals("zone11_troonbalkon") && !Questlog.klaar(p, Z11Ids.HOOFD.get(16))) {
                continue;
            }
            BlockPos b = Z11VerhaalPlekken.poi(id);
            if (b != null && NpcHaken.bij(p, b, 6, 6) && Spelers.data(p).gezien.add("vr_w_uitkijk_" + id)) {
                Uitkijken.panorama(p, new WereldPlekken.Uitkijk(id, b));
                if (id.equals("zone11_paleisdak")) {
                    Z11Vondsten.vindGeheim(p, "zone11_geheim_kam_ademt");
                }
                if (Z11VerhaalPlekken.UITKIJK_IDS.stream().allMatch(u -> Spelers.data(p).gezien.contains("vr_w_uitkijk_" + u))) {
                    GuhAdvancements.grant(p, "vr_zone11_uitkijken_alle");
                }
                return;
            }
        }
    }

    /** (the quest robot) What a player clicks at the spot: done at once when he stands there. */
    private static void robot(ServerPlayer p) {
        for (Z11VerhaalPlekken.MeldPlek m : Z11VerhaalPlekken.MELD) {
            if (!m.soort().equals("klik")) {
                continue;
            }
            for (Map.Entry<String, BlockPos> e : missend(p, m.doel()).entrySet()) {
                if (NpcHaken.bij(p, e.getValue(), 4, 6)) {
                    klikPlek(p, m.doel(), e.getKey());
                    Z11Keuze.losOp(p);
                    return;
                }
            }
        }
        for (int n = 1; n <= 4; n++) {
            if (wachtOp(p, Z11Ids.MELD + ":ring" + n) && bij(p, "zone11_vatting_" + n, 4)) {
                if (!Keizersringen.heeft(p, Z11Ids.RINGEN.get(n - 1))) {
                    Keizersringen.geef(p, Z11Ids.RINGEN.get(n - 1));   // (the robot plays the zones in order; the ring came from a raid it did not play)
                }
                vatting(p, n);
            }
        }
    }

    /** (dev/tests) */
    static void vergeet(ServerPlayer p) {
        for (String m : new String[] {SCHATTEN, GEGEVEN, BRIEVEN, GEHEIM, BRIEFJES, "zone11_offerschaal"}) {
            Questlog.data(p).remove(m);
        }
        for (Z11VerhaalPlekken.Vondst v : Z11VerhaalPlekken.VONDSTEN.values()) {
            Questlog.data(p).remove("zone11_v_" + v.soort());
            if (v.doel().startsWith("teller:")) {
                Questlog.data(p).remove(v.doel().substring(7));
            }
        }
        for (String id : Z11VerhaalPlekken.UITKIJK_IDS) {
            Spelers.data(p).gezien.remove("vr_w_uitkijk_" + id);
        }
        Spelers.data(p).extra.remove("zone11verhaal");
        vergeetBij(p);
        BEGROET.remove(p.getUUID());
        Z11Keuze.vergeet(p);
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

    /** (tests) A line in chat for the dev command "stap". */
    static Component tekst(String key) {
        return Component.translatable(key);
    }
}
