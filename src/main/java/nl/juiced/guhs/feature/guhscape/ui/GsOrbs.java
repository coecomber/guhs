package nl.juiced.guhs.feature.guhscape.ui;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

import net.minecraft.server.level.ServerPlayer;

/**
 * Guhscape ui: the orbs next to the minimap (Levenspunten, Gebed, Rennen). Kern owns the real values (HP in combat, prayer points,
 * run energy) and pushes them with {@link #zet}; until it does, the client shows the levels and 100 % energy.
 * <p>The run orb: a click sends {@code GsUiPayloads.Rennen}; the server stores the state here ({@link #rennen}) and calls
 * {@link #rennenHaak} (kern: switch its walk/run mode), then echoes the orbs.
 */
public final class GsOrbs {
    /** Kern sets this: the player switched running on/off. */
    public static volatile BiConsumer<ServerPlayer, Boolean> rennenHaak = (p, aan) -> {
    };
    private static final Map<UUID, int[]> WAARDEN = new ConcurrentHashMap<>();   // hp, gebed, energie, rennen(0/1)

    private GsOrbs() {
    }

    private static int[] van(ServerPlayer p) {
        return WAARDEN.computeIfAbsent(p.getUUID(), u -> new int[] {-1, -1, 10000, 0});
    }

    public static boolean rennen(ServerPlayer p) {
        return van(p)[3] == 1;
    }

    public static void zetRennen(ServerPlayer p, boolean aan) {
        van(p)[3] = aan ? 1 : 0;
        rennenHaak.accept(p, aan);
        sync(p);
    }

    /** Kern: the run state changed elsewhere (the R key): show it on the orb (does not call {@link #rennenHaak}). */
    public static void toonRennen(ServerPlayer p, boolean aan) {
        int[] w = van(p);
        if (w[3] != (aan ? 1 : 0)) {
            w[3] = aan ? 1 : 0;
            sync(p);
        }
    }

    /** Kern: current HP and prayer points (-1 = show the level) and run energy in hundredths of a % (0..10000). */
    public static void zet(ServerPlayer p, int hp, int gebed, int energie) {
        int[] w = van(p);
        w[0] = hp;
        w[1] = gebed;
        w[2] = Math.max(0, Math.min(10000, energie));
        sync(p);
    }

    public static void sync(ServerPlayer p) {
        int[] w = van(p);
        GsUiPayloads.stuur(p, new GsUiPayloads.Orbs(w[0], w[1], w[2], w[3] == 1));
    }

    static void vergeet(UUID id) {
        WAARDEN.remove(id);
    }
}
