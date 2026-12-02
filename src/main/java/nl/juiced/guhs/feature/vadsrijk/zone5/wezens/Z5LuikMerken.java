package nl.juiced.guhs.feature.vadsrijk.zone5.wezens;

import java.util.Map;

import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing;
import nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten;

/**
 * 1.11.6 "Vindbaar": the hatches and cloud lifts of Hoogvads ({@link Z5WezensPlekken#LUIKEN}) can be seen: a mark + "Rechtsklik: ..."
 * within {@link Vondsten#ALTIJD_ZICHT} blocks (client-only, no blocks; looks in {@code vondsten/ambacht.json}, objective
 * {@code z5luik:<id>}). The two secret ways IN ({@link #GEHEIM}) only once the player used them or has been inside.
 */
public final class Z5LuikMerken {
    /** The secret ways in -> the area behind them. */
    public static final Map<String, String> GEHEIM = Map.of("buik_in", "z5_buikgangen", "nest_in", "z5_schuilnest");
    private static final String SLICE = "z5wezens_luik";

    private Z5LuikMerken() {
    }

    public static String doel(String luik) {
        return "z5luik:" + luik;
    }

    static void registreer() {
        for (Z5WezensPlekken.Luik l : Z5WezensPlekken.LUIKEN) {
            Vondsten.altijd(doel(l.id()), p -> kent(p, l.id()) ? Map.of(l.id(), l.klik()) : Map.of(), (p, sl, id, b) -> Z5Bouw.ga(p, sl, l));
        }
    }

    /** May this player see the mark of this hatch? */
    public static boolean kent(ServerPlayer p, String luik) {
        String gebied = GEHEIM.get(luik);
        return gebied == null || Spelers.data(p).extra(SLICE).getBooleanOr(luik, false) || Voltooiing.bezocht(p, gebied);
    }

    /** This player went through it. */
    static void gebruikt(ServerPlayer p, String luik) {
        if (GEHEIM.containsKey(luik)) {
            Spelers.data(p).extra(SLICE).putBoolean(luik, true);
        }
    }
}
