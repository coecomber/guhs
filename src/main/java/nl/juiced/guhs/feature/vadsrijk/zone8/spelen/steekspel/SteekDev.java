package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.steekspel;

import java.util.List;

import net.minecraft.server.level.ServerPlayer;

/** Zone 8, the joust: what the dev command needs. */
public final class SteekDev {
    private SteekDev() {
    }

    public static List<String> ids() {
        return SteekLadder.ALLE.stream().map(SteekLadder.Ruiter::id).toList();
    }

    /** The next joust of this player is against this rider. */
    public static boolean vraag(ServerPlayer p, String id) {
        for (SteekLadder.Ruiter r : SteekLadder.ALLE) {
            if (r.id().equals(id)) {
                SteekPotje.GEVRAAGD.put(p.getUUID(), r);
                return true;
            }
        }
        return false;
    }

    public static String ladder(ServerPlayer p, boolean wis) {
        if (wis) {
            SteekLadder.vergeet(p);
        }
        return "ladder: " + SteekLadder.aantal(p) + " van " + SteekLadder.ALLE.size() + " verslagen, volgende: " + SteekLadder.volgende(p).id();
    }
}
