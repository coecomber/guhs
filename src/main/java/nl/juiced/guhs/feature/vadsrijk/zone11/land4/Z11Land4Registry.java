package nl.juiced.guhs.feature.vadsrijk.zone11.land4;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 11 "Het Keizerrijk", slice land4: land IV De Hongertrappen (the stair, De Grijpkazerne, Kamp Laatste Tree, De Vingerwacht, the outside of the Burcht, De Poortkamer) on the land slice's ground. Empty (z11-contract): the slice fills this class and its own package
 * {@code zone11.land4}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z11Land4Client} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.zone11land4.*}, TF module {@code tools/features/vadsrijk_zone11_land4.py}.
 */
public final class Z11Land4Registry {
    private Z11Land4Registry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
