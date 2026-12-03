package nl.juiced.guhs.feature.vadsrijk.zone10.raid;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;

/**
 * Zone 10: what others hear from the raid (add-only): {@link #KLAAR} once per group member per clear (VInt: bond xp); the meld
 * {@code zone10:raid_klaar} (every clear, per group member) and the per-player flag {@code zone10_duim_om} (Z10Stand bit 9, from the first clear
 * on: Drukduim on his N spot, the Pers still, smoke from the tops, hall 6 coloured back). The three scenes after the first clear are
 * {@link Z10RaidNa}'s.
 */
public final class Z10RaidHaken {
    public static final List<Consumer<ServerPlayer>> KLAAR = new CopyOnWriteArrayList<>();
    /** Gametests. */
    public static int geroepen;

    private Z10RaidHaken() {
    }

    static void klaar(ServerPlayer p) {
        geroepen++;
        try {
            Z10Stand.zet(p, Z10Ids.VLAG_DUIM_OM, true);
        } catch (RuntimeException e) {
            // (the flag sender failed: the raid's own reward stands)
        }
        try {
            NpcApi.meld(p, Z10Ids.MELD, "raid_klaar");
        } catch (RuntimeException e) {
            // the quest engine failed: the raid's own reward stands
        }
        for (Consumer<ServerPlayer> c : KLAAR) {
            c.accept(p);
        }
    }
}
