package nl.juiced.guhs.feature.vadsrijk.zone10.leven;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 10 "De Holle Berg", slice leven: town life (Onderdak, Dieptal), music, gossip, craft spots (cap 80). Empty (z10-contract): the slice fills this class and its own package
 * {@code zone10.leven}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z10LevenClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.zone10leven.*}, dev command {@code /guhs vadsrijk zone10leven}.
 */
public final class Z10LevenRegistry {
    private Z10LevenRegistry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
