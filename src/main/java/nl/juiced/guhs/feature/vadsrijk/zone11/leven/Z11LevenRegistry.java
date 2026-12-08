package nl.juiced.guhs.feature.vadsrijk.zone11.leven;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 11 "Het Keizerrijk", slice leven: town life, rhythm, gossip, music (grauw and freed), craft spots (ambacht.Zone11Haken). Empty (z11-contract): the slice fills this class and its own package
 * {@code zone11.leven}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z11LevenClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.zone11leven.*}, TF module {@code tools/features/vadsrijk_zone11_leven.py}.
 */
public final class Z11LevenRegistry {
    private Z11LevenRegistry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
