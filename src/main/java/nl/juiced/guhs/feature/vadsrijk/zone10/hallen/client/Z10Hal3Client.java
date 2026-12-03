package nl.juiced.guhs.feature.vadsrijk.zone10.hallen.client;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;

/**
 * Zone 10, hall 3 Dieptal (slice hal3), client: the per-player closed look of the gate of Schacht Nul (the door {@code zone10_schacht_nul} of
 * Z10Barrieres: free air in the tiles, x 5109..5113, z -3017..-3015, y 34..37). As long as this viewer's {@link Z10Ids#VLAG_SCHACHT_NUL} is off,
 * the client shows an old oak gate with a carved face (eyes shut) in the front row of the box (z -3015); when the flag goes on, the cells go
 * back to air. Only on this client: the server's blocks never change (Z10_CONTRACT 5), the barrier does the stopping.
 */
public final class Z10Hal3Client {
    static final BlockPos MIDDEN = new BlockPos(5111, 35, -3015);
    static final double ZICHT = 72;
    private static final Map<BlockPos, BlockState> POORT = new LinkedHashMap<>();
    private static int klok;
    private static boolean dichtGetekend;

    static {
        BlockState plank = Blocks.OAK_PLANKS.defaultBlockState(), balk = Blocks.STRIPPED_OAK_LOG.defaultBlockState(),
                oog = Blocks.DARK_OAK_PLANKS.defaultBlockState();
        for (int x = 5109; x <= 5113; x++) {
            for (int y = 34; y <= 37; y++) {
                BlockState s = (x == 5111 && y <= 36) ? balk : (y == 36 && (x == 5110 || x == 5112)) ? oog : plank;
                POORT.put(new BlockPos(x, y, -3015), s);
            }
        }
    }

    private Z10Hal3Client() {
    }

    public static void init() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tik());
    }

    /** The closed gate's blocks (for tests and other drawers). */
    public static Map<BlockPos, BlockState> poort() {
        return POORT;
    }

    private static void tik() {
        if (++klok % 10 != 0) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) {
            dichtGetekend = false;
            return;
        }
        if (!Vec3.atCenterOf(MIDDEN).closerThan(mc.player.position(), ZICHT)) {
            return;
        }
        boolean dicht = !Z10Stand.Client.vlag(Z10Ids.VLAG_SCHACHT_NUL);
        for (Map.Entry<BlockPos, BlockState> e : POORT.entrySet()) {
            BlockPos p = e.getKey();
            if (!level.isLoaded(p)) {
                return;
            }
            BlockState nu = level.getBlockState(p);
            if (dicht) {
                if (nu.isAir()) {
                    level.setBlock(p, e.getValue(), Block.UPDATE_CLIENTS);
                }
            } else if (dichtGetekend && nu == e.getValue()) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        dichtGetekend = dicht;
    }
}
