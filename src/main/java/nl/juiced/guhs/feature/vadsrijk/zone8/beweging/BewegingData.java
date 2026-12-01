package nl.juiced.guhs.feature.vadsrijk.zone8.beweging;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;

/**
 * Z8-BEWEGING: what this slice remembers per player, in {@code SpelerData.extra("z8beweging")}:
 * <pre>
 *   puzzels  {hert|zwaan|beer: true}   solved (solving again is allowed and melds again)
 *   katrol   {1|2|3: true}             sandwiches taken out of the pulleys in this run of z8_be1_ketting
 *   scene    "finale"                  a scene that started and has not ended (logging out: its text comes at the next login)
 *   rit      "lange_baan"              riding (a crash in the air: put down at its end at the next login)
 * </pre>
 */
public final class BewegingData {
    public static final String SLICE = "z8beweging";

    private BewegingData() {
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

    /** Did this player solve puzzle hert, zwaan or beer before? */
    public static boolean opgelost(ServerPlayer p, String puzzel) {
        return map(p, "puzzels").getBooleanOr(puzzel, false);
    }

    static void zetOpgelost(ServerPlayer p, String puzzel) {
        map(p, "puzzels").putBoolean(puzzel, true);
        Z8BewegingPayloads.sync(p);
    }

    static String tekst(ServerPlayer p, String naam) {
        return data(p).getStringOr(naam, "");
    }

    static void zet(ServerPlayer p, String naam, String waarde) {
        if (waarde.isEmpty()) {
            data(p).remove(naam);
        } else {
            data(p).putString(naam, waarde);
        }
    }

    static void wis(ServerPlayer p) {
        CompoundTag d = data(p);
        for (String k : java.util.List.copyOf(d.keySet())) {
            d.remove(k);
        }
        Z8BewegingPayloads.sync(p);
    }
}
