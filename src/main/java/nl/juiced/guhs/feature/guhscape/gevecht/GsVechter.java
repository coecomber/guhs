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

    /** A player's hit landed, with the style it was made in (golf 3 afronding: practice targets count melee / bow / spell apart). */
    default void gsGeraakt(ServerPlayer door, int schade, GsWapenSoort.StijlSoort stijl) {
        gsGeraakt(door, schade);
    }

    /** (golf 4 bazen) The damage of a player's hit that really gets through (a protected boss: 0); default all of it. */
    default int gsDemp(int schade) {
        return schade;
    }

    /** It reached 0 Levenspunten (called once). */
    default void gsDood(ServerPlayer doder) {
    }

    // ---- golf 3 afronding: big bodies and practice targets (the ritme-Mika); the defaults are the normal one-tile monster ----

    /**
     * Is tile {@code t} a melee spot ({@code tile} = its (middle) tile)? Default: straight next to its {@link #gsGrootte} square, not
     * from a corner (size 1: straight next to its tile). Override for another shape (the ritme-Mika's 5 x 5 body in front of a wall).
     */
    default boolean gsMeleePlek(net.minecraft.core.BlockPos t, net.minecraft.core.BlockPos tile) {
        int half = Math.max(0, gsGrootte() / 2);
        if (half == 0) {
            return nl.juiced.guhs.feature.guhscape.kern.GsPad.naast(t, tile);
        }
        int ax = Math.abs(t.getX() - tile.getX()), az = Math.abs(t.getZ() - tile.getZ());
        return Math.abs(t.getY() - tile.getY()) <= 1 && (ax <= half && az == half + 1 || az <= half && ax == half + 1);
    }

    /** Tiles from {@code t} to the nearest tile of its body (0 = on/in it), for bows and spells. Default: its {@link #gsGrootte} square. */
    default int gsAfstand(net.minecraft.core.BlockPos t, net.minecraft.core.BlockPos tile) {
        int half = Math.max(0, gsGrootte() / 2);
        int dx = Math.max(Math.abs(t.getX() - tile.getX()) - half, 0), dz = Math.max(Math.abs(t.getZ() - tile.getZ()) - half, 0);
        return Math.max(dx, dz);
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
