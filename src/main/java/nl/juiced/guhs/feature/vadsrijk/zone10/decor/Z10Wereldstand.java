package nl.juiced.guhs.feature.vadsrijk.zone10.decor;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10StandPayload;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;

/**
 * Zone 10 decor, the finishing slice (afwerking): the story's world changes the hall slices listed as "not drawn", per viewer like the rest of
 * {@link Z10Decor} (the server's blocks never change). Pure: places and the plan (what a viewer with this state sees); the client draws it
 * ({@code client.WereldstandClient}, {@code client.PersDuimen}, {@code client.Smokkelbootjes}).
 * <ul>
 * <li>after the raid ({@code zone10_duim_om}): smoke from the peaks and the cracks of De Platte Top, warm air up there (VERHAAL10 9.1, 12);
 * the thumbs of De Grote Pers still (before: they press, within 64 blocks), hall 6 warm (its cold lamps glow warm, a campfire on De Kade, two
 * lanterns in Het Duimtuintje);</li>
 * <li>after the Bergeshart ({@code zone10_hart}): the three drill towers of hall 5 still (before: dust, smoke and the grind), with candy heads;</li>
 * <li>refugees in De Vluchthoek after hq01, hq06 and hq08, stalls with goods and sellers in hall 7 after hq08 (SPELEN10 10);</li>
 * <li>strike signs in Dieptal after hq03 until the heart (SPELEN10 10), smuggler boat lights on the lake of De Glimgrot at night after hq02.</li>
 * </ul>
 * The positions come from the built tiles (guhs_vw_tools/z10afwerking/{toppen,meer,plekken}.py read them); anchors win where there are any.
 */
public final class Z10Wereldstand {
    private Z10Wereldstand() {
    }

    private static boolean vlag(Z10StandPayload s, String vlag) {
        int i = Z10Stand.VLAGGEN.indexOf(vlag);
        return i >= 0 && (s.vlaggen() >> i & 1) != 0;
    }

    private static BlockPos plek(String id, BlockPos anders) {
        BlockPos b = Z10WereldPlekken.plek(id);
        return b == null ? anders : b;
    }

    // ---- the plan -----------------------------------------------------------------------------------------------------------------------
    /** After the raid the chimneys in the peaks smoke again and De Platte Top is warm. */
    public static boolean rook(Z10StandPayload s) {
        return vlag(s, Z10Ids.VLAG_DUIM_OM);
    }

    /** The thumbs of De Grote Pers press until the raid. */
    public static boolean duimenBewegen(Z10StandPayload s) {
        return !vlag(s, Z10Ids.VLAG_DUIM_OM);
    }

    /** Hall 6 coloured back: warm lamps, the campfire on the quay. */
    public static boolean pers6Warm(Z10StandPayload s) {
        return vlag(s, Z10Ids.VLAG_DUIM_OM);
    }

    /** The drills of hall 5 run until the Bergeshart is pink; then they stand still with candy heads. */
    public static boolean borenDraaien(Z10StandPayload s) {
        return !vlag(s, Z10Ids.VLAG_HART);
    }

    public static boolean snoepkoppen(Z10StandPayload s) {
        return vlag(s, Z10Ids.VLAG_HART);
    }

    /** Strike signs in Dieptal: hq03 done ({@link Z10Decor#STAKING}) and the heart not yet pink (after hq06 the strike is over). */
    public static boolean stakingsborden(Z10StandPayload s, int bits) {
        return (bits & Z10Decor.STAKING) != 0 && !vlag(s, Z10Ids.VLAG_HART);
    }

    /** How many refugees stand in De Vluchthoek: 2 after hq01, 2 more after hq06 (the heart), 3 more after hq08. */
    public static int vluchtelingen(Z10StandPayload s) {
        int n = 0;
        if ((s.vlaggen() >> Z10Stand.BIT_HAL1 & 1) != 0) {
            n += 2;
        }
        if (vlag(s, Z10Ids.VLAG_HART)) {
            n += 2;
        }
        if (vlag(s, Z10Ids.VLAG_KLAAR)) {
            n += 3;
        }
        return Math.min(n, VLUCHTHOEK.size());
    }

    /** The refugee stalls of hall 7 have goods and sellers after hq08. */
    public static boolean kraampjes(Z10StandPayload s) {
        return vlag(s, Z10Ids.VLAG_KLAAR);
    }

    /** Smuggler boats sail at night once the smuggler's route is his (hq02). */
    public static boolean bootjes(Z10StandPayload s, boolean nacht) {
        return nacht && vlag(s, Z10Ids.VLAG_SMOKKELROUTE);
    }

    // ---- 1. smoke: the peaks and De Platte Top ---------------------------------------------------------------------------------------
    /** The highest peaks of De Zaagrug round De Grote Pers and the heart (top of the tiles + 1): the chimneys. */
    public static final List<BlockPos> TOPPEN = List.of(new BlockPos(5132, 318, -3262), new BlockPos(5054, 318, -3253), new BlockPos(5210, 313, -3262),
            new BlockPos(5180, 313, -3167), new BlockPos(5118, 313, -3096), new BlockPos(4990, 317, -3221));

    /** The middle of the thumbprint on De Platte Top (hal3: east of the shaft house). */
    public static Vec3 platteTop() {
        BlockPos b = plek("zone10_platte_top", new BlockPos(5098, 262, -2919));
        return new Vec3(b.getX() - 8.5, b.getY(), b.getZ() + 7.5);
    }

    /** The three cracks in the print (between its ridges, stand 262): cold before the raid, smoking after. */
    public static List<BlockPos> spleten() {
        BlockPos b = plek("zone10_platte_top", new BlockPos(5098, 262, -2919));
        return List.of(b.offset(-13, 0, 6), b.offset(-6, 0, 7), b.offset(-8, 0, 10));
    }

    /** On De Platte Top (for the warm air): within 36 blocks of the print, above 245. */
    public static boolean opPlatteTop(double x, double y, double z) {
        Vec3 m = platteTop();
        return y > 245 && Mth.square(x - m.x) + Mth.square(z - m.z) < 36 * 36;
    }

    // ---- 2. the thumbs of De Grote Pers --------------------------------------------------------------------------------------------------
    /** The thumbs' middle (x) and their frames (z): hal_6.py persen(); the slot in the roof is y 118..124. */
    public static final int DUIM_X = 5381, DUIM_ONDER = 119, DUIM_BOVEN = 165, SLEUF_X0 = 5372, SLEUF_X1 = 5390;
    public static final int[] DUIM_Z = {-3177, -3146, -3115};
    /** How high a thumb goes before it presses (blocks), and how near (horizontally) the viewer must be to see it move. */
    public static final float DUIM_HOOG = 3.2f;
    public static final double DUIM_BIJ = 64;
    private static final int PERIODE = 200;

    /** Is (x, y, z) a cell of thumb {@code n} (0..2) of this material? The built capsule (a little wider than the build formula: the tiles are a shell) plus its four rods. */
    public static boolean duimCel(int n, int x, int y, int z, BlockState st) {
        int cz = DUIM_Z[n];
        if (y < DUIM_ONDER - 1 || y > DUIM_BOVEN) {
            return false;
        }
        if (y >= 163) {   // the four basalt rods to the beam
            return st.is(Blocks.POLISHED_BASALT) && (x == DUIM_X - 4 || x == DUIM_X + 3) && (z == cz - 2 || z == cz + 1);
        }
        if (!(st.is(Blocks.IRON_BLOCK) || st.is(Blocks.SMOOTH_STONE) || st.is(Blocks.POLISHED_ANDESITE) || st.is(Blocks.SMOOTH_QUARTZ))) {
            return false;
        }
        if (y <= 124 && (x <= SLEUF_X0 || x >= SLEUF_X1 || z < cz - 5 || z > cz + 4)) {
            return false;   // (inside the slot only: its walls are the fortress)
        }
        double a = (x - DUIM_X - 0.5) / 8.2, b = (z - cz - 0.5) / 5.6, c = Math.min(y - 128.0, 0) / 9.5;
        return a * a + b * b + c * c <= 1;
    }

    /** How far thumb n is lifted at this game time: rests, rises slowly, then presses down in a few ticks (BOEM at {@link #duimBoem}). */
    public static float duimHoogte(int n, double tijd) {
        double p = ((tijd + n * 67) % PERIODE + PERIODE) % PERIODE;
        if (p < 110) {
            return 0;
        }
        if (p < 185) {
            double t = (p - 110) / 75;
            return (float) (DUIM_HOOG * t * t * (3 - 2 * t));
        }
        if (p < 191) {
            double t = (p - 185) / 6;
            return (float) (DUIM_HOOG * (1 - t * t));
        }
        return 0;
    }

    /** True in the one tick the thumb hits the bottom. */
    public static boolean duimBoem(int n, long tijd) {
        return ((tijd + n * 67) % PERIODE + PERIODE) % PERIODE == 191;
    }

    // ---- 3. hall 6 warm ----------------------------------------------------------------------------------------------------------------
    /** Cold -> warm in hall 6 (a swap of the same light and the same shape: sea lantern 15 -> shroomlight 15, the grey panes before them -> orange). */
    public static final Map<BlockState, BlockState> WARM = new IdentityHashMap<>();

    static {
        WARM.put(Blocks.SEA_LANTERN.defaultBlockState(), Blocks.SHROOMLIGHT.defaultBlockState());
        for (BlockState st : Blocks.LIGHT_GRAY_STAINED_GLASS_PANE.getStateDefinition().getPossibleStates()) {
            WARM.put(st, Blocks.ORANGE_STAINED_GLASS_PANE.withPropertiesOf(st));
        }
    }

    /** The campfire on De Kade (free quay floor west of the cushion) and its three seats, the two lanterns of Het Duimtuintje. */
    public static Map<BlockPos, BlockState> pers6Blokken() {
        Map<BlockPos, BlockState> uit = new java.util.LinkedHashMap<>();
        BlockPos v = new BlockPos(5295, 78, -3152);
        uit.put(v, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        BlockState trap = Blocks.SPRUCE_STAIRS.defaultBlockState();
        uit.put(v.west(2), trap.setValue(StairBlock.FACING, Direction.WEST));
        uit.put(v.east(2), trap.setValue(StairBlock.FACING, Direction.EAST));
        uit.put(v.south(2), trap.setValue(StairBlock.FACING, Direction.SOUTH));
        BlockPos t = plek("zone10_duimtuintje", new BlockPos(5438, 95, -3196));
        uit.put(t.offset(-5, 0, -3), Blocks.LANTERN.defaultBlockState());
        uit.put(t.offset(2, 0, 7), Blocks.LANTERN.defaultBlockState());
        return uit;
    }

    // ---- 2b. the drill towers of hall 5 ------------------------------------------------------------------------------------------------
    /** Drill tower n (1..3): the foot anchor (hal5: the boorkop's anchor) and the direction to the heart (unit, xz). */
    public record Boor(int n, Vec3 anker, Vec3 naarHart, Vec3 kop, Vec3 toren, Vec3 bitBuiten, Vec3 bitBinnen, Vec3 instap) {
    }

    private static final BlockPos[] BOOR_ANKER = {new BlockPos(4968, 70, -3301), new BlockPos(5204, 70, -3334), new BlockPos(5188, 70, -3219)};

    /** The heart's axis (hal_5_bouw HC) and its radius at the booms' height (y 100.5): the bit enters there. */
    public static final double HART_X = 5091.5, HART_Z = -3281.5, BOOR_Y = 100.5, HART_R = 10.6;

    public static Boor boor(int n) {
        BlockPos a = plek("zone10_boortoren_" + n, BOOR_ANKER[n - 1]);
        BlockPos h = Z10WereldPlekken.plek("zone10_bergeshart");
        double hx = h == null ? HART_X : HART_X, hz = h == null ? HART_Z : HART_Z;   // (the anchor is inside the crystal; the axis is exact)
        Vec3 an = new Vec3(a.getX() + 0.5, a.getY(), a.getZ() + 0.5);
        Vec3 u = new Vec3(hx - an.x, 0, hz - an.z).normalize();
        Vec3 kop = an.subtract(u.scale(3.5));   // (hal_5_bouw: the anchor is 3.5 past the drill head toward the heart)
        Vec3 toren = kop.subtract(u.scale(7.5));
        Vec3 buiten = new Vec3(hx - u.x * (HART_R + 5), BOOR_Y, hz - u.z * (HART_R + 5));
        Vec3 binnen = new Vec3(hx - u.x * (HART_R - 3.5), BOOR_Y, hz - u.z * (HART_R - 3.5));
        Vec3 instap = new Vec3(hx - u.x * HART_R, BOOR_Y, hz - u.z * HART_R);
        return new Boor(n, an, u, kop, toren, buiten, binnen, instap);
    }

    /** The candy for a drill head cell: iron -> white, blackstone -> pink (the spiral stays a spiral: a zuurstok). Null = not a drill cell. */
    @Nullable
    public static BlockState snoep(BlockState st) {
        if (st.is(Blocks.IRON_BLOCK)) {
            return Blocks.WHITE_CONCRETE.defaultBlockState();
        }
        if (st.is(Blocks.POLISHED_BLACKSTONE)) {
            return Blocks.PINK_WOOL.defaultBlockState();
        }
        return null;
    }

    // ---- 4. refugees, stalls, strike signs, boats --------------------------------------------------------------------------------------
    /** A figure: where, which way it looks, its model (zone-10 npc models), a child or not. */
    public record Figuur(Vec3 waar, float yaw, String model, float schaal) {
    }

    private static final String VLUCHTELING = "vr_zone10_npc_vluchteling", KIND = "vr_zone10_npc_vluchtelingkind";

    private static Figuur kijkNaar(double x, double y, double z, double nx, double nz, String model) {
        float yaw = (float) Math.toDegrees(Math.atan2(-(nx - x), nz - z));
        return new Figuur(new Vec3(x, y, z), yaw, model, model.equals(KIND) ? 0.72f : 0.95f);
    }

    /** De Vluchthoek (hal1: tents and bunks at 5274, 76, -2422; free floor checked on the tiles), in the order they come. */
    public static final List<Figuur> VLUCHTHOEK;

    static {
        double cx = 5274.5, cz = -2421.5, y = 76;
        List<Figuur> l = new ArrayList<>();
        double[][] p = {{5262.5, -2423.5}, {5282.5, -2437.5}, {5266.5, -2411.5}, {5288.5, -2426.5}, {5257.5, -2432.5}, {5276.5, -2414.5}, {5292.5, -2417.5}};
        String[] m = {VLUCHTELING, VLUCHTELING, KIND, VLUCHTELING, KIND, VLUCHTELING, VLUCHTELING};
        for (int i = 0; i < p.length; i++) {
            l.add(kijkNaar(p[i][0], y, p[i][1], cx, cz, m[i]));
        }
        VLUCHTHOEK = List.copyOf(l);
    }

    /** The three refugee stalls of hall 7 (hal_7.py: counters of slab + two barrels at z, posts at x/x+3). */
    public static final int[][] KRAAMPJES = {{5570, -2925}, {5584, -2921}, {5598, -2917}};
    public static final int Y7 = 90;

    /** After hq08: a seller behind each counter (looking north, onto the square). */
    public static List<Figuur> verkopers() {
        List<Figuur> l = new ArrayList<>();
        for (int i = 0; i < KRAAMPJES.length; i++) {
            int[] k = KRAAMPJES[i];
            l.add(new Figuur(new Vec3(k[0] + 2.0, Y7, k[1] + 1.9), 180f, i == 1 ? KIND : VLUCHTELING, i == 1 ? 0.72f : 0.95f));
        }
        return l;
    }

    /** The goods on the two barrels of each counter, and a little sign in front of each stall (text {@link #kraamTekst}). */
    public static Map<BlockPos, BlockState> kraamWaren() {
        Map<BlockPos, BlockState> uit = new java.util.LinkedHashMap<>();
        BlockState[][] waren = {{Blocks.LIGHT_GRAY_CARPET.defaultBlockState(), Blocks.WHITE_CANDLE.defaultBlockState()},
                {Blocks.POTTED_AZURE_BLUET.defaultBlockState(), Blocks.FLOWER_POT.defaultBlockState()},
                {Blocks.CAKE.defaultBlockState(), Blocks.LANTERN.defaultBlockState()}};
        for (int i = 0; i < KRAAMPJES.length; i++) {
            int[] k = KRAAMPJES[i];
            uit.put(new BlockPos(k[0] + 1, Y7 + 1, k[1]), waren[i][0]);
            uit.put(new BlockPos(k[0] + 2, Y7 + 1, k[1]), waren[i][1]);
            uit.put(kraamBord(i), Blocks.SPRUCE_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, 8));
        }
        return uit;
    }

    public static BlockPos kraamBord(int i) {
        return new BlockPos(KRAAMPJES[i][0] - 1, Y7, KRAAMPJES[i][1] - 1);
    }

    /** Lang key of line r (0..3) of stall sign i. */
    public static String kraamTekst(int i, int r) {
        return "vadsrijk.zone10afwerking.kraam." + i + "." + r;
    }

    /** The strike signs in front of the ploeghuis of Dieptal (free floor round {@code zone10_staking}), facing the town (west). */
    public static List<BlockPos> stakingsBorden() {
        BlockPos s = plek("zone10_staking", new BlockPos(5201, 82, -2956));
        return List.of(s.offset(-2, 0, -5), s.offset(2, 0, -5), s.offset(-2, 0, 7), s.offset(2, 0, 7));
    }

    public static BlockState stakingsBord() {
        return Blocks.SPRUCE_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, 4);
    }

    /** Lang key of line r (0..3) of strike sign i. */
    public static String stakingTekst(int i, int r) {
        return "vadsrijk.zone10afwerking.staking." + i + "." + r;
    }

    /** The night round of the smuggler boats on the lake of De Glimgrot (open water, at least 3.6 from any shore; meer.py on the tiles). */
    public static final double[][] BOOT_RONDE = {{5262, -2578}, {5248, -2602}, {5242, -2630}, {5238, -2655}, {5238, -2690}, {5250, -2712}, {5266, -2708},
            {5280, -2690}, {5288, -2668}, {5292, -2648}, {5292, -2626}, {5282, -2604}, {5270, -2586}};
    /** The water's surface (top water block 56). */
    public static final double MEER_Y = 57.0;
    public static final int BOOTJES = 3;
    public static final double BOOT_SNELHEID = 0.08;   // blocks per tick

    private static double rondeLengte() {
        double l = 0;
        for (int i = 0; i < BOOT_RONDE.length; i++) {
            double[] a = BOOT_RONDE[i], b = BOOT_RONDE[(i + 1) % BOOT_RONDE.length];
            l += Math.hypot(b[0] - a[0], b[1] - a[1]);
        }
        return l;
    }

    public static final double RONDE = rondeLengte();

    /** Boat k (0..2) at this game time: x, z and its heading (radians, atan2 of the way it goes). */
    public static double[] boot(int k, double tijd) {
        double s = ((tijd * BOOT_SNELHEID + k * RONDE / BOOTJES) % RONDE + RONDE) % RONDE;
        for (int i = 0; i < BOOT_RONDE.length; i++) {
            double[] a = BOOT_RONDE[i], b = BOOT_RONDE[(i + 1) % BOOT_RONDE.length];
            double l = Math.hypot(b[0] - a[0], b[1] - a[1]);
            if (s <= l) {
                double t = s / l;
                return new double[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, Math.atan2(b[1] - a[1], b[0] - a[0])};
            }
            s -= l;
        }
        return new double[] {BOOT_RONDE[0][0], BOOT_RONDE[0][1], 0};
    }

    /** All the per-viewer things of this class that hold vanilla blocks (for the tests: same light, no ticking). */
    public static List<Block> blokken() {
        return List.of(Blocks.CAMPFIRE, Blocks.SPRUCE_STAIRS, Blocks.LANTERN, Blocks.SPRUCE_SIGN, Blocks.WHITE_CONCRETE, Blocks.PINK_WOOL);
    }
}
