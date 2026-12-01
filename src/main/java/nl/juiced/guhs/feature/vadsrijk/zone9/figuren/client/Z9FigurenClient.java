package nl.juiced.guhs.feature.vadsrijk.zone9.figuren.client;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import nl.juiced.guhs.feature.vadsrijk.zone9.figuren.Z9Dingen;
import nl.juiced.guhs.feature.vadsrijk.zone9.figuren.Z9Figuren;

/** Zone 9, slice figuren: the client side: the renderers of the figures and of the loose models. */
public final class Z9FigurenClient {
    private Z9FigurenClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            Z9Figuren.TYPES.forEach((soort, t) -> e.registerEntityRenderer(t.get(), c -> new Z9FiguurRenderer(c, soort)));
            e.registerBlockEntityRenderer(Z9Dingen.TYPE.get(), Z9DingRenderer::new);
        });
    }
}
