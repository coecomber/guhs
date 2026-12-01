package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.zone3.systemen.Z3Data;

/**
 * Tournament ribbons and stars per character ({@code SpelerData.extra("z8spelen")}): a match gives 2 + 3 per star, no daily cap, after 10
 * matches of the same game on one day the half. Worth nothing outside Madam Lint's stall; no xp, no coins, nothing that touches a fight.
 * <pre>
 *   lintjes {int}  ster {game: 1..3}  dag "2026-12-01"  potjes {game: n today}  mislukt {game: n}
 * </pre>
 */
public final class Lintjes {
    public static final String SLICE = "z8spelen";
    public static final int BASIS = 2, PER_STER = 3, VOL_PER_DAG = 10;

    private Lintjes() {
    }

    public static CompoundTag tag(Player p) {
        return Spelers.data(p).extra(SLICE);
    }

    public static int aantal(Player p) {
        return tag(p).getIntOr("lintjes", 0);
    }

    public static void geef(Player p, int n) {
        tag(p).putInt("lintjes", Math.max(0, aantal(p) + n));
    }

    public static boolean neem(Player p, int n) {
        if (aantal(p) < n) {
            return false;
        }
        tag(p).putInt("lintjes", aantal(p) - n);
        return true;
    }

    /** The best stars of this character in a game. */
    public static int ster(Player p, String spel) {
        return tag(p).getCompoundOrEmpty("ster").getIntOr(spel, 0);
    }

    public static int potjesVandaag(Player p, String spel) {
        dag(p);
        return tag(p).getCompoundOrEmpty("potjes").getIntOr(spel, 0);
    }

    private static void dag(Player p) {
        String nu = Z3Data.dag();
        if (!nu.equals(tag(p).getStringOr("dag", ""))) {
            tag(p).putString("dag", nu);
            tag(p).put("potjes", new CompoundTag());
        }
    }

    /** What a match with this many stars is worth as the n-th of the day (n from 1). */
    public static int waarde(int sterren, int n) {
        int v = BASIS + PER_STER * sterren;
        return n > VOL_PER_DAG ? (v + 1) / 2 : v;
    }

    /** A match counted: gives the ribbons and remembers the stars. */
    public static int verdien(ServerPlayer p, String spel, int sterren) {
        dag(p);
        CompoundTag potjes = tag(p).getCompoundOrEmpty("potjes");
        int n = potjes.getIntOr(spel, 0) + 1;
        potjes.putInt(spel, n);
        tag(p).put("potjes", potjes);
        zetSter(p, spel, sterren);
        int v = waarde(sterren, n);
        geef(p, v);
        return v;
    }

    public static void zetSter(Player p, String spel, int sterren) {
        if (sterren > ster(p, spel)) {
            CompoundTag s = tag(p).getCompoundOrEmpty("ster");
            s.putInt(spel, sterren);
            tag(p).put("ster", s);
        }
    }

    /** One more try without a star: how many in a row now. */
    static int mislukt(ServerPlayer p, String spel) {
        CompoundTag m = tag(p).getCompoundOrEmpty("mislukt");
        int n = m.getIntOr(spel, 0) + 1;
        m.putInt(spel, n);
        tag(p).put("mislukt", m);
        return n;
    }

    static void gelukt(ServerPlayer p, String spel) {
        CompoundTag m = tag(p).getCompoundOrEmpty("mislukt");
        m.remove(spel);
        tag(p).put("mislukt", m);
    }

    /** At least one star in all four tournament games (the bow or the falcon counts for the shooting). */
    public static boolean overalEenSter(Player p) {
        return ster(p, "steek") > 0 && ster(p, "taart") > 0 && ster(p, "zeepkist") > 0 && (ster(p, "boog") > 0 || ster(p, "valk") > 0);
    }
}
