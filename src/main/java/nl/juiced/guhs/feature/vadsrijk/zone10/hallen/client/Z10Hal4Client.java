package nl.juiced.guhs.feature.vadsrijk.zone10.hallen.client;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;
import nl.juiced.guhs.feature.vadsrijk.zone10.hallen.Z10Hal4;

/**
 * Zone 10 hall 4, client: the heel door of Koning Ikwil III drawn shut for whoever has not opened it yet (Z10Stand.Client, flag
 * {@code zone10_hiel_open}). Client-side blocks only (like the drawbridge of zone 7): the server keeps free air and Z10Barrieres does the
 * stopping, so nobody else's door changes. Checked twice a second near the heel; put back to air when the flag comes, far away or on a
 * new level. Never drawn into the viewer himself.
 */
public final class Z10Hal4Client {
    private static final Map<BlockPos, BlockState> GEZET = new LinkedHashMap<>();
    private static ClientLevel level;
    private static int tel;

    private Z10Hal4Client() {
    }

    public static void init() {
        NeoForge.EVENT_BUS.addListener(Z10Hal4Client::tick);
    }

    private static void tick(ClientTickEvent.Post event) {
        if (++tel % 10 != 0) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel l = mc.level;
        if (l != level) {
            GEZET.clear();
            level = l;
        }
        if (l == null || mc.player == null) {
            return;
        }
        Map<BlockPos, BlockState> deur = Z10Hal4.deur();
        boolean dicht = !deur.isEmpty() && Vadsrijk.in(l) && !Z10Stand.Client.vlag(Z10Ids.VLAG_HIEL);
        if (dicht) {
            BlockPos h = deur.keySet().iterator().next();
            dicht = Math.abs(mc.player.getX() - h.getX()) < Z10Hal4.BIJ && Math.abs(mc.player.getZ() - h.getZ()) < Z10Hal4.BIJ;
        }
        if (dicht) {
            AABB lijf = mc.player.getBoundingBox();
            for (Map.Entry<BlockPos, BlockState> e : deur.entrySet()) {
                BlockPos p = e.getKey();
                if (GEZET.containsKey(p) || !l.isLoaded(p) || !l.getBlockState(p).isAir() || lijf.intersects(new AABB(p))) {
                    continue;
                }
                l.setBlock(p, e.getValue(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                GEZET.put(p.immutable(), e.getValue());
            }
            // a chunk resent by the server is air again: draw it again next time
            GEZET.entrySet().removeIf(e -> l.isLoaded(e.getKey()) && l.getBlockState(e.getKey()).isAir());
        } else if (!GEZET.isEmpty()) {
            for (Map.Entry<BlockPos, BlockState> e : GEZET.entrySet()) {
                if (l.isLoaded(e.getKey()) && l.getBlockState(e.getKey()) == e.getValue()) {
                    l.setBlock(e.getKey(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
            GEZET.clear();
        }
    }
}
