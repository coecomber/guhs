package nl.juiced.guhs.feature.vadsrijk.zone11.rijdieren;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 11 "Het Keizerrijk", slice rijden: Ploegos, Pompdraisine (+ the draisine net), Formulierenvlieger (A and B), Vahoegje speed 0.37 and the wing rule. Empty (z11-contract): the slice fills this class and its own package
 * {@code zone11.rijdieren}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z11RijdierenClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.zone11rijden.*}, TF module {@code tools/features/vadsrijk_zone11_rijden.py}.
 */
public final class Z11RijdierenRegistry {
    private Z11RijdierenRegistry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
