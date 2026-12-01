package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Input;

/**
 * The player's keys on the server: W/A/S/D, space and shift are already there ({@code getLastClientInput}), no own packets. A left or
 * right click without anything under the crosshair arrives as {@link Potje#klik} ({@link SpelPayloads.Klik}).
 */
public final class Spelinvoer {
    private static final Map<UUID, Input> TEST = new ConcurrentHashMap<>();

    private Spelinvoer() {
    }

    public static Input van(ServerPlayer p) {
        Input t = TEST.get(p.getUUID());
        return t != null ? t : p.getLastClientInput();
    }

    public static boolean iets(ServerPlayer p) {
        Input i = van(p);
        return i.forward() || i.backward() || i.left() || i.right() || i.jump() || i.shift();
    }

    /** -1 = left (A), 1 = right (D), 0 = neither or both. */
    public static int zij(ServerPlayer p) {
        Input i = van(p);
        return (i.right() ? 1 : 0) - (i.left() ? 1 : 0);
    }

    static void vergeet(UUID p) {
        TEST.remove(p);
    }

    /** (tests) pretend these keys are down (null: the real ones again). */
    public static void test(ServerPlayer p, @javax.annotation.Nullable Input i) {
        if (i == null) {
            TEST.remove(p.getUUID());
        } else {
            TEST.put(p.getUUID(), i);
        }
    }
}
