package nl.juiced.guhs.feature.guhscape.skill.dorp;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.stad.GsStad;

/**
 * Where the skills-dorp things are (PUBLIC data, the same on server and client): the farming patches, the compost bin, the herb
 * table, the stalls, the chests and the agility obstacles, each with its box (for clicking), the tiles you stand on to use it and
 * its <b>requirement</b> ({@link Plek#skill}, {@link Plek#level}: for the tooltip "Vereist: 15 Landbouw" of the wereldbeeld agent,
 * see {@link #op}). Two copies of everything:
 * <ul>
 *   <li>{@link Plaats#KS}: in and around Knabbelstede (guhscape/kaart/SKILLPLEKKEN.md), in the town's scene coordinates (so they move
 *   along with {@link GsStad#oorsprong()}): the patches south of the graanvelden by the watermill, two stalls just south of the
 *   Plein met de put, the Hooibalenbaan east of the town (map 784-832, 540-556);</li>
 *   <li>{@link Plaats#TEST}: the "dorpsveld" just east of kern's POC test area (x 38..104), with every lv 1-40 stall, Mika and chest.</li>
 * </ul>
 * Nothing here is in the town's NBT: {@link DorpBouw} places it all with its own code. To move a group, change its anchor here.
 */
public final class DorpPlekken {
    /** GS = the Guhschool island (golf 3 tutorial): positions from guhschool.GsTutorialPlekken, built with the island. */
    public enum Plaats { KS, TEST, GS }

    public enum Soort {
        MOESTUIN, BLOEM, KRUID, COMPOSTBAK, GEREEDSCHAP, KRUIDENTAFEL, WATERBAK, KIKKERDRIL, BRANDNETEL, KRAAM, KIST, OBSTAKEL;

        public boolean isVak() {
            return this == MOESTUIN || this == BLOEM || this == KRUID;
        }
    }

    /** One thing to click. Box and anchor are world blocks; {@code type} = the kind of stall / chest / obstacle / patch. */
    public static final class Plek {
        public final String id, type;
        public final Plaats plaats;
        public final Soort soort;
        /** The block box (inclusive) that is clicked. */
        public final BlockPos min, max;
        /** Its main block: the counter middle, the start tile of an obstacle, the chest, the patch's first soil block. */
        public final BlockPos anker;
        /** Requirement (null skill = none). */
        @Nullable
        public final GsSkill skill;
        public final int level;
        /** Stalls: the side the customers stand on. */
        @Nullable
        public final Direction kant;
        private final Set<Long> bereik;
        private final int bereikY;

        Plek(String id, Plaats plaats, Soort soort, String type, BlockPos min, BlockPos max, BlockPos anker, @Nullable GsSkill skill, int level,
                @Nullable Direction kant, Set<Long> bereik, int bereikY) {
            this.id = id;
            this.plaats = plaats;
            this.soort = soort;
            this.type = type;
            this.min = min;
            this.max = max;
            this.anker = anker;
            this.skill = skill;
            this.level = level;
            this.kant = kant;
            this.bereik = bereik;
            this.bereikY = bereikY;
        }

        public AABB doos() {
            return new AABB(min.getX(), min.getY(), min.getZ(), max.getX() + 1, max.getY() + 1, max.getZ() + 1);
        }

        public boolean bevat(BlockPos p) {
            return p.getX() >= min.getX() && p.getX() <= max.getX() && p.getY() >= min.getY() && p.getY() <= max.getY()
                    && p.getZ() >= min.getZ() && p.getZ() <= max.getZ();
        }

        /** May a player standing on this tile use it (OSRS reach: cardinally next to it, a stall only from the front)? */
        public boolean vanaf(BlockPos tile) {
            return bereik.contains(kolom(tile.getX(), tile.getZ())) && Math.abs(tile.getY() - bereikY) <= 1;
        }

        /** All soil / footprint blocks of a patch (its box at the lowest y). */
        public List<BlockPos> grond() {
            List<BlockPos> l = new ArrayList<>();
            for (int x = min.getX(); x <= max.getX(); x++) {
                for (int z = min.getZ(); z <= max.getZ(); z++) {
                    l.add(new BlockPos(x, min.getY(), z));
                }
            }
            return l;
        }

        /** "gui.guhs.guhscape.dorp.plek.&lt;type&gt;". */
        public String naamSleutel() {
            return "gui.guhs.guhscape.dorp.plek." + type;
        }
    }

    // =====================================================================================================================
    // anchors (change these to move a group)
    // =====================================================================================================================

    /** KS (scene coordinates, feet level 7 = on the grass): the farming patches' corner, the Hooibalenbaan's start. */
    static final int[] KS_TUIN = {17, 7, 108}, KS_BAAN = {169, 7, 58};
    /** KS stalls: counter middle (scene) + customer side; the Mika's (scene feet). */
    static final int[] KS_KOEK = {80, 7, 89}, KS_GROENTE = {88, 7, 89}, KS_KWAJONGEN = {82, 7, 92};
    /** TEST (world): the dorpsveld east of the POC test area. */
    public static final BlockPos TEST_TUIN = new BlockPos(46, 64, -28), TEST_BAAN = new BlockPos(44, 64, 14);
    /** TEST: the dorpsveld's ground box (world, x/z) and its feet level. */
    public static final int TEST_X0 = 38, TEST_X1 = 104, TEST_Z0 = -32, TEST_Z1 = 34, TEST_Y = 64;

    private static List<Plek> alle = List.of();
    @Nullable
    private static BlockPos voorOorsprong;

    private DorpPlekken() {
    }

    /** KS scene -> world. */
    public static BlockPos ks(int x, int y, int z) {
        return GsStad.oorsprong().offset(x, y, z);
    }

    public static BlockPos ksTuin() {
        return ks(KS_TUIN[0], KS_TUIN[1], KS_TUIN[2]);
    }

    public static BlockPos ksBaan() {
        return ks(KS_BAAN[0], KS_BAAN[1], KS_BAAN[2]);
    }

    public static BlockPos tuin(Plaats p) {
        return p == Plaats.KS ? ksTuin() : p == Plaats.GS ? nl.juiced.guhs.feature.guhscape.guhschool.GsTutorialPlekken.moestuin(0)[0].above() : TEST_TUIN;
    }

    public static BlockPos baan(Plaats p) {
        return p == Plaats.KS ? ksBaan() : p == Plaats.GS ? nl.juiced.guhs.feature.guhscape.guhschool.GsTutorialPlekken.parcours() : TEST_BAAN;
    }

    // =====================================================================================================================
    // the lists
    // =====================================================================================================================

    /** Everything, both places. */
    public static synchronized List<Plek> alle() {
        BlockPos o = GsStad.oorsprong();
        if (!o.equals(voorOorsprong)) {
            voorOorsprong = o;
            List<Plek> l = new ArrayList<>();
            for (Plaats p : Plaats.values()) {
                if (p == Plaats.GS) {
                    gs(l);   // (golf 3 tutorial: only two patches, no free tools/flasks)
                } else {
                    tuin(l, p, tuin(p));
                }
                baan(l, p, baan(p));
            }
            for (Dieverij.KraamPlek k : Dieverij.kraamPlekken()) {
                l.add(kraam(k.plaats(), k.kraam(), k.counter(), k.kant()));
            }
            for (Dieverij.KistPlek k : Dieverij.kistPlekken()) {
                l.add(enkel(k.plaats(), Soort.KIST, k.kist().id, k.pos(), GsSkill.DIEVERIJ, k.kist().level, k.plaats().name().toLowerCase() + "_kist_" + k.kist().id));
            }
            alle = Collections.unmodifiableList(l);
        }
        return alle;
    }

    @Nullable
    public static Plek van(String id) {
        for (Plek p : alle()) {
            if (p.id.equals(id)) {
                return p;
            }
        }
        return null;
    }

    /**
     * The thing whose box holds this block, or null. <b>For the tooltip</b>: {@code plek.skill} + {@code plek.level} is the
     * requirement ("Vereist: 2 Dieverij"); patches give the lowest crop of their kind, obstacles and stalls their own level.
     */
    @Nullable
    public static Plek op(BlockPos b) {
        for (Plek p : alle()) {
            if (p.bevat(b)) {
                return p;
            }
        }
        return null;
    }

    // ---- builders -------------------------------------------------------------------------------------------------------

    private static long kolom(int x, int z) {
        return ((long) x << 32) ^ (z & 0xffffffffL);
    }

    /** The farming corner (anchor = feet level at its corner; soil at y - 1). */
    private static void tuin(List<Plek> l, Plaats p, BlockPos f) {
        String pre = p.name().toLowerCase() + "_";
        l.add(vak(p, pre + "moestuin_1", Soort.MOESTUIN, f.offset(0, -1, 1), f.offset(5, -1, 2)));
        l.add(vak(p, pre + "moestuin_2", Soort.MOESTUIN, f.offset(0, -1, 6), f.offset(5, -1, 7)));
        l.add(vak(p, pre + "bloem", Soort.BLOEM, f.offset(8, -1, 3), f.offset(9, -1, 5)));
        l.add(vak(p, pre + "kruid", Soort.KRUID, f.offset(12, -1, 3), f.offset(13, -1, 4)));
        l.add(enkel(p, Soort.COMPOSTBAK, "compostbak", f.offset(10, 0, 8), GsSkill.LANDBOUW, 1, pre + "compostbak"));
        // (golf 3 afronding, user decision: no free starter kit in the world; the tool barrel and the herb table with free flasks and
        // the booklet are gone. The starter set comes after the tutorial; the slice's test command keeps giving the tools.)
        BlockPos w0 = f.offset(0, -1, 4), w1 = f.offset(5, -1, 4);
        l.add(blok(p, pre + "waterbak", Soort.WATERBAK, "waterbak", w0, w1, null, 0));
        l.add(blok(p, pre + "kikkerdril", Soort.KIKKERDRIL, "kikkerdril", f.offset(0, 0, 4), f.offset(5, 0, 4), null, 0));
        l.add(blok(p, pre + "brandnetels", Soort.BRANDNETEL, "brandnetels", f.offset(15, 0, 6), f.offset(16, 0, 7), null, 0));
    }

    /** GS (the Guhschool island): its two small vegetable patches. */
    private static void gs(List<Plek> l) {
        for (int i = 0; i < nl.juiced.guhs.feature.guhscape.guhschool.GsTutorialPlekken.MOESTUINEN.size(); i++) {
            BlockPos[] v = nl.juiced.guhs.feature.guhscape.guhschool.GsTutorialPlekken.moestuin(i);
            l.add(vak(Plaats.GS, nl.juiced.guhs.feature.guhscape.guhschool.GsTutorialPlekken.MOESTUINEN.get(i), Soort.MOESTUIN, v[0], v[1]));
        }
    }

    /** The frogspawn lies ON the water channel: reach it from the path beside the channel. Same for the water itself. */
    private static Plek blok(Plaats p, String id, Soort s, String type, BlockPos a, BlockPos b, @Nullable GsSkill sk, int lv) {
        BlockPos min = new BlockPos(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()));
        BlockPos max = new BlockPos(Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ()));
        int voetY = s == Soort.WATERBAK ? min.getY() + 1 : min.getY();
        return new Plek(id, p, s, type, min, max, min, sk, lv, null, rondom(min, max), voetY);
    }

    private static Plek vak(Plaats p, String id, Soort s, BlockPos min, BlockPos max) {
        int lv = Landbouw.laagsteLevel(s);
        return new Plek(id, p, s, s.name().toLowerCase(), min, max.above(), min, GsSkill.LANDBOUW, lv, null, rondom(min, max), min.getY() + 1);
    }

    /** A one-block thing at feet level (composter, barrel, chest...). */
    private static Plek enkel(Plaats p, Soort s, String type, BlockPos pos, @Nullable GsSkill sk, int lv, String id) {
        return new Plek(id, p, s, type, pos, pos, pos, sk, lv, null, rondom(pos, pos), pos.getY());
    }

    /** The tiles cardinally next to the footprint (not on it). */
    private static Set<Long> rondom(BlockPos min, BlockPos max) {
        Set<Long> s = new HashSet<>();
        for (int x = min.getX(); x <= max.getX(); x++) {
            s.add(kolom(x, min.getZ() - 1));
            s.add(kolom(x, max.getZ() + 1));
        }
        for (int z = min.getZ(); z <= max.getZ(); z++) {
            s.add(kolom(min.getX() - 1, z));
            s.add(kolom(max.getX() + 1, z));
        }
        return s;
    }

    /** A stall: counter (3 long) + the posts behind it + the canopy; customers stand in front of the counter. */
    private static Plek kraam(Plaats p, Dieverij.Kraam k, BlockPos c, Direction kant) {
        Direction terug = kant.getOpposite();
        Direction.Axis langs = kant.getAxis() == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        BlockPos a = c.relative(langs, -1), b = c.relative(langs, 1).relative(terug).above(3);
        BlockPos min = new BlockPos(Math.min(a.getX(), b.getX()), c.getY(), Math.min(a.getZ(), b.getZ()));
        BlockPos max = new BlockPos(Math.max(a.getX(), b.getX()), c.getY() + 3, Math.max(a.getZ(), b.getZ()));
        Set<Long> voor = new HashSet<>();
        for (int i = -1; i <= 1; i++) {
            BlockPos v = c.relative(langs, i).relative(kant);
            voor.add(kolom(v.getX(), v.getZ()));
        }
        return new Plek(p.name().toLowerCase() + "_kraam_" + k.id, p, Soort.KRAAM, k.id, min, max, c, GsSkill.DIEVERIJ, k.level, kant, voor, c.getY());
    }

    /** The agility course: one plek per obstacle (start tile = its only "reach" tile). */
    private static void baan(List<Plek> l, Plaats p, BlockPos a) {
        for (Behendigheid.Obstakel o : Behendigheid.baan(p)) {
            BlockPos min = a.offset(o.doos[0], o.doos[1], o.doos[2]), max = a.offset(o.doos[3], o.doos[4], o.doos[5]);
            BlockPos start = a.offset(o.start[0], o.start[1], o.start[2]);
            Set<Long> s = new HashSet<>();
            s.add(kolom(start.getX(), start.getZ()));
            l.add(new Plek(p.name().toLowerCase() + "_obstakel_" + o.id, p, Soort.OBSTAKEL, o.id, min, max, start, GsSkill.BEHENDIGHEID, o.level, null, s,
                    start.getY()));
        }
    }
}
