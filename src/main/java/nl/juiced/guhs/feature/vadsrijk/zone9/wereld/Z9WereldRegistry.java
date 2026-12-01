package nl.juiced.guhs.feature.vadsrijk.zone9.wereld;

import net.neoforged.bus.api.IEventBus;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Stand;

/** Het Vadsrijk zone 9 "Het Opengeslagen Boek", the world slice. Called from {@code wereld.WereldRegistry} (one marked line). */
public final class Z9WereldRegistry {
    private Z9WereldRegistry() {
    }

    public static void register(IEventBus modBus) {
        Z9Blokken.register(modBus);
        Z9Papiertje.register(modBus);
        Z9Wereld.register();
        Z9Stand.register(modBus);
    }
}
