package nl.juiced.guhs.feature.vadsrijk.zone11.wezens;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 11 "Het Keizerrijk", slice wezens: 7 Uitgeholden (fill meter), 4 Mika's, magere beestjes and holle guhs (voer), field bosses, spawners per player freed, loot, sets, the Geefmandje, 5 pets. Empty (z11-contract): the slice fills this class and its own package
 * {@code zone11.wezens}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z11WezensClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.zone11wezens.*}, TF module {@code tools/features/vadsrijk_zone11_wezens.py}.
 */
public final class Z11WezensRegistry {
    private Z11WezensRegistry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
