package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.steekspel;

import java.util.Random;

/**
 * Zone 8, the joust: everything that is plain arithmetic (no Minecraft classes, so it can be measured on its own): the ride as a pure
 * function of time, the hoof beats, the wobble, what the lance hits, the points, and how an opponent rides. Ticks count from the start of
 * a run: three beats in the first two seconds, then aiming; the lance locks at {@link #SLOT}, the clash is at {@link #KLAP}.
 */
public final class SteekRit {
    /** Half the lists (blocks) and half the distance between the two lanes. */
    public static final double HALF = 44, ZIJ = 2.6;
    /** One run: how long, speeding up / slowing down, the clash (both horses in the middle), the lance locks, the last shield change. */
    public static final int DUUR = 110, AANLOOP = 24, KLAP = DUUR / 2, SLOT = KLAP - 8, SCHILD_TOT = KLAP - 2;
    /** The hoof beats and how close W must be (ticks). */
    public static final int[] SLAGEN = {10, 22, 34};
    public static final int PERFECT = 3, GOED = 6;
    public static final int RITTEN = 3;
    /** Shield: 0 low, 1 middle, 2 high. */
    public static final int LAAG = 0, MIDDEN = 1, HOOG = 2;
    /** Hit spots. */
    public static final int LUCHT = 0, SCHILD = 1, BUIK = 2, PLUIM = 3;
    /** Aim heights above the opponent's horse's feet (blocks): the plume, the belly, the ankles; and how far apart the horses are at the lock. */
    public static final double H_PLUIM = 3.85, H_BUIK = 2.55, H_ENKEL = 1.55, AFSTAND = 2 * 8 * vMax();

    private SteekRit() {
    }

    // ---- the ride ------------------------------------------------------------------------------------------------------------------

    /** The cruising speed (blocks per tick). */
    public static double vMax() {
        return 2 * HALF / (DUUR - AANLOOP);
    }

    /** Distance along the lane after t ticks: 0 -> 2 x HALF, speeding up and slowing down; exactly HALF at {@link #KLAP}. */
    public static double afstand(double t) {
        double v = vMax(), a = v / AANLOOP, l = 2 * HALF;
        if (t <= 0) {
            return 0;
        }
        if (t >= DUUR) {
            return l;
        }
        if (t < AANLOOP) {
            return 0.5 * a * t * t;
        }
        if (t > DUUR - AANLOOP) {
            double r = DUUR - t;
            return l - 0.5 * a * r * r;
        }
        return 0.5 * v * AANLOOP + v * (t - AANLOOP);
    }

    /** How good a press of W at tick t is for beat i: 2 perfect, 1 good, 0 missed. */
    public static int slag(int i, double t) {
        double d = Math.abs(t - SLAGEN[i]);
        return d <= PERFECT ? 2 : d <= GOED ? 1 : 0;
    }

    /** The lance's wobble at tick t (degrees: {yaw, pitch}); more with more beats hit (more speed). */
    public static double[] zwabber(long seed, double t, int slagen) {
        double f1 = (seed & 1023) / 163.0, f2 = (seed >> 10 & 1023) / 163.0, a = 0.45 + 0.2 * slagen;
        return new double[] {a * (Math.sin(t * 0.29 + f1) + 0.5 * Math.sin(t * 0.67 + f2)),
                a * (Math.cos(t * 0.23 + f2) + 0.5 * Math.sin(t * 0.59 + f1))};
    }

    /**
     * What a lance pointing {@code dx} blocks beside and {@code h} blocks above the opponent's feet hits, given his shield. The shield
     * turns what it covers into a hit on the shield.
     */
    public static int trefpunt(double dx, double h, int schild) {
        double x = Math.abs(dx);
        if (h >= 3.4 && h <= 4.35 && x <= 0.62) {
            return schild == HOOG ? SCHILD : PLUIM;
        }
        if (h >= 1.95 && h < 3.4 && x <= 0.85) {
            return schild == MIDDEN ? SCHILD : BUIK;
        }
        if (h >= 1.1 && h < 1.95 && x <= 0.85) {
            return schild == LAAG ? SCHILD : LUCHT;
        }
        return LUCHT;
    }

    /** The spot a height aims at (for "what did he mean to hit"). */
    public static int bedekt(int schild) {
        return schild == HOOG ? PLUIM : schild == MIDDEN ? BUIK : LUCHT;
    }

    /** Points of one run: the hit, +1 for three good beats, +1 when your own shield stopped the other. At most 5. */
    public static int punten(int raak, int slagen, boolean afgeweerd) {
        return (raak == PLUIM ? 3 : raak == BUIK ? 2 : raak == SCHILD ? 1 : 0) + (slagen >= 3 ? 1 : 0) + (afgeweerd ? 1 : 0);
    }

    /** Stars: won = 1, won with 9+ = 2, won with 12+ = 3. */
    public static int sterren(int ik, int hij) {
        return ik <= hij ? 0 : ik >= 12 ? 3 : ik >= 9 ? 2 : 1;
    }

    // ---- an opponent ---------------------------------------------------------------------------------------------------------------

    /** How an opponent rides. */
    public record Stijl(double slagKans, double richtfout, double mikPluim, double mikEnkel, int wissels, int laatste, double[] dekt, double truc) {
        /** Makkelijk / midden / moeilijk (tuned: SteekspelGameTests.moeilijkheid). */
        public static final Stijl MAKKELIJK = new Stijl(0.60, 2.0, 0.34, 0.12, 0, 0, new double[] {0.12, 0.64, 0.24}, 0);
        public static final Stijl MIDDEN = new Stijl(0.86, 1.15, 0.50, 0.03, 1, 12, new double[] {0.06, 0.46, 0.48}, 0.26);
        public static final Stijl MOEILIJK = new Stijl(0.95, 0.85, 0.60, 0.0, 2, 7, new double[] {0.02, 0.44, 0.54}, 0.45);
    }

    /** One run of an opponent, decided beforehand (from a seed), shown through his posture. */
    public static final class Npc {
        public final int slagen;
        /** The shield per tick up to the clash. */
        private final int[] schild = new int[DUUR + 1];
        /** Where he aims (a height spot) and his error (blocks). */
        public final int mikt;
        public final double foutX, foutY;

        public Npc(Stijl s, Random r) {
            this(s, r, kies(s.dekt, r));
        }

        /** {@code eerste}: the first shield (a rhyming rider has a fixed order). */
        public Npc(Stijl s, Random r, int eerste) {
            int n = 0;
            for (int i = 0; i < SLAGEN.length; i++) {
                n += r.nextDouble() < s.slagKans ? 1 : 0;
            }
            slagen = n;
            int nu = eerste;
            java.util.Arrays.fill(schild, nu);
            for (int w = 0; w < s.wissels; w++) {
                int t = w == s.wissels - 1 ? SLOT - s.laatste + r.nextInt(5) : 14 + r.nextInt(18);
                nu = kies(s.dekt, r);
                for (int i = Math.max(0, t); i < schild.length; i++) {
                    schild[i] = nu;
                }
            }
            if (r.nextDouble() < s.truc) {   // a feint: he shows something else, and is back just before the lances lock
                int nep = (nu + 1 + r.nextInt(2)) % 3;
                for (int i = SLOT - 18; i < SLOT - 4; i++) {
                    schild[i] = nep;
                }
            }
            double k = r.nextDouble();
            mikt = k < s.mikEnkel ? LAAG : k < s.mikEnkel + s.mikPluim ? HOOG : MIDDEN;
            double b = Math.toRadians(s.richtfout) * AFSTAND;
            foutX = r.nextGaussian() * b;
            foutY = r.nextGaussian() * b;
        }

        private static int kies(double[] p, Random r) {
            double k = r.nextDouble();
            return k < p[0] ? LAAG : k < p[0] + p[1] ? MIDDEN : HOOG;
        }

        public int schild(int t) {
            return schild[Math.max(0, Math.min(schild.length - 1, t))];
        }

        /** What he hits when the other's shield is there. */
        public int raakt(int anderSchild) {
            return trefpunt(foutX, (mikt == HOOG ? H_PLUIM : mikt == MIDDEN ? H_BUIK : H_ENKEL) + foutY, anderSchild);
        }
    }

    // ---- a typical player (for measuring the difficulty; SPELEN 2: aim error 1.5 degrees, timing 3 ticks off) -------------------------

    /** Plays a whole match of this player against a style: {own points, his points}. */
    public static int[] speel(Stijl s, Random r, double richtfout, double timing) {
        int ik = 0, hij = 0;
        int eigen = MIDDEN;
        for (int rit = 0; rit < RITTEN; rit++) {
            Npc n = new Npc(s, r);
            int slagen = 0;
            for (int i = 0; i < SLAGEN.length; i++) {
                slagen += slag(i, SLAGEN[i] + r.nextGaussian() * timing) > 0 ? 1 : 0;
            }
            // he looks at the shield a quarter second before the lock, and aims at what is open (the plume when he dares)
            int gezien = n.schild(SLOT - 7);
            boolean pluim = gezien == HOOG ? false : gezien == MIDDEN || r.nextDouble() < 0.35;
            double b = Math.toRadians(richtfout + 0.12 * slagen) * AFSTAND;
            int raak = trefpunt(r.nextGaussian() * b, (pluim ? H_PLUIM : H_BUIK) + r.nextGaussian() * b, n.schild(KLAP));
            if (r.nextDouble() < 0.6) {   // (he changes his own shield now and then)
                eigen = r.nextDouble() < 0.5 ? MIDDEN : HOOG;
            }
            int zijn = n.raakt(eigen);
            ik += punten(raak, slagen, zijn == SCHILD);
            hij += punten(zijn, n.slagen, raak == SCHILD);
        }
        return new int[] {ik, hij};
    }

    /** The chance to win (a draw is no win) over n matches. */
    public static double winkans(Stijl s, int n, long seed) {
        Random r = new Random(seed);
        int w = 0;
        for (int i = 0; i < n; i++) {
            int[] u = speel(s, r, 1.5, 3);
            w += u[0] > u[1] ? 1 : 0;
        }
        return w / (double) n;
    }
}
