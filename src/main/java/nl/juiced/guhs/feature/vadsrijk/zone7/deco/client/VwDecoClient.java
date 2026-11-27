package nl.juiced.guhs.feature.vadsrijk.zone7.deco.client;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import nl.juiced.guhs.feature.vadsrijk.zone7.deco.VwDecoRegistry;

/** Client side of the Vadswatt deco blocks: the moving parts ({@link VwDraaiRenderer}). Called from VadsrijkClient. */
public final class VwDecoClient {
    private VwDecoClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerBlockEntityRenderer(VwDecoRegistry.DRAAI_BE.get(),
                VwDraaiRenderer::new));
        modBus.addListener((ModelEvent.RegisterStandalone event) -> VwDraaiRenderer.registerModels(event));
    }
}
