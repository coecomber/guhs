package nl.juiced.guhs.feature.vadsrijk.zone10.hallen.client;

import net.neoforged.bus.api.IEventBus;

/** Zone 10, slice hallen: the client side (empty, z10-contract). Renderers, screens, HUD parts, per-player decor of {@code zone10.hallen}. */
public final class Z10HallenClient {
    private Z10HallenClient() {
    }

    public static void init(IEventBus modBus) {
        Z10Hal4Client.init();   // z10-hal4: the heel door drawn shut per viewer
    }
}
