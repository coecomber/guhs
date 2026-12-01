package nl.juiced.guhs.feature.vadsrijk.zone9.leven;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 9 "Het Opengeslagen Boek", slice leven: music, crafts, gossip. Empty (z9-contract): the slice fills this class and its own package
 * {@code zone9.leven}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z9LevenClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.z9leven.*}, dev command {@code /guhs vadsrijk z9leven}.
 */
public final class Z9LevenRegistry {
    private Z9LevenRegistry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
