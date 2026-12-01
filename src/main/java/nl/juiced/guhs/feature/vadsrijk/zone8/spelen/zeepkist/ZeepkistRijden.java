package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.zeepkist;

import java.util.Random;

import net.minecraft.util.Mth;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.lijn.Baan;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.lijn.LijnEntity.Invoer;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.lijn.LijnEntity.Stand;
import nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren.lijn.LijnpaardEntity;

/**
 * Zone 8, the race: one tick of a soapbox on its rail, the same in the rider's game and on the server, and how a bot drives. Downhill
 * pulls, the air and the wood hold back; in a bend it drifts outwards and the inside is shorter; straw bumps, mud slows, bubbles push,
 * a hop goes over mud and bubbles and a straight landing gives a push, a slippery spot spins you round.
 */
public final class ZeepkistRijden {
    /** The most a soapbox ever does (blocks per tick), the pull per block of drop, the base push, the drag. */
    public static final double MAX = 0.95, TREK = 0.070, BASIS = 0.0035, WEERSTAND = 0.064;
    /** Start: rolling away, and extra per good push (three = the rocket start). */
    public static final double START_V = 0.10, DUW_V = 0.075;
    public static final double BEL_V = 0.10, LANDING_V = 0.035, APPLAUS_V = 0.03, REM = 0.024;
    /** The horn clears this far ahead (blocks). */
    public static final double TOETER = 15;
    /** What happened this tick (Stand.gebeurd). */
    public static final int BONK = 1, MODDER = 2, BEL = 4, KIP = 8, HUP = 16, LANDING = 32, TOL = 64;

    private ZeepkistRijden() {
    }

    /**
     * One tick.
     *
     * @param glad  slippery spots: {s, lat, entity id of who left it} triples
     * @param ik    this soapbox's entity id (your own spot does nothing)
     * @param vrij  chickens up to here have run off (the horn)
     */
    public static void stap(Zeepkistbaan z, Stand st, Invoer in, double[] glad, int ik, double vrij) {
        Baan b = z.baan;
        st.gebeurd = 0;
        double stuur = Mth.clamp(in.stuur(), -1, 1);
        if (st.tol > 0) {
            st.tol--;
            stuur = 0;
        }
        double helling = b.helling(st.s), bocht = b.bocht(st.s);
        st.v += BASIS - helling * TREK - WEERSTAND * st.v * st.v;
        if (in.vooruit() < -0.1) {
            st.v -= REM;
        }
        if (st.traag > 0) {
            st.traag--;
            st.v *= 0.955;
        }
        boolean lucht = st.hup > 0.05;
        // sideways: the wheel, and the bend pushes outwards
        double grip = lucht ? 0.35 : 0.35 + 0.65 * Math.min(1, st.v / 0.3);
        st.latV += (stuur * 0.19 * grip - st.latV) * (lucht ? 0.12 : 0.28);
        st.lat += st.latV - (lucht ? 0 : bocht * st.v * st.v * 2.2);
        double w = z.half();
        st.bonk = Math.min(99, st.bonk + 1);
        if (Math.abs(st.lat) > w) {
            st.lat = Math.copySign(w, st.lat);
            if (st.bonk > 12) {
                st.v *= 0.80;
                st.bonk = 0;
                st.gebeurd |= BONK;
            } else {
                st.v *= 0.985;   // (scraping along the straw)
            }
            st.latV = -st.latV * 0.6;
        }
        st.v = Mth.clamp(st.v, 0.05, MAX);
        double oud = st.s;
        st.s = Math.min(b.lengte, st.s + st.v / Mth.clamp(1 - st.lat * bocht, 0.75, 1.3));
        // what lies there
        for (int i = 0; i < z.dingen.size(); i++) {
            Zeepkistbaan.Ding d = z.dingen.get(i);
            if (d.s() < oud - 2) {
                continue;
            }
            if (d.s() > st.s + 2) {
                break;
            }
            double ds = st.s - d.s(), dl = Math.abs(st.lat - d.lat());
            switch (d.soort()) {
                case BEL -> {
                    if (i > st.laatste && Math.abs(ds) < 0.9 && dl < 1.0 && st.hup < 1.0) {
                        st.laatste = i;
                        st.v += BEL_V;
                        st.gebeurd |= BEL;
                    }
                }
                case MODDER -> {
                    if (Math.abs(ds) < 1.7 && dl < 1.3 && !lucht) {
                        if (st.traag < 4) {
                            st.gebeurd |= MODDER;
                        }
                        st.traag = 8;
                    }
                }
                case KIP -> {
                    if (i > st.laatste && Math.abs(ds) < 0.9 && dl < 0.9 && st.hup < 0.7 && d.s() > vrij) {
                        st.laatste = i;
                        st.v *= 0.62;
                        st.gebeurd |= KIP;
                    }
                }
            }
        }
        for (int i = 0; i + 2 < glad.length; i += 3) {
            if ((int) glad[i + 2] != ik && st.tol == 0 && !lucht && Math.abs(st.s - glad[i]) < 0.9 && Math.abs(st.lat - glad[i + 1]) < 0.9 && oud < glad[i] + 0.9) {
                st.tol = 16;
                st.v *= 0.72;
                st.gebeurd |= TOL;
            }
        }
        boolean grond = st.hup <= 0 && st.hupV <= 0;
        boolean land = LijnpaardEntity.hup(st, in.spring() && st.tol == 0, 0.26);
        if (grond && st.hupV > 0) {
            st.gebeurd |= HUP;
        }
        if (land && Math.abs(in.stuur()) < 0.1 && Math.abs(st.lat) < w - 0.4) {
            st.v += LANDING_V;   // (landed straight)
            st.gebeurd |= LANDING;
        }
    }

    /** Two soapboxes side by side push each other softly apart: this one's push (blocks this tick). */
    public static double duw(double s, double lat, double s2, double lat2) {
        double ds = Math.abs(s - s2), dl = lat - lat2;
        if (ds > 2.0 || Math.abs(dl) > 1.5) {
            return 0;
        }
        return (dl >= 0 ? 1 : -1) * 0.05 * (1 - ds / 2.5);
    }

    // ---- bots ----------------------------------------------------------------------------------------------------------------------

    /** How a bot drives: how well it aims (0..1), pushes at the start (0..3), keeps right, brakes for chickens, hops over mud. */
    public record Bot(String id, double kunde, int duwen, double rechts, boolean kippen, double hup) {
    }

    /** One tick of a bot's wheel: it looks ahead, goes for gates and bubbles, round mud and chickens; less skilled = late and wobbly. */
    public static Invoer bot(Zeepkistbaan z, Bot bot, Stand st, Random r, int t) {
        Baan b = z.baan;
        double doel = bot.rechts, gewicht = 0.2;
        // the inside of the bend ahead
        double bocht = b.bocht(st.s + 8);
        doel += Mth.clamp(bocht * 30, -1.2, 1.2) * bot.kunde;
        for (Zeepkistbaan.Poort p : z.poorten) {
            double d = p.s() - st.s;
            if (d > 0 && d < 22) {
                doel = p.lat();
                gewicht = 1;
            }
        }
        boolean spring = false, rem = false;
        if (gewicht < 1) {
            for (Zeepkistbaan.Ding d : z.dingen) {
                double v = d.s() - st.s;
                if (v < 0.5 || v > 6 + 10 * bot.kunde) {
                    continue;
                }
                if (d.soort() == Zeepkistbaan.Soort.BEL) {
                    if (bot.kunde > 0.4) {
                        doel = d.lat();
                    }
                } else if (Math.abs(doel - d.lat()) < 1.7) {
                    doel = d.lat() + (d.lat() > 0 ? -2.1 : 2.1);
                    if (d.soort() == Zeepkistbaan.Soort.KIP && bot.kippen && v < 6 && Math.abs(st.lat - d.lat()) < 1.4) {
                        rem = true;
                    }
                    if (d.soort() == Zeepkistbaan.Soort.MODDER && v < 2.2 && Math.abs(st.lat - d.lat()) < 1.3) {
                        spring = r.nextDouble() < bot.hup;
                    }
                }
                break;
            }
        }
        doel += Math.sin(t * 0.07 + bot.id.hashCode()) * (1 - bot.kunde) * 1.6;
        double w = z.half() - 0.25;
        double fout = Mth.clamp(doel, -w, w) - st.lat;
        // against the drift of the bend
        double stuur = Mth.clamp(fout * 0.9 - st.latV * 2 + b.bocht(st.s) * st.v * st.v * 9, -1, 1);
        return new Invoer(rem && st.v > 0.12 ? -1 : 0, Math.abs(stuur) < 0.12 ? 0 : stuur, spring);
    }

    /** Rides the whole track alone: the ticks from the whistle to the finish (-1 = it never got there). */
    public static int rijUit(Zeepkistbaan z, Bot bot, long seed, int max) {
        Stand st = new Stand();
        st.s = z.start;
        st.v = START_V + bot.duwen * DUW_V;
        Random r = new Random(seed);
        double[] niks = new double[0];
        int wacht = 0;
        for (int t = 1; t <= max; t++) {
            if (wacht > 0) {
                wacht--;
                continue;
            }
            double oud = st.s;
            stap(z, st, bot(z, bot, st, r, t), niks, -1, -1);
            for (Zeepkistbaan.Poort p : z.poorten) {
                if (oud < p.s() && st.s >= p.s() && Math.abs(st.lat - p.lat()) > Zeepkistbaan.POORT) {
                    st.s = p.s() - 7;
                    st.v = START_V;
                    wacht = 20;
                }
            }
            if (st.s >= z.finish) {
                return t;
            }
        }
        return -1;
    }
}
