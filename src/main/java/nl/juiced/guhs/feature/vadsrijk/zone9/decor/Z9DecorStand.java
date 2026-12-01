package nl.juiced.guhs.feature.vadsrijk.zone9.decor;

import java.util.Arrays;

import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Stand;

/**
 * Zone 9, slice decor: what one viewer sees and how far it has opened. Fed with the bits of {@link Z9Stand} (never with anything else); no
 * client classes, so the gametests can play it. At login (and after a character switch, where several bits change at once) everything stands
 * at once as it should; a single new closing line plays: the wings of that decor open, then the line appears on its board, letter by letter.
 * When that was the thirteenth, the last layer of all thirteen decors opens right after it. The dog-ear opens when its flag comes (or when the
 * story asks for it while all thirteen are there). <b>The word under it is only ever visible with all thirteen lines AND an open dog-ear.</b>
 */
public final class Z9DecorStand {
    /** Ticks a wing takes, and from the start of a wing to the first letter. */
    public static final int VLEUGEL = 40, LETTERS_NA = 46, WAAIER = 70, EZELSOOR = 110, LETTERS_PER_TIK = 1;
    private static final long NOOIT = Long.MAX_VALUE / 4, ALLANG = Long.MIN_VALUE / 4;

    private long nu;
    private int bits;
    private boolean eerste = true;
    private long eersteTot = NOOIT;
    /** A new line whose decor the viewer has not been near yet: it opens when he is. */
    private final boolean[] wacht = new boolean[Z9Ids.AANTAL];
    private final long[] slot = new long[Z9Ids.AANTAL];
    private long alle = NOOIT, ezel = NOOIT, vierde = NOOIT;

    public Z9DecorStand() {
        Arrays.fill(slot, NOOIT);
    }

    /** A new world (login, logout): the next state is simply how it is; one that takes more than 5 s was no change of ours. */
    public void begin() {
        bits = 0;
        eerste = true;
        eersteTot = nu + 100;
        Arrays.fill(wacht, false);
        Arrays.fill(slot, NOOIT);
        alle = ezel = vierde = NOOIT;
    }

    /** The state of the viewer (first int of the payload). */
    public void zet(int nieuw) {
        int erbij = nieuw & ~bits, eraf = bits & ~nieuw, regels = (1 << Z9Ids.AANTAL) - 1;
        boolean speel = !eerste && Integer.bitCount(erbij & regels) <= 1 && (eraf & regels) == 0;
        for (int i = 0; i < Z9Ids.AANTAL; i++) {
            if ((erbij >> i & 1) != 0) {
                slot[i] = speel ? NOOIT : ALLANG;
                wacht[i] = speel;
            } else if ((eraf >> i & 1) != 0) {
                slot[i] = NOOIT;
                wacht[i] = false;
            }
        }
        boolean had = (bits & regels) == regels, heeft = (nieuw & regels) == regels;
        if (!heeft) {
            alle = NOOIT;
        } else if (!had) {
            alle = speel ? NOOIT - 1 : ALLANG;   // (NOOIT - 1: as soon as the thirteenth has opened, see tik)
        }
        ezel = kies(ezel, erbij, eraf, Z9Stand.BIT_EZELSOOR, speel);
        vierde = kies(vierde, erbij, eraf, Z9Stand.BIT_VIERDE_HUIS, speel);
        if (!heeft) {
            ezel = NOOIT;
        } else if (!had && (nieuw >> Z9Stand.BIT_EZELSOOR & 1) != 0) {
            ezel = ALLANG;   // (only dev commands: the flag before the lines)
        }
        bits = nieuw;
        eerste = false;
    }

    private long kies(long oud, int erbij, int eraf, int bit, boolean speel) {
        if ((eraf >> bit & 1) != 0) {
            return NOOIT;
        }
        return (erbij >> bit & 1) == 0 || oud < NOOIT - 1 ? oud : speel ? nu : ALLANG;
    }

    /** One tick; {@code dichtbij}: is the viewer near tale i (then a waiting decor starts)? Returns the tale that starts now, or -1. */
    public int tik(java.util.function.IntPredicate dichtbij) {
        nu++;
        if (eerste && nu > eersteTot) {
            eerste = false;
        }
        int begin = -1;
        for (int i = 0; i < Z9Ids.AANTAL && begin < 0; i++) {
            if (wacht[i] && dichtbij.test(i)) {
                wacht[i] = false;
                slot[i] = nu;
                begin = i;
            }
        }
        if (alle == NOOIT - 1) {
            boolean klaar = true;
            for (long s : slot) {
                klaar &= s <= nu - LETTERS_NA;
            }
            if (klaar) {
                alle = nu;
            }
        }
        return begin;
    }

    // ---- the story asks (Z9DecorPayload) --------------------------------------------------------------------------------------------
    /** Shows it again or early: {@code slot_<key>}, {@code alle}, {@code ezelsoor}; only what the viewer really has. True = something plays. */
    public boolean speel(String wat) {
        if (wat.startsWith("slot_")) {
            int i = Z9Ids.SPROOKJES.indexOf(wat.substring(5));
            if (i >= 0 && (bits >> i & 1) != 0) {
                wacht[i] = false;
                slot[i] = nu;
                return true;
            }
        } else if (wat.equals("alle") && alle13()) {
            alle = nu;
            return true;
        } else if (wat.equals("ezelsoor") && alle13()) {
            ezel = nu;
            return true;
        }
        return false;
    }

    // ---- what is drawn --------------------------------------------------------------------------------------------------------------
    public boolean alle13() {
        return Integer.bitCount(bits & (1 << Z9Ids.AANTAL) - 1) == Z9Ids.AANTAL;
    }

    private static float deel(long start, long nu, float pt, float wacht, float duur) {
        return start >= NOOIT - 1 ? 0 : start <= ALLANG ? 1 : Math.clamp(((float) (nu - start) + pt - wacht) / duur, 0f, 1f);
    }

    /** How far a wing of tale i is (0 shut, 1 up), {@code na} ticks after the first one. */
    public float vleugel(int i, float na, float pt) {
        return deel(slot[i], nu, pt, na, VLEUGEL);
    }

    /** Ticks since tale i started to open; huge = long ago, negative = not. */
    public float sinds(int i, float pt) {
        return slot[i] >= NOOIT - 1 ? -1 : slot[i] <= ALLANG ? 1e6f : (float) (nu - slot[i]) + pt;
    }

    /** How many of the {@code n} letters of the closing line stand on the board (0 = an empty board). */
    public int letters(int i, int n) {
        float s = sinds(i, 0);
        return s < LETTERS_NA ? 0 : (int) Math.min(n, (s - LETTERS_NA) * LETTERS_PER_TIK);
    }

    /** The last layer (all thirteen). */
    public float waaier(float na, float pt) {
        return deel(alle, nu, pt, na, WAAIER);
    }

    /** The dog-ear: 0 folded, 1 flat. */
    public float ezelsoor(float pt) {
        return alle13() ? deel(ezel, nu, pt, 0, EZELSOOR) : 0;
    }

    /** The golden word and the page number: 0 = nothing at all, 1 = all of it. */
    public float woord(float pt) {
        return alle13() ? deel(ezel, nu, pt, EZELSOOR + 5, 60) : 0;
    }

    /** The pile of rusks: 1 = it is there, 0 = the fourth house is open. */
    public float beschuit(float pt) {
        return 1 - deel(vierde, nu, pt, 0, 30);
    }
}
