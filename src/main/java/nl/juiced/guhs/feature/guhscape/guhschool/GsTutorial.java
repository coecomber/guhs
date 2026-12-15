package nl.juiced.guhs.feature.guhscape.guhschool;

import static nl.juiced.guhs.feature.guhscape.guhschool.GsTT.T;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsSpelerData;
import nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtData;
import nl.juiced.guhs.feature.guhscape.gevecht.GsUitrusting;
import nl.juiced.guhs.feature.guhscape.gevecht.GsVak;
import nl.juiced.guhs.feature.guhscape.mob.GsMonsterEntity;
import nl.juiced.guhs.feature.guhscape.mob.GsMonsterSoort;
import nl.juiced.guhs.feature.guhscape.quest.GsQuest;
import nl.juiced.guhs.feature.guhscape.quest.GsQuestBeloning;
import nl.juiced.guhs.feature.guhscape.quest.GsQuestStatus;
import nl.juiced.guhs.feature.guhscape.quest.GsQuests;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;
import nl.juiced.guhs.feature.guhscape.skill.bos.GsVisplek;
import nl.juiced.guhs.feature.guhscape.skill.dorp.DorpSpelerData;
import nl.juiced.guhs.feature.guhscape.skill.dorp.Landbouw;

/**
 * Guhs 1.14 Guhscape, golf 3: <b>the Guhschool tutorial as a quest</b> (script: guhscape/verhaal/GUHSCHOOL.md). One quest "De Guhschool"
 * ({@link #ID}, 0 quest points) in the quest system of agent quests: its step number is the STATION (1..19, the island's route), and every
 * station has a tick list of {@link Stap}s. The tracker (box + minimap arrow + glowing marker) shows the station, its list and points at
 * the guide first, then at the anchor of the first open step.
 * <ul>
 *   <li>Start: "Rondleiding volgen" on the welcome board ({@link #start}); "Overslaan" ({@link #overslaan}) hides the quest (skipped) and
 *   gives the starter kit; the boat ({@link #afronden}) finishes it.</li>
 *   <li>A step ticks off on a REAL action, checked every game tick ({@link #tick}) and right after every report ({@link #meld}): items in
 *   the 28 slots, XP gained since the station began (the skills of the other slices give XP as usual), the tab the client has open
 *   ({@link #tab}), and small reports ("meldingen") from listening hooks: {@code eten} (GsInventaris.eetHaak), {@code camera},
 *   {@code zoom}, {@code rechtsklik.<gids>} (the client), {@code onderzoek.<gids>}, {@code obstakel.<id>} (Behendigheid), {@code kraam.*}
 *   / {@code kist.*} (Dieverij), {@code val.gezet} (Jagen), and the tutorial's own stand-in actions (oefenpop, schietschijf, spreuk,
 *   altaar, kruidenbedje: {@link GsTutorialPlekken}).</li>
 *   <li>A station's other steps count only after its "praten" step (the guide hands out what you need in that conversation); when all
 *   steps are done, the guide says its closing line and the next station begins ({@link #begin}: counters reset, XP baselines taken).</li>
 * </ul>
 * Combat, prayer, bow and magic steps use temporary rules (marked {@code TODO gevecht}) until the combat slice is merged.
 */
public final class GsTutorial {
    public static final String ID = "guhschool";

    /** One check of a step (server side). */
    @FunctionalInterface
    public interface Check {
        boolean ok(ServerPlayer p);
    }

    /**
     * One step of a station: id ({@code <station>.<stap>}, GUHSCHOOL.md), the tracker line, when it is done, where the arrow points
     * (null = the guide) and what the guide says when it ticks off (null = nothing).
     */
    public record Stap(String id, Component tekst, Check check, @Nullable Function<ServerPlayer, GsQuest.Doel> doel, @Nullable Component reactie) {
    }

    /** One station: id (= GsGuhschoolData.STATION_ID), its guide, the steps (the first is always "praten"), the guide's closing line. */
    public record Station(String id, String gids, List<Stap> stappen, @Nullable Component klaar) {
        public Component naam() {
            return Component.translatable("gui.guhs.guhscape.guhschool.station." + id);
        }
    }

    /** The open tab per player (0..8), as the client reported it ({@link #tab}). */
    private static final Map<UUID, Integer> TAB = new ConcurrentHashMap<>();
    /** Every report key a station can count (reset when a station begins). */
    static final List<String> MELDINGEN = new ArrayList<>();
    private static List<Station> stations = List.of();

    private GsTutorial() {
    }

    // =====================================================================================================================
    // registering
    // =====================================================================================================================

    /** Once at start-up (GsGuhschool.register): the stations and the quest (registered before the town's quests: top of the list). */
    static void registreer() {
        stations = GsTutorialStations.maak();
        GsQuests.registreer(new GsTutorialQuest());
    }

    public static List<Station> stations() {
        return stations;
    }

    /** Station n (1-based), or null. */
    @Nullable
    public static Station station(int n) {
        return n >= 1 && n <= stations.size() ? stations.get(n - 1) : null;
    }

    /** The station number of a guide (1-based), 0 = not a guide of the route. */
    public static int stationVan(String gids) {
        for (int i = 0; i < stations.size(); i++) {
            if (stations.get(i).gids().equals(gids)) {
                return i + 1;
            }
        }
        return 0;
    }

    // =====================================================================================================================
    // checks (used by GsTutorialStations)
    // =====================================================================================================================

    static Check meld(String sleutel) {
        return meld(sleutel, 1);
    }

    /** At least {@code n} reports of {@code sleutel} since the station began. */
    static Check meld(String sleutel, int n) {
        if (!MELDINGEN.contains(sleutel)) {
            MELDINGEN.add(sleutel);
        }
        return p -> GsQuests.teller(p, ID, "m." + sleutel) >= n;
    }

    /** At least {@code n} of these items together (ids without a namespace are guhs:). */
    static Check items(int n, String... ids) {
        return p -> {
            int som = 0;
            for (String id : ids) {
                Item it = item(id);
                if (it != null) {
                    som += GsInventaris.aantal(p, it);
                }
            }
            return som >= n;
        };
    }

    /** XP gained in this skill since the station began. */
    static Check xp(GsSkill s) {
        return p -> GsSkills.tienden(p, s) > GsQuests.teller(p, ID, "xp." + s.id());
    }

    /** The client has this tab open. */
    static Check tab(int t) {
        return p -> TAB.getOrDefault(p.getUUID(), -1) == t;
    }

    static Check of(Check... checks) {
        return p -> {
            for (Check c : checks) {
                if (c.ok(p)) {
                    return true;
                }
            }
            return false;
        };
    }

    static Check en(Check... checks) {
        return p -> {
            for (Check c : checks) {
                if (!c.ok(p)) {
                    return false;
                }
            }
            return true;
        };
    }

    /** One of these items is worn in this slot of the equipment (agent gevecht). */
    static Check gedragen(GsVak vak, String... ids) {
        return p -> {
            ItemStack st = GsGevechtData.van(p).vak(vak);
            for (String id : ids) {
                Item it = item(id);
                if (it != null && st.is(it)) {
                    return true;
                }
            }
            return false;
        };
    }

    /** This item cannot be worn at all (or does not exist): then a step about wearing it falls back to another rule. */
    static Check nietDraagbaar(String id) {
        return p -> {
            Item it = item(id);
            return it == null || !GsUitrusting.draagbaar(new ItemStack(it));
        };
    }

    /** At least one prayer is on (agent gevecht). */
    static Check gebedAan() {
        return p -> GsGevechtData.van(p).actief != 0;
    }

    /** Run is switched on. */
    static Check rennen() {
        return p -> GsSpelerData.van(p).rennen;
    }

    /** Standing within {@code r} tiles of an anchor. */
    static Check bij(String anker, int r) {
        return p -> {
            BlockPos a = GsGuhschool.anker(anker);
            BlockPos t = p.blockPosition();
            return a != null && Math.abs(t.getX() - a.getX()) <= r && Math.abs(t.getZ() - a.getZ()) <= r && Math.abs(t.getY() - a.getY()) <= 2;
        };
    }

    /** One of the island's vegetable patches (skills-dorp, place GS) is weeded / has something planted. */
    static Check moestuin(boolean gezaaid) {
        return p -> {
            DorpSpelerData d = DorpSpelerData.van(p);
            for (String id : GsTutorialPlekken.MOESTUINEN) {
                Landbouw.Vak v = d.vak(id);
                if (gezaaid ? !v.leeg() : v.onkruid == 0) {
                    return true;
                }
            }
            return false;
        };
    }

    // =====================================================================================================================
    // targets for the arrows
    // =====================================================================================================================

    static Function<ServerPlayer, GsQuest.Doel> anker(String id) {
        return p -> {
            BlockPos a = GsGuhschool.anker(id);
            return a == null ? null : GsQuest.Doel.op(Vec3.atBottomCenterOf(a).add(0, 1.2, 0));
        };
    }

    /** The nearest of these anchors (e.g. the nearest copper rock). */
    static Function<ServerPlayer, GsQuest.Doel> dichtste(String... ids) {
        return p -> {
            BlockPos best = null;
            for (String id : ids) {
                BlockPos a = GsGuhschool.anker(id);
                if (a != null && (best == null || a.distSqr(p.blockPosition()) < best.distSqr(p.blockPosition()))) {
                    best = a;
                }
            }
            return best == null ? null : GsQuest.Doel.op(Vec3.atBottomCenterOf(best).add(0, 1.2, 0));
        };
    }

    /** The fishing spot of the pond (it moves now and then), else the anchor. */
    static Function<ServerPlayer, GsQuest.Doel> visplek() {
        return p -> {
            BlockPos a = GsGuhschool.anker("vissen_plek");
            if (a == null) {
                return null;
            }
            GsVisplek v = p.level().getEntitiesOfClass(GsVisplek.class, new net.minecraft.world.phys.AABB(a).inflate(10, 4, 10), e -> !e.isRemoved())
                    .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(p))).orElse(null);
            return v != null ? new GsQuest.Doel(v.position().add(0, 0.8, 0), v.getId()) : GsQuest.Doel.op(Vec3.atBottomCenterOf(a).add(0, 1, 0));
        };
    }

    /** The nearest live kelderrat of the rat pen (agent gevecht's monster), else the pen's middle. */
    static Function<ServerPlayer, GsQuest.Doel> rat() {
        return p -> {
            BlockPos a = GsGuhschool.anker("rattenhok_midden");
            if (a == null) {
                return null;
            }
            Entity k = p.level().getEntities((Entity) null, new net.minecraft.world.phys.AABB(a).inflate(10, 3, 10),
                    e -> e instanceof GsMonsterEntity m && m.gsBrein().soort == GsMonsterSoort.RAT && m.gsBrein().levend())
                    .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(p))).orElse(null);
            return k != null ? new GsQuest.Doel(k.position().add(0, k.getBbHeight(), 0), k.getId()) : GsQuest.Doel.op(Vec3.atBottomCenterOf(a).add(0, 1, 0));
        };
    }

    /** The guide of a station: the entity when it is loaded (the arrow follows it), else its spot. */
    @Nullable
    static GsQuest.Doel gids(ServerPlayer p, String gids) {
        GsGids g = p.level().getEntitiesOfClass(GsGids.class, p.getBoundingBox().inflate(160), x -> gids.equals(x.gidsId()) && !x.isRemoved())
                .stream().min(Comparator.comparingDouble(x -> x.distanceToSqr(p))).orElse(null);
        if (g != null) {
            return new GsQuest.Doel(g.position().add(0, g.getBbHeight() + 0.3, 0), g.getId());
        }
        for (int i = 0; i < GsGuhschoolData.GIDS_ID.length; i++) {
            if (GsGuhschoolData.GIDS_ID[i].equals(gids)) {
                int[] s = GsGuhschoolData.GIDS_PLEK[i];
                return GsQuest.Doel.op(Vec3.atBottomCenterOf(GsGuhschool.oorsprong().offset(s[0], s[1], s[2])).add(0, 1.1, 0));
            }
        }
        return null;
    }

    // =====================================================================================================================
    // progress
    // =====================================================================================================================

    public static boolean bezig(ServerPlayer p) {
        return GsQuests.status(p, ID) == GsQuestStatus.BEZIG;
    }

    public static int nu(ServerPlayer p) {
        return GsQuests.stap(p, ID);
    }

    public static boolean gedaan(ServerPlayer p, Stap s) {
        return GsQuests.vlag(p, ID, "v." + s.id());
    }

    public static boolean gedaan(ServerPlayer p, String stapId) {
        return GsQuests.vlag(p, ID, "v." + stapId);
    }

    /** "Rondleiding volgen": the quest starts at station 1 (also when talking to Juf Wijsvinger before choosing). */
    public static void start(ServerPlayer p) {
        if (GsQuests.status(p, ID) != GsQuestStatus.NIET_BEGONNEN) {
            return;
        }
        GsQuests.start(p, ID);
        begin(p, 1);
    }

    /** Station {@code n} begins: the step, the reports counted from zero, the XP baselines. */
    static void begin(ServerPlayer p, int n) {
        GsQuests.zetStap(p, ID, n);
        for (String m : MELDINGEN) {
            GsQuests.zetTeller(p, ID, "m." + m, 0);
        }
        for (GsSkill s : GsSkill.values()) {
            GsQuests.zetTeller(p, ID, "xp." + s.id(), (int) Math.min(Integer.MAX_VALUE, GsSkills.tienden(p, s)));
        }
        GsQuests.syncNu(p);
    }

    /** A report from a listening hook or the client (see the class comment). Counted for the current station; checked at once. */
    public static void meld(ServerPlayer p, String sleutel) {
        if (!bezig(p) || !MELDINGEN.contains(sleutel)) {
            return;
        }
        GsQuests.telOp(p, ID, "m." + sleutel, 1);
        controleer(p);
    }

    /** The client opened tab {@code t}. */
    public static void tab(ServerPlayer p, int t) {
        TAB.put(p.getUUID(), t);
        if (bezig(p)) {
            controleer(p);
        }
    }

    /** The "praten" step of the current station is done (end of the guide's first conversation). */
    static void praatKlaar(ServerPlayer p, Station s) {
        Stap eerste = s.stappen().get(0);
        if (bezig(p) && station(nu(p)) == s && !gedaan(p, eerste)) {
            GsQuests.zetTeller(p, ID, "v." + eerste.id(), 1);
            GsGuhschoolStaat.van(p).afgevinkt.add(eerste.id());
            controleer(p);
        }
    }

    /** Ticks off every step of the current station whose check holds; a station with everything done hands over to the next. */
    public static void controleer(ServerPlayer p) {
        if (!bezig(p)) {
            return;
        }
        int n = nu(p);
        Station s = station(n);
        if (s == null) {
            return;
        }
        boolean praten = gedaan(p, s.stappen().get(0));
        boolean alles = true;
        for (int i = 0; i < s.stappen().size(); i++) {
            Stap st = s.stappen().get(i);
            if (gedaan(p, st)) {
                continue;
            }
            if (i == 0 || !praten || !st.check().ok(p)) {
                alles = false;
                continue;
            }
            GsQuests.zetTeller(p, ID, "v." + st.id(), 1);
            GsGuhschoolStaat.van(p).afgevinkt.add(st.id());
            p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.5f, 1.6f);
            if (st.reactie() != null) {
                zeg(p, s.gids(), st.reactie());
            }
        }
        if (alles && n < stations.size()) {
            if (s.klaar() != null) {
                zeg(p, s.gids(), s.klaar());
            }
            if (neemTerug(p, LEEN)) {
                GsBericht.stuur(p, T("leen_terug", "%s neemt het geleende gereedschap weer mee.", Component.translatable(GsGidsen.naamSleutel(s.gids()))));
            }
            p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.4f, 1.4f);
            GsBericht.stuur(p, T("station_klaar", "Station afgerond: %s.", s.naam()).withStyle(ChatFormatting.GREEN));
            begin(p, n + 1);
        }
    }

    /** A guide's line in the chat panel (its name in yellow). */
    static void zeg(ServerPlayer p, String gids, Component tekst) {
        GsGidsen.zegRegel(p, gids, tekst);
    }

    /** Every game tick: every player on the island with the tutorial running is checked (items, XP, places). */
    static void tick(MinecraftServer server) {
        if (server.getTickCount() % 12 != 7) {
            return;
        }
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (GsKern.isInGuhscape(p) && bezig(p)) {
                controleer(p);
            }
        }
    }

    static void vergeet(UUID speler) {
        TAB.remove(speler);
    }

    // =====================================================================================================================
    // the end: boat, skipping, the starter kit
    // =====================================================================================================================

    /** May this player take the boat now? (Only at the last station, or when the tutorial is not running at all.) */
    public static boolean magVaren(ServerPlayer p) {
        return !bezig(p) || nu(p) >= stations.size();
    }

    /** The boat: the quest is done (the scroll "Quest voltooid!"), every step ticked, the starter kit topped up. */
    public static void afronden(ServerPlayer p) {
        if (GsQuests.status(p, ID) == GsQuestStatus.KLAAR) {
            return;
        }
        if (GsQuests.status(p, ID) == GsQuestStatus.NIET_BEGONNEN) {
            GsQuests.zetStap(p, ID, stations.size());
        }
        allesAf(p);
        GsQuests.klaar(p, ID);
        startspullen(p);
    }

    /** "Overslaan": every step ticked without XP, the quest marked skipped (and hidden), the starter kit. */
    public static void overslaan(ServerPlayer p) {
        if (GsQuests.status(p, ID) == GsQuestStatus.KLAAR) {
            return;
        }
        GsQuests.zetTeller(p, ID, "overgeslagen", 1);
        allesAf(p);
        startspullen(p);
    }

    public static boolean overgeslagen(ServerPlayer p) {
        return GsQuests.vlag(p, ID, "overgeslagen");
    }

    private static void allesAf(ServerPlayer p) {
        for (Station s : stations) {
            for (Stap st : s.stappen()) {
                GsQuests.zetTeller(p, ID, "v." + st.id(), 1);
            }
        }
    }

    /**
     * The starter kit (user decision 2026-12-15): only what the genre gives you after its tutorial island, by our own ids: bronze axe
     * and pickaxe, tinderbox, small net, bucket, pot, some food, bronze dagger and sword, wooden shield, short bow + bronze arrows, a
     * handful of basic runes, some guhlden. The guides hand most of it out on the way; the end (or skipping) tops up what is missing.
     * Tools a station only needs for its exercise (hammer, knife, rake...) are LENT and taken back ({@link #LEEN}).
     */
    public static final String[][] STARTSPULLEN = {
            {"gs_brons_bijl", "1"}, {"gs_brons_houweel", "1"}, {"gs_tondeldoos", "1"}, {"gs_klein_net", "1"}, {"gs_emmer", "1"}, {"gs_pot", "1"},
            {"gs_garnalen", "2"}, {"gs_brood", "2"}, {"gs_brons_dolk", "1"}, {"gs_brons_zwaard", "1"}, {"gs_houten_schild", "1"},
            {"gs_gewoon_kortboog", "1"}, {"gs_brons_pijl", "25"}, {"gs_zucht_rune", "25"}, {"gs_pruttel_rune", "15"}, {"gs_plens_rune", "6"},
            {"gs_kruimel_rune", "4"}};
    public static final int GUHLDEN = 25;
    /** Lent for one exercise and taken back when the station is done (and at the end / when skipping). */
    public static final List<String> LEEN = List.of("gs_hamer", "gs_mes", "gs_hark", "gs_plantschepje", "gs_strik");

    /** Takes back the lent tools of this list that the player still has. */
    static boolean neemTerug(ServerPlayer p, List<String> ids) {
        boolean iets = false;
        for (String id : ids) {
            Item it = item(id);
            int n = it == null ? 0 : GsInventaris.aantal(p, it);
            if (n > 0) {
                GsInventaris.verwijder(p, it, n);
                iets = true;
            }
        }
        return iets;
    }

    /** How many the player has: in the 28 slots and worn (equipment of agent gevecht, e.g. the arrows in the quiver). */
    public static int heeft(ServerPlayer p, Item it) {
        int n = GsInventaris.aantal(p, it);
        for (ItemStack st : GsGevechtData.van(p).uitrusting) {
            if (st.is(it)) {
                n += st.getCount();
            }
        }
        return n;
    }

    /** {@code /guhs guhscape kit} and the end of the school: the starter kit, topped up to the numbers above. */
    public static void startspullen(ServerPlayer p) {
        neemTerug(p, LEEN);
        int gekregen = 0;
        for (String[] s : STARTSPULLEN) {
            Item it = item(s[0]);
            int n = Integer.parseInt(s[1]);
            if (it == null) {
                continue;   // (an item of a slice that is not there yet, e.g. the wooden shield of agent gevecht)
            }
            int mist = n - heeft(p, it);
            if (mist > 0) {
                GsQuestBeloning.geefOfLeg(p, new ItemStack(it, mist));
                gekregen++;
            }
        }
        Item munt = GsQuestBeloning.munt();
        if (GsInventaris.aantal(p, munt) < GUHLDEN) {
            GsQuestBeloning.geefOfLeg(p, new ItemStack(munt, GUHLDEN - GsInventaris.aantal(p, munt)));
            gekregen++;
        }
        if (gekregen > 0) {
            GsBericht.stuur(p, T("startspullen", "Schipper Roeisnor vult je zakken aan met je startspullen."));
        }
    }

    // =====================================================================================================================
    // little helpers
    // =====================================================================================================================

    /** An item by id ("gs_mes" = guhs:gs_mes, "minecraft:bone"), or null when it is not registered. */
    @Nullable
    public static Item item(String id) {
        Identifier rl = Identifier.tryParse(id.contains(":") ? id : "guhs:" + id);
        return rl == null ? null : BuiltInRegistries.ITEM.getOptional(rl).orElse(null);
    }

    /** Gives {@code n} of an item by id (into the slots, else at the feet); false when the item does not exist. */
    static boolean geef(ServerPlayer p, String id, int n) {
        Item it = item(id);
        if (it == null || n <= 0) {
            return false;
        }
        GsQuestBeloning.geefOfLeg(p, new ItemStack(it, n));
        return true;
    }

    /** Gives it only when the player has fewer than {@code n}. */
    static boolean geefTot(ServerPlayer p, String id, int n) {
        Item it = item(id);
        if (it == null) {
            return false;
        }
        int mist = n - heeft(p, it);
        return mist > 0 && geef(p, id, mist);
    }

    /** For a report hook with an entity (the rat): the player who fought it. */
    @Nullable
    static ServerPlayer spelerVan(Entity e, @Nullable UUID uuid) {
        if (uuid == null || e.level().getServer() == null) {
            return null;
        }
        return e.level().getServer().getPlayerList().getPlayer(uuid);
    }
}
