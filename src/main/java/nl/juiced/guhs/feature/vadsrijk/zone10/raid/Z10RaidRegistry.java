package nl.juiced.guhs.feature.vadsrijk.zone10.raid;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 10 "De Holle Berg", slice raid: the raid De Grote Pers (4 parts, cushions, a copy far outside the map: Z10RaidPlekken). Empty (z10-contract): the slice fills this class and its own package
 * {@code zone10.raid}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z10RaidClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.zone10raid.*}, dev command {@code /guhs vadsrijk zone10raid}.
 */
public final class Z10RaidRegistry {
    private Z10RaidRegistry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
