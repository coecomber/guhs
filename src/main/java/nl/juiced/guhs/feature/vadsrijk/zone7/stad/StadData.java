package nl.juiced.guhs.feature.vadsrijk.zone7.stad;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;

/**
 * Z7-STAD: what the city looks like for one player, in {@code SpelerData.extra("z7stad")}:
 * <pre>
 *   licht      {wijk: 1 half}     the wards whose chain is done (ambacht, haven, uitvinder, station, platteland)
 *   vol        true               the Centrale woke up (main step 4): everything glows full, the Klokspits parade runs
 *   brug, poortwachter, tram, tramrit, klok    true once
 *   puzzels    {wijk: true}       ward puzzles solved (solving again is allowed and melds again)
 * </pre>
 * Every change is sent to the player's client ({@link #sync}); the client draws it (deco {@code aan}, machines, the lamps).
 */
public final class StadData {
    public static final String SLICE = "z7stad";

    private StadData() {
    }

    static CompoundTag data(ServerPlayer p) {
        return Spelers.data(p).extra(SLICE);
    }

    static CompoundTag map(ServerPlayer p, String naam) {
        CompoundTag d = data(p);
        if (!(d.get(naam) instanceof CompoundTag t)) {
            CompoundTag n = new CompoundTag();
            d.put(naam, n);
            return n;
        }
        return t;
    }

    /** The light level of a ward (0 uit, 1 half) for this player. */
    public static int licht(ServerPlayer p, int wijk) {
        String n = Z7Wijken.naam(wijk);
        return n == null ? 0 : map(p, "licht").getIntOr(n, 0);
    }

    public static boolean vol(ServerPlayer p) {
        return vlag(p, "vol");
    }

    public static boolean vlag(ServerPlayer p, String naam) {
        return data(p).getBooleanOr(naam, false);
    }

    static void zetVlag(ServerPlayer p, String naam, boolean aan) {
        if (aan) {
            data(p).putBoolean(naam, true);
        } else {
            data(p).remove(naam);
        }
        sync(p);
    }

    static void zetLicht(ServerPlayer p, int wijk, int niveau) {
        String n = Z7Wijken.naam(wijk);
        if (n == null) {
            return;
        }
        if (niveau <= 0) {
            map(p, "licht").remove(n);
        } else {
            map(p, "licht").putInt(n, Math.min(1, niveau));
        }
        sync(p);
    }

    public static boolean puzzelOpgelost(ServerPlayer p, String wijk) {
        return map(p, "puzzels").getBooleanOr(wijk, false);
    }

    static void zetPuzzel(ServerPlayer p, String wijk) {
        map(p, "puzzels").putBoolean(wijk, true);
    }

    /** How many wards glow (at least half) for this player. */
    public static int aantalWijken(ServerPlayer p) {
        int n = 0;
        for (int w = 0; w < Z7Wijken.WIJKEN.size(); w++) {
            if (licht(p, w) > 0) {
                n++;
            }
        }
        return n;
    }

    /** Dev/tests: forget everything. */
    static void wis(ServerPlayer p) {
        Spelers.data(p).extra.remove(SLICE);
        sync(p);
    }

    static StadPayloads.Staat staat(ServerPlayer p) {
        int licht = 0;
        for (int w = 0; w < Z7Wijken.WIJKEN.size(); w++) {
            licht |= (licht(p, w) & 3) << (w * 2);
        }
        int v = 0;
        v |= vol(p) ? StadPayloads.VOL : 0;
        v |= vlag(p, "brug") ? StadPayloads.BRUG : 0;
        v |= vlag(p, "poortwachter") ? StadPayloads.POORTWACHTER : 0;
        v |= vlag(p, "tram") ? StadPayloads.TRAM : 0;
        v |= vlag(p, "klok") ? StadPayloads.KLOK : 0;
        v |= vlag(p, "tramrit") ? StadPayloads.TRAMRIT : 0;
        return new StadPayloads.Staat(licht, v);
    }

    /** Sends this player's city state to their client. */
    public static void sync(ServerPlayer p) {
        StadPayloads.stuur(p, staat(p));
    }
}
