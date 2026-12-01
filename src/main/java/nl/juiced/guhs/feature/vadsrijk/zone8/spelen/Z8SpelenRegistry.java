package nl.juiced.guhs.feature.vadsrijk.zone8.spelen;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 8 "Het Ridderrijk", slice spelen: the tournament games (kern, taart, schieten, pension, beker; steekspel + zeepkist by rijden). Empty (z8-contract): the slice fills this class and its own package
 * {@code zone8.spelen}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z8SpelenClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.z8spelen.*}, dev command {@code /guhs vadsrijk z8spel}.
 */
public final class Z8SpelenRegistry {
    private Z8SpelenRegistry() {
    }

    public static void register(IEventBus modBus) {
        nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern.init();   // (branch 120-z8-rijden only: take slice spelen's version)
    }

    public static void payloads(PayloadRegistrar registrar) {
        nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelPayloads.register(registrar);   // (branch 120-z8-rijden only)
    }
}
