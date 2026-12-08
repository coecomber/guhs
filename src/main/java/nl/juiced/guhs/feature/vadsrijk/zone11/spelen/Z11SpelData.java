package nl.juiced.guhs.feature.vadsrijk.zone11.spelen;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;

/**
 * What a player keeps of the games of zone 11 ({@code extra("zone11spelen")}): best score and stars per game, the misses in a row (three
 * and somebody helps), the once-rewards, which poster squares he covered for good, which spots already counted for a side quest. The day
 * is the same for everyone (Europe/Amsterdam): the pipe puzzles change every day, the Tuesday rule of the stamps reads the real weekday.
 */
public final class Z11SpelData {
    public static final String SLICE = "zone11spelen";
    private static final ZoneId HIER = ZoneId.of("Europe/Amsterdam");
    /** (dev, tests) days added to today. */
    public static int verschuif;

    private Z11SpelData() {
    }

    public static long dag() {
        return LocalDate.now(HIER).toEpochDay() + verschuif;
    }

    public static DayOfWeek weekdag() {
        return LocalDate.ofEpochDay(dag()).getDayOfWeek();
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

    /** True the first time only. */
    public static boolean eenmaal(ServerPlayer p, String wat) {
        if (data(p).getBooleanOr("een_" + wat, false)) {
            return false;
        }
        data(p).putBoolean("een_" + wat, true);
        return true;
    }

    public static boolean ooit(ServerPlayer p, String wat) {
        return data(p).getBooleanOr("een_" + wat, false);
    }

    /**
     * A spot (station, square) counts once for a side quest that wants three different ones (r2_4: three gardens, r3_2: three quarters):
     * true when this quest is running and this spot did not count for it yet. What counted before the quest started does not count.
     */
    public static boolean telVoorQuest(ServerPlayer p, String quest, String plek) {
        if (!Questlog.actief(p, quest)) {
            return false;
        }
        return eenmaal(p, "q_" + quest + "_" + plek);
    }

    /** (dev) forget everything of this slice. */
    public static void wis(ServerPlayer p) {
        for (String k : java.util.List.copyOf(data(p).keySet())) {
            data(p).remove(k);
        }
    }
}
