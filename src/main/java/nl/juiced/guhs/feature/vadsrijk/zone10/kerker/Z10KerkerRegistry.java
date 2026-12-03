package nl.juiced.guhs.feature.vadsrijk.zone10.kerker;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 10 "De Holle Berg", slice kerker: the dungeon De Diepe Mijn under De Put (Knipperlicht, De Stutreus, Het Diepste Gat; rides, lift cage). Empty (z10-contract): the slice fills this class and its own package
 * {@code zone10.kerker}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z10KerkerClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.zone10kerker.*}, dev command {@code /guhs vadsrijk zone10kerker}.
 */
public final class Z10KerkerRegistry {
    private Z10KerkerRegistry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
