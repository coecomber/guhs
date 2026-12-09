package nl.juiced.guhs.feature.vadsrijk.zone11.afwerking;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 11 "Het Keizerrijk", slice afwerking: the finishing touches. Server side: the cosmetics nobody built ({@link Z11Sierkleding}: the finale's
 * Precies Passend Kroontje, the raid's Grijphaakje and Sokjes) and the small story bits in the world ({@link Z11Verhaaltjes}). Called from
 * VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z11AfwerkingClient} from VadsrijkClient. Lang prefix
 * {@code vadsrijk.zone11afwerking.*}, TF module {@code tools/features/vadsrijk_zone11_afwerking.py}. Notes: NOTITIES_Z11_AFWERKING.md.
 */
public final class Z11AfwerkingRegistry {
    private Z11AfwerkingRegistry() {
    }

    public static void register(IEventBus modBus) {
        Z11Sierkleding.register();
        Z11Verhaaltjes.register();
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
