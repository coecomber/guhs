package nl.juiced.guhs.feature.vadsrijk.zone11.spelen;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 11 "Het Keizerrijk", slice spelen: the four games Geefronde, Leidingpuzzel, Stempelspel, Posterplakken. Empty (z11-contract): the slice fills this class and its own package
 * {@code zone11.spelen}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z11SpelenClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.zone11spelen.*}, TF module {@code tools/features/vadsrijk_zone11_spelen.py}.
 */
public final class Z11SpelenRegistry {
    private Z11SpelenRegistry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
