package nl.juiced.guhs.feature.vadsrijk.zone10.verhaal;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcHaken;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;

/**
 * Zone 10 "De Holle Berg", slice verhaal: quests (8 main, 35 side), NPCs, scenes, Gelukssteentjes + De Gelukswand, letters, the smuggler route, book page, travel, guide, titles. Empty (z10-contract): the slice fills this class and its own package
 * {@code zone10.verhaal}; it is called from VadsrijkFeature ({@code register}, {@code payloads}) and {@code client.Z10VerhaalClient} from
 * VadsrijkClient. Lang prefix {@code vadsrijk.zone10verhaal.*}, dev command {@code /guhs vadsrijk zone10verhaal}.
 */
public final class Z10VerhaalRegistry {
    private Z10VerhaalRegistry() {
    }

    public static void register(IEventBus modBus) {
        NpcHaken.EIGEN_POI.add(id -> id.startsWith("zone10_"));   // the zone10_ places are found by this slice's own check
        // the zone's book page shows only once the server opened zone 10 (until then the grey "???" row); there is no no-man's-land page 10
        Voltooiing.VERBORGEN.put(Z10Ids.BOEK, p -> ZonePoort.open() >= Z10Ids.ZONE);
        Z10Reizen.registreer();
    }

    public static void payloads(PayloadRegistrar registrar) {
    }
}
