package nl.juiced.guhs.feature.vadsrijk.zone11.raid;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 11 "Het Keizerrijk", slice raid: the raid Het Hof van Nooitgenoeg (4 parts, a copy far outside the map: Z11RaidPlekken). Empty (z11-contract): the slice fills this class and its own package
 * {@code zone11.raid}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z11RaidClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.zone11raid.*}, TF module {@code tools/features/vadsrijk_zone11_raid.py}.
 */
public final class Z11RaidRegistry {
    private Z11RaidRegistry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
