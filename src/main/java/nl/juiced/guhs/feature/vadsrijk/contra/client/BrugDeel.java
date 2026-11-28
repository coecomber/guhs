package nl.juiced.guhs.feature.vadsrijk.contra.client;

import java.util.LinkedHashMap;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import nl.juiced.guhs.feature.vadsrijk.contra.Contrapties;
import nl.juiced.guhs.feature.vadsrijk.contra.Voxels;
import nl.juiced.guhs.feature.vadsrijk.zone7.stad.client.StadClient;

/**
 * Z7-STAD: the movable part of the Koperen Ophaalbrug in the arrival scene (client only, for the player who watches it). When the
 * scene starts, the deck's real blocks (the world slice's {@code anker_ophaalbrug_deel}: 12 long, hinge at the north quay) are
 * copied into a mesh and hidden on this client; the Poortwachter's renderer draws the copy raised and lowering around the hinge
 * while he winds the winch; at the end the real blocks come back. Nothing changes on the server.
 */
public final class BrugDeel {
    /** The deck box around the anchor: x +-5, y -2..+3, z from the hinge (anchor z - 5) to anchor z + 6. */
    private static final int DX = 5, Y0 = -2, Y1 = 3, Z0 = -5, Z1 = 6;
    private static final float OPEN = 78f;

    private static final Map<BlockPos, BlockState> WEG = new LinkedHashMap<>();
    @Nullable
    private static BlockPos deel;
    @Nullable
    private static Mesh mesh;
    private static Object set;

    private BrugDeel() {
    }

    /** Copies + hides the deck around this anchor (the scene starts). */
    public static void vang(ClientLevel level, BlockPos anker) {
        herstel(level);
        deel = anker.immutable();
        Voxels v = new Voxels();
        for (int x = -DX; x <= DX; x++) {
            for (int y = Y0; y <= Y1; y++) {
                for (int z = Z0; z <= Z1; z++) {
                    BlockPos p = anker.offset(x, y, z);
                    BlockState s = level.getBlockState(p);
                    if (s.isAir() || !s.getFluidState().isEmpty() || s.is(Contrapties.BLOK.get()) || s.is(Blocks.BARRIER)) {
                        continue;
                    }
                    WEG.put(p, s);
                    v.zet(x, y, z - Z0, s);
                }
            }
        }
        for (BlockPos p : WEG.keySet()) {
            level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        mesh = v.leeg() ? null : Mesh.bouwer().voxels(v, 1f, 0, 0, 0).klaar();
        set = net.minecraft.client.Minecraft.getInstance().getModelManager().getBlockStateModelSet();
    }

    /** Puts the real blocks back (the scene ended, or the world changes). */
    public static void herstel(@Nullable ClientLevel level) {
        if (level != null) {
            for (Map.Entry<BlockPos, BlockState> e : WEG.entrySet()) {
                if (level.getBlockState(e.getKey()).isAir()) {
                    level.setBlock(e.getKey(), e.getValue(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }
        WEG.clear();
        mesh = null;
        deel = null;
    }

    public static boolean bezig() {
        return deel != null;
    }

    /** Draws the deck (from the Poortwachter's frame) at the scene's angle. */
    static void teken(Tekenaar t, Model.Staat s) {
        float stand = StadClient.brugStand(0);
        Mesh m = mesh;
        BlockPos d = deel;
        if (stand < 0 || m == null || d == null || set != net.minecraft.client.Minecraft.getInstance().getModelManager().getBlockStateModelSet()) {
            return;
        }
        // the anchor's frame is facing south = world axes; local origin = the anchor block's bottom centre
        float ox = d.getX() - DX - s.pos.getX() - 0.5f + DX, oy = d.getY() - s.pos.getY(), oz = d.getZ() + Z0 - s.pos.getZ() - 0.5f;
        t.push().zet(ox, oy, oz).draaiX(-OPEN * stand).deel(m).pop();
    }
}
