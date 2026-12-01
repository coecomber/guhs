package nl.juiced.guhs.feature.vadsrijk.zone8.wereld;

import net.neoforged.bus.api.IEventBus;

/** Het Vadsrijk zone 8 "Het Ridderrijk", the world slice. Called from {@code wereld.WereldRegistry} (one marked line). */
public final class Z8WereldRegistry {
    private Z8WereldRegistry() {
    }

    public static void register(IEventBus modBus) {
        Z8Wereld.register();
    }
}
