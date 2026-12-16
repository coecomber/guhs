package nl.juiced.guhs.feature.guhscape.wereld.lader.client;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import nl.juiced.guhs.feature.guhscape.client.GsMenuRegel;
import nl.juiced.guhs.feature.guhscape.client.camera.GsCamera;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsPayloads;
import nl.juiced.guhs.feature.guhscape.wereld.lader.GsOvergangen;
import nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlek;

/**
 * Guhscape golf 4 (agent lader), client: the menu lines of the ways of plekken.csv (GsInvoer's hook): "Binnengaan" / "Naar buiten" /
 * "Klimmen" / "Instappen" first, "Onderzoeken" last.
 */
public final class GsLaderClient {
    private static final int CYAAN = 0xFF00FFFF;

    private GsLaderClient() {
    }

    public static void regels(List<GsMenuRegel> uit, double gx, double gy) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !GsKern.isInGuhscape(mc.player)) {
            return;
        }
        BlockPos b = blokOnder(gx, gy);
        GsPlek pl = b == null ? null : GsOvergangen.bij(b);
        if (pl == null) {
            return;
        }
        String sleutel = GsOvergangen.naamSleutel(pl);
        Component doel = Component.translatable(I18n.exists(sleutel) ? sleutel : "gui.guhs.guhscape.lader.naam." + pl.soort()).withColor(CYAAN);
        BlockPos pos = b;
        uit.add(0, new GsMenuRegel(Component.translatable(GsOvergangen.werkwoord(pl)), doel, () -> stuur(GsOvergangen.GAAN, pos)));
        uit.add(new GsMenuRegel(Component.translatable("gui.guhs.guhscape.actie.onderzoeken"), doel, () -> stuur(GsOvergangen.ONDERZOEK, pos)));
    }

    private static void stuur(String actie, BlockPos pos) {
        ClientPacketDistributor.sendToServer(new GsPayloads.Klik(actie, -1, pos));
    }

    /**
     * The block under this GUI point. Through hidden roofs (as GsPicker); and under a ceiling (a cave, the Molshopengangen) the
     * camera sits inside the rock above, so everything from 3 above your feet up is skipped: else the ray hits the ceiling first.
     */
    @Nullable
    private static BlockPos blokOnder(double gx, double gy) {
        Minecraft mc = Minecraft.getInstance();
        Vec3[] s = GsCamera.straal(gx, gy);
        Vec3 van = s[0], naar = van.add(s[1].scale(90));
        ClipContext ctx = new ClipContext(van, naar, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player);
        int voet = mc.player.getBlockY();
        BlockHitResult blok = onderPlafond(mc.level, mc.player.blockPosition()) ? new ZonderPlafond(mc.level, voet + 3).clip(ctx)
                : nl.juiced.guhs.feature.guhscape.wereldbeeld.client.GsDaken.clip(mc.level, ctx);
        return blok.getType() == HitResult.Type.MISS ? null : blok.getBlockPos();
    }

    /** Is there something solid over your head (2..12 above the feet)? */
    private static boolean onderPlafond(net.minecraft.world.level.Level level, BlockPos voet) {
        for (int dy = 2; dy <= 12; dy++) {
            if (level.getBlockState(voet.above(dy)).isSolidRender()) {
                return true;
            }
        }
        return false;
    }

    /** The level without everything from {@code plafond} up. */
    private record ZonderPlafond(net.minecraft.world.level.Level level, int plafond) implements net.minecraft.world.level.BlockGetter {
        @Override
        public net.minecraft.world.level.block.state.BlockState getBlockState(BlockPos pos) {
            return pos.getY() >= plafond ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState() : level.getBlockState(pos);
        }

        @Override
        public net.minecraft.world.level.material.FluidState getFluidState(BlockPos pos) {
            return getBlockState(pos).getFluidState();
        }

        @Override
        @Nullable
        public net.minecraft.world.level.block.entity.BlockEntity getBlockEntity(BlockPos pos) {
            return pos.getY() >= plafond ? null : level.getBlockEntity(pos);
        }

        @Override
        public int getHeight() {
            return level.getHeight();
        }

        @Override
        public int getMinY() {
            return level.getMinY();
        }
    }
}
