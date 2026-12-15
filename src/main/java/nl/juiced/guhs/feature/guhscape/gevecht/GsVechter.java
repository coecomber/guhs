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

    /** A hit landed (also a 0). */
    default void gsGeraakt(ServerPlayer door, int schade) {
    }

    /** It reached 0 Levenspunten (called once). */
    default void gsDood(ServerPlayer doder) {
    }

    // ---- golf 3 afronding: big bodies and practice targets (the ritme-Mika); the defaults are the normal one-tile monster ----

    /** Is tile {@code t} a melee spot ({@code tile} = its tile)? Default: straight next to it. */
    default boolean gsMeleePlek(net.minecraft.core.BlockPos t, net.minecraft.core.BlockPos tile) {
        return nl.juiced.guhs.feature.guhscape.kern.GsPad.naast(t, tile);
    }

    /** Tiles from {@code t} to its body (0 = on/in it), for bows and spells. Default: to its tile. */
    default int gsAfstand(net.minecraft.core.BlockPos t, net.minecraft.core.BlockPos tile) {
        return nl.juiced.guhs.feature.guhscape.kern.GsPad.afstand(t, tile);
    }

    /** Not attackable yet but soon (a countdown): "Aanvallen" walks there and waits instead of stopping. */
    default boolean gsEvenWachten(ServerPlayer p) {
        return false;
    }

    /** Do hits on it give combat XP? (a practice target: no) */
    default boolean gsGeeftXp() {
        return true;
    }
}
