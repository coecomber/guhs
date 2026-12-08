package nl.juiced.guhs.feature.vadsrijk.zone11.finale;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 11 "Het Keizerrijk", slice finale: the solo finale (a copy per player: Z11FinalePlekken), the Keizer, the kitten on Knuffelkamp, Vahoegje's end form and scene vleugels, the credits, the Bloeiwegen map wave. Empty (z11-contract): the slice fills this class and its own package
 * {@code zone11.finale}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z11FinaleClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.zone11finale.*}, TF module {@code tools/features/vadsrijk_zone11_finale.py}.
 */
public final class Z11FinaleRegistry {
    private Z11FinaleRegistry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
