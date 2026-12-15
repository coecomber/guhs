package nl.juiced.guhs.mixin.client;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import net.minecraft.client.renderer.chunk.RenderSectionRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import nl.juiced.guhs.feature.guhscape.wereldbeeld.client.GsDaken;
import nl.juiced.guhs.feature.guhscape.wereldbeeld.client.GsDakenRegio;

/**
 * Guhscape golf 3 (wereldbeeld), daken verbergen: the block snapshot a chunk section is meshed from answers AIR for every block
 * hidden above your storey ({@link GsDaken#verborgen}), so the mesh has no roof and the faces next to it are drawn; and skylight
 * 15 for spots whose only cover was hidden ({@link GsDaken#lucht}). Only while the section is meshed with a setting
 * ({@link GsDakenRegio}); otherwise (sig 0, every other dimension) nothing changes and the cost is one int compare.
 */
@Mixin(RenderSectionRegion.class)
public abstract class GsDakenRegioMixin implements GsDakenRegio {
    @Shadow
    @Final
    private int minSectionY;

    @Unique
    private volatile int guhs$sig;

    @Override
    public void guhs$zetSig(int sig) {
        this.guhs$sig = sig;
    }

    @ModifyReturnValue(method = "getBlockState", at = @At("RETURN"))
    private BlockState guhs$dakWeg(BlockState st, BlockPos pos) {
        int s = this.guhs$sig;
        if (s == 0 || pos.getY() < GsDaken.snede(s) || st.isAir()) {
            return st;
        }
        return GsDaken.verborgen((RenderSectionRegion) (Object) this, pos, st, s) ? Blocks.AIR.defaultBlockState() : st;
    }

    /** (Overrides the interface default {@code BlockAndLightGetter.getBrightness}, same body + the open-roof skylight.) */
    public int getBrightness(LightLayer layer, BlockPos pos) {
        RenderSectionRegion self = (RenderSectionRegion) (Object) this;
        LevelLightEngine licht = self.getLightEngine();
        int echt = licht.getLayerListener(layer).getLightValue(pos);
        int s = this.guhs$sig;
        if (s == 0 || layer != LightLayer.SKY) {
            return echt;
        }
        return GsDaken.lucht(self, pos, echt, s, (this.minSectionY + 3) * 16 - 1);   // (the snapshot is 3 sections high)
    }
}
