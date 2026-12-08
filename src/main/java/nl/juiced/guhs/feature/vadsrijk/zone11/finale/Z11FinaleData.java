package nl.juiced.guhs.feature.vadsrijk.zone11.finale;

import java.util.List;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;

/**
 * Zone 11 finale: what one character remembers ({@code extra("zone11finale")}, Z11_IDS 1): {@code fase} (1..4, the last phase reached: a
 * logout or a faint starts there again, SPELEN11 6.5), {@code klaar} (the Keizer got his koek), {@code plat_<fase>} (fainted so often in that
 * phase: 3 = Vahoegje's steuntje), the accessibility options ({@code opt_<naam>}, all on by default: {@link #OPTIES}) and which after-scenes
 * were seen ({@code gezien_<scene>}).
 */
public final class Z11FinaleData {
    /** Accessibility (SPELEN11 6.6): grijs = the grey veil (off: only a grey rim), flits = the pink flashes of the Oog, steuntje = Vahoegje helps
     *  after 3 faints in one phase. (Screen shake is never used in the finale.) */
    public static final List<String> OPTIES = List.of("grijs", "flits", "steuntje");
    public static final int STEUNTJE_NA = 3;

    private Z11FinaleData() {
    }

    public static CompoundTag data(ServerPlayer p) {
        return Spelers.data(p).extra(Z11Ids.FINALE_DATA);
    }

    public static int fase(ServerPlayer p) {
        return Math.max(1, Math.min(4, data(p).getIntOr("fase", 1)));
    }

    public static void zetFase(ServerPlayer p, int f) {
        data(p).putInt("fase", Math.max(1, Math.min(4, f)));
    }

    public static boolean klaar(ServerPlayer p) {
        return data(p).getBooleanOr("klaar", false);
    }

    public static void zetKlaar(ServerPlayer p) {
        data(p).putBoolean("klaar", true);
        data(p).putInt("fase", 1);   // (a replay starts at the beginning)
    }

    public static int plat(ServerPlayer p, int fase) {
        return data(p).getIntOr("plat_" + fase, 0);
    }

    public static int platErbij(ServerPlayer p, int fase) {
        int n = plat(p, fase) + 1;
        data(p).putInt("plat_" + fase, n);
        data(p).putInt("plat", data(p).getIntOr("plat", 0) + 1);
        return n;
    }

    public static boolean optie(ServerPlayer p, String naam) {
        return data(p).getBooleanOr("opt_" + naam, true);
    }

    public static boolean wissel(ServerPlayer p, String naam) {
        boolean nu = !optie(p, naam);
        data(p).putBoolean("opt_" + naam, nu);
        return nu;
    }

    public static boolean gezien(ServerPlayer p, String scene) {
        return data(p).getBooleanOr("gezien_" + scene, false);
    }

    public static void zetGezien(ServerPlayer p, String scene) {
        data(p).putBoolean("gezien_" + scene, true);
    }

    /** Steuntje on for this phase (3 faints in it, and the option is on)? */
    public static boolean steuntje(ServerPlayer p, int fase) {
        return optie(p, "steuntje") && plat(p, fase) >= STEUNTJE_NA;
    }
}
