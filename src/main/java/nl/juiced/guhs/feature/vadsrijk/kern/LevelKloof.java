package nl.juiced.guhs.feature.vadsrijk.kern;

import net.minecraft.ChatFormatting;
import nl.juiced.guhs.feature.vadsrijk.indeling.Continent;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;

/**
 * 1.11.5 (user, 2026-12-01): on the continent everybody who may come there may go anywhere and take every quest; levels are advice only.
 * What makes a far too high zone hard is this: up to {@link #VRIJ} levels under a creature you do your normal damage, every level
 * below that takes 10 % off what you would do one level higher (x 0.9 per level, so it never reaches zero). Continent only, its
 * dungeons, raids and field bosses included; nothing changes on the islands.
 */
public final class LevelKloof {
    /** This many levels under the creature costs nothing. */
    public static final int VRIJ = 3;
    public static final double PER_LEVEL = 0.9;
    /** Nameplate level colours: orange from this many levels above you (the first level that costs damage), red from {@link #ROOD}. */
    public static final int ORANJE = VRIJ + 1, ROOD = 8;
    /** Creatures outside every zone box (instances far off the map): the islands end below this level. */
    static final int CONTINENT_LEVEL = 62;
    public static final String TIP = "vadsrijk.kern.tip.levelkloof";

    private LevelKloof() {
    }

    /** The share of a player's damage that counts against a creature of this level (pure). */
    public static double factor(int speler, int mob) {
        int tekort = mob - speler - VRIJ;
        return tekort <= 0 ? 1 : Math.pow(PER_LEVEL, tekort);
    }

    /** Does the rule hold for this creature (it stands on the continent, or in an instance of the continent)? Also on the client. */
    public static boolean geldt(VadsrijkMob m) {
        if (VadsrijkZones.zoneVan(m.getX(), m.getY(), m.getZ()) == null && !Continent.op(m)) {
            return m.mobLevel() >= CONTINENT_LEVEL;
        }
        return Continent.op(m);
    }

    /** The colour of a level against yours: orange = you do less damage, red = far too high. */
    public static ChatFormatting kleur(int speler, int level) {
        int d = level - speler;
        return d >= ROOD ? ChatFormatting.RED : d >= ORANJE ? ChatFormatting.GOLD : ChatFormatting.YELLOW;
    }
}
