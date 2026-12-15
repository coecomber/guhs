package nl.juiced.guhs.feature.guhscape.quest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import nl.juiced.guhs.feature.guhscape.stad.GsStad;

/**
 * Where the quests' things stand (both sides: the client's menu asks {@link #soort}). Two places, both placed by own code
 * ({@link GsQuestBouw}), never in the town's structure pieces:
 * <ul>
 *   <li><b>Knabbelstede</b> (scene coordinates of {@code GsKnabbelstedeData}, feet on the grass at y 7): the nests in the Kippenhof,
 *   the grinding corner against the east wall of molen De Knarsende Wiek (hopper on the flour bin, lever on the wall, spinning
 *   wheel; the mill has no upper floor and its door is shut, so the "boven in de molen" of VERHAAL sits outside), the nail with the
 *   shears beside Boerin Kluwen's door, and Het Scheve Torentje of the inventor on the green between the mill and the square, with
 *   the practice target in its garden;</li>
 *   <li><b>the proefveld</b> (a copy of all of it on its own grass square east of the POC test area, world x
 *   {@link #PROEF_X}.., z {@link #PROEF_Z}.., feet y 64): {@code /guhs guhscape quest proefveld} builds it and takes you there.</li>
 * </ul>
 * The lead can move things by changing the coordinates here (scene / proefveld local).
 */
public final class GsQuestPlekken {
    public enum Soort {
        NEST, TRECHTER, HENDEL, MEELBAK, SPINNEWIEL, SPIJKER, OEFENSCHIJF
    }

    // ---- Knabbelstede (scene x, y, z) ---------------------------------------------------------------------------------------
    /** The nests: the hay block (feet level); the egg block sits on top. */
    static final int[][] NESTEN = {{85, 7, 50}, {85, 7, 53}};
    static final int[] MEELBAK = {48, 7, 67}, TRECHTER = {48, 8, 67}, HENDEL = {48, 8, 66}, SPINNEWIEL = {48, 7, 64};
    static final int[] SPIJKER = {47, 8, 33};
    /** Het Scheve Torentje: the base's north-west corner (5 x 5), its door faces east. */
    static final int[] TOREN = {57, 7, 76};
    static final int[] SCHIJF = {50, 9, 79}, SCHIETPLEK = {55, 7, 79};
    /** The two meadow gates that open (the animals stay in by their home radius). */
    static final int[][] HEKKEN = {{66, 7, 18}, {42, 8, 38}};
    /** The meadows: centre x, y, z and home radius (cows, sheep). */
    static final int[] KOEIEN = {75, 8, 10, 6}, SCHAPEN = {27, 7, 34, 10};
    /** The grain fields (x1, z1, x2, z2; the wheat stands at y 7). */
    static final int[][] VELDEN = {{27, 84, 44, 94}, {27, 96, 44, 104}};
    /** Extra townsguhs: Molenaar Wiekewaai at his grinding corner, the inventor in front of his tower (x, y, z, yaw). */
    static final int[] MOLENAAR = {50, 7, 69}, UITVINDER = {63, 7, 78};
    static final float MOLENAAR_YAW = 90f, UITVINDER_YAW = 270f;

    // ---- the proefveld (world) ------------------------------------------------------------------------------------------------
    public static final int PROEF_X = 100, PROEF_Z = -12, PROEF_Y = 64, PROEF_MAAT = 25;
    static final int[][] P_NESTEN = {{2, 0, 6}};
    static final int[] P_MEELBAK = {7, 0, 7}, P_TRECHTER = {7, 1, 7}, P_HENDEL = {7, 1, 8}, P_SPINNEWIEL = {7, 0, 10}, P_SPIJKER = {10, 1, 7};
    static final int[] P_SCHIJF = {20, 2, 21}, P_SCHIETPLEK = {20, 0, 16};
    static final int[] P_VELD = {13, 6, 15, 8};
    static final int[] P_WEI = {2, 13, 10, 21};
    /** The townsguhs on the proefveld (id, local x, z). */
    static final String[] P_NPC = {"kok_puddingbeen", "boerin_kluwen", "molenaar_wiekewaai", "uitvinder_vergeetbout", "koopman_allesheb", "oma_opraap"};
    static final int[][] P_NPC_PLEK = {{4, 2}, {8, 2}, {12, 2}, {16, 2}, {20, 2}, {23, 6}};

    private static Map<Long, Soort> kaart;
    private static BlockPos kaartVoor;

    private GsQuestPlekken() {
    }

    public static BlockPos stad(int[] s) {
        return GsStad.oorsprong().offset(s[0], s[1], s[2]);
    }

    public static BlockPos proef(int[] l) {
        return new BlockPos(PROEF_X + l[0], PROEF_Y + l[1], PROEF_Z + l[2]);
    }

    public static BlockPos proefveldMidden() {
        return new BlockPos(PROEF_X + 12, PROEF_Y, PROEF_Z + 10);
    }

    /** Every clickable spot and what it is (built once; rebuilt if the town's origin moved). */
    static synchronized Map<Long, Soort> kaart() {
        BlockPos o = GsStad.oorsprong();
        if (kaart == null || !o.equals(kaartVoor)) {
            Map<Long, Soort> m = new HashMap<>();
            for (int[] n : NESTEN) {
                m.put(stad(n).asLong(), Soort.NEST);
                m.put(stad(n).above().asLong(), Soort.NEST);
            }
            for (int[] n : P_NESTEN) {
                m.put(proef(n).asLong(), Soort.NEST);
                m.put(proef(n).above().asLong(), Soort.NEST);
            }
            m.put(stad(MEELBAK).asLong(), Soort.MEELBAK);
            m.put(stad(TRECHTER).asLong(), Soort.TRECHTER);
            m.put(stad(HENDEL).asLong(), Soort.HENDEL);
            m.put(stad(SPINNEWIEL).asLong(), Soort.SPINNEWIEL);
            m.put(stad(SPIJKER).asLong(), Soort.SPIJKER);
            m.put(stad(SCHIJF).asLong(), Soort.OEFENSCHIJF);
            m.put(proef(P_MEELBAK).asLong(), Soort.MEELBAK);
            m.put(proef(P_TRECHTER).asLong(), Soort.TRECHTER);
            m.put(proef(P_HENDEL).asLong(), Soort.HENDEL);
            m.put(proef(P_SPINNEWIEL).asLong(), Soort.SPINNEWIEL);
            m.put(proef(P_SPIJKER).asLong(), Soort.SPIJKER);
            m.put(proef(P_SCHIJF).asLong(), Soort.OEFENSCHIJF);
            kaart = m;
            kaartVoor = o;
        }
        return kaart;
    }

    /** What quest thing is this block (null: none)? */
    @Nullable
    public static Soort soort(BlockPos b) {
        return kaart().get(b.asLong());
    }

    /** A ripe ear of grain one may pick (in the town's fields or the proefveld's patch)? */
    public static boolean isGraan(BlockGetter level, BlockPos b) {
        BlockState st = level.getBlockState(b);
        if (!st.is(Blocks.WHEAT) || !(st.getBlock() instanceof CropBlock c) || !c.isMaxAge(st)) {
            return false;
        }
        return inVeld(b);
    }

    /** Inside one of the grain fields (any age)? */
    static boolean inVeld(BlockPos b) {
        BlockPos o = GsStad.oorsprong();
        int sx = b.getX() - o.getX(), sz = b.getZ() - o.getZ();
        if (b.getY() == o.getY() + 7) {
            for (int[] v : VELDEN) {
                if (sx >= v[0] && sx <= v[2] && sz >= v[1] && sz <= v[3]) {
                    return true;
                }
            }
        }
        int lx = b.getX() - PROEF_X, lz = b.getZ() - PROEF_Z;
        return b.getY() == PROEF_Y && lx >= P_VELD[0] && lx <= P_VELD[2] && lz >= P_VELD[1] && lz <= P_VELD[3];
    }

    /** The nest base (hay block) of a nest spot (the hay or the egg on it). */
    static BlockPos nestVoet(BlockPos b, BlockGetter level) {
        return level.getBlockState(b).is(Blocks.HAY_BLOCK) ? b : b.below();
    }

    /** All nest bases (town + proefveld). */
    static List<BlockPos> nesten() {
        List<BlockPos> l = new ArrayList<>();
        for (int[] n : NESTEN) {
            l.add(stad(n));
        }
        for (int[] n : P_NESTEN) {
            l.add(proef(n));
        }
        return l;
    }

    /** Where to stand to shoot at this target (the straw mat in front of it). */
    static BlockPos schietplekVoor(BlockPos schijf) {
        return schijf.equals(proef(P_SCHIJF)) ? proef(P_SCHIETPLEK) : stad(SCHIETPLEK);
    }

    /** The nearest of the given spots to the player (town or proefveld copy). */
    static BlockPos dichtste(BlockPos bij, BlockPos stad, BlockPos proef) {
        return bij.distSqr(stad) <= bij.distSqr(proef) ? stad : proef;
    }

    /** Is the player nearer to the proefveld than to Knabbelstede? */
    static boolean opProefveld(BlockPos bij) {
        return bij.distSqr(proefveldMidden()) < bij.distSqr(GsStad.oorsprong().offset(75, 7, 75));
    }

    /** The box of the proefveld (for its animals). */
    static AABB proefDoos() {
        return new AABB(PROEF_X - 2, PROEF_Y - 4, PROEF_Z - 2, PROEF_X + PROEF_MAAT + 2, PROEF_Y + 12, PROEF_Z + PROEF_MAAT + 2);
    }

    /** Is this one of our own blocks inside the town box (so the town's check can skip it)? */
    public static boolean eigenInStad(BlockPos b) {
        return GsQuestBouw.EIGEN.contains(b.asLong());
    }

    static Direction oost() {
        return Direction.EAST;
    }
}
