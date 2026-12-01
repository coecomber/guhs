package nl.juiced.guhs.feature.vadsrijk.zone9.figuren;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 9 "Het Opengeslagen Boek", slice figuren: the 64 npc ids: models, textures, renderers. Empty (z9-contract): the slice fills this class and its own package
 * {@code zone9.figuren}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z9FigurenClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.z9figuren.*}, dev command {@code /guhs vadsrijk z9figuren}.
 */
public final class Z9FigurenRegistry {
    private Z9FigurenRegistry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
