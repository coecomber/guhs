package nl.juiced.guhs.feature.vadsrijk.zone10.raid;

import java.util.Map;

import net.minecraft.resources.Identifier;
import nl.juiced.guhs.Guhs;

/**
 * Zone 10 raid: the music ids of the boss bar ({@link #id}). Slice leven makes the raid's own themes (SPELEN10 9; names below); until then
 * they are borrowed from De Rijdende Burcht ({@link #GELEEND}: empty it when {@code vr.zone10raid.muziek.*} exists in sounds.json).
 * <pre>
 *   guhs:vr.zone10raid.muziek.knarsbeen [_2]     a creaking work song: every third beat a KNARS
 *   guhs:vr.zone10raid.muziek.kwark [_2]         a frantic office polka, a typewriter bell at the end of every line
 *   guhs:vr.zone10raid.muziek.drukduim [_2] [_3] one word per beat: low brass, heavy; fase 2 two melodies at once; fase 3 slow, then soft
 * </pre>
 */
public final class Z10RaidMuziek {
    static final Map<String, String> GELEEND = Map.of("knarsbeen", "vr.z8raid.muziek.stempel", "kwark", "vr.z8raid.muziek.streng", "drukduim",
            "vr.z8raid.muziek.brie");

    private Z10RaidMuziek() {
    }

    public static Identifier id(String baas, int fase) {
        int max = "drukduim".equals(baas) ? 3 : 2;
        int f = Math.max(1, Math.min(max, fase));
        String eigen = GELEEND.get(baas);
        return Guhs.id((eigen != null ? eigen : "vr.zone10raid.muziek." + baas) + (f > 1 ? "_" + f : ""));
    }
}
