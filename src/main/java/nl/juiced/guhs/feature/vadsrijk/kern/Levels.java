package nl.juiced.guhs.feature.vadsrijk.kern;

/**
 * Levels 1..{@link #MAX} and the xp curve. g-klassen (round 2): a player has TWO levels, both from xp: the <b>generic</b> level
 * (Vads, Verdediging, area/quest gates, armour/jewellery) and a <b>class</b> level per class (main stat, skill points, weapons,
 * job advancement). Both cap at 60 (T-INT; was 50) and use the same curve shape; each has its own scale ({@link #SCHAAL_GENERIEK},
 * {@link #SCHAAL_KLASSE}, set from {@code config/guhs-vadsrijk-balans.toml}).
 */
public final class Levels {
    /** z2-systemen: 20 -> 35; z3-systemen: 35 -> 50 (zone 3 "De Schemerwortel" is lv 30-50; the curve simply continues). */
    // T-INT: zone 4 (lv 50-56) and zone 5 Hoogvads (56-60): the cap goes to 60; the same curve simply continues (lv 50->60 = ~150k
    // xp, about as much as 30->50; the zone-4/5 mobs give xp by their level, so that is ~4-6 h over zones 4+5)
    // U-Z6VERHAAL: zone 6 Het Zijdeland (lv 60-70): the cap goes to 70; the same curve simply continues (lv 60->70 = ~190k xp,
    // a bit more than 50->60; zone-6 mobs give xp by their level, the story ~45 % of a level per main step)
    // 1.11 (VASTELAND_REVAMP "Correctie levelplafond"): the cap is 100 as soon as a player enters zone 6 (ZonePoort.plafond); above
    // 100 only after Keizer-Mika (later). The mainland must not level too fast (~5-6 zones before the Keizer zone): above lv 66 the xp
    // needed per level is multiplied by {@link #traag} (x1.2 at 70, x1.7 at 80, x2.65 at 99), while every xp SOURCE keeps paying by
    // the plain curve ({@link #beloningXp}). Levels <= 66 are bit-identical to before.
    public static final int MAX = 100;
    /** The generic level cap (the same as the class cap). */
    public static final int MAX_GENERIEK = 100;   // U-Z6VERHAAL: was 60; 1.11: was 70
    /** 1.11: above this level the xp needed per level climbs faster ({@link #traag}). */
    public static final int TRAAG_VANAF = 66;
    /** 1.11: +5 % xp needed per level above {@link #TRAAG_VANAF}. */
    public static final double TRAAG_PER_LEVEL = 0.05;
    /** Xp curve scales (1 = the zone-1 curve); tunable separately in the balans config. */
    public static volatile double SCHAAL_KLASSE = 1, SCHAAL_GENERIEK = 1;

    private Levels() {
    }

    private static int stap(int level, double schaal) {
        double x = (40 + 25 * Math.pow(level, 1.6)) * schaal;
        if (level > TRAAG_VANAF) {
            x *= traag(level);   // (1.11; below it the expression is exactly the old one)
        }
        return (int) Math.max(1, Math.round(x));
    }

    /** 1.11: the slow-down factor of the xp needed for level -> level + 1: 1 up to lv 66, then 1 + 0.05 per level above it. */
    public static double traag(int level) {
        return level <= TRAAG_VANAF ? 1.0 : 1.0 + TRAAG_PER_LEVEL * (level - TRAAG_VANAF);
    }

    /** The plain curve without {@link #traag}: what one level used to cost. */
    private static int basis(int level, double schaal) {
        return (int) Math.max(1, Math.round((40 + 25 * Math.pow(level, 1.6)) * schaal));
    }

    /**
     * 1.11: the base for xp REWARDS that scale with a level (mobs, bosses, dungeons, crafting, rested xp): the plain class curve, so
     * the slow-down above lv 66 really slows (the same as {@link #xpVoor} up to lv 66).
     */
    public static int beloningXp(int level) {
        return basis(level, SCHAAL_KLASSE);
    }

    /** 1.11: {@link #beloningXp} on the generic scale. */
    public static int beloningXpGeneriek(int level) {
        return basis(level, SCHAAL_GENERIEK);
    }

    /** The class xp needed to go from {@code level} to {@code level + 1}. */
    public static int xpVoor(int level) {
        return stap(level, SCHAAL_KLASSE);
    }

    /** The generic xp needed to go from {@code level} to {@code level + 1}. */
    public static int xpVoorGeneriek(int level) {
        return stap(level, SCHAAL_GENERIEK);
    }

    /** Total class xp needed to reach {@code level} from level 1. */
    public static long totaalVoor(int level) {
        long t = 0;
        for (int l = 1; l < level; l++) {
            t += xpVoor(l);
        }
        return t;
    }

    /** Total generic xp needed to reach {@code level}. */
    public static long totaalVoorGeneriek(int level) {
        long t = 0;
        for (int l = 1; l < level; l++) {
            t += xpVoorGeneriek(l);
        }
        return t;
    }

    /** The class level that this much total xp gives (1..MAX). */
    public static int levelVan(long xp) {
        int l = 1;
        while (l < MAX && xp >= xpVoor(l)) {
            xp -= xpVoor(l);
            l++;
        }
        return l;
    }

    /** The generic level of this much generic xp (1..MAX_GENERIEK). */
    public static int generiekVan(long xp) {
        int l = 1;
        while (l < MAX_GENERIEK && xp >= xpVoorGeneriek(l)) {
            xp -= xpVoorGeneriek(l);
            l++;
        }
        return l;
    }

    /** The class xp into the current level (for the bar). */
    public static long restXp(long xp) {
        int l = 1;
        while (l < MAX && xp >= xpVoor(l)) {
            xp -= xpVoor(l);
            l++;
        }
        return l >= MAX ? 0 : xp;
    }

    /** The generic xp into the current level. */
    public static long restXpGeneriek(long xp) {
        int l = 1;
        while (l < MAX_GENERIEK && xp >= xpVoorGeneriek(l)) {
            xp -= xpVoorGeneriek(l);
            l++;
        }
        return l >= MAX_GENERIEK ? 0 : xp;
    }

    /** Skill points at this class level (1 per level from 2). */
    public static int skillpunten(int level) {
        return Math.max(0, level - 1);
    }
}
