package nl.juiced.guhs.feature.vadsrijk.zone9.spelen;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 9 "Het Opengeslagen Boek", slice spelen: the thirteen things you can always do. Empty (z9-contract): the slice fills this class and its own package
 * {@code zone9.spelen}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z9SpelenClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.z9spelen.*}, dev command {@code /guhs vadsrijk z9spelen}.
 */
public final class Z9SpelenRegistry {
    private Z9SpelenRegistry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
