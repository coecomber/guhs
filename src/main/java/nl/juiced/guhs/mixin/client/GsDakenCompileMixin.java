package nl.juiced.guhs.mixin.client;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mojang.blaze3d.vertex.VertexSorting;

import net.minecraft.client.renderer.SectionBufferBuilderPack;
import net.minecraft.client.renderer.chunk.RenderSectionRegion;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.core.SectionPos;
import nl.juiced.guhs.feature.guhscape.wereldbeeld.client.GsDaken;
import nl.juiced.guhs.feature.guhscape.wereldbeeld.client.GsDakenRegio;

/**
 * Guhscape golf 3 (wereldbeeld), daken verbergen: right before a chunk section is meshed, its block snapshot gets the current
 * setting (one value for the whole mesh, so a mesh is never half old, half new) and the section remembers it, so GsDaken only
 * re-meshes sections whose setting is out of date.
 */
@Mixin(SectionCompiler.class)
public abstract class GsDakenCompileMixin {
    @Inject(method = "compile(Lnet/minecraft/core/SectionPos;Lnet/minecraft/client/renderer/chunk/RenderSectionRegion;"
            + "Lcom/mojang/blaze3d/vertex/VertexSorting;Lnet/minecraft/client/renderer/SectionBufferBuilderPack;Ljava/util/List;)"
            + "Lnet/minecraft/client/renderer/chunk/SectionCompiler$Results;", at = @At("HEAD"))
    private void guhs$dakStand(SectionPos sectionPos, RenderSectionRegion region, VertexSorting sorting, SectionBufferBuilderPack builders,
            List<?> extra, CallbackInfoReturnable<SectionCompiler.Results> cir) {
        int s = GsDaken.sig();
        ((GsDakenRegio) region).guhs$zetSig(s);
        GsDaken.stempel(sectionPos.asLong(), s);
    }
}
