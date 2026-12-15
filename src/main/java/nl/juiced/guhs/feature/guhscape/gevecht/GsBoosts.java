package nl.juiced.guhs.feature.guhscape.gevecht;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;

// STUB golf3: de lead verwijdert dit bij het samenvoegen
/** STUB (skills-dorp) of the gevecht agent's level boosts, exactly the shape of CONTRACT_GOLF3.md (no decay in the stub). */
public final class GsBoosts {
    private static final Map<UUID, int[]> BOOSTS = new HashMap<>();

    private GsBoosts() {
    }

    /** Raises the skill by {@code plus}, at most {@code maxBoven} above the real level (a smaller boost never lowers a bigger one). */
    public static void boost(ServerPlayer p, GsSkill s, int plus, int maxBoven) {
        int[] b = BOOSTS.computeIfAbsent(p.getUUID(), u -> new int[GsSkill.AANTAL]);
        b[s.ordinal()] = Math.max(b[s.ordinal()], Math.min(maxBoven, b[s.ordinal()] + plus));
    }

    /** The level with the boost on it. */
    public static int effectief(ServerPlayer p, GsSkill s) {
        int[] b = BOOSTS.get(p.getUUID());
        return GsSkills.level(p, s) + (b == null ? 0 : b[s.ordinal()]);
    }
}
