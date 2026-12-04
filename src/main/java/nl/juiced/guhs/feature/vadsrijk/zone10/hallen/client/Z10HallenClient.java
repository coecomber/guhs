package nl.juiced.guhs.feature.vadsrijk.zone10.hallen.client;

import net.neoforged.bus.api.IEventBus;

/** Zone 10, slice hallen: the client side (empty, z10-contract). Renderers, screens, HUD parts, per-player decor of {@code zone10.hallen}. */
public final class Z10HallenClient {
    private Z10HallenClient() {
    }

    public static void init(IEventBus modBus) {
        Z10Hal3Client.init();   // z10-hal3 (one line per hall, like the registry)
        Z10Hal4Client.init();   // z10-hal4: the heel door drawn shut per viewer
        nl.juiced.guhs.feature.vadsrijk.zone10.decor.client.Z10DecorClient.init(modBus);   // z10-decor: per-player looks (zone10/decor/client)
        nl.juiced.guhs.feature.vadsrijk.zone10.afwerking.client.Z10AfwerkingClient.init(modBus);   // z10-afwerking: the film music
    }
}
