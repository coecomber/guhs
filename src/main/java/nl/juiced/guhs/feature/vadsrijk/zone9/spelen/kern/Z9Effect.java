package nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * A passing effect of zone 9 on one player: frog jump, swan wings, a fitting-room costume, being small, two left boots. Every effect has an
 * end time and a place where it may be; it is switched off exactly once, by the clock, by leaving the place, and by every stop reason
 * ({@link Z9Taak#stopAlles}: log-out, faint, dimension, character switch, server stop). Nothing of it is ever saved.
 */
public abstract class Z9Effect {
    private static final Map<UUID, Map<String, Z9Effect>> ALLE = new ConcurrentHashMap<>();

    public final String id;
    private long tot;
    private final int duur;
    private final boolean scene;

    /** @param scene true: a cutscene ends it too */
    protected Z9Effect(String id, int duur, boolean scene) {
        this.id = id;
        this.duur = duur;
        this.scene = scene;
    }

    protected abstract void aan(ServerPlayer p);

    /** Its time started again. */
    protected void verlengd(ServerPlayer p) {
    }

    /** Once a second while it lasts; false = this is not the place for it: off. */
    protected boolean mag(ServerPlayer p) {
        return true;
    }

    /** False = not now (no room to grow): asked again a second later. */
    protected boolean magUit(ServerPlayer p) {
        return true;
    }

    protected abstract void uit(ServerPlayer p, Z9Stop r);

    // ---------------------------------------------------------------------------------------------------------------------------------

    public static boolean heeft(ServerPlayer p, String id) {
        Map<String, Z9Effect> m = ALLE.get(p.getUUID());
        return m != null && m.containsKey(id);
    }

    /** Seconds left (0 = not on). */
    public static int over(ServerPlayer p, String id) {
        Map<String, Z9Effect> m = ALLE.get(p.getUUID());
        Z9Effect e = m == null ? null : m.get(id);
        return e == null ? 0 : (int) Math.max(0, (e.tot - p.level().getGameTime()) / 20);
    }

    /** Starts it (a running one with the same id ends first, or only gets its time back when it is the same kind). */
    public static void start(ServerPlayer p, Z9Effect e) {
        stop(p, e.id, Z9Stop.ZELF);
        e.tot = p.level().getGameTime() + e.duur;
        ALLE.computeIfAbsent(p.getUUID(), k -> new ConcurrentHashMap<>()).put(e.id, e);
        e.aan(p);
    }

    /** The time starts again. */
    public static void verleng(ServerPlayer p, String id) {
        Map<String, Z9Effect> m = ALLE.get(p.getUUID());
        Z9Effect e = m == null ? null : m.get(id);
        if (e != null) {
            e.tot = p.level().getGameTime() + e.duur;
            e.verlengd(p);
        }
    }

    public static void stop(ServerPlayer p, String id, Z9Stop r) {
        Map<String, Z9Effect> m = ALLE.get(p.getUUID());
        Z9Effect e = m == null ? null : m.remove(id);
        if (e != null) {
            uitNu(p, e, r);
        }
    }

    /** Stops it when it may stop now (there is room); false = it stays a little longer. */
    public static boolean probeerStop(ServerPlayer p, String id, Z9Stop r) {
        Map<String, Z9Effect> m = ALLE.get(p.getUUID());
        Z9Effect e = m == null ? null : m.get(id);
        if (e == null || !e.magUit(p)) {
            return e == null;
        }
        stop(p, id, r);
        return true;
    }

    private static void uitNu(ServerPlayer p, Z9Effect e, Z9Stop r) {
        try {
            e.uit(p, r);
        } catch (RuntimeException ex) {
            Z9Taak.LOG.warn("z9 spelen: effect {} did not end cleanly ({})", e.id, r, ex);
        }
    }

    public static void stopAlles(ServerPlayer p, Z9Stop r) {
        Map<String, Z9Effect> m = ALLE.remove(p.getUUID());
        if (m != null) {
            for (Z9Effect e : new ArrayList<>(m.values())) {
                uitNu(p, e, r);
            }
        }
    }

    static void tick(MinecraftServer s) {
        if (ALLE.isEmpty() || s.getTickCount() % 10 != 3) {
            return;
        }
        for (UUID u : List.copyOf(ALLE.keySet())) {
            ServerPlayer p = s.getPlayerList().getPlayer(u);
            if (p == null) {
                ALLE.remove(u);
            } else {
                tickVan(p);
            }
        }
    }

    /** (also for tests) */
    public static void tickVan(ServerPlayer p) {
        Map<String, Z9Effect> m = ALLE.get(p.getUUID());
        if (m == null) {
            return;
        }
        for (Z9Effect e : new ArrayList<>(m.values())) {
            if (e.scene && nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes.bezig(p)) {
                stop(p, e.id, Z9Stop.SCENE);
            } else if (!e.mag(p)) {
                stop(p, e.id, Z9Stop.WEG);
            } else if (p.level().getGameTime() >= e.tot) {
                probeerStop(p, e.id, Z9Stop.KLAAR);
            }
        }
    }
}
