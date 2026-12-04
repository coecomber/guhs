package nl.juiced.guhs.feature.vadsrijk.zone10.afwerking;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 10 "De Holle Berg", the finishing slice (afwerking): what the other slices left as "not done". Server side here: the deco recipes of the
 * mountain ({@link Z10Sier}: Mijnbelletje, Spaarschachtkist, Vispotje, Onderdekentje, Bergsoep, Knus-sokken; the Duimkoekje is spelen's block) and
 * the cosmetics nobody built ({@link Z10Sierkleding}: the raid's Vingerhoedje and Duimafdrukjes, the kerker's Lamp van Knipperlicht). The
 * per-player world looks (smoke from the peaks, the moving thumbs, the drills, hall 6 warm, refugees, stalls, strike signs, smuggler lights) are
 * decor ({@code zone10/decor}); the film music is {@code client.Z10FilmMuziek}. Registered with one line in {@code Z10HallenRegistry}
 * (z10-afwerking); client {@code client.Z10AfwerkingClient} from {@code Z10HallenClient}. Lang prefix {@code vadsrijk.zone10afwerking.*}, TF module
 * {@code tools/features/vadsrijk_zone10_afwerking.py}.
 */
public final class Z10Afwerking {
    private Z10Afwerking() {
    }

    public static void register(IEventBus modBus) {
        Z10Sier.register(modBus);
        Z10Sierkleding.register();
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
