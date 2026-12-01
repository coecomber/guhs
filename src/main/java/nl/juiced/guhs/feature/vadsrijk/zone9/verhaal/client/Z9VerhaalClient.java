package nl.juiced.guhs.feature.vadsrijk.zone9.verhaal.client;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import nl.juiced.guhs.client.GuhRenderer;
import nl.juiced.guhs.feature.vadsrijk.zone9.verhaal.Z9VerhaalRegistry;

/** Zone 9, slice verhaal: the client side: a plain guh for the people that only some players see (figuren gives them their own body). */
public final class Z9VerhaalClient {
    private Z9VerhaalClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerEntityRenderer(Z9VerhaalRegistry.GUH.get(), GuhRenderer::new));
    }
}
