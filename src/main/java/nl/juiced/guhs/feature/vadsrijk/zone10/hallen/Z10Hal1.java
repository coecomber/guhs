package nl.juiced.guhs.feature.vadsrijk.zone10.hallen;

import java.util.function.BiConsumer;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.BellBlock;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;

/**
 * Zone 10 hall 1 (Onderdak, the poortmond, the foot, gallery 1-2; slice hal1). The world itself is map tiles
 * (tools/vadsrijk/zone10/hal_1.py); this class only does the one thing a tile cannot: the bell of the lorry station by the poortmond
 * lends a lorry for the lorrielijn (BOUWPLAN10 B6, NOTITIES_Z10_RIJDEN: action {@code zone10_rijdier:verzetslorrie} of slice rijden,
 * null-safe: without that slice the bell just rings). The station's spot is the anchor {@code zone10_lorrie_start} (PL/hal1.json).
 */
public final class Z10Hal1 {
    /** How far from {@code zone10_lorrie_start} a bell counts as the station's bell. */
    static final int STRAAL = 4;
    static final String ACTIE = "zone10_rijdier";
    static final String LEEN = "verzetslorrie";

    private Z10Hal1() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Z10Hal1::klik);
    }

    /** True when pos is the bell of the lorry station (any bell within STRAAL of the anchor). */
    public static boolean stationsbel(BlockPos pos) {
        BlockPos s = Z10WereldPlekken.plek("zone10_lorrie_start");
        return s != null && pos.distManhattan(s) <= STRAAL * 2 && Math.abs(pos.getX() - s.getX()) <= STRAAL && Math.abs(pos.getZ() - s.getZ()) <= STRAAL
                && Math.abs(pos.getY() - s.getY()) <= 2;
    }

    private static void klik(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !Vadsrijk.in(p) || !(e.getLevel().getBlockState(e.getPos()).getBlock() instanceof BellBlock)
                || !stationsbel(e.getPos())) {
            return;
        }
        BiConsumer<ServerPlayer, String> a = QuestMotor.ACTIES.get(ACTIE);
        if (a != null) {
            a.accept(p, LEEN);
        }
    }
}
