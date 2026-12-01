package nl.juiced.guhs.feature.vadsrijk.zone8.raid;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;

/**
 * Zone 8: what others hear from the raid (add-only): {@link #KLAAR} once per group member per clear (VInt: bond xp); the meld
 * {@code z8:raid_klaar} (every clear, per group member) and the flag {@code z8_brie_om} (from the first clear on). The four scenes after
 * the first clear are {@link Z8RaidNa}'s.
 */
public final class Z8RaidHaken {
    public static final List<Consumer<ServerPlayer>> KLAAR = new CopyOnWriteArrayList<>();
    /** Gametests. */
    public static int geroepen;

    private Z8RaidHaken() {
    }

    static void klaar(ServerPlayer p) {
        geroepen++;
        Questlog.zetVlag(p, Z8Ids.VLAG_BRIE_OM, true);
        try {
            NpcApi.meld(p, Z8Ids.MELD, "raid_klaar");
        } catch (RuntimeException e) {
            // the quest engine failed: the raid's own reward stands
        }
        for (Consumer<ServerPlayer> c : KLAAR) {
            c.accept(p);
        }
    }
}
