package nl.juiced.guhs.feature.vadsrijk.zone11.kleur;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Zone 11 "Het Keizerrijk", slice kleur: the colouring back per player (tint blocks vr_zone11_gras/aarde/blad/bloem/gewas/verf/dak/leiding with property ring 1-5, the per-viewer decor block vr_zone11_decor, npc sets zone11_set:<ring>:<voor|na>, the grauw_weg wave, fog and colour filter per ring, the Oog in WereldLucht). Empty (z11-contract): the slice fills this class and its own package
 * {@code zone11.kleur}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z11KleurClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.zone11kleur.*}, TF module {@code tools/features/vadsrijk_zone11_kleur.py}.
 */
public final class Z11KleurRegistry {
    private Z11KleurRegistry() {
    }

    public static void register(IEventBus modBus) {
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
