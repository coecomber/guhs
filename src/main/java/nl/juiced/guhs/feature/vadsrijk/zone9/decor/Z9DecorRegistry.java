package nl.juiced.guhs.feature.vadsrijk.zone9.decor;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 9 "Het Opengeslagen Boek", slice decor: the pop-up decors, the closing-line boards, the dog-ear (all per viewer). Empty (z9-contract): the slice fills this class and its own package
 * {@code zone9.decor}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z9DecorClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.z9decor.*}, dev command {@code /guhs vadsrijk z9decor}.
 */
public final class Z9DecorRegistry {
    private Z9DecorRegistry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
