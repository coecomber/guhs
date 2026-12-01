package nl.juiced.guhs.feature.vadsrijk.zone7.verhaal;

import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten;
import nl.juiced.guhs.feature.vadsrijk.zone7.stad.StadPlekken;

/**
 * 1.11.6 "Vindbaar" in zone 7 (looks: data/guhs/vadsrijk/vondsten/z7.json, objects: tools/features/vadsrijk_vind_z7.py):
 * <ul>
 *   <li>the six find quests (hats, posters, letters, scrap, sheet music, zeppelin parts): objects you right-click ({@link Z7Haken#vind});</li>
 *   <li>the five ward puzzles and the first tram ride: the tracker and the mark are at the real valve box / tube-post pillar that the
 *   stad slice set ({@link StadPlekken#waar}), not at the square next to it;</li>
 *   <li>the one-place objectives (cranes, kites, cookies, roofs, ...): only a look in the data, their poi is the spot.</li>
 * </ul>
 */
final class Z7Vondsten {
    /** Objective -> the stad slice's block it is about, and the poi it falls back to while that block is not set yet. */
    private record Blok(String meld, String blok, String poi) {
    }

    private Z7Vondsten() {
    }

    static void registreer() {
        Vondsten.IN_VOLGORDE.add("z7_");
        Z7VerhaalPlekken.VONDST.forEach((soort, plekken) -> Vondsten.vondst(soort, plekken, (p, sl, id, b) -> Z7Haken.vind(p, sl, soort, id, b)));
        Z7VerhaalPlekken.PUZZEL_POI.forEach((wijk, poi) -> blok(new Blok("z7:puzzel_" + wijk, "puzzel_" + wijk, poi)));
        blok(new Blok("z7:tramrit", "halte_station", "z7_raderstation"));
    }

    private static void blok(Blok b) {
        Vondsten.doelwit(b.meld(), p -> Z7Haken.wachtOp(p, b.meld()) ? Map.of("blok", waar(p, b)) : Map.of());
    }

    private static BlockPos waar(ServerPlayer p, Blok b) {
        @Nullable MinecraftServer s = p.level().getServer();
        BlockPos w = s == null ? null : StadPlekken.waar(s, b.blok());
        return w != null ? w : Z7VerhaalPlekken.poi(b.poi());
    }
}
