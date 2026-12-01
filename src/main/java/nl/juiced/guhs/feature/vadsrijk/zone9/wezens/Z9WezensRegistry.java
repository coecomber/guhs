package nl.juiced.guhs.feature.vadsrijk.zone9.wezens;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 9 "Het Opengeslagen Boek", slice wezens: 7 creatures, the field boss's loot, spawners, 2 pets. Empty (z9-contract): the slice fills this class and its own package
 * {@code zone9.wezens}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z9WezensClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.z9wezens.*}, dev command {@code /guhs vadsrijk z9wezens}.
 */
public final class Z9WezensRegistry {
    private Z9WezensRegistry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
