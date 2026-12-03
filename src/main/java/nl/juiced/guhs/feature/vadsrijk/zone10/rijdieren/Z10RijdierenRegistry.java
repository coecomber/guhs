package nl.juiced.guhs.feature.vadsrijk.zone10.rijdieren;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 10 "De Holle Berg", slice rijdieren: the mounts Mijnlorre, Rotsbok, Glimrups (A + B looks), the lorrie line. Empty (z10-contract): the slice fills this class and its own package
 * {@code zone10.rijdieren}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z10RijdierenClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.zone10rijdieren.*}, dev command {@code /guhs vadsrijk zone10rijdieren}.
 */
public final class Z10RijdierenRegistry {
    private Z10RijdierenRegistry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
