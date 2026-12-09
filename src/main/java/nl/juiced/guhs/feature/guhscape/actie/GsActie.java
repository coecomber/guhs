package nl.juiced.guhs.feature.guhscape.actie;

import net.minecraft.server.level.ServerPlayer;

/**
 * One thing a player does in Guhscape, worked off in game ticks of 0.6 s ({@link nl.juiced.guhs.feature.guhscape.kern.GsTick}).
 * Every player has a queue of these; the first one gets {@link #tick} once per game tick until it says it is done.
 * A new click replaces the whole queue ({@code GsTick.vervang}); {@code GsTick.plan} adds to the end.
 */
public interface GsActie {
    /** What a tick of an action came to. */
    enum Stand {
        /** Not done: again next game tick. */
        BEZIG,
        /** Done; the next action starts next game tick. */
        KLAAR,
        /** Done without using up this tick (e.g. "already there"): the next action gets this same tick. */
        KLAAR_DOOR
    }

    /** One game tick of this action. {@code tick} = the number of the game tick (counts up by one every 0.6 s). */
    Stand tick(ServerPlayer p, long tick);

    /** The action stops before it is done (a new click, logging out, leaving Guhscape). */
    default void gestopt(ServerPlayer p) {
    }

    /** For logs and tests. */
    default String naam() {
        return getClass().getSimpleName();
    }
}
