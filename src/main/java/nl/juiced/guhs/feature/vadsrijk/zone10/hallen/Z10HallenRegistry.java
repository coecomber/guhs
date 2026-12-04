package nl.juiced.guhs.feature.vadsrijk.zone10.hallen;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 10 "De Holle Berg", slice hallen: the zone-10 blocks of the hall slices (one class per hall, one line each in register), per-player hall decor. Empty (z10-contract): the slice fills this class and its own package
 * {@code zone10.hallen}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z10HallenClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.zone10hallen.*}, dev command {@code /guhs vadsrijk zone10hallen}.
 */
public final class Z10HallenRegistry {
    private Z10HallenRegistry() {
    }

    public static void register(IEventBus modBus) {
        Z10Hal1.register();
        Z10Hal3.register();
        Z10Hal6Blokken.register(modBus);   // z10-hal67: the lava flower of Het Duimtuintje
        nl.juiced.guhs.feature.vadsrijk.zone10.decor.Z10Decor.register(modBus);   // z10-decor: per-player looks (zone10/decor)
        nl.juiced.guhs.feature.vadsrijk.zone10.afwerking.Z10Afwerking.register(modBus);   // z10-afwerking: deco recipes, cosmetics (zone10/afwerking)
    }

    public static void payloads(PayloadRegistrar registrar) {
        nl.juiced.guhs.feature.vadsrijk.zone10.decor.Z10Decor.payloads(registrar);   // z10-decor
        nl.juiced.guhs.feature.vadsrijk.zone10.afwerking.Z10Afwerking.payloads(registrar);   // z10-afwerking
    }
}
