package nl.juiced.guhs.feature.guhscape.kern;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import nl.juiced.guhs.Guhs;

/**
 * STUB by the ui slice (CONTRACT_POC.md API): kern owns {@code GsKern}; at the merge KERN'S VERSION WINS. Only the contract
 * method the interface needs: a plain dimension check (works on both sides).
 */
public final class GsKern {
    public static final Identifier DIM = Guhs.id("guhscape");

    private GsKern() {
    }

    public static boolean isInGuhscape(Player p) {
        return p != null && p.level().dimension().identifier().equals(DIM);
    }
}
