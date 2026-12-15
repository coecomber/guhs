package nl.juiced.guhs.feature.guhscape.gevecht;

import net.minecraft.server.level.ServerPlayer;

/**
 * Guhscape combat (contract golf 3): every monster / boss entity implements this. A player attacks anything that implements it
 * through the "Aanvallen" option of the menu ({@link GsSpelerAanval}); the hits land through {@link #gsZetHp}, then
 * {@link #gsGeraakt} (aggro, phases) and at 0 {@link #gsDood} (loot, scoreboard).
 */
public interface GsVechter {
    GsMonsterStats gsStats();

    int gsHp();

    void gsZetHp(int hp);

    default boolean gsAanvalbaar(ServerPlayer p) {
        return true;
    }

    /** Its footprint in tiles (odd: 1, 3, 5; the entity stands on the middle tile). Melee reaches it from any tile straight next to the square. */
    default int gsGrootte() {
        return 1;
    }

    /** A hit landed (also a 0). */
    default void gsGeraakt(ServerPlayer door, int schade) {
    }

    /** It reached 0 Levenspunten (called once). */
    default void gsDood(ServerPlayer doder) {
    }
}
