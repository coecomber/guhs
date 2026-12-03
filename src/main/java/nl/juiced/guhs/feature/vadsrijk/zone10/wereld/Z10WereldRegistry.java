package nl.juiced.guhs.feature.vadsrijk.zone10.wereld;

import net.neoforged.bus.api.IEventBus;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Barrieres;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;

/** Het Vadsrijk zone 10 "De Holle Berg", the world (z10-contract; land after it). Called from {@code wereld.WereldRegistry} (one marked line). */
public final class Z10WereldRegistry {
    private Z10WereldRegistry() {
    }

    public static void register(IEventBus modBus) {
        Z10Wereld.register();
        Z10Stand.register(modBus);
        Z10Barrieres.registreer();
    }
}
