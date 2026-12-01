package nl.juiced.guhs.feature.vadsrijk.zone8.bazen;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 8 "Het Ridderrijk", slice bazen: field bosses De Roestige Reus and De draak met heimwee. Empty (z8-contract): the slice fills this class and its own package
 * {@code zone8.bazen}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z8BazenClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.z8bazen.*}, dev command {@code /guhs vadsrijk z8bazen}.
 */
public final class Z8BazenRegistry {
    private Z8BazenRegistry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
