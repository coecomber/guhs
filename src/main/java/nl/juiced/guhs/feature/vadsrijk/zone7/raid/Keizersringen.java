package nl.juiced.guhs.feature.vadsrijk.zone7.raid;

import java.util.List;

import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;

/**
 * Z7-RAID: the four Keizersringen that will open the Keizerzone (VASTELAND_REVAMP ronde 1-3: "opent met alle 4 Keizersringen,
 * Ringeling + de 3 andere Vingers"). One flag per ring on the character ({@code Spelers.data(p).gezien} entry
 * {@code keizersring:<vinger>}); the item ({@link Z7RaidLoot#KEIZERSRING}) is the keepsake in your bag.
 * <ul>
 *   <li>{@code ringvinger}: zone 6 gives no ring item; a clear of De Sterrendovende Toren counts (the flag is set on read);</li>
 *   <li>{@code wijsvinger}: De Wijstoren (this raid), set on the first clear;</li>
 *   <li>{@code langevinger}, {@code duim}: later choice zones.</li>
 * </ul>
 */
public final class Keizersringen {
    public static final List<String> VINGERS = List.of("ringvinger", "wijsvinger", "langevinger", "duim");

    private Keizersringen() {
    }

    public static boolean heeft(ServerPlayer p, String vinger) {
        var d = Spelers.data(p);
        if ("ringvinger".equals(vinger) && !d.gezien.contains("keizersring:ringvinger") && d.extra("z6raid").getBooleanOr("clear", false)) {
            d.gezien.add("keizersring:ringvinger");
        }
        return d.gezien.contains("keizersring:" + vinger);
    }

    public static void geef(ServerPlayer p, String vinger) {
        Spelers.data(p).gezien.add("keizersring:" + vinger);
    }

    public static int aantal(ServerPlayer p) {
        int n = 0;
        for (String v : VINGERS) {
            if (heeft(p, v)) {
                n++;
            }
        }
        return n;
    }
}
