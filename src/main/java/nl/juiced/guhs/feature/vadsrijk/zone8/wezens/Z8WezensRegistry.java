package nl.juiced.guhs.feature.vadsrijk.zone8.wezens;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 8 "Het Ridderrijk", slice wezens: 10 creatures, spawners, sets, loot, 5 pets. Empty (z8-contract): the slice fills this class and its own package
 * {@code zone8.wezens}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z8WezensClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.z8wezens.*}, dev command {@code /guhs vadsrijk z8wezens}.
 */
public final class Z8WezensRegistry {
    private Z8WezensRegistry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
