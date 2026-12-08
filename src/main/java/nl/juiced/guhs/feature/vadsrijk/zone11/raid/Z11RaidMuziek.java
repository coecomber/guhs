package nl.juiced.guhs.feature.vadsrijk.zone11.raid;

import java.util.Map;

import net.minecraft.resources.Identifier;
import nl.juiced.guhs.Guhs;

/**
 * Zone 11 raid: the music ids of the boss bar ({@link #id}). Slice leven makes the raid's own themes (SPELEN11 9: "een veel te deftig
 * strijkkwartet dat per deel verder ontstemt; deel 3 Brie's kaastoeter; deel 4 de bas van het spinnen eronder"; names below); until then they
 * are borrowed from De Grote Pers ({@link #GELEEND}: empty it when GeluidPlan reads {@code vr.zone11raid.muziek.*}).
 * <pre>
 *   guhs:vr.zone11raid.muziek.camembert [_2] [_3]   the string quartet, too deftig, a stamp on every bar line; phase 3 it melts (slower)
 *   guhs:vr.zone11raid.muziek.mascarpone [_2]       the quartet out of tune, keys jingling, Brie's cheese horn far away
 *   guhs:vr.zone11raid.muziek.pecorino [_2] [_3]    the quartet over the low grinding bass of the spinning; phase 3 all strings scrape at once
 * </pre>
 */
public final class Z11RaidMuziek {
    static final Map<String, String> GELEEND = Map.of("camembert", "vr.zone10raid.muziek.kwark", "mascarpone", "vr.zone10raid.muziek.knarsbeen",
            "pecorino", "vr.zone10raid.muziek.drukduim");   // z11-raid VERZOEK (leven): the raid's own themes

    private Z11RaidMuziek() {
    }

    public static Identifier id(String baas, int fase) {
        String eigen = GELEEND.get(baas);
        int max = eigen != null ? ("pecorino".equals(baas) ? 3 : 2) : ("mascarpone".equals(baas) ? 2 : 3);
        int f = Math.max(1, Math.min(max, fase));
        return Guhs.id((eigen != null ? eigen : "vr.zone11raid.muziek." + baas) + (f > 1 ? "_" + f : ""));
    }
}
