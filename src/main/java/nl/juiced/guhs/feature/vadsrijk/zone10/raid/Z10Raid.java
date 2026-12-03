package nl.juiced.guhs.feature.vadsrijk.zone10.raid;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;

/**
 * Zone 10: the raid De Grote Pers (slice raid). Stub (z10-contract): what the shared code asks (DungeonRij.inRaid, Wachtrijen,
 * bazenboek.Regels). Progress: {@code Spelers.data(p).extra("zone10raid")} {clear, clears, fase}, like zones 7 and 8 (Vahoegje, Vitrine,
 * FTB read it). Its queue key is "zone10" (Wachtrijen.RAIDS).
 */
public final class Z10Raid {
    private Z10Raid() {
    }

    /** In a running raid group (also between two parts)? */
    public static boolean inGroep(ServerPlayer p) {
        return false;
    }

    /** Is the raid open for this player (hq07 done; no level, ever)? */
    public static boolean open(ServerPlayer p) {
        return Questlog.klaarLees(p, Z10Ids.HOOFD.get(6));
    }

    /** The party leader queues his group; null = in the queue, else the lang key of why not. */
    @Nullable
    public static String partyInRij(List<ServerPlayer> wie) {
        return "vadsrijk.zone10raid.toegang.dicht";
    }
}
