package nl.juiced.guhs.feature.vadsrijk.zone9.spullen;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 9 "Het Opengeslagen Boek", slice spullen: clothes, hats, deco items, keepsakes. Empty (z9-contract): the slice fills this class and its own package
 * {@code zone9.spullen}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z9SpullenClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.z9spullen.*}, dev command {@code /guhs vadsrijk z9spullen}.
 */
public final class Z9SpullenRegistry {
    private Z9SpullenRegistry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
