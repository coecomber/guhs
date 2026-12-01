package nl.juiced.guhs.feature.vadsrijk.zone8.wapen;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 8 "Het Ridderrijk", slice wapen: the self-drawn coat of arms. Empty (z8-contract): the slice fills this class and its own package
 * {@code zone8.wapen}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z8WapenClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.z8wapen.*}, dev command {@code /guhs vadsrijk z8wapen}.
 */
public final class Z8WapenRegistry {
    private Z8WapenRegistry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
