package nl.juiced.guhs.feature.vadsrijk.zone11.raid;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;

/**
 * Zone 11: the raid Het Hof van Nooitgenoeg (slice raid). Stub (z11-contract): what the shared code asks (DungeonRij.inRaid, Wachtrijen).
 * Progress: {@code Spelers.data(p).extra("zone11raid")} {clear, clears, fase}, like zones 7, 8 and 10 (Vitrine, FTB read it; NOT Vahoegje:
 * he grows in hq17/hq18, not here). Its queue key is "zone11" (Wachtrijen.RAIDS). The way in is De Poortkamer behind De Duimpoort.
 */
public final class Z11Raid {
    private Z11Raid() {
    }

    /** In a running raid group (also between two parts)? */
    public static boolean inGroep(ServerPlayer p) {
        return false;
    }

    /** Is the raid open for this player (hq16 done; no level, ever)? */
    public static boolean open(ServerPlayer p) {
        return Questlog.klaarLees(p, Z11Ids.HOOFD.get(15));
    }

    /** The party leader queues his group; null = in the queue, else the lang key of why not. */
    @Nullable
    public static String partyInRij(List<ServerPlayer> wie) {
        return "vadsrijk.zone11raid.toegang.dicht";
    }
}
