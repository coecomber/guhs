package nl.juiced.guhs.feature.vadsrijk.zone11.land1;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 11 "Het Keizerrijk", slice land1: land I De Bezette Dorpen (six villages, cellars, Kaarskelder fitting-out, Poortvuur, fields, Vadsleidingen of ring I) on the land slice's ground. Empty (z11-contract): the slice fills this class and its own package
 * {@code zone11.land1}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z11Land1Client} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.zone11land1.*}, TF module {@code tools/features/vadsrijk_zone11_land1.py}.
 */
public final class Z11Land1Registry {
    private Z11Land1Registry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
