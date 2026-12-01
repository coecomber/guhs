package nl.juiced.guhs.feature.vadsrijk.zone9.bazen;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 9 "Het Opengeslagen Boek", slice bazen: the field boss De Grote Boze Wolf (slice wezens). Empty (z9-contract): the slice fills this class and its own package
 * {@code zone9.bazen}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z9BazenClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.z9bazen.*}, dev command {@code /guhs vadsrijk z9bazen}.
 */
public final class Z9BazenRegistry {
    private Z9BazenRegistry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
