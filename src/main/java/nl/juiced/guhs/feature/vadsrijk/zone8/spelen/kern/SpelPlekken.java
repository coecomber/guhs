package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern;

import java.util.HashMap;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone8.wereld.Z8WereldPlekken;

/**
 * Where the games are. Everything comes from {@link Z8WereldPlekken} (ids of Z8_IDS; extra anchors of slice veld/pension are used as soon
 * as the world knows them, until then a place relative to a known one). Only the giant cake has fixed numbers: the game follows its
 * exact layers (tools/vadsrijk/zone8/veld.py says "het toernooiveld staat vast").
 */
public final class SpelPlekken {
    /** The middle of the giant cake (its dish floor). */
    public static final Vec3 TAART = new Vec3(5180.5, 64, -404.5);

    /** (tests) other spots. */
    private static final Map<String, Vec3> TEST = new HashMap<>();

    private SpelPlekken() {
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

    /** A known spot (feet, middle of the block), or null. */
    @Nullable
    public static Vec3 vind(String id) {
        Vec3 t = TEST.get(id);
        if (t != null) {
            return t;
        }
        BlockPos b = Z8WereldPlekken.plek(id);
        return b == null ? null : Vec3.atBottomCenterOf(b);
    }

    /** A spot, or the place dx/dy/dz away from another one when the world doesn't know it (yet). */
    public static Vec3 of(String id, String anders, double dx, double dy, double dz) {
        Vec3 v = vind(id);
        if (v != null) {
            return v;
        }
        Vec3 a = vind(anders);
        return (a == null ? TAART : a).add(dx, dy, dz);
    }

    public static Vec3 taart() {
        Vec3 t = TEST.get("taart");
        return t != null ? t : TAART;
    }

    /** The lane's shooting spot (0..4); the targets stand to the north of it. */
    public static Vec3 baan(int k) {
        return of("z8_schietbaan_" + (k + 1), "z8_schietbaan", (k - 2) * 5, 0, 0);
    }

    public static Vec3 valkplatform() {
        return of("z8_valkplatform", "z8_schietbaan", -15, 0, -10);
    }

    public static Vec3 pension() {
        return of("z8_pension", "z8_driesprong", 0, 0, 0);
    }
}
