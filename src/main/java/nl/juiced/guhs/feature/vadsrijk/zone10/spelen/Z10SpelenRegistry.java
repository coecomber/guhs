package nl.juiced.guhs.feature.vadsrijk.zone10.spelen;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 10 "De Holle Berg", slice spelen: the games Lorrierace, Echospel, Kristalstemmen, Koekjespers. Empty (z10-contract): the slice fills this class and its own package
 * {@code zone10.spelen}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z10SpelenClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.zone10spelen.*}, dev command {@code /guhs vadsrijk zone10spelen}.
 */
public final class Z10SpelenRegistry {
    private Z10SpelenRegistry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
