package nl.juiced.guhs.feature.vadsrijk.zone7.raid;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;

/**
 * Z7-RAID: what other slices hear from the raid, only through strings (Z7_CONTRACT):
 * <ul>
 *   <li>{@link #KLAAR}: Wijsneus was cheered up in a clear, once per group member in the tower (add-only list);</li>
 *   <li>the meld {@code z7:raid_klaar} (quest objective {@code {"soort":"meld","doel":"z7:raid_klaar"}});</li>
 *   <li>the mount roll: {@code QuestMotor.ACTIES.get("z7_rijdier")} with {@code rol_tandwielspin} (the rijdieren slice's
 *       RijdierBuit source {@code z7raid_tandwielspin}: 10 % per clear, sure after 15 misses). Null-safe when it is missing.</li>
 * </ul>
 */
public final class Z7RaidHaken {
    public static final List<Consumer<ServerPlayer>> KLAAR = new CopyOnWriteArrayList<>();
    public static final String RIJDIER_ACTIE = "z7_rijdier", RIJDIER_ROL = "rol_tandwielspin";
    /** Gametests: how often the hook ran, how often the mount roll was asked. */
    public static int geroepen, rijdierGevraagd;

    private Z7RaidHaken() {
    }

    static void klaar(ServerPlayer p) {
        geroepen++;
        try {
            NpcApi.meld(p, "z7", "raid_klaar");
        } catch (RuntimeException e) {
            // the quest engine failed: the raid's own reward stands
        }
        BiConsumer<ServerPlayer, String> rijdier = QuestMotor.ACTIES.get(RIJDIER_ACTIE);
        if (rijdier != null) {
            rijdierGevraagd++;
            try {
                rijdier.accept(p, RIJDIER_ROL);
            } catch (RuntimeException e) {
                // the mount slice failed: nothing else breaks
            }
        }
        for (Consumer<ServerPlayer> c : KLAAR) {
            c.accept(p);
        }
    }
}
