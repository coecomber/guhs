package nl.juiced.guhs.feature.vadsrijk.zone8.raid;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;

/**
 * Zone 8: the raid De Rijdende Burcht (slice raid). Stub (z8-contract): what the shared code asks (DungeonRij.inRaid, Wachtrijen,
 * bazenboek.Regels). Progress: {@code Spelers.data(p).extra("z8raid")} {clear, clears, fase}, like zone 7 (Vahoegje, Vitrine, FTB read it).
 */
public final class Z8Raid {
    private Z8Raid() {
    }

    /** In a running raid group (also between two phases)? */
    public static boolean inGroep(ServerPlayer p) {
        return false;
    }

    /** Is the raid open for this player (the Round Table done; no level, ever)? */
    public static boolean open(ServerPlayer p) {
        return Questlog.vlag(p, Z8Ids.VLAG_KLAAR);
    }

    /** The party leader queues his group; null = in the queue, else the lang key of why not. */
    @Nullable
    public static String partyInRij(List<ServerPlayer> wie) {
        return "vadsrijk.z8raid.toegang.dicht";
    }
}
