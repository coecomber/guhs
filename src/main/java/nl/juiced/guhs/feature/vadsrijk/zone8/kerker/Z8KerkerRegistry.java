package nl.juiced.guhs.feature.vadsrijk.zone8.kerker;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 8 "Het Ridderrijk", slice kerker: dungeon De Kroonruine. Empty (z8-contract): the slice fills this class and its own package
 * {@code zone8.kerker}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z8KerkerClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.z8kerker.*}, dev command {@code /guhs vadsrijk z8kerker}.
 */
public final class Z8KerkerRegistry {
    private Z8KerkerRegistry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
