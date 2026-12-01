package nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern;

import java.time.LocalDate;
import java.time.ZoneId;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;

/**
 * What every little game of zone 9 shares: the day (another dream, complaint, answer every day), what a player already did, "three times
 * wrong and somebody helps", and the melds.
 */
public final class Z9Dag {
    public static final String SLICE = "z9spelen";
    private static final ZoneId HIER = ZoneId.of("Europe/Amsterdam");
    /** (dev, tests) days added to today. */
    public static int verschuif;
    /** (dev, tests) every game is open. */
    public static boolean allesOpen;

    private Z9Dag() {
    }

    public static long dag() {
        return LocalDate.now(HIER).toEpochDay() + verschuif;
    }

    /** Today's number 0..n-1 of one pool: the same for everyone, another one every day, all of them before one comes back. */
    public static int vandaag(String pool, int n) {
        return (int) Math.floorMod(dag() + Math.floorMod(pool.hashCode(), n), (long) n);
    }

    public static CompoundTag data(ServerPlayer p) {
        return Spelers.data(p).extra(SLICE);
    }

    // ---- once a day --------------------------------------------------------------------------------------------------------------------

    public static boolean vandaagGedaan(ServerPlayer p, String wat) {
        return data(p).getLongOr("dag_" + wat, -1) == dag();
    }

    public static void zetGedaan(ServerPlayer p, String wat) {
        data(p).putLong("dag_" + wat, dag());
    }

    // ---- three times wrong -------------------------------------------------------------------------------------------------------------

    /** One more miss; true = that was the third in a row: somebody helps and it counts after all. */
    public static boolean mislukt(ServerPlayer p, String spel) {
        int n = data(p).getIntOr("mis_" + spel, 0) + 1;
        if (n >= 3) {
            data(p).remove("mis_" + spel);
            return true;
        }
        data(p).putInt("mis_" + spel, n);
        return false;
    }

    public static void gelukt(ServerPlayer p, String spel) {
        data(p).remove("mis_" + spel);
    }

    // ---- personal bests ----------------------------------------------------------------------------------------------------------------

    /** Keeps the best; true = this is a new one. */
    public static boolean record(ServerPlayer p, String spel, int waarde, boolean lager) {
        int oud = data(p).getIntOr("best_" + spel, -1);
        if (oud >= 0 && (lager ? waarde >= oud : waarde <= oud)) {
            return false;
        }
        data(p).putInt("best_" + spel, waarde);
        return true;
    }

    public static int best(ServerPlayer p, String spel) {
        return data(p).getIntOr("best_" + spel, -1);
    }

    // ---- melds -------------------------------------------------------------------------------------------------------------------------

    /** This game was played (to its end, once per time). */
    public static void gespeeld(ServerPlayer p, String spel) {
        NpcApi.meld(p, Z9Ids.MELD_SPEL, spel + ":gespeeld");
    }

    public static void verhaal(ServerPlayer p, String melding) {
        NpcApi.meld(p, Z9Ids.MELD, melding);
    }

    // ---- what is open --------------------------------------------------------------------------------------------------------------------

    /** Is this quest done (or everything open for tests)? */
    public static boolean na(ServerPlayer p, String quest) {
        return allesOpen || Questlog.klaarLees(p, quest);
    }

    /** Done or running. */
    public static boolean vanaf(ServerPlayer p, String quest) {
        return allesOpen || Questlog.klaarLees(p, quest) || Questlog.actief(p, quest);
    }
}
