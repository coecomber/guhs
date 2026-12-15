package nl.juiced.guhs.feature.guhscape.skill.dorp;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;

/**
 * "Busy" players (MECHANIEK 1.4: STERK): while a guh climbs over an obstacle or stands stunned, walk/interact clicks are thrown away
 * (not buffered). One line in GsKlikken asks {@link #weigert}. The kern has no general busy state yet; the lead may move this there.
 */
public final class DorpBezig {
    private static final Map<UUID, long[]> TOT = new HashMap<>();

    private DorpBezig() {
    }

    /** Busy for {@code ticks} game ticks from now; {@code verdoofd} = stunned (a message when you click). */
    public static void zet(ServerPlayer p, int ticks, boolean verdoofd) {
        TOT.put(p.getUUID(), new long[] {GsTick.nu() + ticks, verdoofd ? 1 : 0});
    }

    public static void vrij(ServerPlayer p) {
        TOT.remove(p.getUUID());
    }

    public static boolean bezig(ServerPlayer p) {
        long[] t = TOT.get(p.getUUID());
        return t != null && GsTick.nu() < t[0];
    }

    /** For GsKlikken: true = ignore this click (busy). Stunned players hear why. */
    public static boolean weigert(ServerPlayer p) {
        long[] t = TOT.get(p.getUUID());
        if (t == null) {
            return false;
        }
        if (GsTick.nu() >= t[0]) {
            TOT.remove(p.getUUID());
            return false;
        }
        if (t[1] == 1) {
            GsBericht.stuur(p, "gui.guhs.guhscape.dorp.verdoofd");
        }
        return true;
    }
}
