package nl.juiced.guhs.feature.vadsrijk.zone9.rijdieren;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 9 "Het Opengeslagen Boek", slice rijdieren: Pompoenkoets, Voorleesboek (slice rijden). Empty (z9-contract): the slice fills this class and its own package
 * {@code zone9.rijdieren}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z9RijdierenClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.z9rijdieren.*}, dev command {@code /guhs vadsrijk z9rijdieren}.
 */
public final class Z9RijdierenRegistry {
    private Z9RijdierenRegistry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
