package nl.juiced.guhs.feature.vadsrijk.zone10.wezens;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 10 "De Holle Berg", slice wezens: 15 creatures (+ Persknecht kinds), spawners, loot, sets, 5 pets. Empty (z10-contract): the slice fills this class and its own package
 * {@code zone10.wezens}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z10WezensClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.zone10wezens.*}, dev command {@code /guhs vadsrijk zone10wezens}.
 */
public final class Z10WezensRegistry {
    private Z10WezensRegistry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
