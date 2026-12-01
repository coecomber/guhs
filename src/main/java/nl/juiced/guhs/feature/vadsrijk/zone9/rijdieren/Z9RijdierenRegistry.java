package nl.juiced.guhs.feature.vadsrijk.zone9.rijdieren;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 9 "Het Opengeslagen Boek", slice rijden: Pompoenkoets and Voorleesboek ({@link Z9Rijdieren}). Called from VadsrijkFeature
 * ({@code register}, {@code payloads}) and {@code client.Z9RijdierenClient} from VadsrijkClient. The entities and saddle items come from
 * economie.EcoSpul's loop over the species. Lang prefix {@code vadsrijk.z9rijdier.*}, dev command {@code /guhs vadsrijk z9rijdieren}.
 */
public final class Z9RijdierenRegistry {
    private Z9RijdierenRegistry() {
    }

    public static void register(IEventBus modBus) {
        Z9Rijdieren.register();
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> Z9RijdierCommando.register(e));
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
