package nl.juiced.guhs.feature.vadsrijk.zone8.beweging;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 8 "Het Ridderrijk", slice beweging: zip lines, slides, sailing swans, pulleys, scenes and films. Empty (z8-contract): the slice fills this class and its own package
 * {@code zone8.beweging}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z8BewegingClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.z8beweging.*}, dev command {@code /guhs vadsrijk z8beweging}.
 */
public final class Z8BewegingRegistry {
    private Z8BewegingRegistry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
