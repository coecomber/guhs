package nl.juiced.guhs.feature.vadsrijk.zone8.kerker.client;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import nl.juiced.guhs.feature.vadsrijk.zone8.bazen.client.Z8BazenClient;
import nl.juiced.guhs.feature.vadsrijk.zone8.kerker.Z8KerkerRegistry;

/** Zone 8, slice kerker, the client: the three bosses of De Kroonruine and their objects (renderers of {@link Z8BazenClient}). */
public final class Z8KerkerClient {
    private Z8KerkerClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(Z8KerkerRegistry.DEURWACHTERS.get(), c -> new Z8BazenClient.Baas<>(c, 1.35f, b -> b.geplofd() ? 1 : 0,
                    "vr_z8kerker_baas_deurwachters", "vr_z8kerker_baas_deurwachters_blij"));
            e.registerEntityRenderer(Z8KerkerRegistry.KRUIMELS.get(), c -> new Z8BazenClient.Baas<>(c, 1.6f, b -> b.geplofd() ? 1 : 0,
                    "vr_z8kerker_baas_kruimels", "vr_z8kerker_baas_kruimels_blij"));
            e.registerEntityRenderer(Z8KerkerRegistry.HARNAS.get(), c -> new Z8BazenClient.Baas<>(c, 1.4f, b -> 0, "vr_z8kerker_baas_harnas"));
            e.registerEntityRenderer(Z8KerkerRegistry.DUWPLEK.get(), c -> new Z8BazenClient.Doel(c, "vr_z8kerker_duwplek", 1.2f));
            e.registerEntityRenderer(Z8KerkerRegistry.KRUIMELHOOP.get(), c -> new Z8BazenClient.Doel(c, "vr_z8kerker_kruimelhoop", 1.1f));
            e.registerEntityRenderer(Z8KerkerRegistry.KUSSEN.get(), c -> new Z8BazenClient.Doel(c, "vr_z8kerker_zitkussen", 0.9f));
        });
    }
}
