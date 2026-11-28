package nl.juiced.guhs.feature.vadsrijk.geluid;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone7.wereld.Z7WereldPlekken;

/**
 * Z7-ambacht: how Vadswatt SOUNDS for a player (VASTELAND_REVAMP Ronde 7/8/14-15: "stad in stilte", districts light up per player).
 * The stad slice keeps the per-player lighting in {@code Spelers.data(p).extra("z7stad").licht} {wijk: 1 half / 2 full}; this class
 * only READS it (by string, no compile dependency) and tells the client one number, which the town music turns into a mood
 * ({@code StadsMuziek.vadswattStemming}):
 * <ul>
 *   <li>0 = silent: no ward lit yet (muffled music box, a ticking clock, whispers);</li>
 *   <li>1 = half: one or more wards lit (the Raderlied wakes up, steam starts puffing);</li>
 *   <li>2 = lit: the Centrale is awake ({@code z7_licht:vol}, or verhaal's main step 4 {@code z7_hq04_hart} done as a fallback).</li>
 * </ul>
 * Sent on change, checked every 2 s for players in zone 7 (and once after a login).
 */
public final class Z7Klank {
    /** The main step after which the town is fully lit (verhaal's id; a fallback when the stad data has no "vol"). */
    public static final String STAP_VOL = "z7_hq04_hart";
    private static final Map<UUID, Integer> GESTUURD = new ConcurrentHashMap<>();

    private Z7Klank() {
    }

    static void register() {
        nl.juiced.guhs.world.TikWacht.post("Z7Klank.tik", e -> tik(e.getServer()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> GESTUURD.remove(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> GESTUURD.remove(e.getEntity().getUUID()));
    }

    /** How lit Vadswatt is for this player (0 silent, 1 half, 2 lit). */
    public static int licht(ServerPlayer p) {
        CompoundTag l = Spelers.data(p).extra("z7stad").getCompoundOrEmpty("licht");
        int licht = 0;
        for (String wijk : l.keySet()) {
            int v = l.getIntOr(wijk, 0);
            licht = Math.max(licht, v >= 2 || "vol".equals(wijk) && v > 0 ? 2 : v > 0 ? 1 : 0);
        }
        if (licht < 2 && Questlog.klaar(p, STAP_VOL)) {
            licht = 2;
        }
        return licht;
    }

    static void tik(MinecraftServer server) {
        if (server.getTickCount() % 40 != 23) {
            return;
        }
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!Vadsrijk.in(p) || !Z7WereldPlekken.inTegels(p.getX(), p.getZ())) {
                continue;
            }
            int l = licht(p);
            Integer oud = GESTUURD.put(p.getUUID(), l);
            if (oud == null || oud != l) {
                PacketDistributor.sendToPlayer(p, new GeluidPayloads.Speel("z7licht", Integer.toString(l)));
            }
        }
    }
}
