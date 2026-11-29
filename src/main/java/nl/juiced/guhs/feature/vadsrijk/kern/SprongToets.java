package nl.juiced.guhs.feature.vadsrijk.kern;

/**
 * When the Knuffelsprong key really counts as a press (pure, client side + gametest). Holding a key makes the game count key repeats
 * as extra presses, so one slightly long press spent BOTH charges on the continent (user 2026-11-29). One press = one jump; only
 * a deliberate long hold ({@link #LANG} ticks) gives one more; presses closer than {@link #TUSSEN} ticks are key chatter.
 */
public final class SprongToets {
    /** Held this long (0.7 s): the second jump of the same press, once. */
    public static final int LANG = 14;
    /** Two jumps are at least this many ticks apart (0.15 s): a real quick double tap still works, chatter does not. */
    public static final int TUSSEN = 3;

    private boolean vast, lang;
    private long start, laatst = Long.MIN_VALUE / 2;

    /** One client tick. {@code klikken} = the presses (key repeats included) since the last tick. True = jump now. */
    public boolean tik(boolean ingedrukt, int klikken, long tijd) {
        boolean spring = false;
        if (klikken > 0 && !vast) {   // a new press (also one that was released again within this tick)
            start = tijd;
            lang = false;
            spring = tijd - laatst >= TUSSEN;
        } else if (ingedrukt && vast && !lang && tijd - start >= LANG) {
            lang = true;
            spring = true;
        }
        vast = ingedrukt;
        if (spring) {
            laatst = tijd;
        }
        return spring;
    }

    /** Not in the Vadsrijk, or a screen is open: a key held over it must not count as a new press afterwards. */
    public void los(boolean ingedrukt) {
        vast = ingedrukt;
        lang = true;
    }
}
