package nl.juiced.guhs.feature.vadsrijk.zone10.spelen;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;

/**
 * Where the four games of zone 10 are: always by anchor id from {@link Z10WereldPlekken} (the contract's numbers now, the hall slices' later),
 * with a fallback for the game spots no source knows yet (an own anchor id the hall slice may set: {@code zone10_echospel}, near the feet
 * of the kings; {@code zone10_kristalstemmen}, where you stand to tune). Tests move a spot with {@link #test}.
 */
public final class Z10SpelPlek {
    private static final Map<String, Vec3> TEST = new ConcurrentHashMap<>();
    /** The ids the games read (the dev command lists them). */
    public static final java.util.List<String> IDS = java.util.List.of("zone10_lorrietoren", "zone10_echospel", "zone10_koningslaan", "zone10_kristalstemmen",
            "zone10_hartplatform", "zone10_kristal_1", "zone10_kristal_2", "zone10_kristal_3", "zone10_kristal_4", "zone10_kristal_5", "zone10_kristal_6",
            "zone10_kristal_7", "zone10_koekjespers", "zone10_vluchthoek");

    private Z10SpelPlek() {
    }

    /** The middle of the block's floor of this anchor (a test spot first), or null. */
    @Nullable
    public static Vec3 van(String id) {
        Vec3 t = TEST.get(id);
        if (t != null) {
            return t;
        }
        BlockPos b = Z10WereldPlekken.plek(id);
        return b == null ? null : Vec3.atBottomCenterOf(b);
    }

    /** The first of these ids that is known; never null (the last fallback is the hall's middle). */
    public static Vec3 eerste(String... ids) {
        for (String id : ids) {
            Vec3 v = van(id);
            if (v != null) {
                return v;
            }
        }
        return Vec3.atBottomCenterOf(Z10WereldPlekken.ONDERDAK);
    }

    /** Is this anchor known in the real data (not a test spot, not a fallback)? */
    public static boolean echt(String id) {
        return Z10WereldPlekken.plek(id) != null;
    }

    /** (tests) puts an anchor here. */
    public static void test(String id, Vec3 v) {
        TEST.put(id, v);
    }

    public static void testWeg() {
        TEST.clear();
    }

    public static boolean getest() {
        return !TEST.isEmpty();
    }
}
