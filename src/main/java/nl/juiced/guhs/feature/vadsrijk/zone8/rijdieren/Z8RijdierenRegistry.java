package nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 8 "Het Ridderrijk", slice rijdieren: Ridderpaard, Reuzenzwaan, Zeepkist (A + B) and the rail rider. Empty (z8-contract): the slice fills this class and its own package
 * {@code zone8.rijdieren}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z8RijdierenClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.z8rijdier.*}, dev command {@code /guhs vadsrijk z8rijdier}.
 */
public final class Z8RijdierenRegistry {
    private Z8RijdierenRegistry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
