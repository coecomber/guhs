package nl.juiced.guhs.feature.vadsrijk.piep.leven.client;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import nl.juiced.guhs.feature.vadsrijk.piep.leven.PpRegistry;

/** Het Piep Paradijs, slice leven, the client: the mouse and Blub NPCs. */
public final class PpLevenClient {
    private PpLevenClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(PpRegistry.MUIS.get(), c -> new PpNpcRenderer(c, false));
            e.registerEntityRenderer(PpRegistry.BLUB.get(), c -> new PpNpcRenderer(c, true));
        });
    }
}
