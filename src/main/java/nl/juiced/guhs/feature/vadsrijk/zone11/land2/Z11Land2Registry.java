package nl.juiced.guhs.feature.vadsrijk.zone11.land2;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 11 "Het Keizerrijk", slice land2: land II De Pompgordel (pump stations, Stempelfabriek, Pluismolen, Kaasgasketels, Kamp Lekke Buis) on the land slice's ground. Empty (z11-contract): the slice fills this class and its own package
 * {@code zone11.land2}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z11Land2Client} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.zone11land2.*}, TF module {@code tools/features/vadsrijk_zone11_land2.py}.
 */
public final class Z11Land2Registry {
    private Z11Land2Registry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
