package nl.juiced.guhs.feature.vadsrijk.zone10.spelen.lorrie;

import net.minecraft.util.Mth;

/**
 * Zone 10, De Lorrierace: one tick of a lorrie on its track, pure (no world, no player), so a robot can ride every route in a test. Downhill
 * pulls, the air holds back; S brakes; a bend taken faster than {@link Lorriebaan#vmax} throws you off the rails (two seconds of dust, then you
 * stand on the last switch you passed); A or D sets the next switch (the chord side = the short way, the other side = the safe way, nothing =
 * safe); space hops (over the gap of a chord: without a hop you fall in, the same as a bend).
 */
public final class LorrieRit {
    public static final double TREK = 0.06, BASIS = 0.0025, WEERSTAND = 0.035, REM = 0.022, MIN_V = 0.12, MAX = 0.85, START_V = 0.15;
    /** A hop: up speed and gravity (blocks per tick): about 12 ticks in the air. */
    public static final double HUP_V = 0.36, ZWAARTE = 0.06;
    /** Ticks of dust after a derailment. */
    public static final int STOF = 40;
    /** What happened this tick. */
    public static final int ONTSPOORD = 1, GAT = 2, HUP = 4, WISSEL = 8, TERUG = 16, FINISH = 32, REMT = 64, LAND = 128;

    /** A lorrie's state on the track. */
    public static final class Stand {
        /** -1 = on the spine, else on the chord of switch n. */
        public int stuk = -1;
        public double s = 0.5, v = START_V, hup, hupV;
        /** Ticks of dust left (0 = riding). */
        public int stof;
        /** The next switch: -1 left (A), 1 right (D), 0 = not set (safe). */
        public int keuze;
        /** Where a derailment puts you back (spine s of the last switch passed, or the start). */
        public double terug = 0.5;
        public int ontspoord, gebeurd;
        public boolean finish;
    }

    /** The keys that matter: brake (S), side (-1 A, 1 D), hop (space). */
    public record Invoer(boolean rem, int zij, boolean spring) {
        public static final Invoer NIETS = new Invoer(false, 0, false);
    }

    private LorrieRit() {
    }

    public static void stap(Lorriebaan b, Stand st, Invoer in) {
        st.gebeurd = 0;
        if (st.finish) {
            return;
        }
        if (st.stof > 0) {
            if (--st.stof == 0) {
                st.stuk = -1;
                st.s = st.terug;
                st.v = START_V;
                st.keuze = 0;
                st.gebeurd |= TERUG;
            }
            return;
        }
        if (in.zij() != 0) {
            st.keuze = in.zij();
        }
        var lijn = b.lijn(st.stuk);
        st.v += BASIS - lijn.helling(st.s) * TREK - WEERSTAND * st.v * st.v;
        if (in.rem()) {
            st.v -= REM;
            st.gebeurd |= REMT;
        }
        st.v = Mth.clamp(st.v, MIN_V, MAX);
        boolean grond = st.hup <= 0 && st.hupV <= 0;
        if (grond && in.spring()) {
            st.hupV = HUP_V;
            st.gebeurd |= HUP;
        }
        if (st.hup > 0 || st.hupV > 0) {
            st.hup += st.hupV;
            st.hupV -= ZWAARTE;
            if (st.hup <= 0) {
                st.hup = 0;
                st.hupV = 0;
                st.gebeurd |= LAND;
            }
        }
        double oud = st.s;
        st.s += st.v;
        if (st.hup < 0.3 && st.v > b.vmax(st.stuk, Math.min(st.s, lijn.lengte)) + 0.015) {
            ontspoor(st);
            return;
        }
        if (st.stuk >= 0) {
            Lorriebaan.Wissel w = b.wissels.get(st.stuk);
            if (st.hup < 0.25 && st.s > w.gat0() + 0.3 && oud < w.gat1() - 0.3) {
                ontspoor(st);
                st.gebeurd |= GAT;
                return;
            }
            if (st.s >= lijn.lengte) {
                double rest = st.s - lijn.lengte;
                st.stuk = -1;
                st.s = w.tot() + rest;
                oud = w.tot();
            }
        }
        if (st.stuk < 0) {
            for (Lorriebaan.Wissel w : b.wissels) {
                if (oud < w.van() && st.s >= w.van()) {
                    st.terug = w.van();
                    if (st.keuze == (w.rechts() ? 1 : -1)) {
                        st.stuk = w.nr();
                        st.s -= w.van();
                        st.gebeurd |= WISSEL;
                    }
                    st.keuze = 0;
                    break;
                }
            }
            if (st.stuk < 0 && st.s >= b.finish()) {
                st.finish = true;
                st.gebeurd |= FINISH;
            }
        }
    }

    static void ontspoor(Stand st) {
        st.stof = STOF;
        st.v = 0;
        st.hup = 0;
        st.hupV = 0;
        st.ontspoord++;
        st.gebeurd |= ONTSPOORD;
    }

    /** Where a lorrie is after d more blocks along a plan (chords taken where {@code kort[n]}): {stuk, s}. */
    static double[] vooruit(Lorriebaan b, int stuk, double s, double d, boolean[] kort) {
        s += d;
        if (stuk >= 0) {
            Lorriebaan.Wissel w = b.wissels.get(stuk);
            if (s < w.kort().lengte) {
                return new double[] {stuk, s};
            }
            s = w.tot() + s - w.kort().lengte;
            stuk = -1;
            d = s - w.tot();
        }
        for (Lorriebaan.Wissel w : b.wissels) {
            if (s - d < w.van() && s >= w.van() && kort[w.nr()]) {
                return new double[] {w.nr(), s - w.van()};
            }
        }
        return new double[] {-1, Math.min(s, b.spoor.lengte)};
    }

    /** How a robot rides a plan: brakes in time for every bend ahead, sets every switch, hops over every gap. */
    public static Invoer bot(Lorriebaan b, Stand st, boolean[] kort) {
        boolean rem = false;
        for (double d = 0; d <= 40; d += 1) {
            double[] w = vooruit(b, st.stuk, st.s, d + st.v, kort);
            double vm = b.vmax((int) w[0], w[1]);
            if (vm < 5 && st.v > Math.sqrt(vm * vm + 2 * REM * 0.7 * d) - 0.04) {
                rem = true;
                break;
            }
        }
        int zij = 0;
        if (st.stuk < 0) {
            Lorriebaan.Wissel w = b.volgende(st.s);
            if (w != null) {
                int kant = w.rechts() ? 1 : -1;
                zij = kort[w.nr()] ? kant : -kant;
            }
        }
        boolean spring = false;
        if (st.stuk >= 0) {
            double tot = b.wissels.get(st.stuk).gat0() - st.s;
            spring = tot > -0.25 && tot <= sprongWijdte(st.v) - 0.05;
        }
        return new Invoer(rem, zij, spring);
    }

    /** How far before a gap's start a hop at speed v may begin and still land past it (about 12 ticks in the air). */
    public static double sprongWijdte(double v) {
        int lucht = 0;
        for (double h = 0, hv = HUP_V; lucht == 0 || h > 0; lucht++) {
            h += hv;
            hv -= ZWAARTE;
            if (h < 0.25) {
                break;
            }
        }
        return lucht * v - (Lorriebaan.GAT - 0.3);
    }

    /** Rides the whole track alone on a plan: ticks from the whistle to the finish (-1 = never), derailments in {@code ontspoord[0]}. */
    public static int rijUit(Lorriebaan b, boolean[] kort, int max, int[] ontspoord) {
        Stand st = new Stand();
        for (int t = 1; t <= max; t++) {
            stap(b, st, bot(b, st, kort));
            if (st.finish) {
                if (ontspoord != null) {
                    ontspoord[0] = st.ontspoord;
                }
                return t;
            }
        }
        if (ontspoord != null) {
            ontspoord[0] = st.ontspoord;
        }
        return -1;
    }
}
