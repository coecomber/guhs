package nl.juiced.guhs.feature.vadsrijk.zone11.raid;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand;

/**
 * Zone 11: what others hear from the raid (add-only): {@link #KLAAR} once per group member per clear (VInt: bond xp); the meld
 * {@code zone11:raid_klaar} (every clear, per group member: the story waits for it) and the per-player flag {@code zone11_raid} (Z11Stand bit 9,
 * from the first clear on: hq17 opens). NOT Vahoegje: he grows in hq17/hq18. The three scenes after the first clear are {@link Z11RaidNa}'s.
 */
public final class Z11RaidHaken {
    public static final List<Consumer<ServerPlayer>> KLAAR = new CopyOnWriteArrayList<>();
    /** Gametests. */
    public static int geroepen;

    private Z11RaidHaken() {
    }

    static void klaar(ServerPlayer p) {
        geroepen++;
        try {
            Z11Stand.zet(p, Z11Ids.VLAG_RAID, true);
        } catch (RuntimeException e) {
            // (the flag sender failed: the raid's own reward stands)
        }
        try {
            NpcApi.meld(p, Z11Ids.MELD, "raid_klaar");
        } catch (RuntimeException e) {
            // the quest engine failed: the raid's own reward stands
        }
        for (Consumer<ServerPlayer> c : KLAAR) {
            c.accept(p);
        }
    }
}
