package nl.juiced.guhs.feature.vadsrijk.zone11.afwerking;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 11 "Het Keizerrijk", slice afwerking: the finishing touches (film music, decor recipes, cosmetics, texts). Empty (z11-contract): the slice fills this class and its own package
 * {@code zone11.afwerking}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z11AfwerkingClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.zone11afwerking.*}, TF module {@code tools/features/vadsrijk_zone11_afwerking.py}.
 */
public final class Z11AfwerkingRegistry {
    private Z11AfwerkingRegistry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
