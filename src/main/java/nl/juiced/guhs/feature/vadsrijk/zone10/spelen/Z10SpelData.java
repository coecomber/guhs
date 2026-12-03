package nl.juiced.guhs.feature.vadsrijk.zone10.spelen;

import java.time.LocalDate;
import java.time.ZoneId;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;

/**
 * What a player keeps of the games of zone 10 ({@code extra("zone10spelen")}): best score and stars per game, the misses in a row (three and
 * somebody helps), which once-rewards he has, the day of the last Duimkoekje, his Lorrierace ghost. The day is the same for everyone
 * (Europe/Amsterdam): the crystals are out of tune differently every day.
 */
public final class Z10SpelData {
    public static final String SLICE = "zone10spelen";
    private static final ZoneId HIER = ZoneId.of("Europe/Amsterdam");
    /** (dev, tests) days added to today. */
    public static int verschuif;

    private Z10SpelData() {
    }

    public static long dag() {
        return LocalDate.now(HIER).toEpochDay() + verschuif;
    }

    public static CompoundTag data(ServerPlayer p) {
        return Spelers.data(p).extra(SLICE);
    }

    // ---- best and stars --------------------------------------------------------------------------------------------------------------

    /** Keeps the best; true = a new one. {@code lager}: a time. */
    public static boolean record(ServerPlayer p, String spel, int waarde, boolean lager) {
        if (waarde <= 0) {
            return false;
        }
        int oud = best(p, spel);
        if (oud > 0 && (lager ? waarde >= oud : waarde <= oud)) {
            return false;
        }
        data(p).putInt("best_" + spel, waarde);
        return true;
    }

    /** The best score (or time in ticks), 0 = none yet. */
    public static int best(ServerPlayer p, String spel) {
        return data(p).getIntOr("best_" + spel, 0);
    }

    public static int sterren(ServerPlayer p, String spel) {
        return data(p).getIntOr("ster_" + spel, 0);
    }

    public static void zetSterren(ServerPlayer p, String spel, int n) {
        if (n > sterren(p, spel)) {
            data(p).putInt("ster_" + spel, n);
        }
    }

    // ---- three times wrong -------------------------------------------------------------------------------------------------------------

    /** One more miss; true = the third in a row (somebody helps, it counts after all). */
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

    // ---- once ------------------------------------------------------------------------------------------------------------------------

    /** True the first time only (the once-rewards). */
    public static boolean eenmaal(ServerPlayer p, String wat) {
        if (data(p).getBooleanOr("een_" + wat, false)) {
            return false;
        }
        data(p).putBoolean("een_" + wat, true);
        return true;
    }

    public static boolean vandaag(ServerPlayer p, String wat) {
        return data(p).getLongOr("dag_" + wat, -1) == dag();
    }

    /** True the first time today. */
    public static boolean vandaagEerst(ServerPlayer p, String wat) {
        if (vandaag(p, wat)) {
            return false;
        }
        data(p).putLong("dag_" + wat, dag());
        return true;
    }

    // ---- the ghost ---------------------------------------------------------------------------------------------------------------------

    public static int[] geest(ServerPlayer p) {
        return data(p).getIntArray("geest").orElse(new int[0]);
    }

    public static void zetGeest(ServerPlayer p, int[] g) {
        data(p).putIntArray("geest", g);
    }

    /** (dev) forget everything of this slice. */
    public static void wis(ServerPlayer p) {
        for (String k : java.util.List.copyOf(data(p).keySet())) {
            data(p).remove(k);
        }
    }
}
