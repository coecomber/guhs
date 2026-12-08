package nl.juiced.guhs.feature.vadsrijk.zone11.land3;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 11 "Het Keizerrijk", slice land3: land III Grauwhoven (the city on terraces, Het Grote Loket, Het Stempelpaleis, Plein van de Wachtrij, De Omroeptoren, De Kleurkelder) on the land slice's ground. Empty (z11-contract): the slice fills this class and its own package
 * {@code zone11.land3}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z11Land3Client} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.zone11land3.*}, TF module {@code tools/features/vadsrijk_zone11_land3.py}.
 */
public final class Z11Land3Registry {
    private Z11Land3Registry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
