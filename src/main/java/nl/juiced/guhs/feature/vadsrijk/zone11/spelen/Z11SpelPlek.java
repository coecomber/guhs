package nl.juiced.guhs.feature.vadsrijk.zone11.spelen;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;

/**
 * Where the four games of zone 11 are: always by anchor id from {@link Z11WereldPlekken} (the contract's numbers now, the land1..3 slices'
 * later), with a fallback on a contract anchor for the spots no source knows yet. Which way a game faces comes from its start block
 * ({@link Z11SpelBlok}, its FACING points to where the player stands) near the anchor; without one a default. Tests move a spot with
 * {@link #test}.
 * <ul>
 * <li>{@code zone11_geefronde}: the middle of the square of Stilleveen where you start (else {@code zone11_stilleveen}); optional
 * {@code zone11_geeftafel_1..6} (the six long tables) and {@code zone11_geefkraam_1..4} (soup, socks, lamps, cookies), else they stand round
 * the middle; the pump {@code zone11_dorpspomp_stilleveen}.</li>
 * <li>{@code zone11_leidingpaneel_<zuid|oost|noord>}: the panel block at the foot of the wall in each pump station (else
 * {@code zone11_pomp_<station>}).</li>
 * <li>{@code zone11_stempelspel}: where you stand at Het Grote Loket (else {@code zone11_loket}).</li>
 * <li>{@code zone11_posterplein_<1..3>}: the middle of the three poster squares of Grauwhoven (else beside the Plein van de Wachtrij, Het
 * Grote Loket and De Omroeptoren).</li>
 * </ul>
 */
public final class Z11SpelPlek {
    private static final Map<String, Vec3> TEST = new ConcurrentHashMap<>();
    private static final Map<String, Direction> TEST_RICHTING = new ConcurrentHashMap<>();
    public static final List<String> STATIONS = List.of("zuid", "oost", "noord");
    public static final int WIJKEN = 3;
    /** The ids the games read (the dev command lists them). */
    public static final List<String> IDS;
    static {
        List<String> l = new java.util.ArrayList<>(List.of("zone11_geefronde", "zone11_dorpspomp_stilleveen"));
        for (int i = 1; i <= 6; i++) {
            l.add("zone11_geeftafel_" + i);
        }
        for (int i = 1; i <= 4; i++) {
            l.add("zone11_geefkraam_" + i);
        }
        for (String s : STATIONS) {
            l.add("zone11_leidingpaneel_" + s);
        }
        l.add("zone11_stempelspel");
        for (int i = 1; i <= WIJKEN; i++) {
            l.add("zone11_posterplein_" + i);
        }
        IDS = List.copyOf(l);
    }

    private Z11SpelPlek() {
    }

    /** The middle of the block's floor of this anchor (a test spot first), or null. */
    @Nullable
    public static Vec3 van(String id) {
        Vec3 t = TEST.get(id);
        if (t != null) {
            return t;
        }
        BlockPos b = Z11WereldPlekken.plek(id);
        return b == null ? null : Vec3.atBottomCenterOf(b);
    }

    /** The first of these ids that is known; never null (the last fallback is the arrival in Zuchtdorp). */
    public static Vec3 eerste(String... ids) {
        for (String id : ids) {
            Vec3 v = van(id);
            if (v != null) {
                return v;
            }
        }
        return Vec3.atBottomCenterOf(Z11WereldPlekken.AANKOMST);
    }

    /** Is this anchor known in the real data or a test (not a fallback)? */
    public static boolean bekend(String id) {
        return TEST.containsKey(id) || Z11WereldPlekken.plek(id) != null && !TEST_ALLEEN;
    }

    /** (tests) only test spots count as known (the contract's preliminary numbers are ignored). */
    public static boolean TEST_ALLEEN;

    // ---- the four games ----------------------------------------------------------------------------------------------------------------

    public static Vec3 geefronde() {
        return eerste("zone11_geefronde", "zone11_stilleveen");
    }

    public static Vec3 paneel(String station) {
        return eerste("zone11_leidingpaneel_" + station, "zone11_pomp_" + station);
    }

    public static Vec3 loket() {
        return eerste("zone11_stempelspel", "zone11_loket");
    }

    public static Vec3 plein(int wijk) {
        Vec3 v = van("zone11_posterplein_" + wijk);
        if (v != null) {
            return v;
        }
        return switch (wijk) {
            case 1 -> eerste("zone11_wachtrijplein").add(26, 0, 0);
            case 2 -> eerste("zone11_loket").add(0, 0, -32);
            default -> eerste("zone11_omroeptoren").add(30, 0, 0);
        };
    }

    /** The station nearest to this spot. */
    public static String station(Vec3 v) {
        String best = STATIONS.get(0);
        for (String s : STATIONS) {
            if (paneel(s).distanceToSqr(v) < paneel(best).distanceToSqr(v)) {
                best = s;
            }
        }
        return best;
    }

    /** The poster square nearest to this spot. */
    public static int wijk(Vec3 v) {
        int best = 1;
        for (int i = 2; i <= WIJKEN; i++) {
            if (plein(i).distanceToSqr(v) < plein(best).distanceToSqr(v)) {
                best = i;
            }
        }
        return best;
    }

    /**
     * Which way a game at this spot faces: the FACING of a start block within 4 blocks (it points to where the player stands), else
     * {@code standaard}.
     */
    public static Direction richting(ServerLevel level, Vec3 waar, String testId, Direction standaard) {
        Direction t = TEST_RICHTING.get(testId);
        if (t != null) {
            return t;
        }
        BlockPos m = BlockPos.containing(waar);
        if (!level.isLoaded(m)) {
            return standaard;
        }
        for (BlockPos b : BlockPos.betweenClosed(m.offset(-4, -2, -4), m.offset(4, 3, 4))) {
            BlockState s = level.getBlockState(b);
            if (s.getBlock() instanceof Z11SpelBlok && s.hasProperty(HorizontalDirectionalBlock.FACING)) {
                return s.getValue(HorizontalDirectionalBlock.FACING);
            }
        }
        return standaard;
    }

    /** (tests) puts an anchor here. */
    public static void test(String id, Vec3 v) {
        TEST.put(id, v);
    }

    public static void testRichting(String id, Direction d) {
        TEST_RICHTING.put(id, d);
    }

    public static void testWeg() {
        TEST.clear();
        TEST_RICHTING.clear();
        TEST_ALLEEN = false;
    }
}
