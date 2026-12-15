package nl.juiced.guhs.feature.guhscape.ritme;

import java.util.Locale;

import javax.annotation.Nullable;

/**
 * The three levels of the ritme arena (ontwerp Ronde 11-14): a slam every {@link #interval} game ticks, the cone shown red
 * {@link #waarschuwing} ticks before, a hit in the cone takes {@link #schadeDeel} of your max Levenspunten (typeless,
 * {@code ONWEERBAAR}: prayers do not help). The Mika has {@link #hp} Levenspunten; beat him within {@link RitmeArena#LIMIET} ticks.
 */
public enum RitmeNiveau {
    MAKKELIJK(10, 2, 0.10, 30, 25),
    MEDIUM(6, 2, 0.25, 40, 55),
    MOEILIJK(3, 1, 0.50, 50, 90);

    /** Game ticks between two slams. */
    public final int interval;
    /** Game ticks the cone is red before the slam. */
    public final int waarschuwing;
    /** Part of the player's max Levenspunten a slam takes. */
    public final double schadeDeel;
    /** The Mika's Levenspunten. */
    public final int hp;
    /** The combat level shown in the menu ("level-25"). */
    public final int level;

    RitmeNiveau(int interval, int waarschuwing, double schadeDeel, int hp, int level) {
        this.interval = interval;
        this.waarschuwing = waarschuwing;
        this.schadeDeel = schadeDeel;
        this.hp = hp;
        this.level = level;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** What one slam does to a player with this many max Levenspunten (at least 1). */
    public int schade(int maxHp) {
        return Math.max(1, (int) Math.round(maxHp * schadeDeel));
    }

    @Nullable
    public static RitmeNiveau van(String id) {
        for (RitmeNiveau n : values()) {
            if (n.id().equals(id)) {
                return n;
            }
        }
        return null;
    }
}
