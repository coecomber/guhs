package nl.juiced.guhs.feature.vadsrijk.zone7.wereld;

import net.neoforged.bus.api.IEventBus;

/**
 * Het Vadsrijk zone 7 "Vadswatt", the world slice: the map's areas, biomes and dev commands. Called from
 * {@code wereld.WereldRegistry} (one marked line).
 */
public final class Z7WereldRegistry {
    private Z7WereldRegistry() {
    }

    public static void register(IEventBus modBus) {
        Z7Wereld.register();
    }
}
