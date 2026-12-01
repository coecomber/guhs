package nl.juiced.guhs.feature.vadsrijk.zone8.raid;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 8 "Het Ridderrijk", slice raid: raid De Rijdende Burcht. Empty (z8-contract): the slice fills this class and its own package
 * {@code zone8.raid}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z8RaidClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.z8raid.*}, dev command {@code /guhs vadsrijk z8raid}.
 */
public final class Z8RaidRegistry {
    private Z8RaidRegistry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
