package nl.juiced.guhs.feature.vadsrijk.zone10.bazen;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 10 "De Holle Berg", slice bazen: the field bosses De Grote Boorworm and De Kristalreus, the victim fight Het Bergeshart (hq06). Empty (z10-contract): the slice fills this class and its own package
 * {@code zone10.bazen}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z10BazenClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.zone10bazen.*}, dev command {@code /guhs vadsrijk zone10bazen}.
 */
public final class Z10BazenRegistry {
    private Z10BazenRegistry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
