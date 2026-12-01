package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern;

/**
 * A little rhythm game, pure (no player, no world): a tune of notes (one per beat), a count-in, a window for perfect and for good. The
 * Blub-koortje of Het Piep Paradijs and the burping dragon of the Drakenpension run on it; whoever wants another tune or another feel
 * just makes one. Perfect = 2 points, good = 1, the wrong note or too late = 0 (and the streak is gone).
 */
public final class RitmeSpel {
    /** What a tick or a hit did. */
    public enum Oordeel {
        NIETS, GEMIST, FOUT, GOED, PERFECT
    }

    public final int[] wijs;
    /** Ticks per beat, beats of count-in, how far off a hit may be. */
    public final int tel, aftel, raakGoed, raakPerfect;
    private final int[] oordeel;   // 0 = not yet, 1 = missed or wrong, 2 = good, 3 = perfect
    private int tik, punten, reeks, besteReeks, raak;

    public RitmeSpel(int[] wijs, int tel, int aftel, int raakGoed, int raakPerfect) {
        this.wijs = wijs.clone();
        this.tel = tel;
        this.aftel = aftel;
        this.raakGoed = raakGoed;
        this.raakPerfect = raakPerfect;
        this.oordeel = new int[wijs.length];
    }

    /** One tick; GEMIST when a beat just went by untouched. */
    public Oordeel stap() {
        tik++;
        Oordeel o = Oordeel.NIETS;
        int na = na();
        for (int i = 0; i < wijs.length && na >= 0; i++) {
            if (oordeel[i] == 0 && na > i * tel + raakGoed) {
                oordeel[i] = 1;
                reeks = 0;
                o = Oordeel.GEMIST;
            }
        }
        return o;
    }

    /** Ticks since the first beat (negative: counting in). */
    public int na() {
        return tik - aftel * tel;
    }

    public boolean telt() {
        return na() < 0;
    }

    /** The count-in number to call now (aftel..1), 0 = not on this tick. */
    public int aftelTel() {
        int na = na();
        return na < 0 && -na % tel == 0 ? -na / tel : 0;
    }

    /** The beat that is exactly now, -1 = none. */
    public int beat() {
        int na = na();
        return na >= 0 && na % tel == 0 && na / tel < wijs.length ? na / tel : -1;
    }

    /** The beat that is coming or now (lights up from half a beat before), and whether it was played already. */
    public int komend() {
        return Math.min(wijs.length - 1, Math.max(0, (na() + tel / 2) / tel));
    }

    public boolean open(int beat) {
        return oordeel[beat] == 0;
    }

    public boolean voorbij() {
        return na() > (wijs.length - 1) * tel + raakGoed;
    }

    /** Plays a note now. NIETS between the beats (nothing happens, forgiving). */
    public Oordeel raak(int noot) {
        int na = na(), i = Math.round(na / (float) tel);
        if (i < 0 || i >= wijs.length || oordeel[i] != 0 || Math.abs(na - i * tel) > raakGoed) {
            return Oordeel.NIETS;
        }
        raak = i;
        if (wijs[i] != noot) {
            oordeel[i] = 1;
            reeks = 0;
            return Oordeel.FOUT;
        }
        boolean perfect = Math.abs(na - i * tel) <= raakPerfect;
        oordeel[i] = perfect ? 3 : 2;
        punten += perfect ? 2 : 1;
        besteReeks = Math.max(besteReeks, ++reeks);
        return perfect ? Oordeel.PERFECT : Oordeel.GOED;
    }

    /** The beat the last hit was for. */
    public int laatsteRaak() {
        return raak;
    }

    public int punten() {
        return punten;
    }

    /** How many beats were hit. */
    public int geraakt() {
        int n = 0;
        for (int o : oordeel) {
            n += o >= 2 ? 1 : 0;
        }
        return n;
    }

    public int reeks() {
        return reeks;
    }

    public int besteReeks() {
        return besteReeks;
    }
}
