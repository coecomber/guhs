package nl.juiced.guhs.feature.guhscape.wereld.lader;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import com.mojang.logging.LogUtils;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import nl.juiced.guhs.feature.guhscape.mob.GsMonsterEntity;
import nl.juiced.guhs.feature.guhscape.mob.GsMonsterSoort;
import nl.juiced.guhs.feature.guhscape.mob.GsMonsters;
import nl.juiced.guhs.feature.guhscape.skill.berg.GsBergBlokken;
import nl.juiced.guhs.feature.guhscape.skill.berg.GsBergPlekken;
import nl.juiced.guhs.feature.guhscape.skill.berg.GsRecept.Station;
import nl.juiced.guhs.feature.guhscape.skill.berg.GsRots;
import nl.juiced.guhs.feature.guhscape.skill.berg.GsRune;
import nl.juiced.guhs.feature.guhscape.wereld.GsBoom;
import nl.juiced.guhs.feature.guhscape.wereld.GsWereldData;

/**
 * Guhscape golf 4 (agent lader): what the plekken of the register DO in the world.
 * <ul>
 *   <li>{@link #naCel}: right after a cell is placed, the old entries of the kern's lists in that cell go (trees, chicken pens of an
 *   older build) and its plekken are put: {@code boom} = a kern tree (GsBoom; the kind from the log the builder put there: oak =
 *   boom, dark oak = eik, jungle = wilg), {@code rots} / {@code station} / {@code altaar} = skills-berg's real blocks (GsBergPlekken's
 *   public API), {@code station,fornuis} = a lit smoker (bos cooks on every smoker).</li>
 *   <li>{@link #monsterSpawns} / {@link #maakMonster}: {@code monster,<id>,..,aantal;straal} as spawn points of the monster framework
 *   (GsMonsters' hook), made by {@link GsSpawnRegister} (or, for the old kinds kip/rat/reuzenspin/wolf/distelkobold, by GsMonsters
 *   itself).</li>
 *   <li>{@link #onderhoud} (every 2 s): the trees are back in the kern's list after a reset; every {@code baas} stands in its arena
 *   (made by GsSpawnRegister, tagged {@code gs_plek_baas}; back {@link #BAAS_TERUG} ticks after it is gone). A boss agent that keeps
 *   its own boss puts its id in {@link #ZELF}.</li>
 * </ul>
 */
public final class GsPlekkenWereld {
    private static final org.slf4j.Logger LOG = LogUtils.getLogger();
    public static final String PLEK = "plek:";
    public static final String BAAS_TAG = "gs_plek_baas";
    /** Server ticks before a boss that is gone comes back (30 s). */
    public static final int BAAS_TERUG = 600;
    /** Boss ids whose agent spawns the boss itself (then the lader only gives the place: {@code GsPlekken.metId("baas", id)}). */
    public static final Set<String> ZELF = ConcurrentHashMap.newKeySet();
    private static final Map<String, Long> BAAS_TERUG_OP = new ConcurrentHashMap<>();
    private static final Set<String> FOUT = ConcurrentHashMap.newKeySet();
    /** The kinds the old GsMonsters makes itself (when no agent registered the id). */
    private static final Map<String, GsMonsterSoort> OUD = Map.of("kip", GsMonsterSoort.KIP, "rat", GsMonsterSoort.RAT, "reuzenspin", GsMonsterSoort.REUZENSPIN,
            "spin", GsMonsterSoort.REUZENSPIN, "wolf", GsMonsterSoort.WOLF, "distelkobold", GsMonsterSoort.DISTELKOBOLD);

    private GsPlekkenWereld() {
    }

    static void register() {
    }

    // =====================================================================================================================
    // the kinds
    // =====================================================================================================================

    /** Bosses that have no boss code at all yet (model or fight still to come): skipped with one log line. */
    public static final Set<String> GEEN_BAASCODE = Set.of();   // (golf 4 samenvoeg: bazenC brought the Mijnworm, Roetsnoet and Prutsel)

    /**
     * The GsSpawnRegister id of a csv id: the id itself, else for {@code model/variant} (e.g. {@code demon/prutsel},
     * {@code rattenzwerm_ratje/rat}) the variant, and for a monster also the model. Null = nobody registered it.
     */
    @Nullable
    public static String registerId(String id, boolean baas) {
        if (GsSpawnRegister.heeft(id)) {
            return id;
        }
        int s = id.indexOf('/');
        if (s > 0) {
            String variant = id.substring(s + 1), model = id.substring(0, s);
            if (GsSpawnRegister.heeft(variant)) {
                return variant;
            }
            if (GsSpawnRegister.heeft(model + "_" + variant)) {   // (golf 4 samenvoeg: mika_schurk/stroper -> mika_schurk_stroper)
                return model + "_" + variant;
            }
            if (!baas && GsSpawnRegister.heeft(model)) {
                return model;
            }
        }
        return null;
    }

    /** The old GsMonsterSoort of a csv id (also the variant / model part), or null. */
    @Nullable
    static GsMonsterSoort oudeSoort(String id) {
        GsMonsterSoort s = OUD.get(id);
        int k = id.indexOf('/');
        if (s == null && k > 0) {
            s = OUD.get(id.substring(k + 1));
            if (s == null) {
                s = OUD.get(id.substring(0, k));
            }
        }
        return s;
    }

    /** At server start: one line per boss of the csv that has no boss code (and is skipped). */
    static void meldBazen() {
        for (GsPlek pl : GsPlekken.van("baas")) {
            if (registerId(pl.id(), true) == null) {
                LOG.info("[GsWereldLader] baas {} op {}: {}", pl.id(), pl.voet().toShortString(),
                        GEEN_BAASCODE.contains(pl.id()) ? "nog geen baas-code, overgeslagen" : "niet in GsSpawnRegister (nog niet samengevoegd?), overgeslagen");
            }
        }
    }

    @Nullable
    static GsRots rots(String id) {
        String s = switch (id) {
            case "kolen", "steenkool" -> "kool";
            case "krabbelsteen" -> "krabbel";
            default -> id;
        };
        for (GsRots r : GsRots.values()) {
            if (r.id.equals(s)) {
                return r;
            }
        }
        return null;
    }

    @Nullable
    static Station station(String id) {
        return switch (id) {
            case "oven" -> Station.OVEN;
            case "aambeeld" -> Station.AAMBEELD;
            case "pottenwiel", "pottenbakkerswiel", "wiel" -> Station.WIEL;
            case "pottenoven" -> Station.POTTENOVEN;
            case "waterbron", "waterton" -> Station.WATERTON;
            case "beitel" -> Station.BEITEL;
            default -> null;
        };
    }

    @Nullable
    static GsRune altaar(String id) {
        for (GsRune r : GsRune.values()) {
            if (r.id.equals(id) || r.altaar.equals(id) || r.altaar.equals(id + "altaar")) {
                return r;
            }
        }
        return null;
    }

    @Nullable
    static GsBoom.Soort boomSoort(BlockState st) {
        for (GsBoom.Soort s : GsBoom.Soort.values()) {
            if (st.is(s.log)) {
                return s;
            }
        }
        return null;
    }

    static GsBoom.Soort boomSoort(String id) {
        for (GsBoom.Soort s : GsBoom.Soort.values()) {
            if (s.id.equals(id)) {
                return s;
            }
        }
        return GsBoom.Soort.BOOM;
    }

    /** What this plek becomes in the code (for status and the report); starts with "NIET" when nothing takes it yet. */
    public static String koppeling(GsPlek p) {
        return switch (p.soort()) {
            case "respawn" -> "start".equals(p.id()) ? "respawn (GsStad.respawnTile)" : "NIET: alleen respawn,start wordt gebruikt";
            case "npc" -> "NPC-plek (GsStadNpcs / GsGidsen, op id)";
            case "boom" -> "boom (kern-boom zodra iemand hakt, soort uit de stam)";
            case "rots" -> rots(p.id()) != null ? "Mijnbouw-rots " + rots(p.id()).id : "NIET: onbekende rots " + p.id();
            case "station" -> "fornuis".equals(p.id()) ? "fornuis (smoker)" : station(p.id()) != null ? "berg-station " + station(p.id()).id
                    : "NIET: station " + p.id() + " heeft nog geen code";
            case "altaar" -> altaar(p.id()) != null ? "runenaltaar " + altaar(p.id()).id : "NIET: altaar " + p.id() + " heeft nog geen code";
            case "visplek" -> "visplek-groep (GsBosWereld)";
            case "jaagveld" -> "jaagveld (GsJagen)";
            case "monster" -> registerId(p.id(), false) != null ? "monster via GsSpawnRegister" : oudeSoort(p.id()) != null ? "monster " + p.id() + " (oud)"
                    : "NIET (nog): monster " + p.id() + " niet in GsSpawnRegister";
            case "baas" -> ZELF.contains(p.id()) ? "baas in eigen arena (csv-rechthoek)" : registerId(p.id(), true) != null ? "baas via GsSpawnRegister" : GEEN_BAASCODE.contains(p.id())
                    ? "NIET: baas " + p.id() + " heeft nog geen baas-code" : "NIET (nog): baas " + p.id() + " niet in GsSpawnRegister";
            case "jaagplek" -> "NIET: jaagplek (" + p.extra() + ") heeft nog geen beest/val-code";
            case "ingang", "uitgang", "klimmen", "boot" -> GsOvergangen.doelTekst(p);
            case "kraam" -> "kraam (Dieverij, KS)";
            case "anker" -> "Guhschool-anker";
            default -> "NIET: soort " + p.soort() + " heeft nog geen code";
        };
    }

    // =====================================================================================================================
    // after a cell
    // =====================================================================================================================

    /** A cell (i, j) was placed (moved by {@code schuif} in the game tests): old kern entries in it go, its plekken are put. */
    public static int naCel(ServerLevel level, GsWereldPakket p, int i, int j, BlockPos schuif) {
        int x0 = p.x0(i) + schuif.getX(), z0 = p.z0(j) + schuif.getZ(), x1 = x0 + p.maatX - 1, z1 = z0 + p.maatZ - 1;
        GsWereldData d = GsWereldData.van(level);
        if (schuif.equals(BlockPos.ZERO)) {
            boolean weg = d.bomen.removeIf(b -> in(b.stam, x0, z0, x1, z1)) | d.hokken.removeIf(h -> in(h.midden, x0, z0, x1, z1));
            if (weg) {
                d.vuil();
            }
        }
        int n = 0;
        for (GsPlek pl : p.plekkenIn(i, j)) {
            BlockPos v = pl.voet().offset(schuif);
            if (in(v, x0, z0, x1, z1) && zet(level, pl, v)) {
                n++;
            }
        }
        return n;
    }

    private static boolean in(BlockPos b, int x0, int z0, int x1, int z1) {
        return b.getX() >= x0 && b.getX() <= x1 && b.getZ() >= z0 && b.getZ() <= z1;
    }

    /** Puts one plek on {@code v} (its object block / feet tile). True when something was done. */
    public static boolean zet(ServerLevel level, GsPlek pl, BlockPos v) {
        switch (pl.soort()) {
            case "boom" -> {
                return boom(level, pl, v);
            }
            case "rots" -> {
                GsRots r = rots(pl.id());
                if (r == null) {
                    return false;
                }
                if (level.getBlockState(v).getBlock() != GsBergBlokken.rots(r, true).getBlock()) {
                    GsBergPlekken.zetRots(level, v, r);
                }
                return true;
            }
            case "station" -> {
                Direction kant = pl.kant() != null ? pl.kant() : Direction.NORTH;
                if ("fornuis".equals(pl.id())) {
                    if (!level.getBlockState(v).is(Blocks.SMOKER)) {
                        level.setBlock(v, Blocks.SMOKER.defaultBlockState().setValue(FurnaceBlock.FACING, kant).setValue(FurnaceBlock.LIT, true), Block.UPDATE_ALL);
                    }
                    return true;
                }
                Station s = station(pl.id());
                if (s == null) {
                    return false;
                }
                if (GsBergBlokken.station(level.getBlockState(v)) != s) {
                    GsBergPlekken.zetStation(level, v, s, kant);
                }
                return true;
            }
            case "altaar" -> {
                GsRune r = altaar(pl.id());
                if (r == null) {
                    return false;
                }
                GsBergPlekken.zetAltaar(level, v, r);
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    /**
     * A tree plek: nothing to register (8000+ trees: no list per tick). The builder's tree stands in the piece; a tree is made a kern
     * tree only when somebody chops it ({@link #boomOpStam}, GsBomen.bij's hook). Only a plek without a log gets the kern's own tree.
     */
    private static boolean boom(ServerLevel level, GsPlek pl, BlockPos v) {
        for (int dy = -1; dy <= 2; dy++) {
            if (boomSoort(level.getBlockState(v.above(dy))) != null) {
                return true;
            }
        }
        new GsBoom(v, boomSoort(pl.id())).bouw(level);
        return true;
    }

    private static GsWereldPakket boomPakket;
    private static java.util.Set<Long> boomKolommen = java.util.Set.of();

    /** The columns (x, z) of the boom plekken of the active package (built once per package). */
    private static synchronized java.util.Set<Long> boomKolommen(GsWereldPakket p) {
        if (boomPakket != p) {
            java.util.Set<Long> s = new java.util.HashSet<>();
            for (GsPlek b : GsPlekken.van("boom")) {
                s.add(GsWereldPakket.cel(b.x(), b.z()));
            }
            boomKolommen = s;
            boomPakket = p;
        }
        return boomKolommen;
    }

    /**
     * GsBomen.bij's hook (golf 4): the block {@code pos} (a log or leaves) belongs to a tree of plekken.csv that is not a kern tree
     * yet: find its trunk (the log column; for leaves the nearest log of the same kind within 4), its lowest log is the stump, the
     * log kind is the kind (oak = boom, dark oak = eik, jungle = wilg). Only columns of a boom plek count (no house beams). The tree
     * goes into the kern's list now (and stays: felled it is a stump for everybody). Null = not such a tree.
     */
    @Nullable
    public static GsBoom boomOpStam(ServerLevel level, BlockPos pos) {
        GsWereldPakket p = GsPlekken.pakket();
        if (p == null || !p.inRaamXZ(pos.getX(), pos.getZ()) || level.dimension() != nl.juiced.guhs.feature.guhscape.kern.GsKern.DIM) {
            return null;
        }
        BlockState st = level.getBlockState(pos);
        GsBoom.Soort soort = null;
        BlockPos log = null;
        for (GsBoom.Soort s : GsBoom.Soort.values()) {
            if (st.is(s.log)) {
                soort = s;
                log = pos;
            } else if (st.is(s.blad)) {
                soort = s;
            }
        }
        if (soort == null) {
            return null;
        }
        java.util.Set<Long> kolommen = boomKolommen(p);
        if (log == null) {
            double best = Double.MAX_VALUE;
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    if (!kolommen.contains(GsWereldPakket.cel(pos.getX() + dx, pos.getZ() + dz))) {
                        continue;
                    }
                    for (int dy = -7; dy <= 1; dy++) {
                        BlockPos q = pos.offset(dx, dy, dz);
                        if (level.getBlockState(q).is(soort.log) && dx * dx + dz * dz + dy * dy * 0.25 < best) {
                            best = dx * dx + dz * dz + dy * dy * 0.25;
                            log = q;
                        }
                    }
                }
            }
            if (log == null) {
                return null;
            }
        }
        if (!kolommen.contains(GsWereldPakket.cel(log.getX(), log.getZ()))) {
            return null;
        }
        BlockPos stam = log;
        while (level.getBlockState(stam.below()).is(soort.log)) {
            stam = stam.below();
        }
        GsWereldData d = GsWereldData.van(level);
        for (GsBoom b : d.bomen) {
            if (b.stam.equals(stam)) {
                return b;
            }
        }
        GsBoom b = new GsBoom(stam, soort);
        d.bomen.add(b);
        d.vuil();
        return b;
    }

    // =====================================================================================================================
    // every 2 s
    // =====================================================================================================================

    static void onderhoud(ServerLevel level, GsWereldPakket p) {
        // the bosses (the trees need nothing: they become kern trees when chopped)
        long nu = level.getServer().getTickCount();
        for (GsPlek pl : GsPlekken.van("baas")) {
            String rid = registerId(pl.id(), true);
            if (rid == null || ZELF.contains(pl.id()) || !level.isPositionEntityTicking(pl.voet())) {
                continue;
            }
            String tag = BAAS_TAG + "_" + pl.id();
            AABB doos = arena(pl);
            List<Entity> daar = level.getEntities((Entity) null, doos, e -> e.entityTags().contains(tag) && !e.isRemoved()
                    && (!(e instanceof LivingEntity le) || le.isAlive()));
            if (!daar.isEmpty()) {
                BAAS_TERUG_OP.remove(pl.id());
                continue;
            }
            Long op = BAAS_TERUG_OP.get(pl.id());
            if (op == null) {
                op = BAAS_TERUG_OP.containsKey(pl.id() + "#ooit") ? nu + BAAS_TERUG : nu;
                BAAS_TERUG_OP.put(pl.id(), op);
            }
            if (nu < op) {
                continue;
            }
            Entity e = GsSpawnRegister.maak(rid, level, pl.voet());
            if (e == null) {
                continue;
            }
            if (e.position().equals(net.minecraft.world.phys.Vec3.ZERO)) {
                e.snapTo(pl.x() + 0.5, pl.y() + 1, pl.z() + 0.5, 0f, 0f);
            }
            if (e instanceof Mob m) {
                m.setPersistenceRequired();
            }
            e.addTag(tag);
            if (level.addFreshEntity(e)) {
                BAAS_TERUG_OP.remove(pl.id());
                BAAS_TERUG_OP.put(pl.id() + "#ooit", nu);
            }
        }
    }

    /** A boss's arena box (extra x1;z1;x2;z2, 16 high around its floor), or 16 around it. */
    public static AABB arena(GsPlek pl) {
        int[] a = pl.arena();
        int y = pl.y();
        return a == null ? new AABB(pl.voet()).inflate(16, 8, 16) : new AABB(a[0], y - 4, a[1], a[2] + 1, y + 12, a[3] + 1);
    }

    // =====================================================================================================================
    // monsters (GsMonsters' hooks)
    // =====================================================================================================================

    /** The spawn points of {@code monster} plekken (same id and tile = one point, counts added); only ids someone can make. */
    private static Object spawnSleutel;
    private static List<GsMonsters.Spawn> spawnCache = List.of();

    public static synchronized List<GsMonsters.Spawn> monsterSpawns() {
        List<GsPlek> l = GsPlekken.van("monster");
        if (l.isEmpty()) {
            return List.of();
        }
        Object sleutel = List.of(System.identityHashCode(l), GsSpawnRegister.ids().size(), FOUT.size());
        if (sleutel.equals(spawnSleutel)) {
            return spawnCache;
        }
        spawnSleutel = sleutel;
        spawnCache = maakSpawns(l);
        return spawnCache;
    }

    private static List<GsMonsters.Spawn> maakSpawns(List<GsPlek> l) {
        Map<String, GsMonsters.Spawn> uit = new LinkedHashMap<>();
        for (GsPlek pl : l) {
            String rid = registerId(pl.id(), false);
            boolean register = rid != null && !FOUT.contains(rid);
            GsMonsterSoort soort = oudeSoort(pl.id());
            if (!register && soort == null) {
                continue;
            }
            String id = PLEK + pl.id() + "@" + pl.x() + "," + pl.y() + "," + pl.z();
            int aantal = Math.max(1, pl.getal(0, 1)), straal = Math.max(0, pl.getal(1, 3));
            GsMonsters.Spawn al = uit.get(id);
            uit.put(id, new GsMonsters.Spawn(id, soort != null ? soort : GsMonsterSoort.KIP, pl.voet(), straal, aantal + (al == null ? 0 : al.aantal())));
        }
        return List.copyOf(uit.values());
    }

    /** GsMonsters.maak's hook: a monster of a plek made by its registered factory (null = not a plek / not registered: the old way). */
    @Nullable
    public static Mob maakMonster(ServerLevel level, String spawnId, BlockPos tile) {
        if (!spawnId.startsWith(PLEK)) {
            return null;
        }
        String id = registerId(spawnId.substring(PLEK.length(), spawnId.indexOf('@')), false);
        if (id == null || FOUT.contains(id)) {
            return null;
        }
        Entity e = GsSpawnRegister.maak(id, level, tile);
        if (e instanceof Mob m && e instanceof GsMonsterEntity) {
            return m;
        }
        if (e != null) {
            FOUT.add(id);
            LOG.error("Guhscape: GsSpawnRegister '{}' geeft geen monster (GsMonsterEntity) maar {}; als baas hoort het in baas,{}", id, e.getType(), id);
            e.discard();
        }
        return null;
    }

    // =====================================================================================================================
    // status
    // =====================================================================================================================

    /** Per kind: how many plekken are coupled, and the ones that are not (grouped). */
    public static List<String> status() {
        List<String> l = new ArrayList<>();
        GsWereldPakket p = GsPlekken.pakket();
        if (p == null) {
            return l;
        }
        Map<String, Integer> goed = new TreeMap<>();
        Map<String, Integer> niet = new TreeMap<>();
        for (GsPlek pl : p.plekken) {
            String k = koppeling(pl);
            if (k.startsWith("NIET")) {
                niet.merge(k, 1, Integer::sum);
            } else {
                goed.merge(pl.soort(), 1, Integer::sum);
            }
        }
        l.add("gekoppeld: " + goed);
        for (Map.Entry<String, Integer> e : niet.entrySet()) {
            l.add(e.getKey() + (e.getValue() > 1 ? " (" + e.getValue() + "x)" : ""));
        }
        Map<String, Integer> onbekend = new HashMap<>();
        for (GsPlek pl : p.plekken) {
            if (!GsPlekken.SOORTEN.contains(pl.soort())) {
                onbekend.merge(pl.soort(), 1, Integer::sum);
            }
        }
        if (!onbekend.isEmpty()) {
            l.add("onbekende soorten: " + onbekend);
        }
        return l;
    }
}
