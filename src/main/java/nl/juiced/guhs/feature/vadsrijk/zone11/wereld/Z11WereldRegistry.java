package nl.juiced.guhs.feature.vadsrijk.zone11.wereld;

import net.neoforged.bus.api.IEventBus;

/**
 * Het Vadsrijk zone 11 "Het Keizerrijk", slice land (z11-contract STUB; the land slice owns it). Called from {@code wereld.WereldRegistry}
 * right after {@code zone11.Z11Contract} (which already registers the areas, the per-player state and the barriers). Lang prefix
 * {@code vadsrijk.zone11land.*}, TF module {@code tools/features/vadsrijk_zone11_land.py}.
 */
public final class Z11WereldRegistry {
    private Z11WereldRegistry() {
    }

    public static void register(IEventBus modBus) {
    }
}
