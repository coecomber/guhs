package nl.juiced.guhs.feature.guhscape.wereld.lader;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import com.mojang.logging.LogUtils;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import nl.juiced.guhs.feature.guhscape.gebied.GsZone;

/**
 * Guhscape golf 4 (agent lader): the <b>plekken register</b>, {@code plekken.csv} + {@code gebieden.csv} of the active world package
 * ({@link GsWereldPakket}, folder {@code data/guhs/structure/guhscape/wereld/}). Common code: the server sets the package at start
 * ({@link GsWereldLader}); a client of a dedicated server reads the same files from the jar the first time it asks.
 * <p>
 * <b>For the placing lists</b> (stad, bos, berg, dorp, quest, guhschool, gebieden, monsters): read here first and keep the old
 * hard-coded value when the register has nothing, e.g. {@code BlockPos plek = GsPlekken.npcPlek(id, oud);}. With no package every
 * method gives the old value back, so a world without a package works as before.
 * <p>
 * y in the csv is the block a thing stands ON; {@link GsPlek#voet()} (y + 1) is the feet tile / the object's block.
 */
public final class GsPlekken {
    private static final org.slf4j.Logger LOG = LogUtils.getLogger();
    /** The folder of the active package under data/guhs/structure/guhscape/. */
    public static final String PAKKET = "wereld";
    /** The kinds of AANLEVERSPEC.md (plus {@code anker}: a Guhschool anchor by its id, and {@code jaagveld}: x1;z1;x2;z2). */
    public static final Set<String> SOORTEN = Set.of("respawn", "npc", "boom", "rots", "visplek", "station", "altaar", "kraam", "kist", "moestuin",
            "parcours", "bank", "winkel", "monster", "baas", "ingang", "uitgang", "klimmen", "boot", "anker", "jaagveld", "jaagplek");

    @Nullable
    private static volatile GsWereldPakket pakket;
    private static volatile boolean gezet;
    private static Map<String, List<GsPlek>> perSoort = Map.of();

    private GsPlekken() {
    }

    // =====================================================================================================================
    // the package
    // =====================================================================================================================

    /** The active package, or null (none: every list keeps its own places). */
    @Nullable
    public static GsWereldPakket pakket() {
        if (!gezet) {
            laadUitJar();
        }
        return pakket;
    }

    public static boolean actief() {
        return pakket() != null;
    }

    /** Sets the active package (server start, game tests; null = none) and applies its gebieden. */
    public static synchronized void zet(@Nullable GsWereldPakket p) {
        zetStil(p);
        nl.juiced.guhs.feature.guhscape.gebied.GsGebieden.herlaad();
    }

    /** Forget it (server stopped): the next question reads the jar again. */
    public static synchronized void vergeet() {
        gezet = false;
        pakket = null;
        perSoort = Map.of();
    }

    private static synchronized void zetStil(@Nullable GsWereldPakket p) {
        pakket = p;
        gezet = true;
        Map<String, List<GsPlek>> m = new HashMap<>();
        if (p != null) {
            for (GsPlek x : p.plekken) {
                m.computeIfAbsent(x.soort(), s -> new ArrayList<>()).add(x);
            }
        }
        perSoort = m;
    }

    private static synchronized void laadUitJar() {
        if (gezet) {
            return;
        }
        String map = "/data/guhs/structure/guhscape/" + PAKKET + "/";
        GsWereldPakket p = null;
        try {
            p = GsWereldPakket.lees(PAKKET, f -> GsPlekken.class.getResourceAsStream(map + f), List.of());
        } catch (RuntimeException e) {
            LOG.warn("Guhscape: wereldpakket uit de jar niet te lezen", e);
        }
        zetStil(p);
    }

    // =====================================================================================================================
    // asking
    // =====================================================================================================================

    /** All plekken of this kind (empty when none / no package). */
    public static List<GsPlek> van(String soort) {
        pakket();
        return perSoort.getOrDefault(soort, List.of());
    }

    public static boolean heeft(String soort) {
        return !van(soort).isEmpty();
    }

    /** The first plek of this kind with this id, or null. */
    @Nullable
    public static GsPlek metId(String soort, String id) {
        for (GsPlek p : van(soort)) {
            if (p.id().equals(id)) {
                return p;
            }
        }
        return null;
    }

    /** The first plek (any kind) with this id, preferring kind {@code voorkeur}; or null. */
    @Nullable
    public static GsPlek zoekId(String id, @Nullable String voorkeur) {
        if (voorkeur != null) {
            GsPlek p = metId(voorkeur, id);
            if (p != null) {
                return p;
            }
        }
        GsWereldPakket pk = pakket();
        if (pk == null) {
            return null;
        }
        for (GsPlek p : pk.plekken) {
            if (p.id().equals(id)) {
                return p;
            }
        }
        return null;
    }

    /** The feet tile of an NPC ({@code npc,<id>}), else {@code oud}. */
    public static BlockPos npcPlek(String id, BlockPos oud) {
        GsPlek p = metId("npc", id);
        return p != null ? p.voet() : oud;
    }

    /** The facing of an NPC (extra n/o/z/w) as a yaw, else {@code oud}. */
    public static float npcYaw(String id, float oud) {
        GsPlek p = metId("npc", id);
        return p != null ? p.yaw(oud) : oud;
    }

    /** The respawn feet tile ({@code respawn,start}), else {@code oud}. */
    public static BlockPos respawn(BlockPos oud) {
        GsPlek p = metId("respawn", "start");
        return p != null ? p.voet() : oud;
    }

    public static float respawnYaw(float oud) {
        GsPlek p = metId("respawn", "start");
        return p != null ? p.yaw(oud) : oud;
    }

    /** The position of a plek of this kind and one of these ids (its object block / feet), else {@code oud}. */
    public static BlockPos pos(String soort, BlockPos oud, String... ids) {
        for (String id : ids) {
            GsPlek p = metId(soort, id);
            if (p != null) {
                return p.voet();
            }
        }
        return oud;
    }

    /** The facing of a plek of this kind and one of these ids (extra n/o/z/w), else {@code oud}. */
    public static Direction kant(String soort, Direction oud, String... ids) {
        for (String id : ids) {
            GsPlek p = metId(soort, id);
            if (p != null) {
                Direction d = p.kant();
                return d != null ? d : oud;
            }
        }
        return oud;
    }

    /** A respawn's feet tile ({@code respawn,<id>}), else {@code oud}. */
    public static BlockPos respawn(String id, BlockPos oud) {
        GsPlek p = metId("respawn", id);
        return p != null ? p.voet() : oud;
    }

    /** The gebied of the package with this name, or null. */
    @Nullable
    public static GsWereldPakket.Gebied gebied(String naam) {
        GsWereldPakket p = pakket();
        return p == null ? null : p.gebied(naam);
    }

    /**
     * The Guhschool's old anchors (GsGuhschoolData.ANKER_ID) on the island of the world package: {@code anker,<id>} / a plek with
     * that id first, else this table (old anchor -> kind, id; a "#n" suffix = the n-th of that kind on the island, nearest the
     * start first). Anchors not in the table have no place on the new island yet (see {@link #ANKER_ONTBREEKT}).
     */
    public static final Map<String, String[]> ANKER_KAART = Map.ofEntries(
            Map.entry("besturing_start", new String[] {"respawn", "guhschool_start"}),
            Map.entry("vuurmaken_plek", new String[] {"station", "vuurplek"}), Map.entry("vuurmaken_kampvuur", new String[] {"station", "vuurplek"}),
            Map.entry("vissen_plek", new String[] {"visplek", "net_aas"}), Map.entry("vissen_steigertje", new String[] {"visplek", "net_aas"}),
            Map.entry("koken_vuur", new String[] {"station", "fornuis"}),
            Map.entry("mijn_koper_1", new String[] {"rots", "koper#0"}), Map.entry("mijn_koper_2", new String[] {"rots", "koper#0"}),
            Map.entry("mijn_koper_5", new String[] {"rots", "koper#0"}), Map.entry("mijn_tin_3", new String[] {"rots", "tin#0"}),
            Map.entry("mijn_tin_4", new String[] {"rots", "tin#0"}),
            Map.entry("smeden_oven", new String[] {"station", "oven"}), Map.entry("smeden_aambeeld", new String[] {"station", "aambeeld"}),
            Map.entry("rattenhok_midden", new String[] {"monster", "rattenzwerm_ratje/rat"}), Map.entry("gebed_altaar", new String[] {"altaar", "gebed"}),
            Map.entry("bank_loket", new String[] {"bank", "guhschool"}), Map.entry("bank_kist", new String[] {"bank", "guhschool"}),
            Map.entry("steiger_boot", new String[] {"boot", "guhschool_boot"}), Map.entry("steiger_eind", new String[] {"boot", "guhschool_boot"}),
            Map.entry("bos_boom_1", new String[] {"boom", "#0"}), Map.entry("bos_boom_2", new String[] {"boom", "#1"}),
            Map.entry("bos_boom_3", new String[] {"boom", "#2"}), Map.entry("bos_boom_4", new String[] {"boom", "#3"}),
            Map.entry("bos_boom_5", new String[] {"boom", "#0"}), Map.entry("bos_boom_6", new String[] {"boom", "#1"}),
            Map.entry("bos_boom_7", new String[] {"boom", "#2"}), Map.entry("bos_boom_8", new String[] {"boom", "#3"}));
    /** The old anchors without a place on the new island (for the report and the status). */
    public static final List<String> ANKER_ONTBREEKT = List.of("besturing_hekje", "inventaris_kist", "bos_eik", "mijn_gangetje", "ambacht_werkbank",
            "ambacht_pottenbak", "pijlmaken_tafel", "oefenveld_pop_1..5", "schietbaan_doel_1..3", "schietbaan_stand", "magie_pop", "magie_boek",
            "gebed_graf", "runen_altaar", "runen_steenhoop", "parcours_start/balk/stapstenen/zigzag/eind", "landbouw_vak_1/2", "kruiden_bed",
            "kruiden_tafel", "dieverij_kraam", "dieverij_kist", "jagen_strik_1/2", "jagen_hol", "bouwen_kavel");

    /** A Guhschool anchor from the register (see {@link #ANKER_KAART}), else null. */
    @Nullable
    public static BlockPos anker(String id) {
        GsPlek p = zoekId(id, "anker");
        if (p != null) {
            return p.voet();
        }
        String[] k = ANKER_KAART.get(id);
        GsWereldPakket.Gebied eiland = gebied("Guhschool-eiland");
        GsPlek start = metId("respawn", "guhschool_start");
        if (k == null || eiland == null || start == null) {
            return null;
        }
        String soort = k[0], kid = k[1];
        int n = 0;
        int hekje = kid.indexOf('#');
        if (hekje >= 0) {
            n = Integer.parseInt(kid.substring(hekje + 1));
            kid = kid.substring(0, hekje);
        }
        String kidF = kid;
        List<GsPlek> l = new ArrayList<>(van(soort).stream().filter(x -> (kidF.isEmpty() || x.id().equals(kidF)) && x.x() >= eiland.x0()
                && x.x() <= eiland.x1() && x.z() >= eiland.z0() && x.z() <= eiland.z1()).toList());
        if (l.isEmpty()) {
            return null;
        }
        l.sort(java.util.Comparator.comparingInt(x -> Math.abs(x.x() - start.x()) + Math.abs(x.z() - start.z())));
        return l.get(Math.min(n, l.size() - 1)).voet();
    }

    /** Does the active package's frame cover this rectangle (x/z inclusive)? Then the old hard-coded build there is not placed. */
    public static boolean bedekt(int xa, int za, int xb, int zb) {
        GsWereldPakket p = pakket();
        return p != null && p.raakt(Math.min(xa, xb), Math.min(za, zb), Math.max(xa, xb), Math.max(za, zb));
    }

    // =====================================================================================================================
    // gebieden (GsGebieden's hook)
    // =====================================================================================================================

    /**
     * GsGebieden's hook (its standard list, also on {@code herlaad}): with a gebieden.csv the map zones that lie in the package's
     * frame go and the csv's come in (a line without parent = region, with parent = spot); the test area, the ritme arena and places
     * outside the frame (the old Guhschool island) stay. The csv name is the zone's name as it is (no lang key needed).
     */
    public static void gebieden(List<GsZone> l) {
        GsWereldPakket p = pakket();
        if (p == null || p.gebieden.isEmpty()) {
            return;
        }
        l.removeIf(z -> p.raakt(z.x0(), z.z0(), z.x1(), z.z1()));
        for (GsWereldPakket.Gebied g : p.gebieden) {
            boolean plek = !g.ouder().isEmpty();
            l.add(new GsZone("csv_" + g.naam().toLowerCase(Locale.ROOT).replace(' ', '_'), plek ? GsZone.Soort.PLEK : GsZone.Soort.GEBIED, g.naam(),
                    g.x0(), g.z0(), g.x1(), g.z1(), plek ? 0 : 2));
        }
    }

    /** Lines for the status command / the report: what the register holds. */
    public static List<String> status() {
        List<String> l = new ArrayList<>();
        GsWereldPakket p = pakket();
        if (p == null) {
            l.add("geen wereldpakket: alle lijsten gebruiken hun eigen plekken");
            return l;
        }
        l.addAll(p.beschrijving());
        for (String w : p.waarschuwingen) {
            l.add("let op: " + w);
        }
        return l;
    }
}
