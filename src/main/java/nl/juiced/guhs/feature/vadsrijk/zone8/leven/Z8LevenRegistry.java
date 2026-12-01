package nl.juiced.guhs.feature.vadsrijk.zone8.leven;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 8 "Het Ridderrijk", slice leven: crafts (ambacht.Zone8Haken), music, town life, gossip. Empty (z8-contract): the slice fills this class and its own package
 * {@code zone8.leven}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z8LevenClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.z8leven.*}, dev command {@code /guhs vadsrijk z8leven}.
 */
public final class Z8LevenRegistry {
    private Z8LevenRegistry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
