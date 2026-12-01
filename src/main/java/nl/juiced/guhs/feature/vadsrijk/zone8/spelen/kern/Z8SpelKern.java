package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerPlayer;

/**
 * Zone 8: the core of the tournament games (slice spelen builds SpelKern on this; SPELEN 1). z8-contract: one game at a time per
 * player. {@link #bezig} is the ONE question that keeps attacks (Spelers.voorAanval), the Knuffelsprong, gliding (Zweven) and the mount
 * key (Rijdieren.toets) quiet during a game; those four calls are already there.
 */
public final class Z8SpelKern {
    private static final Map<UUID, String> BEZIG = new ConcurrentHashMap<>();

    private Z8SpelKern() {
    }

    /** Is this player in a game (or counting down for one)? */
    public static boolean bezig(ServerPlayer p) {
        return !BEZIG.isEmpty() && BEZIG.containsKey(p.getUUID());
    }

    /** The game this player is in ("steek", "taart", ...: Z8Ids.SPELEN), or null. */
    @Nullable
    public static String spel(ServerPlayer p) {
        return BEZIG.get(p.getUUID());
    }

    /** False when he is already in one. Every stop (walking off, log-out, faint, teleport, dimension, scene, character switch) calls {@link #einde}. */
    public static boolean begin(ServerPlayer p, String spel) {
        return BEZIG.putIfAbsent(p.getUUID(), spel) == null;
    }

    public static void einde(UUID p) {
        BEZIG.remove(p);
    }
}
