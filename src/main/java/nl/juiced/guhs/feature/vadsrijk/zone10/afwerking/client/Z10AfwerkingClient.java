package nl.juiced.guhs.feature.vadsrijk.zone10.afwerking.client;

import net.neoforged.bus.api.IEventBus;

/** Zone 10, the finishing slice: the client side (the music of the five films). Registered with one line in {@code Z10HallenClient.init}. */
public final class Z10AfwerkingClient {
    private Z10AfwerkingClient() {
    }

    public static void init(IEventBus modBus) {
        Z10FilmMuziek.init(modBus);
    }
}
