package nl.juiced.guhs.feature.vadsrijk.zone8.raid;

import java.util.Map;

import net.minecraft.resources.Identifier;
import nl.juiced.guhs.Guhs;

/**
 * Z8-RAID: the music ids of the boss bar ({@link #id}). Slice leven made the raid's own themes (names below;
 * tools/vadsrijk/geluid/ridderrijk.py).
 * <pre>
 *   guhs:vr.z8raid.muziek.stempel [_2]        a stamping march, every eighth beat is a KLANG
 *   guhs:vr.z8raid.muziek.streng [_2] [_3]    a drill song, far too loud; fase 3 the same tune on one soft flute
 *   guhs:vr.z8raid.muziek.brie [_2] [_3]      a fanfare that boasts; fase 2 out of tune; fase 3 one honest violin
 *   guhs:vr.z8raid.muziek.achtervolging       (stop 1, not a boss) a gallop
 * </pre>
 */
public final class Z8RaidMuziek {
    /** (z8-leven made the themes: nothing is borrowed any more; GeluidPlan.alias reads the ids.) */
    static final Map<String, String> GELEEND = Map.of();

    private Z8RaidMuziek() {
    }

    public static Identifier id(String baas, int fase) {
        int max = "brie".equals(baas) || "streng".equals(baas) ? 3 : 2;
        int f = Math.max(1, Math.min(max, fase));
        return Guhs.id(GELEEND.getOrDefault(baas, "vr.z8raid.muziek." + baas) + (f > 1 ? "_" + f : ""));
    }
}
