package nl.juiced.guhs.feature.vksurvival.client;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vksurvival.VkFeature;

/**
 * Client side of the survival vadskracht blocks (feature/vksurvival): the turning gears and axles ({@link DraaiRenderer}),
 * the gauge needle and the display numbers ({@link MeterRenderer}), the sagging cables ({@link MastRenderer}) and the lift
 * cage ({@link LiftkooiRenderer}). The moving parts are standalone block models (models/block/vk/*, tools/features/vk_survival.py).
 */
public final class VkClient {
    /** The standalone models (models/block/vk/&lt;name&gt;.json). */
    static final String[] DELEN = {"tandwiel", "tandwiel_aan", "as", "as_aan", "naald", "liftkooi", "liftkooi_lamp"};
    private static final Map<String, StandaloneModelKey<BlockStateModelPart>> KEYS = new HashMap<>();

    static {
        for (String n : DELEN) {
            KEYS.put(n, new StandaloneModelKey<>(() -> "guhs:block/vk/" + n));
        }
    }

    private VkClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(VkFeature.DRAAI_BE.get(), DraaiRenderer::new);
            event.registerBlockEntityRenderer(VkFeature.METER_BE.get(), MeterRenderer::new);
            event.registerBlockEntityRenderer(VkFeature.MAST_BE.get(), MastRenderer::new);
            event.registerEntityRenderer(VkFeature.LIFTKOOI.get(), LiftkooiRenderer::new);
        });
        modBus.addListener((ModelEvent.RegisterStandalone event) -> {
            for (Map.Entry<String, StandaloneModelKey<BlockStateModelPart>> e : KEYS.entrySet()) {
                event.register(e.getValue(), SimpleUnbakedStandaloneModel.simpleModelWrapper(Guhs.id("block/vk/" + e.getKey())));
            }
        });
    }

    /** Draws one standalone part with this light. */
    static void model(PoseStack pose, SubmitNodeCollector c, String deel, int licht) {
        StandaloneModelKey<BlockStateModelPart> k = KEYS.get(deel);
        if (k == null) {
            return;
        }
        c.submitBlockModel(pose, Sheets.cutoutBlockSheet(), List.of(Minecraft.getInstance().getModelManager().getStandaloneModel(k)),
                BlockModelRenderState.EMPTY_TINTS, licht, OverlayTexture.NO_OVERLAY, 0);
    }
}
