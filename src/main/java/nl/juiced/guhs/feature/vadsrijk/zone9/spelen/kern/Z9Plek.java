package nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone9.wereld.Z9WereldPlekken;

/**
 * Where the games of zone 9 are: the world's own list ({@link Z9WereldPlekken}, anchors {@code z9_<nn>_<place>}) once it was written from
 * the real map, else the anchors of the building scripts ({@link Z9Ankers}). Feet, middle of the block.
 */
public final class Z9Plek {
    /** (tests) other spots. */
    private static final Map<String, Vec3> TEST = new ConcurrentHashMap<>();

    private Z9Plek() {
    }

    public static void test(String id, @Nullable Vec3 waar) {
        if (waar == null) {
            TEST.remove(id);
        } else {
            TEST.put(id, waar);
        }
    }

    public static void testWeg() {
        TEST.clear();
    }

    /** The spot, or null when nobody knows it. */
    @Nullable
    public static Vec3 van(String id) {
        Vec3 t = TEST.get(id);
        if (t != null) {
            return t;
        }
        if (Z9WereldPlekken.GEBOUWD) {
            BlockPos b = Z9WereldPlekken.plek(id);
            if (b == null && id.startsWith("anker_")) {
                b = Z9WereldPlekken.plek(id.substring(6));
            }
            if (b != null) {
                return Vec3.atBottomCenterOf(b);
            }
        }
        double[] a = Z9Ankers.ALLE.get(id);
        return a == null ? null : new Vec3(Math.floor(a[0]) + 0.5, a[1], Math.floor(a[2]) + 0.5);
    }

    /** The same, for a spot that is certain to exist (the tests check all of them). */
    public static Vec3 nodig(String id) {
        Vec3 v = van(id);
        if (v == null) {
            throw new IllegalStateException("zone 9 spelen: no spot " + id);
        }
        return v;
    }

    /** Which way a player looks on it (0 south, 90 west, ...). */
    public static float yaw(String id) {
        double[] a = Z9Ankers.ALLE.get(id);
        return a == null ? 0 : (float) a[3];
    }

    public static boolean bij(Vec3 v, String id, double afstand) {
        Vec3 w = van(id);
        return w != null && w.distanceToSqr(v) <= afstand * afstand;
    }

    /** Which of {@code ids} is nearest (within {@code max}), or null. */
    @Nullable
    public static String dichtst(Vec3 v, double max, Iterable<String> ids) {
        String beste = null;
        double bd = max * max;
        for (String id : ids) {
            Vec3 w = van(id);
            if (w != null && w.distanceToSqr(v) <= bd) {
                bd = w.distanceToSqr(v);
                beste = id;
            }
        }
        return beste;
    }

    /** All ids of the fallback list (tests). */
    public static java.util.Set<String> ids() {
        return Z9Ankers.ALLE.keySet();
    }

    /** The slide along the braid, top to bottom, world. */
    public static java.util.List<Vec3> roetsj() {
        Vec3 o = nodig("z9_01_roetsj_op").subtract(0.5, 0, 0.5);
        java.util.List<Vec3> l = new java.util.ArrayList<>();
        for (int i = 0; i + 2 < Z9Ankers.ROETSJ.length; i += 3) {
            l.add(o.add(Z9Ankers.ROETSJ[i], Z9Ankers.ROETSJ[i + 1], Z9Ankers.ROETSJ[i + 2]));
        }
        return l;
    }
}
