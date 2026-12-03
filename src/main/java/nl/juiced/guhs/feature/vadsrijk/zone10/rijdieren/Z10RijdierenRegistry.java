package nl.juiced.guhs.feature.vadsrijk.zone10.rijdieren;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 10 "De Holle Berg", slice rijdieren: the mounts Mijnlorre, Rotsbok, Glimrups (A + B looks, {@link Z10Rijdieren}), the Mijnlorre on rails
 * ({@link Spoor}) and the lorrie line. Called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z10RijdierenClient} from
 * VadsrijkClient. The entities and saddle items come from economie.EcoSpul's loop over the species. Lang prefix {@code vadsrijk.zone10rijdieren.*},
 * dev command {@code /guhs vadsrijk zone10rijdieren}.
 */
public final class Z10RijdierenRegistry {
    private Z10RijdierenRegistry() {
    }

    public static void register(IEventBus modBus) {
        Z10Rijdieren.register();
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> Z10RijdierCommando.register(e));
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
