package nl.juiced.guhs.feature.vadsrijk.zone11.raid;

/**
 * Zone 11 raid: the scaling math of Het Hof van Nooitgenoeg (pure numbers, the gametests check them); the formula of zones 7, 8 and 10 (1-10
 * players, solo allowed and a bit softer) with this raid's own counts (SPELEN11 5: solo the hooks come down slower with a 3 s star, one form at a
 * time, the hooter talks only after 6 s, one hook, a grab every 12 s and a slower door).
 */
public final class Z11Schaal {
    public static final int MIN = 1, MAX = 10;
    public static final double SOLO_FACTOR = 0.8;
    /** Gifts in the Geefmandje: five of each (SPELEN11 5); a basket refills them after this many ticks. */
    public static final int GAVEN = 5, MAND_TICKS = 400;

    private Z11Schaal() {
    }

    public static int n(int spelers) {
        return Math.max(MIN, Math.min(MAX, spelers));
    }

    /** Boss HP: x (0.55 + 0.45 n), solo x 0.8. */
    public static double factor(int spelers) {
        int n = n(spelers);
        return n == 1 ? SOLO_FACTOR : 0.55 + 0.45 * n;
    }

    public static double schadeFactor(int spelers) {
        return 0.9 + 0.02 * n(spelers);
    }

    /** Mechanic counts: ceil(n / 2), at least 1. */
    public static int mech(int spelers) {
        return Math.max(1, (n(spelers) + 1) / 2);
    }

    public static boolean solo(int spelers) {
        return n(spelers) == 1;
    }

    // ---- stop 1, De Wachtrij ---------------------------------------------------------------------------------------------------

    /** Grijpers per zigzag room (a wave): 2 alone, up to 7 for ten. */
    public static int grijpers(int spelers) {
        return 2 + n(spelers) / 2;
    }

    /** Ticks between two rounds of hooks coming down. */
    public static int haakTicks(int spelers) {
        return solo(spelers) ? 150 : 120;
    }

    /** Ringeling's stars fall this long before a hook lands (solo 3 s, else 2 s). */
    public static int sterTicks(int spelers) {
        return solo(spelers) ? 60 : 40;
    }

    /** Hooks per round: one per two players in the room, at least one. */
    public static int haken(int inZaal) {
        return Math.max(1, (inZaal + 1) / 2);
    }

    /** Hanging on a hook: a teammate has this long to hand you down with a sock (3 s; solo 5 s, and your own sock works after 2 s). */
    public static int hangTicks(int spelers) {
        return solo(spelers) ? 100 : 60;
    }

    public static final int ZELF_LOS = 40;
    /** A Grijper with a gift in his hook is surprised (and can be hit) this long. */
    public static final int VERBAASD = 120;

    // ---- stop 2, De Loketzaal ----------------------------------------------------------------------------------------------------

    /** Forms at the same time: two in phase 2 for groups of 4+. */
    public static int formulieren(int spelers, int fase) {
        return fase >= 2 && n(spelers) >= 4 ? 2 : 1;
    }

    /** Wijsneus points at a hooter this long before it talks (solo 6 s, else 4 s). */
    public static int toeterVoor(int spelers) {
        return solo(spelers) ? 120 : 80;
    }

    /** Ticks between two hooters; how long one talks; how long you hold one to switch it off. */
    public static int toeterTussen(int spelers) {
        return solo(spelers) ? 20 * 22 : 20 * 16;
    }

    public static final int TOETER_PRAAT = 160, TOETER_UIT = 40;
    /** The crust burst open: this long double damage. With the crust on: damage x 0.25. */
    public static final int KORST_OPEN = 160;
    public static final double KORST = 0.25;
    /** Warm socks until he melts (phase 3). */
    public static final int SOKKEN = 3;

    // ---- stop 3, De Kale Kerker ----------------------------------------------------------------------------------------------------

    /** Brie's army marches every 40 s; the patrols look at it for 8 s; the drum warns 3 s before. */
    public static final int BRIE_TICKS = 800, AFGELEID = 160, BRIE_VOOR = 60;

    /** Patrols in the corridors (solo 3, else 4). */
    public static int patrouilles(int spelers) {
        return solo(spelers) ? 3 : 4;
    }

    /** A patrol sees this far, in this cone (cos of the half angle). */
    public static final double ZICHT = 7.5, ZICHT_COS = 0.55;
    public static final int SLEUTELS = 3;

    /** Mascarpone phase 2: ticks between two turns of the floor; the glowing tiles warn this long. */
    public static int draaiTicks(int spelers) {
        return solo(spelers) ? 20 * 16 : 20 * 13;
    }

    public static final int DRAAI_VOOR = 60;

    // ---- stop 4, De Troondeur ------------------------------------------------------------------------------------------------------

    /** Ticks between two grabs (solo 12 s). */
    public static int grijpTicks(int spelers) {
        return solo(spelers) ? 240 : 170;
    }

    /** Piepvel squeaks this long before a big attack (solo 1 s earlier). */
    public static int piepVoor(int spelers) {
        return solo(spelers) ? 40 : 20;
    }

    /** "Naar de deur" missed: the door shuts this much more (of the whole). */
    public static double deurStap(int spelers) {
        return solo(spelers) ? 0.08 : 0.12;
    }

    /** The door shuts by itself in this many ticks (the enrage; solo slower). */
    public static int deurTicks(int spelers) {
        return (int) (20 * 60 * 10 * (solo(spelers) ? 1.3 : 1.0));
    }

    /** A flower you put down yourself is a safe spot this long; "De Keizer heeft lange armen" comes every this many ticks. */
    public static final int BLOEM_TICKS = 120, ARMEN_TICKS = 20 * 16, ARMEN_VOOR = 60;
    /** The grab: this long open after a gift in the hook. */
    public static final int OPEN_TICKS = 80;
}
